package com.waylays.arcanes.client.render.nightmare;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.entity.nightmare.NightmareScene;
import com.waylays.arcanes.spells.SpellUtil;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;

import java.io.IOException;

/**
 * Nightmare on this player's own screen: the blade of blood along their arm in the first person; and the world that loses its colours about the nothing, in the
 * mass for the dead, under despair (the same shader as the game masters' filter, on its own, so that neither undoes the other).
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class NightmareClient {
    /** Saturation, how much it is coloured, by what (r, g, b), what it is multiplied by (r, g, b), inverted, brightness, contrast, dark edges. */
    private static final float[] NAUGHT = {.04f, 0, 1, 1, 1, .92f, .92f, .97f, 0, .86f, 1.18f, .55f}, REQUIEM = {.38f, .22f, .74f, .80f, .80f, 1, 1, 1, 0, .92f, .98f, .38f},
            DESPAIR = {.22f, .34f, .56f, .66f, .86f, .95f, .97f, 1, 0, .80f, .88f, .60f}, PLAIN = {1, 0, 1, 1, 1, 1, 1, 1, 0, 1, 1, 0};
    private static final String[] UNIFORMS = {"Saturation", "Colorize", "ColorR", "ColorG", "ColorB", "MulR", "MulG", "MulB", "Invert", "Brightness", "Contrast", "Vignette"};
    private static final float[] now = PLAIN.clone();
    private static float amount, want;
    private static PostChain chain;
    private static boolean failed;
    private static int width, height;

    private NightmareClient() {}

    @EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {}

        @SubscribeEvent
        public static void shaders(RegisterShadersEvent event) throws IOException {
            NightmareLook.load(event);
        }

        @SubscribeEvent
        public static void layers(RegisterGuiLayersEvent event) {
            event.registerBelowAll(ArcanesOublies.id("nightmare_screen"), NightmareClient::draw);
        }
    }

    @SubscribeEvent
    public static void arm(RenderArmEvent event) {
        AbstractClientPlayer player = event.getPlayer();
        NightmareScene s = NightmareScene.fangsOf(player);
        if (event.isCanceled() || s == null || !(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) {
            return;
        }
        // As PlayerRenderer poses a hand
        PlayerModel<AbstractClientPlayer> model = renderer.getModel();
        model.attackTime = 0;
        model.crouching = false;
        model.swimAmount = 0;
        model.setupAnim(player, 0, 0, 0, 0, 0);
        boolean right = event.getArm() == HumanoidArm.RIGHT;
        ModelPart bone = right ? model.rightArm : model.leftArm;
        bone.xRot = 0;
        float pt = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
        PoseStack ps = event.getPoseStack();
        SceneBuffers b = SceneBuffers.begin();
        ps.pushPose();
        bone.translateAndRotate(ps);
        NightmareFangs.worn(ps, b, right ? -1 : 1, s, pt);
        ps.popPose();
        b.flush(event.getMultiBufferSource());
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        LocalPlayer me = Minecraft.getInstance().player;
        float most = 0;
        float[] look = null;
        if (me != null && me.level() != null) {
            for (NightmareScene s : me.level().getEntitiesOfClass(NightmareScene.class, me.getBoundingBox().inflate(28))) {
                float k = 0;
                float[] how = PLAIN;
                double far = s.distanceTo(me);
                boolean foe = s.caster() != me && !SpellUtil.isAlly(s.caster(), me);
                switch (s.getKind()) {
                    case NAUGHT -> {
                        // For everyone: it is the place that loses its colours
                        k = s.acts() == 0 || s.ending() && s.sinceEnding(0) > NightmareScene.NAUGHT_FALLS ? 0 : 1 - Mth.clamp((float) (far - s.size()) / (s.size() * 1.6f), 0, 1);
                        how = NAUGHT;
                    }
                    case REQUIEM -> {
                        k = far < s.size() ? (foe ? 1 : .45f) * Mth.clamp(s.age(0) / 40, 0, 1) : 0;
                        how = REQUIEM;
                    }
                    case DESPAIR -> {
                        for (int id : s.more().getIntArray("who")) {
                            k = Math.max(k, id == me.getId() ? 1 : 0);
                        }
                        how = DESPAIR;
                    }
                    default -> {
                    }
                }
                if (k > most) {
                    most = k;
                    look = how;
                }
            }
        }
        want = most;
        amount += (want - amount) * .14f;
        if (Math.abs(want - amount) < .003f) {
            amount = want;
        }
        if (look != null) {
            for (int i = 0; i < now.length; i++) {
                now[i] = amount < .03f ? look[i] : now[i] + (look[i] - now[i]) * .2f;
            }
        }
    }

    @SubscribeEvent
    public static void leave(ClientPlayerNetworkEvent.LoggingOut event) {
        amount = want = 0;
    }

    private static void draw(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (amount < .01f || failed || mc.level == null) {
            return;
        }
        int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight();
        try {
            if (chain == null) {
                chain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(), ArcanesOublies.id("shaders/post/screen_filter.json"));
                width = height = -1;
            }
            if (w != width || h != height) {
                chain.resize(w, h);
                width = w;
                height = h;
            }
            g.flush();
            chain.setUniform("Amount", amount);
            for (int i = 0; i < UNIFORMS.length; i++) {
                chain.setUniform(UNIFORMS[i], now[i]);
            }
            RenderSystem.disableBlend();
            RenderSystem.disableDepthTest();
            chain.process(delta.getGameTimeDeltaPartialTick(false));
        } catch (Exception e) {
            failed = true;
            ArcanesOublies.LOGGER.warn("The colours could not be taken from the screen (Nightmare); the game goes on without it", e);
            if (chain != null) {
                chain.close();
                chain = null;
            }
        }
        mc.getMainRenderTarget().bindWrite(false);
        RenderSystem.enableDepthTest();
    }
}
