# EPAI foundation (v0.2)

Owner rules and approvals: policy.py, engine.py. Provider routing and limits: orchestrator.py.
Knowledge, memory, history: store.py. Education content: app/src/main/assets/curriculum.

## Provider settings (AI_PROVIDERS)
A provider is used only if "free": true. Students also need "minors_ok": true.
Set these only after reading that provider's current terms.

## Not built yet
Deployment, permanent database, accounts, research/verification, content generation,
self-upgrade (branches, releases, rollback), Android connection to the server.

## Limits
Flags are set by the owner, not checked automatically. Cooldown is lost on restart.
Use a provider account without billing so that no charge is possible.

## Order
1 Provider rules (this) 2 Permanent database and login 3 Free hosting
4 One approved provider 5 Content generation with owner review 6 Upgrade proposals
