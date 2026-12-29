package com.waylays.arcanes.entity.ozmek;

import com.waylays.arcanes.entity.creature.CreatureMob;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.SpellUtil;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredHolder;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Ozmek: a tall, lean, blue-skinned tribal brawler who fights barehanded and moves like an acrobat. It comes from its
 * spawn egg only (it does not spawn in the world). It is at ease until someone strikes it: then it raises its guard and
 * fights back (and those near it of its kind with it), and lowers it again a while after the fight is over. Each of its
 * moves goes through a wind-up, its blow and a recovery, then waits its own cooldown; a blow landing during a wind-up
 * breaks it off (not the back flip's: it is getting away). Some blows are the physical skills players use (a flurry of
 * punches, a heavy punch, a back flip that is the evade, a dash); the jab, the pirouette kick (all round it) and the
 * somersault that comes down heel first on its prey are its own. It is one of the addon's creatures (CreatureMob): its
 * profile, set with /arcanes creature, can change its stats, its moves and everything else.
 */
public class Ozmek extends CreatureMob {
    /** How long a dead Ozmek lies before it goes: its fall lasts 1.6 s. */
    public static final int DEATH_TICKS = 34;
    /** The jab lands on this tick of its blow; the pirouette's leg sweeps round on this one; the somersault lands on this one. */
    static final int JAB_HIT = 2, SPIN_HIT = 6, FLIP_LAND = 12;
    /** How far round it the pirouette kick reaches (blocks from its middle). */
    static final double SPIN_REACH = 2.8;

    public static final List<MoveDef> MOVES = List.of(
            new MoveDef("JAB", 3, 6, 6, 12, 0, 1.3, 4, Role.MELEE),
            new MoveDef("FLURRY", 8, 22, 10, 100, 0, 1.6, 4, Role.MELEE),
            new MoveDef("HEAVY", 10, 10, 12, 70, 0, 2.0, 3, Role.MELEE),
            new MoveDef("SPIN", 6, 12, 10, 60, 0, 2.0, 3, Role.AREA),
            new MoveDef("FLIP", 8, 16, 10, 120, 2.5, 8.0, 4, Role.CLOSER),
            new MoveDef("BACKFLIP", 3, 12, 4, 100, 0, 2.2, 3, Role.ESCAPE),
            new MoveDef("DASH", 4, 8, 4, 60, 4.5, 10.0, 3, Role.CLOSER));

    private final MagicData magicData = new MagicData(true);
    /** Where the somersault comes down (its prey's place when it sprang). */
    @Nullable
    private Vec3 landing;

