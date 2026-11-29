package com.waylays.arcanes.client.render;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.aberration.AberrationScene;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

/**
 * What Aberration does to the eyes of those caught in it, through the screen's own shader
 * ({@code shaders/post/aberration.json}): near a Rift or under a Pixel Cascade the light splits into its colours and
 * slices of the picture slip sideways; inside a Colorless World the colour drains out of everything, thin streaks of it
 * left; in Transcendence a white radiance. Drawn under the rest of the screen, so the hotbar stays sharp. If the shader
 * cannot be loaded, the spells go on without it.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class AberrationScreen {
    private static PostChain chain;
    private static boolean failed;
    private static int width, height;
    private static float aberrate, drain, radiance;

    private AberrationScreen() {}

    @SubscribeEvent
    public static void onRegisterLayers(RegisterGuiLayersEvent event) {
        event.registerBelowAll(ArcanesOublies.id("aberration_screen"), AberrationScreen::render);
    }

    /** How strongly each effect should show now, eased towards. */
    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Player me = mc.player;
        float wantAberrate = 0, wantDrain = 0, wantRadiance = 0;
        if (me != null && mc.level != null) {
            for (AberrationScene scene : mc.level.getEntitiesOfClass(AberrationScene.class, me.getBoundingBox().inflate(28))) {
                double d = scene.position().distanceTo(me.position());
                switch (scene.getKind()) {
                    case RIFT -> wantAberrate = Math.max(wantAberrate, (float) Math.max(0, 1 - d / 12) * .9f);
                    case CASCADE -> wantAberrate = Math.max(wantAberrate, d < AberrationScene.CASCADE_R + 4 ? .45f : 0);
                    case COLORLESS -> {
                        if (d < AberrationScene.COLORLESS_R) {
                            wantDrain = 1;
                            wantAberrate = Math.max(wantAberrate, .35f);
                        }
                    }
                    case TRANSCEND -> {
                        Entity saint = scene.caster();
                        if (saint == me) {
                            wantRadiance = Math.max(wantRadiance, .55f);
                        } else if (d < 8) {
                            wantRadiance = Math.max(wantRadiance, .3f * (float) (1 - d / 8));
                        }
                    }
                    case MELT -> wantAberrate = Math.max(wantAberrate, d < AberrationScene.MELT_R ? .25f : 0);
                    default -> {
                    }
                }
            }
        }
        aberrate += (wantAberrate - aberrate) * .15f;
        drain += (wantDrain - drain) * .1f;
        radiance += (wantRadiance - radiance) * .12f;
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        if (aberrate + drain + radiance < .01f || failed) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight();
        try {
            if (chain == null) {
                chain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(),
                        ArcanesOublies.id("shaders/post/aberration.json"));
                width = height = -1;
            }
            if (w != width || h != height) {
                chain.resize(w, h);
                width = w;
                height = h;
            }
            g.flush();
            float partial = delta.getGameTimeDeltaPartialTick(false);
            chain.setUniform("Clock", (mc.level.getGameTime() % 24000 + partial) / 20f);
            chain.setUniform("Aberrate", aberrate);
            chain.setUniform("Drain", drain);
            chain.setUniform("Radiance", radiance);
            chain.process(partial);
        } catch (Exception e) {
            failed = true;
            ArcanesOublies.LOGGER.warn("Aberration's screen effect could not be used; the spells go on without it", e);
            if (chain != null) {
                chain.close();
                chain = null;
            }
        }
        mc.getMainRenderTarget().bindWrite(false);
    }
}
