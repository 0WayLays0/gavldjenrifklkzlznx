package com.waylays.arcanes.client.render.nexus;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.waylays.arcanes.client.render.TokenRender;
import com.waylays.arcanes.client.render.umbra.Dark;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import static com.waylays.arcanes.client.render.nexus.Film.hash;
import static com.waylays.arcanes.client.render.nexus.Film.on;
import static com.waylays.arcanes.client.render.nexus.Stage.mix;

/**
 * What goes through them as the Nexus becomes theirs: fifteen glimpses in under six seconds, each shorter than the one before, cut on the beats of a heart. The Bureau, its corridor that does not end, its
 * guards, what it kept; those they have been; at last, themselves. Nothing of the place is seen meanwhile. (All of them are as dark as each other: it is quick, it does not blink.)
 */
final class Visions {
    private static final int CORRIDOR = 0, GUARDS = 1, LAB = 2, MIRROR = 3, DOUBLES = 4, FACE = 5, COIN = 6, TWO = 7;
    static final float FROM = 95.4f, TO = Film.FALLS;
    /** How long each lasts, what it is of, and which time round (the last lasts until the end). */
    private static final float[] LAST = {.55f, .50f, .46f, .42f, .38f, .34f, .32f, .28f, .26f, .24f, .22f, .21f, .20f, .20f};
    private static final int[] OF = {CORRIDOR, GUARDS, LAB, MIRROR, DOUBLES, CORRIDOR, FACE, GUARDS, COIN, LAB, DOUBLES, CORRIDOR, GUARDS, FACE, TWO}, ROUND = {0, 0, 0, 0, 0, 1, 0, 1, 0, 1, 1, 2, 2, 1, 0};
    private static final float[] BEGINS = new float[OF.length + 1];

    static {
        BEGINS[0] = FROM;
        for (int i = 0; i < LAST.length; i++) {
            BEGINS[i + 1] = BEGINS[i] + LAST[i];
        }
        BEGINS[OF.length] = TO;
    }

    private static final ResourceLocation GUARD = Stage.tex("guard"), WHITE = Stage.tex("white"), GLOW = Stage.tex("glow"), RUNE = Stage.tex("rune"), IRON = Stage.tex("iron"), FACET = Stage.tex("facet");
    private static final ResourceLocation STONE = game("smooth_stone"), WALL = game("white_concrete"), WOOD = game("dark_oak_planks"), ORANGE = game("orange_concrete"), COPPER = game("copper_block"), QUARTZ = game("quartz_block_top");
    private static final int BLACK = 0xFF000000, PALE = 0xFFE8ECF8, LAMP = 0xFFFFE2BC, AMBER = 0xFFFFA04C;

    private Visions() {}

    /** The game's own blocks, as the player's resource pack has them. */
    private static ResourceLocation game(String block) {
        return ResourceLocation.fromNamespaceAndPath("minecraft", "textures/block/" + block + ".png");
    }

    private static Vector3f v(float x, float y, float z) {
        return new Vector3f(x, y, z);
    }

    /** Which of them is seen at {@code t}; -1 for none. */
    static int at(float t) {
        if (t < FROM || t >= TO) {
            return -1;
        }
        int i = 0;
        while (t >= BEGINS[i + 1]) {
            i++;
        }
        return i;
    }

