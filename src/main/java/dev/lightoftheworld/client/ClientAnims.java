package dev.lightoftheworld.client;

import dev.lightoftheworld.item.Anim;

import java.util.HashMap;
import java.util.Map;

/** Which player is playing which body animation right now (by entity id), on this client. */
public final class ClientAnims {

    public record Playing(Anim anim, long startMs, int ticks) {
        public float progress(long nowMs) {
            return (nowMs - startMs) / (Math.max(1, ticks) * 50f);
        }
    }

    private static final Map<Integer, Playing> PLAYING = new HashMap<>();

    private ClientAnims() {
    }

    public static void start(int entityId, Anim anim, int ticks) {
        if (anim == null) return;
        PLAYING.put(entityId, new Playing(anim, System.currentTimeMillis(), ticks));
    }

    /** The animation this entity is playing, or null. */
    public static Playing get(int entityId) {
        Playing p = PLAYING.get(entityId);
        if (p == null) return null;
        if (p.progress(System.currentTimeMillis()) >= 1f) {
            PLAYING.remove(entityId);
            return null;
        }
        return p;
    }

    /** How far down this player is kneeling right now (0..1). */
    public static float kneel(int entityId) {
        Playing p = get(entityId);
        if (p == null || !p.anim().kneels()) return 0;
        float t = p.progress(System.currentTimeMillis());
        float in = Math.min(1f, t * p.ticks() / 8f);
        float out = Math.min(1f, (1f - t) * p.ticks() / 8f);
        float w = Math.min(in, out);
        return w * w * (3 - 2 * w);
    }

    public static void clear() {
        PLAYING.clear();
    }
}
