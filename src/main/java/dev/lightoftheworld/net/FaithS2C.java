package dev.lightoftheworld.net;

import dev.lightoftheworld.LightOfTheWorld;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/**
 * Your faith, sent to you: {@code points}, {@code flags} (1 = can pray, 2 = read the Bible in a church,
 * 4 = prayed recently, 8 = slept after praying once) and the seconds left on each prayer's cooldown ("12,0,0,...").
 */
public record FaithS2C(int points, int flags, String cooldowns) implements CustomPayload {

    public static final CustomPayload.Id<FaithS2C> ID = new CustomPayload.Id<>(LightOfTheWorld.id("faith"));

    public static final PacketCodec<RegistryByteBuf, FaithS2C> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, FaithS2C::points, PacketCodecs.VAR_INT, FaithS2C::flags,
            PacketCodecs.STRING, FaithS2C::cooldowns, FaithS2C::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
