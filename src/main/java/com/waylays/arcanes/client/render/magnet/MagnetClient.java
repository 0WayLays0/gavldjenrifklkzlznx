package com.waylays.arcanes.client.render.magnet;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.terra.StoneArmor;
import com.waylays.arcanes.entity.magnet.MagnetForms;
import com.waylays.arcanes.entity.magnet.MagnetScene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderArmEvent;

/** One's own arm in the first person: the iron on it, over the arm the game draws. */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class MagnetClient {
    private MagnetClient() {}

    @SubscribeEvent
    public static void arm(RenderArmEvent event) {
        AbstractClientPlayer player = event.getPlayer();
        MagnetScene armor = MagnetForms.armor(player);
        if (event.isCanceled() || armor == null || !(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) {
            return;
        }
        // As PlayerRenderer poses a hand
        PlayerModel<AbstractClientPlayer> model = renderer.getModel();
        model.attackTime = 0;
        model.crouching = false;
        model.swimAmount = 0;
        model.setupAnim(player, 0, 0, 0, 0, 0);
        boolean right = event.getArm() == HumanoidArm.RIGHT;
        ModelPart bone = right ? model.rightArm : model.leftArm;
        bone.xRot = 0;
        PoseStack ps = event.getPoseStack();
        SceneBuffers b = SceneBuffers.begin();
        ps.pushPose();
        bone.translateAndRotate(ps);
        IronArmor.worn(ps, b, right ? StoneArmor.Part.RIGHT_ARM : StoneArmor.Part.LEFT_ARM, armor, Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true), event.getPackedLight());
        ps.popPose();
        b.flush(event.getMultiBufferSource());
    }
}
