package id.vephilim.cosmetic;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
public final class PresetStore {
    private final Path root;
    public PresetStore(Path root){this.root=root;}
    private PlayerDataStore slot(int index){
        if(index<1||index>5)throw new IllegalArgumentException("Invalid preset");
        return new PlayerDataStore(root.resolve(Integer.toString(index)));
    }
    public void save(UUID id,int index,PlayerCosmetics state)throws IOException{
        var equipped=state.equipped();
        slot(index).save(id,new PlayerDataStore.Snapshot(1,new HashSet<>(equipped.values()),equipped));
    }
    public Map<CosmeticRegistry.Slot,String> load(UUID id,int index)throws IOException{
        if(!java.nio.file.Files.isRegularFile(root.resolve(Integer.toString(index)).resolve(id+".json")))throw new IOException("Preset not saved");
        return slot(index).load(id).equipped();
    }
}
