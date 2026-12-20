package id.vephilim.cosmetic;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
public final class AuraEngine {
    public record Style(Particle particle,double radius,int points){
        public Style{
            Objects.requireNonNull(particle);
            if(particle.getDataType()!=Void.class||!Double.isFinite(radius)||radius<0.2||radius>2||points<1||points>12)throw new IllegalArgumentException("Invalid aura style");
        }
    }
    private record Active(Player player,Style style,boolean personal){}
    private final Map<UUID,Active> active=new HashMap<>();
    private double phase;
    public void show(Player player,Style style){active.put(player.getUniqueId(),new Active(player,style,DisplayAudience.previewing()));}
    public void hide(UUID id){active.remove(id);}
    public void close(){active.clear();}
    public void tick(){
        phase=(phase+0.25)%(2*Math.PI);
        var iterator=active.values().iterator();
        while(iterator.hasNext()){
            var a=iterator.next();var p=a.player();
            if(!p.isOnline()||p.isDead()){iterator.remove();continue;}
            if(p.isInvisible()||p.isSneaking())continue;
            var loc=p.getLocation();var s=a.style();var viewers=DisplayAudience.particles(p,a.personal());
            for(int i=0;i<s.points();i++){
                double angle=phase+2*Math.PI*i/s.points();
                for(var viewer:viewers)viewer.spawnParticle(s.particle(),loc.getX()+Math.cos(angle)*s.radius(),loc.getY()+0.3+0.15*Math.sin(angle*2),loc.getZ()+Math.sin(angle)*s.radius(),1,0,0,0,0);
            }
        }
    }
}
