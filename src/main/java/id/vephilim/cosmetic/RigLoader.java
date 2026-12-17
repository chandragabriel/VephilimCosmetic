package id.vephilim.cosmetic;
import com.google.gson.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
public final class RigLoader {
    public record Loaded(BoneRig rig,AnimationClip clip,Map<String,ItemStack> models){}
    public static Loaded load(Path path,String animation) throws IOException {
        if(Files.size(path)>4_000_000)throw new IOException("Rig too large");
        try(var reader=Files.newBufferedReader(path)){
            var root=JsonParser.parseReader(reader).getAsJsonObject();
            if(root.get("schema").getAsInt()!=1)throw new IllegalArgumentException("Unsupported schema");
            var rawBones=root.getAsJsonArray("bones");
            if(rawBones.isEmpty()||rawBones.size()>64)throw new IllegalArgumentException("Rig must contain 1-64 bones");
            var seen=new HashSet<String>();
            var bones=new ArrayList<BoneRig.Bone>();
            var models=new HashMap<String,ItemStack>();
            var scales=new HashMap<String,Float>();
            for(var value:rawBones){
                var b=value.getAsJsonObject();String id=b.get("id").getAsString();
                if(!seen.add(id))throw new IllegalArgumentException("Duplicate bone");
                var pos=b.getAsJsonArray("position");
                if(!b.get("parent").isJsonNull())throw new IllegalArgumentException("Only flat rigs supported");
                bones.add(new BoneRig.Bone(id,null,new AnimationClip.Pose(pos.get(0).getAsFloat(),pos.get(1).getAsFloat(),pos.get(2).getAsFloat(),0,0,0,1)));
                float scale=b.get("geometryScale").getAsFloat();
                new AnimationClip.Pose(0,0,0,0,0,0,scale);scales.put(id,scale);
                var item=new ItemStack(Material.PAPER);var meta=item.getItemMeta();
                meta.setItemModel(Objects.requireNonNull(NamespacedKey.fromString(b.get("model").getAsString())));
                item.setItemMeta(meta);models.put(id,item);
            }
            if(bones.isEmpty())throw new IllegalArgumentException("Empty rig");
            var rig=new BoneRig(bones);
            for(var value:root.getAsJsonArray("animations")){
                var a=value.getAsJsonObject();if(animation!=null&&!a.get("name").getAsString().equals(animation))continue;
                Map<String,List<AnimationClip.Keyframe>> tracks=new HashMap<>();
                var raw=a.getAsJsonObject("tracks");
                if(!scales.keySet().containsAll(raw.keySet()))throw new IllegalArgumentException("Unknown bone");
                for(var id:scales.keySet()){
                    var frames=new ArrayList<AnimationClip.Keyframe>();
                    if(raw.has(id)&&raw.getAsJsonArray(id).size()>12000)throw new IllegalArgumentException("Too many keyframes");
                    if(raw.has(id))for(var frame:raw.getAsJsonArray(id)){
                        var k=frame.getAsJsonObject();var r=k.getAsJsonArray("rotation");
                        frames.add(new AnimationClip.Keyframe(k.get("time").getAsDouble(),new AnimationClip.Pose(0,0,0,r.get(0).getAsFloat(),r.get(1).getAsFloat(),r.get(2).getAsFloat(),scales.get(id))));
                    }
                    if(frames.isEmpty())frames.add(new AnimationClip.Keyframe(0,new AnimationClip.Pose(0,0,0,0,0,0,scales.get(id))));
                    tracks.put(id,frames);
                }
                return new Loaded(rig,new AnimationClip(a.get("duration").getAsDouble(),a.get("loop").getAsBoolean(),tracks),Map.copyOf(models));
            }
            throw new IllegalArgumentException("Animation not found");
        }catch(RuntimeException e){throw new IOException("Invalid rig",e);}
    }
}
