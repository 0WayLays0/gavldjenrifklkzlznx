package com.waylays.arcanes.entity.rune;

import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.spells.SpellUtil;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.Holder;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The newer Rune Magic spells at work, in the school's violet and magenta (the Alchemy ones in gold and magenta), each
 * a kind of this scene. Offensive: a flock of rune-crows streaking ahead ({@link Kind#CROWS}), spectral chains rising
 * from a circle to bind ({@link Kind#CHAINS}), spikes of deepslate bursting from the ground in a wave ({@link Kind#RUPTURE}).
 * Defensive: a sphere that stops what is thrown at it ({@link Kind#AEGIS}), chains circling the caster and lashing out
 * ({@link Kind#CHAIN_WARD}), a sigil that turns the next blow back in slashes ({@link Kind#COUNTER}). Support: a chain
 * binding the caster's life to an ally's ({@link Kind#LINK}), runes of speed ({@link Kind#HASTE}), a standing stone of deepslate as a beacon
 * ({@link Kind#BEACON}). Alchemy: the Arcane Dome's marks and the dome itself ({@link Kind#MARK}, {@link Kind#DOME}),
 * the field of spikes paid in blood ({@link Kind#BLOOD}), the exchange of life ({@link Kind#EXCHANGE}), the circle that
 * transmutes ({@link Kind#TRANSMUTE}), the philosopher's rune ({@link Kind#PHILOSOPHER}). None summons anything.
 */
public class RuneArt extends SpellEffectEntity {
    public enum Kind { CROWS, CHAINS, RUPTURE, AEGIS, CHAIN_WARD, COUNTER, LINK, HASTE, BEACON, MARK, DOME, BLOOD, EXCHANGE, TRANSMUTE, PHILOSOPHER }

    /** Rune Crows: how far and how wide they sweep, how fast, how long they are seen after. */
    public static final float CROWS_REACH = 14, CROWS_WIDTH = 1.7f;
    public static final int CROWS_FLIGHT = 14, CROWS_AFTER = 12;
    /** Spectral Chains: their radius, how long they rise, how long they hold, how often they bite. */
    public static final float CHAINS_R = 4.5f;
    public static final int CHAINS_RISE = 8, CHAINS_HOLD = 60, CHAINS_EVERY = 20;
    /** Rune Rupture: how long its wave takes to run out, how long the spikes stand. */
    public static final int RUPTURE_WAVE = 10, RUPTURE_TIME = 34;
    /** Rune Aegis: its radius. */
    public static final float AEGIS_R = 3;
    /** Chain Ward: how near the chains lash, how often at the same foe. */
    public static final float WARD_REACH = 3.6f;
    public static final int WARD_EVERY = 20;
    /** Counter Rune: how long the slashes are seen once it answers. */
    public static final int COUNTER_SLASH = 14;
    /** Soul Link: how often the ally is healed. */
    public static final int LINK_EVERY = 20;
    /** Haste Rune: how long its runes are seen. */
    public static final int HASTE_TIME = 30;
    /** Rune Beacon: its radius, how often it acts. */
    public static final float BEACON_R = 7;
    public static final int BEACON_EVERY = 20;
    /** Arcane Dome: how long a mark waits; how often the dome poisons, how often it strikes. */
    public static final int MARK_TIME = 2400, DOME_EVERY = 20, DOME_STRIKE_EVERY = 60;
    /** Blood Price: its radius, how long the spikes stand. */
    public static final float BLOOD_R = 6;
    public static final int BLOOD_TIME = 40;
    /** Transmutation Circle: its radius, how often it transmutes. */
    public static final float TRANSMUTE_R = 5;
    public static final int TRANSMUTE_EVERY = 20;

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(RuneArt.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(RuneArt.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SIZE = SynchedEntityData.defineId(RuneArt.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> DATA_AIM = SynchedEntityData.defineId(RuneArt.class, EntityDataSerializers.VECTOR3);
    /** The caster (to draw from), or -1. */
    private static final EntityDataAccessor<Integer> DATA_CASTER = SynchedEntityData.defineId(RuneArt.class, EntityDataSerializers.INT);
    /** The one it is tied to (the linked ally, the foe answered, the one healed), or -1. */
    private static final EntityDataAccessor<Integer> DATA_TARGET = SynchedEntityData.defineId(RuneArt.class, EntityDataSerializers.INT);
    /** Those it holds (the chains' prey, the hastened), as "id,id,...". */
    private static final EntityDataAccessor<String> DATA_HELD = SynchedEntityData.defineId(RuneArt.class, EntityDataSerializers.STRING);
    /** The last time it struck or was struck (a flash, a lash, the counter's answer): the game tick, or -1000. */
    private static final EntityDataAccessor<Integer> DATA_FLASH = SynchedEntityData.defineId(RuneArt.class, EntityDataSerializers.INT);

    @Nullable
    private AbstractSpell spell;
    private float power = 1;
    private Vec3 from = Vec3.ZERO;
    private final Set<Integer> hit = new HashSet<>();
    private final Map<Integer, Integer> lastHurt = new HashMap<>();
    private final List<Integer> held = new ArrayList<>();
    /** How many it struck (read by the tests). */
    private int strikes;

    public RuneArt(EntityType<? extends RuneArt> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** A scene of {@code kind} at {@code at}, going {@code aim}, {@code size} big, lasting {@code life} ticks. */
    public static RuneArt spawn(Level level, @Nullable LivingEntity caster, @Nullable AbstractSpell spell, Kind kind, Vec3 at, Vec3 aim, float size, int life,
                                float power) {
        RuneArt s = new RuneArt(ModEntities.RUNE_ART.get(), level);
        s.setOwner(caster);
        s.spell = spell;
        s.power = power;
        s.from = at;
        Vec3 d = aim.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : aim.normalize();
        s.entityData.set(DATA_KIND, kind.ordinal());
        s.entityData.set(DATA_LIFE, life);
        s.entityData.set(DATA_SIZE, size);
        s.entityData.set(DATA_AIM, new Vector3f((float) d.x, (float) d.y, (float) d.z));
        s.entityData.set(DATA_CASTER, caster == null ? -1 : caster.getId());
        s.moveTo(at.x, at.y, at.z, (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), 0);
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
        builder.define(DATA_HELD, "");
        builder.define(DATA_FLASH, -1000);
    }

    // ---------------------------------------------------------------- what the renderer and the spells read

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

    public void setTarget(@Nullable Entity e) {
        this.entityData.set(DATA_TARGET, e == null ? -1 : e.getId());
    }

    /** Those it holds, as the client sees them. */
    public List<Entity> held() {
        List<Entity> out = new ArrayList<>();
        for (String s : this.entityData.get(DATA_HELD).split(",")) {
            if (!s.isEmpty()) {
                try {
                    Entity e = level().getEntity(Integer.parseInt(s));
                    if (e != null) {
                        out.add(e);
                    }
                } catch (NumberFormatException ignored) {
                    // A broken list holds no one
                }
            }
        }
        return out;
    }

    /** Those it holds (or shows its runes on), at most twelve. */
    public void hold(List<? extends Entity> list) {
        held.clear();
        StringBuilder b = new StringBuilder();
        for (Entity e : list) {
            if (held.size() >= 12) {
                break;
            }
            held.add(e.getId());
            b.append(b.isEmpty() ? "" : ",").append(e.getId());
        }
        this.entityData.set(DATA_HELD, b.toString());
    }

    /** Ticks since it last flashed (struck or was struck), with the partial tick. */
    public float sinceFlash(float partialTicks) {
        return (int) level().getGameTime() + partialTicks - this.entityData.get(DATA_FLASH);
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

    /** A number from 0 to 1 that hangs on {@code seed} alone. */
    public static float hash(int seed) {
        int h = seed * 0x27D4EB2D;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }

    /** Where the {@code k}-th spike of a Rune Rupture or a Blood Price stands, relative to its middle (the same on every side). */
    public static Vec3 spike(int id, int k, float radius) {
        float a = hash(id * 613 + k * 37) * Mth.TWO_PI;
        float r = radius * (.2f + .8f * Mth.sqrt(hash(id * 911 + k * 53)));
        return new Vec3(Mth.cos(a) * r, 0, Mth.sin(a) * r);
    }

    // ---------------------------------------------------------------- the work on the server

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    private List<LivingEntity> enemies(double radius, Vec3 at) {
        return SpellUtil.enemiesAround(level(), at, radius, getLivingOwner(), x -> true);
    }

    /** The caster and their allies within {@code radius} of {@code at}. */
    private List<LivingEntity> allies(double radius, Vec3 at) {
        LivingEntity caster = getLivingOwner();
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius),
                e -> e.isAlive() && e.position().distanceTo(at) <= radius && (e == caster || caster != null && SpellUtil.isAlly(caster, e)));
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

    private boolean hurtEvery(LivingEntity e, float amount, int every) {
        Integer last = lastHurt.get(e.getId());
        if (last != null && tickCount - last < every) {
            return false;
        }
        lastHurt.put(e.getId(), tickCount);
        return hurt(e, amount);
    }

    private static void effect(LivingEntity e, Holder<MobEffect> effect, int ticks, int amplifier) {
        e.addEffect(new MobEffectInstance(effect, ticks, amplifier, false, true, true));
    }

    @Override
    public void tick() {
        super.tick();
        LivingEntity caster = getLivingOwner();
        // The scenes worn by the caster go with them (a Soul Link too, so the ally's blows always find it)
        if (caster != null && (getKind() == Kind.AEGIS || getKind() == Kind.CHAIN_WARD || getKind() == Kind.COUNTER || getKind() == Kind.LINK)) {
            follow(caster, 0);
        }
        if (level().isClientSide) {
            return;
        }
        if (tickCount > getLife()) {
            discard();
            return;
        }
        switch (getKind()) {
            case CROWS -> crows();
            case CHAINS -> chains();
            case RUPTURE -> rupture(getSize());
            case AEGIS -> aegis(caster);
            case CHAIN_WARD -> chainWard(caster);
            case COUNTER -> {
                if (caster == null || !caster.isAlive()) {
                    discard();
                }
            }
            case LINK -> link(caster);
            case BEACON -> beacon();
            case MARK -> {
                if (caster == null || !caster.isAlive()) {
                    discard();
                }
            }
            case DOME -> dome(caster);
            case BLOOD -> rupture(BLOOD_R);
            case TRANSMUTE -> transmute(caster);
            case HASTE, EXCHANGE, PHILOSOPHER -> {
                // Only seen: their work was done at the cast
            }
        }
    }

    /** The crows' front, as far as they have flown. */
    public Vec3 crowsHead(float age) {
        return from.add(aim().scale(CROWS_REACH * Math.min(1, age / CROWS_FLIGHT)));
    }

    private void crows() {
        if (tickCount == 1) {
            sound(SoundEvents.PHANTOM_FLAP, 1.4f, .7f);
            sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1, .5f);
        }
        if (tickCount > CROWS_FLIGHT + 1) {
            return;
        }
        Vec3 a = crowsHead(tickCount - 1), b = crowsHead(tickCount);
        for (LivingEntity e : enemies(CROWS_REACH + 2, from)) {
            if (!hit.contains(e.getId()) && distanceToSegment(e.position().add(0, e.getBbHeight() * .5, 0), a, b) < CROWS_WIDTH + e.getBbWidth() * .5) {
                hit.add(e.getId());
                hurt(e, power);
                effect(e, MobEffects.WEAKNESS, 80, 0);
                effect(e, MobEffects.MOVEMENT_SLOWDOWN, 40, 1);
                flash();
            }
        }
    }

    private static double distanceToSegment(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double l = ab.lengthSqr();
        double t = l < 1.0E-6 ? 0 : Mth.clamp(p.subtract(a).dot(ab) / l, 0, 1);
        return p.distanceTo(a.add(ab.scale(t)));
    }

    private void chains() {
        if (tickCount == 1) {
            sound(SoundEvents.CHAIN_PLACE, 2, .6f);
            sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.5f, .6f);
        }
        if (tickCount == CHAINS_RISE) {
            hold(enemies(CHAINS_R, position()));
            sound(SoundEvents.CHAIN_BREAK, 2, .5f);
        }
        if (tickCount < CHAINS_RISE) {
            return;
        }
        for (int id : held) {
            if (level().getEntity(id) instanceof LivingEntity e && e.isAlive()) {
                // Held where it stands: no step, no jump
                e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0);
                e.hurtMarked = true;
                effect(e, MobEffects.MOVEMENT_SLOWDOWN, 10, 6);
                if (hurtEvery(e, power * .5f, CHAINS_EVERY)) {
                    flash();
                }
            }
        }
    }

    /** The wave of spikes running out to {@code radius}: each foe struck once, thrown up, as it reaches them. */
    private void rupture(float radius) {
        if (tickCount == 1) {
            sound(SoundEvents.DEEPSLATE_BREAK, 2, .6f);
            sound(SoundEvents.GENERIC_EXPLODE.value(), .6f, 1.4f);
        }
        if (tickCount > RUPTURE_WAVE + 1) {
            return;
        }
        float reach = radius * Math.min(1, tickCount / (float) RUPTURE_WAVE);
        for (LivingEntity e : enemies(radius + 1, position())) {
            double d = Math.hypot(e.getX() - getX(), e.getZ() - getZ());
            if (d <= reach + .5 && hit.add(e.getId())) {
                hurt(e, power);
                e.setDeltaMovement(e.getDeltaMovement().add(0, .75, 0));
                e.hurtMarked = true;
            }
        }
        if (tickCount % 3 == 0) {
            sound(SoundEvents.DEEPSLATE_BRICKS_BREAK, 1.2f, .8f + .1f * tickCount / 3);
        }
    }

    private void aegis(@Nullable LivingEntity caster) {
        if (caster == null || !caster.isAlive()) {
            discard();
            return;
        }
        if (tickCount == 1) {
            sound(SoundEvents.BEACON_ACTIVATE, 1, 1.6f);
        }
        Vec3 c = position().add(0, 1, 0);
        // What is thrown at it stops at its edge
        for (Projectile p : level().getEntitiesOfClass(Projectile.class, new AABB(c, c).inflate(AEGIS_R + 1.5))) {
            Entity owner = p.getOwner();
            if (owner == caster || owner != null && SpellUtil.isAlly(caster, owner)) {
                continue;
            }
            if (p.position().distanceTo(c) <= AEGIS_R + .8 && p.getDeltaMovement().dot(c.subtract(p.position())) > 0) {
                p.discard();
                flash();
                sound(SoundEvents.AMETHYST_BLOCK_HIT, 1.5f, 1.2f);
            }
        }
        for (LivingEntity a : allies(AEGIS_R, c)) {
            effect(a, MobEffects.DAMAGE_RESISTANCE, 20, 0);
        }
        if (tickCount % 10 == 0) {
            for (LivingEntity e : enemies(AEGIS_R, c)) {
                Vec3 out = e.position().subtract(c).multiply(1, 0, 1);
                out = out.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : out.normalize();
                e.setDeltaMovement(out.scale(.55).add(0, .15, 0));
                e.hurtMarked = true;
            }
        }
    }

    private void chainWard(@Nullable LivingEntity caster) {
        if (caster == null || !caster.isAlive()) {
            discard();
            return;
        }
        if (tickCount == 1) {
            sound(SoundEvents.CHAIN_PLACE, 1.5f, .8f);
        }
        Vec3 c = caster.position().add(0, caster.getBbHeight() * .5, 0);
        for (LivingEntity e : enemies(WARD_REACH, c)) {
            if (hurtEvery(e, power, WARD_EVERY)) {
                Vec3 out = e.position().subtract(caster.position()).multiply(1, 0, 1);
                out = out.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : out.normalize();
                e.setDeltaMovement(out.scale(.7).add(0, .25, 0));
                e.hurtMarked = true;
                setTarget(e);
                flash();
                sound(SoundEvents.CHAIN_HIT, 1.5f, .9f);
            }
        }
    }

    /**
     * The Counter Rune's answer: the blow it was struck with is taken (by the event, in RuneDebts), and {@code attacker}
     * is slashed three times. The sigil then fades with the slashes.
     */
    public void answer(@Nullable LivingEntity attacker) {
        answered = true;
        flash();
        setTarget(attacker);
        this.entityData.set(DATA_LIFE, tickCount + COUNTER_SLASH + 6);
        sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.5f, .7f);
        sound(SoundEvents.DEEPSLATE_BREAK, 1.2f, 1.4f);
        if (attacker != null) {
            for (int i = 0; i < 3; i++) {
                hurtFresh(attacker, power);
            }
        }
    }

    /** A strike that ignores the game's short guard after a hit (three slashes are three blows). */
    private void hurtFresh(LivingEntity e, float amount) {
        e.invulnerableTime = 0;
        hurt(e, amount);
    }

    /** Whether it has answered its blow (a Counter Rune answers one). */
    private boolean answered;

    /** Whether it still waits for a blow (a Counter Rune not yet answered). */
    public boolean waiting() {
        return getKind() == Kind.COUNTER && !answered && isAlive();
    }

    private void link(@Nullable LivingEntity caster) {
        Entity t = target();
        if (caster == null || !caster.isAlive() || !(t instanceof LivingEntity ally) || !ally.isAlive() || caster.distanceTo(ally) > 32) {
            discard();
            return;
        }
        if (tickCount % LINK_EVERY == 0) {
            ally.heal(1 + power * .25f);
        }
    }

    private void beacon() {
        if (tickCount == 1) {
            sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 2, .9f);
            sound(SoundEvents.BEACON_POWER_SELECT, 1, 1.3f);
        }
        if (tickCount % BEACON_EVERY != 0) {
            return;
        }
        Vec3 c = position();
        for (LivingEntity a : allies(BEACON_R, c)) {
            effect(a, MobEffects.REGENERATION, 50, power >= 5 ? 1 : 0);
        }
        for (LivingEntity e : enemies(BEACON_R, c)) {
            effect(e, MobEffects.GLOWING, 30, 0);
        }
    }

    private void dome(@Nullable LivingEntity caster) {
        float r = getSize();
        Vec3 c = position();
        if (tickCount == 1) {
            sound(SoundEvents.END_PORTAL_SPAWN, 1.5f, 1.4f);
            sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 2, .5f);
        }
        if (tickCount % DOME_EVERY == 0) {
            for (LivingEntity e : enemies(r, c)) {
                effect(e, MobEffects.POISON, 60, 1);
            }
        }
        if (tickCount % DOME_STRIKE_EVERY == 0) {
            // The rune strikes: spikes burst under a few of those inside
            List<LivingEntity> inside = enemies(r, c);
            for (int k = 0; k < Math.min(3, inside.size()); k++) {
                LivingEntity e = inside.get((tickCount / DOME_STRIKE_EVERY + k) % inside.size());
                RuneArt burst = spawn(level(), caster, spell, Kind.RUPTURE, e.position(), new Vec3(0, 0, 1), 1.8f, RUPTURE_TIME, power);
                burst.strikesInto(this);
            }
            sound(SoundEvents.DEEPSLATE_BREAK, 2, .7f);
        }
    }

    @Nullable
    private RuneArt counts;

    /** Its strikes counted on {@code parent} too (the dome counts what its spikes struck). */
    private void strikesInto(RuneArt parent) {
        this.counts = parent;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (counts != null) {
            counts.strikes += strikes;
        }
        super.remove(reason);
    }

    private void transmute(@Nullable LivingEntity caster) {
        if (caster == null || !caster.isAlive()) {
            discard();
            return;
        }
        if (tickCount == 1) {
            sound(SoundEvents.ENCHANTMENT_TABLE_USE, 2, .6f);
            sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.5f, 1.2f);
        }
        if (tickCount % TRANSMUTE_EVERY != 0) {
            return;
        }
        for (LivingEntity e : enemies(TRANSMUTE_R, position())) {
            effect(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 1);
            for (MobEffectInstance fx : new ArrayList<>(e.getActiveEffects())) {
                if (!fx.getEffect().value().isBeneficial()) {
                    continue;
                }
                // Equivalent exchange: each power taken costs the caster two points of life, and none is taken that the caster cannot pay for
                if (caster.getHealth() <= 3) {
                    return;
                }
                e.removeEffect(fx.getEffect());
                caster.addEffect(new MobEffectInstance(fx.getEffect(), fx.getDuration(), fx.getAmplifier(), fx.isAmbient(), true, true));
                caster.setHealth(caster.getHealth() - 2);
                strikes++;
                flash();
                sound(SoundEvents.ENCHANTMENT_TABLE_USE, 1, 1.5f);
            }
        }
    }

    // ---------------------------------------------------------------- saving (they last a short while; the marks do not outlive a restart)

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    /** Whether {@code e} is held by these chains (read by the tests). */
    public boolean holds(Entity e) {
        return held.contains(e.getId());
    }

    /** The server's own level, for the spells. */
    public ServerLevel serverLevel() {
        return (ServerLevel) level();
    }
}
