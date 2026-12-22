package com.waylays.arcanes.umbra;

import com.waylays.arcanes.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A potion set down: nothing to remember, only there to be drawn moving. */
public class FlaskBlockEntity extends BlockEntity {
    public FlaskBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.FLASK.get(), pos, state);
    }
}
