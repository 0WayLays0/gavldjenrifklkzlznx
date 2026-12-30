package com.waylays.arcanes.compat.epicfight;

import com.waylays.arcanes.client.render.steam.SteamArms;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.core.util.Vec3f;
import dev.kosmx.playerAnim.impl.IAnimatedPlayer;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import yesman.epicfight.api.animation.Joint;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The arms of a player Epic Fight draws, as they cast. Iron's Spells (and this mod) move a caster's body through Player
 * Animator, which only knows the game's own model: Epic Fight poses that model too, each time, and then draws its own body
 * from its own skeleton, so that whoever fought its way cast with their arms hanging. Once its skeleton is posed, the arms the
 * animation moves are given the game's model's own pose, from the shoulder where Epic Fight has it: the legs, the chest and the
 * head stay Epic Fight's, so that one can walk and turn meanwhile. The prosthesis is aimed the same way.
 * <p>
 * Epic Fight's space is the game's model's turned half round its Z axis (X and Y the other way), a block to a block. Client
 * only; only loaded when Epic Fight is there.
 */
public final class EfBody {
    /** How long an arm takes to go to the caster's pose, and back (ms). */
    private static final float EASE = 130;
    /** A forearm is never quite straight (radians). */
    private static final float ELBOW = .16f;
    /** The shoulder on the game's model, right then left (the left is its mirror), in blocks from between the feet. */
    private static final Vector3f SHOULDER = new Vector3f(5 / 16f, 22 / 16f, 0);

    /** How far each arm of a player is in the pose: right, left; when that was last worked out. */
    private static final class Eased {
        final float[] weight = new float[2];
        long at = Util.getMillis();
    }

    private static final Map<Integer, Eased> EASED = new HashMap<>();
    /** The most either arm has followed a caster's animation since last asked (for the client test). */
    private static float most;
    /** How many times the body was left to the game's own model for an animation. */
    private static int left;

    private EfBody() {}

    /** Before Epic Fight sets the game's model's pose: the animation is told how far into the tick it is, as the game's renderer would. */
    public static void beforePose(LivingEntity e, float pt) {
        if (e instanceof IAnimatedPlayer animated) {
            animated.playerAnimator_getAnimation().setTickDelta(pt);
        }
    }

    /** The skeleton is posed: the arms that cast, or that are aimed, take the game's model's pose. */
    public static void pose(LivingEntityPatch<?> patch, Armature armature, float pt) {
        if (!(patch.getOriginal() instanceof AbstractClientPlayer player)
                || !(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof LivingEntityRenderer<?, ?> renderer)
                || !(renderer.getModel() instanceof HumanoidModel<?> model)) {
            return;
        }
        Eased eased = EASED.computeIfAbsent(player.getId(), k -> new Eased());
        long now = Util.getMillis();
        float step = Math.min(1, (now - eased.at) / EASE);
        eased.at = now;
        if (EASED.size() > 200) {
            EASED.values().removeIf(x -> now - x.at > 5000);
        }
        for (int side = 0; side < 2; side++) {
            boolean right = side == 0;
            ModelPart arm = right ? model.rightArm : model.leftArm;
            boolean cast = moved(player, right ? "rightArm" : "leftArm");
            eased.weight[side] = Mth.clamp(eased.weight[side] + (cast ? step : -step), 0, 1);
            float w = eased.weight[side];
            w = w * w * (3 - 2 * w);
            if (cast) {
                most = Math.max(most, w);
            }
            if (w > .001f) {
                PartPose rest = arm.getInitialPose();
                Vector3f moved = new Vector3f(arm.x - rest.x, arm.y - rest.y - (model.crouching ? 3.2f : 0), arm.z - rest.z).div(16);
                limb(armature, right, w, arm.xRot, arm.yRot, arm.zRot, moved.length() > .4f ? moved.normalize(.4f) : moved, ELBOW);
            }
            float[] aimed = SteamArms.aimed(player, model, right, turned(patch, player, pt), player.getViewXRot(pt), pt);
            if (aimed != null && aimed[0] > .001f) {
                limb(armature, right, aimed[0], aimed[1], aimed[2], aimed[3], new Vector3f(), aimed[4]);
            }
        }
    }

    /** Whether the caster's animation moves this part of them. */
    private static boolean moved(AbstractClientPlayer player, String part) {
        if (!(player instanceof IAnimatedPlayer animated) || !animated.playerAnimator_getAnimation().isActive()) {
            return false;
        }
        // Asked with a turn no arm has: it comes back as it was if nothing moves the part
        Vec3f asked = new Vec3f(77f, 77f, 77f), got = animated.playerAnimator_getAnimation().get3DTransform(part, TransformType.ROTATION, asked);
        return got.getX() != 77f || got.getY() != 77f || got.getZ() != 77f;
    }

    /** Whether a caster's animation moves more than the arms can tell: the legs, or the whole of them. */
    private static boolean whole(AbstractClientPlayer player) {
        return far(player, "rightLeg", TransformType.ROTATION, .45f) || far(player, "leftLeg", TransformType.ROTATION, .45f) || far(player, "body", TransformType.ROTATION, .3f)
                || far(player, "body", TransformType.POSITION, .2f);
    }

    private static boolean far(AbstractClientPlayer player, String part, TransformType what, float than) {
        if (!(player instanceof IAnimatedPlayer animated)) {
            return false;
        }
        Vec3f got = animated.playerAnimator_getAnimation().get3DTransform(part, what, Vec3f.ZERO);
        return Math.abs(got.getX()) > than || Math.abs(got.getY()) > than || Math.abs(got.getZ()) > than;
    }

