package id.vephilim.cosmetic;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import java.util.*;
import java.io.IOException;
public final class VephilimCosmetic extends JavaPlugin implements Listener {
    private final CosmeticRegistry registry = new CosmeticRegistry();
    private final Map<UUID,PlayerCosmetics> players = new HashMap<>();
    private PlayerDataStore store;
    private final DisplayRenderer renderer = new DisplayRenderer();
    public DisplayRenderer renderer() { return renderer; }
    public CosmeticRegistry registry() { return registry; }
    public Optional<PlayerCosmetics> playerState(UUID id) {
        if (!org.bukkit.Bukkit.isPrimaryThread()) throw new IllegalStateException("Main thread required");
        return Optional.ofNullable(players.get(id));
    }
    @Override public void onEnable() {
        store = new PlayerDataStore(getDataFolder().toPath().resolve("players"));
        getServer().getPluginManager().registerEvents(this,this);
        getServer().getScheduler().runTaskTimer(this, renderer::tick, 2L, 2L);
        for (var player : getServer().getOnlinePlayers()) load(player.getUniqueId());
        for (String name : new String[]{"cosmetic", "cosmeticadmin"}) {
            Objects.requireNonNull(getCommand(name)).setExecutor((sender, command, label, args) -> {
                sender.sendMessage("VephilimCosmetic RC1 | Registry: " + registry.size() + " | Rendering not implemented");
                return true;
            });
        }
        getServer().getScheduler().runTaskTimer(this, () -> {
            for (UUID id : List.copyOf(players.keySet())) {
                if (save(id) && getServer().getPlayer(id) == null) players.remove(id);
            }
        }, 1200L, 1200L);
    }
    private void load(UUID id) {
        if (players.containsKey(id)) return;
        try { players.put(id, PlayerCosmetics.restore(store.load(id))); }
        catch (IOException e) { getLogger().log(java.util.logging.Level.SEVERE,"Player cosmetics unavailable: "+id,e); }
    }
    private boolean save(UUID id) {
        var state = players.get(id);
        if (state == null) return true;
        try { store.save(id,state.snapshot()); return true; }
        catch (IOException e) { getLogger().log(java.util.logging.Level.SEVERE,"Cannot save cosmetics: "+id,e); return false; }
    }
    @EventHandler public void join(PlayerJoinEvent event) { load(event.getPlayer().getUniqueId()); }
    @EventHandler public void quit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        renderer.hideAll(id);
        if (save(id)) players.remove(id);
    }
    @Override public void onDisable() {
        renderer.close();
        if (store != null) for (UUID id : List.copyOf(players.keySet())) save(id);
        players.clear();
    }
}
