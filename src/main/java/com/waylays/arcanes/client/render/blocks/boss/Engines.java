package com.waylays.arcanes.client.render.blocks.boss;

import com.waylays.arcanes.client.render.blocks.Anim;
import com.waylays.arcanes.client.render.blocks.BlockMesh;
import com.waylays.arcanes.client.render.blocks.Frame;
import com.waylays.arcanes.client.render.blocks.Voxels;
import com.waylays.arcanes.entity.boss.AnnihilationBeam;
import com.waylays.arcanes.entity.boss.RuneWall;
import com.waylays.arcanes.entity.boss.VoidOrb;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import static com.waylays.arcanes.client.render.blocks.boss.BossBlocks.*;

/** The boss's engines, each its own entity: the Annihilation Beam's cannon, the Void Orb, the Rune Prison's wall. */
final class Engines {
    private Engines() {}

    private static final Quaternionf Q = new Quaternionf();

    // ---------------------------------------------------------------- the annihilation beam

    private static final float[] HOOPS = {3.5f, 2.6f, 1.7f};

    /** A hoop round the cannon's axis (+y): polished blackstone, studded with gold every eighth of a turn; its key: which hoop. */
    private static final BlockMesh.Family HOOP = BlockMesh.family(k -> {
        float r = HOOPS[k];
        Voxels v = new Voxels(k + 40);
        v.ring(.5f, 0, .5f, r - 1, r, (x, y, z, rnd) -> {
            float a = (float) Math.atan2(z, x);
            float m = Mth.positiveModulo(a, Mth.PI / 4);
            return m < .16f || m > Mth.PI / 4 - .16f ? GOLD : POLISHED_BLACKSTONE;
        });
        return v;
    }, .5f, .5f, .5f);
    /** The gem at its heart: red glass round redstone. */
    private static final BlockMesh.Lazy GEM = BlockMesh.lazy(() -> new Voxels(41).box(-1, -1, -1, 1, 1, 1, (x, y, z, r) -> x == 0 && y == 0 && z == 0 ? REDSTONE : RED_GLASS),
            .5f, .5f, .5f);
    /** The beam, {@code n} slices long up its axis (+y): a core of redstone in a sheath of red glass. */
    private static final BlockMesh.Family BEAM = BlockMesh.family(n -> new Voxels(n).box(-1, 0, -1, 1, n - 1, 1, (x, y, z, r) -> x == 0 && z == 0 ? REDSTONE : RED_GLASS),
            .5f, 0, .5f);

