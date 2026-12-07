package com.waylays.arcanes.entity;

import org.joml.Vector3f;

/**
 * Client: a synced vector the server changes every tick (a direction it turns a little each tick), drawn eased: each
 * new value is glided to over a few ticks, as positions are, and drawn between its last two places. Used as it came,
 * it turned in jerks, the values coming unevenly (two in one tick, then none).
 */
public final class EasedVector {
    private static final int STEPS = 3;
    private final Vector3f before = new Vector3f();
    private final Vector3f shown = new Vector3f();
    private final Vector3f goal = new Vector3f();
    private int steps;
    private boolean started;

    /** Client, once a tick: the value the server last sent. */
    public void tick(Vector3f sent) {
        if (!started) {
            started = true;
            before.set(sent);
            shown.set(sent);
            goal.set(sent);
            return;
        }
        before.set(shown);
        if (!sent.equals(goal)) {
            goal.set(sent);
            steps = STEPS;
        }
        if (steps > 0) {
            shown.lerp(goal, 1f / steps);
            steps--;
        }
    }

    /** The value drawn this frame; {@code sent} (as it came) before the first tick. */
    public Vector3f at(float partialTicks, Vector3f sent) {
        return started ? new Vector3f(before).lerp(shown, partialTicks) : sent;
    }
}
