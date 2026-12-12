package com.waylays.arcanes.entity.goblin;

import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * How a goblin fights: a skirmisher. It never stands still in front of its prey. When a blow of the dagger is ready it
 * sprints in; when only its knives are, it keeps its distance and throws; when nothing is ready it backs off and circles,
 * out of reach, until something is. It picks among the moves that fit the gap to its prey (and a clear line for the
 * knives), some more likely than others: a quick strike or stabs up close, a leap away when pressed (more so when
 * wounded), a dart behind its prey, a fan of knives at mid range, a pinning knife at a prey that runs, a knife thrown
 * from afar. A short pause follows each move so it does not chain them all at once. The move itself is run by the goblin
 * (Goblin.customServerAiStep); this only chooses and moves.
 */
class GoblinFightGoal extends Goal {
    private final Goblin goblin;
    private int pause;
    private int strafeTicks;
    private float strafeSide = 1;
    private int repath;

    GoblinFightGoal(Goblin goblin) {
        this.goblin = goblin;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = goblin.getTarget();
        return target != null && target.isAlive();
    }

    @Override
    public boolean canContinueToUse() {
        return canUse() || goblin.getMove() != Goblin.Move.NONE;
    }

    @Override
    public void start() {
        pause = 10 + goblin.getRandom().nextInt(10);
        repath = 0;
    }

    @Override
    public void stop() {
        goblin.setRunning(false);
        goblin.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = goblin.getTarget();
        if (goblin.getMove() != Goblin.Move.NONE || target == null) {
            // A move is under way: the goblin runs it, rooted to the spot
            goblin.setRunning(false);
            if (goblin.getMove() == Goblin.Move.NONE) {
                pause = Math.max(pause, 6);
            }
            return;
        }
        goblin.getLookControl().setLookAt(target, 30, 30);
        double gap = goblin.gap(target);
        boolean sight = goblin.getSensing().hasLineOfSight(target);
        if (pause > 0) {
            pause--;
        } else {
            Goblin.Move move = choose(target, gap, sight);
            if (move != Goblin.Move.NONE && goblin.startMove(move, target)) {
                pause = 8 + goblin.getRandom().nextInt(14);
                return;
            }
        }
        move(target, gap, sight);
    }

    private boolean ready(Goblin.Move move, double gap) {
        Goblin.Spec spec = Goblin.spec(move);
        return goblin.cooldown(move) == 0 && gap >= spec.near() && gap <= spec.far();
    }

    /** One of the moves that fit, by weight; none when nothing fits. */
    private Goblin.Move choose(LivingEntity target, double gap, boolean sight) {
        RandomSource random = goblin.getRandom();
        float hurt = 1 - goblin.getHealth() / goblin.getMaxHealth();
        int[] weight = new int[Goblin.Move.values().length];
        if (ready(Goblin.Move.EVADE, gap) && goblin.onGround()) {
            // Pressed: more likely to leap away the more it is wounded
            weight[Goblin.Move.EVADE.ordinal()] = hurt > .5f ? 6 : random.nextFloat() < .3f ? 2 : 0;
        }
        if (ready(Goblin.Move.STRIKE, gap)) {
            weight[Goblin.Move.STRIKE.ordinal()] = 3;
        }
        if (ready(Goblin.Move.STABS, gap)) {
            weight[Goblin.Move.STABS.ordinal()] = 5;
        }
        if (sight) {
            if (ready(Goblin.Move.FLANK, gap)) {
                weight[Goblin.Move.FLANK.ordinal()] = 3;
            }
            if (ready(Goblin.Move.FAN, gap)) {
                weight[Goblin.Move.FAN.ordinal()] = 3;
            }
            if (ready(Goblin.Move.PIN, gap)) {
                // A prey on the run is what the pin is for
                boolean running = target.getDeltaMovement().horizontalDistanceSqr() > .01 || target.isSprinting();
                weight[Goblin.Move.PIN.ordinal()] = running ? 5 : 1;
            }
            if (ready(Goblin.Move.THROW, gap)) {
                weight[Goblin.Move.THROW.ordinal()] = 4;
            }
        }
        int total = 0;
        for (int w : weight) {
            total += w;
        }
        if (total == 0) {
            return Goblin.Move.NONE;
        }
        int pick = random.nextInt(total);
        for (Goblin.Move move : Goblin.Move.values()) {
            pick -= weight[move.ordinal()];
            if (pick < 0) {
                return move;
            }
        }
        return Goblin.Move.NONE;
    }

    /** Between moves: in for the dagger, to throwing range for the knives, away and around while it waits. */
    private void move(LivingEntity target, double gap, boolean sight) {
        boolean dagger = goblin.cooldown(Goblin.Move.STRIKE) == 0 || goblin.cooldown(Goblin.Move.STABS) == 0;
        boolean knives = goblin.cooldown(Goblin.Move.THROW) == 0 || goblin.cooldown(Goblin.Move.FAN) == 0 || goblin.cooldown(Goblin.Move.PIN) == 0;
        if (--repath > 0 && goblin.getNavigation().isInProgress()) {
            return;
        }
        repath = 5;
        if (dagger && (!knives || gap < 5)) {
            // Rushes in, sprinting
            goblin.setRunning(gap > 1.5);
            goblin.getNavigation().moveTo(target, gap > 1.5 ? 1.35 : 1.0);
            return;
        }
        goblin.setRunning(false);
        if (knives && (gap > 9 || !sight)) {
            goblin.getNavigation().moveTo(target, 1.0);
            return;
        }
        if (gap < 4) {
            // Too close with nothing ready: backs off
            Vec3 away = goblin.position().subtract(target.position()).multiply(1, 0, 1);
            away = away.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : away.normalize();
            Vec3 to = goblin.position().add(away.scale(5));
            goblin.getNavigation().moveTo(to.x, to.y, to.z, 1.15);
            return;
        }
        // Circles its prey while it waits, now one way, now the other
        goblin.getNavigation().stop();
        if (--strafeTicks <= 0) {
            strafeTicks = 30 + goblin.getRandom().nextInt(40);
            strafeSide = goblin.getRandom().nextBoolean() ? 1 : -1;
        }
        goblin.getMoveControl().strafe(gap > 7 ? .4f : 0, .6f * strafeSide);
        repath = 1;
    }
}
