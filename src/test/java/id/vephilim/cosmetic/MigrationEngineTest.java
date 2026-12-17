package id.vephilim.cosmetic;
import java.util.*;
import java.nio.file.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
class MigrationEngineTest {
 @TempDir Path dir;
 @Test void additiveAndIdempotent()throws Exception{
   var registry=new CosmeticRegistry();
   registry.register(new CosmeticRegistry.Definition("hat",CosmeticRegistry.Slot.HAT,"test.use"));
   var store=new PlayerDataStore(dir.resolve("players"));var id=UUID.randomUUID();
   var input=dir.resolve("input.json");
   Files.writeString(input,"{\"schema\":1,\"players\":{\""+id+"\":[\"hat\",\"hat\"]}}");
   var plan=MigrationEngine.plan(input,store,registry);
   assertEquals(1,plan.size());assertTrue(store.load(id).owned().isEmpty());
   MigrationEngine.apply(plan,store,dir.resolve("backup"));
   assertEquals(Set.of("hat"),store.load(id).owned());
   assertTrue(MigrationEngine.plan(input,store,registry).isEmpty());
 }
 @Test void unknownIdRejected()throws Exception{
   var input=dir.resolve("input.json");
   Files.writeString(input,"{\"schema\":1,\"players\":{\""+UUID.randomUUID()+"\":[\"unknown\"]}}");
   assertThrows(java.io.IOException.class,()->MigrationEngine.plan(input,new PlayerDataStore(dir.resolve("players")),new CosmeticRegistry()));
 }
}
