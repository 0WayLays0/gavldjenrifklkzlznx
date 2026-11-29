package com.waylays.arcanes.debug;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.compat.epicfight.EfMovesets;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * A check run by CI on the dedicated server with Epic Fight (the same run as {@link EpicNpcServerCheck}, only with
 * {@code -Darcanes.epicnpccheck=true}): the three weapons' movesets are in Epic Fight (skills, animations read from
 * their files, weapon types from the data pack). It logs {@code [EfMovesetCheck] PASS} or {@code [EfMovesetCheck] FAIL ...}.
 * Touches no Epic Fight class unless Epic Fight is there.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class EfMovesetServerCheck {
    private static final boolean ENABLED = Boolean.getBoolean("arcanes.epicnpccheck");

    private EfMovesetServerCheck() {}

    @SubscribeEvent
    public static void onStarted(ServerStartedEvent event) {
        if (!ENABLED) {
            return;
        }
        if (!EfMovesets.active()) {
            ArcanesOublies.LOGGER.error("[EfMovesetCheck] FAIL Epic Fight is not loaded");
            return;
        }
        try {
            String problem = com.waylays.arcanes.compat.epicfight.EfCheck.problems();
            if (problem == null) {
                ArcanesOublies.LOGGER.info("[EfMovesetCheck] PASS: 3 innate skills, 29 animations read, the longsword, glitch blade and chakram typed");
            } else {
                ArcanesOublies.LOGGER.error("[EfMovesetCheck] FAIL {}", problem);
            }
        } catch (Throwable t) {
            ArcanesOublies.LOGGER.error("[EfMovesetCheck] FAIL", t);
        }
    }
}
