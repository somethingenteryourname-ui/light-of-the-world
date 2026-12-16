package dev.lightoftheworld.net;

import dev.lightoftheworld.LightOfTheWorld;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** A cross power's cooldown started: {@code ticks} left out of {@code total}. */
public record CooldownS2C(int slot, int ticks, int total) implements CustomPayload {

    public static final CustomPayload.Id<CooldownS2C> ID = new CustomPayload.Id<>(LightOfTheWorld.id("cooldown"));

    public static final PacketCodec<RegistryByteBuf, CooldownS2C> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, CooldownS2C::slot, PacketCodecs.VAR_INT, CooldownS2C::ticks,
            PacketCodecs.VAR_INT, CooldownS2C::total, CooldownS2C::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
