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
        PartDefinition hips = root.addOrReplaceChild("hips", CubeListBuilder.create().texOffs(0, 35).addBox(-4F, -1F, -2.5F, 8F, 3F, 5F).texOffs(88, 35).addBox(-4.2F, -0.6F, -2.7F, 8F, 1F, 5F, new CubeDeformation(0.3F)),
                PartPose.offset(0F, 7F, 0F));
        PartDefinition robeFront = hips.addOrReplaceChild("robe_front", CubeListBuilder.create().texOffs(100, 0).addBox(-4F, 0F, -0.5F, 8F, 15F, 1F).texOffs(36, 19).addBox(-4.6F, 0F, -1.4F, 3F, 13F, 1F).texOffs(28, 19).addBox(1.8F, 0F, -1.3F, 3F, 14F, 1F).texOffs(94, 0).addBox(-1F, 0F, -1.2F, 2F, 16F, 1F),
                PartPose.offsetAndRotation(0F, 0F, -2.4F, -0.08F, 0F, 0F));
        PartDefinition robeBack = hips.addOrReplaceChild("robe_back", CubeListBuilder.create().texOffs(74, 0).addBox(-4.5F, 0F, -0.5F, 9F, 16F, 1F).texOffs(12, 19).addBox(-3F, 0F, 0.6F, 3F, 15F, 1F).texOffs(20, 19).addBox(0.6F, 0F, 0.7F, 3F, 14F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 2.4F, 0.1F, 0F, 0F));
        PartDefinition robeLeft = hips.addOrReplaceChild("robe_left", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, 0F, -2.5F, 1F, 14F, 5F),
                PartPose.offsetAndRotation(3.8F, 0F, 0F, 0F, 0F, -0.1F));
        PartDefinition robeRight = hips.addOrReplaceChild("robe_right", CubeListBuilder.create().mirror().texOffs(0, 0).addBox(-0.5F, 0F, -2.5F, 1F, 14F, 5F).mirror(false),
                PartPose.offsetAndRotation(-3.8F, 0F, 0F, 0F, 0F, 0.1F));
        PartDefinition torso = hips.addOrReplaceChild("torso", CubeListBuilder.create().texOffs(48, 0).addBox(-4F, -12F, -2.5F, 8F, 12F, 5F).texOffs(64, 19).addBox(-4.6F, -12.4F, -3F, 9F, 4F, 6F).texOffs(106, 19).addBox(-3F, -11F, -3.2F, 2F, 9F, 1F).texOffs(0, 43).addBox(-4F, -5F, -3.1F, 8F, 1F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.12F, 0F, 0F));
        PartDefinition head = torso.addOrReplaceChild("head", CubeListBuilder.create().texOffs(12, 0).addBox(-4.5F, -9F, -4.5F, 9F, 9F, 9F).texOffs(26, 35).addBox(-3F, -10.5F, -2F, 6F, 2F, 6F).texOffs(50, 35).addBox(-2F, -8F, 4.2F, 4F, 6F, 2F),
                PartPose.offsetAndRotation(0F, -12F, -0.5F, -0.08F, 0F, 0F));
        PartDefinition leftFlame = torso.addOrReplaceChild("left_flame", CubeListBuilder.create().texOffs(112, 19).addBox(-2F, -8F, -1F, 4F, 8F, 1F).texOffs(56, 19).addBox(-1.5F, -10F, 0.2F, 3F, 10F, 1F).texOffs(78, 35).addBox(-2.5F, -6F, 0.9F, 4F, 6F, 1F),
                PartPose.offsetAndRotation(5F, -12F, 0.5F, 0F, 0F, -0.25F));
        PartDefinition rightFlame = torso.addOrReplaceChild("right_flame", CubeListBuilder.create().mirror().texOffs(112, 19).addBox(-2F, -8F, -1F, 4F, 8F, 1F).texOffs(56, 19).addBox(-1.5F, -10F, 0.2F, 3F, 10F, 1F).texOffs(78, 35).addBox(-1.5F, -6F, 0.9F, 4F, 6F, 1F).mirror(false),
                PartPose.offsetAndRotation(-5F, -12F, 0.5F, 0F, 0F, 0.25F));
        PartDefinition leftArm = torso.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(44, 19).addBox(-1.5F, -1F, -1.5F, 3F, 8F, 3F).texOffs(62, 35).addBox(-2.2F, -2F, -2.2F, 4F, 3F, 4F),
                PartPose.offsetAndRotation(6F, -10.5F, 0F, -0.15F, 0F, -0.45F));
        PartDefinition leftForearm = leftArm.addOrReplaceChild("left_forearm", CubeListBuilder.create().texOffs(94, 19).addBox(-1.5F, 0F, -1.5F, 3F, 7F, 3F).texOffs(114, 35).addBox(-1.8F, 6.5F, -1.8F, 3F, 3F, 3F),
                PartPose.offsetAndRotation(0F, 7F, 0F, -0.4F, 0F, 0.25F));
        PartDefinition leftBlade = leftForearm.addOrReplaceChild("left_blade", CubeListBuilder.create().texOffs(0, 19).addBox(0F, -3F, -0.5F, 5F, 15F, 1F),
                PartPose.offset(1.6F, 2F, 0F));
        PartDefinition rightArm = torso.addOrReplaceChild("right_arm", CubeListBuilder.create().mirror().texOffs(44, 19).addBox(-1.5F, -1F, -1.5F, 3F, 8F, 3F).texOffs(62, 35).addBox(-1.8F, -2F, -2.2F, 4F, 3F, 4F).mirror(false),
                PartPose.offsetAndRotation(-6F, -10.5F, 0F, -0.15F, 0F, 0.45F));
        PartDefinition rightForearm = rightArm.addOrReplaceChild("right_forearm", CubeListBuilder.create().mirror().texOffs(94, 19).addBox(-1.5F, 0F, -1.5F, 3F, 7F, 3F).texOffs(114, 35).addBox(-1.2F, 6.5F, -1.8F, 3F, 3F, 3F).mirror(false),
                PartPose.offsetAndRotation(0F, 7F, 0F, -0.4F, 0F, -0.25F));
        PartDefinition rightBlade = rightForearm.addOrReplaceChild("right_blade", CubeListBuilder.create().mirror().texOffs(0, 19).addBox(-5F, -3F, -0.5F, 5F, 15F, 1F).mirror(false),
                PartPose.offset(-1.6F, 2F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
