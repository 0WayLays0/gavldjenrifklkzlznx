package com.waylays.arcanes.entity.errethys;

import com.waylays.arcanes.entity.SummonFollowOwnerGoal;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.errethys.ErrethysFx;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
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

import javax.annotation.Nullable;

/**
 * A mana raccoon: small, quick and masked, a thief. It bites what its summoner fights and, at every bite that lands,
 * snatches one of its prey's blessings (a beneficial effect: the strongest, else the one that lasts longest) and
 * carries it to its summoner, who keeps it for {@link #STOLEN_MAX_TICKS} ticks at most.
 */
public class ManaRaccoon extends ManaSummon {
    /** The longest a stolen blessing lasts on the summoner (half a minute). */
    public static final int STOLEN_MAX_TICKS = 600;

    public ManaRaccoon(EntityType<? extends ManaRaccoon> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10)
                .add(Attributes.MOVEMENT_SPEED, .36)
                .add(Attributes.ATTACK_DAMAGE, 3)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    public AbstractSpell getSummoningSpell() {
        return ModSpells.MANA_RACCOON.get();
    }

    @Override
    protected void registerMoveGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.5, true));
        this.goalSelector.addGoal(2, new SummonFollowOwnerGoal(this, 1.4, 5, 2, -1));
        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, .9));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 6));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity prey && !level().isClientSide) {
            steal(prey);
        }
        return hit;
    }

    /**
     * Takes one blessing off {@code prey} (the strongest, else the one that lasts longest) and gives it to the summoner,
     * for {@link #STOLEN_MAX_TICKS} ticks at most. Returns what was taken, or null if the prey had nothing to take.
     */
    @Nullable
    public MobEffectInstance steal(LivingEntity prey) {
        MobEffectInstance best = null;
        for (MobEffectInstance effect : prey.getActiveEffects()) {
            if (effect.getEffect().value().isBeneficial() && (best == null || effect.getAmplifier() > best.getAmplifier()
                    || effect.getAmplifier() == best.getAmplifier() && lasts(effect) > lasts(best))) {
                best = effect;
            }
        }
        if (best == null) {
            return null;
        }
        MobEffectInstance taken = new MobEffectInstance(best.getEffect(), Math.min(lasts(best), STOLEN_MAX_TICKS), best.getAmplifier(),
                best.isAmbient(), best.isVisible(), best.showIcon());
        prey.removeEffect(best.getEffect());
        LivingEntity master = getSummoner();
        Vec3 from = prey.getBoundingBox().getCenter();
        if (master != null && master.isAlive() && master.level() == level()) {
            master.addEffect(taken, this);
            // A thread of light from the prey to the summoner, carrying the blessing
            Vec3 to = master.getBoundingBox().getCenter();
            for (int i = 1; i < 10; i++) {
                Vec3 p = from.lerp(to, i / 10.0);
                SpellUtil.particles(level(), i % 2 == 0 ? ErrethysFx.PALE_DUST : ErrethysFx.SKY_DUST, p.x, p.y, p.z, 1, .04, .04, .04, 0);
            }
        }
        SpellUtil.particles(level(), ErrethysFx.PALE_DUST, from.x, from.y, from.z, 8, .3, .3, .3, .02);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, .6f, 1.4f);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, .6f, 1.5f);
        return taken;
    }

    /** How long an effect still lasts, endless ones the longest. */
    private static int lasts(MobEffectInstance effect) {
        return effect.isInfiniteDuration() ? Integer.MAX_VALUE : effect.getDuration();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return getTarget() != null ? SoundEvents.FOX_AGGRO : SoundEvents.FOX_SNIFF;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.FOX_HURT;
    }

    @Override
    public float getVoicePitch() {
        return 1.3f + random.nextFloat() * .15f;
    }

    @Override
    protected float getSoundVolume() {
        return .5f;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.FOX_STEP, .12f, 1.2f);
    }
}
