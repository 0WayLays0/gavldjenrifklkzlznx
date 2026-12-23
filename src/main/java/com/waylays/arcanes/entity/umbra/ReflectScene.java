package com.waylays.arcanes.entity.umbra;

import com.waylays.arcanes.entity.OwnedSummon;
import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.entity.wall.Masonry;
import com.waylays.arcanes.registry.ModBlocks;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.cosmos.Cosmos;
import com.waylays.arcanes.spells.umbra.UmbraSpell;
import com.waylays.arcanes.umbra.Abyssal;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.entity.mobs.AntiMagicSusceptible;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * The Reflection's work in the world (Void): each of its spells that is not a double of the caster ({@link DarkDouble}) is a
 * kind of this one, which works it on the server and is drawn by client/render/umbra/ReflectSceneRenderer.
 * <ul>
 * <li>{@link Kind#GRASP}: Void Grasp: black arms out of the ground, the walls, the ceiling: they seize foes and what lies
 * about, hold them up, and carry them where the caster looks.</li>
 * <li>{@link Kind#FORGE}: Abyssal Forge: a black mass before the caster, that takes the shape they choose and hardens.</li>
 * <li>{@link Kind#SHIFT}: Void Shift: a distance folded away: two doorways that are one, and round the caster no way leads
 * where it seems to.</li>
 * <li>{@link Kind#OBLIVION}: Oblivion: a globe of black that takes in magic, and keeps the things that go into it for as long
 * as it lasts.</li>
 * <li>{@link Kind#FACES}: Thousand Faces: the caster, as black as their doubles for as long as there are any.</li>
 * </ul>
 */
public class ReflectScene extends SpellEffectEntity {
    public enum Kind { GRASP, FORGE, SHIFT, OBLIVION, FACES }

    /** Void Grasp: when the arms close, how long they carry, and take to go back; how far they carry to. */
    public static final int GRASP_CLOSE = 6, CARRY = 18, BACK = 10;
    public static final float GRASP_CARRY_RANGE = 28, LIFT = .9f;
    /** Abyssal Forge: how long it waits for a shape, takes to give it, and to go. */
    public static final int FORGE_WAIT = 200, FORMING = 30, FORGE_GONE = 10;
    /** Void Shift: how high and wide its doorways are, how far round the caster ways are bent, how long it takes to shut. */
    public static final float DOOR_HALF = 1.25f, DOOR_WIDE = .68f, FIELD = 7;
    public static final int SHUT = 8;
    /** Oblivion: how long it takes to open, and to close; how many things it can keep. */
    public static final int OPENING = 12, CLOSING = 14, KEPT = 96;

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(ReflectScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(ReflectScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SIZE = SynchedEntityData.defineId(ReflectScene.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> DATA_AIM = SynchedEntityData.defineId(ReflectScene.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> DATA_CASTER = SynchedEntityData.defineId(ReflectScene.class, EntityDataSerializers.INT);
    /** When its state last changed, or it last took something in. */
    private static final EntityDataAccessor<Integer> DATA_FLASH = SynchedEntityData.defineId(ReflectScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BORN = SynchedEntityData.defineId(ReflectScene.class, EntityDataSerializers.INT);
    /** The grasp: 0 holds, 1 carries, 2 goes back. The forge: 0 waits, 1 gives shape, 2 done. The fold, the globe: 1 closing. */
    private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(ReflectScene.class, EntityDataSerializers.INT);
    /** The grasp: where it carries to. The fold: its other doorway. */
    private static final EntityDataAccessor<Vector3f> DATA_END = SynchedEntityData.defineId(ReflectScene.class, EntityDataSerializers.VECTOR3);
    /** The forge: the shape chosen. */
    private static final EntityDataAccessor<Integer> DATA_FORM = SynchedEntityData.defineId(ReflectScene.class, EntityDataSerializers.INT);
    /** The grasp: whom it holds, and from where. The fold: whom it misleads. */
    private static final EntityDataAccessor<CompoundTag> DATA_HELD = SynchedEntityData.defineId(ReflectScene.class, EntityDataSerializers.COMPOUND_TAG);

    /** Where an arm comes out: a point, and the face of the block it is on. */
    public record Root(Vec3 at, Direction face) {}

    /** What the renderer knows of one held: who, since when, from where. */
    public record Seized(int id, int since, List<Root> roots) {}

    private record Hold(Entity who, Vec3 at, int since, List<Root> roots) {}

    @Nullable
    private AbstractSpell spell;
    private int spellLevel = 1;
    private float power = 1;
    private int stateSince, taken;
    private final Map<Integer, Hold> holds = new HashMap<>();
    /** The fold: who has just gone through a doorway, and until when it lets them be. */
    private final Map<Integer, Integer> passed = new HashMap<>();
    /** The globe: what it keeps, as it was. */
    private final List<CompoundTag> kept = new ArrayList<>();
    /** The forge: what it is laying, and has laid. */
    private final Masonry masonry = new Masonry();
    private final Deque<BlockPos> toLay = new ArrayDeque<>();
    /** Loaded from a save: whatever it kept is given back at once. */
    private boolean stale;
    /** Client, the renderer's own: how high the ground is under the arms that feel about; the grip of those that held someone. */
    @Nullable
    public float[] ground;
    public final Map<Integer, Grip> grips = new HashMap<>();

    /** Client: arms on someone (or, let go, where they were): where that is, how big it was, where they come from. */
    public record Grip(Vec3 at, float wide, float high, int since, List<Root> roots) {}

    public ReflectScene(EntityType<? extends ReflectScene> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    private static ReflectScene spawn(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, Kind kind, Vec3 at, Vec3 aim, float size, int life,
                                      float power, @Nullable Vec3 end) {
        ReflectScene s = new ReflectScene(ModEntities.REFLECT_SCENE.get(), level);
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
        s.entityData.set(DATA_END, (end == null ? at : end).toVector3f());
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
        builder.define(DATA_FORM, 0);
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

    public Vec3 end() {
        return new Vec3(entityData.get(DATA_END));
    }

    public ForgeForm form() {
        return ForgeForm.of(entityData.get(DATA_FORM));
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
        stateSince = tickCount;
        flash();
    }

    public float age(float partialTicks) {
        return (float) (level().getGameTime() - entityData.get(DATA_BORN)) + partialTicks;
    }

    public float sinceFlash(float partialTicks) {
        return ((int) level().getGameTime() - entityData.get(DATA_FLASH)) + partialTicks;
    }

    private void flash() {
        entityData.set(DATA_FLASH, (int) level().getGameTime());
    }

    /** How far the globe reaches now. */
    public float radius(float partialTicks) {
        float in = Mth.clamp(age(partialTicks) / OPENING, 0, 1), k = 1 - (1 - in) * (1 - in) * (1 - in);
        if (state() == 1) {
            float out = Mth.clamp(sinceFlash(partialTicks) / CLOSING, 0, 1);
            k *= 1 - out * out;
        }
        return getSize() * k;
    }

    /** Those the grasp holds. */
    public List<Seized> seized() {
        List<Seized> out = new ArrayList<>();
        for (Tag t : entityData.get(DATA_HELD).getList("Held", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            int[] p = c.getIntArray("P");
            List<Root> roots = new ArrayList<>();
            for (int i = 0; i + 3 < p.length; i += 4) {
                roots.add(new Root(position().add(p[i] / 32d, p[i + 1] / 32d, p[i + 2] / 32d), Direction.from3DDataValue(p[i + 3])));
            }
            out.add(new Seized(c.getInt("Id"), c.getInt("Since"), roots));
        }
        return out;
    }

    /** Whether the fold leads {@code e} astray right now. */
    public boolean misleads(Entity e) {
        if (getKind() != Kind.SHIFT || isRemoved()) {
            return false;
        }
        for (int id : entityData.get(DATA_HELD).getIntArray("Ids")) {
            if (id == e.getId()) {
                return true;
            }
        }
        return false;
    }

    /** How many shots and spells the globe has taken in; how many things it keeps. */
    public int taken() {
        return taken;
    }

    public int keeps() {
        return kept.size();
    }

    public int holding() {
        return holds.size();
    }

    // ---------------------------------------------------------------- finding them

    @Nullable
    private static ReflectScene find(LivingEntity caster, Kind kind, double reach) {
        for (ReflectScene s : caster.level().getEntitiesOfClass(ReflectScene.class, caster.getBoundingBox().inflate(reach),
                s -> !s.isRemoved() && s.getKind() == kind && caster.getUUID().equals(s.getOwnerUUID()))) {
            return s;
        }
        return null;
    }

    /** Server: the arms {@code e} has out, holding still, if any. */
    @Nullable
    public static ReflectScene graspOf(LivingEntity e) {
        ReflectScene s = find(e, Kind.GRASP, 64);
        return s != null && s.state() == 0 ? s : null;
    }

    /** Server: the fold {@code e} has open, if any. */
    @Nullable
    public static ReflectScene foldOf(LivingEntity e) {
        ReflectScene s = find(e, Kind.SHIFT, 96);
        return s != null && s.state() == 0 ? s : null;
    }

    /** Server: the forge of {@code e}'s that waits for a shape, if any. */
    @Nullable
    public static ReflectScene forgeOf(LivingEntity e) {
        ReflectScene s = find(e, Kind.FORGE, 8);
        return s != null && s.state() == 0 ? s : null;
    }

    // ---------------------------------------------------------------- the work on the server

    private void sound(SoundEvent sound, float volume, float pitch) {
        soundAt(position(), sound, volume, pitch);
    }

    private void soundAt(Vec3 at, SoundEvent sound, float volume, float pitch) {
        level().playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    private List<LivingEntity> enemies(double radius, Vec3 at) {
        return SpellUtil.enemiesAround(level(), at, radius, getLivingOwner(), e -> !e.isSpectator() && !(e instanceof ArmorStand));
    }

    private boolean hurt(LivingEntity e, float amount) {
        LivingEntity caster = getLivingOwner();
        return spell != null ? DamageSources.applyDamage(e, amount, SpellUtil.damageSource(spell, this, caster)) : e.hurt(level().damageSources().magic(), amount);
    }

    private static void effect(LivingEntity e, Holder<MobEffect> effect, int ticks, int amplifier) {
        e.addEffect(new MobEffectInstance(effect, ticks, amplifier, false, false, true));
    }

    private void ink(Vec3 at, int count, double spread) {
        SpellUtil.particles(level(), ParticleTypes.SQUID_INK, at.x, at.y, at.z, count, spread, spread, spread, .02);
    }

    private void burst(Vec3 at, float size) {
        UmbraScene.spawn(level(), getLivingOwner(), null, spellLevel, UmbraScene.Kind.BURST, at, new Vec3(0, 1, 0), size, 18, 0);
    }

    private static boolean tooVast(Entity e) {
        return Cosmos.isBoss(e) || e.getBbWidth() > 3;
    }

    /** {@code way} turned by {@code degrees}, level. */
    private static Vec3 turned(Vec3 way, float degrees) {
        float a = degrees * Mth.DEG_TO_RAD, c = Mth.cos(a), s = Mth.sin(a);
        return new Vec3(way.x * c - way.z * s, way.y, way.x * s + way.z * c);
    }

    @Override
    public void tick() {
        super.tick();
        Kind kind = getKind();
        if (level().isClientSide) {
            if (kind == Kind.FACES) {
                VoidForms.shade(entityData.get(DATA_CASTER), level().getGameTime());
            }
            return;
        }
        LivingEntity caster = getLivingOwner();
        if (stale || caster == null || !caster.isAlive() || caster.level() != level()) {
            discard();
            return;
        }
        switch (kind) {
            case GRASP -> grasp(caster);
            case FORGE -> forge(caster);
            case SHIFT -> shift(caster);
            case OBLIVION -> oblivion(caster);
            case FACES -> faces(caster);
        }
    }

    /** Whatever ends it: what it kept is given back, what it laid taken up, the cast that was to follow closed. */
    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && !isRemoved() && reason.shouldDestroy()) {
            LivingEntity caster = getLivingOwner();
            switch (getKind()) {
                case OBLIVION -> giveBack();
                case FORGE -> {
                    if (level() instanceof ServerLevel server) {
                        masonry.restore(server);
                    }
                }
                case GRASP -> {
                    if (caster != null) {
                        UmbraSpell.closeRecast(ModSpells.VOID_GRASP.get(), caster);
                    }
                }
                case SHIFT -> {
                    if (caster != null) {
                        UmbraSpell.closeRecast(ModSpells.VOID_SHIFT.get(), caster);
                    }
                }
                default -> {
                }
            }
        }
        super.remove(reason);
    }

    /** Only while it has something that is not its own. */
    @Override
    public boolean shouldBeSaved() {
        return !kept.isEmpty() || !masonry.laid().isEmpty();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Kind", getKind().ordinal());
        ListTag list = new ListTag();
        list.addAll(kept);
        tag.put("Kept", list);
        CompoundTag laid = new CompoundTag();
        masonry.save(laid);
        tag.put("Laid", laid);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(DATA_KIND, tag.getInt("Kind"));
        for (Tag t : tag.getList("Kept", Tag.TAG_COMPOUND)) {
            kept.add((CompoundTag) t);
        }
        if (level() instanceof ServerLevel server) {
            masonry.load(tag.getCompound("Laid"), server);
        }
        stale = true;
    }

    // ---------------------------------------------------------------- Void Grasp

    public static ReflectScene grasp(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, Vec3 at, float radius, int life, float power) {
        ReflectScene s = spawn(level, caster, spell, spellLevel, Kind.GRASP, at, new Vec3(0, 1, 0), radius, life, power, at);
        s.sound(ModSounds.VOID_TENDRILS.get(), 2, .7f);
        s.sound(ModSounds.VOID_GRASP.get(), 2, 1);
        SpellUtil.cameraShake(level, at, 8, 14);
        return s;
    }

    /** How many foes it can hold at once. */
    public static int most(int spellLevel) {
        return 3 + spellLevel / 2;
    }

    private void grasp(LivingEntity caster) {
        int since = tickCount - stateSince;
        if (state() == 2) {
            if (since >= BACK) {
                discard();
            }
            return;
        }
        if (state() == 0 && tickCount >= GRASP_CLOSE && tickCount % 4 == GRASP_CLOSE % 4 && tickCount < getLife() - 20) {
            seize(caster);
        }
        if (state() == 1) {
            entityData.set(DATA_END, SpellUtil.aimedGround(level(), caster, GRASP_CARRY_RANGE).toVector3f());
        }
        boolean fewer = false;
        int n = 0;
        for (Iterator<Hold> it = holds.values().iterator(); it.hasNext(); ) {
            Hold h = it.next();
            Entity e = h.who;
            if (!e.isAlive() || e.level() != level() || e.distanceToSqr(this) > 48 * 48) {
                it.remove();
                fewer = true;
                continue;
            }
            boolean vast = tooVast(e);
            Vec3 at = h.at;
            if (state() == 1 && !vast) {
                // Side by side where they are carried, not one in another
                float a = n * 2.4f, r = holds.size() > 1 ? .9f : 0;
                at = end().add(Mth.cos(a) * r, 1.3, Mth.sin(a) * r);
                if (!level().noCollision(e, e.getBoundingBox().move(at.subtract(e.position())))) {
                    // Not into the wall they are carried to: before it
                    Vec3 back = caster.position().subtract(end()).multiply(1, 0, 1);
                    at = end().add(0, 1.3, 0).add(back.lengthSqr() < 1.0E-4 ? Vec3.ZERO : back.normalize().scale(.6 + e.getBbWidth() / 2));
                }
            }
            n++;
            if (!vast) {
                Vec3 pull = at.subtract(e.position()).scale(state() == 1 ? .28 : .35);
                double most = state() == 1 ? 1.9 : 1;
                pull = pull.lengthSqr() > most * most ? pull.normalize().scale(most) : pull;
                e.setDeltaMovement(pull.x, pull.y + (e.isNoGravity() ? 0 : .06), pull.z);
                e.hurtMarked = true;
                e.resetFallDistance();
            }
            if (e instanceof LivingEntity foe) {
                effect(foe, MobEffects.MOVEMENT_SLOWDOWN, 8, 5);
                if (tickCount % 10 == 0 && state() == 0) {
                    hurt(foe, power * .2f);
                    if (tickCount % 20 == 0) {
                        soundAt(foe.position(), SoundEvents.SCULK_CLICKING, .8f, .5f);
                    }
                }
            } else if (e instanceof ItemEntity item) {
                item.setPickUpDelay(6);
            }
        }
        if (fewer) {
            tellHeld();
        }
        if (state() == 1 && since >= CARRY) {
            slam();
        } else if (state() == 0 && tickCount >= getLife()) {
            letGo(caster);
        } else if (state() == 0 && tickCount % 34 == 20) {
            sound(ModSounds.VOID_TENDRILS.get(), 1, .75f);
        }
    }

    /** The arms close on the foes and the things within their reach. */
    private void seize(LivingEntity caster) {
        Vec3 heart = position().add(0, 1, 0);
        int foes = 0, things = 0;
        for (Hold h : holds.values()) {
            if (h.who instanceof LivingEntity) {
                foes++;
            } else {
                things++;
            }
        }
        List<Entity> near = new ArrayList<>(enemies(getSize(), heart));
        near.sort(Comparator.comparingDouble(e -> e.distanceToSqr(heart)));
        near.addAll(level().getEntities(this, new AABB(heart, heart).inflate(getSize()),
                e -> e.isAlive() && thing(e) && e.distanceToSqr(heart) <= getSize() * getSize()));
        boolean more = false;
        for (Entity e : near) {
            boolean living = e instanceof LivingEntity;
            if (holds.containsKey(e.getId()) || (living ? foes >= most(spellLevel) : things >= 12)) {
                continue;
            }
            if (e.isPassenger()) {
                e.stopRiding();
            }
            holds.put(e.getId(), new Hold(e, e.position().add(0, tooVast(e) ? 0 : LIFT, 0), (int) level().getGameTime(), rootsAround(e)));
            more = true;
            if (living) {
                foes++;
                hurt((LivingEntity) e, power * .5f);
                soundAt(e.position(), ModSounds.VOID_GRASP.get(), 1.1f, 1.2f + random.nextFloat() * .2f);
            } else {
                things++;
            }
            ink(e.position(), 6, .25);
        }
        if (more) {
            tellHeld();
        }
    }

    /** What is not alive and can be carried off: things dropped, boats and carts no one is in. */
    private static boolean thing(Entity e) {
        return e instanceof ItemEntity || (e instanceof Boat || e instanceof AbstractMinecart) && !e.isVehicle();
    }

    /** Where the arms that hold {@code e} come from: the ground round them, and the walls and the ceiling, if any are near. */
    private List<Root> rootsAround(Entity e) {
        Vec3 heart = e.getBoundingBox().getCenter();
        List<Root> ground = new ArrayList<>(), others = new ArrayList<>();
        float turn = random.nextFloat() * Mth.TWO_PI, out = .9f + e.getBbWidth() * .7f;
        boolean living = e instanceof LivingEntity;
        for (int i = 0; i < (living ? 3 : 1); i++) {
            float a = turn + i * Mth.TWO_PI / 3;
            Root r = root(heart.add(Mth.cos(a) * out, .3, Mth.sin(a) * out), new Vec3(0, -8, 0), e);
            if (r != null) {
                ground.add(r);
            }
        }
        if (living) {
            for (int i = 0; i < 8; i++) {
                float a = turn + i * Mth.TWO_PI / 8;
                Root r = root(heart, new Vec3(Mth.cos(a) * 6, 1.2 * random.nextFloat(), Mth.sin(a) * 6), e);
                if (r != null) {
                    others.add(r);
                }
            }
            Root above = root(heart, new Vec3(0, 7, 0), e);
            if (above != null) {
                others.add(above);
            }
            others.sort(Comparator.comparingDouble(r -> r.at.distanceToSqr(heart)));
        }
        for (Root r : others) {
            if (ground.size() < 6) {
                ground.add(r);
            }
        }
        if (ground.isEmpty()) {
            ground.add(new Root(position(), Direction.UP));
        }
        return ground;
    }

    @Nullable
    private Root root(Vec3 from, Vec3 way, Entity e) {
        BlockHitResult hit = level().clip(new ClipContext(from, from.add(way), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e));
        return hit.getType() == HitResult.Type.BLOCK && !hit.isInside() ? new Root(hit.getLocation(), hit.getDirection()) : null;
    }

    private void tellHeld() {
        ListTag list = new ListTag();
        for (Hold h : holds.values()) {
            CompoundTag c = new CompoundTag();
            c.putInt("Id", h.who.getId());
            c.putInt("Since", h.since);
            int[] p = new int[h.roots.size() * 4];
            for (int i = 0; i < h.roots.size(); i++) {
                Vec3 at = h.roots.get(i).at.subtract(position());
                p[i * 4] = (int) Math.round(at.x * 32);
                p[i * 4 + 1] = (int) Math.round(at.y * 32);
                p[i * 4 + 2] = (int) Math.round(at.z * 32);
                p[i * 4 + 3] = h.roots.get(i).face.get3DDataValue();
            }
            c.putIntArray("P", p);
            list.add(c);
        }
        CompoundTag tag = new CompoundTag();
        tag.put("Held", list);
        entityData.set(DATA_HELD, tag);
    }

    /** Cast again: all it holds is carried where the caster looks, then dashed down there. */
    public void carry(LivingEntity caster) {
        if (getKind() != Kind.GRASP || state() != 0) {
            return;
        }
        entityData.set(DATA_END, SpellUtil.aimedGround(level(), caster, GRASP_CARRY_RANGE).toVector3f());
        setState(1);
        UmbraSpell.closeRecast(ModSpells.VOID_GRASP.get(), caster);
        sound(ModSounds.VOID_TENDRILS.get(), 1.8f, 1.2f);
    }

    private void slam() {
        Vec3 at = end();
        boolean any = false;
        for (Hold h : holds.values()) {
            if (h.who instanceof LivingEntity foe) {
                hurt(foe, power);
                any = true;
            }
            if (!tooVast(h.who)) {
                h.who.setDeltaMovement(0, h.who instanceof LivingEntity ? -1.3 : 0, 0);
                h.who.hurtMarked = true;
            }
            if (h.who instanceof ItemEntity item) {
                item.setNoPickUpDelay();
            }
        }
        if (any) {
            burst(at.add(0, .4, 0), 1.7f);
            soundAt(at, ModSounds.VOID_ERASE.get(), 1.8f, .9f);
            SpellUtil.cameraShake(level(), at, 8, 14);
        }
        holds.clear();
        tellHeld();
        setState(2);
    }

    /** Its time is up: foes are let fall, things are thrown to the caster. */
    private void letGo(LivingEntity caster) {
        for (Hold h : holds.values()) {
            if (h.who instanceof ItemEntity item) {
                item.setNoPickUpDelay();
                Vec3 way = caster.getEyePosition().subtract(item.position());
                item.setDeltaMovement(way.scale(.13).add(0, .16, 0));
                item.hurtMarked = true;
            }
        }
        holds.clear();
        tellHeld();
        UmbraSpell.closeRecast(ModSpells.VOID_GRASP.get(), caster);
        setState(2);
    }

    // ---------------------------------------------------------------- Abyssal Forge

    /** A black mass before {@code caster}, waiting to be told what to be ({@link #shape}). */
    public static ReflectScene forge(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power, int life) {
        ReflectScene old = forgeOf(caster);
        if (old != null) {
            old.discard();
        }
        Vec3 way = UmbraSpell.facing(caster);
        ReflectScene s = spawn(level, caster, spell, spellLevel, Kind.FORGE, caster.position().add(way.scale(1.35)).add(0, caster.getBbHeight() * .68, 0), way, .42f, life, power, null);
        s.sound(ModSounds.VOID_FORGE.get(), 1.4f, .8f);
        return s;
    }

    /** What it is to be. */
    public void shape(ForgeForm form) {
        if (getKind() == Kind.FORGE && state() == 0) {
            entityData.set(DATA_FORM, form.ordinal());
            setState(1);
            sound(ModSounds.VOID_FORGE.get(), 1.8f, 1);
        }
    }

    private void forge(LivingEntity caster) {
        int since = tickCount - stateSince;
        if (state() < 2) {
            follow(caster, 0, .68f, -1.35f, 0);
        }
        switch (state()) {
            case 0 -> {
                if (tickCount > FORGE_WAIT) {
                    // Told nothing, it is what it is most often
                    shape(ForgeForm.BLADE);
                } else if (tickCount % 30 == 0) {
                    ink(position(), 4, .2);
                }
            }
            case 1 -> {
                if (since >= FORMING) {
                    harden(caster);
                    setState(2);
                }
            }
            default -> {
                if (level() instanceof ServerLevel server) {
                    // Two rows of three at a time, out from the caster
                    for (int i = 0; i < 3 && !toLay.isEmpty(); i++) {
                        BlockPos pos = toLay.poll();
                        if (masonry.lay(server, pos, ModBlocks.VOID_MATTER.get().defaultBlockState(), caster, caster.position())) {
                            ink(Vec3.atCenterOf(pos), 3, .3);
                        }
                    }
                }
                if (since >= (form().held() || toLay.isEmpty() && masonry.laid().isEmpty() ? FORGE_GONE : getLife())) {
                    if (!masonry.laid().isEmpty()) {
                        for (Masonry.Laid l : masonry.laid()) {
                            ink(Vec3.atCenterOf(l.pos()), 3, .3);
                        }
                        soundAt(Vec3.atCenterOf(masonry.laid().getFirst().pos()), SoundEvents.SOUL_ESCAPE.value(), 2, .5f);
                    }
                    discard();
                }
            }
        }
    }

    /** It is solid: in the caster's hand, or out before them. */
    private void harden(LivingEntity caster) {
        ForgeForm form = form();
        sound(ModSounds.VOID_HARDEN.get(), 1.6f, 1);
        ink(position(), 12, .2);
        if (form.held()) {
            if (!Abyssal.give(caster, Abyssal.make(form, level().getGameTime() + getLife(), power)) && caster instanceof ServerPlayer player) {
                player.displayClientMessage(Component.translatable("ui.arcanes_oublies.umbra.no_room"), true);
            }
            return;
        }
        Vec3 way = UmbraSpell.facing(caster), side = new Vec3(-way.z, 0, way.x);
        if (form == ForgeForm.BRIDGE) {
            Vec3 from = caster.position().subtract(0, .5, 0);
            for (int i = 1; i <= bridge(spellLevel); i++) {
                for (int w : new int[]{0, -1, 1}) {
                    lay(from.add(way.scale(i)).add(side.scale(w)));
                }
            }
        } else {
            Vec3 from = caster.position().add(way.scale(2.6)).add(0, .1, 0);
            for (int y = 0; y < 3; y++) {
                for (int w : new int[]{0, -1, 1, -2, 2}) {
                    lay(from.add(side.scale(w)).add(0, y, 0));
                }
            }
        }
    }

    private void lay(Vec3 at) {
        BlockPos pos = BlockPos.containing(at);
        if (!toLay.contains(pos)) {
            toLay.add(pos);
        }
    }

    /** How many blocks long the bridge is. */
    public static int bridge(int spellLevel) {
        return 10 + 2 * spellLevel;
    }

    /** The blocks of the void standing in the world. */
    public int laid() {
        return masonry.laid().size();
    }

    // ---------------------------------------------------------------- Void Shift

    /**
     * The distance between {@code caster} and where they look is gone: they are there, a doorway behind them, another where
     * they stood. Null (and nothing done) if there is no room for them anywhere on the way.
     */
    @Nullable
    public static ReflectScene fold(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float range, int life) {
        Vec3 from = caster.position(), to = landing(level, caster, range);
        if (to == null) {
            return null;
        }
        Vec3 way = to.subtract(from).multiply(1, 0, 1);
        way = way.lengthSqr() < .25 ? UmbraSpell.facing(caster) : way.normalize();
        // The doorway they come out of is at their back
        ReflectScene s = spawn(level, caster, spell, spellLevel, Kind.SHIFT, from, way, DOOR_HALF, life, 0, to.subtract(way.scale(.9)));
        if (caster.isPassenger()) {
            caster.stopRiding();
        }
        caster.teleportTo(to.x, to.y, to.z);
        caster.resetFallDistance();
        s.passed.put(caster.getId(), 30);
        s.sound(ModSounds.VOID_SHIFT.get(), 1.8f, 1);
        s.soundAt(to, ModSounds.VOID_SHIFT.get(), 1.8f, 1.1f);
        s.ink(from.add(0, 1, 0), 14, .3);
        return s;
    }

    /** The furthest place on the caster's look they have room to stand in. */
    @Nullable
    private static Vec3 landing(Level level, LivingEntity caster, float range) {
        Vec3 eye = caster.getEyePosition(), look = caster.getLookAngle();
        HitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        double far = hit.getType() == HitResult.Type.MISS ? range : hit.getLocation().distanceTo(eye);
        AABB body = caster.getBoundingBox().move(caster.position().scale(-1));
        for (double d = far; d >= 1.5; d -= .4) {
            Vec3 p = eye.add(look.scale(d));
            // On the ground there, standing on it, or as they were, that much further on
            for (Vec3 at : new Vec3[]{SpellUtil.groundAt(level, p, 2, Mth.ceil(caster.getBbHeight())), p, p.subtract(0, caster.getEyeHeight(), 0)}) {
                // (never up through a ceiling)
                if (at.y < p.y + .9 && level.noCollision(caster, body.move(at).deflate(.02)) && level.getWorldBorder().isWithinBounds(at.x, at.z)) {
                    return at;
                }
            }
        }
        return null;
    }

    private void shift(LivingEntity caster) {
        int since = tickCount - stateSince;
        if (state() == 1) {
            if (since >= SHUT) {
                discard();
            }
            return;
        }
        if (tickCount >= getLife() || caster.distanceToSqr(this) > 90 * 90) {
            shut(caster);
            return;
        }
        passed.values().removeIf(until -> until < tickCount);
        through(caster, position(), end(), false);
        through(caster, end(), position(), true);
        mislead(caster);
        if (tickCount % 50 == 25) {
            sound(SoundEvents.WARDEN_AMBIENT, .4f, .5f);
        }
    }

    /** Whoever steps into the doorway at {@code in} comes out of the one at {@code out}. */
    private void through(LivingEntity caster, Vec3 in, Vec3 out, boolean backwards) {
        Vec3 n = aim(), side = new Vec3(-n.z, 0, n.x);
        AABB door = new AABB(in.x - 1.2, in.y - .3, in.z - 1.2, in.x + 1.2, in.y + DOOR_HALF * 2, in.z + 1.2);
        for (Entity e : level().getEntities(this, door, e -> e.isAlive() && !e.isSpectator() && !e.isPassenger() && !e.isVehicle()
                && (e instanceof LivingEntity && !(e instanceof ArmorStand) || e instanceof ItemEntity || e instanceof Projectile))) {
            Vec3 rel = e.position().subtract(in);
            if (passed.containsKey(e.getId()) || tooVast(e) || Math.abs(rel.dot(n)) > .3 + e.getBbWidth() * .5 || Math.abs(rel.dot(side)) > DOOR_WIDE + .1) {
                continue;
            }
            Vec3 way = n.scale(backwards ? -1 : 1), at = out.add(way.scale(1.1 + e.getBbWidth() * .5)).add(0, Mth.clamp(rel.y, 0, 1.4), 0);
            if (!level().noCollision(e, e.getBoundingBox().move(at.subtract(e.position())).deflate(.05))) {
                at = out.add(0, .05, 0);
            }
            boolean astray = e != caster && !SpellUtil.isAlly(caster, e) && !(e instanceof ItemEntity);
            ink(e.getBoundingBox().getCenter(), 8, .2);
            e.teleportTo(at.x, at.y, at.z);
            e.resetFallDistance();
            if (astray) {
                // They come out facing some other way than they went in
                float turn = 90 + random.nextFloat() * 180;
                e.setDeltaMovement(turned(e.getDeltaMovement(), turn));
                if (e instanceof ServerPlayer player) {
                    player.connection.teleport(at.x, at.y, at.z, player.getYRot() + turn, player.getXRot());
                } else {
                    e.setYRot(e.getYRot() + turn);
                }
                e.hurtMarked = true;
            }
            passed.put(e.getId(), tickCount + 25);
            soundAt(at, ModSounds.VOID_SHIFT.get(), .9f, 1.4f);
            ink(at.add(0, .8, 0), 8, .2);
        }
    }

    /** Round the caster, the way to them does not lead to them: foes go by, what is shot at them turns aside. */
    private void mislead(LivingEntity caster) {
        Vec3 heart = caster.getBoundingBox().getCenter();
        List<Integer> astray = new ArrayList<>();
        for (LivingEntity e : enemies(FIELD, heart)) {
            if (tooVast(e)) {
                continue;
            }
            astray.add(e.getId());
            if (e instanceof Player) {
                // Worked out where their steps are: on their own client (client/render/umbra/UmbraClient)
                continue;
            }
            Vec3 in = heart.subtract(e.position()).multiply(1, 0, 1), v = e.getDeltaMovement();
            if (in.lengthSqr() < .04) {
                continue;
            }
            in = in.normalize();
            double nearing = Math.max(0, v.x * in.x + v.z * in.z);
            Vec3 by = turned(in, e.getId() % 2 == 0 ? 90 : -90).scale(.085);
            e.setDeltaMovement(v.x - in.x * nearing * .85 + by.x, v.y, v.z - in.z * nearing * .85 + by.z);
            e.hasImpulse = true;
        }
        for (Projectile shot : level().getEntitiesOfClass(Projectile.class, new AABB(heart, heart).inflate(FIELD))) {
            Entity by = shot.getOwner();
            if (by == caster || by != null && SpellUtil.isAlly(caster, by) || shot.getDeltaMovement().lengthSqr() < .01) {
                continue;
            }
            shot.setDeltaMovement(turned(shot.getDeltaMovement(), shot.getId() % 2 == 0 ? 32 : -32));
            shot.hurtMarked = true;
        }
        int[] now = astray.stream().mapToInt(Integer::intValue).toArray();
        if (!Arrays.equals(now, entityData.get(DATA_HELD).getIntArray("Ids"))) {
            CompoundTag tag = new CompoundTag();
            tag.putIntArray("Ids", now);
            entityData.set(DATA_HELD, tag);
        }
    }

    /** Cast again: the caster is back where they came from, and the fold shuts. */
    public void goBack(LivingEntity caster) {
        if (getKind() != Kind.SHIFT || state() != 0) {
            return;
        }
        ink(caster.position().add(0, 1, 0), 12, .3);
        if (caster.isPassenger()) {
            caster.stopRiding();
        }
        soundAt(caster.position(), ModSounds.VOID_SHIFT.get(), 1.4f, .85f);
        caster.teleportTo(getX(), getY(), getZ());
        caster.resetFallDistance();
        sound(ModSounds.VOID_SHIFT.get(), 1.6f, .8f);
        shut(caster);
    }

    private void shut(LivingEntity caster) {
        entityData.set(DATA_HELD, new CompoundTag());
        setState(1);
        UmbraSpell.closeRecast(ModSpells.VOID_SHIFT.get(), caster);
    }

    // ---------------------------------------------------------------- Oblivion

    public static ReflectScene oblivion(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, Vec3 at, float radius, int life) {
        ReflectScene s = spawn(level, caster, spell, spellLevel, Kind.OBLIVION, at, new Vec3(0, 1, 0), radius, life, 0, null);
        s.sound(ModSounds.VOID_OBLIVION.get(), 3, 1);
        SpellUtil.cameraShake(level, at, 10, radius + 10);
        return s;
    }

    private void oblivion(LivingEntity caster) {
        if (state() == 1) {
            if (tickCount - stateSince >= CLOSING) {
                discard();
            }
            return;
        }
        if (tickCount >= getLife()) {
            setState(1);
            sound(ModSounds.VOID_OBLIVION.get(), 2, 1.4f);
            return;
        }
        double r = radius(0);
        Vec3 heart = position();
        boolean took = false;
        for (Entity e : level().getEntities(this, new AABB(heart, heart).inflate(r), e -> !e.isRemoved())) {
            Vec3 c = e.getBoundingBox().getCenter();
            if (c.distanceToSqr(heart) > r * r) {
                continue;
            }
            if (e instanceof Projectile shot) {
                Entity by = shot.getOwner();
                if (by != caster && (by == null || !SpellUtil.isAlly(caster, by))) {
                    ink(c, 5, .1);
                    shot.discard();
                    taken++;
                    took = true;
                }
            } else if (thing(e)) {
                took |= keep(e);
            } else if (e instanceof OwnedSummon called && !ours(e, caster)) {
                called.dismissSummon();
                ink(c, 8, .3);
                taken++;
                took = true;
            } else if (e instanceof AntiMagicSusceptible magic && !ours(e, caster)) {
                // As a counterspell undoes it
                magic.onAntiMagic(MagicData.getPlayerMagicData(caster));
                ink(c, 8, .3);
                taken++;
                took = true;
            }
        }
        for (LivingEntity e : enemies(r, heart)) {
            effect(e, ModEffects.SILENCE, 12, 0);
            if (e instanceof Player) {
                effect(e, MobEffects.DARKNESS, 45, 0);
            }
            if (tickCount % 20 == 0) {
                took |= drink(e, caster);
            }
        }
        if (took) {
            flash();
            sound(ModSounds.VOID_ERASE.get(), .5f, 1.6f);
        }
        if (tickCount % 60 == 30) {
            sound(SoundEvents.WARDEN_AMBIENT, .8f, .5f);
        }
    }

    /** Whether {@code e} is the caster's work, or a friend's. */
    private static boolean ours(Entity e, LivingEntity caster) {
        if (e instanceof OwnedSummon || e instanceof LivingEntity) {
            return SpellUtil.isAlly(caster, e);
        }
        if (e instanceof TraceableEntity t && t.getOwner() != null) {
            return SpellUtil.isAlly(caster, t.getOwner());
        }
        if (e instanceof SpellEffectEntity s) {
            return caster.getUUID().equals(s.getOwnerUUID()) || s.getOwner() != null && SpellUtil.isAlly(caster, s.getOwner());
        }
        // Whatever keeps its owner to itself writes them down
        CompoundTag tag = e.saveWithoutId(new CompoundTag());
        return tag.hasUUID("Owner") && caster.getUUID().equals(tag.getUUID("Owner"));
    }

    /** A blessing on {@code e} is taken from them, and is mana for the caster. */
    private boolean drink(LivingEntity e, LivingEntity caster) {
        for (MobEffectInstance i : List.copyOf(e.getActiveEffects())) {
            if (i.getEffect().value().isBeneficial() && !i.isInfiniteDuration()) {
                e.removeEffect(i.getEffect());
                ink(e.getBoundingBox().getCenter(), 6, .3);
                taken++;
                if (caster instanceof ServerPlayer player) {
                    MagicData data = MagicData.getPlayerMagicData(player);
                    data.addMana(Math.max(0, Math.min(25, (float) player.getAttributeValue(AttributeRegistry.MAX_MANA) - data.getMana())));
                }
                return true;
            }
        }
        return false;
    }

    /** {@code e} is gone from the world, for as long as this lasts. */
    private boolean keep(Entity e) {
        CompoundTag tag = new CompoundTag();
        if (kept.size() >= KEPT || !e.save(tag)) {
            return false;
        }
        ink(e.position(), 4, .15);
        kept.add(tag);
        // Not destroyed: what a cart carries stays in it, and comes back with it
        e.remove(RemovalReason.CHANGED_DIMENSION);
        return true;
    }

    /** All it kept is back where it was. */
    private void giveBack() {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        List<CompoundTag> all = List.copyOf(kept);
        kept.clear();
        for (CompoundTag tag : all) {
            Entity e = EntityType.loadEntityRecursive(tag, server, x -> x);
            if (e != null) {
                if (!server.tryAddFreshEntityWithPassengers(e)) {
                    // Its name is taken (it is never to be lost for that)
                    e.setUUID(Mth.createInsecureUUID(random));
                    server.addFreshEntity(e);
                }
                ink(e.position().add(0, .2, 0), 5, .15);
            }
        }
    }

    // ---------------------------------------------------------------- Thousand Faces

    /** {@code caster} goes as black as their doubles, for {@code life} ticks at most. */
    public static ReflectScene faceless(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, int life) {
        return spawn(level, caster, spell, spellLevel, Kind.FACES, caster.position(), new Vec3(0, 1, 0), 1, life, 0, null);
    }

    private void faces(LivingEntity caster) {
        follow(caster, 0);
        if (tickCount >= getLife() || tickCount > 10 && tickCount % 5 == 0 && DarkDouble.of(caster, DarkDouble.Role.FACE).isEmpty()) {
            discard();
        }
    }
}
