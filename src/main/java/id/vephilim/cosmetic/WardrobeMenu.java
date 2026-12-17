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
        final UUID owner; final int page; final CosmeticRegistry.Slot category; final boolean ownedOnly; final Map<Integer,String> ids=new HashMap<>();
        Inventory inventory;
        Menu(UUID owner,int page,CosmeticRegistry.Slot category,boolean ownedOnly){this.owner=owner;this.page=page;this.category=category;this.ownedOnly=ownedOnly;}
        public Inventory getInventory(){return inventory;}
    }
    private static ItemStack icon(Material material,String title,NamedTextColor color,String... lore){
        return icon(new ItemStack(material),title,color,lore);
    }
    private static ItemStack icon(ItemStack source,String title,NamedTextColor color,String... lore){
        var item=source.clone();var meta=item.getItemMeta();
        meta.displayName(Component.text(title,color));
        meta.lore(Arrays.stream(lore).map(s->Component.text(s,NamedTextColor.GRAY)).toList());
        item.setItemMeta(meta);return item;
    }
    public void open(Player player,int requestedPage){open(player,requestedPage,null,false);}
    private void open(Player player,int requestedPage,CosmeticRegistry.Slot category,boolean ownedOnly){
        if(!player.hasPermission("vephilimcosmetic.use"))return;
        var state=plugin.playerState(player.getUniqueId()).orElse(null);
        if(state==null){player.sendMessage("Cosmetic data unavailable");return;}
        var defs=plugin.registry().all().stream().filter(d->category==null||d.slot()==category).filter(d->!ownedOnly||state.owned().contains(d.id())).sorted(Comparator.comparing(CosmeticRegistry.Definition::id)).toList();
        int page=Math.max(0,Math.min(requestedPage,Math.max(0,(defs.size()-1)/45)));
        var menu=new Menu(player.getUniqueId(),page,category,ownedOnly);
        menu.inventory=Bukkit.createInventory(menu,54,Component.text("Wardrobe | "+(category==null?"All":category.name()),NamedTextColor.GOLD));
        for(int i=0;i<45&&page*45+i<defs.size();i++){
            var d=defs.get(page*45+i);boolean owned=state.owned().contains(d.id());
            boolean equipped=d.id().equals(state.equipped().get(d.slot()));
            boolean allowed=player.hasPermission(d.permission())&&plugin.characterAllows(player,d.id());
            Material material=!owned||!allowed?Material.GRAY_DYE:equipped?Material.LIME_DYE:Material.NAME_TAG;
            menu.inventory.setItem(i,icon(plugin.wardrobeIcon(d.id()).orElseGet(()->new ItemStack(material)),d.id(),!owned||!allowed?NamedTextColor.GRAY:equipped?NamedTextColor.GREEN:NamedTextColor.GOLD,d.slot().name(),!owned||!allowed?"Terkunci":equipped?"Sedang dipakai":"Dimiliki",!owned&&allowed&&plugin.cosmeticPrice(d.id()).isPresent()?"Klik kiri: beli "+plugin.cosmeticPrice(d.id()).getAsDouble():d.slot()==CosmeticRegistry.Slot.SPRAY?"Klik kiri: gunakan spray":d.slot()==CosmeticRegistry.Slot.EMOTE?"Klik kiri: gunakan emote":"Klik kiri: pasang/lepas",d.slot()==CosmeticRegistry.Slot.EMOTE?"Cooldown 5 detik":"Klik kanan: preview"));
            menu.ids.put(i,d.id());
        }
        for(int i=45;i<54;i++)menu.inventory.setItem(i,icon(Material.BLACK_STAINED_GLASS_PANE," ",NamedTextColor.GRAY));
        if(page>0)menu.inventory.setItem(45,icon(Material.ARROW,"Previous",NamedTextColor.GOLD));
        if((page+1)*45<defs.size())menu.inventory.setItem(53,icon(Material.ARROW,"Next",NamedTextColor.GOLD));
        menu.inventory.setItem(47,icon(Material.COMPASS,"Category: "+(category==null?"All":category.name()),NamedTextColor.GOLD,"Click to change category"));
        menu.inventory.setItem(51,icon(ownedOnly?Material.LIME_DYE:Material.GRAY_DYE,ownedOnly?"Owned only":"All cosmetics",NamedTextColor.GOLD,"Click to toggle filter"));
        menu.inventory.setItem(48,icon(Material.PAPER,"Halaman "+(page+1)+"/"+Math.max(1,(defs.size()+44)/45),NamedTextColor.GOLD));
        menu.inventory.setItem(50,icon(Material.BOOK,"Outfit presets",NamedTextColor.GOLD));
        menu.inventory.setItem(49,icon(Material.BARRIER,"Close",NamedTextColor.RED));
        player.openInventory(menu.inventory);
    }
    private static final class Categories implements InventoryHolder {
        final UUID owner; final boolean ownedOnly; Inventory inventory;
        final Map<Integer,CosmeticRegistry.Slot> slots=new HashMap<>();
        Categories(UUID owner,boolean ownedOnly){this.owner=owner;this.ownedOnly=ownedOnly;}
        public Inventory getInventory(){return inventory;}
    }
    private void openCategories(Player p,boolean ownedOnly){
        var menu=new Categories(p.getUniqueId(),ownedOnly);
        menu.inventory=Bukkit.createInventory(menu,27,Component.text("Wardrobe | Categories",NamedTextColor.GOLD));
        menu.inventory.setItem(0,icon(Material.CHEST,"All cosmetics",NamedTextColor.GOLD));
        int i=1;
        for(var slot:CosmeticRegistry.Slot.values()){
            Material material=switch(slot){
                case HAT->Material.GOLDEN_HELMET;case FACE->Material.SPYGLASS;
                case BACKPACK->Material.CHEST;case WINGS->Material.ELYTRA;
                case HAND->Material.STICK;case BELT->Material.LEATHER;
                case BALLOON->Material.LEAD;case AURA->Material.BLAZE_POWDER;
                case PET->Material.BONE;case EMOTE->Material.NOTE_BLOCK;
                case TRAIL->Material.FIREWORK_STAR;case SPRAY->Material.PAINTING;
            };
            menu.slots.put(i,slot);menu.inventory.setItem(i++,icon(material,slot.name(),NamedTextColor.GOLD));
        }
        menu.inventory.setItem(26,icon(Material.ARROW,"Back",NamedTextColor.GOLD));
        p.openInventory(menu.inventory);
    }
    private static final class Presets implements InventoryHolder {
        final UUID owner; Inventory inventory;
        Presets(UUID owner){this.owner=owner;}
        public Inventory getInventory(){return inventory;}
    }
    private void openPresets(Player p){
        var menu=new Presets(p.getUniqueId());
        menu.inventory=Bukkit.createInventory(menu,27,Component.text("Wardrobe | Presets",NamedTextColor.GOLD));
        for(int i=1;i<=5;i++)menu.inventory.setItem(9+i,icon(Material.BOOK,"Outfit "+i,NamedTextColor.GOLD,plugin.presetStatus(p.getUniqueId(),i),"Klik kiri: gunakan","Klik kanan: simpan / timpa outfit"));
        menu.inventory.setItem(26,icon(Material.ARROW,"Back",NamedTextColor.GOLD));p.openInventory(menu.inventory);
    }
    @EventHandler public void click(InventoryClickEvent e){
        if(e.getView().getTopInventory().getHolder() instanceof Presets menu){
            e.setCancelled(true);
            if(!(e.getWhoClicked() instanceof Player p)||!menu.owner.equals(p.getUniqueId())||!p.hasPermission("vephilimcosmetic.use")||e.isShiftClick()||(!e.isLeftClick()&&!e.isRightClick()))return;
            int raw=e.getRawSlot();boolean save=e.isRightClick();
            Bukkit.getScheduler().runTask(plugin,()->{
                if(!p.isOnline()||p.getOpenInventory().getTopInventory()!=menu.inventory)return;
                if(raw==26){open(p,0);return;}
                if(raw>=10&&raw<=14){plugin.preset(p,raw-9,save);openPresets(p);}
            });return;
        }
        if(e.getView().getTopInventory().getHolder() instanceof Categories categories){
            e.setCancelled(true);
            if(!(e.getWhoClicked() instanceof Player p)||!categories.owner.equals(p.getUniqueId())||!p.hasPermission("vephilimcosmetic.use")||!e.isLeftClick()||e.isShiftClick())return;
            int raw=e.getRawSlot();
            if(raw!=0&&raw!=26&&!categories.slots.containsKey(raw))return;
            Bukkit.getScheduler().runTask(plugin,()->{
                if(p.isOnline()&&p.getOpenInventory().getTopInventory()==categories.inventory)
                    open(p,0,categories.slots.get(raw),categories.ownedOnly);
            });
            return;
        }
        if(!(e.getView().getTopInventory().getHolder() instanceof Menu menu))return;
        e.setCancelled(true);
        if(!(e.getWhoClicked() instanceof Player p)||!menu.owner.equals(p.getUniqueId())||!p.hasPermission("vephilimcosmetic.use"))return;
        int slot=e.getRawSlot();if(slot<0||slot>=54||e.isShiftClick()||(!e.isLeftClick()&&!e.isRightClick()))return;
        boolean preview=e.isRightClick();
        Bukkit.getScheduler().runTask(plugin,()->{
            if(!p.isOnline()||p.getOpenInventory().getTopInventory()!=menu.inventory)return;
            if(preview){String id=menu.ids.get(slot);if(id!=null)plugin.previewCosmetic(p,id);return;}
            if(slot==50){openPresets(p);return;}
            if(slot==49){p.closeInventory();return;}
            if(slot==45&&menu.page>0){open(p,menu.page-1,menu.category,menu.ownedOnly);return;}
            if(slot==47){openCategories(p,menu.ownedOnly);return;}
            if(slot==51){open(p,0,menu.category,!menu.ownedOnly);return;}
            if(slot==53){open(p,menu.page+1,menu.category,menu.ownedOnly);return;}
            String id=menu.ids.get(slot);if(id!=null){plugin.toggleCosmetic(p,id);if(plugin.registry().find(id).map(d->d.slot()!=CosmeticRegistry.Slot.EMOTE&&d.slot()!=CosmeticRegistry.Slot.SPRAY).orElse(true))open(p,menu.page,menu.category,menu.ownedOnly);}
        });
    }
    @EventHandler public void drag(InventoryDragEvent e){if(e.getView().getTopInventory().getHolder() instanceof Menu||e.getView().getTopInventory().getHolder() instanceof Categories||e.getView().getTopInventory().getHolder() instanceof Presets)e.setCancelled(true);}
}
