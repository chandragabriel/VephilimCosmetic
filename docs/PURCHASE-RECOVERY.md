# Purchase recovery

Purchases remain disabled by default. Per-player latest transaction journal in purchase-journal/<uuid>.json. PREPARED is written before Vault call; WITHDRAWN after success; COMPLETED after ownership save; REJECTED on explicit provider rejection. Pending or invalid journal blocks new purchases across restart. No automatic refund or retry. Completed/rejected entries can be replaced by next purchase; this is not full audit history.

For unresolved entries, stop server, back up player data and journal, inspect provider ledger and ownership, reconcile manually with verified evidence before archiving journal. Never infer payment from PREPARED alone. No admin resolution GUI, automatic recovery, provider idempotency, directory fsync or runtime fault injection yet. Keep purchases disabled pending qualification.
