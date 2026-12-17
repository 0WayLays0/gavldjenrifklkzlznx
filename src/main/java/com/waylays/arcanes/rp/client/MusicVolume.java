package com.waylays.arcanes.rp.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.waylays.arcanes.ArcanesOublies;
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

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * How loud this player hears the music the staff plays (an incursion's music, the zone triggers' music): a key (N by
 * default, to change in the controls) steps it 100 %, 75 %, 50 %, 25 %, silent, and round again, saying so above the
 * hotbar. Kept on this computer (config/arcanes_oublies_music_volume.txt).
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class MusicVolume {
    public static final KeyMapping KEY = new KeyMapping("key.arcanes_oublies.music_volume", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_N, "key.categories.arcanes_oublies");
    private static final int[] STEPS = {100, 75, 50, 25, 0};
    private static int percent = -1;

    private MusicVolume() {}

    private static Path file() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("arcanes_oublies_music_volume.txt");
    }

    /** How loud, 0 to 1. */
    public static float factor() {
        if (percent < 0) {
            percent = 100;
            try {
                Path f = file();
                if (Files.exists(f)) {
                    percent = Math.max(0, Math.min(100, Integer.parseInt(Files.readString(f).trim())));
                }
            } catch (Exception e) {
                ArcanesOublies.LOGGER.debug("Could not read the music volume; 100 %", e);
            }
        }
        return percent / 100f;
    }

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(KEY);
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        while (KEY.consumeClick()) {
            factor();
            int next = STEPS[0];
            for (int i = 0; i < STEPS.length; i++) {
                if (STEPS[i] == percent) {
                    next = STEPS[(i + 1) % STEPS.length];
                    break;
                }
            }
            percent = next;
            try {
                Files.createDirectories(file().getParent());
                Files.writeString(file(), Integer.toString(percent));
            } catch (Exception e) {
                ArcanesOublies.LOGGER.debug("Could not keep the music volume", e);
            }
            if (mc.player != null) {
                mc.player.displayClientMessage(Component.translatable(percent == 0 ? "rp.arcanes_oublies.music_volume_off"
                        : "rp.arcanes_oublies.music_volume", percent), true);
            }
        }
    }
}
