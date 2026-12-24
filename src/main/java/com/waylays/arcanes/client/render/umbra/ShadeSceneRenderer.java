package com.waylays.arcanes.client.render.umbra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.BoneRender;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.WaterViews;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.entity.umbra.ShadeScene;
import com.waylays.arcanes.entity.umbra.UmbraScene;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Draws shadows at work ({@link ShadeScene}): the spill and what it leaves, the strings, the way down from the sky. The bodies they have: {@link ShadeClient}. */
public class ShadeSceneRenderer extends EntityRenderer<ShadeScene> {
    private static final Vector3f UP = new Vector3f(0, 1, 0);
    private final SceneBuffers lights = SceneBuffers.apart();

    public ShadeSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(ShadeScene e) {
        return VoidBody.WHITE;
    }

    @Override
    public boolean shouldRender(ShadeScene e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    private static Vector3f v(Vec3 a) {
        return a.toVector3f();
    }

    private static float ramp(float x, float a, float b) {
        return BossMesh.ramp(x, a, b);
    }

    @Override
    public void render(ShadeScene e, float entityYaw, float pt, PoseStack ps, MultiBufferSource out, int light) {
        SceneBuffers b = SceneBuffers.begin();
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, e, pt);
        float age = e.age(pt);
        Vec3 here = e.getPosition(pt);
        trail(e, ps, b, here, pt);
        switch (e.getKind()) {
            case POOL -> pool(e, ps, b, view, here, age, pt);
            case WAKE -> wake(e, ps, b, view, here, age, pt);
            case HARROW -> harrow(e, ps, b, view, here, age, pt);
            case PUPPET -> puppet(e, ps, b, here, age, pt);
            case POSSESS -> possess(e, ps, b, view, here, age, pt);
        }
        dashed(e, ps, b, here, pt);
        b.flush(out);
        lights.flush(out);
        super.render(e, entityYaw, pt, ps, out, light);
    }

    // ---------------------------------------------------------------- what they leave

