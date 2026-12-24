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
 * The Medical Table: a trestle table of dark oak under a purple cloth, and on it a healer's things: an open book, its
 * inkwell and quill, two lit candles, two books, a red potion, a roll of bandage. The healers' station (its recipes are
 * set in the trades' editor).
 */
public class MedicalTableBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<MedicalTableBlock> CODEC = simpleCodec(MedicalTableBlock::new);
    /** The trestles, the beam between them, the top, what is on it. */
    private static final Map<Direction, VoxelShape> SHAPES = Turned.shapes(new double[] {2, 0, 2.5, 4, 11, 13.5}, new double[] {12, 0, 2.5, 14, 11, 13.5},
            new double[] {4, 3.2, 7, 12, 5, 9}, new double[] {0, 11, .5, 16, 12.65, 15.5}, new double[] {1.2, 12.65, 3, 15, 14.5, 12.8});

    public MedicalTableBlock(Properties properties) {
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
        // Its two candles burn
        Direction facing = state.getValue(FACING);
        for (double[] wick : new double[][] {{13.75, 17.2, 10.95}, {11.7, 15.8, 10.7}}) {
            Vec3 at = Turned.at(pos, facing, wick[0], wick[1], wick[2]);
            if (random.nextFloat() < .3f) {
                level.addParticle(ParticleTypes.SMOKE, at.x, at.y, at.z, 0, 0, 0);
            }
            level.addParticle(ParticleTypes.SMALL_FLAME, at.x, at.y, at.z, 0, 0, 0);
        }
    }
}
