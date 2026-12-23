package com.waylays.arcanes.client.render.exo;

import com.mojang.blaze3d.platform.InputConstants;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.exo.ExoScene;
import com.waylays.arcanes.entity.steam.SteamForms;
import com.waylays.arcanes.network.ExoPackets;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The exoskeleton at its bearer's command: J unfolds it or folds it away, the middle click makes it cling, V (or a left click, nothing
 * in hand and no block before them) strikes with its claws. And their own legs, not seen while its six are out.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class ExoClient {
    public static final KeyMapping UNFOLD = key("unfold", GLFW.GLFW_KEY_J), STRIKE = key("strike", GLFW.GLFW_KEY_V);
    /** What was put away of the model being drawn right now (render thread). */
    private static final List<ModelPart> AWAY = new ArrayList<>();
    private static boolean legless;
    private static int struckAt = -100;

    private ExoClient() {}

    private static KeyMapping key(String name, int key) {
        return new KeyMapping("key.arcanes_oublies.exo_" + name, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, key, "key.categories.arcanes_oublies");
    }

    @EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {}

        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent event) {
            event.register(UNFOLD);
            event.register(STRIKE);
        }
    }

    // ---------------------------------------------------------------- what they ask of it

    @Nullable
    private static ExoScene mine() {
        LocalPlayer p = Minecraft.getInstance().player;
        return p == null || p.isSpectator() || !p.isAlive() ? null : ExoScene.worn(p);
    }

    private static void order(int what) {
        PacketDistributor.sendToServer(new ExoPackets.Order(what));
    }

    private static void strike(LocalPlayer p) {
        if (p.tickCount - struckAt >= ExoScene.STRIKE_EVERY || p.tickCount < struckAt) {
            struckAt = p.tickCount;
            order(ExoPackets.Order.STRIKE);
        }
    }

    @SubscribeEvent
    public static void beforeTick(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        ExoScene s = mc.screen != null ? null : mine();
        if (s == null) {
            return;
        }
        while (UNFOLD.consumeClick()) {
            order(ExoPackets.Order.UNFOLD);
        }
        if (s.open()) {
            if (STRIKE.isDown()) {
                strike(mc.player);
            }
            // The middle click is the harness's first, for whoever wears both
            boolean asked = false;
            while (SteamForms.harness(mc.player) == null && mc.options.keyPickItem.consumeClick()) {
                asked = true;
            }
            if (asked) {
                order(ExoPackets.Order.CLING);
            }
        }
    }

    @SubscribeEvent
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        ExoScene s = event.isAttack() ? mine() : null;
        if (s != null && s.open() && mc.player.getMainHandItem().isEmpty() && SteamForms.arm(mc.player) == null && SteamForms.harness(mc.player) == null
                && (mc.hitResult == null || mc.hitResult.getType() != HitResult.Type.BLOCK)) {
            event.setCanceled(true);
            event.setSwingHand(false);
            strike(mc.player);
        }
    }

    /** Clinging, they go as they steer. */
    @SubscribeEvent
    public static void carried(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LocalPlayer player) || player != Minecraft.getInstance().player || player.getAbilities().flying || player.isPassenger()) {
            return;
        }
        ExoScene s = mine();
        if (s == null || !s.clings()) {
            return;
        }
        Vec3 v = ExoScene.carried(player, player.input.forwardImpulse, player.input.leftImpulse, player.input.jumping, player.input.shiftKeyDown);
        if (v != null) {
            player.setDeltaMovement(v);
        }
        player.resetFallDistance();
    }

    // ---------------------------------------------------------------- their own legs

    /** Whether {@code e}'s own legs have given way to the six. */
    private static boolean gone(LivingEntity e) {
        ExoScene s = ExoScene.worn(e);
        return s != null && s.open(2, 1) > .45f;
    }

    /** Last of the listeners: if another draws the body its own way, this one leaves the shared model alone. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void before(RenderLivingEvent.Pre<?, ?> event) {
        restore();
        if (event.getRenderer().getModel() instanceof HumanoidModel<?> m && gone(event.getEntity())) {
            away(m);
            legless = true;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void after(RenderLivingEvent.Post<?, ?> event) {
        restore();
    }

    private static void restore() {
        AWAY.forEach(part -> part.visible = true);
        AWAY.clear();
        legless = false;
    }

    private static void away(HumanoidModel<?> m) {
        PlayerModel<?> p = m instanceof PlayerModel<?> player ? player : null;
        for (ModelPart part : new ModelPart[]{m.rightLeg, m.leftLeg, p == null ? null : p.rightPants, p == null ? null : p.leftPants}) {
            if (part != null && part.visible) {
                part.visible = false;
                AWAY.add(part);
            }
        }
    }

    /** As much for whoever draws {@code player} (Epic Fight): the game shows it all again before each time. */
    public static void covered(PlayerModel<?> model, LivingEntity player) {
        if (gone(player)) {
            away(model);
            AWAY.clear();
        }
    }

    /** No leggings nor boots either on the one being drawn. */
    public static void noLeggings(HumanoidModel<?> armour) {
        if (legless) {
            armour.rightLeg.visible = false;
            armour.leftLeg.visible = false;
        }
    }
}
