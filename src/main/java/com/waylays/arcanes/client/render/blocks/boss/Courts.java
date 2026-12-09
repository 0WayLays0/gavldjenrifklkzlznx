package com.waylays.arcanes.client.render.blocks.boss;

import com.waylays.arcanes.client.render.blocks.Anim;
import com.waylays.arcanes.client.render.blocks.BlockMesh;
import com.waylays.arcanes.client.render.blocks.BlockQuads;
import com.waylays.arcanes.client.render.blocks.Frame;
import com.waylays.arcanes.client.render.blocks.Motion;
import com.waylays.arcanes.client.render.blocks.Voxels;
import com.waylays.arcanes.entity.boss.BossProp;
import com.waylays.arcanes.spells.boss.ClockOfFateSpell;
import com.waylays.arcanes.spells.boss.DivinePrismSpell;
import com.waylays.arcanes.spells.boss.InfernalCheckerboardSpell;
import com.waylays.arcanes.spells.boss.SeraphWingsSpell;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;

import static com.waylays.arcanes.client.render.blocks.boss.BossBlocks.*;

/** The courts of judgment: the Clock of Fate, the Infernal Checkerboard, the Divine Prism, the Seraph's Wings. */
final class Courts {
    private Courts() {}

    private static final Quaternionf Q = new Quaternionf();
    private static final Motion.Burst BURST = new Motion.Burst();
    private static final Motion.Crumble CRUMBLE = new Motion.Crumble();

    // ---------------------------------------------------------------- the clock of fate

    /** The clock's face lying round its middle, its first hour toward +z: a rim of gold, a pillar of quartz at each hour, a gold hub; its size: its radius. */
    private static final BlockMesh.Family CLOCK = BlockMesh.family(size -> {
        Voxels v = new Voxels(size * 3L);
        v.ring(.5f, 0, .5f, size - .7f, size + .5f, (x, y, z, r) -> r.nextInt(5) == 0 ? GILDED_BLACKSTONE : GOLD);
        for (int k = 0; k < 12; k++) {
            float a = k * Mth.TWO_PI / 12;
            int x = Math.round(-Mth.sin(a) * (size - 1.8f)), z = Math.round(Mth.cos(a) * (size - 1.8f));
            int h = k == 0 ? 3 : k % 3 == 0 ? 2 : 1;
            for (int y = 0; y < h; y++) {
                v.put(x, y, z, QUARTZ_PILLAR);
            }
            v.put(x, h, z, GLOWSTONE).glow();
        }
        v.put(0, 0, 0, GOLD).glow();
        v.put(0, 1, 0, GOLD).glow();
        v.put(0, 2, 0, GLOWSTONE).glow();
        return v;
    }, .5f, 0, .5f);

    /** The minute hand's turn from the first hour (degrees) {@code hit} ticks after the first hour burns. */
    private static float minute(float hit, int slices, int step) {
        float per = 360f / slices;
        if (hit < 0) {
            // Ticking back and forth, an hour before the first
            return -per - (Mth.floor(-hit / 5) % 2 == 0 ? 0 : 4);
        }
        return Math.min(hit / step, slices) * per;
    }

    /**
     * Clock of Fate: a clock face of gold rises round the caster, quartz pillars at its hours; its minute hand, a long bar
     * of gold tipped with glowstone, ticks back and forth while the warning runs, then sweeps the whole face round, each
     * hour of ground burning as it passes; the hour hand follows; the clock sinks back.
     */
    static void clock(Frame f, BossProp prop, float age, float hit) {
        int slices = ClockOfFateSpell.SLICES, step = ClockOfFateSpell.STEP;
        float radius = prop.getSize();
        float rise = Anim.ramp(age, 0, 16);
        float done = slices * step;
        float sink = Anim.ramp(hit, done + 6, done + 20);
        if (sink >= 1) {
            return;
        }
        f.push().move(0, -(1 - rise) * 3 - sink * 4, 0);
        Q.rotationY(-prop.getYRot() * Mth.DEG_TO_RAD);
        f.turn(Q);
        CLOCK.get(Math.round(radius)).draw(f);
        float m = minute(hit, slices, step) * Mth.DEG_TO_RAD;
        float mx = -Mth.sin(m), mz = Mth.cos(m);
        float reach = radius - 3.6f;
        f.bar(GOLD, mx * .8f, .55f, mz * .8f, mx * reach, .55f, mz * reach, .8f, true, 1);
        Q.rotationY(-m).rotateX(Mth.PI / 4).rotateZ(Mth.PI / 4);
        f.turned(GLOWSTONE, mx * (reach + .6f), .55f, mz * (reach + .6f), 1, Q, true, 1);
        float h = (-15 + (hit > 0 ? Math.min(hit, done) / done * 30 : 0)) * Mth.DEG_TO_RAD;
        float hx = -Mth.sin(h), hz = Mth.cos(h);
        f.bar(RAW_GOLD, hx * .8f, 1.5f, hz * .8f, hx * radius * .55f, 1.5f, hz * radius * .55f, .95f, false, 1);
        f.pop();
    }

