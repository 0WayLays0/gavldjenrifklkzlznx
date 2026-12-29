package com.waylays.arcanes.entity.rings;

import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.spells.SpellUtil;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A spell of the Rings at work: the caster's eight rings of dark bronze, worn on the forearms, sent out, linked, spun
 * and struck with, the crimson-gold light running in them (drawn by {@code RingSceneRenderer}). None summons anything.
 * <ul>
 * <li>{@link Kind#THROW}, Ring Throw: one ring flies out spinning, cutting all it passes, and comes back to the hand,
 * cutting them again.</li>
 * <li>{@link Kind#VOLLEY}, Ring Volley: two rings thrown together, one from each arm, crossing; each a {@link Kind#THROW}
 * that bends towards the nearest foe near its way.</li>
 * <li>{@link Kind#LASH}, Ring Lash: three rings on a burning chain are swung round in front, striking and dragging
 * those it catches to the caster.</li>
 * <li>{@link Kind#BULWARK}, Ring Bulwark: the rings spin round the caster as four great hoops, wheeling; shots that come
 * near are struck down, blows are softened, and whoever comes close is thrown back.</li>
 * <li>{@link Kind#STRIKE}, Ring Strike: five rings drawn up ahead, a blow that sends a cone of shockwaves ahead.</li>
 * <li>{@link Kind#ASCENT}, Ring Ascent: six rings spin under the feet and hurl the caster up and ahead; where they
 * land, a shockwave.</li>
 * <li>{@link Kind#MAELSTROM}, Ring Maelstrom: seven rings grow huge and spin in a column over a spot, dragging all round it
 * into the middle and grinding them, then slam down together.</li>
 * </ul>
 */
public class RingScene extends SpellEffectEntity {
    public enum Kind { THROW, VOLLEY, LASH, BULWARK, STRIKE, ASCENT, MAELSTROM }

    /** Ring Throw: how fast out and back, how far, how near its way one is struck, how long at most. */
    public static final float THROW_SPEED = 1.4f, THROW_BACK = 1.8f, THROW_REACH = 16, THROW_R = 1.1f;
    public static final int THROW_TIME = 70;
    /** Ring Volley: how many rings, one every so many ticks, how far they go, how hard each strikes (of the spell's power). */
    public static final int VOLLEY_RINGS = 2, VOLLEY_EVERY = 2;
    public static final float VOLLEY_FORCE = 1.6f;
    public static final float VOLLEY_REACH = 13;
    /** Ring Lash: how far the chain reaches, the arc it sweeps (radians), in how long, how long it is seen after. */
    public static final float LASH_REACH = 7.5f, LASH_SWEEP = 2.8f;
    public static final int LASH_TIME = 10, LASH_AFTER = 8;
    /** Ring Bulwark: how near one is thrown back, how long it lasts. */
    public static final float BULWARK_R = 2.4f;
    public static final int BULWARK_TIME = 120;
    /** Ring Strike: how far the shockwaves go, the cone's half-angle (radians), how long they are seen. */
    public static final float STRIKE_REACH = 9, STRIKE_CONE = .55f;
    public static final int STRIKE_TIME = 16;
    /** Ring Ascent: the launch (up, ahead, blocks a tick), the landing shockwave's radius, how long at most. */
    public static final float ASCENT_UP = 1.25f, ASCENT_AHEAD = .95f, ASCENT_SLAM_R = 4.5f;
    public static final int ASCENT_TIME = 100, ASCENT_AFTER = 16;
    /** Ring Maelstrom: its radius and height, how long it lasts, how often it grinds. */
    public static final float MAELSTROM_R = 6, MAELSTROM_HEIGHT = 7;
    public static final int MAELSTROM_TIME = 160, MAELSTROM_EVERY = 10, MAELSTROM_SLAM = 14;

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(RingScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(RingScene.class, EntityDataSerializers.INT);
    /** The way it goes: a unit vector. */
    private static final EntityDataAccessor<Vector3f> DATA_AIM = SynchedEntityData.defineId(RingScene.class, EntityDataSerializers.VECTOR3);
    /** How the ring is tilted (radians). */
    private static final EntityDataAccessor<Float> DATA_TILT = SynchedEntityData.defineId(RingScene.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_CASTER = SynchedEntityData.defineId(RingScene.class, EntityDataSerializers.INT);
    /** When it came back, landed or slammed: the game tick, or -1000. */
    private static final EntityDataAccessor<Integer> DATA_BURST = SynchedEntityData.defineId(RingScene.class, EntityDataSerializers.INT);
    /** The throw on its way back (1) or out (0). */
    private static final EntityDataAccessor<Integer> DATA_PHASE = SynchedEntityData.defineId(RingScene.class, EntityDataSerializers.INT);

    @Nullable
    private AbstractSpell spell;
    private float power = 1;
    private float reach = THROW_REACH;
    private boolean seek;
    private float travelled;
    private int airborne;
    private final Set<Integer> hit = new HashSet<>();
    private final Map<Integer, Integer> lastHurt = new HashMap<>();
    /** How many it struck (read by the tests). */
    private int strikes;

    public RingScene(EntityType<? extends RingScene> type, Level level) {
        super(type, level);
    }

    /** A scene of {@code kind} at {@code at}, going {@code aim}, tilted {@code tilt}, lasting {@code life} ticks. */
    public static RingScene spawn(Level level, @Nullable LivingEntity caster, @Nullable AbstractSpell spell, Kind kind, Vec3 at, Vec3 aim, float tilt,
                                  int life, float power) {
        RingScene s = new RingScene(ModEntities.RING_SCENE.get(), level);
        s.setOwner(caster);
        s.spell = spell;
        s.power = power;
        Vec3 d = aim.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : aim.normalize();
        s.entityData.set(DATA_KIND, kind.ordinal());
        s.entityData.set(DATA_LIFE, life);
        s.entityData.set(DATA_AIM, new Vector3f((float) d.x, (float) d.y, (float) d.z));
        s.entityData.set(DATA_TILT, tilt);
        s.entityData.set(DATA_CASTER, caster == null ? -1 : caster.getId());
        s.moveTo(at.x, at.y, at.z, (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), 0);
        level.addFreshEntity(s);
        return s;
    }

    /** A thrown ring that goes {@code reach} blocks, bending towards the nearest foe near its way if {@code seek}. */
    public static RingScene thrown(Level level, @Nullable LivingEntity caster, @Nullable AbstractSpell spell, Vec3 at, Vec3 aim, float tilt, float reach,
                                   boolean seek, float power) {
        RingScene s = spawn(level, caster, spell, Kind.THROW, at, aim, tilt, THROW_TIME, power);
        s.reach = reach;
        s.seek = seek;
        return s;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_KIND, 0);
        builder.define(DATA_LIFE, 20);
        builder.define(DATA_AIM, new Vector3f(0, 0, 1));
        builder.define(DATA_TILT, 0f);
        builder.define(DATA_CASTER, -1);
        builder.define(DATA_BURST, -1000);
        builder.define(DATA_PHASE, 0);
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

    public float tilt() {
        return this.entityData.get(DATA_TILT);
    }

    public boolean returning() {
        return this.entityData.get(DATA_PHASE) == 1;
    }

    /** Ticks since it came back, landed or slammed (with the partial tick), huge before. */
    public float sinceBurst(float partialTicks) {
        return ((int) level().getGameTime() - this.entityData.get(DATA_BURST)) + partialTicks;
    }

    public boolean burst() {
        return this.entityData.get(DATA_BURST) > -1000;
    }

    private void setBurst() {
        this.entityData.set(DATA_BURST, (int) level().getGameTime());
    }

    @Nullable
    public Entity caster() {
        int id = this.entityData.get(DATA_CASTER);
        return id >= 0 ? level().getEntity(id) : null;
    }

    public int strikes() {
        return strikes;
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    private List<LivingEntity> enemies(double radius, Vec3 at) {
        return SpellUtil.enemiesAround(level(), at, radius, getLivingOwner(), x -> true);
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

    /** Hurts {@code e} once every {@code every} ticks at most. */
    private boolean hurtEvery(LivingEntity e, float amount, int every) {
        Integer last = lastHurt.get(e.getId());
        if (last != null && tickCount - last < every) {
            return false;
        }
        lastHurt.put(e.getId(), tickCount);
        return hurt(e, amount);
    }

    private void sparks(Entity e) {
        SpellUtil.particles(level(), ParticleTypes.CRIT, e.getX(), e.getY() + e.getBbHeight() * .5, e.getZ(), 6, .3, .3, .3, .2);
        SpellUtil.particles(level(), ParticleTypes.SMALL_FLAME, e.getX(), e.getY() + e.getBbHeight() * .5, e.getZ(), 3, .2, .2, .2, .02);
    }

    private boolean blocked(Vec3 from, Vec3 to) {
        return level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.BLOCK;
    }

    /** Where a ring comes back to: the caster's chest. */
    private Vec3 hand(Entity caster) {
        return caster.position().add(0, caster.getBbHeight() * .6, 0);
    }

    /** How many rings it has of its caster's: as many as the spell's place in the book (the volley's two are each a throw of their own). */
    public int rings() {
        return switch (getKind()) {
            case THROW -> 1;
            case VOLLEY -> 0;
            case LASH -> 3;
            case BULWARK -> 4;
            case STRIKE -> 5;
            case ASCENT -> 6;
            case MAELSTROM -> 7;
        };
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            Entity caster = caster();
            if (caster != null) {
                RingBracers.seen(caster.getId(), level().getGameTime());
                RingBracers.taken(caster.getId(), level().getGameTime(), rings());
            }
            return;
        }
        if (tickCount > getLife()) {
            discard();
            return;
        }
        switch (getKind()) {
            case THROW -> fly();
            case VOLLEY -> volley();
            case LASH -> lash();
            case BULWARK -> bulwark();
            case STRIKE -> strike();
            case ASCENT -> ascent();
            case MAELSTROM -> maelstrom();
        }
    }

    // ---------------------------------------------------------------- Ring Throw

    private void fly() {
        Entity caster = getOwner();
        if (tickCount == 1) {
            sound(SoundEvents.CHAIN_HIT, 1.2f, 1.6f);
            sound(SoundEvents.PLAYER_ATTACK_SWEEP, .8f, 1.5f);
        }
        if (tickCount % 4 == 0) {
            sound(SoundEvents.BREEZE_WHIRL, .25f, 2f);
        }
        Vec3 here = position();
        if (!returning()) {
            Vec3 d = aim();
            if (seek) {
                // Bends towards the nearest foe near its way
                LivingEntity best = null;
                double bestD = 25;
                for (LivingEntity e : enemies(6, here.add(d.scale(3)))) {
                    double dd = e.position().add(0, e.getBbHeight() * .5, 0).distanceToSqr(here);
                    if (dd < bestD) {
                        bestD = dd;
                        best = e;
                    }
                }
                if (best != null) {
                    Vec3 to = best.position().add(0, best.getBbHeight() * .5, 0).subtract(here).normalize();
                    d = d.scale(.75).add(to.scale(.25)).normalize();
                    setAim(d);
                }
            }
            Vec3 next = here.add(d.scale(THROW_SPEED));
            travelled += THROW_SPEED;
            if (travelled >= reach || blocked(here, next) || caster == null) {
                this.entityData.set(DATA_PHASE, 1);
                hit.clear();
                sound(SoundEvents.CHAIN_PLACE, .8f, 1.8f);
                if (caster == null) {
                    discard();
                }
                return;
            }
            setPos(next);
        } else {
            if (caster == null || !caster.isAlive()) {
                discard();
                return;
            }
            Vec3 to = hand(caster).subtract(here);
            if (to.length() < THROW_BACK + .3) {
                // Caught
                level().playSound(null, caster.getX(), caster.getY(), caster.getZ(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1, 1.4f);
                discard();
                return;
            }
            setAim(to);
            setPos(here.add(to.normalize().scale(THROW_BACK)));
        }
        for (LivingEntity e : enemies(THROW_R + 1, position())) {
            if (e.getBoundingBox().inflate(THROW_R * .6).contains(position()) || e.position().add(0, e.getBbHeight() * .5, 0).distanceTo(position()) < THROW_R) {
                if (hit.add(e.getId())) {
                    hurt(e, power);
                    sparks(e);
                    sound(SoundEvents.ANVIL_LAND, .25f, 1.9f);
                }
            }
        }
    }

    // ---------------------------------------------------------------- Ring Volley

    private void volley() {
        Entity caster = getOwner();
        if (!(caster instanceof LivingEntity thrower) || !thrower.isAlive()) {
            discard();
            return;
        }
        Vec3 look = thrower.getLookAngle();
        Vec3 from = thrower.getEyePosition().add(0, -.35, 0).add(look.scale(.8));
        setPos(from);
        setAim(look);
        int shot = (tickCount - 1) / VOLLEY_EVERY;
        if ((tickCount - 1) % VOLLEY_EVERY == 0 && shot < VOLLEY_RINGS) {
            // From one forearm then the other, slanted their own way
            Vec3 side = new Vec3(-look.z, 0, look.x).normalize().scale(shot % 2 == 0 ? .35 : -.35);
            float tilt = shot % 2 == 0 ? .7f : -.7f;
            thrown(level(), thrower, spell, from.add(side), look, tilt, VOLLEY_REACH, true, power);
        }
        if (shot >= VOLLEY_RINGS) {
            discard();
        }
    }

    // ---------------------------------------------------------------- Ring Lash

    /** Where the chain points, {@code t} (0 to 1) of the way through its swing: an angle round the up axis from the aim. */
    public static float lashAngle(float t) {
        float e = Mth.clamp(t, 0, 1);
        e = e * e * (3 - 2 * e);
        return (e - .5f) * LASH_SWEEP;
    }

    private void lash() {
        Entity caster = getOwner();
        if (!(caster instanceof LivingEntity lasher) || !lasher.isAlive()) {
            discard();
            return;
        }
        follow(lasher, 0, .6f, 0, 0);
        if (tickCount == 1) {
            sound(SoundEvents.CHAIN_BREAK, 1.2f, 1.2f);
            sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2f, .7f);
        }
        if (tickCount > LASH_TIME) {
            if (!burst()) {
                setBurst();
            }
            return;
        }
        float a = lashAngle(tickCount / (float) LASH_TIME);
        Vec3 flat = new Vec3(aim().x, 0, aim().z);
        flat = flat.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : flat.normalize();
        Vec3 dir = flat.yRot(-a);
        for (LivingEntity e : enemies(LASH_REACH + 1, position())) {
            Vec3 rel = e.position().subtract(lasher.position());
            double dist = Math.sqrt(rel.x * rel.x + rel.z * rel.z);
            if (dist > LASH_REACH + e.getBbWidth() || Math.abs(rel.y) > 2.5) {
                continue;
            }
            double ang = Math.acos(Mth.clamp((rel.x * dir.x + rel.z * dir.z) / Math.max(1.0E-4, dist), -1, 1));
            if (ang > .45 && dist > 1.2) {
                continue;
            }
            if (hit.add(e.getId())) {
                hurt(e, power);
                sparks(e);
                // Dragged in to the caster
                Vec3 in = lasher.position().subtract(e.position());
                Vec3 pull = new Vec3(in.x, 0, in.z).normalize().scale(Math.min(1.4, .25 + dist * .16));
                e.setDeltaMovement(pull.x, .3, pull.z);
                e.hurtMarked = true;
                sound(SoundEvents.CHAIN_HIT, 1, .8f);
            }
        }
    }

    // ---------------------------------------------------------------- Ring Bulwark

    private void bulwark() {
        Entity caster = getOwner();
        if (!(caster instanceof LivingEntity bearer) || !bearer.isAlive()) {
            discard();
            return;
        }
        follow(bearer, 0);
        if (tickCount == 1) {
            sound(SoundEvents.CHAIN_PLACE, 1.4f, .7f);
            sound(SoundEvents.BEACON_ACTIVATE, .6f, 1.8f);
        }
        if (tickCount % 10 == 1) {
            bearer.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 15, 1, false, false, true));
        }
        if (tickCount % 6 == 0) {
            sound(SoundEvents.CHAIN_STEP, .4f, 1.6f);
        }
        Vec3 centre = bearer.position().add(0, bearer.getBbHeight() * .5, 0);
        // Shots that come near are struck down
        AABB near = bearer.getBoundingBox().inflate(BULWARK_R + 1);
        for (Projectile p : level().getEntitiesOfClass(Projectile.class, near, p -> p.getOwner() != bearer && p.isAlive())) {
            SpellUtil.particles(level(), ParticleTypes.CRIT, p.getX(), p.getY(), p.getZ(), 8, .2, .2, .2, .3);
            level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, .4f, 1.8f);
            p.discard();
        }
        // Whoever comes close is thrown back
        for (LivingEntity e : enemies(BULWARK_R + .5, centre)) {
            if (e == bearer) {
                continue;
            }
            Integer last = lastHurt.get(e.getId());
            if (last != null && tickCount - last < 12) {
                continue;
            }
            hurtEvery(e, power, 12);
            Vec3 out = e.position().subtract(bearer.position());
            Vec3 push = new Vec3(out.x, 0, out.z).normalize().scale(1.1);
            e.setDeltaMovement(push.x, .35, push.z);
            e.hurtMarked = true;
            sparks(e);
        }
    }

    // ---------------------------------------------------------------- Ring Strike

    private void strike() {
        if (tickCount != 1) {
            return;
        }
        sound(SoundEvents.GENERIC_EXPLODE.value(), .8f, 1.5f);
        sound(SoundEvents.CHAIN_BREAK, 1.4f, .6f);
        sound(SoundEvents.ANVIL_LAND, .6f, .6f);
        SpellUtil.cameraShake(level(), position(), 8, 12);
        Vec3 d = aim();
        for (LivingEntity e : enemies(STRIKE_REACH + 1, position())) {
            Vec3 rel = e.position().add(0, e.getBbHeight() * .5, 0).subtract(position());
            double dist = rel.length();
            if (dist > STRIKE_REACH + e.getBbWidth() * .5) {
                continue;
            }
            double ang = Math.acos(Mth.clamp(rel.dot(d) / Math.max(1.0E-4, dist), -1, 1));
            if (ang > STRIKE_CONE && dist > 1.5) {
                continue;
            }
            float fall = (float) (1 - .5 * dist / STRIKE_REACH);
            hurt(e, power * fall);
            e.setDeltaMovement(d.x * 1.6 * fall, .45, d.z * 1.6 * fall);
            e.hurtMarked = true;
            sparks(e);
        }
    }

    // ---------------------------------------------------------------- Ring Ascent

    private void ascent() {
        Entity caster = getOwner();
        if (!(caster instanceof LivingEntity flier) || !flier.isAlive()) {
            discard();
            return;
        }
        if (burst()) {
            return;
        }
        follow(flier, 0);
        if (tickCount == 1) {
            sound(SoundEvents.CHAIN_BREAK, 1.2f, 1.4f);
            sound(SoundEvents.FIRECHARGE_USE, 1f, .8f);
            Vec3 look = flier.getLookAngle();
            Vec3 ahead = new Vec3(look.x, 0, look.z);
            ahead = ahead.lengthSqr() < 1.0E-4 ? Vec3.ZERO : ahead.normalize().scale(ASCENT_AHEAD);
            Vec3 launch = new Vec3(ahead.x, ASCENT_UP, ahead.z);
            if (flier instanceof ServerPlayer player) {
                // A player's own game moves them: it is told the launch
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new com.waylays.arcanes.network.LaunchPacket((float) launch.x,
                        (float) launch.y, (float) launch.z));
            } else {
                flier.setDeltaMovement(launch);
                flier.hurtMarked = true;
            }
            return;
        }
        flier.fallDistance = 0;
        if (!flier.onGround()) {
            airborne++;
        }
        if (airborne > 4 && flier.onGround()) {
            // The landing: a ring of force running out over the ground
            setBurst();
            this.entityData.set(DATA_LIFE, tickCount + ASCENT_AFTER);
            sound(SoundEvents.GENERIC_EXPLODE.value(), .9f, 1.2f);
            sound(SoundEvents.ANVIL_LAND, .8f, .7f);
            SpellUtil.cameraShake(level(), position(), 6, 10);
            for (LivingEntity e : enemies(ASCENT_SLAM_R, flier.position())) {
                if (e == flier) {
                    continue;
                }
                hurt(e, power);
                Vec3 out = e.position().subtract(flier.position());
                Vec3 push = new Vec3(out.x, 0, out.z).normalize().scale(.9);
                e.setDeltaMovement(push.x, .5, push.z);
                e.hurtMarked = true;
                sparks(e);
            }
        }
    }

    // ---------------------------------------------------------------- Ring Maelstrom

    private void maelstrom() {
        int life = getLife();
        if (tickCount == 1) {
            sound(SoundEvents.CHAIN_BREAK, 2f, .5f);
            sound(SoundEvents.BEACON_POWER_SELECT, 1f, .6f);
            SpellUtil.cameraShake(level(), position(), 10, MAELSTROM_R + 4);
        }
        if (tickCount % 8 == 0) {
            sound(SoundEvents.BREEZE_WHIRL, 1.2f, .5f);
        }
        Vec3 centre = position();
        boolean slam = tickCount == life - MAELSTROM_SLAM;
        for (LivingEntity e : enemies(MAELSTROM_R + 3, centre.add(0, 2, 0))) {
            Vec3 rel = e.position().subtract(centre);
            double flat = Math.sqrt(rel.x * rel.x + rel.z * rel.z);
            if (rel.y < -2 || rel.y > MAELSTROM_HEIGHT || flat > MAELSTROM_R + 3) {
                continue;
            }
            if (slam) {
                if (flat <= MAELSTROM_R + 1) {
                    hurt(e, power * 2);
                    Vec3 push = flat < .1 ? new Vec3(0, 0, 0) : new Vec3(rel.x, 0, rel.z).normalize().scale(1.2);
                    e.setDeltaMovement(push.x, .8, push.z);
                    e.hurtMarked = true;
                    sparks(e);
                }
                continue;
            }
            if (tickCount > life - MAELSTROM_SLAM) {
                continue;
            }
            // Dragged round and in, towards the middle
            Vec3 in = new Vec3(-rel.x, 0, -rel.z).normalize();
            Vec3 round = new Vec3(-in.z, 0, in.x);
            double k = Math.min(.25, .05 + flat * .03);
            Vec3 v = e.getDeltaMovement();
            e.setDeltaMovement(v.x * .6 + in.x * k + round.x * .12, Math.max(v.y, .02), v.z * .6 + in.z * k + round.z * .12);
            e.hurtMarked = true;
            if (flat <= MAELSTROM_R && tickCount % MAELSTROM_EVERY == 0) {
                hurtEvery(e, power * .4f, MAELSTROM_EVERY);
                sparks(e);
            }
        }
        if (slam) {
            setBurst();
            sound(SoundEvents.GENERIC_EXPLODE.value(), 2f, .7f);
            sound(SoundEvents.ANVIL_LAND, 1.5f, .5f);
            SpellUtil.cameraShake(level(), position(), 16, MAELSTROM_R + 8);
        }
    }
}
