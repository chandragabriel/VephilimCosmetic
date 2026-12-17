package id.vephilim.cosmetic;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;
import org.joml.Quaternionf;
public final class SprayEngine {
    private record Active(ItemDisplay display,long end){}
    private final Map<UUID,Active> active=new HashMap<>();
    private final Map<UUID,Long> cooldown=new HashMap<>();
    private long tick;
    public boolean place(Player p,ItemStack item){
        UUID id=p.getUniqueId();
        if(p.isDead()||p.isInvisible()||cooldown.getOrDefault(id,0L)>tick||item.getType().isAir())return false;
        var hit=p.rayTraceBlocks(4);
        if(hit==null||hit.getHitBlock()==null||hit.getHitBlockFace()==null)return false;
        var face=hit.getHitBlockFace();
        float yaw=switch(face){case SOUTH->0;case NORTH->180;case EAST->-90;case WEST->90;default->Float.NaN;};
        if(!Float.isFinite(yaw))return false;
        var loc=hit.getHitBlock().getLocation().add(.5,.5,.5).add(face.getDirection().multiply(.52));
        loc.setYaw(yaw);loc.setPitch(0);
        hide(id);
        var display=p.getWorld().spawn(loc,ItemDisplay.class,e->{
            e.addScoreboardTag("vephilimcosmetic:display");e.setPersistent(false);e.setGravity(false);e.setInvulnerable(true);
            e.setVisibleByDefault(false);
            e.setItemStack(item.clone());e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setTransformation(new Transformation(new Vector3f(),new Quaternionf(),new Vector3f(.8f,.8f,.02f),new Quaternionf()));
        });
        active.put(id,new Active(display,tick+600));cooldown.put(id,tick+200);
        return true;
    }
    public void reveal(Player p,org.bukkit.plugin.Plugin plugin){var a=active.get(p.getUniqueId());if(a!=null)p.showEntity(plugin,a.display());}
    public void hide(UUID id){var a=active.remove(id);if(a!=null)a.display().remove();}
    public void tick(){
        tick+=20;cooldown.values().removeIf(end->end<=tick);
        var it=active.values().iterator();
        while(it.hasNext()){var a=it.next();if(tick>=a.end()||!a.display().isValid()){a.display().remove();it.remove();}}
    }
    public void close(){for(var a:active.values())a.display().remove();active.clear();cooldown.clear();}
}
