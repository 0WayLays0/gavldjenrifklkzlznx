package com.waylays.arcanes.entity.teleport;

import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.nightmare.NightmareSpell;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Teleportation at work. Each spell is a kind of this scene: its renderer draws the kind, it does the kind's work as it ticks.
 * <ul>
 * <li>{@link Kind#STEP}: where the caster stepped from, and to ({@link #end}); both halves of them are seen for a moment.</li>
 * <li>{@link Kind#RIFT}: one of two torn gates; what goes into one comes out of the other.</li>
 * <li>{@link Kind#OUT}: a gate that swallows foes about the caster, then throws them out ahead in a gale.</li>
 * <li>{@link Kind#HAND}: an arm through a small gate, that drags a foe back.</li>
 * <li>{@link Kind#EXCHANGE}: two who took each other's place.</li>
 * <li>{@link Kind#DROP}: a gate under a foe, another over them.</li>
 * <li>{@link Kind#MARK}: half of the caster, left where they will come back.</li>
 * </ul>
 */
public class TeleportScene extends SpellEffectEntity {
    public enum Kind { STEP, RIFT, OUT, HAND, EXCHANGE, DROP, MARK }

    /** How long a body is seen in two halves. */
    public static final int SPLIT = 11, STEP_LIFE = 20;
    public static final int RIFT_WAITS = 300;
    public static final float RIFT_WIDE = 1.05f, RIFT_TALL = 1.55f;
    public static final int OUT_LIFE = 56, OUT_OPENS = 7;
    public static final float GALE_FAR = 16;
    /** The hand: when it has them, when they are drawn through. */
    public static final int HAND_GRIPS = 9, HAND_DRAWS = 15, HAND_LIFE = 30;
    public static final float HAND_FAR = 28;
    public static final int DROPS = 3, DROP_OPENS = 8, DROP_LIFE = 220;
    public static final float DROP_HIGH = 13, DROP_R = 1.35f;
    public static final int MARK_LIFE = 400;

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(TeleportScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(TeleportScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BORN = SynchedEntityData.defineId(TeleportScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_CASTER = SynchedEntityData.defineId(TeleportScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TARGET = SynchedEntityData.defineId(TeleportScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> DATA_AIM = SynchedEntityData.defineId(TeleportScene.class, EntityDataSerializers.VECTOR3);
    /** The other place. */
    private static final EntityDataAccessor<Vector3f> DATA_END = SynchedEntityData.defineId(TeleportScene.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> DATA_ACTED = SynchedEntityData.defineId(TeleportScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_COUNT = SynchedEntityData.defineId(TeleportScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SEED = SynchedEntityData.defineId(TeleportScene.class, EntityDataSerializers.INT);
    /** Server: what each caster has at work. */
    private static final Map<LivingEntity, Map<Kind, TeleportScene>> HERE = Collections.synchronizedMap(new WeakHashMap<>());
    /** Client: who was last cut in two, by which scene. */
    private static final Map<Integer, TeleportScene> CUT = new HashMap<>();

    @Nullable
    private AbstractSpell spell;
    private float power = 1;
    @Nullable
    private TeleportScene twin;
    /** Till when each may not go through again, by number. */
    private final Map<Integer, Integer> through = new HashMap<>();
    /** Since when its foe falls (its age). */
    private int fell;

    public TeleportScene(EntityType<? extends TeleportScene> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    private static TeleportScene spawn(Level level, LivingEntity caster, @Nullable AbstractSpell spell, Kind kind, Vec3 at, Vec3 end, Vec3 aim, int life, float power, @Nullable LivingEntity target) {
        TeleportScene s = new TeleportScene(ModEntities.TELEPORT_SCENE.get(), level);
        s.setOwner(caster);
        s.spell = spell;
        s.power = power;
        s.entityData.set(DATA_KIND, kind.ordinal());
        s.entityData.set(DATA_LIFE, life);
        s.entityData.set(DATA_BORN, (int) level.getGameTime());
        s.entityData.set(DATA_CASTER, caster.getId());
        s.entityData.set(DATA_TARGET, target == null ? -1 : target.getId());
        s.entityData.set(DATA_AIM, (aim.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : aim.normalize()).toVector3f());
        s.entityData.set(DATA_END, end.toVector3f());
        s.entityData.set(DATA_SEED, level.random.nextInt(1 << 20));
        s.moveTo(at.x, at.y, at.z, 0, 0);
        level.addFreshEntity(s);
        HERE.computeIfAbsent(caster, c -> new EnumMap<>(Kind.class)).put(kind, s);
        return s;
    }

    @Nullable
    private static TeleportScene of(LivingEntity caster, Kind kind) {
        Map<Kind, TeleportScene> has = HERE.get(caster);
        TeleportScene s = has == null ? null : has.get(kind);
        return s == null || s.isRemoved() || s.level() != caster.level() ? null : s;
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
        builder.define(DATA_SEED, 0);
    }

    // ---------------------------------------------------------------- what the renderer and the tests read

    public Kind getKind() {
        Kind[] all = Kind.values();
        return all[Mth.clamp(this.entityData.get(DATA_KIND), 0, all.length - 1)];
    }

    public int getLife() {
        return this.entityData.get(DATA_LIFE);
    }

    public Vec3 aim() {
        return new Vec3(this.entityData.get(DATA_AIM));
    }

    public Vec3 end() {
        return new Vec3(this.entityData.get(DATA_END));
    }

    public int seed() {
        return this.entityData.get(DATA_SEED);
    }

    public int acts() {
        return this.entityData.get(DATA_COUNT);
    }

    @Nullable
    private LivingEntity living(int id) {
        return id >= 0 && level().getEntity(id) instanceof LivingEntity e ? e : null;
    }

    @Nullable
    public LivingEntity caster() {
        return living(this.entityData.get(DATA_CASTER));
    }

    @Nullable
    public LivingEntity target() {
        return living(this.entityData.get(DATA_TARGET));
    }

    public float age(float partialTicks) {
        return (int) level().getGameTime() - this.entityData.get(DATA_BORN) + partialTicks;
    }

    public float sinceAct(float partialTicks) {
        return (int) level().getGameTime() - this.entityData.get(DATA_ACTED) + partialTicks;
    }

    /** How open it is: it opens in {@code in} ticks, shuts in {@code out}. */
    public float shown(float partialTicks, float in, float out) {
        float age = age(partialTicks), left = getLife() - age;
        return Mth.clamp(Math.min(age / in, left / out), 0, 1);
    }

    /** Client: how long ago {@code e} was cut in two (ticks); less than 0: they are whole. */
    public static float cut(LivingEntity e, float partialTicks) {
        TeleportScene s = CUT.get(e.getId());
        if (s == null) {
            return -1;
        }
        float t = s.level() == e.level() ? s.split(partialTicks) : SPLIT;
        if (t >= SPLIT) {
            CUT.remove(e.getId());
            return -1;
        }
        return t;
    }

    /** How long ago those it moves were cut in two. */
    public float split(float partialTicks) {
        return switch (getKind()) {
            case STEP, EXCHANGE -> age(partialTicks);
            case HAND -> age(partialTicks) - HAND_DRAWS;
            case MARK -> acts() > 0 ? sinceAct(partialTicks) : SPLIT;
            default -> SPLIT;
        };
    }

    // ---------------------------------------------------------------- helpers

    private void act() {
        this.entityData.set(DATA_ACTED, (int) level().getGameTime());
        this.entityData.set(DATA_COUNT, acts() + 1);
    }

    private static void sound(Level level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    private boolean hurt(LivingEntity e, float amount) {
        LivingEntity caster = getLivingOwner();
        return spell != null ? DamageSources.applyDamage(e, amount, SpellUtil.damageSource(spell, this, caster)) : e.hurt(level().damageSources().magic(), amount);
    }

    private List<LivingEntity> enemies(double radius, Vec3 at) {
        return SpellUtil.enemiesAround(level(), at, radius, getLivingOwner(), e -> !e.isSpectator());
    }

    private static void fling(LivingEntity e, Vec3 way) {
        e.setDeltaMovement(way);
        e.hurtMarked = true;
        e.hasImpulse = true;
    }

    private static Vec3 flat(Vec3 v) {
        Vec3 f = new Vec3(v.x, 0, v.z);
        return f.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : f.normalize();
    }

    /** Puts {@code e} there at once. */
    private static void move(Entity e, Vec3 to) {
        e.stopRiding();
        e.teleportTo(to.x, to.y, to.z);
        e.resetFallDistance();
    }

    /** Whether {@code e} has room to stand there. */
    private static boolean room(Entity e, Vec3 at) {
        return e.level().noCollision(e, e.getBoundingBox().move(at.subtract(e.position())).deflate(.01));
    }

    /** As far as {@code range} the way {@code e} looks, but no wall in between, and with room for them. */
    private static Vec3 landing(LivingEntity e, double range) {
        Vec3 eye = e.getEyePosition(), look = e.getLookAngle();
        HitResult hit = e.level().clip(new ClipContext(eye, eye.add(look.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e));
        for (double d = hit.getLocation().distanceTo(eye) - .2; d > 1; d -= .4) {
            Vec3 p = eye.add(look.scale(d));
            for (Vec3 at : new Vec3[]{SpellUtil.groundAt(e.level(), p.add(0, -.6, 0), 2, 2), p.add(0, -e.getEyeHeight(), 0), p}) {
                if (room(e, at)) {
                    return at;
                }
            }
        }
        return e.position();
    }

    /** What stands where a body is cut is cut too. */
    private void sever(Vec3 at) {
        for (LivingEntity e : enemies(2.1, at.add(0, 1, 0))) {
            hurt(e, power * .6f);
        }
    }

    // ---------------------------------------------------------------- the spells

    public static int reach(int spellLevel) {
        return 12 + 2 * spellLevel;
    }

    public static TeleportScene step(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        Vec3 from = caster.position(), to = landing(caster, reach(spellLevel));
        TeleportScene s = spawn(level, caster, spell, Kind.STEP, from, to, to.subtract(from), STEP_LIFE, power, null);
        move(caster, to);
        sound(level, from, ModSounds.TELEPORT_STEP.get(), 1.1f, 1);
        sound(level, to, ModSounds.TELEPORT_STEP.get(), 1.1f, 1.12f);
        s.sever(from);
        s.sever(to);
        return s;
    }

    public static int riftLife(int spellLevel) {
        return 500 + 100 * spellLevel;
    }

    /** The gate {@code caster} has opened that leads nowhere yet. */
    @Nullable
    public static TeleportScene open(LivingEntity caster) {
        TeleportScene s = of(caster, Kind.RIFT);
        return s == null || s.twin != null ? null : s;
    }

    /** A gate where {@code caster} looks, turned to them; {@code first}: the one it leads to, and is led to by. */
    public static TeleportScene rift(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, @Nullable TeleportScene first) {
        Vec3 at = SpellUtil.aimedGround(level, caster, 30);
        TeleportScene s = spawn(level, caster, spell, Kind.RIFT, at, at, flat(caster.position().subtract(at)), first == null ? RIFT_WAITS : riftLife(spellLevel), 1, null);
        sound(level, at, ModSounds.TELEPORT_OPEN.get(), 1.6f, first == null ? 1 : 1.12f);
        if (first != null) {
            s.twin = first;
            first.twin = s;
            for (TeleportScene g : List.of(s, first)) {
                g.entityData.set(DATA_END, g.twin.position().toVector3f());
                g.entityData.set(DATA_LIFE, (int) g.age(0) + riftLife(spellLevel));
                g.act();
            }
        }
        return s;
    }

    public static TeleportScene castOut(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        Vec3 look = caster.getLookAngle(), way = new Vec3(look.x, Mth.clamp(look.y, -.35, .6), look.z).normalize();
        Vec3 at = caster.position().add(flat(look).scale(2.1)).add(0, .1, 0);
        TeleportScene s = spawn(level, caster, spell, Kind.OUT, at, at, way, OUT_LIFE, power, null);
        sound(level, at, ModSounds.TELEPORT_OPEN.get(), 1.2f, 1.2f);
        return s;
    }

    @Nullable
    public static TeleportScene hand(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        LivingEntity foe = SpellUtil.aimedEnemy(level, caster, HAND_FAR);
        if (foe == null) {
            return null;
        }
        Vec3 to = flat(caster.position().subtract(foe.position()));
        TeleportScene s = spawn(level, caster, spell, Kind.HAND, caster.position(), foe.position().add(to.scale(foe.getBbWidth() / 2 + 1.25)), to.scale(-1), HAND_LIFE, power, foe);
        sound(level, caster.position(), ModSounds.TELEPORT_HAND.get(), 1.1f, 1);
        sound(level, foe.position(), ModSounds.TELEPORT_HAND.get(), 1.1f, .92f);
        return s;
    }

    @Nullable
    public static TeleportScene exchange(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        LivingEntity foe = SpellUtil.aimedEnemy(level, caster, HAND_FAR);
        if (foe == null || foe.isPassenger()) {
            return null;
        }
        Vec3 a = caster.position(), b = foe.position();
        TeleportScene s = spawn(level, caster, spell, Kind.EXCHANGE, a, b, b.subtract(a), STEP_LIFE, power, foe);
        move(caster, b);
        move(foe, a);
        sound(level, a, ModSounds.TELEPORT_EXCHANGE.get(), 1.2f, 1);
        sound(level, b, ModSounds.TELEPORT_EXCHANGE.get(), 1.2f, 1.06f);
        s.hurt(foe, power * .6f);
        foe.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0, false, false, true));
        foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 2, false, false, true));
        return s;
    }

    @Nullable
    public static TeleportScene drop(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        LivingEntity foe = SpellUtil.aimedEnemy(level, caster, HAND_FAR);
        if (foe == null) {
            return null;
        }
        Vec3 at = SpellUtil.groundAt(level, foe.position(), 6, 1), head = at.add(0, foe.getBbHeight(), 0);
        double high = level.clip(new ClipContext(head, head.add(0, DROP_HIGH, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, foe)).getLocation().y - at.y;
        TeleportScene s = spawn(level, caster, spell, Kind.DROP, at, at.add(0, Math.max(foe.getBbHeight() + 1.5, high - .3), 0), new Vec3(0, 1, 0), DROP_LIFE, power, foe);
        sound(level, at, ModSounds.TELEPORT_OPEN.get(), 1.4f, .85f);
        return s;
    }

    /** The place {@code caster} can go back to. */
    @Nullable
    public static TeleportScene mark(LivingEntity caster) {
        TeleportScene s = of(caster, Kind.MARK);
        return s == null || s.acts() > 0 ? null : s;
    }

    public static TeleportScene mark(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        TeleportScene s = spawn(level, caster, spell, Kind.MARK, caster.position(), caster.position(), caster.getLookAngle(), MARK_LIFE, power, null);
        sound(level, s.position(), ModSounds.TELEPORT_MARK.get(), 1.2f, 1);
        return s;
    }

    public void goBack(LivingEntity caster) {
        Vec3 from = caster.position();
        this.entityData.set(DATA_END, from.toVector3f());
        act();
        this.entityData.set(DATA_LIFE, (int) age(0) + STEP_LIFE);
        move(caster, position());
        sound(level(), from, ModSounds.TELEPORT_STEP.get(), 1.1f, .9f);
        sound(level(), position(), ModSounds.TELEPORT_MARK.get(), 1.2f, 1.3f);
        sever(from);
        sever(position());
    }

    // ---------------------------------------------------------------- each tick

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            float t = split(0);
            if (t >= 0 && t < SPLIT) {
                if (getKind() != Kind.HAND) {
                    CUT.put(this.entityData.get(DATA_CASTER), this);
                }
                if (getKind() == Kind.HAND || getKind() == Kind.EXCHANGE) {
                    CUT.put(this.entityData.get(DATA_TARGET), this);
                }
            }
            return;
        }
        LivingEntity caster = getLivingOwner();
        if (caster == null || !caster.isAlive() || caster.level() != level() || age(0) > getLife()) {
            discard();
            return;
        }
        int age = (int) age(0);
        switch (getKind()) {
            case RIFT -> {
                if (twin != null && twin.isRemoved()) {
                    discard();
                } else if (twin != null && age > 6) {
                    letThrough();
                }
            }
            case OUT -> gale(caster, age);
            case HAND -> reachFor(caster, age);
            case DROP -> fallAgain(age);
            default -> {
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        LivingEntity caster = level().isClientSide || isRemoved() ? null : getLivingOwner();
        super.remove(reason);
        if (caster != null) {
            if (getKind() == Kind.MARK) {
                NightmareSpell.closeRecast("point_of_return", caster);
            } else if (getKind() == Kind.RIFT && twin == null) {
                NightmareSpell.closeRecast("twin_rifts", caster);
            }
            LivingEntity foe = target();
            if (foe != null && getKind() == Kind.DROP) {
                foe.removeEffect(ModEffects.STUNNED);
            }
        }
    }

    /** Whatever goes into one gate comes out of the other as fast, the way that one faces. */
    private void letThrough() {
        int now = (int) level().getGameTime();
        through.values().removeIf(t -> t < now);
        Vec3 way = aim(), mid = position().add(0, RIFT_TALL, 0), out = twin.aim();
        for (Entity e : level().getEntities(this, new AABB(mid, mid).inflate(1.6, 1.7, 1.6), e -> !(e instanceof SpellEffectEntity) && !e.isSpectator() && !e.isPassenger() && e.isAlive())) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(mid), step = e.getDeltaMovement();
            double off = Math.abs(to.dot(way)), aside = to.subtract(way.scale(to.dot(way))).horizontalDistance();
            if (through.containsKey(e.getId()) || aside > RIFT_WIDE || off > .45 + Math.min(1.2, Math.abs(step.dot(way)) * .6) || e.getBbWidth() > 3) {
                continue;
            }
            double fast = Math.max(.32, step.length());
            Vec3 at = twin.position().add(out.scale(.6 + e.getBbWidth() / 2));
            at = e instanceof LivingEntity ? at.add(0, .05, 0) : at.add(0, Mth.clamp(e.getY() - getY(), .3, 2.6), 0);
            through.put(e.getId(), now + 22);
            twin.through.put(e.getId(), now + 22);
            move(e, at);
            Vec3 goes = out.scale(e instanceof Projectile ? fast : Math.min(fast, 1.6)).add(0, e instanceof Projectile ? 0 : Math.max(0, step.y * .4), 0);
            e.setDeltaMovement(goes);
            e.hurtMarked = true;
            for (TeleportScene g : List.of(this, twin)) {
                g.act();
                sound(level(), g.position(), ModSounds.TELEPORT_PASS.get(), 1, .95f + random.nextFloat() * .1f);
            }
        }
    }

    private void gale(LivingEntity caster, int age) {
        Vec3 way = aim(), mouth = position().add(0, 1.3, 0);
        if (age == OUT_OPENS) {
            // Those about the caster are swallowed, and thrown out ahead
            for (LivingEntity e : enemies(4.5, caster.position().add(0, 1, 0))) {
                hurt(e, power * .9f);
                Vec3 at = position().add(way.scale(1 + e.getBbWidth() / 2));
                if (e.getBbWidth() < 2.5 && room(e, at)) {
                    move(e, at);
                }
                fling(e, way.scale(2.1).add(0, .35, 0));
            }
            act();
            sound(level(), mouth, ModSounds.TELEPORT_GALE.get(), 1.9f, 1);
            SpellUtil.cameraShake(level(), mouth, 8, 14);
        }
        if (age <= OUT_OPENS || age > OUT_LIFE - 8) {
            return;
        }
        for (Entity e : level().getEntities(this, new AABB(mouth, mouth.add(way.scale(GALE_FAR))).inflate(4), e -> e.isAlive() && (e instanceof Projectile || e instanceof LivingEntity) && e != caster)) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(mouth);
            double far = to.dot(way);
            if (far < 0 || far > GALE_FAR || to.subtract(way.scale(far)).length() > 1.2 + far * .42) {
                continue;
            }
            if (e instanceof LivingEntity foe) {
                if (SpellUtil.isAlly(caster, foe) || foe.isSpectator()) {
                    continue;
                }
                double hold = 1 - .7 * Math.min(1, foe.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE));
                Vec3 step = foe.getDeltaMovement().add(way.scale(.17 * hold * (1 - .5 * far / GALE_FAR))).add(0, .035 * hold, 0);
                fling(foe, step.length() > 1.5 ? step.normalize().scale(1.5) : step);
                foe.resetFallDistance();
                if (age % 8 == 0) {
                    hurt(foe, power * .16f);
                }
            } else if (e instanceof Projectile p && p.getOwner() != caster) {
                p.setDeltaMovement(p.getDeltaMovement().add(way.scale(.35)));
                p.hurtMarked = true;
            }
        }
    }

    private void reachFor(LivingEntity caster, int age) {
        LivingEntity foe = target();
        if (foe == null || !foe.isAlive() || foe.level() != level()) {
            if (age < HAND_DRAWS) {
                discard();
            }
            return;
        }
        if (age < HAND_GRIPS) {
            // The gate stays beside them
            this.entityData.set(DATA_END, foe.position().subtract(aim().scale(foe.getBbWidth() / 2 + 1.25)).toVector3f());
        } else if (age == HAND_GRIPS) {
            act();
            foe.addEffect(new MobEffectInstance(ModEffects.STUNNED, HAND_DRAWS - HAND_GRIPS + 24, 0, false, false, true));
        } else if (age == HAND_DRAWS) {
            Vec3 ahead = flat(caster.getLookAngle()), to = caster.position();
            for (double d = 1.4 + foe.getBbWidth() / 2; d > .4; d -= .3) {
                Vec3 at = caster.position().add(ahead.scale(d));
                if (room(foe, at)) {
                    to = at;
                    break;
                }
            }
            move(foe, to);
            fling(foe, Vec3.ZERO);
            hurt(foe, power * .9f);
            sound(level(), to, ModSounds.TELEPORT_PASS.get(), 1.4f, .8f);
        }
    }

    private void fallAgain(int age) {
        LivingEntity foe = target();
        if (foe == null || !foe.isAlive() || foe.level() != level()) {
            discard();
            return;
        }
        foe.resetFallDistance();
        if (age < DROP_OPENS || acts() > DROPS) {
            return;
        }
        boolean first = acts() == 0;
        if (first) {
            foe.addEffect(new MobEffectInstance(ModEffects.STUNNED, DROP_LIFE, 0, false, false, true));
        }
        if (!first && age - fell < 5 || !first && foe.getY() > getY() + .6 && age - fell < 45) {
            return;
        }
        if (!first) {
            hurt(foe, power * (acts() == DROPS ? .9f : .45f));
        }
        act();
        fell = age;
        if (acts() > DROPS) {
            // No gate under them the last time
            foe.removeEffect(ModEffects.STUNNED);
            foe.addEffect(new MobEffectInstance(ModEffects.STUNNED, 20, 0, false, false, true));
            this.entityData.set(DATA_LIFE, age + 14);
            sound(level(), position(), ModSounds.NIGHTMARE_COLLAPSE.get(), 1.4f, .8f);
            SpellUtil.cameraShake(level(), position(), 8, 12);
            return;
        }
        move(foe, end().add(0, -foe.getBbHeight() - .2, 0));
        fling(foe, new Vec3(0, -.7, 0));
        sound(level(), position(), ModSounds.TELEPORT_PASS.get(), 1, .85f);
        sound(level(), end(), ModSounds.TELEPORT_DROP.get(), 1.4f, .9f + .1f * acts());
    }
}
