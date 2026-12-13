package com.waylays.arcanes.client.model;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * The goblin's mesh: its parts, their rest pose (a hunched stance) and their cubes on its 64 x 64 skin. Written by
 * tools/goblin_assets.py from the skeleton in tools/goblin_rig.py; change those, not this.
 */
@SuppressWarnings("unused")
public final class GoblinMesh {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ArcanesOublies.id("goblin"), "main");

    private GoblinMesh() {}

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition hips = root.addOrReplaceChild("hips", CubeListBuilder.create().texOffs(0, 12).addBox(-3F, -1.5F, -2F, 6F, 3F, 4F).texOffs(20, 31).addBox(2.5F, -0.5F, -2.6F, 2F, 2F, 1F, new CubeDeformation(0.012F)),
                PartPose.offset(0F, 16F, 0F));
        PartDefinition clothFront = hips.addOrReplaceChild("cloth_front", CubeListBuilder.create().texOffs(18, 26).addBox(-2F, 0F, 0F, 4F, 5F, 0F),
                PartPose.offset(0F, 0.5F, -2.3F));
        PartDefinition clothBack = hips.addOrReplaceChild("cloth_back", CubeListBuilder.create().texOffs(10, 26).addBox(-2F, 0F, 0F, 4F, 5F, 0F),
                PartPose.offset(0F, 0.5F, 2.3F));
        PartDefinition torso = hips.addOrReplaceChild("torso", CubeListBuilder.create().texOffs(28, 0).addBox(-3.5F, -7F, -2F, 7F, 7F, 4F).texOffs(34, 26).addBox(-2.5F, -6.5F, 1.5F, 5F, 3F, 1F).texOffs(58, 31).addBox(-2.5F, -6F, -2.8F, 1F, 1F, 1F).texOffs(58, 31).addBox(-1F, -4.5F, -2.8F, 1F, 1F, 1F).texOffs(58, 31).addBox(0.5F, -3F, -2.8F, 1F, 1F, 1F),
                PartPose.offsetAndRotation(0F, -1F, 0F, 0.3F, 0F, 0F));
        PartDefinition head = torso.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4F, -6F, -3.5F, 8F, 6F, 6F).texOffs(32, 31).addBox(-4F, -4F, -4.5F, 8F, 1F, 1F).texOffs(26, 26).addBox(-1F, -3F, -5.5F, 2F, 3F, 2F).texOffs(0, 35).addBox(-0.5F, -1.2F, -6.2F, 1F, 1F, 1F).texOffs(0, 31).addBox(-1F, -8F, -0.5F, 2F, 2F, 2F).texOffs(26, 31).addBox(-0.5F, -7.5F, 1.5F, 1F, 1F, 2F),
                PartPose.offsetAndRotation(0F, -7F, -0.5F, -0.3F, 0F, 0F));
        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(8, 19).addBox(-3.5F, 1F, -1.3F, 7F, 2F, 4F).texOffs(4, 35).addBox(-2.5F, 0F, -1.8F, 1F, 1F, 1F).mirror().texOffs(4, 35).addBox(1.5F, 0F, -1.8F, 1F, 1F, 1F).mirror(false),
                PartPose.offset(0F, -1F, -2.5F));
        PartDefinition leftEar = head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(8, 31).addBox(0F, -1F, -0.5F, 2F, 2F, 1F).texOffs(42, 19).addBox(0F, -2.5F, -0.5F, 8F, 4F, 1F, new CubeDeformation(0.012F)),
                PartPose.offsetAndRotation(3.5F, -3.5F, 0F, 0F, -0.35F, -0.3F));
        PartDefinition rightEar = head.addOrReplaceChild("right_ear", CubeListBuilder.create().mirror().texOffs(8, 31).addBox(-2F, -1F, -0.5F, 2F, 2F, 1F).texOffs(42, 19).addBox(-8F, -2.5F, -0.5F, 8F, 4F, 1F, new CubeDeformation(0.012F)).mirror(false),
                PartPose.offsetAndRotation(-3.5F, -3.5F, 0F, 0F, 0.35F, 0.3F));
        PartDefinition leftArm = torso.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(0, 19).addBox(-1F, -0.5F, -1F, 2F, 5F, 2F),
                PartPose.offsetAndRotation(4.5F, -6F, 0F, -0.45F, 0F, -0.1F));
        PartDefinition leftForearm = leftArm.addOrReplaceChild("left_forearm", CubeListBuilder.create().texOffs(48, 12).addBox(-1F, 0F, -1F, 2F, 5F, 2F).texOffs(30, 19).addBox(-1.5F, 4.5F, -1.5F, 3F, 3F, 3F),
                PartPose.offsetAndRotation(0F, 4F, 0F, -0.25F, 0F, 0F));
        PartDefinition leftKnife = leftForearm.addOrReplaceChild("left_knife", CubeListBuilder.create().texOffs(14, 31).addBox(-0.5F, -0.5F, -0.5F, 1F, 1F, 2F).texOffs(0, 26).addBox(-0.5F, -0.5F, -4.5F, 1F, 1F, 4F),
                PartPose.offset(0F, 6F, -0.5F));
        PartDefinition leftFan = leftForearm.addOrReplaceChild("left_fan", CubeListBuilder.create(),
                PartPose.offset(0F, 6F, -0.5F));
        PartDefinition leftFan0 = leftFan.addOrReplaceChild("left_fan_0", CubeListBuilder.create().texOffs(14, 31).addBox(-0.5F, -0.5F, -1F, 1F, 1F, 2F).texOffs(0, 26).addBox(-0.5F, -0.5F, -5F, 1F, 1F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, -0.6F, 0F));
        PartDefinition leftFan1 = leftFan.addOrReplaceChild("left_fan_1", CubeListBuilder.create().texOffs(14, 31).addBox(-0.5F, -0.5F, -1F, 1F, 1F, 2F).texOffs(0, 26).addBox(-0.5F, -0.5F, -5F, 1F, 1F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, -0.3F, 0F));
        PartDefinition leftFan2 = leftFan.addOrReplaceChild("left_fan_2", CubeListBuilder.create().texOffs(14, 31).addBox(-0.5F, -0.5F, -1F, 1F, 1F, 2F).texOffs(0, 26).addBox(-0.5F, -0.5F, -5F, 1F, 1F, 4F),
                PartPose.offset(0F, 0F, 0F));
        PartDefinition leftFan3 = leftFan.addOrReplaceChild("left_fan_3", CubeListBuilder.create().texOffs(14, 31).addBox(-0.5F, -0.5F, -1F, 1F, 1F, 2F).texOffs(0, 26).addBox(-0.5F, -0.5F, -5F, 1F, 1F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.3F, 0F));
        PartDefinition leftFan4 = leftFan.addOrReplaceChild("left_fan_4", CubeListBuilder.create().texOffs(14, 31).addBox(-0.5F, -0.5F, -1F, 1F, 1F, 2F).texOffs(0, 26).addBox(-0.5F, -0.5F, -5F, 1F, 1F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0.6F, 0F));
        PartDefinition rightArm = torso.addOrReplaceChild("right_arm", CubeListBuilder.create().mirror().texOffs(0, 19).addBox(-1F, -0.5F, -1F, 2F, 5F, 2F).mirror(false),
                PartPose.offsetAndRotation(-4.5F, -6F, 0F, -0.45F, 0F, 0.1F));
        PartDefinition rightForearm = rightArm.addOrReplaceChild("right_forearm", CubeListBuilder.create().mirror().texOffs(48, 12).addBox(-1F, 0F, -1F, 2F, 5F, 2F).texOffs(30, 19).addBox(-1.5F, 4.5F, -1.5F, 3F, 3F, 3F).mirror(false),
                PartPose.offsetAndRotation(0F, 4F, 0F, -0.25F, 0F, 0F));
        PartDefinition dagger = rightForearm.addOrReplaceChild("dagger", CubeListBuilder.create().texOffs(46, 26).addBox(-0.5F, -0.5F, -1F, 1F, 1F, 3F).texOffs(50, 31).addBox(-1.5F, -0.5F, -2.5F, 3F, 1F, 1F).texOffs(36, 12).addBox(-0.5F, -1F, -7.5F, 1F, 2F, 5F),
                PartPose.offset(0F, 6F, 0F));
        PartDefinition leftLeg = hips.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(56, 12).addBox(-1F, -0.5F, -1F, 2F, 5F, 2F),
                PartPose.offsetAndRotation(2F, 0.5F, 0F, 0F, 0F, -0.08F));
        PartDefinition leftShin = leftLeg.addOrReplaceChild("left_shin", CubeListBuilder.create().texOffs(54, 26).addBox(-1F, 0F, -1F, 2F, 2F, 2F).texOffs(20, 12).addBox(-1.5F, 1.5128F, -4.5F, 3F, 2F, 5F),
                PartPose.offsetAndRotation(0F, 4F, 0F, 0F, 0F, 0.08F));
        PartDefinition rightLeg = hips.addOrReplaceChild("right_leg", CubeListBuilder.create().mirror().texOffs(56, 12).addBox(-1F, -0.5F, -1F, 2F, 5F, 2F).mirror(false),
                PartPose.offsetAndRotation(-2F, 0.5F, 0F, 0F, 0F, 0.08F));
        PartDefinition rightShin = rightLeg.addOrReplaceChild("right_shin", CubeListBuilder.create().mirror().texOffs(54, 26).addBox(-1F, 0F, -1F, 2F, 2F, 2F).texOffs(20, 12).addBox(-1.5F, 1.5128F, -4.5F, 3F, 2F, 5F).mirror(false),
                PartPose.offsetAndRotation(0F, 4F, 0F, 0F, 0F, -0.08F));
        return LayerDefinition.create(mesh, 64, 64);
    }
}
