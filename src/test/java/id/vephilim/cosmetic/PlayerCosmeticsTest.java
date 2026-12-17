package id.vephilim.cosmetic;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class PlayerCosmeticsTest {
    @Test void ownershipAndPermissionRequired() {
        var player = new PlayerCosmetics();
        var wing = new CosmeticRegistry.Definition("wing", CosmeticRegistry.Slot.WINGS, "wing.use");
        assertFalse(player.equip(wing, p -> true));
        player.grant(wing);
        assertFalse(player.equip(wing, p -> false));
        assertTrue(player.equip(wing, p -> p.equals("wing.use")));
        player.revoke("wing");
        assertTrue(player.equipped().isEmpty());
        assertTrue(player.owned().isEmpty());
    }
    @Test void slotReplacement() {
        var player = new PlayerCosmetics();
        var a = new CosmeticRegistry.Definition("a", CosmeticRegistry.Slot.HAT, "a.use");
        var b = new CosmeticRegistry.Definition("b", CosmeticRegistry.Slot.HAT, "b.use");
        player.grant(a); player.grant(b);
        assertTrue(player.equip(a, p -> true));
        assertTrue(player.equip(b, p -> true));
        assertEquals("b", player.equipped().get(CosmeticRegistry.Slot.HAT));
        player.unequip(CosmeticRegistry.Slot.HAT);
        assertTrue(player.equipped().isEmpty());
    }
}
