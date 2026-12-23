package com.waylays.arcanes.client.render.eclipse;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.eclipse.EclipseSuit.Part;
import com.waylays.arcanes.entity.eclipse.EclipseFlight;
import com.waylays.arcanes.entity.eclipse.EclipseScene;
import com.waylays.arcanes.network.EclipsePackets;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Quaternionf;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * The Eclipse Frame on the client: the body put away where it covers it, its arm before the eyes of its own bearer, the key that
 * folds its helmet away (H, to change in the controls).
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class EclipseClient {
    public static final KeyMapping VISOR = new KeyMapping("key.arcanes_oublies.eclipse_visor", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H,
            "key.categories.arcanes_oublies");
    /** What was put away of the model being drawn right now (render thread). */
    private static final List<ModelPart> AWAY = new ArrayList<>();
    private static boolean covered, leant;

    private EclipseClient() {}

    @EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {}

        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent event) {
            event.register(VISOR);
        }
    }

    public static EclipseSuit.State state(EclipseScene worn, float pt) {
        return new EclipseSuit.State(worn.age(pt), worn.sinceEnding(pt), worn.open(pt), filling(worn, pt), thrust(worn, pt), worn.heat() / 100, ease(worn.raised(true, pt)), ease(worn.raised(false, pt)), worn.filled(pt), 1 - worn.plates() / 100);
    }

    private static float ease(float k) {
        return k * k * (3 - 2 * k);
    }

    /** Its light, that beats while its sun fills again: slower and deeper the emptier it is. */
    private static float filling(EclipseScene worn, float pt) {
        float empty = 1 - worn.energy() / 100;
        return empty < .02f || worn.flying() || !worn.whole() ? 1 : 1 - Math.min(.7f, .25f + empty * .6f) * (.5f + .5f * Mth.sin(worn.age(pt) * (.32f - .16f * empty)));
    }

    /** How hard its thrusters burn: they cough as they catch, breathe while it hangs still, swell as it is asked for more. */
    private static float thrust(EclipseScene worn, float pt) {
        float on = worn.flying(pt), t = worn.age(pt);
        if (on <= 0) {
            return 0;
        }
        float gone = worn.sinceLaunch(pt);
        if (gone < 24) {
            // Gathering, next to nothing; then all of it at once, that settles
            float g = EclipseFlight.GATHERS;
            return gone < g ? .10f + .05f * Math.abs(Mth.sin(t * 3.7f)) : 1.15f - .80f * Mth.clamp((gone - g - 4) / (20 - g), 0, 1);
        }
        float cough = on < 1 && worn.flying() ? .35f + .65f * Math.abs(Mth.sin(t * 2.3f)) * on : 1;
        return on * on * cough * (.30f + .05f * Mth.sin(t * .31f) + .62f * worn.fast(pt) + (worn.boosting() ? .18f : 0));
    }

    // ---------------------------------------------------------------- the body

    /** Last of the listeners: if another draws the body its own way, this one leaves the shared model alone. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void before(RenderLivingEvent.Pre<?, ?> event) {
        restore();
        EclipseScene worn = EclipseScene.worn(event.getEntity());
        if (worn == null || !(event.getRenderer().getModel() instanceof HumanoidModel<?> m)) {
            return;
        }
        EclipseSuit.State st = state(worn, event.getPartialTick());
        away(m, st);
        covered = EclipseSuit.covers(Part.BODY, st);
        float lean = EclipsePose.lean(event.getEntity(), worn, event.getPartialTick());
        if (lean > .01f) {
            // The whole of them turned about their middle, headfirst along where they go; set right again once they are drawn
            float yaw = event.getEntity().getViewYRot(event.getPartialTick()) * Mth.DEG_TO_RAD, mid = event.getEntity().getBbHeight() * .55f;
            PoseStack ps = event.getPoseStack();
            ps.pushPose();
            ps.translate(0, mid, 0);
            ps.mulPose(new Quaternionf().rotationAxis(lean, Mth.cos(yaw), 0, Mth.sin(yaw)));
            ps.translate(0, -mid, 0);
            leant = true;
        }
    }

    /** What the frame covers of {@code player} is not to be seen, whoever draws them; the game shows it all again before each time. */
    public static void covered(PlayerModel<?> model, AbstractClientPlayer player) {
        EclipseScene worn = EclipseScene.worn(player);
        if (worn != null) {
            away(model, state(worn, Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false)));
            AWAY.clear();
        }
    }

    private static void away(HumanoidModel<?> m, EclipseSuit.State st) {
        PlayerModel<?> p = m instanceof PlayerModel<?> player ? player : null;
        away(EclipseSuit.covers(Part.HEAD, st), m.head, m.hat);
        away(EclipseSuit.covers(Part.BODY, st), m.body, p == null ? null : p.jacket);
        away(EclipseSuit.covers(Part.RIGHT_FOREARM, st), m.rightArm, p == null ? null : p.rightSleeve);
        away(EclipseSuit.covers(Part.LEFT_FOREARM, st), m.leftArm, p == null ? null : p.leftSleeve);
        away(EclipseSuit.covers(Part.RIGHT_SHIN, st), m.rightLeg, p == null ? null : p.rightPants);
        away(EclipseSuit.covers(Part.LEFT_SHIN, st), m.leftLeg, p == null ? null : p.leftPants);
    }

    private static void away(boolean covered, ModelPart... parts) {
        for (ModelPart part : parts) {
            if (covered && part != null && part.visible) {
                part.visible = false;
                AWAY.add(part);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void after(RenderLivingEvent.Post<?, ?> event) {
        if (leant) {
            leant = false;
            event.getPoseStack().popPose();
        }
        restore();
    }

    /** The model, shared by all who look like them, is whole again. */
    private static void restore() {
        AWAY.forEach(part -> part.visible = true);
        AWAY.clear();
        covered = false;
    }

    /** Any other armour of the one being drawn is under this one. */
    public static void noArmour(HumanoidModel<?> armour) {
        if (covered) {
            armour.setAllVisible(false);
        }
    }

    // ---------------------------------------------------------------- before their own eyes

    @SubscribeEvent
    public static void arm(RenderArmEvent event) {
        EclipseScene worn = EclipseScene.worn(event.getPlayer());
        if (worn == null) {
            return;
        }
        float pt = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        boolean right = event.getArm() == HumanoidArm.RIGHT;
        EclipseSuit.State st = state(worn, pt);
        if (EclipseSuit.covers(right ? Part.RIGHT_FOREARM : Part.LEFT_FOREARM, st)) {
            event.setCanceled(true);
        }
        PoseStack ps = event.getPoseStack();
        SceneBuffers b = SceneBuffers.begin();
        ps.pushPose();
        // Where the game holds the arm it would have drawn
        ps.translate((right ? -5.35f : 5.35f) / 16, 2f / 16, 0);
        ps.mulPose(new Quaternionf().rotationZ(right ? .1f : -.1f));
        EclipseLayer.limb(ps, b, right ? Part.RIGHT_ARM : Part.LEFT_ARM, right ? Part.RIGHT_FOREARM : Part.LEFT_FOREARM, 4, 0, st, event.getPackedLight());
        ps.popPose();
        b.flush(event.getMultiBufferSource());
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        while (VISOR.consumeClick()) {
            if (mc.player != null && mc.getConnection() != null && EclipseScene.worn(mc.player) != null) {
                PacketDistributor.sendToServer(new EclipsePackets.Visor());
            }
        }
    }
}
