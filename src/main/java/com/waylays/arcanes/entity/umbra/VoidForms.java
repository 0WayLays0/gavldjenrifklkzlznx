package com.waylays.arcanes.entity.umbra;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/**
 * Whose body the void has taken right now, on the client: marked every tick by the scene at work on them (Erasure
 * on its victim). Their body is then drawn black, or as a shadow on the ground (client/render/umbra). Plain data, safe to touch from common code on the client's side.
 */
public final class VoidForms {
    private record Mark(int scene, long time) {}

    private static final Map<Integer, Mark> MARKS = new HashMap<>();

    private VoidForms() {}

    public static void mark(int entityId, int sceneId, long gameTime) {
        MARKS.put(entityId, new Mark(sceneId, gameTime));
        if (MARKS.size() > 256) {
            MARKS.entrySet().removeIf(e -> gameTime - e.getValue().time > 40);
        }
    }

    /** Those wholly black for now, as their doubles are (Thousand Faces), and when that was last said. */
    private static final Map<Integer, Long> SHADES = new HashMap<>();

    public static void shade(int entityId, long gameTime) {
        SHADES.put(entityId, gameTime);
        if (SHADES.size() > 128) {
            SHADES.values().removeIf(t -> gameTime - t > 40);
        }
    }

    /** Whether {@code e} goes as black as their doubles. */
    public static boolean shaded(LivingEntity e) {
        Long at = SHADES.get(e.getId());
        long since = at == null ? -1 : e.level().getGameTime() - at;
        return since >= 0 && since <= 2;
    }

    /** The scene at work on {@code e}'s body, if any. */
    @Nullable
    public static UmbraScene of(LivingEntity e) {
        Mark m = MARKS.get(e.getId());
        if (m == null) {
            return null;
        }
        long since = e.level().getGameTime() - m.time;
        if (since < 0 || since > 2) {
            return null;
        }
        Entity scene = e.level().getEntity(m.scene);
        return scene instanceof UmbraScene s && !s.isRemoved() ? s : null;
    }
}
