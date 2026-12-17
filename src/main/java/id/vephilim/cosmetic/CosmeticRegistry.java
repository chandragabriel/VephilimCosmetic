package id.vephilim.cosmetic;
import java.util.*;
public final class CosmeticRegistry {
    public enum Slot { HAT, FACE, BACKPACK, WINGS, HAND, BELT, BALLOON, AURA, PET, EMOTE, TRAIL, SPRAY }
    public record Definition(String id, Slot slot, String permission) {
        public Definition {
            Objects.requireNonNull(id); Objects.requireNonNull(slot); Objects.requireNonNull(permission);
            if (!id.matches("[a-z0-9_-]{1,64}") || permission.isBlank()) throw new IllegalArgumentException("Invalid definition");
        }
    }
    private final Map<String, Definition> entries = new HashMap<>();
    public synchronized void register(Definition definition) {
        Objects.requireNonNull(definition);
        if (entries.putIfAbsent(definition.id(), definition) != null) throw new IllegalArgumentException("Duplicate cosmetic");
    }
    public synchronized Optional<Definition> find(String id) { return Optional.ofNullable(entries.get(id)); }
    public synchronized int size() { return entries.size(); }
    public synchronized List<Definition> all() { return List.copyOf(entries.values()); }
}
