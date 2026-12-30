package com.waylays.arcanes.rp.horror;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Something divine is near (/arcanes créaturedivine): for a time, whoever stands within so many blocks of a place sees the sky
 * shut under wheeling clouds, the sun gone at once, fog all round, black bands closing on their sight, and hears the Requiem
 * (rp/horror/client/DivineSky). Whoever comes in later has it for the time that is left; whoever goes out leaves it behind.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class DivineOmen {
    /** By default: how long (seconds), how far round (blocks), how far one still sees in it (blocks). */
    public static final int SECONDS = 60, DISTANCE = 100, SIGHT = 40;
    /** The word for it among the effects a victim's screen is sent, and for its end. */
    public static final String KIND = "divine", END = "divinefin";
    /** How often it is looked at who is in it (ticks). */
    private static final int EVERY = 10;

    /** One of them: where, how far round, until when (server ticks), how far one sees in it, who is in it now. */
    private static final class Omen {
        final ResourceKey<Level> level;
        final Vec3 at;
        final double distance;
        final int until, sight;
        final Set<UUID> inside = new HashSet<>();

        Omen(ResourceKey<Level> level, Vec3 at, double distance, int until, int sight) {
            this.level = level;
            this.at = at;
            this.distance = distance;
            this.until = until;
            this.sight = sight;
        }

        boolean over(ResourceKey<Level> where, Vec3 pos) {
            return where == level && pos.distanceToSqr(at) <= distance * distance;
        }
    }

    private static final List<Omen> OMENS = new ArrayList<>();

    private DivineOmen() {}

    /** Begins one round {@code at}; an earlier one that reached this place ends. How many players it falls on at once. */
    public static int begin(ServerLevel level, Vec3 at, int seconds, double distance, int sight) {
        MinecraftServer server = level.getServer();
        end(server, level, at);
        Omen o = new Omen(level.dimension(), at, distance, server.getTickCount() + seconds * 20, sight);
        OMENS.add(o);
        look(server, o);
        return o.inside.size();
    }

    /** Ends those that reach {@code at}: how many. */
    public static int end(MinecraftServer server, ServerLevel level, Vec3 at) {
        int n = 0;
        for (Iterator<Omen> it = OMENS.iterator(); it.hasNext(); ) {
            Omen o = it.next();
            if (o.over(level.dimension(), at)) {
                release(server, o);
                it.remove();
                n++;
            }
        }
        return n;
    }

    /** Whether one is over {@code pos}. */
    public static boolean over(Level level, Vec3 pos) {
        return OMENS.stream().anyMatch(o -> o.over(level.dimension(), pos));
    }

    private static void release(MinecraftServer server, Omen o) {
        for (UUID id : o.inside) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) {
                PacketDistributor.sendToPlayer(p, new HorrorNet.Effect(END, 0, "", 0, 0, 0));
            }
        }
        o.inside.clear();
    }

    /** Who has come in, who has gone out. */
    private static void look(MinecraftServer server, Omen o) {
        o.inside.removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            boolean in = o.over(p.level().dimension(), p.position());
            if (in && o.inside.add(p.getUUID())) {
                PacketDistributor.sendToPlayer(p, new HorrorNet.Effect(KIND, o.until - server.getTickCount(), Integer.toString(o.sight), o.at.x, o.at.y, o.at.z));
            } else if (!in && o.inside.remove(p.getUUID())) {
                PacketDistributor.sendToPlayer(p, new HorrorNet.Effect(END, 0, "", 0, 0, 0));
            }
        }
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        if (OMENS.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        int now = server.getTickCount();
        for (Iterator<Omen> it = OMENS.iterator(); it.hasNext(); ) {
            Omen o = it.next();
            if (now >= o.until) {
                // (each screen knows its own end)
                it.remove();
            } else if (now % EVERY == 0) {
                look(server, o);
            }
        }
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        OMENS.clear();
    }
}
