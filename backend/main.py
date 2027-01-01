import json, os
from fastapi import Depends, FastAPI, Header, HTTPException
from fastapi.responses import JSONResponse
from pydantic import BaseModel, Field
from ai_core import policy
from ai_core.agent import Agent
from ai_core.engine import Engine
from ai_core.providers import load_providers
from ai_core.store import Store

app = FastAPI(title="EduPath-EPAI AI Core")
engine = Engine(Store(os.getenv("AI_DB", "edupath_ai.db")), load_providers())

def current_user(authorization: str = Header("")):
    """Temporary token login until the accounts module exists."""
    user = json.loads(os.getenv("AI_TOKENS", "{}")).get(authorization.removeprefix("Bearer "))
    if not user:
        raise HTTPException(401, "invalid token")
    return user

for exc, code in ((PermissionError, 403), (ValueError, 400), (RuntimeError, 503)):
    app.add_exception_handler(exc, lambda req, e, code=code: JSONResponse({"detail": str(e)}, code))

class Chat(BaseModel):
    message: str = Field(min_length=1, max_length=8000)
    mode: str | None = None
    conversation_id: str | None = None

class Note(BaseModel):
    title: str = Field(min_length=1, max_length=200)
    body: str = Field(min_length=1, max_length=20000)

class Goal(BaseModel):
    goal: str = Field(min_length=3, max_length=2000)

@app.post("/ai/chat")
def chat(b: Chat, u=Depends(current_user)):
    return engine.chat(u["user"], u["role"], b.message, b.mode, b.conversation_id)

@app.get("/ai/history/{conv}")
def history(conv: str, u=Depends(current_user)):
    return engine.store.history(u["user"], conv, 100)

@app.put("/ai/memory/{key}")
def remember(key: str, value: str, u=Depends(current_user)):
    engine.store.run("INSERT OR REPLACE INTO memory VALUES(?,?,?)", u["user"], key[:50], value[:300])
    return {"saved": True}

@app.delete("/ai/memory/{key}")
def forget(key: str, u=Depends(current_user)):
    engine.store.run("DELETE FROM memory WHERE user=? AND key=?", u["user"], key)
    return {"deleted": True}

@app.post("/ai/knowledge")
def add_knowledge(n: Note, u=Depends(current_user)):
    policy.require(u["role"], "teacher", "owner")
    nid = engine.store.run("INSERT INTO knowledge(title,body,author,approved) VALUES(?,?,?,?)",
                           n.title, n.body, u["user"], int(u["role"] == "owner"))
    return {"id": nid, "approved": u["role"] == "owner"}

@app.post("/ai/knowledge/{nid}/approve")
def approve(nid: int, u=Depends(current_user)):
    policy.require(u["role"], "owner")
    if not engine.store.run("UPDATE knowledge SET approved=1 WHERE id=? RETURNING id", nid):
        raise HTTPException(404, "not found")
    return {"id": nid, "approved": True}

@app.get("/ai/monitor")
def monitor(u=Depends(current_user)):
    policy.require(u["role"], "owner")
    q = engine.store.run
    return {"usage": q("SELECT provider,mode,COUNT(*) calls,SUM(chars) chars,AVG(ms) avg_ms FROM usage GROUP BY provider,mode"),
            "errors": q("SELECT provider,detail,ts FROM errors ORDER BY id DESC LIMIT 20")}

@app.post("/ai/dev/propose")
def propose(g: Goal, u=Depends(current_user)):
    return engine.propose(u["user"], u["role"], g.goal)

@app.post("/ai/dev/{wid}/{decision}")
def decide(wid: int, decision: str, u=Depends(current_user)):
    return engine.decide(u["role"], wid, decision)

@app.get("/ai/providers")
def providers(u=Depends(current_user)):
    policy.require(u["role"], "owner")
    o = engine.orch
    return [{"name": p.name, "enabled": o.setting(p)[0], "priority": o.setting(p)[1],
             "today": o.used(p.name, 86400), "month": o.used(p.name, 30 * 86400),
             "blocked_for_students": o.blocked(p, "student")} for p in engine.providers]

@app.post("/ai/providers/{name}")
def set_provider(name: str, enabled: bool, priority: int, u=Depends(current_user)):
    policy.require(u["role"], "owner")
    engine.store.run("INSERT OR REPLACE INTO provider_settings VALUES(?,?,?)", name, int(enabled), priority)
    return {"saved": True}

@app.get("/ai/tasks")
def tasks(u=Depends(current_user)):
    policy.require(u["role"], "owner")
    return engine.store.run("SELECT * FROM tasks ORDER BY id DESC LIMIT 50")

agent = Agent(engine.store)

@app.post("/epai/goals")
def epai_goal(g: Goal, u=Depends(current_user)):
    return agent.submit(u["role"], g.goal)

@app.post("/epai/jobs/{jid}/approve")
def epai_approve(jid: int, u=Depends(current_user)):
    return agent.approve(u["role"], jid)
