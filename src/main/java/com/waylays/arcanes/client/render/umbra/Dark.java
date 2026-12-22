package com.waylays.arcanes.client.render.umbra;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

import javax.annotation.Nullable;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * What the Void's spells are drawn with: an absolute black with no light on it, its edges coming apart into smoke
 * (shaders/core/umbra_dark), and the black smoke that comes off it (shaders/core/umbra_smoke). The colour given to each
 * point is not a colour but how it looks: see {@link #look} and {@link #puff}.
 */
public abstract class Dark extends RenderType {
    /** The looks used most: a body (its edges smoking), a tendril (edged in a hairline of cold light), plain black. */
    public static final int BODY = look(.18f, .75f, 0, 1), TENDRIL = look(.55f, .5f, 0, 1), BLACK = look(0, 0, 0, 1);

    private static final Map<ResourceLocation, RenderType> SOLID = new HashMap<>();
    @Nullable
    private static RenderType smoke;
    @Nullable
    private static ShaderInstance darkShader, smokeShader;

    private Dark(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    static void load(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(), ArcanesOublies.id("umbra_dark"), DefaultVertexFormat.NEW_ENTITY), s -> darkShader = s);
        event.registerShader(new ShaderInstance(event.getResourceProvider(), ArcanesOublies.id("umbra_smoke"), DefaultVertexFormat.NEW_ENTITY), s -> smokeShader = s);
    }

    /** Darkness in the shape of {@code texture}'s solid parts. */
    public static RenderType of(ResourceLocation texture) {
        // Its name says "entity_solid": SceneBuffers draws it with the solid things, before smoke and light
        return SOLID.computeIfAbsent(texture, t -> create(ArcanesOublies.MODID + "_entity_solid_dark", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS,
                1536, false, false, CompositeState.builder()
                        .setShaderState(new ShaderStateShard(() -> darkShader != null ? darkShader : GameRenderer.getRendertypeEntityCutoutNoCullShader()))
                        .setTextureState(new TextureStateShard(t, false, false))
                        .setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP)
                        .setOverlayState(OVERLAY)
                        .createCompositeState(true)));
    }

    /** Darkness, for a shape with no texture. */
    public static VertexConsumer plain(MultiBufferSource buffer) {
        return buffer.getBuffer(of(VoidBody.WHITE));
    }

    /** Its smoke: squares, one puff each (their texture from 0 to 1 across them), hiding nothing behind them for good. */
    public static VertexConsumer smoke(MultiBufferSource buffer) {
        if (smoke == null) {
            smoke = create(ArcanesOublies.MODID + "_umbra_smoke", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, false, CompositeState.builder()
                    .setShaderState(new ShaderStateShard(() -> smokeShader != null ? smokeShader : GameRenderer.getRendertypeEntityTranslucentShader()))
                    .setTextureState(new TextureStateShard(VoidBody.WHITE, false, false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE)
                    .setCullState(NO_CULL)
                    .setLightmapState(LIGHTMAP)
                    .setOverlayState(OVERLAY)
                    .createCompositeState(true));
        }
        return buffer.getBuffer(smoke);
    }

    /**
     * How a point of darkness looks, as the colour it is drawn with: a hairline of cold light on its {@code edges}, how
     * much they {@code fray} into smoke, how much {@code ash} moves over it, how much of it is {@code there}.
     */
    public static int look(float edges, float fray, float ash, float there) {
        return b(there) << 24 | b(edges) << 16 | b(fray) << 8 | b(ash);
    }

    /** {@code look}, only {@code there} (0 to 1) of it left. */
    public static int left(int look, float there) {
        return look & 0xFFFFFF | b(there) << 24;
    }

    /** How a puff of smoke looks: which one it is, {@code thick} (0 to 1), from black (0) to a pale mist ({@code pale} 1). */
    public static int puff(int seed, float thick, float pale) {
        int h = seed * 0x9E3779B1;
        return b(thick) << 24 | (h >>> 24) << 16 | (h >>> 16 & 255) << 8 | b(pale);
    }

    private static int b(float k) {
        return Mth.clamp(Math.round(k * 255), 0, 255);
    }
}
