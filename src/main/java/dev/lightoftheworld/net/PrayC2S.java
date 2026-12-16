package dev.lightoftheworld.net;

import dev.lightoftheworld.LightOfTheWorld;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** The client wants to pray: a prayer's index, or -1 for a quiet prayer (before you can pray for things). */
public record PrayC2S(int prayer) implements CustomPayload {

    public static final CustomPayload.Id<PrayC2S> ID = new CustomPayload.Id<>(LightOfTheWorld.id("pray"));

    public static final PacketCodec<RegistryByteBuf, PrayC2S> CODEC =
            PacketCodec.tuple(PacketCodecs.VAR_INT, PrayC2S::prayer, PrayC2S::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
