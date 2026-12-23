package com.waylays.arcanes.entity.rune;

import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.rune.AlchemyPrices;
import com.waylays.arcanes.spells.rune.RuneSpell;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The runes of Alchemy at work (violet and black, their writing red), each a kind of this scene.
 * <ul>
 * <li>{@link Kind#MARK}, {@link Kind#DOME}: the Arcane Dome's six marks, then the dome they raise. Inside it, the
 * offensive runes are cast again and again at everyone but the caster and their allies, and no foe walks out.</li>
 * <li>{@link Kind#LEGS}: the Sacrifice, spider legs of rune-stone on the caster's back that strike who comes near (or
 * whom the caster looks at, further off); the longer they are kept, the more the red lightning in them grows, and after
 * two minutes it turns on the caster.</li>
 * <li>{@link Kind#PORTAL}: the Portal of Judgement, on the ground or on a wall; who steps in is swallowed by the void
 * ({@link AlchemyPrices#swallow}); its caster stepping in is cleansed, or (crouching) makes it burst
 * ({@link Kind#BURST}).</li>
 * <li>{@link Kind#CHARGE}, {@link Kind#STONE}, {@link Kind#HOLD}: the Philosopher's Stone charged in the caster's hand,
 * thrown, then the red lightning it leaves on whom it struck, paralysing them five seconds in every ten, poisoned,
 * until the caster has taken enough blows.</li>
 * </ul>
 */
public class AlchemyRite extends SpellEffectEntity {
    public enum Kind { MARK, DOME, LEGS, PORTAL, CHARGE, STONE, HOLD, BURST }

    /** What the Sacrifice takes: the sight, the speed, the balance or some health. */
    public enum Sense { BLINDNESS, SLOWNESS, NAUSEA, HEALTH }

    /** Arcane Dome: how long a mark waits for the others, how often the dome casts its runes, at how many foes at once. */
    public static final int MARK_TIME = 6000, DOME_EVERY = 40, DOME_TARGETS = 3;
    /** Sacrifice: how often the legs look for someone to strike, how often at the same one, how far, how far at the one looked at. */
    public static final int LEGS_EVERY = 8, LEGS_SAME = 20;
    public static final float LEGS_REACH = 4.5f, LEGS_AIM = 7.5f;
    /** Sacrifice: how long before the red lightning turns on its caster, and how often it strikes them then. */
    public static final int BACKLASH = 2400, BACKLASH_EVERY = 60;
    /** The maximum health the Sacrifice of health takes. */
    public static final float SACRIFICED_HEALTH = 6;
    /** Portal of Judgement: its radius, how long before its caster can step in, how long the void holds its victims. */
    public static final float PORTAL_R = 1.3f;
    public static final int PORTAL_GRACE = 20, VOID_TIME = 80;
    /** Portal of Judgement: how long its burst is seen, and its radius. */
    public static final int BURST_TIME = 24;
    public static final float BURST_R = 5;
    /** Philosopher's Stone: how fast and how long it flies. */
    public static final float STONE_SPEED = .75f;
    public static final int STONE_TIME = 60;
    /** Philosopher's Stone's hold: its cycle (paralysed for the first part of it), and how long it can last at most. */
    public static final int HOLD_CYCLE = 200, HOLD_PARALYSIS = 100, HOLD_MAX = 3600;

    private static final net.minecraft.resources.ResourceLocation SACRIFICE_HEALTH = com.waylays.arcanes.ArcanesOublies.id("sacrifice");

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(AlchemyRite.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(AlchemyRite.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SIZE = SynchedEntityData.defineId(AlchemyRite.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> DATA_AIM = SynchedEntityData.defineId(AlchemyRite.class, EntityDataSerializers.VECTOR3);
    /** The caster (to draw the legs and the charge on), or -1. */
    private static final EntityDataAccessor<Integer> DATA_CASTER = SynchedEntityData.defineId(AlchemyRite.class, EntityDataSerializers.INT);
    /** The one it is on (the held), or the last one struck (the legs), or -1. */
    private static final EntityDataAccessor<Integer> DATA_TARGET = SynchedEntityData.defineId(AlchemyRite.class, EntityDataSerializers.INT);
    /** The game tick it last struck or swallowed someone, or -1000. */
    private static final EntityDataAccessor<Integer> DATA_FLASH = SynchedEntityData.defineId(AlchemyRite.class, EntityDataSerializers.INT);
    /** The game tick it came (how long the legs have been kept, where the hold is in its cycle). */
    private static final EntityDataAccessor<Integer> DATA_BORN = SynchedEntityData.defineId(AlchemyRite.class, EntityDataSerializers.INT);
    /** The legs: the sense given up; the hold: the blows its caster can still take; the burst: 1 if it cleansed. */
    private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(AlchemyRite.class, EntityDataSerializers.INT);

    @Nullable
    private AbstractSpell spell;
    private int spellLevel = 1;
    private float power = 1;
    private final Map<Integer, Integer> lastHurt = new HashMap<>();
    /** How many it struck or swallowed (read by the tests). */
    private int strikes;
    /** The legs: whether they strike only when told (a player's), till when the last order stands, when they last struck. */
    private boolean told;
    private int toldTill = -1, struckAt = -1000;

    public AlchemyRite(EntityType<? extends AlchemyRite> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** A scene of {@code kind} at {@code at}, facing {@code aim}, {@code size} big, lasting {@code life} ticks. */
    public static AlchemyRite spawn(Level level, @Nullable LivingEntity caster, @Nullable AbstractSpell spell, int spellLevel, Kind kind, Vec3 at, Vec3 aim,
                                    float size, int life, float power) {
        AlchemyRite s = new AlchemyRite(ModEntities.ALCHEMY_RITE.get(), level);
        s.setOwner(caster);
        s.spell = spell;
        s.spellLevel = spellLevel;
        s.power = power;
        Vec3 d = aim.lengthSqr() < 1.0E-6 ? new Vec3(0, 1, 0) : aim.normalize();
        s.entityData.set(DATA_KIND, kind.ordinal());
        s.entityData.set(DATA_LIFE, life);
        s.entityData.set(DATA_SIZE, size);
        s.entityData.set(DATA_AIM, new Vector3f((float) d.x, (float) d.y, (float) d.z));
        s.entityData.set(DATA_CASTER, caster == null ? -1 : caster.getId());
        s.entityData.set(DATA_BORN, (int) level.getGameTime());
        s.moveTo(at.x, at.y, at.z, caster == null ? 0 : caster.getYRot(), 0);
        level.addFreshEntity(s);
        return s;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, 0);
        builder.define(DATA_LIFE, 40);
        builder.define(DATA_SIZE, 1f);
        builder.define(DATA_AIM, new Vector3f(0, 1, 0));
        builder.define(DATA_CASTER, -1);
        builder.define(DATA_TARGET, -1);
        builder.define(DATA_FLASH, -1000);
        builder.define(DATA_BORN, 0);
        builder.define(DATA_STATE, 0);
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
        Vector3f a = this.entityData.get(DATA_AIM);
        return new Vec3(a.x, a.y, a.z);
    }

    /** Whether a portal stands on a wall (else on the ground). */
    public boolean onWall() {
        return Math.abs(this.entityData.get(DATA_AIM).y) < .5f;
    }

    @Nullable
    public Entity caster() {
        int id = this.entityData.get(DATA_CASTER);
        return id >= 0 ? level().getEntity(id) : null;
    }

    @Nullable
    public Entity target() {
        int id = this.entityData.get(DATA_TARGET);
        return id >= 0 ? level().getEntity(id) : null;
    }

    private void setTarget(@Nullable Entity e) {
        this.entityData.set(DATA_TARGET, e == null ? -1 : e.getId());
    }

    public int state() {
        return this.entityData.get(DATA_STATE);
    }

    private void setState(int v) {
        this.entityData.set(DATA_STATE, v);
    }

    /** Ticks since it came, with the partial tick (the same on every side, whenever it was first seen). */
    public float held(float partialTicks) {
        return (float) (level().getGameTime() - this.entityData.get(DATA_BORN)) + partialTicks;
    }

    /** Ticks since it last struck, with the partial tick. */
    public float sinceFlash(float partialTicks) {
        return ((int) level().getGameTime() - this.entityData.get(DATA_FLASH)) + partialTicks;
    }

    private void flash() {
        this.entityData.set(DATA_FLASH, (int) level().getGameTime());
    }

    public int strikes() {
        return strikes;
    }

    public float power() {
        return power;
    }

    /** The sense the Sacrifice took. */
    public Sense sense() {
        Sense[] all = Sense.values();
        return all[Mth.clamp(state(), 0, all.length - 1)];
    }

    /** The Philosopher's Stone's hold: whether its victim is paralysed now. */
    public boolean paralysing(float partialTicks) {
        return held(partialTicks) % HOLD_CYCLE < HOLD_PARALYSIS;
    }

    /** A number from 0 to 1 that hangs on {@code seed} alone. */
    public static float hash(int seed) {
        return RuneArt.hash(seed);
    }

    // ---------------------------------------------------------------- the work on the server

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    private void sound(Holder<SoundEvent> sound, float volume, float pitch) {
        sound(sound.value(), volume, pitch);
    }

    private List<LivingEntity> enemies(double radius, Vec3 at) {
        return SpellUtil.enemiesAround(level(), at, radius, getLivingOwner(), x -> true);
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

    private static void effect(LivingEntity e, Holder<MobEffect> effect, int ticks, int amplifier) {
        e.addEffect(new MobEffectInstance(effect, ticks, amplifier, false, true, true));
    }

    @Override
    public void tick() {
        super.tick();
        LivingEntity caster = getLivingOwner();
        Kind kind = getKind();
        if (!level().isClientSide && kind != Kind.BURST && kind != Kind.STONE && (caster == null || !caster.isAlive())) {
            // The runes of Alchemy die with their caster (or go when they leave)
            discard();
            return;
        }
        // Those worn go with their bearer
        if (kind == Kind.LEGS && caster != null) {
            follow(caster, 0);
        } else if (kind == Kind.CHARGE && caster != null) {
            follow(caster, 0, .62f, -.75f, -.2f);
        } else if (kind == Kind.HOLD && target() != null) {
            follow(target(), 0);
        }
        if (level().isClientSide) {
            return;
        }
        if (tickCount > getLife()) {
            discard();
            return;
        }
        switch (kind) {
            case MARK, BURST -> {
                // Only seen
            }
            case DOME -> dome(caster);
            case LEGS -> legs(caster);
            case PORTAL -> portal(caster);
            case CHARGE -> charge(caster);
            case STONE -> stone(caster);
            case HOLD -> hold(caster);
        }
    }

    // ---------------------------------------------------------------- Arcane Dome

    private void dome(LivingEntity caster) {
        float r = getSize();
        Vec3 c = position();
        if (tickCount == 1) {
            sound(SoundEvents.END_PORTAL_SPAWN, 2, .6f);
            sound(SoundEvents.WITHER_SPAWN, .6f, 1.6f);
            SpellUtil.cameraShake(level(), c, 20, r + 8);
        }
        List<LivingEntity> inside = new ArrayList<>(enemies(r, c));
        // No foe walks out: the dome's wall throws them back in
        for (LivingEntity e : inside) {
            Vec3 out = e.position().subtract(c).multiply(1, 0, 1);
            double d = out.length();
            if (d > r - 1.2 && d > .1) {
                Vec3 n = out.scale(1 / d);
                if (e.getDeltaMovement().dot(n) > -.1) {
                    e.setDeltaMovement(n.scale(-.6).add(0, .2, 0));
                    e.hurtMarked = true;
                }
            }
        }
        if (tickCount < 20 || tickCount % DOME_EVERY != 0 || inside.isEmpty()) {
            return;
        }
        // The offensive runes cast at those inside, a few at a time, each its own
        List<RuneSpell> runes = RuneSpell.domeRunes();
        if (runes.isEmpty()) {
            return;
        }
        int round = tickCount / DOME_EVERY;
        for (int k = 0; k < Math.min(DOME_TARGETS, inside.size()); k++) {
            LivingEntity e = inside.get((round * DOME_TARGETS + k) % inside.size());
            for (int tries = 0; tries < runes.size(); tries++) {
                RuneSpell rune = runes.get(Math.floorMod(random.nextInt(runes.size()) + tries, runes.size()));
                if (rune.domeStrike(level(), spellLevel, caster, e)) {
                    strikes++;
                    break;
                }
            }
        }
        flash();
        sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 2, .5f);
    }

    // ---------------------------------------------------------------- Sacrifice

    /** The Sacrifice of {@code caster} at work, if one is. */
    @Nullable
    public static AlchemyRite legsOf(LivingEntity caster) {
        for (AlchemyRite r : caster.level().getEntitiesOfClass(AlchemyRite.class, caster.getBoundingBox().inflate(6),
                r -> r.isAlive() && r.getKind() == Kind.LEGS && caster.getUUID().equals(r.getOwnerUUID()))) {
            return r;
        }
        return null;
    }

    /** Starts the Sacrifice on {@code caster}: a sense chosen at random is given up. */
    public static AlchemyRite sacrifice(Level level, LivingEntity caster, @Nullable AbstractSpell spell, int spellLevel, float power) {
        AlchemyRite r = spawn(level, caster, spell, spellLevel, Kind.LEGS, caster.position(), new Vec3(0, 1, 0), 1, Integer.MAX_VALUE, power);
        r.told = caster instanceof net.minecraft.world.entity.player.Player;
        Sense sense = Sense.values()[caster.getRandom().nextInt(Sense.values().length)];
        r.setState(sense.ordinal());
        r.giveUp(caster);
        return r;
    }

    /** The sense given up, kept away while the legs are on. */
    private void giveUp(LivingEntity caster) {
        switch (sense()) {
            case BLINDNESS -> effect(caster, MobEffects.BLINDNESS, 50, 0);
            case SLOWNESS -> effect(caster, MobEffects.MOVEMENT_SLOWDOWN, 50, 1);
            case NAUSEA -> effect(caster, MobEffects.CONFUSION, 120, 0);
            case HEALTH -> {
                AttributeInstance max = caster.getAttribute(Attributes.MAX_HEALTH);
                if (max != null && max.getModifier(SACRIFICE_HEALTH) == null) {
                    max.addTransientModifier(new AttributeModifier(SACRIFICE_HEALTH, -Math.min(SACRIFICED_HEALTH, max.getValue() - 2),
                            AttributeModifier.Operation.ADD_VALUE));
                    if (caster.getHealth() > caster.getMaxHealth()) {
                        caster.setHealth(caster.getMaxHealth());
                    }
                }
            }
        }
    }

    /** The sense given back (the legs gone). */
    private void giveBack(LivingEntity caster) {
        switch (sense()) {
            case BLINDNESS -> caster.removeEffect(MobEffects.BLINDNESS);
            case SLOWNESS -> caster.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            case NAUSEA -> caster.removeEffect(MobEffects.CONFUSION);
            case HEALTH -> {
                AttributeInstance max = caster.getAttribute(Attributes.MAX_HEALTH);
                if (max != null) {
                    max.removeModifier(SACRIFICE_HEALTH);
                }
            }
        }
    }

    /** Whether the legs were sent away by their caster's cast (Iron's recast closes on its own then). */
    private boolean sentAway;

    /** The Sacrifice's caster sent the legs away (cast again). */
    public void sentAway() {
        sentAway = true;
        discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && getLivingOwner() instanceof LivingEntity caster) {
            if (getKind() == Kind.LEGS) {
                giveBack(caster);
                if (!sentAway) {
                    com.waylays.arcanes.spells.rune.SacrificeSpell.closeRecast(caster);
                }
            } else if (getKind() == Kind.PORTAL) {
                lift(caster);
            }
        }
        super.remove(reason);
    }

    /** The foe the legs strike now: the one looked at further off, else the nearest. */
    @Nullable
    private LivingEntity legsTarget(LivingEntity caster) {
        Vec3 eye = caster.getEyePosition(), end = eye.add(caster.getLookAngle().scale(LEGS_AIM));
        LivingEntity best = null;
        double bestD = Double.MAX_VALUE;
        for (LivingEntity e : enemies(LEGS_AIM + 1, caster.position())) {
            if (!ready(e)) {
                continue;
            }
            double d = e.distanceTo(caster);
            if (d <= LEGS_AIM && e.getBoundingBox().inflate(.3).clip(eye, end).isPresent()) {
                return e;
            }
            if (d <= LEGS_REACH && d < bestD) {
                bestD = d;
                best = e;
            }
        }
        return best;
    }

    private boolean ready(LivingEntity e) {
        Integer last = lastHurt.get(e.getId());
        return last == null || tickCount - last >= LEGS_SAME;
    }

    /** The legs are told to strike: at once, or as soon as they are ready again. */
    public void strike() {
        toldTill = Math.max(tickCount + 1, struckAt + LEGS_EVERY);
    }

    /** From now on these legs strike only when told, whoever's they are (the tests). */
    public void waitForOrders() {
        told = true;
    }

    private void legs(LivingEntity caster) {
        if (tickCount == 1) {
            sound(SoundEvents.SPIDER_AMBIENT, 1.2f, .5f);
            sound(SoundEvents.DEEPSLATE_BREAK, 1.2f, .6f);
        }
        if (tickCount % 20 == 0) {
            giveUp(caster);
        }
        int kept = tickCount;
        if (kept >= BACKLASH && (kept - BACKLASH) % BACKLASH_EVERY == 0) {
            // The red lightning turns on its caster, harder each minute it is kept on
            float minutes = (kept - BACKLASH) / 1200f;
            caster.hurt(level().damageSources().magic(), Math.min(8, 1 + minutes * 1.5f));
            if (minutes >= 1) {
                effect(caster, MobEffects.WEAKNESS, BACKLASH_EVERY + 20, 0);
            }
            if (minutes >= 2) {
                effect(caster, MobEffects.WITHER, 40, 0);
            }
            sound(SoundEvents.LIGHTNING_BOLT_IMPACT, .5f, 1.8f);
        }
        // A player's wait for the right button; a creature's, that has none, strike by themselves
        if (told ? tickCount > toldTill || tickCount - struckAt < LEGS_EVERY : tickCount % LEGS_EVERY != 0) {
            return;
        }
        LivingEntity e = legsTarget(caster);
        if (e == null) {
            return;
        }
        toldTill = -1;
        struckAt = tickCount;
        lastHurt.put(e.getId(), tickCount);
        if (hurt(e, power)) {
            Vec3 out = e.position().subtract(caster.position()).multiply(1, 0, 1);
            out = out.lengthSqr() < 1.0E-4 ? caster.getLookAngle().multiply(1, 0, 1) : out.normalize();
            e.setDeltaMovement(e.getDeltaMovement().add(out.scale(.9)).add(0, .35, 0));
            e.hurtMarked = true;
            effect(e, random.nextBoolean() ? MobEffects.WITHER : MobEffects.DARKNESS, random.nextBoolean() ? 80 : 100, 0);
        }
        setTarget(e);
        flash();
        sound(SoundEvents.SPIDER_STEP, 1.5f, .6f);
        sound(SoundEvents.PLAYER_ATTACK_STRONG, 1, .7f);
        SpellUtil.particles(level(), ParticleTypes.WITCH, e.getX(), e.getY() + e.getBbHeight() * .6, e.getZ(), 8, .3, .3, .3, .05);
    }

    // ---------------------------------------------------------------- Portal of Judgement

    /** Whether {@code e} stands on this portal (on the ground) or walks into it (on a wall). */
    public boolean takes(LivingEntity e) {
        Vec3 n = aim(), c = position();
        float r = getSize();
        if (!onWall()) {
            double dy = e.getY() - c.y;
            return dy > -.4 && dy < .7 && Math.hypot(e.getX() - c.x, e.getZ() - c.z) <= r;
        }
        Vec3 d = e.getBoundingBox().getCenter().subtract(c);
        double along = d.dot(n);
        double across = d.subtract(n.scale(along)).length();
        return along > -.3 && along < e.getBbWidth() * .5 + .35 && across <= r + .1;
    }

    /** Where one swallowed is put back: their own place, a step off the portal so it does not take them again. */
    private Vec3 putBack(LivingEntity e) {
        Vec3 c = position();
        if (onWall()) {
            Vec3 n = aim();
            return new Vec3(e.getX() + n.x * .9, e.getY(), e.getZ() + n.z * .9);
        }
        Vec3 out = e.position().subtract(c).multiply(1, 0, 1);
        if (out.lengthSqr() < .01) {
            Vec3 look = e.getLookAngle().multiply(1, 0, 1);
            out = look.lengthSqr() < .01 ? new Vec3(1, 0, 0) : look.scale(-1);
        }
        out = out.normalize();
        Vec3 at = new Vec3(c.x + out.x * (getSize() + .7), e.getY(), c.z + out.z * (getSize() + .7));
        return SpellUtil.groundAt(level(), at, 3, 2);
    }

    private void portal(LivingEntity caster) {
        if (tickCount == 1) {
            sound(SoundEvents.END_PORTAL_FRAME_FILL, 1.5f, .5f);
            sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.5f, .6f);
        }
        if (tickCount % 20 == 1) {
            // Holding a portal open weighs on its caster
            effect(caster, MobEffects.MOVEMENT_SLOWDOWN, 30, 0);
            effect(caster, MobEffects.DIG_SLOWDOWN, 30, 0);
        }
        if (tickCount % 40 == 0) {
            sound(SoundEvents.PORTAL_AMBIENT, .4f, 1.4f);
        }
        float r = getSize();
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r + 1.5),
                e -> e.isAlive() && !e.isSpectator() && !AlchemyPrices.inVoid(e))) {
            if (!takes(e)) {
                continue;
            }
            if (e == caster) {
                if (tickCount >= PORTAL_GRACE) {
                    use(caster);
                    return;
                }
                continue;
            }
            if (SpellUtil.isAlly(caster, e)) {
                continue;
            }
            AlchemyPrices.swallow(e, caster, spell, putBack(e), VOID_TIME, power / 3);
            strikes++;
            flash();
            setTarget(e);
            sound(SoundEvents.ENDERMAN_TELEPORT, 1.2f, .5f);
            sound(SoundEvents.WARDEN_SONIC_CHARGE, .5f, 1.8f);
        }
    }

    /** The caster steps into their own portal: cleansed of every harm, or (crouching) the portal bursts. Either way it closes. */
    public void use(LivingEntity caster) {
        boolean burst = caster.isShiftKeyDown();
        Vec3 c = onWall() ? position().add(aim().scale(.8)) : position();
        AlchemyRite b = spawn(level(), caster, spell, spellLevel, Kind.BURST, c, aim(), burst ? BURST_R : 2, BURST_TIME, power);
        b.setState(burst ? 0 : 1);
        if (burst) {
            for (LivingEntity e : enemies(BURST_R, c)) {
                if (hurt(e, power * 1.5f)) {
                    Vec3 out = e.position().subtract(c).multiply(1, 0, 1);
                    out = out.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : out.normalize();
                    e.setDeltaMovement(out.scale(1.1).add(0, .5, 0));
                    e.hurtMarked = true;
                }
            }
            sound(SoundEvents.GENERIC_EXPLODE, 2, .8f);
            sound(SoundEvents.WARDEN_SONIC_BOOM, .6f, 1.4f);
            SpellUtil.particles(level(), ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + .5, c.z, 1, 0, 0, 0, 0);
            SpellUtil.cameraShake(level(), c, 12, 12);
        } else {
            for (MobEffectInstance fx : new ArrayList<>(caster.getActiveEffects())) {
                if (fx.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                    caster.removeEffect(fx.getEffect());
                }
            }
            caster.clearFire();
            sound(SoundEvents.BEACON_POWER_SELECT, 1.5f, 1.4f);
            sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.5f, 1.6f);
        }
        b.strikes = strikes;
        discard();
    }

    /** The weight of a portal lifts as it closes (unless another of the caster's is still open). */
    private void lift(LivingEntity caster) {
        boolean other = !level().getEntitiesOfClass(AlchemyRite.class, caster.getBoundingBox().inflate(96),
                r -> r != this && r.isAlive() && r.getKind() == Kind.PORTAL && caster.getUUID().equals(r.getOwnerUUID())).isEmpty();
        if (!other) {
            clearShort(caster, MobEffects.MOVEMENT_SLOWDOWN);
            clearShort(caster, MobEffects.DIG_SLOWDOWN);
        }
    }

    /** Takes off {@code effect} if it is no more than the portal's short one. */
    private static void clearShort(LivingEntity e, Holder<MobEffect> effect) {
        MobEffectInstance fx = e.getEffect(effect);
        if (fx != null && fx.getAmplifier() == 0 && fx.getDuration() <= 30) {
            e.removeEffect(effect);
        }
    }

    // ---------------------------------------------------------------- Philosopher's Stone

    /** The stone being charged in {@code caster}'s hand, if one is. */
    @Nullable
    public static AlchemyRite chargeOf(LivingEntity caster) {
        for (AlchemyRite r : caster.level().getEntitiesOfClass(AlchemyRite.class, caster.getBoundingBox().inflate(4),
                r -> r.isAlive() && r.getKind() == Kind.CHARGE && caster.getUUID().equals(r.getOwnerUUID()))) {
            return r;
        }
        return null;
    }

    private void charge(LivingEntity caster) {
        if (tickCount % 8 == 0) {
            sound(SoundEvents.AMETHYST_BLOCK_RESONATE, .6f, .6f + tickCount / 40f);
        }
        if (tickCount % 5 == 0 && tickCount > getLife() / 3) {
            sound(SoundEvents.LIGHTNING_BOLT_IMPACT, .25f + tickCount / 160f, 2);
        }
        // A player who let go of the cast lets go of the stone
        if (caster instanceof ServerPlayer p && tickCount > 4 && !MagicData.getPlayerMagicData(p).isCasting()) {
            discard();
        }
    }

    private void stone(@Nullable LivingEntity caster) {
        Vec3 from = position(), dir = aim(), to = from.add(dir.scale(STONE_SPEED));
        if (tickCount == 1) {
            sound(SoundEvents.WARDEN_SONIC_CHARGE, 1, 1.4f);
        }
        // What it meets first: a foe, or a wall
        var block = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 stop = block.getType() == HitResult.Type.MISS ? to : block.getLocation();
        LivingEntity hit = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(from, stop).inflate(1),
                e -> e.isAlive() && e != caster && !e.isSpectator() && (caster == null || !SpellUtil.isAlly(caster, e)))) {
            var on = e.getBoundingBox().inflate(.45).clip(from, stop);
            if (on.isPresent() && on.get().distanceToSqr(from) < best) {
                best = on.get().distanceToSqr(from);
                hit = e;
            }
        }
        if (hit != null) {
            bind(caster, hit);
            discard();
            return;
        }
        if (block.getType() != HitResult.Type.MISS) {
            spawn(level(), caster, spell, spellLevel, Kind.BURST, stop, dir.scale(-1), 1.5f, 14, power).setState(2);
            sound(SoundEvents.DEEPSLATE_BREAK, 1.5f, .7f);
            discard();
            return;
        }
        setPos(to.x, to.y, to.z);
    }

    /** The stone strikes {@code victim}: red lightning stays on them. */
    private void bind(@Nullable LivingEntity caster, LivingEntity victim) {
        for (AlchemyRite old : level().getEntitiesOfClass(AlchemyRite.class, victim.getBoundingBox().inflate(2),
                r -> r.getKind() == Kind.HOLD && r.target() == victim)) {
            old.discard();
        }
        AlchemyRite h = spawn(level(), caster, spell, spellLevel, Kind.HOLD, victim.position(), new Vec3(0, 1, 0), victim.getBbWidth(), HOLD_MAX, power);
        h.setTarget(victim);
        h.setState(holdBlows(spellLevel));
        hurt(victim, power);
        sound(SoundEvents.LIGHTNING_BOLT_IMPACT, 1.2f, 1.2f);
        sound(SoundEvents.DEEPSLATE_BREAK, 1.5f, .5f);
    }

    /** How many blows the caster can take before the hold breaks. */
    public static int holdBlows(int spellLevel) {
        return 3 + (spellLevel + 1) / 2;
    }

    private void hold(@Nullable LivingEntity caster) {
        Entity t = target();
        if (!(t instanceof LivingEntity victim) || !victim.isAlive() || caster == null || caster.distanceTo(victim) > 48 || caster.level() != level()) {
            discard();
            return;
        }
        if (state() <= 0) {
            // The caster took enough blows: the lightning lets go
            sound(SoundEvents.GLASS_BREAK, 1.5f, .6f);
            SpellUtil.particles(level(), ParticleTypes.CRIT, victim.getX(), victim.getY() + victim.getBbHeight() * .5, victim.getZ(), 20, .4, .6, .4, .2);
            discard();
            return;
        }
        int phase = (int) (held(0) % HOLD_CYCLE);
        if (phase < HOLD_PARALYSIS && (phase % 10 == 0 || !victim.hasEffect(ModEffects.PARALYSED))) {
            // Paralysed (and poisoned) to the end of this part of the cycle, whatever took it off meanwhile
            int left = HOLD_PARALYSIS - phase;
            if (!victim.hasEffect(ModEffects.PARALYSED)) {
                flash();
                sound(SoundEvents.LIGHTNING_BOLT_IMPACT, 1, 1.5f);
            }
            effect(victim, ModEffects.PARALYSED, left, 0);
            effect(victim, MobEffects.POISON, left, 0);
        }
        if (tickCount % 30 == 0) {
            sound(SoundEvents.BEE_LOOP_AGGRESSIVE, .25f, .5f);
        }
    }

    /** {@code caster} took a blow: each hold of theirs loses its grip by one. */
    public static void blowTaken(LivingEntity caster) {
        for (AlchemyRite r : caster.level().getEntitiesOfClass(AlchemyRite.class, caster.getBoundingBox().inflate(50),
                r -> r.isAlive() && r.getKind() == Kind.HOLD && caster.getUUID().equals(r.getOwnerUUID()))) {
            r.setState(r.state() - 1);
            r.flash();
        }
    }

    // ---------------------------------------------------------------- not kept

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    /** Whether {@code e} is one this scene's legs struck last (read by the tests). */
    public boolean struck(Entity e) {
        return lastHurt.containsKey(e.getId());
    }

    /** The one its caster is in the eyes of the others: a player (for the messages). */
    @Nullable
    public Player casterPlayer() {
        return getLivingOwner() instanceof Player p ? p : null;
    }
}
