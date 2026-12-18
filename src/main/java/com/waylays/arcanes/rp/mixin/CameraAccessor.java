package com.waylays.arcanes.rp.mixin;

import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The camera's own setters, for the chosen one's film (see EluCamera). */
@Mixin(Camera.class)
public interface CameraAccessor {
    @Invoker("setPosition")
    void arcanes$setPosition(Vec3 pos);

    @Invoker("setRotation")
    void arcanes$setRotation(float yRot, float xRot);
}
