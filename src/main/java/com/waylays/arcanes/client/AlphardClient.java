package com.waylays.arcanes.client;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.alphard.AlphardEvents;
import com.waylays.arcanes.entity.alphard.AlphardScene;
import com.waylays.arcanes.registry.ModEffects;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;

/**
 * A player wrapped in Alphard's Malleable Flesh tears at it: the left and right movement keys in turn, each right one
 * sent to the server (AlphardEvents), the flesh on their screen telling them which key comes next and how far they
 * have got. A wrong key shakes the panel and does not count.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class AlphardClient {
    private static boolean wantLeft = true, wasLeft, wasRight;
    private static long shakeUntil, tearAt = -100;

    private AlphardClient() {}

    /** The flesh wrapping this player, if any. */
    @Nullable
    public static AlphardScene held() {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.level == null || !player.hasEffect(ModEffects.ENGULFED)) {
            return null;
        }
        for (AlphardScene s : mc.level.getEntitiesOfClass(AlphardScene.class, player.getBoundingBox().inflate(3),
                s -> s.getKind() == AlphardScene.Kind.FLESH && s.target() == player)) {
            return s;
        }
        return null;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        boolean left = mc.options.keyLeft.isDown(), right = mc.options.keyRight.isDown();
        if (mc.screen == null && held() != null) {
            if (left && !wasLeft) {
                press(true);
            }
            if (right && !wasRight) {
                press(false);
            }
        } else {
            wantLeft = true;
        }
        wasLeft = left;
        wasRight = right;
    }

    private static void press(boolean left) {
        Minecraft mc = Minecraft.getInstance();
        long now = mc.level == null ? 0 : mc.level.getGameTime();
        if (left == wantLeft) {
            PacketDistributor.sendToServer(new AlphardEvents.Struggle());
            wantLeft = !wantLeft;
            tearAt = now;
        } else {
            shakeUntil = now + 6;
        }
    }

    @SubscribeEvent
    public static void onRegisterLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ArcanesOublies.id("alphard_struggle"), AlphardClient::render);
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        AlphardScene s = held();
        Minecraft mc = Minecraft.getInstance();
        if (s == null || mc.options.hideGui || mc.level == null) {
            return;
        }
        Font font = mc.font;
        long now = mc.level.getGameTime();
        float pt = delta.getGameTimeDeltaPartialTick(false);
        int w = g.guiWidth(), h = g.guiHeight();
        // Flesh creeping in at the screen's edges, pulsing
        float pulse = .5f + .5f * Mth.sin((now + pt) * .3f);
        int edge = (int) (60 + 40 * pulse) << 24 | 0x4A0A14;
        g.fillGradient(0, 0, w, h / 6, edge, 0x004A0A14);
        g.fillGradient(0, h - h / 6, w, h, 0x004A0A14, edge);
        int shake = now < shakeUntil ? (int) (3 * Mth.sin((now + pt) * 3)) : 0;
        int pw = 180, ph = 46, x0 = w / 2 - pw / 2 + shake, y0 = h - 100;
        g.fill(x0, y0, x0 + pw, y0 + ph, 0xC0180408);
        g.renderOutline(x0, y0, pw, ph, 0xFFB03040);
        Component title = Component.translatable("gui.arcanes_oublies.alphard.struggle");
        g.drawString(font, title, w / 2 - font.width(title) / 2 + shake, y0 + 4, 0xFFFFD0D0, true);
        // The two keys, the one to press next lit
        Component lk = mc.options.keyLeft.getTranslatedKeyMessage(), rk = mc.options.keyRight.getTranslatedKeyMessage();
        float lit = Mth.clamp(1 - (now + pt - tearAt) / 6f, 0, 1);
        key(g, font, lk, w / 2 - 34 + shake, y0 + 16, wantLeft, lit);
        key(g, font, rk, w / 2 + 14 + shake, y0 + 16, !wantLeft, lit);
        // How far they have torn at it
        float done = s.need() <= 0 ? 0 : Mth.clamp((float) s.state() / s.need(), 0, 1);
        int bx0 = x0 + 8, bx1 = x0 + pw - 8, by = y0 + ph - 8;
        g.fill(bx0, by, bx1, by + 4, 0xFF2A0A10);
        g.fill(bx0, by, bx0 + (int) ((bx1 - bx0) * done), by + 4, 0xFFE04050);
    }

    private static void key(GuiGraphics g, Font font, Component name, int x, int y, boolean next, float lit) {
        int bg = next ? 0xFFE04050 : 0xFF3A1418;
        g.fill(x, y, x + 20, y + 16, bg);
        g.renderOutline(x, y, 20, 16, next ? 0xFFFFE0E0 : 0xFF6A2A30);
        String s = name.getString();
        if (s.length() > 3) {
            s = s.substring(0, 3);
        }
        g.drawString(font, s, x + 10 - font.width(s) / 2, y + 4, next ? 0xFFFFFFFF : 0xFFB08088, false);
    }
}
