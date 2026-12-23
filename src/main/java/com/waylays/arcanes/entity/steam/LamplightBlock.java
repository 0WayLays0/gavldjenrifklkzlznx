package com.waylays.arcanes.entity.steam;

import com.waylays.arcanes.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The light the arcane prosthesis's lamp sheds: the game's own light block, neither seen nor felt, moved along with its
 * bearer (see {@link SteamScene}). It looks to it itself that its lamp is still there, and goes out if not: none is left
 * behind, even by a game that stopped short.
 */
public class LamplightBlock extends LightBlock {
    private static final int LOOKS = 20;

    public LamplightBlock(Properties properties) {
        super(properties);
    }

    static boolean at(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(ModBlocks.LAMPLIGHT.get());
    }

    static void light(Level level, BlockPos pos) {
        level.setBlock(pos, ModBlocks.LAMPLIGHT.get().defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        level.scheduleTick(pos, ModBlocks.LAMPLIGHT.get(), LOOKS);
    }

    static void clear(Level level, BlockPos pos) {
        if (level.isLoaded(pos) && at(level, pos)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (SteamScene.lights(level, pos)) {
            level.scheduleTick(pos, this, LOOKS);
        } else {
            clear(level, pos);
        }
    }
}
