package com.waylays.arcanes.client.model;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.errethys.ManaGorilla;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Gorilla: a huge chest and shoulders leaning forward over short, thick legs, long arms ending in heavy fists that it
 * walks on, and a low head with a heavy brow and a broad muzzle. It punches with one arm, then the other; to pound
 * the ground it rears up with both fists high and brings them down together.
 */
public class ManaGorillaModel extends HierarchicalModel<ManaGorilla> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ArcanesOublies.id("mana_gorilla"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;

    public ManaGorillaModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.leftArm = root.getChild("left_arm");
        this.rightArm = root.getChild("right_arm");
        this.leftLeg = root.getChild("left_leg");
        this.rightLeg = root.getChild("right_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                // Chest and shoulders
                .texOffs(0, 0).addBox(-6.5F, -5F, -4.5F, 13, 9, 9)
                // Belly and hips
                .texOffs(0, 18).addBox(-5F, 4F, -3F, 10, 6, 7), PartPose.offsetAndRotation(0, 7F, 0, .45F, 0, 0));
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 32).addBox(-3.5F, -4F, -4F, 7, 6.5F, 6)
                // The heavy brow
                .texOffs(26, 32).addBox(-3.7F, -4.4F, -4.6F, 7.4F, 1.5F, 1.6F)
                // The muzzle
                .texOffs(26, 36).addBox(-2.6F, -.3F, -5.6F, 5.2F, 3, 2)
                .texOffs(60, 60).addBox(-2.6F, -2.6F, -4.15F, 1.4F, .8F, .2F)
                .texOffs(60, 60).addBox(1.2F, -2.6F, -4.15F, 1.4F, .8F, .2F), PartPose.offset(0, 3.5F, -5F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(36, 0).addBox(-2F, -1.5F, -2F, 4, 16, 4)
                .texOffs(36, 20).addBox(-2.6F, 14F, -2.6F, 5.2F, 5.5F, 5.2F), PartPose.offset(7.8F, 4.5F, -2.5F));
        root.addOrReplaceChild("right_arm", CubeListBuilder.create().mirror()
                .texOffs(36, 0).addBox(-2F, -1.5F, -2F, 4, 16, 4)
                .texOffs(36, 20).addBox(-2.6F, 14F, -2.6F, 5.2F, 5.5F, 5.2F), PartPose.offset(-7.8F, 4.5F, -2.5F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 46).addBox(-2F, 0, -2F, 4, 8, 4), PartPose.offset(3.2F, 16, 3.5F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().mirror().texOffs(0, 46).addBox(-2F, 0, -2F, 4, 8, 4), PartPose.offset(-3.2F, 16, 3.5F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(ManaGorilla entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        // Knuckle-walking: each arm with the leg across from it
        float stride = Mth.cos(limbSwing * .7F) * limbSwingAmount;
        leftArm.xRot = -stride * .8F;
        rightArm.xRot = stride * .8F;
        leftArm.zRot = -.08F;
        rightArm.zRot = .08F;
        leftLeg.xRot = stride * .9F;
        rightLeg.xRot = -stride * .9F;
        body.xRot = .45F;
        head.y = 3.5F;
        float pound = entity.poundProgress(ageInTicks - entity.tickCount);
        if (pound >= 0) {
            float wind = (float) ManaGorilla.POUND_WIND_UP / ManaGorilla.POUND_ANIM;
            float raise;
            if (pound < wind) {
                // Rearing up, both fists going high
                raise = Mth.sin(pound / wind * Mth.HALF_PI);
            } else {
                // The fists come down, fast, and rest a moment on the ground
                raise = Math.max(0, 1 - (pound - wind) / (1 - wind) * 3);
            }
            leftArm.xRot = -2.9F * raise;
            rightArm.xRot = -2.9F * raise;
            leftArm.zRot = -.25F * raise;
            rightArm.zRot = .25F * raise;
            body.xRot = .45F - .55F * raise;
            head.y = 3.5F - 2.5F * raise;
            return;
        }
        if (attackTime > 0) {
            // A punch, with the right arm or the left in turn
            float swing = Mth.sin(attackTime * Mth.PI);
            // The tick the swing began tells the blows apart: one arm, then the other
            ModelPart arm = ((entity.tickCount - entity.swingTime) / 20) % 2 == 0 ? rightArm : leftArm;
            arm.xRot = -1.8F * swing;
        }
    }
}
