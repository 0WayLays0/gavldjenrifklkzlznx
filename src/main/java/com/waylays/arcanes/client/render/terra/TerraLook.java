package com.waylays.arcanes.client.render.terra;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * What Earth and Stone's magic is made of: the game's own blocks. Every stone, vein and pane wears the texture of a block of
 * the game, as the player's resource pack has it, drawn by the game's own way of drawing creatures (so shader packs treat it
 * as they treat them).
 */
public final class TerraLook {
    public static final ResourceLocation GRANITE = block("granite"), POLISHED_GRANITE = block("polished_granite");
    public static final ResourceLocation DEEPSLATE = block("deepslate"), COBBLED_DEEPSLATE = block("cobbled_deepslate"), TUFF = block("tuff");
    public static final ResourceLocation BASALT = block("basalt_side"), SMOOTH_BASALT = block("smooth_basalt");
    public static final ResourceLocation STONE = block("stone"), SAND = block("sand"), COBBLESTONE = block("cobblestone"), MOSSY = block("mossy_cobblestone"), GOLD_ORE = block("gold_ore");
    public static final ResourceLocation RAW_GOLD = block("raw_gold_block"), GLOWSTONE = block("glowstone");
    public static final ResourceLocation OBSIDIAN = block("obsidian"), CRYING_OBSIDIAN = block("crying_obsidian");
    /** The game's marks of a block about to break, the last of ten. */
    public static final ResourceLocation CRACKS = block("destroy_stage_9"), FEWER_CRACKS = block("destroy_stage_6");
    /** Mineral veins over a player's skin (this mod's own: the game has none). */
    public static final ResourceLocation SKIN_VEINS = ArcanesOublies.id("textures/entity/terra/skin_veins.png");

    private TerraLook() {}

    private static ResourceLocation block(String name) {
        return ResourceLocation.withDefaultNamespace("textures/block/" + name + ".png");
    }

    /** Solid, lit as creatures are, seen from both sides. */
    public static RenderType solid(ResourceLocation texture) {
        return RenderType.entityCutoutNoCull(texture);
    }
}
