package com.waylays.arcanes.client.model;

import com.waylays.arcanes.entity.ozmek.Ozmek;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * Ozmek, played from its keyframe clips (OzmekAnimations) by the creatures' common model: at ease out of a fight
 * (standing loose, its arms swinging as it walks), its guard once it fights, its steps chosen by the way it moves, its
 * sprint, its pose in the air, the wind-up and the blow of whichever move it is making, a flinch when hurt and its fall
 * when it dies. On top, its ponytail, skirt, feathers and ears follow how it moves (they trail behind, swing aside,
 * lift as it falls).
 */
public class OzmekModel extends CreatureModel<Ozmek> {
    private final ModelPart hair;
    private final ModelPart skirtFront;
    private final ModelPart skirtBack;
    private final ModelPart feathers;
    private final ModelPart leftEar;
    private final ModelPart rightEar;

    public OzmekModel(ModelPart root) {
        super(root, root.getChild("hips").getChild("torso").getChild("head"), OzmekAnimations.ALL,
                OzmekAnimations.WALK_SPEED, OzmekAnimations.WALK_SCALE, OzmekAnimations.RUN_SPEED, OzmekAnimations.RUN_SCALE);
        ModelPart hips = root.getChild("hips");
        ModelPart head = hips.getChild("torso").getChild("head");
        this.hair = head.getChild("hair_tail");
        this.leftEar = head.getChild("left_ear");
        this.rightEar = head.getChild("right_ear");
        this.skirtFront = hips.getChild("skirt_front");
        this.skirtBack = hips.getChild("skirt_back");
        this.feathers = hips.getChild("feathers");
    }

    /**
     * What hangs and flaps follows how it moves: the ponytail trails behind as it goes ahead (forward as it backs away),
     * swings out the other way as it steps aside, lifts as it falls; the skirt's flaps blow back; the feathers swing;
     * the ears bounce. Small, so it never fights a clip.
     */
    @Override
    protected void follow(Ozmek ozmek, float ahead, float aside, float rise, float age) {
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
