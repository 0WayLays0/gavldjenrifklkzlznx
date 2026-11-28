package com.waylays.arcanes.entity.smoke;

import java.util.HashMap;
import java.util.Map;

/**
 * Who is smoke right now (Dispersal Form), on the client: marked every tick by their form's scene. Their body is not
 * drawn while they are, only the smoke ({@code SmokeFormClient}). Plain data, safe to touch from common code on the
 * client's side.
 */
public final class SmokeForms {
    private static final Map<Integer, Long> LAST = new HashMap<>();

    private SmokeForms() {}

    public static void mark(int entityId, long gameTime) {
        LAST.put(entityId, gameTime);
        if (LAST.size() > 256) {
            LAST.entrySet().removeIf(e -> gameTime - e.getValue() > 40);
        }
    }

    public static boolean isSmoke(int entityId, long gameTime) {
        Long last = LAST.get(entityId);
        return last != null && gameTime - last >= 0 && gameTime - last <= 2;
    }
}
