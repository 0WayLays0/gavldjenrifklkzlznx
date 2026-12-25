package com.waylays.arcanes.entity;

import com.waylays.arcanes.spells.SpellUtil;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * A spell at work, for a school whose spells are all kinds of one scene ({@code K}): who cast it, on whom, since when, at what stage, and what its renderer
 * needs to draw it. Both sides of the game can ask which scenes there are about someone ({@link #of}, {@link #on}).
 */
public abstract class KindScene<K extends Enum<K>> extends SpellEffectEntity {
    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(KindScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(KindScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BORN = SynchedEntityData.defineId(KindScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_CASTER = SynchedEntityData.defineId(KindScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TARGET = SynchedEntityData.defineId(KindScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> DATA_AIM = SynchedEntityData.defineId(KindScene.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_END = SynchedEntityData.defineId(KindScene.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> DATA_ACTED = SynchedEntityData.defineId(KindScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_COUNT = SynchedEntityData.defineId(KindScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(KindScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TURNED = SynchedEntityData.defineId(KindScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SIZE = SynchedEntityData.defineId(KindScene.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_SEED = SynchedEntityData.defineId(KindScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<CompoundTag> DATA_MORE = SynchedEntityData.defineId(KindScene.class, EntityDataSerializers.COMPOUND_TAG);
    /** All there are, each side of the game with its own list (they live on two threads). */
    private static final List<WeakReference<KindScene<?>>> SERVER = new ArrayList<>(), CLIENT = new ArrayList<>();

    @Nullable
    protected AbstractSpell spell;
    protected float power = 1;
    private boolean known;

    protected KindScene(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** Its kinds, in order. */
    protected abstract K[] kinds();

    /** Sets it to work at {@code at}. */
    protected void begin(LivingEntity caster, @Nullable AbstractSpell spell, K kind, Vec3 at, int life, float power, @Nullable LivingEntity target) {
        setOwner(caster);
        this.spell = spell;
        this.power = power;
        this.entityData.set(DATA_KIND, kind.ordinal());
        this.entityData.set(DATA_LIFE, life);
        this.entityData.set(DATA_BORN, now());
        this.entityData.set(DATA_TURNED, now());
        this.entityData.set(DATA_CASTER, caster.getId());
        this.entityData.set(DATA_TARGET, target == null ? -1 : target.getId());
        this.entityData.set(DATA_SEED, level().random.nextInt(1 << 20));
        moveTo(at.x, at.y, at.z, 0, 0);
        know();
        level().addFreshEntity(this);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, 0);
        builder.define(DATA_LIFE, 40);
        builder.define(DATA_BORN, 0);
        builder.define(DATA_CASTER, -1);
        builder.define(DATA_TARGET, -1);
        builder.define(DATA_AIM, new Vector3f(0, 0, 1));
        builder.define(DATA_END, new Vector3f());
        builder.define(DATA_ACTED, -1000);
        builder.define(DATA_COUNT, 0);
        builder.define(DATA_STATE, 0);
        builder.define(DATA_TURNED, 0);
        builder.define(DATA_SIZE, 1f);
        builder.define(DATA_SEED, 0);
        builder.define(DATA_MORE, new CompoundTag());
    }

    // ---------------------------------------------------------------- which there are

    private void know() {
        if (!known) {
            known = true;
            (level().isClientSide ? CLIENT : SERVER).add(new WeakReference<>(this));
        }
    }

    /** Every scene of {@code type} in {@code level} that {@code which} takes. */
    public static <S extends KindScene<?>> List<S> all(Class<S> type, Level level, Predicate<S> which) {
        List<WeakReference<KindScene<?>>> all = level.isClientSide ? CLIENT : SERVER;
        List<S> out = List.of();
        for (int i = all.size() - 1; i >= 0; i--) {
            KindScene<?> s = all.get(i).get();
            if (s == null || s.isRemoved()) {
                all.remove(i);
            } else if (type.isInstance(s) && s.level() == level && which.test(type.cast(s))) {
                if (out.isEmpty()) {
                    out = new ArrayList<>();
                }
                out.add(type.cast(s));
            }
        }
        return out;
    }

    /** The last scene of {@code kind} {@code caster} has at work. */
    @Nullable
    public static <K extends Enum<K>, S extends KindScene<K>> S of(Class<S> type, LivingEntity caster, K kind) {
        return first(all(type, caster.level(), s -> s.getKind() == kind && s.casterId() == caster.getId()));
    }

    /** The last scene of {@code kind} at work on {@code target}. */
    @Nullable
    public static <K extends Enum<K>, S extends KindScene<K>> S on(Class<S> type, LivingEntity target, K kind) {
        return first(all(type, target.level(), s -> s.getKind() == kind && s.targetId() == target.getId()));
    }

    @Nullable
    private static <S> S first(List<S> all) {
        return all.isEmpty() ? null : all.get(0);
    }

    // ---------------------------------------------------------------- what is known of it

    public K getKind() {
        K[] all = kinds();
        return all[Mth.clamp(this.entityData.get(DATA_KIND), 0, all.length - 1)];
    }

    private int now() {
        return (int) level().getGameTime();
    }

    public int getLife() {
        return this.entityData.get(DATA_LIFE);
    }

    /** It ends {@code ticks} from now. */
    protected void endIn(int ticks) {
        this.entityData.set(DATA_LIFE, (int) age(0) + ticks);
    }

    public float age(float partialTicks) {
        return now() - this.entityData.get(DATA_BORN) + partialTicks;
    }

    public int casterId() {
        return this.entityData.get(DATA_CASTER);
    }

    public int targetId() {
        return this.entityData.get(DATA_TARGET);
    }

    @Nullable
    protected LivingEntity living(int id) {
        return id >= 0 && level().getEntity(id) instanceof LivingEntity e ? e : null;
    }

    /** It is about {@code e} from now on. */
    protected void retarget(LivingEntity e) {
        this.entityData.set(DATA_TARGET, e.getId());
    }

    @Nullable
    public LivingEntity caster() {
        return living(casterId());
    }

    @Nullable
    public LivingEntity target() {
        return living(targetId());
    }

    public Vec3 aim() {
        return new Vec3(this.entityData.get(DATA_AIM));
    }

    protected void aim(Vec3 way) {
        this.entityData.set(DATA_AIM, (way.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : way.normalize()).toVector3f());
    }

    public Vec3 end() {
        return new Vec3(this.entityData.get(DATA_END));
    }

    protected void end(Vec3 at) {
        this.entityData.set(DATA_END, at.toVector3f());
    }

    public int count() {
        return this.entityData.get(DATA_COUNT);
    }

    protected void count(int n) {
        this.entityData.set(DATA_COUNT, n);
    }

    /** Something happened: seen by {@link #sinceAct}. */
    protected void act() {
        this.entityData.set(DATA_ACTED, now());
    }

    public float sinceAct(float partialTicks) {
        return now() - this.entityData.get(DATA_ACTED) + partialTicks;
    }

    /** At what stage of its work it is. */
    public int state() {
        return this.entityData.get(DATA_STATE);
    }

    protected void state(int s) {
        this.entityData.set(DATA_STATE, s);
        this.entityData.set(DATA_TURNED, now());
    }

    public float sinceState(float partialTicks) {
        return now() - this.entityData.get(DATA_TURNED) + partialTicks;
    }

    public float size() {
        return this.entityData.get(DATA_SIZE);
    }

    protected void size(float s) {
        this.entityData.set(DATA_SIZE, s);
    }

    public int seed() {
        return this.entityData.get(DATA_SEED);
    }

    /** What else its renderer needs. */
    public CompoundTag more() {
        return this.entityData.get(DATA_MORE);
    }

    protected void more(CompoundTag tag) {
        this.entityData.set(DATA_MORE, tag, true);
    }

    /** How open it is: it opens in {@code in} ticks, shuts in {@code out}. */
    public float shown(float partialTicks, float in, float out) {
        float age = age(partialTicks), left = getLife() - age;
        return Mth.clamp(Math.min(age / in, left / out), 0, 1);
    }

    // ---------------------------------------------------------------- helpers

    protected void sound(Vec3 at, SoundEvent sound, float volume, float pitch) {
        level().playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    protected boolean hurt(LivingEntity e, float amount) {
        return spell != null ? DamageSources.applyDamage(e, amount, SpellUtil.damageSource(spell, this, getLivingOwner())) : e.hurt(level().damageSources().magic(), amount);
    }

    protected boolean ally(Entity e) {
        return SpellUtil.isAlly(getOwner(), e);
    }

    protected List<LivingEntity> enemies(double radius, Vec3 at) {
        return SpellUtil.enemiesAround(level(), at, radius, getLivingOwner(), e -> !e.isSpectator());
    }

    protected List<LivingEntity> allies(double radius, Vec3 at) {
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius), e -> e.isAlive() && !e.isSpectator() && ally(e) && e.position().distanceToSqr(at) <= radius * radius);
    }

    /** The one {@code who} takes that {@code caster} looks at, within {@code range}: the nearest to the line of their eyes, nothing in between. */
    @Nullable
    public static LivingEntity looked(LivingEntity caster, double range, Predicate<LivingEntity> who) {
        Vec3 eye = caster.getEyePosition(), look = caster.getLookAngle();
        LivingEntity best = null;
        double least = Double.MAX_VALUE;
        for (LivingEntity e : caster.level().getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(range), x -> x != caster && x.isAlive() && !x.isSpectator() && who.test(x))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double along = to.dot(look), off = to.subtract(look.scale(along)).length() - e.getBbWidth() * .5;
            if (along > 0 && along <= range && off < .5 + along * .06 && off < least && caster.hasLineOfSight(e)) {
                least = off;
                best = e;
            }
        }
        return best;
    }

    /** Where on the ground a gaze lands, {@code range} blocks away at most: under whoever it meets first, and not far behind them. */
    public static Vec3 aimed(LivingEntity caster, double range) {
        Vec3 eye = caster.getEyePosition(), far = eye.add(caster.getLookAngle().scale(range));
        LivingEntity met = null;
        double least = Double.MAX_VALUE;
        for (LivingEntity e : caster.level().getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(range), x -> x != caster && x.isAlive() && !x.isSpectator())) {
            Vec3 on = e.getBoundingBox().inflate(.3).clip(eye, far).orElse(null);
            if (on != null && on.distanceToSqr(eye) < least && caster.hasLineOfSight(e)) {
                least = on.distanceToSqr(eye);
                met = e;
            }
        }
        return met == null ? SpellUtil.aimedGround(caster.level(), caster, range) : SpellUtil.groundAt(caster.level(), met.position().add(0, .1, 0), 4, 1);
    }

    // ---------------------------------------------------------------- its life

    /** Server: a tick of its work ({@code age} ticks old, {@code caster} there and alive). */
    protected abstract void work(LivingEntity caster, int age);

    /** Both sides, each tick. */
    protected void everywhere() {
    }

    /** Server: it has come to its end, of its own. */
    protected void finished(LivingEntity caster) {
    }

    /** Whether it goes on without whoever cast it. */
    protected boolean alone() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        know();
        everywhere();
        if (level().isClientSide || isRemoved()) {
            return;
        }
        LivingEntity caster = getLivingOwner();
        if (!alone() && (caster == null || !caster.isAlive() || caster.level() != level())) {
            discard();
            return;
        }
        if (age(0) >= getLife()) {
            finished(caster);
            discard();
            return;
        }
        work(caster, (int) age(0));
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 200 * 200;
    }
}
