#!/usr/bin/env python3
"""Publish sanitized protocol verification and a ledger row to runner-reports."""
import base64
import json
import os
import re
import time
import urllib.error
import urllib.request

raw=json.loads(os.environ["REPORT"])
report={"run_id":os.environ["GITHUB_RUN_ID"],"revision":os.environ["GITHUB_SHA"]}
for key in ("status","checkout","schema","tests","generation","bindings"):
    value=raw.get(key)
    report[key]=value if value in ("passed","failed","not_run") else "not_run"
root="https://api.github.com/repos/"+os.environ["GITHUB_REPOSITORY"]+"/contents/"
headers={"Authorization":"Bearer "+os.environ["GH_TOKEN"],"Accept":"application/vnd.github+json","Content-Type":"application/json"}
def request(path,method="GET",body=None):
    url=root+path+("?ref=runner-reports" if method=="GET" else "")
    req=urllib.request.Request(url,data=None if body is None else json.dumps(body).encode(),method=method,headers=headers)
    with urllib.request.urlopen(req,timeout=30) as response: return json.load(response)
def put(path,content,message):
    for attempt in range(6):
        prior=None
        try: prior=request(path)
        except urllib.error.HTTPError as exc:
            if exc.code!=404: raise
        body={"message":message,"branch":"runner-reports","content":base64.b64encode(content.encode()).decode()}
        if prior: body["sha"]=prior["sha"]
        try: return request(path,"PUT",body)
        except urllib.error.HTTPError as exc:
            if exc.code not in (409,422) or attempt==5: raise
            time.sleep(attempt+1)
put("reports/protocol-schema/latest.json",json.dumps(report,indent=2)+"\n","Publish sanitized OMEN protocol schema report")
path="Test%20Results.md"
for attempt in range(6):
    prior=None
    rows={}
    try:
        prior=request(path)
        for line in base64.b64decode(prior["content"]).decode().splitlines():
            cells=[c.strip() for c in line.strip("|").split("|")]
            if len(cells)==6 and re.fullmatch(r"[A-Za-z0-9_.:-]{1,200}",cells[0]) and cells[1] in ("passed","failed","not_run") and re.fullmatch(r"[0-9a-f]{64}",cells[2]) and cells[3].isdigit():
                rows[cells[0]]=cells
    except urllib.error.HTTPError as exc:
        if exc.code!=404: raise
    key="protocol:schema"
    if key not in rows or int(report["run_id"])>=int(rows[key][3]):
        rows[key]=[key,report["status"],report["revision"],report["run_id"],"None","None"]
    ledger="# Test Results\n\nLatest executed component results. Older revisions are historical, not current passes.\n\n| Component | Result | Tested revision | Run ID | Seconds | Environment |\n|---|---|---|---|---|---|\n"+"\n".join("| "+" | ".join(rows[k])+" |" for k in sorted(rows))+"\n"
    body={"message":"Update test results ledger","branch":"runner-reports","content":base64.b64encode(ledger.encode()).decode()}
    if prior: body["sha"]=prior["sha"]
    try:
        request(path,"PUT",body)
        break
    except urllib.error.HTTPError as exc:
        if exc.code not in (409,422) or attempt==5: raise
        time.sleep(attempt+1)
if report["status"]!="passed":
    raise SystemExit("Protocol verification failed; sanitized report published")
