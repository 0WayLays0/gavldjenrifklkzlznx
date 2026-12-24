package com.waylays.arcanes.entity.umbra;

import net.minecraft.world.entity.MoverType;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.registry.ModItems;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.umbra.ErasureSpell;
import com.waylays.arcanes.spells.umbra.UmbraSpell;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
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
import net.neoforged.neoforge.common.NeoForgeMod;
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
 * The hollow at work: the Void at its barest (hard shapes, an absolute black, no smoke). Each spell is a kind of this
 * scene, which works it on the server; client/render/umbra/HollowSceneRenderer draws it.
 * <ul>
 * <li>{@link Kind#INCARNATE}: the caster no longer a body but a hole in the shape of one (Void Incarnate): they hang in the
 * air, what is shot at them meets nothing, and a gesture of theirs smashes all those before them into their shadows.</li>
 * <li>{@link Kind#CUT}: a line drawn through the world (Severance): all it goes through is cut, walls or not.</li>
 * <li>{@link Kind#MONOLITH}: a slab of nothing come down from the sky (Monolith): no spell is cast near it; it can be toppled.</li>
 * <li>{@link Kind#RAIN}: a hole in the sky that needles of black fall from (Black Rain).</li>
 * <li>{@link Kind#NOWHERE}: the caster is not (Nowhere): unseen, untouched, till they take their place in the world back.</li>
 * <li>{@link Kind#DISC}: a disc of black before the caster that swallows what is done to them (Swallowed Light), and
 * {@link Kind#RAY}: all it swallowed, given back at once.</li>
 * <li>{@link Kind#OTHER}: a black shape behind the caster that does in their stead (The Other): it strikes whom they strike,
 * lifts those before them by the throat, and crushes them.</li>
 * <li>{@link Kind#PASSAGE}: the way of one step too quick to be seen (Passing Shadow): their shadows still on it, that strike
 * all at once, once they have stopped.</li>
 * <li>{@link Kind#HALO}: a black sun at the caster's back (Black Halo), whose rays strike by themselves, and that can be thrown.</li>
 * </ul>
 */
public class HollowScene extends SpellEffectEntity {
    public enum Kind { INCARNATE, CUT, MONOLITH, RAIN, NOWHERE, DISC, RAY, HALO, OTHER, PASSAGE }

    /** Void Incarnate: how long it takes to become it, and to be oneself again; the gesture: how long, how far, how wide, how many it takes. */
    public static final int COMING = 14, LEAVING = 14, GESTURE = 16, GESTURE_MOST = 6;
    public static final float GESTURE_RANGE = 16, GESTURE_CONE = .72f, UNTOUCHED = 2.2f, SPARED = .5f;
    /** Severance: when the cut falls after its line is drawn, how long its mark stays, how wide it opens (each way, in radians), what the last is worth. */
    public static final int FALLS = 5, CUT_LIFE = 110;
    public static final float CUT_WIDE = 1.05f, LAST_CUT = 1.5f;
    /** The tilt of the three cuts of one casting. */
    private static final float[] TILT = {-.40f, .46f, 1.38f};
    /** Monolith: how long it falls, topples, and goes; its measures; how far it silences; how far its fall strikes. */
    public static final int FALL = 9, TOPPLE = 14, GONE = 12;
    public static final float HIGH = 11, WIDE = 3.6f, THICK = 1.1f, SILENCED = 9, STRUCK = 4.6f, TOPPLED = 1.6f;
    /** Black Rain: how many needles a tick, how long one falls, from how high, how long it stands, how near it strikes, what each is worth. */
    public static final int NEEDLES = 4, DROP = 5, STANDS = 46;
    public static final float SKY = 24, NEEDLE_R = 1, NEEDLE_SHARE = .3f;
    /** Nowhere: how far the place taken back strikes. */
    public static final float TAKEN_BACK = 4.5f;
    /** Swallowed Light: the disc's size and how far before the eyes; what it lets through; what a shot is worth to it. */
    public static final float DISC_R = 1.35f, DISC_FAR = 1.75f, LET_THROUGH = .2f, SHOT_WORTH = 4;
    /** The ray: how far, how long it stays, how much of what was swallowed it gives back, and of the spell's own power at most. */
    public static final float RAY_LONG = 40, RAY_GIVES = .9f, RAY_MOST = 3.5f;
    public static final int RAY_LIFE = 16;
    /** Black Halo: its size at the back and thrown, how far it goes, how long there (and as long back); how often a ray strikes, how far, what it is worth. */
    public static final float HALO_R = .78f, THROWN_R = 2.7f, THROW_FAR = 24, RAY_REACH = 18, RAY_SHARE = .35f;
    public static final int THROW = 13, RAY_EVERY = 18;

    /** The Other: how much bigger than its caster, how far it reaches, how many it lifts, how high, how long at most; what a blow with theirs is worth, and its grip. */
    public static final float TALLER = 1.28f, OTHER_REACH = 22, LIFTS = 2.8f, WITH_THEIRS = .6f, CRUSHES = 1.8f;
    public static final int OTHER_MOST = 8, GRIP = 110, LUNGE = 9;
    /** Passing Shadow: how wide it cuts, how long after the last step the shadows strike, how long they are to be seen after; what a longsword of the void adds. */
    public static final float PASS_WIDE = 1.7f, WITH_BLADE = 1.5f;
    public static final int SETTLES = 20, FADES = 16;
    /** How far those who are only creatures run from one who is hollow, and from how much life on they stand. */
    public static final float DREAD = 15, FEARLESS = 100;

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(HollowScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(HollowScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SIZE = SynchedEntityData.defineId(HollowScene.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> DATA_AIM = SynchedEntityData.defineId(HollowScene.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> DATA_CASTER = SynchedEntityData.defineId(HollowScene.class, EntityDataSerializers.INT);
    /** When its state last changed (or, incarnate, the hand was last raised; or the disc last swallowed something). */
    private static final EntityDataAccessor<Integer> DATA_FLASH = SynchedEntityData.defineId(HollowScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BORN = SynchedEntityData.defineId(HollowScene.class, EntityDataSerializers.INT);
    /** Incarnate, the halo: 1 leaving; the halo: 2 thrown. The slab: 1 toppling, 2 going. The cut: which of the three it is. */
    private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(HollowScene.class, EntityDataSerializers.INT);
    /** The halo: where it is thrown to. The cut: which way it faces. The slab: which way it topples. The ray: where it ends. The disc: how much it has swallowed (x). */
    private static final EntityDataAccessor<Vector3f> DATA_END = SynchedEntityData.defineId(HollowScene.class, EntityDataSerializers.VECTOR3);
    /** The cut: those it went through. The halo: whom a ray of it struck last, and when. */
    private static final EntityDataAccessor<CompoundTag> DATA_STRUCK = SynchedEntityData.defineId(HollowScene.class, EntityDataSerializers.COMPOUND_TAG);

    private static final ResourceLocation FLIGHT = ArcanesOublies.id("void_incarnate"), SWIFT = ArcanesOublies.id("nowhere");

    @Nullable
    private AbstractSpell spell;
    private int spellLevel = 1;
    private float power = 1;
    private int strikes;
    /** The halo thrown: those it has cut on its way (out, then back). */
    private final Set<Integer> passed = new HashSet<>();
    /** The Other: where those it lifts stood. */
    private final Map<Integer, Vec3> lifted = new HashMap<>();
    /** The rain: how many needles have struck each. */
    private final Map<Integer, Integer> pierced = new HashMap<>();
    /** Nowhere: the sight it lent them, taken back at the end. */
    private boolean sees;
    /** Client: what the renderer worked out once for this scene. */
    @Nullable
    public Object cache;

    public HollowScene(EntityType<? extends HollowScene> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    private static HollowScene spawn(Level level, LivingEntity caster, @Nullable AbstractSpell spell, int spellLevel, Kind kind, Vec3 at, Vec3 aim, Vec3 end, float size,
                                     int life, float power) {
        HollowScene s = new HollowScene(ModEntities.HOLLOW_SCENE.get(), level);
        s.setOwner(caster);
        s.spell = spell;
        s.spellLevel = spellLevel;
        s.power = power;
        Vec3 d = aim.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : aim.normalize();
        s.entityData.set(DATA_KIND, kind.ordinal());
        s.entityData.set(DATA_LIFE, life);
        s.entityData.set(DATA_SIZE, size);
        s.entityData.set(DATA_AIM, d.toVector3f());
        s.entityData.set(DATA_CASTER, caster.getId());
        s.entityData.set(DATA_BORN, (int) level.getGameTime());
        s.entityData.set(DATA_END, end.toVector3f());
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
        builder.define(DATA_FLASH, -1000);
        builder.define(DATA_BORN, 0);
        builder.define(DATA_STATE, 0);
        builder.define(DATA_END, new Vector3f());
        builder.define(DATA_STRUCK, new CompoundTag());
    }

    // ---------------------------------------------------------------- what the renderer, the spells and the tests read

    public Kind getKind() {
        Kind[] all = Kind.values();
        return all[Mth.clamp(entityData.get(DATA_KIND), 0, all.length - 1)];
    }

    public int getLife() {
        return entityData.get(DATA_LIFE);
    }

    public float getSize() {
        return entityData.get(DATA_SIZE);
    }

    public Vec3 aim() {
        return new Vec3(entityData.get(DATA_AIM));
    }

    public Vec3 end() {
        return new Vec3(entityData.get(DATA_END));
    }

    @Nullable
    public LivingEntity caster() {
        int id = entityData.get(DATA_CASTER);
        return id >= 0 && level().getEntity(id) instanceof LivingEntity e ? e : null;
    }

    public int state() {
        return entityData.get(DATA_STATE);
    }

    private void setState(int v) {
        entityData.set(DATA_STATE, v);
        flash();
    }

    /** Ticks since it came (the same on every side, whenever it was first seen), with the partial tick. */
    public float age(float partialTicks) {
        return (float) (level().getGameTime() - entityData.get(DATA_BORN)) + partialTicks;
    }

    public float sinceFlash(float partialTicks) {
        return ((int) level().getGameTime() - entityData.get(DATA_FLASH)) + partialTicks;
    }

    private void flash() {
        entityData.set(DATA_FLASH, (int) level().getGameTime());
    }

    public int[] struck() {
        return entityData.get(DATA_STRUCK).getIntArray("Ids");
    }

    /** How much the disc has swallowed so far. */
    public float swallowed() {
        return getKind() == Kind.DISC ? entityData.get(DATA_END).x : 0;
    }

    public int strikes() {
        return strikes;
    }

    /** How much of its bearer has gone over to it (0 to 1): coming, there, leaving. */
    public float turned(float partialTicks) {
        if (state() == 1) {
            return 1 - Mth.clamp(sinceFlash(partialTicks) / LEAVING, 0, 1);
        }
        return Mth.clamp(age(partialTicks) / COMING, 0, 1);
    }

    /** The scene of {@code kind} {@code bearer} has at work on or by them, if any (either side). */
    @Nullable
    public static HollowScene on(LivingEntity bearer, Kind kind) {
        for (HollowScene s : bearer.level().getEntitiesOfClass(HollowScene.class, bearer.getBoundingBox().inflate(6),
                s -> !s.isRemoved() && s.getKind() == kind && s.entityData.get(DATA_CASTER) == bearer.getId())) {
            return s;
        }
        return null;
    }

    /** Server: the slab {@code caster} has standing, if any. */
    @Nullable
    public static HollowScene standing(LivingEntity caster) {
        for (HollowScene s : caster.level().getEntitiesOfClass(HollowScene.class, caster.getBoundingBox().inflate(80),
                s -> !s.isRemoved() && s.getKind() == Kind.MONOLITH && s.state() == 0 && caster.getUUID().equals(s.getOwnerUUID()))) {
            return s;
        }
        return null;
    }

    // ---------------------------------------------------------------- the work on the server

    private void sound(SoundEvent sound, float volume, float pitch) {
        soundAt(position(), sound, volume, pitch);
    }

    private void soundAt(Vec3 at, SoundEvent sound, float volume, float pitch) {
        level().playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    private List<LivingEntity> enemies(double radius, Vec3 at) {
        return SpellUtil.enemiesAround(level(), at, radius, getLivingOwner(), e -> !e.isSpectator());
    }

    private boolean hurt(LivingEntity e, float amount) {
        LivingEntity caster = getLivingOwner();
        boolean done = spell != null ? DamageSources.applyDamage(e, amount, SpellUtil.damageSource(spell, this, caster)) : e.hurt(level().damageSources().magic(), amount);
        if (done) {
            strikes++;
        }
        return done;
    }

    private static void effect(LivingEntity e, Holder<MobEffect> effect, int ticks, int amplifier) {
        e.addEffect(new MobEffectInstance(effect, ticks, amplifier, false, false, true));
    }

    /** {@code e} driven away from {@code from}: {@code out} along the ground, {@code up} into the air. */
    private static void drive(LivingEntity e, Vec3 from, double out, double up) {
        if (UmbraScene.tooVast(e)) {
            return;
        }
        double k = 1 - Mth.clamp(e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0, 1);
        Vec3 away = e.position().subtract(from).multiply(1, 0, 1);
        away = away.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : away.normalize();
        e.setDeltaMovement(e.getDeltaMovement().scale(.4).add(away.scale(out * k)).add(0, up * k, 0));
        e.hurtMarked = true;
    }

    private void burst(Vec3 at, float size) {
        UmbraScene.spawn(level(), getLivingOwner(), null, spellLevel, UmbraScene.Kind.BURST, at, new Vec3(0, 1, 0), size, 18, 0);
    }

    private static void modify(LivingEntity e, Holder<Attribute> attribute, ResourceLocation id, double by, AttributeModifier.Operation how) {
        AttributeInstance a = e.getAttribute(attribute);
        if (a != null) {
            a.removeModifier(id);
            if (by != 0) {
                a.addTransientModifier(new AttributeModifier(id, by, how));
            }
        }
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
        if ((kind == Kind.INCARNATE || kind == Kind.NOWHERE || kind == Kind.DISC || kind == Kind.HALO || kind == Kind.OTHER) && (caster == null || !caster.isAlive() || caster.level() != level())) {
            discard();
            return;
        }
        switch (kind) {
            case INCARNATE -> incarnate(caster);
            case CUT -> cut();
            case MONOLITH -> monolith();
            case RAIN -> rain();
            case NOWHERE -> nowhere(caster);
            case DISC -> disc(caster);
            case RAY -> ray();
            case HALO -> halo(caster);
            case OTHER -> other(caster);
            case PASSAGE -> passage(caster);
        }
    }

    private void clientTick(Kind kind) {
        LivingEntity caster = caster();
        if (caster == null) {
            return;
        }
        if (kind == Kind.INCARNATE || kind == Kind.NOWHERE) {
            HollowForms.mark(caster.getId(), kind, getId(), level().getGameTime());
        } else if (kind == Kind.DISC) {
            // Kept before their eyes by the client itself (a place sent each tick trails behind the look)
            Vec3 at = before(caster, 1);
            xo = xOld = getX();
            yo = yOld = getY();
            zo = zOld = getZ();
            setPos(at.x, at.y, at.z);
        }
    }

    /** Whatever ends it, its bearer is themselves again, and the cast that was to follow closed. */
    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && !isRemoved()) {
            LivingEntity caster = getLivingOwner();
            if (caster != null) {
                switch (getKind()) {
                    case INCARNATE -> {
                        fly(caster, false);
                        UmbraSpell.closeRecast(ModSpells.VOID_INCARNATE.get(), caster);
                    }
                    case NOWHERE -> {
                        modify(caster, Attributes.MOVEMENT_SPEED, SWIFT, 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
                        modify(caster, Attributes.STEP_HEIGHT, SWIFT, 0, AttributeModifier.Operation.ADD_VALUE);
                        if (sees) {
                            caster.removeEffect(MobEffects.NIGHT_VISION);
                        }
                        UmbraSpell.closeRecast(ModSpells.NOWHERE.get(), caster);
                    }
                    case MONOLITH -> UmbraSpell.closeRecast(ModSpells.MONOLITH.get(), caster);
                    case DISC -> UmbraSpell.closeRecast(ModSpells.SWALLOWED_LIGHT.get(), caster);
                    case HALO -> UmbraSpell.closeRecast(ModSpells.BLACK_HALO.get(), caster);
                    case OTHER -> UmbraSpell.closeRecast(ModSpells.THE_OTHER.get(), caster);
                    default -> {
                    }
                }
            }
        }
        super.remove(reason);
    }

    // ---------------------------------------------------------------- Void Incarnate

    public static HollowScene incarnate(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power, int life) {
        HollowScene s = spawn(level, caster, spell, spellLevel, Kind.INCARNATE, caster.position(), caster.getLookAngle(), Vec3.ZERO, 1, life, power);
        fly(caster, true);
        caster.setDeltaMovement(caster.getDeltaMovement().multiply(1, 0, 1).add(0, .5, 0));
        caster.hurtMarked = true;
        s.sound(ModSounds.VOID_INCARNATE.get(), 3, 1);
        SpellUtil.cameraShake(level, caster.position(), 16, 20);
        return s;
    }

    /** Lets {@code e} fly (or no more: set down softly if in the air). */
    private static void fly(LivingEntity e, boolean on) {
        modify(e, NeoForgeMod.CREATIVE_FLIGHT, FLIGHT, on ? 1 : 0, AttributeModifier.Operation.ADD_VALUE);
        if (e instanceof Player player) {
            boolean flies = on || player.getAbilities().flying && player.mayFly();
            if (player.getAbilities().flying != flies) {
                player.getAbilities().flying = flies;
                player.onUpdateAbilities();
            }
        }
        if (!on && !e.onGround()) {
            effect(e, MobEffects.SLOW_FALLING, 100, 0);
        }
        e.resetFallDistance();
    }

    private void incarnate(LivingEntity caster) {
        follow(caster, 0);
        caster.resetFallDistance();
        if (state() == 1) {
            if (sinceFlash(0) >= LEAVING) {
                discard();
            }
            return;
        }
        if (tickCount >= getLife()) {
            setState(1);
            sound(ModSounds.VOID_NOWHERE.get(), 1.6f, .7f);
            return;
        }
        swallowShots(caster, caster.getBoundingBox().getCenter(), UNTOUCHED);
        dread(caster, DREAD);
        if (tickCount % 60 == 30) {
            sound(SoundEvents.WARDEN_HEARTBEAT, 1.2f, .5f);
        }
    }

    /** What is shot at {@code caster} within {@code r} of {@code at} is gone; how many there were. */
    private int swallowShots(LivingEntity caster, Vec3 at, double r) {
        int n = 0;
        for (Projectile shot : level().getEntitiesOfClass(Projectile.class, new AABB(at, at).inflate(r))) {
            Entity by = shot.getOwner();
            if (!shot.isRemoved() && by != caster && (by == null || !SpellUtil.isAlly(caster, by)) && shot.getDeltaMovement().lengthSqr() > .01) {
                SpellUtil.particles(level(), ParticleTypes.SQUID_INK, shot.getX(), shot.getY(), shot.getZ(), 4, .08, .08, .08, .02);
                shot.discard();
                n++;
            }
        }
        if (n > 0) {
            sound(SoundEvents.SOUL_ESCAPE.value(), 1.4f, .5f);
        }
        return n;
    }

    /** Whom a gesture of {@code caster}'s would take: those before them they can see, the nearest first. */
    public static List<LivingEntity> before(LivingEntity caster) {
        Vec3 eye = caster.getEyePosition(), look = caster.getLookAngle();
        List<LivingEntity> all = SpellUtil.enemiesAround(caster.level(), eye, GESTURE_RANGE, caster, e -> {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            return !e.isSpectator() && !e.hasEffect(ModEffects.VOID_HELD) && (to.lengthSqr() < 4 || to.normalize().dot(look) > GESTURE_CONE) && caster.hasLineOfSight(e);
        });
        all.sort(Comparator.comparingDouble(e -> e.distanceToSqr(caster)));
        return all.size() > GESTURE_MOST ? all.subList(0, GESTURE_MOST) : all;
    }

    /** The hand raised: all those before them are smashed into their shadows. How many there were. */
    public int gesture(LivingEntity caster) {
        if (getKind() != Kind.INCARNATE || state() != 0) {
            return 0;
        }
        flash();
        entityData.set(DATA_AIM, caster.getLookAngle().toVector3f());
        List<LivingEntity> foes = before(caster);
        for (LivingEntity e : foes) {
            ErasureSpell.erase(level(), caster, ModSpells.ERASURE.get(), Math.max(1, spellLevel), e, power);
        }
        sound(ModSounds.VOID_CUT.get(), 2.4f, .6f);
        SpellUtil.cameraShake(level(), position(), 12, 24);
        return foes.size();
    }

    // ---------------------------------------------------------------- Severance

    /** The {@code which}th cut of three, drawn where {@code caster} looks, {@code far} blocks long. */
    public static HollowScene cut(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, int which, float far, float power) {
        Vec3 look = caster.getLookAngle(), side = look.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 up = side.cross(look);
        int k = Math.floorMod(which, TILT.length);
        Vec3 facing = up.scale(Math.cos(TILT[k])).add(side.scale(Math.sin(TILT[k])));
        HollowScene s = spawn(level, caster, spell, spellLevel, Kind.CUT, caster.getEyePosition(), look, facing, far, CUT_LIFE, power * (k == TILT.length - 1 ? LAST_CUT : 1));
        s.entityData.set(DATA_STATE, k);
        s.sound(ModSounds.VOID_CUT.get(), 2.6f, 1.1f - .1f * k);
        return s;
    }

    /** One that is not of a casting of three: drawn by the longsword of the void. */
    public HollowScene alone() {
        entityData.set(DATA_STATE, TILT.length);
        return this;
    }

    /** Server: the cut {@code caster} drew last, if it is still to be seen. */
    @Nullable
    public static HollowScene lastCut(LivingEntity caster) {
        HollowScene last = null;
        for (HollowScene s : caster.level().getEntitiesOfClass(HollowScene.class, caster.getBoundingBox().inflate(48),
                s -> !s.isRemoved() && s.getKind() == Kind.CUT && caster.getUUID().equals(s.getOwnerUUID()))) {
            if (last == null || s.age(0) < last.age(0)) {
                last = s;
            }
        }
        return last;
    }

    /** Whether the cut goes through {@code e}. */
    public boolean goesThrough(LivingEntity e) {
        Vec3 n = end(), to = e.getBoundingBox().getCenter().subtract(position());
        double half = (Math.abs(n.x) + Math.abs(n.z)) * e.getBbWidth() * .5 + Math.abs(n.y) * e.getBbHeight() * .5;
        double off = to.dot(n);
        Vec3 flat = to.subtract(n.scale(off));
        double far = flat.length();
        return Math.abs(off) <= half + .12 && far <= getSize() + e.getBbWidth() * .5 && (far < 1.2 || flat.dot(aim()) / far > Math.cos(CUT_WIDE));
    }

    private void cut() {
        if (tickCount == FALLS) {
            LivingEntity caster = getLivingOwner();
            List<LivingEntity> all = level().getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(getSize() + 2),
                    e -> e.isAlive() && !e.isSpectator() && e != caster && !SpellUtil.isAlly(caster, e) && goesThrough(e));
            CompoundTag tag = new CompoundTag();
            tag.putIntArray("Ids", all.stream().map(Entity::getId).toList());
            entityData.set(DATA_STRUCK, tag);
            for (LivingEntity e : all) {
                e.invulnerableTime = 0;
                if (hurt(e, power)) {
                    double side = Math.signum(e.getBoundingBox().getCenter().subtract(position()).dot(end()) + .01);
                    if (!UmbraScene.tooVast(e)) {
                        e.setDeltaMovement(e.getDeltaMovement().add(end().scale(.22 * side)).add(0, .12, 0));
                        e.hurtMarked = true;
                    }
                    soundAt(e.position(), ModSounds.VOID_ERASE.get(), .9f, 1.5f);
                }
            }
            SpellUtil.cameraShake(level(), position(), 6, 16);
        }
        if (tickCount > getLife()) {
            discard();
        }
    }

    // ---------------------------------------------------------------- Monolith

    public static HollowScene raise(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, Vec3 at, int life, float power) {
        Vec3 way = at.subtract(caster.position()).multiply(1, 0, 1);
        HollowScene s = spawn(level, caster, spell, spellLevel, Kind.MONOLITH, at, way.lengthSqr() < .01 ? UmbraSpell.facing(caster) : way, Vec3.ZERO, 1, life, power);
        s.sound(ModSounds.VOID_MONOLITH.get(), 5, 1);
        return s;
    }

    private void monolith() {
        if (state() == 2) {
            if (sinceFlash(0) >= GONE) {
                discard();
            }
            return;
        }
        if (state() == 1) {
            if (sinceFlash(0) >= TOPPLE) {
                crash();
                setState(2);
            }
            return;
        }
        if (tickCount == FALL) {
            SpellUtil.cameraShake(level(), position(), 18, 36);
            for (LivingEntity e : enemies(STRUCK, position())) {
                if (hurt(e, power)) {
                    drive(e, position(), .9, .45);
                }
            }
        }
        if (tickCount < FALL) {
            return;
        }
        if (tickCount >= getLife()) {
            setState(2);
            sound(ModSounds.VOID_NOWHERE.get(), 2, .5f);
            return;
        }
        Vec3 front = aim(), side = new Vec3(-front.z, 0, front.x);
        for (LivingEntity e : enemies(SILENCED, position().add(0, 1, 0))) {
            if (tickCount % 5 == 0) {
                effect(e, ModEffects.SILENCE, 25, 0);
                effect(e, MobEffects.MOVEMENT_SLOWDOWN, 25, 0);
            }
            // No one stands in it
            Vec3 off = e.position().subtract(position());
            double x = off.dot(side), z = off.dot(front), hx = WIDE * .5 + e.getBbWidth() * .5, hz = THICK * .5 + e.getBbWidth() * .5;
            if (Math.abs(x) < hx && Math.abs(z) < hz && off.y < HIGH && !UmbraScene.tooVast(e)) {
                e.setDeltaMovement(e.getDeltaMovement().multiply(.3, 1, .3).add(front.scale(z < 0 ? -.35 : .35)));
                e.hurtMarked = true;
            }
        }
        if (tickCount % 50 == 20) {
            sound(ModSounds.VOID_HUSH.get(), 1.5f, 1);
        }
    }

    /** Cast again: the slab topples, the way {@code way}. */
    public void topple(Vec3 way) {
        if (getKind() != Kind.MONOLITH || state() != 0 || tickCount < FALL) {
            return;
        }
        Vec3 flat = way.multiply(1, 0, 1);
        entityData.set(DATA_END, (flat.lengthSqr() < 1.0E-4 ? aim() : flat.normalize()).toVector3f());
        setState(1);
        sound(ModSounds.VOID_FORGE.get(), 2, .5f);
        if (getLivingOwner() != null) {
            UmbraSpell.closeRecast(ModSpells.MONOLITH.get(), getLivingOwner());
        }
    }

    /** All of it down on whoever is under it. */
    private void crash() {
        Vec3 way = end(), side = new Vec3(-way.z, 0, way.x), mid = position().add(way.scale(HIGH * .5));
        for (LivingEntity e : enemies(HIGH, mid)) {
            Vec3 off = e.position().subtract(position());
            double along = off.dot(way), across = Math.abs(off.dot(side));
            if (along > -1 && along < HIGH + .8 && across < WIDE * .5 + .7 && Math.abs(off.y) < 4) {
                e.invulnerableTime = 0;
                if (hurt(e, power * TOPPLED)) {
                    drive(e, position().add(way.scale(along)).subtract(side.scale(Math.signum(off.dot(side)))), .6, .35);
                    effect(e, MobEffects.MOVEMENT_SLOWDOWN, 60, 3);
                }
            }
        }
        soundAt(mid, ModSounds.VOID_MONOLITH.get(), 5, .8f);
        SpellUtil.cameraShake(level(), mid, 20, 36);
    }

    // ---------------------------------------------------------------- Black Rain

    public static HollowScene rain(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, Vec3 at, float radius, int falls, float power) {
        HollowScene s = spawn(level, caster, spell, spellLevel, Kind.RAIN, at, new Vec3(0, 1, 0), Vec3.ZERO, radius, falls, power);
        s.sound(ModSounds.VOID_RAIN.get(), 4, 1);
        return s;
    }

    private float chance(int k) {
        int h = (entityData.get(DATA_BORN) * 31 + entityData.get(DATA_CASTER)) * 0x9E3779B1 + k * 0x85EBCA6B;
        h ^= h >>> 15;
        h *= 0xC2B2AE35;
        h ^= h >>> 13;
        return (h >>> 8) / (float) (1 << 24);
    }

    /** Where needle {@code i} comes down (the same on both sides). */
    public Vec3 needle(int i) {
        double a = chance(i * 2) * Math.PI * 2, r = getSize() * Math.sqrt(chance(i * 2 + 1));
        return SpellUtil.groundAt(level(), position().add(Math.cos(a) * r, .1, Math.sin(a) * r), 5, 1);
    }

    /** How many needles have begun to fall at {@code age}. */
    public int fallen(float age) {
        return Mth.clamp((int) (age * NEEDLES), 0, getLife() * NEEDLES);
    }

    private void rain() {
        if (tickCount > getLife() + DROP + STANDS + 12) {
            discard();
            return;
        }
        int landing = tickCount - DROP;
        if (landing < 0 || landing >= getLife()) {
            return;
        }
        LivingEntity caster = getLivingOwner();
        for (int i = landing * NEEDLES; i < (landing + 1) * NEEDLES; i++) {
            Vec3 at = needle(i);
            if (i % 3 == 0) {
                soundAt(at, ModSounds.VOID_NEEDLE.get(), 1.1f, .8f + random.nextFloat() * .5f);
            }
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(NEEDLE_R, 0, NEEDLE_R).expandTowards(0, 3, 0),
                    e -> e.isAlive() && !e.isSpectator() && !SpellUtil.isAlly(caster, e))) {
                e.invulnerableTime = 0;
                if (hurt(e, power * NEEDLE_SHARE)) {
                    // Pinned, a little more each time
                    int n = pierced.merge(e.getId(), 1, Integer::sum);
                    effect(e, MobEffects.MOVEMENT_SLOWDOWN, 50, Math.min(5, n - 1));
                }
            }
        }
    }

    // ---------------------------------------------------------------- Nowhere

    public static HollowScene leave(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, int life, float power) {
        HollowScene s = spawn(level, caster, spell, spellLevel, Kind.NOWHERE, caster.position(), caster.getLookAngle(), caster.position(), 1, life, power);
        modify(caster, Attributes.MOVEMENT_SPEED, SWIFT, .7, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        modify(caster, Attributes.STEP_HEIGHT, SWIFT, .6, AttributeModifier.Operation.ADD_VALUE);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, caster.getBoundingBox().inflate(40), m -> m.getTarget() == caster)) {
            mob.setTarget(null);
        }
        caster.clearFire();
        if (caster instanceof Player && !caster.hasEffect(MobEffects.NIGHT_VISION)) {
            // In the pale world they see, there is no dark
            s.sees = true;
            effect(caster, MobEffects.NIGHT_VISION, life + 260, 0);
        }
        s.sound(ModSounds.VOID_NOWHERE.get(), 2, 1);
        return s;
    }

    private void nowhere(LivingEntity caster) {
        follow(caster, 0);
        caster.resetFallDistance();
        if (tickCount >= getLife()) {
            takeBack(caster);
        }
    }

    /** They are again, where they stand now, and whatever was there makes room for them. */
    public void takeBack(LivingEntity caster) {
        if (getKind() != Kind.NOWHERE || isRemoved()) {
            return;
        }
        Vec3 heart = caster.position().add(0, caster.getBbHeight() * .5, 0);
        for (LivingEntity e : enemies(TAKEN_BACK, heart)) {
            if (hurt(e, power)) {
                drive(e, caster.position(), 1.0, .42);
            }
        }
        burst(heart, 2.4f);
        SpellUtil.cameraShake(level(), heart, 12, 18);
        sound(ModSounds.VOID_ERASE.get(), 2.6f, .8f);
        discard();
    }

    // ---------------------------------------------------------------- Swallowed Light

    /** Where the disc hangs: before the eyes of {@code e}. */
    public static Vec3 before(LivingEntity e, float partialTicks) {
        return e.getEyePosition(partialTicks).add(e.getViewVector(partialTicks).scale(DISC_FAR)).add(0, -.2, 0);
    }

    public static HollowScene open(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, int life, float power) {
        HollowScene s = spawn(level, caster, spell, spellLevel, Kind.DISC, before(caster, 1), caster.getLookAngle(), Vec3.ZERO, DISC_R, life, power);
        s.sound(ModSounds.VOID_DISC.get(), 1.8f, 1);
        return s;
    }

    private void disc(LivingEntity caster) {
        Vec3 at = before(caster, 1);
        setPos(at.x, at.y, at.z);
        entityData.set(DATA_AIM, caster.getLookAngle().toVector3f());
        if (tickCount >= getLife()) {
            sound(ModSounds.VOID_NOWHERE.get(), 1.4f, 1.3f);
            discard();
            return;
        }
        int shots = swallowShots(caster, at, DISC_R + .55);
        if (shots > 0) {
            swallow(shots * SHOT_WORTH);
        }
    }

    /** {@code much} more gone into it. */
    public void swallow(float much) {
        Vector3f now = entityData.get(DATA_END);
        entityData.set(DATA_END, new Vector3f(Math.min(now.x + much, power * RAY_MOST / RAY_GIVES), 0, 0));
        flash();
        sound(ModSounds.VOID_DISC.get(), .8f, 1.5f);
    }

    /** Whether what comes from {@code from} meets the disc before it meets {@code bearer}. */
    public boolean between(LivingEntity bearer, Vec3 from) {
        Vec3 to = from.subtract(bearer.getEyePosition());
        return to.lengthSqr() < .25 || to.normalize().dot(bearer.getLookAngle()) > .25;
    }

    /** Cast again: all it swallowed, given back in one straight line of black. */
    public HollowScene giveBack(LivingEntity caster) {
        float much = swallowed(), blow = power + much * RAY_GIVES;
        Vec3 from = before(caster, 1), look = caster.getLookAngle(), to = caster.getEyePosition().add(look.scale(RAY_LONG));
        HitResult wall = level().clip(new ClipContext(caster.getEyePosition(), to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        Vec3 stop = wall.getType() == HitResult.Type.MISS ? to : wall.getLocation();
        float wide = Math.min(1.1f, .24f + .5f * much / Math.max(1, power));
        HollowScene ray = spawn(level(), caster, spell, spellLevel, Kind.RAY, from, look, stop, wide, RAY_LIFE, blow);
        ray.sound(ModSounds.VOID_RAY.get(), 3, 1.1f - .3f * wide);
        SpellUtil.cameraShake(level(), from, 10, 18);
        discard();
        return ray;
    }

    private void ray() {
        if (tickCount == 2) {
            LivingEntity caster = getLivingOwner();
            Vec3 a = position(), b = end();
            float wide = getSize();
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(a, b).inflate(wide + 1), e -> e.isAlive() && !e.isSpectator() && !SpellUtil.isAlly(caster, e))) {
                AABB body = e.getBoundingBox().inflate(wide + .15);
                if ((body.contains(a) || body.clip(a, b).isPresent()) && hurt(e, power) && !UmbraScene.tooVast(e)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(aim().scale(.9)).add(0, .2, 0));
                    e.hurtMarked = true;
                }
            }
            burst(b, .8f + wide);
        }
        if (tickCount > getLife()) {
            discard();
        }
    }

    // ---------------------------------------------------------------- Black Halo

    public static HollowScene crown(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, int life, float power) {
        HollowScene s = spawn(level, caster, spell, spellLevel, Kind.HALO, caster.position(), caster.getLookAngle(), caster.position(), HALO_R, life, power);
        s.sound(ModSounds.VOID_INCARNATE.get(), 2, 1.5f);
        return s;
    }

    /** Where the halo is at the back of {@code e}: behind their head and shoulders. */
    public static Vec3 behind(LivingEntity e, float partialTicks) {
        float yaw = Mth.rotLerp(partialTicks, e.yBodyRotO, e.yBodyRot) * Mth.DEG_TO_RAD, size = e.getBbHeight() / 1.8f;
        return e.getPosition(partialTicks).add(Mth.sin(yaw) * .42 * size, 1.60 * size, -Mth.cos(yaw) * .42 * size);
    }

    /** How far on its way the halo thrown is: 0 at the back, 1 where it turns, 0 again. */
    public float thrown(float partialTicks) {
        if (getKind() != Kind.HALO || state() != 2) {
            return 0;
        }
        float t = sinceFlash(partialTicks) / THROW;
        return t >= 2 || t < 0 ? 0 : Mth.sin(t * Mth.HALF_PI);
    }

    /** Where it is now, on the back of {@code e} or thrown. */
    public Vec3 haloAt(LivingEntity e, float partialTicks) {
        return behind(e, partialTicks).lerp(end(), thrown(partialTicks));
    }

    /** Whom a ray of it struck last, and how long ago. */
    public int rayTo() {
        int[] ids = struck();
        return ids.length == 0 ? -1 : ids[0];
    }

    public float sinceRay(float partialTicks) {
        return ((int) level().getGameTime() - entityData.get(DATA_STRUCK).getInt("At")) + partialTicks;
    }

    private void halo(LivingEntity caster) {
        follow(caster, 0);
        if (state() == 1) {
            if (sinceFlash(0) >= LEAVING) {
                discard();
            }
            return;
        }
        if (state() == 2) {
            slice(caster);
            return;
        }
        if (tickCount >= getLife()) {
            setState(1);
            sound(ModSounds.VOID_NOWHERE.get(), 1.4f, 1.1f);
            return;
        }
        if (tickCount > COMING && tickCount % RAY_EVERY == 0) {
            strikeOne(caster);
        }
    }

    /** One of its rays goes through the nearest foe before the caster. */
    private void strikeOne(LivingEntity caster) {
        Vec3 eye = caster.getEyePosition(), look = caster.getLookAngle();
        SpellUtil.enemiesAround(level(), eye, RAY_REACH, caster, e -> !e.isSpectator() && e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look) > .5 && caster.hasLineOfSight(e)).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(caster))).ifPresent(e -> {
                    CompoundTag tag = new CompoundTag();
                    tag.putIntArray("Ids", new int[]{e.getId()});
                    tag.putInt("At", (int) level().getGameTime());
                    entityData.set(DATA_STRUCK, tag);
                    e.invulnerableTime = 0;
                    hurt(e, power * RAY_SHARE);
                    soundAt(e.position(), ModSounds.VOID_NEEDLE.get(), 1.4f, .8f);
                    sound(ModSounds.VOID_NEEDLE.get(), .8f, 1.3f);
                });
    }

    /** Cast again: it leaves the back, lies flat, and goes where the caster looks, cutting; then comes home. */
    public boolean hurl(LivingEntity caster) {
        if (getKind() != Kind.HALO || state() != 0) {
            return false;
        }
        Vec3 eye = caster.getEyePosition(), to = eye.add(caster.getLookAngle().scale(THROW_FAR));
        HitResult wall = level().clip(new ClipContext(eye, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        Vec3 stop = wall.getType() == HitResult.Type.MISS ? to : wall.getLocation().subtract(caster.getLookAngle().scale(.6));
        entityData.set(DATA_END, stop.toVector3f());
        passed.clear();
        setState(2);
        sound(ModSounds.VOID_CUT.get(), 2, .8f);
        return true;
    }

    private void slice(LivingEntity caster) {
        float since = sinceFlash(0);
        if (since == THROW) {
            passed.clear();
        }
        Vec3 from = behind(caster, 1).lerp(end(), Mth.sin(Mth.clamp((since - 1) / THROW, 0, 2) * Mth.HALF_PI)), to = haloAt(caster, 0);
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(THROWN_R, 1.1, THROWN_R),
                e -> e.isAlive() && !e.isSpectator() && !SpellUtil.isAlly(caster, e) && !passed.contains(e.getId()))) {
            AABB body = e.getBoundingBox().inflate(THROWN_R * .85, .5, THROWN_R * .85);
            if (body.contains(to) || body.clip(from, to).isPresent()) {
                passed.add(e.getId());
                e.invulnerableTime = 0;
                if (hurt(e, power)) {
                    soundAt(e.position(), ModSounds.VOID_ERASE.get(), .8f, 1.6f);
                    SpellUtil.particles(level(), ParticleTypes.SQUID_INK, e.getX(), e.getY() + e.getBbHeight() * .55, e.getZ(), 6, .2, .1, .2, .05);
                }
            }
        }
        if (since >= THROW * 2) {
            setState(tickCount >= getLife() ? 1 : 0);
            sound(ModSounds.VOID_DISC.get(), 1.2f, .9f);
        }
    }

    // ---------------------------------------------------------------- the dread of it

    /** Creatures near {@code caster} that are only creatures run from them. */
    private void dread(LivingEntity caster, double r) {
        if (tickCount % 12 == 0) {
            flee(level(), caster, caster.position(), r);
        }
    }

    /** Every foe within {@code r} of {@code at} that is no more than a creature forgets what it was after, and runs. */
    static void flee(Level level, LivingEntity caster, Vec3 at, double r) {
        for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(at, at).inflate(r, r * .5, r),
                m -> m.isAlive() && !m.isNoAi() && m.getMaxHealth() < FEARLESS && !UmbraScene.tooVast(m) && !SpellUtil.isAlly(caster, m))) {
            Vec3 away = mob.position().subtract(at).multiply(1, 0, 1);
            away = away.lengthSqr() < .01 ? new Vec3(1, 0, 0) : away.normalize();
            mob.setTarget(null);
            Vec3 to = mob.position().add(away.scale(9));
            mob.getNavigation().moveTo(to.x, to.y, to.z, 1.45);
        }
    }

    // ---------------------------------------------------------------- The Other

    public static HollowScene other(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, int life, float power) {
        HollowScene s = spawn(level, caster, spell, spellLevel, Kind.OTHER, caster.position(), caster.getLookAngle(), Vec3.ZERO, 1, life, power);
        s.sound(ModSounds.VOID_INCARNATE.get(), 2.6f, .8f);
        return s;
    }

    /** Whom it struck last with its caster, and how long ago. */
    public int struckWith() {
        return entityData.get(DATA_STRUCK).getInt("Hit") - 1;
    }

    /** Those it holds up. */
    private List<LivingEntity> gripped() {
        List<LivingEntity> all = new ArrayList<>();
        for (int id : struck()) {
            if (level().getEntity(id) instanceof LivingEntity e && e.isAlive() && e.distanceToSqr(this) < 48 * 48) {
                all.add(e);
            }
        }
        return all;
    }

    private void other(LivingEntity caster) {
        follow(caster, 0);
        dread(caster, DREAD);
        if (state() == 1) {
            if (sinceFlash(0) >= LEAVING) {
                discard();
            }
            return;
        }
        if (tickCount >= getLife()) {
            letFall();
            setState(1);
            sound(ModSounds.VOID_NOWHERE.get(), 1.6f, .8f);
            return;
        }
        if (state() != 2) {
            return;
        }
        float since = sinceFlash(0);
        for (LivingEntity e : gripped()) {
            // Up by the throat, and there they hang
            Vec3 from = lifted.computeIfAbsent(e.getId(), k -> e.position());
            Vec3 to = from.add(0, LIFTS + .12 * Math.sin(since * .2 + e.getId()), 0).subtract(e.position()).scale(.28);
            to = to.lengthSqr() > 1 ? to.normalize() : to;
            if (e instanceof Mob) {
                // Stunned, it has no movement of its own: it is moved
                e.setDeltaMovement(Vec3.ZERO);
                e.move(MoverType.SELF, to);
            } else {
                e.setDeltaMovement(to);
            }
            e.hurtMarked = true;
            e.resetFallDistance();
            effect(e, ModEffects.STUNNED, 6, 0);
            if (tickCount % 20 == 0) {
                hurt(e, power * .15f);
            }
        }
        if (since > GRIP) {
            crush(caster);
        }
    }

    /** Its hand held out: all those before {@code caster} are lifted. How many. */
    public int grip(LivingEntity caster) {
        if (getKind() != Kind.OTHER || state() != 0) {
            return 0;
        }
        Vec3 eye = caster.getEyePosition(), look = caster.getLookAngle();
        List<LivingEntity> foes = SpellUtil.enemiesAround(level(), eye, OTHER_REACH, caster, e -> {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            return !e.isSpectator() && !UmbraScene.tooVast(e) && (to.lengthSqr() < 4 || to.normalize().dot(look) > GESTURE_CONE) && caster.hasLineOfSight(e);
        });
        foes.sort(Comparator.comparingDouble(e -> e.distanceToSqr(caster)));
        if (foes.isEmpty()) {
            return 0;
        }
        foes = foes.size() > OTHER_MOST ? foes.subList(0, OTHER_MOST) : foes;
        lifted.clear();
        CompoundTag tag = entityData.get(DATA_STRUCK).copy();
        tag.putIntArray("Ids", foes.stream().map(Entity::getId).toList());
        entityData.set(DATA_STRUCK, tag);
        entityData.set(DATA_AIM, look.toVector3f());
        setState(2);
        sound(ModSounds.VOID_ORB.get(), 2, .7f);
        return foes.size();
    }

    /** Its fist closed: they are dashed down, broken. */
    public void crush(LivingEntity caster) {
        if (getKind() != Kind.OTHER || state() != 2) {
            return;
        }
        List<LivingEntity> foes = gripped();
        letFall();
        setState(0);
        for (LivingEntity e : foes) {
            e.invulnerableTime = 0;
            hurt(e, power * CRUSHES);
            e.setDeltaMovement(0, -1.7, 0);
            e.hurtMarked = true;
            burst(e.position().add(0, e.getBbHeight() * .5, 0), foes.size() == 1 ? 2.3f : 1.4f);
        }
        if (!foes.isEmpty()) {
            sound(ModSounds.VOID_ERASE.get(), 3, .75f);
            SpellUtil.cameraShake(level(), foes.getFirst().position(), 14, 30);
        }
    }

    private void letFall() {
        for (LivingEntity e : gripped()) {
            e.removeEffect(ModEffects.STUNNED);
        }
        lifted.clear();
        CompoundTag tag = entityData.get(DATA_STRUCK).copy();
        tag.remove("Ids");
        entityData.set(DATA_STRUCK, tag);
    }

    /** Its caster has struck {@code e}: so does it. */
    public void strikeWith(LivingEntity e) {
        if (getKind() != Kind.OTHER || state() != 0 || sinceRay(0) < LUNGE) {
            return;
        }
        CompoundTag tag = entityData.get(DATA_STRUCK).copy();
        tag.putInt("Hit", e.getId() + 1);
        tag.putInt("At", (int) level().getGameTime());
        entityData.set(DATA_STRUCK, tag);
        e.invulnerableTime = 0;
        hurt(e, power * WITH_THEIRS);
        soundAt(e.position(), ModSounds.VOID_CUT.get(), 1.2f, 1.2f);
    }

    // ---------------------------------------------------------------- Passing Shadow

    /** How far one can go from {@code from} along {@code way} before something stops them: up a step, if there is one. */
    private static Vec3 passes(Level level, LivingEntity e, Vec3 from, Vec3 way, float far) {
        Vec3 at = from;
        AABB body = e.getDimensions(e.getPose()).makeBoundingBox(Vec3.ZERO).deflate(1.0E-3);
        for (float gone = 0; gone < far; gone += .25f) {
            Vec3 next = at.add(way.scale(.25));
            if (!level.noCollision(e, body.move(next))) {
                next = next.add(0, 1.02, 0);
                if (!level.noCollision(e, body.move(next))) {
                    break;
                }
            }
            at = next;
        }
        return at;
    }

    /** {@code caster} is elsewhere, {@code far} blocks on at most, and all those on the way are marked. Null: there is no way. */
    @Nullable
    public static HollowScene pass(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float far, float power) {
        Vec3 from = caster.position(), look = caster.getLookAngle();
        Vec3 way = caster.onGround() && Math.abs(look.y) < .5 && look.multiply(1, 0, 1).lengthSqr() > .1 ? look.multiply(1, 0, 1).normalize() : look;
        Vec3 to = passes(level, caster, from, way, far);
        if (to.distanceToSqr(from) < 1) {
            return null;
        }
        HollowScene s = spawn(level, caster, spell, spellLevel, Kind.PASSAGE, from, way, to, PASS_WIDE, 200, power * (caster.getMainHandItem().is(ModItems.ABYSSAL_BLADE.get()) ? WITH_BLADE : 1));
        Vec3 up = new Vec3(0, caster.getBbHeight() * .5, 0), a = from.add(up), b = to.add(up);
        List<Integer> crossed = new ArrayList<>();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(a, b).inflate(PASS_WIDE + 1), e -> e.isAlive() && !e.isSpectator() && !SpellUtil.isAlly(caster, e))) {
            AABB body = e.getBoundingBox().inflate(PASS_WIDE);
            if (body.contains(a) || body.clip(a, b).isPresent()) {
                crossed.add(e.getId());
                effect(e, MobEffects.MOVEMENT_SLOWDOWN, SETTLES + 6, 4);
            }
        }
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("Ids", crossed);
        s.entityData.set(DATA_STRUCK, tag);
        if (caster.isPassenger()) {
            caster.stopRiding();
        }
        caster.teleportTo(to.x, to.y, to.z);
        caster.setDeltaMovement(way.scale(.25));
        caster.hurtMarked = true;
        caster.resetFallDistance();
        s.sound(ModSounds.VOID_SHIFT.get(), 1.6f, 1.25f);
        s.soundAt(to, ModSounds.VOID_CUT.get(), 1.4f, 1.3f);
        return s;
    }

    private void passage(@Nullable LivingEntity caster) {
        if (state() == 1) {
            if (sinceFlash(0) > FADES) {
                discard();
            }
            return;
        }
        // Not before they have stopped: the last of their steps settles for all
        float last = age(0);
        for (HollowScene s : level().getEntitiesOfClass(HollowScene.class, getBoundingBox().inflate(96),
                s -> !s.isRemoved() && s.getKind() == Kind.PASSAGE && s.getOwnerUUID() != null && s.getOwnerUUID().equals(getOwnerUUID()))) {
            last = Math.min(last, s.age(0));
        }
        if (last < SETTLES) {
            return;
        }
        setState(1);
        boolean any = false;
        for (int id : struck()) {
            if (level().getEntity(id) instanceof LivingEntity e && e.isAlive()) {
                any = true;
                e.invulnerableTime = 0;
                if (hurt(e, power)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(aim().multiply(.25, 0, .25)).add(0, .18, 0));
                    e.hurtMarked = true;
                    soundAt(e.position(), ModSounds.VOID_ERASE.get(), 1, 1.5f);
                }
            }
        }
        if (any) {
            soundAt(end(), ModSounds.VOID_CUT.get(), 2.4f, .9f);
            SpellUtil.cameraShake(level(), end(), 8, 20);
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 160 * 160;
    }
}
