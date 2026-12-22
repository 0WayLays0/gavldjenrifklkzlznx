package com.waylays.arcanes.entity.umbra;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.cosmos.Cosmos;
import com.waylays.arcanes.spells.umbra.UmbralAscensionSpell;
import com.waylays.arcanes.spells.umbra.WorldInHandSpell;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The void at work (Void Magic, the school of the Eclipse). Each spell is a kind of this scene: its renderer draws the
 * kind, it does the kind's work as it ticks.
 * <ul>
 * <li>{@link Kind#ASCENSION}: the caster's body become a window on space (Umbral Ascension): they fly, are harder to
 * hurt, and the darkness round them lashes at whoever comes near.</li>
 * <li>{@link Kind#ERASURE}: a foe turned to nothing but their shadow, burned on the ground (Erasure): out of reach of
 * all until they rise from it, or never, if the blow was their last.</li>
 * <li>{@link Kind#ORB}: a foe shrunk into a bubble over the caster's palm (World in Hand), held, then thrown.</li>
 * <li>{@link Kind#RIVER}: a torrent of light seized in the hand (River of Stars), swung like a whip while it is held.</li>
 * <li>{@link Kind#ECLIPSE}: the sun put out (Total Eclipse): a dome of night and a black sun, which throws a lance of
 * the void down at each foe, over and over.</li>
 * <li>{@link Kind#BURST}: the void closing again (a form left, a bubble broken).</li>
 * </ul>
 */
public class UmbraScene extends SpellEffectEntity {
    public enum Kind { ASCENSION, ERASURE, ORB, RIVER, ECLIPSE, BURST }

    /** Umbral Ascension: how long the body takes to turn; how often, and how far, its darkness lashes. */
    public static final int TURNING = 22, LASH_EVERY = 25;
    public static final float LASH_REACH = 4.5f;
    /** Erasure: the body gone to darkness, fallen flat (the blow lands then), and how long it takes to rise again. */
    public static final int ERASED = 9, FLAT = 15, RISING = 9;
    /** How long the shadow of one it killed stays on the ground. */
    public static final int BURNT = 200;
    /** World in Hand: how long the bubble takes to close, how fast it is thrown, how far it can go. */
    public static final int CLOSING = 10, THROWN_LIFE = 36;
    public static final float THROW_SPEED = 1.5f, BURST_R = 4;
    /** How tall the one held is made. */
    public static final float HELD_TALL = .34f;
    /** River of Stars: how far it runs, how often it burns, how near it must pass. */
    public static final float RIVER_RANGE = 24, RIVER_R = 1.25f;
    public static final int RIVER_EVERY = 4;
    /**
     * Total Eclipse: how long the night takes to fall, how often the black sun strikes, how many at most, how long before the
     * blow those are marked, the end's length.
     */
    public static final int NIGHTFALL = 26, STRIKE_EVERY = 30, STRIKES = 8, MARKED = 12, DAWN = 18;

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(UmbraScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(UmbraScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SIZE = SynchedEntityData.defineId(UmbraScene.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> DATA_AIM = SynchedEntityData.defineId(UmbraScene.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> DATA_CASTER = SynchedEntityData.defineId(UmbraScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TARGET = SynchedEntityData.defineId(UmbraScene.class, EntityDataSerializers.INT);
    /** When its state last changed, or it last struck. */
    private static final EntityDataAccessor<Integer> DATA_FLASH = SynchedEntityData.defineId(UmbraScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BORN = SynchedEntityData.defineId(UmbraScene.class, EntityDataSerializers.INT);
    /** Erasure: 0 falling or down, 1 rising, 2 never to rise. The bubble: 0 held, 1 thrown. The eclipse: 1 ending. */
    private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(UmbraScene.class, EntityDataSerializers.INT);
    /** The river: where it runs to. */
    private static final EntityDataAccessor<Vector3f> DATA_END = SynchedEntityData.defineId(UmbraScene.class, EntityDataSerializers.VECTOR3);
    /** The eclipse: those marked for the next blow, or just struck. */
    private static final EntityDataAccessor<CompoundTag> DATA_STRUCK = SynchedEntityData.defineId(UmbraScene.class, EntityDataSerializers.COMPOUND_TAG);

    private static final net.minecraft.resources.ResourceLocation SHRUNK = ArcanesOublies.id("world_in_hand");

    @Nullable
    private AbstractSpell spell;
    private int spellLevel = 1;
    private float power = 1;
    private int strikes;
    private int heldUntil;
    /** The bubble: the one in it is let go (until then nothing takes them out). */
    private boolean lettingGo;
    /** Client: the one it works on, kept once they are gone (their shadow stays), and the river's end as drawn. */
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

    /** The ids of those the black sun has marked, or struck last. */
    public int[] struck() {
        return this.entityData.get(DATA_STRUCK).getIntArray("Ids");
    }

    /** Where the river runs to. */
    public Vec3 riverEnd() {
        return new Vec3(this.entityData.get(DATA_END));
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

    /** Server: the void's body {@code e} wears, if they do. */
    @Nullable
    public static UmbraScene ascensionOf(LivingEntity e) {
        return find(e, Kind.ASCENSION, 6);
    }

    /** Server: the bubble {@code e} holds over their palm (not one already thrown), if any. */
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

    private void motes(Vec3 at, int count, double spread) {
        SpellUtil.particles(level(), ParticleTypes.END_ROD, at.x, at.y, at.z, count, spread, spread, spread, .02);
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
            end();
            return;
        }
        switch (kind) {
            case ASCENSION -> ascension(caster);
            case ERASURE -> erasure();
            case ORB -> orb(caster);
            case RIVER -> river(caster);
            case ECLIPSE -> eclipse(caster);
            default -> {
            }
        }
    }

    private void clientTick(Kind kind) {
        long now = level().getGameTime();
        switch (kind) {
            case ASCENSION -> {
                LivingEntity caster = caster();
                if (caster != null) {
                    VoidForms.mark(caster.getId(), getId(), now);
                }
            }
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
            case RIVER -> {
                endO = end;
                end = riverEnd();
                if (endO == null) {
                    endO = end;
                }
            }
            default -> {
            }
        }
    }

    /** It is over: what it held is let go. */
    private void end() {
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
            } else if (getKind() == Kind.ASCENSION) {
                leaveForm();
            } else if (getKind() == Kind.ERASURE && target() != null) {
                target().removeEffect(ModEffects.VOID_HELD);
            }
        }
        super.remove(reason);
    }

    // ---------------------------------------------------------------- Umbral Ascension

    private void ascension(LivingEntity caster) {
        follow(caster, 0);
        if (tickCount == 1) {
            sound(ModSounds.VOID_RISE.get(), 2, 1);
        }
        if (tickCount > getLife()) {
            end();
            return;
        }
        if (tickCount % 10 == 1) {
            effect(caster, ModEffects.UMBRAL_FORM, 30, Math.min(4, spellLevel - 1));
        }
        if (caster instanceof ServerPlayer player && !player.getAbilities().mayfly && !player.isPassenger()) {
            // The void carries them up, then they fly
            if (tickCount == TURNING - 4 && player.onGround()) {
                player.setDeltaMovement(player.getDeltaMovement().add(0, .55, 0));
                player.hurtMarked = true;
            } else if (tickCount == TURNING + 3) {
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
            }
        }
        if (tickCount > TURNING && tickCount % LASH_EVERY == 0) {
            LivingEntity near = null;
            for (LivingEntity e : enemies(LASH_REACH, caster.position().add(0, caster.getBbHeight() * .5, 0))) {
                if (near == null || e.distanceToSqr(caster) < near.distanceToSqr(caster)) {
                    near = e;
                }
            }
            if (near != null && hurt(near, power)) {
                setTarget(near);
                flash();
                Vec3 away = near.position().subtract(caster.position()).multiply(1, 0, 1);
                away = away.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : away.normalize();
                near.setDeltaMovement(near.getDeltaMovement().add(away.scale(.7)).add(0, .25, 0));
                near.hurtMarked = true;
                effect(near, MobEffects.MOVEMENT_SLOWDOWN, 40, 1);
                sound(SoundEvents.PHANTOM_BITE, .8f, .5f);
            }
        }
    }

    /** The caster comes back to their own body (cast again, or its time run out). */
    public void sentAway() {
        end();
    }

    private void leaveForm() {
        LivingEntity caster = getLivingOwner();
        if (caster == null) {
            return;
        }
        UmbralAscensionSpell.closeRecast(caster);
        caster.removeEffect(ModEffects.UMBRAL_FORM);
        if (caster instanceof ServerPlayer player && !player.getAbilities().mayfly && player.getAbilities().flying) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
        if (caster.isAlive() && !caster.onGround()) {
            effect(caster, MobEffects.SLOW_FALLING, 120, 0);
        }
        caster.resetFallDistance();
        burst(caster.position().add(0, caster.getBbHeight() * .5, 0), 1.6f);
        sound(SoundEvents.BEACON_DEACTIVATE, 1, 1.5f);
    }

    // ---------------------------------------------------------------- Erasure

    /** How much harder the blow falls on one already wounded: from 1 (unhurt) to 2.5 (about to die). */
    public static float weight(LivingEntity e) {
        return 1 + 1.5f * Mth.clamp(1 - e.getHealth() / Math.max(1, e.getMaxHealth()), 0, 1);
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
            sound(ModSounds.VOID_ERASE.get(), 1.8f, 1);
        }
        if (state() == 0) {
            if (tickCount % 5 == 1) {
                effect(t, ModEffects.VOID_HELD, 14, 0);
            }
            if (tickCount == FLAT) {
                SpellUtil.cameraShake(level(), position(), 6, 10);
                motes(t.position().add(0, t.getBbHeight() * .5, 0), 14, .3);
                hurt(t, power * weight(t));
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

    /** Where the bubble hangs: over the caster's open hand, before them and a little to their right. */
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
            sound(ModSounds.VOID_ORB.get(), 1.6f, 1);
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
            motes(stop, 1, .05);
        }
        if (met || sinceFlash(0) > THROWN_LIFE) {
            shatter(stop, t);
        }
    }

    /** The bubble leaves the hand the way its caster looks. */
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
        sound(SoundEvents.GLASS_BREAK, 2, .6f);
        sound(ModSounds.VOID_ERASE.get(), 1.4f, 1.3f);
        SpellUtil.cameraShake(level(), at, 8, 12);
        discard();
    }

    /** The one in the bubble comes out of it, their own size again, on the ground near {@code at}. */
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

    /** Whether it keeps {@code rider} in (they cannot step out of the bubble). */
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

    // ---------------------------------------------------------------- River of Stars

    /** Keeps the caster's river running a few more ticks (seizing it if it does not run yet). */
    public static UmbraScene holdRiver(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float damage) {
        UmbraScene river = find(caster, Kind.RIVER, 6);
        if (river == null) {
            Vec3 at = palm(caster, 1);
            river = spawn(level, caster, spell, spellLevel, Kind.RIVER, at, caster.getLookAngle(), RIVER_RANGE, 100000, damage);
            river.entityData.set(DATA_END, at.add(caster.getLookAngle().scale(4)).toVector3f());
            river.sound(ModSounds.VOID_ORB.get(), 1, .6f);
        }
        river.power = damage;
        river.heldUntil = river.tickCount + 4;
        return river;
    }

    /** A point of the river: from the hand, out along the caster's look, bent towards an end that lags behind it. */
    public static Vec3 riverAt(Vec3 hand, Vec3 look, Vec3 end, double t) {
        double len = hand.distanceTo(end);
        Vec3 mid = hand.add(look.scale(len * .55));
        double u = 1 - t;
        return hand.scale(u * u).add(mid.scale(2 * u * t)).add(end.scale(t * t));
    }

    private void river(LivingEntity caster) {
        if (tickCount > heldUntil) {
            discard();
            return;
        }
        Vec3 hand = palm(caster, 1), look = caster.getLookAngle();
        setPos(hand.x, hand.y, hand.z);
        Vec3 to = hand.add(look.scale(RIVER_RANGE));
        HitResult block = level().clip(new ClipContext(caster.getEyePosition(), to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        Vec3 aimed = block.getType() == HitResult.Type.MISS ? to : block.getLocation();
        // It is heavy: its end trails after the hand, and sweeps
        Vec3 end = riverEnd().lerp(aimed, .3);
        this.entityData.set(DATA_END, end.toVector3f());
        if (tickCount % 30 == 1) {
            sound(ModSounds.VOID_RIVER.get(), 1.6f, 1);
        }
        if (tickCount % RIVER_EVERY != 0) {
            return;
        }
        int steps = 14;
        Vec3 before = hand;
        List<LivingEntity> burnt = new ArrayList<>();
        for (int k = 1; k <= steps; k++) {
            Vec3 at = riverAt(hand, look, end, k / (double) steps);
            Vec3 a = before;
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(a, at).inflate(RIVER_R),
                    e -> e.isAlive() && !burnt.contains(e) && !SpellUtil.isAlly(caster, e))) {
                if (e.getBoundingBox().inflate(RIVER_R * .8).clip(a, at).isPresent() || e.getBoundingBox().inflate(RIVER_R * .8).contains(at)) {
                    burnt.add(e);
                    Vec3 flow = at.subtract(a).normalize();
                    if (hurt(e, power)) {
                        // Carried along by it
                        e.setDeltaMovement(e.getDeltaMovement().scale(.6).add(flow.scale(.32)).add(0, .06, 0));
                        e.hurtMarked = true;
                    }
                }
            }
            before = at;
        }
        motes(end, 3, .35);
    }

    // ---------------------------------------------------------------- Total Eclipse

    private void eclipse(LivingEntity caster) {
        float r = getSize();
        if (tickCount == 1) {
            level().playSound(null, getX(), getY(), getZ(), ModSounds.VOID_ECLIPSE.get(), SoundSource.PLAYERS, 5, 1);
            SpellUtil.cameraShake(level(), position(), 40, r);
        }
        int life = getLife();
        if (tickCount == life - DAWN) {
            setState(1);
        }
        if (tickCount >= life) {
            // The night closes on all it holds
            for (LivingEntity e : enemies(r, position())) {
                hurt(e, power * 1.5f);
                Vec3 in = position().subtract(e.position()).multiply(1, 0, 1);
                if (in.lengthSqr() > 1) {
                    e.setDeltaMovement(in.normalize().scale(.9).add(0, .35, 0));
                    e.hurtMarked = true;
                }
            }
            burst(position().add(0, 1.5, 0), 6);
            SpellUtil.cameraShake(level(), position(), 14, r);
            sound(ModSounds.VOID_ERASE.get(), 4, .6f);
            discard();
            return;
        }
        if (tickCount % 10 == 0 && tickCount >= NIGHTFALL / 2) {
            for (LivingEntity e : enemies(r, position())) {
                effect(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 1);
                effect(e, MobEffects.WEAKNESS, 30, 0);
            }
            if (caster.distanceTo(this) <= r) {
                effect(caster, MobEffects.REGENERATION, 60, 1);
                effect(caster, MobEffects.DAMAGE_RESISTANCE, 40, 0);
            }
        }
        if (state() == 0) {
            if (tickCount >= NIGHTFALL - MARKED && (tickCount - NIGHTFALL + MARKED) % STRIKE_EVERY == 0) {
                mark(caster, r);
            }
            if (tickCount >= NIGHTFALL && (tickCount - NIGHTFALL) % STRIKE_EVERY == 0) {
                strike(r);
            }
        }
    }

    /** The black sun marks the foes it will strike: the nearest to the caster first. */
    private void mark(LivingEntity caster, float r) {
        List<LivingEntity> foes = enemies(r, position());
        foes.sort(Comparator.comparingDouble(e -> e.distanceToSqr(caster)));
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("Ids", foes.stream().limit(STRIKES).map(Entity::getId).toList());
        this.entityData.set(DATA_STRUCK, tag);
        if (!foes.isEmpty()) {
            sound(SoundEvents.WARDEN_SONIC_CHARGE, 1.4f, 1.3f);
        }
    }

    /** Its lances land on those marked, wherever they have run to in its night. */
    private void strike(float r) {
        boolean any = false;
        for (LivingEntity e : enemies(r, position())) {
            for (int id : struck()) {
                if (id == e.getId()) {
                    hurt(e, power * .5f);
                    effect(e, MobEffects.MOVEMENT_SLOWDOWN, 12, 5);
                    any = true;
                }
            }
        }
        flash();
        if (any) {
            sound(SoundEvents.WARDEN_ATTACK_IMPACT, 1.6f, .6f);
        }
    }

    /** Who cannot be taken out of the world for long: bosses. */
    public static boolean tooVast(LivingEntity e) {
        return Cosmos.isBoss(e);
    }

    /** A player's own view of whether they are in the night of an eclipse (0 to 1), wherever they stand. */
    public float nightOver(Player player, float partialTicks) {
        if (getKind() != Kind.ECLIPSE) {
            return 0;
        }
        float age = age(partialTicks);
        float r = radius(partialTicks);
        double d = player.getPosition(partialTicks).distanceTo(position());
        return (float) Mth.clamp((r - d) / 3, 0, 1) * Mth.clamp(age / 10, 0, 1);
    }

    /** How far the night reaches now: it falls, then closes at the end. */
    public float radius(float partialTicks) {
        float t = Mth.clamp(age(partialTicks) / NIGHTFALL, 0, 1);
        float out = 1 - (1 - t) * (1 - t) * (1 - t);
        float in = state() == 1 ? Mth.clamp(sinceFlash(partialTicks) / DAWN, 0, 1) : 0;
        return getSize() * out * (1 - in * in * in);
    }
}
