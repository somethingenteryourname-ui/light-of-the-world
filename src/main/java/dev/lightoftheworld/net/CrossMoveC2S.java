package dev.lightoftheworld.net;

import dev.lightoftheworld.LightOfTheWorld;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** The client used a cross power: 0 = Ward (right click), 1 = Smite (R), 2 = Sanctuary (G), 3 = Judgment (H). */
public record CrossMoveC2S(int slot) implements CustomPayload {

    public static final CustomPayload.Id<CrossMoveC2S> ID = new CustomPayload.Id<>(LightOfTheWorld.id("cross_move"));

    public static final PacketCodec<RegistryByteBuf, CrossMoveC2S> CODEC =
            PacketCodec.tuple(PacketCodecs.VAR_INT, CrossMoveC2S::slot, CrossMoveC2S::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
