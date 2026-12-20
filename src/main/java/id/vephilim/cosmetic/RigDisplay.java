package id.vephilim.cosmetic;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.joml.Matrix4f;
public final class RigDisplay implements AutoCloseable {
    private final Map<String,ItemDisplay> entities=new LinkedHashMap<>();
    private final Set<ItemDisplay> managed=new HashSet<>();
    private final Map<String,Matrix4f> previous=new HashMap<>();
    private Location previousRoot;
    private org.bukkit.entity.Player carrier;
    private org.bukkit.entity.Player requested;
    private final MountRetry retry = new MountRetry();
    private int syncDelay;
    public void attach(org.bukkit.entity.Player player){
        mainThread();
        requested=player;
    }
    private void tryMount(){
        var player=requested;
        if(player==null || !retry.ready(player.isInsideVehicle() || !player.getPassengers().isEmpty()))return;
        if(entities.values().stream().anyMatch(e->Math.abs(e.getLocation().getPitch())>.01f))return;
        carrier=player;
        try {
            for(var entity:entities.values())if(!player.addPassenger(entity)){detach();break;}
        } catch(IllegalStateException | IllegalArgumentException rejected) {
            // Another plugin may prohibit mounts. Fall back without ejecting its passengers.
            detach();
        }
        if(carrier!=null)syncDelay=2;
        previousRoot=null;
    }
    private void detach(){if(carrier!=null){for(var entity:entities.values())if(carrier.equals(entity.getVehicle()))carrier.removePassenger(entity);carrier=null;previousRoot=null;}}
    private double previousSeconds=Double.NaN;
    private final BoneRig rig;
    private final DisplayAudience audience;
    private final org.bukkit.entity.Player owner;
    private Map<String,Matrix4f> poses=Map.of();
    boolean personal(){return audience.personal();}
    private final AnimationClip clip;
    private static void mainThread(){if(!Bukkit.isPrimaryThread())throw new IllegalStateException("Main thread required");}
    public RigDisplay(Location root,BoneRig rig,AnimationClip clip,Map<String,ItemStack> models) {
        this(root,rig,clip,models,null,null);
    }
    RigDisplay(Location root,BoneRig rig,AnimationClip clip,Map<String,ItemStack> models,
                org.bukkit.entity.Player owner,org.bukkit.plugin.Plugin plugin){
        this.owner=owner;
        audience=new DisplayAudience(plugin);
        mainThread();this.rig=Objects.requireNonNull(rig);this.clip=Objects.requireNonNull(clip);
        var ids=new HashSet<String>();for(var bone:rig.bones())ids.add(bone.id());
        if(models.isEmpty()||!ids.containsAll(models.keySet()))throw new IllegalArgumentException("Invalid model mapping");
        try {
            for(var entry:models.entrySet()) {
                var item=Objects.requireNonNull(entry.getValue());
                if(item.getType().isAir())throw new IllegalArgumentException("Empty model");
                var entity=Objects.requireNonNull(root.getWorld()).spawn(root,ItemDisplay.class,e->{
                    if(plugin!=null)e.setVisibleByDefault(false);
                    e.addScoreboardTag("vephilimcosmetic:display");e.setPersistent(false);e.setGravity(false);e.setInvulnerable(true);
                    e.setItemStack(item.clone());e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                    e.setInterpolationDuration(1);e.setTeleportDuration(0);e.setViewRange(.75f);
                });
                entities.put(entry.getKey(),entity);
                managed.add(entity);
            }
            update(root,0);
        } catch(RuntimeException ex){close();throw ex;}
    }
    public boolean update(Location root,double seconds){
        mainThread();
        if(entities.isEmpty())return false;
        for(var entity:entities.values())if(!entity.isValid()||!entity.getWorld().equals(root.getWorld())){close();return false;}
        if(owner!=null)audience.sync(owner,entities.values(),4);
        if(carrier!=null&&(carrier.isInsideVehicle()||carrier.getPassengers().stream().anyMatch(e->!managed.contains(e))||entities.values().stream().anyMatch(e->!carrier.equals(e.getVehicle()))))detach();
        if(carrier==null)tryMount();
        if(carrier!=null && syncDelay>0 && --syncDelay==0)MountSync.send(carrier);
        boolean mounted=carrier!=null;
        boolean moved=previousRoot==null||!previousRoot.getWorld().equals(root.getWorld())||previousRoot.distanceSquared(root)>0.0001||Math.abs(previousRoot.getYaw()-root.getYaw())>.5||Math.abs(previousRoot.getPitch()-root.getPitch())>.5;
        boolean changed=Double.compare(previousSeconds,seconds)!=0;
        if(!mounted&&!moved&&!changed)return true;
        if(changed)poses=rig.sample(clip,seconds);
        Location origin=mounted?carrier.getLocation():null;
        float target=(float)Math.toRadians(root.getYaw());
        for(var entry:entities.entrySet()){
            var entity=entry.getValue();
            if(!mounted&&moved&&!entity.teleport(root)){close();return false;}

            var pose=poses.get(entry.getKey());
            if(mounted){
                var loc=entity.getLocation();
                // Compensate passenger seat height and orientation in display-local space.
                // Use carrier-relative vertical offset; do not chase horizontal network lag.
                float yaw=(float)Math.toRadians(loc.getYaw());
                pose=new Matrix4f().rotateY(yaw).translate((float)(root.getX()-origin.getX()),
                    (float)(root.getY()-loc.getY()),(float)(root.getZ()-origin.getZ()))
                    .rotateY(-target).rotateX((float)Math.toRadians(root.getPitch())).mul(pose);
            }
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
    @Override public void close(){mainThread();requested=null;detach();for(var entity:entities.values())entity.remove();entities.clear();managed.clear();previous.clear();previousRoot=null;previousSeconds=Double.NaN;}
}

