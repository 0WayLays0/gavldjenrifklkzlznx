package com.waylays.arcanes.client.render.umbra;

import java.util.HashSet;
import java.util.Set;
import org.joml.Matrix4f;
import java.util.Comparator;
import net.minecraft.world.phys.AABB;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.BoneRender;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.WaterViews;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.ritual.RitualMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.entity.umbra.UmbraScene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Draws the void at work ({@link UmbraScene}): shapes of an absolute black that take no light ({@link Dark}), the smoke
 * that comes off them, a hairline of cold light here and there, two points of white in the dark, here and there.
 */
public class UmbraSceneRenderer extends EntityRenderer<UmbraScene> {
    static final int FULL = VoidBodies.FULL, COLD = 0xC8D4E8;
    private static final Vector3f X = new Vector3f(1, 0, 0), Z = new Vector3f(0, 0, 1);

    /** What light there is, drawn last of all, over the smoke. */
    private final List<Consumer<SceneBuffers>> lights = new ArrayList<>();

    public UmbraSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(UmbraScene e) {
        return VoidBody.WHITE;
    }

    @Override
    public boolean shouldRender(UmbraScene e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(UmbraScene e, float entityYaw, float pt, PoseStack ps, MultiBufferSource out, int light) {
        lights.clear();
        SceneBuffers buffer = SceneBuffers.begin();
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, e, pt);
        float age = e.age(pt);
        switch (e.getKind()) {
            case RIFT -> rift(e, ps, buffer, view, age, pt);
            case ERASURE -> erasure(e, ps, buffer, view, age, pt);
            case ORB -> orb(e, ps, buffer, view, age, pt);
            case TENDRILS -> tendrils(e, ps, buffer, view, age, pt);
            case ECLIPSE -> eclipse(e, ps, buffer, view, age, pt);
            case BURST -> burst(e, ps, buffer, view, age);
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

    // ---------------------------------------------------------------- what it is all made of

    static Vector3f v(double x, double y, double z) {
        return new Vector3f((float) x, (float) y, (float) z);
    }

    static Vector3f v(Vec3 a) {
        return a.toVector3f();
    }

    static float ramp(float x, float a, float b) {
        return BossMesh.ramp(x, a, b);
    }

    static float hash(int seed) {
        return BossMesh.hash(seed);
    }

    /** How thick its smoke is: thin. The void is a hard thing. */
    private static final float SMOKE = .58f;

    /** One puff of smoke. */
    static void puff(PoseStack ps, SceneBuffers buffer, WaterMesh.View view, Vector3f at, float size, float spin, int seed, float thick) {
        if (thick > .01f && size > .01f) {
            RitualMesh.billboard(Dark.smoke(buffer), ps, view, at, size * .85f, spin, -1, Dark.puff(seed, thick * SMOKE, 0), FULL);
        }
    }

    /** A blot of smoke lying on the ground. */
    static void blot(PoseStack ps, SceneBuffers buffer, Vector3f at, float size, float turn, int seed, float thick) {
        if (thick > .01f && size > .01f) {
            float c = Mth.cos(turn), s = Mth.sin(turn);
            BossMesh.plate(Dark.smoke(buffer), ps.last(), at, new Vector3f(c, 0, s), new Vector3f(-s, 0, c), size, Dark.puff(seed, thick, 0), FULL);
        }
    }

    /**
     * What comes off it round (0, y, 0), within {@code r}, up to {@code h} above it: a little smoke, each puff {@code size}
     * big at its widest, and hard flecks of black.
     */
    static void rising(PoseStack ps, SceneBuffers buffer, WaterMesh.View view, int n, float r, float y, float h, float size, float age, float speed, int seed,
                               float thick) {
        HollowArt.flecks(ps, buffer, n * 2, r, y, h, Math.min(.2f, size * .13f), age, speed * .7f, seed, Math.min(1, thick * 1.4f));
        for (int i = 0; i < n; i += 2) {
            float t = (age * speed * (.7f + .6f * hash(seed + i * 5)) + hash(seed + i * 7)) % 1;
            float a = hash(seed + i * 11) * Mth.TWO_PI + t * 1.3f, rr = r * Mth.sqrt(hash(seed + i * 13)) * (1 + .3f * t);
            puff(ps, buffer, view, v(Mth.cos(a) * rr, y + t * h, Mth.sin(a) * rr), size * (.5f + .7f * t), a, seed + i * 17, thick * Mth.sin(t * Mth.PI));
        }
    }

    /** A strand of darkness along {@code pts}: {@code root} thick where it starts, {@code mid} on its way, drawn out to a point. */
    static void strand(PoseStack ps, SceneBuffers buffer, Vector3f[] pts, float root, float mid, int sides, int look) {
        int n = pts.length - 1;
        float[] radii = new float[n + 1];
        for (int i = 0; i <= n; i++) {
            float t = (float) i / n;
            radii[i] = Mth.lerp(Math.min(1, t * 2.5f), root, mid) * Mth.sqrt(Math.max(0, 1 - t * t * t)) + .004f;
        }
        BoneRender.sweep(Dark.plain(buffer), ps.last(), pts, radii, sides, FULL, look);
    }

    /** A strand from {@code a}, bent towards {@code m}, to {@code b}, writhing by {@code sway}. */
    static void whip(PoseStack ps, SceneBuffers buffer, Vector3f a, Vector3f m, Vector3f b, float thick, float sway, float age, int seed, int look) {
        int segs = 14;
        Vector3f[] pts = new Vector3f[segs + 1];
        for (int i = 0; i <= segs; i++) {
            float t = (float) i / segs, w = 1 - t, k = sway * Mth.sin(t * Mth.PI);
            pts[i] = new Vector3f(a).mul(w * w).add(new Vector3f(m).mul(2 * w * t)).add(new Vector3f(b).mul(t * t))
                    .add(k * Mth.sin(t * 9 - age * .5f + seed), k * Mth.sin(t * 7 - age * .4f + seed * 2.3f), k * Mth.cos(t * 8 - age * .45f + seed * 1.7f));
        }
        strand(ps, buffer, pts, thick, thick * .8f, 5, look);
    }

    /** A crack in the air (or the ground): a jagged black line, {@code thick} where it starts. */
    static void crack(PoseStack ps, SceneBuffers buffer, Vector3f a, Vector3f b, int points, float rough, float thick, int seed) {
        Vector3f[] pts = BossMesh.jagged(a, b, points, rough, seed);
        float[] radii = new float[points];
        for (int i = 0; i < points; i++) {
            radii[i] = thick * (1 - (float) i / (points - 1)) + .003f;
        }
        BoneRender.sweep(Dark.plain(buffer), ps.last(), pts, radii, 4, FULL, Dark.BLACK);
    }

    /** Eyes opening in the dark at {@code at}, looking at the one who looks: now and then, for a while. */
    private void eyes(PoseStack ps, WaterMesh.View view, Vector3f at, float w, float age, int seed, float k) {
        float beat = (age + 211 * hash(seed)) % 150, open = ramp(beat, 20, 25) * (1 - ramp(beat, 128, 133));
        // A blink on the way
        open *= Mth.clamp(Math.abs(beat - 70 - 30 * hash(seed + 1)) / 2.5f, 0, 1);
        if (open * k < .03f) {
            return;
        }
        Vector3f to = new Vector3f(view.eye()).sub(at).normalize(), right = BossMesh.across(to), up = new Vector3f(right).cross(to);
        float wide = open;
        lights.add(b -> VoidBodies.points(ps, b, at, right, up.y < 0 ? up.negate() : up, w * 1.35f, w * .55f, wide, k));
    }

    /** How far {@code e}'s feet are above the ground (99: further than a few blocks). */
    static double drop(LivingEntity e) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int dy = 0; dy <= 4; dy++) {
            at.set(e.getX(), e.getY() - dy + (dy == 0 ? .01 : 0), e.getZ());
            var floor = e.level().getBlockState(at).getCollisionShape(e.level(), at);
            if (!floor.isEmpty()) {
                double top = at.getY() + floor.max(Direction.Axis.Y);
                if (top <= e.getY() + .05) {
                    return e.getY() - top;
                }
            }
        }
        return 99;
    }

