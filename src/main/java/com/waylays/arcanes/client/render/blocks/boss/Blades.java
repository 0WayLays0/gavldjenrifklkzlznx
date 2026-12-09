package com.waylays.arcanes.client.render.blocks.boss;

import com.waylays.arcanes.client.render.blocks.Anim;
import com.waylays.arcanes.client.render.blocks.BlockMesh;
import com.waylays.arcanes.client.render.blocks.Frame;
import com.waylays.arcanes.client.render.blocks.Motion;
import com.waylays.arcanes.client.render.blocks.Voxels;
import com.waylays.arcanes.entity.boss.BossProp;
import com.waylays.arcanes.entity.boss.BossTelegraph;
import com.waylays.arcanes.spells.boss.PendulumSpell;
import com.waylays.arcanes.spells.boss.ReapersScytheSpell;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import static com.waylays.arcanes.client.render.blocks.boss.BossBlocks.*;

/** The edged things: the Judgment Blade, the Thousand Blades' swords, pillars of light, the wheel, the scythe, the pendulum. */
final class Blades {
    private Blades() {}

    private static final Quaternionf Q = new Quaternionf();
    private static final Quaternionf R = new Quaternionf();
    private static final Motion.Burst BURST = new Motion.Burst();
    private static final Motion.Crumble CRUMBLE = new Motion.Crumble();

    // ---------------------------------------------------------------- swords

    /**
     * A sword {@code length} blocks long, its pommel at the origin, its point up (+y), flat across x: a gold pommel, a
     * dark oak grip, a gold guard with glowing ends, a blade of quartz with a gold fuller, its point of glowstone.
     */
    private static Voxels sword(int length, int guard) {
        Voxels v = new Voxels(length);
        v.put(0, 0, 0, GOLD).glow();
        int grip = Math.max(2, length / 7);
        for (int y = 1; y <= grip; y++) {
            v.put(0, y, 0, DARK_OAK_LOG);
        }
        int g = grip + 1;
        for (int x = -guard; x <= guard; x++) {
            v.put(x, g, 0, Math.abs(x) == guard ? GLOWSTONE : GOLD).glow();
            if (guard > 2 && Math.abs(x) < guard) {
                v.put(x, g, 1, GOLD).glow();
                v.put(x, g, -1, GOLD).glow();
            }
        }
        int tip = Math.max(2, length / 8);
        for (int y = g + 1; y < length; y++) {
            boolean point = y >= length - tip;
            v.put(0, y, 0, point ? GLOWSTONE : GOLD).glow();
            if (!point) {
                v.put(-1, y, 0, QUARTZ).glow();
                v.put(1, y, 0, QUARTZ).glow();
            }
        }
        return v;
    }

    private static final BlockMesh.Family BLADE = BlockMesh.family(length -> sword(length, 3), .5f, 0, .5f);
    private static final BlockMesh.Lazy SWORD = BlockMesh.lazy(() -> sword(13, 2), .5f, 0, .5f);
    private static final float SWING_TICKS = 6;

    /**
     * The Judgment Blade: a giant sword of blocks as long as its strip, built from its pommel up to its point standing on
     * the strip's head; it hovers, then in the last ticks of its warning swings down along the strip, and breaks apart
     * there into its blocks.
     */
    static void blade(Frame f, BossProp prop, float age, float since) {
        int length = Math.max(8, Math.round(prop.getSize()));
        BlockMesh mesh = BLADE.get(length);
        float swing = Mth.clamp((since + SWING_TICKS) / SWING_TICKS, 0, 1);
        float tilt = Mth.HALF_PI * swing * swing;
        float hover = (1 - swing) * (1.5f + Mth.sin(age * .15f) * .25f);
        f.push().move(0, hover, 0);
        Q.rotationY(-prop.getYRot() * Mth.DEG_TO_RAD).rotateX(tilt);
        f.turn(Q);
        if (since < 3) {
            // Built from its pommel up as it shows
            mesh.drawUpTo(f, Anim.line(age, 0, 15) * length, 1, false);
        } else {
            BURST.at(0, length * .5f, 0, since - 3);
            BURST.speed = .2f;
            BURST.lift = .3f;
            BURST.gravity = .06f;
            BURST.shrinkFrom = 6;
            BURST.shrinkFor = 10;
            BURST.spread = 6;
            BURST.reach = length * .5f;
            BURST.dropTag = -1;
            mesh.drawMoved(f, BURST);
        }
        f.pop();
    }

