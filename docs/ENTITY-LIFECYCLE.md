# Entity lifecycle

New static, rig and spray displays carry scoreboard tag `vephilimcosmetic:display`. Startup removes tagged ItemDisplays in loaded worlds only. Death immediately clears active cosmetic effects. Tagged displays reject damage and player interaction. Existing quit/world/respawn/disable cleanup remains.

Runtime QA pending: death/respawn, cross-world teleport, disconnect, restart, external entity removal, chunk unload. Untagged legacy entities are intentionally untouched. No automatic recovery for externally removed entities or unloaded orphan chunks yet. No periodic global entity scan.