    /**
     * The Annihilation Beam: an engine of three spinning hoops of blackstone and gold round a gem of red glass hangs over
     * the strip ahead of the caster, its ring of redstone lamps lighting one by one as it charges while sparks of red
     * glass spiral into it; then it fires a beam of red glass round a core of redstone down the whole strip, burning the
     * ground to magma, setting its far end ablaze; the beam thins and the engine fades.
     */
    static void cannon(Frame f, AnnihilationBeam beam, float pt) {
        float age = beam.tickCount + pt;
        float charge = beam.charge(pt);
        float firing = beam.firing(pt);
        int duration = AnnihilationBeam.DURATION;
        boolean fired = firing >= 0;
        float end = 1 - Mth.clamp((firing - duration) / 8f, 0, 1);
        float form = Math.min(1, age / 10f) * end;
        if (form <= 0) {
            return;
        }
        Vec3 forward = beam.forward();
        float fx = (float) forward.x, fz = (float) forward.z;
        float height = (float) AnnihilationBeam.HEIGHT;
        float cx = fx * 2.5f, cy = height + 3.2f, cz = fz * 2.5f;
        float spin = fired ? age * .5f : age * (.05f + .3f * charge * charge);
        float shake = fired && firing < duration ? .05f * Mth.sin(age * 3.1f) : 0;
        float s = form * (.6f + .4f * Math.min(1, charge + (fired ? 1 : 0)));
        // The engine, its axis down the strip
        f.push().move(cx, cy + shake, cz);
        Q.rotationTo(0, 1, 0, fx, 0, fz);
        f.turn(Q).scale(s);
        for (int r = 0; r < HOOPS.length; r++) {
            f.push().move(0, r * .9f - .9f, 0);
            Q.rotationY(spin * (r % 2 == 0 ? 1 : -1.4f) + r);
            f.turn(Q);
            HOOP.get(r).draw(f);
            f.pop();
        }
        int lit = fired ? 12 : (int) (charge * 12.99f);
        for (int k = 0; k < 12; k++) {
            float a = k * Mth.TWO_PI / 12;
            Q.rotationY(-a);
            f.turned(k < lit ? LAMP_ON : LAMP_OFF, Mth.cos(a) * 4.3f, -.9f, Mth.sin(a) * 4.3f, .8f, Q, k < lit, 1);
        }
        f.push();
        Q.rotationY(spin * .7f).rotateX(Mth.PI / 4).rotateZ(Mth.PI / 4);
        f.turn(Q).scale(.6f);
        GEM.get().draw(f, 1, true);
        f.pop();
        f.pop();
        float sx = -fz, sz = fx;
        if (!fired) {
            // Sparks of red glass spiralling into it
            for (int k = 0; k < 12; k++) {
                float t = Mth.frac(age * .05f + Anim.hash(k * 7));
                float a = Anim.hash(k * 13) * Mth.TWO_PI + t * 3;
                float rr = 5 * (1 - t);
                float size = .4f * Mth.sin(t * Mth.PI) * charge;
                if (size < .03f) {
                    continue;
                }
                Q.rotationXYZ(age * .3f + k, age * .2f, 0);
                f.turned(k % 3 == 0 ? REDSTONE : RED_GLASS, cx + sx * Mth.cos(a) * rr, cy + Mth.sin(a) * rr, cz + sz * Mth.cos(a) * rr, size, Q, true, 1);
            }
            return;
        }
        if (end <= 0) {
            return;
        }
        // The beam, sloping down from the muzzle to the strip's far end at the height of a body
        float length = beam.getLength();
        float mx = cx + fx * 2.2f * s, my = cy, mz = cz + fz * 2.2f * s;
        float tx = mx + fx * length, ty = height, tz = mz + fz * length;
        float dx = tx - mx, dy = ty - my, dz = tz - mz;
        float run = Mth.sqrt(dx * dx + dy * dy + dz * dz);
        float flicker = .88f + .12f * Mth.sin(age * 2.3f) + .06f * Mth.sin(age * 5.7f);
        float burst = firing < 6 ? 1 + (1 - firing / 6) * .8f : 1;
        float w = beam.getWidth() * end * flicker * burst;
        float slice = Math.max(.3f, w / 3);
        int n = Mth.clamp(Math.round(run / slice), 1, 96);
        f.push().move(mx, my, mz);
        Q.rotationTo(0, 1, 0, dx / run, dy / run, dz / run).rotateY(spin * .5f);
        f.turn(Q);
        f.push().scale(run / n);
        BEAM.get(n).draw(f, 1, true);
        f.pop();
        // Rings of light racing down it
        for (int k = 0; k < 6; k++) {
            float t = Mth.frac(age * .1f + k / 6f);
            float rr = w * (.75f + .35f * Mth.sin(t * Mth.PI));
            for (int j = 0; j < 8; j++) {
                float a = j * Mth.TWO_PI / 8;
                f.block(k % 2 == 0 ? WHITE_CONCRETE : SHROOMLIGHT, Mth.cos(a) * rr - .25f, t * run - .25f, Mth.sin(a) * rr - .25f, .5f * (1 - t * .5f), true, 1);
            }
        }
        f.pop();
        // The ground it burns to magma, and its far end ablaze
        float half = Math.max(1, w * .45f);
        for (int d = 2; d < (int) length; d++) {
            for (float across = -half + .5f; across < half; across += 1) {
                f.tile(MAGMA, fx * d + sx * across - .5f, .07f, fz * d + sz * across - .5f, 1, 1, true, 1);
            }
        }
        for (int k = 0; k < 5; k++) {
            float a = k * Mth.TWO_PI / 5 + age * .05f;
            float h = (2 + 2 * Anim.hash(k * 5 + (int) (age / 3))) * end;
            Rites.flames(f, FIRE, fx * length + Mth.cos(a) * 1.2f, .07f, fz * length + Mth.sin(a) * 1.2f, h, 1.2f);
        }
    }

