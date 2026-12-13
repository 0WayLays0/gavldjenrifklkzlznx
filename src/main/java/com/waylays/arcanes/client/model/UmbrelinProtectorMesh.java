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
 * The Umbrelin Protector's mesh: its parts, their rest pose and their cubes on its 128 x 128 skin. Written by
 * tools/umbrelin_protector_assets.py from the skeleton in tools/umbrelin_protector_rig.py; change those, not this.
 */
@SuppressWarnings("unused")
public final class UmbrelinProtectorMesh {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ArcanesOublies.id("umbrelin_protector"), "main");

    private UmbrelinProtectorMesh() {}

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition hips = root.addOrReplaceChild("hips", CubeListBuilder.create().texOffs(14, 34).addBox(-4F, -1F, -2.5F, 8F, 3F, 5F).texOffs(0, 43).addBox(-4.2F, -0.6F, -2.7F, 8F, 1F, 5F, new CubeDeformation(0.3F)),
                PartPose.offset(0F, 7F, 0F));
        PartDefinition robeFront = hips.addOrReplaceChild("robe_front", CubeListBuilder.create().texOffs(100, 0).addBox(-4F, 0F, -0.5F, 8F, 15F, 1F).texOffs(30, 19).addBox(-4.6F, 0F, -1.4F, 3F, 13F, 1F, new CubeDeformation(0.012F)).texOffs(8, 19).addBox(1.8F, 0F, -1.3F, 3F, 14F, 1F, new CubeDeformation(0.012F)).texOffs(94, 0).addBox(-1F, 0F, -1.2F, 2F, 16F, 1F, new CubeDeformation(0.012F)),
                PartPose.offsetAndRotation(0F, 0F, -2.4F, -0.08F, 0F, 0F));
        PartDefinition robeBack = hips.addOrReplaceChild("robe_back", CubeListBuilder.create().texOffs(74, 0).addBox(-4.5F, 0F, -0.5F, 9F, 16F, 1F).texOffs(118, 0).addBox(-3F, 0F, 0.6F, 3F, 15F, 1F).texOffs(0, 19).addBox(0.6F, 0F, 0.7F, 3F, 14F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 2.4F, 0.1F, 0F, 0F));
        PartDefinition robeLeft = hips.addOrReplaceChild("robe_left", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, 0F, -2.5F, 1F, 14F, 5F),
                PartPose.offsetAndRotation(3.8F, 0F, 0F, 0F, 0F, -0.1F));
        PartDefinition robeRight = hips.addOrReplaceChild("robe_right", CubeListBuilder.create().mirror().texOffs(0, 0).addBox(-0.5F, 0F, -2.5F, 1F, 14F, 5F).mirror(false),
                PartPose.offsetAndRotation(-3.8F, 0F, 0F, 0F, 0F, 0.1F));
        PartDefinition torso = hips.addOrReplaceChild("torso", CubeListBuilder.create().texOffs(48, 0).addBox(-4F, -12F, -2.5F, 8F, 12F, 5F).texOffs(54, 19).addBox(-4.6F, -12.4F, -3F, 9F, 4F, 6F).texOffs(84, 19).addBox(-3F, -11F, -3.2F, 2F, 9F, 1F).texOffs(34, 49).addBox(-4F, -5F, -3.1F, 8F, 1F, 1F, new CubeDeformation(0.012F)),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.12F, 0F, 0F));
        PartDefinition head = torso.addOrReplaceChild("head", CubeListBuilder.create().texOffs(12, 0).addBox(-4.5F, -9F, -4.5F, 9F, 9F, 9F).texOffs(58, 34).addBox(-3.5F, -7.5F, -2.5F, 7F, 7F, 1F).texOffs(94, 19).addBox(-3.6F, -9.8F, -3.8F, 7F, 1F, 8F).texOffs(0, 49).addBox(-4.9F, -9.4F, -5.3F, 10F, 2F, 1F).texOffs(8, 34).addBox(-4.9F, -7.4F, -5.3F, 2F, 8F, 1F).mirror().texOffs(8, 34).addBox(2.9F, -7.4F, -5.3F, 2F, 8F, 1F).mirror(false).texOffs(98, 34).addBox(-2.5F, -8.6F, 4.2F, 5F, 5F, 2F).texOffs(34, 43).addBox(-1.5F, -4.6F, 5.4F, 3F, 4F, 1F).texOffs(40, 34).addBox(-4F, -4F, 4.2F, 8F, 7F, 1F, new CubeDeformation(0.012F)).texOffs(16, 19).addBox(-5.2F, -5F, -2.5F, 1F, 8F, 6F).mirror().texOffs(16, 19).addBox(4.2F, -5F, -2.5F, 1F, 8F, 6F).mirror(false),
                PartPose.offsetAndRotation(0F, -12F, -0.5F, -0.08F, 0F, 0F));
        PartDefinition leftFlame = torso.addOrReplaceChild("left_flame", CubeListBuilder.create(),
                PartPose.offsetAndRotation(5F, -12F, 0.5F, 0F, 0F, -0.25F));
        PartDefinition rightFlame = torso.addOrReplaceChild("right_flame", CubeListBuilder.create(),
                PartPose.offsetAndRotation(-5F, -12F, 0.5F, 0F, 0F, 0.25F));
        PartDefinition leftArm = torso.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(0, 34).addBox(-1.2F, -1F, -1.2F, 2F, 7F, 2F).texOffs(38, 19).addBox(-2F, -2F, -2F, 4F, 8F, 4F, new CubeDeformation(0.012F)).texOffs(82, 34).addBox(-2.3F, -2.4F, -2.3F, 4F, 3F, 4F, new CubeDeformation(0.3F)),
                PartPose.offsetAndRotation(5.6F, -10.5F, 0F, -0.18F, 0F, -0.2F));
        PartDefinition leftForearm = leftArm.addOrReplaceChild("left_forearm", CubeListBuilder.create().texOffs(74, 34).addBox(-1F, 0F, -1F, 2F, 6F, 2F).texOffs(22, 49).addBox(-1.2F, 2F, -1.2F, 2F, 1F, 2F, new CubeDeformation(0.212F)).texOffs(46, 43).addBox(-1.3F, 5.6F, -1.3F, 3F, 2F, 2F).texOffs(114, 43).addBox(-1.4F, 7.4F, -1.6F, 1F, 3F, 1F).texOffs(42, 43).addBox(-0.2F, 7.6F, -1.7F, 1F, 4F, 1F).texOffs(114, 43).addBox(1F, 7.4F, -1.6F, 1F, 3F, 1F).texOffs(30, 49).addBox(-1.6F, 6.4F, -0.2F, 1F, 2F, 1F),
                PartPose.offsetAndRotation(0F, 6.5F, 0F, -0.55F, 0F, 0.12F));
        PartDefinition leftBlade = leftForearm.addOrReplaceChild("left_blade", CubeListBuilder.create().texOffs(26, 43).addBox(-0.6F, -1.2F, -1.2F, 2F, 3F, 2F).texOffs(102, 43).addBox(0F, -2F, -0.5F, 2F, 3F, 1F).texOffs(86, 43).addBox(0.3F, 0.4F, -0.5F, 3F, 3F, 1F, new CubeDeformation(0.012F)).texOffs(56, 43).addBox(0.8F, 2.8F, -0.5F, 4F, 3F, 1F).texOffs(66, 43).addBox(1.4F, 5.2F, -0.5F, 4F, 3F, 1F, new CubeDeformation(0.012F)).texOffs(76, 43).addBox(2F, 7.6F, -0.5F, 4F, 3F, 1F).texOffs(94, 43).addBox(2.6F, 10F, -0.5F, 3F, 3F, 1F, new CubeDeformation(0.012F)).texOffs(108, 43).addBox(3F, 12.4F, -0.5F, 2F, 3F, 1F).texOffs(118, 43).addBox(3.1F, 14.8F, -0.5F, 1F, 3F, 1F, new CubeDeformation(0.012F)).texOffs(90, 19).addBox(-0.2F, 0F, -0.5F, 1F, 9F, 1F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(1.3F, 1.5F, 0F, 0F, 0F, 0.12F));
        PartDefinition rightArm = torso.addOrReplaceChild("right_arm", CubeListBuilder.create().mirror().texOffs(0, 34).addBox(-0.8F, -1F, -1.2F, 2F, 7F, 2F).texOffs(38, 19).addBox(-2F, -2F, -2F, 4F, 8F, 4F, new CubeDeformation(0.012F)).texOffs(82, 34).addBox(-1.7F, -2.4F, -2.3F, 4F, 3F, 4F, new CubeDeformation(0.3F)).mirror(false),
                PartPose.offsetAndRotation(-5.6F, -10.5F, 0F, -0.18F, 0F, 0.2F));
        PartDefinition rightForearm = rightArm.addOrReplaceChild("right_forearm", CubeListBuilder.create().mirror().texOffs(74, 34).addBox(-1F, 0F, -1F, 2F, 6F, 2F).texOffs(22, 49).addBox(-0.8F, 2F, -1.2F, 2F, 1F, 2F, new CubeDeformation(0.212F)).texOffs(46, 43).addBox(-1.7F, 5.6F, -1.3F, 3F, 2F, 2F).texOffs(114, 43).addBox(0.4F, 7.4F, -1.6F, 1F, 3F, 1F).texOffs(42, 43).addBox(-0.8F, 7.6F, -1.7F, 1F, 4F, 1F).texOffs(114, 43).addBox(-2F, 7.4F, -1.6F, 1F, 3F, 1F).texOffs(30, 49).addBox(0.6F, 6.4F, -0.2F, 1F, 2F, 1F).mirror(false),
                PartPose.offsetAndRotation(0F, 6.5F, 0F, -0.55F, 0F, -0.12F));
        PartDefinition rightBlade = rightForearm.addOrReplaceChild("right_blade", CubeListBuilder.create().mirror().texOffs(26, 43).addBox(-1.4F, -1.2F, -1.2F, 2F, 3F, 2F).texOffs(102, 43).addBox(-2F, -2F, -0.5F, 2F, 3F, 1F).texOffs(86, 43).addBox(-3.3F, 0.4F, -0.5F, 3F, 3F, 1F, new CubeDeformation(0.012F)).texOffs(56, 43).addBox(-4.8F, 2.8F, -0.5F, 4F, 3F, 1F).texOffs(66, 43).addBox(-5.4F, 5.2F, -0.5F, 4F, 3F, 1F, new CubeDeformation(0.012F)).texOffs(76, 43).addBox(-6F, 7.6F, -0.5F, 4F, 3F, 1F).texOffs(94, 43).addBox(-5.6F, 10F, -0.5F, 3F, 3F, 1F, new CubeDeformation(0.012F)).texOffs(108, 43).addBox(-5F, 12.4F, -0.5F, 2F, 3F, 1F).texOffs(118, 43).addBox(-4.1F, 14.8F, -0.5F, 1F, 3F, 1F, new CubeDeformation(0.012F)).texOffs(90, 19).addBox(-0.8F, 0F, -0.5F, 1F, 9F, 1F, new CubeDeformation(0.15F)).mirror(false),
                PartPose.offsetAndRotation(-1.3F, 1.5F, 0F, 0F, 0F, -0.12F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
