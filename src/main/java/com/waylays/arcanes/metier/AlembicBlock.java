package com.waylays.arcanes.metier;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

/**
 * The Alembic: a small copper still on a wooden board: the round pot on its iron stand over a burner, its neck, the pipe
 * with its brass valve bending down to the condenser. The station of the alchemists and the healers (its recipes are set
 * in the trades' editor); on its own it only smokes and glows, and drips at its tap.
 */
public class AlembicBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<AlembicBlock> CODEC = simpleCodec(AlembicBlock::new);
    /** The board, the pot and its neck, the condenser. */
    private static final Map<Direction, VoxelShape> SHAPES = Turned.shapes(new double[] {.5, 0, 2, 15.5, 1.5, 14}, new double[] {1.1, 1.5, 4.4, 8.3, 9.6, 11.6},
            new double[] {3.1, 9.6, 6.4, 6.3, 16, 9.6}, new double[] {9.3, 1.5, 5.2, 14.9, 11.4, 10.8});

    public AlembicBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        Direction facing = state.getValue(FACING);
        // The burner's flame under the pot, a wisp of steam off the valve, now and then a drop from the condenser's tap
        if (random.nextInt(3) == 0) {
            Vec3 at = Turned.at(pos, facing, 4.8, 4.3, 8);
            level.addParticle(ParticleTypes.SMALL_FLAME, at.x + (random.nextDouble() - .5) * .08, at.y, at.z + (random.nextDouble() - .5) * .08, 0, .004, 0);
        }
        if (random.nextInt(4) == 0) {
            Vec3 at = Turned.at(pos, facing, 8.2, 15.5, 8);
            level.addParticle(ParticleTypes.WHITE_SMOKE, at.x, at.y, at.z, 0, .02, 0);
        }
        if (random.nextInt(14) == 0) {
            Vec3 at = Turned.at(pos, facing, 12.1, 4.1, 4.2);
            level.addParticle(ParticleTypes.DRIPPING_WATER, at.x, at.y, at.z, 0, 0, 0);
        }
    }
}
