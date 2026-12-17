# RC7 advanced cosmetics QA

Runtime acceptance is pending on Paper 1.21.11 / Java 21. CI is not a substitute.

- Aura and trail: equip together; verify stationary trail suppression, sneak/invisibility, teleport and world changes.
- Balloon and pet: verify offsets, model editor, ItemsAdder pack reload, death, logout, chunk transitions and shutdown cleanup.
- Emote and spray: verify ownership, permission, cooldown, GUI left/right click, command activation, no persistent equip or preset entries.
- Spray: verify owner-only visibility with two clients, wall orientation, expiry, no block changes.
- Test permission revocation, invalid config, vanished players and entity counts before/after repeated equip cycles.
- Measure MSPT and entity counts with representative concurrent players; verify Java and Bedrock separately.

Known limitations: particle-only emotes, static pet models, owner-only sprays, no region integration, no measured runtime performance.
