package id.vephilim.cosmetic;
import java.util.*;
import java.nio.file.*;
import java.io.*;
import com.google.gson.*;
public final class MigrationEngine {
    public record Change(UUID player,PlayerDataStore.Snapshot before,PlayerDataStore.Snapshot after){}
    public static List<Change> plan(Path input,PlayerDataStore store,CosmeticRegistry registry)throws IOException{
        if(Files.size(input)>4_194_304)throw new IOException("Migration input too large");
        try{
            var root=JsonParser.parseString(Files.readString(input)).getAsJsonObject();
            if(root.get("schema").getAsInt()!=1)throw new IllegalArgumentException("Unsupported migration schema");
            var entries=root.getAsJsonObject("players");
            if(entries.size()>10000)throw new IllegalArgumentException("Too many players");
            var changes=new ArrayList<Change>();var seen=new HashSet<UUID>();
            for(var entry:entries.entrySet()){
                UUID uuid=UUID.fromString(entry.getKey());
                if(!seen.add(uuid))throw new IllegalArgumentException("Duplicate player");
                var before=store.load(uuid);var owned=new HashSet<>(before.owned());
                for(var value:entry.getValue().getAsJsonArray()){
                    String id=value.getAsString();
                    if(registry.find(id).isEmpty())throw new IllegalArgumentException("Unknown cosmetic: "+id);
                    owned.add(id);
                }
                if(!owned.equals(before.owned()))changes.add(new Change(uuid,before,new PlayerDataStore.Snapshot(1,owned,before.equipped())));
            }
            return List.copyOf(changes);
        }catch(RuntimeException e){throw new IOException("Invalid migration input",e);}
    }
    public static void apply(List<Change> changes,PlayerDataStore store,Path backup)throws IOException{
        Files.createDirectory(backup);
        var backups=new PlayerDataStore(backup);
        for(var change:changes){
            if(!store.load(change.player()).equals(change.before()))throw new IOException("Stale migration plan");
            backups.save(change.player(),change.before());
        }
        for(var change:changes)store.save(change.player(),change.after());
    }
}