    // ---------------------------------------------------------------- the infernal checkerboard

    /** The board's gold frame round its squares: its size, the board's side in blocks (odd). */
    private static final BlockMesh.Family FRAME = BlockMesh.family(size -> {
        Voxels v = new Voxels(size);
        int e = size / 2 + 1;
        for (int i = -e; i <= e; i++) {
            BlockState s = (i + e) % 3 == 1 ? GILDED_BLACKSTONE : GOLD;
            v.put(i, 0, -e, s);
            v.put(i, 0, e, s);
            v.put(-e, 0, i, s);
            v.put(e, 0, i, s);
        }
        return v;
    }, .5f, .6f, .5f);

    /** A rook: a tower of blackstone bricks, crenellated, a brazier of magma and fire on top. */
    private static final BlockMesh.Lazy ROOK = BlockMesh.lazy(() -> {
        Voxels v = new Voxels(64);
        v.box(-1, 0, -1, 1, 3, 1, BLACKSTONE_BRICKS);
        v.box(-1, 4, -1, 1, 4, 1, POLISHED_BLACKSTONE);
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if ((x + z) % 2 != 0) {
                    v.put(x, 5, z, BLACKSTONE_BRICKS);
                }
            }
        }
        v.put(0, 4, 0, MAGMA).glow();
        v.put(-1, 2, -1, GILDED_BLACKSTONE);
        v.put(1, 1, 1, GILDED_BLACKSTONE);
        return v;
    }, .5f, 0, .5f);

    /**
     * Infernal Checkerboard: a board of squares of blackstone and calcite rises round its middle, a gold frame and four
     * rooks round it; the dark squares kindle and burst into fire at their moment, the light ones into soul fire a
     * moment later; then the board sinks back.
     */
    static void board(Frame f, BossProp prop, float age, float hit) {
        float cell = InfernalCheckerboardSpell.CELL;
        int grid = InfernalCheckerboardSpell.GRID, wave = InfernalCheckerboardSpell.WAVE;
        int seed = prop.getId() * 31;
        int c = Math.round(cell);
        float end = wave + 26;
        float sink = Anim.ramp(hit, end, end + 14);
        if (sink >= 1) {
            return;
        }
        int half = grid / 2;
        f.push().move(0, -sink * 3, 0);
        Q.rotationY(-prop.getYRot() * Mth.DEG_TO_RAD);
        f.turn(Q);
        float side = cell * grid;
        for (int gx = -half; gx <= half; gx++) {
            for (int gz = -half; gz <= half; gz++) {
                float delay = (Math.abs(gx) + Math.abs(gz)) * 2;
                float up = Anim.ramp(age, delay, delay + 8);
                if (up <= 0) {
                    continue;
                }
                int parity = Math.floorMod(gx + gz, 2);
                float strike = parity * wave;
                float kindle = Anim.ramp(hit, strike - 14, strike);
                float burning = hit - strike;
                float y = -.3f - (1 - up) * .7f;
                for (int i = 0; i < c; i++) {
                    for (int j = 0; j < c; j++) {
                        float x = gx * cell - cell * .5f + i * cell / c, z = gz * cell - cell * .5f + j * cell / c;
                        boolean middle = i == c / 2 && j == c / 2;
                        boolean lit = burning < 4 && (middle ? kindle > .15f : kindle > .6f);
                        BlockState state;
                        if (burning >= 4) {
                            state = parity == 0 ? NETHERRACK : SOUL_SOIL;
                        } else if (lit) {
                            state = parity == 0 ? MAGMA : CRYING_OBSIDIAN;
                        } else {
                            state = parity == 0 ? BLACKSTONE : CALCITE;
                        }
                        f.slab(state, x, y, z, 1, .4f, 1, BlockQuads.ALL & ~1, lit, 1);
                        if (burning >= 0 && burning < 20) {
                            float rise = Mth.sin(Mth.PI * Mth.clamp(burning / 16, 0, 1));
                            float h = (1.2f + 1.8f * Anim.hash(seed + gx * 97 + gz * 31 + i * 7 + j)) * rise;
                            Rites.flames(f, parity == 0 ? FIRE : SOUL_FIRE, x + .5f, y + .4f, z + .5f, h, 1);
                        }
                    }
                }
            }
        }
        // The frame and the rooks at its corners
        float frame = Anim.ramp(age, 6, 16);
        if (frame > 0) {
            f.push().move(0, -(1 - frame) * 1.5f, 0);
            FRAME.get(Math.round(side)).draw(f);
            f.pop();
        }
        float rooks = Anim.ramp(age, 8, 22);
        if (rooks > 0) {
            float e = side * .5f + 1.5f;
            for (int k = 0; k < 4; k++) {
                float x = (k & 1) == 0 ? -e : e, z = (k & 2) == 0 ? -e : e;
                f.push().move(x, -(1 - rooks) * 6.5f - .4f, z);
                ROOK.get().draw(f);
                f.pop();
                if (rooks >= 1) {
                    Rites.flames(f, FIRE, x, 4.6f, z, 1.1f + .2f * Mth.sin(age * .4f + k), 1);
                }
            }
        }
        f.pop();
    }

    // ---------------------------------------------------------------- the divine prism

    private static final BlockState[] RAINBOW = {RED_GLASS, ORANGE_GLASS, YELLOW_GLASS, LIME_GLASS, LIGHT_BLUE_GLASS, PURPLE_GLASS};
    private static final int SWEEP = 8, BREAK = 16;
    private static final float HALF = 3;

    /** The prism: an octahedron of white and light blue glass round a core of sea lantern, diamond at its girdle. */
    private static final BlockMesh.Lazy PRISM = BlockMesh.lazy(() -> {
        Voxels v = new Voxels(9);
        for (int x = -3; x <= 3; x++) {
            for (int y = -3; y <= 3; y++) {
                for (int z = -3; z <= 3; z++) {
                    int d = Math.abs(x) + Math.abs(y) + Math.abs(z);
                    if (d > 3) {
                        continue;
                    }
                    if (d <= 1) {
                        v.put(x, y, z, SEA_LANTERN).glow();
                    } else if (y == 0) {
                        v.put(x, y, z, DIAMOND).glow();
                    } else {
                        v.put(x, y, z, (y & 1) == 0 ? WHITE_GLASS : LIGHT_BLUE_GLASS).glow();
                    }
                }
            }
        }
        return v;
    }, .5f, .5f, .5f);

    /**
     * Divine Prism: a great crystal hangs over its caster, turning ever faster, the colours of the rainbow circling it;
     * then it casts its beams one after the other round it, each a bar of coloured glass round a white core sweeping out
     * over the ground, burning a line of its colour; after the last it shatters.
     */
    static void prism(Frame f, BossProp prop, float pt, float age, float first) {
        int count = DivinePrismSpell.BEAMS, interval = DivinePrismSpell.INTERVAL;
        float step = DivinePrismSpell.STEP * Mth.DEG_TO_RAD;
        float a0 = prop.getArg();
        float length = prop.getSize();
        float height = (float) (prop.getFrom().y - prop.getPosition(pt).y);
        float sinceLast = first - (count - 1) * interval;
        float form = Anim.ramp(age, 0, 20);
        float spin = age * .045f + age * age * .0004f;
        float hy = height + .25f * Mth.sin(age * .08f);
        float s = form;
        // Its beams, the lines they burn, where they strike
        for (int k = 0; k < count; k++) {
            float since = first - k * interval;
            if (since < -SWEEP * .5f || since > 60) {
                continue;
            }
            BlockState glass = RAINBOW[k % RAINBOW.length];
            float a = a0 + k * step;
            float dx = Mth.cos(a), dz = Mth.sin(a);
            float sweep = Mth.clamp((since + SWEEP * .5f) / SWEEP, 0, 1);
            float reach = 1.2f + (length - 1.2f) * sweep;
            float cool = 1 - Anim.ramp(since, SWEEP, 60);
            int burnt = (int) reach;
            for (int i = 1; i < burnt; i++) {
                f.tile(glass, dx * (i + .5f) - .5f, .06f, dz * (i + .5f) - .5f, 1, 1, true, .35f + .55f * cool);
            }
            float on = since < SWEEP ? 1 : 1 - Anim.ramp(since, SWEEP, SWEEP + 4);
            if (on > 0 && s > .05f) {
                float fy = hy - HALF * s;
                float tx = dx * reach, tz = dz * reach;
                f.bar(glass, 0, fy, 0, tx, .4f, tz, 1.1f, 1.1f * on, true, 1);
                f.bar(WHITE_CONCRETE, 0, fy, 0, tx, .4f, tz, .9f, .45f * on, true, 1);
                Q.rotationXYZ(age * .3f, age * .2f + k, 0);
                f.turned(glass, tx, .7f, tz, 1.8f * on, Q, true, 1);
            }
        }
        // The colours of the rainbow, circling it
        float breaking = Anim.ramp(sinceLast, SWEEP, SWEEP + BREAK);
        if (form > 0 && breaking < 1) {
            float ring = 4.6f * s * (1 + breaking * 2);
            for (int k = 0; k < RAINBOW.length; k++) {
                float a = -age * .03f + k * Mth.TWO_PI / RAINBOW.length;
                Q.rotationXYZ(age * .05f + k, age * .07f, 0);
                f.turned(RAINBOW[k], Mth.cos(a) * ring, hy + Mth.sin(age * .1f + k) * .4f, Mth.sin(a) * ring, .9f * s * (1 - breaking), Q, true, 1);
            }
        }
        // The crystal, turning ever faster; it shatters after its last beam
        f.push().move(0, hy, 0);
        if (sinceLast < SWEEP) {
            Q.rotationY(spin);
            f.turn(Q).scale(s);
            PRISM.get().draw(f);
        } else {
            BURST.at(0, 0, 0, (sinceLast - SWEEP) * 1.2f);
            BURST.speed = .4f;
            BURST.lift = .2f;
            BURST.gravity = .04f;
            BURST.shrinkFrom = 8;
            BURST.shrinkFor = 12;
            BURST.spread = 0;
            BURST.dropTag = -1;
            Q.rotationY(spin);
            f.turn(Q);
            PRISM.get().drawMoved(f, BURST);
        }
        f.pop();
    }

    // ---------------------------------------------------------------- the seraph's wings

    private static final int BEAT = 6, STORM = 14, FADE = 24;
    private static final float[] PAIR_SIZE = {1, .6f, .5f}, PAIR_RAISE = {0, .42f, -.95f}, PAIR_HEIGHT = {1.65f, 1.95f, 1.2f};
    private static final int WING = 10;

    /**
     * A wing reaching along +x from its root (the origin), flat across z: a leading edge of gold up to the wrist and out
     * to the tip, coverts of quartz under it, long feathers of white glass tipped with yellow glass.
     */
    private static final BlockMesh.Lazy WING_MESH = BlockMesh.lazy(() -> {
        Voxels v = new Voxels(WING);
        for (int x = 0; x <= WING; x++) {
            float t = x / (float) WING;
            int arm = Math.round(t < .5f ? t * 2 * 4 : 4 - (t - .5f) * 2 * 1.5f);
            v.put(x, arm, 0, GOLD).glow();
            int feather = Math.round(t <= .8f ? 1 + 4 * t : 4.2f - (t - .8f) * 10);
            if ((x & 1) == 1 && t > .4f) {
                feather--;
            }
            for (int d = 1; d <= feather; d++) {
                BlockState s = d <= 2 ? QUARTZ : d == feather ? YELLOW_GLASS : WHITE_GLASS;
                v.put(x, arm - d, 0, s).glow();
            }
        }
        return v;
    }, .5f, .5f, .5f);

    /**
     * Seraph's Wings: three pairs of wings of gold, quartz and glass unfold behind the caster, a halo over it; at its
     * moment they beat forward and a storm of feathers is flung across the cone before it; the wings then crumble.
     */
    static void wings(Frame f, BossProp prop, float age, float since) {
        float span = prop.getSize();
        float reach = prop.getArg();
        float half = SeraphWingsSpell.HALF_ANGLE * Mth.DEG_TO_RAD;
        int seed = prop.getId() * 31;
        float unfold = Anim.ramp(age, 0, 28);
        float sweep = since > 0 ? Mth.sin(Mth.PI * Anim.ramp(since, 0, BEAT * 2)) : 0;
        float fade = 1 - Anim.ramp(since, BEAT, FADE);
        if (fade <= 0) {
            return;
        }
        float lift = .1f * Mth.sin(age * .12f) * (1 - sweep);
        f.push();
        Q.rotationY(-prop.getYRot() * Mth.DEG_TO_RAD);
        f.turn(Q);
        BlockMesh wing = WING_MESH.get();
        for (int pair = 0; pair < PAIR_SIZE.length; pair++) {
            float size = span * PAIR_SIZE[pair] * 1.35f / WING;
            float back = (1 - unfold) * 1.25f - sweep * .9f;
            float raise = PAIR_RAISE[pair] + lift - (1 - unfold) * .5f;
            for (int sd = -1; sd <= 1; sd += 2) {
                f.push().move(sd * .35f, PAIR_HEIGHT[pair], -.5f);
                Q.rotationY(sd > 0 ? back : Mth.PI - back).rotateZ(raise);
                f.turn(Q).scale(size * (.3f + .7f * unfold));
                if (since > BEAT) {
                    CRUMBLE.gone = 1 - fade;
                    CRUMBLE.drop = 2;
                    wing.drawMoved(f, CRUMBLE);
                } else {
                    wing.draw(f);
                }
                f.pop();
            }
        }
        // The halo
        float halo = unfold * fade;
        for (int k = 0; k < 10; k++) {
            float a = k * Mth.TWO_PI / 10 + age * .04f;
            f.block(GLOWSTONE, Mth.cos(a) * .85f - .17f * halo, 3.3f, Mth.sin(a) * .85f - .17f * halo, .34f * halo, true, 1);
        }
        // The storm of feathers, flung across the cone
        if (since > 0 && since < STORM + 8) {
            float end = 1 - Anim.ramp(since, STORM, STORM + 8);
            for (int k = 0; k < 30; k++) {
                float delay = Anim.hash(seed + k * 3) * 4;
                float t = Anim.ramp(since - delay, 0, STORM - 4);
                if (t <= 0) {
                    continue;
                }
                float sd = k % 2 == 0 ? 1 : -1;
                float x0 = sd * span * (.3f + .6f * Anim.hash(seed + k * 5)), y0 = 2.2f + Anim.hash(seed + k * 7) * 1.5f;
                float a = (Anim.hash(seed + k * 11) * 2 - 1) * half;
                float r = reach * (.35f + .65f * Anim.hash(seed + k * 13));
                float x1 = Mth.sin(a) * r, y1 = .4f + Anim.hash(seed + k * 17) * 1.4f, z1 = Mth.cos(a) * r;
                float e = 1 - (1 - t) * (1 - t);
                float x = Mth.lerp(e, x0, x1), y = Mth.lerp(e, y0, y1) + Mth.sin(Mth.PI * e) * 1.5f, z = Mth.lerp(e, -.5f, z1);
                Q.rotationXYZ(since * .4f + k, since * .3f, k * .7f);
                BlockState s = k % 3 == 0 ? YELLOW_GLASS : k % 3 == 1 ? WHITE_GLASS : QUARTZ;
                f.turned(s, x, y, z, .5f * end, Q, true, 1);
            }
        }
        f.pop();
    }
}
