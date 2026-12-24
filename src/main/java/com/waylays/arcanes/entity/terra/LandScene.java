package com.waylays.arcanes.entity.terra;

import net.minecraft.world.entity.player.Player;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.terra.TerraSpell;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The land itself at work (Earth and Stone): what the caster stands on, taken as it is. Each spell is a kind of this scene;
 * client/render/terra/LandSceneRenderer draws it with the very blocks that lie there. None of them changes the land.
 * <ul>
 * <li>{@link Kind#BURROW}: the caster goes under it, a mound running where they go (Burrow), and bursts out.</li>
 * <li>{@link Kind#BOULDER}: a piece of it torn out, held overhead, thrown (Uproot).</li>
 * <li>{@link Kind#SAND}: it turns to sand that turns and swallows (Quicksand).</li>
 * <li>{@link Kind#STATUE}: a foe turned to stone, that the next blow breaks (Petrify).</li>
 * <li>{@link Kind#SLIDE}: boulders rolling abreast (Rockslide).</li>
 * <li>{@link Kind#PILLAR}: a pillar of it that shoots up under someone (Rising Pillar).</li>
 * </ul>
 */
public class LandScene extends SpellEffectEntity {
    public enum Kind { BURROW, BOULDER, SAND, STATUE, SLIDE, PILLAR }

    /** Burrow: how long it takes to go under, how long out of the ground before it is over, how far bursting out strikes. */
    public static final int UNDER = 8, OUT_OF_IT = 14;
    public static final float ERUPT_R = 3.6f;
    /** Uproot: how long it takes to tear out, how long it can be held, how it flies, how far it strikes, how long its pieces lie. */
    public static final int TEAR = 14, HOLD = 160, PIECES = 24;
    public static final float HURL = 1.35f, FALLS = .055f, CRASH_R = 4.2f;
    /** Quicksand: how fast one sinks (blocks a tick), how deep of one's height, how long it takes to come, and to go. */
    public static final float SINKS = .012f, DEEP = .78f;
    public static final int COMES = 12, GOES = 12;
    /** Petrify: how long the stone takes to climb, what the blow that breaks it is worth, how long its pieces lie. */
    public static final int CLIMBS = 8, BROKEN = 20;
    public static final float BREAKING = 1.75f;
    /** Rockslide: how many boulders, how far apart, how fast they roll. */
    public static final int ROCKS = 6;
    public static final float APART = 1.75f, ROLLS = .72f;
    /** Rising Pillar: how high, when it has struck, how long it stands, how long it takes to go. */
    public static final int TALL = 4, SHOT = 3, STANDS = 34, SINKING = 10;

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(LandScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(LandScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SIZE = SynchedEntityData.defineId(LandScene.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> DATA_AIM = SynchedEntityData.defineId(LandScene.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> DATA_CASTER = SynchedEntityData.defineId(LandScene.class, EntityDataSerializers.INT);
    /** The statue: who it is. */
    private static final EntityDataAccessor<Integer> DATA_TARGET = SynchedEntityData.defineId(LandScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_FLASH = SynchedEntityData.defineId(LandScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BORN = SynchedEntityData.defineId(LandScene.class, EntityDataSerializers.INT);
    /** The boulder: 0 held, 1 thrown, 2 in pieces. The statue: 1 broken. The sand: 1 going. */
    private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(LandScene.class, EntityDataSerializers.INT);
    /** The boulder: where it was torn from. */
    private static final EntityDataAccessor<Vector3f> DATA_FROM = SynchedEntityData.defineId(LandScene.class, EntityDataSerializers.VECTOR3);
    /** The sand: who is in it (Ids), and since when (Since). */
    private static final EntityDataAccessor<CompoundTag> DATA_HELD = SynchedEntityData.defineId(LandScene.class, EntityDataSerializers.COMPOUND_TAG);

    private static final ResourceLocation DIGS = ArcanesOublies.id("burrow");

    @Nullable
    private AbstractSpell spell;
    private int spellLevel = 1;
    private float power = 1;
    private int strikes, aloft;
    private Vec3 flying = Vec3.ZERO, before = Vec3.ZERO;
    private final Set<Long> hit = new HashSet<>();
    private final Map<Integer, Integer> sinking = new LinkedHashMap<>();
    @Nullable
    private List<List<Vec3>> ways;
    /** Client: what the renderer worked out once for this scene. */
    @Nullable
    public Object cache;

    public LandScene(EntityType<? extends LandScene> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    private static LandScene spawn(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, Kind kind, Vec3 at, Vec3 aim, float size, int life, float power) {
        LandScene s = new LandScene(ModEntities.LAND_SCENE.get(), level);
        s.setOwner(caster);
        s.spell = spell;
        s.spellLevel = spellLevel;
        s.power = power;
        s.entityData.set(DATA_KIND, kind.ordinal());
        s.entityData.set(DATA_LIFE, life);
        s.entityData.set(DATA_SIZE, size);
        s.entityData.set(DATA_AIM, (aim.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : aim.normalize()).toVector3f());
        s.entityData.set(DATA_CASTER, caster.getId());
        s.entityData.set(DATA_BORN, (int) level.getGameTime());
        s.entityData.set(DATA_FROM, at.toVector3f());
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
        builder.define(DATA_FROM, new Vector3f());
        builder.define(DATA_HELD, new CompoundTag());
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

    public Vec3 from() {
        return new Vec3(entityData.get(DATA_FROM));
    }

    @Nullable
    private LivingEntity living(EntityDataAccessor<Integer> who) {
        int id = entityData.get(who);
        return id >= 0 && level().getEntity(id) instanceof LivingEntity e ? e : null;
    }

    @Nullable
    public LivingEntity caster() {
        return living(DATA_CASTER);
    }

    @Nullable
    public LivingEntity target() {
        return living(DATA_TARGET);
    }

    public int state() {
        return entityData.get(DATA_STATE);
    }

    private void setState(int v) {
        entityData.set(DATA_STATE, v);
        entityData.set(DATA_FLASH, (int) level().getGameTime());
    }

    /** Ticks since it came (the same on every side, whenever it was first seen), with the partial tick. */
    public float age(float partialTicks) {
        return (float) (level().getGameTime() - entityData.get(DATA_BORN)) + partialTicks;
    }

    public float sinceFlash(float partialTicks) {
        return ((int) level().getGameTime() - entityData.get(DATA_FLASH)) + partialTicks;
    }

    public int strikes() {
        return strikes;
    }

    /** A number from 0 to 1, the {@code k}th of this casting's, the same on both sides. */
    public float chance(int k) {
        int h = (entityData.get(DATA_BORN) * 31 + entityData.get(DATA_CASTER)) * 0x9E3779B1 + k * 0x85EBCA6B;
        h ^= h >>> 15;
        h *= 0xC2B2AE35;
        h ^= h >>> 13;
        return (h >>> 8) / (float) (1 << 24);
    }

    /** How deep in the sand {@code e} is, in blocks. */
    public float sunk(Entity e, float partialTicks) {
        CompoundTag held = entityData.get(DATA_HELD);
        int[] ids = held.getIntArray("Ids"), since = held.getIntArray("Since");
        for (int i = 0; i < ids.length && i < since.length; i++) {
            if (ids[i] == e.getId()) {
                float deep = Math.min(e.getBbHeight() * DEEP, Math.max(0, age(partialTicks) - since[i]) * SINKS * Math.max(1, e.getBbHeight()));
                return state() == 1 ? deep * (1 - Mth.clamp(sinceFlash(partialTicks) / GOES, 0, 1)) : deep;
            }
        }
        return 0;
    }

    /** The scene of {@code kind} at work on {@code e} (its caster; the statue: who it is), if any (server). */
    @Nullable
    public static LandScene on(LivingEntity e, Kind kind) {
        for (LandScene s : e.level().getEntitiesOfClass(LandScene.class, e.getBoundingBox().inflate(8),
                s -> !s.isRemoved() && s.getKind() == kind && s.entityData.get(kind == Kind.STATUE ? DATA_TARGET : DATA_CASTER) == e.getId() && (kind != Kind.STATUE && kind != Kind.BOULDER || s.state() == 0))) {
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

    /** {@code e} thrown: {@code out} along {@code way}, {@code up} into the air. */
    private static void thrown(LivingEntity e, Vec3 way, double out, double up) {
        double k = 1 - Mth.clamp(e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0, 1);
        if (k <= .01 || TerraScene.tooVast(e)) {
            return;
        }
        Vec3 flat = way.multiply(1, 0, 1);
        flat = flat.lengthSqr() < 1.0E-4 ? Vec3.ZERO : flat.normalize();
        e.setDeltaMovement(e.getDeltaMovement().scale(.4).add(flat.scale(out * k)).add(0, up * k, 0));
        e.hurtMarked = true;
    }

    private BlockState groundAt(Vec3 at) {
        BlockState s = level().getBlockState(BlockPos.containing(at.x, at.y - .5, at.z));
        return s.isAir() ? Blocks.STONE.defaultBlockState() : s;
    }

    /** Bits of the ground there thrown up. */
    private void rubble(Vec3 at, int count, double spread, double speed) {
        SpellUtil.particles(level(), new BlockParticleOption(ParticleTypes.BLOCK, groundAt(at)), at.x, at.y + .2, at.z, count, spread, .2, spread, speed);
    }

    private void tremor(Vec3 at, float r) {
        TerraScene.spawn(level(), getLivingOwner(), spell, spellLevel, TerraScene.Kind.TREMOR, Ground.near(level(), at, 2, 4), new Vec3(0, 0, 1), r, 26, 0);
    }

    private static void speed(LivingEntity e, double by) {
        AttributeInstance a = e.getAttribute(Attributes.MOVEMENT_SPEED);
        if (a != null) {
            a.removeModifier(DIGS);
            if (by != 0) {
                a.addTransientModifier(new AttributeModifier(DIGS, by, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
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
        if ((kind == Kind.BURROW || kind == Kind.BOULDER && state() == 0) && (caster == null || !caster.isAlive() || caster.level() != level())) {
            discard();
            return;
        }
        switch (kind) {
            case BURROW -> burrow(caster);
            case BOULDER -> boulder(caster);
            case SAND -> sand();
            case STATUE -> statue();
            case SLIDE -> slide();
            case PILLAR -> {
                if (tickCount == SHOT) {
                    shoot();
                } else if (tickCount > STANDS + SINKING) {
                    discard();
                }
            }
        }
    }

    private void clientTick(Kind kind) {
        long now = level().getGameTime();
        switch (kind) {
            case BURROW -> LandForms.mark(entityData.get(DATA_CASTER), kind, getId(), now);
            case STATUE -> {
                if (state() == 0) {
                    LandForms.mark(entityData.get(DATA_TARGET), kind, getId(), now);
                }
            }
            case SAND -> {
                for (int id : entityData.get(DATA_HELD).getIntArray("Ids")) {
                    LandForms.mark(id, kind, getId(), now);
                }
            }
            case BOULDER -> {
                LivingEntity caster = caster();
                if (state() == 0 && caster != null) {
                    // Kept over their head by the client itself (a place sent each tick trails behind them)
                    Vec3 at = overhead(caster, 1);
                    xo = xOld = getX();
                    yo = yOld = getY();
                    zo = zOld = getZ();
                    setPos(at.x, at.y, at.z);
                }
            }
            default -> {
            }
        }
    }

    /** Whatever ends it, whoever it had hold of is themselves again, and the cast that was to follow closed. */
    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && !isRemoved()) {
            LivingEntity caster = getLivingOwner();
            switch (getKind()) {
                case BURROW -> {
                    if (caster != null) {
                        speed(caster, 0);
                        TerraSpell.closeRecast(ModSpells.BURROW.get(), caster);
                    }
                }
                case BOULDER -> {
                    if (caster != null && state() == 0) {
                        TerraSpell.closeRecast(ModSpells.UPROOT.get(), caster);
                    }
                }
                case STATUE -> release();
                case SAND -> sinking.keySet().forEach(id -> {
                    if (level().getEntity(id) instanceof LivingEntity e) {
                        e.removeEffect(ModEffects.STONE_HELD);
                    }
                });
                default -> {
                }
            }
        }
        super.remove(reason);
    }

    // ---------------------------------------------------------------- Burrow

    /** Whether {@code e} stands on something to go under. */
    public static boolean diggable(LivingEntity e) {
        // (one who flies, their feet on it, is not said to be on the ground)
        return Ground.isEarth(e.level().getBlockState(BlockPos.containing(e.getX(), e.getY() - .2, e.getZ())));
    }

    public static LandScene burrow(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, int life, float power) {
        LandScene s = spawn(level, caster, spell, spellLevel, Kind.BURROW, caster.position(), TerraSpell.facing(caster), 1, life, power);
        s.before = caster.position();
        if (caster instanceof Player player && player.getAbilities().flying) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
        speed(caster, 1.1);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, caster.getBoundingBox().inflate(32), m -> m.getTarget() == caster)) {
            mob.setTarget(null);
        }
        s.sound(ModSounds.TERRA_SLABS.get(), 1.4f, .8f);
        s.rubble(caster.position(), 40, .5, .15);
        return s;
    }

    private void burrow(LivingEntity caster) {
        follow(caster, 0);
        caster.resetFallDistance();
        BlockPos under = BlockPos.containing(caster.getX(), caster.getY() - .2, caster.getZ());
        aloft = caster.onGround() && Ground.isEarth(level().getBlockState(under)) ? 0 : aloft + 1;
        if (tickCount >= getLife() || aloft > OUT_OF_IT) {
            erupt(caster);
            return;
        }
        double went = caster.position().subtract(before).horizontalDistance();
        before = caster.position();
        if (went > .04 && aloft == 0) {
            if (tickCount % 2 == 0) {
                rubble(caster.position(), 5, .35, .06);
            }
            if (tickCount % 5 == 0) {
                sound(level().getBlockState(under).getSoundType().getBreakSound(), .9f, .6f);
            }
            for (LivingEntity e : enemies(1.3, caster.position().add(0, .5, 0))) {
                // The ground goes from under them
                effect(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 2);
            }
        }
    }

    /** Out of the ground, and whoever stood there up with it. */
    public void erupt(LivingEntity caster) {
        if (getKind() != Kind.BURROW || isRemoved()) {
            return;
        }
        Vec3 at = caster.position();
        for (LivingEntity e : enemies(ERUPT_R, at)) {
            if (hurt(e, power)) {
                thrown(e, e.position().subtract(at), .35, .95);
            }
        }
        rubble(at, 90, 1.1, .3);
        tremor(at, 3.6f);
        sound(ModSounds.TERRA_QUAKE.get(), 2.2f, 1.25f);
        SpellUtil.cameraShake(level(), at, 10, 16);
        if (aloft <= OUT_OF_IT) {
            caster.setDeltaMovement(caster.getDeltaMovement().multiply(1, 0, 1).add(0, .72, 0));
            caster.hurtMarked = true;
        }
        discard();
    }

    // ---------------------------------------------------------------- Uproot

    /** Where the boulder is held: over the head of {@code e}. */
    public static Vec3 overhead(LivingEntity e, float partialTicks) {
        return e.getPosition(partialTicks).add(0, e.getBbHeight() + 1.55, 0);
    }

    public static LandScene uproot(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        Vec3 from = Ground.near(level, caster.position().add(TerraSpell.facing(caster).scale(2.6)), 2, 4);
        LandScene s = spawn(level, caster, spell, spellLevel, Kind.BOULDER, overhead(caster, 1), TerraSpell.facing(caster), 1, 100000, power);
        s.entityData.set(DATA_FROM, from.toVector3f());
        s.soundAt(from, ModSounds.TERRA_QUAKE.get(), 1.8f, 1.3f);
        s.rubble(from, 60, 1.1, .2);
        SpellUtil.cameraShake(level, from, 8, 12);
        return s;
    }

    private void boulder(@Nullable LivingEntity caster) {
        switch (state()) {
            case 0 -> {
                Vec3 at = overhead(caster, 1);
                setPos(at.x, at.y, at.z);
                caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, 0, false, false, false));
                if (tickCount % 12 == 0) {
                    SpellUtil.particles(level(), new BlockParticleOption(ParticleTypes.BLOCK, groundAt(from())), at.x, at.y - 1, at.z, 5, .8, .1, .8, .02);
                }
                if (tickCount >= HOLD) {
                    hurl(caster);
                }
            }
            case 1 -> {
                Vec3 from = position(), to = from.add(flying);
                flying = flying.scale(.99).add(0, -FALLS, 0);
                HitResult wall = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
                Vec3 stop = wall.getType() == HitResult.Type.MISS ? to : wall.getLocation();
                boolean met = wall.getType() != HitResult.Type.MISS;
                for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(from, stop).inflate(1.3), e -> e.isAlive() && !e.isSpectator() && e != caster && !SpellUtil.isAlly(caster, e))) {
                    stop = e.getBoundingBox().getCenter();
                    met = true;
                    break;
                }
                setPos(stop.x, stop.y, stop.z);
                if (met) {
                    crash(stop);
                } else if (sinceFlash(0) > 100) {
                    discard();
                }
            }
            default -> {
                if (sinceFlash(0) > PIECES) {
                    discard();
                }
            }
        }
    }

    /** It leaves their hands, for where they look. False if it is not theirs to throw yet, or any more. */
    public boolean hurl(LivingEntity caster) {
        if (getKind() != Kind.BOULDER || state() != 0 || tickCount < TEAR) {
            return false;
        }
        // From over their head to what they look at, as high as it must go to come down there
        Vec3 look = caster.getLookAngle(), eye = caster.getEyePosition(), end = eye.add(look.scale(26));
        LivingEntity foe = SpellUtil.aimedEnemy(level(), caster, 26);
        HitResult wall = level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        Vec3 mark = foe != null ? foe.getBoundingBox().getCenter() : wall.getType() == HitResult.Type.MISS ? end : wall.getLocation(), way = mark.subtract(position());
        double far = way.length();
        flying = (far < .5 ? look : way.scale(1 / far)).scale(HURL).add(0, FALLS * far / HURL * .5, 0);
        entityData.set(DATA_AIM, look.toVector3f());
        setState(1);
        TerraSpell.closeRecast(ModSpells.UPROOT.get(), caster);
        sound(SoundEvents.TRIDENT_RIPTIDE_1.value(), 1.6f, .5f);
        return true;
    }

    private void crash(Vec3 at) {
        setState(2);
        for (LivingEntity e : enemies(CRASH_R, at)) {
            e.invulnerableTime = 0;
            float near = (float) Mth.clamp(1.25 - at.distanceTo(e.getBoundingBox().getCenter()) / CRASH_R * .7, .5, 1);
            if (hurt(e, power * near)) {
                thrown(e, e.position().subtract(at), .8 * near, .45);
            }
        }
        SpellUtil.particles(level(), new BlockParticleOption(ParticleTypes.BLOCK, groundAt(from())), at.x, at.y, at.z, 90, 1.2, .7, 1.2, .3);
        tremor(at, 4);
        sound(ModSounds.TERRA_IMPACT.get(), 3, 1.25f);
        SpellUtil.cameraShake(level(), at, 14, 24);
    }

    // ---------------------------------------------------------------- Quicksand

    public static LandScene quicksand(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, Vec3 at, float radius, int life, float power) {
        LandScene s = spawn(level, caster, spell, spellLevel, Kind.SAND, Ground.near(level, at, 3, 6), new Vec3(0, 1, 0), radius, life, power);
        s.sound(SoundEvents.SAND_BREAK, 2.5f, .5f);
        s.sound(ModSounds.TERRA_QUAKE.get(), 1.4f, .7f);
        return s;
    }

    private void sand() {
        if (state() == 1) {
            if (sinceFlash(0) > GOES) {
                discard();
            }
            return;
        }
        if (tickCount >= getLife()) {
            setState(1);
            return;
        }
        if (tickCount < COMES) {
            return;
        }
        List<LivingEntity> in = new ArrayList<>(enemies(getSize() + 1, position()));
        in.removeIf(e -> e.position().subtract(position()).horizontalDistance() > getSize() || Math.abs(e.getY() - getY()) > 1.6 || !e.onGround() && !sinking.containsKey(e.getId()) || TerraScene.tooVast(e));
        boolean other = sinking.keySet().removeIf(id -> {
            boolean gone = in.stream().noneMatch(e -> e.getId() == id);
            if (gone && level().getEntity(id) instanceof LivingEntity e) {
                e.removeEffect(ModEffects.STONE_HELD);
            }
            return gone;
        });
        for (LivingEntity e : in) {
            if (sinking.putIfAbsent(e.getId(), (int) age(0)) == null) {
                other = true;
            }
            float deep = sunk(e, 0) / e.getBbHeight();
            effect(e, MobEffects.MOVEMENT_SLOWDOWN, 10, 1 + (int) (deep * 5));
            if (deep > .3f) {
                effect(e, ModEffects.STONE_HELD, 8, 0);
            }
            // Down, and to the middle
            Vec3 to = position().subtract(e.position()).multiply(1, 0, 1);
            if (to.lengthSqr() > .5) {
                Vec3 pull = to.normalize().scale(.035);
                e.setDeltaMovement(e.getDeltaMovement().multiply(.6, 1, .6).add(pull.x, Math.min(0, -e.getDeltaMovement().y), pull.z));
                e.hurtMarked = true;
            }
            if (tickCount % 20 == 0 && deep > .2f) {
                e.invulnerableTime = 0;
                hurt(e, power * (.25f + .5f * deep));
                soundAt(e.position(), SoundEvents.SAND_FALL, 1.6f, .6f);
            }
        }
        if (other) {
            CompoundTag tag = new CompoundTag();
            tag.putIntArray("Ids", new ArrayList<>(sinking.keySet()));
            tag.putIntArray("Since", new ArrayList<>(sinking.values()));
            entityData.set(DATA_HELD, tag);
        }
        if (tickCount % 14 == 0) {
            sound(SoundEvents.SAND_STEP, 2, .5f);
        }
    }

    // ---------------------------------------------------------------- Petrify

    public static LandScene petrify(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, LivingEntity target, int life, float power) {
        LandScene s = spawn(level, caster, spell, spellLevel, Kind.STATUE, target.position(), TerraSpell.facing(target), 1, life, power);
        s.entityData.set(DATA_TARGET, target.getId());
        s.sound(ModSounds.TERRA_SLABS.get(), 1.6f, 1.2f);
        s.sound(SoundEvents.CALCITE_PLACE, 1.6f, .5f);
        return s;
    }

    private void statue() {
        LivingEntity t = target();
        if (state() == 1) {
            if (sinceFlash(0) > BROKEN) {
                discard();
            }
            return;
        }
        if (t == null || !t.isAlive()) {
            setState(1);
            return;
        }
        follow(t, 0);
        if (tickCount == 1) {
            hurt(t, power * .4f);
        }
        if (TerraScene.tooVast(t)) {
            // Too big to be all of stone
            effect(t, MobEffects.MOVEMENT_SLOWDOWN, 40, 2);
            effect(t, MobEffects.WEAKNESS, 40, 1);
            if (tickCount > 60) {
                breakUp();
            }
            return;
        }
        if (tickCount % 4 == 1) {
            effect(t, ModEffects.STONE_HELD, 8, 0);
            effect(t, ModEffects.SILENCE, 8, 0);
        }
        t.setDeltaMovement(0, Math.min(0, t.getDeltaMovement().y), 0);
        if (tickCount >= getLife()) {
            breakUp();
        }
    }

    /** Whether a blow would break it now (the stone has closed on them). */
    public boolean brittle() {
        return getKind() == Kind.STATUE && state() == 0 && tickCount > CLIMBS;
    }

    /** The stone comes off them in pieces. */
    public void breakUp() {
        if (getKind() != Kind.STATUE || state() != 0) {
            return;
        }
        setState(1);
        release();
        LivingEntity t = target();
        Vec3 at = t == null ? position().add(0, 1, 0) : t.getBoundingBox().getCenter();
        SpellUtil.particles(level(), new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()), at.x, at.y, at.z, 50, .4, .6, .4, .15);
        sound(SoundEvents.DEEPSLATE_TILES_BREAK, 2.2f, .7f);
        sound(SoundEvents.CALCITE_BREAK, 1.6f, .6f);
    }

    private void release() {
        LivingEntity t = target();
        if (t != null) {
            t.removeEffect(ModEffects.STONE_HELD);
            t.removeEffect(ModEffects.SILENCE);
        }
    }

    // ---------------------------------------------------------------- Rockslide

    public static LandScene rockslide(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float far, float power) {
        Vec3 f = TerraSpell.facing(caster);
        LandScene s = spawn(level, caster, spell, spellLevel, Kind.SLIDE, Ground.near(level, caster.position().add(f.scale(1.4)), 1, 4), f, far, (int) (far / ROLLS) + 40, power);
        s.sound(ModSounds.TERRA_QUAKE.get(), 2.6f, .85f);
        SpellUtil.cameraShake(level, caster.position(), 26, 20);
        return s;
    }

    /** How big boulder {@code i} is (from its middle), and how long after the first it starts. */
    public float rockSize(int i) {
        return .62f + .5f * chance(i * 3 + 1);
    }

    public float rockLate(int i) {
        return 7 * chance(i * 3 + 2);
    }

    /** The way each of the boulders rolls, a point each block. */
    public List<List<Vec3>> ways() {
        if (ways == null) {
            ways = new ArrayList<>();
            Vec3 f = aim(), side = new Vec3(-f.z, 0, f.x);
            for (int i = 0; i < ROCKS; i++) {
                Vec3 start = Ground.near(level(), position().add(side.scale((i - (ROCKS - 1) * .5) * APART)).add(f.scale(chance(i * 3) - .5)), 2, 4);
                List<Vec3> way = new ArrayList<>();
                way.add(start);
                way.addAll(Ground.path(level(), start, f, Math.round(getSize())));
                ways.add(way);
            }
        }
        return ways;
    }

    /** How far along its way boulder {@code i} is at {@code age} (in blocks; under 0: not yet out). */
    public float rolled(int i, float age) {
        return (age - rockLate(i)) * ROLLS;
    }

    /** The middle of boulder {@code i}, {@code x} blocks along its way. */
    public Vec3 rockAt(int i, float x) {
        List<Vec3> way = ways().get(i);
        int k = Mth.clamp((int) x, 0, way.size() - 1), n = Math.min(way.size() - 1, k + 1);
        float t = Mth.clamp(x - k, 0, 1);
        // Down a step they drop, up one they jump
        double y = Mth.lerp(t, way.get(k).y, way.get(n).y) + Math.abs(way.get(n).y - way.get(k).y) * .5 * Math.sin(t * Math.PI);
        return new Vec3(Mth.lerp(t, way.get(k).x, way.get(n).x), y + rockSize(i) + .10 * Math.abs(Math.sin(x * 1.7 + i)), Mth.lerp(t, way.get(k).z, way.get(n).z));
    }

    /** How long boulder {@code i}'s way is. */
    public int wayLength(int i) {
        return ways().get(i).size() - 1;
    }

    private void slide() {
        for (int i = 0; i < ROCKS; i++) {
            float x = rolled(i, age(0));
            if (x < 0 || x > wayLength(i) + ROLLS) {
                continue;
            }
            Vec3 at = rockAt(i, x);
            if (x > wayLength(i)) {
                // The end of its way: it goes to pieces
                SpellUtil.particles(level(), new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBBLESTONE.defaultBlockState()), at.x, at.y, at.z, 24, .5, .4, .5, .15);
                soundAt(at, SoundEvents.DEEPSLATE_BREAK, 1.8f, .6f);
                continue;
            }
            float r = rockSize(i);
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r + .3), e -> e.isAlive() && !e.isSpectator() && !SpellUtil.isAlly(getLivingOwner(), e))) {
                if (hit.add((long) i << 32 | e.getId())) {
                    e.invulnerableTime = 0;
                    if (hurt(e, power * (.6f + .4f * r))) {
                        thrown(e, aim(), .85, .34);
                        soundAt(at, SoundEvents.DEEPSLATE_PLACE, 1.6f, .5f);
                    }
                }
            }
            if ((tickCount + i) % 6 == 0) {
                rubble(at.subtract(0, r, 0), 6, .3, .08);
                soundAt(at, SoundEvents.DEEPSLATE_STEP, 1.4f, .4f + .2f * r);
            }
        }
        if (tickCount > getLife()) {
            discard();
        }
    }

    // ---------------------------------------------------------------- Rising Pillar

    /** A pillar shoots up at {@code at}, under {@code who} (the caster, or a foe); null: under no one. */
    public static LandScene pillar(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, Vec3 at, @Nullable LivingEntity who, float power) {
        LandScene s = spawn(level, caster, spell, spellLevel, Kind.PILLAR, Ground.near(level, at, 2, 5), TerraSpell.facing(caster), TALL, STANDS + SINKING, power);
        s.entityData.set(DATA_TARGET, who == null ? -1 : who.getId());
        s.sound(ModSounds.TERRA_SLABS.get(), 1.8f, .7f);
        return s;
    }

    private void shoot() {
        LivingEntity caster = getLivingOwner(), who = target();
        rubble(position(), 40, .7, .25);
        sound(SoundEvents.DEEPSLATE_PLACE, 2.4f, .5f);
        if (who == caster && caster != null) {
            // Up they go, and a little on
            Vec3 f = caster.getLookAngle().multiply(1, 0, 1);
            f = f.lengthSqr() < 1.0E-4 ? Vec3.ZERO : f.normalize().scale(.55);
            caster.setDeltaMovement(caster.getDeltaMovement().multiply(.5, 0, .5).add(f.x, 1.08, f.z));
            caster.hurtMarked = true;
            caster.resetFallDistance();
            effect(caster, MobEffects.SLOW_FALLING, 50, 0);
            return;
        }
        for (LivingEntity e : enemies(1.9, position().add(0, .8, 0))) {
            if (hurt(e, power)) {
                thrown(e, Vec3.ZERO, 0, 1.15);
            }
        }
        SpellUtil.cameraShake(level(), position(), 6, 12);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 160 * 160;
    }
}
