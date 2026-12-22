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
    private static final Map<ResourceLocation, RenderType> TYPES = new HashMap<>();
    @Nullable
    private static ShaderInstance shader;

    private SteamLook(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    static void load(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(), ArcanesOublies.id("steam_metal"), DefaultVertexFormat.NEW_ENTITY), s -> shader = s);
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
