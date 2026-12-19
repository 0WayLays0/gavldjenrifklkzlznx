package com.waylays.arcanes.client;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.rp.client.Cinema;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

/**
 * Chronomancy on the player's screen: while their own time is quickened (Tempus), the world seems almost still to them:
 * its colours cooled to a pale blue, a dark ring round the picture, a great clock's numerals turning slowly at its edge.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class ChronomancyClient {
    private static final String[] ROMAN = {"XII", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI"};
    /** Until when (game time) this player's time is quickened, as last drawn. */
    private static long quickUntil = -1;
    private static long quickFrom = -1;

    private ChronomancyClient() {}

    /** From the renderer: this player's time is quickened, {@code ticksLeft} more ticks. */
    public static void quickened(int ticksLeft) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        long now = mc.level.getGameTime();
        if (quickUntil < now - 2) {
            quickFrom = now;
        }
        quickUntil = now + Math.max(0, ticksLeft);
    }

    /** 0 to 1: how much the world seems stilled (in and out over a second). */
    public static float stilled() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || quickUntil < 0) {
            return 0;
        }
        float now = mc.level.getGameTime() + mc.getTimer().getGameTimeDeltaPartialTick(false);
        float in = Mth.clamp((now - quickFrom) / 12f, 0, 1), out = Mth.clamp((quickUntil - now) / 12f, 0, 1);
        return now > quickUntil + 2 ? 0 : Math.min(in, out);
    }

    @SubscribeEvent
    public static void onRegisterLayers(RegisterGuiLayersEvent event) {
        event.registerBelowAll(ArcanesOublies.id("chronomancy_stilled"), ChronomancyClient::render);
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        float k = stilled();
        if (k <= .01f) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        int w = g.guiWidth(), h = g.guiHeight();
        g.fill(0, 0, w, h, (int) (60 * k) << 24 | 0x2A5A78);
        Cinema.vignette(g, w, h, 0x0A1A28, .7f * k);
        // A great clock's numerals turning slowly round the picture's edge
        Font font = mc.font;
        float time = (mc.level == null ? 0 : mc.level.getGameTime()) + delta.getGameTimeDeltaPartialTick(false);
        float r = Math.min(w, h) * .46f;
        int alpha = (int) (110 * k);
        for (int i = 0; i < 12; i++) {
            float a = i * Mth.TWO_PI / 12 - Mth.HALF_PI + time * .002f;
            int x = (int) (w / 2f + Mth.cos(a) * r), y = (int) (h / 2f + Mth.sin(a) * r);
            g.drawString(font, ROMAN[i], x - font.width(ROMAN[i]) / 2, y - 4, Math.max(8, alpha) << 24 | 0xFFF8E6, false);
        }
    }
}
