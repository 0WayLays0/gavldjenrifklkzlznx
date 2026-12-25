package com.waylays.arcanes.rp.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.waylays.arcanes.entity.wall.Solid;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/** The moving walls of Wall Magic stop whoever walks into them, as blocks do (see {@link Solid}). */
@Mixin(Entity.class)
public abstract class EntitySolidMixin {
    @ModifyExpressionValue(method = "collide(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getEntityCollisions(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
    private List<VoxelShape> arcanes$walls(List<VoxelShape> found, Vec3 way) {
        Entity self = (Entity) (Object) this;
        return Solid.All.with(self, self.getBoundingBox().expandTowards(way).inflate(1.3), found);
    }
}
