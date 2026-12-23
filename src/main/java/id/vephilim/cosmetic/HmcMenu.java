package id.vephilim.cosmetic;

import java.io.File;
import com.hibiscusmc.hmccosmetics.api.HMCCosmeticsAPI;
import com.hibiscusmc.hmccosmetics.cosmetic.Cosmetic;
import java.util.*;
import java.util.function.Consumer;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import static net.kyori.adventure.text.format.NamedTextColor.*;

public final class HmcMenu implements Listener {
    private final HmcAddon plugin;
    private final NamespacedKey favoritesKey;
    private YamlConfiguration config = new YamlConfiguration();
    private static final String FILE="menus/main.yml";
    private static final String NS="vephilim_gui";
    private static final int LIMIT=256;

    public HmcMenu(HmcAddon plugin){
        this.plugin=plugin;
        favoritesKey=new NamespacedKey(plugin,"favorites");
        if(!new File(plugin.getDataFolder(),FILE).exists())plugin.saveResource(FILE,false);
        reload();
    }

    void reload(){
        try(var in=new java.io.InputStreamReader(Objects.requireNonNull(plugin.getResource(FILE)),java.nio.charset.StandardCharsets.UTF_8)){
            var defaults=YamlConfiguration.loadConfiguration(in);
            if(config.getKeys(false).isEmpty())config=defaults;
            var candidate=new YamlConfiguration();
            candidate.load(new File(plugin.getDataFolder(),FILE));
            for(String view:List.of("main","catalog","presets")){
                int low=view.equals("catalog")?45:0;
                int high=view.equals("main")?45:view.equals("catalog")?54:27;
                var occupied=new HashSet<Integer>();
                for(String id:Objects.requireNonNull(defaults.getConfigurationSection("slots."+view)).getKeys(false)){
                    String key="slots."+view+"."+id;
                    int slot=candidate.getInt(key,-1);
                    if(!candidate.isInt(key)||slot<low||slot>=high||!occupied.add(slot))throw new IllegalArgumentException(key);
                }
            }
            config=candidate;
        }catch(Exception ex){
            plugin.getLogger().warning(FILE+" tidak valid, tetap memakai menu sebelumnya. "+ex.getMessage());
        }
    }

    private Set<String> favorites(Player p){
        String value=p.getPersistentDataContainer().getOrDefault(favoritesKey,PersistentDataType.STRING,"");
        var result=new TreeSet<String>();
        for(String id:value.split(","))if(id.matches("[a-z0-9_-]{1,64}"))result.add(id);
        return result;
    }

    private void star(Player p,String id){
        var current=favorites(p);
        if(!current.remove(id)){
            current.removeIf(key->HMCCosmeticsAPI.getCosmetic(key)==null);
            if(current.size()>=LIMIT){p.sendMessage("Favorit penuh. Lepaskan satu dulu.");return;}
            current.add(id);
        }
        p.getPersistentDataContainer().set(favoritesKey,PersistentDataType.STRING,String.join(",",current));
    }

    private static ItemStack icon(ItemStack source,String label,NamedTextColor color,String... lore){
        var item=source.clone();
        var meta=item.getItemMeta();
        meta.displayName(Component.text(label,color).decoration(TextDecoration.ITALIC,false));
        meta.lore(Arrays.stream(lore).filter(s->!s.isBlank()).map(s->Component.text(s,GRAY).decoration(TextDecoration.ITALIC,false)).toList());
        item.setItemMeta(meta);
        return item;
    }

