# Cosmetic import

## Static ItemsAdder models
Install the model and texture using ItemsAdder's own resource pack workflow. Confirm the custom item resolves before registering it.
Use /cosmeticadmin > Register ItemsAdder or /cosmeticadmin registeria black_glasses FACE vephilim:black_glasses.
Supported static slots: HAT, FACE, BACKPACK, WINGS, HAND.
Grant ownership using Manage Players.

## Animated Blockbench models
Use tools/bbmodel_import.py (run with --help for arguments). The converter supports flat root bones, unrotated cuboids, embedded PNG and rotation animation. Install the generated assets in the resource pack delivered to Java clients.
Copy rig.json to plugins/VephilimCosmetic/imported-rigs/<id>/rig.json.
Optionally add cosmetic.yml alongside it:

```yaml
animation: idle
slot: WINGS
permission: vephilimcosmetic.use
```

Without the manifest, the first animation is selected, slot WINGS and default use permission apply. Animated BACKPACK is also supported, with the same root offset as WINGS. Select Import Models in /cosmeticadmin and click the candidate. Valid folders are also loaded at startup. Existing registered IDs cannot be replaced live. Legacy rigs/animated_wings retains the kepak requirement.

Resource pack distribution and Bedrock model mapping are external responsibilities. A successful rig import validates metadata, not whether every client has the matching textures and models. Runtime visual testing is required.
