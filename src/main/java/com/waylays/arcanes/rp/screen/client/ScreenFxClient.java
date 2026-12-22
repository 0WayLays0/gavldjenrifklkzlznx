package com.waylays.arcanes.rp.screen.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.rp.horror.client.HorrorClient;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

/**
 * The screen effects (effect/ScreenFxEffect), drawn over the world and under the hotbar on the screen of the player who
 * has them, each stronger at each level, coming in and going out over a second or so:
 * <ul>
 * <li>spotted sight: dark, uneven spots with a paler rim, drifting slowly across the view and pulsing;</li>
 * <li>veins (violet, red, green): veins creeping in from the screen's edges, a shadow along them, beating;</li>
 * <li>blurred sight: the game's own blur, breathing;</li>
 * <li>crystals: crystals and frost grown in from the corners and edges, glints running over them;</li>
 * <li>sweat: drops and runs over the edges, a few drops running down the screen;</li>
 * <li>stains: blotches with darker edges and spatters, more towards the edges.</li>
 * </ul>
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class ScreenFxClient {
    private static final ResourceLocation VEINS = tex("veins"), SPOTS = tex("spots"), CRYSTALS = tex("crystals"), SWEAT = tex("sweat"), DROP = tex("drop"),
            STAINS = tex("stains");
    private static final int TW = 512, TH = 288;

    /** How strongly each is shown now (0 to 1), easing towards what the player has; in the order of {@link #held}. */
    private static final float[] SHOWN = new float[8];
    private static long lastFrame;

    private ScreenFxClient() {}

    private static ResourceLocation tex(String name) {
        return ArcanesOublies.id("textures/gui/screen_fx/" + name + ".png");
    }

    @SuppressWarnings("unchecked")
    private static Holder<MobEffect>[] effects() {
        return new Holder[]{ModEffects.SPOTTED_VISION, ModEffects.PURPLE_VEINS, ModEffects.RED_VEINS, ModEffects.GREEN_VEINS, ModEffects.BLURRED_VISION,
                ModEffects.CRYSTALS, ModEffects.SWEAT, ModEffects.STAINS};
    }

    /** How strong effect {@code i} should be on {@code p}: 0 without it, more at each level. */
    private static float held(Player p, Holder<MobEffect> effect) {
        MobEffectInstance on = p.getEffect(effect);
        return on == null ? 0 : Math.min(1, .55f + .2f * on.getAmplifier());
    }

    @SubscribeEvent
    public static void onRegisterLayers(RegisterGuiLayersEvent event) {
        // Both under the whole interface; the blur first, so the rest is drawn sharp over it
        event.registerBelowAll(ArcanesOublies.id("screen_fx"), ScreenFxClient::render);
        event.registerBelowAll(ArcanesOublies.id("screen_fx_blur"), ScreenFxClient::blur);
    }

    /** Brings {@link #SHOWN} towards what the player has (once a frame, from the first layer drawn). */
    private static void ease() {
        Minecraft mc = Minecraft.getInstance();
        long now = System.nanoTime();
        float dt = lastFrame == 0 ? 0 : Math.min(.25f, (now - lastFrame) / 1.0E9f);
        lastFrame = now;
        Holder<MobEffect>[] all = effects();
        for (int i = 0; i < all.length; i++) {
            float want = mc.player == null ? 0 : held(mc.player, all[i]);
            SHOWN[i] += (want - SHOWN[i]) * Math.min(1, dt * (want > SHOWN[i] ? 1.2f : 2));
            if (Math.abs(want - SHOWN[i]) < .002f) {
                SHOWN[i] = want;
            }
        }
    }

    /** For the smoke test: shown at once as strong as the player has them, without easing in. */
    public static void snap() {
        Minecraft mc = Minecraft.getInstance();
        Holder<MobEffect>[] all = effects();
        for (int i = 0; i < all.length; i++) {
            SHOWN[i] = mc.player == null ? 0 : held(mc.player, all[i]);
        }
    }

    private static float seconds() {
        return (System.currentTimeMillis() % 1_000_000L) / 1000f;
    }

    private static void blur(GuiGraphics g, DeltaTracker delta) {
        ease();
        float k = SHOWN[4];
        if (k <= .01f) {
            return;
        }
        float radius = (2 + 5 * k) * (.85f + .15f * Mth.sin(seconds() * 1.3f));
        HorrorClient.blur(g, radius, delta.getGameTimeDeltaPartialTick(false));
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        boolean any = false;
        for (float s : SHOWN) {
            any |= s > .01f;
        }
        if (!any) {
            return;
        }
        int w = g.guiWidth(), h = g.guiHeight();
        float t = seconds();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        // Stains, under the rest
        if (SHOWN[7] > .01f) {
            full(g, STAINS, 0x5A2410, .95f * SHOWN[7], 1, false, false);
        }
        // Spots drifting across the view
        if (SHOWN[0] > .01f) {
            spots(g, w, h, t, SHOWN[0]);
        }
        // Veins from the edges, beating; each colour its own way round
        float beat = beat(t, .9f);
        int[] colours = {0x9A3AE8, 0xD8202E, 0x48B83A};
        for (int i = 0; i < 3; i++) {
            float k = SHOWN[1 + i];
            if (k > .01f) {
                full(g, VEINS, colours[i], k * (.8f + .2f * beat), 1.04f - .04f * k + .012f * beat, i == 1, i == 2);
            }
        }
        // Crystals grown in from the edges (from further out while they come), and their glints
        if (SHOWN[5] > .01f) {
            float k = SHOWN[5];
            full(g, CRYSTALS, 0xDDF2FF, .95f * k, 1 + .18f * (1 - k), false, false);
            for (int i = 0; i < 14; i++) {
                float a = hash(i * 7 + 1) * Mth.TWO_PI;
                float edge = .06f + .1f * hash(i * 13 + 2);
                float x = w * (.5f + .5f * Math.signum(Mth.cos(a)) * (1 - edge) * Math.min(1, Math.abs(Mth.cos(a)) * 3));
                float y = h * (.5f + .5f * Math.signum(Mth.sin(a)) * (1 - edge) * Math.min(1, Math.abs(Mth.sin(a)) * 3));
                float glint = Math.max(0, Mth.sin(t * (1.5f + hash(i)) + i * 2.1f));
                glint = glint * glint * glint * k;
                if (glint > .05f) {
                    int c = (int) (255 * glint) << 24 | 0xFFFFFF;
                    float s = 2 + 3 * glint;
                    g.fill((int) (x - s), (int) y, (int) (x + s + 1), (int) y + 1, c);
                    g.fill((int) x, (int) (y - s), (int) x + 1, (int) (y + s + 1), c);
                }
            }
        }
        // Sweat over the edges, and drops running down
        if (SHOWN[6] > .01f) {
            float k = SHOWN[6];
            full(g, SWEAT, 0xEAF2FF, .9f * k, 1, false, false);
            drops(g, w, h, t, k);
        }
        RenderSystem.enableDepthTest();
        g.setColor(1, 1, 1, 1);
    }

    /** A heartbeat: a quick swell every {@code period} seconds, then an ebb (0 to 1). */
    private static float beat(float t, float period) {
        float f = (t % period) / period;
        return f < .12f ? f / .12f : (float) Math.exp(-(f - .12f) * 7);
    }

    private static float hash(int seed) {
        int h = seed * 0x27D4EB2D;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }

    private static void colour(GuiGraphics g, int rgb, float alpha) {
        g.setColor((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, Mth.clamp(alpha, 0, 1));
    }

    /** A whole-screen texture, tinted, {@code scale} about the middle, turned over left to right or top to bottom. */
    private static void full(GuiGraphics g, ResourceLocation tex, int rgb, float alpha, float scale, boolean flipX, boolean flipY) {
        int w = g.guiWidth(), h = g.guiHeight();
        colour(g, rgb, alpha);
        g.pose().pushPose();
        g.pose().translate(w / 2f, h / 2f, 0);
        g.pose().scale(scale, scale, 1);
        g.pose().translate(-w / 2f, -h / 2f, 0);
        g.blit(tex, 0, 0, w, h, flipX ? TW : 0, flipY ? TH : 0, flipX ? -TW : TW, flipY ? -TH : TH, TW, TH);
        g.pose().popPose();
    }

    /** Spotted sight: uneven spots drifting slowly, turning, pulsing. */
    private static void spots(GuiGraphics g, int w, int h, float t, float k) {
        int n = 5 + (int) (8 * k);
        float base = Math.min(w, h);
        for (int i = 0; i < n; i++) {
            float x = w * hash(i * 3 + 11) + 30 * Mth.sin(t * (.05f + .04f * hash(i)) + i);
            float y = h * hash(i * 5 + 17) + 20 * Mth.cos(t * (.04f + .03f * hash(i + 9)) + i * 2);
            float size = base * (.07f + .16f * hash(i * 7 + 23)) * (.9f + .1f * Mth.sin(t * .8f + i));
            float alpha = k * (.6f + .3f * Mth.sin(t * .6f + i * 1.7f));
            int cell = i % 4;
            colour(g, i % 3 == 0 ? 0x301A38 : 0x1A1218, alpha);
            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().mulPose(Axis.ZP.rotation(t * .05f * (i % 2 == 0 ? 1 : -1) + i));
            g.blit(SPOTS, (int) (-size / 2), (int) (-size / 2), (int) size, (int) size, (cell % 2) * 128, (cell / 2) * 128, 128, 128, 256, 256);
            g.pose().popPose();
        }
    }

    /** Drops of sweat running down the screen, each from its own place along the edges, a faint trail behind it. */
    private static void drops(GuiGraphics g, int w, int h, float t, float k) {
        int n = 3 + (int) (5 * k);
        for (int i = 0; i < n; i++) {
            float side = hash(i * 31 + 5);
            float x = side < .4f ? w * .06f * hash(i * 3) : side < .8f ? w * (1 - .06f * hash(i * 3)) : w * hash(i * 9);
            float speed = .07f + .08f * hash(i * 17 + 3);
            float f = (t * speed + hash(i * 23)) % 1.3f;
            if (f > 1.05f) {
                continue;
            }
            float y = f * (h + 40) - 30;
            float dw = 4 + 3 * hash(i * 41), dh = dw * 2;
            colour(g, 0xEAF2FF, .5f * k);
            g.fill((int) (x - dw * .15f), (int) Math.max(0, y - 40), (int) (x + dw * .15f) + 1, (int) y, (int) (40 * k) << 24 | 0xFFFFFF);
            colour(g, 0xEAF2FF, .9f * k);
            g.blit(DROP, (int) (x - dw / 2), (int) (y - dh), (int) dw, (int) dh, 0, 0, 32, 64, 32, 64);
        }
    }
}
