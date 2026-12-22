package com.waylays.arcanes.client.render.umbra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.waylays.arcanes.client.render.BoneRender;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.WaterViews;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.ritual.RitualMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.entity.umbra.ForgeForm;
import com.waylays.arcanes.entity.umbra.ReflectScene;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.umbra.Abyssal;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import static com.waylays.arcanes.client.render.umbra.UmbraSceneRenderer.COLD;
import static com.waylays.arcanes.client.render.umbra.UmbraSceneRenderer.FULL;
import static com.waylays.arcanes.client.render.umbra.UmbraSceneRenderer.blot;
import static com.waylays.arcanes.client.render.umbra.UmbraSceneRenderer.crack;
import static com.waylays.arcanes.client.render.umbra.UmbraSceneRenderer.hash;
import static com.waylays.arcanes.client.render.umbra.UmbraSceneRenderer.own;
import static com.waylays.arcanes.client.render.umbra.UmbraSceneRenderer.puff;
import static com.waylays.arcanes.client.render.umbra.UmbraSceneRenderer.ramp;
import static com.waylays.arcanes.client.render.umbra.UmbraSceneRenderer.ring;
import static com.waylays.arcanes.client.render.umbra.UmbraSceneRenderer.rising;
import static com.waylays.arcanes.client.render.umbra.UmbraSceneRenderer.strand;
import static com.waylays.arcanes.client.render.umbra.UmbraSceneRenderer.v;
import static com.waylays.arcanes.client.render.umbra.UmbraSceneRenderer.whip;

/** Draws the Reflection's work ({@link ReflectScene}), in the same dark, the same smoke as the rest of the Void's. */
public class ReflectSceneRenderer extends EntityRenderer<ReflectScene> {
    private static final int ARM = Dark.look(.6f, .25f, 0, 1);
    /** How many arms feel about while there is no one to hold. */
    private static final int IDLE = 9;

    /** What light there is, drawn last of all, over the smoke. */
    private final List<Consumer<SceneBuffers>> lights = new ArrayList<>();

    public ReflectSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(ReflectScene e) {
        return VoidBody.WHITE;
    }

    @Override
    public boolean shouldRender(ReflectScene e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(ReflectScene e, float entityYaw, float pt, PoseStack ps, MultiBufferSource out, int light) {
        lights.clear();
        SceneBuffers buffer = SceneBuffers.begin();
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, e, pt);
        float age = e.age(pt);
        switch (e.getKind()) {
            case GRASP -> grasp(e, ps, buffer, view, age, pt);
            case FORGE -> forge(e, ps, buffer, view, age, pt);
            case SHIFT -> shift(e, ps, buffer, view, age, pt);
            case OBLIVION -> oblivion(e, ps, buffer, view, age, pt);
            case FACES -> {
                // The caster is drawn as their doubles are (UmbraClient)
            }
        }
        buffer.flush(out);
        if (!lights.isEmpty()) {
            SceneBuffers bright = SceneBuffers.begin();
            for (Consumer<SceneBuffers> l : lights) {
                l.accept(bright);
            }
            bright.flush(out);
            lights.clear();
        }
        super.render(e, entityYaw, pt, ps, out, light);
    }

    // ---------------------------------------------------------------- Void Grasp

