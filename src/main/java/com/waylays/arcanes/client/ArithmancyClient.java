package com.waylays.arcanes.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.spells.arithmancy.Operator;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * Arithmancy on the player's screen: the key (R by default, to change in the controls) that steps its operator round
 * (× → ÷ → √), which works only with the Codex of Arithmancy equipped or held; the operator shown by the hotbar while
 * the codex is, large for a moment when it changes.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class ArithmancyClient {
    public static final KeyMapping KEY = new KeyMapping("key.arcanes_oublies.arithmancy_operator", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R, "key.categories.arcanes_oublies");
    private static final int GOLD = 0xF2C75C, PALE = 0xFFF1C8;
    private static Operator operator = Operator.MUL;
    /** When it last changed (client ticks), for its moment large on the screen. */
    private static long changedAt = -1000;
    private static long ticks;

    private ArithmancyClient() {}

    /** From the server: the operator kept for this player. */
    public static void sync(Operator op, boolean changed) {
        operator = op == Operator.NONE ? Operator.MUL : op;
        if (changed) {
            changedAt = ticks;
            Minecraft mc = Minecraft.getInstance();
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f + .2f * operator.ordinal(), .8f));
            if (mc.player != null) {
                mc.player.displayClientMessage(Component.translatable("gui.arcanes_oublies.arithmancy.now", operator.symbol, operator.label())
                        .withStyle(ChatFormatting.GOLD), true);
            }
        }
    }

    public static Operator operator() {
        return operator;
    }

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(KEY);
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        ticks++;
        Minecraft mc = Minecraft.getInstance();
        while (KEY.consumeClick()) {
            if (mc.player == null) {
                continue;
            }
            if (!Operator.hasCodex(mc.player)) {
                mc.player.displayClientMessage(Component.translatable("gui.arcanes_oublies.arithmancy.need_codex").withStyle(ChatFormatting.GRAY), true);
                continue;
            }
            PacketDistributor.sendToServer(new Operator.Choose(operator.next().ordinal()));
        }
    }

    @SubscribeEvent
    public static void onRegisterLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ArcanesOublies.id("arithmancy_operator"), ArithmancyClient::render);
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || !Operator.hasCodex(mc.player)) {
            return;
        }
        Font font = mc.font;
        int w = g.guiWidth(), h = g.guiHeight();
        // By the hotbar: a gold circle with the operator in it
        int cx = w / 2 + 91 + 16, cy = h - 12;
        g.fill(cx - 9, cy - 9, cx + 9, cy + 9, 0x90000000);
        for (int k = 0; k < 24; k++) {
            double a = Math.PI * 2 * k / 24;
            int x = cx + (int) Math.round(Math.cos(a) * 8), y = cy + (int) Math.round(Math.sin(a) * 8);
            g.fill(x, y, x + 1, y + 1, 0xFF000000 | GOLD);
        }
        g.drawString(font, operator.symbol, cx - font.width(operator.symbol) / 2 + 1, cy - 4, 0xFF000000 | PALE, false);
        // Large for a moment when it changes
        float since = ticks - changedAt + delta.getGameTimeDeltaPartialTick(false);
        if (since < 30) {
            float a = 1 - Mth.clamp((since - 15) / 15, 0, 1);
            float scale = 4 + 2 * (1 - Mth.clamp(since / 6, 0, 1));
            g.pose().pushPose();
            g.pose().translate(w / 2f, h / 2f - 40, 0);
            g.pose().scale(scale, scale, 1);
            int alpha = Math.max(8, (int) (255 * a)) << 24;
            g.drawString(font, operator.symbol, -font.width(operator.symbol) / 2, -4, alpha | PALE, true);
            g.pose().popPose();
        }
    }
}
