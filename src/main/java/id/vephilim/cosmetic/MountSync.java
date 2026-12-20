package id.vephilim.cosmetic;

import org.bukkit.entity.Player;
import org.bukkit.Bukkit;

// Re-send the authoritative list, never synthesize or discard other passengers.
final class MountSync {
    private static boolean unavailable;
    static void send(Player player) {
        if (unavailable || !player.isOnline()) return;
        try {
            var handle = player.getClass().getMethod("getHandle").invoke(player);
            var entity = Class.forName("net.minecraft.world.entity.Entity");
            var packet = Class.forName("net.minecraft.network.protocol.game.ClientboundSetPassengersPacket")
                .getConstructor(entity).newInstance(handle);
            var connection = handle.getClass().getField("connection").get(handle);
            connection.getClass().getMethod("send", Class.forName("net.minecraft.network.protocol.Packet"))
                .invoke(connection, packet);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            unavailable = true;
            Bukkit.getLogger().warning("[VephilimCosmetic] Extra owner mount sync unavailable, using Paper tracking: " + ex);
        }
    }
}
