package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.entity.alphard.AlphardScene;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Alphard's transfigurations, drawn: bone bursting from flesh-cracked ground, a lance of bone, flesh wrapping a body,
 * ground turned to living flesh with its growths, maws opened in walls gone to flesh, a cocoon, a carapace of plates
 * and spurs, a dome of roots and flesh, a swelling bloom, and a whole stretch of the world turned living.
 */
public class AlphardSceneRenderer extends EntityRenderer<AlphardScene> {
    private static final Vector3f UP = new Vector3f(0, 1, 0);
    private static final Vector3f X = new Vector3f(1, 0, 0), Z = new Vector3f(0, 0, 1);

    public AlphardSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(AlphardScene e) {
        return AlphardRender.FLESH;
    }

    @Override
    public boolean shouldRender(AlphardScene e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    /**
     * The light on it: the brightest of its block and the blocks round it. A maw sits on a wall's face, and its point
     * can fall just inside the wall, where there is no light at all: it was drawn black, as if it were not there.
     */
    @Override
    protected int getBlockLightLevel(AlphardScene e, BlockPos pos) {
        int best = super.getBlockLightLevel(e, pos);
        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
            best = Math.max(best, e.level().getBrightness(net.minecraft.world.level.LightLayer.BLOCK, pos.relative(d)));
        }
        return best;
    }

