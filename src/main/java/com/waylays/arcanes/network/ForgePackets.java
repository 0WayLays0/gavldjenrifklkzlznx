package com.waylays.arcanes.network;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.umbra.ForgeForm;
import com.waylays.arcanes.entity.umbra.ReflectScene;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** The Abyssal Forge: its caster is asked what the black mass is to be, and answers. */
public final class ForgePackets {
    private ForgePackets() {}

    /** Asks (the panel opens). */
    public record Open() implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(ArcanesOublies.id("forge_open"));
        public static final StreamCodec<ByteBuf, Open> CODEC = StreamCodec.unit(new Open());

        @Override
        public Type<Open> type() {
            return TYPE;
        }

        /** Only ever handled on a client (the payload is registered client-bound). */
        void handle() {
            com.waylays.arcanes.client.render.umbra.ForgeScreen.open();
        }
    }

    /** It is to be {@code form} (a {@link ForgeForm}'s number). */
    public record Choose(int form) implements CustomPacketPayload {
        public static final Type<Choose> TYPE = new Type<>(ArcanesOublies.id("forge_choose"));
        public static final StreamCodec<ByteBuf, Choose> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Choose::form, Choose::new);

        @Override
        public Type<Choose> type() {
            return TYPE;
        }
    }

    static void register(PayloadRegistrar registrar) {
        registrar.playToClient(Open.TYPE, Open.CODEC, (packet, context) -> packet.handle());
        registrar.playToServer(Choose.TYPE, Choose.CODEC, (packet, context) -> {
            ReflectScene mass = context.player() instanceof ServerPlayer player && player.isAlive() && !player.isSpectator() ? ReflectScene.forgeOf(player) : null;
            if (mass != null) {
                mass.shape(ForgeForm.of(packet.form));
            }
        });
    }
}