    static boolean own(LivingEntity e) {
        return e == Minecraft.getInstance().getCameraEntity() && Minecraft.getInstance().options.getCameraType().isFirstPerson();
    }

    // ---------------------------------------------------------------- Black Rift

    private void rift(UmbraScene e, PoseStack ps, SceneBuffers buffer, WaterMesh.View view, float age, float pt) {
        float open = ramp(age, 2, UmbraScene.RIFT_OPENING), h = e.getSize(), slit = ramp(age, 0, 2);
        if (e.state() == 1) {
            float s = Mth.clamp(e.sinceFlash(pt) / UmbraScene.RIFT_SHUT, 0, 1);
            open *= 1 - s * s;
        }
        int seed = e.getId() * 31;
        Vec3 aim = e.aim();
        Vector3f front = v(aim.x, 0, aim.z).normalize(), side = new Vector3f(-front.z, 0, front.x);
        // The cut itself: a gash, wide in its middle, ragged on both sides, bent like a crack; not quite flat, so that it is
        // still there from the side
        int rows = 36, round = 16;
        Vector3f[][] pts = new Vector3f[rows + 1][round + 1];
        float[][] u = new float[rows + 1][round + 1], w = new float[rows + 1][round + 1];
        int[][] c = new int[rows + 1][round + 1];
        Vector3f[] left = new Vector3f[rows + 1], right = new Vector3f[rows + 1];
        for (int i = 0; i <= rows; i++) {
            float t = (float) i / rows * 2 - 1, body = (float) Math.pow(Math.max(0, 1 - Math.pow(Math.abs(t), 1.7)), .85);
            float mid = bend(t, seed), wl = half(t, body, open, slit, age, seed), wr = half(t, body, open, slit, age, seed + 77);
            float deep = .16f * body * open + .012f * slit;
            for (int j = 0; j <= round; j++) {
                float a = (j % round) * Mth.TWO_PI / round, cx = Mth.cos(a), sx = Mth.sin(a);
                pts[i][j] = new Vector3f(side).mul(mid + cx * (cx > 0 ? wr : wl)).add(new Vector3f(front).mul(sx * deep)).add(0, t * h * slit, 0);
                c[i][j] = Dark.look(.8f, .12f, .55f, 1);
            }
            left[i] = new Vector3f(side).mul(mid - wl).add(0, t * h * slit, 0);
            right[i] = new Vector3f(side).mul(mid + wr).add(0, t * h * slit, 0);
        }
        WaterMesh.grid(Dark.plain(buffer), ps.last(), pts, u, w, c, FULL);
        // The world cracked all round it
        for (int i = 0; i < 14; i++) {
            boolean r = i % 2 == 0;
            int row = 3 + (int) (hash(seed + i * 3) * (rows - 6));
            Vector3f from = r ? right[row] : left[row];
            float lift = (float) row / rows * 2 - 1, far = (.45f + 1.1f * hash(seed + i * 5)) * open;
            Vector3f to = new Vector3f(side).mul((r ? 1 : -1) * far).add(0, far * (lift * 1.1f + hash(seed + i * 7) - .5f), 0)
                    .add(new Vector3f(front).mul((hash(seed + i * 9) - .5f) * .5f * far)).add(from);
            crack(ps, buffer, from, to, 7, .3f, .035f * open, seed + i * 13);
        }
        for (int s = -1; s <= 1; s += 2) {
            Vector3f from = new Vector3f(side).mul(bend(s, seed)).add(0, s * h * slit * .97f, 0);
            crack(ps, buffer, from, new Vector3f(from).add(side.x * .3f * s, s * (s < 0 ? .1f : 1.1f) * slit, side.z * .3f * s), 7, .35f, .03f * slit, seed + s * 5);
        }
        // Smoke coming off its edges
        for (int i = 0; i < 34; i++) {
            float t = (age * .022f * (.7f + .6f * hash(seed + i * 3)) + hash(seed + i * 5)) % 1;
            int row = 2 + (int) (hash(seed + i * 7) * (rows - 4));
            boolean r = i % 2 == 0;
            Vector3f at = new Vector3f(side).mul((r ? 1 : -1) * t * .55f).add(new Vector3f(front).mul((hash(seed + i * 9) - .5f) * .5f)).add(0, t * .8f, 0)
                    .add(r ? right[row] : left[row]);
            puff(ps, buffer, view, at, (.55f + .8f * t) * open, i + t, seed + i * 11, .8f * Mth.sin(t * Mth.PI) * open);
        }
        // All that is loose drawn into it: smoke, and splinters of the ground gone black, winding in
        for (int i = 0; i < 30; i++) {
            float t = (age * .025f * (.7f + .6f * hash(seed + i * 15)) + hash(seed + i * 17)) % 1, r = 4.2f * (1 - t) * (1 - t) + .15f, a = hash(seed + i * 19) * Mth.TWO_PI + t * 5;
            Vector3f at = new Vector3f(side).mul(Mth.cos(a) * r).add(new Vector3f(front).mul(Mth.sin(a) * r)).add(0, Mth.lerp(t * t, -h + .5f * hash(seed + i * 21), (hash(seed + i * 23) - .5f) * h), 0);
            if (i % 3 == 0) {
                puff(ps, buffer, view, at, .9f * (1.1f - t), a, seed + i * 25, .55f * Mth.sin(t * Mth.PI) * open);
            } else {
                Vector3f d = v(hash(seed + i * 27) - .5, hash(seed + i * 29) - .5, hash(seed + i * 31) - .5).normalize();
                BossMesh.horn(Dark.plain(buffer), ps.last(), at, d, v(0, 0, 0), .24f * Mth.sin(t * Mth.PI) * open, .05f * Mth.sin(t * Mth.PI) * open, 4, 1, Dark.TENDRIL, Dark.TENDRIL, FULL);
            }
        }
        // What lies in it reaches out: for those near it, or feeling about
        int[] prey = e.struck();
        for (int i = 0; i < 10; i++) {
            int row = 8 + (int) (hash(seed + i * 33) * (rows - 16));
            boolean r = i % 2 == 0;
            Vector3f from = new Vector3f(r ? right[row] : left[row]).mul(.85f, 1, .85f), out = new Vector3f(side).mul(r ? 1 : -1).add(new Vector3f(front).mul((hash(seed + i * 35) - .5f) * 2.2f));
            float far = (.9f + .8f * hash(seed + i * 37)) * open;
            Vector3f tip = new Vector3f(out).mul(far).add(0, far * .7f * Mth.sin(age * .06f + i * 2), 0).add(from);
            float thick = .042f;
            if (i < prey.length && e.level().getEntity(prey[i]) instanceof LivingEntity f) {
                Vec3 d = f.getPosition(pt).add(0, f.getBbHeight() * .55, 0).subtract(e.getPosition(pt));
                float reach = open * ramp(age, 6, 14);
                tip = new Vector3f(from).lerp(v(d), reach);
                coil(ps, buffer, v(f.getPosition(pt).subtract(e.getPosition(pt))), f.getBbWidth() * .5f + .08f, f.getBbHeight(), age, seed + i, reach, .045f);
                thick = .06f;
            }
            Vector3f mid = new Vector3f(from).add(tip).mul(.5f).add(new Vector3f(out).mul(.4f)).add(0, .35f, 0);
            whip(ps, buffer, from, mid, tip, thick * open, .12f, age, seed + i * 3, Dark.TENDRIL);
        }
        // Its shadow on the ground
        for (int i = 0; i < 5; i++) {
            float a = i * 2.4f + seed;
            blot(ps, buffer, v(Mth.cos(a) * .7f * Math.min(1, i), -h - .07 + i * .004, Mth.sin(a) * .7f * Math.min(1, i)), (i == 0 ? 3.4f : 2.6f) * open, a + age * .01f, seed + i, .85f * open);
        }
        // Something looks out of it
        float near = Math.signum(new Vector3f(view.eye()).dot(front));
        for (int i = 0; i < 2; i++) {
            float t = i == 0 ? .30f : -.16f, y = t * h;
            Vector3f at = new Vector3f(side).mul(bend(t, seed) + (i == 0 ? .26f : -.24f)).add(new Vector3f(front).mul(near * .22f)).add(0, y, 0);
            eyes(ps, view, at, i == 0 ? .085f : .055f, age + 25, seed + i * 45, open);
        }
        // The light of the world, cut: a hairline of it down each of the lips
        float lip = open * (.5f + .08f * Mth.sin(age * .17f));
        if (lip > .02f) {
            int[] col = new int[rows + 1];
            for (int i = 0; i <= rows; i++) {
                float t = (float) i / rows * 2 - 1;
                col[i] = BossMesh.glow(COLD, lip * (1 - t * t) * (.45f + .55f * hash(seed + i * 47)));
            }
            Vector3f lift = new Vector3f(front).mul(near * .03f);
            for (int i = 0; i <= rows; i++) {
                left[i].add(lift);
                right[i].add(lift);
            }
            lights.add(b -> {
                RitualMesh.thread(BossMesh.light(b, BossMesh.BEAM), ps.last(), view.eye(), left, .075f, col, FULL);
                RitualMesh.thread(BossMesh.light(b, BossMesh.BEAM), ps.last(), view.eye(), right, .075f, col, FULL);
            });
        }
        // The first instant: a line of light, before there is nothing there
        float flash = Math.max(1 - Mth.clamp(age / 7, 0, 1), e.state() == 1 ? 1 - open : 0);
        if (flash > .02f) {
            lights.add(b -> RitualMesh.shaft(BossMesh.light(b, BossMesh.BEAM), ps.last(), view.eye(), v(0, -h * 1.1f, 0), v(0, h * 1.25f, 0), .16f * flash, BossMesh.glow(COLD, flash), FULL));
        }
    }

