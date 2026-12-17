package id.vephilim.cosmetic;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class PetAttachmentTest {
 @Test void companionOffset(){
   var a=Attachment.forSlot(CosmeticRegistry.Slot.PET);
   assertTrue(a.x()>0);assertTrue(a.z()<0);assertTrue(a.y()<1);assertTrue(a.scale()>0);
 }
}
