package com.waylays.arcanes.client.model;

import com.waylays.arcanes.entity.umbrelin.UmbrelinProtector;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * The Umbrelin Protector, played from its keyframe clips (UmbrelinProtectorAnimations) by the creatures' common model.
 * On top, the panels of its robe trail behind as it glides and lift as it falls.
 */
public class UmbrelinProtectorModel extends CreatureModel<UmbrelinProtector> {
    private final ModelPart robeFront;
    private final ModelPart robeBack;
    private final ModelPart robeLeft;
    private final ModelPart robeRight;

    public UmbrelinProtectorModel(ModelPart root) {
        super(root, root.getChild("hips").getChild("torso").getChild("head"), UmbrelinProtectorAnimations.ALL,
                UmbrelinProtectorAnimations.WALK_SPEED, UmbrelinProtectorAnimations.WALK_SCALE,
                UmbrelinProtectorAnimations.RUN_SPEED, UmbrelinProtectorAnimations.RUN_SCALE);
        ModelPart hips = root.getChild("hips");
        this.robeFront = hips.getChild("robe_front");
        this.robeBack = hips.getChild("robe_back");
        this.robeLeft = hips.getChild("robe_left");
        this.robeRight = hips.getChild("robe_right");
    }

    @Override
    protected void follow(UmbrelinProtector mob, float ahead, float aside, float rise, float age) {
        float fore = Mth.clamp(ahead, -1, 1.5f);
        float fall = Mth.clamp(-rise, 0, 1);
        robeFront.xRot += fore * .12f - fall * .25f;
        robeBack.xRot += fore * .2f + fall * .25f;
        robeLeft.zRot -= Mth.clamp(aside, -1, 1) * .12f + fall * .2f;
        robeRight.zRot -= Mth.clamp(aside, -1, 1) * .12f - fall * .2f;
    }
}
