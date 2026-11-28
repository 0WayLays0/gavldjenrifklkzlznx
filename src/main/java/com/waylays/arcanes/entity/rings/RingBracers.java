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

    private RingBracers() {}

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
