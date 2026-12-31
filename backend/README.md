# EduPath-EPAI: AI Core

## Run
    cd backend
    pip install -r requirements.txt
    export AI_TOKENS='{"CHANGE-ME-long-random":{"user":"owner","role":"owner"}}'
    export AI_PROVIDERS='[{"name":"local","base_url":"http://localhost:11434/v1","model":"YOUR-MODEL","priority":1}]'
    uvicorn main:app --reload

Open http://localhost:8000/docs and send the header `Authorization: Bearer <token>`.
Cloud providers: add `"key_env":"MY_KEY"` and set MY_KEY in the environment. Never commit keys.
`capabilities` may list: education, reasoning, coding, general.

## Where each part lives
| Part | File |
|---|---|
| Core engine, context, response, fallback, error logging, usage limit | ai_core/engine.py |
| Workflow manager, development assistant (plans only) | ai_core/engine.py |
| Modes, permissions, task router | ai_core/policy.py |
| Provider manager, model selector | ai_core/providers.py |
| Memory, knowledge base, history, monitoring data | ai_core/store.py |
| Tools | ai_core/tools.py |

## Limits of this first version
- SQLite, not yet PostgreSQL.
- Token login is temporary; replace it with real accounts before real users.
- Keyword routing and knowledge search (Amharic matching is basic).
- Error detection catches failed or empty replies, not wrong facts.
- The development assistant does not edit or deploy code.
- Tested with fake providers, not a real model.
