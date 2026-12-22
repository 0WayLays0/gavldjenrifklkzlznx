package com.waylays.arcanes.entity.claws;

import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.spells.SpellUtil;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The Plague Claws' scenes, one entity for the five spells: claws of blood-red energy with a glowing toxic green edge,
 * curved, sharp and twisted. Three claws raking a curve in front of the caster ({@link Kind#RAKE}); claws whirling round
 * the caster, throwing back whoever comes near ({@link Kind#REND}); a huge spectral claw that hangs in the air, then
 * slams down and bursts ({@link Kind#JUDGMENT}); a swarm of small claws hovering round the caster ({@link Kind#RAIN}),
 * thrown one after another, each on its own curved path ({@link Kind#SHARD}); giant claws gathering round the caster,
 * then converging on one spot and bursting there ({@link Kind#VOID}). Their wounds are toxic: a short poison.
 */
public class ClawScene extends SpellEffectEntity {
    public enum Kind { RAKE, REND, JUDGMENT, RAIN, SHARD, VOID }

    /** Predator's Rake: its reach, its half-angle, how long it is seen. */
    public static final float RAKE_REACH = 5.5f, RAKE_HALF_ANGLE = 70;
    public static final int RAKE_TIME = 14;
    /** Circular Rend: the claws' circle, the reach of their blows, how often each foe is struck. */
    public static final float REND_R = 2.4f, REND_REACH = 3.6f;
    public static final int REND_EVERY = 10;
    /** Judgment Claw: how high it hangs, how long it hangs, how long it falls; the burst's radius. */
    public static final float JUDGMENT_HEIGHT = 9, JUDGMENT_R = 5;
    public static final int JUDGMENT_HANG = 22, JUDGMENT_FALL = 6, JUDGMENT_AFTER = 24;
    /** Rain of Lacerations: when the first claw is thrown, how often the next, how long each flies, how near it strikes. */
    public static final int RAIN_FIRST = 10, RAIN_EVERY = 4, SHARD_FLIGHT = 14;
    public static final float SHARD_HIT = 1.1f, RAIN_SEEK = 18;
    /** Void Claws: how long they gather, how long they converge; the burst's radius, how long it is seen. */
    public static final int VOID_GATHER = 30, VOID_CONVERGE = 10, VOID_AFTER = 30;
    public static final float VOID_R = 6.5f, VOID_RING = 6;

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(ClawScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(ClawScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SIZE = SynchedEntityData.defineId(ClawScene.class, EntityDataSerializers.FLOAT);
    /** Its direction (the rake), or the way to where it ends (a shard, the void claws), from where it started. */
    private static final EntityDataAccessor<Vector3f> DATA_AIM = SynchedEntityData.defineId(ClawScene.class, EntityDataSerializers.VECTOR3);
    /** The caster (to draw from), or -1. */
    private static final EntityDataAccessor<Integer> DATA_CASTER = SynchedEntityData.defineId(ClawScene.class, EntityDataSerializers.INT);
    /** How many claws (the whirl, the swarm still to be thrown). */
    private static final EntityDataAccessor<Integer> DATA_COUNT = SynchedEntityData.defineId(ClawScene.class, EntityDataSerializers.INT);
    /** The game tick it last struck, or -1000. */
    private static final EntityDataAccessor<Integer> DATA_FLASH = SynchedEntityData.defineId(ClawScene.class, EntityDataSerializers.INT);

    @Nullable
    private AbstractSpell spell;
    private float power = 1;
    private Vec3 start = Vec3.ZERO;
    private final Set<Integer> hit = new HashSet<>();
    private final Map<Integer, Integer> lastHurt = new HashMap<>();
    /** The swarm: how many it has thrown, and at whom it throws next. */
    private int thrown;
    /** How many it struck (read by the tests). */
    private int strikes;
    @Nullable
    private ClawScene parent;

    public ClawScene(EntityType<? extends ClawScene> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** A scene of {@code kind} at {@code at}, {@code aim} its direction (or the way to its end), {@code size} big. */
    public static ClawScene spawn(Level level, @Nullable LivingEntity caster, @Nullable AbstractSpell spell, Kind kind, Vec3 at, Vec3 aim, float size,
                                  int life, float power, int count) {
        ClawScene s = new ClawScene(ModEntities.CLAW_SCENE.get(), level);
        s.setOwner(caster);
        s.spell = spell;
        s.power = power;
        s.start = at;
        s.entityData.set(DATA_KIND, kind.ordinal());
        s.entityData.set(DATA_LIFE, life);
        s.entityData.set(DATA_SIZE, size);
        s.entityData.set(DATA_AIM, new Vector3f((float) aim.x, (float) aim.y, (float) aim.z));
        s.entityData.set(DATA_CASTER, caster == null ? -1 : caster.getId());
        s.entityData.set(DATA_COUNT, count);
        float yaw = (float) (Mth.atan2(-aim.x, aim.z) * Mth.RAD_TO_DEG);
        s.moveTo(at.x, at.y, at.z, yaw, 0);
        level.addFreshEntity(s);
        return s;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, 0);
        builder.define(DATA_LIFE, 40);
        builder.define(DATA_SIZE, 1f);
        builder.define(DATA_AIM, new Vector3f(0, 0, 1));
        builder.define(DATA_CASTER, -1);
        builder.define(DATA_COUNT, 0);
        builder.define(DATA_FLASH, -1000);
    }

    // ---------------------------------------------------------------- what the renderer, the spells and the tests read

    public Kind getKind() {
        Kind[] all = Kind.values();
        return all[Mth.clamp(this.entityData.get(DATA_KIND), 0, all.length - 1)];
    }

    public int getLife() {
        return this.entityData.get(DATA_LIFE);
    }

    public float getSize() {
        return this.entityData.get(DATA_SIZE);
    }

    public Vec3 aim() {
        Vector3f a = this.entityData.get(DATA_AIM);
        return new Vec3(a.x, a.y, a.z);
    }

    public int count() {
        return this.entityData.get(DATA_COUNT);
    }

    @Nullable
    public Entity caster() {
        int id = this.entityData.get(DATA_CASTER);
        return id >= 0 ? level().getEntity(id) : null;
    }

    public float sinceFlash(float partialTicks) {
        return ((int) level().getGameTime() - this.entityData.get(DATA_FLASH)) + partialTicks;
    }

    private void flash() {
        this.entityData.set(DATA_FLASH, (int) level().getGameTime());
    }

    public int strikes() {
        return strikes;
    }

    /** A number from 0 to 1 that hangs on {@code seed} alone. */
    public static float hash(int seed) {
        int h = seed * 0x27D4EB2D;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }

    /**
     * Where a thrown claw is, {@code t} (0 to 1) along its flight, from where it set off: a curve bent to one side and
     * up, by how much hanging on {@code seed} (the same on the server and the client).
     */
    public static Vec3 shardPath(Vec3 way, int seed, float t) {
        Vec3 flat = new Vec3(way.x, 0, way.z);
        Vec3 side = flat.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : new Vec3(-flat.z, 0, flat.x).normalize();
        float bend = (hash(seed) - .5f) * 2 * (2.5f + (float) way.length() * .2f);
        float lift = 1 + 2 * hash(seed + 7);
        Vec3 control = way.scale(.5).add(side.scale(bend)).add(0, lift, 0);
        float u = 1 - t;
        return control.scale(2 * u * t).add(way.scale(t * t));
    }

    // ---------------------------------------------------------------- the work on the server

    @Override
    public void tick() {
        super.tick();
        LivingEntity caster = getLivingOwner();
        // The whirl and the swarm go with the caster
        if (caster != null && (getKind() == Kind.REND || getKind() == Kind.RAIN)) {
            follow(caster, 0);
        }
        if (level().isClientSide) {
            return;
        }
        if (tickCount > getLife()) {
            discard();
            return;
        }
        switch (getKind()) {
            case RAKE -> rake(caster);
            case REND -> rend(caster);
            case JUDGMENT -> judgment();
            case RAIN -> rain(caster);
            case SHARD -> shard();
            case VOID -> voidClaws();
        }
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    private List<LivingEntity> enemies(Vec3 at, double radius) {
        return SpellUtil.enemiesAround(level(), at, radius, getLivingOwner(), e -> true);
    }

    private boolean hurt(LivingEntity e, float amount, int poisonTicks, int poisonAmp) {
        LivingEntity caster = getLivingOwner();
        boolean done = spell != null ? DamageSources.applyDamage(e, amount, SpellUtil.damageSource(spell, this, caster))
                : e.hurt(level().damageSources().magic(), amount);
        if (done) {
            strikes++;
            if (parent != null) {
                parent.strikes++;
            }
            if (poisonTicks > 0) {
                e.addEffect(new MobEffectInstance(MobEffects.POISON, poisonTicks, poisonAmp, false, true, true));
            }
        }
        return done;
    }

    private static Vec3 out(Vec3 from, LivingEntity e) {
        Vec3 d = e.position().subtract(from).multiply(1, 0, 1);
        return d.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : d.normalize();
    }

    /** Predator's Rake: on its second tick, everyone in the cone in front is raked once. */
    private void rake(@Nullable LivingEntity caster) {
        if (tickCount == 1) {
            sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2f, .6f);
            sound(SoundEvents.RAVAGER_ATTACK, .8f, 1.4f);
        }
        if (tickCount != 2) {
            return;
        }
        Vec3 c = position();
        Vec3 f = aim();
        for (LivingEntity e : enemies(c, RAKE_REACH)) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(c);
            Vec3 flat = new Vec3(to.x, 0, to.z);
            double ang = flat.lengthSqr() < .01 ? 0 : Math.toDegrees(Math.acos(Mth.clamp(flat.normalize().dot(new Vec3(f.x, 0, f.z).normalize()), -1, 1)));
            if (ang <= RAKE_HALF_ANGLE && hurt(e, power, 60, 0)) {
                e.setDeltaMovement(e.getDeltaMovement().add(out(c, e).scale(.35)));
                e.hurtMarked = true;
                flash();
            }
        }
    }

    /** Circular Rend: the whirl strikes and throws back each foe who comes near, every half second. */
    private void rend(@Nullable LivingEntity caster) {
        if (caster == null || !caster.isAlive()) {
            discard();
            return;
        }
        if (tickCount % 10 == 1) {
            sound(SoundEvents.PLAYER_ATTACK_SWEEP, .7f, 1.3f + .1f * (tickCount % 3));
        }
        Vec3 c = position();
        for (LivingEntity e : enemies(c.add(0, 1, 0), REND_REACH)) {
            Integer last = lastHurt.get(e.getId());
            if (last != null && tickCount - last < REND_EVERY) {
                continue;
            }
            lastHurt.put(e.getId(), tickCount);
            if (hurt(e, power, 40, 0)) {
                e.setDeltaMovement(out(c, e).scale(.9).add(0, .25, 0));
                e.hurtMarked = true;
                flash();
            }
        }
    }

    /** Judgment Claw: hangs, falls, and bursts where it lands. */
    private void judgment() {
        int land = JUDGMENT_HANG + JUDGMENT_FALL;
        if (tickCount == 1) {
            sound(SoundEvents.WARDEN_SONIC_CHARGE, 1.5f, 1.2f);
        }
        if (tickCount == JUDGMENT_HANG) {
            sound(SoundEvents.PHANTOM_SWOOP, 2, .6f);
        }
        if (tickCount != land) {
            return;
        }
        Vec3 c = position();
        for (LivingEntity e : enemies(c, getSize())) {
            float k = (float) (1 - .4 * Math.min(1, e.position().distanceTo(c) / getSize()));
            if (hurt(e, power * k, 80, 1)) {
                e.setDeltaMovement(out(c, e).scale(.6 * k).add(0, .55 * k, 0));
                e.hurtMarked = true;
            }
        }
        flash();
        sound(SoundEvents.GENERIC_EXPLODE.value(), 2.5f, .8f);
        sound(SoundEvents.RAVAGER_ROAR, 1, 1.6f);
        SpellUtil.cameraShake(level(), c, 14, 14);
    }

    /** Rain of Lacerations: throws its claws one after another at the foes round the caster, else straight ahead. */
    private void rain(@Nullable LivingEntity caster) {
        if (caster == null || !caster.isAlive()) {
            discard();
            return;
        }
        int total = count() + thrown;
        if (tickCount < RAIN_FIRST || (tickCount - RAIN_FIRST) % RAIN_EVERY != 0 || count() <= 0) {
            if (count() <= 0 && tickCount > RAIN_FIRST + total * RAIN_EVERY + SHARD_FLIGHT) {
                discard();
            }
            return;
        }
        List<LivingEntity> foes = enemies(caster.position(), RAIN_SEEK);
        foes.sort(Comparator.comparingDouble(e -> e.distanceToSqr(caster)));
        Vec3 from = clawSpot(caster.position(), caster.getYRot(), thrown, total);
        Vec3 to;
        if (!foes.isEmpty()) {
            LivingEntity t = foes.get(thrown % Math.min(3, foes.size()));
            to = t.getBoundingBox().getCenter();
        } else {
            to = caster.getEyePosition().add(caster.getLookAngle().scale(14));
        }
        ClawScene s = spawn(level(), caster, spell, Kind.SHARD, from, to.subtract(from), 1, SHARD_FLIGHT, power, 0);
        s.parent = this;
        thrown++;
        this.entityData.set(DATA_COUNT, count() - 1);
        sound(SoundEvents.TRIDENT_THROW.value(), .8f, 1.4f + .05f * thrown);
    }

    /** Where the {@code k}-th of {@code n} claws of the swarm hovers, round a caster standing at {@code feet} facing {@code yaw}. */
    public static Vec3 clawSpot(Vec3 feet, float yaw, int k, int n) {
        // A fan behind the shoulders, from one side to the other
        float spread = n <= 1 ? 0 : (k / (float) (n - 1) - .5f) * 2.6f;
        float a = yaw * Mth.DEG_TO_RAD + Mth.PI + spread;
        return feet.add(-Mth.sin(a) * 1.3f, 2.2 + .5 * Mth.cos(spread * 1.4f), Mth.cos(a) * 1.3f);
    }

    /** A thrown claw: along its curve, striking the first foe it meets. */
    private void shard() {
        float t = Math.min(1, tickCount / (float) SHARD_FLIGHT);
        Vec3 at = start.add(shardPath(aim(), getId(), t));
        setPos(at.x, at.y, at.z);
        for (LivingEntity e : enemies(at, SHARD_HIT + 1)) {
            if (e.getBoundingBox().inflate(SHARD_HIT * .5).contains(at) || e.getBoundingBox().getCenter().distanceTo(at) <= SHARD_HIT) {
                if (hurt(e, power, 40, 0)) {
                    flash();
                    level().playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, .8f, 1.3f);
                }
                discard();
                return;
            }
        }
    }

    /** Void Claws: gather round the caster, converge on their mark, and burst there. */
    private void voidClaws() {
        int burst = VOID_GATHER + VOID_CONVERGE;
        if (tickCount == 1) {
            sound(SoundEvents.WARDEN_SONIC_CHARGE, 2, .7f);
        }
        if (tickCount == VOID_GATHER) {
            sound(SoundEvents.PHANTOM_SWOOP, 2.5f, .5f);
        }
        if (tickCount != burst) {
            return;
        }
        Vec3 c = position().add(aim());
        for (LivingEntity e : enemies(c, getSize())) {
            float k = (float) (1 - .5 * Math.min(1, e.position().distanceTo(c) / getSize()));
            if (hurt(e, power * k, 120, 1)) {
                e.setDeltaMovement(out(c, e).scale(1.2 * k).add(0, .6 * k, 0));
                e.hurtMarked = true;
            }
        }
        flash();
        level().playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 4, .6f);
        level().playSound(null, c.x, c.y, c.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2, 1.2f);
        SpellUtil.cameraShake(level(), c, 25, 24);
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
