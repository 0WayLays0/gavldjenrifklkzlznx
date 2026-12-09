package com.waylays.arcanes.client.render.blocks.boss;

import com.waylays.arcanes.entity.boss.BossTelegraph;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The blocks Boss Magic is built of: vanilla blocks only, each attack's colour (its warning style) carried by a glass,
 * a glowing block, and the two looks of its edge (lit, unlit).
 */
public final class BossBlocks {
    private BossBlocks() {}

    public static final BlockState AIR = Blocks.AIR.defaultBlockState();
    public static final BlockState OBSIDIAN = Blocks.OBSIDIAN.defaultBlockState();
    public static final BlockState CRYING_OBSIDIAN = Blocks.CRYING_OBSIDIAN.defaultBlockState();
    public static final BlockState BLACKSTONE = Blocks.BLACKSTONE.defaultBlockState();
    public static final BlockState POLISHED_BLACKSTONE = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
    public static final BlockState BLACKSTONE_BRICKS = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
    public static final BlockState GILDED_BLACKSTONE = Blocks.GILDED_BLACKSTONE.defaultBlockState();
    public static final BlockState BASALT = Blocks.BASALT.defaultBlockState();
    public static final BlockState MAGMA = Blocks.MAGMA_BLOCK.defaultBlockState();
    public static final BlockState NETHERRACK = Blocks.NETHERRACK.defaultBlockState();
    public static final BlockState SHROOMLIGHT = Blocks.SHROOMLIGHT.defaultBlockState();
    public static final BlockState GLOWSTONE = Blocks.GLOWSTONE.defaultBlockState();
    public static final BlockState SEA_LANTERN = Blocks.SEA_LANTERN.defaultBlockState();
    public static final BlockState GOLD = Blocks.GOLD_BLOCK.defaultBlockState();
    public static final BlockState RAW_GOLD = Blocks.RAW_GOLD_BLOCK.defaultBlockState();
    public static final BlockState IRON = Blocks.IRON_BLOCK.defaultBlockState();
    public static final BlockState DIAMOND = Blocks.DIAMOND_BLOCK.defaultBlockState();
    public static final BlockState EMERALD = Blocks.EMERALD_BLOCK.defaultBlockState();
    public static final BlockState NETHERITE = Blocks.NETHERITE_BLOCK.defaultBlockState();
    public static final BlockState REDSTONE = Blocks.REDSTONE_BLOCK.defaultBlockState();
    public static final BlockState RED_NETHER_BRICKS = Blocks.RED_NETHER_BRICKS.defaultBlockState();
    public static final BlockState NETHER_BRICKS = Blocks.NETHER_BRICKS.defaultBlockState();
    public static final BlockState NETHER_WART = Blocks.NETHER_WART_BLOCK.defaultBlockState();
    public static final BlockState QUARTZ = Blocks.QUARTZ_BLOCK.defaultBlockState();
    public static final BlockState QUARTZ_BRICKS = Blocks.QUARTZ_BRICKS.defaultBlockState();
    public static final BlockState QUARTZ_PILLAR = Blocks.QUARTZ_PILLAR.defaultBlockState();
    public static final BlockState CHISELED_QUARTZ = Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState();
    public static final BlockState SMOOTH_QUARTZ = Blocks.SMOOTH_QUARTZ.defaultBlockState();
    public static final BlockState CALCITE = Blocks.CALCITE.defaultBlockState();
    public static final BlockState DIORITE = Blocks.DIORITE.defaultBlockState();
    public static final BlockState ANDESITE = Blocks.ANDESITE.defaultBlockState();
    public static final BlockState TUFF = Blocks.TUFF.defaultBlockState();
    public static final BlockState STONE = Blocks.STONE.defaultBlockState();
    public static final BlockState DEEPSLATE = Blocks.DEEPSLATE.defaultBlockState();
    public static final BlockState DEEPSLATE_TILES = Blocks.DEEPSLATE_TILES.defaultBlockState();
    public static final BlockState BONE = Blocks.BONE_BLOCK.defaultBlockState();
    public static final BlockState AMETHYST = Blocks.AMETHYST_BLOCK.defaultBlockState();
    public static final BlockState COPPER = Blocks.COPPER_BLOCK.defaultBlockState();
    public static final BlockState CUT_COPPER = Blocks.CUT_COPPER.defaultBlockState();
    public static final BlockState WEATHERED_COPPER = Blocks.WEATHERED_CUT_COPPER.defaultBlockState();
    public static final BlockState OXIDIZED_COPPER = Blocks.OXIDIZED_COPPER.defaultBlockState();
    public static final BlockState DARK_OAK = Blocks.DARK_OAK_PLANKS.defaultBlockState();
    public static final BlockState DARK_OAK_LOG = Blocks.DARK_OAK_LOG.defaultBlockState();
    public static final BlockState BLACK_CONCRETE = Blocks.BLACK_CONCRETE.defaultBlockState();
    public static final BlockState GRAY_CONCRETE = Blocks.GRAY_CONCRETE.defaultBlockState();
    public static final BlockState WHITE_CONCRETE = Blocks.WHITE_CONCRETE.defaultBlockState();
    public static final BlockState RED_CONCRETE = Blocks.RED_CONCRETE.defaultBlockState();
    public static final BlockState PURPLE_CONCRETE = Blocks.PURPLE_CONCRETE.defaultBlockState();
    public static final BlockState BLACK_WOOL = Blocks.BLACK_WOOL.defaultBlockState();
    public static final BlockState GRAY_WOOL = Blocks.GRAY_WOOL.defaultBlockState();
    public static final BlockState LIGHT_GRAY_WOOL = Blocks.LIGHT_GRAY_WOOL.defaultBlockState();
    public static final BlockState WHITE_WOOL = Blocks.WHITE_WOOL.defaultBlockState();
    public static final BlockState GLASS = Blocks.GLASS.defaultBlockState();
    public static final BlockState WHITE_GLASS = Blocks.WHITE_STAINED_GLASS.defaultBlockState();
    public static final BlockState RED_GLASS = Blocks.RED_STAINED_GLASS.defaultBlockState();
    public static final BlockState ORANGE_GLASS = Blocks.ORANGE_STAINED_GLASS.defaultBlockState();
    public static final BlockState YELLOW_GLASS = Blocks.YELLOW_STAINED_GLASS.defaultBlockState();
    public static final BlockState LIME_GLASS = Blocks.LIME_STAINED_GLASS.defaultBlockState();
    public static final BlockState LIGHT_BLUE_GLASS = Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
    public static final BlockState BLUE_GLASS = Blocks.BLUE_STAINED_GLASS.defaultBlockState();
    public static final BlockState PURPLE_GLASS = Blocks.PURPLE_STAINED_GLASS.defaultBlockState();
    public static final BlockState MAGENTA_GLASS = Blocks.MAGENTA_STAINED_GLASS.defaultBlockState();
    public static final BlockState BLACK_GLASS = Blocks.BLACK_STAINED_GLASS.defaultBlockState();
    public static final BlockState TINTED_GLASS = Blocks.TINTED_GLASS.defaultBlockState();
    public static final BlockState ICE = Blocks.PACKED_ICE.defaultBlockState();
    public static final BlockState FIRE = Blocks.FIRE.defaultBlockState();
    public static final BlockState SOUL_FIRE = Blocks.SOUL_FIRE.defaultBlockState();
    public static final BlockState SOUL_SOIL = Blocks.SOUL_SOIL.defaultBlockState();
    public static final BlockState LAVA_ROCK = Blocks.SMOOTH_BASALT.defaultBlockState();
    public static final BlockState LANTERN = Blocks.LANTERN.defaultBlockState();
    public static final BlockState SOUL_LANTERN = Blocks.SOUL_LANTERN.defaultBlockState();
    public static final BlockState IRON_BARS = Blocks.IRON_BARS.defaultBlockState();
    public static final BlockState FROGLIGHT = Blocks.VERDANT_FROGLIGHT.defaultBlockState();
    public static final BlockState PEARL_FROGLIGHT = Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState();
    public static final BlockState OCHRE_FROGLIGHT = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
    public static final BlockState MOSS = Blocks.MOSS_BLOCK.defaultBlockState();
    public static final BlockState PRISMARINE_BRICKS = Blocks.PRISMARINE_BRICKS.defaultBlockState();
    public static final BlockState LAMP_ON = Blocks.REDSTONE_LAMP.defaultBlockState().setValue(BlockStateProperties.LIT, true);
    public static final BlockState LAMP_OFF = Blocks.REDSTONE_LAMP.defaultBlockState();
    public static final BlockState CHAIN_X = Blocks.CHAIN.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X);
    public static final BlockState CHAIN_Y = Blocks.CHAIN.defaultBlockState();
    public static final BlockState CHAIN_Z = Blocks.CHAIN.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z);
    public static final BlockState AMETHYST_CLUSTER = Blocks.AMETHYST_CLUSTER.defaultBlockState();
    public static final BlockState END_ROD = Blocks.END_ROD.defaultBlockState();

    /** The see-through glass a warning is drawn in. */
    public static BlockState glass(BossTelegraph.Style style) {
        return switch (style) {
            case CRIMSON -> RED_GLASS;
            case HOLY -> YELLOW_GLASS;
            case VOID -> PURPLE_GLASS;
            case EARTH -> ORANGE_GLASS;
            case STAR -> LIGHT_BLUE_GLASS;
            case SAFE -> LIME_GLASS;
        };
    }

    /** The glowing block a warning fills with as its attack nears. */
    public static BlockState fill(BossTelegraph.Style style) {
        return switch (style) {
            case CRIMSON -> REDSTONE;
            case HOLY -> GOLD;
            case VOID -> CRYING_OBSIDIAN;
            case EARTH -> MAGMA;
            case STAR -> DIAMOND;
            case SAFE -> EMERALD;
        };
    }

    /** The edge of a warning when it flashes on. */
    public static BlockState edgeOn(BossTelegraph.Style style) {
        return switch (style) {
            case CRIMSON -> REDSTONE;
            case HOLY -> GLOWSTONE;
            case VOID -> AMETHYST;
            case EARTH -> SHROOMLIGHT;
            case STAR -> SEA_LANTERN;
            case SAFE -> FROGLIGHT;
        };
    }

    /** The edge of a warning between two flashes. */
    public static BlockState edgeOff(BossTelegraph.Style style) {
        return switch (style) {
            case CRIMSON -> RED_NETHER_BRICKS;
            case HOLY -> RAW_GOLD;
            case VOID -> OBSIDIAN;
            case EARTH -> NETHERRACK;
            case STAR -> PRISMARINE_BRICKS;
            case SAFE -> MOSS;
        };
    }
}
