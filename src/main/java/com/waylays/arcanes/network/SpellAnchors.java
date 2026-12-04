package com.waylays.arcanes.network;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.SpellEffectEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Tells the clients which entity a spell effect sticks to (an aura on its caster, a seal on its victim). The server
 * moves the effect onto that entity every tick, but its position reaches the clients late and unevenly, so the effect
 * shook and trailed behind; told what it sticks to, the client keeps it there itself, frame by frame.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class SpellAnchors {
    private SpellAnchors() {}

    /** Server: tells those who see {@code effect} what it now sticks to (or that it sticks to nothing). */
    public static void send(SpellEffectEntity effect) {
        PacketDistributor.sendToPlayersTrackingEntity(effect, effect.anchorPacket());
    }

    /** A player who starts seeing an effect learns what it sticks to. */
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof SpellEffectEntity effect && effect.getFollowedId() >= 0 && event.getEntity() instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, effect.anchorPacket());
        }
    }

    static void register(PayloadRegistrar registrar) {
        registrar.playToClient(Anchor.TYPE, Anchor.STREAM_CODEC, (anchor, context) -> com.waylays.arcanes.client.SpellAnchorsClient.anchor(anchor));
    }

    /**
     * Effect {@code effectId} sticks to entity {@code anchorId} (-1: to nothing), {@code rise} blocks plus {@code share}
     * of its height above its feet, {@code back} blocks behind it and {@code left} blocks to its left, as it faces.
     */
    public record Anchor(int effectId, int anchorId, float rise, float share, float back, float left) implements CustomPacketPayload {
        public static final Type<Anchor> TYPE = new Type<>(ArcanesOublies.id("spell_anchor"));
        public static final StreamCodec<ByteBuf, Anchor> STREAM_CODEC = StreamCodec.of((buf, a) -> {
            ByteBufCodecs.VAR_INT.encode(buf, a.effectId());
            ByteBufCodecs.VAR_INT.encode(buf, a.anchorId());
            buf.writeFloat(a.rise());
            buf.writeFloat(a.share());
            buf.writeFloat(a.back());
            buf.writeFloat(a.left());
        }, buf -> new Anchor(ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), buf.readFloat(), buf.readFloat(), buf.readFloat(),
                buf.readFloat()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
