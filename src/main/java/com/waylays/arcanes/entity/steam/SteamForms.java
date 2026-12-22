package com.waylays.arcanes.entity.steam;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/**
 * Who has an arcane prosthesis right now, on the client: marked every tick by its scene, read by what draws it on their
 * body and by what their own clicks do. Plain data, safe to touch from common code on the client's side.
 */
public final class SteamForms {
    private record Mark(int scene, long time) {}

    private static final Map<Integer, Mark> ARMS = new HashMap<>();

    private SteamForms() {}

    static void mark(int entityId, int sceneId, long gameTime) {
        ARMS.put(entityId, new Mark(sceneId, gameTime));
        if (ARMS.size() > 128) {
            ARMS.entrySet().removeIf(e -> Math.abs(gameTime - e.getValue().time) > 40);
        }
    }

    /** The scene of the arm {@code e} has, if any (folding away or not). */
    @Nullable
    public static SteamScene arm(LivingEntity e) {
        Mark m = ARMS.get(e.getId());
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
