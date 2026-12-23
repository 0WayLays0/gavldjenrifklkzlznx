package com.waylays.arcanes.rp.holo.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

import javax.annotation.Nullable;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/** A thing made of light (shaders/core/hologram): its own drawing in one colour, swept by lines, that flickers. */
abstract class HoloLook extends RenderType {
    @Nullable
    private static ShaderInstance shader;
    private static final Map<ResourceLocation, RenderType> TYPES = new HashMap<>();

    private HoloLook(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
        super(name, format, mode, size, crumbling, sort, setup, clear);
    }

    @EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    static final class Setup {
        private Setup() {}

        @SubscribeEvent
        public static void shaders(RegisterShadersEvent event) throws IOException {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ArcanesOublies.id("hologram"), DefaultVertexFormat.NEW_ENTITY), s -> shader = s);
        }
    }

    static RenderType of(ResourceLocation texture) {
        return TYPES.computeIfAbsent(texture, t -> create(ArcanesOublies.MODID + "_hologram", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, true, CompositeState.builder()
                .setShaderState(new ShaderStateShard(() -> shader != null ? shader : GameRenderer.getRendertypeEntityTranslucentShader()))
                .setTextureState(new TextureStateShard(t, false, false))
                .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                .setCullState(NO_CULL)
                .setLightmapState(LIGHTMAP)
                .setOverlayState(OVERLAY)
                .createCompositeState(false)));
    }

    /**
     * Whatever is drawn into it (a creature, a thing) comes out as light of the colour {@code argb}, in the drawing of {@code texture}. {@code base}: the height its lines
     * are counted from. What is no face of a body (a shimmer, a name) is left out.
     */
    static MultiBufferSource through(MultiBufferSource out, ResourceLocation texture, int argb, float base) {
        return type -> new Lit(type.mode() == VertexFormat.Mode.QUADS && type.format() == DefaultVertexFormat.NEW_ENTITY ? out.getBuffer(of(texture)) : null, argb, base);
    }

    /** One corner of a plain face of light: {@code kind} 2 is a beam (see the shader). */
    static void corner(VertexConsumer c, float x, float y, float z, float u, float v, int argb, int kind, float high) {
        c.addVertex(x, y, z).setColor(argb >> 16 & 255, argb >> 8 & 255, argb & 255, argb >>> 24).setUv(u, v).setUv1(kind, Math.round(high * 64)).setUv2(240, 240).setNormal(0, 1, 0);
    }

    private static final class Lit implements VertexConsumer {
        @Nullable
        private final VertexConsumer out;
        private final int argb;
        private final float base;
        private float high;

        private Lit(@Nullable VertexConsumer out, int argb, float base) {
            this.out = out;
            this.argb = argb;
            this.base = base;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            high = y - base;
            if (out != null) {
                out.addVertex(x, y, z);
            }
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            if (out != null) {
                out.setColor(argb >> 16 & 255, argb >> 8 & 255, argb & 255, argb >>> 24);
            }
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            if (out != null) {
                out.setUv(u, v);
            }
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            if (out != null) {
                out.setUv1(1, Math.max(-30000, Math.min(30000, Math.round(high * 64))));
            }
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            if (out != null) {
                out.setUv2(240, 240);
            }
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            if (out != null) {
                out.setNormal(x, y, z);
            }
            return this;
        }
    }
}
