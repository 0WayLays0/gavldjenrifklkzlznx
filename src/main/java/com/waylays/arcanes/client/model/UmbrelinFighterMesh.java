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
        PartDefinition hips = root.addOrReplaceChild("hips", CubeListBuilder.create().texOffs(64, 53).addBox(-4.5F, -1F, -2.5F, 9F, 3F, 5F).texOffs(0, 53).addBox(-4.8F, -1.2F, -2.9F, 10F, 2F, 6F).texOffs(32, 53).addBox(-5.1F, 0.6F, -3.1F, 10F, 2F, 6F, new CubeDeformation(0.15F)),
                PartPose.offset(0F, 9F, 0F));
        PartDefinition tabardFront = hips.addOrReplaceChild("tabard_front", CubeListBuilder.create().texOffs(66, 26).addBox(-3F, 0F, -0.5F, 6F, 11F, 1F),
                PartPose.offsetAndRotation(0F, 0.5F, -2.6F, -0.04F, 0F, 0F));
        PartDefinition tabardBack = hips.addOrReplaceChild("tabard_back", CubeListBuilder.create().texOffs(34, 26).addBox(-3.5F, 0F, -0.5F, 7F, 12F, 1F),
                PartPose.offsetAndRotation(0F, 0.5F, 2.6F, 0.06F, 0F, 0F));
        PartDefinition torso = hips.addOrReplaceChild("torso", CubeListBuilder.create().texOffs(0, 26).addBox(-4F, -13F, -2F, 8F, 13F, 4F).texOffs(74, 43).addBox(-4.6F, -13.2F, -2.8F, 9F, 3F, 6F).texOffs(0, 76).addBox(-3F, -14.4F, -1.8F, 6F, 2F, 4F).texOffs(44, 82).addBox(-4.6F, -11.6F, -2.7F, 3F, 1F, 2F, new CubeDeformation(0.012F)).texOffs(54, 82).addBox(-4.6F, -9.3F, -2.7F, 3F, 1F, 2F).texOffs(64, 82).addBox(-4.6F, -7F, -2.7F, 3F, 1F, 2F).texOffs(74, 82).addBox(-4.6F, -4.7F, -2.7F, 3F, 1F, 2F).mirror().texOffs(44, 82).addBox(1.6F, -11.6F, -2.7F, 3F, 1F, 2F).texOffs(54, 82).addBox(1.6F, -9.3F, -2.7F, 3F, 1F, 2F).texOffs(64, 82).addBox(1.6F, -7F, -2.7F, 3F, 1F, 2F).texOffs(74, 82).addBox(1.6F, -4.7F, -2.7F, 3F, 1F, 2F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.06F, 0F, 0F));
        PartDefinition cape = torso.addOrReplaceChild("cape", CubeListBuilder.create().texOffs(52, 0).addBox(-5F, 0F, -0.5F, 10F, 19F, 1F).texOffs(24, 26).addBox(-5.8F, 1F, 0.7F, 4F, 16F, 1F).texOffs(74, 0).addBox(1.8F, 1F, 0.7F, 4F, 17F, 1F),
                PartPose.offsetAndRotation(0F, -12.5F, 3F, 0.12F, 0F, 0F));
        PartDefinition head = torso.addOrReplaceChild("head", CubeListBuilder.create().texOffs(84, 0).addBox(-4F, -9F, -4F, 8F, 9F, 8F).texOffs(18, 69).addBox(-3.5F, -7.5F, -4.6F, 7F, 6F, 1F).texOffs(0, 85).addBox(-4.4F, -8.6F, -4.6F, 9F, 1F, 1F).texOffs(0, 82).addBox(-4.4F, -1.6F, -4.7F, 9F, 2F, 1F).texOffs(0, 43).addBox(-4.5F, -9.6F, -4.5F, 9F, 1F, 9F).texOffs(104, 43).addBox(-0.5F, -10.4F, -4.2F, 1F, 1F, 8F).texOffs(64, 69).addBox(-3.5F, -7.5F, -5.4F, 1F, 6F, 1F, new CubeDeformation(0.012F)).texOffs(68, 69).addBox(-2F, -7.5F, -5.4F, 1F, 6F, 1F, new CubeDeformation(0.012F)).texOffs(72, 69).addBox(-0.5F, -7.5F, -5.4F, 1F, 6F, 1F, new CubeDeformation(0.012F)).texOffs(76, 69).addBox(1F, -7.5F, -5.4F, 1F, 6F, 1F, new CubeDeformation(0.012F)).texOffs(80, 69).addBox(2.5F, -7.5F, -5.4F, 1F, 6F, 1F, new CubeDeformation(0.012F)).texOffs(72, 61).addBox(-4.6F, -6F, -4.4F, 1F, 5F, 3F).mirror().texOffs(72, 61).addBox(3.6F, -6F, -4.4F, 1F, 5F, 3F, new CubeDeformation(0.012F)).mirror(false).texOffs(52, 69).addBox(-2.5F, -15.6F, -4.5F, 2F, 6F, 1F).texOffs(58, 69).addBox(0.5F, -15.6F, -4.5F, 2F, 6F, 1F).texOffs(62, 76).addBox(-4.5F, -13.6F, -4.5F, 1F, 4F, 1F).texOffs(66, 76).addBox(3.5F, -13.6F, -4.5F, 1F, 4F, 1F).texOffs(106, 76).addBox(-4.5F, -12.6F, -1F, 1F, 3F, 1F).texOffs(110, 76).addBox(3.5F, -12.6F, -1F, 1F, 3F, 1F).texOffs(70, 76).addBox(-4.5F, -13.6F, 2.5F, 1F, 4F, 1F).texOffs(74, 76).addBox(3.5F, -13.6F, 2.5F, 1F, 4F, 1F).texOffs(86, 76).addBox(-1.5F, -12.6F, 3.5F, 3F, 3F, 1F).texOffs(44, 85).addBox(-2F, -16.6F, -4.5F, 1F, 1F, 1F).texOffs(48, 85).addBox(1F, -16.6F, -4.5F, 1F, 1F, 1F),
                PartPose.offsetAndRotation(0F, -13F, -0.5F, -0.06F, 0F, 0F));
        PartDefinition leftFlame = torso.addOrReplaceChild("left_flame", CubeListBuilder.create().texOffs(80, 61).addBox(-1.5F, -7F, -1F, 3F, 7F, 1F).texOffs(68, 43).addBox(-1F, -9F, 0.2F, 2F, 9F, 1F),
                PartPose.offsetAndRotation(5F, -13.5F, 0.5F, 0F, 0F, -0.15F));
        PartDefinition rightFlame = torso.addOrReplaceChild("right_flame", CubeListBuilder.create().mirror().texOffs(80, 61).addBox(-1.5F, -7F, -1F, 3F, 7F, 1F).texOffs(68, 43).addBox(-1F, -9F, 0.2F, 2F, 9F, 1F).mirror(false),
                PartPose.offsetAndRotation(-5F, -13.5F, 0.5F, 0F, 0F, 0.15F));
        PartDefinition leftArm = torso.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(80, 26).addBox(-1.8F, -1F, -1.8F, 4F, 7F, 4F).texOffs(26, 61).addBox(-2.6F, -3.2F, -3F, 6F, 2F, 6F).texOffs(92, 53).addBox(-2.2F, -1.4F, -3.2F, 7F, 2F, 6F, new CubeDeformation(0.05F)).texOffs(0, 61).addBox(-1.6F, 0.4F, -3.2F, 7F, 2F, 6F, new CubeDeformation(0.1F)).texOffs(102, 76).addBox(2.6F, -6.2F, -0.5F, 1F, 3F, 1F).texOffs(124, 82).addBox(0.6F, -5.4F, -1.8F, 1F, 2F, 1F).texOffs(0, 69).addBox(-2.2F, 4.6F, -2.4F, 4F, 2F, 5F),
                PartPose.offsetAndRotation(6.5F, -11.5F, 0F, -0.1F, 0F, -0.12F));
        PartDefinition leftForearm = leftArm.addOrReplaceChild("left_forearm", CubeListBuilder.create().texOffs(36, 43).addBox(-2F, 0F, -2F, 4F, 6F, 4F).texOffs(94, 61).addBox(-2.4F, 0F, -2.4F, 5F, 2F, 5F, new CubeDeformation(0.012F)).texOffs(20, 76).addBox(-2.2F, 5F, -2.2F, 4F, 2F, 4F),
                PartPose.offsetAndRotation(0F, 6F, 0F, -0.3F, 0F, 0F));
        PartDefinition rightArm = torso.addOrReplaceChild("right_arm", CubeListBuilder.create().mirror().texOffs(80, 26).addBox(-2.2F, -1F, -1.8F, 4F, 7F, 4F).texOffs(26, 61).addBox(-3.4F, -3.2F, -3F, 6F, 2F, 6F).texOffs(92, 53).addBox(-4.8F, -1.4F, -3.2F, 7F, 2F, 6F, new CubeDeformation(0.05F)).texOffs(0, 61).addBox(-5.4F, 0.4F, -3.2F, 7F, 2F, 6F, new CubeDeformation(0.1F)).texOffs(102, 76).addBox(-3.6F, -6.2F, -0.5F, 1F, 3F, 1F).texOffs(124, 82).addBox(-1.6F, -5.4F, -1.8F, 1F, 2F, 1F).texOffs(0, 69).addBox(-1.8F, 4.6F, -2.4F, 4F, 2F, 5F).mirror(false),
                PartPose.offsetAndRotation(-6.5F, -11.5F, 0F, -0.55F, 0F, 0.1F));
        PartDefinition rightForearm = rightArm.addOrReplaceChild("right_forearm", CubeListBuilder.create().mirror().texOffs(36, 43).addBox(-2F, 0F, -2F, 4F, 6F, 4F).texOffs(94, 61).addBox(-2.6F, 0F, -2.4F, 5F, 2F, 5F, new CubeDeformation(0.012F)).texOffs(20, 76).addBox(-1.8F, 5F, -2.2F, 4F, 2F, 4F).mirror(false),
                PartPose.offsetAndRotation(0F, 6F, 0F, -0.75F, 0F, 0F));
        PartDefinition glaive = rightForearm.addOrReplaceChild("glaive", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, -0.5F, -16F, 1F, 1F, 25F).texOffs(78, 76).addBox(-1F, -1F, 8F, 2F, 2F, 2F).texOffs(74, 43).addBox(-1F, -1F, -17F, 2F, 2F, 2F).texOffs(46, 69).addBox(-1F, -3F, -18F, 2F, 6F, 1F).texOffs(20, 85).addBox(-1.5F, -0.5F, -18F, 3F, 1F, 1F, new CubeDeformation(0.05F)).texOffs(84, 82).addBox(-0.5F, 1F, -21F, 1F, 1F, 2F).texOffs(32, 85).addBox(-0.5F, 2F, -20F, 1F, 1F, 1F).texOffs(94, 76).addBox(-0.5F, -2F, -19F, 1F, 3F, 1F).texOffs(36, 85).addBox(-0.5F, 0F, -19F, 1F, 1F, 1F, new CubeDeformation(0.2F)).texOffs(36, 76).addBox(-0.5F, -3F, -21F, 1F, 4F, 2F).texOffs(90, 82).addBox(-0.5F, 0F, -21F, 1F, 1F, 2F, new CubeDeformation(0.212F)).texOffs(34, 69).addBox(-0.5F, -4F, -23F, 1F, 5F, 2F).texOffs(96, 82).addBox(-0.5F, 0F, -23F, 1F, 1F, 2F, new CubeDeformation(0.2F)).texOffs(88, 61).addBox(-0.5F, -5F, -25F, 1F, 6F, 2F).texOffs(102, 82).addBox(-0.5F, 0F, -25F, 1F, 1F, 2F, new CubeDeformation(0.212F)).texOffs(40, 69).addBox(-0.5F, -5F, -27F, 1F, 5F, 2F).texOffs(108, 82).addBox(-0.5F, -1F, -27F, 1F, 1F, 2F, new CubeDeformation(0.2F)).texOffs(42, 76).addBox(-0.5F, -5F, -29F, 1F, 4F, 2F).texOffs(114, 82).addBox(-0.5F, -2F, -29F, 1F, 1F, 2F, new CubeDeformation(0.212F)).texOffs(98, 76).addBox(-0.5F, -5F, -30F, 1F, 3F, 1F).texOffs(40, 85).addBox(-0.5F, -3F, -30F, 1F, 1F, 1F, new CubeDeformation(0.2F)).texOffs(120, 82).addBox(-0.5F, -5F, -31F, 1F, 2F, 1F).texOffs(28, 85).addBox(-0.5F, -5F, -32F, 1F, 1F, 1F),
                PartPose.offsetAndRotation(0F, 6.5F, -0.5F, -0.3F, 0F, 0F));
        PartDefinition leftLeg = hips.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(50, 26).addBox(-2.2F, 0F, -2.2F, 4F, 8F, 4F).texOffs(20, 82).addBox(-2.5F, 1F, -2.8F, 5F, 2F, 1F).texOffs(32, 82).addBox(-2.5F, 3.2F, -2.8F, 5F, 2F, 1F).texOffs(48, 76).addBox(-2.6F, 6.4F, -3.2F, 5F, 3F, 2F),
                PartPose.offsetAndRotation(2.4F, 0F, 0F, 0F, 0F, -0.04F));
        PartDefinition leftShin = leftLeg.addOrReplaceChild("left_shin", CubeListBuilder.create().texOffs(52, 43).addBox(-2.2F, 0F, -2.2F, 4F, 6F, 4F).texOffs(84, 69).addBox(-2.5F, 1F, -2.5F, 5F, 1F, 5F).texOffs(104, 69).addBox(-2.5F, 3.4F, -2.5F, 5F, 1F, 5F).texOffs(50, 61).addBox(-2.4F, 5.506F, -4.2F, 5F, 2F, 6F, new CubeDeformation(0.012F)),
                PartPose.offsetAndRotation(0F, 7.5F, 0F, 0F, 0F, 0.04F));
        PartDefinition rightLeg = hips.addOrReplaceChild("right_leg", CubeListBuilder.create().mirror().texOffs(50, 26).addBox(-1.8F, 0F, -2.2F, 4F, 8F, 4F).texOffs(20, 82).addBox(-2.5F, 1F, -2.8F, 5F, 2F, 1F).texOffs(32, 82).addBox(-2.5F, 3.2F, -2.8F, 5F, 2F, 1F).texOffs(48, 76).addBox(-2.4F, 6.4F, -3.2F, 5F, 3F, 2F).mirror(false),
                PartPose.offsetAndRotation(-2.4F, 0F, 0F, 0F, 0F, 0.04F));
        PartDefinition rightShin = rightLeg.addOrReplaceChild("right_shin", CubeListBuilder.create().mirror().texOffs(52, 43).addBox(-1.8F, 0F, -2.2F, 4F, 6F, 4F).texOffs(84, 69).addBox(-2.5F, 1F, -2.5F, 5F, 1F, 5F).texOffs(104, 69).addBox(-2.5F, 3.4F, -2.5F, 5F, 1F, 5F).texOffs(50, 61).addBox(-2.6F, 5.506F, -4.2F, 5F, 2F, 6F, new CubeDeformation(0.012F)).mirror(false),
                PartPose.offsetAndRotation(0F, 7.5F, 0F, 0F, 0F, -0.04F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
