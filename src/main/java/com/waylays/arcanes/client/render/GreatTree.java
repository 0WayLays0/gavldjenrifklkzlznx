package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The World Tree built of blocks, as a player would build it: a fluted trunk twisting as it rises, roots running out over the ground, nine great branches, a crown of
 * azalea leaves in flower, vines and glowing fruit hanging under it, its heart alight in the hollows of its foot. Worked out once; then block after block pops into
 * place from its roots up, and at its end the leaves turn, fall, and the wood comes down from the top.
 */
final class GreatTree {
    private static final int LOG = 1, LEAF = 2, BLOOM = 3, HEART = 4;
    /** Half its width in blocks, how deep it goes and how high. */
    private static final int R = 17, LOW = -2, TOP = 33;
    private static final int[][] DIRS = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    private static final ResourceLocation DRY = ArcanesOublies.id("textures/entity/wood/leaves_dry.png"), STRAND = ArcanesOublies.id("textures/entity/wood/strand.png"),
            HEART_TEX = ArcanesOublies.id("textures/entity/wood/heart.png");
    private static GreatTree one;

    private final byte[] grid = new byte[(2 * R + 1) * (TOP - LOW + 1) * (2 * R + 1)];
    private final float[] whenAt = new float[grid.length];
    /** Each block: x, y, z, when it grows (0 to 1). */
    private final List<float[]> cells = new ArrayList<>();
    /** Each face: its block, its side; its corners' shade, darker where blocks meet. */
    private int[] faces;
    private float[] shades;
    /** Each hanging vine: x, y (its top), z, how long, when it grows, whether a fruit hangs from it. */
    private final List<float[]> strands = new ArrayList<>();
    private byte[] kinds;
    private float[] sizes;

    static GreatTree get() {
        if (one == null) {
            one = new GreatTree();
        }
        return one;
    }

    private static float hash(int s) {
        return Blocky.hash(s);
    }

    private static int at(int x, int y, int z) {
        return x < -R || x > R || z < -R || z > R || y < LOW || y > TOP ? -1 : ((x + R) * (TOP - LOW + 1) + y - LOW) * (2 * R + 1) + z + R;
    }

    private void put(float fx, float fy, float fz, int kind, float when) {
        int i = at(Math.round(fx), Math.round(fy), Math.round(fz));
        if (i < 0 || grid[i] == LOG && kind != HEART || grid[i] != 0 && kind != LOG && kind != HEART) {
            return;
        }
        grid[i] = (byte) kind;
        whenAt[i] = when;
    }

