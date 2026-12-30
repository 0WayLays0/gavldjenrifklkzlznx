package com.waylays.arcanes.compat.epicfight;

import com.waylays.arcanes.client.render.steam.LegClient;
import com.waylays.arcanes.client.render.steam.SteamArms;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.client.model.MeshPart;
import yesman.epicfight.api.client.model.SkinnedMesh;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The armour Epic Fight draws over a body with a prosthesis or a mechanical leg: no sleeve on the arm that is gone, no legging nor boot on the leg. Only while
 * that body is dressed: the pieces are shared by all who wear them. Client only; only loaded when Epic Fight is there.
 */
public final class EfDress {
    private static final List<MeshPart> HIDDEN = new ArrayList<>();
    private static final java.util.Set<SkinnedMesh> SEEN = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    private static boolean rightArm, leftArm, rightLeg;

    private EfDress() {}

    public static void begins(LivingEntity e) {
        ends();
        boolean arm = SteamArms.worn(e);
        rightArm = arm && e.getMainArm() == HumanoidArm.RIGHT;
        leftArm = arm && !rightArm;
        rightLeg = LegClient.worn(e);
    }

    public static void ends() {
        for (MeshPart p : HIDDEN) {
            p.setHidden(false);
        }
        HIDDEN.clear();
        rightArm = leftArm = rightLeg = false;
    }

    /** A piece of armour about to be drawn, what covers a limb that is gone put away. */
    public static SkinnedMesh opened(SkinnedMesh mesh) {
        if (mesh == null || !rightArm && !leftArm && !rightLeg) {
            return mesh;
        }
        if (SEEN.add(mesh)) {
            com.waylays.arcanes.ArcanesOublies.LOGGER.info("[SmokeTest] Armour of Epic Fight's worn over a machine, its parts: {}", mesh.getPartEntry());
        }
        for (Object entry : mesh.getPartEntry()) {
            if (entry instanceof Map.Entry<?, ?> part && part.getValue() instanceof MeshPart p && !p.isHidden() && gone(String.valueOf(part.getKey()).toLowerCase(Locale.ROOT).replace("_", ""))) {
                p.setHidden(true);
                HIDDEN.add(p);
            }
        }
        return mesh;
    }

    private static boolean gone(String name) {
        return rightArm && (name.contains("rightarm") || name.contains("rightsleeve")) || leftArm && (name.contains("leftarm") || name.contains("leftsleeve"))
                || rightLeg && (name.contains("rightleg") || name.contains("rightpants") || name.contains("rightboot") || name.contains("rightfoot"));
    }
}
