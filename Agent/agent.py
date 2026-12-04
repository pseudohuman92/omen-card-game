"""Persistent signed webhook inbox and supervised Codex review worker."""
import argparse
import asyncio
import hashlib
import hmac
import json
import os
import re
import sqlite3
import subprocess
import time
from pathlib import Path
from http.server import BaseHTTPRequestHandler, HTTPServer
from codex_client import run_turn

REPO="pseudohuman92/omen-card-game"
REPORTS={"server-tests.yml":"reports/server-tests/latest.json","client-tests.yml":"reports/client-tests/graphical.json","integration-tests.yml":"reports/integration-tests/latest.json","catalogue-validation.yml":"reports/catalogue-validation/latest.json"}

def revision(event):
    run=event.get("workflow_run",{})
    sha=run.get("head_sha","")
    if event.get("action")=="completed" and event.get("repository",{}).get("full_name")==REPO and run.get("head_branch")=="main" and run.get("path","").split("/")[-1] in REPORTS and re.fullmatch("[0-9a-f]{64}",sha):
        return sha

def signature_ok(body,signature,secret):
    return bool(secret) and hmac.compare_digest(signature,"sha256="+hmac.new(secret.encode(),body,hashlib.sha256).hexdigest())

def db_open(path):
    db=sqlite3.connect(path,timeout=10)
    db.execute("CREATE TABLE IF NOT EXISTS jobs (sha TEXT PRIMARY KEY, state TEXT, thread TEXT, turn TEXT)")
    db.commit()
    return db

def enqueue(db,sha):
    db.execute("INSERT OR IGNORE INTO jobs VALUES (?, 'waiting', NULL, NULL)",(sha,))
    db.commit()

def gh(endpoint):
    return json.loads(subprocess.check_output(["gh","api","repos/"+REPO+"/"+endpoint],timeout=30,stderr=subprocess.DEVNULL))

def reports_for(sha,required):
    import base64
    from urllib.parse import quote
    runs=gh("actions/runs?head_sha="+sha+"&per_page=100")
    results={}
    for name in required:
        matches=[r for r in runs["workflow_runs"] if r["path"].split("/")[-1]==name and r["head_sha"]==sha]
        if not matches: return None
        run=max(matches,key=lambda r:r["id"])
        if run["status"]!="completed": return None
        report=json.loads(base64.b64decode(gh("contents/"+quote(REPORTS[name])+"?ref=runner-reports")["content"]))
        if report.get("revision")!=sha or str(report.get("run_id"))!=str(run["id"]): return None
        results[name]={"conclusion":run["conclusion"],"run_id":run["id"]}
    return results

def serve(dbpath,secret,port):
    class Handler(BaseHTTPRequestHandler):
        def do_POST(self):
            try:
                self.connection.settimeout(10)
                n=int(self.headers.get("Content-Length","0"))
                if self.path!="/github" or not 0<n<=1048576:
                    self.send_error(400); return
                body=self.rfile.read(n)
                if not signature_ok(body,self.headers.get("X-Hub-Signature-256",""),secret):
                    self.send_error(403); return
                sha=revision(json.loads(body)) if self.headers.get("X-GitHub-Event")=="workflow_run" else None
                if sha:
                    with db_open(dbpath) as db: enqueue(db,sha)
                self.send_response(202); self.end_headers()
            except (ValueError,TypeError,TimeoutError):
                self.send_error(400)
    HTTPServer(("127.0.0.1",port),Handler).serve_forever()

def once(dbpath,cwd,goal,required):
    with db_open(dbpath) as db:
        db.execute("BEGIN IMMEDIATE")
        row=db.execute("SELECT sha FROM jobs WHERE state='waiting' ORDER BY rowid LIMIT 1").fetchone()
        if not row: return
        sha=row[0]
        if gh("git/ref/heads/main")["object"]["sha"]!=sha:
            db.execute("UPDATE jobs SET state='superseded' WHERE sha=?",(sha,)); return
        reports=reports_for(sha,required)
        if reports is None: return
        if subprocess.check_output(["git","rev-parse","HEAD"],cwd=cwd,text=True).strip()!=sha or subprocess.check_output(["git","status","--porcelain"],cwd=cwd,text=True).strip():
            raise RuntimeError("Dedicated checkout must be clean and match verified revision")
        db.execute("UPDATE jobs SET state='running' WHERE sha=?",(sha,))
    try:
        thread,turn=asyncio.run(run_turn(cwd,"Read AGENTS.md and GOALS.md. Review approved goal "+goal+" at "+sha+". CI outcomes: "+json.dumps(reports)+". Produce a scoped implementation proposal only; do not edit, commit, push or deploy."))
        with db_open(dbpath) as db:
            db.execute("UPDATE jobs SET state='review',thread=?,turn=? WHERE sha=?",(thread,turn,sha))
    except Exception:
        with db_open(dbpath) as db: db.execute("UPDATE jobs SET state='blocked' WHERE sha=?",(sha,))
        raise

def main():
    p=argparse.ArgumentParser()
    p.add_argument("--db",required=True)
    p.add_argument("--config",default=str(Path(__file__).with_name(".env")))
    sub=p.add_subparsers(dest="cmd",required=True)
    s=sub.add_parser("serve"); s.add_argument("--port",type=int,default=8765)
    w=sub.add_parser("once"); w.add_argument("--checkout",required=True); w.add_argument("--goal",required=True); w.add_argument("--required",nargs="+",choices=REPORTS,required=True)
    sub.add_parser("status")
    a=p.parse_args()
    if a.cmd=="serve":
        with open(a.config) as stream:
            if os.fstat(stream.fileno()).st_mode & 0o077: p.error("Config must be private (chmod 600)")
            values=dict(line.strip().split("=",1) for line in stream if line.strip() and not line.lstrip().startswith("#"))
        secret=values.get("OMEN_WEBHOOK_SECRET","")
        if len(secret)<32: p.error("Webhook secret must be at least 32 characters")
        serve(a.db,secret,a.port)
    elif a.cmd=="once": once(a.db,a.checkout,a.goal,a.required)
    else:
        with db_open(a.db) as db:
            for row in db.execute("SELECT * FROM jobs"): print(json.dumps(row))
if __name__=="__main__": main()
