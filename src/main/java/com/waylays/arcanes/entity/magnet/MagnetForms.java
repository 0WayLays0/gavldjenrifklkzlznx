package com.waylays.arcanes.entity.magnet;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/** Client: whose body has the plates of Iron Assembly on it, marked by its scene as it ticks. */
public final class MagnetForms {
    private record Mark(int scene, long time) {}

    private static final Map<Integer, Mark> MARKS = new HashMap<>();

    private MagnetForms() {}

    public static void mark(int entityId, int sceneId, long gameTime) {
        MARKS.put(entityId, new Mark(sceneId, gameTime));
        if (MARKS.size() > 256) {
            MARKS.entrySet().removeIf(e -> Math.abs(gameTime - e.getValue().time) > 40);
        }
    }

    /** The plates on {@code e}'s body, if any. */
    @Nullable
    public static MagnetScene armor(LivingEntity e) {
        Mark m = MARKS.get(e.getId());
        if (m == null) {
            return null;
        }
        long since = e.level().getGameTime() - m.time;
        if (since < 0 || since > 2) {
            return null;
        }
        Entity scene = e.level().getEntity(m.scene);
        return scene instanceof MagnetScene s && !s.isRemoved() && s.getKind() == MagnetScene.Kind.ARMOR ? s : null;
    }
}
