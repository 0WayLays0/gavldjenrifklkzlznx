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
 * forms, tears and disperses in four stages. A knot of smoke round a cyan flame with its trail, bursting; two bursts
 * where a step is taken and where it comes out, a torn ribbon between; a ring of smoke bursting out over the ground,
 * a cyan flame at its heart; a cyclone of ribbons and wisps; a figure of smoke with cyan eyes, trailing wisps.
 */
public class SmokeSceneRenderer extends EntityRenderer<SmokeScene> {
    public static final ResourceLocation WISPS = ArcanesOublies.id("textures/entity/smoke/wisps.png");
    public static final ResourceLocation RIBBON = ArcanesOublies.id("textures/entity/smoke/ribbon.png");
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

    // ---------------------------------------------------------------- Wisp Shot

    private void shot(SmokeScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt, int seed) {
        VertexConsumer c = sheet(buffer);
        if (e.burst()) {
            float t = Math.min(.999f, e.sinceBurst(pt) / SmokeScene.SHOT_AFTER);
            burst(c, poseStack, view, new Vector3f(), SmokeScene.SHOT_BURST_R * .8f, 1.4f, 16, t, seed);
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
        for (int i = 1; i <= 7; i++) {
            Vector3f p = new Vector3f(f).mul(-i * .38f).add((BossMesh.hash(seed + i) - .5f) * .25f, (BossMesh.hash(seed + i * 3) - .5f) * .25f, 0);
            wisp(c, poseStack, view, p, (.7f - i * .05f) * appear, i * 1.3f + age * .1f, i, Math.min(.999f, i / 8f));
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
        burst(c, poseStack, view, new Vector3f(0, .3f, 0), 1.5f, 1.6f, 12, t, seed);
        burst(c, poseStack, view, new Vector3f(to).add(0, .3f, 0), 1.5f, 1.6f, 12, Math.max(0, t - .05f), seed + 99);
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
            ribbon(buffer, poseStack, view, pts, .5f * streak);
        }
    }

    // ---------------------------------------------------------------- Smoke Nova

    private void nova(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, int seed) {
        float t = Math.min(.999f, age / SmokeScene.NOVA_TIME);
        float out = 1 - (1 - t) * (1 - t);
        float r = SmokeScene.NOVA_R * out;
        VertexConsumer c = sheet(buffer);
        // The ring of smoke bursting out, low over the ground, two rows deep
        int n = 28;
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
        ribbon(buffer, poseStack, view, ring, .8f * (1 - t));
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
        for (int k = 0; k < 30; k++) {
            float h1 = BossMesh.hash(seed + k), h2 = BossMesh.hash(seed + k * 3);
            float t = (age * .025f + h1) % 1;
            float y = H * ((h2 + age * .01f) % 1);
            float a = age * (.12f + .05f * h1) + k * 2.4f;
            float rr = R * (.3f + .65f * (y / H)) * shown;
            wisp(c, poseStack, view, new Vector3f(Mth.cos(a) * rr, y, Mth.sin(a) * rr), (1 + .6f * h2) * shown, a, k, t);
        }
        // Its foot: a ring of smoke on the ground; its eye: a cyan flame, sparks and pink flecks
        for (int k = 0; k < 14; k++) {
            float a = k * Mth.TWO_PI / 14 - age * .08f;
            wisp(c, poseStack, view, new Vector3f(Mth.cos(a) * R, .4f, Mth.sin(a) * R), 1.4f * shown, a, k, (age * .03f + k * .07f) % 1);
        }
        sprite(c, poseStack, view, new Vector3f(0, 1.2f, 0), 2f * shown, 0, FLAME);
        for (int k = 0; k < 5; k++) {
            float a = age * .2f + k * 1.3f;
            sprite(c, poseStack, view, new Vector3f(Mth.cos(a) * R * .4f, 1 + k * .8f, Mth.sin(a) * R * .4f), .45f * shown, a, k % 2 == 0 ? FLECKS : SPARK);
        }
        ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, H * .4f, 0), R * .8f, VIOLET, .6f * shown);
        ElementFx.groundRing(poseStack, buffer, .05f, R * .6f, R * 1.05f, VIOLET, .4f * shown);
    }

    // ---------------------------------------------------------------- Dispersal Form

    private void form(SmokeScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt, int seed) {
        Entity body = e.caster();
        if (body == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float appear = BossMesh.ramp(age, 0, 6);
        float fade = 1 - BossMesh.ramp(age, e.getLife() - 6, e.getLife());
        float shown = appear * fade;
        VertexConsumer c = sheet(buffer);
        Vec3 at = body.getPosition(pt).subtract(e.getPosition(pt));
        poseStack.pushPose();
        poseStack.translate(at.x, at.y, at.z);
        // Its own eyes would be inside the smoke: in the first person only the scraps round it are drawn
        boolean own = body == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
        float h = body.getBbHeight();
        if (!own && shown > .01f) {
            // The body: wisps stacked up the height of the body, swaying, each forming and dispersing in its turn
            for (int k = 0; k < 7; k++) {
                float y = h * (.1f + .12f * k);
                float sway = .08f * Mth.sin(age * .2f + k);
                float t = (age * .04f + k * .37f) % 1;
                wisp(c, poseStack, view, new Vector3f(sway, y, -sway), (1.05f - .07f * k) * shown, k * 1.9f + age * .05f, k, t * .5f);
            }
            // The head, and its two cyan eyes, looking where the body looks
            Vector3f head = new Vector3f(0, h * .9f, 0);
            wisp(c, poseStack, view, head, .9f * shown, age * .03f, 0, 0);
            Vec3 look = body.getLookAngle();
            Vector3f side = new Vector3f((float) -look.z, 0, (float) look.x).normalize().mul(.13f);
            Vector3f front = new Vector3f((float) look.x, 0, (float) look.z).normalize().mul(.32f);
            for (int s = -1; s <= 1; s += 2) {
                sprite(c, poseStack, view, new Vector3f(head).add(front).add(new Vector3f(side).mul(s)).add(0, .02f, 0), .2f * shown, 0, SPARK);
            }
        }
        // Wisps trailing behind it as it goes, tearing away
        Vec3 v = body.getDeltaMovement();
        Vector3f back = new Vector3f((float) -v.x, 0, (float) -v.z);
        float speed = back.length();
        back = speed < .02f ? new Vector3f(0, 0, 0) : back.normalize();
        for (int i = 0; i < 6; i++) {
            float t = ((age * .06f + i / 6f) % 1);
            Vector3f p = new Vector3f(back).mul(.4f + t * 2.2f * Math.min(1, speed * 6)).add((BossMesh.hash(seed + i) - .5f) * .6f, h * (.2f + .5f
                    * BossMesh.hash(seed + i * 3)) + t * .6f, (BossMesh.hash(seed + i * 5) - .5f) * .6f);
            wisp(c, poseStack, view, p, .8f * shown, i * 2f + age * .1f, i, Math.min(.999f, .3f + t * .7f));
        }
        for (int k = 0; k < 3; k++) {
            float a = age * .15f + k * Mth.TWO_PI / 3;
            sprite(c, poseStack, view, new Vector3f(Mth.cos(a) * .7f, h * (.3f + .25f * k), Mth.sin(a) * .7f), .35f * shown, a, FLECKS);
        }
        if (!own) {
            ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, h * .5f, 0), h * .55f, VIOLET, .5f * shown);
        }
        // Coming and going: a burst of smoke
        float start = age / 10f, stop = (age - (e.getLife() - 10)) / 10f;
        if (start < 1) {
            burst(c, poseStack, view, new Vector3f(0, .2f, 0), 1.4f, 1f, 10, Math.max(0, start), seed + 7);
        }
        if (stop > 0 && stop < 1) {
            burst(c, poseStack, view, new Vector3f(0, .2f, 0), 1.4f, 1f, 10, stop, seed + 11);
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
