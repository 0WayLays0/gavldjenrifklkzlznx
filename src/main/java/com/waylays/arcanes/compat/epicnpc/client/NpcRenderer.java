package com.waylays.arcanes.compat.epicnpc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.compat.epicnpc.Cnpc;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.client.model.Meshes;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.mesh.HumanoidMesh;
import yesman.epicfight.client.renderer.patched.entity.PHumanoidRenderer;
import yesman.epicfight.client.renderer.patched.layer.PatchedItemInHandLayer;
import yesman.epicfight.client.renderer.patched.layer.PatchedLayer;
import yesman.epicfight.client.renderer.patched.layer.WearableItemLayer;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

import java.util.Set;

/**
 * Epic Fight's renderer for Custom NPCs' NPCs. It draws the NPC's Epic Fight body with Custom NPCs' texture, like
 * Epic Fight's player renderer, but picks the body that fits the skin or the mob the NPC is disguised as (see
 * {@link EpicNpcClient}), shows the layers of the skin (hat, jacket, sleeves, trouser legs) over every part not hidden
 * in Custom NPCs' model menu, keeps the size set in its display menu, and draws the weapon and armour of disguised NPCs
 * (Custom NPCs then draws them through a layer Epic Fight does not know).
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public final class NpcRenderer extends PHumanoidRenderer<LivingEntity, LivingEntityPatch<LivingEntity>, HumanoidModel<LivingEntity>,
        LivingEntityRenderer<LivingEntity, HumanoidModel<LivingEntity>>, HumanoidMesh> {
    /** The layers of the skin shown on the last NPC drawn (bits: hat, jacket, left sleeve, right sleeve, left and right trouser legs), for the client test. */
    private static volatile int lastLayers = -1;
    /** How many NPCs this renderer has drawn, for the client test. */
    private static volatile int drawn;
    private final PatchedLayer heldItems = new PatchedItemInHandLayer<>();
    private final PatchedLayer armour;
    private boolean warned;

    public NpcRenderer(EntityRendererProvider.Context context, EntityType<?> type) {
        super(Meshes.BIPED, context, type);
        this.armour = new WearableItemLayer<>(Meshes.BIPED, false, context.getModelManager());
        this.addCustomLayer(new DisguiseLayer());
        // Custom NPCs' 3D headwear is drawn on its own model, which does not follow Epic Fight's animations (Epic Fight
        // would draw it standing still at the feet's height): the hat of Epic Fight's body, which follows the head,
        // stands for it (see prepareModel)
        Class<?> headwear = Cnpc.type("noppes.npcs.client.layer.LayerHeadwear");
        if (headwear != null) {
            this.addPatchedLayerAlways(headwear, new NoLayer());
        }
    }

    @Override
    public AssetAccessor<HumanoidMesh> getMeshProvider(LivingEntityPatch<LivingEntity> patch) {
        return EpicNpcClient.meshOf(patch.getOriginal());
    }

    @Override
    protected void prepareModel(HumanoidMesh mesh, LivingEntity entity, LivingEntityPatch<LivingEntity> patch,
            LivingEntityRenderer<LivingEntity, HumanoidModel<LivingEntity>> renderer) {
        super.prepareModel(mesh, entity, patch, renderer);
        if (Cnpc.disguise(entity) != null) {
            return;
        }
        // Each part with the layer of the skin over it, unless hidden in Custom NPCs' model menu, as Custom NPCs' own
        // renderer does. Not read off Custom NPCs' model: Epic Fight draws this NPC in its stead, so that model holds what
        // was set for the last NPC Custom NPCs drew itself, and its 3D headwear (not drawn here) hides the flat hat on it.
        Set<String> hidden = Cnpc.hiddenParts(entity);
        boolean head = !hidden.contains("HEAD"), body = !hidden.contains("BODY");
        boolean leftArm = !hidden.contains("LEFT_ARM"), rightArm = !hidden.contains("RIGHT_ARM");
        boolean leftLeg = !hidden.contains("LEFT_LEG"), rightLeg = !hidden.contains("RIGHT_LEG");
        if (mesh.head != null) mesh.head.setHidden(!head);
        if (mesh.hat != null) mesh.hat.setHidden(!head);
        if (mesh.torso != null) mesh.torso.setHidden(!body);
        if (mesh.jacket != null) mesh.jacket.setHidden(!body);
        if (mesh.leftArm != null) mesh.leftArm.setHidden(!leftArm);
        if (mesh.leftSleeve != null) mesh.leftSleeve.setHidden(!leftArm);
        if (mesh.rightArm != null) mesh.rightArm.setHidden(!rightArm);
        if (mesh.rightSleeve != null) mesh.rightSleeve.setHidden(!rightArm);
        if (mesh.leftLeg != null) mesh.leftLeg.setHidden(!leftLeg);
        if (mesh.leftPants != null) mesh.leftPants.setHidden(!leftLeg);
        if (mesh.rightLeg != null) mesh.rightLeg.setHidden(!rightLeg);
        if (mesh.rightPants != null) mesh.rightPants.setHidden(!rightLeg);
        lastLayers = (mesh.hat != null && head ? 1 : 0) | (mesh.jacket != null && body ? 2 : 0) | (mesh.leftSleeve != null && leftArm ? 4 : 0)
                | (mesh.rightSleeve != null && rightArm ? 8 : 0) | (mesh.leftPants != null && leftLeg ? 16 : 0) | (mesh.rightPants != null && rightLeg ? 32 : 0);
        drawn++;
    }

    /** The layers of the skin shown on the last NPC drawn, as bits (63: all six), or -1 before any. */
    public static int lastLayers() {
        return lastLayers;
    }

    /** How many times an NPC without a disguise was drawn by Epic Fight. */
    public static int drawn() {
        return drawn;
    }

    @Override
    public void mulPoseStack(PoseStack poseStack, Armature armature, LivingEntity entity, LivingEntityPatch<LivingEntity> patch, float partialTicks) {
        super.mulPoseStack(poseStack, armature, entity, patch, partialTicks);
        int size = Cnpc.size(entity);
        if (size > 0 && size != 5) {
            float scale = size / 5.0F;
            poseStack.scale(scale, scale, scale);
        }
    }

    /** A layer of Custom NPCs' that Epic Fight does not draw. */
    private static final class NoLayer extends PatchedLayer<LivingEntity, LivingEntityPatch<LivingEntity>, HumanoidModel<LivingEntity>,
            RenderLayer<LivingEntity, HumanoidModel<LivingEntity>>> {
        @Override
        protected void renderLayer(LivingEntityPatch<LivingEntity> patch, LivingEntity entity, RenderLayer<LivingEntity, HumanoidModel<LivingEntity>> vanillaLayer,
                PoseStack poseStack, MultiBufferSource buffer, int packedLight, OpenMatrix4f[] poses, float bob, float yRot, float xRot, float partialTicks) {
        }
    }

    /** The weapon and armour of a disguised NPC. */
    private final class DisguiseLayer extends PatchedLayer<LivingEntity, LivingEntityPatch<LivingEntity>, HumanoidModel<LivingEntity>,
            RenderLayer<LivingEntity, HumanoidModel<LivingEntity>>> {
        @Override
        protected void renderLayer(LivingEntityPatch<LivingEntity> patch, LivingEntity entity, RenderLayer<LivingEntity, HumanoidModel<LivingEntity>> vanillaLayer,
                PoseStack poseStack, MultiBufferSource buffer, int packedLight, OpenMatrix4f[] poses, float bob, float yRot, float xRot, float partialTicks) {
            if (Cnpc.disguise(entity) == null) {
                return;
            }
            try {
                NpcRenderer.this.heldItems.renderLayer(entity, patch, null, poseStack, buffer, packedLight, poses, bob, yRot, xRot, partialTicks);
                Object layer = Cnpc.publicField(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity), "armorLayer");
                if (layer instanceof HumanoidArmorLayer armorLayer) {
                    NpcRenderer.this.armour.renderLayer(entity, patch, armorLayer, poseStack, buffer, packedLight, poses, bob, yRot, xRot, partialTicks);
                }
            } catch (RuntimeException ex) {
                if (!NpcRenderer.this.warned) {
                    NpcRenderer.this.warned = true;
                    ArcanesOublies.LOGGER.warn("The weapon or armour of a disguised NPC could not be drawn with Epic Fight: {}", ex.toString());
                }
            }
        }
    }
}
