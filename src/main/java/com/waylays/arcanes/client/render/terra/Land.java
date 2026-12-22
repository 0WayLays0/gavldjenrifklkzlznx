package com.waylays.arcanes.client.render.terra;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;

/** The ground under a scene as its drawing needs it: how high it lies (from the scene's own place), and the blocks it is made of. */
public abstract class Land {
    /** Where the scene stands within its own block. */
    protected final float fx, fz;
    /** What a drawing worked out once from this ground. */
    Object kept;

    protected Land(float fx, float fz) {
        this.fx = fx;
        this.fz = fz;
    }

    /** The height of the ground's top in the block column at (x, z); NaN: there is none near. */
    public abstract float y(float x, float z);

    /** The ground's top block in the column at (x, z), drawn round the pose's origin, a block across. */
    public abstract void block(PoseStack ps, MultiBufferSource buffer, float x, float z, int light);

    /** The middle of the block column at (x), (z). */
    final float midX(float x) {
        return Mth.floor(x + fx) + .5f - fx;
    }

    final float midZ(float z) {
        return Mth.floor(z + fz) + .5f - fz;
    }
}
