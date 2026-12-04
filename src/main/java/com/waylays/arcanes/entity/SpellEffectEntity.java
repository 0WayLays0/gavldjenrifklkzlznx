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
    /** Client: the entity it sticks to, by id (-1: none), and how far above that entity's feet. */
    private int anchorId = -1;
    private float anchorRise;
    /** Server: the entity it followed last (-1: none), how far above its feet, and the tick it last did. */
    private int followedId = -1;
    private float followedRise;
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
            SpellAnchors.send(this, -1, 0);
        }
    }

    /**
     * Server, every tick it follows {@code anchor}: puts it on that entity, {@code rise} blocks above its feet, and
     * lets the clients keep it there themselves (a position sent each tick arrives late and unevenly, and the effect
     * shook and trailed behind its bearer).
     */
    protected void follow(Entity anchor, double rise) {
        setPos(anchor.getX(), anchor.getY() + rise, anchor.getZ());
        if (level().isClientSide) {
            return;
        }
        followedTick = tickCount;
        if (anchor.getId() != followedId || Math.abs(rise - followedRise) > .01) {
            followedId = anchor.getId();
            followedRise = (float) rise;
            SpellAnchors.send(this, followedId, followedRise);
        }
    }

    /** Server: the entity it follows (-1: none). */
    public int getFollowedId() {
        return followedId;
    }

    public float getFollowedRise() {
        return followedRise;
    }

    /** Client: it sticks to entity {@code id} (-1: to nothing), {@code rise} blocks above its feet. */
    public void setClientAnchor(int id, float rise) {
        this.anchorId = id;
        this.anchorRise = rise;
    }

    /** Client: puts it back onto the entity it sticks to, where that entity is drawn; false if there is none here. */
    public boolean glueToAnchor() {
        if (anchorId < 0) {
            return false;
        }
        Entity anchor = level().getEntity(anchorId);
        if (anchor == null || anchor.isRemoved()) {
            return false;
        }
        setPos(anchor.getX(), anchor.getY() + anchorRise, anchor.getZ());
        xo = anchor.xo;
        yo = anchor.yo + anchorRise;
        zo = anchor.zo;
        xOld = anchor.xOld;
        yOld = anchor.yOld + anchorRise;
        zOld = anchor.zOld;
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
