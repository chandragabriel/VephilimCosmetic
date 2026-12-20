package id.vephilim.cosmetic;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import java.util.*;
import java.io.IOException;
public final class VephilimCosmetic extends JavaPlugin implements Listener {
    private CosmeticRegistry registry = new CosmeticRegistry();
    private final Map<UUID,PlayerCosmetics> players = new HashMap<>();
    private PlayerDataStore store;
    private final SnapshotQueue queue=new SnapshotQueue();
    private final java.util.concurrent.atomic.AtomicBoolean draining=new java.util.concurrent.atomic.AtomicBoolean();
    boolean packReady(UUID id){return "SUCCESSFULLY_LOADED".equals(packStatus.get(id));}
    private CosmeticCatalog catalog;
    private WardrobeMenu wardrobe;
    private AdminMenu adminMenu;
    private final SprayEngine sprays=new SprayEngine();
    private final EmoteEngine emotes=new EmoteEngine();
    private final AuraEngine auras=new AuraEngine();
    private final TrailEngine trails=new TrailEngine();
    private final Map<UUID,String> packStatus=new HashMap<>();
    private final Set<String> missingModels=new HashSet<>();
    private boolean itemsAdderReloadHook;
    public int missingModelCount(){return missingModels.size();}
    public boolean itemsAdderReloadHook(){return itemsAdderReloadHook;}
    public long loadedPackPlayers(){return packStatus.values().stream().filter("SUCCESSFULLY_LOADED"::equals).count();}
    private void syncItemsAdder(boolean force){
        var ids=catalog.customIds();var missing=new HashSet<String>();
        for(String id:ids)if(catalog.model(id).isEmpty())missing.add(id);
        var changed=new HashSet<String>(missingModels);changed.addAll(missing);
        var same=new HashSet<String>(missingModels);same.retainAll(missing);changed.removeAll(same);
        missingModels.clear();missingModels.addAll(missing);
        if(force)changed.addAll(ids);
        if(changed.isEmpty())return;
        for(var p:getServer().getOnlinePlayers()){
            var state=players.get(p.getUniqueId());
            if(state!=null&&state.equipped().values().stream().anyMatch(changed::contains))refresh(p);
        }
    }
    private void hookItemsAdderReload(){
        var ia=getServer().getPluginManager().getPlugin("ItemsAdder");
        if(ia==null||!ia.isEnabled())return;
        try{
            var type=Class.forName("dev.lone.itemsadder.api.Events.ItemsAdderLoadDataEvent",false,ia.getClass().getClassLoader()).asSubclass(Event.class);
            getServer().getPluginManager().registerEvent(type,this,EventPriority.MONITOR,(listener,event)->getServer().getScheduler().runTaskLater(this,()->syncItemsAdder(true),2L),this);
            itemsAdderReloadHook=true;
        }catch(ReflectiveOperationException|LinkageError|RuntimeException e){getLogger().info("ItemsAdder reload event unavailable; periodic model checks enabled");}
    }
    @EventHandler public void resourcePack(PlayerResourcePackStatusEvent event){
        var p=event.getPlayer();packStatus.put(p.getUniqueId(),event.getStatus().name());
        if(event.getStatus().name().equals("SUCCESSFULLY_LOADED"))getServer().getScheduler().runTask(this,()->{if(p.isOnline())refresh(p);});
    }
    public String registerItemsAdder(org.bukkit.entity.Player admin,String id,CosmeticRegistry.Slot slot,String custom){
        if(!admin.hasPermission("vephilimcosmetic.admin"))return "Akses ditolak";
        if(!id.matches("[a-z0-9_-]{1,64}")||registry.find(id).isPresent()||getConfig().contains("cosmetics."+id))return "ID kosmetik salah atau sudah terdaftar";
        if(itemsAdder.resolve(custom).isEmpty())return "Model ItemsAdder tidak tersedia";
        try{Attachment.forSlot(slot);}catch(IllegalArgumentException e){return "Unsupported slot";}
        String path="cosmetics."+id;
        getConfig().set(path+".slot",slot.name());getConfig().set(path+".itemsadder",custom);getConfig().set(path+".permission","vephilimcosmetic.use");
        try{getConfig().save(new java.io.File(getDataFolder(),"config.yml"));}
        catch(IOException e){getConfig().set(path,null);getLogger().warning("Cannot save cosmetic: "+e.getMessage());return "Configuration save failed";}
        catalog.registerCustom(registry,id,slot,custom,"vephilimcosmetic.use");
        getLogger().info(admin.getName()+" registered ItemsAdder cosmetic "+id+" ("+custom+")");
        return "Registered "+id;
    }
    private final ItemsAdderHook itemsAdder=new ItemsAdderHook();
    public ItemsAdderHook itemsAdder(){return itemsAdder;}
    private final Set<UUID> storageFailures=new HashSet<>();
    public int storageFailureCount(){return storageFailures.size();}
    public int loadedPlayerCount(){return players.size();}
    public int previewCount(){return previews.size();}
    public int importedCount(){return imported.size()+(wings==null?0:1);}
    public int invalidTransformCount(){
        int count=0;
        for(var d:registry.all())try{editableTransform(d.id());}catch(RuntimeException e){count++;}
        return count;
    }
    public Optional<Attachment> editableTransform(String id){
        boolean animated=imported.containsKey(id)||(WINGS_ID.equals(id)&&wings!=null);
        if(!animated&&catalog.model(id).isEmpty())return Optional.empty();
        var base=animated?new Attachment(0,0,-.25f,0,0,0,1):catalog.attachment(id);var path="transform-overrides."+id+".";
        return Optional.of(new Attachment((float)getConfig().getDouble(path+"x",base.x()),(float)getConfig().getDouble(path+"y",base.y()),(float)getConfig().getDouble(path+"z",base.z()),(float)getConfig().getDouble(path+"pitch",base.pitch()),(float)getConfig().getDouble(path+"yaw",base.yaw()),(float)getConfig().getDouble(path+"roll",base.roll()),(float)getConfig().getDouble(path+"scale",base.scale())));
    }
    public boolean editTransform(org.bukkit.entity.Player admin,String id,int axis,float delta){
        if(!admin.hasPermission("vephilimcosmetic.admin"))return false;
        var old=editableTransform(id).orElse(null);if(old==null)return false;
        String path="transform-overrides."+id;
        if(axis==-1)getConfig().set(path,null);
        else {
            float[] v={old.x(),old.y(),old.z(),old.pitch(),old.yaw(),old.roll(),old.scale()};
            if(axis<0||axis>=v.length)return false;
            v[axis]+=delta;
            if(axis>=3&&axis<=5)v[axis]=((v[axis]+180)%360+360)%360-180;
            try{new Attachment(v[0],v[1],v[2],v[3],v[4],v[5],v[6]);}catch(IllegalArgumentException e){return false;}
            String[] keys={"x","y","z","pitch","yaw","roll","scale"};
            for(int i=0;i<keys.length;i++)getConfig().set(path+"."+keys[i],v[i]);
        }
        saveConfig();
        for(var player:getServer().getOnlinePlayers()){var state=players.get(player.getUniqueId());if(state!=null&&state.equipped().containsValue(id))refresh(player);}
        return true;
    }
    public String cosmeticType(String id){if(catalog.emote(id).isPresent())return "Temporary emote";if(catalog.trail(id).isPresent())return "Particle trail";if(catalog.aura(id).isPresent())return "Particle aura";return (WINGS_ID.equals(id)&&wings!=null||imported.containsKey(id))?"Animated rig":catalog.model(id).isPresent()?"Static model":"Unavailable";}
    public long onlineOwners(String id){return getServer().getOnlinePlayers().stream().filter(p->{var s=players.get(p.getUniqueId());return s!=null&&s.owned().contains(id);}).count();}
    public boolean managePlayer(org.bukkit.entity.Player admin,UUID target,String cosmetic,boolean grant){
        if(!admin.hasPermission("vephilimcosmetic.admin"))return false;
        var p=getServer().getPlayer(target);var state=players.get(target);if(p==null||state==null)return false;
        var before=state.snapshot();
        if(cosmetic==null){for(var slot:CosmeticRegistry.Slot.values())state.unequip(slot);}
        else {var d=registry.find(cosmetic).orElse(null);if(d==null)return false;if(grant)state.grant(d);else state.revoke(cosmetic);}
        if(!save(target)){players.put(target,PlayerCosmetics.restore(before));return false;}
        refresh(p);getLogger().info(admin.getName()+" managed cosmetics of "+target+": "+(cosmetic==null?"clear":(grant?"grant ":"revoke ")+cosmetic));return true;
    }
    private PresetStore presets;
    public Optional<org.bukkit.inventory.ItemStack> wardrobeIcon(String id){
        if(catalog.emote(id).isPresent())return Optional.of(new org.bukkit.inventory.ItemStack(org.bukkit.Material.NOTE_BLOCK));
        if(catalog.trail(id).isPresent())return Optional.of(new org.bukkit.inventory.ItemStack(org.bukkit.Material.FEATHER));
        if(catalog.aura(id).isPresent())return Optional.of(new org.bukkit.inventory.ItemStack(org.bukkit.Material.BLAZE_POWDER));
        if(WINGS_ID.equals(id)&&wings!=null||imported.containsKey(id))return Optional.of(new org.bukkit.inventory.ItemStack(org.bukkit.Material.ELYTRA));
        return catalog.model(id);
    }
    public String presetStatus(UUID id,int index){
        try{return presets.load(id,index).size()+" kosmetik tersimpan";}catch(IOException e){return "Kosong atau tidak tersedia";}
    }
    public void preset(org.bukkit.entity.Player player,int index,boolean savePreset){
        if(!player.hasPermission("vephilimcosmetic.use")||index<1||index>5)return;
        var id=player.getUniqueId();var state=players.get(id);if(state==null)return;
        try {
            if(storageFailures.contains(id)||!allowAction(id))return;
            if(savePreset){presets.save(id,index,state);player.sendMessage("Preset "+index+" disimpan");return;}
            var outfit=presets.load(id,index);var defs=new ArrayList<CosmeticRegistry.Definition>();
            for(var entry:outfit.entrySet()){
                var d=registry.find(entry.getValue()).orElse(null);
                if(d==null||d.slot()==CosmeticRegistry.Slot.EMOTE||d.slot()==CosmeticRegistry.Slot.SPRAY||d.slot()!=entry.getKey()||!regionAllows(player.getLocation(),d.slot())||!state.owned().contains(d.id())||(!player.hasPermission(d.permission())||!characterAllows(player,d.id()))){player.sendMessage("Kosmetik dalam preset tidak tersedia");return;}
                defs.add(d);
            }
            var before=state.snapshot();
            for(var slot:CosmeticRegistry.Slot.values())state.unequip(slot);
            for(var d:defs)state.equip(d,player::hasPermission);
            if(!save(id)){
                players.put(id,PlayerCosmetics.restore(before));
                player.sendMessage("Gagal menyimpan. Pakaian sebelumnya dipertahankan.");
                return;
            }
            refresh(player);player.sendMessage("Preset "+index+" dipakai");
        }catch(IOException e){player.sendMessage("Preset tidak tersedia atau gagal disimpan");}
    }
    private final Map<UUID,org.bukkit.scheduler.BukkitTask> previews=new HashMap<>();
    private void cancelPreview(UUID id){var task=previews.remove(id);if(task!=null)task.cancel();}
    public void previewCosmetic(org.bukkit.entity.Player player,String id){
        if((!player.hasPermission("vephilimcosmetic.use")&&!player.hasPermission("vephilimcosmetic.admin"))||!players.containsKey(player.getUniqueId())||player.isDead())return;
        if(!allowAction(player.getUniqueId()))return;
        var d=registry.find(id).orElse(null);if(d==null||!regionAllows(player.getLocation(),d.slot()))return;
        var uuid=player.getUniqueId();
        if(registry.find(id).map(definition->definition.slot()==CosmeticRegistry.Slot.SPRAY).orElse(false)){if(!playSpray(player,id))player.sendMessage("Arahkan ke dinding atau tunggu jeda grafiti");return;}
        if(catalog.emote(id).isPresent()){if(!playEmote(player,id))player.sendMessage("Ekspresi tidak tersedia atau masih dalam jeda");return;}
        refresh(player);
        try(var scope=DisplayAudience.preview()) {
            renderer.hide(uuid,d.slot());animations.stop(uuid,d.slot());
            if(d.slot()==CosmeticRegistry.Slot.AURA)auras.hide(uuid);
            if(d.slot()==CosmeticRegistry.Slot.TRAIL)trails.hide(uuid);
            if(catalog.trail(id).isPresent())trails.show(player,catalog.trail(id).orElseThrow());
            else if(catalog.aura(id).isPresent())auras.show(player,catalog.aura(id).orElseThrow());
            else if(bedrockFallback(player,id).isPresent())renderer.show(player,d.slot(),bedrockFallback(player,id).orElseThrow(),Attachment.forSlot(d.slot()));
            else if(WINGS_ID.equals(id)&&wings!=null)playRig(player,d.slot(),id,wings);
            else if(imported.containsKey(id)){var r=imported.get(id);playRig(player,d.slot(),id,r);}
            else {var model=catalog.model(id);if(model.isEmpty())throw new IllegalStateException("Model tidak tersedia: "+id);showModel(player,d.slot(),model.get(),editableTransform(id).orElseThrow());}
            previews.put(uuid,getServer().getScheduler().runTaskLater(this,()->{previews.remove(uuid);if(player.isOnline())refresh(player);},300L));
            player.closeInventory();player.sendMessage("Pratinjau: "+id+" (15 detik)");
        }catch(RuntimeException e){refresh(player);getLogger().log(java.util.logging.Level.WARNING,"Preview failed",e);}
    }
    public boolean playEmote(org.bukkit.entity.Player player,String id){
        var d=registry.find(id).orElse(null);var state=players.get(player.getUniqueId());
        if(d==null||state==null||!player.hasPermission("vephilimcosmetic.use")||(!player.hasPermission(d.permission())||!characterAllows(player,d.id()))||!state.owned().contains(id))return false;
        if(!regionAllows(player.getLocation(),CosmeticRegistry.Slot.EMOTE))return false;
        var style=catalog.emote(id).orElse(null);
        if(style==null||!emotes.play(player,style))return false;
        player.closeInventory();return true;
    }
    public boolean playSpray(org.bukkit.entity.Player player,String id){
        var d=registry.find(id).orElse(null);var state=players.get(player.getUniqueId());
        if(d==null||d.slot()!=CosmeticRegistry.Slot.SPRAY||state==null||!player.hasPermission("vephilimcosmetic.use")||(!player.hasPermission(d.permission())||!characterAllows(player,d.id()))||!state.owned().contains(id))return false;
        var hit=player.rayTraceBlocks(4);
        if(hit==null||hit.getHitBlock()==null||!regionAllows(player.getLocation(),CosmeticRegistry.Slot.SPRAY)||!regionAllows(hit.getHitBlock().getLocation(),CosmeticRegistry.Slot.SPRAY))return false;
        var model=bedrockFallback(player,id).or(()->catalog.model(id)).orElse(null);
        if(model==null||!sprays.place(player,model))return false;
        sprays.reveal(player,this);player.closeInventory();return true;
    }
    private record PurchaseQuote(String id,double price,long expires){}
    private final Map<UUID,PurchaseQuote> purchaseQuotes=new HashMap<>();
    private final Set<UUID> uncertainPurchases=new HashSet<>();
    public OptionalDouble cosmeticPrice(String id){
        double price=definitions.getDouble(id+".price",-1);
        return Double.isFinite(price)&&price>0&&price<=1_000_000_000&&java.math.BigDecimal.valueOf(price).stripTrailingZeros().scale()<=2?OptionalDouble.of(price):OptionalDouble.empty();
    }
    private PurchaseJournal purchaseJournal;
    private void purchaseCosmetic(org.bukkit.entity.Player player,CosmeticRegistry.Definition d,PlayerCosmetics state){
        UUID uuid=player.getUniqueId();
        var price=cosmeticPrice(d.id());
        if(!getConfig().getBoolean("economy-purchases.enabled",false)||state.owned().contains(d.id())||price.isEmpty()||(!player.hasPermission(d.permission())||!characterAllows(player,d.id()))||storageFailures.contains(uuid)||uncertainPurchases.contains(uuid)){player.sendMessage("Kosmetik tidak tersedia untuk dibeli");return;}
        var provider=VaultHook.provider().orElse(null);
        if(provider==null){player.sendMessage("Economy tidak tersedia");return;}
        double amount=price.getAsDouble();long now=System.nanoTime();
        var quote=purchaseQuotes.remove(uuid);
        if(quote==null||!quote.id().equals(d.id())||quote.price()!=amount||now-quote.expires()>0){
            purchaseQuotes.put(uuid,new PurchaseQuote(d.id(),amount,now+10_000_000_000L));
            player.sendMessage("Klik lagi dalam 10 detik untuk membeli "+d.id()+" seharga "+amount);return;
        }
        PurchaseJournal.Entry entry;
        try{entry=purchaseJournal.begin(uuid,d.id(),amount);}catch(IOException e){player.sendMessage("Transaksi terkunci; hubungi admin");getLogger().warning("Purchase journal: "+uuid+" "+e.getMessage());return;}
        var result=provider.transfer(player,amount,false);
        if(result!=VaultHook.Result.SUCCESS){
            if(result==VaultHook.Result.UNKNOWN){uncertainPurchases.add(uuid);getLogger().severe("Uncertain cosmetic withdrawal: "+uuid+" "+d.id()+" "+amount);}
            if(result==VaultHook.Result.REJECTED)try{purchaseJournal.mark(entry,PurchaseJournal.Phase.REJECTED);}catch(IOException e){uncertainPurchases.add(uuid);}
            player.sendMessage("Pembayaran gagal atau belum dapat dikonfirmasi");return;
        }
        try{purchaseJournal.mark(entry,PurchaseJournal.Phase.WITHDRAWN);}catch(IOException e){uncertainPurchases.add(uuid);player.sendMessage("Transaksi perlu pemeriksaan admin");return;}
        state.grant(d);
        if(!save(uuid)){
            state.revoke(d.id());
            uncertainPurchases.add(uuid);getLogger().severe("Cosmetic purchase requires manual reconciliation: "+entry.transaction());
            player.sendMessage("Penyimpanan gagal; hubungi admin jika saldo belum kembali");return;
        }
        try{purchaseJournal.mark(entry,PurchaseJournal.Phase.COMPLETED);}catch(IOException e){uncertainPurchases.add(uuid);getLogger().severe("Purchase completion requires reconciliation: "+entry.transaction());}
        player.sendMessage("Kosmetik berhasil dibeli: "+d.id());
        getLogger().info("Cosmetic purchase: "+uuid+" "+d.id()+" "+amount);
    }
    private final Map<UUID,Long> actionTimes=new HashMap<>();
    private boolean allowAction(UUID id){long now=System.nanoTime();Long last=actionTimes.get(id);if(last!=null&&now-last<200_000_000L)return false;actionTimes.put(id,now);return true;}
    public void toggleCosmetic(org.bukkit.entity.Player player,String id) {
        if (!player.hasPermission("vephilimcosmetic.use")||!allowAction(player.getUniqueId())||storageFailures.contains(player.getUniqueId())) return;
        var state=players.get(player.getUniqueId());
        if(state==null)return;
        registry.find(id).ifPresent(d->{
            if(!state.owned().contains(id)){purchaseCosmetic(player,d,state);return;}
            if(d.slot()==CosmeticRegistry.Slot.EMOTE){if(!playEmote(player,id))player.sendMessage("Ekspresi tidak tersedia atau masih dalam jeda");return;}
            if(d.slot()==CosmeticRegistry.Slot.SPRAY){if(!playSpray(player,id))player.sendMessage("Arahkan ke dinding atau tunggu jeda grafiti");return;}
            var before=state.snapshot();
            if(id.equals(state.equipped().get(d.slot()))) state.unequip(d.slot());
            else if(!regionAllows(player.getLocation(),d.slot())||!characterAllows(player,d.id())||!state.equip(d,player::hasPermission)) {player.sendMessage("Kosmetik terkunci");return;}
            if(!save(player.getUniqueId())){players.put(player.getUniqueId(),PlayerCosmetics.restore(before));player.sendMessage(chat("storage-failed","Penyimpanan gagal."));return;}
            refresh(player);
        });
    }
    private Map<String,RigLoader.Loaded> imported=new HashMap<>();
    private org.bukkit.configuration.file.YamlConfiguration labels,definitions;
    String label(CosmeticRegistry.Slot slot){
        return labels.getString(slot.name().toLowerCase(Locale.ROOT),slot.name());
    }
    private java.nio.file.Path dir(String path){return getDataFolder().toPath().resolve(path);}
    private List<String> roots(){return List.of("imported-rigs","cosmetics/wings","cosmetics/backpack");}
    private Map<String,String> scan() throws IOException {
        var found=new TreeMap<String,String>();
        for(String path:roots()){
            var root=dir(path);
            java.nio.file.Files.createDirectories(root);
            try(var stream=java.nio.file.Files.list(root)){
                for(var child:stream.filter(p->java.nio.file.Files.isDirectory(p,java.nio.file.LinkOption.NOFOLLOW_LINKS)).toList()){
                    String id=child.getFileName().toString();
                    if(!id.matches("[a-z0-9_-]{1,64}")||!java.nio.file.Files.exists(child.resolve("rig.json")))continue;
                    if(found.putIfAbsent(id,path)!=null)throw new IOException("ID rig ganda: "+id);
                    if(found.size()>256)throw new IOException("Maksimal 256 rig");
                }
            }
        }
        return found;
    }
    public List<String> importCandidates(){
        try{return List.copyOf(scan().keySet());}catch(IOException e){getLogger().warning(e.getMessage());return List.of();}
    }
    private void readFolder(java.nio.file.Path folder,String slot) throws Exception {
        java.nio.file.Files.createDirectories(folder);
        try(var files=java.nio.file.Files.list(folder)){
            for(var file:files.filter(p->p.toString().endsWith(".yml")&&java.nio.file.Files.isRegularFile(p,java.nio.file.LinkOption.NOFOLLOW_LINKS)).sorted().toList()){
                var yaml=new org.bukkit.configuration.file.YamlConfiguration();
                yaml.load(file.toFile());
                for(String id:yaml.getKeys(false)){
                    var entry=yaml.getConfigurationSection(id);
                    if(entry==null||definitions.contains(id)||!id.matches("[a-z0-9_-]{1,64}"))throw new IOException("ID invalid/ganda: "+file+" / "+id);
                    if(slot!=null){
                        if(!slot.equalsIgnoreCase(entry.getString("slot",slot)))throw new IOException("Slot salah: "+file);
                        entry.set("slot",slot);
                    }else if(!entry.isString("slot"))throw new IOException("Slot wajib: "+file);
                    definitions.set(id,entry);
                }
            }
        }
    }
    private void loadFolders(org.bukkit.configuration.ConfigurationSection cfg,boolean strict) throws Exception {
        labels=new org.bukkit.configuration.file.YamlConfiguration();
        labels.load(dir("menus/categories.yml").toFile());
        definitions=new org.bukkit.configuration.file.YamlConfiguration();
        var old=cfg.getConfigurationSection("cosmetics");
        if(old!=null)for(String id:old.getKeys(false))definitions.set(id,old.get(id));
        readFolder(dir("cosmetics"),null);
        for(var slot:CosmeticRegistry.Slot.values())if(slot!=CosmeticRegistry.Slot.BELT)
            readFolder(dir("cosmetics/"+slot.name().toLowerCase(Locale.ROOT)),slot.name());
        catalog=new CosmeticCatalog(definitions,registry);
        loadWings();
        if(strict&&wings==null&&java.nio.file.Files.exists(dir("rigs/animated_wings/rig.json")))throw new IOException("animated_wings invalid");
        for(var entry:scan().entrySet()){
            String result=registerRig(entry.getKey(),false,entry.getValue());
            if(!result.startsWith("Registered ")){
                if(strict)throw new IOException(entry.getKey()+" / "+result);
                getLogger().warning(entry.getKey()+" / "+result);
            }
        }
    }
    String reloadAll(org.bukkit.entity.Player admin){
        if(!admin.hasPermission("vephilimcosmetic.admin"))return "Akses ditolak";
        var r=registry;var c=catalog;var i=imported;var w=wings;var l=labels;var d=definitions;
        try{
            var cfg=new org.bukkit.configuration.file.YamlConfiguration();
            cfg.load(dir("config.yml").toFile());
            registry=new CosmeticRegistry();imported=new HashMap<>();wings=null;
            loadFolders(cfg,true);
        }catch(Exception ex){
            registry=r;catalog=c;imported=i;wings=w;labels=l;definitions=d;
            getLogger().warning("Reload gagal: "+ex);
            return "Reload gagal, katalog lama tetap aktif. Cek console.";
        }
        reloadConfig();
        wardrobe.reload();
        adminMenu.reload();
        if(!messages.reload())admin.sendMessage("messages.yml gagal dimuat. Pesan sebelumnya dipertahankan.");
        animations.setPassengerEnabled(getConfig().getBoolean("animation.passenger-attachment",true));
        purchaseQuotes.clear();
        syncItemsAdder(false);
        for(var p:getServer().getOnlinePlayers())refresh(p);
        return "Dimuat ulang: "+registry.size()+" kosmetik. Model IA tidak tersedia: "+missingModelCount();
    }
    public String reloadRig(org.bukkit.entity.Player admin,String id){
        if(!admin.hasPermission("vephilimcosmetic.admin"))return "Akses ditolak";
        String result=registerRig(id,true);
        if(result.startsWith("Registered ")){
            for(var p:getServer().getOnlinePlayers()){
                var state=players.get(p.getUniqueId());
                if(state!=null&&(state.equipped().containsValue(id)||previews.containsKey(p.getUniqueId())))refresh(p);
            }
            return "Rig dimuat ulang: "+id;
        }
        return result;
    }
    public String importRig(org.bukkit.entity.Player admin,String id){
        if(!admin.hasPermission("vephilimcosmetic.admin"))return "Akses ditolak";
        return registerRig(id);
    }
    private String registerRig(String id){return registerRig(id,false);}
    private String registerRig(String id,boolean replace){
        if(!id.matches("[a-z0-9_-]{1,64}")||(registry.find(id).isPresent()&&!(replace&&imported.containsKey(id))))return "Invalid or duplicate ID";
        try{
            String source=scan().get(id);
            if(source==null)return "Rig tidak ditemukan";
            return registerRig(id,replace,source);
        }catch(IOException ex){return ex.getMessage();}
    }
    private String registerRig(String id,boolean replace,String source){
        try{
            var root=dir(source).toRealPath();var file=root.resolve(id).resolve("rig.json");
            if(!java.nio.file.Files.isRegularFile(file,java.nio.file.LinkOption.NOFOLLOW_LINKS)||!file.toRealPath().startsWith(root))return "Missing or invalid rig.json";
            var settings=file.resolveSibling("cosmetic.yml");
            String animation=null;var slot=source.endsWith("/backpack")?CosmeticRegistry.Slot.BACKPACK:CosmeticRegistry.Slot.WINGS;String permission="vephilimcosmetic.use";
            if(java.nio.file.Files.exists(settings,java.nio.file.LinkOption.NOFOLLOW_LINKS)){
                if(!java.nio.file.Files.isRegularFile(settings,java.nio.file.LinkOption.NOFOLLOW_LINKS)||!settings.toRealPath().startsWith(root)||java.nio.file.Files.size(settings)>16384)return "Invalid cosmetic.yml";
                var yaml=new org.bukkit.configuration.file.YamlConfiguration();
                try{yaml.load(settings.toFile());}catch(org.bukkit.configuration.InvalidConfigurationException e){return "Invalid cosmetic.yml";}
                animation=yaml.getString("animation");
                slot=CosmeticRegistry.Slot.valueOf(yaml.getString("slot",slot.name()).toUpperCase(Locale.ROOT));
                if(slot!=CosmeticRegistry.Slot.WINGS&&slot!=CosmeticRegistry.Slot.BACKPACK)return "Unsupported animated slot";
                permission=yaml.getString("permission","vephilimcosmetic.use");
            }
            if(!source.equals("imported-rigs")&&!source.endsWith("/"+slot.name().toLowerCase(Locale.ROOT)))return "Slot tidak sesuai folder";
            var loaded=RigLoader.load(file,animation);
            var definition=new CosmeticRegistry.Definition(id,slot,permission);
            if(imported.containsKey(id)){
                if(!registry.find(id).orElseThrow().equals(definition))return "Slot atau permission berubah. Restart diperlukan.";
            }else registry.register(definition);
            imported.put(id,loaded);return "Registered "+id;
        }catch(IOException|RuntimeException e){getLogger().warning("Rig import failed for "+id+": "+e.getMessage());return "Invalid rig or animation; check console";}
    }
    private RigLoader.Loaded wings;
    private static final String WINGS_ID = "animated_wings";
    private void loadWings() {
        var path = getDataFolder().toPath().resolve("rigs/animated_wings/rig.json");
        if (!java.nio.file.Files.isRegularFile(path)) return;
        try {
            var loaded = RigLoader.load(path, "kepak");
            registry.register(new CosmeticRegistry.Definition(WINGS_ID, CosmeticRegistry.Slot.WINGS, "vephilimcosmetic.use"));
            wings = loaded;
        } catch (IOException | RuntimeException e) {
            getLogger().log(java.util.logging.Level.WARNING, "Animated wings unavailable", e);
        }
    }
    private final AnimationController animations = new AnimationController();
    public AnimationController animations() { return animations; }
    private final DisplayRenderer renderer = new DisplayRenderer();
    public DisplayRenderer renderer() { return renderer; }
    public CosmeticRegistry registry() { return registry; }
    public Optional<PlayerCosmetics> playerState(UUID id) {
        if (!org.bukkit.Bukkit.isPrimaryThread()) throw new IllegalStateException("Main thread required");
        return Optional.ofNullable(players.get(id));
    }
    private final java.util.concurrent.ConcurrentMap<UUID,PlayerDataStore.Snapshot> placeholderSnapshots=new java.util.concurrent.ConcurrentHashMap<>();
    private Runnable unregisterPlaceholders=()->{};
    public String placeholderValue(UUID id,String param){
        var snapshot=placeholderSnapshots.get(id);
        String key=param.toLowerCase(java.util.Locale.ROOT);
        if(key.equals("platform"))return platformName(id);
        if(key.equals("owned_count"))return Integer.toString(snapshot==null?0:snapshot.owned().size());
        if(key.equals("equipped_count"))return Integer.toString(snapshot==null?0:snapshot.equipped().size());
        if(key.startsWith("owns_"))return Boolean.toString(snapshot!=null&&snapshot.owned().contains(key.substring(5)));
        if(key.startsWith("equipped_")){
            try{var slot=CosmeticRegistry.Slot.valueOf(key.substring(9).toUpperCase(java.util.Locale.ROOT));return snapshot==null?"":snapshot.equipped().getOrDefault(slot,"");}
            catch(IllegalArgumentException e){return null;}
        }
        return null;
    }
    private void updatePlaceholderSnapshots(){
        placeholderSnapshots.keySet().retainAll(players.keySet());
        players.forEach((id,state)->placeholderSnapshots.put(id,state.snapshot()));
    }
    private void hookPlaceholders(){
        if(!getServer().getPluginManager().isPluginEnabled("PlaceholderAPI"))return;
        try{
            var expansion=new CosmeticExpansion(this);
            if(expansion.register()){unregisterPlaceholders=()->expansion.unregister();getLogger().info("PlaceholderAPI integration ready");}
        }catch(RuntimeException|LinkageError e){getLogger().warning("PlaceholderAPI unavailable: "+e.getMessage());}
    }
    private final CosmeticApi cosmeticApi=new CosmeticApi(){
        public Optional<PlayerDataStore.Snapshot> snapshot(UUID id){
            if(!org.bukkit.Bukkit.isPrimaryThread())throw new IllegalStateException("Main thread required");
            return playerState(id).map(PlayerCosmetics::snapshot);
        }
        public Result change(UUID id,String cosmetic,Action action){
            if(!org.bukkit.Bukkit.isPrimaryThread())throw new IllegalStateException("Main thread required");
            var p=getServer().getPlayer(id);var state=players.get(id);var d=registry.find(cosmetic).orElse(null);
            if(!isEnabled()||action==null||p==null||state==null||d==null||storageFailures.contains(id))return Result.UNAVAILABLE;
            var before=state.snapshot();
            switch(action){
                case GRANT -> state.grant(d);
                case REVOKE -> state.revoke(cosmetic);
                case EQUIP -> {
                    if(!p.hasPermission("vephilimcosmetic.use")||!characterAllows(p,cosmetic)||!regionAllows(p.getLocation(),d.slot())||!state.equip(d,p::hasPermission))return Result.DENIED;
                }
                case UNEQUIP -> {if(cosmetic.equals(state.equipped().get(d.slot())))state.unequip(d.slot());}
            }
            if(before.equals(state.snapshot()))return Result.UNCHANGED;
            if(!save(id)){players.put(id,PlayerCosmetics.restore(before));return Result.STORAGE_FAILURE;}
            refresh(p);
            getServer().getPluginManager().callEvent(new CosmeticChangeEvent(id,cosmetic,action));
            return Result.SUCCESS;
        }
    };
    private static boolean cosmeticEntity(org.bukkit.entity.Entity entity){return entity instanceof org.bukkit.entity.ItemDisplay&&entity.getScoreboardTags().contains("vephilimcosmetic:display");}
    @EventHandler public void cosmeticDamage(org.bukkit.event.entity.EntityDamageEvent event){if(cosmeticEntity(event.getEntity()))event.setCancelled(true);}
    @EventHandler public void cosmeticInteract(org.bukkit.event.player.PlayerInteractEntityEvent event){if(cosmeticEntity(event.getRightClicked()))event.setCancelled(true);}
    @EventHandler public void cosmeticDeath(org.bukkit.event.entity.PlayerDeathEvent event){
        var id=event.getEntity().getUniqueId();cancelPreview(id);sprays.hide(id);emotes.hide(id);auras.hide(id);trails.hide(id);animations.stopAll(id);renderer.hideAll(id);
    }
    private Messages messages;
    String message(String key,String fallback){return messages==null?fallback:messages.text(key,fallback);}
    String chat(String key,String fallback){return messages==null?fallback:messages.chat(key,fallback);}
    @Override public void onEnable() {
        for(var world:getServer().getWorlds())for(var entity:world.getEntitiesByClass(org.bukkit.entity.ItemDisplay.class))if(cosmeticEntity(entity))entity.remove();
        saveDefaultConfig();
        java.util.function.Consumer<org.bukkit.entity.Player> recover=p->{
            if(p.isOnline()&&!p.isDead()&&!previews.containsKey(p.getUniqueId()))refresh(p);
        };
        renderer.configure(this,recover);
        animations.configure(this,recover);
        animations.setPassengerEnabled(getConfig().getBoolean("animation.passenger-attachment",true));
        if(!new java.io.File(getDataFolder(),"messages.yml").exists())saveResource("messages.yml",false);
        messages=new Messages(new java.io.File(getDataFolder(),"messages.yml"));
        if(!messages.reload())getLogger().warning("Invalid messages.yml; using fallback messages");
        purchaseJournal=new PurchaseJournal(getDataFolder().toPath().resolve("purchase-journal"));
        getLogger().info("ItemsAdder integration: "+itemsAdder.status()+" ("+itemsAdder.version()+")");
        if(!dir("menus/categories.yml").toFile().exists())saveResource("menus/categories.yml",false);
        try{loadFolders(getConfig(),false);}catch(Exception ex){throw new IllegalStateException("Invalid cosmetic folders",ex);}
        presets=new PresetStore(getDataFolder().toPath().resolve("presets"));
        store = new PlayerDataStore(getDataFolder().toPath().resolve("players"));
        getServer().getPluginManager().registerEvents(this,this);
        adminMenu=new AdminMenu(this);
        getServer().getPluginManager().registerEvents(adminMenu,this);
        wardrobe=new WardrobeMenu(this);
        getServer().getPluginManager().registerEvents(wardrobe,this);
        getServer().getScheduler().runTaskTimer(this, sprays::tick, 20L, 20L);
        getServer().getScheduler().runTaskTimer(this, emotes::tick, 5L, 5L);
        getServer().getScheduler().runTaskTimer(this, auras::tick, 5L, 5L);
        getServer().getScheduler().runTaskTimer(this, trails::tick, 5L, 5L);
        getServer().getScheduler().runTaskTimer(this, renderer::tick, 2L, 2L);
        getServer().getScheduler().runTaskTimer(this, animations::tick, 1L, 1L);
        for (var player : getServer().getOnlinePlayers()) { load(player.getUniqueId()); refresh(player); }
        updatePlaceholderSnapshots();
        hookPlaceholders();
        getServer().getServicesManager().register(CosmeticApi.class,cosmeticApi,this,org.bukkit.plugin.ServicePriority.Normal);
        getServer().getScheduler().runTaskTimer(this,this::reconcilePermissions,20L,20L);
        getLogger().info("Permission provider: "+(getServer().getPluginManager().isPluginEnabled("LuckPerms")?"LuckPerms via Bukkit":"Bukkit"));
        getServer().getScheduler().runTaskTimer(this,this::updatePlaceholderSnapshots,20L,20L);
        hookItemsAdderReload();
        getServer().getScheduler().runTaskTimer(this,()->syncItemsAdder(false),40L,200L);
        for (String name : new String[]{"cosmetic", "cosmeticadmin"}) {
            Objects.requireNonNull(getCommand(name)).setExecutor((sender, command, label, args) -> {
                if (!(sender instanceof org.bukkit.entity.Player player)) { sender.sendMessage("Khusus pemain"); return true; }
                if(!player.hasPermission(name.equals("cosmeticadmin")?"vephilimcosmetic.admin":"vephilimcosmetic.use")||!allowAction(player.getUniqueId()))return true;
                if(name.equals("cosmeticadmin")&&args.length==1&&args[0].equalsIgnoreCase("reloadmessages")){boolean ok=messages.reload();sender.sendMessage(ok?chat("reload","Pesan berhasil dimuat ulang."):chat("reload-failed","Konfigurasi pesan tidak valid."));return true;}
                if(name.equals("cosmeticadmin")&&args.length==1&&args[0].equalsIgnoreCase("reload")){player.sendMessage(reloadAll(player));return true;}
                if(name.equals("cosmeticadmin")&&args.length==2&&args[0].equalsIgnoreCase("reloadrig")){
                    player.sendMessage(reloadRig(player,args[1]));return true;
                }
                if(name.equals("cosmeticadmin")&&args.length==4&&args[0].equalsIgnoreCase("registeria")){
                    if(!player.hasPermission("vephilimcosmetic.admin")){player.sendMessage("Akses ditolak");return true;}
                    try{player.sendMessage(registerItemsAdder(player,args[1],CosmeticRegistry.Slot.valueOf(args[2].toUpperCase(Locale.ROOT)),args[3]));}
                    catch(IllegalArgumentException e){player.sendMessage("Slot atau konfigurasi kosmetik tidak valid");}
                    return true;
                }
                if(name.equals("cosmeticadmin")&&args.length==0){
                    if(player.hasPermission("vephilimcosmetic.admin"))adminMenu.open(player);else player.sendMessage("Akses ditolak");
                    return true;
                }
                var state = players.get(player.getUniqueId());
                if (state == null) { sender.sendMessage(chat("unavailable","Data kosmetik tidak tersedia.")); return true; }
                if (name.equals("cosmetic") && args.length == 0) { wardrobe.open(player,0); }
                else if(name.equals("cosmetic")&&args.length>=2&&args[0].equalsIgnoreCase("cari"))
                    wardrobe.search(player,String.join(" ",Arrays.copyOfRange(args,1,args.length)));
                else if (name.equals("cosmeticadmin") && sender.hasPermission("vephilimcosmetic.admin") && args.length == 2 && args[0].equalsIgnoreCase("grant")) {
                    registry.find(args[1]).ifPresentOrElse(d -> { sender.sendMessage("Grant: "+cosmeticApi.change(player.getUniqueId(),d.id(),CosmeticApi.Action.GRANT)); }, () -> sender.sendMessage("Kosmetik tidak ditemukan"));
                } else if (name.equals("cosmetic") && sender.hasPermission("vephilimcosmetic.use") && args.length == 2 && args[0].equalsIgnoreCase("equip")) {
                    registry.find(args[1]).ifPresentOrElse(d -> {
                        if(d.slot()==CosmeticRegistry.Slot.SPRAY){if(!playSpray(player,d.id()))sender.sendMessage("Grafiti tidak tersedia");}
                        else if(catalog.emote(d.id()).isPresent()){if(!playEmote(player,d.id()))sender.sendMessage("Ekspresi tidak tersedia atau masih dalam jeda");}
                        else sender.sendMessage("Equip: "+cosmeticApi.change(player.getUniqueId(),d.id(),CosmeticApi.Action.EQUIP));
                    }, () -> sender.sendMessage("Kosmetik tidak ditemukan"));
                } else if (name.equals("cosmetic") && args.length == 1 && args[0].equalsIgnoreCase("clear")) {
                    var before=state.snapshot();
                    for (var slot : CosmeticRegistry.Slot.values()) state.unequip(slot);
                    if(!save(player.getUniqueId())){players.put(player.getUniqueId(),PlayerCosmetics.restore(before));sender.sendMessage("Penyimpanan gagal");}else refresh(player);
                } else sender.sendMessage("/cosmetic equip <id> | /cosmetic clear | /cosmeticadmin grant <id>");
                return true;
            });
        }
        getServer().getScheduler().runTaskTimer(this, () -> {
            for (UUID id : List.copyOf(players.keySet())) {
                if(storageFailures.contains(id)||getServer().getPlayer(id)==null){
                    if(save(id)&&getServer().getPlayer(id)==null)players.remove(id);
                }else queue.offer(id,players.get(id).snapshot());
            }
            if(draining.compareAndSet(false,true)){
                var log=getLogger();
                getServer().getScheduler().runTaskAsynchronously(this,()->{
                    try{queue.drain(store,(id,ex)->log.log(java.util.logging.Level.SEVERE,"Autosave gagal: "+id,ex));}
                    finally{draining.set(false);}
                });
            }
        }, 1200L, 1200L);
    }
    private void load(UUID id) {
        if (players.containsKey(id)) return;
        try { players.put(id, PlayerCosmetics.restore(store.load(id))); storageFailures.remove(id); }
        catch (IOException e) { storageFailures.add(id); getLogger().log(java.util.logging.Level.SEVERE,"Player cosmetics unavailable: "+id,e); }
    }
    private boolean save(UUID id) {
        var state = players.get(id);
        if (state == null) return true;
        try { queue.commit(store,id,state.snapshot()); storageFailures.remove(id); return true; }
        catch (IOException e) { storageFailures.add(id); getLogger().log(java.util.logging.Level.SEVERE,"Cannot save cosmetics: "+id,e); return false; }
    }
    private final java.util.concurrent.ConcurrentMap<UUID,PlatformHook.Platform> platforms=new java.util.concurrent.ConcurrentHashMap<>();
    public String platformName(UUID id){return platforms.getOrDefault(id,PlatformHook.Platform.UNKNOWN).name();}
    private Optional<org.bukkit.inventory.ItemStack> bedrockFallback(org.bukkit.entity.Player player,String id){
        if(platforms.get(player.getUniqueId())!=PlatformHook.Platform.BEDROCK)return Optional.empty();
        String material=getConfig().getString("bedrock-fallbacks."+id);
        if(material==null)return Optional.empty();
        var type=org.bukkit.Material.matchMaterial(material);
        return type!=null&&type.isItem()&&!type.isAir()?Optional.of(new org.bukkit.inventory.ItemStack(type)):Optional.empty();
    }
    private final Map<UUID,Set<CosmeticRegistry.Slot>> regionViews=new HashMap<>();
    private Set<CosmeticRegistry.Slot> blockedSlots(org.bukkit.Location location){
        var rules=getConfig().getConfigurationSection("region-restrictions");
        if(rules==null||rules.getKeys(false).isEmpty())return Set.of();
        var regions=RegionHook.regions(location);
        var blocked=java.util.EnumSet.noneOf(CosmeticRegistry.Slot.class);
        for(String region:rules.getKeys(false)){
            if(regions.isPresent()&&!regions.get().contains(region.toLowerCase(java.util.Locale.ROOT)))continue;
            for(String slot:rules.getStringList(region)){
                if(slot.equalsIgnoreCase("ALL"))blocked.addAll(java.util.EnumSet.allOf(CosmeticRegistry.Slot.class));
                else try{blocked.add(CosmeticRegistry.Slot.valueOf(slot.toUpperCase(java.util.Locale.ROOT)));}catch(IllegalArgumentException ignored){}
            }
        }
        return Set.copyOf(blocked);
    }
    private boolean regionAllows(org.bukkit.Location location,CosmeticRegistry.Slot slot){return !blockedSlots(location).contains(slot);}
    private final Map<UUID,Set<String>> permissionViews=new HashMap<>();
    public boolean characterAllows(org.bukkit.entity.Player player,String id){
        var requirements=getConfig().getConfigurationSection("character-requirements."+id);
        if(requirements==null)return !getConfig().contains("character-requirements."+id);
        if(!getServer().getPluginManager().isPluginEnabled("PlaceholderAPI"))return false;
        try{
            for(String key:requirements.getKeys(false)){
                var rule=requirements.getConfigurationSection(key);
                if(rule==null)return false;
                String placeholder=rule.getString("placeholder","");
                var allowed=rule.getStringList("allowed");
                if(!placeholder.matches("%[a-zA-Z0-9_-]{1,128}%")||placeholder.toLowerCase(java.util.Locale.ROOT).startsWith("%vephilimcosmetic_")||allowed.isEmpty())return false;
                String actual=me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player,placeholder);
                if(actual==null||actual.isBlank()||actual.equals(placeholder)||allowed.stream().noneMatch(v->v.equalsIgnoreCase(actual.trim())))return false;
            }
            return true;
        }catch(RuntimeException|LinkageError e){return false;}
    }
    private Set<String> allowedEquipped(org.bukkit.entity.Player player){
        var state=players.get(player.getUniqueId());
        if(state==null||!player.hasPermission("vephilimcosmetic.use"))return Set.of();
        var allowed=new HashSet<String>();
        var blocked=blockedSlots(player.getLocation());
        state.equipped().forEach((slot,id)->registry.find(id).filter(d->d.slot()==slot&&!blocked.contains(slot)&&player.hasPermission(d.permission())&&characterAllows(player,d.id())).ifPresent(d->allowed.add(id)));
        return Set.copyOf(allowed);
    }
    private void reconcilePermissions(){
        for(var player:getServer().getOnlinePlayers()){
            var allowed=allowedEquipped(player);
            if(!allowed.equals(permissionViews.get(player.getUniqueId()))||!blockedSlots(player.getLocation()).equals(regionViews.get(player.getUniqueId()))||PlatformHook.detect(player.getUniqueId())!=platforms.get(player.getUniqueId()))refresh(player);
        }
    }
    private void playRig(org.bukkit.entity.Player player,CosmeticRegistry.Slot slot,String id,RigLoader.Loaded model){
        var a=editableTransform(id).orElseThrow();
        animations.play(player,slot,a,model.rig().adjusted(a),model.clip(),model.models());
    }
    private void showModel(org.bukkit.entity.Player player,CosmeticRegistry.Slot slot,org.bukkit.inventory.ItemStack item,Attachment a){
        if(!animations.staticWing(player,slot,item,a))renderer.show(player,slot,item,a);
    }
    private void refresh(org.bukkit.entity.Player player) {
        platforms.put(player.getUniqueId(),PlatformHook.detect(player.getUniqueId()));
        regionViews.put(player.getUniqueId(),blockedSlots(player.getLocation()));
        permissionViews.put(player.getUniqueId(),allowedEquipped(player));
        cancelPreview(player.getUniqueId());
        sprays.hide(player.getUniqueId());
        emotes.hide(player.getUniqueId());
        auras.hide(player.getUniqueId());
        trails.hide(player.getUniqueId());
        animations.stopAll(player.getUniqueId());
        renderer.hideAll(player.getUniqueId());
        var state = players.get(player.getUniqueId());
        if (state == null || player.isDead() || !player.isOnline() || !player.hasPermission("vephilimcosmetic.use")) return;
        state.equipped().forEach((slot,id) -> registry.find(id).filter(d -> d.slot() == slot && permissionViews.get(player.getUniqueId()).contains(id) && player.hasPermission(d.permission())).ifPresent(d ->
            {
                try {
                    if(catalog.trail(id).isPresent()){trails.show(player,catalog.trail(id).orElseThrow());}
                    else if(catalog.aura(id).isPresent()){auras.show(player,catalog.aura(id).orElseThrow());}
                    else if(bedrockFallback(player,id).isPresent()){renderer.show(player,slot,bedrockFallback(player,id).orElseThrow(),Attachment.forSlot(slot));}
                    else if (WINGS_ID.equals(id) && wings != null) {
                        playRig(player,slot,id,wings);
                    } else if(imported.containsKey(id)){var r=imported.get(id);playRig(player,slot,id,r);} else catalog.model(id).ifPresent(item -> showModel(player,slot,item,editableTransform(id).orElseThrow()));
                } catch (RuntimeException e) {
                    getLogger().log(java.util.logging.Level.WARNING,"Cannot render cosmetic "+id,e);
                }
            }));
    }
    @EventHandler public void join(PlayerJoinEvent event) { load(event.getPlayer().getUniqueId()); refresh(event.getPlayer()); }
    @EventHandler public void world(PlayerChangedWorldEvent event) { refresh(event.getPlayer()); }
    @EventHandler public void respawn(PlayerRespawnEvent event) {
        getServer().getScheduler().runTask(this, () -> refresh(event.getPlayer()));
    }
    @EventHandler public void quit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        purchaseQuotes.remove(id);
        actionTimes.remove(id);
        platforms.remove(id);
        regionViews.remove(id);
        permissionViews.remove(id);
        placeholderSnapshots.remove(id);
        packStatus.remove(id);
        cancelPreview(id);
        sprays.hide(id);
        emotes.hide(id);
        auras.hide(id);
        trails.hide(id);
        animations.stopAll(id);
        renderer.hideAll(id);
        if (save(id)) players.remove(id);
    }
    @Override public void onDisable() {
        getServer().getServicesManager().unregisterAll(this);
        purchaseQuotes.clear();actionTimes.clear();
        platforms.clear();
        regionViews.clear();
        permissionViews.clear();
        unregisterPlaceholders.run();placeholderSnapshots.clear();
        for(var task:previews.values())task.cancel();previews.clear();
        sprays.close();
        emotes.close();
        auras.close();
        trails.close();
        animations.close();
        renderer.close();
        if (store != null) for (UUID id : List.copyOf(players.keySet())) save(id);
        players.clear();
    }
}

