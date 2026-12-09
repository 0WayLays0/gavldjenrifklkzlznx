package com.waylays.arcanes.client.render.blocks.boss;

import com.waylays.arcanes.client.render.blocks.Anim;
import com.waylays.arcanes.client.render.blocks.BlockMesh;
import com.waylays.arcanes.client.render.blocks.Frame;
import com.waylays.arcanes.client.render.blocks.Motion;
import com.waylays.arcanes.client.render.blocks.Voxels;
import com.waylays.arcanes.entity.boss.BossProp;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import static com.waylays.arcanes.client.render.blocks.boss.BossBlocks.*;

/** What falls out of the sky: the Crushing Meteor's rock (and the Last Judgment's), a star, the Fallen Moon. */
final class Falls {
    private Falls() {}

    private static final Quaternionf Q = new Quaternionf();
    private static final Motion.Burst BURST = new Motion.Burst();

    /** A rock of blackstone and basalt seamed with glowing magma, lumps stuck on it; its size: its radius in half blocks. */
    private static final BlockMesh.Family METEOR = BlockMesh.family(size -> {
        float r = size * .5f;
        Voxels v = new Voxels(size * 7919L);
        Voxels.Fill rock = (x, y, z, rnd) -> {
            float k = rnd.nextFloat();
            return k < .3f ? MAGMA : k < .62f ? BLACKSTONE : k < .9f ? BASALT : SHROOMLIGHT;
        };
        v.ball(0, 0, 0, r, rock);
        for (int k = 0; k < 5; k++) {
            float a = k * 2.4f, b = (k * 1.7f) % 2.6f - 1.3f;
            float d = r * .75f;
            v.ball(Mth.cos(a) * Mth.cos(b) * d, Mth.sin(b) * d, Mth.sin(a) * Mth.cos(b) * d, r * .45f, rock);
        }
        return v;
    }, 0, 0, 0);

    /** A star: a heart of sea lantern in a ball of light blue glass. */
    private static final BlockMesh.Family STAR = BlockMesh.family(size -> {
        float r = size * .5f;
        Voxels v = new Voxels(size * 31L);
        v.ball(0, 0, 0, r, (x, y, z, rnd) -> x * x + y * y + z * z < r * r * .3f ? SEA_LANTERN : rnd.nextInt(3) == 0 ? DIAMOND : LIGHT_BLUE_GLASS);
        return v;
    }, 0, 0, 0);

    /** The moon, cold: a hollow ball of calcite, diorite and andesite pitted with craters; its inner layer tagged 1. */
    private static final BlockMesh.Lazy MOON_COLD = BlockMesh.lazy(() -> moon(false), 0, 0, 0);
    /** The same moon burning: its blocks turned to magma, netherrack and shroomlight. */
    private static final BlockMesh.Lazy MOON_HOT = BlockMesh.lazy(() -> moon(true), 0, 0, 0);
    private static final float MOON = 7;

    private static Voxels moon(boolean hot) {
        Voxels v = new Voxels(4217);
        // The craters: hollows on its face, greyer round their rims
        float[][] craters = new float[9][];
        for (int k = 0; k < craters.length; k++) {
            float a = k * 2.39996f, h = 1 - 2 * (k + .5f) / craters.length;
            float s = Mth.sqrt(1 - h * h);
            craters[k] = new float[] {Mth.cos(a) * s * MOON, h * MOON, Mth.sin(a) * s * MOON, 1.4f + (k % 3) * .7f};
        }
        int n = Mth.ceil(MOON);
        for (int x = -n; x < n; x++) {
            for (int y = -n; y < n; y++) {
                for (int z = -n; z < n; z++) {
                    float px = x + .5f, py = y + .5f, pz = z + .5f;
                    float d2 = px * px + py * py + pz * pz;
                    if (d2 > MOON * MOON || d2 < (MOON - 2.1f) * (MOON - 2.1f)) {
                        continue;
                    }
                    BlockState state = moonBlock(px, py, pz, craters, hot, v.random.nextFloat(), v.random.nextBoolean());
                    if (state == null) {
                        continue;
                    }
                    v.put(x, y, z, state);
                    // Its inner layer: needed while it is whole, left out when it bursts
                    if (d2 < (MOON - 1.2f) * (MOON - 1.2f)) {
                        v.tag(1);
                    }
                }
            }
        }
        return v;
    }

    private static BlockState moonBlock(float px, float py, float pz, float[][] craters, boolean hot, float k, boolean coin) {
        for (float[] c : craters) {
            float dx = px - c[0], dy = py - c[1], dz = pz - c[2];
            float d2 = dx * dx + dy * dy + dz * dz;
            if (d2 < c[3] * c[3] * .45f) {
                return null;
            }
            if (d2 < c[3] * c[3]) {
                return hot ? NETHERRACK : coin ? ANDESITE : TUFF;
            }
        }
        if (hot) {
            return k < .45f ? MAGMA : k < .75f ? NETHERRACK : k < .88f ? SHROOMLIGHT : BLACKSTONE;
        }
        return k < .5f ? CALCITE : k < .8f ? DIORITE : k < .93f ? ANDESITE : TUFF;
    }

