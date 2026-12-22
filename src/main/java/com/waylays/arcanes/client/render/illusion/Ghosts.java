package com.waylays.arcanes.client.render.illusion;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Whatever is drawn into it (a body, its armour, what it holds, a block, an item) comes out as an illusion of itself: its
 * own texture, in the {@code look} given (see {@link IllusionLook#look}).
 */
record Ghosts(MultiBufferSource out, int look, boolean gleam) implements MultiBufferSource {
    /** A drawing's own text names the texture it is made with. */
    private static final Pattern TEXTURE = Pattern.compile("Optional\\[([a-z0-9_.-]+:[a-z0-9_./-]+)]");
    /** What each kind of drawing is made with, empty for those left out (render thread only; there are few, made once and kept). */
    private static final Map<RenderType, Optional<ResourceLocation>> TEXTURES = new IdentityHashMap<>();

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        Optional<ResourceLocation> texture = TEXTURES.computeIfAbsent(type, t -> {
            String name = t.toString();
            // An enchantment's shimmer moves on its own, and light has no edges
            if (name.contains("glint") || name.contains("_aura") || name.contains("lightning_transparency")) {
                return Optional.empty();
            }
            Matcher m = TEXTURE.matcher(name);
            return m.find() ? Optional.ofNullable(ResourceLocation.tryParse(m.group(1))) : Optional.empty();
        });
        // A new one each time: what draws an enchanted thing wants two that are not the same
        return new Point(texture.map(t -> out.getBuffer(gleam ? IllusionLook.gleam(t) : IllusionLook.ghost(t))).orElse(null), look);
    }

    /** Passes the points on in that look (or, {@code out} null, drops them). */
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
