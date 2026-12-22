package com.waylays.arcanes.entity.chronomancy;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.spells.SpellUtil;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Chronomancy's scenes, one entity for its four spells: clocks, hands, gears, hourglasses and circles of time, gold,
 * bronze and pale blue. A dial of time on the ground where time flows slower ({@link Kind#CHRONOS}); the caster's own
 * time quickened ({@link Kind#TEMPUS}); a rift in time opening, a wave running out of it that catches foes in a loop
 * ({@link Kind#RUPTURA}); remnants of the caster replaying their last moves, drawing foes away ({@link Kind#VESTIGIUM}).
 */
public class ChronomancyScene extends SpellEffectEntity {
    public enum Kind { CHRONOS, TEMPUS, RUPTURA, VESTIGIUM }

    /** Ruptura: how long the rift takes to open, how fast its wave runs; how long a foe stays in its loop, how often it is put back. */
    public static final int RIFT_OPEN = 14, LOOP_TIME = 60, LOOP_EVERY = 15;
    public static final float WAVE_SPEED = .9f;
    /** Vestigium: how far apart (ticks) its remnants are, how often foes are turned from the caster. */
    public static final int REMNANT_GAP = 8, CONFUSE_EVERY = 30;
    private static final ResourceLocation TEMPUS_ID = ArcanesOublies.id("tempus");

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(ChronomancyScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(ChronomancyScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SIZE = SynchedEntityData.defineId(ChronomancyScene.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> DATA_AIM = SynchedEntityData.defineId(ChronomancyScene.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> DATA_GUARD = SynchedEntityData.defineId(ChronomancyScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_COUNT = SynchedEntityData.defineId(ChronomancyScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_FLASH = SynchedEntityData.defineId(ChronomancyScene.class, EntityDataSerializers.INT);

    @Nullable
    private AbstractSpell spell;
    private float power = 1;
    private int strikes;
    /** Ruptura: the foes struck, and where (and until when) they are held in its loop. */
    private final Set<Integer> struck = new HashSet<>();
    private final Map<Integer, Vec3> anchors = new HashMap<>();
    private final Map<Integer, Integer> loopUntil = new HashMap<>();
    /** Vestigium: where the caster has been, the last ticks (server). */
    private final Deque<Vec3> trail = new ArrayDeque<>();

    public ChronomancyScene(EntityType<? extends ChronomancyScene> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    private static ChronomancyScene make(Level level, @Nullable LivingEntity caster, @Nullable AbstractSpell spell, Kind kind, Vec3 at, float size, int life) {
        ChronomancyScene s = new ChronomancyScene(ModEntities.CHRONOMANCY_SCENE.get(), level);
        s.setOwner(caster);
        s.spell = spell;
        s.entityData.set(DATA_KIND, kind.ordinal());
        s.entityData.set(DATA_LIFE, life);
        s.entityData.set(DATA_SIZE, size);
        s.moveTo(at.x, at.y, at.z, caster == null ? 0 : caster.getYRot(), 0);
        return s;
    }

    /** Chronos: a dial of slowed time at {@code at}, {@code radius} wide, for {@code life} ticks. */
    public static ChronomancyScene chronos(Level level, @Nullable LivingEntity caster, @Nullable AbstractSpell spell, Vec3 at, float radius, int life) {
        ChronomancyScene s = make(level, caster, spell, Kind.CHRONOS, at, radius, life);
        level.addFreshEntity(s);
        return s;
    }

    /** Tempus: {@code caster}'s own time quickened for {@code life} ticks, Speed of level {@code speed} (0 = I). */
    public static ChronomancyScene tempus(Level level, LivingEntity caster, @Nullable AbstractSpell spell, int life, int speed) {
        ChronomancyScene s = make(level, caster, spell, Kind.TEMPUS, caster.position(), 1.6f, life);
        s.entityData.set(DATA_GUARD, caster.getId());
        s.entityData.set(DATA_COUNT, speed);
        level.addFreshEntity(s);
        caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, life, speed, false, false, true));
        caster.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, life, 1, false, false, true));
        caster.addEffect(new MobEffectInstance(MobEffects.JUMP, life, 0, false, false, true));
        AttributeInstance attack = caster.getAttribute(Attributes.ATTACK_SPEED);
        if (attack != null) {
            attack.removeModifier(TEMPUS_ID);
            attack.addTransientModifier(new AttributeModifier(TEMPUS_ID, .6, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
        return s;
    }

    /** Ruptura: a rift at {@code at} facing {@code aim}, its wave running {@code range} blocks, striking for {@code power}. */
    public static ChronomancyScene ruptura(Level level, @Nullable LivingEntity caster, @Nullable AbstractSpell spell, Vec3 at, Vec3 aim, float range, float power) {
        int life = RIFT_OPEN + (int) Math.ceil(range / WAVE_SPEED) + LOOP_TIME + 5;
        ChronomancyScene s = make(level, caster, spell, Kind.RUPTURA, at, range, life);
        s.power = power;
        Vec3 d = aim.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : aim.normalize();
        s.entityData.set(DATA_AIM, new Vector3f((float) d.x, (float) d.y, (float) d.z));
        level.addFreshEntity(s);
        return s;
    }

    /** Vestigium: {@code count} remnants of {@code caster} for {@code life} ticks. */
    public static ChronomancyScene vestigium(Level level, LivingEntity caster, @Nullable AbstractSpell spell, int life, int count) {
        ChronomancyScene s = make(level, caster, spell, Kind.VESTIGIUM, caster.position(), 1, life);
        s.entityData.set(DATA_GUARD, caster.getId());
        s.entityData.set(DATA_COUNT, count);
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
        builder.define(DATA_GUARD, -1);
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

    public int guardId() {
        return this.entityData.get(DATA_GUARD);
    }

    public int count() {
        return this.entityData.get(DATA_COUNT);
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

    /** Ruptura: how far its wave has run at {@code age} (negative while the rift opens). */
    public float waveAt(float age) {
        return (age - RIFT_OPEN) * WAVE_SPEED;
    }

    /** Ruptura: whether {@code e} is held in its loop now, and where. */
    @Nullable
    public Vec3 anchorOf(Entity e) {
        Integer until = loopUntil.get(e.getId());
        return until != null && tickCount <= until ? anchors.get(e.getId()) : null;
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
        Kind kind = getKind();
        if (kind == Kind.TEMPUS || kind == Kind.VESTIGIUM) {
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
        switch (kind) {
            case CHRONOS -> chronos();
            case TEMPUS -> tempus();
            case RUPTURA -> ruptura();
            case VESTIGIUM -> vestigium();
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (getKind() == Kind.TEMPUS && !level().isClientSide && level().getEntity(guardId()) instanceof LivingEntity g) {
            AttributeInstance attack = g.getAttribute(Attributes.ATTACK_SPEED);
            if (attack != null) {
                attack.removeModifier(TEMPUS_ID);
            }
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

    private boolean friendly(@Nullable Entity owner) {
        LivingEntity caster = getLivingOwner();
        return owner == caster || owner != null && caster != null && SpellUtil.isAlly(caster, owner);
    }

    /** Chronos: foes inside crawl and react late; what is thrown through it creeps. */
    private void chronos() {
        Vec3 c = position();
        float r = getSize();
        if (tickCount == 1) {
            sound(SoundEvents.BEACON_ACTIVATE, 1.4f, .6f);
        }
        if (tickCount % 20 == 0) {
            sound(SoundEvents.COMPARATOR_CLICK, 1.2f, .5f);
        }
        if (tickCount % 5 == 0) {
            for (LivingEntity e : enemies(c.add(0, 1, 0), r + 1)) {
                if (Math.hypot(e.getX() - c.x, e.getZ() - c.z) <= r && Math.abs(e.getY() - c.y) < 4) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 3, false, true, true));
                    e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 20, 2, false, true, true));
                    e.setDeltaMovement(e.getDeltaMovement().scale(.5));
                    e.hurtMarked = true;
                }
            }
        }
        for (Projectile p : level().getEntitiesOfClass(Projectile.class, new AABB(c, c).inflate(r, 4, r))) {
            if (!friendly(p.getOwner()) && Math.hypot(p.getX() - c.x, p.getZ() - c.z) <= r && p.getDeltaMovement().lengthSqr() > .01) {
                p.setDeltaMovement(p.getDeltaMovement().scale(.82));
                p.hurtMarked = true;
            }
        }
    }

    /** Tempus: the caster's quickened time (the effects given at the cast); a tick of a clock now and then. */
    private void tempus() {
        Entity guard = level().getEntity(guardId());
        if (!(guard instanceof LivingEntity) || !guard.isAlive()) {
            discard();
            return;
        }
        if (tickCount == 1) {
            sound(SoundEvents.BEACON_POWER_SELECT, 1.2f, 1.8f);
        }
        if (tickCount % 10 == 0) {
            sound(SoundEvents.COMPARATOR_CLICK, .6f, 2);
        }
    }

    /** Ruptura: the rift opens; its wave runs out, striking the foes it meets and catching them in its loop. */
    private void ruptura() {
        Vec3 o = position();
        Vec3 d = aim();
        if (tickCount == 1) {
            sound(SoundEvents.AMETHYST_CLUSTER_BREAK, 1.6f, .6f);
            sound(SoundEvents.BEACON_POWER_SELECT, 1.4f, .5f);
        }
        if (tickCount == RIFT_OPEN) {
            sound(SoundEvents.WARDEN_SONIC_BOOM, 1.2f, 1.6f);
            flash();
        }
        float front = waveAt(tickCount);
        if (front >= 0 && front <= getSize() + 1) {
            Vec3 at = o.add(d.scale(front));
            for (LivingEntity e : enemies(at.add(0, 1, 0), 4)) {
                if (struck.contains(e.getId())) {
                    continue;
                }
                Vec3 rel = e.position().subtract(o);
                double along = rel.dot(d), side = Math.abs(rel.x * d.z - rel.z * d.x);
                if (Math.abs(along - front) < 1.4 && side < 2.6) {
                    struck.add(e.getId());
                    hurt(e, power);
                    anchors.put(e.getId(), e.position());
                    loopUntil.put(e.getId(), tickCount + LOOP_TIME);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, LOOP_TIME, 1, false, true, true));
                    flash();
                }
            }
        }
        // The loop: those struck are put back where it struck them, again and again
        if (tickCount % LOOP_EVERY == 0) {
            for (Map.Entry<Integer, Vec3> a : anchors.entrySet()) {
                Entity e = level().getEntity(a.getKey());
                Integer until = loopUntil.get(a.getKey());
                if (e == null || !e.isAlive() || until == null || tickCount > until) {
                    continue;
                }
                Vec3 back = a.getValue();
                if (e.position().distanceToSqr(back) > .25) {
                    SpellUtil.particles(level(), ParticleTypes.END_ROD, e.getX(), e.getY() + 1, e.getZ(), 8, .3, .5, .3, .05);
                    e.teleportTo(back.x, back.y, back.z);
                    e.setDeltaMovement(Vec3.ZERO);
                    e.hurtMarked = true;
                    level().playSound(null, back.x, back.y, back.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, .6f, 1.8f);
                }
            }
        }
    }

    /** Vestigium: where the caster goes is kept; foes set on the caster are turned away, after where the caster was. */
    private void vestigium() {
        Entity guard = level().getEntity(guardId());
        if (!(guard instanceof LivingEntity g) || !g.isAlive()) {
            discard();
            return;
        }
        trail.addFirst(g.position());
        while (trail.size() > REMNANT_GAP * (count() + 1)) {
            trail.removeLast();
        }
        if (tickCount == 1) {
            sound(SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.4f, .8f);
        }
        if (tickCount == 1 || tickCount % CONFUSE_EVERY == 0) {
            Vec3[] past = trail.toArray(new Vec3[0]);
            for (Mob m : level().getEntitiesOfClass(Mob.class, g.getBoundingBox().inflate(16), m -> m.getTarget() == g)) {
                m.setTarget(null);
                Vec3 to = past[Math.min(past.length - 1, REMNANT_GAP * (1 + (int) (hash(m.getId() + tickCount) * count())))];
                m.getNavigation().moveTo(to.x, to.y, to.z, 1.1);
            }
        }
    }
}
