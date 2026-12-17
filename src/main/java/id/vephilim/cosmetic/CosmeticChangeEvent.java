package id.vephilim.cosmetic;
import java.util.UUID;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
public final class CosmeticChangeEvent extends Event {
    private static final HandlerList HANDLERS=new HandlerList();
    private final UUID player;
    private final String cosmetic;
    private final CosmeticApi.Action action;
    public CosmeticChangeEvent(UUID player,String cosmetic,CosmeticApi.Action action){this.player=player;this.cosmetic=cosmetic;this.action=action;}
    public UUID player(){return player;}
    public String cosmetic(){return cosmetic;}
    public CosmeticApi.Action action(){return action;}
    @Override public HandlerList getHandlers(){return HANDLERS;}
    public static HandlerList getHandlerList(){return HANDLERS;}
}
