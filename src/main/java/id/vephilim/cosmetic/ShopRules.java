package id.vephilim.cosmetic;

import java.math.BigDecimal;

final class ShopRules {
    enum Action { EQUIP, BUY, LOCKED }
    static Action action(boolean admin, boolean permitted, boolean priced) {
        if (admin || permitted) return Action.EQUIP;
        return priced ? Action.BUY : Action.LOCKED;
    }

    static boolean validPrice(double value) {
        return Double.isFinite(value) && value > 0 && value <= 1_000_000_000
            && BigDecimal.valueOf(value).stripTrailingZeros().scale() <= 2;
    }

    // Never turn a configurable price or legacy ID into a general permission grant.
    static boolean sellable(String id, String node, long uses) {
        return id != null && id.matches("[a-z0-9_-]{1,64}") && uses == 1
            && ("hmccosmetics." + id).equals(node)
            && !java.util.Set.of("admin","cmd","wardrobe","bypass","reload","all","op","use").contains(id);
    }

    record Quote(String id, double price, long deadline) {
        boolean matches(String item, double amount, long now) {
            return id.equals(item) && price == amount && deadline - now > 0;
        }
    }
}
