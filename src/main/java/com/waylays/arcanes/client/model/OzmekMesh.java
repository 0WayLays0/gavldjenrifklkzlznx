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
        PartDefinition hips = root.addOrReplaceChild("hips", CubeListBuilder.create().texOffs(12, 25).addBox(-4F, -1F, -2F, 8F, 3F, 4F).texOffs(0, 33).addBox(-4F, -1.2F, -2F, 8F, 2F, 4F, new CubeDeformation(0.35F)).texOffs(84, 44).addBox(-3.8F, 0.6F, -3F, 2F, 2F, 1F).texOffs(120, 39).addBox(1.6F, 0.8F, -2.9F, 1F, 3F, 1F).texOffs(120, 39).addBox(2.8F, 0.8F, -2.9F, 1F, 3F, 1F),
                PartPose.offset(0F, 10F, 0F));
        PartDefinition skirtFront = hips.addOrReplaceChild("skirt_front", CubeListBuilder.create().texOffs(42, 33).addBox(-4F, 0F, -0.5F, 8F, 5F, 1F).texOffs(58, 39).addBox(-4.5F, 4.2F, -1F, 9F, 2F, 2F).texOffs(90, 16).addBox(-4.4F, 0F, -1.2F, 3F, 7F, 1F).texOffs(48, 16).addBox(-1.2F, 0F, -1.5F, 3F, 8F, 1F).texOffs(98, 16).addBox(1.8F, 0F, -1.2F, 3F, 7F, 1F).texOffs(34, 44).addBox(-4.8F, 5.6F, -1.8F, 10F, 2F, 1F),
                PartPose.offset(0F, 0.5F, -2.3F));
        PartDefinition skirtBack = hips.addOrReplaceChild("skirt_back", CubeListBuilder.create().texOffs(24, 33).addBox(-4F, 0F, -0.5F, 8F, 5F, 1F).texOffs(58, 39).addBox(-4.5F, 4.2F, -1F, 9F, 2F, 2F).texOffs(74, 16).addBox(-4.4F, 0F, 0.4F, 3F, 7F, 1F).texOffs(40, 16).addBox(-1.2F, 0F, 0.1F, 3F, 8F, 1F).texOffs(82, 16).addBox(1.8F, 0F, 0.4F, 3F, 7F, 1F).texOffs(12, 44).addBox(-4.8F, 5.6F, -0.2F, 10F, 2F, 1F),
                PartPose.offset(0F, 0.5F, 2.3F));
        PartDefinition feathers = hips.addOrReplaceChild("feathers", CubeListBuilder.create().texOffs(56, 16).addBox(-0.5F, 0F, -1F, 1F, 7F, 2F).texOffs(106, 16).addBox(-0.5F, 1F, 1F, 1F, 6F, 2F).texOffs(16, 39).addBox(-0.8F, -0.4F, -1.2F, 2F, 2F, 3F).texOffs(112, 16).addBox(-0.6F, 2F, 2.6F, 1F, 6F, 2F),
                PartPose.offsetAndRotation(4.3F, 0.5F, 0.5F, 0F, 0F, -0.08F));
        PartDefinition torso = hips.addOrReplaceChild("torso", CubeListBuilder.create().texOffs(32, 0).addBox(-4F, -12F, -2F, 8F, 12F, 4F).texOffs(112, 39).addBox(-3.6F, -10.4F, -2.6F, 3F, 3F, 1F).mirror().texOffs(112, 39).addBox(0.6F, -10.4F, -2.6F, 3F, 3F, 1F).mirror(false).texOffs(76, 33).addBox(-1.5F, -6.6F, -2.4F, 3F, 5F, 1F).texOffs(80, 39).addBox(-3F, -12.8F, -1.2F, 6F, 1F, 3F).texOffs(102, 44).addBox(-3.5F, -11.6F, -2.7F, 7F, 1F, 1F).texOffs(78, 44).addBox(-1F, -10.6F, -3F, 2F, 2F, 1F).texOffs(90, 44).addBox(-2.4F, -10.4F, -2.9F, 1F, 2F, 1F).mirror().texOffs(90, 44).addBox(1.4F, -10.4F, -2.9F, 1F, 2F, 1F).mirror(false).texOffs(56, 0).addBox(-4.4F, -12.2F, -2.4F, 2F, 13F, 1F).texOffs(26, 39).addBox(-0.5F, -9F, -3.4F, 1F, 4F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.08F, 0.06F, 0F));
        PartDefinition head = torso.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4F, -8F, -4F, 8F, 8F, 8F).texOffs(72, 44).addBox(-1F, -4F, -4.8F, 2F, 2F, 1F).texOffs(0, 48).addBox(-3F, -1.2F, -4.3F, 6F, 1F, 1F).texOffs(78, 0).addBox(-4F, -8F, -4F, 8F, 2F, 8F, new CubeDeformation(0.25F)).texOffs(30, 39).addBox(-4.2F, -8.1F, -4.6F, 1F, 4F, 1F).texOffs(0, 44).addBox(-3.1F, -8.1F, -4.9F, 1F, 3F, 1F).texOffs(94, 44).addBox(-2F, -8.1F, -4.6F, 1F, 2F, 1F).texOffs(4, 44).addBox(-0.9F, -8.1F, -4.9F, 1F, 3F, 1F).texOffs(98, 44).addBox(0.2F, -8.1F, -4.6F, 1F, 2F, 1F).texOffs(42, 39).addBox(1.3F, -8.1F, -4.9F, 1F, 4F, 1F).texOffs(8, 44).addBox(2.4F, -8.1F, -4.6F, 1F, 3F, 1F).texOffs(46, 39).addBox(3.4F, -8.1F, -4.9F, 1F, 4F, 1F).texOffs(112, 33).addBox(-4.7F, -8F, -3.4F, 1F, 5F, 1F).texOffs(116, 33).addBox(3.7F, -8F, -3.4F, 1F, 5F, 1F).texOffs(82, 25).addBox(-4.7F, -8F, -2.2F, 1F, 6F, 1F).texOffs(86, 25).addBox(3.7F, -8F, -2.2F, 1F, 6F, 1F).texOffs(96, 33).addBox(-4.7F, -8F, -1F, 1F, 5F, 1F).texOffs(100, 33).addBox(3.7F, -8F, -1F, 1F, 5F, 1F).texOffs(90, 25).addBox(-4.7F, -8F, 0.2F, 1F, 6F, 1F).texOffs(94, 25).addBox(3.7F, -8F, 0.2F, 1F, 6F, 1F).texOffs(104, 33).addBox(-4.7F, -8F, 1.4F, 1F, 5F, 1F).texOffs(108, 33).addBox(3.7F, -8F, 1.4F, 1F, 5F, 1F).texOffs(34, 39).addBox(-4.7F, -8F, 2.6F, 1F, 4F, 1F).texOffs(38, 39).addBox(3.7F, -8F, 2.6F, 1F, 4F, 1F).texOffs(98, 25).addBox(-3.8F, -8F, 4.1F, 1F, 6F, 1F).texOffs(118, 16).addBox(-2.6F, -8F, 4.4F, 1F, 7F, 1F).texOffs(62, 16).addBox(-1.4F, -8F, 4.1F, 1F, 8F, 1F).texOffs(122, 16).addBox(-0.2F, -8F, 4.4F, 1F, 7F, 1F).texOffs(66, 16).addBox(1F, -8F, 4.1F, 1F, 8F, 1F).texOffs(0, 25).addBox(2.2F, -8F, 4.4F, 1F, 7F, 1F).texOffs(102, 25).addBox(3.2F, -8F, 4.1F, 1F, 6F, 1F),
                PartPose.offsetAndRotation(0F, -12F, 0F, -0.1F, -0.12F, 0.04F));
        PartDefinition leftEar = head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(98, 39).addBox(0F, -1.5F, -0.5F, 6F, 3F, 1F),
                PartPose.offsetAndRotation(4F, -4.5F, 0.5F, 0F, -0.35F, -0.25F));
        PartDefinition rightEar = head.addOrReplaceChild("right_ear", CubeListBuilder.create().mirror().texOffs(98, 39).addBox(-6F, -1.5F, -0.5F, 6F, 3F, 1F).mirror(false),
                PartPose.offsetAndRotation(-4F, -4.5F, 0.5F, 0F, 0.35F, 0.25F));
        PartDefinition hairTail = head.addOrReplaceChild("hair_tail", CubeListBuilder.create().texOffs(64, 44).addBox(-1F, -0.6F, -1F, 2F, 1F, 2F, new CubeDeformation(0.3F)).texOffs(0, 16).addBox(-2F, 0.4F, -2F, 4F, 5F, 4F).texOffs(70, 25).addBox(-1.5F, 5F, -1.5F, 3F, 4F, 3F).texOffs(84, 33).addBox(-2.5F, 2F, -1F, 1F, 4F, 2F).texOffs(90, 33).addBox(1.5F, 1.5F, -1F, 1F, 4F, 2F).texOffs(4, 25).addBox(-2.4F, 3F, 1.4F, 1F, 7F, 1F).texOffs(70, 16).addBox(-1.2F, 4F, 1.8F, 1F, 8F, 1F).texOffs(90, 33).addBox(0F, 3.5F, 1.6F, 1F, 9F, 1F).texOffs(8, 25).addBox(1.2F, 4F, 1.8F, 1F, 7F, 1F).texOffs(106, 25).addBox(2.2F, 3F, 1.4F, 1F, 6F, 1F).texOffs(120, 33).addBox(-1.8F, 6F, -2.4F, 1F, 5F, 1F).texOffs(124, 33).addBox(0.6F, 7F, -2.3F, 1F, 5F, 1F).texOffs(50, 39).addBox(-0.5F, 8F, -0.5F, 1F, 4F, 1F),
                PartPose.offsetAndRotation(0F, -7F, 3.5F, 0.55F, 0F, 0F));
        PartDefinition leftArm = torso.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(28, 16).addBox(-1.5F, -1F, -1.5F, 3F, 6F, 3F).texOffs(54, 25).addBox(-2F, -1.8F, -2F, 4F, 3F, 4F),
                PartPose.offsetAndRotation(5.5F, -11F, 0F, 0.12F, 0F, -0.2F));
        PartDefinition leftForearm = leftArm.addOrReplaceChild("left_forearm", CubeListBuilder.create().texOffs(16, 16).addBox(-1.5F, 0F, -1.5F, 3F, 6F, 3F, new CubeDeformation(0.15F)).texOffs(60, 33).addBox(-2F, 2.4F, -2F, 4F, 2F, 4F, new CubeDeformation(0.1F)).texOffs(56, 44).addBox(-1.7F, 4.3F, -2.1F, 3F, 2F, 1F).texOffs(54, 39).addBox(1.6F, 1F, -0.5F, 1F, 4F, 1F),
                PartPose.offsetAndRotation(0F, 5F, 0F, -0.35F, 0F, 0.1F));
        PartDefinition rightArm = torso.addOrReplaceChild("right_arm", CubeListBuilder.create().mirror().texOffs(28, 16).addBox(-1.5F, -1F, -1.5F, 3F, 6F, 3F).texOffs(54, 25).addBox(-2F, -1.8F, -2F, 4F, 3F, 4F).mirror(false),
                PartPose.offsetAndRotation(-5.5F, -11F, 0F, -0.08F, 0F, 0.2F));
        PartDefinition rightForearm = rightArm.addOrReplaceChild("right_forearm", CubeListBuilder.create().mirror().texOffs(16, 16).addBox(-1.5F, 0F, -1.5F, 3F, 6F, 3F, new CubeDeformation(0.15F)).texOffs(60, 33).addBox(-2F, 2.4F, -2F, 4F, 2F, 4F, new CubeDeformation(0.1F)).texOffs(56, 44).addBox(-1.3F, 4.3F, -2.1F, 3F, 2F, 1F).texOffs(54, 39).addBox(-2.6F, 1F, -0.5F, 1F, 4F, 1F).mirror(false),
                PartPose.offsetAndRotation(0F, 5F, 0F, -0.3F, 0F, -0.1F));
        PartDefinition leftLeg = hips.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(62, 0).addBox(-2F, 0F, -2F, 4F, 7F, 4F, new CubeDeformation(0.35F)),
                PartPose.offset(2F, 0F, 0F));
        PartDefinition leftShin = leftLeg.addOrReplaceChild("left_shin", CubeListBuilder.create().texOffs(110, 0).addBox(-2F, 0F, -2F, 4F, 5F, 4F, new CubeDeformation(0.2F)).texOffs(0, 39).addBox(-2F, 0F, -2F, 4F, 1F, 4F, new CubeDeformation(0.45F)).texOffs(36, 25).addBox(-2F, 5F, -3.5F, 4F, 2F, 5F).texOffs(14, 48).addBox(-2F, 6F, -4.5F, 4F, 1F, 1F).texOffs(124, 39).addBox(-2.6F, 0.5F, 1.6F, 1F, 3F, 1F),
                PartPose.offset(0F, 7F, 0F));
        PartDefinition rightLeg = hips.addOrReplaceChild("right_leg", CubeListBuilder.create().mirror().texOffs(62, 0).addBox(-2F, 0F, -2F, 4F, 7F, 4F, new CubeDeformation(0.35F)).mirror(false),
                PartPose.offset(-2F, 0F, 0F));
        PartDefinition rightShin = rightLeg.addOrReplaceChild("right_shin", CubeListBuilder.create().mirror().texOffs(110, 0).addBox(-2F, 0F, -2F, 4F, 5F, 4F, new CubeDeformation(0.2F)).texOffs(0, 39).addBox(-2F, 0F, -2F, 4F, 1F, 4F, new CubeDeformation(0.45F)).texOffs(36, 25).addBox(-2F, 5F, -3.5F, 4F, 2F, 5F).texOffs(14, 48).addBox(-2F, 6F, -4.5F, 4F, 1F, 1F).texOffs(124, 39).addBox(1.6F, 0.5F, 1.6F, 1F, 3F, 1F).mirror(false),
                PartPose.offset(0F, 7F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
