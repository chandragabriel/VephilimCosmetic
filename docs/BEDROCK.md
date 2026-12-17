# Bedrock compatibility

Optional Floodgate or Geyser-Spigot detection. `%vephilimcosmetic_platform%` returns JAVA, BEDROCK or UNKNOWN. Unknown leaves existing rendering unchanged.

Optional root config:

```yaml
bedrock-fallbacks:
  animated_wings: ELYTRA
  demo_hat: GOLDEN_HELMET
  demo_spray: PAPER
```

Fallback applies to the cosmetic owner, not per viewer. Java observers also see the fallback when a Bedrock owner uses it. ItemDisplay translation and custom resource pack mapping depend on Geyser; no automatic Bedrock pack conversion or guaranteed display support. Test with actual Java and Bedrock clients before release.
