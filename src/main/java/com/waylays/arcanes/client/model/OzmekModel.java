package com.waylays.arcanes.client.model;

import com.waylays.arcanes.entity.ozmek.Ozmek;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.AnimationState;
import org.joml.Vector3f;

import java.util.EnumMap;
import java.util.Map;

/**
 * Ozmek, played with keyframes (OzmekAnimations): at ease out of a fight (standing loose, its arms swinging as it
 * walks), its guard once it fights (the idle, raised over a moment when it is struck and lowered slowly after; stopped
 * while a move plays: every move starts from the guard and ends on it, and loosened as it breaks into a run); its steps chosen by the way it moves (a stride
 * ahead, steps backward, a side-step to either side, mixed by how much of each), its sprint, its pose in the air; the
 * wind-up and the blow of whichever move it is making, a flinch when hurt, and its fall when it dies. On top, its
 * ponytail, skirt, feathers and ears follow how it moves (they trail behind, swing aside, lift as it falls).
 */
public class OzmekModel extends HierarchicalModel<Ozmek> {
    private static final float MAX_HEAD_YAW = 45;
    private static final float MAX_HEAD_PITCH = 30;
    private static final Map<Ozmek.Clip, AnimationDefinition> CLIPS = clips();

    private final Vector3f cache = new Vector3f();
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart hair;
    private final ModelPart skirtFront;
    private final ModelPart skirtBack;
    private final ModelPart feathers;
    private final ModelPart leftEar;
    private final ModelPart rightEar;

    public OzmekModel(ModelPart root) {
        this.root = root;
        ModelPart hips = root.getChild("hips");
        this.head = hips.getChild("torso").getChild("head");
        this.hair = head.getChild("hair_tail");
        this.leftEar = head.getChild("left_ear");
        this.rightEar = head.getChild("right_ear");
        this.skirtFront = hips.getChild("skirt_front");
        this.skirtBack = hips.getChild("skirt_back");
        this.feathers = hips.getChild("feathers");
    }

    private static Map<Ozmek.Clip, AnimationDefinition> clips() {
        Map<Ozmek.Clip, AnimationDefinition> clips = new EnumMap<>(Ozmek.Clip.class);
        for (Ozmek.Clip clip : Ozmek.Clip.values()) {
            clips.put(clip, switch (clip) {
                case IDLE -> OzmekAnimations.IDLE;
                case PREPARE_JAB -> OzmekAnimations.PREPARE_JAB;
                case JAB -> OzmekAnimations.JAB;
                case PREPARE_FLURRY -> OzmekAnimations.PREPARE_FLURRY;
                case FLURRY -> OzmekAnimations.FLURRY;
                case PREPARE_HEAVY -> OzmekAnimations.PREPARE_HEAVY;
                case HEAVY -> OzmekAnimations.HEAVY;
                case PREPARE_SPIN -> OzmekAnimations.PREPARE_SPIN;
                case SPIN -> OzmekAnimations.SPIN;
                case PREPARE_FLIP -> OzmekAnimations.PREPARE_FLIP;
                case FLIP -> OzmekAnimations.FLIP;
                case PREPARE_BACKFLIP -> OzmekAnimations.PREPARE_BACKFLIP;
                case BACKFLIP -> OzmekAnimations.BACKFLIP;
                case PREPARE_DASH -> OzmekAnimations.PREPARE_DASH;
                case DASH -> OzmekAnimations.DASH;
                case HURT -> OzmekAnimations.HURT;
                case DEATH -> OzmekAnimations.DEATH;
            });
        }
        return clips;
    }

    @Override
    public ModelPart root() {
        return root;
    }

    /** Plays {@code def} at {@code ms} into it with a weight (0 to 1), as animateWalk does. */
    private void play(AnimationDefinition def, long ms, float weight) {
        if (weight > .01f) {
            KeyframeAnimations.animate(this, def, ms, Math.min(1, weight), cache);
        }
    }

