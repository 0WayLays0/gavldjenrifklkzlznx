package com.waylays.arcanes.entity.steam;

import com.waylays.arcanes.registry.ModSounds;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Gearwright's Harness carrying its bearer: held off the ground, they go where they look, over it, up a wall, from one wall
 * to the next, as long as one of the arms has something to hold on to; with nothing in reach they fall, till there is.
 * {@link #velocity} is worked out where the body is moved from (a player's own client, the server for the rest); the feet
 * ({@link #walk}) only on clients, each for itself: they are but what is seen of it.
 */
public final class Stilts {
    /** How far an arm can hold on from; how high it keeps them off the ground; how fast it takes them. */
    public static final double REACH = 8, HEIGHT = 2.6, SPEED = .42;
    /** How long a foot takes to be set down elsewhere. */
    public static final float STEP = 5;
    private static final Vec3[] AROUND = around();

    private Stilts() {}

    private static Vec3[] around() {
        Vec3[] out = new Vec3[21];
        int n = 0;
        out[n++] = new Vec3(0, -1, 0);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            out[n++] = new Vec3(Math.cos(a), 0, Math.sin(a));
            out[n++] = new Vec3(Math.cos(a), -1, Math.sin(a)).normalize();
        }
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2;
            out[n++] = new Vec3(Math.cos(a), 1, Math.sin(a)).normalize();
        }
        return out;
    }

    private static BlockHitResult ray(LivingEntity e, Vec3 from, Vec3 way, double far) {
        return e.level().clip(new ClipContext(from, from.add(way.scale(far)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e));
    }

    private static Vec3 heart(LivingEntity e) {
        return e.position().add(0, e.getBbHeight() * .6, 0);
    }

    /**
     * How {@code e}, moving at {@code now}, is moved this tick: {@code ahead} and {@code side} (to their left) as they steer,
     * {@code up} and {@code down} held or not. Null: nothing in reach, they fall.
     */
    @Nullable
    public static Vec3 velocity(LivingEntity e, Vec3 now, float ahead, float side, boolean up, boolean down) {
        return velocity(e, now, ahead, side, up, down, REACH, HEIGHT, SPEED);
    }

    /** As above, holding on from {@code reach}, kept {@code height} off the ground, taken at {@code speed}. */
    @Nullable
    public static Vec3 velocity(LivingEntity e, Vec3 now, float ahead, float side, boolean up, boolean down, double reach, double height, double speed) {
        Vec3 heart = heart(e);
        double held = Double.MAX_VALUE, wall = Double.MAX_VALUE;
        for (Vec3 way : AROUND) {
            BlockHitResult hit = ray(e, heart, way, reach);
            if (hit.getType() != HitResult.Type.MISS) {
                double d = hit.getLocation().distanceTo(heart);
                held = Math.min(held, d);
                if (way.y >= 0) {
                    wall = Math.min(wall, d);
                }
            }
        }
        if (held == Double.MAX_VALUE) {
            return null;
        }
        BlockHitResult floor = ray(e, e.position().add(0, .1, 0), new Vec3(0, -1, 0), reach);
        double under = floor.getType() == HitResult.Type.MISS ? reach : e.getY() - floor.getLocation().y;
        float yaw = e.getYRot() * Mth.DEG_TO_RAD;
        Vec3 left = new Vec3(Mth.cos(yaw), 0, Mth.sin(yaw));
        Vec3 want = e.getLookAngle().scale(ahead).add(left.scale(side)).add(0, (up ? 1 : 0) - (down ? 1 : 0), 0);
        if (want.lengthSqr() > 1) {
            want = want.normalize();
        }
        want = want.scale(speed * (e.isSprinting() ? 1.45 : 1));
        double y = want.y;
        if (e.horizontalCollision && ahead > 0 && e.getXRot() < 40) {
            // Up what stands in their way
            y = Math.max(y, speed * .8);
        }
        if (wall > reach * .6 && Math.abs(y) < .08) {
            // Nothing beside them to hang from: back to where it stands best
            y += Mth.clamp((height - under) * .12, -.14, 0);
        }
        if (wall == Double.MAX_VALUE && under > reach - 2) {
            // As high as it goes on the ground alone
            y = Math.min(y, (reach - 2 - under) * .2);
        }
        if (!down && under < height) {
            y = Math.max(y, Math.min(.34, (height - under) * .22));
        }
        Vec3 to = new Vec3(want.x, y, want.z);
        // What gravity took last tick is given back
        return now.add(0, e.getGravity(), 0).lerp(to, .35);
    }

    // ---------------------------------------------------------------- its feet, as each client sees them

    /** One arm's hold: where it is, where it was, which way the surface faces, since when (game time). */
    public static final class Foot {
        private Vec3 was = Vec3.ZERO, is = Vec3.ZERO, normal = new Vec3(0, 1, 0);
        private long at = -1000;
        private boolean set, landed = true;

        /** Whether it has hold of something, or is on its way to. */
        public boolean set() {
            return set;
        }

        public float along(long now, float pt) {
            return Mth.clamp((now - at + pt) / STEP, 0, 1);
        }

        /** Where it is now: lifted off the one, set down on the other. */
        public Vec3 place(long now, float pt) {
            float t = along(now, pt);
            t = t * t * (3 - 2 * t);
            return was.lerp(is, t).add(normal.scale(Mth.sin(t * Mth.PI) * Math.min(.9, was.distanceTo(is) * .35)));
        }

        /** Out of what it holds on to. */
        public Vec3 normal() {
            return normal;
        }
    }

    /**
     * Client: the {@code feet} of {@code e}, each moved on when it is left behind, no more than two at once; {@code free}: the
     * arms with something else to do.
     */
    static void walk(LivingEntity e, Foot[] feet, boolean[] free) {
        Level level = e.level();
        long now = level.getGameTime();
        Vec3 heart = heart(e), going = e.position().subtract(e.xo, e.yo, e.zo);
        float yaw = e.yBodyRot * Mth.DEG_TO_RAD;
        Vec3 ahead = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw)), right = new Vec3(-Mth.cos(yaw), 0, -Mth.sin(yaw));
        int moving = 0;
        for (Foot f : feet) {
            if (f.set && now - f.at < STEP) {
                moving++;
            }
        }
        for (int i = 0; i < feet.length; i++) {
            Foot f = feet[i];
            if (!free[i]) {
                f.set = false;
                continue;
            }
            if (f.set && !f.landed && now - f.at >= STEP) {
                f.landed = true;
                land(level, f);
            }
            boolean lost = f.set && (f.is.distanceTo(heart) > REACH + 1.5 || level.getBlockState(net.minecraft.core.BlockPos.containing(f.is.subtract(f.normal.scale(.1)))).isAir());
            if (f.set && !lost && (moving >= 2 || now - f.at < STEP + 2)) {
                continue;
            }
            Vec3 out = right.scale(i % 2 == 0 ? .85 : -.85).add(ahead.scale(i < 2 ? .8 : -.65)).normalize().add(going.scale(1.6));
            BlockHitResult best = null;
            double least = Double.MAX_VALUE;
            // Down and out, then straight out at a wall, then nearly under them, then up
            for (double[] way : new double[][]{{1, -1.15, 0}, {1, -.15, .9}, {.45, -1.4, 1}, {1, .7, 2.6}}) {
                BlockHitResult hit = ray(e, heart, new Vec3(out.x * way[0], way[1] + going.y * 1.6, out.z * way[0]).normalize(), REACH);
                double d = hit.getLocation().distanceTo(heart) + way[2];
                if (hit.getType() != HitResult.Type.MISS && d < least) {
                    least = d;
                    best = hit;
                }
            }
            if (best == null) {
                f.set = !lost && f.set;
                continue;
            }
            if (f.set && !lost && best.getLocation().distanceTo(f.is) < 1.5 + .1 * least) {
                continue;
            }
            Vec3 from = f.set ? f.is : heart.add(out.scale(.8));
            f.was = from;
            f.is = best.getLocation();
            f.normal = Vec3.atLowerCornerOf(best.getDirection().getNormal());
            f.at = now;
            f.set = true;
            f.landed = false;
            moving++;
        }
    }

    private static void land(Level level, Foot f) {
        BlockState state = level.getBlockState(net.minecraft.core.BlockPos.containing(f.is.subtract(f.normal.scale(.1))));
        if (!state.isAir()) {
            for (int i = 0; i < 7; i++) {
                level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state), f.is.x + (level.random.nextDouble() - .5) * .4 + f.normal.x * .1, f.is.y + f.normal.y * .1,
                        f.is.z + (level.random.nextDouble() - .5) * .4 + f.normal.z * .1, f.normal.x * .1, .1, f.normal.z * .1);
            }
        }
        level.playLocalSound(f.is.x, f.is.y, f.is.z, ModSounds.STEAM_CLANG.get(), SoundSource.PLAYERS, .28f, .75f + level.random.nextFloat() * .3f, false);
    }
}
