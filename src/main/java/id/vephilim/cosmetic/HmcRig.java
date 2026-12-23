package id.vephilim.cosmetic;

import com.google.gson.Gson;
import com.hibiscusmc.hmccosmetics.api.HMCCosmeticsAPI;
import com.hibiscusmc.hmccosmetics.cosmetic.CosmeticSlot;
import com.hibiscusmc.hmccosmetics.cosmetic.types.CosmeticBackpackType;
import com.hibiscusmc.hmccosmetics.user.CosmeticUser;
import org.bukkit.*;
import org.bukkit.entity.Player;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

final class HmcRig {
    private final HmcAddon plugin;
    private Map<String,HmcMotion> rigs = Map.of();
    private final Map<UUID,Session> sessions = new HashMap<>();
    private long step;
    private record Session(int mount, String id, String state, long start) {}

    HmcRig(HmcAddon plugin) { this.plugin = plugin; }

    void reload(boolean enabled) throws IOException {
        var dir = plugin.getDataFolder().toPath().resolve("rigs");
        Files.createDirectories(dir);
        Map<String,HmcMotion> next = new HashMap<>();
        if (enabled) try (var files = Files.newDirectoryStream(dir,"*.json")) {
            for (var file : files) {
                try {
                    if (Files.size(file)>16384) throw new IllegalArgumentException("Manifest too large");
                    var rig = new Gson().fromJson(Files.readString(file),HmcMotion.class);
                    if (next.putIfAbsent(rig.id(),rig)!=null) throw new IllegalArgumentException("Duplicate ID");
                } catch (RuntimeException ex) { throw new IOException("Invalid rig "+file,ex); }
            }
        }
        stop();
        rigs = Map.copyOf(next);
        plugin.getLogger().info("HMC backpack rigs: "+rigs.keySet());
    }

    void forget(UUID id) { sessions.remove(id); }

    void stop() {
        for (var id : sessions.keySet()) {
            try {
                var u=HMCCosmeticsAPI.getUser(id);
                if (u==null || u.isInWardrobe() || u.isHidden() || u.isHidingBackpackPose()) continue;
                var manager=u.getUserBackpackManager();
                var item=u.getCosmetic(CosmeticSlot.BACKPACK);
                var session=sessions.get(id);
                if (manager!=null && !manager.isBackpackHidden() && item!=null && item.getId().equals(session.id())
                        && manager.getFirstArmorStandId()==session.mount())
                    manager.setItem(u.getUserCosmeticItem(item));
            } catch (RuntimeException | LinkageError ex) {
                plugin.getLogger().warning("Cannot restore HMC item: "+ex);
            }
        }
        sessions.clear();
        rigs=Map.of();
    }

    void tick() {
        if (rigs.isEmpty()) return;
        step++;
        for (Player p:Bukkit.getOnlinePlayers()) {
            try {
                var u=HMCCosmeticsAPI.getUser(p.getUniqueId());
                if (u==null || !animate(p,u)) forget(p.getUniqueId());
            } catch (RuntimeException | LinkageError ex) {
                plugin.getLogger().severe("Rig paused until reload; check HMC version. "+ex);
                stop();
                return;
            }
        }
    }

    private boolean animate(Player p,CosmeticUser u) {
        if (p.isDead() || u.isHidden() || u.isInWardrobe() || u.isHidingBackpackPose()
                || !u.isBackpackSpawned()) return false;
        var item=u.getCosmetic(CosmeticSlot.BACKPACK);
        if (!(item instanceof CosmeticBackpackType backpack) || backpack.isFirstPersonCompadible()) return false;
        var rig=rigs.get(item.getId());
        var manager=u.getUserBackpackManager();
        if (rig==null || manager==null || manager.isBackpackHidden() || manager.getEntityManager()==null
                || manager.getEntityManager().getViewers().isEmpty()) return false;
        var state=rig.state(p.isFlying() || p.isGliding(), !p.isOnGround() && !p.isInWater() && !p.isInsideVehicle(), p.isSprinting());
        int mount=manager.getFirstArmorStandId();
        var session=sessions.get(p.getUniqueId());
        if (session==null || session.mount()!=mount || !session.id().equals(rig.id()) || !state.equals(session.state())) {
            session=new Session(mount,rig.id(),state,step);
            sessions.put(p.getUniqueId(),session);
        }
        var base=u.getUserCosmeticItem(item);
        if (base==null || base.getType().isAir()) return false;
        var frame=base.clone();
        var meta=frame.getItemMeta();
        meta.setItemModel(Objects.requireNonNull(NamespacedKey.fromString(rig.model(state,step-session.start()))));
        frame.setItemMeta(meta);
        manager.setItem(frame);
        return true;
    }
}
