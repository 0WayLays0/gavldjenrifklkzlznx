package com.waylays.arcanes.client.render.umbra;

import net.minecraft.client.renderer.RenderType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.WaterViews;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.entity.umbra.HollowScene;
import com.waylays.arcanes.entity.umbra.UmbraScene;
import com.waylays.arcanes.spells.SpellUtil;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Draws the hollow at work ({@link HollowScene}) with its shapes ({@link HollowArt}): hard, black. What it does
 * to a body is drawn in its place (UmbraClient, {@link Incarnate}); what it does to the picture, by {@link VoidSight}.
 */
public class HollowSceneRenderer extends EntityRenderer<HollowScene> {
    /** What light there is: it goes last, over all that is black. */
    private final SceneBuffers lights = SceneBuffers.apart();

    public HollowSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(HollowScene e) {
        return VoidBody.WHITE;
    }

    @Override
    public boolean shouldRender(HollowScene e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(HollowScene e, float entityYaw, float pt, PoseStack ps, MultiBufferSource out, int light) {
        SceneBuffers dark = SceneBuffers.begin();
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, e, pt);
        float age = e.age(pt);
        switch (e.getKind()) {
            case INCARNATE -> incarnate(e, ps, dark, view, age, pt);
            case CUT -> cut(e, ps, dark, lights, view, age);
            case MONOLITH -> monolith(e, ps, dark, lights, view, age, pt);
            case RAIN -> rain(e, ps, dark, lights, age);
            case NOWHERE -> nowhere(e, ps, dark, lights, view, age, pt);
            case DISC -> disc(e, ps, dark, lights, view, age, pt);
            case RAY -> ray(e, ps, dark, lights, view, age, pt);
            case HALO -> halo(e, ps, dark, lights, view, age, pt);
            case OTHER -> other(e, ps, dark, view, pt);
            case PASSAGE -> passage(e, ps, dark, lights, view, age, pt);
        }
        dark.flush(out);
        lights.flush(out);
        super.render(e, entityYaw, pt, ps, out, light);
    }

    private static float ramp(float x, float a, float b) {
        return BossMesh.ramp(x, a, b);
    }

    private static Vector3f v(Vec3 a) {
        return a.toVector3f();
    }

    // ---------------------------------------------------------------- Void Incarnate

    private void incarnate(HollowScene e, PoseStack ps, SceneBuffers b, WaterMesh.View view, float age, float pt) {
        LivingEntity caster = e.caster();
        if (caster == null) {
            return;
        }
        float k = e.turned(pt), size = caster.getBbHeight() / 1.8f;
        boolean own = UmbraSceneRenderer.own(caster);
        if (!own) {
            HollowArt.ink(ps, b, view, size * Incarnate.GRAND, age, k, e.getId() * 3);
        }
        // Flecks of what they were, going up; a gust of them as they go over, or come back
        HollowArt.flecks(ps, b, own ? 22 : 64, (own ? 2.6f : 1.35f) * size, -.6f, 3.2f * size, .12f, age, .012f, e.getId() * 7, k);
        float gust = 1 - Math.abs(k * 2 - 1);
        if (gust > .02f && !own) {
            HollowArt.flecks(ps, b, 90, .9f * size, 0, 2.4f * size, .20f, age, .06f, e.getId() * 11, gust);
        }
        float raised = e.sinceFlash(pt);
        if (e.state() == 0 && raised < 10) {
            // From the hand held out: rings of nothing, one after another, going where it points
            Vector3f at = v(UmbraScene.palm(caster, pt).subtract(e.getPosition(pt))), way = v(e.aim());
            Vector3f[] flat = HollowArt.plane(way);
            for (int i = 0; i < 3; i++) {
                float t = raised - i * 1.6f;
                if (t > 0 && t < 7) {
                    float r = .25f + t * .55f, w = .16f * (1 - t / 7);
                    BossMesh.annulus(Dark.plain(b), ps.last(), new Vector3f(way).mul(.6f + t * 1.5f).add(at), flat[0], flat[1], r, r + w, 48, 1, 0, 0, Dark.BLACK, Dark.BLACK, HollowArt.FULL, true);
                }
            }
        }
    }

    // ---------------------------------------------------------------- Severance

