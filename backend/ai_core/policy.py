"""Mode manager, permission manager and task router."""
import re

# mode: (capability, system prompt, router keywords)
MODES = {
    "education": ("education", "You are a patient tutor. Explain step by step in the user's language.", ()),
    "reasoning": ("reasoning", "Reason carefully and state assumptions.", ("why", "prove", "analyze")),
    "coding": ("coding", "Give working code and say what is untested.", ("code", "bug", "python", "kotlin")),
    "research": ("reasoning", "Separate facts from uncertainty. Never invent references.", ("research", "thesis", "reference")),
    "testing": ("coding", "Design test cases, including failures.", ("unit test", "test case")),
    "administration": ("general", "Assist with administration. Recommend; never decide.", ("enrollment", "pricing")),
    "maintenance": ("coding", "Diagnose system problems and propose safe fixes.", ("server error", "deploy")),
}

ROLE_MODES = {
    "student": {"education", "reasoning", "coding", "research"},
    "teacher": {"education", "reasoning", "coding", "research", "testing"},
    "owner": set(MODES),
}

def route(text, role):
    low = text.lower()
    for mode, (_, _, words) in MODES.items():
        if mode in ROLE_MODES[role] and any(re.search(rf"\b{re.escape(w)}\b", low) for w in words):
            return mode
    return "education"

def check_mode(role, mode):
    if mode not in MODES:
        raise ValueError("unknown mode")
    if mode not in ROLE_MODES.get(role, set()):
        raise PermissionError(f"{role} cannot use {mode} mode")

def require(role, *allowed):
    if role not in allowed:
        raise PermissionError("not permitted for your role")
