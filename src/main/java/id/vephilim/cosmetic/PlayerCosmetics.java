package id.vephilim.cosmetic;
import java.util.*;
public final class PlayerCosmetics {
    private final Set<String> owned = new HashSet<>();
    private final EnumMap<CosmeticRegistry.Slot,String> equipped = new EnumMap<>(CosmeticRegistry.Slot.class);
    public static PlayerCosmetics restore(PlayerDataStore.Snapshot snapshot) {
        var state = new PlayerCosmetics();
        state.owned.addAll(snapshot.owned());
        snapshot.equipped().forEach((slot,id)->{if(slot!=CosmeticRegistry.Slot.EMOTE&&slot!=CosmeticRegistry.Slot.SPRAY)state.equipped.put(slot,id);});
        return state;
    }
    public synchronized PlayerDataStore.Snapshot snapshot() {
        return new PlayerDataStore.Snapshot(1, owned, equipped);
    }
    public synchronized void grant(CosmeticRegistry.Definition definition) { owned.add(definition.id()); }
    public synchronized void revoke(String id) { owned.remove(id); equipped.values().removeIf(id::equals); }
    public synchronized boolean equip(CosmeticRegistry.Definition definition, java.util.function.Predicate<String> permission) {
        if(definition.slot()==CosmeticRegistry.Slot.EMOTE||definition.slot()==CosmeticRegistry.Slot.SPRAY)return false;
        if (!owned.contains(definition.id()) || !permission.test(definition.permission())) return false;
        equipped.put(definition.slot(), definition.id()); return true;
    }
    public synchronized void unequip(CosmeticRegistry.Slot slot) { equipped.remove(slot); }
    public synchronized Set<String> owned() { return Set.copyOf(owned); }
    public synchronized Map<CosmeticRegistry.Slot,String> equipped() { return Map.copyOf(equipped); }
}
