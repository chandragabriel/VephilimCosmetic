package id.vephilim.cosmetic;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class AnimationClipTest {
    private AnimationClip clip(boolean loop){
        return new AnimationClip(2,loop,Map.of("wing",List.of(
            new AnimationClip.Keyframe(0,AnimationClip.Pose.IDENTITY),
            new AnimationClip.Keyframe(1,new AnimationClip.Pose(0,0,0,0,60,0,1)),
            new AnimationClip.Keyframe(2,AnimationClip.Pose.IDENTITY))));
    }
    @Test void interpolates(){assertEquals(30f,clip(true).sample("wing",.5).yaw(),.001f);}
    @Test void loops(){assertEquals(60f,clip(true).sample("wing",3).yaw(),.001f);}
    @Test void clamps(){assertEquals(0f,clip(false).sample("wing",3).yaw(),.001f);}
    @Test void missingBone(){assertEquals(AnimationClip.Pose.IDENTITY,clip(true).sample("missing",1));}
    @Test void rejectsDuplicateTimes(){assertThrows(IllegalArgumentException.class,()->new AnimationClip(2,true,Map.of("wing",List.of(new AnimationClip.Keyframe(0,AnimationClip.Pose.IDENTITY),new AnimationClip.Keyframe(0,AnimationClip.Pose.IDENTITY)))));}
}
