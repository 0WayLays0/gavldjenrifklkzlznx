package com.waylays.arcanes.client.render.nightmare;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.umbra.VoidBody;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;

/**
 * What Nightmare is drawn with: a shader for each of its stuffs (shaders/core/nightmare_*), that work everything out from where
 * a point is and who looks at it. The colour given to each point is not a colour but how it looks: see {@link #look} and each shader.
 */
public abstract class NightmareLook extends RenderType {
    enum Stuff {
        EYE("eye", false, false), EYE_THROUGH("eye", false, true), PIT("pit", false, false), SHAFT("pit", false, true), NAUGHT("naught", false, false), BLOOD("blood", true, false),
        RIBBON("blood", false, false), DREAM("dream", true, false), SPECTRE("spectre", false, false);

        final String shader;
        /** Whether it hides what is behind it; whether nothing hides it. */
        final boolean solid, through;

        Stuff(String shader, boolean solid, boolean through) {
            this.shader = shader;
            this.solid = solid;
            this.through = through;
        }
    }

    private static final Map<Stuff, ShaderInstance> SHADERS = new EnumMap<>(Stuff.class);
    private static final Map<Stuff, RenderType> TYPES = new EnumMap<>(Stuff.class);

    private NightmareLook(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    static void load(RegisterShadersEvent event) throws IOException {
        for (Stuff stuff : Stuff.values()) {
            if (stuff == Stuff.EYE_THROUGH || stuff == Stuff.RIBBON || stuff == Stuff.SHAFT) {
                continue;
            }
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ArcanesOublies.id("nightmare_" + stuff.shader), DefaultVertexFormat.NEW_ENTITY), s -> {
                for (Stuff same : Stuff.values()) {
                    if (same.shader.equals(stuff.shader)) {
                        SHADERS.put(same, s);
                    }
                }
            });
        }
    }

    private static RenderType make(Stuff stuff) {
        // A solid one's name says "entity_solid": SceneBuffers draws it before smoke and light
        String name = ArcanesOublies.MODID + (stuff.solid ? "_entity_solid_" : "_nightmare_") + stuff.name().toLowerCase(java.util.Locale.ROOT);
        var state = CompositeState.builder()
                .setShaderState(new ShaderStateShard(() -> SHADERS.containsKey(stuff) ? SHADERS.get(stuff) : GameRenderer.getRendertypeEntityTranslucentShader()))
                .setTextureState(new TextureStateShard(VoidBody.WHITE, false, false))
                .setCullState(NO_CULL)
                .setLightmapState(LIGHTMAP)
                .setOverlayState(OVERLAY);
        if (!stuff.solid) {
            state.setTransparencyState(TRANSLUCENT_TRANSPARENCY).setWriteMaskState(COLOR_WRITE);
        }
        if (stuff.through) {
            state.setDepthTestState(NO_DEPTH_TEST);
        }
        return create(name, DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, false, state.createCompositeState(stuff.solid));
    }

    static VertexConsumer of(MultiBufferSource buffer, Stuff stuff) {
        return buffer.getBuffer(TYPES.computeIfAbsent(stuff, NightmareLook::make));
    }

    /** Four numbers from 0 to 1, carried as a colour to the shader (its red, green, blue and alpha). */
    static int look(float red, float green, float blue, float alpha) {
        return b(alpha) << 24 | b(red) << 16 | b(green) << 8 | b(blue);
    }

    private static int b(float k) {
        return Mth.clamp(Math.round(k * 255), 0, 255);
    }
}
