package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.ritual.RitualMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.entity.claws.ClawScene;
import net.minecraft.client.renderer.MultiBufferSource;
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
 * The Plague Claws, drawn: claws as curved horns, deep crimson at the root to blood red, with a glowing toxic green
 * edge (a second, brighter horn over each); trails of energy behind them (green, a red core), turning in circles; rings
 * and bursts of red and green where they strike.
 */
public class ClawSceneRenderer extends EntityRenderer<ClawScene> {
    private static final ResourceLocation CLAW = tex("claw"), TRAIL = tex("trail"), RING = tex("ring");
    private static final int BLOOD = 0xC0142E, DEEP = 0x3A030C, GREEN = 0x9CFF3A, LIME = 0xE2FF9A;
    private static final Vector3f UP = new Vector3f(0, 1, 0);

    public ClawSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    private static ResourceLocation tex(String name) {
        return ArcanesOublies.id("textures/entity/claws/" + name + ".png");
    }

    @Override
    public void render(ClawScene e, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource out, int packedLight) {
        SceneBuffers buffer = SceneBuffers.begin();
        float age = e.tickCount + partialTicks;
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, e, partialTicks);
        switch (e.getKind()) {
            case RAKE -> rake(e, poseStack, buffer, view, age);
            case REND -> rend(e, poseStack, buffer, view, age, partialTicks);
            case JUDGMENT -> judgment(e, poseStack, buffer, view, age);
            case RAIN -> rain(e, poseStack, buffer, view, age, partialTicks);
            case SHARD -> shard(e, poseStack, buffer, view, age);
            case VOID -> voidClaws(e, poseStack, buffer, view, age);
        }
        buffer.flush(out);
        super.render(e, entityYaw, partialTicks, poseStack, out, packedLight);
    }

    // ---------------------------------------------------------------- the pieces

    private static Vector3f v(Vec3 d) {
        return new Vector3f((float) d.x, (float) d.y, (float) d.z);
    }

    /** A claw from {@code base} along {@code dir}, curling towards {@code bend}: a crimson horn and a green glow over it. */
    private static void claw(MultiBufferSource buffer, PoseStack.Pose p, Vector3f base, Vector3f dir, Vector3f bend, float len, float r, float alpha) {
        if (alpha <= .02f || len <= .02f) {
            return;
        }
        Vector3f d = new Vector3f(dir).normalize();
        BossMesh.horn(BossMesh.see(buffer, CLAW), p, base, d, bend, len, r, 6, 6, BossMesh.argb(DEEP, .96f * alpha), BossMesh.argb(BLOOD, .96f * alpha), FULL);
        BossMesh.horn(BossMesh.light(buffer, CLAW), p, base, d, bend, len * 1.05f, r * 1.25f, 6, 6, BossMesh.glow(BLOOD, .2f * alpha),
                BossMesh.glow(GREEN, .9f * alpha), FULL);
    }

    /** A trail of energy through {@code pts} (from its tail to its head): a green band, a red core, fading to its tail. */
    private static void trail(MultiBufferSource buffer, PoseStack.Pose p, WaterMesh.View view, Vector3f[] pts, float width, float alpha) {
        if (pts.length < 2 || alpha <= .02f) {
            return;
        }
        int n = pts.length;
        int[] outer = new int[n], inner = new int[n];
        for (int i = 0; i < n; i++) {
            float k = (float) Math.pow(i / (float) (n - 1), 1.4) * alpha;
            outer[i] = BossMesh.glow(GREEN, .75f * k);
            inner[i] = BossMesh.glow(BossMesh.mix(BLOOD, LIME, .15f), .9f * k);
        }
        RitualMesh.thread(BossMesh.light(buffer, TRAIL), p, view.eye(), pts, width, outer, FULL);
        RitualMesh.thread(BossMesh.light(buffer, TRAIL), p, view.eye(), pts, width * .45f, inner, FULL);
    }

    /** A flat ring on the ground at {@code y}, {@code size} across. */
    private static void ring(MultiBufferSource buffer, PoseStack.Pose p, float y, float size, float spin, int rgb, float alpha) {
        if (alpha > .02f && size > .05f) {
            BossMesh.pool(BossMesh.light(buffer, RING), p, 0, y + .05f, 0, size, spin, BossMesh.glow(rgb, alpha), FULL);
        }
    }

    private static Vector3f side(Vector3f f) {
        return new Vector3f(-f.z, 0, f.x).normalize();
    }

    // ---------------------------------------------------------------- Predator's Rake

    private void rake(ClawScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age) {
        PoseStack.Pose p = poseStack.last();
        Vector3f f = v(e.aim()).normalize();
        Vector3f s = side(f);
        float sweep = Math.min(1, age / 5f);
        float fade = 1 - BossMesh.ramp(age, 7, ClawScene.RAKE_TIME);
        for (int i = -1; i <= 1; i++) {
            int n = 14;
            Vector3f[] pts = new Vector3f[n];
            for (int j = 0; j < n; j++) {
                float t = sweep * j / (n - 1);
                // Down across the front, from high on one side to low on the other, bowed outwards
                pts[j] = new Vector3f(f).mul(2f + 1.6f * Mth.sin(t * Mth.PI) + i * .25f).add(new Vector3f(s).mul(-2.6f + 5.2f * t + i * .2f))
                        .add(0, 1.1f - 1.8f * t + i * .55f, 0);
            }
            trail(buffer, p, view, pts, .55f, fade);
            if (fade > .05f) {
                Vector3f head = pts[n - 1], tan = new Vector3f(head).sub(pts[n - 2]).normalize();
                claw(buffer, p, new Vector3f(head).sub(new Vector3f(tan).mul(1.1f)), tan, new Vector3f(f).mul(.3f), 1.3f, .17f, fade);
            }
        }
        ElementFx.bloom(poseStack, buffer, view, new Vector3f(f).mul(2.6f), 1.4f, GREEN, .6f * fade * (1 - sweep * .5f));
    }

    // ---------------------------------------------------------------- Circular Rend

    private void rend(ClawScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt) {
        PoseStack.Pose p = poseStack.last();
        int n = Math.max(1, e.count());
        float r = e.getSize() * Math.min(1, age / 6);
        float fade = Math.min(1, age / 4) * (1 - BossMesh.ramp(age, e.getLife() - 8, e.getLife()));
        float hit = 1 - BossMesh.ramp(e.sinceFlash(pt), 0, 6);
        for (int k = 0; k < n; k++) {
            float a = k * Mth.TWO_PI / n + age * .38f;
            float y = 1 + .15f * Mth.sin(age * .2f + k);
            Vector3f at = new Vector3f(Mth.cos(a) * r, y, Mth.sin(a) * r);
            Vector3f tan = new Vector3f(-Mth.sin(a), 0, Mth.cos(a));
            Vector3f outw = new Vector3f(Mth.cos(a), 0, Mth.sin(a));
            claw(buffer, p, new Vector3f(at).sub(new Vector3f(tan).mul(.7f)), tan, new Vector3f(outw).mul(.35f), 1.6f, .2f, fade);
            // Its trail: an arc behind it
            int m = 12;
            Vector3f[] pts = new Vector3f[m];
            for (int j = 0; j < m; j++) {
                float b = a - (m - 1 - j) * .09f;
                pts[j] = new Vector3f(Mth.cos(b) * r, y - .05f, Mth.sin(b) * r);
            }
            trail(buffer, p, view, pts, .45f + .25f * hit, fade);
        }
        ring(buffer, p, 0, ClawScene.REND_REACH * 2.1f, age * .05f, GREEN, (.25f + .4f * hit) * fade);
        ring(buffer, p, 0, ClawScene.REND_REACH * 1.4f, -age * .08f, BLOOD, .35f * fade);
    }

    // ---------------------------------------------------------------- Judgment Claw

    private void judgment(ClawScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age) {
        PoseStack.Pose p = poseStack.last();
        float land = ClawScene.JUDGMENT_HANG + ClawScene.JUDGMENT_FALL;
        Vector3f f = v(e.aim()).normalize();
        Vector3f s = side(f);
        float r = e.getSize();
        if (age < land + 3) {
            float appear = Math.min(1, age / 8);
            float fall = age < ClawScene.JUDGMENT_HANG ? 0 : Math.min(1, (age - ClawScene.JUDGMENT_HANG) / ClawScene.JUDGMENT_FALL);
            float y = ClawScene.JUDGMENT_HEIGHT * (1 - fall * fall) + .4f * Mth.sin(age * .15f) * (1 - fall);
            // Three huge talons hanging point down, curling forward, spectral
            for (int t = -1; t <= 1; t++) {
                Vector3f base = new Vector3f(s).mul(t * 1.3f).add(0, y + 4.5f, 0).add(new Vector3f(f).mul(-.8f + Math.abs(t) * .4f));
                Vector3f dir = new Vector3f(s).mul(t * .18f).add(0, -1, 0).add(new Vector3f(f).mul(.15f));
                claw(buffer, p, base, dir, new Vector3f(f).mul(.55f), 5f * appear, .6f, .85f * appear);
            }
            ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, y + 4.8f, 0), 2.4f, BLOOD, .6f * appear);
            // Where it will land, marked on the ground
            ring(buffer, p, 0, r * 2 * (.6f + .4f * appear), age * .04f, BLOOD, .55f * appear);
            ring(buffer, p, 0, r * 1.2f, -age * .06f, GREEN, .35f * appear * (.6f + .4f * Mth.sin(age * .5f)));
            return;
        }
        float t = Math.min(1, (age - land) / ClawScene.JUDGMENT_AFTER);
        float go = 1 - t;
        ring(buffer, p, 0, r * 2 * (.3f + 1.1f * t), age * .05f, BLOOD, go);
        ring(buffer, p, .1f, r * 2.3f * (.2f + 1.2f * t), -age * .07f, GREEN, .8f * go);
        ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, 1, 0), r * .9f * (1 - t * .4f), GREEN, go);
        ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, .6f, 0), r * .6f, BLOOD, go);
        // Three claw marks torn in the ground, the talons sinking into it
        for (int k = -1; k <= 1; k++) {
            Vector3f[] pts = new Vector3f[8];
            for (int j = 0; j < 8; j++) {
                float u = j / 7f;
                pts[j] = new Vector3f(f).mul(-r * .8f + r * 1.6f * u).add(new Vector3f(s).mul(k * 1.2f + .4f * Mth.sin(u * Mth.PI))).add(0, .08f, 0);
            }
            trail(buffer, p, view, pts, .7f, go);
            claw(buffer, p, new Vector3f(s).mul(k * 1.3f).add(0, 3 * go - 1.5f, 0), new Vector3f(0, -1, 0), new Vector3f(f).mul(.5f), 3.5f, .5f, go * .8f);
        }
    }

    // ---------------------------------------------------------------- Rain of Lacerations

    private void rain(ClawScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt) {
        PoseStack.Pose p = poseStack.last();
        int total = Math.max(1, (int) e.getSize());
        int left = e.count();
        Entity caster = e.caster();
        float yaw = caster != null ? caster.getViewYRot(pt) : e.getYRot();
        float appear = Math.min(1, age / ClawScene.RAIN_FIRST);
        Vector3f f = new Vector3f(-Mth.sin(yaw * Mth.DEG_TO_RAD), 0, Mth.cos(yaw * Mth.DEG_TO_RAD));
        for (int k = total - left; k < total; k++) {
            Vector3f at = v(ClawScene.clawSpot(Vec3.ZERO, yaw, k, total)).add(0, .12f * Mth.sin(age * .3f + k), 0);
            at.lerp(new Vector3f(0, 1.2f, 0), 1 - appear);
            Vector3f dir = new Vector3f(f).add(0, -.25f, 0);
            claw(buffer, p, at, dir, new Vector3f(0, .3f, 0), .9f * appear, .12f, appear);
            ElementFx.bloom(poseStack, buffer, view, new Vector3f(at), .5f, GREEN, .35f * appear);
        }
    }

    private void shard(ClawScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age) {
        PoseStack.Pose p = poseStack.last();
        float t = Math.min(1, age / ClawScene.SHARD_FLIGHT);
        Vec3 way = e.aim();
        Vec3 here = ClawScene.shardPath(way, e.getId(), t);
        Vec3 ahead = ClawScene.shardPath(way, e.getId(), Math.min(1, t + .05f));
        Vector3f tan = v(ahead.subtract(here));
        if (tan.lengthSquared() < 1.0E-6) {
            tan.set(v(way));
        }
        tan.normalize();
        int n = 9;
        Vector3f[] pts = new Vector3f[n];
        for (int j = 0; j < n; j++) {
            float u = Math.max(0, t - (n - 1 - j) * .045f);
            pts[j] = v(ClawScene.shardPath(way, e.getId(), u).subtract(here));
        }
        trail(buffer, p, view, pts, .35f, 1);
        claw(buffer, p, new Vector3f(tan).mul(-.6f), tan, new Vector3f(0, .2f, 0), 1.1f, .13f, 1);
    }

    // ---------------------------------------------------------------- Void Claws

    private void voidClaws(ClawScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age) {
        PoseStack.Pose p = poseStack.last();
        Vector3f target = v(e.aim());
        int gather = ClawScene.VOID_GATHER, burst = gather + ClawScene.VOID_CONVERGE;
        float r = e.getSize();
        if (age < burst + 2) {
            float appear = BossMesh.ramp(age, 0, gather * .6f);
            float go = age < gather ? 0 : Math.min(1, (age - gather) / ClawScene.VOID_CONVERGE);
            go = go * go;
            for (int k = 0; k < 5; k++) {
                float a = k * Mth.TWO_PI / 5 + age * .02f;
                Vector3f home = new Vector3f(Mth.cos(a) * ClawScene.VOID_RING, 3.2f + .5f * Mth.sin(age * .1f + k), Mth.sin(a) * ClawScene.VOID_RING);
                Vector3f to = new Vector3f(target).sub(home);
                Vector3f at = new Vector3f(home).lerp(new Vector3f(target).sub(new Vector3f(to).normalize().mul(3f)), go);
                Vector3f dir = new Vector3f(target).sub(at);
                claw(buffer, p, at, dir, new Vector3f(0, .45f, 0), 5f * appear, .7f, appear);
                // A thread of energy from the caster's hands to each, while they gather
                if (go <= 0) {
                    trail(buffer, p, view, new Vector3f[]{new Vector3f(0, 1.4f, 0), new Vector3f(home).mul(.5f).add(0, .8f, 0), home}, .3f, .6f * appear);
                }
                // Its trail as it rushes in
                if (go > 0) {
                    trail(buffer, p, view, new Vector3f[]{home, new Vector3f(home).lerp(at, .5f), at}, .9f, .9f);
                }
            }
            ElementFx.bloom(poseStack, buffer, view, target, .5f + 2.5f * appear * (.5f + .5f * go), BLOOD, .8f * appear);
            ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, 1.3f, 0), 1.6f, GREEN, .5f * appear * (1 - go));
            poseStack.pushPose();
            poseStack.translate(target.x, target.y - 1, target.z);
            ring(buffer, poseStack.last(), 0, r * 2 * appear, age * .05f, BLOOD, .5f * appear);
            poseStack.popPose();
            return;
        }
        float t = Math.min(1, (age - burst) / ClawScene.VOID_AFTER);
        float go = 1 - t;
        ElementFx.bloom(poseStack, buffer, view, target, r * 1.3f * (1 - t * .5f), GREEN, go);
        ElementFx.bloom(poseStack, buffer, view, target, r * .8f, BLOOD, go);
        poseStack.pushPose();
        poseStack.translate(target.x, target.y - 1, target.z);
        ring(buffer, poseStack.last(), 0, r * 2.4f * (.3f + 1.1f * t), age * .05f, BLOOD, go);
        ring(buffer, poseStack.last(), .1f, r * 2.8f * (.2f + 1.2f * t), -age * .06f, GREEN, .85f * go);
        poseStack.popPose();
        // Rays of energy thrown out from the burst
        for (int k = 0; k < 12; k++) {
            float a = k * Mth.TWO_PI / 12 + e.getId();
            float up = (ClawScene.hash(e.getId() + k) - .3f) * .8f;
            Vector3f dir = new Vector3f(Mth.cos(a), up, Mth.sin(a)).normalize();
            Vector3f[] pts = new Vector3f[5];
            for (int j = 0; j < 5; j++) {
                pts[j] = new Vector3f(target).add(new Vector3f(dir).mul(r * (.2f + 1.1f * t) * j / 4f));
            }
            trail(buffer, p, view, pts, .6f, go);
        }
    }

    @Override
    public boolean shouldRender(ClawScene e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(ClawScene e) {
        return CLAW;
    }
}
