package dev.lightoftheworld.client;

import dev.lightoftheworld.Config;
import dev.lightoftheworld.cross.CrossItem;
import dev.lightoftheworld.item.Anim;
import dev.lightoftheworld.item.BibleItem;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.joml.Quaternionf;

import java.util.EnumMap;
import java.util.Map;

/**
 * First person: the held cross is thrust forward, pointed, planted and raised to the sky;
 * while praying the Bible (or cross) is held to your chest.
 * Tracks: rotation X (tilt up), Y (turn left), Z (roll) in degrees, then x/y/z offset in blocks.
 */
public final class FirstPersonPoses {

    private static final Map<Anim, Keyframes> TRACKS = new EnumMap<>(Anim.class);

    static {
        //                                  t     rotX    rotY   rotZ    x      y      z
        TRACKS.put(Anim.PRAY, new Keyframes(
                new float[]{0.00f, 0f, 0f, 0f, 0f, 0f, 0f},
                new float[]{0.14f, -8f, 28f, 0f, -0.30f, 0.10f, 0.05f},
                new float[]{0.86f, -8f, 28f, 0f, -0.30f, 0.12f, 0.05f},
                new float[]{1.00f, 0f, 0f, 0f, 0f, 0f, 0f}));
        TRACKS.put(Anim.WARD, new Keyframes(
                new float[]{0.00f, 0f, 0f, 0f, 0f, 0f, 0f},
                new float[]{0.22f, 22f, 12f, 0f, -0.18f, 0.20f, -0.30f},
                new float[]{0.70f, 22f, 12f, 0f, -0.18f, 0.21f, -0.30f},
                new float[]{1.00f, 0f, 0f, 0f, 0f, 0f, 0f}));
        TRACKS.put(Anim.SMITE, new Keyframes(
                new float[]{0.00f, 0f, 0f, 0f, 0f, 0f, 0f},
                new float[]{0.18f, -30f, 10f, 0f, -0.15f, 0.05f, -0.20f},
                new float[]{0.32f, -32f, 10f, 0f, -0.15f, 0.05f, -0.22f},
                new float[]{0.42f, 35f, 5f, 0f, -0.10f, 0.40f, -0.05f},
                new float[]{0.75f, 35f, 5f, 0f, -0.10f, 0.42f, -0.05f},
                new float[]{1.00f, 0f, 0f, 0f, 0f, 0f, 0f}));
        TRACKS.put(Anim.SANCTUARY, new Keyframes(
                new float[]{0.00f, 0f, 0f, 0f, 0f, 0f, 0f},
                new float[]{0.20f, 30f, 8f, 0f, -0.10f, 0.40f, 0f},
                new float[]{0.32f, -55f, 8f, 0f, -0.12f, -0.30f, -0.15f},
                new float[]{0.45f, -55f, 8f, 0f, -0.12f, -0.30f, -0.15f},
                new float[]{0.60f, 0f, 0f, 0f, 0.10f, -0.10f, 0f},
                new float[]{1.00f, 0f, 0f, 0f, 0f, 0f, 0f}));
        TRACKS.put(Anim.JUDGMENT, new Keyframes(
                new float[]{0.00f, 0f, 0f, 0f, 0f, 0f, 0f},
                new float[]{0.14f, 28f, 12f, 0f, -0.18f, 0.50f, -0.05f},
                new float[]{0.86f, 30f, 12f, 0f, -0.18f, 0.52f, -0.05f},
                new float[]{1.00f, 0f, 0f, 0f, 0f, 0f, 0f}));
        TRACKS.put(Anim.REVELATION, new Keyframes(
                new float[]{0.00f, 0f, 0f, 0f, 0f, 0f, 0f},
                new float[]{0.30f, 15f, 0f, 0f, 0f, -0.45f, 0f},
                new float[]{0.80f, 15f, 0f, 0f, 0f, -0.45f, 0f},
                new float[]{1.00f, 0f, 0f, 0f, 0f, 0f, 0f}));
        TRACKS.put(Anim.RESURRECTION, new Keyframes(
                new float[]{0.00f, -20f, 0f, 0f, 0.10f, -0.40f, 0.10f},
                new float[]{0.50f, 28f, 10f, 0f, -0.15f, 0.45f, -0.05f},
                new float[]{0.80f, 28f, 10f, 0f, -0.15f, 0.45f, -0.05f},
                new float[]{1.00f, 0f, 0f, 0f, 0f, 0f, 0f}));
    }

    private FirstPersonPoses() {
    }

    public static void apply(AbstractClientPlayerEntity player, Hand hand, ItemStack item, MatrixStack matrices, float tickProgress) {
        if (!Config.get().firstPersonAnimations) return;
        boolean cross = item.getItem() instanceof CrossItem;
        boolean bible = item.getItem() instanceof BibleItem;
        if (!cross && !bible) return;
        ClientAnims.Playing playing = ClientAnims.get(player.getId());
        if (playing == null) return;
        // the Bible only moves while praying; the cross moves with every animation
        if (bible && playing.anim() != Anim.PRAY && playing.anim() != Anim.REVELATION) return;
        Keyframes track = TRACKS.get(playing.anim());
        if (track == null) return;
        float side = hand == Hand.OFF_HAND ? -1f : 1f;
        float t = playing.progress(System.currentTimeMillis());
        float in = Math.min(0.15f, 6f / Math.max(1, playing.ticks()));
        float w = Keyframes.envelope(t, in, in);
        float[] v = track.at(t);
        matrices.translate(v[3] * w * side, v[4] * w, v[5] * w);
        float d = (float) (Math.PI / 180.0) * w;
        matrices.multiply(new Quaternionf().rotationXYZ(v[0] * d, v[1] * d * side, v[2] * d * side));
    }
}
