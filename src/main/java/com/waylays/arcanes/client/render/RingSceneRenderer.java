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
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The Rings' spells, drawn, each with as many rings as its place in the book: one ring thrown like a blade; two thrown
 * together, crossing; three on a burning chain, whipped round; four great hoops wheeling round the caster; five drawn up
 * ahead like the barrel of a cannon, the blow going through them; six under the feet like the blast of a rocket, rolling out
 * where they land; seven grown huge, a tower that grinds, then falls ring upon ring.
 */
public class RingSceneRenderer extends EntityRenderer<RingScene> {
    private static final Vector3f UP = new Vector3f(0, 1, 0);

    public RingSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(RingScene e, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource out, int packedLight) {
        SceneBuffers buffer = SceneBuffers.begin();
        float age = e.tickCount + partialTicks;
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, e, partialTicks);
        int seed = e.getId() * 53, light = ElementFx.light(e, 12);
        Vector3f aim = ElementFx.v(e.aim());
        if (aim.lengthSquared() < .01f) {
            aim.set(0, 0, 1);
        }
        aim.normalize();
        switch (e.getKind()) {
            case THROW -> thrown(poseStack, buffer, view, aim, e.tilt(), age, light, seed);
            case VOLLEY -> volley(poseStack, buffer, aim, age);
            case LASH -> lash(poseStack, buffer, view, aim, age, e.burst() ? Math.min(1, e.sinceBurst(partialTicks) / RingScene.LASH_AFTER) : 0, light, seed);
            case BULWARK -> bulwark(poseStack, buffer, view, age, e.getLife(), light, seed);
            case STRIKE -> strike(poseStack, buffer, view, aim, age, light, seed);
            case ASCENT -> ascent(poseStack, buffer, view, age, e.burst() ? Math.min(1, e.sinceBurst(partialTicks) / RingScene.ASCENT_AFTER) : -1, light, seed);
            case MAELSTROM -> maelstrom(poseStack, buffer, view, age, e.burst() ? Math.min(1, e.sinceBurst(partialTicks) / RingScene.MAELSTROM_SLAM) : 0, light, seed);
        }
        buffer.flush(out);
        super.render(e, entityYaw, partialTicks, poseStack, out, packedLight);
    }

    /** {@code v} turned round {@code axis} by {@code angle}. */
    private static Vector3f turn(Vector3f v, Vector3f axis, float angle) {
        return new Vector3f(v).rotate(new Quaternionf().rotateAxis(angle, axis.x, axis.y, axis.z));
    }

    // ---------------------------------------------------------------- one: Ring Throw (and each of the two of the volley)

    private static void thrown(PoseStack ps, MultiBufferSource b, WaterMesh.View view, Vector3f f, float tilt, float age, int light, int seed) {
        float appear = Math.min(1, age / 2f), spin = age * .95f;
        // Flat like a disc as it flies, slanted round its flight, spinning hard
        Vector3f axis = turn(UP, f, tilt), zero = new Vector3f();
        RingArt.ring(ps, b, zero, axis, .56f * appear, .24f, spin, 1, light);
        RingArt.blade(ps, b, zero, axis, .98f * appear, -spin * 1.3f, .95f);
        for (int k = 1; k <= 4; k++) {
            RingArt.ghost(ps, b, new Vector3f(f).mul(-.42f * k * appear), axis, .56f * (1 - k * .08f), .20f, spin - k * .3f, .30f / k);
        }
        // Two threads of fire wound round its way behind it
        Vector3f[] p = RingArt.plane(axis);
        for (int k = 0; k < 2; k++) {
            Vector3f last = null;
            for (int i = 0; i < 7; i++) {
                float a = spin + k * Mth.PI - i * .5f, r = .56f * (1 - i * .10f);
                Vector3f at = new Vector3f(p[0]).mul(Mth.cos(a) * r).add(new Vector3f(p[1]).mul(Mth.sin(a) * r)).sub(new Vector3f(f).mul(i * .36f * appear));
                if (last != null) {
                    RingArt.ray(ps, b, last, at, .05f, 1 - i / 7f);
                }
                last = at;
            }
        }
        RingArt.sparks(ps, b, new Vector3f(f).mul(-.8f), .5f, -.6f, age * 2, 9, .09f, appear, seed);
        ElementFx.bloom(ps, b, view, zero, .35f, RingArt.CRIMSON, .5f * appear);
    }

    // ---------------------------------------------------------------- two: Ring Volley

    /** Where the two leave from: the spell's circle, flaring and gone. */
    private static void volley(PoseStack ps, MultiBufferSource b, Vector3f f, float age) {
        float open = 1 - (float) Math.exp(-age / 1.6f), k = 1 - BossMesh.ramp(age, 4, 10);
        RingArt.seal(ps, b, 2, new Vector3f(f).mul(.7f), f, .95f * open, age * .12f, k, .5f * k);
        RingArt.shock(ps, b, new Vector3f(f).mul(.9f), f, .5f + 1.1f * open, .8f * k);
    }

    // ---------------------------------------------------------------- three: Ring Lash

    private static void lash(PoseStack ps, MultiBufferSource b, WaterMesh.View view, Vector3f aim, float age, float back, int light, int seed) {
        float t = Math.min(1, age / RingScene.LASH_TIME), reach = RingScene.LASH_REACH * Math.min(1, age / 3f) * (1 - back);
        if (reach < .2f) {
            return;
        }
        Vector3f flat = new Vector3f(aim.x, 0, aim.z);
        if (flat.lengthSquared() < .01f) {
            flat.set(0, 0, 1);
        }
        flat.normalize();
        int links = 21;
        Vector3f[] pts = new Vector3f[links + 1];
        pts[0] = new Vector3f();
        for (int i = 1; i <= links; i++) {
            float k = (float) i / links;
            // Each link a little behind the one before it in the swing: the chain whips round
            pts[i] = turn(flat, UP, RingScene.lashAngle(t - .35f * k)).mul(reach * k).add(0, .35f * Mth.sin(k * Mth.PI * 2 + age * .8f) * k - .2f * k, 0);
        }
        // The chain: links of bronze and gold, flat and upright in turn, fire running through them
        var bronze = b.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull(RingArt.BRONZE));
        for (int i = 0; i < links; i++) {
            Vector3f y = new Vector3f(pts[i + 1]).sub(pts[i]);
            float len = y.length();
            if (len < 1.0E-3f) {
                continue;
            }
            y.div(len);
            Vector3f[] fr = Blocky.frame(y);
            Vector3f mid = new Vector3f(pts[i]).lerp(pts[i + 1], .5f);
            boolean lie = i % 2 == 0;
            for (int s = -1; s <= 1; s += 2) {
                Vector3f o = new Vector3f(lie ? fr[0] : fr[1]).mul(s * .085f).add(mid);
                Blocky.box(bronze, ps.last(), o.x, o.y, o.z, fr[0], y, fr[1], .032f, len * .62f, .032f, .2f, i * .3f % 1, true, true, light, 0xFFFFE8C0);
            }
        }
        for (int i = 0; i < links; i += 3) {
            RingArt.ray(ps, b, pts[i], pts[i + 3], .035f, 1 - back);
        }
        // The three rings it carries, larger toward its end, and the arcs of fire they cut in the air
        int[] on = {7, 14, 21};
        float[] size = {.34f, .46f, .70f};
        for (int k = 0; k < 3; k++) {
            Vector3f at = pts[on[k]], along = new Vector3f(at).sub(pts[on[k] - 1]);
            if (along.lengthSquared() < 1.0E-5f) {
                continue;
            }
            Vector3f axis = turn(UP, along.normalize(), age * .35f + k);
            RingArt.ring(ps, b, at, axis, size[k], size[k] * .40f, age * .6f + k, 1, light);
            RingArt.blade(ps, b, at, axis, size[k] * 1.65f, -age * .9f, .8f * (1 - back));
            float far = on[k] / (float) links;
            Vector3f last = null;
            for (int i = 0; i <= 7; i++) {
                Vector3f q = turn(flat, UP, RingScene.lashAngle(t - .35f * far - i * .06f)).mul(reach * far).add(0, -.2f * far, 0);
                if (last != null) {
                    RingArt.ray(ps, b, last, q, .03f + .05f * far, (1 - i / 8f) * (1 - back));
                }
                last = q;
            }
        }
        RingArt.sparks(ps, b, pts[links], .7f, -.8f, age * 2, 12, .10f, 1 - back, seed);
        ElementFx.bloom(ps, b, view, pts[links], .6f, RingArt.CRIMSON, .6f * (1 - back));
    }

    // ---------------------------------------------------------------- four: Ring Bulwark

    private static void bulwark(PoseStack ps, MultiBufferSource b, WaterMesh.View view, float age, int life, int light, int seed) {
        float shown = Math.min(1, age / 8f) * (1 - BossMesh.ramp(age, life - 10, life));
        if (shown <= .01f) {
            return;
        }
        RingArt.floor(ps, b, 4, .05f, 2.3f * shown, age * .02f, .85f * shown, .35f * shown);
        // Four great hoops one within the other, each leaning its own way and wheeling round, like an armillary sphere
        Vector3f centre = new Vector3f(0, 1.05f, 0);
        for (int k = 0; k < 4; k++) {
            float lean = .30f + .27f * k, wheel = age * (.035f + .010f * (3 - k)) * (k % 2 == 0 ? 1 : -1) + k * 1.9f;
            Vector3f axis = turn(turn(UP, new Vector3f(1, 0, 0), lean), UP, wheel);
            RingArt.ring(ps, b, centre, axis, (1.62f + .24f * k) * (.4f + .6f * shown), .22f * shown, age * (.10f + .03f * k) * (k % 2 == 0 ? -1 : 1), .75f + .25f * Mth.sin(age * .15f + k), light);
        }
        ElementFx.bloom(ps, b, view, centre, .8f, RingArt.CRIMSON, .14f * shown);
        RingArt.sparks(ps, b, new Vector3f(), 2.2f, 2.2f, age, 16, .08f, shown, seed);
    }

    // ---------------------------------------------------------------- five: Ring Strike

    private static void strike(PoseStack ps, MultiBufferSource b, WaterMesh.View view, Vector3f f, float age, int light, int seed) {
        float reach = RingScene.STRIKE_REACH, gone = BossMesh.ramp(age, 9, RingScene.STRIKE_TIME);
        RingArt.seal(ps, b, 5, new Vector3f(f).mul(.35f), f, 1.1f * (1 - (float) Math.exp(-age)), age * .15f, 1 - gone, .5f * (1 - gone));
        // Five rings run out and stand one beyond the other, each larger: the barrel the blow goes through
        for (int k = 0; k < 5; k++) {
            float d = reach * (k + 1) / 5.6f, out = 1 - (float) Math.exp(-Math.max(0, age - k * .5f) / 1.3f);
            if (out <= .02f) {
                continue;
            }
            Vector3f at = new Vector3f(f).mul(.5f + (d - .5f) * out);
            float r = (.34f + d * .30f) * (.5f + .5f * out) * (1 + .12f * (float) Math.exp(-Math.abs(age - 3 - k * .8f)));
            RingArt.ring(ps, b, at, f, r * (1 - gone), .26f * (1 - gone) + .02f, age * .5f * (k % 2 == 0 ? 1 : -1), 1, light);
            RingArt.blade(ps, b, at, f, r * 1.5f * (1 - gone), -age * .5f, .7f * (1 - gone));
        }
        // The blow itself: a bar of fire down the middle, waves of force running ahead of it
        float go = Math.min(1, age / 4f), thin = 1 - BossMesh.ramp(age, 4, 10);
        RingArt.ray(ps, b, new Vector3f(f).mul(.2f), new Vector3f(f).mul(reach * go), .34f * thin, thin);
        for (int k = 0; k < 4; k++) {
            float t = (age - k * 1.6f) / 9;
            if (t > 0 && t < 1) {
                float d = reach * (1 - (1 - t) * (1 - t));
                RingArt.shock(ps, b, new Vector3f(f).mul(d), f, .4f + d * .52f, 1 - t);
            }
        }
        RingArt.fling(ps, b, new Vector3f(f).mul(1.2f), 3, 1.2f, age / 14, 22, .16f, seed);
        ElementFx.bloom(ps, b, view, new Vector3f(f).mul(.5f), .9f, RingArt.EMBER, thin);
    }

    // ---------------------------------------------------------------- six: Ring Ascent

    private static void ascent(PoseStack ps, MultiBufferSource b, WaterMesh.View view, float age, float landed, int light, int seed) {
        if (landed < 0) {
            // Under the feet: six rings one below the other, spinning each its own way, a jet of fire through them
            float blast = 1 - BossMesh.ramp(age, 8, 24), carry = Math.min(1, age / 3) * (.62f + .38f * blast);
            for (int k = 0; k < 6; k++) {
                RingArt.ring(ps, b, new Vector3f(0, -.10f - k * (.20f + .24f * blast) * carry, 0), UP, (.72f - k * .075f) * carry, .17f * carry, age * (.9f - k * .1f) * (k % 2 == 0 ? 1 : -1), .5f + .5f * blast, light);
            }
            float down = -.6f - 3.4f * blast;
            RingArt.ray(ps, b, new Vector3f(0, -.1f, 0), new Vector3f(0, down, 0), .30f * (.4f + .6f * blast), .4f + .6f * blast);
            RingArt.sparks(ps, b, new Vector3f(0, -.3f, 0), .55f, down * 1.2f, age * 2.4f, 26, .20f, .5f + .5f * blast, seed);
            for (int k = 0; k < 3; k++) {
                float t = (age * .16f + k / 3f) % 1;
                RingArt.shock(ps, b, new Vector3f(0, -.4f - 3 * t, 0), UP, .4f + 1.5f * t, .8f * blast * (1 - t));
            }
            ElementFx.bloom(ps, b, view, new Vector3f(0, -.5f, 0), .8f, RingArt.EMBER, .7f * blast);
            return;
        }
        // The landing: the circle stamped on the ground, waves of force, the six rings rolling out from it like wheels
        float t = landed, out = 1 - (1 - t) * (1 - t), slam = RingScene.ASCENT_SLAM_R, fade = 1 - BossMesh.ramp(t, .55f, 1);
        RingArt.floor(ps, b, 6, .05f, slam * .62f * (1 - (float) Math.exp(-t * 14)), .3f, fade, .7f * fade);
        RingArt.shock(ps, b, .08f, slam * 1.15f * out, 1.2f * (1 - t));
        RingArt.shock(ps, b, .10f, slam * .75f * out, 1 - t);
        for (int k = 0; k < 6; k++) {
            float a = k * Mth.TWO_PI / 6 + .3f, d = .5f + slam * .85f * out, r = .55f * (1 - BossMesh.ramp(t, .7f, 1));
            RingArt.ring(ps, b, new Vector3f(Mth.cos(a) * d, r + .1f + .5f * Math.abs(Mth.sin(t * 9)) * (1 - t), Mth.sin(a) * d), new Vector3f(-Mth.sin(a), 0, Mth.cos(a)), r, .24f, -d * 1.7f, 1, light);
        }
        RingArt.fling(ps, b, new Vector3f(0, .1f, 0), slam, 1.6f, t, 40, .22f, seed);
        ElementFx.bloom(ps, b, view, new Vector3f(0, .3f, 0), 1.3f, RingArt.EMBER, (1 - t) * (1 - t));
    }

    // ---------------------------------------------------------------- seven: Ring Maelstrom

    private static void maelstrom(PoseStack ps, MultiBufferSource b, WaterMesh.View view, float age, float slam, int light, int seed) {
        float reach = RingScene.MAELSTROM_R, high = RingScene.MAELSTROM_HEIGHT, appear = BossMesh.ramp(age, 0, 20), fade = 1 - BossMesh.ramp(slam, .75f, 1), alive = appear * (1 - slam);
        RingArt.floor(ps, b, 7, .05f, reach * appear, age * .015f, .95f * appear * fade, (.25f + .7f * slam) * appear * fade);
        // Seven rings grown huge, one above the other, wider and wider: a funnel wheeling. At the slam they fall one after another, each round the last
        for (int k = 0; k < 7; k++) {
            float u = k / 6f, rise = BossMesh.ramp(age, k * 2, 14 + k * 2), r = Mth.lerp((float) Math.pow(u, .85), 1.5f, reach * .95f), y = .5f + (high - 1) * u + .18f * Mth.sin(age * .08f + k);
            float drop = Mth.clamp((slam - k * .06f) / .34f, 0, 1);
            drop *= drop;
            float lean = (.10f + .10f * Mth.sin(age * .05f + k * 1.3f)) * (1 - drop);
            Vector3f axis = turn(turn(UP, new Vector3f(1, 0, 0), lean), UP, age * .06f * (k % 2 == 0 ? 1 : -1) + k);
            RingArt.ring(ps, b, new Vector3f(0, Mth.lerp(drop, y * rise, .18f), 0), axis, r * rise * (1 - BossMesh.ramp(slam, .82f, 1)), .34f + .16f * u, age * (.20f - .018f * k) * (k % 2 == 0 ? 1 : -1), 1, light);
            RingArt.blade(ps, b, new Vector3f(0, y * rise, 0), axis, r * 1.28f * rise, -age * (.16f - .012f * k), .42f * alive);
        }
        // The fire drawn up through them: three threads winding up the funnel, a bar of it down the middle
        for (int k = 0; k < 3; k++) {
            Vector3f last = null;
            for (int i = 0; i <= 14; i++) {
                float u = i / 14f, a = age * .16f + k * Mth.TWO_PI / 3 + u * 6, r = Mth.lerp(u, .5f, reach * .72f);
                Vector3f at = new Vector3f(Mth.cos(a) * r, .1f + u * (high - .3f), Mth.sin(a) * r);
                if (last != null) {
                    RingArt.ray(ps, b, last, at, .07f + .05f * u, alive * (1 - .5f * u));
                }
                last = at;
            }
        }
        RingArt.ray(ps, b, new Vector3f(0, .05f, 0), new Vector3f(0, high * appear, 0), .22f + .05f * Mth.sin(age * .5f), .9f * alive);
        RingArt.sparks(ps, b, new Vector3f(), reach * .9f, high, age * 1.4f, 60, .20f, alive, seed);
        ElementFx.bloom(ps, b, view, new Vector3f(0, high * .5f, 0), reach * .4f, RingArt.CRIMSON, .22f * alive);
        if (slam > 0) {
            float out = 1 - (1 - slam) * (1 - slam);
            RingArt.shock(ps, b, .09f, (reach + 3) * out, 1.3f * (1 - slam));
            RingArt.shock(ps, b, .12f, (reach + 3) * .6f * out, 1 - slam);
            RingArt.fling(ps, b, new Vector3f(0, .2f, 0), reach * 1.2f, 3, slam, 70, .32f, seed);
            ElementFx.bloom(ps, b, view, new Vector3f(0, .6f, 0), 2.5f, RingArt.EMBER, 1 - slam);
        }
    }

    @Override
    public boolean shouldRender(RingScene e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(RingScene e) {
        return RingArt.BRONZE;
    }
}
