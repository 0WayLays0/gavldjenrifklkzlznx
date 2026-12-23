package com.waylays.arcanes.client.render.steam;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.steam.ArmForm;
import com.waylays.arcanes.entity.steam.SteamForms;
import com.waylays.arcanes.entity.steam.SteamScene;
import com.waylays.arcanes.network.ArmPackets;
import com.waylays.arcanes.registry.ModSounds;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;

/**
 * What the arcane prosthesis shows on the screen. Under the crosshair of its bearer: how full the cannon is, how long it still
 * cools, how long the lamp still mends. To a player in the claw of another's (or of their harness): the keys that open it, their own movement
 * keys (ZQSD, WASD...), to be pressed in order before it is done with them; a wrong one costs them the last they had found.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class ArmHud {
    private static final int BRASS = 0xFFE9B252, DARK = 0xC0140A1C, VIOLET = 0xFFB478FF;
    /** The grip they are in (its arm and its keys), how many they have found as this client reckons, when they last found or missed one. */
    private static int grip, found;
    private static long hitAt = -100, missAt = -100;

    private ArmHud() {}

    @EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {}

        @SubscribeEvent
        public static void layers(RegisterGuiLayersEvent event) {
            event.registerAbove(VanillaGuiLayers.CROSSHAIR, ArcanesOublies.id("arm_gauge"), ArmHud::gauge);
            event.registerAboveAll(ArcanesOublies.id("arm_struggle"), ArmHud::struggle);
        }
    }

    // ---------------------------------------------------------------- the gauge

    private static void gauge(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        SteamScene arm = mc.options.hideGui ? null : SteamClient.usable();
        if (arm == null) {
            return;
        }
        float pt = delta.getGameTimeDeltaPartialTick(false), charge = arm.sinceCharge(pt);
        ArmForm form = arm.form();
        int left = arm.readyIn(form), x = g.guiWidth() / 2 - 20, y = g.guiHeight() / 2 + 13;
        if (charge >= 0) {
            bar(g, x, y, Mth.clamp(charge / SteamScene.CANNON_CHARGE, 0, 1), VIOLET);
        } else if (left > 0) {
            bar(g, x, y, 1 - Mth.clamp((left - pt) / form.cooldown(), 0, 1), 0xFFD97F52);
            g.drawString(mc.font, String.valueOf(Mth.ceil(left / 20f)), x + 45, y - 2, BRASS, true);
        }
    }

    private static void bar(GuiGraphics g, int x, int y, float k, int colour) {
        g.fill(x - 1, y - 1, x + 41, y + 4, DARK);
        g.fill(x, y, x + Math.round(40 * k), y + 3, colour);
        g.fill(x, y, x + Math.round(40 * k), y + 1, 0x60FFFFFF);
    }

    // ---------------------------------------------------------------- in the claw

    @Nullable
    private static SteamScene holder() {
        Minecraft mc = Minecraft.getInstance();
        SteamScene s = mc.player == null || mc.level == null || !mc.player.isAlive() ? null : SteamForms.holding(mc.player);
        if (s == null) {
            grip = 0;
            return null;
        }
        int keys = s.getId() * 31 + 1;
        for (int i = 0; i < SteamScene.ESCAPE_KEYS; i++) {
            keys = keys * 5 + s.key(i);
        }
        if (keys != grip) {
            grip = keys;
            found = s.found();
        }
        return s;
    }

    private static KeyMapping[] keys() {
        var o = Minecraft.getInstance().options;
        return new KeyMapping[]{o.keyUp, o.keyLeft, o.keyDown, o.keyRight};
    }

    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getAction() != GLFW.GLFW_PRESS || mc.screen != null) {
            return;
        }
        KeyMapping[] keys = keys();
        for (int i = 0; i < keys.length; i++) {
            if (keys[i].matches(event.getKey(), event.getScanCode())) {
                SteamScene s = holder();
                if (s != null && found < SteamScene.ESCAPE_KEYS) {
                    press(mc, s, i);
                }
                return;
            }
        }
    }

    private static void press(Minecraft mc, SteamScene s, int key) {
        PacketDistributor.sendToServer(new ArmPackets.Struggle(key));
        // Reckoned here as the server will: no waiting for its answer
        boolean right = s.key(found) == key;
        found = s.pressed(found, key);
        long now = mc.level.getGameTime();
        if (right) {
            hitAt = now;
        } else {
            missAt = now;
        }
        mc.getSoundManager().play(SimpleSoundInstance.forUI((right ? ModSounds.STEAM_COG : ModSounds.STEAM_CLANG).get(), right ? .9f + .1f * found : .6f, right ? .9f : .4f));
    }

    private static void struggle(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        SteamScene s = mc.options.hideGui ? null : holder();
        if (s == null || mc.level == null) {
            return;
        }
        Font font = mc.font;
        float now = mc.level.getGameTime() + delta.getGameTimeDeltaPartialTick(false), miss = Mth.clamp(1 - (now - missAt) / 7, 0, 1), hit = Mth.clamp(1 - (now - hitAt) / 5, 0, 1);
        int w = g.guiWidth(), n = SteamScene.ESCAPE_KEYS, step = 30;
        float cx = w / 2f + 4 * miss * Mth.sin(now * 3.1f), y = g.guiHeight() * .66f;
        // Brass closing in at the edges, redder on a mistake
        int edge = (int) (70 + 70 * miss + 20 * Mth.sin(now * .25f)) << 24 | (miss > 0 ? 0x5A1410 : 0x2A1408);
        g.fillGradient(0, 0, w, g.guiHeight() / 5, edge, edge & 0xFFFFFF);
        g.fillGradient(0, g.guiHeight() - g.guiHeight() / 5, w, g.guiHeight(), edge & 0xFFFFFF, edge);
        Component title = Component.translatable("gui.arcanes_oublies.arm.struggle");
        g.drawCenteredString(font, title, w / 2, (int) y - 36, 0xFFFFE2A0);
        KeyMapping[] keys = keys();
        for (int i = 0; i < n; i++) {
            float x = cx + (i - (n - 1) / 2f) * step;
            boolean done = i < found, next = i == found;
            float size = next ? 44 + 3 * Mth.sin(now * .5f) : done ? 30 + (i == found - 1 ? 8 * hit : 0) : 32;
            // The wheels already freed turn; the next one strains; the rest are locked
            float turn = done ? now * (i % 2 == 0 ? 7 : -7) : next ? 5 * Mth.sin(now * .9f) : 0;
            ArmScreen.image(g, ArmScreen.MEDAL, x, y, size, turn, done ? .55f : next ? 1 : .8f);
            if (next || done) {
                ArmScreen.image(g, ArmScreen.MEDAL_LIT, x, y, size, 0, done ? .35f : .75f + .25f * Mth.sin(now * .5f));
            }
            String name = name(keys[s.key(i)]);
            float k = (next ? 1.5f : 1) * Math.min(1, 14f / Math.max(1, font.width(name)));
            g.pose().pushPose();
            g.pose().translate(x, y, 1);
            g.pose().scale(k, k, 1);
            g.drawString(font, name, -font.width(name) / 2, -4, miss > 0 && next ? 0xFFFF6A5A : done ? 0xFFB49AD8 : next ? 0xFFFFFFFF : 0xFFC8B48A, true);
            g.pose().popPose();
        }
        // How long the claw will still hold
        float left = 1 - Mth.clamp(s.sinceSeized(delta.getGameTimeDeltaPartialTick(false)) / SteamScene.PINCER_HOLD, 0, 1);
        int x0 = w / 2 - 70, y0 = (int) y + 30;
        g.fill(x0 - 1, y0 - 1, x0 + 141, y0 + 4, DARK);
        g.fill(x0, y0, x0 + Math.round(140 * left), y0 + 3, 0xFFD97F52);
    }

    /** The key's own name, cut short if it is a long one (Up, Left...). */
    private static String name(KeyMapping key) {
        String s = key.getTranslatedKeyMessage().getString();
        return s.length() == 1 ? s.toUpperCase(java.util.Locale.ROOT) : s.length() > 5 ? s.substring(0, 5) : s;
    }
}