    /**
     * Whether Epic Fight is to keep drawing its own body for {@code player}, though an animation of the game's model plays (it would leave the body to the game then):
     * yes if only the arms and the chest are in it, seen from outside; its arms are given the pose.
     */
    public static boolean keeps(AbstractClientPlayer player) {
        Minecraft mc = Minecraft.getInstance();
        boolean kept = !(player == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson()) && !whole(player);
        if (!kept) {
            most = Math.max(most, 1);
            left++;
        }
        return kept;
    }

    /** Whether the player's own arms are shown casting in their own eyes: Epic Fight's are not drawn over them then. */
    public static boolean castsInFirstPerson() {
        return Minecraft.getInstance().player instanceof IAnimatedPlayer me && me.playerAnimator_getAnimation().isActive()
                && me.playerAnimator_getAnimation().getFirstPersonMode() == dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode.THIRD_PERSON_MODEL;
    }

    /** How far to the side they look, from where Epic Fight has their body turned (degrees). */
    private static float turned(LivingEntityPatch<?> patch, LivingEntity e, float pt) {
        Vector3f way = new Matrix4f().rotationY(Mth.PI).mul(OpenMatrix4f.exportToMojangMatrix(patch.getModelMatrix(pt))).transformDirection(new Vector3f(0, 0, -1));
        float body = (float) (Mth.atan2(-way.x, way.z) * Mth.RAD_TO_DEG);
        return Mth.wrapDegrees(e.getViewYRot(pt) - body);
    }

    // ---------------------------------------------------------------- the skeleton

    /** Where a joint is when nothing moves it. */
    static Matrix4f rest(Joint j) {
        return OpenMatrix4f.exportToMojangMatrix(OpenMatrix4f.invert(j.getToOrigin(), new OpenMatrix4f()));
    }

    /** The shoulder on the body at rest: the game's model's, unless this skeleton is built otherwise. */
    static Vector3f shoulder(Matrix4f arm, boolean right) {
        Vector3f own = arm.getTranslation(new Vector3f()), usual = new Vector3f(right ? SHOULDER.x : -SHOULDER.x, SHOULDER.y, SHOULDER.z);
        return own.distance(usual) > .3f ? own : usual;
    }

    /** The turn that brings the arm, as this skeleton has it at rest, to hang straight down. */
    static Quaternionf hung(Matrix4f arm, Matrix4f fore) {
        Vector3f way = fore.getTranslation(new Vector3f()).sub(arm.getTranslation(new Vector3f()));
        return way.lengthSquared() < 1.0E-6f ? new Quaternionf() : new Quaternionf().rotationTo(way.normalize(), new Vector3f(0, -1, 0));
    }

    /** One arm turned (x, y, z) as a part of the game's model is, {@code w} of the way from where it is; its shoulder pushed {@code by} (blocks, the game's model's way). */
    private static void limb(Armature a, boolean right, float w, float x, float y, float z, Vector3f by, float elbow) {
        Joint arm = a.searchJointByName(right ? "Arm_R" : "Arm_L"), fore = a.searchJointByName(right ? "Hand_R" : "Hand_L");
        OpenMatrix4f[] poses = a.getPoseMatrices();
        if (arm == null || fore == null || arm.getId() >= poses.length || poses[arm.getId()] == null) {
            return;
        }
        Matrix4f armRest = rest(arm), foreRest = rest(fore);
        Vector3f shoulder = shoulder(armRest, right), bend = foreRest.getTranslation(new Vector3f());
        Quaternionf down = hung(armRest, foreRest), want = new Quaternionf().rotationZYX(z, -y, -x);
        // The shoulder where Epic Fight has it now
        Vector3f at = OpenMatrix4f.exportToMojangMatrix(poses[arm.getId()]).mul(new Matrix4f(armRest).invert()).transformPosition(new Vector3f(shoulder)).add(-by.x, -by.y, by.z);
        Matrix4f upper = new Matrix4f().translation(at).rotate(new Quaternionf(want).mul(down)).translate(-shoulder.x, -shoulder.y, -shoulder.z);
        Vector3f knuckle = upper.transformPosition(new Vector3f(bend));
        Matrix4f lower = new Matrix4f().translation(knuckle).rotate(new Quaternionf(want).rotateX(elbow).mul(down)).translate(-bend.x, -bend.y, -bend.z);
        List<Joint> all = new ArrayList<>(arm.getAllJoints()), under = fore.getAllJoints();
        if (!all.contains(arm)) {
            all.add(arm);
        }
        for (Joint j : all) {
            int id = j.getId();
            if (id < 0 || id >= poses.length || poses[id] == null) {
                continue;
            }
            Matrix4f to = new Matrix4f(j == fore || under.contains(j) ? lower : upper).mul(rest(j)), from = OpenMatrix4f.exportToMojangMatrix(poses[id]);
            Vector3f place = from.getTranslation(new Vector3f()).lerp(to.getTranslation(new Vector3f()), w);
            Quaternionf turn = from.getNormalizedRotation(new Quaternionf()).slerp(to.getNormalizedRotation(new Quaternionf()), w);
            poses[id].load(OpenMatrix4f.importFromMojangMatrix(new Matrix4f().translation(place).rotate(turn)));
        }
    }

    public static int left() {
        return left;
    }

    /** How far an arm has followed a caster's animation at most (0 to 1) since last asked: for the client test. */
    public static float mostFollowed() {
        float m = most;
        most = 0;
        return m;
    }
}
