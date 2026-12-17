package id.vephilim.cosmetic;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.joml.Vector3f;
import static org.junit.jupiter.api.Assertions.*;
class BoneRigTest {
    @Test void childInheritsParentRotation(){
        var identity=AnimationClip.Pose.IDENTITY;
        var rig=new BoneRig(List.of(new BoneRig.Bone("root",null,identity),new BoneRig.Bone("child","root",new AnimationClip.Pose(1,0,0,0,0,0,1))));
        var clip=new AnimationClip(1,true,Map.of("root",List.of(new AnimationClip.Keyframe(0,new AnimationClip.Pose(0,0,0,0,0,90,1)))));
        var position=rig.sample(clip,0).get("child").transformPosition(new Vector3f());
        assertEquals(0,position.x,.001);assertEquals(1,position.y,.001);
    }
    @Test void rejectsMissingParent(){
        assertThrows(IllegalArgumentException.class,()->new BoneRig(List.of(new BoneRig.Bone("child","missing",AnimationClip.Pose.IDENTITY))));
    }
    @Test void rejectsDuplicate(){
        var bone=new BoneRig.Bone("root",null,AnimationClip.Pose.IDENTITY);
        assertThrows(IllegalArgumentException.class,()->new BoneRig(List.of(bone,bone)));
    }
}
