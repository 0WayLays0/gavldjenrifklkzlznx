package com.waylays.arcanes.metier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/** What a station's model says facing north (in sixteenths of a block), turned as its blockstate turns it. */
final class Turned {
    private Turned() {}

    private static double[] turn(Direction facing, double x, double z) {
        double a = x - 8, b = z - 8;
        return switch (facing) {
            case EAST -> new double[] {8 - b, 8 + a};
            case SOUTH -> new double[] {8 - a, 8 - b};
            case WEST -> new double[] {8 + b, 8 - a};
            default -> new double[] {x, z};
        };
    }

    /** A point of the model, in the world. */
    static Vec3 at(BlockPos pos, Direction facing, double x, double y, double z) {
        double[] p = turn(facing, x, z);
        return new Vec3(pos.getX() + p[0] / 16, pos.getY() + y / 16, pos.getZ() + p[1] / 16);
    }

    /** The shape made of {@code boxes} (from x, y, z to x, y, z), for each way it can face. */
    static Map<Direction, VoxelShape> shapes(double[]... boxes) {
        Map<Direction, VoxelShape> out = new EnumMap<>(Direction.class);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            VoxelShape shape = Shapes.empty();
            for (double[] b : boxes) {
                double[] p = turn(facing, b[0], b[2]), q = turn(facing, b[3], b[5]);
                shape = Shapes.or(shape, Block.box(Math.min(p[0], q[0]), b[1], Math.min(p[1], q[1]), Math.max(p[0], q[0]), b[4], Math.max(p[1], q[1])));
            }
            out.put(facing, shape);
        }
        return out;
    }
}
