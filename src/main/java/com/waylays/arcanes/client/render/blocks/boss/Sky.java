package com.waylays.arcanes.client.render.blocks.boss;

import com.waylays.arcanes.client.render.blocks.Anim;
import com.waylays.arcanes.client.render.blocks.BlockMesh;
import com.waylays.arcanes.client.render.blocks.Frame;
import com.waylays.arcanes.client.render.blocks.Voxels;
import com.waylays.arcanes.entity.boss.BossProp;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import static com.waylays.arcanes.client.render.blocks.boss.BossBlocks.*;

/** What happens in the sky: the Eclipse, the storm of the Wrath of the Heavens and its bolts. */
final class Sky {
    private Sky() {}

    private static final Quaternionf Q = new Quaternionf();

    // ---------------------------------------------------------------- the eclipse

    static final int BANDS = 3, TOTALITY = 32, BURN = 16, PASS = 20;
    private static final float SUN = 6;

    /** The sun: a flat disc of shroomlight edged with glowstone, lying in the sky. */
    private static final BlockMesh.Lazy SUN_DISC = BlockMesh.lazy(() -> {
        Voxels v = new Voxels(5);
        v.ring(.5f, 0, .5f, -1, SUN, (x, y, z, r) -> x * x + z * z < SUN * SUN * .45f ? SHROOMLIGHT : GLOWSTONE);
        return v;
    }, .5f, .5f, .5f);
    /** The moon that covers it: a disc of black concrete. */
    private static final BlockMesh.Lazy MOON_DISC = BlockMesh.lazy(() -> new Voxels(6).ring(.5f, 0, .5f, -1, SUN + .4f, Voxels.of(BLACK_CONCRETE)), .5f, .5f, .5f);

    /**
     * Eclipse: a sun of glowing blocks kindles high over the arena and a black disc slides over it; at totality a corona
     * of violet glass flares round it, and the ground burns in soul fire band by band from the middle outward, each band
     * its own moment; then the dark passes on and the sun dwindles away.
     */
    static void eclipse(Frame f, BossProp prop, float pt, float age, float first) {
        float height = (float) (prop.getFrom().y - prop.getPosition(pt).y);
        float zone = prop.getSize();
        float step = Math.max(1, prop.getArg());
        int seed = prop.getId() * 31;
        float sinceLast = first - (BANDS - 1) * step;
        float kindle = Anim.ramp(age, 0, 10);
        float cover = Anim.ramp(age, 4, TOTALITY);
        float pass = Anim.ramp(sinceLast, BURN, BURN + PASS);
        float total = cover * (1 - pass);
        float size = (.3f + .7f * kindle) * (1 - .85f * pass);
        float flare = 0;
        for (int k = 0; k < BANDS; k++) {
            float s = first - k * step;
            if (s >= 0) {
                flare = Math.max(flare, (float) Math.exp(-s / 5));
            }
        }
        float gone = Anim.ramp(sinceLast, BURN + PASS, BURN + PASS + 8);
        if (gone < 1 && size > .02f) {
            f.push().move(0, height, 0);
            Q.rotationY(age * .004f);
            f.turn(Q).scale(size);
            SUN_DISC.get().draw(f, 1, true);
            // The corona: rays of violet glass round it, flaring at totality and as each band strikes
            float corona = total * (.75f + .25f * Mth.sin(age * .11f)) + flare * .5f * total;
            if (corona > .05f) {
                for (int k = 0; k < 18; k++) {
                    float a = k * Mth.TWO_PI / 18 + Anim.hash(seed + k) * .2f;
                    float len = (3 + 5 * Anim.hash(seed + k * 3)) * corona;
                    float ca = Mth.cos(a), sa = Mth.sin(a);
                    f.bar(PURPLE_GLASS, ca * (SUN + .6f), 0, sa * (SUN + .6f), ca * (SUN + .6f + len), 0, sa * (SUN + .6f + len), 1, .8f, true, 1);
                }
            }
            // The dark disc sliding over it, then on past it
            float slide = ((1 - cover) - pass) * SUN * 2.3f;
            f.move(slide, -1.3f, 0);
            MOON_DISC.get().draw(f);
            f.pop();
        }
        // The bands burning in soul fire, from the middle outward
        for (int k = 0; k < BANDS; k++) {
            float s = first - k * step;
            if (s < 0 || s > BURN + 4) {
                continue;
            }
            float r0 = zone * k / BANDS, r1 = zone * (k + 1) / BANDS;
            float rise = Mth.sin(Mth.PI * Mth.clamp(s / BURN, 0, 1));
            for (int j = 0; j < 2; j++) {
                float r = Mth.lerp((j + 1) / 3f, r0, r1);
                int n = Math.max(6, (int) (Mth.TWO_PI * r / 1.9f));
                for (int i = 0; i < n; i++) {
                    float a = i * Mth.TWO_PI / n + j * .4f + k;
                    float h = (2.2f + 1.6f * j) * rise * (.75f + .5f * Anim.hash(seed + k * 97 + j * 31 + i));
                    Rites.flames(f, SOUL_FIRE, Mth.cos(a) * r, .05f, Mth.sin(a) * r, h, 1.1f);
                }
            }
        }
    }

    // ---------------------------------------------------------------- the storm and its bolts

    static final int GATHER = 30, BOLT = 8;
    private static final int ARMS = 3;