    private GreatTree() {
        // The trunk: five ridges winding round it
        for (int y = LOW; y <= 19; y++) {
            float u = Math.max(0, y) / 19f, r = Mth.lerp(u, 2.9f, 1.35f) + 1.7f * (float) Math.pow(1 - u, 7);
            for (int x = -6; x <= 6; x++) {
                for (int z = -6; z <= 6; z++) {
                    float d = Mth.sqrt(x * x + z * z), a = (float) Mth.atan2(z, x);
                    if (d < r * (1 + .20f * Mth.cos(5 * (a + y * .13f)))) {
                        put(x, y, z, LOG, .52f * u);
                    }
                }
            }
        }
        // Its roots
        for (int k = 0; k < 9; k++) {
            float a = k * Mth.TWO_PI / 9 + (hash(k + 3) - .5f) * .4f, len = 6.5f + 5 * hash(k + 20);
            for (float s = 0; s <= 1; s += .02f) {
                float r = 2.4f + s * len, b = a + .28f * Mth.sin(s * 5 + k), y = 3.4f * (1 - s) * (1 - s) * (1 - s) - .25f - .35f * s;
                put(Mth.cos(b) * r, y, Mth.sin(b) * r, LOG, .10f + .35f * s);
                if (s < .45f) {
                    put(Mth.cos(b) * r, y - 1, Mth.sin(b) * r, LOG, .10f + .35f * s);
                }
            }
        }
        // Its heart, deep in four hollows of its foot, each under an arch of bark
        for (int k = 0; k < 4; k++) {
            int dx = DIRS[new int[]{0, 1, 4, 5}[k]][0], dz = DIRS[new int[]{0, 1, 4, 5}[k]][2];
            for (int y = 2; y <= 6; y++) {
                for (int side = -2; side <= 2; side++) {
                    boolean open = y >= 3 && y <= 5 && Math.abs(side) <= (y == 5 ? 0 : 1), arch = !open && Math.abs(side) <= (y == 2 ? 1 : y == 6 ? 0 : y == 5 ? 1 : 2);
                    for (int d = 5; d >= 1; d--) {
                        int i = at(dx * d + dz * side, y, dz * d + dx * side);
                        if (open && d > 1) {
                            grid[i] = 0;
                        } else if (open && grid[i] == LOG) {
                            grid[i] = HEART;
                        } else if (arch && (d == 2 || d == 3)) {
                            put(dx * d + dz * side, y, dz * d + dx * side, LOG, .14f + .02f * y);
                        }
                    }
                }
            }
        }
        // The great branches, two lesser ones off each, and leaves about their ends
        List<float[]> crowns = new ArrayList<>();
        for (int k = 0; k < 9; k++) {
            float a = k * Mth.TWO_PI / 9 + (hash(k * 3 + 50) - .5f) * .5f, r = 7.5f + 3.5f * hash(k * 3 + 51), y1 = 16.5f + 5.5f * hash(k * 3 + 52), y0 = 10.5f + 4.5f * hash(k * 3 + 53);
            for (float s = 0; s <= 1; s += .025f) {
                float x = Mth.cos(a + .25f * s) * r * s, z = Mth.sin(a + .25f * s) * r * s, y = Mth.lerp(s * s * .6f + s * .4f, y0, y1), when = .46f + .22f * s;
                put(x, y, z, LOG, when);
                if (s < .55f) {
                    put(x, y - 1, z, LOG, when);
                }
            }
            float ex = Mth.cos(a + .25f) * r, ez = Mth.sin(a + .25f) * r;
            crowns.add(new float[]{ex, y1 + .5f, ez, 3.7f, 2.3f});
            for (int t = -1; t <= 1; t += 2) {
                float b = a + t * .75f, sx = Mth.cos(a + .15f) * r * .6f, sz = Mth.sin(a + .15f) * r * .6f, sy = Mth.lerp(.45f, y0, y1);
                for (float s = 0; s <= 1; s += .08f) {
                    put(sx + Mth.cos(b) * 3.4f * s, sy + 2.6f * s, sz + Mth.sin(b) * 3.4f * s, LOG, .62f + .12f * s);
                }
                crowns.add(new float[]{sx + Mth.cos(b) * 3.6f, sy + 3, sz + Mth.sin(b) * 3.6f, 2.9f, 1.9f});
            }
        }
        for (int k = 0; k < 7; k++) {
            float a = k * Mth.TWO_PI / 7, r = k == 0 ? 0 : 4.6f;
            crowns.add(new float[]{Mth.cos(a) * r, 24 + 2.6f * hash(k + 90) + (k == 0 ? 2.5f : 0), Mth.sin(a) * r, 4.6f, 3});
        }
        for (float[] c : crowns) {
            int n = Mth.ceil(c[3]) + 1;
            for (int dx = -n; dx <= n; dx++) {
                for (int dy = -n; dy <= n; dy++) {
                    for (int dz = -n; dz <= n; dz++) {
                        int x = Math.round(c[0]) + dx, y = Math.round(c[1]) + dy, z = Math.round(c[2]) + dz;
                        float vy = (dy < 0 ? dy * 1.7f : dy) / c[4], q = (dx * dx + dz * dz) / (c[3] * c[3]) + vy * vy;
                        if (q < 1 - .42f * hash(x * 7349 + y * 911 + z * 3571)) {
                            boolean flowers = hash(Math.floorDiv(x, 2) * 31 + Math.floorDiv(y, 2) * 17 + Math.floorDiv(z, 2) * 57) < .33f;
                            put(x, y, z, flowers ? BLOOM : LEAF, .66f + .20f * Math.min(1, q) + .12f * hash(x * 3 + y * 5 + z * 11));
                        }
                    }
                }
            }
        }
        bake();
    }

