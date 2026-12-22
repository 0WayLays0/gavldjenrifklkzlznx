package com.waylays.arcanes.client.render.terra;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.IOException;
import java.io.InputStream;

/**
 * What Earth and Stone's magic is made of: the game's own blocks. Every stone, vein and pane wears the texture of a block of
 * the game, as the player's resource pack has it, drawn by the game's own way of drawing creatures (so shader packs treat it
 * as they treat them). Only the turquoise of the crystals is not one of the game's: it is the game's amethyst, recoloured as
 * it is read.
 */
public final class TerraLook {
    public static final ResourceLocation GRANITE = block("granite"), POLISHED_GRANITE = block("polished_granite");
    public static final ResourceLocation DEEPSLATE = block("deepslate"), COBBLED_DEEPSLATE = block("cobbled_deepslate"), TUFF = block("tuff");
    public static final ResourceLocation BASALT = block("basalt_side"), SMOOTH_BASALT = block("smooth_basalt");
    public static final ResourceLocation STONE = block("stone"), COBBLESTONE = block("cobblestone"), MOSSY = block("mossy_cobblestone"), GOLD_ORE = block("gold_ore");
    public static final ResourceLocation RAW_GOLD = block("raw_gold_block"), GLOWSTONE = block("glowstone");
    public static final ResourceLocation OBSIDIAN = block("obsidian"), CRYING_OBSIDIAN = block("crying_obsidian");
    public static final ResourceLocation AMETHYST = block("amethyst_block");
    public static final ResourceLocation CYAN_GLASS = block("cyan_stained_glass"), PURPLE_GLASS = block("purple_stained_glass"), MAGENTA_GLASS = block("magenta_stained_glass");
    /** Lava at rest: its frames one under the other ({@link #LAVA_FRAMES} of them), so a face shows one tile of it at most. */
    public static final ResourceLocation LAVA = block("lava_still");
    public static final int LAVA_FRAMES = 20;
    /** The game's marks of a block about to break, the last of ten. */
    public static final ResourceLocation CRACKS = block("destroy_stage_9"), FEWER_CRACKS = block("destroy_stage_6");
    /** Mineral veins over a player's skin (this mod's own: the game has none). */
    public static final ResourceLocation SKIN_VEINS = ArcanesOublies.id("textures/entity/terra/skin_veins.png");

    private static final ResourceLocation TURQUOISE = ArcanesOublies.id("terra/turquoise_amethyst");
    private static boolean made;

    private TerraLook() {}

    private static ResourceLocation block(String name) {
        return ResourceLocation.withDefaultNamespace("textures/block/" + name + ".png");
    }

    /** The game's amethyst turned to turquoise. Render thread only. */
    public static ResourceLocation turquoise() {
        if (!made) {
            made = true;
            Minecraft.getInstance().getTextureManager().register(TURQUOISE, new Recoloured());
        }
        return TURQUOISE;
    }

    /** Solid, lit as creatures are, seen from both sides. */
    public static RenderType solid(ResourceLocation texture) {
        return RenderType.entityCutoutNoCull(texture);
    }

    /** One pixel of amethyst (0 to 255 each way) in turquoise, as 0xRRGGBB: as bright as it was, its lightest nearly white. */
    public static int turquoise(int r, int g, int b) {
        float t = Math.clamp((r * .4f + g * .4f + b * .2f - 88) / 140f, 0, 1);
        return ((int) (16 + 214 * t * t) << 16) | ((int) (128 + 127 * t) << 8) | (int) (134 + 116 * t);
    }

    private static final class Recoloured extends AbstractTexture {
        @Override
        public void load(ResourceManager resources) throws IOException {
            try (InputStream in = resources.open(AMETHYST); NativeImage image = NativeImage.read(in)) {
                for (int y = 0; y < image.getHeight(); y++) {
                    for (int x = 0; x < image.getWidth(); x++) {
                        // As the game keeps them: alpha, blue, green, red
                        int c = image.getPixelRGBA(x, y), to = turquoise(c & 255, c >> 8 & 255, c >> 16 & 255);
                        image.setPixelRGBA(x, y, c & 0xFF000000 | (to & 255) << 16 | to & 0xFF00 | to >> 16);
                    }
                }
                TextureUtil.prepareImage(getId(), image.getWidth(), image.getHeight());
                image.upload(0, 0, 0, false);
            }
        }
    }
}
