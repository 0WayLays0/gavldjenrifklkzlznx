package com.waylays.arcanes.entity.fists;

import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.spells.SpellUtil;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A spell of the Spirit Fists at work: hands of jade spirit, studded with crystals, thrust out of swirling violet
 * portals (drawn by {@code FistSceneRenderer}). None summons anything.
 * <ul>
 * <li>{@link Kind#JAB}, Spirit Jab: a fist bursts out of a portal beside the caster and punches straight ahead, striking
 * the first creature in its way and throwing it back.</li>
 * <li>{@link Kind#BARRAGE}, Portal Barrage: portals open all round a spot, one fist after another punching in from them
 * at whoever is there.</li>
 * <li>{@link Kind#UPHEAVAL}, Upheaval Gate: a portal opens on the ground and a fist uppercuts out of it, throwing those
 * above into the air.</li>
 * <li>{@link Kind#PALM}, Crushing Palm: an open hand slams down out of a portal above a spot, crushing and slowing those
 * under it.</li>
 * <li>{@link Kind#GRASP}, Jade Grasp: a hand rises out of a rune circle under a creature and closes on it, holds it,
 * squeezing, then crushes it.</li>
 * <li>{@link Kind#GUARDIANS}, Guardian Fists: two fists hover at the caster's shoulders and punch whoever comes near.</li>
 * <li>{@link Kind#COLOSSUS}, Colossus Descent: a colossal fist falls out of a portal in the sky onto a spot, and the
 * ground bursts round it.</li>
 * </ul>
 */
public class FistScene extends SpellEffectEntity {
    public enum Kind { JAB, BARRAGE, UPHEAVAL, PALM, GRASP, GUARDIANS, COLOSSUS }

    /** Spirit Jab: how far the fist reaches, how fast, how near its knuckles one is struck, how long at most. */
    public static final float JAB_REACH = 12, JAB_SPEED = 1.5f, JAB_R = 1.2f;
    public static final int JAB_TIME = 24, JAB_BACK = 8;
    /** Portal Barrage: how far round the spot the portals open, how near the spot the punches strike, how many, how often. */
    public static final float BARRAGE_R = 3.2f, BARRAGE_HIT = 2.4f;
    /** Each punch's share of the spell's power (six punches: about twice the power in all). */
    public static final float BARRAGE_SHARE = .35f;
    public static final int BARRAGE_PUNCHES = 6, BARRAGE_EVERY = 4, BARRAGE_PUNCH = 6;
    /** Upheaval Gate: how wide the uppercut, when it comes, how long it is seen. */
    public static final float UPHEAVAL_R = 2.6f;
    public static final int UPHEAVAL_AT = 10, UPHEAVAL_TIME = 34;
    /** Crushing Palm: how wide, from how high, when it lands, how long it is seen, how long those under it are slowed. */
    public static final float PALM_R = 3.5f, PALM_HEIGHT = 7;
    public static final int PALM_AT = 12, PALM_TIME = 36, PALM_SLOW = 80;
    /** Jade Grasp: how far from the spot it finds a creature, how long it takes to close, to hold, to let go. */
    public static final float GRASP_FIND = 3;
    public static final int GRASP_CLOSE = 10, GRASP_HOLD = 60, GRASP_AFTER = 16, GRASP_SQUEEZE = 20;
    /** Guardian Fists: how far they reach, how long they stand guard, how often they punch, how long a punch is seen. */
    public static final float GUARD_REACH = 6;
    public static final int GUARD_TIME = 240, GUARD_EVERY = 16, GUARD_PUNCH = 8;
    /** Colossus Descent: how wide the blow, how high the portal, when it lands, how long it is seen. */
    public static final float COLOSSUS_R = 7, COLOSSUS_HEIGHT = 16;
    public static final int COLOSSUS_AT = 26, COLOSSUS_TIME = 64;

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(FistScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(FistScene.class, EntityDataSerializers.INT);
    /** The way it goes, or the last punch's: a unit vector. */
    private static final EntityDataAccessor<Vector3f> DATA_AIM = SynchedEntityData.defineId(FistScene.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> DATA_CASTER = SynchedEntityData.defineId(FistScene.class, EntityDataSerializers.INT);
    /** The creature held (Jade Grasp) or punched last (Guardian Fists), or -1. */
    private static final EntityDataAccessor<Integer> DATA_TARGET = SynchedEntityData.defineId(FistScene.class, EntityDataSerializers.INT);
    /** When it struck, landed or crushed: the game tick, or -1000. */
    private static final EntityDataAccessor<Integer> DATA_BURST = SynchedEntityData.defineId(FistScene.class, EntityDataSerializers.INT);
    /** Which guardian punched last (0 right, 1 left). */
    private static final EntityDataAccessor<Integer> DATA_SIDE = SynchedEntityData.defineId(FistScene.class, EntityDataSerializers.INT);
    /** How far the jab went before it struck or stopped (blocks). */
    private static final EntityDataAccessor<Float> DATA_REACH = SynchedEntityData.defineId(FistScene.class, EntityDataSerializers.FLOAT);
    /** Jade Grasp: when it lets go (ticks). */
    private static final EntityDataAccessor<Integer> DATA_HOLD = SynchedEntityData.defineId(FistScene.class, EntityDataSerializers.INT);

    @Nullable
    private AbstractSpell spell;
    private float power = 1;
    private final Set<Integer> hit = new HashSet<>();
    /** How many it struck (read by the tests). */
    private int strikes;

    public FistScene(EntityType<? extends FistScene> type, Level level) {
        super(type, level);
    }

    /** A scene of {@code kind} at {@code at}, going {@code aim}, lasting {@code life} ticks. */
    public static FistScene spawn(Level level, @Nullable LivingEntity caster, @Nullable AbstractSpell spell, Kind kind, Vec3 at, Vec3 aim, int life,
                                  float power) {
        FistScene s = new FistScene(ModEntities.FIST_SCENE.get(), level);
        s.setOwner(caster);
        s.spell = spell;
        s.power = power;
        Vec3 d = aim.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : aim.normalize();
        s.entityData.set(DATA_KIND, kind.ordinal());
        s.entityData.set(DATA_LIFE, life);
        s.entityData.set(DATA_AIM, new Vector3f((float) d.x, (float) d.y, (float) d.z));
        s.entityData.set(DATA_CASTER, caster == null ? -1 : caster.getId());
        s.entityData.set(DATA_REACH, JAB_REACH);
        s.moveTo(at.x, at.y, at.z, (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), 0);
        level.addFreshEntity(s);
        return s;
    }

    /** Jade Grasp on {@code target} (or the nearest foe round {@code at}, if none), held {@code hold} ticks. */
    public static FistScene grasp(Level level, @Nullable LivingEntity caster, @Nullable AbstractSpell spell, Vec3 at, @Nullable LivingEntity target,
                                  int hold, float power) {
        if (target == null) {
            for (LivingEntity e : SpellUtil.enemiesAround(level, at.add(0, 1, 0), GRASP_FIND, caster, x -> true)) {
                if (target == null || e.distanceToSqr(at) < target.distanceToSqr(at)) {
                    target = e;
                }
            }
        }
        Vec3 spot = target != null ? target.position() : at;
        FistScene s = spawn(level, caster, spell, Kind.GRASP, spot, caster == null ? new Vec3(0, 0, 1) : spot.subtract(caster.position()),
                GRASP_CLOSE + hold + GRASP_AFTER, power);
        s.entityData.set(DATA_TARGET, target == null ? -1 : target.getId());
        s.entityData.set(DATA_HOLD, hold);
        return s;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_KIND, 0);
        builder.define(DATA_LIFE, 20);
        builder.define(DATA_AIM, new Vector3f(0, 0, 1));
        builder.define(DATA_CASTER, -1);
        builder.define(DATA_TARGET, -1);
        builder.define(DATA_BURST, -1000);
        builder.define(DATA_SIDE, 0);
        builder.define(DATA_REACH, JAB_REACH);
        builder.define(DATA_HOLD, GRASP_HOLD);
    }

    public Kind getKind() {
        Kind[] all = Kind.values();
        return all[Mth.clamp(this.entityData.get(DATA_KIND), 0, all.length - 1)];
    }

    public int getLife() {
        return this.entityData.get(DATA_LIFE);
    }

    public Vec3 aim() {
        Vector3f a = this.entityData.get(DATA_AIM);
        return new Vec3(a.x, a.y, a.z);
    }

    private void setAim(Vec3 d) {
        Vec3 n = d.lengthSqr() < 1.0E-6 ? aim() : d.normalize();
        this.entityData.set(DATA_AIM, new Vector3f((float) n.x, (float) n.y, (float) n.z));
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

    public int side() {
        return this.entityData.get(DATA_SIDE);
    }

    public float reach() {
        return this.entityData.get(DATA_REACH);
    }

    public int hold() {
        return this.entityData.get(DATA_HOLD);
    }

    /** Ticks since it struck, landed or crushed (with the partial tick), huge before. */
    public float sinceBurst(float partialTicks) {
        return (int) level().getGameTime() + partialTicks - this.entityData.get(DATA_BURST);
    }

    public boolean burst() {
        return this.entityData.get(DATA_BURST) > -1000;
    }

    private void setBurst() {
        this.entityData.set(DATA_BURST, (int) level().getGameTime());
    }

    public int strikes() {
        return strikes;
    }

    /**
     * Portal Barrage's {@code k}th portal round {@code centre} (the same on both sides: it is drawn where it strikes
     * from): round the spot, at a height of one to two blocks.
     */
    public static Vec3 barragePortal(int seed, int k, Vec3 centre) {
        float a = k * 2.39996f + hashOf(seed + k * 7) * .8f;
        float h = 1 + hashOf(seed + k * 13);
        return centre.add(Mth.cos(a) * BARRAGE_R, h, Mth.sin(a) * BARRAGE_R);
    }

    /** A number from 0 to 1 that only depends on {@code seed}. */
    public static float hashOf(int seed) {
        int h = seed * 0x27d4eb2d;
        h ^= h >>> 15;
        h *= 0x85ebca6b;
        h ^= h >>> 13;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    private List<LivingEntity> enemies(double radius, Vec3 at) {
        return SpellUtil.enemiesAround(level(), at, radius, getLivingOwner(), x -> true);
    }

    /** One blow: the punches of a barrage and a grasp's squeezes go through the short immunity after a hit. */
    private boolean hurt(LivingEntity e, float amount) {
        LivingEntity caster = getLivingOwner();
        e.invulnerableTime = 0;
        boolean done = spell != null ? DamageSources.applyDamage(e, amount, SpellUtil.damageSource(spell, this, caster))
                : e.hurt(level().damageSources().magic(), amount);
        if (done) {
            strikes++;
        }
        return done;
    }

    private void knock(LivingEntity e, Vec3 dir, double strength, double up) {
        Vec3 flat = new Vec3(dir.x, 0, dir.z);
        flat = flat.lengthSqr() < 1.0E-4 ? Vec3.ZERO : flat.normalize().scale(strength);
        e.setDeltaMovement(flat.x, up, flat.z);
        e.hurtMarked = true;
    }

    private void sparks(Entity e) {
        SpellUtil.particles(level(), ParticleTypes.CRIT, e.getX(), e.getY() + e.getBbHeight() * .5, e.getZ(), 8, .3, .3, .3, .25);
        SpellUtil.particles(level(), ParticleTypes.GLOW, e.getX(), e.getY() + e.getBbHeight() * .5, e.getZ(), 4, .3, .3, .3, .05);
    }

    private boolean blocked(Vec3 from, Vec3 to) {
        return level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.BLOCK;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        if (tickCount > getLife()) {
            discard();
            return;
        }
        switch (getKind()) {
            case JAB -> jab();
            case BARRAGE -> barrage();
            case UPHEAVAL -> upheaval();
            case PALM -> palm();
            case GRASP -> grasp();
            case GUARDIANS -> guardians();
            case COLOSSUS -> colossus();
        }
    }

    // ---------------------------------------------------------------- Spirit Jab

    private void jab() {
        if (tickCount == 1) {
            sound(SoundEvents.ILLUSIONER_CAST_SPELL, .8f, 1.6f);
            sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1, .6f);
        }
        if (burst()) {
            return;
        }
        Vec3 d = aim();
        float before = Math.min(JAB_REACH, (tickCount - 1) * JAB_SPEED), now = Math.min(JAB_REACH, tickCount * JAB_SPEED);
        Vec3 from = position().add(d.scale(before)), tip = position().add(d.scale(now));
        if (blocked(from, tip)) {
            stopJab(before);
            return;
        }
        for (LivingEntity e : enemies(JAB_R + 2, tip)) {
            Vec3 mid = e.position().add(0, e.getBbHeight() * .5, 0);
            if (mid.distanceTo(tip) <= JAB_R + e.getBbWidth() * .5 || e.getBoundingBox().inflate(.3).contains(tip)) {
                hurt(e, power);
                knock(e, d, 1.4, .35);
                sparks(e);
                sound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.2f, .7f);
                sound(SoundEvents.AMETHYST_BLOCK_BREAK, 1, 1.3f);
                stopJab(now);
                return;
            }
        }
        if (now >= JAB_REACH) {
            stopJab(now);
        }
    }

    private void stopJab(float reach) {
        this.entityData.set(DATA_REACH, Math.max(.5f, reach));
        setBurst();
        this.entityData.set(DATA_LIFE, tickCount + JAB_BACK);
    }

    // ---------------------------------------------------------------- Portal Barrage

    private void barrage() {
        if (tickCount == 1) {
            sound(SoundEvents.ILLUSIONER_CAST_SPELL, 1, 1.1f);
        }
        int seed = getId();
        for (int k = 0; k < BARRAGE_PUNCHES; k++) {
            int opens = 1 + k * BARRAGE_EVERY;
            if (tickCount == opens) {
                Vec3 p = barragePortal(seed, k, position());
                level().playSound(null, p.x, p.y, p.z, SoundEvents.ENDER_EYE_DEATH, SoundSource.PLAYERS, .6f, 1.4f);
            }
            if (tickCount == opens + BARRAGE_PUNCH) {
                Vec3 from = barragePortal(seed, k, position());
                Vec3 centre = position().add(0, 1, 0);
                Vec3 d = centre.subtract(from);
                sound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1, .8f + .1f * k);
                for (LivingEntity e : enemies(BARRAGE_HIT + 1, centre)) {
                    if (e.position().add(0, e.getBbHeight() * .5, 0).distanceTo(centre) <= BARRAGE_HIT + e.getBbWidth() * .5) {
                        hurt(e, power * BARRAGE_SHARE);
                        // A light shove only: the foe stays on the spot for the next punches
                        knock(e, d, .22, .12);
                        sparks(e);
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- Upheaval Gate

    private void upheaval() {
        if (tickCount == 1) {
            sound(SoundEvents.ILLUSIONER_CAST_SPELL, 1, .9f);
            sound(SoundEvents.RESPAWN_ANCHOR_CHARGE, .8f, 1.2f);
        }
        if (tickCount != UPHEAVAL_AT) {
            return;
        }
        setBurst();
        sound(SoundEvents.PLAYER_ATTACK_STRONG, 1.4f, .6f);
        sound(SoundEvents.AMETHYST_CLUSTER_BREAK, 1.2f, .8f);
        SpellUtil.cameraShake(level(), position(), 6, UPHEAVAL_R + 5);
        for (LivingEntity e : enemies(UPHEAVAL_R + 1, position().add(0, 1, 0))) {
            Vec3 rel = e.position().subtract(position());
            if (Math.sqrt(rel.x * rel.x + rel.z * rel.z) > UPHEAVAL_R + e.getBbWidth() * .5 || rel.y < -1.5 || rel.y > 3) {
                continue;
            }
            hurt(e, power);
            knock(e, rel, .25, 1.15);
            sparks(e);
        }
    }

    // ---------------------------------------------------------------- Crushing Palm

    private void palm() {
        if (tickCount == 1) {
            sound(SoundEvents.ILLUSIONER_CAST_SPELL, 1, .8f);
        }
        if (tickCount != PALM_AT) {
            return;
        }
        setBurst();
        sound(SoundEvents.ANVIL_LAND, 1, .5f);
        sound(SoundEvents.GENERIC_EXPLODE.value(), .7f, 1.3f);
        SpellUtil.cameraShake(level(), position(), 8, PALM_R + 6);
        for (LivingEntity e : enemies(PALM_R + 1, position().add(0, 1, 0))) {
            Vec3 rel = e.position().subtract(position());
            if (Math.sqrt(rel.x * rel.x + rel.z * rel.z) > PALM_R + e.getBbWidth() * .5 || rel.y < -1.5 || rel.y > PALM_HEIGHT) {
                continue;
            }
            hurt(e, power);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, PALM_SLOW, 1), getLivingOwner());
            Vec3 v = e.getDeltaMovement();
            e.setDeltaMovement(v.x * .2, -.6, v.z * .2);
            e.hurtMarked = true;
            sparks(e);
        }
    }

    // ---------------------------------------------------------------- Jade Grasp

    private void grasp() {
        if (tickCount == 1) {
            sound(SoundEvents.ILLUSIONER_CAST_SPELL, 1, .7f);
            sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2f, .8f);
        }
        Entity held = target();
        int letGo = GRASP_CLOSE + hold();
        if (!(held instanceof LivingEntity prey) || !prey.isAlive()) {
            if (!burst() && tickCount >= GRASP_CLOSE) {
                // Closed on nothing, or what it held is gone
                setBurst();
                this.entityData.set(DATA_LIFE, Math.min(getLife(), tickCount + GRASP_AFTER));
            }
            return;
        }
        if (tickCount < GRASP_CLOSE || tickCount > letGo) {
            return;
        }
        // Held in the hand where it closed: it cannot move away
        Vec3 spot = position();
        if (prey.position().distanceToSqr(spot) > .36) {
            prey.teleportTo(spot.x, spot.y, spot.z);
        }
        prey.setDeltaMovement(0, Math.min(0, prey.getDeltaMovement().y), 0);
        prey.hurtMarked = true;
        prey.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 9, false, false, true), getLivingOwner());
        if (tickCount == GRASP_CLOSE) {
            sound(SoundEvents.AMETHYST_CLUSTER_PLACE, 1.2f, .6f);
        }
        if (tickCount > GRASP_CLOSE && tickCount < letGo && (tickCount - GRASP_CLOSE) % GRASP_SQUEEZE == 0) {
            // A squeeze
            hurt(prey, power * .3f);
            sound(SoundEvents.AMETHYST_BLOCK_HIT, .8f, .6f);
        }
        if (tickCount == letGo) {
            // Crushed, then let go
            setBurst();
            hurt(prey, power * 1.2f);
            sparks(prey);
            sound(SoundEvents.AMETHYST_CLUSTER_BREAK, 1.4f, .6f);
            sound(SoundEvents.PLAYER_ATTACK_STRONG, 1.2f, .6f);
        }
    }

    // ---------------------------------------------------------------- Guardian Fists

    /** Where a guardian fist rests beside its bearer (0 right, 1 left), seen from the bearer's feet. */
    public static Vec3 guardRest(Entity bearer, int side, float yawDegrees) {
        float yaw = yawDegrees * Mth.DEG_TO_RAD;
        Vec3 right = new Vec3(-Mth.cos(yaw), 0, -Mth.sin(yaw));
        Vec3 back = new Vec3(Mth.sin(yaw), 0, -Mth.cos(yaw));
        double h = bearer.getBbHeight();
        return right.scale(side == 0 ? 1.15 : -1.15).add(back.scale(.35)).add(0, h * .78, 0);
    }

    private void guardians() {
        Entity caster = getOwner();
        if (!(caster instanceof LivingEntity bearer) || !bearer.isAlive()) {
            discard();
            return;
        }
        setPos(bearer.position());
        if (tickCount == 1) {
            sound(SoundEvents.ILLUSIONER_CAST_SPELL, 1, 1.2f);
            sound(SoundEvents.BEACON_ACTIVATE, .6f, 1.6f);
        }
        if (tickCount % GUARD_EVERY != 0 || tickCount > getLife() - 10) {
            return;
        }
        LivingEntity best = null;
        for (LivingEntity e : enemies(GUARD_REACH, bearer.position().add(0, bearer.getBbHeight() * .5, 0))) {
            if (e != bearer && (best == null || e.distanceToSqr(bearer) < best.distanceToSqr(bearer))) {
                best = e;
            }
        }
        if (best == null) {
            return;
        }
        int side = (tickCount / GUARD_EVERY) % 2;
        Vec3 rest = bearer.position().add(guardRest(bearer, side, bearer.getYRot()));
        Vec3 to = best.position().add(0, best.getBbHeight() * .5, 0).subtract(rest);
        this.entityData.set(DATA_SIDE, side);
        this.entityData.set(DATA_TARGET, best.getId());
        setAim(to);
        setBurst();
        hurt(best, power * .8f);
        knock(best, to, .9, .3);
        sparks(best);
        sound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1, .9f);
        sound(SoundEvents.AMETHYST_BLOCK_HIT, .8f, 1.4f);
    }

    // ---------------------------------------------------------------- Colossus Descent

    private void colossus() {
        if (tickCount == 1) {
            sound(SoundEvents.ILLUSIONER_CAST_SPELL, 2, .5f);
            sound(SoundEvents.BEACON_POWER_SELECT, 1.2f, .5f);
            SpellUtil.cameraShake(level(), position(), 10, COLOSSUS_R + 6);
        }
        if (tickCount != COLOSSUS_AT) {
            return;
        }
        setBurst();
        sound(SoundEvents.GENERIC_EXPLODE.value(), 2.2f, .6f);
        sound(SoundEvents.ANVIL_LAND, 1.6f, .45f);
        sound(SoundEvents.AMETHYST_CLUSTER_BREAK, 2, .5f);
        SpellUtil.cameraShake(level(), position(), 20, COLOSSUS_R + 12);
        for (LivingEntity e : enemies(COLOSSUS_R + 1, position().add(0, 1, 0))) {
            Vec3 rel = e.position().subtract(position());
            double flat = Math.sqrt(rel.x * rel.x + rel.z * rel.z);
            if (flat > COLOSSUS_R + e.getBbWidth() * .5 || rel.y < -2 || rel.y > 6) {
                continue;
            }
            float fall = (float) (1 - .45 * flat / COLOSSUS_R);
            hurt(e, power * fall);
            knock(e, rel, 1.3 * fall, .6 + .3 * fall);
            sparks(e);
        }
    }
}
