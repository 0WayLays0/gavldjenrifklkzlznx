package com.waylays.arcanes.merge.mixin;

import fr.eclipse.creatures.entity.Phalyndre;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerPlayerConnection;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;

/**
 * Phalyndre awake is sent to all who are in her arena, however far the server lets them see: she flies off a hundred and fifty blocks in her scenes, and was taken from them
 * in the middle, which ended the scene, and it was not taken up again when she came back.
 */
@Mixin(targets = "net.minecraft.server.level.ChunkMap$TrackedEntity")
public abstract class TrackedEntityMixin {
    @Shadow
    @Final
    ServerEntity serverEntity;
    @Shadow
    @Final
    Entity entity;
    @Shadow
    @Final
    private Set<ServerPlayerConnection> seenBy;

    @Inject(method = "updatePlayer", at = @At("HEAD"), cancellable = true)
    private void arcanes$wholeArena(ServerPlayer player, CallbackInfo ci) {
        if (entity instanceof Phalyndre moth && !moth.asleep() && !moth.isRemoved() && player.level() == entity.level() && moth.within(player.position())) {
            if (seenBy.add(player.connection)) {
                serverEntity.addPairing(player);
            }
            ci.cancel();
        }
    }
}
