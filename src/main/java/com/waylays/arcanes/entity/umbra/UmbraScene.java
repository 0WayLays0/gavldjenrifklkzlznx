package com.waylays.arcanes.entity.umbra;

import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.umbra.TotalEclipseSpell;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.cosmos.Cosmos;
import com.waylays.arcanes.spells.umbra.BlackRiftSpell;
import com.waylays.arcanes.spells.umbra.WorldInHandSpell;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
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
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The void at work (Void Magic, the school of the Eclipse). Each spell is a kind of this scene: its renderer draws the
 * kind, it does the kind's work as it ticks.
 * <ul>
 * <li>{@link Kind#RIFT}: the world torn open (Black Rift): a cut of nothing standing in the air, that draws in those near it
 * and swallows what is shot past it, till its caster steps out of it, or its time is up, and it snaps shut.</li>
 * <li>{@link Kind#ERASURE}: a foe smashed flat into their own shadow, burned on the ground (Erasure): out of reach of
 * all until they rise from it, or never, if the blow was their last.</li>
 * <li>{@link Kind#ORB}: a foe shut in a ball of pure darkness over the caster's palm (World in Hand), held, then thrown.</li>
 * <li>{@link Kind#TENDRILS}: a torrent of black tendrils poured from the hand (Devouring Tendrils): it seizes those it
 * meets, swings them about as the caster looks about, and dashes them down when it is let go.</li>
 * <li>{@link Kind#ECLIPSE}: the sun put out (Total Eclipse): a black sun over the land, every shadow on it long; again and
 * again those of its foes stand up behind them and strike; then totality, when there is nothing at all but eyes.</li>
 * <li>{@link Kind#BURST}: the void closing again (a cut snapped shut, a ball broken).</li>
 * </ul>
 */
public class UmbraScene extends SpellEffectEntity {
    public enum Kind { RIFT, ERASURE, ORB, TENDRILS, ECLIPSE, BURST }

    /** Black Rift: how long it takes to open, and to snap shut; half its height; how far it draws from, bites, swallows shots, and strikes as it shuts. */
    public static final int RIFT_OPENING = 9, RIFT_SHUT = 5;
    public static final float RIFT_HALF = 2.2f, RIFT_PULL = 7, RIFT_BITE = 2.4f, RIFT_SWALLOW = 3.2f, RIFT_SNAP = 4.5f;
    /** Erasure: the body gone to darkness, smashed flat (the blow lands then), and how long it takes to rise again. */
    public static final int ERASED = 4, FLAT = 8, RISING = 9;
    /** How long the shadow of one it killed stays on the ground; under what share of their life it erases for good. */
    public static final int BURNT = 200;
    public static final float FOR_GOOD = .2f;
    /** World in Hand: how long the ball takes to close, how fast it is thrown, how far it can go. */
    public static final int CLOSING = 10, THROWN_LIFE = 36;
    public static final float THROW_SPEED = 1.5f, BURST_R = 4;
    /** How tall the one held is made. */
    public static final float HELD_TALL = .34f;
    /** Devouring Tendrils: how far they run, how near they must pass, how often they crush, how many they can hold up at once. */
    public static final float TENDRILS_RANGE = 30, TENDRILS_R = 1.6f;
    public static final int TENDRILS_EVERY = 10, SEIZED = 8;
    /**
     * Total Eclipse: how long the black sun takes to cover the other, how often shadows stand up, how long they take to, how
     * long after that they are gone; how many at most; what a shadow's blow is worth; totality: how long, what its end is worth.
     */
    public static final int COVERS = 44, SHADOWS_EVERY = 56, STANDS_UP = 16, SHADOW_GONE = 12, SHADOWS = 20, TOTALITY = 56, DAWN = 20;
    public static final float SHADOW_BLOW = .8f, TOTALITY_BLOW = 4;

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(UmbraScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(UmbraScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SIZE = SynchedEntityData.defineId(UmbraScene.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> DATA_AIM = SynchedEntityData.defineId(UmbraScene.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> DATA_CASTER = SynchedEntityData.defineId(UmbraScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TARGET = SynchedEntityData.defineId(UmbraScene.class, EntityDataSerializers.INT);
    /** When its state last changed, or it last struck. */
    private static final EntityDataAccessor<Integer> DATA_FLASH = SynchedEntityData.defineId(UmbraScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BORN = SynchedEntityData.defineId(UmbraScene.class, EntityDataSerializers.INT);
    /** Erasure: 0 falling or down, 1 rising, 2 never to rise. The ball: 0 held, 1 thrown. The rift: 1 closing. The eclipse: 1 totality, 2 day coming back. */
    private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(UmbraScene.class, EntityDataSerializers.INT);
    /** The tendrils: where they run to. The ball: where the one in it stood. */
    private static final EntityDataAccessor<Vector3f> DATA_END = SynchedEntityData.defineId(UmbraScene.class, EntityDataSerializers.VECTOR3);
    /** Those the rift draws in, or the tendrils hold up; whose shadows stand up, and since when (At). */
    private static final EntityDataAccessor<CompoundTag> DATA_STRUCK = SynchedEntityData.defineId(UmbraScene.class, EntityDataSerializers.COMPOUND_TAG);

    private static final net.minecraft.resources.ResourceLocation SHRUNK = ArcanesOublies.id("world_in_hand");

    @Nullable
    private AbstractSpell spell;
    private int spellLevel = 1;
    private float power = 1;
    private int strikes;
    private int heldUntil;
    /** The rift: how many shots it has swallowed. */
    private int swallowed;
    /** The tendrils: those they hold, and how far along each is held. */
    private final Map<Integer, Double> seized = new HashMap<>();
    /** The ball: the one in it is let go (until then nothing takes them out). */
    private boolean lettingGo;
    /** Client: the one it works on, kept once they are gone (their shadow stays), and the tendrils' end as drawn. */
    @Nullable
    public LivingEntity seen;
    public Vec3 endO, end;

    public UmbraScene(EntityType<? extends UmbraScene> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** A scene of {@code kind} at {@code at}, facing {@code aim}, {@code size} big, lasting {@code life} ticks. */
    public static UmbraScene spawn(Level level, @Nullable LivingEntity caster, @Nullable AbstractSpell spell, int spellLevel, Kind kind, Vec3 at, Vec3 aim,
                                   float size, int life, float power) {
        UmbraScene s = new UmbraScene(ModEntities.UMBRA_SCENE.get(), level);
        s.setOwner(caster);
        s.spell = spell;
        s.spellLevel = spellLevel;
        s.power = power;
        Vec3 d = aim.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : aim.normalize();
        s.entityData.set(DATA_KIND, kind.ordinal());
        s.entityData.set(DATA_LIFE, life);
        s.entityData.set(DATA_SIZE, size);
        s.entityData.set(DATA_AIM, d.toVector3f());
        s.entityData.set(DATA_CASTER, caster == null ? -1 : caster.getId());
        s.entityData.set(DATA_BORN, (int) level.getGameTime());
        s.moveTo(at.x, at.y, at.z, 0, 0);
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
        builder.define(DATA_TARGET, -1);
        builder.define(DATA_FLASH, -1000);
        builder.define(DATA_BORN, 0);
        builder.define(DATA_STATE, 0);
        builder.define(DATA_END, new Vector3f());
        builder.define(DATA_STRUCK, new CompoundTag());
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
        return new Vec3(this.entityData.get(DATA_AIM));
    }

    @Nullable
    public LivingEntity caster() {
        int id = this.entityData.get(DATA_CASTER);
        return id >= 0 && level().getEntity(id) instanceof LivingEntity e ? e : null;
    }

    @Nullable
    public LivingEntity target() {
        int id = this.entityData.get(DATA_TARGET);
        return id >= 0 && level().getEntity(id) instanceof LivingEntity e ? e : null;
    }

    public void setTarget(@Nullable Entity e) {
        this.entityData.set(DATA_TARGET, e == null ? -1 : e.getId());
    }

    public int state() {
        return this.entityData.get(DATA_STATE);
    }

    private void setState(int v) {
        this.entityData.set(DATA_STATE, v);
        flash();
    }

    /** Ticks since it came (the same on every side, whenever it was first seen), with the partial tick. */
    public float age(float partialTicks) {
        return (float) (level().getGameTime() - this.entityData.get(DATA_BORN)) + partialTicks;
    }

    public float sinceFlash(float partialTicks) {
        return ((int) level().getGameTime() - this.entityData.get(DATA_FLASH)) + partialTicks;
    }

    private void flash() {
        this.entityData.set(DATA_FLASH, (int) level().getGameTime());
    }

    /** The ids of those the rift draws in, or the tendrils hold up. */
    public int[] struck() {
        return this.entityData.get(DATA_STRUCK).getIntArray("Ids");
    }

    private void setStruck(List<Integer> ids) {
        int[] now = ids.stream().mapToInt(Integer::intValue).toArray();
        if (!Arrays.equals(now, struck())) {
            CompoundTag tag = new CompoundTag();
            tag.putIntArray("Ids", now);
            this.entityData.set(DATA_STRUCK, tag);
        }
    }

    /** Where the tendrils run to; where the one in the ball stood. */
    public Vec3 end() {
        return new Vec3(this.entityData.get(DATA_END));
    }

    public void setEnd(Vec3 at) {
        this.entityData.set(DATA_END, at.toVector3f());
    }

    public int strikes() {
        return strikes;
    }

    /** Whether the one under it is out of the world for now (nothing but the void can touch them). */
    public boolean outOfReach() {
        return !isRemoved() && (getKind() == Kind.ORB && !lettingGo || getKind() == Kind.ERASURE && state() == 0 && age(0) >= FLAT);
    }

    // ---------------------------------------------------------------- finding them

    @Nullable
    private static UmbraScene find(LivingEntity caster, Kind kind, double reach) {
        for (UmbraScene s : caster.level().getEntitiesOfClass(UmbraScene.class, caster.getBoundingBox().inflate(reach),
                s -> !s.isRemoved() && s.getKind() == kind && caster.getUUID().equals(s.getOwnerUUID()))) {
            return s;
        }
        return null;
    }

    /** Server: the rift {@code e} has open (not one already snapping shut), if any. */
    @Nullable
    public static UmbraScene riftOf(LivingEntity e) {
        UmbraScene s = find(e, Kind.RIFT, 64);
        return s != null && s.state() == 0 ? s : null;
    }

    /** Server: the ball of darkness {@code e} holds over their palm (not one already thrown), if any. */
    @Nullable
    public static UmbraScene orbOf(LivingEntity e) {
        UmbraScene s = find(e, Kind.ORB, 8);
        return s != null && s.state() == 0 ? s : null;
    }

    // ---------------------------------------------------------------- the work on the server

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    private void sound(Holder<SoundEvent> sound, float volume, float pitch) {
        sound(sound.value(), volume, pitch);
    }

    private List<LivingEntity> enemies(double radius, Vec3 at) {
        return SpellUtil.enemiesAround(level(), at, radius, getLivingOwner(), e -> !e.isSpectator());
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
        e.addEffect(new MobEffectInstance(effect, ticks, amplifier, false, false, true));
    }

    private void ink(Vec3 at, int count, double spread) {
        SpellUtil.particles(level(), ParticleTypes.SQUID_INK, at.x, at.y, at.z, count, spread, spread, spread, .02);
    }

    private void burst(Vec3 at, float size) {
        spawn(level(), getLivingOwner(), spell, spellLevel, Kind.BURST, at, new Vec3(0, 1, 0), size, 18, 0);
    }

    @Override
    public void tick() {
        super.tick();
        Kind kind = getKind();
        if (level().isClientSide) {
            clientTick(kind);
            return;
        }
        LivingEntity caster = getLivingOwner();
        if (kind == Kind.BURST) {
            if (tickCount > getLife()) {
                discard();
            }
            return;
        }
        if (kind != Kind.ERASURE && (caster == null || !caster.isAlive())) {
            over();
            return;
        }
        switch (kind) {
            case RIFT -> rift(caster);
            case ERASURE -> erasure();
            case ORB -> orb(caster);
            case TENDRILS -> tendrils(caster);
            case ECLIPSE -> eclipse(caster);
            default -> {
            }
        }
    }

    private void clientTick(Kind kind) {
        long now = level().getGameTime();
        switch (kind) {
            case ERASURE -> {
                LivingEntity t = target();
                if (t != null) {
                    seen = t;
                }
                if (seen != null) {
                    VoidForms.mark(seen.getId(), getId(), now);
                }
            }
            case ORB -> {
                LivingEntity caster = caster();
                if (state() == 0 && caster != null) {
                    // Kept on the palm by the client itself (a place sent each tick trails behind the hand)
                    Vec3 at = palm(caster, 1);
                    xo = xOld = getX();
                    yo = yOld = getY();
                    zo = zOld = getZ();
                    setPos(at.x, at.y, at.z);
                }
            }
            case TENDRILS -> {
                endO = end;
                end = end();
                if (endO == null) {
                    endO = end;
                }
            }
            default -> {
            }
        }
    }

    /** It is over: what it held is let go. */
    private void over() {
        if (getKind() == Kind.ORB) {
            letGo(position());
        }
        discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && !isRemoved()) {
            if (getKind() == Kind.ORB && !lettingGo) {
                letGo(position());
            } else if (getKind() == Kind.RIFT && getLivingOwner() != null) {
                BlackRiftSpell.closeRecast(getLivingOwner());
            } else if (getKind() == Kind.ERASURE && target() != null) {
                target().removeEffect(ModEffects.VOID_HELD);
            }
        }
        super.remove(reason);
    }

    // ---------------------------------------------------------------- Black Rift

    private void rift(LivingEntity caster) {
        if (tickCount == 1) {
            sound(ModSounds.VOID_RIFT.get(), 2.5f, 1);
            SpellUtil.cameraShake(level(), position(), 6, 14);
        }
        if (state() == 1) {
            if (sinceFlash(0) >= RIFT_SHUT) {
                snap();
            }
            return;
        }
        if (tickCount >= getLife()) {
            shut(caster);
            return;
        }
        if (tickCount < RIFT_OPENING / 2) {
            return;
        }
        Vec3 heart = position();
        List<LivingEntity> near = enemies(RIFT_PULL, heart);
        near.sort(Comparator.comparingDouble(e -> e.distanceToSqr(heart)));
        for (LivingEntity e : near) {
            Vec3 in = heart.subtract(e.getBoundingBox().getCenter());
            double d = in.length();
            if (!tooVast(e) && d > .5) {
                double pull = (.07 + .13 * Math.max(0, 1 - d / RIFT_PULL)) * (1 - .8 * Math.min(1, e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)));
                e.setDeltaMovement(e.getDeltaMovement().scale(.86).add(in.x / d * pull, in.y / d * pull * .7, in.z / d * pull));
                e.hurtMarked = true;
                e.resetFallDistance();
            }
            if (tickCount % 10 == 0) {
                effect(e, MobEffects.MOVEMENT_SLOWDOWN, 20, 1);
                if (d <= RIFT_BITE + e.getBbWidth() * .5) {
                    hurt(e, power * .35f);
                }
            }
        }
        if (tickCount % 4 == 0) {
            setStruck(near.stream().limit(6).map(Entity::getId).toList());
        }
        // What is shot past it goes in, and does not come out: it shuts the harder for it
        for (Projectile shot : level().getEntitiesOfClass(Projectile.class, new AABB(heart, heart).inflate(RIFT_SWALLOW))) {
            Entity by = shot.getOwner();
            if (by != null && by != caster && !SpellUtil.isAlly(caster, by) && !shot.isRemoved()) {
                swallowed++;
                ink(shot.position(), 4, .1);
                shot.discard();
                sound(SoundEvents.SOUL_ESCAPE.value(), 1.4f, .5f);
            }
        }
        if (tickCount % 40 == 20) {
            sound(SoundEvents.WARDEN_AMBIENT, .7f, .5f);
        }
    }

    /** Cast again: the caster is gone from where they stand, and steps out of the rift, which snaps shut behind them. */
    public void stepThrough(LivingEntity caster) {
        if (getKind() != Kind.RIFT || state() != 0) {
            return;
        }
        burst(caster.position().add(0, caster.getBbHeight() * .5, 0), 1);
        if (caster.isPassenger()) {
            caster.stopRiding();
        }
        Vec3 out = SpellUtil.groundAt(level(), position().subtract(0, RIFT_HALF, 0), 4, Mth.ceil(caster.getBbHeight()));
        caster.teleportTo(out.x, out.y, out.z);
        caster.resetFallDistance();
        shut(caster);
    }

    private void shut(LivingEntity caster) {
        setState(1);
        BlackRiftSpell.closeRecast(caster);
    }

    /** It snaps shut on those it has drawn in. */
    private void snap() {
        Vec3 heart = position();
        float blow = power * (1 + .2f * Math.min(5, swallowed));
        for (LivingEntity e : enemies(RIFT_SNAP, heart)) {
            if (hurt(e, blow)) {
                Vec3 away = e.position().subtract(heart).multiply(1, 0, 1);
                away = away.lengthSqr() < 1.0E-4 ? aim() : away.normalize();
                e.setDeltaMovement(away.scale(.9).add(0, .5, 0));
                e.hurtMarked = true;
            }
        }
        burst(heart, 2.4f);
        SpellUtil.cameraShake(level(), heart, 10, 18);
        sound(ModSounds.VOID_ERASE.get(), 3, .7f);
        discard();
    }

    // ---------------------------------------------------------------- Erasure

    /** How much harder the blow falls on one already wounded: from 1 (unhurt) to 3 (about to die). */
    public static float weight(LivingEntity e) {
        return 1 + 2 * Mth.clamp(1 - e.getHealth() / Math.max(1, e.getMaxHealth()), 0, 1);
    }

    /** What the blow does to {@code e}: under a fifth of their life, no one but a boss is spared. */
    private float blow(LivingEntity e) {
        return !tooVast(e) && e.getHealth() <= e.getMaxHealth() * FOR_GOOD ? Math.max(power * 3, e.getMaxHealth() * 20) : power * weight(e);
    }

    private void erasure() {
        LivingEntity t = target();
        if (state() == 2) {
            // Only their shadow is left
            if (tickCount > getLife()) {
                discard();
            }
            return;
        }
        if (t == null || !t.isAlive()) {
            if (tickCount > ERASED && state() == 0) {
                setState(2);
                setLife(tickCount + BURNT);
            } else {
                discard();
            }
            return;
        }
        follow(t, 0);
        if (tickCount == 1) {
            sound(ModSounds.VOID_ERASE.get(), 2.2f, 1);
        }
        if (state() == 0) {
            if (tickCount % 5 == 1) {
                effect(t, ModEffects.VOID_HELD, 14, 0);
            }
            if (tickCount == FLAT) {
                SpellUtil.cameraShake(level(), position(), 12, 16);
                ink(t.position().add(0, .2, 0), 24, .45);
                sound(SoundEvents.WARDEN_ATTACK_IMPACT, 1.6f, .5f);
                hurt(t, blow(t));
            } else if (tickCount >= getSize()) {
                // Out of the ground they come
                setState(1);
                setLife(tickCount + RISING + 6);
                sound(SoundEvents.SOUL_ESCAPE, 2, .6f);
            }
        } else if (sinceFlash(0) == RISING) {
            t.removeEffect(ModEffects.VOID_HELD);
            hurt(t, power * .25f);
            t.setDeltaMovement(t.getDeltaMovement().add(0, .45, 0));
            t.hurtMarked = true;
        }
        if (tickCount > getLife()) {
            discard();
        }
    }

    // ---------------------------------------------------------------- World in Hand

    /** Where the ball hangs: over the caster's open hand, before them and a little to their right. */
    public static Vec3 palm(LivingEntity caster, float partialTicks) {
        Vec3 look = caster.getViewVector(partialTicks);
        float yaw = caster.getViewYRot(partialTicks) * Mth.DEG_TO_RAD;
        Vec3 right = new Vec3(-Mth.cos(yaw), 0, -Mth.sin(yaw));
        float s = caster.getBbHeight() / 1.8f;
        return caster.getEyePosition(partialTicks).add(look.scale(1.0 * s)).add(right.scale(.42 * s)).add(0, -.3 * s, 0);
    }

    private void shrink(LivingEntity t, float how) {
        AttributeInstance scale = t.getAttribute(Attributes.SCALE);
        if (scale == null) {
            return;
        }
        scale.removeModifier(SHRUNK);
        if (how > 0) {
            float small = Mth.clamp(HELD_TALL / Math.max(.4f, t.getBbHeight() / Math.max(.05f, t.getScale())), .05f, .9f);
            scale.addTransientModifier(new AttributeModifier(SHRUNK, -(1 - small) * how, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        t.refreshDimensions();
    }

    private void orb(LivingEntity caster) {
        LivingEntity t = target();
        if (t == null || !t.isAlive()) {
            lettingGo = true;
            burst(position(), .6f);
            discard();
            return;
        }
        if (state() == 0) {
            Vec3 at = palm(caster, 1);
            setPos(at.x, at.y, at.z);
        }
        if (tickCount == 1) {
            sound(ModSounds.VOID_ORB.get(), 1.8f, 1);
            burst(t.position().add(0, t.getBbHeight() * .5, 0), 1);
        }
        if (t.getVehicle() != this) {
            t.ejectPassengers();
            t.startRiding(this, true);
        }
        if (tickCount <= CLOSING) {
            shrink(t, tickCount / (float) CLOSING);
        }
        if (tickCount % 5 == 1) {
            effect(t, ModEffects.VOID_HELD, 14, 0);
        }
        if (state() == 0) {
            if (tickCount % 20 == 0) {
                hurt(t, power * .12f);
            }
            if (tickCount >= getLife()) {
                // Held too long, it is thrown where they look
                hurl(caster);
            }
            return;
        }
        // Thrown: straight on, till it meets a wall or another foe
        Vec3 from = position(), to = from.add(aim().scale(THROW_SPEED));
        HitResult block = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 stop = block.getType() == HitResult.Type.MISS ? to : block.getLocation().subtract(aim().scale(.35));
        boolean met = block.getType() != HitResult.Type.MISS;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(from, stop).inflate(.6),
                e -> e.isAlive() && e != caster && e != t && !SpellUtil.isAlly(caster, e))) {
            if (e.getBoundingBox().inflate(.4).clip(from, stop).isPresent()) {
                stop = e.position().add(0, e.getBbHeight() * .5, 0);
                met = true;
                break;
            }
        }
        setPos(stop.x, stop.y, stop.z);
        if (tickCount % 2 == 0) {
            ink(stop, 2, .08);
        }
        if (met || sinceFlash(0) > THROWN_LIFE) {
            shatter(stop, t);
        }
    }

    /** The ball leaves the hand the way its caster looks. */
    public void hurl(LivingEntity caster) {
        if (getKind() != Kind.ORB || state() != 0) {
            return;
        }
        this.entityData.set(DATA_AIM, caster.getLookAngle().toVector3f());
        setState(1);
        WorldInHandSpell.closeRecast(caster);
        sound(SoundEvents.BREEZE_SHOOT, 1.2f, 1.4f);
    }

    private void shatter(Vec3 at, LivingEntity t) {
        letGo(at);
        hurt(t, power);
        for (LivingEntity e : enemies(BURST_R, at)) {
            if (e != t && hurt(e, power * .6f)) {
                Vec3 away = e.position().subtract(at).multiply(1, 0, 1);
                away = away.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : away.normalize();
                e.setDeltaMovement(e.getDeltaMovement().add(away.scale(.6)).add(0, .35, 0));
                e.hurtMarked = true;
            }
        }
        burst(at, 2.6f);
        sound(ModSounds.VOID_ERASE.get(), 2.4f, .85f);
        SpellUtil.cameraShake(level(), at, 10, 14);
        discard();
    }

    /** The one in the ball comes out of it, their own size again, on the ground near {@code at}. */
    private void letGo(Vec3 at) {
        lettingGo = true;
        LivingEntity caster = getLivingOwner();
        if (caster != null) {
            WorldInHandSpell.closeRecast(caster);
        }
        LivingEntity t = target();
        if (t == null) {
            return;
        }
        if (t.getVehicle() == this) {
            t.stopRiding();
        }
        shrink(t, 0);
        t.removeEffect(ModEffects.VOID_HELD);
        Vec3 ground = SpellUtil.groundAt(level(), at, 3, Mth.ceil(t.getBbHeight()));
        t.teleportTo(ground.x, ground.y, ground.z);
        t.resetFallDistance();
        t.setDeltaMovement(0, .25, 0);
        t.hurtMarked = true;
    }

    /** Whether it keeps {@code rider} in (they cannot step out of the ball). */
    public boolean keeps(Entity rider) {
        return !isRemoved() && !lettingGo && getKind() == Kind.ORB && rider == target();
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        move.accept(passenger, getX(), getY() - passenger.getBbHeight() * .5, getZ());
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    // ---------------------------------------------------------------- Devouring Tendrils

    /** Keeps the caster's tendrils out a few more ticks (loosing them if they are not out yet). */
    public static UmbraScene holdTendrils(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float damage) {
        UmbraScene out = find(caster, Kind.TENDRILS, 6);
        if (out == null) {
            Vec3 at = palm(caster, 1);
            out = spawn(level, caster, spell, spellLevel, Kind.TENDRILS, at, caster.getLookAngle(), TENDRILS_RANGE, 100000, damage);
            out.setEnd(at.add(caster.getLookAngle().scale(3)));
            out.sound(ModSounds.VOID_TENDRILS.get(), 2, .8f);
            SpellUtil.cameraShake(level, at, 6, 10);
        }
        out.power = damage;
        out.heldUntil = out.tickCount + 4;
        return out;
    }

    /** A point of the torrent: from the hand, out along the caster's look, bent towards an end that lags behind it. */
    public static Vec3 torrentAt(Vec3 hand, Vec3 look, Vec3 end, double t) {
        double len = hand.distanceTo(end);
        Vec3 mid = hand.add(look.scale(len * .55));
        double u = 1 - t;
        return hand.scale(u * u).add(mid.scale(2 * u * t)).add(end.scale(t * t));
    }

    private void tendrils(LivingEntity caster) {
        if (tickCount > heldUntil) {
            dash(caster);
            discard();
            return;
        }
        Vec3 hand = palm(caster, 1), look = caster.getLookAngle();
        setPos(hand.x, hand.y, hand.z);
        Vec3 to = hand.add(look.scale(TENDRILS_RANGE));
        HitResult block = level().clip(new ClipContext(caster.getEyePosition(), to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        Vec3 aimed = block.getType() == HitResult.Type.MISS ? to : block.getLocation();
        // They are heavy: their end trails after the hand, and sweeps
        Vec3 end = end().lerp(aimed, .3);
        setEnd(end);
        if (tickCount % 30 == 1) {
            sound(ModSounds.VOID_TENDRILS.get(), 1.8f, 1);
        }
        double len = Math.max(1, hand.distanceTo(end));
        // Those they hold are carried where the torrent goes, and drawn in along it
        for (var it = seized.entrySet().iterator(); it.hasNext(); ) {
            var held = it.next();
            if (!(level().getEntity(held.getKey()) instanceof LivingEntity e) || !e.isAlive() || e.distanceToSqr(caster) > 42 * 42) {
                it.remove();
                continue;
            }
            held.setValue(Math.max(Math.min(4, len), held.getValue() - .1));
            Vec3 place = torrentAt(hand, look, end, Math.min(1, held.getValue() / len)).subtract(0, e.getBbHeight() * .5, 0);
            Vec3 pull = place.subtract(e.position()).scale(.35);
            e.setDeltaMovement(pull.lengthSqr() > 1.2 * 1.2 ? pull.normalize().scale(1.2) : pull);
            e.hurtMarked = true;
            e.resetFallDistance();
            effect(e, MobEffects.MOVEMENT_SLOWDOWN, 10, 4);
        }
        if (tickCount % 2 == 0) {
            int steps = 14;
            Vec3 before = hand;
            for (int k = 1; k <= steps; k++) {
                Vec3 a = before, at = torrentAt(hand, look, end, k / (double) steps);
                for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(a, at).inflate(TENDRILS_R), e -> e.isAlive() && !SpellUtil.isAlly(caster, e))) {
                    AABB body = e.getBoundingBox().inflate(TENDRILS_R * .8);
                    if (!body.contains(at) && body.clip(a, at).isEmpty()) {
                        continue;
                    }
                    if (tickCount % TENDRILS_EVERY == 0) {
                        hurt(e, power);
                    }
                    if (!tooVast(e) && seized.size() < SEIZED && !seized.containsKey(e.getId())) {
                        seized.put(e.getId(), (double) Mth.clamp((float) hand.distanceTo(e.getBoundingBox().getCenter()), 2, TENDRILS_RANGE));
                        level().playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.SCULK_CLICKING_STOP, SoundSource.PLAYERS, 1.5f, .5f);
                    }
                }
                before = at;
            }
        }
        setStruck(seized.keySet().stream().sorted().toList());
        if (tickCount % 5 == 0) {
            ink(end, 3, .4);
        }
    }

    /** Let go, they dash down whoever they hold. */
    private void dash(LivingEntity caster) {
        for (int id : seized.keySet()) {
            if (level().getEntity(id) instanceof LivingEntity e && e.isAlive()) {
                Vec3 fling = caster.getLookAngle().multiply(.5, 0, .5);
                e.setDeltaMovement(fling.x, -1.4, fling.z);
                e.hurtMarked = true;
                e.resetFallDistance();
                e.invulnerableTime = 0;
                hurt(e, power * 2.5f);
                burst(e.position().add(0, .3, 0), 1.3f);
            }
        }
        if (!seized.isEmpty()) {
            SpellUtil.cameraShake(level(), position(), 8, 24);
            sound(ModSounds.VOID_ERASE.get(), 1.8f, .8f);
        }
        seized.clear();
    }

    // ---------------------------------------------------------------- Total Eclipse

    private void eclipse(LivingEntity caster) {
        float r = getSize();
        if (tickCount == 1) {
            level().playSound(null, getX(), getY(), getZ(), ModSounds.VOID_ECLIPSE.get(), SoundSource.PLAYERS, 8, 1);
        }
        if (tickCount % 12 == 0 && state() < 2) {
            HollowScene.flee(level(), caster, position(), r * .6);
        }
        switch (state()) {
            case 0 -> {
                int since = tickCount - COVERS;
                if (since >= 0 && since % SHADOWS_EVERY == 0 && tickCount < getLife() - TOTALITY) {
                    rise(r);
                }
                if (since >= STANDS_UP && since % SHADOWS_EVERY == STANDS_UP) {
                    for (int id : struck()) {
                        if (level().getEntity(id) instanceof LivingEntity e && e.isAlive()) {
                            e.invulnerableTime = 0;
                            if (hurt(e, power * SHADOW_BLOW) && !tooVast(e)) {
                                Vec3 on = aim().scale(-1);
                                e.setDeltaMovement(e.getDeltaMovement().add(on.x * .5, .28, on.z * .5));
                                e.hurtMarked = true;
                            }
                            level().playSound(null, e.getX(), e.getY(), e.getZ(), ModSounds.VOID_ERASE.get(), SoundSource.PLAYERS, 1.2f, 1.25f);
                        }
                    }
                }
                if (tickCount % 10 == 0 && since >= 0) {
                    for (LivingEntity e : enemies(r, position())) {
                        effect(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 1);
                        effect(e, MobEffects.WEAKNESS, 30, 1);
                    }
                    if (caster.distanceTo(this) <= r) {
                        effect(caster, MobEffects.REGENERATION, 60, 2);
                        effect(caster, MobEffects.DAMAGE_RESISTANCE, 40, 1);
                    }
                }
                if (tickCount >= getLife() - TOTALITY) {
                    TotalEclipseSpell.closeRecast(ModSpells.TOTAL_ECLIPSE.get(), caster);
                    setState(1);
                    level().playSound(null, getX(), getY(), getZ(), ModSounds.VOID_HUSH.get(), SoundSource.PLAYERS, 8, .7f);
                }
            }
            case 1 -> {
                // Nothing at all, for as long as three breaths
                for (LivingEntity e : enemies(r, position())) {
                    if (tickCount % 4 == 0) {
                        effect(e, ModEffects.STUNNED, 8, 0);
                    }
                }
                if (sinceFlash(0) >= TOTALITY) {
                    for (LivingEntity e : enemies(r, position())) {
                        e.invulnerableTime = 0;
                        hurt(e, power * TOTALITY_BLOW);
                    }
                    burst(position().add(0, 1.5, 0), 6);
                    SpellUtil.cameraShake(level(), position(), 24, r);
                    level().playSound(null, getX(), getY(), getZ(), ModSounds.VOID_MONOLITH.get(), SoundSource.PLAYERS, 8, .8f);
                    setState(2);
                }
            }
            default -> {
                if (sinceFlash(0) > DAWN) {
                    discard();
                }
            }
        }
    }

    /** {@code caster}'s black sun, if there is one still to come to its end. */
    @Nullable
    public static UmbraScene eclipseOf(LivingEntity caster) {
        for (UmbraScene s : caster.level().getEntitiesOfClass(UmbraScene.class, caster.getBoundingBox().inflate(160), s -> s.getKind() == Kind.ECLIPSE && !s.isRemoved() && caster.getUUID().equals(s.getOwnerUUID()))) {
            return s;
        }
        return null;
    }

    /** Totality, now. */
    public void hasten() {
        if (getKind() == Kind.ECLIPSE && state() == 0) {
            setLife(Math.min(getLife(), Math.max(tickCount, COVERS) + TOTALITY));
        }
    }

    /** The shadows of its foes stand up behind them, the nearest to the middle first. */
    private void rise(float r) {
        List<LivingEntity> foes = enemies(r, position());
        foes.sort(Comparator.comparingDouble(e -> e.distanceToSqr(this)));
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("Ids", foes.stream().limit(SHADOWS).map(Entity::getId).toList());
        tag.putInt("At", (int) level().getGameTime());
        this.entityData.set(DATA_STRUCK, tag);
        if (!foes.isEmpty()) {
            level().playSound(null, getX(), getY(), getZ(), ModSounds.VOID_WAVE.get(), SoundSource.PLAYERS, 5, .8f);
        }
    }

    /** How long ago the shadows began to stand up. */
    public float sinceRise(float partialTicks) {
        return ((int) level().getGameTime() - this.entityData.get(DATA_STRUCK).getInt("At")) + partialTicks;
    }

    /** How much of the other sun the black one covers (0 to 1). */
    public float covered(float partialTicks) {
        float in = Mth.clamp(age(partialTicks) / COVERS, 0, 1);
        return state() == 2 ? 1 - Mth.clamp(sinceFlash(partialTicks) / DAWN, 0, 1) : in * in * (3 - 2 * in);
    }

    /** How near to nothing the light is in totality (0 to 1). */
    public float totality(float partialTicks) {
        float since = sinceFlash(partialTicks);
        return state() == 1 ? Mth.clamp(since / 12, 0, 1) : state() == 2 ? 1 - Mth.clamp(since / 3, 0, 1) : 0;
    }

    /** Who cannot be taken out of the world for long: bosses. */
    public static boolean tooVast(LivingEntity e) {
        return Cosmos.isBoss(e);
    }

    /** A player's own view of how deep in the eclipse they are (0 to 1), wherever they stand. */
    public float nightOver(Player player, float partialTicks) {
        if (getKind() != Kind.ECLIPSE) {
            return 0;
        }
        double d = player.getPosition(partialTicks).distanceTo(position());
        return (float) Mth.clamp((getSize() * 1.5 - d) / (getSize() * .4), 0, 1) * covered(partialTicks);
    }
}
