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

/** The rites drawn on the ground: the Abyssal Maw, the Chains of the Damned, the Pentacle of Thorns, the Crimson Lotus. */
final class Rites {
    private Rites() {}

    private static final Quaternionf Q = new Quaternionf();
    private static final Quaternionf R = new Quaternionf();
    private static final Motion.Burst BURST = new Motion.Burst();
    private static final Motion.Crumble CRUMBLE = new Motion.Crumble();

    // ---------------------------------------------------------------- the abyssal maw

    /** The maw bites this many ticks after its moment, and is gone this many after. */
    static final int SNAP = 4, CLOSE = 26;
    private static final int[] ROWS = {16, 12, 9};
    private static final float[] RING = {.95f, .74f, .52f}, LENGTH = {.6f, .45f, .32f};
    private static final BlockState[] RUBBLE = {TUFF, BLACKSTONE, DEEPSLATE, BASALT, ANDESITE};

    /**
     * The Abyssal Maw: a throat of black opens in the ground, rings of fangs of blackstone and bone rise round it, the
     * ground's rubble drawn spinning down into it; at its moment the fangs snap shut over the middle, then sink away.
     */
    static void maw(Frame f, BossProp prop, float age, float since) {
        float r = prop.getSize();
        int seed = prop.getId() * 31;
        float open = Anim.ramp(age, 0, 30);
        float rise = Anim.ramp(age, 18, 52);
        float bite = since > 0 ? Anim.ramp(since, 0, SNAP) : 0;
        float sink = since > 0 ? Anim.ramp(since, 12, CLOSE) : 0;
        float urge = since < 0 ? 1 - Mth.clamp(-since / 30, 0, 1) : 1;
        // The throat: black, rimmed with glowing crying obsidian
        float throat = r * .45f * open * (1 - sink);
        if (throat > .3f) {
            int n = Mth.ceil(throat);
            for (int x = -n; x < n; x++) {
                for (int z = -n; z < n; z++) {
                    float d = Mth.sqrt((x + .5f) * (x + .5f) + (z + .5f) * (z + .5f));
                    if (d > throat) {
                        continue;
                    }
                    boolean rim = d > throat - 1.1f;
                    f.tile(rim ? CRYING_OBSIDIAN : BLACK_CONCRETE, x, .05f, z, 1, 1, rim, 1);
                }
            }
        }
        // The fangs: rows of stacked blocks, black at the gum, bone, a white point; leaning in, snapping shut
        for (int row = 0; row < ROWS.length; row++) {
            for (int i = 0; i < ROWS[row]; i++) {
                int k = row * 100 + i;
                float a = (i + row * .5f) * Mth.TWO_PI / ROWS[row] + Anim.hash(seed + k) * .1f;
                float rr = r * RING[row];
                float len = r * (LENGTH[row] + .22f * Anim.hash(seed + k * 3));
                float up = Anim.ramp(rise * 1.3f - Anim.hash(seed + k * 5) * .3f - row * .08f, 0, 1);
                if (up <= 0) {
                    continue;
                }
                float y = -len * (1 - up) - len * 1.15f * sink;
                float tilt = (.32f - row * .08f) + bite * (1.05f + row * .1f) + Mth.sin(age * 1.7f + k) * .04f * urge * (1 - bite);
                float ca = Mth.cos(a), sa = Mth.sin(a);
                float dx = -ca * Mth.sin(tilt), dy = Mth.cos(tilt), dz = -sa * Mth.sin(tilt);
                Q.rotationTo(0, 1, 0, dx, dy, dz);
                R.rotationY(Anim.hash(seed + k * 9) * Mth.PI);
                Q.mul(R);
                int m = Math.max(2, Math.round(len / .85f));
                float base = row == 0 ? 1.1f : row == 1 ? .95f : .8f;
                for (int b = 0; b < m; b++) {
                    float t = (b + .5f) / m;
                    float s = Mth.lerp(t, base, .3f);
                    BlockState state = t < .3f ? BLACKSTONE : t < .78f ? BONE : CALCITE;
                    float along = t * len;
                    f.turned(state, ca * rr + dx * along, y + dy * along, sa * rr + dz * along, s, Q, false, 1);
                }
            }
        }
        // The ground's rubble, drawn spinning down the throat
        if (since < 0) {
            for (int k = 0; k < 14; k++) {
                float t = Mth.frac(age * (.018f + .01f * Anim.hash(seed + k)) * (1 + urge) + Anim.hash(seed + k * 3));
                float a = Anim.hash(seed + k * 7) * Mth.TWO_PI + t * 3;
                float rr = r * (1.6f - 1.5f * t);
                float s = .55f * (1 - .6f * t) * open;
                Q.rotationXYZ(age * .2f + k, age * .13f, k);
                f.turned(RUBBLE[k % RUBBLE.length], Mth.cos(a) * rr, .4f + (1 - t) * .6f - t * t * 1.2f, Mth.sin(a) * rr, s, Q, false, 1);
            }
        }
    }