    /** How far the rift's middle strays to the side, {@code t} (-1 to 1) of the way up it. */
    private static float bend(float t, int seed) {
        float x = (t + 1) * 4.5f;
        int i = (int) x;
        return .3f * (Mth.lerp(x - i, hash(seed + i * 101), hash(seed + i * 101 + 101)) - .5f);
    }

    /** How far one of the rift's sides stands from its middle. */
    private static float half(float t, float body, float open, float slit, float age, int seed) {
        float x = (t + 1) * 11 + seed % 7;
        int i = (int) x;
        float rag = Mth.lerp(x - i, hash(seed + i * 53), hash(seed + i * 53 + 53));
        return body * open * (.46f + .62f * rag + .05f * Mth.sin(age * .11f + t * 6 + seed)) + .015f * slit * (1 - Math.abs(t));
    }

    /** Coils of darkness round someone standing at {@code foot}. */
    static void coil(PoseStack ps, SceneBuffers buffer, Vector3f foot, float r, float h, float age, int seed, float k, float thick) {
        if (k < .3f) {
            return;
        }
        for (int s = 0; s < 2; s++) {
            int segs = 30;
            Vector3f[] pts = new Vector3f[segs + 1];
            for (int i = 0; i <= segs; i++) {
                float t = (float) i / segs * (k - .3f) / .7f, a = seed + s * 2.8f + t * (13 - 5 * s) + age * .05f, rr = r * (1.1f + .12f * Mth.sin(t * 11 + age * .2f));
                pts[i] = v(Mth.cos(a) * rr, h * (.08f + (s == 0 ? .78f : .5f) * t), Mth.sin(a) * rr).add(foot);
            }
            strand(ps, buffer, pts, thick, thick, 5, Dark.TENDRIL);
        }
    }

