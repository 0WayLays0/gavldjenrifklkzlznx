package com.waylays.arcanes.client.render;

import java.io.InputStream;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/**
 * The see-through render types the spells are drawn with. The game's own see-through entity type marks the depth of
 * every pixel it draws, faint or not: a veil, a ribbon, a bubble drawn first then hid all that lay behind it and was
 * drawn after (glows, the spell's other parts, a creature inside a bubble), which vanished. These draw the same, but
 * mark nothing: whatever is behind them still shows through. Their quads are sorted far to near before drawing (but
 * those of {@link #veilInOrder}).
 * The spells' glows have their own type too, for the opposite reason: see {@link #glow}.
 */
public abstract class SpellRenderTypes extends RenderType {
    private static final Map<ResourceLocation, RenderType> VEILS = new HashMap<>();
    private static final Map<ResourceLocation, RenderType> FLOOR_VEILS = new HashMap<>();
    private static final Map<ResourceLocation, RenderType> GLOWS = new HashMap<>();
    private static final Map<ResourceLocation, RenderType> IN_ORDER = new HashMap<>();
    private static final Map<ResourceLocation, RenderType> THROUGHS = new HashMap<>();
    private static final Map<ResourceLocation, RenderType> SMOKES = new HashMap<>();

    private SpellRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup,
                             Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    /** See-through, from both sides, hiding nothing behind it. */
    public static RenderType veil(ResourceLocation texture) {
        return VEILS.computeIfAbsent(texture, t -> make(ArcanesOublies.MODID + "_veil", t, NO_CULL, true, false));
    }

    /**
     * See-through like {@link #veil}, but drawn in the order its quads come, not sorted again: for layers of one colour
     * (a boss attack's danger zone on the ground: they blend the same in any order) and for quads already sorted far to
     * near (see {@code Baked#drawSorted}). The game's sorting makes objects for every quad, each frame: for a large zone
     * or a volley of swords, thousands.
     */
    public static RenderType veilInOrder(ResourceLocation texture) {
        return IN_ORDER.computeIfAbsent(texture, t -> make(ArcanesOublies.MODID + "_veil_in_order", t, NO_CULL, false, false));
    }

    /** See-through, and seen through whatever is before it: what a spell shows of what is hidden. */
    public static RenderType through(ResourceLocation texture) {
        return THROUGHS.computeIfAbsent(texture, t -> create(ArcanesOublies.MODID + "_through", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, false, CompositeState.builder()
                .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER)
                .setTextureState(new TextureStateShard(t, false, false))
                .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                .setCullState(NO_CULL)
                .setLightmapState(LIGHTMAP)
                .setOverlayState(OVERLAY)
                .setDepthTestState(NO_DEPTH_TEST)
                .setWriteMaskState(COLOR_WRITE)
                .createCompositeState(false)));
    }

    /** A picture on the sky, behind everything: neither lit nor fogged, its colour and its picture (none if null) alone. */
    public static RenderType sky(String name, @javax.annotation.Nullable ResourceLocation texture) {
        var state = CompositeState.builder().setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE);
        if (texture == null) {
            return create(ArcanesOublies.MODID + "_" + name, DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 65536, false, false,
                    state.setShaderState(POSITION_COLOR_SHADER).createCompositeState(false));
        }
        return create(ArcanesOublies.MODID + "_" + name, DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 65536, false, false,
                state.setShaderState(new ShaderStateShard(net.minecraft.client.renderer.GameRenderer::getPositionTexColorShader)).setTextureState(new TextureStateShard(texture, false, false))
                        .createCompositeState(false));
    }

    /** See-through from the side its faces turn to only (things lying on the ground, a shell seen from outside), hiding nothing behind it. */
    public static RenderType veilCull(ResourceLocation texture) {
        return FLOOR_VEILS.computeIfAbsent(texture, t -> make(ArcanesOublies.MODID + "_veil_cull", t, CULL, true, false));
    }

    /** See-through like {@link #veil}, its texture smoothed: soft smoke, with no pixels to be seen however near it is. */
    public static RenderType smoke(ResourceLocation texture) {
        return SMOKES.computeIfAbsent(texture, t -> make(ArcanesOublies.MODID + "_smoke", t, NO_CULL, true, true));
    }

    /**
     * Light added onto what lies behind it: the game's own glow (its "eyes" type) in every way but one. The game sorts
     * every quad of a glow far to near before each drawing, and makes an object for each to do it; but light added
     * shows the same whatever order it is added in, so for the spells' glows (thousands of quads a frame for the larger
     * ones) that was time and garbage for nothing, each frame. These are drawn as they come.
     */
    public static RenderType glow(ResourceLocation texture) {
        return GLOWS.computeIfAbsent(texture, t -> create(ArcanesOublies.MODID + "_glow", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false,
                false, CompositeState.builder()
                        .setShaderState(RENDERTYPE_EYES_SHADER)
                        .setTextureState(new TextureStateShard(t, false, false))
                        .setTransparencyState(cutOut(t) ? LIGHTNING_TRANSPARENCY : ADDITIVE_TRANSPARENCY)
                        .setWriteMaskState(COLOR_WRITE)
                        .createCompositeState(false)));
    }

    /**
     * Whether a texture's shape is in its alpha, lit all round it (white on nothing). Light is added without a look at the alpha: such a texture would shine in
     * its whole square, corners and all. Most of the mod's lights are drawn on black instead.
     */
    private static boolean cutOut(ResourceLocation texture) {
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(texture); NativeImage image = NativeImage.read(in)) {
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int p = image.getPixelRGBA(x, y);
                    if (p >>> 24 < 4 && Math.max(p & 0xFF, Math.max(p >> 8 & 0xFF, p >> 16 & 0xFF)) > 24) {
                        return true;
                    }
                }
            }
        } catch (IOException | RuntimeException e) {
            ArcanesOublies.LOGGER.debug("Light texture {} could not be read", texture, e);
        }
        return false;
    }

    private static RenderType make(String name, ResourceLocation texture, CullStateShard cull, boolean sort, boolean smooth) {
        CompositeState state = CompositeState.builder()
                .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER)
                .setTextureState(new TextureStateShard(texture, smooth, false))
                .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                .setCullState(cull)
                .setLightmapState(LIGHTMAP)
                .setOverlayState(OVERLAY)
                .setWriteMaskState(COLOR_WRITE)
                .createCompositeState(true);
        return create(name, DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, true, sort, state);
    }
}
