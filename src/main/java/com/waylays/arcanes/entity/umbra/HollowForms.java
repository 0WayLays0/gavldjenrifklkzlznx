package com.waylays.arcanes.entity.umbra;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/**
 * Who is hollow right now, on the client: marked every tick by the scene at work on them (Void Incarnate, Nowhere), read by
 * what draws their body, or does not (client/render/umbra). Plain data, safe to touch from common code on the client's side.
 */
public final class HollowForms {
    private record Mark(int scene, long time) {}

    private static final Map<Long, Mark> MARKS = new HashMap<>();

    private HollowForms() {}

    private static long key(int entity, HollowScene.Kind kind) {
        return (long) entity << 8 | kind.ordinal();
    }

    public static void mark(int entityId, HollowScene.Kind kind, int sceneId, long gameTime) {
        MARKS.put(key(entityId, kind), new Mark(sceneId, gameTime));
        if (MARKS.size() > 128) {
            MARKS.values().removeIf(m -> Math.abs(gameTime - m.time) > 40);
        }
    }

    /** The scene of {@code kind} at work on {@code e}, if any. */
    @Nullable
    public static HollowScene of(LivingEntity e, HollowScene.Kind kind) {
        Mark m = MARKS.get(key(e.getId(), kind));
        if (m == null) {
            return null;
        }
        long since = e.level().getGameTime() - m.time;
        if (since < 0 || since > 2) {
            return null;
        }
        Entity scene = e.level().getEntity(m.scene);
        return scene instanceof HollowScene s && !s.isRemoved() ? s : null;
    }
}
