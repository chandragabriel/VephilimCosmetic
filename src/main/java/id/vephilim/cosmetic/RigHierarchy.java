package id.vephilim.cosmetic;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.*;

/** Schema 1 stores local pivot coordinates in blocks and per-model absolute geometry scales. */
final class RigHierarchy {
    private final Map<String,Float> absolute=new HashMap<>();
    final Map<String,Float> scales=new HashMap<>();
    final List<BoneRig.Bone> bones=new ArrayList<>();

    private static float bounded(JsonArray values,int index,float limit) {
        if(values.size()!=3)throw new IllegalArgumentException("Expected 3 coordinates");
        float value=values.get(index).getAsFloat();
        if(!Float.isFinite(value)||Math.abs(value)>limit)throw new IllegalArgumentException("Invalid rig coordinate");
        return value;
    }
    static float angle(JsonArray values,int index){return bounded(values,index,36000);}
    void add(JsonObject bone) {
        String id=bone.get("id").getAsString();
        if(id.isBlank()||id.length()>128||absolute.containsKey(id))throw new IllegalArgumentException("Invalid or duplicate bone");
        String parent=bone.get("parent").isJsonNull()?null:bone.get("parent").getAsString();
        if(parent!=null&&!absolute.containsKey(parent))throw new IllegalArgumentException("Parent must precede child");
        float inherited=parent==null?1:absolute.get(parent);
        float scale=bone.get("geometryScale").getAsFloat();
        if(!Float.isFinite(scale)||scale<=0||scale>8||scale/inherited>8)
            throw new IllegalArgumentException("Invalid geometry scale");
        var pos=bone.getAsJsonArray("position");
        // BoneRig multiplies the full parent matrix, including geometry compression.
        // Remove its scale from the child pivot and reapply only the relative scale.
        var bind=new AnimationClip.Pose(bounded(pos,0,64)/inherited,bounded(pos,1,64)/inherited,
                bounded(pos,2,64)/inherited,0,0,0,1);
        bones.add(new BoneRig.Bone(id,parent,bind));
        absolute.put(id,scale);
        scales.put(id,scale/inherited);
    }
}
