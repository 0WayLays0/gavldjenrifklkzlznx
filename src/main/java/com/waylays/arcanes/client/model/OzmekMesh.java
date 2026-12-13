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
 * Ozmek's mesh: its parts, their rest pose and their cubes on its 64 x 64 skin. Written by tools/ozmek_assets.py from
 * the skeleton in tools/ozmek_rig.py; change those, not this.
 */
@SuppressWarnings("unused")
public final class OzmekMesh {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ArcanesOublies.id("ozmek"), "main");

    private OzmekMesh() {}

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition hips = root.addOrReplaceChild("hips", CubeListBuilder.create().texOffs(80, 35).addBox(-4F, -1F, -2F, 8F, 3F, 4F).texOffs(56, 43).addBox(-4F, -1.2F, -2F, 8F, 2F, 4F, new CubeDeformation(0.35F)).texOffs(28, 60).addBox(-3.8F, 0.6F, -3F, 2F, 2F, 1F).texOffs(62, 56).addBox(1.6F, 0.8F, -2.9F, 1F, 3F, 1F).texOffs(62, 56).addBox(2.8F, 0.8F, -2.9F, 1F, 3F, 1F),
                PartPose.offset(0F, 10F, 0F));
        PartDefinition skirtFront = hips.addOrReplaceChild("skirt_front", CubeListBuilder.create().texOffs(98, 43).addBox(-4F, 0F, -0.5F, 8F, 5F, 1F).texOffs(0, 56).addBox(-4.5F, 4.2F, -1F, 9F, 2F, 2F).texOffs(32, 35).addBox(-4.4F, 0F, -1.2F, 3F, 7F, 1F, new CubeDeformation(0.012F)).texOffs(82, 26).addBox(-1.2F, 0F, -1.5F, 3F, 8F, 1F).texOffs(40, 35).addBox(1.8F, 0F, -1.2F, 3F, 7F, 1F, new CubeDeformation(0.012F)).texOffs(104, 56).addBox(-4.8F, 5.6F, -1.8F, 10F, 2F, 1F),
                PartPose.offset(0F, 0.5F, -2.3F));
        PartDefinition skirtBack = hips.addOrReplaceChild("skirt_back", CubeListBuilder.create().texOffs(80, 43).addBox(-4F, 0F, -0.5F, 8F, 5F, 1F).texOffs(0, 56).addBox(-4.5F, 4.2F, -1F, 9F, 2F, 2F).texOffs(16, 35).addBox(-4.4F, 0F, 0.4F, 3F, 7F, 1F, new CubeDeformation(0.012F)).texOffs(74, 26).addBox(-1.2F, 0F, 0.1F, 3F, 8F, 1F, new CubeDeformation(0.012F)).texOffs(24, 35).addBox(1.8F, 0F, 0.4F, 3F, 7F, 1F, new CubeDeformation(0.024F)).texOffs(82, 56).addBox(-4.8F, 5.6F, -0.2F, 10F, 2F, 1F),
                PartPose.offset(0F, 0.5F, 2.3F));
        PartDefinition feathers = hips.addOrReplaceChild("feathers", CubeListBuilder.create().texOffs(90, 26).addBox(-0.5F, 0F, -1F, 1F, 7F, 2F).texOffs(48, 35).addBox(-0.5F, 1F, 1F, 1F, 6F, 2F).texOffs(84, 50).addBox(-0.8F, -0.4F, -1.2F, 2F, 2F, 3F).texOffs(54, 35).addBox(-0.6F, 2F, 2.6F, 1F, 6F, 2F),
                PartPose.offsetAndRotation(4.3F, 0.5F, 0.5F, 0F, 0F, -0.08F));
        PartDefinition torso = hips.addOrReplaceChild("torso", CubeListBuilder.create().texOffs(32, 0).addBox(-4F, -12F, -2F, 8F, 12F, 4F).texOffs(54, 56).addBox(-3.6F, -10.4F, -2.6F, 3F, 3F, 1F).mirror().texOffs(54, 56).addBox(0.6F, -10.4F, -2.6F, 3F, 3F, 1F).mirror(false).texOffs(16, 50).addBox(-1.5F, -6.6F, -2.4F, 3F, 5F, 1F).texOffs(22, 56).addBox(-3F, -12.8F, -1.2F, 6F, 1F, 3F).texOffs(46, 60).addBox(-3.5F, -11.6F, -2.7F, 7F, 1F, 1F).texOffs(22, 60).addBox(-1F, -10.6F, -3F, 2F, 2F, 1F).texOffs(34, 60).addBox(-2.4F, -10.4F, -2.9F, 1F, 2F, 1F, new CubeDeformation(0.012F)).mirror().texOffs(34, 60).addBox(1.4F, -10.4F, -2.9F, 1F, 2F, 1F, new CubeDeformation(0.012F)).mirror(false).texOffs(56, 0).addBox(-4.4F, -12.2F, -2.4F, 2F, 13F, 1F).texOffs(94, 50).addBox(-0.5F, -9F, -3.4F, 1F, 4F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.08F, 0.06F, 0F));
        PartDefinition head = torso.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4F, -8F, -4F, 8F, 8F, 8F).texOffs(16, 60).addBox(-1F, -4F, -4.8F, 2F, 2F, 1F).texOffs(62, 60).addBox(-3F, -1.2F, -4.3F, 6F, 1F, 1F).texOffs(78, 0).addBox(-4F, -8F, -4F, 8F, 2F, 8F, new CubeDeformation(0.25F)).texOffs(108, 26).addBox(-4.2F, -8.45F, -4.3F, 1F, 1F, 7F).texOffs(104, 16).addBox(-3.2F, -8.85F, -4.5F, 1F, 1F, 8F).texOffs(0, 16).addBox(-2.2F, -8.65F, -4.2F, 1F, 1F, 9F).texOffs(20, 16).addBox(-1.2F, -9.05F, -4.6F, 1F, 1F, 9F).texOffs(40, 16).addBox(-0.2F, -8.75F, -4.4F, 1F, 1F, 9F).texOffs(60, 16).addBox(0.8F, -9.1F, -4.6F, 1F, 1F, 9F).texOffs(80, 16).addBox(1.8F, -8.6F, -4.3F, 1F, 1F, 9F).texOffs(0, 26).addBox(2.8F, -8.9F, -4.5F, 1F, 1F, 8F).texOffs(0, 35).addBox(3.6F, -8.5F, -4.2F, 1F, 1F, 7F).texOffs(114, 50).addBox(-4.2F, -8.1F, -4.9F, 1F, 4F, 1F, new CubeDeformation(0.012F)).texOffs(70, 56).addBox(-3.1F, -8.1F, -4.6F, 1F, 3F, 1F).texOffs(38, 60).addBox(-2F, -8.1F, -4.9F, 1F, 2F, 1F).texOffs(74, 56).addBox(-0.9F, -8.1F, -4.6F, 1F, 3F, 1F, new CubeDeformation(0.012F)).texOffs(42, 60).addBox(0.2F, -8.1F, -4.9F, 1F, 2F, 1F).texOffs(98, 50).addBox(1.3F, -8.1F, -4.6F, 1F, 4F, 1F).texOffs(78, 56).addBox(2.4F, -8.1F, -4.9F, 1F, 3F, 1F).texOffs(102, 50).addBox(3.4F, -8.1F, -4.6F, 1F, 4F, 1F).texOffs(36, 50).addBox(-4.7F, -8F, -3.4F, 1F, 5F, 1F, new CubeDeformation(0.012F)).texOffs(40, 50).addBox(3.7F, -8F, -3.4F, 1F, 5F, 1F, new CubeDeformation(0.012F)).texOffs(28, 43).addBox(-4.7F, -8F, -2.2F, 1F, 6F, 1F, new CubeDeformation(0.012F)).texOffs(32, 43).addBox(3.7F, -8F, -2.2F, 1F, 6F, 1F, new CubeDeformation(0.012F)).texOffs(44, 50).addBox(-4.7F, -8F, -1F, 1F, 5F, 1F, new CubeDeformation(0.012F)).texOffs(48, 50).addBox(3.7F, -8F, -1F, 1F, 5F, 1F, new CubeDeformation(0.012F)).texOffs(36, 43).addBox(-4.7F, -8F, 0.2F, 1F, 6F, 1F, new CubeDeformation(0.012F)).texOffs(40, 43).addBox(3.7F, -8F, 0.2F, 1F, 6F, 1F, new CubeDeformation(0.012F)).texOffs(52, 50).addBox(-4.7F, -8F, 1.4F, 1F, 5F, 1F, new CubeDeformation(0.012F)).texOffs(56, 50).addBox(3.7F, -8F, 1.4F, 1F, 5F, 1F, new CubeDeformation(0.012F)).texOffs(106, 50).addBox(-4.7F, -8F, 2.6F, 1F, 4F, 1F, new CubeDeformation(0.012F)).texOffs(110, 50).addBox(3.7F, -8F, 2.6F, 1F, 4F, 1F, new CubeDeformation(0.012F)).texOffs(44, 43).addBox(-3.8F, -8F, 4.4F, 1F, 6F, 1F).texOffs(60, 35).addBox(-2.6F, -8F, 4.1F, 1F, 7F, 1F).texOffs(96, 26).addBox(-1.4F, -8F, 4.4F, 1F, 8F, 1F).texOffs(64, 35).addBox(-0.2F, -8F, 4.1F, 1F, 7F, 1F, new CubeDeformation(0.012F)).texOffs(100, 26).addBox(1F, -8F, 4.4F, 1F, 8F, 1F).texOffs(68, 35).addBox(2.2F, -8F, 4.1F, 1F, 7F, 1F).texOffs(48, 43).addBox(3.2F, -8F, 4.4F, 1F, 6F, 1F),
                PartPose.offsetAndRotation(0F, -12F, 0F, -0.1F, -0.12F, 0.04F));
        PartDefinition leftEar = head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(40, 56).addBox(0F, -1.5F, -0.5F, 6F, 3F, 1F),
                PartPose.offsetAndRotation(4F, -4.5F, 0.5F, 0F, -0.35F, -0.25F));
        PartDefinition rightEar = head.addOrReplaceChild("right_ear", CubeListBuilder.create().mirror().texOffs(40, 56).addBox(-6F, -1.5F, -0.5F, 6F, 3F, 1F).mirror(false),
                PartPose.offsetAndRotation(-4F, -4.5F, 0.5F, 0F, 0.35F, 0.25F));
        PartDefinition hairTail = head.addOrReplaceChild("hair_tail", CubeListBuilder.create().texOffs(8, 60).addBox(-1F, -0.6F, -1F, 2F, 1F, 2F, new CubeDeformation(0.3F)).texOffs(34, 26).addBox(-2F, 0.4F, -2F, 4F, 5F, 4F).texOffs(16, 43).addBox(-1.5F, 5F, -1.5F, 3F, 4F, 3F).texOffs(24, 50).addBox(-2.5F, 2F, -1F, 1F, 4F, 2F).texOffs(30, 50).addBox(1.5F, 1.5F, -1F, 1F, 4F, 2F).texOffs(72, 35).addBox(-2.4F, 3F, 1.4F, 1F, 7F, 1F).texOffs(104, 26).addBox(-1.2F, 4F, 1.8F, 1F, 8F, 1F).texOffs(100, 16).addBox(0F, 3.5F, 1.6F, 1F, 9F, 1F).texOffs(76, 35).addBox(1.2F, 4F, 1.8F, 1F, 7F, 1F).texOffs(52, 43).addBox(2.2F, 3F, 1.4F, 1F, 6F, 1F).texOffs(60, 50).addBox(-1.8F, 6F, -2.4F, 1F, 5F, 1F).texOffs(64, 50).addBox(0.6F, 7F, -2.3F, 1F, 5F, 1F).texOffs(118, 50).addBox(-0.5F, 8F, -0.5F, 1F, 4F, 1F),
                PartPose.offsetAndRotation(0F, -7F, 3.5F, 0.55F, 0F, 0F));
        PartDefinition leftArm = torso.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(62, 26).addBox(-1.5F, -1F, -1.5F, 3F, 6F, 3F).texOffs(0, 43).addBox(-2F, -1.8F, -2F, 4F, 3F, 4F),
                PartPose.offsetAndRotation(5.5F, -11F, 0F, 0.12F, 0F, -0.2F));
        PartDefinition leftForearm = leftArm.addOrReplaceChild("left_forearm", CubeListBuilder.create().texOffs(50, 26).addBox(-1.5F, 0F, -1.5F, 3F, 6F, 3F, new CubeDeformation(0.15F)).texOffs(0, 50).addBox(-2F, 2.4F, -2F, 4F, 2F, 4F, new CubeDeformation(0.1F)).texOffs(0, 60).addBox(-1.7F, 4.3F, -2.1F, 3F, 2F, 1F, new CubeDeformation(0.012F)).texOffs(122, 50).addBox(1.6F, 1F, -0.5F, 1F, 4F, 1F),
                PartPose.offsetAndRotation(0F, 5F, 0F, -0.35F, 0F, 0.1F));
        PartDefinition rightArm = torso.addOrReplaceChild("right_arm", CubeListBuilder.create().mirror().texOffs(62, 26).addBox(-1.5F, -1F, -1.5F, 3F, 6F, 3F).texOffs(0, 43).addBox(-2F, -1.8F, -2F, 4F, 3F, 4F).mirror(false),
                PartPose.offsetAndRotation(-5.5F, -11F, 0F, -0.08F, 0F, 0.2F));
        PartDefinition rightForearm = rightArm.addOrReplaceChild("right_forearm", CubeListBuilder.create().mirror().texOffs(50, 26).addBox(-1.5F, 0F, -1.5F, 3F, 6F, 3F, new CubeDeformation(0.15F)).texOffs(0, 50).addBox(-2F, 2.4F, -2F, 4F, 2F, 4F, new CubeDeformation(0.1F)).texOffs(0, 60).addBox(-1.3F, 4.3F, -2.1F, 3F, 2F, 1F, new CubeDeformation(0.012F)).texOffs(122, 50).addBox(-2.6F, 1F, -0.5F, 1F, 4F, 1F).mirror(false),
                PartPose.offsetAndRotation(0F, 5F, 0F, -0.3F, 0F, -0.1F));
        PartDefinition leftLeg = hips.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(62, 0).addBox(-2F, 0F, -2F, 4F, 7F, 4F, new CubeDeformation(0.35F)),
                PartPose.offset(2F, 0F, 0F));
        PartDefinition leftShin = leftLeg.addOrReplaceChild("left_shin", CubeListBuilder.create().texOffs(18, 26).addBox(-2F, 0F, -2F, 4F, 5F, 4F, new CubeDeformation(0.2F)).texOffs(68, 50).addBox(-2F, 0F, -2F, 4F, 1F, 4F, new CubeDeformation(0.45F)).texOffs(104, 35).addBox(-2F, 5F, -3.5F, 4F, 2F, 5F).texOffs(76, 60).addBox(-2F, 6F, -4.5F, 4F, 1F, 1F).texOffs(66, 56).addBox(-2.6F, 0.5F, 1.6F, 1F, 3F, 1F),
                PartPose.offset(0F, 7F, 0F));
        PartDefinition rightLeg = hips.addOrReplaceChild("right_leg", CubeListBuilder.create().mirror().texOffs(62, 0).addBox(-2F, 0F, -2F, 4F, 7F, 4F, new CubeDeformation(0.35F)).mirror(false),
                PartPose.offset(-2F, 0F, 0F));
        PartDefinition rightShin = rightLeg.addOrReplaceChild("right_shin", CubeListBuilder.create().mirror().texOffs(18, 26).addBox(-2F, 0F, -2F, 4F, 5F, 4F, new CubeDeformation(0.2F)).texOffs(68, 50).addBox(-2F, 0F, -2F, 4F, 1F, 4F, new CubeDeformation(0.45F)).texOffs(104, 35).addBox(-2F, 5F, -3.5F, 4F, 2F, 5F).texOffs(76, 60).addBox(-2F, 6F, -4.5F, 4F, 1F, 1F).texOffs(66, 56).addBox(1.6F, 0.5F, 1.6F, 1F, 3F, 1F).mirror(false),
                PartPose.offset(0F, 7F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
