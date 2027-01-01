package com.waylays.arcanes.compat.epicfight;

import com.waylays.arcanes.client.render.steam.LegClient;
import com.waylays.arcanes.client.render.steam.SteamArms;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.client.model.MeshPart;
import yesman.epicfight.api.client.model.SkinnedMesh;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

import javax.annotation.Nullable;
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
    private static boolean rightArm, leftArm, rightLeg;
    /** How many pieces were drawn without what covers a limb that is gone (for the client test). */
    private static int folded;

    @Nullable
    private static Armature armature;

    private EfDress() {}

    public static void begins(LivingEntityPatch<?> patch, LivingEntity e) {
        ends();
        armature = patch.getArmature();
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
        armature = null;
    }

    /** A piece of armour about to be drawn, what covers a limb that is gone put away. */
    public static SkinnedMesh opened(SkinnedMesh mesh) {
        if (mesh == null || !rightArm && !leftArm && !rightLeg) {
            return mesh;
        }
        for (Object entry : mesh.getPartEntry()) {
            if (entry instanceof Map.Entry<?, ?> part && part.getValue() instanceof MeshPart p && !p.isHidden() && gone(String.valueOf(part.getKey()).toLowerCase(Locale.ROOT).replace("_", ""))) {
                p.setHidden(true);
                HIDDEN.add(p);
            }
        }
        return mesh;
    }

    /** The pose a piece of armour is drawn in: many are of one part, their bones on the limb that is gone are then drawn together to a point, at its root. */
    public static OpenMatrix4f[] folded(OpenMatrix4f[] poses) {
        if (poses == null || armature == null || !rightArm && !leftArm && !rightLeg) {
            return poses;
        }
        OpenMatrix4f[] out = poses.clone();
        folded++;
        if (rightArm || leftArm) {
            fold(out, rightArm ? "Arm_R" : "Arm_L");
        }
        if (rightLeg) {
            fold(out, "Thigh_R");
        }
        return out;
    }

    public static int foldedPieces() {
        return folded;
    }

    private static void fold(OpenMatrix4f[] poses, String root) {
        Joint joint = armature.searchJointByName(root);
        if (joint == null || joint.getId() >= poses.length || poses[joint.getId()] == null) {
            return;
        }
        Vector3f at = OpenMatrix4f.exportToMojangMatrix(poses[joint.getId()]).getTranslation(new Vector3f());
        OpenMatrix4f point = OpenMatrix4f.importFromMojangMatrix(new Matrix4f().translation(at).scale(1.0E-4f));
        poses[joint.getId()] = point;
        for (Joint j : joint.getAllJoints()) {
            if (j.getId() < poses.length) {
                poses[j.getId()] = point;
            }
        }
    }

    private static boolean gone(String name) {
        return rightArm && (name.contains("rightarm") || name.contains("rightsleeve")) || leftArm && (name.contains("leftarm") || name.contains("leftsleeve"))
                || rightLeg && (name.contains("rightleg") || name.contains("rightpants") || name.contains("rightboot") || name.contains("rightfoot"));
    }
}
