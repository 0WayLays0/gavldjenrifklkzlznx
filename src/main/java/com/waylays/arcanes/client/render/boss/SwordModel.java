package com.waylays.arcanes.client.render.boss;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.RenderHelper;
import com.waylays.arcanes.client.render.SpellRenderTypes;
import com.waylays.arcanes.client.render.ritual.RitualMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Thousand Blades: one of the swords of light. It forms in the air in a flash (high over its caster, among the others),
 * hangs there pointing at the spot it is meant for, then dives at it, streaking, and drives itself into the ground
 * point first; it stands there a moment, then breaks into motes of light.
 *
 * <p>A volley is a score of them at once, so a sword makes no garbage as it is drawn. Its hilt (wings, rings, gems,
 * every corner of it) is worked out once, at the size of a sword one block long, and each frame only carried through
 * the sword's pose, sized and tinted: whole when the sword is near, a lighter cut of it farther off, where its finer
 * bevels and facets would not show. Its blade is worked out again only when its length changes. Its see-through parts
 * are sorted far to near here (see {@link Baked#drawSorted}). Everything worked out each frame is kept in rows and
 * vectors made once.
 */
public final class SwordModel {
    /** How long its dive takes (ticks), ending as its warning runs out. */
    public static final int DIVE = 9;
    /** How long it stands in the ground after (ticks). */
    public static final int STAND = 18;
    private static final int BLADE_STEPS = 7;
    private static final int TRAIL = 10;
    /** The length the hilt's metal was laid out for: its texture runs as it did on a Thousand Blades sword, at any size. */
    private static final float LAID = 3.8f;
    /** The whole hilt is drawn while the sword is at least this many times as long as it is far from the eye. */
    private static final float NEAR = .5f;

    private static Baked fullHilt, lightHilt;
    private static final Baked BLADE = new Baked();
    private static float bladeLength = Float.NaN;

    // Worked out in, sword after sword, on the thread that draws
    private static final Vector3f RAISED = new Vector3f(), HANG = new Vector3f(), TIP = new Vector3f(), DIR = new Vector3f(), FLAT = new Vector3f(),
            THICK = new Vector3f(), WORK = new Vector3f(), DRIFT = new Vector3f();
    private static final Vector3f AX = new Vector3f(), AY = new Vector3f(), AZ = new Vector3f(), AT = new Vector3f();
    private static final Vector3f X = new Vector3f(1, 0, 0);
    private static final Vector3f[] TRAIL_POINTS = vectors(TRAIL), EDGE = vectors(3), PATH = vectors(BLADE_STEPS + 1);
    private static final int[] TRAIL_COLOR = new int[TRAIL], TRAIL_CORE = new int[TRAIL], EDGE_COLOR = new int[3], WHITE = new int[BLADE_STEPS + 1];
    private static final float[] SX = new float[BLADE_STEPS + 1], SY = new float[BLADE_STEPS + 1];
    private static final Matrix3f AXES = new Matrix3f();
    private static final Quaternionf TURN = new Quaternionf();
    private static final PoseStack FRAME = new PoseStack();

    static {
        java.util.Arrays.fill(WHITE, 0xFFFFFFFF);
    }

    private SwordModel() {}

    /**
     * Drawn from the spot it is meant for (the pose's origin, on the ground); {@code from} where it hangs (in the same
     * frame), {@code age} ticks since it appeared, {@code until} ticks until it strikes (negative after),
     * {@code length} its length, {@code color} its light.
     */
    public static void draw(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f from, float age, float until, float length, int color,
                            int seed, int light) {
        float appear = BossMesh.ramp(age, 0, 8);
        // Hanging point up, leaning toward its mark
        Vector3f raised = RAISED.set(-from.x, 0, -from.z);
        if (raised.lengthSquared() > 1.0E-6f) {
            raised.normalize().mul(.3f);
        }
        raised.add(0, 1, 0).normalize();
        float bob = .18f * Mth.sin(age * .17f + seed);
        Vector3f hang = HANG.set(raised).mul(length * .5f).add(from).add(0, bob, 0);
        Vector3f tip = TIP, dir = DIR;
        float alpha = 1;
        float speed = 0;
        float e = 0;
        if (until > DIVE) {
            tip.set(hang);
            dir.set(raised);
        } else if (until > 0) {
            // Up, over, and straight down onto its mark
            float f = 1 - until / DIVE;
            e = f * f * (1.6f - .6f * f);
            path(hang, raised, length, e, tip);
            path(hang, raised, length, Math.min(1, e + .02f), dir).sub(path(hang, raised, length, Math.max(0, e - .02f), WORK)).normalize();
            speed = f;
        } else {
            tip.set(0, -length * .2f, 0);
            dir.set(0, -1, 0);
            alpha = 1 - BossMesh.ramp(-until, STAND - 7, STAND);
        }
        float scale = .35f + .65f * appear;
        float l = length * scale;
        Vector3f flat = BossMesh.across(dir, FLAT);
        // Turned a little about itself, so the swords of a volley do not all show the same face
        float roll = (BossMesh.hash(seed) - .5f) * 1.2f + (until > DIVE ? .15f * Mth.sin(age * .07f + seed) : 0);
        Vector3f thick = THICK.set(dir).cross(flat).normalize();
        float cr = Mth.cos(roll), sr = Mth.sin(roll);
        flat.mul(cr).add(thick.x * sr, thick.y * sr, thick.z * sr);
        thick.set(dir).cross(flat).normalize();
        if (alpha > .01f) {
            sword(poseStack, buffer, view, tip, dir, flat, thick, l, color, alpha * appear, light);
        }
        // Streaking along its way
        if (speed > 0) {
            for (int i = 0; i < TRAIL; i++) {
                float t = (float) i / (TRAIL - 1);
                path(hang, raised, length, Math.max(0, e - t * .45f), TRAIL_POINTS[i]);
                TRAIL_COLOR[i] = BossMesh.glow(color, (1 - t) * (.5f + .4f * speed));
                TRAIL_CORE[i] = BossMesh.glow(0xFFFFFF, (1 - t) * (1 - t) * .8f);
            }
            VertexConsumer streak = BossMesh.light(buffer, BossMesh.BEAM);
            RitualMesh.thread(streak, poseStack.last(), view.eye(), TRAIL_POINTS, 1.1f, TRAIL_COLOR, light);
            RitualMesh.thread(streak, poseStack.last(), view.eye(), TRAIL_POINTS, .4f, TRAIL_CORE, light);
        }
        // The flash it forms in
        if (age < 12) {
            float k = 1 - age / 12;
            RitualMesh.billboard(BossMesh.light(buffer, BossMesh.GLOW), poseStack, view, WORK.set(dir).mul(-length * .4f).add(tip), 1.5f + 4 * (1 - k), 0, -1,
                    BossMesh.glow(0xFFFFFF, k), light);
        }
        // Where it strikes: a burst of light, a ring racing out, then a glow at its foot as it stands
        if (until <= 0) {
            float since = -until;
            float k = 1 - BossMesh.ramp(since, 0, 8);
            VertexConsumer ring = BossMesh.light(buffer, BossMesh.RING);
            BossMesh.pool(ring, poseStack.last(), 0, .06f, 0, 1 + 5 * BossMesh.ramp(since, 0, 10), since * .05f, BossMesh.glow(color, k), light);
            VertexConsumer glow = BossMesh.light(buffer, BossMesh.GLOW);
            BossMesh.pool(glow, poseStack.last(), 0, .05f, 0, 2.6f, 0, BossMesh.glow(color, .7f * alpha), light);
            RitualMesh.billboard(glow, poseStack, view, WORK.set(0, .4f, 0), 3 + 4 * (1 - k), 0, -1, BossMesh.glow(0xFFFFFF, k), light);
        } else if (until < 20) {
            // The spot lights up as it comes
            BossMesh.pool(BossMesh.light(buffer, BossMesh.GLOW), poseStack.last(), 0, .05f, 0, 1.2f + 1.4f * (1 - until / 20), 0,
                    BossMesh.glow(color, .5f * (1 - until / 20)), light);
        }
        // Breaking into motes
        if (until < -(STAND - 8)) {
            float t = BossMesh.ramp(-until, STAND - 8, STAND);
            VertexConsumer motes = BossMesh.light(buffer, BossMesh.MOTE);
            for (int k = 0; k < 14; k++) {
                float along = BossMesh.hash(seed + k * 3) * length * .9f;
                Vector3f drift = DRIFT.set(BossMesh.hash(seed + k * 5) - .5f, .6f + BossMesh.hash(seed + k * 7), BossMesh.hash(seed + k * 11) - .5f).mul(2.2f * t);
                Vector3f at = WORK.set(dir).mul(-along).add(tip).add(drift);
                RitualMesh.billboard(motes, poseStack, view, at, .35f * (1 - t * .5f), 0, -1, BossMesh.glow(k % 3 == 0 ? 0xFFFFFF : color, 1 - t), light);
            }
        }
    }

    /**
     * Where its point is {@code e} (0 to 1) of the way along its dive, worked out in {@code dest}: up from where it hangs,
     * over, and down onto the origin (a curve through {@code hang}, five blocks on along {@code raised}, a point high
     * over the mark, and the mark, its point a little in the ground).
     */
    private static Vector3f path(Vector3f hang, Vector3f raised, float length, float e, Vector3f dest) {
        float u = 1 - e;
        float a = u * u * u, b = 3 * u * u * e, c = 3 * u * e * e, d = e * e * e;
        float top = Math.max(hang.y, 6) + 4;
        return dest.set(a * hang.x + b * (hang.x + raised.x * 5),
                a * hang.y + b * (hang.y + raised.y * 5) + c * top - d * length * .2f,
                a * hang.z + b * (hang.z + raised.z * 5));
    }

    /**
     * A golden sword, its point at {@code tip}, its blade running back from it against {@code dir}, flat across
     * {@code flat}; {@code length} from point to pommel. Its blade is light (a pale body seen through, the same shape
     * glowing over it, runes burning down its fuller, its edges glittering); its hilt is chased gold: a guard of two
     * feathered wings swept toward the point round a glowing gem, a grip bound in gold wire, a pommel like a little sun
     * with a gem at its heart. A halo shines behind the guard, sparks drift off the blade. All of it fades with {@code alpha}.
     */
    public static void sword(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f tip, Vector3f dir, Vector3f flat, Vector3f thick,
                             float length, int color, float alpha, int light) {
        float l = length, blade = l * .74f, w = l * .085f;
        int pale = BossMesh.mix(color, 0xFFFFFF, .6f);
        Quaternionf turn = AXES.set(AX.set(flat).normalize(), AY.set(dir).negate(), AZ.set(thick).normalize()).getNormalizedRotation(TURN);
        PoseStack.Pose frame = place(poseStack, tip, turn);
        // The blade: pale light seen through, the same shape glowing over it
        Baked shape = blade(l);
        shape.drawSorted(buffer.getBuffer(SpellRenderTypes.veilInOrder(BossMesh.SWORD)), frame, 1, BossMesh.argb(pale, .62f * alpha), light);
        shape.draw(BossMesh.light(buffer, BossMesh.SWORD), frame, 1, BossMesh.glow(color, .75f * alpha), light);
        // The hilt: chased gold, seen through as it fades; whole near the eye, lighter far from it
        Matrix4f at = frame.pose();
        float far2 = at.m30() * at.m30() + at.m31() * at.m31() + at.m32() * at.m32();
        Baked hilt = hilt(l * l >= NEAR * NEAR * far2);
        hilt.drawSorted(buffer.getBuffer(SpellRenderTypes.veilInOrder(BellModel.GOLD)), frame, l, BossMesh.argb(0xFFFFFF, alpha), light);
        // Runes burning down the fuller, both faces
        VertexConsumer runes = BossMesh.light(buffer, BellModel.RUNE_BAND);
        int lit = BossMesh.glow(BossMesh.mix(color, 0xFFFFFF, .3f), alpha);
        float x0 = -w * .3f, x1 = w * .3f, y0 = blade * .1f, y1 = blade * .95f, u = blade / (w * 4);
        for (int side = -1; side <= 1; side += 2) {
            float z = side * (w * .2f + .006f) * 1.1f;
            if (side > 0) {
                RenderHelper.vertex(runes, frame, x0, y0, z, 0, 1, lit, light, 0, 0, side);
                RenderHelper.vertex(runes, frame, x1, y0, z, 0, 0, lit, light, 0, 0, side);
                RenderHelper.vertex(runes, frame, x1, y1, z, u, 0, lit, light, 0, 0, side);
                RenderHelper.vertex(runes, frame, x0, y1, z, u, 1, lit, light, 0, 0, side);
            } else {
                RenderHelper.vertex(runes, frame, x0, y1, z, u, 1, lit, light, 0, 0, side);
                RenderHelper.vertex(runes, frame, x1, y1, z, u, 0, lit, light, 0, 0, side);
                RenderHelper.vertex(runes, frame, x1, y0, z, 0, 0, lit, light, 0, 0, side);
                RenderHelper.vertex(runes, frame, x0, y0, z, 0, 1, lit, light, 0, 0, side);
            }
        }
        // Its edges glittering, a halo behind the guard, a gem's light, sparks drifting off it
        VertexConsumer edge = BossMesh.light(buffer, BossMesh.BEAM);
        EDGE_COLOR[0] = BossMesh.glow(0xFFFFFF, alpha);
        EDGE_COLOR[1] = BossMesh.glow(0xFFFFFF, .8f * alpha);
        EDGE_COLOR[2] = BossMesh.glow(color, .5f * alpha);
        for (int side = -1; side <= 1; side += 2) {
            float s1 = side * w * .98f, s2 = side * w * .85f;
            EDGE[0].set(tip);
            EDGE[1].set(dir).mul(-blade * .2f).add(tip).add(flat.x * s1, flat.y * s1, flat.z * s1);
            EDGE[2].set(dir).mul(-blade).add(tip).add(flat.x * s2, flat.y * s2, flat.z * s2);
            RitualMesh.thread(edge, poseStack.last(), view.eye(), EDGE, Math.min(w * .35f, .25f), EDGE_COLOR, light);
        }
        Vector3f guard = AT.set(dir).mul(-blade).add(tip);
        VertexConsumer halo = BossMesh.light(buffer, BossMesh.RING);
        // Glows that grow with the sword, but not so far that a giant one washes out the whole view
        float big = Math.min(length, 4.5f);
        RitualMesh.billboard(halo, poseStack, view, guard, big * .6f, 0, -1, BossMesh.glow(color, .6f * alpha), light);
        VertexConsumer glow = BossMesh.light(buffer, BossMesh.GLOW);
        RitualMesh.billboard(glow, poseStack, view, guard, big * .5f, 0, -1, BossMesh.glow(color, .55f * alpha), light);
        RitualMesh.billboard(glow, poseStack, view, guard, big * .14f, 0, -1, BossMesh.glow(0xFFFFFF, .9f * alpha), light);
        RitualMesh.billboard(glow, poseStack, view, AT.set(dir).mul(-blade * .45f).add(tip), big * .9f, 0, -1,
                BossMesh.glow(color, .2f * alpha * Math.min(1, 4.5f / length)), light);
        RitualMesh.billboard(glow, poseStack, view, AT.set(dir).mul(-length * .99f).add(tip), big * .16f, 0, -1, BossMesh.glow(0xFFFFFF, .7f * alpha), light);
        VertexConsumer motes = BossMesh.light(buffer, BossMesh.MOTE);
        int seed = (int) (tip.x * 31 + tip.z * 17);
        for (int k = 0; k < 8; k++) {
            float t = RenderHelper.rem(Math.abs(tip.y * .7f + k * .37f + BossMesh.hash(seed + k) * 3), 1);
            float off = (BossMesh.hash(seed + k * 5) - .5f) * w * 3;
            Vector3f spark = AT.set(dir).mul(-blade * BossMesh.hash(seed + k * 3)).add(tip).add(flat.x * off, flat.y * off + t * 1.2f, flat.z * off);
            RitualMesh.billboard(motes, poseStack, view, spark, .22f, 0, -1, BossMesh.glow(k % 2 == 0 ? 0xFFFFFF : color, Mth.sin(t * Mth.PI) * alpha), light);
        }
    }

    /** The blade's shape for a sword {@code l} long, its point at the origin running up +Y: a flat diamond, drawn to a point. */
    private static Baked blade(float l) {
        if (l == bladeLength) {
            return BLADE;
        }
        bladeLength = l;
        float blade = l * .74f, w = l * .085f;
        int n = BLADE_STEPS + 1;
        for (int i = 0; i < n; i++) {
            float t = (float) i / (n - 1);
            PATH[i].set(0, t * blade, 0);
            SX[i] = w * (float) Math.pow(Math.min(1, t / .22f), .7f) * (1 - .15f * t) + .005f;
            SY[i] = SX[i] * .2f + .006f;
        }
        Sculpt.sweep(BLADE.clear(), Baked.space(), PATH, SX, SY, Sculpt.DIAMOND, true, X, 1 / blade, WHITE, true, 0);
        return BLADE;
    }

    /** The hilt of a sword one block long, worked out the first time it is asked for: {@code full}, or the lighter cut. */
    private static Baked hilt(boolean full) {
        Baked kept = full ? fullHilt : lightHilt;
        if (kept == null) {
            kept = new Baked();
            hilt(kept, new PoseStack(), full);
            if (full) {
                fullHilt = kept;
            } else {
                lightHilt = kept;
            }
        }
        return kept;
    }

    /**
     * The hilt of a sword one block long, the blade's point at the origin: the winged guard and its gem, the bound grip,
     * the sunburst pommel, in white (tinted when drawn). The lighter cut has no bevels on its wings and fewer facets,
     * sides and rings round; the same shape.
     */
    private static void hilt(VertexConsumer c, PoseStack poseStack, boolean full) {
        float l = 1, blade = l * .74f, w = l * .085f;
        float g = l * .24f, gh = l * .018f;
        int argb = 0xFFFFFFFF, gem = BossMesh.argb(0xFF8090, 1);
        poseStack.pushPose();
        poseStack.translate(0, blade, 0);
        // The two wings, feathered, swept toward the point
        float[] wing = {w * .5f, gh * 1.4f, g * .35f, gh * 2.4f, g * .7f, gh * 1.6f, g * .95f, -gh * 1.2f, g * 1.06f, -gh * 5.2f, g * .86f, -gh * 3.4f, g * .78f,
                -gh * 4.8f, g * .62f, -gh * 2.6f, g * .52f, -gh * 3.8f, g * .4f, -gh * 1.8f, g * .28f, -gh * 2.4f, w * .5f, -gh * 1.2f};
        float[] mirror = new float[wing.length];
        int m = wing.length / 2;
        for (int i = 0; i < m; i++) {
            mirror[2 * i] = -wing[2 * (m - 1 - i)];
            mirror[2 * i + 1] = wing[2 * (m - 1 - i) + 1];
        }
        // The outline runs clockwise round the right wing as written: turn it about
        float bevel = full ? w * .05f : 0;
        Sculpt.slab(c, poseStack.last(), mirror, w * .3f, bevel, 5 / l, argb, argb, 0);
        float[] right = new float[wing.length];
        for (int i = 0; i < m; i++) {
            right[2 * i] = -mirror[2 * i];
            right[2 * i + 1] = mirror[2 * i + 1];
        }
        float[] rightCcw = new float[wing.length];
        for (int i = 0; i < m; i++) {
            rightCcw[2 * i] = right[2 * (m - 1 - i)];
            rightCcw[2 * i + 1] = right[2 * (m - 1 - i) + 1];
        }
        Sculpt.slab(c, poseStack.last(), rightCcw, w * .3f, bevel, 5 / l, argb, argb, 0);
        // The boss at the wings' heart, a gem set in each face
        Sculpt.lathe(c, poseStack.last(), BellModel.sphere(w * .55f, full ? 8 : 5), full ? 12 : 8, 1, LAID, argb, argb, 0);
        int facets = full ? 8 : 5;
        for (int side = -1; side <= 1; side += 2) {
            poseStack.pushPose();
            poseStack.translate(0, 0, side * w * .45f);
            poseStack.mulPose(new Quaternionf().rotationX(side * Mth.HALF_PI));
            Sculpt.gem(c, poseStack.last(), w * .38f, w * .18f, w * .12f, facets, gem, 0);
            poseStack.popPose();
        }
        // The grip: a dark core bound in gold wire
        float grip = l * .17f;
        Vector3f[] gripPath = {new Vector3f(0, gh * 2.4f, 0), new Vector3f(0, gh * 2.4f + grip, 0)};
        Sculpt.sweep(c, poseStack.last(), gripPath, Sculpt.fill(w * .24f, 2), Sculpt.fill(w * .24f, 2), Sculpt.circle(full ? 8 : 6), false, null, LAID,
                Sculpt.fill(BossMesh.argb(0x8A6030, 1), 2), true, 0);
        for (int k = 0; k < 6; k++) {
            poseStack.pushPose();
            poseStack.translate(0, gh * 2.4f + (k + .5f) * grip / 6, 0);
            poseStack.mulPose(new Quaternionf().rotationZ(.25f));
            Sculpt.torus(c, poseStack.last(), w * .27f, w * .05f, full ? 10 : 6, full ? 4 : 3, 0, Mth.TWO_PI, 2, argb, 0);
            poseStack.popPose();
        }
        // The pommel: a ring like a little sun, rays round it, a gem at its heart
        poseStack.translate(0, gh * 2.4f + grip + w * .55f, 0);
        poseStack.pushPose();
        poseStack.mulPose(new Quaternionf().rotationX(Mth.HALF_PI));
        Sculpt.torus(c, poseStack.last(), w * .42f, w * .1f, full ? 16 : 10, full ? 6 : 4, 0, Mth.TWO_PI, 3, argb, 0);
        poseStack.popPose();
        for (int k = 0; k < 8; k++) {
            float a = k * Mth.TWO_PI / 8;
            BossMesh.horn(c, poseStack.last(), new Vector3f(Mth.cos(a) * w * .5f, Mth.sin(a) * w * .5f, 0), new Vector3f(Mth.cos(a), Mth.sin(a), 0), new Vector3f(),
                    w * (k % 2 == 0 ? .5f : .3f), w * .08f, full ? 4 : 3, full ? 2 : 1, argb, argb, 0);
        }
        poseStack.mulPose(new Quaternionf().rotationX(Mth.HALF_PI));
        Sculpt.gem(c, poseStack.last(), w * .3f, w * .14f, w * .14f, facets, gem, 0);
        poseStack.popPose();
    }

    /** The pose at {@code at} turned by {@code turn}, worked out on a pose kept for it (a pushed pose is a new one). */
    private static PoseStack.Pose place(PoseStack poseStack, Vector3f at, Quaternionf turn) {
        PoseStack.Pose from = poseStack.last(), p = FRAME.last();
        p.pose().set(from.pose());
        p.normal().set(from.normal());
        p.trustedNormals = from.trustedNormals;
        FRAME.translate(at.x, at.y, at.z);
        FRAME.mulPose(turn);
        return p;
    }

    private static Vector3f[] vectors(int n) {
        Vector3f[] out = new Vector3f[n];
        for (int i = 0; i < n; i++) {
            out[i] = new Vector3f();
        }
        return out;
    }
}
