package com.waylays.arcanes.rp.incursion.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.RenderHelper;
import com.waylays.arcanes.client.render.RuneRender;
import com.waylays.arcanes.client.render.SpellRenderTypes;
import com.waylays.arcanes.rp.incursion.IncursionMeteor;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Random;

/**
 * An incursion's meteor: a tumbling rock of the other world, built of the game's own blocks (magma, blackstone, basalt,
 * obsidian, netherrack, crying obsidian, packed close and turned every way), glowing from within, wrapped in a great
 * glow of fire; its trail of fire and smoke is the meteor's own.
 */
public class IncursionMeteorRenderer extends EntityRenderer<IncursionMeteor> {
    /** Its fire: light added as it is (the glow type ignores alpha, so the texture fades its colour itself). */
    private static final ResourceLocation GLOW = ArcanesOublies.id("textures/environment/incursion/meteor_glow.png");
    private static final BlockState[] ROCK = {Blocks.MAGMA_BLOCK.defaultBlockState(), Blocks.BLACKSTONE.defaultBlockState(),
            Blocks.BASALT.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y), Blocks.OBSIDIAN.defaultBlockState(),
            Blocks.NETHERRACK.defaultBlockState(), Blocks.CRYING_OBSIDIAN.defaultBlockState(), Blocks.MAGMA_BLOCK.defaultBlockState()};

    public IncursionMeteorRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(IncursionMeteor e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(IncursionMeteor m, float yaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float s = m.size();
        float age = m.tickCount + partialTicks;
        Random r = new Random(m.seed());
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(age * 9 + r.nextInt(360)));
        poseStack.mulPose(Axis.XP.rotationDegrees(age * 6 + r.nextInt(360)));
        int n = m.ember() ? 3 : 7 + (int) (s * 2.2f);
        for (int k = 0; k < n; k++) {
            float bx = (r.nextFloat() - .5f) * s * .9f, by = (r.nextFloat() - .5f) * s * .9f, bz = (r.nextFloat() - .5f) * s * .9f;
            float sc = s * (.35f + r.nextFloat() * .45f);
            RuneRender.block(ROCK[r.nextInt(ROCK.length)], poseStack, buffer, LightTexture.FULL_BRIGHT, bx, by - sc / 2, bz, sc, sc, sc,
                    r.nextFloat() * 50 - 25, r.nextFloat() * 50 - 25);
        }
        poseStack.popPose();
        // Its fire: a great glow round it, flickering, facing the camera
        poseStack.pushPose();
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        VertexConsumer glow = buffer.getBuffer(SpellRenderTypes.glow(GLOW));
        PoseStack.Pose pose = poseStack.last();
        float flick = .8f + .2f * (float) Math.sin(age * 1.7f + m.seed());
        // A wide red-orange fire, a hot yellow heart, a white core
        for (float[] layer : new float[][] {{s * 3.6f, .5f, 1f, .38f, .1f}, {s * 2f, .75f, 1f, .7f, .3f}, {s * 1.05f, .9f, 1f, .95f, .8f}}) {
            float h = layer[0], k = layer[1] * flick;
            int argb = 0xFF000000 | (int) (255 * k * layer[2]) << 16 | (int) (255 * k * layer[3]) << 8 | (int) (255 * k * layer[4]);
            RenderHelper.vertex(glow, pose, -h, -h, 0, 0, 1, argb, LightTexture.FULL_BRIGHT, 0, 0, 1);
            RenderHelper.vertex(glow, pose, h, -h, 0, 1, 1, argb, LightTexture.FULL_BRIGHT, 0, 0, 1);
            RenderHelper.vertex(glow, pose, h, h, 0, 1, 0, argb, LightTexture.FULL_BRIGHT, 0, 0, 1);
            RenderHelper.vertex(glow, pose, -h, h, 0, 0, 0, argb, LightTexture.FULL_BRIGHT, 0, 0, 1);
        }
        poseStack.popPose();
        super.render(m, yaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(IncursionMeteor m) {
        return GLOW;
    }
}
