package id.vephilim.cosmetic;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.io.IOException;
import static org.junit.jupiter.api.Assertions.*;
class RigLoaderValidationTest {
 @TempDir Path dir;
 private void reject(String json)throws IOException{
   var file=dir.resolve("rig.json");Files.writeString(file,json);
   assertThrows(IOException.class,()->RigLoader.load(file,null));
 }
 @Test void invalidJson()throws IOException{reject("{");}
 @Test void unsupportedSchema()throws IOException{reject("{\"schema\":2}");}
 @Test void emptyBones()throws IOException{reject("{\"schema\":1,\"bones\":[],\"animations\":[]}");}
 @Test void oversizedFile()throws IOException{
   var file=dir.resolve("large.json");Files.write(file,new byte[4_000_001]);
   assertThrows(IOException.class,()->RigLoader.load(file,null));
 }
 @Test void missingBones()throws IOException{reject("{\"schema\":1}");}
}
