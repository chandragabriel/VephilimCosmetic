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
    private record Rendered(ItemDisplay entity,Attachment attachment,DisplayAudience audience) {}
    private final DisplayRecovery recovery=new DisplayRecovery();
    void configure(org.bukkit.plugin.Plugin plugin,java.util.function.Consumer<Player> restore){recovery.configure(plugin,restore);}
    private double balloonPhase;
    private final Map<Key,Rendered> active = new HashMap<>();
    private static void mainThread() {
        if(!Bukkit.isPrimaryThread()) throw new IllegalStateException("Main thread required");
    }
    public void show(Player player,CosmeticRegistry.Slot slot,ItemStack item,Attachment attachment) {
        mainThread();
        Objects.requireNonNull(attachment);
        if(item == null || item.getType().isAir()) throw new IllegalArgumentException("Empty model");
        hide(player.getUniqueId(),slot);
        ItemDisplay display = player.getWorld().spawn(position(player,slot,attachment,balloonPhase),ItemDisplay.class,e -> {
            e.addScoreboardTag("vephilimcosmetic:display");e.setPersistent(false);
            if(recovery.plugin()!=null)e.setVisibleByDefault(false);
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
        var audience=new DisplayAudience(recovery.plugin());
        active.put(new Key(player.getUniqueId(),slot),new Rendered(display,attachment,audience));
        audience.sync(player,List.of(display),2);
    }
    private static Location position(Player player,CosmeticRegistry.Slot slot,Attachment a,double phase) {
        Location l = player.getLocation();
        if(slot==CosmeticRegistry.Slot.PET){
            double angle=Math.toRadians(player.getBodyYaw());
            l.add(a.x()*Math.cos(angle)-a.z()*Math.sin(angle),a.y()+.06*Math.sin(phase*2),a.x()*Math.sin(angle)+a.z()*Math.cos(angle));
            l.setYaw(player.getBodyYaw());l.setPitch(0);return l;
        }
        if(slot==CosmeticRegistry.Slot.BALLOON){
            double angle=Math.toRadians(player.getBodyYaw());
            l.add(a.x()*Math.cos(angle)-a.z()*Math.sin(angle),a.y()+.12*Math.sin(phase),a.x()*Math.sin(angle)+a.z()*Math.cos(angle));
            l.setYaw(player.getBodyYaw());l.setPitch(0);return l;
        }
        boolean head = slot == CosmeticRegistry.Slot.HAT || slot == CosmeticRegistry.Slot.FACE;
        boolean horizontal = player.isSwimming() || player.isGliding();
        float yaw = head ? l.getYaw() : player.getBodyYaw();
        float pitch = horizontal ? 90f : head ? l.getPitch() : 0f;
        double angle = Math.toRadians(yaw);
        double tilt = Math.toRadians(pitch);
        double pivot = head ? 1.62 : 1.0;
        double y = a.y()-pivot;
        double z = a.z();
        double localY = y*Math.cos(tilt)-z*Math.sin(tilt);
        double localZ = y*Math.sin(tilt)+z*Math.cos(tilt);
        double height = horizontal ? .45 : pivot-(player.isSneaking() ? .25 : 0);
        l.add(a.x()*Math.cos(angle)-localZ*Math.sin(angle),height+localY,a.x()*Math.sin(angle)+localZ*Math.cos(angle));
        l.setYaw(yaw);
        l.setPitch(pitch);
        return l;
    }
    public void tick() {
        mainThread();
        balloonPhase=(balloonPhase+.15)%(2*Math.PI);
        var iterator = active.entrySet().iterator();
        while(iterator.hasNext()) {
            var entry = iterator.next();
            Player player = Bukkit.getPlayer(entry.getKey().player());
            var rendered = entry.getValue();
            if(player == null || player.isDead() || !rendered.entity().isValid() || !player.getWorld().equals(rendered.entity().getWorld())) {
                rendered.entity().remove(); iterator.remove();
                if(player!=null)recovery.request(player,rendered.audience().personal());
                continue;
            }
            rendered.audience().sync(player,List.of(rendered.entity()),2);
            Location target = position(player,entry.getKey().slot(),rendered.attachment(),balloonPhase);
            Location current = rendered.entity().getLocation();
            if(entry.getKey().slot()==CosmeticRegistry.Slot.PET && current.distanceSquared(target)<16){
                target.setX(current.getX()+(target.getX()-current.getX())*.45);
                target.setY(current.getY()+(target.getY()-current.getY())*.45);
                target.setZ(current.getZ()+(target.getZ()-current.getZ())*.45);
            }
            if(current.distanceSquared(target)>0.0001 || Math.abs(current.getYaw()-target.getYaw())>0.5 || Math.abs(current.getPitch()-target.getPitch())>0.5)
                if(!rendered.entity().teleport(target)){rendered.entity().remove();iterator.remove();recovery.request(player,rendered.audience().personal());}
        }
    }
    public void hide(UUID player,CosmeticRegistry.Slot slot) {
        mainThread();
        var old = active.remove(new Key(player,slot));
        if(old != null) old.entity().remove();
    }
    public void hideAll(UUID player) {
        mainThread();
        recovery.cancel(player);
        for(var slot:CosmeticRegistry.Slot.values())hide(player,slot);
    }
    public int activeCount(){mainThread();return active.size();}
    @Override public void close() {
        mainThread();
        for(var value : active.values()) value.entity().remove();
        recovery.clear();active.clear();
    }
}
