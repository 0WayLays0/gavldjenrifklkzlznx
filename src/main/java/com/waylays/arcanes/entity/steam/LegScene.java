package com.waylays.arcanes.entity.steam;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.steam.SteamSpell;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The Galvanic Leg on its bearer (Arcane Steampunk), in the place of their right leg till it is folded away. No fall hurts them: they spring back up from it, and it
 * shakes whoever is near; crouched, they leap high; in the air, they spring once more; they kick as they turn over; they step as lightning does. A player's own
 * springs are moved by their own game (see client/render/steam/LegClient), all the rest by the server.
 */
public class LegScene extends SpellEffectEntity {
    public static final int LIFE = 20 * 600, PUTS_ON = 16, FOLDS = 10;
    /** A step of lightning: how far, how soon again, how long it is seen, what mana it asks for. */
    public static final float DASH_RANGE = 9;
    public static final int DASH_EVERY = 34, DASH_SHOWN = 12, DASH_MANA = 8;
    /** The kick: its reach, how soon again, how long they turn over, when the foot is highest, its mana. */
    public static final float KICK_RANGE = 3.4f;
    public static final int KICK_EVERY = 24, KICK_TIME = 13, KICK_AT = 4, KICK_MANA = 5;
    /** From what height one springs back up (blocks), how much of it (more with the jump held down), and at the most; how high one leaps crouched. */
    public static final float SPRINGS_FROM = 2.4f, SPRING = .55f, SPRING_HELD = .85f, SPRING_MOST = 14, LEAP = 7.5f, AIR = 2.6f;
    public static final int SPRING_SHOWN = 14;
    /** What a spring is: back up from a fall, a leap, one in the air, a fall broken with no spring. */
    public static final int BOUNCED = 0, LEAPT = 1, IN_AIR = 2, STOOD = 3;

