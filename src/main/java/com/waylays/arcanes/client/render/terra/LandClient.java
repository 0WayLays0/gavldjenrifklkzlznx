package com.waylays.arcanes.client.render.terra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.entity.terra.LandForms;
import com.waylays.arcanes.entity.terra.LandScene;
import com.waylays.arcanes.spells.mixin.LivingEntityRendererInvoker;
import com.waylays.arcanes.spells.mixin.PlayerRendererInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

/**
 * The bodies the land has hold of, on the client: one under the ground is not to be seen (nor their own hands to them), one in
 * quicksand is as deep in it as they have sunk, and one turned to stone is drawn as a statue: their own shape, in the
 * game's own stone.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class LandClient {
    private LandClient() {}

    /** First of all the listeners, so that a mod drawing bodies its own way (Epic Fight) does not draw theirs either. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void before(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity e = event.getEntity();
        if (event.isCanceled()) {
            return;
        }
        float pt = event.getPartialTick();
        LandScene under = LandForms.of(e, LandScene.Kind.BURROW);
        if (under != null) {
            if (under.age(pt) > 3) {
                event.setCanceled(true);
            }
            return;
        }
        LandScene sand = LandForms.of(e, LandScene.Kind.SAND);
        if (sand != null) {
            // (The pose is put back as it was once they are drawn)
            event.getPoseStack().translate(0, -sand.sunk(e, pt), 0);
        }
        LandScene stone = LandForms.of(e, LandScene.Kind.STATUE);
        if (stone != null && !e.isInvisible() && stone.age(pt) >= LandScene.CLIMBS) {
            event.setCanceled(true);
            SceneBuffers b = SceneBuffers.begin();
            statue(e, stone, pt, event.getPoseStack(), b, event.getPackedLight(), 1);
            b.flush(event.getMultiBufferSource());
        }
    }

    /** The stone comes over them. */
    @SubscribeEvent
    public static void after(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity e = event.getEntity();
        LandScene stone = LandForms.of(e, LandScene.Kind.STATUE);
        if (stone != null && !e.isInvisible() && stone.age(event.getPartialTick()) < LandScene.CLIMBS) {
            SceneBuffers b = SceneBuffers.begin();
            statue(e, stone, event.getPartialTick(), event.getPoseStack(), b, event.getPackedLight(), Mth.clamp(stone.age(event.getPartialTick()) / LandScene.CLIMBS, 0, 1));
            b.flush(event.getMultiBufferSource());
        }
    }

    @SubscribeEvent
    public static void hand(RenderHandEvent event) {
        if (Minecraft.getInstance().player != null && LandForms.of(Minecraft.getInstance().player, LandScene.Kind.BURROW) != null) {
            event.setCanceled(true);
        }
    }

    /** {@code e} as a statue, {@code k} (0 to 1) of the stone on them; cracked more the nearer it is to its end. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void statue(LivingEntity e, LandScene scene, float pt, PoseStack ps, MultiBufferSource buffer, int light, float k) {
        EntityRenderer<?> found = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e);
        if (!(found instanceof LivingEntityRenderer renderer)) {
            return;
        }
        EntityModel model = renderer.getModel();
        LivingEntityRendererInvoker invoker = (LivingEntityRendererInvoker) renderer;
        ps.pushPose();
        try {
            if (found instanceof PlayerRenderer && e instanceof AbstractClientPlayer player) {
                ((PlayerRendererInvoker) found).arcanes$setModelProperties(player);
            }
            // As LivingEntityRenderer does it, but that nothing of them moves: as they stood
            model.attackTime = 0;
            model.riding = false;
            model.young = e.isBaby();
            float body = Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot), head = Mth.wrapDegrees(Mth.rotLerp(pt, e.yHeadRotO, e.yHeadRot) - body), size = e.getScale();
            ps.scale(size, size, size);
            invoker.arcanes$setupRotations(e, ps, 0, body, pt, size);
            ps.scale(-1, -1, 1);
            invoker.arcanes$scale(e, ps, pt);
            ps.translate(0, -1.501f, 0);
            float swing = e.getId() * 1.7f, step = .35f;
            model.prepareMobModel(e, swing, step, 0);
            model.setupAnim(e, swing, step, 0, head, Mth.lerp(pt, e.xRotO, e.getXRot()));
            float tall = model instanceof HumanoidModel ? 4 : 2;
            VertexConsumer stone = buffer.getBuffer(k < 1 ? RenderType.entityTranslucent(TerraLook.STONE) : TerraLook.solid(TerraLook.STONE));
            model.renderToBuffer(ps, new Tiled(stone, 4, tall), light, OverlayTexture.NO_OVERLAY, BossMesh.argb(0xFFFFFF, k));
            float worn = Mth.clamp(scene.age(pt) / scene.getLife(), 0, 1);
            if (worn > .35f) {
                model.renderToBuffer(ps, new Tiled(buffer.getBuffer(RenderType.entityTranslucent(worn > .75f ? TerraLook.CRACKS : TerraLook.FEWER_CRACKS)), 4, tall), light, OverlayTexture.NO_OVERLAY,
                        BossMesh.argb(0x3A3632, .85f));
            }
        } finally {
            ps.popPose();
        }
    }

    /** Lays a block's face over a body at the game's own grain: its texture as many times over the body's as it goes into it. */
    private record Tiled(VertexConsumer to, float across, float down) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            to.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            to.setColor(r, g, b, a);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            to.setUv(u * across, v * down);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            to.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            to.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            to.setNormal(x, y, z);
            return this;
        }
    }
}
