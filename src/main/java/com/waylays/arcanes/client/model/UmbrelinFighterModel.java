package com.waylays.arcanes.client.model;

import com.waylays.arcanes.entity.umbrelin.UmbrelinFighter;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * The Umbrelin Fighter, played from its keyframe clips (UmbrelinFighterAnimations) by the creatures' common model. On
 * top, its cape and tabards trail behind as it moves and swing aside as it turns.
 */
public class UmbrelinFighterModel extends CreatureModel<UmbrelinFighter> {
    private final ModelPart cape;
    private final ModelPart tabardFront;
    private final ModelPart tabardBack;

    public UmbrelinFighterModel(ModelPart root) {
        super(root, root.getChild("hips").getChild("torso").getChild("head"), UmbrelinFighterAnimations.ALL,
                UmbrelinFighterAnimations.WALK_SPEED, UmbrelinFighterAnimations.WALK_SCALE,
                UmbrelinFighterAnimations.RUN_SPEED, UmbrelinFighterAnimations.RUN_SCALE);
        ModelPart hips = root.getChild("hips");
        this.cape = hips.getChild("torso").getChild("cape");
        this.tabardFront = hips.getChild("tabard_front");
        this.tabardBack = hips.getChild("tabard_back");
    }

    @Override
    protected void follow(UmbrelinFighter mob, float ahead, float aside, float rise, float age) {
        float fore = Mth.clamp(ahead, -1, 1.5f);
        cape.xRot += Math.max(0, fore) * .15f - Mth.clamp(rise, -1, 1) * .2f;
        cape.zRot += Mth.clamp(aside, -1, 1) * .15f;
        tabardFront.xRot -= Math.max(0, fore) * .12f;
        tabardBack.xRot += Math.max(0, fore) * .18f;
    }
}
