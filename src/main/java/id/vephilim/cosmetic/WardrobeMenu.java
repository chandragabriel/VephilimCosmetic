package id.vephilim.cosmetic;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
public final class WardrobeMenu implements Listener {
    private final VephilimCosmetic plugin;
    public WardrobeMenu(VephilimCosmetic plugin){this.plugin=plugin;}
    private static final class Menu implements InventoryHolder {
        final UUID owner; final int page; final Map<Integer,String> ids=new HashMap<>();
        Inventory inventory;
        Menu(UUID owner,int page){this.owner=owner;this.page=page;}
        public Inventory getInventory(){return inventory;}
    }
    private static ItemStack icon(Material material,String title,NamedTextColor color,String... lore){
        var item=new ItemStack(material);var meta=item.getItemMeta();
        meta.displayName(Component.text(title,color));
        meta.lore(Arrays.stream(lore).map(s->Component.text(s,NamedTextColor.GRAY)).toList());
        item.setItemMeta(meta);return item;
    }
    public void open(Player player,int requestedPage){
        if(!player.hasPermission("vephilimcosmetic.use"))return;
        var state=plugin.playerState(player.getUniqueId()).orElse(null);
        if(state==null){player.sendMessage("Cosmetic data unavailable");return;}
        var defs=plugin.registry().all().stream().sorted(Comparator.comparing(CosmeticRegistry.Definition::id)).toList();
        int page=Math.max(0,Math.min(requestedPage,Math.max(0,(defs.size()-1)/45)));
        var menu=new Menu(player.getUniqueId(),page);
        menu.inventory=Bukkit.createInventory(menu,54,Component.text("Vephilim | Wardrobe",NamedTextColor.GOLD));
        for(int i=0;i<45&&page*45+i<defs.size();i++){
            var d=defs.get(page*45+i);boolean owned=state.owned().contains(d.id());
            boolean equipped=d.id().equals(state.equipped().get(d.slot()));
            boolean allowed=player.hasPermission(d.permission());
            Material material=!owned||!allowed?Material.GRAY_DYE:equipped?Material.LIME_DYE:Material.NAME_TAG;
            menu.inventory.setItem(i,icon(material,d.id(),equipped?NamedTextColor.GREEN:NamedTextColor.GOLD,d.slot().name(),!owned||!allowed?"Locked":equipped?"Click to unequip":"Click to equip"));
            menu.ids.put(i,d.id());
        }
        for(int i=45;i<54;i++)menu.inventory.setItem(i,icon(Material.BLACK_STAINED_GLASS_PANE," ",NamedTextColor.GRAY));
        if(page>0)menu.inventory.setItem(45,icon(Material.ARROW,"Previous",NamedTextColor.GOLD));
        if((page+1)*45<defs.size())menu.inventory.setItem(53,icon(Material.ARROW,"Next",NamedTextColor.GOLD));
        menu.inventory.setItem(49,icon(Material.BARRIER,"Close",NamedTextColor.RED));
        player.openInventory(menu.inventory);
    }
    @EventHandler public void click(InventoryClickEvent e){
        if(!(e.getView().getTopInventory().getHolder() instanceof Menu menu))return;
        e.setCancelled(true);
        if(!(e.getWhoClicked() instanceof Player p)||!menu.owner.equals(p.getUniqueId())||!p.hasPermission("vephilimcosmetic.use"))return;
        int slot=e.getRawSlot();if(slot<0||slot>=54||!e.isLeftClick()||e.isShiftClick())return;
        Bukkit.getScheduler().runTask(plugin,()->{
            if(!p.isOnline()||p.getOpenInventory().getTopInventory()!=menu.inventory)return;
            if(slot==49){p.closeInventory();return;}
            if(slot==45){open(p,menu.page-1);return;}
            if(slot==53){open(p,menu.page+1);return;}
            String id=menu.ids.get(slot);if(id!=null){plugin.toggleCosmetic(p,id);open(p,menu.page);}
        });
    }
    @EventHandler public void drag(InventoryDragEvent e){if(e.getView().getTopInventory().getHolder() instanceof Menu)e.setCancelled(true);}
}
