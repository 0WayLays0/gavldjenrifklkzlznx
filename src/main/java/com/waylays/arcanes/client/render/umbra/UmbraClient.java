package com.waylays.arcanes.client.render.umbra;

import net.minecraft.client.renderer.MultiBufferSource;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.level.Level;
import org.lwjgl.opengl.GL11;
import org.joml.Vector3f;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import com.waylays.arcanes.entity.umbra.HollowForms;
import com.waylays.arcanes.entity.umbra.HollowScene;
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
import com.waylays.arcanes.entity.umbra.DarkDouble;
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

    /** The black sun's light. */
    private static final SceneBuffers SUNLIGHT = SceneBuffers.apart();

    private UmbraClient() {}

    @EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {}

        @SubscribeEvent
        public static void shaders(RegisterShadersEvent event) throws IOException {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ArcanesOublies.id("void_body"), DefaultVertexFormat.NEW_ENTITY), VoidBody::loaded);
            Dark.load(event);
            ForgedLook.load(event);
            AbyssalLook.load(event);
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
     * shut in a ball of darkness, or who is nowhere, is not to be seen; one who is hollow is drawn so. And to the eyes of one
     * who is nowhere, all that lives is black.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void before(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity e = event.getEntity();
        float pt = event.getPartialTick();
        if (HollowForms.of(e, HollowScene.Kind.NOWHERE) != null) {
            event.setCanceled(true);
            return;
        }
        HollowScene hollow = HollowForms.of(e, HollowScene.Kind.INCARNATE);
        if (hollow != null && hollow.turned(pt) >= .995f) {
            event.setCanceled(true);
            if (!e.isInvisible()) {
                SceneBuffers buffer = SceneBuffers.begin();
                Incarnate.draw(e, hollow, pt, event.getPoseStack(), buffer, 1);
                buffer.flush(event.getMultiBufferSource());
            }
            return;
        }
        UmbraScene scene = VoidForms.of(e);
        if (scene != null && turned(scene, event.getPartialTick()) >= .995f
                || e.getVehicle() instanceof UmbraScene ball && ball.getKind() == UmbraScene.Kind.ORB) {
            event.setCanceled(true);
        } else if (scene == null && !e.isInvisible() && !(e instanceof DarkDouble) && VoidSight.nowhere()) {
            event.setCanceled(true);
            SceneBuffers buffer = SceneBuffers.begin();
            DoubleRenderer.body(e, pt, event.getPoseStack(), buffer, 1);
            buffer.flush(event.getMultiBufferSource());
        }
    }

    /** While it turns, the darkness eats into the body drawn as it is. */
    @SubscribeEvent
    public static void after(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity e = event.getEntity();
        HollowScene hollow = HollowForms.of(e, HollowScene.Kind.INCARNATE);
        if (hollow != null && !e.isInvisible() && hollow.turned(event.getPartialTick()) > .02f) {
            SceneBuffers buffer = SceneBuffers.begin();
            Incarnate.draw(e, hollow, event.getPartialTick(), event.getPoseStack(), buffer, hollow.turned(event.getPartialTick()));
            buffer.flush(event.getMultiBufferSource());
            return;
        }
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

    /** One's own arm, hollow: as black as the rest of one. */
    @SubscribeEvent
    public static void arm(RenderArmEvent event) {
        AbstractClientPlayer player = event.getPlayer();
        boolean gone = HollowForms.of(player, HollowScene.Kind.NOWHERE) != null;
        if (event.isCanceled() || !gone && HollowForms.of(player, HollowScene.Kind.INCARNATE) == null
                || !(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) {
            return;
        }
        event.setCanceled(true);
        if (gone) {
            return;
        }
        // As PlayerRenderer poses a hand
        PlayerModel<AbstractClientPlayer> model = renderer.getModel();
        model.attackTime = 0;
        model.crouching = false;
        model.swimAmount = 0;
        model.setupAnim(player, 0, 0, 0, 0, 0);
        boolean right = event.getArm() == HumanoidArm.RIGHT;
        ModelPart arm = right ? model.rightArm : model.leftArm, sleeve = right ? model.rightSleeve : model.leftSleeve;
        arm.xRot = 0;
        sleeve.xRot = 0;
        SceneBuffers b = SceneBuffers.begin();
        VertexConsumer c = b.getBuffer(Dark.of(renderer.getTextureLocation(player)));
        arm.render(event.getPoseStack(), c, VoidBodies.FULL, OverlayTexture.NO_OVERLAY, Dark.BLACK);
        sleeve.render(event.getPoseStack(), c, VoidBodies.FULL, OverlayTexture.NO_OVERLAY, Dark.BLACK);
        b.flush(event.getMultiBufferSource());
    }

    /** For the smoke test: the one looking is afraid, now. */
    public static void scare() {
        if (Minecraft.getInstance().level != null) {
            Dread.now(Minecraft.getInstance().level.getGameTime() % 1000000);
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
        for (UmbraScene s : mc.level.getEntitiesOfClass(UmbraScene.class, mc.player.getBoundingBox().inflate(110), s -> s.getKind() == UmbraScene.Kind.ECLIPSE)) {
            k = Math.max(k, s.nightOver(mc.player, pt));
        }
        return k;
    }

    /** Which way the black sun is: where the other is, or nearly, never overhead (there would be no shadows), never down. */
    static Vector3f sun(Level level, float covered) {
        float at = Mth.wrapDegrees(level.getTimeOfDay(1) * 360), to = (at < 0 ? -1 : 1) * Mth.clamp(Math.abs(at), 34, 62), a = Mth.lerp(covered, Math.abs(at) > 80 ? to : at, to) * Mth.DEG_TO_RAD;
        return new Vector3f(-Mth.sin(a), Mth.cos(a), 0);
    }

    /** Black and its crown of light, where nothing of the land is in the way. */
    private static void blackSun(Minecraft mc, RenderLevelStageEvent event, float k, float pt) {
        float covered = 0, none = 0;
        for (UmbraScene s : mc.level.getEntitiesOfClass(UmbraScene.class, mc.player.getBoundingBox().inflate(110), s -> s.getKind() == UmbraScene.Kind.ECLIPSE)) {
            covered = Math.max(covered, s.covered(pt));
            none = Math.max(none, s.totality(pt));
        }
        Vector3f way = sun(mc.level, covered);
        Vector3f[] flat = HollowArt.plane(new Vector3f(way).negate());
        Matrix4fStack view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.identity();
        RenderSystem.applyModelViewMatrix();
        PoseStack ps = new PoseStack();
        ps.last().pose().mul(event.getModelViewMatrix());
        SceneBuffers dark = SceneBuffers.begin();
        HollowArt.eclipse(ps, dark, SUNLIGHT, way.mul(8), flat[0], flat[1], 8 * (.05f + .085f * covered) * (1 + .10f * none), mc.level.getGameTime() % 100000 + pt, k * covered);
        MultiBufferSource.BufferSource out = mc.renderBuffers().bufferSource();
        // As far as anything can be: behind all there is
        GL11.glDepthRange(1, 1);
        dark.flush(out);
        SUNLIGHT.flush(out);
        out.endBatch();
        GL11.glDepthRange(0, 1);
        view.popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    /** The land goes dark, its colours gone out: a veil over what is drawn of it so far, before the creatures; and the sun is black. */
    @SubscribeEvent
    public static void darken(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) {
            return;
        }
        float pt = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false), k = night(pt);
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
        float r = Mth.lerp(k, 1, .30f), g = Mth.lerp(k, 1, .31f), b = Mth.lerp(k, 1, .35f);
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
        blackSun(Minecraft.getInstance(), event, k, pt);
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
