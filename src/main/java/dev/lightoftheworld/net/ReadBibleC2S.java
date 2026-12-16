package dev.lightoftheworld.net;

import dev.lightoftheworld.LightOfTheWorld;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** The client is reading the Bible and has turned through {@code spreads} different double pages. */
public record ReadBibleC2S(int spreads) implements CustomPayload {

    public static final CustomPayload.Id<ReadBibleC2S> ID = new CustomPayload.Id<>(LightOfTheWorld.id("read_bible"));

    public static final PacketCodec<RegistryByteBuf, ReadBibleC2S> CODEC =
            PacketCodec.tuple(PacketCodecs.VAR_INT, ReadBibleC2S::spreads, ReadBibleC2S::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
