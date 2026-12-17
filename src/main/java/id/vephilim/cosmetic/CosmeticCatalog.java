package id.vephilim.cosmetic;
import java.util.*;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
public final class CosmeticCatalog {
    private final Map<String,ItemStack> models = new HashMap<>();
    public CosmeticCatalog(ConfigurationSection section,CosmeticRegistry registry) {
        if(section == null) return;
        for(String id : section.getKeys(false)) {
            var entry = Objects.requireNonNull(section.getConfigurationSection(id),"Invalid cosmetic: "+id);
            var slot = CosmeticRegistry.Slot.valueOf(entry.getString("slot","HAT").toUpperCase(Locale.ROOT));
            Attachment.forSlot(slot);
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
    public Optional<ItemStack> model(String id) {
        return Optional.ofNullable(models.get(id)).map(ItemStack::clone);
    }
}
