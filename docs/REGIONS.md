# WorldGuard region restrictions

Add at the root of config.yml:

```yaml
region-restrictions:
  spawn: [SPRAY, EMOTE]
  pvp_arena: [AURA, TRAIL, PET, WINGS]
  restricted: [ALL]
```

Rules combine across overlapping regions and match region IDs across worlds. No rules means no restriction. When rules exist but WorldGuard lookup is unavailable, all configured restricted slots are denied globally as a conservative fallback. Region changes reconcile once per second; ownership and selected outfits are preserved. Spray checks both player and target block. This uses reflection, not custom WorldGuard flags. Runtime verification with WorldGuard remains pending.
