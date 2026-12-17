# Storage hardening

Unchanged snapshots skip writes and preserve previous backup. Changed snapshots are bounded to 4 MiB, forced to disk before atomic replacement. Backup is also staged, forced and atomically replaced. Existing invalid primary data fails closed. No automatic restore. Directory fsync is not implemented; power-loss durability is not guaranteed. Single process/local filesystem required.

Async writes deferred: existing callers depend on synchronous success for ownership, purchases and API events. No dirty queue or shutdown flush added. Benchmark changed-write latency before enabling purchases. Tests cover unchanged backup and oversized input; CI/runtime results pending.
