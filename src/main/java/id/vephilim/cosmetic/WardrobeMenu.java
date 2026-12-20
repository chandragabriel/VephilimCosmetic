package id.vephilim.cosmetic;

import java.io.File;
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

public final class WardrobeMenu implements Listener {
    private final VephilimCosmetic plugin;
    private final NamespacedKey favoritesKey;
    private YamlConfiguration config = new YamlConfiguration();
    private static final String FILE="menus/main.yml";
    private static final String NS="vephilim_gui";
    private static final int LIMIT=256;
    private static final List<CosmeticRegistry.Slot> CATEGORIES=Arrays.stream(CosmeticRegistry.Slot.values())
            .filter(s->s!=CosmeticRegistry.Slot.BELT).toList();

    public WardrobeMenu(VephilimCosmetic plugin){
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
            current.removeIf(key->plugin.registry().find(key).isEmpty());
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
            var source=custom?plugin.itemsAdder().resolve(key).orElseGet(()->new ItemStack(fallback)):new ItemStack(fallback);
            inventory.setItem(pos,icon(source,name,id.equals("close")?RED:GOLD,lore));
            actions.put(pos,type->{
                Player p=Bukkit.getPlayer(owner);
                if(p!=null&&type==ClickType.LEFT)action.accept(p);
            });
        }
    }

    public void open(Player p,int ignored){
        var state=plugin.playerState(p.getUniqueId()).orElse(null);
        if(state==null||!p.hasPermission("vephilimcosmetic.use"))return;
        var v=new View(p,"main",45,"Vephilim  ✦  Koleksi",'\uE7A1');
        var owned=state.owned();
        var all=plugin.registry().all();
        for(var slot:CATEGORIES){
            Material material=switch(slot){
                case HAT->Material.GOLDEN_HELMET;case FACE->Material.SPYGLASS;
                case BACKPACK->Material.CHEST;case WINGS->Material.ELYTRA;
                case HAND->Material.STICK;case BELT->Material.LEATHER;
                case BALLOON->Material.LEAD;case AURA->Material.BLAZE_POWDER;
                case PET->Material.BONE;case EMOTE->Material.NOTE_BLOCK;
                case TRAIL->Material.FIREWORK_STAR;case SPRAY->Material.PAINTING;
            };
            var list=all.stream().filter(d->d.slot()==slot).toList();
            long count=list.stream().filter(d->owned.contains(d.id())).count();
            v.button(slot.name().toLowerCase(Locale.ROOT),material,plugin.label(slot),
                    who->catalog(who,0,slot,false,false,""),"Dimiliki "+count+" / "+list.size(),
                    "Terpasang: "+state.equipped().getOrDefault(slot,"—"));
        }
        v.button("all",Material.CHEST,"Semua kosmetik",who->catalog(who,0,null,false,false,""));
        v.button("owned",Material.ENDER_CHEST,"Milikku",who->catalog(who,0,null,true,false,""));
        v.button("favorites",Material.NETHER_STAR,"Favorit",who->catalog(who,0,null,false,true,""),"Shift + klik kiri pada kosmetik untuk menandai");
        v.button("search",Material.COMPASS,"Cari kosmetik",this::prompt);
        v.button("presets",Material.BOOK,"Set pakaian",this::presets);
        v.button("close",Material.BARRIER,"Tutup",Player::closeInventory);
        p.openInventory(v.inventory);
    }

    private void prompt(Player p){
        p.closeInventory();
        p.sendMessage(Component.text("Klik untuk mengetik /cosmetic cari <nama>",GOLD)
                .clickEvent(ClickEvent.suggestCommand("/cosmetic cari ")));
    }
    public void search(Player p,String input){
        String term=input.strip().toLowerCase(Locale.ROOT).replace(' ','_');
        if(term.isEmpty()||term.length()>64){p.sendMessage("Masukkan nama sepanjang 1–64 karakter.");return;}
        catalog(p,0,null,false,false,term);
    }
    private void catalog(Player p,int requested,CosmeticRegistry.Slot category,boolean ownedOnly,boolean starred,String term){
        var state=plugin.playerState(p.getUniqueId()).orElse(null);
        if(state==null||!p.hasPermission("vephilimcosmetic.use"))return;
        var owned=state.owned();
        var equipped=state.equipped();
        var stars=favorites(p);
        var defs=plugin.registry().all().stream().filter(d->category==null||d.slot()==category)
            .filter(d->!ownedOnly||owned.contains(d.id())).filter(d->!starred||stars.contains(d.id()))
            .filter(d->d.id().contains(term)||plugin.label(d.slot()).toLowerCase(Locale.ROOT).replace(' ','_').contains(term))
            .sorted(Comparator.comparing(CosmeticRegistry.Definition::id)).toList();
        int pages=Math.max(1,(defs.size()+44)/45);
        int page=Math.clamp(requested,0,pages-1);
        String label=(category==null?"Semua":plugin.label(category))+" · "+(page+1)+"/"+pages;
        var v=new View(p,"catalog",54,label,'\uE7A2');
        if(defs.isEmpty())v.inventory.setItem(22,icon(new ItemStack(Material.PAPER),"Belum ada kosmetik",GRAY,"Coba kategori atau filter lain."));
        for(int i=0;i<45&&page*45+i<defs.size();i++){
            var d=defs.get(page*45+i);
            String id=d.id();
            boolean mine=owned.contains(id), worn=id.equals(equipped.get(d.slot()));
            boolean allowed=p.hasPermission(d.permission())&&plugin.characterAllows(p,id);
            boolean temporary=d.slot()==CosmeticRegistry.Slot.EMOTE||d.slot()==CosmeticRegistry.Slot.SPRAY;
            var price=plugin.cosmeticPrice(id);
            boolean buy=!mine&&allowed&&price.isPresent()&&plugin.getConfig().getBoolean("economy-purchases.enabled",false);
            var model=plugin.wardrobeIcon(id).orElseGet(()->new ItemStack(Material.NAME_TAG));
            v.inventory.setItem(i,icon(model,(stars.contains(id)?"★ ":"")+id,!mine||!allowed?GRAY:worn?GREEN:GOLD,
                plugin.label(d.slot())+" · "+(!mine||!allowed?"Terkunci":worn?"Terpasang":"Dimiliki"),
                buy?"Klik kiri: beli "+price.getAsDouble():mine&&allowed?"Klik kiri: "+(temporary?"gunakan":worn?"lepas":"pasang"):"",
                temporary?"":"Klik kanan: coba 15 detik","Shift + klik kiri: "+(stars.contains(id)?"hapus dari":"tambah ke")+" favorit"));
            v.actions.put(i,type->{
                if(plugin.registry().find(id).isEmpty())return;
                if(type==ClickType.RIGHT){if(!temporary)plugin.previewCosmetic(p,id);return;}
                if(type==ClickType.SHIFT_LEFT)star(p,id);
                else if(type==ClickType.LEFT){plugin.toggleCosmetic(p,id);if(temporary)return;}
                catalog(p,page,category,ownedOnly,starred,term);
            });
        }
        if(page>0)v.button("previous",Material.ARROW,"Sebelumnya",q->catalog(q,page-1,category,ownedOnly,starred,term));
        if(page+1<pages)v.button("next",Material.ARROW,"Berikutnya",q->catalog(q,page+1,category,ownedOnly,starred,term));
        v.button("home",Material.COMPASS,"Kategori",q->open(q,0),label);
        v.button("search",Material.SPYGLASS,"Cari kosmetik",this::prompt,term);
        v.button("favorites",Material.NETHER_STAR,starred?"Favorit aktif":"Hanya favorit",q->catalog(q,0,category,ownedOnly,!starred,term));
        v.button("filter",Material.HOPPER,ownedOnly?"Tampilkan semua":"Hanya milikku",q->catalog(q,0,category,!ownedOnly,starred,term));
        v.button("presets",Material.BOOK,"Set pakaian",this::presets);
        v.button("clear",Material.BRUSH,"Reset filter",q->catalog(q,0,category,false,false,""));
        v.button("close",Material.BARRIER,"Tutup",Player::closeInventory);
        p.openInventory(v.inventory);
    }

    private void presets(Player p){
        var v=new View(p,"presets",27,"Set pakaian",'\uE7A3');
        for(int i=1;i<=5;i++){
            int index=i;
            String id="set"+index;
            v.button(id,Material.BOOK,"Set "+index,q->{},plugin.presetStatus(p.getUniqueId(),index),
                "Klik kiri: gunakan","Klik kanan: simpan / timpa");
            v.actions.put(config.getInt("slots.presets."+id),type->{
                if(type==ClickType.SHIFT_LEFT)return;
                plugin.preset(p,index,type==ClickType.RIGHT);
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
