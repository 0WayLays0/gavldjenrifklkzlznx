package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.entity.rings.RingScene;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import static com.waylays.arcanes.client.render.RingMesh.CRIMSON;
import static com.waylays.arcanes.client.render.RingMesh.EMBER;
import static com.waylays.arcanes.client.render.RingMesh.GOLD;

/**
 * The Rings' spells, drawn: rings of dark bronze, gold-inlaid, a crimson-gold light running in them. A ring thrown
 * spinning with a trail of light, and back; a chain of linked rings swung round in a whip; three orbits of rings
 * crossing round the caster; rings stacked on the fist and shockwaves running out in a cone; rings spinning under the
 * feet like the blast of a jet, and a ring of force where they land; the rings grown huge, wheeling up a column over a
 * glowing circle, then slamming down.
 */
public class RingSceneRenderer extends EntityRenderer<RingScene> {
    public RingSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(RingScene e, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource out, int packedLight) {
        SceneBuffers buffer = SceneBuffers.begin();
        float age = e.tickCount + partialTicks;
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, e, partialTicks);
        int seed = e.getId() * 53;
        int light = ElementFx.light(e, 12);
        switch (e.getKind()) {
            case THROW -> thrown(e, poseStack, buffer, view, age, light);
            case VOLLEY -> ElementFx.bloom(poseStack, buffer, view, new Vector3f(), .25f, CRIMSON, .5f);
            case LASH -> lash(e, poseStack, buffer, view, age, partialTicks, light);
            case BULWARK -> bulwark(e, poseStack, buffer, view, age, light, seed);
            case STRIKE -> strike(e, poseStack, buffer, view, age, light);
            case ASCENT -> ascent(e, poseStack, buffer, view, age, partialTicks, light, seed);
            case MAELSTROM -> maelstrom(e, poseStack, buffer, view, age, partialTicks, light, seed);
        }
        buffer.flush(out);
        super.render(e, entityYaw, partialTicks, poseStack, out, packedLight);
    }

    /** {@code v} turned round {@code axis} by {@code angle}. */
    private static Vector3f turn(Vector3f v, Vector3f axis, float angle) {
        return new Vector3f(v).rotate(new Quaternionf().rotateAxis(angle, axis.x, axis.y, axis.z));
    }

    // ---------------------------------------------------------------- Ring Throw

    private void thrown(RingScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, int light) {
        Vector3f f = ElementFx.v(e.aim());
        if (f.lengthSquared() < .01f) {
            f.set(0, 0, 1);
        }
        f.normalize();
        float appear = Math.min(1, age / 2f);
        // Flat like a disc as it flies, slanted round its flight, spinning hard
        Vector3f axis = turn(new Vector3f(0, 1, 0), f, e.tilt());
        RingMesh.ring(poseStack, buffer, new Vector3f(), axis, .45f * appear, age * .9f, 1, light);
        ElementFx.bloom(poseStack, buffer, view, new Vector3f(), .4f, CRIMSON, .6f * appear);
        // Its wake: arcs of light trailing behind it, and a streak
        Vector3f[] p = RingMesh.plane(axis);
        for (int k = 0; k < 2; k++) {
            float a0 = age * .9f + k * Mth.PI;
            Vector3f[] arc = new Vector3f[8];
            for (int i = 0; i < arc.length; i++) {
                float a = a0 - i * .22f;
                arc[i] = new Vector3f(p[0]).mul(Mth.cos(a) * .52f).add(new Vector3f(p[1]).mul(Mth.sin(a) * .52f)).sub(new Vector3f(f).mul(i * .12f));
            }
            RingMesh.thread(buffer, poseStack, view, arc, .05f, .9f * appear);
        }
        RingMesh.thread(buffer, poseStack, view, new Vector3f[]{new Vector3f(f).mul(-2.2f), new Vector3f(f).mul(-1.1f), new Vector3f()}, .1f, .7f * appear);
    }

    // ---------------------------------------------------------------- Ring Lash

    private void lash(RingScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt, int light) {
        float t = Math.min(1, age / RingScene.LASH_TIME);
        float back = e.burst() ? Math.min(1, e.sinceBurst(pt) / RingScene.LASH_AFTER) : 0;
        float reach = RingScene.LASH_REACH * Math.min(1, age / 3f) * (1 - back);
        if (reach < .2f) {
            return;
        }
        Vector3f flat = new Vector3f((float) e.aim().x, 0, (float) e.aim().z);
        if (flat.lengthSquared() < .01f) {
            flat.set(0, 0, 1);
        }
        flat.normalize();
        int links = 10;
        Vector3f[] pts = new Vector3f[links + 1];
        pts[0] = new Vector3f();
        for (int i = 1; i <= links; i++) {
            float k = (float) i / links;
            // Each link a little behind the one before it in the swing: the chain whips round
            float a = RingScene.lashAngle(t - .35f * k);
            Vector3f dir = turn(flat, new Vector3f(0, 1, 0), a);
            pts[i] = new Vector3f(dir).mul(reach * k).add(0, .35f * Mth.sin(k * Mth.PI * 2 + age * .8f) * k - .2f * k, 0);
        }
        RingMesh.thread(buffer, poseStack, view, pts, .08f, 1 - back);
        for (int i = 1; i <= links; i++) {
            Vector3f along = new Vector3f(pts[i]).sub(pts[i - 1]);
            if (along.lengthSquared() < 1.0E-4f) {
                continue;
            }
            along.normalize();
            // Linked as a chain: each ring turned a quarter from the one before
            Vector3f axis = i % 2 == 0 ? new Vector3f(along).cross(0, 1, 0) : new Vector3f(0, 1, 0);
            if (axis.lengthSquared() < 1.0E-4f) {
                axis.set(1, 0, 0);
            }
            RingMesh.ring(poseStack, buffer, pts[i], axis.normalize(), .26f, age * .5f + i, 1 - back, light);
        }
        ElementFx.bloom(poseStack, buffer, view, pts[links], .6f, CRIMSON, .7f * (1 - back));
    }

    // ---------------------------------------------------------------- Ring Bulwark

    private void bulwark(RingScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, int light, int seed) {
        float appear = Math.min(1, age / 6f);
        float fade = 1 - BossMesh.ramp(age, e.getLife() - 10, e.getLife());
        float shown = appear * fade;
        if (shown <= .01f) {
            return;
        }
        Vector3f centre = new Vector3f(0, 1, 0);
        float r = RingScene.BULWARK_R * .75f * appear;
        // Three orbits crossing like a gyroscope's, each turning its own way, the rings riding them
        for (int k = 0; k < 3; k++) {
            Vector3f n = turn(new Vector3f(0, 1, 0), new Vector3f(1, 0, 0), k * 1.05f + age * .02f);
            n = turn(n, new Vector3f(0, 1, 0), k * 2.1f + age * .015f * (k + 1));
            Vector3f[] p = RingMesh.plane(n);
            BossMesh.annulus(BossMesh.light(buffer, RingMesh.ENERGY), poseStack.last(), centre, p[0], p[1], r - .04f, r + .04f, 48, 6, age * .05f, 0,
                    BossMesh.glow(0xFFFFFF, .5f * shown), BossMesh.glow(0xFFFFFF, .5f * shown), ElementFx.FULL, true);
            int per = k == 0 ? 3 : k == 1 ? 3 : 2;
            for (int j = 0; j < per; j++) {
                float a = age * (.16f + .04f * k) * (k % 2 == 0 ? 1 : -1) + j * Mth.TWO_PI / per;
                Vector3f at = new Vector3f(p[0]).mul(Mth.cos(a) * r).add(new Vector3f(p[1]).mul(Mth.sin(a) * r)).add(centre);
                Vector3f tangent = new Vector3f(p[0]).mul(-Mth.sin(a)).add(new Vector3f(p[1]).mul(Mth.cos(a)));
                RingMesh.ring(poseStack, buffer, at, tangent, .3f * shown, age * .6f + j, shown, light);
            }
        }
        ElementFx.bloom(poseStack, buffer, view, centre, r * .6f, CRIMSON, .25f * shown);
        ElementFx.motes(poseStack, buffer, view, BossMesh.MOTE, new Vector3f(), r * 1.2f, 2.2f, .1f, 16, age * 3, GOLD, .8f * shown, seed);
    }

    // ---------------------------------------------------------------- Ring Strike

    private void strike(RingScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, int light) {
        Vector3f f = ElementFx.v(e.aim());
        if (f.lengthSquared() < .01f) {
            f.set(0, 0, 1);
        }
        f.normalize();
        float life = RingScene.STRIKE_TIME;
        // The rings stacked on the fist, flaring as it strikes
        float fist = 1 - BossMesh.ramp(age, 4, 9);
        if (fist > .01f) {
            for (int k = 0; k < 3; k++) {
                RingMesh.ring(poseStack, buffer, new Vector3f(f).mul(-.2f + k * .12f), f, .22f + k * .03f, age * .4f + k, fist, light);
            }
            ElementFx.bloom(poseStack, buffer, view, new Vector3f(f).mul(.3f), .7f, CRIMSON, fist);
        }
        // The shockwaves: rings of force running out ahead, wider as they go, one after another
        for (int k = 0; k < 5; k++) {
            float t = (age - k * 1.5f) / (life - 6);
            if (t <= 0 || t >= 1) {
                continue;
            }
            float out = 1 - (1 - t) * (1 - t);
            float d = .5f + (RingScene.STRIKE_REACH - .5f) * out;
            float radius = .3f + d * Mth.sin(RingScene.STRIKE_CONE) * .9f;
            float alpha = (1 - t) * (k == 0 ? 1 : .8f);
            Vector3f at = new Vector3f(f).mul(d);
            RingMesh.torus(BossMesh.light(buffer, RingMesh.WAVE), poseStack.last(), at, f, radius, .16f + .18f * (1 - t), 32, 6, 4, age * .1f,
                    BossMesh.glow(0xFFFFFF, alpha), ElementFx.FULL);
            RingMesh.torus(BossMesh.light(buffer, RingMesh.ENERGY), poseStack.last(), at, f, radius, .07f, 32, 6, 4, -age * .2f,
                    BossMesh.glow(0xFFFFFF, alpha), ElementFx.FULL);
            Vector3f[] p = RingMesh.plane(f);
            BossMesh.annulus(BossMesh.light(buffer, RingMesh.WAVE), poseStack.last(), at, p[0], p[1], radius * .45f, radius, 32, 4, age * .2f, 0,
                    BossMesh.glow(EMBER, 0), BossMesh.glow(EMBER, .7f * alpha), ElementFx.FULL, true);
            ElementFx.bloom(poseStack, buffer, view, at, radius * .5f, CRIMSON, .35f * alpha);
        }
    }

    // ---------------------------------------------------------------- Ring Ascent

    private void ascent(RingScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt, int light, int seed) {
        Vector3f up = new Vector3f(0, 1, 0);
        if (!e.burst()) {
            // Under the feet: rings spinning like the blast of a jet, strongest at the launch
            float blast = 1 - BossMesh.ramp(age, 6, 18);
            float carry = .5f + .5f * blast;
            for (int k = 0; k < 3; k++) {
                float y = -.1f - k * (.25f + .35f * blast);
                RingMesh.ring(poseStack, buffer, new Vector3f(0, y, 0), up, (.45f - k * .08f) * carry, age * (1.2f - k * .3f), carry, light);
            }
            if (blast > .01f) {
                for (int k = 0; k < 6; k++) {
                    float a = k * Mth.TWO_PI / 6 + age * .3f;
                    Vector3f top = new Vector3f(Mth.cos(a) * .25f, -.1f, Mth.sin(a) * .25f);
                    RingMesh.thread(buffer, poseStack, view, new Vector3f[]{top, new Vector3f(top).add(0, -1, 0).mul(1, 1, 1), new Vector3f(top.x * 1.6f, -2.4f * blast,
                            top.z * 1.6f)}, .06f, blast);
                }
                ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, -.4f, 0), .8f, CRIMSON, blast);
            }
            return;
        }
        // The landing: rings of force running out over the ground, and the rings scattering out and back
        float t = Math.min(1, e.sinceBurst(pt) / RingScene.ASCENT_AFTER);
        float out = 1 - (1 - t) * (1 - t);
        float r = RingScene.ASCENT_SLAM_R * out;
        ElementFx.groundRing(poseStack, buffer, .06f, Math.max(0, r - .6f), r, CRIMSON, 1 - t);
        ElementFx.groundRing(poseStack, buffer, .07f, Math.max(0, r * .7f - .3f), r * .7f, GOLD, .7f * (1 - t));
        for (int k = 0; k < 8; k++) {
            float a = k * Mth.TWO_PI / 8;
            float d = r * .8f * Mth.sin(Mth.PI * Math.min(1, t * 1.4f));
            RingMesh.ring(poseStack, buffer, new Vector3f(Mth.cos(a) * d, .2f + .6f * Mth.sin(Mth.PI * t), Mth.sin(a) * d), new Vector3f(Mth.cos(a), 0,
                    Mth.sin(a)), .3f, age * .5f + k, 1 - t, light);
        }
        ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, .3f, 0), 1.2f * (1 - t * .5f), CRIMSON, 1 - t);
        ElementFx.burst(poseStack, buffer, view, BossMesh.MOTE, new Vector3f(0, .2f, 0), RingScene.ASCENT_SLAM_R, 1.2f, .14f, 18, t, EMBER, 1, seed, true,
                ElementFx.FULL);
    }

    // ---------------------------------------------------------------- Ring Maelstrom

    private void maelstrom(RingScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt, int light, int seed) {
        float R = RingScene.MAELSTROM_R, H = RingScene.MAELSTROM_HEIGHT;
        float appear = BossMesh.ramp(age, 0, 20);
        float slam = e.burst() ? Math.min(1, e.sinceBurst(pt) / RingScene.MAELSTROM_SLAM) : 0;
        float shown = appear * (1 - BossMesh.ramp(slam, .6f, 1));
        // The circle on the ground, glowing, turning
        BossMesh.annulus(BossMesh.light(buffer, RingMesh.ENERGY), poseStack.last(), new Vector3f(0, .06f, 0), new Vector3f(1, 0, 0), new Vector3f(0, 0, -1),
                R - .35f, R, 64, 12, age * .02f, 0, BossMesh.glow(0xFFFFFF, .7f * shown), BossMesh.glow(0xFFFFFF, .7f * shown), ElementFx.FULL, false);
        ElementFx.groundRing(poseStack, buffer, .07f, R * .2f, R * .9f, CRIMSON, .25f * shown);
        // The eight rings grown huge, wheeling up and round the column, tilted, each its own way; at the slam they
        // fall together into the middle
        for (int k = 0; k < 8; k++) {
            float h1 = BossMesh.hash(seed + k), h2 = BossMesh.hash(seed + k * 7);
            float a = k * Mth.TWO_PI / 8 + age * (.05f + .025f * (k % 3)) * (k % 2 == 0 ? 1 : -1);
            float rr = R * (.35f + .45f * h1);
            float y = .8f + (H - 1.6f) * ((k + .5f) / 8f) + .5f * Mth.sin(age * .07f + k);
            float size = (1.3f + 1.1f * h2) * appear;
            if (slam > 0) {
                float s = Math.min(1, slam * 1.6f);
                s = s * s;
                rr *= 1 - .8f * s;
                y = Mth.lerp(s, y, .4f);
            }
            Vector3f at = new Vector3f(Mth.cos(a) * rr, y, Mth.sin(a) * rr);
            Vector3f toward = new Vector3f(-Mth.cos(a), .6f * (h2 - .5f), -Mth.sin(a)).normalize();
            Vector3f axis = new Vector3f(toward).lerp(new Vector3f(0, 1, 0), .35f + .3f * h1).normalize();
            RingMesh.ring(poseStack, buffer, at, axis, size, age * .4f + k, shown, light);
        }
        // The column: threads of light spiralling up it, motes drawn up into it
        for (int k = 0; k < 4; k++) {
            Vector3f[] helix = new Vector3f[16];
            for (int i = 0; i < helix.length; i++) {
                float t = (float) i / (helix.length - 1);
                float a = age * .12f + k * Mth.HALF_PI + t * 7;
                float rr = R * (.15f + .5f * t);
                helix[i] = new Vector3f(Mth.cos(a) * rr, t * H, Mth.sin(a) * rr);
            }
            RingMesh.thread(buffer, poseStack, view, helix, .07f, .7f * shown);
        }
        ElementFx.motes(poseStack, buffer, view, BossMesh.MOTE, new Vector3f(), R, H, .16f, 40, age * 3, GOLD, shown, seed + 3);
        ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, H * .5f, 0), R * .5f, CRIMSON, .3f * shown);
        // The slam: a flash and rings of force running out over the ground
        if (slam > 0) {
            float t = slam;
            float out = 1 - (1 - t) * (1 - t);
            ElementFx.groundRing(poseStack, buffer, .08f, Math.max(0, (R + 2) * out - 1), (R + 2) * out, CRIMSON, 1 - t);
            ElementFx.groundRing(poseStack, buffer, .09f, Math.max(0, (R + 2) * out * .6f - .5f), (R + 2) * out * .6f, GOLD, .8f * (1 - t));
            ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, .6f, 0), 2.5f * (1 - t * .4f), CRIMSON, 1 - t);
        }
    }

    @Override
    public boolean shouldRender(RingScene e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(RingScene e) {
        return RingMesh.METAL;
    }

    @SuppressWarnings("unused")
    private static float since(Entity e, float pt) {
        return e.tickCount + pt;
    }
}
