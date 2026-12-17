# Migration core

Internal Java API only in this candidate. No command or GUI yet. Use normalized schema 1 JSON: `{ "schema": 1, "players": { "<uuid>": ["demo_hat"] } }`.

Plan validates registered IDs and merges ownership without changing equipped selections. Apply requires a new backup directory and checks stale snapshots before writing. Run only with server stopped or exclusive access to storage. Backups are logical snapshots, not byte-identical copies. A failure during multi-player apply may leave partial progress; rerun planning after inspection. No cross-player atomicity. Direct HMCCosmetics, MagicCosmetics and CosmeticCore adapters require verified export formats and are not included yet.
