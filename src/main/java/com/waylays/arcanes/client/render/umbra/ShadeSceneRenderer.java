package com.waylays.arcanes.client.render.umbra;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.EntityModel;
import org.joml.Matrix4f;
import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.WaterViews;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.entity.umbra.ShadeScene;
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

/** Draws shadows at work ({@link ShadeScene}): the spill and what it leaves, the way down from the sky. The bodies they have: {@link ShadeClient}. */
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

    /** Where {@code at} is, from {@code here}, if what lies there is to be seen: over the snow. */
    private static Vector3f laid(ShadeScene e, Vec3 at, Vec3 here) {
        return v(at.subtract(here).add(0, ShadeScene.snow(e.level(), at), 0));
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
                Vector3f up = v(s.up), at = v(s.at.subtract(here)).add(new Vector3f(up).mul((float) s.over));
                Puddle.blot(ps, b, at, up, (float[]) s.shape, k, s.seed);
                float h = BossMesh.hash(s.seed * 5);
                if (e.getKind() == ShadeScene.Kind.HARROW && h > .45f && old < 40) {
                    // Where someone was dragged, the ground bristles behind them
                    float high = (.25f + 1.0f * (h - .45f)) * ramp(old, 1, 4) * (1 - ramp(old, 18 + 14 * h, 40));
                    Vector3f lean = new Vector3f(BossMesh.hash(s.seed + 1) - .5f, 0, BossMesh.hash(s.seed + 2) - .5f).add(up).normalize();
                    BossMesh.horn(Dark.plain(b), ps.last(), at, lean, new Vector3f(), high, .05f + .05f * high, 4, 2, Dark.look(.4f, 0, 0, 1), Dark.BLACK, HollowArt.FULL);
                }
            }
        }
    }

    // ---------------------------------------------------------------- Shadow Pool

    /**
     * The spill itself at {@code at}, on what faces {@code face}, going {@code way} (one long) along it, and in it the shape of {@code who} is it:
     * their own, crawling, its head before it; {@code k} (0 to 1) of it there, its eyes open by {@code seen}.
     */
    private void spill(ShadeScene e, LivingEntity who, PoseStack ps, SceneBuffers b, WaterMesh.View view, Vector3f at, Vector3f face, Vector3f way, float k, float age, float seen, float pt) {
        float flow = Mth.lerp(pt, e.flowO, e.flow), r = Mth.lerp(flow, 1.05f, .82f) * k, size = 1.30f * k;
        // As it runs the black falls behind, and the shape comes out of it, head first
        Vector3f mid = new Vector3f(way).mul(-.42f * flow * k).add(at);
        Puddle.spill(ps, b, mid, face, new Vector3f(way).mul(Math.max(.021f, .9f * flow)), r, age, e.getId());
        Puddle.ripple(ps, lights, mid, face, r, age, seen);
        Puddle.tatters(ps, b, mid, face, way, r, flow, age, e.getId() * 3);
        Puddle.licks(ps, b, mid, face, way, r, flow, age, e.getId() * 7);
        if (k < .05f || who.isInvisible()) {
            return;
        }
        float yaw = Mth.rotLerp(pt, who.yBodyRotO, who.yBodyRot) * Mth.DEG_TO_RAD;
        Vector3f on = new Vector3f(way).mul(.12f).add(new Vector3f(face).mul(.045f)).add(at);
        ps.pushPose();
        ps.translate(on.x, on.y, on.z);
        Vector3f skull = VoidBodies.draw(who, pt, ps, b, Dark.BLACK, 0, VoidBodies.pressed(yaw, face, way, size), false, null);
        if (seen > .03f) {
            float blink = Mth.clamp(Math.abs((age + e.getId() * 13) % 90 - 60) / 2, 0, 1);
            VoidBodies.lying(ps, lights, skull == null ? new Vector3f(way).mul(.5f * size) : skull, face, way, new Vector3f(view.eye()).sub(on), size, seen * blink, 1);
        }
        ps.popPose();
    }

    /** Which way the shape in the spill lies, on flat ground. */
    private static Vector3f heading(ShadeScene e, LivingEntity who, float pt) {
        float yaw = (Float.isNaN(e.heading) ? who.yBodyRot : Mth.rotLerp(pt, e.headingO, e.heading)) * Mth.DEG_TO_RAD;
        return new Vector3f(-Mth.sin(yaw), 0, Mth.cos(yaw));
    }

    private void pool(ShadeScene e, PoseStack ps, SceneBuffers b, WaterMesh.View view, Vec3 here, float age, float pt) {
        LivingEntity caster = e.caster();
        if (e.undying()) {
            undying(e, ps, b, view, here, age, pt);
        }
        if (caster == null || e.state() == 2) {
            return;
        }
        float k = e.state() == 1 ? 1 - ramp(e.sinceFlash(pt), 2, ShadeScene.RISES + 3) : ramp(age, 0, ShadeScene.MELTS);
        double drop = UmbraSceneRenderer.drop(caster);
        Vector3f at = laid(e, caster.getPosition(pt).subtract(0, drop < 1.2 ? drop : 0, 0), here), way = heading(e, caster, pt);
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
                    way = new Vector3f(0, caster.getY() > caster.yo ? 1 : -1, 0);
                    break;
                }
            }
        }
        spill(e, caster, ps, b, view, at, face, way, k, age, e.state() == 1 ? 0 : ramp(age, 5, 10), pt);
        ps.pushPose();
        ps.translate(at.x, at.y, at.z);
        HollowArt.flecks(ps, b, 22, .9f, 0, 1.1f, .09f, age, .018f, e.getId() * 5, k);
        ps.popPose();
        if (e.state() == 1 || age < ShadeScene.MELTS + 4) {
            // Going down, or getting up: it closes about them like water
            float t = e.state() == 1 ? e.sinceFlash(pt) / ShadeScene.RISES : age / (ShadeScene.MELTS + 4);
            Vector3f[] flat = HollowArt.flat();
            if (e.state() == 1) {
                // It is thrown off as they stand, as water is
                for (int i = 0; i < 14; i++) {
                    float a = i * Mth.TWO_PI / 14 + e.getId(), h = (.35f + .75f * BossMesh.hash(e.getId() + i * 3)) * Mth.sin(Mth.clamp(t, 0, 1) * Mth.PI), r = .60f + .55f * t;
                    Vector3f d = new Vector3f(Mth.cos(a), 0, Mth.sin(a));
                    BossMesh.horn(Dark.plain(b), ps.last(), new Vector3f(d).mul(r).add(at), new Vector3f(d).mul(.7f).add(0, 1, 0).normalize(), new Vector3f(d).mul(.7f), h, .08f, 5, 5, Dark.TENDRIL, Dark.BLACK, HollowArt.FULL);
                }
            } else {
                // A few ribbons of it up round them, that draw them down, and go down with them
                Puddle.ribbons(ps, b, new Vector3f(at).add(0, -2.2f * caster.getScale() * ramp(t, .35f, .95f), 0), .6f * caster.getScale(), 1.8f * caster.getScale(), Math.min(1, t * 2.6f), 0, age, e.getId());
            }
            HollowArt.ring(ps, lights, new Vector3f(at).add(0, .05f, 0), flat[0], flat[1], 1 + 2.4f * t, .04f, .7f * (1 - Math.min(1, t)));
        }
    }

    /** Where someone should have died: their shadow stands up in their place, and looks. And where they get up: the ground is broken open. */
    private void undying(ShadeScene e, PoseStack ps, SceneBuffers b, WaterMesh.View view, Vec3 here, float age, float pt) {
        float there = ramp(age, 0, 4) * (1 - ramp(age, 26, 38));
        if (there > .02f) {
            Vector3f at = laid(e, e.from(), here);
            float tall = 2.9f * ramp(age, 0, 7) * (1 - .55f * ramp(age, 24, 38));
            HollowSceneRenderer.shade(ps, b, view, at, new Vector3f(0, 0, 1), tall, 0, there);
            HollowSceneRenderer.shade(ps, b, view, at, new Vector3f(0, 0, 1), tall * .97f, 0, there);
            Vector3f to = new Vector3f(view.eye()).sub(at).mul(1, 0, 1);
            to = to.lengthSquared() < 1.0E-4f ? new Vector3f(0, 0, 1) : to.normalize();
            Vector3f side = new Vector3f(0, 1, 0).cross(to);
            VoidBodies.points(ps, lights, new Vector3f(at).add(0, tall * .89f, 0).add(to.mul(.12f)), side, UP, .13f, .080f, ramp(age, 5, 9), there);
            Puddle.spill(ps, b, at, UP, new Vector3f(), 1.3f * there, age, e.getId());
            Puddle.ribbons(ps, b, at, .7f, 2.4f, ramp(age, 0, 6), ramp(age, 16, 32), age, e.getId() * 5);
            for (int i = 0; i < 7; i++) {
                float a = i * .898f + age * .02f, t = (age * .03f + i * .143f) % 1;
                UmbraSceneRenderer.puff(ps, b, view, new Vector3f(Mth.cos(a) * (.5f + .6f * t), .2f + 2.2f * t, Mth.sin(a) * (.5f + .6f * t)).add(at), 1 + t, i + t, e.getId() + i * 7, .8f * Mth.sin(t * Mth.PI) * there);
            }
            if (age < 12) {
                Vector3f[] flat = HollowArt.flat();
                HollowArt.ring(ps, lights, new Vector3f(at).add(0, .06f, 0), flat[0], flat[1], .8f + age * .55f, .05f, 1 - age / 12);
            }
        }
        float up = e.sinceDashed(pt);
        if (e.state() > 0 && up >= 0 && up < 60) {
            Puddle.crown(ps, b, view.eye(), v(e.dashedAt().subtract(here)), up, 58, 18, 1.5f, 1.9f, e.getId() * 11);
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
        Vector3f at = laid(e, caster.getPosition(pt).subtract(0, drop - .012, 0), here);
        ps.pushPose();
        ps.translate(at.x, at.y, at.z);
        // Now and then it does what they do not: its hands go up
        float beat = age % 190, own = ramp(beat, 110, 122) * (1 - ramp(beat, 150, 162));
        Vector3f skull = VoidBodies.draw(caster, pt, ps, b, Dark.left(Dark.BLACK, k), 0, VoidBodies.cast(way, 1, 1.15f), false, own < .01f ? null : m -> raised(m, own, age));
        float blink = Mth.clamp(Math.abs((age + e.getId() * 7) % 100 - 70) / 2, 0, 1);
        VoidBodies.lying(ps, lights, skull == null ? v(way).mul(tall) : skull, UP, v(way), new Vector3f(view.eye()).sub(at), 1, k * blink, .95f);
        ps.popPose();
        HollowArt.flecks(ps, b, 14, .8f, 0, 1.2f, .07f, age, .010f, e.getId() * 3, k);
    }

    /** Its hands over its head, {@code k} (0 to 1). */
    private static void raised(EntityModel<?> model, float k, float age) {
        if (model instanceof HumanoidModel<?> m) {
            m.rightArm.xRot = Mth.lerp(k, m.rightArm.xRot, 0);
            m.leftArm.xRot = Mth.lerp(k, m.leftArm.xRot, 0);
            m.rightArm.zRot = Mth.lerp(k, m.rightArm.zRot, 2.5f + .18f * Mth.sin(age * .31f));
            m.leftArm.zRot = Mth.lerp(k, m.leftArm.zRot, -2.5f + .18f * Mth.sin(age * .27f));
            if (model instanceof PlayerModel<?> p) {
                p.rightSleeve.copyFrom(p.rightArm);
                p.leftSleeve.copyFrom(p.leftArm);
            }
        }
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
        if (caster != null && !UmbraSceneRenderer.own(caster) && !(e.state() == 1 && since > ShadeScene.TOSS - 4) && (e.state() < 3 || since < 34)) {
            cloak(e, caster, ps, b, here, age, since, size, pt);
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
            broken(e, ps, b, view, laid(e, e.from(), here), since);
        }
    }

    /** A cloak at a pace no cloth would bear: it is told of no more than it can, or it would be drawn out for ever behind them. */
    private static final class Worn {
        private static final double MOST = .42;
        final Cloak cloth;
        Vec3 last, felt = Vec3.ZERO;
        long now = Long.MIN_VALUE;

        Worn(Cloak cloth) {
            this.cloth = cloth;
        }

        void go(long time, Vec3 at) {
            if (time <= now) {
                return;
            }
            if (last != null) {
                Vec3 went = at.subtract(last).scale(1.0 / Math.min(4, time - now));
                double far = went.length();
                felt = felt.add(far > 6 ? Vec3.ZERO : went.scale(Math.min(4, time - now) * Math.min(1, MOST / Math.max(1.0E-4, far))));
            }
            last = at;
            now = time;
        }
    }

    /** What they wear while they are at it: a great torn cloak, that takes the wind of their way. */
    private static void cloak(ShadeScene e, LivingEntity caster, PoseStack ps, SceneBuffers b, Vec3 here, float age, float since, float size, float pt) {
        if (!(e.cache instanceof Worn)) {
            e.cache = new Worn(new Cloak(e.getId() * 3));
        }
        Worn worn = (Worn) e.cache;
        float turned = e.state() < 3 ? ShadeClient.leaning(e, caster, pt) : 0, yaw = Mth.rotLerp(pt, caster.yRotO, caster.getYRot()) * Mth.DEG_TO_RAD, body = Mth.rotLerp(pt, caster.yBodyRotO, caster.yBodyRot) * Mth.DEG_TO_RAD, high = caster.getBbHeight() * .5f;
        Matrix4f lean = new Matrix4f().translate(0, high, 0).rotate(turned, new Vector3f(Mth.cos(yaw), 0, Mth.sin(yaw))).translate(0, -high, 0);
        Vec3 at = caster.getPosition(pt), off = at.subtract(here);
        worn.go(caster.level().getGameTime(), at);
        worn.cloth.advance(worn.now, worn.felt.x, worn.felt.y, worn.felt.z, body, lean, size, 0, (float) Math.min(6, UmbraSceneRenderer.drop(caster)), 1.3f);
        ps.pushPose();
        ps.translate(off.x, off.y, off.z);
        // It is let down at once; afterwards it is drawn up again, and gone
        worn.cloth.draw(ps, b, pt, e.state() == 3 ? 1 - ramp(since, 14, 34) : ramp(age, 0, 4), Dark.look(.14f, 0, 0, 1));
        ps.popPose();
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
    private void broken(ShadeScene e, PoseStack ps, SceneBuffers b, WaterMesh.View view, Vector3f at, float since) {
        int seed = e.getId() * 23;
        float open = Mth.clamp(since / 3, 0, 1), stays = 1 - ramp(since, ShadeScene.BROKEN - 24, ShadeScene.BROKEN);
        for (int i = 0; i < 20; i++) {
            float a = i * Mth.TWO_PI / 20 + BossMesh.hash(seed + i) * .3f, r = (2.4f + 4 * BossMesh.hash(seed + i * 3)) * open;
            UmbraSceneRenderer.crack(ps, b, new Vector3f(Mth.cos(a) * .4f, .03f, Mth.sin(a) * .4f).add(at), new Vector3f(Mth.cos(a) * r, .03f, Mth.sin(a) * r).add(at), 10, .24f, .095f * stays, seed + i * 5);
        }
        Puddle.crown(ps, b, view.eye(), at, since, ShadeScene.BROKEN, 22, 1.7f, 2.3f, seed);
        Puddle.spill(ps, b, at, UP, new Vector3f(), 1.7f * open * stays, since, seed);
        if (since < 10) {
            Vector3f[] flat = HollowArt.flat();
            float r = 1 + since * 1.1f;
            BossMesh.annulus(Dark.plain(b), ps.last(), new Vector3f(at).add(0, .08f, 0), flat[0], flat[1], r, r + .6f * (1 - since / 10), 64, 1, 0, 0, Dark.BLACK, Dark.BLACK, HollowArt.FULL, true);
            HollowArt.ring(ps, lights, new Vector3f(at).add(0, .1f, 0), flat[0], flat[1], r + .6f, .06f, 1 - since / 10);
        }
        if (since < 26) {
            // What was the ground, and what they were, blown out along it
            float t = since / 26, out = 1 - (1 - t) * (1 - t);
            for (int i = 0; i < 16; i++) {
                float a = i * Mth.TWO_PI / 16 + BossMesh.hash(seed + i) * .4f, r = 1.2f + (3.4f + 1.4f * BossMesh.hash(seed + i * 3)) * out;
                UmbraSceneRenderer.puff(ps, b, view, new Vector3f(Mth.cos(a) * r, .35f + .9f * t * BossMesh.hash(seed + i * 5), Mth.sin(a) * r).add(at), 1.2f + 1.7f * out, i + t * 1.2f, seed + i * 13, 1.1f * (1 - t) * Math.min(1, since / 2));
            }
        }
        ps.pushPose();
        ps.translate(at.x, at.y, at.z);
        HollowArt.flecks(ps, b, 70, 3.2f, 0, 4, .24f, since, .05f, seed, 1 - ramp(since, 8, 30));
        ps.popPose();
    }

    // ---------------------------------------------------------------- Possession

    private void possess(ShadeScene e, PoseStack ps, SceneBuffers b, WaterMesh.View view, Vec3 here, float age, float pt) {
        LivingEntity caster = e.caster(), victim = e.victim();
        if (caster == null || victim == null) {
            return;
        }
        float since = e.sinceFlash(pt), w = victim.getBbWidth(), h = victim.getBbHeight();
        Vector3f body = v(victim.getPosition(pt).subtract(here));
        if (e.state() == 0) {
            float t = Mth.clamp(age / ShadeScene.GOES_IN, 0, 1);
            Vector3f way = heading(e, caster, pt);
            spill(e, caster, ps, b, view, laid(e, e.from().lerp(e.to(), t), here), UP, way, .9f, age, 1, pt);
            HollowSceneRenderer.shade(ps, b, view, v(e.from().subtract(here)), way, caster.getScale() * 1.8f, .4f, .8f * (1 - t));
            // Already it has them by the legs
            Puddle.ribbons(ps, b, body, w, h, .55f * ramp(t, .45f, 1), 0, age, e.getId());
            return;
        }
        boolean own = UmbraSceneRenderer.own(caster);
        if (e.state() == 2) {
            // Out of their back: what still holds the two together is drawn out, and breaks
            Vector3f out = v(caster.getPosition(pt).subtract(here));
            float k = 1 - since / ShadeScene.OUT;
            if (k <= 0) {
                return;
            }
            for (int i = 0; i < 9 && since < 9; i++) {
                float a = i * 2.39996f, r = .10f + .22f * BossMesh.hash(e.getId() + i * 3);
                Vector3f from = new Vector3f(body).add(Mth.cos(a) * r, h * (.45f + .40f * BossMesh.hash(e.getId() + i * 5)), Mth.sin(a) * r), to = new Vector3f(out).add(Mth.cos(a) * r, .5f + 1.1f * BossMesh.hash(e.getId() + i * 7), Mth.sin(a) * r);
                Vector3f mid = new Vector3f(from).lerp(to, .5f).add(0, -.12f * since * BossMesh.hash(e.getId() + i), 0);
                UmbraSceneRenderer.whip(ps, b, from, mid, new Vector3f(from).lerp(to, 1 - ramp(since, 3 + i * .5f, 9)), .055f * (1 - since / 9) + .006f, .10f, age, e.getId() + i * 3, Dark.TENDRIL);
            }
            if (!own) {
                Vector3f way = new Vector3f(out).sub(body);
                HollowSceneRenderer.shade(ps, b, view, out, way.lengthSquared() < 1.0E-4f ? new Vector3f(0, 0, 1) : way.normalize(), caster.getScale() * 1.9f, .9f * k, .85f * k * k);
                Puddle.ribbons(ps, b, out, .6f, 1.8f, 1, 1 - k, age, e.getId());
            }
            Puddle.spill(ps, b, laid(e, caster.getPosition(pt), here), UP, new Vector3f(), .95f * k, age, e.getId());
            return;
        }
        if (!own) {
            // Up round them, and into them
            Puddle.ribbons(ps, b, body, w, h, Mth.lerp(ramp(since, 0, 6), .55f, 1), ramp(since, 7, 17), age, e.getId());
        }
        // The only thing that tells: the shadow at their feet is someone else's
        double drop = UmbraSceneRenderer.drop(victim);
        if (drop < 3) {
            float yaw = Mth.rotLerp(pt, caster.yBodyRotO, caster.yBodyRot) * Mth.DEG_TO_RAD;
            Vec3 way = new Vec3(Mth.sin(yaw), 0, -Mth.cos(yaw)).add(Mth.cos(yaw) * .5, 0, Mth.sin(yaw) * .5).normalize();
            Vector3f at = laid(e, victim.getPosition(pt).subtract(0, drop - .014, 0), here);
            ps.pushPose();
            ps.translate(at.x, at.y, at.z);
            Vector3f skull = VoidBodies.draw(caster, pt, ps, b, Dark.BLACK, 0, VoidBodies.cast(way, 1, 1.5f), false, null);
            float blink = Mth.clamp(Math.abs((age + e.getId() * 11) % 80 - 50) / 2, 0, 1);
            VoidBodies.lying(ps, lights, skull == null ? v(way).mul(2.4f) : skull, UP, v(way), new Vector3f(view.eye()).sub(at), 1.2f, blink, .9f);
            ps.popPose();
            Puddle.spill(ps, b, at, UP, new Vector3f(), Math.min(1.4f, .45f + w * .5f), age, e.getId());
        }
        HollowArt.flecks(ps, b, own ? 8 : 24, .8f, 0, 2.1f, .08f, age, .012f, e.getId() * 5, 1);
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