    /**
     * One of the Thousand Blades: a sword of small blocks forms over its caster among the others, hangs pointing up and
     * leaning toward its mark, then dives up, over and down onto it, plants itself point first, and crumbles.
     */
    static void sword(Frame f, BossProp prop, float pt, float age, float since) {
        float length = prop.getSize();
        float until = -since;
        Vec3 from = prop.getFrom().subtract(prop.getPosition(pt));
        float appear = Anim.ramp(age, 0, 8);
        // Leaning toward its mark while it hangs
        float lx = (float) -from.x, lz = (float) -from.z;
        float ll = Mth.sqrt(lx * lx + lz * lz);
        float rx = ll > 1.0E-3f ? lx / ll * .3f : 0, rz = ll > 1.0E-3f ? lz / ll * .3f : 0;
        float rl = Mth.sqrt(rx * rx + 1 + rz * rz);
        rx /= rl;
        float ry = 1 / rl;
        rz /= rl;
        float bob = .18f * Mth.sin(age * .17f + prop.getId());
        float hx = rx * length * .5f + (float) from.x, hy = ry * length * .5f + (float) from.y + bob, hz = rz * length * .5f + (float) from.z;
        float tx, ty, tz, dx, dy, dz;
        float gone = 0;
        if (until > SwordPath.DIVE) {
            tx = hx;
            ty = hy;
            tz = hz;
            dx = rx;
            dy = ry;
            dz = rz;
        } else if (until > 0) {
            float k = 1 - until / SwordPath.DIVE;
            float e = k * k * (1.6f - .6f * k);
            SwordPath.at(hx, hy, hz, rx, ry, rz, length, e);
            tx = SwordPath.x;
            ty = SwordPath.y;
            tz = SwordPath.z;
            SwordPath.at(hx, hy, hz, rx, ry, rz, length, Math.min(1, e + .02f));
            float ax = SwordPath.x, ay = SwordPath.y, az = SwordPath.z;
            SwordPath.at(hx, hy, hz, rx, ry, rz, length, Math.max(0, e - .02f));
            dx = ax - SwordPath.x;
            dy = ay - SwordPath.y;
            dz = az - SwordPath.z;
            float dl = Mth.sqrt(dx * dx + dy * dy + dz * dz);
            if (dl < 1.0E-4f) {
                dx = 0;
                dy = -1;
                dz = 0;
            } else {
                dx /= dl;
                dy /= dl;
                dz /= dl;
            }
        } else {
            tx = 0;
            ty = -length * .2f;
            tz = 0;
            dx = 0;
            dy = -1;
            dz = 0;
            gone = Anim.line(-until, 8, 18);
        }
        float l = length * (.35f + .65f * appear);
        float voxel = l / 13f;
        // The mesh's +y (pommel to point) along the sword's way, turned about itself a little
        Q.rotationTo(0, 1, 0, dx, dy, dz);
        R.rotationY((Anim.hash(prop.getId()) - .5f) * 1.2f);
        Q.mul(R);
        f.push().move(tx - dx * l, ty - dy * l, tz - dz * l).turn(Q).scale(voxel);
        if (gone > 0) {
            CRUMBLE.gone = gone;
            CRUMBLE.drop = 2;
            SWORD.get().drawMoved(f, CRUMBLE);
        } else {
            SWORD.get().draw(f);
        }
        f.pop();
    }

    /** The dive of a Thousand Blades' sword: a curve up, over and down onto its mark. */
    private static final class SwordPath {
        static final int DIVE = 9;
        static float x, y, z;

        static void at(float hx, float hy, float hz, float rx, float ry, float rz, float length, float e) {
            float p1x = hx + rx * 5, p1y = hy + ry * 5, p1z = hz + rz * 5;
            float p2y = Math.max(hy, 6) + 4;
            float p3y = -length * .2f;
            float u = 1 - e;
            float a = u * u * u, b = 3 * u * u * e, c = 3 * u * e * e, d = e * e * e;
            x = hx * a + p1x * b;
            y = hy * a + p1y * b + p2y * c + p3y * d;
            z = hz * a + p1z * b;
        }
    }

