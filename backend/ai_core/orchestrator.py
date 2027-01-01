"""Provider rules: free only, safe for minors, owner control, limits and cooldown."""
import time

COOLDOWN = 300  # seconds to rest a provider after a rate limit

class Orchestrator:
    def __init__(self, store):
        self.store, self.resting = store, {}

    def setting(self, p):
        rows = self.store.run("SELECT enabled,priority FROM provider_settings WHERE name=?", p.name)
        return (bool(rows[0]["enabled"]), rows[0]["priority"]) if rows else (True, p.priority)

    def used(self, name, seconds):
        return self.store.run("SELECT COUNT(*) n FROM tasks WHERE provider=? AND ts>?",
                              name, time.time() - seconds)[0]["n"]

    def blocked(self, p, role):
        """Why this provider may not be used, or None."""
        if not getattr(p, "free", False): return "not confirmed free"
        if role == "student" and not getattr(p, "minors_ok", False): return "not approved for minors"
        if not self.setting(p)[0]: return "disabled by owner"
        if self.resting.get(p.name, 0) > time.time(): return "cooling down"
        if self.used(p.name, 86400) >= getattr(p, "daily_limit", 50): return "daily limit"
        if self.used(p.name, 30 * 86400) >= getattr(p, "monthly_limit", 1000): return "monthly limit"
        return None

    def candidates(self, providers, capability, role):
        ok = [p for p in providers if not self.blocked(p, role)]
        return sorted(ok, key=lambda p: (capability not in p.capabilities, self.setting(p)[1]))

    def record(self, user, mode, provider, status, detail=""):
        self.store.run("INSERT INTO tasks(user,mode,provider,status,detail,ts) VALUES(?,?,?,?,?,?)",
                       user, mode, provider, status, detail, time.time())

    def failed(self, user, mode, provider, error):
        response = getattr(error, "response", None)
        if getattr(response, "status_code", None) == 429:
            self.resting[provider] = time.time() + COOLDOWN
        self.record(user, mode, provider, "failed", type(error).__name__)
