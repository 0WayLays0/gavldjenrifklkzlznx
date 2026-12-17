package com.waylays.arcanes.entity.creature;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The base of the addon's own fighting creatures, and what a game master can change about them with /creature (see
 * {@link CreatureProfile}). A creature has its moves ({@link MoveDef}): each goes through a wind-up (it shows what is
 * coming), its blow and a recovery, then waits its cooldown; a blow landing during a wind-up breaks it off. The
 * subclass says what each blow does ({@link #onExecuteStart}, {@link #onExecuteTick}); this class runs them, server
 * side, every tick, so a move forced on it ({@link #startMove}) plays out the same with or without its will.
 *
 * <p>Through its profile it may also cast spells (Iron's, any of them, each with what it is for: to attack, to defend
 * itself when struck, to move, to heal or shield; see CreatureFightGoal), dodge blows, leave effects with its blows,
 * always carry effects, hold and wear items, drop more or other loot, attack on sight or only fight back or never
 * fight, and fight as a plain mob with what it holds instead of its own moves.
 *
 * <p>The client is told the move, its phase and how long the phase lasts (synced), and plays the matching keyframe
 * clip: "PREPARE_" + the move's id during the wind-up, the move's id during the blow ("CAST" while it casts a spell),
 * "DODGE" when it dodges, "HURT", "DEATH". Its guard is up while it fights (synced), and how it moves (ahead, aside, up,
 * in the air) is tracked for the model to choose its steps.
 */
public abstract class CreatureMob extends Monster {
    public enum Phase { NONE, PREPARE, EXECUTE, RECOVER }

    /** What a move is for, which tells the AI when to use it. */
    public enum Role { MELEE, AREA, RANGED, CLOSER, ESCAPE, SUPPORT }

    /**
     * A move's design: its id (its clips are "PREPARE_" + id and id), its wind-up, blow and recovery in ticks, how long
     * before it may be used again (from its start), the gap to its prey it is meant for (blocks between the bodies),
     * how often it is picked against the others that fit, and what it is for.
     */
    public record MoveDef(String id, int prepare, int execute, int recover, int cooldown, double near, double far, int weight, Role role) {}

    /** The synced move number of a spell being cast (moves are 1 to n, 0 is none). */
    static final byte CASTING = 100;
    /** Entity event: it dodged (the client plays its dodge). */
    static final byte DODGE_EVENT = 110;
    public static final Map<String, Holder<Attribute>> ATTRIBUTES = attributes();

    private static Map<String, Holder<Attribute>> attributes() {
        Map<String, Holder<Attribute>> m = new LinkedHashMap<>();
        m.put("health", Attributes.MAX_HEALTH);
        m.put("armor", Attributes.ARMOR);
        m.put("toughness", Attributes.ARMOR_TOUGHNESS);
        m.put("speed", Attributes.MOVEMENT_SPEED);
        m.put("damage", Attributes.ATTACK_DAMAGE);
        m.put("knockback", Attributes.ATTACK_KNOCKBACK);
        m.put("knockback_resistance", Attributes.KNOCKBACK_RESISTANCE);
        m.put("follow_range", Attributes.FOLLOW_RANGE);
        m.put("scale", Attributes.SCALE);
        return m;
    }

    private static final EntityDataAccessor<Byte> MOVE = SynchedEntityData.defineId(CreatureMob.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> PHASE = SynchedEntityData.defineId(CreatureMob.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> PHASE_LENGTH = SynchedEntityData.defineId(CreatureMob.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> RUNNING = SynchedEntityData.defineId(CreatureMob.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> FIGHTING = SynchedEntityData.defineId(CreatureMob.class, EntityDataSerializers.BOOLEAN);

    private final Map<String, AnimationState> states = new HashMap<>();
    private final Map<String, Integer> cooldowns = new HashMap<>();
    private final Map<String, Integer> spellCooldowns = new HashMap<>();
    private final MagicData magicData = new MagicData(true);
    @Nullable
    private List<MoveDef> moves;
    @Nullable
    private LivingEntity prey;
    private int phaseTicks;
    private int dodgeCooldown;
    // The spell being cast
    @Nullable
    private CreatureProfile.SpellEntry casting;
    @Nullable
    private AbstractSpell castSpell;
    // The profile applied, and what it changed
    private CreatureProfile profile = new CreatureProfile();
    private int appliedVersion = -1;
    private final Set<EquipmentSlot> equippedByProfile = new HashSet<>();
    private boolean namedByProfile;
    // Client: the clip playing for the phase, when the phase began, the motion seen, the guard, a forced preview clip
    private int seenPhaseAt;
    private Phase seenPhase = Phase.NONE;
    private boolean fallStarted;
    private float ahead, aside, rise, air, guard, oAhead, oAside, oRise, oAir, oGuard;
    @Nullable
    private String previewClip;

    protected CreatureMob(EntityType<? extends CreatureMob> type, Level level) {
        super(type, level);
    }

    // ---------------------------------------------------------------- what a creature says about itself

    /** Its moves, in a fixed order (the order is synced by number). */
    protected abstract List<MoveDef> baseMoves();

    /** Its chance to dodge a blow by design (0 to 1). */
    protected double baseDodge() {
        return 0;
    }

    /** Whether it attacks players on sight by design (else it only fights back). */
    protected boolean hostileByDesign() {
        return true;
    }

    /** How long a dead one lies before it goes (its fall's length). */
    protected int deathTicks() {
        return 20;
    }

    /** A move begins (its wind-up). */
    protected void onStart(MoveDef move, LivingEntity target) {}

    /** Each tick of a wind-up (1 is the tick after it began). */
    protected void onPrepareTick(MoveDef move, int tick, LivingEntity target) {}

    /** Whether its idle keeps playing under its moves (its moves' clips were made to lie over it). */
    protected boolean idleUnderMoves() {
        return false;
    }

    /** Whether the clip of a blow plays on into the recovery (its clips end at rest during the recovery). */
    protected boolean blowRunsIntoRecovery() {
        return false;
    }

    public final boolean keepsIdle() {
        return idleUnderMoves();
    }

    /** The first tick of a blow. */
    protected void onExecuteStart(MoveDef move, LivingEntity target) {}

    /** Each tick of a blow (1 is the tick after its first). */
    protected void onExecuteTick(MoveDef move, int tick, LivingEntity target, boolean targetThere) {}

    /** Whether it may begin this move now (on the ground for a leap, and so on). */
    protected boolean canStart(MoveDef move, LivingEntity target) {
        return true;
    }

    /** Whether it keeps turning to its prey during this move's blow (not during a spin, a leap away...). */
    protected boolean turnsDuringBlow(MoveDef move) {
        return true;
    }

    /** It dodged a blow: how it gets out of the way (a sidestep, a blink...), server side. */
    protected void onDodge(DamageSource source) {}

    /** Whether a blow landing during its wind-up breaks the move off (a heavy armoured one shrugs it off). */
    protected boolean staggers() {
        return true;
    }

    /** The gap it likes to keep from its prey between moves. */
    public double preferredGap() {
        return 1.5;
    }

    // ---------------------------------------------------------------- moves

    public final List<MoveDef> moves() {
        if (moves == null) {
            moves = List.copyOf(baseMoves());
        }
        return moves;
    }

    @Nullable
    public final MoveDef move(String id) {
        for (MoveDef m : moves()) {
            if (m.id().equals(id)) {
                return m;
            }
        }
        return null;
    }

    private CreatureProfile.MoveTune tune(MoveDef m) {
        CreatureProfile.MoveTune t = profile().moves.get(m.id());
        return t == null ? new CreatureProfile.MoveTune(null, 0, 0, 0, 0, 0, 0) : t;
    }

    public boolean enabled(MoveDef m) {
        Boolean on = tune(m).enabled();
        return profile().mode == CreatureProfile.Mode.MOVES && (on == null || on);
    }

    public int prepare(MoveDef m) {
        int v = tune(m).prepare();
        return v > 0 ? v : m.prepare();
    }

    public int recover(MoveDef m) {
        int v = tune(m).recover();
        return v > 0 ? v : m.recover();
    }

    public int cooldownOf(MoveDef m) {
        int v = tune(m).cooldown();
        return v > 0 ? v : m.cooldown();
    }

    public double near(MoveDef m) {
        double v = tune(m).near();
        return v > 0 ? v : m.near();
    }

    public double far(MoveDef m) {
        double v = tune(m).far();
        return v > 0 ? v : m.far();
    }

    public int weight(MoveDef m) {
        int v = tune(m).weight();
        return v > 0 ? v : m.weight();
    }

    /** Ticks before it may use the move again. */
    public int cooldown(String id) {
        return cooldowns.getOrDefault(id, 0);
    }

    /** The move under way, or null. */
    @Nullable
    public MoveDef currentMove() {
        int i = entityData.get(MOVE);
        return i >= 1 && i <= moves().size() ? moves().get(i - 1) : null;
    }

    public boolean isCasting() {
        return entityData.get(MOVE) == CASTING;
    }

    /** Whether it is busy (a move or a spell). */
    public boolean busy() {
        return entityData.get(MOVE) != 0;
    }

    public Phase getPhase() {
        Phase[] phases = Phase.values();
        int i = entityData.get(PHASE);
        return i >= 0 && i < phases.length ? phases[i] : Phase.NONE;
    }

    public int phaseLength() {
        return entityData.get(PHASE_LENGTH);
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

    public boolean isFighting() {
        return entityData.get(FIGHTING);
    }

    /** The space between its body and {@code other}'s (blocks, 0 when they touch). */
    public double gap(Entity other) {
        double dx = other.getX() - getX(), dz = other.getZ() - getZ();
        return Math.max(0, Math.sqrt(dx * dx + dz * dz) - (getBbWidth() + other.getBbWidth()) / 2);
    }

    /** Begins the move {@code id} at {@code target} now (its wind-up), if it is free to. */
    public boolean startMove(String id, LivingEntity target) {
        MoveDef m = move(id);
        if (level().isClientSide || m == null || busy() || cooldown(id) > 0 || !isAlive() || target == null || !target.isAlive()
                || !enabled(m) || !canStart(m, target)) {
            return false;
        }
        prey = target;
        cooldowns.put(id, cooldownOf(m));
        entityData.set(MOVE, (byte) (moves().indexOf(m) + 1));
        entityData.set(FIGHTING, true);
        setPhase(Phase.PREPARE, prepare(m));
        getNavigation().stop();
        setRunning(false);
        face(target);
        onStart(m, target);
        return true;
    }

    private void setPhase(Phase phase, int length) {
        entityData.set(PHASE_LENGTH, Math.max(1, length));
        entityData.set(PHASE, (byte) phase.ordinal());
        phaseTicks = 0;
        if (phase == Phase.NONE) {
            entityData.set(MOVE, (byte) 0);
            prey = null;
            casting = null;
            castSpell = null;
        }
    }

    /** Breaks off the move or the spell under way, into its recovery. */
    protected void breakOff() {
        MoveDef m = currentMove();
        setPhase(Phase.RECOVER, m != null ? recover(m) : 10);
    }

    // ---------------------------------------------------------------- spells

    /** Ticks before it may cast this spell again. */
    public int spellCooldown(String id) {
        return spellCooldowns.getOrDefault(id, 0);
    }

    /** Begins casting a spell of its profile at {@code target} (or at itself, for a spell to heal or shield). */
    public boolean startCast(CreatureProfile.SpellEntry entry, LivingEntity target) {
        ResourceLocation id = ResourceLocation.tryParse(entry.id());
        AbstractSpell spell = id == null ? null : SpellRegistry.getSpell(id);
        if (level().isClientSide || busy() || spell == null || spell == SpellRegistry.none() || spellCooldown(entry.id()) > 0 || !isAlive()) {
            return false;
        }
        casting = entry;
        castSpell = spell;
        prey = target;
        spellCooldowns.put(entry.id(), Math.max(20, entry.cooldown()));
        entityData.set(MOVE, CASTING);
        entityData.set(FIGHTING, true);
        int windUp = spell.getCastType() == CastType.CONTINUOUS ? 10 : Mth.clamp(spell.getCastTime(entry.level()), 10, 80);
        setPhase(Phase.PREPARE, windUp);
        getNavigation().stop();
        setRunning(false);
        if (target != null) {
            face(target);
        }
        return true;
    }

    private void cast() {
        AbstractSpell spell = castSpell;
        CreatureProfile.SpellEntry entry = casting;
        if (spell == null || entry == null) {
            return;
        }
        try {
            if (spell.checkPreCastConditions(level(), entry.level(), this, magicData)) {
                spell.onCast(level(), entry.level(), this, CastSource.MOB, magicData);
            }
        } catch (RuntimeException e) {
            // A spell made for players that does not take a creature: not cast again
            spellCooldowns.put(entry.id(), 20 * 60);
        }
    }

    // ---------------------------------------------------------------- the server's tick

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        CreatureProfile p = profile();
        if (dodgeCooldown > 0) {
            dodgeCooldown--;
        }
        cooldowns.replaceAll((k, v) -> Math.max(0, v - 1));
        spellCooldowns.replaceAll((k, v) -> Math.max(0, v - 1));
        if (tickCount % 40 == 0) {
            for (CreatureProfile.EffectEntry e : p.permanent) {
                effect(e.id()).ifPresent(h -> addEffect(new MobEffectInstance(h, 120, e.amplifier(), true, false)));
            }
        }
        if (!isHostile() && p.hostility == CreatureProfile.Hostility.PASSIVE && getTarget() != null) {
            setTarget(null);
        }
        LivingEntity foe = getTarget();
        boolean fighting = foe != null && foe.isAlive() || busy() || getLastHurtByMob() != null && tickCount - getLastHurtByMobTimestamp() < 160;
        if (fighting != isFighting()) {
            entityData.set(FIGHTING, fighting);
        }
        if (!busy()) {
            return;
        }
        Phase phase = getPhase();
        phaseTicks++;
        LivingEntity target = prey;
        boolean there = target != null && target.isAlive() && !target.isRemoved() && target.level() == level();
        MoveDef m = currentMove();
        boolean spell = isCasting();
        if (phase != Phase.RECOVER) {
            getNavigation().stop();
            if (there && (phase == Phase.PREPARE || spell || m != null && turnsDuringBlow(m))) {
                face(target);
            }
        }
        switch (phase) {
            case PREPARE -> {
                if (!there && !spell) {
                    breakOff();
                    return;
                }
                if (m != null && !spell) {
                    onPrepareTick(m, phaseTicks, target);
                }
                if (phaseTicks >= phaseLength()) {
                    if (spell) {
                        int length = castSpell != null && castSpell.getCastType() == CastType.CONTINUOUS
                                ? Mth.clamp(castSpell.getCastTime(casting.level()), 10, 100) : 4;
                        setPhase(Phase.EXECUTE, length);
                        cast();
                    } else if (m != null) {
                        setPhase(Phase.EXECUTE, m.execute());
                        onExecuteStart(m, target);
                    }
                }
            }
            case EXECUTE -> {
                if (spell) {
                    // A spell cast for a while strikes again every half second
                    if (castSpell != null && castSpell.getCastType() == CastType.CONTINUOUS && phaseTicks % 10 == 0) {
                        cast();
                    }
                } else if (m != null) {
                    onExecuteTick(m, phaseTicks, target, there);
                }
                if (phaseTicks >= phaseLength()) {
                    setPhase(Phase.RECOVER, spell ? 10 : m != null ? recover(m) : 10);
                }
            }
            case RECOVER -> {
                if (phaseTicks >= phaseLength()) {
                    setPhase(Phase.NONE, 1);
                }
            }
            default -> setPhase(Phase.NONE, 1);
        }
    }

    /** Turns its body, head and eyes to the middle of {@code target}: blows and spells go where it looks. */
    public void face(LivingEntity target) {
        Vec3 aim = target.getBoundingBox().getCenter();
        Vec3 d = aim.subtract(getEyePosition());
        if (d.lengthSqr() < 1.0E-6) {
            return;
        }
        float yaw = (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG);
        float pitch = (float) (-Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG);
        setYRot(yaw);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
        setXRot(pitch);
        getLookControl().setLookAt(aim.x, aim.y, aim.z, 90, 90);
    }

    // ---------------------------------------------------------------- blows, dodges, effects

    /**
     * One of its blows landing on {@code target} for {@code damage}, thrown {@code push} blocks back: what all its
     * moves use, so the effects its profile gives its blows go with them. Returns whether it struck.
     */
    public boolean strike(LivingEntity target, float damage, double push) {
        if (target == this || !target.isAlive() || com.waylays.arcanes.spells.SpellUtil.isAlly(this, target)) {
            return false;
        }
        boolean hit = target.hurt(damageSources().mobAttack(this), damage);
        if (hit) {
            if (push > 0) {
                Vec3 away = target.position().subtract(position()).multiply(1, 0, 1);
                away = away.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, getYRot()) : away.normalize();
                target.push(away.x * push, .2 + push * .2, away.z * push);
                target.hurtMarked = true;
            }
            afterBlow(target);
        }
        return hit;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity living) {
            afterBlow(living);
        }
        return hit;
    }

    private void afterBlow(LivingEntity target) {
        for (CreatureProfile.EffectEntry e : profile().onHit) {
            if (random.nextDouble() < e.chance()) {
                effect(e.id()).ifPresent(h -> target.addEffect(new MobEffectInstance(h, e.seconds() * 20, e.amplifier(), false, false, true), this));
            }
        }
    }

    private static java.util.Optional<Holder<MobEffect>> effect(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        return rl == null ? java.util.Optional.empty() : BuiltInRegistries.MOB_EFFECT.getHolder(rl).map(h -> (Holder<MobEffect>) h);
    }

    /** Its own chance to dodge, by design (whatever its profile says). */
    public final double ownDodge() {
        return baseDodge();
    }

    /** Its chance to dodge now (its profile's, else its own). */
    public double dodgeChance() {
        double d = profile().dodge;
        return d >= 0 ? d : baseDodge();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && isAlive() && dodgeCooldown == 0 && amount > 0 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && getPhase() != Phase.EXECUTE && random.nextDouble() < dodgeChance()) {
            dodgeCooldown = 16;
            entityData.set(FIGHTING, true);
            if (source.getEntity() instanceof LivingEntity attacker && attacker != this && getTarget() == null
                    && profile().hostility != CreatureProfile.Hostility.PASSIVE) {
                setTarget(attacker);
            }
            onDodge(source);
            level().broadcastEntityEvent(this, DODGE_EVENT);
            return false;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && getPhase() == Phase.PREPARE && isAlive() && staggers()) {
            breakOff();
        }
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide) {
            setPhase(Phase.NONE, 1);
            setRunning(false);
        }
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (deathTime >= deathTicks() && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    // ---------------------------------------------------------------- the profile

    /** Its profile, applied again whenever a game master changed one. */
    public CreatureProfile profile() {
        if (appliedVersion != CreatureProfiles.version()) {
            appliedVersion = CreatureProfiles.version();
            profile = CreatureProfiles.get(getType());
            if (!level().isClientSide) {
                applyProfile();
            }
        }
        return profile;
    }

    /** Whether it attacks players on sight now. */
    public boolean isHostile() {
        return switch (profile().hostility) {
            case HOSTILE -> true;
            case NEUTRAL, PASSIVE -> false;
            case DEFAULT -> hostileByDesign();
        };
    }

    public boolean plain() {
        return profile().mode == CreatureProfile.Mode.PLAIN;
    }

    private void applyProfile() {
        CreatureProfile p = profile;
        @SuppressWarnings("unchecked")
        EntityType<? extends LivingEntity> type = (EntityType<? extends LivingEntity>) getType();
        for (Map.Entry<String, Holder<Attribute>> e : ATTRIBUTES.entrySet()) {
            AttributeInstance a = getAttribute(e.getValue());
            if (a == null) {
                continue;
            }
            double own = DefaultAttributes.hasSupplier(type) && DefaultAttributes.getSupplier(type).hasAttribute(e.getValue())
                    ? DefaultAttributes.getSupplier(type).getBaseValue(e.getValue()) : a.getBaseValue();
            a.setBaseValue(p.stats.getOrDefault(e.getKey(), own));
        }
        if (getHealth() > getMaxHealth()) {
            setHealth(getMaxHealth());
        }
        // What it holds and wears: the profile's, its slots left as they were when it gives none
        Set<EquipmentSlot> now = new HashSet<>();
        for (Map.Entry<String, CreatureProfile.ItemEntry> e : p.equipment.entrySet()) {
            EquipmentSlot slot = EquipmentSlot.byName(e.getKey());
            ResourceLocation rl = ResourceLocation.tryParse(e.getValue().id());
            Item item = rl == null ? null : BuiltInRegistries.ITEM.getOptional(rl).orElse(null);
            if (item != null) {
                setItemSlot(slot, new ItemStack(item, e.getValue().count()));
                setDropChance(slot, (float) e.getValue().dropChance());
                now.add(slot);
            }
        }
        for (EquipmentSlot slot : equippedByProfile) {
            if (!now.contains(slot)) {
                setItemSlot(slot, ItemStack.EMPTY);
            }
        }
        equippedByProfile.clear();
        equippedByProfile.addAll(now);
        if (!p.name.isEmpty()) {
            setCustomName(Component.literal(p.name));
            namedByProfile = true;
        } else if (namedByProfile) {
            setCustomName(null);
            namedByProfile = false;
        }
        if (plain() && busy()) {
            setPhase(Phase.NONE, 1);
        }
    }

    @Override
    protected void dropFromLootTable(DamageSource source, boolean recentlyHit) {
        if (!profile().replaceLoot) {
            super.dropFromLootTable(source, recentlyHit);
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        for (CreatureProfile.DropEntry d : profile().drops) {
            ResourceLocation rl = ResourceLocation.tryParse(d.id());
            Item item = rl == null ? null : BuiltInRegistries.ITEM.getOptional(rl).orElse(null);
            if (item != null && random.nextDouble() < d.chance()) {
                int count = d.min() + random.nextInt(d.max() - d.min() + 1);
                if (count > 0) {
                    spawnAtLocation(new ItemStack(item, count));
                }
            }
        }
    }

    // ---------------------------------------------------------------- goals

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MOVE, (byte) 0);
        builder.define(PHASE, (byte) 0);
        builder.define(PHASE_LENGTH, 1);
        builder.define(RUNNING, false);
        builder.define(FIGHTING, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new CreatureFightGoal(this));
        // Fighting as a plain mob: straight at its prey, striking with what it holds
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.15, true) {
            @Override
            public boolean canUse() {
                return plain() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return plain() && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, .8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() {
                return profile().hostility != CreatureProfile.Hostility.PASSIVE && super.canUse();
            }
        }.setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, e -> isHostile()));
    }

    // ---------------------------------------------------------------- the client

    /** The clip state of {@code clip} (created the first time it is asked for). */
    public AnimationState state(String clip) {
        return states.computeIfAbsent(clip, k -> new AnimationState());
    }

    /** Every clip state started so far, by name. */
    public Map<String, AnimationState> states() {
        return states;
    }

    /** The clip a phase plays: "PREPARE_" + the move's id, the move's id, or "CAST". */
    @Nullable
    public String phaseClip() {
        Phase phase = getPhase();
        if (isCasting()) {
            return phase == Phase.PREPARE || phase == Phase.EXECUTE ? "CAST" : null;
        }
        MoveDef m = currentMove();
        if (m == null) {
            return null;
        }
        return switch (phase) {
            case PREPARE -> "PREPARE_" + m.id();
            case EXECUTE -> m.id();
            default -> null;
        };
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (level().isClientSide && (MOVE.equals(key) || PHASE.equals(key))) {
            Phase phase = getPhase();
            Phase before = seenPhase;
            if (phase != before || MOVE.equals(key)) {
                seenPhaseAt = tickCount;
            }
            seenPhase = phase;
            if (phase == Phase.RECOVER && before == Phase.EXECUTE && blowRunsIntoRecovery()) {
                // The blow's clip plays on, back to rest
                return;
            }
            for (Map.Entry<String, AnimationState> e : states.entrySet()) {
                String k = e.getKey();
                if (!k.equals("HURT") && !k.equals("DEATH") && !k.equals("DODGE") && !(k.equals("IDLE") && keepsIdle())) {
                    e.getValue().stop();
                }
            }
            String clip = phaseClip();
            if (clip != null) {
                state(clip).start(tickCount);
            } else if (isAlive() && !keepsIdle()) {
                state("IDLE").start(tickCount);
            }
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == DODGE_EVENT) {
            state("DODGE").start(tickCount);
            return;
        }
        super.handleEntityEvent(id);
    }

    @Override
    public void handleDamageEvent(DamageSource source) {
        super.handleDamageEvent(source);
        if (isAlive()) {
            state("HURT").start(tickCount);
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
                    state("DEATH").start(tickCount);
                }
            } else if (keepsIdle() || !busy() || getPhase() == Phase.RECOVER) {
                state("IDLE").startIfStopped(tickCount);
            }
        } else {
            profile();
        }
    }

    private void trackMotion() {
        oAhead = ahead;
        oAside = aside;
        oRise = rise;
        oAir = air;
        oGuard = guard;
        guard += ((isFighting() ? 1 : 0) - guard) * (isFighting() ? .3f : .08f);
        double dx = getX() - xo, dy = getY() - yo, dz = getZ() - zo;
        float yaw = yBodyRot * Mth.DEG_TO_RAD;
        float forward = (float) (-Mth.sin(yaw) * dx + Mth.cos(yaw) * dz);
        float left = (float) (Mth.cos(yaw) * dx + Mth.sin(yaw) * dz);
        ahead += (forward * 4 - ahead) * .3f;
        aside += (left * 4 - aside) * .3f;
        rise += ((float) dy * 4 - rise) * .3f;
        air += ((!onGround() && !busy() ? 1 : 0) - air) * .25f;
    }

    public float ahead(float partial) {
        return Mth.lerp(partial, oAhead, ahead);
    }

    public float aside(float partial) {
        return Mth.lerp(partial, oAside, aside);
    }

    public float rise(float partial) {
        return Mth.lerp(partial, oRise, rise);
    }

    public float inAir(float partial) {
        return Mth.lerp(partial, oAir, air);
    }

    public float guard(float partial) {
        return Mth.lerp(partial, oGuard, guard);
    }

    /** The clip the /creature viewer plays on this (a copy never added to the world), or null. */
    @Nullable
    public String previewClip() {
        return previewClip;
    }

    public void setPreviewClip(@Nullable String clip) {
        this.previewClip = clip;
    }
}
