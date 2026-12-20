package id.vephilim.cosmetic;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class RigAdjustmentTest {
    @Test void adjustsPivotWithoutMutatingSharedRig(){
        var rig=new BoneRig(List.of(new BoneRig.Bone("wing",null,new AnimationClip.Pose(1,0,0,0,0,0,1))));
        var clip=new AnimationClip(1,true,Map.of());
        var adjusted=rig.adjusted(new Attachment(0,0,0,0,0,90,2));
        assertEquals(2f,adjusted.sample(clip,0).get("wing").m31(),.001f);
        assertEquals(1f,rig.sample(clip,0).get("wing").m30(),.001f);
    }
}
