package com.waylays.arcanes.entity.illusion;

import com.waylays.arcanes.entity.illusion.IllusionScene.Kind;
import net.minecraft.world.entity.Entity;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/**
 * Who is under which illusion right now: marked every tick by its scene, on either side (each side keeps its own), and
 * read by what draws them, by what the creatures see, by what sounds they make. Plain data, safe from common code.
 */
public final class IllusionForms {
    private record Mark(int scene, long time) {}

    private static final Map<Long, Mark> SERVER = new HashMap<>(), CLIENT = new HashMap<>();

    private IllusionForms() {}

    private static Map<Long, Mark> side(Entity e) {
        return e.level().isClientSide ? CLIENT : SERVER;
    }

    private static long key(int id, Kind kind) {
        return (long) kind.ordinal() << 32 | id & 0xFFFFFFFFL;
    }

    /** {@code e} is under {@code scene}. */
    static void mark(Entity e, IllusionScene scene) {
        Map<Long, Mark> all = side(e);
        long now = e.level().getGameTime();
        all.put(key(e.getId(), scene.getKind()), new Mark(scene.getId(), now));
        if (all.size() > 256) {
            all.entrySet().removeIf(m -> Math.abs(now - m.getValue().time) > 40);
        }
    }

    /** Whether no one at all is under any of them (asked at every sound, at every creature drawn). */
    public static boolean none(boolean client) {
        return (client ? CLIENT : SERVER).isEmpty();
    }

    /** The scene {@code e} is under, of this kind, if any. */
    @Nullable
    public static IllusionScene of(@Nullable Entity e, Kind kind) {
        if (e == null) {
            return null;
        }
        Map<Long, Mark> all = side(e);
        if (all.isEmpty()) {
            return null;
        }
        Mark m = all.get(key(e.getId(), kind));
        if (m == null) {
            return null;
        }
        long since = e.level().getGameTime() - m.time;
        if (since < 0 || since > 3) {
            all.remove(key(e.getId(), kind));
            return null;
        }
        return e.level().getEntity(m.scene) instanceof IllusionScene s && !s.isRemoved() && !s.ending() ? s : null;
    }

    /** Whether {@code viewer} cannot perceive {@code other}: they have vanished, or are in the viewer's blind spot. */
    public static boolean unseen(Entity viewer, Entity other) {
        if (viewer == other || none(viewer.level().isClientSide)) {
            return false;
        }
        IllusionScene blind = of(viewer, Kind.BLIND);
        return of(other, Kind.VEIL) != null || blind != null && blind.casterId() == other.getId();
    }
}
