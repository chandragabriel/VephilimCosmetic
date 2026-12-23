package id.vephilim.cosmetic;

import com.hibiscusmc.hmccosmetics.api.HMCCosmeticsAPI;
import com.hibiscusmc.hmccosmetics.api.events.PlayerMenuOpenEvent;
import com.hibiscusmc.hmccosmetics.config.Settings;
import com.hibiscusmc.hmccosmetics.config.WardrobeSettings;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.File;
import java.util.*;

public final class HmcAddon extends JavaPlugin implements Listener {
    YamlConfiguration settings;
    HmcShop shop;
    private HmcMenu menu;
    private HmcRig rigs;
    private final Set<UUID> packs = new HashSet<>();
    private final ItemsAdderHook ia = new ItemsAdderHook();
    ItemsAdderHook itemsAdder() { return ia; }
    boolean packReady(UUID id) { return packs.contains(id); }

    @Override public void onEnable() {
        if (!file().exists()) saveResource("addon.yml", false);
        rigs = new HmcRig(this);
        shop = new HmcShop(this);
        menu = new HmcMenu(this);
        if (!reloadAddon()) { getServer().getPluginManager().disablePlugin(this); return; }
        getServer().getPluginManager().registerEvents(this, this);
        getServer().getPluginManager().registerEvents(menu, this);
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) shop.syncRole(p);
        }, 20L, 20L);
        Bukkit.getScheduler().runTaskTimer(this, rigs::tick, 2L, 2L);
    }

    private File file() { return new File(getDataFolder(),"addon.yml"); }

    private boolean reloadAddon() {
        try {
            var next = new YamlConfiguration();
            next.load(file());
            rigs.reload(next.getBoolean("rig-enabled",true));
            settings = next;
            menu.reload();
            for (Player p : Bukkit.getOnlinePlayers()) if (!shop.syncRole(p)) shop.attach(p);
            return true;
        } catch (Exception e) {
            getLogger().severe("Gagal memuat addon.yml: " + e);
            return false;
        }
    }

    @Override public void onDisable() {
        if (rigs != null) rigs.stop();
        if (shop != null) for (Player p : Bukkit.getOnlinePlayers()) shop.detach(p);
    }
    @EventHandler(priority=EventPriority.LOWEST)
    public void join(PlayerJoinEvent e) { shop.attach(e.getPlayer()); }
    @EventHandler(priority=EventPriority.MONITOR)
    public void quit(PlayerQuitEvent e) {
        rigs.forget(e.getPlayer().getUniqueId());
        packs.remove(e.getPlayer().getUniqueId());
        shop.detach(e.getPlayer());
    }
    @EventHandler public void pack(PlayerResourcePackStatusEvent e) {
        if (e.getStatus()==PlayerResourcePackStatusEvent.Status.SUCCESSFULLY_LOADED)
            packs.add(e.getPlayer().getUniqueId());
    }

    @EventHandler(ignoreCancelled=true, priority=EventPriority.HIGH)
    public void redirect(PlayerMenuOpenEvent e) {
        var user = e.getUser();
        Player p = user.getPlayer();
        if (p == null || !p.hasPermission("vephilimcosmetic.use")) return;
        var manager = user.getWardrobeManager();
        String name = e.getMenu().getId();
        boolean roomMenu = user.isInWardrobe() && manager != null
            && name.equalsIgnoreCase(manager.getWardrobe().getDefaultMenu());
        if (!roomMenu && !(settings.getBoolean("replace-main-menu",true)
                && name.equalsIgnoreCase(Settings.getDefaultMenu()))) return;
        e.setCancelled(true);
        Bukkit.getScheduler().runTask(this, () -> {
            if (p.isOnline() && (!roomMenu || user.isInWardrobe())) menu.open(p,0);
        });
    }

    void room(Player p) {
        var user = HMCCosmeticsAPI.getUser(p.getUniqueId());
        if (user == null) { p.sendMessage("Data HMC belum siap."); return; }
        if (user.isInWardrobe()) { p.closeInventory(); user.leaveWardrobe(false); return; }
        String id = settings.getString("room","");
        var room = id.isBlank() ? null : WardrobeSettings.getWardrobe(id);
        if (room == null || !room.getLocation().hasAllLocations()) {
            p.sendMessage("Ruang ganti belum dikonfigurasi."); return;
        }
        if ((room.hasPermission() && !p.hasPermission(room.getPermission())) || !room.canEnter(user)) {
            p.sendMessage("Periksa izin dan jarak ke ruang ganti."); return;
        }
        p.closeInventory();
        user.enterWardrobe(room,false);
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equals("cosmeticadmin")) {
            if (!sender.hasPermission("vephilimcosmetic.admin")) return true;
            try {
                if (args.length==1 && args[0].equalsIgnoreCase("reload")) {
                    sender.sendMessage(reloadAddon() ? "Addon dimuat ulang." : "Periksa log."); return true;
                }
                var next = new YamlConfiguration();
                next.load(file());
                if (args.length==2 && args[0].equalsIgnoreCase("room") && WardrobeSettings.getWardrobe(args[1])!=null)
                    next.set("room",args[1]);
                else if (args.length==3 && args[0].equalsIgnoreCase("price")) {
                    var item = HMCCosmeticsAPI.getCosmetic(args[1]);
                    double price = Double.parseDouble(args[2]);
                    if (item==null || !shop.supported(item) || (price!=0 && !ShopRules.validPrice(price))) {
                        sender.sendMessage("Periksa ID, permission unik hmccosmetics.<id>, dan harga."); return true;
                    }
                    next.set("prices."+item.getId(),price==0 ? null : price);
                } else {
                    sender.sendMessage("/cosmeticadmin reload | room <id> | price <id> <harga, 0 hapus>"); return true;
                }
                next.save(file());
                sender.sendMessage(reloadAddon() ? "Pengaturan tersimpan." : "Periksa log.");
            } catch (Exception e) { sender.sendMessage("Tidak bisa menyimpan: "+e.getMessage()); }
            return true;
        }
        if (!(sender instanceof Player p) || !p.hasPermission("vephilimcosmetic.use")) return true;
        switch (args.length==0 ? "" : args[0].toLowerCase(Locale.ROOT)) {
            case "room","ruang" -> room(p);
            case "shop","toko" -> menu.shop(p);
            case "cari" -> menu.search(p,String.join(" ",Arrays.copyOfRange(args,1,args.length)));
            default -> menu.open(p,0);
        }
        return true;
    }
}
