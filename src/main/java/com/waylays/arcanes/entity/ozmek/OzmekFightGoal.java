package com.waylays.arcanes.entity.ozmek;

import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/**
 * How Ozmek fights: always coming at its prey, light on its feet. From afar it dashes in or comes flying over in a
 * somersault; up close it jabs, throws a flurry, winds up a haymaker or spins a kick round it (more likely when it is
 * hemmed in); pressed and hurt, it back-flips out of reach. Between moves it circles its prey on guard. A short pause
 * follows each move. The move itself is run by Ozmek (Ozmek.customServerAiStep); this only chooses and moves.
 */
class OzmekFightGoal extends Goal {
    private final Ozmek ozmek;
    private int pause;
    private int strafeTicks;
    private float strafeSide = 1;
    private int repath;

    OzmekFightGoal(Ozmek ozmek) {
        this.ozmek = ozmek;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = ozmek.getTarget();
        return target != null && target.isAlive();
    }

    @Override
    public boolean canContinueToUse() {
        return canUse() || ozmek.getMove() != Ozmek.Move.NONE;
    }

    @Override
    public void start() {
        pause = 8 + ozmek.getRandom().nextInt(8);
    }

    @Override
    public void stop() {
        ozmek.setRunning(false);
        ozmek.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = ozmek.getTarget();
        if (ozmek.getMove() != Ozmek.Move.NONE || target == null) {
            ozmek.setRunning(false);
            if (ozmek.getMove() == Ozmek.Move.NONE) {
                pause = Math.max(pause, 4);
            }
            return;
        }
        ozmek.getLookControl().setLookAt(target, 30, 30);
        double gap = ozmek.gap(target);
        boolean sight = ozmek.getSensing().hasLineOfSight(target);
        if (pause > 0) {
            pause--;
        } else {
            Ozmek.Move move = choose(target, gap, sight);
            if (move != Ozmek.Move.NONE && ozmek.startMove(move, target)) {
                pause = 6 + ozmek.getRandom().nextInt(10);
                return;
            }
        }
        move(target, gap);
    }

    private boolean ready(Ozmek.Move move, double gap) {
        Ozmek.Spec spec = Ozmek.spec(move);
        return ozmek.cooldown(move) == 0 && gap >= spec.near() && gap <= spec.far();
    }

    private Ozmek.Move choose(LivingEntity target, double gap, boolean sight) {
        RandomSource random = ozmek.getRandom();
        float hurt = 1 - ozmek.getHealth() / ozmek.getMaxHealth();
        int around = ozmek.level().getEntitiesOfClass(LivingEntity.class, ozmek.getBoundingBox().inflate(Ozmek.SPIN_REACH),
                e -> e != ozmek && e.isAlive() && e instanceof net.minecraft.world.entity.player.Player).size();
        int[] weight = new int[Ozmek.Move.values().length];
        if (ready(Ozmek.Move.BACKFLIP, gap) && ozmek.onGround()) {
            weight[Ozmek.Move.BACKFLIP.ordinal()] = hurt > .55f ? 5 : random.nextFloat() < .2f ? 1 : 0;
        }
        if (ready(Ozmek.Move.JAB, gap)) {
            weight[Ozmek.Move.JAB.ordinal()] = 4;
        }
        if (ready(Ozmek.Move.FLURRY, gap)) {
            weight[Ozmek.Move.FLURRY.ordinal()] = 4;
        }
        if (ready(Ozmek.Move.HEAVY, gap)) {
            weight[Ozmek.Move.HEAVY.ordinal()] = 3;
        }
        if (ready(Ozmek.Move.SPIN, gap)) {
            weight[Ozmek.Move.SPIN.ordinal()] = around > 1 ? 7 : 3;
        }
        if (sight && ready(Ozmek.Move.FLIP, gap) && ozmek.onGround()) {
            weight[Ozmek.Move.FLIP.ordinal()] = 4;
        }
        if (sight && ready(Ozmek.Move.DASH, gap)) {
            weight[Ozmek.Move.DASH.ordinal()] = 3;
        }
        int total = 0;
        for (int w : weight) {
            total += w;
        }
        if (total == 0) {
            return Ozmek.Move.NONE;
        }
        int pick = random.nextInt(total);
        for (Ozmek.Move move : Ozmek.Move.values()) {
            pick -= weight[move.ordinal()];
            if (pick < 0) {
                return move;
            }
        }
        return Ozmek.Move.NONE;
    }

    /** Between moves: straight in when its fists are ready, otherwise circling on guard just out of reach. */
    private void move(LivingEntity target, double gap) {
        boolean fists = ozmek.cooldown(Ozmek.Move.JAB) == 0 || ozmek.cooldown(Ozmek.Move.FLURRY) == 0
                || ozmek.cooldown(Ozmek.Move.HEAVY) == 0 || ozmek.cooldown(Ozmek.Move.SPIN) == 0;
        if (--repath > 0 && ozmek.getNavigation().isInProgress()) {
            return;
        }
        repath = 5;
        if (fists || gap > 6) {
            ozmek.setRunning(gap > 2);
            ozmek.getNavigation().moveTo(target, gap > 2 ? 1.3 : 1.0);
            return;
        }
        ozmek.setRunning(false);
        ozmek.getNavigation().stop();
        if (--strafeTicks <= 0) {
            strafeTicks = 20 + ozmek.getRandom().nextInt(30);
            strafeSide = ozmek.getRandom().nextBoolean() ? 1 : -1;
        }
        ozmek.getMoveControl().strafe(gap > 3.5 ? .3f : gap < 2 ? -.3f : 0, .7f * strafeSide);
        repath = 1;
    }
}
