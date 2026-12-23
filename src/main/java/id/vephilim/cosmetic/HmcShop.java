package id.vephilim.cosmetic;

import com.hibiscusmc.hmccosmetics.cosmetic.Cosmetic;
import com.hibiscusmc.hmccosmetics.api.HMCCosmeticsAPI;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachment;
import java.io.IOException;
import java.util.*;

final class HmcShop {
    private final HmcAddon addon;
    private final PlayerDataStore store, legacy;
    private final PurchaseJournal journal;
    private final Map<UUID, PermissionAttachment> grants = new HashMap<>();
    private final Map<UUID, ShopRules.Quote> quotes = new HashMap<>();
    private final Set<UUID> busy = new HashSet<>();

    HmcShop(HmcAddon addon) {
        this.addon = addon;
        var root = addon.getDataFolder().toPath();
        store = new PlayerDataStore(root.resolve("hmc-purchases"));
        legacy = new PlayerDataStore(root.resolve("players"));
        journal = new PurchaseJournal(root.resolve("purchase-journal"));
    }

    boolean supported(Cosmetic c) {
        if (!c.requiresPermission()) return false;
        if (c.getPermission()==null) return false;
        var registered = org.bukkit.Bukkit.getPluginManager().getPermission(c.getPermission());
        if (registered != null && !registered.getChildren().isEmpty()) return false;
        var node = c.getPermission();
        return ShopRules.sellable(c.getId(), node, HMCCosmeticsAPI.getAllCosmetics().stream()
            .filter(other -> node.equalsIgnoreCase(other.getPermission())).count());
    }

    double price(Cosmetic c) {
        if (!c.getId().matches("[a-z0-9_-]{1,64}")) return 0;
        double amount = addon.settings.getDouble("prices." + c.getId());
        return ShopRules.validPrice(amount) && supported(c) ? amount : 0;
    }

    private final Set<UUID> admins = new HashSet<>();

    boolean admin(Player p) {
        return p.hasPermission("vephilimcosmetic.admin");
    }

    boolean syncRole(Player p) {
        boolean prior = admins.contains(p.getUniqueId());
        if (prior == admin(p)) return false;
        attach(p);
        if (!prior) return true;
        var user = HMCCosmeticsAPI.getUser(p.getUniqueId());
        if (user == null) return true;
        for (var slot : List.copyOf(user.getSlotsWithCosmetics())) {
            var c = user.getCosmetic(slot);
            if (c != null && !user.canEquipCosmetic(c,true))
                HMCCosmeticsAPI.unequipCosmetic(user,slot);
        }
        return true;
    }

    void detach(Player p) {
        admins.remove(p.getUniqueId());
        var attachment = grants.remove(p.getUniqueId());
        if (attachment != null) p.removeAttachment(attachment);
        quotes.remove(p.getUniqueId());
    }

    void attach(Player p) {
        detach(p);
        var id = p.getUniqueId();
        boolean admin = admin(p);
        if (admin) admins.add(id);
        try {
            var owned = store.load(id).owned();
            var mappings = addon.settings.getConfigurationSection("legacy");
            var old = mappings == null || mappings.getKeys(false).isEmpty()
                ? Set.<String>of() : legacy.load(id).owned();
            var permissions = p.addAttachment(addon);
            grants.put(id, permissions);
            for (var c : HMCCosmeticsAPI.getAllCosmetics()) {
                if ((admin || owned.contains(c.getId()) || old.contains(addon.settings.getString("legacy."+c.getId(),"")))
                        && supported(c)) permissions.setPermission(c.getPermission(), true);
            }
        } catch (IOException ex) {
            addon.getLogger().severe("Data pembelian tidak bisa dibaca " + id + ": " + ex);
        }
    }

    void buy(Player p, Cosmetic c) {
        var id = p.getUniqueId();
        if (admin(p)) { quotes.remove(id); return; }
        String item = c.getId();
        double amount = price(c);
        var provider = VaultHook.provider();
        if (provider.isEmpty() || amount == 0 || !grants.containsKey(id)) {
            p.sendMessage("Toko belum tersedia untuk item ini."); return;
        }
        if (p.hasPermission(c.getPermission()) || !busy.add(id)) return;
        try {
            var owned = new HashSet<>(store.load(id).owned());
            if (!owned.add(item)) { p.sendMessage("Sudah dibeli. Hubungi admin untuk memeriksa izin."); return; }
            var quote = quotes.remove(id);
            long now = System.nanoTime();
            if (quote == null || !quote.matches(item, amount, now)) {
                quotes.put(id, new ShopRules.Quote(item, amount, now + 10_000_000_000L));
                p.sendMessage("Klik lagi dalam 10 detik untuk membeli " + item + " seharga " + amount);
                return;
            }
            var entry = journal.begin(id, item, amount);
            var result = provider.get().transfer(p, amount, false);
            if (result == VaultHook.Result.REJECTED) {
                journal.mark(entry, PurchaseJournal.Phase.REJECTED);
                p.sendMessage("Pembayaran ditolak. Periksa saldo."); return;
            }
            if (result != VaultHook.Result.SUCCESS) throw new IOException("Status Vault tidak pasti");
            journal.mark(entry, PurchaseJournal.Phase.WITHDRAWN);
            store.save(id, new PlayerDataStore.Snapshot(1, owned, Map.of()));
            journal.mark(entry, PurchaseJournal.Phase.COMPLETED);
            if (p.isOnline()) {
                attach(p);
                p.sendMessage("Berhasil membeli " + item + ". Klik di Milikku untuk memakai.");
            }
        } catch (IOException | RuntimeException ex) {
            addon.getLogger().severe("Periksa purchase-journal " + id + " / " + item + ": " + ex);
            p.sendMessage("Transaksi perlu diperiksa admin. Jangan ulangi pembayaran.");
        } finally { busy.remove(id); }
    }
}
