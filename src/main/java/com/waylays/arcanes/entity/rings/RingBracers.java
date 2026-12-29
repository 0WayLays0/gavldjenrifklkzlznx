package com.waylays.arcanes.entity.rings;

import java.util.HashMap;
import java.util.Map;

/**
 * When each body was last seen at work with its rings, on the client (a spell of the Rings it cast still going): its
 * forearms then wear the eight rings, drawn by {@code RingBracersLayer}, for a while after. Plain data, safe to touch
 * from common code on the client's side.
 */
public final class RingBracers {
    /** How long the rings stay on the forearms after the last spell, in ticks. */
    public static final int LINGER = 100;
    private static final Map<Integer, Long> LAST = new HashMap<>();

    /** How many rings the spells of each body have taken from its forearms, and at which game time that was counted. */
    private static final Map<Integer, long[]> TAKEN = new HashMap<>();

    private RingBracers() {}

    /** A spell of {@code entityId}'s has {@code rings} of its rings, this game time (several spells at once add up). */
    public static void taken(int entityId, long gameTime, int rings) {
        long[] had = TAKEN.computeIfAbsent(entityId, k -> new long[3]);
        if (had[0] != gameTime) {
            // {when, how many so far this time, how many the time before}: a count still being made is not shown low
            had[2] = had[0] == gameTime - 1 ? had[1] : 0;
            had[0] = gameTime;
            had[1] = 0;
        }
        had[1] += rings;
        if (TAKEN.size() > 256) {
            TAKEN.entrySet().removeIf(e -> gameTime - e.getValue()[0] > LINGER);
        }
    }

    /** How many rings are missing from one forearm (0 the right, 1 the left), of its four: taken in turn, right first. */
    public static int gone(int entityId, long gameTime, int arm) {
        long[] had = TAKEN.get(entityId);
        if (had == null || gameTime - had[0] > 2 || gameTime < had[0]) {
            return 0;
        }
        long n = Math.max(had[1], had[2]);
        return (int) Math.min(4, (n + 1 - arm) / 2);
    }

    public static void seen(int entityId, long gameTime) {
        LAST.put(entityId, gameTime);
        if (LAST.size() > 256) {
            LAST.entrySet().removeIf(e -> gameTime - e.getValue() > LINGER);
        }
    }

    /** How strongly the rings show on {@code entityId}'s forearms at {@code gameTime}: 1, fading to 0 after a while. */
    public static float shown(int entityId, long gameTime) {
        Long last = LAST.get(entityId);
        if (last == null) {
            return 0;
        }
        long since = gameTime - last;
        if (since < 0 || since > LINGER) {
            return 0;
        }
        return since < LINGER - 20 ? 1 : (LINGER - since) / 20f;
    }
}