    private boolean full(int x, int y, int z) {
        int i = at(x, y, z);
        return i >= 0 && grid[i] != 0;
    }

    private void bake() {
        List<int[]> f = new ArrayList<>();
        List<float[]> s = new ArrayList<>();
        List<Byte> k = new ArrayList<>();
        for (int x = -R; x <= R; x++) {
            for (int y = LOW; y <= TOP; y++) {
                for (int z = -R; z <= R; z++) {
                    int i = at(x, y, z);
                    if (grid[i] == 0) {
                        continue;
                    }
                    int cell = cells.size();
                    cells.add(new float[]{x, y, z, whenAt[i]});
                    k.add(grid[i]);
                    for (int d = 0; d < 6; d++) {
                        int[] n = DIRS[d];
                        if (y < 0 || y + n[1] < 0 || full(x + n[0], y + n[1], z + n[2])) {
                            continue;
                        }
                        float[] q = new float[4];
                        for (int c = 0; c < 4; c++) {
                            int[] o = corner(d, c), a = {n[0] == 0 ? o[0] : 0, n[1] == 0 ? o[1] : 0, n[2] == 0 ? o[2] : 0};
                            // The two ways along the face, and the corner between them
                            int[] a1 = n[0] == 0 ? new int[]{a[0], 0, 0} : new int[]{0, a[1], 0}, a2 = {a[0] - a1[0], a[1] - a1[1], a[2] - a1[2]};
                            int near = (full(x + n[0] + a1[0], y + n[1] + a1[1], z + n[2] + a1[2]) ? 1 : 0) + (full(x + n[0] + a2[0], y + n[1] + a2[1], z + n[2] + a2[2]) ? 1 : 0);
                            if (near < 2 && full(x + n[0] + a[0], y + n[1] + a[1], z + n[2] + a[2])) {
                                near++;
                            }
                            // Darker in the crown's heart than on its outside
                            float deep = grid[i] == LEAF || grid[i] == BLOOM ? .86f + .14f * Mth.clamp((y - 14) / 12f, 0, 1) : 1;
                            q[c] = (1 - .17f * near) * deep;
                        }
                        f.add(new int[]{cell, d});
                        s.add(q);
                    }
                    if ((grid[i] == LEAF || grid[i] == BLOOM) && y > 10 && !full(x, y - 1, z) && !full(x, y - 2, z) && hash(x * 71 + z * 13 + y) < .16f) {
                        strands.add(new float[]{x, y - .5f, z, 1.5f + Math.round(5 * hash(x * 5 + z * 7)) * .5f, .88f + .08f * hash(x + z * 31), hash(x * 17 + z * 3) < .42f ? 1 : 0});
                    }
                }
            }
        }
        faces = new int[f.size() * 2];
        shades = new float[f.size() * 4];
        for (int i = 0; i < f.size(); i++) {
            faces[i * 2] = f.get(i)[0];
            faces[i * 2 + 1] = f.get(i)[1];
            System.arraycopy(s.get(i), 0, shades, i * 4, 4);
        }
        kinds = new byte[k.size()];
        for (int i = 0; i < kinds.length; i++) {
            kinds[i] = k.get(i);
        }
        sizes = new float[kinds.length];
    }

    /** Corner {@code c} of side {@code d}: -1 or 1 along each way. */
    private static int[] corner(int d, int c) {
        int i = c == 1 || c == 2 ? 1 : -1, j = c >= 2 ? 1 : -1;
        return switch (d) {
            case 0 -> new int[]{1, j, -i};
            case 1 -> new int[]{-1, j, i};
            case 2 -> new int[]{i, 1, -j};
            case 3 -> new int[]{i, -1, j};
            case 4 -> new int[]{i, j, 1};
            default -> new int[]{-i, j, -1};
        };
    }

    private static final int[][][] CORNERS = new int[6][4][];

    static {
        for (int d = 0; d < 6; d++) {
            for (int c = 0; c < 4; c++) {
                CORNERS[d][c] = corner(d, c);
            }
        }
    }

