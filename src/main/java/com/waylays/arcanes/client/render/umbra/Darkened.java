package com.waylays.arcanes.client.render.umbra;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Whatever is drawn into it (an item in a hand) comes out as darkness in its shape: its own colours, its light, its
 * enchantment's shimmer left out.
 */
record Darkened(MultiBufferSource out, int look) implements MultiBufferSource {
    private static final int NONE = 0, ATLAS = 1, OTHER = 2;
    /** What each kind of drawing is (render thread only; there are few, made once and kept). */
    private static final Map<RenderType, Integer> KINDS = new IdentityHashMap<>();
    @SuppressWarnings("deprecation")
    private static final ResourceLocation BLOCKS = TextureAtlas.LOCATION_BLOCKS;

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        int kind = KINDS.computeIfAbsent(type, t -> {
            String name = t.toString();
            // Light, and what floats about a thing, have no place on its shadow
            return name.contains("glint") || name.contains("_aura") || name.contains("lightning_transparency") ? NONE : name.contains(BLOCKS.getPath()) ? ATLAS : OTHER;
        });
        // A new one each time: what draws an enchanted thing wants two that are not the same
        return kind == NONE ? new Point(null, 0) : new Point(kind == ATLAS ? out.getBuffer(Dark.of(BLOCKS)) : Dark.plain(out), look);
    }

    /** Passes the points on in the look of the dark (or, {@code out} null, drops them). */
    private record Point(VertexConsumer out, int look) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            if (out != null) {
                out.addVertex(x, y, z);
            }
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            if (out != null) {
                out.setColor(look >> 16 & 255, look >> 8 & 255, look & 255, look >>> 24);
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
                out.setUv1(u, v);
            }
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            if (out != null) {
                out.setUv2(u, v);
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
