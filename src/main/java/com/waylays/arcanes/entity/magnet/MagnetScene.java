package com.waylays.arcanes.entity.magnet;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.entity.wall.Masonry;
import com.waylays.arcanes.registry.ModBlocks;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.magnet.MagnetSpell;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Magnetomancy at work. Each spell is a kind of this scene: its renderer draws the kind, it does the kind's work as it ticks.
 * <ul>
 * <li>{@link Kind#PULL}: all metal about the caster drawn to them: dropped things into their hands, foes in iron to their feet.</li>
 * <li>{@link Kind#PUSH}: all metal before them thrown away, what is shot at them with it.</li>
 * <li>{@link Kind#ORBIT}: dropped metal (or scrap, where there is none) turning round them, that strikes whoever comes near and
 * catches what is shot; sent out and called back at will. What was picked up is given back.</li>
 * <li>{@link Kind#SHRAPNEL}: a cone of iron splinters, that stay where they struck till they are called back.</li>
 * <li>{@link Kind#ARMOR}: plates come together on the caster's body, till they are sent flying off it.</li>
 * <li>{@link Kind#CHAINS}: chains out of the ground on a foe, that can be hauled in.</li>
 * <li>{@link Kind#WALL}: plates flown into place as a wall of real blocks, that can be thrown ahead in one.</li>
 * <li>{@link Kind#FLIGHT}: held up in the air by the field, that can throw them on where they look.</li>
 * </ul>
 */
public class MagnetScene extends SpellEffectEntity {
    public enum Kind { PULL, PUSH, ORBIT, SHRAPNEL, ARMOR, CHAINS, WALL, FLIGHT }

    /** Magnetic Pull: how long it draws, how near they are when they strike the caster's hand. */
    public static final int PULL_TIME = 34;
    public static final float PULL_CLOSE = 2.3f;
    /** Repulsion: how long what is shot is still turned back; how long after what is thrown can strike something; its reach. */
    public static final int PUSH_TURNS = 8, PUSH_TIME = 26;
    public static final float PUSH_RANGE = 14, PUSH_COS = .45f;
    /** Iron Orbit: a throw: out, there, back. */
    public static final int ORBIT_OUT = 7, ORBIT_THERE = 14, ORBIT_BACK = 23, ORBIT_GATHER = 10, ORBIT_GUARD = 14;
    public static final float ORBIT_R = 2, ORBIT_RANGE = 22, ORBIT_REACH = 9;
    /** Shrapnel: how fast the splinters go, how far, how wide; how long they wait to be called back; how fast they come. */
    public static final float SHARD_SPEED = 1.8f, SHARD_RANGE = 18, SHARD_SPREAD = .24f, SHARD_BACK = 1.6f;
    public static final int SHARDS_WAIT = 100;
    /** Iron Assembly: when each of its three layers is on; the plates sent off. */
    public static final int[] ARMOR_LAYERS = {8, 16, 24};
    public static final int ARMOR_BURST = 14;
    public static final float ARMOR_BURST_R = 6;
    /** Magnetic Chains: how many, how far from the foe they come out, how soon they hold, how long the hauling takes. */
    public static final int CHAINS = 5, CHAINS_CLOSE = 6, CHAINS_HAUL = 14;
    public static final float CHAINS_R = 3.1f;
    /** Iron Wall: how long before the first plate is in place and between one and the next; how far and fast it goes when thrown. */
    public static final int WALL_FIRST = 7;
    public static final float WALL_EACH = .6f, WALL_THROW = 15, WALL_SPEED = 1.15f;
    /** Magnetic Flight: how long it takes to end. */
    public static final int FLIGHT_END = 10;

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(MagnetScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(MagnetScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BORN = SynchedEntityData.defineId(MagnetScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_CASTER = SynchedEntityData.defineId(MagnetScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TARGET = SynchedEntityData.defineId(MagnetScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> DATA_AIM = SynchedEntityData.defineId(MagnetScene.class, EntityDataSerializers.VECTOR3);
    /** The orbit: where it was last thrown. */
    private static final EntityDataAccessor<Vector3f> DATA_END = SynchedEntityData.defineId(MagnetScene.class, EntityDataSerializers.VECTOR3);
    /** When it last acted (thrown, thrust...), and how many times it has; when it began to end (0: not yet). */
    private static final EntityDataAccessor<Integer> DATA_ACTED = SynchedEntityData.defineId(MagnetScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_COUNT = SynchedEntityData.defineId(MagnetScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ENDING = SynchedEntityData.defineId(MagnetScene.class, EntityDataSerializers.INT);
    /** How many pieces, splinters... it has; what they are chosen by. */
    private static final EntityDataAccessor<Integer> DATA_MANY = SynchedEntityData.defineId(MagnetScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SEED = SynchedEntityData.defineId(MagnetScene.class, EntityDataSerializers.INT);
    /** The things in orbit and what each last caught; the wall's plates; where the chains come out. */
    private static final EntityDataAccessor<CompoundTag> DATA_MORE = SynchedEntityData.defineId(MagnetScene.class, EntityDataSerializers.COMPOUND_TAG);

    @Nullable
    private AbstractSpell spell;
    private int spellLevel = 1;
    private float power = 1;
    /** The orbit: the real things it holds, given back when it ends (none at a place: a scrap of its own). */
    private final List<ItemStack> kept = new ArrayList<>();
    /** The wall: its blocks, as they are laid; where they go, in the order they come. */
    private final Masonry masonry = new Masonry();
    private List<BlockPos> plates = List.of();
    private int laid;
    /** Things and foes set flying, and those they have struck; when each foe was last struck. */
    private final Set<Integer> loose = new HashSet<>(), struck = new HashSet<>();
    private final Map<Integer, Integer> struckAt = new HashMap<>();
    /** How many splinters each foe has taken, going (and coming, on the other side of a hundred). */
    private final Map<Integer, Integer> taken = new HashMap<>();
    /** Read back from a save: what it held is given back at once, and it goes. */
    private boolean stale;

    /** Client: what the pull has hold of, to draw its lines to. */
    public List<Entity> drawn = List.of();

    /** How far each splinter flies before a wall stops it (worked out on each side: the same ways, the same walls). */
    @Nullable
    private float[] stops;

    public MagnetScene(EntityType<? extends MagnetScene> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    private static MagnetScene spawn(Level level, LivingEntity caster, @Nullable AbstractSpell spell, int spellLevel, Kind kind, Vec3 at, Vec3 aim, int life, float power, int many) {
        MagnetScene s = new MagnetScene(ModEntities.MAGNET_SCENE.get(), level);
        s.setOwner(caster);
        s.spell = spell;
        s.spellLevel = spellLevel;
        s.power = power;
        s.entityData.set(DATA_KIND, kind.ordinal());
        s.entityData.set(DATA_LIFE, life);
        s.entityData.set(DATA_BORN, (int) level.getGameTime());
        s.entityData.set(DATA_CASTER, caster.getId());
        s.entityData.set(DATA_AIM, (aim.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : aim.normalize()).toVector3f());
        s.entityData.set(DATA_MANY, many);
        s.entityData.set(DATA_SEED, level.random.nextInt(1 << 20));
        s.moveTo(at.x, at.y, at.z, 0, 0);
        return s;
    }

    private MagnetScene enter() {
        level().addFreshEntity(this);
        return this;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, 0);
        builder.define(DATA_LIFE, 40);
        builder.define(DATA_BORN, 0);
        builder.define(DATA_CASTER, -1);
        builder.define(DATA_TARGET, -1);
        builder.define(DATA_AIM, new Vector3f(0, 0, 1));
        builder.define(DATA_END, new Vector3f());
        builder.define(DATA_ACTED, -1000);
        builder.define(DATA_COUNT, 0);
        builder.define(DATA_ENDING, 0);
        builder.define(DATA_MANY, 0);
        builder.define(DATA_SEED, 0);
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

    public Vec3 aim() {
        return new Vec3(this.entityData.get(DATA_AIM));
    }

    public Vec3 end() {
        return new Vec3(this.entityData.get(DATA_END));
    }

    public int many() {
        return this.entityData.get(DATA_MANY);
    }

    public int seed() {
        return this.entityData.get(DATA_SEED);
    }

    @Nullable
    public LivingEntity caster() {
        int id = this.entityData.get(DATA_CASTER);
        return id >= 0 && level().getEntity(id) instanceof LivingEntity e ? e : null;
    }

    /** The one the chains hold. */
    @Nullable
    public LivingEntity target() {
        int id = this.entityData.get(DATA_TARGET);
        return id >= 0 && level().getEntity(id) instanceof LivingEntity e ? e : null;
    }

    private float since(EntityDataAccessor<Integer> when, float partialTicks) {
        return ((int) level().getGameTime() - this.entityData.get(when)) + partialTicks;
    }

    /** Ticks since it came (the same on every side), with the partial tick. */
    public float age(float partialTicks) {
        return since(DATA_BORN, partialTicks);
    }

    public float sinceAct(float partialTicks) {
        return since(DATA_ACTED, partialTicks);
    }

    /** How many times it has acted. */
    public int acts() {
        return this.entityData.get(DATA_COUNT);
    }

    public boolean ending() {
        return this.entityData.get(DATA_ENDING) != 0;
    }

    /** Ticks since it began to end; less than 0: it has not. */
    public float sinceEnding(float partialTicks) {
        return ending() ? since(DATA_ENDING, partialTicks) : -1;
    }

    private CompoundTag more() {
        return this.entityData.get(DATA_MORE);
    }

    private void acted() {
        this.entityData.set(DATA_ACTED, (int) level().getGameTime());
        this.entityData.set(DATA_COUNT, acts() + 1);
    }

    private void beginEnd() {
        if (!ending()) {
            this.entityData.set(DATA_ENDING, (int) level().getGameTime());
        }
    }

    public static Vec3 heart(LivingEntity e, float partialTicks) {
        return e.getPosition(partialTicks).add(0, e.getBbHeight() * .58, 0);
    }

    private static float hash(int seed) {
        int h = seed * 374761393 + 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xFFFFFF) / (float) 0xFFFFFF;
    }

    // ---------------------------------------------------------------- finding them

    @Nullable
    private static MagnetScene find(LivingEntity caster, Kind kind, double reach) {
        for (MagnetScene s : caster.level().getEntitiesOfClass(MagnetScene.class, caster.getBoundingBox().inflate(reach),
                s -> !s.isRemoved() && s.getKind() == kind && !s.ending() && caster.getUUID().equals(s.getOwnerUUID()))) {
            return s;
        }
        return null;
    }

    /** Server: what {@code caster} has of {@code kind} still at work (not one already ending), if any. */
    @Nullable
    public static MagnetScene of(LivingEntity caster, Kind kind) {
        return find(caster, kind, switch (kind) {
            case WALL, CHAINS -> 48;
            case SHRAPNEL -> 32;
            default -> 6;
        });
    }

    // ---------------------------------------------------------------- the work on the server: what they share

    private void sound(SoundEvent sound, float volume, float pitch) {
        soundAt(position(), sound, volume, pitch);
    }

    private void soundAt(Vec3 at, SoundEvent sound, float volume, float pitch) {
        level().playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    private boolean hurt(LivingEntity e, float amount) {
        LivingEntity caster = getLivingOwner();
        return spell != null ? DamageSources.applyDamage(e, amount, SpellUtil.damageSource(spell, this, caster)) : e.hurt(level().damageSources().magic(), amount);
    }

    private List<LivingEntity> enemies(double radius, Vec3 at) {
        return SpellUtil.enemiesAround(level(), at, radius, getLivingOwner(), e -> !e.isSpectator());
    }

    private static void effect(LivingEntity e, Holder<MobEffect> effect, int ticks, int amplifier) {
        e.addEffect(new MobEffectInstance(effect, ticks, amplifier, false, false, true));
    }

    private void dust(ParticleOptions what, Vec3 at, int count, double spread, double speed) {
        SpellUtil.particles(level(), what, at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    /** Sparks and a ring of iron, where something struck. */
    private void clang(Vec3 at, float volume) {
        soundAt(at, ModSounds.MAGNET_CLANG.get(), volume, .85f + random.nextFloat() * .3f);
        dust(ParticleTypes.ELECTRIC_SPARK, at, 8, .12, .35);
        dust(ParticleTypes.CRIT, at, 5, .15, .3);
    }

    /** The field moves metal, however firmly it stands: the more metal, the harder. A great foe (a boss) hardly moves. */
    private static void drive(Entity e, Vec3 way) {
        double k = 1;
        if (e instanceof LivingEntity l) {
            k = .4 + .6 * Metallic.share(l);
            if (l.getMaxHealth() > 150) {
                k *= .3;
            }
        }
        e.setDeltaMovement(way.scale(k));
        e.hurtMarked = true;
        e.hasImpulse = true;
    }

    /** All the metal within {@code radius} of {@code at} that the caster's magnet may move: things, and foes who wear some. */
    private List<Entity> metal(Vec3 at, double radius) {
        LivingEntity caster = getLivingOwner();
        List<Entity> out = new ArrayList<>();
        for (Entity e : level().getEntities(this, new AABB(at, at).inflate(radius))) {
            if (e == caster || e.isRemoved() || e.isSpectator() || caster != null && (e.hasPassenger(caster) || caster.getVehicle() == e)
                    || e.getBoundingBox().getCenter().distanceToSqr(at) > radius * radius) {
                continue;
            }
            if (e instanceof LivingEntity living ? living.isAlive() && !SpellUtil.isAlly(caster, living) && Metallic.share(living) > 0
                    : Metallic.thing(e) && e.getPassengers().stream().noneMatch(p -> SpellUtil.isAlly(caster, p))) {
                out.add(e);
            }
        }
        return out;
    }

    /** What flies strikes the foes in its way, once each. */
    private void strikeWith(Entity thing, float amount) {
        for (LivingEntity foe : enemies(2, thing.getBoundingBox().getCenter())) {
            if (foe != thing && !loose.contains(foe.getId()) && foe.getBoundingBox().inflate(.25).intersects(thing.getBoundingBox().expandTowards(thing.getDeltaMovement().reverse())) && struck.add(foe.getId())) {
                hurt(foe, amount);
                clang(thing.getBoundingBox().getCenter(), .8f);
            }
        }
    }

    private static void modify(LivingEntity e, Holder<Attribute> attribute, String name, double amount) {
        AttributeInstance at = e.getAttribute(attribute);
        if (at != null) {
            var id = ArcanesOublies.id("magnet." + name);
            AttributeModifier now = at.getModifier(id);
            if (amount == 0) {
                at.removeModifier(id);
            } else if (now == null || now.amount() != amount) {
                at.addOrUpdateTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        Kind kind = getKind();
        if (level().isClientSide) {
            LivingEntity caster = caster();
            if (caster != null && kind == Kind.ARMOR) {
                MagnetForms.mark(caster.getId(), getId(), level().getGameTime());
            } else if (caster != null && kind == Kind.PULL) {
                drawn = level().getEntities(this, new AABB(position(), position()).inflate(many()), e -> e != caster && e.isAlive() && !(e instanceof Projectile)
                        && (e instanceof LivingEntity living ? Metallic.share(living) > 0 && !SpellUtil.isAlly(caster, living) : Metallic.thing(e)));
            }
            return;
        }
        LivingEntity caster = getLivingOwner();
        if (stale || caster != null && caster.level() != level() || kind != Kind.WALL && (caster == null || !caster.isAlive())) {
            discard();
            return;
        }
        switch (kind) {
            case PULL -> pull(caster);
            case PUSH -> push(caster);
            case ORBIT -> orbit(caster);
            case SHRAPNEL -> shrapnel(caster);
            case ARMOR -> armor(caster);
            case CHAINS -> chains(caster);
            case WALL -> wall(caster);
            case FLIGHT -> flight(caster);
        }
    }

    /** Whatever ends it: what it held is given back, what it laid taken up, the caster as they were, the cast to follow closed. */
    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && !isRemoved()) {
            LivingEntity caster = getLivingOwner();
            Kind kind = getKind();
            if (caster != null) {
                switch (kind) {
                    case ARMOR -> clad(caster, 0);
                    case FLIGHT -> fly(caster, false);
                    default -> {
                    }
                }
                String id = switch (kind) {
                    case ORBIT -> "iron_orbit";
                    case SHRAPNEL -> "shrapnel";
                    case ARMOR -> "iron_assembly";
                    case CHAINS -> "magnetic_chains";
                    case WALL -> "iron_wall";
                    case FLIGHT -> "magnetic_flight";
                    default -> null;
                };
                if (id != null) {
                    MagnetSpell.closeRecast(id, caster);
                }
            }
            if (reason.shouldDestroy()) {
                giveBack();
                if (level() instanceof ServerLevel server) {
                    masonry.restore(server);
                }
            }
        }
        super.remove(reason);
    }

    /** Only while it has something that is not its own. */
    @Override
    public boolean shouldBeSaved() {
        return !masonry.laid().isEmpty() || kept.stream().anyMatch(s -> !s.isEmpty());
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Kind", getKind().ordinal());
        CompoundTag held = new CompoundTag();
        for (int i = 0; i < kept.size(); i++) {
            held.put("i" + i, kept.get(i).saveOptional(registryAccess()));
        }
        held.putInt("n", kept.size());
        tag.put("Kept", held);
        CompoundTag built = new CompoundTag();
        masonry.save(built);
        tag.put("Laid", built);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_KIND, tag.getInt("Kind"));
        CompoundTag held = tag.getCompound("Kept");
        for (int i = 0; i < held.getInt("n"); i++) {
            kept.add(ItemStack.parseOptional(registryAccess(), held.getCompound("i" + i)));
        }
        if (level() instanceof ServerLevel server) {
            masonry.load(tag.getCompound("Laid"), server);
        }
        stale = true;
    }

    // ---------------------------------------------------------------- Magnetic Pull

    public static float pullRange(int spellLevel) {
        return Math.min(20, 11 + spellLevel);
    }

    public static MagnetScene pull(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        MagnetScene s = spawn(level, caster, spell, spellLevel, Kind.PULL, heart(caster, 1), caster.getLookAngle(), PULL_TIME, power, Math.round(pullRange(spellLevel)));
        s.enter();
        s.sound(ModSounds.MAGNET_PULL.get(), 1.6f, 1);
        return s;
    }

    private void pull(LivingEntity caster) {
        follow(caster, 0, .58f, 0, 0);
        int age = (int) age(0);
        if (age > PULL_TIME) {
            discard();
            return;
        }
        Vec3 heart = heart(caster, 1), hand = heart.add(caster.getLookAngle().multiply(1, 0, 1).scale(.8));
        float build = Math.min(1, age / 8f);
        for (Entity e : metal(heart, many())) {
            Vec3 to = hand.subtract(e instanceof LivingEntity body ? heart(body, 1) : e.position());
            double far = to.length();
            if (e instanceof Projectile) {
                continue;
            }
            if (e instanceof LivingEntity foe) {
                if (struck.contains(foe.getId())) {
                    continue;
                }
                if (far < PULL_CLOSE) {
                    // Into the caster's hand, and stopped dead there
                    struck.add(foe.getId());
                    hurt(foe, power);
                    effect(foe, MobEffects.MOVEMENT_SLOWDOWN, 40, 2);
                    foe.setDeltaMovement(0, .12, 0);
                    foe.hurtMarked = true;
                    clang(heart(foe, 1), 1.2f);
                    continue;
                }
                Vec3 way = to.scale(1 / far).scale(Math.min(1.15, .35 + far * .09) * build);
                drive(foe, way.add(0, foe.onGround() ? .1 : 0, 0));
                foe.resetFallDistance();
            } else {
                loose.add(e.getId());
                Vec3 way = far < .8 ? to.scale(.4) : to.scale(1 / far).scale(Math.min(1.2, .4 + far * .1) * build);
                e.setDeltaMovement(e.getDeltaMovement().scale(.35).add(way));
                e.hurtMarked = true;
                e.hasImpulse = true;
                if (e instanceof ItemEntity item && far < 2.4) {
                    item.setNoPickUpDelay();
                }
                strikeWith(e, power * .5f);
            }
        }
    }

    // ---------------------------------------------------------------- Repulsion

    public static MagnetScene push(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        MagnetScene s = spawn(level, caster, spell, spellLevel, Kind.PUSH, heart(caster, 1), caster.getLookAngle(), PUSH_TIME, power, 0);
        s.enter();
        s.sound(ModSounds.MAGNET_PUSH.get(), 2, 1);
        SpellUtil.cameraShake(level, caster.position(), 6, 10);
        return s;
    }

    /** How hard things are thrown: more with the level. */
    private double shove() {
        return 1.5 + .1 * spellLevel;
    }

    private void push(LivingEntity caster) {
        int age = (int) age(0);
        if (age > PUSH_TIME) {
            discard();
            return;
        }
        Vec3 from = position(), aim = aim();
        if (age <= PUSH_TURNS) {
            // The wave goes out: what it reaches is thrown, once
            double front = PUSH_RANGE * Math.min(1, (age + 1) / 5.0);
            for (Entity e : metal(from, PUSH_RANGE)) {
                Vec3 at = e.getBoundingBox().getCenter().subtract(from);
                double far = at.length();
                if (far > front || far > 2.2 && at.dot(aim) < PUSH_COS * far || loose.contains(e.getId())) {
                    continue;
                }
                if (e instanceof Projectile shot) {
                    if (shot.getOwner() == caster || shot instanceof AbstractArrow && shot.getDeltaMovement().lengthSqr() < .01) {
                        continue;
                    }
                    // Back where the caster looks, and theirs now
                    double speed = Math.max(1.6, shot.getDeltaMovement().length() * 1.2);
                    shot.setOwner(caster);
                    shot.setDeltaMovement(aim.scale(speed));
                    shot.hurtMarked = true;
                    shot.hasImpulse = true;
                    loose.add(shot.getId());
                    clang(shot.position(), 1);
                    continue;
                }
                loose.add(e.getId());
                Vec3 way = aim.scale(.75).add(at.scale(.25 / Math.max(.5, far))).normalize().scale(shove() * (1 - .35 * far / PUSH_RANGE));
                drive(e, way.add(0, .28, 0));
                if (e instanceof LivingEntity foe) {
                    hurt(foe, power * .8f);
                    clang(heart(foe, 1), .9f);
                }
            }
        }
        for (int id : List.copyOf(loose)) {
            Entity e = level().getEntity(id);
            if (e == null || e.isRemoved() || e instanceof Projectile) {
                continue;
            }
            if (e instanceof LivingEntity foe) {
                // Thrown into a wall
                if (age > 1 && foe.horizontalCollision && struckAt.putIfAbsent(id, tickCount) == null) {
                    foe.invulnerableTime = 0;
                    hurt(foe, power * 1.2f);
                    clang(heart(foe, 1), 1.6f);
                    SpellUtil.cameraShake(level(), foe.position(), 6, 8);
                }
            } else if (e.getDeltaMovement().lengthSqr() > .09) {
                strikeWith(e, power * .7f);
            }
        }
    }

    // ---------------------------------------------------------------- Iron Orbit

    public static int orbitPieces(int spellLevel) {
        return Math.min(9, 4 + (spellLevel + 1) / 2);
    }

    /** Dropped metal about the caster comes and turns round them; scrap of the spell's own fills the places left. */
    public static MagnetScene orbit(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, int life, float power) {
        int n = orbitPieces(spellLevel);
        MagnetScene s = spawn(level, caster, spell, spellLevel, Kind.ORBIT, heart(caster, 1), caster.getLookAngle(), life, power, n);
        CompoundTag tag = new CompoundTag();
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, caster.getBoundingBox().inflate(ORBIT_REACH), MagnetScene::lies)) {
            if (s.kept.size() >= n) {
                break;
            }
            int i = s.kept.size();
            Vec3 at = item.position();
            tag.putDouble("x" + i, at.x);
            tag.putDouble("y" + i, at.y);
            tag.putDouble("z" + i, at.z);
            tag.put("i" + i, item.getItem().copyWithCount(1).saveOptional(level.registryAccess()));
            s.kept.add(item.getItem().copy());
            item.discard();
        }
        s.entityData.set(DATA_MORE, tag);
        s.enter();
        s.sound(ModSounds.MAGNET_GATHER.get(), 1.4f, 1);
        return s;
    }

    /** Dropped metal one may take: not a thing shown there for good, that no one can ever pick up. */
    private static boolean lies(ItemEntity item) {
        return !item.isRemoved() && (!item.hasPickUpDelay() || item.tickCount < 45) && Metallic.is(item.getItem());
    }

    /** What turns at place {@code i} (nothing: a scrap of the spell's own). */
    public ItemStack orbiting(int i) {
        CompoundTag tag = more();
        return tag.contains("i" + i) ? ItemStack.parseOptional(registryAccess(), tag.getCompound("i" + i)) : ItemStack.EMPTY;
    }

    /** Where thing {@code i} lay before; the ground beside the caster for a scrap. */
    private Vec3 cameFrom(int i, Vec3 heart) {
        CompoundTag tag = more();
        if (tag.contains("x" + i)) {
            return new Vec3(tag.getDouble("x" + i), tag.getDouble("y" + i), tag.getDouble("z" + i));
        }
        float a = i * 2.4f + hash(seed() + i) * 2;
        return heart.add(Mth.cos(a) * 3.4, -1.5, Mth.sin(a) * 3.4);
    }

    /** How far out thrown things are, 0 (in orbit) to 1 (where they were sent), {@code since} ticks after the throw. */
    public static float thrown(float since) {
        if (since < 0 || since >= ORBIT_BACK) {
            return 0;
        }
        if (since < ORBIT_OUT) {
            float t = since / ORBIT_OUT;
            return 1 - (1 - t) * (1 - t);
        }
        if (since < ORBIT_THERE) {
            return 1;
        }
        float t = (since - ORBIT_THERE) / (ORBIT_BACK - ORBIT_THERE);
        return 1 - t * t * (3 - 2 * t);
    }

    /** Where piece {@code i} is, the caster's heart being at {@code heart}: the same on every side. */
    public Vec3 piece(int i, Vec3 heart, float partialTicks) {
        float age = age(partialTicks), out = thrown(sinceAct(partialTicks));
        int n = Math.max(1, many());
        float a = age * .15f + i * Mth.TWO_PI / n, r = ORBIT_R + .28f * Mth.sin(age * .06f + i * 2.1f);
        Vec3 at = heart.add(Mth.cos(a) * r, .55 * Mth.sin(age * .08f + i * 1.7f), Mth.sin(a) * r);
        if (out > 0) {
            float b = age * .55f + i * Mth.TWO_PI / n, rr = 1.0f;
            at = at.lerp(end().add(Mth.cos(b) * rr, .5 * Mth.sin(b * 1.3f + i), Mth.sin(b) * rr), out);
        }
        // Dropping off to catch what was shot
        CompoundTag tag = more();
        if (tag.contains("g" + i)) {
            float since = ((int) level().getGameTime() - tag.getInt("g" + i)) + partialTicks;
            if (since >= 0 && since < ORBIT_GUARD) {
                Vec3 to = heart.add(tag.getDouble("a" + i), tag.getDouble("b" + i), tag.getDouble("c" + i));
                float k = 1 - Mth.clamp((since - 2) / (ORBIT_GUARD - 2), 0, 1);
                at = at.lerp(to, k * k);
            }
        }
        if (age < ORBIT_GATHER + i) {
            float t = Mth.clamp((age - i) / ORBIT_GATHER, 0, 1);
            at = cameFrom(i, heart).lerp(at, t * t * (3 - 2 * t));
        }
        return at;
    }

    /** Whether what turns was sent and is not back yet (from the very tick it was sent). */
    public boolean away() {
        float since = sinceAct(0);
        return since >= 0 && since < ORBIT_BACK;
    }

    /** Sends all of it at {@code at}; false if it is on its way already. */
    public boolean hurl(Vec3 at) {
        if (away()) {
            return false;
        }
        this.entityData.set(DATA_END, at.toVector3f());
        struck.clear();
        acted();
        sound(ModSounds.MAGNET_HURL.get(), 1.4f, 1);
        return true;
    }

    private void orbit(LivingEntity caster) {
        follow(caster, 0, .58f, 0, 0);
        float age = age(0);
        if (age > getLife()) {
            discard();
            return;
        }
        Vec3 heart = heart(caster, 1);
        int n = many();
        float out = thrown(sinceAct(0));
        boolean back = sinceAct(0) >= ORBIT_THERE;
        if (sinceAct(0) == ORBIT_THERE) {
            struck.clear();
        }
        Vec3[] at = new Vec3[n];
        for (int i = 0; i < n; i++) {
            at[i] = piece(i, heart, 0);
        }
        if (age > 6) {
            AABB reach = new AABB(heart, heart).inflate(ORBIT_R + 1.2);
            for (Vec3 p : at) {
                reach = reach.minmax(new AABB(p, p).inflate(1));
            }
            for (LivingEntity foe : level().getEntitiesOfClass(LivingEntity.class, reach, e -> e.isAlive() && !e.isSpectator() && !SpellUtil.isAlly(caster, e))) {
                AABB body = foe.getBoundingBox().inflate(.45);
                for (Vec3 p : at) {
                    if (body.contains(p) || out > 0 && body.clip(p, p.add(p.subtract(heart).normalize().scale(back ? 1.2 : -1.2))).isPresent()) {
                        if (out > .15f ? struck.add(foe.getId()) : tickCount - struckAt.getOrDefault(foe.getId(), -100) >= 12) {
                            struckAt.put(foe.getId(), tickCount);
                            foe.invulnerableTime = 0;
                            hurt(foe, power * (out > .15f ? 1 : .35f));
                            effect(foe, ModEffects.MAGNETIZED, 120, 0);
                            clang(p, .7f);
                        }
                        break;
                    }
                }
            }
        }
        guard(caster, heart, at);
    }

    /** What is shot at the caster is caught by the nearest piece free to do it. */
    private void guard(LivingEntity caster, Vec3 heart, Vec3[] at) {
        for (Projectile shot : level().getEntitiesOfClass(Projectile.class, new AABB(heart, heart).inflate(3.6),
                p -> (p instanceof AbstractArrow || p instanceof ThrowableItemProjectile) && !p.isRemoved() && !loose.contains(p.getId()))) {
            Vec3 v = shot.getDeltaMovement();
            if (v.lengthSqr() < .02 || v.dot(heart.subtract(shot.position())) <= 0 || shot.getOwner() == caster || shot.getOwner() != null && SpellUtil.isAlly(caster, shot.getOwner())) {
                continue;
            }
            CompoundTag tag = more();
            int now = (int) level().getGameTime(), best = -1;
            for (int i = 0; i < at.length; i++) {
                if ((!tag.contains("g" + i) || now - tag.getInt("g" + i) > ORBIT_GUARD + 6) && at[i].distanceToSqr(heart) < 16
                        && (best < 0 || at[i].distanceToSqr(shot.position()) < at[best].distanceToSqr(shot.position()))) {
                    best = i;
                }
            }
            if (best < 0) {
                return;
            }
            Vec3 to = shot.position().subtract(heart);
            tag = tag.copy();
            tag.putInt("g" + best, now);
            tag.putDouble("a" + best, to.x);
            tag.putDouble("b" + best, to.y);
            tag.putDouble("c" + best, to.z);
            this.entityData.set(DATA_MORE, tag);
            loose.add(shot.getId());
            shot.setDeltaMovement(v.scale(-.25).add(0, .1, 0));
            shot.hurtMarked = true;
            clang(shot.position(), 1.1f);
        }
    }

    /** What it held falls where it was. */
    private void giveBack() {
        for (int i = 0; i < kept.size(); i++) {
            ItemStack stack = kept.get(i);
            if (!stack.isEmpty()) {
                ItemEntity item = new ItemEntity(level(), getX(), getY(), getZ(), stack);
                item.setDefaultPickUpDelay();
                level().addFreshEntity(item);
            }
        }
        kept.clear();
    }

    // ---------------------------------------------------------------- Shrapnel

    public static int shards(int spellLevel) {
        return 16 + 2 * spellLevel;
    }

    public static MagnetScene shrapnel(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, Vec3 aim, float power) {
        MagnetScene s = spawn(level, caster, spell, spellLevel, Kind.SHRAPNEL, caster.getEyePosition().subtract(0, .3, 0).add(aim.scale(.5)), aim, SHARDS_WAIT, power, shards(spellLevel));
        s.enter();
        s.sound(ModSounds.MAGNET_SHRAPNEL.get(), 1.8f, 1);
        return s;
    }

    /** The way splinter {@code i} goes. */
    public Vec3 shard(int i) {
        Vec3 aim = aim();
        Vec3 side = Math.abs(aim.y) > .95 ? new Vec3(1, 0, 0) : aim.cross(new Vec3(0, 1, 0)).normalize(), up = side.cross(aim);
        float a = i * 2.399963f, r = SHARD_SPREAD * Mth.sqrt((i + .4f * hash(seed() + i)) / Math.max(1, many()));
        return aim.add(side.scale(Mth.cos(a) * r)).add(up.scale(Mth.sin(a) * r * .75)).normalize();
    }

    /** How far each goes before it strikes something. */
    public float[] stops() {
        if (stops == null || stops.length != many()) {
            stops = new float[many()];
            Entity near = caster() != null ? caster() : this;
            for (int i = 0; i < stops.length; i++) {
                Vec3 end = position().add(shard(i).scale(SHARD_RANGE * (.8 + .2 * hash(seed() + 77 * i))));
                HitResult hit = level().clip(new ClipContext(position(), end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, near));
                stops[i] = (float) hit.getLocation().distanceTo(position());
            }
        }
        return stops;
    }

    /** Where splinter {@code i} is, {@code home} being where they are called back to; null: it is back. */
    @Nullable
    public Vec3 shardAt(int i, Vec3 home, float partialTicks) {
        float far = Math.min(stops()[i], Math.max(0, age(partialTicks)) * SHARD_SPEED), back = sinceEnding(partialTicks);
        Vec3 at = position().add(shard(i).scale(far));
        if (back < 0) {
            return at;
        }
        // Not all at once
        float t = Math.max(0, back - 2 - 3 * hash(seed() + 5 * i)) * SHARD_BACK;
        double way = at.distanceTo(home);
        return t >= way ? null : at.lerp(home, t / way);
    }

    /** Calls them back through whoever stands in the way; false if they are coming already. */
    public boolean recall() {
        if (ending() || age(0) < 4) {
            return false;
        }
        LivingEntity caster = getLivingOwner();
        beginEnd();
        soundAt(caster != null ? caster.position() : position(), ModSounds.MAGNET_RECALL.get(), 1.5f, 1);
        return true;
    }

    private void shrapnel(LivingEntity caster) {
        float age = age(0);
        if (!ending() && age > getLife() || sinceEnding(0) > 40) {
            discard();
            return;
        }
        boolean back = ending();
        if (!back && age * SHARD_SPEED > SHARD_RANGE + 2 * SHARD_SPEED) {
            return;
        }
        Vec3 home = heart(caster, 1);
        Map<LivingEntity, Integer> hits = new HashMap<>();
        AABB all = new AABB(position(), position()).minmax(new AABB(home, home));
        Vec3[] from = new Vec3[many()], to = new Vec3[many()];
        int flying = 0;
        for (int i = 0; i < from.length; i++) {
            from[i] = shardAt(i, home, -1);
            to[i] = shardAt(i, home, 0);
            if (from[i] == null) {
                continue;
            }
            flying++;
            to[i] = to[i] == null ? home : to[i];
            all = all.minmax(new AABB(from[i], to[i]));
        }
        if (back && flying == 0) {
            discard();
            return;
        }
        for (LivingEntity foe : level().getEntitiesOfClass(LivingEntity.class, all.inflate(1), e -> e.isAlive() && !e.isSpectator() && !SpellUtil.isAlly(caster, e))) {
            AABB body = foe.getBoundingBox().inflate(.12);
            for (int i = 0; i < from.length; i++) {
                if (from[i] != null && from[i].distanceToSqr(to[i]) > 1.0E-4 && (body.contains(to[i]) || body.clip(from[i], to[i]).isPresent())) {
                    hits.merge(foe, 1, Integer::sum);
                }
            }
        }
        hits.forEach((foe, many) -> {
            // Six splinters at most in one body each way: the rest would be wasted on it
            int key = back ? foe.getId() + (1 << 28) : foe.getId(), had = taken.getOrDefault(key, 0), now = Math.min(many, 6 - had);
            if (now > 0) {
                taken.put(key, had + now);
                foe.invulnerableTime = 0;
                hurt(foe, power * .25f * now * (back ? .6f : 1));
                effect(foe, ModEffects.MAGNETIZED, 160, 0);
                soundAt(heart(foe, 1), ModSounds.MAGNET_CLANG.get(), .6f, 1.4f);
                dust(ParticleTypes.CRIT, heart(foe, 1), 4 + now, .25, .3);
            }
        });
    }

    // ---------------------------------------------------------------- Iron Assembly

    public static MagnetScene armor(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, int life, float power) {
        MagnetScene s = spawn(level, caster, spell, spellLevel, Kind.ARMOR, caster.position(), caster.getLookAngle(), life, power, 0);
        s.enter();
        s.sound(ModSounds.MAGNET_GATHER.get(), 1.2f, .8f);
        return s;
    }

    /** How much armour all of it gives. */
    public static float worth(int spellLevel) {
        return 6 + spellLevel;
    }

    private void clad(LivingEntity e, int layers) {
        float k = layers / 3f;
        modify(e, Attributes.ARMOR, "iron_assembly", Math.round(worth(spellLevel) * k));
        modify(e, Attributes.ARMOR_TOUGHNESS, "iron_assembly", layers == 0 ? 0 : (2 + .5 * spellLevel) * k);
        modify(e, Attributes.KNOCKBACK_RESISTANCE, "iron_assembly", layers == 0 ? 0 : .5 * k);
    }

    private void armor(LivingEntity caster) {
        follow(caster, 0);
        int age = (int) age(0);
        if (ending()) {
            if (sinceEnding(0) > ARMOR_BURST) {
                discard();
            }
            return;
        }
        if (age > getLife()) {
            sound(ModSounds.MAGNET_CLANG.get(), 1, .6f);
            discard();
            return;
        }
        for (int i = 0; i < ARMOR_LAYERS.length; i++) {
            if (age == ARMOR_LAYERS[i]) {
                clad(caster, i + 1);
                sound(ModSounds.MAGNET_PLATE.get(), 1.1f, .85f + .12f * i);
                dust(ParticleTypes.ELECTRIC_SPARK, heart(caster, 1), 10, .3, .2);
            }
        }
    }

    /** The plates sent flying off the caster, all round. */
    public boolean burst() {
        LivingEntity caster = getLivingOwner();
        if (ending() || caster == null) {
            return false;
        }
        beginEnd();
        clad(caster, 0);
        Vec3 heart = heart(caster, 1);
        soundAt(heart, ModSounds.MAGNET_PUSH.get(), 1.6f, 1.2f);
        SpellUtil.cameraShake(level(), heart, 8, 12);
        for (LivingEntity foe : enemies(ARMOR_BURST_R, heart)) {
            hurt(foe, power);
            effect(foe, ModEffects.MAGNETIZED, 120, 0);
            Vec3 away = heart(foe, 1).subtract(heart).multiply(1, 0, 1).normalize();
            drive(foe, away.scale(1.1).add(0, .35, 0));
            clang(heart(foe, 1), .8f);
        }
        return true;
    }

    // ---------------------------------------------------------------- Magnetic Chains

    public static MagnetScene chains(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, LivingEntity foe, int life, float power) {
        MagnetScene s = spawn(level, caster, spell, spellLevel, Kind.CHAINS, foe.position(), foe.position().subtract(caster.position()).multiply(1, 0, 1), life, power, CHAINS);
        s.entityData.set(DATA_TARGET, foe.getId());
        CompoundTag tag = new CompoundTag();
        float turn = hash(s.seed()) * 6;
        for (int i = 0; i < CHAINS; i++) {
            float a = turn + i * Mth.TWO_PI / CHAINS + .35f * hash(s.seed() + i);
            Vec3 at = SpellUtil.groundAt(level, foe.position().add(Mth.cos(a) * CHAINS_R, 0, Mth.sin(a) * CHAINS_R), 4, 1);
            tag.putDouble("x" + i, at.x);
            tag.putDouble("y" + i, at.y);
            tag.putDouble("z" + i, at.z);
        }
        s.entityData.set(DATA_MORE, tag);
        s.enter();
        s.sound(ModSounds.MAGNET_CHAIN.get(), 1.6f, 1);
        return s;
    }

    /** Where chain {@code i} comes out of the ground. */
    public Vec3 anchor(int i) {
        CompoundTag tag = more();
        return new Vec3(tag.getDouble("x" + i), tag.getDouble("y" + i), tag.getDouble("z" + i));
    }

    private void chains(LivingEntity caster) {
        LivingEntity foe = target();
        int age = (int) age(0);
        if (foe == null || !foe.isAlive() || age > getLife() && !ending() || sinceEnding(0) > CHAINS_HAUL) {
            if (foe != null) {
                foe.removeEffect(ModEffects.IRON_BOUND);
            }
            sound(ModSounds.MAGNET_CLANG.get(), 1, .7f);
            discard();
            return;
        }
        setPos(foe.position());
        if (ending()) {
            // Hauled in, its feet off the ground
            Vec3 to = caster.position().add(MagnetSpell.facing(caster).scale(2)).subtract(foe.position());
            double far = to.length();
            if (far > .6) {
                double k = foe.getMaxHealth() > 150 ? .35 : 1;
                foe.setDeltaMovement(to.scale(1 / far).scale(Math.min(far, 1.5) * k).add(0, far > 3 ? .12 : 0, 0));
                foe.hurtMarked = true;
                foe.resetFallDistance();
            }
            return;
        }
        if (age < CHAINS_CLOSE) {
            return;
        }
        if (age == CHAINS_CLOSE) {
            hurt(foe, power * .6f);
            effect(foe, ModEffects.MAGNETIZED, getLife(), 0);
            clang(heart(foe, 1), 1.2f);
        }
        effect(foe, ModEffects.IRON_BOUND, 6, 0);
        if (!foe.onGround()) {
            foe.setDeltaMovement(foe.getDeltaMovement().x * .3, Math.min(foe.getDeltaMovement().y, -.45), foe.getDeltaMovement().z * .3);
            foe.hurtMarked = true;
        }
        if (age % 20 == 0) {
            soundAt(foe.position(), ModSounds.MAGNET_CHAIN.get(), .35f, 1.4f);
        }
    }

    /** The chains drawn tight, and whoever they hold with them; harder on one who wore metal of their own. */
    public boolean haul() {
        LivingEntity foe = target();
        if (ending() || foe == null) {
            return false;
        }
        beginEnd();
        foe.removeEffect(ModEffects.IRON_BOUND);
        foe.invulnerableTime = 0;
        hurt(foe, power * (Metallic.share(foe) > .65f ? 1.6f : 1.1f));
        soundAt(foe.position(), ModSounds.MAGNET_HAUL.get(), 1.6f, 1);
        SpellUtil.cameraShake(level(), foe.position(), 6, 8);
        return true;
    }

    // ---------------------------------------------------------------- Iron Wall

    public static int wallWidth(int spellLevel) {
        return Math.min(11, 5 + 2 * (spellLevel / 2));
    }

    public static int wallHeight(int spellLevel) {
        return spellLevel >= 4 ? 4 : 3;
    }

    /** The plates fly up into a wall across the way {@code caster} faces, with its foot at {@code at}. */
    public static MagnetScene wall(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, Vec3 at, int life, float power) {
        Vec3 facing = MagnetSpell.facing(caster);
        Direction ahead = Direction.getNearest(facing.x, 0, facing.z);
        Direction side = ahead.getClockWise();
        MagnetScene s = spawn(level, caster, spell, spellLevel, Kind.WALL, Vec3.atBottomCenterOf(BlockPos.containing(at)), Vec3.atLowerCornerOf(ahead.getNormal()), life, power, 0);
        int half = wallWidth(spellLevel) / 2, tall = wallHeight(spellLevel);
        List<BlockPos> order = new ArrayList<>();
        BlockPos foot = BlockPos.containing(at);
        for (int y = 0; y < tall; y++) {
            for (int k = 0; k <= 2 * half; k++) {
                int x = (k + 1) / 2 * (k % 2 == 0 ? 1 : -1);
                BlockPos column = foot.relative(side, x);
                Vec3 ground = SpellUtil.groundAt(level, Vec3.atBottomCenterOf(column), 2, 1);
                order.add(BlockPos.containing(column.getX() + .5, ground.y + .01, column.getZ() + .5).above(y));
            }
        }
        s.plates = order;
        s.entityData.set(DATA_MANY, order.size());
        CompoundTag tag = new CompoundTag();
        tag.putLongArray("p", order.stream().mapToLong(BlockPos::asLong).toArray());
        s.entityData.set(DATA_MORE, tag);
        s.enter();
        s.sound(ModSounds.MAGNET_WALL.get(), 1.8f, 1);
        return s;
    }

    /** Where the wall's plates go, in the order they come. */
    public List<BlockPos> plates() {
        return Arrays.stream(more().getLongArray("p")).mapToObj(BlockPos::of).toList();
    }

    /** When plate {@code i} is in its place. */
    public static float lands(int i) {
        return WALL_FIRST + i * WALL_EACH;
    }

    public int standing() {
        return masonry.laid().size();
    }

    /** How far the thrown wall has gone (and may go: till something solid is before it). */
    public float gone(float partialTicks) {
        return Math.min((float) end().x, Math.max(0, sinceEnding(partialTicks)) * WALL_SPEED);
    }

    private void wall(@Nullable LivingEntity caster) {
        float age = age(0);
        Direction.Axis axis = Math.abs(aim().x) > .5 ? Direction.Axis.X : Direction.Axis.Z;
        if (ending()) {
            float far = gone(0);
            wallStrikes(caster, far);
            if (far >= end().x - .01) {
                Vec3 at = position().add(aim().scale(far)).add(0, 1.4, 0);
                clang(at, 1.6f);
                discard();
            }
            return;
        }
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        while (laid < plates.size() && age >= lands(laid)) {
            BlockPos pos = plates.get(laid++);
            if (masonry.lay(server, pos, ModBlocks.IRON_PLATING.get().defaultBlockState().setValue(PlatingBlock.AXIS, axis), caster, caster != null ? caster.position() : position())) {
                dust(ParticleTypes.ELECTRIC_SPARK, Vec3.atCenterOf(pos), 3, .3, .1);
                if (laid % 3 == 1) {
                    soundAt(Vec3.atCenterOf(pos), ModSounds.MAGNET_PLATE.get(), .8f, .75f + random.nextFloat() * .3f);
                }
            }
        }
        if (age > getLife()) {
            sound(ModSounds.MAGNET_CLANG.get(), 1.4f, .5f);
            discard();
        }
    }

    /** The whole wall thrown the way it faces, foes before it. */
    public boolean throwWall() {
        if (ending() || !(level() instanceof ServerLevel server)) {
            return false;
        }
        masonry.restore(server);
        Vec3 from = position().add(0, 1.3, 0);
        HitResult hit = level().clip(new ClipContext(from, from.add(aim().scale(WALL_THROW)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        this.entityData.set(DATA_END, new Vector3f(Math.max(1, (float) hit.getLocation().distanceTo(from)), 0, 0));
        beginEnd();
        sound(ModSounds.MAGNET_HURL.get(), 2, .7f);
        SpellUtil.cameraShake(level(), position(), 8, 12);
        return true;
    }

    private void wallStrikes(@Nullable LivingEntity caster, float far) {
        Vec3 aim = aim(), side = new Vec3(-aim.z, 0, aim.x);
        double wide = wallWidth(spellLevel) / 2.0 + .3;
        Vec3 mid = position().add(aim.scale(far));
        AABB swept = new AABB(mid, mid).inflate(Math.abs(side.x) * wide + Math.abs(aim.x) * 1.3, 0, Math.abs(side.z) * wide + Math.abs(aim.z) * 1.3).expandTowards(0, wallHeight(spellLevel), 0);
        for (LivingEntity foe : level().getEntitiesOfClass(LivingEntity.class, swept, e -> e.isAlive() && !e.isSpectator() && !SpellUtil.isAlly(caster, e))) {
            if (struck.add(foe.getId())) {
                hurt(foe, power);
                effect(foe, ModEffects.MAGNETIZED, 120, 0);
                clang(heart(foe, 1), 1.3f);
            }
            // Carried along before it
            foe.setDeltaMovement(aim.scale(foe.getMaxHealth() > 150 ? .3 : 1.05).add(0, .16, 0));
            foe.hurtMarked = true;
        }
    }

    // ---------------------------------------------------------------- Magnetic Flight

    public static MagnetScene flight(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, int life) {
        MagnetScene s = spawn(level, caster, spell, spellLevel, Kind.FLIGHT, caster.position(), caster.getLookAngle(), life, 1, 0);
        s.enter();
        fly(caster, true);
        caster.setDeltaMovement(caster.getDeltaMovement().multiply(1, 0, 1).add(0, .55, 0));
        caster.hurtMarked = true;
        s.sound(ModSounds.MAGNET_LIFT.get(), 1.4f, 1);
        return s;
    }

    /** Lets {@code e} fly (or no more, set down softly if in the air). */
    public static void fly(LivingEntity e, boolean on) {
        modify(e, NeoForgeMod.CREATIVE_FLIGHT, "flight", on ? 1 : 0);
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

    private void flight(LivingEntity caster) {
        follow(caster, 0);
        caster.resetFallDistance();
        float age = age(0);
        if (ending() ? sinceEnding(0) > FLIGHT_END : age > getLife()) {
            if (ending()) {
                discard();
            } else {
                land(caster);
            }
            return;
        }
        if (age == 4 || age == 9) {
            // Again once their feet are off the ground: a player's own game stops flying for as long as they stand on it
            fly(caster, true);
        }
        if (age % 40 == 20) {
            sound(ModSounds.MAGNET_HUM.get(), .5f, 1);
        }
    }

    private void land(LivingEntity caster) {
        beginEnd();
        fly(caster, false);
        MagnetSpell.closeRecast("magnetic_flight", caster);
        sound(ModSounds.MAGNET_LIFT.get(), 1, .6f);
    }

    /** Thrown on the way they look. */
    public boolean thrust() {
        LivingEntity caster = getLivingOwner();
        if (ending() || caster == null) {
            return false;
        }
        Vec3 look = caster.getLookAngle();
        // Flight wears out what goes up faster than what goes ahead
        caster.setDeltaMovement(look.x * 2.1, look.y * 1.7, look.z * 2.1);
        caster.hurtMarked = true;
        caster.hasImpulse = true;
        this.entityData.set(DATA_AIM, look.toVector3f());
        acted();
        sound(ModSounds.MAGNET_THRUST.get(), 1.4f, 1);
        return true;
    }
}
