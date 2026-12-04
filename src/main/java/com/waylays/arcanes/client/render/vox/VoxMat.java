package com.waylays.arcanes.client.render.vox;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.resources.ResourceLocation;

/**
 * The materials the spells are built of when drawn in cubes: each a 16 x 16 pixel tile of one sheet, the way a block's
 * face is (tools/vox_assets.py draws them, in this order). Those that glow have a lit tile on the glow sheet too.
 */
public enum VoxMat {
    IRON, STEEL, GOLD, BLACKSTONE, MAGMA(true), OBSIDIAN, VOIDSTONE(true), BONE,
    MARBLE, MARBLE_TRIM, CRIMSON, CLOTH, RUNESTONE(true), MOON, CRYSTAL(true), WOOD,
    BRONZE, SPECTRAL(true), HEAT(true), STORM, LIGHT(true), TILE_RED(true), TILE_BLACK, EARTH,
    GOLD_ORNATE, WHITE, EMBER(true), FEATHER, FLESH, TEETH, RUST, GLASS;

    public static final ResourceLocation SHEET = ArcanesOublies.id("textures/entity/vox/materials.png");
    public static final ResourceLocation GLOW = ArcanesOublies.id("textures/entity/vox/materials_glow.png");
    static final int COLS = 8;
    static final int ROWS = 4;
    static final float DU = 1f / COLS;
    static final float DV = 1f / ROWS;
    private static final VoxMat[] ALL = values();

    /** Whether part of it shines by itself (drawn again, lit, on the glow sheet). */
    public final boolean glows;

    VoxMat() {
        this(false);
    }

    VoxMat(boolean glows) {
        this.glows = glows;
    }

    float u0() {
        return (ordinal() % COLS) * DU;
    }

    float v0() {
        return (ordinal() / COLS) * DV;
    }

    static VoxMat of(int index) {
        return ALL[index];
    }
}
