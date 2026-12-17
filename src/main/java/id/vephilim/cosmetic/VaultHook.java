package id.vephilim.cosmetic;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
public final class VaultHook {
    public enum Result { SUCCESS, REJECTED, UNKNOWN }
    public record Provider(Class<?> api,Object service){
        public Result transfer(OfflinePlayer player,double amount,boolean refund){
            try{
                Object response=api.getMethod(refund?"depositPlayer":"withdrawPlayer",OfflinePlayer.class,double.class).invoke(service,player,amount);
                return Boolean.TRUE.equals(response.getClass().getMethod("transactionSuccess").invoke(response))?Result.SUCCESS:Result.REJECTED;
            }catch(ReflectiveOperationException|RuntimeException|LinkageError e){return Result.UNKNOWN;}
        }
    }
    public static java.util.Optional<Provider> provider(){
        try{
            var vault=Bukkit.getPluginManager().getPlugin("Vault");
            if(vault==null||!vault.isEnabled())return java.util.Optional.empty();
            Class<?> api=Class.forName("net.milkbowl.vault.economy.Economy",false,vault.getClass().getClassLoader());
            var registration=Bukkit.getServicesManager().getRegistration(api);
            return registration==null?java.util.Optional.empty():java.util.Optional.of(new Provider(api,registration.getProvider()));
        }catch(ReflectiveOperationException|RuntimeException|LinkageError e){return java.util.Optional.empty();}
    }
}
