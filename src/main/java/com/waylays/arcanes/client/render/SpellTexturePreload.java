package com.waylays.arcanes.client.render;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

/**
 * Loads every texture the spells draw with while the game loads its resources. Minecraft only reads a texture from
 * disk, decodes it and sends it to the graphics card the first time something is drawn with it, on the thread that
 * draws the frame: the first time each spell was seen, the game froze for as long as that took (the stutter of a
 * spell's first cast). Done here, behind the loading screen, it costs a fraction of a second there and nothing in play.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class SpellTexturePreload implements ResourceManagerReloadListener {
    /** The folders of the spells' textures (models and writing). */
    private static final String[] FOLDERS = {"textures/entity", "textures/writing"};

    @SubscribeEvent
    public static void register(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new SpellTexturePreload());
    }

    @Override
    public void onResourceManagerReload(ResourceManager resources) {
        TextureManager textures = Minecraft.getInstance().getTextureManager();
        int loaded = 0;
        for (String folder : FOLDERS) {
            for (ResourceLocation id : resources.listResources(folder, at -> ArcanesOublies.MODID.equals(at.getNamespace()) && at.getPath().endsWith(".png")).keySet()) {
                try {
                    // Loaded (and kept) if it was not yet; nothing if it was
                    textures.getTexture(id);
                    loaded++;
                } catch (RuntimeException e) {
                    ArcanesOublies.LOGGER.warn("Could not preload spell texture {}", id, e);
                }
            }
        }
        ArcanesOublies.LOGGER.debug("Preloaded {} spell textures", loaded);
    }
}
