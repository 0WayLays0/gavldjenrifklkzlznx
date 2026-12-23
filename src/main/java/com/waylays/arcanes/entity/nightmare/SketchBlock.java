package com.waylays.arcanes.entity.nightmare;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** A thing drawn in the air and grown solid (Sketch of the Impossible): lines of light and nothing between them. There for a time only. */
public class SketchBlock extends Block {
    public SketchBlock(Properties properties) {
        super(properties);
    }

    /** One drawing, not a pile of boxes. */
    @Override
    protected boolean skipRendering(BlockState state, BlockState beside, Direction side) {
        return beside.is(this) || super.skipRendering(state, beside, side);
    }
}
