# Developer API

Compile against VephilimCosmetic (compileOnly), declare depend or softdepend. On the server main thread:

```java
var api = Bukkit.getServicesManager().load(CosmeticApi.class);
if (api != null) {
    var result = api.change(player.getUniqueId(), "demo_hat", CosmeticApi.Action.GRANT);
}
```

Package: id.vephilim.cosmetic. Trusted server plugins only. Online loaded players only. Snapshot is immutable. GRANT/REVOKE are privileged server operations; EQUIP checks ownership, permission, character and region. No temporary effect activation. SUCCESS means persisted; UNCHANGED is idempotent. CosmeticChangeEvent fires after successful API mutations only, not existing GUI/command/purchase paths. Non-cancellable. Runtime service integration and unified events remain pending.
