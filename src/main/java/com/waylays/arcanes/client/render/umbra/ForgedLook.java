package com.waylays.arcanes.client.render.umbra;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;

/** What the things of the Abyssal Forge are made of, each stuff its own shader (shaders/core/forged_*): worked metal, black glass one cannot see into, a glow with no surface. */
public abstract class ForgedLook extends RenderType {
    public enum Stuff {METAL, JET, GLOW}

    private static final Map<Stuff, ShaderInstance> SHADERS = new EnumMap<>(Stuff.class);
    private static final Map<Stuff, RenderType> TYPES = new EnumMap<>(Stuff.class);

    private ForgedLook(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    static void load(RegisterShadersEvent event) throws IOException {
        for (String file : new String[]{"metal", "jet", "soft"}) {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ArcanesOublies.id("forged_" + file), DefaultVertexFormat.NEW_ENTITY), loaded -> {
                for (Stuff s : Stuff.values()) {
                    if (file.equals(file(s))) {
                        SHADERS.put(s, loaded);
                    }
                }
            });
        }
    }

    private static String file(Stuff s) {
        return switch (s) {
            case METAL -> "metal";
            case JET -> "jet";
            case GLOW -> "soft";
        };
    }

    /** The render type of {@code stuff}. The solid ones say "entity_solid" in their name: SceneBuffers draws those first. */
    public static RenderType of(Stuff stuff) {
        return TYPES.computeIfAbsent(stuff, s -> {
            boolean solid = s != Stuff.GLOW;
            ResourceLocation texture = s == Stuff.METAL ? VoidBodies.tex("iron") : VoidBody.WHITE;
            ShaderStateShard shader = new ShaderStateShard(() -> {
                ShaderInstance own = SHADERS.get(s);
                return own != null ? own : solid ? GameRenderer.getRendertypeEntityCutoutNoCullShader() : GameRenderer.getRendertypeEntityTranslucentShader();
            });
            CompositeState.CompositeStateBuilder state = CompositeState.builder().setShaderState(shader).setTextureState(new TextureStateShard(texture, false, false))
                    .setCullState(NO_CULL).setLightmapState(LIGHTMAP).setOverlayState(OVERLAY);
            if (!solid) {
                state.setTransparencyState(LIGHTNING_TRANSPARENCY).setWriteMaskState(COLOR_WRITE);
            }
            return create(ArcanesOublies.MODID + (solid ? "_entity_solid_forged" : "_forged"), DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false,
                    false, state.createCompositeState(true));
        });
    }
}
