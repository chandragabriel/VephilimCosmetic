# Rendering performance RC9.0

Rig root movement threshold 0.01 blocks / 0.5 degrees; last sent root is retained so small movement accumulates. Paused animation skips sampling when time is unchanged, while validity checks continue. Matrix cache reuses existing matrices. Player cleanup uses bounded slot enumeration rather than copying global keys. Static teleport failure removes the invalid session. Scheduler cadence unchanged (2 ticks).

Runtime benchmark pending: compare baseline and candidate with 10/30/50/100 players, static and animated rigs, idle and moving, record MSPT p50/p95, entity counts, packet rate and allocation profile. No measured TPS improvement claimed. External entity relocation is not corrected until root moves; lifecycle recovery remains RC9.1.
