package com.waylays.arcanes.client.render.umbra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.BoneRender;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.spells.mixin.LivingEntityRendererInvoker;
import com.waylays.arcanes.spells.mixin.PlayerRendererInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import javax.annotation.Nullable;

/**
 * Any creature's body drawn in the void's own stuff ({@link VoidBody}), with its renderer's model as it moves right now:
 * standing where it is, or cast down flat as its shadow; and what the void dresses it in: white eyes and their rays,
 * hair floating as if under water, a cape torn at its hem.
 */
public final class VoidBodies {
    public static final ResourceLocation EYE = tex("eye"), RAY = tex("ray"), FLARE = tex("flare");
    public static final int FULL = 0xF000F0;
    /** Pixels of a model, in blocks. */
    private static final float PX = 1 / 16f;

    private VoidBodies() {}

    static ResourceLocation tex(String name) {
        return ArcanesOublies.id("textures/entity/umbra/" + name + ".png");
    }

    /**
     * {@code e} drawn in the void, the pose at its feet. {@code morph}: bends the whole of it (see {@link #cast}), or null.
     * {@code dressed}: 0 to 1, how much of the hair and cape there is; {@code eyes}: how bright its eyes are.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void draw(LivingEntity e, float pt, PoseStack ps, MultiBufferSource buffer, int look, float dressed, float eyes, @Nullable Matrix4f morph) {
        EntityRenderer<?> found = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e);
        if (!(found instanceof LivingEntityRenderer renderer)) {
            return;
        }
        EntityModel model = renderer.getModel();
        LivingEntityRendererInvoker invoker = (LivingEntityRendererInvoker) renderer;
        // One it killed does not fall over: it goes down as a shadow
        int deathTime = e.deathTime;
        e.deathTime = 0;
        ps.pushPose();
        try {
            if (morph != null) {
                ps.last().pose().mul(morph);
            }
            if (found instanceof PlayerRenderer && e instanceof AbstractClientPlayer player) {
                ((PlayerRendererInvoker) found).arcanes$setModelProperties(player);
            }
            // As LivingEntityRenderer does it, in its own words
            boolean sits = e.isPassenger() && e.getVehicle() != null && e.getVehicle().shouldRiderSit();
            model.attackTime = e.getAttackAnim(pt);
            model.riding = sits;
            model.young = e.isBaby();
            float body = Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot), head = Mth.wrapDegrees(Mth.rotLerp(pt, e.yHeadRotO, e.yHeadRot) - body);
            float pitch = Mth.lerp(pt, e.xRotO, e.getXRot());
            float size = e.getScale(), bob = e.tickCount + pt;
            ps.scale(size, size, size);
            invoker.arcanes$setupRotations(e, ps, bob, body, pt, size);
            ps.scale(-1, -1, 1);
            invoker.arcanes$scale(e, ps, pt);
            ps.translate(0, -1.501f, 0);
            float speed = 0, swing = 0;
            if (!sits) {
                speed = Math.min(1, e.walkAnimation.speed(pt));
                swing = e.walkAnimation.position(pt) * (e.isBaby() ? 3 : 1);
            }
            model.prepareMobModel(e, swing, speed, pt);
            model.setupAnim(e, swing, speed, bob, head, pitch);
            model.renderToBuffer(ps, buffer.getBuffer(VoidBody.of(renderer.getTextureLocation(e))), FULL, OverlayTexture.NO_OVERLAY, look);
            if (dressed > .01f && model instanceof HumanoidModel<?> human) {
                Vec3 v = e.getPosition(pt).subtract(e.xo, e.yo, e.zo);
                float pace = pt < .05f ? 0 : (float) Math.min(1.2, v.length() / Math.max(.05, pt));
                float along = (float) e.getDeltaMovement().horizontalDistance();
                hair(ps, VoidBody.plain(buffer), human.head, bob, e.getId(), dressed);
                cape(ps, VoidBody.plain(buffer), human.body, bob, Math.max(along, Math.min(pace, .6f)), dressed);
            }
            if (eyes > .01f && model instanceof HeadedModel headed) {
                ps.pushPose();
                headed.getHead().translateAndRotate(ps);
                ps.translate(0, -3.6f * PX, -4.72f * PX);
                eyes(ps, buffer, 2.05f * PX, 2.7f * PX, bob, e.getId(), eyes, -1);
                ps.popPose();
            }
        } finally {
            ps.popPose();
            e.deathTime = deathTime;
        }
    }

    /**
     * The way a body is cast on the ground as its shadow: {@code fallen} 0 (standing) to 1 (flat on the ground, stretched
     * {@code length} times its height towards {@code way}).
     */
    public static Matrix4f cast(Vec3 way, float fallen, float length) {
        float k = fallen * length;
        // Sheared over by its height, then pressed down to almost nothing (not quite: its parts keep their order)
        return new Matrix4f(1, 0, 0, 0, (float) way.x * k, 1 - fallen * .985f, (float) way.z * k, 0, 0, 0, 1, 0, 0, .025f * fallen, 0, 1);
    }

