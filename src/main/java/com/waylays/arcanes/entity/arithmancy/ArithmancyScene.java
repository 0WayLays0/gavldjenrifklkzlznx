package com.waylays.arcanes.entity.arithmancy;

import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.arithmancy.Operator;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Arithmancy's scenes, one entity for its three spells: figures of gold drawn in the air. A circle drawn round a point,
 * a singularity compressing at its heart then released in a wave ({@link Kind#SINGULARITY}); a geometric barrier of
 * triangles, circles and polygons round whoever it shelters, which takes the blows for them and hardens against the kind
 * of blow it has already taken ({@link Kind#BARRIER}); a vast circle in the sky, symbols turning round it, points of
 * energy striking one after another closer and closer to one place, then a great discharge there ({@link Kind#INFINITY}).
 * Their operator (multiplied, divided, rooted) is drawn with them.
 */
public class ArithmancyScene extends SpellEffectEntity {
    public enum Kind { SINGULARITY, BARRIER, INFINITY }

    /** Singularity: its circle drawn, the release, the end of its wave. */
    public static final int SING_DRAW = 12, SING_RELEASE = 24, SING_TIME = 42;
    /** Infinity: its circle drawn in the sky, how high, how long the discharge's light lasts. */
    public static final int INF_DRAW = 26, INF_AFTER = 30;
    public static final float INF_HEIGHT = 16;
    /** The barrier: how each blow of a kind it has already taken costs it less (down to this much). */
    public static final float ADAPT = .82f, ADAPT_FLOOR = .35f;

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(ArithmancyScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(ArithmancyScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SIZE = SynchedEntityData.defineId(ArithmancyScene.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_OP = SynchedEntityData.defineId(ArithmancyScene.class, EntityDataSerializers.INT);
    /** Infinity: its impacts, how far they spread, ticks between them, the discharge's strength (0: none). Barrier: its layers. */
    private static final EntityDataAccessor<Integer> DATA_COUNT = SynchedEntityData.defineId(ArithmancyScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SPREAD = SynchedEntityData.defineId(ArithmancyScene.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_EVERY = SynchedEntityData.defineId(ArithmancyScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_FINAL = SynchedEntityData.defineId(ArithmancyScene.class, EntityDataSerializers.FLOAT);
    /** The barrier: what is left of it (0 to 1), whom it shelters. */
    private static final EntityDataAccessor<Float> DATA_HEALTH = SynchedEntityData.defineId(ArithmancyScene.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_GUARD = SynchedEntityData.defineId(ArithmancyScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_FLASH = SynchedEntityData.defineId(ArithmancyScene.class, EntityDataSerializers.INT);

    /** The barriers up now, by the id of whom they shelter (server). */
    private static final Map<Integer, ArithmancyScene> SHELTERS = new HashMap<>();

    @Nullable
    private AbstractSpell spell;
    private float power = 1;
    private float hp, hpMax;
    private final Map<String, Integer> taken = new HashMap<>();
    private int strikes;

    public ArithmancyScene(EntityType<? extends ArithmancyScene> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    private static ArithmancyScene make(Level level, @Nullable LivingEntity caster, @Nullable AbstractSpell spell, Kind kind, Vec3 at, float size,
                                        int life, float power, Operator op) {
        ArithmancyScene s = new ArithmancyScene(ModEntities.ARITHMANCY_SCENE.get(), level);
        s.setOwner(caster);
        s.spell = spell;
        s.power = power;
        s.entityData.set(DATA_KIND, kind.ordinal());
        s.entityData.set(DATA_LIFE, life);
        s.entityData.set(DATA_SIZE, size);
        s.entityData.set(DATA_OP, op.ordinal());
        s.moveTo(at.x, at.y, at.z, caster == null ? 0 : caster.getYRot(), 0);
        return s;
    }

    /** A singularity at {@code at}, {@code radius} its wave's reach. */
    public static ArithmancyScene singularity(Level level, @Nullable LivingEntity caster, @Nullable AbstractSpell spell, Vec3 at, float radius,
                                              float power, Operator op) {
        ArithmancyScene s = make(level, caster, spell, Kind.SINGULARITY, at, radius, SING_TIME, power, op);
        level.addFreshEntity(s);
        return s;
    }

    /** A barrier round {@code guard}, {@code radius} wide, taking {@code health} worth of blows, {@code layers} of it. */
    public static ArithmancyScene barrier(Level level, @Nullable LivingEntity caster, @Nullable AbstractSpell spell, LivingEntity guard, float radius,
                                          float health, int life, int layers, Operator op) {
        ArithmancyScene s = make(level, caster, spell, Kind.BARRIER, guard.position(), radius, life, 0, op);
        s.hp = s.hpMax = health;
        s.entityData.set(DATA_GUARD, guard.getId());
        s.entityData.set(DATA_COUNT, layers);
        level.addFreshEntity(s);
        SHELTERS.put(guard.getId(), s);
        return s;
    }

    /**
     * Infinity over {@code at}: {@code count} impacts {@code every} ticks apart, spread {@code spread} blocks round it and
     * closing in, then (if {@code discharge} > 0) the discharge, {@code radius} wide, that much times {@code power}.
     */
    public static ArithmancyScene infinity(Level level, @Nullable LivingEntity caster, @Nullable AbstractSpell spell, Vec3 at, float radius,
                                           float power, int count, float spread, int every, float discharge, Operator op) {
        ArithmancyScene s = make(level, caster, spell, Kind.INFINITY, at, radius, 0, power, op);
        s.entityData.set(DATA_COUNT, count);
        s.entityData.set(DATA_SPREAD, spread);
        s.entityData.set(DATA_EVERY, Math.max(1, every));
        s.entityData.set(DATA_FINAL, discharge);
        s.entityData.set(DATA_LIFE, s.dischargeTime() + INF_AFTER);
        level.addFreshEntity(s);
        return s;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, 0);
        builder.define(DATA_LIFE, 40);
        builder.define(DATA_SIZE, 1f);
        builder.define(DATA_OP, 0);
        builder.define(DATA_COUNT, 0);
        builder.define(DATA_SPREAD, 0f);
        builder.define(DATA_EVERY, 4);
        builder.define(DATA_FINAL, 0f);
        builder.define(DATA_HEALTH, 1f);
        builder.define(DATA_GUARD, -1);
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

    public Operator operator() {
        return Operator.of(this.entityData.get(DATA_OP));
    }

    public int count() {
        return this.entityData.get(DATA_COUNT);
    }

    public float spread() {
        return this.entityData.get(DATA_SPREAD);
    }

    public int every() {
        return this.entityData.get(DATA_EVERY);
    }

    public float discharge() {
        return this.entityData.get(DATA_FINAL);
    }

    /** The barrier: what is left of it, 0 to 1. */
    public float health() {
        return this.entityData.get(DATA_HEALTH);
    }

    public int guardId() {
        return this.entityData.get(DATA_GUARD);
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

    /** Infinity: when its {@code i}-th impact strikes. */
    public int impactTime(int i) {
        return INF_DRAW + i * every();
    }

    /** Infinity: when its discharge strikes (after its last impact). */
    public int dischargeTime() {
        return INF_DRAW + count() * every() + (count() > 0 ? 12 : 10);
    }

    /** Infinity: where its {@code i}-th impact strikes, round its middle, closer and closer to it. */
    public Vec3 impactAt(int i) {
        int n = Math.max(1, count());
        float k = 1 - i / (float) n;
        float r = spread() * (float) Math.pow(k, .8) + .6f * hash(getId() * 13 + i);
        float a = i * 2.3999632f + hash(getId() * 7) * Mth.TWO_PI;
        return position().add(Mth.cos(a) * r, 0, Mth.sin(a) * r);
    }

    public static float hash(int seed) {
        int h = seed * 0x27D4EB2D;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }

    // ---------------------------------------------------------------- the work on the server

    @Override
    public void tick() {
        super.tick();
        if (getKind() == Kind.BARRIER) {
            Entity guard = level().getEntity(guardId());
            if (guard != null && guard.isAlive()) {
                follow(guard, 0);
            }
        }
        if (level().isClientSide) {
            return;
        }
        if (tickCount > getLife()) {
            discard();
            return;
        }
        switch (getKind()) {
            case SINGULARITY -> singularity();
            case BARRIER -> barrier();
            case INFINITY -> infinity();
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (getKind() == Kind.BARRIER && SHELTERS.get(guardId()) == this) {
            SHELTERS.remove(guardId());
        }
        super.remove(reason);
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    private List<LivingEntity> enemies(Vec3 at, double radius) {
        return SpellUtil.enemiesAround(level(), at, radius, getLivingOwner(), e -> true);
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

    /** Singularity: drawn, then compressing (pulling foes in), then released (striking and throwing them out). */
    private void singularity() {
        Vec3 c = position().add(0, 1, 0);
        float r = getSize();
        boolean root = operator() == Operator.ROOT;
        if (tickCount == 1) {
            sound(SoundEvents.BEACON_POWER_SELECT, 1.2f, 1.6f);
        }
        if (tickCount == SING_DRAW) {
            sound(SoundEvents.BEACON_ACTIVATE, 1.4f, root ? .7f : 1.2f);
        }
        if (tickCount >= SING_DRAW && tickCount < SING_RELEASE) {
            for (LivingEntity e : enemies(c, r * 1.8)) {
                Vec3 in = c.subtract(e.position().add(0, e.getBbHeight() / 2, 0));
                if (in.lengthSqr() > .3) {
                    e.setDeltaMovement(e.getDeltaMovement().scale(.6).add(in.normalize().scale(root ? .22 : .14)));
                    e.hurtMarked = true;
                }
            }
        }
        if (tickCount == SING_RELEASE) {
            sound(SoundEvents.GENERIC_EXPLODE.value(), 1.2f, root ? .8f : 1.3f);
            sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 2, .6f);
            for (LivingEntity e : enemies(c, r)) {
                hurt(e, power);
                Vec3 out = e.position().subtract(position()).multiply(1, 0, 1);
                out = out.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : out.normalize();
                e.setDeltaMovement(out.scale(root ? 1.4 : 1).add(0, .45, 0));
                e.hurtMarked = true;
            }
            SpellUtil.particles(level(), ParticleTypes.END_ROD, c.x, c.y, c.z, 30, r * .4, .4, r * .4, .25);
            SpellUtil.cameraShake(level(), c, 10, r * 3);
            flash();
        }
    }

    /** The barrier: following whom it shelters, stopping what is thrown at them (sending it back, rooted). */
    private void barrier() {
        Entity guard = level().getEntity(guardId());
        if (!(guard instanceof LivingEntity g) || !g.isAlive()) {
            discard();
            return;
        }
        SHELTERS.put(g.getId(), this);
        if (tickCount == 1) {
            sound(SoundEvents.BEACON_ACTIVATE, 1.3f, 1.5f);
            sound(SoundEvents.AMETHYST_BLOCK_CHIME, 2, .8f);
        }
        LivingEntity caster = getLivingOwner();
        float r = getSize();
        Vec3 mid = g.position().add(0, g.getBbHeight() / 2, 0);
        for (Projectile p : level().getEntitiesOfClass(Projectile.class, new AABB(mid, mid).inflate(r + 2))) {
            Entity owner = p.getOwner();
            if (owner == g || owner == caster || owner != null && (SpellUtil.isAlly(g, owner) || caster != null && SpellUtil.isAlly(caster, owner))) {
                continue;
            }
            if (p.position().distanceTo(mid) <= r + .8 && p.getDeltaMovement().dot(mid.subtract(p.position())) > 0) {
                if (operator() == Operator.ROOT) {
                    p.setDeltaMovement(p.getDeltaMovement().scale(-1.1));
                    p.setOwner(caster != null ? caster : g);
                    p.hurtMarked = true;
                } else {
                    p.discard();
                }
                absorb(4, "projectile");
                sound(SoundEvents.AMETHYST_BLOCK_HIT, 1.4f, 1.4f);
            }
        }
    }

    /**
     * A blow taken for whom it shelters: it costs the barrier its worth, less for each blow of the same kind it has taken
     * already (it adapts); the barrier breaks when nothing is left of it. Whether it held (the blow stopped).
     */
    public boolean absorb(float amount, String kind) {
        if (isRemoved() || hp <= 0) {
            return false;
        }
        int n = taken.merge(kind, 1, Integer::sum) - 1;
        float cost = amount * Math.max(ADAPT_FLOOR, (float) Math.pow(ADAPT, n));
        hp -= cost;
        this.entityData.set(DATA_HEALTH, Math.max(0, hp / Math.max(1, hpMax)));
        flash();
        if (hp <= 0) {
            sound(SoundEvents.GLASS_BREAK, 1.6f, .7f);
            sound(SoundEvents.AMETHYST_CLUSTER_BREAK, 1.6f, .8f);
            Vec3 c = position().add(0, 1, 0);
            SpellUtil.particles(level(), ParticleTypes.END_ROD, c.x, c.y, c.z, 40, getSize() * .6, 1, getSize() * .6, .2);
            discard();
        }
        return true;
    }

    /** The barrier sheltering {@code e} now, if one is (server). */
    @Nullable
    public static ArithmancyScene shelterOf(LivingEntity e) {
        ArithmancyScene s = SHELTERS.get(e.getId());
        if (s == null || s.isRemoved() || s.level() != e.level() || s.guardId() != e.getId()) {
            return null;
        }
        return s;
    }

    /** Whether the barrier takes a blow from {@code source} for whom it shelters (not from its caster, nor its allies). */
    public boolean takes(DamageSource source) {
        Entity from = source.getEntity();
        LivingEntity caster = getLivingOwner();
        Entity guard = level().getEntity(guardId());
        if (from == null) {
            return source.getDirectEntity() != null || source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION);
        }
        return from != caster && from != guard && (caster == null || !SpellUtil.isAlly(caster, from)) && (guard == null || !SpellUtil.isAlly(guard, from));
    }

    /** Infinity: its circle drawn in the sky, its impacts one after another, then its discharge. */
    private void infinity() {
        if (tickCount == 1) {
            sound(SoundEvents.BEACON_POWER_SELECT, 2, .7f);
            sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 2, .5f);
        }
        if (tickCount == INF_DRAW) {
            sound(SoundEvents.BEACON_ACTIVATE, 2.5f, .6f);
        }
        float each = power * (operator() == Operator.DIV ? .3f : .5f);
        for (int i = 0; i < count(); i++) {
            if (tickCount == impactTime(i)) {
                Vec3 at = impactAt(i);
                for (LivingEntity e : enemies(at.add(0, 1, 0), 2.2)) {
                    hurt(e, each);
                }
                level().playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 1.2f, 1.4f + .4f * i / count());
                SpellUtil.particles(level(), ParticleTypes.END_ROD, at.x, at.y + .5, at.z, 6, .3, .3, .3, .1);
            }
        }
        if (tickCount == dischargeTime() && discharge() > 0) {
            Vec3 c = position().add(0, 1, 0);
            sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 3, .7f);
            sound(SoundEvents.GENERIC_EXPLODE.value(), 2.5f, .7f);
            for (LivingEntity e : enemies(c, getSize())) {
                hurt(e, power * discharge());
                Vec3 out = e.position().subtract(position()).multiply(1, 0, 1);
                out = out.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : out.normalize();
                e.setDeltaMovement(out.scale(.9).add(0, .6, 0));
                e.hurtMarked = true;
            }
            SpellUtil.particles(level(), ParticleTypes.END_ROD, c.x, c.y, c.z, 60, getSize() * .4, 2, getSize() * .4, .35);
            SpellUtil.cameraShake(level(), c, 20, getSize() * 5);
            flash();
        }
    }
}
