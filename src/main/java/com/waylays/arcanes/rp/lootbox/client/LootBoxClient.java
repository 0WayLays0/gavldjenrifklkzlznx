package com.waylays.arcanes.rp.lootbox.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.registry.ModItems;
import com.waylays.arcanes.rp.lootbox.LootBoxBlock;
import com.waylays.arcanes.rp.lootbox.LootBoxBlockEntity;
import com.waylays.arcanes.rp.lootbox.LootBoxes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.joml.Quaternionf;

/** A loot box is the game's own chest, with a small red dot floating over it while there is something to take; as an item too, so as to be told from a chest. */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class LootBoxClient implements BlockEntityRenderer<LootBoxBlockEntity> {
    private static final ResourceLocation DOT = ArcanesOublies.id("textures/entity/loot_dot.png");
    /** Half as wide as the dot is, in blocks. */
    private static final float SIZE = .07f;
    private final Chest chest;

    /** The game's chest. */
    private record Chest(ModelPart bottom, ModelPart lid, ModelPart lock) {
        static Chest of(EntityModelSet models) {
            ModelPart all = models.bakeLayer(ModelLayers.CHEST);
            return new Chest(all.getChild("bottom"), all.getChild("lid"), all.getChild("lock"));
        }

        void draw(PoseStack ps, MultiBufferSource buffer, float turn, float open, int light, int overlay) {
            ps.pushPose();
            ps.translate(.5, .5, .5);
            ps.mulPose(Axis.YP.rotationDegrees(-turn));
            ps.translate(-.5, -.5, -.5);
            VertexConsumer c = Sheets.CHEST_LOCATION.buffer(buffer, RenderType::entityCutout);
            float shut = 1 - open;
            lid.xRot = -(1 - shut * shut * shut) * Mth.HALF_PI;
            lock.xRot = lid.xRot;
            lid.render(ps, c, light, overlay);
            lock.render(ps, c, light, overlay);
            bottom.render(ps, c, light, overlay);
            ps.popPose();
        }
    }

    private LootBoxClient(EntityModelSet models) {
        chest = Chest.of(models);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(LootBoxes.TYPE.get(), c -> new LootBoxClient(c.getModelSet()));
    }

    @SubscribeEvent
    public static void items(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer own;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (own == null) {
                    own = new Held();
                }
                return own;
            }
        }, ModItems.LOOT_BOX.get());
    }

    /** The dot, turned to whoever looks. */
    private static void dot(PoseStack ps, MultiBufferSource buffer, Quaternionf facing) {
        ps.pushPose();
        ps.mulPose(facing);
        PoseStack.Pose p = ps.last();
        VertexConsumer c = buffer.getBuffer(RenderType.entityCutoutNoCull(DOT));
        for (int k = 0; k < 4; k++) {
            int u = k == 1 || k == 2 ? 1 : 0, v = k < 2 ? 1 : 0;
            c.addVertex(p, (u * 2 - 1) * SIZE, (1 - v * 2) * SIZE, 0).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
        }
        ps.popPose();
    }

    @Override
    public void render(LootBoxBlockEntity box, float pt, PoseStack ps, MultiBufferSource buffer, int light, int overlay) {
        BlockState state = box.getBlockState();
        if (!state.hasProperty(LootBoxBlock.FACING)) {
            return;
        }
        float open = box.open(pt);
        chest.draw(ps, buffer, state.getValue(LootBoxBlock.FACING).toYRot(), open, light, overlay);
        if (state.getValue(LootBoxBlock.FULL) && box.getLevel() != null) {
            float time = box.getLevel().getGameTime() % 24000 + pt;
            ps.pushPose();
            // Over the lid, which it leaves room to
            ps.translate(.5, 1.14 + .03 * Mth.sin(time * .09f) + .42 * open, .5);
            dot(ps, buffer, Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
            ps.popPose();
        }
    }

    /** In a hand, in a slot. */
    private static final class Held extends BlockEntityWithoutLevelRenderer {
        /** Undoes how a block is turned in a slot, for the dot to face the screen. */
        private static final Quaternionf IN_SLOT = new Quaternionf().rotationXYZ(30 * Mth.DEG_TO_RAD, 45 * Mth.DEG_TO_RAD, 0).conjugate();
        private Chest chest;

        private Held() {
            super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
        }

        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack ps, MultiBufferSource buffer, int light, int overlay) {
            if (chest == null) {
                chest = Chest.of(Minecraft.getInstance().getEntityModels());
            }
            chest.draw(ps, buffer, 0, 0, light, overlay);
            ps.pushPose();
            ps.translate(.5, 1.1, .5);
            ps.scale(1.6f, 1.6f, 1.6f);
            dot(ps, buffer, context == ItemDisplayContext.GUI ? IN_SLOT : new Quaternionf());
            ps.popPose();
        }
    }
}
