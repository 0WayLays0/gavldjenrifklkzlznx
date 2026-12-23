package com.waylays.arcanes.entity.eclipse;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * How the Eclipse Frame flies: it hangs still in the air when nothing is asked of it, goes where its bearer looks, and faster
 * the longer it is driven. Worked out where the body is moved from (a player's own client, the server for the rest).
 */
public final class EclipseFlight {
    /** Blocks a tick: as it goes, and driven. */
    public static final double CRUISE = .62, DRIVEN = 1.55;
    /** Off the ground: how long it gathers itself, by when it has gone up. */
    public static final int GATHERS = 5, GONE = 13;

    private EclipseFlight() {}

    /** As it takes off from the ground, {@code t} ticks after it was asked to: held down, then thrown up. Null once it is up. */
    @javax.annotation.Nullable
    public static Vec3 launch(Vec3 now, float t) {
        return t < GATHERS ? new Vec3(now.x * .5, -.06, now.z * .5) : t < GONE ? new Vec3(now.x * .9, 1.05 * (1 - (t - GATHERS) / (GONE - GATHERS) * .7), now.z * .9) : null;
    }

    /** How {@code e}, moving at {@code now}, is moved this tick, {@code ahead} and {@code side} (to their left) as they steer. */
    public static Vec3 velocity(LivingEntity e, Vec3 now, float ahead, float side, boolean up, boolean down, boolean driven) {
        // What the air and gravity took last tick is given back: its thrusters answer for both
        double drag = e.onGround() ? 1 : .91;
        Vec3 was = new Vec3(now.x / drag, now.y / .98 + e.getGravity(), now.z / drag);
        float yaw = e.getYRot() * Mth.DEG_TO_RAD;
        Vec3 left = new Vec3(Mth.cos(yaw), 0, Mth.sin(yaw)), to;
        if (driven) {
            to = e.getLookAngle().scale(DRIVEN).add(left.scale(side * .35)).add(0, (up ? .25 : 0) - (down ? .25 : 0), 0);
        } else {
            to = e.getLookAngle().scale(ahead).add(left.scale(side * .8)).add(0, (up ? .85 : 0) - (down ? .85 : 0), 0);
            to = (to.lengthSqr() > 1 ? to.normalize() : to).scale(CRUISE);
        }
        boolean still = to.lengthSqr() < 1.0E-4;
        if (still) {
            // It breathes a little where it hangs
            to = new Vec3(0, .012 * Math.sin(e.tickCount * .11), 0);
        }
        return was.lerp(to, driven ? .11 : still ? .17 : .14);
    }
}
