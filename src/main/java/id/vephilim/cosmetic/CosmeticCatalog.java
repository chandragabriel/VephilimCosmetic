package id.vephilim.cosmetic;
import java.util.*;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
public final class CosmeticCatalog {
    private final Map<String,EmoteEngine.Style> emotes=new HashMap<>();
    public Optional<EmoteEngine.Style> emote(String id){return Optional.ofNullable(emotes.get(id));}
    private final Map<String,TrailEngine.Style> trails=new HashMap<>();
    public Optional<TrailEngine.Style> trail(String id){return Optional.ofNullable(trails.get(id));}
    private final Map<String,AuraEngine.Style> auras=new HashMap<>();
    public Optional<AuraEngine.Style> aura(String id){return Optional.ofNullable(auras.get(id));}
    private final Map<String,Attachment> attachments = new HashMap<>();
    public Attachment attachment(String id) { return Objects.requireNonNull(attachments.get(id)); }
    private final ItemsAdderHook hook=new ItemsAdderHook();
    private final Map<String,String> customItems=new HashMap<>();
    private final Map<String,ItemStack> models = new HashMap<>();
    public CosmeticCatalog(ConfigurationSection section,CosmeticRegistry registry) {
        if(section == null) return;
        for(String id : section.getKeys(false)) {
            var entry = Objects.requireNonNull(section.getConfigurationSection(id),"Invalid cosmetic: "+id);
            var slot = CosmeticRegistry.Slot.valueOf(entry.getString("slot","HAT").toUpperCase(Locale.ROOT));
            if(slot==CosmeticRegistry.Slot.EMOTE){
                var style=new EmoteEngine.Style(org.bukkit.Particle.valueOf(entry.getString("particle","HEART").toUpperCase(Locale.ROOT)),entry.getInt("duration",40));
                registry.register(new CosmeticRegistry.Definition(id,slot,entry.getString("permission","vephilimcosmetic.use")));
                emotes.put(id,style);continue;
            }
            if(slot==CosmeticRegistry.Slot.TRAIL){
                var style=new TrailEngine.Style(org.bukkit.Particle.valueOf(entry.getString("particle","END_ROD").toUpperCase(Locale.ROOT)),entry.getInt("points",3));
                registry.register(new CosmeticRegistry.Definition(id,slot,entry.getString("permission","vephilimcosmetic.use")));
                trails.put(id,style);continue;
            }
            if(slot==CosmeticRegistry.Slot.AURA){
                var style=new AuraEngine.Style(org.bukkit.Particle.valueOf(entry.getString("particle","END_ROD").toUpperCase(Locale.ROOT)),entry.getDouble("radius",0.8),entry.getInt("points",6));
                registry.register(new CosmeticRegistry.Definition(id,slot,entry.getString("permission","vephilimcosmetic.use")));
                auras.put(id,style);continue;
            }
            var defaults = Attachment.forSlot(slot);
            attachments.put(id,new Attachment(
                (float)entry.getDouble("transform.x",defaults.x()),
                (float)entry.getDouble("transform.y",defaults.y()),
                (float)entry.getDouble("transform.z",defaults.z()),
                (float)entry.getDouble("transform.pitch",defaults.pitch()),
                (float)entry.getDouble("transform.yaw",defaults.yaw()),
                (float)entry.getDouble("transform.roll",defaults.roll()),
                (float)entry.getDouble("transform.scale",defaults.scale())));
            if(entry.contains("itemsadder")){
                String custom=entry.getString("itemsadder");
                if(!ItemsAdderHook.validId(custom))throw new IllegalArgumentException("Invalid ItemsAdder ID: "+id);
                registry.register(new CosmeticRegistry.Definition(id,slot,entry.getString("permission","vephilimcosmetic.use")));
                customItems.put(id,custom);
                continue;
            }
            var material = Material.valueOf(entry.getString("material","PAPER").toUpperCase(Locale.ROOT));
            if(!material.isItem() || material.isAir()) throw new IllegalArgumentException("Invalid material: "+id);
            var item = new ItemStack(material);
            if(entry.contains("custom-model-data")) {
                var meta = item.getItemMeta();
                meta.setCustomModelData(entry.getInt("custom-model-data"));
                item.setItemMeta(meta);
            }
            registry.register(new CosmeticRegistry.Definition(id,slot,entry.getString("permission","vephilimcosmetic.use")));
            models.put(id,item);
        }
    }
    public void registerCustom(CosmeticRegistry registry,String id,CosmeticRegistry.Slot slot,String custom,String permission){
        if(!ItemsAdderHook.validId(custom))throw new IllegalArgumentException("Invalid namespace");
        var attachment=Attachment.forSlot(slot);
        registry.register(new CosmeticRegistry.Definition(id,slot,permission));
        attachments.put(id,attachment);customItems.put(id,custom);
    }
    public Set<String> customIds(){return Set.copyOf(customItems.keySet());}
    public Optional<ItemStack> model(String id) {
        if(customItems.containsKey(id))return hook.resolve(customItems.get(id));
        return Optional.ofNullable(models.get(id)).map(ItemStack::clone);
    }
}