    /** Whether a block of leaves has turned, {@code end} ticks into the tree's end. */
    private static boolean turned(int cell, float end) {
        return end > 2 + 22 * hash(cell * 3 + 1);
    }

    private static float fallsAt(int cell, boolean wood, float when) {
        return wood ? 48 + 30 * (1 - when) + 6 * hash(cell * 7) : 22 + 32 * hash(cell * 5 + 2);
    }

    /**
     * Draws it, its trunk's middle block on the origin: {@code risen} (0 to 1) of it grown, {@code end} ticks since its end began (less than 0 while it stands).
     */
    void draw(PoseStack ps, MultiBufferSource b, int light, float risen, float end, float age) {
        for (int i = 0; i < sizes.length; i++) {
            float when = cells.get(i)[3], t = Mth.clamp((risen * 1.06f - when) / .06f, 0, 1), size = t >= 1 ? 1 : t <= 0 ? 0 : t * (1 + .5f * Mth.sin(t * Mth.PI));
            if (end > 0) {
                size *= 1 - Mth.clamp((end - fallsAt(i, kinds[i] == LOG || kinds[i] == HEART, when)) / 4, 0, 1);
            }
            sizes[i] = size;
        }
        PoseStack.Pose p = ps.last();
        float dry = Mth.clamp(end / 45, 0, 1);
        pass(WoodArt.bark(b), p, LOG, end, false, light, dry);
        pass(b.getBuffer(RenderType.entityCutoutNoCull(HEART_TEX)), p, HEART, end, false, 0xF000F0, dry * .8f);
        pass(WoodArt.leaves(b, false), p, LEAF, end, false, light, 0);
        pass(WoodArt.leaves(b, true), p, BLOOM, end, false, light, 0);
        if (end > 0) {
            VertexConsumer c = b.getBuffer(RenderType.entityCutoutNoCull(DRY));
            pass(c, p, LEAF, end, true, light, 0);
            pass(c, p, BLOOM, end, true, light, 0);
        }
        hang(ps, b, light, risen, end, age);
        if (end < 40) {
            // The life climbing its bark in pulses
            VertexConsumer sap = WoodArt.sap(b);
            for (int f = 0; f < faces.length / 2; f++) {
                int cell = faces[f * 2];
                float y = cells.get(cell)[1];
                if (kinds[cell] != LOG || sizes[cell] < 1 || y > 15 || y < 0) {
                    continue;
                }
                float k = (.16f + .5f * (float) Math.pow(.5f + .5f * Mth.sin(age * .12f - y * .55f), 3)) * (1 - y / 17) * Mth.clamp(1 - end / 40, 0, 1);
                face(sap, p, f, 1.004f, 0xF000F0, WoodArt.seen(k * 1.3f), false);
            }
        }
    }

    private void pass(VertexConsumer c, PoseStack.Pose p, int kind, float end, boolean dry, int light, float faded) {
        for (int f = 0; f < faces.length / 2; f++) {
            int cell = faces[f * 2];
            if (kinds[cell] != kind || sizes[cell] <= .01f || end > 0 && (kind == LEAF || kind == BLOOM) && turned(cell, end) != dry) {
                continue;
            }
            // (the heart is brightest in its middle)
            int tint = kind == LOG ? Blocky.shade(-1, .90f + .16f * hash(cell * 11)) : kind == HEART && Math.min(Math.abs(cells.get(cell)[0]), Math.abs(cells.get(cell)[2])) > .5f ? Blocky.shade(-1, .74f) : -1;
            if (faded > 0) {
                tint = mix(tint, 0xFF9A9088, faded * .7f);
            }
            face(c, p, f, sizes[cell], light, tint, true);
        }
    }

    private static int mix(int a, int b, float t) {
        int r = (int) Mth.lerp(t, a >> 16 & 255, b >> 16 & 255), g = (int) Mth.lerp(t, a >> 8 & 255, b >> 8 & 255), l = (int) Mth.lerp(t, a & 255, b & 255);
        return 0xFF000000 | r << 16 | g << 8 | l;
    }

