# Character integration

Optional PlaceholderAPI-based requirements. No direct dependency on Profile, Races or Classes. Configure only placeholders verified with `/papi parse me <placeholder>` on your installed versions. Example below uses illustrative placeholder names, not verified provider identifiers.

```yaml
character-requirements:
  dragon_wings:
    race:
      placeholder: '%example_race%'
      allowed: [dragon]
    class:
      placeholder: '%example_class%'
      allowed: [mage, warrior]
```

All rules must match; values within a rule are alternatives. Missing provider or unresolved placeholder denies access. Existing ownership is retained. Applies to equip, purchase, preset and temporary activation; equipped rendering reconciles every 20 ticks. Preview remains a separate demonstration path. No default requirements. Economy uses the existing Vault provider, not the NPC shop API. Direct SDK integration and live provider verification remain pending.
