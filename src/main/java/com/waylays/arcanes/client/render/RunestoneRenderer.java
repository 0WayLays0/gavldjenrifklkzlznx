package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.waylays.arcanes.entity.rune.Runestone;
import com.waylays.arcanes.spells.rune.RuneFx;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Old standing stones cut with runes ({@link Menhir}): the banded Mending Runestone, its orchid runes pulsing
 * with every heal and a crown of glyphs turning over it, and the rough menhirs of the Menhir Surge, their runes
 * flaring as they burst out.
 */
public class RunestoneRenderer extends EntityRenderer<Runestone> {
    private static final int FULL = LightTexture.FULL_BRIGHT;

    public RunestoneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(Runestone stone, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float risen = stone.risen(partialTicks);
        if (risen <= .001f) {
            return;
        }
        boolean mending = stone.getKind() == Runestone.Kind.MENDING;
        float s = stone.getScale();
        float height = (mending ? 2.4f : 2.1f) * s;
        int seed = stone.getId();
        float sinking = stone.sinking(partialTicks);
        // Shudders as it crumbles back into the ground
        float shake = sinking > 0 ? .04f * Mth.sin((stone.tickCount + partialTicks) * 3.1f) : 0;

        SceneBuffers out = SceneBuffers.begin();
        poseStack.pushPose();
        poseStack.translate(shake, -(1 - risen) * height, shake * .6f);
        poseStack.mulPose(Axis.YP.rotationDegrees(-stone.getYRot()));
        if (mending) {
            float flash = Math.max(0, 1 - stone.sincePulse(partialTicks) / 14f);
            Menhir.draw(poseStack, out, Menhir.Shape.MENDING, s * 1.02f, packedLight, RuneFx.MEND, (.55f + .45f * flash) * Mth.clamp(1 - sinking / 6, 0, 1), seed);
        } else {
            poseStack.mulPose(Axis.ZP.rotationDegrees((RuneRender.hash(seed) - .5f) * 14));
            poseStack.mulPose(Axis.XP.rotationDegrees((RuneRender.hash(seed * 7) - .5f) * 12));
            float since = (int) stone.level().getGameTime() + partialTicks - stone.getStart();
            Menhir.draw(poseStack, out, Menhir.Shape.ROUGH, s * 1.05f, packedLight, RuneFx.GLOW, (.4f + .6f * Math.max(0, 1 - since / 16f)) * Mth.clamp(1 - sinking / 6, 0, 1), seed);
        }
        poseStack.popPose();
        Menhir.rubble(poseStack, out, .62f * s, mending ? 12 : 9, Math.min(1, risen * 1.5f) * Mth.clamp(1 - sinking / 10, 0, 1), packedLight, seed);
        out.flush(buffer);

        if (mending) {
            mendingCrown(stone, partialTicks, poseStack, buffer, height, risen);
        }
        super.render(stone, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    /** The healing stone's crown of glyphs, its glowing foot and the ring that spreads with every pulse. */
    private void mendingCrown(Runestone stone, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, float height, float risen) {
        float age = stone.tickCount + partialTicks;
        float fade = Mth.clamp(1 - stone.sinking(partialTicks) / 6, 0, 1) * risen;
        for (int i = 0; i < 3; i++) {
            float a = age * .06f + i * Mth.TWO_PI / 3;
            poseStack.pushPose();
            poseStack.translate(Mth.cos(a) * .75f, height + .35f + .1f * Mth.sin(age * .13f + i), Mth.sin(a) * .75f);
            poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
            RuneRender.glyph(buffer.getBuffer(SpellRenderTypes.glow(RuneRender.GLYPHS)), poseStack.last(), stone.getId() + 11 + i, .32f,
                    RuneRender.additive(RuneFx.MEND, .9f * fade), FULL);
            RenderHelper.billboard(buffer.getBuffer(SpellRenderTypes.glow(RuneRender.GLOW)), poseStack.last(), .3f, RuneRender.additive(RuneFx.MEND, .5f * fade), FULL);
            poseStack.popPose();
        }
        poseStack.pushPose();
        poseStack.translate(0, .03, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(age * .8f));
        RenderHelper.groundQuad(buffer.getBuffer(SpellRenderTypes.glow(RuneRender.RING_GLOW)), poseStack.last(), 1.5f, RuneRender.additive(RuneFx.MEND, .55f * fade), FULL);
        float since = stone.sincePulse(partialTicks);
        if (since >= 0 && since < 16) {
            float t = since / 16;
            float r = Runestone.MENDING_RADIUS * (1 - (1 - t) * (1 - t));
            poseStack.translate(0, .01, 0);
            RenderHelper.groundQuad(buffer.getBuffer(SpellRenderTypes.glow(RuneRender.PULSE)), poseStack.last(), r, RuneRender.additive(RuneFx.MEND, (1 - t) * .9f), FULL);
        }
        poseStack.popPose();
    }

    @Override
    public boolean shouldRender(Runestone entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(Runestone entity) {
        return RuneRender.GLYPHS;
    }
}
