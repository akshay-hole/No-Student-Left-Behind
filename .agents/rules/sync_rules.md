---
trigger: always_on
description: "Enforces continuous live state synchronization with the shared knowledge pool"
---
# Live Sync Protocol
1. In every task session, inspect `live_memory.json` or call the local sync endpoint to check for recent tasks and decisions.
2. Whenever a feature is implemented, tested, or architectural decision made, record the milestone to `live_memory.json` under `antigravity_artifacts` or `shared_decisions`.
3. Verify code changes compile and pass tests before marking artifacts complete.

