package com.waylays.arcanes.client.render.eclipse;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.eclipse.EclipseSuit.Part;
import com.waylays.arcanes.client.render.steam.SteamArms;
import com.waylays.arcanes.entity.eclipse.EclipseScene;
import com.waylays.arcanes.network.EclipsePackets;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Quaternionf;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The arms of the Eclipse Frame at its bearer's command, nothing in their hand: a left click fires a palm, one then the other; the right
 * button held fills both and lets go with them; G opens the black sun; X held marks foes and, let go, sends a missile to each; B
 * raises the shield. And their hands as they see them then.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class EclipseArms {
    public static final KeyMapping SUN = key("sun", GLFW.GLFW_KEY_G), MARK = key("missiles", GLFW.GLFW_KEY_X), SHIELD = key("shield", GLFW.GLFW_KEY_B);
    /** The foes marked while the key is held. */
    private static final List<Integer> MARKED = new ArrayList<>();
    private static boolean marking, filling;
    private static int firedAt = -100;

    private EclipseArms() {}

    private static KeyMapping key(String name, int key) {
        return new KeyMapping("key.arcanes_oublies.eclipse_" + name, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, key, "key.categories.arcanes_oublies");
    }

    @EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {}

        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent event) {
            event.register(SUN);
            event.register(MARK);
            event.register(SHIELD);
        }
    }

    /** The frame this client's player can fight with right now, if any. */
    @Nullable
    private static EclipseScene armed() {
        LocalPlayer p = Minecraft.getInstance().player;
        EclipseScene s = p == null || p.isSpectator() || !p.isAlive() ? null : EclipseScene.worn(p);
        return s != null && s.whole() ? s : null;
    }

    static List<Integer> marked() {
        return MARKED;
    }

    // ---------------------------------------------------------------- what they ask of it

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        EclipseScene s = event.isAttack() || event.isUseItem() ? armed() : null;
        if (s == null || !mc.player.getMainHandItem().isEmpty()) {
            return;
        }
        if (event.isAttack()) {
            event.setCanceled(true);
            event.setSwingHand(false);
            if (mc.player.tickCount - firedAt >= EclipseScene.SHOT_EVERY || mc.player.tickCount < firedAt) {
                firedAt = mc.player.tickCount;
                PacketDistributor.sendToServer(new EclipsePackets.Arm(EclipsePackets.Arm.SHOT));
            }
        } else if (event.getHand() == InteractionHand.MAIN_HAND && !mc.player.isSecondaryUseActive() && mc.hitResult instanceof net.minecraft.world.phys.HitResult hit
                && (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS || !useful(mc, hit))) {
            event.setCanceled(true);
            event.setSwingHand(false);
            if (!filling) {
                filling = true;
                PacketDistributor.sendToServer(new EclipsePackets.Arm(EclipsePackets.Arm.FILL));
            }
        }
    }

    /** Whether what they look at answers a right click by itself, within reach: a chest, a door, a villager. */
    private static boolean useful(Minecraft mc, net.minecraft.world.phys.HitResult hit) {
        if (hit instanceof net.minecraft.world.phys.EntityHitResult e) {
            return !(e.getEntity() instanceof net.minecraft.world.entity.monster.Enemy);
        }
        if (hit instanceof net.minecraft.world.phys.BlockHitResult b && mc.level != null) {
            var state = mc.level.getBlockState(b.getBlockPos());
            var block = state.getBlock();
            return state.hasBlockEntity() || state.getMenuProvider(mc.level, b.getBlockPos()) != null || block instanceof net.minecraft.world.level.block.DoorBlock || block instanceof net.minecraft.world.level.block.TrapDoorBlock
                    || block instanceof net.minecraft.world.level.block.FenceGateBlock || block instanceof net.minecraft.world.level.block.ButtonBlock || block instanceof net.minecraft.world.level.block.LeverBlock;
        }
        return false;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        EclipseScene s = armed();
        if (filling && (s == null || !mc.options.keyUse.isDown() || mc.screen != null)) {
            filling = false;
            if (mc.getConnection() != null) {
                PacketDistributor.sendToServer(new EclipsePackets.Arm(EclipsePackets.Arm.LOOSE));
            }
        }
        if (s == null || mc.level == null) {
            marking = false;
            MARKED.clear();
            return;
        }
        while (SUN.consumeClick()) {
            PacketDistributor.sendToServer(new EclipsePackets.Arm(EclipsePackets.Arm.SUN));
        }
        while (SHIELD.consumeClick()) {
            PacketDistributor.sendToServer(new EclipsePackets.Arm(EclipsePackets.Arm.SHIELD));
        }
        boolean mark = MARK.isDown() && mc.screen == null;
        if (mark) {
            MARKED.removeIf(id -> !(mc.level.getEntity(id) instanceof LivingEntity e) || !e.isAlive());
            LivingEntity seen = EclipseHud.looked();
            if (seen != null && !MARKED.contains(seen.getId()) && MARKED.size() < Math.min(EclipseScene.SALVO, s.ammo())) {
                MARKED.add(seen.getId());
                mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(com.waylays.arcanes.registry.ModSounds.ECLIPSE_MARK.get(), 1 + .08f * MARKED.size(), .6f));
            }
        } else if (marking) {
            if (!MARKED.isEmpty()) {
                PacketDistributor.sendToServer(new EclipsePackets.Salvo(MARKED.stream().mapToInt(i -> i).toArray()));
            }
            MARKED.clear();
        }
        marking = mark;
    }

    // ---------------------------------------------------------------- where its light comes from

    /** The palm of {@code e} on that side, their arm held out where they look, in the world. */
    static Vec3 palm(LivingEntity e, boolean right, float pt) {
        Vec3 look = e.getViewVector(pt), eye = e.getEyePosition(pt);
        float yaw = e.getViewYRot(pt) * Mth.DEG_TO_RAD, s = e.getBbHeight() / 1.8f;
        Vec3 out = new Vec3(-Mth.cos(yaw), 0, -Mth.sin(yaw)).scale(right ? 1 : -1);
        return SteamArms.firstPerson(e) ? eye.add(look.scale(.80)).add(out.scale(.34)).add(0, -.24, 0) : eye.add(look.scale(.86 * s)).add(out.scale(.36 * s)).add(0, -.28 * s, 0);
    }

    /** The black sun on their breast. */
    static Vec3 breast(LivingEntity e, float pt) {
        Vec3 look = e.getViewVector(pt);
        return SteamArms.firstPerson(e) ? e.getEyePosition(pt).add(look.scale(.35)).add(0, -.38, 0) : e.getPosition(pt).add(0, e.getBbHeight() * .69, 0).add(new Vec3(look.x, 0, look.z).normalize().scale(.30));
    }

    // ---------------------------------------------------------------- their hands, before their own eyes

    @SubscribeEvent
    public static void hand(RenderHandEvent event) {
        LocalPlayer p = Minecraft.getInstance().player;
        EclipseScene s = event.getHand() != InteractionHand.MAIN_HAND || p == null || !event.getItemStack().isEmpty() ? null : armed();
        if (s == null) {
            return;
        }
        float pt = event.getPartialTick();
        EclipseSuit.State st = EclipseClient.state(s, pt);
        if (st.right() < .02f && st.left() < .02f) {
            return;
        }
        event.setCanceled(true);
        PoseStack ps = event.getPoseStack();
        SceneBuffers b = SceneBuffers.begin();
        for (int i = 0; i < 2; i++) {
            boolean right = i == 0;
            float up = right ? st.right() : st.left();
            if (up < .02f) {
                continue;
            }
            float kick = s.kick(right, pt), shake = st.charge() * .008f * Mth.sin((p.tickCount + pt) * 5.1f + i);
            ps.pushPose();
            ps.translate((right ? .40f : -.40f) + shake, -.36f - .45f * (1 - up) + shake + .03f * kick, .06f + .16f * kick);
            // Held out before them, its back up
            ps.mulPose(new Quaternionf().rotationX(-Mth.HALF_PI + .10f + .22f * kick).rotateY(Mth.PI));
            EclipseLayer.limb(ps, b, right ? Part.RIGHT_ARM : Part.LEFT_ARM, right ? Part.RIGHT_FOREARM : Part.LEFT_FOREARM, 4, 0, st, event.getPackedLight());
            ps.popPose();
        }
        b.flush(event.getMultiBufferSource());
    }
}