    private void grasp(ReflectScene e, PoseStack ps, SceneBuffers buffer, WaterMesh.View view, float age, float pt) {
        int seed = e.getId() * 29;
        Vec3 here = e.getPosition(pt);
        float back = e.state() == 2 ? Mth.clamp(e.sinceFlash(pt) / ReflectScene.BACK, 0, 1) : 0, out = ramp(age, 0, 8) * (1 - back);
        if (e.ground == null) {
            // Where the ones that hold no one yet come up
            e.ground = new float[IDLE * 3];
            for (int i = 0; i < IDLE; i++) {
                float a = i * 2.39996f + seed, r = e.getSize() * Mth.sqrt((i + .7f) / IDLE);
                Vec3 at = SpellUtil.groundAt(e.level(), here.add(Mth.cos(a) * r, .5, Mth.sin(a) * r), 4, 3).subtract(here);
                e.ground[i * 3] = (float) at.x;
                e.ground[i * 3 + 1] = (float) at.y;
                e.ground[i * 3 + 2] = (float) at.z;
            }
        }
        // The stain they come out of
        for (int i = 0; i < 7; i++) {
            float a = i * 2.4f + seed, r = i == 0 ? 0 : e.getSize() * .55f;
            blot(ps, buffer, v(Mth.cos(a) * r, .02 + i * .004, Mth.sin(a) * r), e.getSize() * (i == 0 ? 1.7f : 1.15f) * Math.max(.2f, out), a + age * .008f, seed + i, .85f * out);
        }
        for (int i = 0; i < IDLE; i++) {
            Vector3f root = v(e.ground[i * 3], e.ground[i * 3 + 1], e.ground[i * 3 + 2]);
            float tall = (1.5f + 1.5f * hash(seed + i * 3)) * ramp(age, i * .4f, 7 + i * .4f) * (1 - back), lean = age * .07f + i * 1.9f;
            if (tall < .05f) {
                continue;
            }
            // They sway, feeling for someone
            Vector3f tip = v(Mth.cos(lean) * .55 * tall, tall * (.9 + .1 * Mth.sin(age * .11f + i)), Mth.sin(lean * 1.13f) * .55 * tall).add(root);
            Vector3f toward = v(Mth.cos(lean + .5f), .45, Mth.sin(lean + .5f)).normalize();
            arm(ps, buffer, root, BossMesh.UP, tip, toward, .13f, .5f, .3f + .3f * Mth.sin(age * .15f + i * 2), age, seed + i * 7);
            burstOpen(ps, buffer, root, Direction.UP, .42f, ramp(age, 0, 4) * (1 - back), seed + i * 9);
        }
        rising(ps, buffer, view, 14, e.getSize() * .9f, 0, 1.7f, 1.3f, age, .02f, seed + 5, .6f * out);
        // Those that have someone: where they are now, kept for when they let go
        Set<Integer> now = new HashSet<>();
        if (e.state() < 2) {
            for (ReflectScene.Seized s : e.seized()) {
                Entity who = e.level().getEntity(s.id());
                if (who != null) {
                    now.add(s.id());
                    e.grips.put(s.id(), new ReflectScene.Grip(who.getPosition(pt), who.getBbWidth(), who.getBbHeight(), s.since(), s.roots()));
                }
            }
            e.grips.keySet().retainAll(now);
        }
        for (Map.Entry<Integer, ReflectScene.Grip> g : e.grips.entrySet()) {
            ReflectScene.Grip grip = g.getValue();
            float since = (float) (e.level().getGameTime() - grip.since()) + pt, reach = ramp(since, -3, 3) * (1 - back);
            int s = seed + g.getKey() * 13;
            Vector3f foot = v(grip.at().subtract(here));
            boolean small = grip.high() < .6f;
            float squeeze = .5f + .5f * Mth.sin(age * .32f + s);
            for (int i = 0; i < grip.roots().size(); i++) {
                ReflectScene.Root r = grip.roots().get(i);
                Vector3f root = v(r.at().subtract(here)), n = v(r.face().getStepX(), r.face().getStepY(), r.face().getStepZ());
                // Each has them by another place
                float up = small ? .5f : .25f + .55f * ((i * .37f + hash(s)) % 1);
                Vector3f to = new Vector3f(foot).add(0, grip.high() * up, 0), dir = new Vector3f(to).sub(root);
                float far = dir.length();
                if (far < .05f) {
                    continue;
                }
                dir.div(far);
                Vector3f wrist = new Vector3f(to).sub(new Vector3f(dir).mul(grip.wide() * .5f + .14f));
                Vector3f tip = new Vector3f(root).lerp(wrist, reach);
                arm(ps, buffer, root, n, tip, dir, small ? .055f : .12f, small ? .28f : .4f + grip.wide() * .35f, reach * (.72f + .18f * squeeze), age, s + i * 5);
                burstOpen(ps, buffer, root, r.face(), small ? .25f : .55f, reach, s + i * 11);
            }
            if (!small) {
                UmbraSceneRenderer.coil(ps, buffer, foot, grip.wide() * .5f + .06f, grip.high(), age, s, reach, .05f);
            }
            for (int i = 0; i < 4; i++) {
                puff(ps, buffer, view, new Vector3f(foot).add(0, grip.high() * (i + .5f) / 4, 0), grip.wide() * 1.4f + .25f, age * .03f + i, s + i * 7, .45f * reach);
            }
        }
    }

