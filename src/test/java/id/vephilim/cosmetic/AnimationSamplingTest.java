package id.vephilim.cosmetic;

import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AnimationSamplingTest {
    private static AnimationClip.Keyframe frame(double time,float angle) {
        return new AnimationClip.Keyframe(time,new AnimationClip.Pose(0,0,0,0,angle,0,1));
    }

    @Test void denseTracksFindExactAndIntermediateKeys(){
        var keys=new ArrayList<AnimationClip.Keyframe>();
        for(int i=0;i<=1000;i++)keys.add(frame(i*.5,i));
        var clip=new AnimationClip(500,false,Map.of("wing",keys));
        for(int i=0;i<1000;i++){
            assertEquals(i,clip.sample("wing",i*.5).yaw(),.0001);
            assertEquals(i+.5,clip.sample("wing",i*.5+.25).yaw(),.0001);
        }
    }

    @Test void extremeFiniteAnglesInterpolateWithoutOverflow(){
        var clip=new AnimationClip(1,false,Map.of("wing",List.of(frame(0,Float.MAX_VALUE),frame(1,-Float.MAX_VALUE))));
        assertEquals(0f,clip.sample("wing",.5).yaw());
    }
}
