package com.waylays.arcanes.entity.steam;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.cosmos.Cosmos;
import com.waylays.arcanes.spells.steam.SteamSpell;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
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
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * The machines of Arcane Steampunk at work. Each spell is a kind of this scene: its renderer draws the kind, it does the
 * kind's work as it ticks.
 * <ul>
 * <li>{@link Kind#ARM}: an arm of violet enamel and gold in place of the caster's own (Arcane Prosthesis), its hand one of
 * the {@link ArmForm forms} chosen on its panel, till it is folded away.</li>
 * <li>{@link Kind#AEGIS}: a shield of meshed wheels before the caster (Clockwork Aegis), wound up by each blow it stops,
 * till it is let loose.</li>
 * <li>{@link Kind#SAW}: a wheel off that shield, thrown spinning through all in its way.</li>
 * <li>{@link Kind#CIRCUIT}: pylons planted one by one (Runic Circuit), up to three, each of which strikes with lightning
 * whoever comes near it.</li>
 * <li>{@link Kind#HARNESS}: four long jointed arms on the caster's back (Gearwright's Harness), at their bearer's command: they
 * push, seize and throw, carry them off the ground from wall to wall ({@link Stilts}), hold a tome open before them; by
 * themselves they catch what is shot at them. Each thing they do winds them up.</li>
 * <li>{@link Kind#COGWALK}: wheels that turn up under the caster's feet wherever they step in the air (Cogwalk).</li>
 * <li>{@link Kind#MACHINE}: a floor of great meshed wheels come up out of the ground, that carries foes round into its rams
 * (The Great Machine), till its heart runs away and it blows apart.</li>
 * </ul>
 */
public class SteamScene extends SpellEffectEntity {
    public enum Kind { ARM, AEGIS, SAW, CIRCUIT, HARNESS, COGWALK, MACHINE }

    /** The arm: how long it takes to come together and to fold away, and its hand to change. */
    public static final int ARM_MAKING = 16, ARM_FOLDING = 12, ARM_TURNING = 9;
    /** The laser's reach; the lamp's; how far the pincer runs out, and how long it holds; the spring's. */
    public static final float LASER_RANGE = 40, LAMP_REACH = 4.6f, PINCER_RANGE = 16, SPRING_REACH = 5.5f;
    public static final int PINCER_HOLD = 100;
    /** How long the cannon is armed and charged before it fires, and how many times the arm's power its shot is. */
    public static final int CANNON_CHARGE = 30;
    public static final float CANNON_FORCE = 2;
    /** How long the lamp's swing takes to land; how long it burns whoever it is broken on. */
    public static final int LAMP_SWING = 3, LAMP_BURNS = 160;
    /** How many keys, in the right order, open the claw for whoever is in it. */
    public static final int ESCAPE_KEYS = 7;
    /** What each use of the arm costs in mana. */
    public static final int ARM_COST = 6;
    /** The aegis: how long it takes to come together; how far round it covers (a cosine); how much of the spell's power it can take before it lets loose. */
    public static final int AEGIS_MAKING = 8;
    public static final float AEGIS_COVER = .2f, AEGIS_HOLDS = 3;
    public static final int SAW_LIFE = 18;
    public static final float SAW_SPEED = 1.05f;
    /** The circuit: how many pylons it has, how often each strikes; how far from the first they may be, where their stones are, how far they strike. */
    public static final int PYLONS = 3, PYLON_EVERY = 20;
    public static final float PYLON_TALL = 2.5f;
    public static final float PYLON_APART = 24, PYLON_STONE = 2.05f, PYLON_REACH = 9;
    /** The harness: how far it looks after its bearer by itself, how far it pushes, how far it seizes; how tight it can be wound. */
    public static final float HARNESS_REACH = 4.8f, HARNESS_PUSH = 8, HARNESS_SEIZE = 16;
    public static final int WOUND = 10;
    /** How long its tome lies open at the same place, and how many openings it has. */
    public static final int PAGE_EVERY = 160, OPENINGS = 4;
    /** The machine: how long it takes to come up, its size, where its rams are, how often one strikes, how long it runs away before it blows. */
    public static final int MACHINE_RISING = 24, RAM_EVERY = 9, RAMS = 6, MACHINE_END = 30;
    public static final float MACHINE_R = 9, RAM_AT = 5.9f, RAM_R = 2.1f;

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(SteamScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(SteamScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BORN = SynchedEntityData.defineId(SteamScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_CASTER = SynchedEntityData.defineId(SteamScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TARGET = SynchedEntityData.defineId(SteamScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> DATA_AIM = SynchedEntityData.defineId(SteamScene.class, EntityDataSerializers.VECTOR3);
    /** The arm: where its laser, its claw or its spring last went. */
    private static final EntityDataAccessor<Vector3f> DATA_END = SynchedEntityData.defineId(SteamScene.class, EntityDataSerializers.VECTOR3);
    /** The arm: its form, and the one before (form + 8 * before). */
    private static final EntityDataAccessor<Integer> DATA_FORM = SynchedEntityData.defineId(SteamScene.class, EntityDataSerializers.INT);
    /** When its form last changed; when it last acted, and how many times it has; when it began to end (0: not yet). */
    private static final EntityDataAccessor<Integer> DATA_CHANGED = SynchedEntityData.defineId(SteamScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ACTED = SynchedEntityData.defineId(SteamScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_COUNT = SynchedEntityData.defineId(SteamScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ENDING = SynchedEntityData.defineId(SteamScene.class, EntityDataSerializers.INT);
    /** The arm: when its cannon began to charge (0: it is not); when it last fired; when its lamp was last broken. */
    private static final EntityDataAccessor<Integer> DATA_CHARGE = SynchedEntityData.defineId(SteamScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_FIRED = SynchedEntityData.defineId(SteamScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BROKEN = SynchedEntityData.defineId(SteamScene.class, EntityDataSerializers.INT);
    /** The keys that open the claw, two bits each (0 ahead, 1 left, 2 back, 3 right), and how many have been found (from bit 16); -1: it holds no one. */
    private static final EntityDataAccessor<Integer> DATA_KEYS = SynchedEntityData.defineId(SteamScene.class, EntityDataSerializers.INT);
    /** The harness: since when it carries its bearer, since when its tome is open before them; less than 0: since when no longer; 0: it never did. */
    private static final EntityDataAccessor<Integer> DATA_LIFTED = SynchedEntityData.defineId(SteamScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_READ = SynchedEntityData.defineId(SteamScene.class, EntityDataSerializers.INT);
    /** How tightly it is wound (0 to 1): the aegis, the harness. */
    private static final EntityDataAccessor<Float> DATA_WOUND = SynchedEntityData.defineId(SteamScene.class, EntityDataSerializers.FLOAT);
    /** The pylons; what each of the harness's arms last did; when each ram last struck. */
    private static final EntityDataAccessor<CompoundTag> DATA_MORE = SynchedEntityData.defineId(SteamScene.class, EntityDataSerializers.COMPOUND_TAG);

    @Nullable
    private AbstractSpell spell;
    private int spellLevel = 1;
    private float power = 1;
    /** The arm: when its hand may be used again, since when the pincer holds, how long the fall after a spring's leap is soft. */
    private long readyAt;
    private int heldFor, soft;
    /** The arm: whom its lamp is coming down on, and in how many ticks; where the light it sheds is. */
    @Nullable
    private LivingEntity under;
    private int falling;
    @Nullable
    private BlockPos glow;
    /** The aegis: what it has stopped. The harness: when each arm may act again (the third: catch something; the fourth: turn a page), and when one did last. */
    private float stopped;
    private final int[] rest = new int[4];
    private int lastDeed;
    private final Set<Integer> struck = new HashSet<>();

    /** Client: a wheel under a step ({@code at}), come up at {@code born} (game time), turned by {@code turn}. */
    public record Step(Vec3 at, long born, float turn) {}

    public final List<Step> steps = new ArrayList<>();
    /** Client: what each arm of the harness holds on to as it carries its bearer. */
    public final Stilts.Foot[] feet = {new Stilts.Foot(), new Stilts.Foot(), new Stilts.Foot(), new Stilts.Foot()};

    public SteamScene(EntityType<? extends SteamScene> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static SteamScene spawn(Level level, @Nullable LivingEntity caster, @Nullable AbstractSpell spell, int spellLevel, Kind kind, Vec3 at, Vec3 aim, int life, float power) {
        SteamScene s = new SteamScene(ModEntities.STEAM_SCENE.get(), level);
        s.setOwner(caster);
        s.spell = spell;
        s.spellLevel = spellLevel;
        s.power = power;
        s.entityData.set(DATA_KIND, kind.ordinal());
        s.entityData.set(DATA_LIFE, life);
        s.entityData.set(DATA_BORN, (int) level.getGameTime());
        s.entityData.set(DATA_CASTER, caster == null ? -1 : caster.getId());
        s.entityData.set(DATA_AIM, (aim.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : aim.normalize()).toVector3f());
        s.moveTo(at.x, at.y, at.z, 0, 0);
        level.addFreshEntity(s);
        return s;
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
        builder.define(DATA_FORM, 0);
        builder.define(DATA_CHANGED, -1000);
        builder.define(DATA_ACTED, -1000);
        builder.define(DATA_COUNT, 0);
        builder.define(DATA_ENDING, 0);
        builder.define(DATA_CHARGE, 0);
        builder.define(DATA_FIRED, -1000);
        builder.define(DATA_BROKEN, -1000);
        builder.define(DATA_KEYS, -1);
        builder.define(DATA_LIFTED, 0);
        builder.define(DATA_READ, 0);
        builder.define(DATA_WOUND, 0f);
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

    @Nullable
    private LivingEntity living(int id) {
        return id >= 0 && level().getEntity(id) instanceof LivingEntity e ? e : null;
    }

    @Nullable
    public LivingEntity caster() {
        return living(this.entityData.get(DATA_CASTER));
    }

    /** The one the pincer holds. */
    @Nullable
    public Entity target() {
        int id = this.entityData.get(DATA_TARGET);
        return id >= 0 ? level().getEntity(id) : null;
    }

    private void setTarget(@Nullable Entity e) {
        this.entityData.set(DATA_TARGET, e == null ? -1 : e.getId());
    }

    private float since(EntityDataAccessor<Integer> when, float partialTicks) {
        return ((int) level().getGameTime() - this.entityData.get(when)) + partialTicks;
    }

    /** Ticks since it came (the same on every side), with the partial tick. */
    public float age(float partialTicks) {
        return since(DATA_BORN, partialTicks);
    }

    public float sinceChange(float partialTicks) {
        return since(DATA_CHANGED, partialTicks);
    }

    public float sinceAct(float partialTicks) {
        return since(DATA_ACTED, partialTicks);
    }

    /** How many times it has acted (the harness: how many leaves of its tome have been turned). */
    public int acts() {
        return this.entityData.get(DATA_COUNT);
    }

    /** Ticks since it began to end; less than 0: it has not. */
    public float sinceEnding(float partialTicks) {
        return this.entityData.get(DATA_ENDING) == 0 ? -1 : since(DATA_ENDING, partialTicks);
    }

    public boolean ending() {
        return this.entityData.get(DATA_ENDING) != 0;
    }

    public ArmForm form() {
        return ArmForm.of(this.entityData.get(DATA_FORM) & 7);
    }

    public ArmForm formBefore() {
        return ArmForm.of(this.entityData.get(DATA_FORM) >> 3);
    }

    /** The cannon is being armed. */
    public boolean charging() {
        return this.entityData.get(DATA_CHARGE) != 0;
    }

    /** Ticks since it began to be armed; less than 0: it is not. */
    public float sinceCharge(float partialTicks) {
        return charging() ? since(DATA_CHARGE, partialTicks) : -1;
    }

    public float sinceFired(float partialTicks) {
        return since(DATA_FIRED, partialTicks);
    }

    /** Ticks since the lamp was last broken on someone. */
    public float sinceBroken(float partialTicks) {
        return since(DATA_BROKEN, partialTicks);
    }

    /** Ticks before the hand can do again what tires it as {@code form} (0: it can): the cannon cools, the lamp mends. The same on every side. */
    public int readyIn(ArmForm form) {
        return switch (form) {
            case CANNON -> Math.max(0, form.cooldown() - (int) sinceFired(0));
            case LAMP -> Math.max(0, form.cooldown() - (int) sinceBroken(0));
            default -> 0;
        };
    }

    /** The {@code i}th of the keys that open the claw: 0 ahead, 1 left, 2 back, 3 right. */
    public int key(int i) {
        return this.entityData.get(DATA_KEYS) >> 2 * i & 3;
    }

    /** How many of them have been found; less than 0: the claw holds no one. */
    public int found() {
        int keys = this.entityData.get(DATA_KEYS);
        return keys < 0 ? -1 : keys >> 16;
    }

    /** How many are found once {@code key} is pressed, {@code found} being so far: one more, or one fewer if it is the wrong one. */
    public int pressed(int found, int key) {
        return key == key(found) ? found + 1 : Math.max(0, found - 1);
    }

    /** Ticks since what the claw holds was seized. */
    public float sinceSeized(float partialTicks) {
        return getKind() == Kind.HARNESS ? sincePart(1, partialTicks) : sinceAct(partialTicks);
    }

    public float wound() {
        return this.entityData.get(DATA_WOUND);
    }

    /** Whether the harness carries its bearer. */
    public boolean lifted() {
        return this.entityData.get(DATA_LIFTED) > 0 && !ending();
    }

    /** How far it has taken them up (0 to 1). */
    public float lifted(float partialTicks) {
        return turned(DATA_LIFTED, partialTicks, 10);
    }

    /** Whether its tome is open before its bearer. */
    public boolean reading() {
        return this.entityData.get(DATA_READ) > 0 && !ending();
    }

    public float reading(float partialTicks) {
        return turned(DATA_READ, partialTicks, 12);
    }

    private float turned(EntityDataAccessor<Integer> when, float partialTicks, float ticks) {
        int at = this.entityData.get(when);
        float k = at == 0 ? 1 : Mth.clamp(((int) level().getGameTime() - Math.abs(at) + partialTicks) / ticks, 0, 1);
        return at > 0 ? k : 1 - k;
    }

    private void turn(EntityDataAccessor<Integer> when, boolean on) {
        if (this.entityData.get(when) > 0 != on) {
            int now = Math.max(1, (int) level().getGameTime());
            this.entityData.set(when, on ? now : -now);
        }
    }

    private CompoundTag more() {
        return this.entityData.get(DATA_MORE);
    }

    private void more(CompoundTag tag) {
        this.entityData.set(DATA_MORE, tag);
    }

    /** The circuit's pylons, in the order they were planted (their feet). */
    public List<Vec3> pylons() {
        CompoundTag t = more();
        List<Vec3> out = new ArrayList<>();
        for (int i = 0; i < t.getInt("n"); i++) {
            out.add(new Vec3(t.getDouble("x" + i), t.getDouble("y" + i), t.getDouble("z" + i)));
        }
        return out;
    }

    /** Ticks since pylon {@code i} was planted; since ram {@code i} struck; since arm {@code i} of the harness acted. */
    public float sincePart(int i, float partialTicks) {
        CompoundTag t = more();
        return t.contains("t" + i) ? ((int) level().getGameTime() - t.getInt("t" + i)) + partialTicks : 10000;
    }

    /** Where arm {@code i} of the harness last reached. */
    public Vec3 reached(int i) {
        CompoundTag t = more();
        return new Vec3(t.getDouble("x" + i), t.getDouble("y" + i), t.getDouble("z" + i));
    }

    private void part(int i, Vec3 at) {
        CompoundTag t = more().copy();
        t.putInt("t" + i, (int) level().getGameTime());
        t.putDouble("x" + i, at.x);
        t.putDouble("y" + i, at.y);
        t.putDouble("z" + i, at.z);
        t.putInt("n", Math.max(t.getInt("n"), i + 1));
        more(t);
    }

    /** Whether arm {@code i} of the harness last reached out to seize (its claw open), not to push. */
    public boolean seizing(int i) {
        return more().getBoolean("g" + i);
    }

    private void reach(int i, Vec3 at, boolean seizing) {
        part(i, at);
        CompoundTag t = more().copy();
        t.putBoolean("g" + i, seizing);
        more(t);
    }

    /** Where ram {@code i} of the machine stands, from its middle. */
    public static Vec3 ram(int i) {
        double a = i * Math.PI * 2 / RAMS;
        return new Vec3(Math.cos(a) * RAM_AT, 0, Math.sin(a) * RAM_AT);
    }

    // ---------------------------------------------------------------- finding them

    @Nullable
    private static SteamScene find(LivingEntity caster, Kind kind, double reach) {
        for (SteamScene s : caster.level().getEntitiesOfClass(SteamScene.class, caster.getBoundingBox().inflate(reach),
                s -> !s.isRemoved() && s.getKind() == kind && !s.ending() && caster.getUUID().equals(s.getOwnerUUID()))) {
            return s;
        }
        return null;
    }

    /** Server: the arcane arm {@code e} has (not one already folding away), if any. */
    @Nullable
    public static SteamScene armOf(LivingEntity e) {
        return find(e, Kind.ARM, 6);
    }

    @Nullable
    public static SteamScene aegisOf(LivingEntity e) {
        return find(e, Kind.AEGIS, 6);
    }

    @Nullable
    public static SteamScene cogwalkOf(LivingEntity e) {
        return find(e, Kind.COGWALK, 6);
    }

    @Nullable
    public static SteamScene harnessOf(LivingEntity e) {
        return find(e, Kind.HARNESS, 6);
    }

    /** Server: the circuit {@code e} has begun and not closed, if one more pylon at {@code at} can reach its last. */
    @Nullable
    public static SteamScene openCircuit(LivingEntity e, Vec3 at) {
        SteamScene s = find(e, Kind.CIRCUIT, 64);
        if (s == null) {
            return null;
        }
        List<Vec3> p = s.pylons();
        return p.size() < PYLONS && p.get(0).distanceTo(at) <= PYLON_APART ? s : null;
    }

    // ---------------------------------------------------------------- the work on the server

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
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

    private void acted() {
        this.entityData.set(DATA_ACTED, (int) level().getGameTime());
        this.entityData.set(DATA_COUNT, acts() + 1);
    }

    private void beginEnd() {
        if (!ending()) {
            this.entityData.set(DATA_ENDING, (int) level().getGameTime());
        }
    }

    /** Thrown hard along {@code way}, whoever steers them. */
    private static void fling(Entity e, Vec3 way) {
        fling(e, way, .8);
    }

    /** As {@link #fling(Entity, Vec3)}, {@code footing} being how much standing firm counts for (0: nothing). */
    private static void fling(Entity e, Vec3 way, double footing) {
        double hold = e instanceof LivingEntity l ? 1 - footing * Math.min(1, l.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)) : 1;
        e.setDeltaMovement(way.scale(hold));
        e.hurtMarked = true;
        e.hasImpulse = true;
    }

    private static void modify(LivingEntity e, Holder<Attribute> attribute, String name, double amount, AttributeModifier.Operation how) {
        AttributeInstance at = e.getAttribute(attribute);
        if (at != null) {
            var id = ArcanesOublies.id("steam." + name);
            AttributeModifier now = at.getModifier(id);
            if (amount == 0) {
                at.removeModifier(id);
            } else if (now == null || now.amount() != amount) {
                at.addOrUpdateTransientModifier(new AttributeModifier(id, amount, how));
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
        if (caster == null || !caster.isAlive() || caster.level() != level()) {
            discard();
            return;
        }
        switch (kind) {
            case ARM -> arm(caster);
            case AEGIS -> aegis(caster);
            case SAW -> saw();
            case CIRCUIT -> circuit(caster);
            case HARNESS -> harness(caster);
            case COGWALK -> cogwalk(caster);
            case MACHINE -> machine();
        }
    }

    private void clientTick(Kind kind) {
        LivingEntity caster = caster();
        if (caster == null) {
            return;
        }
        long now = level().getGameTime();
        if (target() != null && found() >= 0) {
            SteamForms.seized(target().getId(), getId(), now);
        }
        if (kind == Kind.ARM) {
            SteamForms.mark(caster.getId(), getId(), now);
        } else if (kind == Kind.HARNESS) {
            SteamForms.worn(caster.getId(), getId(), now);
            boolean up = lifted();
            Stilts.walk(caster, feet, new boolean[]{up && sincePart(0, 0) > 9, up && sincePart(1, 0) > 9 && target() == null, up, up && !reading()});
        } else if (kind == Kind.COGWALK) {
            steps.removeIf(s -> now - s.born > 26);
            boolean aloft = !caster.isInWater() && !caster.isPassenger() && !caster.isShiftKeyDown() && Math.abs(caster.getY() - caster.yo) < .06
                    && level().noCollision(caster, caster.getBoundingBox().move(0, -.12, 0));
            if (aloft && !ending()) {
                Vec3 at = caster.position();
                Step last = steps.isEmpty() ? null : steps.get(steps.size() - 1);
                if (last == null || last.at.distanceToSqr(at) > .8 || now - last.born > 14) {
                    steps.add(new Step(at, now, random.nextFloat() * 6));
                    level().playLocalSound(at.x, at.y, at.z, ModSounds.STEAM_COG.get(), SoundSource.PLAYERS, .35f, .9f + random.nextFloat() * .3f, false);
                }
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && !isRemoved()) {
            if (glow != null && reason.shouldDestroy()) {
                LamplightBlock.clear(level(), glow);
                glow = null;
            }
            LivingEntity caster = getLivingOwner();
            if (caster != null) {
                switch (getKind()) {
                    case ARM -> {
                        strengthen(caster, false);
                        brace(caster, false);
                        SteamSpell.closeRecast("arcane_prosthesis", caster);
                    }
                    case AEGIS -> SteamSpell.closeRecast("clockwork_aegis", caster);
                    case HARNESS -> {
                        quicken(caster, 0);
                        SteamSpell.closeRecast("gearwrights_harness", caster);
                    }
                    case COGWALK -> {
                        caster.removeEffect(ModEffects.COGWALK);
                        SteamSpell.closeRecast("cogwalk", caster);
                    }
                    default -> {
                    }
                }
            }
        }
        super.remove(reason);
    }

    // ---------------------------------------------------------------- Arcane Prosthesis

    /** The strength of it, whatever its hand is: heavier blows, and stone gives way faster. */
    private static void strengthen(LivingEntity caster, boolean on) {
        modify(caster, Attributes.ATTACK_DAMAGE, "arm.strength", on ? 4 : 0, AttributeModifier.Operation.ADD_VALUE);
        modify(caster, Attributes.BLOCK_BREAK_SPEED, "arm.breaking", on ? .6 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    /** Braced behind the cannon while it is armed: they hardly walk. */
    private static void brace(LivingEntity caster, boolean on) {
        modify(caster, Attributes.MOVEMENT_SPEED, "arm.brace", on ? -.5 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    private void arm(LivingEntity caster) {
        follow(caster, 0, .75f, 0, 0);
        shine(caster);
        if (tickCount == 1) {
            sound(ModSounds.STEAM_ASSEMBLE.get(), 1.4f, 1);
        }
        soften(caster);
        if (ending()) {
            if (sinceEnding(0) >= ARM_FOLDING) {
                discard();
            }
            return;
        }
        if (tickCount >= getLife()) {
            fold();
            return;
        }
        strengthen(caster, true);
        Entity held = target();
        if (held != null) {
            hold(caster, held);
        } else if (heldFor > 0) {
            letGo();
        }
        if (charging()) {
            armed(caster);
        }
        if (under != null && --falling <= 0) {
            LivingEntity e = under;
            under = null;
            smash(caster, e);
        }
        if (caster instanceof Mob mob && mob.getTarget() != null && tickCount >= ARM_MAKING && !mob.isNoAi()) {
            // A creature chooses for itself: the cannon from afar; at hand the lamp, or the spring while that one mends
            double d = mob.distanceTo(mob.getTarget());
            if (d < LASER_RANGE * .7 && mob.hasLineOfSight(mob.getTarget())) {
                mob.lookAt(mob.getTarget(), 60, 60);
                boolean near = d < LAMP_REACH - .8;
                if (!charging() && under == null && (near || d > LAMP_REACH && readyIn(ArmForm.CANNON) == 0)) {
                    turnInto(!near ? ArmForm.CANNON : readyIn(ArmForm.LAMP) == 0 || sinceBroken(0) < 20 ? ArmForm.LAMP : ArmForm.SPRING);
                    act();
                }
            }
        }
    }

    /** The end of a leap it gave them does not hurt. */
    private void soften(LivingEntity caster) {
        if (soft > 0) {
            soft--;
            caster.resetFallDistance();
            if (caster.onGround() && soft < 100) {
                soft = 0;
            }
        }
    }

    /** It folds away into nothing. */
    public void fold() {
        letGo();
        beginEnd();
        LivingEntity caster = getLivingOwner();
        if (caster != null) {
            strengthen(caster, false);
            disarm(caster);
        }
        sound(ModSounds.STEAM_FOLD.get(), 1.2f, 1);
    }

    /** Its hand becomes {@code form}. */
    public void turnInto(ArmForm form) {
        if (getKind() != Kind.ARM || ending() || form == form()) {
            return;
        }
        letGo();
        under = null;
        if (getLivingOwner() != null) {
            disarm(getLivingOwner());
        }
        this.entityData.set(DATA_FORM, form.ordinal() | form().ordinal() << 3);
        this.entityData.set(DATA_CHANGED, (int) level().getGameTime());
        readyAt = Math.max(readyAt, level().getGameTime() + ARM_TURNING);
        sound(ModSounds.STEAM_TURN.get(), 1, form == ArmForm.HAND ? .9f : 1.05f);
    }

    /** The hand used, once: whatever it is now. False if it could not be (still busy, still cooling or mending, no mana left). */
    public boolean act() {
        LivingEntity caster = getLivingOwner();
        ArmForm form = form();
        if (getKind() != Kind.ARM || ending() || caster == null || form == ArmForm.HAND || level().getGameTime() < readyAt || tickCount < ARM_MAKING / 2
                || charging() || under != null || readyIn(form) > 0) {
            return false;
        }
        Vec3 eye = caster.getEyePosition(), look = caster.getLookAngle();
        LivingEntity struck = null;
        if (form == ArmForm.LAMP) {
            struck = before(caster, eye, look, LAMP_REACH);
            if (struck == null) {
                // No one there: it is only waved about, and stays whole
                readyAt = level().getGameTime() + 10;
                this.entityData.set(DATA_AIM, look.toVector3f());
                acted();
                sound(SoundEvents.PLAYER_ATTACK_SWEEP, .5f, .7f);
                return true;
            }
        }
        if (caster instanceof ServerPlayer player && !player.getAbilities().instabuild) {
            MagicData data = MagicData.getPlayerMagicData(player);
            if (data.getMana() < ARM_COST) {
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("ui.arcanes_oublies.steam.no_mana"), true);
                return false;
            }
            data.addMana(-ARM_COST);
        }
        readyAt = level().getGameTime() + (form == ArmForm.CANNON || form == ArmForm.LAMP ? 10 : form.cooldown());
        switch (form) {
            case CANNON -> {
                // It fires by itself once it is armed: see armed()
                this.entityData.set(DATA_CHARGE, (int) level().getGameTime());
                brace(caster, true);
                sound(ModSounds.STEAM_CHARGE.get(), 1.6f, 1);
                return true;
            }
            case LAMP -> {
                this.entityData.set(DATA_AIM, look.toVector3f());
                under = struck;
                falling = LAMP_SWING;
                sound(SoundEvents.PLAYER_ATTACK_SWEEP, .8f, .6f);
            }
            case PINCER -> pinch(caster, eye, look);
            case SPRING -> spring(caster, eye, look);
            default -> {
            }
        }
        acted();
        return true;
    }

    // ---- the cannon

    /** The cannon armed for nothing: its charge is lost. */
    private void disarm(LivingEntity caster) {
        if (charging()) {
            this.entityData.set(DATA_CHARGE, 0);
            readyAt = Math.max(readyAt, level().getGameTime() + 20);
            sound(ModSounds.STEAM_FOLD.get(), .7f, 1.4f);
        }
        brace(caster, false);
    }

    /** The cannon being armed: its light gathers; then it fires where they look at that moment. */
    private void armed(LivingEntity caster) {
        if (form() != ArmForm.CANNON || caster instanceof ServerPlayer && !caster.getMainHandItem().isEmpty()) {
            disarm(caster);
            return;
        }
        brace(caster, true);
        if (sinceCharge(0) < CANNON_CHARGE) {
            return;
        }
        this.entityData.set(DATA_CHARGE, 0);
        this.entityData.set(DATA_FIRED, (int) level().getGameTime());
        brace(caster, false);
        Vec3 look = caster.getLookAngle();
        laser(caster, caster.getEyePosition(), look);
        acted();
        // It kicks
        fling(caster, caster.getDeltaMovement().add(look.scale(-.5)));
    }

    private BlockHitResult blockAhead(LivingEntity caster, Vec3 eye, Vec3 look, double range) {
        return level().clip(new ClipContext(eye, eye.add(look.scale(range)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, caster));
    }

    private void laser(LivingEntity caster, Vec3 eye, Vec3 look) {
        BlockHitResult block = level().clip(new ClipContext(eye, eye.add(look.scale(LASER_RANGE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        Vec3 end = block.getLocation();
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(1), e -> e.isAlive() && !e.isSpectator() && !SpellUtil.isAlly(caster, e))) {
            AABB body = e.getBoundingBox().inflate(.35);
            if (body.contains(eye) || body.clip(eye, end).isPresent()) {
                if (hurt(e, power * CANNON_FORCE)) {
                    e.setRemainingFireTicks(Math.max(e.getRemainingFireTicks(), 100));
                }
                dust(ParticleTypes.ELECTRIC_SPARK, e.getBoundingBox().getCenter(), 10, .25, .25);
            }
        }
        this.entityData.set(DATA_END, end.toVector3f());
        sound(ModSounds.STEAM_LASER.get(), 2.6f, .85f + random.nextFloat() * .08f);
        sound(SoundEvents.GENERIC_EXPLODE.value(), .7f, 1.5f);
        if (block.getType() != HitResult.Type.MISS) {
            dust(ParticleTypes.ELECTRIC_SPARK, end, 40, .3, .6);
            dust(ParticleTypes.LARGE_SMOKE, end, 14, .25, .05);
            dust(ParticleTypes.LAVA, end, 6, .15, 0);
            soundAt(end, SoundEvents.GENERIC_EXPLODE.value(), .9f, 1.3f);
            SpellUtil.cameraShake(level(), end, 8, 8);
        }
        SpellUtil.cameraShake(level(), eye, 9, 7);
    }

    // ---- the lamp

    /** The one they look at within {@code reach} (of the lamp, of the harness), if any. */
    @Nullable
    private LivingEntity before(LivingEntity caster, Vec3 eye, Vec3 look, float reach) {
        Vec3 end = level().clip(new ClipContext(eye, eye.add(look.scale(reach)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster)).getLocation();
        LivingEntity best = null;
        double nearest = Double.MAX_VALUE;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(1), e -> e.isAlive() && !e.isSpectator() && !SpellUtil.isAlly(caster, e))) {
            AABB body = e.getBoundingBox().inflate(.35);
            double d = body.contains(eye) ? 0 : body.clip(eye, end).map(eye::distanceToSqr).orElse(Double.MAX_VALUE);
            if (d < nearest) {
                nearest = d;
                best = e;
            }
        }
        return best;
    }

    /** The lantern comes down on {@code e} and breaks there: it burns them, and is out till it has mended. */
    private void smash(LivingEntity caster, LivingEntity e) {
        if (form() != ArmForm.LAMP || !e.isAlive() || e.level() != level() || e.distanceTo(caster) > LAMP_REACH + 2.5) {
            return;
        }
        Vec3 look = caster.getLookAngle(), at = e.getEyePosition().subtract(look.scale(e.getBbWidth() * .5)).subtract(0, e.getBbHeight() * .1, 0);
        this.entityData.set(DATA_BROKEN, (int) level().getGameTime());
        this.entityData.set(DATA_END, at.toVector3f());
        hurt(e, power * .8f);
        e.setRemainingFireTicks(Math.max(e.getRemainingFireTicks(), LAMP_BURNS));
        e.knockback(.4, -look.x, -look.z);
        dust(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()), at, 40, .25, .2);
        dust(ParticleTypes.FLAME, at, 40, .25, .12);
        dust(ParticleTypes.LAVA, at, 8, .2, 0);
        dust(ParticleTypes.LARGE_SMOKE, at, 10, .25, .04);
        soundAt(at, ModSounds.STEAM_SMASH.get(), 1.6f, .95f + random.nextFloat() * .1f);
        SpellUtil.cameraShake(level(), at, 5, 5);
    }

    /** Whether the lamp is whole and lit, in the hand of one who has nothing else in it. */
    public boolean alight() {
        LivingEntity caster = level().isClientSide ? caster() : getLivingOwner();
        return getKind() == Kind.ARM && !ending() && !isRemoved() && form() == ArmForm.LAMP && readyIn(ArmForm.LAMP) == 0 && sinceChange(0) >= ARM_TURNING
                && caster != null && caster.getMainHandItem().isEmpty();
    }

    /** The light it sheds goes with them: a block of light where the lantern is, or as near as there is air. */
    private void shine(LivingEntity caster) {
        if (tickCount % 2 != 0) {
            return;
        }
        BlockPos want = null;
        if (alight()) {
            Vec3 eye = caster.getEyePosition();
            for (Vec3 at : new Vec3[]{eye.add(caster.getLookAngle().multiply(.7, 0, .7)).add(0, .7, 0), eye.add(0, .7, 0), eye, caster.position().add(0, .3, 0)}) {
                BlockPos pos = BlockPos.containing(at);
                if (level().isLoaded(pos) && (level().getBlockState(pos).isAir() || LamplightBlock.at(level(), pos))) {
                    want = pos;
                    break;
                }
            }
            if (readyIn(ArmForm.LAMP) == 0 && sinceBroken(0) < ArmForm.LAMP.cooldown() + 2) {
                sound(SoundEvents.FLINTANDSTEEL_USE, .8f, 1.2f);
            }
        }
        BlockPos old = glow;
        glow = want;
        if (want != null && !LamplightBlock.at(level(), want)) {
            LamplightBlock.light(level(), want);
        }
        if (old != null && !old.equals(want)) {
            LamplightBlock.clear(level(), old);
        }
    }

    /** Whether a lamp sheds its light from {@code pos}. */
    static boolean lights(Level level, BlockPos pos) {
        return !level.getEntitiesOfClass(SteamScene.class, new AABB(pos).inflate(4), s -> pos.equals(s.glow) && s.alight()).isEmpty();
    }

    // ---- the pincer

    private void pinch(LivingEntity caster, Vec3 eye, Vec3 look) {
        Entity held = target();
        if (held != null) {
            launch(caster, held, eye, look);
            return;
        }
        if (seize(caster, eye, look, PINCER_RANGE) == null) {
            workFromAfar(caster, eye, look);
        }
    }

    /** What the claw holds is thrown. */
    private void launch(LivingEntity caster, Entity held, Vec3 eye, Vec3 look) {
        letGo();
        this.entityData.set(DATA_END, eye.add(look.scale(3)).toVector3f());
        if (held instanceof LivingEntity e && !SpellUtil.isAlly(caster, e)) {
            hurt(e, power * .5f);
        }
        // Lifted off its feet, even one who stands firm goes far
        fling(held, look.scale(1.9).add(0, .28, 0), .35);
        sound(ModSounds.STEAM_SPRING.get(), 1, 1.2f);
    }

    /** The claw run out at what they look at: it seizes a creature, brings back what lies about, hauls them to what is too great for it. What it reached, if anything. */
    @Nullable
    private Entity seize(LivingEntity caster, Vec3 eye, Vec3 look, float range) {
        Vec3 end = level().clip(new ClipContext(eye, eye.add(look.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster)).getLocation();
        Entity best = null;
        double nearest = Double.MAX_VALUE;
        for (Entity e : level().getEntities(caster, new AABB(eye, end).inflate(1), e -> e.isAlive() && !e.isSpectator() && (e instanceof LivingEntity || e instanceof ItemEntity))) {
            Optional<Vec3> at = e.getBoundingBox().inflate(e instanceof ItemEntity ? .5 : .4).clip(eye, end);
            double d = e.getBoundingBox().inflate(.4).contains(eye) ? 0 : at.map(eye::distanceToSqr).orElse(Double.MAX_VALUE);
            if (d < nearest) {
                nearest = d;
                best = e;
            }
        }
        sound(ModSounds.STEAM_PINCER.get(), 1.2f, 1);
        if (best == null) {
            this.entityData.set(DATA_END, end.toVector3f());
            return null;
        }
        this.entityData.set(DATA_END, best.getBoundingBox().getCenter().toVector3f());
        if (best instanceof ItemEntity item) {
            // What lies about is brought to hand
            Vec3 way = eye.subtract(0, .5, 0).subtract(item.position());
            item.setNoPickUpDelay();
            fling(item, way.scale(.16).add(0, .18, 0));
            return best;
        }
        LivingEntity e = (LivingEntity) best;
        if (!SpellUtil.isAlly(caster, e)) {
            hurt(e, power * .4f);
        }
        if (Cosmos.isBoss(e) || e.getBbWidth() > 3) {
            // Too great to be lifted: it is the caster who is hauled to it
            fling(caster, e.getBoundingBox().getCenter().subtract(eye).normalize().scale(1.5).add(0, .25, 0));
            soft = 120;
            return best;
        }
        if (e.isAlive()) {
            e.stopRiding();
            setTarget(e);
            heldFor = 1;
            // The way out of it: keys in a row, never the same one twice running
            int keys = 0;
            for (int i = 0, last = -1; i < ESCAPE_KEYS; i++) {
                last = last < 0 ? random.nextInt(4) : last + 1 + random.nextInt(3) & 3;
                keys |= last << 2 * i;
            }
            this.entityData.set(DATA_KEYS, keys);
        }
        return best;
    }

    /** With no one there to seize, the claw works what is made to be worked by a hand: levers, buttons, doors. */
    private void workFromAfar(LivingEntity caster, Vec3 eye, Vec3 look) {
        BlockHitResult hit = blockAhead(caster, eye, look, PINCER_RANGE);
        if (hit.getType() != HitResult.Type.BLOCK || !(caster instanceof ServerPlayer player)) {
            return;
        }
        BlockPos pos = hit.getBlockPos();
        BlockState state = level().getBlockState(pos);
        if (state.is(Blocks.LEVER) || state.is(BlockTags.BUTTONS) || state.is(BlockTags.DOORS) || state.is(BlockTags.TRAPDOORS) || state.is(BlockTags.FENCE_GATES)) {
            // As if they stood before it: whatever forbids them to use it there forbids it here
            player.gameMode.useItemOn(player, level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
            this.entityData.set(DATA_END, hit.getLocation().toVector3f());
        }
    }

    /** The one in the claw is kept before the caster, wherever they look, and squeezed. */
    private void hold(LivingEntity caster, Entity held) {
        heldFor++;
        if (!held.isAlive() || heldFor > PINCER_HOLD || held.level() != level() || held.distanceToSqr(caster) > 30 * 30 || getKind() == Kind.ARM && form() != ArmForm.PINCER) {
            letGo();
            return;
        }
        Vec3 look = caster.getLookAngle();
        Vec3 place = caster.getEyePosition().add(look.scale((getKind() == Kind.HARNESS ? 3.6 : 2.6) + held.getBbWidth() * .6)).subtract(0, held.getBbHeight() * .5, 0);
        BlockHitResult wall = level().clip(new ClipContext(caster.getEyePosition(), place.add(0, held.getBbHeight() * .5, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        if (wall.getType() != HitResult.Type.MISS) {
            place = wall.getLocation().subtract(look.scale(held.getBbWidth() * .5)).subtract(0, held.getBbHeight() * .5, 0);
        }
        Vec3 pull = place.subtract(held.position()).scale(.45);
        held.setDeltaMovement(pull.lengthSqr() > 1.6 * 1.6 ? pull.normalize().scale(1.6) : pull);
        held.hurtMarked = true;
        held.resetFallDistance();
        this.entityData.set(DATA_END, held.getBoundingBox().getCenter().toVector3f());
        if (held instanceof LivingEntity e) {
            effect(e, MobEffects.MOVEMENT_SLOWDOWN, 10, 3);
            if (heldFor % 20 == 0 && !SpellUtil.isAlly(caster, e)) {
                hurt(e, power * .15f);
                soundAt(e.position(), SoundEvents.CHAIN_PLACE, .8f, .6f);
            }
        }
    }

    private void letGo() {
        heldFor = 0;
        if (target() != null) {
            setTarget(null);
        }
        this.entityData.set(DATA_KEYS, -1);
    }

    /** Whoever is in the claw works at it: {@code key} pressed. True once it has opened. */
    public boolean struggle(LivingEntity who, int key) {
        if (getKind() != Kind.ARM && getKind() != Kind.HARNESS || found() < 0 || target() != who) {
            return false;
        }
        int before = found(), now = pressed(before, key & 3);
        soundAt(who.position(), now > before ? ModSounds.STEAM_COG.get() : ModSounds.STEAM_CLANG.get(), .6f, now > before ? .8f + .1f * now : .7f);
        if (now < ESCAPE_KEYS) {
            this.entityData.set(DATA_KEYS, this.entityData.get(DATA_KEYS) & 0xFFFF | now << 16);
            return false;
        }
        letGo();
        readyAt = level().getGameTime() + 60;
        rest[1] = tickCount + 60;
        who.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        LivingEntity caster = getLivingOwner();
        if (caster != null) {
            Vec3 away = who.position().subtract(caster.position()).multiply(1, 0, 1);
            fling(who, away.normalize().scale(.8).add(0, .32, 0), 0);
        }
        dust(ParticleTypes.ELECTRIC_SPARK, who.getBoundingBox().getCenter(), 24, .35, .4);
        soundAt(who.position(), ModSounds.STEAM_SPRING.get(), 1.1f, 1.4f);
        return true;
    }

    /** The arm (or the harness) whose claw {@code e} is in, if any. */
    @Nullable
    public static SteamScene holding(LivingEntity e) {
        for (SteamScene s : e.level().getEntitiesOfClass(SteamScene.class, e.getBoundingBox().inflate(32), s -> !s.isRemoved() && s.found() >= 0 && s.target() == e)) {
            return s;
        }
        return null;
    }

    // ---- the spring

    private void spring(LivingEntity caster, Vec3 eye, Vec3 look) {
        this.entityData.set(DATA_AIM, look.toVector3f());
        boolean hit = false;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(SPRING_REACH), e -> e != caster && e.isAlive() && !e.isSpectator())) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double near = to.length() - e.getBbWidth() * .5;
            if (near <= SPRING_REACH && (near < .6 || to.normalize().dot(look) > .8) && !SpellUtil.isAlly(caster, e)) {
                // It only sends them away: not a scratch
                fling(e, look.scale(2.3).add(0, .42, 0));
                dust(ParticleTypes.CLOUD, e.getBoundingBox().getCenter(), 8, .3, .1);
                hit = true;
            }
        }
        Vec3 end = eye.add(look.scale(SPRING_REACH));
        BlockHitResult wall = level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        if (!hit && wall.getType() != HitResult.Type.MISS) {
            // Against the ground or a wall, it is the caster who is sent off
            fling(caster, look.scale(-1.35).add(0, .15, 0));
            soft = 160;
            dust(ParticleTypes.CLOUD, wall.getLocation(), 14, .3, .12);
        }
        this.entityData.set(DATA_END, wall.getLocation().toVector3f());
        sound(ModSounds.STEAM_SPRING.get(), 1.5f, .95f + random.nextFloat() * .1f);
        SpellUtil.cameraShake(level(), eye, 4, 5);
    }

    // ---------------------------------------------------------------- Clockwork Aegis

    private void aegis(LivingEntity caster) {
        follow(caster, 0, .55f, 0, 0);
        if (tickCount == 1) {
            sound(ModSounds.STEAM_ASSEMBLE.get(), 1.4f, .85f);
        }
        if (ending()) {
            if (sinceEnding(0) >= 6) {
                discard();
            }
            return;
        }
        if (tickCount >= getLife()) {
            loose();
        }
    }

    /** Whether it stands between its caster and {@code from}. */
    public boolean covers(LivingEntity caster, Vec3 from) {
        Vec3 to = from.subtract(caster.getEyePosition()), look = caster.getLookAngle();
        return getKind() == Kind.AEGIS && !ending() && age(0) >= AEGIS_MAKING / 2f && to.lengthSqr() > 1.0E-4 && to.normalize().dot(look) >= AEGIS_COVER;
    }

    /** A blow of {@code amount} stopped: it winds the wheels. */
    public void stop(float amount) {
        stopped += amount;
        float full = Math.max(1, power * AEGIS_HOLDS);
        this.entityData.set(DATA_WOUND, Math.min(1, stopped / full));
        acted();
        sound(ModSounds.STEAM_CLANG.get(), 1.2f, .8f + .5f * wound());
        LivingEntity caster = getLivingOwner();
        if (caster != null) {
            dust(ParticleTypes.ELECTRIC_SPARK, caster.getEyePosition().add(caster.getLookAngle().scale(1.5)), 8, .4, .2);
        }
        if (stopped >= full) {
            // Wound as tight as it goes
            loose();
        }
    }

    /** All it has taken given back: its wheels thrown forward, the harder for it. */
    public void loose() {
        LivingEntity caster = getLivingOwner();
        if (ending() || caster == null) {
            return;
        }
        beginEnd();
        Vec3 look = caster.getLookAngle(), from = caster.getEyePosition().add(look.scale(1.4)).subtract(0, .35, 0);
        float each = power * .5f + Math.min(stopped, power * AEGIS_HOLDS) * .5f;
        for (int i = -1; i <= 1; i++) {
            SteamScene saw = spawn(level(), caster, spell, spellLevel, Kind.SAW, from, look.yRot(-i * .3f), SAW_LIFE, each);
            saw.entityData.set(DATA_COUNT, i + 1);
            saw.entityData.set(DATA_WOUND, wound());
        }
        sound(ModSounds.STEAM_SPRING.get(), 1.6f, .8f);
        SpellUtil.cameraShake(level(), from, 6, 6);
    }

    private void saw() {
        Vec3 a = position(), b = a.add(aim().scale(SAW_SPEED));
        if (tickCount > getLife()) {
            discard();
            return;
        }
        LivingEntity caster = getLivingOwner();
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(a, b).inflate(1.1), e -> e.isAlive() && !e.isSpectator() && !SpellUtil.isAlly(caster, e))) {
            if (struck.add(e.getId())) {
                e.invulnerableTime = 0;
                hurt(e, power);
                e.knockback(.7, -aim().x, -aim().z);
                dust(ParticleTypes.CRIT, e.getBoundingBox().getCenter(), 8, .3, .3);
            }
        }
        HitResult wall = level().clip(new ClipContext(a, b.add(aim().scale(.6)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (wall.getType() != HitResult.Type.MISS) {
            dust(ParticleTypes.ELECTRIC_SPARK, wall.getLocation(), 14, .3, .3);
            sound(ModSounds.STEAM_CLANG.get(), 1, .7f);
            discard();
            return;
        }
        setPos(b.x, b.y, b.z);
    }

    // ---------------------------------------------------------------- Runic Circuit

    /** One more pylon, at {@code at}. */
    public void plant(Vec3 at, int life) {
        int n = pylons().size();
        part(n, at);
        this.entityData.set(DATA_LIFE, tickCount + life);
        soundAt(at, ModSounds.STEAM_PYLON.get(), 1.5f, 1 + .12f * n);
        dust(ParticleTypes.CLOUD, at.add(0, .2, 0), 14, .4, .05);
        if (n + 1 == PYLONS) {
            LivingEntity caster = getLivingOwner();
            if (caster != null) {
                SteamSpell.closeRecast("runic_circuit", caster);
            }
        }
    }

    private void circuit(LivingEntity caster) {
        List<Vec3> p = pylons();
        if (ending()) {
            if (sinceEnding(0) >= 14) {
                discard();
            }
            return;
        }
        if (p.isEmpty()) {
            return;
        }
        if (tickCount >= getLife()) {
            beginEnd();
            sound(ModSounds.STEAM_FOLD.get(), 1.4f, .8f);
            return;
        }
        for (int i = 0; i < p.size(); i++) {
            // Each in its turn, once it has risen
            if ((tickCount + i * 7) % PYLON_EVERY == 0 && sincePart(i, 0) >= 12) {
                strike(caster, i, p.get(i).add(0, PYLON_STONE, 0));
            }
        }
        if (tickCount % 40 == 1) {
            soundAt(p.get(p.size() - 1), SoundEvents.BEACON_AMBIENT, .7f, 1.5f);
        }
    }

    /** Pylon {@code i} strikes the foe nearest to it, and one more beside that one. */
    private void strike(LivingEntity caster, int i, Vec3 stone) {
        List<LivingEntity> near = level().getEntitiesOfClass(LivingEntity.class, new AABB(stone, stone).inflate(PYLON_REACH), e -> e.isAlive() && !e.isSpectator()
                && !SpellUtil.isAlly(caster, e) && e.getBoundingBox().getCenter().distanceTo(stone) <= PYLON_REACH
                && level().clip(new ClipContext(stone, e.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS);
        if (near.isEmpty()) {
            return;
        }
        near.sort(Comparator.comparingDouble(e -> e.distanceToSqr(stone)));
        LivingEntity first = near.get(0), second = null;
        for (LivingEntity e : near) {
            if (e != first && e.distanceTo(first) <= 4) {
                second = e;
                break;
            }
        }
        for (LivingEntity e : second == null ? List.of(first) : List.of(first, second)) {
            hurt(e, power * .55f);
            effect(e, MobEffects.MOVEMENT_SLOWDOWN, 15, 2);
            dust(ParticleTypes.ELECTRIC_SPARK, e.getBoundingBox().getCenter(), 14, .3, .3);
        }
        CompoundTag t = more().copy();
        t.putInt("s" + i, (int) level().getGameTime());
        t.putIntArray("h" + i, second == null ? new int[]{first.getId()} : new int[]{first.getId(), second.getId()});
        more(t);
        soundAt(stone, ModSounds.STEAM_ARC.get(), 1.3f, .95f + random.nextFloat() * .15f);
    }

    /** Whom pylon {@code i} struck last. */
    public int[] struckBy(int i) {
        return more().getIntArray("h" + i);
    }

    /** Ticks since pylon {@code i} last struck. */
    public float sinceStrike(int i, float partialTicks) {
        CompoundTag t = more();
        return t.contains("s" + i) ? ((int) level().getGameTime() - t.getInt("s" + i)) + partialTicks : 10000;
    }

    private static void give(ServerPlayer player, float mana) {
        MagicData data = MagicData.getPlayerMagicData(player);
        float max = (float) player.getAttributeValue(AttributeRegistry.MAX_MANA);
        if (data.getMana() < max) {
            data.addMana(Math.min(mana, max - data.getMana()));
        }
    }

    // ---------------------------------------------------------------- Gearwright's Harness

    /** Wound {@code turns} turns, it hurries its bearer too. */
    private static void quicken(LivingEntity caster, int turns) {
        modify(caster, Attributes.ATTACK_SPEED, "harness.attack", turns * .03, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        modify(caster, Attributes.MOVEMENT_SPEED, "harness.speed", turns * .02, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    private void harness(LivingEntity caster) {
        follow(caster, 0, .7f, 0, 0);
        soften(caster);
        if (tickCount == 1) {
            sound(ModSounds.STEAM_ASSEMBLE.get(), 1.6f, .75f);
        }
        if (ending()) {
            if (sinceEnding(0) >= ARM_FOLDING) {
                discard();
            }
            return;
        }
        if (tickCount >= getLife()) {
            stow();
            return;
        }
        int turns = Math.round(wound() * WOUND);
        if (turns > 0 && tickCount - lastDeed > 60) {
            // Left idle, it runs down
            lastDeed = tickCount - 30;
            wind(--turns);
        }
        quicken(caster, turns);
        if (lifted()) {
            carry(caster);
        }
        Entity held = target();
        if (held != null) {
            hold(caster, held);
        } else if (heldFor > 0) {
            letGo();
        }
        if (tickCount < ARM_MAKING) {
            return;
        }
        Vec3 heart = caster.position().add(0, caster.getBbHeight() * .6, 0);
        if (!(caster instanceof Player)) {
            strikeNear(caster, heart, turns);
        }
        // What is shot at them is caught by a free arm, and thrown back
        if (tickCount >= rest[2]) {
            for (Projectile shot : level().getEntitiesOfClass(Projectile.class, new AABB(heart, heart).inflate(HARNESS_REACH))) {
                Entity by = shot.getOwner();
                Vec3 to = heart.subtract(shot.position());
                if (by == null || by == caster || SpellUtil.isAlly(caster, by) || shot.getDeltaMovement().dot(to) <= 0) {
                    continue;
                }
                rest[2] = tickCount + Math.max(6, 18 - turns);
                reach(target() == null && tickCount >= rest[1] ? 1 : 0, shot.position(), true);
                double speed = Math.max(.8, shot.getDeltaMovement().length());
                shot.setOwner(caster);
                shot.setDeltaMovement(by.getBoundingBox().getCenter().subtract(shot.position()).normalize().scale(speed));
                shot.hurtMarked = true;
                soundAt(shot.position(), ModSounds.STEAM_CLANG.get(), 1, 1.3f);
                deed();
                break;
            }
        }
        if (reading()) {
            // The pages turn, slowly enough to be read, and what is read there comes back as mana
            if (tickCount >= rest[3]) {
                rest[3] = tickCount + PAGE_EVERY;
                part(3, heart);
                this.entityData.set(DATA_COUNT, acts() + 1);
                soundAt(heart, SoundEvents.BOOK_PAGE_TURN, .9f, .95f + random.nextFloat() * .1f);
            }
            if (tickCount % 10 == 0 && caster instanceof ServerPlayer player) {
                give(player, 4 + .4f * turns);
            }
        }
    }

    /** On a creature's back it works by itself: two arms strike, each at whoever is nearest that the other has not just struck. */
    private void strikeNear(LivingEntity caster, Vec3 heart, int turns) {
        for (int i = 0; i < 2; i++) {
            if (tickCount < rest[i]) {
                continue;
            }
            List<LivingEntity> near = enemies(HARNESS_REACH, heart);
            near.removeIf(e -> !caster.hasLineOfSight(e));
            if (near.isEmpty()) {
                continue;
            }
            near.sort(Comparator.comparingDouble(e -> e.distanceToSqr(caster)));
            LivingEntity e = near.get(Math.min(i, near.size() - 1));
            rest[i] = tickCount + Math.max(9, 26 - Math.round(turns * 1.5f)) + (i == 0 ? 0 : 3);
            rest[1 - i] = Math.max(rest[1 - i], tickCount + 6);
            Vec3 at = e.getBoundingBox().getCenter();
            reach(i, at, false);
            hurt(e, power * .45f);
            e.knockback(.25, caster.getX() - e.getX(), caster.getZ() - e.getZ());
            soundAt(at, ModSounds.STEAM_PUNCH.get(), .9f, .9f + .3f * wound() + random.nextFloat() * .1f);
            deed();
        }
    }

    /** Whether the harness is out and does what {@code caster} tells it. */
    private boolean obeys(@Nullable LivingEntity caster) {
        return getKind() == Kind.HARNESS && !ending() && caster != null && tickCount >= ARM_MAKING;
    }

    /** An arm thrown out where they look: whoever it meets is sent flying. What one of them holds is thrown instead. */
    public boolean push() {
        LivingEntity caster = getLivingOwner();
        if (!obeys(caster)) {
            return false;
        }
        Vec3 eye = caster.getEyePosition(), look = caster.getLookAngle();
        Entity held = target();
        if (held != null) {
            launch(caster, held, eye, look);
            reach(1, eye.add(look.scale(5)), false);
            rest[0] = rest[1] = tickCount + 10;
            deed();
            return true;
        }
        int i = rest[0] <= rest[1] ? 0 : 1, turns = Math.round(wound() * WOUND);
        if (tickCount < rest[i]) {
            return false;
        }
        rest[i] = tickCount + Math.max(8, 16 - turns);
        rest[1 - i] = Math.max(rest[1 - i], tickCount + 5);
        LivingEntity first = before(caster, eye, look, HARNESS_PUSH);
        BlockHitResult wall = level().clip(new ClipContext(eye, eye.add(look.scale(HARNESS_PUSH)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        Vec3 at = first != null ? first.getBoundingBox().getCenter() : wall.getLocation();
        reach(i, at, false);
        boolean hit = false;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(1.7), e -> e != caster && e.isAlive() && !e.isSpectator() && !SpellUtil.isAlly(caster, e))) {
            hurt(e, power * .45f);
            fling(e, look.scale(1.75).add(0, .38, 0), .6);
            dust(ParticleTypes.CLOUD, e.getBoundingBox().getCenter(), 10, .3, .12);
            hit = true;
        }
        if (hit) {
            deed();
            soundAt(at, ModSounds.STEAM_PUNCH.get(), 1.3f, .85f + .2f * wound());
            SpellUtil.cameraShake(level(), at, 5, 5);
        } else if (wall.getType() != HitResult.Type.MISS) {
            soundAt(at, ModSounds.STEAM_CLANG.get(), .9f, .7f);
            dust(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, level().getBlockState(wall.getBlockPos())), at, 16, .25, .1);
        } else {
            sound(ModSounds.STEAM_SPRING.get(), .6f, 1.5f);
        }
        return true;
    }

    /** An arm run out where they look: it seizes who is there and keeps them before its bearer; once more, it lets go. */
    public boolean grab() {
        LivingEntity caster = getLivingOwner();
        if (!obeys(caster)) {
            return false;
        }
        Entity held = target();
        if (held != null) {
            letGo();
            reach(1, held.getBoundingBox().getCenter(), true);
            rest[1] = tickCount + 12;
            sound(ModSounds.STEAM_PINCER.get(), .9f, 1.3f);
            return true;
        }
        if (tickCount < rest[1]) {
            return false;
        }
        rest[1] = tickCount + 14;
        Entity met = seize(caster, caster.getEyePosition(), caster.getLookAngle(), HARNESS_SEIZE);
        reach(1, end(), true);
        if (met != null) {
            deed();
        }
        return true;
    }

    /** Taken up off the ground by its arms; set down again. */
    public boolean lift() {
        LivingEntity caster = getLivingOwner();
        if (!obeys(caster)) {
            return false;
        }
        boolean up = !lifted();
        turn(DATA_LIFTED, up);
        if (up) {
            caster.stopRiding();
        } else {
            soft = 200;
        }
        sound(ModSounds.STEAM_SPRING.get(), 1, up ? .75f : 1.1f);
        sound(ModSounds.STEAM_TURN.get(), 1, up ? .8f : 1);
        return true;
    }

    private void carry(LivingEntity caster) {
        caster.resetFallDistance();
        soft = 200;
        if (caster instanceof ServerPlayer player) {
            // Not flying: the server is not to throw them out for it
            player.connection.aboveGroundTickCount = 0;
        } else {
            Vec3 v = Stilts.velocity(caster, caster.getDeltaMovement(), 0, 0, false, false);
            if (v != null) {
                caster.setDeltaMovement(v);
            }
        }
    }

    /** Its tome opened before their eyes. */
    public void read() {
        turn(DATA_READ, true);
        rest[3] = tickCount + PAGE_EVERY;
        this.entityData.set(DATA_COUNT, 0);
        sound(SoundEvents.BOOK_PAGE_TURN, 1.2f, .7f);
        sound(ModSounds.STEAM_TURN.get(), .8f, 1.2f);
    }

    /** The arms drawn in, the tome shut, whoever they carry set down. */
    public void stow() {
        if (ending()) {
            return;
        }
        letGo();
        turn(DATA_LIFTED, false);
        turn(DATA_READ, false);
        beginEnd();
        LivingEntity caster = getLivingOwner();
        if (caster != null) {
            quicken(caster, 0);
            if (!caster.onGround()) {
                effect(caster, MobEffects.SLOW_FALLING, 60, 0);
            }
            SteamSpell.closeRecast("gearwrights_harness", caster);
        }
        sound(ModSounds.STEAM_FOLD.get(), 1.3f, .8f);
    }

    private void deed() {
        lastDeed = tickCount;
        wind(Math.min(WOUND, Math.round(wound() * WOUND) + 1));
    }

    private void wind(int turns) {
        this.entityData.set(DATA_WOUND, turns / (float) WOUND);
    }

    // ---------------------------------------------------------------- Cogwalk

    private void cogwalk(LivingEntity caster) {
        follow(caster, 0);
        if (tickCount == 1) {
            sound(ModSounds.STEAM_ASSEMBLE.get(), 1, 1.3f);
        }
        if (ending()) {
            if (sinceEnding(0) >= 26) {
                discard();
            }
            return;
        }
        if (tickCount >= getLife()) {
            stepDown();
            return;
        }
        if (tickCount % 10 == 1) {
            effect(caster, ModEffects.COGWALK, 30, 0);
        }
    }

    /** No more wheels under their feet: they come down gently. */
    public void stepDown() {
        LivingEntity caster = getLivingOwner();
        beginEnd();
        if (caster != null) {
            caster.removeEffect(ModEffects.COGWALK);
            effect(caster, MobEffects.SLOW_FALLING, 100, 0);
            SteamSpell.closeRecast("cogwalk", caster);
        }
        sound(ModSounds.STEAM_FOLD.get(), 1, 1.2f);
    }

    // ---------------------------------------------------------------- The Great Machine

    private void machine() {
        Vec3 mid = position();
        if (tickCount == 1) {
            sound(ModSounds.STEAM_MACHINE.get(), 4, 1);
            SpellUtil.cameraShake(level(), mid, MACHINE_RISING, 18);
        }
        int left = getLife() - tickCount;
        if (left == MACHINE_END) {
            beginEnd();
            sound(ModSounds.STEAM_OVERLOAD.get(), 3.5f, 1);
        }
        if (left <= 0) {
            for (LivingEntity e : enemies(MACHINE_R + 1.5, mid.add(0, 1, 0))) {
                hurt(e, power * 1.8f);
                Vec3 out = e.position().subtract(mid).multiply(1, 0, 1);
                fling(e, (out.lengthSqr() < 1.0E-3 ? new Vec3(1, 0, 0) : out.normalize()).scale(1).add(0, .75, 0));
            }
            SpellUtil.cameraShake(level(), mid, 14, 26);
            sound(SoundEvents.GENERIC_EXPLODE.value(), 3, .8f);
            SpellUtil.farParticles(level(), ParticleTypes.EXPLOSION_EMITTER, mid.x, mid.y + 1.5, mid.z, 2, 1.5, .5, 1.5, 0);
            SpellUtil.farParticles(level(), ParticleTypes.CLOUD, mid.x, mid.y + 1, mid.z, 80, 4, 1, 4, .15);
            discard();
            return;
        }
        if (tickCount < MACHINE_RISING) {
            if (tickCount % 3 == 0) {
                BlockState ground = level().getBlockState(BlockPos.containing(mid.x, mid.y - .5, mid.z));
                if (!ground.isAir()) {
                    double a = random.nextDouble() * Math.PI * 2;
                    SpellUtil.particles(level(), new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, ground), mid.x + Math.cos(a) * 6, mid.y + .3, mid.z + Math.sin(a) * 6, 14, 2, .2, 2, .1);
                }
            }
            return;
        }
        List<LivingEntity> on = new ArrayList<>();
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(mid, mid).inflate(MACHINE_R, 2.5, MACHINE_R),
                e -> e.isAlive() && !e.isSpectator() && !SpellUtil.isAlly(getLivingOwner(), e))) {
            Vec3 off = e.position().subtract(mid).multiply(1, 0, 1);
            if (off.lengthSqr() <= MACHINE_R * MACHINE_R) {
                on.add(e);
                if (e.onGround() || e.getY() - mid.y < .8) {
                    // Carried round with the wheels, and a little in
                    double d = Math.max(.5, off.length()), hold = Cosmos.isBoss(e) ? .2 : 1 - .7 * Math.min(1, e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
                    Vec3 round = new Vec3(-off.z / d, 0, off.x / d).scale(.17 * Math.min(1, d / 4)).add(off.scale((d > RAM_AT ? -.05 : .03) / d));
                    e.setDeltaMovement(e.getDeltaMovement().multiply(.55, 1, .55).add(round.scale(hold)));
                    e.hurtMarked = true;
                }
            }
        }
        if (tickCount % 20 == 0) {
            for (LivingEntity e : on) {
                hurt(e, power * .2f);
                effect(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 1);
            }
        }
        if (tickCount % RAM_EVERY == 0) {
            // The ram with the most over it; with no one there, each in its turn
            int best = tickCount / RAM_EVERY % RAMS, most = 0;
            for (int i = 0; i < RAMS; i++) {
                Vec3 at = mid.add(ram(i));
                int n = (int) on.stream().filter(e -> e.position().subtract(at).horizontalDistance() < RAM_R + e.getBbWidth() * .5).count();
                if (n > most && sincePart(i, 0) > RAM_EVERY * 2) {
                    most = n;
                    best = i;
                }
            }
            Vec3 at = mid.add(ram(best));
            part(best, at);
            for (LivingEntity e : on) {
                if (e.position().subtract(at).horizontalDistance() < RAM_R + e.getBbWidth() * .5) {
                    e.invulnerableTime = 0;
                    hurt(e, power * .75f);
                    if (!Cosmos.isBoss(e)) {
                        fling(e, new Vec3(e.getDeltaMovement().x, .95, e.getDeltaMovement().z));
                    }
                }
            }
            soundAt(at, ModSounds.STEAM_RAM.get(), 1.6f, .9f + random.nextFloat() * .2f);
            SpellUtil.particles(level(), ParticleTypes.CLOUD, at.x, at.y + .5, at.z, 8, .5, .2, .5, .06);
        }
        if (tickCount % 40 == 30) {
            sound(ModSounds.STEAM_MACHINE.get(), 2, 1.25f);
        }
    }

    // ---------------------------------------------------------------- being seen

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 160 * 160;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return switch (getKind()) {
            case ARM -> new AABB(position(), end().lengthSqr() < 1.0E-6 ? position() : end()).inflate(3);
            case CIRCUIT -> {
                AABB all = getBoundingBox().inflate(4);
                for (Vec3 p : pylons()) {
                    all = all.minmax(new AABB(p, p.add(0, PYLON_TALL + 1, 0)).inflate(2));
                }
                yield all;
            }
            case MACHINE -> getBoundingBox().inflate(MACHINE_R + 4, 8, MACHINE_R + 4);
            default -> getBoundingBox().inflate(6);
        };
    }
}