    /**
     * An arm of darkness out of a surface ({@code n}: which way that faces), to its wrist at {@code tip}, {@code thick}
     * there (more at its root); then its hand, {@code size} long, reaching along {@code dir}, closed by {@code shut}.
     */
    private static void arm(PoseStack ps, SceneBuffers buffer, Vector3f root, Vector3f n, Vector3f tip, Vector3f dir, float thick, float size, float shut, float age, int seed) {
        float far = root.distance(tip);
        if (far < .05f) {
            return;
        }
        int segs = Mth.clamp((int) (far * 5), 12, 40);
        Vector3f p1 = new Vector3f(n).mul(far * .45f).add(root), p2 = new Vector3f(dir).mul(-far * .3f).add(tip);
        p2.add((hash(seed) - .5f) * far * .3f, (hash(seed + 1) - .2f) * far * .25f, (hash(seed + 2) - .5f) * far * .3f);
        Vector3f[] pts = new Vector3f[segs + 1];
        float[] radii = new float[segs + 1];
        for (int i = 0; i <= segs; i++) {
            float t = (float) i / segs, u = 1 - t, sway = .07f * Math.min(1.5f, far * .4f) * Mth.sin(t * Mth.PI);
            pts[i] = new Vector3f(root).mul(u * u * u).add(new Vector3f(p1).mul(3 * u * u * t)).add(new Vector3f(p2).mul(3 * u * t * t)).add(new Vector3f(tip).mul(t * t * t))
                    .add(sway * Mth.sin(t * 8 - age * .4f + seed), sway * Mth.sin(t * 6 - age * .33f + seed * 2.1f), sway * Mth.cos(t * 7 - age * .37f + seed * 1.3f));
            // Broad where it comes out, sinewy, thinnest at the wrist
            radii[i] = thick * (1 + 1.5f * u * u * u + .16f * Mth.sin(t * far * 5 - age * .5f + seed)) * (1 - .25f * ramp(t, .7f, 1));
        }
        BoneRender.sweep(Dark.plain(buffer), ps.last(), pts, radii, 7, FULL, ARM);
        // Thinner ones wound about it
        for (int k = 0; k < 2; k++) {
            Vector3f[] w = new Vector3f[segs + 1];
            for (int i = 0; i <= segs; i++) {
                float t = (float) i / segs, a = k * Mth.PI + t * far * 2.6f + seed - age * .06f;
                Vector3f d = new Vector3f(pts[Math.min(segs, i + 1)]).sub(pts[Math.max(0, i - 1)]);
                d = d.lengthSquared() < 1.0E-8f ? new Vector3f(dir) : d.normalize();
                Vector3f s1 = BossMesh.across(d), s2 = new Vector3f(d).cross(s1);
                float r = radii[i] * 1.12f;
                w[i] = new Vector3f(s1).mul(Mth.cos(a) * r).add(new Vector3f(s2).mul(Mth.sin(a) * r)).add(pts[i]);
            }
            strand(ps, buffer, w, thick * .42f, thick * .3f, 4, Dark.TENDRIL);
        }
        hand(ps, buffer, pts[segs], dir, size, thick * .75f, shut, age, seed);
    }

    /** A hand at the end of an arm: a palm, and five long fingers that close on what is before it. */
    private static void hand(PoseStack ps, SceneBuffers buffer, Vector3f at, Vector3f dir, float size, float wrist, float shut, float age, int seed) {
        Vector3f s1 = BossMesh.across(dir), s2 = new Vector3f(dir).cross(s1);
        float turn = hash(seed + 9) * Mth.TWO_PI;
        VertexConsumer c = Dark.plain(buffer);
        BoneRender.sweep(c, ps.last(), new Vector3f[]{new Vector3f(at), new Vector3f(dir).mul(size * .16f).add(at), new Vector3f(dir).mul(size * .3f).add(at)},
                new float[]{wrist, wrist * 1.5f, wrist * 1.05f}, 8, FULL, ARM);
        for (int f = 0; f < 5; f++) {
            // Four on one side, the thumb over against them
            float a = turn + (f == 4 ? Mth.PI : (f - 1.5f) * .62f), close = Mth.clamp(shut + .06f * Mth.sin(age * .3f + f * 1.7f + seed), 0, 1);
            Vector3f side = new Vector3f(s1).mul(Mth.cos(a)).add(new Vector3f(s2).mul(Mth.sin(a)));
            float len = size * (f == 4 ? .8f : 1.15f - .1f * Math.abs(f - 1.5f));
            int segs = 7;
            Vector3f[] pts = new Vector3f[segs + 1];
            float[] radii = new float[segs + 1];
            Vector3f p = new Vector3f(dir).mul(size * .2f).add(new Vector3f(side).mul(wrist * .9f)).add(at);
            for (int i = 0; i <= segs; i++) {
                float t = (float) i / segs;
                pts[i] = new Vector3f(p);
                radii[i] = size * .075f * (1 - .8f * t * t) * (1 + .2f * Mth.sin(t * Mth.PI * 3)) + .004f;
                // Spread out at first, then bent in, the more so the more it is shut
                float bend = Mth.lerp(t, 1.05f, 1.05f - 2.6f * close);
                p = new Vector3f(dir).mul(Mth.cos(bend)).add(new Vector3f(side).mul(Mth.sin(bend))).mul(len / segs).add(p);
            }
            BoneRender.sweep(c, ps.last(), pts, radii, 5, FULL, ARM);
        }
    }

