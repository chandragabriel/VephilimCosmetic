package id.vephilim.cosmetic;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.joml.Matrix4f;
public final class RigDisplay implements AutoCloseable {
    private final Map<String,ItemDisplay> entities=new LinkedHashMap<>();
    private final Map<String,Matrix4f> previous=new HashMap<>();
    private Location previousRoot;
    private double previousSeconds=Double.NaN;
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
                    e.addScoreboardTag("vephilimcosmetic:display");e.setPersistent(false);e.setGravity(false);e.setInvulnerable(true);
                    e.setItemStack(item.clone());e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                    e.setInterpolationDuration(1);e.setTeleportDuration(0);e.setViewRange(.75f);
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
        boolean moved=previousRoot==null||!previousRoot.getWorld().equals(root.getWorld())||previousRoot.distanceSquared(root)>0.0001||Math.abs(previousRoot.getYaw()-root.getYaw())>.5||Math.abs(previousRoot.getPitch()-root.getPitch())>.5;
        boolean changed=Double.compare(previousSeconds,seconds)!=0;
        if(!moved&&!changed)return true;
        var poses=changed?rig.sample(clip,seconds):Map.<String,Matrix4f>of();
        for(var entry:entities.entrySet()){
            var entity=entry.getValue();
            if(moved&&!entity.teleport(root)){close();return false;}
            if(!changed)continue;
            var pose=poses.get(entry.getKey());
            var last=previous.get(entry.getKey());
            if(last==null||!last.equals(pose,0.0001f)){
                entity.setInterpolationDelay(0);
                entity.setTransformationMatrix(new Matrix4f(pose));
                if(last==null)previous.put(entry.getKey(),new Matrix4f(pose));else last.set(pose);
            }
        }
        if(moved)previousRoot=root.clone();
        previousSeconds=seconds;
        return true;
    }
    @Override public void close(){mainThread();for(var entity:entities.values())entity.remove();entities.clear();previous.clear();previousRoot=null;previousSeconds=Double.NaN;}
}
