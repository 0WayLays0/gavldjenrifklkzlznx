package com.waylays.arcanes.client.render.umbra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.waylays.arcanes.client.render.BoneRender;
import com.waylays.arcanes.client.render.CosmosRender;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.ritual.RitualMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.client.render.WaterViews;
import com.waylays.arcanes.entity.umbra.UmbraScene;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Void Magic, drawn: the darkness round one who has given their body to it; a foe gone to their shadow on the ground; a
 * bubble with small worlds and a small enemy in it; a river of light in the hand, galaxies turning round; and the
 * eclipse: a night with its own stars, a black sun, its lances falling, thorns of the void round those they strike.
 */
public class UmbraSceneRenderer extends EntityRenderer<UmbraScene> {
    private static final ResourceLocation CORONA = VoidBodies.tex("corona"), STREAM = VoidBodies.tex("stream"), BUBBLE = VoidBodies.tex("bubble");
    private static final int FULL = VoidBodies.FULL;
    private static final Vector3f UP = new Vector3f(0, 1, 0), X = new Vector3f(1, 0, 0), Z = new Vector3f(0, 0, 1);
    private static final int COLD = 0xB8D0FF, PALE = 0xEEF4FF;
    /** The river's colours, from its heart out. */
    private static final int[] RIVER = {0xFFE8D0, 0xFFB47C, 0xFF6E96, 0xD848C8, 0x7A4CF0, 0x3C6CF0, 0x34B4C0};
    /** Under its light, the deep colours it is seen by against a bright sky. */
    private static final int[] DEEP = {0xE8547C, 0x7A2CC8, 0x2C3CC4, 0xF08850, 0xB02CA8, 0x1C2A8C};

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
        SceneBuffers buffer = SceneBuffers.begin();
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, e, pt);
        float age = e.age(pt);
        switch (e.getKind()) {
            case ASCENSION -> ascension(e, ps, buffer, view, age, pt);
            case ERASURE -> erasure(e, ps, buffer, view, age, pt);
            case ORB -> orb(e, ps, buffer, view, age, pt);
            case RIVER -> river(e, ps, buffer, view, age, pt);
            case ECLIPSE -> eclipse(e, ps, buffer, view, age, pt);
            case BURST -> burst(e, ps, buffer, view, age);
        }
        buffer.flush(out);
        super.render(e, entityYaw, pt, ps, out, light);
    }

    private static Vector3f v(double x, double y, double z) {
        return new Vector3f((float) x, (float) y, (float) z);
    }

    private static float ramp(float x, float a, float b) {
        return BossMesh.ramp(x, a, b);
    }

    private static float hash(int seed) {
        return BossMesh.hash(seed);
    }

    private static void spot(PoseStack ps, SceneBuffers buffer, WaterMesh.View view, ResourceLocation texture, Vector3f at, float size, float spin, int rgb, float k) {
        if (k > .004f) {
            RitualMesh.billboard(BossMesh.light(buffer, texture), ps, view, at, size, spin, -1, BossMesh.glow(rgb, k), FULL);
        }
    }

    /** Grains of starlight adrift round (0, y, 0), within {@code r} and {@code h} up, rising. */
    private static void motes(PoseStack ps, SceneBuffers buffer, WaterMesh.View view, int n, float r, float h, float age, float speed, int seed, float k) {
        for (int i = 0; i < n; i++) {
            float t = (age * speed * (.6f + .8f * hash(seed + i * 5)) + hash(seed + i * 7)) % 1;
            float a = hash(seed + i * 11) * Mth.TWO_PI + age * .01f * (i % 2 == 0 ? 1 : -1), rr = r * Mth.sqrt(hash(seed + i * 13));
            spot(ps, buffer, view, i % 6 == 0 ? VoidBodies.FLARE : BossMesh.MOTE, v(Mth.cos(a) * rr, t * h, Mth.sin(a) * rr),
                    (i % 6 == 0 ? .34f : .09f) * (.6f + .8f * hash(seed + i * 17)), 0, i % 5 == 0 ? 0xFFDCB4 : COLD, k * Mth.sin(t * Mth.PI));
        }
    }

    /** Tongues of darkness writhing out of a point on the ground, {@code r} far. */
    private static void tendrils(PoseStack ps, SceneBuffers buffer, int n, float r, float rise, float age, int seed, float grown) {
        VertexConsumer c = VoidBody.plain(buffer);
        for (int i = 0; i < n; i++) {
            float a = i * Mth.TWO_PI / n + hash(seed + i) * .7f, reach = r * (.6f + .5f * hash(seed + i * 3)) * grown;
            int segs = 9;
            Vector3f[] pts = new Vector3f[segs + 1];
            float[] radii = new float[segs + 1];
            for (int s = 0; s <= segs; s++) {
                float t = (float) s / segs;
                float turn = a + .55f * Mth.sin(age * .07f + i * 2.1f - t * 3) * t;
                pts[s] = v(Mth.cos(turn) * reach * t, .03 + rise * t * t * (.6f + .5f * Mth.sin(age * .09f + i * 1.7f)), Mth.sin(turn) * reach * t);
                radii[s] = .09f * (1 - t) + .008f;
            }
            BoneRender.sweep(c, ps.last(), pts, radii, 5, FULL, VoidBody.CLOTH);
        }
    }

    // ---------------------------------------------------------------- Umbral Ascension

    private void ascension(UmbraScene e, PoseStack ps, SceneBuffers buffer, WaterMesh.View view, float age, float pt) {
        LivingEntity caster = e.caster();
        if (caster == null) {
            return;
        }
        int seed = e.getId() * 31;
        float h = caster.getBbHeight(), turned = ramp(age, 2, UmbraScene.TURNING), fade = 1 - ramp(age, e.getLife() - 8, e.getLife());
        boolean own = caster == net.minecraft.client.Minecraft.getInstance().getCameraEntity()
                && net.minecraft.client.Minecraft.getInstance().options.getCameraType().isFirstPerson();
        // A pool of the void under them while they stand near the ground, its tongues feeling about
        double drop = drop(caster);
        float near = (float) Mth.clamp(1 - drop / 3, 0, 1) * turned * fade;
        if (near > .02f) {
            ps.pushPose();
            ps.translate(0, .02 - drop, 0);
            pool(ps, buffer, 1.35f * h / 1.8f, near, age, seed);
            tendrils(ps, buffer, 9, 2 * h / 1.8f, .32f, age, seed, near);
            ps.popPose();
        }
        if (!own) {
            motes(ps, buffer, view, 26, .95f * h / 1.8f, h * 1.25f, age, .012f, seed, .8f * turned * fade);
            // Behind them, a faint cold light, so that a body of darkness stands out even at night
            spot(ps, buffer, view, BossMesh.GLOW, v(0, h * .55, 0), h * 2.6f, 0, 0x33489A, .34f * turned * fade);
        }
        if (age < UmbraScene.TURNING + 6) {
            // As they turn: light torn out of them, a ring thrown out along the ground
            float k = Mth.sin(Mth.clamp(age / (UmbraScene.TURNING + 6), 0, 1) * Mth.PI);
            spot(ps, buffer, view, VoidBodies.FLARE, v(0, h * .6, 0), h * (1 + 2.4f * k), age * .04f, PALE, k * .9f);
            float r = (age / UmbraScene.TURNING) * 4.5f;
            int c = BossMesh.glow(COLD, .8f * (1 - Mth.clamp(age / (UmbraScene.TURNING + 6), 0, 1)));
            BossMesh.annulus(BossMesh.light(buffer, VoidBody.WHITE), ps.last(), v(0, .06, 0), X, Z, Math.max(0, r - .5f), r, 40, 6, 0, 0, 0xFF000000, c, FULL, true);
        }
        // Its darkness lashing out at the last one struck
        LivingEntity struck = e.target();
        float since = e.sinceFlash(pt);
        if (struck != null && since >= 0 && since < 9) {
            Vec3 d = struck.getPosition(pt).subtract(e.getPosition(pt));
            Vector3f from = v(0, h * .72, 0), to = v(d.x, d.y + struck.getBbHeight() * .55, d.z);
            float k = Mth.sin(since / 9 * Mth.PI);
            for (int i = 0; i < 4; i++) {
                Vector3f tip = new Vector3f(from).lerp(to, k), mid = new Vector3f(from).add(tip).mul(.5f)
                        .add((hash(seed + i * 3) - .5f) * 1.8f, .3f + .9f * hash(seed + i * 5), (hash(seed + i * 7) - .5f) * 1.8f);
                whip(ps, buffer, from, mid, tip, .1f, VoidBody.CLOTH);
            }
            spot(ps, buffer, view, VoidBodies.FLARE, to, 1.6f * k, 0, PALE, k);
        }
    }

    /** How far {@code e}'s feet are above the ground (99: further than a few blocks). */
    private static double drop(LivingEntity e) {
        net.minecraft.core.BlockPos.MutableBlockPos at = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int dy = 0; dy <= 4; dy++) {
            at.set(e.getX(), e.getY() - dy + (dy == 0 ? .01 : 0), e.getZ());
            var floor = e.level().getBlockState(at).getCollisionShape(e.level(), at);
            if (!floor.isEmpty()) {
                double top = at.getY() + floor.max(net.minecraft.core.Direction.Axis.Y);
                if (top <= e.getY() + .05) {
                    return e.getY() - top;
                }
            }
        }
        return 99;
    }

    /** A strand of darkness from {@code a} through towards {@code m} to {@code b}. */
    private static void whip(PoseStack ps, SceneBuffers buffer, Vector3f a, Vector3f m, Vector3f b, float thick, int look) {
        int segs = 12;
        Vector3f[] pts = new Vector3f[segs + 1];
        float[] radii = new float[segs + 1];
        for (int i = 0; i <= segs; i++) {
            float t = (float) i / segs, w = 1 - t;
            pts[i] = new Vector3f(a).mul(w * w).add(new Vector3f(m).mul(2 * w * t)).add(new Vector3f(b).mul(t * t));
            radii[i] = thick * (1 - t * .85f);
        }
        BoneRender.sweep(VoidBody.plain(buffer), ps.last(), pts, radii, 5, FULL, look);
    }

    /** A hole in the ground onto space, {@code r} across its half, its edge ragged and moving. */
    private static void pool(PoseStack ps, SceneBuffers buffer, float r, float k, float age, int seed) {
        int n = 40;
        Vector3f[][] pts = new Vector3f[3][n + 1];
        float[][] u = new float[3][n + 1], w = new float[3][n + 1];
        int[][] c = new int[3][n + 1];
        for (int j = 0; j <= n; j++) {
            float a = (j % n) * Mth.TWO_PI / n;
            float edge = r * k * (.86f + .1f * Mth.sin(a * 5 + age * .06f + seed) + .07f * Mth.sin(a * 9 - age * .09f) + .05f * Mth.sin(a * 14 + age * .13f));
            for (int i = 0; i < 3; i++) {
                float rr = i == 0 ? 0 : i == 1 ? edge * .85f : edge;
                pts[i][j] = v(Mth.cos(a) * rr, i == 2 ? 0 : .012, Mth.sin(a) * rr);
                u[i][j] = Mth.cos(a) * rr * .12f + .5f;
                w[i][j] = Mth.sin(a) * rr * .12f + .5f;
                c[i][j] = VoidBody.look(1, i == 2 ? 1 : .15f, .7f, 1);
            }
        }
        WaterMesh.grid(VoidBody.plain(buffer), ps.last(), pts, u, w, c, FULL);
    }

    // ---------------------------------------------------------------- Erasure

    /** How a foe being erased looks at {@code age}: how much has turned, how far down their shadow they are. */
    static float[] erased(UmbraScene e, float age, float pt) {
        float turned = ramp(age, 0, UmbraScene.ERASED), fallen = ramp(age, UmbraScene.ERASED - 1, UmbraScene.FLAT);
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
        LivingEntity t = e.seen;
        LivingEntity caster = e.caster();
        int seed = e.getId() * 17;
        float h = t == null ? 1.8f : t.getBbHeight();
        if (caster != null && age < 10) {
            // From the hand raised at them, a thread of nothing
            Vec3 d = UmbraScene.palm(caster, pt).subtract(e.getPosition(pt));
            float k = ramp(age, 0, 3) * (1 - ramp(age, 6, 10));
            Vector3f from = v(d.x, d.y, d.z), to = v(0, h * .6, 0);
            whip(ps, buffer, from, new Vector3f(from).add(to).mul(.5f).add(0, .25f, 0), to, .05f * k, VoidBody.BLACK);
            spot(ps, buffer, view, VoidBodies.FLARE, from, 1.1f * k, age * .1f, PALE, k);
        }
        float[] how = erased(e, age, pt);
        if (how[0] >= .995f && t != null) {
            // The whole of them gone to darkness, falling along the ground as the shadow they cast
            VoidBodies.draw(t, pt, ps, buffer, how[1] > .5f ? VoidBody.SHADOW : VoidBody.BODY, 0, how[1] < .6f ? 1 - how[1] : 0,
                    VoidBodies.cast(e.aim(), how[1], 1.25f));
        } else if (e.state() == 2 && t != null && how[0] > .01f) {
            // A shadow with no one left to cast it, fading at last
            VoidBodies.draw(t, pt, ps, buffer, VoidBody.turned(VoidBody.SHADOW, how[0]), 0, 0, VoidBodies.cast(e.aim(), 1, 1.25f));
        }
        // The instant they fall: a blade of white light where they stood, a ring over the ground, dust going up
        float flash = 1 - Mth.clamp(Math.abs(age - UmbraScene.FLAT + 2) / 5, 0, 1);
        if (e.state() == 1) {
            flash = Math.max(flash, .6f * (1 - Mth.clamp(e.sinceFlash(pt) / 8, 0, 1)));
        }
        if (flash > .01f) {
            RitualMesh.shaft(BossMesh.light(buffer, BossMesh.BEAM), ps.last(), view.eye(), v(0, -.1, 0), v(0, h * 2.6, 0), .5f * flash, BossMesh.glow(PALE, flash), FULL);
            spot(ps, buffer, view, VoidBodies.FLARE, v(0, h * .45, 0), 3.4f * flash, 0, PALE, flash);
        }
        float ring = (age - UmbraScene.FLAT + 2) / 12;
        if (ring > 0 && ring < 1) {
            float r = 3.4f * (1 - (1 - ring) * (1 - ring));
            BossMesh.annulus(BossMesh.light(buffer, VoidBody.WHITE), ps.last(), v(0, .05, 0), X, Z, r * .82f, r, 36, 5, 0, 0, 0xFF000000,
                    BossMesh.glow(COLD, .9f * (1 - ring)), FULL, true);
        }
        if (age > UmbraScene.FLAT - 4 && e.state() != 2) {
            motes(ps, buffer, view, 14, .5f, h * 1.3f, age, .02f, seed, .7f);
        }
    }

    // ---------------------------------------------------------------- World in Hand

    private void orb(UmbraScene e, PoseStack ps, SceneBuffers buffer, WaterMesh.View view, float age, float pt) {
        float closed = ramp(age, 0, UmbraScene.CLOSING);
        boolean thrown = e.state() == 1;
        float r = Mth.lerp(closed, 1.3f, .33f) * (thrown ? 1.25f : 1) * (1 + .02f * Mth.sin(age * .25f));
        int seed = e.getId();
        // The dark of space in it, on its far side only (what is in it stands before that); then the glass, its rim turned
        // to the eye
        inside(ps, buffer, view, r, closed);
        spot(ps, buffer, view, BUBBLE, v(0, 0, 0), r * 2.22f, 0, 0xFFFFFF, .95f);
        spot(ps, buffer, view, BossMesh.GLOW, v(0, 0, 0), r * 4.2f, 0, 0x5C78E0, .28f);
        // Five small worlds strung one over the other, turning, a thread of green light through them
        ResourceLocation[] worlds = {CosmosRender.MOON, CosmosRender.PLANET_ICE, CosmosRender.PLANET_OCEAN, CosmosRender.PLANET_GAS, CosmosRender.PLANET_EMBER};
        float[] at = {.74f, .44f, .06f, -.36f, -.76f}, big = {.07f, .1f, .13f, .16f, .09f};
        ps.pushPose();
        ps.mulPose(Axis.YP.rotation(age * .02f + seed));
        ps.mulPose(Axis.ZP.rotation(.18f));
        for (int i = 0; i < worlds.length; i++) {
            ps.pushPose();
            float a = i * 2.4f + age * .013f * (1 + i * .3f);
            ps.translate(r * .42f * Mth.cos(a), r * at[i] * .82f, r * .42f * Mth.sin(a));
            CosmosRender.planet(ps, buffer, worlds[i], r * big[i], age * .02f, v(-.6, .7, .4), .35f, 0xFFFFFF);
            CosmosRender.atmosphere(ps, buffer, r * big[i], i % 2 == 0 ? 0x64E0B0 : 0x7CA8FF, .8f);
            ps.popPose();
        }
        ps.popPose();
        if (thrown) {
            // Its wake
            Vec3 d = e.aim();
            for (int i = 1; i <= 7; i++) {
                float k = 1 - i / 8f;
                spot(ps, buffer, view, BossMesh.GLOW, v(-d.x * i * .3, -d.y * i * .3, -d.z * i * .3), r * 3.4f * k, 0, i % 2 == 0 ? 0x8C9CFF : 0xC48CFF, .5f * k);
            }
            BossMesh.annulus(BossMesh.light(buffer, VoidBody.WHITE), ps.last(), v(-d.x * .3, -d.y * .3, -d.z * .3), BossMesh.across(d.toVector3f()),
                    new Vector3f(d.toVector3f()).cross(BossMesh.across(d.toVector3f())), r * 1.1f, r * 1.7f, 28, 4, age * .3f, 0, BossMesh.glow(PALE, .7f), 0xFF000000, FULL, true);
        } else if (closed >= 1) {
            motes(ps, buffer, view, 8, r * 1.5f, r * 1.6f, age, .02f, seed * 3, .6f);
        }
        if (age < UmbraScene.CLOSING + 4) {
            float k = 1 - age / (UmbraScene.CLOSING + 4);
            spot(ps, buffer, view, VoidBodies.FLARE, v(0, 0, 0), 2.6f * k + .4f, age * .1f, PALE, k);
        }
    }

    /** The far side of a bubble {@code r} round, a window on space, always turned to the eye. */
    private static void inside(PoseStack ps, SceneBuffers buffer, WaterMesh.View view, float r, float closed) {
        Vector3f away = new Vector3f(view.eye()).negate();
        if (away.lengthSquared() < 1.0E-6f) {
            return;
        }
        away.normalize();
        Vector3f u = BossMesh.across(away), w = new Vector3f(away).cross(u);
        int look = VoidBody.look(1, 0, 1, .3f + .7f * closed);
        BossMesh.annulus(VoidBody.plain(buffer), ps.last(), new Vector3f(away).mul(r * .5f), u, w, 0, r * .9f, 36, 1, 0, 0, look, look, FULL, false);
    }

    // ---------------------------------------------------------------- River of Stars

    private void river(UmbraScene e, PoseStack ps, SceneBuffers buffer, WaterMesh.View view, float age, float pt) {
        LivingEntity caster = e.caster();
        if (caster == null || e.end == null || e.endO == null) {
            return;
        }
        Vec3 here = e.getPosition(pt), hand = UmbraScene.palm(caster, pt), look = caster.getViewVector(pt);
        Vec3 end = e.endO.lerp(e.end, pt);
        float grown = ramp(age, 0, 8);
        int seed = e.getId() * 7;
        // Its way: down out of the sky behind the caster, through their hand, out to where it burns
        int back = 9, on = 26, n = back + on;
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        right = right.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : right.normalize();
        Vec3 rise = right.scale(.7).add(0, .5, 0).subtract(look.scale(.8)).normalize();
        Vector3f[] way = new Vector3f[n + 1];
        float[] along = new float[n + 1];
        for (int i = 0; i <= n; i++) {
            Vec3 at;
            if (i < back) {
                float t = 1 - (float) i / back;
                at = hand.add(rise.scale(9 * t)).subtract(look.scale(2.2 * t * t));
            } else {
                at = UmbraScene.riverAt(hand, look, end, (i - back) / (double) on * grown);
            }
            way[i] = v(at.x - here.x, at.y - here.y, at.z - here.z);
            along[i] = (float) (i - back) / on;
        }
        Vector3f[] s1 = new Vector3f[n + 1], s2 = new Vector3f[n + 1];
        for (int i = 0; i <= n; i++) {
            Vector3f d = new Vector3f(way[Math.min(n, i + 1)]).sub(way[Math.max(0, i - 1)]);
            d = d.lengthSquared() < 1.0E-8f ? new Vector3f(0, 0, 1) : d.normalize();
            s1[i] = i == 0 ? BossMesh.across(d) : new Vector3f(s1[i - 1]).sub(new Vector3f(d).mul(s1[i - 1].dot(d))).normalize();
            s2[i] = new Vector3f(d).cross(s1[i]);
        }
        // Its colours first, as a body one cannot see through (light alone, added to a bright sky, only bleaches it): bands
        // of rose, violet and blue wound together
        VertexConsumer body = BossMesh.see(buffer, BossMesh.BEAM);
        int bands = 9;
        for (int k = 0; k < bands; k++) {
            Vector3f[] pts = new Vector3f[n + 1];
            int[] c = new int[n + 1];
            float out = Mth.sqrt((k + .5f) / bands);
            for (int i = 0; i <= n; i++) {
                float a = k * 2.39996f + along[i] * 2.6f - age * .04f, r = out * .5f * spread(along[i]);
                pts[i] = new Vector3f(way[i]).add(new Vector3f(s1[i]).mul(Mth.cos(a) * r)).add(new Vector3f(s2[i]).mul(Mth.sin(a) * r));
                c[i] = BossMesh.argb(DEEP[k % DEEP.length], .5f * bright(along[i]) * grown);
            }
            RitualMesh.thread(body, ps.last(), view.eye(), pts, .75f * (1.1f - .4f * out), c, FULL);
        }
        // Then its light: three broad ribbons of threads, crossing, flowing fast
        VertexConsumer stream = BossMesh.light(buffer, STREAM);
        for (int b = 0; b < 3; b++) {
            Vector3f[] side = new Vector3f[n + 1];
            float[] wide = new float[n + 1];
            int[] c = new int[n + 1];
            for (int i = 0; i <= n; i++) {
                float a = b * Mth.PI / 3 + age * .02f + along[i] * 1.4f;
                side[i] = new Vector3f(s1[i]).mul(Mth.cos(a)).add(new Vector3f(s2[i]).mul(Mth.sin(a)));
                wide[i] = 2.1f * spread(along[i]);
                c[i] = BossMesh.glow(RIVER[(b * 2 + 1) % RIVER.length], .5f * bright(along[i]) * grown);
            }
            WaterMesh.ribbon(stream, ps.last(), way, side, wide, c, .16f, age * .22f + b * .3f, FULL);
            Vector3f[] flip = new Vector3f[n + 1];
            for (int i = 0; i <= n; i++) {
                flip[i] = new Vector3f(side[i]).negate();
            }
            WaterMesh.ribbon(stream, ps.last(), way, flip, wide, c, .16f, age * .22f + b * .3f, FULL);
        }
        // Its threads, each its own colour, winding loosely about the others
        VertexConsumer beam = BossMesh.light(buffer, BossMesh.BEAM);
        int threads = 30;
        for (int k = 0; k < threads; k++) {
            float h1 = hash(seed + k * 3), h2 = hash(seed + k * 5), out = Mth.sqrt((k + .5f) / threads);
            int colour = RIVER[Math.min(RIVER.length - 1, (int) (out * RIVER.length))];
            Vector3f[] pts = new Vector3f[n + 1];
            int[] c = new int[n + 1];
            for (int i = 0; i <= n; i++) {
                float a = k * 2.39996f + along[i] * (2 + 2 * h1) - age * (.03f + .04f * h2);
                float r = out * .72f * spread(along[i]) * (1 + .25f * Mth.sin(along[i] * 9 + age * .2f + k));
                pts[i] = new Vector3f(way[i]).add(new Vector3f(s1[i]).mul(Mth.cos(a) * r)).add(new Vector3f(s2[i]).mul(Mth.sin(a) * r));
                float pulse = .55f + .45f * Mth.sin(along[i] * 14 - age * (.5f + .3f * h1) + k * 1.9f);
                c[i] = BossMesh.glow(colour, bright(along[i]) * pulse * grown * (.95f - .35f * out));
            }
            RitualMesh.thread(beam, ps.last(), view.eye(), pts, .05f + .07f * (1 - out), c, FULL);
        }
        // White-hot at its heart
        int[] core = new int[n + 1];
        for (int i = 0; i <= n; i++) {
            core[i] = BossMesh.glow(0xFFE6D2, .6f * bright(along[i]) * grown);
        }
        RitualMesh.thread(beam, ps.last(), view.eye(), way, .2f, core, FULL);
        // Stars carried down it
        for (int k = 0; k < 34; k++) {
            float t = (age * (.02f + .03f * hash(seed + k * 7)) + hash(seed + k * 11)) % 1, f = t * n;
            int i = Math.min(n - 1, (int) f);
            float a = k * 2.4f + age * .05f, r = .8f * spread(along[i]) * hash(seed + k * 13);
            Vector3f at = new Vector3f(way[i]).lerp(way[i + 1], f - i).add(new Vector3f(s1[i]).mul(Mth.cos(a) * r)).add(new Vector3f(s2[i]).mul(Mth.sin(a) * r));
            spot(ps, buffer, view, k % 4 == 0 ? VoidBodies.FLARE : BossMesh.MOTE, at, k % 4 == 0 ? .5f : .13f, 0, PALE, .9f * bright(along[i]) * grown);
        }
        // The hand closed on it, and where it strikes
        spot(ps, buffer, view, BossMesh.GLOW, way[back], 1.5f, 0, 0xFFC0B0, .55f * grown);
        spot(ps, buffer, view, VoidBodies.FLARE, way[n], 3.6f + .5f * Mth.sin(age * .9f), age * .06f, 0xFFE2D8, .9f * grown);
        spot(ps, buffer, view, BossMesh.GLOW, way[n], 4.6f, 0, 0xB070FF, .5f * grown);
        // Galaxies come to see, turning about the caster
        for (int k = 0; k < 6; k++) {
            float a = k * Mth.TWO_PI / 6 + age * .008f, d = 2.6f + 1.7f * hash(seed + k * 23), up = 1.2f + 2.4f * hash(seed + k * 29);
            Vec3 at = caster.getPosition(pt).subtract(here).add(Mth.cos(a) * d, up + .15 * Mth.sin(age * .03f + k), Mth.sin(a) * d);
            ps.pushPose();
            ps.translate(at.x, at.y, at.z);
            ps.mulPose(Axis.XP.rotation(.7f + hash(seed + k * 31) * 1.2f));
            ps.mulPose(Axis.YP.rotation(age * .02f * (k % 2 == 0 ? 1 : -1)));
            float size = .55f + .5f * hash(seed + k * 37);
            BossMesh.plate(BossMesh.light(buffer, CosmosRender.GALAXY), ps.last(), v(0, 0, 0), X, Z, size, BossMesh.glow(k % 2 == 0 ? 0xFFE2C8 : 0xC4D4FF, .85f * grown), FULL);
            ps.popPose();
        }
    }

    /** How wide the river is along its way (0 at the hand, 1 at its end; under 0 behind the caster): gathered in the fist. */
    private static float spread(float t) {
        return t < 0 ? .22f - t * 2.6f : .22f + .95f * (float) Math.pow(t, .7);
    }

    private static float bright(float t) {
        return t < 0 ? Math.max(0, 1 + t * 2.9f) : 1;
    }

    // ---------------------------------------------------------------- Total Eclipse

    private void eclipse(UmbraScene e, PoseStack ps, SceneBuffers buffer, WaterMesh.View view, float age, float pt) {
        float full = e.getSize(), r = e.radius(pt);
        if (r < .3f) {
            return;
        }
        int seed = e.getId() * 13;
        float night = r / full, ending = e.state() == 1 ? Mth.clamp(e.sinceFlash(pt) / UmbraScene.DAWN, 0, 1) : 0;
        Vec3 aim = e.aim();
        // The night itself: a dome that is a window on space from inside, a hill of stars from outside
        BossMesh.sphere(VoidBody.plain(buffer), ps.last(), v(0, 0, 0), r, 28, 56, 0, 0, .66f, VoidBody.NIGHT, FULL);
        // Its edge running over the ground
        BossMesh.annulus(BossMesh.light(buffer, VoidBody.WHITE), ps.last(), v(0, .08, 0), X, Z, r * .985f, r * 1.02f, 90, 40, 0, 0, BossMesh.glow(COLD, .7f),
                0xFF000000, FULL, true);
        // The black sun, high before the caster, near enough that its corona keeps within the dome (which would hide it)
        float up = .95f, flat = Mth.cos(up), dist = r * .66f;
        Vector3f sun = v(aim.x * flat * dist, Mth.sin(up) * dist, aim.z * flat * dist);
        float disc = r * .15f, lit = ramp(age, UmbraScene.NIGHTFALL * .5f, UmbraScene.NIGHTFALL + 14) * (1 - ending);
        float beat = age - UmbraScene.NIGHTFALL, strike = beat < 0 ? 99 : beat % UmbraScene.STRIKE_EVERY;
        // It swells before each blow, and falls back with it
        float gather = beat < 0 ? 0 : ramp(strike, UmbraScene.STRIKE_EVERY - UmbraScene.MARKED, UmbraScene.STRIKE_EVERY) + (1 - ramp(strike, 0, 9));
        disc *= 1 + .07f * gather;
        BossMesh.sphere(VoidBody.plain(buffer), ps.last(), sun, disc, 22, 36, 0, 0, 1, VoidBody.BLACK, FULL);
        Vector3f past = new Vector3f(sun).sub(view.eye()).normalize().mul(disc * .3f).add(sun);
        float breathe = 1 + .02f * Mth.sin(age * .07f) + .05f * gather;
        spot(ps, buffer, view, CORONA, past, disc * 2 / .345f * breathe, age * .0016f, 0xFFFFFF, lit);
        spot(ps, buffer, view, CORONA, past, disc * 2 / .345f * 1.2f, -age * .0011f + 1, 0x8FA8FF, (.5f + .3f * gather) * lit);
        spot(ps, buffer, view, BossMesh.GLOW, past, disc * 7.6f, 0, 0x4058B8, .55f * lit);
        prominences(ps, buffer, view, sun, disc, age, seed, lit);
        // The diamond: the last of the sun going out at its rim, then its first light as day comes back
        float diamond = Math.max((1 - Mth.clamp(Math.abs(age - UmbraScene.NIGHTFALL) / 16, 0, 1)), ending * (1 - ending) * 3);
        if (diamond > .01f) {
            Vector3f rim = new Vector3f(sun).add(new Vector3f(BossMesh.across(new Vector3f(sun).normalize())).mul(disc * .75f)).add(0, disc * .7f, 0);
            spot(ps, buffer, view, VoidBodies.FLARE, rim, disc * 6 * diamond, 0, 0xFFFFFF, diamond);
        }
        // Pale shafts falling from the corona
        for (int i = 0; i < 9; i++) {
            float a = i * Mth.TWO_PI / 9 + hash(seed + i) * .5f, rr = full * (.2f + .5f * hash(seed + i * 3));
            Vector3f foot = v(Mth.cos(a) * rr, 0, Mth.sin(a) * rr);
            float k = lit * (.06f + .06f * Mth.sin(age * .03f + i * 1.7f));
            RitualMesh.shaft(BossMesh.light(buffer, BossMesh.BEAM), ps.last(), view.eye(), sun, foot, 1.6f + 1.6f * hash(seed + i * 5), BossMesh.glow(0x8CA4FF, k), FULL);
        }
        falling(ps, buffer, view, sun, disc, full, age, seed, lit * night);
        lances(e, ps, buffer, view, age, pt, sun, disc, r, 1 - ending);
        motes(ps, buffer, view, 70, full * .8f, full * .4f, age, .003f, seed, .85f * night * (1 - ending));
    }

    /** Arches of fire standing on the black sun's rim, rising and falling back. */
    private static void prominences(PoseStack ps, SceneBuffers buffer, WaterMesh.View view, Vector3f sun, float disc, float age, int seed, float lit) {
        if (lit < .01f) {
            return;
        }
        Vector3f d = new Vector3f(sun).sub(view.eye()).normalize(), s1 = BossMesh.across(d), s2 = new Vector3f(d).cross(s1);
        VertexConsumer c = BossMesh.light(buffer, STREAM);
        for (int i = 0; i < 9; i++) {
            float t = (age * (.006f + .004f * hash(seed + i * 3)) + hash(seed + i * 5)) % 1, k = Mth.sin(t * Mth.PI);
            int turn = (int) (age * (.006f + .004f * hash(seed + i * 3)) + hash(seed + i * 5));
            float a = hash(seed + i * 7 + turn * 13) * Mth.TWO_PI, half = .07f + .15f * hash(seed + i * 11 + turn), high = (.10f + .30f * hash(seed + i * 13 + turn)) * k;
            for (int strand = 0; strand < 2; strand++) {
                int n = 14;
                Vector3f[] pts = new Vector3f[n + 1];
                int[] col = new int[n + 1];
                for (int q = 0; q <= n; q++) {
                    float u = q / (float) n * 2 - 1, b = a + half * u * (1 + .25f * strand), far = disc * (.99f + high * (1 - u * u) * (1 - .3f * strand));
                    pts[q] = new Vector3f(sun).add(new Vector3f(s1).mul(Mth.cos(b) * far)).add(new Vector3f(s2).mul(Mth.sin(b) * far));
                    col[q] = BossMesh.glow(strand == 0 ? 0xFFB6A0 : 0xB48CFF, lit * k * (.95f - .3f * strand));
                }
                RitualMesh.thread(c, ps.last(), view.eye(), pts, disc * (.055f - .02f * strand), col, FULL);
            }
        }
    }

    /** What light is left in the land drawn off it, in threads winding up into the sun. */
    private static void falling(PoseStack ps, SceneBuffers buffer, WaterMesh.View view, Vector3f sun, float disc, float full, float age, int seed, float lit) {
        if (lit < .01f) {
            return;
        }
        VertexConsumer c = BossMesh.light(buffer, BossMesh.BEAM);
        for (int i = 0; i < 16; i++) {
            float a = i * Mth.TWO_PI / 16 + hash(seed + i * 3) * .4f, far = full * (.35f + .45f * hash(seed + i * 7)), at = (age * (.009f + .006f * hash(seed + i * 5)) + hash(seed + i * 11)) % 1.5f;
            Vector3f foot = v(Mth.cos(a) * far, 0, Mth.sin(a) * far), side = new Vector3f(sun).sub(foot).normalize();
            Vector3f s1 = BossMesh.across(side), s2 = new Vector3f(side).cross(s1);
            int n = 22;
            Vector3f[] pts = new Vector3f[n + 1];
            int[] col = new int[n + 1];
            for (int q = 0; q <= n; q++) {
                // A length of it only, running up
                float t = Mth.clamp(at - .5f + .5f * q / n, 0, 1), w = t * 7 + a * 3, wide = full * .11f * Mth.sin(t * Mth.PI) * (1 - .4f * t);
                pts[q] = new Vector3f(foot).lerp(sun, t * t * (1.6f - .6f * t)).add(new Vector3f(s1).mul(Mth.cos(w) * wide)).add(new Vector3f(s2).mul(Mth.sin(w) * wide));
                col[q] = BossMesh.glow(i % 3 == 0 ? 0xFFD0B4 : 0x9CB4FF, lit * .5f * Mth.sin(q / (float) n * Mth.PI) * Mth.sin(Mth.clamp(at / 1.5f, 0, 1) * Mth.PI));
            }
            RitualMesh.thread(c, ps.last(), view.eye(), pts, .09f + .05f * hash(seed + i * 13), col, FULL);
        }
    }

    /**
     * The sun's blows: a hole opening onto the void under each one marked, a ring of light closing on them, then a lance of
     * the void thrown down from the sun, and thorns of it breaking out of the ground round them.
     */
    private void lances(UmbraScene e, PoseStack ps, SceneBuffers buffer, WaterMesh.View view, float age, float pt, Vector3f sun, float disc, float r, float k) {
        float beat = age - UmbraScene.NIGHTFALL, first = beat + UmbraScene.MARKED;
        if (first < 0 || k < .02f) {
            return;
        }
        // How far into its mark (0 to 1), and since the blow (ticks; none yet: under 0)
        float strike = beat < 0 ? -1 : beat % UmbraScene.STRIKE_EVERY;
        float mark = beat < 0 ? first / UmbraScene.MARKED : (strike - UmbraScene.STRIKE_EVERY + UmbraScene.MARKED) / UmbraScene.MARKED;
        Vec3 here = e.getPosition(pt);
        for (int id : e.struck()) {
            if (!(e.level().getEntity(id) instanceof LivingEntity f)) {
                continue;
            }
            Vec3 d = f.getPosition(pt).subtract(here);
            if (d.lengthSqr() > r * r) {
                continue;
            }
            int seed = id * 17;
            double drop = drop(f);
            float wide = Math.max(.9f, f.getBbWidth() * .5f + .55f), tall = f.getBbHeight();
            Vector3f foot = v(d.x, d.y - (drop > 5 ? 0 : drop) + .03, d.z), from = new Vector3f(foot).sub(sun).normalize().mul(disc * .9f).add(sun);
            float open = mark >= 0 ? ramp(mark, 0, .8f) : strike >= 0 && strike < 18 ? 1 - ramp(strike, 9, 18) : 0;
            if (open > .02f && drop < 5) {
                ps.pushPose();
                ps.translate(foot.x, foot.y, foot.z);
                pool(ps, buffer, wide * 1.35f, open * k, age, seed);
                ps.popPose();
            }
            if (mark >= 0) {
                // Closing in
                float ring = wide * (1.3f + 2.6f * (1 - mark) * (1 - mark));
                BossMesh.annulus(BossMesh.light(buffer, VoidBody.WHITE), ps.last(), new Vector3f(foot).add(0, .03f, 0), X, Z, ring, ring + .3f, 44, 6, 0, 0, BossMesh.glow(COLD, .9f * mark * k),
                        0xFF000000, FULL, true);
                RitualMesh.shaft(BossMesh.light(buffer, BossMesh.BEAM), ps.last(), view.eye(), from, foot, .10f + .30f * mark, BossMesh.glow(0x9CB0FF, .5f * mark * k), FULL);
            }
            // The lance: thrown in the last moment of the mark, there with the blow, thinning after it
            float reach = mark >= 0 ? ramp(mark, .8f, 1) : 1, body = (mark >= .8f ? reach : strike >= 0 && strike < 13 ? 1 - ramp(strike, 3, 13) : 0) * k;
            if (body > .02f) {
                Vector3f tip = new Vector3f(from).lerp(foot, reach);
                int n = 12;
                Vector3f[] pts = new Vector3f[n + 1];
                float[] radii = new float[n + 1];
                for (int q = 0; q <= n; q++) {
                    float t = (float) q / n;
                    pts[q] = new Vector3f(from).lerp(tip, t);
                    radii[q] = wide * body * (.20f + .55f * t * t) * (1 + .08f * Mth.sin(t * 19 - age * 1.7f)) * (reach < 1 ? 1 - .9f * t : 1);
                }
                BoneRender.sweep(VoidBody.plain(buffer), ps.last(), pts, radii, 12, FULL, VoidBody.BODY);
                RitualMesh.shaft(BossMesh.light(buffer, BossMesh.BEAM), ps.last(), view.eye(), from, tip, wide * 3.4f * body, BossMesh.glow(0x6C86FF, .8f * body), FULL);
                Vector3f way = new Vector3f(tip).sub(from).normalize(), s1 = BossMesh.across(way), s2 = new Vector3f(way).cross(s1);
                for (int s = 0; s < 3; s++) {
                    int m = 30;
                    Vector3f[] coil = new Vector3f[m + 1];
                    int[] col = new int[m + 1];
                    for (int q = 0; q <= m; q++) {
                        float t = (float) q / m, w = t * 11 - age * .9f + s * Mth.TWO_PI / 3, rr = wide * (.35f + .75f * t * t) * (1.25f - .35f * body);
                        coil[q] = new Vector3f(from).lerp(tip, t).add(new Vector3f(s1).mul(Mth.cos(w) * rr)).add(new Vector3f(s2).mul(Mth.sin(w) * rr));
                        col[q] = BossMesh.glow(s == 0 ? 0xFFC8B0 : COLD, body * (.3f + .7f * t));
                    }
                    RitualMesh.thread(BossMesh.light(buffer, STREAM), ps.last(), view.eye(), coil, .13f, col, FULL);
                }
            }
            if (mark < 0 && strike < 20) {
                float flash = 1 - ramp(strike, 0, 9), out = 1 - (1 - Mth.clamp(strike / 11, 0, 1)) * (1 - Mth.clamp(strike / 11, 0, 1));
                Vector3f mid = new Vector3f(foot).add(0, tall * .4f, 0);
                spot(ps, buffer, view, VoidBodies.FLARE, mid, wide * 5.5f * (.5f + .5f * flash), age * .05f, 0xFFFFFF, flash * k);
                spot(ps, buffer, view, BossMesh.GLOW, mid, wide * 5, 0, 0x5C74F0, .9f * flash * k);
                float ring = wide * (.8f + 4.2f * out);
                BossMesh.annulus(BossMesh.light(buffer, VoidBody.WHITE), ps.last(), new Vector3f(foot).add(0, .04f, 0), X, Z, Math.max(0, ring - .7f), ring, 44, 6, 0, 0, 0xFF000000,
                        BossMesh.glow(COLD, (1 - out) * k), FULL, true);
                // The thorns: out at once, back into the ground slowly
                float stand = Math.min(ramp(strike, -.5f, 2.5f), 1 - ramp(strike, 9, 19)) * k;
                if (stand > .02f && drop < 5) {
                    VertexConsumer c = VoidBody.plain(buffer);
                    for (int i = 0; i < 13; i++) {
                        float a = i * Mth.TWO_PI / 13 + .3f * hash(seed + i), rr = wide * (.75f + .55f * hash(seed + i * 3)), len = (.8f + .9f * hash(seed + i * 5)) * (.6f + .4f * tall / 1.8f) * stand;
                        Vector3f lean = v(Mth.cos(a) * (.35f + .4f * hash(seed + i * 7)), 1, Mth.sin(a) * (.35f + .4f * hash(seed + i * 7))).normalize();
                        BossMesh.horn(c, ps.last(), v(foot.x + Mth.cos(a) * rr, foot.y - .05, foot.z + Mth.sin(a) * rr), lean, v(-Mth.cos(a) * .25, .1, -Mth.sin(a) * .25), len,
                                .15f * (.6f + .4f * stand), 6, 5, VoidBody.BODY, VoidBody.CLOTH, FULL);
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- the void closing

    private void burst(UmbraScene e, PoseStack ps, SceneBuffers buffer, WaterMesh.View view, float age) {
        float size = e.getSize(), t = Mth.clamp(age / e.getLife(), 0, 1), out = 1 - (1 - t) * (1 - t), k = 1 - t;
        int seed = e.getId() * 19;
        VertexConsumer c = VoidBody.plain(buffer);
        // Splinters of the void thrown out, going to nothing
        for (int i = 0; i < 18; i++) {
            float a = i * 2.39996f, y = 1 - (i + .5f) / 9;
            float rr = Mth.sqrt(Math.max(0, 1 - y * y));
            Vector3f d = v(Mth.cos(a) * rr, y, Mth.sin(a) * rr);
            float far = size * out * (.5f + .7f * hash(seed + i));
            BossMesh.horn(c, ps.last(), new Vector3f(d).mul(far * .7f), d, v(0, 0, 0), size * .42f * k * (.6f + .6f * hash(seed + i * 3)), size * .07f * k, 5, 2, VoidBody.BODY,
                    VoidBody.CLOTH, FULL);
        }
        spot(ps, buffer, view, VoidBodies.FLARE, v(0, 0, 0), size * 3 * (.4f + out), t, 0xFFFFFF, k * k);
        spot(ps, buffer, view, BossMesh.GLOW, v(0, 0, 0), size * 3.2f * (.5f + out), 0, 0x6A80F0, .8f * k);
        float r = size * 1.7f * out;
        spot(ps, buffer, view, BUBBLE, v(0, 0, 0), r * 2, t * 2, COLD, .8f * k * k);
        for (int i = 0; i < 26; i++) {
            float a = hash(seed + i * 7) * Mth.TWO_PI, y = hash(seed + i * 9) * 2 - 1, rr = Mth.sqrt(1 - y * y), far = size * 1.5f * out * (.4f + .8f * hash(seed + i * 11));
            spot(ps, buffer, view, i % 5 == 0 ? VoidBodies.FLARE : BossMesh.MOTE, v(Mth.cos(a) * rr * far, y * far, Mth.sin(a) * rr * far), i % 5 == 0 ? .5f : .14f, 0, PALE, k);
        }
    }
}
