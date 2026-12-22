package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.ritual.RitualMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.entity.smoke.SmokeScene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import static com.waylays.arcanes.client.render.ElementFx.FULL;

/**
 * Dispersement's spells, drawn: smoke as in a painting, solid and hard-edged (never a see-through veil, which hid the
 * spells), night-blue outlines, royal blue, cyan where it is hottest, flecks of pink, a violet glow round it. Each wisp
 * forms, tears and disperses in four stages, and each spell rolls clouds of blue smoke round it. A knot of smoke round a cyan flame with its trail, bursting; two bursts
 * where a step is taken and where it comes out, a torn ribbon between; a ring of smoke bursting out over the ground,
 * a cyan flame at its heart; a cyclone of ribbons and wisps; a great mist round the one who has become smoke, lost in
 * it.
 */
public class SmokeSceneRenderer extends EntityRenderer<SmokeScene> {
    public static final ResourceLocation WISPS = ArcanesOublies.id("textures/entity/smoke/wisps.png");
    public static final ResourceLocation RIBBON = ArcanesOublies.id("textures/entity/smoke/ribbon.png");
    /** Dispersal Form's great mist: four billows in four stages (whole, holed, in shreds, gone), one a row. */
    public static final ResourceLocation MIST = ArcanesOublies.id("textures/entity/smoke/mist.png");
    private static final int VIOLET = 0x7846DC, CYAN = 0x58E8FF, PINK = 0xF4A2EC;
    /** Cells of the sheet: the cyan flame, the pink flecks, a shard, a spark. */
    private static final int FLAME = 12, FLECKS = 13, SHARD = 14, SPARK = 15;

