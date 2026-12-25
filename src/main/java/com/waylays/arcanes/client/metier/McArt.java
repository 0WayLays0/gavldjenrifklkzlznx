package com.waylays.arcanes.client.metier;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

/**
 * The minigames drawn in the game's own textures: block textures (animated ones too: fire, lava, water, magma, as in the
 * world) and particle textures (smoke, bubbles, flames), tinted, stretched or turned.
 */
final class McArt {
    private McArt() {}

    /** A block texture over x..x+w, y..y+h, tinted {@code rgb} at {@code light} (0 to 1), {@code alpha} see-through. */
    static void block(GuiGraphics g, String texture, float x, float y, float w, float h, int rgb, float light, float alpha) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        PixelScene.tile(g, PixelScene.sprite(texture), x, y, w, h, (rgb >> 16 & 255) / 255f * light, (rgb >> 8 & 255) / 255f * light,
                (rgb & 255) / 255f * light, alpha);
        g.setColor(1, 1, 1, 1);
    }

    static void block(GuiGraphics g, String texture, float x, float y, float w, float h, float light) {
        block(g, texture, x, y, w, h, 0xFFFFFF, light, 1);
    }

    /** A block texture repeated over a box, tiles {@code size} across, at {@code light}. */
    static void tiles(GuiGraphics g, String texture, float x0, float y0, float x1, float y1, float size, float light) {
        PixelScene.tiles(g, texture, x0, y0, x1, y1, size, light);
    }

    /** A particle texture ("generic_3", "bubble", "flame"...) round (cx, cy), {@code size} across, tinted. */
    static void particle(GuiGraphics g, String name, float cx, float cy, float size, int rgb, float alpha) {
        // The particles' sheet is the particle engine's own (not one of the model manager's sheets): found by its name
        if (!(Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES) instanceof TextureAtlas atlas)) {
            return;
        }
        TextureAtlasSprite s = atlas.getSprite(ResourceLocation.withDefaultNamespace(name));
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        PixelScene.tile(g, s, cx - size / 2, cy - size / 2, size, size, (rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f,
                Mth.clamp(alpha, 0, 1));
        g.setColor(1, 1, 1, 1);
    }

    /** A strip of a block texture from (x0, y0) to (x1, y1), {@code thick} across (a handle, a pole). */
    static void bar(GuiGraphics g, String texture, float x0, float y0, float x1, float y1, float thick, float light) {
        float len = Mth.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0));
        if (len < .5f) {
            return;
        }
        g.pose().pushPose();
        g.pose().translate(x0, y0, 0);
        g.pose().mulPose(Axis.ZP.rotation((float) Mth.atan2(y1 - y0, x1 - x0)));
        block(g, texture, 0, -thick / 2, len, thick, light);
        g.pose().popPose();
    }

    /** One of the eight frames of the game's smoke as {@code t} goes 0 to 1 (as a puff does: generic_7, thick, to generic_0). */
    static String smoke(float t) {
        return "generic_" + (7 - Mth.clamp((int) (t * 8), 0, 7));
    }

    /** The picture of an item: its own texture (a flat item), or the side of its block. */
    static TextureAtlasSprite sprite(ItemStack stack) {
        return Minecraft.getInstance().getItemRenderer().getModel(stack, null, null, 0).getParticleIcon();
    }

    /** The colour an item is, on the whole: the mean of its picture (what it is ground to, what it gives a liquid). */
    static int mean(ItemStack stack) {
        TextureAtlasSprite s = sprite(stack);
        long r = 0, g = 0, b = 0, n = 0;
        int w = s.contents().width(), h = s.contents().height();
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                int c = s.getPixelRGBA(0, x, y);
                if ((c >>> 24) > 100) {
                    r += c & 255;
                    g += c >> 8 & 255;
                    b += c >> 16 & 255;
                    n++;
                }
            }
        }
        return n == 0 ? 0xC8B898 : (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
    }

    /** What an alchemist works, of {@code inputs}: neither bottle nor bowl nor bucket; {@code least} to {@code most} of them, made up with {@code others}. */
    static java.util.List<ItemStack> worked(java.util.List<ItemStack> inputs, int least, int most, net.minecraft.world.item.Item... others) {
        java.util.List<ItemStack> out = new java.util.ArrayList<>();
        for (ItemStack in : inputs) {
            if (!in.isEmpty() && !in.is(net.minecraft.world.item.Items.GLASS_BOTTLE) && !in.is(net.minecraft.world.item.Items.BOWL) && !in.is(net.minecraft.world.item.Items.BUCKET) && out.size() < most) {
                out.add(in.copyWithCount(1));
            }
        }
        for (net.minecraft.world.item.Item i : others) {
            if (out.size() < least) {
                out.add(new ItemStack(i));
            }
        }
        return out;
    }

    /**
     * Many pieces of the game's textures drawn in one go: whole textures or parts of them (u and v from 0 to 1), each
     * with its own colour. Added in the order they are to cover each other, then {@link #draw}.
     */
    static final class Batch {
        private final Matrix4f pose;
        private BufferBuilder buffer;

        Batch(GuiGraphics g) {
            g.flush();
            pose = g.pose().last().pose();
        }

        Batch add(TextureAtlasSprite s, float x, float y, float w, float h, int argb) {
            return part(s, x, y, w, h, 0, 0, 1, 1, argb);
        }

        Batch part(TextureAtlasSprite s, float x, float y, float w, float h, float u0, float v0, float u1, float v1, int argb) {
            return slanted(s, x, x, y, w, h, u0, v0, u1, v1, argb);
        }

        /** Its top edge from {@code topX}, its bottom edge from {@code bottomX}. */
        Batch slanted(TextureAtlasSprite s, float topX, float bottomX, float y, float w, float h, float u0, float v0, float u1, float v1, int argb) {
            if (buffer == null) {
                buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            }
            float a = s.getU(u0), b = s.getU(u1), c = s.getV(v0), d = s.getV(v1);
            buffer.addVertex(pose, topX, y, 0).setUv(a, c).setColor(argb);
            buffer.addVertex(pose, bottomX, y + h, 0).setUv(a, d).setColor(argb);
            buffer.addVertex(pose, bottomX + w, y + h, 0).setUv(b, d).setColor(argb);
            buffer.addVertex(pose, topX + w, y, 0).setUv(b, c).setColor(argb);
            return this;
        }

        void draw() {
            MeshData mesh = buffer == null ? null : buffer.build();
            buffer = null;
            if (mesh == null) {
                return;
            }
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableDepthTest();
            RenderSystem.setShaderColor(1, 1, 1, 1);
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS);
            BufferUploader.drawWithShader(mesh);
            RenderSystem.enableDepthTest();
        }
    }

    /** {@code rgb} at {@code light} (0 to 1), as an opaque colour. */
    static int lit(int rgb, float light) {
        float l = Mth.clamp(light, 0, 1);
        return 0xFF000000 | (int) ((rgb >> 16 & 255) * l) << 16 | (int) ((rgb >> 8 & 255) * l) << 8 | (int) ((rgb & 255) * l);
    }

    /** A wooden board seen from above, as the game would build it: planks, an edge lit above and dark below, its shadow. */
    static void board(GuiGraphics g, String texture, String edge, float x0, float y0, float x1, float y1) {
        Draw.rect(g, x0 - 2, y0 + 2, x1 + 5, y1 + 7, 0x70000000);
        tiles(g, edge, x0 - 4, y0 - 4, x1 + 4, y1 + 4, 16, .75f);
        tiles(g, texture, x0, y0, x1, y1, 16, 1f);
        Draw.rect(g, x0, y0, x1, y0 + 1, 0x60FFFFFF);
        Draw.rect(g, x0, y0, x0 + 1, y1, 0x40FFFFFF);
        Draw.rect(g, x0, y1 - 1, x1, y1, 0x60000000);
        Draw.rect(g, x1 - 1, y0, x1, y1, 0x50000000);
    }
}
