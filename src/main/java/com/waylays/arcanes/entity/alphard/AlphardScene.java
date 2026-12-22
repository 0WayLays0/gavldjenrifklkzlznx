package com.waylays.arcanes.entity.alphard;

import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.spells.SpellUtil;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Alphard at work: flesh that grows, bone that bursts out, the world twisting where Hydra touches it. Each spell is a
 * kind of this scene (its renderer draws the kind; it does the kind's work as it ticks).
 * <ul>
 * <li>{@link Kind#SPINE}: a bone spine bursting up from the ground under a foe (Twisted Spine, crouching);
 * {@link Kind#SPEAR}: the same spine thrown as an organic lance, through what it meets (standing).</li>
 * <li>{@link Kind#FLESH}: a mass of flesh wrapping a foe (Malleable Flesh), which a player can tear free of.</li>
 * <li>{@link Kind#FIELD}: ground turned to living flesh (Carnivorous Ground): growths seize who crosses it.</li>
 * <li>{@link Kind#MAW}: a maw opened in a wall, joined to another on its other side (Reinterpretation): who steps
 * into one comes out of the other.</li>
 * <li>{@link Kind#SHELL}: a cocoon of flesh round a foe (Forced Mutation), which leaves them mutated.</li>
 * <li>{@link Kind#CARAPACE}: plates, bone and growths over Hydra (Aberrant Carapace): blows taken in part, spines shot.</li>
 * <li>{@link Kind#GARDEN}: a dome of roots and flesh (Garden of Aberrations): no foe leaves it until its three hearts
 * are broken; tentacles strike inside.</li>
 * <li>{@link Kind#BLOOM}: a great growth swelling, then hatching an aberrant beast (Monstrous Bloom).</li>
 * <li>{@link Kind#WORLD}: an open stretch of the world turned living (Incoherent World), worse at each level; each blow
 * taken by Hydra shortens it.</li>
 * <li>{@link Kind#BURST}: a burst of flesh and bone (a spine, a garden or a shell coming apart).</li>
 * </ul>
 */
public class AlphardScene extends SpellEffectEntity {
    public enum Kind { SPINE, SPEAR, FLESH, FIELD, MAW, SHELL, CARAPACE, GARDEN, BLOOM, WORLD, BURST }

    /** Twisted Spine: how long the ground cracks before it bursts, how long the spine stands; the lance's speed and life. */
    public static final int SPINE_DELAY = 8, SPINE_STAND = 24, SPEAR_LIFE = 40;
    public static final float SPINE_R = 1.4f, SPEAR_SPEED = 1.6f;
    /** Malleable Flesh: how often it hurts. */
    public static final int FLESH_EVERY = 20;
    /** Carnivorous Ground: how often its growths seize. */
    public static final int FIELD_EVERY = 50;
    /** Reinterpretation: how far a maw takes, how long before the same one is taken again. */
    public static final float MAW_R = .9f;
    public static final int MAW_AGAIN = 30;
    /** Forced Mutation: how long the shell holds. */
    public static final int SHELL_TIME = 60;
    /** Aberrant Carapace: how often it shoots, how far. */
    public static final int CARAPACE_EVERY = 40;
    public static final float CARAPACE_REACH = 5;
    /** Garden of Aberrations: how often its tentacles strike, at how many. */
    public static final int GARDEN_EVERY = 40, GARDEN_TARGETS = 3;
    /** Monstrous Bloom: how long the growth swells before it hatches. */
    public static final int BLOOM_GROW = 60;

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(AlphardScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(AlphardScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SIZE = SynchedEntityData.defineId(AlphardScene.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> DATA_AIM = SynchedEntityData.defineId(AlphardScene.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> DATA_CASTER = SynchedEntityData.defineId(AlphardScene.class, EntityDataSerializers.INT);
    /** The one it is on or tied to (the held, the shelled, the other maw), or -1. */
    private static final EntityDataAccessor<Integer> DATA_TARGET = SynchedEntityData.defineId(AlphardScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_FLASH = SynchedEntityData.defineId(AlphardScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BORN = SynchedEntityData.defineId(AlphardScene.class, EntityDataSerializers.INT);
    /** The flesh: how far the held tore at it; the world: its level; the burst: what burst. */
    private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(AlphardScene.class, EntityDataSerializers.INT);
    /** What it struck last (a flash drawn from it to them), or -1. */
    private static final EntityDataAccessor<Integer> DATA_STRUCK = SynchedEntityData.defineId(AlphardScene.class, EntityDataSerializers.INT);

    @Nullable
    private AbstractSpell spell;
    private int spellLevel = 1;
    private float power = 1;
    private final Set<Integer> hit = new HashSet<>();
    private final Map<Integer, Integer> lastTaken = new HashMap<>();
    /** The garden's hearts, by their ids. */
    private final List<UUID> hearts = new ArrayList<>();
    private int strikes;
    private int lastStruggle = -10;
    /** Client: the height of the ground under each block of the Incoherent World (drawn on it), and when it was found. */
    public float[] heights;
    public long heightsAt = -1000;

    public AlphardScene(EntityType<? extends AlphardScene> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** A scene of {@code kind} at {@code at}, facing {@code aim}, {@code size} big, lasting {@code life} ticks. */
    public static AlphardScene spawn(Level level, @Nullable LivingEntity caster, @Nullable AbstractSpell spell, int spellLevel, Kind kind, Vec3 at, Vec3 aim,
                                     float size, int life, float power) {
        AlphardScene s = new AlphardScene(ModEntities.ALPHARD_SCENE.get(), level);
        s.setOwner(caster);
        s.spell = spell;
        s.spellLevel = spellLevel;
        s.power = power;
        Vec3 d = aim.lengthSqr() < 1.0E-6 ? new Vec3(0, 1, 0) : aim.normalize();
        s.entityData.set(DATA_KIND, kind.ordinal());
        s.entityData.set(DATA_LIFE, life);
        s.entityData.set(DATA_SIZE, size);
        s.entityData.set(DATA_AIM, new Vector3f((float) d.x, (float) d.y, (float) d.z));
        s.entityData.set(DATA_CASTER, caster == null ? -1 : caster.getId());
        s.entityData.set(DATA_BORN, (int) level.getGameTime());
        s.moveTo(at.x, at.y, at.z, caster == null ? 0 : caster.getYRot(), 0);
        level.addFreshEntity(s);
        return s;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, 0);
        builder.define(DATA_LIFE, 40);
        builder.define(DATA_SIZE, 1f);
        builder.define(DATA_AIM, new Vector3f(0, 1, 0));
        builder.define(DATA_CASTER, -1);
        builder.define(DATA_TARGET, -1);
        builder.define(DATA_FLASH, -1000);
        builder.define(DATA_BORN, 0);
        builder.define(DATA_STATE, 0);
        builder.define(DATA_STRUCK, -1);
    }

    // ---------------------------------------------------------------- what the renderer, the spells and the tests read

    public Kind getKind() {
        Kind[] all = Kind.values();
        return all[Mth.clamp(this.entityData.get(DATA_KIND), 0, all.length - 1)];
    }

    public int getLife() {
        return this.entityData.get(DATA_LIFE);
    }

    private void setLife(int life) {
        this.entityData.set(DATA_LIFE, life);
    }

    public float getSize() {
        return this.entityData.get(DATA_SIZE);
    }

    public Vec3 aim() {
        Vector3f a = this.entityData.get(DATA_AIM);
        return new Vec3(a.x, a.y, a.z);
    }

    @Nullable
    public Entity caster() {
        int id = this.entityData.get(DATA_CASTER);
        return id >= 0 ? level().getEntity(id) : null;
    }

    @Nullable
    public Entity target() {
        int id = this.entityData.get(DATA_TARGET);
        return id >= 0 ? level().getEntity(id) : null;
    }

    public void setTarget(@Nullable Entity e) {
        this.entityData.set(DATA_TARGET, e == null ? -1 : e.getId());
    }

    @Nullable
    public Entity struck() {
        int id = this.entityData.get(DATA_STRUCK);
        return id >= 0 ? level().getEntity(id) : null;
    }

    public int state() {
        return this.entityData.get(DATA_STATE);
    }

    public void setState(int v) {
        this.entityData.set(DATA_STATE, v);
    }

    /** Ticks since it came (the same on every side, whenever it was first seen), with the partial tick. */
    public float age(float partialTicks) {
        return (float) (level().getGameTime() - this.entityData.get(DATA_BORN)) + partialTicks;
    }

    public float sinceFlash(float partialTicks) {
        return ((int) level().getGameTime() - this.entityData.get(DATA_FLASH)) + partialTicks;
    }

    private void flash(@Nullable Entity on) {
        this.entityData.set(DATA_FLASH, (int) level().getGameTime());
        this.entityData.set(DATA_STRUCK, on == null ? -1 : on.getId());
    }

    public int strikes() {
        return strikes;
    }

    public int spellLevel() {
        return spellLevel;
    }

    public float power() {
        return power;
    }

    /** A number from 0 to 1 that hangs on {@code seed} alone. */
    public static float hash(int seed) {
        int h = seed * 0x27D4EB2D;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }

    // ---------------------------------------------------------------- the work on the server

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    /** The caster's foes within {@code radius} of {@code at} (never a garden's heart). */
    private List<LivingEntity> enemies(double radius, Vec3 at) {
        return SpellUtil.enemiesAround(level(), at, radius, getLivingOwner(), e -> !(e instanceof AlphardHeart) && !e.isSpectator());
    }

    private boolean hurt(LivingEntity e, float amount) {
        LivingEntity caster = getLivingOwner();
        boolean done = spell != null ? DamageSources.applyDamage(e, amount, SpellUtil.damageSource(spell, this, caster))
                : e.hurt(level().damageSources().magic(), amount);
        if (done) {
            strikes++;
        }
        return done;
    }

    private static void effect(LivingEntity e, Holder<MobEffect> effect, int ticks, int amplifier) {
        e.addEffect(new MobEffectInstance(effect, ticks, amplifier, false, true, true));
    }

    private void fleshParticles(Vec3 at, int count, double spread) {
        SpellUtil.particles(level(), ParticleTypes.DAMAGE_INDICATOR, at.x, at.y, at.z, Math.max(1, count / 3), spread, spread, spread, .1);
        SpellUtil.particles(level(), ParticleTypes.SCULK_CHARGE_POP, at.x, at.y, at.z, count, spread, spread, spread, .02);
    }

    @Override
    public void tick() {
        super.tick();
        Kind kind = getKind();
        LivingEntity caster = getLivingOwner();
        Entity t = target();
        if ((kind == Kind.FLESH || kind == Kind.SHELL) && t != null) {
            follow(t, 0);
        } else if (kind == Kind.CARAPACE && caster != null) {
            follow(caster, 0);
        }
        if (level().isClientSide) {
            return;
        }
        if (tickCount > getLife()) {
            if (kind == Kind.GARDEN) {
                collapse();
            }
            discard();
            return;
        }
        if (kind != Kind.SPEAR && kind != Kind.BURST && kind != Kind.SPINE && (caster == null || !caster.isAlive())) {
            if (kind == Kind.GARDEN) {
                collapse();
            }
            discard();
            return;
        }
        switch (kind) {
            case SPINE -> spine();
            case SPEAR -> spear(caster);
            case FLESH -> flesh(t);
            case FIELD -> field();
            case MAW -> maw();
            case SHELL -> shell(t);
            case CARAPACE -> carapace(caster);
            case GARDEN -> garden(caster);
            case BLOOM -> bloom(caster);
            case WORLD -> world(caster);
            case BURST -> {
                // Only seen
            }
        }
    }

    // ---------------------------------------------------------------- Twisted Spine

    private void spine() {
        if (tickCount == 1) {
            sound(SoundEvents.SCULK_BLOCK_SPREAD, 1.2f, .7f);
        }
        if (tickCount == SPINE_DELAY) {
            sound(SoundEvents.BONE_BLOCK_BREAK, 1.5f, .6f);
            sound(SoundEvents.SLIME_SQUISH, 1.2f, .6f);
            for (LivingEntity e : enemies(SPINE_R + .5, position().add(0, .5, 0))) {
                if (Math.hypot(e.getX() - getX(), e.getZ() - getZ()) <= SPINE_R + e.getBbWidth() * .5 && hurt(e, power)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0, .7, 0));
                    e.hurtMarked = true;
                    flash(e);
                }
            }
            fleshParticles(position().add(0, .5, 0), 16, .5);
            SpellUtil.cameraShake(level(), position(), 6, 8);
        }
    }

    /** Whether the lance has stopped (in a wall, or in the last foe it could go through). */
    public boolean stuck() {
        return getKind() == Kind.SPEAR && state() == 1;
    }

    private void spear(@Nullable LivingEntity caster) {
        if (stuck()) {
            return;
        }
        Vec3 from = position(), dir = aim(), to = from.add(dir.scale(SPEAR_SPEED));
        if (tickCount == 1) {
            sound(SoundEvents.TRIDENT_THROW.value(), 1.2f, .7f);
        }
        var block = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 stop = block.getType() == HitResult.Type.MISS ? to : block.getLocation();
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(from, stop).inflate(1),
                e -> e.isAlive() && e != caster && !hit.contains(e.getId()) && !(e instanceof AlphardHeart) && (caster == null || !SpellUtil.isAlly(caster, e)))) {
            if (e.getBoundingBox().inflate(.35).clip(from, stop).isPresent()) {
                hit.add(e.getId());
                if (hurt(e, power)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(dir.scale(.5)).add(0, .15, 0));
                    e.hurtMarked = true;
                }
                flash(e);
                fleshParticles(e.position().add(0, e.getBbHeight() * .5, 0), 10, .3);
                sound(SoundEvents.TRIDENT_HIT, 1, .7f);
                if (hit.size() >= 2 + spellLevel / 3) {
                    // Through as many as it can: it stops in the last
                    setLife(tickCount + 6);
                    Vec3 in = e.position().add(0, e.getBbHeight() * .5, 0);
                    setPos(in.x, in.y, in.z);
                    setState(1);
                    return;
                }
            }
        }
        if (block.getType() != HitResult.Type.MISS) {
            // Stuck in the wall a moment
            sound(SoundEvents.TRIDENT_HIT_GROUND, 1, .7f);
            setPos(stop.x, stop.y, stop.z);
            setState(1);
            setLife(tickCount + 20);
            return;
        }
        setPos(to.x, to.y, to.z);
    }

    // ---------------------------------------------------------------- Malleable Flesh

    /** How far the held must tear at the flesh to get free (Malleable Flesh). */
    public int need() {
        return (int) getSize();
    }

    /** The held tore at it once more (a player's struggle, see AlphardNet); true if they are free now. */
    public boolean struggle() {
        if (getKind() != Kind.FLESH || isRemoved() || tickCount - lastStruggle < 2) {
            return false;
        }
        lastStruggle = tickCount;
        setState(state() + 1);
        if (state() >= need()) {
            free();
            return true;
        }
        return false;
    }

    private void free() {
        if (target() instanceof LivingEntity held) {
            held.removeEffect(ModEffects.ENGULFED);
            sound(SoundEvents.SLIME_BLOCK_BREAK, 1.5f, .7f);
            fleshParticles(held.position().add(0, held.getBbHeight() * .5, 0), 20, .5);
            spawn(level(), getLivingOwner(), spell, spellLevel, Kind.BURST, held.position(), new Vec3(0, 1, 0), 1, 16, 0).setState(1);
        }
        discard();
    }

    private void flesh(@Nullable Entity t) {
        if (!(t instanceof LivingEntity held) || !held.isAlive()) {
            discard();
            return;
        }
        if (tickCount == 1) {
            sound(SoundEvents.SLIME_BLOCK_PLACE, 1.5f, .5f);
            sound(SoundEvents.SCULK_BLOCK_SPREAD, 1.2f, .6f);
        }
        if (tickCount % 10 == 1) {
            effect(held, ModEffects.ENGULFED, 20, 0);
        }
        if (tickCount % FLESH_EVERY == 0) {
            hurt(held, power * .3f);
            flash(held);
            sound(SoundEvents.SLIME_SQUISH, .8f, .5f);
        }
        if (tickCount >= getLife()) {
            free();
        }
    }

    // ---------------------------------------------------------------- Carnivorous Ground

    private void field() {
        float r = getSize();
        if (tickCount == 1) {
            sound(SoundEvents.SCULK_BLOCK_SPREAD, 2, .5f);
            sound(SoundEvents.ROOTED_DIRT_BREAK, 1.5f, .6f);
        }
        List<LivingEntity> in = enemies(r, position().add(0, .5, 0));
        if (tickCount % 20 == 0) {
            for (LivingEntity e : in) {
                effect(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 1);
            }
        }
        // The growths seize those crossing, each in its own time
        for (LivingEntity e : in) {
            Integer last = lastTaken.get(e.getId());
            if (last == null || tickCount - last >= FIELD_EVERY) {
                lastTaken.put(e.getId(), tickCount);
                effect(e, ModEffects.ENTANGLED, 30, 0);
                hurt(e, power * .25f);
                flash(e);
                sound(SoundEvents.SLIME_ATTACK, 1, .6f);
            }
        }
    }

    // ---------------------------------------------------------------- Reinterpretation

    /** Opens two maws joined together (on a wall's two sides); returns the first. */
    public static AlphardScene maws(Level level, LivingEntity caster, @Nullable AbstractSpell spell, int spellLevel, Vec3 a, Vec3 aNormal, Vec3 b,
                                    Vec3 bNormal, int life) {
        AlphardScene one = spawn(level, caster, spell, spellLevel, Kind.MAW, a, aNormal, MAW_R, life, 0);
        AlphardScene two = spawn(level, caster, spell, spellLevel, Kind.MAW, b, bNormal, MAW_R, life, 0);
        one.setTarget(two);
        two.setTarget(one);
        return one;
    }

    private void maw() {
        if (tickCount == 1) {
            sound(SoundEvents.SCULK_SHRIEKER_SHRIEK, .6f, 1.4f);
            sound(SoundEvents.SLIME_BLOCK_PLACE, 1.5f, .5f);
        }
        if (!(target() instanceof AlphardScene other) || other.isRemoved()) {
            discard();
            return;
        }
        Vec3 c = position();
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(MAW_R + 1.2),
                e -> e.isAlive() && !e.isSpectator() && !(e instanceof AlphardHeart))) {
            Integer last = lastTaken.get(e.getId());
            if (last != null && tickCount - last < MAW_AGAIN) {
                continue;
            }
            Vec3 body = e.position().add(0, Math.min(1, e.getBbHeight() * .5), 0);
            if (body.distanceTo(c) > MAW_R + e.getBbWidth() * .5) {
                continue;
            }
            // Through it: out of the other maw, a step from its wall, facing away from it
            Vec3 n = other.aim();
            Vec3 out = other.position().add(n.x * .9, -Math.min(1, e.getBbHeight() * .5) + .1, n.z * .9);
            other.lastTaken.put(e.getId(), other.tickCount);
            lastTaken.put(e.getId(), tickCount);
            float yaw = (float) (Mth.atan2(-n.x, n.z) * Mth.RAD_TO_DEG);
            e.teleportTo(out.x, out.y, out.z);
            e.setYRot(yaw);
            e.setYHeadRot(yaw);
            e.resetFallDistance();
            flash(e);
            other.flash(e);
            sound(SoundEvents.SLIME_SQUISH, 1.2f, .5f);
            other.sound(SoundEvents.SLIME_SQUISH, 1.2f, .6f);
            fleshParticles(out.add(0, 1, 0), 12, .4);
        }
    }

    // ---------------------------------------------------------------- Forced Mutation

    private void shell(@Nullable Entity t) {
        if (!(t instanceof LivingEntity held) || !held.isAlive()) {
            discard();
            return;
        }
        if (tickCount == 1) {
            sound(SoundEvents.SLIME_BLOCK_PLACE, 1.5f, .4f);
            sound(SoundEvents.SCULK_BLOCK_SPREAD, 1.5f, .5f);
        }
        if (tickCount % 10 == 1) {
            effect(held, ModEffects.ENGULFED, 20, 0);
        }
        if (tickCount % 20 == 0) {
            hurt(held, power * .25f);
            flash(held);
        }
        if (tickCount >= SHELL_TIME) {
            // It lets go: what it changed stays a while
            held.removeEffect(ModEffects.ENGULFED);
            mutate(held, 200 + 40 * spellLevel, held.getRandom().nextInt(3));
            sound(SoundEvents.SLIME_BLOCK_BREAK, 1.5f, .6f);
            sound(SoundEvents.ZOMBIE_VILLAGER_CONVERTED, .8f, 1.2f);
            fleshParticles(held.position().add(0, held.getBbHeight() * .5, 0), 30, .6);
            spawn(level(), getLivingOwner(), spell, spellLevel, Kind.BURST, held.position(), new Vec3(0, 1, 0), 1.4f, 18, 0).setState(2);
            discard();
        }
    }

    /** {@code e} mutated for {@code ticks}: 0 bloated, 1 shrunk, 2 twisted. */
    public static void mutate(LivingEntity e, int ticks, int which) {
        Holder<MobEffect> m = switch (Math.floorMod(which, 3)) {
            case 0 -> ModEffects.MUTATION_BLOAT;
            case 1 -> ModEffects.MUTATION_SHRINK;
            default -> ModEffects.MUTATION_TWIST;
        };
        e.removeEffect(ModEffects.MUTATION_BLOAT);
        e.removeEffect(ModEffects.MUTATION_SHRINK);
        e.removeEffect(ModEffects.MUTATION_TWIST);
        e.addEffect(new MobEffectInstance(m, ticks, 0, false, true, true));
    }

    // ---------------------------------------------------------------- Aberrant Carapace

    /** The share of a blow Hydra's carapace takes. */
    public float absorbs() {
        return Math.min(.65f, .35f + .05f * (spellLevel - 1));
    }

    /** The carapace on {@code e}, if one is. */
    @Nullable
    public static AlphardScene carapaceOf(LivingEntity e) {
        for (AlphardScene s : e.level().getEntitiesOfClass(AlphardScene.class, e.getBoundingBox().inflate(3),
                s -> s.isAlive() && s.getKind() == Kind.CARAPACE && e.getUUID().equals(s.getOwnerUUID()))) {
            return s;
        }
        return null;
    }

    /** A blow on the carapace: a sound, and a flash on its plates. */
    public void taken() {
        flash(null);
        sound(SoundEvents.BONE_BLOCK_HIT, 1.2f, .7f);
    }

    private void carapace(LivingEntity caster) {
        if (tickCount == 1) {
            sound(SoundEvents.BONE_BLOCK_PLACE, 1.5f, .6f);
            sound(SoundEvents.SLIME_BLOCK_PLACE, 1.5f, .5f);
        }
        if (tickCount % CARAPACE_EVERY != 0) {
            return;
        }
        // Spines shot at those too near, throwing them back
        Vec3 c = caster.position().add(0, caster.getBbHeight() * .5, 0);
        LivingEntity last = null;
        for (LivingEntity e : enemies(CARAPACE_REACH, c)) {
            if (hurt(e, power * .5f)) {
                Vec3 out = e.position().subtract(caster.position()).multiply(1, 0, 1);
                out = out.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : out.normalize();
                e.setDeltaMovement(out.scale(.8).add(0, .3, 0));
                e.hurtMarked = true;
                last = e;
            }
        }
        if (last != null) {
            flash(last);
            sound(SoundEvents.ARROW_SHOOT, 1.2f, .6f);
            sound(SoundEvents.BONE_BLOCK_BREAK, 1, 1.2f);
        }
    }

    // ---------------------------------------------------------------- Garden of Aberrations

    /** The garden's three hearts set inside it. */
    public void plantHearts(int health) {
        float r = getSize();
        for (int k = 0; k < 3; k++) {
            float a = k * Mth.TWO_PI / 3 + random.nextFloat() * .8f;
            float d = r * (.45f + .25f * random.nextFloat());
            Vec3 at = SpellUtil.groundAt(level(), position().add(Mth.cos(a) * d, 0, Mth.sin(a) * d), 4, 2);
            AlphardHeart h = ModEntities.ALPHARD_HEART.get().create(level());
            if (h != null) {
                h.moveTo(at.x, at.y, at.z, random.nextFloat() * 360, 0);
                h.setup(health, getId());
                level().addFreshEntity(h);
                hearts.add(h.getUUID());
            }
        }
    }

    /** The hearts still beating. */
    public int heartsLeft() {
        int n = 0;
        if (level() instanceof ServerLevel sl) {
            for (UUID id : hearts) {
                if (sl.getEntity(id) instanceof AlphardHeart h && h.isAlive()) {
                    n++;
                }
            }
        }
        return n;
    }

    private void garden(LivingEntity caster) {
        float r = getSize();
        Vec3 c = position();
        if (tickCount == 1) {
            sound(SoundEvents.SCULK_SHRIEKER_SHRIEK, 1.5f, .5f);
            sound(SoundEvents.WARDEN_EMERGE, .8f, .8f);
            SpellUtil.cameraShake(level(), c, 20, r + 8);
        }
        setState(heartsLeft());
        if (tickCount > 5 && state() == 0) {
            // Its three hearts broken: it comes apart at once
            collapse();
            discard();
            return;
        }
        List<LivingEntity> inside = enemies(r, c);
        // No foe leaves it: its wall throws them back in
        for (LivingEntity e : inside) {
            Vec3 out = e.position().subtract(c).multiply(1, 0, 1);
            double d = out.length();
            if (d > r - 1.2 && d > .1) {
                Vec3 n = out.scale(1 / d);
                if (e.getDeltaMovement().dot(n) > -.1) {
                    e.setDeltaMovement(n.scale(-.6).add(0, .2, 0));
                    e.hurtMarked = true;
                }
            }
        }
        if (tickCount % GARDEN_EVERY == 0 && !inside.isEmpty()) {
            // Tentacles burst from the ground at a few of them
            int round = tickCount / GARDEN_EVERY;
            for (int k = 0; k < Math.min(GARDEN_TARGETS, inside.size()); k++) {
                LivingEntity e = inside.get((round * GARDEN_TARGETS + k) % inside.size());
                if (hurt(e, power * .7f)) {
                    effect(e, ModEffects.ENTANGLED, 25, 0);
                    e.setDeltaMovement(e.getDeltaMovement().add(0, .35, 0));
                    e.hurtMarked = true;
                }
                spawn(level(), caster, spell, spellLevel, Kind.SPINE, e.position(), new Vec3(0, 1, 0), 1, SPINE_STAND, 0).setState(1);
                flash(e);
            }
            sound(SoundEvents.SLIME_ATTACK, 1.5f, .5f);
        }
    }

    /** The garden comes apart: its hearts with it. */
    private void collapse() {
        if (level() instanceof ServerLevel sl) {
            for (UUID id : hearts) {
                if (sl.getEntity(id) instanceof AlphardHeart h) {
                    h.discard();
                }
            }
        }
        hearts.clear();
        sound(SoundEvents.WARDEN_DEATH, .8f, 1.2f);
        sound(SoundEvents.SLIME_BLOCK_BREAK, 2, .5f);
        spawn(level(), getLivingOwner(), spell, spellLevel, Kind.BURST, position(), new Vec3(0, 1, 0), getSize(), 30, 0).setState(3);
    }

    // ---------------------------------------------------------------- Monstrous Bloom

    private void bloom(@Nullable LivingEntity caster) {
        if (tickCount == 1) {
            sound(SoundEvents.SCULK_BLOCK_SPREAD, 2, .4f);
        }
        if (tickCount < BLOOM_GROW && tickCount % 15 == 0) {
            sound(SoundEvents.WARDEN_HEARTBEAT, 1.5f, 1);
            fleshParticles(position().add(0, 1.5, 0), 8, .8);
        }
        if (tickCount == BLOOM_GROW && caster != null) {
            // It splits open and the beast comes out of it
            AberrantBeast beast = ModEntities.ABERRANT_BEAST.get().create(level());
            if (beast != null) {
                beast.moveTo(getX(), getY(), getZ(), caster.getYRot(), 0);
                beast.setup(caster, (int) getSize(), 40 + 12 * spellLevel, power);
                if (caster instanceof net.minecraft.world.entity.Mob mob && mob.getTarget() != null) {
                    beast.setTarget(mob.getTarget());
                }
                level().addFreshEntity(beast);
                setTarget(beast);
            }
            flash(beast);
            sound(SoundEvents.SLIME_BLOCK_BREAK, 2, .4f);
            sound(SoundEvents.RAVAGER_ROAR, 1.2f, 1.3f);
            fleshParticles(position().add(0, 1.5, 0), 40, 1.2);
            SpellUtil.cameraShake(level(), position(), 12, 14);
        }
    }

    /** Whether the bloom has hatched its beast. */
    public boolean hatched() {
        return getKind() == Kind.BLOOM && tickCount >= BLOOM_GROW;
    }

    // ---------------------------------------------------------------- Incoherent World

    /** The Incoherent World {@code e} let loose, if one is still there. */
    @Nullable
    public static AlphardScene worldOf(LivingEntity e) {
        for (AlphardScene s : e.level().getEntitiesOfClass(AlphardScene.class, e.getBoundingBox().inflate(48),
                s -> s.isAlive() && s.getKind() == Kind.WORLD && e.getUUID().equals(s.getOwnerUUID()))) {
            return s;
        }
        return null;
    }

    /** Half the side of the world turned (9 by 9 at the first level, 3 more each level). */
    public float half() {
        return getSize() / 2;
    }

    /** Whether {@code at} is inside the world turned. */
    public boolean inside(Vec3 at) {
        return Math.abs(at.x - getX()) <= half() && Math.abs(at.z - getZ()) <= half() && Math.abs(at.y - getY()) < 8;
    }

    /** Hydra took a blow: the world comes undone sooner (half a second a point). */
    public void shorten(float damage) {
        setLife(Math.max(tickCount + 1, getLife() - (int) Math.ceil(damage * 10)));
        flash(null);
    }

    private void world(LivingEntity caster) {
        int tier = state();
        if (tickCount == 1) {
            sound(SoundEvents.WARDEN_EMERGE, 1.2f, .6f);
            sound(SoundEvents.SCULK_SHRIEKER_SHRIEK, 2, .4f);
            SpellUtil.cameraShake(level(), position(), 30, half() + 10);
        }
        List<LivingEntity> in = new ArrayList<>();
        for (LivingEntity e : enemies(half() * 1.5, position())) {
            if (inside(e.position())) {
                in.add(e);
            }
        }
        if (tickCount % 20 == 0) {
            for (LivingEntity e : in) {
                // The living ground slows and gnaws at those on it
                effect(e, MobEffects.MOVEMENT_SLOWDOWN, 30, Math.min(3, tier / 2));
                if (tickCount % 40 == 0) {
                    hurt(e, power * .2f);
                }
                if (tier >= 5) {
                    effect(e, MobEffects.WITHER, 40, 0);
                    effect(e, MobEffects.DARKNESS, 60, 0);
                }
            }
        }
        if (in.isEmpty()) {
            return;
        }
        if (tier >= 2 && tickCount % 60 == 0) {
            // Spines burst under a foe
            LivingEntity e = in.get(random.nextInt(in.size()));
            spawn(level(), caster, spell, spellLevel, Kind.SPINE, e.position(), new Vec3(0, 1, 0), 1, SPINE_STAND, power * .8f);
            flash(e);
        }
        if (tier >= 3 && tickCount % 100 == 50) {
            // Growths seize them
            for (LivingEntity e : in) {
                effect(e, ModEffects.ENTANGLED, 40, 0);
            }
            sound(SoundEvents.SLIME_ATTACK, 2, .4f);
        }
        if (tier >= 4 && tickCount % 160 == 80 && level() instanceof ServerLevel sl) {
            // Aberrant limbs push out of the ground among them (two at a time at most)
            int alive = com.waylays.arcanes.spells.SummoningSpell.summonsOf(sl, caster.getUUID(),
                    com.waylays.arcanes.registry.ModSpells.PARASITE_LIMB.get()).size();
            if (alive < 2) {
                LivingEntity e = in.get(random.nextInt(in.size()));
                Vec3 at = SpellUtil.groundAt(level(), e.position().add(random.nextFloat() * 3 - 1.5, 0, random.nextFloat() * 3 - 1.5), 3, 2);
                ParasiteLimb limb = ModEntities.PARASITE_LIMB.get().create(level());
                if (limb != null) {
                    limb.moveTo(at.x, at.y, at.z, random.nextFloat() * 360, 0);
                    limb.setup(caster, 200, 20 + 4 * spellLevel, power * .6f);
                    limb.setTarget(e);
                    level().addFreshEntity(limb);
                }
            }
        }
    }

    // ---------------------------------------------------------------- not kept

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && (getKind() == Kind.FLESH || getKind() == Kind.SHELL) && target() instanceof LivingEntity held) {
            held.removeEffect(ModEffects.ENGULFED);
        }
        super.remove(reason);
    }
}
