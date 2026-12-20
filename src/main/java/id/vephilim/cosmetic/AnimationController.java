package id.vephilim.cosmetic;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
public final class AnimationController implements AutoCloseable {
    private record Key(UUID player,CosmeticRegistry.Slot slot){}
    private record Session(RigDisplay display,AnimationClock clock,Attachment attachment){}
    private boolean passengerEnabled;
    private final DisplayRecovery recovery=new DisplayRecovery();
    void configure(org.bukkit.plugin.Plugin plugin,java.util.function.Consumer<Player> restore){recovery.configure(plugin,restore);}
    public void setPassengerEnabled(boolean enabled){mainThread();passengerEnabled=enabled;}
    private final Map<Key,Session> sessions=new HashMap<>();
    private static void mainThread(){if(!Bukkit.isPrimaryThread())throw new IllegalStateException("Main thread required");}
    private static Location root(Player p,Attachment a){
        var l=p.getLocation();double yaw=Math.toRadians(p.getBodyYaw());
        boolean prone=p.isSwimming()||p.isGliding();
        double z=prone?a.y()-1.0:a.z();
        double y=prone?.45-a.z():a.y()-(p.isSneaking()?.25:0);
        l.add(a.x()*Math.cos(yaw)-z*Math.sin(yaw),y,a.x()*Math.sin(yaw)+z*Math.cos(yaw));
        l.setYaw(p.getBodyYaw());l.setPitch(prone?90:0);return l;
    }
    public void play(Player player,CosmeticRegistry.Slot slot,Attachment attachment,BoneRig rig,AnimationClip clip,Map<String,ItemStack> models){
        mainThread();Objects.requireNonNull(attachment);stop(player.getUniqueId(),slot);
        var display=new RigDisplay(root(player,attachment),rig,clip,models,player,recovery.plugin());
        if(passengerEnabled && slot==CosmeticRegistry.Slot.WINGS)display.attach(player);
        var clock=new AnimationClock();clock.play();
        sessions.put(new Key(player.getUniqueId(),slot),new Session(display,clock,attachment));
    }
    boolean staticWing(Player p,CosmeticRegistry.Slot slot,ItemStack item,Attachment a){
        if(!passengerEnabled || slot!=CosmeticRegistry.Slot.WINGS)return false;
        var pose=new AnimationClip.Pose(0,0,0,a.pitch(),a.yaw(),a.roll(),a.scale());
        var rig=new BoneRig(List.of(new BoneRig.Bone("wing",null,pose)));
        play(p,slot,a,rig,new AnimationClip(1,false,Map.of()),Map.of("wing",item));
        pause(p.getUniqueId(),slot);
        return true;
    }
    public void pause(UUID player,CosmeticRegistry.Slot slot){mainThread();var s=sessions.get(new Key(player,slot));if(s!=null)s.clock().pause();}
    public void resume(UUID player,CosmeticRegistry.Slot slot){mainThread();var s=sessions.get(new Key(player,slot));if(s!=null)s.clock().resume();}
    public void speed(UUID player,CosmeticRegistry.Slot slot,double speed){mainThread();var s=sessions.get(new Key(player,slot));if(s!=null)s.clock().speed(speed);}
    public void stop(UUID player,CosmeticRegistry.Slot slot){mainThread();var s=sessions.remove(new Key(player,slot));if(s!=null)s.display().close();}
    public void stopAll(UUID player){mainThread();recovery.cancel(player);for(var slot:CosmeticRegistry.Slot.values())stop(player,slot);}
    public void tick(){
        mainThread();var iterator=sessions.entrySet().iterator();
        while(iterator.hasNext()){
            var e=iterator.next();var p=Bukkit.getPlayer(e.getKey().player());var s=e.getValue();
            if(p==null||p.isDead()){s.display().close();iterator.remove();continue;}
            try {
                if(s.display().update(root(p,s.attachment()),s.clock().advance(.05)))continue;
            } catch(RuntimeException ex) {
                Bukkit.getLogger().warning("[VephilimCosmetic] Rig "+e.getKey()+": "+ex);
            }
            s.display().close();iterator.remove();
            recovery.request(p,s.display().personal());
        }
    }
    public int activeCount(){mainThread();return sessions.size();}
    @Override public void close(){mainThread();for(var s:sessions.values())s.display().close();sessions.clear();recovery.clear();}
}

