package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.entity.alphard.ParasiteLimb;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Vector3f;

/**
 * Alphard's Parasite Limb: a tentacle of dark flesh pushed up out of a mound of it, bone spurs along it, a claw of three
 * hooked bones at its end. It sways, looking for prey, and lashes out at it: it strikes, it wraps round and holds, or it
 * swings up and flings. It comes up out of the ground, and goes back into it.
 */
public class ParasiteLimbRenderer extends EntityRenderer<ParasiteLimb> {
    public ParasiteLimbRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = .6f;
    }

    /** Seen as long as any of its reach is (its box is only its foot: lashing out, it left it and vanished from view). */
    @Override
    public boolean shouldRender(ParasiteLimb limb, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return limb.shouldRender(x, y, z) && frustum.isVisible(limb.getBoundingBox().inflate(ParasiteLimb.REACH + 1, 2, ParasiteLimb.REACH + 1));
    }

    @Override
    public ResourceLocation getTextureLocation(ParasiteLimb limb) {
        return AlphardRender.FLESH;
    }

    @Override
    public void render(ParasiteLimb limb, float entityYaw, float pt, PoseStack ps, MultiBufferSource out, int light) {
        SceneBuffers buffer = SceneBuffers.begin();
        float age = limb.tickCount + pt;
        float risen = AlphardRender.ramp(age, 0, ParasiteLimb.RISE);
        float hurt = limb.hurtTime > 0 ? limb.hurtTime / 10f : 0;
        int seed = limb.getId() * 41;
        PoseStack.Pose p = ps.last();
        VertexConsumer flesh = AlphardRender.flesh(buffer), bone = AlphardRender.bone(buffer);
        int tint = BossMesh.mix(AlphardRender.RAW, 0xFFFF8080, hurt);
        // The mound it comes out of
        AlphardRender.growth(flesh, p, new Vector3f(0, .05f, 0), .7f, .3f * risen + .05f, .7f, .03f * Mth.sin(age * .2f), light, tint);
        float h = 2.7f * risen;
        // At rest it sways; lashing out, its tip goes to the prey and back
        Vector3f tip = new Vector3f(.5f * Mth.sin(age * .06f + seed), h, .5f * Mth.cos(age * .05f + seed));
        Vector3f mid = new Vector3f(-.3f * Mth.sin(age * .04f), h * .55f, .3f * Mth.cos(age * .045f));
        float since = age - limb.actionTick();
        Entity prey = limb.victim();
        if (prey != null && since >= 0 && since < 22) {
            Vector3f to = new Vector3f((float) (prey.getX() - limb.getX()), (float) (prey.getY() - limb.getY()) + prey.getBbHeight() * .5f,
                    (float) (prey.getZ() - limb.getZ()));
            float reach = Math.min(to.length(), (float) ParasiteLimb.REACH);
            if (to.lengthSquared() > 1.0E-4f) {
                to.normalize().mul(reach);
            }
            float k;
            switch (limb.action()) {
                case 1 -> k = since < 4 ? since / 4 : since < 16 ? 1 : 1 - (since - 16) / 6;
                case 2 -> {
                    k = since < 5 ? since / 5 : 1 - (since - 5) / 17;
                    // Flinging: it swings up past its prey
                    to.add(0, 1.6f * AlphardRender.ramp(since, 3, 8), 0);
                }
                default -> k = since < 3 ? since / 3 : 1 - (since - 3) / 19;
            }
            k = Mth.clamp(k, 0, 1);
            k = k * k * (3 - 2 * k);
            tip.lerp(to, k);
            mid.lerp(new Vector3f(to).mul(.4f).add(0, h * .6f, 0), k * .7f);
        }
        Vector3f[] pts = AlphardRender.tentacle(flesh, bone, p, new Vector3f(0, -.1f, 0), mid, tip, .34f, .1f, 14, .25f * risen, age, 4, seed, light);
        // The claw: three hooked bones round the tip, curling in when it holds
        Vector3f end = pts[pts.length - 1];
        Vector3f along = new Vector3f(end).sub(pts[pts.length - 2]).normalize();
        Vector3f across = BossMesh.across(along);
        boolean holding = limb.action() == 1 && since >= 3 && since < 17;
        for (int c = 0; c < 3; c++) {
            Vector3f side = new Vector3f(across).rotateAxis(c * Mth.TWO_PI / 3 + age * .02f, along.x, along.y, along.z);
            float open = holding ? .2f : .7f + .2f * Mth.sin(age * .2f + c);
            Vector3f dir = new Vector3f(along).add(new Vector3f(side).mul(open)).normalize();
            Vector3f bend = new Vector3f(side).mul(-.35f - (holding ? .3f : 0));
            BossMesh.horn(bone, p, new Vector3f(end).add(new Vector3f(side).mul(.06f)), dir, bend, .6f * risen, .07f, 6, 5, AlphardRender.STAINED,
                    AlphardRender.IVORY, light);
        }
        AlphardRender.growth(flesh, p, end, .14f, .14f, .14f, 0, light, tint);
        buffer.flush(out);
        super.render(limb, entityYaw, pt, ps, out, light);
    }
}
