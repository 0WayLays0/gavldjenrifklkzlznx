package com.waylays.arcanes.merge.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import fr.eclipse.creatures.client.PhalCine;
import fr.eclipse.creatures.entity.Phalyndre;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Phalyndre's scenes are filmed from round her arena's middle: whoever is too far from it to have its ground keeps their own eyes, rather than be shown the void. */
@Mixin(value = PhalCine.class, remap = false)
public abstract class PhalCineMixin {
    @ModifyReturnValue(method = "playing", at = @At("RETURN"))
    private static Phalyndre arcanes$whereThereIsGround(Phalyndre moth) {
        Minecraft mc = Minecraft.getInstance();
        if (moth == null || mc.player == null || mc.level == null) {
            return moth;
        }
        Vec3 home = moth.home();
        return mc.player.position().subtract(home).horizontalDistance() < mc.options.getEffectiveRenderDistance() * 16 - 20 && mc.level.hasChunkAt(BlockPos.containing(home)) ? moth : null;
    }
}
