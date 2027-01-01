# EPAI blueprint

## Rule
EPAI orchestrates. The owner decides. Offline learning must work without EPAI's server.

## Flow
goal -> plan -> permission -> (owner approval) -> execute -> verify -> retry -> report

## Components and files (backend/ai_core)
| Component | File | State |
|---|---|---|
| Autonomous and planning engine, workflow | agent.py | basic, rule-based |
| Provider and model manager, usage and cost | orchestrator.py, providers.py | basic |
| Knowledge and memory | store.py | SQLite, temporary |
| Security and permissions | policy.py | temporary token login |
| Content engine | app/.../curriculum | offline, hand-authored |
| Quality verification | agent.check_content | structure only, not facts |
| Feedback and improvement | not built | later |

## Subsystem interface
A subsystem connects by adding actions to ACTIONS: a function(store) returning a dict,
a flag for owner approval, and the words that select it.
| Subsystem | Actions | State |
|---|---|---|
| Curriculum | check_content, coverage | built |
| Providers and cost | usage | built |
| Maintenance | clear_errors | built, needs approval |
| Accounts, progress, admin, community, study focus, web | to be added | not built |

## Structure
app/ (Android)  backend/ (EPAI, API, tests)  docs/  .github/workflows/
web/ is added when the web app starts.

## Roadmap
1 Foundation (this)  2 One approved free model, output checks
3 Supabase memory and login, hosting  4 Content drafts, owner review
5 Platform actions and web  6 Feedback, monitoring, upgrade proposals

## Needs future work or better technology
Reliable fact checking, unsupervised code changes, AGI/ASI.
