"""EPAI task engine: plan -> permission check -> execute -> verify -> retry -> report."""
import json
from pathlib import Path
from . import policy

CURRICULUM = Path(__file__).resolve().parents[2] / "app/src/main/assets/curriculum"

def _load(p):
    return json.loads(p.read_text(encoding="utf-8"))

def check_content(store):
    problems, files = [], sorted((CURRICULUM / "courses").glob("*.json"))
    for f in files:
        d = _load(f)
        modern = d.get("modules", [])
        for m in modern:
            for t in m["topics"]:
                types = {q["type"] for q in t["questions"]}
                if types != {"mc", "short", "tf"}:
                    problems.append(f"{f.stem}/{t['id']}: missing question type")
                for q in t["questions"]:
                    if q["type"] == "mc" and not (len(q["options"]) == 4 and 0 <= q["answer"] < 4):
                        problems.append(f"{f.stem}/{t['id']}: bad multiple choice")
        old = d.get("units", [])[len(modern):]
        if old:
            problems.append(f"{f.stem}: {len(old)} units still in old format")
    return {"files": len(files), "problems": problems}

def coverage(store):
    index = _load(CURRICULUM / "index.json")
    wanted = {c[0] for y in index["years"] for p in y["programs"] for s in p["semesters"] for c in s}
    have = {f.stem for f in (CURRICULUM / "courses").glob("*.json")}
    return {"ready": sorted(wanted & have), "missing": sorted(wanted - have)}

def usage(store):
    return {"attempts": store.run("SELECT provider,status,COUNT(*) n FROM tasks GROUP BY provider,status")}

def clear_errors(store):
    store.run("DELETE FROM errors")
    return {"cleared": True}

# name: (function, needs owner approval, words that select it)
ACTIONS = {
    "check_content": (check_content, False, ("check", "quality", "report")),
    "coverage": (coverage, False, ("coverage", "missing", "report")),
    "usage": (usage, False, ("usage", "cost", "report")),
    "clear_errors": (clear_errors, True, ("clear errors",)),
}

class Agent:
    def __init__(self, store):
        self.store = store
        store.run("CREATE TABLE IF NOT EXISTS jobs(id INTEGER PRIMARY KEY, goal TEXT, plan TEXT, status TEXT, result TEXT)")

    def plan(self, goal):
        low = goal.lower()
        return [n for n, (_, _, words) in ACTIONS.items() if any(w in low for w in words)]

    def submit(self, role, goal):
        policy.require(role, "owner")
        steps = self.plan(goal)
        status = "planned" if steps else "needs_ai_or_new_tool"
        jid = self.store.run("INSERT INTO jobs(goal,plan,status,result) VALUES(?,?,?,'{}')", goal, json.dumps(steps), status)
        if not steps:
            return self.get(jid)
        if any(ACTIONS[s][1] for s in steps):
            self._set(jid, "waiting_approval", {})
            return self.get(jid)
        return self._execute(jid)

    def approve(self, role, jid):
        policy.require(role, "owner")
        if self.get(jid)["status"] != "waiting_approval":
            raise ValueError("job is not waiting for approval")
        return self._execute(jid)

    def _set(self, jid, status, result):
        self.store.run("UPDATE jobs SET status=?, result=? WHERE id=?", status, json.dumps(result), jid)

    def _execute(self, jid, retries=2):
        results, status = {}, "done"
        for step in self.get(jid)["plan"]:
            for _ in range(retries):
                try:
                    out = ACTIONS[step][0](self.store)
                    if not isinstance(out, dict):
                        raise ValueError("unverified result")
                    results[step] = out
                    break
                except Exception as e:
                    results[step] = {"error": type(e).__name__}
            if "error" in results[step]:
                status = "failed"
        self._set(jid, status, results)
        return self.get(jid)

    def get(self, jid):
        rows = self.store.run("SELECT * FROM jobs WHERE id=?", jid)
        if not rows:
            raise ValueError("no such job")
        row = rows[0]
        return {**row, "plan": json.loads(row["plan"]), "result": json.loads(row["result"])}