    // ---------------------------------------------------------------- the void orb

    /** The orb: a ball of black concrete and obsidian veined with crying obsidian (in small blocks: drawn scaled down). */
    private static final BlockMesh.Lazy ORB = BlockMesh.lazy(() -> new Voxels(66).ball(.5f, .5f, .5f, 3.2f, (x, y, z, r) -> {
        float k = r.nextFloat();
        return k < .2f ? CRYING_OBSIDIAN : k < .55f ? OBSIDIAN : BLACK_CONCRETE;
    }), .5f, .5f, .5f);
    /** The ring round it: purple glass set with amethyst. */
    private static final BlockMesh.Lazy ORB_RING = BlockMesh.lazy(() -> new Voxels(67).ring(.5f, 0, .5f, 4.2f, 5.4f,
            (x, y, z, r) -> r.nextInt(4) == 0 ? AMETHYST : PURPLE_GLASS), .5f, .5f, .5f);

    /** The Void Orb: a ball of small dark blocks, pulsing, a tilted ring of purple glass turning round it. */
    static void orb(Frame f, VoidOrb orb, float pt) {
        float age = orb.age(pt);
        float open = Mth.clamp(age / 8f, 0, 1) * Mth.clamp(orb.left(pt) / 6f, 0, 1);
        if (open <= 0) {
            return;
        }
        float pulse = 1 + Mth.sin(age * .5f) * .07f;
        float size = VoidOrb.RADIUS * open * pulse;
        float mid = orb.getBbHeight() * .5f;
        f.push().move(0, mid, 0);
        Q.rotationXYZ(age * .05f, age * .08f, 0);
        f.turn(Q).scale(size / 3.2f);
        ORB.get().draw(f);
        f.pop();
        f.push().move(0, mid, 0);
        Q.rotationX(70 * Mth.DEG_TO_RAD).rotateY(age * .1f);
        f.turn(Q).scale(size * 1.3f / 5.4f);
        ORB_RING.get().draw(f, 1, true);
        f.pop();
    }

    // ---------------------------------------------------------------- the rune prison's wall

    /**
     * The wall: a ring of purple glass on a footing of obsidian, its height the wall's, pillars of crying obsidian capped
     * with gold round it about every six blocks; its size: its radius.
     */
    private static final BlockMesh.Family WALL = BlockMesh.family(size -> {
        Voxels v = new Voxels(size);
        int h = Math.round(RuneWall.HEIGHT);
        v.ring(.5f, 0, .5f, size - .5f, size + .5f, Voxels.of(OBSIDIAN));
        for (int y = 1; y < h; y++) {
            v.ring(.5f, y, .5f, size - .5f, size + .5f, Voxels.of(PURPLE_GLASS));
        }
        int pillars = Math.max(6, Math.round(Mth.TWO_PI * size / 6));
        for (int k = 0; k < pillars; k++) {
            float a = k * Mth.TWO_PI / pillars;
            int x = Math.round(Mth.cos(a) * size), z = Math.round(Mth.sin(a) * size);
            for (int y = 0; y < h; y++) {
                v.put(x, y, z, CRYING_OBSIDIAN);
            }
            v.put(x, h, z, GOLD).glow();
        }
        return v;
    }, .5f, 0, .5f);

    /** The Rune Prison's wall: rises out of the ground round the arena, stands, and sinks back. */
    static void wall(Frame f, RuneWall wall, float pt) {
        float standing = wall.standing(pt);
        if (standing <= 0) {
            return;
        }
        int r = Math.max(2, Math.round(wall.getRadius()));
        f.push().move(0, -(1 - standing) * (RuneWall.HEIGHT + 1.5f), 0);
        WALL.get(r).draw(f, 1, true);
        f.pop();
    }
}
