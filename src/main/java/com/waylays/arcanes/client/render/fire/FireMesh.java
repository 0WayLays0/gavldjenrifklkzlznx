package com.waylays.arcanes.client.render.fire;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.RenderHelper;
import com.waylays.arcanes.client.render.SpellRenderTypes;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.spells.fire.HeatColors;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Drawing shared by the Stellar Fire renderers: living flames ({@link Batch}: meshes that lick and flicker, filaments of
 * fire streaming up them, white-hot at the heart and cooling to each heat's colour), walls and sheets of them, a halo
 * of light added round them, embers, smoke rising off the cooler flames. Pure geometry (the render lab draws it too).
 */
public final class FireMesh {
    /** A soft round light, white on black (added, tinted per vertex). */
    public static final ResourceLocation GLOW = ArcanesOublies.id("textures/entity/starfire/glow.png");
    /** A spark, a bright line on black (added, tinted per vertex), V from its head to its tail. */
    public static final ResourceLocation SPARK = ArcanesOublies.id("textures/entity/starfire/spark.png");
    /** A puff of dark smoke. */
    public static final ResourceLocation SMOKE = ArcanesOublies.id("textures/entity/starfire/smoke.png");
    /** A band of light across U (bright in its middle, black at its edges), even along V: for slashes and beams (added). */
    public static final ResourceLocation BEAM = ArcanesOublies.id("textures/entity/starfire/beam.png");
    /** A ring of light, white on black (added, tinted per vertex). */
    public static final ResourceLocation RING = ArcanesOublies.id("textures/entity/starfire/ring.png");
    /** Flame filaments, white on black, tiling (added, tinted per vertex, scrolled up through the flames). */
    public static final ResourceLocation NOISE = ArcanesOublies.id("textures/entity/starfire/flame_noise.png");
    /** A flame's body: white, see-through along the same filaments (drawn see-through, tinted, scrolled up). */
    public static final ResourceLocation BODY = ArcanesOublies.id("textures/entity/starfire/flame_body.png");
    /** An ember: a hot point in a soft glow, white on black (added). */
    public static final ResourceLocation EMBER = ArcanesOublies.id("textures/entity/starfire/ember.png");

    private static final int COLS = 4, ROWS = 8;
    /** Where a flame's mesh keeps each thing it works out once for both its draws (see {@link Batch#shape}). */
    private static final int TV = ROWS * COLS * 3, HEAT = TV + ROWS, S0 = HEAT + ROWS * COLS, ALPHA = S0 + 1, STRIDE = ALPHA + 1;
    /** Across a flame's mesh (-1 to 1) and up it (0 to 1), and what depends on nothing else, worked out once. */
    private static final float[] U = new float[COLS], V = new float[ROWS];
    private static final float[] EDGE = new float[COLS], TU = new float[COLS], TOP = new float[ROWS], LIT_RISE = new float[ROWS], BODY_FADE = new float[ROWS];
    private static final float[] SHAPE = new float[ROWS], SWAY_RISE = new float[ROWS], HEAT_SHAPE = new float[ROWS * COLS];

    static {
        for (int k = 0; k < COLS; k++) {
            float u = (float) k / (COLS - 1) * 2 - 1;
            U[k] = u;
            EDGE[k] = 1 - u * u;
            TU[k] = (u * .5f + .5f) * .55f;
        }
        for (int r = 0; r < ROWS; r++) {
            float v = (float) r / (ROWS - 1);
            V[r] = v;
            TOP[r] = 1 - v * v;
            LIT_RISE[r] = Mth.clamp(.35f + v * 4, 0, 1);
            BODY_FADE[r] = 1 - (float) Math.pow(v, 1.6f);
            SHAPE[r] = v < .18f ? .5f + .5f * Mth.sin(v / .18f * Mth.HALF_PI) : (float) Math.pow(1 - (v - .18f) / .82f, .75f);
            SWAY_RISE[r] = (float) Math.pow(v, 1.4f);
            for (int k = 0; k < COLS; k++) {
                HEAT_SHAPE[r * COLS + k] = (float) Math.pow(1 - v, 1.15f) * (1 - .6f * U[k] * U[k]);
            }
        }
    }

    private FireMesh() {}

    public static VertexConsumer light(MultiBufferSource buffer, ResourceLocation texture) {
        return buffer.getBuffer(SpellRenderTypes.glow(texture));
    }

    /** A halo of {@code rgb} light {@code size} across at (x, y, z), {@code k} (0 to 1) how bright. */
    public static void halo(VertexConsumer c, PoseStack poseStack, WaterMesh.View view, float x, float y, float z, float size, int rgb, float k, int light) {
        WaterMesh.puff(c, poseStack, view, x, y, z, size, 0, -1, WaterMesh.glow(rgb, k), light);
    }

    /** A flat ring of light on the ground (or wherever the pose lies), {@code r} across. */
    public static void groundRing(VertexConsumer c, PoseStack.Pose p, float y, float r, int rgb, float k, int light) {
        int argb = WaterMesh.glow(rgb, k);
        Vector3f n = WaterMesh.UP;
        RenderHelper.vertex(c, p, -r, y, -r, 0, 0, argb, light, n.x, n.y, n.z);
        RenderHelper.vertex(c, p, -r, y, r, 0, 1, argb, light, n.x, n.y, n.z);
        RenderHelper.vertex(c, p, r, y, r, 1, 1, argb, light, n.x, n.y, n.z);
        RenderHelper.vertex(c, p, r, y, -r, 1, 0, argb, light, n.x, n.y, n.z);
    }

    /** The colour of a heat: its heart, its body, its tips, its light. */
    public static int core(int tier) {
        return HeatColors.CORE[HeatColors.clamp(tier)];
    }

    public static int body(int tier) {
        return HeatColors.BODY[HeatColors.clamp(tier)];
    }

    public static int tip(int tier) {
        return HeatColors.TIP[HeatColors.clamp(tier)];
    }

    public static int glowOf(int tier) {
        return HeatColors.GLOW[HeatColors.clamp(tier)];
    }

    // ------------------------------------------------------------------------------------------------ living flames

    /**
     * Flames to draw, gathered then drawn together ({@link #flush}): each a living tongue of fire, a strip of mesh
     * turned about its own axis to face the eye, round at its foot and tapering to a flickering tip, licking from side
     * to side as it rises, its filaments streaming up it. Each is drawn twice: its body, see-through, for substance in
     * daylight; then its light, added, white-hot at its foot and heart, cooling to the heat's tip colour as it rises and
     * fading out at its edges and tip.
     */
    public static final class Batch {
        private final WaterMesh.View view;
        private final int tier;
        private final float age;
        private final int light;
        /** Its flames, {@link #LICK} numbers each (where, which way, how wide and tall, how strong, its seed, its lean). */
        private float[] licks = new float[0];
        private int count;
        /** Room for {@link #shape}'s working out (a few vectors, kept for the batch rather than made for every flame). */
        private final Vector3f base = new Vector3f(), axis = new Vector3f(), middle = new Vector3f(), side = new Vector3f(), toEye = new Vector3f();

        public Batch(WaterMesh.View view, int tier, float age, int light) {
            this.view = view;
            this.tier = HeatColors.clamp(tier);
            this.age = age;
            this.light = light;
        }

        /** An upright flame at (x, y, z), {@code w} wide, {@code h} tall, its tip pushed {@code lean} blocks sideways; {@code alpha} 0 to 1. */
        public void lick(float x, float y, float z, float w, float h, float lean, int seed, float alpha) {
            if (alpha > .01f && h > .01f) {
                add(x, y, z, 0, 1, 0, w, h, alpha, seed, lean);
            }
        }

        /** A flame streaming along {@code dir} (unit) from {@code at}. */
        public void lickAlong(Vector3f at, Vector3f dir, float w, float h, int seed, float alpha) {
            if (alpha > .01f && h > .01f) {
                add(at.x, at.y, at.z, dir.x, dir.y, dir.z, w, h, alpha, seed, 0);
            }
        }

        private void add(float x, float y, float z, float dx, float dy, float dz, float w, float h, float alpha, float seed, float lean) {
            if ((count + 1) * LICK > licks.length) {
                licks = java.util.Arrays.copyOf(licks, Math.max(8 * LICK, licks.length * 2));
            }
            int o = count++ * LICK;
            licks[o] = x;
            licks[o + 1] = y;
            licks[o + 2] = z;
            licks[o + 3] = dx;
            licks[o + 4] = dy;
            licks[o + 5] = dz;
            licks[o + 6] = w;
            licks[o + 7] = h;
            licks[o + 8] = alpha;
            licks[o + 9] = seed;
            licks[o + 10] = lean;
        }

        /**
         * A wall of flames standing along {@code base} (a path), {@code height[i]} tall at each point, a flame every
         * {@code spacing} blocks of it, each a little different; {@code alpha[i]} how strong.
         */
        public void curtain(Vector3f[] base, float[] height, float[] alpha, float spacing, int seed) {
            float along = 0, next = 0;
            int k = 0;
            for (int i = 0; i + 1 < base.length; i++) {
                float len = base[i].distance(base[i + 1]);
                while (next <= along + len) {
                    float t = len < 1.0E-5f ? 0 : (next - along) / len;
                    Vector3f at = new Vector3f(base[i]).lerp(base[i + 1], t);
                    float h = Mth.lerp(t, height[i], height[i + 1]) * (.75f + .5f * WaterMesh.hash(seed + k * 7));
                    float a = Mth.lerp(t, alpha[i], alpha[i + 1]);
                    lick(at.x, at.y, at.z, spacing * 2.6f, h, 0, seed + k * 13, a);
                    next += spacing * (.8f + .4f * WaterMesh.hash(seed + k * 3));
                    k++;
                }
                along += len;
            }
        }

        /** Flames along {@code base}, each streaming out along {@code out[i]} (its length the flame's height). */
        public void sheet(Vector3f[] base, Vector3f[] out, float[] alpha, float spacing, int seed) {
            float along = 0, next = 0;
            int k = 0;
            for (int i = 0; i + 1 < base.length; i++) {
                float len = base[i].distance(base[i + 1]);
                while (next <= along + len) {
                    float t = len < 1.0E-5f ? 0 : (next - along) / len;
                    Vector3f at = new Vector3f(base[i]).lerp(base[i + 1], t);
                    Vector3f o = new Vector3f(out[i]).lerp(out[i + 1], t);
                    float h = o.length() * (.75f + .5f * WaterMesh.hash(seed + k * 7));
                    if (h > .02f) {
                        lickAlong(at, o.normalize(), spacing * 2.4f, h, seed + k * 13, Mth.lerp(t, alpha[i], alpha[i + 1]));
                    }
                    next += spacing * (.8f + .4f * WaterMesh.hash(seed + k * 3));
                    k++;
                }
                along += len;
            }
        }

        public boolean isEmpty() {
            return count == 0;
        }

        /** Draws them all: their bodies first, then their light (call it once the model has drawn everything else). */
        public void flush(MultiBufferSource buffer, PoseStack poseStack) {
            if (count == 0) {
                return;
            }
            // Each flame's mesh and heat are worked out once, then drawn twice from them: into room kept from one flush
            // to the next (a flame's working out is a hundred and forty numbers, and there are dozens a frame)
            Room room = ROOM.get().fit(count);
            float[] geo = room.geo;
            boolean[] shown = room.shown;
            for (int i = 0; i < count; i++) {
                shown[i] = shape(licks, i * LICK, geo, i * STRIDE);
            }
            VertexConsumer body = buffer.getBuffer(com.waylays.arcanes.client.render.SpellRenderTypes.veil(BODY));
            PoseStack.Pose p = poseStack.last();
            int[] argb = room.argb;
            for (int i = 0; i < count; i++) {
                if (shown[i]) {
                    int o = i * STRIDE;
                    float alpha = geo[o + ALPHA];
                    for (int r = 0; r < ROWS; r++) {
                        for (int k = 0; k < COLS; k++) {
                            float heat = geo[o + HEAT + r * COLS + k];
                            int col = WaterMesh.mix(tip(tier), body(tier), Mth.clamp(heat * 1.4f, 0, 1));
                            argb[r * COLS + k] = WaterMesh.argb(col, alpha * .6f * EDGE[k] * BODY_FADE[r]);
                        }
                    }
                    emit(body, p, geo, o, argb, light);
                }
            }
            VertexConsumer glow = buffer.getBuffer(SpellRenderTypes.glow(NOISE));
            p = poseStack.last();
            for (int i = 0; i < count; i++) {
                if (shown[i]) {
                    int o = i * STRIDE;
                    float alpha = geo[o + ALPHA];
                    for (int r = 0; r < ROWS; r++) {
                        for (int k = 0; k < COLS; k++) {
                            float heat = geo[o + HEAT + r * COLS + k];
                            float k2 = alpha * EDGE[k] * TOP[r] * LIT_RISE[r];
                            argb[r * COLS + k] = glow(ramp(heat), k2 * (.55f + .6f * heat));
                        }
                    }
                    emit(glow, p, geo, o, argb, LightTexture.FULL_BRIGHT);
                }
            }
        }

        /**
         * Works out flame {@code l}'s mesh into {@code geo} from {@code o}: its points, how far its filaments have
         * scrolled up each row, how hot each point is, how strong it is; false if it is too faint to draw.
         */
        private boolean shape(float[] l, int f, float[] geo, int o) {
            Vector3f base = this.base.set(l[f], l[f + 1], l[f + 2]);
            Vector3f axis = this.axis.set(l[f + 3], l[f + 4], l[f + 5]);
            float w = l[f + 6], h = l[f + 7], alpha = l[f + 8], lean = l[f + 10];
            // A flame right against the eye (the caster inside a pyre, a corona) fades away instead of filling the view
            Vector3f middle = this.middle.set(axis).mul(h * .4f).add(base);
            alpha *= Mth.clamp((middle.distance(view.eye()) - 1.2f - w * .5f) / 3, 0, 1);
            if (alpha <= .01f) {
                return false;
            }
            int seed = (int) l[f + 9];
            Vector3f side = this.side.set(axis).cross(toEye.set(view.eye()).sub(base));
            if (side.lengthSquared() < 1.0E-8f) {
                side.set(1, 0, 0);
            }
            side.normalize();
            float s0 = WaterMesh.hash(seed) * 9;
            // Its height flickers, its tip licking from side to side as it rises
            float tall = h * (.82f + .36f * WaterMesh.noise(age * .13f, s0, 1.7f));
            float scroll = age * .09f * .275f / Math.max(.25f, w) + WaterMesh.hash(seed + 5);
            for (int r = 0; r < ROWS; r++) {
                float v = V[r];
                float sway = (WaterMesh.noise(age * .11f - v * 1.6f, s0, 3.1f) * 2 - 1) * .45f * SWAY_RISE[r]
                        + (WaterMesh.noise(age * .3f - v * 4, s0 + 2, 5.3f) * 2 - 1) * .12f * v;
                float half = w * .5f * SHAPE[r] * (.9f + .25f * WaterMesh.noise(age * .2f - v * 3, s0 + 4, .7f));
                float along = v * tall, out = sway * w + lean * v * v;
                float cx = axis.x * along + base.x + side.x * out;
                float cy = axis.y * along + base.y + side.y * out;
                float cz = axis.z * along + base.z + side.z * out;
                for (int k = 0; k < COLS; k++) {
                    float across = U[k] * half;
                    int at = o + (r * COLS + k) * 3;
                    geo[at] = side.x * across + cx;
                    geo[at + 1] = side.y * across + cy;
                    geo[at + 2] = side.z * across + cz;
                    // How hot it is here: white at its foot and heart, cooling as it rises and out to its edges
                    geo[o + HEAT + r * COLS + k] = Mth.clamp(HEAT_SHAPE[r * COLS + k] * (.92f + .16f * WaterMesh.noiseLayer(age * .25f, s0 + r, k)), 0, 1);
                }
                geo[o + TV + r] = v * tall * .275f / Math.max(.25f, w) - scroll;
            }
            geo[o + S0] = s0;
            geo[o + ALPHA] = alpha;
            return true;
        }

        /** Draws a flame worked out by {@link #shape} at {@code o}, each of its points coloured {@code argb}. */
        private static void emit(VertexConsumer c, PoseStack.Pose p, float[] geo, int o, int[] argb, int light) {
            float s0 = geo[o + S0];
            Vector3f n = WaterMesh.UP;
            for (int r = 0; r + 1 < ROWS; r++) {
                for (int k = 0; k + 1 < COLS; k++) {
                    corner(c, p, geo, o, argb, r, k, s0, light, n);
                    corner(c, p, geo, o, argb, r, k + 1, s0, light, n);
                    corner(c, p, geo, o, argb, r + 1, k + 1, s0, light, n);
                    corner(c, p, geo, o, argb, r + 1, k, s0, light, n);
                }
            }
        }

        private static void corner(VertexConsumer c, PoseStack.Pose p, float[] geo, int o, int[] argb, int r, int k, float s0, int light, Vector3f n) {
            int at = o + (r * COLS + k) * 3;
            float tu = TU[k] + s0 * .1f;
            RenderHelper.vertex(c, p, geo[at], geo[at + 1], geo[at + 2], tu, 1 - geo[o + TV + r], argb[r * COLS + k], light, n.x, n.y, n.z);
        }

        /** The colour of the flame at a heat from 0 (its cool tip) to 1 (its white heart). */
        private int ramp(float t) {
            if (t < .35f) {
                return WaterMesh.mix(tip(tier), body(tier), t / .35f);
            }
            if (t < .75f) {
                return WaterMesh.mix(body(tier), WaterMesh.mix(body(tier), core(tier), .5f), (t - .35f) / .4f);
            }
            return WaterMesh.mix(WaterMesh.mix(body(tier), core(tier), .5f), core(tier), (t - .75f) / .25f);
        }

        private static int glow(int rgb, float k) {
            return WaterMesh.glow(rgb, k);
        }
    }

    /** Embers flying from a fire: hot points streaking along their way (added). */
    public static void ember(VertexConsumer c, PoseStack.Pose p, Vector3f eye, Vector3f head, Vector3f tail, float size, int rgb, float k, int light) {
        WaterMesh.streak(c, p, eye, head, tail, size, WaterMesh.glow(rgb, k), light);
    }

    /** What a flame is kept as in a batch: eleven numbers. */
    private static final int LICK = 11;

    private static final ThreadLocal<Room> ROOM = ThreadLocal.withInitial(Room::new);

    /** A flush's working out, kept from one flush to the next (on each thread; a flush draws, it never flushes another). */
    private static final class Room {
        float[] geo = new float[0];
        boolean[] shown = new boolean[0];
        final int[] argb = new int[ROWS * COLS];

        Room fit(int licks) {
            if (shown.length < licks) {
                geo = new float[licks * STRIDE];
                shown = new boolean[licks];
            }
            return this;
        }
    }

    /** Quaternion turning the pose to face the eye (for flat things that face the viewer). */
    public static Quaternionf facing(WaterMesh.View view) {
        return new Quaternionf(view.camera());
    }
}