    // ---------------------------------------------------------------- the eyes

    /**
     * Two white eyes in the plane of the pose's X and Y, {@code gap} either side of its middle, {@code w} long, facing
     * {@code front} (1: +Z, -1: -Z), their rays reaching over the face and beyond.
     */
    public static void eyes(PoseStack ps, MultiBufferSource buffer, float gap, float w, float time, int seed, float k, int front) {
        PoseStack.Pose p = ps.last();
        float lid = 1;
        // A blink, now and then
        float beat = (time + seed * 17) % 130;
        if (beat < 5) {
            lid = Math.abs(beat - 2.5f) / 2.5f;
        }
        float glow = k * (.9f + .1f * Mth.sin(time * .21f + seed));
        VertexConsumer eye = BossMesh.light(buffer, EYE), ray = BossMesh.light(buffer, RAY), flare = BossMesh.light(buffer, FLARE);
        for (int s = -1; s <= 1; s += 2) {
            Vector3f at = new Vector3f(s * gap, 0, 0);
            // Their outer corners up (a model hangs head down: its Y runs the other way)
            float tilt = s * .16f * front;
            Vector3f u = new Vector3f(Mth.cos(tilt), Mth.sin(tilt), 0), v = new Vector3f(-u.y, u.x, 0);
            // The eye twice: once its size, once spilling over
            card(eye, p, at, u, v, w * .82f, w * .62f * lid, BossMesh.glow(0xFFFFFF, glow));
            card(eye, p, new Vector3f(0, 0, front * .002f).add(at), u, v, w * 1.5f, w * 1.1f * lid, BossMesh.glow(0x9CB8FF, glow * .45f));
            card(flare, p, new Vector3f(0, 0, front * .004f).add(at), u, v, w * 2.1f, w * 2.1f, BossMesh.glow(0xBFD2FF, glow * .5f * lid));
            for (int i = 0; i < 9; i++) {
                float h = BossMesh.hash(seed * 31 + i * 7 + (s > 0 ? 101 : 0));
                float a = i / 9f * Mth.TWO_PI + h * .7f + time * .0025f * (i % 2 == 0 ? 1 : -1);
                float breathe = .55f + .45f * Mth.sin(time * (.05f + .05f * h) + i * 2.1f);
                float len = w * (1.6f + 3.4f * h) * (.7f + .3f * breathe), wide = w * (.16f + .16f * h);
                Vector3f d = new Vector3f(Mth.cos(a), Mth.sin(a) * .8f, 0), side = new Vector3f(-d.y, d.x, 0).normalize().mul(wide);
                Vector3f a0 = new Vector3f(d).mul(w * .2f).add(at).add(0, 0, front * .006f), a1 = new Vector3f(d).mul(len).add(at).add(0, 0, front * .006f);
                int c = BossMesh.glow(0xA8C2FF, glow * lid * (.2f + .4f * breathe * h));
                BossMesh.quad2(ray, p, new Vector3f(a0).sub(side), new Vector3f(a0).add(side), new Vector3f(a1).add(side), new Vector3f(a1).sub(side),
                        0, 0, 0, 1, 1, 1, 1, 0, c, c, FULL);
            }
        }
    }

    /** A picture {@code hw} by {@code hh} (half its sides) round {@code at} in the plane of u, v, seen from both sides. */
    static void card(VertexConsumer c, PoseStack.Pose p, Vector3f at, Vector3f u, Vector3f v, float hw, float hh, int argb) {
        Vector3f x = new Vector3f(u).mul(hw), y = new Vector3f(v).mul(hh);
        BossMesh.quad2(c, p, new Vector3f(at).sub(x).sub(y), new Vector3f(at).add(x).sub(y), new Vector3f(at).add(x).add(y), new Vector3f(at).sub(x).add(y),
                0, 0, 1, 0, 1, 1, 0, 1, argb, argb, FULL);
    }

    // ---------------------------------------------------------------- the hair

