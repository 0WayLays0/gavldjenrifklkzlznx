package com.waylays.arcanes.umbra;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * One of the potions set down: the Rootbound Flask (green glass in the grip of old roots, smoking), the Chained
 * Phylactery (a coffin of crystal wound in chains and padlocked, lightning shut in it), the Bloodglass Bottle (tall, square,
 * cracked, red) or the Nightcut Flacon (black cut glass and silver). An ornament: broken, it can be
 * picked up again and drunk. Drawn in 3D by the game's code (client/render/umbra/FlaskRenderer).
 */
public class FlaskBlock extends BaseEntityBlock {
    public enum Kind {ROOTBOUND, CHAINED, BLOODGLASS, NIGHTCUT}

    public static final MapCodec<FlaskBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.xmap(Kind::valueOf, Kind::name).fieldOf("kind").forGetter(b -> b.kind), propertiesCodec()).apply(i, FlaskBlock::new));
    private static final VoxelShape ROOTS = Block.box(3, 0, 3, 13, 14, 13), CRYSTAL = Block.box(4.5, 0, 4.5, 11.5, 15, 11.5),
            BOTTLE = Block.box(5.5, 0, 5.5, 10.5, 15, 10.5);

    private final Kind kind;

    public FlaskBlock(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (kind) {
            case ROOTBOUND -> ROOTS;
            case CHAINED, NIGHTCUT -> CRYSTAL;
            case BLOODGLASS -> BOTTLE;
        };
    }

    /** It stands on something. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Block.canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return direction == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FlaskBlockEntity(pos, state);
    }
}
