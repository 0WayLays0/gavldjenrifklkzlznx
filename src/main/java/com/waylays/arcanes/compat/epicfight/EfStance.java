package com.waylays.arcanes.compat.epicfight;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.server.level.ServerPlayer;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Epic Fight's way of fighting set aside for whoever flies or fires with the Eclipse Frame: a click is then the frame's, not a
 * punch, and the body takes the poses of its flight. Given back as soon as they stand with something in their hand. Its modes had
 * other names in older versions: asked for by name. Only loaded when Epic Fight is there.
 */
final class EfStance {
    /** Whose mode was changed here, to be given back. */
    private static final Set<ServerPlayer> ASIDE = Collections.newSetFromMap(new WeakHashMap<>());
    private static boolean told;

    private EfStance() {}

    static void aside(ServerPlayer player, boolean aside) {
        if (!aside && !ASIDE.contains(player)) {
            return;
        }
        PlayerPatch<?> patch = EpicFightCapabilities.getEntityPatch(player, PlayerPatch.class);
        if (patch == null) {
            return;
        }
        try {
            if (aside) {
                if ((boolean) call(patch, new String[]{"isEpicFightMode", "isBattleMode"})) {
                    call(patch, new String[]{"toVanillaMode", "toMiningMode"}, true);
                    ASIDE.add(player);
                }
            } else {
                ASIDE.remove(player);
                call(patch, new String[]{"toEpicFightMode", "toBattleMode"}, true);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            if (!told) {
                told = true;
                ArcanesOublies.LOGGER.warn("Epic Fight's mode could not be set aside for the Eclipse Frame: {}", e.toString());
            }
        }
    }

    private static Object call(Object on, String[] names, Object... with) throws ReflectiveOperationException {
        for (String name : names) {
            try {
                return with.length == 0 ? on.getClass().getMethod(name).invoke(on) : on.getClass().getMethod(name, boolean.class).invoke(on, with);
            } catch (NoSuchMethodException e) {
                // Its other name, then
            }
        }
        throw new NoSuchMethodException(String.join(", ", names));
    }
}
