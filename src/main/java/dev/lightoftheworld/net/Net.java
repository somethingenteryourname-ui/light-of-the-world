package dev.lightoftheworld.net;

import dev.lightoftheworld.cross.CrossPowers;
import dev.lightoftheworld.faith.Faith;
import dev.lightoftheworld.faith.Prayers;
import dev.lightoftheworld.item.Anim;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

public final class Net {

    private Net() {
    }

    /** Payload types must be registered on both client and server. */
    public static void initCommon() {
        PayloadTypeRegistry.playC2S().register(PrayC2S.ID, PrayC2S.CODEC);
        PayloadTypeRegistry.playC2S().register(CrossMoveC2S.ID, CrossMoveC2S.CODEC);
        PayloadTypeRegistry.playC2S().register(ReadBibleC2S.ID, ReadBibleC2S.CODEC);
        PayloadTypeRegistry.playS2C().register(AnimS2C.ID, AnimS2C.CODEC);
        PayloadTypeRegistry.playS2C().register(ShakeS2C.ID, ShakeS2C.CODEC);
        PayloadTypeRegistry.playS2C().register(CooldownS2C.ID, CooldownS2C.CODEC);
        PayloadTypeRegistry.playS2C().register(FaithS2C.ID, FaithS2C.CODEC);
    }

    public static void initServerReceivers() {
        ServerPlayNetworking.registerGlobalReceiver(PrayC2S.ID, (payload, context) -> Prayers.request(context.player(), payload.prayer()));
        ServerPlayNetworking.registerGlobalReceiver(CrossMoveC2S.ID, (payload, context) -> CrossPowers.use(context.player(), payload.slot()));
        ServerPlayNetworking.registerGlobalReceiver(ReadBibleC2S.ID, (payload, context) -> Faith.onRead(context.player(), payload.spreads()));
    }

    /** Camera shake for everyone near a big moment. */
    public static void shake(ServerWorld w, Vec3d at, float strength, double radius) {
        for (ServerPlayerEntity p : w.getPlayers()) {
            double d = p.getEntityPos().distanceTo(at);
            if (d > radius) continue;
            float s = (float) (strength * (1.0 - d / radius * 0.7));
            if (s < 0.15f) continue;
            if (ServerPlayNetworking.canSend(p, ShakeS2C.ID)) {
                ServerPlayNetworking.send(p, new ShakeS2C(s, (int) (8 + strength * 5), 0f));
            }
        }
    }

    /** Camera shake / kick for one player only. */
    public static void kick(ServerPlayerEntity p, float shake, int ticks, float pitch) {
        if (ServerPlayNetworking.canSend(p, ShakeS2C.ID)) ServerPlayNetworking.send(p, new ShakeS2C(shake, ticks, pitch));
    }

    public static void cooldown(ServerPlayerEntity p, int slot, int ticks, int total) {
        if (ServerPlayNetworking.canSend(p, CooldownS2C.ID)) ServerPlayNetworking.send(p, new CooldownS2C(slot, ticks, total));
    }

    /** Plays a body animation on everyone's screen (including the player's own first person view). */
    public static void anim(ServerWorld w, ServerPlayerEntity who, Anim anim, int ticks) {
        AnimS2C packet = new AnimS2C(who.getId(), anim.ordinal(), ticks);
        for (ServerPlayerEntity pl : w.getPlayers()) {
            if (pl != who && pl.getEntityPos().squaredDistanceTo(who.getEntityPos()) > 128 * 128) continue;
            if (ServerPlayNetworking.canSend(pl, AnimS2C.ID)) ServerPlayNetworking.send(pl, packet);
        }
    }

    public static void anim(ServerWorld w, ServerPlayerEntity who, Anim anim) {
        anim(w, who, anim, anim.ticks);
    }
}
