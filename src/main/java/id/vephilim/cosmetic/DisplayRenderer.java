package id.vephilim.cosmetic;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;
import org.joml.Quaternionf;
public final class DisplayRenderer implements AutoCloseable {
    private record Key(UUID player,CosmeticRegistry.Slot slot) {}
    private record Rendered(ItemDisplay entity,Attachment attachment) {}
    private final Map<Key,Rendered> active = new HashMap<>();
    private static void mainThread() {
        if(!Bukkit.isPrimaryThread()) throw new IllegalStateException("Main thread required");
    }
    public void show(Player player,CosmeticRegistry.Slot slot,ItemStack item,Attachment attachment) {
        mainThread();
        Objects.requireNonNull(attachment);
        if(item == null || item.getType().isAir()) throw new IllegalArgumentException("Empty model");
        hide(player.getUniqueId(),slot);
        ItemDisplay display = player.getWorld().spawn(position(player,attachment),ItemDisplay.class,e -> {
            e.setPersistent(false);
            e.setGravity(false);
            e.setInvulnerable(true);
            e.setItemStack(item.clone());
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setTeleportDuration(2);
            e.setViewRange(0.75f);
            e.setTransformation(new Transformation(new Vector3f(),new Quaternionf().rotationXYZ(
                (float)Math.toRadians(attachment.pitch()),(float)Math.toRadians(attachment.yaw()),(float)Math.toRadians(attachment.roll())),
                new Vector3f(attachment.scale()),new Quaternionf()));
        });
        active.put(new Key(player.getUniqueId(),slot),new Rendered(display,attachment));
    }
    private static Location position(Player player,Attachment a) {
        Location l = player.getLocation();
        double angle = Math.toRadians(l.getYaw());
        l.add(a.x()*Math.cos(angle)-a.z()*Math.sin(angle),a.y(),a.x()*Math.sin(angle)+a.z()*Math.cos(angle));
        l.setPitch(0);
        return l;
    }
    public void tick() {
        mainThread();
        var iterator = active.entrySet().iterator();
        while(iterator.hasNext()) {
            var entry = iterator.next();
            Player player = Bukkit.getPlayer(entry.getKey().player());
            var rendered = entry.getValue();
            if(player == null || player.isDead() || !rendered.entity().isValid() || !player.getWorld().equals(rendered.entity().getWorld())) {
                rendered.entity().remove(); iterator.remove(); continue;
            }
            rendered.entity().teleport(position(player,rendered.attachment()));
        }
    }
    public void hide(UUID player,CosmeticRegistry.Slot slot) {
        mainThread();
        var old = active.remove(new Key(player,slot));
        if(old != null) old.entity().remove();
    }
    public void hideAll(UUID player) {
        mainThread();
        for(var key : List.copyOf(active.keySet())) if(key.player().equals(player)) hide(player,key.slot());
    }
    @Override public void close() {
        mainThread();
        for(var value : active.values()) value.entity().remove();
        active.clear();
    }
}
