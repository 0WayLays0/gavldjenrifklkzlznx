package com.waylays.arcanes.compat.epicfight;

import com.waylays.arcanes.entity.rings.RingScene;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;

/**
 * What the movesets' animations do besides their blows, on the server. Plain Minecraft and the Rings school: nothing
 * of Epic Fight here, so it can be tested without it.
 */
public final class EfActions {
    /** How far from its line a blink still catches someone (blocks). */
    public static final double BLINK_REACH = 1.0;
    private static final DustColorTransitionOptions CYAN = new DustColorTransitionOptions(new Vector3f(0.2f, 1f, 1f), new Vector3f(1f, 0.15f, 0.9f), 1.3f);
    private static final DustColorTransitionOptions MAGENTA = new DustColorTransitionOptions(new Vector3f(1f, 0.2f, 0.9f), new Vector3f(0.1f, 0.1f, 0.15f), 1.1f);

    private EfActions() {}

    /**
     * The Glitch Blade's blink: the body skips a stretch of space ({@code right} and {@code forward} blocks, the way the
     * attacker faces) and everyone on that stretch is cut by {@code damage} times its attack damage. Epic Fight moves
     * the body by the animation; this hurts what it went through (the stretch both behind and ahead of where the body
     * is now, so it does not matter which side of the move it runs on) and leaves a trail of split colour.
     *
     * @return how many were hurt
     */
    public static int blink(LivingEntity attacker, double right, double forward, float damage) {
        if (!(attacker.level() instanceof ServerLevel level)) {
            return 0;
        }
        float yaw = attacker.getYRot() * Mth.DEG_TO_RAD;
        Vec3 ahead = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        // The attacker's right hand side (facing south, +z, it is west, -x)
        Vec3 side = new Vec3(-ahead.z, 0, ahead.x);
        Vec3 step = ahead.scale(forward).add(side.scale(right));
        Vec3 mid = attacker.position().add(0, attacker.getBbHeight() * .5, 0);
        Vec3 from = mid.subtract(step), to = mid.add(step);
        DamageSource source = attacker instanceof Player p ? attacker.damageSources().playerAttack(p) : attacker.damageSources().mobAttack(attacker);
        float amount = attackDamage(attacker) * damage;
        Set<LivingEntity> hit = new HashSet<>();
        AABB box = new AABB(from, to).inflate(BLINK_REACH + 1);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != attacker && e.isAlive() && !e.isAlliedTo(attacker))) {
            Vec3 c = e.position().add(0, e.getBbHeight() * .5, 0);
            if (distanceToSegment(c, from, to) <= BLINK_REACH + e.getBbWidth() * .5 && e.hurt(source, amount)) {
                hit.add(e);
            }
        }
        double length = from.distanceTo(to);
        for (int i = 0; i <= length * 5; i++) {
            Vec3 p = from.lerp(to, i / Math.max(1.0, length * 5));
            level.sendParticles(i % 2 == 0 ? CYAN : MAGENTA, p.x, p.y + (i % 3 - 1) * .3, p.z, 1, .05, .25, .05, 0);
        }
        level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, .55f, 1.7f);
        return hit.size();
    }

    /** The Ring Chakrams' cast: {@code rings} rings of light thrown ahead (the Rings school's throw), seeking foes. */
    public static void ringCast(LivingEntity thrower, int rings) {
        if (!(thrower.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 look = thrower.getLookAngle();
        float power = attackDamage(thrower) * .8f;
        for (int i = 0; i < rings; i++) {
            float spread = rings == 1 ? 0 : (i - (rings - 1) / 2f) * .35f;
            Vec3 aim = look.yRot(spread);
            Vec3 at = thrower.getEyePosition().add(0, -.4, 0).add(aim.scale(.9));
            RingScene.thrown(level, thrower, null, at, aim, rings == 1 ? 0 : (i == 0 ? -.5f : .5f), 12, true, power);
        }
        level.playSound(null, thrower.getX(), thrower.getY(), thrower.getZ(), SoundEvents.CHAIN_HIT, SoundSource.PLAYERS, 1f, 1.3f);
    }

    /** Its attack damage (1 for a creature that has none). */
    static float attackDamage(LivingEntity e) {
        return e.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE) ? (float) e.getAttributeValue(Attributes.ATTACK_DAMAGE) : 1f;
    }

    static double distanceToSegment(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double len = ab.lengthSqr();
        double t = len < 1.0E-8 ? 0 : Mth.clamp(p.subtract(a).dot(ab) / len, 0, 1);
        return p.distanceTo(a.add(ab.scale(t)));
    }
}
