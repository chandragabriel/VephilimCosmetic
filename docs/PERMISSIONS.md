# LuckPerms integration

Uses Bukkit effective permissions, including LuckPerms groups and contexts. No direct LuckPerms API dependency. Equipped cosmetic access is reconciled every 20 ticks; ownership and saved selection are retained. Restoring permission restores the selected cosmetic. Temporary effects and previews are not continuously checked by this reconciliation.

Example config: set a cosmetic's permission to `vephilimcosmetic.cosmetic.dragon_wings`.

```
/lp group vip permission set vephilimcosmetic.use true
/lp group vip permission set vephilimcosmetic.cosmetic.dragon_wings true
```

Grant cosmetic ownership separately via admin wardrobe. Permission alone does not grant ownership. Runtime tests with LuckPerms and context changes remain pending.
