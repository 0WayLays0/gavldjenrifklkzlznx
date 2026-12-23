package com.waylays.arcanes.entity.eclipse;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.steam.SteamSpell;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The Eclipse Frame on its bearer: called piece by piece ({@link EclipseTimes}), worn, dismissed. It has the last word on what
 * it does for them (their armour, their footing); what it looks like is drawn on their body, on each client
 * (client/render/eclipse).
 */
public class EclipseScene extends SpellEffectEntity {
    /** Its arms: how far they reach; ticks between two shots; how long it takes to fill both palms; the sun, as it gathers and as long as it burns. */
    public static final double REACH = 56;
    public static final int SHOT_EVERY = 6, FILLS = 30, SUN_GATHERS = 14, SUN_BURNS = 46;
    /** How many missiles it carries, how many it sends at once, how long the shield stands. */
    public static final int MISSILES = 12, SALVO = 6, SHIELD_STANDS = 110;
    /** How far the blow of its waking throws back whoever stands by. */
    public static final double WAKES = 5;

    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(EclipseScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BORN = SynchedEntityData.defineId(EclipseScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BEARER = SynchedEntityData.defineId(EclipseScene.class, EntityDataSerializers.INT);
    /** When it was dismissed (0: it is not). */
    private static final EntityDataAccessor<Integer> DATA_ENDING = SynchedEntityData.defineId(EclipseScene.class, EntityDataSerializers.INT);
    /** Since when the helmet is folded away; less than 0: since when no longer; 0: it never was. */
    private static final EntityDataAccessor<Integer> DATA_OPEN = SynchedEntityData.defineId(EclipseScene.class, EntityDataSerializers.INT);
    /** Since when it flies, since when it is driven (as the helmet: less than 0, since when no longer). */
    private static final EntityDataAccessor<Integer> DATA_FLYING = SynchedEntityData.defineId(EclipseScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BOOST = SynchedEntityData.defineId(EclipseScene.class, EntityDataSerializers.INT);
    /** What the sun still holds, how hot it is, how whole its plates are (0 to 100); 1: too hot to be driven, 2: spent, till it has filled a little. */
    private static final EntityDataAccessor<Float> DATA_ENERGY = SynchedEntityData.defineId(EclipseScene.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_HEAT = SynchedEntityData.defineId(EclipseScene.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_PLATES = SynchedEntityData.defineId(EclipseScene.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_TROUBLE = SynchedEntityData.defineId(EclipseScene.class, EntityDataSerializers.INT);
    /** When a palm last fired, how many times they have (odd: the left; more than a thousand: both at once), and where that went. */
    private static final EntityDataAccessor<Integer> DATA_FIRED = SynchedEntityData.defineId(EclipseScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SHOTS = SynchedEntityData.defineId(EclipseScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> DATA_END = SynchedEntityData.defineId(EclipseScene.class, EntityDataSerializers.VECTOR3);
    /** Since when the palms fill, the sun burns, the shield stands (as the helmet); how many missiles are left. */
    private static final EntityDataAccessor<Integer> DATA_FILLING = SynchedEntityData.defineId(EclipseScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SUN = SynchedEntityData.defineId(EclipseScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SHIELD = SynchedEntityData.defineId(EclipseScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_AMMO = SynchedEntityData.defineId(EclipseScene.class, EntityDataSerializers.INT);
    /** Who wears one, on each side: a game played alone has both in one place, and the same player under the same number in each. */
    private static final Map<LivingEntity, EclipseScene> HERE = Collections.synchronizedMap(new WeakHashMap<>()), SEEN = Collections.synchronizedMap(new WeakHashMap<>());

    /** Client: how far its bearer had walked at their last step; how fast they fly ahead (0 to 1), and did the tick before. */
    private float walked, fast, fastO;
    /** Client: where it has flown, the last place first. */
    public final java.util.ArrayDeque<Vec3> trail = new java.util.ArrayDeque<>();
    /** Server: the same three as above, to the last crumb; when its plates were last struck. */
    private float energy = 100, heat, plates = 100;
    private int struckAt = -1000;
    /** Server: how hard its arms strike; when each may be used again; the last time it saved its bearer by itself. */
    private float power = 10;
    private int shotAt, sunAt, shieldAt, ammoAt, savedAt = -10000;

    public EclipseScene(EntityType<? extends EclipseScene> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static EclipseScene wear(Level level, LivingEntity bearer, int life) {
        EclipseScene s = new EclipseScene(ModEntities.ECLIPSE_SCENE.get(), level);
        s.setOwner(bearer);
        s.entityData.set(DATA_LIFE, life);
        s.entityData.set(DATA_BORN, (int) level.getGameTime());
        s.entityData.set(DATA_BEARER, bearer.getId());
        s.moveTo(bearer.getX(), bearer.getY(), bearer.getZ(), 0, 0);
        level.addFreshEntity(s);
        HERE.put(bearer, s);
        return s;
    }

    /** As hard as the spell that called it. */
    public EclipseScene strong(float power) {
        this.power = power;
        return this;
    }

    /** The one {@code e} wears (being put on, worn, or coming off), if any. On either side. */
    @Nullable
    public static EclipseScene worn(LivingEntity e) {
        EclipseScene s = (e.level().isClientSide ? SEEN : HERE).get(e);
        return s == null || s.isRemoved() || s.level() != e.level() || s.entityData.get(DATA_BEARER) != e.getId() ? null : s;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_LIFE, 40);
        builder.define(DATA_BORN, 0);
        builder.define(DATA_BEARER, -1);
        builder.define(DATA_ENDING, 0);
        builder.define(DATA_OPEN, 0);
        builder.define(DATA_FLYING, 0);
        builder.define(DATA_BOOST, 0);
        builder.define(DATA_ENERGY, 100f);
        builder.define(DATA_HEAT, 0f);
        builder.define(DATA_PLATES, 100f);
        builder.define(DATA_TROUBLE, 0);
        builder.define(DATA_FIRED, -1000);
        builder.define(DATA_SHOTS, 0);
        builder.define(DATA_END, new Vector3f());
        builder.define(DATA_FILLING, 0);
        builder.define(DATA_SUN, 0);
        builder.define(DATA_SHIELD, 0);
        builder.define(DATA_AMMO, MISSILES);
    }

    // ---------------------------------------------------------------- what is read of it

    private float since(int when, float partialTicks) {
        return (int) level().getGameTime() - when + partialTicks;
    }

    /** Ticks since it was called, the same on every side. */
    public float age(float partialTicks) {
        return since(this.entityData.get(DATA_BORN), partialTicks);
    }

    /** Ticks since it was dismissed; less than 0: it is not. */
    public float sinceEnding(float partialTicks) {
        int at = this.entityData.get(DATA_ENDING);
        return at == 0 ? -1 : Math.max(0, since(at, partialTicks));
    }

    public boolean ending() {
        return this.entityData.get(DATA_ENDING) != 0;
    }

    /** All its pieces are on. */
    public boolean whole() {
        return !ending() && age(0) >= EclipseTimes.WHOLE;
    }

    /** How far its helmet is folded away (0 to 1). */
    public float open(float partialTicks) {
        return turned(DATA_OPEN, partialTicks, 14);
    }

    private float turned(EntityDataAccessor<Integer> when, float partialTicks, float ticks) {
        int at = this.entityData.get(when);
        float k = at == 0 ? 1 : Mth.clamp(since(Math.abs(at), partialTicks) / ticks, 0, 1);
        return at > 0 ? k : 1 - k;
    }

    private void turn(EntityDataAccessor<Integer> when, boolean on) {
        if (this.entityData.get(when) > 0 != on) {
            int now = Math.max(1, (int) level().getGameTime());
            this.entityData.set(when, on ? now : -now);
        }
    }

    public boolean flying() {
        return this.entityData.get(DATA_FLYING) > 0 && whole();
    }

    /** How far it has taken off (0 to 1). */
    public float flying(float partialTicks) {
        return ending() ? 0 : turned(DATA_FLYING, partialTicks, 9);
    }

    /** Ticks since it last set its bearer down; a great many if it never has, or flies. */
    public float sinceLanding(float partialTicks) {
        int at = this.entityData.get(DATA_FLYING);
        return at < 0 && !ending() ? since(-at, partialTicks) : 10000;
    }

    public boolean boosting() {
        return this.entityData.get(DATA_BOOST) > 0 && flying();
    }

    /** Client: how fast it goes ahead, against as fast as it can. */
    public float fast(float partialTicks) {
        return Mth.lerp(partialTicks, fastO, fast);
    }

    public float energy() {
        return this.entityData.get(DATA_ENERGY);
    }

    public float heat() {
        return this.entityData.get(DATA_HEAT);
    }

    public float plates() {
        return this.entityData.get(DATA_PLATES);
    }

    /** Too hot to be driven, till it has cooled. */
    public boolean hot() {
        return (this.entityData.get(DATA_TROUBLE) & 1) != 0;
    }

    /** It has nothing left to fly with, till it has filled a little. */
    public boolean spent() {
        return (this.entityData.get(DATA_TROUBLE) & 2) != 0;
    }

    /** Ticks since it took off from the ground (it gathers itself, then goes); a great many if it did from the air, or does not fly. */
    public float sinceLaunch(float partialTicks) {
        return (this.entityData.get(DATA_TROUBLE) & 4) != 0 && flying() ? since(this.entityData.get(DATA_FLYING), partialTicks) : 10000;
    }

    private void trouble(int which, boolean on) {
        int now = this.entityData.get(DATA_TROUBLE);
        this.entityData.set(DATA_TROUBLE, on ? now | which : now & ~which);
    }

    @Nullable
    public LivingEntity bearer() {
        return level().getEntity(this.entityData.get(DATA_BEARER)) instanceof LivingEntity e ? e : null;
    }

    // ---------------------------------------------------------------- what is asked of it

    /** Whole at once, without its pieces coming one by one (the photographs of the tests). */
    public void hasten() {
        this.entityData.set(DATA_BORN, (int) level().getGameTime() - EclipseTimes.WHOLE + 1);
    }

    /** Its pieces let go, the other way round. */
    public void dismiss() {
        if (!ending()) {
            this.entityData.set(DATA_ENDING, Math.max(1, (int) level().getGameTime()));
            sound(ModSounds.ECLIPSE_DOFF.get(), 1, 1);
            LivingEntity bearer = getLivingOwner();
            if (bearer != null) {
                strengthen(bearer, false);
                hold(bearer, false);
            }
        }
    }

    // ---------------------------------------------------------------- its arms

    public float sinceFired(float partialTicks) {
        return since(this.entityData.get(DATA_FIRED), partialTicks);
    }

    /** Whether the last shot was of both palms at once. */
    public boolean both() {
        return this.entityData.get(DATA_SHOTS) >= 1000;
    }

    /** Whether that palm fired last (or both did). */
    public boolean fired(boolean right) {
        return both() || this.entityData.get(DATA_SHOTS) % 2 == 0 == right;
    }

    /** How far that arm is still thrown back by its shot. */
    public float kick(boolean right, float partialTicks) {
        float t = sinceFired(partialTicks);
        return !fired(right) || t > 8 ? 0 : Math.min(1, t + .4f) * (1 - Mth.clamp((t - 1) / 7, 0, 1)) * (both() ? 1.5f : 1);
    }

    /** How far that arm is raised to fire. */
    public float raised(boolean right, float partialTicks) {
        if (!whole()) {
            return 0;
        }
        float t = sinceFired(partialTicks), after = fired(right) && t >= 0 ? 1 - Mth.clamp((t - 12) / 8, 0, 1) : 0;
        return Math.max(after, Math.min(1, filled(partialTicks) * 6));
    }

    public boolean filling() {
        return this.entityData.get(DATA_FILLING) > 0 && whole();
    }

    /** How full both palms are (0 to 1). */
    public float filled(float partialTicks) {
        return filling() ? Mth.clamp(since(this.entityData.get(DATA_FILLING), partialTicks) / FILLS, 0, 1) : 0;
    }

    /** Ticks since the sun began to gather; less than 0: it does not burn. */
    public float sun(float partialTicks) {
        int at = this.entityData.get(DATA_SUN);
        return at > 0 && !ending() ? since(at, partialTicks) : -1;
    }

    public boolean shielded() {
        return this.entityData.get(DATA_SHIELD) > 0 && !ending();
    }

    public float shielded(float partialTicks) {
        return this.entityData.get(DATA_SHIELD) == 0 || ending() ? 0 : turned(DATA_SHIELD, partialTicks, 7);
    }

    public int ammo() {
        return this.entityData.get(DATA_AMMO);
    }

    /** Where its last shot, or its sun, went. */
    public Vec3 end() {
        return new Vec3(this.entityData.get(DATA_END));
    }

    static boolean foe(LivingEntity bearer, LivingEntity e) {
        return e != bearer && e.isAlive() && !e.isSpectator() && !e.isAlliedTo(bearer) && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand);
    }

    static void hurt(net.minecraft.world.entity.Entity by, LivingEntity bearer, LivingEntity e, float amount) {
        // Its shots follow one another faster than a creature is let be after a blow
        e.invulnerableTime = 0;
        DamageSources.applyDamage(e, amount, SpellUtil.damageSource(ModSpells.ECLIPSE_FRAME.get(), by, bearer));
    }

    /** What is in the way of where {@code bearer} looks: where it stops, and the first foe in it ({@code wide} about the line), if any. */
    private Vec3 aim(LivingEntity bearer, double wide, List<LivingEntity> through, boolean first) {
        Vec3 from = bearer.getEyePosition(), to = from.add(bearer.getLookAngle().scale(REACH));
        HitResult wall = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, bearer));
        if (wall.getType() != HitResult.Type.MISS) {
            to = wall.getLocation();
        }
        LivingEntity near = null;
        double least = Double.MAX_VALUE;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(from, to).inflate(1 + wide), e -> foe(bearer, e))) {
            var box = e.getBoundingBox().inflate(wide);
            Vec3 at = box.contains(from) ? from : box.clip(from, to).orElse(null);
            if (at == null) {
                continue;
            }
            if (!first) {
                through.add(e);
            } else if (at.distanceToSqr(from) < least) {
                least = at.distanceToSqr(from);
                near = e;
            }
        }
        if (near != null) {
            through.add(near);
            to = from.add(bearer.getLookAngle().scale(Math.sqrt(least) + near.getBbWidth() * .3));
        }
        return to;
    }

    private boolean ready(float cost) {
        return whole() && !hot() && !spent() && energy >= cost && sun(0) < 0;
    }

    /** A palm fires, one then the other. */
    public void shoot() {
        LivingEntity bearer = getLivingOwner();
        if (bearer == null || filling() || tickCount < shotAt || !ready(2)) {
            return;
        }
        shotAt = tickCount + SHOT_EVERY - 1;
        energy -= 1.6f;
        heat += 3.2f;
        List<LivingEntity> hit = new ArrayList<>();
        Vec3 to = aim(bearer, .25, hit, true);
        for (LivingEntity e : hit) {
            hurt(this, bearer, e, power * .55f);
            e.knockback(.35, bearer.getX() - e.getX(), bearer.getZ() - e.getZ());
        }
        fired(to, (this.entityData.get(DATA_SHOTS) % 1000 + 1) % 1000);
        sound(ModSounds.ECLIPSE_SHOT.get(), .9f, .94f + random.nextFloat() * .14f);
        sparks(to, 7);
    }

    /** Both palms fill, or let go: a shot as strong as it was long in coming, that bursts where it lands. */
    public void fill(boolean on) {
        LivingEntity bearer = getLivingOwner();
        if (bearer == null || on == filling()) {
            return;
        }
        if (on) {
            if (ready(8)) {
                turn(DATA_FILLING, true);
                sound(ModSounds.ECLIPSE_FILL.get(), .9f, 1);
            }
            return;
        }
        float k = filled(0);
        turn(DATA_FILLING, false);
        if (k < .25f || !ready(4)) {
            return;
        }
        energy -= 4 + 9 * k;
        heat += 8 + 14 * k;
        List<LivingEntity> hit = new ArrayList<>();
        Vec3 to = aim(bearer, .4, hit, true);
        double wide = 1.2 + 2.4 * k;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(to, to).inflate(wide), e -> foe(bearer, e))) {
            boolean full = hit.contains(e);
            if (full || e.getBoundingBox().getCenter().distanceTo(to) < wide + e.getBbWidth() / 2) {
                hurt(this, bearer, e, power * (full ? .8f + 2.2f * k : .4f + k));
                e.knockback(.6 + 1.2 * k, bearer.getX() - e.getX(), bearer.getZ() - e.getZ());
            }
        }
        fired(to, 1000);
        shotAt = tickCount + 12;
        sound(ModSounds.ECLIPSE_BLAST.get(), 1.2f, 1.1f - .2f * k);
        sparks(to, 30);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.EXPLOSION, to.x, to.y, to.z, 2, .3, .3, .3, 0);
        }
    }

    private void fired(Vec3 to, int shots) {
        this.entityData.set(DATA_END, to.toVector3f());
        this.entityData.set(DATA_SHOTS, shots);
        this.entityData.set(DATA_FIRED, (int) level().getGameTime());
    }

    private void sparks(Vec3 at, int n) {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, n, .12, .12, .12, .35);
        }
    }

