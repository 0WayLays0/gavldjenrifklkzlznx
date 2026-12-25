package com.waylays.arcanes.client.render.umbra;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.HumanoidModel;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.spells.mixin.LivingEntityRendererInvoker;
import com.waylays.arcanes.spells.mixin.PlayerRendererInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.function.Consumer;

/**
 * Any creature's body gone to darkness ({@link Dark}), drawn with its renderer's model as it moves right now: standing
 * where it is, or cast down flat as its shadow; and two points of white for eyes.
 */
public final class VoidBodies {
    public static final ResourceLocation EYE = tex("eye"), POINT = tex("point");
    public static final int FULL = 0xF000F0;
    /** Pixels of a model, in blocks. */
    private static final float PX = 1 / 16f;

    private VoidBodies() {}

    static ResourceLocation tex(String name) {
        return ArcanesOublies.id("textures/entity/umbra/" + name + ".png");
    }

    /**
     * {@code e} drawn as a shape of darkness, the pose at its feet. {@code morph}: bends the whole of it (see
     * {@link #cast}), or null. {@code eyes}: how wide its eyes are open (0: none).
     */
    public static void draw(LivingEntity e, float pt, PoseStack ps, MultiBufferSource buffer, int look, float eyes, @Nullable Matrix4f morph) {
        draw(e, pt, ps, buffer, look, eyes, morph, false);
    }

    /** As above; {@code hands}: with what it holds, gone to darkness too. */
    public static void draw(LivingEntity e, float pt, PoseStack ps, MultiBufferSource buffer, int look, float eyes, @Nullable Matrix4f morph, boolean hands) {
        draw(e, pt, ps, buffer, look, eyes, morph, hands, null);
    }