    /** Where an arm comes through a surface: the black that wells there, the thorns and the cracks round it. */
    private static void burstOpen(PoseStack ps, SceneBuffers buffer, Vector3f at, Direction face, float r, float k, int seed) {
        if (k < .03f) {
            return;
        }
        Vector3f n = v(face.getStepX(), face.getStepY(), face.getStepZ()), s1 = BossMesh.across(n), s2 = new Vector3f(n).cross(s1), lift = new Vector3f(n).mul(.02f).add(at);
        for (int i = 0; i < 2; i++) {
            BossMesh.plate(Dark.smoke(buffer), ps.last(), new Vector3f(n).mul(i * .006f).add(lift), s1, s2, r * (2.6f - .5f * i) * k, Dark.puff(seed + i, .95f, 0), FULL);
        }
        for (int i = 0; i < 6; i++) {
            float a = i * Mth.TWO_PI / 6 + hash(seed + i);
            Vector3f d = new Vector3f(s1).mul(Mth.cos(a)).add(new Vector3f(s2).mul(Mth.sin(a)));
            crack(ps, buffer, new Vector3f(d).mul(r * .2f).add(lift), new Vector3f(d).mul(r * (1.1f + hash(seed + i * 3)) * k).add(lift), 6, .25f, .03f * k, seed + i * 5);
            if (i % 2 == 0) {
                BossMesh.horn(Dark.plain(buffer), ps.last(), new Vector3f(d).mul(r * .35f).add(at), new Vector3f(d).mul(.8f).add(n).normalize(), new Vector3f(n).mul(.25f),
                        r * (.6f + .5f * hash(seed + i * 7)) * k, r * .13f, 5, 4, Dark.TENDRIL, Dark.TENDRIL, FULL);
            }
        }
    }

    // ---------------------------------------------------------------- Abyssal Forge