    /** Locks of darkness rooted over the head (its model: 8 pixels a side, its middle 4 above its pivot), drifting up and out. */
    private static void hair(PoseStack ps, VertexConsumer c, ModelPart head, float time, int seed, float grown) {
        ps.pushPose();
        head.translateAndRotate(ps);
        PoseStack.Pose p = ps.last();
        int n = 46;
        for (int i = 0; i < n; i++) {
            float h1 = BossMesh.hash(seed * 7 + i * 13), h2 = BossMesh.hash(seed * 11 + i * 29), h3 = BossMesh.hash(seed * 3 + i * 41);
            // From a point on the head's top, back or sides (the model's Y runs down, its face looks towards -Z)
            float a = i * 2.39996f, r = Mth.sqrt((i + .5f) / n);
            float dx = Mth.cos(a) * r, dz = Mth.sin(a) * r;
            Vector3f root = new Vector3f(Mth.clamp(dx * 5.4f, -4.1f, 4.1f), -8, Mth.clamp(dz * 5.4f, -4.1f, 4.1f));
            boolean brow = dz < -.42f;
            if (r > .72f && !brow) {
                // The outer ones start down the sides and the nape
                root.y = -7.6f + 4.8f * h1;
            }
            // Up and out, then falling over in a loose curl to one side or the other; over the brow they stay short
            Vector3f out = new Vector3f(dx * 1.15f, r > .72f ? -.35f : -.8f, dz * 1.15f + .2f).normalize();
            float len = (brow ? 2.6f + 1.8f * h2 : 4.4f + 5.2f * h2) * grown;
            Vector3f curl = new Vector3f(out.z, 0, -out.x).mul(h3 > .5f ? .9f : -.9f).add(out.x * .5f, 1.75f, brow ? .1f : .45f);
            lock(c, p, root.mul(PX), out, curl, len * PX, (.62f + .4f * h1) * PX, time, i + seed, VoidBody.CLOTH);
        }
        ps.popPose();
    }

    /** One lock from {@code root} along {@code out} (unit), {@code curl}ing over, drawn to a point, swaying. */
    static void lock(VertexConsumer c, PoseStack.Pose p, Vector3f root, Vector3f out, Vector3f curl, float len, float thick, float time, int seed, int look) {
        int segs = 6;
        Vector3f[] pts = new Vector3f[segs + 1];
        float[] radii = new float[segs + 1];
        for (int k = 0; k <= segs; k++) {
            float t = (float) k / segs;
            float sway = Mth.sin(time * .06f + seed * 1.7f - t * 2.6f) * .16f * t, sway2 = Mth.cos(time * .047f + seed * 2.3f - t * 2.1f) * .13f * t;
            pts[k] = new Vector3f(out).mul(t * len).add(new Vector3f(curl).mul(t * t * len * .55f)).add(sway * len, sway2 * len * .7f, sway2 * len).add(root);
            radii[k] = thick * (1 - t * t) + thick * .04f;
        }
        BoneRender.sweep(c, p, pts, radii, 4, FULL, look);
    }

    // ---------------------------------------------------------------- the cape

    /** A cape from the shoulders down past the feet, torn at its hem, lifted by {@code pace} (blocks a tick), always moving. */
    private static void cape(PoseStack ps, VertexConsumer c, ModelPart body, float time, float pace, float grown) {
        ps.pushPose();
        body.translateAndRotate(ps);
        cloth(ps.last(), c, 5.2f * PX, 12.5f * PX, 25 * PX * grown, -.35f * PX, 2.7f * PX, 1, time, pace, 11, 13, VoidBody.CLOTH);
        ps.popPose();
    }

    /**
     * A cloth hung from a line across X, {@code top} half wide there and {@code hem} at its foot, {@code len} long, from
     * height {@code y0} and depth {@code z0}, hanging down {@code down} (1: towards +Y, -1: towards -Y) and back (+Z).
     */
    static void cloth(PoseStack.Pose p, VertexConsumer c, float top, float hem, float len, float y0, float z0, int down, float time, float pace, int cols,
                      int rows, int look) {
        Vector3f[][] pts = new Vector3f[rows + 1][cols + 1];
        float[][] u = new float[rows + 1][cols + 1], v = new float[rows + 1][cols + 1];
        int[][] argb = new int[rows + 1][cols + 1];
        float lift = Mth.clamp(.16f + pace * 2.1f, 0, 1.25f);
        for (int j = 0; j <= cols; j++) {
            float s = (float) j / cols * 2 - 1;
            // Torn: some of its strips hang longer than others
            float torn = .8f + .2f * BossMesh.hash(j * 37 + 5) + (j % 3 == 0 ? .1f : 0);
            float y = 0, z = 0;
            for (int i = 0; i <= rows; i++) {
                float t = (float) i / rows;
                if (i > 0) {
                    float bend = lift * (.35f + .65f * t) + .09f * Mth.sin(time * (.13f + pace * .5f) - t * 4.2f + s * 1.3f) * (.3f + t);
                    float step = len * torn / rows;
                    y += Mth.cos(bend) * step;
                    z += Mth.sin(bend) * step;
                }
                float wide = Mth.lerp((float) Math.pow(t, .75), top, hem);
                float fold = Mth.sin(s * 7.5f + time * .05f) * .055f * len * t + Mth.sin(time * .09f - t * 3 + s * 2.4f) * .03f * len * t;
                // Its top wraps forward over the shoulders
                float wrap = (1 - Mth.clamp(t * 6, 0, 1)) * s * s * top * .75f;
                pts[i][j] = new Vector3f(s * wide + Mth.sin(time * .04f + t * 2) * .02f * len * t, y0 + down * y, z0 + z + fold - wrap);
                u[i][j] = (float) j / cols;
                v[i][j] = t;
                argb[i][j] = look;
            }
        }
        WaterMesh.grid(c, p, pts, u, v, argb, FULL);
    }
}
