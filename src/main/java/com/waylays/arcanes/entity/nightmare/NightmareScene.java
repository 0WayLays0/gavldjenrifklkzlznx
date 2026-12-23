package com.waylays.arcanes.entity.nightmare;

import net.minecraft.world.entity.Entity;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.ListTag;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.entity.wall.Masonry;
import com.waylays.arcanes.piege.TrapBlockEntity;
import com.waylays.arcanes.registry.ModBlocks;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.nightmare.NightmareSpell;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Nightmare at work. Each spell is a kind of this scene: its renderer draws the kind, it does the kind's work as it ticks.
 * <ul>
 * <li>{@link Kind#FANGS}: two short blades of hardened blood along the caster's forearms: six slashes, each another way, then both
 * run together into a scythe that sweeps all round. Each slash plants weapons of blood in the ground, a field of battle the scythe mows.</li>
 * <li>{@link Kind#NAUGHT}: a globe of nothing sent where one points; it opens, draws foes in, swallows what is shot into it and
 * grows on it, then falls in on itself and bursts.</li>
 * <li>{@link Kind#ABYSS}: the ground made a pit without a floor: whoever steps on it falls (stunned; drawn going down into it), again and again if it is gathered under them.</li>
 * <li>{@link Kind#REQUIEM}: a mass for the dead: the longer one stands in it the weaker one is, till its last bell.</li>
 * <li>{@link Kind#DESPAIR}: a wave that takes the heart out of foes, the angriest first.</li>
 * <li>{@link Kind#SKETCH}: a {@link SketchForm form} drawn in the air, then real for a while.</li>
 * <li>{@link Kind#DREAM}: a place seen as another (a {@link Dreamt scenery}) by foes in it, though nothing has moved.</li>
 * <li>{@link Kind#GAZE}: eyes all about the caster, more and more of them, that see what hides.</li>
 * <li>{@link Kind#SENTENCE}: a thousand eyes on one foe, that learn how they move.</li>
 * </ul>
 */
public class NightmareScene extends SpellEffectEntity {
    public enum Kind { FANGS, NAUGHT, ABYSS, REQUIEM, DESPAIR, SKETCH, DREAM, GAZE, SENTENCE }

    /** Fangs: the first slash, between two, how many; when both blades run together, when the scythe sweeps, how far each reaches. */
    public static final int SLASH_FIRST = 5, SLASH_EVERY = 6, SLASHES = 6, FUSE = 41, SWEEP = 53, FANGS_LIFE = 88;
    public static final float FANG_R = 5.4f, SCYTHE_R = 9;
    /** Which way each slash goes, from the way the caster faces (degrees). */
    public static final float[] SLASH_WAYS = {0, 95, -95, 180, 40, -40};
    /** Naught: how long it stays open, how much it can take, how long it falls in. */
    public static final int NAUGHT_OPEN = 120, NAUGHT_FALLS = 11;
    public static final float NAUGHT_HOLDS = 8, NAUGHT_R = 4.5f, NAUGHT_SPEED = 1.1f;
    /** Abyss: how long a fall lasts; how long after it before the same one can fall again. */
    public static final int ABYSS_LIFE = 180, ABYSS_TURNS = 4, FALL = 60, FALL_AGAIN = 40;
    public static final float ABYSS_WIDE = 9, ABYSS_DEEP = 2.6f;
    public static final int REQUIEM_LIFE = 240, REQUIEM_TOLL = 40, REQUIEM_AFTER = 24;
    public static final float REQUIEM_R = 8.5f;
    public static final int DESPAIR_LIFE = 200, DESPAIR_SPREADS = 24;
    public static final float DESPAIR_R = 11;
    /** Sketch: how long a form takes to be drawn; how long what stands stands; the swords. */
    public static final int SKETCH_DRAWN = 14, SKETCH_STANDS = 260, SHIELD_STANDS = 150, SWORDS = 3, SWORD_EVERY = 6;
    public static final float SWORD_SPEED = 2.2f, SWORD_RANGE = 24;
    public static final int DREAM_LIFE = 280;
    public static final float DREAM_R = 12;
    public static final int GAZE_LIFE = 900, GAZE_MOST = 100;
    public static final int SENTENCE_LIFE = 340;

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(NightmareScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(NightmareScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BORN = SynchedEntityData.defineId(NightmareScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_CASTER = SynchedEntityData.defineId(NightmareScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TARGET = SynchedEntityData.defineId(NightmareScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> DATA_AIM = SynchedEntityData.defineId(NightmareScene.class, EntityDataSerializers.VECTOR3);
    /** Where it goes, or what it last did was. */
    private static final EntityDataAccessor<Vector3f> DATA_END = SynchedEntityData.defineId(NightmareScene.class, EntityDataSerializers.VECTOR3);
    /** When it last acted, how many times it has; when it began to end (0: not yet). */
    private static final EntityDataAccessor<Integer> DATA_ACTED = SynchedEntityData.defineId(NightmareScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_COUNT = SynchedEntityData.defineId(NightmareScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ENDING = SynchedEntityData.defineId(NightmareScene.class, EntityDataSerializers.INT);
    /** Its form (sketch), its scenery (dream), whether its target is open to a blow (sentence); what it is chosen by. */
    private static final EntityDataAccessor<Integer> DATA_FORM = SynchedEntityData.defineId(NightmareScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SEED = SynchedEntityData.defineId(NightmareScene.class, EntityDataSerializers.INT);
    /** How wide it is; how much it has taken in, or learnt. */
    private static final EntityDataAccessor<Float> DATA_SIZE = SynchedEntityData.defineId(NightmareScene.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_FULL = SynchedEntityData.defineId(NightmareScene.class, EntityDataSerializers.FLOAT);
    /** Whom it has hold of; the swords let fly; what the eyes have found. */
    private static final EntityDataAccessor<CompoundTag> DATA_MORE = SynchedEntityData.defineId(NightmareScene.class, EntityDataSerializers.COMPOUND_TAG);
    /** Server: what each caster has at work. */
    private static final Map<LivingEntity, Map<Kind, NightmareScene>> HERE = Collections.synchronizedMap(new WeakHashMap<>());

    @Nullable
    private AbstractSpell spell;
    private int spellLevel = 1;
    private float power = 1;
    /** How long each has been in it (or till when it has hold of them), by number. */
    private final Map<Integer, Integer> within = new HashMap<>();
    /** Those falling, to be let go; those each sword has been through. */
    private final Set<LivingEntity> bound = new HashSet<>();
    private final Set<Long> struck = new HashSet<>();
    private final Masonry masonry = new Masonry();
    private List<BlockPos> blocks = List.of();
    private int laid, turnedAt = -1000;
    /** Read back from a save: what it built is taken down at once. */
    private boolean stale;
    /** The foe's last places, to tell the next. */
    private final Vec3[] steps = new Vec3[10];

    /** Client: since when this client's own player is in it (game time; -1: they are not). */
    public long enteredAt = -1;
    /** Client: how wide it is seen to be, without the steps the server tells it in; how far under it the floor is (over 0: not looked for yet). */
    private float wasWide = -1, nowWide = -1;
    public float floor = 1;
    /** Client: who has blades of blood on their forearms. */
    private static final Map<Integer, NightmareScene> FANGED = new HashMap<>();
    /** Client: who has fallen in which abyss. */
    private static final Map<Integer, NightmareScene> FALLING = new HashMap<>();

    public NightmareScene(EntityType<? extends NightmareScene> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    private static NightmareScene spawn(Level level, LivingEntity caster, @Nullable AbstractSpell spell, int spellLevel, Kind kind, Vec3 at, Vec3 aim, int life, float power, float size) {
        NightmareScene s = new NightmareScene(ModEntities.NIGHTMARE_SCENE.get(), level);
        s.setOwner(caster);
        s.spell = spell;
        s.spellLevel = spellLevel;
        s.power = power;
        s.entityData.set(DATA_KIND, kind.ordinal());
        s.entityData.set(DATA_LIFE, life);
        s.entityData.set(DATA_BORN, (int) level.getGameTime());
        s.entityData.set(DATA_CASTER, caster.getId());
        s.entityData.set(DATA_AIM, (aim.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : aim.normalize()).toVector3f());
        s.entityData.set(DATA_SEED, level.random.nextInt(1 << 20));
        s.entityData.set(DATA_SIZE, size);
        s.moveTo(at.x, at.y, at.z, 0, 0);
        level.addFreshEntity(s);
        HERE.computeIfAbsent(caster, c -> new EnumMap<>(Kind.class)).put(kind, s);
        return s;
    }

    /** Server: what {@code caster} has of that kind at work, if anything. */
    @Nullable
    public static NightmareScene of(LivingEntity caster, Kind kind) {
        Map<Kind, NightmareScene> has = HERE.get(caster);
        NightmareScene s = has == null ? null : has.get(kind);
        return s == null || s.isRemoved() || s.ending() || s.level() != caster.level() ? null : s;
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
        builder.define(DATA_FORM, 0);
        builder.define(DATA_SEED, 0);
        builder.define(DATA_SIZE, 1f);
        builder.define(DATA_FULL, 0f);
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

    public int form() {
        return this.entityData.get(DATA_FORM);
    }

    public int seed() {
        return this.entityData.get(DATA_SEED);
    }

    public float size() {
        return this.entityData.get(DATA_SIZE);
    }

    /** Client: {@link #size}, smoothly. */
    public float wide(float partialTicks) {
        return nowWide < 0 ? size() : wasWide < 0 ? nowWide : Mth.lerp(partialTicks, wasWide, nowWide);
    }

    /** Client: the blades of blood on {@code e}'s forearms, if any. */
    @Nullable
    public static NightmareScene fangsOf(LivingEntity e) {
        NightmareScene s = FANGED.get(e.getId());
        if (s != null && (s.isRemoved() || s.level() != e.level())) {
            FANGED.remove(e.getId());
            return null;
        }
        return s;
    }

    /** Client: the abyss {@code e} is falling in, if any. */
    @Nullable
    public static NightmareScene pitOf(LivingEntity e) {
        NightmareScene s = FALLING.get(e.getId());
        if (s != null && (s.isRemoved() || s.level() != e.level() || s.falling(e, 0) < 0)) {
            FALLING.remove(e.getId());
            return null;
        }
        return s;
    }

    /** How long {@code e} has been falling in this abyss (ticks); less than 0: they are not. */
    public float falling(LivingEntity e, float partialTicks) {
        int[] who = more().getIntArray("who"), when = more().getIntArray("when");
        for (int i = 0; i < Math.min(who.length, when.length); i++) {
            float t = age(partialTicks) - when[i];
            if (who[i] == e.getId() && t < FALL + 1) {
                return Math.max(0, t);
            }
        }
        return -1;
    }

    /** How far down one is after {@code t} ticks of falling: faster and faster into the dark, thrown back at the end. */
    public static float fallen(float t) {
        float k = Mth.clamp((FALL - t) / 6, 0, 1);
        return (5.5f * (1 - (float) Math.exp(-t * t / 230)) + .045f * t) * k * k;
    }

    /** How far out the forearms' blades are (0 to 1): out at once, gone into the scythe. */
    public float fangsOut(float partialTicks) {
        float age = age(partialTicks);
        return Mth.clamp(age / 4, 0, 1) * (1 - Mth.clamp((age - FUSE + 1) / 5, 0, 1));
    }

    /** How much it has taken in (naught: up to {@link #NAUGHT_HOLDS}), or learnt (sentence: 0 to 1). */
    public float full() {
        return this.entityData.get(DATA_FULL);
    }

    public CompoundTag more() {
        return this.entityData.get(DATA_MORE);
    }

    @Nullable
    private LivingEntity living(int id) {
        return id >= 0 && level().getEntity(id) instanceof LivingEntity e ? e : null;
    }

    @Nullable
    public LivingEntity caster() {
        return living(this.entityData.get(DATA_CASTER));
    }

    @Nullable
    public LivingEntity target() {
        return living(this.entityData.get(DATA_TARGET));
    }

    private float since(EntityDataAccessor<Integer> when, float partialTicks) {
        return (int) level().getGameTime() - this.entityData.get(when) + partialTicks;
    }

    public float age(float partialTicks) {
        return since(DATA_BORN, partialTicks);
    }

    public float sinceAct(float partialTicks) {
        return since(DATA_ACTED, partialTicks);
    }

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

    /** How much of it is there: it comes in {@code in} ticks, goes in {@code out}. */
    public float shown(float partialTicks, float in, float out) {
        float age = age(partialTicks), left = getLife() - age;
        return Mth.clamp(Math.min(age / in, left / out), 0, 1);
    }

    // ---------------------------------------------------------------- helpers

    private void act() {
        this.entityData.set(DATA_ACTED, (int) level().getGameTime());
        this.entityData.set(DATA_COUNT, acts() + 1);
    }

    private void end(int in) {
        this.entityData.set(DATA_ENDING, Math.max(1, (int) level().getGameTime()));
        this.entityData.set(DATA_LIFE, (int) age(0) + in);
    }

    private void more(CompoundTag tag) {
        this.entityData.set(DATA_MORE, tag);
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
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

    private static void fling(LivingEntity e, Vec3 way) {
        double hold = 1 - .8 * Math.min(1, e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        e.setDeltaMovement(way.scale(hold));
        e.hurtMarked = true;
        e.hasImpulse = true;
    }

    private static Vec3 flat(Vec3 v) {
        Vec3 f = new Vec3(v.x, 0, v.z);
        return f.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : f.normalize();
    }

    private static Vec3 turned(Vec3 v, float degrees) {
        return v.yRot(-degrees * Mth.DEG_TO_RAD);
    }

    /** Whether {@code e} stands on what it covers of the ground. */
    private boolean on(LivingEntity e, float r) {
        return Math.abs(e.getY() - getY()) < 2.6 && Math.hypot(e.getX() - getX(), e.getZ() - getZ()) < r + e.getBbWidth() / 2;
    }

    // ---------------------------------------------------------------- each tick

    @Override
    public void tick() {
        super.tick();
        Kind kind = getKind();
        if (level().isClientSide) {
            wasWide = nowWide;
            nowWide = nowWide < 0 ? size() : Mth.lerp(.5f, nowWide, size());
            if (kind == Kind.FANGS) {
                FANGED.put(this.entityData.get(DATA_CASTER), this);
            } else if (kind == Kind.ABYSS) {
                for (int id : more().getIntArray("who")) {
                    FALLING.put(id, this);
                }
            }
            return;
        }
        LivingEntity caster = getLivingOwner();
        if (stale || caster == null || !caster.isAlive() || caster.level() != level() || age(0) > getLife()) {
            discard();
            return;
        }
        int age = (int) age(0);
        switch (kind) {
            case FANGS -> fangs(caster, age);
            case NAUGHT -> naught(caster, age);
            case ABYSS -> abyss(age);
            case REQUIEM -> requiem(age);
            case DESPAIR -> despair(caster, age);
            case SKETCH -> sketch(caster, age);
            case DREAM -> dream(age);
            case GAZE -> gaze(caster, age);
            case SENTENCE -> sentence(caster, age);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && !isRemoved()) {
            bound.forEach(e -> e.removeEffect(ModEffects.STUNNED));
            bound.clear();
            LivingEntity caster = getLivingOwner();
            if (caster != null) {
                switch (getKind()) {
                    case ABYSS -> NightmareSpell.closeRecast("abyss_of_a_thousand_shadows", caster);
                    case GAZE -> NightmareSpell.closeRecast("all_seeing_gaze", caster);
                    default -> {
                    }
                }
            }
            if (reason.shouldDestroy() && level() instanceof ServerLevel server) {
                masonry.restore(server);
            }
        }
        super.remove(reason);
    }

    /** Only while it has built something that is not its own. */
    @Override
    public boolean shouldBeSaved() {
        return !masonry.laid().isEmpty();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        CompoundTag built = new CompoundTag();
        masonry.save(built);
        tag.put("Laid", built);
        tag.putInt("Kind", getKind().ordinal());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_KIND, tag.getInt("Kind"));
        if (level() instanceof ServerLevel server) {
            masonry.load(tag.getCompound("Laid"), server);
        }
        stale = true;
    }

    // ---------------------------------------------------------------- Crimson Fang Dance

    public static NightmareScene fangs(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        NightmareScene s = spawn(level, caster, spell, spellLevel, Kind.FANGS, caster.position(), caster.getLookAngle(), FANGS_LIFE, power, FANG_R);
        s.sound(ModSounds.NIGHTMARE_WAR.get(), 1.8f, 1);
        return s;
    }

    private void fangs(LivingEntity caster, int age) {
        follow(caster, 0, 0, 0, 0);
        int k = (age - SLASH_FIRST) / SLASH_EVERY;
        Vec3 ahead = flat(caster.getLookAngle()), at = caster.position().add(0, caster.getBbHeight() * .5, 0);
        if (age >= SLASH_FIRST && (age - SLASH_FIRST) % SLASH_EVERY == 0 && k < SLASHES) {
            Vec3 way = turned(ahead, SLASH_WAYS[k]);
            this.entityData.set(DATA_AIM, way.toVector3f());
            act();
            sound(ModSounds.NIGHTMARE_FANG.get(), 1.5f, .92f + .05f * (k % 3));
            plant(k, at, way);
            SpellUtil.cameraShake(level(), caster.position(), 3, 7);
            caster.swing(k % 2 == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, true);
            if (k % 3 == 0 && caster.onGround()) {
                // A step into it
                caster.setDeltaMovement(caster.getDeltaMovement().add(ahead.scale(.45)));
                caster.hurtMarked = true;
            }
            for (LivingEntity e : enemies(FANG_R + .5, at)) {
                Vec3 to = e.getBoundingBox().getCenter().subtract(at);
                if (to.horizontalDistance() < 1 || flat(to).dot(way) > .22) {
                    e.invulnerableTime = 0;
                    hurt(e, power * .38f);
                    e.knockback(.32, -way.x, -way.z);
                }
            }
        }
        if (age == FUSE) {
            sound(ModSounds.NIGHTMARE_FUSE.get(), 2, 1);
        }
        if (age == SWEEP) {
            act();
            sound(ModSounds.NIGHTMARE_SCYTHE.get(), 2.4f, 1);
            caster.swing(InteractionHand.MAIN_HAND, true);
            for (LivingEntity e : enemies(SCYTHE_R, at)) {
                e.invulnerableTime = 0;
                if (hurt(e, power * 1.25f)) {
                    effect(e, MobEffects.WITHER, 50, 0);
                }
                fling(e, flat(e.position().subtract(caster.position())).scale(1.15).add(0, .42, 0));
            }
            SpellUtil.cameraShake(level(), caster.position(), 14, 22);
        }
    }

    /** The {@code k}th slash leaves three weapons of blood standing in the ground, out where it went. */
    private void plant(int k, Vec3 from, Vec3 way) {
        CompoundTag t = more().copy();
        ListTag all = t.getList("field", Tag.TAG_COMPOUND);
        for (int i = -1; i <= 1; i++) {
            Vec3 at = SpellUtil.groundAt(level(), from.add(turned(way, i * 24 + random.nextFloat() * 10 - 5).scale(3.1 + 1.9 * random.nextFloat())), 4, 2);
            CompoundTag w = new CompoundTag();
            w.putDouble("x", at.x);
            w.putDouble("y", at.y);
            w.putDouble("z", at.z);
            w.putInt("what", (k * 3 + i + 1) % 4);
            all.add(w);
        }
        t.put("field", all);
        more(t);
    }

    // ---------------------------------------------------------------- Devouring Nothingness

    public static NightmareScene naught(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        Vec3 hand = caster.getEyePosition().add(caster.getLookAngle().scale(.9)).add(0, -.3, 0), to = SpellUtil.aimedSpot(level, caster, 26);
        NightmareScene s = spawn(level, caster, spell, spellLevel, Kind.NAUGHT, hand, to.subtract(hand), 600, power, .45f);
        s.entityData.set(DATA_END, to.toVector3f());
        s.sound(ModSounds.NIGHTMARE_NAUGHT.get(), 1.2f, 1);
        return s;
    }

    /** What is given to it: it grows. */
    private void swallow(float much) {
        this.entityData.set(DATA_FULL, Math.min(NAUGHT_HOLDS, full() + much));
    }

    private void naught(LivingEntity caster, int age) {
        if (acts() == 0) {
            Vec3 to = end().subtract(position());
            double far = to.length();
            boolean met = far <= NAUGHT_SPEED || !enemies(.9, position()).isEmpty();
            if (met || age > 60) {
                if (far <= NAUGHT_SPEED) {
                    setPos(end());
                }
                act();
                sound(ModSounds.NIGHTMARE_OPEN.get(), 1.8f, 1);
                SpellUtil.cameraShake(level(), position(), 10, 16);
            } else {
                setPos(position().add(to.scale(NAUGHT_SPEED / far)));
            }
            return;
        }
        int open = (int) sinceAct(0);
        if (ending()) {
            if ((int) sinceEnding(0) == NAUGHT_FALLS) {
                float reach = size() * 1.3f + 1;
                sound(ModSounds.NIGHTMARE_BURST.get(), 2, 1);
                SpellUtil.cameraShake(level(), position(), 14, 24);
                for (LivingEntity e : enemies(reach, position())) {
                    hurt(e, power * (.9f + .13f * full()));
                    fling(e, flat(e.position().subtract(position())).scale(1.15).add(0, .45, 0));
                }
            }
            return;
        }
        float want = NAUGHT_R + .45f * full();
        this.entityData.set(DATA_SIZE, size() + (want - size()) * (open < 14 ? .22f : .08f));
        for (Projectile p : level().getEntitiesOfClass(Projectile.class, new AABB(position(), position()).inflate(size()), p -> p.isAlive() && p.position().distanceTo(position()) < size())) {
            if (p.getOwner() != caster && (p.getOwner() == null || !SpellUtil.isAlly(caster, p.getOwner()))) {
                p.discard();
                swallow(1);
                sound(ModSounds.NIGHTMARE_SWALLOW.get(), .9f, .8f + .1f * full());
            }
        }
        for (LivingEntity e : enemies(size() + 1.5, position())) {
            Vec3 in = position().add(0, .3, 0).subtract(e.getBoundingBox().getCenter());
            double far = in.length();
            if (far > .7) {
                e.setDeltaMovement(e.getDeltaMovement().add(in.scale((.055 + .008 * full()) / far)));
                e.hurtMarked = true;
            }
            if (open % 10 == 0) {
                effect(e, MobEffects.MOVEMENT_SLOWDOWN, 24, 1);
                effect(e, MobEffects.DARKNESS, 50, 0);
            }
            if (open % 20 == 10 && hurt(e, power * .16f)) {
                swallow(.35f);
            }
        }
        if (open >= NAUGHT_OPEN || full() >= NAUGHT_HOLDS) {
            end(NAUGHT_FALLS + 14);
            sound(ModSounds.NIGHTMARE_FALL.get(), 1.8f, 1);
        }
    }

    // ---------------------------------------------------------------- Abyss of a Thousand Shadows

    public static NightmareScene abyss(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        LivingEntity foe = SpellUtil.aimedEnemy(level, caster, 24);
        Vec3 at = foe == null ? SpellUtil.aimedGround(level, caster, 20) : SpellUtil.groundAt(level, foe.position(), 6, 1);
        NightmareScene s = spawn(level, caster, spell, spellLevel, Kind.ABYSS, at, caster.getLookAngle(), ABYSS_LIFE, power, .5f);
        s.sound(ModSounds.NIGHTMARE_ABYSS.get(), 1.8f, 1);
        return s;
    }

    /** All of it gathered under one, or spread again. */
    public void narrow(LivingEntity caster) {
        if (acts() % 2 == 0) {
            LivingEntity foe = SpellUtil.aimedEnemy(level(), caster, 32);
            if (foe == null || !on(foe, size() + 3)) {
                foe = enemies(size() + 2, position()).stream().min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(this))).orElse(null);
            }
            this.entityData.set(DATA_TARGET, foe == null ? -1 : foe.getId());
        } else {
            this.entityData.set(DATA_TARGET, -1);
        }
        act();
        turnedAt = (int) age(0);
        sound(ModSounds.NIGHTMARE_ABYSS.get(), 1.2f, 1.35f);
    }

    private void abyss(int age) {
        boolean deep = acts() % 2 == 1;
        LivingEntity foe = target();
        this.entityData.set(DATA_SIZE, size() + ((deep ? ABYSS_DEEP : ABYSS_WIDE) - size()) * .13f);
        if (deep && foe != null && foe.isAlive()) {
            setPos(position().lerp(new Vec3(foe.getX(), foe.onGround() ? foe.getY() : getY(), foe.getZ()), .3));
        }
        // Those whose fall is over, or under whom it is no more
        boolean told = bound.removeIf(e -> {
            boolean out = !on(e, size() + .8f);
            if (out) {
                e.removeEffect(ModEffects.STUNNED);
            }
            return out || !e.isAlive() || age >= within.getOrDefault(e.getId(), -1000) + FALL;
        });
        int left = Math.min(FALL, getLife() - age);
        boolean fell = false;
        for (LivingEntity e : enemies(size() + 2, position())) {
            Integer last = within.get(e.getId());
            if (age > 5 && left > 12 && !bound.contains(e) && on(e, size() * .9f) && (last == null || deep || age >= last + FALL + FALL_AGAIN)) {
                // Nothing under their feet
                within.put(e.getId(), age);
                bound.add(e);
                effect(e, ModEffects.STUNNED, left, 0);
                e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0);
                e.hurtMarked = true;
                fell = true;
            }
        }
        if (fell) {
            sound(ModSounds.NIGHTMARE_COLLAPSE.get(), 1.3f, .9f + random.nextFloat() * .2f);
            sound(ModSounds.NIGHTMARE_PLUNGE.get(), 1.4f, 1);
        }
        for (LivingEntity e : List.copyOf(bound)) {
            if ((age - within.get(e.getId())) % 20 == 12) {
                hurt(e, power * (deep ? .42f : .24f));
            }
        }
        if (fell || told) {
            CompoundTag t = new CompoundTag();
            t.putIntArray("who", bound.stream().map(Entity::getId).toList());
            t.putIntArray("when", bound.stream().map(e -> within.get(e.getId())).toList());
            more(t);
        }
    }

    // ---------------------------------------------------------------- Requiem of the Departed

    public static NightmareScene requiem(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        NightmareScene s = spawn(level, caster, spell, spellLevel, Kind.REQUIEM, SpellUtil.groundAt(level, caster.position(), 4, 1), caster.getLookAngle(), REQUIEM_LIFE + REQUIEM_AFTER, power, REQUIEM_R);
        s.sound(ModSounds.NIGHTMARE_REQUIEM.get(), 1.6f, 1);
        return s;
    }

    private void requiem(int age) {
        if (ending()) {
            return;
        }
        if (age % 10 == 0) {
            for (LivingEntity e : enemies(size(), position())) {
                int t = within.merge(e.getId(), 10, Integer::sum), tier = Math.min(3, t / 60);
                effect(e, MobEffects.WEAKNESS, 40, tier);
                effect(e, MobEffects.MOVEMENT_SLOWDOWN, 40, tier);
                if (tier >= 2) {
                    effect(e, MobEffects.DIG_SLOWDOWN, 40, tier - 1);
                }
                if (e instanceof ServerPlayer p) {
                    // Their magic too
                    MagicData data = MagicData.getPlayerMagicData(p);
                    data.addMana(-Math.min(data.getMana(), 2 + 3 * tier));
                }
            }
        }
        if (age > 0 && age % REQUIEM_TOLL == 0) {
            act();
            sound(ModSounds.NIGHTMARE_BELL.get(), 1.4f + .1f * acts(), 1.05f - .05f * acts());
            for (LivingEntity e : enemies(size(), position())) {
                hurt(e, power * (.12f + .06f * acts()));
            }
        }
        if (age >= REQUIEM_LIFE) {
            this.entityData.set(DATA_ENDING, Math.max(1, (int) level().getGameTime()));
            sound(ModSounds.NIGHTMARE_KNELL.get(), 2.4f, 1);
            SpellUtil.cameraShake(level(), position(), 12, 22);
            for (LivingEntity e : enemies(size() + 1, position())) {
                hurt(e, power * .9f);
                fling(e, flat(e.position().subtract(position())).scale(1.5).add(0, .5, 0));
            }
        }
    }

    // ---------------------------------------------------------------- Embrace of Despair

    public static NightmareScene despair(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        NightmareScene s = spawn(level, caster, spell, spellLevel, Kind.DESPAIR, caster.position(), caster.getLookAngle(), DESPAIR_LIFE, power, 0);
        s.sound(ModSounds.NIGHTMARE_DESPAIR.get(), 1.6f, 1);
        return s;
    }

    /** How hard it takes them: harder the angrier they are, hardly at all the greatest of them. */
    public static float despairs(LivingEntity e) {
        boolean angry = e instanceof Mob m && m.getTarget() != null || e.getLastHurtMob() != null && e.tickCount - e.getLastHurtMobTimestamp() < 100;
        return (angry ? 1.5f : 1) * (e.getMaxHealth() >= 150 ? .35f : 1);
    }

    private void despair(LivingEntity caster, int age) {
        this.entityData.set(DATA_SIZE, DESPAIR_R * Math.min(1, age / (float) DESPAIR_SPREADS));
        boolean told = false;
        if (age <= DESPAIR_SPREADS + 40) {
            for (LivingEntity e : enemies(size(), position())) {
                if (!within.containsKey(e.getId())) {
                    float k = despairs(e);
                    within.put(e.getId(), age + Math.round(130 * k));
                    effect(e, MobEffects.WEAKNESS, Math.round(130 * k), k > 1.2f ? 2 : k < .6f ? 0 : 1);
                    effect(e, MobEffects.MOVEMENT_SLOWDOWN, Math.round(130 * k), k > 1.2f ? 1 : 0);
                    told = true;
                }
            }
        }
        for (var it = within.entrySet().iterator(); it.hasNext(); ) {
            var held = it.next();
            LivingEntity e = living(held.getKey());
            if (e == null || !e.isAlive() || age > held.getValue()) {
                it.remove();
                told = true;
                continue;
            }
            float k = despairs(e);
            if (e instanceof Mob m && age % 8 == 0 && random.nextFloat() < .45f * k) {
                // What is the use? They turn away
                m.setTarget(null);
                Vec3 off = e.position().add(flat(e.position().subtract(caster.position())).scale(9));
                m.getNavigation().moveTo(off.x, off.y, off.z, 1.05);
            }
            if (random.nextFloat() < .035f * k) {
                // A step not taken, a blow held back
                e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0);
                e.hurtMarked = true;
                if (e instanceof Player p) {
                    p.resetAttackStrengthTicker();
                }
            }
        }
        if (told) {
            CompoundTag t = new CompoundTag();
            t.putIntArray("who", within.keySet().stream().mapToInt(i -> i).toArray());
            more(t);
        }
    }

    // ---------------------------------------------------------------- Sketch of the Impossible

    public static NightmareScene sketch(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power, SketchForm form) {
        Vec3 ahead = flat(caster.getLookAngle()), at = caster.position();
        List<BlockPos> blocks = new ArrayList<>();
        if (form == SketchForm.PLATFORM) {
            // Under one who falls; else where they look
            Vec3 eye = caster.getEyePosition();
            var hit = level.clip(new ClipContext(eye, eye.add(caster.getLookAngle().scale(7)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
            BlockPos mid = caster.onGround() ? BlockPos.containing(hit.getLocation().subtract(caster.getLookAngle().scale(.3))) : BlockPos.containing(at.x, at.y - 1.2, at.z);
            for (int r = 0; r <= 2; r++) {
                for (int x = -2; x <= 2; x++) {
                    for (int z = -2; z <= 2; z++) {
                        if (Math.max(Math.abs(x), Math.abs(z)) == r && Math.abs(x) + Math.abs(z) < 4) {
                            blocks.add(mid.offset(x, 0, z));
                        }
                    }
                }
            }
            at = Vec3.atCenterOf(mid);
        } else if (form == SketchForm.WALL) {
            Vec3 foot = SpellUtil.groundAt(level, caster.position().add(ahead.scale(3.5)), 4, 1);
            boolean alongX = Math.abs(ahead.z) > Math.abs(ahead.x);
            BlockPos mid = BlockPos.containing(foot.x, foot.y + .1, foot.z);
            for (int y = 0; y < 4; y++) {
                for (int i = 0; i < 7; i++) {
                    int w = (i + 1) / 2 * (i % 2 == 0 ? 1 : -1);
                    blocks.add(mid.offset(alongX ? w : 0, y, alongX ? 0 : w));
                }
            }
            at = Vec3.atBottomCenterOf(mid);
        }
        int life = switch (form) {
            case SWORD -> SKETCH_DRAWN + SWORD_EVERY * SWORDS + 26;
            case SHIELD -> SHIELD_STANDS;
            default -> SKETCH_STANDS;
        };
        NightmareScene s = spawn(level, caster, spell, spellLevel, Kind.SKETCH, at, form == SketchForm.SHIELD || form == SketchForm.SWORD ? caster.getLookAngle() : ahead, life, power, 1);
        s.entityData.set(DATA_FORM, form.ordinal());
        s.blocks = blocks;
        if (!blocks.isEmpty()) {
            CompoundTag t = new CompoundTag();
            t.putLongArray("at", blocks.stream().mapToLong(BlockPos::asLong).toArray());
            s.more(t);
        }
        s.sound(ModSounds.NIGHTMARE_SKETCH.get(), 1.2f, 1);
        return s;
    }

    /** What the drawn shield can still take (the shield only). */
    public float strength() {
        return power * 4 * (1 - full());
    }

    /** Whether the shield is between its bearer and what comes from {@code from}. */
    public boolean covers(LivingEntity bearer, Vec3 from) {
        return getKind() == Kind.SKETCH && form() == SketchForm.SHIELD.ordinal() && age(0) >= SKETCH_DRAWN && flat(from.subtract(bearer.position())).dot(flat(bearer.getLookAngle())) > .1;
    }

    /** It takes a blow: how much of it goes through. */
    public float take(float amount) {
        float can = strength(), left = Math.max(0, amount - can);
        this.entityData.set(DATA_FULL, Math.min(1, full() + amount / (power * 4)));
        act();
        sound(ModSounds.NIGHTMARE_INK.get(), .8f, 1.2f);
        if (full() >= 1) {
            end(8);
        }
        return left;
    }

    private void sketch(LivingEntity caster, int age) {
        SketchForm form = SketchForm.of(form());
        if (form == SketchForm.SHIELD) {
            follow(caster, 0, 0, 0, 0);
            return;
        }
        if (form == SketchForm.SWORD) {
            swords(caster, age);
            return;
        }
        if (level() instanceof ServerLevel server) {
            while (laid < blocks.size() && age >= SKETCH_DRAWN + laid / 3) {
                masonry.lay(server, blocks.get(laid++), ModBlocks.SKETCH.get().defaultBlockState(), caster, caster.position());
            }
        }
    }

    /** Where sword {@code k} hangs while it is drawn, over the caster's shoulders. */
    public static Vec3 rack(LivingEntity caster, int k, float yaw) {
        float r = yaw * Mth.DEG_TO_RAD, side = k - (SWORDS - 1) / 2f;
        Vec3 right = new Vec3(-Mth.cos(r), 0, -Mth.sin(r)), back = new Vec3(Mth.sin(r), 0, -Mth.cos(r));
        return new Vec3(0, caster.getBbHeight() + .55 - .22 * Math.abs(side), 0).add(right.scale(side * 1.15)).add(back.scale(.5));
    }

    private void swords(LivingEntity caster, int age) {
        follow(caster, 0, 0, 0, 0);
        CompoundTag t = more();
        for (int k = 0; k < SWORDS; k++) {
            int since = age - SKETCH_DRAWN - k * SWORD_EVERY;
            if (since == 0) {
                Vec3 from = caster.position().add(rack(caster, k, caster.getYRot())), to = SpellUtil.aimedSpot(level(), caster, SWORD_RANGE);
                LivingEntity foe = SpellUtil.aimedEnemy(level(), caster, SWORD_RANGE);
                Vec3 way = (foe != null ? foe.getBoundingBox().getCenter() : to).subtract(from).normalize();
                double far = level().clip(new ClipContext(from, from.add(way.scale(SWORD_RANGE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster)).getLocation().distanceTo(from);
                t = t.copy();
                double[] all = {from.x, from.y, from.z, way.x, way.y, way.z, far};
                for (int i = 0; i < all.length; i++) {
                    t.putDouble("s" + k + "_" + i, all[i]);
                }
                more(t);
                sound(ModSounds.NIGHTMARE_INK.get(), 1, .9f + .12f * k);
            }
            if (since > 0 && t.contains("s" + k + "_0")) {
                Vec3 from = new Vec3(t.getDouble("s" + k + "_0"), t.getDouble("s" + k + "_1"), t.getDouble("s" + k + "_2")), way = new Vec3(t.getDouble("s" + k + "_3"), t.getDouble("s" + k + "_4"), t.getDouble("s" + k + "_5"));
                double far = t.getDouble("s" + k + "_6"), tip = since * SWORD_SPEED;
                if (tip - SWORD_SPEED > far) {
                    continue;
                }
                Vec3 a = from.add(way.scale(Math.min(far, tip - SWORD_SPEED))), b = from.add(way.scale(Math.min(far, tip) + .4));
                for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(a, b).inflate(1), e -> e.isAlive() && e != caster && !SpellUtil.isAlly(caster, e))) {
                    if ((e.getBoundingBox().inflate(.4).contains(a) || e.getBoundingBox().inflate(.4).clip(a, b).isPresent()) && struck.add((long) e.getId() << 4 | k)) {
                        e.invulnerableTime = 0;
                        hurt(e, power * .55f);
                        e.knockback(.3, -way.x, -way.z);
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- Oneiric World

    public static NightmareScene dream(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power, Dreamt scenery) {
        NightmareScene s = spawn(level, caster, spell, spellLevel, Kind.DREAM, SpellUtil.aimedGround(level, caster, 18), flat(caster.getLookAngle()), DREAM_LIFE, power, DREAM_R);
        s.entityData.set(DATA_FORM, scenery.ordinal());
        s.sound(ModSounds.NIGHTMARE_DREAM.get(), 1.6f, 1);
        return s;
    }

    /** How much one who has been in it for {@code ticks} still believes it: they see through it little by little, the strongest sooner. */
    public static float believes(LivingEntity e, float ticks) {
        return Mth.clamp(1.15f - ticks / (e.getMaxHealth() >= 150 ? 90f : 300f), .12f, 1);
    }

    private void dream(int age) {
        if (age % 16 != 0) {
            return;
        }
        for (LivingEntity e : enemies(size(), position())) {
            int t = within.merge(e.getId(), 16, Integer::sum);
            if (e instanceof Mob m && random.nextFloat() < .7f * believes(e, t)) {
                // They go round walls that are not there, after someone who is not
                m.setTarget(null);
                float a = random.nextFloat() * Mth.TWO_PI, r = size() * .8f * random.nextFloat();
                m.getNavigation().moveTo(getX() + Mth.cos(a) * r, getY(), getZ() + Mth.sin(a) * r, .9);
            }
        }
    }

    // ---------------------------------------------------------------- All-Seeing Gaze

    public static NightmareScene gaze(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power) {
        NightmareScene s = spawn(level, caster, spell, spellLevel, Kind.GAZE, caster.position(), caster.getLookAngle(), GAZE_LIFE, power, 10);
        s.sound(ModSounds.NIGHTMARE_EYES.get(), 1.2f, 1);
        return s;
    }

    /** The eyes shut. */
    public void shut() {
        if (!ending()) {
            end(12);
        }
    }

    private void gaze(LivingEntity caster, int age) {
        follow(caster, 0, 0, 0, 0);
        if (ending()) {
            return;
        }
        int eyes = Math.min(GAZE_MOST, 14 + age / 5);
        this.entityData.set(DATA_COUNT, eyes);
        this.entityData.set(DATA_SIZE, 10 + .3f * eyes);
        if (age % 20 == 4 && level() instanceof ServerLevel server) {
            more(search(server));
        }
        if (eyes >= 90 && age % 240 == 0) {
            // Too much of it at once
            effect(caster, MobEffects.CONFUSION, 90, 0);
            NightmareSpell.tell(caster, "ui.arcanes_oublies.nightmare.too_much");
        }
    }

    /** What lies hidden about them: chests and the like (1), what spawns creatures (2), traps (3). */
    private CompoundTag search(ServerLevel server) {
        List<Long> at = new ArrayList<>();
        List<Byte> what = new ArrayList<>();
        int r = Mth.ceil(size());
        for (int cx = SectionPos.blockToSectionCoord(getBlockX() - r); cx <= SectionPos.blockToSectionCoord(getBlockX() + r); cx++) {
            for (int cz = SectionPos.blockToSectionCoord(getBlockZ() - r); cz <= SectionPos.blockToSectionCoord(getBlockZ() + r); cz++) {
                LevelChunk chunk = server.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity b : chunk.getBlockEntities().values()) {
                    byte kind = b instanceof TrapBlockEntity ? (byte) 3 : b instanceof SpawnerBlockEntity ? 2 : b instanceof BaseContainerBlockEntity ? (byte) 1 : 0;
                    if (kind > 0 && at.size() < 64 && b.getBlockPos().getCenter().distanceTo(position()) < size()) {
                        at.add(b.getBlockPos().asLong());
                        what.add(kind);
                    }
                }
            }
        }
        CompoundTag t = new CompoundTag();
        t.putLongArray("at", at.stream().mapToLong(l -> l).toArray());
        byte[] kinds = new byte[what.size()];
        for (int i = 0; i < kinds.length; i++) {
            kinds[i] = what.get(i);
        }
        t.putByteArray("what", kinds);
        return t;
    }

    // ---------------------------------------------------------------- Thousand Gazes: the Seer's Sentence

    public static NightmareScene sentence(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power, LivingEntity foe) {
        NightmareScene s = spawn(level, caster, spell, spellLevel, Kind.SENTENCE, foe.position(), caster.getLookAngle(), SENTENCE_LIFE, power, 1);
        s.entityData.set(DATA_TARGET, foe.getId());
        s.entityData.set(DATA_END, foe.position().toVector3f());
        s.sound(ModSounds.NIGHTMARE_EYES.get(), 1.4f, .8f);
        return s;
    }

    /** Whether the foe is open to a blow right now. */
    public boolean open() {
        return form() == 1;
    }

    private void sentence(LivingEntity caster, int age) {
        LivingEntity foe = target();
        if (foe == null || !foe.isAlive()) {
            if (!ending()) {
                end(10);
            }
            return;
        }
        follow(foe, 0, 0, 0, 0);
        Vec3 at = foe.position();
        System.arraycopy(steps, 0, steps, 1, steps.length - 1);
        steps[0] = at;
        // It learns from what they do: one who stands still tells it little
        double moved = steps[1] == null ? 0 : at.distanceTo(steps[1]);
        this.entityData.set(DATA_FULL, Math.min(1, full() + (moved > .03 || foe.swinging ? 1 / 150f : 1 / 320f)));
        Vec3 old = null;
        int n = 0;
        for (int i = steps.length - 1; i > 0 && old == null; i--) {
            old = steps[i];
            n = i;
        }
        Vec3 goes = old == null ? Vec3.ZERO : at.subtract(old).scale(1.0 / n);
        this.entityData.set(DATA_END, at.add(goes.scale(6 + 10 * full())).toVector3f());
        boolean open = foe.isUsingItem() || foe.swinging || foe.hurtTime > 0 || !foe.onGround() && foe.getDeltaMovement().y < -.1;
        this.entityData.set(DATA_FORM, open ? 1 : 0);
    }

    /** How much harder the caster's blows land on the one it has learnt. */
    public float insight() {
        return 1 + (open() ? .5f : .25f) * full();
    }

    /** Whether the caster saw this blow of theirs coming: once in three seconds, when it has learnt enough. */
    public boolean foresees() {
        if (full() < .5f || sinceAct(0) < 60) {
            return false;
        }
        act();
        return true;
    }
}
