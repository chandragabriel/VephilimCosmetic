package id.vephilim.cosmetic;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.io.IOException;

// Only immutable snapshots cross the scheduler boundary. A foreground commit
// invalidates any queued snapshot before it can overwrite the newer file.
final class SnapshotQueue {
    private final ConcurrentHashMap<UUID,PlayerDataStore.Snapshot> pending=new ConcurrentHashMap<>();
    void offer(UUID id,PlayerDataStore.Snapshot data){pending.put(id,data);}
    void commit(PlayerDataStore store,UUID id,PlayerDataStore.Snapshot data)throws IOException {
        synchronized(store){
            pending.remove(id);
            store.save(id,data);
        }
    }
    void drain(PlayerDataStore store,java.util.function.BiConsumer<UUID,IOException> failure){
        for(UUID id:pending.keySet()){
            synchronized(store){
                var item=pending.remove(id);
                if(item!=null)try{store.save(id,item);}catch(IOException ex){failure.accept(id,ex);}
            }
        }
    }
}
