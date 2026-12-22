package com.waylays.arcanes.client.render.umbra;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.effect.UmbralFormEffect;
import com.waylays.arcanes.entity.umbra.UmbraScene;
import com.waylays.arcanes.entity.umbra.VoidForms;
import com.waylays.arcanes.registry.ModEffects;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

import java.io.IOException;

/**
 * The void on the client: its shader; the bodies it has taken drawn its way instead of their own (in the first person
 * too: one's own arms); the land gone dark under an eclipse; and what one sees with the void's own eyes, or shut in it.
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
            FlaskLook.load(event);
        }

        @SubscribeEvent
        public static void layers(RegisterGuiLayersEvent event) {
            event.registerBelowAll(ArcanesOublies.id("umbra_veil"), UmbraClient::veil);
        }
    }

    // ---------------------------------------------------------------- bodies

    /** How much of {@code e}'s body has gone over to the void (0: none, 1: all of it). */
    private static float turned(UmbraScene scene, float pt) {
        float age = scene.age(pt);
        return switch (scene.getKind()) {
            case ASCENSION -> Math.min(BossMesh.ramp(age, 2, UmbraScene.TURNING), 1 - BossMesh.ramp(age, scene.getLife() - 7, scene.getLife()));
            case ERASURE -> UmbraSceneRenderer.erased(scene, age, pt)[0];
            default -> 0;
        };
    }

    /**
     * A body wholly the void's is not drawn as itself, armour and all: first of all the listeners, so that a mod drawing
     * bodies its own way (Epic Fight) does not draw theirs either. One erased is drawn by its scene, as its shadow.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void before(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity e = event.getEntity();
        UmbraScene scene = VoidForms.of(e);
        if (scene == null || turned(scene, event.getPartialTick()) < .995f) {
            return;
        }
        event.setCanceled(true);
        if (scene.getKind() == UmbraScene.Kind.ASCENSION && !e.isSpectator()) {
            body(e, event.getPartialTick(), event.getPoseStack(), event.getMultiBufferSource(), VoidBody.BODY, 1);
        }
    }

    /** While it turns, the void eats into the body drawn as it is. */
    @SubscribeEvent
    public static void after(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity e = event.getEntity();
        UmbraScene scene = VoidForms.of(e);
        if (scene == null || e.isInvisible()) {
            return;
        }
        float k = turned(scene, event.getPartialTick());
        if (k > .02f) {
            body(e, event.getPartialTick(), event.getPoseStack(), event.getMultiBufferSource(), VoidBody.turned(VoidBody.BODY, k),
                    scene.getKind() == UmbraScene.Kind.ASCENSION ? k * k : 0);
        }
    }

    private static void body(LivingEntity e, float pt, PoseStack ps, net.minecraft.client.renderer.MultiBufferSource out, int look, float grown) {
        SceneBuffers buffer = SceneBuffers.begin();
        VoidBodies.draw(e, pt, ps, buffer, look, grown, grown, null);
        buffer.flush(out);
    }

    /** One's own arms, in the first person. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void arm(RenderArmEvent event) {
        AbstractClientPlayer player = event.getPlayer();
        UmbraScene scene = VoidForms.of(player);
        float pt = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
        if (scene == null || scene.getKind() != UmbraScene.Kind.ASCENSION || turned(scene, pt) < .5f
                || !(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) {
            return;
        }
        event.setCanceled(true);
        // As PlayerRenderer draws a hand
        PlayerModel<AbstractClientPlayer> model = renderer.getModel();
        model.setAllVisible(true);
        model.attackTime = 0;
        model.crouching = false;
        model.swimAmount = 0;
        model.setupAnim(player, 0, 0, 0, 0, 0);
        boolean right = event.getArm() == HumanoidArm.RIGHT;
        ModelPart arm = right ? model.rightArm : model.leftArm, sleeve = right ? model.rightSleeve : model.leftSleeve;
        VertexConsumer c = event.getMultiBufferSource().getBuffer(VoidBody.of(player.getSkin().texture()));
        arm.xRot = 0;
        arm.render(event.getPoseStack(), c, VoidBodies.FULL, OverlayTexture.NO_OVERLAY, VoidBody.BODY);
        sleeve.xRot = 0;
        sleeve.render(event.getPoseStack(), c, VoidBodies.FULL, OverlayTexture.NO_OVERLAY, VoidBody.BODY);
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && player.hasEffect(ModEffects.UMBRAL_FORM)) {
            UmbralFormEffect.drift(player);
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

    /** The land goes dark, blue and cold: a veil over what is drawn of it so far, before the creatures and the night itself. */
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
        // What is there multiplied by a dark blue: colours sink, none goes grey
        RenderSystem.blendFunc(GlStateManager.SourceFactor.DST_COLOR, GlStateManager.DestFactor.ZERO);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        float r = Mth.lerp(k, 1, .17f), g = Mth.lerp(k, 1, .21f), b = Mth.lerp(k, 1, .40f);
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

    /** With the void's eyes: stars and darkness at the edge of sight. Shut in it (a shadow, a bubble): nearly nothing else. */
    private static void veil(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui) {
            return;
        }
        float pt = delta.getGameTimeDeltaPartialTick(false);
        UmbraScene scene = VoidForms.of(player);
        float k = 0;
        if (player.hasEffect(ModEffects.VOID_HELD)) {
            g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0xA0040612);
            k = 1;
        } else if (scene != null && scene.getKind() == UmbraScene.Kind.ASCENSION && mc.options.getCameraType().isFirstPerson()) {
            k = .7f * turned(scene, pt);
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
