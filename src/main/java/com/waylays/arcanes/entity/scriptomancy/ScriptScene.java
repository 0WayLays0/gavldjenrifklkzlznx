package com.waylays.arcanes.entity.scriptomancy;

import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.scriptomancy.Inscription;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Scriptomancy's scenes, one entity for its four spells: letters of light (white, gold, violet and electric blue) written
 * in the air and given a body. A blade made of characters slashing in front of the caster ({@link Kind#VERBUM}); chains of
 * letters wound round a foe, holding it ({@link Kind#VINCULUM}); a word written in the air bursting into sharp characters
 * flung every way ({@link Kind#DETONATIO}); a sentence condensed into a giant spike of characters, hurled, piercing all in
 * its way ({@link Kind#PENETRATIO}). The words written in the caster's codex ({@link Inscription}) change what they do,
 * and are written into them.
 */
public class ScriptScene extends SpellEffectEntity {
    public enum Kind { VERBUM, VINCULUM, DETONATIO, PENETRATIO }

    /** Verbum: when its blades slash. Detonatio: when it bursts. Penetratio: how long the spike forms, how fast it flies. */
    public static final int[] SLASHES = {10, 20, 30};
    public static final int VERBUM_TIME = 40, FUSE = 16, DETONATIO_TIME = 44, FORM = 12;
    public static final float SPEED = 1.6f, SLASH_REACH = 4.5f;

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(ScriptScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(ScriptScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SIZE = SynchedEntityData.defineId(ScriptScene.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> DATA_AIM = SynchedEntityData.defineId(ScriptScene.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> DATA_GUARD = SynchedEntityData.defineId(ScriptScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_COUNT = SynchedEntityData.defineId(ScriptScene.class, EntityDataSerializers.INT);
    /** The words written into it (drawn as its letters). */
    private static final EntityDataAccessor<String> DATA_TEXT = SynchedEntityData.defineId(ScriptScene.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_FLASH = SynchedEntityData.defineId(ScriptScene.class, EntityDataSerializers.INT);
    /** Penetratio: the tick it struck a wall (stopped there), or -1. */
    private static final EntityDataAccessor<Integer> DATA_STOP = SynchedEntityData.defineId(ScriptScene.class, EntityDataSerializers.INT);

    @Nullable
    private AbstractSpell spell;
    private float power = 1;
    private Inscription ins = Inscription.NONE;
    private int strikes;
    private final Set<Integer> struck = new HashSet<>();
    @Nullable
    private Vec3 anchor;

    public ScriptScene(EntityType<? extends ScriptScene> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    private static ScriptScene make(Level level, @Nullable LivingEntity caster, @Nullable AbstractSpell spell, Kind kind, Vec3 at, Vec3 aim, float size,
                                    int life, float power, Inscription ins, String words) {
        ScriptScene s = new ScriptScene(ModEntities.SCRIPT_SCENE.get(), level);
        s.setOwner(caster);
        s.spell = spell;
        s.power = power;
        s.ins = ins;
        Vec3 d = aim.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : aim.normalize();
        s.entityData.set(DATA_KIND, kind.ordinal());
        s.entityData.set(DATA_LIFE, life);
        s.entityData.set(DATA_SIZE, size);
        s.entityData.set(DATA_AIM, new Vector3f((float) d.x, (float) d.y, (float) d.z));
        s.entityData.set(DATA_TEXT, ins.words().isEmpty() ? words : words + " " + ins.text());
        s.moveTo(at.x, at.y, at.z, (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), 0);
        return s;
    }

    /** Verbum: blades of characters in front of {@code caster}, slashing three times. */
    public static ScriptScene verbum(Level level, LivingEntity caster, @Nullable AbstractSpell spell, float power, Inscription ins) {
        ScriptScene s = make(level, caster, spell, Kind.VERBUM, caster.position(), facing(caster), SLASH_REACH, VERBUM_TIME, power, ins, "CREARE");
        s.entityData.set(DATA_GUARD, caster.getId());
        s.entityData.set(DATA_COUNT, Math.min(4, 1 + ins.more()));
        level.addFreshEntity(s);
        return s;
    }

    /** Vinculum: chains of letters round {@code foe}, holding it {@code life} ticks. */
    public static ScriptScene vinculum(Level level, @Nullable LivingEntity caster, @Nullable AbstractSpell spell, LivingEntity foe, int life, float power,
                                       Inscription ins) {
        ScriptScene s = make(level, caster, spell, Kind.VINCULUM, foe.position(), new Vec3(0, 0, 1), foe.getBbWidth(), life + 10, power, ins, "NON MOVERE");
        s.entityData.set(DATA_GUARD, foe.getId());
        s.anchor = foe.position();
        level.addFreshEntity(s);
        return s;
    }

    /** Detonatio: a word written over {@code at}, bursting after a moment, {@code radius} round. */
    public static ScriptScene detonatio(Level level, @Nullable LivingEntity caster, @Nullable AbstractSpell spell, Vec3 at, float radius, float power,
                                        Inscription ins) {
        ScriptScene s = make(level, caster, spell, Kind.DETONATIO, at, new Vec3(0, 0, 1), radius + ins.more(), DETONATIO_TIME, power, ins, "RUPTURA");
        level.addFreshEntity(s);
        return s;
    }

    /** Penetratio: a spike of characters formed at {@code at}, then hurled along {@code aim} up to {@code range} blocks. */
    public static ScriptScene penetratio(Level level, @Nullable LivingEntity caster, @Nullable AbstractSpell spell, Vec3 at, Vec3 aim, float range, float power,
                                         Inscription ins) {
        int life = FORM + (int) Math.ceil(range / SPEED) + 12;
        ScriptScene s = make(level, caster, spell, Kind.PENETRATIO, at, aim, range, life, power, ins, "TRANSFIGERE");
        s.entityData.set(DATA_COUNT, ins.more());
        level.addFreshEntity(s);
        return s;
    }

    private static Vec3 facing(LivingEntity e) {
        float r = e.getYRot() * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(r), 0, Mth.cos(r));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, 0);
        builder.define(DATA_LIFE, 40);
        builder.define(DATA_SIZE, 1f);
        builder.define(DATA_AIM, new Vector3f(0, 0, 1));
        builder.define(DATA_GUARD, -1);
        builder.define(DATA_COUNT, 0);
        builder.define(DATA_TEXT, "");
        builder.define(DATA_FLASH, -1000);
        builder.define(DATA_STOP, -1);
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

    public int guardId() {
        return this.entityData.get(DATA_GUARD);
    }

    public int count() {
        return this.entityData.get(DATA_COUNT);
    }

    public String text() {
        return this.entityData.get(DATA_TEXT);
    }

    public int stoppedAt() {
        return this.entityData.get(DATA_STOP);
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

    @Nullable
    public Vec3 anchor() {
        return anchor;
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
        if (getKind() == Kind.VERBUM) {
            Entity guard = level().getEntity(guardId());
            if (guard != null && guard.isAlive()) {
                follow(guard, 0);
            }
        }
        if (level().isClientSide) {
            return;
        }
        if (tickCount > getLife()) {
            discard();
            return;
        }
        switch (getKind()) {
            case VERBUM -> verbum();
            case VINCULUM -> vinculum();
            case DETONATIO -> detonatio();
            case PENETRATIO -> penetratio();
        }
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    private List<LivingEntity> enemies(Vec3 at, double radius) {
        return SpellUtil.enemiesAround(level(), at, radius, getLivingOwner(), e -> true);
    }

    /** Strikes {@code e} for {@code amount} (the words' strength on it), and lets the words act on it. */
    private boolean strike(LivingEntity e, float amount) {
        LivingEntity caster = getLivingOwner();
        float dealt = amount * ins.damage() * ins.against(e);
        boolean done = spell != null ? DamageSources.applyDamage(e, dealt, SpellUtil.damageSource(spell, this, caster))
                : e.hurt(level().damageSources().magic(), dealt);
        if (done) {
            strikes++;
            if (caster != null) {
                ins.onHit(caster, e, dealt, () -> {
                    for (LivingEntity o : enemies(e.position().add(0, 1, 0), 2)) {
                        if (o != e) {
                            hurtPlain(o, dealt * .4f);
                        }
                    }
                    SpellUtil.particles(level(), ParticleTypes.ENCHANT, e.getX(), e.getY() + 1, e.getZ(), 20, .6, .6, .6, .4);
                });
            }
        }
        return done;
    }

    private void hurtPlain(LivingEntity e, float amount) {
        LivingEntity caster = getLivingOwner();
        if (spell != null ? DamageSources.applyDamage(e, amount, SpellUtil.damageSource(spell, this, caster)) : e.hurt(level().damageSources().magic(), amount)) {
            strikes++;
        }
    }

    /** Verbum: its blades slash the foes in front of the caster, three times. */
    private void verbum() {
        Entity guard = level().getEntity(guardId());
        if (!(guard instanceof LivingEntity g) || !g.isAlive()) {
            discard();
            return;
        }
        if (tickCount == 1) {
            sound(SoundEvents.ENCHANTMENT_TABLE_USE, 1.4f, 1.4f);
        }
        for (int at : SLASHES) {
            if (tickCount == at) {
                sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2f, 1.3f);
                Vec3 f = facing(g);
                Vec3 c = g.position().add(0, 1, 0);
                for (LivingEntity e : enemies(c, getSize())) {
                    Vec3 to = e.position().add(0, e.getBbHeight() / 2, 0).subtract(c).multiply(1, 0, 1);
                    if (to.lengthSqr() < .01 || to.normalize().dot(f) > .55) {
                        for (int b = 0; b < count(); b++) {
                            strike(e, power / (b == 0 ? 1 : 2));
                        }
                    }
                }
                flash();
            }
        }
    }

    /** Vinculum: its chains hold the foe where they caught it. */
    private void vinculum() {
        Entity foe = level().getEntity(guardId());
        if (!(foe instanceof LivingEntity f) || !f.isAlive()) {
            discard();
            return;
        }
        if (anchor == null) {
            anchor = f.position();
        }
        if (tickCount == 1) {
            sound(SoundEvents.CHAIN_PLACE, 2, .7f);
            sound(SoundEvents.ENCHANTMENT_TABLE_USE, 1.2f, .8f);
            strike(f, power);
            flash();
        }
        if (tickCount < getLife() - 10) {
            if (f.position().distanceToSqr(anchor) > .04) {
                f.teleportTo(anchor.x, anchor.y, anchor.z);
            }
            f.setDeltaMovement(Vec3.ZERO);
            f.hurtMarked = true;
        }
        if (tickCount == getLife() - 10) {
            sound(SoundEvents.CHAIN_BREAK, 1.5f, 1.2f);
        }
    }

    /** Detonatio: the word trembles, then bursts into sharp characters flung every way. */
    private void detonatio() {
        if (tickCount == 1) {
            sound(SoundEvents.ENCHANTMENT_TABLE_USE, 1.4f, .7f);
        }
        if (tickCount == FUSE) {
            Vec3 c = position().add(0, 1.5, 0);
            sound(SoundEvents.GENERIC_EXPLODE.value(), 1.2f, 1.4f);
            sound(SoundEvents.AMETHYST_CLUSTER_BREAK, 2, 1.2f);
            for (LivingEntity e : enemies(c, getSize())) {
                strike(e, power);
                Vec3 out = e.position().subtract(position()).multiply(1, 0, 1);
                out = out.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : out.normalize();
                e.setDeltaMovement(e.getDeltaMovement().add(out.scale(.8)).add(0, .35, 0));
                e.hurtMarked = true;
            }
            SpellUtil.particles(level(), ParticleTypes.ENCHANT, c.x, c.y, c.z, 60, getSize() * .4, .8, getSize() * .4, 1);
            SpellUtil.cameraShake(level(), c, 8, getSize() * 3);
            flash();
        }
    }

    /** Penetratio: the spike forms, then flies, piercing every foe in its way, until a wall stops it. */
    private void penetratio() {
        if (tickCount == 1) {
            sound(SoundEvents.ENCHANTMENT_TABLE_USE, 1.4f, 1.1f);
        }
        if (tickCount == FORM) {
            sound(SoundEvents.ENDER_EYE_LAUNCH, 1.6f, .6f);
        }
        if (tickCount <= FORM || stoppedAt() >= 0) {
            return;
        }
        Vec3 from = position();
        Vec3 to = from.add(aim().scale(SPEED));
        HitResult wall = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (wall.getType() != HitResult.Type.MISS) {
            to = wall.getLocation();
        }
        double reach = 1.2 + .4 * count();
        Vec3 seg = to.subtract(from);
        for (LivingEntity e : enemies(from.add(seg.scale(.5)), seg.length() / 2 + reach + 1)) {
            if (struck.contains(e.getId())) {
                continue;
            }
            Vec3 mid = e.position().add(0, e.getBbHeight() / 2, 0);
            double t = Mth.clamp(mid.subtract(from).dot(seg) / Math.max(1.0E-6, seg.lengthSqr()), 0, 1);
            if (mid.distanceTo(from.add(seg.scale(t))) <= reach + e.getBbWidth() / 2) {
                struck.add(e.getId());
                strike(e, power * (1 + .1f * count()));
                flash();
            }
        }
        setPos(to.x, to.y, to.z);
        if (wall.getType() != HitResult.Type.MISS || tickCount - FORM > getSize() / SPEED) {
            this.entityData.set(DATA_STOP, tickCount);
            sound(SoundEvents.AMETHYST_CLUSTER_BREAK, 1.6f, 1.4f);
            SpellUtil.particles(level(), ParticleTypes.ENCHANT, getX(), getY(), getZ(), 40, .5, .5, .5, .8);
        }
    }
}
