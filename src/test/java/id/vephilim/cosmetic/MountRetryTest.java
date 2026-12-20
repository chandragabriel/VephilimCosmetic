package id.vephilim.cosmetic;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class MountRetryTest {
    @Test void failedMountBacksOff(){
        var retry=new MountRetry();
        assertTrue(retry.ready(false));
        for(int i=0;i<20;i++)assertFalse(retry.ready(false));
        assertTrue(retry.ready(false));
    }
    @Test void waitsForClearVehicle(){
        var retry=new MountRetry();
        for(int i=0;i<50;i++)assertFalse(retry.ready(true));
        assertFalse(retry.ready(false));
        assertFalse(retry.ready(false));
        assertTrue(retry.ready(false));
    }
}
