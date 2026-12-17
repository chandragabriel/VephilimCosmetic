package id.vephilim.cosmetic;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ItemsAdderHookTest {
 @Test void validNamespacedIds(){assertTrue(ItemsAdderHook.validId("vephilim:black_glasses"));assertTrue(ItemsAdderHook.validId("pack:folder/model"));}
 @Test void rejectsMalformedIds(){for(String id:new String[]{"","hat","Pack:hat","pack:","pack:two words","a:b:c"})assertFalse(ItemsAdderHook.validId(id));assertFalse(ItemsAdderHook.validId(null));}
}