    // ---------------------------------------------------------------- meteor and star

    static void meteor(Frame f, BossProp prop, float pt, float age, float since, boolean star) {
        float radius = prop.getSize() * (star ? .55f : .9f);
        int key = Math.max(2, Math.round(radius * 2));
        BlockMesh mesh = (star ? STAR : METEOR).get(key);
        Vec3 at = prop.fallPosition(pt);
        double x = Mth.lerp(pt, prop.xOld, prop.getX()), y = Mth.lerp(pt, prop.yOld, prop.getY()), z = Mth.lerp(pt, prop.zOld, prop.getZ());
        f.push().move((float) (at.x - x), (float) (at.y - y), (float) (at.z - z));
        if (since < 0) {
            // A trail of burning blocks behind it, the nearest the biggest
            Vec3 d = prop.getTo().subtract(prop.getFrom()).normalize();
            int trail = star ? 6 : 10;
            for (int k = 0; k < trail; k++) {
                float back = radius + .6f + k * 1.15f;
                float jitter = .35f * Mth.sin(age * .9f + k * 2.1f);
                float s = Mth.lerp(k / (float) trail, star ? .7f : 1.4f, .3f);
                BlockState state = star ? (k % 2 == 0 ? LIGHT_BLUE_GLASS : SEA_LANTERN) : k < 3 ? FIRE : k % 2 == 0 ? MAGMA : SHROOMLIGHT;
                Q.rotationXYZ(age * .2f + k, age * .3f + k * 1.3f, 0);
                f.turned(state, (float) (-d.x * back) + jitter, (float) (-d.y * back) + jitter * .5f, (float) (-d.z * back) - jitter, s, Q, true, 1);
            }
            // Tumbling as it falls
            Q.rotationXYZ(age * .11f, age * .07f, age * .05f);
            f.turn(Q);
            mesh.draw(f);
        } else {
            // Struck: it bursts, its blocks thrown out and up, falling back and crumbling away
            BURST.at(0, 0, 0, since);
            BURST.speed = star ? .3f : .5f;
            BURST.lift = .45f;
            BURST.gravity = .07f;
            BURST.shrinkFrom = 7;
            BURST.shrinkFor = 11;
            BURST.spread = 0;
            BURST.dropTag = -1;
            mesh.drawMoved(f, BURST);
        }
        f.pop();
    }

    // ---------------------------------------------------------------- the fallen moon

    /**
     * The Fallen Moon: shows high over the arena, coming down slowly then ever faster, its underside catching fire as
     * it falls (its blocks turning to magma from the bottom up); it strikes, bursts into its blocks, and a ring of fire
     * races out over the ground.
     */
    static void moon(Frame f, BossProp prop, float pt, float age, float since) {
        Vec3 from = prop.getFrom().subtract(prop.getPosition(pt));
        if (since < 0) {
            float fall = prop.travel(pt);
            float e = (float) Math.pow(fall, 2.4f);
            float cx = (float) Mth.lerp(e, from.x, 0), cy = (float) Mth.lerp(e, from.y, MOON * .55f), cz = (float) Mth.lerp(e, from.z, 0);
            float show = Anim.ramp(age, 0, 20);
            // Burning from its underside up as it comes down
            float heat = Anim.line(fall, .3f, 1);
            float line = -MOON - 1 + heat * MOON * 1.4f;
            f.push().move(cx, cy, cz).scale(.6f + .4f * show);
            Q.rotationY(age * .004f).rotateX(.3f);
            f.turn(Q);
            MOON_HOT.get().drawRange(f, Float.NEGATIVE_INFINITY, line, 1, false);
            MOON_COLD.get().drawRange(f, line, Float.POSITIVE_INFINITY, 1, false);
            f.pop();
            return;
        }
        // Struck: the moon bursts, its outer blocks flung over the arena
        f.push().move(0, MOON * .55f, 0);
        BURST.at(0, 0, 0, since);
        BURST.speed = .55f;
        BURST.lift = .5f;
        BURST.gravity = .05f;
        BURST.shrinkFrom = 16;
        BURST.shrinkFor = 20;
        BURST.spread = 0;
        BURST.dropTag = 1;
        MOON_HOT.get().drawMoved(f, BURST);
        BURST.dropTag = -1;
        f.pop();
        // A ring of fire racing out over the ground
        float zone = prop.getArg();
        float r = 3 + (zone - 3) * Anim.line(since, 0, 18);
        float fade = 1 - Anim.line(since, 22, 36);
        if (fade > 0) {
            int n = Math.max(12, Math.round(Mth.TWO_PI * r / 1.6f));
            float s = .6f + .6f * fade;
            for (int k = 0; k < n; k++) {
                float a = k * Mth.TWO_PI / n;
                f.block(FIRE, Mth.cos(a) * r - s * .5f, 0, Mth.sin(a) * r - s * .5f, s, true, 1);
            }
        }
    }
}
