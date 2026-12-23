package com.waylays.arcanes.entity.exo;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.entity.steam.Stilts;
import com.waylays.arcanes.item.ExoskeletonItem;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.registry.ModSounds;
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
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The Arachnid Exoskeleton at work on its bearer, as long as it is worn: folded, or its six legs out in the place of theirs. It says
 * what it does (clings, strikes) and does it on the server; how each leg goes is worked out on each client ({@link ExoGait}).
 */
public class ExoScene extends SpellEffectEntity {
    /** How long a leg takes to come out; ticks between two blows; how far they reach, how hard they strike. */
    public static final int OPENS = 11, STRIKE_EVERY = 7;
    public static final float REACH = 4.5f, DAMAGE = 8;
    /** Clinging: how far it holds on from, how high it keeps its bearer, how fast it goes. */
    private static final double HOLDS = 3.6, HEIGHT = 1.15, SPEED = .36;

    private static final EntityDataAccessor<Integer> DATA_BEARER = SynchedEntityData.defineId(ExoScene.class, EntityDataSerializers.INT);
    /** Since when its legs are out, since when it clings; less than 0: since when no longer; 0: it never did. */
    private static final EntityDataAccessor<Integer> DATA_OPEN = SynchedEntityData.defineId(ExoScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_CLING = SynchedEntityData.defineId(ExoScene.class, EntityDataSerializers.INT);
    /** The last blow: when, with which leg, where. */
    private static final EntityDataAccessor<Integer> DATA_STRUCK = SynchedEntityData.defineId(ExoScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LEG = SynchedEntityData.defineId(ExoScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> DATA_AT = SynchedEntityData.defineId(ExoScene.class, EntityDataSerializers.VECTOR3);
    /** Who wears one, on each side. */
    private static final Map<LivingEntity, ExoScene> HERE = Collections.synchronizedMap(new WeakHashMap<>()), SEEN = Collections.synchronizedMap(new WeakHashMap<>());

    /** Client: its legs, right then left of each pair, from the front one back; ticks since their bearer left the ground. */
    public final ExoGait.Leg[] legs = {new ExoGait.Leg(), new ExoGait.Leg(), new ExoGait.Leg(), new ExoGait.Leg(), new ExoGait.Leg(), new ExoGait.Leg()};
    private int aloft;
    private int strikeAt;

    public ExoScene(EntityType<? extends ExoScene> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static ExoScene wear(Level level, LivingEntity bearer) {
        ExoScene s = new ExoScene(ModEntities.EXO_SCENE.get(), level);
        s.setOwner(bearer);
        s.entityData.set(DATA_BEARER, bearer.getId());
        s.moveTo(bearer.getX(), bearer.getY(), bearer.getZ(), 0, 0);
        level.addFreshEntity(s);
        HERE.put(bearer, s);
        return s;
    }

    /** The one {@code e} wears, if any. On either side. */
    @Nullable
    public static ExoScene worn(LivingEntity e) {
        ExoScene s = (e.level().isClientSide ? SEEN : HERE).get(e);
        return s == null || s.isRemoved() || s.level() != e.level() || s.entityData.get(DATA_BEARER) != e.getId() ? null : s;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BEARER, -1);
        builder.define(DATA_OPEN, 0);
        builder.define(DATA_CLING, 0);
        builder.define(DATA_STRUCK, -1000);
        builder.define(DATA_LEG, 0);
        builder.define(DATA_AT, new Vector3f());
    }

    @Nullable
    public LivingEntity bearer() {
        return level().getEntity(this.entityData.get(DATA_BEARER)) instanceof LivingEntity e ? e : null;
    }

    /** Its legs are out, or on their way. */
    public boolean open() {
        return this.entityData.get(DATA_OPEN) > 0;
    }

    /** How far leg {@code i} is out (0 to 1): one pair after the other, the front one first; the last first as they fold. */
    public float open(int i, float partialTicks) {
        int at = this.entityData.get(DATA_OPEN);
        if (at == 0) {
            return 0;
        }
        float late = (at > 0 ? i / 2 : 2 - i / 2) * 3 + i % 2 * 1.5f, k = Mth.clamp(((int) level().getGameTime() - Math.abs(at) + partialTicks - late) / OPENS, 0, 1);
        return at > 0 ? k : 1 - k;
    }

    public boolean clings() {
        return this.entityData.get(DATA_CLING) > 0 && open();
    }

    private void turn(EntityDataAccessor<Integer> when, boolean on) {
        if (this.entityData.get(when) > 0 != on) {
            int now = Math.max(1, (int) level().getGameTime());
            this.entityData.set(when, on ? now : -now);
        }
    }

    // ---------------------------------------------------------------- what is asked of it

    /** Its legs out, or folded away. */
    public void unfold(boolean on) {
        if (on != open()) {
            turn(DATA_CLING, false);
            turn(DATA_OPEN, on);
            sound(on ? ModSounds.STEAM_ASSEMBLE.get() : ModSounds.STEAM_FOLD.get(), .8f, 1.25f);
        }
    }

    /** Taking hold of the ground and the walls, or no more. */
    public void cling() {
        if (open()) {
            turn(DATA_CLING, !clings());
            sound(ModSounds.STEAM_TURN.get(), .7f, clings() ? 1.2f : .9f);
        }
    }

    /** One of the two front claws, in turn, at whoever is before its bearer. */
    public void strike() {
        LivingEntity bearer = getLivingOwner();
        if (bearer == null || open(1, 0) < 1 || tickCount < strikeAt) {
            return;
        }
        strikeAt = tickCount + STRIKE_EVERY;
        Vec3 eye = bearer.getEyePosition(), look = bearer.getLookAngle(), end = eye.add(look.scale(REACH));
        LivingEntity foe = null;
        double least = Double.MAX_VALUE;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, bearer.getBoundingBox().inflate(REACH + 1), e -> e != bearer && e.isAlive() && !e.isSpectator() && !(e instanceof ArmorStand) && !e.isAlliedTo(bearer))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            boolean aimed = e.getBoundingBox().inflate(.3).clip(eye, end).isPresent();
            // Whom they look at first; else whoever is well before them
            double score = to.length() - (aimed ? 100 : 0);
            if ((aimed || to.length() < REACH && to.normalize().dot(look) > .72) && score < least && bearer.hasLineOfSight(e)) {
                least = score;
                foe = e;
            }
        }
        Vec3 at = foe != null ? foe.getBoundingBox().getCenter()
                : level().clip(new ClipContext(eye, eye.add(look.scale(3.4)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, bearer)).getLocation();
        this.entityData.set(DATA_LEG, 1 - this.entityData.get(DATA_LEG));
        this.entityData.set(DATA_AT, at.toVector3f());
        this.entityData.set(DATA_STRUCK, (int) level().getGameTime());
        sound(foe != null ? ModSounds.STEAM_PUNCH.get() : ModSounds.STEAM_COG.get(), .8f, 1.3f);
        if (foe != null) {
            foe.invulnerableTime = 0;
            foe.hurt(bearer instanceof Player p ? damageSources().playerAttack(p) : damageSources().mobAttack(bearer), DAMAGE);
            foe.knockback(.45, bearer.getX() - foe.getX(), bearer.getZ() - foe.getZ());
            if (level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 9, .2, .2, .2, .25);
            }
        }
    }

    /** How {@code e}, that clings, is moved this tick (null: nothing in reach). Worked out where they are moved from. */
    @Nullable
    public static Vec3 carried(LivingEntity e, float ahead, float side, boolean up, boolean down) {
        return Stilts.velocity(e, e.getDeltaMovement(), ahead, side, up, down, HOLDS * e.getScale(), HEIGHT * e.getScale(), SPEED);
    }

    // ---------------------------------------------------------------- each tick

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            LivingEntity bearer = bearer();
            if (bearer != null) {
                SEEN.put(bearer, this);
                aloft = bearer.onGround() ? 0 : aloft + 1;
                ExoGait.Leg l = legs[Mth.clamp(this.entityData.get(DATA_LEG), 0, 1)];
                l.struck = this.entityData.get(DATA_STRUCK);
                l.target = new Vec3(this.entityData.get(DATA_AT));
                ExoGait.walk(bearer, legs, open(), clings(), aloft);
            }
            return;
        }
        LivingEntity bearer = getLivingOwner();
        if (bearer == null || !bearer.isAlive() || bearer.level() != level() || bearer instanceof Player p && (p.isSpectator() || tickCount % 5 == 0 && !ExoskeletonItem.wears(p))) {
            discard();
            return;
        }
        HERE.put(bearer, this);
        moveTo(bearer.getX(), bearer.getY(), bearer.getZ(), 0, 0);
        help(bearer, open());
        if (open()) {
            // Six legs take the fall
            bearer.resetFallDistance();
        }
        if (clings()) {
            if (bearer instanceof ServerPlayer player) {
                player.connection.aboveGroundTickCount = 0;
            } else if (!(bearer instanceof Player)) {
                Vec3 v = carried(bearer, 0, 0, false, false);
                if (v != null) {
                    bearer.setDeltaMovement(v);
                }
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        LivingEntity bearer = level().isClientSide || isRemoved() ? null : getLivingOwner();
        if (bearer != null) {
            help(bearer, false);
        }
        super.remove(reason);
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY() + .8, getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    /** Longer strides, higher leaps, steps taken without a jump. */
    private static void help(LivingEntity e, boolean on) {
        modify(e, Attributes.STEP_HEIGHT, "step", on ? .9 : 0, AttributeModifier.Operation.ADD_VALUE);
        modify(e, Attributes.JUMP_STRENGTH, "leap", on ? .14 : 0, AttributeModifier.Operation.ADD_VALUE);
        modify(e, Attributes.MOVEMENT_SPEED, "stride", on ? .18 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    private static void modify(LivingEntity e, Holder<Attribute> attribute, String name, double amount, AttributeModifier.Operation how) {
        AttributeInstance at = e.getAttribute(attribute);
        if (at != null) {
            var id = ArcanesOublies.id("exo." + name);
            AttributeModifier now = at.getModifier(id);
            if (amount == 0) {
                at.removeModifier(id);
            } else if (now == null || now.amount() != amount) {
                at.addOrUpdateTransientModifier(new AttributeModifier(id, amount, how));
            }
        }
    }
}
