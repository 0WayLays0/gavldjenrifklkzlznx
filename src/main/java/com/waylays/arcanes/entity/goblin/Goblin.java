package com.waylays.arcanes.entity.goblin;

import com.waylays.arcanes.entity.creature.CreatureMob;
import com.waylays.arcanes.registry.ModAttributes;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.registry.ModSpells;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.DeferredHolder;

import javax.annotation.Nullable;
import java.util.List;

/**
 * A goblin: a small, hunched, cunning skirmisher that stabs with a notched dagger and throws knives from its bandolier.
 * Each of its moves goes through a wind-up (it shows what is coming), its blow, and a recovery (an opening), then waits
 * its own cooldown. The blows are the physical skills players use (dagger stabs, knife throw, fan of knives, pinning
 * knife, flank, evade), cast by the goblin itself at the first tick of the blow; the plain strike is its own. A blow
 * landing during a wind-up breaks it off (not the evade's). It is one of the addon's creatures (CreatureMob): the
 * common fight goal chooses its moves, and its profile, set with /arcanes creature, can change everything about it.
 *
 * <p>The client is told the move and its phase (synced) and plays the matching keyframe clip (GoblinModel): the idle
 * always (its moves were made to lie over it), a blow's clip on into the recovery, the hurt flinch when hit, the fall
 * when it dies (it lies {@link #DEATH_TICKS} ticks before it goes, for the fall to play).
 */
public class Goblin extends CreatureMob {
    /** Its moves by name (the move ids of its profile are these names). */
    public enum Move { NONE, STRIKE, STABS, THROW, FAN, PIN, FLANK, EVADE }

    /** How long a dead goblin lies before it goes: its fall lasts 1.5 s. */
    public static final int DEATH_TICKS = 30;
    /** The strike's blow lands on this tick of its execution. */
    static final int STRIKE_HIT = 3;

    public static final List<MoveDef> MOVES = List.of(
            new MoveDef("STRIKE", 5, 8, 10, 20, 0, 1.2, 4, Role.MELEE),
            new MoveDef("STABS", 8, 12, 14, 80, 0, 1.6, 4, Role.MELEE),
            new MoveDef("THROW", 12, 10, 10, 70, 3.4, 15.5, 5, Role.RANGED),
            new MoveDef("FAN", 16, 12, 16, 160, 2.4, 9.5, 3, Role.RANGED),
            new MoveDef("PIN", 14, 10, 6, 220, 3.4, 11.5, 3, Role.RANGED),
            new MoveDef("FLANK", 10, 10, 14, 180, 1.4, 4.4, 3, Role.CLOSER),
            new MoveDef("EVADE", 4, 12, 6, 140, 0, 2.9, 3, Role.ESCAPE));

    /** The tick of its wind-up a throwing knife (or the fan of them) is out of the bandolier and in the hand. */
    private static int drawn(String move) {
        return switch (move) {
            case "THROW" -> 4;
            case "PIN" -> 5;
            case "FAN" -> 6;
            default -> -1;
        };
    }

    /** The tick of its blow the knife (the last of the fan) leaves the hand. */
    private static int release(String move) {
        return switch (move) {
            case "THROW", "PIN" -> 5;
            case "FAN" -> 7;
            default -> -1;
        };
    }

    /** The skills' own bookkeeping for this goblin (mana is not counted for a creature). */
    private final MagicData magicData = new MagicData(true);

