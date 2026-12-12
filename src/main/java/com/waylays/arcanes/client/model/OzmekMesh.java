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
        PartDefinition hips = root.addOrReplaceChild("hips", CubeListBuilder.create().texOffs(52, 16).addBox(-4F, -1F, -2F, 8F, 3F, 4F).texOffs(16, 25).addBox(-4F, -1.2F, -2F, 8F, 2F, 4F, new CubeDeformation(0.35F)).texOffs(46, 37).addBox(-3.8F, 0.6F, -3F, 2F, 2F, 1F).texOffs(14, 37).addBox(1.6F, 0.8F, -2.9F, 1F, 3F, 1F).texOffs(14, 37).addBox(2.8F, 0.8F, -2.9F, 1F, 3F, 1F),
                PartPose.offset(0F, 10F, 0F));
        PartDefinition skirtFront = hips.addOrReplaceChild("skirt_front", CubeListBuilder.create().texOffs(58, 25).addBox(-4F, 0F, -0.5F, 8F, 5F, 1F).texOffs(74, 32).addBox(-4.5F, 4.2F, -1F, 9F, 2F, 2F),
                PartPose.offset(0F, 0.5F, -2.3F));
        PartDefinition skirtBack = hips.addOrReplaceChild("skirt_back", CubeListBuilder.create().texOffs(40, 25).addBox(-4F, 0F, -0.5F, 8F, 5F, 1F).texOffs(74, 32).addBox(-4.5F, 4.2F, -1F, 9F, 2F, 2F),
                PartPose.offset(0F, 0.5F, 2.3F));
        PartDefinition feathers = hips.addOrReplaceChild("feathers", CubeListBuilder.create().texOffs(40, 16).addBox(-0.5F, 0F, -1F, 1F, 7F, 2F).texOffs(46, 16).addBox(-0.5F, 1F, 1F, 1F, 6F, 2F).texOffs(64, 32).addBox(-0.8F, -0.4F, -1.2F, 2F, 2F, 3F),
                PartPose.offsetAndRotation(4.3F, 0.5F, 0.5F, 0F, 0F, -0.08F));
        PartDefinition torso = hips.addOrReplaceChild("torso", CubeListBuilder.create().texOffs(32, 0).addBox(-4F, -12F, -2F, 8F, 12F, 4F).texOffs(0, 37).addBox(-3.6F, -10.4F, -2.6F, 3F, 3F, 1F).mirror().texOffs(0, 37).addBox(0.6F, -10.4F, -2.6F, 3F, 3F, 1F).mirror(false).texOffs(106, 25).addBox(-1.5F, -6.6F, -2.4F, 3F, 5F, 1F).texOffs(96, 32).addBox(-3F, -12.8F, -1.2F, 6F, 1F, 3F).texOffs(66, 37).addBox(-3.5F, -11.6F, -2.7F, 7F, 1F, 1F).texOffs(40, 37).addBox(-1F, -10.6F, -3F, 2F, 2F, 1F).texOffs(58, 37).addBox(-2.4F, -10.4F, -2.9F, 1F, 2F, 1F).mirror().texOffs(58, 37).addBox(1.4F, -10.4F, -2.9F, 1F, 2F, 1F).mirror(false),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.08F, 0.06F, 0F));
        PartDefinition head = torso.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4F, -8F, -4F, 8F, 8F, 8F).texOffs(56, 0).addBox(-4F, -8F, -4F, 8F, 3F, 8F, new CubeDeformation(0.5F)).texOffs(34, 37).addBox(-1F, -4F, -4.8F, 2F, 2F, 1F).texOffs(82, 37).addBox(-3F, -1.2F, -4.3F, 6F, 1F, 1F).texOffs(16, 32).addBox(-4.6F, -10F, -3.2F, 3F, 2F, 3F).texOffs(92, 25).addBox(-1F, -10.6F, -2.4F, 3F, 2F, 4F).texOffs(28, 32).addBox(1.8F, -10.2F, -3F, 3F, 2F, 3F).texOffs(40, 32).addBox(-3F, -10F, 0.4F, 3F, 2F, 3F).texOffs(52, 32).addBox(0.6F, -10.4F, 0.8F, 3F, 2F, 3F).texOffs(0, 25).addBox(-5F, -7F, -0.5F, 1F, 4F, 3F).texOffs(8, 25).addBox(4F, -7F, -0.5F, 1F, 4F, 3F).texOffs(8, 37).addBox(-3.4F, -7.2F, -4.9F, 2F, 3F, 1F).texOffs(52, 37).addBox(1.2F, -7.6F, -4.9F, 2F, 2F, 1F).texOffs(62, 37).addBox(-0.6F, -7.4F, -4.9F, 1F, 2F, 1F),
                PartPose.offsetAndRotation(0F, -12F, 0F, -0.1F, -0.12F, 0.04F));
        PartDefinition leftEar = head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(114, 32).addBox(0F, -1.5F, -0.5F, 6F, 3F, 1F),
                PartPose.offsetAndRotation(4F, -4.5F, 0.5F, 0F, -0.35F, -0.25F));
        PartDefinition rightEar = head.addOrReplaceChild("right_ear", CubeListBuilder.create().mirror().texOffs(114, 32).addBox(-6F, -1.5F, -0.5F, 6F, 3F, 1F).mirror(false),
                PartPose.offsetAndRotation(-4F, -4.5F, 0.5F, 0F, 0.35F, 0.25F));
        PartDefinition hairTail = head.addOrReplaceChild("hair_tail", CubeListBuilder.create().texOffs(26, 37).addBox(-1F, -0.6F, -1F, 2F, 1F, 2F, new CubeDeformation(0.3F)).texOffs(0, 16).addBox(-2F, 0.4F, -2F, 4F, 5F, 4F).texOffs(110, 16).addBox(-1.5F, 5F, -1.5F, 3F, 4F, 3F).texOffs(114, 25).addBox(-2.5F, 2F, -1F, 1F, 4F, 2F).texOffs(120, 25).addBox(1.5F, 1.5F, -1F, 1F, 4F, 2F),
                PartPose.offsetAndRotation(0F, -7F, 3.5F, 0.55F, 0F, 0F));
        PartDefinition leftArm = torso.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(28, 16).addBox(-1.5F, -1F, -1.5F, 3F, 6F, 3F).texOffs(94, 16).addBox(-2F, -1.8F, -2F, 4F, 3F, 4F),
                PartPose.offsetAndRotation(5.5F, -11F, 0F, 0.12F, 0F, -0.2F));
        PartDefinition leftForearm = leftArm.addOrReplaceChild("left_forearm", CubeListBuilder.create().texOffs(16, 16).addBox(-1.5F, 0F, -1.5F, 3F, 6F, 3F, new CubeDeformation(0.15F)).texOffs(76, 25).addBox(-2F, 2.4F, -2F, 4F, 2F, 4F, new CubeDeformation(0.1F)).texOffs(18, 37).addBox(-1.7F, 4.3F, -2.1F, 3F, 2F, 1F),
                PartPose.offsetAndRotation(0F, 5F, 0F, -0.35F, 0F, 0.1F));
        PartDefinition rightArm = torso.addOrReplaceChild("right_arm", CubeListBuilder.create().mirror().texOffs(28, 16).addBox(-1.5F, -1F, -1.5F, 3F, 6F, 3F).texOffs(94, 16).addBox(-2F, -1.8F, -2F, 4F, 3F, 4F).mirror(false),
                PartPose.offsetAndRotation(-5.5F, -11F, 0F, -0.08F, 0F, 0.2F));
        PartDefinition rightForearm = rightArm.addOrReplaceChild("right_forearm", CubeListBuilder.create().mirror().texOffs(16, 16).addBox(-1.5F, 0F, -1.5F, 3F, 6F, 3F, new CubeDeformation(0.15F)).texOffs(76, 25).addBox(-2F, 2.4F, -2F, 4F, 2F, 4F, new CubeDeformation(0.1F)).texOffs(18, 37).addBox(-1.3F, 4.3F, -2.1F, 3F, 2F, 1F).mirror(false),
                PartPose.offsetAndRotation(0F, 5F, 0F, -0.3F, 0F, -0.1F));
        PartDefinition leftLeg = hips.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(88, 0).addBox(-2F, 0F, -2F, 4F, 7F, 4F, new CubeDeformation(0.35F)),
                PartPose.offset(2F, 0F, 0F));
        PartDefinition leftShin = leftLeg.addOrReplaceChild("left_shin", CubeListBuilder.create().texOffs(104, 0).addBox(-2F, 0F, -2F, 4F, 5F, 4F, new CubeDeformation(0.2F)).texOffs(0, 32).addBox(-2F, 0F, -2F, 4F, 1F, 4F, new CubeDeformation(0.45F)).texOffs(76, 16).addBox(-2F, 5F, -3.5F, 4F, 2F, 5F).texOffs(96, 37).addBox(-2F, 6F, -4.5F, 4F, 1F, 1F),
                PartPose.offset(0F, 7F, 0F));
        PartDefinition rightLeg = hips.addOrReplaceChild("right_leg", CubeListBuilder.create().mirror().texOffs(88, 0).addBox(-2F, 0F, -2F, 4F, 7F, 4F, new CubeDeformation(0.35F)).mirror(false),
                PartPose.offset(-2F, 0F, 0F));
        PartDefinition rightShin = rightLeg.addOrReplaceChild("right_shin", CubeListBuilder.create().mirror().texOffs(104, 0).addBox(-2F, 0F, -2F, 4F, 5F, 4F, new CubeDeformation(0.2F)).texOffs(0, 32).addBox(-2F, 0F, -2F, 4F, 1F, 4F, new CubeDeformation(0.45F)).texOffs(76, 16).addBox(-2F, 5F, -3.5F, 4F, 2F, 5F).texOffs(96, 37).addBox(-2F, 6F, -4.5F, 4F, 1F, 1F).mirror(false),
                PartPose.offset(0F, 7F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