    private final class View implements InventoryHolder {
        final UUID owner;
        final Inventory inventory;
        final String view;
        final boolean custom;
        final Map<Integer,Consumer<ClickType>> actions=new HashMap<>();
        View(Player p,String view,int size,String label,char glyph){
            owner=p.getUniqueId();
            this.view=view;
            custom=config.getBoolean("itemsadder",true)&&plugin.packReady(owner)
                    &&plugin.itemsAdder().resolve(NS+":wings").isPresent();
            Component title=custom?Component.text("\uE7A0"+glyph,WHITE).font(Key.key(NS+":menu")):Component.text(label,DARK_PURPLE);
            inventory=Bukkit.createInventory(this,size,title);
        }
        public Inventory getInventory(){return inventory;}
        void button(String id,Material fallback,String name,Consumer<Player> action,String... lore){
            int pos=config.getInt("slots."+view+"."+id);
            String asset=id.startsWith("set")?"save":id;
            String key=config.getString("icons."+asset,config.getString("namespace",NS)+":"+asset);
            var source=custom && (!view.equals("main") || !Set.of("face","wings","aura","pet","trail","emote","spray").contains(id) || config.contains("icons."+asset))?plugin.itemsAdder().resolve(key).orElseGet(()->new ItemStack(fallback)):new ItemStack(fallback);
            inventory.setItem(pos,icon(source,name,id.equals("close")?RED:GOLD,lore));
            actions.put(pos,type->{
                Player p=Bukkit.getPlayer(owner);
                if(p!=null&&type==ClickType.LEFT)action.accept(p);
            });
        }
    }

    private static final String[] SLOTS={"HELMET","CHESTPLATE","LEGGINGS","BACKPACK","MAINHAND","BALLOON","BOOTS","OFFHAND"};
    private static final String[] BUTTONS={"hat","face","wings","backpack","hand","balloon","aura","pet"};
    private static final Material[] MATERIALS={Material.GOLDEN_HELMET,Material.IRON_CHESTPLATE,Material.IRON_LEGGINGS,Material.CHEST,Material.STICK,Material.LEAD,Material.IRON_BOOTS,Material.SHIELD};
    private static final String[] NAMES={"Kepala","Baju","Celana","Punggung & sayap","Tangan utama","Balon","Sepatu","Tangan kedua"};

    private boolean ready(Player p){
        if (!p.hasPermission("vephilimcosmetic.use")) return false;
        if (HMCCosmeticsAPI.getUser(p.getUniqueId())!=null) return true;
        p.sendMessage("Data HMCCosmetics belum siap."); return false;
    }

    public void open(Player p,int ignored){
        if(!ready(p))return;
        var user=HMCCosmeticsAPI.getUser(p.getUniqueId());
        var v=new View(p,"main",45,"Vephilim ✦ Koleksi",'\uE7A1');
        for(int i=0;i<SLOTS.length;i++){
            String slot=SLOTS[i];
            v.button(BUTTONS[i],MATERIALS[i],NAMES[i],q->catalog(q,0,slot,false,false,false,""));
        }
        v.button("trail",Material.EMERALD,"Toko kosmetik",this::shop);
        v.button("emote",Material.OAK_DOOR,user.isInWardrobe()?"Keluar ruang ganti":"Masuk ruang ganti",plugin::room);
        v.button("spray",Material.SHEARS,"Lepas semua",q->{
            var u=HMCCosmeticsAPI.getUser(q.getUniqueId());
            if(u==null)return;
            for(var slot:List.copyOf(u.getSlotsWithCosmetics()))HMCCosmeticsAPI.unequipCosmetic(u,slot);
            open(q,0);
        });
        v.button("all",Material.CHEST,"Semua kosmetik",q->catalog(q,0,null,false,false,false,""));
        v.button("owned",Material.ENDER_CHEST,"Milikku",q->catalog(q,0,null,true,false,false,""));
        v.button("favorites",Material.NETHER_STAR,"Favorit",q->catalog(q,0,null,false,true,false,""));
        v.button("search",Material.COMPASS,"Cari kosmetik",this::prompt);
        v.button("presets",Material.BOOK,"Set pakaian",this::presets);
        v.button("close",Material.BARRIER,"Tutup",Player::closeInventory);
        p.openInventory(v.inventory);
    }

