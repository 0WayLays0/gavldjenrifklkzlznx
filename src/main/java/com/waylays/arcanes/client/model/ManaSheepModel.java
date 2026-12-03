package com.waylays.arcanes.client.model;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.errethys.ManaSheep;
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
 * Sheep: a deep fleece in rounded tiers over a short body, a narrow head under a woolly cap with drooping ears, and
 * thin legs. It plods; when it bleats it throws its head up.
 */
public class ManaSheepModel extends HierarchicalModel<ManaSheep> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ArcanesOublies.id("mana_sheep"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart[] legs;

    public ManaSheepModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.legs = new ModelPart[]{root.getChild("leg0"), root.getChild("leg1"), root.getChild("leg2"), root.getChild("leg3")};
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                // The fleece, in rounded tiers
                .texOffs(0, 0).addBox(-4.5F, -4F, -6.5F, 9, 8, 13)
                .texOffs(0, 22).addBox(-3.8F, -5.2F, -5.5F, 7.6F, 1.4F, 11)
                .texOffs(0, 36).addBox(-5.1F, -2.5F, -5.5F, 10.2F, 4.5F, 11), PartPose.offset(0, 13.5F, .5F));
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(36, 22).addBox(-2F, -2.2F, -5.2F, 4, 4.4F, 5.6F)
                // The woolly cap
                .texOffs(36, 36).addBox(-2.6F, -3.4F, -3.2F, 5.2F, 2.2F, 3.6F)
                // Drooping ears
                .texOffs(46, 0).addBox(-4.3F, -1.2F, -2F, 2.4F, 1, 1.4F)
                .texOffs(46, 0).addBox(1.9F, -1.2F, -2F, 2.4F, 1, 1.4F)
                .texOffs(60, 60).addBox(-2.15F, -1.1F, -4.2F, .3F, .8F, 1)
                .texOffs(60, 60).addBox(1.85F, -1.1F, -4.2F, .3F, .8F, 1), PartPose.offset(0, 10.5F, -6.5F));
        float[][] legPos = {{2.6F, -4.2F}, {-2.6F, -4.2F}, {2.6F, 5F}, {-2.6F, 5F}};
        for (int i = 0; i < 4; i++) {
            root.addOrReplaceChild("leg" + i, CubeListBuilder.create().texOffs(46, 4).addBox(-1.1F, 0, -1.1F, 2.2F, 7, 2.2F), PartPose.offset(legPos[i][0], 17, legPos[i][1]));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(ManaSheep entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        float bleat = entity.bleatProgress(ageInTicks - entity.tickCount);
        if (bleat >= 0) {
            // The head thrown up for the bleat
            head.xRot -= Mth.sin(bleat * Mth.PI) * .7F;
        }
        float stride = Mth.cos(limbSwing * .6662F) * 1.2F * limbSwingAmount;
        legs[0].xRot = stride;
        legs[1].xRot = -stride;
        legs[2].xRot = -stride;
        legs[3].xRot = stride;
        body.zRot = Mth.sin(limbSwing * .6662F) * .04F * limbSwingAmount;
    }
}
