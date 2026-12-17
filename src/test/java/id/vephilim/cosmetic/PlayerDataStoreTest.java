package id.vephilim.cosmetic;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class PlayerDataStoreTest {
    @TempDir Path dir;
    @Test void roundTripAndBackup() throws Exception {
        var store = new PlayerDataStore(dir);
        var id = UUID.randomUUID();
        assertTrue(store.load(id).owned().isEmpty());
        var data = new PlayerDataStore.Snapshot(1, Set.of("wing"), Map.of(CosmeticRegistry.Slot.WINGS,"wing"));
        store.save(id,data);
        assertEquals(data,store.load(id));
        store.save(id,new PlayerDataStore.Snapshot(1,Set.of(),Map.of()));
        assertTrue(Files.exists(dir.resolve(id+".json.bak")));
    }
    @Test void corruptDataIsNotOverwritten() throws Exception {
        var id = UUID.randomUUID();
        var path = dir.resolve(id+".json");
        Files.writeString(path,"broken");
        var store = new PlayerDataStore(dir);
        assertThrows(java.io.IOException.class,()->store.load(id));
        assertThrows(java.io.IOException.class,()->store.save(id,new PlayerDataStore.Snapshot(1,Set.of(),Map.of())));
        assertEquals("broken",Files.readString(path));
    }
}
