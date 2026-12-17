package id.vephilim.cosmetic;
import org.bukkit.plugin.java.JavaPlugin;
public final class VephilimCosmetic extends JavaPlugin {
    private final CosmeticRegistry registry = new CosmeticRegistry();
    public CosmeticRegistry registry() { return registry; }
    @Override public void onEnable() {
        for (String name : new String[]{"cosmetic", "cosmeticadmin"}) {
            java.util.Objects.requireNonNull(getCommand(name)).setExecutor((sender, command, label, args) -> {
                sender.sendMessage("VephilimCosmetic RC1 | Registry: " + registry.size() + " | Rendering not implemented");
                return true;
            });
        }
        getLogger().info("Core registry initialized.");
    }
}
