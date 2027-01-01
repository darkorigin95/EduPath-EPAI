"""Core engine: route, permit, build context, call with fallback, record."""
import time, uuid
from . import policy, tools
from .orchestrator import Orchestrator

class Engine:
    def __init__(self, store, providers, daily_limit=100):
        self.store, self.providers, self.daily_limit = store, providers, daily_limit
        self.orch = Orchestrator(store)

    def context(self, user, conv, mode, text, hits):
        system = policy.MODES[mode][1]
        mem = self.store.run("SELECT key,value FROM memory WHERE user=?", user)
        if mem:
            system += "\nUser notes: " + "; ".join(f"{m['key']}={m['value']}" for m in mem)[:1000]
        if hits:
            system += "\nApproved material:\n" + "\n".join(f"{h['title']}: {h['body'][:1500]}" for h in hits)
        return [{"role": "system", "content": system}, *self.store.history(user, conv),
                {"role": "user", "content": text}]

    def chat(self, user, role, text, mode=None, conv=None):
        mode = mode or policy.route(text, role)
        policy.check_mode(role, mode)
        used = self.store.run("SELECT COUNT(*) n FROM usage WHERE user=? AND ts>?", user, time.time() - 86400)[0]["n"]
        if used >= self.daily_limit:
            raise PermissionError("daily AI limit reached")
        conv, start = conv or uuid.uuid4().hex, time.time()
        hits, answer, name, source = self.store.search(text), None, "offline", "ai_generated"
        if text.startswith("calc:"):
            answer, name, source = str(tools.calculate(text[5:].strip())), "calculator", "tool"
        else:
            messages = self.context(user, conv, mode, text, hits)
            for p in self.orch.candidates(self.providers, policy.MODES[mode][0], role):
                try:
                    out = p.complete(messages)
                    if not out or not out.strip():
                        raise ValueError("empty response")
                    answer, name = out, p.name
                    self.orch.record(user, mode, p.name, "done")
                    break
                except Exception as e:  # log it, then try the next provider
                    self.orch.failed(user, mode, p.name, e)
                    self.store.run("INSERT INTO errors(provider,detail,ts) VALUES(?,?,?)", p.name, type(e).__name__, time.time())
        if answer is None:
            source = "knowledge_base" if hits else "unavailable"
            answer = "\n\n".join(f"{h['title']}: {h['body']}" for h in hits) or \
                     "AI is unavailable and no approved material matches."
        self.store.add_message(user, conv, "user", text)
        self.store.add_message(user, conv, "assistant", answer)
        self.store.run("INSERT INTO usage(user,provider,mode,chars,ms,ts) VALUES(?,?,?,?,?,?)",
                       user, name, mode, len(text) + len(answer), int((time.time() - start) * 1000), start)
        return {"answer": answer, "mode": mode, "provider": name, "source": source,
                "official": False, "conversation_id": conv,
                "references": [h["title"] for h in hits]}

    # Workflow manager + development assistant: AI proposes, the owner decides.
    def propose(self, user, role, goal):
        policy.require(role, "owner")
        res = self.chat(user, role, f"Write a numbered development plan for: {goal}", mode="maintenance")
        if res["source"] != "ai_generated":
            raise RuntimeError("no AI provider available to write a plan")
        wid = self.store.run("INSERT INTO workflows(user,goal,plan,status) VALUES(?,?,?,'pending_approval')", user, goal, res["answer"])
        return {"id": wid, "plan": res["answer"], "status": "pending_approval"}

    def decide(self, role, wid, decision):
        policy.require(role, "owner")
        if decision not in ("approved", "rejected", "postponed"):
            raise ValueError("invalid decision")
        rows = self.store.run("UPDATE workflows SET status=? WHERE id=? AND status IN ('pending_approval','postponed') RETURNING id", decision, wid)
        if not rows:
            raise ValueError("no open workflow with that id")
        return {"id": wid, "status": decision}
