package id.vephilim.cosmetic;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
public final class EmoteEngine {
    public record Style(Particle particle,int duration){
        public Style{Objects.requireNonNull(particle);if(particle.getDataType()!=Void.class||duration<5||duration>100)throw new IllegalArgumentException("Invalid emote");}
    }
    private record Active(Player player,Style style,Location origin,long end){}
    private final Map<UUID,Active> active=new HashMap<>();
    private final Map<UUID,Long> cooldown=new HashMap<>();
    private long tick;
    public boolean play(Player p,Style s){
        UUID id=p.getUniqueId();
        if(p.isDead()||p.isInvisible()||cooldown.getOrDefault(id,0L)>tick)return false;
        active.put(id,new Active(p,s,p.getLocation(),tick+s.duration()));
        cooldown.put(id,tick+Math.max(100,s.duration()));return true;
    }
    public void hide(UUID id){active.remove(id);}
    public void close(){active.clear();cooldown.clear();}
    public void tick(){
        tick+=5;cooldown.values().removeIf(end->end<=tick);
        var it=active.values().iterator();
        while(it.hasNext()){
            var a=it.next();var p=a.player();var loc=p.getLocation();
            if(!p.isOnline()||p.isDead()||p.isInvisible()||tick>=a.end()||!Objects.equals(loc.getWorld(),a.origin().getWorld())||loc.distanceSquared(a.origin())>.09){it.remove();continue;}
            p.getWorld().spawnParticle(a.style().particle(),loc.getX(),loc.getY()+2.1,loc.getZ(),3,.25,.15,.25,0);
        }
    }
}
