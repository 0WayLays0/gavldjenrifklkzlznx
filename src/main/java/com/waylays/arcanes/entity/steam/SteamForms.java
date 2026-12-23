package com.waylays.arcanes.entity.steam;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/**
 * Who has an arcane prosthesis or a harness right now, or is in the claw of one, on the client: marked every tick by its scene, read by what draws it on their
 * body and by what their own clicks do. Plain data, safe to touch from common code on the client's side.
 */
public final class SteamForms {
    private record Mark(int scene, long time) {}

    private static final Map<Integer, Mark> ARMS = new HashMap<>(), WORN = new HashMap<>(), SEIZED = new HashMap<>();

    private SteamForms() {}

    static void mark(int entityId, int sceneId, long gameTime) {
        mark(ARMS, entityId, sceneId, gameTime);
    }

    static void worn(int entityId, int sceneId, long gameTime) {
        mark(WORN, entityId, sceneId, gameTime);
    }

    static void seized(int entityId, int sceneId, long gameTime) {
        mark(SEIZED, entityId, sceneId, gameTime);
    }

    private static void mark(Map<Integer, Mark> in, int entityId, int sceneId, long gameTime) {
        in.put(entityId, new Mark(sceneId, gameTime));
        if (in.size() > 128) {
            in.entrySet().removeIf(e -> Math.abs(gameTime - e.getValue().time) > 40);
        }
    }

    /** The scene of the arm {@code e} has, if any (folding away or not). */
    @Nullable
    public static SteamScene arm(LivingEntity e) {
        return read(ARMS, e);
    }

    /** The scene of the harness on {@code e}'s back, if any (being put away or not). */
    @Nullable
    public static SteamScene harness(LivingEntity e) {
        return read(WORN, e);
    }

    /** The scene of the arm (or the harness) whose claw {@code e} is in, if any. */
    @Nullable
    public static SteamScene holding(LivingEntity e) {
        SteamScene s = read(SEIZED, e);
        return s != null && s.target() == e && s.found() >= 0 ? s : null;
    }

    @Nullable
    private static SteamScene read(Map<Integer, Mark> in, LivingEntity e) {
        Mark m = in.get(e.getId());
        if (m == null) {
            return null;
        }
        long since = e.level().getGameTime() - m.time;
        if (since < 0 || since > 3) {
            return null;
        }
        Entity scene = e.level().getEntity(m.scene);
        return scene instanceof SteamScene s && !s.isRemoved() ? s : null;
    }
}
