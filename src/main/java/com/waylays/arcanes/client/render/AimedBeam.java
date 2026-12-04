package com.waylays.arcanes.client.render;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Client: where a beam the caster holds ends this frame. The server says where it ends twenty times a second, and a
 * little late, so drawn there the beam swung behind the caster's aim in jerks. Here it goes where the caster aims as
 * they are drawn and stops at the first block on its way, as the server's does; short of that, it stops only where
 * the server last stopped it (on an enemy, in a prism) if that place is still on its line.
 */
public final class AimedBeam {
    /** How far off the beam's line, in blocks, the place where the server stopped it may be and still stop it. */
    private static final double ON_LINE = 1.2;

    private AimedBeam() {}

    /** How far a beam from {@code from} along {@code dir} (of length 1) goes before a block stops it, at most {@code range}. */
    public static double reach(Entity caster, Vec3 from, Vec3 dir, double range) {
        BlockHitResult block = caster.level().clip(new ClipContext(from, from.add(dir.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        return block.getType() == HitResult.Type.MISS ? range : block.getLocation().distanceTo(from);
    }

    /**
     * Where the beam {@code caster} holds from {@code from}, at most {@code range} blocks long, ends this frame;
     * {@code told} is where the server last said it ends.
     */
    public static Vec3 end(Entity caster, Vec3 from, double range, Vec3 told, float partialTicks) {
        Vec3 dir = caster.getViewVector(partialTicks);
        double length = reach(caster, from, dir, range);
        Vec3 rel = told.subtract(from);
        double along = rel.dot(dir);
        if (along > 0 && along < length - .05 && rel.subtract(dir.scale(along)).lengthSqr() < ON_LINE * ON_LINE) {
            length = along;
        }
        return from.add(dir.scale(length));
    }
}
