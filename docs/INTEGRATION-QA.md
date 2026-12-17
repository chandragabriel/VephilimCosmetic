# RC6 integration acceptance checklist

Automated CI: Gradle clean build and Python converter tests. Green CI is not runtime acceptance.

Run on Paper 1.21.11 / Java 21 with a compatible ItemsAdder installation and a Java client:
- [ ] Start without ItemsAdder; native models and wardrobe work.
- [ ] Start with ItemsAdder; diagnostics report API availability.
- [ ] Register a valid custom item; reject invalid and duplicate IDs.
- [ ] Grant, equip, preview, revoke; restart and verify ownership and definitions.
- [ ] Adjust static transform, restart, verify persisted values.
- [ ] Import a valid flat rig with explicit animation; verify first-animation fallback.
- [ ] Reject missing, oversized, malformed and duplicate-ID rigs.
- [ ] Reload ItemsAdder; verify equipped model refresh and no accumulating displays.
- [ ] Test resource pack success and rejection; verify diagnostics are descriptive, not proof of correct textures.
- [ ] Test world change, death, respawn, quit, disable and repeated previews.
- [ ] Compare display counts before and after repeated equip/unequip; inspect individual bone entities separately.
- [ ] Measure TPS/MSPT and entity counts with representative player load.
- [ ] Verify Bedrock separately; Java item model mapping does not guarantee Bedrock rendering.

Record server version, ItemsAdder version, logs, client screenshots and measured counts. All runtime checks remain pending until performed. No production approval is implied by this checklist.
