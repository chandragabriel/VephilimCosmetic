package id.vephilim.cosmetic;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class PlayerRestoreTest {
    @Test void restoresOwnershipAndEquippedSlots() {
        var snapshot = new PlayerDataStore.Snapshot(1, Set.of("wing"), Map.of(CosmeticRegistry.Slot.WINGS,"wing"));
        var player = PlayerCosmetics.restore(snapshot);
        assertEquals(snapshot,player.snapshot());
        player.revoke("wing");
        assertTrue(player.snapshot().owned().isEmpty());
        assertTrue(player.snapshot().equipped().isEmpty());
        assertEquals(Set.of("wing"),snapshot.owned());
    }
    @Test void emptyStateRoundTrip() {
        var player = new PlayerCosmetics();
        assertEquals(player.snapshot(),PlayerCosmetics.restore(player.snapshot()).snapshot());
    }
}
