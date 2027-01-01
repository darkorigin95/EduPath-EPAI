"""Provider manager and model selector."""
import json, os
import httpx

class OpenAICompatible:
    """Any server with a /chat/completions endpoint, local or cloud."""
    def __init__(self, name, base_url, model, key_env="", capabilities=(), priority=10,
                 free=False, minors_ok=False, daily_limit=50, monthly_limit=1000):
        self.free, self.minors_ok = free, minors_ok
        self.daily_limit, self.monthly_limit = daily_limit, monthly_limit
        self.name, self.base_url, self.model = name, base_url.rstrip("/"), model
        self.key_env, self.capabilities, self.priority = key_env, set(capabilities), priority

    def complete(self, messages):
        key = os.getenv(self.key_env, "") if self.key_env else ""
        headers = {"Authorization": f"Bearer {key}"} if key else {}
        r = httpx.post(f"{self.base_url}/chat/completions", headers=headers,
                       json={"model": self.model, "messages": messages}, timeout=60)
        r.raise_for_status()
        return r.json()["choices"][0]["message"]["content"]

def load_providers():
    return [OpenAICompatible(**p) for p in json.loads(os.getenv("AI_PROVIDERS", "[]"))]

def select(providers, capability):
    """Matching capability first, then lowest priority number."""
    return sorted(providers, key=lambda p: (capability not in p.capabilities, p.priority))