    // ---------------------------------------------------------------- the chains of the damned

    static final int BURN = 20;
    private static final int CHAINS = 4;

    /**
     * Chains of the Damned: four posts of nether brick burst from the ground round the doomed spot, their chains lash out
     * and draw tight over it into a burning seal; at the moment the chains shatter, links flung everywhere, and a column
     * of hellfire roars up where they held.
     */
    static void chains(Frame f, BossProp prop, float age, float since) {
        float radius = prop.getSize();
        int seed = prop.getId() * 31;
        float shatter = since > 0 ? Anim.ramp(since, 0, 14) : 0;
        float reach = Anim.ramp(age, 0, 12);
        float taut = Anim.ramp(age, 8, 30);
        float post = Anim.ramp(age, 0, 8) * (1 - Anim.ramp(since, 8, 22));
        float a0 = Anim.hash(seed) * Mth.TWO_PI;
        float bx = 0, by = 1.15f, bz = 0;
        float pr = radius * 1.05f;
        float lift = (post - 1) * 5;
        for (int k = 0; k < CHAINS; k++) {
            float a = a0 + k * Mth.HALF_PI;
            float px = Mth.cos(a) * pr, pz = Mth.sin(a) * pr;
            // The post: a blackstone foot, a shaft of red nether brick, a gold collar, a burning gem
            if (post > 0) {
                f.block(POLISHED_BLACKSTONE, px - .55f, lift, pz - .55f, 1.1f);
                f.block(RED_NETHER_BRICKS, px - .45f, lift + 1.1f, pz - .45f, .9f);
                f.block(RED_NETHER_BRICKS, px - .45f, lift + 2, pz - .45f, .9f);
                f.block(GOLD, px - .5f, lift + 2.9f, pz - .5f, 1, true, 1);
                Q.rotationY(age * .05f + k).rotateX(Mth.PI / 4).rotateZ(Mth.PI / 4);
                f.turned(REDSTONE, px, lift + 4.35f, pz, .55f, Q, true, 1);
            }
            // The chain: links along a curve from the collar to the seal, rattling as it strains
            float ax = px, ay = lift + 3.3f, az = pz;
            float sx = ax * .6f, sy = ay * .6f + 3.2f, sz = az * .6f;
            float tx = (ax + bx) * .5f, ty = (ay + by) * .5f + .5f, tz = (az + bz) * .5f;
            float cx = Mth.lerp(taut, sx, tx), cy = Mth.lerp(taut, sy, ty), cz = Mth.lerp(taut, sz, tz);
            int n = 9;
            for (int i = 0; i < n; i++) {
                float t = (i + .5f) / n * reach;
                float u = 1 - t;
                float x = ax * u * u + cx * 2 * u * t + bx * t * t;
                float y = ay * u * u + cy * 2 * u * t + by * t * t;
                float z = az * u * u + cz * 2 * u * t + bz * t * t;
                float gx = 2 * u * (cx - ax) + 2 * t * (bx - cx), gy = 2 * u * (cy - ay) + 2 * t * (by - cy), gz = 2 * u * (cz - az) + 2 * t * (bz - cz);
                float gl = Mth.sqrt(gx * gx + gy * gy + gz * gz);
                if (gl < 1.0E-4f) {
                    continue;
                }
                float shiver = .07f * taut * Mth.sin(age * 1.3f + t * 11 + k) * Mth.sin(t * Mth.PI);
                x += -Mth.sin(a) * shiver;
                y += shiver * .5f;
                z += Mth.cos(a) * shiver;
                float s = .8f;
                if (shatter > 0) {
                    // Flung off from the seal, falling, spinning, shrinking away
                    float h = Anim.hash(seed + k * 50 + i);
                    float ox = x - bx, oy = y - by, oz = z - bz;
                    float ol = Math.max(.3f, Mth.sqrt(ox * ox + oy * oy + oz * oz));
                    float v = .35f * (.6f + .8f * h);
                    x += ox / ol * v * since;
                    z += oz / ol * v * since;
                    y += (oy / ol * v + .3f) * since - .05f * since * since;
                    s *= 1 - Anim.ramp(since, 6, 14);
                    if (s < .02f) {
                        continue;
                    }
                    Q.rotationXYZ(since * (.2f + .3f * h), since * .15f, since * .25f * h);
                } else {
                    Q.rotationTo(0, 1, 0, gx / gl, gy / gl, gz / gl);
                    if (i % 2 == 1) {
                        Q.rotateY(Mth.HALF_PI);
                    }
                }
                f.turned(CHAIN_Y, x, y, z, s, Q, false, 1);
            }
        }
        // The shackle round the doomed spot and the seal the chains are bound to
        float shackle = reach * (1 - shatter);
        if (shackle > .02f) {
            float rr = radius * .55f * shackle;
            for (int i = 0; i < 10; i++) {
                float a = i * Mth.TWO_PI / 10 + age * .05f;
                Q.rotationTo(0, 1, 0, -Mth.sin(a), 0, Mth.cos(a));
                f.turned(CHAIN_Y, bx + Mth.cos(a) * rr, by - .2f, bz + Mth.sin(a) * rr, .75f, Q, false, 1);
            }
            Q.rotationY(age * .08f).rotateX(Mth.PI / 4).rotateZ(Mth.PI / 4);
            f.turned(REDSTONE, bx, by + .1f, bz, .75f * shackle, Q, true, 1);
        }
        // The hellfire: rings of flames climbing round a roaring column, on ground turned to magma
        if (since >= 0 && since < BURN + 6) {
            float rise = Mth.sin(Mth.PI * Mth.clamp(since / BURN, 0, 1));
            int g = Mth.ceil(radius * 1.1f);
            for (int x = -g; x < g; x++) {
                for (int z = -g; z < g; z++) {
                    if ((x + .5f) * (x + .5f) + (z + .5f) * (z + .5f) <= radius * radius * 1.21f) {
                        f.tile(MAGMA, x, .06f, z, 1, 1, true, 1);
                    }
                }
            }
            for (int j = 0; j < 3; j++) {
                float rr = radius * (.2f + .3f * j);
                int n = Math.max(5, (int) (Mth.TWO_PI * rr / .9f));
                for (int i = 0; i < n; i++) {
                    float a = i * Mth.TWO_PI / n + j;
                    float h = (5.5f - 1.4f * j) * rise * (.8f + .4f * Anim.hash(seed + i * 3 + j));
                    flames(f, FIRE, Mth.cos(a) * rr, .06f, Mth.sin(a) * rr, h, 1.1f);
                }
            }
            flames(f, FIRE, 0, .06f, 0, 12 * rise + 2 * rise, 1.6f);
        }
    }

