package com.waylays.arcanes.client.render.lotus;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.Blocky;
import com.waylays.arcanes.client.render.RenderHelper;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.boss.Sculpt;
import com.waylays.arcanes.client.render.ritual.RitualMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * What Lotus Magic's models are made of, all of it in flat-sided pieces and square pixels as the game builds its own: the
 * lotus itself (rings of petals, each a few slabs folded down its middle, stepped to a point, white at the root and
 * deepening to rose, trimmed all round in gold; a heart of gold stamens and a green seed head), its round notched leaves,
 * its stems, the seed pod, the knotted root that grows in the mud; and what makes it shine: stars of light like a
 * jewel's, a gleam running up the petals, pillars, rings and mandalas.
 * <p>
 * Shapes are built in the model's own space (a flower stands on its origin, one block is about its outer petals' length)
 * and drawn under a pose that only moves and scales them, so the eye can be carried into that space with {@link #eye}.
 */
public final class LotusMesh {
    public static final ResourceLocation PETAL = ArcanesOublies.id("textures/entity/lotus/petal.png");
    public static final ResourceLocation LEAF = ArcanesOublies.id("textures/entity/lotus/leaf.png");
    public static final ResourceLocation POD = ArcanesOublies.id("textures/entity/lotus/pod.png");
    public static final ResourceLocation FIBRE = ArcanesOublies.id("textures/entity/lotus/fibre.png");
    public static final ResourceLocation ROOT = ArcanesOublies.id("textures/entity/lotus/root.png");
    public static final ResourceLocation MUD = ArcanesOublies.id("textures/entity/lotus/mud.png");
    public static final ResourceLocation MANDALA = ArcanesOublies.id("textures/entity/lotus/mandala.png");

    public static final ResourceLocation HEART_MANDALA = ArcanesOublies.id("textures/entity/lotus/heart_mandala.png");
    public static final ResourceLocation MIRE = ArcanesOublies.id("textures/entity/lotus/mire.png");
    public static final ResourceLocation POND = ArcanesOublies.id("textures/entity/lotus/pond.png");
    private static final ResourceLocation RIPPLES_0 = ArcanesOublies.id("textures/entity/lotus/ripples_0.png");
    private static final ResourceLocation RIPPLES_1 = ArcanesOublies.id("textures/entity/lotus/ripples_1.png");
    public static final ResourceLocation HALO = ArcanesOublies.id("textures/entity/lotus/halo.png");
    private static final ResourceLocation RING = ArcanesOublies.id("textures/entity/lotus/ring.png");
    private static final ResourceLocation GLINT = ArcanesOublies.id("textures/entity/lotus/glint.png");
    private static final ResourceLocation SHINE = ArcanesOublies.id("textures/entity/lotus/shine.png");
    private static final ResourceLocation PILLAR = ArcanesOublies.id("textures/entity/lotus/pillar.png");
    private static final ResourceLocation FLAME = ArcanesOublies.id("textures/entity/lotus/flame.png");

    /** The pink of the school, a deeper rose, the white of a petal's root, the gold of the heart, leaf and stem greens. */
    public static final int PINK = 0xF58AC0;
    public static final int ROSE = 0xD8417F;
    public static final int BLUSH = 0xFFD6E8;
    /** What a petal's tip is tinted (the texture blushes on its own; this only deepens it a little). */
    public static final int TIP = 0xFAC8E0;
    public static final int GOLD = 0xFFD36E;
    public static final int STAMEN = 0xFFE07A;
    public static final int SEED_HEAD = 0xD8E070;
    public static final int STEM = 0x6E9E4A;
    public static final int SEPAL = 0x7FA65A;
    public static final int JADE = 0x3FB8A8;
    public static final int WHITE = 0xFFFFFFFF;

    /** A petal's grid: rows from root to tip, columns across. */
    public static final int ROWS = 7, COLS = 2;

    private LotusMesh() {}

    /** The eye (relative to a pose's origin) carried into a model drawn at {@code at}, {@code size} times its own size. */
    public static Vector3f eye(WaterMesh.View view, Vector3f at, float size) {
        return new Vector3f(view.eye()).sub(at).div(Math.max(size, 1.0E-4f));
    }

    // ---------------------------------------------------------------- the petal

    /** One petal's surface: its grid (root row first), the line down its middle, its two edges. */
    public record Petal(Vector3f[][] grid, Vector3f[] spine, Vector3f[] left, Vector3f[] right) {
        /**
         * Its colour running from {@code root} at its root to {@code tip} at its tip. A petal of the flower is slabs, two to a row, folded down its middle, each
         * row as wide as the petal is there, their edges gold; a small one (of few rows) is as thin as paper.
         */
        public void draw(VertexConsumer c, PoseStack.Pose p, int root, int tip, int light) {
            boolean thick = grid.length > 5;
            for (int i = 0; i < grid.length - 1; i++) {
                int col = BossMesh.blend(root, tip, (i + .5f) / (grid.length - 1));
                row(c, p, i, -1, thick, true, col, light);
                row(c, p, i, 1, thick, true, col, light);
            }
        }

        /** Its faces alone in light: {@code rgb} at {@code k} all over, and a band of brighter light run up it, {@code sweep} (0 at its root, 1 at its tip). */
        public void gleam(VertexConsumer c, PoseStack.Pose p, int rgb, float k, float sweep, int light) {
            int rows = grid.length - 1;
            for (int i = 0; i < rows; i++) {
                float near = Math.max(0, 1 - Math.abs((i + .5f) / rows - sweep) * 4);
                int col = BossMesh.glow(BossMesh.mix(rgb, 0xFFFFFF, near * .6f), k * (.35f + 1.1f * near));
                row(c, p, i, -1, true, false, col, light);
                row(c, p, i, 1, true, false, col, light);
            }
        }

        private void row(VertexConsumer c, PoseStack.Pose p, int i, int side, boolean thick, boolean edges, int argb, int light) {
            int rows = grid.length - 1;
            Vector3f a = spine[i], b = spine[i + 1];
            Vector3f[] to = side < 0 ? left : right;
            // Out from the fold to the side, and up the petal: the two half axes of this slab
            float mx = (a.x + b.x) * .5f, my = (a.y + b.y) * .5f, mz = (a.z + b.z) * .5f;
            float hx = ((to[i].x + to[i + 1].x) * .5f - mx) * .5f, hy = ((to[i].y + to[i + 1].y) * .5f - my) * .5f, hz = ((to[i].z + to[i + 1].z) * .5f - mz) * .5f;
            float vx = (b.x - a.x) * .5f, vy = (b.y - a.y) * .5f, vz = (b.z - a.z) * .5f;
            float nx = (hy * vz - hz * vy) * side, ny = (hz * vx - hx * vz) * side, nz = (hx * vy - hy * vx) * side;
            float n = nx * nx + ny * ny + nz * nz, h = hx * hx + hy * hy + hz * hz, v = vx * vx + vy * vy + vz * vz;
            if (n < 1.0E-12f) {
                return;
            }
            n = org.joml.Math.invsqrt(n);
            nx *= n;
            ny *= n;
            nz *= n;
            float cx = mx + hx, cy = my + hy, cz = mz + hz, half = (float) Math.sqrt(h), rise = (float) Math.sqrt(v);
            float t = thick ? rise * .24f : 0;
            // How much of the picture's width it has: as much as it is wide beside the widest row (which is about a fifth of the petal's length)
            float us = Math.min(.25f, half / (rise * rows) * .8f) * side, v0 = (float) i / rows, v1 = (i + 1f) / rows;
            // Lit as the game lights its plants: mostly from above, whichever way a petal is turned (its shape is read in its folds and its gold)
            float lift = thick ? .9f : 8, ia = org.joml.Math.invsqrt(nx * nx + (ny + lift) * (ny + lift) + nz * nz), ib = org.joml.Math.invsqrt(nx * nx + (lift - ny) * (lift - ny) + nz * nz);
            quad(c, p, cx + nx * t, cy + ny * t, cz + nz * t, hx * side, hy * side, hz * side, vx, vy, vz, nx * ia, (ny + lift) * ia, nz * ia, side > 0 ? .25f : .25f + us, side > 0 ? .25f + us : .25f, v0, v1, argb, light);
            quad(c, p, cx - nx * t, cy - ny * t, cz - nz * t, -hx * side, -hy * side, -hz * side, vx, vy, vz, -nx * ib, (lift - ny) * ib, -nz * ib, side > 0 ? .25f + us : .25f, side > 0 ? .25f : .25f + us, v0, v1, argb,
                    light);
            if (!thick || !edges) {
                return;
            }
            float ih = 1 / half, iv = 1 / rise;
            // The gold of its edge: outside, and on the steps where the next row is narrower or wider
            float tx = nx * t * side, ty = ny * t * side, tz = nz * t * side;
            quad(c, p, cx + hx, cy + hy, cz + hz, -tx, -ty, -tz, vx, vy, vz, hx * ih, hy * ih, hz * ih, .55f, .60f, v0, v1, 0xFFFFFFFF, light);
            for (int end = -1; end <= 1; end += 2) {
                float ex = nx * t * end, ey = ny * t * end, ez = nz * t * end;
                quad(c, p, cx + vx * end, cy + vy * end, cz + vz * end, hx * side, hy * side, hz * side, -ex, -ey, -ez, vx * iv * end, vy * iv * end, vz * iv * end, .55f, .55f + Math.abs(us), v0,
                        v0 + .06f, 0xFFFFFFFF, light);
            }
        }

        /** A flat face round a middle, from its two half axes (a x b the way it looks), its picture's top at -b. */
        private static void quad(VertexConsumer c, PoseStack.Pose p, float x, float y, float z, float ax, float ay, float az, float bx, float by, float bz, float nx, float ny, float nz, float u0,
                                 float u1, float v0, float v1, int argb, int light) {
            RenderHelper.vertex(c, p, x - ax - bx, y - ay - by, z - az - bz, u0, v0, argb, light, nx, ny, nz);
            RenderHelper.vertex(c, p, x + ax - bx, y + ay - by, z + az - bz, u1, v0, argb, light, nx, ny, nz);
            RenderHelper.vertex(c, p, x + ax + bx, y + ay + by, z + az + bz, u1, v1, argb, light, nx, ny, nz);
            RenderHelper.vertex(c, p, x - ax + bx, y - ay + by, z - az + bz, u0, v1, argb, light, nx, ny, nz);
        }

        /** Its tip. */
        public Vector3f tip() {
            return spine[spine.length - 1];
        }

        /**
         * This petal scaled by {@code scale}, turned by {@code q}, then moved to {@code at}: in place (a petal is worked
         * out anew for each time it is drawn, and copying it every frame only made garbage), and returned.
         */
        public Petal placed(Quaternionf q, Vector3f at, float scale) {
            int rows = grid.length - 1, cols = grid[0].length - 1;
            for (int i = 0; i <= rows; i++) {
                for (int j = 0; j <= cols; j++) {
                    q.transform(grid[i][j].mul(scale)).add(at);
                }
                q.transform(spine[i].mul(scale)).add(at);
                left[i] = grid[i][0];
                right[i] = grid[i][cols];
            }
            return this;
        }
    }

    /**
     * A lotus petal standing on the origin: {@code len} long, {@code width} across at its widest (two fifths up), its
     * root narrow and its tip pointed. It rises along +Y leaning {@code tilt} (radians) out toward +Z, leaning
     * {@code curl} more by its tip (less, if negative: the tip turning back in); its sides cupped in (toward -Z) by
     * {@code cup} of its half-width.
     */
    public static Petal petal(float len, float width, float tilt, float cup, float curl) {
        return petal(len, width, tilt, cup, curl, ROWS, COLS);
    }

    /** {@link #petal} with a grid of {@code rows} by {@code cols} (fewer for the small petals of a storm). */
    public static Petal petal(float len, float width, float tilt, float cup, float curl, int rows, int cols) {
        Petal out = LENT.get().take(rows, cols);
        Vector3f[][] grid = out.grid;
        Vector3f[] spine = out.spine, left = out.left, right = out.right;
        // Where the spine has risen to (the same sums, in the same order, a Vector3f did)
        float ax = 0, ay = 0, az = 0;
        for (int i = 0; i <= rows; i++) {
            float v = (float) i / rows;
            float t = tilt + curl * v * v;
            // Which way it rises here (0, cos, sin) and which way is in (0, sin, -cos), kept as numbers
            float cos = Mth.cos(t), sin = Mth.sin(t);
            if (i > 0) {
                float step = len / rows;
                ax = ax + 0f * step;
                ay = ay + cos * step;
                az = az + sin * step;
            }
            spine[i].set(ax, ay, az);
            float s = (float) Math.pow(Math.max(0, Mth.sin(Mth.PI * (float) Math.pow(v, .85f))), rows > 4 ? 1.05 : .75);
            float w = width * .5f * (s + .2f * (1 - v) * (1 - v) * (1 - v));
            // The spine stands a little proud of the cupped sides: a keel down its back
            for (int j = 0; j <= cols; j++) {
                float u = (float) j / cols * 2 - 1;
                float in = cup * u * u * w;
                grid[i][j].set(ax, ay, az).add(u * w, 0, 0).add(0f * in, sin * in, -cos * in);
            }
            left[i] = grid[i][0];
            right[i] = grid[i][cols];
        }
        return out;
    }

    /** A petal of {@code rows} by {@code cols}, its points all new (their values are set by {@link #petal}). */
    private static Petal blank(int rows, int cols) {
        Vector3f[][] grid = new Vector3f[rows + 1][cols + 1];
        Vector3f[] spine = new Vector3f[rows + 1];
        for (int i = 0; i <= rows; i++) {
            for (int j = 0; j <= cols; j++) {
                grid[i][j] = new Vector3f();
            }
            spine[i] = new Vector3f();
        }
        return new Petal(grid, spine, new Vector3f[rows + 1], new Vector3f[rows + 1]);
    }

    // ---------------------------------------------------------------- petals lent while a scene is drawn

    /**
     * A great lotus is dozens of petals a frame, each 63 points and more, made anew every time it is drawn: in game that
     * was the first garbage of the lotus spells, and garbage piling up is what the collector stops the game to clear (a
     * judder). So while a scene is drawn (between {@link #openScene} and {@link #closeScene}, which its renderer calls)
     * its petals are lent from a shelf, and all handed back when it is done: no petal is kept past the drawing of its
     * scene, so the next scene, and the next frame, can use them again. Within a scene every petal asked for is its own
     * (none is lent twice), so a scene can hold as many as it likes. Outside a scene a petal is made fresh, as before.
     * Each thread has its own shelf (only the render thread draws).
     */
    public static void openScene() {
        LENT.get().depth++;
    }

    /** The end of a scene's drawing: its petals go back on the shelf. */
    public static void closeScene() {
        Lender l = LENT.get();
        if (l.depth > 0 && --l.depth == 0) {
            for (int i = 0; i < l.shelves.size(); i++) {
                l.shelves.get(i).used = 0;
            }
        }
    }

    private static final ThreadLocal<Lender> LENT = ThreadLocal.withInitial(Lender::new);

    /** One shape of petal on the shelf: those made so far, and how many of them are lent. */
    private static final class Shelf {
        final int rows, cols;
        final List<Petal> petals = new ArrayList<>();
        int used;

        Shelf(int rows, int cols) {
            this.rows = rows;
            this.cols = cols;
        }
    }

    private static final class Lender {
        /** More petals of one shape than this in a single scene are made fresh, not kept (the shelf stays bounded). */
        static final int MOST = 1024;
        final List<Shelf> shelves = new ArrayList<>();
        int depth;

        Petal take(int rows, int cols) {
            if (depth == 0) {
                return blank(rows, cols);
            }
            Shelf shelf = null;
            // (counted, not iterated: an iterator is garbage too)
            for (int i = 0; i < shelves.size() && shelf == null; i++) {
                Shelf s = shelves.get(i);
                if (s.rows == rows && s.cols == cols) {
                    shelf = s;
                }
            }
            if (shelf == null) {
                shelf = new Shelf(rows, cols);
                shelves.add(shelf);
            }
            if (shelf.used < shelf.petals.size()) {
                return shelf.petals.get(shelf.used++);
            }
            Petal p = blank(rows, cols);
            if (shelf.petals.size() < MOST) {
                shelf.petals.add(p);
                shelf.used++;
            }
            return p;
        }
    }

    /** The turn that carries a petal's +Y onto {@code y} and leans its +Z as near {@code z} as it can. */
    public static Quaternionf frame(Vector3f y, Vector3f z) {
        Vector3f ny = new Vector3f(y).normalize();
        Vector3f nx = new Vector3f(ny).cross(z);
        if (nx.lengthSquared() < 1.0E-8f) {
            nx = BossMesh.across(ny);
        }
        nx.normalize();
        Vector3f nz = new Vector3f(nx).cross(ny).normalize();
        return new org.joml.Matrix3f(nx, ny, nz).getNormalizedRotation(new Quaternionf());
    }

    /** Draws a petal as light (added, glowing), its grid tinted {@code argb}. */
    public static void ghost(VertexConsumer c, PoseStack.Pose p, Petal petal, int argb, int light) {
        petal.draw(c, p, argb, argb, light);
    }

    // ---------------------------------------------------------------- the flower

    /**
     * One ring of petals: how many, turned how far (a fraction of the step between them), how long and wide, their
     * root's distance from the middle and height, how far they lean when closed and when open, how cupped, how they
     * curl at the tip.
     */
    public record Ring(int count, float offset, float len, float width, float root, float y, float closed, float open, float cup, float curl) {}

    /** The lotus: two broad outer rings, then smaller ones cupped round the heart. */
    public static final Ring[] LOTUS = {
            new Ring(8, 0, 1.0f, .62f, .2f, .06f, .3f, 1.28f, .55f, .35f),
            new Ring(8, .5f, .92f, .58f, .18f, .1f, .2f, .92f, .6f, .12f),
            new Ring(7, .2f, .78f, .5f, .15f, .14f, .12f, .55f, .66f, -.12f),
            new Ring(5, .1f, .6f, .4f, .12f, .17f, .05f, .26f, .72f, -.32f)};

    /** A lotus to stand in: opened flat, its inner petals low. */
    public static final Ring[] THRONE = {
            new Ring(9, 0, 1.0f, .62f, .32f, .04f, .3f, 1.36f, .5f, .15f),
            new Ring(9, .5f, .84f, .56f, .28f, .09f, .2f, 1.12f, .55f, -.05f),
            new Ring(8, .2f, .54f, .42f, .26f, .12f, .12f, .85f, .6f, -.3f)};

    /** A great lotus of many petals (for the Thousand-Petal Lotus): five rings, from wide open to still cupped. */
    public static final Ring[] THOUSAND = {
            new Ring(12, 0, 1.0f, .5f, .3f, .04f, .35f, 1.38f, .5f, .3f),
            new Ring(12, .5f, .92f, .48f, .27f, .08f, .28f, 1.12f, .55f, .2f),
            new Ring(10, .25f, .84f, .46f, .23f, .12f, .2f, .84f, .6f, .05f),
            new Ring(9, .1f, .72f, .42f, .19f, .15f, .12f, .55f, .66f, -.12f),
            new Ring(7, .6f, .58f, .36f, .15f, .18f, .05f, .3f, .72f, -.3f)};

    /**
     * The petals of a flower of {@code rings}, open {@code open} (0 a closed bud, 1 open; a little past 1 flung wide),
     * turned {@code spin} radians, each petal stirring a little with {@code age}.
     */
    public static List<Petal> petals(Ring[] rings, float open, float spin, float age, int seed) {
        int count = 0;
        for (Ring ring : rings) {
            count += ring.count;
        }
        List<Petal> out = new ArrayList<>(count);
        for (int r = 0; r < rings.length; r++) {
            Ring ring = rings[r];
            // The outer rings open first, the inner ones after
            float o = Mth.clamp(open * (1 + r * .12f) - r * .12f, 0, 1.3f);
            for (int k = 0; k < ring.count; k++) {
                float a = spin + (k + ring.offset) * Mth.TWO_PI / ring.count;
                float stir = .03f * Mth.sin(age * .07f + k * 1.9f + r * 2.3f + seed);
                float tilt = Mth.lerp(o, ring.closed, ring.open) + stir;
                // A closed bud's petals overlap: they hug the heart and twist a little round it
                float len = ring.len * (.92f + .08f * BossMesh.hash(seed + r * 31 + k * 7));
                Petal p = petal(len, ring.width, tilt, ring.cup * (1.15f - .3f * Math.min(o, 1)), Mth.lerp(Math.min(o, 1), -3 * ring.closed - .3f, ring.curl));
                Quaternionf q = new Quaternionf().rotationY(a);
                out.add(p.placed(q, q.transform(new Vector3f(0, ring.y, ring.root * (.55f + .45f * Math.min(o, 1)))), 1));
            }
        }
        return out;
    }

    /** Draws {@code petals}, white at the root blushing to {@code tip}. */
    public static void drawPetals(MultiBufferSource buffer, PoseStack.Pose p, List<Petal> petals, int root, int tip, int light) {
        VertexConsumer c = BossMesh.solid(buffer, PETAL);
        for (Petal pt : petals) {
            pt.draw(c, p, root, tip, light);
        }
    }

    /** Four green sepals cradling the flower from below, spreading as it opens. */
    public static void sepals(MultiBufferSource buffer, PoseStack.Pose p, float open, float spin, int light) {
        VertexConsumer c = BossMesh.solid(buffer, FIBRE);
        for (int k = 0; k < 4; k++) {
            float a = spin + (k + .25f) * Mth.HALF_PI;
            Quaternionf q = new Quaternionf().rotationY(a);
            float lean = Mth.lerp(Math.min(open, 1), .5f, 1.6f);
            Vector3f from = q.transform(new Vector3f(0, -.02f, .08f)), knee = q.transform(new Vector3f(0, Mth.cos(lean) * .24f, Mth.sin(lean) * .24f)).add(from);
            Vector3f to = q.transform(new Vector3f(0, Mth.cos(lean + .3f) * .18f, Mth.sin(lean + .3f) * .18f)).add(knee);
            Blocky.beam(c, p, from, knee, .17f, .01f, light, BossMesh.argb(SEPAL, 1), k);
            Blocky.beam(c, p, knee, to, .10f, 0, light, BossMesh.argb(0x557A3C, 1), k + 3);
        }
    }

    /**
     * The heart of the flower: a seed head of yellow-green, flat on top, its seeds set in it; round it a crown of golden
     * stamens, spreading as the flower opens.
     */
    public static void heart(MultiBufferSource buffer, PoseStack.Pose p, float open, float spin, int light) {
        float o = Mth.clamp(open, 0, 1);
        VertexConsumer fibre = BossMesh.solid(buffer, FIBRE);
        // Its stamens: square filaments, each with a cube of gold at its end
        for (int k = 0; k < 14; k++) {
            float a = spin * 1.3f + k * Mth.TWO_PI / 14 + .3f * BossMesh.hash(k * 13);
            float reach = .2f + .1f * o + .05f * BossMesh.hash(k * 7), top = .27f + .07f * BossMesh.hash(k * 3) - .04f * o;
            Vector3f to = new Vector3f(Mth.sin(a) * reach, top, Mth.cos(a) * reach);
            Blocky.beam(fibre, p, new Vector3f(Mth.sin(a) * .13f, .12f, Mth.cos(a) * .13f), to, .018f, light, BossMesh.argb(0xFFF2B0, 1), k);
            Blocky.box(fibre, p, to.x, to.y + .012f, to.z, .026f, .03f, .026f, light, BossMesh.argb(k % 3 == 0 ? 0xFFF0A8 : 0xFFC23C, 1), k);
        }
        // The seed head: two square tiers, and its pitted top
        Blocky.box(fibre, p, 0, .10f, 0, .095f, .06f, .095f, light, BossMesh.argb(0x9DB84E, 1), 3);
        Blocky.box(fibre, p, 0, .19f, 0, .135f, .035f, .135f, light, BossMesh.argb(SEED_HEAD, 1), 5);
        podTop(BossMesh.solid(buffer, POD), p, .226f, .135f, light);
    }

    /** The square flat top of a seed head, {@code r} from its middle to its sides, at height {@code y}, facing up. */
    public static void podTop(VertexConsumer pod, PoseStack.Pose p, float y, float r, int light) {
        BossMesh.pool(pod, p, 0, y, 0, r * 2, 0, WHITE, light);
    }

    /**
     * A whole lotus at {@code at}, {@code size} times its own size: sepals, petals, heart; open {@code open}; its petals'
     * outlines glowing {@code glow} (0 for none) in {@code glowRgb}. Returns its petals (in its own space).
     */
    public static List<Petal> bloom(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Ring[] rings, Vector3f at, float size, float open,
                                    float spin, float age, int root, int tip, float glow, int glowRgb, int seed, int light) {
        poseStack.pushPose();
        poseStack.translate(at.x, at.y, at.z);
        poseStack.scale(size, size, size);
        PoseStack.Pose p = poseStack.last();
        List<Petal> petals = petals(rings, open, spin, age, seed);
        drawPetals(buffer, p, petals, root, tip, light);
        sepals(buffer, p, open, spin + .4f, light);
        heart(buffer, p, open, spin, light);
        if (glow > .01f) {
            // A gleam runs up its petals, one ring after another, every few seconds; a soft light at its heart; stars at the tips of a few
            VertexConsumer c = BossMesh.light(buffer, PETAL);
            int first = 0;
            for (int r = 0; r < rings.length; r++) {
                float sweep = (RenderHelper.rem(age * .022f + seed * .13f - (rings.length - r) * .13f, 1)) * 2.4f - .5f;
                for (int k = 0; k < rings[r].count; k++) {
                    petals.get(first + k).gleam(c, p, glowRgb, Math.min(1, glow * .5f), sweep, light);
                }
                first += rings[r].count;
            }
            WaterMesh.View near = new WaterMesh.View(view.camera(), eye(view, at, size));
            RitualMesh.billboard(BossMesh.light(buffer, BossMesh.GLOW), poseStack, near, new Vector3f(0, .3f, 0), 1.0f, 0, -1, BossMesh.glow(GOLD, Math.min(1, glow * .7f)), light);
            for (int k = 0; k < 5; k++) {
                float beat = age * .045f + BossMesh.hash(seed + k * 3) + k * .37f;
                Petal on = petals.get((int) (BossMesh.hash(seed + k * 7 + (int) beat * 31) * petals.size()) % petals.size());
                float t = RenderHelper.rem(beat, 1);
                star(poseStack, buffer, near, on.tip(), .34f * Mth.sin(t * Mth.PI), k % 2 == 0 ? 0xFFF4C8 : 0xFFFFFF, Math.min(1, glow * 2) * Mth.sin(t * Mth.PI), light);
            }
        }
        poseStack.popPose();
        return petals;
    }

    // ---------------------------------------------------------------- leaves, stems, roots

    /**
     * A round lotus leaf lying flat at {@code at}, {@code r} across, turned {@code turn}: its edge waving and lifting
     * {@code lift} (a shallow bowl), drawn on both sides.
     */
    public static void leaf(VertexConsumer c, PoseStack.Pose p, Vector3f at, float r, float turn, float lift, int seed, int argb, int light) {
        float cs = Mth.cos(turn), sn = Mth.sin(turn);
        // Four squares by four: its middle flat, its rim turned up
        float[] at4 = {-1, -.55f, .1f, .6f, 1};
        Vector3f[][] pts = new Vector3f[5][5];
        for (int i = 0; i < 5; i++) {
            for (int j = 0; j < 5; j++) {
                float x = at4[i], z = at4[j], up = Math.max(0, Math.max(Math.abs(x), Math.abs(z)) - .6f) * 2.5f;
                pts[i][j] = new Vector3f((x * cs - z * sn) * r, r * (lift * up * (.55f + .6f * BossMesh.hash(seed + i * 5 + j * 3))), (x * sn + z * cs) * r).add(at);
            }
        }
        int under = Blocky.shade(argb, .55f);
        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 4; j++) {
                float u0 = at4[i] * .5f + .5f, u1 = at4[i + 1] * .5f + .5f, v0 = at4[j] * .5f + .5f, v1 = at4[j + 1] * .5f + .5f;
                Vector3f a = pts[i][j], b = pts[i][j + 1], d = pts[i + 1][j + 1], e = pts[i + 1][j];
                float t = .035f * r;
                RenderHelper.face(c, p, a, b, d, e, u0, v0, u0, v1, u1, v1, u1, v0, argb, argb, light, 0, 1, 0);
                RenderHelper.face(c, p, new Vector3f(e).sub(0, t, 0), new Vector3f(d).sub(0, t, 0), new Vector3f(b).sub(0, t, 0), new Vector3f(a).sub(0, t, 0), u1, v0, u1, v1, u0, v1, u0, v0, under, under,
                        light, 0, .3f, 0);
            }
        }
    }

    /** A green stem along {@code path}, {@code r} thick. */
    public static void stem(VertexConsumer fibre, PoseStack.Pose p, Vector3f[] path, float r, int light) {
        Blocky.limb(fibre, p, path, r * 2, r * 2, light, BossMesh.argb(STEM, 1), 7);
    }

    /**
     * The knotted root of the lotus along {@code path}: swollen lengths pinched at {@code nodes} knots, {@code r} thick,
     * thinner toward its end.
     */
    public static void root(VertexConsumer c, PoseStack.Pose p, Vector3f[] path, float r, int nodes, int light) {
        int n = path.length, each = Math.max(1, (n - 1) / nodes), last = nodes * each;
        for (int k = 0; k < nodes; k++) {
            Vector3f a = path[k * each], m = path[Math.min(n - 1, k * each + each / 2)], b = path[Math.min(n - 1, k == nodes - 1 ? n - 1 : (k + 1) * each)];
            float w = r * 2 * (1 - .62f * (k + .5f) / nodes);
            if (k == nodes - 1) {
                Blocky.spike(c, p, a, b, w, new Vector3f(m).sub(new Vector3f(a).lerp(b, .5f)), light, WHITE, k);
                continue;
            }
            // A swollen length: two thick boxes, a thinner one at each knot, a dark collar round it
            Vector3f a1 = new Vector3f(a).lerp(m, .28f), b1 = new Vector3f(m).lerp(b, .72f);
            Blocky.beam(c, p, a, a1, Blocky.px(w * .72f), .02f, light, Blocky.shade(WHITE, .9f), k * 5);
            Blocky.beam(c, p, a1, m, Blocky.px(w), .015f, light, WHITE, k * 5 + 1);
            Blocky.beam(c, p, m, b1, Blocky.px(w) * .97f, .015f, light, WHITE, k * 5 + 2);
            Blocky.beam(c, p, b1, b, Blocky.px(w * .72f), .02f, light, Blocky.shade(WHITE, .9f), k * 5 + 3);
            Vector3f d = new Vector3f(b).sub(b1).normalize(.035f);
            Blocky.beam(c, p, new Vector3f(b).sub(d), new Vector3f(b).add(d), Blocky.px(w * .86f), 0, light, 0xFF8A6448, k * 5 + 4);
        }
    }

    /** A path of {@code n} points along a curve from {@code a} to {@code b}, bowed toward {@code c1} then {@code c2}. */
    public static Vector3f[] path(Vector3f a, Vector3f c1, Vector3f c2, Vector3f b, int n) {
        return Sculpt.bezier(a, c1, c2, b, n);
    }

    /** Small glowing motes rising round {@code at} within {@code radius}, {@code count} of them (pollen, fireflies). */
    public static void motes(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f at, float radius, float height, float age, int count,
                             int rgb, float alpha, int seed, int light) {
        if (alpha <= .01f) {
            return;
        }
        VertexConsumer g = BossMesh.light(buffer, BossMesh.MOTE);
        for (int k = 0; k < count; k++) {
            float h = BossMesh.hash(seed + k * 17);
            float life = RenderHelper.rem(age * (.012f + .01f * h) + h, 1);
            float a = BossMesh.hash(seed + k * 5) * Mth.TWO_PI + age * .01f * (h - .5f);
            float r = radius * (float) Math.sqrt(BossMesh.hash(seed + k * 29));
            Vector3f m = new Vector3f(at).add(Mth.cos(a) * r + .2f * Mth.sin(age * .05f + k), life * height, Mth.sin(a) * r);
            float fade = Mth.sin(life * Mth.PI);
            RitualMesh.billboard(g, poseStack, view, m, .12f + .1f * h, 0, -1, BossMesh.glow(rgb, alpha * fade), light);
        }
    }

    // ---------------------------------------------------------------- what shines

    /** A star of four points at {@code at}, {@code size} across. */
    public static void star(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f at, float size, int rgb, float k, int light) {
        if (k > .02f && size > .01f) {
            RitualMesh.billboard(BossMesh.light(buffer, GLINT), poseStack, view, at, size, 0, -1, BossMesh.glow(rgb, k), light);
        }
    }

    /** Stars twinkling here and there round {@code at} within {@code radius} and {@code height}, {@code count} at a time, gold, white and pink. */
    public static void glints(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f at, float radius, float height, float age, int count, float k, int seed, int light) {
        if (k <= .02f) {
            return;
        }
        for (int i = 0; i < count; i++) {
            float beat = age / (22 + 16 * BossMesh.hash(seed + i)) + BossMesh.hash(seed + i * 3);
            int s = seed + i * 17 + (int) beat * 101;
            float t = RenderHelper.rem(beat, 1), a = BossMesh.hash(s) * Mth.TWO_PI, r = radius * (float) Math.sqrt(BossMesh.hash(s + 1)), on = Mth.sin(t * Mth.PI);
            Vector3f to = new Vector3f(at).add(Mth.cos(a) * r, BossMesh.hash(s + 2) * height + t * .35f, Mth.sin(a) * r);
            star(poseStack, buffer, view, to, (.16f + .26f * BossMesh.hash(s + 3)) * on, i % 3 == 0 ? PINK : i % 3 == 1 ? 0xFFE9A0 : 0xFFFFFF, k * on, light);
        }
    }

    /** A picture lying on the ground, {@code r} from its middle to its rim, itself and the light it gives off. */
    public static void floor(PoseStack.Pose p, MultiBufferSource buffer, ResourceLocation picture, float y, float r, float turn, float alpha, float shine, int light) {
        if (r < .02f) {
            return;
        }
        if (alpha > .01f) {
            BossMesh.pool(BossMesh.ground(buffer, picture), p, 0, y, 0, r * 2, turn, BossMesh.argb(0xFFFFFF, Math.min(1, alpha)), light);
        }
        if (shine > .01f) {
            BossMesh.pool(BossMesh.light(buffer, picture), p, 0, y + .012f, 0, r * 2, turn, BossMesh.glow(0xFFFFFF, Math.min(1, shine)), light);
        }
    }

    /** Still water {@code r} round, the net of light on it shifting. */
    public static void water(PoseStack.Pose p, MultiBufferSource buffer, float y, float r, float age, float k, int tint, int light) {
        BossMesh.pool(BossMesh.ground(buffer, POND), p, 0, y, 0, r * 2, 0, BossMesh.argb(tint, k), light);
        float beat = .5f + .5f * Mth.sin(age * .06f);
        BossMesh.pool(BossMesh.light(buffer, RIPPLES_0), p, 0, y + .01f, 0, r * 2, .4f, BossMesh.glow(0xC8FFF0, .42f * beat * k), light);
        BossMesh.pool(BossMesh.light(buffer, RIPPLES_1), p, 0, y + .014f, 0, r * 2, 2.1f, BossMesh.glow(0xC8FFF0, .42f * (1 - beat) * k), light);
    }

    /** A ring of light on the ground at (x, y, z), {@code r} round. */
    public static void ring(PoseStack.Pose p, MultiBufferSource buffer, float x, float y, float z, float r, int rgb, float k, int light) {
        if (k > .01f) {
            BossMesh.pool(BossMesh.light(buffer, RING), p, x, y, z, r * 2, 0, BossMesh.glow(rgb, Math.min(1, k)), light);
        }
    }

    /** A square pillar of light standing at (x, y, z), {@code h} high, {@code w} across, fading to its top. */
    public static void pillar(PoseStack.Pose p, MultiBufferSource buffer, float x, float y, float z, float h, float w, int rgb, float k, int light) {
        if (k <= .01f || h < .01f) {
            return;
        }
        VertexConsumer c = BossMesh.see(buffer, PILLAR);
        int col = BossMesh.argb(rgb, Math.min(1, k) * .62f);
        float r = w / 2;
        for (int s = 0; s < 4; s++) {
            float ax = s == 0 || s == 3 ? -r : r, az = s < 2 ? -r : r, bx = s < 2 ? r : -r, bz = s == 0 || s == 3 ? -r : r;
            // (from inside too: light has no back)
            for (int side = 0; side < 2; side++) {
                float x0 = side == 0 ? ax : bx, z0 = side == 0 ? az : bz, x1 = side == 0 ? bx : ax, z1 = side == 0 ? bz : az;
                RenderHelper.vertex(c, p, x + x0, y, z + z0, 0, 1, col, light, 0, 1, 0);
                RenderHelper.vertex(c, p, x + x1, y, z + z1, 1, 1, col, light, 0, 1, 0);
                RenderHelper.vertex(c, p, x + x1, y + h, z + z1, 1, 0, col, light, 0, 1, 0);
                RenderHelper.vertex(c, p, x + x0, y + h, z + z0, 0, 0, col, light, 0, 1, 0);
            }
        }
    }

    /** A square beam of light from {@code a} to {@code b}. */
    public static void ray(PoseStack.Pose p, MultiBufferSource buffer, Vector3f a, Vector3f b, float w, int rgb, float k, int light) {
        if (k > .01f) {
            // A bright core, solid, thinner as it fades; round it the light it gives
            Blocky.beam(BossMesh.solid(buffer, SHINE), p, a, b, w * .6f * Math.min(1, k * 1.2f), light, BossMesh.argb(BossMesh.mix(rgb, 0xFFFFFF, .45f), 1), 3);
            Blocky.beam(BossMesh.light(buffer, SHINE), p, a, b, w * 1.5f, light, BossMesh.glow(rgb, .4f * Math.min(1, k)), 3);
        }
    }

    /** A small flame standing at {@code at}, {@code s} high, turned to the eye, its two frames in turn. */
    public static void flame(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f at, float s, float age, float k, int light) {
        float v = ((int) (age / 3) & 1) * .5f, h = s / 2;
        Vector3f x = view.camera().transform(new Vector3f(h, 0, 0));
        int col = BossMesh.glow(0xFFFFFF, k);
        PoseStack.Pose p = poseStack.last();
        VertexConsumer c = BossMesh.light(buffer, FLAME);
        for (int side = 1; side >= -1; side -= 2) {
            RenderHelper.vertex(c, p, at.x - x.x * side, at.y - h, at.z - x.z * side, side > 0 ? 0 : 1, v + .5f, col, light, 0, 1, 0);
            RenderHelper.vertex(c, p, at.x + x.x * side, at.y - h, at.z + x.z * side, side > 0 ? 1 : 0, v + .5f, col, light, 0, 1, 0);
            RenderHelper.vertex(c, p, at.x + x.x * side, at.y + h, at.z + x.z * side, side > 0 ? 1 : 0, v, col, light, 0, 1, 0);
            RenderHelper.vertex(c, p, at.x - x.x * side, at.y + h, at.z - x.z * side, side > 0 ? 0 : 1, v, col, light, 0, 1, 0);
        }
    }

    /** One small petal, thin as paper, at {@code at}, {@code size} long, tumbling by {@code turn}. */
    public static void loose(VertexConsumer c, PoseStack.Pose p, Vector3f at, float size, float turn, int tip, int light) {
        Quaternionf q = new Quaternionf().rotationYXZ(turn * .7f, turn, turn * .31f);
        petal(1, .66f, .2f, .45f, .3f, 3, 2).placed(q, at, size).draw(c, p, BossMesh.argb(0xFFF6F8, 1), BossMesh.argb(tip, 1), light);
    }

    /**
     * A flower's burst at {@code at}, {@code since} ticks ago: a great star that flares and is gone, rings of light run out to {@code r}, petals flung up and
     * out that then drift down, stars left hanging.
     */
    public static void burst(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f at, float since, float r, int petals, float ground, int seed, int light) {
        PoseStack.Pose p = poseStack.last();
        float flash = (float) Math.exp(-since / 3.2f), out = 1 - (float) Math.exp(-since / 5);
        star(poseStack, buffer, view, at, r * (1.1f + 1.6f * out), 0xFFFFFF, flash, light);
        star(poseStack, buffer, view, at, r * (2.0f + 2.2f * out), PINK, flash * .8f, light);
        RitualMesh.billboard(BossMesh.light(buffer, BossMesh.GLOW), poseStack, view, at, r * (1.5f + out), 0, -1, BossMesh.glow(GOLD, .7f * flash), light);
        ring(p, buffer, at.x, ground, at.z, r * (.3f + 1.0f * out), 0xFFF0C0, 1.2f * flash, light);
        ring(p, buffer, at.x, ground + .01f, at.z, r * (.2f + .7f * out), PINK, 1.2f * flash, light);
        float gone = BossMesh.ramp(since, 14, 26);
        if (gone < 1) {
            VertexConsumer c = BossMesh.solid(buffer, PETAL);
            for (int i = 0; i < petals; i++) {
                float a = (i + BossMesh.hash(seed + i * 5)) * Mth.TWO_PI / petals, far = r * out * (.5f + .7f * BossMesh.hash(seed + i * 7)), up = r * (.35f + .6f * BossMesh.hash(seed + i * 11));
                float y = Math.max(ground + .03f - at.y, up * Mth.sin(Math.min(1, since / 16) * Mth.PI * .9f) - since * .012f);
                loose(c, p, new Vector3f(at).add(Mth.cos(a) * far, y, Mth.sin(a) * far), (.22f + .16f * BossMesh.hash(seed + i)) * (1 - gone), since * .25f + i * 1.7f, i % 3 == 0 ? 0xFFFFFF : TIP,
                        light);
            }
        }
        glints(poseStack, buffer, view, new Vector3f(at.x, ground, at.z), r, r * .9f, since * 2 + seed, 12, Math.min(1, since / 3) * (1 - BossMesh.ramp(since, 12, 28)), seed, light);
    }
}
