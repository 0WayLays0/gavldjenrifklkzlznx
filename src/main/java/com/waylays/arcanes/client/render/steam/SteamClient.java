package com.waylays.arcanes.client.render.steam;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.entity.steam.ArmForm;
import com.waylays.arcanes.entity.steam.SteamForms;
import com.waylays.arcanes.entity.steam.SteamScene;
import com.waylays.arcanes.entity.steam.Stilts;
import com.waylays.arcanes.network.ArmPackets;
import com.waylays.arcanes.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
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
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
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
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.io.IOException;

/**
 * Arcane Steampunk on the client: its shader; the arcane prosthesis in place of an arm, seen by others and by its own
 * bearer; the jolt of its cannon; and what their clicks do with it: a right click, nothing in hand, opens its panel; a
 * left click uses it. And the harness at its bearer's command: a left click pushes, a right click seizes, the middle one takes
 * them up on its arms, where they go as they steer.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class SteamClient {
    /** When (game time) the server may be asked again to use the arm: it has the last word, but takes a moment to be heard. */
    private static long askAt;
    /** The button has been let go since the arm was last used: held down, it does not go on. */
    private static boolean fresh = true;
    /** As much for the other button, that the harness seizes with. */
    private static boolean freshUse = true;

    private SteamClient() {}

    @EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {}

        @SubscribeEvent
        public static void shaders(RegisterShadersEvent event) throws IOException {
            SteamLook.load(event);
            com.waylays.arcanes.client.render.eclipse.EclipseJet.load(event);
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
        float pt = event.getPartialTick(), since = arm.sinceAct(pt), charge = arm.sinceCharge(pt);
        boolean cannon = SteamArms.form(player, arm) == ArmForm.CANNON && !arm.ending();
        // Drawn back to be armed, its elbow bent; then levelled
        float arming = cannon && charge >= 0 ? SteamPose.braced(charge, 0) * (1 - SteamPose.levelled(charge)) : 0;
        SteamArm.Stance stance = SteamArms.stance(player, arm, .10f + .45f * arming, pt);
        float act = switch (stance.form()) {
            case HAND -> Mth.sin(Mth.sqrt(event.getSwingProgress()) * Mth.PI) * 1.8f;
            case CANNON -> SteamPose.kick(charge, arm.sinceFired(pt));
            case LAMP -> SteamPose.down(since);
            case PINCER -> SteamArms.clawOut(player, arm, pt) * .5f;
            default -> Math.min(1, since) * (1 - BossMesh.ramp(since, 1, 9));
        };
        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        if (player.getMainArm() == HumanoidArm.LEFT) {
            ps.scale(-1, 1, 1);
        }
        ps.translate(0, event.getEquipProgress() * -.6f, 0);
        if (charge >= 0) {
            // It shakes in their hand as it fills
            float k = .006f * BossMesh.ramp(charge, 14, SteamScene.CANNON_CHARGE), t = player.tickCount + pt;
            ps.translate(Mth.sin(t * 5.1f) * k, Mth.sin(t * 6.7f) * k + .012f * Mth.sin(SteamPose.drawn(charge) * Mth.PI * 3), 0);
        }
        SceneBuffers b = SceneBuffers.begin();
        SteamArm.firstPerson(ps, b, stance, act, arming, event.getPackedLight());
        b.flush(event.getMultiBufferSource());
        ps.popPose();
    }

    /** The cannon's jolt, in the eyes of its bearer: a tremor as it fills, thrown up as it fires. */
    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles event) {
        LocalPlayer player = Minecraft.getInstance().player;
        SteamScene arm = player == null || Minecraft.getInstance().getCameraEntity() != player ? null : SteamForms.arm(player);
        if (arm == null || arm.ending() || SteamArms.form(player, arm) != ArmForm.CANNON) {
            return;
        }
        float pt = (float) event.getPartialTick(), charge = arm.sinceCharge(pt), kick = SteamPose.kick(charge, arm.sinceFired(pt)), t = player.tickCount + pt;
        float shake = charge < 0 ? 0 : .35f * BossMesh.ramp(charge, 14, SteamScene.CANNON_CHARGE);
        event.setPitch(event.getPitch() - 5.5f * kick + shake * Mth.sin(t * 4.7f));
        event.setRoll(event.getRoll() + 1.6f * kick + shake * Mth.sin(t * 3.9f));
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
        Minecraft mc = Minecraft.getInstance();
        if (harness(event, mc, arm) || arm == null) {
            return;
        }
        if (event.isAttack()) {
            if (arm.form() != ArmForm.HAND) {
                event.setCanceled(true);
                event.setSwingHand(false);
                // Asked again and again as long as the button is held on a block
                if (fresh) {
                    fresh = false;
                    use(arm);
                }
            }
        } else if (event.getHand() == InteractionHand.MAIN_HAND && (!mc.player.isSecondaryUseActive() || harness() != null) && !answers(mc)) {
            event.setCanceled(true);
            event.setSwingHand(false);
            mc.setScreen(new ArmScreen(arm.form()));
        }
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (!Minecraft.getInstance().options.keyAttack.isDown()) {
            fresh = true;
        }
        if (!Minecraft.getInstance().options.keyUse.isDown()) {
            freshUse = true;
        }
    }

    // ---------------------------------------------------------------- the harness

    /** The harness this client's player commands right now, if any. */
    @Nullable
    static SteamScene harness() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getConnection() == null || mc.player.isSpectator() || !mc.player.isAlive()) {
            return null;
        }
        SteamScene s = SteamForms.harness(mc.player);
        return s == null || s.ending() ? null : s;
    }

    /** A click, if it is one for the harness: not a blow of the prosthesis made into something, nor a right click that has a use of its own. */
    private static boolean harness(InputEvent.InteractionKeyMappingTriggered event, Minecraft mc, @Nullable SteamScene arm) {
        if (!event.isAttack() && !event.isUseItem() || harness() == null) {
            return false;
        }
        if (event.isAttack()) {
            if (arm != null && arm.form() != ArmForm.HAND) {
                return false;
            }
            event.setCanceled(true);
            event.setSwingHand(false);
            if (fresh) {
                fresh = false;
                command(mc, ArmPackets.Command.PUSH);
            }
            return true;
        }
        if (mc.player.isSecondaryUseActive() || answers(mc) || useful(mc.player, mc.player.getMainHandItem()) || useful(mc.player, mc.player.getOffhandItem())) {
            return false;
        }
        event.setCanceled(true);
        event.setSwingHand(false);
        if (freshUse) {
            freshUse = false;
            command(mc, ArmPackets.Command.SEIZE);
        }
        return true;
    }

    /** Whether {@code stack} does something of its own with a right click: placed, eaten, drawn, or cast with (by the mark Iron's puts on staves). */
    private static boolean useful(LocalPlayer player, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        var staff = net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_TYPE.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("irons_spellbooks", "casting_implement"));
        return stack.getItem() instanceof BlockItem || stack.getUseDuration(player) > 0 || staff != null && stack.has(staff);
    }

    private static void command(Minecraft mc, int what) {
        PacketDistributor.sendToServer(new ArmPackets.Command(what));
    }

    /** The middle click, before the game picks a block with it. */
    @SubscribeEvent
    public static void beforeTick(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || harness() == null) {
            return;
        }
        boolean asked = false;
        while (mc.options.keyPickItem.consumeClick()) {
            asked = true;
        }
        if (asked) {
            command(mc, ArmPackets.Command.LIFT);
        }
    }

    /** Carried by the harness, they go as they steer: see {@link Stilts}. */
    @SubscribeEvent
    public static void carried(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LocalPlayer player) || player != Minecraft.getInstance().player || player.getAbilities().flying || player.isPassenger()) {
            return;
        }
        SteamScene s = harness();
        if (s == null || !s.lifted()) {
            return;
        }
        Vec3 v = Stilts.velocity(player, player.getDeltaMovement(), player.input.forwardImpulse, player.input.leftImpulse, player.input.jumping, player.input.shiftKeyDown);
        if (v != null) {
            player.setDeltaMovement(v);
        }
        player.resetFallDistance();
    }

    private static void use(SteamScene arm) {
        long now = arm.level().getGameTime();
        // A clock far ahead is one left from another world
        if ((now >= askAt || askAt - now > 100) && !arm.charging()) {
            if (arm.readyIn(arm.form()) > 0) {
                // Not yet: it clicks, empty
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.STEAM_COG.get(), .6f, .5f));
                return;
            }
            askAt = now + 5;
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