    /** A column of fire blocks of side {@code size} up to {@code height}, its foot at ({@code x}, {@code y}, {@code z}), the top one cut short. */
    static void flames(Frame f, BlockState fire, float x, float y, float z, float height, float size) {
        if (height <= .05f) {
            return;
        }
        int n = Mth.ceil(height / size);
        for (int b = 0; b < n; b++) {
            float s = Math.min(size, height - b * size);
            if (s < .1f) {
                break;
            }
            f.block(fire, x - s * .5f, y + b * size, z - s * .5f, s, true, 1);
        }
    }

    // ---------------------------------------------------------------- the pentacle of thorns

    static final int SWEEP = 6, STAND = 22, SINK = 10;

    /**
     * One stroke of the Pentacle of Thorns: while it glows a crack of redstone splits the ground along it; at its moment
     * thorns of nether wart and red brick, tipped with redstone, burst out of it one after the other from its start to
     * its end, stand, then sink back.
     */
    static void thorns(Frame f, BossProp prop, float pt, float since) {
        Vec3 run = prop.getTo().subtract(prop.getPosition(pt));
        float width = prop.getSize();
        int seed = prop.getId() * 31;
        float length = (float) Math.sqrt(run.x * run.x + run.z * run.z);
        if (length < .5f) {
            return;
        }
        float fx = (float) run.x / length, fz = (float) run.z / length;
        float sx = -fz, sz = fx;
        float sink = Anim.ramp(since, SWEEP + STAND, SWEEP + STAND + SINK);
        // The crack, splitting from the stroke's start to its end while it glows, closing as the thorns sink
        float split = since < 0 ? Mth.clamp(1 + since / 20, 0, 1) : 1 - sink;
        int cracks = (int) (split * length);
        for (int i = 0; i < cracks; i++) {
            float s = i + .5f;
            float j = (Anim.hash(seed + i * 3) - .5f) * width * .35f;
            f.tile(REDSTONE, fx * s + sx * j - .4f, .07f, fz * s + sz * j - .4f, .8f, .8f, true, 1);
        }
        if (since <= 0 || sink >= 1) {
            return;
        }
        float scale = Math.min(1, width / 2.6f);
        int n = Math.max(3, Math.round(length * 1.7f * scale));
        for (int i = 0; i < n; i++) {
            float s = (i + .5f + (Anim.hash(seed + i * 5) - .5f) * .6f) / n * length;
            float out = since - s / length * SWEEP;
            if (out <= 0) {
                continue;
            }
            float grow = Anim.ramp(out, 0, 3);
            float over = 1 + .18f * Mth.sin(Mth.PI * Anim.ramp(out, 1.5f, 6));
            float lat = (Anim.hash(seed + i * 7) - .5f) * width * .85f;
            float len = (1.3f + 2.4f * Anim.hash(seed + i * 11)) * (1 - .35f * Math.abs(lat) / Math.max(.1f, width)) * over * (.6f + .4f * scale);
            float y = -len * (1 - grow) - len * 1.15f * sink;
            float lean = lat / Math.max(.1f, width) * 1.4f;
            float wob = (Anim.hash(seed + i * 13) - .5f) * .5f;
            float dx = sx * lean + fx * wob, dy = 1, dz = sz * lean + fz * wob;
            float dl = Mth.sqrt(dx * dx + dy * dy + dz * dz);
            dx /= dl;
            dy /= dl;
            dz /= dl;
            Q.rotationTo(0, 1, 0, dx, dy, dz);
            R.rotationY(Anim.hash(seed + i * 17) * Mth.PI);
            Q.mul(R);
            float bx = fx * s + sx * lat, bz = fz * s + sz * lat;
            int m = Math.max(2, Math.round(len / .75f));
            for (int b = 0; b < m; b++) {
                float t = (b + .5f) / m;
                float size = Mth.lerp(t, .95f, .32f) * (.7f + .3f * scale);
                BlockState state = t < .4f ? NETHER_WART : t < .8f ? RED_NETHER_BRICKS : REDSTONE;
                f.turned(state, bx + dx * t * len, y + dy * t * len, bz + dz * t * len, size, Q, t >= .8f, 1);
            }
        }
    }

