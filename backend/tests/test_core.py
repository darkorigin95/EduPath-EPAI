import json, os
os.environ["AI_DB"] = ":memory:"
os.environ["AI_TOKENS"] = json.dumps({"s": {"user": "sam", "role": "student"}, "o": {"user": "own", "role": "owner"},
                                      "t": {"user": "tea", "role": "teacher"}})
from fastapi.testclient import TestClient
import main

c = TestClient(main.app)
def auth(t): return {"Authorization": f"Bearer {t}"}

class Fake:
    free = minors_ok = True
    def __init__(self, name, priority, fail=False):
        self.name, self.priority, self.fail, self.capabilities = name, priority, fail, set()
    def complete(self, messages):
        if self.fail: raise TimeoutError
        return "ok"

def test_auth_and_permissions():
    assert c.post("/ai/chat", json={"message": "hi"}).status_code == 401
    assert c.post("/ai/chat", json={"message": "hi", "mode": "administration"}, headers=auth("s")).status_code == 403
    assert c.get("/ai/monitor", headers=auth("s")).status_code == 403

def test_knowledge_needs_approval_and_works_offline():
    main.engine.providers = []
    n = c.post("/ai/knowledge", json={"title": "Osmosis", "body": "Water crosses a membrane."}, headers=auth("t")).json()
    ask = lambda: c.post("/ai/chat", json={"message": "What is osmosis?"}, headers=auth("s")).json()
    assert ask()["source"] == "unavailable"
    c.post(f"/ai/knowledge/{n['id']}/approve", headers=auth("o"))
    assert ask()["source"] == "knowledge_base"

def test_fallback_history_privacy_and_calculator():
    main.engine.providers = [Fake("bad", 1, True), Fake("good", 2)]
    r = c.post("/ai/chat", json={"message": "hello"}, headers=auth("s")).json()
    assert r["provider"] == "good"
    url = f"/ai/history/{r['conversation_id']}"
    assert len(c.get(url, headers=auth("s")).json()) == 2
    assert c.get(url, headers=auth("t")).json() == []
    assert c.post("/ai/chat", json={"message": "calc: 2+3*4"}, headers=auth("s")).json()["answer"] == "14"
    assert c.post("/ai/chat", json={"message": "calc: __import__('os')"}, headers=auth("s")).status_code == 400

def test_owner_approval_workflow():
    main.engine.providers = [Fake("good", 1)]
    w = c.post("/ai/dev/propose", json={"goal": "add quizzes"}, headers=auth("o")).json()
    assert w["status"] == "pending_approval"
    assert c.post(f"/ai/dev/{w['id']}/approved", headers=auth("s")).status_code == 403
    assert c.post(f"/ai/dev/{w['id']}/approved", headers=auth("o")).status_code == 200
    assert c.post(f"/ai/dev/{w['id']}/rejected", headers=auth("o")).status_code == 400

def test_free_and_minor_rules():
    paid, adult = Fake("paid", 1), Fake("adult", 2)
    paid.free, adult.minors_ok = False, False
    main.engine.providers = [paid, adult]
    ask = lambda t: c.post("/ai/chat", json={"message": "hi"}, headers=auth(t)).json()["provider"]
    assert ask("s") == "offline"
    assert ask("t") == "adult"

def test_owner_can_disable_and_limit():
    p = Fake("lim", 1); p.daily_limit = 1
    main.engine.providers = [p]
    ask = lambda: c.post("/ai/chat", json={"message": "hi"}, headers=auth("s")).json()["provider"]
    assert [ask(), ask()] == ["lim", "offline"]
    p.daily_limit = 99
    assert c.post("/ai/providers/lim?enabled=false&priority=1", headers=auth("o")).status_code == 200
    assert ask() == "offline"
    assert c.get("/ai/tasks", headers=auth("s")).status_code == 403
