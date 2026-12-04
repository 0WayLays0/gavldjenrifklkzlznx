package com.waylays.arcanes.network;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * The spells' particles, sent once per tick. Vanilla sends one packet per burst and per player, and a spell's ring
 * of light is dozens of bursts: on a server they arrived in fits and starts, and to every player of the world. Here
 * the bursts of a tick are gathered and each player gets them in a single packet, only those within reach of them;
 * the client spawns them exactly as vanilla does with its particle packet.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class SpellParticles {
    /** How far from a player a burst is sent to them, unless the caller asks for more. */
    public static final double RANGE = 64;
    /** The most bursts in one packet; a busier tick is sent in several. */
    private static final int MAX_PER_PACKET = 2048;

    /** One burst: as ServerLevel#sendParticles takes it. */
    public record Burst(ParticleOptions particle, double x, double y, double z, int count, float dx, float dy, float dz, float speed) {}

    private record Pending(Burst burst, double rangeSqr) {}

    /** The bursts of the tick so far, by level (server thread only). */
    private static final Map<ServerLevel, List<Pending>> PENDING = new IdentityHashMap<>();

    private SpellParticles() {}

    /** Server: queues a burst for the players within {@code range} blocks of it, sent at the end of the tick. */
    public static void queue(ServerLevel level, ParticleOptions particle, double x, double y, double z, int count,
                             double dx, double dy, double dz, double speed, double range) {
        if (level.players().isEmpty()) {
            return;
        }
        PENDING.computeIfAbsent(level, l -> new ArrayList<>())
                .add(new Pending(new Burst(particle, x, y, z, count, (float) dx, (float) dy, (float) dz, (float) speed), range * range));
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) {
            return;
        }
        for (Map.Entry<ServerLevel, List<Pending>> entry : PENDING.entrySet()) {
            List<Pending> pending = entry.getValue();
            for (ServerPlayer player : entry.getKey().players()) {
                List<Burst> seen = new ArrayList<>();
                for (Pending p : pending) {
                    if (player.distanceToSqr(p.burst.x, p.burst.y, p.burst.z) <= p.rangeSqr) {
                        seen.add(p.burst);
                        if (seen.size() == MAX_PER_PACKET) {
                            PacketDistributor.sendToPlayer(player, new Batch(seen));
                            seen = new ArrayList<>();
                        }
                    }
                }
                if (!seen.isEmpty()) {
                    PacketDistributor.sendToPlayer(player, new Batch(seen));
                }
            }
        }
        PENDING.clear();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        PENDING.clear();
    }

    static void register(PayloadRegistrar registrar) {
        registrar.playToClient(Batch.TYPE, Batch.STREAM_CODEC, (batch, context) -> com.waylays.arcanes.client.SpellParticlesClient.spawn(batch));
    }

    /** A tick's bursts for one player. Each kind of particle is written once and the bursts name it by its index. */
    public record Batch(List<Burst> bursts) implements CustomPacketPayload {
        public static final Type<Batch> TYPE = new Type<>(ArcanesOublies.id("spell_particles"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Batch> STREAM_CODEC = StreamCodec.of(Batch::write, Batch::read);

        private static void write(RegistryFriendlyByteBuf buf, Batch batch) {
            Map<ParticleOptions, Integer> index = new IdentityHashMap<>();
            List<ParticleOptions> kinds = new ArrayList<>();
            for (Burst b : batch.bursts) {
                if (!index.containsKey(b.particle)) {
                    index.put(b.particle, kinds.size());
                    kinds.add(b.particle);
                }
            }
            buf.writeVarInt(kinds.size());
            for (ParticleOptions kind : kinds) {
                ParticleTypes.STREAM_CODEC.encode(buf, kind);
            }
            buf.writeVarInt(batch.bursts.size());
            for (Burst b : batch.bursts) {
                buf.writeVarInt(index.get(b.particle));
                buf.writeDouble(b.x);
                buf.writeDouble(b.y);
                buf.writeDouble(b.z);
                buf.writeVarInt(b.count);
                buf.writeFloat(b.dx);
                buf.writeFloat(b.dy);
                buf.writeFloat(b.dz);
                buf.writeFloat(b.speed);
            }
        }

        private static Batch read(RegistryFriendlyByteBuf buf) {
            int kindCount = buf.readVarInt();
            List<ParticleOptions> kinds = new ArrayList<>(kindCount);
            for (int i = 0; i < kindCount; i++) {
                kinds.add(ParticleTypes.STREAM_CODEC.decode(buf));
            }
            int size = buf.readVarInt();
            List<Burst> bursts = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                ParticleOptions particle = kinds.get(buf.readVarInt());
                bursts.add(new Burst(particle, buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readVarInt(),
                        buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat()));
            }
            return new Batch(bursts);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
