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
 * <li>{@link Kind#CIRCUIT}: pylons planted one by one (Runic Circuit), power running from each to the next; three close
 * the circuit, and all within it are in its power.</li>
 * <li>{@link Kind#HARNESS}: four arms of bronze on the caster's back (Gearwright's Harness): two strike, one catches what is
 * shot at them, one holds a tome open; each thing they do winds them up.</li>
 * <li>{@link Kind#COGWALK}: wheels that turn up under the caster's feet wherever they step in the air (Cogwalk).</li>
 * <li>{@link Kind#MACHINE}: a floor of great meshed wheels come up out of the ground, that carries foes round into its rams
 * (The Great Machine), till its heart runs away and it blows apart.</li>
 * </ul>
 */
public class SteamScene extends SpellEffectEntity {
    public enum Kind { ARM, AEGIS, SAW, CIRCUIT, HARNESS, COGWALK, MACHINE }

    /** The arm: how long it takes to come together and to fold away, and its hand to change. */
    public static final int ARM_MAKING = 16, ARM_FOLDING = 12, ARM_TURNING = 9;
    /** The laser's reach; the blade's; how far the pincer runs out, and how long it holds; the spring's. */
    public static final float LASER_RANGE = 40, BLADE_REACH = 4.6f, PINCER_RANGE = 16, SPRING_REACH = 5.5f;
    public static final int PINCER_HOLD = 100;
    /** What each use of the arm costs in mana. */
    public static final int ARM_COST = 6;
    /** The aegis: how long it takes to come together; how far round it covers (a cosine); how much of the spell's power it can take before it lets loose. */
    public static final int AEGIS_MAKING = 8;
    public static final float AEGIS_COVER = .2f, AEGIS_HOLDS = 3;
    public static final int SAW_LIFE = 18;
    public static final float SAW_SPEED = 1.05f;
    /** The circuit: how many pylons close it, how far apart they may be, how tall they stand, how wide its lines strike. */
    public static final int PYLONS = 3;
    public static final float PYLON_APART = 16, PYLON_TALL = 2.5f, LINE_WIDTH = .9f;
    /** The harness: its reach, how tight it can be wound. */
    public static final float HARNESS_REACH = 4.8f;
    public static final int WOUND = 10;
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
    /** The aegis: what it has stopped. The harness: when each arm may act again, and when it did last. */
    private float stopped;
    private final int[] rest = new int[4];
    private int lastDeed;
    private final Set<Integer> struck = new HashSet<>();

    /** Client: a wheel under a step ({@code at}), come up at {@code born} (game time), turned by {@code turn}. */
    public record Step(Vec3 at, long born, float turn) {}

    public final List<Step> steps = new ArrayList<>();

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

    /** How many times it has acted. */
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

    public float wound() {
        return this.entityData.get(DATA_WOUND);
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
        return p.size() < PYLONS && p.get(p.size() - 1).distanceTo(at) <= PYLON_APART && p.get(0).distanceTo(at) <= PYLON_APART ? s : null;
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
        if (kind == Kind.ARM) {
            SteamForms.mark(caster.getId(), getId(), now);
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
            LivingEntity caster = getLivingOwner();
            if (caster != null) {
                switch (getKind()) {
                    case ARM -> {
                        strengthen(caster, false);
                        SteamSpell.closeRecast("arcane_prosthesis", caster);
                    }
                    case AEGIS -> SteamSpell.closeRecast("clockwork_aegis", caster);
                    case HARNESS -> quicken(caster, 0);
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

    private void arm(LivingEntity caster) {
        follow(caster, 0, .75f, 0, 0);
        if (tickCount == 1) {
            sound(ModSounds.STEAM_ASSEMBLE.get(), 1.4f, 1);
        }
        if (soft > 0) {
            soft--;
            caster.resetFallDistance();
            if (caster.onGround() && soft < 100) {
                soft = 0;
            }
        }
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
        if (caster instanceof Mob mob && mob.getTarget() != null && tickCount >= ARM_MAKING && !mob.isNoAi()) {
            // A creature chooses for itself: the cannon from afar, the blade at hand
            double d = mob.distanceTo(mob.getTarget());
            if (d < LASER_RANGE * .7 && mob.hasLineOfSight(mob.getTarget()) && (d > BLADE_REACH || d < BLADE_REACH - .8)) {
                turnInto(d > BLADE_REACH ? ArmForm.CANNON : ArmForm.BLADE);
                mob.lookAt(mob.getTarget(), 60, 60);
                act();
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
        }
        sound(ModSounds.STEAM_FOLD.get(), 1.2f, 1);
    }

    /** Its hand becomes {@code form}. */
    public void turnInto(ArmForm form) {
        if (getKind() != Kind.ARM || ending() || form == form()) {
            return;
        }
        letGo();
        this.entityData.set(DATA_FORM, form.ordinal() | form().ordinal() << 3);
        this.entityData.set(DATA_CHANGED, (int) level().getGameTime());
        readyAt = Math.max(readyAt, level().getGameTime() + ARM_TURNING);
        sound(ModSounds.STEAM_TURN.get(), 1, form == ArmForm.HAND ? .9f : 1.05f);
    }

    /** The hand used, once: whatever it is now. False if it could not be (still busy, no mana left). */
    public boolean act() {
        LivingEntity caster = getLivingOwner();
        ArmForm form = form();
        if (getKind() != Kind.ARM || ending() || caster == null || form == ArmForm.HAND || level().getGameTime() < readyAt || tickCount < ARM_MAKING / 2) {
            return false;
        }
        if (caster instanceof ServerPlayer player && !player.getAbilities().instabuild) {
            MagicData data = MagicData.getPlayerMagicData(player);
            if (data.getMana() < ARM_COST) {
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("ui.arcanes_oublies.steam.no_mana"), true);
                return false;
            }
            data.addMana(-ARM_COST);
        }
        readyAt = level().getGameTime() + form.cooldown();
        Vec3 eye = caster.getEyePosition(), look = caster.getLookAngle();
        switch (form) {
            case CANNON -> laser(caster, eye, look);
            case BLADE -> slash(caster, eye, look);
            case PINCER -> pinch(caster, eye, look);
            case SPRING -> spring(caster, eye, look);
            default -> {
            }
        }
        acted();
        return true;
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
                if (hurt(e, power)) {
                    e.setRemainingFireTicks(Math.max(e.getRemainingFireTicks(), 60));
                }
                dust(ParticleTypes.ELECTRIC_SPARK, e.getBoundingBox().getCenter(), 10, .25, .25);
            }
        }
        this.entityData.set(DATA_END, end.toVector3f());
        sound(ModSounds.STEAM_LASER.get(), 1.8f, .95f + random.nextFloat() * .1f);
        if (block.getType() != HitResult.Type.MISS) {
            dust(ParticleTypes.ELECTRIC_SPARK, end, 18, .15, .35);
            dust(ParticleTypes.SMOKE, end, 8, .15, .03);
            soundAt(end, SoundEvents.FIRE_EXTINGUISH, .7f, 1.4f);
        }
        SpellUtil.cameraShake(level(), eye, 4, 5);
    }

    private void slash(LivingEntity caster, Vec3 eye, Vec3 look) {
        this.entityData.set(DATA_AIM, look.toVector3f());
        Vec3 heart = eye.subtract(0, caster.getBbHeight() * .2, 0);
        int hit = 0;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(BLADE_REACH), e -> e.isAlive() && !e.isSpectator() && !SpellUtil.isAlly(caster, e))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(heart);
            double near = to.length() - e.getBbWidth() * .5;
            if (near <= BLADE_REACH && (near < .8 || to.normalize().dot(look) > .3) && caster.hasLineOfSight(e) && hurt(e, power * .8f)) {
                hit++;
                e.knockback(.35, -look.x, -look.z);
            }
        }
        sound(ModSounds.STEAM_BLADE.get(), 1.2f, .95f + random.nextFloat() * .12f);
        if (hit > 0) {
            sound(SoundEvents.PLAYER_ATTACK_CRIT, .9f, .8f);
        }
    }

    private void pinch(LivingEntity caster, Vec3 eye, Vec3 look) {
        Entity held = target();
        if (held != null) {
            // What it holds is thrown
            letGo();
            this.entityData.set(DATA_END, eye.add(look.scale(3)).toVector3f());
            if (held instanceof LivingEntity e && !SpellUtil.isAlly(caster, e)) {
                hurt(e, power * .5f);
            }
            // Lifted off its feet, even one who stands firm goes far
            fling(held, look.scale(1.9).add(0, .28, 0), .35);
            sound(ModSounds.STEAM_SPRING.get(), 1, 1.2f);
            return;
        }
        Vec3 end = level().clip(new ClipContext(eye, eye.add(look.scale(PINCER_RANGE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster)).getLocation();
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
            workFromAfar(caster, eye, look);
            return;
        }
        this.entityData.set(DATA_END, best.getBoundingBox().getCenter().toVector3f());
        if (best instanceof ItemEntity item) {
            // What lies about is brought to hand
            Vec3 way = eye.subtract(0, .5, 0).subtract(item.position());
            item.setNoPickUpDelay();
            fling(item, way.scale(.16).add(0, .18, 0));
            return;
        }
        LivingEntity e = (LivingEntity) best;
        if (!SpellUtil.isAlly(caster, e)) {
            hurt(e, power * .4f);
        }
        if (Cosmos.isBoss(e) || e.getBbWidth() > 3) {
            // Too great to be lifted: it is the caster who is hauled to it
            fling(caster, e.getBoundingBox().getCenter().subtract(eye).normalize().scale(1.5).add(0, .25, 0));
            soft = 120;
            return;
        }
        if (e.isAlive()) {
            e.stopRiding();
            setTarget(e);
            heldFor = 1;
        }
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
        if (!held.isAlive() || heldFor > PINCER_HOLD || held.level() != level() || held.distanceToSqr(caster) > 30 * 30 || form() != ArmForm.PINCER) {
            letGo();
            return;
        }
        Vec3 look = caster.getLookAngle();
        Vec3 place = caster.getEyePosition().add(look.scale(2.6 + held.getBbWidth() * .6)).subtract(0, held.getBbHeight() * .5, 0);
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
    }

    private void spring(LivingEntity caster, Vec3 eye, Vec3 look) {
        this.entityData.set(DATA_AIM, look.toVector3f());
        boolean hit = false;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(SPRING_REACH), e -> e != caster && e.isAlive() && !e.isSpectator())) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double near = to.length() - e.getBbWidth() * .5;
            if (near <= SPRING_REACH && (near < .6 || to.normalize().dot(look) > .8) && !SpellUtil.isAlly(caster, e)) {
                hurt(e, power * .55f);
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
            acted();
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
        boolean closed = p.size() >= PYLONS;
        if (tickCount % 10 == 0 && p.size() > 1) {
            Set<Integer> done = new HashSet<>();
            for (int i = 0; i < (closed ? p.size() : p.size() - 1); i++) {
                Vec3 a = p.get(i).add(0, PYLON_TALL * .5, 0), b = p.get((i + 1) % p.size()).add(0, PYLON_TALL * .5, 0);
                for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(a, b).inflate(LINE_WIDTH, PYLON_TALL * .6, LINE_WIDTH), e -> e.isAlive() && !e.isSpectator() && !SpellUtil.isAlly(caster, e))) {
                    Vec3 c = e.getBoundingBox().getCenter();
                    if (offLine(a, b, c) <= LINE_WIDTH + e.getBbWidth() * .5 && done.add(e.getId()) && hurt(e, power * .4f)) {
                        effect(e, MobEffects.MOVEMENT_SLOWDOWN, 20, 3);
                        dust(ParticleTypes.ELECTRIC_SPARK, c, 8, .3, .2);
                    }
                }
            }
        }
        if (closed && tickCount % 20 == 5) {
            Vec3 mid = p.get(0).add(p.get(1)).add(p.get(2)).scale(1 / 3d);
            List<LivingEntity> hit = new ArrayList<>();
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(mid, mid).inflate(PYLON_APART, 6, PYLON_APART), e -> e.isAlive() && !e.isSpectator() && within(p, e.position()))) {
                if (SpellUtil.isAlly(caster, e)) {
                    // Its own are fed by it
                    effect(e, MobEffects.DIG_SPEED, 40, 0);
                    effect(e, MobEffects.MOVEMENT_SPEED, 40, 0);
                    if (e instanceof ServerPlayer player) {
                        give(player, 6);
                    }
                } else {
                    hit.add(e);
                }
            }
            hit.sort(Comparator.comparingDouble(e -> e.distanceToSqr(mid)));
            for (LivingEntity e : hit.subList(0, Math.min(8, hit.size()))) {
                hurt(e, power * .55f);
                effect(e, MobEffects.WEAKNESS, 40, 0);
            }
            if (!hit.isEmpty()) {
                acted();
                CompoundTag t = more().copy();
                t.putIntArray("Hit", hit.stream().limit(8).mapToInt(Entity::getId).toArray());
                more(t);
                soundAt(mid, ModSounds.STEAM_ARC.get(), 1.4f, .95f + random.nextFloat() * .15f);
            }
        }
        if (tickCount % 40 == 1) {
            soundAt(p.get(p.size() - 1), SoundEvents.BEACON_AMBIENT, .7f, 1.5f);
        }
    }

    /** Those the closed circuit struck last. */
    public int[] hit() {
        return more().getIntArray("Hit");
    }

    private static double offLine(Vec3 a, Vec3 b, Vec3 c) {
        Vec3 ab = b.subtract(a);
        double t = Mth.clamp(c.subtract(a).dot(ab) / Math.max(1.0E-6, ab.lengthSqr()), 0, 1);
        Vec3 off = c.subtract(a.add(ab.scale(t)));
        return Math.sqrt(off.x * off.x + off.z * off.z);
    }

    /** Whether {@code at} is inside the triangle of the pylons, seen from above. */
    static boolean within(List<Vec3> p, Vec3 at) {
        boolean pos = false, neg = false;
        for (int i = 0; i < 3; i++) {
            Vec3 a = p.get(i), b = p.get((i + 1) % 3);
            double side = (b.x - a.x) * (at.z - a.z) - (b.z - a.z) * (at.x - a.x);
            pos |= side > 0;
            neg |= side < 0;
        }
        return !(pos && neg);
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
            beginEnd();
            quicken(caster, 0);
            sound(ModSounds.STEAM_FOLD.get(), 1.3f, .8f);
            return;
        }
        int turns = Math.round(wound() * WOUND);
        if (turns > 0 && tickCount - lastDeed > 60) {
            // Left idle, it runs down
            lastDeed = tickCount - 30;
            wind(--turns);
        }
        quicken(caster, turns);
        if (tickCount < ARM_MAKING) {
            return;
        }
        Vec3 heart = caster.position().add(0, caster.getBbHeight() * .6, 0);
        // Two strike, each at whoever is nearest that the other has not just struck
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
            part(i, at);
            hurt(e, power * .45f);
            e.knockback(.25, caster.getX() - e.getX(), caster.getZ() - e.getZ());
            soundAt(at, ModSounds.STEAM_PUNCH.get(), .9f, .9f + .3f * wound() + random.nextFloat() * .1f);
            deed();
        }
        // One catches what is shot at them, and throws it back
        if (tickCount >= rest[2]) {
            for (Projectile shot : level().getEntitiesOfClass(Projectile.class, new AABB(heart, heart).inflate(HARNESS_REACH))) {
                Entity by = shot.getOwner();
                Vec3 to = heart.subtract(shot.position());
                if (by == null || by == caster || SpellUtil.isAlly(caster, by) || shot.getDeltaMovement().dot(to) <= 0) {
                    continue;
                }
                rest[2] = tickCount + Math.max(6, 18 - turns);
                part(2, shot.position());
                double speed = Math.max(.8, shot.getDeltaMovement().length());
                shot.setOwner(caster);
                shot.setDeltaMovement(by.getBoundingBox().getCenter().subtract(shot.position()).normalize().scale(speed));
                shot.hurtMarked = true;
                soundAt(shot.position(), ModSounds.STEAM_CLANG.get(), 1, 1.3f);
                deed();
                break;
            }
        }
        // And one turns the pages of a tome for them
        if (tickCount >= rest[3]) {
            rest[3] = tickCount + 40;
            part(3, heart);
            soundAt(heart, SoundEvents.BOOK_PAGE_TURN, .8f, 1);
        }
        if (tickCount % 10 == 0 && caster instanceof ServerPlayer player) {
            give(player, 2 + .4f * turns);
        }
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