    // ---------------------------------------------------------------- the crimson lotus

    /** A petal lying along +z from its foot (the origin): red glass round a vein of redstone, rimmed with gold; its length, in blocks. */
    private static final BlockMesh.Family PETAL = BlockMesh.family(length -> {
        Voxels v = new Voxels(length * 13L);
        for (int z = 0; z < length; z++) {
            float t = (z + .5f) / length;
            int half = Math.round(2.1f * Mth.sin(Mth.PI * Math.min(1, t * 1.08f)) * (length / 7f));
            for (int x = -half; x <= half; x++) {
                boolean rim = Math.abs(x) == half || z == length - 1;
                if (x == 0 && !rim) {
                    v.put(x, 0, z, REDSTONE).glow();
                } else if (rim) {
                    v.put(x, 0, z, GOLD).glow();
                } else {
                    v.put(x, 0, z, RED_GLASS).glow();
                }
            }
        }
        return v;
    }, .5f, .5f, 0);

    /** The lotus's heart: a ball of redstone wrapped in nether wart and red nether brick. */
    private static final BlockMesh.Lazy HEART = BlockMesh.lazy(() -> {
        Voxels v = new Voxels(2626);
        v.ball(.5f, .5f, .5f, 2.1f, (x, y, z, r) -> {
            float d = (x * x + y * y + z * z);
            return d <= 1 ? REDSTONE : r.nextInt(3) == 0 ? RED_NETHER_BRICKS : NETHER_WART;
        });
        return v;
    }, .5f, .5f, .5f);