    @Override
    public void setupAnim(Ozmek ozmek, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root().getAllParts().forEach(ModelPart::resetPose);
        if (ozmek.isDeadOrDying()) {
            animate(ozmek.state(Ozmek.Clip.DEATH), OzmekAnimations.DEATH, ageInTicks);
            return;
        }
        float partial = Mth.clamp(ageInTicks - ozmek.tickCount, 0, 1);
        float ahead = ozmek.ahead(partial), aside = ozmek.aside(partial), rise = ozmek.rise(partial), air = ozmek.inAir(partial);
        boolean free = ozmek.getMove() == Ozmek.Move.NONE || ozmek.getPhase() == Ozmek.Phase.RECOVER;
        float guard = free ? ozmek.guard(partial) : 1;
        float run = 0;
        if (free) {
            float stepping = Math.min(limbSwingAmount * OzmekAnimations.WALK_SCALE, 1) * (1 - air);
            float back = Math.max(0, -ahead), fore = Math.max(0, ahead), side = Math.abs(aside);
            float sum = back + fore + side + 1.0E-4f;
            if (ozmek.isRunning()) {
                run = Math.min(limbSwingAmount * OzmekAnimations.RUN_SCALE, 1) * (1 - air);
                play(OzmekAnimations.RUN, (long) (limbSwing * 50 * OzmekAnimations.RUN_SPEED), run);
            } else {
                long ms = (long) (limbSwing * 50 * OzmekAnimations.WALK_SPEED);
                play(OzmekAnimations.WALK, ms, stepping * fore / sum);
                play(OzmekAnimations.CALM_ARMS, ms, stepping * (1 - guard) * (fore + back) / sum);
                play(OzmekAnimations.WALK_BACK, ms, stepping * back / sum);
                play(aside > 0 ? OzmekAnimations.STRAFE_LEFT : OzmekAnimations.STRAFE_RIGHT, ms, stepping * side / sum);
            }
            play(OzmekAnimations.AIR, (long) (ageInTicks * 50), air);
            play(OzmekAnimations.CALM, (long) (ageInTicks * 50), 1 - guard);
        }
        for (Map.Entry<Ozmek.Clip, AnimationDefinition> clip : CLIPS.entrySet()) {
            Ozmek.Clip key = clip.getKey();
            if (key == Ozmek.Clip.DEATH) {
                continue;
            }
            if (key == Ozmek.Clip.IDLE) {
                // The guard loosens as it sprints (its arms pump instead)
                AnimationState idle = ozmek.state(key);
                idle.updateTime(ageInTicks, 1);
                if (idle.isStarted()) {
                    play(clip.getValue(), idle.getAccumulatedTime(), guard * (1 - run * .8f));
                }
                continue;
            }
            animate(ozmek.state(key), clip.getValue(), ageInTicks);
        }
        head.yRot += Mth.clamp(netHeadYaw, -MAX_HEAD_YAW, MAX_HEAD_YAW) * Mth.DEG_TO_RAD;
        head.xRot += Mth.clamp(headPitch, -MAX_HEAD_PITCH, MAX_HEAD_PITCH) * Mth.DEG_TO_RAD;
        follow(ahead, aside, rise, ageInTicks);
    }

    /**
     * What hangs and flaps follows how it moves: the ponytail trails behind as it goes ahead (forward as it backs away),
     * swings out the other way as it steps aside, lifts as it falls; the skirt's flaps blow back; the feathers swing;
     * the ears bounce. Small, so it never fights a clip.
     */
    private void follow(float ahead, float aside, float rise, float age) {
        float a = Mth.clamp(ahead, -1.5f, 1.5f), s = Mth.clamp(aside, -1.5f, 1.5f), r = Mth.clamp(rise, -1.5f, 1.5f);
        float sway = Mth.sin(age * .25f) * .04f;
        hair.xRot += a * .45f - r * .35f + sway;
        hair.zRot += -s * .4f;
        skirtFront.xRot += -Math.max(0, a) * .3f + Math.max(0, -a) * .15f;
        skirtBack.xRot += Math.max(0, a) * .3f - Math.max(0, -a) * .1f;
        skirtFront.zRot += -s * .12f;
        skirtBack.zRot += -s * .12f;
        feathers.xRot += a * .3f - r * .2f;
        feathers.zRot += -s * .25f + sway;
        leftEar.zRot += r * .15f;
        rightEar.zRot += -r * .15f;
    }
}