    // ---------------------------------------------------------------- pillars

    /** A pillar: a core of the attack's glowing block in a sheath of its glass, a lit block on top; its key: style * 4 + width. */
    private static final BlockMesh.Family PILLAR = BlockMesh.family(key -> {
        BossTelegraph.Style style = BossTelegraph.Style.byId(key / 4);
        int w = Math.max(1, key % 4);
        Voxels v = new Voxels(key);
        BlockState core = BossBlocks.fill(style), sheath = BossBlocks.glass(style), top = BossBlocks.edgeOn(style);
        int h = 12;
        for (int y = 0; y < h; y++) {
            for (int x = -1; x <= w; x++) {
                for (int z = -1; z <= w; z++) {
                    boolean in = x >= 0 && x < w && z >= 0 && z < w;
                    boolean corner = (x == -1 || x == w) && (z == -1 || z == w);
                    if (in) {
                        v.put(x, y, z, y == h - 1 ? top : core).glow();
                    } else if (!corner && y < h - 1) {
                        v.put(x, y, z, sheath).glow();
                    }
                }
            }
        }
        return v;
    }, 0, 0, 0);

    /** A pillar of light: bursting up out of the ground, standing a moment, then sinking back and crumbling. */
    static void pillar(Frame f, BossProp prop, float age) {
        int w = Mth.clamp(Math.round(prop.getSize() * .9f), 1, 3);
        BlockMesh mesh = PILLAR.get(prop.getStyle().ordinal() * 4 + w);
        float grow = Anim.ramp(age, 0, 3);
        float sink = Anim.ramp(age, 10, 22);
        f.push().move(-w * .5f, -(1 - grow) * 12 - sink * sink * 9, -w * .5f);
        if (age < 8) {
            mesh.draw(f);
        } else {
            CRUMBLE.gone = Anim.line(age, 8, 22);
            CRUMBLE.drop = 1.5f;
            mesh.drawMoved(f, CRUMBLE);
        }
        f.pop();
    }

    // ---------------------------------------------------------------- the executioner's wheel

    /** The wheel, its axle along x: a rim of blackstone seamed with magma, iron spokes, a gold hub, eight iron blades tipped with redstone. */
    private static final BlockMesh.Lazy WHEEL = BlockMesh.lazy(() -> {
        Voxels v = new Voxels(77);
        v.hoop(0, .5f, .5f, 2.5f, 3.5f, (x, y, z, r) -> r.nextInt(4) == 0 ? MAGMA : POLISHED_BLACKSTONE);
        for (int k = 0; k < 4; k++) {
            float a = k * Mth.PI / 4;
            int y = Math.round(Mth.cos(a) * 2.4f), z = Math.round(Mth.sin(a) * 2.4f);
            v.line(0, y, z, 0, -y, -z, Voxels.of(IRON));
        }
        for (int k = 0; k < 8; k++) {
            float a = k * Mth.PI / 4 + Mth.PI / 8;
            v.put(0, Math.round(Mth.cos(a) * 4), Math.round(Mth.sin(a) * 4), IRON);
            v.put(0, Math.round(Mth.cos(a) * 5), Math.round(Mth.sin(a) * 5), REDSTONE).glow();
        }
        for (int x = -1; x <= 1; x++) {
            v.put(x, 0, 0, GOLD).glow();
        }
        return v;
    }, .5f, .5f, .5f);

