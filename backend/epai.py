"""Run EPAI from the command line: python epai.py "report" """
import json, sys
from ai_core.agent import Agent
from ai_core.store import Store

job = Agent(Store(":memory:")).submit("owner", " ".join(sys.argv[1:]) or "report")
print(json.dumps(job, indent=2, ensure_ascii=False))
sys.exit(1 if job["status"] == "failed" else 0)
