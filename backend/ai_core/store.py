"""Memory, knowledge base, history, usage, errors and workflows (SQLite)."""
import re, sqlite3, threading, time

SCHEMA = """
CREATE TABLE IF NOT EXISTS tasks(id INTEGER PRIMARY KEY, user TEXT, mode TEXT, provider TEXT, status TEXT, detail TEXT, ts REAL);
CREATE TABLE IF NOT EXISTS provider_settings(name TEXT PRIMARY KEY, enabled INTEGER, priority INTEGER);
CREATE TABLE IF NOT EXISTS history(id INTEGER PRIMARY KEY, user TEXT, conv TEXT, role TEXT, content TEXT, ts REAL);
CREATE TABLE IF NOT EXISTS memory(user TEXT, key TEXT, value TEXT, PRIMARY KEY(user,key));
CREATE TABLE IF NOT EXISTS knowledge(id INTEGER PRIMARY KEY, title TEXT, body TEXT, author TEXT, approved INTEGER);
CREATE TABLE IF NOT EXISTS usage(id INTEGER PRIMARY KEY, user TEXT, provider TEXT, mode TEXT, chars INTEGER, ms INTEGER, ts REAL);
CREATE TABLE IF NOT EXISTS errors(id INTEGER PRIMARY KEY, provider TEXT, detail TEXT, ts REAL);
CREATE TABLE IF NOT EXISTS workflows(id INTEGER PRIMARY KEY, user TEXT, goal TEXT, plan TEXT, status TEXT);
"""

class Store:
    def __init__(self, path="edupath_ai.db"):
        self.db = sqlite3.connect(path, check_same_thread=False)
        self.db.row_factory = sqlite3.Row
        self.lock = threading.Lock()
        self.db.executescript(SCHEMA)

    def run(self, sql, *args):
        with self.lock:
            cur = self.db.execute(sql, args)
            rows = [dict(r) for r in cur.fetchall()]
            self.db.commit()
            return rows if cur.description else cur.lastrowid

    def add_message(self, user, conv, role, content):
        self.run("INSERT INTO history(user,conv,role,content,ts) VALUES(?,?,?,?,?)", user, conv, role, content, time.time())

    def history(self, user, conv, limit=10):
        rows = self.run("SELECT role,content FROM history WHERE user=? AND conv=? ORDER BY id DESC LIMIT ?", user, conv, limit)
        return rows[::-1]

    def search(self, query, limit=3):
        words = {w for w in re.findall(r"\w+", query.lower()) if len(w) > 2}
        scored = []
        for row in self.run("SELECT * FROM knowledge WHERE approved=1"):
            score = len(words & set(re.findall(r"\w+", (row["title"] + " " + row["body"]).lower())))
            if score:
                scored.append((score, row["id"], row))
        return [r for _, _, r in sorted(scored, reverse=True)[:limit]]
