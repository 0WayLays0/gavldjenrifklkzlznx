package com.waylays.arcanes.entity.polluted;

import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.spells.SpellUtil;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Polluted Magic's scenes, one entity for its four spells: red mana gone foul, thick clouds of blood-red smoke with
 * red lightning striking through them. A miasma that lingers where it was thrown ({@link Kind#MIASMA}), a contagion that
 * clings to one creature and jumps to everyone who comes near ({@link Kind#CONTAGION}), a storm of smoke and lightning
 * crescents round the caster ({@link Kind#STORM}) and a seed of red mana that draws everything in, then bursts
 * ({@link Kind#COLLAPSE}).
 * <p>
 * They spare no one but their caster: allies, team-mates and the caster's own summons breathe the smoke and are struck
 * like anyone else (Iron's spares allies from spell damage, so they are dealt the school's damage without a source).
 * Whoever breathes it is blinded, poisoned (withered if poison cannot touch them, as the undead), sickened (nausea), and slowed
 * the longer they stay in it ({@link #breathe}).
 */
public class PollutedScene extends SpellEffectEntity {
    public enum Kind { MIASMA, CONTAGION, STORM, COLLAPSE }

    /** How often those in the smoke breathe it. */
    public static final int BREATH_EVERY = 10;
    /** Exposure (ticks spent in the smoke lately) past which nausea sets in, then slowness I, II and III. */
    public static final int SICK_AT = 20, SLOW_1 = 60, SLOW_2 = 120, SLOW_3 = 200;
    /** Out of the smoke this long, exposure starts again from nothing. */
    public static final int EXPOSURE_RESET = 60;
    /** How long a breath of it blinds: longer than the time between two, so that whoever stays in it sees nothing. */
    public static final int BLIND = 80;
    public static final String EXPOSURE = "arcanes_oublies:pollution", EXPOSED_AT = "arcanes_oublies:pollution_at";

    /** Red Miasma: how long it takes to billow out to its full size, how often its lightning strikes. */
    public static final int MIASMA_SPREAD = 20, MIASMA_STRIKE_EVERY = 30;
    /** Contagion: how near it jumps, how often it bites and spreads, how many it can hold. */
    public static final float CONTAGION_REACH = 3.5f;
    public static final int CONTAGION_EVERY = 20, CONTAGION_MAX = 12;
    /** Crimson Storm: its radius, how often its crescents strike, and how many at once. */
    public static final float STORM_R = 6;
    public static final int STORM_EVERY = 12, STORM_TARGETS = 4;
    /** Scarlet Collapse: how long it gathers, how long its burst is seen; how long the miasma left behind lasts. */
    public static final int COLLAPSE_GATHER = 60, COLLAPSE_AFTER = 30, COLLAPSE_LINGER = 120;

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(PollutedScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(PollutedScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SIZE = SynchedEntityData.defineId(PollutedScene.class, EntityDataSerializers.FLOAT);
    /** The caster (the storm's eye), or -1. */
    private static final EntityDataAccessor<Integer> DATA_CASTER = SynchedEntityData.defineId(PollutedScene.class, EntityDataSerializers.INT);
    /** Those it holds (the contagion's sick, the last struck), as "id,id,...". */
    private static final EntityDataAccessor<String> DATA_HELD = SynchedEntityData.defineId(PollutedScene.class, EntityDataSerializers.STRING);
    /** The game tick it last struck, or -1000. */
    private static final EntityDataAccessor<Integer> DATA_FLASH = SynchedEntityData.defineId(PollutedScene.class, EntityDataSerializers.INT);

    @Nullable
    private AbstractSpell spell;
    private float power = 1;
    /** The poison's strength (0: Poison I). */
    private int poison;
    private final List<Integer> held = new ArrayList<>();
    /** How many it struck (read by the tests). */
    private int strikes;

    public PollutedScene(EntityType<? extends PollutedScene> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** A scene of {@code kind} at {@code at}, {@code size} big, lasting {@code life} ticks, dealing {@code power}. */
    public static PollutedScene spawn(Level level, @Nullable LivingEntity caster, @Nullable AbstractSpell spell, Kind kind, Vec3 at, float size, int life,
                                      float power, int poison) {
        PollutedScene s = new PollutedScene(ModEntities.POLLUTED_SCENE.get(), level);
        s.setOwner(caster);
        s.spell = spell;
        s.power = power;
        s.poison = poison;
        s.entityData.set(DATA_KIND, kind.ordinal());
        s.entityData.set(DATA_LIFE, life);
        s.entityData.set(DATA_SIZE, size);
        s.entityData.set(DATA_CASTER, caster == null ? -1 : caster.getId());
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
        builder.define(DATA_CASTER, -1);
        builder.define(DATA_HELD, "");
        builder.define(DATA_FLASH, -1000);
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

    @Nullable
    public Entity caster() {
        int id = this.entityData.get(DATA_CASTER);
        return id >= 0 ? level().getEntity(id) : null;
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

    /** Whether it holds {@code e} (a contagion's sick). */
    public boolean holds(Entity e) {
        return held.contains(e.getId());
    }

    private void hold(List<? extends Entity> list) {
        held.clear();
        StringBuilder b = new StringBuilder();
        for (Entity e : list) {
            if (held.size() >= CONTAGION_MAX) {
                break;
            }
            held.add(e.getId());
            b.append(b.isEmpty() ? "" : ",").append(e.getId());
        }
        this.entityData.set(DATA_HELD, b.toString());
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

    /** A number from 0 to 1 that hangs on {@code seed} alone. */
    public static float hash(int seed) {
        int h = seed * 0x27D4EB2D;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }

    // ---------------------------------------------------------------- breathing the smoke

    /**
     * {@code e} breathes the polluted smoke: blinded at once, poisoned (withered if poison cannot touch it), sickened once it has been in
     * it a second, and slowed the longer it stays (I after 3 s, II after 6 s, III after 10 s). Returns its exposure.
     */
    public static int breathe(LivingEntity e, int poison) {
        long now = e.level().getGameTime();
        CompoundTag d = e.getPersistentData();
        int exposure = now - d.getLong(EXPOSED_AT) > EXPOSURE_RESET ? 0 : d.getInt(EXPOSURE);
        exposure += BREATH_EVERY;
        d.putInt(EXPOSURE, exposure);
        d.putLong(EXPOSED_AT, now);
        // Given again only once it runs low: a poison put back to full every half second never reaches the moment it bites
        MobEffectInstance venom = new MobEffectInstance(MobEffects.POISON, 100, poison, false, true, true);
        var kind = e.canBeAffected(venom) ? MobEffects.POISON : MobEffects.WITHER;
        MobEffectInstance now0 = e.getEffect(kind);
        if (now0 == null || now0.getAmplifier() < poison || now0.getDuration() < 30) {
            e.addEffect(new MobEffectInstance(kind, 100, poison, false, true, true));
        }
        e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLIND, 0, false, true, true));
        if (exposure >= SICK_AT) {
            e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160, 0, false, true, true));
        }
        int slow = exposure >= SLOW_3 ? 2 : exposure >= SLOW_2 ? 1 : exposure >= SLOW_1 ? 0 : -1;
        if (slow >= 0) {
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, slow, false, true, true));
        }
        return exposure;
    }

    /** How long {@code e} has been in the smoke lately (0 once it has been out of it long enough). */
    public static int exposure(LivingEntity e) {
        CompoundTag d = e.getPersistentData();
        return e.level().getGameTime() - d.getLong(EXPOSED_AT) > EXPOSURE_RESET ? 0 : d.getInt(EXPOSURE);
    }

    // ---------------------------------------------------------------- the work on the server

    @Override
    public void tick() {
        super.tick();
        LivingEntity caster = getLivingOwner();
        // The storm goes with its eye
        if (getKind() == Kind.STORM && caster != null) {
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
            case MIASMA -> miasma();
            case CONTAGION -> contagion();
            case STORM -> storm(caster);
            case COLLAPSE -> collapse(caster);
        }
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    /** Whether the smoke spares {@code e}: its caster alone (and those who cannot be touched at all). */
    private boolean spares(LivingEntity e) {
        UUID owner = getOwnerUUID();
        return !e.isAlive() || e instanceof ArmorStand || owner != null && owner.equals(e.getUUID())
                || e instanceof Player p && (p.isCreative() || p.isSpectator());
    }

    /** Everyone but the caster within {@code radius} (across) of {@code at}, from a block under it to {@code height} over it. */
    private List<LivingEntity> victims(Vec3 at, double radius, double height) {
        List<LivingEntity> out = new ArrayList<>();
        AABB box = new AABB(at.x - radius, at.y - 1, at.z - radius, at.x + radius, at.y + height, at.z + radius);
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, box)) {
            double dx = e.getX() - at.x, dz = e.getZ() - at.z;
            if (!spares(e) && dx * dx + dz * dz <= radius * radius) {
                out.add(e);
            }
        }
        return out;
    }

    /** Deals {@code amount}: as the caster's spell to a foe, as the school's sourceless damage to an ally (whom Iron's would spare). */
    private boolean hurt(LivingEntity e, float amount) {
        LivingEntity caster = getLivingOwner();
        boolean done;
        if (spell != null && caster != null && !SpellUtil.isAlly(caster, e)) {
            done = DamageSources.applyDamage(e, amount, SpellUtil.damageSource(spell, this, caster));
        } else {
            done = e.hurt(level().damageSources().source(ModSchools.POLLUTED_MAGIC), amount);
        }
        if (done) {
            strikes++;
        }
        return done;
    }

    /** Red Miasma: billows out, then everyone in it breathes it; now and then its lightning strikes one of them. */
    private void miasma() {
        if (tickCount == 1) {
            sound(SoundEvents.FIRE_EXTINGUISH, 1.6f, .5f);
            sound(SoundEvents.BLAZE_SHOOT, 1, .6f);
        }
        float r = getSize() * Math.min(1, tickCount / (float) MIASMA_SPREAD);
        Vec3 c = position();
        double height = getSize() * .6 + 2;
        if (tickCount % BREATH_EVERY == 0) {
            for (LivingEntity e : victims(c, r, height)) {
                breathe(e, poison);
            }
        }
        if (tickCount % MIASMA_STRIKE_EVERY == 0) {
            List<LivingEntity> in = victims(c, r, height);
            if (!in.isEmpty()) {
                LivingEntity t = in.get(random.nextInt(in.size()));
                hurt(t, power);
                hold(List.of(t));
                flash();
                level().playSound(null, t.getX(), t.getY(), t.getZ(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, .7f, 1.7f);
            }
        }
    }

    /** Contagion: bites those who have it, and jumps to everyone near them (but the caster). */
    private void contagion() {
        List<LivingEntity> sick = new ArrayList<>();
        for (int id : held) {
            if (level().getEntity(id) instanceof LivingEntity e && e.isAlive()) {
                sick.add(e);
            }
        }
        if (sick.isEmpty()) {
            discard();
            return;
        }
        // It stays with the first still sick, so it is seen wherever they go
        follow(sick.get(0), 0);
        if (tickCount % CONTAGION_EVERY != 0) {
            return;
        }
        for (LivingEntity e : sick) {
            hurt(e, power);
            breathe(e, poison);
        }
        List<LivingEntity> all = new ArrayList<>(sick);
        boolean spread = false;
        for (LivingEntity e : sick) {
            for (LivingEntity n : victims(e.position(), CONTAGION_REACH, e.getBbHeight() + 1)) {
                if (all.size() < CONTAGION_MAX && !all.contains(n)) {
                    all.add(n);
                    spread = true;
                }
            }
        }
        hold(all);
        if (spread) {
            flash();
            sound(SoundEvents.LIGHTNING_BOLT_IMPACT, .8f, 1.9f);
        }
        sound(SoundEvents.FIRE_EXTINGUISH, .5f, .6f);
    }

    /** Starts the contagion on {@code first}, who breathes it at once. */
    public void infect(LivingEntity first) {
        hold(List.of(first));
        breathe(first, poison);
    }

    /** Crimson Storm: the caster is its eye; its crescents strike the nearest round it, whoever they are. */
    private void storm(@Nullable LivingEntity caster) {
        if (caster == null || !caster.isAlive()) {
            discard();
            return;
        }
        if (tickCount == 1) {
            sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 1, 1.4f);
        }
        if (tickCount % 20 == 1) {
            sound(SoundEvents.BREEZE_WHIRL, 1.4f, .5f);
        }
        Vec3 c = position();
        if (tickCount % BREATH_EVERY == 0) {
            for (LivingEntity e : victims(c, STORM_R, 4)) {
                breathe(e, poison);
            }
        }
        if (tickCount % STORM_EVERY == 0) {
            List<LivingEntity> in = victims(c, STORM_R, 4);
            in.sort(Comparator.comparingDouble(e -> e.distanceToSqr(c)));
            List<LivingEntity> struck = in.subList(0, Math.min(STORM_TARGETS, in.size()));
            for (LivingEntity t : struck) {
                hurt(t, power);
                Vec3 out = t.position().subtract(c).multiply(1, 0, 1);
                out = out.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : out.normalize();
                t.setDeltaMovement(t.getDeltaMovement().add(out.scale(.35)).add(0, .1, 0));
                t.hurtMarked = true;
            }
            hold(struck);
            if (!struck.isEmpty()) {
                flash();
                sound(SoundEvents.LIGHTNING_BOLT_IMPACT, 1, 1.5f);
            }
        }
    }

    /** Scarlet Collapse: draws everything round it in, then bursts, and leaves a miasma where it was. */
    private void collapse(@Nullable LivingEntity caster) {
        float r = getSize();
        Vec3 c = position();
        if (tickCount < COLLAPSE_GATHER) {
            if (tickCount % 2 == 0) {
                for (LivingEntity e : victims(c, r, r)) {
                    Vec3 in = c.subtract(e.position()).multiply(1, 0, 1);
                    if (in.lengthSqr() > 1) {
                        e.setDeltaMovement(e.getDeltaMovement().add(in.normalize().scale(.07)));
                        e.hurtMarked = true;
                    }
                }
            }
            if (tickCount % 20 == 1) {
                sound(SoundEvents.BEACON_DEACTIVATE, 2, .5f + tickCount * .01f);
                sound(SoundEvents.FIRE_EXTINGUISH, 1, .5f);
            }
        } else if (tickCount == COLLAPSE_GATHER) {
            List<LivingEntity> hit = victims(c, r, r);
            for (LivingEntity e : hit) {
                float k = (float) (1 - .5 * Math.min(1, e.position().distanceTo(c) / r));
                hurt(e, power * k);
                breathe(e, poison + 1);
                e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 240, 0, false, true, true));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1, false, true, true));
                Vec3 out = e.position().subtract(c).multiply(1, 0, 1);
                out = out.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : out.normalize();
                e.setDeltaMovement(out.scale(.9 * k).add(0, .45 * k, 0));
                e.hurtMarked = true;
            }
            hold(hit);
            flash();
            sound(SoundEvents.GENERIC_EXPLODE.value(), 4, .5f);
            sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 2, .7f);
            SpellUtil.cameraShake(level(), c, 25, r * 2.5f);
            // What lingers where it burst
            spawn(level(), caster, spell, Kind.MIASMA, c, r * .6f, COLLAPSE_LINGER, power * .2f, poison);
        }
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
