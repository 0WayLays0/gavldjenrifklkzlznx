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
 * The Umbrelin Fighter's mesh: its parts, their rest pose and their cubes on its 128 x 128 skin. Written by
 * tools/umbrelin_fighter_assets.py from the skeleton in tools/umbrelin_fighter_rig.py; change those, not this.
 */
@SuppressWarnings("unused")
public final class UmbrelinFighterMesh {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ArcanesOublies.id("umbrelin_fighter"), "main");

    private UmbrelinFighterMesh() {}

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition hips = root.addOrReplaceChild("hips", CubeListBuilder.create().texOffs(66, 43).addBox(-4.5F, -1F, -2.5F, 9F, 3F, 5F),
                PartPose.offset(0F, 9F, 0F));
        PartDefinition tabardFront = hips.addOrReplaceChild("tabard_front", CubeListBuilder.create().texOffs(114, 26).addBox(-3F, 0F, -0.5F, 6F, 10F, 1F),
                PartPose.offsetAndRotation(0F, 0.5F, -2.6F, -0.04F, 0F, 0F));
        PartDefinition tabardBack = hips.addOrReplaceChild("tabard_back", CubeListBuilder.create().texOffs(66, 26).addBox(-3.5F, 0F, -0.5F, 7F, 11F, 1F),
                PartPose.offsetAndRotation(0F, 0.5F, 2.6F, 0.06F, 0F, 0F));
        PartDefinition torso = hips.addOrReplaceChild("torso", CubeListBuilder.create().texOffs(74, 0).addBox(-4.5F, -13F, -2.5F, 9F, 13F, 5F).texOffs(0, 53).addBox(-4F, -12.5F, -3.2F, 8F, 6F, 1F).texOffs(0, 60).addBox(-3.5F, -6F, -3F, 7F, 2F, 1F).texOffs(18, 53).addBox(-3F, -14F, -2F, 6F, 2F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.06F, 0F, 0F));
        PartDefinition cape = torso.addOrReplaceChild("cape", CubeListBuilder.create().texOffs(52, 0).addBox(-5F, 0F, -0.5F, 10F, 18F, 1F).texOffs(40, 26).addBox(-5.6F, 0F, 0.6F, 3F, 15F, 1F).texOffs(32, 26).addBox(2.6F, 0F, 0.6F, 3F, 16F, 1F),
                PartPose.offsetAndRotation(0F, -12.5F, 3F, 0.12F, 0F, 0F));
        PartDefinition head = torso.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 26).addBox(-4F, -9F, -4F, 8F, 9F, 8F).texOffs(54, 53).addBox(-3.6F, -6F, -4.8F, 7F, 5F, 1F).texOffs(90, 53).addBox(-3.5F, -11.5F, -1F, 1F, 3F, 1F).texOffs(94, 53).addBox(-1.5F, -12.5F, -1F, 1F, 3F, 1F).texOffs(98, 53).addBox(0F, -12.5F, -1F, 1F, 3F, 1F).texOffs(102, 53).addBox(1.5F, -11.5F, -1F, 1F, 3F, 1F).texOffs(106, 53).addBox(3F, -11.5F, -1F, 1F, 3F, 1F),
                PartPose.offsetAndRotation(0F, -13F, -0.5F, -0.06F, 0F, 0F));
        PartDefinition leftFlame = torso.addOrReplaceChild("left_flame", CubeListBuilder.create().texOffs(116, 43).addBox(-1.5F, -7F, -1F, 3F, 7F, 1F).texOffs(56, 43).addBox(-1F, -9F, 0.2F, 2F, 9F, 1F).texOffs(70, 53).addBox(-2.2F, -5F, 0.8F, 3F, 5F, 1F),
                PartPose.offsetAndRotation(5F, -13.5F, 0.5F, 0F, 0F, -0.15F));
        PartDefinition rightFlame = torso.addOrReplaceChild("right_flame", CubeListBuilder.create().mirror().texOffs(116, 43).addBox(-1.5F, -7F, -1F, 3F, 7F, 1F).texOffs(56, 43).addBox(-1F, -9F, 0.2F, 2F, 9F, 1F).texOffs(70, 53).addBox(-0.8F, -5F, 0.8F, 3F, 5F, 1F).mirror(false),
                PartPose.offsetAndRotation(-5F, -13.5F, 0.5F, 0F, 0F, 0.15F));
        PartDefinition leftArm = torso.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(98, 26).addBox(-2F, -1F, -2F, 4F, 7F, 4F).texOffs(0, 43).addBox(-3F, -2.6F, -3F, 6F, 4F, 6F).texOffs(110, 53).addBox(1.6F, -4.4F, -0.5F, 1F, 3F, 1F).texOffs(20, 60).addBox(0.2F, -4F, -1.8F, 1F, 2F, 1F),
                PartPose.offsetAndRotation(6.5F, -11.5F, 0F, -0.1F, 0F, -0.12F));
        PartDefinition leftForearm = leftArm.addOrReplaceChild("left_forearm", CubeListBuilder.create().texOffs(24, 43).addBox(-2F, 0F, -2F, 4F, 6F, 4F, new CubeDeformation(0.2F)).texOffs(38, 53).addBox(-2.2F, 5F, -2.4F, 4F, 2F, 4F),
                PartPose.offsetAndRotation(0F, 6F, 0F, -0.3F, 0F, 0F));
        PartDefinition rightArm = torso.addOrReplaceChild("right_arm", CubeListBuilder.create().mirror().texOffs(98, 26).addBox(-2F, -1F, -2F, 4F, 7F, 4F).texOffs(0, 43).addBox(-3F, -2.6F, -3F, 6F, 4F, 6F).texOffs(110, 53).addBox(-2.6F, -4.4F, -0.5F, 1F, 3F, 1F).texOffs(20, 60).addBox(-1.2F, -4F, -1.8F, 1F, 2F, 1F).mirror(false),
                PartPose.offsetAndRotation(-6.5F, -11.5F, 0F, -0.55F, 0F, 0.1F));
        PartDefinition rightForearm = rightArm.addOrReplaceChild("right_forearm", CubeListBuilder.create().mirror().texOffs(24, 43).addBox(-2F, 0F, -2F, 4F, 6F, 4F, new CubeDeformation(0.2F)).texOffs(38, 53).addBox(-1.8F, 5F, -2.4F, 4F, 2F, 4F).mirror(false),
                PartPose.offsetAndRotation(0F, 6F, 0F, -0.75F, 0F, 0F));
        PartDefinition glaive = rightForearm.addOrReplaceChild("glaive", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, -0.5F, -16F, 1F, 1F, 25F).texOffs(48, 26).addBox(-0.6F, -3.5F, -24F, 1F, 6F, 8F).texOffs(62, 43).addBox(-0.6F, -4F, -16.6F, 1F, 8F, 1F).texOffs(16, 60).addBox(-0.6F, 2.5F, -18F, 1F, 2F, 1F),
                PartPose.offsetAndRotation(0F, 6.5F, -0.5F, -0.3F, 0F, 0F));
        PartDefinition leftLeg = hips.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(82, 26).addBox(-2.2F, 0F, -2.2F, 4F, 8F, 4F, new CubeDeformation(0.2F)).texOffs(78, 53).addBox(-2.4F, 6F, -3.2F, 5F, 3F, 1F),
                PartPose.offsetAndRotation(2.4F, 0F, 0F, 0F, 0F, -0.04F));
        PartDefinition leftShin = leftLeg.addOrReplaceChild("left_shin", CubeListBuilder.create().texOffs(40, 43).addBox(-2.2F, 0F, -2.2F, 4F, 6F, 4F, new CubeDeformation(0.2F)).texOffs(94, 43).addBox(-2.4F, 5.506F, -4.2F, 5F, 2F, 6F),
                PartPose.offsetAndRotation(0F, 7.5F, 0F, 0F, 0F, 0.04F));
        PartDefinition rightLeg = hips.addOrReplaceChild("right_leg", CubeListBuilder.create().mirror().texOffs(82, 26).addBox(-1.8F, 0F, -2.2F, 4F, 8F, 4F, new CubeDeformation(0.2F)).texOffs(78, 53).addBox(-2.6F, 6F, -3.2F, 5F, 3F, 1F).mirror(false),
                PartPose.offsetAndRotation(-2.4F, 0F, 0F, 0F, 0F, 0.04F));
        PartDefinition rightShin = rightLeg.addOrReplaceChild("right_shin", CubeListBuilder.create().mirror().texOffs(40, 43).addBox(-1.8F, 0F, -2.2F, 4F, 6F, 4F, new CubeDeformation(0.2F)).texOffs(94, 43).addBox(-2.6F, 5.506F, -4.2F, 5F, 2F, 6F).mirror(false),
                PartPose.offsetAndRotation(0F, 7.5F, 0F, 0F, 0F, -0.04F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
