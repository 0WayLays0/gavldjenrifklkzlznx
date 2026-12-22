package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.entity.alphard.AberrantBeast;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * The aberrant beast of Monstrous Bloom: a hunched body of dark flesh on four jointed legs, the front ones longer, bone
 * bursting out of its back in a row of curved spines, a long tail of flesh, a head that is mostly jaws (too wide, ringed
 * with teeth) and four small glowing red eyes. It lopes, its jaws gape and snap shut on a bite, and it gathers itself
 * and stretches out in a leap.
 */
public class AberrantBeastRenderer extends EntityRenderer<AberrantBeast> {
    public AberrantBeastRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 1;
    }

    /** Seen as long as its tail, head or legs are (they reach past its box). */
    @Override
    public boolean shouldRender(AberrantBeast beast, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return beast.shouldRender(x, y, z) && frustum.isVisible(beast.getBoundingBox().inflate(1.5));
    }

    @Override
    public ResourceLocation getTextureLocation(AberrantBeast beast) {
        return AlphardRender.FLESH;
    }

    private static Vector3f v(float x, float y, float z) {
        return new Vector3f(x, y, z);
    }

    /** The knee of a leg from {@code a} to {@code b}, its two bones {@code l1} and {@code l2} long, bending towards {@code pole}. */
    private static Vector3f knee(Vector3f a, Vector3f b, float l1, float l2, Vector3f pole) {
        Vector3f d = new Vector3f(b).sub(a);
        float len = Math.min(d.length(), l1 + l2 - 1.0E-3f);
        if (len < 1.0E-4f) {
            return new Vector3f(a).add(pole);
        }
        d.normalize();
        float x = (l1 * l1 - l2 * l2 + len * len) / (2 * len);
        float y = Mth.sqrt(Math.max(0, l1 * l1 - x * x));
        Vector3f side = new Vector3f(pole).sub(new Vector3f(d).mul(pole.dot(d))).normalize();
        return new Vector3f(a).add(new Vector3f(d).mul(x)).add(side.mul(y));
    }

    @Override
    public void render(AberrantBeast beast, float entityYaw, float pt, PoseStack ps, MultiBufferSource out, int light) {
        SceneBuffers buffer = SceneBuffers.begin();
        float age = beast.tickCount + pt;
        float bodyYaw = Mth.rotLerp(pt, beast.yBodyRotO, beast.yBodyRot);
        float limb = beast.walkAnimation.position(pt);
        float walk = Math.min(1, beast.walkAnimation.speed(pt) * 1.5f);
        float bite = age - beast.biteTick();
        float leap = age - beast.leapTick();
        boolean leaping = leap >= 0 && leap < 18 && !beast.onGround();
        float jaw = bite >= 0 && bite < 10 ? (bite < 3 ? bite / 3 : 1 - (bite - 3) / 7) : .15f + .1f * Mth.sin(age * .1f);
        float hurt = beast.hurtTime > 0 ? beast.hurtTime / 10f : 0;
        int tint = BossMesh.mix(AlphardRender.RAW, 0xFFFF7070, hurt);
        int seed = beast.getId() * 29;
        float hatch = AlphardRender.ramp(age, 0, 10);

        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-bodyYaw));
        ps.scale(.5f + .5f * hatch, .5f + .5f * hatch, .5f + .5f * hatch);
        PoseStack.Pose p = ps.last();
        VertexConsumer flesh = AlphardRender.flesh(buffer), bone = AlphardRender.bone(buffer);
        float bob = .06f * Mth.sin(limb * 1.2f) * walk + .03f * Mth.sin(age * .1f);
        float lift = leaping ? .3f : 0;
        Vector3f hips = v(0, 1.0f + bob + lift, -.55f), chest = v(0, 1.2f + bob + lift, .45f);
        // The body: a hunched mass from hips to chest, swelling at the shoulders
        AlphardRender.growth(flesh, p, new Vector3f(hips).lerp(chest, .5f), .55f, .45f, .85f, .02f * Mth.sin(age * .15f), light, tint);
        AlphardRender.growth(flesh, p, new Vector3f(chest).add(0, .1f, .1f), .6f, .5f, .45f, 0, light, tint);
        AlphardRender.growth(flesh, p, new Vector3f(hips), .45f, .4f, .4f, 0, light, tint);
        // Legs: the front longer, the back bent like a hound's; striding, or tucked in a leap
        for (int i = 0; i < 4; i++) {
            boolean front = i < 2;
            int side = i % 2 == 0 ? -1 : 1;
            float phase = limb * .6f + (i == 0 || i == 3 ? 0 : Mth.PI);
            Vector3f root = front ? v(side * .45f, chest.y - .1f, chest.z) : v(side * .38f, hips.y - .05f, hips.z);
            float stride = .45f * walk;
            Vector3f foot = v(side * (front ? .55f : .48f), Math.max(0, Mth.cos(phase)) * .25f * walk, root.z + stride * Mth.sin(phase) + (front ? .25f : -.1f));
            if (leaping) {
                foot = new Vector3f(root).add(side * .1f, -.5f, front ? .6f : -.6f);
            }
            float l1 = front ? .75f : .65f, l2 = front ? .75f : .7f;
            Vector3f k = knee(root, foot, l1, l2, front ? v(0, 0, -1) : v(0, 0, 1));
            BoneRender.tube(flesh, p, root, k, .2f, .14f, 7, light, tint);
            BoneRender.tube(flesh, p, k, foot, .13f, .09f, 7, light, tint);
            BoneRender.ball(flesh, p, k, .14f, light, tint);
            // Its ends closed (a tube is open at both ends)
            BoneRender.ball(flesh, p, root, .2f, light, tint);
            BoneRender.ball(flesh, p, foot, .09f, light, tint);
            // Bone claws at the foot
            for (int c = -1; c <= 1; c++) {
                AlphardRender.spike(bone, p, foot, v(c * .35f, -.15f, 1).normalize(), .22f, .04f, v(0, -.05f, 0), light);
            }
        }
        // Spines along its back, curving back
        for (int k = 0; k < 7; k++) {
            float t = k / 6f;
            Vector3f at = new Vector3f(hips).lerp(chest, t).add(0, .42f + .12f * Mth.sin(t * Mth.PI), 0);
            Vector3f dir = v(.15f * ((k % 2) * 2 - 1), 1, -.5f).normalize();
            AlphardRender.spike(bone, p, at, dir, .35f + .35f * Mth.sin(t * Mth.PI), .07f, v(0, 0, -.1f), light);
        }
        // A tail of flesh, lashing
        Vector3f tailBase = new Vector3f(hips).add(0, .05f, -.3f);
        AlphardRender.tentacle(flesh, bone, p, tailBase, new Vector3f(tailBase).add(.4f * Mth.sin(age * .12f), .1f, -.8f),
                new Vector3f(tailBase).add(.6f * Mth.sin(age * .1f + 1), -.3f, -1.5f), .18f, .04f, 9, .2f, age, 2, seed, light);
        // The head: a neck, a skull of bone, wide jaws of flesh ringed with teeth
        Vector3f neck = new Vector3f(chest).add(0, .15f, .45f);
        Vector3f head = new Vector3f(neck).add(0, -.05f + (leaping ? .1f : 0), .4f);
        BoneRender.tube(flesh, p, chest, neck, .32f, .26f, 8, light, tint);
        AlphardRender.growth(bone, p, new Vector3f(head).add(0, .12f, -.05f), .3f, .16f, .3f, 0, light, AlphardRender.IVORY);
        float gape = .1f + jaw * .55f;
        ps.pushPose();
        ps.translate(head.x, head.y, head.z);
        // Upper jaw raised, lower dropped, each a flattened lump with a row of teeth
        for (int j = 0; j < 2; j++) {
            ps.pushPose();
            ps.mulPose(Axis.XP.rotation(j == 0 ? -gape * .5f : gape));
            PoseStack.Pose q = ps.last();
            float y = j == 0 ? .05f : -.08f;
            BoneRender.blob(flesh, q, v(0, y, .3f), v(.32f, 0, 0), v(0, .1f, 0), v(0, 0, .36f), 10, 5, light, tint);
            for (int t = 0; t < 9; t++) {
                float a = (t / 8f - .5f) * Mth.PI * .9f;
                Vector3f base = v(Mth.sin(a) * .28f, y + (j == 0 ? -.06f : .06f), .3f + Mth.cos(a) * .3f);
                AlphardRender.spike(bone, q, base, v(0, j == 0 ? -1 : 1, .2f).normalize(), .14f + .06f * (t % 2), .03f, v(0, 0, 0), light);
            }
            ps.popPose();
        }
        // Four small eyes, glowing red, above the jaws
        VertexConsumer glow = AlphardRender.veins(buffer);
        for (int e = 0; e < 4; e++) {
            float x = (e - 1.5f) * .11f;
            Vector3f at = v(x, .26f - Math.abs(x) * .3f, .2f);
            BossMesh.plate(glow, ps.last(), at, v(1, 0, 0), v(0, 1, 0), .09f, AlphardRender.glow(.9f + .1f * Mth.sin(age * .3f + e)), AlphardRender.FULL);
        }
        ps.popPose();
        ps.popPose();
        buffer.flush(out);
        super.render(beast, entityYaw, pt, ps, out, light);
    }
}
