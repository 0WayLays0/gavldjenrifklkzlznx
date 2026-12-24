package com.waylays.arcanes.client.render.steam;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

import javax.annotation.Nullable;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * What the machines of Arcane Steampunk are made of: polished metal and enamel (shaders/core/steam_metal), whose textures
 * hold their relief in their alpha. The alpha drawn with is how much they do not glow from within (see {@link Metal#lit}).
 */
public abstract class SteamLook extends RenderType {
    private static final Map<ResourceLocation, RenderType> TYPES = new HashMap<>(), PAPER = new HashMap<>(), PIXELS = new HashMap<>(), BRIGHT = new HashMap<>();
    @Nullable
    private static ShaderInstance shader;

    private SteamLook(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    static void load(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(), ArcanesOublies.id("steam_metal"), DefaultVertexFormat.NEW_ENTITY), s -> shader = s);
    }

    /** Paper, lit as the game lights its creatures: its writing stays smooth from near and far. */
    public static VertexConsumer paper(MultiBufferSource buffer, ResourceLocation texture) {
        return buffer.getBuffer(PAPER.computeIfAbsent(texture, t -> create(ArcanesOublies.MODID + "_entity_solid_paper", DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.QUADS, 1536, false, false, CompositeState.builder()
                        .setShaderState(RENDERTYPE_ENTITY_CUTOUT_NO_CULL_SHADER)
                        .setTextureState(new TextureStateShard(t, true, false))
                        .setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP)
                        .setOverlayState(OVERLAY)
                        .createCompositeState(true))));
    }

    /** What is built in blocks: lit as the game lights its creatures, its pixels sharp. */
    public static VertexConsumer pixels(MultiBufferSource buffer, ResourceLocation texture) {
        return buffer.getBuffer(PIXELS.computeIfAbsent(texture, t -> create(ArcanesOublies.MODID + "_entity_solid_blocks", DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.QUADS, 1536, false, false, CompositeState.builder()
                        .setShaderState(RENDERTYPE_ENTITY_CUTOUT_NO_CULL_SHADER)
                        .setTextureState(new TextureStateShard(t, false, false))
                        .setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP)
                        .setOverlayState(OVERLAY)
                        .createCompositeState(true))));
    }

    /** What is built in blocks and shines by itself: its own colour, whatever the light and however it is turned. */
    public static VertexConsumer bright(MultiBufferSource buffer, ResourceLocation texture) {
        return buffer.getBuffer(BRIGHT.computeIfAbsent(texture, t -> create(ArcanesOublies.MODID + "_entity_solid_bright_blocks", DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.QUADS, 1536, false, false, CompositeState.builder()
                        .setShaderState(RENDERTYPE_EYES_SHADER)
                        .setTextureState(new TextureStateShard(t, false, false))
                        .setCullState(NO_CULL)
                        .createCompositeState(true))));
    }

    /** Metal or enamel, of {@code texture}. */
    public static VertexConsumer of(MultiBufferSource buffer, ResourceLocation texture) {
        // Its name says "entity_solid": SceneBuffers draws it with the solid things, before the light
        return buffer.getBuffer(TYPES.computeIfAbsent(texture, t -> create(ArcanesOublies.MODID + "_entity_solid_steam", DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.QUADS, 1536, false, false, CompositeState.builder()
                        .setShaderState(new ShaderStateShard(() -> shader != null ? shader : GameRenderer.getRendertypeEntitySolidShader()))
                        .setTextureState(new TextureStateShard(t, true, false))
                        .setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP)
                        .setOverlayState(OVERLAY)
                        .createCompositeState(true))));
    }
}
