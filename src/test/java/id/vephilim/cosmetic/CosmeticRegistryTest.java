package id.vephilim.cosmetic;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class CosmeticRegistryTest {
    @Test void registryRejectsDuplicates() {
        var registry = new CosmeticRegistry();
        var wing = new CosmeticRegistry.Definition("wings", CosmeticRegistry.Slot.WINGS, "cosmetic.wings");
        registry.register(wing);
        assertEquals(wing, registry.find("wings").orElseThrow());
        assertThrows(IllegalArgumentException.class, () -> registry.register(wing));
        assertEquals(1, registry.size());
    }
    @Test void invalidId() {
        assertThrows(IllegalArgumentException.class, () -> new CosmeticRegistry.Definition("../bad", CosmeticRegistry.Slot.HAT, "test"));
    }
}
