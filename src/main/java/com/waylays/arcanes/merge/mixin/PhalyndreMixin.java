package com.waylays.arcanes.merge.mixin;

import fr.eclipse.creatures.entity.Phalyndre;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

/** Whoever watches her scenes sees her move though she is over ground they have not loaded (see {@link TrackedEntityMixin}): a client leaves still what is there. */
@Mixin(Phalyndre.class)
public abstract class PhalyndreMixin extends Entity {
    private PhalyndreMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override
    public boolean isAlwaysTicking() {
        return level().isClientSide || super.isAlwaysTicking();
    }
}
