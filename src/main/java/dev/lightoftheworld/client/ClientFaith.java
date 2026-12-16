package dev.lightoftheworld.client;

import dev.lightoftheworld.faith.Faith;
import dev.lightoftheworld.faith.Prayer;

/** Your faith, as the server last told this client. */
public final class ClientFaith {

    public static int points;
    public static boolean unlocked;
    public static boolean readInChurch;
    public static boolean prayedRecently;
    /** Seconds left per prayer, at {@link #receivedAt}. */
    private static int[] cooldowns = new int[Prayer.values().length];
    private static long receivedAt;

    private ClientFaith() {
    }

    public static void set(int pts, int flags, String cds) {
        points = pts;
        unlocked = (flags & 1) != 0;
        readInChurch = (flags & 2) != 0;
        prayedRecently = (flags & 4) != 0;
        int[] c = new int[Prayer.values().length];
        if (cds != null && !cds.isEmpty()) {
            String[] parts = cds.split(",");
            for (int i = 0; i < Math.min(parts.length, c.length); i++) {
                try {
                    c[i] = Integer.parseInt(parts[i].trim());
                } catch (NumberFormatException ignored) {
                }
            }
        }
        cooldowns = c;
        receivedAt = System.currentTimeMillis();
    }

    public static int level() {
        return Faith.levelOf(points);
    }

    /** Seconds until this prayer can be prayed again. */
    public static int cooldown(Prayer p) {
        int left = cooldowns[p.ordinal()] - (int) ((System.currentTimeMillis() - receivedAt) / 1000L);
        return Math.max(0, left);
    }

    /** 0..1 progress toward the next level. */
    public static float progress() {
        int lvl = level();
        if (lvl >= Faith.MAX_LEVEL) return 1f;
        int a = Faith.pointsFor(lvl), b = Faith.pointsFor(lvl + 1);
        return Math.max(0f, Math.min(1f, (points - a) / (float) (b - a)));
    }

    public static void clear() {
        points = 0;
        unlocked = false;
        readInChurch = false;
        prayedRecently = false;
        cooldowns = new int[Prayer.values().length];
    }
}
