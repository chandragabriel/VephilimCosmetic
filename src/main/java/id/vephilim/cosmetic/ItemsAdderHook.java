package id.vephilim.cosmetic;
import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;
public final class ItemsAdderHook {
    public enum Status { ABSENT, DISABLED, API_UNAVAILABLE, READY }
    public Status status(){
        var plugin=Bukkit.getPluginManager().getPlugin("ItemsAdder");
        if(plugin==null)return Status.ABSENT;
        if(!plugin.isEnabled())return Status.DISABLED;
        try{
            var api=Class.forName("dev.lone.itemsadder.api.CustomStack",false,plugin.getClass().getClassLoader());
            var factory=api.getMethod("getInstance",String.class);
            var item=api.getMethod("getItemStack");
            if(!java.lang.reflect.Modifier.isStatic(factory.getModifiers())||!ItemStack.class.isAssignableFrom(item.getReturnType()))return Status.API_UNAVAILABLE;
            return Status.READY;
        }catch(ReflectiveOperationException|LinkageError|SecurityException e){return Status.API_UNAVAILABLE;}
    }
    public String version(){
        var plugin=Bukkit.getPluginManager().getPlugin("ItemsAdder");
        return plugin==null?"Not installed":plugin.getDescription().getVersion();
    }
}
