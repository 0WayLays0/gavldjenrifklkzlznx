package com.waylays.arcanes.entity.goblin;

import com.waylays.arcanes.registry.ModAttributes;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.registry.ModSpells;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredHolder;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.Map;

/**
 * A goblin: a small, hunched, cunning skirmisher that stabs with a notched dagger and throws knives from its bandolier.
 * Each of its moves goes through a wind-up (it shows what is coming), its blow, and a recovery (an opening), then waits
 * its own cooldown. The blows are the physical skills players use (dagger stabs, knife throw, fan of knives, pinning
 * knife, flank, evade), cast by the goblin itself at the first tick of the blow; the plain strike is its own. A blow
 * landing during a wind-up breaks it off. GoblinFightGoal chooses the moves and moves the goblin between them; this
 * class runs whichever move is under way, server side, every tick, so a move forced on it ({@link #startMove}) plays out
 * the same with or without its will.
 *
 * <p>The client is told the move and its phase (synced) and plays the matching keyframe clip (GoblinModel): one
 * {@link AnimationState} per {@link Clip}, the idle always, the hurt flinch when hit, the fall when it dies (it lies
 * {@link #DEATH_TICKS} ticks before it goes, for the fall to play).
 */
public class Goblin extends Monster {
    public enum Move { NONE, STRIKE, STABS, THROW, FAN, PIN, FLANK, EVADE }

    public enum Phase { NONE, PREPARE, EXECUTE, RECOVER }

    public enum Clip {
        IDLE, PREPARE_STRIKE, ATTACK, PREPARE_STABS, STABS, PREPARE_THROW, THROW, PREPARE_FAN, FAN, PREPARE_PIN, PIN,
        PREPARE_FLANK, FLANK, PREPARE_EVADE, EVADE, HURT, DEATH
    }

    /** How long a dead goblin lies before it goes: its fall lasts 1.5 s. */
    public static final int DEATH_TICKS = 30;
    /** The strike's blow lands on this tick of its execution. */
    static final int STRIKE_HIT = 3;

    /**
     * A move's design: its wind-up, blow and recovery in ticks, how long before it may be used again (counted from its
     * start), the gap to its prey it is meant for (blocks between the two bodies), the skill it casts (none for the plain
     * strike), its two clips, and the tick of its blow on which a knife leaves the hand (-1: none).
     */
    record Spec(int prepare, int execute, int recover, int cooldown, double near, double far,
                @Nullable DeferredHolder<AbstractSpell, AbstractSpell> skill, Clip prepareClip, Clip executeClip, int release) {
        int total() {
            return prepare + execute + recover;
        }
    }

    static Spec spec(Move move) {
        return switch (move) {
            case STRIKE -> new Spec(5, 8, 10, 20, 0, 1.2, null, Clip.PREPARE_STRIKE, Clip.ATTACK, -1);
            case STABS -> new Spec(8, 12, 14, 80, 0, 1.6, ModSpells.DAGGER_STABS, Clip.PREPARE_STABS, Clip.STABS, -1);
            case THROW -> new Spec(12, 10, 10, 70, 3.4, 15.5, ModSpells.KNIFE_THROW, Clip.PREPARE_THROW, Clip.THROW, 5);
            case FAN -> new Spec(16, 12, 16, 160, 2.4, 9.5, ModSpells.KNIFE_FAN, Clip.PREPARE_FAN, Clip.FAN, 7);
            case PIN -> new Spec(14, 10, 6, 220, 3.4, 11.5, ModSpells.KNIFE_PIN, Clip.PREPARE_PIN, Clip.PIN, 5);
            case FLANK -> new Spec(10, 10, 14, 180, 1.4, 4.4, ModSpells.DAGGER_FLANK, Clip.PREPARE_FLANK, Clip.FLANK, -1);
            case EVADE -> new Spec(4, 12, 6, 140, 0, 2.9, ModSpells.EVADE, Clip.PREPARE_EVADE, Clip.EVADE, -1);
            case NONE -> new Spec(0, 0, 0, 0, 0, 0, null, Clip.IDLE, Clip.IDLE, -1);
        };
    }

    /** The tick of its wind-up a throwing knife (or the fan of them) is out of the bandolier and in the hand. */
    private static int drawn(Move move) {
        return switch (move) {
            case THROW -> 4;
            case PIN -> 5;
            case FAN -> 6;
            default -> 0;
        };
    }

