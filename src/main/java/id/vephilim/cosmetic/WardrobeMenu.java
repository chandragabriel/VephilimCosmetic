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
    public void open(Player player,int requestedPage){openCategories(player,false);}
    private void open(Player player,int requestedPage,CosmeticRegistry.Slot category,boolean ownedOnly){
        if(!player.hasPermission("vephilimcosmetic.use"))return;
        var state=plugin.playerState(player.getUniqueId()).orElse(null);
        if(state==null){player.sendMessage("Cosmetic data unavailable");return;}
        var defs=plugin.registry().all().stream().filter(d->category==null||d.slot()==category).filter(d->!ownedOnly||state.owned().contains(d.id())).sorted(Comparator.comparing(CosmeticRegistry.Definition::id)).toList();
        int page=Math.max(0,Math.min(requestedPage,Math.max(0,(defs.size()-1)/45)));
        var menu=new Menu(player.getUniqueId(),page,category,ownedOnly);
        menu.inventory=Bukkit.createInventory(menu,54,Component.text("Wardrobe | "+(category==null?"Semua":plugin.label(category)),NamedTextColor.GOLD));
        for(int i=0;i<45&&page*45+i<defs.size();i++){
            var d=defs.get(page*45+i);boolean owned=state.owned().contains(d.id());
            boolean equipped=d.id().equals(state.equipped().get(d.slot()));
            boolean allowed=player.hasPermission(d.permission())&&plugin.characterAllows(player,d.id());
            Material material=!owned||!allowed?Material.GRAY_DYE:equipped?Material.LIME_DYE:Material.NAME_TAG;
            menu.inventory.setItem(i,icon(plugin.wardrobeIcon(d.id()).orElseGet(()->new ItemStack(material)),d.id(),!owned||!allowed?NamedTextColor.GRAY:equipped?NamedTextColor.GREEN:NamedTextColor.GOLD,d.slot().name(),!owned||!allowed?"Terkunci":equipped?"Sedang dipakai":"Dimiliki",!owned&&allowed&&plugin.cosmeticPrice(d.id()).isPresent()?"Klik kiri: beli "+plugin.cosmeticPrice(d.id()).getAsDouble():d.slot()==CosmeticRegistry.Slot.SPRAY?"Klik kiri: gunakan spray":d.slot()==CosmeticRegistry.Slot.EMOTE?"Klik kiri: gunakan emote":"Klik kiri: pasang/lepas",d.slot()==CosmeticRegistry.Slot.EMOTE?"Cooldown 5 detik":"Klik kanan: preview"));
            menu.ids.put(i,d.id());
        }
        for(int i=45;i<54;i++)menu.inventory.setItem(i,icon(Material.BLACK_STAINED_GLASS_PANE," ",NamedTextColor.GRAY));
        if(page>0)menu.inventory.setItem(45,icon(Material.ARROW,"Sebelumnya",NamedTextColor.GOLD));
        if((page+1)*45<defs.size())menu.inventory.setItem(53,icon(Material.ARROW,"Berikutnya",NamedTextColor.GOLD));
        menu.inventory.setItem(47,icon(Material.COMPASS,"Kategori",NamedTextColor.GOLD,"Kembali ke kategori"));
        menu.inventory.setItem(51,icon(ownedOnly?Material.LIME_DYE:Material.GRAY_DYE,ownedOnly?"Milikku":"Semua kosmetik",NamedTextColor.GOLD,"Klik untuk mengganti filter"));
        menu.inventory.setItem(48,icon(Material.PAPER,"Halaman "+(page+1)+"/"+Math.max(1,(defs.size()+44)/45),NamedTextColor.GOLD));
        menu.inventory.setItem(50,icon(Material.BOOK,"Outfit presets",NamedTextColor.GOLD));
        menu.inventory.setItem(49,icon(Material.BARRIER,"Tutup",NamedTextColor.RED));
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
        menu.inventory=Bukkit.createInventory(menu,45,Component.text("Vephilim  ✦  Koleksi",NamedTextColor.DARK_PURPLE));
        var state=plugin.playerState(p.getUniqueId()).orElse(null);
        if(state==null||!p.hasPermission("vephilimcosmetic.use"))return;
        var owned=state.owned();
        for(int j=0;j<45;j++)if(j<9||j>=36||j%9==0||j%9==8)
            menu.inventory.setItem(j,icon(j%2==0?Material.PURPLE_STAINED_GLASS_PANE:Material.BLACK_STAINED_GLASS_PANE," ",NamedTextColor.GRAY));
        int[] positions={11,12,13,14,15,20,21,22,23,24,31};
        int i=0;
        for(var slot:List.of(CosmeticRegistry.Slot.HAT,CosmeticRegistry.Slot.FACE,CosmeticRegistry.Slot.WINGS,
                CosmeticRegistry.Slot.BACKPACK,CosmeticRegistry.Slot.HAND,CosmeticRegistry.Slot.BALLOON,
                CosmeticRegistry.Slot.AURA,CosmeticRegistry.Slot.PET,CosmeticRegistry.Slot.TRAIL,
                CosmeticRegistry.Slot.EMOTE,CosmeticRegistry.Slot.SPRAY)){
            Material material=switch(slot){
                case HAT->Material.GOLDEN_HELMET;case FACE->Material.SPYGLASS;
                case BACKPACK->Material.CHEST;case WINGS->Material.ELYTRA;
                case HAND->Material.STICK;case BELT->Material.LEATHER;
                case BALLOON->Material.LEAD;case AURA->Material.BLAZE_POWDER;
                case PET->Material.BONE;case EMOTE->Material.NOTE_BLOCK;
                case TRAIL->Material.FIREWORK_STAR;case SPRAY->Material.PAINTING;
            };
            int pos=positions[i++];
            var list=plugin.registry().all().stream().filter(d->d.slot()==slot).toList();
            long count=list.stream().filter(d->owned.contains(d.id())).count();
            menu.slots.put(pos,slot);
            menu.inventory.setItem(pos,icon(material,plugin.label(slot),slot==CosmeticRegistry.Slot.WINGS?NamedTextColor.LIGHT_PURPLE:NamedTextColor.GOLD,
                    "Dimiliki "+count+" / "+list.size(),"Terpasang: "+state.equipped().getOrDefault(slot,"—"),"Klik untuk membuka"));
        }
        menu.inventory.setItem(38,icon(Material.CHEST,"Semua kosmetik",NamedTextColor.GOLD));
        menu.inventory.setItem(39,icon(Material.ENDER_CHEST,"Milikku",NamedTextColor.AQUA));
        menu.inventory.setItem(41,icon(Material.BOOK,"Preset pakaian",NamedTextColor.GREEN));
        menu.inventory.setItem(42,icon(Material.BARRIER,"Tutup",NamedTextColor.RED));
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
        menu.inventory.setItem(26,icon(Material.ARROW,"Kembali",NamedTextColor.GOLD));p.openInventory(menu.inventory);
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
            if(raw!=38&&raw!=39&&raw!=41&&raw!=42&&!categories.slots.containsKey(raw))return;
            Bukkit.getScheduler().runTask(plugin,()->{
                if(!p.isOnline()||p.getOpenInventory().getTopInventory()!=categories.inventory)return;
                if(raw==42){p.closeInventory();return;}
                if(raw==41){openPresets(p);return;}
                open(p,0,categories.slots.get(raw),raw==39);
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
            if(slot==47){openCategories(p,false);return;}
            if(slot==51){open(p,0,menu.category,!menu.ownedOnly);return;}
            if(slot==53){open(p,menu.page+1,menu.category,menu.ownedOnly);return;}
            String id=menu.ids.get(slot);if(id!=null){plugin.toggleCosmetic(p,id);if(plugin.registry().find(id).map(d->d.slot()!=CosmeticRegistry.Slot.EMOTE&&d.slot()!=CosmeticRegistry.Slot.SPRAY).orElse(true))open(p,menu.page,menu.category,menu.ownedOnly);}
        });
    }
    @EventHandler public void drag(InventoryDragEvent e){if(e.getView().getTopInventory().getHolder() instanceof Menu||e.getView().getTopInventory().getHolder() instanceof Categories||e.getView().getTopInventory().getHolder() instanceof Presets)e.setCancelled(true);}
}
