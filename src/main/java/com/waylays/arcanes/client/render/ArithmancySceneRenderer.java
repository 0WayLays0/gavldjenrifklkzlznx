package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.entity.arithmancy.ArithmancyScene;
import com.waylays.arcanes.spells.arithmancy.Operator;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import static com.waylays.arcanes.client.render.ElementFx.FULL;

/**
 * Arithmancy, drawn: figures of gold light traced in the air, drawn stroke by stroke as they appear; circles, bands of
 * symbols and equations turning round them, triangles, squares and hexagons inscribed in them; the operator they are
 * cast with written in their middle. A circle round a singularity that compresses and bursts in a wave; a geodesic
 * barrier of triangles round whom it shelters, rings turning about it, flaring where it takes a blow, flickering as it
 * wears out; a vast circle in the sky, beams falling from it closer and closer to one spot, then a column of light there.
 */
public class ArithmancySceneRenderer extends EntityRenderer<ArithmancyScene> {
    private static final ResourceLocation LINE = tex("line"), SYMBOLS = tex("symbols"), EQUATIONS = tex("equations");
    private static final ResourceLocation GLOW = BossMesh.GLOW;
    private static final int GOLD = 0xF2C75C, PALE = 0xFFF1C8, DEEP = 0xC8963C;
    private static final Vector3f X = new Vector3f(1, 0, 0), Y = new Vector3f(0, 1, 0), Z = new Vector3f(0, 0, 1);
    /** A geodesic sphere (an icosahedron cut once): its edges, worked out once. */
    private static final float[][] EDGES = geodesic();

