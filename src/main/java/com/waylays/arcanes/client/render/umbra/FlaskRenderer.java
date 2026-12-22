package com.waylays.arcanes.client.render.umbra;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.umbra.FlaskBlock;
import com.waylays.arcanes.umbra.FlaskBlockEntity;
import com.waylays.arcanes.umbra.FlaskItem;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** The potions ({@link FlaskModels}, {@link PlainFlasks}) in hand, in a slot, on the ground, and set down as blocks. */
public final class FlaskRenderer extends BlockEntityWithoutLevelRenderer {
    /** Further than this (blocks), one set down is drawn in its lighter version. */
    private static final double FAR = 7;
    private static FlaskRenderer instance;

    private FlaskRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    public static FlaskRenderer item() {
        if (instance == null) {
            instance = new FlaskRenderer();
        }
        return instance;
    }

    /** A clock that runs even in a menu, in ticks. */
    private static float time() {
        return (Util.getMillis() % 3_600_000L) / 50f;
    }

    private static void draw(FlaskBlock.Kind kind, PoseStack ps, MultiBufferSource out, int light, boolean smoking, boolean plain) {
        SceneBuffers buffer = SceneBuffers.begin();
        switch (kind) {
            case ROOTBOUND -> FlaskModels.rootbound(ps, buffer, light, time(), smoking, plain);
            case CHAINED -> FlaskModels.chained(ps, buffer, light, time(), plain, RenderSystem.getProjectionMatrix().m33() > .5f);
            case BLOODGLASS -> PlainFlasks.bloodglass(ps, buffer, light, time(), plain);
            case NIGHTCUT -> PlainFlasks.nightcut(ps, buffer, light, plain);
        }
        buffer.flush(out);
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack ps, MultiBufferSource out, int light, int overlay) {
        if (!(stack.getItem() instanceof FlaskItem flask)) {
            return;
        }
        ps.pushPose();
        ps.translate(.5f, .02f, .5f);
        // In a slot the smoke would run into the slot above, and nothing finer would show; nor on the ground, or in another's hand
        boolean first = context.firstPerson();
        draw(flask.kind(), ps, out, light, context != ItemDisplayContext.GUI, !first);
        ps.popPose();
    }

    /** One set down. */
    public static final class Block implements BlockEntityRenderer<FlaskBlockEntity> {
        public Block(BlockEntityRendererProvider.Context context) {
        }

        @Override
        public void render(FlaskBlockEntity flask, float partialTick, PoseStack ps, MultiBufferSource out, int light, int overlay) {
            if (!(flask.getBlockState().getBlock() instanceof FlaskBlock block)) {
                return;
            }
            ps.pushPose();
            ps.translate(.5f, 0, .5f);
            boolean far = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(flask.getBlockPos().getCenter()) > FAR * FAR;
            draw(block.kind(), ps, out, light, true, far);
            ps.popPose();
        }
    }
}
