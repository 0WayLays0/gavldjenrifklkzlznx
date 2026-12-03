package com.waylays.arcanes.entity.errethys;

import com.waylays.arcanes.entity.SummonFollowOwnerGoal;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.errethys.ErrethysFx;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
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
 * A mana goat: sure-footed, bearded, its horns swept back. Up close it butts what its summoner fights; from
 * {@link #RAM_MIN} to {@link #RAM_MAX} blocks away it lowers its head, paws the ground and charges in a straight line:
 * if it reaches its prey, the blow is half again as heavy as a butt and throws the prey far back and up. A charge that
 * hits a wall ends there. It takes no fall damage.
 */
public class ManaGoat extends ManaSummon {
    /** The charge: from how far, how often, how hard. */
    public static final double RAM_MIN = 4, RAM_MAX = 12;
    public static final int RAM_EVERY = 80;
    public static final float RAM_DAMAGE = 1.5f;
    private static final double RAM_KNOCKBACK = 1.6, CHARGE_SPEED = .55;
    private static final int WIND_UP = 10, CHARGE_TICKS = 25;
    /** Whether its head is down (pawing the ground or charging), for its model. */
    private static final EntityDataAccessor<Boolean> CHARGING = SynchedEntityData.defineId(ManaGoat.class, EntityDataSerializers.BOOLEAN);

    /** A goat that has just taken shape can charge at once (its prey is often still far off). */
    private int ramCooldown;
    /** Ticks left pawing the ground, then charging (server). */
    private int windUp, chargeTicks;
    private Vec3 chargeDir = Vec3.ZERO;
    /** How many charges have reached their prey. */
    private int rams;

    public ManaGoat(EntityType<? extends ManaGoat> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 22)
                .add(Attributes.MOVEMENT_SPEED, .3)
                .add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.ATTACK_KNOCKBACK, 1)
                .add(Attributes.KNOCKBACK_RESISTANCE, .5)
                .add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.FOLLOW_RANGE, 28);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CHARGING, false);
    }

    @Override
    public AbstractSpell getSummoningSpell() {
        return ModSpells.MANA_GOAT.get();
    }

    @Override
    protected void registerMoveGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.3, true));
        this.goalSelector.addGoal(2, new SummonFollowOwnerGoal(this, 1.25, 6, 2.5, -1));
        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, .8));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    /** Whether its head is down, pawing the ground or charging (both sides). */
    public boolean isCharging() {
        return entityData.get(CHARGING);
    }

    /** How many of its charges have reached their prey. */
    public int getRams() {
        return rams;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || isRemoved()) {
            return;
        }
        if (ramCooldown > 0) {
            ramCooldown--;
        }
        LivingEntity target = getTarget();
        if (windUp > 0) {
            if (target == null || !target.isAlive()) {
                stopCharge();
                return;
            }
            windUp--;
            getNavigation().stop();
            setDeltaMovement(0, getDeltaMovement().y, 0);
            face(target);
            if (windUp % 4 == 0) {
                SpellUtil.particles(level(), ErrethysFx.SKY_DUST, getX(), getY() + .1, getZ(), 4, .3, .05, .3, .01);
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.GOAT_STEP, SoundSource.NEUTRAL, .6f, .8f);
            }
            if (windUp == 0) {
                Vec3 to = target.position().subtract(position());
                double flat = Math.sqrt(to.x * to.x + to.z * to.z);
                chargeDir = flat < 1e-3 ? Vec3.ZERO : new Vec3(to.x / flat, 0, to.z / flat);
                chargeTicks = CHARGE_TICKS;
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.GOAT_SCREAMING_PREPARE_RAM, SoundSource.NEUTRAL, .6f, 1.3f);
            }
            return;
        }
        if (chargeTicks > 0) {
            chargeTicks--;
            getNavigation().stop();
            setDeltaMovement(chargeDir.x * CHARGE_SPEED, getDeltaMovement().y, chargeDir.z * CHARGE_SPEED);
            hasImpulse = true;
            SpellUtil.particles(level(), ErrethysFx.SKY_DUST, getX(), getY() + .3, getZ(), 2, .2, .15, .2, 0);
            if (target != null && target.isAlive() && getBoundingBox().inflate(.5).intersects(target.getBoundingBox())) {
                ram(target);
                stopCharge();
            } else if (horizontalCollision || chargeTicks == 0 || target == null) {
                stopCharge();
            }
            return;
        }
        if (target != null && target.isAlive() && onGround() && ramCooldown <= 0 && !isInWater()) {
            double d = distanceTo(target);
            if (d > RAM_MIN && d < RAM_MAX && Math.abs(target.getY() - getY()) < 2.5 && hasLineOfSight(target)) {
                windUp = WIND_UP;
                ramCooldown = RAM_EVERY;
                entityData.set(CHARGING, true);
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.GOAT_PREPARE_RAM, SoundSource.NEUTRAL, .8f, 1f);
            }
        }
    }

    private void face(LivingEntity target) {
        Vec3 to = target.position().subtract(position());
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90;
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    private void stopCharge() {
        windUp = 0;
        chargeTicks = 0;
        entityData.set(CHARGING, false);
    }

    /** The charge strikes home: a heavy blow that throws the prey far back and up. */
    private void ram(LivingEntity target) {
        rams++;
        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * RAM_DAMAGE;
        // A butt that landed a moment before leaves its prey briefly hard to hurt: the charge still lands in full
        target.invulnerableTime = 0;
        if (target.hurt(damageSources().mobAttack(this), damage)) {
            double resist = Mth.clamp(1 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0, 1);
            target.push(chargeDir.x * RAM_KNOCKBACK * resist, .45 * resist, chargeDir.z * RAM_KNOCKBACK * resist);
            target.hurtMarked = true;
        }
        setDeltaMovement(getDeltaMovement().multiply(-.2, 1, -.2));
        Vec3 c = target.getBoundingBox().getCenter();
        SpellUtil.particles(level(), ErrethysFx.SKY_DUST, c.x, c.y, c.z, 18, .4, .4, .4, .05);
        SpellUtil.particles(level(), ErrethysFx.PALE_DUST, c.x, c.y, c.z, 8, .3, .3, .3, .02);
        level().playSound(null, c.x, c.y, c.z, SoundEvents.GOAT_RAM_IMPACT, SoundSource.NEUTRAL, 1f, 1f);
        level().playSound(null, c.x, c.y, c.z, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.NEUTRAL, .6f, .8f);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.GOAT_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.GOAT_HURT;
    }

    @Override
    public float getVoicePitch() {
        return 1.1f + random.nextFloat() * .15f;
    }

    @Override
    protected float getSoundVolume() {
        return .6f;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.GOAT_STEP, .15f, 1f);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("RamCooldown", ramCooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        ramCooldown = tag.getInt("RamCooldown");
    }
}
