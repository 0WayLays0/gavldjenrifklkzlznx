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

/**
 * What a player does with their arcane prosthesis (its hand turned into something else, chosen on its panel, and used), with
 * the arms of their harness, and against another's: the keys that open its claw.
 */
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

    /** The harness told to push, to seize (or let go), to carry its bearer (or set them down). */
    public record Command(int what) implements CustomPacketPayload {
        public static final int PUSH = 0, SEIZE = 1, LIFT = 2;
        public static final Type<Command> TYPE = new Type<>(ArcanesOublies.id("harness_command"));
        public static final StreamCodec<ByteBuf, Command> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Command::what, Command::new);

        @Override
        public Type<Command> type() {
            return TYPE;
        }
    }

    /** In another's claw: a movement key pressed (0 ahead, 1 left, 2 back, 3 right). */
    public record Struggle(int key) implements CustomPacketPayload {
        public static final Type<Struggle> TYPE = new Type<>(ArcanesOublies.id("arm_struggle"));
        public static final StreamCodec<ByteBuf, Struggle> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Struggle::key, Struggle::new);

        @Override
        public Type<Struggle> type() {
            return TYPE;
        }
    }

    static void register(PayloadRegistrar registrar) {
        registrar.playToServer(Struggle.TYPE, Struggle.CODEC, (packet, context) -> {
            if (context.player() instanceof ServerPlayer player && player.isAlive()) {
                SteamScene arm = SteamScene.holding(player);
                if (arm != null) {
                    arm.struggle(player, packet.key);
                }
            }
        });
        registrar.playToServer(Command.TYPE, Command.CODEC, (packet, context) -> {
            SteamScene harness = context.player() instanceof ServerPlayer player && player.isAlive() && !player.isSpectator() ? SteamScene.harnessOf(player) : null;
            if (harness != null) {
                switch (packet.what) {
                    case Command.PUSH -> harness.push();
                    case Command.SEIZE -> harness.grab();
                    case Command.LIFT -> harness.lift();
                    default -> {
                    }
                }
            }
        });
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
