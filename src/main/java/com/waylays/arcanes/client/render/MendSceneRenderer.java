package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.ritual.RitualMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.entity.mend.MendScene;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Mending Magic on its ally: soft green and gold light, rose for what blooms. Everything eases in and out (nothing
 * pops), and follows the ally and the caster as they are drawn this frame (smoothly, between the game's ticks).
 * <ul>
 * <li>At each healing: a circle of healing lit on the ground under them, rings of light rising round them, a column of
 * light, petals of light drifting up in spirals.</li>
 * <li>Lifethread: a braid of two strands of light from the caster's hand to them, motes of light running along it.</li>
 * <li>Echoing healing: the circle under them, breathing between the echoes.</li>
 * <li>Mending bud: a bud of rose light over their head, leaves turning round it; when it blooms, petals flung out.</li>
 * <li>Guardian wisp: a wisp circling them, a smooth trail behind it.</li>
 * <li>Cocoon: a shell of turning bands of light; Second life: a halo of gold over their head, then a burst of gold.</li>
 * </ul>
 * The rings are drawn with a band of light the same all round them (a round glow stretched round a ring had lit it on
 * one side only).
 */
public class MendSceneRenderer extends EntityRenderer<MendScene> {
    static final int MINT = 0x7CFFB0, GOLD = 0xFFD678, GOLD_LIGHT = 0xFFF4C8, ROSE = 0xFF7896, WHITE = 0xFFFFFF, EMERALD = 0x38D890;
    private static final ResourceLocation BAND = tex("band"), SIGIL = tex("sigil"), PETAL = tex("petal");
    private static final int LIGHT = LightTexture.FULL_BRIGHT;

    public MendSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    private static ResourceLocation tex(String name) {
        return ArcanesOublies.id("textures/entity/mend/" + name + ".png");
    }

    @Override
    public void render(MendScene e, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource out, int packedLight) {
        SceneBuffers buffer = SceneBuffers.begin();
        float age = e.tickCount + partialTicks;
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, e, partialTicks);
        int seed = e.getId() * 31;
        Entity ally = e.ally();
        // Where the ally is drawn this frame, from the scene (it is glued to them, but this keeps the two exactly together)
        Vector3f at = ally == null ? new Vector3f() : rel(e, ally, partialTicks);
        float h = ally != null ? ally.getBbHeight() : 1.8f;
        float w = ally != null ? Math.max(.4f, ally.getBbWidth()) : .6f;
        float since = e.sinceFlash(partialTicks);
        int life = e.getLife();
        float in = ease(Math.min(1, age / 6f));
        float fade = in * (1 - BossMesh.ramp(age, life - 10, life));
        // A flash at each healing
        if (since >= 0 && since < 24) {
            healing(poseStack, buffer, view, at, w, h, since / 24f, seed + (int) (age - since));
        }
        switch (e.getKind()) {
            case PULSE -> {
                float t = Math.min(1, age / 28f);
                healing(poseStack, buffer, view, at, w * 1.2f, h, t, seed);
                column(poseStack, buffer, view, at, w * 1.3f, h * 1.8f, GOLD_LIGHT, (1 - t) * .7f);
            }
            case THREAD -> thread(e, poseStack, buffer, view, at, h, age, partialTicks, fade);
            case ECHO -> sigil(poseStack, buffer, at, w * 3.2f, age * .01f, MINT, (.35f + .15f * Mth.sin(age * .12f)) * fade);
            case BUD -> bud(e, poseStack, buffer, view, at, h, age, since, fade, seed);
            case WISP -> wisp(poseStack, buffer, view, at, w, h, age, fade);
            case COCOON -> cocoon(poseStack, buffer, at, w, h, age, fade);
            case SECOND -> second(e, poseStack, buffer, view, at, h, age, since, fade);
        }
        buffer.flush(out);
        super.render(e, entityYaw, partialTicks, poseStack, out, packedLight);
    }

    // ---------------------------------------------------------------- the pieces

    /** Smooth in and out (0 to 1). */
    private static float ease(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static Vector3f rel(Entity e, Entity other, float pt) {
        Vec3 d = other.getPosition(pt).subtract(e.getPosition(pt));
        return new Vector3f((float) d.x, (float) d.y, (float) d.z);
    }

    private static void glow(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f at, float size, int rgb, float k) {
        if (k > .01f) {
            RitualMesh.billboard(BossMesh.light(buffer, BossMesh.GLOW), poseStack, view, at, size, 0, -1, BossMesh.glow(rgb, k), LIGHT);
        }
    }

    /** A flat ring of light round {@code centre}, from {@code r0} to {@code r1}, lit the same all round. */
    private static void ring(PoseStack poseStack, MultiBufferSource buffer, Vector3f centre, float r0, float r1, int rgb, float k) {
        if (k > .01f && r1 > .01f) {
            int c = BossMesh.glow(rgb, k);
            BossMesh.annulus(BossMesh.light(buffer, BAND), poseStack.last(), centre, new Vector3f(1, 0, 0), new Vector3f(0, 0, -1), Math.max(0, r0), r1, 48, 1, 0,
                    0, c, c, LIGHT, true);
        }
    }

    /** The circle of healing lying on the ground at {@code at}, {@code size} across. */
    private static void sigil(PoseStack poseStack, MultiBufferSource buffer, Vector3f at, float size, float spin, int rgb, float k) {
        if (k > .01f) {
            BossMesh.pool(BossMesh.light(buffer, SIGIL), poseStack.last(), at.x, at.y + .03f, at.z, size, spin, BossMesh.glow(rgb, k), LIGHT);
        }
    }

    /** A soft column of light from the ground at {@code at}, {@code r} wide and {@code high} high. */
    private static void column(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f at, float r, float high, int rgb, float k) {
        if (k > .01f) {
            RitualMesh.shaft(BossMesh.light(buffer, BossMesh.BEAM), poseStack.last(), view.eye(), at, new Vector3f(at).add(0, high, 0), r * 2,
                    BossMesh.glow(rgb, k), LIGHT);
        }
    }

    /** Petals of light drifting up round {@code at} in spirals, each fading in and out over its own time. */
    private static void petals(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f at, float r, float high, int count, float time,
                               float k, int seed) {
        if (k <= .01f) {
            return;
        }
        VertexConsumer c = BossMesh.light(buffer, PETAL);
        for (int i = 0; i < count; i++) {
            float t = RenderHelper.rem(time * (.012f + .008f * BossMesh.hash(seed + i)) + BossMesh.hash(seed + i * 7), 1);
            float a = BossMesh.hash(seed + i * 3) * Mth.TWO_PI + t * 3;
            float d = r * (.4f + .6f * BossMesh.hash(seed + i * 5));
            Vector3f p = new Vector3f(Mth.cos(a) * d, t * high, Mth.sin(a) * d).add(at);
            float show = Mth.sin(t * Mth.PI) * k;
            int rgb = i % 4 == 0 ? GOLD_LIGHT : i % 4 == 1 ? ROSE : MINT;
            RitualMesh.billboard(c, poseStack, view, p, .22f + .12f * BossMesh.hash(seed + i * 11), a + t * 4, -1, BossMesh.glow(rgb, .9f * show), LIGHT);
        }
    }

    /** A healing, {@code t} (0 to 1) through it: the circle lit under them, rings rising, a column, petals going up. */
    private static void healing(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f at, float w, float h, float t, int seed) {
        float bell = Mth.sin(Mth.PI * Mth.clamp(t, 0, 1));
        float out = 1 - (1 - t) * (1 - t);
        sigil(poseStack, buffer, at, w * (2.6f + 1.2f * out), t * .8f, MINT, .85f * bell);
        sigil(poseStack, buffer, at, w * (1.6f + .8f * out), -t * 1.2f, GOLD, .5f * bell);
        for (int k = 0; k < 3; k++) {
            float y = ease(Mth.clamp(t * 1.3f - k * .15f, 0, 1)) * h * 1.15f;
            float r = w * (.95f - .12f * k);
            ring(poseStack, buffer, new Vector3f(at).add(0, y, 0), r * .82f, r * 1.12f, k == 1 ? GOLD_LIGHT : MINT, (1 - t) * .9f);
        }
        column(poseStack, buffer, view, at, w * .9f, h * 1.5f, MINT, .45f * bell);
        glow(poseStack, buffer, view, new Vector3f(at).add(0, h * .55f, 0), 2.4f + 1.2f * out, MINT, .55f * bell);
        petals(poseStack, buffer, view, at, w * 1.4f, h * 1.6f, 16, t * 60 + seed, bell, seed);
    }

    // ---------------------------------------------------------------- the kinds

    private void thread(MendScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f at, float h, float age, float pt, float fade) {
        Entity from = e.source();
        Vector3f b = new Vector3f(at).add(0, h * .6f, 0);
        if (from != null && !e.isDone()) {
            // From the caster's hand as drawn this frame: the thread no longer lags behind those who move
            Vector3f a = rel(e, from, pt).add(0, from.getBbHeight() * .62f, 0);
            Vector3f dir = new Vector3f(b).sub(a);
            float len = dir.length();
            if (len > .05f) {
                dir.div(len);
                Vector3f s1 = BossMesh.across(dir);
                Vector3f s2 = new Vector3f(dir).cross(s1).normalize();
                int n = Math.max(12, (int) (len * 3));
                for (int strand = 0; strand < 2; strand++) {
                    Vector3f[] pts = new Vector3f[n + 1];
                    int[] cols = new int[n + 1];
                    for (int i = 0; i <= n; i++) {
                        float t = (float) i / n;
                        float sag = Mth.sin(t * Mth.PI);
                        float twist = t * len * 2.2f - age * .25f + strand * Mth.PI;
                        float r = .12f * sag;
                        pts[i] = new Vector3f(a).lerp(b, t).add(new Vector3f(s1).mul(Mth.cos(twist) * r)).add(new Vector3f(s2).mul(Mth.sin(twist) * r))
                                .add(0, .3f * sag, 0);
                        cols[i] = BossMesh.glow(strand == 0 ? GOLD_LIGHT : MINT, (.55f + .35f * sag) * fade);
                    }
                    RitualMesh.thread(BossMesh.light(buffer, BossMesh.BEAM), poseStack.last(), view.eye(), pts, .1f, cols, LIGHT);
                }
                // Motes of light running along it to the ally
                VertexConsumer c = BossMesh.light(buffer, BossMesh.MOTE);
                for (int k = 0; k < 6; k++) {
                    float t = RenderHelper.rem(age * .03f + k / 6f, 1);
                    Vector3f p = new Vector3f(a).lerp(b, t).add(0, .3f * Mth.sin(t * Mth.PI), 0);
                    RitualMesh.billboard(c, poseStack, view, p, .3f, 0, -1, BossMesh.glow(k % 2 == 0 ? GOLD_LIGHT : MINT, Mth.sin(t * Mth.PI) * fade), LIGHT);
                }
                glow(poseStack, buffer, view, a, .9f, GOLD, .6f * fade);
            }
        }
        glow(poseStack, buffer, view, b, 1.6f, MINT, .4f * fade);
        sigil(poseStack, buffer, at, 1.8f, age * .015f, MINT, .3f * fade);
    }

    private void bud(MendScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f at, float h, float age, float since, float fade,
                     int seed) {
        Vector3f top = new Vector3f(at).add(0, h + .45f + .08f * Mth.sin(age * .1f), 0);
        if (!e.isDone()) {
            float pulse = .8f + .2f * Mth.sin(age * .15f);
            BossMesh.sphere(BossMesh.light(buffer, BossMesh.GLOW), poseStack.last(), top, .14f * pulse, 6, 10, 0, 0, 1, BossMesh.glow(ROSE, .8f * fade), LIGHT);
            VertexConsumer c = BossMesh.light(buffer, PETAL);
            for (int k = 0; k < 4; k++) {
                float a = k * Mth.HALF_PI + age * .03f;
                Vector3f leaf = new Vector3f(top).add(Mth.cos(a) * .2f, -.1f, Mth.sin(a) * .2f);
                RitualMesh.billboard(c, poseStack, view, leaf, .3f, a, -1, BossMesh.glow(EMERALD, .8f * fade), LIGHT);
            }
            glow(poseStack, buffer, view, top, .9f, ROSE, .45f * pulse * fade);
        } else {
            // The bloom: petals of light flung out and floating down, turning
            float t = Math.min(1, since / 24f);
            float out = 1 - (1 - t) * (1 - t);
            VertexConsumer c = BossMesh.light(buffer, PETAL);
            for (int k = 0; k < 12; k++) {
                float a = k * Mth.TWO_PI / 12 + BossMesh.hash(seed + k) * .3f;
                Vector3f p = new Vector3f(top).add(Mth.cos(a) * out * 1.5f, -t * .9f + .3f * Mth.sin(t * Mth.PI), Mth.sin(a) * out * 1.5f);
                RitualMesh.billboard(c, poseStack, view, p, .35f, a + t * 6, -1, BossMesh.glow(k % 2 == 0 ? ROSE : GOLD_LIGHT, 1 - t), LIGHT);
            }
            glow(poseStack, buffer, view, top, 1.6f * (1 + t), ROSE, (1 - t) * .7f);
        }
    }

    private void wisp(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f at, float w, float h, float age, float fade) {
        float r = w + .5f;
        // The wisp and a smooth trail behind it (the same path, a little earlier)
        int n = 14;
        Vector3f[] pts = new Vector3f[n];
        int[] cols = new int[n];
        for (int i = 0; i < n; i++) {
            float back = i * .6f;
            float a = (age - back) * .12f;
            pts[i] = new Vector3f(Mth.cos(a) * r, h * .7f + .25f * Mth.sin((age - back) * .07f), Mth.sin(a) * r).add(at);
            cols[i] = BossMesh.glow(MINT, (1 - (float) i / n) * .7f * fade);
        }
        RitualMesh.thread(BossMesh.light(buffer, BossMesh.BEAM), poseStack.last(), view.eye(), pts, .22f, cols, LIGHT);
        glow(poseStack, buffer, view, pts[0], .7f, WHITE, .95f * fade);
        glow(poseStack, buffer, view, pts[0], 1.5f, MINT, .55f * fade);
        petals(poseStack, buffer, view, new Vector3f(pts[0]).sub(0, .3f, 0), .25f, .8f, 3, age * 2, .6f * fade, (int) age / 40);
    }

    private void cocoon(PoseStack poseStack, MultiBufferSource buffer, Vector3f at, float w, float h, float age, float fade) {
        float grow = ease(Math.min(1, age / 10f)) * fade;
        float R = Math.max(w, h * .5f) * 1.15f;
        BossMesh.sphere(BossMesh.light(buffer, BossMesh.GLOW), poseStack.last(), new Vector3f(at).add(0, h * .5f, 0), R * grow, 12, 24, 0, 0, 1,
                BossMesh.glow(MINT, .22f), LIGHT);
        VertexConsumer c = BossMesh.light(buffer, BAND);
        for (int k = 0; k < 5; k++) {
            float y = h * (.1f + .2f * k);
            float r = R * 1.05f * grow * Mth.sin(Mth.PI * (.12f + .19f * k));
            float turn = age * (k % 2 == 0 ? .08f : -.06f);
            int col = BossMesh.glow(k % 2 == 0 ? GOLD_LIGHT : MINT, .85f);
            BossMesh.annulus(c, poseStack.last(), new Vector3f(at).add(0, y, 0), new Vector3f(Mth.cos(turn), .25f * Mth.sin(turn + k), Mth.sin(turn)).normalize(),
                    new Vector3f(-Mth.sin(turn), 0, Mth.cos(turn)), r * .9f, r, 48, 1, 0, 0, col, col, LIGHT, true);
        }
        sigil(poseStack, buffer, at, R * 2.6f * grow, age * .01f, MINT, .5f * fade);
    }

    private void second(MendScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f at, float h, float age, float since,
                        float fade) {
        if (!e.isDone()) {
            Vector3f halo = new Vector3f(at).add(0, h + .3f + .05f * Mth.sin(age * .08f), 0);
            ring(poseStack, buffer, halo, .24f, .38f, GOLD_LIGHT, .95f * fade);
            glow(poseStack, buffer, view, halo, 1.1f, GOLD, .35f * fade);
        } else {
            float t = Math.min(1, since / 40f);
            float out = 1 - (1 - t) * (1 - t);
            glow(poseStack, buffer, view, new Vector3f(at).add(0, h * .6f, 0), 6 * (.4f + out), GOLD_LIGHT, 1 - t);
            for (int k = 0; k < 3; k++) {
                float r = (1 + k) * 2.5f * out;
                ring(poseStack, buffer, new Vector3f(at).add(0, .05f + k * .02f, 0), r * .85f, r, k == 0 ? GOLD : MINT, 1 - t);
            }
            sigil(poseStack, buffer, at, 5 * out, t, GOLD, 1 - t);
            column(poseStack, buffer, view, at, 1.2f, h * 3, GOLD_LIGHT, (1 - t) * .8f);
            petals(poseStack, buffer, view, at, 1.5f, h * 2, 20, t * 80, 1 - t, e.getId());
        }
    }

    @Override
    public boolean shouldRender(MendScene e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(MendScene e) {
        return BossMesh.GLOW;
    }
}
