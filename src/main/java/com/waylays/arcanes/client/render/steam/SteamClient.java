package com.waylays.arcanes.client.render.steam;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.entity.steam.ArmForm;
import com.waylays.arcanes.entity.steam.SteamForms;
import com.waylays.arcanes.entity.steam.SteamScene;
import com.waylays.arcanes.network.ArmPackets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.io.IOException;

/**
 * Arcane Steampunk on the client: its shader; the arcane prosthesis in place of an arm, seen by others and by its own
 * bearer; and what their clicks do with it: a right click, nothing in hand, opens its panel; a left click uses it.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class SteamClient {
    /** When (game time) the arm can be used again, as far as this client knows: the server has the last word. */
    private static long readyAt;
    /** The button has been let go since the claw or the spring was last used: held down, those do not go on. */
    private static boolean fresh = true;

    private SteamClient() {}

    @EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {}

        @SubscribeEvent
        public static void shaders(RegisterShadersEvent event) throws IOException {
            SteamLook.load(event);
        }
    }

    // ---------------------------------------------------------------- the body

    /** Last of the listeners: if another draws the body its own way, this one leaves the shared model alone. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void before(RenderLivingEvent.Pre<?, ?> event) {
        if (event.getRenderer().getModel() instanceof HumanoidModel<?> model) {
            SteamArms.hide(event.getEntity(), model);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void after(RenderLivingEvent.Post<?, ?> event) {
        if (event.getRenderer().getModel() instanceof HumanoidModel<?> model) {
            SteamArms.restore(model);
        }
    }

    @SubscribeEvent
    public static void hand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (event.getHand() != InteractionHand.MAIN_HAND || !event.getItemStack().isEmpty() || player == null || player.isInvisible()) {
            return;
        }
        SteamScene arm = SteamForms.arm(player);
        if (arm == null) {
            return;
        }
        event.setCanceled(true);
        float pt = event.getPartialTick(), since = arm.sinceAct(pt);
        SteamArm.Stance stance = SteamArms.stance(player, arm, .10f, pt);
        float act = switch (stance.form()) {
            case HAND -> Mth.sin(Mth.sqrt(event.getSwingProgress()) * Mth.PI) * 1.8f;
            case BLADE -> Mth.clamp(since / 8, 0, 1);
            case PINCER -> SteamArms.clawOut(player, arm, pt) * .5f;
            default -> Math.min(1, since) * (1 - BossMesh.ramp(since, 1, 9));
        };
        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        if (player.getMainArm() == HumanoidArm.LEFT) {
            ps.scale(-1, 1, 1);
        }
        ps.translate(0, event.getEquipProgress() * -.6f, 0);
        SceneBuffers b = SceneBuffers.begin();
        SteamArm.firstPerson(ps, b, stance, act, event.getPackedLight());
        b.flush(event.getMultiBufferSource());
        ps.popPose();
    }

    // ---------------------------------------------------------------- the clicks

    /** The arm this client's player can use right now: theirs, whole, nothing in its hand. */
    @Nullable
    static SteamScene usable() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getConnection() == null || mc.player.isSpectator() || !mc.player.getMainHandItem().isEmpty()) {
            return null;
        }
        SteamScene arm = SteamForms.arm(mc.player);
        return arm == null || arm.ending() ? null : arm;
    }

    @SubscribeEvent
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        SteamScene arm = event.isUseItem() || event.isAttack() ? usable() : null;
        if (arm == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (event.isAttack()) {
            if (arm.form() != ArmForm.HAND) {
                event.setCanceled(true);
                event.setSwingHand(false);
                // Asked again and again as long as the button is held on a block
                if (fresh || goesOn(arm)) {
                    fresh = false;
                    use(arm);
                }
            }
        } else if (event.getHand() == InteractionHand.MAIN_HAND && !mc.player.isSecondaryUseActive() && !answers(mc)) {
            event.setCanceled(true);
            event.setSwingHand(false);
            mc.setScreen(new ArmScreen(arm.form()));
        }
    }

    /** The button held down: the cannon and the blade go on. */
    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.options.keyAttack.isDown()) {
            fresh = true;
        } else if (mc.screen == null && mc.player != null) {
            SteamScene arm = usable();
            if (arm != null && goesOn(arm)) {
                use(arm);
            }
        }
    }

    private static boolean goesOn(SteamScene arm) {
        return arm.form() == ArmForm.CANNON || arm.form() == ArmForm.BLADE;
    }

    private static void use(SteamScene arm) {
        long now = arm.level().getGameTime();
        // A clock far ahead is one left from another world
        if (now >= readyAt || readyAt - now > 100) {
            readyAt = now + arm.form().cooldown();
            PacketDistributor.sendToServer(new ArmPackets.Act());
        }
    }

    /** Whether what they look at has something to do with a right click of its own (a chest, a door, a villager...): the panel lets it. */
    private static boolean answers(Minecraft mc) {
        if (mc.hitResult instanceof EntityHitResult hit) {
            Entity e = hit.getEntity();
            return e instanceof AbstractVillager || e instanceof AbstractHorse || e instanceof VehicleEntity || e instanceof ArmorStand || e instanceof HangingEntity;
        }
        if (mc.hitResult instanceof BlockHitResult hit && hit.getType() != HitResult.Type.MISS && mc.level != null) {
            BlockPos pos = hit.getBlockPos();
            BlockState state = mc.level.getBlockState(pos);
            Block block = state.getBlock();
            return state.hasBlockEntity() || state.getMenuProvider(mc.level, pos) != null || block instanceof DoorBlock || block instanceof TrapDoorBlock || block instanceof FenceGateBlock
                    || block instanceof ButtonBlock || block instanceof LeverBlock || block instanceof BedBlock;
        }
        return false;
    }
}
