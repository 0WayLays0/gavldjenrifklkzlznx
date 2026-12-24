package com.waylays.arcanes.client.render.umbra;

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
import net.minecraft.world.level.levelgen.Heightmap;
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
    private static double drop(LivingEntity e) {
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
        Vec3 here = e.getPosition(pt), hand = UmbraScene.palm(caster, pt), look = caster.getViewVector(pt), end = e.endO.lerp(e.end, pt);
        boolean own = own(caster);
        float grown = ramp(age, 1, 8), risen = ramp(age, -2, 4);
        int seed = e.getId() * 7;
        float s = caster.getBbHeight() / 1.8f;
        Vec3 foot = caster.getPosition(pt).subtract(here);
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        right = right.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : right.normalize();
        Vec3 level = new Vec3(0, 1, 0).cross(right);
        // The torrent's way, and what lies square to it
        int on = 24;
        Vector3f[] way = new Vector3f[on + 1], s1 = new Vector3f[on + 1], s2 = new Vector3f[on + 1];
        for (int i = 0; i <= on; i++) {
            way[i] = v(UmbraScene.torrentAt(hand, look, end, (double) i / on * grown).subtract(here));
        }
        for (int i = 0; i <= on; i++) {
            Vector3f d = new Vector3f(way[Math.min(on, i + 1)]).sub(way[Math.max(0, i - 1)]);
            d = d.lengthSquared() < 1.0E-8f ? v(look) : d.normalize();
            s1[i] = i == 0 ? BossMesh.across(d) : new Vector3f(s1[i - 1]).sub(new Vector3f(d).mul(s1[i - 1].dot(d))).normalize();
            s2[i] = new Vector3f(d).cross(s1[i]);
        }
        float len = (float) hand.distanceTo(end) * grown;
        int strands = 18, back = own ? 0 : 9;
        for (int k = 0; k < strands; k++) {
            float h1 = hash(seed + k * 3), h2 = hash(seed + k * 5), h3 = hash(seed + k * 7), out = Mth.sqrt((k + .5f) / strands);
            int far = Math.max(4, Math.round(on * (k % 3 == 0 ? 1 : .62f + .38f * h1)));
            Vector3f[] pts = new Vector3f[back + far + 1];
            float[] radii = new float[back + far + 1];
            // Out of the shadow at the caster's feet, up over their shoulders, down the arm
            float a0 = k * 2.39996f;
            Vec3 p0 = foot.add(Math.cos(a0) * (.5 + .7 * h2) * s, .02, Math.sin(a0) * (.5 + .7 * h2) * s);
            Vec3 p1 = foot.add(Math.cos(a0) * (.9 + .5 * h1) * s, (.9 + .6 * h3) * s, Math.sin(a0) * (.9 + .5 * h1) * s);
            Vec3 p2 = foot.add(right.scale((k % 2 == 0 ? .55 : -.45) * s)).add(level.scale(-.55 * s)).add(0, (1.75 + .7 * h2) * s, 0);
            for (int i = 0; i < back; i++) {
                double t = (double) i / back * risen, u = 1 - t;
                Vec3 p = p0.scale(u * u * u).add(p1.scale(3 * u * u * t)).add(p2.scale(3 * u * t * t)).add(v3(way[0]).scale(t * t * t));
                float sway = .09f * Mth.sin((float) t * Mth.PI);
                pts[i] = v(p).add(sway * Mth.sin(age * .2f + k * 2 + (float) t * 5), sway * Mth.cos(age * .17f + k), sway * Mth.cos(age * .23f + k * 3 + (float) t * 6));
                radii[i] = (.05f + .035f * (float) t) * s * (.7f + .6f * h3);
            }
            // Then out, wound loosely round one another, spreading as they go, each coming to its own point
            for (int i = 0; i <= far; i++) {
                float t = (float) i / on, along = t * len, q = (float) i / far;
                float a = a0 + t * (3.5f + 3 * h1) - age * (.05f + .05f * h2) * (k % 2 == 0 ? 1 : -.6f);
                float wide = (.05f + 1.0f * (float) Math.pow(t, .75) * Math.min(1, len / 10)) * out;
                wide *= 1 + .35f * Mth.sin(along * 1.3f - age * .55f + k * 2.1f);
                float squirm = .13f * Math.min(1, along * .4f);
                pts[back + i] = new Vector3f(s1[i]).mul(Mth.cos(a) * wide + squirm * Mth.sin(along * 1.9f - age * .7f + k)).add(new Vector3f(s2[i]).mul(Mth.sin(a) * wide + squirm * Mth.cos(along * 2.2f - age * .6f + k * 3)))
                        .add(way[i]);
                float big = .075f + (.05f + .13f * h3) * Math.min(1, along * .3f);
                radii[back + i] = big * Mth.sqrt(Math.max(0, 1 - q * q * q)) * (1 + .13f * Mth.sin(along * 3.1f - age * .9f + k)) * grown + .004f;
            }
            BoneRender.sweep(Dark.plain(buffer), ps.last(), pts, radii, 6, FULL, Dark.look(.6f, .22f, 0, 1));
        }
        // Smoke carried along it
        for (int i = 0; i < 26; i++) {
            float t = (age * (.035f + .02f * hash(seed + i * 11)) + hash(seed + i * 13)) % 1, f = t * on;
            int j = Math.min(on - 1, (int) f);
            float a = i * 2.4f, r = .7f * t;
            Vector3f at = new Vector3f(way[j]).lerp(way[j + 1], f - j).add(new Vector3f(s1[j]).mul(Mth.cos(a) * r)).add(new Vector3f(s2[j]).mul(Mth.sin(a) * r));
            float clear = own ? ramp(t * len, .8f, 3) : 1;
            puff(ps, buffer, view, at, .5f + 1.7f * t, a + t * 2, seed + i * 15, .7f * Mth.sin(Math.min(1, t * 1.6f + .1f) * Mth.HALF_PI) * (1 - .5f * t) * grown * clear);
        }
        for (int i = 0; i < 6 && !own; i++) {
            puff(ps, buffer, view, new Vector3f(way[0]).add((hash(seed + i * 17) - .5f) * .3f, (hash(seed + i * 19) - .5f) * .3f, (hash(seed + i * 21) - .5f) * .3f), .65f, age * .05f + i, seed + i * 23, .7f * risen);
        }
        // Where they strike, clawing at it
        ps.pushPose();
        ps.translate(way[on].x, way[on].y, way[on].z);
        rising(ps, buffer, view, 10, 1.1f, -.5f, 1.8f, 1.8f, age, .05f, seed + 3, .75f * grown);
        ps.popPose();
        for (int i = 0; i < 9; i++) {
            float a = i * 2.4f + age * .03f, beat = .5f + .5f * Mth.sin(age * .5f + i * 1.9f);
            Vector3f d = new Vector3f(s1[on]).mul(Mth.cos(a)).add(new Vector3f(s2[on]).mul(Mth.sin(a))), fwd = new Vector3f(way[on]).sub(way[on - 2]).normalize();
            BossMesh.horn(Dark.plain(buffer), ps.last(), new Vector3f(d).mul(.25f).add(way[on]), new Vector3f(d).add(new Vector3f(fwd).mul(.35f)).normalize(), new Vector3f(fwd).mul(.7f),
                    (.8f + .7f * beat) * grown, .10f, 5, 6, Dark.TENDRIL, Dark.TENDRIL, FULL);
        }
        // Those they hold
        for (int id : e.struck()) {
            if (e.level().getEntity(id) instanceof LivingEntity f) {
                Vector3f at = v(f.getPosition(pt).subtract(here));
                coil(ps, buffer, at, f.getBbWidth() * .5f + .10f, f.getBbHeight(), age, id, 1, .075f);
                for (int i = 0; i < 4; i++) {
                    puff(ps, buffer, view, new Vector3f(at).add(0, f.getBbHeight() * (i + .5f) / 4, 0), f.getBbWidth() * 1.7f, age * .03f + i, id + i * 7, .5f);
                }
            }
        }
        // The shadow at the caster's feet, that all of it comes out of
        double drop = drop(caster);
        if (drop < 4) {
            for (int i = 0; i < 5; i++) {
                float a = i * 2.4f, r = i == 0 ? 0 : .7f * s;
                blot(ps, buffer, v(foot.x + Mth.cos(a) * r, foot.y - drop + .02 + i * .004, foot.z + Mth.sin(a) * r), (i == 0 ? 3.6f : 2.4f) * s * risen, a - age * .012f, seed + i * 27, .9f * risen);
            }
            if (!own) {
                ps.pushPose();
                ps.translate(foot.x, foot.y - drop, foot.z);
                rising(ps, buffer, view, 9, 1.1f * s, 0, 1.1f * s, .9f * s, age, .025f, seed + 9, .5f * risen);
                ps.popPose();
            }
        }
    }

    private static Vec3 v3(Vector3f a) {
        return new Vec3(a.x, a.y, a.z);
    }

    // ---------------------------------------------------------------- Total Eclipse

    private void eclipse(UmbraScene e, PoseStack ps, SceneBuffers buffer, WaterMesh.View view, float age, float pt) {
        float full = e.getSize(), r = e.radius(pt);
        if (r < .3f) {
            return;
        }
        int seed = e.getId() * 13;
        float ending = e.state() == 1 ? Mth.clamp(e.sinceFlash(pt) / UmbraScene.DAWN, 0, 1) : 0, whole = r / full;
        Vec3 aim = e.aim();
        // The darkness itself, over all of its land: no sky, no horizon, only slow smoke in the black
        BossMesh.sphere(Dark.plain(buffer), ps.last(), v(0, 0, 0), r, 28, 56, 0, 0, .66f, Dark.look(0, .3f, .75f, 1), FULL);
        float[] ground = new float[STEPS];
        // What it rolls out with (and, at the end, back in with): a breaker of darkness; then others, over the land it covers
        float front = e.state() == 1 ? r - .8f : e.front(age);
        int wave = UmbraScene.waveAt(age);
        if (front > .8f && front < full + 1) {
            float high = (wave == 0 || e.state() == 1 ? 4.2f : 3.2f) * Mth.clamp(front / 4, .3f, 1) * (e.state() == 1 || wave == 0 ? 1 : 1 - ramp(front, full * .86f, full));
            breaker(e, ps, buffer, view, pt, Math.min(front, r - .6f), high, age, seed + wave * 7, e.state() == 1 ? -1 : 1, ground);
        }
        if (view.eye().length() > r) {
            // From outside: the foot of it boiling
            heights(e, pt, r, ground);
            for (int i = 0; i < STEPS; i++) {
                float a = i * Mth.TWO_PI / STEPS, t = (age * .02f + hash(seed + i)) % 1;
                puff(ps, buffer, view, v(Mth.cos(a) * (r + .4f), ground[i] + 1.4 + 2.2 * t, Mth.sin(a) * (r + .4f)), 4.5f, a + t, seed + i * 3, .9f * Mth.sin(t * Mth.PI));
            }
            // and all of it smoking
            for (int i = 0; i < 46; i++) {
                float t = (age * .012f * (.7f + .6f * hash(seed + i * 23)) + hash(seed + i * 25)) % 1, a = i * 2.39996f, y = (i + .5f) / 46, rr = Mth.sqrt(1 - y * y), far = r * (.98f + .07f * t);
                puff(ps, buffer, view, v(Mth.cos(a) * rr * far, y * far + r * .06f * t, Mth.sin(a) * rr * far), r * (.24f + .22f * t), a + t, seed + i * 27, .95f * Mth.sin(t * Mth.PI));
            }
        } else {
            // Within: smoke lying over the land
            heights(e, pt, full * .55f, ground);
            for (int i = 0; i < 24; i++) {
                float a = i * 2.39996f + age * .0025f, rr = r * .9f * Mth.sqrt((i + .5f) / 24);
                Vector3f at = v(Mth.cos(a) * rr, ground[Math.floorMod(Math.round(a / Mth.TWO_PI * STEPS), STEPS)] * Math.min(1, rr / (full * .55f)) + 1.9, Mth.sin(a) * rr);
                // Never one over the eyes of the one who looks
                float clear = ramp(at.distance(view.eye()), 3, 7);
                puff(ps, buffer, view, at, 4.6f, a, seed + i * 5, .42f * whole * (1 - ending) * clear);
            }
        }
        // The black sun: nothing to be seen of it but the thin cold light behind it, and what drips from it
        float up = .82f, flat = Mth.cos(up), dist = r * .7f, disc = r * .15f, lit = ramp(age, UmbraScene.NIGHTFALL * .55f, UmbraScene.NIGHTFALL + 8) * (1 - ramp(ending, .5f, 1));
        Vector3f sun = v(aim.x * flat * dist, Mth.sin(up) * dist, aim.z * flat * dist), to = new Vector3f(view.eye()).sub(sun).normalize();
        BossMesh.sphere(Dark.plain(buffer), ps.last(), sun, disc, 22, 36, 0, 0, 1, Dark.BLACK, FULL);
        for (int i = 0; i < 9; i++) {
            float a = i * Mth.TWO_PI / 9 + .3f, long_ = disc * (.6f + 1.5f * hash(seed + i * 7)) * lit;
            Vector3f s1 = BossMesh.across(to), from = new Vector3f(s1).mul(Mth.cos(a) * disc * .93f).add(new Vector3f(to).mul(disc * .3f)).add(sun).add(0, -Math.abs(Mth.sin(a)) * disc * .8f, 0);
            whip(ps, buffer, from, new Vector3f(from).add(disc * .12f * Mth.sin(age * .03f + i), -long_ * .5f, 0), new Vector3f(from).add(0, -long_, 0), disc * .055f, disc * .03f, age * .3f, seed + i, Dark.BLACK);
        }
        if (lit > .01f) {
            // It draws in before each wave, and flares as it rolls
            float since = age - UmbraScene.NIGHTFALL - UmbraScene.FIRST_WAVE, beat = since < 0 ? UmbraScene.WAVE_EVERY + since : since % UmbraScene.WAVE_EVERY;
            float swell = since < -8 ? 0 : (1 - ramp(beat, 0, 12)) + ramp(beat, UmbraScene.WAVE_EVERY - 8, UmbraScene.WAVE_EVERY);
            lights.add(b -> {
                ring(ps, b, sun, to, disc * 1.005f, disc * (.026f + .02f * swell), 2.2f + age * .004f, .30f, lit * (.85f + .15f * swell));
                // Seen on the ground, too: a cold gleam over what lies below it
                RitualMesh.billboard(BossMesh.light(b, BossMesh.GLOW), ps, view, sun, disc * 5.5f, 0, -1, BossMesh.glow(0x5C6878, .16f * lit * (1 + swell)), FULL);
            });
        }
        // Eyes, far off in the dark, all round
        for (int i = 0; i < 9; i++) {
            float a = i * Mth.TWO_PI / 9 + hash(seed + i * 9) * .5f, rr = r * (.72f + .2f * hash(seed + i * 11));
            eyes(ps, view, v(Mth.cos(a) * rr, 1.2 + r * .16f * hash(seed + i * 13), Mth.sin(a) * rr), .16f + .12f * hash(seed + i * 15), age, seed + i * 17, ramp(age, UmbraScene.NIGHTFALL, UmbraScene.NIGHTFALL + 10) * (1 - ending));
        }
    }

    /** How many places round the caster the height of the ground is looked up at. */
    private static final int STEPS = 48;

    /** How high the ground is (from the scene's own height) all round, {@code r} out. Under a roof, or far below: as at the middle. */
    private static void heights(UmbraScene e, float pt, float r, float[] into) {
        Vec3 at = e.getPosition(pt);
        for (int i = 0; i < STEPS; i++) {
            float a = i * Mth.TWO_PI / STEPS;
            double h = e.level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(at.x + Mth.cos(a) * r), Mth.floor(at.z + Mth.sin(a) * r)) - at.y;
            into[i] = h > 7 ? 0 : (float) Math.max(h, -7);
        }
    }

    /**
     * A breaker of darkness, a ring of it {@code r} out rolling outwards ({@code way} 1) or in (-1), {@code high} at its
     * crest, which curls over and comes apart in claws and smoke.
     */
    private static void breaker(UmbraScene e, PoseStack ps, SceneBuffers buffer, WaterMesh.View view, float pt, float r, float high, float age, int seed, int way, float[] ground) {
        heights(e, pt, r, ground);
        int n = STEPS * 2;
        Vector3f[][] pts = new Vector3f[PROFILE.length][n + 1];
        float[][] u = new float[PROFILE.length][n + 1], w = new float[PROFILE.length][n + 1];
        int[][] c = new int[PROFILE.length][n + 1];
        int look = Dark.look(.45f, .12f, 1, 1), crest = Dark.look(1, 0, 1, 1);
        for (int j = 0; j <= n; j++) {
            float a = (j % n) * Mth.TWO_PI / n, y = floor(ground, (j % n) * .5f), h = high * rough(a, age, seed);
            for (int i = 0; i < PROFILE.length; i++) {
                float rr = Math.max(.05f, r + way * PROFILE[i][0] * high * .42f * (.8f + .4f * Mth.sin(a * 9 + age * .15f + i * .5f)));
                pts[i][j] = v(Mth.cos(a) * rr, y + PROFILE[i][1] * h - (PROFILE[i][1] < .01f ? .6f : 0), Mth.sin(a) * rr);
                c[i][j] = i >= 3 && i <= 6 ? crest : look;
            }
        }
        WaterMesh.grid(Dark.plain(buffer), ps.last(), pts, u, w, c, FULL);
        VertexConsumer solid = Dark.plain(buffer);
        int claws = Mth.clamp(Math.round(r * 5), 20, 110);
        for (int i = 0; i < claws; i++) {
            float a = (i + hash(seed + i * 3) * .8f) * Mth.TWO_PI / claws, h = high * rough(a, age, seed), y = floor(ground, a / Mth.TWO_PI * STEPS), rr = r + way * .4f * high * .42f;
            Vector3f out = v(Mth.cos(a) * way, 0, Mth.sin(a) * way);
            Vector3f dir = new Vector3f(out).add(0, .75f + .3f * Mth.sin(age * .2f + i), 0).normalize();
            BossMesh.horn(solid, ps.last(), v(Mth.cos(a) * rr, y + h * .93f, Mth.sin(a) * rr), dir, new Vector3f(out).mul(.35f).add(0, -.75f, 0), high * (.25f + .45f * hash(seed + i * 5)), high * .055f, 5, 6,
                    Dark.TENDRIL, Dark.TENDRIL, FULL);
        }
        int smoke = Mth.clamp(Math.round(r * 2.6f), 16, 64);
        for (int i = 0; i < smoke; i++) {
            float a = (i + hash(seed + i * 7)) * Mth.TWO_PI / smoke, t = (age * .05f + hash(seed + i * 9)) % 1, y = floor(ground, a / Mth.TWO_PI * STEPS), rr = Math.max(0, r - way * (t * 2.6f - .5f));
            Vector3f at = v(Mth.cos(a) * rr, y + high * rough(a, age, seed) * (.95f - .5f * t), Mth.sin(a) * rr);
            puff(ps, buffer, view, at, high * (.55f + .6f * t), a + t, seed + i * 11, .85f * Mth.sin(Math.min(1, t * 1.2f + .15f) * Mth.PI) * ramp(at.distance(view.eye()), 1.5f, 4));
        }
    }

    /** A breaker cut across: how far out, and how high (of its crest), from its back to its foot in front. */
    private static final float[][] PROFILE = {{-3.2f, 0}, {-2.3f, .24f}, {-1.4f, .60f}, {-.7f, .88f}, {-.05f, 1}, {.5f, .98f}, {.9f, .82f}, {.62f, .72f}, {.30f, .52f}, {.16f, .28f}, {.22f, .1f}, {.4f, 0}};

    /** How high a breaker is there, of its mean. */
    private static float rough(float a, float age, int seed) {
        return 1 + .16f * Mth.sin(a * 5 + age * .06f + seed) + .12f * Mth.sin(a * 11 - age * .09f) + .08f * Mth.sin(a * 23 + age * .13f);
    }

    private static float floor(float[] ground, float at) {
        int i = Mth.floor(at);
        return Mth.lerp(at - i, ground[Math.floorMod(i, STEPS)], ground[Math.floorMod(i + 1, STEPS)]);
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
        float clot = size * .42f * (1 - ramp(t, 0, .3f));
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
