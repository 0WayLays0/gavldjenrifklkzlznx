package com.waylays.arcanes.entity.errethys;

import com.waylays.arcanes.entity.SummonFollowOwnerGoal;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.errethys.ErrethysFx;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A mana sheep: a decoy in a deep fleece of mana. It never bites; it stays by its summoner and, every
 * {@link #TAUNT_EVERY} ticks, bleats out: every monster within {@link #TAUNT_RANGE} blocks that goes for its summoner
 * (or for one of their creatures) turns on the sheep instead. Its fleece lets it take a beating (much health, armour)
 * and it cannot be pushed.
 */
public class ManaSheep extends ManaSummon {
    /** Ticks between two bleats, and how far a bleat carries. */
    public static final int TAUNT_EVERY = 40;
    public static final double TAUNT_RANGE = 8;
    /** The entity event that makes it lift its head and bleat on the clients. */
    private static final byte BLEAT_EVENT = 100;
    private static final int BLEAT_ANIM = 15;

    /** Ticks left of the bleat's animation (client). */
    private int bleatAnim;

    public ManaSheep(EntityType<? extends ManaSheep> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30)
                .add(Attributes.ARMOR, 4)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.MOVEMENT_SPEED, .26)
                .add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    public AbstractSpell getSummoningSpell() {
        return ModSpells.MANA_SHEEP.get();
    }

    /** No attack: it keeps close to its summoner, where the monsters it draws come. */
    @Override
    protected void registerMoveGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new SummonFollowOwnerGoal(this, 1.2, 3, 1.5, -1));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, .6));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 6));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    /** Client: how far into its bleat it is, 0 to 1, or -1 when it is not bleating. */
    public float bleatProgress(float partialTick) {
        if (bleatAnim <= 0) {
            return -1;
        }
        return Mth.clamp((BLEAT_ANIM - bleatAnim + partialTick) / BLEAT_ANIM, 0, 1);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == BLEAT_EVENT) {
            bleatAnim = BLEAT_ANIM;
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (bleatAnim > 0) {
                bleatAnim--;
            }
            return;
        }
        if (isRemoved()) {
            return;
        }
        // The target the summoner picks up is of no use to it
        setTarget(null);
        if (tickCount % TAUNT_EVERY == 0) {
            taunt();
        }
    }

    /** Every monster around that goes for its summoner or their creatures turns on it instead. Returns how many. */
    public int taunt() {
        LivingEntity master = getSummoner();
        if (master == null) {
            return 0;
        }
        int drawn = 0;
        for (Mob mob : level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(TAUNT_RANGE))) {
            LivingEntity aim = mob.getTarget();
            if (aim == null || aim == this || mob == this || isAlliedTo(mob) || !(aim == master || isAlliedTo(aim))
                    || distanceToSqr(mob) > TAUNT_RANGE * TAUNT_RANGE) {
                continue;
            }
            mob.setTarget(this);
            // The monsters that hunt through their memory (piglins, hoglins...)
            mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, this);
            SpellUtil.particles(level(), ParticleTypes.ANGRY_VILLAGER, mob.getX(), mob.getEyeY() + .5, mob.getZ(), 1, .1, .1, .1, 0);
            drawn++;
        }
        if (drawn > 0) {
            level().broadcastEntityEvent(this, BLEAT_EVENT);
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.SHEEP_AMBIENT, SoundSource.NEUTRAL, 1f, .8f);
            for (int i = 0; i < 16; i++) {
                float a = i / 16f * Mth.TWO_PI;
                SpellUtil.particles(level(), ErrethysFx.PALE_DUST, getX() + Mth.cos(a) * 1.4, getY() + .8, getZ() + Mth.sin(a) * 1.4, 1, .02, .02, .02, 0);
            }
        }
        return drawn;
    }

    /** Tufts of its fleece fly off when it is struck. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide) {
            SpellUtil.particles(level(), ParticleTypes.CLOUD, getX(), getY() + getBbHeight() * .6, getZ(), 4, .3, .2, .3, .02);
            SpellUtil.particles(level(), ErrethysFx.PALE_DUST, getX(), getY() + getBbHeight() * .6, getZ(), 6, .35, .25, .35, .02);
        }
        return hurt;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SHEEP_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SHEEP_HURT;
    }

    @Override
    public float getVoicePitch() {
        return .85f + random.nextFloat() * .15f;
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
        playSound(SoundEvents.SHEEP_STEP, .15f, 1f);
    }
}
