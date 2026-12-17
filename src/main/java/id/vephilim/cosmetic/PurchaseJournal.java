package id.vephilim.cosmetic;
import java.io.*;
import java.nio.file.*;
import java.nio.channels.FileChannel;
import java.util.*;
import com.google.gson.Gson;
final class PurchaseJournal {
 enum Phase { PREPARED, WITHDRAWN, COMPLETED, REJECTED }
 record Entry(UUID transaction,UUID player,String cosmetic,double amount,Phase phase){}
 private final Path dir;
 private final Gson gson=new Gson();
 PurchaseJournal(Path dir){this.dir=dir;}
 private Path path(UUID player){return dir.resolve(player+".json");}
 boolean blocked(UUID player)throws IOException{
   Path p=path(player);
   if(Files.notExists(p))return false;
   if(Files.size(p)>16384)throw new IOException("Oversized journal");
   try{
     Entry e=gson.fromJson(Files.readString(p),Entry.class);
     if(e==null||e.transaction()==null||!player.equals(e.player())||e.phase()==null||e.cosmetic()==null||!Double.isFinite(e.amount())||e.amount()<=0)throw new IOException("Invalid journal");
     return e.phase()!=Phase.COMPLETED&&e.phase()!=Phase.REJECTED;
   }catch(RuntimeException ex){throw new IOException("Invalid journal",ex);}
 }
 Entry begin(UUID player,String cosmetic,double amount)throws IOException{
   if(blocked(player))throw new IOException("Pending transaction");
   Entry e=new Entry(UUID.randomUUID(),player,cosmetic,amount,Phase.PREPARED);write(e);return e;
 }
 void mark(Entry e,Phase phase)throws IOException{write(new Entry(e.transaction(),e.player(),e.cosmetic(),e.amount(),phase));}
 private void write(Entry e)throws IOException{
   Files.createDirectories(dir);
   Path temp=Files.createTempFile(dir,"purchase-",".tmp");
   try{
     Files.writeString(temp,gson.toJson(e));
     try(var channel=FileChannel.open(temp,StandardOpenOption.WRITE)){channel.force(true);}
     Files.move(temp,path(e.player()),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
   }finally{Files.deleteIfExists(temp);}
 }
}
