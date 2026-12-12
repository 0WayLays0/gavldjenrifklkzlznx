package com.waylays.arcanes.entity.ozmek;

import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.SpellUtil;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredHolder;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.Map;

/**
 * Ozmek: a tall, lean, blue-skinned tribal brawler who fights barehanded and moves like an acrobat. It comes from its
 * spawn egg only (it does not spawn in the world). It is at ease until someone strikes it: then it raises its guard and
 * fights back (and those near it of its kind with it), and lowers it again a while after the fight is over. Each of its moves goes through a wind-up, its
 * blow and a recovery, then waits its own cooldown; a blow landing during a wind-up breaks it off. Some blows are the
 * physical skills players use (a flurry of punches, a heavy punch, a back flip that is the evade, a dash); the jab, the
 * pirouette kick (all round it) and the somersault that comes down heel first on its prey are its own. OzmekFightGoal
 * chooses the moves and moves it between them; this class runs whichever move is under way, server side, every tick,
 * so a move forced on it ({@link #startMove}) plays out the same with or without its will.
 *
 * <p>The client is told the move and its phase (synced) and plays the matching keyframe clip (OzmekModel). Its guard
 * (fists up) is the idle clip, which every move starts from and comes back to: the idle is stopped while a move plays.
 */
public class Ozmek extends Monster {
    public enum Move { NONE, JAB, FLURRY, HEAVY, SPIN, FLIP, BACKFLIP, DASH }

    public enum Phase { NONE, PREPARE, EXECUTE, RECOVER }

    public enum Clip {
        IDLE, PREPARE_JAB, JAB, PREPARE_FLURRY, FLURRY, PREPARE_HEAVY, HEAVY, PREPARE_SPIN, SPIN, PREPARE_FLIP, FLIP,
        PREPARE_BACKFLIP, BACKFLIP, PREPARE_DASH, DASH, HURT, DEATH
    }

    /** How long a dead Ozmek lies before it goes: its fall lasts 1.6 s. */
    public static final int DEATH_TICKS = 34;
    /** The jab lands on this tick of its blow; the pirouette's leg sweeps round on this one; the somersault lands on this one. */
    static final int JAB_HIT = 2, SPIN_HIT = 6, FLIP_LAND = 12;
    /** How far round it the pirouette kick reaches (blocks from its middle). */
    static final double SPIN_REACH = 2.8;

    /**
     * A move's design: its wind-up, blow and recovery in ticks, how long before it may be used again (counted from its
     * start), the gap to its prey it is meant for (blocks between the two bodies), the skill it casts (none for its own
     * blows), and its two clips.
     */
    record Spec(int prepare, int execute, int recover, int cooldown, double near, double far,
                @Nullable DeferredHolder<AbstractSpell, AbstractSpell> skill, Clip prepareClip, Clip executeClip) {
        int total() {
            return prepare + execute + recover;
        }
    }

    static Spec spec(Move move) {
        return switch (move) {
            case JAB -> new Spec(3, 6, 6, 12, 0, 1.3, null, Clip.PREPARE_JAB, Clip.JAB);
            case FLURRY -> new Spec(8, 22, 10, 100, 0, 1.6, ModSpells.PUNCH_FLURRY, Clip.PREPARE_FLURRY, Clip.FLURRY);
            case HEAVY -> new Spec(10, 10, 12, 70, 0, 2.0, ModSpells.PUNCH, Clip.PREPARE_HEAVY, Clip.HEAVY);
            case SPIN -> new Spec(6, 12, 10, 60, 0, 2.0, null, Clip.PREPARE_SPIN, Clip.SPIN);
            case FLIP -> new Spec(8, 16, 10, 120, 2.5, 8.0, null, Clip.PREPARE_FLIP, Clip.FLIP);
            case BACKFLIP -> new Spec(3, 12, 4, 100, 0, 2.2, ModSpells.EVADE, Clip.PREPARE_BACKFLIP, Clip.BACKFLIP);
            case DASH -> new Spec(4, 8, 4, 60, 4.5, 10.0, ModSpells.DASH, Clip.PREPARE_DASH, Clip.DASH);
            case NONE -> new Spec(0, 0, 0, 0, 0, 0, null, Clip.IDLE, Clip.IDLE);
        };
    }

