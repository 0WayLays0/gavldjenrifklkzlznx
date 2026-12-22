package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.entity.alphard.AlphardHeart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * A heart of the Garden of Aberrations: a mass of flesh on a twisted stalk, beating (a sharp swell, a slow ebb), its
 * veins glowing red with each beat, roots of flesh holding it to the ground, bone thorns round it. Struck, it flinches
 * and flashes pale; the lower its health, the faster it beats and the darker it is.
 */
public class AlphardHeartRenderer extends EntityRenderer<AlphardHeart> {
    public AlphardHeartRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = .5f;
    }

    @Override
    public ResourceLocation getTextureLocation(AlphardHeart heart) {
        return AlphardRender.FLESH;
    }

    @Override
    public void render(AlphardHeart heart, float entityYaw, float pt, PoseStack ps, MultiBufferSource out, int light) {
        SceneBuffers buffer = SceneBuffers.begin();
        float age = heart.tickCount + pt;
        float health = Mth.clamp(heart.getHealth() / Math.max(1, heart.getMaxHealth()), 0, 1);
        float beat = AlphardRender.beat(age, 10 + 10 * health);
        float hurt = heart.hurtTime > 0 ? heart.hurtTime / 10f : 0;
        int seed = heart.getId() * 13;
        int tint = BossMesh.mix(BossMesh.mix(0xFF8A6A70, AlphardRender.SWOLLEN, health), 0xFFFFFFFF, hurt);
        PoseStack.Pose p = ps.last();
        VertexConsumer flesh = AlphardRender.flesh(buffer), bone = AlphardRender.bone(buffer);
        // Roots holding it down
        for (int k = 0; k < 5; k++) {
            float a = k * Mth.TWO_PI / 5 + AlphardRender.hash(seed + k);
            Vector3f[] pts = {new Vector3f(0, .5f, 0), new Vector3f(Mth.cos(a) * .4f, .2f, Mth.sin(a) * .4f), new Vector3f(Mth.cos(a) * .8f, 0, Mth.sin(a) * .8f)};
            BoneRender.curve(flesh, p, pts, .12f, .05f, 6, light, AlphardRender.DARK);
        }
        // The stalk, twisted
        Vector3f[] stalk = new Vector3f[8];
        for (int k = 0; k < stalk.length; k++) {
            float t = k / 7f;
            stalk[k] = new Vector3f(.08f * Mth.sin(t * 9 + age * .05f), t * .85f, .08f * Mth.cos(t * 7 + age * .05f));
        }
        BoneRender.curve(flesh, p, stalk, .2f, .14f, 7, light, AlphardRender.RAW);
        // The heart itself, beating, flinching when struck
        float s = .42f * (1 + .14f * beat) * (1 - .15f * hurt);
        Vector3f c = new Vector3f(0, 1.05f, 0);
        AlphardRender.growth(flesh, p, c, s, s * 1.15f, s, 0, light, tint);
        AlphardRender.growth(flesh, p, new Vector3f(c).add(.15f, .2f, 0), s * .5f, s * .5f, s * .5f, .1f * beat, light, tint);
        AlphardRender.growth(flesh, p, new Vector3f(c).add(-.12f, .25f, .05f), s * .45f, s * .4f, s * .45f, .1f * beat, light, tint);
        AlphardRender.veinRing(AlphardRender.veins(buffer), p, c, new Vector3f(1, 0, 0), new Vector3f(0, 1, 0), s * 1.0f, s * 1.08f, age * .02f, .3f + .7f * beat);
        AlphardRender.veinRing(AlphardRender.veins(buffer), p, c, new Vector3f(0, 0, 1), new Vector3f(0, 1, 0), s * 1.0f, s * 1.08f, -age * .02f, .3f + .7f * beat);
        // Thorns round it
        for (int k = 0; k < 6; k++) {
            float a = k * Mth.TWO_PI / 6 + .3f;
            Vector3f dir = new Vector3f(Mth.cos(a), .3f * ((k % 2) * 2 - 1), Mth.sin(a)).normalize();
            AlphardRender.spike(bone, p, new Vector3f(c).add(new Vector3f(dir).mul(s * .8f)), dir, .3f, .05f, new Vector3f(0, .05f, 0), light);
        }
        buffer.flush(out);
        super.render(heart, entityYaw, pt, ps, out, light);
    }
}
