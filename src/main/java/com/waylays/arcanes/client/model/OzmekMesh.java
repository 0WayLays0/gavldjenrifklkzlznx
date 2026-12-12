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
        PartDefinition hips = root.addOrReplaceChild("hips", CubeListBuilder.create().texOffs(50, 25).addBox(-4F, -1F, -2F, 8F, 3F, 4F).texOffs(40, 33).addBox(-4F, -1.2F, -2F, 8F, 2F, 4F, new CubeDeformation(0.35F)).texOffs(6, 50).addBox(-3.8F, 0.6F, -3F, 2F, 2F, 1F).texOffs(40, 46).addBox(1.6F, 0.8F, -2.9F, 1F, 3F, 1F).texOffs(40, 46).addBox(2.8F, 0.8F, -2.9F, 1F, 3F, 1F),
                PartPose.offset(0F, 10F, 0F));
        PartDefinition skirtFront = hips.addOrReplaceChild("skirt_front", CubeListBuilder.create().texOffs(82, 33).addBox(-4F, 0F, -0.5F, 8F, 5F, 1F).texOffs(102, 40).addBox(-4.5F, 4.2F, -1F, 9F, 2F, 2F).texOffs(108, 16).addBox(-4.4F, 0F, -1.2F, 3F, 7F, 1F).texOffs(48, 16).addBox(-1.2F, 0F, -1.5F, 3F, 8F, 1F).texOffs(116, 16).addBox(1.8F, 0F, -1.2F, 3F, 7F, 1F).texOffs(82, 46).addBox(-4.8F, 5.6F, -1.8F, 10F, 2F, 1F),
                PartPose.offset(0F, 0.5F, -2.3F));
        PartDefinition skirtBack = hips.addOrReplaceChild("skirt_back", CubeListBuilder.create().texOffs(64, 33).addBox(-4F, 0F, -0.5F, 8F, 5F, 1F).texOffs(102, 40).addBox(-4.5F, 4.2F, -1F, 9F, 2F, 2F).texOffs(92, 16).addBox(-4.4F, 0F, 0.4F, 3F, 7F, 1F).texOffs(40, 16).addBox(-1.2F, 0F, 0.1F, 3F, 8F, 1F).texOffs(100, 16).addBox(1.8F, 0F, 0.4F, 3F, 7F, 1F).texOffs(60, 46).addBox(-4.8F, 5.6F, -0.2F, 10F, 2F, 1F),
                PartPose.offset(0F, 0.5F, 2.3F));
        PartDefinition feathers = hips.addOrReplaceChild("feathers", CubeListBuilder.create().texOffs(56, 16).addBox(-0.5F, 0F, -1F, 1F, 7F, 2F).texOffs(0, 25).addBox(-0.5F, 1F, 1F, 1F, 6F, 2F).texOffs(60, 40).addBox(-0.8F, -0.4F, -1.2F, 2F, 2F, 3F).texOffs(6, 25).addBox(-0.6F, 2F, 2.6F, 1F, 6F, 2F),
                PartPose.offsetAndRotation(4.3F, 0.5F, 0.5F, 0F, 0F, -0.08F));
        PartDefinition torso = hips.addOrReplaceChild("torso", CubeListBuilder.create().texOffs(32, 0).addBox(-4F, -12F, -2F, 8F, 12F, 4F).texOffs(32, 46).addBox(-3.6F, -10.4F, -2.6F, 3F, 3F, 1F).mirror().texOffs(32, 46).addBox(0.6F, -10.4F, -2.6F, 3F, 3F, 1F).mirror(false).texOffs(116, 33).addBox(-1.5F, -6.6F, -2.4F, 3F, 5F, 1F).texOffs(0, 46).addBox(-3F, -12.8F, -1.2F, 6F, 1F, 3F).texOffs(68, 50).addBox(-3.5F, -11.6F, -2.7F, 7F, 1F, 1F).texOffs(0, 50).addBox(-1F, -10.6F, -3F, 2F, 2F, 1F).texOffs(12, 50).addBox(-2.4F, -10.4F, -2.9F, 1F, 2F, 1F).mirror().texOffs(12, 50).addBox(1.4F, -10.4F, -2.9F, 1F, 2F, 1F).mirror(false).texOffs(56, 0).addBox(-4.4F, -12.2F, -2.4F, 2F, 13F, 1F).texOffs(70, 40).addBox(-0.5F, -9F, -3.4F, 1F, 4F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.08F, 0.06F, 0F));
        PartDefinition head = torso.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4F, -8F, -4F, 8F, 8F, 8F).texOffs(120, 46).addBox(-1F, -4F, -4.8F, 2F, 2F, 1F).texOffs(84, 50).addBox(-3F, -1.2F, -4.3F, 6F, 1F, 1F).texOffs(78, 0).addBox(-4F, -8F, -4F, 8F, 2F, 8F, new CubeDeformation(0.25F)).texOffs(74, 40).addBox(-4.2F, -8.1F, -4.6F, 1F, 4F, 1F).texOffs(48, 46).addBox(-3.1F, -8.1F, -4.9F, 1F, 3F, 1F).texOffs(60, 50).addBox(-2F, -8.1F, -4.6F, 1F, 2F, 1F).texOffs(52, 46).addBox(-0.9F, -8.1F, -4.9F, 1F, 3F, 1F).texOffs(64, 50).addBox(0.2F, -8.1F, -4.6F, 1F, 2F, 1F).texOffs(86, 40).addBox(1.3F, -8.1F, -4.9F, 1F, 4F, 1F).texOffs(56, 46).addBox(2.4F, -8.1F, -4.6F, 1F, 3F, 1F).texOffs(90, 40).addBox(3.4F, -8.1F, -4.9F, 1F, 4F, 1F).texOffs(28, 40).addBox(-4.7F, -8F, -3.4F, 1F, 5F, 1F).texOffs(32, 40).addBox(3.7F, -8F, -3.4F, 1F, 5F, 1F).texOffs(12, 33).addBox(-4.7F, -8F, -2.2F, 1F, 6F, 1F).texOffs(16, 33).addBox(3.7F, -8F, -2.2F, 1F, 6F, 1F).texOffs(12, 40).addBox(-4.7F, -8F, -1F, 1F, 5F, 1F).texOffs(16, 40).addBox(3.7F, -8F, -1F, 1F, 5F, 1F).texOffs(20, 33).addBox(-4.7F, -8F, 0.2F, 1F, 6F, 1F).texOffs(24, 33).addBox(3.7F, -8F, 0.2F, 1F, 6F, 1F).texOffs(20, 40).addBox(-4.7F, -8F, 1.4F, 1F, 5F, 1F).texOffs(24, 40).addBox(3.7F, -8F, 1.4F, 1F, 5F, 1F).texOffs(78, 40).addBox(-4.7F, -8F, 2.6F, 1F, 4F, 1F).texOffs(82, 40).addBox(3.7F, -8F, 2.6F, 1F, 4F, 1F).texOffs(28, 33).addBox(-3.8F, -8F, 4.1F, 1F, 6F, 1F).texOffs(30, 25).addBox(-2.6F, -8F, 4.4F, 1F, 7F, 1F).texOffs(80, 16).addBox(-1.4F, -8F, 4.1F, 1F, 8F, 1F).texOffs(34, 25).addBox(-0.2F, -8F, 4.4F, 1F, 7F, 1F).texOffs(84, 16).addBox(1F, -8F, 4.1F, 1F, 8F, 1F).texOffs(38, 25).addBox(2.2F, -8F, 4.4F, 1F, 7F, 1F).texOffs(32, 33).addBox(3.2F, -8F, 4.1F, 1F, 6F, 1F),
                PartPose.offsetAndRotation(0F, -12F, 0F, -0.1F, -0.12F, 0.04F));
        PartDefinition leftEar = head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(18, 46).addBox(0F, -1.5F, -0.5F, 6F, 3F, 1F),
                PartPose.offsetAndRotation(4F, -4.5F, 0.5F, 0F, -0.35F, -0.25F));
        PartDefinition rightEar = head.addOrReplaceChild("right_ear", CubeListBuilder.create().mirror().texOffs(18, 46).addBox(-6F, -1.5F, -0.5F, 6F, 3F, 1F).mirror(false),
                PartPose.offsetAndRotation(-4F, -4.5F, 0.5F, 0F, 0.35F, 0.25F));
        PartDefinition hairLock0 = head.addOrReplaceChild("hair_lock0", CubeListBuilder.create().texOffs(0, 33).addBox(-0.5F, -6F, -0.5F, 1F, 6F, 1F).texOffs(16, 50).addBox(-0.5F, -8F, -0.2F, 1F, 2F, 1F),
                PartPose.offsetAndRotation(-3F, -7.6F, -3.5F, -1.25F, 0F, 0.35F));
        PartDefinition hairLock1 = head.addOrReplaceChild("hair_lock1", CubeListBuilder.create().texOffs(12, 25).addBox(-1F, -7F, -0.5F, 2F, 7F, 1F).texOffs(20, 50).addBox(-0.5F, -9F, -0.2F, 1F, 2F, 1F),
                PartPose.offsetAndRotation(-1F, -7.6F, -3.8F, -1.3F, 0F, 0.1F));
        PartDefinition hairLock2 = head.addOrReplaceChild("hair_lock2", CubeListBuilder.create().texOffs(62, 16).addBox(-1F, -8F, -0.5F, 2F, 8F, 1F).texOffs(28, 50).addBox(-0.5F, -10F, -0.2F, 1F, 2F, 1F),
                PartPose.offsetAndRotation(1F, -7.6F, -3.8F, -1.3F, 0F, -0.1F));
        PartDefinition hairLock3 = head.addOrReplaceChild("hair_lock3", CubeListBuilder.create().texOffs(4, 33).addBox(-0.5F, -6F, -0.5F, 1F, 6F, 1F).texOffs(32, 50).addBox(-0.5F, -8F, -0.2F, 1F, 2F, 1F),
                PartPose.offsetAndRotation(3F, -7.6F, -3.5F, -1.25F, 0F, -0.35F));
        PartDefinition hairLock4 = head.addOrReplaceChild("hair_lock4", CubeListBuilder.create().texOffs(22, 25).addBox(-0.5F, -7F, -0.5F, 1F, 7F, 1F).texOffs(36, 50).addBox(-0.5F, -9F, -0.2F, 1F, 2F, 1F),
                PartPose.offsetAndRotation(-2.6F, -7.6F, -1F, -1.05F, 0.1F, 0.45F));
        PartDefinition hairLock5 = head.addOrReplaceChild("hair_lock5", CubeListBuilder.create().texOffs(68, 16).addBox(-1F, -8F, -0.5F, 2F, 8F, 1F).texOffs(40, 50).addBox(-0.5F, -10F, -0.2F, 1F, 2F, 1F),
                PartPose.offsetAndRotation(-0.4F, -7.6F, -1.2F, -1.1F, 0F, 0.12F));
        PartDefinition hairLock6 = head.addOrReplaceChild("hair_lock6", CubeListBuilder.create().texOffs(8, 33).addBox(-0.5F, -6F, -0.5F, 1F, 6F, 1F).texOffs(44, 50).addBox(-0.5F, -8F, -0.2F, 1F, 2F, 1F),
                PartPose.offsetAndRotation(1.8F, -7.6F, -1F, -1.05F, -0.1F, -0.4F));
        PartDefinition hairLock7 = head.addOrReplaceChild("hair_lock7", CubeListBuilder.create().texOffs(26, 25).addBox(-0.5F, -7F, -0.5F, 1F, 7F, 1F).texOffs(48, 50).addBox(-0.5F, -9F, -0.2F, 1F, 2F, 1F),
                PartPose.offsetAndRotation(-3.2F, -7.6F, 1.6F, -0.8F, 0.2F, 0.6F));
        PartDefinition hairLock8 = head.addOrReplaceChild("hair_lock8", CubeListBuilder.create().texOffs(74, 16).addBox(-1F, -8F, -0.5F, 2F, 8F, 1F).texOffs(52, 50).addBox(-0.5F, -10F, -0.2F, 1F, 2F, 1F),
                PartPose.offsetAndRotation(-1F, -7.6F, 1.4F, -0.85F, 0F, 0.2F));
        PartDefinition hairLock9 = head.addOrReplaceChild("hair_lock9", CubeListBuilder.create().texOffs(120, 25).addBox(-1F, -6F, -0.5F, 2F, 6F, 1F).texOffs(56, 50).addBox(-0.5F, -8F, -0.2F, 1F, 2F, 1F),
                PartPose.offsetAndRotation(1.2F, -7.6F, 1.4F, -0.85F, 0F, -0.2F));
        PartDefinition hairLock10 = head.addOrReplaceChild("hair_lock10", CubeListBuilder.create().texOffs(18, 25).addBox(-0.5F, -7F, -0.5F, 1F, 7F, 1F).texOffs(24, 50).addBox(-0.5F, -9F, -0.2F, 1F, 2F, 1F),
                PartPose.offsetAndRotation(3.2F, -7.6F, 1.6F, -0.8F, -0.2F, -0.6F));
        PartDefinition hairTail = head.addOrReplaceChild("hair_tail", CubeListBuilder.create().texOffs(112, 46).addBox(-1F, -0.6F, -1F, 2F, 1F, 2F, new CubeDeformation(0.3F)).texOffs(0, 16).addBox(-2F, 0.4F, -2F, 4F, 5F, 4F).texOffs(108, 25).addBox(-1.5F, 5F, -1.5F, 3F, 4F, 3F).texOffs(0, 40).addBox(-2.5F, 2F, -1F, 1F, 4F, 2F).texOffs(6, 40).addBox(1.5F, 1.5F, -1F, 1F, 4F, 2F).texOffs(42, 25).addBox(-2.4F, 3F, 1.4F, 1F, 7F, 1F).texOffs(88, 16).addBox(-1.2F, 4F, 1.8F, 1F, 8F, 1F).texOffs(6, 40).addBox(0F, 3.5F, 1.6F, 1F, 9F, 1F).texOffs(46, 25).addBox(1.2F, 4F, 1.8F, 1F, 7F, 1F).texOffs(36, 33).addBox(2.2F, 3F, 1.4F, 1F, 6F, 1F).texOffs(36, 40).addBox(-1.8F, 6F, -2.4F, 1F, 5F, 1F).texOffs(40, 40).addBox(0.6F, 7F, -2.3F, 1F, 5F, 1F).texOffs(94, 40).addBox(-0.5F, 8F, -0.5F, 1F, 4F, 1F),
                PartPose.offsetAndRotation(0F, -7F, 3.5F, 0.55F, 0F, 0F));
        PartDefinition leftArm = torso.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(28, 16).addBox(-1.5F, -1F, -1.5F, 3F, 6F, 3F).texOffs(92, 25).addBox(-2F, -1.8F, -2F, 4F, 3F, 4F),
                PartPose.offsetAndRotation(5.5F, -11F, 0F, 0.12F, 0F, -0.2F));
        PartDefinition leftForearm = leftArm.addOrReplaceChild("left_forearm", CubeListBuilder.create().texOffs(16, 16).addBox(-1.5F, 0F, -1.5F, 3F, 6F, 3F, new CubeDeformation(0.15F)).texOffs(100, 33).addBox(-2F, 2.4F, -2F, 4F, 2F, 4F, new CubeDeformation(0.1F)).texOffs(104, 46).addBox(-1.7F, 4.3F, -2.1F, 3F, 2F, 1F).texOffs(98, 40).addBox(1.6F, 1F, -0.5F, 1F, 4F, 1F),
                PartPose.offsetAndRotation(0F, 5F, 0F, -0.35F, 0F, 0.1F));
        PartDefinition rightArm = torso.addOrReplaceChild("right_arm", CubeListBuilder.create().mirror().texOffs(28, 16).addBox(-1.5F, -1F, -1.5F, 3F, 6F, 3F).texOffs(92, 25).addBox(-2F, -1.8F, -2F, 4F, 3F, 4F).mirror(false),
                PartPose.offsetAndRotation(-5.5F, -11F, 0F, -0.08F, 0F, 0.2F));
        PartDefinition rightForearm = rightArm.addOrReplaceChild("right_forearm", CubeListBuilder.create().mirror().texOffs(16, 16).addBox(-1.5F, 0F, -1.5F, 3F, 6F, 3F, new CubeDeformation(0.15F)).texOffs(100, 33).addBox(-2F, 2.4F, -2F, 4F, 2F, 4F, new CubeDeformation(0.1F)).texOffs(104, 46).addBox(-1.3F, 4.3F, -2.1F, 3F, 2F, 1F).texOffs(98, 40).addBox(-2.6F, 1F, -0.5F, 1F, 4F, 1F).mirror(false),
                PartPose.offsetAndRotation(0F, 5F, 0F, -0.3F, 0F, -0.1F));
        PartDefinition leftLeg = hips.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(62, 0).addBox(-2F, 0F, -2F, 4F, 7F, 4F, new CubeDeformation(0.35F)),
                PartPose.offset(2F, 0F, 0F));
        PartDefinition leftShin = leftLeg.addOrReplaceChild("left_shin", CubeListBuilder.create().texOffs(110, 0).addBox(-2F, 0F, -2F, 4F, 5F, 4F, new CubeDeformation(0.2F)).texOffs(44, 40).addBox(-2F, 0F, -2F, 4F, 1F, 4F, new CubeDeformation(0.45F)).texOffs(74, 25).addBox(-2F, 5F, -3.5F, 4F, 2F, 5F).texOffs(98, 50).addBox(-2F, 6F, -4.5F, 4F, 1F, 1F).texOffs(44, 46).addBox(-2.6F, 0.5F, 1.6F, 1F, 3F, 1F),
                PartPose.offset(0F, 7F, 0F));
        PartDefinition rightLeg = hips.addOrReplaceChild("right_leg", CubeListBuilder.create().mirror().texOffs(62, 0).addBox(-2F, 0F, -2F, 4F, 7F, 4F, new CubeDeformation(0.35F)).mirror(false),
                PartPose.offset(-2F, 0F, 0F));
        PartDefinition rightShin = rightLeg.addOrReplaceChild("right_shin", CubeListBuilder.create().mirror().texOffs(110, 0).addBox(-2F, 0F, -2F, 4F, 5F, 4F, new CubeDeformation(0.2F)).texOffs(44, 40).addBox(-2F, 0F, -2F, 4F, 1F, 4F, new CubeDeformation(0.45F)).texOffs(74, 25).addBox(-2F, 5F, -3.5F, 4F, 2F, 5F).texOffs(98, 50).addBox(-2F, 6F, -4.5F, 4F, 1F, 1F).texOffs(44, 46).addBox(1.6F, 0.5F, 1.6F, 1F, 3F, 1F).mirror(false),
                PartPose.offset(0F, 7F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