    private static final EntityDataAccessor<Byte> MOVE = SynchedEntityData.defineId(Goblin.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> PHASE = SynchedEntityData.defineId(Goblin.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> RUNNING = SynchedEntityData.defineId(Goblin.class, EntityDataSerializers.BOOLEAN);

    private final Map<Clip, AnimationState> states = new EnumMap<>(Clip.class);
    private final int[] cooldowns = new int[Move.values().length];
    /** The skills' own bookkeeping for this goblin (mana is not counted for a creature). */
    private final MagicData magicData = new MagicData(true);
    @Nullable
    private LivingEntity prey;
    /** Ticks since the phase began (server); the tick the client saw it begin (client). */
    private int phaseTicks;
    private int seenPhaseAt;
    private Phase seenPhase = Phase.NONE;
    private boolean fallStarted;

    public Goblin(EntityType<? extends Goblin> type, Level level) {
        super(type, level);
        for (Clip clip : Clip.values()) {
            states.put(clip, new AnimationState());
        }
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
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MOVE, (byte) 0);
        builder.define(PHASE, (byte) 0);
        builder.define(RUNNING, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new GoblinFightGoal(this));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, .8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, Goblin.class).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, false));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
    }

    // ---------------------------------------------------------------- what the client and the tests read

    public AnimationState state(Clip clip) {
        return states.get(clip);
    }

    public Move getMove() {
        Move[] moves = Move.values();
        int i = entityData.get(MOVE);
        return i >= 0 && i < moves.length ? moves[i] : Move.NONE;
    }

    public Phase getPhase() {
        Phase[] phases = Phase.values();
        int i = entityData.get(PHASE);
        return i >= 0 && i < phases.length ? phases[i] : Phase.NONE;
    }

    public int ticksInPhase() {
        return level().isClientSide ? tickCount - seenPhaseAt : phaseTicks;
    }

    public boolean isRunning() {
        return entityData.get(RUNNING);
    }

    void setRunning(boolean running) {
        if (running != isRunning()) {
            entityData.set(RUNNING, running);
        }
    }

    /** Whether one throwing knife is in its left hand: drawn in the wind-up of a throw or a pin, until it leaves. */
    public boolean showsHeldKnife() {
        Move move = getMove();
        return (move == Move.THROW || move == Move.PIN) && inHand(move);
    }

    /** Whether the fan of knives is in its left hand: drawn in the fan's wind-up, until the last one leaves. */
    public boolean showsKnifeFan() {
        return getMove() == Move.FAN && inHand(Move.FAN);
    }

    private boolean inHand(Move move) {
        Phase phase = getPhase();
        int t = ticksInPhase();
        return phase == Phase.PREPARE && t >= drawn(move) || phase == Phase.EXECUTE && t <= spec(move).release() + 1;
    }

    /** Ticks before the goblin may use {@code move} again. */
    public int cooldown(Move move) {
        return cooldowns[move.ordinal()];
    }

    /** The space between its body and {@code other}'s (blocks, 0 when they touch). */
    double gap(Entity other) {
        double dx = other.getX() - getX(), dz = other.getZ() - getZ();
        return Math.max(0, Math.sqrt(dx * dx + dz * dz) - (getBbWidth() + other.getBbWidth()) / 2);
    }

    // ---------------------------------------------------------------- moves (server)

    /** Begins {@code move} at {@code target} now (its wind-up), if it is free to: not in another move, not waiting for it. */
    public boolean startMove(Move move, LivingEntity target) {
        if (level().isClientSide || move == Move.NONE || getMove() != Move.NONE || cooldown(move) > 0 || !isAlive() || target == null
                || !target.isAlive() || move == Move.EVADE && !onGround()) {
            return false;
        }
        Spec spec = spec(move);
        prey = target;
        cooldowns[move.ordinal()] = spec.cooldown();
        entityData.set(MOVE, (byte) move.ordinal());
        setPhase(Phase.PREPARE);
        getNavigation().stop();
        setRunning(false);
        face(target);
        SoundEvent cue = switch (move) {
            case STRIKE, STABS -> ModSounds.GOBLIN_SNARL.get();
            case FLANK -> ModSounds.GOBLIN_CACKLE.get();
            default -> null;
        };
        if (cue != null) {
            playSound(cue, 1, voicePitch());
        }
        return true;
    }

    private void setPhase(Phase phase) {
        entityData.set(PHASE, (byte) phase.ordinal());
        phaseTicks = 0;
        if (phase == Phase.NONE) {
            entityData.set(MOVE, (byte) 0);
            prey = null;
        }
    }

    /** Breaks the move off into its recovery (hit during its wind-up, or its prey gone). */
    private void breakOff() {
        setPhase(Phase.RECOVER);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        for (int i = 0; i < cooldowns.length; i++) {
            if (cooldowns[i] > 0) {
                cooldowns[i]--;
            }
        }
        Move move = getMove();
        if (move == Move.NONE) {
            return;
        }
        Spec spec = spec(move);
        Phase phase = getPhase();
        phaseTicks++;
        LivingEntity target = prey;
        boolean preyThere = target != null && target.isAlive() && !target.isRemoved() && target.level() == level();
        if (phase != Phase.RECOVER) {
            getNavigation().stop();
            if (preyThere && (move != Move.EVADE || phase == Phase.PREPARE)) {
                face(target);
            }
        }
        switch (phase) {
            case PREPARE -> {
                if (!preyThere) {
                    breakOff();
                } else {
                    if (phaseTicks == drawn(move) && spec.release() >= 0) {
                        playSound(ModSounds.GOBLIN_DRAW.get(), .8f, 1.2f + random.nextFloat() * .2f);
                    }
                    if (phaseTicks >= spec.prepare()) {
                        setPhase(Phase.EXECUTE);
                        execute(move, spec, target);
                    }
                }
            }
            case EXECUTE -> {
                if (move == Move.STRIKE && phaseTicks == STRIKE_HIT && preyThere && gap(target) <= spec.far() + .4) {
                    doHurtTarget(target);
                }
                if (phaseTicks >= spec.execute()) {
                    setPhase(Phase.RECOVER);
                }
            }
            case RECOVER -> {
                if (phaseTicks >= spec.recover()) {
                    setPhase(Phase.NONE);
                }
            }
            default -> setPhase(Phase.NONE);
        }
    }

    /** The first tick of the blow: the skill is cast (the strike lands a few ticks later, in its own time). */
    private void execute(Move move, Spec spec, LivingEntity target) {
        if (move == Move.FAN) {
            playSound(ModSounds.GOBLIN_CACKLE.get(), 1, voicePitch());
        }
        if (spec.skill() == null) {
            return;
        }
        AbstractSpell skill = spec.skill().get();
        int level = skillLevel();
        if (skill.checkPreCastConditions(level(), level, this, magicData)) {
            skill.onCast(level(), level, this, CastSource.MOB, magicData);
        }
    }

    private int skillLevel() {
        return level().getDifficulty() == Difficulty.HARD ? 2 : 1;
    }

    /** Turns its body, head and eyes to the middle of {@code target}: the skills throw and stab where it looks. */
    void face(LivingEntity target) {
        Vec3 aim = target.getBoundingBox().getCenter();
        Vec3 d = aim.subtract(getEyePosition());
        float yaw = (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG);
        float pitch = (float) (-Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG);
        setYRot(yaw);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
        setXRot(pitch);
        getLookControl().setLookAt(aim.x, aim.y, aim.z, 90, 90);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && getPhase() == Phase.PREPARE && getMove() != Move.EVADE && isAlive()) {
            breakOff();
        }
        return hurt;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity living && !living.isAlive()) {
            playSound(ModSounds.GOBLIN_CACKLE.get(), 1.2f, voicePitch());
        }
        return hit;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide) {
            setPhase(Phase.NONE);
            setRunning(false);
        }
    }

    /** It lies a while, for its fall to play, then goes in a puff of smoke as every creature does. */
    @Override
    protected void tickDeath() {
        deathTime++;
        if (deathTime >= DEATH_TICKS && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    // ---------------------------------------------------------------- clips (client)

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (level().isClientSide && (MOVE.equals(key) || PHASE.equals(key))) {
            Phase phase = getPhase();
            Move move = getMove();
            Phase before = seenPhase;
            if (phase != seenPhase || MOVE.equals(key)) {
                seenPhaseAt = tickCount;
            }
            seenPhase = phase;
            if (phase == Phase.RECOVER && before != Phase.PREPARE) {
                // The blow's clip ends at rest and holds there: left to finish rather than cut a tick early
                return;
            }
            stopActions();
            if (move != Move.NONE && (phase == Phase.PREPARE || phase == Phase.EXECUTE)) {
                Spec spec = spec(move);
                state(phase == Phase.PREPARE ? spec.prepareClip() : spec.executeClip()).start(tickCount);
            }
        }
    }

    private void stopActions() {
        for (Map.Entry<Clip, AnimationState> e : states.entrySet()) {
            if (e.getKey() != Clip.IDLE && e.getKey() != Clip.HURT && e.getKey() != Clip.DEATH) {
                e.getValue().stop();
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (isDeadOrDying()) {
                if (!fallStarted) {
                    fallStarted = true;
                    states.values().forEach(AnimationState::stop);
                    state(Clip.DEATH).start(tickCount);
                }
            } else {
                state(Clip.IDLE).startIfStopped(tickCount);
            }
        }
    }

    @Override
    public void handleDamageEvent(DamageSource source) {
        super.handleDamageEvent(source);
        if (isAlive()) {
            state(Clip.HURT).start(tickCount);
        }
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

    @Override
    public SoundSource getSoundSource() {
        return SoundSource.HOSTILE;
    }
}