    private static final EntityDataAccessor<Integer> DATA_BEARER = SynchedEntityData.defineId(LegScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BORN = SynchedEntityData.defineId(LegScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ENDING = SynchedEntityData.defineId(LegScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_DASHED = SynchedEntityData.defineId(LegScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> DATA_FROM = SynchedEntityData.defineId(LegScene.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_TO = SynchedEntityData.defineId(LegScene.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> DATA_KICKED = SynchedEntityData.defineId(LegScene.class, EntityDataSerializers.INT);
    /** Whether the last kick was a dive (over forwards), not one from the ground (over backwards). */
    private static final EntityDataAccessor<Boolean> DATA_DIVES = SynchedEntityData.defineId(LegScene.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_SPRUNG = SynchedEntityData.defineId(LegScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_HOW = SynchedEntityData.defineId(LegScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> DATA_WHERE = SynchedEntityData.defineId(LegScene.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> DATA_FORCE = SynchedEntityData.defineId(LegScene.class, EntityDataSerializers.FLOAT);
    private static final Map<LivingEntity, LegScene> HERE = Collections.synchronizedMap(new WeakHashMap<>()), SEEN = Collections.synchronizedMap(new WeakHashMap<>());

    @Nullable
    private AbstractSpell spell;
    private float power = 1;
    private int kicksAt = -1;
    private double springs;
    private boolean aloft;

    public LegScene(EntityType<? extends LegScene> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static LegScene attach(Level level, LivingEntity bearer, @Nullable AbstractSpell spell, float power) {
        LegScene s = new LegScene(ModEntities.LEG_SCENE.get(), level);
        s.setOwner(bearer);
        s.spell = spell;
        s.power = power;
        s.entityData.set(DATA_BEARER, bearer.getId());
        s.entityData.set(DATA_BORN, (int) level.getGameTime());
        s.moveTo(bearer.getX(), bearer.getY(), bearer.getZ(), 0, 0);
        level.addFreshEntity(s);
        HERE.put(bearer, s);
        s.sound(ModSounds.STEAM_ASSEMBLE.get(), .9f, 1.15f);
        return s;
    }

    /** The one {@code e} has, if any (not one being folded away, on the server). On either side. */
    @Nullable
    public static LegScene worn(LivingEntity e) {
        LegScene s = (e.level().isClientSide ? SEEN : HERE).get(e);
        return s == null || s.isRemoved() || s.level() != e.level() || s.entityData.get(DATA_BEARER) != e.getId() || !e.level().isClientSide && s.ending() ? null : s;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BEARER, -1);
        builder.define(DATA_BORN, 0);
        builder.define(DATA_ENDING, 0);
        builder.define(DATA_DASHED, -1000);
        builder.define(DATA_FROM, new Vector3f());
        builder.define(DATA_TO, new Vector3f());
        builder.define(DATA_KICKED, -1000);
        builder.define(DATA_DIVES, false);
        builder.define(DATA_SPRUNG, -1000);
        builder.define(DATA_HOW, 0);
        builder.define(DATA_WHERE, new Vector3f());
        builder.define(DATA_FORCE, 0f);
    }

    // ---------------------------------------------------------------- what the renderer and the tests read

    @Nullable
    public LivingEntity bearer() {
        return level().getEntity(this.entityData.get(DATA_BEARER)) instanceof LivingEntity e ? e : null;
    }

    private float since(EntityDataAccessor<Integer> when, float partialTicks) {
        return (int) level().getGameTime() - this.entityData.get(when) + partialTicks;
    }

    public boolean ending() {
        return this.entityData.get(DATA_ENDING) != 0;
    }

    /** How much of it is there: it is put together from the hip down, and folded the other way (0 to 1). */
    public float there(float partialTicks) {
        return ending() ? 1 - Mth.clamp(since(DATA_ENDING, partialTicks) / FOLDS, 0, 1) : Mth.clamp(since(DATA_BORN, partialTicks) / PUTS_ON, 0, 1);
    }

    public float sinceDash(float partialTicks) {
        return since(DATA_DASHED, partialTicks);
    }

    public Vec3 from() {
        return new Vec3(this.entityData.get(DATA_FROM));
    }

    public Vec3 to() {
        return new Vec3(this.entityData.get(DATA_TO));
    }

    public float sinceKick(float partialTicks) {
        return since(DATA_KICKED, partialTicks);
    }

    public boolean dives() {
        return this.entityData.get(DATA_DIVES);
    }

    public float sinceSpring(float partialTicks) {
        return since(DATA_SPRUNG, partialTicks);
    }

    public int how() {
        return this.entityData.get(DATA_HOW);
    }

    public Vec3 where() {
        return new Vec3(this.entityData.get(DATA_WHERE));
    }

    /** How hard the last spring was (0 to 1). */
    public float force() {
        return this.entityData.get(DATA_FORCE);
    }

    public int seed() {
        return getId() * 7919;
    }

    // ---------------------------------------------------------------- how high

    /** How fast one must leave the ground to rise {@code height} blocks (gravity and the air's drag counted). */
    public static double speedFor(double height) {
        for (double v = .2; v < 5; v += .01) {
            double y = 0;
            for (double s = v; s > 0; s = (s - .08) * .98) {
                y += s;
            }
            if (y >= height) {
                return v;
            }
        }
        return 5;
    }

    /** How high one springs back from a fall of {@code height} ({@code held}: the jump held down). */
    public static double springsBack(double height, boolean held) {
        return Math.min(SPRING_MOST, height * (held ? SPRING_HELD : SPRING));
    }

    // ---------------------------------------------------------------- what is asked of it

    /** Folded away. */
    public void fold() {
        if (!ending()) {
            this.entityData.set(DATA_ENDING, Math.max(1, (int) level().getGameTime()));
            sound(ModSounds.STEAM_FOLD.get(), .8f, 1.1f);
        }
    }

    private boolean ready(LivingEntity bearer) {
        return !ending() && since(DATA_BORN, 0) >= PUTS_ON && bearer.isAlive() && !bearer.isPassenger();
    }

    private static boolean pays(LivingEntity e, int mana) {
        if (e instanceof ServerPlayer player && !player.getAbilities().instabuild) {
            MagicData data = MagicData.getPlayerMagicData(player);
            if (data.getMana() < mana) {
                player.displayClientMessage(Component.translatable("ui.arcanes_oublies.leg.no_mana"), true);
                return false;
            }
            data.addMana(-mana);
        }
        return true;
    }

    private static Vec3 flat(Vec3 v) {
        Vec3 f = new Vec3(v.x, 0, v.z);
        return f.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : f.normalize();
    }

    /** A step of lightning along {@code way}: there at once, through whoever stands between, stopped by walls. */
    public boolean dash(Vec3 way) {
        LivingEntity b = getLivingOwner();
        if (b == null || !ready(b) || since(DATA_DASHED, 0) < DASH_EVERY || way.lengthSqr() < 1.0E-6) {
            return false;
        }
        Vec3 from = b.position(), to = reach(b, way.normalize());
        if (to.distanceToSqr(from) < .6 || !pays(b, DASH_MANA)) {
            return false;
        }
        Vec3 half = new Vec3(0, b.getBbHeight() * .5, 0), a = from.add(half), z = to.add(half);
        for (LivingEntity e : enemies(new AABB(a, z).inflate(1.4))) {
            AABB box = e.getBoundingBox().inflate(.6, .5, .6);
            if (box.contains(a) || box.clip(a, z).isPresent()) {
                e.invulnerableTime = 0;
                if (hurt(e, power * .75f)) {
                    // Stunned: every muscle at once
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 24, 3, false, false, true));
                }
            }
        }
        this.entityData.set(DATA_FROM, a.toVector3f());
        this.entityData.set(DATA_TO, z.toVector3f());
        this.entityData.set(DATA_DASHED, (int) level().getGameTime());
        sound(ModSounds.LEG_DASH.get(), 1.1f, .95f + .1f * random.nextFloat());
        b.teleportTo(to.x, to.y, to.z);
        b.resetFallDistance();
        push(b, way.normalize().multiply(.35, .15, .35));
        sound(ModSounds.LEG_DASH.get(), .7f, 1.3f);
        return true;
    }

    /** How far along {@code way} {@code b} can be: up steps of a block, not through walls. */
    private Vec3 reach(LivingEntity b, Vec3 way) {
        Vec3 from = b.position(), at = from;
        AABB box = b.getBoundingBox().deflate(.02);
        for (float d = .25f; d <= DASH_RANGE; d += .25f) {
            Vec3 next = at.add(way.scale(.25)), found = null;
            for (float up = 0; up <= 1.01f && found == null; up += .5f) {
                Vec3 p = next.add(0, up, 0);
                if (level().hasChunkAt(net.minecraft.core.BlockPos.containing(p)) && level().noCollision(b, box.move(p.subtract(from)))) {
                    found = p;
                }
            }
            if (found == null) {
                break;
            }
            at = found;
        }
        return at;
    }

    /** The kick as they turn over: backwards from the ground, that sends foes up; forwards out of the air, that drives them down. */
    public boolean kick() {
        LivingEntity b = getLivingOwner();
        if (b == null || !ready(b) || since(DATA_KICKED, 0) < KICK_EVERY || !pays(b, KICK_MANA)) {
            return false;
        }
        boolean dives = !b.onGround() && !b.isInWater();
        Vec3 ahead = flat(b.getLookAngle());
        this.entityData.set(DATA_DIVES, dives);
        this.entityData.set(DATA_KICKED, (int) level().getGameTime());
        kicksAt = (int) level().getGameTime() + (dives ? KICK_AT + 1 : KICK_AT - 1);
        if (dives) {
            push(b, ahead.scale(.72).add(0, -.35, 0));
        } else {
            b.setDeltaMovement(ahead.scale(-.34).add(0, .56, 0));
            b.hurtMarked = true;
        }
        b.resetFallDistance();
        sound(ModSounds.LEG_KICK.get(), 1, dives ? .85f : 1);
        return true;
    }

    private void kicks(LivingEntity b) {
        Vec3 ahead = flat(b.getLookAngle()), mid = b.position().add(0, b.getBbHeight() * .5, 0);
        for (LivingEntity e : enemies(b.getBoundingBox().inflate(KICK_RANGE, 2.4, KICK_RANGE))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(mid);
            double far = to.horizontalDistance() - e.getBbWidth() / 2;
            if (far > KICK_RANGE || far > .9 && flat(to).dot(ahead) < .2) {
                continue;
            }
            e.invulnerableTime = 0;
            if (hurt(e, power * (dives() ? 1.35f : 1.1f))) {
                double holds = 1 - .8 * Math.min(1, e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
                e.setDeltaMovement((dives() ? ahead.scale(.5).add(0, -.5, 0) : ahead.scale(.28).add(0, .88, 0)).scale(holds));
                e.hurtMarked = true;
            }
        }
    }

    /** They have come down from {@code height}: whoever is near feels it. A creature springs back up by itself; a player's own game does it for them. */
    public void landed(float height) {
        LivingEntity b = getLivingOwner();
        boolean dove = dives() && since(DATA_KICKED, 0) < 30;
        if (b == null || ending() || height < SPRINGS_FROM && !dove) {
            return;
        }
        float force = Mth.clamp((dove ? Math.max(height, 3) + 3 : height) / 14, .15f, 1), wide = 1.8f + 2.6f * force;
        for (LivingEntity e : enemies(b.getBoundingBox().inflate(wide, 1.2, wide))) {
            if (e.position().subtract(b.position()).horizontalDistance() < wide + e.getBbWidth() / 2) {
                hurt(e, power * (.35f + .85f * force));
                e.knockback(.35 + .5 * force, b.getX() - e.getX(), b.getZ() - e.getZ());
            }
        }
        boolean stands = b.isShiftKeyDown();
        sprung(stands ? STOOD : BOUNCED, force);
        if (!stands && !(b instanceof Player)) {
            springs = speedFor(springsBack(height, false));
        }
    }

    /** They spring: seen and heard by all. */
    public void sprung(int how, float force) {
        LivingEntity b = getLivingOwner();
        if (b == null || ending()) {
            return;
        }
        this.entityData.set(DATA_HOW, how);
        this.entityData.set(DATA_FORCE, Mth.clamp(force, 0, 1));
        this.entityData.set(DATA_WHERE, b.position().toVector3f());
        this.entityData.set(DATA_SPRUNG, (int) level().getGameTime());
        if (how == BOUNCED || how == STOOD) {
            sound(ModSounds.LEG_LAND.get(), .7f + .5f * force, 1.1f - .25f * force);
        }
        if (how != STOOD) {
            sound(ModSounds.LEG_SPRING.get(), .8f, how == IN_AIR ? 1.35f : how == LEAPT ? .85f : 1.05f);
        }
        b.resetFallDistance();
    }

    // ---------------------------------------------------------------- helpers

    private static void push(LivingEntity e, Vec3 v) {
        e.setDeltaMovement(v);
        e.hurtMarked = true;
    }

    private List<LivingEntity> enemies(AABB box) {
        LivingEntity b = getLivingOwner();
        return level().getEntitiesOfClass(LivingEntity.class, box, e -> e != b && e.isAlive() && !e.isSpectator() && !SpellUtil.isAlly(b, e));
    }

    private boolean hurt(LivingEntity e, float amount) {
        LivingEntity b = getLivingOwner();
        return spell != null ? DamageSources.applyDamage(e, amount, SpellUtil.damageSource(spell, this, b)) : e.hurt(level().damageSources().magic(), amount);
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        LivingEntity b = getLivingOwner();
        Vec3 at = b != null ? b.position() : position();
        level().playSound(null, at.x, at.y + .5, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    // ---------------------------------------------------------------- each tick

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            LivingEntity bearer = bearer();
            if (bearer != null) {
                SEEN.put(bearer, this);
            }
            return;
        }
        LivingEntity b = getLivingOwner();
        if (b == null || !b.isAlive() || b.level() != level() || b.isSpectator() || ending() && since(DATA_ENDING, 0) > FOLDS) {
            discard();
            return;
        }
        if (since(DATA_BORN, 0) > LIFE) {
            fold();
        }
        HERE.put(b, this);
        moveTo(b.getX(), b.getY(), b.getZ(), 0, 0);
        help(b, !ending());
        if (kicksAt >= 0 && (int) level().getGameTime() >= kicksAt) {
            kicksAt = -1;
            kicks(b);
        }
        if (springs > 0) {
            push(b, new Vec3(b.getDeltaMovement().x, springs, b.getDeltaMovement().z));
            springs = 0;
        }
        if (dives() && since(DATA_KICKED, 0) < 30) {
            // A dive that ends on the ground strikes it, however short the fall
            if (aloft && b.onGround() && since(DATA_SPRUNG, 0) > 3) {
                landed(0);
            }
        }
        aloft = !b.onGround();
        if (b instanceof ServerPlayer player && since(DATA_SPRUNG, 0) < 40) {
            // Thrown up by their own leg, not flying
            player.connection.aboveGroundTickCount = 0;
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        LivingEntity b = level().isClientSide || isRemoved() ? null : getLivingOwner();
        if (b != null) {
            help(b, false);
            SteamSpell.closeRecast("galvanic_leg", b);
        }
        super.remove(reason);
    }

    /** A longer stride, a step taken without a jump. */
    private static void help(LivingEntity e, boolean on) {
        modify(e, Attributes.STEP_HEIGHT, "step", on ? .45 : 0, AttributeModifier.Operation.ADD_VALUE);
        modify(e, Attributes.MOVEMENT_SPEED, "stride", on ? .12 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    private static void modify(LivingEntity e, Holder<Attribute> attribute, String name, double amount, AttributeModifier.Operation how) {
        AttributeInstance at = e.getAttribute(attribute);
        if (at != null) {
            var id = ArcanesOublies.id("leg." + name);
            AttributeModifier now = at.getModifier(id);
            if (amount == 0) {
                at.removeModifier(id);
            } else if (now == null || now.amount() != amount) {
                at.addOrUpdateTransientModifier(new AttributeModifier(id, amount, how));
            }
        }
    }
}
