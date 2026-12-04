package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.ritual.RitualMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.client.render.wind.WindMesh;
import com.waylays.arcanes.entity.gale.GaleScene;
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
 * The Gale's spells, drawn as air so dense it bends the light: rippling lines, light against dark, through which the
 * world seems to waver, faintly violet, a white edge where the air cuts. Blades of air flying with their after-images;
 * a ball of crushed air, shells of bent air turning round a bright heart, that bursts in rings; a low wave of wind
 * running along the ground, dust kicked up before it; the dash's trail cut across with blades; the weight of the air
 * pressing down, all light and no shade: a glowing lens overhead, rings dropping from it, lines of falling air, the
 * ground cracking with light, and a ring pressing on each one held down; and Cor Leonis, blades flashing all round the caster
 * in every direction inside a whirling wall of bent air.
 */
public class GaleSceneRenderer extends EntityRenderer<GaleScene> {
    public static final ResourceLocation WARP = ArcanesOublies.id("textures/entity/gale/warp.png");
    public static final ResourceLocation BLADE = ArcanesOublies.id("textures/entity/gale/blade.png");
    private static final int WHITE = 0xF8F4FF, LILAC = 0xC4A8FF, VIOLET = 0x9A66FF, DEEP = 0x4A2A9A;

    public GaleSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(GaleScene e, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource out, int packedLight) {
        SceneBuffers buffer = SceneBuffers.begin();
        // On top of snow layers or a carpet, if the scene stands in them
        poseStack.pushPose();
        poseStack.translate(0, ElementFx.floorLift(e), 0);
        float age = e.tickCount + partialTicks;
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, e, partialTicks);
        int seed = e.getId() * 41;
        int light = ElementFx.light(e, 15);
        switch (e.getKind()) {
            case SLASH -> slash(e, poseStack, buffer, view, age, partialTicks, seed);
            case SPHERE -> sphere(e, poseStack, buffer, view, age, partialTicks, seed);
            case SWEEP -> sweep(e, poseStack, buffer, view, age, seed, light);
            case DASH -> dash(e, poseStack, buffer, view, age, partialTicks, seed);
            case GRAVITY -> gravity(e, poseStack, buffer, view, age, partialTicks, seed);
            case STORM -> storm(e, poseStack, buffer, view, age, seed);
            case PELLET -> pellet(e, poseStack, buffer, view, age, partialTicks, seed);
            case VOLLEY -> volley(e, poseStack, buffer, view, age);
            case GIGA -> giga(e, poseStack, buffer, view, age, partialTicks, seed);
        }
        buffer.flush(out);
        poseStack.popPose();
        super.render(e, entityYaw, partialTicks, poseStack, out, packedLight);
    }

    // ---------------------------------------------------------------- the pieces

    /** Any unit vector square to {@code d}. */
    private static Vector3f square(Vector3f d) {
        Vector3f s = Math.abs(d.y) < .95f ? new Vector3f(d).cross(0, 1, 0) : new Vector3f(1, 0, 0);
        return s.normalize();
    }

    /** A line through {@code pts}, turned to the eye: a violet haze under a white core, brightest midway. */
    private static void line(MultiBufferSource buffer, PoseStack poseStack, WaterMesh.View view, Vector3f[] pts, float width, float alpha) {
        if (alpha <= .01f || pts.length < 2) {
            return;
        }
        VertexConsumer c = BossMesh.light(buffer, WindMesh.STREAK);
        int n = pts.length;
        int[] halo = new int[n], core = new int[n];
        for (int i = 0; i < n; i++) {
            float k = Mth.sin(Mth.PI * i / (n - 1));
            halo[i] = BossMesh.glow(VIOLET, .45f * alpha * k);
            core[i] = BossMesh.glow(WHITE, alpha * k);
        }
        // A violet line drawn see-through under the glow: the glow alone is lost against a bright sky or snow
        int[] under = new int[n];
        for (int i = 0; i < n; i++) {
            under[i] = BossMesh.argb(VIOLET, .75f * alpha * Mth.sin(Mth.PI * i / (n - 1)));
        }
        RitualMesh.thread(BossMesh.see(buffer, WindMesh.STREAK), poseStack.last(), view.eye(), pts, width * 2.2f, under, FULL);
        RitualMesh.thread(c, poseStack.last(), view.eye(), pts, width * 3.5f, halo, FULL);
        RitualMesh.thread(c, poseStack.last(), view.eye(), pts, width, core, FULL);
    }

    /**
     * A blade of air at {@code at}, flying along {@code f}: an arc {@code r} across ({@code sweep} radians), bowed
     * forward, slanted by {@code tilt} round its flight; its white edge in front, the bent air trailing {@code width}
     * behind it, thickest in its middle.
     */
    private static void crescent(MultiBufferSource buffer, PoseStack poseStack, WaterMesh.View view, Vector3f at, Vector3f f, float tilt, float r,
                                 float sweep, float width, float age, float alpha) {
        if (alpha <= .01f) {
            return;
        }
        Vector3f fw = new Vector3f(f).normalize();
        Vector3f s0 = square(fw), up = new Vector3f(s0).cross(fw).normalize();
        Vector3f side = new Vector3f(s0).mul(Mth.cos(tilt)).add(new Vector3f(up).mul(Mth.sin(tilt)));
        int n = 16;
        Vector3f[] front = new Vector3f[n], back = new Vector3f[n], wide = new Vector3f[n];
        for (int i = 0; i < n; i++) {
            float t = (float) i / (n - 1), a = (t - .5f) * sweep;
            float w = width * Mth.sin(Mth.PI * t) + .05f;
            front[i] = new Vector3f(side).mul(Mth.sin(a) * r).add(new Vector3f(fw).mul((Mth.cos(a) - 1) * r)).add(at);
            back[i] = new Vector3f(front[i]).sub(new Vector3f(fw).mul(w));
            wide[i] = new Vector3f(front[i]).sub(new Vector3f(fw).mul(w * 2.2f));
        }
        VertexConsumer bent = BossMesh.see(buffer, WARP);
        VertexConsumer edge = BossMesh.see(buffer, BLADE);
        VertexConsumer glow = BossMesh.light(buffer, BLADE);
        for (int i = 0; i + 1 < n; i++) {
            float u0 = (float) i / (n - 1) * 2 + age * .35f, u1 = (float) (i + 1) / (n - 1) * 2 + age * .35f;
            // The air bent behind it: rippling light and dark, widest of all
            BossMesh.quad2(bent, poseStack.last(), front[i], front[i + 1], wide[i + 1], wide[i], u0, 0, u1, 0, u1, 1, u0, 1, BossMesh.argb(LILAC, .9f * alpha),
                    BossMesh.argb(LILAC, .9f * alpha), FULL);
            // Its body, lilac, and its edge, glowing
            BossMesh.quad2(edge, poseStack.last(), front[i], front[i + 1], back[i + 1], back[i], u0, 0, u1, 0, u1, 1, u0, 1, BossMesh.argb(VIOLET, alpha),
                    BossMesh.argb(VIOLET, alpha), FULL);
            BossMesh.quad2(glow, poseStack.last(), front[i], front[i + 1], back[i + 1], back[i], u0, 0, u1, 0, u1, 1, u0, 1, BossMesh.glow(VIOLET, .7f * alpha),
                    BossMesh.glow(VIOLET, .7f * alpha), FULL);
        }
        line(buffer, poseStack, view, front, .08f, alpha);
    }

    /** A lens of bent air facing the eye: rippling rings round {@code at}, turning. */
    private static void lens(MultiBufferSource buffer, PoseStack poseStack, WaterMesh.View view, Vector3f at, float size, float age, float alpha) {
        if (alpha <= .01f) {
            return;
        }
        VertexConsumer c = BossMesh.see(buffer, WARP);
        for (int k = 0; k < 3; k++) {
            RitualMesh.billboard(c, poseStack, view, at, size * (1 - k * .22f), age * (.05f + k * .03f) * (k % 2 == 0 ? 1 : -1) + k, -1,
                    BossMesh.argb(LILAC, alpha * (.8f - k * .15f)), FULL);
        }
    }

    // ---------------------------------------------------------------- Air Slash

    private void slash(GaleScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt, int seed) {
        Vector3f f = ElementFx.v(e.aim());
        float appear = Math.min(1, age / 2f);
        float fade = e.burst() ? Math.max(0, 1 - e.sinceBurst(pt) / 8f) : 1;
        float grow = e.burst() ? 1 + e.sinceBurst(pt) * .06f : 1;
        float r = GaleScene.SLASH_WIDTH * .62f * grow;
        crescent(buffer, poseStack, view, new Vector3f(), f, e.tilt(), r, 2f, .9f, age, appear * fade);
        // Its after-images, fainter and fainter behind it
        for (int k = 1; k <= 3; k++) {
            Vector3f at = new Vector3f(f).mul(-k * GaleScene.SLASH_SPEED * .45f);
            crescent(buffer, poseStack, view, at, f, e.tilt(), r * (1 - k * .06f), 2f - k * .15f, .6f, age - k, appear * fade * (.45f - k * .12f));
        }
        // Lines of wind streaming back off it
        Vector3f side = square(f);
        for (int k = 0; k < 6; k++) {
            float h = BossMesh.hash(seed + k);
            Vector3f a = new Vector3f(side).mul((h - .5f) * r * 1.6f).add(new Vector3f(f).mul(-.4f));
            Vector3f b = new Vector3f(a).add(new Vector3f(f).mul(-1.6f - h * 1.4f));
            line(buffer, poseStack, view, new Vector3f[]{b, new Vector3f(a).lerp(b, .5f), a}, .03f, .6f * appear * fade);
        }
        ElementFx.bloom(poseStack, buffer, view, new Vector3f(), r * .5f, VIOLET, .25f * appear * fade);
    }

    // ---------------------------------------------------------------- Air Sphere

    private void sphere(GaleScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt, int seed) {
        if (!e.burst()) {
            float appear = Math.min(1, age / 3f);
            float r = .7f * appear;
            VertexConsumer bent = BossMesh.see(buffer, WARP);
            // Shells of bent air, each turning its own way, round a bright heart
            for (int k = 0; k < 3; k++) {
                poseStack.pushPose();
                poseStack.mulPose(new org.joml.Quaternionf().rotateAxis(age * (.12f + k * .07f) * (k % 2 == 0 ? 1 : -1), k == 1 ? 1 : 0, k == 1 ? 0 : 1,
                        k == 2 ? 1 : 0));
                ElementFx.lumpy(bent, poseStack.last(), new Vector3f(), r * (1 - k * .18f), 10, 16, .05f, 2, age * .1f, seed + k, 1,
                        BossMesh.argb(LILAC, .85f), FULL);
                poseStack.popPose();
            }
            // Rings of wind wound round it
            for (int k = 0; k < 3; k++) {
                float a = age * .3f + k * 2.1f;
                Vector3f u = new Vector3f(Mth.cos(a), Mth.sin(a * .7f), Mth.sin(a)).normalize(), v = square(u);
                line(buffer, poseStack, view, WindMesh.arc(new Vector3f(), u, v, r * 1.25f, age * .5f + k, 4.2f, 14), .05f, .8f);
            }
            ElementFx.bloom(poseStack, buffer, view, new Vector3f(), r * .7f, VIOLET, .7f);
            lens(buffer, poseStack, view, new Vector3f(), r * 3.2f, age, .55f);
            ElementFx.motes(poseStack, buffer, view, BossMesh.MOTE, new Vector3f(0, -r, 0), r * 1.6f, r * 2, .1f, 10, age * 3, LILAC, .8f, seed);
            return;
        }
        // The burst: shells of bent air swelling out, a ring running over the ground, lines flung outward
        float t = Math.min(1, e.sinceBurst(pt) / GaleScene.SPHERE_AFTER);
        float out = 1 - (1 - t) * (1 - t);
        VertexConsumer bent = BossMesh.see(buffer, WARP);
        for (int k = 0; k < 2; k++) {
            float rr = GaleScene.SPHERE_BURST_R * out * (1 - k * .3f);
            ElementFx.lumpy(bent, poseStack.last(), new Vector3f(), rr, 12, 20, .04f, 2, age * .2f, seed + k, 1, BossMesh.argb(LILAC, (1 - t) * (.8f - k * .3f)),
                    FULL);
        }
        for (int k = 0; k < 18; k++) {
            float a = k * Mth.TWO_PI / 18 + BossMesh.hash(seed + k), b = (BossMesh.hash(seed + k * 3) - .5f) * 1.4f;
            Vector3f d = new Vector3f(Mth.cos(a) * Mth.cos(b), Mth.sin(b), Mth.sin(a) * Mth.cos(b));
            Vector3f head = new Vector3f(d).mul(GaleScene.SPHERE_BURST_R * out * 1.1f), tail = new Vector3f(d).mul(GaleScene.SPHERE_BURST_R * out * .5f);
            line(buffer, poseStack, view, new Vector3f[]{tail, new Vector3f(tail).lerp(head, .5f), head}, .05f, 1 - t);
        }
        ElementFx.bloom(poseStack, buffer, view, new Vector3f(), 1.5f * (1 - t * .5f), VIOLET, 1 - t);
        lens(buffer, poseStack, view, new Vector3f(), GaleScene.SPHERE_BURST_R * 2.4f * out, age, .7f * (1 - t));
    }

    // ---------------------------------------------------------------- Sweeping Gale

    private void sweep(GaleScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, int seed, int light) {
        float t = Math.min(1, age / GaleScene.SWEEP_TIME);
        float fade = 1 - BossMesh.ramp(age, GaleScene.SWEEP_TIME, GaleScene.SWEEP_TIME + 12);
        if (fade <= .01f) {
            return;
        }
        Vector3f f = ElementFx.v(new Vec3(e.aim().x, 0, e.aim().z).normalize());
        Vector3f side = new Vector3f(f.z, 0, -f.x);
        float reach = GaleScene.SWEEP_REACH * t, half = (1.5f + (GaleScene.SWEEP_WIDTH - 1.5f) * t) / 2;
        int n = 14;
        Vector3f[] base = new Vector3f[n], top = new Vector3f[n], crest = new Vector3f[n];
        for (int i = 0; i < n; i++) {
            float s = (float) i / (n - 1) * 2 - 1;
            float bow = (1 - s * s) * .9f;
            float h = (.95f - .4f * s * s);
            base[i] = new Vector3f(f).mul(reach + bow).add(new Vector3f(side).mul(s * half)).add(0, .05f, 0);
            top[i] = new Vector3f(base[i]).add(new Vector3f(f).mul(-.35f)).add(0, h, 0);
            crest[i] = new Vector3f(base[i]).add(new Vector3f(f).mul(-.2f)).add(0, h * .9f, 0);
        }
        VertexConsumer bent = BossMesh.see(buffer, WARP);
        VertexConsumer edge = BossMesh.light(buffer, BLADE);
        for (int i = 0; i + 1 < n; i++) {
            float u0 = (float) i / (n - 1) * 3 + age * .4f, u1 = (float) (i + 1) / (n - 1) * 3 + age * .4f;
            // The wave: a wall of bent air, low (at the legs), its crest bright
            BossMesh.quad2(bent, poseStack.last(), top[i], top[i + 1], base[i + 1], base[i], u0, 0, u1, 0, u1, 1, u0, 1, BossMesh.argb(LILAC, fade),
                    BossMesh.argb(LILAC, .6f * fade), FULL);
            BossMesh.quad2(edge, poseStack.last(), top[i], top[i + 1], base[i + 1], base[i], u0, .1f, u1, .1f, u1, 1, u0, 1, BossMesh.glow(VIOLET, .6f * fade),
                    BossMesh.glow(VIOLET, .1f * fade), FULL);
        }
        line(buffer, poseStack, view, crest, .06f, fade);
        // Lines racing along the ground behind it, dust thrown up before it
        for (int k = 0; k < 8; k++) {
            float h = BossMesh.hash(seed + k), across = (h * 2 - 1) * half * .9f;
            Vector3f a = new Vector3f(f).mul(reach * .95f).add(new Vector3f(side).mul(across)).add(0, .1f + .3f * BossMesh.hash(seed + k * 3), 0);
            Vector3f b = new Vector3f(a).sub(new Vector3f(f).mul(1.5f + 2 * h));
            line(buffer, poseStack, view, new Vector3f[]{b, new Vector3f(a).lerp(b, .5f), a}, .03f, .7f * fade);
        }
    }

    // ---------------------------------------------------------------- Cutting Dash

    private void dash(GaleScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt, int seed) {
        Vector3f to;
        float fade;
        if (!e.burst()) {
            Entity caster = e.caster();
            if (caster == null) {
                return;
            }
            to = ElementFx.v(caster.getPosition(pt).subtract(e.getPosition(pt)));
            fade = 1;
        } else {
            to = ElementFx.v(e.end());
            fade = Math.max(0, 1 - e.sinceBurst(pt) / GaleScene.DASH_AFTER);
        }
        if (to.lengthSquared() < .01f || fade <= .01f) {
            return;
        }
        Vector3f f = new Vector3f(to).normalize(), side = square(f), up = new Vector3f(side).cross(f).normalize();
        if (up.y < 0) {
            up.negate();
        }
        Vector3f lift = new Vector3f(0, 1, 0);
        // The trail: a wide ribbon of bent air at waist height, from where the dash began to where it is, and a glowing
        // core along it
        VertexConsumer bent = BossMesh.see(buffer, WARP);
        VertexConsumer glow = BossMesh.light(buffer, WARP);
        int n = 14;
        for (int i = 0; i < n; i++) {
            float t0 = (float) i / n, t1 = (float) (i + 1) / n;
            Vector3f a0 = new Vector3f(to).mul(t0).add(lift), a1 = new Vector3f(to).mul(t1).add(lift);
            float w0 = 1.3f * t0 + .3f, w1 = 1.3f * t1 + .3f;
            Vector3f p0 = new Vector3f(a0).add(new Vector3f(up).mul(w0)), p1 = new Vector3f(a1).add(new Vector3f(up).mul(w1));
            Vector3f q1 = new Vector3f(a1).sub(new Vector3f(up).mul(w1)), q0 = new Vector3f(a0).sub(new Vector3f(up).mul(w0));
            float u0 = t0 * 4 - age * .25f, u1 = t1 * 4 - age * .25f;
            BossMesh.quad2(bent, poseStack.last(), p0, p1, q1, q0, u0, 0, u1, 0, u1, 1, u0, 1, BossMesh.argb(LILAC, .85f * fade * t0),
                    BossMesh.argb(LILAC, .85f * fade * t1), FULL);
            BossMesh.quad2(glow, poseStack.last(), p0, p1, q1, q0, u0, 0, u1, 0, u1, 1, u0, 1, BossMesh.glow(VIOLET, .5f * fade * t0),
                    BossMesh.glow(VIOLET, .5f * fade * t1), FULL);
        }
        // Speed lines along it, and blades crossing it all the way where it cut
        for (int k = 0; k < 12; k++) {
            float h = BossMesh.hash(seed + k);
            Vector3f off = new Vector3f(side).mul((h - .5f) * 2.6f).add(new Vector3f(up).mul((BossMesh.hash(seed + k * 5) - .5f) * 2.2f)).add(lift);
            line(buffer, poseStack, view, new Vector3f[]{new Vector3f(off), new Vector3f(to).mul(.5f).add(off), new Vector3f(to).add(off)}, .035f,
                    .8f * fade);
        }
        float len = to.length();
        int blades = Math.max(2, Math.round(len / 2.4f));
        for (int k = 0; k < blades; k++) {
            Vector3f at = new Vector3f(to).mul((k + .7f) / (blades + .4f)).add(lift);
            float tilt = (k % 2 == 0 ? 1 : -1) * (.6f + .3f * BossMesh.hash(seed + k * 7));
            crescent(buffer, poseStack, view, at, side, tilt, 1.7f, 2.4f, .45f, age, fade * Math.min(1, len / 3));
        }
        line(buffer, poseStack, view, new Vector3f[]{new Vector3f(lift), new Vector3f(to).mul(.5f).add(lift), new Vector3f(to).add(lift)}, .12f, fade);
        ElementFx.groundRing(poseStack, buffer, .05f, .6f + (1 - fade) * 2.5f, 1.1f + (1 - fade) * 2.6f, LILAC, .8f * fade);
        poseStack.pushPose();
        poseStack.translate(to.x, to.y, to.z);
        ElementFx.groundRing(poseStack, buffer, .05f, .5f + (1 - fade) * 3f, 1f + (1 - fade) * 3.2f, VIOLET, .8f * fade);
        poseStack.popPose();
    }

    // ---------------------------------------------------------------- Crushing Gravity

    private void gravity(GaleScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float partialTicks, int seed) {
        float r = GaleScene.GRAVITY_R;
        float appear = BossMesh.ramp(age, 0, 8);
        float fade = 1 - BossMesh.ramp(age, e.getLife() - 15, e.getLife());
        float shown = appear * fade;
        if (shown <= .01f) {
            return;
        }
        Vector3f u = new Vector3f(1, 0, 0), v = new Vector3f(0, 0, -1);
        // Everything here is light, added to the world, never a shade over it: no dark ground, no shadow
        // The ground under the weight: bent air shimmering on it, its rim glowing
        BossMesh.annulus(BossMesh.light(buffer, WARP), poseStack.last(), new Vector3f(0, .06f, 0), u, v, .01f, r, 48, 3, age * .01f, age * .02f,
                BossMesh.glow(LILAC, .12f * shown), BossMesh.glow(VIOLET, .4f * shown), FULL, false);
        ElementFx.groundRing(poseStack, buffer, .07f, r - .35f, r, VIOLET, .9f * shown);
        ElementFx.groundRing(poseStack, buffer, .07f, r - .12f, r + .05f, WHITE, .5f * shown);
        // Waves of pressure running in from the rim to the middle, over and over: the air closing in
        for (int k = 0; k < 3; k++) {
            float p = RenderHelper.rem(age * .025f + k / 3f, 1);
            float rr = r * (1 - p);
            ElementFx.groundRing(poseStack, buffer, .08f, Math.max(0, rr - .45f), rr, LILAC, .8f * Mth.sin(Mth.PI * p) * shown);
        }
        // The ground cracking under it, light seeping up from the cracks
        float grow = BossMesh.ramp(age, 0, 10);
        for (int k = 0; k < 9; k++) {
            float a = (k + BossMesh.hash(seed + k * 13) * .6f) * Mth.TWO_PI / 9;
            int n = 5;
            Vector3f[] crack = new Vector3f[n];
            for (int i = 0; i < n; i++) {
                float t = (float) i / (n - 1);
                float rr = r * (.12f + .8f * t * grow);
                float jag = (BossMesh.hash(seed + k * 7 + i) - .5f) * .35f * t;
                crack[i] = new Vector3f(Mth.cos(a + jag) * rr, .1f, Mth.sin(a + jag) * rr);
            }
            line(buffer, poseStack, view, crack, .05f, .75f * shown);
        }
        // The weight overhead: a lens of bent air, glowing, and rings dropping from it to the ground, faster and faster
        float lensY = 4.2f - .3f * Mth.sin(age * .15f);
        BossMesh.annulus(BossMesh.light(buffer, WARP), poseStack.last(), new Vector3f(0, lensY, 0), u, v, .01f, r, 48, 2, -age * .015f, -age * .03f,
                BossMesh.glow(LILAC, .35f * shown), BossMesh.glow(VIOLET, 0), FULL, true);
        ElementFx.groundRing(poseStack, buffer, lensY, r * .8f, r * .95f, VIOLET, .6f * shown);
        for (int k = 0; k < 4; k++) {
            float p = RenderHelper.rem(age * .03f + k / 4f, 1);
            float y = lensY * (1 - p * p);
            float a = Math.min(1, p * 6) * (1 - p) * shown;
            ElementFx.groundRing(poseStack, buffer, y, r * .9f - .3f, r * .9f, LILAC, .9f * a);
        }
        // Lines of falling air, raining straight down hard
        for (int k = 0; k < 18; k++) {
            float h1 = BossMesh.hash(seed + k), h2 = BossMesh.hash(seed + k * 3);
            float a = h1 * Mth.TWO_PI, rr = r * Mth.sqrt(h2);
            float y = 4.4f - ((age * .45f + BossMesh.hash(seed + k * 7) * 4.4f) % 4.4f);
            Vector3f top = new Vector3f(Mth.cos(a) * rr, y + 1.2f, Mth.sin(a) * rr), bottom = new Vector3f(Mth.cos(a) * rr, Math.max(.05f, y), Mth.sin(a) * rr);
            line(buffer, poseStack, view, new Vector3f[]{top, new Vector3f(top).lerp(bottom, .5f), bottom}, .06f, .9f * shown);
        }
        ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, lensY, 0), r * .35f, VIOLET, .3f * shown);
        // On each one held down: a ring pressing on them from above, over and over, and a glow on their shoulders
        Vec3 here = e.getPosition(partialTicks);
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        for (net.minecraft.world.entity.LivingEntity held : e.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                e.getBoundingBox().inflate(r + 1, 4, r + 1), com.waylays.arcanes.effect.CrushingGravityEffect::isHeavy)) {
            if (held == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson()) {
                continue;
            }
            Vec3 at = held.getPosition(partialTicks).subtract(here);
            float h = held.getBbHeight(), w = held.getBbWidth() * .75f + .25f;
            poseStack.pushPose();
            poseStack.translate(at.x, at.y, at.z);
            for (int k = 0; k < 2; k++) {
                float p = RenderHelper.rem(age * .07f + k * .5f + held.getId() * .37f, 1);
                float y = (h + .5f) * (1 - p * p);
                ElementFx.groundRing(poseStack, buffer, y, w * (1 + .3f * p) - .12f, w * (1 + .3f * p), LILAC, Mth.sin(Mth.PI * p) * shown);
            }
            ElementFx.groundRing(poseStack, buffer, .09f, w - .2f, w + .15f, VIOLET, .7f * shown);
            ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, h * .8f, 0), w * .6f, VIOLET, .25f * shown);
            poseStack.popPose();
        }
    }

    // ---------------------------------------------------------------- Cor Leonis

    private void storm(GaleScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, int seed) {
        float appear = BossMesh.ramp(age, 0, 6);
        float fade = 1 - BossMesh.ramp(age, e.getLife() - 12, e.getLife());
        float shown = appear * fade;
        if (shown <= .01f) {
            return;
        }
        float R = GaleScene.STORM_R;
        // Blades flashing all round in every direction, each a moment, then the next
        int blades = 12, cycle = 7;
        for (int k = 0; k < blades; k++) {
            float local = age + k * cycle / (float) blades;
            int round = Mth.floor(local / cycle);
            float t = (local % cycle) / cycle;
            int h = seed + k * 31 + round * 977;
            float a = BossMesh.hash(h) * Mth.TWO_PI, rr = 1.1f + (R - 1.4f) * BossMesh.hash(h + 1);
            float y = .3f + 2.3f * BossMesh.hash(h + 2);
            Vector3f at = new Vector3f(Mth.cos(a) * rr, y, Mth.sin(a) * rr);
            Vector3f dir = new Vector3f(BossMesh.hash(h + 3) - .5f, (BossMesh.hash(h + 4) - .5f) * 1.2f, BossMesh.hash(h + 5) - .5f);
            if (dir.lengthSquared() < .01f) {
                dir.set(1, 0, 0);
            }
            at.add(new Vector3f(dir).normalize().mul((t - .5f) * 1.6f));
            float alpha = Mth.sin(Mth.PI * t) * shown;
            crescent(buffer, poseStack, view, at, dir, BossMesh.hash(h + 6) * Mth.TWO_PI, .8f + .6f * BossMesh.hash(h + 7), 2.2f, .45f, age, alpha);
        }
        // The typhoon: walls of bent air whirling round, lines spiralling up, a violet glow on its bearer
        ElementFx.wall(poseStack, buffer, WARP, R * .92f, 0, 3.2f, 3, age, .09f, VIOLET, .4f * shown, FULL);
        ElementFx.wall(poseStack, buffer, WARP, R * .6f, .2f, 2.6f, 2, age + 30, -.13f, VIOLET, .25f * shown, FULL);
        for (int k = 0; k < 5; k++) {
            float a0 = age * .35f + k * Mth.TWO_PI / 5;
            line(buffer, poseStack, view, WindMesh.helix(0, 0, R * .5f, R * .95f, a0, 2.6f, .1f, 3.2f, 14), .04f, .7f * shown);
        }
        ElementFx.groundRing(poseStack, buffer, .06f, R * .85f, R, VIOLET, .6f * shown);
        ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, 1, 0), 1.2f, VIOLET, .35f * shown);
        ElementFx.motes(poseStack, buffer, view, BossMesh.MOTE, new Vector3f(), R, 3, .12f, 24, age * 4, LILAC, .8f * shown, seed + 9);
    }

    @Override
    public boolean shouldRender(GaleScene e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(GaleScene e) {
        return WARP;
    }

    // ---------------------------------------------------------------- Air Pellets

    /** A little ball of crushed air: a bright heart in a shell of bent air, a white streak behind; a pop where it strikes. */
    private void pellet(GaleScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt, int seed) {
        if (e.burst()) {
            float t = Math.min(1, e.sinceBurst(pt) / 6f);
            ElementFx.bloom(poseStack, buffer, view, new Vector3f(), .35f * (1 + t), VIOLET, 1 - t);
            ElementFx.burst(poseStack, buffer, view, BossMesh.MOTE, new Vector3f(), .9f, .3f, .08f, 7, t, LILAC, 1, seed, true, FULL);
            return;
        }
        Vector3f f = ElementFx.v(e.aim());
        float appear = Math.min(1, age / 1.5f);
        ElementFx.lumpy(BossMesh.light(buffer, WARP), poseStack.last(), new Vector3f(), .22f * appear, 6, 10, .1f, 2, age * .3f, seed, 1,
                BossMesh.glow(LILAC, .9f), FULL);
        ElementFx.lumpy(BossMesh.see(buffer, BLADE), poseStack.last(), new Vector3f(), .13f * appear, 5, 8, .05f, 2, age * .3f, seed + 1, 1,
                BossMesh.argb(VIOLET, .9f), FULL);
        ElementFx.bloom(poseStack, buffer, view, new Vector3f(), .24f, VIOLET, appear);
        line(buffer, poseStack, view, new Vector3f[]{new Vector3f(f).mul(-2.6f * appear), new Vector3f(f).mul(-1.3f * appear), new Vector3f()}, .07f,
                appear);
    }

    /** Where the pellets leave the hand: two little arcs of wind turning, flaring at each shot. */
    private void volley(GaleScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age) {
        Vector3f f = ElementFx.v(e.aim());
        if (f.lengthSquared() < .01f) {
            return;
        }
        f.normalize();
        Vector3f u = square(f), w = new Vector3f(u).cross(f).normalize();
        float flash = 1 - ((Math.max(0, age - 1)) % GaleScene.VOLLEY_EVERY) / GaleScene.VOLLEY_EVERY;
        for (int k = 0; k < 2; k++) {
            line(buffer, poseStack, view, WindMesh.arc(new Vector3f(), u, w, .26f, age * .6f + k * Mth.PI, 2.2f, 10), .025f, .8f);
        }
        ElementFx.bloom(poseStack, buffer, view, new Vector3f(), .16f + .08f * flash, VIOLET, .45f + .45f * flash);
    }

    // ---------------------------------------------------------------- Giga Air Slash

    /**
     * One huge blade of air, slow and wide: its white edge in front, bent air trailing far behind it, its after-images,
     * wind streaming back off it, and the ground scored with light along its way.
     */
    private void giga(GaleScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt, int seed) {
        Vector3f f = ElementFx.v(e.aim());
        float appear = Math.min(1, age / 3f);
        float since = e.burst() ? e.sinceBurst(pt) : 0;
        float fade = e.burst() ? Math.max(0, 1 - since / 14f) : 1;
        float grow = 1 + since * .05f;
        float r = GaleScene.GIGA_WIDTH * .55f * grow;
        float alpha = appear * fade;
        if (alpha <= .01f) {
            return;
        }
        crescent(buffer, poseStack, view, new Vector3f(), f, e.tilt(), r, 2.2f, 2.6f, age, alpha);
        crescent(buffer, poseStack, view, new Vector3f(f).mul(.6f), f, e.tilt(), r * .96f, 2.1f, 1.2f, age + 3, alpha * .8f);
        for (int k = 1; k <= 3; k++) {
            Vector3f at = new Vector3f(f).mul(-k * GaleScene.GIGA_SPEED * 1.8f);
            crescent(buffer, poseStack, view, at, f, e.tilt(), r * (1 - k * .05f), 2.2f - k * .15f, 1.6f, age - k, alpha * (.5f - k * .12f));
        }
        Vector3f side = square(f);
        for (int k = 0; k < 16; k++) {
            float h = BossMesh.hash(seed + k);
            Vector3f a = new Vector3f(side).mul((h - .5f) * r * 1.8f).add(0, (BossMesh.hash(seed + k * 3) - .5f) * 1.6f, 0).add(new Vector3f(f).mul(-.8f));
            Vector3f b = new Vector3f(a).add(new Vector3f(f).mul(-3f - h * 3f));
            line(buffer, poseStack, view, new Vector3f[]{b, new Vector3f(a).lerp(b, .5f), a}, .05f, .7f * alpha);
        }
        ElementFx.bloom(poseStack, buffer, view, new Vector3f(), r * .4f, VIOLET, .35f * alpha);
        ElementFx.motes(poseStack, buffer, view, BossMesh.MOTE, new Vector3f(0, -1, 0), r * .8f, 2.5f, .14f, 20, age * 4, LILAC, .8f * alpha, seed + 5);
        // The ground scored with light along its way, under it and back to where it was thrown
        float run = Math.min(age, GaleScene.GIGA_TIME) * GaleScene.GIGA_SPEED;
        Vector3f flat = new Vector3f(f.x, 0, f.z);
        if (flat.lengthSquared() > .01f && run > .5f) {
            flat.normalize();
            Vector3f across = new Vector3f(-flat.z, 0, flat.x);
            VertexConsumer scar = BossMesh.light(buffer, WARP);
            float floor = -1.05f;
            int n = 12;
            for (int i = 0; i < n; i++) {
                float t0 = (float) i / n, t1 = (float) (i + 1) / n;
                Vector3f a0 = new Vector3f(flat).mul(-run * (1 - t0)).add(0, floor, 0), a1 = new Vector3f(flat).mul(-run * (1 - t1)).add(0, floor, 0);
                float w0 = .3f + .9f * t0, w1 = .3f + .9f * t1;
                ElementFx.flat(scar, poseStack.last(), new Vector3f(a0).add(new Vector3f(across).mul(w0)), new Vector3f(a1).add(new Vector3f(across).mul(w1)),
                        new Vector3f(a1).sub(new Vector3f(across).mul(w1)), new Vector3f(a0).sub(new Vector3f(across).mul(w0)), t0 * 3, 0, t1 * 3, 0, t1 * 3, 1,
                        t0 * 3, 1, BossMesh.glow(VIOLET, .6f * alpha * t0), BossMesh.glow(VIOLET, .6f * alpha * t1), FULL);
            }
        }
    }
}
