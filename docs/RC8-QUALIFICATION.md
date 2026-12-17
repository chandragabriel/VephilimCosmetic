# RC8 integration qualification

Source audit: optional dependencies declared; service registration and cleanup present; platform placeholder wired; character eligibility on equip and purchase. RC8.8 adds explicit `economy-purchases.enabled: true` opt-in (default false), decimal price validation and periodic platform reconciliation.

Runtime checklist (NOT RUN): standalone boot; ItemsAdder reload; PAPI expansion; LuckPerms change; Vault successful/failed/refund transaction; WorldGuard crossing and spray target; Java/Bedrock clients; actual character placeholders; API service lookup and event; restart and cleanup.

Release blockers: durable purchase journal and reconciliation, migration command and verified adapters, unified events, actual client/server tests, measured MSPT and storage latency. CI green does not establish runtime readiness. Keep purchases disabled until transaction recovery qualification. No direct SDK or per-viewer Bedrock mapping claimed.