    /**
     * Wrath of the Heavens: a storm gathers high over the arena block by block, three arms of dark wool wound round an
     * eye rimmed with blue glass, flickering with light inside; while it calls its bolts it turns; then it thins away.
     */
    static void storm(Frame f, BossProp prop, float pt, float age, float since) {
        float height = (float) (prop.getFrom().y - prop.getPosition(pt).y);
        float radius = prop.getSize();
        int seed = prop.getId() * 31;
        float gather = Anim.ramp(age, 0, GATHER);
        float thin = since > 0 ? Anim.ramp(since, 0, GATHER) : 0;
        float body = gather * (1 - thin);
        if (body <= 0) {
            return;
        }
        BlockMesh cloud = CLOUD.get(Math.round(radius));
        f.push().move(0, height, 0);
        Q.rotationY(-age * .012f);
        f.turn(Q);
        cloud.drawUpTo(f, body, 1, false);
        // Light flickering inside it
        int beat = (int) (age / 3);
        if (age - beat * 3 < 1.6f) {
            for (int j = 0; j < 2; j++) {
                float a = Anim.hash(seed + beat * 7 + j * 3) * Mth.TWO_PI;
                float r = radius * (.3f + .6f * Anim.hash(seed + beat * 5 + j));
                float x = Mth.cos(a) * r, z = Mth.sin(a) * r;
                f.block(SEA_LANTERN, x - .6f, -1.6f, z - .6f, 1.2f * body, true, 1);
                f.block(SEA_LANTERN, x + .4f, -1.2f, z - .2f, .8f * body, true, 1);
            }
        }
        f.pop();
    }

    /**
     * The storm's cloud: three arms of dark wool wound round an eye rimmed with blue glass, each block keyed at random
     * (so it gathers and thins block by block); its size, its radius.
     */
    private static final BlockMesh.Family CLOUD = BlockMesh.family(size -> {
        Voxels v = new Voxels(size * 77L);
        for (int arm = 0; arm < ARMS; arm++) {
            for (int k = 0; k < 26; k++) {
                float t = k / 25f;
                float r = size * (.25f + .8f * t);
                float a = arm * Mth.TWO_PI / ARMS + t * 3.2f;
                float y = -2.5f * (1 - t);
                v.ball(Mth.cos(a) * r, y, Mth.sin(a) * r, .9f + 1.4f * t, (x, yy, z, rnd) -> {
                    float c = rnd.nextFloat();
                    return c < .45f ? GRAY_WOOL : c < .8f ? LIGHT_GRAY_WOOL : BLACK_WOOL;
                });
            }
        }
        v.ring(.5f, -2, .5f, size * .26f, size * .26f + 1.2f, Voxels.of(LIGHT_BLUE_GLASS));
        v.randomKeys();
        return v;
    }, 0, 0, 0);

    /**
     * A bolt: a jagged line of glowing blocks, light blue glass round a core of sea lantern, from the storm to the ground
     * with a fork; it flickers out.
     */
    static void bolt(Frame f, BossProp prop, float pt, float since) {
        if (since < 0 || since > BOLT) {
            return;
        }
        Vec3 from = prop.getFrom().subtract(prop.getPosition(pt));
        int seed = prop.getId() * 31;
        float k = since < 2 ? 1 : since < 3 ? .35f : since < 5 ? .85f : .5f * (1 - (since - 5) / (BOLT - 5));
        if (k <= .05f) {
            return;
        }
        int segs = 9;
        float px = (float) from.x, py = (float) from.y, pz = (float) from.z;
        float forkX = 0, forkY = 0, forkZ = 0;
        for (int i = 1; i <= segs; i++) {
            float t = i / (float) segs;
            float jx = i == segs ? 0 : (Anim.hash(seed + i * 3) - .5f) * 2.6f;
            float jz = i == segs ? 0 : (Anim.hash(seed + i * 5) - .5f) * 2.6f;
            float x = (float) from.x * (1 - t) + jx, y = (float) from.y * (1 - t), z = (float) from.z * (1 - t) + jz;
            segment(f, px, py, pz, x, y, z, k);
            if (i == 4) {
                forkX = x;
                forkY = y;
                forkZ = z;
            }
            px = x;
            py = y;
            pz = z;
        }
        // The fork, reaching out and down
        float a = Anim.hash(seed + 11) * Mth.TWO_PI;
        float bx = forkX, by = forkY, bz = forkZ;
        for (int i = 1; i <= 3; i++) {
            float x = forkX + Mth.cos(a) * i * 1.8f + (Anim.hash(seed + i * 13) - .5f) * 1.2f;
            float y = forkY - i * forkY * .14f;
            float z = forkZ + Mth.sin(a) * i * 1.8f + (Anim.hash(seed + i * 17) - .5f) * 1.2f;
            segment(f, bx, by, bz, x, y, z, k * .6f);
            bx = x;
            by = y;
            bz = z;
        }
        // Where it strikes: the ground glows blue a moment
        if (since < 4) {
            for (int x = -1; x <= 0; x++) {
                for (int z = -1; z <= 0; z++) {
                    f.tile(LIGHT_BLUE_GLASS, x, .07f, z, 1, 1, true, .8f);
                }
            }
        }
    }

    private static void segment(Frame f, float x0, float y0, float z0, float x1, float y1, float z1, float k) {
        f.bar(LIGHT_BLUE_GLASS, x0, y0, z0, x1, y1, z1, .9f, .9f * k, true, 1);
        f.bar(SEA_LANTERN, x0, y0, z0, x1, y1, z1, .9f, .4f * k, true, 1);
    }
}