    public ArithmancySceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    private static ResourceLocation tex(String name) {
        return ArcanesOublies.id("textures/entity/arithmancy/" + name + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(ArithmancyScene e) {
        return LINE;
    }

    @Override
    public boolean shouldRender(ArithmancyScene e, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(ArithmancyScene e, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource out, int packedLight) {
        SceneBuffers buffer = SceneBuffers.begin();
        float age = e.tickCount + partialTicks;
        switch (e.getKind()) {
            case SINGULARITY -> singularity(e, poseStack, buffer, age);
            case BARRIER -> barrier(e, poseStack, buffer, age, partialTicks);
            case INFINITY -> infinity(e, poseStack, buffer, age);
            case TANGENT -> tangent(e, poseStack, buffer, age);
            case PERIMETER -> perimeter(e, poseStack, buffer, age);
            case PRIME -> prime(e, poseStack, buffer, age, partialTicks);
            case REMAINDER -> remainder(e, poseStack, buffer, age, partialTicks);
            case PREDICTION -> prediction(e, poseStack, buffer, age);
        }
        buffer.flush(out);
        symbol(e, poseStack, out, age);
        numbers(e, poseStack, out, age, partialTicks);
        super.render(e, entityYaw, partialTicks, poseStack, out, packedLight);
    }

    // ---------------------------------------------------------------- strokes of light

    private static int glow(int rgb, float k) {
        return BossMesh.glow(rgb, Mth.clamp(k, 0, 1));
    }

    /** An arc of a circle in the plane of u and v, from angle a0 to a1, {@code w} wide, drawn as a fine stroke. */
    private static void arc(VertexConsumer c, PoseStack.Pose p, Vector3f centre, Vector3f u, Vector3f v, float r, float w, float a0, float a1, int argb) {
        int segs = Math.max(2, (int) (Math.abs(a1 - a0) / Mth.TWO_PI * 64));
        Vector3f n = new Vector3f(u).cross(v).normalize();
        for (int s = 0; s < segs; s++) {
            float b0 = a0 + (a1 - a0) * s / segs, b1 = a0 + (a1 - a0) * (s + 1) / segs;
            float c0 = Mth.cos(b0), s0 = Mth.sin(b0), c1 = Mth.cos(b1), s1 = Mth.sin(b1);
            point(c, p, centre, u, v, r - w, c0, s0, 0, 0, argb, n);
            point(c, p, centre, u, v, r + w, c0, s0, 0, 1, argb, n);
            point(c, p, centre, u, v, r + w, c1, s1, 1, 1, argb, n);
            point(c, p, centre, u, v, r - w, c1, s1, 1, 0, argb, n);
        }
    }

    private static void point(VertexConsumer c, PoseStack.Pose p, Vector3f centre, Vector3f u, Vector3f v, float r, float cos, float sin, float tu, float tv,
                              int argb, Vector3f n) {
        RenderHelper.vertex(c, p, centre.x + (u.x * cos + v.x * sin) * r, centre.y + (u.y * cos + v.y * sin) * r, centre.z + (u.z * cos + v.z * sin) * r,
                tu, tv, argb, FULL, n.x, n.y, n.z);
    }

    /** A straight stroke from a to b, {@code w} wide, lying in the plane square to {@code n}. */
    private static void stroke(VertexConsumer c, PoseStack.Pose p, Vector3f a, Vector3f b, Vector3f n, float w, int argb) {
        Vector3f d = new Vector3f(b).sub(a);
        Vector3f side = new Vector3f(d).cross(n);
        if (side.lengthSquared() < 1.0E-8f) {
            side = BossMesh.across(new Vector3f(d).normalize());
        }
        side.normalize().mul(w);
        RenderHelper.vertex(c, p, a.x - side.x, a.y - side.y, a.z - side.z, 0, 0, argb, FULL, n.x, n.y, n.z);
        RenderHelper.vertex(c, p, a.x + side.x, a.y + side.y, a.z + side.z, 0, 1, argb, FULL, n.x, n.y, n.z);
        RenderHelper.vertex(c, p, b.x + side.x, b.y + side.y, b.z + side.z, 1, 1, argb, FULL, n.x, n.y, n.z);
        RenderHelper.vertex(c, p, b.x - side.x, b.y - side.y, b.z - side.z, 1, 0, argb, FULL, n.x, n.y, n.z);
    }

    /** A regular polygon of {@code n} sides inscribed in a circle of radius r (plane u, v), drawn up to {@code drawn} (0 to 1) of its sides. */
    private static void polygon(VertexConsumer c, PoseStack.Pose p, Vector3f centre, Vector3f u, Vector3f v, float r, int n, float turn, float w, float drawn,
                                int argb) {
        Vector3f norm = new Vector3f(u).cross(v).normalize();
        int sides = (int) Math.ceil(n * Mth.clamp(drawn, 0, 1));
        for (int k = 0; k < sides; k++) {
            float a0 = turn + k * Mth.TWO_PI / n, a1 = turn + (k + 1) * Mth.TWO_PI / n;
            float part = Math.min(1, n * drawn - k);
            Vector3f pa = on(centre, u, v, r, a0), pb = on(centre, u, v, r, a1);
            stroke(c, p, pa, new Vector3f(pa).lerp(pb, part), norm, w, argb);
        }
    }

    /** The point at angle a on a circle of radius r in the plane u, v. */
    private static Vector3f on(Vector3f centre, Vector3f u, Vector3f v, float r, float a) {
        return new Vector3f(centre).add(new Vector3f(u).mul(Mth.cos(a) * r)).add(new Vector3f(v).mul(Mth.sin(a) * r));
    }

    /** A band of symbols (or equations) round a circle, turning. */
    private static void band(MultiBufferSource buffer, PoseStack.Pose p, ResourceLocation tex, Vector3f centre, Vector3f u, Vector3f v, float r0, float r1,
                             float turn, float tiles, int argb) {
        BossMesh.annulus(BossMesh.light(buffer, tex), p, centre, u, v, r0, r1, 72, tiles, turn, 0, argb, argb, FULL, true);
    }

    /** A soft glow facing the camera. */
    private void glowAt(MultiBufferSource buffer, PoseStack.Pose p, Vector3f at, float size, int argb) {
        Quaternionf q = this.entityRenderDispatcher.cameraOrientation();
        Vector3f right = q.transform(new Vector3f(1, 0, 0)), up = q.transform(new Vector3f(0, 1, 0));
        BossMesh.plate(BossMesh.light(buffer, GLOW), p, at, right, up, size, argb, FULL);
    }

    /**
     * A mathematical circle (rings, a band of symbols, inscribed polygons) in the plane u, v round {@code centre}: drawn
     * stroke by stroke as {@code drawn} goes 0 to 1, turning with {@code spin}.
     */
    private static void figure(MultiBufferSource buffer, PoseStack.Pose p, Vector3f centre, Vector3f u, Vector3f v, float r, float drawn, float spin, float k,
                               boolean equations) {
        VertexConsumer c = BossMesh.light(buffer, LINE);
        float w = Math.max(.03f, r * .012f);
        float d1 = BossMesh.ramp(drawn, 0, .45f), d2 = BossMesh.ramp(drawn, .2f, .7f), d3 = BossMesh.ramp(drawn, .45f, 1);
        arc(c, p, centre, u, v, r, w * 1.4f, spin, spin + Mth.TWO_PI * d1, glow(PALE, k));
        arc(c, p, centre, u, v, r * .78f, w, -spin, -spin + Mth.TWO_PI * d2, glow(GOLD, k));
        arc(c, p, centre, u, v, r * .3f, w, spin * 2, spin * 2 + Mth.TWO_PI * d2, glow(GOLD, k));
        polygon(c, p, centre, u, v, r * .78f, 3, -spin - Mth.HALF_PI, w, d3, glow(GOLD, k * .9f));
        polygon(c, p, centre, u, v, r * .78f, 3, -spin + Mth.HALF_PI, w, d3, glow(GOLD, k * .9f));
        polygon(c, p, centre, u, v, r * .55f, 4, spin * 1.5f, w * .8f, d3, glow(DEEP, k * .8f));
        polygon(c, p, centre, u, v, r * .55f, 6, -spin * .7f, w * .8f, d3, glow(DEEP, k * .7f));
        if (d2 > .05f) {
            band(buffer, p, SYMBOLS, centre, u, v, r * .82f, r * .96f, spin * .5f, 3, glow(GOLD, k * d2 * .8f));
            if (equations) {
                band(buffer, p, EQUATIONS, centre, u, v, r * .34f, r * .46f, -spin * .8f, 1, glow(PALE, k * d3 * .7f));
            }
        }
        // Ticks round its rim, like a dial
        int ticks = 36;
        for (int t = 0; t < (int) (ticks * d1); t++) {
            float a = spin + t * Mth.TWO_PI / ticks;
            Vector3f n = new Vector3f(u).cross(v).normalize();
            stroke(c, p, on(centre, u, v, r * 1.02f, a), on(centre, u, v, r * (t % 3 == 0 ? 1.1f : 1.06f), a), n, w * .6f, glow(PALE, k * .7f));
        }
    }

    /** The operator cast with, written large in the figure's middle (facing the camera). */
    private void symbol(ArithmancyScene e, PoseStack poseStack, MultiBufferSource out, float age) {
        Operator op = e.operator();
        if (op == Operator.NONE) {
            return;
        }
        float fade;
        float y;
        switch (e.getKind()) {
            case SINGULARITY -> {
                fade = BossMesh.ramp(age, 4, 10) * (1 - BossMesh.ramp(age, ArithmancyScene.SING_RELEASE - 2, ArithmancyScene.SING_RELEASE));
                y = 2.8f + e.getSize() * .5f;
            }
            case INFINITY -> {
                fade = BossMesh.ramp(age, 8, 20) * (1 - BossMesh.ramp(age, e.dischargeTime(), e.dischargeTime() + 10));
                y = ArithmancyScene.INF_HEIGHT;
            }
            case BARRIER -> {
                fade = BossMesh.ramp(age, 2, 10) * (1 - BossMesh.ramp(age, e.getLife() - 10, e.getLife())) * .8f;
                y = 1 + e.getSize() + .6f;
            }
            default -> {
                return;
            }
        }
        if (fade <= .02f) {
            return;
        }
        Font font = getFont();
        poseStack.pushPose();
        poseStack.translate(0, y, 0);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        float s = e.getKind() == ArithmancyScene.Kind.INFINITY ? .45f : .12f;
        poseStack.scale(s, -s, s);
        Matrix4f m = poseStack.last().pose();
        int alpha = Math.max(8, (int) (255 * fade));
        font.drawInBatch(op.symbol, -font.width(op.symbol) / 2f, -4, alpha << 24 | PALE, false, m, out, Font.DisplayMode.NORMAL, 0, FULL);
        poseStack.popPose();
    }

    // ---------------------------------------------------------------- the small sums

    /** Words over the scene, facing the camera, {@code y} up, {@code s} the size of a pixel. */
    private void write(String text, PoseStack poseStack, MultiBufferSource out, float y, float s, float fade, int colour) {
        if (fade <= .03f) {
            return;
        }
        Font font = getFont();
        poseStack.pushPose();
        poseStack.translate(0, y, 0);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        poseStack.scale(s, -s, s);
        font.drawInBatch(text, -font.width(text) / 2f, -4, Math.max(8, (int) (255 * fade)) << 24 | colour, false, poseStack.last().pose(), out, Font.DisplayMode.NORMAL, 0, FULL);
        poseStack.popPose();
    }

    private void numbers(ArithmancyScene e, PoseStack poseStack, MultiBufferSource out, float age, float partialTicks) {
        float ends = BossMesh.ramp(age, 0, 5) * (1 - BossMesh.ramp(age, e.getLife() - 8, e.getLife()));
        float flash = Math.max(0, 1 - Math.max(0, e.sinceFlash(partialTicks)) / 12);
        switch (e.getKind()) {
            // The count so far over the foe's head, large and white on a prime
            case PRIME -> write(String.valueOf(e.count()), poseStack, out, e.getSize() + .75f, .04f + .022f * flash, ends, flash > .05f ? 0xFFFFFF : GOLD);
            case REMAINDER -> write((age > e.getLife() - 12 ? "+" : "") + String.format(java.util.Locale.ROOT, "%.1f", age > e.getLife() - 12 ? e.discharge() * ArithmancyScene.REMAINDER_SHARE
                    : e.discharge()), poseStack, out, 2.45f, .026f + .012f * flash, ends * (e.discharge() > 0 ? 1 : .35f), age > e.getLife() - 12 ? 0x9CFF9C : PALE);
            case PREDICTION -> write(e.count() + "%", poseStack, out, 2.3f + age * .02f, .026f, ends, PALE);
            default -> {
            }
        }
    }

    /** A line with a tick every block, drawn from its start; where it leaves a wall, the angle it makes with it. */
    private void tangent(ArithmancyScene e, PoseStack poseStack, MultiBufferSource buffer, float age) {
        PoseStack.Pose p = poseStack.last();
        VertexConsumer c = BossMesh.light(buffer, LINE);
        float t = age - e.count() * 2, k = BossMesh.ramp(t, 0, 1) * (1 - BossMesh.ramp(t, 5, 15)), len = e.getSize() * BossMesh.ramp(t, 0, 2);
        if (k <= .01f) {
            return;
        }
        Vec3 look = Vec3.directionFromRotation(e.getXRot(), e.getYRot());
        Vector3f d = look.toVector3f(), side = BossMesh.across(d), up = new Vector3f(side).cross(d).normalize(), end = new Vector3f(d).mul(len);
        for (Vector3f n : new Vector3f[] {side, up}) {
            stroke(c, p, new Vector3f(), end, n, .035f, glow(0xFFFFFF, k));
            stroke(c, p, new Vector3f(), end, n, .11f, glow(GOLD, k * .55f));
        }
        for (int i = 1; i < len; i++) {
            Vector3f at = new Vector3f(d).mul(i);
            float h = i % 5 == 0 ? .16f : .08f;
            stroke(c, p, new Vector3f(up).mul(-h).add(at), new Vector3f(up).mul(h).add(at), side, .018f, glow(PALE, k * .8f));
        }
        if (e.count() > 0) {
            arc(c, p, new Vector3f(), d, up, .55f, .025f, -1.2f, 1.2f, glow(PALE, k));
        } else {
            polygon(c, p, new Vector3f(d).mul(.5f), side, up, .32f, 3, age * .1f, .02f, 1, glow(GOLD, k));
            arc(c, p, new Vector3f(d).mul(.5f), side, up, .32f, .02f, 0, Mth.TWO_PI, glow(PALE, k));
        }
        glowAt(buffer, p, end, .7f, glow(PALE, k));
    }

    /** A square of light, its corners marked, walls of thin lines rising on it; it closes to its middle in a flash. */
    private void perimeter(ArithmancyScene e, PoseStack poseStack, MultiBufferSource buffer, float age) {
        PoseStack.Pose p = poseStack.last();
        VertexConsumer c = BossMesh.light(buffer, LINE);
        float close = BossMesh.ramp(age, ArithmancyScene.PER_CLOSE - 3, ArithmancyScene.PER_CLOSE + 3), k = 1 - BossMesh.ramp(age, ArithmancyScene.PER_CLOSE + 3, ArithmancyScene.PER_TIME);
        float drawn = BossMesh.ramp(age, 0, 9), half = e.getSize() * (1 - .8f * close), r = half * Mth.SQRT_OF_TWO;
        polygon(c, p, new Vector3f(0, .06f, 0), X, Z, r, 4, Mth.PI / 4, .05f, drawn, glow(PALE, k));
        polygon(c, p, new Vector3f(0, .06f, 0), X, Z, r * .9f, 4, Mth.PI / 4, .02f, drawn, glow(GOLD, k));
        float high = 1.6f * BossMesh.ramp(age, 5, 12);
        for (int s = 0; s < 4; s++) {
            Vector3f a = on(new Vector3f(0, .06f, 0), X, Z, r, Mth.PI / 4 + s * Mth.HALF_PI), b = on(new Vector3f(0, .06f, 0), X, Z, r, Mth.PI / 4 + (s + 1) * Mth.HALF_PI);
            Vector3f out = new Vector3f(a).add(b).setComponent(1, 0).normalize();
            stroke(c, p, a, new Vector3f(a).add(0, high, 0), out, .035f, glow(PALE, k));
            for (int i = 1; i < 8; i++) {
                Vector3f foot = new Vector3f(a).lerp(b, i / 8f);
                stroke(c, p, foot, new Vector3f(foot).add(0, high * (i % 2 == 0 ? .5f : .3f), 0), out, .015f, glow(GOLD, k * .6f));
            }
            if (high > .1f) {
                stroke(c, p, new Vector3f(a).add(0, high, 0), new Vector3f(b).add(0, high, 0), out, .025f, glow(GOLD, k * .8f));
            }
        }
        // Its diagonals, that say where it closes
        stroke(c, p, on(new Vector3f(0, .05f, 0), X, Z, r * drawn, Mth.PI / 4), on(new Vector3f(0, .05f, 0), X, Z, r * drawn, Mth.PI * 1.25f), Y, .015f, glow(DEEP, k * .7f));
        stroke(c, p, on(new Vector3f(0, .05f, 0), X, Z, r * drawn, Mth.PI * .75f), on(new Vector3f(0, .05f, 0), X, Z, r * drawn, Mth.PI * 1.75f), Y, .015f, glow(DEEP, k * .7f));
        glowAt(buffer, p, new Vector3f(0, .8f, 0), 3, glow(PALE, close * k * .8f));
    }

    /** A ring of seven marks over the foe's head, one lit for each blow counted, the primes larger. */
    private void prime(ArithmancyScene e, PoseStack poseStack, MultiBufferSource buffer, float age, float partialTicks) {
        PoseStack.Pose p = poseStack.last();
        VertexConsumer c = BossMesh.light(buffer, LINE);
        float k = BossMesh.ramp(age, 0, 6) * (1 - BossMesh.ramp(age, e.getLife() - 10, e.getLife())), flash = Math.max(0, 1 - Math.max(0, e.sinceFlash(partialTicks)) / 12);
        Vector3f mid = new Vector3f(0, e.getSize() + .35f, 0);
        arc(c, p, mid, X, Z, .62f, .015f, 0, Mth.TWO_PI, glow(GOLD, k * .8f));
        for (int i = 1; i <= ArithmancyScene.PRIME_LAST; i++) {
            boolean big = i == 2 || i == 3 || i == 5 || i == 7, done = i <= e.count();
            polygon(c, p, on(mid, X, Z, .62f, age * .03f + i * Mth.TWO_PI / 7), X, Z, big ? .15f : .08f, big ? 3 : 4, age * .05f, done ? .03f : .012f, 1, glow(done ? 0xFFFFFF : GOLD, k * (done ? 1 : .6f)));
        }
        if (flash > .02f) {
            arc(c, p, new Vector3f(0, e.getSize() * .5f, 0), X, Z, .5f + 1.2f * (1 - flash), .04f, 0, Mth.TWO_PI, glow(PALE, flash));
            glowAt(buffer, p, new Vector3f(0, e.getSize() * .5f, 0), 2.4f, glow(PALE, flash * .7f));
        }
    }

    /** A ring at the caster's feet that fills as the time goes, and gathers up into them at the end. */
    private void remainder(ArithmancyScene e, PoseStack poseStack, MultiBufferSource buffer, float age, float partialTicks) {
        PoseStack.Pose p = poseStack.last();
        VertexConsumer c = BossMesh.light(buffer, LINE);
        float done = e.getLife() - 12, end = BossMesh.ramp(age, done, done + 12), k = BossMesh.ramp(age, 0, 6) * (1 - end), flash = Math.max(0, 1 - Math.max(0, e.sinceFlash(partialTicks)) / 10);
        Vector3f foot = new Vector3f(0, .06f + 1.6f * end, 0);
        float r = .95f - .5f * end;
        arc(c, p, foot, X, Z, r, .02f, 0, Mth.TWO_PI, glow(DEEP, k * .8f));
        arc(c, p, foot, X, Z, r, .05f, -Mth.HALF_PI, -Mth.HALF_PI + Mth.TWO_PI * Math.min(1, age / done), glow(PALE, k + end * .6f * (1 - end)));
        band(buffer, p, SYMBOLS, foot, X, Z, r * .72f, r * .92f, age * .02f, 1, glow(GOLD, k * (.45f + .5f * flash)));
        for (int i = 0; i < 12; i++) {
            float a = -Mth.HALF_PI + i * Mth.TWO_PI / 12;
            stroke(c, p, on(foot, X, Z, r * 1.04f, a), on(foot, X, Z, r * 1.14f, a), Y, .015f, glow(GOLD, k));
        }
        if (end > 0 && e.discharge() > 0) {
            glowAt(buffer, p, new Vector3f(0, 1, 0), 2.4f, glow(0xBFFFB0, (1 - end) * .8f));
        }
    }

    /** Where the blow was to come from, drawn before it came: its path in dashes to where they stood, a cross there, the step aside in an arc. */
    private void prediction(ArithmancyScene e, PoseStack poseStack, MultiBufferSource buffer, float age) {
        PoseStack.Pose p = poseStack.last();
        VertexConsumer c = BossMesh.light(buffer, LINE);
        float k = BossMesh.ramp(age, 0, 2) * (1 - BossMesh.ramp(age, 8, 18));
        float yaw = e.getYRot() * Mth.DEG_TO_RAD;
        Vector3f d = new Vector3f(-Mth.sin(yaw), 0, Mth.cos(yaw)), side = new Vector3f(d.z, 0, -d.x), mid = new Vector3f(0, 1.15f, 0);
        float len = e.getSize();
        for (int i = 0; i < len * 3; i++) {
            Vector3f a = new Vector3f(d).mul(i / 3f + .1f).add(mid), b = new Vector3f(d).mul(i / 3f + .28f).add(mid);
            stroke(c, p, a, b, Y, .02f, glow(PALE, k));
            stroke(c, p, a, b, side, .02f, glow(PALE, k));
        }
        arc(c, p, mid, side, Y, .42f, .02f, age * .15f, age * .15f + Mth.TWO_PI, glow(GOLD, k));
        polygon(c, p, mid, side, Y, .42f, 4, age * .15f, .015f, 1, glow(GOLD, k * .8f));
        for (int s = -1; s <= 1; s += 2) {
            stroke(c, p, new Vector3f(side).mul(.2f).add(mid).add(0, .2f * s, 0), new Vector3f(side).mul(-.2f).add(mid).add(0, -.2f * s, 0), d, .025f, glow(0xFFFFFF, k));
        }
        arc(c, p, new Vector3f(0, .06f, 0), X, Z, .5f + age * .04f, .025f, 0, Mth.TWO_PI, glow(GOLD, k));
    }

    // ---------------------------------------------------------------- Singularity

    private void singularity(ArithmancyScene e, PoseStack poseStack, MultiBufferSource buffer, float age) {
        PoseStack.Pose p = poseStack.last();
        float r = e.getSize();
        boolean root = e.operator() == Operator.ROOT;
        int release = ArithmancyScene.SING_RELEASE;
        float drawn = BossMesh.ramp(age, 0, ArithmancyScene.SING_DRAW);
        float gone = BossMesh.ramp(age, release, release + 6);
        float k = 1 - gone;
        // The circle drawn in the air, upright, facing the way it was cast from; one on the ground under it
        float yaw = e.getYRot() * Mth.DEG_TO_RAD;
        Vector3f across = new Vector3f(Mth.cos(yaw), 0, Mth.sin(yaw));
        Vector3f mid = new Vector3f(0, 1.4f + r * .25f, 0);
        float spin = age * (root ? .09f : .05f);
        if (k > .01f) {
            figure(buffer, p, mid, across, Y, r * .6f, drawn, spin, k, r > 2);
            figure(buffer, p, new Vector3f(0, .06f, 0), X, Z, r, drawn, -spin * .6f, k * .7f, false);
        }
        // The singularity compressing at its heart, brighter and smaller, then gone in a flash
        float squeeze = BossMesh.ramp(age, ArithmancyScene.SING_DRAW, release);
        if (age < release + 4) {
            float size = (.9f + r * .25f) * (1 - .7f * squeeze) * (root ? .7f : 1);
            glowAt(buffer, p, mid, size * 3, glow(GOLD, .5f + .5f * squeeze));
            glowAt(buffer, p, mid, size, glow(PALE, .8f + .2f * squeeze));
            // Strokes of light pulled in towards it
            VertexConsumer c = BossMesh.light(buffer, LINE);
            if (squeeze > 0 && squeeze < 1) {
                for (int i = 0; i < 14; i++) {
                    float a = ArithmancyScene.hash(e.getId() * 5 + i) * Mth.TWO_PI, b = ArithmancyScene.hash(e.getId() * 9 + i) * Mth.PI - Mth.HALF_PI;
                    Vector3f dir = new Vector3f(Mth.cos(a) * Mth.cos(b), Mth.sin(b), Mth.sin(a) * Mth.cos(b));
                    float far = r * (1.4f - squeeze * 1.2f), near = far * .6f;
                    stroke(c, p, new Vector3f(dir).mul(far).add(mid), new Vector3f(dir).mul(near).add(mid), Y, .04f, glow(PALE, .8f));
                }
            }
        }
        // The release: a flash, a wave running out along the ground
        float wave = (age - release) / 16f;
        if (wave >= 0 && wave <= 1) {
            float wr = r * (.2f + 1.1f * wave);
            VertexConsumer c = BossMesh.light(buffer, LINE);
            arc(c, p, new Vector3f(0, .1f, 0), X, Z, wr, .25f + .3f * (1 - wave), 0, Mth.TWO_PI, glow(PALE, 1 - wave));
            arc(c, p, mid, across, Y, wr * .8f, .15f, 0, Mth.TWO_PI, glow(GOLD, (1 - wave) * .8f));
            glowAt(buffer, p, mid, r * 2.5f * (1 - wave * .5f), glow(PALE, (1 - wave) * .9f));
        }
    }

    // ---------------------------------------------------------------- Euclid's Theorem

    private static float[][] geodesic() {
        float t = (1 + Mth.sqrt(5)) / 2;
        float[][] v = {{-1, t, 0}, {1, t, 0}, {-1, -t, 0}, {1, -t, 0}, {0, -1, t}, {0, 1, t}, {0, -1, -t}, {0, 1, -t}, {t, 0, -1}, {t, 0, 1}, {-t, 0, -1},
                {-t, 0, 1}};
        int[][] f = {{0, 11, 5}, {0, 5, 1}, {0, 1, 7}, {0, 7, 10}, {0, 10, 11}, {1, 5, 9}, {5, 11, 4}, {11, 10, 2}, {10, 7, 6}, {7, 1, 8}, {3, 9, 4}, {3, 4, 2},
                {3, 2, 6}, {3, 6, 8}, {3, 8, 9}, {4, 9, 5}, {2, 4, 11}, {6, 2, 10}, {8, 6, 7}, {9, 8, 1}};
        java.util.List<float[]> edges = new java.util.ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (int[] tri : f) {
            Vector3f a = unit(v[tri[0]]), b = unit(v[tri[1]]), c = unit(v[tri[2]]);
            Vector3f ab = new Vector3f(a).add(b).normalize(), bc = new Vector3f(b).add(c).normalize(), ca = new Vector3f(c).add(a).normalize();
            Vector3f[][] small = {{a, ab, ca}, {ab, b, bc}, {ca, bc, c}, {ab, bc, ca}};
            for (Vector3f[] s : small) {
                for (int i = 0; i < 3; i++) {
                    Vector3f p = s[i], q = s[(i + 1) % 3];
                    String key = key(p) + "|" + key(q), back = key(q) + "|" + key(p);
                    if (seen.add(key) && !seen.contains(back)) {
                        edges.add(new float[] {p.x, p.y, p.z, q.x, q.y, q.z});
                    }
                }
            }
        }
        return edges.toArray(new float[0][]);
    }

    private static Vector3f unit(float[] a) {
        return new Vector3f(a[0], a[1], a[2]).normalize();
    }

    private static String key(Vector3f p) {
        return Math.round(p.x * 1000) + "," + Math.round(p.y * 1000) + "," + Math.round(p.z * 1000);
    }

    private void barrier(ArithmancyScene e, PoseStack poseStack, MultiBufferSource buffer, float age, float partialTicks) {
        PoseStack.Pose p = poseStack.last();
        float r = e.getSize();
        float life = e.getLife();
        float up = BossMesh.ramp(age, 0, 12);
        float down = 1 - BossMesh.ramp(age, life - 12, life);
        float health = e.health();
        float flash = Math.max(0, 1 - e.sinceFlash(partialTicks) / 10);
        // Worn out: it flickers
        float flicker = health < .3f ? (float) (.6 + .4 * Math.sin(age * 2.7) * Math.sin(age * 1.3)) : 1;
        float k = up * down * flicker * (.45f + .55f * health) + flash * .6f;
        if (k <= .01f) {
            return;
        }
        Vector3f centre = new Vector3f(0, r > 2.5f ? 1 : .95f, 0);
        VertexConsumer c = BossMesh.light(buffer, LINE);
        boolean root = e.operator() == Operator.ROOT;
        // The camera, as the barrier stands (whom it shelters often looks out from inside it: what passes right before
        // their eyes fades, or it would fill the picture)
        Vec3 camAt = this.entityRenderDispatcher.camera.getPosition().subtract(e.getPosition(partialTicks));
        Vector3f eye = new Vector3f((float) camAt.x, (float) camAt.y, (float) camAt.z);
        for (int layer = 0; layer < Math.max(1, e.count()); layer++) {
            float lr = r * (1 + .18f * layer) * (.6f + .4f * up);
            float turn = age * (layer % 2 == 0 ? .01f : -.014f);
            Quaternionf q = new Quaternionf().rotateY(turn).rotateX(turn * .3f);
            float w = Math.max(.025f, lr * .012f) * (root ? 1.3f : 1);
            int edges = (int) (EDGES.length * BossMesh.ramp(age, 0, 14));
            for (int i = 0; i < edges; i++) {
                float[] ed = EDGES[i];
                Vector3f a = q.transform(new Vector3f(ed[0], ed[1], ed[2])).mul(lr).add(centre);
                Vector3f b = q.transform(new Vector3f(ed[3], ed[4], ed[5])).mul(lr).add(centre);
                Vector3f mid = new Vector3f(a).add(b).mul(.5f);
                Vector3f n = new Vector3f(mid).sub(centre).normalize();
                float near = BossMesh.ramp(mid.distance(eye), .8f, 2.6f);
                stroke(c, p, a, b, n, w, glow(i % 7 == 0 ? PALE : GOLD, k * near * (i % 3 == 0 ? .9f : .6f)));
            }
            // Rings turning about it, and a band of symbols round its middle
            for (int ring = 0; ring < 3; ring++) {
                float tilt = ring * Mth.PI / 3 + age * .02f * (ring + 1);
                Vector3f u = new Vector3f(Mth.cos(tilt), 0, Mth.sin(tilt)), v = new Vector3f(-Mth.sin(tilt) * .4f, 1, Mth.cos(tilt) * .4f).normalize();
                arc(c, p, centre, u, v, lr * 1.04f, w, 0, Mth.TWO_PI, glow(GOLD, k * .5f * BossMesh.ramp(eye.distance(centre), lr * .5f, lr * 1.6f)));
            }
            band(buffer, p, SYMBOLS, centre, X, Z, lr * .96f, lr * 1.12f, age * .02f, Math.max(2, (int) lr), glow(GOLD, k * .6f));
        }
        // The figure on the ground under it
        figure(buffer, p, new Vector3f(0, .05f, 0), X, Z, r, BossMesh.ramp(age, 0, 16), -age * .03f, k * .6f, false);
        if (flash > .02f) {
            glowAt(buffer, p, centre, r * 2.6f, glow(PALE, flash * .5f));
        }
    }

    // ---------------------------------------------------------------- Infinity

    private void infinity(ArithmancyScene e, PoseStack poseStack, MultiBufferSource buffer, float age) {
        PoseStack.Pose p = poseStack.last();
        float h = ArithmancyScene.INF_HEIGHT;
        int dt = e.dischargeTime();
        float R = Math.max(6, e.spread() + 4);
        float drawn = BossMesh.ramp(age, 0, ArithmancyScene.INF_DRAW);
        float k = 1 - BossMesh.ramp(age, dt + 6, dt + ArithmancyScene.INF_AFTER);
        Vector3f sky = new Vector3f(0, h, 0);
        float spin = age * .02f;
        // The vast circle in the sky, flat over the spot; a smaller one inside it turning the other way; satellites of symbols
        figure(buffer, p, sky, X, Z, R, drawn, spin, k, true);
        figure(buffer, p, new Vector3f(0, h - 1.5f, 0), X, Z, R * .45f, BossMesh.ramp(drawn, .3f, 1), -spin * 1.6f, k * .8f, true);
        for (int s = 0; s < 8; s++) {
            float a = spin * 1.3f + s * Mth.TWO_PI / 8;
            Vector3f at = new Vector3f(Mth.cos(a) * R * 1.25f, h + Mth.sin(age * .05f + s) * 1.2f, Mth.sin(a) * R * 1.25f);
            float sd = BossMesh.ramp(drawn, .5f + s * .05f, 1);
            if (sd > .01f) {
                figure(buffer, p, at, X, Z, 1.6f, sd, -spin * 3 + s, k * .7f, false);
            }
        }
        VertexConsumer c = BossMesh.light(buffer, LINE);
        // The impacts: a beam from the circle down to each, a flash where it strikes
        for (int i = 0; i < e.count(); i++) {
            float since = age - e.impactTime(i);
            if (since < -2 || since > 12) {
                continue;
            }
            Vec3 at = e.impactAt(i).subtract(e.position());
            Vector3f ground = new Vector3f((float) at.x, .1f, (float) at.z);
            Vector3f top = new Vector3f(ground.x * .6f, h, ground.z * .6f);
            float bk = since < 0 ? (since + 2) / 2 * .4f : 1 - since / 12;
            float w = since < 0 ? .05f : .18f * (1 - since / 12) + .05f;
            stroke(c, p, top, ground, X, w, glow(PALE, bk));
            stroke(c, p, top, ground, Z, w, glow(PALE, bk));
            if (since >= 0) {
                arc(c, p, ground, X, Z, .4f + 2 * since / 12, .12f, 0, Mth.TWO_PI, glow(GOLD, bk));
                glowAt(buffer, p, new Vector3f(ground).add(0, .5f, 0), 2.2f * bk, glow(PALE, bk));
            }
        }
        // The discharge: a column of light from the circle's heart to the ground, a wave out from its foot
        float ds = age - dt;
        if (e.discharge() > 0 && ds > -12 && ds < ArithmancyScene.INF_AFTER) {
            float build = ds < 0 ? (ds + 12) / 12 : 1;
            float fade = ds < 0 ? build * .5f : 1 - ds / ArithmancyScene.INF_AFTER;
            float w = (ds < 0 ? .3f * build : e.getSize() * .35f * (1 - ds / ArithmancyScene.INF_AFTER * .6f));
            Vector3f top = new Vector3f(0, h, 0), foot = new Vector3f(0, -.2f, 0);
            for (int s = 0; s < 3; s++) {
                float a = s * Mth.PI / 3;
                Vector3f n = new Vector3f(Mth.cos(a), 0, Mth.sin(a));
                stroke(c, p, top, foot, n, w, glow(PALE, fade));
                stroke(c, p, top, foot, n, w * 2.2f, glow(GOLD, fade * .5f));
            }
            if (ds >= 0) {
                float wave = Math.min(1, ds / 18f);
                arc(c, p, new Vector3f(0, .1f, 0), X, Z, e.getSize() * (.3f + 1.3f * wave), .4f * (1 - wave) + .1f, 0, Mth.TWO_PI, glow(PALE, 1 - wave));
                glowAt(buffer, p, new Vector3f(0, 1.5f, 0), e.getSize() * 3 * (1 - wave * .5f), glow(PALE, fade));
            }
            glowAt(buffer, p, sky, R * .8f * build, glow(GOLD, fade * .6f));
        }
    }
}