    /** The black sun opens: it gathers, then burns through all there is before it. */
    public void sun() {
        if (ready(30) && !filling() && tickCount >= sunAt) {
            sunAt = tickCount + 260;
            this.entityData.set(DATA_SUN, Math.max(1, (int) level().getGameTime()));
            sound(ModSounds.ECLIPSE_SUN.get(), 1.4f, 1);
        }
    }

    private void burn(LivingEntity bearer) {
        int t = (int) sun(0);
        if (t < 0) {
            return;
        }
        List<LivingEntity> hit = new ArrayList<>();
        this.entityData.set(DATA_END, aim(bearer, .55, hit, false).toVector3f());
        if (t < SUN_GATHERS) {
            return;
        }
        energy -= .55f;
        heat += .85f;
        if (t % 4 == 0) {
            for (LivingEntity e : hit) {
                hurt(this, bearer, e, power * .5f);
            }
            sparks(end(), 8);
        }
        if (t >= SUN_GATHERS + SUN_BURNS || energy <= 0 || heat >= 100) {
            this.entityData.set(DATA_SUN, 0);
        }
    }

    /** A shield of light round its bearer. */
    public void shield() {
        if (whole() && !shielded() && energy >= 25 && tickCount >= shieldAt) {
            energy -= 22;
            raise();
        }
    }