    private static final EntityDataAccessor<Byte> MOVE = SynchedEntityData.defineId(Ozmek.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> PHASE = SynchedEntityData.defineId(Ozmek.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> RUNNING = SynchedEntityData.defineId(Ozmek.class, EntityDataSerializers.BOOLEAN);
    /** Whether it is fighting (its guard up), synced. */
    private static final EntityDataAccessor<Boolean> FIGHTING = SynchedEntityData.defineId(Ozmek.class, EntityDataSerializers.BOOLEAN);
    /** How long after its last fight (its prey gone, no blow taken) it lowers its guard. */
    private static final int CALM_AFTER = 160;

    private final Map<Clip, AnimationState> states = new EnumMap<>(Clip.class);
    private final int[] cooldowns = new int[Move.values().length];
    private final MagicData magicData = new MagicData(true);
    @Nullable
    private LivingEntity prey;
    /** Where the somersault comes down (its prey's place when it sprang). */
    @Nullable
    private Vec3 landing;
    private int phaseTicks;
    private int seenPhaseAt;
    private boolean fallStarted;
    /**
     * How it is moving, seen on the client, smoothed (for the model to choose its steps and swing its ponytail, skirt and
     * feathers): ahead (positive) or back, to its left (positive) or right, up or down, and how much in the air; with
     * last tick's values, to draw between ticks.
     */
    private float ahead, aside, rise, air, guard, oAhead, oAside, oRise, oAir, oGuard;

    public Ozmek(EntityType<? extends Ozmek> type, Level level) {
        super(type, level);
        for (Clip clip : Clip.values()) {
            states.put(clip, new AnimationState());
        }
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
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MOVE, (byte) 0);
        builder.define(PHASE, (byte) 0);
        builder.define(RUNNING, false);
        builder.define(FIGHTING, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new OzmekFightGoal(this));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, .8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        // At ease until struck: then it fights whoever struck it, and calls those of its kind near it
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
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

    /** Whether its guard is up (it is fighting, or was a moment ago). */
    public boolean isFighting() {
        return entityData.get(FIGHTING);
    }

    public boolean isRunning() {
        return entityData.get(RUNNING);
    }

    void setRunning(boolean running) {
        if (running != isRunning()) {
            entityData.set(RUNNING, running);
        }
    }

    public int cooldown(Move move) {
        return cooldowns[move.ordinal()];
    }

    double gap(Entity other) {
        double dx = other.getX() - getX(), dz = other.getZ() - getZ();
        return Math.max(0, Math.sqrt(dx * dx + dz * dz) - (getBbWidth() + other.getBbWidth()) / 2);
    }

    // ---------------------------------------------------------------- moves (server)

    /** Begins {@code move} at {@code target} now (its wind-up), if it is free to: not in another move, not waiting for it. */
    public boolean startMove(Move move, LivingEntity target) {
        if (level().isClientSide || move == Move.NONE || getMove() != Move.NONE || cooldown(move) > 0 || !isAlive() || target == null
                || !target.isAlive() || (move == Move.BACKFLIP || move == Move.FLIP) && !onGround()) {
            return false;
        }
        prey = target;
        entityData.set(FIGHTING, true);
        cooldowns[move.ordinal()] = spec(move).cooldown();
        entityData.set(MOVE, (byte) move.ordinal());
        setPhase(Phase.PREPARE);
        getNavigation().stop();
        setRunning(false);
        face(target);
        if (move == Move.FLURRY || move == Move.FLIP) {
            playSound(ModSounds.OZMEK_SHOUT.get(), 1, voicePitch());
        }
        return true;
    }

    private void setPhase(Phase phase) {
        entityData.set(PHASE, (byte) phase.ordinal());
        phaseTicks = 0;
        if (phase == Phase.NONE) {
            entityData.set(MOVE, (byte) 0);
            prey = null;
            landing = null;
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity foe = getTarget();
        boolean fighting = foe != null && foe.isAlive() || getMove() != Move.NONE
                || getLastHurtByMob() != null && tickCount - getLastHurtByMobTimestamp() < CALM_AFTER;
        if (fighting != isFighting()) {
            entityData.set(FIGHTING, fighting);
        }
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
            boolean turning = move != Move.BACKFLIP && move != Move.SPIN || phase == Phase.PREPARE;
            if (preyThere && turning) {
                face(target);
            }
        }
        switch (phase) {
            case PREPARE -> {
                if (!preyThere) {
                    setPhase(Phase.RECOVER);
                } else if (phaseTicks >= spec.prepare()) {
                    setPhase(Phase.EXECUTE);
                    execute(move, spec, target);
                }
            }
            case EXECUTE -> {
                blow(move, spec, target, preyThere);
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

    /** The first tick of the blow: a skill is cast, the somersault springs. */
    private void execute(Move move, Spec spec, LivingEntity target) {
        playSound(ModSounds.OZMEK_WHOOSH.get(), .9f, 1);
        if (move == Move.FLIP) {
            // Toward where its prey stands now, high enough to turn over once on the way
            landing = target.position();
            setDeltaMovement(flipVelocity(1));
            hasImpulse = true;
            return;
        }
        if (spec.skill() == null) {
            return;
        }
        AbstractSpell skill = spec.skill().get();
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
    private void blow(Move move, Spec spec, LivingEntity target, boolean preyThere) {
        switch (move) {
            case JAB -> {
                if (phaseTicks == JAB_HIT && preyThere && gap(target) <= spec.far() + .4) {
                    doHurtTarget(target);
                }
            }
            case SPIN -> {
                if (phaseTicks == 2) {
                    setDeltaMovement(getDeltaMovement().add(0, .32, 0));
                    hasImpulse = true;
                }
                if (phaseTicks == SPIN_HIT) {
                    spinKick();
                }
            }
            case FLIP -> {
                if (phaseTicks < FLIP_LAND) {
                    setDeltaMovement(flipVelocity(phaseTicks + 1));
                    hasImpulse = true;
                    fallDistance = 0;
                } else if (phaseTicks == FLIP_LAND) {
                    heelDrop(target, preyThere);
                }
            }
            default -> {}
        }
    }

    /** The pirouette's sweeping leg: everyone round it within reach is struck and thrown back. */
    private void spinKick() {
        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.2f;
        for (LivingEntity e : SpellUtil.enemiesAround(level(), position().add(0, 1, 0), SPIN_REACH, this, x -> true)) {
            if (e.hurt(damageSources().mobAttack(this), damage)) {
                Vec3 away = e.position().subtract(position()).multiply(1, 0, 1);
                away = away.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : away.normalize();
                e.push(away.x * .8, .25, away.z * .8);
                e.hurtMarked = true;
            }
        }
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1, .9f);
    }

    /** Coming down heel first: its prey (and whoever stands by it) struck hard, a burst of dust. */
    private void heelDrop(LivingEntity target, boolean preyThere) {
        setDeltaMovement(getDeltaMovement().multiply(.2, 1, .2));
        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.8f;
        for (LivingEntity e : SpellUtil.enemiesAround(level(), position().add(0, .5, 0), 2.4, this, x -> true)) {
            if (e.hurt(damageSources().mobAttack(this), e == target ? damage : damage * .5f)) {
                e.push(0, .35, 0);
                e.hurtMarked = true;
            }
        }
        SpellUtil.particles(level(), ParticleTypes.CLOUD, getX(), getY() + .1, getZ(), 14, .8, .05, .8, .02);
        playSound(SoundEvents.PLAYER_ATTACK_STRONG, 1.1f, .8f);
    }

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
        if (hurt && !level().isClientSide && getPhase() == Phase.PREPARE && getMove() != Move.BACKFLIP && isAlive()) {
            setPhase(Phase.RECOVER);
        }
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide) {
            setPhase(Phase.NONE);
            setRunning(false);
        }
    }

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
            seenPhaseAt = tickCount;
            Phase phase = getPhase();
            Move move = getMove();
            for (Map.Entry<Clip, AnimationState> e : states.entrySet()) {
                if (e.getKey() != Clip.HURT && e.getKey() != Clip.DEATH) {
                    e.getValue().stop();
                }
            }
            if (move != Move.NONE && (phase == Phase.PREPARE || phase == Phase.EXECUTE)) {
                Spec spec = spec(move);
                state(phase == Phase.PREPARE ? spec.prepareClip() : spec.executeClip()).start(tickCount);
            } else if (isAlive()) {
                // Each blow ends on the guard, which the idle starts from
                state(Clip.IDLE).start(tickCount);
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            trackMotion();
            if (isDeadOrDying()) {
                if (!fallStarted) {
                    fallStarted = true;
                    states.values().forEach(AnimationState::stop);
                    state(Clip.DEATH).start(tickCount);
                }
            } else if (getMove() == Move.NONE || getPhase() == Phase.RECOVER || getPhase() == Phase.NONE) {
                state(Clip.IDLE).startIfStopped(tickCount);
            }
        }
    }

    private void trackMotion() {
        oAhead = ahead;
        oAside = aside;
        oRise = rise;
        oAir = air;
        oGuard = guard;
        // The guard goes up quickly when struck, and comes down slowly
        guard += ((isFighting() ? 1 : 0) - guard) * (isFighting() ? .3f : .08f);
        double dx = getX() - xo, dy = getY() - yo, dz = getZ() - zo;
        float yaw = yBodyRot * Mth.DEG_TO_RAD;
        // Facing (-sin, cos); its left (cos, sin)
        float forward = (float) (-Mth.sin(yaw) * dx + Mth.cos(yaw) * dz);
        float left = (float) (Mth.cos(yaw) * dx + Mth.sin(yaw) * dz);
        ahead += (forward * 4 - ahead) * .3f;
        aside += (left * 4 - aside) * .3f;
        rise += ((float) dy * 4 - rise) * .3f;
        air += ((!onGround() && getMove() == Move.NONE ? 1 : 0) - air) * .25f;
    }

    /** Smoothed motion ahead (per tick, times 4), between the last two ticks. */
    public float ahead(float partial) {
        return Mth.lerp(partial, oAhead, ahead);
    }

    /** Smoothed motion to its left (per tick, times 4). */
    public float aside(float partial) {
        return Mth.lerp(partial, oAside, aside);
    }

    /** Smoothed motion up (per tick, times 4). */
    public float rise(float partial) {
        return Mth.lerp(partial, oRise, rise);
    }

    /** How far its guard is up (0 at ease, 1 on guard). */
    public float guard(float partial) {
        return Mth.lerp(partial, oGuard, guard);
    }

    /** How much it is in the air, not in a move (0 to 1). */
    public float inAir(float partial) {
        return Mth.lerp(partial, oAir, air);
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

    @Override
    public SoundSource getSoundSource() {
        return SoundSource.HOSTILE;
    }
}