    private void face(VertexConsumer c, PoseStack.Pose p, int f, float size, int light, int tint, boolean shaded) {
        float[] q = cells.get(faces[f * 2]);
        int d = faces[f * 2 + 1];
        int[] n = DIRS[d];
        for (int k = 0; k < 4; k++) {
            int[] o = CORNERS[d][k];
            RenderHelper.vertex(c, p, q[0] + o[0] * size * .5f, q[1] + .5f + o[1] * size * .5f, q[2] + o[2] * size * .5f, k == 1 || k == 2 ? 1 : 0, k >= 2 ? 0 : 1,
                    shaded ? Blocky.shade(tint, shades[f * 4 + k]) : tint, light, n[0], n[1], n[2]);
        }
    }

    /** What hangs under its crown: vines, and fruit alight at the ends of some; and at its end, what falls. */
    private void hang(PoseStack ps, MultiBufferSource b, int light, float risen, float end, float age) {
        PoseStack.Pose p = ps.last();
        float left = Mth.clamp(1 - (end - 8) / 26, 0, 1);
        if (left > 0) {
            VertexConsumer c = b.getBuffer(RenderType.entityCutoutNoCull(STRAND));
            Vector3f wide = new Vector3f(), up = new Vector3f(0, 1, 0);
            for (int i = 0; i < strands.size(); i++) {
                float[] s = strands.get(i);
                float len = s[3] * Mth.clamp((risen * 1.06f - s[4]) / .10f, 0, 1) * left;
                if (len < .1f) {
                    continue;
                }
                for (int k = 0; k < 2; k++) {
                    wide.set(Mth.cos(.8f + k * 1.571f), 0, Mth.sin(.8f + k * 1.571f));
                    Blocky.sheet(c, p, s[0], s[1] + .5f - len / 2, s[2], wide, .5f, up, len / 2, 0, 0, light, -1);
                }
            }
            c = WoodArt.white(b);
            for (int i = 0; i < strands.size(); i++) {
                float[] s = strands.get(i);
                if (s[5] < 1 || risen * 1.06f - s[4] < .09f || left < .5f) {
                    continue;
                }
                float y = s[1] + .5f - s[3] * left, beat = .5f + .5f * Mth.sin(age * .09f + i);
                Blocky.box(c, p, s[0], y - .19f, s[2], .19f, .19f, .19f, 0xF000F0, mix(0xFFB8E860, 0xFFFFF0A0, beat), i);
                Blocky.box(c, p, s[0], y - .19f, s[2], .125f, .25f, .125f, 0xF000F0, 0xFFFFFBD0, i);
                Blocky.box(c, p, s[0], y + .03f, s[2], .19f, .03f, .19f, light, 0xFF4E7A2C, i);
            }
        }
        if (end <= 0) {
            return;
        }
        for (int pass = 0; pass < 2; pass++) {
            boolean wood = pass == 1;
            VertexConsumer c = wood ? WoodArt.bark(b) : b.getBuffer(RenderType.entityCutoutNoCull(DRY));
            for (int i = 0; i < kinds.length; i += wood ? 5 : 9) {
                if ((kinds[i] == LOG) != wood || kinds[i] == HEART) {
                    continue;
                }
                float[] q = cells.get(i);
                float t = end - fallsAt(i, wood, q[3]), g = wood ? .035f : .012f;
                if (t < 0 || q[1] < 1) {
                    continue;
                }
                float land = Mth.sqrt(2 * q[1] / (2 * g)), y = q[1] - g * t * t, s = (wood ? .30f : .25f) * Mth.clamp(1 - (t - land) / 10, 0, 1);
                if (s <= .02f) {
                    continue;
                }
                float drift = wood ? .02f : .07f;
                ps.pushPose();
                ps.translate(q[0] + (hash(i) - .5f) * t * drift, Math.max(s, y + .5f), q[2] + (hash(i + 1) - .5f) * t * drift);
                if (t < land) {
                    ps.mulPose(com.mojang.math.Axis.YP.rotation(t * .15f + i));
                    ps.mulPose(com.mojang.math.Axis.XP.rotation(t * .11f));
                }
                Blocky.box(c, ps.last(), 0, 0, 0, s, s, s, light, -1, i);
                ps.popPose();
            }
        }
    }

    int size() {
        return faces.length / 2;
    }
}