    private void raise() {
        shieldAt = tickCount + 300;
        turn(DATA_SHIELD, true);
        sound(ModSounds.ECLIPSE_SHIELD.get(), 1, 1);
    }

    /** One missile to each of {@code marked} (or two, three... if they are few and it has enough). */
    public void salvo(int[] marked) {
        LivingEntity bearer = getLivingOwner();
        if (bearer == null || !ready(3) || marked.length == 0 || ammo() <= 0) {
            return;
        }
        List<LivingEntity> foes = new ArrayList<>();
        for (int i = 0; i < Math.min(marked.length, SALVO); i++) {
            if (level().getEntity(marked[i]) instanceof LivingEntity e && foe(bearer, e) && e.distanceTo(bearer) < 80 && !foes.contains(e)) {
                foes.add(e);
            }
        }
        int n = foes.isEmpty() ? 0 : Math.min(ammo(), Math.max(foes.size(), Math.min(3, foes.size() * 3)));
        float yaw = bearer.yBodyRot * Mth.DEG_TO_RAD;
        Vec3 right = new Vec3(-Mth.cos(yaw), 0, -Mth.sin(yaw)), back = new Vec3(Mth.sin(yaw), 0, -Mth.cos(yaw));
        for (int i = 0; i < n; i++) {
            double side = i % 2 == 0 ? 1 : -1;
            Vec3 from = bearer.position().add(0, bearer.getBbHeight() * .84, 0).add(right.scale(side * .36)), way = right.scale(side * (.16 + .05 * i)).add(back.scale(.06)).add(0, .52 + random.nextDouble() * .14, 0);
            EclipseMissile.launch(level(), bearer, foes.get(i % foes.size()), from, way.add(bearer.getDeltaMovement().scale(.5)), power * .75f);
        }
        if (n > 0) {
            this.entityData.set(DATA_AMMO, ammo() - n);
            heat += 1.5f * n;
            ammoAt = tickCount;
            sound(ModSounds.ECLIPSE_MISSILES.get(), 1, 1);
        }
    }

