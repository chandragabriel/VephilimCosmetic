package id.vephilim.cosmetic;
import java.util.UUID;
import org.bukkit.Bukkit;
public final class PlatformHook {
    public enum Platform { JAVA, BEDROCK, UNKNOWN }
    public static Platform detect(UUID id){
        boolean available=false;
        for(String name:new String[]{"floodgate","Geyser-Spigot"}){
            var plugin=Bukkit.getPluginManager().getPlugin(name);
            if(plugin==null||!plugin.isEnabled())continue;
            try{
                boolean flood=name.equals("floodgate");
                var api=Class.forName(flood?"org.geysermc.floodgate.api.FloodgateApi":"org.geysermc.geyser.api.GeyserApi",true,plugin.getClass().getClassLoader());
                var instance=api.getMethod(flood?"getInstance":"api").invoke(null);
                Object result=api.getMethod(flood?"isFloodgatePlayer":"connectionByUuid",UUID.class).invoke(instance,id);
                available=true;
                if(flood?Boolean.TRUE.equals(result):result!=null)return Platform.BEDROCK;
            }catch(ReflectiveOperationException|RuntimeException|LinkageError e){return Platform.UNKNOWN;}
        }
        return available?Platform.JAVA:Platform.UNKNOWN;
    }
}
