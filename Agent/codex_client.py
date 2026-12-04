"""Managed ChatGPT authentication via Codex app-server stdio."""
import asyncio
import json
import os

async def run_turn(cwd, prompt, timeout=600):
    env = {k:v for k,v in os.environ.items() if k in (
        "PATH","HOME","USER","LANG","LC_ALL","CODEX_HOME","SSL_CERT_FILE","SSL_CERT_DIR")}
    proc = await asyncio.create_subprocess_exec("codex","app-server",cwd=cwd,env=env,
        stdin=asyncio.subprocess.PIPE,stdout=asyncio.subprocess.PIPE,
        stderr=asyncio.subprocess.DEVNULL,limit=4*1024*1024,start_new_session=True)
    async def send(message):
        proc.stdin.write((json.dumps(message)+"\n").encode())
        await proc.stdin.drain()
    async def receive():
        line = await proc.stdout.readline()
        if not line:
            raise RuntimeError("Codex disconnected")
        msg = json.loads(line)
        if "method" in msg and "id" in msg:
            raise RuntimeError("Codex requires interactive approval or authentication")
        return msg
    async def request(i, method, params):
        await send(dict(id=i,method=method,params=params))
        while True:
            msg = await receive()
            if msg.get("id") == i:
                if "error" in msg:
                    raise RuntimeError("Codex request failed: "+method)
                return msg["result"]
    async def session():
        await request(0,"initialize",{"clientInfo":{"name":"omen_agent","version":"0.1.0"}})
        await send({"method":"initialized","params":{}})
        account = await request(1,"account/read",{"refreshToken":False})
        if (account.get("account") or {}).get("type") != "chatgpt":
            raise RuntimeError("Run codex login with ChatGPT before starting the agent")
        thread = (await request(2,"thread/start",{"cwd":str(cwd),"approvalPolicy":"never","sandbox":"read-only"}))["thread"]["id"]
        turn = (await request(3,"turn/start",{"threadId":thread,"input":[{"type":"text","text":prompt}]}))["turn"]["id"]
        while True:
            msg = await receive()
            params = msg.get("params",{})
            if msg.get("method") == "turn/completed" and params.get("threadId")==thread and params.get("turn",{}).get("id")==turn:
                if params["turn"]["status"] != "completed":
                    raise RuntimeError("Codex turn failed")
                return thread, turn
    try:
        return await asyncio.wait_for(session(),timeout)
    finally:
        import signal
        try: os.killpg(proc.pid,signal.SIGKILL)
        except ProcessLookupError: pass
        await proc.wait()
