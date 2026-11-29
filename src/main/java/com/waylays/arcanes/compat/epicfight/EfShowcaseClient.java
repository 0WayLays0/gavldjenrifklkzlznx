package com.waylays.arcanes.compat.epicfight;

import yesman.epicfight.client.input.EpicFightKeyMappings;

/**
 * The client's side of the movesets' photographs (debug/ClientSmokeTest): holds Epic Fight's guard key down, as a
 * player blocking would, so that the guard each weapon plays while blocking is seen. Client only; touched only when
 * Epic Fight is there.
 */
public final class EfShowcaseClient {
    private EfShowcaseClient() {}

    /** Epic Fight's guard key held down ({@code true}) or let go. */
    public static void guard(boolean down) {
        EpicFightKeyMappings.GUARD.setDown(down);
    }
}
