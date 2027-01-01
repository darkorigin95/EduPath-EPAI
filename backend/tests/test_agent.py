import pytest
from ai_core.agent import Agent
from ai_core.store import Store

def test_report_runs_and_approval_is_required():
    a = Agent(Store(":memory:"))
    job = a.submit("owner", "report")
    assert job["status"] == "done" and "check_content" in job["result"]
    job = a.submit("owner", "clear errors")
    assert job["status"] == "waiting_approval"
    assert a.approve("owner", job["id"])["status"] == "done"
    assert a.submit("owner", "write a physics lesson")["status"] == "needs_ai_or_new_tool"
    with pytest.raises(PermissionError):
        a.submit("student", "report")
