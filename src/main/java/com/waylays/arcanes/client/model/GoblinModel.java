package com.waylays.arcanes.client.model;

import com.waylays.arcanes.entity.goblin.Goblin;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

import java.util.EnumMap;
import java.util.Map;

/**
 * The goblin, played with keyframes (GoblinAnimations): its waddle or its sprint driven by how fast it goes, a restless
 * idle laid over everything, the wind-up and the blow of whichever move it is making, a flinch when hurt, and its fall
 * when it dies (nothing else then, and its head no longer follows what it looks at). The mesh (GoblinMesh) carries the
 * throwing knives in the left fist: one for a throw or a pin, three fanned for a fan, shown only while they are in hand.
 */
public class GoblinModel extends HierarchicalModel<Goblin> {
    /** How far the head turns and tilts toward what the goblin looks at, in degrees, on top of its animation. */
    private static final float MAX_HEAD_YAW = 50;
    private static final float MAX_HEAD_PITCH = 35;
    /** Every clip's keyframes, by clip, in the order the clips are laid over one another. */
    private static final Map<Goblin.Clip, AnimationDefinition> CLIPS = clips();

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart leftKnife;
    private final ModelPart leftFan;

    public GoblinModel(ModelPart root) {
        this.root = root;
        ModelPart torso = root.getChild("hips").getChild("torso");
        this.head = torso.getChild("head");
        ModelPart leftForearm = torso.getChild("left_arm").getChild("left_forearm");
        this.leftKnife = leftForearm.getChild("left_knife");
        this.leftFan = leftForearm.getChild("left_fan");
    }

    private static Map<Goblin.Clip, AnimationDefinition> clips() {
        Map<Goblin.Clip, AnimationDefinition> clips = new EnumMap<>(Goblin.Clip.class);
        for (Goblin.Clip clip : Goblin.Clip.values()) {
            clips.put(clip, definition(clip));
        }
        return clips;
    }

    /** The keyframes of each clip (a clip added to the goblin without its keyframes here does not compile). */
    private static AnimationDefinition definition(Goblin.Clip clip) {
        return switch (clip) {
            case IDLE -> GoblinAnimations.IDLE;
            case PREPARE_STRIKE -> GoblinAnimations.PREPARE_STRIKE;
            case ATTACK -> GoblinAnimations.ATTACK;
            case PREPARE_STABS -> GoblinAnimations.PREPARE_STABS;
            case STABS -> GoblinAnimations.STABS;
            case PREPARE_THROW -> GoblinAnimations.PREPARE_THROW;
            case THROW -> GoblinAnimations.THROW;
            case PREPARE_FAN -> GoblinAnimations.PREPARE_FAN;
            case FAN -> GoblinAnimations.FAN;
            case PREPARE_PIN -> GoblinAnimations.PREPARE_PIN;
            case PIN -> GoblinAnimations.PIN;
            case PREPARE_FLANK -> GoblinAnimations.PREPARE_FLANK;
            case FLANK -> GoblinAnimations.FLANK;
            case PREPARE_EVADE -> GoblinAnimations.PREPARE_EVADE;
            case EVADE -> GoblinAnimations.EVADE;
            case HURT -> GoblinAnimations.HURT;
            case DEATH -> GoblinAnimations.DEATH;
        };
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Goblin goblin, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        // Every clip is an offset from the rest pose baked in the mesh: start each frame from it
        root().getAllParts().forEach(ModelPart::resetPose);
        if (goblin.isDeadOrDying()) {
            // The fall lays the body down itself (the renderer does not tip it over): nothing else moves it now
            animate(goblin.state(Goblin.Clip.DEATH), GoblinAnimations.DEATH, ageInTicks);
        } else {
            if (goblin.isRunning()) {
                animateWalk(GoblinAnimations.RUN, limbSwing, limbSwingAmount, GoblinAnimations.RUN_SPEED, GoblinAnimations.RUN_SCALE);
            } else {
                animateWalk(GoblinAnimations.WALK, limbSwing, limbSwingAmount, GoblinAnimations.WALK_SPEED, GoblinAnimations.WALK_SCALE);
            }
            // The idle, the move's wind-up or blow, and the flinch: each plays only while the goblin has its state started
            for (Map.Entry<Goblin.Clip, AnimationDefinition> clip : CLIPS.entrySet()) {
                if (clip.getKey() != Goblin.Clip.DEATH) {
                    animate(goblin.state(clip.getKey()), clip.getValue(), ageInTicks);
                }
            }
            // Looking at its prey, on top of whatever the clips do with the head
            head.yRot += Mth.clamp(netHeadYaw, -MAX_HEAD_YAW, MAX_HEAD_YAW) * Mth.DEG_TO_RAD;
            head.xRot += Mth.clamp(headPitch, -MAX_HEAD_PITCH, MAX_HEAD_PITCH) * Mth.DEG_TO_RAD;
        }
        leftKnife.visible = goblin.showsHeldKnife();
        leftFan.visible = goblin.showsKnifeFan();
    }
}
