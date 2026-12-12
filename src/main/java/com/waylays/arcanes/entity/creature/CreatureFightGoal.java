package com.waylays.arcanes.entity.creature;

import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * How one of the addon's creatures fights with its own moves (not as a plain mob): between moves it comes in to the
 * gap it likes and circles there on guard; when something is ready it picks what fits the moment.
 *
 * <ul>
 * <li>Spells first, by what they are for: to heal or shield itself when it is badly hurt, to defend itself when it has
 * just been struck or is pressed, to attack when its prey is in the spell's range and in sight, to move when its prey
 * is far off (or to get away when pressed and hurt). A spell is only picked when its own cooldown has run out.</li>
 * <li>Else a move: blows in reach, sweeps (more when several are close), throws and casts at range in sight,
 * leaps and dashes to close the gap, escapes when pressed (more when hurt), wards when hurt.</li>
 * </ul>
 * A short pause follows each, so it does not chain everything at once. The move or spell itself is run by the creature.
 */
public class CreatureFightGoal extends Goal {
    protected final CreatureMob mob;
    private int pause;
    private int strafeTicks;
    private float strafeSide = 1;
    private int repath;

    public CreatureFightGoal(CreatureMob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = mob.getTarget();
        return !mob.plain() && target != null && target.isAlive();
    }

    @Override
    public boolean canContinueToUse() {
        return canUse() || mob.busy();
    }

    @Override
    public void start() {
        pause = 8 + mob.getRandom().nextInt(10);
    }

    @Override
    public void stop() {
        mob.setRunning(false);
        mob.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = mob.getTarget();
        if (mob.busy() || target == null) {
            mob.setRunning(false);
            if (!mob.busy()) {
                pause = Math.max(pause, 5);
            }
            return;
        }
        mob.getLookControl().setLookAt(target, 30, 30);
        double gap = mob.gap(target);
        boolean sight = mob.getSensing().hasLineOfSight(target);
        if (pause > 0) {
            pause--;
        } else if (spell(target, gap, sight) || move(target, gap, sight)) {
            pause = 8 + mob.getRandom().nextInt(12);
            return;
        }
        walk(target, gap);
    }

    private float hurt() {
        return 1 - mob.getHealth() / mob.getMaxHealth();
    }

    private boolean struck() {
        return mob.getLastHurtByMob() != null && mob.tickCount - mob.getLastHurtByMobTimestamp() < 40;
    }

    // ---------------------------------------------------------------- spells

    private boolean spell(LivingEntity target, double gap, boolean sight) {
        List<CreatureProfile.SpellEntry> spells = mob.profile().spells;
        if (spells.isEmpty()) {
            return false;
        }
        RandomSource random = mob.getRandom();
        List<CreatureProfile.SpellEntry> best = new ArrayList<>();
        int rank = 0;
        for (CreatureProfile.SpellEntry e : spells) {
            if (mob.spellCooldown(e.id()) > 0) {
                continue;
            }
            int r = switch (e.role()) {
                case SUPPORT -> hurt() > .45f ? 4 : 0;
                case DEFENSE -> struck() || gap < 1.5 ? 3 : 0;
                case ATTACK -> sight && gap >= e.min() && gap <= e.max() ? 2 : 0;
                case MOVEMENT -> sight && (gap > e.max() || gap < 2 && hurt() > .5f) ? 1 : 0;
            };
            if (r > rank) {
                rank = r;
                best.clear();
            }
            if (r > 0 && r == rank) {
                best.add(e);
            }
        }
        // Not every chance: its own moves have their turn too
        if (best.isEmpty() || rank == 2 && random.nextFloat() < .45f) {
            return false;
        }
        CreatureProfile.SpellEntry e = best.get(random.nextInt(best.size()));
        boolean self = e.role() == CreatureProfile.Role.SUPPORT || e.role() == CreatureProfile.Role.DEFENSE;
        return mob.startCast(e, self ? mob : target);
    }

    // ---------------------------------------------------------------- moves

    private boolean move(LivingEntity target, double gap, boolean sight) {
        RandomSource random = mob.getRandom();
        int around = mob.level().getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(3),
                e -> e != mob && e.isAlive() && !com.waylays.arcanes.spells.SpellUtil.isAlly(mob, e)).size();
        List<CreatureMob.MoveDef> fits = new ArrayList<>();
        List<Integer> weights = new ArrayList<>();
        int total = 0;
        for (CreatureMob.MoveDef m : mob.moves()) {
            if (!mob.enabled(m) || mob.cooldown(m.id()) > 0 || gap < mob.near(m) || gap > mob.far(m)) {
                continue;
            }
            int w = mob.weight(m);
            switch (m.role()) {
                case AREA -> w = around > 1 ? w * 2 : w;
                case RANGED, CLOSER -> w = sight ? w : 0;
                case ESCAPE -> w = hurt() > .5f ? w * 2 : random.nextFloat() < .3f ? Math.max(1, w / 2) : 0;
                case SUPPORT -> w = hurt() > .3f || struck() ? w : 0;
                default -> {}
            }
            if (w > 0) {
                fits.add(m);
                weights.add(w);
                total += w;
            }
        }
        if (total == 0) {
            return false;
        }
        int pick = random.nextInt(total);
        for (int i = 0; i < fits.size(); i++) {
            pick -= weights.get(i);
            if (pick < 0) {
                return mob.startMove(fits.get(i).id(), target);
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- between moves

    /** In to the gap it likes when a blow is ready (or its prey is far), else round its prey on guard. */
    private void walk(LivingEntity target, double gap) {
        boolean blowReady = false;
        for (CreatureMob.MoveDef m : mob.moves()) {
            if (mob.enabled(m) && mob.cooldown(m.id()) == 0 && (m.role() == CreatureMob.Role.MELEE || m.role() == CreatureMob.Role.AREA)) {
                blowReady = true;
                break;
            }
        }
        if (--repath > 0 && mob.getNavigation().isInProgress()) {
            return;
        }
        repath = 5;
        double want = mob.preferredGap();
        if (blowReady && gap > want || gap > want + 4) {
            mob.setRunning(gap > want + 2);
            mob.getNavigation().moveTo(target, gap > want + 2 ? 1.3 : 1.0);
            return;
        }
        mob.setRunning(false);
        mob.getNavigation().stop();
        if (gap < want - 1.5) {
            Vec3 away = mob.position().subtract(target.position()).multiply(1, 0, 1);
            away = away.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : away.normalize();
            Vec3 to = mob.position().add(away.scale(3));
            mob.getNavigation().moveTo(to.x, to.y, to.z, 1.0);
            return;
        }
        if (--strafeTicks <= 0) {
            strafeTicks = 25 + mob.getRandom().nextInt(35);
            strafeSide = mob.getRandom().nextBoolean() ? 1 : -1;
        }
        mob.getMoveControl().strafe(gap > want + 1 ? .3f : 0, .55f * strafeSide);
        repath = 1;
    }
}
