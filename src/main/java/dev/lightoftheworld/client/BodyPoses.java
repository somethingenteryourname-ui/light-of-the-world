package dev.lightoftheworld.client;

import dev.lightoftheworld.Config;
import dev.lightoftheworld.item.Anim;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;

import java.util.EnumMap;
import java.util.Map;

/**
 * Third person body animations for prayers and cross powers, layered on top of the vanilla pose.
 * Every track holds, in radians: right arm pitch/yaw/roll, left arm pitch/yaw/roll, body yaw, right leg pitch,
 * left leg pitch, head pitch. (Arm pitch -1.57 = arm straight forward, -3.1 = straight up;
 * a negative right arm yaw / positive left arm yaw turns the arm inward.)
 * Kneeling (praying) lowers the whole body and folds the legs back.
 */
public final class BodyPoses {

    private static final Map<Anim, Keyframes> TRACKS = new EnumMap<>(Anim.class);

    static {
        //                              t      rP     rY     rR     lP     lY     lR   body   rLeg   lLeg   head
        TRACKS.put(Anim.PRAY, new Keyframes(
                new float[]{0.00f, -0.20f, 0.00f, 0f, -0.20f, 0.00f, 0f, 0f, 0f, 0f, 0.00f},
                new float[]{0.12f, -1.10f, -0.50f, 0f, -1.10f, 0.50f, 0f, 0f, 0f, 0f, 0.50f},
                new float[]{0.88f, -1.05f, -0.48f, 0f, -1.05f, 0.48f, 0f, 0f, 0f, 0f, 0.55f},
                new float[]{1.00f, -0.20f, 0.00f, 0f, -0.20f, 0.00f, 0f, 0f, 0f, 0f, 0.00f}));
        TRACKS.put(Anim.REVELATION, new Keyframes(
                new float[]{0.00f, 0.00f, 0.00f, 0f, 0.00f, 0.00f, 0f, 0f, 0f, 0f, 0.00f},
                new float[]{0.18f, -0.40f, 0.10f, 0f, -0.40f, -0.10f, 0f, 0f, 0f, 0f, 0.20f},
                new float[]{0.33f, -2.30f, 0.60f, 0f, -2.30f, -0.60f, 0f, 0f, 0.10f, 0.10f, -0.50f},
                new float[]{0.45f, -2.75f, 0.75f, 0f, -2.75f, -0.75f, 0f, 0f, 0.20f, 0.20f, -0.70f},
                new float[]{0.78f, -2.70f, 0.70f, 0f, -2.70f, -0.70f, 0f, 0f, 0.20f, 0.20f, -0.65f},
                new float[]{1.00f, 0.00f, 0.00f, 0f, 0.00f, 0.00f, 0f, 0f, 0f, 0f, 0.00f}));
        TRACKS.put(Anim.WARD, new Keyframes(
                new float[]{0.00f, -0.30f, 0.00f, 0f, -0.20f, 0.00f, 0f, 0.00f, 0.00f, 0.00f, 0f},
                new float[]{0.22f, -2.25f, -0.10f, 0f, -1.35f, 0.45f, 0f, -0.20f, -0.35f, 0.30f, -0.15f},
                new float[]{0.70f, -2.20f, -0.10f, 0f, -1.30f, 0.45f, 0f, -0.20f, -0.35f, 0.30f, -0.15f},
                new float[]{1.00f, -0.30f, 0.00f, 0f, -0.20f, 0.00f, 0f, 0.00f, 0.00f, 0.00f, 0f}));
        TRACKS.put(Anim.SMITE, new Keyframes(
                new float[]{0.00f, -0.30f, 0.00f, 0f, -0.20f, 0.00f, 0f, 0f, 0f, 0f, 0f},
                new float[]{0.18f, -1.65f, -0.05f, 0f, -0.30f, 0.10f, 0f, -0.15f, -0.25f, 0.20f, 0f},
                new float[]{0.32f, -1.60f, -0.05f, 0f, -0.30f, 0.10f, 0f, -0.15f, -0.25f, 0.20f, 0f},
                new float[]{0.42f, -2.95f, 0.05f, 0f, -0.50f, 0.20f, 0f, 0.00f, 0.00f, 0.00f, -0.30f},
                new float[]{0.75f, -2.90f, 0.05f, 0f, -0.50f, 0.20f, 0f, 0.00f, 0.00f, 0.00f, -0.30f},
                new float[]{1.00f, -0.30f, 0.00f, 0f, -0.20f, 0.00f, 0f, 0f, 0f, 0f, 0f}));
        TRACKS.put(Anim.SANCTUARY, new Keyframes(
                new float[]{0.00f, -0.30f, 0.00f, 0f, -0.20f, 0.00f, 0f, 0f, 0.00f, 0.00f, 0f},
                new float[]{0.20f, -3.00f, -0.10f, 0f, -2.90f, 0.20f, 0f, 0f, 0.00f, 0.00f, -0.30f},
                new float[]{0.32f, -0.45f, -0.25f, 0f, -0.50f, 0.35f, 0f, 0f, -0.45f, 0.35f, 0.35f},
                new float[]{0.42f, -0.45f, -0.25f, 0f, -0.50f, 0.35f, 0f, 0f, -0.45f, 0.35f, 0.35f},
                new float[]{0.58f, -1.25f, 1.05f, 0f, -1.25f, -1.05f, 0f, 0f, -0.10f, 0.10f, -0.20f},
                new float[]{0.86f, -1.25f, 1.05f, 0f, -1.25f, -1.05f, 0f, 0f, -0.10f, 0.10f, -0.20f},
                new float[]{1.00f, -0.30f, 0.00f, 0f, -0.20f, 0.00f, 0f, 0f, 0.00f, 0.00f, 0f}));
        TRACKS.put(Anim.JUDGMENT, new Keyframes(
                new float[]{0.00f, -0.30f, 0.00f, 0f, -0.20f, 0.00f, 0f, 0f, 0.00f, 0.00f, 0.00f},
                new float[]{0.14f, -2.95f, 0.00f, -0.35f, -2.95f, 0.00f, 0.35f, 0f, 0.25f, 0.25f, -0.55f},
                new float[]{0.86f, -2.95f, 0.00f, -0.40f, -2.95f, 0.00f, 0.40f, 0f, 0.25f, 0.25f, -0.60f},
                new float[]{1.00f, -0.30f, 0.00f, 0f, -0.20f, 0.00f, 0f, 0f, 0.00f, 0.00f, 0.00f}));
        TRACKS.put(Anim.RESURRECTION, new Keyframes(
                new float[]{0.00f, -0.60f, 1.20f, 0f, -0.60f, -1.20f, 0f, 0f, 0.30f, -0.30f, -0.70f},
                new float[]{0.20f, -0.50f, 1.25f, 0f, -0.50f, -1.25f, 0f, 0f, 0.20f, -0.20f, -0.70f},
                new float[]{0.50f, -2.60f, 0.60f, 0f, -2.60f, -0.60f, 0f, 0f, 0.00f, 0.00f, -0.50f},
                new float[]{0.80f, -2.60f, 0.60f, 0f, -2.60f, -0.60f, 0f, 0f, 0.00f, 0.00f, -0.50f},
                new float[]{1.00f, -0.30f, 0.00f, 0f, -0.20f, 0.00f, 0f, 0f, 0.00f, 0.00f, 0.00f}));
    }