    /**
     * Crimson Lotus: a bud of crimson glass petals rimmed in gold rises round a beating heart; at its moment it blooms,
     * the heart bursts, then the petals are flung out spinning through their wedges and crumble.
     */
    static void lotus(Frame f, BossProp prop, float age, float hit) {
        float radius = prop.getSize();
        float yaw0 = prop.getYRot();
        float grow = Anim.ramp(age, 0, 18);
        float gone = Anim.line(hit, 22, 32);
        if (gone >= 1 || grow <= 0) {
            return;
        }
        float bloom = .35f * Anim.ramp(age, 6, 40) + .65f * Anim.ramp(hit, -2, 4);
        float fling = Anim.ramp(hit, 8, 12);
        float urge = hit < 0 ? 1 - Mth.clamp(-hit / 40, 0, 1) : 1;
        // The heart, beating ever faster, bursting at the moment
        float heartY = 1.6f * grow;
        f.push().move(0, heartY, 0);
        if (hit < 0) {
            float beat = Mth.sin(age * (.25f + .45f * urge));
            f.scale(grow * (1 + (.04f + .08f * urge) * beat * beat * beat * beat));
            Q.rotationY(age * .03f);
            f.turn(Q);
            HEART.get().draw(f);
        } else {
            BURST.at(0, 0, 0, hit);
            BURST.speed = .45f;
            BURST.lift = .3f;
            BURST.gravity = .06f;
            BURST.shrinkFrom = 6;
            BURST.shrinkFor = 10;
            BURST.spread = 0;
            BURST.dropTag = -1;
            HEART.get().drawMoved(f, BURST);
        }
        f.pop();
        // The petals: an outer ring and an inner one between them
        int outer = Math.max(4, Math.round(radius * .9f));
        for (int ring = 0; ring < 2; ring++) {
            BlockMesh petal = PETAL.get(ring == 0 ? outer : Math.max(3, outer * 3 / 5));
            float bud = ring == 0 ? 1.3f : 1.45f;
            float pitch = Mth.lerp(bloom, bud, ring == 0 ? .08f : .35f);
            for (int k = 0; k < 6; k++) {
                float yaw = (yaw0 + k * 60 + ring * 30) * Mth.DEG_TO_RAD;
                float dx = -Mth.sin(yaw), dz = Mth.cos(yaw);
                float out = (ring == 0 ? .9f : .5f) + fling * radius * .35f;
                float up = heartY * .55f + fling * (1 - fling) * 2;
                f.push().move(dx * out, up, dz * out);
                Q.rotationY(-yaw).rotateX(-pitch).rotateZ(fling * Mth.PI * (k % 2 == 0 ? 1 : -1));
                f.turn(Q).scale(grow);
                if (gone > 0) {
                    CRUMBLE.gone = gone;
                    CRUMBLE.drop = 1.5f;
                    petal.drawMoved(f, CRUMBLE);
                } else {
                    petal.draw(f);
                }
                f.pop();
            }
        }
    }
}
