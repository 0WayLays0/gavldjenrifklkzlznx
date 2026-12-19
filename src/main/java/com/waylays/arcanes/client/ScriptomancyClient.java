package com.waylays.arcanes.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.spells.scriptomancy.Inscription;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

/**
 * Scriptomancy's key (K by default, to change in the controls): opens the page of the Codex of Scriptomancy to write in
 * it, which works only with the codex held or equipped (right-click equips it, as any spellbook).
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class ScriptomancyClient {
    public static final KeyMapping KEY = new KeyMapping("key.arcanes_oublies.scriptomancy_write", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_K, "key.categories.arcanes_oublies");

    private ScriptomancyClient() {}

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(KEY);
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        while (KEY.consumeClick()) {
            if (mc.player == null || mc.screen != null) {
                continue;
            }
            if (Inscription.codex(mc.player).isEmpty()) {
                mc.player.displayClientMessage(Component.translatable("gui.arcanes_oublies.scriptomancy.need_codex").withStyle(ChatFormatting.GRAY), true);
                continue;
            }
            ScriptScreen.open();
        }
    }
}