    // ---------------------------------------------------------------- Erasure

    /** How a foe being erased looks at {@code age}: how much has turned, how far down their shadow they are. */
    static float[] erased(UmbraScene e, float age, float pt) {
        float turned = ramp(age, 0, UmbraScene.ERASED), fallen = ramp(age, UmbraScene.ERASED, UmbraScene.FLAT);
        if (e.state() == 1) {
            float since = e.sinceFlash(pt);
            fallen = 1 - ramp(since, 0, UmbraScene.RISING);
            turned = 1 - ramp(since, UmbraScene.RISING - 1, UmbraScene.RISING + 6);
        } else if (e.state() == 2) {
            fallen = 1;
            turned = 1 - ramp(age, e.getLife() - 40, e.getLife());
        }
        return new float[]{turned, fallen};
    }

    private void erasure(UmbraScene e, PoseStack ps, SceneBuffers buffer, WaterMesh.View view, float age, float pt) {
        LivingEntity t = e.seen, caster = e.caster();
        int seed = e.getId() * 17;
        float h = t == null ? 1.8f : t.getBbHeight(), wide = t == null ? .6f : t.getBbWidth();
        if (caster != null && age < 9) {
            // The air cracks from the hand raised at them to where they stand
            Vector3f from = v(UmbraScene.palm(caster, pt).subtract(e.getPosition(pt))), to = v(0, h * .6, 0);
            float reach = ramp(age, -1, 2), left = 1 - ramp(age, 5, 9);
            for (int i = 0; i < 3; i++) {
                crack(ps, buffer, from, new Vector3f(from).lerp(to, reach).add(0, (i - 1) * .3f, 0), 14, .09f + .05f * i, (i == 0 ? .075f : .035f) * left, seed + i * 7);
            }
            puff(ps, buffer, view, from, .7f * left, age * .1f, seed, .9f * left);
        }
        float[] how = erased(e, age, pt);
        float down = how[1], stays = e.state() == 1 ? 1 - ramp(e.sinceFlash(pt), 2, UmbraScene.RISING + 6) : e.state() == 2 ? how[0] : 1;
        if (t != null && (how[0] >= .995f || e.state() == 2 && how[0] > .01f)) {
            // The whole of them gone to darkness, beaten down flat into the shadow they cast
            VoidBodies.draw(t, pt, ps, buffer, down > .5f ? Dark.left(Dark.BLACK, how[0]) : Dark.BODY, down < .5f ? 1 - 2 * down : 0, VoidBodies.cast(e.aim(), down, 1.25f));
        }
        float hit = age - UmbraScene.FLAT;
        // What strikes them: a pillar of darkness come down from nowhere, thinning to nothing after the blow
        float fall = ramp(age, UmbraScene.ERASED - 1, UmbraScene.FLAT), thin = hit < 0 ? 1 : 1 - ramp(hit, 0, 6);
        if (fall > .01f && thin > .01f && e.state() == 0) {
            int n = 14;
            Vector3f[] pts = new Vector3f[n + 1];
            float[] radii = new float[n + 1];
            float foot = Mth.lerp(fall * fall, 9, 0);
            for (int i = 0; i <= n; i++) {
                float q = (float) i / n;
                pts[i] = v(.12f * Mth.sin(q * 9 + age), foot + q * 9, .12f * Mth.cos(q * 7 + age));
                radii[i] = (wide * .62f + .22f) * thin * (hit < 0 ? .55f + .45f * Mth.sin(Math.min(1, q * 5) * Mth.HALF_PI) : 1) * (1 - q * q) * (1 + .12f * Mth.sin(q * 23 - age * 2)) + .003f;
            }
            BoneRender.sweep(Dark.plain(buffer), ps.last(), pts, radii, 14, FULL, Dark.look(.5f, .5f, .2f, 1));
            for (int i = 0; i < 12; i++) {
                float a = i * 2.4f, y = foot + 7.5f * hash(seed + i);
                puff(ps, buffer, view, v(Mth.cos(a) * wide * .7f, y, Mth.sin(a) * wide * .7f), 1.5f, a, seed + i * 3, .75f * thin);
            }
        }
        if (hit > -1) {
            // The ground broken by it, thorns of darkness thrown up all round, the smoke of it driven outwards
            float out = 1 - (1 - Mth.clamp(hit / 5, 0, 1)) * (1 - Mth.clamp(hit / 5, 0, 1)), gone = 1 - ramp(hit, 3, 13);
            for (int i = 0; i < 13; i++) {
                float a = i * Mth.TWO_PI / 13 + hash(seed + i) * .4f, far = (1.3f + 2.1f * hash(seed + i * 3)) * out;
                crack(ps, buffer, v(Mth.cos(a) * .2, .02, Mth.sin(a) * .2), v(Mth.cos(a) * far, .02, Mth.sin(a) * far), 8, .22f, .055f * stays, seed + i * 5);
            }
            if (gone > .01f) {
                VertexConsumer c = Dark.plain(buffer);
                for (int i = 0; i < 20; i++) {
                    float a = i * 2.39996f, r = wide * .5f + (.2f + 1.1f * hash(seed + i * 9)) * out, tall = (.7f + 1.3f * hash(seed + i * 7)) * out * gone;
                    Vector3f dir = v(Mth.cos(a) * .75, 1, Mth.sin(a) * .75).normalize();
                    BossMesh.horn(c, ps.last(), v(Mth.cos(a) * r, -.05, Mth.sin(a) * r), dir, v(0, .15, 0), tall, .10f * gone, 5, 4, Dark.TENDRIL, Dark.TENDRIL, FULL);
                }
            }
            float run = Mth.clamp(hit / 16, 0, 1), far = 3.6f * (1 - (1 - run) * (1 - run));
            for (int i = 0; i < 18 && run < 1; i++) {
                float a = i * Mth.TWO_PI / 18 + hash(seed + i * 11) * .3f;
                puff(ps, buffer, view, v(Mth.cos(a) * far, .35 + .3 * hash(seed + i * 13), Mth.sin(a) * far), 1.1f + 1.3f * run, a, seed + i * 15, .9f * (1 - run));
            }
            // The burnt place they are in, smoking
            float lies = h * .62f;
            for (int i = 0; i < 4; i++) {
                float q = i / 3f * lies * down;
                blot(ps, buffer, v(e.aim().x * q, .012 + i * .003, e.aim().z * q), 1.5f + wide, i * 2 + seed, seed + i * 19, .8f * stays);
            }
            ps.pushPose();
            ps.translate(e.aim().x * lies * .7, 0, e.aim().z * lies * .7);
            rising(ps, buffer, view, 12, .75f, .05f, 1.5f, .85f, age, .018f, seed, .6f * stays);
            ps.popPose();
        }
        if (e.state() == 1) {
            rising(ps, buffer, view, 14, .5f, 0, h * 1.2f, 1.1f, age, .05f, seed + 5, .8f * how[0]);
        }
        // The blow itself, one white instant along the ground
        float flash = 1 - Mth.clamp(Math.abs(hit - .5f) / 3, 0, 1);
        if (flash > .02f) {
            float r = 1.2f + Math.max(0, hit) * .9f;
            lights.add(b -> BossMesh.annulus(BossMesh.light(b, VoidBody.WHITE), ps.last(), v(0, .06, 0), X, Z, r, r + .07f, 48, 5, 0, 0, BossMesh.glow(COLD, .9f * flash), 0xFF000000, FULL, true));
        }
    }

