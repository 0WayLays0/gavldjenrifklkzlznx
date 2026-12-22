package com.waylays.arcanes.entity.terra;

import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.spells.SpellUtil;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * What one runs into in the Crystal Cathedral: the solid heart of one of its crystals (drawn by the cathedral's own scene,
 * not by this). No one walks through it, arrows and spells stop on it, nothing hurts it; it is gone with the cathedral.
 */
public class CrystalPillar extends SpellEffectEntity {
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(CrystalPillar.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_WIDE = SynchedEntityData.defineId(CrystalPillar.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_TALL = SynchedEntityData.defineId(CrystalPillar.class, EntityDataSerializers.FLOAT);

    public CrystalPillar(EntityType<? extends CrystalPillar> type, Level level) {
        super(type, level);
    }

    public static CrystalPillar raise(Level level, LivingEntity caster, Vec3 at, float wide, float tall, int life) {
        CrystalPillar p = new CrystalPillar(ModEntities.CRYSTAL_PILLAR.get(), level);
        p.setOwner(caster);
        p.entityData.set(DATA_LIFE, life);
        p.entityData.set(DATA_WIDE, wide);
        p.entityData.set(DATA_TALL, tall);
        p.moveTo(at.x, at.y, at.z, 0, 0);
        p.refreshDimensions();
        level.addFreshEntity(p);
        return p;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_LIFE, 100);
        builder.define(DATA_WIDE, 1.2f);
        builder.define(DATA_TALL, 4f);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_WIDE.equals(key) || DATA_TALL.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.fixed(this.entityData.get(DATA_WIDE), this.entityData.get(DATA_TALL));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount >= this.entityData.get(DATA_LIFE)) {
            discard();
        }
    }

    @Override
    public boolean canBeCollidedWith() {
        return !isRemoved();
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && !isRemoved()) {
            Vec3 at = source.getSourcePosition() != null ? source.getSourcePosition() : position().add(0, 1.2, 0);
            SpellUtil.particles(level(), new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.AMETHYST_SHARD)), at.x, at.y, at.z, 6, .2, .2, .2, .08);
            level().playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 1.2f, .7f);
        }
        return false;
    }
}