    /**
     * The Executioner's Wheel: forms at the head of its strip spinning ever faster, rolls down the whole strip in the
     * ticks its parts land, leaving a furrow of fire, and bursts apart at its end.
     */
    static void wheel(Frame f, BossProp prop, float pt, float age, float since) {
        Vec3 to = prop.getTo().subtract(prop.getPosition(pt));
        float run = (float) Math.sqrt(to.x * to.x + to.z * to.z);
        float rolling = Math.max(1, prop.getArg());
        float rolled = Mth.clamp((since + rolling) / rolling, 0, 1);
        float dist = rolled * run;
        float form = Anim.ramp(age, 0, 16);
        float spin = .006f * Math.min(age, 60) * Math.min(age, 60) + Math.max(0, age - 60) * .72f + dist / 4.5f;
        f.push();
        Q.rotationY(-prop.getYRot() * Mth.DEG_TO_RAD);
        f.turn(Q);
        // Its furrow of fire
        int burnt = (int) dist;
        float fade = 1 - Anim.line(since, 4, prop.lingerTicks());
        if (fade > 0) {
            for (int k = 1; k <= burnt; k++) {
                float s = .8f * fade + .2f;
                f.block(FIRE, -s * .5f, 0, k - s * .5f, s, true, 1);
            }
        }
        f.move(0, 4.2f * form, dist).scale(.3f + .7f * form);
        Q.rotationX(spin);
        f.turn(Q);
        if (since < 0) {
            WHEEL.get().draw(f);
        } else {
            BURST.at(0, 0, 0, since);
            BURST.speed = .4f;
            BURST.lift = .35f;
            BURST.gravity = .06f;
            BURST.shrinkFrom = 5;
            BURST.shrinkFor = 8;
            BURST.spread = 0;
            BURST.dropTag = -1;
            WHEEL.get().drawMoved(f, BURST);
        }
        f.pop();
    }

    // ---------------------------------------------------------------- the reaper and its scythe

    /** The Reaper, facing +z over the caster's feet: a robe of black wool, a hood with a face of bone and eyes of crying obsidian, a great scythe. */
    private static final BlockMesh.Lazy REAPER = BlockMesh.lazy(() -> {
        Voxels v = new Voxels(666);
        for (int y = 3; y <= 9; y++) {
            float r = 2.3f - (y - 3) * .14f;
            int layer = y;
            v.ring(.5f, y, .5f, -1, r, (x, yy, z, rnd) -> layer == 3 && rnd.nextInt(3) == 0 ? null : rnd.nextInt(5) == 0 ? GRAY_WOOL : BLACK_WOOL);
        }
        v.ring(.5f, 9, .5f, -1, 2.1f, Voxels.of(BLACK_WOOL));
        v.box(-1, 10, -1, 1, 12, 1, BLACK_WOOL);
        for (int x = -1; x <= 1; x++) {
            v.put(x, 10, 1, BONE);
            v.put(x, 11, 1, x == 0 ? BONE : CRYING_OBSIDIAN).glow();
            v.put(x, 12, 2, BLACK_WOOL);
        }
        // Sleeves down to bony hands gripping the haft
        v.line(-2, 9, 0, -1, 6, 2, Voxels.of(BLACK_WOOL));
        v.line(2, 9, 0, 1, 7, 2, Voxels.of(BLACK_WOOL));
        v.put(-1, 6, 3, BONE);
        v.put(1, 7, 3, BONE);
        // The haft, bound with gold, from behind its head down to the blade's collar
        v.line(-1, 13, -1, 1, 2, 5, (x, y, z, r) -> y % 3 == 0 ? GOLD : DARK_OAK_LOG);
        // The blade: a curve of blackstone out to its tip, its inner edge of glowing iron
        for (int k = 0; k <= 24; k++) {
            float t = k / 24f, u = 1 - t;
            float bx = u * u * 1 + 2 * u * t * -3 + t * t * -8;
            float bz = u * u * 5 + 2 * u * t * 8.5f + t * t * 6;
            float by = 2 - t * 1.2f;
            int x = Math.round(bx), y = Math.round(by), z = Math.round(bz);
            v.put(x, y, z, BLACKSTONE);
            if (t < .5f) {
                v.put(x, y - 1, z, BLACKSTONE);
            }
            v.put(x, y, z - 1, IRON).glow();
        }
        return v;
    }, .5f, 0, .5f);

    /** The Reaper's turn (radians, from the caster's facing round to its left) {@code hit} ticks after the first reap. */
    private static float reap(float hit, int sweep) {
        float reap = 6;
        if (hit < 0) {
            return Mth.HALF_PI + .35f * Anim.ramp(hit, -20, 0);
        }
        if (hit < reap) {
            return Mth.HALF_PI + .35f - (Mth.PI + .35f) * Anim.ramp(hit, 0, reap);
        }
        if (hit < sweep) {
            return -Mth.HALF_PI;
        }
        return -Mth.HALF_PI - Mth.PI * Anim.ramp(hit, sweep, sweep + reap);
    }