    private void prompt(Player p){
        p.closeInventory();
        p.sendMessage(Component.text("Klik untuk mengetik /vcos cari <nama>",GOLD)
                .clickEvent(ClickEvent.suggestCommand("/vcos cari ")));
    }
    void shop(Player p){catalog(p,0,null,false,false,true,"");}
    void search(Player p,String input){
        String term=input.strip().toLowerCase(Locale.ROOT).replace(' ','_');
        if(term.isEmpty()||term.length()>64){p.sendMessage("Masukkan 1–64 karakter.");return;}
        catalog(p,0,null,false,false,false,term);
    }

    private void catalog(Player p,int requested,String category,boolean owned,boolean starred,boolean shop,String term){
        if(!ready(p))return;
        var user=HMCCosmeticsAPI.getUser(p.getUniqueId());
        plugin.shop.syncRole(p);
        boolean admin=plugin.shop.admin(p);
        var stars=favorites(p);
        var defs=HMCCosmeticsAPI.getAllCosmetics().stream()
            .filter(c->category==null||category.equalsIgnoreCase(c.getSlot().getName()))
            .filter(c->!owned||admin||user.canEquipCosmetic(c,true))
            .filter(c->!starred||stars.contains(c.getId()))
            .filter(c->!shop||plugin.shop.price(c)>0)
            .filter(c->c.getId().toLowerCase(Locale.ROOT).contains(term))
            .sorted(Comparator.comparing(Cosmetic::getId)).toList();
        int pages=Math.max(1,(defs.size()+44)/45);
        int page=Math.clamp(requested,0,pages-1);
        String label=(shop?"Toko":category==null?"Koleksi":category)+" · "+(page+1)+"/"+pages;
        var v=new View(p,"catalog",54,label,'\uE7A2');
        if(defs.isEmpty())v.inventory.setItem(22,icon(new ItemStack(Material.PAPER),shop?"Belum ada harga":"Belum ada kosmetik",GRAY));
        for(int i=0;i<45&&page*45+i<defs.size();i++){
            var c=defs.get(page*45+i);
            String id=c.getId();
            boolean mine=admin||user.canEquipCosmetic(c,true);
            boolean worn=c.equals(user.getCosmetic(c.getSlot()));
            double price=plugin.shop.price(c);
            ItemStack item=c.getItem();
            if(item==null||item.getType().isAir())item=new ItemStack(Material.NAME_TAG);
            v.inventory.setItem(i,icon(item,(stars.contains(id)?"★ ":"")+id,worn?GREEN:mine?GOLD:GRAY,
                c.getSlot().getName(),worn?"Klik untuk lepas":mine?"Klik untuk pasang":price>0?"Beli • "+price:"Terkunci",
                admin?"Akses admin • "+(price>0?"Harga: "+price:"Belum dijual"):"",
                "Shift + klik kiri untuk favorit",admin?"Klik kanan: atur harga":""));
            v.actions.put(i,type->{
                plugin.shop.syncRole(p);
                var current=HMCCosmeticsAPI.getCosmetic(id);
                var u=HMCCosmeticsAPI.getUser(p.getUniqueId());
                if(current==null||u==null)return;
                if(type==ClickType.RIGHT && p.hasPermission("vephilimcosmetic.admin")){
                    p.closeInventory();
                    p.sendMessage(Component.text("Klik untuk mengatur harga "+id+" (0 untuk hapus)",GOLD)
                        .clickEvent(ClickEvent.suggestCommand("/cosmeticadmin price "+id+" ")));
                    return;
                }
                if(type==ClickType.SHIFT_LEFT)star(p,id);
                else if(type==ClickType.LEFT){
                    if(current.equals(u.getCosmetic(current.getSlot())))HMCCosmeticsAPI.unequipCosmetic(u,current.getSlot());
                    else switch(ShopRules.action(plugin.shop.admin(p),u.canEquipCosmetic(current,true),
                            !admin && !mine && price>0 && price==plugin.shop.price(current))){
                        case EQUIP -> HMCCosmeticsAPI.equipCosmetic(u,current);
                        case BUY -> plugin.shop.buy(p,current);
                        case LOCKED -> p.sendMessage("Kosmetik terkunci atau harga berubah.");
                    }
                }
                catalog(p,page,category,owned,starred,shop,term);
            });
        }
        if(page>0)v.button("previous",Material.ARROW,"Sebelumnya",q->catalog(q,page-1,category,owned,starred,shop,term));
        if(page+1<pages)v.button("next",Material.ARROW,"Berikutnya",q->catalog(q,page+1,category,owned,starred,shop,term));
        v.button("home",Material.COMPASS,"Kategori",q->open(q,0),label);
        v.button("search",Material.SPYGLASS,"Cari",this::prompt,term);
        v.button("favorites",Material.NETHER_STAR,"Favorit",q->catalog(q,0,category,owned,!starred,shop,term));
        v.button("filter",Material.HOPPER,owned?"Semua":"Milikku",q->catalog(q,0,category,!owned,starred,shop,term));
        v.button("presets",Material.BOOK,"Set pakaian",this::presets);
        v.button("clear",Material.BRUSH,"Reset filter",q->catalog(q,0,category,false,false,shop,""));
        v.button("close",Material.BARRIER,"Tutup",Player::closeInventory);
        p.openInventory(v.inventory);
    }

