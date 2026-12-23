package com.waylays.arcanes.client.render.teleport;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.umbra.VoidBody;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

import javax.annotation.Nullable;
import java.io.IOException;

/** What Teleportation's gates and winds are drawn with (shaders/core/teleport_rift). */
abstract class RiftLook extends RenderType {
    @Nullable
    private static ShaderInstance shader;
    @Nullable
    private static RenderType type;

    private RiftLook(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    static void load(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(), ArcanesOublies.id("teleport_rift"), DefaultVertexFormat.NEW_ENTITY), s -> shader = s);
    }

    static VertexConsumer of(MultiBufferSource buffer) {
        if (type == null) {
            type = create(ArcanesOublies.MODID + "_teleport_rift", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, true, CompositeState.builder()
                    .setShaderState(new ShaderStateShard(() -> shader != null ? shader : GameRenderer.getRendertypeEntityTranslucentShader()))
                    .setTextureState(new TextureStateShard(VoidBody.WHITE, false, false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE)
                    .setCullState(NO_CULL)
                    .setLightmapState(LIGHTMAP)
                    .setOverlayState(OVERLAY)
                    .createCompositeState(false));
        }
        return buffer.getBuffer(type);
    }
}