    // ---------------------------------------------------------------- World in Hand

    private void orb(UmbraScene e, PoseStack ps, SceneBuffers buffer, WaterMesh.View view, float age, float pt) {
        if (e.target() != null && own(e.target())) {
            // One's own eyes, inside it: nothing to be seen but the dark (UmbraClient)
            return;
        }
        float closed = ramp(age, 1, UmbraScene.CLOSING);
        boolean thrown = e.state() == 1;
        float r = .31f * closed * (thrown ? 1.3f : 1) * (1 + .03f * Mth.sin(age * .23f));
        int seed = e.getId() * 23;
        if (age < UmbraScene.CLOSING + 4) {
            // Where they stood, the darkness that has closed on them runs to the hand
            Vector3f from = v(e.end().subtract(e.getPosition(pt)));
            float k = ramp(age, 0, 2) * (1 - ramp(age, UmbraScene.CLOSING - 2, UmbraScene.CLOSING + 4)), head = ramp(age, 0, UmbraScene.CLOSING * .7f), tail = ramp(age, 3, UmbraScene.CLOSING + 3);
            for (int i = 0; i < 7; i++) {
                Vector3f a = new Vector3f(from).mul(1 - tail).add((hash(seed + i) - .5f) * 1.2f * (1 - tail), (hash(seed + i * 3) - .5f) * 1.6f * (1 - tail), (hash(seed + i * 5) - .5f) * 1.2f * (1 - tail));
                Vector3f b = new Vector3f(from).mul(1 - head), m = new Vector3f(a).add(b).mul(.5f).add((hash(seed + i * 7) - .5f) * 2.4f, .5f + hash(seed + i * 9), (hash(seed + i * 11) - .5f) * 2.4f);
                whip(ps, buffer, b, m, a, .10f * k, .15f, age, seed + i, Dark.TENDRIL);
            }
            for (int i = 0; i < 16; i++) {
                float q = Mth.clamp(Mth.lerp(i / 15f, tail, head) + .04f * (hash(seed + i * 13) - .5f), 0, 1);
                puff(ps, buffer, view, new Vector3f(from).mul(1 - q).add(0, .3f * Mth.sin(q * Mth.PI), 0), 1.6f * (1.1f - q), i, seed + i * 15, .8f * k);
            }
        }
        if (r < .01f) {
            return;
        }
        // It: a ball of nothing
        BossMesh.sphere(Dark.plain(buffer), ps.last(), v(0, 0, 0), r, 18, 28, 0, 0, 1, Dark.look(0, .22f, 0, 1), FULL);
        // The smoke hanging about it, and shreds of darkness on their way round
        for (int i = 0; i < 12; i++) {
            float a = i * 2.39996f + age * .02f, y = (i + .5f) / 6 - 1, rr = Mth.sqrt(Math.max(0, 1 - y * y));
            puff(ps, buffer, view, v(Mth.cos(a) * rr, y, Mth.sin(a) * rr).mul(r * .85f), r * (1.7f + .5f * Mth.sin(age * .07f + i * 2)), a, seed + i * 17, .7f);
        }
        for (int i = 0; i < 7; i++) {
            int segs = 14;
            Vector3f[] pts = new Vector3f[segs + 1];
            Vector3f axis = v(hash(seed + i * 19) - .5, .9 - .5 * hash(seed + i * 21), hash(seed + i * 23) - .5).normalize(), s1 = BossMesh.across(axis), s2 = new Vector3f(axis).cross(s1);
            for (int q = 0; q <= segs; q++) {
                float t = (float) q / segs, a = i * 1.7f + age * (.09f + .03f * hash(seed + i * 25)) - t * 2.6f, rr = r * (1.08f + .42f * t + .06f * Mth.sin(t * 9 + age * .2f));
                pts[q] = new Vector3f(s1).mul(Mth.cos(a) * rr).add(new Vector3f(s2).mul(Mth.sin(a) * rr));
            }
            strand(ps, buffer, pts, r * .045f, r * .04f, 4, Dark.TENDRIL);
        }
        if (thrown) {
            // What trails behind it
            Vector3f back = v(e.aim()).negate(), s1 = BossMesh.across(back), s2 = new Vector3f(back).cross(s1);
            for (int i = 0; i < 9; i++) {
                float a = i * 2.4f + age * .3f, far = 1.2f + 1.6f * hash(seed + i * 27);
                Vector3f from = new Vector3f(s1).mul(Mth.cos(a) * r * .7f).add(new Vector3f(s2).mul(Mth.sin(a) * r * .7f)), to = new Vector3f(back).mul(far).add(new Vector3f(from).mul(.8f));
                whip(ps, buffer, from, new Vector3f(from).mul(1.8f).add(new Vector3f(back).mul(far * .5f)), to, r * .22f, .08f, age * 2, seed + i, Dark.TENDRIL);
            }
            for (int i = 1; i < 12; i++) {
                float k = 1 - i / 12f;
                puff(ps, buffer, view, new Vector3f(back).mul(i * .3f), r * 3.4f * (.6f + .5f * k), age + i * 2, seed + i * 29, .85f * k);
            }
        }
        // Light bent round its rim
        Vector3f to = new Vector3f(view.eye());
        if (to.lengthSquared() > .01f) {
            to.normalize();
            float lit = closed * (.55f + .1f * Mth.sin(age * .13f));
            lights.add(b -> ring(ps, b, v(0, 0, 0), to, r * 1.02f, r * .05f, age * .02f, .45f, lit));
        }
    }

