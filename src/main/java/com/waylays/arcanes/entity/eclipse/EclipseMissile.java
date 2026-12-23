package com.waylays.arcanes.entity.eclipse;

import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** A missile no longer than a hand, thrown up off the shoulders of an Eclipse Frame: it opens out, then turns on the one it was given and does not let go. */
public class EclipseMissile extends SpellEffectEntity {
    private static final int OPENS = 7, BURNS = 110;
    private static final double SPEED = 1.15, BLAST = 2.3;
    /** Where it goes (its speed), for what draws it. */
    private static final EntityDataAccessor<org.joml.Vector3f> DATA_WAY = SynchedEntityData.defineId(EclipseMissile.class, EntityDataSerializers.VECTOR3);

    @Nullable
    private LivingEntity target;
    private float force = 8;

    public EclipseMissile(EntityType<? extends EclipseMissile> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    static void launch(Level level, LivingEntity bearer, LivingEntity target, Vec3 from, Vec3 way, float force) {
        EclipseMissile m = new EclipseMissile(ModEntities.ECLIPSE_MISSILE.get(), level);
        m.setOwner(bearer);
        m.target = target;
        m.force = force;
        m.moveTo(from.x, from.y, from.z, 0, 0);
        m.setDeltaMovement(way);
        m.entityData.set(DATA_WAY, way.toVector3f());
        level.addFreshEntity(m);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_WAY, new org.joml.Vector3f(0, .5f, 0));
    }

    public Vec3 way() {
        return new Vec3(this.entityData.get(DATA_WAY));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        LivingEntity bearer = getLivingOwner();
        if (bearer == null || tickCount > BURNS) {
            burst(bearer);
            return;
        }
        Vec3 v = getDeltaMovement(), at = position();
        if (target != null && (!target.isAlive() || target.level() != level())) {
            target = null;
        }
        if (tickCount > OPENS && target != null) {
            // Harder and harder on its prey: it cannot circle it for ever
            Vec3 to = target.getBoundingBox().getCenter().subtract(at);
            v = v.lerp(to.normalize().scale(SPEED), Math.min(.6, .14 + (tickCount - OPENS) * .012));
        } else {
            v = v.scale(tickCount > OPENS ? 1 : .92);
        }
        Vec3 next = at.add(v);
        HitResult wall = level().clip(new ClipContext(at, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (wall.getType() != HitResult.Type.MISS) {
            setPos(wall.getLocation());
            burst(bearer);
            return;
        }
        setDeltaMovement(v);
        this.entityData.set(DATA_WAY, v.toVector3f());
        setPos(next);
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(.6), e -> EclipseScene.foe(bearer, e))) {
            if (e.getBoundingBox().inflate(.45).contains(next) || e.getBoundingBox().inflate(.45).clip(at, next).isPresent()) {
                burst(bearer);
                return;
            }
        }
    }

    private void burst(@Nullable LivingEntity bearer) {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(), 14, .2, .2, .2, .5);
            server.playSound(null, getX(), getY(), getZ(), ModSounds.ECLIPSE_BURST.get(), SoundSource.PLAYERS, 1, .9f + random.nextFloat() * .25f);
            if (bearer != null) {
                for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(BLAST), e -> EclipseScene.foe(bearer, e))) {
                    double far = e.getBoundingBox().getCenter().distanceTo(position()) - e.getBbWidth() / 2;
                    if (far < BLAST) {
                        EclipseScene.hurt(this, bearer, e, (float) (force * (1 - .5 * Math.max(0, far) / BLAST)));
                    }
                }
            }
        }
        discard();
    }
}
