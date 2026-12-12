package com.waylays.arcanes.entity.umbrelin;

import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.spells.SpellUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The Umbrelin Fighter: a knight of violet shadow in layered black plate with a long glaive. Slow, armoured, hard to
 * touch (it slips aside from a third of the blows aimed at it). Its moves: a straight thrust of the glaive, a wide sweep
 * all round in front of it, the glaive brought down on the ground (a shock that throws up whoever stands there), a long
 * leap closing in glaive first, and the haft struck on the ground to raise a line of rune spears towards its prey.
 */
public class UmbrelinFighter extends UmbrelinMob {
    public static final List<MoveDef> MOVES = List.of(
            new MoveDef("THRUST", 10, 9, 10, 40, 0, 2.6, 10, Role.MELEE),
            new MoveDef("SWEEP", 12, 12, 12, 80, 0, 2.2, 8, Role.AREA),
            new MoveDef("SLAM", 16, 14, 16, 120, 0, 2.4, 6, Role.AREA),
            new MoveDef("LUNGE", 10, 14, 12, 100, 3, 8, 7, Role.CLOSER),
            new MoveDef("RUNE_SPEARS", 18, 16, 14, 160, 3, 10, 6, Role.RANGED));
    /** Ticks into each blow where it lands. */
    public static final int THRUST_HIT = 2, SWEEP_HIT = 4, SLAM_HIT = 4, LUNGE_HIT = 6, SPEARS_FROM = 4, SPEARS = 5;

    // The line the rune spears rise along
    private Vec3 spearFrom = Vec3.ZERO, spearDir = Vec3.ZERO;

    public UmbrelinFighter(EntityType<? extends UmbrelinFighter> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 70)
                .add(Attributes.ARMOR, 12)
                .add(Attributes.ARMOR_TOUGHNESS, 4)
                .add(Attributes.MOVEMENT_SPEED, .2)
                .add(Attributes.ATTACK_DAMAGE, 7)
                .add(Attributes.ATTACK_KNOCKBACK, .5)
                .add(Attributes.KNOCKBACK_RESISTANCE, .6)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected List<MoveDef> baseMoves() {
        return MOVES;
    }

    @Override
    protected double baseDodge() {
        return .35;
    }

    @Override
    public double preferredGap() {
        return 1.8;
    }

    @Override
    protected boolean canStart(MoveDef move, LivingEntity target) {
        return !move.id().equals("LUNGE") || onGround();
    }

    @Override
    protected boolean turnsDuringBlow(MoveDef move) {
        return !move.id().equals("SWEEP") && !move.id().equals("RUNE_SPEARS");
    }

    @Override
    protected void onExecuteStart(MoveDef move, LivingEntity target) {
        switch (move.id()) {
            case "THRUST" -> step(.25);
            case "LUNGE" -> {
                Vec3 d = target.position().subtract(position()).multiply(1, 0, 1);
                double reach = Math.max(0, d.length() - 1.6);
                Vec3 dir = d.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, getYRot()) : d.normalize();
                double speed = Math.min(1.25, .25 + reach * .16);
                setDeltaMovement(dir.x * speed, .34, dir.z * speed);
                hasImpulse = true;
                playSound(ModSounds.UMBRELIN_ROAR.get(), 1, 1.1f);
            }
            case "RUNE_SPEARS" -> {
                spearFrom = position();
                Vec3 d = target.position().subtract(position()).multiply(1, 0, 1);
                spearDir = d.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, getYRot()) : d.normalize();
            }
            default -> {}
        }
    }

    private void step(double speed) {
        Vec3 look = Vec3.directionFromRotation(0, getYRot());
        setDeltaMovement(getDeltaMovement().add(look.x * speed, 0, look.z * speed));
        hasImpulse = true;
    }

    @Override
    protected void onExecuteTick(MoveDef move, int tick, LivingEntity target, boolean targetThere) {
        switch (move.id()) {
            case "THRUST" -> {
                if (tick == THRUST_HIT) {
                    for (LivingEntity e : inArc(3.0, 30)) {
                        strike(e, damage(1f), .5);
                    }
                    playSound(SoundEvents.PLAYER_ATTACK_STRONG, 1, .7f);
                }
            }
            case "SWEEP" -> {
                if (tick == SWEEP_HIT) {
                    for (LivingEntity e : inArc(3.3, 100)) {
                        strike(e, damage(.9f), .7);
                    }
                    Vec3 look = Vec3.directionFromRotation(0, getYRot());
                    SpellUtil.particles(level(), ParticleTypes.SWEEP_ATTACK, getX() + look.x * 2, getY() + 1.1, getZ() + look.z * 2, 3, .8, .1, .8, 0);
                    playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.1f, .7f);
                }
            }
            case "SLAM" -> {
                if (tick == SLAM_HIT) {
                    Vec3 look = Vec3.directionFromRotation(0, getYRot());
                    Vec3 at = position().add(look.scale(2.2));
                    for (LivingEntity e : SpellUtil.enemiesAround(level(), at.add(0, .5, 0), 2.6, this, x -> true)) {
                        if (strike(e, damage(1.5f), .3)) {
                            e.setDeltaMovement(e.getDeltaMovement().add(0, .35, 0));
                        }
                    }
                    ring(at, 1.2, 14);
                    ring(at, 2.2, 22);
                    SpellUtil.particles(level(), ParticleTypes.CLOUD, at.x, at.y + .1, at.z, 10, .8, .05, .8, .02);
                    playSound(SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, .9f, .6f);
                }
            }
            case "LUNGE" -> {
                fallDistance = 0;
                if (tick == LUNGE_HIT) {
                    for (LivingEntity e : inArc(2.4, 70)) {
                        strike(e, damage(1.3f), .6);
                    }
                    setDeltaMovement(getDeltaMovement().multiply(.2, 1, .2));
                    playSound(SoundEvents.PLAYER_ATTACK_STRONG, 1, .8f);
                }
            }
            case "RUNE_SPEARS" -> {
                if (tick == SPEARS_FROM) {
                    playSound(SoundEvents.EVOKER_CAST_SPELL, 1, .7f);
                    ring(position(), .8, 10);
                }
                int k = (tick - SPEARS_FROM) / 2;
                if (tick >= SPEARS_FROM && (tick - SPEARS_FROM) % 2 == 0 && k < SPEARS) {
                    Vec3 at = spearFrom.add(spearDir.scale(1.8 + k * 1.8));
                    for (LivingEntity e : SpellUtil.enemiesAround(level(), at.add(0, .8, 0), 1.3, this, x -> true)) {
                        if (strike(e, damage(1.1f), 0)) {
                            e.setDeltaMovement(e.getDeltaMovement().add(0, .45, 0));
                            e.hurtMarked = true;
                        }
                    }
                    for (int i = 0; i < 6; i++) {
                        SpellUtil.particles(level(), SHADOW, at.x, at.y + i * .35, at.z, 2, .08, .1, .08, 0);
                    }
                    SpellUtil.particles(level(), ParticleTypes.ENCHANT, at.x, at.y + 1, at.z, 8, .3, .6, .3, .2);
                    playSound(SoundEvents.EVOKER_FANGS_ATTACK, .8f, .7f);
                }
            }
            default -> {}
        }
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * .95f;
    }
}
