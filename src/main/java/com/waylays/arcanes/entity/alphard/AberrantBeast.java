package com.waylays.arcanes.entity.alphard;

import com.waylays.arcanes.entity.SummonFollowOwnerGoal;
import com.waylays.arcanes.entity.errethys.ManaSummon;
import com.waylays.arcanes.registry.ModSpells;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The aberrant beast hatched by Alphard's Monstrous Bloom: a thing of dark flesh on four legs, bone bursting out of its
 * back in spines, its jaws too wide. It fights what its summoner fights: its jaws, and now and then a leap onto a foe
 * further off. When its time is up it comes apart into flesh.
 */
public class AberrantBeast extends ManaSummon {
    /** How long between two leaps. */
    public static final int LEAP_COOLDOWN = 80;

    private static final EntityDataAccessor<Integer> DATA_BITE = SynchedEntityData.defineId(AberrantBeast.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LEAP = SynchedEntityData.defineId(AberrantBeast.class, EntityDataSerializers.INT);

    private int leapCooldown = 40;

    public AberrantBeast(EntityType<? extends AberrantBeast> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 50)
                .add(Attributes.ARMOR, 6)
                .add(Attributes.MOVEMENT_SPEED, .32)
                .add(Attributes.ATTACK_DAMAGE, 7)
                .add(Attributes.ATTACK_KNOCKBACK, .8)
                .add(Attributes.KNOCKBACK_RESISTANCE, .6)
                .add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BITE, -100);
        builder.define(DATA_LEAP, -100);
    }

    /** The tick its jaws last closed on a foe. */
    public int biteTick() {
        return this.entityData.get(DATA_BITE);
    }

    /** The tick it last leapt. */
    public int leapTick() {
        return this.entityData.get(DATA_LEAP);
    }

    @Override
    public AbstractSpell getSummoningSpell() {
        return ModSpells.MONSTROUS_BLOOM.get();
    }

    @Override
    protected void registerMoveGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.3, true));
        this.goalSelector.addGoal(2, new SummonFollowOwnerGoal(this, 1.2, 8, 3, -1));
        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, .8));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        LivingEntity target = getTarget();
        if (--leapCooldown <= 0 && target != null && target.isAlive() && onGround() && hasLineOfSight(target)) {
            double d = distanceTo(target);
            if (d > 4 && d < 11) {
                // A leap onto the foe further off
                Vec3 to = target.position().subtract(position());
                setDeltaMovement(to.x * .17, .55 + to.y * .05, to.z * .17);
                hurtMarked = true;
                leapCooldown = LEAP_COOLDOWN;
                this.entityData.set(DATA_LEAP, tickCount);
                playSound(SoundEvents.RAVAGER_ROAR, .8f, 1.5f);
            }
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            this.entityData.set(DATA_BITE, tickCount);
            playSound(SoundEvents.RAVAGER_ATTACK, 1, 1.2f);
            if (level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, target.getX(), target.getY() + target.getBbHeight() * .6, target.getZ(), 4, .2, .2, .2, .1);
            }
        }
        return hit;
    }

    @Override
    protected void sparkle() {
        if (random.nextInt(6) == 0) {
            level().addParticle(ParticleTypes.SCULK_CHARGE_POP, getRandomX(.8), getY() + random.nextDouble() * 1.4, getRandomZ(.8), 0, .01, 0);
        }
    }

    @Override
    protected void dissolveFx() {
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, getX(), getY() + .8, getZ(), 40, .7, .5, .7, .05);
            level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, getX(), getY() + .8, getZ(), 10, .6, .4, .6, .1);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.SLIME_BLOCK_BREAK, getSoundSource(), 1.5f, .4f);
        }
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return getTarget() != null ? SoundEvents.RAVAGER_AMBIENT : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RAVAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RAVAGER_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.SLIME_SQUISH_SMALL, .6f, .6f);
    }
}
