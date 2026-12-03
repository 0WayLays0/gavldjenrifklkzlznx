package com.waylays.arcanes.entity.errethys;

import com.waylays.arcanes.entity.OwnedSummon;
import com.waylays.arcanes.entity.SummonFollowOwnerGoal;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.errethys.ErrethysFx;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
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
 * A mana gorilla: a great ape of mana, broad as a door, walking on its knuckles. It takes blows that would fell
 * others (much health, armour, hard to push) and punches what its summoner fights with heavy fists. Every
 * {@link #POUND_EVERY} ticks, with its prey close, it rears up, both fists high, and brings them down on the ground: the
 * shock hurts and throws up its summoner's enemies within {@link #POUND_RADIUS} blocks (its prey and what goes for its
 * summoner or their creatures), and leaves every other creature alone.
 */
public class ManaGorilla extends ManaSummon {
    /** The ground pound: how often, from how close, how wide, how hard (times its punch). */
    public static final int POUND_EVERY = 100;
    public static final double POUND_REACH = 3.5, POUND_RADIUS = 4;
    public static final float POUND_DAMAGE = 1f;
    /** Ticks with its fists high before they come down, and the whole of it as the model plays it. */
    public static final int POUND_WIND_UP = 12, POUND_ANIM = POUND_WIND_UP + 8;
    /** The entity event that starts the pound's animation on the clients. */
    private static final byte POUND_EVENT = 100;

    private int poundCooldown = 40;
    /** Ticks left with its fists high (server). */
    private int windUp;
    /** Ticks left of the pound's animation (client). */
    private int poundAnim;
    /** How many pounds have hit something. */
    private int pounds;

    public ManaGorilla(EntityType<? extends ManaGorilla> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40)
                .add(Attributes.ARMOR, 6)
                .add(Attributes.MOVEMENT_SPEED, .28)
                .add(Attributes.ATTACK_DAMAGE, 7)
                .add(Attributes.ATTACK_KNOCKBACK, 1.2)
                .add(Attributes.KNOCKBACK_RESISTANCE, .8)
                .add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    public AbstractSpell getSummoningSpell() {
        return ModSpells.MANA_GORILLA.get();
    }

    @Override
    protected void registerMoveGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2, true));
        this.goalSelector.addGoal(2, new SummonFollowOwnerGoal(this, 1.2, 7, 3, -1));
        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, .7));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 10));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    /** How many of its pounds have hit something. */
    public int getPounds() {
        return pounds;
    }

    /** Client: how far into the pound's animation it is, 0 to 1, or -1 when it is not pounding. */
    public float poundProgress(float partialTick) {
        if (poundAnim <= 0) {
            return -1;
        }
        return Mth.clamp((POUND_ANIM - poundAnim + partialTick) / POUND_ANIM, 0, 1);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == POUND_EVENT) {
            poundAnim = POUND_ANIM;
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (poundAnim > 0) {
                poundAnim--;
            }
            return;
        }
        if (isRemoved()) {
            return;
        }
        if (poundCooldown > 0) {
            poundCooldown--;
        }
        if (windUp > 0) {
            windUp--;
            getNavigation().stop();
            setDeltaMovement(0, getDeltaMovement().y, 0);
            if (windUp == 0) {
                slam();
            }
            return;
        }
        LivingEntity target = getTarget();
        if (target != null && target.isAlive() && onGround() && poundCooldown <= 0 && distanceTo(target) < POUND_REACH) {
            windUp = POUND_WIND_UP;
            poundCooldown = POUND_EVERY;
            level().broadcastEntityEvent(this, POUND_EVENT);
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.NEUTRAL, .7f, 1.3f);
        }
    }

    /** Its fists come down: the ground shakes and its summoner's enemies around are hurt and thrown up. */
    private void slam() {
        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * POUND_DAMAGE;
        boolean hit = false;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(POUND_RADIUS, 1.5, POUND_RADIUS))) {
            if (!isEnemy(e) || distanceToSqr(e) > POUND_RADIUS * POUND_RADIUS) {
                continue;
            }
            if (e.hurt(damageSources().mobAttack(this), damage)) {
                hit = true;
                Vec3 away = e.position().subtract(position()).multiply(1, 0, 1);
                away = away.lengthSqr() < 1e-4 ? Vec3.ZERO : away.normalize();
                double resist = Mth.clamp(1 - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0, 1);
                e.push(away.x * .5 * resist, .6 * resist, away.z * .5 * resist);
                e.hurtMarked = true;
            }
        }
        if (hit) {
            pounds++;
        }
        BlockState ground = level().getBlockState(blockPosition().below());
        for (int i = 0; i < 24; i++) {
            float a = i / 24f * Mth.TWO_PI;
            double r = 1.2 + random.nextDouble() * (POUND_RADIUS - 1.2);
            double x = getX() + Mth.cos(a) * r, z = getZ() + Mth.sin(a) * r;
            if (!ground.isAir()) {
                SpellUtil.particles(level(), new BlockParticleOption(ParticleTypes.BLOCK, ground), x, getY() + .1, z, 2, .1, .05, .1, .1);
            }
            SpellUtil.particles(level(), i % 2 == 0 ? ErrethysFx.SKY_DUST : ErrethysFx.PALE_DUST, x, getY() + .2, z, 1, .05, .05, .05, .02);
        }
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.NEUTRAL, 1f, .6f);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.NEUTRAL, .9f, .5f);
    }

    /** Its prey, and whatever goes for its summoner or their creatures; never an ally. */
    private boolean isEnemy(LivingEntity e) {
        if (e == this || !e.isAlive() || isAlliedTo(e) || e == getSummoner()) {
            return false;
        }
        if (e == getTarget()) {
            return true;
        }
        if (e instanceof Mob mob && mob.getTarget() != null) {
            LivingEntity aim = mob.getTarget();
            return aim == getSummoner() || aim instanceof OwnedSummon && isAlliedTo(aim);
        }
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.RAVAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RAVAGER_HURT;
    }

    @Override
    public float getVoicePitch() {
        return 1.35f + random.nextFloat() * .15f;
    }

    @Override
    protected float getSoundVolume() {
        return .55f;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 220;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.RAVAGER_STEP, .2f, 1.3f);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("PoundCooldown", poundCooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        poundCooldown = tag.getInt("PoundCooldown");
    }
}