    /** As far out as there is the same ground to lie on. */
    private static float[] rim(ShadeScene e, ShadeScene.Smear s) {
        float[] rim = new float[Puddle.RIM];
        Vec3 up = s.up, at = s.at.add(up.scale(.06));
        Vector3f[] flat = Puddle.plane(v(up));
        for (int i = 0; i < rim.length; i++) {
            float a = i * Mth.TWO_PI / rim.length, r = Puddle.reach(s.seed, i);
            Vec3 way = new Vec3(new Vector3f(flat[0]).mul(Mth.cos(a)).add(new Vector3f(flat[1]).mul(Mth.sin(a))));
            BlockHitResult wall = e.level().clip(new ClipContext(at, at.add(way.scale(r)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e));
            if (wall.getType() != HitResult.Type.MISS) {
                r = (float) wall.getLocation().distanceTo(at);
            }
            for (int k = 0; k < 5 && r > .04f; k++) {
                Vec3 over = at.add(way.scale(r));
                if (e.level().clip(new ClipContext(over, over.subtract(up.scale(.16)), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, e)).getType() != HitResult.Type.MISS) {
                    break;
                }
                r *= .72f;
            }
            rim[i] = r;
        }
        return rim;
    }

    private void trail(ShadeScene e, PoseStack ps, SceneBuffers b, Vec3 here, float pt) {
        long now = e.level().getGameTime();
        for (ShadeScene.Smear s : e.trail) {
            float old = now - s.born + pt, k = Math.min(1, .55f + old * .15f) * (1 - ramp(old, ShadeScene.TRAIL * .55f + 20 * BossMesh.hash(s.seed), ShadeScene.TRAIL + 10));
            if (k > .03f) {
                if (s.shape == null) {
                    s.shape = rim(e, s);
                }
                Puddle.blot(ps, b, v(s.at.subtract(here)), v(s.up), (float[]) s.shape, k, s.seed);
            }
        }
    }

    // ---------------------------------------------------------------- Shadow Pool

    /** The spill itself at {@code at}, on what faces {@code face}, its two eyes on whoever looks. */
    private void spill(ShadeScene e, PoseStack ps, SceneBuffers b, WaterMesh.View view, Vector3f at, Vector3f face, Vector3f way, float r, float age, float seen) {
        Puddle.spill(ps, b, at, face, way, r, age, e.getId());
        Puddle.ripple(ps, lights, at, face, r, age, seen);
        if (seen < .03f) {
            return;
        }
        // They lie in it, and look up
        float fast = Math.min(1, way.length());
        Vector3f on = fast < .02f ? new Vector3f(at).sub(view.eye()) : new Vector3f(way);
        on.sub(new Vector3f(face).mul(on.dot(face)));
        on = on.lengthSquared() < 1.0E-4f ? Puddle.plane(face)[0] : on.normalize();
        Vector3f side = new Vector3f(face).cross(on), to = new Vector3f(view.eye()).sub(at).normalize(), up = new Vector3f(on).mul(.75f).add(new Vector3f(face).mul(.45f)).normalize();
        float blink = Mth.clamp(Math.abs((age + e.getId() * 13) % 90 - 60) / 2, 0, 1);
        VoidBodies.points(ps, lights, new Vector3f(on).mul(r * (.16f + .22f * fast)).add(at).add(new Vector3f(face).mul(.07f)).add(to.mul(.05f)), side, up, .20f, .115f, seen * blink, 1);
    }

    private void pool(ShadeScene e, PoseStack ps, SceneBuffers b, WaterMesh.View view, Vec3 here, float age, float pt) {
        LivingEntity caster = e.caster();
        if (caster == null || e.state() == 2) {
            return;
        }
        float k = e.state() == 1 ? 1 - ramp(e.sinceFlash(pt), 2, ShadeScene.RISES + 3) : ramp(age, 0, ShadeScene.MELTS);
        double drop = UmbraSceneRenderer.drop(caster);
        Vec3 foot = caster.getPosition(pt).subtract(here);
        Vector3f at = v(foot.subtract(0, drop < 1.2 ? drop : 0, 0)), way = v(new Vec3(caster.getX() - caster.xo, 0, caster.getZ() - caster.zo)).mul(2.1f);
        Vector3f face = UP;
        if (Math.abs(caster.getY() - caster.yo) > .15 && drop > .25) {
            // Up a wall: it lies on that
            Vec3 mid = caster.getPosition(pt).add(0, .3, 0);
            for (int i = 0; i < 4; i++) {
                Vec3 out = new Vec3(i == 0 ? 1 : i == 1 ? -1 : 0, 0, i == 2 ? 1 : i == 3 ? -1 : 0);
                BlockHitResult wall = e.level().clip(new ClipContext(mid, mid.add(out.scale(.7)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
                if (wall.getType() != HitResult.Type.MISS && !wall.isInside()) {
                    face = v(out.scale(-1));
                    at = v(wall.getLocation().subtract(here));
                    way = new Vector3f(0, caster.getY() > caster.yo ? .8f : -.8f, 0);
                    break;
                }
            }
        }
        spill(e, ps, b, view, at, face, way, 1.05f * k, age, e.state() == 1 ? 0 : ramp(age, 5, 10));
        ps.pushPose();
        ps.translate(at.x, at.y, at.z);
        HollowArt.flecks(ps, b, 22, .9f, 0, 1.1f, .09f, age, .018f, e.getId() * 5, k);
        ps.popPose();
        if (e.state() == 1 || age < ShadeScene.MELTS + 4) {
            // Going down, or getting up: it closes about them like water
            float t = e.state() == 1 ? e.sinceFlash(pt) / ShadeScene.RISES : age / (ShadeScene.MELTS + 4);
            Vector3f[] flat = HollowArt.flat();
            for (int i = 0; i < 14; i++) {
                float a = i * Mth.TWO_PI / 14 + e.getId(), h = (.35f + .9f * BossMesh.hash(e.getId() + i * 3)) * Mth.sin(Mth.clamp(t, 0, 1) * Mth.PI), r = .55f + .35f * t;
                Vector3f d = new Vector3f(Mth.cos(a), 0, Mth.sin(a));
                BossMesh.horn(Dark.plain(b), ps.last(), new Vector3f(d).mul(r).add(at), new Vector3f(d).mul(.35f).add(0, 1, 0).normalize(), new Vector3f(d).mul(.5f), h, .10f, 5, 5, Dark.TENDRIL, Dark.BLACK, HollowArt.FULL);
            }
            HollowArt.ring(ps, lights, new Vector3f(at).add(0, .05f, 0), flat[0], flat[1], 1 + 2.4f * t, .04f, .7f * (1 - Math.min(1, t)));
        }
    }

    // ---------------------------------------------------------------- Undying

    /** Their shadow is darker than it should be, lies the wrong way, and has its eyes open. */
    private void wake(ShadeScene e, PoseStack ps, SceneBuffers b, WaterMesh.View view, Vec3 here, float age, float pt) {
        LivingEntity caster = e.caster();
        if (caster == null || caster.isInvisible()) {
            return;
        }
        double drop = UmbraSceneRenderer.drop(caster);
        if (drop > 3) {
            return;
        }
        float k = ramp(age, 0, 14) * (1 - ramp(age, e.getLife() - 30, e.getLife())), slow = age * .006f, tall = caster.getBbHeight();
        Vec3 way = new Vec3(Mth.cos(slow), 0, Mth.sin(slow));
        Vector3f at = v(caster.getPosition(pt).subtract(here).subtract(0, drop - .012, 0));
        ps.pushPose();
        ps.translate(at.x, at.y, at.z);
        VoidBodies.draw(caster, pt, ps, b, Dark.left(Dark.BLACK, k), 0, VoidBodies.cast(way, 1, 1.15f));
        Vector3f on = v(way), side = new Vector3f(on.z, 0, -on.x);
        float blink = Mth.clamp(Math.abs((age + e.getId() * 7) % 100 - 70) / 2, 0, 1);
        VoidBodies.points(ps, lights, new Vector3f(on).mul(tall * 1.02f).add(0, .06f, 0), side, on, .13f, .06f, k * blink, .95f);
        ps.popPose();
        HollowArt.flecks(ps, b, 14, .8f, 0, 1.2f, .07f, age, .010f, e.getId() * 3, k);
    }

    // ---------------------------------------------------------------- Harrow

    private void harrow(ShadeScene e, PoseStack ps, SceneBuffers b, WaterMesh.View view, Vec3 here, float age, float pt) {
        LivingEntity caster = e.caster(), victim = e.victim();
        float since = e.sinceFlash(pt), size = caster == null ? 1 : caster.getBbHeight() / 1.8f;
        if (age < 13 && e.state() == 0) {
            // How they came: too quick to be seen
            Vec3 from = e.from(), to = e.to(), go = to.subtract(from);
            int n = Math.max(3, (int) (go.length() / 2.2));
            for (int i = 0; i < n; i++) {
                float t = (i + .3f) / n;
                HollowSceneRenderer.shade(ps, b, view, v(from.add(go.scale(t)).subtract(here)), v(go.normalize()), 1.8f * size, 2.2f, (.35f + .4f * t) * (1 - ramp(age, 2 + 5 * t, 13)));
            }
        }
        if (caster != null && e.state() == 0 && !UmbraSceneRenderer.own(caster)) {
            // The ink that comes off them, left behind: thin, or it would hide the one they drag
            Vec3 at = caster.getPosition(pt).subtract(here), go = new Vec3(caster.getX() - caster.xo, caster.getY() - caster.yo, caster.getZ() - caster.zo);
            for (int i = 0; i < 9; i++) {
                float t = (age * .07f + i * .111f) % 1;
                Vector3f p = v(at.subtract(go.scale(.6 + t * 3.6)).add(0, 1.15 * size, 0)).add((BossMesh.hash(i * 3) - .5f) * .7f, (BossMesh.hash(i * 5) - .5f) * .9f, (BossMesh.hash(i * 7) - .5f) * .7f);
                UmbraSceneRenderer.puff(ps, b, view, p, (.6f + .9f * t) * size, i + t, e.getId() + i * 11, .55f * Mth.sin(t * Mth.PI) * Math.min(1, (float) go.length() * 2));
            }
        }
        if (e.state() == 1 && since < ShadeScene.TOSS) {
            Vector3f foot = v(e.from().subtract(here));
            column(ps, b, foot, new Vector3f(0, .5f, 0), .22f * (1 - since / ShadeScene.TOSS));
        }
        if (e.state() == 2) {
            // Straight down, a line of black after them
            float over = victim == null ? 3 : victim.getBbHeight() + 1.7f * size;
            Vector3f top = v(e.to().add(0, over + 2.7, 0).subtract(here));
            column(ps, b, new Vector3f(0, over + 1.2f, 0), top, .26f);
            for (int i = 0; i < 5; i++) {
                // And the air parted about them
                float a = i * 1.257f + .4f;
                Vector3f p = new Vector3f(Mth.cos(a) * .95f, over * (.1f + .15f * i), Mth.sin(a) * .95f);
                HollowArt.edge(ps, lights, view, p, new Vector3f(p).add(0, 5 + i, 0), .022f, .6f);
            }
        }
        if (e.state() == 3) {
            broken(e, ps, b, v(e.from().subtract(here)), since);
        }
    }

    /** A line of black from {@code a} to {@code z}, drawn to a point at {@code z}; and to a shorter one below {@code a}, never cut flat. */
    private static void column(PoseStack ps, SceneBuffers b, Vector3f a, Vector3f z, float r) {
        Vector3f way = new Vector3f(z).sub(a);
        float len = way.length();
        if (len > .1f && r > .01f) {
            BossMesh.horn(Dark.plain(b), ps.last(), a, way.div(len), new Vector3f(), len, r, 8, 6, Dark.look(.5f, 0, 0, 1), Dark.BLACK, HollowArt.FULL);
            BossMesh.horn(Dark.plain(b), ps.last(), a, way.negate(new Vector3f()), new Vector3f(), Math.min(1.2f, len * .4f), r, 8, 4, Dark.BLACK, Dark.BLACK, HollowArt.FULL);
        }
    }

    /** Where they were driven into the ground: cracks, splinters of it standing, a ring that runs out. */
    private void broken(ShadeScene e, PoseStack ps, SceneBuffers b, Vector3f at, float since) {
        int seed = e.getId() * 23;
        float open = Mth.clamp(since / 3, 0, 1), stays = 1 - ramp(since, ShadeScene.BROKEN - 24, ShadeScene.BROKEN);
        for (int i = 0; i < 20; i++) {
            float a = i * Mth.TWO_PI / 20 + BossMesh.hash(seed + i) * .3f, r = (2.4f + 4 * BossMesh.hash(seed + i * 3)) * open;
            UmbraSceneRenderer.crack(ps, b, new Vector3f(Mth.cos(a) * .4f, .03f, Mth.sin(a) * .4f).add(at), new Vector3f(Mth.cos(a) * r, .03f, Mth.sin(a) * r).add(at), 10, .24f, .095f * stays, seed + i * 5);
        }
        for (int i = 0; i < 16; i++) {
            float a = i * 2.39996f, r = 1.4f + 1.7f * BossMesh.hash(seed + i * 7), h = (.4f + 1.0f * BossMesh.hash(seed + i * 11)) * open * stays;
            Vector3f d = new Vector3f(Mth.cos(a), 0, Mth.sin(a));
            BossMesh.horn(Dark.plain(b), ps.last(), new Vector3f(d).mul(r).add(at).add(0, -.1f, 0), new Vector3f(d).mul(.75f).add(0, 1, 0).normalize(), new Vector3f(), h, .13f, 4, 1, Dark.look(.4f, 0, 0, 1), Dark.BLACK, HollowArt.FULL);
        }
        Puddle.spill(ps, b, at, UP, new Vector3f(), 1.7f * open * stays, since, seed);
        if (since < 10) {
            Vector3f[] flat = HollowArt.flat();
            float r = 1 + since * 1.1f;
            BossMesh.annulus(Dark.plain(b), ps.last(), new Vector3f(at).add(0, .08f, 0), flat[0], flat[1], r, r + .6f * (1 - since / 10), 64, 1, 0, 0, Dark.BLACK, Dark.BLACK, HollowArt.FULL, true);
            HollowArt.ring(ps, lights, new Vector3f(at).add(0, .1f, 0), flat[0], flat[1], r + .6f, .06f, 1 - since / 10);
        }
        ps.pushPose();
        ps.translate(at.x, at.y, at.z);
        HollowArt.flecks(ps, b, 70, 3.2f, 0, 4, .24f, since, .05f, seed, 1 - ramp(since, 8, 30));
        ps.popPose();
    }

    // ---------------------------------------------------------------- Marionette

    private void puppet(ShadeScene e, PoseStack ps, SceneBuffers b, Vec3 here, float age, float pt) {
        LivingEntity caster = e.caster(), victim = e.victim();
        if (caster == null || victim == null) {
            return;
        }
        float in = ramp(age, 0, 6), w = victim.getBbWidth(), h = victim.getBbHeight();
        Vec3 at = victim.getPosition(pt).subtract(here);
        Vector3f hand = v(UmbraScene.palm(caster, pt).subtract(here)), foot = v(at);
        float yaw = Mth.rotLerp(pt, victim.yBodyRotO, victim.yBodyRot) * Mth.DEG_TO_RAD;
        Vector3f left = new Vector3f(Mth.cos(yaw), 0, Mth.sin(yaw));
        // Five threads: the head, the hands, the feet
        float[][] ties = {{0, .98f}, {.62f, .62f}, {-.62f, .62f}, {.24f, .06f}, {-.24f, .06f}};
        for (int i = 0; i < ties.length; i++) {
            Vector3f tie = new Vector3f(left).mul(ties[i][0] * w).add(0, ties[i][1] * h, 0).add(foot), way = new Vector3f(tie).sub(hand);
            float len = way.length(), slack = .035f * len * (1 - .8f * Math.min(1, (float) e.getPosition(1).distanceTo(e.getPosition(0)) * 2));
            Vector3f[] pts = new Vector3f[17];
            float[] thick = new float[17];
            for (int j = 0; j < 17; j++) {
                float t = j / 16f * in, bow = Mth.sin(t * Mth.PI);
                pts[j] = new Vector3f(hand).lerp(tie, t).add(.05f * bow * Mth.sin(age * .5f + i * 2 + t * 9), -slack * bow, .05f * bow * Mth.cos(age * .43f + i + t * 8));
                thick[j] = .013f + .010f * t;
            }
            BoneRender.sweep(Dark.plain(b), ps.last(), pts, thick, 4, HollowArt.FULL, Dark.look(.55f, 0, 0, 1));
        }
        // Their shadow, not under them: drawn out over the ground to whoever has it
        BlockHitResult ground = e.level().clip(new ClipContext(victim.getPosition(pt).add(0, .3, 0), victim.getPosition(pt).subtract(0, 14, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, victim));
        if (ground.getType() != HitResult.Type.MISS) {
            Vec3 to = caster.getPosition(pt).subtract(victim.getPosition(pt)).multiply(1, 0, 1);
            double far = to.length();
            if (far > .5) {
                Vector3f on = v(ground.getLocation().subtract(here));
                ps.pushPose();
                ps.translate(on.x, on.y + .012f, on.z);
                VoidBodies.draw(victim, pt, ps, b, Dark.left(Dark.BLACK, in), 0, VoidBodies.cast(to.normalize(), 1, (float) Math.min(4.5, far / Math.max(.6, h)) * in));
                ps.popPose();
            }
        }
        if (e.state() == 1) {
            column(ps, b, new Vector3f(foot).add(0, h, 0), new Vector3f(foot).add(0, h + 4, 0), .16f * Mth.sin(Mth.clamp(e.sinceFlash(pt) / 12, 0, 1) * Mth.PI));
        }
    }

    // ---------------------------------------------------------------- Possession

    private void possess(ShadeScene e, PoseStack ps, SceneBuffers b, WaterMesh.View view, Vec3 here, float age, float pt) {
        LivingEntity caster = e.caster(), victim = e.victim();
        if (caster == null || victim == null) {
            return;
        }
        if (e.state() == 0) {
            float t = Mth.clamp(age / ShadeScene.GOES_IN, 0, 1);
            Vec3 way = e.to().subtract(e.from()).multiply(1, 0, 1);
            spill(e, ps, b, view, v(e.from().lerp(e.to(), t).subtract(here)), UP, way.lengthSqr() < .01 ? new Vector3f() : v(way.normalize()), .85f, age, 1);
            HollowSceneRenderer.shade(ps, b, view, v(e.from().subtract(here)), v(way.lengthSqr() < .01 ? new Vec3(0, 0, 1) : way.normalize()), caster.getBbHeight(), .4f, .8f * (1 - t));
            return;
        }
        // The only thing that tells: the shadow at their feet is someone else's
        double drop = UmbraSceneRenderer.drop(victim);
        if (drop < 3) {
            float yaw = Mth.rotLerp(pt, caster.yBodyRotO, caster.yBodyRot) * Mth.DEG_TO_RAD;
            Vec3 way = new Vec3(Mth.sin(yaw), 0, -Mth.cos(yaw)).add(Mth.cos(yaw) * .5, 0, Mth.sin(yaw) * .5).normalize();
            Vector3f at = v(victim.getPosition(pt).subtract(here).subtract(0, drop - .014, 0));
            ps.pushPose();
            ps.translate(at.x, at.y, at.z);
            VoidBodies.draw(caster, pt, ps, b, Dark.BLACK, 0, VoidBodies.cast(way, 1, 1.5f));
            Vector3f on = v(way), side = new Vector3f(on.z, 0, -on.x);
            VoidBodies.points(ps, lights, new Vector3f(on).mul(caster.getBbHeight() * 1.33f).add(0, .06f, 0), side, on, .16f, .07f, 1, .9f);
            ps.popPose();
        }
        HollowArt.flecks(ps, b, UmbraSceneRenderer.own(caster) ? 8 : 24, .8f, 0, 2.1f, .08f, age, .012f, e.getId() * 5, 1);
    }

    // ---------------------------------------------------------------- dashed against something

    private void dashed(ShadeScene e, PoseStack ps, SceneBuffers b, Vec3 here, float pt) {
        float since = e.sinceDashed(pt);
        if (since < 0 || since > 9) {
            return;
        }
        Vector3f at = v(e.dashedAt().subtract(here));
        float k = 1 - since / 9;
        int seed = e.getId() + (int) (e.dashedAt().x * 31);
        for (int i = 0; i < 9; i++) {
            float a = i * Mth.TWO_PI / 9 + BossMesh.hash(seed + i), tilt = (BossMesh.hash(seed + i * 3) - .5f) * 2;
            Vector3f d = new Vector3f(Mth.cos(a), tilt, Mth.sin(a)).normalize();
            BossMesh.horn(Dark.plain(b), ps.last(), at, d, new Vector3f(), (.7f + 1.2f * BossMesh.hash(seed + i * 5)) * Math.min(1, since * .5f + .3f), .10f * k + .01f, 4, 1, Dark.BLACK, Dark.BLACK, HollowArt.FULL);
        }
        ps.pushPose();
        ps.translate(at.x, at.y, at.z);
        HollowArt.flecks(ps, b, 34, 1.1f, -.9f, 1.9f, .16f, since, .08f, seed, k);
        ps.popPose();
    }
}
