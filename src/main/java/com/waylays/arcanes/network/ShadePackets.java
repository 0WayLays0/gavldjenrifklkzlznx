package com.waylays.arcanes.network;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.umbra.ShadeScene;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** What the click of one who is a shadow does: strike with the hand of the body they are in, or get up out of the ground. */
public final class ShadePackets {
    private ShadePackets() {}

    public record Click(int what) implements CustomPacketPayload {
        public static final int STRIKE = 0, RISE = 1;
        public static final Type<Click> TYPE = new Type<>(ArcanesOublies.id("shade_click"));
        public static final StreamCodec<ByteBuf, Click> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Click::what, Click::new);

        @Override
        public Type<Click> type() {
            return TYPE;
        }
    }

    static void register(PayloadRegistrar registrar) {
        registrar.playToServer(Click.TYPE, Click.CODEC, (packet, context) -> {
            if (!(context.player() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) {
                return;
            }
            ShadeScene s = ShadeScene.of(player, packet.what == Click.STRIKE ? ShadeScene.Kind.POSSESS : ShadeScene.Kind.POOL);
            if (s != null) {
                if (packet.what == Click.STRIKE) {
                    s.strike(player);
                } else {
                    s.rise(player);
                }
            }
        });
    }
}
