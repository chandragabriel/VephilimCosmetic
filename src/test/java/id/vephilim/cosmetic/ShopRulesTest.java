package id.vephilim.cosmetic;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ShopRulesTest {
    @Test void adminNeverBuys() {
        for (boolean permission : new boolean[]{true,false})
            for (boolean priced : new boolean[]{true,false})
                assertEquals(ShopRules.Action.EQUIP,ShopRules.action(true,permission,priced));
    }
    @Test void ordinaryAccessStillChecked() {
        assertEquals(ShopRules.Action.LOCKED,ShopRules.action(false,false,false));
        assertEquals(ShopRules.Action.BUY,ShopRules.action(false,false,true));
        assertEquals(ShopRules.Action.EQUIP,ShopRules.action(false,true,true));
    }
    @Test void priceBounds(){
        for (double value : new double[]{0,-1,0.001,Double.NaN,Double.POSITIVE_INFINITY,1_000_000_001})
            assertFalse(ShopRules.validPrice(value));
        assertTrue(ShopRules.validPrice(1.01));
    }
    @Test void permissionIsolation(){
        assertTrue(ShopRules.sellable("beanie","hmccosmetics.beanie",1));
        assertFalse(ShopRules.sellable("beanie","hmccosmetics.beanie",2));
        assertFalse(ShopRules.sellable("beanie","hmccosmetics.cmd.apply",1));
        assertFalse(ShopRules.sellable("admin","hmccosmetics.admin",1));
        assertFalse(ShopRules.sellable("*","hmccosmetics.*",1));
    }
    @Test void quoteCannotChangeOrExpire(){
        var q = new ShopRules.Quote("beanie",500,100);
        assertTrue(q.matches("beanie",500,99));
        assertFalse(q.matches("beanie",500,100));
        assertFalse(q.matches("beanie",501,99));
        assertFalse(q.matches("wings",500,99));
    }
}
