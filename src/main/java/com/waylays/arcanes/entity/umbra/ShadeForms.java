package com.waylays.arcanes.entity.umbra;

import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/** Client: whose shadow is at work, and on whom ({@link ShadeScene}); marked each tick by the scene, asked for by what draws bodies. */
public final class ShadeForms {
    private record Mark(int scene, long time) {}

    private static final Map<Long, Mark> CASTERS = new HashMap<>(), VICTIMS = new HashMap<>();

    private ShadeForms() {}

    private static long key(int entity, ShadeScene.Kind kind) {
        return (long) entity << 8 | kind.ordinal();
    }

    static void mark(ShadeScene s, long gameTime) {
        LivingEntity caster = s.caster(), victim = s.victim();
        if (caster != null) {
            CASTERS.put(key(caster.getId(), s.getKind()), new Mark(s.getId(), gameTime));
        }
        if (victim != null) {
            VICTIMS.put(key(victim.getId(), s.getKind()), new Mark(s.getId(), gameTime));
        }
        if (CASTERS.size() + VICTIMS.size() > 128) {
            CASTERS.values().removeIf(m -> Math.abs(gameTime - m.time) > 40);
            VICTIMS.values().removeIf(m -> Math.abs(gameTime - m.time) > 40);
        }
    }

    @Nullable
    private static ShadeScene find(Map<Long, Mark> marks, LivingEntity e, ShadeScene.Kind kind) {
        Mark m = marks.get(key(e.getId(), kind));
        long since = m == null ? -1 : e.level().getGameTime() - m.time;
        return since < 0 || since > 2 || !(e.level().getEntity(m.scene) instanceof ShadeScene s) || s.isRemoved() || !s.active() ? null : s;
    }

    /** The scene of {@code kind} that {@code e} is the caster of, if any. */
    @Nullable
    public static ShadeScene of(LivingEntity e, ShadeScene.Kind kind) {
        return find(CASTERS, e, kind);
    }

    /** The scene of {@code kind} that has {@code e} in its grip, if any. */
    @Nullable
    public static ShadeScene on(LivingEntity e, ShadeScene.Kind kind) {
        return find(VICTIMS, e, kind);
    }
}
