package id.vephilim.cosmetic;
import java.io.*;
import java.util.*;
import org.bukkit.configuration.file.YamlConfiguration;
final class Messages {
 private final File file;
 private Map<String,String> values=Map.of();
 private String prefix="";
 Messages(File file){this.file=file;}
 boolean reload(){
   try{
     if(file.length()>65536)return false;
     var yaml=new YamlConfiguration();yaml.load(file);
     String lang=yaml.getString("language","id");
     if(!Set.of("id","en").contains(lang))return false;
     var section=yaml.getConfigurationSection(lang);
     if(section==null)return false;
     var next=new HashMap<String,String>();
     for(String key:section.getKeys(false)){
       Object value=section.get(key);
       if(!(value instanceof String s)||s.length()>512)return false;
       next.put(key,s);
     }
     String p=yaml.getString("prefix","");
     if(p.length()>128)return false;
     values=Map.copyOf(next);prefix=p;return true;
   }catch(Exception e){return false;}
 }
 String text(String key,String fallback){return values.getOrDefault(key,fallback);}
 String chat(String key,String fallback){return prefix+text(key,fallback);}
}
