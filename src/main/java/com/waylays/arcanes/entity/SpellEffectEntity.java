package com.waylays.arcanes.entity;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.entity.mobs.AntiMagicSusceptible;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import com.waylays.arcanes.network.SpellAnchors;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.UUID;
import javax.annotation.Nullable;

/**
 * Base of the addon's non-living spell entities (zones, visuals, timed effects): no physics, nothing can hit or push
 * them, anti-magic wipes them out, and they are not saved with the world unless a subclass says so. The owner is
 * kept by UUID so it may be offline; {@link #getOwner()} only works on the server.
 */
public abstract class SpellEffectEntity extends Entity implements AntiMagicSusceptible {
    @Nullable
    protected UUID ownerUUID;
    protected float damage;

    protected SpellEffectEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
        noPhysics = true;
    }

    protected void setOwner(@Nullable Entity owner) {
        this.ownerUUID = owner == null ? null : owner.getUUID();
    }

    @Nullable
    public UUID getOwnerUUID() {
        return ownerUUID;
    }

    /** Server side: the caster if it is still around. Always null on the client. */
    @Nullable
    public Entity getOwner() {
        return ownerUUID != null && level() instanceof ServerLevel serverLevel ? serverLevel.getEntity(ownerUUID) : null;
    }

    @Nullable
    public LivingEntity getLivingOwner() {
        return getOwner() instanceof LivingEntity living ? living : null;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    // ---------------------------------------------------------------- motion seen by the clients

    /** Further than this, a position from the server is jumped to at once instead of glided to. */
    private static final double SNAP_DISTANCE = 8;

    /** Client: where the server last put it, and the ticks left to glide there. */
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ;
    private float lerpYRot, lerpXRot;
    /**
     * Client: the entity it sticks to, by id (-1: none), and where on it: {@code rise} blocks plus {@code share} of its
     * height above its feet, {@code back} blocks behind it and {@code left} blocks to its left, as it faces.
     */
    private int anchorId = -1;
    private float anchorRise, anchorShare, anchorBack, anchorLeft;
    /** Server: the entity it followed last (-1: none), where on it (as above), and the tick it last did. */
    private int followedId = -1;
    private float followedRise, followedShare, followedBack, followedLeft;
    private int followedTick = -1;

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (!glueToAnchor()) {
                stepLerp();
            }
        } else if (followedId >= 0 && tickCount - followedTick > 1) {
            // A tick went by without following: it lets go
            followedId = -1;
            SpellAnchors.send(this);
        }
    }

    /**
     * Server, every tick it follows {@code anchor}: puts it on that entity, {@code rise} blocks above its feet, and
     * lets the clients keep it there themselves (a position sent each tick arrives late and unevenly, and the effect
     * shook and trailed behind its bearer).
     */
    protected void follow(Entity anchor, double rise) {
        follow(anchor, rise, 0, 0, 0);
    }

    /**
     * Server, every tick it follows {@code anchor}: as {@link #follow(Entity, double)}, {@code rise} blocks plus
     * {@code share} of the entity's height above its feet, {@code back} blocks behind it and {@code left} blocks to its
     * left, as it faces (at its shoulder, say), so that it turns with it.
     */
    protected void follow(Entity anchor, double rise, float share, float back, float left) {
        double up = rise + share * (double) anchor.getBbHeight();
        float yaw = anchor.getYRot() * Mth.DEG_TO_RAD;
        setPos(anchor.getX() + aside(yaw, back, left, true), anchor.getY() + up, anchor.getZ() + aside(yaw, back, left, false));
        if (level().isClientSide) {
            return;
        }
        followedTick = tickCount;
        if (anchor.getId() != followedId || Math.abs(rise - followedRise) > .01 || share != followedShare || back != followedBack || left != followedLeft) {
            followedId = anchor.getId();
            followedRise = (float) rise;
            followedShare = share;
            followedBack = back;
            followedLeft = left;
            SpellAnchors.send(this);
        }
    }

    /** How far along x ({@code x}) or z, {@code back} blocks behind and {@code left} blocks to the left of one facing {@code yaw} (radians). */
    private static double aside(float yaw, float back, float left, boolean x) {
        if (back == 0 && left == 0) {
            return 0;
        }
        float sin = Mth.sin(yaw);
        float cos = Mth.cos(yaw);
        return x ? (double) sin * back + (double) cos * left : -(double) cos * back + (double) sin * left;
    }

    /** Server: the entity it follows (-1: none). */
    public int getFollowedId() {
        return followedId;
    }

    /** Server: what the clients are told it sticks to. */
    public SpellAnchors.Anchor anchorPacket() {
        return new SpellAnchors.Anchor(getId(), followedId, followedRise, followedShare, followedBack, followedLeft);
    }

    /** Client: it sticks to the entity the server says (-1: to nothing), where on it as {@link #follow(Entity, double, float, float, float)}. */
    public void setClientAnchor(SpellAnchors.Anchor anchor) {
        this.anchorId = anchor.anchorId();
        this.anchorRise = anchor.rise();
        this.anchorShare = anchor.share();
        this.anchorBack = anchor.back();
        this.anchorLeft = anchor.left();
    }

    /** Client: the entity it sticks to, if it sticks to one seen here. */
    @Nullable
    public Entity getClientAnchor() {
        if (anchorId < 0) {
            return null;
        }
        Entity anchor = level().getEntity(anchorId);
        return anchor == null || anchor.isRemoved() ? null : anchor;
    }

    /**
     * Client: which way the entity it sticks to looks, flat, as drawn this frame, for an effect the server turns that
     * way every tick (sent twenty times a second, it turned in jerks); {@code otherwise} if it sticks to none here.
     */
    public Vector3f anchorFacing(float partialTicks, Vector3f otherwise) {
        Entity anchor = getClientAnchor();
        if (anchor != null) {
            Vec3 look = anchor.getViewVector(partialTicks);
            if (look.x * look.x + look.z * look.z > 1.0E-4) {
                return new Vector3f((float) look.x, 0, (float) look.z).normalize();
            }
        }
        return otherwise;
    }

    /**
     * Client: puts it back onto the entity it sticks to, where that entity is drawn (its last place too, so that it is
     * drawn moving and turning with it between ticks); false if there is none here.
     */
    public boolean glueToAnchor() {
        Entity anchor = getClientAnchor();
        if (anchor == null) {
            return false;
        }
        double up = anchorRise + anchorShare * (double) anchor.getBbHeight();
        float yaw = anchor.getYRot() * Mth.DEG_TO_RAD;
        float yawO = anchor.yRotO * Mth.DEG_TO_RAD;
        setPos(anchor.getX() + aside(yaw, anchorBack, anchorLeft, true), anchor.getY() + up, anchor.getZ() + aside(yaw, anchorBack, anchorLeft, false));
        double ox = aside(yawO, anchorBack, anchorLeft, true);
        double oz = aside(yawO, anchorBack, anchorLeft, false);
        xo = anchor.xo + ox;
        yo = anchor.yo + up;
        zo = anchor.zo + oz;
        xOld = anchor.xOld + ox;
        yOld = anchor.yOld + up;
        zOld = anchor.zOld + oz;
        lerpSteps = 0;
        return true;
    }

    /**
     * Client: a position from the server is glided to over a few ticks, as vanilla does for mobs, instead of jumped
     * to: on a server the positions come unevenly, and jumping to each made moving effects stutter.
     */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        if (steps <= 0 || distanceToSqr(x, y, z) > SNAP_DISTANCE * SNAP_DISTANCE) {
            lerpSteps = 0;
            setPos(x, y, z);
            setRot(yRot, xRot);
            return;
        }
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYRot = yRot;
        lerpXRot = xRot;
        lerpSteps = steps;
    }

    private void stepLerp() {
        if (lerpSteps <= 0) {
            return;
        }
        double f = 1.0 / lerpSteps;
        setPos(getX() + (lerpX - getX()) * f, getY() + (lerpY - getY()) * f, getZ() + (lerpZ - getZ()) * f);
        setYRot(getYRot() + Mth.wrapDegrees(lerpYRot - getYRot()) * (float) f);
        setXRot(getXRot() + (lerpXRot - getXRot()) * (float) f);
        lerpSteps--;
    }

    @Override
    public double lerpTargetX() {
        return lerpSteps > 0 ? lerpX : getX();
    }

    @Override
    public double lerpTargetY() {
        return lerpSteps > 0 ? lerpY : getY();
    }

    @Override
    public double lerpTargetZ() {
        return lerpSteps > 0 ? lerpZ : getZ();
    }

    @Override
    public float lerpTargetYRot() {
        return lerpSteps > 0 ? lerpYRot : getYRot();
    }

    @Override
    public float lerpTargetXRot() {
        return lerpSteps > 0 ? lerpXRot : getXRot();
    }

    @Override
    public void onAntiMagic(MagicData playerMagicData) {
        discard();
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Age", tickCount);
        tag.putFloat("Damage", damage);
        if (ownerUUID != null) {
            tag.putUUID("Owner", ownerUUID);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        tickCount = tag.getInt("Age");
        damage = tag.getFloat("Damage");
        if (tag.hasUUID("Owner")) {
            ownerUUID = tag.getUUID("Owner");
        }
    }
}