    /** Where the cut runs over the land, a point each of its rays, and which way each lies. */
    private record Scar(List<Vector3f> at, List<Vector3f> up) {}

    private static Scar scar(HollowScene e, Vec3 way, Vec3 side) {
        List<Vector3f> at = new ArrayList<>(), up = new ArrayList<>();
        Vec3 from = e.position();
        int n = 150;
        for (int i = 0; i <= n; i++) {
            double a = (i / (double) n * 2 - 1) * HollowScene.CUT_WIDE;
            Vec3 to = from.add(way.scale(Math.cos(a) * e.getSize())).add(side.scale(Math.sin(a) * e.getSize()));
            BlockHitResult hit = e.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e));
            boolean met = hit.getType() == HitResult.Type.BLOCK;
            at.add(met ? v(hit.getLocation().subtract(from)) : null);
            up.add(met ? new Vector3f(hit.getDirection().getStepX(), hit.getDirection().getStepY(), hit.getDirection().getStepZ()) : new Vector3f(0, 1, 0));
        }
        return new Scar(at, up);
    }

    private void cut(HollowScene e, PoseStack ps, SceneBuffers b, SceneBuffers lights, WaterMesh.View view, float age) {
        Vec3 way = e.aim(), side = way.cross(e.end()).normalize();
        float drawn = ramp(age, 1, HollowScene.FALLS), gone = ramp(age, HollowScene.FALLS, HollowScene.FALLS + 9);
        HollowArt.crescent(ps, b, lights, view, v(way), v(side), e.getSize(), HollowScene.CUT_WIDE, drawn, gone);
        if (age >= HollowScene.FALLS) {
            if (!(e.cache instanceof Scar)) {
                e.cache = scar(e, way, side);
            }
            Scar s = (Scar) e.cache;
            float left = 1 - ramp(age, HollowScene.CUT_LIFE - 40, HollowScene.CUT_LIFE - 2), opened = 1 + 1.6f * (1 - ramp(age, HollowScene.FALLS, HollowScene.FALLS + 10));
            HollowArt.line(ps, b, s.at, s.up, .10f, left * opened);
        }
        // Those it went through: the same line across them, for a moment
        float on = 1 - ramp(age, HollowScene.FALLS + 6, HollowScene.FALLS + 18);
        if (age >= HollowScene.FALLS && on > .01f) {
            for (int id : e.struck()) {
                if (e.level().getEntity(id) instanceof LivingEntity f) {
                    Vec3 mid = f.getBoundingBox().getCenter().subtract(e.position());
                    // On the plane of the cut, as near their middle as it passes
                    mid = mid.subtract(e.end().scale(mid.dot(e.end())));
                    Vector3f at = v(mid), along = v(side).mul((f.getBbWidth() * .9f + .55f) * on);
                    ps.pushPose();
                    BossMesh.horn(Dark.plain(b), ps.last(), at, new Vector3f(along).normalize(), new Vector3f(), along.length(), .05f * on + .01f, 4, 1, Dark.BLACK, Dark.BLACK, HollowArt.FULL);
                    BossMesh.horn(Dark.plain(b), ps.last(), at, new Vector3f(along).normalize().negate(), new Vector3f(), along.length(), .05f * on + .01f, 4, 1, Dark.BLACK, Dark.BLACK, HollowArt.FULL);
                    ps.translate(at.x, at.y, at.z);
                    HollowArt.flecks(ps, b, 16, .7f, -.5f, 1.4f, .13f, age, .05f, id * 3, on);
                    ps.popPose();
                }
            }
        }
    }

    // ---------------------------------------------------------------- Monolith

    /** The ring round it where no spell is cast, laid on the land. */
    private static Scar round(HollowScene e) {
        List<Vector3f> at = new ArrayList<>(), up = new ArrayList<>();
        int n = 128;
        for (int i = 0; i <= n; i++) {
            double a = i * Math.PI * 2 / n;
            Vec3 p = SpellUtil.groundAt(e.level(), e.position().add(Math.cos(a) * HollowScene.SILENCED, .1, Math.sin(a) * HollowScene.SILENCED), 4, 1).subtract(e.position());
            at.add(v(p));
            up.add(new Vector3f(0, 1, 0));
        }
        return new Scar(at, up);
    }

    private void monolith(HollowScene e, PoseStack ps, SceneBuffers b, SceneBuffers lights, WaterMesh.View view, float age, float pt) {
        float since = e.sinceFlash(pt), fall = Mth.clamp(age / HollowScene.FALL, 0, 1), high = (1 - fall * fall) * 46;
        Vec3 aim = e.aim(), end = e.end();
        boolean toppled = end.lengthSqr() > .5;
        float yaw = (float) Mth.atan2(aim.x, aim.z), tip = 0, gone = e.state() == 2 ? ramp(since, 0, HollowScene.GONE) : 0;
        if (toppled) {
            // It turns its nearer face to where it is to fall, and goes over: slowly, then all at once
            float to = (float) Mth.atan2(end.x, end.z), t = e.state() == 1 ? Mth.clamp(since / HollowScene.TOPPLE, 0, 1) : 1, turn = Mth.wrapDegrees((to - yaw) * Mth.RAD_TO_DEG);
            if (Math.abs(turn) > 90) {
                yaw += Mth.PI;
                turn = Mth.wrapDegrees((to - yaw) * Mth.RAD_TO_DEG);
            }
            yaw += turn * Mth.DEG_TO_RAD * Math.min(1, t * 2.2f);
            tip = Mth.HALF_PI * t * t * t;
        }
        int seed = e.getId() * 19;
        if (fall < 1) {
            // Under it as it comes, the place it is to stand
            Vector3f[] flat = HollowArt.flat();
            HollowArt.ring(ps, lights, new Vector3f(0, .06f, 0), flat[0], flat[1], HollowScene.STRUCK * fall, .06f, fall);
        }
        ps.pushPose();
        ps.mulPose(Axis.YP.rotation(yaw));
        float half = HollowScene.THICK * .5f;
        ps.translate(0, high, half);
        ps.mulPose(Axis.XP.rotation(tip));
        ps.translate(0, 0, -half);
        // Its end: it closes on itself, sides first, to a line, to nothing
        float w = HollowScene.WIDE * (1 - ramp(gone, 0, .7f)), t = HollowScene.THICK * (1 - ramp(gone, .35f, .8f)), h = HollowScene.HIGH * (1 - ramp(gone, .7f, 1));
        if (gone < 1) {
            HollowArt.slab(ps, b, lights, view(view, yaw, high, tip, half), Math.max(.03f, w), Math.max(.03f, h), Math.max(.03f, t), 1);
        }
        ps.popPose();
        if (age >= HollowScene.FALL) {
            float landed = age - HollowScene.FALL, stays = e.state() == 2 ? 1 - gone : 1;
            // The ground broken by it
            for (int i = 0; i < 15; i++) {
                float a = i * Mth.TWO_PI / 15 + HollowArt.hash(seed + i) * .4f, r = (2.2f + 3.6f * HollowArt.hash(seed + i * 3)) * Mth.clamp(landed / 3, 0, 1);
                UmbraSceneRenderer.crack(ps, b, new Vector3f(Mth.cos(a) * .6f, .02f, Mth.sin(a) * .6f), new Vector3f(Mth.cos(a) * r, .02f, Mth.sin(a) * r), 9, .22f, .075f * stays, seed + i * 5);
            }
            if (landed < 9) {
                Vector3f[] flat = HollowArt.flat();
                float r = 1.5f + landed * 1.5f;
                BossMesh.annulus(Dark.plain(b), ps.last(), new Vector3f(0, .09f, 0), flat[0], flat[1], r, r + .5f * (1 - landed / 9), 64, 1, 0, 0, Dark.BLACK, Dark.BLACK, HollowArt.FULL, true);
                HollowArt.flecks(ps, b, 70, 3.4f, 0, 3.2f, .3f, landed, .09f, seed + 3, 1 - landed / 9);
            }
            if (!(e.cache instanceof Scar)) {
                e.cache = round(e);
            }
            Scar s = (Scar) e.cache;
            HollowArt.line(ps, b, s.at, s.up, .07f, ramp(landed, 2, 10) * (e.state() == 0 ? 1 : 1 - ramp(since, 0, 8)));
            // Near it, all that is loose goes up
            HollowArt.flecks(ps, b, 90, 5.5f, 0, 7, .13f, age, .007f, seed, stays * ramp(landed, 0, 20));
        }
    }

    /** The eye as the slab sees it, turned and tipped as it is. */
    private static WaterMesh.View view(WaterMesh.View view, float yaw, float high, float tip, float half) {
        Vector3f eye = new Vector3f(view.eye()).rotateY(-yaw).sub(0, high, half).rotateX(-tip).add(0, 0, half);
        return new WaterMesh.View(view.camera(), eye);
    }

    // ---------------------------------------------------------------- Black Rain

    private void rain(HollowScene e, PoseStack ps, SceneBuffers b, SceneBuffers lights, float age) {
        int last = e.getLife();
        float over = last + HollowScene.DROP, open = ramp(age, 0, 9) * (1 - ramp(age, over, over + 9));
        Vector3f[] flat = HollowArt.flat();
        HollowArt.hole(ps, b, lights, new Vector3f(0, HollowScene.SKY, 0), flat[0], flat[1], (e.getSize() + .7f) * open, .09f, open);
        if (!(e.cache instanceof Map<?, ?>)) {
            e.cache = new HashMap<Integer, Vector3f>();
        }
        @SuppressWarnings("unchecked")
        Map<Integer, Vector3f> feet = (Map<Integer, Vector3f>) e.cache;
        int to = e.fallen(age + 1), from = Math.max(0, e.fallen(age - HollowScene.DROP - HollowScene.STANDS - 9));
        feet.keySet().removeIf(i -> i < from);
        for (int i = from; i < to; i++) {
            Vector3f foot = feet.computeIfAbsent(i, k -> v(e.needle(k).subtract(e.position())));
            float t = age - (float) i / HollowScene.NEEDLES, landed = t - HollowScene.DROP;
            if (t < 0) {
                continue;
            }
            int seed = e.getId() * 3 + i * 5;
            float tall = 1.3f + 1.7f * HollowArt.hash(seed + 2);
            if (landed < 0) {
                float q = t / HollowScene.DROP;
                HollowArt.needle(ps, b, new Vector3f(foot).add(0, (HollowScene.SKY - foot.y) * (1 - q * (.35f + .65f * q)), 0), tall * 2.2f, .05f, seed);
            } else {
                // It stands where it struck; then goes, from its foot up
                float left = 1 - ramp(landed, HollowScene.STANDS - 4, HollowScene.STANDS + 6);
                HollowArt.needle(ps, b, new Vector3f(foot).add(0, -.35f + (1 - left) * 1.6f, 0), tall * left * (1 + .25f * Math.max(0, 1 - landed / 3)), .055f * left + .006f, seed);
            }
        }
        HollowArt.flecks(ps, b, 60, e.getSize(), 0, 6, .12f, age, .010f, e.getId() * 13, open);
    }

    // ---------------------------------------------------------------- Nowhere

    private void nowhere(HollowScene e, PoseStack ps, SceneBuffers b, SceneBuffers lights, WaterMesh.View view, float age, float pt) {
        LivingEntity caster = e.caster();
        if (caster == null || UmbraSceneRenderer.own(caster)) {
            return;
        }
        // Where they were: a hole as tall as they are, shut to a line, to nothing
        if (age < 9) {
            Vector3f at = v(e.end().subtract(e.getPosition(pt)));
            float shut = ramp(age, 0, 6), tall = caster.getBbHeight() * (1 - ramp(age, 6, 9)), mid = at.y + caster.getBbHeight() * .5f;
            Vector3f to = new Vector3f(view.eye()).sub(at).mul(1, 0, 1), side = to.lengthSquared() < 1.0E-4f ? new Vector3f(1, 0, 0) : to.cross(0, 1, 0).normalize();
            float w = caster.getBbWidth() * .55f * (1 - shut) + .012f;
            Vector3f s = new Vector3f(side).mul(w);
            BossMesh.quad2(Dark.plain(b), ps.last(), new Vector3f(at.x, mid - tall * .5f, at.z).sub(s), new Vector3f(at.x, mid - tall * .5f, at.z).add(s), new Vector3f(at.x, mid + tall * .5f, at.z).add(s),
                    new Vector3f(at.x, mid + tall * .5f, at.z).sub(s), 0, 0, 1, 0, 1, 1, 0, 1, Dark.BLACK, Dark.BLACK, HollowArt.FULL);
            HollowArt.edge(ps, lights, view, new Vector3f(at.x, mid - tall * .5f, at.z), new Vector3f(at.x, mid + tall * .5f, at.z), .05f, ramp(age, 3, 7) * (1 - ramp(age, 7, 9)));
        }
        // And their shadow, going about with no one to cast it
        if (caster.onGround()) {
            float k = ramp(age, 3, 9);
            VoidBodies.draw(caster, pt, ps, b, Dark.left(Dark.BLACK, k), 0, VoidBodies.cast(new Vec3(.8, 0, .6), 1, .95f));
        }
    }

    // ---------------------------------------------------------------- Swallowed Light

    private void disc(HollowScene e, PoseStack ps, SceneBuffers b, SceneBuffers lights, WaterMesh.View view, float age, float pt) {
        LivingEntity caster = e.caster();
        if (caster == null) {
            return;
        }
        Vector3f way = v(caster.getViewVector(pt)), at = v(HollowScene.before(caster, pt).subtract(e.getPosition(pt)));
        Vector3f[] flat = HollowArt.plane(way);
        float since = e.sinceFlash(pt), open = ramp(age, 0, 5) * (1 - ramp(age, e.getLife() - 5, e.getLife())), full = Math.min(1, e.swallowed() / 24);
        float r = e.getSize() * open * (1 + .07f * full + .06f * Math.max(0, 1 - since / 5));
        if (UmbraSceneRenderer.own(caster)) {
            // One must see past it: only its rim, thicker the more there is in it
            float w = r * (.05f + .16f * full);
            BossMesh.annulus(Dark.plain(b), ps.last(), at, flat[0], flat[1], r - w, r, 72, 1, 0, 0, Dark.BLACK, Dark.BLACK, HollowArt.FULL, true);
            HollowArt.ring(ps, lights, at, flat[0], flat[1], r, .012f, .8f * open);
        } else {
            HollowArt.hole(ps, b, lights, at, flat[0], flat[1], r, .03f, open);
        }
        // What goes into it: rings of light drawn in to the middle, and gone
        for (int i = 0; i < 2; i++) {
            float t = since - i * 2.5f;
            if (t > 0 && t < 8) {
                HollowArt.ring(ps, lights, new Vector3f(way).mul(.02f).add(at), flat[0], flat[1], r * (1 - t / 8), .03f, 1 - t / 8);
            }
        }
    }

    private void ray(HollowScene e, PoseStack ps, SceneBuffers b, SceneBuffers lights, WaterMesh.View view, float age, float pt) {
        LivingEntity caster = e.caster();
        Vector3f to = v(e.end().subtract(e.getPosition(pt))), from = new Vector3f();
        if (caster != null && UmbraSceneRenderer.own(caster) && age < 4) {
            // Not out of one's own eyes: out of one's hand
            from = v(UmbraScene.palm(caster, pt).subtract(e.getPosition(pt)));
        }
        float t = Mth.clamp(age / e.getLife(), 0, 1), r = e.getSize() * ramp(age, -1, 1) * (1 - t * t * t);
        HollowArt.ray(ps, b, lights, view, from, to, r, age, 1 - t);
        ps.pushPose();
        ps.translate(to.x, to.y, to.z);
        HollowArt.flecks(ps, b, 40, 1 + e.getSize() * 1.6f, -.8f, 2.6f, .22f, age, .06f, e.getId() * 5, 1 - t);
        ps.popPose();
    }

    // ---------------------------------------------------------------- Black Halo

    private void halo(HollowScene e, PoseStack ps, SceneBuffers b, SceneBuffers lights, WaterMesh.View view, float age, float pt) {
        LivingEntity caster = e.caster();
        if (caster == null) {
            return;
        }
        Vec3 here = e.getPosition(pt);
        float there = e.state() == 1 ? 1 - ramp(e.sinceFlash(pt), 0, HollowScene.LEAVING) : ramp(age, 2, HollowScene.COMING), size = caster.getBbHeight() / 1.8f;
        float gone = e.thrown(pt), wide = ramp(gone, 0, .35f), turn = age * .012f + (e.state() == 2 ? e.sinceFlash(pt) * .55f : 0);
        Vector3f at = v(e.haloAt(caster, pt).subtract(here));
        // Upright at their back; laid flat as it leaves, a little aslant
        float yaw = Mth.rotLerp(pt, caster.yBodyRotO, caster.yBodyRot) * Mth.DEG_TO_RAD;
        Vector3f back = new Vector3f(Mth.sin(yaw), 0, -Mth.cos(yaw)), up = new Vector3f(.18f * Mth.cos(yaw), 1, .18f * Mth.sin(yaw)).normalize();
        Vector3f[] flat = HollowArt.plane(new Vector3f(back).lerp(up, wide).normalize());
        float r = Mth.lerp(wide, e.getSize() * size, HollowScene.THROWN_R / 1.5f) * there;
        boolean own = UmbraSceneRenderer.own(caster);
        if (!own || gone > .06f) {
            HollowArt.sun(ps, b, lights, at, flat[0], flat[1], r, turn, .4f + .6f * ramp(age, 8, 20), there);
            if (gone > .06f) {
                // Where it was an instant ago: thinner and thinner rings
                for (int i = 1; i <= 4; i++) {
                    Vector3f was = v(e.haloAt(caster, pt - i * .55f).subtract(here));
                    BossMesh.annulus(Dark.plain(b), ps.last(), was, flat[0], flat[1], r * (1 - .04f * (5 - i)), r, 56, 1, 0, 0, Dark.BLACK, Dark.BLACK, HollowArt.FULL, true);
                }
            } else {
                ps.pushPose();
                ps.translate(at.x, at.y, at.z);
                HollowArt.flecks(ps, b, 26, r * 1.4f, -r, r * 2.6f, .09f, age, .012f, e.getId() * 5, there);
                ps.popPose();
            }
        }
        // The ray that struck last, still through whom it struck
        float since = e.sinceRay(pt);
        if (since >= 0 && since < 7 && e.level().getEntity(e.rayTo()) instanceof LivingEntity f) {
            Vector3f to = v(f.getPosition(pt).add(0, f.getBbHeight() * .6, 0).subtract(here)), way = new Vector3f(to).sub(at);
            Vector3f from = own ? v(UmbraScene.palm(caster, pt).add(0, .55, 0).subtract(here)) : new Vector3f(flat[0]).mul(r * 1.2f * Mth.cos(age)).add(new Vector3f(flat[1]).mul(r * 1.2f * Math.abs(Mth.sin(age)))).add(at);
            to.add(way.normalize(.7f));
            float k = 1 - since / 7;
            HollowArt.ray(ps, b, lights, view, from, to, .055f * k, 12, k);
        }
    }

    // ---------------------------------------------------------------- The Other

    private void other(HollowScene e, PoseStack ps, SceneBuffers b, WaterMesh.View view, float pt) {
        LivingEntity caster = e.caster();
        if (caster != null) {
            Other.draw(e, caster, pt, ps, b, view, e.getPosition(pt));
        }
    }

    // ---------------------------------------------------------------- Passing Shadow

    private static final ResourceLocation SHADE = VoidBodies.tex("shade");

    /** A shape gone by too quick to be seen, feet at {@code at}: blurred, drawn out along {@code way}, facing whoever looks. */
    private static void shade(PoseStack ps, SceneBuffers b, WaterMesh.View view, Vector3f at, Vector3f way, float tall, float drawnOut, float k) {
        if (k < .01f) {
            return;
        }
        Vector3f to = new Vector3f(view.eye()).sub(at).mul(1, 0, 1), side = to.lengthSquared() < 1.0E-4f ? new Vector3f(1, 0, 0) : to.cross(0, 1, 0).normalize();
        // The more they went across one's sight, the longer they are drawn out
        float across = Math.abs(side.dot(way)), w = tall * .52f * (1 + drawnOut * across);
        Vector3f s = side.mul(w), up = new Vector3f(0, tall * 1.12f, 0), foot = new Vector3f(at).add(0, -tall * .04f, 0);
        int argb = Mth.clamp((int) (255 * k), 0, 255) << 24;
        BossMesh.quad2(b.getBuffer(RenderType.entityTranslucentEmissive(SHADE)), ps.last(), new Vector3f(foot).sub(s), new Vector3f(foot).add(s), new Vector3f(foot).add(s).add(up), new Vector3f(foot).sub(s).add(up),
                0, 1, 1, 1, 1, 0, 0, 0, argb, argb, HollowArt.FULL);
    }

    private void passage(HollowScene e, PoseStack ps, SceneBuffers b, SceneBuffers lights, WaterMesh.View view, float age, float pt) {
        LivingEntity caster = e.caster();
        float tall = caster == null ? 1.8f : caster.getBbHeight(), since = e.sinceFlash(pt);
        boolean struck = e.state() == 1, own = caster != null && UmbraSceneRenderer.own(caster);
        Vector3f to = v(e.end().subtract(e.position())), way = v(e.aim());
        float len = to.length();
        List<LivingEntity> foes = new ArrayList<>();
        for (int id : e.struck()) {
            if (e.level().getEntity(id) instanceof LivingEntity f && f.isAlive()) {
                foes.add(f);
            }
        }
        int n = Math.max(3, Math.round(len / 1.9f));
        for (int i = 0; i < n; i++) {
            float t = (i + .35f) / n, come = Mth.clamp(age * 2.5f - i * .5f, 0, 1);
            Vector3f at = new Vector3f(to).mul(t).add(new Vector3f(way.z, 0, -way.x).mul(.30f * Mth.sin(i * 2.4f + e.getId())));
            float k = come * (.42f + .36f * t) * (1 - .35f * ramp(age, 4, 26)), drawnOut = 1.5f * (1 - ramp(age, 0, 9)) + .35f;
            // Their own place kept clear, for the one who sees with their eyes
            if (own) {
                k *= ramp(new Vector3f(view.eye()).sub(at).mul(1, 0, 1).length(), 1.2f, 3);
            }
            if (struck) {
                if (!foes.isEmpty()) {
                    // All of them, through the one nearest to each, and gone
                    LivingEntity f = foes.get(i % foes.size());
                    Vector3f there = v(f.getPosition(pt).subtract(e.position()));
                    float go = ramp(since, 0, 4);
                    way = new Vector3f(there).sub(at);
                    float far = way.length();
                    way = far < .05f ? v(e.aim()) : way.div(far);
                    at.lerp(new Vector3f(there).add(new Vector3f(way).mul(1.6f)), go);
                    drawnOut = 2.2f * Mth.sin(go * Mth.PI) + .4f;
                }
                k *= 1 - ramp(since, 3, HollowScene.FADES - 4);
            }
            shade(ps, b, view, at, way, tall, drawnOut, k);
        }
        // Whom they went through: marked while it waits, then struck from every side
        for (LivingEntity f : foes) {
            Vector3f mid = v(f.getBoundingBox().getCenter().subtract(e.getPosition(pt)));
            float wide = f.getBbWidth() * .8f + .5f;
            if (!struck) {
                Vector3f a = new Vector3f(way).mul(-wide).add(mid), z = new Vector3f(way).mul(wide).add(mid);
                HollowArt.edge(ps, lights, view, a, z, .022f, .55f * ramp(age, 1, 5));
            } else if (since < 9) {
                float k = 1 - since / 9;
                for (int i = 0; i < 4; i++) {
                    float a = i * 2.39996f + f.getId();
                    Vector3f d = new Vector3f(Mth.cos(a), .8f * (HollowArt.hash(f.getId() + i * 3) - .5f), Mth.sin(a)).normalize(), at = new Vector3f(mid).add(0, (HollowArt.hash(f.getId() + i * 5) - .5f) * f.getBbHeight() * .6f, 0);
                    float l = wide * (1.5f + .8f * HollowArt.hash(i * 7)) * Math.min(1, since * .6f + .3f);
                    BossMesh.horn(Dark.plain(b), ps.last(), at, d, new Vector3f(), l, .07f * k + .008f, 4, 1, Dark.BLACK, Dark.BLACK, HollowArt.FULL);
                    BossMesh.horn(Dark.plain(b), ps.last(), at, new Vector3f(d).negate(), new Vector3f(), l, .07f * k + .008f, 4, 1, Dark.BLACK, Dark.BLACK, HollowArt.FULL);
                }
                ps.pushPose();
                ps.translate(mid.x, mid.y, mid.z);
                HollowArt.flecks(ps, b, 34, .9f, -.7f, 1.8f, .15f, since, .07f, f.getId() * 3, k);
                ps.popPose();
            }
        }
    }
}