    /** What the shield stops, and the blow it raises it against by itself, once in a minute: one that would all but kill its bearer. */
    public boolean stops(LivingEntity bearer, float amount) {
        if (!shielded() && whole() && amount > 0 && bearer.getHealth() - amount * .7f < bearer.getMaxHealth() * .22f && tickCount - savedAt > 1200) {
            savedAt = tickCount;
            raise();
            if (bearer instanceof ServerPlayer player) {
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("gui.arcanes_oublies.eclipse.saved").withStyle(net.minecraft.ChatFormatting.RED), true);
            }
        }
        if (!shielded()) {
            return false;
        }
        energy = Math.max(0, energy - amount * .6f);
        sound(ModSounds.ECLIPSE_SHIELD.get(), .5f, 1.6f);
        return true;
    }

    /** Off the ground, or no more. */
    public void fly(boolean on) {
        LivingEntity bearer = getLivingOwner();
        if (bearer == null || on == flying() || on && (!whole() || spent())) {
            return;
        }
        boolean ground = bearer.onGround();
        trouble(4, on && ground);
        turn(DATA_FLYING, on);
        turn(DATA_BOOST, false);
        if (!on || !ground) {
            sound(on ? ModSounds.ECLIPSE_TAKEOFF.get() : ModSounds.ECLIPSE_LAND.get(), on ? 1 : .7f, 1);
        }
        if (!on && ground) {
            dust(bearer, 26);
        }
    }

    /** The ground thrown up in a ring round their feet. */
    private void dust(LivingEntity bearer, int n) {
        var ground = level().getBlockState(net.minecraft.core.BlockPos.containing(bearer.getX(), bearer.getY() - .4, bearer.getZ()));
        if (level() instanceof ServerLevel server && !ground.isAir()) {
            for (int i = 0; i < n; i++) {
                double a = i * Math.PI * 2 / n;
                // No count: each flies the way it is given
                server.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, ground), bearer.getX() + Math.cos(a) * .7, bearer.getY() + .1, bearer.getZ() + Math.sin(a) * .7, 0,
                        Math.cos(a), .35 + random.nextDouble() * .3, Math.sin(a), .35);
            }
            server.sendParticles(ParticleTypes.CLOUD, bearer.getX(), bearer.getY() + .1, bearer.getZ(), n / 2, .5, .05, .5, .10);
        }
    }

    /** Driven as fast as it goes, or no more. */
    public void boost(boolean on) {
        if (on ? flying() && !hot() && !boosting() : boosting()) {
            turn(DATA_BOOST, on);
            if (on) {
                sound(ModSounds.ECLIPSE_BOOST.get(), 1, 1);
            }
        }
    }

    /** Its plates take a part of a blow, as long as they hold: what is left of it for their bearer. */
    public float struck(float amount) {
        float taken = amount * .3f * plates / 100;
        plates = Math.max(0, plates - amount * 1.4f);
        struckAt = tickCount;
        return amount - taken;
    }

    /** The helmet folds away, or shuts again. */
    public void visor() {
        if (whole()) {
            int now = Math.max(1, (int) level().getGameTime());
            boolean open = this.entityData.get(DATA_OPEN) <= 0;
            this.entityData.set(DATA_OPEN, open ? now : -now);
            sound(open ? ModSounds.ECLIPSE_VISOR.get() : ModSounds.ECLIPSE_SEAL.get(), .8f, 1);
        }
    }

    // ---------------------------------------------------------------- each tick

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            LivingEntity bearer = bearer();
            if (bearer != null) {
                SEEN.put(bearer, this);
                steps(bearer);
                fastO = fast;
                double ahead = flying() ? new Vec3(bearer.getX() - bearer.xo, bearer.getY() - bearer.yo, bearer.getZ() - bearer.zo).dot(bearer.getLookAngle()) : 0;
                fast += (Mth.clamp((float) (ahead / EclipseFlight.DRIVEN), 0, 1) - fast) * .22f;
                if (flying()) {
                    trail.addFirst(bearer.position());
                }
                if (!trail.isEmpty() && (!flying() || trail.size() > 20)) {
                    trail.removeLast();
                }
            }
            return;
        }
        LivingEntity bearer = getLivingOwner();
        int age = (int) age(0);
        if (bearer == null || !bearer.isAlive() || bearer.level() != level() || ending() && sinceEnding(0) >= EclipseTimes.OFF) {
            discard();
            return;
        }
        HERE.put(bearer, this);
        moveTo(bearer.getX(), bearer.getY(), bearer.getZ(), 0, 0);
        if (ending()) {
            return;
        }
        if (age >= this.entityData.get(DATA_LIFE)) {
            dismiss();
            return;
        }
        if (age <= EclipseTimes.WHOLE) {
            putOn(bearer, age);
        } else {
            run(bearer);
        }
    }

    /** What it holds, burns and mends, each tick. */
    private void run(LivingEntity bearer) {
        boolean flies = flying(), driven = boosting();
        if (flies && (int) sinceLaunch(0) == EclipseFlight.GATHERS) {
            sound(ModSounds.ECLIPSE_TAKEOFF.get(), 1.2f, 1);
            dust(bearer, 40);
        }
        if (bearer instanceof ServerPlayer player && tickCount % 4 == 0) {
            com.waylays.arcanes.compat.epicfight.EfCompat.aside(player, flies || player.getMainHandItem().isEmpty());
        }
        if (flies) {
            bearer.resetFallDistance();
            if (bearer instanceof ServerPlayer player) {
                // The game's own watch against those who fly without leave
                player.connection.aboveGroundTickCount = 0;
            } else {
                bearer.setDeltaMovement(EclipseFlight.velocity(bearer, bearer.getDeltaMovement(), 0, 0, false, false, driven));
            }
            if (bearer.onGround() && since(this.entityData.get(DATA_FLYING), 0) > 12) {
                fly(false);
            }
        }
        burn(bearer);
        if (shielded() && since(this.entityData.get(DATA_SHIELD), 0) > SHIELD_STANDS) {
            turn(DATA_SHIELD, false);
        }
        if (ammo() < MISSILES && tickCount - ammoAt > 70) {
            ammoAt = tickCount;
            this.entityData.set(DATA_AMMO, ammo() + 1);
        }
        energy = Mth.clamp(energy + (driven ? -.24f : flies ? -.05f : .16f), 0, 100);
        heat = Mth.clamp(heat + (driven ? .62f : flies ? -.3f : -.5f), 0, 100);
        if (tickCount - struckAt > 120) {
            plates = Math.min(100, plates + .06f);
        }
        if (heat >= 100 && !hot()) {
            trouble(1, true);
            boost(false);
            sound(ModSounds.ECLIPSE_VISOR.get(), 1, .6f);
            spark(bearer, .7, 16);
        } else if (hot() && heat < 45) {
            trouble(1, false);
        }
        if (energy <= 0 && flies) {
            trouble(2, true);
            fly(false);
        } else if (spent() && energy > 15) {
            trouble(2, false);
        }
        // Told in halves: what no one could see is not worth telling
        this.entityData.set(DATA_ENERGY, Math.round(energy * 2) / 2f);
        this.entityData.set(DATA_HEAT, Math.round(heat * 2) / 2f);
        this.entityData.set(DATA_PLATES, Math.round(plates * 2) / 2f);
    }

    private void putOn(LivingEntity bearer, int age) {
        if (age <= 1) {
            hold(bearer, true);
            sound(ModSounds.ECLIPSE_WAKE.get(), 1, 1);
        }
        for (int at : EclipseTimes.LOCKS) {
            if (age == at) {
                sound(ModSounds.ECLIPSE_LOCK.get(), .7f, .85f + .003f * at + random.nextFloat() * .12f);
                spark(bearer, at < 36 ? .25 : at < 50 ? .55 : at < 62 ? .6 : .9, 5);
            }
        }
        if (age == EclipseTimes.SHUT) {
            sound(ModSounds.ECLIPSE_SEAL.get(), 1, 1);
        }
        if (age == EclipseTimes.WHOLE) {
            hold(bearer, false);
            strengthen(bearer, true);
            sound(ModSounds.ECLIPSE_ONLINE.get(), 1.2f, 1);
            spark(bearer, .6, 40);
            // The blow of its waking: it hurts no one, but they do not stay near
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, bearer.getBoundingBox().inflate(WAKES), e -> e != bearer && e.isAlive() && !e.isAlliedTo(bearer))) {
                Vec3 away = e.position().subtract(bearer.position());
                double far = away.horizontalDistance();
                if (far < WAKES) {
                    e.knockback(1.3 * (1 - far / WAKES) + .3, -away.x, -away.z);
                    e.hurtMarked = true;
                }
            }
        }
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY() + 1, getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    private void spark(LivingEntity bearer, double high, int n) {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, bearer.getX(), bearer.getY() + bearer.getBbHeight() * high, bearer.getZ(), n, .3, .2, .3, .25);
        }
    }

    /** Client: the weight of it, at each step. */
    private void steps(LivingEntity bearer) {
        if (whole() && bearer.onGround() && bearer.walkDist - walked > 1.15f) {
            walked = bearer.walkDist;
            level().playLocalSound(bearer.getX(), bearer.getY(), bearer.getZ(), ModSounds.ECLIPSE_STEP.get(), SoundSource.PLAYERS, .28f, .9f + random.nextFloat() * .2f, false);
        } else if (walked > bearer.walkDist) {
            walked = bearer.walkDist;
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && !isRemoved()) {
            LivingEntity bearer = getLivingOwner();
            if (bearer != null) {
                strengthen(bearer, false);
                hold(bearer, false);
                if (bearer instanceof ServerPlayer player) {
                    com.waylays.arcanes.compat.epicfight.EfCompat.aside(player, false);
                }
                SteamSpell.closeRecast("eclipse_frame", bearer);
            }
        }
        super.remove(reason);
    }

    // ---------------------------------------------------------------- what it does for its bearer

    /** Rooted where they stand while the pieces come. */
    private static void hold(LivingEntity bearer, boolean on) {
        modify(bearer, Attributes.MOVEMENT_SPEED, "held", on ? -.95 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        modify(bearer, Attributes.JUMP_STRENGTH, "held", on ? -1 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    private static void strengthen(LivingEntity bearer, boolean on) {
        modify(bearer, Attributes.ARMOR, "plates", on ? 16 : 0, AttributeModifier.Operation.ADD_VALUE);
        modify(bearer, Attributes.ARMOR_TOUGHNESS, "plates", on ? 8 : 0, AttributeModifier.Operation.ADD_VALUE);
        modify(bearer, Attributes.KNOCKBACK_RESISTANCE, "plates", on ? .6 : 0, AttributeModifier.Operation.ADD_VALUE);
        modify(bearer, Attributes.ATTACK_DAMAGE, "plates", on ? 5 : 0, AttributeModifier.Operation.ADD_VALUE);
        modify(bearer, Attributes.MOVEMENT_SPEED, "plates", on ? .15 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        modify(bearer, Attributes.STEP_HEIGHT, "plates", on ? .5 : 0, AttributeModifier.Operation.ADD_VALUE);
    }

    private static void modify(LivingEntity e, Holder<Attribute> attribute, String name, double amount, AttributeModifier.Operation how) {
        AttributeInstance at = e.getAttribute(attribute);
        if (at != null) {
            var id = ArcanesOublies.id("eclipse." + name);
            if (amount == 0) {
                at.removeModifier(id);
            } else {
                at.addOrUpdateTransientModifier(new AttributeModifier(id, amount, how));
            }
        }
    }
}
