package id.vephilim.cosmetic;
import java.util.*;
public final class PlayerCosmetics {
    private final Set<String> owned = new HashSet<>();
    private final EnumMap<CosmeticRegistry.Slot,String> equipped = new EnumMap<>(CosmeticRegistry.Slot.class);
    public synchronized void grant(CosmeticRegistry.Definition definition) { owned.add(definition.id()); }
    public synchronized void revoke(String id) { owned.remove(id); equipped.values().removeIf(id::equals); }
    public synchronized boolean equip(CosmeticRegistry.Definition definition, java.util.function.Predicate<String> permission) {
        if (!owned.contains(definition.id()) || !permission.test(definition.permission())) return false;
        equipped.put(definition.slot(), definition.id()); return true;
    }
    public synchronized void unequip(CosmeticRegistry.Slot slot) { equipped.remove(slot); }
    public synchronized Set<String> owned() { return Set.copyOf(owned); }
    public synchronized Map<CosmeticRegistry.Slot,String> equipped() { return Map.copyOf(equipped); }
}
