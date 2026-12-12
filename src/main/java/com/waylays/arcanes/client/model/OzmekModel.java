package com.waylays.arcanes.client.model;

import com.waylays.arcanes.entity.ozmek.Ozmek;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

import java.util.EnumMap;
import java.util.Map;

/**
 * Ozmek, played with keyframes (OzmekAnimations): its guard (the idle, stopped while a move plays: every move starts
 * from the guard and ends on it), its stride or its sprint driven by how fast it goes, the wind-up and the blow of
 * whichever move it is making, a flinch when hurt, and its fall when it dies.
 */
public class OzmekModel extends HierarchicalModel<Ozmek> {
    private static final float MAX_HEAD_YAW = 45;
    private static final float MAX_HEAD_PITCH = 30;
    private static final Map<Ozmek.Clip, AnimationDefinition> CLIPS = clips();

    private final ModelPart root;
    private final ModelPart head;

    public OzmekModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("hips").getChild("torso").getChild("head");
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

    @Override
    public void setupAnim(Ozmek ozmek, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root().getAllParts().forEach(ModelPart::resetPose);
        if (ozmek.isDeadOrDying()) {
            animate(ozmek.state(Ozmek.Clip.DEATH), OzmekAnimations.DEATH, ageInTicks);
            return;
        }
        if (ozmek.getMove() == Ozmek.Move.NONE || ozmek.getPhase() == Ozmek.Phase.RECOVER) {
            if (ozmek.isRunning()) {
                animateWalk(OzmekAnimations.RUN, limbSwing, limbSwingAmount, OzmekAnimations.RUN_SPEED, OzmekAnimations.RUN_SCALE);
            } else {
                animateWalk(OzmekAnimations.WALK, limbSwing, limbSwingAmount, OzmekAnimations.WALK_SPEED, OzmekAnimations.WALK_SCALE);
            }
        }
        for (Map.Entry<Ozmek.Clip, AnimationDefinition> clip : CLIPS.entrySet()) {
            if (clip.getKey() != Ozmek.Clip.DEATH) {
                animate(ozmek.state(clip.getKey()), clip.getValue(), ageInTicks);
            }
        }
        head.yRot += Mth.clamp(netHeadYaw, -MAX_HEAD_YAW, MAX_HEAD_YAW) * Mth.DEG_TO_RAD;
        head.xRot += Mth.clamp(headPitch, -MAX_HEAD_PITCH, MAX_HEAD_PITCH) * Mth.DEG_TO_RAD;
    }
}
