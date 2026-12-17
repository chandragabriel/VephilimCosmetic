package id.vephilim.cosmetic;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class BalloonAttachmentTest {
 @Test void floatsAbovePlayer(){
   var a=Attachment.forSlot(CosmeticRegistry.Slot.BALLOON);
   assertTrue(a.y()>2);assertTrue(a.scale()>0);assertTrue(a.x()>0);
 }
}
