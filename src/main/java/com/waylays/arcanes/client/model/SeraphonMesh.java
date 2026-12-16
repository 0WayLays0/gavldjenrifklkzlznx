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
 * The Séraphon's mesh: tall and slender, blue-skinned, white-haired, horned, with a long spear. Its parts, their rest pose and their cubes on its 128 x 128 skin. Written by
 * tools/bestiary_seraphon.py with tools/bestiary_kit.py; change those, not this.
 */
@SuppressWarnings("unused")
public final class SeraphonMesh {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ArcanesOublies.id("seraphon"), "main");

    private SeraphonMesh() {}

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition hips = root.addOrReplaceChild("hips", CubeListBuilder.create().texOffs(0, 67).addBox(-4F, -1F, -2.2F, 8F, 3F, 4F).texOffs(60, 59).addBox(-4.3F, -1.4F, -2.6F, 9F, 2F, 5F).texOffs(46, 86).addBox(-1F, -1.6F, -3.2F, 2F, 2F, 1F).texOffs(110, 86).addBox(-0.5F, -1.2F, -3.5F, 1F, 1F, 1F).texOffs(0, 59).addBox(-4.6F, 0.4F, -2.8F, 9F, 2F, 6F, new CubeDeformation(0.1F)).texOffs(80, 48).addBox(3.4F, -0.6F, -1.2F, 1F, 8F, 2F),
                PartPose.offset(0F, 9F, 0F));
        PartDefinition tabardFront = hips.addOrReplaceChild("tabard_front", CubeListBuilder.create().texOffs(84, 32).addBox(-3F, 0F, -0.5F, 6F, 11F, 1F).texOffs(88, 86).addBox(-3F, 0F, -0.9F, 6F, 1F, 1F, new CubeDeformation(0.012F)),
                PartPose.offsetAndRotation(0F, 1F, -2.6F, -0.04F, 0F, 0F));
        PartDefinition tabardBack = hips.addOrReplaceChild("tabard_back", CubeListBuilder.create().texOffs(32, 32).addBox(-3.5F, 0F, -0.5F, 7F, 12F, 1F),
                PartPose.offsetAndRotation(0F, 1F, 2.6F, 0.06F, 0F, 0F));
        PartDefinition torso = hips.addOrReplaceChild("torso", CubeListBuilder.create().texOffs(90, 0).addBox(-4F, -13F, -2F, 8F, 13F, 4F).texOffs(36, 48).addBox(-4F, -7.2F, -2F, 8F, 7F, 4F, new CubeDeformation(0.35F)).texOffs(34, 74).addBox(-4F, -7.6F, -2F, 8F, 1F, 4F, new CubeDeformation(0.45F)).texOffs(110, 74).addBox(-1.5F, -14.6F, -1.5F, 3F, 2F, 3F).texOffs(24, 67).addBox(-3F, -14.2F, -2.9F, 6F, 1F, 6F).texOffs(88, 59).addBox(-3.6F, -13.4F, -3.2F, 7F, 1F, 6F).texOffs(30, 59).addBox(-4.2F, -12.6F, -3.4F, 8F, 1F, 7F).texOffs(84, 86).addBox(-0.5F, -11.8F, -3.7F, 1F, 2F, 1F).texOffs(20, 90).addBox(-0.5F, -10.1F, -3.8F, 1F, 1F, 1F, new CubeDeformation(0.012F)).texOffs(12, 90).addBox(-2.6F, -11.8F, -3.6F, 1F, 1F, 1F).texOffs(12, 90).addBox(1.6F, -11.8F, -3.6F, 1F, 1F, 1F).texOffs(16, 90).addBox(-3.8F, -12F, -3.4F, 1F, 1F, 1F, new CubeDeformation(0.012F)).texOffs(16, 90).addBox(2.8F, -12F, -3.4F, 1F, 1F, 1F, new CubeDeformation(0.012F)),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0.03F, 0F, 0F));
        PartDefinition cape = torso.addOrReplaceChild("cape", CubeListBuilder.create().texOffs(64, 0).addBox(-4.5F, 0F, -0.5F, 9F, 20F, 1F).texOffs(84, 0).addBox(-5.2F, 0F, -0.2F, 2F, 18F, 1F, new CubeDeformation(0.012F)).texOffs(84, 0).addBox(3.2F, 0F, -0.2F, 2F, 18F, 1F, new CubeDeformation(0.012F)),
                PartPose.offsetAndRotation(0F, -12.6F, 2.6F, 0.1F, 0F, 0F));
        PartDefinition head = torso.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 32).addBox(-4F, -8F, -4F, 8F, 8F, 8F).texOffs(80, 86).addBox(-0.5F, -4.2F, -4.8F, 1F, 2F, 1F).texOffs(0, 48).addBox(-4.5F, -9F, -4.5F, 9F, 2F, 9F).texOffs(22, 86).addBox(-4.4F, -8F, -4.9F, 3F, 2F, 1F, new CubeDeformation(0.012F)).texOffs(116, 81).addBox(-1.2F, -8F, -4.95F, 2F, 3F, 1F, new CubeDeformation(0.012F)).texOffs(96, 81).addBox(1.4F, -8F, -4.9F, 3F, 3F, 1F, new CubeDeformation(0.012F)).texOffs(106, 86).addBox(-0.5F, -6.9F, -4.3F, 1F, 1F, 1F).texOffs(58, 74).addBox(-3.6F, -10F, -3.4F, 3F, 1F, 4F).texOffs(72, 74).addBox(0.4F, -9.8F, -1.6F, 3F, 1F, 4F).texOffs(22, 81).addBox(-2.2F, -10.2F, 0.6F, 4F, 1F, 3F).texOffs(38, 86).addBox(2.4F, -9.6F, -4.2F, 2F, 1F, 2F).texOffs(114, 0).addBox(-4.9F, -7.6F, -3.4F, 1F, 12F, 5F).mirror().texOffs(114, 0).addBox(3.9F, -7.6F, -3.4F, 1F, 12F, 5F).mirror(false),
                PartPose.offsetAndRotation(0F, -14.4F, -0.3F, -0.03F, 0F, 0F));
        PartDefinition hair = head.addOrReplaceChild("hair", CubeListBuilder.create().texOffs(48, 32).addBox(-4.6F, 0F, -0.5F, 9F, 11F, 1F).texOffs(90, 67).addBox(-4.2F, 0F, -1.4F, 8F, 6F, 1F, new CubeDeformation(0.012F)).texOffs(72, 48).addBox(-4.8F, 8F, 0.4F, 3F, 9F, 1F).texOffs(98, 32).addBox(-1.6F, 9F, 0.5F, 3F, 11F, 1F).texOffs(110, 48).addBox(1.6F, 8F, 0.4F, 3F, 8F, 1F),
                PartPose.offsetAndRotation(0F, -7.2F, 4.5F, 0.12F, 0F, 0F));
        PartDefinition leftEar = head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(14, 86).addBox(0F, -1F, -0.5F, 3F, 2F, 1F).texOffs(58, 86).addBox(2.4F, -2.2F, -0.5F, 2F, 2F, 1F, new CubeDeformation(0.012F)),
                PartPose.offsetAndRotation(4F, -4.4F, 0.2F, 0.25F, -0.45F, -0.35F));
        PartDefinition rightEar = head.addOrReplaceChild("right_ear", CubeListBuilder.create().mirror().texOffs(14, 86).addBox(-3F, -1F, -0.5F, 3F, 2F, 1F).texOffs(58, 86).addBox(-4.4F, -2.2F, -0.5F, 2F, 2F, 1F, new CubeDeformation(0.012F)).mirror(false),
                PartPose.offsetAndRotation(-4F, -4.4F, 0.2F, 0.25F, 0.45F, 0.35F));
        PartDefinition leftEarring = head.addOrReplaceChild("left_earring", CubeListBuilder.create().texOffs(118, 86).addBox(-0.5F, 0F, -0.5F, 1F, 1F, 1F).texOffs(76, 86).addBox(-1.2F, 0.8F, -0.5F, 1F, 2F, 1F, new CubeDeformation(0.012F)).texOffs(122, 86).addBox(-0.9F, 2.6F, -0.5F, 1F, 1F, 1F).texOffs(0, 90).addBox(0.1F, 3.3F, -0.5F, 1F, 1F, 1F).texOffs(4, 90).addBox(0.9F, 2.9F, -0.5F, 1F, 1F, 1F, new CubeDeformation(0.012F)),
                PartPose.offset(4.5F, -3F, 0.4F));
        PartDefinition rightEarring = head.addOrReplaceChild("right_earring", CubeListBuilder.create().mirror().texOffs(118, 86).addBox(-0.5F, 0F, -0.5F, 1F, 1F, 1F).texOffs(76, 86).addBox(0.2F, 0.8F, -0.5F, 1F, 2F, 1F, new CubeDeformation(0.012F)).texOffs(122, 86).addBox(-0.1F, 2.6F, -0.5F, 1F, 1F, 1F).texOffs(0, 90).addBox(-1.1F, 3.3F, -0.5F, 1F, 1F, 1F).texOffs(4, 90).addBox(-1.9F, 2.9F, -0.5F, 1F, 1F, 1F, new CubeDeformation(0.012F)).mirror(false),
                PartPose.offset(-4.5F, -3F, 0.4F));
        PartDefinition leftHorn = head.addOrReplaceChild("left_horn", CubeListBuilder.create().texOffs(0, 81).addBox(-1F, -3F, -1F, 2F, 3F, 2F).texOffs(30, 86).addBox(-1F, -1F, -1F, 2F, 1F, 2F, new CubeDeformation(0.25F)),
                PartPose.offsetAndRotation(2.7F, -8.2F, -2.4F, -0.3F, 0F, 0.52F));
        PartDefinition leftHorn2 = leftHorn.addOrReplaceChild("left_horn2", CubeListBuilder.create().texOffs(8, 81).addBox(-1F, -3F, -1F, 2F, 3F, 2F),
                PartPose.offsetAndRotation(0F, -3F, 0F, -0.45F, 0F, 0.05F));
        PartDefinition leftHorn3 = leftHorn2.addOrReplaceChild("left_horn3", CubeListBuilder.create().texOffs(122, 81).addBox(-0.5F, -3F, -0.5F, 1F, 3F, 1F).texOffs(8, 90).addBox(-0.5F, -0.6F, -0.5F, 1F, 1F, 1F, new CubeDeformation(0.2F)),
                PartPose.offsetAndRotation(0F, -3F, 0F, -0.55F, 0F, 0F));
        PartDefinition leftHorn4 = leftHorn3.addOrReplaceChild("left_horn4", CubeListBuilder.create().texOffs(0, 86).addBox(-0.5F, -2.5F, -0.5F, 1F, 3F, 1F),
                PartPose.offsetAndRotation(0F, -3F, 0F, -0.6F, 0F, 0F));
        PartDefinition rightHorn = head.addOrReplaceChild("right_horn", CubeListBuilder.create().mirror().texOffs(0, 81).addBox(-1F, -3F, -1F, 2F, 3F, 2F).texOffs(30, 86).addBox(-1F, -1F, -1F, 2F, 1F, 2F, new CubeDeformation(0.25F)).mirror(false),
                PartPose.offsetAndRotation(-2.7F, -8.2F, -2.4F, -0.3F, 0F, -0.52F));
        PartDefinition rightHorn2 = rightHorn.addOrReplaceChild("right_horn2", CubeListBuilder.create().mirror().texOffs(8, 81).addBox(-1F, -3F, -1F, 2F, 3F, 2F).mirror(false),
                PartPose.offsetAndRotation(0F, -3F, 0F, -0.45F, 0F, -0.05F));
        PartDefinition rightHorn3 = rightHorn2.addOrReplaceChild("right_horn3", CubeListBuilder.create().mirror().texOffs(122, 81).addBox(-0.5F, -3F, -0.5F, 1F, 3F, 1F).texOffs(8, 90).addBox(-0.5F, -0.6F, -0.5F, 1F, 1F, 1F, new CubeDeformation(0.2F)).mirror(false),
                PartPose.offsetAndRotation(0F, -3F, 0F, -0.55F, 0F, 0F));
        PartDefinition rightHorn4 = rightHorn3.addOrReplaceChild("right_horn4", CubeListBuilder.create().mirror().texOffs(0, 86).addBox(-0.5F, -2.5F, -0.5F, 1F, 3F, 1F).mirror(false),
                PartPose.offsetAndRotation(0F, -3F, 0F, -0.6F, 0F, 0F));
        PartDefinition leftArm = torso.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(60, 48).addBox(-1.5F, -1F, -1.5F, 3F, 7F, 3F).texOffs(70, 67).addBox(-2.6F, -2.6F, -2.6F, 5F, 2F, 5F).texOffs(48, 67).addBox(-2.2F, -1F, -2.8F, 6F, 2F, 5F, new CubeDeformation(0.05F)).texOffs(12, 74).addBox(-2.2F, 0.7F, -2.8F, 6F, 1F, 5F, new CubeDeformation(0.1F)).texOffs(48, 81).addBox(-1.5F, 3.2F, -1.5F, 3F, 1F, 3F, new CubeDeformation(0.22F)),
                PartPose.offsetAndRotation(5.6F, -11.8F, 0F, -0.1F, 0F, -0.08F));
        PartDefinition leftForearm = leftArm.addOrReplaceChild("left_forearm", CubeListBuilder.create().texOffs(86, 48).addBox(-1.5F, 0F, -1.5F, 3F, 6F, 3F).texOffs(60, 81).addBox(-1.5F, 1.2F, -1.5F, 3F, 1F, 3F, new CubeDeformation(0.3F)).texOffs(86, 74).addBox(-1.5F, 2.4F, -1.5F, 3F, 2F, 3F, new CubeDeformation(0.2F)).texOffs(98, 74).addBox(-1.5F, 5.4F, -1.5F, 3F, 2F, 3F, new CubeDeformation(0.06F)),
                PartPose.offsetAndRotation(0F, 6F, 0F, -0.3F, 0F, 0F));
        PartDefinition rightArm = torso.addOrReplaceChild("right_arm", CubeListBuilder.create().mirror().texOffs(60, 48).addBox(-1.5F, -1F, -1.5F, 3F, 7F, 3F).texOffs(70, 67).addBox(-2.4F, -2.6F, -2.6F, 5F, 2F, 5F).texOffs(48, 67).addBox(-3.8F, -1F, -2.8F, 6F, 2F, 5F, new CubeDeformation(0.05F)).texOffs(12, 74).addBox(-3.8F, 0.7F, -2.8F, 6F, 1F, 5F, new CubeDeformation(0.1F)).texOffs(48, 81).addBox(-1.5F, 3.2F, -1.5F, 3F, 1F, 3F, new CubeDeformation(0.22F)).mirror(false),
                PartPose.offsetAndRotation(-5.6F, -11.8F, 0F, -0.4F, 0F, 0.08F));
        PartDefinition rightForearm = rightArm.addOrReplaceChild("right_forearm", CubeListBuilder.create().mirror().texOffs(86, 48).addBox(-1.5F, 0F, -1.5F, 3F, 6F, 3F).texOffs(60, 81).addBox(-1.5F, 1.2F, -1.5F, 3F, 1F, 3F, new CubeDeformation(0.3F)).texOffs(86, 74).addBox(-1.5F, 2.4F, -1.5F, 3F, 2F, 3F, new CubeDeformation(0.2F)).texOffs(98, 74).addBox(-1.5F, 5.4F, -1.5F, 3F, 2F, 3F, new CubeDeformation(0.06F)).mirror(false),
                PartPose.offsetAndRotation(0F, 6F, 0F, -0.6F, 0F, 0F));
        PartDefinition spear = rightForearm.addOrReplaceChild("spear", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, -0.5F, -20F, 1F, 1F, 31F).texOffs(70, 86).addBox(-0.5F, -0.5F, -21.5F, 1F, 1F, 2F, new CubeDeformation(0.28F)).texOffs(114, 86).addBox(-0.5F, -0.5F, -22.6F, 1F, 1F, 1F, new CubeDeformation(0.45F)).texOffs(104, 81).addBox(-0.5F, -1F, -24.5F, 1F, 2F, 2F).texOffs(0, 74).addBox(-0.5F, -2F, -27F, 1F, 4F, 3F, new CubeDeformation(0.012F)).texOffs(16, 81).addBox(-0.5F, -1.5F, -29F, 1F, 3F, 2F).texOffs(110, 81).addBox(-0.5F, -1F, -31F, 1F, 2F, 2F).texOffs(64, 86).addBox(-0.5F, -0.5F, -32.5F, 1F, 1F, 2F, new CubeDeformation(0.012F)).texOffs(24, 90).addBox(-0.5F, -2.8F, -23F, 1F, 1F, 1F).texOffs(24, 90).addBox(-0.5F, 1.8F, -23F, 1F, 1F, 1F).texOffs(8, 74).addBox(-0.5F, 0.6F, -20.4F, 1F, 6F, 1F).texOffs(102, 86).addBox(-0.5F, -0.5F, -11F, 1F, 1F, 1F, new CubeDeformation(0.2F)).texOffs(102, 86).addBox(-0.5F, -0.5F, -8F, 1F, 1F, 1F, new CubeDeformation(0.2F)).texOffs(52, 86).addBox(-0.5F, -0.5F, 9.5F, 1F, 1F, 2F, new CubeDeformation(0.25F)),
                PartPose.offsetAndRotation(0F, 6F, -0.5F, -0.5F, 0F, 0F));
        PartDefinition leftLeg = hips.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(68, 32).addBox(-2F, 0F, -2F, 4F, 8F, 4F).texOffs(4, 86).addBox(-2.2F, 6.6F, -2.6F, 4F, 2F, 1F),
                PartPose.offsetAndRotation(2.3F, 0F, 0F, 0F, 0F, -0.03F));
        PartDefinition leftShin = leftLeg.addOrReplaceChild("left_shin", CubeListBuilder.create().texOffs(98, 48).addBox(-1.6F, 0F, -1.6F, 3F, 6F, 3F).texOffs(72, 81).addBox(-1.6F, 0.8F, -1.6F, 3F, 1F, 3F, new CubeDeformation(0.25F)).texOffs(84, 81).addBox(-1.6F, 3F, -1.6F, 3F, 1F, 3F, new CubeDeformation(0.25F)).texOffs(108, 67).addBox(-1.6F, 5.5F, -3.6F, 3F, 2F, 5F, new CubeDeformation(0.04F)).texOffs(36, 81).addBox(-1.6F, 5.2F, -1.6F, 3F, 1F, 3F, new CubeDeformation(0.2F)),
                PartPose.offsetAndRotation(0F, 7.5F, 0F, 0F, 0F, 0.03F));
        PartDefinition rightLeg = hips.addOrReplaceChild("right_leg", CubeListBuilder.create().mirror().texOffs(68, 32).addBox(-2F, 0F, -2F, 4F, 8F, 4F).texOffs(4, 86).addBox(-1.8F, 6.6F, -2.6F, 4F, 2F, 1F).mirror(false),
                PartPose.offsetAndRotation(-2.3F, 0F, 0F, 0F, 0F, 0.03F));
        PartDefinition rightShin = rightLeg.addOrReplaceChild("right_shin", CubeListBuilder.create().mirror().texOffs(98, 48).addBox(-1.4F, 0F, -1.6F, 3F, 6F, 3F).texOffs(72, 81).addBox(-1.4F, 0.8F, -1.6F, 3F, 1F, 3F, new CubeDeformation(0.25F)).texOffs(84, 81).addBox(-1.4F, 3F, -1.6F, 3F, 1F, 3F, new CubeDeformation(0.25F)).texOffs(108, 67).addBox(-1.4F, 5.5F, -3.6F, 3F, 2F, 5F, new CubeDeformation(0.04F)).texOffs(36, 81).addBox(-1.4F, 5.2F, -1.6F, 3F, 1F, 3F, new CubeDeformation(0.2F)).mirror(false),
                PartPose.offsetAndRotation(0F, 7.5F, 0F, 0F, 0F, -0.03F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