    private void presets(Player p){
        if(!ready(p))return;
        var v=new View(p,"presets",27,"Set pakaian",'\uE7A3');
        for(int i=1;i<=5;i++){
            String id="set"+i;
            var key=new NamespacedKey(plugin,"hmc_"+id);
            var data=p.getPersistentDataContainer();
            var saved=data.get(key,PersistentDataType.STRING);
            v.button(id,Material.BOOK,"Set "+i,q->{},saved==null?"Kosong":saved,"Kiri: pakai • Kanan: simpan");
            v.actions.put(config.getInt("slots.presets."+id),type->{
                var u=HMCCosmeticsAPI.getUser(p.getUniqueId());
                if(u==null)return;
                if(type==ClickType.RIGHT){
                    var ids=u.getSlotsWithCosmetics().stream().map(u::getCosmetic).filter(Objects::nonNull).map(Cosmetic::getId).toList();
                    data.set(key,PersistentDataType.STRING,String.join(",",ids));
                }else if(type==ClickType.LEFT&&saved!=null){
                    var items=Arrays.stream(saved.split(",")).filter(s->!s.isEmpty()).map(HMCCosmeticsAPI::getCosmetic).toList();
                    plugin.shop.syncRole(p);
                    if(items.stream().anyMatch(c->c==null||(!plugin.shop.admin(p)&&!u.canEquipCosmetic(c,true)))){
                        p.sendMessage("Set tidak tersedia atau izin berubah.");return;
                    }
                    for(var slot:List.copyOf(u.getSlotsWithCosmetics()))
                        if(items.stream().noneMatch(c->c.getSlot().equals(slot)))HMCCosmeticsAPI.unequipCosmetic(u,slot);
                    for(var c:items)if(!c.equals(u.getCosmetic(c.getSlot())))HMCCosmeticsAPI.equipCosmetic(u,c);
                }
                presets(p);
            });
        }
        v.button("back",Material.ARROW,"Kembali",q->open(q,0));
        p.openInventory(v.inventory);
    }
    @EventHandler public void click(InventoryClickEvent e){
        if(!(e.getView().getTopInventory().getHolder() instanceof View v))return;
        e.setCancelled(true);
        if(!(e.getWhoClicked() instanceof Player p)||!p.getUniqueId().equals(v.owner))return;
        var click=e.getClick();
        if(click!=ClickType.LEFT&&click!=ClickType.RIGHT&&click!=ClickType.SHIFT_LEFT)return;
        var action=v.actions.get(e.getRawSlot());
        if(action==null)return;
        Bukkit.getScheduler().runTask(plugin,()->{
            if(p.isOnline()&&p.hasPermission("vephilimcosmetic.use")&&p.getOpenInventory().getTopInventory()==v.inventory)
                action.accept(click);
        });
    }
    @EventHandler public void drag(InventoryDragEvent e){
        if(e.getView().getTopInventory().getHolder() instanceof View)e.setCancelled(true);
    }
}
