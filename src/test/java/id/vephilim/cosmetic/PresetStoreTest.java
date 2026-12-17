package id.vephilim.cosmetic;
import java.util.*;
import java.nio.file.Path;
import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
class PresetStoreTest {
    @TempDir Path root;
    @Test void roundTripAndIsolation()throws IOException{
        var store=new PresetStore(root);var id=UUID.randomUUID();var state=new PlayerCosmetics();
        var d=new CosmeticRegistry.Definition("hat",CosmeticRegistry.Slot.HAT,"use");
        state.grant(d);state.equip(d,p->true);store.save(id,1,state);
        state.unequip(d.slot());
        assertEquals(Map.of(d.slot(),"hat"),new PresetStore(root).load(id,1));
        assertThrows(IOException.class,()->store.load(id,2));
        assertThrows(IOException.class,()->store.load(UUID.randomUUID(),1));
        store.save(id,1,state);assertTrue(store.load(id,1).isEmpty());
    }
    @Test void rejectsInvalidIndex(){
        assertThrows(IllegalArgumentException.class,()->new PresetStore(root).save(UUID.randomUUID(),6,new PlayerCosmetics()));
    }
}
