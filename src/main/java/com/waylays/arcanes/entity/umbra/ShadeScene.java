package com.waylays.arcanes.entity.umbra;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.umbra.UmbraSpell;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Shadows at work: one's own, that one goes down into; another's, that one gets hold of.
 * <ul>
 * <li>{@link Kind#POOL}: the caster no more than a spill of black on the ground (Shadow Pool): nothing touches them, they run
 * over the land, up walls, through the least gap, and leave themselves smeared behind them, where feet sink. It harms no one.</li>
 * <li>{@link Kind#WAKE}: a shadow that will not let its caster die (Undying): killed, they go down into it, and get up again.</li>
 * <li>{@link Kind#HARROW}: a foe taken by the throat and dragged over the ground and up walls (Harrow), thrown at the sky, met
 * there, and driven into the earth.</li>
 * <li>{@link Kind#POSSESS}: the caster gone into a foe's shadow (Possession): the foe's body walks as they walk, and strikes whom they strike.</li>
 * </ul>
 */
public class ShadeScene extends SpellEffectEntity {
    public enum Kind { POOL, WAKE, HARROW, POSSESS }

    /** Shadow Pool: how long to melt, to rise again; how long what they leave behind stays, how wide it is; how far rising throws people off; how much faster than on foot. */
    public static final int MELTS = 6, RISES = 9, TRAIL = 110;
    public static final float SMEAR = 1.0f, RISEN = 4.2f, RUNS = .55f;
    /** In place of a victim: the pool of one who should be dead. */
    private static final int UNDYING = -2;
    /** Harrow: how fast they are dragged; how high they are thrown, for how long; how long coming down takes, how long the ground shows it; what each is worth. */
    public static final float DRAGS = 1.1f, SKYWARD = 17, SCRAPE = .22f, WALLED = .9f, DRIVEN = 3, DRIVEN_R = 5.5f;
    public static final int TOSS = 14, DOWN = 6, BROKEN = 80;
    /** Possession: how long to go in; how long the last of it is to be seen; what coming out does; how long between two blows. */
    public static final int GOES_IN = 9, AGAIN = 8, OUT = 14;
    public static final float OUT_OF = 1.6f, THEIR_BLOW = .6f;

    /** What is left on the ground where it went, for the renderer: where, which way it lies, since when; its rim, worked out once. */
    public static final class Smear {
        public final Vec3 at, up;
        /** How much higher than what one stands on it is to be drawn (snow). */
        public final double over;
        public final long born;
        public final int seed;
        @Nullable
        public Object shape;

        Smear(Vec3 at, Vec3 up, double over, long born, int seed) {
            this.at = at;
            this.up = up;
            this.over = over;
            this.born = born;
            this.seed = seed;
        }
    }

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(ShadeScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(ShadeScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_CASTER = SynchedEntityData.defineId(ShadeScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_VICTIM = SynchedEntityData.defineId(ShadeScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BORN = SynchedEntityData.defineId(ShadeScene.class, EntityDataSerializers.INT);
    /** When its state last changed. */
    private static final EntityDataAccessor<Integer> DATA_FLASH = SynchedEntityData.defineId(ShadeScene.class, EntityDataSerializers.INT);
    /** The pool: 1 rising out of it, 2 only what it left. Harrow: 1 thrown, 2 coming down, 3 down. Possession: 1 within, 2 come out. */
    private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(ShadeScene.class, EntityDataSerializers.INT);
    /** Where the caster was; Harrow: then the ground they are driven into; Possession: then where they came out. */
    private static final EntityDataAccessor<Vector3f> DATA_FROM = SynchedEntityData.defineId(ShadeScene.class, EntityDataSerializers.VECTOR3);
    /** Harrow: how high it goes. Possession: where the foe was. */
    private static final EntityDataAccessor<Vector3f> DATA_TO = SynchedEntityData.defineId(ShadeScene.class, EntityDataSerializers.VECTOR3);
    /** When, and where, its victim was last dashed against something. */
    private static final EntityDataAccessor<Integer> DATA_DASHED = SynchedEntityData.defineId(ShadeScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> DATA_DASHED_AT = SynchedEntityData.defineId(ShadeScene.class, EntityDataSerializers.VECTOR3);

    private static final ResourceLocation RUN = ArcanesOublies.id("shadow_pool"), WITHIN = ArcanesOublies.id("possession");

    @Nullable
    private AbstractSpell spell;
    private int spellLevel = 1;
    private float power = 1;
    /** It has let its victim go. */
    private boolean lettingGo;
    /** Server: where it has been, and when. */
    private final List<Vec3> path = new ArrayList<>();
    private final List<Integer> pathAt = new ArrayList<>();
    /** Server: when each was last struck by the way. */
    private final Map<Integer, Integer> brushed = new HashMap<>();
    private int struckLast = -100;
    /** Client: what it left behind it. */
    public final List<Smear> trail = new ArrayList<>();
    @Nullable
    private Vec3 smeared;
    /** Client: which way the shape in the spill lies (its yaw), how fast it runs (0 to 1), and a tick ago; when a click last struck; what the renderer keeps. */
    public float heading = Float.NaN, headingO, flow, flowO;
    public long swung = -100;
    @Nullable
    public Object cache;
    /** Client, Harrow: how flat on their back the one dragged is (0: against a wall), and was a tick ago. */
    public float lying = 1, lyingO = 1;

    public ShadeScene(EntityType<? extends ShadeScene> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    private static ShadeScene spawn(Level level, LivingEntity caster, @Nullable LivingEntity victim, @Nullable AbstractSpell spell, int spellLevel, Kind kind, Vec3 at, Vec3 from, Vec3 to, int life, float power) {
        ShadeScene s = new ShadeScene(ModEntities.SHADE_SCENE.get(), level);
        s.setOwner(caster);
        s.spell = spell;
        s.spellLevel = spellLevel;
        s.power = power;
        s.entityData.set(DATA_KIND, kind.ordinal());
        s.entityData.set(DATA_LIFE, life);
        s.entityData.set(DATA_CASTER, caster.getId());
        s.entityData.set(DATA_VICTIM, victim == null ? -1 : victim.getId());
        s.entityData.set(DATA_BORN, (int) level.getGameTime());
        s.entityData.set(DATA_FROM, from.toVector3f());
        s.entityData.set(DATA_TO, to.toVector3f());
        s.moveTo(at.x, at.y, at.z, 0, 0);
        level.addFreshEntity(s);
        return s;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, 0);
        builder.define(DATA_LIFE, 40);
        builder.define(DATA_CASTER, -1);
        builder.define(DATA_VICTIM, -1);
        builder.define(DATA_BORN, 0);
        builder.define(DATA_FLASH, -1000);
        builder.define(DATA_STATE, 0);
        builder.define(DATA_FROM, new Vector3f());
        builder.define(DATA_TO, new Vector3f());
        builder.define(DATA_DASHED, -1000);
        builder.define(DATA_DASHED_AT, new Vector3f());
    }

    // ---------------------------------------------------------------- what the renderer, the spells and the tests read

    public Kind getKind() {
        Kind[] all = Kind.values();
        return all[Mth.clamp(entityData.get(DATA_KIND), 0, all.length - 1)];
    }

    public int getLife() {
        return entityData.get(DATA_LIFE);
    }

    @Nullable
    private LivingEntity living(int id) {
        return id >= 0 && level().getEntity(id) instanceof LivingEntity e ? e : null;
    }

    @Nullable
    public LivingEntity caster() {
        return living(entityData.get(DATA_CASTER));
    }

    @Nullable
    public LivingEntity victim() {
        return living(entityData.get(DATA_VICTIM));
    }

    public int state() {
        return entityData.get(DATA_STATE);
    }

    private void setState(int v) {
        entityData.set(DATA_STATE, v);
        entityData.set(DATA_FLASH, (int) level().getGameTime());
    }

    public Vec3 from() {
        return new Vec3(entityData.get(DATA_FROM));
    }

    public Vec3 to() {
        return new Vec3(entityData.get(DATA_TO));
    }

    /** Ticks since it came (the same on every side, whenever it was first seen), with the partial tick. */
    public float age(float partialTicks) {
        return (float) (level().getGameTime() - entityData.get(DATA_BORN)) + partialTicks;
    }

    public float sinceFlash(float partialTicks) {
        return ((int) level().getGameTime() - entityData.get(DATA_FLASH)) + partialTicks;
    }

    public float sinceDashed(float partialTicks) {
        return ((int) level().getGameTime() - entityData.get(DATA_DASHED)) + partialTicks;
    }

    public Vec3 dashedAt() {
        return new Vec3(entityData.get(DATA_DASHED_AT));
    }

    /** Whether it still has hold of anyone (else, only what it left is still to be seen). */
    public boolean active() {
        return switch (getKind()) {
            case POOL -> state() < 2;
            case HARROW -> state() < 3;
            case POSSESS -> state() < 2;
            case WAKE -> true;
        };
    }

    /** How high the snow lies at {@code feet}: one's feet sink in it, what lies on the ground would be under it. */
    public static double snow(Level level, Vec3 feet) {
        net.minecraft.core.BlockPos at = net.minecraft.core.BlockPos.containing(feet.x, feet.y + .01, feet.z);
        BlockState there = level.getBlockState(at);
        return there.is(net.minecraft.world.level.block.Blocks.SNOW) ? Math.max(0, at.getY() + there.getValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS) * .125 - feet.y) : 0;
    }

    /** Whether it is the pool of one who should be dead: it gives them strength as they rise. */
    public boolean undying() {
        return getKind() == Kind.POOL && entityData.get(DATA_VICTIM) == UNDYING;
    }

    /** Whether {@code e} may be a shadow just now, spilt or within someone: told by what is put on their pace, at no cost, on either side. */
    public static boolean shadow(LivingEntity e) {
        AttributeInstance pace = e.getAttribute(Attributes.MOVEMENT_SPEED);
        return pace != null && (pace.hasModifier(RUN) || pace.hasModifier(WITHIN));
    }

    /** How far down into the ground the caster of a pool is (0: standing, 1: gone). */
    public float sunk(float partialTicks) {
        return state() == 0 ? Mth.clamp(age(partialTicks) / MELTS, 0, 1) : state() == 1 ? 1 - Mth.clamp(sinceFlash(partialTicks) / RISES, 0, 1) : 0;
    }

    /** Whether the caster is not to be seen, nor touched. */
    public boolean hides(float partialTicks) {
        return getKind() == Kind.POOL && state() == 0 && age(partialTicks) >= MELTS || getKind() == Kind.POSSESS;
    }

    /** Harrow: thrown at the sky and coming down, nothing reaches its caster. */
    public boolean guarded() {
        return getKind() == Kind.HARROW && (state() == 1 || state() == 2);
    }

    /** The scene of {@code kind} {@code caster} has at work, if any (either side). */
    @Nullable
    public static ShadeScene of(LivingEntity caster, Kind kind) {
        for (ShadeScene s : caster.level().getEntitiesOfClass(ShadeScene.class, caster.getBoundingBox().inflate(24),
                s -> !s.isRemoved() && s.active() && s.getKind() == kind && s.entityData.get(DATA_CASTER) == caster.getId())) {
            return s;
        }
        return null;
    }

    /** The scene that holds {@code e}, if any (either side). */
    @Nullable
    public static ShadeScene holding(LivingEntity e) {
        return e.getVehicle() instanceof ShadeScene s && s.keeps(e) ? s : null;
    }

    // ---------------------------------------------------------------- whom it holds

    /** Whether {@code rider} is held by it, and cannot step off. */
    public boolean keeps(Entity rider) {
        return !isRemoved() && !lettingGo && active() && rider.getId() == entityData.get(DATA_VICTIM);
    }

    private void take(LivingEntity victim) {
        if (victim.isPassenger()) {
            victim.stopRiding();
        }
        victim.startRiding(this, true);
    }

    private void letGo() {
        lettingGo = true;
        LivingEntity victim = victim();
        if (victim != null && victim.getVehicle() == this) {
            Vec3 at = position();
            victim.stopRiding();
            victim.teleportTo(at.x, at.y + .05, at.z);
            victim.resetFallDistance();
        }
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        move.accept(passenger, getX(), getY(), getZ());
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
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
        e.invulnerableTime = 0;
        return spell != null ? DamageSources.applyDamage(e, amount, SpellUtil.damageSource(spell, this, caster)) : e.hurt(level().damageSources().magic(), amount);
    }

    private static void effect(LivingEntity e, Holder<MobEffect> effect, int ticks, int amplifier) {
        e.addEffect(new MobEffectInstance(effect, ticks, amplifier, false, false, true));
    }

    private static void drive(LivingEntity e, Vec3 way, double out, double up) {
        if (UmbraScene.tooVast(e)) {
            return;
        }
        Vec3 flat = way.multiply(1, 0, 1);
        flat = flat.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : flat.normalize();
        e.setDeltaMovement(e.getDeltaMovement().scale(.3).add(flat.scale(out)).add(0, up, 0));
        e.hurtMarked = true;
    }

    private void burst(Vec3 at, float size) {
        UmbraScene.spawn(level(), getLivingOwner(), null, spellLevel, UmbraScene.Kind.BURST, at, new Vec3(0, 1, 0), size, 18, 0);
    }

    /** What the ground at {@code at} is made of, flying about. */
    private void rubble(Vec3 at, int n, double wide, double speed) {
        BlockState ground = level().getBlockState(net.minecraft.core.BlockPos.containing(at.x, at.y - .2, at.z));
        if (!ground.isAir()) {
            SpellUtil.particles(level(), new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y + .15, at.z, n, wide, .1, wide, speed);
        }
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

    /** Whether {@code e} was not struck by the way in the last {@code ticks}; from now on they have been. */
    private boolean fresh(LivingEntity e, int ticks) {
        Integer last = brushed.get(e.getId());
        if (last != null && tickCount - last < ticks) {
            return false;
        }
        brushed.put(e.getId(), tickCount);
        return true;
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
        if (active() && (caster == null || !caster.isAlive() || caster.level() != level())) {
            discard();
            return;
        }
        switch (kind) {
            case POOL -> pool(caster);
            case WAKE -> wake(caster);
            case HARROW -> harrow(caster);
            case POSSESS -> possess(caster);
        }
    }

    /** Whatever ends it, everyone is themselves again, and the cast that was to follow closed. */
    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && !isRemoved()) {
            letGo();
            LivingEntity caster = getLivingOwner();
            if (caster != null && active()) {
                over(caster);
            }
        }
        super.remove(reason);
    }

    private void over(LivingEntity caster) {
        switch (getKind()) {
            case POOL -> {
                modify(caster, Attributes.MOVEMENT_SPEED, RUN, 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
                modify(caster, Attributes.SNEAKING_SPEED, RUN, 0, AttributeModifier.Operation.ADD_VALUE);
                modify(caster, Attributes.STEP_HEIGHT, RUN, 0, AttributeModifier.Operation.ADD_VALUE);
                UmbraSpell.closeRecast(ModSpells.SHADOW_POOL.get(), caster);
            }
            case HARROW -> UmbraSpell.closeRecast(ModSpells.HARROW.get(), caster);
            case POSSESS -> {
                modify(caster, Attributes.MOVEMENT_SPEED, WITHIN, 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
                UmbraSpell.closeRecast(ModSpells.POSSESSION.get(), caster);
            }
            default -> {
            }
        }
    }

    // ---------------------------------------------------------------- Shadow Pool

    public static ShadeScene pool(Level level, LivingEntity caster, @Nullable AbstractSpell spell, int spellLevel, int life, boolean undying) {
        ShadeScene s = spawn(level, caster, null, spell, spellLevel, Kind.POOL, caster.position(), caster.position(), caster.position(), life, 0);
        if (undying) {
            s.entityData.set(DATA_VICTIM, UNDYING);
        }
        if (caster.isPassenger()) {
            caster.stopRiding();
        }
        if (caster instanceof Player player && player.getAbilities().flying) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
        modify(caster, Attributes.MOVEMENT_SPEED, RUN, RUNS, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        // Laid flat, the game would have them crawl
        modify(caster, Attributes.SNEAKING_SPEED, RUN, .7, AttributeModifier.Operation.ADD_VALUE);
        modify(caster, Attributes.STEP_HEIGHT, RUN, 1, AttributeModifier.Operation.ADD_VALUE);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, caster.getBoundingBox().inflate(32), m -> m.getTarget() == caster)) {
            mob.setTarget(null);
        }
        s.sound(ModSounds.VOID_SHIFT.get(), 1.8f, .7f);
        return s;
    }

    private void pool(@Nullable LivingEntity caster) {
        if (state() < 2) {
            follow(caster, 0);
            caster.resetFallDistance();
        }
        if (state() == 0) {
            Vec3 at = caster.position();
            if (path.isEmpty() || path.getLast().distanceToSqr(at) > .45 * .45) {
                path.add(at);
                pathAt.add(tickCount);
            }
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(.7, .4, .7), e -> e.isAlive() && !e.isSpectator() && !SpellUtil.isAlly(caster, e))) {
                // Gone under them, however tall they are: something takes them by the ankles, and does no more
                if (fresh(e, 16)) {
                    effect(e, MobEffects.MOVEMENT_SLOWDOWN, 40, 4);
                    soundAt(e.position(), ModSounds.VOID_CUT.get(), .9f, 1.4f);
                }
            }
            if (tickCount % 24 == 8) {
                sound(ModSounds.VOID_TENDRILS.get(), .7f, 1.5f);
            }
            if (tickCount >= getLife()) {
                rise(caster);
            }
        } else if (state() == 1 && sinceFlash(0) >= RISES) {
            over(caster);
            setState(2);
        }
        // What they left behind: feet sink in it
        while (!path.isEmpty() && tickCount - pathAt.getFirst() > TRAIL) {
            path.removeFirst();
            pathAt.removeFirst();
        }
        if (tickCount % 5 == 0 && !path.isEmpty()) {
            AABB all = new AABB(path.getFirst(), path.getFirst());
            for (Vec3 p : path) {
                all = all.minmax(new AABB(p, p));
            }
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, all.inflate(2), e -> e.isAlive() && !e.isSpectator() && !SpellUtil.isAlly(caster, e))) {
                for (Vec3 p : path) {
                    if (Math.abs(p.y - e.getY()) < .9 && p.subtract(e.position()).horizontalDistanceSqr() < SMEAR * SMEAR) {
                        effect(e, MobEffects.MOVEMENT_SLOWDOWN, 14, 3);
                        break;
                    }
                }
            }
        }
        if (state() == 2 && path.isEmpty()) {
            discard();
        }
    }

    /** Up out of the black, and all those there thrown off, unharmed. */
    public void rise(LivingEntity caster) {
        if (getKind() != Kind.POOL || state() != 0) {
            return;
        }
        setState(1);
        Vec3 at = caster.position();
        for (LivingEntity e : enemies(RISEN, at)) {
            drive(e, e.position().subtract(at), .55, .5);
        }
        burst(at.add(0, .8, 0), undying() ? 2.3f : 1.5f);
        sound(ModSounds.VOID_INCARNATE.get(), 1.6f, 1.3f);
        SpellUtil.cameraShake(level(), at, 8, 14);
        if (undying()) {
            dash(at);
            effect(caster, MobEffects.DAMAGE_BOOST, 300, 3);
            effect(caster, MobEffects.MOVEMENT_SPEED, 300, 1);
            effect(caster, MobEffects.DAMAGE_RESISTANCE, 300, 1);
            effect(caster, MobEffects.REGENERATION, 120, 3);
        }
    }

    // ---------------------------------------------------------------- Undying

    public static ShadeScene wake(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, int life) {
        ShadeScene old = of(caster, Kind.WAKE);
        if (old != null) {
            old.discard();
        }
        ShadeScene s = spawn(level, caster, null, spell, spellLevel, Kind.WAKE, caster.position(), caster.position(), caster.position(), life, 0);
        s.sound(ModSounds.VOID_HUSH.get(), 1.4f, .7f);
        return s;
    }

    private void wake(LivingEntity caster) {
        follow(caster, 0);
        if (tickCount >= getLife()) {
            discard();
        }
    }

    /** {@code caster} would be dead: they go down into their shadow instead. */
    public ShadeScene refuse(LivingEntity caster) {
        discard();
        caster.setHealth(caster.getMaxHealth() * .6f);
        caster.clearFire();
        for (MobEffectInstance on : List.copyOf(caster.getActiveEffects())) {
            if (on.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                caster.removeEffect(on.getEffect());
            }
        }
        soundAt(caster.position(), ModSounds.VOID_HUSH.get(), 3, .8f);
        return pool(level(), caster, spell, spellLevel, 70, true);
    }

    // ---------------------------------------------------------------- Harrow

    /** {@code caster} is on {@code victim}, wherever they were, and has them by the throat. */
    public static ShadeScene harrow(Level level, LivingEntity caster, LivingEntity victim, AbstractSpell spell, int spellLevel, int life, float power) {
        Vec3 from = caster.position(), way = victim.position().subtract(from).multiply(1, 0, 1);
        way = way.lengthSqr() < .01 ? caster.getLookAngle().multiply(1, 0, 1) : way;
        way = way.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : way.normalize();
        Vec3 to = victim.position().subtract(way.scale(1.15 + victim.getBbWidth() * .3)).add(0, .3, 0);
        if (!level.noCollision(caster, caster.getDimensions(caster.getPose()).makeBoundingBox(to).deflate(.01))) {
            to = victim.position();
        }
        ShadeScene s = spawn(level, caster, victim, spell, spellLevel, Kind.HARROW, victim.position(), from, victim.position(), life, power);
        if (caster.isPassenger()) {
            caster.stopRiding();
        }
        caster.teleportTo(to.x, to.y, to.z);
        caster.resetFallDistance();
        s.take(victim);
        s.hurt(victim, power * .8f);
        s.soundAt(from, ModSounds.VOID_SHIFT.get(), 1.6f, 1);
        s.sound(ModSounds.VOID_ERASE.get(), 1.8f, 1.2f);
        SpellUtil.cameraShake(level, to, 8, 14);
        return s;
    }

    private static Vec3 flat(LivingEntity caster) {
        return Vec3.directionFromRotation(0, caster.getYRot());
    }

    /** How far {@code e} is above what is under them ({@code most}: at least that far). */
    private double above(LivingEntity e, double most) {
        Vec3 at = e.position().add(0, .2, 0);
        BlockHitResult hit = level().clip(new ClipContext(at, at.subtract(0, most + .2, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, e));
        return hit.getType() == HitResult.Type.MISS ? most : e.getY() - hit.getLocation().y;
    }

    /** Whether a wall is right before {@code caster}. */
    private boolean walled(LivingEntity caster) {
        Vec3 at = caster.position().add(0, caster.getBbHeight() * .4, 0);
        return level().clip(new ClipContext(at, at.add(flat(caster).scale(1.1)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster)).getType() != HitResult.Type.MISS;
    }

    /** How its caster flies, dragging: where they look, skimming the ground, or up what is before them. */
    private Vec3 flight(LivingEntity caster) {
        float pitch = Mth.clamp(caster.getXRot(), -55, 25);
        Vec3 way = flat(caster);
        if (walled(caster)) {
            return way.scale(.25).add(0, .62, 0);
        }
        if (pitch < -16) {
            Vec3 up = Vec3.directionFromRotation(pitch, caster.getYRot());
            return up.scale(DRAGS);
        }
        double h = above(caster, 5);
        return way.scale(DRAGS).add(0, Mth.clamp((.45 - h) * .45, -.75, .6), 0);
    }

    /** Where the one it drags is: before its caster and under their hand, on the ground if there is any. */
    private Vec3 dragged(LivingEntity caster) {
        Vec3 way = flat(caster), mid = caster.position().add(0, caster.getBbHeight() * .5, 0);
        BlockHitResult wall = level().clip(new ClipContext(mid, mid.add(way.scale(1.5)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        double far = wall.getType() == HitResult.Type.MISS ? 1.2 : Math.max(.1, wall.getLocation().distanceTo(mid) - .35);
        Vec3 at = caster.position().add(way.scale(far));
        BlockHitResult ground = level().clip(new ClipContext(at.add(0, 1, 0), at.subtract(0, 1.4, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        return ground.getType() == HitResult.Type.MISS || ground.isInside() ? at.subtract(0, .35, 0) : ground.getLocation();
    }

    /** Thrown, then coming down: where they are. */
    public Vec3 tossed(float partialTicks) {
        float since = sinceFlash(partialTicks), t = state() == 1 ? 1 - (float) Math.pow(1 - Mth.clamp(since / TOSS, 0, 1), 2.2) : 1 - (float) Math.pow(Mth.clamp(since / DOWN, 0, 1), 1.6);
        return from().lerp(to(), t);
    }

    private void harrow(LivingEntity caster) {
        LivingEntity victim = victim();
        if (state() == 3) {
            if (sinceFlash(0) > BROKEN) {
                discard();
            }
            return;
        }
        if (victim == null || !victim.isAlive() || victim.getVehicle() != this) {
            discard();
            return;
        }
        caster.resetFallDistance();
        victim.resetFallDistance();
        switch (state()) {
            case 0 -> {
                if (!(caster instanceof Player)) {
                    caster.setDeltaMovement(flight(caster));
                    caster.hurtMarked = true;
                }
                Vec3 at = dragged(caster), went = at.subtract(position());
                setPos(at.x, at.y, at.z);
                if (went.length() > .3) {
                    rubble(at, 9, .35, .12);
                    if (tickCount % 4 == 0) {
                        hurt(victim, power * SCRAPE);
                        soundAt(at, level().getBlockState(net.minecraft.core.BlockPos.containing(at.x, at.y - .2, at.z)).getSoundType().getBreakSound(), 1.3f, .55f);
                    }
                    for (LivingEntity e : enemies(2.2, at.add(0, .8, 0))) {
                        if (e != victim && fresh(e, 12)) {
                            hurt(e, power * .6f);
                            drive(e, went, 1.1, .45);
                        }
                    }
                }
                if (walled(caster) && tickCount - struckLast > 12) {
                    struckLast = tickCount;
                    Vec3 on = at.add(flat(caster).scale(.35)).add(0, .9, 0);
                    dash(on);
                    hurt(victim, power * WALLED);
                    burst(on, 1.5f);
                    SpellUtil.cameraShake(level(), on, 8, 16);
                }
                if (tickCount >= getLife()) {
                    toss(caster);
                }
            }
            case 1 -> {
                Vec3 at = tossed(0);
                setPos(at.x, at.y, at.z);
                caster.setDeltaMovement(Vec3.ZERO);
                if (sinceFlash(0) >= TOSS) {
                    Vec3 over = to().add(0, victim.getBbHeight() + .15, 0);
                    caster.teleportTo(over.x, over.y, over.z);
                    soundAt(over, ModSounds.VOID_SHIFT.get(), 2.2f, 1.2f);
                    setState(2);
                }
            }
            default -> {
                Vec3 at = tossed(0);
                setPos(at.x, at.y, at.z);
                Vec3 on = at.add(0, victim.getBbHeight() + .1, 0);
                if (!(caster instanceof Player)) {
                    caster.setPos(on.x, on.y, on.z);
                }
                if (sinceFlash(0) >= DOWN) {
                    impact(caster, victim);
                }
            }
        }
    }

    private void dash(Vec3 at) {
        entityData.set(DATA_DASHED, (int) level().getGameTime());
        entityData.set(DATA_DASHED_AT, at.toVector3f());
        soundAt(at, ModSounds.VOID_ERASE.get(), 2, .9f);
    }

    /** Thrown at the sky. */
    public void toss(LivingEntity caster) {
        LivingEntity victim = victim();
        if (getKind() != Kind.HARROW || state() != 0 || victim == null) {
            return;
        }
        Vec3 at = position(), top = at.add(0, victim.getBbHeight() + .2, 0);
        // They come down where there is ground
        BlockHitResult ground = level().clip(new ClipContext(at.add(0, .5, 0), at.subtract(0, 40, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, victim));
        BlockHitResult roof = level().clip(new ClipContext(top, top.add(0, SKYWARD, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, victim));
        double high = roof.getType() == HitResult.Type.MISS ? SKYWARD : Math.max(.5, roof.getLocation().y - top.y - 2.2);
        entityData.set(DATA_FROM, (ground.getType() == HitResult.Type.MISS ? at : ground.getLocation()).toVector3f());
        entityData.set(DATA_TO, at.add(0, high, 0).toVector3f());
        setState(1);
        UmbraSpell.closeRecast(ModSpells.HARROW.get(), caster);
        rubble(at, 40, .7, .3);
        sound(ModSounds.VOID_MONOLITH.get(), 1.6f, 1.5f);
        SpellUtil.cameraShake(level(), at, 6, 16);
    }

    private void impact(LivingEntity caster, LivingEntity victim) {
        Vec3 at = from();
        setPos(at.x, at.y, at.z);
        lettingGo = true;
        victim.stopRiding();
        victim.teleportTo(at.x, at.y + .05, at.z);
        Vec3 stand = at.subtract(flat(caster).scale(1.2)).add(0, .1, 0);
        boolean room = level().noCollision(caster, caster.getDimensions(caster.getPose()).makeBoundingBox(stand).deflate(.01));
        caster.teleportTo(room ? stand.x : at.x, room ? stand.y : at.y + .1, room ? stand.z : at.z);
        caster.setDeltaMovement(Vec3.ZERO);
        caster.hurtMarked = true;
        caster.resetFallDistance();
        setState(3);
        hurt(victim, power * DRIVEN);
        effect(victim, ModEffects.STUNNED, 40, 0);
        for (LivingEntity e : enemies(DRIVEN_R, at)) {
            if (e != victim) {
                hurt(e, power * DRIVEN * .5f);
                drive(e, e.position().subtract(at), .9, .7);
            }
        }
        rubble(at, 160, 2.2, .45);
        // (what is great there is the ground itself: see its renderer)
        burst(at.add(0, .8, 0), 1.7f);
        sound(ModSounds.VOID_MONOLITH.get(), 3.2f, .9f);
        SpellUtil.cameraShake(level(), at, 16, 34);
    }

    // ---------------------------------------------------------------- Possession

    public static ShadeScene possess(Level level, LivingEntity caster, LivingEntity victim, AbstractSpell spell, int spellLevel, int life, float power) {
        ShadeScene s = spawn(level, caster, victim, spell, spellLevel, Kind.POSSESS, caster.position(), caster.position(), victim.position(), life, power);
        if (caster.isPassenger()) {
            caster.stopRiding();
        }
        for (Mob mob : level.getEntitiesOfClass(Mob.class, caster.getBoundingBox().inflate(32), m -> m.getTarget() == caster)) {
            mob.setTarget(null);
        }
        effect(victim, ModEffects.STUNNED, GOES_IN, 0);
        // (Hardly anything: they go at their own pace; but it tells all who ask that they are within someone)
        modify(caster, Attributes.MOVEMENT_SPEED, WITHIN, .02, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        s.sound(ModSounds.VOID_NOWHERE.get(), 1.6f, 1.2f);
        return s;
    }

    private void possess(LivingEntity caster) {
        if (state() == 2) {
            if (sinceFlash(0) >= OUT) {
                discard();
            }
            return;
        }
        LivingEntity victim = victim();
        if (victim == null || !victim.isAlive() || state() == 1 && victim.getVehicle() != this) {
            burst(caster.position().add(0, .9, 0), 1.6f);
            discard();
            return;
        }
        caster.resetFallDistance();
        if (state() == 0) {
            if (age(0) < GOES_IN) {
                return;
            }
            Vec3 at = victim.position();
            victim.removeEffect(ModEffects.STUNNED);
            caster.teleportTo(at.x, at.y, at.z);
            setPos(at.x, at.y, at.z);
            take(victim);
            setState(1);
            sound(ModSounds.VOID_DOUBLE.get(), 1.8f, .6f);
            return;
        }
        follow(caster, 0);
        victim.resetFallDistance();
        as(victim, caster);
        if (victim instanceof Mob mob) {
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
        if (sinceFlash(0) >= getLife()) {
            leave(caster);
        }
    }

    /** {@code victim} turned to who has them. */
    private static void faces(LivingEntity victim, LivingEntity caster) {
        float yaw = caster.getYRot() + 180;
        victim.yRotO = victim.yHeadRotO = victim.yBodyRotO = caster.yRotO + 180;
        victim.setYRot(yaw);
        victim.setYHeadRot(yaw);
        victim.setYBodyRot(yaw);
    }

    /** {@code body} turned as {@code mind} is. */
    private static void as(LivingEntity body, LivingEntity mind) {
        body.setYRot(mind.getYRot());
        body.setXRot(mind.getXRot());
        body.setYHeadRot(mind.getYHeadRot());
        body.setYBodyRot(mind.yBodyRot);
    }

    /** The caster strikes: with the body they are in, and by its hand. */
    public void strike(LivingEntity caster) {
        LivingEntity victim = victim();
        if (getKind() != Kind.POSSESS || state() != 1 || victim == null || tickCount - struckLast < AGAIN) {
            return;
        }
        struckLast = tickCount;
        victim.swing(InteractionHand.MAIN_HAND, true);
        Vec3 eye = caster.getEyePosition(), look = caster.getLookAngle();
        level().getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(4.5),
                        e -> e != caster && e != victim && e.isAlive() && !e.isSpectator() && !SpellUtil.isAlly(caster, e)
                                && e.getBoundingBox().inflate(.45).clip(eye, eye.add(look.scale(4.6))).isPresent() && caster.hasLineOfSight(e))
                .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(caster))).ifPresent(e -> {
                    double own = victim.getAttribute(Attributes.ATTACK_DAMAGE) == null ? 2 : victim.getAttributeValue(Attributes.ATTACK_DAMAGE);
                    // Theirs, to all who see it, and to whoever is struck
                    DamageSource by = victim instanceof Player p ? level().damageSources().playerAttack(p) : level().damageSources().mobAttack(victim);
                    e.invulnerableTime = 0;
                    if (e.hurt(by, (float) own * 1.5f + power * THEIR_BLOW)) {
                        drive(e, look, .55, .3);
                        soundAt(e.position(), ModSounds.VOID_CUT.get(), 1, 1.2f);
                    }
                });
    }

    /** Out of them, through the back. */
    public void leave(LivingEntity caster) {
        LivingEntity victim = victim();
        if (getKind() != Kind.POSSESS || isRemoved() || state() == 2) {
            return;
        }
        if (state() == 1 && victim != null) {
            Vec3 at = caster.position(), look = flat(caster), back = at.subtract(look.scale(1.5));
            letGo();
            if (level().noCollision(caster, caster.getDimensions(caster.getPose()).makeBoundingBox(back).deflate(.01))) {
                caster.teleportTo(back.x, back.y, back.z);
            }
            hurt(victim, power * OUT_OF);
            effect(victim, ModEffects.STUNNED, 40, 0);
            drive(victim, look, .7, .25);
            burst(at.add(0, 1, 0), 2.3f);
            soundAt(at, ModSounds.VOID_ERASE.get(), 2, 1);
            over(caster);
            entityData.set(DATA_FROM, caster.position().toVector3f());
            setState(2);
            return;
        }
        discard();
    }

    // ---------------------------------------------------------------- the client's own share

    private void clientTick(Kind kind) {
        long now = level().getGameTime();
        trail.removeIf(s -> now - s.born > TRAIL + 20);
        LivingEntity caster = caster(), victim = victim();
        if (caster == null || !active()) {
            return;
        }
        ShadeForms.mark(this, now);
        boolean mine = caster instanceof Player p && p.isLocalPlayer();
        switch (kind) {
            case POOL -> {
                if (state() == 0 && age(0) > 2) {
                    smear(caster.position(), .42);
                }
                heads(caster.position().subtract(caster.xo, caster.yo, caster.zo), caster.yBodyRot);
            }
            case HARROW -> {
                // Worked out here as on the server: what is sent each tick comes late, and they would trail behind the hand that has them
                Vec3 at = state() == 0 ? dragged(caster) : tossed(0);
                if (mine) {
                    if (state() == 0) {
                        caster.setDeltaMovement(flight(caster));
                    } else if (state() == 1) {
                        caster.setDeltaMovement(Vec3.ZERO);
                    } else if (victim != null) {
                        caster.setDeltaMovement(tossed(1).add(0, victim.getBbHeight() + .1, 0).subtract(caster.position()));
                    }
                }
                xo = xOld = getX();
                yo = yOld = getY();
                zo = zOld = getZ();
                setPos(at.x, at.y, at.z);
                if (state() == 0) {
                    smear(at, .5);
                }
                lyingO = lying;
                lying = Mth.lerp(.4f, lying, state() == 0 && walled(caster) ? 0 : 1);
            }
            case POSSESS -> {
                if (state() == 0) {
                    float t = Mth.clamp(age(0) / GOES_IN, 0, 1);
                    smear(from().lerp(to(), t), .42);
                    heads(to().subtract(from()).scale(1.0 / GOES_IN), caster.yBodyRot);
                    if (mine) {
                        // They go there with it, their eyes on the ground
                        caster.setDeltaMovement(from().lerp(to(), Mth.clamp(age(1) / GOES_IN, 0, 1)).subtract(caster.position()));
                    }
                }
            }
            default -> {
            }
        }
    }

    /** Which way the shape in the spill lies: where it goes, turning to it; and how fast. */
    private void heads(Vec3 went, float yaw) {
        if (Float.isNaN(heading)) {
            heading = yaw;
        }
        headingO = heading;
        flowO = flow;
        double fast = went.horizontalDistance();
        if (fast > .02) {
            heading = Mth.rotLerp(.4f, heading, (float) (Mth.atan2(went.z, went.x) * Mth.RAD_TO_DEG) - 90);
        }
        flow = Mth.lerp(.3f, flow, (float) Math.min(1, fast * 3.4));
    }

    private static void put(Entity e, Entity where) {
        e.setPos(where.getX(), where.getY(), where.getZ());
        e.xo = e.xOld = where.xo;
        e.yo = e.yOld = where.yo;
        e.zo = e.zOld = where.zo;
    }

    /**
     * Client, once everyone has moved: whoever it has is where it has them, this very instant, and a body gone into does to the
     * least step as the one within it does. They are not carried here, but for the one who plays: what draws bodies would have
     * them sit (Epic Fight does).
     */
    public void pin() {
        LivingEntity caster = caster(), victim = victim();
        Kind kind = getKind();
        if (caster == null || victim == null || !active() || kind == Kind.POSSESS && state() != 1) {
            return;
        }
        boolean theirs = victim instanceof Player p && p.isLocalPlayer();
        if (kind == Kind.POSSESS) {
            put(this, caster);
        }
        if (!theirs) {
            if (victim.getVehicle() == this) {
                victim.stopRiding();
            }
            put(victim, this);
        }
        if (kind == Kind.HARROW) {
            faces(victim, caster);
            return;
        }
        victim.yRotO = caster.yRotO;
        victim.xRotO = caster.xRotO;
        victim.yHeadRotO = caster.yHeadRotO;
        victim.yBodyRotO = caster.yBodyRotO;
        as(victim, caster);
        victim.walkAnimation.speedOld = caster.walkAnimation.speedOld;
        victim.walkAnimation.speed = caster.walkAnimation.speed;
        victim.walkAnimation.position = caster.walkAnimation.position;
        victim.setOnGround(caster.onGround());
        victim.setDeltaMovement(caster.getDeltaMovement());
    }

    /** From where it was to {@code to}, black left on whatever is there, a blot every {@code every} blocks. */
    private void smear(Vec3 to, double every) {
        if (smeared == null || smeared.distanceToSqr(to) > 12 * 12) {
            smeared = to;
            blot(to);
            return;
        }
        double far = smeared.distanceTo(to);
        int n = (int) (far / every);
        if (n == 0) {
            return;
        }
        Vec3 step = to.subtract(smeared).normalize().scale(every);
        for (int i = 0; i < n; i++) {
            smeared = smeared.add(step);
            // Not all on one line
            double off = (random.nextDouble() - .5) * .34;
            blot(smeared.add(step.z / every * off, 0, -step.x / every * off));
        }
    }

    private void blot(Vec3 p) {
        long now = level().getGameTime();
        int seed = getId() * 31 + (int) (now * 7) + trail.size();
        BlockHitResult ground = level().clip(new ClipContext(p.add(0, .5, 0), p.subtract(0, .8, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this));
        if (ground.getType() != HitResult.Type.MISS && !ground.isInside()) {
            trail.add(new Smear(ground.getLocation(), new Vec3(0, 1, 0), snow(level(), ground.getLocation()), now, seed));
        }
        // Up a wall
        for (int i = 0; i < 4; i++) {
            Vec3 way = new Vec3(i == 0 ? 1 : i == 1 ? -1 : 0, 0, i == 2 ? 1 : i == 3 ? -1 : 0), mid = p.add(0, .25, 0);
            BlockHitResult wall = level().clip(new ClipContext(mid, mid.add(way.scale(.55)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (wall.getType() != HitResult.Type.MISS && !wall.isInside() && (ground.getType() == HitResult.Type.MISS || smeared != null && caster() instanceof LivingEntity e && Math.abs(e.getY() - e.yo) > .15)) {
                trail.add(new Smear(wall.getLocation(), way.scale(-1), 0, now, seed + 1 + i));
            }
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128 * 128;
    }
}
