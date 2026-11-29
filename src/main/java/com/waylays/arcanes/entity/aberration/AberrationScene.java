package com.waylays.arcanes.entity.aberration;

import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.spells.SpellUtil;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.damage.DamageSources;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * A spell of Aberration at work: the real cracking open, its light split into its colours, the picture breaking into
 * pixels, the void beyond (drawn by {@code AberrationSceneRenderer}; the screens of those caught in it are touched by
 * {@code AberrationScreen}). None summons anything.
 * <ul>
 * <li>{@link Kind#SHARD}, Pixel Shards: shards of prismatic pixels thrown in a fan like wings, each striking the first
 * one it meets and bursting into coloured squares.</li>
 * <li>{@link Kind#CORRIDOR}, Light Corridor: the caster rushes through a tunnel of streaking light, striking all along
 * the way.</li>
 * <li>{@link Kind#MELT}, Reality Melt: the ground turns to an iridescent pool spreading out; those in it sink, slowed
 * almost to stillness, and are burned.</li>
 * <li>{@link Kind#RIFT}, Rift: a tear in the real, prismatic edges round a black core, drags all near it in; those it
 * swallows are spat out elsewhere, hurt.</li>
 * <li>{@link Kind#GAZE}, Eyes Beyond: eyes open in the air round a foe and stare at it: it shows through walls, cannot
 * hide, and is struck by their gaze again and again.</li>
 * <li>{@link Kind#COLORLESS}, Colorless World: the colour drains out of a stretch of the world; foes in it glitch
 * (thrown about, losing their aim), slowed and weakened.</li>
 * <li>{@link Kind#CASCADE}, Pixel Cascade: a vast spread of prismatic pixels opens like wings over a spot and pours down
 * in columns that strike where they fall, then a beam of white light and a wave of colour.</li>
 * <li>{@link Kind#TRANSCEND}, Transcendence: a pillar of rainbow light comes down on the caster, who rises in it,
 * radiant, untouchable for a while, while it burns all round.</li>
 * </ul>
 */
public class AberrationScene extends SpellEffectEntity {
    public enum Kind { SHARD, CORRIDOR, MELT, RIFT, GAZE, COLORLESS, CASCADE, TRANSCEND }

    /** Pixel Shards: speed, how long they fly, how long the burst is seen. */
    public static final float SHARD_SPEED = 1.6f;
    public static final int SHARD_TIME = 18, SHARD_AFTER = 8;
    /** Light Corridor: how far, in how long, how near the way one is struck, how long it is seen after. */
    public static final float CORRIDOR_REACH = 16, CORRIDOR_SIDE = 2.2f;
    public static final int CORRIDOR_TIME = 8, CORRIDOR_AFTER = 24;
    /** Reality Melt: its radius, how long, how often it burns. */
    public static final float MELT_R = 5.5f;
    public static final int MELT_TIME = 140, MELT_EVERY = 10;
    /** Rift: its height and width, how far it drags, how long it stays open. */
    public static final float RIFT_H = 6, RIFT_W = 2.6f, RIFT_PULL = 8;
    public static final int RIFT_TIME = 120;
    /** Eyes Beyond: how many eyes, how far round the foe, how long, how often they strike. */
    public static final int GAZE_EYES = 6, GAZE_TIME = 120, GAZE_EVERY = 20;
    public static final float GAZE_R = 2.6f;
    /** Colorless World: its radius, how long, how often foes glitch. */
    public static final float COLORLESS_R = 7;
    public static final int COLORLESS_TIME = 160, COLORLESS_EVERY = 15;
    /** Pixel Cascade: its radius and height, how long, a column every so many ticks, how long a column falls. */
    public static final float CASCADE_R = 8, CASCADE_HEIGHT = 12;
    public static final int CASCADE_TIME = 120, CASCADE_EVERY = 3, CASCADE_FALL = 6, CASCADE_BEAM = 20;
    /** Transcendence: how long, how near it burns. */
    public static final int TRANSCEND_TIME = 160;
    public static final float TRANSCEND_R = 4.5f;

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(AberrationScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(AberrationScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> DATA_AIM = SynchedEntityData.defineId(AberrationScene.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> DATA_CASTER = SynchedEntityData.defineId(AberrationScene.class, EntityDataSerializers.INT);
    /** When the shard burst or the corridor ended: the game tick, or -1000. */
    private static final EntityDataAccessor<Integer> DATA_BURST = SynchedEntityData.defineId(AberrationScene.class, EntityDataSerializers.INT);
    /** Where the corridor ended (relative to where it began). */
    private static final EntityDataAccessor<Vector3f> DATA_END = SynchedEntityData.defineId(AberrationScene.class, EntityDataSerializers.VECTOR3);
    /** The foe the eyes stare at, or -1. */
    private static final EntityDataAccessor<Integer> DATA_TARGET = SynchedEntityData.defineId(AberrationScene.class, EntityDataSerializers.INT);

    @Nullable
    private AbstractSpell spell;
    private float power = 1;
    private Vec3 from = Vec3.ZERO;
    private final Set<Integer> hit = new HashSet<>();
    private final Map<Integer, Integer> lastHurt = new HashMap<>();
    /** How many it struck (read by the tests). */
    private int strikes;

    public AberrationScene(EntityType<? extends AberrationScene> type, Level level) {
        super(type, level);
    }

    /** A scene of {@code kind} at {@code at}, going {@code aim}, lasting {@code life} ticks. */
    public static AberrationScene spawn(Level level, @Nullable LivingEntity caster, @Nullable AbstractSpell spell, Kind kind, Vec3 at, Vec3 aim, int life,
                                        float power) {
        AberrationScene s = new AberrationScene(ModEntities.ABERRATION_SCENE.get(), level);
        s.setOwner(caster);
        s.spell = spell;
        s.power = power;
        s.from = at;
        Vec3 d = aim.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : aim.normalize();
        s.entityData.set(DATA_KIND, kind.ordinal());
        s.entityData.set(DATA_LIFE, life);
        s.entityData.set(DATA_AIM, new Vector3f((float) d.x, (float) d.y, (float) d.z));
        s.entityData.set(DATA_CASTER, caster == null ? -1 : caster.getId());
        s.moveTo(at.x, at.y, at.z, (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), 0);
        level.addFreshEntity(s);
        return s;
    }

    /** Eyes opening round {@code target} (or, with none, round {@code at}, staring at whatever foe comes near). */
    public static AberrationScene gaze(Level level, @Nullable LivingEntity caster, @Nullable AbstractSpell spell, @Nullable LivingEntity target, Vec3 at,
                                       int life, float power) {
        AberrationScene s = new AberrationScene(ModEntities.ABERRATION_SCENE.get(), level);
        s.setOwner(caster);
        s.spell = spell;
        s.power = power;
        s.from = at;
        s.entityData.set(DATA_KIND, Kind.GAZE.ordinal());
        s.entityData.set(DATA_LIFE, life);
        s.entityData.set(DATA_CASTER, caster == null ? -1 : caster.getId());
        s.entityData.set(DATA_TARGET, target == null ? -1 : target.getId());
        Vec3 p = target == null ? at : target.position();
        s.moveTo(p.x, p.y, p.z, 0, 0);
        level.addFreshEntity(s);
        return s;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_KIND, 0);
        builder.define(DATA_LIFE, 20);
        builder.define(DATA_AIM, new Vector3f(0, 0, 1));
        builder.define(DATA_CASTER, -1);
        builder.define(DATA_BURST, -1000);
        builder.define(DATA_END, new Vector3f());
        builder.define(DATA_TARGET, -1);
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

    public float sinceBurst(float partialTicks) {
        return (int) level().getGameTime() + partialTicks - this.entityData.get(DATA_BURST);
    }

    public boolean burst() {
        return this.entityData.get(DATA_BURST) > -1000;
    }

    private void setBurst() {
        this.entityData.set(DATA_BURST, (int) level().getGameTime());
    }

    public Vec3 end() {
        Vector3f e = this.entityData.get(DATA_END);
        return new Vec3(e.x, e.y, e.z);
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

    public int strikes() {
        return strikes;
    }

    /**
     * Where the {@code k}-th column of a Pixel Cascade falls, relative to its middle: the same on the server and every
     * client (it hangs on the scene's id alone).
     */
    public static Vec3 column(int id, int k) {
        float a = hash(id * 977 + k * 31) * Mth.TWO_PI;
        float r = CASCADE_R * Mth.sqrt(hash(id * 389 + k * 57));
        return new Vec3(Mth.cos(a) * r, 0, Mth.sin(a) * r);
    }

    /** A number from 0 to 1 that hangs on {@code seed} alone. */
    public static float hash(int seed) {
        int h = seed * 0x27D4EB2D;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        return (h & 0xFFFFFF) / (float) 0x1000000;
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

    private boolean hurtEvery(LivingEntity e, float amount, int every) {
        Integer last = lastHurt.get(e.getId());
        if (last != null && tickCount - last < every) {
            return false;
        }
        lastHurt.put(e.getId(), tickCount);
        return hurt(e, amount);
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
            case SHARD -> shard();
            case CORRIDOR -> corridor();
            case MELT -> melt();
            case RIFT -> rift();
            case GAZE -> gaze();
            case COLORLESS -> colorless();
            case CASCADE -> cascade();
            case TRANSCEND -> transcend();
        }
    }

    // ---------------------------------------------------------------- Pixel Shards

    private void shard() {
        if (burst()) {
            return;
        }
        if (tickCount >= SHARD_TIME) {
            setBurst();
            this.entityData.set(DATA_LIFE, tickCount + SHARD_AFTER);
            return;
        }
        Vec3 here = position(), next = here.add(aim().scale(SHARD_SPEED));
        LivingEntity struck = null;
        double nearest = Double.MAX_VALUE;
        for (LivingEntity e : enemies(SHARD_SPEED + 2, here)) {
            Optional<Vec3> on = e.getBoundingBox().inflate(.25).clip(here, next);
            if (on.isPresent() && on.get().distanceToSqr(here) < nearest) {
                nearest = on.get().distanceToSqr(here);
                struck = e;
            }
        }
        if (struck != null) {
            setPos(here.add(aim().scale(Math.sqrt(nearest))));
            hurt(struck, power);
            sound(SoundEvents.AMETHYST_CLUSTER_BREAK, .6f, 1.6f);
            setBurst();
            this.entityData.set(DATA_LIFE, tickCount + SHARD_AFTER);
            return;
        }
        if (level().clip(new ClipContext(here, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.BLOCK) {
            sound(SoundEvents.AMETHYST_BLOCK_CHIME, .5f, 1.8f);
            setBurst();
            this.entityData.set(DATA_LIFE, tickCount + SHARD_AFTER);
            return;
        }
        setPos(next);
    }

    // ---------------------------------------------------------------- Light Corridor

    private void corridor() {
        Entity caster = getOwner();
        if (!(caster instanceof LivingEntity runner)) {
            return;
        }
        Vec3 d = aim();
        boolean player = runner instanceof ServerPlayer;
        int last = CORRIDOR_TIME + (player ? 3 : 0);
        if (tickCount == 1) {
            sound(SoundEvents.BEACON_ACTIVATE, 1f, 2f);
            sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, .6f);
            if (runner instanceof ServerPlayer sp) {
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(sp, new com.waylays.arcanes.network.GaleDashPacket((float) d.x, (float) d.y,
                        (float) d.z, CORRIDOR_REACH / CORRIDOR_TIME, CORRIDOR_TIME));
            }
        }
        if (tickCount <= last) {
            if (!player && tickCount <= CORRIDOR_TIME) {
                runner.setDeltaMovement(d.scale(CORRIDOR_REACH / CORRIDOR_TIME));
                runner.hurtMarked = true;
            }
            runner.fallDistance = 0;
            for (LivingEntity e : enemies(CORRIDOR_SIDE + 1, runner.position())) {
                if (e != runner && e.position().distanceTo(runner.position()) < CORRIDOR_SIDE + e.getBbWidth() && hit.add(e.getId())) {
                    hurt(e, power);
                }
            }
        } else if (!burst()) {
            Vec3 rel = runner.position().subtract(from);
            this.entityData.set(DATA_END, new Vector3f((float) rel.x, (float) rel.y, (float) rel.z));
            setBurst();
            sound(SoundEvents.AMETHYST_CLUSTER_BREAK, 1f, 1.2f);
            if (!player) {
                runner.setDeltaMovement(runner.getDeltaMovement().scale(.3));
                runner.hurtMarked = true;
            }
        }
    }

    // ---------------------------------------------------------------- Reality Melt

    private void melt() {
        if (tickCount == 1) {
            sound(SoundEvents.RESPAWN_ANCHOR_CHARGE, 1f, .6f);
            sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1f, .5f);
        }
        if (tickCount % 20 == 0) {
            sound(SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, .8f, .6f);
        }
        float r = MELT_R * Math.min(1, tickCount / 12f);
        for (LivingEntity e : enemies(r + 1, position())) {
            Vec3 rel = e.position().subtract(position());
            if (rel.x * rel.x + rel.z * rel.z > r * r || Math.abs(rel.y) > 1.5) {
                continue;
            }
            // Sinking: slowed almost to stillness, burned
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 3, false, true, true));
            if (tickCount % MELT_EVERY == 0) {
                hurtEvery(e, power, MELT_EVERY);
            }
        }
    }

    // ---------------------------------------------------------------- Rift

    private void rift() {
        if (tickCount == 1) {
            sound(SoundEvents.END_PORTAL_SPAWN, .8f, 1.4f);
            sound(SoundEvents.GLASS_BREAK, 1.4f, .5f);
            SpellUtil.cameraShake(level(), position(), 8, 12);
        }
        if (tickCount % 20 == 0) {
            sound(SoundEvents.PORTAL_AMBIENT, 1f, .6f);
        }
        if (tickCount > getLife() - 10) {
            return;
        }
        Vec3 core = position().add(0, RIFT_H * .5, 0);
        for (LivingEntity e : enemies(RIFT_PULL, core)) {
            Vec3 rel = e.position().add(0, e.getBbHeight() * .5, 0).subtract(core);
            double flat = Math.sqrt(rel.x * rel.x + rel.z * rel.z);
            if (flat < 1.3 && Math.abs(rel.y) < RIFT_H * .5) {
                // Swallowed and spat out elsewhere
                Integer last = lastHurt.get(e.getId());
                if (last != null && tickCount - last < 20) {
                    continue;
                }
                hurtEvery(e, power, 20);
                for (int tries = 0; tries < 8; tries++) {
                    double a = random.nextDouble() * Math.PI * 2, d = 6 + random.nextDouble() * 6;
                    if (e.randomTeleport(getX() + Math.cos(a) * d, getY() + 2, getZ() + Math.sin(a) * d, true)) {
                        break;
                    }
                }
                e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0, false, true, true));
                if (e instanceof Mob mob) {
                    mob.setTarget(null);
                }
                continue;
            }
            Vec3 in = new Vec3(-rel.x, 0, -rel.z).normalize();
            double k = Math.min(.3, .06 + (RIFT_PULL - flat) * .03);
            Vec3 v = e.getDeltaMovement();
            e.setDeltaMovement(v.x * .7 + in.x * k, v.y, v.z * .7 + in.z * k);
            e.hurtMarked = true;
        }
    }

    // ---------------------------------------------------------------- Eyes Beyond

    private void gaze() {
        Entity t = target();
        LivingEntity foe = t instanceof LivingEntity l && l.isAlive() && l.distanceToSqr(this) < 64 * 64 ? l : null;
        if (t != null && foe == null) {
            // The foe they stared at is gone: they close
            this.entityData.set(DATA_TARGET, -1);
            this.entityData.set(DATA_LIFE, Math.min(getLife(), tickCount + 10));
        }
        if (foe != null) {
            setPos(foe.position());
        }
        if (tickCount == 1) {
            sound(SoundEvents.ELDER_GUARDIAN_CURSE, .6f, 1.6f);
            sound(SoundEvents.ILLUSIONER_PREPARE_BLINDNESS, 1f, .7f);
        }
        if (foe != null && tickCount % 5 == 0) {
            foe.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20, 0, false, false, true));
            foe.removeEffect(MobEffects.INVISIBILITY);
        }
        if (tickCount > 10 && tickCount % GAZE_EVERY == 0) {
            LivingEntity struck = foe;
            if (struck == null) {
                List<LivingEntity> near = enemies(GAZE_R + 4, position().add(0, 1, 0));
                struck = near.isEmpty() ? null : near.get(0);
            }
            if (struck != null) {
                hurt(struck, power);
                sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 1.9f);
            }
        }
    }

    // ---------------------------------------------------------------- Colorless World

    private void colorless() {
        if (tickCount == 1) {
            sound(SoundEvents.BEACON_DEACTIVATE, 1.4f, .5f);
            sound(SoundEvents.ILLUSIONER_CAST_SPELL, 1f, .6f);
        }
        if (tickCount % 30 == 0) {
            sound(SoundEvents.BEACON_AMBIENT, 1f, .5f);
        }
        for (LivingEntity e : enemies(COLORLESS_R, position().add(0, 1, 0))) {
            if (tickCount % 20 == 1) {
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, 1, false, true, true));
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 25, 1, false, true, true));
            }
            if (tickCount % COLORLESS_EVERY == 0) {
                // A glitch: thrown a little way, losing whoever it was after
                double a = random.nextDouble() * Math.PI * 2, d = .8 + random.nextDouble() * 1.2;
                e.randomTeleport(e.getX() + Math.cos(a) * d, e.getY() + .5, e.getZ() + Math.sin(a) * d, false);
                if (e instanceof Mob mob) {
                    mob.setTarget(null);
                }
                hurtEvery(e, power * .5f, 30);
            }
        }
    }

    // ---------------------------------------------------------------- Pixel Cascade

    private void cascade() {
        int life = getLife();
        if (tickCount == 1) {
            sound(SoundEvents.BEACON_POWER_SELECT, 1.4f, .5f);
            sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.6f, .5f);
        }
        int beamAt = life - CASCADE_BEAM;
        // The columns: one starts falling every few ticks, and strikes where it lands
        int landing = tickCount - CASCADE_FALL;
        if (landing >= 10 && landing < beamAt - 6 && landing % CASCADE_EVERY == 0) {
            int k = landing / CASCADE_EVERY;
            Vec3 at = position().add(column(getId(), k));
            level().playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, .7f, .8f + hash(k) * .6f);
            for (LivingEntity e : enemies(1.6, at.add(0, 1, 0))) {
                hurt(e, power * .5f);
            }
        }
        if (tickCount == beamAt) {
            sound(SoundEvents.BEACON_ACTIVATE, 2f, 1.4f);
            sound(SoundEvents.TOTEM_USE, 1f, 1.6f);
            SpellUtil.cameraShake(level(), position(), 14, CASCADE_R + 6);
            for (LivingEntity e : enemies(CASCADE_R, position().add(0, 1, 0))) {
                Vec3 out = e.position().subtract(position());
                double d = Math.sqrt(out.x * out.x + out.z * out.z);
                hurt(e, power * 2f * (float) (1 - .5 * d / CASCADE_R));
                Vec3 push = d < .1 ? Vec3.ZERO : new Vec3(out.x, 0, out.z).normalize().scale(1.2);
                e.setDeltaMovement(push.x, .5, push.z);
                e.hurtMarked = true;
            }
        }
    }

    // ---------------------------------------------------------------- Transcendence

    private void transcend() {
        Entity caster = getOwner();
        if (!(caster instanceof LivingEntity saint) || !saint.isAlive()) {
            discard();
            return;
        }
        setPos(saint.position());
        if (tickCount == 1) {
            sound(SoundEvents.BEACON_ACTIVATE, 2f, .7f);
            sound(SoundEvents.TOTEM_USE, 1f, .8f);
            saint.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 30, 0, false, false, true));
        }
        if (tickCount == 30) {
            saint.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, getLife() - 30 + 20, 0, false, false, true));
        }
        if (tickCount % 10 == 1) {
            saint.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 15, 4, false, false, true));
            saint.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 15, 1, false, false, true));
        }
        if (tickCount % 20 == 0) {
            sound(SoundEvents.BEACON_AMBIENT, 1.2f, 1.6f);
        }
        saint.fallDistance = 0;
        for (LivingEntity e : enemies(TRANSCEND_R, saint.position().add(0, 1, 0))) {
            if (e == saint) {
                continue;
            }
            if (hurtEvery(e, power * .5f, 10)) {
                Vec3 out = e.position().subtract(saint.position());
                Vec3 push = new Vec3(out.x, 0, out.z).normalize().scale(.5);
                e.setDeltaMovement(push.x, .2, push.z);
                e.hurtMarked = true;
                e.igniteForSeconds(2);
            }
        }
    }
}
