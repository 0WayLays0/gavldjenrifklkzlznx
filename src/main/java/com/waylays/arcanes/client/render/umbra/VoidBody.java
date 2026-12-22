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

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/**
 * What the Chained Phylactery holds: a shader of the addon's (shaders/core/void_body) that turns any shape into a window
 * on the depths of space. The colour given to each point says how it looks: see {@link #look}. (The Void's spells have no
 * stars: they are drawn with {@link Dark}.)
 */
public abstract class VoidBody extends RenderType {
    /** A plain white texture, for shapes that have none of their own. */
    public static final ResourceLocation WHITE = ArcanesOublies.id("textures/entity/umbra/white.png");
    private static final Map<ResourceLocation, RenderType> BODIES = new HashMap<>();
    @Nullable
    private static ShaderInstance shader;

    private VoidBody(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    static void loaded(ShaderInstance instance) {
        shader = instance;
    }

    /** The void in the shape of {@code texture}'s solid parts. */
    public static RenderType of(ResourceLocation texture) {
        // Its name says "entity_solid": SceneBuffers draws it with the solid things, before the lights
        return BODIES.computeIfAbsent(texture, t -> create(ArcanesOublies.MODID + "_entity_solid_void", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS,
                1536, false, false, CompositeState.builder()
                        .setShaderState(new ShaderStateShard(() -> shader != null ? shader : GameRenderer.getRendertypeEntityCutoutNoCullShader()))
                        .setTextureState(new TextureStateShard(t, false, false))
                        .setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP)
                        .setOverlayState(OVERLAY)
                        .createCompositeState(true)));
    }

    /** The void, for a shape with no texture. */
    public static VertexConsumer plain(MultiBufferSource buffer) {
        return buffer.getBuffer(of(WHITE));
    }

    /**
     * How a point looks, as the colour it is drawn with: how bright its {@code stars}, its {@code edges} and its
     * {@code nebula} are, and how much of it has {@code turned} (under 1 it is eaten into, its edges burning white).
     */
    public static int look(float stars, float edges, float nebula, float turned) {
        return b(turned) << 24 | b(stars) << 16 | b(edges) << 8 | b(nebula);
    }

    private static int b(float k) {
        return Mth.clamp(Math.round(k * 255), 0, 255);
    }
}