    private void forge(ReflectScene e, PoseStack ps, SceneBuffers buffer, WaterMesh.View view, float age, float pt) {
        int seed = e.getId() * 41;
        float since = e.sinceFlash(pt), come = ramp(age, 0, 9), made = e.state() == 0 ? 0 : e.state() == 1 ? Mth.clamp(since / ReflectScene.FORMING, 0, 1) : 1;
        float gone = e.state() == 2 ? ramp(since, 0, ReflectScene.FORGE_GONE) : 0;
        if (gone >= 1) {
            return;
        }
        ForgeForm form = e.form();
        Vec3 aim = e.aim();
        LivingEntity caster = e.caster();
        Vector3f way = v(caster == null ? aim : Vec3.directionFromRotation(0, caster.getViewYRot(pt))).normalize();
        // The mass: it heaves, and as it takes its shape there is less and less of it
        float r = .30f * come * (1 - .82f * made * made) * (1 - gone);
        boolean built = !form.held() && e.state() > 0;
        if (r > .015f) {
            int rows = 14, round = 22;
            Vector3f[][] pts = new Vector3f[rows + 1][round + 1];
            float[][] u = new float[rows + 1][round + 1], w = new float[rows + 1][round + 1];
            int[][] c = new int[rows + 1][round + 1];
            float boil = .30f + .35f * Mth.sin(made * Mth.PI);
            for (int i = 0; i <= rows; i++) {
                float lat = (float) i / rows * Mth.PI, y = Mth.cos(lat), rr = Mth.sin(lat);
                for (int j = 0; j <= round; j++) {
                    float a = (j % round) * Mth.TWO_PI / round, x = Mth.cos(a) * rr, z = Mth.sin(a) * rr;
                    float heave = 1 + boil * WaterMesh.noise(x * 1.9f + seed % 97, y * 1.9f - age * .06f, z * 1.9f + age * .04f);
                    pts[i][j] = v(x, y, z).mul(r * heave);
                    if (built) {
                        // Drawn out the way it is to go
                        pts[i][j].add(new Vector3f(way).mul(new Vector3f(x, y, z).dot(way) * r * 2.6f * made));
                    }
                    c[i][j] = Dark.look(.35f, .28f, .35f, 1);
                }
            }
            WaterMesh.grid(Dark.plain(buffer), ps.last(), pts, u, w, c, FULL);
            // It drips, and what drips goes back up into it; strands feel about it
            for (int i = 0; i < 7; i++) {
                float a = i * 2.39996f + age * .015f, t = (age * .02f + hash(seed + i)) % 1, down = r * (1 + 1.5f * Mth.sin(t * Mth.PI));
                Vector3f from = v(Mth.cos(a) * r * .55, -r * .6, Mth.sin(a) * r * .55);
                whip(ps, buffer, from, new Vector3f(from).add(0, -down * .5f, 0), new Vector3f(from).mul(.7f, 1, .7f).add(0, -down, 0), r * .13f, .02f, age, seed + i * 3, Dark.TENDRIL);
            }
            for (int i = 0; i < 6; i++) {
                float y = hash(seed + i * 5) * 1.6f - .6f, a = i * 2.39996f - age * .04f, rr = Mth.sqrt(Math.max(0, 1 - y * y)), far = r * (1.5f + .5f * Mth.sin(age * .13f + i * 2));
                Vector3f d = v(Mth.cos(a) * rr, y, Mth.sin(a) * rr);
                whip(ps, buffer, new Vector3f(d).mul(r * .7f), v(-d.z, d.y + .4, d.x).mul(far * .6f).add(new Vector3f(d).mul(far * .7f)), new Vector3f(d).mul(far), r * .10f, .03f, age, seed + i * 7, Dark.TENDRIL);
            }
        }
        for (int i = 0; i < 9; i++) {
            float a = i * 2.39996f + age * .02f, y = (i + .5f) / 4.5f - 1, rr = Mth.sqrt(Math.max(0, 1 - y * y)), far = .24f + .10f * Mth.sin(age * .06f + i);
            puff(ps, buffer, view, v(Mth.cos(a) * rr * far, y * far, Mth.sin(a) * rr * far), (.5f + .25f * made) * come * (1 + gone), a, seed + i * 11, .62f * come * (1 - gone));
        }
        if (e.state() > 0 && form.held() && made > .15f) {
            // The thing itself, black yet, coming out of it, turning slowly
            float grown = ramp(made, .15f, .85f) * (1 - gone);
            ItemStack stack = new ItemStack(Abyssal.item(form));
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees((caster == null ? 0 : -caster.getViewYRot(pt)) + 40 * (1 - made)));
            ps.translate(0, .12f * grown + .02f * Mth.sin(age * .2f), 0);
            ps.scale(.95f * grown, .95f * grown, .95f * grown);
            Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, FULL, OverlayTexture.NO_OVERLAY, ps,
                    new Darkened(buffer, Dark.look(.9f, .35f * (1 - made), .2f, Mth.clamp(.35f + made, 0, 1))), e.level(), 0);
            ps.popPose();
        }
        // It sets: a ring of cold light goes out from it
        float set = e.state() == 2 ? 1 - gone : ramp(made, .9f, 1) * .6f;
        Vector3f to = new Vector3f(view.eye());
        if (set > .02f && to.lengthSquared() > .01f) {
            to.normalize();
            lights.add(b -> ring(ps, b, v(0, 0, 0), to, .25f + .75f * gone, .012f, age * .1f, .5f, set * .8f));
        }
    }

    // ---------------------------------------------------------------- Void Shift

    private void shift(ReflectScene e, PoseStack ps, SceneBuffers buffer, WaterMesh.View view, float age, float pt) {
        float open = ramp(age, 0, 6);
        if (e.state() == 1) {
            float s = Mth.clamp(e.sinceFlash(pt) / ReflectScene.SHUT, 0, 1);
            open *= 1 - s * s;
        }
        if (open < .01f) {
            return;
        }
        int seed = e.getId() * 37;
        Vec3 here = e.getPosition(pt);
        Vector3f a = v(0, ReflectScene.DOOR_HALF, 0), b = v(e.end().subtract(here)).add(0, ReflectScene.DOOR_HALF, 0), n = v(e.aim().multiply(1, 0, 1)).normalize();
        doorway(ps, buffer, view, a, n, open, age, seed);
        doorway(ps, buffer, view, b, n, open, age, seed + 500);
        // The distance itself, as it is folded away (and as it comes back): pulled in to nothing along a black seam
        float pulled = Math.max(1 - ramp(age, 3, 13), e.state() == 1 ? 1 - open : 0);
        if (pulled > .02f) {
            Vector3f d = new Vector3f(b).sub(a);
            for (int i = 0; i < 9; i++) {
                float x = (hash(seed + i * 3) - .5f) * 1.4f, y = (hash(seed + i * 5) - .5f) * 2.2f;
                Vector3f off = v(-n.z * x, y, n.x * x), from = new Vector3f(a).add(off), to = new Vector3f(b).add(off), mid = new Vector3f(d).mul(.5f).add(a).add(new Vector3f(off).mul(-.8f));
                whip(ps, buffer, from, mid, to, .045f * pulled, .12f, age, seed + i * 7, Dark.TENDRIL);
            }
        }
        LivingEntity caster = e.caster();
        if (caster == null || e.state() == 1) {
            return;
        }
        // Round the caster, nothing goes straight: smoke that never gets any nearer, strands that turn aside
        Vector3f heart = v(caster.getPosition(pt).subtract(here)).add(0, caster.getBbHeight() * .5f, 0);
        for (int i = 0; i < 22; i++) {
            float t = (age * .008f * (.7f + .6f * hash(seed + i * 9)) + hash(seed + i * 11)) % 1, r = 2.2f + (ReflectScene.FIELD - 2.6f) * hash(seed + i * 13), turn = hash(seed + i * 15) * Mth.TWO_PI
                    + (i % 2 == 0 ? 1 : -1) * t * 3;
            Vector3f at = v(Mth.cos(turn) * r, -.7 + 1.9 * hash(seed + i * 17) + .3 * t, Mth.sin(turn) * r).add(heart);
            puff(ps, buffer, view, at, 1.0f, turn, seed + i * 19, .34f * Mth.sin(t * Mth.PI) * open * ramp(at.distance(view.eye()), 1.2f, 3));
        }
        for (int i = 0; i < 8; i++) {
            float t = (age * .012f + hash(seed + i * 21)) % 1, r = 2.6f + 3.8f * hash(seed + i * 23), y = -.5f + 1.7f * hash(seed + i * 25), from = hash(seed + i * 27) * Mth.TWO_PI + (i % 2 == 0 ? 1 : -1) * t * 2.4f,
                    lit = Mth.sin(t * Mth.PI) * open;
            int segs = 16;
            Vector3f[] pts = new Vector3f[segs + 1];
            for (int j = 0; j <= segs; j++) {
                float q = (float) j / segs, w = from + (i % 2 == 0 ? 1 : -1) * q * 1.3f, rr = r * (1 + .10f * Mth.sin(q * 9 + age * .1f + i));
                pts[j] = v(Mth.cos(w) * rr, y + .16 * Mth.sin(q * 6 + i), Mth.sin(w) * rr).add(heart);
            }
            if (lit > .05f && pts[8].distance(view.eye()) > 1.2f) {
                strand(ps, buffer, pts, .010f * lit, .022f * lit, 4, Dark.TENDRIL);
            }
        }
    }

    /**
     * One end of the fold: a tall door of nothing, in a hairline of cold light, its middle at {@code at}, facing {@code n};
     * and in it, a passage whose walls run away from the one who looks, far further than there is room for.
     */
    private void doorway(PoseStack ps, SceneBuffers buffer, WaterMesh.View view, Vector3f at, Vector3f n, float open, float age, int seed) {
        Vector3f side = new Vector3f(-n.z, 0, n.x);
        float w = ReflectScene.DOOR_WIDE * 1.15f * open, h = ReflectScene.DOOR_HALF * (.35f + .65f * open);
        int round = 44;
        Vector3f[][] pts = new Vector3f[3][round + 1];
        float[][] u = new float[3][round + 1], t = new float[3][round + 1];
        int[][] c = new int[3][round + 1];
        Vector3f[] rim = new Vector3f[round + 1];
        for (int j = 0; j <= round; j++) {
            float a = (j % round) * Mth.TWO_PI / round, x = Mth.cos(a), y = Mth.sin(a);
            float rag = 1 + .05f * Mth.sin(a * 5 + age * .13f + seed) + .035f * Mth.sin(a * 11 - age * .19f);
            rim[j] = new Vector3f(side).mul(x * w * rag).add(0, y * h * rag, 0).add(at);
            for (int i = 0; i < 3; i++) {
                // A lens of black, thick in its middle: still there from the side
                float k = i == 1 ? 1 : .001f, deep = (i - 1) * .07f;
                pts[i][j] = new Vector3f(side).mul(x * w * rag * k).add(0, y * h * rag * k, 0).add(new Vector3f(n).mul(deep)).add(at);
                c[i][j] = Dark.BLACK;
            }
        }
        WaterMesh.grid(Dark.plain(buffer), ps.last(), pts, u, t, c, FULL);
        for (int i = 0; i < 18; i++) {
            float q = (age * .02f * (.7f + .6f * hash(seed + i * 3)) + hash(seed + i * 5)) % 1;
            Vector3f from = rim[(int) (hash(seed + i * 7) * round)], outward = new Vector3f(from).sub(at);
            puff(ps, buffer, view, new Vector3f(outward).mul(1 + .35f * q).add(at).add(0, .3f * q, 0), (.45f + .5f * q) * open, i + q, seed + i * 11, .8f * Mth.sin(q * Mth.PI) * open);
        }
        for (int i = 0; i < 10; i++) {
            Vector3f from = rim[(int) (hash(seed + i * 13) * round)], outward = new Vector3f(from).sub(at).normalize();
            float far = (.25f + .5f * hash(seed + i * 15)) * open;
            crack(ps, buffer, from, new Vector3f(outward).mul(far).add(from), 6, .3f, .022f * open, seed + i * 17);
        }
        for (int i = 0; i < 3; i++) {
            blot(ps, buffer, new Vector3f(at).add(0, -ReflectScene.DOOR_HALF + .02f + i * .004f, 0), (1.9f - .3f * i) * open, i * 2 + age * .01f, seed + i * 19, .8f * open);
        }
        Vector3f eye = new Vector3f(view.eye()).sub(at);
        float before = eye.dot(n), near = Math.signum(before), off = Math.abs(before);
        float flicker = .75f + .15f * Mth.sin(age * .21f + seed);
        Vector3f lift = new Vector3f(n).mul(near * .02f);
        int[] col = new int[round + 1];
        for (int j = 0; j <= round; j++) {
            rim[j].add(lift);
            col[j] = BossMesh.glow(COLD, open * flicker * (.45f + .55f * hash(seed + (j % round) * 23)));
        }
        lights.add(b -> RitualMesh.thread(BossMesh.light(b, BossMesh.BEAM), ps.last(), view.eye(), rim, .07f, col, FULL));
        if (off < .15f) {
            return;
        }
        // The passage: rings of it further and further in, each where it would be seen through the door
        Vector3f flat = new Vector3f(n).mul(near * .085f).add(at);
        for (int i = 0; i < 9; i++) {
            float deep = ((i + age * .045f) % 9) * .85f + .15f, k = off / (off + deep), lit = open * .5f * (1 - deep / 7.8f) * ramp(deep, .1f, .9f);
            Vector3f[] far = new Vector3f[round + 1];
            int[] glow = new int[round + 1];
            float ex = eye.dot(side), ey = eye.y;
            for (int j = 0; j <= round; j++) {
                float a = (j % round) * Mth.TWO_PI / round + deep * .1f, x = Mth.cos(a) * w * .95f, y = Mth.sin(a) * h * .95f;
                float px = ex + (x - ex) * k, py = ey + (y - ey) * k, in = (px * px) / (w * w) + (py * py) / (h * h);
                far[j] = new Vector3f(side).mul(px).add(0, py, 0).add(flat);
                glow[j] = BossMesh.glow(COLD, in > .92f ? 0 : lit * (.4f + .6f * hash(seed + i * 31 + (j % round) / 4)));
            }
            lights.add(b -> RitualMesh.thread(BossMesh.light(b, BossMesh.BEAM), ps.last(), view.eye(), far, .035f, glow, FULL));
        }
    }

    // ---------------------------------------------------------------- Oblivion

    private void oblivion(ReflectScene e, PoseStack ps, SceneBuffers buffer, WaterMesh.View view, float age, float pt) {
        float r = e.radius(pt), full = e.getSize();
        if (r < .05f) {
            return;
        }
        int seed = e.getId() * 43;
        float whole = r / full, gulp = e.state() == 1 ? 0 : 1 - ramp(e.sinceFlash(pt), 0, 12), far = view.eye().length();
        boolean within = far < r;
        r *= 1 + .025f * gulp + .008f * Mth.sin(age * .1f);
        float rr = r;
        // Nothing, in the shape of a globe; from inside, no more than a shadow of the world is left through it
        BossMesh.sphere(Dark.plain(buffer), ps.last(), v(0, 0, 0), r, 28, 48, 0, 0, 1, within ? Dark.look(0, 0, .9f, .72f) : Dark.look(0, .2f, .3f, 1), FULL);
        if (within) {
            for (int i = 0; i < 16; i++) {
                float a = i * 2.39996f + age * .006f, y = -.35f + .6f * hash(seed + i), q = r * .75f * Mth.sqrt((i + .5f) / 16);
                Vector3f at = v(Mth.cos(a) * q, y * r, Mth.sin(a) * q);
                puff(ps, buffer, view, at, r * .5f, a, seed + i * 3, .4f * whole * ramp(at.distance(view.eye()), 1.5f, 4));
            }
            return;
        }
        // Its smoke, that does not leave it
        for (int i = 0; i < 40; i++) {
            float a = i * 2.39996f + age * .010f, y = 1 - (i + .5f) / 20, q = Mth.sqrt(Math.max(0, 1 - y * y)), out = r * (1 + .03f * Mth.sin(age * .08f + i * 2));
            puff(ps, buffer, view, v(Mth.cos(a) * q * out, y * out, Mth.sin(a) * q * out), r * .34f, a, seed + i * 5, .75f * whole);
        }
        // All there is about it is drawn round, and in: long strands, splinters, smoke
        for (int i = 0; i < 16; i++) {
            Vector3f axis = v((hash(seed + i * 7) - .5) * 1.1, 1, (hash(seed + i * 9) - .5) * 1.1).normalize(), s1 = BossMesh.across(axis), s2 = new Vector3f(axis).cross(s1);
            float t = (age * .013f * (.7f + .6f * hash(seed + i * 11)) + hash(seed + i * 13)) % 1, spin = hash(seed + i * 15) * Mth.TWO_PI - age * .05f, span = r * (.95f + 1.15f * (1 - t) * (1 - t));
            int segs = 22;
            Vector3f[] pts = new Vector3f[segs + 1];
            for (int j = 0; j <= segs; j++) {
                float q = (float) j / segs, a = spin + q * 1.9f, d = span * (1 + .28f * q);
                pts[j] = new Vector3f(s1).mul(Mth.cos(a) * d).add(new Vector3f(s2).mul(Mth.sin(a) * d));
            }
            float thick = .05f * Mth.sin(t * Mth.PI) * whole * (full / 6);
            if (thick > .004f) {
                strand(ps, buffer, pts, thick * .6f, thick, 4, Dark.TENDRIL);
            }
        }
        for (int i = 0; i < 26; i++) {
            float t = (age * .018f * (.7f + .6f * hash(seed + i * 17)) + hash(seed + i * 19)) % 1, d = r * (1 + 1.1f * (1 - t) * (1 - t)), a = hash(seed + i * 21) * Mth.TWO_PI - t * 3.4f,
                    y = Mth.lerp(t, (hash(seed + i * 23) - .2f) * r * .9f, (hash(seed + i * 23) - .5f) * r * .5f);
            Vector3f at = v(Mth.cos(a) * d, y, Mth.sin(a) * d);
            if (i % 2 == 0) {
                Vector3f dir = v(hash(seed + i * 25) - .5, hash(seed + i * 27) - .5, hash(seed + i * 29) - .5).normalize();
                float k = Mth.sin(t * Mth.PI) * whole;
                BossMesh.horn(Dark.plain(buffer), ps.last(), at, dir, v(0, 0, 0), .35f * k, .07f * k, 4, 1, Dark.TENDRIL, Dark.TENDRIL, FULL);
            } else {
                puff(ps, buffer, view, at, 1.3f * (1.2f - t), a, seed + i * 31, .5f * Mth.sin(t * Mth.PI) * whole);
            }
        }
        // The light that grazes it, bent round its rim; it leaps when something is gone into it
        Vector3f to = new Vector3f(view.eye()).normalize();
        // Seen from near, the edge of a globe is not its middle's
        float edge = far > r * 1.02f ? r * Mth.sqrt(1 - r * r / (far * far)) : r, front = far > r * 1.02f ? r * r / far : 0;
        Vector3f at = new Vector3f(to).mul(front);
        lights.add(b -> {
            ring(ps, b, at, to, edge * 1.004f, rr * (.009f + .010f * gulp), .9f + age * .006f, .35f, whole * (.6f + .4f * gulp));
            if (gulp > .02f) {
                ring(ps, b, at, to, edge * (1.02f + .5f * gulp), rr * .006f, -age * .02f, .4f, whole * .7f * (1 - gulp) * gulp * 3);
            }
        });
    }
}
