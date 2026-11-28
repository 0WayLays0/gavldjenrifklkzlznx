package com.waylays.arcanes.entity.smoke;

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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A spell of Dispersement at work: smoke drawn as in a painting, solid and jagged, night-blue, royal blue and cyan,
 * flecked with pink, that forms, tears and disperses (drawn by {@code SmokeSceneRenderer}). None summons anything.
 * <ul>
 * <li>{@link Kind#SHOT}, Wisp Shot: a knot of smoke round a cyan flame flies ahead and bursts on the first one it
 * meets, blinding all round it.</li>
 * <li>{@link Kind#STEP}, Smoke Step: the caster bursts into smoke and comes out of it again some way ahead, unseen for
 * a moment; those beside either end are blinded and hurt.</li>
 * <li>{@link Kind#NOVA}, Smoke Nova: a ring of smoke bursts out from the caster, hurling back and blinding all it
 * reaches.</li>
 * <li>{@link Kind#CYCLONE}, Smoke Cyclone: a whirl of smoke over a spot drags all round it in, lifting them, blinding
 * and grinding them.</li>
 * <li>{@link Kind#FORM}, Dispersal Form: the caster becomes smoke for a while: hard to see and to hurt, quicker, and
 * all who touch it are blinded and hurt.</li>
 * </ul>
 */
public class SmokeScene extends SpellEffectEntity {
    public enum Kind { SHOT, STEP, NOVA, CYCLONE, FORM }

    /** Wisp Shot: its speed, how long it flies, how long its burst is seen, the burst's reach. */
    public static final float SHOT_SPEED = 1.1f, SHOT_BURST_R = 2.6f;
    public static final int SHOT_TIME = 28, SHOT_AFTER = 14;
    /** Smoke Step: how far at most, how long its two bursts are seen, how near them one is blinded. */
    public static final float STEP_REACH = 10, STEP_R = 2.5f;
    public static final int STEP_AFTER = 22;
    /** Smoke Nova: its reach, how long it is seen. */
    public static final float NOVA_R = 6;
    public static final int NOVA_TIME = 16;
    /** Smoke Cyclone: its radius and height, how long it lasts, how often it grinds. */
    public static final float CYCLONE_R = 4.5f, CYCLONE_HEIGHT = 5;
    public static final int CYCLONE_TIME = 140, CYCLONE_EVERY = 10;
    /** Dispersal Form: how long, how near one must come to be struck. */
    public static final float FORM_TOUCH = 1.7f;
    public static final int FORM_TIME = 160;

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(SmokeScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(SmokeScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> DATA_AIM = SynchedEntityData.defineId(SmokeScene.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> DATA_CASTER = SynchedEntityData.defineId(SmokeScene.class, EntityDataSerializers.INT);
    /** When the shot burst or the step was taken: the game tick, or -1000. */
    private static final EntityDataAccessor<Integer> DATA_BURST = SynchedEntityData.defineId(SmokeScene.class, EntityDataSerializers.INT);
    /** Where the step came out (relative to where it began). */
    private static final EntityDataAccessor<Vector3f> DATA_END = SynchedEntityData.defineId(SmokeScene.class, EntityDataSerializers.VECTOR3);

    @Nullable
    private AbstractSpell spell;
    private float power = 1;
    private float reach = STEP_REACH;
    private final Map<Integer, Integer> lastHurt = new HashMap<>();
    /** How many it struck (read by the tests). */
    private int strikes;

    public SmokeScene(EntityType<? extends SmokeScene> type, Level level) {
        super(type, level);
    }

    /** A scene of {@code kind} at {@code at}, going {@code aim}, lasting {@code life} ticks. */
    public static SmokeScene spawn(Level level, @Nullable LivingEntity caster, @Nullable AbstractSpell spell, Kind kind, Vec3 at, Vec3 aim, int life,
                                   float power) {
        SmokeScene s = new SmokeScene(ModEntities.SMOKE_SCENE.get(), level);
        s.setOwner(caster);
        s.spell = spell;
        s.power = power;
        Vec3 d = aim.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : aim.normalize();
        s.entityData.set(DATA_KIND, kind.ordinal());
        s.entityData.set(DATA_LIFE, life);
        s.entityData.set(DATA_AIM, new Vector3f((float) d.x, (float) d.y, (float) d.z));
        s.entityData.set(DATA_CASTER, caster == null ? -1 : caster.getId());
        s.moveTo(at.x, at.y, at.z, (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), 0);
        level.addFreshEntity(s);
        return s;
    }

    /** A Smoke Step that goes {@code reach} blocks at most. */
    public static SmokeScene step(Level level, LivingEntity caster, @Nullable AbstractSpell spell, float reach, float power) {
        SmokeScene s = spawn(level, caster, spell, Kind.STEP, caster.position(), caster.getLookAngle(), STEP_AFTER, power);
        s.reach = reach;
        return s;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_KIND, 0);
        builder.define(DATA_LIFE, 20);
        builder.define(DATA_AIM, new Vector3f(0, 0, 1));
        builder.define(DATA_CASTER, -1);
        builder.define(DATA_BURST, -1000);
        builder.define(DATA_END, new Vector3f());
    }

    public Kind getKind() {
        Kind[] all = Kind.values();
        return all[Mth.clamp(this.entityData.get(DATA_KIND), 0, all.length - 1)];
    }

    public int getLife() {
        return this.entityData.get(DATA_LIFE);
    }

    public Vec3 aim() {
        Vector3f a = this.entityData.get(DATA_AIM);
        return new Vec3(a.x, a.y, a.z);
    }

    public float sinceBurst(float partialTicks) {
        return (int) level().getGameTime() + partialTicks - this.entityData.get(DATA_BURST);
    }

    public boolean burst() {
        return this.entityData.get(DATA_BURST) > -1000;
    }

    private void setBurst() {
        this.entityData.set(DATA_BURST, (int) level().getGameTime());
    }

    /** Where the step came out, relative to where it began. */
    public Vec3 end() {
        Vector3f e = this.entityData.get(DATA_END);
        return new Vec3(e.x, e.y, e.z);
    }

    @Nullable
    public Entity caster() {
        int id = this.entityData.get(DATA_CASTER);
        return id >= 0 ? level().getEntity(id) : null;
    }

    public int strikes() {
        return strikes;
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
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

    private boolean hurtEvery(LivingEntity e, float amount, int every) {
        Integer last = lastHurt.get(e.getId());
        if (last != null && tickCount - last < every) {
            return false;
        }
        lastHurt.put(e.getId(), tickCount);
        return hurt(e, amount);
    }

    /** Blinds {@code e} for {@code ticks}; a creature loses sight of whoever it was after. */
    private static void blind(LivingEntity e, int ticks) {
        e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, ticks, 0, false, true, true));
        if (e instanceof Mob mob) {
            mob.setTarget(null);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (getKind() == Kind.FORM) {
                Entity caster = caster();
                if (caster != null) {
                    SmokeForms.mark(caster.getId(), level().getGameTime());
                }
            }
            return;
        }
        if (tickCount > getLife()) {
            discard();
            return;
        }
        switch (getKind()) {
            case SHOT -> shot();
            case STEP -> step();
            case NOVA -> nova();
            case CYCLONE -> cyclone();
            case FORM -> form();
        }
    }

    // ---------------------------------------------------------------- Wisp Shot

    private void shot() {
        if (tickCount == 1) {
            sound(SoundEvents.FIRECHARGE_USE, .7f, 1.6f);
            sound(SoundEvents.BREEZE_WHIRL, .6f, 1.8f);
        }
        if (burst()) {
            return;
        }
        Vec3 here = position(), next = here.add(aim().scale(SHOT_SPEED));
        LivingEntity struck = null;
        double nearest = Double.MAX_VALUE;
        for (LivingEntity e : enemies(SHOT_SPEED + 2, here)) {
            Optional<Vec3> on = e.getBoundingBox().inflate(.3).clip(here, next);
            if (on.isPresent() && on.get().distanceToSqr(here) < nearest) {
                nearest = on.get().distanceToSqr(here);
                struck = e;
            }
        }
        boolean wall = struck == null && level().clip(new ClipContext(here, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType()
                == HitResult.Type.BLOCK;
        if (struck != null || wall || tickCount >= SHOT_TIME) {
            if (struck != null) {
                setPos(here.add(aim().scale(Math.sqrt(nearest))));
                hurt(struck, power);
            }
            setBurst();
            this.entityData.set(DATA_LIFE, tickCount + SHOT_AFTER);
            sound(SoundEvents.FIRE_EXTINGUISH, 1f, .8f);
            sound(SoundEvents.ILLUSIONER_MIRROR_MOVE, .8f, 1.4f);
            for (LivingEntity e : enemies(SHOT_BURST_R, position())) {
                if (e != struck) {
                    hurt(e, power * .4f);
                }
                blind(e, 60);
            }
            return;
        }
        setPos(next);
    }

    // ---------------------------------------------------------------- Smoke Step

    private void step() {
        if (tickCount != 1) {
            return;
        }
        Entity caster = getOwner();
        if (!(caster instanceof LivingEntity stepper) || !stepper.isAlive()) {
            discard();
            return;
        }
        Vec3 start = stepper.position();
        Vec3 look = stepper.getLookAngle();
        Vec3 dir = new Vec3(look.x, Mth.clamp(look.y, -.4, .4), look.z).normalize();
        Vec3 chest = start.add(0, stepper.getBbHeight() * .5, 0);
        HitResult wall = level().clip(new ClipContext(chest, chest.add(dir.scale(reach)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, stepper));
        double go = wall.getType() == HitResult.Type.BLOCK ? Math.max(0, wall.getLocation().distanceTo(chest) - .7) : reach;
        // The farthest spot along the way that the body fits into, standing
        Vec3 target = start;
        for (double d = go; d > .5; d -= .5) {
            Vec3 at = start.add(dir.scale(d));
            for (double up : new double[]{0, 1, -1}) {
                Vec3 spot = at.add(0, up, 0);
                if (level().noCollision(stepper, stepper.getBoundingBox().move(spot.subtract(start)))) {
                    target = spot;
                    break;
                }
            }
            if (target != start) {
                break;
            }
        }
        sound(SoundEvents.FIRE_EXTINGUISH, 1.2f, .7f);
        sound(SoundEvents.ILLUSIONER_MIRROR_MOVE, 1f, 1f);
        for (LivingEntity e : enemies(STEP_R, start.add(0, 1, 0))) {
            if (e != stepper) {
                hurt(e, power);
                blind(e, 50);
            }
        }
        stepper.teleportTo(target.x, target.y, target.z);
        stepper.fallDistance = 0;
        stepper.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, false, false, true));
        level().playSound(null, target.x, target.y, target.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.2f, .9f);
        for (LivingEntity e : enemies(STEP_R, target.add(0, 1, 0))) {
            if (e != stepper) {
                hurt(e, power);
                blind(e, 50);
            }
        }
        Vec3 rel = target.subtract(start);
        this.entityData.set(DATA_END, new Vector3f((float) rel.x, (float) rel.y, (float) rel.z));
        setBurst();
    }

    // ---------------------------------------------------------------- Smoke Nova

    private void nova() {
        if (tickCount != 1) {
            return;
        }
        sound(SoundEvents.FIRE_EXTINGUISH, 1.6f, .5f);
        sound(SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 1.2f, .7f);
        SpellUtil.cameraShake(level(), position(), 6, NOVA_R + 4);
        Entity caster = getOwner();
        for (LivingEntity e : enemies(NOVA_R, position().add(0, 1, 0))) {
            if (e == caster) {
                continue;
            }
            Vec3 out = e.position().subtract(position());
            double d = Math.sqrt(out.x * out.x + out.z * out.z);
            hurt(e, power * (float) (1 - .5 * d / NOVA_R));
            Vec3 push = d < .1 ? Vec3.ZERO : new Vec3(out.x, 0, out.z).normalize().scale(1.1 * (1 - .4 * d / NOVA_R));
            e.setDeltaMovement(push.x, .35, push.z);
            e.hurtMarked = true;
            blind(e, 50);
        }
    }

    // ---------------------------------------------------------------- Smoke Cyclone

    private void cyclone() {
        if (tickCount == 1) {
            sound(SoundEvents.FIRE_EXTINGUISH, 1.4f, .6f);
            sound(SoundEvents.ILLUSIONER_CAST_SPELL, 1.2f, .8f);
        }
        if (tickCount % 8 == 0) {
            sound(SoundEvents.BREEZE_WHIRL, 1.2f, .7f);
        }
        Vec3 centre = position();
        for (LivingEntity e : enemies(CYCLONE_R + 2.5, centre.add(0, 1.5, 0))) {
            Vec3 rel = e.position().subtract(centre);
            double flat = Math.sqrt(rel.x * rel.x + rel.z * rel.z);
            if (rel.y < -2 || rel.y > CYCLONE_HEIGHT || flat > CYCLONE_R + 2.5) {
                continue;
            }
            // Dragged round and in, lifted a little
            Vec3 in = flat < .1 ? Vec3.ZERO : new Vec3(-rel.x, 0, -rel.z).normalize();
            Vec3 round = new Vec3(-in.z, 0, in.x);
            double k = Math.min(.22, .05 + flat * .035);
            Vec3 v = e.getDeltaMovement();
            e.setDeltaMovement(v.x * .6 + in.x * k + round.x * .14, Math.max(v.y, rel.y < 1.5 ? .06 : 0), v.z * .6 + in.z * k + round.z * .14);
            e.hurtMarked = true;
            if (flat <= CYCLONE_R) {
                if (tickCount % CYCLONE_EVERY == 0) {
                    hurtEvery(e, power * .5f, CYCLONE_EVERY);
                }
                if (tickCount % 20 == 1) {
                    blind(e, 40);
                }
            }
        }
    }

    // ---------------------------------------------------------------- Dispersal Form

    private void form() {
        Entity caster = getOwner();
        if (!(caster instanceof LivingEntity smoke) || !smoke.isAlive()) {
            discard();
            return;
        }
        setPos(smoke.position());
        if (tickCount == 1) {
            sound(SoundEvents.FIRE_EXTINGUISH, 1.4f, .6f);
            sound(SoundEvents.ILLUSIONER_PREPARE_MIRROR, 1.2f, 1f);
        }
        if (tickCount == getLife() - 1) {
            sound(SoundEvents.FIRE_EXTINGUISH, 1.2f, 1.2f);
        }
        if (tickCount % 10 == 1) {
            // Hard to see and to hurt, quicker
            smoke.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 15, 2, false, false, true));
            smoke.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 15, 1, false, false, true));
            smoke.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 15, 0, false, false, true));
        }
        smoke.fallDistance = 0;
        for (LivingEntity e : enemies(FORM_TOUCH + 1, smoke.position().add(0, smoke.getBbHeight() * .5, 0))) {
            if (e == smoke || e.distanceTo(smoke) > FORM_TOUCH + e.getBbWidth() * .5) {
                continue;
            }
            if (hurtEvery(e, power * .5f, 10)) {
                blind(e, 40);
            }
        }
    }
}
