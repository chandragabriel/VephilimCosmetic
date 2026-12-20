package id.vephilim.cosmetic;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
public final class TrailEngine {
    public record Style(Particle particle,int points){
        public Style{
            Objects.requireNonNull(particle);
            if(particle.getDataType()!=Void.class||points<1||points>6)throw new IllegalArgumentException("Invalid trail style");
        }
    }
    private static final class Active {
        final boolean personal=DisplayAudience.previewing();final Player player;final Style style;Location last;
        Active(Player p,Style s){player=p;style=s;last=p.getLocation();}
    }
    private final Map<UUID,Active> active=new HashMap<>();
    public void show(Player p,Style s){active.put(p.getUniqueId(),new Active(p,s));}
    public void hide(UUID id){active.remove(id);}
    public void close(){active.clear();}
    public void tick(){
        var iterator=active.values().iterator();
        while(iterator.hasNext()){
            var a=iterator.next();var p=a.player;
            if(!p.isOnline()||p.isDead()){iterator.remove();continue;}
            var now=p.getLocation();var old=a.last;a.last=now;
            if(p.isInvisible()||p.isSneaking()||!Objects.equals(now.getWorld(),old.getWorld()))continue;
            double dx=now.getX()-old.getX(),dz=now.getZ()-old.getZ();
            double distance=dx*dx+dz*dz;
            if(distance<0.0025||now.distanceSquared(old)>16)continue;
            var viewers=DisplayAudience.particles(p,a.personal);
            for(int i=0;i<a.style.points();i++){
                double t=(double)i/a.style.points();
                for(var viewer:viewers)viewer.spawnParticle(a.style.particle(),old.getX()+dx*t,old.getY()+(now.getY()-old.getY())*t+0.15,old.getZ()+dz*t,1,0,0,0,0);
            }
        }
    }
}