    @Override
    protected int getSkyLightLevel(AlphardScene e, BlockPos pos) {
        int best = super.getSkyLightLevel(e, pos);
        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
            best = Math.max(best, e.level().getBrightness(net.minecraft.world.level.LightLayer.SKY, pos.relative(d)));
        }
        return best;
    }

    @Override
    public void render(AlphardScene e, float entityYaw, float pt, PoseStack poseStack, MultiBufferSource out, int light) {
        SceneBuffers buffer = SceneBuffers.begin();
        float age = e.age(pt);
        float life = e.getLife();
        float fade = AlphardRender.ramp(age, 0, 8) * (1 - AlphardRender.ramp(age, life - 10, life));
        int seed = e.getId() * 97;
        switch (e.getKind()) {
            case SPINE -> spine(e, poseStack, buffer, age, life, seed, light);
            case SPEAR -> spear(e, poseStack, buffer, age, seed, light);
            case FLESH -> flesh(e, poseStack, buffer, age, life, seed, light);
            case FIELD -> field(e, poseStack, buffer, age, fade, seed, light, pt);
            case MAW -> maw(e, poseStack, buffer, age, fade, seed, light);
            case SHELL -> shell(e, poseStack, buffer, age, seed, light);
            case CARAPACE -> carapace(e, poseStack, buffer, age, pt, fade, seed, light);
            case GARDEN -> garden(e, poseStack, buffer, age, fade, seed, light);
            case BLOOM -> bloom(e, poseStack, buffer, age, seed, light);
            case WORLD -> world(e, poseStack, buffer, age, fade, seed, light);
            case BURST -> burst(e, poseStack, buffer, age, life, seed, light);
        }
        buffer.flush(out);
        super.render(e, entityYaw, pt, poseStack, out, light);
    }

    private static Vector3f v(float x, float y, float z) {
        return new Vector3f(x, y, z);
    }

    /** The ground cracking open in flesh: a disc of it {@code r} wide, its veins glowing {@code k}. */
    private static void fleshPatch(MultiBufferSource buffer, PoseStack.Pose p, Vector3f at, float r, float turn, float k, int light) {
        if (r <= .02f) {
            return;
        }
        VertexConsumer f = AlphardRender.flesh(buffer);
        Vector3f lifted = new Vector3f(at).add(0, .03f, 0);
        BossMesh.annulus(f, p, lifted, X, Z, 0, r * .55f, 20, Math.max(1, r), turn, 0, AlphardRender.RAW, AlphardRender.RAW, light, false);
        BossMesh.annulus(f, p, lifted, X, Z, r * .55f, r, Math.max(20, (int) (r * 10)), Math.max(2, r * 2), turn, 0, AlphardRender.RAW, AlphardRender.DARK, light,
                false);
        if (k > .01f) {
            AlphardRender.veinRing(AlphardRender.veins(buffer), p, new Vector3f(at).add(0, .06f, 0), X, Z, r * .35f, r * .95f, turn, k);
        }
    }

    // ---------------------------------------------------------------- Twisted Spine

    private static void spine(AlphardScene e, PoseStack ps, MultiBufferSource buffer, float age, float life, int seed, int light) {
        PoseStack.Pose p = ps.last();
        float r = e.getSize();
        boolean tentacle = e.state() == 1;
        // The ground cracks open in flesh, then the spine (or a tentacle, in a garden) bursts up out of it
        float crack = AlphardRender.ramp(age, 0, AlphardScene.SPINE_DELAY);
        float sink = AlphardRender.ramp(age, life - 10, life);
        fleshPatch(buffer, p, v(0, .03f, 0), r * (.6f + .6f * crack) * (1 - sink * .6f), seed * .1f, .9f * crack * (1 - sink), light);
        if (age < AlphardScene.SPINE_DELAY) {
            return;
        }
        float out = AlphardRender.ramp(age, AlphardScene.SPINE_DELAY, AlphardScene.SPINE_DELAY + 3);
        float grown = out * (1 - sink);
        VertexConsumer bone = AlphardRender.bone(buffer), flesh = AlphardRender.flesh(buffer);
        if (tentacle) {
            float h = 2.6f * grown;
            AlphardRender.tentacle(flesh, bone, p, v(0, -.2f, 0), v(.6f, h * .5f, -.3f), v(-.2f, h, .3f), .32f, .06f, 10, .4f, age, 3, seed, light);
            return;
        }
        float h = r * 2.6f * grown;
        // The great spine, twisted, and smaller ones splaying round it
        AlphardRender.spike(bone, p, v(0, -.3f, 0), UP, h + .3f, r * .32f, v(.15f, 0, -.1f), light);
        for (int k = 0; k < 6; k++) {
            float a = k * Mth.TWO_PI / 6 + AlphardRender.hash(seed + k) * .6f;
            float tilt = .5f + .3f * AlphardRender.hash(seed + k * 3);
            Vector3f dir = v(Mth.cos(a) * tilt, 1, Mth.sin(a) * tilt).normalize();
            Vector3f base = v(Mth.cos(a) * r * .35f, -.2f, Mth.sin(a) * r * .35f);
            AlphardRender.spike(bone, p, base, dir, h * (.35f + .3f * AlphardRender.hash(seed + k * 7)) + .2f, r * .12f, v(0, 0, 0), light);
        }
        // A collar of torn flesh round its foot
        AlphardRender.growth(flesh, p, v(0, .05f, 0), r * .55f, .25f * grown + .05f, r * .55f, 0, light, AlphardRender.RAW);
    }

    // ---------------------------------------------------------------- the lance

    private static void spear(AlphardScene e, PoseStack ps, MultiBufferSource buffer, float age, int seed, int light) {
        PoseStack.Pose p = ps.last();
        Vec3 a = e.aim();
        Vector3f dir = v((float) a.x, (float) a.y, (float) a.z);
        if (dir.lengthSquared() < 1.0E-4f) {
            dir.set(0, 0, 1);
        }
        dir.normalize();
        VertexConsumer bone = AlphardRender.bone(buffer), flesh = AlphardRender.flesh(buffer);
        float len = 2.6f;
        // Thrown point first: the bone shaft from behind to its point here, flesh still clinging at its back
        Vector3f back = new Vector3f(dir).mul(-len);
        BossMesh.horn(bone, p, back, dir, v(0, 0, 0), len + .2f, .14f, 7, 6, AlphardRender.STAINED, AlphardRender.IVORY, light);
        BossMesh.hornBase(bone, p, back, dir, .14f, 7, AlphardRender.STAINED, light);
        Vector3f side = BossMesh.across(dir);
        for (int k = 0; k < 4; k++) {
            // Barbs pointing back
            Vector3f at = new Vector3f(dir).mul(-len * (.2f + .15f * k));
            Vector3f out = new Vector3f(side).rotateAxis(k * Mth.HALF_PI, dir.x, dir.y, dir.z);
            Vector3f barb = new Vector3f(out).mul(.8f).add(new Vector3f(dir).mul(-.6f)).normalize();
            AlphardRender.spike(bone, p, at, barb, .35f, .05f, v(0, 0, 0), light);
        }
        AlphardRender.growth(flesh, p, new Vector3f(dir).mul(-len * .9f), .2f, .2f, .2f, .1f * Mth.sin(age * .8f), light, AlphardRender.RAW);
        AlphardRender.tentacle(flesh, bone, p, new Vector3f(dir).mul(-len * .9f), new Vector3f(dir).mul(-len * 1.2f).add(side.mul(.2f)),
                new Vector3f(dir).mul(-len * 1.5f), .08f, .02f, 5, .25f, age * 3, 0, seed, light);
    }

    // ---------------------------------------------------------------- Malleable Flesh

    private static void flesh(AlphardScene e, PoseStack ps, MultiBufferSource buffer, float age, float life, int seed, int light) {
        Entity t = e.target();
        float h = t == null ? 1.8f : t.getBbHeight();
        float w = t == null ? .6f : t.getBbWidth();
        PoseStack.Pose p = ps.last();
        float wrap = AlphardRender.ramp(age, 0, 10);
        float torn = e.need() <= 0 ? 0 : Mth.clamp((float) e.state() / e.need(), 0, 1);
        float pulse = .04f * Mth.sin(age * .5f);
        VertexConsumer flesh = AlphardRender.flesh(buffer), bone = AlphardRender.bone(buffer);
        // Lumps of flesh grown over the body, fewer as it is torn at
        int lumps = 7;
        for (int k = 0; k < lumps; k++) {
            if (k < torn * lumps) {
                continue;
            }
            float y = h * (.12f + .78f * k / (lumps - 1)) * wrap;
            float a = AlphardRender.hash(seed + k) * Mth.TWO_PI;
            float r = w * .5f + .08f;
            AlphardRender.growth(flesh, p, v(Mth.cos(a) * r * .5f, y, Mth.sin(a) * r * .5f), r * .9f, h * .12f + .05f, r * .9f, pulse * (k % 2 == 0 ? 1 : -1), light,
                    AlphardRender.RAW);
        }
        // Bands wound round it, writhing, and a few spurs pushing out
        for (int b = 0; b < 3; b++) {
            if (b < torn * 3 - .2f) {
                continue;
            }
            int n = 18;
            Vector3f[] pts = new Vector3f[n];
            float r = w * .5f + .2f;
            for (int k = 0; k < n; k++) {
                float u = (float) k / (n - 1);
                float a = u * Mth.TWO_PI * 1.6f + b * 2.1f + age * .04f;
                pts[k] = v(Mth.cos(a) * r, (h * (.1f + .85f * u) + b * .15f) * wrap, Mth.sin(a) * r);
            }
            BoneRender.curve(flesh, p, pts, .12f, .07f, 6, light, AlphardRender.SWOLLEN);
        }
        for (int k = 0; k < 4; k++) {
            float a = k * Mth.HALF_PI + .5f;
            Vector3f base = v(Mth.cos(a) * (w * .5f + .15f), h * (.3f + .15f * k) * wrap, Mth.sin(a) * (w * .5f + .15f));
            AlphardRender.spike(bone, p, base, v(Mth.cos(a), .4f, Mth.sin(a)).normalize(), .3f * wrap * (1 - torn), .05f, v(0, 0, 0), light);
        }
        AlphardRender.veinRing(AlphardRender.veins(buffer), p, v(0, .05f, 0), X, Z, w * .4f, w + .6f, age * .02f, .7f * wrap);
    }

    // ---------------------------------------------------------------- Carnivorous Ground

    private static void field(AlphardScene e, PoseStack ps, MultiBufferSource buffer, float age, float fade, int seed, int light, float pt) {
        PoseStack.Pose p = ps.last();
        float r = e.getSize() * (.3f + .7f * AlphardRender.ramp(age, 0, 14));
        fleshPatch(buffer, p, v(0, .04f, 0), r, seed * .05f, .5f + .3f * Mth.sin(age * .1f), light);
        if (fade < .01f) {
            return;
        }
        VertexConsumer flesh = AlphardRender.flesh(buffer), bone = AlphardRender.bone(buffer);
        // Its growths: tentacles standing up out of it, swaying; those by whoever it last seized whip towards them
        Entity struck = e.struck();
        float since = e.sinceFlash(pt);
        Vector3f prey = struck == null ? null : v((float) (struck.getX() - e.getX()), (float) (struck.getY() - e.getY()) + .8f, (float) (struck.getZ() - e.getZ()));
        int n = (int) (e.getSize() * 3);
        for (int k = 0; k < n; k++) {
            float d = r * Mth.sqrt(.1f + .9f * AlphardRender.hash(seed + k));
            float a = k * 2.39996f;
            Vector3f base = v(Mth.cos(a) * d, 0, Mth.sin(a) * d);
            float h = (.7f + .8f * AlphardRender.hash(seed + k * 5)) * fade;
            Vector3f tip = v(base.x + .3f * Mth.sin(age * .07f + k), h, base.z + .3f * Mth.cos(age * .06f + k));
            if (prey != null && since < 14 && base.distance(prey.x, 0, prey.z) < 3) {
                float lash = 1 - AlphardRender.ramp(since, 6, 14);
                tip.lerp(prey, lash * .9f);
            }
            Vector3f mid = new Vector3f(base).add(tip).mul(.5f).add(0, h * .2f, 0);
            AlphardRender.tentacle(flesh, bone, p, base, mid, tip, .1f + .05f * h, .03f, 6, .15f, age, k % 3 == 0 ? 1 : 0, seed + k, light);
        }
        // Bone teeth round its rim
        for (int k = 0; k < (int) (r * 4); k++) {
            float a = k * Mth.TWO_PI / (int) (r * 4) + AlphardRender.hash(seed + k * 11) * .3f;
            Vector3f base = v(Mth.cos(a) * r * .95f, 0, Mth.sin(a) * r * .95f);
            AlphardRender.spike(bone, p, base, v(-Mth.cos(a) * .3f, 1, -Mth.sin(a) * .3f).normalize(), (.25f + .25f * AlphardRender.hash(seed + k)) * fade, .06f,
                    v(0, 0, 0), light);
        }
    }

    // ---------------------------------------------------------------- Reinterpretation

    private static void maw(AlphardScene e, PoseStack ps, MultiBufferSource buffer, float age, float fade, int seed, int light) {
        PoseStack.Pose p = ps.last();
        Vec3 a = e.aim();
        Vector3f n = v((float) a.x, 0, (float) a.z);
        if (n.lengthSquared() < 1.0E-4f) {
            n.set(0, 0, 1);
        }
        n.normalize();
        Vector3f u = new Vector3f(n).cross(UP).normalize();
        Vector3f up = new Vector3f(UP);
        float open = AlphardRender.ramp(age, 0, 12) * fade;
        float breathe = 1 + .06f * Mth.sin(age * .2f);
        float r = AlphardScene.MAW_R * open * breathe;
        // The wall gone to flesh round it, ragged, its veins glowing; then the maw itself, its teeth
        VertexConsumer flesh = AlphardRender.flesh(buffer);
        Vector3f face = new Vector3f(n).mul(.05f);
        BossMesh.annulus(flesh, p, face, u, up, r * .9f, r * 1.9f, 28, 3, age * .005f, 0, AlphardRender.RAW, AlphardRender.DARK, light, true);
        AlphardRender.veinRing(AlphardRender.veins(buffer), p, new Vector3f(n).mul(.075f), u, up, r * 1.1f, r * 1.8f, age * .01f, .8f * open);
        // Tendrils of flesh spreading over the wall
        VertexConsumer bone = AlphardRender.bone(buffer);
        for (int k = 0; k < 7; k++) {
            float ang = k * Mth.TWO_PI / 7 + AlphardRender.hash(seed + k) * .5f;
            Vector3f dir = new Vector3f(u).mul(Mth.cos(ang)).add(new Vector3f(up).mul(Mth.sin(ang)));
            Vector3f base = new Vector3f(dir).mul(r * 1.6f).add(new Vector3f(n).mul(.05f));
            Vector3f tip = new Vector3f(dir).mul(r * (2.4f + .8f * AlphardRender.hash(seed + k * 3))).add(new Vector3f(n).mul(.05f));
            Vector3f mid = new Vector3f(base).add(tip).mul(.5f).add(new Vector3f(n).mul(.15f));
            AlphardRender.tentacle(flesh, bone, p, base, mid, tip, .1f * open, .02f, 5, .05f, age, 0, seed + k, light);
        }
        // The maw: lips, teeth and the dark beyond, drawn on the wall's face
        WoodRender.disc(AlphardRender.maw(buffer), p, new Vector3f(n).mul(.1f), u, up, r, 32, light, AlphardRender.RAW);
        if (e.sinceFlash(0) < 10) {
            AlphardRender.veinRing(AlphardRender.veins(buffer), p, new Vector3f(n).mul(.13f), u, up, r * .5f, r * 1.2f, 0, 1 - e.sinceFlash(0) / 10);
        }
    }

    // ---------------------------------------------------------------- Forced Mutation

    private static void shell(AlphardScene e, PoseStack ps, MultiBufferSource buffer, float age, int seed, int light) {
        Entity t = e.target();
        float h = t == null ? 1.8f : t.getBbHeight();
        float w = t == null ? .6f : t.getBbWidth();
        PoseStack.Pose p = ps.last();
        // It closes from the ground up, beats, swells before it splits
        float closed = AlphardRender.ramp(age, 0, 14);
        float swell = AlphardRender.ramp(age, AlphardScene.SHELL_TIME - 15, AlphardScene.SHELL_TIME);
        float beat = AlphardRender.beat(age, 12) * .05f + swell * .12f;
        float rx = (w * .5f + .35f) * (1 + beat), ry = (h * .5f + .3f) * (1 + beat * .6f);
        ps.pushPose();
        ps.translate(0, ry - .1f, 0);
        ps.scale(rx, ry, rx);
        BossMesh.sphere(AlphardRender.flesh(buffer), ps.last(), v(0, 0, 0), 1, 12, 20, age * .002f, 1 - closed, 1, AlphardRender.RAW, light);
        ps.popPose();
        VertexConsumer veins = AlphardRender.veins(buffer);
        for (int k = 0; k < 3; k++) {
            float y = (.3f + .25f * k) * h * closed;
            float rr = rx * Mth.sqrt(Math.max(0, 1 - ((y - ry + .1f) / ry) * ((y - ry + .1f) / ry))) + .02f;
            AlphardRender.veinRing(veins, p, v(0, y, 0), X, Z, rr * .96f, rr * 1.04f, age * .03f * (k + 1), (.4f + .6f * swell) * closed);
        }
        // Bone ridges along it
        VertexConsumer bone = AlphardRender.bone(buffer);
        for (int k = 0; k < 5; k++) {
            float a = k * Mth.TWO_PI / 5 + AlphardRender.hash(seed + k);
            Vector3f base = v(Mth.cos(a) * rx * .95f, ry * (.6f + .5f * AlphardRender.hash(seed + k * 3)) * closed, Mth.sin(a) * rx * .95f);
            AlphardRender.spike(bone, p, base, v(Mth.cos(a), .5f, Mth.sin(a)).normalize(), .3f * closed, .06f, v(0, 0, 0), light);
        }
    }

    // ---------------------------------------------------------------- Aberrant Carapace

    private static void carapace(AlphardScene e, PoseStack ps, MultiBufferSource buffer, float age, float pt, float fade, int seed, int light) {
        Entity body = e.caster();
        if (!(body instanceof LivingEntity living)) {
            return;
        }
        float h = living.getBbHeight(), w = living.getBbWidth();
        float yaw = Mth.rotLerp(pt, living.yBodyRotO, living.yBodyRot) * Mth.DEG_TO_RAD;
        float grown = AlphardRender.ramp(age, 0, 12) * fade;
        float hit = Math.max(0, 1 - e.sinceFlash(pt) / 8);
        int tint = BossMesh.mix(AlphardRender.RAW, 0xFFFFE0E0, hit);
        ps.pushPose();
        ps.mulPose(com.mojang.math.Axis.YP.rotation(-yaw));
        PoseStack.Pose p = ps.last();
        VertexConsumer flesh = AlphardRender.flesh(buffer), bone = AlphardRender.bone(buffer);
        float r = w * .5f + .14f;
        // Plates of bone over flesh round the chest and back, ribs across them
        for (int k = 0; k < 8; k++) {
            float a = k * Mth.TWO_PI / 8 + .2f;
            float y = h * (.42f + .08f * (k % 2));
            Vector3f c = v(Mth.sin(a) * r, y, Mth.cos(a) * r);
            BoneRender.blob(flesh, p, c, v(Mth.cos(a) * .22f, 0, -Mth.sin(a) * .22f).mul(grown), v(0, h * .17f, 0).mul(grown), v(Mth.sin(a) * .08f, 0, Mth.cos(a) * .08f),
                    8, 5, light, tint);
        }
        for (int k = 0; k < 4; k++) {
            float y = h * (.36f + .09f * k);
            int n = 10;
            Vector3f[] pts = new Vector3f[n];
            for (int i = 0; i < n; i++) {
                float a = Mth.PI * .25f + i * Mth.PI * 1.5f / (n - 1);
                pts[i] = v(Mth.sin(a + Mth.PI) * (r + .04f), y, Mth.cos(a + Mth.PI) * (r + .04f));
            }
            if (grown > .3f) {
                BoneRender.curve(bone, p, pts, .045f * grown, .045f * grown, 5, light, tint);
            }
        }
        // Spurs out of the shoulders and the back, pointing out and up
        for (int k = 0; k < 7; k++) {
            float side = k < 2 ? (k == 0 ? -1 : 1) : 0;
            Vector3f base, dir;
            if (k < 2) {
                base = v(side * (w * .5f + .05f), h * .78f, -.05f);
                dir = v(side, .7f, -.3f).normalize();
            } else {
                float yy = h * (.4f + .08f * (k - 2));
                base = v(.12f * ((k % 2) * 2 - 1), yy, -(r - .04f));
                dir = v(.3f * ((k % 2) * 2 - 1), .5f, -1).normalize();
            }
            AlphardRender.spike(bone, p, base, dir, (.45f + .15f * AlphardRender.hash(seed + k)) * grown, .07f, v(0, .05f, 0), light);
        }
        ps.popPose();
        // The spines it shoots at those too near: flying out from it to them
        Entity struck = e.struck();
        float since = e.sinceFlash(pt);
        if (struck != null && since < 6) {
            Vector3f to = v((float) (struck.getX() - e.getX()), (float) (struck.getY() - e.getY()) + struck.getBbHeight() * .5f, (float) (struck.getZ() - e.getZ()));
            Vector3f from = v(0, h * .55f, 0);
            Vector3f dir = new Vector3f(to).sub(from);
            float len = dir.length();
            if (len > .1f) {
                dir.div(len);
                for (int k = 0; k < 3; k++) {
                    float t = Mth.clamp(since / 4 + k * .08f, 0, 1);
                    Vector3f at = new Vector3f(from).lerp(to, t).add(BossMesh.across(dir).mul((k - 1) * .2f));
                    AlphardRender.spike(AlphardRender.bone(buffer), ps.last(), new Vector3f(at).sub(new Vector3f(dir).mul(.5f)), dir, .5f, .05f, v(0, 0, 0), light);
                }
            }
        }
    }

    // ---------------------------------------------------------------- Garden of Aberrations

    private static void garden(AlphardScene e, PoseStack ps, MultiBufferSource buffer, float age, float fade, int seed, int light) {
        PoseStack.Pose p = ps.last();
        float r = e.getSize();
        float grow = AlphardRender.ramp(age, 0, 24);
        fleshPatch(buffer, p, v(0, .04f, 0), r * grow, seed * .01f, .6f + .2f * Mth.sin(age * .08f), light);
        VertexConsumer flesh = AlphardRender.flesh(buffer), bone = AlphardRender.bone(buffer);
        // Roots arching from the rim up over the top, braided round each other: the dome
        int roots = 16;
        for (int k = 0; k < roots; k++) {
            float a = k * Mth.TWO_PI / roots + AlphardRender.hash(seed + k) * .15f;
            int n = 16;
            int shown = Math.max(2, (int) (n * grow * fade));
            Vector3f[] pts = new Vector3f[shown];
            for (int i = 0; i < shown; i++) {
                float u = (float) i / (n - 1);
                float th = u * Mth.HALF_PI * .98f;
                float twist = .18f * Mth.sin(u * 7 + k + age * .02f);
                float rr = r * Mth.cos(th);
                pts[i] = v(Mth.cos(a + twist) * rr, r * .8f * Mth.sin(th), Mth.sin(a + twist) * rr);
            }
            BoneRender.curve(flesh, p, pts, .5f, .18f, 7, light, k % 3 == 0 ? AlphardRender.SWOLLEN : AlphardRender.RAW);
        }
        // Rings of roots round it, low and higher
        for (int ring = 0; ring < 3; ring++) {
            float th = (.15f + .25f * ring) * Mth.HALF_PI;
            float rr = r * Mth.cos(th), y = r * .8f * Mth.sin(th);
            if (grow * fade < .3f + .25f * ring) {
                continue;
            }
            int n = 40;
            Vector3f[] pts = new Vector3f[n + 1];
            for (int i = 0; i <= n; i++) {
                float a = i * Mth.TWO_PI / n;
                pts[i] = v(Mth.cos(a) * rr, y + .2f * Mth.sin(a * 5 + ring), Mth.sin(a) * rr);
            }
            BoneRender.curve(flesh, p, pts, .25f, .25f, 6, light, AlphardRender.DARK);
        }
        // Thorns of bone on its inside and out, and its veins glowing round its foot
        for (int k = 0; k < 24; k++) {
            float a = k * 2.39996f;
            float th = AlphardRender.hash(seed + k * 3) * Mth.HALF_PI * .8f;
            Vector3f at = v(Mth.cos(a) * r * Mth.cos(th), r * .8f * Mth.sin(th), Mth.sin(a) * r * Mth.cos(th));
            Vector3f out = new Vector3f(at).normalize().mul(k % 2 == 0 ? 1 : -1);
            AlphardRender.spike(bone, p, at, out, .6f * grow * fade, .09f, v(0, 0, 0), light);
        }
        AlphardRender.veinRing(AlphardRender.veins(buffer), p, v(0, .06f, 0), X, Z, r * .9f, r * 1.05f, age * .01f, .9f * fade);
        // Tentacles standing in it, swaying
        for (int k = 0; k < (int) r; k++) {
            float d = r * (.3f + .5f * AlphardRender.hash(seed + k * 13));
            float a = AlphardRender.hash(seed + k * 17) * Mth.TWO_PI;
            Vector3f base = v(Mth.cos(a) * d, 0, Mth.sin(a) * d);
            float h = (1.5f + AlphardRender.hash(seed + k) * 1.5f) * grow * fade;
            AlphardRender.tentacle(flesh, bone, p, base, new Vector3f(base).add(.4f, h * .5f, 0), new Vector3f(base).add(-.2f, h, .3f), .2f, .04f, 8, .5f, age, 2,
                    seed + k, light);
        }
    }

    // ---------------------------------------------------------------- Monstrous Bloom

    private static void bloom(AlphardScene e, PoseStack ps, MultiBufferSource buffer, float age, int seed, int light) {
        PoseStack.Pose p = ps.last();
        float g = AlphardScene.BLOOM_GROW;
        float swell = AlphardRender.ramp(age, 0, g);
        float open = AlphardRender.ramp(age, g, g + 6);
        float wilt = AlphardRender.ramp(age, g + 20, e.getLife());
        float beat = AlphardRender.beat(age, Math.max(6, 16 - swell * 10)) * .06f * (1 - open);
        fleshPatch(buffer, p, v(0, .04f, 0), (1.2f + 1.6f * swell) * (1 - wilt * .7f), seed * .03f, .9f * (1 - wilt), light);
        VertexConsumer flesh = AlphardRender.flesh(buffer), bone = AlphardRender.bone(buffer);
        float s = .5f + 1.5f * swell;
        // The pod, before it splits: a swelling mass of flesh, beating
        if (open < 1) {
            AlphardRender.growth(flesh, p, v(0, s * .7f, 0), s * .6f, s * .75f, s * .6f, beat, light, AlphardRender.SWOLLEN);
        }
        // Petals of flesh closed over it, then thrown open, then wilting into the ground
        for (int k = 0; k < 6; k++) {
            float a = k * Mth.TWO_PI / 6 + AlphardRender.hash(seed + k) * .2f;
            Vector3f out = v(Mth.cos(a), 0, Mth.sin(a));
            float lean = Mth.lerp(open, .15f, 1.2f) + wilt * .6f;
            Vector3f base = new Vector3f(out).mul(s * .45f);
            Vector3f tip = new Vector3f(out).mul(s * (.2f + lean)).add(0, s * (1.6f - lean * .7f) * (1 - wilt * .8f), 0);
            Vector3f mid = new Vector3f(out).mul(s * (.75f + .3f * lean)).add(0, s * .8f * (1 - wilt * .7f), 0);
            AlphardRender.tentacle(flesh, bone, p, base, mid, tip, .35f * s, .08f, 8, .05f, age, 1, seed + k, light);
            AlphardRender.spike(bone, p, tip, new Vector3f(tip).sub(mid).normalize(), .4f * s * (1 - wilt), .07f, v(0, 0, 0), light);
        }
        if (open < .5f) {
            AlphardRender.veinRing(AlphardRender.veins(buffer), p, v(0, s * .7f, 0), X, Z, s * .58f, s * .66f, age * .05f, .5f + 4 * beat);
        }
    }

    // ---------------------------------------------------------------- Incoherent World

    /** The ground's height under each block of the world (relative to the scene), looked for every second. */
    private static float[] heights(AlphardScene e, int side) {
        Level level = e.level();
        if (e.heights != null && e.heights.length == side * side && level.getGameTime() - e.heightsAt < 20) {
            return e.heights;
        }
        float[] hs = new float[side * side];
        int x0 = Mth.floor(e.getX()) - side / 2, z0 = Mth.floor(e.getZ()) - side / 2, y0 = Mth.floor(e.getY());
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int i = 0; i < side; i++) {
            for (int j = 0; j < side; j++) {
                float found = Float.NaN;
                for (int dy = 3; dy >= -4; dy--) {
                    m.set(x0 + i, y0 + dy, z0 + j);
                    if (!level.getBlockState(m).getCollisionShape(level, m).isEmpty()) {
                        m.move(0, 1, 0);
                        if (level.getBlockState(m).getCollisionShape(level, m).isEmpty()) {
                            found = (float) (y0 + dy + 1 - e.getY());
                            break;
                        }
                    }
                }
                hs[i * side + j] = found;
            }
        }
        e.heights = hs;
        e.heightsAt = level.getGameTime();
        return hs;
    }

    /** How far the living ground stands over the block at corner ({@code i}, {@code j}), breathing (the same for every block sharing it). */
    private static float breath(float age, int i, int j) {
        return .04f + .035f * (1 + Mth.sin(age * .12f + i * .7f + j * .5f));
    }

    private static void world(AlphardScene e, PoseStack ps, MultiBufferSource buffer, float age, float fade, int seed, int light) {
        int side = Math.max(3, (int) e.getSize());
        int tier = e.state();
        float spread = AlphardRender.ramp(age, 0, 30);
        float half = side / 2f;
        float[] hs = heights(e, side);
        float ox = Mth.floor(e.getX()) - side / 2 - (float) e.getX(), oz = Mth.floor(e.getZ()) - side / 2 - (float) e.getZ();
        PoseStack.Pose p = ps.last();
        VertexConsumer flesh = AlphardRender.flesh(buffer), bone = AlphardRender.bone(buffer), veins = AlphardRender.veins(buffer);
        float hitK = Math.max(0, 1 - e.sinceFlash(0) / 10);
        // The ground, block by block, spreading out from Hydra: flesh breathing over it, veins pulsing. One skin: each
        // corner rises and falls with the corners it shares with the blocks round it (each block used to breathe on its
        // own, opening slits between them), and a wall of flesh hangs from each block down to a lower one beside it (the
        // steps of the ground used to be open, seen through)
        boolean[] living = new boolean[side * side];
        for (int i = 0; i < side; i++) {
            for (int j = 0; j < side; j++) {
                float h = hs[i * side + j];
                float cx = ox + i + .5f, cz = oz + j + .5f;
                living[i * side + j] = !Float.isNaN(h) && Math.max(Math.abs(cx), Math.abs(cz)) / half <= spread * fade;
            }
        }
        for (int i = 0; i < side; i++) {
            for (int j = 0; j < side; j++) {
                if (!living[i * side + j]) {
                    continue;
                }
                float h = hs[i * side + j];
                float cx = ox + i + .5f, cz = oz + j + .5f;
                // Corners: 0 (-x, -z), 1 (-x, +z), 2 (+x, +z), 3 (+x, -z)
                float b0 = breath(age, i, j), b1 = breath(age, i, j + 1), b2 = breath(age, i + 1, j + 1), b3 = breath(age, i + 1, j);
                Vector3f a = v(cx - .5f, h + b0, cz - .5f), b = v(cx - .5f, h + b1, cz + .5f), c = v(cx + .5f, h + b2, cz + .5f), dd = v(cx + .5f, h + b3, cz - .5f);
                BossMesh.quad(flesh, p, a, b, c, dd, 0, 0, 0, 1, 1, 1, 1, 0, AlphardRender.RAW, AlphardRender.RAW, light, UP);
                // Walls down to the lower ground beside it (or a block's depth at its edge)
                for (int s = 0; s < 4; s++) {
                    int ni = i + (s == 0 ? -1 : s == 2 ? 1 : 0), nj = j + (s == 1 ? 1 : s == 3 ? -1 : 0);
                    boolean inside = ni >= 0 && nj >= 0 && ni < side && nj < side && living[ni * side + nj];
                    float below = inside ? hs[ni * side + nj] : h - 1;
                    if (below >= h - .01f) {
                        continue;
                    }
                    Vector3f e0, e1;
                    float f0, f1;
                    switch (s) {
                        case 0 -> {
                            e0 = a;
                            e1 = b;
                            f0 = b0;
                            f1 = b1;
                        }
                        case 1 -> {
                            e0 = b;
                            e1 = c;
                            f0 = b1;
                            f1 = b2;
                        }
                        case 2 -> {
                            e0 = c;
                            e1 = dd;
                            f0 = b2;
                            f1 = b3;
                        }
                        default -> {
                            e0 = dd;
                            e1 = a;
                            f0 = b3;
                            f1 = b0;
                        }
                    }
                    float drop = inside ? 0 : .02f;
                    Vector3f l0 = v(e0.x, below + (inside ? f0 : drop), e0.z), l1 = v(e1.x, below + (inside ? f1 : drop), e1.z);
                    Vector3f out = v(s == 0 ? -1 : s == 2 ? 1 : 0, 0, s == 1 ? 1 : s == 3 ? -1 : 0);
                    BossMesh.quad(flesh, p, e0, l0, l1, e1, 0, 0, 0, h - below, 1, h - below, 1, 0, AlphardRender.DARK, AlphardRender.DARK, light, out);
                }
                float vein = .25f + .25f * Mth.sin(age * .15f - (Math.abs(cx) + Math.abs(cz)) * .6f) + hitK * .5f;
                if ((i * 7 + j * 3 + seed) % 4 == 0 && vein > .3f) {
                    Vector3f up = v(0, .015f, 0);
                    BossMesh.quad(veins, p, new Vector3f(a).add(up), new Vector3f(b).add(up), new Vector3f(c).add(up), new Vector3f(dd).add(up), 0, 0, 0, 1, 1, 1, 1, 0,
                            AlphardRender.glow(vein * .6f), AlphardRender.glow(vein * .6f), AlphardRender.FULL, UP);
                }
            }
        }
        // What grows out of it, more and worse at each level: bone spines (2), tentacles (3), twisted pillars and arches
        // of flesh (4), and at the last a rot: more of all
        int count = side * (tier >= 5 ? 2 : 1);
        for (int k = 0; k < count; k++) {
            int i = (int) (AlphardRender.hash(seed + k * 3) * side), j = (int) (AlphardRender.hash(seed + k * 5) * side);
            float h = hs[Math.min(side * side - 1, i * side + j)];
            if (Float.isNaN(h)) {
                continue;
            }
            float cx = ox + i + .5f, cz = oz + j + .5f;
            float d = Math.max(Math.abs(cx), Math.abs(cz)) / half;
            float shown = AlphardRender.ramp(spread * fade - d, 0, .2f);
            if (shown <= 0 || (Math.abs(cx) < 1.5f && Math.abs(cz) < 1.5f)) {
                continue;
            }
            Vector3f base = v(cx, h, cz);
            int what = k % 4;
            if (what == 0 || tier < 2) {
                // Bone growths, low
                AlphardRender.spike(bone, p, base, v(.2f * Mth.sin(k), 1, .2f * Mth.cos(k)).normalize(), (.4f + .5f * AlphardRender.hash(seed + k)) * shown, .1f,
                        v(0, 0, 0), light);
                AlphardRender.growth(flesh, p, base, .3f, .15f * shown, .3f, 0, light, AlphardRender.DARK);
            } else if (what == 1) {
                AlphardRender.spike(bone, p, base, v(.3f * Mth.cos(k), 1, .3f * Mth.sin(k)).normalize(), (1.4f + 1.4f * AlphardRender.hash(seed + k * 9)) * shown, .2f,
                        v(.2f, 0, -.1f), light);
            } else if (what == 2 && tier >= 3) {
                float th = (1.6f + AlphardRender.hash(seed + k * 7) * 1.4f) * shown;
                AlphardRender.tentacle(flesh, bone, p, base, new Vector3f(base).add(.5f, th * .5f, 0), new Vector3f(base).add(-.3f, th, .4f), .25f, .05f, 8, .6f, age, 2,
                        seed + k, light);
            } else if (what == 3 && tier >= 4) {
                // A twisted pillar of flesh, bending over into an arch
                float th = (2.5f + AlphardRender.hash(seed + k * 13) * 2) * shown;
                float a = AlphardRender.hash(seed + k * 17) * Mth.TWO_PI;
                Vector3f to = new Vector3f(base).add(Mth.cos(a) * 2.5f, 0, Mth.sin(a) * 2.5f);
                Vector3f top = new Vector3f(base).add(to).mul(.5f).add(0, th, 0);
                int n = 14;
                Vector3f[] pts = new Vector3f[n];
                for (int s = 0; s < n; s++) {
                    float t = (float) s / (n - 1);
                    pts[s] = AlphardRender.bezier(base, top, to, t).add(.15f * Mth.sin(t * 9 + age * .05f), 0, .15f * Mth.cos(t * 7 + age * .05f));
                }
                BoneRender.curve(flesh, p, pts, .4f, .3f, 7, light, AlphardRender.RAW);
                for (int s = 2; s < n - 2; s += 3) {
                    AlphardRender.spike(bone, p, pts[s], v(Mth.sin(s), .6f, Mth.cos(s)).normalize(), .4f, .07f, v(0, 0, 0), light);
                }
            }
        }
        // Its rim: a ridge of bone teeth all round, along the blocks' edges
        if (spread * fade >= .98f) {
            int teeth = side * 2;
            for (int k = 0; k < teeth; k++) {
                float t = (float) k / teeth * 4;
                int edge = Math.min(3, (int) t);
                float f = t - edge;
                float x = edge == 0 ? ox + f * side : edge == 1 ? ox + side : edge == 2 ? ox + side - f * side : ox;
                float z = edge == 0 ? oz : edge == 1 ? oz + f * side : edge == 2 ? oz + side : oz + side - f * side;
                int i = Mth.clamp(Mth.floor(x - ox - (edge == 1 ? .5f : 0)), 0, side - 1), j = Mth.clamp(Mth.floor(z - oz - (edge == 2 ? .5f : 0)), 0, side - 1);
                float h = hs[i * side + j];
                if (Float.isNaN(h)) {
                    continue;
                }
                AlphardRender.spike(bone, p, v(x, h, z), v(-x * .1f / half, 1, -z * .1f / half).normalize(), .5f + .4f * AlphardRender.hash(seed + k), .1f,
                        v(0, 0, 0), light);
            }
        }
    }

    // ---------------------------------------------------------------- bursts

    private static void burst(AlphardScene e, PoseStack ps, MultiBufferSource buffer, float age, float life, int seed, int light) {
        PoseStack.Pose p = ps.last();
        float t = Mth.clamp(age / life, 0, 1);
        float size = e.getSize();
        VertexConsumer flesh = AlphardRender.flesh(buffer), bone = AlphardRender.bone(buffer);
        int kind = e.state();
        if (kind == 4) {
            // A weapon twisting: veins wound round the point, tightening
            for (int k = 0; k < 3; k++) {
                AlphardRender.veinRing(AlphardRender.veins(buffer), p, v(0, (k - 1) * .2f, 0), X, Z, (.6f - t * .4f) * (1 + .3f * k), (.7f - t * .4f) * (1 + .3f * k),
                        age * .2f * (k + 1), 1 - t);
            }
            return;
        }
        // Chunks of flesh and splinters of bone thrown out, falling, then gone into the ground
        int n = kind == 3 ? 40 : 18;
        float reach = kind == 3 ? size : 1.5f * size;
        for (int k = 0; k < n; k++) {
            float a = AlphardRender.hash(seed + k) * Mth.TWO_PI;
            float out = reach * (.4f + .6f * AlphardRender.hash(seed + k * 3)) * Mth.sqrt(t);
            float up = (kind == 3 ? 3 : 1.6f) * AlphardRender.hash(seed + k * 5);
            float y = up * t * 4 * (1 - t) + (kind == 1 ? 0 : .8f) * (1 - t);
            Vector3f at = v(Mth.cos(a) * out, Math.max(0, y), Mth.sin(a) * out);
            float s = (.12f + .15f * AlphardRender.hash(seed + k * 7)) * (1 - t * t) * (kind == 3 ? 1.6f : 1);
            if (k % 3 == 0) {
                AlphardRender.spike(bone, p, at, v(Mth.cos(a), .5f, Mth.sin(a)).normalize(), s * 3, s * .4f, v(0, 0, 0), light);
            } else {
                AlphardRender.growth(flesh, p, at, s, s * .8f, s, 0, light, AlphardRender.RAW);
            }
        }
        fleshPatch(buffer, p, v(0, .03f, 0), reach * (.5f + .5f * t) * (1 - t * .5f), seed * .01f, 1 - t, light);
    }
}
