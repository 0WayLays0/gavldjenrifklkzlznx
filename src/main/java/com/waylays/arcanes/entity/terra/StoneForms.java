package com.waylays.arcanes.entity.terra;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/**
 * Who wears stone right now, on the client: marked every tick by the scene at work on them (Granite Bastion, Colossus
 * Stride), read by what draws it on their body (client/render/terra/StoneArmorLayer). Plain data, safe to touch from common
 * code on the client's side.
 */
public final class StoneForms {
    private record Mark(int scene, long time) {}

    private static final Map<Long, Mark> MARKS = new HashMap<>();

    private StoneForms() {}

    private static long key(int entity, TerraScene.Kind kind) {
        return (long) entity << 8 | kind.ordinal();
    }

    public static void mark(int entityId, TerraScene.Kind kind, int sceneId, long gameTime) {
        MARKS.put(key(entityId, kind), new Mark(sceneId, gameTime));
        if (MARKS.size() > 256) {
            MARKS.entrySet().removeIf(e -> Math.abs(gameTime - e.getValue().time) > 40);
        }
    }

    /** The scene of {@code kind} at work on {@code e}'s body, if any. */
    @Nullable
    public static TerraScene of(LivingEntity e, TerraScene.Kind kind) {
        Mark m = MARKS.get(key(e.getId(), kind));
        if (m == null) {
            return null;
        }
        long since = e.level().getGameTime() - m.time;
        if (since < 0 || since > 2) {
            return null;
        }
        Entity scene = e.level().getEntity(m.scene);
        return scene instanceof TerraScene s && !s.isRemoved() ? s : null;
    }
}
