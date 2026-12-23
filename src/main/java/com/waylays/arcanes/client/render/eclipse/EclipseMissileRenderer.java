package com.waylays.arcanes.client.render.eclipse;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.entity.eclipse.EclipseMissile;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The missiles of the Eclipse Frame: see {@link EclipseSuit#missile}. */
public class EclipseMissileRenderer extends EntityRenderer<EclipseMissile> {
    public EclipseMissileRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(EclipseMissile e, float yaw, float pt, PoseStack ps, MultiBufferSource out, int light) {
        Vector3f way = e.way().toVector3f();
        if (way.lengthSquared() < 1.0E-5f) {
            return;
        }
        SceneBuffers b = SceneBuffers.begin();
        ps.pushPose();
        // Its nose is up in its own frame
        ps.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), way.normalize()));
        ps.mulPose(new Quaternionf().rotationY((e.tickCount + pt) * .5f));
        EclipseSuit.missile(ps, b, e.tickCount + pt, e.getId(), light);
        ps.popPose();
        b.flush(out);
    }

    @Override
    public ResourceLocation getTextureLocation(EclipseMissile e) {
        return BossMesh.GLOW;
    }
}
