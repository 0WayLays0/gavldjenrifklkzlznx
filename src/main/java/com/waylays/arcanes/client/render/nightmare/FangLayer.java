package com.waylays.arcanes.client.render.nightmare;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.entity.nightmare.NightmareScene;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;

/** The blades of hardened blood along the forearms of whoever dances the Crimson Fang Dance. */
public class FangLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    public FangLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource out, int light, T entity, float limbSwing, float limbSwingAmount, float pt, float ageInTicks, float netHeadYaw, float headPitch) {
        NightmareScene s = NightmareScene.fangsOf(entity);
        if (s == null || entity.isInvisible()) {
            return;
        }
        SceneBuffers b = SceneBuffers.begin();
        for (int side = -1; side <= 1; side += 2) {
            ModelPart arm = side < 0 ? getParentModel().rightArm : getParentModel().leftArm;
            ps.pushPose();
            arm.translateAndRotate(ps);
            NightmareFangs.worn(ps, b, side, s, pt);
            ps.popPose();
        }
        b.flush(out);
    }
}
