package id.vephilim.cosmetic;
import java.util.*;
import java.nio.file.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
class PurchaseJournalTest {
 @TempDir Path dir;
 @Test void pendingSurvivesRestart()throws Exception{
   var id=UUID.randomUUID();var j=new PurchaseJournal(dir);var e=j.begin(id,"hat",10);
   var restarted=new PurchaseJournal(dir);assertTrue(restarted.blocked(id));
   assertThrows(java.io.IOException.class,()->restarted.begin(id,"hat",10));
   restarted.mark(e,PurchaseJournal.Phase.WITHDRAWN);assertTrue(j.blocked(id));
   restarted.mark(e,PurchaseJournal.Phase.COMPLETED);assertFalse(j.blocked(id));
 }
 @Test void malformedFailsClosed()throws Exception{
   var id=UUID.randomUUID();Files.writeString(dir.resolve(id+".json"),"{}");
   assertThrows(java.io.IOException.class,()->new PurchaseJournal(dir).begin(id,"hat",10));
 }
}
