package id.vephilim.cosmetic;

import java.util.*;
import java.util.function.Consumer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/** Deduplicate simultaneous bone loss and stop retrying if a cleaner continually removes displays. */
final class DisplayRecovery {
    private Plugin plugin;
    private Consumer<Player> restore;
    private final Set<UUID> pending = new HashSet<>();
    private final Map<UUID,Integer> attempts = new HashMap<>();
    Plugin plugin() {return plugin;}
    void configure(Plugin plugin,Consumer<Player> restore) {
        this.plugin=Objects.requireNonNull(plugin);
        this.restore=Objects.requireNonNull(restore);
    }
    void request(Player p,boolean preview) {
        if(plugin==null||preview||!p.isOnline()||p.isDead())return;
        UUID id=p.getUniqueId();
        if(attempts.getOrDefault(id,0)>=3||!pending.add(id))return;
        if(attempts.merge(id,1,Integer::sum)==1)
            plugin.getServer().getScheduler().runTaskLater(plugin,()->attempts.remove(id),1200L);
        plugin.getServer().getScheduler().runTaskLater(plugin,()->{
            if(pending.remove(id)&&p.isOnline()&&!p.isDead())restore.accept(p);
        },20L);
    }
    void cancel(UUID id){pending.remove(id);}
    void clear(){pending.clear();attempts.clear();}
}
