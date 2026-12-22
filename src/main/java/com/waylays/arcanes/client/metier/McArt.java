package com.waylays.arcanes.client.metier;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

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
}
