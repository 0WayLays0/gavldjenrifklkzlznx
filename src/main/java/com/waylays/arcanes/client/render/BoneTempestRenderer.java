package com.waylays.arcanes.client.render;

import java.util.List;
import java.util.ArrayList;
import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.entity.bone.BoneTempest;
import com.waylays.arcanes.spells.bone.BoneFx;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * The Bone Tempest: three rings of bones, ribs, splinters and gnashing skulls turning round the caster, embers trailing off them, rings of
 * crimson teeth on the ground; at the end they fly apart outwards.
 */
public class BoneTempestRenderer extends EntityRenderer<BoneTempest> {
    public BoneTempestRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BoneTempest tempest, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float age = tempest.tickCount + partialTicks;
        int life = tempest.getLife();
        float grow = Mth.clamp(age / BoneTempest.GROW, 0, 1);
        float scatter = Mth.clamp((age - life) / BoneTempest.SCATTER, 0, 1);
        if (scatter >= 1) {
            return;
        }
        int seed = tempest.getId() * 53;
        List<BoneArt.Piece> pieces = new ArrayList<>();
        for (int ring = 0; ring < 3; ring++) {
            int n = BoneTempest.COUNT[ring];
            float radius = BoneTempest.RING[ring] * (.3f + .7f * grow) + scatter * 7;
            for (int i = 0; i < n; i++) {
                int s = seed + ring * 101 + i * 7;
                float a = i * Mth.TWO_PI / n + age * BoneTempest.SPIN[ring] + BoneFx.hash(s) * .4f;
                float y = BoneTempest.HEIGHT[ring] + .25f * Mth.sin(age * .15f + i) - scatter * scatter * 1.5f, r = radius + .3f * Mth.sin(age * .1f + i * 1.3f);
                int kind = i % 6 == 0 ? 1 : i % 5 == 0 ? 2 : i % 4 == 0 ? 3 : 0;
                // Tumbling end over end; a skull looks where it goes
                float t = age * (.25f + .2f * BoneFx.hash(s + 1)) + BoneFx.hash(s + 2) * 6, way = Math.signum(BoneTempest.SPIN[ring]);
                Vector3f along = kind == 1 ? new Vector3f(-Mth.sin(a) * way, 0, Mth.cos(a) * way) : new Vector3f(Mth.cos(t) * Mth.cos(a + 1), Mth.sin(t), Mth.cos(t) * Mth.sin(a + 1)).normalize();
                pieces.add(new BoneArt.Piece(new Vector3f(Mth.cos(a) * r, y, Mth.sin(a) * r), along, kind, s));
            }
        }
        BoneArt.tempest(poseStack, buffer, packedLight, pieces, BoneTempest.RADIUS * grow, grow * (1 - scatter), age);
        super.render(tempest, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(BoneTempest tempest) {
        return BoneRender.BONE;
    }
}
