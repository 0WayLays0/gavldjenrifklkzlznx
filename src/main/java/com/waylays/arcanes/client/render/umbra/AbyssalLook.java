package com.waylays.arcanes.client.render.umbra;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

import javax.annotation.Nullable;
import java.io.IOException;

/** What the {@link AbyssalBlade} is made of (shaders/core/umbra_blade): the blade, solid, and the smoke round it. */
abstract class AbyssalLook extends RenderType {
    @Nullable
    private static ShaderInstance shader;
    @Nullable
    private static RenderType blade, smoke;

    private AbyssalLook(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    static void load(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(), ArcanesOublies.id("umbra_blade"), DefaultVertexFormat.NEW_ENTITY), s -> shader = s);
    }

    private static CompositeState.CompositeStateBuilder state(boolean solid) {
        return CompositeState.builder()
                .setShaderState(new ShaderStateShard(() -> shader != null ? shader : solid ? GameRenderer.getRendertypeEntityCutoutNoCullShader()
                        : GameRenderer.getRendertypeEntityTranslucentShader()))
                .setTextureState(new TextureStateShard(VoidBody.WHITE, false, false))
                .setCullState(NO_CULL)
                .setLightmapState(LIGHTMAP)
                .setOverlayState(OVERLAY);
    }

    static VertexConsumer blade(MultiBufferSource buffer) {
        if (blade == null) {
            // Its name says "entity_solid": SceneBuffers draws it before what is seen through
            blade = create(ArcanesOublies.MODID + "_entity_solid_blade", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, false,
                    state(true).createCompositeState(true));
        }
        return buffer.getBuffer(blade);
    }

    static VertexConsumer smoke(MultiBufferSource buffer) {
        if (smoke == null) {
            // "aura": a thing drawn all black (Darkened) is drawn without it
            smoke = create(ArcanesOublies.MODID + "_blade_aura", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, false,
                    state(false).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setWriteMaskState(COLOR_WRITE).createCompositeState(true));
        }
        return buffer.getBuffer(smoke);
    }
}
