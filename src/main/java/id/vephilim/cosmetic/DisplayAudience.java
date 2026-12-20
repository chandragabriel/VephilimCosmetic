package id.vephilim.cosmetic;

import java.util.*;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/** Main-thread scoped preview; capture the flag once when each effect is created. */
final class DisplayAudience {
    private static int depth;
    static boolean previewing() { return depth != 0; }
    static Scope preview() { return new Scope(); }
    static final class Scope implements AutoCloseable {
        private boolean closed;
        private Scope() { depth++; }
        @Override public void close() {
            if (!closed) { depth--; closed = true; }
        }
    }

    private final boolean personal = previewing();
    private final Plugin plugin;
    private final Map<UUID,Integer> shown = new HashMap<>();
    private int remaining;
    private boolean invisible;

    DisplayAudience(Plugin plugin) { this.plugin = plugin; }
    boolean personal() { return personal; }

    void sync(Player owner, Collection<ItemDisplay> displays, int delay) {
        if (plugin == null) return;
        boolean hidden = owner.isInvisible();
        if (invisible == hidden && remaining-- > 0) return;
        invisible = hidden;
        remaining = delay-1;
        for (Player viewer : org.bukkit.Bukkit.getOnlinePlayers()) {
            UUID id = viewer.getUniqueId();
            boolean allow = viewer == owner || (!personal && !hidden && viewer.getWorld().equals(owner.getWorld())
                && viewer.canSee(owner));
            if (allow) {
                Integer previous = shown.get(id);
                if (previous != null && previous == viewer.getEntityId()) continue;
                for (ItemDisplay display : displays) viewer.showEntity(plugin,display);
                shown.put(id,viewer.getEntityId());
            } else if (shown.remove(id) != null) {
                for (ItemDisplay display : displays) viewer.hideEntity(plugin,display);
            }
        }
        shown.keySet().removeIf(id -> org.bukkit.Bukkit.getPlayer(id) == null);
    }

    static List<Player> particles(Player owner,boolean personal) {
        if (personal) return List.of(owner);
        var recipients=new ArrayList<Player>();
        recipients.add(owner);
        var here=owner.getLocation();
        for (Player viewer:owner.getTrackedBy()) {
            if(viewer!=owner && viewer.canSee(owner) && viewer.getWorld().equals(owner.getWorld())
                    && viewer.getLocation().distanceSquared(here)<=1024) recipients.add(viewer);
        }
        return recipients;
    }
}
