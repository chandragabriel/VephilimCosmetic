package id.vephilim.cosmetic;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
public final class AdminMenu implements Listener {
    private final VephilimCosmetic plugin;
    public AdminMenu(VephilimCosmetic plugin){this.plugin=plugin;}
    private static final class Menu implements InventoryHolder {
        final UUID owner; final boolean diagnostics; Inventory inventory;
        Menu(UUID owner,boolean diagnostics){this.owner=owner;this.diagnostics=diagnostics;}
        public Inventory getInventory(){return inventory;}
    }
    private static ItemStack icon(Material material,String name,String... lore){
        var item=new ItemStack(material);var meta=item.getItemMeta();
        meta.displayName(Component.text(name,NamedTextColor.GOLD));
        meta.lore(Arrays.stream(lore).map(s->Component.text(s,NamedTextColor.GRAY)).toList());
        item.setItemMeta(meta);return item;
    }
    public void open(Player p){open(p,false);}
    private void open(Player p,boolean diagnostics){
        if(!p.hasPermission("vephilimcosmetic.admin"))return;
        var m=new Menu(p.getUniqueId(),diagnostics);
        m.inventory=Bukkit.createInventory(m,27,Component.text(diagnostics?"Admin | Diagnostics":"Vephilim | Admin",NamedTextColor.GOLD));
        for(int i=0;i<27;i++)m.inventory.setItem(i,icon(Material.BLACK_STAINED_GLASS_PANE," "));
        if(diagnostics){
            m.inventory.setItem(10,icon(Material.BOOK,"Plugin",plugin.getPluginMeta().getVersion()));
            m.inventory.setItem(12,icon(Material.CHEST,"Registered cosmetics",Integer.toString(plugin.registry().size())));
            m.inventory.setItem(14,icon(Material.PLAYER_HEAD,"Online players",Integer.toString(Bukkit.getOnlinePlayers().size())));
            m.inventory.setItem(16,icon(Material.CLOCK,"Server TPS",String.format(Locale.ROOT,"%.2f",Bukkit.getTPS()[0])));
            m.inventory.setItem(22,icon(Material.ARROW,"Back"));
        }else{
            m.inventory.setItem(10,icon(Material.PLAYER_HEAD,"Manage players","Coming in RC5.1"));
            m.inventory.setItem(11,icon(Material.CHEST,"Manage cosmetics","Coming in RC5.2"));
            m.inventory.setItem(12,icon(Material.WRITABLE_BOOK,"Import models","Coming in RC5.3"));
            m.inventory.setItem(13,icon(Material.COMPASS,"Model editor","Coming in RC5.4"));
            m.inventory.setItem(14,icon(Material.REDSTONE,"Diagnostics","Click to inspect"));
            m.inventory.setItem(15,icon(Material.BOOK,"Player wardrobe","Click to open"));
            m.inventory.setItem(22,icon(Material.BARRIER,"Close"));
        }
        p.openInventory(m.inventory);
    }
    @EventHandler public void click(InventoryClickEvent e){
        if(!(e.getView().getTopInventory().getHolder() instanceof Menu m))return;
        e.setCancelled(true);
        if(!(e.getWhoClicked() instanceof Player p)||!m.owner.equals(p.getUniqueId())||!p.hasPermission("vephilimcosmetic.admin")||e.getClick()!=ClickType.LEFT)return;
        int slot=e.getRawSlot();
        Bukkit.getScheduler().runTask(plugin,()->{
            if(!p.isOnline()||!p.hasPermission("vephilimcosmetic.admin")||p.getOpenInventory().getTopInventory()!=m.inventory)return;
            if(slot==22){if(m.diagnostics)open(p);else p.closeInventory();}
            else if(!m.diagnostics&&slot==14)open(p,true);
            else if(!m.diagnostics&&slot==15)p.performCommand("cosmetic");
        });
    }
    @EventHandler public void drag(InventoryDragEvent e){if(e.getView().getTopInventory().getHolder() instanceof Menu)e.setCancelled(true);}
}
