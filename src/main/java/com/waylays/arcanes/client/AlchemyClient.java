package com.waylays.arcanes.client;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.rp.client.Cinema;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

/**
 * The void of the Portal of Judgement, on the screen of the one it swallowed: nothing but black and violet, runes
 * turning slowly in it, red ones closing in as the breath runs out (the air bar, kept above it, empties).
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class AlchemyClient {
    /** Runes (the font draws them from its runic letters). */
    private static final String RUNES = "\u16A0\u16A2\u16A6\u16A8\u16B1\u16B2\u16B7\u16B9\u16BA\u16BE\u16C1\u16C3\u16C7\u16C8\u16C9\u16CA\u16CF\u16D2\u16D6\u16D7\u16DA\u16DC\u16DE\u16DF";

    private AlchemyClient() {}

    @SubscribeEvent
    public static void onRegisterLayers(RegisterGuiLayersEvent event) {
        event.registerBelowAll(ArcanesOublies.id("judgement_void"), AlchemyClient::render);
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        MobEffectInstance fx = mc.player.getEffect(ModEffects.VOID_BOUND);
        if (fx == null) {
            return;
        }
        float time = mc.level.getGameTime() + delta.getGameTimeDeltaPartialTick(false);
        // In over a few frames, out in the last half second
        float k = Mth.clamp(fx.getDuration() / 10f, 0, 1);
        int w = g.guiWidth(), h = g.guiHeight();
        g.fill(0, 0, w, h, (int) (245 * k) << 24 | 0x07020C);
        Cinema.vignette(g, w, h, 0x2A0840, .8f * k);
        Font font = mc.font;
        float cx = w / 2f, cy = h / 2f;
        float choke = 1 - Mth.clamp(mc.player.getAirSupply() / (float) mc.player.getMaxAirSupply(), 0, 1);
        for (int i = 0; i < 40; i++) {
            float seed = i * 12.9898f;
            float a = (float) ((Math.sin(seed) * 43758.5453) % 1) * Mth.TWO_PI + time * (i % 2 == 0 ? .004f : -.003f);
            float d = Math.min(w, h) * (.12f + .45f * (float) Math.abs((Math.sin(seed * 1.7) * 23421.631) % 1)) * (1 - .35f * choke);
            int x = (int) (cx + Mth.cos(a) * d), y = (int) (cy + Mth.sin(a) * d * .7f);
            boolean red = i % 4 < 1 + (int) (choke * 3);
            int alpha = (int) ((60 + 140 * Math.abs(Mth.sin(time * .05f + i))) * k);
            String s = String.valueOf(RUNES.charAt(i % RUNES.length()));
            g.drawString(font, s, x - font.width(s) / 2, y - 4, Math.max(8, alpha) << 24 | (red ? 0xFF2238 : 0x9A4DFF), false);
        }
    }
}
