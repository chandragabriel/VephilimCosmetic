# Security hardening

Shared 200ms per-player cooldown for commands, wardrobe toggle and preview; cleared on quit/disable. Explicit command permissions. Grant/equip commands route through persisted API; wardrobe equip checks region and rolls back on save failure. Clear command rolls back on failure. Trusted plugin API is not sandboxed. Preview remains intentionally available for locked models. Existing rig import bounds and inventory cancellation remain unchanged.

Not a comprehensive security audit. Admin GUI/preset rate limiting, recursive provider callbacks, durable economy recovery, model resource budget and live inventory exploit tests remain pending. No runtime or penetration testing claimed.
