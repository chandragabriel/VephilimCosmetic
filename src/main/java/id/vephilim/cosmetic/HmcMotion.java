package id.vephilim.cosmetic;

import java.util.*;

record HmcMotion(String id, Map<String,Clip> clips) {
    record Clip(int frames, boolean loop) {
        Clip {
            if (frames < 1 || frames > 600) throw new IllegalArgumentException("1–600 frames required");
        }
        int index(long step) { return loop ? (int)(step % frames) : (int)Math.min(step, frames-1); }
    }

    HmcMotion {
        if (!id.matches("[a-z0-9_]{1,48}") || !clips.containsKey("idle"))
            throw new IllegalArgumentException("Invalid rig ID or missing idle");
        clips = Map.copyOf(clips);
        if (!Set.of("idle","run","jump","fly").containsAll(clips.keySet()))
            throw new IllegalArgumentException("Unknown animation state");
    }

    String state(boolean flying, boolean airborne, boolean running) {
        String key = flying ? "fly" : airborne ? "jump" : running ? "run" : "idle";
        return clips.containsKey(key) ? key : "idle";
    }
    String model(String state, long step) {
        return "vephilim_rig:" + id + "/" + state + "_" + clips.get(state).index(step);
    }
}
