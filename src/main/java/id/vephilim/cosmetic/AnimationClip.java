package id.vephilim.cosmetic;
import java.util.*;
public final class AnimationClip {
    public record Pose(float x,float y,float z,float pitch,float yaw,float roll,float scale) {
        public Pose {
            for(float v:new float[]{x,y,z,pitch,yaw,roll,scale}) if(!Float.isFinite(v)) throw new IllegalArgumentException("Invalid pose");
            if(scale<=0 || scale>8) throw new IllegalArgumentException("Invalid scale");
        }
        public static final Pose IDENTITY=new Pose(0,0,0,0,0,0,1);
        private static float mix(float a,float b,double t){return (float)(a+((double)b-a)*t);}
        public Pose interpolate(Pose b,double t){
            return new Pose(mix(x,b.x,t),mix(y,b.y,t),mix(z,b.z,t),mix(pitch,b.pitch,t),mix(yaw,b.yaw,t),mix(roll,b.roll,t),mix(scale,b.scale,t));
        }
    }
    public record Keyframe(double time,Pose pose) {
        public Keyframe { if(!Double.isFinite(time)||time<0) throw new IllegalArgumentException("Invalid time"); Objects.requireNonNull(pose); }
    }
    private final double duration;
    private final boolean loop;
    private final Map<String,List<Keyframe>> tracks;
    public AnimationClip(double duration,boolean loop,Map<String,List<Keyframe>> tracks){
        if(!Double.isFinite(duration)||duration<=0) throw new IllegalArgumentException("Invalid duration");
        this.duration=duration;this.loop=loop;
        Map<String,List<Keyframe>> copy=new HashMap<>();
        tracks.forEach((id,frames)->{
            if(id==null||id.isBlank()||frames.isEmpty()) throw new IllegalArgumentException("Invalid track");
            var sorted=new ArrayList<>(frames);sorted.sort(Comparator.comparingDouble(Keyframe::time));
            double previous=-1;
            for(var frame:sorted){if(frame.time()<=previous||frame.time()>duration) throw new IllegalArgumentException("Invalid keyframe order");previous=frame.time();}
            copy.put(id,List.copyOf(sorted));
        });
        this.tracks=Map.copyOf(copy);
    }
    public Pose sample(String bone,double seconds){
        if(!Double.isFinite(seconds)) throw new IllegalArgumentException("Invalid sample time");
        var frames=tracks.get(bone);if(frames==null)return Pose.IDENTITY;
        double t=loop?((seconds%duration)+duration)%duration:Math.max(0,Math.min(duration,seconds));
        var first=frames.getFirst();var last=frames.getLast();
        if(t<=first.time())return first.pose();
        if(t>=last.time())return last.pose();
        int low=0,high=frames.size()-1;
        while(high-low>1){
            int mid=(low+high)>>>1;
            if(frames.get(mid).time()<t)low=mid;else high=mid;
        }
        var a=frames.get(low);
        var b=frames.get(high);
        return a.pose().interpolate(b.pose(),(t-a.time())/(b.time()-a.time()));
    }
    public Set<String> bones(){return tracks.keySet();}
}
