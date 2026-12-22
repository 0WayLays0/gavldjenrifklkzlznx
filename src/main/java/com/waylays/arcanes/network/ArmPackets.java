package com.waylays.arcanes.network;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.steam.ArmForm;
import com.waylays.arcanes.entity.steam.SteamScene;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import javax.annotation.Nullable;

/** What a player does with their arcane prosthesis: its hand turned into something else, chosen on its panel, and used. */
public final class ArmPackets {
    private ArmPackets() {}

    /** Turn the hand into {@code form} (an {@link ArmForm}'s number). */
    public record Choose(int form) implements CustomPacketPayload {
        public static final Type<Choose> TYPE = new Type<>(ArcanesOublies.id("arm_choose"));
        public static final StreamCodec<ByteBuf, Choose> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Choose::form, Choose::new);

        @Override
        public Type<Choose> type() {
            return TYPE;
        }
    }

    /** Use it, where they look. */
    public record Act() implements CustomPacketPayload {
        public static final Type<Act> TYPE = new Type<>(ArcanesOublies.id("arm_act"));
        public static final StreamCodec<ByteBuf, Act> CODEC = StreamCodec.unit(new Act());

        @Override
        public Type<Act> type() {
            return TYPE;
        }
    }

    static void register(PayloadRegistrar registrar) {
        registrar.playToServer(Choose.TYPE, Choose.CODEC, (packet, context) -> {
            SteamScene arm = arm(context);
            if (arm != null) {
                arm.turnInto(ArmForm.of(packet.form));
            }
        });
        registrar.playToServer(Act.TYPE, Act.CODEC, (packet, context) -> {
            SteamScene arm = arm(context);
            if (arm != null && context.player().getMainHandItem().isEmpty()) {
                arm.act();
            }
        });
    }

    @Nullable
    private static SteamScene arm(IPayloadContext context) {
        return context.player() instanceof ServerPlayer player && player.isAlive() && !player.isSpectator() ? SteamScene.armOf(player) : null;
    }
}
