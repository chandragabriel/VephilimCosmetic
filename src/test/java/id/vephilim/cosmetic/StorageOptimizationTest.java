package id.vephilim.cosmetic;
import java.util.*;
import java.nio.file.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
class StorageOptimizationTest {
 @TempDir Path dir;
 @Test void unchangedSavePreservesBackup()throws Exception{
   var store=new PlayerDataStore(dir);var id=UUID.randomUUID();
   var first=new PlayerDataStore.Snapshot(1,Set.of("hat"),Map.of());
   var second=new PlayerDataStore.Snapshot(1,Set.of("hat","wing"),Map.of());
   store.save(id,first);store.save(id,second);
   var backup=dir.resolve(id+".json.bak");var original=Files.readString(backup);
   store.save(id,second);
   assertEquals(original,Files.readString(backup));assertEquals(second,store.load(id));
 }
 @Test void oversizedInputRejected()throws Exception{
   var id=UUID.randomUUID();Files.write(dir.resolve(id+".json"),new byte[4_194_305]);
   assertThrows(java.io.IOException.class,()->new PlayerDataStore(dir).load(id));
 }
}
