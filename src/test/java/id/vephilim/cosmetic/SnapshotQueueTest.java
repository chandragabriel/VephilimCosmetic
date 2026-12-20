package id.vephilim.cosmetic;
import java.util.*;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class SnapshotQueueTest {
    @Test void neverOverwriteNewerGrant(@TempDir Path root)throws Exception{
        var q=new SnapshotQueue();
        var store=new PlayerDataStore(root);
        var id=UUID.randomUUID();
        var empty=new PlayerDataStore.Snapshot(1,Set.of(),Map.of());
        var grant=new PlayerDataStore.Snapshot(1,Set.of("wing"),Map.of());
        q.offer(id,empty);
        q.commit(store,id,grant);
        q.drain(store,(key,error)->fail(error));
        assertEquals(grant,store.load(id));
        q.offer(id,grant);
        q.offer(id,empty);
        q.drain(store,(key,error)->fail(error));
        assertEquals(empty,store.load(id));
    }
}
