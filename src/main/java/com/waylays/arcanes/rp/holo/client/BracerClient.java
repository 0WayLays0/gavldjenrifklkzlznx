package com.waylays.arcanes.rp.holo.client;

import com.waylays.arcanes.client.ClientAnimations;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.rp.bracer.Bracer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** The staff's bracer on this client: a right click with an empty hand opens it (at nothing, or crouched before a block); then its light is drawn in the place of the hands. */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class BracerClient {
    private BracerClient() {}

    /** How far its panes are unfolded, {@code t} ticks after it was opened. */
    static float unfolded(float t) {
        float k = Mth.clamp((t - 2) / 8, 0, 1);
        return 1 - (1 - k) * (1 - k) * (1 - k);
    }

    @SubscribeEvent
    public static void use(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        if (!event.isUseItem() || event.isCanceled() || event.getHand() != InteractionHand.MAIN_HAND || me == null || me.isSpectator() || !me.getMainHandItem().isEmpty()
                || mc.hitResult != null && mc.hitResult.getType() != net.minecraft.world.phys.HitResult.Type.MISS && !me.isShiftKeyDown() || Bracer.worn(me).isEmpty()) {
            return;
        }
        PacketDistributor.sendToServer(new Bracer.Turn(true));
        event.setSwingHand(false);
        event.setCanceled(true);
    }

    public static void opened() {
        if (Minecraft.getInstance().player != null) {
            // A spell's gesture still going would have the arm elsewhere
            ClientAnimations.stop(Minecraft.getInstance().player);
        }
        Minecraft.getInstance().setScreen(new BracerScreen());
    }

    @SubscribeEvent
    public static void hand(RenderHandEvent event) {
        if (Minecraft.getInstance().screen instanceof BracerScreen s) {
            event.setCanceled(true);
            if (event.getHand() == InteractionHand.MAIN_HAND) {
                s.draw(event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), event.getPartialTick());
            }
        }
    }

    /** Whoever reads it holds that arm out before their chest (after the model has set its usual pose). */
    public static void pose(HumanoidModel<?> model, LivingEntity e, float pt) {
        if (!(e instanceof Player)) {
            return;
        }
        long since = Bracer.since(Bracer.worn(e));
        if (since < 0) {
            return;
        }
        float k = Mth.clamp((e.level().getGameTime() - since + pt) / 6, 0, 1);
        k = k * k * (3 - 2 * k);
        model.leftArm.xRot = Mth.lerp(k, model.leftArm.xRot, -.70f);
        model.leftArm.yRot = Mth.lerp(k, model.leftArm.yRot, .40f);
        model.leftArm.zRot = Mth.lerp(k, model.leftArm.zRot, 0);
        // The other hand over it
        model.rightArm.xRot = Mth.lerp(k, model.rightArm.xRot, -.62f);
        model.rightArm.yRot = Mth.lerp(k, model.rightArm.yRot, -.45f);
    }
}
