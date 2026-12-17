package id.vephilim.cosmetic;
import java.util.*;
public interface CosmeticApi {
    enum Result { SUCCESS, UNCHANGED, UNAVAILABLE, DENIED, STORAGE_FAILURE }
    enum Action { GRANT, REVOKE, EQUIP, UNEQUIP }
    Optional<PlayerDataStore.Snapshot> snapshot(UUID player);
    Result change(UUID player,String cosmetic,Action action);
}