    /**
     * A hairline ring of cold light round {@code at}, facing {@code to}: {@code r} its radius, {@code wide} its breadth,
     * brightest on one side ({@code turn}), at least {@code least} of that on the other.
     */
    static void ring(PoseStack ps, SceneBuffers buffer, Vector3f at, Vector3f to, float r, float wide, float turn, float least, float k) {
        VertexConsumer c = BossMesh.light(buffer, VoidBody.WHITE);
        Vector3f s1 = BossMesh.across(to), s2 = new Vector3f(to).cross(s1);
        int n = 72;
        Vector3f[][] p = new Vector3f[4][n + 1];
        int[][] col = new int[4][n + 1];
        float[] far = {r, r + wide, r + wide * 2.2f, r + wide * 11}, bright = {.35f, 1, .16f, 0};
        for (int i = 0; i <= n; i++) {
            float a = i * Mth.TWO_PI / n, x = Mth.cos(a), y = Mth.sin(a);
            float lit = k * (least + (1 - least) * (float) Math.pow(.5 + .5 * Mth.cos(a - turn), 3));
            for (int j = 0; j < 4; j++) {
                p[j][i] = new Vector3f(s1).mul(x * far[j]).add(new Vector3f(s2).mul(y * far[j])).add(at);
                col[j][i] = BossMesh.glow(COLD, lit * bright[j]);
            }
        }
        for (int j = 0; j < 3; j++) {
            for (int i = 0; i < n; i++) {
                BossMesh.faced(c, ps.last(), p[j][i], p[j + 1][i], p[j + 1][i + 1], p[j][i + 1], UV, col[j][i], col[j + 1][i], col[j + 1][i + 1], col[j][i + 1], FULL, to);
            }
        }
    }

