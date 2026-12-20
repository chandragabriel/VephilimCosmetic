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
    private Map<String,String> labels=Map.of();
    public AdminMenu(VephilimCosmetic plugin){
        this.plugin=plugin;
        reload();
    }
    public boolean reload(){
        var file=new java.io.File(plugin.getDataFolder(),"menus/admin.yml");
        try{
            if(!file.exists())plugin.saveResource("menus/admin.yml",false);
            var yaml=new org.bukkit.configuration.file.YamlConfiguration();
            yaml.load(file);
            var next=new HashMap<String,String>();
            for(String key:yaml.getKeys(false)){
                var value=yaml.getString(key);
                if(!yaml.isString(key)||value==null||value.isBlank()||value.length()>80)
                    throw new IllegalArgumentException("Label tidak valid: "+key);
                next.put(key,value);
            }
            labels=Map.copyOf(next);
            return true;
        }catch(Exception ex){
            plugin.getLogger().warning("Label admin tidak dimuat, tetap memakai label sebelumnya. "+ex.getMessage());
            return false;
        }
    }
    private String text(String key,String fallback){return labels.getOrDefault(key,fallback);}
    private static String typeLabel(String value){
        return switch(value){
            case "Temporary emote" -> "Ekspresi";
            case "Particle trail" -> "Jejak partikel";
            case "Particle aura" -> "Aura partikel";
            case "Animated rig" -> "Animasi";
            case "Static model" -> "Statis";
            case "Unavailable" -> "Tidak tersedia";
            default -> value;
        };
    }
    private static void pageLabel(Inventory inventory,int page,int size){
        inventory.setItem(48,icon(Material.PAPER,"Halaman "+(page+1)+" / "+Math.max(1,(size+44)/45),"Total: "+size));
    }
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
        m.inventory=Bukkit.createInventory(m,27,Component.text(diagnostics?text("diagnostics-title","Admin | Diagnostik"):plugin.message("admin-title","Vephilim | Admin"),NamedTextColor.GOLD));
        if(diagnostics){
            m.inventory.setItem(10,icon(Material.BOOK,"Plugin",plugin.getPluginMeta().getVersion()));
            m.inventory.setItem(12,icon(Material.CHEST,"Kosmetik terdaftar",Integer.toString(plugin.registry().size())));
            m.inventory.setItem(14,icon(Material.PLAYER_HEAD,"Pemain aktif",Integer.toString(Bukkit.getOnlinePlayers().size())));
            m.inventory.setItem(16,icon(Material.CLOCK,"TPS server",String.format(Locale.ROOT,"%.2f",Bukkit.getTPS()[0])));
            m.inventory.setItem(11,icon(Material.ARMOR_STAND,"Model statis",Integer.toString(plugin.renderer().activeCount())));
            m.inventory.setItem(13,icon(Material.ELYTRA,"Sesi animasi",Integer.toString(plugin.animations().activeCount()),"Rig dimuat: "+plugin.importedCount()));
            m.inventory.setItem(15,icon(Material.ENDER_EYE,"Pratinjau aktif",Integer.toString(plugin.previewCount())));
            m.inventory.setItem(19,icon(Material.BOOK,"Data pemain","Dimuat: "+plugin.loadedPlayerCount(),"Gagal memuat atau menyimpan: "+plugin.storageFailureCount()));
            m.inventory.setItem(21,icon(Material.COMPARATOR,"Validasi posisi model","Pengaturan tidak valid: "+plugin.invalidTransformCount()));
            m.inventory.setItem(23,icon(Material.CLOCK,text("refresh","Perbarui"),"Klik untuk memperbarui data"));
            m.inventory.setItem(25,icon(Material.PAPER,"ItemsAdder","Status: "+plugin.itemsAdder().status(),"Versi: "+plugin.itemsAdder().version(),"Deteksi muat ulang: "+(plugin.itemsAdderReloadHook()?"Aktif":"Nonaktif"),"Model hilang: "+plugin.missingModelCount(),"Pemain yang memuat paket: "+plugin.loadedPackPlayers()));
            m.inventory.setItem(22,icon(Material.ARROW,text("back","Kembali")));
        }else{
            m.inventory.setItem(10,icon(Material.PLAYER_HEAD,text("players","Kelola pemain"),"Berikan atau cabut kosmetik pemain aktif"));
            m.inventory.setItem(11,icon(Material.CHEST,text("catalog","Katalog kosmetik"),"Lihat koleksi dan periksa izin"));
            m.inventory.setItem(12,icon(Material.WRITABLE_BOOK,text("imports","Impor model"),"Pindai folder sayap dan ransel animasi"));
            m.inventory.setItem(13,icon(Material.COMPASS,text("editor","Editor model"),"Atur posisi, rotasi, dan ukuran"));
            m.inventory.setItem(14,icon(Material.REDSTONE,text("diagnostics","Diagnostik"),"Periksa TPS, sesi, dan status model"));
            m.inventory.setItem(15,icon(Material.BOOK,text("wardrobe","Lemari pemain"),"Buka koleksi milikmu"));
            m.inventory.setItem(16,icon(Material.NAME_TAG,text("register","Daftarkan item"),"Pilih kategori untuk item ItemsAdder"));
            m.inventory.setItem(20,icon(Material.CLOCK,text("reload","Muat ulang kosmetik"),"Baca ulang config, kategori dan rig"));
            m.inventory.setItem(24,icon(Material.GOLD_INGOT,text("economy","Transaksi"),"Pembelian: "+(plugin.getConfig().getBoolean("economy-purchases.enabled",false)?"Aktif":"Nonaktif"),"Klik untuk informasi transaksi"));
            m.inventory.setItem(22,icon(Material.BARRIER,text("close","Tutup")));
        }
        p.openInventory(m.inventory);
    }
    private static final class PlayerMenu implements InventoryHolder {
        final UUID owner,target;final int page;Inventory inventory;
        final Map<Integer,UUID> players=new HashMap<>();
        final Map<Integer,String> cosmetics=new HashMap<>();
        PlayerMenu(UUID owner,UUID target,int page){this.owner=owner;this.target=target;this.page=page;}
        public Inventory getInventory(){return inventory;}
    }
    private void players(Player admin,int page){
        var list=Bukkit.getOnlinePlayers().stream().filter(admin::canSee).sorted(Comparator.comparing(Player::getName)).toList();
        page=Math.max(0,Math.min(page,Math.max(0,(list.size()-1)/45)));
        var m=new PlayerMenu(admin.getUniqueId(),null,page);
        m.inventory=Bukkit.createInventory(m,54,Component.text(text("players-title","Admin | Pemain aktif"),NamedTextColor.GOLD));
        for(int i=0;i<45&&page*45+i<list.size();i++){
            var p=list.get(page*45+i);var head=icon(Material.PLAYER_HEAD,p.getName(),"Klik untuk mengatur kosmetik");
            var meta=(org.bukkit.inventory.meta.SkullMeta)head.getItemMeta();meta.setOwningPlayer(p);head.setItemMeta(meta);
            m.inventory.setItem(i,head);m.players.put(i,p.getUniqueId());
        }
        navigation(m,list.size());admin.openInventory(m.inventory);
    }
    private void target(Player admin,UUID id,int page){
        var p=Bukkit.getPlayer(id);var state=plugin.playerState(id).orElse(null);
        if(p==null||!admin.canSee(p)||state==null){admin.sendMessage("Pemain tidak tersedia");players(admin,0);return;}
        var defs=plugin.registry().all().stream().sorted(Comparator.comparing(CosmeticRegistry.Definition::id)).toList();
        page=Math.max(0,Math.min(page,Math.max(0,(defs.size()-1)/45)));
        var m=new PlayerMenu(admin.getUniqueId(),id,page);
        m.inventory=Bukkit.createInventory(m,54,Component.text("Admin | "+p.getName(),NamedTextColor.GOLD));
        for(int i=0;i<45&&page*45+i<defs.size();i++){
            var d=defs.get(page*45+i);boolean owned=state.owned().contains(d.id());
            m.inventory.setItem(i,icon(owned?Material.LIME_DYE:Material.GRAY_DYE,d.id(),plugin.label(d.slot()),owned?"Dimiliki":"Belum dimiliki",d.id().equals(state.equipped().get(d.slot()))?"Sedang dipakai":"Tidak dipakai","Kiri: berikan  •  Kanan: cabut"));
            m.cosmetics.put(i,d.id());
        }
        navigation(m,defs.size());m.inventory.setItem(50,icon(Material.SHEARS,text("clear","Lepas semua"),"Semua item tetap dimiliki"));admin.openInventory(m.inventory);
    }
    private void navigation(PlayerMenu m,int size){
        pageLabel(m.inventory,m.page,size);
        if(m.page>0)m.inventory.setItem(45,icon(Material.ARROW,text("previous","Sebelumnya")));
        if((m.page+1)*45<size)m.inventory.setItem(53,icon(Material.ARROW,text("next","Berikutnya")));
        m.inventory.setItem(49,icon(Material.BARRIER,text("back","Kembali")));
    }
    private static final class CatalogMenu implements InventoryHolder {
        final UUID owner;final int page;Inventory inventory;
        final Map<Integer,String> ids=new HashMap<>();
        CatalogMenu(UUID owner,int page){this.owner=owner;this.page=page;}
        public Inventory getInventory(){return inventory;}
    }
    private void catalog(Player p,int page){
        if(!p.hasPermission("vephilimcosmetic.admin"))return;
        var defs=plugin.registry().all().stream().sorted(Comparator.comparing(CosmeticRegistry.Definition::id)).toList();
        page=Math.max(0,Math.min(page,Math.max(0,(defs.size()-1)/45)));
        var m=new CatalogMenu(p.getUniqueId(),page);
        m.inventory=Bukkit.createInventory(m,54,Component.text(text("catalog-title","Admin | Katalog"),NamedTextColor.GOLD));
        for(int i=0;i<45&&page*45+i<defs.size();i++){
            var d=defs.get(page*45+i);
            var item=plugin.wardrobeIcon(d.id()).orElseGet(()->new ItemStack(Material.PAPER));
            var meta=item.getItemMeta();meta.displayName(Component.text(d.id(),NamedTextColor.GOLD));
            meta.lore(List.of("Kategori: "+plugin.label(d.slot()),"Izin: "+d.permission(),"Model: "+typeLabel(plugin.cosmeticType(d.id())),"Pemilik aktif: "+plugin.onlineOwners(d.id()),"Klik kanan untuk pratinjau","Klik kiri untuk mengatur model").stream().map(s->Component.text(s,NamedTextColor.GRAY)).toList());
            item.setItemMeta(meta);m.inventory.setItem(i,item);m.ids.put(i,d.id());
        }
        pageLabel(m.inventory,page,defs.size());
        if(page>0)m.inventory.setItem(45,icon(Material.ARROW,text("previous","Sebelumnya")));
        if((page+1)*45<defs.size())m.inventory.setItem(53,icon(Material.ARROW,text("next","Berikutnya")));
        m.inventory.setItem(49,icon(Material.BARRIER,text("back","Kembali")));
        m.inventory.setItem(50,icon(Material.CLOCK,text("refresh","Perbarui"),"Terdaftar: "+defs.size()));
        p.openInventory(m.inventory);
    }
    private static final class Imports implements InventoryHolder {
        final UUID owner;final int page;Inventory inventory;final Map<Integer,String> ids=new HashMap<>();
        Imports(UUID owner,int page){this.owner=owner;this.page=page;}
        public Inventory getInventory(){return inventory;}
    }
    private void imports(Player p,int page){
        var list=plugin.importCandidates();page=Math.max(0,Math.min(page,Math.max(0,(list.size()-1)/45)));
        var m=new Imports(p.getUniqueId(),page);m.inventory=Bukkit.createInventory(m,54,Component.text(text("import-title","Admin | Impor rig"),NamedTextColor.GOLD));
        for(int i=0;i<45&&page*45+i<list.size();i++){
            String id=list.get(page*45+i);boolean registered=plugin.registry().find(id).isPresent();
            m.inventory.setItem(i,icon(registered?Material.LIME_DYE:Material.PAPER,id,registered?"Klik untuk memuat ulang rig":"Klik untuk memeriksa dan mendaftarkan"));m.ids.put(i,id);
        }
        pageLabel(m.inventory,page,list.size());
        if(page>0)m.inventory.setItem(45,icon(Material.ARROW,text("previous","Sebelumnya")));
        m.inventory.setItem(49,icon(Material.BARRIER,text("back","Kembali")));
        m.inventory.setItem(50,icon(Material.CLOCK,text("rescan","Pindai ulang")));
        if((page+1)*45<list.size())m.inventory.setItem(53,icon(Material.ARROW,text("next","Berikutnya")));
        p.openInventory(m.inventory);
    }
    private static final class Editor implements InventoryHolder {
        final UUID owner;final String id;final int page;Inventory inventory;
        Editor(UUID owner,String id,int page){this.owner=owner;this.id=id;this.page=page;}
        public Inventory getInventory(){return inventory;}
    }
    private void editor(Player p,String id,int page){
        var a=plugin.editableTransform(id).orElse(null);
        if(a==null){p.sendMessage("Model ini tidak dapat diatur");return;}
        var m=new Editor(p.getUniqueId(),id,page);m.inventory=Bukkit.createInventory(m,27,Component.text("Atur | "+id,NamedTextColor.GOLD));
        String[] names={"X","Y","Z","Rotasi X","Rotasi Y","Rotasi Z","Ukuran"};
        float[] values={a.x(),a.y(),a.z(),a.pitch(),a.yaw(),a.roll(),a.scale()};
        for(int i=0;i<7;i++)m.inventory.setItem(10+i,icon(Material.COMPARATOR,names[i],String.format(Locale.ROOT,"%.2f",values[i]),i>=3&&i<=5?"Langkah: 5°":"Langkah: 0,05","Kiri: tambah  •  Kanan: kurangi"));
        m.inventory.setItem(18,icon(Material.ARROW,text("back","Kembali")));m.inventory.setItem(22,icon(Material.ENDER_EYE,text("preview","Pratinjau")));m.inventory.setItem(26,icon(Material.REDSTONE,text("reset","Pulihkan nilai awal")));p.openInventory(m.inventory);
    }
    private static final class Registration implements InventoryHolder {
        final UUID owner;Inventory inventory;
        Registration(UUID owner){this.owner=owner;}
        public Inventory getInventory(){return inventory;}
    }
    private static final CosmeticRegistry.Slot[] REGISTER_SLOTS={CosmeticRegistry.Slot.HAT,CosmeticRegistry.Slot.FACE,CosmeticRegistry.Slot.BACKPACK,CosmeticRegistry.Slot.WINGS,CosmeticRegistry.Slot.HAND,CosmeticRegistry.Slot.BALLOON,CosmeticRegistry.Slot.PET};
    private void registration(Player p){
        var m=new Registration(p.getUniqueId());m.inventory=Bukkit.createInventory(m,27,Component.text(text("register-title","Admin | ItemsAdder"),NamedTextColor.GOLD));
        for(int i=0;i<REGISTER_SLOTS.length;i++)m.inventory.setItem(11+i,icon(Material.NAME_TAG,plugin.label(REGISTER_SLOTS[i]),"Klik untuk menyiapkan perintah"));
        m.inventory.setItem(22,icon(Material.ARROW,text("back","Kembali")));p.openInventory(m.inventory);
    }
    private static final class Confirm implements InventoryHolder {
        final UUID owner,target;final String cosmetic;final boolean grant;final int page;Inventory inventory;
        Confirm(UUID owner,UUID target,String cosmetic,boolean grant,int page){this.owner=owner;this.target=target;this.cosmetic=cosmetic;this.grant=grant;this.page=page;}
        public Inventory getInventory(){return inventory;}
    }
    private void confirm(Player p,UUID target,String cosmetic,boolean grant,int page){
        var m=new Confirm(p.getUniqueId(),target,cosmetic,grant,page);
        m.inventory=Bukkit.createInventory(m,27,Component.text(plugin.message("confirm-title","Admin | Konfirmasi"),NamedTextColor.GOLD));
        var targetPlayer=Bukkit.getPlayer(target);
        m.inventory.setItem(13,icon(Material.PAPER,cosmetic==null?"Lepas semua kosmetik":grant?"Berikan "+cosmetic:"Cabut "+cosmetic,"Target: "+(targetPlayer==null?target.toString():targetPlayer.getName())));
        m.inventory.setItem(11,icon(Material.LIME_CONCRETE,plugin.message("confirm","Konfirmasi")));
        m.inventory.setItem(15,icon(Material.RED_CONCRETE,plugin.message("cancel","Batal")));
        p.openInventory(m.inventory);
    }
    @EventHandler public void click(InventoryClickEvent e){
        if(e.getView().getTopInventory().getHolder() instanceof Confirm c){
            e.setCancelled(true);
            if(!(e.getWhoClicked() instanceof Player p)||!c.owner.equals(p.getUniqueId())||!p.hasPermission("vephilimcosmetic.admin")||e.getClick()!=ClickType.LEFT)return;
            int slot=e.getRawSlot();
            Bukkit.getScheduler().runTask(plugin,()->{
                if(!p.isOnline()||!p.hasPermission("vephilimcosmetic.admin")||p.getOpenInventory().getTopInventory()!=c.inventory)return;
                if(slot==11){boolean ok=plugin.managePlayer(p,c.target,c.cosmetic,c.grant);p.sendMessage(ok?"Data kosmetik diperbarui":"Perubahan gagal");target(p,c.target,c.page);}
                else if(slot==15)target(p,c.target,c.page);
            });return;
        }
        if(e.getView().getTopInventory().getHolder() instanceof Registration reg){
            e.setCancelled(true);
            if(!(e.getWhoClicked() instanceof Player p)||!reg.owner.equals(p.getUniqueId())||!p.hasPermission("vephilimcosmetic.admin")||e.getClick()!=ClickType.LEFT)return;
            int slot=e.getRawSlot();Bukkit.getScheduler().runTask(plugin,()->{
                if(!p.isOnline()||!p.hasPermission("vephilimcosmetic.admin")||p.getOpenInventory().getTopInventory()!=reg.inventory)return;
                if(slot==22){open(p);return;}
                if(slot>=11&&slot<11+REGISTER_SLOTS.length){
                    String command="/cosmeticadmin registeria my_cosmetic "+REGISTER_SLOTS[slot-11].name()+" namespace:item";
                    p.closeInventory();
                    p.sendMessage(Component.text("Klik untuk mengisi ID kosmetik dan nama item ItemsAdder",NamedTextColor.GOLD).clickEvent(net.kyori.adventure.text.event.ClickEvent.suggestCommand(command)));
                }
            });return;
        }
        if(e.getView().getTopInventory().getHolder() instanceof Editor ed){
            e.setCancelled(true);
            if(!(e.getWhoClicked() instanceof Player p)||!ed.owner.equals(p.getUniqueId())||!p.hasPermission("vephilimcosmetic.admin")||(e.getClick()!=ClickType.LEFT&&e.getClick()!=ClickType.RIGHT))return;
            int slot=e.getRawSlot();boolean left=e.getClick()==ClickType.LEFT;
            Bukkit.getScheduler().runTask(plugin,()->{
                if(!p.isOnline()||!p.hasPermission("vephilimcosmetic.admin")||p.getOpenInventory().getTopInventory()!=ed.inventory)return;
                if(left&&slot==18){catalog(p,ed.page);return;}
                if(left&&slot==22){plugin.previewCosmetic(p,ed.id);return;}
                if(left&&slot==26){plugin.editTransform(p,ed.id,-1,0);editor(p,ed.id,ed.page);return;}
                if(slot>=10&&slot<=16){int axis=slot-10;float step=axis>=3&&axis<=5?5f:.05f;if(!plugin.editTransform(p,ed.id,axis,left?step:-step))p.sendMessage("Nilai di luar batas atau gagal disimpan");editor(p,ed.id,ed.page);}
            });return;
        }
        if(e.getView().getTopInventory().getHolder() instanceof Imports im){
            e.setCancelled(true);
            if(!(e.getWhoClicked() instanceof Player p)||!im.owner.equals(p.getUniqueId())||!p.hasPermission("vephilimcosmetic.admin")||e.getClick()!=ClickType.LEFT)return;
            int slot=e.getRawSlot();Bukkit.getScheduler().runTask(plugin,()->{
                if(!p.isOnline()||!p.hasPermission("vephilimcosmetic.admin")||p.getOpenInventory().getTopInventory()!=im.inventory)return;
                if(slot==49)open(p);else if(slot==45)imports(p,im.page-1);else if(slot==53)imports(p,im.page+1);else if(slot==50)imports(p,im.page);else if(im.ids.containsKey(slot)){p.sendMessage(plugin.reloadRig(p,im.ids.get(slot)));imports(p,im.page);}
            });return;
        }
        if(e.getView().getTopInventory().getHolder() instanceof CatalogMenu cm){
            e.setCancelled(true);
            if(!(e.getWhoClicked() instanceof Player p)||!cm.owner.equals(p.getUniqueId())||!p.hasPermission("vephilimcosmetic.admin")||(e.getClick()!=ClickType.LEFT&&e.getClick()!=ClickType.RIGHT))return;
            int slot=e.getRawSlot();boolean left=e.getClick()==ClickType.LEFT;
            if(slot<0||slot>=54)return;
            Bukkit.getScheduler().runTask(plugin,()->{
                if(!p.isOnline()||!p.hasPermission("vephilimcosmetic.admin")||p.getOpenInventory().getTopInventory()!=cm.inventory)return;
                if(left&&slot==49)open(p);
                else if(left&&slot==45)catalog(p,cm.page-1);
                else if(left&&slot==53)catalog(p,cm.page+1);
                else if(left&&slot==50)catalog(p,cm.page);
                else if(left&&cm.ids.containsKey(slot))editor(p,cm.ids.get(slot),cm.page);
                else if(!left&&cm.ids.containsKey(slot))plugin.previewCosmetic(p,cm.ids.get(slot));
            });return;
        }
        if(e.getView().getTopInventory().getHolder() instanceof PlayerMenu pm){
            e.setCancelled(true);
            if(!(e.getWhoClicked() instanceof Player p)||!pm.owner.equals(p.getUniqueId())||!p.hasPermission("vephilimcosmetic.admin")||(e.getClick()!=ClickType.LEFT&&e.getClick()!=ClickType.RIGHT))return;
            int slot=e.getRawSlot();boolean left=e.getClick()==ClickType.LEFT;
            if(slot<0||slot>=54)return;
            Bukkit.getScheduler().runTask(plugin,()->{
                if(!p.isOnline()||!p.hasPermission("vephilimcosmetic.admin")||p.getOpenInventory().getTopInventory()!=pm.inventory)return;
                if(left&&slot==49){if(pm.target==null)open(p);else players(p,0);return;}
                if(left&&(slot==45||slot==53)){int next=pm.page+(slot==45?-1:1);if(pm.target==null)players(p,next);else target(p,pm.target,next);return;}
                if(pm.target==null){if(left&&pm.players.containsKey(slot))target(p,pm.players.get(slot),0);return;}
                if(pm.cosmetics.containsKey(slot)||(left&&slot==50)){
                    confirm(p,pm.target,pm.cosmetics.get(slot),left,pm.page);
                }
            });return;
        }
        if(!(e.getView().getTopInventory().getHolder() instanceof Menu m))return;
        e.setCancelled(true);
        if(!(e.getWhoClicked() instanceof Player p)||!m.owner.equals(p.getUniqueId())||!p.hasPermission("vephilimcosmetic.admin")||e.getClick()!=ClickType.LEFT)return;
        int slot=e.getRawSlot();
        Bukkit.getScheduler().runTask(plugin,()->{
            if(!p.isOnline()||!p.hasPermission("vephilimcosmetic.admin")||p.getOpenInventory().getTopInventory()!=m.inventory)return;
            if(slot==22){if(m.diagnostics)open(p);else p.closeInventory();}
            else if(m.diagnostics&&slot==23)open(p,true);
            else if(!m.diagnostics&&slot==20){p.sendMessage(plugin.reloadAll(p));open(p);}
            else if(!m.diagnostics&&slot==10)players(p,0);
            else if(!m.diagnostics&&slot==11)catalog(p,0);
            else if(!m.diagnostics&&slot==12)imports(p,0);
            else if(!m.diagnostics&&slot==13)catalog(p,0);
            else if(!m.diagnostics&&slot==14)open(p,true);
            else if(!m.diagnostics&&slot==16)registration(p);
            else if(!m.diagnostics&&slot==24){p.sendMessage("Jurnal: plugins/VephilimCosmetic/purchase-journal/");p.sendMessage("Periksa transaksi tertunda secara manual. Jangan mengulang pembayaran.");}
            else if(!m.diagnostics&&slot==15)p.performCommand("cosmetic");
        });
    }
    @EventHandler public void drag(InventoryDragEvent e){if(e.getView().getTopInventory().getHolder() instanceof Menu||e.getView().getTopInventory().getHolder() instanceof PlayerMenu||e.getView().getTopInventory().getHolder() instanceof CatalogMenu||e.getView().getTopInventory().getHolder() instanceof Imports||e.getView().getTopInventory().getHolder() instanceof Editor||e.getView().getTopInventory().getHolder() instanceof Registration||e.getView().getTopInventory().getHolder() instanceof Confirm)e.setCancelled(true);}
}
