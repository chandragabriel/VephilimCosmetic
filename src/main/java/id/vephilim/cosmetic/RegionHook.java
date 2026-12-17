package id.vephilim.cosmetic;
import java.util.*;
import org.bukkit.*;
public final class RegionHook {
    public static Optional<Set<String>> regions(Location location){
        try{
            var plugin=Bukkit.getPluginManager().getPlugin("WorldGuard");
            if(plugin==null||!plugin.isEnabled())return Optional.empty();
            var loader=plugin.getClass().getClassLoader();
            var wg=Class.forName("com.sk89q.worldguard.WorldGuard",true,loader);
            var adapter=Class.forName("com.sk89q.worldedit.bukkit.BukkitAdapter",true,loader);
            var weLocation=Class.forName("com.sk89q.worldedit.util.Location",true,loader);
            var instance=wg.getMethod("getInstance").invoke(null);
            var platform=wg.getMethod("getPlatform").invoke(instance);
            var container=platform.getClass().getMethod("getRegionContainer").invoke(platform);
            var query=container.getClass().getMethod("createQuery").invoke(container);
            var adapted=adapter.getMethod("adapt",Location.class).invoke(null,location);
            var result=query.getClass().getMethod("getApplicableRegions",weLocation).invoke(query,adapted);
            var ids=new HashSet<String>();
            for(Object region:(Iterable<?>)result)ids.add(((String)region.getClass().getMethod("getId").invoke(region)).toLowerCase(Locale.ROOT));
            return Optional.of(Set.copyOf(ids));
        }catch(ReflectiveOperationException|RuntimeException|LinkageError e){return Optional.empty();}
    }
}
