package com.waylays.arcanes.rp.screen.client;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.rp.screen.ScreenFilter;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.PostChain;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

/**
 * The colour filter a game master put on this player's screen (/arcanes ecran), drawn through the screen's own shader
 * ({@code shaders/post/screen_filter.json}) under the hotbar and the chat, which stay as they are. Being blind is drawn
 * by BlindScreen, seeing body heat by ThermalScreen (both, for chaleur_aveugle). It fades in and
 * out over about a second, and from one look into the next. If the shader cannot be loaded, the game goes on without
 * it.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class ScreenFilterClient {
    /** The shader's numbers for a look, in the order of {@link ScreenFilter.Look#settings}. */
    static final String[] UNIFORMS = {"Saturation", "Colorize", "ColorR", "ColorG", "ColorB", "MulR", "MulG", "MulB", "Invert",
            "Brightness", "Contrast", "Vignette"};
    /** How quickly the filter eases to what is asked, each tick. */
    private static final float EASE = .12f;

    private static PostChain chain;
    private static boolean failed, drawn;
    private static int width, height;
    private static final float[] want = new float[ScreenFilter.Look.SETTINGS], now = new float[ScreenFilter.Look.SETTINGS];
    private static float wantAmount, amount;
    /** Ticks left for a filter set for a while, or -1. */
    private static int remaining = -1;

    private ScreenFilterClient() {}

    /** The server's word: a look on the screen (a colour, or blind), or none. */
    public static void set(ScreenFilter.Set p) {
        ScreenFilter.Look look = ScreenFilter.Look.byId(p.look());
        if (look == null) {
            wantAmount = 0;
            remaining = -1;
            BlindScreen.off();
            ThermalScreen.off();
            return;
        }
        float strength = Math.max(0, Math.min(100, p.force())) / 100f;
        if (look.blind()) {
            // Blind: drawn by BlindScreen (with the warmth of the living over it, for chaleur_aveugle); a colour on the screen fades away
            float[] blind = new float[ScreenFilter.Look.SETTINGS];
            look.settings(p.rgb(), blind);
            BlindScreen.set(strength, blind[2], blind[3], blind[4]);
            if (look.heat()) {
                ThermalScreen.set(strength, null);
            } else {
                ThermalScreen.off();
            }
            wantAmount = 0;
        } else if (look.heat()) {
            // Body heat: the cold world and the warm bodies both drawn by ThermalScreen, under the hand and the hotbar
            BlindScreen.off();
            float[] cold = new float[ScreenFilter.Look.SETTINGS];
            look.settings(p.rgb(), cold);
            ThermalScreen.set(strength, cold);
            wantAmount = 0;
        } else {
            BlindScreen.off();
            ThermalScreen.off();
            look.settings(p.rgb(), want);
            if (amount < .01f) {
                // Nothing on the screen yet: the new look from the start, only its strength fades in
                System.arraycopy(want, 0, now, 0, want.length);
            }
            wantAmount = strength;
        }
        remaining = p.ticks() > 0 ? p.ticks() : -1;
    }

    /** How strongly the filter shows now (0 to 1). */
    public static float shown() {
        return amount;
    }

    /** Whether the shader has drawn the filter at least once, without failing. */
    public static boolean working() {
        return drawn && !failed;
    }

    @SubscribeEvent
    public static void onRegisterLayers(RegisterGuiLayersEvent event) {
        event.registerBelowAll(ArcanesOublies.id("screen_filter"), ScreenFilterClient::render);
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (remaining > 0 && --remaining == 0) {
            wantAmount = 0;
            remaining = -1;
            BlindScreen.off();
            ThermalScreen.off();
        }
        amount += (wantAmount - amount) * EASE;
        if (Math.abs(wantAmount - amount) < .002f) {
            amount = wantAmount;
        }
        for (int i = 0; i < now.length; i++) {
            now[i] += (want[i] - now[i]) * EASE;
        }
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        wantAmount = amount = 0;
        remaining = -1;
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        if (amount < .005f || failed) {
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
                        ArcanesOublies.id("shaders/post/screen_filter.json"));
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
            chain.process(delta.getGameTimeDeltaPartialTick(false));
            drawn = true;
        } catch (Exception e) {
            failed = true;
            ArcanesOublies.LOGGER.warn("The screen's colour filter (/arcanes ecran) could not be used; the game goes on without it", e);
            if (chain != null) {
                chain.close();
                chain = null;
            }
        }
        mc.getMainRenderTarget().bindWrite(false);
    }
}
