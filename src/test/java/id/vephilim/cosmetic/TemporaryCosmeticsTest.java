package id.vephilim.cosmetic;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class TemporaryCosmeticsTest {
 @Test void temporarySlotsCannotEquip(){
   var state=new PlayerCosmetics();
   for(var slot:List.of(CosmeticRegistry.Slot.EMOTE,CosmeticRegistry.Slot.SPRAY)){
     var d=new CosmeticRegistry.Definition(slot.name().toLowerCase(Locale.ROOT),slot,"test.use");
     state.grant(d);assertFalse(state.equip(d,p->true));assertTrue(state.owned().contains(d.id()));
   }
   assertTrue(state.equipped().isEmpty());
 }
 @Test void restoreDropsLegacyTemporarySlots(){
   var state=PlayerCosmetics.restore(new PlayerDataStore.Snapshot(1,Set.of("spray","emote","hat"),Map.of(CosmeticRegistry.Slot.SPRAY,"spray",CosmeticRegistry.Slot.EMOTE,"emote",CosmeticRegistry.Slot.HAT,"hat")));
   assertEquals(Map.of(CosmeticRegistry.Slot.HAT,"hat"),state.equipped());assertEquals(3,state.owned().size());
 }
}
