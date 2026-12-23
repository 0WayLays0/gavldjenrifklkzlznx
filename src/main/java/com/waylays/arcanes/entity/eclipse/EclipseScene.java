package com.waylays.arcanes.entity.eclipse;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.spells.steam.SteamSpell;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The Eclipse Frame on its bearer: called piece by piece ({@link EclipseTimes}), worn, dismissed. It has the last word on what
 * it does for them (their armour, their footing); what it looks like is drawn on their body, on each client
 * (client/render/eclipse).
 */
public class EclipseScene extends SpellEffectEntity {
    /** How far the blow of its waking throws back whoever stands by. */
    public static final double WAKES = 5;

    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(EclipseScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BORN = SynchedEntityData.defineId(EclipseScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BEARER = SynchedEntityData.defineId(EclipseScene.class, EntityDataSerializers.INT);
    /** When it was dismissed (0: it is not). */
    private static final EntityDataAccessor<Integer> DATA_ENDING = SynchedEntityData.defineId(EclipseScene.class, EntityDataSerializers.INT);
    /** Since when the helmet is folded away; less than 0: since when no longer; 0: it never was. */
    private static final EntityDataAccessor<Integer> DATA_OPEN = SynchedEntityData.defineId(EclipseScene.class, EntityDataSerializers.INT);
    /** Since when it flies, since when it is driven (as the helmet: less than 0, since when no longer). */
    private static final EntityDataAccessor<Integer> DATA_FLYING = SynchedEntityData.defineId(EclipseScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BOOST = SynchedEntityData.defineId(EclipseScene.class, EntityDataSerializers.INT);
    /** What the sun still holds, how hot it is, how whole its plates are (0 to 100); 1: too hot to be driven, 2: spent, till it has filled a little. */
    private static final EntityDataAccessor<Float> DATA_ENERGY = SynchedEntityData.defineId(EclipseScene.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_HEAT = SynchedEntityData.defineId(EclipseScene.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_PLATES = SynchedEntityData.defineId(EclipseScene.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_TROUBLE = SynchedEntityData.defineId(EclipseScene.class, EntityDataSerializers.INT);
    /** Who wears one, on each side: a game played alone has both in one place, and the same player under the same number in each. */
    private static final Map<LivingEntity, EclipseScene> HERE = Collections.synchronizedMap(new WeakHashMap<>()), SEEN = Collections.synchronizedMap(new WeakHashMap<>());

    /** Client: how far its bearer had walked at their last step; how fast they fly ahead (0 to 1), and did the tick before. */
    private float walked, fast, fastO;
    /** Client: where it has flown, the last place first. */
    public final java.util.ArrayDeque<Vec3> trail = new java.util.ArrayDeque<>();
    /** Server: the same three as above, to the last crumb; when its plates were last struck. */
    private float energy = 100, heat, plates = 100;
    private int struckAt = -1000;

    public EclipseScene(EntityType<? extends EclipseScene> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static EclipseScene wear(Level level, LivingEntity bearer, int life) {
        EclipseScene s = new EclipseScene(ModEntities.ECLIPSE_SCENE.get(), level);
        s.setOwner(bearer);
        s.entityData.set(DATA_LIFE, life);
        s.entityData.set(DATA_BORN, (int) level.getGameTime());
        s.entityData.set(DATA_BEARER, bearer.getId());
        s.moveTo(bearer.getX(), bearer.getY(), bearer.getZ(), 0, 0);
        level.addFreshEntity(s);
        HERE.put(bearer, s);
        return s;
    }

    /** The one {@code e} wears (being put on, worn, or coming off), if any. On either side. */
    @Nullable
    public static EclipseScene worn(LivingEntity e) {
        EclipseScene s = (e.level().isClientSide ? SEEN : HERE).get(e);
        return s == null || s.isRemoved() || s.level() != e.level() || s.entityData.get(DATA_BEARER) != e.getId() ? null : s;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_LIFE, 40);
        builder.define(DATA_BORN, 0);
        builder.define(DATA_BEARER, -1);
        builder.define(DATA_ENDING, 0);
        builder.define(DATA_OPEN, 0);
        builder.define(DATA_FLYING, 0);
        builder.define(DATA_BOOST, 0);
        builder.define(DATA_ENERGY, 100f);
        builder.define(DATA_HEAT, 0f);
        builder.define(DATA_PLATES, 100f);
        builder.define(DATA_TROUBLE, 0);
    }

    // ---------------------------------------------------------------- what is read of it

    private float since(int when, float partialTicks) {
        return (int) level().getGameTime() - when + partialTicks;
    }

    /** Ticks since it was called, the same on every side. */
    public float age(float partialTicks) {
        return since(this.entityData.get(DATA_BORN), partialTicks);
    }

    /** Ticks since it was dismissed; less than 0: it is not. */
    public float sinceEnding(float partialTicks) {
        int at = this.entityData.get(DATA_ENDING);
        return at == 0 ? -1 : Math.max(0, since(at, partialTicks));
    }

    public boolean ending() {
        return this.entityData.get(DATA_ENDING) != 0;
    }

    /** All its pieces are on. */
    public boolean whole() {
        return !ending() && age(0) >= EclipseTimes.WHOLE;
    }

    /** How far its helmet is folded away (0 to 1). */
    public float open(float partialTicks) {
        return turned(DATA_OPEN, partialTicks, 14);
    }

    private float turned(EntityDataAccessor<Integer> when, float partialTicks, float ticks) {
        int at = this.entityData.get(when);
        float k = at == 0 ? 1 : Mth.clamp(since(Math.abs(at), partialTicks) / ticks, 0, 1);
        return at > 0 ? k : 1 - k;
    }

    private void turn(EntityDataAccessor<Integer> when, boolean on) {
        if (this.entityData.get(when) > 0 != on) {
            int now = Math.max(1, (int) level().getGameTime());
            this.entityData.set(when, on ? now : -now);
        }
    }

    public boolean flying() {
        return this.entityData.get(DATA_FLYING) > 0 && whole();
    }

    /** How far it has taken off (0 to 1). */
    public float flying(float partialTicks) {
        return ending() ? 0 : turned(DATA_FLYING, partialTicks, 9);
    }

    /** Ticks since it last set its bearer down; a great many if it never has, or flies. */
    public float sinceLanding(float partialTicks) {
        int at = this.entityData.get(DATA_FLYING);
        return at < 0 && !ending() ? since(-at, partialTicks) : 10000;
    }

    public boolean boosting() {
        return this.entityData.get(DATA_BOOST) > 0 && flying();
    }

    /** Client: how fast it goes ahead, against as fast as it can. */
    public float fast(float partialTicks) {
        return Mth.lerp(partialTicks, fastO, fast);
    }

    public float energy() {
        return this.entityData.get(DATA_ENERGY);
    }

    public float heat() {
        return this.entityData.get(DATA_HEAT);
    }

    public float plates() {
        return this.entityData.get(DATA_PLATES);
    }

    /** Too hot to be driven, till it has cooled. */
    public boolean hot() {
        return (this.entityData.get(DATA_TROUBLE) & 1) != 0;
    }

    /** It has nothing left to fly with, till it has filled a little. */
    public boolean spent() {
        return (this.entityData.get(DATA_TROUBLE) & 2) != 0;
    }

    private void trouble(int which, boolean on) {
        int now = this.entityData.get(DATA_TROUBLE);
        this.entityData.set(DATA_TROUBLE, on ? now | which : now & ~which);
    }

    @Nullable
    public LivingEntity bearer() {
        return level().getEntity(this.entityData.get(DATA_BEARER)) instanceof LivingEntity e ? e : null;
    }

    // ---------------------------------------------------------------- what is asked of it

    /** Whole at once, without its pieces coming one by one (the photographs of the tests). */
    public void hasten() {
        this.entityData.set(DATA_BORN, (int) level().getGameTime() - EclipseTimes.WHOLE + 1);
    }

    /** Its pieces let go, the other way round. */
    public void dismiss() {
        if (!ending()) {
            this.entityData.set(DATA_ENDING, Math.max(1, (int) level().getGameTime()));
            sound(ModSounds.ECLIPSE_DOFF.get(), 1, 1);
            LivingEntity bearer = getLivingOwner();
            if (bearer != null) {
                strengthen(bearer, false);
                hold(bearer, false);
            }
        }
    }

    /** Off the ground, or no more. */
    public void fly(boolean on) {
        LivingEntity bearer = getLivingOwner();
        if (bearer == null || on == flying() || on && (!whole() || spent())) {
            return;
        }
        turn(DATA_FLYING, on);
        turn(DATA_BOOST, false);
        sound(on ? ModSounds.ECLIPSE_TAKEOFF.get() : ModSounds.ECLIPSE_LAND.get(), on ? 1 : .7f, 1);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.CLOUD, bearer.getX(), bearer.getY() + .1, bearer.getZ(), on ? 26 : 12, .35, .05, .35, .14);
        }
    }

    /** Driven as fast as it goes, or no more. */
    public void boost(boolean on) {
        if (on ? flying() && !hot() && !boosting() : boosting()) {
            turn(DATA_BOOST, on);
            if (on) {
                sound(ModSounds.ECLIPSE_BOOST.get(), 1, 1);
            }
        }
    }

    /** Its plates take a part of a blow, as long as they hold: what is left of it for their bearer. */
    public float struck(float amount) {
        float taken = amount * .3f * plates / 100;
        plates = Math.max(0, plates - amount * 1.4f);
        struckAt = tickCount;
        return amount - taken;
    }

    /** The helmet folds away, or shuts again. */
    public void visor() {
        if (whole()) {
            int now = Math.max(1, (int) level().getGameTime());
            boolean open = this.entityData.get(DATA_OPEN) <= 0;
            this.entityData.set(DATA_OPEN, open ? now : -now);
            sound(open ? ModSounds.ECLIPSE_VISOR.get() : ModSounds.ECLIPSE_SEAL.get(), .8f, 1);
        }
    }

    // ---------------------------------------------------------------- each tick

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            LivingEntity bearer = bearer();
            if (bearer != null) {
                SEEN.put(bearer, this);
                steps(bearer);
                fastO = fast;
                double ahead = flying() ? new Vec3(bearer.getX() - bearer.xo, bearer.getY() - bearer.yo, bearer.getZ() - bearer.zo).dot(bearer.getLookAngle()) : 0;
                fast += (Mth.clamp((float) (ahead / EclipseFlight.DRIVEN), 0, 1) - fast) * .22f;
                if (flying()) {
                    trail.addFirst(bearer.position());
                }
                if (!trail.isEmpty() && (!flying() || trail.size() > 20)) {
                    trail.removeLast();
                }
            }
            return;
        }
        LivingEntity bearer = getLivingOwner();
        int age = (int) age(0);
        if (bearer == null || !bearer.isAlive() || bearer.level() != level() || ending() && sinceEnding(0) >= EclipseTimes.OFF) {
            discard();
            return;
        }
        HERE.put(bearer, this);
        moveTo(bearer.getX(), bearer.getY(), bearer.getZ(), 0, 0);
        if (ending()) {
            return;
        }
        if (age >= this.entityData.get(DATA_LIFE)) {
            dismiss();
            return;
        }
        if (age <= EclipseTimes.WHOLE) {
            putOn(bearer, age);
        } else {
            run(bearer);
        }
    }

    /** What it holds, burns and mends, each tick. */
    private void run(LivingEntity bearer) {
        boolean flies = flying(), driven = boosting();
        if (flies) {
            bearer.resetFallDistance();
            if (bearer instanceof ServerPlayer player) {
                // The game's own watch against those who fly without leave
                player.connection.aboveGroundTickCount = 0;
            } else {
                bearer.setDeltaMovement(EclipseFlight.velocity(bearer, bearer.getDeltaMovement(), 0, 0, false, false, driven));
            }
            if (bearer.onGround() && since(this.entityData.get(DATA_FLYING), 0) > 12) {
                fly(false);
            }
        }
        energy = Mth.clamp(energy + (driven ? -.24f : flies ? -.05f : .16f), 0, 100);
        heat = Mth.clamp(heat + (driven ? .62f : flies ? -.3f : -.5f), 0, 100);
        if (tickCount - struckAt > 120) {
            plates = Math.min(100, plates + .06f);
        }
        if (heat >= 100 && !hot()) {
            trouble(1, true);
            boost(false);
            sound(ModSounds.ECLIPSE_VISOR.get(), 1, .6f);
            spark(bearer, .7, 16);
        } else if (hot() && heat < 45) {
            trouble(1, false);
        }
        if (energy <= 0 && flies) {
            trouble(2, true);
            fly(false);
        } else if (spent() && energy > 15) {
            trouble(2, false);
        }
        // Told in halves: what no one could see is not worth telling
        this.entityData.set(DATA_ENERGY, Math.round(energy * 2) / 2f);
        this.entityData.set(DATA_HEAT, Math.round(heat * 2) / 2f);
        this.entityData.set(DATA_PLATES, Math.round(plates * 2) / 2f);
    }

    private void putOn(LivingEntity bearer, int age) {
        if (age <= 1) {
            hold(bearer, true);
            sound(ModSounds.ECLIPSE_WAKE.get(), 1, 1);
        }
        for (int at : EclipseTimes.LOCKS) {
            if (age == at) {
                sound(ModSounds.ECLIPSE_LOCK.get(), .7f, .85f + .003f * at + random.nextFloat() * .12f);
                spark(bearer, at < 36 ? .25 : at < 50 ? .55 : at < 62 ? .6 : .9, 5);
            }
        }
        if (age == EclipseTimes.SHUT) {
            sound(ModSounds.ECLIPSE_SEAL.get(), 1, 1);
        }
        if (age == EclipseTimes.WHOLE) {
            hold(bearer, false);
            strengthen(bearer, true);
            sound(ModSounds.ECLIPSE_ONLINE.get(), 1.2f, 1);
            spark(bearer, .6, 40);
            // The blow of its waking: it hurts no one, but they do not stay near
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, bearer.getBoundingBox().inflate(WAKES), e -> e != bearer && e.isAlive() && !e.isAlliedTo(bearer))) {
                Vec3 away = e.position().subtract(bearer.position());
                double far = away.horizontalDistance();
                if (far < WAKES) {
                    e.knockback(1.3 * (1 - far / WAKES) + .3, -away.x, -away.z);
                    e.hurtMarked = true;
                }
            }
        }
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY() + 1, getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    private void spark(LivingEntity bearer, double high, int n) {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, bearer.getX(), bearer.getY() + bearer.getBbHeight() * high, bearer.getZ(), n, .3, .2, .3, .25);
        }
    }

    /** Client: the weight of it, at each step. */
    private void steps(LivingEntity bearer) {
        if (whole() && bearer.onGround() && bearer.walkDist - walked > 1.15f) {
            walked = bearer.walkDist;
            level().playLocalSound(bearer.getX(), bearer.getY(), bearer.getZ(), ModSounds.ECLIPSE_STEP.get(), SoundSource.PLAYERS, .28f, .9f + random.nextFloat() * .2f, false);
        } else if (walked > bearer.walkDist) {
            walked = bearer.walkDist;
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && !isRemoved()) {
            LivingEntity bearer = getLivingOwner();
            if (bearer != null) {
                strengthen(bearer, false);
                hold(bearer, false);
                SteamSpell.closeRecast("eclipse_frame", bearer);
            }
        }
        super.remove(reason);
    }

    // ---------------------------------------------------------------- what it does for its bearer

    /** Rooted where they stand while the pieces come. */
    private static void hold(LivingEntity bearer, boolean on) {
        modify(bearer, Attributes.MOVEMENT_SPEED, "held", on ? -.95 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        modify(bearer, Attributes.JUMP_STRENGTH, "held", on ? -1 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    private static void strengthen(LivingEntity bearer, boolean on) {
        modify(bearer, Attributes.ARMOR, "plates", on ? 16 : 0, AttributeModifier.Operation.ADD_VALUE);
        modify(bearer, Attributes.ARMOR_TOUGHNESS, "plates", on ? 8 : 0, AttributeModifier.Operation.ADD_VALUE);
        modify(bearer, Attributes.KNOCKBACK_RESISTANCE, "plates", on ? .6 : 0, AttributeModifier.Operation.ADD_VALUE);
        modify(bearer, Attributes.ATTACK_DAMAGE, "plates", on ? 5 : 0, AttributeModifier.Operation.ADD_VALUE);
        modify(bearer, Attributes.MOVEMENT_SPEED, "plates", on ? .15 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        modify(bearer, Attributes.STEP_HEIGHT, "plates", on ? .5 : 0, AttributeModifier.Operation.ADD_VALUE);
    }

    private static void modify(LivingEntity e, Holder<Attribute> attribute, String name, double amount, AttributeModifier.Operation how) {
        AttributeInstance at = e.getAttribute(attribute);
        if (at != null) {
            var id = ArcanesOublies.id("eclipse." + name);
            if (amount == 0) {
                at.removeModifier(id);
            } else {
                at.addOrUpdateTransientModifier(new AttributeModifier(id, amount, how));
            }
        }
    }
}