    private BodyPoses() {
    }

    public static void apply(BipedEntityModel<?> model, BipedEntityRenderState state, int entityId) {
        if (!Config.get().bodyAnimations) return;
        ClientAnims.Playing playing = ClientAnims.get(entityId);
        if (playing == null) return;
        Keyframes track = TRACKS.get(playing.anim());
        if (track == null) return;
        float t = playing.progress(System.currentTimeMillis());
        float in = Math.min(0.15f, 6f / Math.max(1, playing.ticks()));
        float w = Keyframes.envelope(t, in, in);
        float[] v = track.at(t);
        if (playing.anim() == Anim.PRAY) {
            // breathing while you pray
            float b = (float) Math.sin(System.currentTimeMillis() / 600.0) * 0.03f;
            v[0] += b;
            v[3] += b;
        }
        pose(model, v, w);
        float kneel = ClientAnims.kneel(entityId);
        if (kneel > 0) kneel(model, kneel);
    }

    /** Lower the whole body and fold the legs back, so the player kneels on the ground. */
    private static void kneel(BipedEntityModel<?> m, float k) {
        float drop = 7.5f * k;
        m.head.originY += drop;
        m.body.originY += drop;
        m.rightArm.originY += drop;
        m.leftArm.originY += drop;
        m.rightLeg.originY += drop;
        m.leftLeg.originY += drop;
        m.rightLeg.pitch = Keyframes.lerp(m.rightLeg.pitch, 1.30f, k);
        m.leftLeg.pitch = Keyframes.lerp(m.leftLeg.pitch, 1.30f, k);
        m.rightLeg.yaw = Keyframes.lerp(m.rightLeg.yaw, 0.05f, k);
        m.leftLeg.yaw = Keyframes.lerp(m.leftLeg.yaw, -0.05f, k);
        // the body leans forward a little, as if bowing
        m.body.pitch = Keyframes.lerp(m.body.pitch, 0.12f, k);
    }

    private static void pose(BipedEntityModel<?> m, float[] v, float w) {
        blend(m.rightArm, v[0], v[1], v[2], w);
        blend(m.leftArm, v[3], v[4], v[5], w);
        float bodyYaw = Keyframes.lerp(m.body.yaw, v[6], w);
        m.body.yaw = bodyYaw;
        // arms follow the turning body (same math vanilla uses for its swing)
        float sin = (float) Math.sin(bodyYaw), cos = (float) Math.cos(bodyYaw);
        m.rightArm.originZ = sin * 5.0f;
        m.rightArm.originX = -cos * 5.0f;
        m.leftArm.originZ = -sin * 5.0f;
        m.leftArm.originX = cos * 5.0f;
        m.rightArm.yaw += bodyYaw * w;
        m.leftArm.yaw += bodyYaw * w;
        m.rightLeg.pitch = Keyframes.lerp(m.rightLeg.pitch, v[7], w);
        m.leftLeg.pitch = Keyframes.lerp(m.leftLeg.pitch, v[8], w);
        m.head.pitch = Keyframes.lerp(m.head.pitch, v[9], w);
    }

    private static void blend(ModelPart part, float pitch, float yaw, float roll, float w) {
        part.pitch = Keyframes.lerp(part.pitch, pitch, w);
        part.yaw = Keyframes.lerp(part.yaw, yaw, w);
        part.roll = Keyframes.lerp(part.roll, roll, w);
    }
}
