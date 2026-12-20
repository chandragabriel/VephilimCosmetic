package id.vephilim.cosmetic;
import java.util.*;
import org.joml.Matrix4f;
public final class BoneRig {
    public record Bone(String id,String parent,AnimationClip.Pose bind) {
        public Bone { if(id==null||id.isBlank()) throw new IllegalArgumentException("Invalid bone"); Objects.requireNonNull(bind); }
    }
    private final List<Bone> bones;
    private final Matrix4f adjustment=new Matrix4f();
    BoneRig adjusted(Attachment a){
        var copy=new BoneRig(bones);
        copy.adjustment.rotateXYZ((float)Math.toRadians(a.pitch()),(float)Math.toRadians(a.yaw()),(float)Math.toRadians(a.roll())).scale(a.scale());
        return copy;
    }
    public BoneRig(List<Bone> bones) {
        if(bones.isEmpty()||bones.size()>64) throw new IllegalArgumentException("Invalid rig size");
        Set<String> seen=new HashSet<>();
        for(var bone:bones) {
            if(bone.parent()!=null&&!seen.contains(bone.parent())) throw new IllegalArgumentException("Parent must precede child");
            if(!seen.add(bone.id())) throw new IllegalArgumentException("Duplicate bone");
        }
        this.bones=List.copyOf(bones);
    }
    public List<Bone> bones(){return bones;}
    private static Matrix4f matrix(AnimationClip.Pose p) {
        return new Matrix4f().translation(p.x(),p.y(),p.z()).rotateXYZ((float)Math.toRadians(p.pitch()),(float)Math.toRadians(p.yaw()),(float)Math.toRadians(p.roll())).scale(p.scale());
    }
    public Map<String,Matrix4f> sample(AnimationClip clip,double seconds) {
        Map<String,Matrix4f> result=new LinkedHashMap<>();
        for(var bone:bones) {
            var transform=bone.parent()==null?new Matrix4f(adjustment):new Matrix4f(result.get(bone.parent()));
            transform.mul(matrix(bone.bind())).mul(matrix(clip.sample(bone.id(),seconds)));
            result.put(bone.id(),transform);
        }
        return result;
    }
}
