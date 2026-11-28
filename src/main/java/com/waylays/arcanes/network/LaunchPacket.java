package com.waylays.arcanes.network;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.GaleDashClient;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to client: the player is launched (Ring Ascent) with this speed ({@code x y z}, blocks a tick). A player's own
 * game moves them, so it is the one that sets the speed; the game's own physics carry them on from there.
 */
public record LaunchPacket(float x, float y, float z) implements CustomPacketPayload {
    public static final Type<LaunchPacket> TYPE = new Type<>(ArcanesOublies.id("launch"));
    public static final StreamCodec<ByteBuf, LaunchPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, LaunchPacket::x,
            ByteBufCodecs.FLOAT, LaunchPacket::y,
            ByteBufCodecs.FLOAT, LaunchPacket::z,
            LaunchPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Only ever handled on a client (the payload is registered client-bound). */
    public void handle(IPayloadContext context) {
        GaleDashClient.launch(this);
    }
}