    /** The eye in the {@code i}th. */
    static Film.Eye eye(int i, float t) {
        float u = Mth.clamp((t - BEGINS[i]) / (BEGINS[i + 1] - BEGINS[i]), 0, 1);
        int k = ROUND[i];
        Film.Eye e = new Film.Eye();
        switch (OF[i]) {
            case CORRIDOR -> set(e, 0, k == 2 ? 1.7f : 2.2f, 9 - 3.5f * u, 0, k == 2 ? 1.6f : 2.0f, 0, k == 2 ? 58 : 70 - 8 * u, k == 1 ? .30f : k == 2 ? -.12f : 0);
            case GUARDS -> set(e, k == 1 ? -1.0f : .6f, 1.5f, 4.4f - .7f * u, 0, 1.35f, 0, k == 0 ? 54 : 46, k == 2 ? .16f : 0);
            case LAB -> set(e, -1.5f, 1.5f, 8.4f - .8f * u, 0, 2.3f, 0, 60, k == 1 ? -.20f : 0);
            case MIRROR -> set(e, -.95f, 1.85f, 3.9f - .4f * u, .05f, 1.4f, -1, 46, 0);
            case DOUBLES -> set(e, 0, 1.75f, 4.2f - .8f * u, 0, 1.45f, -4, 56 - 6 * u, k == 1 ? .22f : 0);
            case FACE -> set(e, .10f, 1.66f, 1.35f - .25f * u, 0, 1.62f, 0, 40, 0);
            case COIN -> set(e, 0, 1.6f, 1.7f - .2f * u, 0, 1.6f, 0, 50, 0);
            default -> set(e, 2.7f - .5f * u, 1.62f, 0, 0, 1.45f, 0, 40 - 4 * u, 0);
        }
        return e;
    }

    private static void set(Film.Eye e, float x, float y, float z, float tx, float ty, float tz, float fov, float roll) {
        e.at.set(x, y, z);
        e.to.set(tx, ty, tz);
        e.fov = fov;
        e.roll = roll;
    }

    static void draw(Stage s, ResourceLocation skin, boolean slim) {
        int i = at(s.t);
        if (i < 0) {
            return;
        }
        float u = Mth.clamp((s.t - BEGINS[i]) / (BEGINS[i + 1] - BEGINS[i]), 0, 1);
        int k = ROUND[i];
        s.noon = .75f;
        s.fill = -.42f;
        switch (OF[i]) {
            case CORRIDOR -> corridor(s, skin, slim, k, u);
            case GUARDS -> guards(s, skin, slim, k, u);
            case LAB -> lab(s, skin, slim, k, u);
            case MIRROR -> mirror(s, skin, slim);
            case DOUBLES -> doubles(s, skin, slim, k, u);
            case FACE -> {
                // Head down, as it came to them
                float[] p = Film.pose(0, 1.62f + 1.62f, 0, Mth.PI, Film.TILT, Mth.PI, Film.NOD, .04f, Film.R_OUT, .1f, Film.L_OUT, .1f);
                body(s, new Puppet(s, p, slim), skin, k == 1, 0xFFFFFFFF);
            }
            case COIN -> {
                s.ps.pushPose();
                s.ps.translate(0, 1.6f, 0);
                s.ps.mulPose(Axis.YP.rotation(s.t * 9));
                s.ps.mulPose(Axis.XP.rotation(Mth.HALF_PI));
                TokenRender.token(s.ps, s.b, 1.05f, LightTexture.FULL_BRIGHT, .85f, .85f, .85f);
                s.ps.popPose();
            }
            default -> two(s, skin, slim, u);
        }
        s.noon = 0;
        s.fill = 0;
    }

    /** Someone, in {@code skin}, or as black as they have become. */
    private static void body(Stage s, Puppet p, ResourceLocation skin, boolean black, int tint) {
        if (black) {
            p.draw(s.b.getBuffer(Dark.of(skin)), Dark.look(.55f, .55f, 0, 1), Puppet.DARK);
        } else {
            p.draw(s.solid(skin), tint, Puppet.LIT);
        }
    }

    // ---------------------------------------------------------------- the Bureau

    /** How bright its corridor is at ({@code y}, {@code z}): a pool of light under each lamp, and darker the further. */
    private static int lamp(float y, float z, float far) {
        float d = Math.abs(z - 6 * Mth.floor(z / 6) - 3) / 3, k = (.40f + .42f * d + .06f * y / 6) * (float) Math.exp(z / far);
        return mix(BLACK, 0xFFFFE6C8, Math.min(1, k));
    }

