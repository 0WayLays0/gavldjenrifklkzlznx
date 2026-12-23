package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.pollution.PollutedModels;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.entity.polluted.PollutedScene;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws Polluted Magic's scenes (see {@link PollutedScene}): clouds of blood-red smoke, soft and thick, with red
 * lightning through them that lights them from inside. The clouds themselves are in {@link PollutedModels}.
 */
public class PollutedSceneRenderer extends EntityRenderer<PollutedScene> {
    /** Sixteen puffs of smoke (made by tools/pollution_assets.py). */
    public static final ResourceLocation SMOG = ArcanesOublies.id("textures/entity/polluted/smog.png");

    public PollutedSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(PollutedScene e, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource out, int packedLight) {
        SceneBuffers buffer = SceneBuffers.begin();
        poseStack.pushPose();
        float age = e.tickCount + partialTicks, since = e.sinceFlash(partialTicks);
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, e, partialTicks);
        int seed = e.getId() * 73;
        // Thinning out over its last second
        float end = Mth.clamp((e.getLife() - age) / 20f, 0, 1);
        switch (e.getKind()) {
            case MIASMA -> PollutedModels.miasma(poseStack, buffer, view, e.getSize(), PollutedScene.MIASMA_SPREAD, age, since, held(e, partialTicks), seed, end);
            case CONTAGION -> PollutedModels.contagion(poseStack, buffer, view, age, since, held(e, partialTicks), seed, end);
            case STORM -> PollutedModels.storm(poseStack, buffer, view, PollutedScene.STORM_R, age, since, held(e, partialTicks), seed, end);
            case COLLAPSE -> PollutedModels.collapse(poseStack, buffer, view, e.getSize(), PollutedScene.COLLAPSE_GATHER, PollutedScene.COLLAPSE_AFTER, age, seed);
        }
        buffer.flush(out);
        poseStack.popPose();
        super.render(e, entityYaw, partialTicks, poseStack, out, packedLight);
    }

    /** Those the scene holds, where they stand from it. */
    private static List<PollutedModels.Held> held(PollutedScene e, float pt) {
        Vec3 o = e.getPosition(pt);
        List<PollutedModels.Held> all = new ArrayList<>();
        for (Entity t : e.held()) {
            Vec3 p = t.getPosition(pt).subtract(o);
            all.add(new PollutedModels.Held(new Vector3f((float) p.x, (float) p.y, (float) p.z), t.getBbHeight(), t.getBbWidth()));
        }
        return all;
    }

    @Override
    public boolean shouldRender(PollutedScene entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(PollutedScene entity) {
        return SMOG;
    }
}
