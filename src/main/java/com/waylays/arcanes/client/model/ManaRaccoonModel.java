package com.waylays.arcanes.client.model;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.errethys.ManaRaccoon;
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
 * Raccoon: a low, round-backed body on short legs, a broad head with a band across the eyes (the mask), a pointed
 * snout and small round ears, and a thick tail in rings, carried in a curve. It scurries; its head dips when it bites.
 */
public class ManaRaccoonModel extends HierarchicalModel<ManaRaccoon> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ArcanesOublies.id("mana_raccoon"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart[] legs;
    private final ModelPart[] tail;

    public ManaRaccoonModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.legs = new ModelPart[]{root.getChild("leg0"), root.getChild("leg1"), root.getChild("leg2"), root.getChild("leg3")};
        ModelPart t0 = root.getChild("tail0");
        ModelPart t1 = t0.getChild("tail1");
        this.tail = new ModelPart[]{t0, t1, t1.getChild("tail2")};
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3F, -2.5F, -5F, 6, 5, 10)
                .texOffs(0, 16).addBox(-2.5F, -3.3F, -3F, 5, 1, 6), PartPose.offset(0, 17.5F, 0));
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 24).addBox(-3F, -3F, -4F, 6, 4.5F, 4.5F)
                // The mask: a band across the face
                .texOffs(22, 24).addBox(-3.3F, -1.9F, -4.2F, 6.6F, 1.3F, 3)
                .texOffs(0, 34).addBox(-1.2F, -.6F, -6.3F, 2.4F, 1.9F, 2.5F)
                .texOffs(10, 34).addBox(-.5F, -.7F, -6.6F, 1, .8F, .4F)
                .texOffs(16, 34).addBox(-3F, -4.6F, -2F, 1.8F, 1.8F, .8F)
                .texOffs(16, 34).addBox(1.2F, -4.6F, -2F, 1.8F, 1.8F, .8F)
                .texOffs(60, 60).addBox(-2.3F, -1.8F, -4.4F, 1.1F, .8F, .3F)
                .texOffs(60, 60).addBox(1.2F, -1.8F, -4.4F, 1.1F, .8F, .3F), PartPose.offset(0, 16.5F, -5F));
        float[][] legPos = {{1.9F, -3.5F}, {-1.9F, -3.5F}, {1.9F, 3.5F}, {-1.9F, 3.5F}};
        for (int i = 0; i < 4; i++) {
            root.addOrReplaceChild("leg" + i, CubeListBuilder.create().texOffs(40, 0).addBox(-.9F, 0, -.9F, 1.8F, 4, 1.8F), PartPose.offset(legPos[i][0], 20, legPos[i][1]));
        }
        PartDefinition t0 = root.addOrReplaceChild("tail0", CubeListBuilder.create().texOffs(40, 8).addBox(-1.6F, -1.6F, 0, 3.2F, 3.2F, 3.5F),
                PartPose.offsetAndRotation(0, 16F, 4.6F, -.5F, 0, 0));
        PartDefinition t1 = t0.addOrReplaceChild("tail1", CubeListBuilder.create().texOffs(40, 16).addBox(-1.9F, -1.9F, 0, 3.8F, 3.8F, 3.2F),
                PartPose.offsetAndRotation(0, 0, 3.3F, .25F, 0, 0));
        t1.addOrReplaceChild("tail2", CubeListBuilder.create().texOffs(40, 24).addBox(-1.5F, -1.5F, 0, 3, 3, 3.2F),
                PartPose.offsetAndRotation(0, 0, 3F, .3F, 0, 0));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(ManaRaccoon entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        // The bite: a quick dip of the head
        head.xRot = headPitch * Mth.DEG_TO_RAD + Mth.sin(attackTime * Mth.PI) * .6F;
        // A scurry: quick, short steps
        float step = Mth.cos(limbSwing * 1.6F) * 1.2F * limbSwingAmount;
        legs[0].xRot = step;
        legs[1].xRot = -step;
        legs[2].xRot = -step;
        legs[3].xRot = step;
        float bob = Mth.abs(Mth.sin(limbSwing * 1.6F)) * -.5F * limbSwingAmount;
        body.y = 17.5F + bob;
        head.y = 16.5F + bob;
        tail[0].yRot = Mth.sin(ageInTicks * .12F) * .25F;
        tail[1].yRot = Mth.sin(ageInTicks * .12F - .7F) * .2F;
        tail[2].yRot = Mth.sin(ageInTicks * .12F - 1.4F) * .2F;
        tail[0].xRot = -.5F + limbSwingAmount * .3F;
    }
}