    /**
     * Reaper's Scythe: the Reaper rises over its caster, ten blocks of robe and bone, its scythe reaching out along the
     * ground; it reaps half a turn in front, then half a turn behind, and crumbles away.
     */
    static void scythe(Frame f, BossProp prop, float age, float hit) {
        int sweep = ReapersScytheSpell.SWEEP;
        float appear = Anim.ramp(age, 0, 16);
        float gone = Anim.line(hit, sweep + 12, sweep + 26);
        float size = (1 - (1 - appear) * (1 - appear)) * prop.getSize() / 9f;
        if (size < .02f || gone >= 1) {
            return;
        }
        f.push().move(0, Mth.sin(age * .12f) * .2f, 0);
        Q.rotationY(-prop.getYRot() * Mth.DEG_TO_RAD + reap(hit, sweep));
        f.turn(Q).scale(size);
        if (gone > 0) {
            CRUMBLE.gone = gone;
            CRUMBLE.drop = 3;
            REAPER.get().drawMoved(f, CRUMBLE);
        } else {
            REAPER.get().draw(f);
        }
        f.pop();
    }

    // ---------------------------------------------------------------- the pendulum

    private static final float PIVOT = 15;
    private static final float ROD = PIVOT - 1.3f;

    /** The pendulum hanging from its pivot (the origin): a gold gear, a long chain, a crescent blade of deepslate edged in glowing iron, a gold hub. */
    private static final BlockMesh.Lazy PENDULUM = BlockMesh.lazy(() -> {
        Voxels v = new Voxels(1515);
        for (int k = 0; k < 14; k++) {
            float a = k * Mth.TWO_PI / 14;
            v.put(Math.round(Mth.cos(a) * 1.6f), Math.round(Mth.sin(a) * 1.6f), 0, GOLD).glow();
        }
        v.put(0, 0, 0, GOLD).glow();
        int hub = Math.round(ROD - 2.2f);
        for (int y = 1; y < hub; y++) {
            v.put(0, -y, 0, CHAIN_Y);
        }
        for (int x = -5; x <= 5; x++) {
            for (int y = -5; y <= 0; y++) {
                float d = Mth.sqrt(x * x + y * y);
                float a = Math.abs((float) Math.atan2(x, -y));
                if (d >= 2 && d <= 4.2f && a <= 1.35f) {
                    v.put(x, -hub + y, 0, d > 3.2f ? IRON : DEEPSLATE_TILES);
                    if (d > 3.2f) {
                        v.glow();
                    }
                }
            }
        }
        v.put(0, -hub, 0, GOLD).glow();
        v.put(0, -hub - 1, 0, BONE);
        return v;
    }, .5f, .5f, .5f);

    /** The pendulum's angle (radians) {@code hit} ticks after its first pass. */
    private static float pendulumAngle(float hit, int swing, int swings, float amp) {
        if (hit < -swing * .5f) {
            return -amp;
        }
        float last = (swings - 1) * swing + swing * .5f;
        return amp * Mth.sin(Mth.PI * Math.min(hit, last) / swing);
    }

    /**
     * Pendulum of Doom: hung from a gold gear high over the strip, drawn back to one end, trembling; let go, it swings
     * through the strip back and forth, then rises back into the sky.
     */
    static void pendulum(Frame f, BossProp prop, float pt, float age, float hit) {
        int swing = PendulumSpell.SWING, swings = PendulumSpell.SWINGS;
        float form = Anim.ramp(age, 0, 18);
        float done = (swings - 1) * swing + swing * .5f;
        float rise = Anim.ramp(hit, done + 4, done + 24);
        if (rise >= 1) {
            return;
        }
        float amp = (float) Math.asin(Math.min(.95f, prop.getSize() * .5f / ROD));
        float theta = pendulumAngle(hit, swing, swings, amp);
        if (hit < -swing * .5f) {
            theta += Mth.sin(age * 1.7f) * .01f * Anim.ramp(hit, -40, -swing * .5f);
        }
        Vec3 from = prop.getFrom().subtract(prop.getPosition(pt));
        f.push().move((float) from.x, (float) from.y + (1 - form) * 6 + rise * rise * 20, (float) from.z);
        Q.rotationY(-(prop.getYRot() + 90) * Mth.DEG_TO_RAD).rotateZ(theta);
        f.turn(Q);
        PENDULUM.get().draw(f);
        f.pop();
    }
}