    /** A strip along the corridor, from (x0, y0) to (x1, y1) across, its picture once a block. */
    private static void strip(Stage s, ResourceLocation tex, float x0, float y0, float x1, float y1, float dim, float far) {
        VertexConsumer c = s.solid(tex);
        float wide = Mth.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0));
        for (int z = 12; z > -60; z -= 3) {
            int a = mix(BLACK, lamp(y0, z, far), dim), b = mix(BLACK, lamp(y1, z, far), dim), d = mix(BLACK, lamp(y1, z - 3, far), dim), e = mix(BLACK, lamp(y0, z - 3, far), dim);
            s.flat(c, v(x0, y0, z), v(x1, y1, z), v(x1, y1, z - 3), v(x0, y0, z - 3), 0, 0, wide, 0, wide, 3, 0, 3, a, b, d, e);
        }
    }

    /** The corridor: pale walls over dark wood, a line of orange, the same doors and the same lamps, without end. */
    private static void hall(Stage s, float far) {
        strip(s, STONE, -4, 0, -1, 0, .80f, far);
        strip(s, ORANGE, -1, .002f, 1, .002f, .55f, far);
        strip(s, STONE, 1, 0, 4, 0, .80f, far);
        strip(s, QUARTZ, 4, 5.6f, -4, 5.6f, .60f, far);
        for (int e = -1; e <= 1; e += 2) {
            strip(s, WOOD, e * 4, 0, e * 4, 1.2f, .75f, far);
            strip(s, ORANGE, e * 3.98f, 1.2f, e * 3.98f, 1.5f, .75f, far);
            strip(s, WALL, e * 4, 1.5f, e * 4, 5.6f, .72f, far);
            for (int z = 9; z > -57; z -= 6) {
                int dark = mix(BLACK, lamp(1, z, far), .10f), rim = mix(BLACK, lamp(2, z, far), .80f), lit = mix(BLACK, AMBER, (float) Math.exp(z / far) * .8f);
                float x = e * 3.95f, w = e * 3.92f;
                s.bare(s.solid(COPPER), v(x, 0, z + 1.35f), v(x, 0, z - 1.35f), v(x, 3.5f, z - 1.35f), v(x, 3.5f, z + 1.35f), 0, 0, 2, 3, rim, rim, rim, rim);
                s.bare(s.solid(WHITE), v(w, 0, z + 1.1f), v(w, 0, z - 1.1f), v(w, 3.25f, z - 1.1f), v(w, 3.25f, z + 1.1f), 0, 0, 1, 1, dark, dark, dark, dark);
                s.bare(s.solid(WHITE), v(w, 3.7f, z + .35f), v(w, 3.7f, z - .35f), v(w, 3.85f, z - .35f), v(w, 3.85f, z + .35f), 0, 0, 1, 1, lit, lit, lit, lit);
            }
        }
        for (int z = 9; z > -57; z -= 6) {
            int c = mix(BLACK, LAMP, Math.min(1, 1.1f * (float) Math.exp(z / far)));
            s.bare(s.solid(WHITE), v(-1.1f, 5.58f, z - .8f), v(1.1f, 5.58f, z - .8f), v(1.1f, 5.58f, z + .8f), v(-1.1f, 5.58f, z + .8f), 0, 0, 1, 1, c, c, c, c);
            s.sprite(s.glow(GLOW), 0, 5.4f, z, 1.9f, 0, mix(BLACK, LAMP, .30f * (float) Math.exp(z / far)));
        }
    }

    /** Someone who goes away down it, a guard; then comes, themselves; then is there, black. */
    private static void corridor(Stage s, ResourceLocation skin, boolean slim, int k, float u) {
        hall(s, 16);
        float step = u * 3.2f + 1, z = k == 0 ? -1.5f - 1.2f * u : k == 1 ? -3 + 2.6f * u : 2.4f;
        float[] p = Film.pose(0, 0, z, k == 0 ? 0 : Mth.PI, Film.R_LEG, .5f * Mth.sin(step), Film.L_LEG, -.5f * Mth.sin(step), Film.R_ARM, -.4f * Mth.sin(step), Film.L_ARM, .4f * Mth.sin(step), Film.R_OUT, .05f, Film.L_OUT, .05f);
        body(s, new Puppet(s, p, slim), k == 0 ? GUARD : skin, k == 2, 0xFFFFEAD4);
    }

    /** Five of its guards; five with one face; five with none. */
    private static void guards(Stage s, ResourceLocation skin, boolean slim, int k, float u) {
        hall(s, 9);
        for (int i = 0; i < 5; i++) {
            float x = (i - 2) * 1.12f, z = -.35f * Math.abs(i - 2);
            float[] p = Film.pose(x, 0, z, Mth.PI, Film.LOOK, k == 0 ? .5f * (hash(i + 5) - .5f) * (1 - u) : 0, Film.NOD, k == 1 ? .12f : 0, Film.CANT, k == 1 ? .20f * (hash(i + 9) - .5f) : 0, Film.R_OUT, .04f, Film.L_OUT, .04f);
            Puppet q = new Puppet(s, p, slim).straight();
            if (k == 2) {
                body(s, q, GUARD, true, 0);
                continue;
            }
            // Their faces, at first; then theirs
            q.draw(s.solid(GUARD), 0xFFFFEAD4, Puppet.LIT, k == 0 ? 36 : 24, 1);
            if (k == 1) {
                q.draw(s.solid(skin), 0xFFFFEAD4, Puppet.LIT, 24, -1);
            }
        }
    }

    /** What it kept, and studied; then what is left of that. */
    private static void lab(Stage s, ResourceLocation skin, boolean slim, int k, float u) {
        // A round of pale stone in the dark, pillars about it
        for (int i = 0; i < 24; i++) {
            float a = i * Mth.TWO_PI / 24, b = a + Mth.TWO_PI / 24;
            for (int r = 0; r < 4; r++) {
                float r0 = r * 1.9f, r1 = r0 + 1.9f;
                int c0 = mix(BLACK, 0xFFE8E2DC, .62f * (float) Math.exp(-r0 / 4.2f)), c1 = mix(BLACK, 0xFFE8E2DC, .62f * (float) Math.exp(-r1 / 4.2f));
                s.flat(s.solid(STONE), v(Mth.sin(a) * r0, 0, Mth.cos(a) * r0), v(Mth.sin(b) * r0, 0, Mth.cos(b) * r0), v(Mth.sin(b) * r1, 0, Mth.cos(b) * r1), v(Mth.sin(a) * r1, 0, Mth.cos(a) * r1), Mth.sin(a) * r0, Mth.cos(a) * r0,
                        Mth.sin(b) * r0, Mth.cos(b) * r0, Mth.sin(b) * r1, Mth.cos(b) * r1, Mth.sin(a) * r1, Mth.cos(a) * r1, c0, c0, c1, c1);
            }
        }
        for (int i = 0; i < 8; i++) {
            float a = (i + .5f) * Mth.TWO_PI / 8, x = Mth.sin(a) * 5.2f, z = Mth.cos(a) * 5.2f;
            if (z > 3) {
                continue;
            }
            float[][] o = {{-.5f, .5f, .5f, .5f}, {.5f, .5f, .5f, -.5f}, {-.5f, -.5f, -.5f, .5f}};
            for (int f = 0; f < 3; f++) {
                int low = mix(BLACK, 0xFFE8E2DC, f == 0 ? .34f : .20f), top = mix(BLACK, 0xFFE8E2DC, .04f);
                s.bare(s.solid(WALL), v(x + o[f][0], 0, z + o[f][1]), v(x + o[f][2], 0, z + o[f][3]), v(x + o[f][2], 7, z + o[f][3]), v(x + o[f][0], 7, z + o[f][1]), 0, 0, 1, 7, low, low, top, top);
            }
        }
        // What floats about it: panes of light with its signs
        VertexConsumer g = s.glow(WHITE), signs = s.glow(RUNE);
        for (int i = 0; i < 4; i++) {
            float a = -1.35f + i * .9f, x = Mth.sin(a) * 2.6f, z = Mth.cos(a) * 1.4f - .6f, y = 2.3f + .25f * (i % 2), w = .55f, k0 = (k == 1 ? .35f * (hash(Mth.floor(s.t * 11) + i) > .4f ? 1 : 0) : .55f);
            int pane = mix(BLACK, i % 2 == 0 ? AMBER : 0xFF9CC8E8, .16f * k0 / .55f), line = mix(BLACK, i % 2 == 0 ? AMBER : 0xFF9CC8E8, k0);
            float cx = Mth.cos(a * .5f) * w, cz = -Mth.sin(a * .5f) * w;
            s.bare(g, v(x - cx, y - .38f, z - cz), v(x + cx, y - .38f, z + cz), v(x + cx, y + .38f, z + cz), v(x - cx, y + .38f, z - cz), 0, 0, 1, 1, pane, pane, pane, pane);
            for (int r = 0; r < 3; r++) {
                float h = y + .22f - .22f * r, q = (hash(i * 7 + r) * 7 % 7) / 8;
                s.bare(signs, v(x - cx * .8f, h - .08f, z - cz * .8f + .01f), v(x + cx * .8f, h - .08f, z + cz * .8f + .01f), v(x + cx * .8f, h + .08f, z + cz * .8f + .01f), v(x - cx * .8f, h + .08f, z - cz * .8f + .01f), 0, 0, .75f, 1, line, line, line, line);
            }
        }
        if (k == 0) {
            crystal(s, 2.35f, .52f);
        }
        for (int e = -1; e <= 1; e += 2) {
            // Two who look at it; two who do not look at anything
            float[] p = k == 0 ? Film.pose(e * 1.15f, 0, 3.2f, e * -.25f, Film.NOD, -.18f, Film.R_OUT, .05f, Film.L_OUT, .05f) : Film.pose(e * 1.5f, .16f, 2.4f + .3f * e, .6f * e, Film.TILT, Mth.HALF_PI * e, Film.R_OUT, .4f, Film.L_LEG, .4f);
            body(s, new Puppet(s, p, slim), GUARD, false, 0xFFFFEAD4);
        }
    }

    /** The Nexus as they first saw it: small, black, shut in. */
    private static void crystal(Stage s, float y, float size) {
        float[][] rows = {{-2.35f, .02f}, {-1.5f, .88f}, {1.05f, 1.02f}, {2.65f, .02f}};
        VertexConsumer c = s.solid(FACET), g = s.glow(WHITE);
        for (int r = 0; r < 3; r++) {
            for (int k = 0; k < 6; k++) {
                float a = k * Mth.TWO_PI / 6 + .3f, b = a + Mth.TWO_PI / 6, r0 = rows[r][1] * size, r1 = rows[r + 1][1] * size, y0 = y + rows[r][0] * size, y1 = y + rows[r + 1][0] * size;
                Vector3f p0 = v(Mth.sin(a) * r0, y0, Mth.cos(a) * r0), p1 = v(Mth.sin(b) * r0, y0, Mth.cos(b) * r0), p2 = v(Mth.sin(b) * r1, y1, Mth.cos(b) * r1), p3 = v(Mth.sin(a) * r1, y1, Mth.cos(a) * r1);
                int col = k % 2 == 0 ? 0xFF24252C : 0xFF17181D, edge = mix(BLACK, PALE, .5f);
                s.bare(c, p0, p1, p2, p3, 0, 0, .3f, .6f, col, col, col, col);
                NexusArt.ribbon(s, g, p0, p3, .010f, edge, edge);
                NexusArt.ribbon(s, g, p3, p2, .008f, edge, edge);
            }
        }
        s.sprite(s.glow(GLOW), 0, y, 0, 1.6f, 0, mix(BLACK, PALE, .28f));
    }

    // ---------------------------------------------------------------- themselves

    /** They look at themselves in a glass; who looks back is a guard. */
    private static void mirror(Stage s, ResourceLocation skin, boolean slim) {
        int rim = 0xFFB88A66;
        float w = .85f, h = 2.5f, o = .12f;
        s.bare(s.solid(WHITE), v(-w, .15f, -2.6f), v(w, .15f, -2.6f), v(w, h, -2.6f), v(-w, h, -2.6f), 0, 0, 1, 1, 0xFF1C1E24, 0xFF1C1E24, 0xFF2C3038, 0xFF2C3038);
        for (int e = -1; e <= 1; e += 2) {
            s.bare(s.solid(COPPER), v(e * w, .15f - o, 0), v(e * (w + o), .15f - o, 0), v(e * (w + o), h + o, 0), v(e * w, h + o, 0), 0, 0, .15f, 2.5f, rim, rim, rim, rim);
        }
        s.bare(s.solid(COPPER), v(-w, h, 0), v(w, h, 0), v(w, h + o, 0), v(-w, h + o, 0), 0, 0, 2, .15f, rim, rim, rim, rim);
        s.bare(s.solid(COPPER), v(-w, .15f - o, 0), v(w, .15f - o, 0), v(w, .15f, 0), v(-w, .15f, 0), 0, 0, 2, .15f, rim, rim, rim, rim);
        body(s, new Puppet(s, Film.pose(.10f, 0, 1.45f, 0, Film.R_OUT, .05f, Film.L_OUT, .05f), slim), skin, false, 0xFFFFFFFF);
        body(s, new Puppet(s, Film.pose(.10f, 0, -1.45f, Mth.PI, Film.R_OUT, .05f, Film.L_OUT, .05f, Film.CANT, .08f), slim), GUARD, false, 0xFFC8D0E0);
    }

    /** All those they have been, in two rows; then all black but one. */
    private static void doubles(Stage s, ResourceLocation skin, boolean slim, int k, float u) {
        for (int i = 0; i < 16; i++) {
            float e = i % 2 == 0 ? -1 : 1, z = 1.2f - 1.35f * (i / 2), x = e * (1.05f + .05f * (i / 2)), dim = (float) Math.exp((z - 1.2f) / 5.5f);
            float[] p = Film.pose(x, 0, z, Mth.PI - e * .30f, Film.LOOK, e * .9f * (1 - on(u, .1f, .6f)), Film.R_OUT, .04f, Film.L_OUT, .04f);
            body(s, new Puppet(s, p, slim), skin, k == 1 && i != 5, mix(BLACK, 0xFFFFFFFF, dim));
        }
        // (black on black: a little grey for them to stand on)
        s.sprite(s.glow(GLOW), 0, 1.4f, -11, 6.5f, 0, mix(BLACK, 0xFF8A90A4, k == 1 ? .75f : .35f));
    }

    /** The one they were, the one they are; and there is only one. */
    private static void two(Stage s, ResourceLocation skin, boolean slim, float u) {
        s.sprite(s.glow(GLOW), -2.4f, 1.4f, 0, 3.4f, 0, mix(BLACK, 0xFF8A90A4, .60f));
        body(s, new Puppet(s, Film.pose(0, 0, -.44f, Mth.PI, Film.NOD, .02f, Film.R_OUT, .04f, Film.L_OUT, .04f), slim), skin, true, 0);
        float line = Mth.lerp(on(u, .22f, .95f), -3, 35);
        Puppet was = new Puppet(s, Film.pose(0, 0, .44f, 0, Film.NOD, .02f + .25f * u, Film.R_OUT, .04f, Film.L_OUT, .04f), slim);
        was.draw(s.solid(skin), 0xFFFFFFFF, Puppet.LIT, line, -1);
        for (int i = 0; i < 22; i++) {
            float q = (hash(i + 30) + u * 1.4f) % 1;
            Vector3f p = was.round(Mth.clamp(line - 1 + 3 * hash(i + 40), 0, 31), i * 2.4f, 3);
            s.sprite(s.solid(WHITE), p.x + .25f * q * (hash(i + 50) - .5f), p.y + .35f * q, p.z + .5f * q, .018f * (1 - q), i, 0xFFB8BCC8);
        }
    }
}
