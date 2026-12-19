package id.vephilim.cosmetic;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
public final class AnimationController implements AutoCloseable {
    private record Key(UUID player,CosmeticRegistry.Slot slot){}
    private record Session(RigDisplay display,AnimationClock clock,Attachment attachment){}
    private boolean passengerEnabled;
    public void setPassengerEnabled(boolean enabled){mainThread();passengerEnabled=enabled;}
    private final Map<Key,Session> sessions=new HashMap<>();
    private static void mainThread(){if(!Bukkit.isPrimaryThread())throw new IllegalStateException("Main thread required");}
    private static Location root(Player p,Attachment a){
        var l=p.getLocation();double yaw=Math.toRadians(p.getBodyYaw());
        l.add(a.x()*Math.cos(yaw)-a.z()*Math.sin(yaw),a.y()-(p.isSneaking()?.25:0),a.x()*Math.sin(yaw)+a.z()*Math.cos(yaw));
        l.setYaw(p.getBodyYaw());l.setPitch(0);return l;
    }
    public void play(Player player,CosmeticRegistry.Slot slot,Attachment attachment,BoneRig rig,AnimationClip clip,Map<String,ItemStack> models){
        mainThread();Objects.requireNonNull(attachment);stop(player.getUniqueId(),slot);
        var display=new RigDisplay(root(player,attachment),rig,clip,models);
        if(passengerEnabled)display.attach(player);
        var clock=new AnimationClock();clock.play();
        sessions.put(new Key(player.getUniqueId(),slot),new Session(display,clock,attachment));
    }
    public void pause(UUID player,CosmeticRegistry.Slot slot){mainThread();var s=sessions.get(new Key(player,slot));if(s!=null)s.clock().pause();}
    public void resume(UUID player,CosmeticRegistry.Slot slot){mainThread();var s=sessions.get(new Key(player,slot));if(s!=null)s.clock().resume();}
    public void speed(UUID player,CosmeticRegistry.Slot slot,double speed){mainThread();var s=sessions.get(new Key(player,slot));if(s!=null)s.clock().speed(speed);}
    public void stop(UUID player,CosmeticRegistry.Slot slot){mainThread();var s=sessions.remove(new Key(player,slot));if(s!=null)s.display().close();}
    public void stopAll(UUID player){mainThread();for(var slot:CosmeticRegistry.Slot.values())stop(player,slot);}
    public void tick(){
        mainThread();var iterator=sessions.entrySet().iterator();
        while(iterator.hasNext()){
            var e=iterator.next();var p=Bukkit.getPlayer(e.getKey().player());var s=e.getValue();
            if(p==null||p.isDead()||!s.display().update(root(p,s.attachment()),s.clock().advance(.05))){s.display().close();iterator.remove();}
        }
    }
    public int activeCount(){mainThread();return sessions.size();}
    @Override public void close(){mainThread();for(var s:sessions.values())s.display().close();sessions.clear();}
}
