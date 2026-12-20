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
            var hierarchy=new RigHierarchy();
            for(var value:rawBones)hierarchy.add(value.getAsJsonObject());
            var rig=new BoneRig(hierarchy.bones);
            var scales=hierarchy.scales;
            var models=new HashMap<String,ItemStack>();
            for(var value:rawBones){
                var b=value.getAsJsonObject();String id=b.get("id").getAsString();
                if(b.get("model").isJsonNull())continue; // pivot-only group
                var item=new ItemStack(Material.PAPER);var meta=item.getItemMeta();
                meta.setItemModel(Objects.requireNonNull(NamespacedKey.fromString(b.get("model").getAsString())));
                item.setItemMeta(meta);models.put(id,item);
            }
            if(models.isEmpty())throw new IllegalArgumentException("Rig has no display models");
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
                        frames.add(new AnimationClip.Keyframe(k.get("time").getAsDouble(),new AnimationClip.Pose(0,0,0,RigHierarchy.angle(r,0),RigHierarchy.angle(r,1),RigHierarchy.angle(r,2),scales.get(id))));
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