    private static final float[] UV = {0, 0, 0, 1, 1, 1, 1, 0};

    // ---------------------------------------------------------------- Devouring Tendrils

    private void tendrils(UmbraScene e, PoseStack ps, SceneBuffers buffer, WaterMesh.View view, float age, float pt) {
        LivingEntity caster = e.caster();
        if (caster == null || e.end == null || e.endO == null) {
            return;
        }
        Vec3 here = e.getPosition(pt), look = caster.getViewVector(pt), end = e.endO.lerp(e.end, pt), foot = caster.getPosition(pt).subtract(here);
        boolean own = own(caster);
        float grown = ramp(age, 1, 11), s = caster.getBbHeight() / 1.8f;
        int seed = e.getId() * 7;
        List<Tentacles.Held> held = new ArrayList<>();
        for (int id : e.struck()) {
            if (e.level().getEntity(id) instanceof LivingEntity f) {
                Vector3f at = v(f.getPosition(pt).subtract(here));
                held.add(new Tentacles.Held(at, f.getBbWidth(), f.getBbHeight()));
                puff(ps, buffer, view, new Vector3f(at).add(0, f.getBbHeight() * .5f, 0), f.getBbWidth() * 2.6f, age * .02f, id, .8f);
            }
        }
        Vec3 on = look.multiply(1, 0, 1);
        on = on.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : on.normalize();
        double drop = drop(caster);
        Vector3f floor = v(foot.subtract(0, drop < 4 ? drop : 0, 0));
        // The black at their back that all of it comes out of, and its smoke
        Tentacles.pool(ps, buffer, v(on.scale(-.7 * s)).add(floor).add(0, .03f, 0), 1.9f * s * ramp(age, -2, 7), age, seed);
        Tentacles.all(ps, buffer, view, floor, v(look), v(end.subtract(here)), held, s, age, grown, seed, own);
        for (int i = 0; i < 12 && !own; i++) {
            float a = i * 2.39996f, r = (.7f + 1.1f * hash(seed + i * 3)) * s, t = (age * .012f * (.7f + .6f * hash(seed + i)) + hash(seed + i * 5)) % 1;
            puff(ps, buffer, view, v(-on.x * .9 * s + Mth.cos(a) * r, .2 + t * 2.3 * s, -on.z * .9 * s + Mth.sin(a) * r).add(floor), (1.5f + t) * s, a + t, seed + i * 15, .85f * Mth.sin(t * Mth.PI) * grown);
        }
        // Where they strike
        Vector3f to = v(end.subtract(here));
        ps.pushPose();
        ps.translate(to.x, to.y, to.z);
        HollowArt.flecks(ps, buffer, 36, 1.2f, -.8f, 2.4f, .17f, age, .05f, seed + 3, grown);
        ps.popPose();
    }

    // ---------------------------------------------------------------- Total Eclipse

    /** Which way every shadow lies under the black sun: away from it. */
    private static Vec3 lies(UmbraScene e) {
        Vector3f sun = UmbraClient.sun(e.level(), 1);
        return new Vec3(-sun.x, 0, -sun.z).lengthSqr() < .01 ? e.aim() : new Vec3(-sun.x, 0, -sun.z).normalize();
    }

