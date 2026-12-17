package id.vephilim.cosmetic;
import java.util.*;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
class ScaleRegressionTest {
 @TempDir Path dir;
 @Test void hundredPlayersRemainIsolated()throws Exception{
   var store=new PlayerDataStore(dir);
   var ids=new ArrayList<UUID>();
   var hat=new CosmeticRegistry.Definition("hat",CosmeticRegistry.Slot.HAT,"use");
   var wing=new CosmeticRegistry.Definition("wing",CosmeticRegistry.Slot.WINGS,"use");
   for(int i=0;i<100;i++){
     var id=new UUID(0,i);ids.add(id);var state=new PlayerCosmetics();
     state.grant(hat);assertTrue(state.equip(hat,p->true));
     if(i%2==0){state.grant(wing);assertTrue(state.equip(wing,p->true));}
     store.save(id,state.snapshot());
   }
   for(int i=0;i<100;i++){
     var state=PlayerCosmetics.restore(store.load(ids.get(i)));
     assertEquals(i%2==0,state.owned().contains("wing"));
     assertEquals("hat",state.equipped().get(CosmeticRegistry.Slot.HAT));
     state.revoke("hat");store.save(ids.get(i),state.snapshot());
     assertFalse(store.load(ids.get(i)).equipped().containsKey(CosmeticRegistry.Slot.HAT));
   }
 }
 @Test void repeatedEquipAndRevokeMaintainInvariant(){
   var state=new PlayerCosmetics();
   var hat=new CosmeticRegistry.Definition("hat",CosmeticRegistry.Slot.HAT,"use");
   for(int i=0;i<10000;i++){
     state.grant(hat);assertFalse(state.equip(hat,p->false));
     assertTrue(state.equip(hat,p->true));state.revoke("hat");
     assertTrue(state.snapshot().equipped().isEmpty());
   }
 }
}
