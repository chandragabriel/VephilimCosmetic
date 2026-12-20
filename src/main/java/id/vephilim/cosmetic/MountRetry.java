package id.vephilim.cosmetic;

final class MountRetry {
    private int remaining;
    boolean ready(boolean blocked) {
        if (blocked) {
            remaining = 2;
            return false;
        }
        if (remaining > 0) {
            remaining--;
            return false;
        }
        remaining = 20;
        return true;
    }
}