    public Goblin(EntityType<? extends Goblin> type, Level level) {
        super(type, level);
        this.xpReward = 6;
        // Every creature gets the spell power attributes (ModAttributes.addToEntities), which would reset a value given
        // in createAttributes: a goblin's knives and dagger hit as a seasoned skirmisher's, not a master's
        AttributeInstance power = getAttribute(ModAttributes.PHYSICAL_SPELL_POWER);
        if (power != null) {
            power.setBaseValue(.6);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 22)
                .add(Attributes.ARMOR, 2)
                .add(Attributes.MOVEMENT_SPEED, .3)
                .add(Attributes.ATTACK_DAMAGE, 2.5)
                .add(Attributes.ATTACK_KNOCKBACK, .2)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        // Villagers and their golems too, while it is hostile
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, 10, false, false, e -> isHostile()));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, 10, true, false, e -> isHostile()));
    }

    @Override
    protected List<MoveDef> baseMoves() {
        return MOVES;
    }

    @Override
    protected int deathTicks() {
        return DEATH_TICKS;
    }

    @Override
    public double preferredGap() {
        return 1.0;
    }

    @Override
    protected boolean idleUnderMoves() {
        return true;
    }

    @Override
    protected boolean blowRunsIntoRecovery() {
        return true;
    }

    @Override
    protected boolean canStart(MoveDef move, LivingEntity target) {
        return !move.id().equals("EVADE") || onGround();
    }

    @Override
    protected boolean turnsDuringBlow(MoveDef move) {
        return !move.id().equals("EVADE");
    }

    /** A blow during a wind-up breaks it off, but not the evade's: it is already getting away. */
    @Override
    protected boolean staggers() {
        MoveDef m = currentMove();
        return m == null || !m.id().equals("EVADE");
    }

    // ---------------------------------------------------------------- by name (the tests and the photos)

    /** The move under way (NONE at rest or while it casts a spell). */
    public Move getMove() {
        MoveDef m = currentMove();
        if (m == null || isCasting()) {
            return Move.NONE;
        }
        try {
            return Move.valueOf(m.id());
        } catch (IllegalArgumentException e) {
            return Move.NONE;
        }
    }

    public boolean startMove(Move move, LivingEntity target) {
        return move != Move.NONE && startMove(move.name(), target);
    }

    /** Ticks before the goblin may use {@code move} again. */
    public int cooldown(Move move) {
        return move == Move.NONE ? 0 : cooldown(move.name());
    }

    // ---------------------------------------------------------------- the knives in hand

    /** Whether one throwing knife is in its left hand: drawn in the wind-up of a throw or a pin, until it leaves. */
    public boolean showsHeldKnife() {
        Move move = getMove();
        return (move == Move.THROW || move == Move.PIN) && inHand(move.name());
    }

    /** Whether the fan of knives is in its left hand: drawn in the fan's wind-up, until the last one leaves. */
    public boolean showsKnifeFan() {
        return getMove() == Move.FAN && inHand("FAN");
    }

    private boolean inHand(String move) {
        Phase phase = getPhase();
        int t = ticksInPhase();
        return phase == Phase.PREPARE && t >= drawn(move) || phase == Phase.EXECUTE && t <= release(move) + 1;
    }

    // ---------------------------------------------------------------- its moves

    @Override
    protected void onStart(MoveDef move, LivingEntity target) {
        SoundEvent cue = switch (move.id()) {
            case "STRIKE", "STABS" -> ModSounds.GOBLIN_SNARL.get();
            case "FLANK" -> ModSounds.GOBLIN_CACKLE.get();
            default -> null;
        };
        if (cue != null) {
            playSound(cue, 1, voicePitch());
        }
    }

    @Override
    protected void onPrepareTick(MoveDef move, int tick, LivingEntity target) {
        if (tick == drawn(move.id())) {
            playSound(ModSounds.GOBLIN_DRAW.get(), .8f, 1.2f + random.nextFloat() * .2f);
        }
    }

    @Nullable
    private static DeferredHolder<AbstractSpell, AbstractSpell> skill(String move) {
        return switch (move) {
            case "STABS" -> ModSpells.DAGGER_STABS;
            case "THROW" -> ModSpells.KNIFE_THROW;
            case "FAN" -> ModSpells.KNIFE_FAN;
            case "PIN" -> ModSpells.KNIFE_PIN;
            case "FLANK" -> ModSpells.DAGGER_FLANK;
            case "EVADE" -> ModSpells.EVADE;
            default -> null;
        };
    }

    /** The first tick of the blow: the skill is cast (the strike lands a few ticks later, in its own time). */
    @Override
    protected void onExecuteStart(MoveDef move, LivingEntity target) {
        if (move.id().equals("FAN")) {
            playSound(ModSounds.GOBLIN_CACKLE.get(), 1, voicePitch());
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

    @Override
    protected void onExecuteTick(MoveDef move, int tick, LivingEntity target, boolean preyThere) {
        if (move.id().equals("STRIKE") && tick == STRIKE_HIT && preyThere && gap(target) <= far(move) + .4) {
            doHurtTarget(target);
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        // A cackle over a kill
        if (hit && target instanceof LivingEntity living && !living.isAlive()) {
            playSound(ModSounds.GOBLIN_CACKLE.get(), 1.2f, voicePitch());
        }
        return hit;
    }

    // ---------------------------------------------------------------- voice

    private float voicePitch() {
        return 1.05f + (random.nextFloat() - random.nextFloat()) * .15f;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.GOBLIN_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.GOBLIN_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.GOBLIN_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(net.minecraft.sounds.SoundEvents.ZOMBIE_STEP, .1f, 1.8f);
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }
}
