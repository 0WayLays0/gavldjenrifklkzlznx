package com.waylays.arcanes.entity.obsidian;

import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.spells.SpellUtil;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.damage.DamageSources;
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
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Disaster Obsidian's scenes, one entity for its four spells: volcanic obsidian, deep black and dark violet, a magenta
 * glow at its roots, in sharp crystal spikes. A cluster bursting out of the ground under a foe ({@link Kind#ERUPTION});
 * a fortress of spikes round the caster ({@link Kind#BASTION}); a ring of spikes round the caster closing in on the middle
 * into a cage ({@link Kind#TORMENT}); a giant spike formed in front of the caster, then hurled, bursting into fragments
 * where it strikes ({@link Kind#LANCE}).
 */
public class ObsidianScene extends SpellEffectEntity {
    public enum Kind { ERUPTION, BASTION, TORMENT, LANCE }

    /** Obsidian Eruption: how long the spikes take to burst out, how long they stand. */
    public static final int ERUPTION_RISE = 4, ERUPTION_TIME = 60;
    /** Dark Bastion: its radius, how often it acts. */
    public static final float BASTION_R = 3.4f;
    public static final int BASTION_EVERY = 10;
    /** Circle of Torment: the ring's radius when it opens and when it has closed, how long it takes to close, how often it bites. */
    public static final float TORMENT_OPEN = 7, TORMENT_SHUT = 2.6f;
    public static final int TORMENT_CLOSE = 40, TORMENT_EVERY = 20;
    /** Cataclysm Lance: how long it takes to form, how fast it flies, how far, how long its fragments fly. */
    public static final int LANCE_FORM = 16, LANCE_FLIGHT = 28, LANCE_AFTER = 26;
    public static final float LANCE_SPEED = 1.8f;

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(ObsidianScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(ObsidianScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SIZE = SynchedEntityData.defineId(ObsidianScene.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> DATA_AIM = SynchedEntityData.defineId(ObsidianScene.class, EntityDataSerializers.VECTOR3);
    /** The tick the lance struck (its age then), or -1. */
    private static final EntityDataAccessor<Integer> DATA_IMPACT = SynchedEntityData.defineId(ObsidianScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_FLASH = SynchedEntityData.defineId(ObsidianScene.class, EntityDataSerializers.INT);

    @Nullable
    private AbstractSpell spell;
    private float power = 1;
    private final Set<Integer> caught = new HashSet<>();
    private final Map<Integer, Integer> lastHurt = new HashMap<>();
    private int strikes;

    public ObsidianScene(EntityType<? extends ObsidianScene> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static ObsidianScene spawn(Level level, @Nullable LivingEntity caster, @Nullable AbstractSpell spell, Kind kind, Vec3 at, Vec3 aim, float size,
                                      int life, float power) {
        ObsidianScene s = new ObsidianScene(ModEntities.OBSIDIAN_SCENE.get(), level);
        s.setOwner(caster);
        s.spell = spell;
        s.power = power;
        Vec3 d = aim.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : aim.normalize();
        s.entityData.set(DATA_KIND, kind.ordinal());
        s.entityData.set(DATA_LIFE, life);
        s.entityData.set(DATA_SIZE, size);
        s.entityData.set(DATA_AIM, new Vector3f((float) d.x, (float) d.y, (float) d.z));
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
        builder.define(DATA_IMPACT, -1);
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

    public Vec3 aim() {
        Vector3f a = this.entityData.get(DATA_AIM);
        return new Vec3(a.x, a.y, a.z);
    }

    /** The lance's age when it struck, or -1 while it has not. */
    public int impact() {
        return this.entityData.get(DATA_IMPACT);
    }

    public float sinceFlash(float partialTicks) {
        return ((int) level().getGameTime() - this.entityData.get(DATA_FLASH)) + partialTicks;
    }

    private void flash() {
        this.entityData.set(DATA_FLASH, (int) level().getGameTime());
    }

    public int strikes() {
        return strikes;
    }

    /** Whether the cage holds {@code e}. */
    public boolean holds(Entity e) {
        return caught.contains(e.getId());
    }

    /** The Circle of Torment's radius at {@code age}: closing from open to shut. */
    public static float tormentRadius(float age) {
        float t = Math.min(1, age / TORMENT_CLOSE);
        t = t * t * (3 - 2 * t);
        return TORMENT_OPEN + (TORMENT_SHUT - TORMENT_OPEN) * t;
    }

    public static float hash(int seed) {
        int h = seed * 0x27D4EB2D;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }

    // ---------------------------------------------------------------- the work on the server

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        if (tickCount > getLife()) {
            discard();
            return;
        }
        LivingEntity caster = getLivingOwner();
        switch (getKind()) {
            case ERUPTION -> eruption();
            case BASTION -> bastion(caster);
            case TORMENT -> torment();
            case LANCE -> lance();
        }
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    private List<LivingEntity> enemies(Vec3 at, double radius) {
        return SpellUtil.enemiesAround(level(), at, radius, getLivingOwner(), e -> true);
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

    private static Vec3 flat(Vec3 from, Entity e) {
        Vec3 d = e.position().subtract(from).multiply(1, 0, 1);
        return d.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : d.normalize();
    }

    /** Obsidian Eruption: the spikes burst out and strike everyone over them, throwing them up. */
    private void eruption() {
        if (tickCount == 1) {
            sound(SoundEvents.BASALT_BREAK, 2, .6f);
            sound(SoundEvents.AMETHYST_CLUSTER_BREAK, 1.5f, .5f);
        }
        if (tickCount == ERUPTION_RISE - 1) {
            for (LivingEntity e : enemies(position(), getSize() + .5)) {
                if (hurt(e, power)) {
                    e.setDeltaMovement(flat(position(), e).scale(.3).add(0, .75, 0));
                    e.hurtMarked = true;
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1, false, true, true));
                }
            }
            flash();
            SpellUtil.cameraShake(level(), position(), 8, 10);
        }
        if (tickCount == getLife() - 10) {
            sound(SoundEvents.GLASS_BREAK, 1, .5f);
        }
    }

    /** Dark Bastion: shelters the caster and their allies, stops what is thrown in, wounds and throws back foes at its spikes. */
    private void bastion(@Nullable LivingEntity caster) {
        if (tickCount == 1) {
            sound(SoundEvents.BASALT_PLACE, 2, .5f);
            sound(SoundEvents.RESPAWN_ANCHOR_CHARGE, 1.5f, .6f);
        }
        Vec3 c = position();
        Vec3 mid = c.add(0, 1, 0);
        for (Projectile p : level().getEntitiesOfClass(Projectile.class, new AABB(mid, mid).inflate(BASTION_R + 2))) {
            Entity owner = p.getOwner();
            if (owner == caster || owner != null && caster != null && SpellUtil.isAlly(caster, owner)) {
                continue;
            }
            if (p.position().distanceTo(mid) <= BASTION_R + 1 && p.getDeltaMovement().dot(mid.subtract(p.position())) > 0) {
                p.discard();
                sound(SoundEvents.AMETHYST_BLOCK_HIT, 1.2f, .6f);
            }
        }
        if (tickCount % BASTION_EVERY != 0) {
            return;
        }
        if (caster != null) {
            for (LivingEntity a : level().getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(BASTION_R),
                    e -> e.isAlive() && (e == caster || SpellUtil.isAlly(caster, e)))) {
                a.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 25, 1, false, true, true));
            }
        }
        for (LivingEntity e : enemies(mid, BASTION_R + 1.5)) {
            if (hurtEvery(e, power, 20)) {
                flash();
            }
            e.setDeltaMovement(flat(c, e).scale(.7).add(0, .2, 0));
            e.hurtMarked = true;
        }
    }

    /** Circle of Torment: catches the foes inside its ring, pulls them in as it closes, then holds and bites them. */
    private void torment() {
        Vec3 c = position();
        if (tickCount == 1) {
            for (LivingEntity e : enemies(c.add(0, 1, 0), TORMENT_OPEN + .5)) {
                caught.add(e.getId());
            }
            sound(SoundEvents.BASALT_BREAK, 2, .5f);
        }
        if (tickCount % 10 == 1 && tickCount < TORMENT_CLOSE) {
            sound(SoundEvents.AMETHYST_CLUSTER_PLACE, 1.5f, .5f + tickCount * .01f);
        }
        float r = tormentRadius(tickCount);
        for (int id : caught) {
            if (!(level().getEntity(id) instanceof LivingEntity e) || !e.isAlive()) {
                continue;
            }
            Vec3 d = e.position().subtract(c).multiply(1, 0, 1);
            double dist = d.length();
            // The ring will not let them out: whoever is at its edge is thrown back towards the middle
            if (dist > r - .8) {
                Vec3 in = dist < 1.0E-3 ? Vec3.ZERO : d.scale(-1 / dist);
                e.setDeltaMovement(in.scale(.45).add(0, .05, 0));
                e.hurtMarked = true;
            }
            if (tickCount >= TORMENT_CLOSE) {
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, 3, false, true, true));
                if (hurtEvery(e, power, TORMENT_EVERY)) {
                    flash();
                }
            }
        }
        if (tickCount == TORMENT_CLOSE) {
            sound(SoundEvents.ANVIL_LAND, 1.2f, .5f);
            SpellUtil.cameraShake(level(), c, 10, 10);
        }
    }

    /** Cataclysm Lance: forms, then flies straight on, and bursts into fragments at the first thing it meets. */
    private void lance() {
        if (tickCount == 1) {
            sound(SoundEvents.RESPAWN_ANCHOR_CHARGE, 2, .5f);
        }
        if (impact() >= 0 || tickCount <= LANCE_FORM) {
            return;
        }
        if (tickCount == LANCE_FORM + 1) {
            sound(SoundEvents.TRIDENT_THROW.value(), 2, .5f);
        }
        Vec3 from = position();
        Vec3 to = from.add(aim().scale(LANCE_SPEED));
        HitResult block = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 end = block.getType() == HitResult.Type.MISS ? to : block.getLocation();
        LivingEntity struck = null;
        for (LivingEntity e : enemies(from.add(end).scale(.5), LANCE_SPEED + 2)) {
            if (e.getBoundingBox().inflate(.8).clip(from, end).isPresent()) {
                struck = e;
                break;
            }
        }
        if (struck != null || block.getType() != HitResult.Type.MISS || tickCount > LANCE_FORM + LANCE_FLIGHT) {
            Vec3 at = struck != null ? struck.getBoundingBox().getCenter() : end;
            setPos(at.x, at.y, at.z);
            burst(at);
            return;
        }
        setPos(to.x, to.y, to.z);
    }

    private void burst(Vec3 at) {
        this.entityData.set(DATA_IMPACT, tickCount);
        this.entityData.set(DATA_LIFE, tickCount + LANCE_AFTER);
        for (LivingEntity e : enemies(at, getSize())) {
            float k = (float) (1 - .5 * Math.min(1, e.position().distanceTo(at) / getSize()));
            if (hurt(e, power * k)) {
                e.setDeltaMovement(flat(at, e).scale(1.1 * k).add(0, .5 * k, 0));
                e.hurtMarked = true;
            }
        }
        flash();
        level().playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 3, .7f);
        level().playSound(null, at.x, at.y, at.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2, .5f);
        SpellUtil.cameraShake(level(), at, 18, 20);
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
