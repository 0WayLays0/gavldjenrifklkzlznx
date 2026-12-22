package com.waylays.arcanes.entity.alphard;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A heart of the Garden of Aberrations: a mass of flesh beating on its stalk, rooted where it grew. Anyone may strike
 * it; once the garden's three hearts are broken, the garden comes apart (see AlphardScene). It does nothing else, drops
 * nothing, and goes with its garden.
 */
public class AlphardHeart extends Mob {
    /** The garden it beats for (its entity id), or -1. */
    private int garden = -1;

    public AlphardHeart(EntityType<? extends AlphardHeart> type, Level level) {
        super(type, level);
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30)
                .add(Attributes.MOVEMENT_SPEED, 0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    /** Its health, and its garden. */
    public void setup(double health, int garden) {
        this.garden = garden;
        var max = getAttribute(Attributes.MAX_HEALTH);
        if (max != null) {
            max.setBaseValue(health);
        }
        setHealth(getMaxHealth());
    }

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(Vec3.ZERO);
        if (!level().isClientSide && (garden < 0 || !(level().getEntity(garden) instanceof AlphardScene s) || !s.isAlive()) && tickCount > 5) {
            // Its garden is gone: it withers with it
            discard();
        }
        if (!level().isClientSide && tickCount % 20 == 0) {
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_HEARTBEAT, getSoundSource(), 1.2f, 1.1f);
        }
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(double x, double y, double z) {
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, getX(), getY() + .8, getZ(), 12, .4, .4, .4, .2);
            level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, getX(), getY() + .8, getZ(), 30, .5, .5, .5, .05);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.SLIME_BLOCK_BREAK, getSoundSource(), 1.5f, .5f);
        }
    }

    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
        // Nothing to take from it
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SLIME_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WARDEN_DEATH;
    }
}