    private void eclipse(UmbraScene e, PoseStack ps, SceneBuffers buffer, WaterMesh.View view, float age, float pt) {
        float r = e.getSize(), k = e.covered(pt), none = e.totality(pt), rise = e.sinceRise(pt);
        int seed = e.getId() * 7;
        Vec3 here = e.getPosition(pt), cam = this.entityRenderDispatcher.camera.getPosition(), lies = lies(e);
        Set<Integer> up = new HashSet<>();
        for (int id : e.struck()) {
            up.add(id);
        }
        List<LivingEntity> all = e.level().getEntitiesOfClass(LivingEntity.class, new AABB(here, here).inflate(r), f -> f.isAlive() && !f.isInvisible() && !f.isSpectator() && f.distanceToSqr(cam) < 48 * 48);
        all.sort(Comparator.comparingDouble(f -> f.distanceToSqr(cam)));
        int shown = 0;
        for (LivingEntity f : all) {
            if (shown++ > 40) {
                break;
            }
            Vec3 at = f.getPosition(pt).subtract(here);
            ps.pushPose();
            ps.translate(at.x, at.y, at.z);
            // Its shadow stands up behind it, walks into it, strikes, and is not there any more
            float stand = up.contains(f.getId()) && rise >= 0 && rise < UmbraScene.STANDS_UP + UmbraScene.SHADOW_GONE ? rise : -1;
            if (stand >= 0) {
                float on = ramp(stand, 0, UmbraScene.STANDS_UP - 6), into = ramp(stand, UmbraScene.STANDS_UP - 4, UmbraScene.STANDS_UP + 3), gone = ramp(stand, UmbraScene.STANDS_UP + 2, UmbraScene.STANDS_UP + UmbraScene.SHADOW_GONE);
                double back = Mth.lerp(into, 1.25 * ramp(stand, 0, 8), -1.1) * Math.max(.7, f.getBbWidth());
                Matrix4f morph = new Matrix4f().translate((float) (lies.x * back), 0, (float) (lies.z * back)).mul(VoidBodies.cast(lies, 1 - on, 1.9f)).scale(1 + .22f * on);
                VoidBodies.draw(f, pt, ps, buffer, Dark.left(Dark.look(.16f, 0, 0, 1), 1 - gone), on * (1 - gone), morph, true);
                HollowArt.flecks(ps, buffer, 22, 1.1f, 0, 2.4f, .13f, age, .02f, f.getId() * 5, on * (1 - gone));
            } else if (f.onGround() && k > .02f) {
                VoidBodies.draw(f, pt, ps, buffer, Dark.left(Dark.BLACK, k), 0, VoidBodies.cast(lies, 1, .4f + 1.5f * k));
            }
            ps.popPose();
            if (none > .02f && f != Minecraft.getInstance().getCameraEntity()) {
                // In totality, of all that lives only the eyes
                Vector3f head = v(at.add(0, f.getEyeHeight(), 0)), to = new Vector3f(view.eye()).sub(head).normalize(), right = BossMesh.across(to), above = new Vector3f(right).cross(to);
                head.add(new Vector3f(to).mul(f.getBbWidth() * .55f));
                lights.add(b -> VoidBodies.points(ps, b, head, right, above.y < 0 ? above.negate(new Vector3f()) : above, .13f, .10f, 1, none));
            }
        }
        // And other eyes, that are no one's: more and more of them, all looking
        if (none > .02f) {
            float since = e.state() == 1 ? e.sinceFlash(pt) : UmbraScene.TOTALITY;
            Vector3f eye = v(cam.subtract(here));
            for (int i = 0; i < 70; i++) {
                float open = ramp(since, 8 + i * .55f, 11 + i * .55f) * none;
                if (open < .03f) {
                    continue;
                }
                float a = i * 2.39996f, far = 5 + 22 * hash(seed + i * 3), w = .11f + .19f * hash(seed + i * 5);
                Vector3f at = new Vector3f(Mth.cos(a) * far, -1.0f + (far * .42f) * hash(seed + i * 7), Mth.sin(a) * far).add(eye);
                Vector3f to = new Vector3f(eye).sub(at).normalize(), right = BossMesh.across(to), above = new Vector3f(right).cross(to);
                lights.add(b -> VoidBodies.points(ps, b, at, right, above.y < 0 ? above.negate(new Vector3f()) : above, w * 1.7f, w, open, open));
            }
        }
    }

    // ---------------------------------------------------------------- the void closing

    private void burst(UmbraScene e, PoseStack ps, SceneBuffers buffer, WaterMesh.View view, float age) {
        float t = Mth.clamp(age / e.getLife(), 0, 1), size = e.getSize();
        if (t >= 1) {
            return;
        }
        float out = 1 - (1 - t) * (1 - t) * (1 - t), k = 1 - t, thorns = Mth.sin(Mth.clamp(t * 1.7f, 0, 1) * Mth.PI);
        int seed = e.getId() * 19;
        // A last clot of it, gone at once; thorns flung out on every side and drawn back; its smoke blown away
        float clot = Math.min(size, 1.9f) * .42f * (1 - ramp(t, 0, .3f));
        if (clot > .02f) {
            BossMesh.sphere(Dark.plain(buffer), ps.last(), v(0, 0, 0), clot, 14, 22, 0, 0, 1, Dark.look(0, .5f, 0, 1), FULL);
        }
        if (thorns > .02f) {
            for (int i = 0; i < 26; i++) {
                float a = i * 2.39996f, y = 1 - (i + .5f) / 13, rr = Mth.sqrt(Math.max(0, 1 - y * y));
                Vector3f d = v(Mth.cos(a) * rr, y, Mth.sin(a) * rr);
                BossMesh.horn(Dark.plain(buffer), ps.last(), new Vector3f(d).mul(size * .05f), d, v((hash(seed + i) - .5) * .5, (hash(seed + i * 3) - .5) * .5, (hash(seed + i * 5) - .5) * .5),
                        size * (.6f + .95f * hash(seed + i * 7)) * thorns, size * .075f * thorns, 5, 4, Dark.TENDRIL, Dark.TENDRIL, FULL);
            }
        }
        int puffs = size > 1.2f ? 24 : 12;
        for (int i = 0; i < puffs; i++) {
            float a = i * 2.39996f, y = 1 - (i + .5f) / (puffs * .5f), rr = Mth.sqrt(Math.max(0, 1 - y * y)), far = size * (.2f + (.5f + .6f * hash(seed + i * 9)) * out);
            puff(ps, buffer, view, v(Mth.cos(a) * rr * far, Math.max(-.12f * size, y * far) + .4f * t * size * .5f, Mth.sin(a) * rr * far), size * (.7f + .8f * out), a, seed + i * 11, .9f * k);
        }
        float flash = 1 - ramp(t, 0, .4f);
        if (flash > .02f && size > .9f) {
            Vector3f to = new Vector3f(view.eye());
            if (to.lengthSquared() > .01f) {
                to.normalize();
                lights.add(b -> ring(ps, b, v(0, 0, 0), to, size * 1.5f * out, size * .02f, seed, .5f, flash * .8f));
            }
        }
    }
}
