package com.waylays.arcanes.entity.exo;

import com.waylays.arcanes.registry.ModSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * How the six legs of the exoskeleton go: each keeps its tip where it is set down till its bearer has left it behind, then steps,
 * three at most at a time, never two neighbours. Off the ground they gather; clinging, they take hold of whatever is in reach. Only
 * on clients, each for itself: it is but what is seen of it.
 */
public final class ExoGait {
    /** Where each pair stands from the hips (aside, ahead), from the front one back. */
    private static final double[][] HOME = {{1.45, 1.70}, {2.15, .05}, {1.50, -1.65}};
    private static final double WAIST = .8;

    private ExoGait() {}

    /** One leg: where its tip is and was, since when; how far it hangs free; its last blow. */
    public static final class Leg {
        private Vec3 was = Vec3.ZERO, is = Vec3.ZERO;
        public Vec3 normal = new Vec3(0, 1, 0), target = Vec3.ZERO;
        private long at = -1000;
        private int step = 4;
        private boolean set, down = true;
        public float free = 1, freeO = 1;
        public int struck = -1000;

        /** Where its tip is now: lifted off the one place, set down on the other. */
        public Vec3 place(long now, float pt) {
            float t = Mth.clamp((now - at + pt) / step, 0, 1);
            t = t * t * (3 - 2 * t);
            return was.lerp(is, t).add(normal.scale(Mth.sin(t * Mth.PI) * Math.min(.75, .15 + was.distanceTo(is) * .4)));
        }
    }

    private static BlockHitResult ray(LivingEntity e, Vec3 from, Vec3 to) {
        return e.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e));
    }

    /** What a leg meant to stand {@code out} from the hips can stand on, if anything. */
    @Nullable
    private static BlockHitResult hold(LivingEntity e, Vec3 hips, Vec3 out, double size, boolean cling) {
        Vec3 high = hips.add(0, .75 * size, 0), over = high.add(out);
        BlockHitResult way = ray(e, high, over);
        if (way.getType() != HitResult.Type.MISS) {
            // A wall before it: against that
            return way;
        }
        BlockHitResult floor = ray(e, over, over.add(0, -(cling ? 4.2 : 3.0) * size, 0));
        if (floor.getType() != HitResult.Type.MISS || !cling) {
            return floor.getType() == HitResult.Type.MISS ? null : floor;
        }
        BlockHitResult best = null;
        double least = Double.MAX_VALUE;
        Vec3 to = out.normalize();
        for (int i = 0; i < 24; i++) {
            double a = (i % 8) * Math.PI / 4, y = i / 8 - 1;
            Vec3 dir = new Vec3(Math.cos(a), y, Math.sin(a)).normalize();
            BlockHitResult hit = ray(e, hips, hips.add(dir.scale(4 * size)));
            double score = hit.getLocation().distanceTo(hips) - 1.5 * size * dir.dot(to);
            if (hit.getType() != HitResult.Type.MISS && score < least) {
                least = score;
                best = hit;
            }
        }
        return best;
    }

    /** One tick of all six; {@code aloft}: ticks since their bearer left the ground. */
    static void walk(LivingEntity e, Leg[] legs, boolean open, boolean cling, int aloft) {
        long now = e.level().getGameTime();
        double size = e.getScale();
        Vec3 hips = e.position().add(0, WAIST * size, 0), going = e.position().subtract(e.xo, e.yo, e.zo);
        float yaw = e.yBodyRot * Mth.DEG_TO_RAD;
        Vec3 ahead = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw)), right = new Vec3(-Mth.cos(yaw), 0, -Mth.sin(yaw));
        double fast = going.length();
        boolean off = !open || e.isPassenger() || !cling && aloft > 2;
        for (int i = 0; i < legs.length; i++) {
            Leg l = legs[i];
            l.freeO = l.free;
            if (off) {
                l.set = false;
                l.free = Math.min(1, l.free + .22f);
                continue;
            }
            boolean stepping = now - l.at < l.step;
            if (l.set && !stepping && !l.down) {
                l.down = true;
                e.level().playLocalSound(l.is.x, l.is.y, l.is.z, ModSounds.STEAM_CLANG.get(), SoundSource.PLAYERS, .07f + .05f * (float) Math.min(1, fast * 3), 1.5f + e.getRandom().nextFloat() * .4f, false);
            }
            if (!stepping || !l.set) {
                double[] home = HOME[i / 2];
                Vec3 out = right.scale((i % 2 == 0 ? 1 : -1) * home[0] * size).add(ahead.scale(home[1] * size)).add(going.multiply(1, cling ? 1 : 0, 1).scale(3.5));
                BlockHitResult hit = hold(e, hips, out, size, cling);
                if (hit == null) {
                    l.set = false;
                } else {
                    double gone = hit.getLocation().distanceTo(l.is);
                    boolean late = l.is.distanceTo(hips) > 3.7 * size;
                    if (!l.set || late || gone > (.42 + fast * .9) * size && !busy(legs, i, now)) {
                        l.was = l.set ? l.is : hit.getLocation();
                        l.is = hit.getLocation();
                        l.normal = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
                        l.at = now;
                        l.step = fast > .24 ? 3 : fast > .12 ? 4 : 5;
                        l.set = true;
                        l.down = false;
                    }
                }
            }
            l.free = l.set ? Math.max(0, l.free - .25f) : Math.min(1, l.free + .22f);
        }
    }

    /** Whether one of the three that must stand while {@code i} steps is itself in the air. */
    private static boolean busy(Leg[] legs, int i, long now) {
        for (int j = 0; j < legs.length; j++) {
            if (three(j) != three(i) && legs[j].set && now - legs[j].at < legs[j].step) {
                return true;
            }
        }
        return false;
    }

    private static boolean three(int i) {
        return i == 0 || i == 3 || i == 4;
    }
}
