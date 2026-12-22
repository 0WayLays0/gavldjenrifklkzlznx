package com.waylays.arcanes.entity.terra;

import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.cosmos.Cosmos;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Earth and Stone at work. Each spell of the school is a kind of this scene: its renderer draws the kind, it does the
 * kind's work as it ticks.
 * <ul>
 * <li>{@link Kind#STRIKE}: a wave running through the ground (Seismic Strike), weaker the further it runs.</li>
 * <li>{@link Kind#BASTION}: plates of granite on the caster's body (Granite Bastion), up to three layers of them.</li>
 * <li>{@link Kind#LANCE}: a lance put together out of slabs, then thrown (Schist Lance); {@link Kind#SHARD}: one of the
 * pieces it can be broken into in flight.</li>
 * <li>{@link Kind#PRISON}: pillars closing on one foe, or round several (Telluric Prison).</li>
 * <li>{@link Kind#DANCE}: eight shards of obsidian round the caster, sent, scattered, or joined in a blade (Obsidian Dance).</li>
 * <li>{@link Kind#STRIDE}: the strength of a colossus (Colossus Stride), rooted while its bearer stands still.</li>
 * <li>{@link Kind#CATHEDRAL}: a nave of giant crystals (Crystal Cathedral); {@link Kind#GROWTH}: one more cluster, grown at
 * the end of a vein.</li>
 * <li>{@link Kind#JUDGMENT}: a hand of rock that rises, then falls (Titan's Judgment).</li>
 * <li>{@link Kind#TREMOR}: a small shock in the ground (a landing).</li>
 * </ul>
 */
public class TerraScene extends SpellEffectEntity {
    public enum Kind { STRIKE, BASTION, LANCE, SHARD, PRISON, DANCE, STRIDE, CATHEDRAL, GROWTH, JUDGMENT, TREMOR }

    /** Seismic Strike: blocks the wave runs each tick, how long its cracks stay, the share of its strength lost at its end. */
    public static final float WAVE_SPEED = 1.15f, WAVE_LOSS = .65f;
    public static final int CRACKS_STAY = 46;
    /** Granite Bastion: its layers at most, the rocks it needs about it for one more, how long it takes to fall apart. */
    public static final int LAYERS = 3, ROCKS_NEEDED = 12, FALL_APART = 14;
    /** Schist Lance: how long it takes to put together, its flight, what it goes through, the pieces it breaks into. */
    public static final int LANCE_FORM = 15, LANCE_FLIGHT = 34, FRAIL_MAX = 6, PIECES = 7;
    public static final float LANCE_SPEED = 2.1f, PIECE_SHARE = .3f;
    /** Telluric Prison: how long its pillars take to rise, then to crumble; the two sizes it has. */
    public static final int PRISON_RISE = 8, PRISON_CRUMBLE = 12;
    public static final float CAGE_R = 1.25f, PEN_R = 4.5f;
    /** Obsidian Dance: its shards, their way out and back; the blade put together, swung, undone. */
    public static final int SHARDS = 8, OUT = 9, BACK = 10, BLADE_FORM = 8, BLADE_SWING = 7, BLADE_BACK = 9;
    public static final float DANCE_REACH = 16, BLADE_REACH = 6.5f;
    /** Colossus Stride: ticks without a step before each degree of anchoring. */
    public static final int ANCHOR_EVERY = 20, ANCHORS = 3;
    /** Crystal Cathedral: when its crystals burst out, how long they take, how long to break; a vein's way to a new cluster. */
    public static final int GROW_AT = 12, GROWING = 9, SHATTER = 16, VEIN = 9;
    public static final float VEIN_REACH = 11;
    /** Titan's Judgment: the hand comes out, is up, hangs, lands, falls apart, is gone. */
    public static final int EMERGE = 14, RISEN = 44, HANG = 53, SLAM = 59, CRUMBLE = 80, HAND_END = 116;
    public static final float HAND_HEIGHT = 13;

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(TerraScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(TerraScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SIZE = SynchedEntityData.defineId(TerraScene.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> DATA_AIM = SynchedEntityData.defineId(TerraScene.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> DATA_CASTER = SynchedEntityData.defineId(TerraScene.class, EntityDataSerializers.INT);
    /** When its state last changed. */
    private static final EntityDataAccessor<Integer> DATA_FLASH = SynchedEntityData.defineId(TerraScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BORN = SynchedEntityData.defineId(TerraScene.class, EntityDataSerializers.INT);
    /** The bastion: its layers. The lance: 0 put together, 1 flying, 2 broken. The dance: 1 a blade. The stride: how anchored. */
    private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(TerraScene.class, EntityDataSerializers.INT);
    /** The dance: whom each shard goes to (T) and since when (S). The prison: whom it holds (Ids). */
    private static final EntityDataAccessor<CompoundTag> DATA_MORE = SynchedEntityData.defineId(TerraScene.class, EntityDataSerializers.COMPOUND_TAG);

    @Nullable
    private AbstractSpell spell;
    private int spellLevel = 1;
    private float power = 1;
    private int strikes;
    private final Set<UUID> hit = new HashSet<>();
    @Nullable
    private List<Vec3> path;
    private int through;
    private boolean alone;
    private int still;
    private float fell;
    private boolean landed = true;
    private Vec3 last = Vec3.ZERO;
    /** The cathedral: where its crystals stand, those grown later among them. */
    private final List<Vec3> crystals = new ArrayList<>();
    /** Client: what the renderer worked out once for this scene (the ground's heights under it, say). */
    @Nullable
    public Object cache;

    public TerraScene(EntityType<? extends TerraScene> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** A scene of {@code kind} at {@code at}, facing {@code aim}, {@code size} big, lasting {@code life} ticks. */
    public static TerraScene spawn(Level level, @Nullable LivingEntity caster, @Nullable AbstractSpell spell, int spellLevel, Kind kind, Vec3 at, Vec3 aim,
                                   float size, int life, float power) {
        TerraScene s = new TerraScene(ModEntities.TERRA_SCENE.get(), level);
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
        if (kind == Kind.BASTION) {
            s.entityData.set(DATA_STATE, 1);
        } else if (kind == Kind.DANCE) {
            CompoundTag more = new CompoundTag();
            int[] none = new int[SHARDS], past = new int[SHARDS];
            Arrays.fill(none, -1);
            Arrays.fill(past, -1000);
            more.putIntArray("T", none);
            more.putIntArray("S", past);
            s.entityData.set(DATA_MORE, more);
        }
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
        builder.define(DATA_MORE, new CompoundTag());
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
        return new Vec3(this.entityData.get(DATA_AIM));
    }

    @Nullable
    public LivingEntity caster() {
        int id = this.entityData.get(DATA_CASTER);
        return id >= 0 && level().getEntity(id) instanceof LivingEntity e ? e : null;
    }

    public int state() {
        return this.entityData.get(DATA_STATE);
    }

    private void setState(int v) {
        this.entityData.set(DATA_STATE, v);
        this.entityData.set(DATA_FLASH, (int) level().getGameTime());
    }

    /** Ticks since it came (the same on every side, whenever it was first seen), with the partial tick. */
    public float age(float partialTicks) {
        return (float) (level().getGameTime() - this.entityData.get(DATA_BORN)) + partialTicks;
    }

    /** Ticks since its state last changed. */
    public float sinceFlash(float partialTicks) {
        return ((int) level().getGameTime() - this.entityData.get(DATA_FLASH)) + partialTicks;
    }

    /** The dance: whom shard {@code i} goes to (-1: no one), and the age it left at. */
    public int shardTarget(int i) {
        int[] t = this.entityData.get(DATA_MORE).getIntArray("T");
        return i < t.length ? t[i] : -1;
    }

    public int shardSince(int i) {
        int[] s = this.entityData.get(DATA_MORE).getIntArray("S");
        return i < s.length ? s[i] : -1000;
    }

    /** The prison: whom it holds. */
    public int[] held() {
        return this.entityData.get(DATA_MORE).getIntArray("Ids");
    }

    public int strikes() {
        return strikes;
    }

    /** It ends {@code ticks} from now at the latest, whatever it had left. */
    private void endIn(int ticks) {
        this.entityData.set(DATA_LIFE, Math.min(getLife(), (int) age(0) + ticks));
    }

    /** Its caster sends it away: it falls apart. */
    public void sentAway() {
        endIn(getKind() == Kind.CATHEDRAL ? SHATTER : FALL_APART);
    }

    /** Server: the scene of {@code kind} {@code caster} has at work within {@code reach} blocks of them, if any (one still going). */
    @Nullable
    public static TerraScene of(LivingEntity caster, Kind kind, double reach) {
        TerraScene found = null;
        for (TerraScene s : caster.level().getEntitiesOfClass(TerraScene.class, caster.getBoundingBox().inflate(reach),
                s -> !s.isRemoved() && s.getKind() == kind && caster.getUUID().equals(s.getOwnerUUID()) && s.age(0) < s.getLife() - 1)) {
            if (found == null || s.age(0) < found.age(0)) {
                found = s;
            }
        }
        return found;
    }

    /** Who is too big to be held for long: bosses. */
    public static boolean tooVast(LivingEntity e) {
        return Cosmos.isBoss(e);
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
        boolean done = spell != null ? DamageSources.applyDamage(e, amount, SpellUtil.damageSource(spell, this, caster))
                : e.hurt(level().damageSources().magic(), amount);
        if (done) {
            strikes++;
        }
        return done;
    }

    /** {@code e} thrown: {@code out} away from {@code from} along the ground, {@code up} into the air. */
    private static void thrown(LivingEntity e, Vec3 from, double out, double up) {
        double k = 1 - Mth.clamp(e.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE), 0, 1);
        if (k <= .01 || tooVast(e)) {
            return;
        }
        Vec3 away = e.position().subtract(from).multiply(1, 0, 1);
        away = away.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 0) : away.normalize();
        e.setDeltaMovement(e.getDeltaMovement().scale(.4).add(away.scale(out * k)).add(0, up * k, 0));
        e.hurtMarked = true;
    }

    private static void effect(LivingEntity e, Holder<MobEffect> effect, int ticks, int amplifier) {
        e.addEffect(new MobEffectInstance(effect, ticks, amplifier, false, false, true));
    }

    /** Bits of the ground there thrown up. */
    private void rubble(Vec3 at, int count, double spread, double speed) {
        BlockState s = level().getBlockState(BlockPos.containing(at.x, at.y - .5, at.z));
        SpellUtil.particles(level(), new BlockParticleOption(ParticleTypes.BLOCK, s.isAir() ? Blocks.STONE.defaultBlockState() : s), at.x, at.y + .2, at.z, count, spread, .2,
                spread, speed);
    }

    private void crumbs(Vec3 at, BlockState s, int count, double spread) {
        SpellUtil.particles(level(), new BlockParticleOption(ParticleTypes.BLOCK, s), at.x, at.y, at.z, count, spread, spread, spread, .1);
    }

    private void tremor(Vec3 at, float r) {
        spawn(level(), getLivingOwner(), spell, spellLevel, Kind.TREMOR, at, new Vec3(0, 0, 1), r, 26, 0);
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
        boolean worn = kind == Kind.BASTION || kind == Kind.STRIDE || kind == Kind.DANCE;
        if (tickCount > getLife() || worn && (caster == null || !caster.isAlive())) {
            discard();
            return;
        }
        switch (kind) {
            case STRIKE -> strike();
            case BASTION -> bastion(caster);
            case LANCE -> lance(caster);
            case SHARD -> shard();
            case PRISON -> prison();
            case DANCE -> dance(caster);
            case STRIDE -> stride(caster);
            case CATHEDRAL -> cathedral();
            case GROWTH -> growth();
            case JUDGMENT -> judgment(caster);
            case TREMOR -> {
            }
        }
    }

    private void clientTick(Kind kind) {
        if (kind == Kind.BASTION || kind == Kind.STRIDE) {
            LivingEntity caster = caster();
            if (caster != null) {
                StoneForms.mark(caster.getId(), kind, getId(), level().getGameTime());
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && !isRemoved()) {
            LivingEntity caster = getLivingOwner();
            switch (getKind()) {
                case BASTION -> {
                    if (caster != null) {
                        caster.removeEffect(ModEffects.GRANITE_BASTION);
                        TerraSpell.closeRecast(ModSpells.GRANITE_BASTION.get(), caster);
                    }
                }
                case STRIDE -> {
                    if (caster != null) {
                        caster.removeEffect(ModEffects.COLOSSUS);
                        caster.removeEffect(ModEffects.ANCHORED);
                        TerraSpell.closeRecast(ModSpells.COLOSSUS_STRIDE.get(), caster);
                    }
                }
                case DANCE -> {
                    if (caster != null) {
                        TerraSpell.closeRecast(ModSpells.OBSIDIAN_DANCE.get(), caster);
                    }
                }
                case LANCE -> {
                    if (caster != null) {
                        TerraSpell.closeRecast(ModSpells.SCHIST_LANCE.get(), caster);
                    }
                }
                case CATHEDRAL -> {
                    if (caster != null) {
                        TerraSpell.closeRecast(ModSpells.CRYSTAL_CATHEDRAL.get(), caster);
                    }
                }
                case PRISON -> {
                    for (int id : held()) {
                        if (level().getEntity(id) instanceof LivingEntity e) {
                            e.removeEffect(ModEffects.STONE_HELD);
                        }
                    }
                }
                default -> {
                }
            }
        }
        super.remove(reason);
    }

    // ---------------------------------------------------------------- Seismic Strike

    /** How strong the wave still is {@code x} blocks on. */
    public float waveLeft(float x) {
        return 1 - WAVE_LOSS * Mth.clamp(x / Math.max(1, getSize()), 0, 1);
    }

    /** How wide the wave is {@code x} blocks on (each side of its middle). */
    public static float waveWide(float x) {
        return 1.1f + .075f * x;
    }

    /** The way the wave runs, a point each block. */
    public List<Vec3> path() {
        if (path == null) {
            path = Ground.path(level(), position(), aim(), Math.round(getSize()));
        }
        return path;
    }

    private void strike() {
        if (tickCount == 1) {
            sound(ModSounds.TERRA_QUAKE.get(), 3, 1);
            SpellUtil.cameraShake(level(), position(), 14, 16);
        }
        List<Vec3> way = path();
        int from = Mth.floor((tickCount - 1) * WAVE_SPEED), to = Math.min(way.size(), Mth.floor(tickCount * WAVE_SPEED));
        for (int k = from; k < to; k++) {
            Vec3 at = way.get(k);
            float left = waveLeft(k), wide = waveWide(k);
            rubble(at, 8, wide * .5, .15);
            if (k % 3 == 0) {
                soundAt(at, SoundEvents.DEEPSLATE_BREAK, 1.6f, .5f + .3f * left);
            }
            for (LivingEntity e : enemies(wide + .6, at.add(0, .6, 0))) {
                if (hit.add(e.getUUID()) && hurt(e, power * left)) {
                    // The ground goes up under them, and they with it
                    thrown(e, at.subtract(aim().scale(1.5)), .35 * left, .35 + .5 * left);
                    effect(e, MobEffects.MOVEMENT_SLOWDOWN, 50, 1);
                }
            }
        }
    }

    // ---------------------------------------------------------------- Granite Bastion

    /** One more layer of granite, drawn from the rocks about; false if there is not enough, or no room for more. */
    public boolean absorb() {
        if (state() >= LAYERS || Ground.rocksNear(level(), position(), 5, ROCKS_NEEDED) < ROCKS_NEEDED) {
            return false;
        }
        setState(state() + 1);
        sound(ModSounds.TERRA_SLABS.get(), 1.6f, 1.1f - .1f * state());
        rubble(position(), 30, 2, .1);
        return true;
    }

    private void bastion(LivingEntity caster) {
        follow(caster, 0);
        if (tickCount == 1) {
            sound(ModSounds.TERRA_SLABS.get(), 1.8f, 1.1f);
            rubble(position(), 24, .8, .1);
        }
        if (tickCount == getLife() - FALL_APART) {
            sound(SoundEvents.DEEPSLATE_TILES_BREAK, 1.6f, .6f);
            crumbs(position().add(0, 1, 0), Blocks.ANDESITE.defaultBlockState(), 40, .4);
            caster.removeEffect(ModEffects.GRANITE_BASTION);
        } else if (tickCount < getLife() - FALL_APART && (tickCount % 10 == 1 || caster.getEffect(ModEffects.GRANITE_BASTION) instanceof MobEffectInstance i && i.getAmplifier() < state() - 1)) {
            effect(caster, ModEffects.GRANITE_BASTION, 25, state() - 1);
        }
    }

    // ---------------------------------------------------------------- Schist Lance

    /** Where the lance hangs as it is put together: over the right shoulder of {@code e}, point first. */
    public static Vec3 shoulder(LivingEntity e, float partialTicks) {
        Vec3 look = e.getViewVector(partialTicks);
        float yaw = Mth.lerp(partialTicks, e.yRotO, e.getYRot()) * Mth.DEG_TO_RAD;
        Vec3 right = new Vec3(-Mth.cos(yaw), 0, -Mth.sin(yaw));
        return e.getEyePosition(partialTicks).add(right.scale(1.1)).add(0, .75, 0).add(look.scale(.7));
    }

    private void lance(@Nullable LivingEntity caster) {
        if (state() == 0) {
            if (caster == null || !caster.isAlive()) {
                discard();
                return;
            }
            Vec3 at = shoulder(caster, 1);
            setPos(at.x, at.y, at.z);
            if (tickCount == 1) {
                soundAt(at, ModSounds.TERRA_SLABS.get(), 1.4f, 1.3f);
                rubble(caster.position(), 20, .8, .1);
            }
            if (tickCount >= LANCE_FORM) {
                loose(caster);
            }
            return;
        }
        if (state() == 1) {
            fly(LANCE_SPEED, .55f, true);
        } else if (sinceFlash(0) > 18) {
            discard();
        }
    }

    /** It leaves, for what its caster looks at. */
    private void loose(LivingEntity caster) {
        Vec3 look = caster.getLookAngle();
        Vec3 way = mark(caster, look).subtract(position());
        this.entityData.set(DATA_AIM, (way.lengthSqr() < 4 || way.normalize().dot(look) < .5 ? look : way.normalize()).toVector3f());
        this.entityData.set(DATA_LIFE, tickCount + LANCE_FLIGHT + 20);
        setState(1);
        sound(SoundEvents.TRIDENT_RIPTIDE_2.value(), 1.6f, .6f);
        sound(SoundEvents.GRAVEL_BREAK, 2, .6f);
    }

    /** Where {@code caster} looks, as far as the lance is concerned: the first foe, or the first wall that is not too frail to stop it. */
    private Vec3 mark(LivingEntity caster, Vec3 look) {
        Vec3 eye = caster.getEyePosition(), from = eye, end = eye.add(look.scale(48));
        for (int n = 0; n <= FRAIL_MAX; n++) {
            BlockHitResult hit = level().clip(new ClipContext(from, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
            if (hit.getType() == HitResult.Type.MISS || n == FRAIL_MAX || !Ground.isFrail(level(), hit.getBlockPos(), level().getBlockState(hit.getBlockPos()))) {
                end = hit.getLocation();
                break;
            }
            // Out on its far side
            from = hit.getLocation();
            for (int k = 0; k < 16 && (k == 0 || BlockPos.containing(from).equals(hit.getBlockPos())); k++) {
                from = from.add(look.scale(.12));
            }
        }
        Vec3 mark = end;
        double near = Double.MAX_VALUE;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(1), e -> e.isAlive() && !e.isSpectator() && !SpellUtil.isAlly(caster, e))) {
            double d = e.getBoundingBox().inflate(.4).clip(eye, end).map(eye::distanceToSqr).orElse(Double.MAX_VALUE);
            if (d < near) {
                near = d;
                mark = e.getBoundingBox().getCenter();
            }
        }
        return mark;
    }

    /** Its caster breaks it: seven pieces, spread, go on the same way. False if it has already landed. */
    public boolean shatter(LivingEntity caster) {
        if (getKind() != Kind.LANCE || state() == 2) {
            return false;
        }
        Vec3 way = state() == 0 ? caster.getLookAngle() : aim();
        Vec3 side = Math.abs(way.y) > .95 ? new Vec3(1, 0, 0) : way.cross(new Vec3(0, 1, 0)).normalize(), up = side.cross(way);
        for (int i = 0; i < PIECES; i++) {
            double a = i * Math.PI * 2 / (PIECES - 1), k = i == PIECES - 1 ? 0 : .13;
            Vec3 d = way.add(side.scale(Math.cos(a) * k)).add(up.scale(Math.sin(a) * k)).normalize();
            spawn(level(), caster, spell, spellLevel, Kind.SHARD, position().add(d.scale(.4)), d, 1, 46, power * PIECE_SHARE);
        }
        sound(SoundEvents.DEEPSLATE_TILES_BREAK, 2, .8f);
        crumbs(position(), Blocks.DEEPSLATE_TILES.defaultBlockState(), 26, .3);
        setState(2);
        return true;
    }

    private void shard() {
        if (state() == 0) {
            fly(LANCE_SPEED * .95f, .25f, false);
        } else if (sinceFlash(0) > 24) {
            discard();
        }
    }

    /** One tick of flight: through what is too frail to stop it, to the first foe or wall. */
    private void fly(float speed, float wide, boolean whole) {
        if (sinceFlash(0) > LANCE_FLIGHT && state() == 1 || !whole && tickCount > LANCE_FLIGHT) {
            discard();
            return;
        }
        Vec3 from = position(), way = aim();
        double left = speed;
        for (int n = 0; n < 12 && left > .01; n++) {
            Vec3 to = from.add(way.scale(left));
            BlockHitResult block = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            boolean wall = block.getType() != HitResult.Type.MISS;
            Vec3 stop = wall ? block.getLocation() : to;
            LivingEntity first = null;
            Entity pillar = null;
            double near = Double.MAX_VALUE;
            for (Entity e : level().getEntities(this, new AABB(from, stop).inflate(wide + .3), e -> e instanceof LivingEntity || e instanceof CrystalPillar)) {
                Vec3 f = from;
                double d = e.getBoundingBox().inflate(e instanceof CrystalPillar ? 0 : wide).clip(from, stop).map(p -> p.distanceToSqr(f))
                        .orElse(e.getBoundingBox().inflate(e instanceof CrystalPillar ? 0 : wide).contains(from) ? 0. : Double.MAX_VALUE);
                if (d < near && (e instanceof CrystalPillar || e instanceof LivingEntity l && l.isAlive() && !l.isSpectator() && !SpellUtil.isAlly(getLivingOwner(), l))) {
                    near = d;
                    first = e instanceof LivingEntity l ? l : null;
                    pillar = first == null ? e : null;
                }
            }
            if (first != null) {
                land(first.getBoundingBox().getCenter(), first, whole);
                return;
            }
            if (pillar != null) {
                land(from.add(way.scale(Math.sqrt(near))), null, whole);
                return;
            }
            if (!wall) {
                setPos(to.x, to.y, to.z);
                return;
            }
            BlockState s = level().getBlockState(block.getBlockPos());
            if (whole && through < FRAIL_MAX && Ground.isFrail(level(), block.getBlockPos(), s)) {
                through++;
                breakThrough(block.getBlockPos(), s);
                left -= from.distanceTo(stop) + .05;
                from = stop.add(way.scale(.05));
                // What it may not break, it goes through all the same: on to the far side of the block
                if (!level().getBlockState(block.getBlockPos()).isAir()) {
                    Vec3 far = from.add(way.scale(1.1));
                    left -= 1.1;
                    from = far;
                }
                setPos(from.x, from.y, from.z);
                continue;
            }
            land(stop, null, whole);
            return;
        }
        setPos(from.x, from.y, from.z);
    }

    private void breakThrough(BlockPos pos, BlockState s) {
        LivingEntity caster = getLivingOwner();
        boolean may = level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING) && (!(caster instanceof Player p) || p.mayBuild() && level().mayInteract(p, pos));
        if (may) {
            level().destroyBlock(pos, false, caster);
        } else {
            Vec3 c = Vec3.atCenterOf(pos);
            crumbs(c, s, 14, .3);
            soundAt(c, s.getSoundType().getBreakSound(), 1, 1);
        }
    }

    /** It lands: on {@code e}, or in a wall. */
    private void land(Vec3 at, @Nullable LivingEntity e, boolean whole) {
        Vec3 way = aim(), back = at.subtract(way.scale(whole ? 1.1 : .5));
        setPos(back.x, back.y, back.z);
        if (e != null) {
            e.invulnerableTime = whole ? e.invulnerableTime : 0;
            if (hurt(e, power) && !tooVast(e)) {
                e.setDeltaMovement(e.getDeltaMovement().add(way.scale(whole ? 1.1 : .35)).add(0, whole ? .25 : .08, 0));
                e.hurtMarked = true;
            }
        }
        crumbs(at, Blocks.DEEPSLATE_TILES.defaultBlockState(), whole ? 40 : 10, .3);
        soundAt(at, SoundEvents.DEEPSLATE_TILES_BREAK, whole ? 2.4f : 1.1f, whole ? .55f : 1);
        if (whole) {
            soundAt(at, SoundEvents.TRIDENT_HIT, 1.6f, .5f);
            SpellUtil.cameraShake(level(), at, 8, 10);
        }
        this.entityData.set(DATA_LIFE, tickCount + 30);
        setState(2);
        if (whole && getLivingOwner() != null) {
            TerraSpell.closeRecast(ModSpells.SCHIST_LANCE.get(), getLivingOwner());
        }
    }

    // ---------------------------------------------------------------- Telluric Prison

    /** Shut in a cage ({@code foe}), or all those within the pen's ring. */
    public void shutIn(List<LivingEntity> foes) {
        CompoundTag more = new CompoundTag();
        more.putIntArray("Ids", foes.stream().map(Entity::getId).toList());
        this.entityData.set(DATA_MORE, more);
    }

    private boolean pen() {
        return getSize() > 2;
    }

    private void prison() {
        boolean pen = pen();
        float r = getSize();
        if (tickCount == 1) {
            sound(ModSounds.TERRA_QUAKE.get(), 2, 1.3f);
        }
        if (tickCount == PRISON_RISE - 2) {
            sound(SoundEvents.DEEPSLATE_PLACE, 3, .5f);
            SpellUtil.cameraShake(level(), position(), 8, 10);
            for (int k = 0; k < 8; k++) {
                double a = k * Math.PI / 4;
                rubble(position().add(Math.cos(a) * r, 0, Math.sin(a) * r), 10, .3, .15);
            }
        }
        boolean over = tickCount >= getLife() - PRISON_CRUMBLE;
        for (int id : held()) {
            if (!(level().getEntity(id) instanceof LivingEntity e) || !e.isAlive()) {
                continue;
            }
            if (tickCount == PRISON_RISE - 1) {
                hurt(e, power * (pen ? .6f : 1));
            }
            if (over) {
                if (tickCount == getLife() - PRISON_CRUMBLE) {
                    e.removeEffect(ModEffects.STONE_HELD);
                    // It comes down on who was in it
                    e.invulnerableTime = 0;
                    hurt(e, power * .4f);
                }
                continue;
            }
            if (tooVast(e)) {
                effect(e, MobEffects.MOVEMENT_SLOWDOWN, 20, 2);
                continue;
            }
            Vec3 off = e.position().subtract(position());
            double flat = off.horizontalDistance(), most = pen ? r - .7 - e.getBbWidth() / 2 : .45;
            if (pen) {
                effect(e, MobEffects.MOVEMENT_SLOWDOWN, 20, 1);
            } else {
                effect(e, ModEffects.STONE_HELD, 8, 0);
            }
            if (flat > most || off.y > 3.5) {
                Vec3 in = flat < 1.0E-3 ? Vec3.ZERO : new Vec3(-off.x / flat, 0, -off.z / flat);
                if (flat > most + 1.2 || off.y > 5) {
                    // Slipped out, by whatever means: back in
                    Vec3 to = position().subtract(in.scale(most * .8));
                    e.teleportTo(to.x, position().y + Mth.clamp(off.y, 0, 1), to.z);
                    e.setDeltaMovement(Vec3.ZERO);
                } else {
                    e.setDeltaMovement(in.scale(.18 + (flat - most) * .5).add(0, off.y > 3.5 ? -.4 : Math.min(0, e.getDeltaMovement().y), 0));
                }
                e.hurtMarked = true;
            }
        }
        if (tickCount == getLife() - PRISON_CRUMBLE) {
            sound(SoundEvents.DEEPSLATE_BREAK, 3, .5f);
            for (int k = 0; k < 8; k++) {
                double a = k * Math.PI / 4;
                crumbs(position().add(Math.cos(a) * r, 1.2, Math.sin(a) * r), Blocks.DEEPSLATE.defaultBlockState(), 10, .4);
            }
        }
    }

    // ---------------------------------------------------------------- Obsidian Dance

    /** Where shard {@code i} hovers round {@code e}'s feet, its age {@code age}: two rings, turning opposite ways. */
    public static Vec3 hover(int i, float age) {
        boolean low = i % 2 == 0;
        float a = i * Mth.TWO_PI / SHARDS + age * (low ? .085f : -.07f), r = low ? 1.55f : 1.95f;
        return new Vec3(Mth.cos(a) * r, (low ? .75f : 1.55f) + .16f * Mth.sin(age * .11f + i * 1.9f), Mth.sin(a) * r);
    }

    private boolean free(int i) {
        return age(0) - shardSince(i) >= OUT + BACK + 1;
    }

    public int freeShards() {
        if (blading()) {
            return 0;
        }
        int n = 0;
        for (int i = 0; i < SHARDS; i++) {
            n += free(i) ? 1 : 0;
        }
        return n;
    }

    private boolean blading() {
        return state() == 1 && sinceFlash(0) <= BLADE_FORM + BLADE_SWING + BLADE_BACK;
    }

    /**
     * What the caster asks of the shards: joined in a great blade that sweeps what is before them ({@code blade}); else three
     * at the foe looked at, each from its own side; else one at each foe about. False if there was nothing to be done.
     */
    public boolean command(LivingEntity caster, boolean blade) {
        if (freeShards() == 0) {
            return false;
        }
        if (blade) {
            setState(1);
            Vec3 f = TerraSpell.facing(caster);
            this.entityData.set(DATA_AIM, f.toVector3f());
            hit.clear();
            sound(ModSounds.TERRA_SHARDS.get(), 1.4f, .7f);
            return true;
        }
        List<LivingEntity> foes = foesFor(caster);
        if (foes.isEmpty()) {
            return false;
        }
        int each = SpellUtil.aimedEnemy(level(), caster, DANCE_REACH) != null ? 3 : 1;
        int[] t = this.entityData.get(DATA_MORE).getIntArray("T").clone(), s = this.entityData.get(DATA_MORE).getIntArray("S").clone();
        int sent = 0, now = (int) age(0);
        for (int i = 0; i < SHARDS && sent < foes.size() * each; i++) {
            if (free(i)) {
                t[i] = foes.get(sent / each).getId();
                s[i] = now + (sent % each) * 3;
                sent++;
            }
        }
        CompoundTag more = new CompoundTag();
        more.putIntArray("T", t);
        more.putIntArray("S", s);
        this.entityData.set(DATA_MORE, more);
        sound(ModSounds.TERRA_SHARDS.get(), 1.1f, 1.15f);
        return sent > 0;
    }

    /** Whom the shards would go to now: the foe {@code caster} looks at, else all those about they can see, the nearest first. */
    public List<LivingEntity> foesFor(LivingEntity caster) {
        LivingEntity aimed = SpellUtil.aimedEnemy(level(), caster, DANCE_REACH);
        if (aimed != null) {
            return List.of(aimed);
        }
        List<LivingEntity> foes = new ArrayList<>(SpellUtil.enemiesAround(level(), caster.position().add(0, 1, 0), DANCE_REACH * .75, caster,
                e -> !e.isSpectator() && caster.hasLineOfSight(e)));
        foes.sort(Comparator.comparingDouble(e -> e.distanceToSqr(caster)));
        return foes;
    }

    /** No one will send them (they came from a scroll, or their caster is no player): they go by themselves. */
    public void onTheirOwn() {
        alone = true;
    }

    private void dance(LivingEntity caster) {
        follow(caster, 0);
        if (tickCount == 1) {
            sound(ModSounds.TERRA_SHARDS.get(), 1.4f, .9f);
            rubble(position(), 20, 1.2, .1);
        }
        if (alone && tickCount % 30 == 20 && tickCount < getLife() - OUT - BACK) {
            command(caster, tickCount % 90 == 80);
        }
        int age = (int) age(0);
        for (int i = 0; i < SHARDS; i++) {
            if (age == shardSince(i) + OUT && level().getEntity(shardTarget(i)) instanceof LivingEntity e && e.isAlive()) {
                // Each is a blow of its own
                e.invulnerableTime = 0;
                if (hurt(e, power * .4f)) {
                    Vec3 at = e.getBoundingBox().getCenter();
                    crumbs(at, Blocks.OBSIDIAN.defaultBlockState(), 8, .2);
                    soundAt(at, SoundEvents.GLASS_BREAK, .8f, .7f);
                }
            }
        }
        if (state() == 1) {
            float t = sinceFlash(0) - BLADE_FORM;
            if (t == 0) {
                // It goes the way they face now
                this.entityData.set(DATA_AIM, TerraSpell.facing(caster).toVector3f());
                sound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, .5f);
                sound(SoundEvents.TRIDENT_THROW.value(), 1.4f, .6f);
            }
            if (t > 0 && t <= BLADE_SWING) {
                Vec3 f = aim();
                for (LivingEntity e : enemies(BLADE_REACH, caster.position().add(0, 1, 0))) {
                    Vec3 to = e.position().subtract(caster.position()).multiply(1, 0, 1);
                    boolean before = to.lengthSqr() < 1 || to.normalize().dot(f) > -.1;
                    if (before && hit.add(e.getUUID())) {
                        e.invulnerableTime = 0;
                        if (hurt(e, power * 1.5f)) {
                            thrown(e, caster.position(), .7, .25);
                            crumbs(e.getBoundingBox().getCenter(), Blocks.OBSIDIAN.defaultBlockState(), 16, .3);
                        }
                    }
                }
            }
            if (!blading()) {
                setState(0);
            }
        }
    }

    // ---------------------------------------------------------------- Colossus Stride

    private void stride(LivingEntity caster) {
        follow(caster, 0);
        if (tickCount == 1) {
            sound(ModSounds.TERRA_SLABS.get(), 1.8f, .8f);
            rubble(position(), 24, .8, .1);
            last = caster.position();
        }
        if (tickCount >= getLife() - FALL_APART) {
            if (tickCount == getLife() - FALL_APART) {
                sound(SoundEvents.DEEPSLATE_TILES_BREAK, 1.4f, .7f);
                crumbs(position().add(0, .8, 0), Blocks.BASALT.defaultBlockState(), 34, .4);
                caster.removeEffect(ModEffects.COLOSSUS);
                caster.removeEffect(ModEffects.ANCHORED);
            }
            return;
        }
        if (tickCount % 10 == 1) {
            effect(caster, ModEffects.COLOSSUS, 25, Math.min(4, spellLevel - 1));
        }
        // Rooted, the longer they stand still
        boolean moved = caster.position().subtract(last).horizontalDistanceSqr() > 9.0E-4 || !caster.onGround();
        last = caster.position();
        still = moved ? 0 : still + 1;
        int anchored = Math.min(ANCHORS, still / ANCHOR_EVERY);
        if (anchored != state()) {
            if (anchored > state()) {
                sound(SoundEvents.DEEPSLATE_PLACE, 1.6f, .7f - .1f * anchored);
                rubble(position(), 10 * anchored, .6, .05);
            } else if (state() > 0) {
                sound(SoundEvents.DEEPSLATE_BREAK, 1.2f, .7f);
            }
            setState(anchored);
        }
        if (anchored > 0) {
            effect(caster, ModEffects.ANCHORED, 6, anchored - 1);
        } else {
            caster.removeEffect(ModEffects.ANCHORED);
        }
        // What they fall on shakes
        if (!caster.onGround()) {
            fell = Math.max(fell, caster.fallDistance);
            landed = false;
        } else if (!landed) {
            landed = true;
            if (fell > .9f && !caster.isInWater()) {
                stomp(caster, fell);
            }
            fell = 0;
        }
    }

    /** They land from {@code height}: the ground shakes round them. */
    public void stomp(LivingEntity caster, float height) {
        float r = 2.6f + Math.min(3, height * .3f);
        tremor(caster.position(), r);
        sound(ModSounds.TERRA_QUAKE.get(), 1.2f + Math.min(1.5f, height * .15f), 1.5f);
        SpellUtil.cameraShake(level(), position(), 6, r + 3);
        for (LivingEntity e : enemies(r, caster.position())) {
            if (hurt(e, power * (.7f + Math.min(1.3f, height * .1f)))) {
                thrown(e, caster.position(), .45, .38);
            }
        }
    }

    // ---------------------------------------------------------------- Crystal Cathedral

    /**
     * One crystal of the cathedral: where it stands (across the nave, along it), its height, how thick it is, the way it leans
     * (across, along), when it comes, its colour (0: turquoise, 1: violet).
     */
    public record Crystal(float x, float z, float tall, float thick, float leanX, float leanZ, float at, float hue) {}

    /** The crystals of a cathedral: two rows of columns, taller towards the choir, a crown of spires behind it, two before its door. */
    public static final List<Crystal> CHURCH = church();

    private static List<Crystal> church() {
        List<Crystal> out = new ArrayList<>();
        for (int row = 0; row < 4; row++) {
            for (int side = -1; side <= 1; side += 2) {
                out.add(new Crystal(side * 3.7f, -4.5f + row * 3, 6.2f + row * .5f, .62f, -side * .06f, 0, GROW_AT + row * 2.2f, row % 2 == 0 ? 0 : .85f));
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            out.add(new Crystal(side * 4.6f, -7.6f, 9.4f, .82f, side * .04f, -.03f, GROW_AT, .3f));
            out.add(new Crystal(side * 2.9f, 7.3f, 9.8f, .85f, side * .07f, .05f, GROW_AT + 9, .9f));
        }
        out.add(new Crystal(0, 8.6f, 14.5f, 1.25f, 0, .05f, GROW_AT + 11, .15f));
        return List.copyOf(out);
    }

    /** Where {@code c} stands on the ground of this cathedral (flat: its height is the ground's own there). */
    public Vec3 stands(Crystal c) {
        Vec3 f = aim(), right = new Vec3(-f.z, 0, f.x);
        return position().add(right.scale(c.x * getSize())).add(f.scale(c.z * getSize()));
    }

    private void cathedral() {
        if (tickCount == 1) {
            sound(ModSounds.TERRA_QUAKE.get(), 2.4f, .8f);
        }
        for (Crystal c : CHURCH) {
            if (tickCount == Math.round(c.at)) {
                Vec3 at = Ground.near(level(), stands(c), 4, 6);
                crystals.add(at);
                burstOut(at, c.thick * getSize(), c.tall * getSize(), 1);
            }
        }
        if (tickCount == GROW_AT) {
            sound(ModSounds.TERRA_CRYSTAL.get(), 4, 1);
            SpellUtil.cameraShake(level(), position(), 22, 20);
        }
        if (tickCount % 10 == 0 && tickCount > GROW_AT && tickCount < getLife() - SHATTER) {
            // In the nave, its foes' steps are heavy
            for (LivingEntity e : enemies(5 * getSize(), position())) {
                effect(e, MobEffects.MOVEMENT_SLOWDOWN, 25, 0);
            }
        }
        if (tickCount == getLife() - SHATTER) {
            sound(SoundEvents.GLASS_BREAK, 4, .5f);
            sound(SoundEvents.AMETHYST_CLUSTER_BREAK, 4, .6f);
            for (Vec3 at : crystals) {
                crumbs(at.add(0, 2, 0), Blocks.AMETHYST_BLOCK.defaultBlockState(), 12, .8);
            }
        }
    }

    /** A crystal comes out of the ground: who stands there is hurt and pushed aside, and it is solid from then on. */
    private void burstOut(Vec3 at, float thick, float tall, float share) {
        rubble(at, 24, thick, .2);
        soundAt(at, SoundEvents.AMETHYST_BLOCK_PLACE, 2, .5f + .3f * random.nextFloat());
        float r = thick + .25f;
        for (LivingEntity e : enemies(r + 1, at.add(0, .8, 0))) {
            if (hit.add(e.getUUID()) && hurt(e, power * share)) {
                thrown(e, at, .55, .55);
            }
        }
        // No one is caught inside it
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r, 0, r).expandTowards(0, tall * .7, 0), LivingEntity::isAlive)) {
            Vec3 out = e.position().subtract(at).multiply(1, 0, 1);
            out = out.lengthSqr() < 1.0E-3 ? aim().scale(-1) : out.normalize();
            Vec3 to = at.add(out.scale(r + e.getBbWidth() / 2 + .05));
            Vec3 foot = Ground.near(level(), new Vec3(to.x, e.getY(), to.z), 1, 2);
            if (level().noCollision(e, e.getBoundingBox().move(foot.subtract(e.position())))) {
                e.teleportTo(foot.x, foot.y, foot.z);
            }
        }
        LivingEntity caster = getLivingOwner();
        if (caster != null) {
            CrystalPillar.raise(level(), caster, at, r * 1.75f, tall * .72f, Math.max(20, getLife() - SHATTER - tickCount));
        }
    }

    /** The nearest crystal of this cathedral to {@code at} a vein can run from, if one is near enough. */
    @Nullable
    public Vec3 rootFor(Vec3 at) {
        Vec3 best = null;
        for (Vec3 c : crystals) {
            if (c.distanceTo(at) <= VEIN_REACH && (best == null || c.distanceToSqr(at) < best.distanceToSqr(at))) {
                best = c;
            }
        }
        return best;
    }

    /** A vein runs from the nearest crystal to {@code at}, and new crystals grow there; null if none is near enough. */
    @Nullable
    public TerraScene grow(LivingEntity caster, Vec3 at) {
        Vec3 from = rootFor(at);
        if (from == null || age(0) > getLife() - SHATTER - 20) {
            return null;
        }
        // Not in a crystal that is already there
        Vec3 away = at.subtract(from).multiply(1, 0, 1);
        if (away.length() < 2.4) {
            away = away.lengthSqr() < .01 ? aim() : away.normalize();
            at = Ground.near(level(), from.add(away.scale(2.4)), 3, 4);
        }
        TerraScene s = spawn(level(), caster, spell, spellLevel, Kind.GROWTH, at, from.subtract(at), (float) from.distanceTo(at), getLife() - (int) age(0), power);
        crystals.add(at);
        soundAt(from, SoundEvents.AMETHYST_BLOCK_RESONATE, 2.5f, .8f);
        return s;
    }

    private void growth() {
        if (tickCount == VEIN) {
            soundAt(position(), ModSounds.TERRA_CRYSTAL.get(), 2, 1.35f);
            SpellUtil.cameraShake(level(), position(), 8, 10);
            for (LivingEntity e : enemies(2.8, position().add(0, .6, 0))) {
                if (hit.add(e.getUUID()) && hurt(e, power * .8f)) {
                    thrown(e, position(), .5, .5);
                }
            }
            burstOut(position(), .8f, 4.6f, .8f);
        }
        if (tickCount == getLife() - SHATTER) {
            crumbs(position().add(0, 1.5, 0), Blocks.AMETHYST_BLOCK.defaultBlockState(), 16, .8);
        }
    }

    // ---------------------------------------------------------------- Titan's Judgment

    /** How far the blow of a hand this big reaches. */
    public static float slamRadius(float size) {
        return 7.5f * size;
    }

    private void judgment(@Nullable LivingEntity caster) {
        float r = slamRadius(getSize());
        if (tickCount == 1) {
            sound(ModSounds.TERRA_TITAN.get(), 5, 1);
            SpellUtil.cameraShake(level(), position(), EMERGE + 6, r + 10);
        }
        if (tickCount < RISEN && tickCount % 4 == 0) {
            double a = random.nextDouble() * Math.PI * 2, d = Math.sqrt(random.nextDouble()) * r;
            Vec3 at = Ground.near(level(), position().add(Math.cos(a) * d, 0, Math.sin(a) * d), 3, 4);
            rubble(at, 14, .6, .2);
            soundAt(at, SoundEvents.DEEPSLATE_BREAK, 1.6f, .5f);
        }
        if (tickCount == EMERGE) {
            SpellUtil.cameraShake(level(), position(), 18, r + 14);
            rubble(position(), 80, 2.4, .3);
            for (LivingEntity e : enemies(3.2 * getSize(), position())) {
                // It comes up through whoever stands there
                if (hurt(e, power * .25f)) {
                    thrown(e, position(), .5, .5);
                }
            }
        }
        if (tickCount < SLAM && tickCount % 10 == 0) {
            for (LivingEntity e : enemies(r, position())) {
                effect(e, MobEffects.MOVEMENT_SLOWDOWN, 15, 1);
            }
        }
        if (tickCount == SLAM) {
            sound(ModSounds.TERRA_IMPACT.get(), 6, 1);
            SpellUtil.cameraShake(level(), position(), 30, r + 24);
            for (LivingEntity e : enemies(r * 1.8, position())) {
                double d = Math.sqrt(e.distanceToSqr(position()));
                float near = (float) Mth.clamp(1.15 - d / r * .55, .25, 1);
                e.invulnerableTime = 0;
                if (hurt(e, power * near)) {
                    thrown(e, position(), .5 + .7 * near, .45 + .65 * near);
                }
            }
            for (int k = 0; k < 14; k++) {
                double a = k * Math.PI / 7;
                rubble(Ground.near(level(), position().add(Math.cos(a) * r * .8, 0, Math.sin(a) * r * .8), 3, 4), 16, 1, .3);
            }
            if (caster != null) {
                effect(caster, ModEffects.TELLURIC_FATIGUE, TerraSpell.FATIGUE, 0);
            }
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 160 * 160;
    }
}
