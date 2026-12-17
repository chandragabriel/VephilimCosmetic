package id.vephilim.cosmetic;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class AttachmentTest {
    @Test void wingsBehindPlayer() {
        assertTrue(Attachment.forSlot(CosmeticRegistry.Slot.WINGS).z() < 0);
    }
    @Test void rejectsInvalidTransforms() {
        assertThrows(IllegalArgumentException.class, () -> new Attachment(0,0,0,0,0,0,0));
        assertThrows(IllegalArgumentException.class, () -> new Attachment(Float.NaN,0,0,0,0,0,1));
    }
}
