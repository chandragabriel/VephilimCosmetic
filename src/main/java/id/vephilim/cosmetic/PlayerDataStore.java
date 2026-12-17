package id.vephilim.cosmetic;
import com.google.gson.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
public final class PlayerDataStore {
    private final Path directory;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    public record Snapshot(int schema, Set<String> owned, Map<CosmeticRegistry.Slot,String> equipped) {
        public Snapshot {
            if (schema != 1) throw new IllegalArgumentException("Unsupported schema");
            owned = Set.copyOf(owned); equipped = Map.copyOf(equipped);
            for (String id : owned) if (!id.matches("[a-z0-9_-]{1,64}")) throw new IllegalArgumentException("Invalid ID");
            if (!owned.containsAll(equipped.values())) throw new IllegalArgumentException("Unowned equipped cosmetic");
        }
    }
    public PlayerDataStore(Path directory) { this.directory = directory; }
    public synchronized Snapshot load(UUID id) throws IOException {
        Path path = directory.resolve(id + ".json");
        if (Files.notExists(path)) return new Snapshot(1, Set.of(), Map.of());
        try (Reader reader = Files.newBufferedReader(path)) {
            Snapshot data = gson.fromJson(reader, Snapshot.class);
            if (data == null) throw new IOException("Empty player data");
            return data;
        } catch (RuntimeException e) { throw new IOException("Invalid player data: " + id, e); }
    }
    public synchronized void save(UUID id, Snapshot data) throws IOException {
        Files.createDirectories(directory);
        Path target = directory.resolve(id + ".json");
        Path temp = Files.createTempFile(directory, id.toString(), ".tmp");
        try {
            Files.writeString(temp, gson.toJson(data));
            if (Files.exists(target)) {
                load(id);
                Files.copy(target, directory.resolve(id + ".json.bak"), StandardCopyOption.REPLACE_EXISTING);
            }
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally { Files.deleteIfExists(temp); }
    }
}