    /** As above; {@code pose}: has the last word on how its model stands. Returns where the middle of its head is, in the pose given (null: it has none that is known). */
    @Nullable
    @SuppressWarnings({"unchecked", "rawtypes"})
    static Vector3f draw(LivingEntity e, float pt, PoseStack ps, MultiBufferSource buffer, int look, float eyes, @Nullable Matrix4f morph, boolean hands, @Nullable Consumer<EntityModel<?>> pose) {
        EntityRenderer<?> found = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e);
        if (!(found instanceof LivingEntityRenderer renderer)) {
            return null;
        }
        Matrix4f given = new Matrix4f(ps.last().pose());
        Vector3f skull = null;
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
            if (pose != null) {
                pose.accept(model);
            }
            model.renderToBuffer(ps, buffer.getBuffer(Dark.of(renderer.getTextureLocation(e))), FULL, OverlayTexture.NO_OVERLAY, look);
            if (model instanceof HeadedModel headed) {
                ps.pushPose();
                headed.getHead().translateAndRotate(ps);
                skull = given.invert().transformPosition(ps.last().pose().transformPosition(new Vector3f(0, -4 * PX, 0)));
                if (eyes > .01f) {
                    ps.translate(0, -3.6f * PX, -4.72f * PX);
                    points(ps, buffer, new Vector3f(), new Vector3f(1, 0, 0), new Vector3f(0, -1, 0), 1.95f * PX, .95f * PX, eyes, 1);
                }
                ps.popPose();
            }
            if (hands && model instanceof ArmedModel armed) {
                HumanoidArm main = e.getMainArm();
                held(e, armed, main, e.getMainHandItem(), ps, buffer, look);
                held(e, armed, main.getOpposite(), e.getOffhandItem(), ps, buffer, look);
            }
        } finally {
            ps.popPose();
            e.deathTime = deathTime;
        }
        return skull;
    }

    /** One bare arm of {@code e}, as one sees one's own (as PlayerRenderer poses a hand), if it has any like ours; {@code dark} (0 to 1) of it gone over. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static void arm(LivingEntity e, boolean right, PoseStack ps, MultiBufferSource buffer, int light, float dark) {
        EntityRenderer<?> found = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e);
        if (!(found instanceof LivingEntityRenderer renderer) || !(renderer.getModel() instanceof HumanoidModel<?> model)) {
            return;
        }
        ModelPart arm = right ? model.rightArm : model.leftArm, sleeve = !(model instanceof PlayerModel<?> p) ? null : right ? p.rightSleeve : p.leftSleeve;
        ResourceLocation skin = renderer.getTextureLocation(e);
        arm.resetPose();
        arm.zRot = right ? .1f : -.1f;
        if (sleeve != null) {
            sleeve.copyFrom(arm);
        }
        VertexConsumer own = buffer.getBuffer(RenderType.entityCutoutNoCull(skin));
        arm.render(ps, own, light, OverlayTexture.NO_OVERLAY);
        if (sleeve != null) {
            sleeve.render(ps, own, light, OverlayTexture.NO_OVERLAY);
        }
        SceneBuffers b = SceneBuffers.begin();
        VertexConsumer black = b.getBuffer(Dark.of(skin));
        arm.render(ps, black, FULL, OverlayTexture.NO_OVERLAY, Dark.left(Dark.BODY, dark));
        if (sleeve != null) {
            sleeve.render(ps, black, FULL, OverlayTexture.NO_OVERLAY, Dark.left(Dark.BODY, dark));
        }
        b.flush(buffer);
    }

    /** What is in one hand, as ItemInHandLayer puts it there. */
    private static void held(LivingEntity e, ArmedModel model, HumanoidArm arm, ItemStack stack, PoseStack ps, MultiBufferSource buffer, int look) {
        if (stack.isEmpty()) {
            return;
        }
        boolean left = arm == HumanoidArm.LEFT;
        ps.pushPose();
        model.translateToHand(arm, ps);
        ps.mulPose(Axis.XP.rotationDegrees(-90));
        ps.mulPose(Axis.YP.rotationDegrees(180));
        ps.translate((left ? -1 : 1) * PX, .125f, -.625f);
        Minecraft.getInstance().gameRenderer.itemInHandRenderer.renderItem(e, stack, left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,
                left, ps, new Darkened(buffer, look), FULL);
        ps.popPose();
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

    /**
     * The way a body whose own yaw is {@code yaw} (radians) is pressed flat on what faces {@code face}, going {@code way} along
     * it, {@code size} of itself: seen from above, as one who crawls.
     */
    static Matrix4f pressed(float yaw, Vector3f face, Vector3f way, float size) {
        float n = Mth.sin(yaw), c = Mth.cos(yaw), thin = .012f;
        Vector3f side = new Vector3f(face).cross(way);
        // Its own axes (ahead, up, aside) laid on: the way, what it lies on, across
        Vector3f x = new Vector3f(way).mul(-n * size).add(new Vector3f(side).mul(c * size)), y = new Vector3f(face).mul(thin), z = new Vector3f(way).mul(c * size).add(new Vector3f(side).mul(n * size));
        return new Matrix4f(x.x, x.y, x.z, 0, y.x, y.y, y.z, 0, z.x, z.y, z.z, 0, 0, 0, 0, 1);
    }

    /**
     * The eyes of a shape lying on what faces {@code face}: in its head (its middle {@code skull}, as {@link #draw} tells it), side by
     * side across {@code way}, that leads from its feet to its head, and turned up a little to whoever looks, from {@code eye}.
     */
    static void lying(PoseStack ps, MultiBufferSource lights, Vector3f skull, Vector3f face, Vector3f way, Vector3f eye, float size, float open, float k) {
        Vector3f side = new Vector3f(face).cross(way).normalize(), to = new Vector3f(eye).sub(skull);
        to.sub(new Vector3f(face).mul(to.dot(face)));
        Vector3f out = to.lengthSquared() < 1.0E-4f ? new Vector3f(face) : to.normalize(.65f).add(face).normalize(), up = new Vector3f(side).cross(out).normalize();
        // Nearer to who looks, not higher: they are seen on the head from wherever it is
        Vector3f at = new Vector3f(way).mul(.03f * size).add(new Vector3f(face).mul(.02f)).add(skull), near = new Vector3f(eye).sub(at);
        near.mul(.17f / Math.max(.4f, near.length()));
        points(ps, lights, at.add(near), side, up, .135f * size, .088f * size, open, k);
    }

    // ---------------------------------------------------------------- the eyes

    /**
     * Two small cold white eyes round {@code at}, in the plane of {@code right} and {@code up}, each {@code gap} from
     * their middle and {@code w} long, {@code open} (0 to 1) wide, {@code k} bright.
     */
    static void eyes(PoseStack ps, MultiBufferSource buffer, Vector3f at, Vector3f right, Vector3f up, float gap, float w, float open, float k) {
        if (open < .03f || k < .01f) {
            return;
        }
        VertexConsumer eye = BossMesh.light(buffer, EYE);
        for (int s = -1; s <= 1; s += 2) {
            // Their outer corners up
            float tilt = s * .22f, c = Mth.cos(tilt), n = Mth.sin(tilt);
            Vector3f u = new Vector3f(right).mul(c).add(new Vector3f(up).mul(n)), v = new Vector3f(up).mul(c).sub(new Vector3f(right).mul(n));
            card(eye, ps.last(), new Vector3f(right).mul(s * gap).add(at), u, v, w, w * .5f * open, BossMesh.glow(0xF2F6FF, k));
        }
    }

    /** Two points of white: as {@link #eyes}, but no more than that, as eyes are from far off. */
    static void points(PoseStack ps, MultiBufferSource buffer, Vector3f at, Vector3f right, Vector3f up, float gap, float w, float open, float k) {
        if (open < .03f || k < .01f) {
            return;
        }
        VertexConsumer eye = BossMesh.light(buffer, POINT);
        for (int s = -1; s <= 1; s += 2) {
            Vector3f in = new Vector3f(right).mul(s * gap).add(at);
            card(eye, ps.last(), in, right, up, w, w * open, BossMesh.glow(0xFFFFFF, k));
            // And the cold they give off, faint
            card(eye, ps.last(), in, right, up, w * 3.4f, w * 2.2f * open, BossMesh.glow(0xBFD0F0, .20f * k));
        }
    }

    /** A picture {@code hw} by {@code hh} (half its sides) round {@code at} in the plane of u, v, seen from both sides. */
    private static void card(VertexConsumer c, PoseStack.Pose p, Vector3f at, Vector3f u, Vector3f v, float hw, float hh, int argb) {
        Vector3f x = new Vector3f(u).mul(hw), y = new Vector3f(v).mul(hh);
        BossMesh.quad2(c, p, new Vector3f(at).sub(x).sub(y), new Vector3f(at).add(x).sub(y), new Vector3f(at).add(x).add(y), new Vector3f(at).sub(x).add(y),
                0, 0, 1, 0, 1, 1, 0, 1, argb, argb, FULL);
    }
}
