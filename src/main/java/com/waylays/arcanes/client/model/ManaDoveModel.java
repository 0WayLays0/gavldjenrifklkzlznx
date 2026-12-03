package com.waylays.arcanes.client.model;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.errethys.ManaDove;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Dove: a plump, round-chested body, a small round head with a short beak, long rounded wings and a broad fanned
 * tail. Aloft it beats its wings in long, soft strokes and holds them out to glide on the way down; on the ground it
 * folds them along its back and its head bobs as it walks.
 */
public class ManaDoveModel extends HierarchicalModel<ManaDove> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ArcanesOublies.id("mana_dove"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart leftWing;
    private final ModelPart rightWing;
    private final ModelPart tail;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;

    public ManaDoveModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.leftWing = body.getChild("left_wing");
        this.rightWing = body.getChild("right_wing");
        this.tail = body.getChild("tail");
        this.leftLeg = root.getChild("left_leg");
        this.rightLeg = root.getChild("right_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.75F, -1.6F, -2.6F, 3.5F, 3.4F, 5.4F)
                // The round chest
                .texOffs(0, 10).addBox(-1.5F, -1.2F, -3.3F, 3, 2.8F, 1.2F), PartPose.offset(0, 19.5F, 0));
        body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(10, 10).addBox(-1.1F, -2.1F, -1.9F, 2.2F, 2.2F, 2.2F)
                .texOffs(20, 10).addBox(-.35F, -1.1F, -2.8F, .7F, .6F, 1F)
                .texOffs(60, 60).addBox(-1.2F, -1.6F, -1.4F, .2F, .6F, .6F)
                .texOffs(60, 60).addBox(1F, -1.6F, -1.4F, .2F, .6F, .6F), PartPose.offset(0, -1.3F, -2.8F));
        body.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(0, 16).addBox(0, -.25F, 0, 5.5F, .5F, 3.8F), PartPose.offset(1.6F, -1.3F, -1.6F));
        body.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(0, 21).addBox(-5.5F, -.25F, 0, 5.5F, .5F, 3.8F), PartPose.offset(-1.6F, -1.3F, -1.6F));
        body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 26).addBox(-2F, -.2F, 0, 4, .4F, 3.2F), PartPose.offset(0, -.7F, 2.6F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(24, 0).addBox(-.25F, 0, -.25F, .5F, 2.8F, .5F), PartPose.offset(.7F, 21.2F, .4F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(24, 0).addBox(-.25F, 0, -.25F, .5F, 2.8F, .5F), PartPose.offset(-.7F, 21.2F, .4F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(ManaDove entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        head.z = -2.8F;
        if (entity.onGround()) {
            // Walking: wings folded, the head bobbing back and forth with each step
            body.xRot = -.2F;
            leftWing.yRot = -1.45F;
            rightWing.yRot = 1.45F;
            leftWing.zRot = .2F;
            rightWing.zRot = -.2F;
            tail.xRot = .25F;
            leftLeg.xRot = Mth.cos(limbSwing * 2F) * limbSwingAmount;
            rightLeg.xRot = -Mth.cos(limbSwing * 2F) * limbSwingAmount;
            head.z = -2.8F + Mth.sin(limbSwing * 2F) * .5F * limbSwingAmount;
            return;
        }
        float climb = (float) (entity.getY() - entity.yo);
        boolean gliding = climb < -.04F;
        body.xRot = Mth.clamp(-climb * 2F, -.4F, .4F);
        leftWing.yRot = 0;
        rightWing.yRot = 0;
        // Long, soft strokes
        float flap = gliding ? -.08F + Mth.sin(ageInTicks * .15F) * .05F : Mth.sin(ageInTicks * .7F) * .8F + .15F;
        leftWing.zRot = flap;
        rightWing.zRot = -flap;
        tail.xRot = .05F + Mth.sin(ageInTicks * .25F) * .05F;
        leftLeg.xRot = 1.3F;
        rightLeg.xRot = 1.3F;
    }
}
