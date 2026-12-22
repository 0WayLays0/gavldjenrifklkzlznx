package com.waylays.arcanes.client.render.umbra;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.entity.umbra.UmbraScene;
import com.waylays.arcanes.entity.umbra.VoidForms;
import com.waylays.arcanes.registry.ModEffects;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

import java.io.IOException;

/**
 * The void on the client: its shaders; the bodies it has taken drawn its way instead of their own, those shut in its dark
 * not at all; the land gone dark under an eclipse; and what one shut in the dark sees.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class UmbraClient {
    private static final ResourceLocation VEIL = ArcanesOublies.id("textures/gui/umbra_veil.png");

    private UmbraClient() {}

    @EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {}

        @SubscribeEvent
        public static void shaders(RegisterShadersEvent event) throws IOException {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ArcanesOublies.id("void_body"), DefaultVertexFormat.NEW_ENTITY), VoidBody::loaded);
            Dark.load(event);
            FlaskLook.load(event);
        }

        @SubscribeEvent
        public static void layers(RegisterGuiLayersEvent event) {
            event.registerBelowAll(ArcanesOublies.id("umbra_veil"), UmbraClient::veil);
        }
    }

    // ---------------------------------------------------------------- bodies

    /** How much of a body has gone over to the void (0: none, 1: all of it). */
    private static float turned(UmbraScene scene, float pt) {
        return scene.getKind() == UmbraScene.Kind.ERASURE ? UmbraSceneRenderer.erased(scene, scene.age(pt), pt)[0] : 0;
    }

    /**
     * A body wholly the void's is not drawn as itself, armour and all: first of all the listeners, so that a mod drawing
     * bodies its own way (Epic Fight) does not draw theirs either. One erased is drawn by its scene, as its shadow; one
     * shut in a ball of darkness is not to be seen.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void before(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity e = event.getEntity();
        UmbraScene scene = VoidForms.of(e);
        if (scene != null && turned(scene, event.getPartialTick()) >= .995f
                || e.getVehicle() instanceof UmbraScene ball && ball.getKind() == UmbraScene.Kind.ORB) {
            event.setCanceled(true);
        }
    }

    /** While it turns, the darkness eats into the body drawn as it is. */
    @SubscribeEvent
    public static void after(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity e = event.getEntity();
        UmbraScene scene = VoidForms.of(e);
        if (scene == null || e.isInvisible()) {
            return;
        }
        float k = turned(scene, event.getPartialTick());
        if (k > .02f) {
            SceneBuffers buffer = SceneBuffers.begin();
            VoidBodies.draw(e, event.getPartialTick(), event.getPoseStack(), buffer, Dark.left(Dark.BODY, k), 0, null);
            buffer.flush(event.getMultiBufferSource());
        }
    }

    // ---------------------------------------------------------------- the night

    /** How deep in the night of an eclipse the one looking is. */
    private static float night(float pt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return 0;
        }
        float k = 0;
        for (UmbraScene s : mc.level.getEntitiesOfClass(UmbraScene.class, mc.player.getBoundingBox().inflate(40), s -> s.getKind() == UmbraScene.Kind.ECLIPSE)) {
            k = Math.max(k, s.nightOver(mc.player, pt));
        }
        return k;
    }

    /** The land goes dark, its colours gone out: a veil over what is drawn of it so far, before the creatures and the night itself. */
    @SubscribeEvent
    public static void darken(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) {
            return;
        }
        float k = night(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
        if (k <= .01f) {
            return;
        }
        Matrix4fStack view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.identity();
        RenderSystem.applyModelViewMatrix();
        Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting sorting = RenderSystem.getVertexSorting();
        RenderSystem.setProjectionMatrix(new Matrix4f(), VertexSorting.ORTHOGRAPHIC_Z);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        // What is there multiplied by next to nothing
        RenderSystem.blendFunc(GlStateManager.SourceFactor.DST_COLOR, GlStateManager.DestFactor.ZERO);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        float r = Mth.lerp(k, 1, .20f), g = Mth.lerp(k, 1, .21f), b = Mth.lerp(k, 1, .24f);
        BufferBuilder quad = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        quad.addVertex(-1, -1, 0).setColor(r, g, b, 1);
        quad.addVertex(1, -1, 0).setColor(r, g, b, 1);
        quad.addVertex(1, 1, 0).setColor(r, g, b, 1);
        quad.addVertex(-1, 1, 0).setColor(r, g, b, 1);
        BufferUploader.drawWithShader(quad.buildOrThrow());
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.setProjectionMatrix(projection, sorting);
        view.popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    // ---------------------------------------------------------------- the screen

    /** Shut in the dark (a shadow on the ground, a ball in a hand): next to nothing to be seen. In an eclipse, smoke at the edge of sight. */
    private static void veil(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui) {
            return;
        }
        float pt = delta.getGameTimeDeltaPartialTick(false);
        float k = .3f * night(pt);
        if (player.hasEffect(ModEffects.VOID_HELD)) {
            g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0xD0000000);
            k = 1;
        }
        if (k <= .01f) {
            return;
        }
        float time = player.tickCount + pt;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setColor(1, 1, 1, k * (.92f + .08f * Mth.sin(time * .07f)));
        g.blit(VEIL, 0, 0, g.guiWidth(), g.guiHeight(), 0, 0, 512, 288, 512, 288);
        g.setColor(1, 1, 1, 1);
    }
}
