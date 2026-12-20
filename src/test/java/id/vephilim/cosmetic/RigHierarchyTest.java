package id.vephilim.cosmetic;

import com.google.gson.JsonParser;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class RigHierarchyTest {
    private static RigHierarchy pair(){
        var h=new RigHierarchy();
        h.add(JsonParser.parseString("""
            {"id":"body","parent":null,"position":[0,0,0],"geometryScale":4}
            """).getAsJsonObject());
        h.add(JsonParser.parseString("""
            {"id":"wing","parent":"body","position":[1,0,0],"geometryScale":4}
            """).getAsJsonObject());
        return h;
    }
    @Test void parentRotationDoesNotAmplifyChildScaleOrPivot(){
        var h=pair();
        var clip=new AnimationClip(1,true,Map.of(
            "body",List.of(new AnimationClip.Keyframe(0,new AnimationClip.Pose(0,0,0,0,0,90,h.scales.get("body")))),
            "wing",List.of(new AnimationClip.Keyframe(0,new AnimationClip.Pose(0,0,0,0,0,0,h.scales.get("wing"))))));
        var pose=new BoneRig(h.bones).sample(clip,0).get("wing");
        assertEquals(1f,pose.m31(),.001f);
        assertEquals(4f,pose.m01(),.001f);
    }
    @Test void refusesSelfParent(){
        assertThrows(IllegalArgumentException.class,()->pair().add(JsonParser.parseString("""
            {"id":"tip","parent":"tip","position":[1,0,0],"geometryScale":4}
            """).getAsJsonObject()));
    }
}
