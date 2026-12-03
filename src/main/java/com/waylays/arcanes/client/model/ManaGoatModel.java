package com.waylays.arcanes.client.model;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.errethys.ManaGoat;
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
 * Goat: a deep-chested body on long, sure legs, a long head with a beard, ears out to the sides and two horns swept
 * back in curves; a short tail flicking up. It lowers its head to butt and keeps it down, horns first, while it paws
 * the ground and charges.
 */
public class ManaGoatModel extends HierarchicalModel<ManaGoat> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ArcanesOublies.id("mana_goat"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart[] legs;
    private final ModelPart tail;

    public ManaGoatModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.legs = new ModelPart[]{root.getChild("leg0"), root.getChild("leg1"), root.getChild("leg2"), root.getChild("leg3")};
        this.tail = root.getChild("tail");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.5F, -3.5F, -6.5F, 7, 7, 13)
                // A shaggy ridge along the back
                .texOffs(0, 20).addBox(-2.5F, -4.3F, -5.5F, 5, 1, 9), PartPose.offset(0, 12.5F, 0));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 30).addBox(-2.3F, -2.5F, -3.5F, 4.6F, 4.5F, 4)
                .texOffs(18, 30).addBox(-1.7F, -1.4F, -7F, 3.4F, 3, 3.8F)
                // The beard
                .texOffs(34, 30).addBox(-.9F, 1.4F, -6.5F, 1.8F, 3, 1.5F)
                // Ears out to the sides
                .texOffs(42, 30).addBox(-5F, -1.6F, -1.5F, 2.8F, 1, 1.4F)
                .texOffs(42, 30).addBox(2.2F, -1.6F, -1.5F, 2.8F, 1, 1.4F)
                .texOffs(60, 60).addBox(-2.45F, -1.4F, -2.8F, .3F, .8F, 1)
                .texOffs(60, 60).addBox(2.15F, -1.4F, -2.8F, .3F, .8F, 1), PartPose.offset(0, 9F, -6F));
        // The horns, swept back
        for (int side = -1; side <= 1; side += 2) {
            PartDefinition horn = head.addOrReplaceChild(side < 0 ? "right_horn" : "left_horn", CubeListBuilder.create()
                    .texOffs(0, 40).addBox(-.75F, -4F, -.75F, 1.5F, 4.2F, 1.5F), PartPose.offsetAndRotation(side * 1.3F, -2.2F, -1.6F, -.75F, 0, side * .18F));
            horn.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(8, 40).addBox(-.55F, -3F, -.55F, 1.1F, 3.2F, 1.1F),
                    PartPose.offsetAndRotation(0, -3.8F, 0, -.7F, 0, 0));
        }
        float[][] legPos = {{2.2F, -4.8F}, {-2.2F, -4.8F}, {2.2F, 4.8F}, {-2.2F, 4.8F}};
        for (int i = 0; i < 4; i++) {
            root.addOrReplaceChild("leg" + i, CubeListBuilder.create().texOffs(40, 0).addBox(-1.1F, 0, -1.1F, 2.2F, 8, 2.2F), PartPose.offset(legPos[i][0], 16, legPos[i][1]));
        }
        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(50, 0).addBox(-.8F, -.5F, 0, 1.6F, 1, 2.4F), PartPose.offsetAndRotation(0, 9.8F, 6.3F, .6F, 0, 0));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(ManaGoat entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        boolean charging = entity.isCharging();
        head.yRot = charging ? 0 : netHeadYaw * Mth.DEG_TO_RAD;
        // Head down, horns first, while it charges; a butt is a quick dip
        head.xRot = charging ? .85F : headPitch * Mth.DEG_TO_RAD + Mth.sin(attackTime * Mth.PI) * .9F;
        head.y = charging ? 10.5F : 9F;
        float speed = charging ? 1.6F : 1F;
        float stride = Mth.cos(limbSwing * .9F * speed);
        legs[0].xRot = stride * 1.1F * limbSwingAmount;
        legs[1].xRot = -stride * 1.1F * limbSwingAmount;
        legs[2].xRot = -stride * 1.1F * limbSwingAmount;
        legs[3].xRot = stride * 1.1F * limbSwingAmount;
        if (charging && limbSwingAmount < .1F) {
            // Pawing the ground before the charge
            legs[0].xRot = -.5F + Mth.sin(ageInTicks * 1.2F) * .5F;
        }
        body.xRot = charging ? .08F : 0;
        tail.xRot = .6F + Mth.sin(ageInTicks * .4F) * .2F + limbSwingAmount * .4F;
    }
}