    public SmokeSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SmokeScene e, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource out, int packedLight) {
        SceneBuffers buffer = SceneBuffers.begin();
        poseStack.pushPose();
        poseStack.translate(0, ElementFx.floorLift(e), 0);
        float age = e.tickCount + partialTicks;
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, e, partialTicks);
        int seed = e.getId() * 61;
        switch (e.getKind()) {
            case SHOT -> shot(e, poseStack, buffer, view, age, partialTicks, seed);
            case STEP -> step(e, poseStack, buffer, view, partialTicks, seed);
            case NOVA -> nova(poseStack, buffer, view, age, seed);
            case CYCLONE -> cyclone(e, poseStack, buffer, view, age, seed);
            case FORM -> form(e, poseStack, buffer, view, age, partialTicks, seed);
        }
        buffer.flush(out);
        poseStack.popPose();
        super.render(e, entityYaw, partialTicks, poseStack, out, packedLight);
    }

    private static VertexConsumer sheet(MultiBufferSource buffer) {
        return buffer.getBuffer(RenderType.entityCutoutNoCull(WISPS));
    }

    /** One wisp (row 0 to 2) at {@code at}, {@code t} (0 to 1) through its life: whole, then torn, shredded, nearly gone. */
    private static void wisp(VertexConsumer c, PoseStack poseStack, WaterMesh.View view, Vector3f at, float size, float spin, int row, float t) {
        if (t < 0 || t >= 1 || size <= .01f) {
            return;
        }
        int stage = Math.min(3, (int) (t * 4));
        RitualMesh.billboard(c, poseStack, view, at, size, spin, (row % 3) * 4 + stage, 0xFFFFFFFF, FULL);
    }

    private static void sprite(VertexConsumer c, PoseStack poseStack, WaterMesh.View view, Vector3f at, float size, float spin, int cell) {
        if (size > .01f) {
            RitualMesh.billboard(c, poseStack, view, at, size, spin, cell, 0xFFFFFFFF, FULL);
        }
    }

    /** A torn ribbon of smoke through {@code pts}, turned to the eye. */
    private static void ribbon(MultiBufferSource buffer, PoseStack poseStack, WaterMesh.View view, Vector3f[] pts, float width) {
        if (pts.length < 2 || width <= .01f) {
            return;
        }
        int[] col = new int[pts.length];
        java.util.Arrays.fill(col, 0xFFFFFFFF);
        RitualMesh.thread(buffer.getBuffer(RenderType.entityCutoutNoCull(RIBBON)), poseStack.last(), view.eye(), pts, width, col, FULL);
    }

    /** A burst of smoke at {@code at}, {@code t} (0 to 1) through it: wisps thrown out and up, tearing as they go. */
    private static void burst(VertexConsumer c, PoseStack poseStack, WaterMesh.View view, Vector3f at, float reach, float size, int count, float t, int seed) {
        float out = 1 - (1 - t) * (1 - t);
        for (int k = 0; k < count; k++) {
            float a = k * Mth.TWO_PI / count + BossMesh.hash(seed + k) * .6f;
            float up = BossMesh.hash(seed + k * 3);
            float lag = .15f * BossMesh.hash(seed + k * 5);
            float tt = Mth.clamp((t - lag) / (1 - lag), 0, .999f);
            Vector3f p = new Vector3f(Mth.cos(a) * reach * out, (.2f + up * 1.2f) * out * size * 1.5f, Mth.sin(a) * reach * out).add(at);
            wisp(c, poseStack, view, p, size * (.8f + .6f * tt), a + t * 2, k, tt);
        }
    }

    /**
     * A cloud of blue smoke round {@code at}: {@code count} billows of the mist sheet within {@code reach}, rising
     * {@code rise} and each tearing apart in its own time (the more smoke asked for, the thicker).
     */
    private static void cloud(MultiBufferSource buffer, PoseStack poseStack, WaterMesh.View view, Vector3f at, float reach, float rise, float size, int count,
                              float age, float shown, int seed) {
        if (shown <= .01f) {
            return;
        }
        VertexConsumer mist = buffer.getBuffer(RenderType.entityCutoutNoCull(MIST));
        for (int k = 0; k < count; k++) {
            float h1 = BossMesh.hash(seed + k * 7), h2 = BossMesh.hash(seed + k * 11), h3 = BossMesh.hash(seed + k * 17);
            float t = RenderHelper.rem(age * (.018f + .012f * h3) + h1, 1);
            float a = h2 * Mth.TWO_PI + age * .01f * (k % 2 == 0 ? 1 : -1);
            float d = reach * Mth.sqrt(h1) * (.7f + .3f * t);
            Vector3f p = new Vector3f(Mth.cos(a) * d, .2f + rise * t + .3f * h3, Mth.sin(a) * d).add(at);
            billow(mist, poseStack, view, p, size * (.7f + .5f * h3) * (.8f + .4f * t) * shown, .3f * (h2 - .5f) + age * .004f, k, t);
        }
    }

    // ---------------------------------------------------------------- Wisp Shot

    private void shot(SmokeScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt, int seed) {
        VertexConsumer c = sheet(buffer);
        if (e.burst()) {
            float t = Math.min(.999f, e.sinceBurst(pt) / SmokeScene.SHOT_AFTER);
            burst(c, poseStack, view, new Vector3f(), SmokeScene.SHOT_BURST_R * .8f, 1.4f, 26, t, seed);
            cloud(buffer, poseStack, view, new Vector3f(), SmokeScene.SHOT_BURST_R * .7f, 1.4f, 1.6f, 10, e.sinceBurst(pt) * 3, 1 - t * t, seed + 5);
            for (int k = 0; k < 4; k++) {
                float a = k * Mth.HALF_PI + .4f;
                sprite(c, poseStack, view, new Vector3f(Mth.cos(a) * 1.2f * t, .3f + t, Mth.sin(a) * 1.2f * t), .5f * (1 - t), a, FLECKS);
            }
            ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, .3f, 0), 1.6f * (1 - t * .5f), VIOLET, 1 - t);
            return;
        }
        Vector3f f = ElementFx.v(e.aim());
        float appear = Math.min(1, age / 2f);
        // A knot of wisps turning round a cyan flame
        for (int k = 0; k < 4; k++) {
            float a = age * .5f + k * Mth.HALF_PI;
            Vector3f p = new Vector3f(Mth.cos(a) * .18f, Mth.sin(a * 1.3f) * .15f, Mth.sin(a) * .18f);
            wisp(c, poseStack, view, p, .75f * appear, a, k, 0);
        }
        sprite(c, poseStack, view, new Vector3f(0, .05f, 0), .55f * appear, 0, FLAME);
        sprite(c, poseStack, view, new Vector3f(), .4f * appear, age * .3f, SPARK);
        // Its trail: wisps left behind, tearing apart as they fall back
        for (int i = 1; i <= 14; i++) {
            Vector3f p = new Vector3f(f).mul(-i * .3f).add((BossMesh.hash(seed + i) - .5f) * .35f, (BossMesh.hash(seed + i * 3) - .5f) * .35f, 0);
            wisp(c, poseStack, view, p, (.8f - i * .035f) * appear, i * 1.3f + age * .1f, i, Math.min(.999f, i / 15f));
        }
        // And a thick blue smoke rolling off it
        VertexConsumer mist = buffer.getBuffer(RenderType.entityCutoutNoCull(MIST));
        for (int i = 1; i <= 6; i++) {
            Vector3f p = new Vector3f(f).mul(-i * .55f).add(0, .1f * i * BossMesh.hash(seed + i * 5), 0);
            billow(mist, poseStack, view, p, (.9f + i * .12f) * appear, i + age * .05f, i, Math.min(.999f, i / 7f));
        }
        ElementFx.bloom(poseStack, buffer, view, new Vector3f(), .6f, VIOLET, .7f * appear);
    }

    // ---------------------------------------------------------------- Smoke Step

    private void step(SmokeScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float pt, int seed) {
        if (!e.burst()) {
            return;
        }
        float t = Math.min(.999f, e.sinceBurst(pt) / SmokeScene.STEP_AFTER);
        Vector3f to = ElementFx.v(e.end());
        VertexConsumer c = sheet(buffer);
        burst(c, poseStack, view, new Vector3f(0, .3f, 0), 1.7f, 1.7f, 20, t, seed);
        burst(c, poseStack, view, new Vector3f(to).add(0, .3f, 0), 1.7f, 1.7f, 20, Math.max(0, t - .05f), seed + 99);
        float lingering = 1 - BossMesh.ramp(t, .5f, .999f);
        cloud(buffer, poseStack, view, new Vector3f(), 1.6f, 1.8f, 1.8f, 9, e.sinceBurst(pt) * 2, lingering, seed + 3);
        cloud(buffer, poseStack, view, to, 1.6f, 1.8f, 1.8f, 9, e.sinceBurst(pt) * 2, lingering, seed + 31);
        for (Vector3f at : new Vector3f[]{new Vector3f(), to}) {
            sprite(c, poseStack, view, new Vector3f(at).add(0, .5f, 0), 1.2f * (1 - t), 0, FLAME);
            ElementFx.bloom(poseStack, buffer, view, new Vector3f(at).add(0, .8f, 0), 1.3f, VIOLET, 1 - t);
        }
        // The way taken: a torn ribbon of smoke, quickly gone
        float streak = 1 - BossMesh.ramp(t, .1f, .5f);
        if (streak > .01f && to.lengthSquared() > .25f) {
            Vector3f lift = new Vector3f(0, 1, 0);
            Vector3f[] pts = new Vector3f[8];
            for (int i = 0; i < pts.length; i++) {
                float k = (float) i / (pts.length - 1);
                pts[i] = new Vector3f(to).mul(k).add(lift).add(0, .3f * Mth.sin(k * Mth.PI * 2 + seed), 0);
            }
            ribbon(buffer, poseStack, view, pts, .8f * streak);
            VertexConsumer mist = buffer.getBuffer(RenderType.entityCutoutNoCull(MIST));
            for (int i = 1; i < pts.length - 1; i++) {
                billow(mist, poseStack, view, pts[i], 1.3f * streak, i * 1.7f, i, Math.min(.999f, t * 1.5f + i * .03f));
            }
        }
    }

    // ---------------------------------------------------------------- Smoke Nova

    private void nova(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, int seed) {
        float t = Math.min(.999f, age / SmokeScene.NOVA_TIME);
        float out = 1 - (1 - t) * (1 - t);
        float r = SmokeScene.NOVA_R * out;
        VertexConsumer c = sheet(buffer);
        // The ring of smoke bursting out, low over the ground, two rows deep
        int n = 40;
        for (int k = 0; k < n; k++) {
            float a = k * Mth.TWO_PI / n + BossMesh.hash(seed + k) * .2f;
            for (int row = 0; row < 2; row++) {
                float rr = r * (row == 0 ? 1 : .8f);
                float lag = row * .12f;
                float tt = Mth.clamp((t - lag) / (1 - lag), 0, .999f);
                Vector3f p = new Vector3f(Mth.cos(a) * rr, .45f + row * .7f + .3f * BossMesh.hash(seed + k * 7), Mth.sin(a) * rr);
                wisp(c, poseStack, view, p, 2.1f - row * .5f, a + k, k + row, tt);
            }
        }
        // The swirl it leaves on the ground
        Vector3f[] ring = new Vector3f[25];
        for (int i = 0; i < ring.length; i++) {
            float a = i * Mth.TWO_PI / (ring.length - 1) + age * .05f;
            ring[i] = new Vector3f(Mth.cos(a) * r * .9f, .15f, Mth.sin(a) * r * .9f);
        }
        ribbon(buffer, poseStack, view, ring, 1.1f * (1 - t));
        // Blue smoke left heaped where it passed, rising
        cloud(buffer, poseStack, view, new Vector3f(), r * .95f, 2.2f, 2.4f, 24, age * 1.5f, 1 - t * t, seed + 13);
        // At its heart, a cyan flame and pink flecks thrown up
        sprite(c, poseStack, view, new Vector3f(0, 1, 0), 2.2f * (1 - t * .7f), 0, FLAME);
        for (int k = 0; k < 6; k++) {
            float a = k * Mth.TWO_PI / 6;
            sprite(c, poseStack, view, new Vector3f(Mth.cos(a) * r * .5f, .8f + 1.5f * t, Mth.sin(a) * r * .5f), .5f * (1 - t), a, FLECKS);
        }
        ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, 1, 0), 2.5f, VIOLET, 1 - t);
    }

    // ---------------------------------------------------------------- Smoke Cyclone

    private void cyclone(SmokeScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, int seed) {
        float R = SmokeScene.CYCLONE_R, H = SmokeScene.CYCLONE_HEIGHT;
        float appear = BossMesh.ramp(age, 0, 15);
        float fade = 1 - BossMesh.ramp(age, e.getLife() - 15, e.getLife());
        float shown = appear * fade;
        if (shown <= .01f) {
            return;
        }
        VertexConsumer c = sheet(buffer);
        // Ribbons spiralling up a funnel, wider at the top
        for (int k = 0; k < 4; k++) {
            Vector3f[] helix = new Vector3f[18];
            for (int i = 0; i < helix.length; i++) {
                float t = (float) i / (helix.length - 1);
                float a = age * .16f + k * Mth.HALF_PI + t * 6;
                float rr = R * (.25f + .7f * t) * shown;
                helix[i] = new Vector3f(Mth.cos(a) * rr, t * H, Mth.sin(a) * rr);
            }
            ribbon(buffer, poseStack, view, helix, .55f * shown);
        }
        // Wisps carried round it, forming, tearing and dispersing, each in its own time
        for (int k = 0; k < 48; k++) {
            float h1 = BossMesh.hash(seed + k), h2 = BossMesh.hash(seed + k * 3);
            float t = RenderHelper.rem(age * .025f + h1, 1);
            float y = H * (RenderHelper.rem(h2 + age * .01f, 1));
            float a = age * (.12f + .05f * h1) + k * 2.4f;
            float rr = R * (.3f + .65f * (y / H)) * shown;
            wisp(c, poseStack, view, new Vector3f(Mth.cos(a) * rr, y, Mth.sin(a) * rr), (1 + .6f * h2) * shown, a, k, t);
        }
        // Its foot: a ring of smoke on the ground; its eye: a cyan flame, sparks and pink flecks
        for (int k = 0; k < 22; k++) {
            float a = k * Mth.TWO_PI / 22 - age * .08f;
            wisp(c, poseStack, view, new Vector3f(Mth.cos(a) * R, .4f, Mth.sin(a) * R), 1.6f * shown, a, k, RenderHelper.rem(age * .03f + k * .07f, 1));
        }
        // Blue smoke churned up round its foot and thrown off it
        cloud(buffer, poseStack, view, new Vector3f(), R * 1.1f, H * .5f, 2.4f, 26, age, shown, seed + 17);
        sprite(c, poseStack, view, new Vector3f(0, 1.2f, 0), 2f * shown, 0, FLAME);
        for (int k = 0; k < 5; k++) {
            float a = age * .2f + k * 1.3f;
            sprite(c, poseStack, view, new Vector3f(Mth.cos(a) * R * .4f, 1 + k * .8f, Mth.sin(a) * R * .4f), .45f * shown, a, k % 2 == 0 ? FLECKS : SPARK);
        }
        ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, H * .4f, 0), R * .8f, VIOLET, .6f * shown);
        ElementFx.groundRing(poseStack, buffer, .05f, R * .6f, R * 1.05f, VIOLET, .4f * shown);
    }

    // ---------------------------------------------------------------- Dispersal Form

    /** The great mist's billows, how far it reaches round the caster and how high it heaps up over them. */
    private static final int BILLOWS = 96;
    private static final float MIST_R = 4.6f, MIST_HEIGHT = 2.8f;

    /** Whether a billow {@code size} across at {@code p} would hide the caster (at the origin) from a camera at {@code cam}. */
    private static boolean nearSight(Vector3f p, Vector3f cam, float size) {
        Vector3f to = new Vector3f(0, 1, 0).sub(cam);
        float len2 = to.lengthSquared();
        if (len2 < 1.0E-4f) {
            return false;
        }
        float t = Mth.clamp(new Vector3f(p).sub(cam).dot(to) / len2, 0, 1.15f);
        Vector3f closest = new Vector3f(to).mul(t).add(cam);
        float keep = 1.2f + size * .45f;
        return closest.distanceSquared(p) < keep * keep;
    }

    /** One billow of the mist sheet (kind 0 to 3), {@code t} (0 to 1) through its life: whole, holed, in shreds, gone. */
    private static void billow(VertexConsumer c, PoseStack poseStack, WaterMesh.View view, Vector3f at, float size, float spin, int kind, float t) {
        if (t < 0 || t >= 1 || size <= .01f) {
            return;
        }
        int stage = Math.min(3, (int) (t * 4));
        RitualMesh.billboard(c, poseStack, view, at, size, spin, (kind & 3) * 4 + stage, 0xFFFFFFFF, FULL);
    }

    /**
     * A great mist rolls out round the caster and goes with them, the caster lost in it (their body is not drawn, see
     * SmokeFormClient): billows heaped into a dome, churning, those at its rim tearing away and drifting off; a few
     * wisps left behind it as it goes, pink flecks and sparks deep in it, a violet glow at its heart. It rolls out in a
     * burst and, at the end, disperses in another. Seen through the caster's own eyes only its foot is drawn, low
     * billows round their knees, so that they still see out of it.
     */
    private void form(SmokeScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt, int seed) {
        Entity body = e.caster();
        if (body == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float life = e.getLife();
        float rolled = BossMesh.ramp(age, 0, 16);
        rolled = 1 - (1 - rolled) * (1 - rolled);
        float going = BossMesh.ramp(age, life - 18, life);
        float shown = rolled * (1 - going);
        float reach = MIST_R * (.3f + .7f * rolled) * (1 + .3f * going);
        Vec3 at = body.getPosition(pt).subtract(e.getPosition(pt));
        poseStack.pushPose();
        poseStack.translate(at.x, at.y, at.z);
        boolean own = body == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
        // A camera inside the mist is not pressed against a billow: those close to it are left out (wider round the
        // caster's own camera, from behind or in front, so that they still see their way)
        Vector3f cam = new Vector3f(view.eye()).sub((float) at.x, (float) at.y, (float) at.z);
        float clear = body == mc.getCameraEntity() ? 2.6f : 1.6f;
        VertexConsumer mist = buffer.getBuffer(RenderType.entityCutoutNoCull(MIST));
        for (int k = 0; k < BILLOWS; k++) {
            float h1 = BossMesh.hash(seed + k * 7), h2 = BossMesh.hash(seed + k * 13), h3 = BossMesh.hash(seed + k * 19);
            // Over the ground by the golden angle, turning slowly one way or the other; the outer ones lower: a dome
            float r = (float) Math.sqrt((k + .5f) / BILLOWS);
            float a = k * 2.39996f + age * (.004f + .006f * h1) * (k % 2 == 0 ? 1 : -1);
            boolean rim = r > .82f;
            // The rim's billows tear away as they drift off, then roll in again; the rest only churn
            float t = rim ? RenderHelper.rem(age * (.012f + .008f * h3) + h2, 1) : (RenderHelper.rem(age * .008f + h3, 1)) * .5f;
            t = Math.max(t, going * .999f);
            float drift = rim ? t * .9f : 0;
            float dome = 1 - r * r;
            float y = .4f + MIST_HEIGHT * dome * (.25f + .75f * h2) + .1f * Mth.sin(age * .05f + k);
            float size = (rim ? 2.1f : 2.7f) * (.85f + .3f * h1) * (.4f + .6f * rolled);
            float d = (r + drift / MIST_R) * reach;
            Vector3f p = new Vector3f(Mth.cos(a) * d, y, Mth.sin(a) * d);
            if (own) {
                // From within: only low and smaller, kept off the eyes, so that the caster sees out
                if (d < 1.2f) {
                    continue;
                }
                p.y = .25f + .3f * h2;
                size *= .45f;
            } else if (p.distanceSquared(cam) < clear * clear || (body == mc.getCameraEntity() && nearSight(p, cam, size))) {
                // Seen from behind the caster (third person), the billows between the camera and them are left out
                // too: a clear way through the mist to their own place in it
                continue;
            }
            billow(mist, poseStack, view, p, size, .2f * (h1 - .5f) + .05f * Mth.sin(age * .03f + k), k, t);
        }
        VertexConsumer c = sheet(buffer);
        // Wisps left behind it as it goes, tearing away
        Vec3 v = body.getDeltaMovement();
        Vector3f back = new Vector3f((float) -v.x, 0, (float) -v.z);
        float speed = back.length();
        if (speed > .02f && shown > .01f) {
            back.normalize();
            for (int i = 0; i < 14; i++) {
                float t = RenderHelper.rem(age * .05f + i / 14f, 1);
                Vector3f p = new Vector3f(back).mul(reach * .8f + t * 3f * Math.min(1, speed * 6))
                        .add((BossMesh.hash(seed + i) - .5f) * reach, .4f + .8f * BossMesh.hash(seed + i * 3) + t * .5f, (BossMesh.hash(seed + i * 5) - .5f) * reach);
                if (!own || p.y < 1) {
                    wisp(c, poseStack, view, p, 1.4f * shown, i * 2f + age * .1f, i, Math.min(.999f, .3f + t * .7f));
                }
            }
        }
        if (!own && shown > .01f) {
            // Deep in it: pink flecks and sparks, glimpsed through the billows, and a violet glow
            for (int k = 0; k < 6; k++) {
                float a = age * (.05f + .02f * k) + k * Mth.TWO_PI / 6;
                float rr = reach * (.35f + .4f * BossMesh.hash(seed + k * 23));
                sprite(c, poseStack, view, new Vector3f(Mth.cos(a) * rr, .8f + .6f * (k % 3), Mth.sin(a) * rr), .45f * shown, a, k % 2 == 0 ? FLECKS : SPARK);
            }
            ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, MIST_HEIGHT * .45f, 0), reach * .7f, VIOLET, .3f * shown);
        }
        // Rolling out, and dispersing: a burst of smoke the size of the mist
        float start = age / 12f, stop = (age - (life - 12)) / 12f;
        if (start < 1) {
            burst(c, poseStack, view, new Vector3f(0, .3f, 0), MIST_R, 1.8f, 16, Math.max(0, start), seed + 7);
        }
        if (stop > 0 && stop < 1) {
            burst(c, poseStack, view, new Vector3f(0, .3f, 0), MIST_R * 1.2f, 1.8f, 16, stop, seed + 11);
        }
        poseStack.popPose();
    }

    @Override
    public boolean shouldRender(SmokeScene e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(SmokeScene e) {
        return WISPS;
    }

    @SuppressWarnings("unused")
    private static int light(Entity e) {
        return ElementFx.light(e, 15);
    }
}
