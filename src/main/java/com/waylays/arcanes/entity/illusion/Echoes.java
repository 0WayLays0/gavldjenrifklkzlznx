package com.waylays.arcanes.entity.illusion;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** What each player did these last seconds: what an Echo shows again. */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class Echoes {
    /** How far back it goes, in ticks. */
    public static final int KEPT = 60;

    /** One tick of someone: where, which way, how. {@code swing}: their arm went. */
    public record Frame(Vec3 at, float yaw, float head, float pitch, boolean crouching, boolean sprinting, boolean swing) {}

    private static final Map<UUID, Deque<Frame>> PAST = new HashMap<>();

    private Echoes() {}

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer && player.isAlive() && !player.isSpectator()) {
            record(player);
        }
    }

    /** Keeps what {@code e} does this very tick. */
    public static void record(LivingEntity e) {
        Deque<Frame> past = PAST.computeIfAbsent(e.getUUID(), id -> new ArrayDeque<>());
        // Brought elsewhere all at once, what came before is of another place
        if (!past.isEmpty() && past.getLast().at.distanceToSqr(e.position()) > 64) {
            past.clear();
        }
        past.addLast(new Frame(e.position(), e.yBodyRot, e.getYHeadRot(), e.getXRot(), e.isCrouching(), e.isSprinting(), e.swinging && e.swingTime <= 0));
        while (past.size() > KEPT) {
            past.removeFirst();
        }
    }

    /** What {@code e} did, oldest first. */
    public static List<Frame> of(LivingEntity e) {
        Deque<Frame> past = PAST.get(e.getUUID());
        return past == null ? List.of() : new ArrayList<>(past);
    }

    @SubscribeEvent
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        PAST.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onElsewhere(PlayerEvent.PlayerChangedDimensionEvent event) {
        PAST.remove(event.getEntity().getUUID());
    }
}
