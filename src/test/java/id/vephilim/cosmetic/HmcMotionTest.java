package id.vephilim.cosmetic;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.Map;
import com.google.gson.Gson;

class HmcMotionTest {
    @Test void priorityAndTiming() {
        var loop=new HmcMotion.Clip(10,true);
        var rig=new HmcMotion("demo",Map.of("idle",loop,"run",loop,"fly",loop,"jump",new HmcMotion.Clip(3,false)));
        assertEquals("fly",rig.state(true,true,true));
        assertEquals("jump",rig.state(false,true,true));
        assertEquals("run",rig.state(false,false,true));
        assertEquals("idle",rig.state(false,false,false));
        assertEquals("vephilim_rig:demo/run_1",rig.model("run",11));
        assertEquals("vephilim_rig:demo/jump_2",rig.model("jump",7));
    }
    @Test void fallback() {
        var rig=new Gson().fromJson("{\"id\":\"demo\",\"clips\":{\"idle\":{\"frames\":5,\"loop\":true}}}",HmcMotion.class);
        assertEquals("idle",rig.state(true,false,false));
    }
    @Test void invalid() {
        assertThrows(IllegalArgumentException.class,()->new HmcMotion.Clip(0,true));
        assertThrows(IllegalArgumentException.class,()->new HmcMotion.Clip(601,true));
        assertThrows(IllegalArgumentException.class,()->new HmcMotion("../x",Map.of("idle",new HmcMotion.Clip(1,true))));
        assertThrows(IllegalArgumentException.class,()->new HmcMotion("demo",Map.of()));
    }
}
