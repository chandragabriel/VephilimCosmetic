package id.vephilim.cosmetic;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.joml.Matrix4f;
public final class RigDisplay implements AutoCloseable {
    private final Map<String,ItemDisplay> entities=new LinkedHashMap<>();
    private final Map<String,Matrix4f> previous=new HashMap<>();
    private final BoneRig rig;
    private final AnimationClip clip;
    private static void mainThread(){if(!Bukkit.isPrimaryThread())throw new IllegalStateException("Main thread required");}
    public RigDisplay(Location root,BoneRig rig,AnimationClip clip,Map<String,ItemStack> models) {
        mainThread();this.rig=Objects.requireNonNull(rig);this.clip=Objects.requireNonNull(clip);
        var ids=new HashSet<String>();for(var bone:rig.bones())ids.add(bone.id());
        if(models.isEmpty()||!ids.containsAll(models.keySet()))throw new IllegalArgumentException("Invalid model mapping");
        try {
            for(var entry:models.entrySet()) {
                var item=Objects.requireNonNull(entry.getValue());
                if(item.getType().isAir())throw new IllegalArgumentException("Empty model");
                var entity=Objects.requireNonNull(root.getWorld()).spawn(root,ItemDisplay.class,e->{
                    e.setPersistent(false);e.setGravity(false);e.setInvulnerable(true);
                    e.setItemStack(item.clone());e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                    e.setInterpolationDuration(2);e.setTeleportDuration(2);e.setViewRange(.75f);
                });
                entities.put(entry.getKey(),entity);
            }
            update(root,0);
        } catch(RuntimeException ex){close();throw ex;}
    }
    public boolean update(Location root,double seconds){
        mainThread();
        if(entities.isEmpty())return false;
        for(var entity:entities.values())if(!entity.isValid()||!entity.getWorld().equals(root.getWorld())){close();return false;}
        var poses=rig.sample(clip,seconds);
        for(var entry:entities.entrySet()){
            var entity=entry.getValue();
            if(!entity.getLocation().equals(root)&&!entity.teleport(root)){close();return false;}
            var pose=poses.get(entry.getKey());
            var last=previous.get(entry.getKey());
            if(last==null||!last.equals(pose,0.0001f)){
                entity.setInterpolationDelay(0);
                entity.setTransformationMatrix(new Matrix4f(pose));
                previous.put(entry.getKey(),new Matrix4f(pose));
            }
        }
        return true;
    }
    @Override public void close(){mainThread();for(var entity:entities.values())entity.remove();entities.clear();previous.clear();}
}
