package id.vephilim.cosmetic;
import java.util.*;
import org.bukkit.OfflinePlayer;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
public final class CosmeticExpansion extends PlaceholderExpansion {
    private final VephilimCosmetic plugin;
    public CosmeticExpansion(VephilimCosmetic plugin){this.plugin=plugin;}
    @Override public String getIdentifier(){return "vephilimcosmetic";}
    @Override public String getAuthor(){return "Vephilim";}
    @Override public String getVersion(){return plugin.getDescription().getVersion();}
    @Override public boolean persist(){return true;}
    @Override public String onRequest(OfflinePlayer player,String params){
        if(params.equalsIgnoreCase("total"))return Integer.toString(plugin.registry().size());
        if(player==null)return "";
        return plugin.placeholderValue(player.getUniqueId(),params);
    }
}
