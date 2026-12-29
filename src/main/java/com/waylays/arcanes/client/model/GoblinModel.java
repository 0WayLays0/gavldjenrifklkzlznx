package com.waylays.arcanes.client.model;

import com.waylays.arcanes.entity.goblin.Goblin;
import net.minecraft.client.model.geom.ModelPart;

/**
 * The goblin, played from its keyframe clips (GoblinAnimations) by the creatures' common model: its walk and its run
 * (weighted by its speed), the idle laid over everything, the wind-up and the blow of whichever move it is making, a
 * flinch when hurt, and its fall when it dies (nothing else then, and its head no longer follows what it looks at). The
 * mesh (GoblinMesh) carries the throwing knives in the left fist: one for a throw or a pin, three fanned for a fan,
 * shown only while they are in hand (in the /arcanes creature viewer, while the clip of a throw, a pin or a fan plays).
 */
public class GoblinModel extends CreatureModel<Goblin> {
    private final ModelPart leftKnife;
    private final ModelPart leftFan;

    public GoblinModel(ModelPart root) {
        super(root, root.getChild("hips").getChild("torso").getChild("head"), GoblinAnimations.ALL,
                GoblinAnimations.WALK_SPEED, GoblinAnimations.WALK_SCALE, GoblinAnimations.RUN_SPEED, GoblinAnimations.RUN_SCALE);
        ModelPart leftForearm = root.getChild("hips").getChild("torso").getChild("left_arm").getChild("left_forearm");
        this.leftKnife = leftForearm.getChild("left_knife");
        this.leftFan = leftForearm.getChild("left_fan");
    }

    @Override
    protected void shown(Goblin goblin) {
        String preview = goblin.previewClip();
        if (preview != null) {
            leftKnife.visible = preview.endsWith("THROW") || preview.endsWith("PIN");
            leftFan.visible = preview.endsWith("FAN");
            return;
        }
        leftKnife.visible = goblin.showsHeldKnife();
        leftFan.visible = goblin.showsKnifeFan();
    }
}