    public Ozmek(EntityType<? extends Ozmek> type, Level level) {
        super(type, level);
        this.xpReward = 15;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 34)
                .add(Attributes.ARMOR, 4)
                .add(Attributes.MOVEMENT_SPEED, .33)
                .add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.ATTACK_KNOCKBACK, .4)
                .add(Attributes.FOLLOW_RANGE, 28)
                .add(Attributes.SAFE_FALL_DISTANCE, 6);
    }

    @Override
    protected List<MoveDef> baseMoves() {
        return MOVES;
    }

    /** At ease until struck: it only fights back. */
    @Override
    protected boolean hostileByDesign() {
        return false;
    }

    @Override
    protected int deathTicks() {
        return DEATH_TICKS;
    }

    @Override
    public double preferredGap() {
        return 1.2;
    }

    @Override
    protected boolean canStart(MoveDef move, LivingEntity target) {
        return !(move.id().equals("BACKFLIP") || move.id().equals("FLIP")) || onGround();
    }

    @Override
    protected boolean turnsDuringBlow(MoveDef move) {
        return !move.id().equals("BACKFLIP") && !move.id().equals("SPIN");
    }

    /** A blow during a wind-up breaks it off, but not the back flip's: it is already getting away. */
    @Override
    protected boolean staggers() {
        MoveDef m = currentMove();
        return m == null || !m.id().equals("BACKFLIP");
    }

    @Override
    protected void onStart(MoveDef move, LivingEntity target) {
        if (move.id().equals("FLURRY") || move.id().equals("FLIP")) {
            playSound(ModSounds.OZMEK_SHOUT.get(), 1, voicePitch());
        }
    }

    @Nullable
    private static DeferredHolder<AbstractSpell, AbstractSpell> skill(String move) {
        return switch (move) {
            case "FLURRY" -> ModSpells.PUNCH_FLURRY;
            case "HEAVY" -> ModSpells.PUNCH;
            case "BACKFLIP" -> ModSpells.EVADE;
            case "DASH" -> ModSpells.DASH;
            default -> null;
        };
    }

    /** The first tick of the blow: a skill is cast, the somersault springs. */
    @Override
    protected void onExecuteStart(MoveDef move, LivingEntity target) {
        playSound(ModSounds.OZMEK_WHOOSH.get(), .9f, 1);
        landing = null;
        if (move.id().equals("FLIP")) {
            // Toward where its prey stands now, high enough to turn over once on the way
            landing = target.position();
            setDeltaMovement(flipVelocity(1));
            hasImpulse = true;
            return;
        }
        DeferredHolder<AbstractSpell, AbstractSpell> holder = skill(move.id());
        if (holder == null) {
            return;
        }
        AbstractSpell skill = holder.get();
        int level = level().getDifficulty() == Difficulty.HARD ? 2 : 1;
        if (skill.checkPreCastConditions(level(), level, this, magicData)) {
            skill.onCast(level(), level, this, CastSource.MOB, magicData);
        }
    }

    /** The somersault's flight on its tick {@code t}: straight at the landing, rising then falling as it would. */
    private Vec3 flipVelocity(int t) {
        Vec3 to = landing == null ? position() : landing;
        Vec3 flat = to.subtract(position()).multiply(1, 0, 1);
        int left = Math.max(1, FLIP_LAND - t + 1);
        Vec3 step = flat.lengthSqr() < 1.0E-4 ? Vec3.ZERO : flat.scale(1.0 / left);
        // Spring of .62 with the game's gravity (.08 a tick) is back on the ground about 15 ticks later
        return new Vec3(step.x, t <= 1 ? .62 : getDeltaMovement().y, step.z);
    }

    /** The blows of its own moves, tick by tick. */
    @Override
    protected void onExecuteTick(MoveDef move, int tick, LivingEntity target, boolean preyThere) {
        switch (move.id()) {
            case "JAB" -> {
                if (tick == JAB_HIT && preyThere && gap(target) <= far(move) + .4) {
                    doHurtTarget(target);
                }
            }
            case "SPIN" -> {
                if (tick == 2) {
                    setDeltaMovement(getDeltaMovement().add(0, .32, 0));
                    hasImpulse = true;
                }
                if (tick == SPIN_HIT) {
                    spinKick();
                }
            }
            case "FLIP" -> {
                if (tick < FLIP_LAND) {
                    setDeltaMovement(flipVelocity(tick + 1));
                    hasImpulse = true;
                    fallDistance = 0;
                } else if (tick == FLIP_LAND) {
                    heelDrop(target);
                }
            }
            default -> {}
        }
    }

    /** The pirouette's sweeping leg: everyone round it within reach is struck and thrown back. */
    private void spinKick() {
        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.2f;
        for (LivingEntity e : SpellUtil.enemiesAround(level(), position().add(0, 1, 0), SPIN_REACH, this, x -> true)) {
            strike(e, damage, .8);
        }
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1, .9f);
    }

    /** Coming down heel first: its prey (and whoever stands by it) struck hard, a burst of dust. */
    private void heelDrop(@Nullable LivingEntity target) {
        setDeltaMovement(getDeltaMovement().multiply(.2, 1, .2));
        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.8f;
        for (LivingEntity e : SpellUtil.enemiesAround(level(), position().add(0, .5, 0), 2.4, this, x -> true)) {
            if (strike(e, e == target ? damage : damage * .5f, 0)) {
                e.push(0, .35, 0);
                e.hurtMarked = true;
            }
        }
        SpellUtil.particles(level(), ParticleTypes.CLOUD, getX(), getY() + .1, getZ(), 14, .8, .05, .8, .02);
        playSound(SoundEvents.PLAYER_ATTACK_STRONG, 1.1f, .8f);
    }

    // ---------------------------------------------------------------- voice

    private float voicePitch() {
        return 1 + (random.nextFloat() - random.nextFloat()) * .1f;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.OZMEK_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.OZMEK_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.OZMEK_DEATH.get();
    }
}
