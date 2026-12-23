package com.waylays.arcanes.client.render.eclipse;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.boss.BossMesh;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

import javax.annotation.Nullable;
import java.io.IOException;

/** What the thrusters of the Eclipse Frame breathe (shaders/core/eclipse_jet): light alone, laid on sheets crossed along its axis. */
public abstract class EclipseJet extends RenderType {
    @Nullable
    private static ShaderInstance shader;
    @Nullable
    private static RenderType type;

    private EclipseJet(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    public static void load(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(), ArcanesOublies.id("eclipse_jet"), DefaultVertexFormat.NEW_ENTITY), s -> shader = s);
    }

    /** How it burns, as the colour it is drawn with: how hard, how hot, which of them it is, how much of it there is. */
    static int look(float thrust, float heat, float seed, float there) {
        return byteOf(there) << 24 | byteOf(thrust) << 16 | byteOf(heat) << 8 | byteOf(seed);
    }

    private static int byteOf(float k) {
        return (int) (Mth.clamp(k, 0, 1) * 255);
    }

    static VertexConsumer of(MultiBufferSource buffer) {
        if (type == null) {
            type = create(ArcanesOublies.MODID + "_eclipse_jet", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, false, CompositeState.builder()
                    .setShaderState(new ShaderStateShard(() -> shader != null ? shader : GameRenderer.getRendertypeEyesShader()))
                    .setTextureState(new TextureStateShard(BossMesh.GLOW, false, false))
                    .setTransparencyState(LIGHTNING_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setLightmapState(LIGHTMAP)
                    .setOverlayState(OVERLAY)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false));
        }
        return buffer.getBuffer(type);
    }
}
