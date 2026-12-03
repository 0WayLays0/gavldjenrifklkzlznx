package com.waylays.arcanes.entity.errethys;

import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.errethys.ErrethysFx;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * A mana dove: it never fights. It wheels in slow circles above its summoner's head and, every {@link #CLEANSE_EVERY}
 * ticks, shakes its wings over them: a fall of pale light that washes away every harmful effect on them (poison,
 * weakness, slowness, wither...). Where the butterfly heals, the dove cleanses. Its summoner only.
 */
public class ManaDove extends ManaSummon implements FlyingAnimal {
    /** Ticks between two cleansings. */
    public static final int CLEANSE_EVERY = 160;

    public ManaDove(EntityType<? extends ManaDove> entityType, Level level) {
        super(entityType, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 6)
                .add(Attributes.FLYING_SPEED, .6)
                .add(Attributes.MOVEMENT_SPEED, .25)
                .add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    public AbstractSpell getSummoningSpell() {
        return ModSpells.MANA_DOVE.get();
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        navigation.setCanPassDoors(true);
        return navigation;
    }

    /** No attack: it only wheels above its summoner. */
    @Override
    protected void registerMoveGoals() {
        this.goalSelector.addGoal(1, new WheelAboveOwnerGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || isRemoved()) {
            return;
        }
        // The target the summoner picks up is of no use to it
        setTarget(null);
        if (tickCount % CLEANSE_EVERY == 0) {
            cleanse(getSummoner());
        }
    }

    /** Pale light falls from its wings over its summoner and every harmful effect on them is gone. Returns how many. */
    public int cleanse(LivingEntity owner) {
        if (owner == null || !owner.isAlive() || owner.level() != level()) {
            return 0;
        }
        List<Holder<MobEffect>> harmful = new ArrayList<>();
        for (MobEffectInstance effect : owner.getActiveEffects()) {
            if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                harmful.add(effect.getEffect());
            }
        }
        for (Holder<MobEffect> effect : harmful) {
            owner.removeEffect(effect);
        }
        Vec3 from = getBoundingBox().getCenter();
        Vec3 to = owner.getBoundingBox().getCenter();
        for (int i = 0; i <= 8; i++) {
            Vec3 p = from.lerp(to, i / 8.0);
            SpellUtil.particles(level(), ErrethysFx.PALE_DUST, p.x, p.y, p.z, 1, .05, .05, .05, 0);
        }
        // A soft rain of light over the summoner
        SpellUtil.particles(level(), ErrethysFx.PALE_DUST, owner.getX(), owner.getY() + owner.getBbHeight() + .4, owner.getZ(), 14, .45, .1, .45, 0);
        if (!harmful.isEmpty()) {
            SpellUtil.particles(level(), ParticleTypes.END_ROD, to.x, to.y, to.z, 6, .3, .4, .3, .02);
            level().playSound(null, owner.getX(), owner.getY(), owner.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.NEUTRAL, .8f, 1.9f);
        }
        return harmful.size();
    }

    /** As swift as the butterfly. */
    @Override
    protected float getFlyingSpeed() {
        return getSpeed() * .04f;
    }

    @Override
    public boolean isFlying() {
        return !onGround();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    /** Client: a white feather of light now and then. */
    @Override
    protected void sparkle() {
        if (random.nextInt(3) == 0) {
            level().addParticle(random.nextInt(4) == 0 ? ErrethysFx.SKY_DUST : ErrethysFx.PALE_DUST,
                    getRandomX(.6), getY() + random.nextDouble() * getBbHeight(), getRandomZ(.6), 0, -.02, 0);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PARROT_AMBIENT;
    }

    @Override
    public float getVoicePitch() {
        return .6f + random.nextFloat() * .1f;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PARROT_HURT;
    }

    @Override
    protected float getSoundVolume() {
        return .35f;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }

    /** Wheels in a wide, slow circle above its summoner's head; comes back at once when left far behind. */
    static class WheelAboveOwnerGoal extends Goal {
        private final ManaDove dove;
        private float angle;

        WheelAboveOwnerGoal(ManaDove dove) {
            this.dove = dove;
            setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return dove.getSummoner() != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity owner = dove.getSummoner();
            if (owner == null) {
                return;
            }
            if (dove.distanceToSqr(owner) > 14 * 14) {
                Vec3 spot = owner.getEyePosition().add(0, 1.2, 0);
                if (dove.level().noCollision(dove, dove.getBoundingBox().move(spot.subtract(dove.position())))) {
                    dove.moveTo(spot.x, spot.y, spot.z, dove.getYRot(), 0);
                }
                return;
            }
            angle += .045f;
            double x = owner.getX() + Mth.cos(angle) * 2.2;
            double z = owner.getZ() + Mth.sin(angle) * 2.2;
            double y = owner.getY() + owner.getBbHeight() + 1.1 + Mth.sin(angle * 1.5f) * .25;
            dove.getMoveControl().setWantedPosition(x, y, z, .8);
        }
    }
}
