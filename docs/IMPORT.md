# Cosmetic import

## Static ItemsAdder models
Install the model and texture using ItemsAdder's own resource pack workflow. Confirm the custom item resolves before registering it.
Use /cosmeticadmin > Register ItemsAdder or /cosmeticadmin registeria black_glasses FACE vephilim:black_glasses.
Supported static slots: HAT, FACE, BACKPACK, WINGS, HAND.
Grant ownership using Manage Players.

## Animated Blockbench models
Use tools/bbmodel_import.py (run with --help for arguments). The converter supports flat and nested groups (up to 64 total, including pivot-only groups), unrotated cuboids, one embedded PNG and numeric rotation animation (linear or Catmull-Rom). Rotated bind poses, rotated cubes, expression channels, mesh geometry and translation/scale animation are unsupported. The input requires inline Blockbench 4.5 group metadata; group UUIDs alone are insufficient. Install the generated assets in the resource pack delivered to Java clients.
Copy rig.json to plugins/VephilimCosmetic/cosmetics/wings/<id>/rig.json.
Optionally add cosmetic.yml alongside it:

```yaml
animation: idle
slot: WINGS
permission: vephilimcosmetic.use
```

Without the manifest, the first animation is selected, slot WINGS and default use permission apply. Animated BACKPACK is also supported, with the same root offset as WINGS. Select Import Models in /cosmeticadmin and click the candidate. Valid folders are also loaded at startup. Refresh with /cosmeticadmin reloadrig <id> or use /cosmeticadmin reload to rescan the catalog. Legacy rigs/animated_wings retains the kepak requirement.

Resource pack distribution and Bedrock model mapping are external responsibilities. A successful rig import validates metadata, not whether every client has the matching textures and models. Runtime visual testing is required.


## RC11 nested rig example

Run `python3 tools/bbmodel_import.py wings.bbmodel out --name sayap_baru`. Merge `out/assets/` into the deployed Java resource pack, copy `out/rig.json` to the folder above and redistribute the pack. Each group pivot is exported relative to its parent. Empty groups remain in the hierarchy without spawning a display entity. Rig files are limited to 4,000,000 bytes. Conversion does not verify the pack installed on a client.
