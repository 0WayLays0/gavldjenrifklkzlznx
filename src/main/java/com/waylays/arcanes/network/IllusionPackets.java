package com.waylays.arcanes.network;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.illusion.IllusionScene;
import com.waylays.arcanes.entity.illusion.MirageForm;
import com.waylays.arcanes.entity.illusion.PhantomCry;
import com.waylays.arcanes.registry.ModSpells;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Mirage and Phantom Sound: their caster is asked which one it is to be, and answers. */
public final class IllusionPackets {
    /** What is chosen: a mirage, or a sound. */
    public static final int MIRAGE = 0, SOUND = 1;
    /** How long an answer is waited for, in ticks. */
    private static final int WAITS = 400;

    /** What was cast, and where they aimed, till they have answered. */
    private record Asked(int what, int spellLevel, int life, Vec3 at, long until) {}

    private static final Map<UUID, Asked> WAITING = new HashMap<>();

    private IllusionPackets() {}

    /** Asks (the panel opens). */
    public record Open(int what) implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(ArcanesOublies.id("illusion_open"));
        public static final StreamCodec<ByteBuf, Open> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Open::what, Open::new);

        @Override
        public Type<Open> type() {
            return TYPE;
        }

        /** Only ever handled on a client (the payload is registered client-bound). */
        void handle() {
            com.waylays.arcanes.client.render.illusion.IllusionScreen.open(what);
        }
    }

    /** It is to be number {@code which}. */
    public record Choose(int which) implements CustomPacketPayload {
        public static final Type<Choose> TYPE = new Type<>(ArcanesOublies.id("illusion_choose"));
        public static final StreamCodec<ByteBuf, Choose> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Choose::which, Choose::new);

        @Override
        public Type<Choose> type() {
            return TYPE;
        }
    }

    /** {@code player} aimed at {@code at}, and is asked which mirage or which sound ({@code what}) is to be there. */
    public static void ask(ServerPlayer player, int what, int spellLevel, int life, Vec3 at) {
        WAITING.put(player.getUUID(), new Asked(what, spellLevel, life, at, player.level().getGameTime() + WAITS));
        PacketDistributor.sendToPlayer(player, new Open(what));
    }

    /** The answer. Returns whether one was waited for. */
    public static boolean answer(ServerPlayer player, int which) {
        Asked asked = WAITING.remove(player.getUUID());
        if (asked == null || !player.isAlive() || player.isSpectator() || player.level().getGameTime() > asked.until || player.distanceToSqr(asked.at) > 128 * 128) {
            return false;
        }
        if (asked.what == MIRAGE) {
            IllusionScene.mirage(player.level(), player, ModSpells.MIRAGE.get(), asked.spellLevel, MirageForm.of(which), asked.at, asked.life);
        } else {
            IllusionScene.sound(player.level(), player, ModSpells.PHANTOM_SOUND.get(), asked.spellLevel, PhantomCry.of(which), asked.at);
        }
        return true;
    }

    static void register(PayloadRegistrar registrar) {
        registrar.playToClient(Open.TYPE, Open.CODEC, (packet, context) -> packet.handle());
        registrar.playToServer(Choose.TYPE, Choose.CODEC, (packet, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                answer(player, packet.which);
            }
        });
    }
}
