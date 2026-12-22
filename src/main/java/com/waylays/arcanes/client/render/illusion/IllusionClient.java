package com.waylays.arcanes.client.render.illusion;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.entity.illusion.IllusionForms;
import com.waylays.arcanes.entity.illusion.IllusionScene;
import com.waylays.arcanes.registry.ModEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

import javax.annotation.Nullable;
import java.io.IOException;

/**
 * What illusions do to what is seen, on the client: one in disguise drawn as whoever they look like, one who has vanished
 * (or stands in one's blind spot) not at all, and, for one whose sight is distorted, everyone elsewhere than they are.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class IllusionClient {
    /** Ticks a mask takes to settle on a face. */
    static final float SETTLES = 12;
    /** How one who has vanished sees themself: an outline. */
    private static final int OUTLINE = IllusionLook.look(.9f, 0, .35f, .8f);

    /** How distorted one's sight is, 0 to 1, and a tick ago. */
    private static float dizzy, dizzyO;

    private IllusionClient() {}

    @EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {}

        @SubscribeEvent
        public static void shaders(RegisterShadersEvent event) throws IOException {
            IllusionLook.load(event);
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        dizzyO = dizzy;
        dizzy = Mth.approach(dizzy, mc.player.hasEffect(ModEffects.DISTORTED) ? 1 : 0, .08f);
        long now = mc.level.getGameTime();
        if (now % 20 == 0) {
            Likeness.prune(now);
            Grounds.prune(now);
            IllusionSceneRenderer.prune(now);
        }
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        dizzy = dizzyO = 0;
        Likeness.clear();
        Grounds.clear();
        IllusionSceneRenderer.clear();
    }

    // ---------------------------------------------------------------- nothing is where it seems to be

    /** How far from where it is {@code e} is seen, by one whose sight is distorted: it drifts, slowly, each its own way. */
    static Vec3 astray(Entity e, float pt) {
        Minecraft mc = Minecraft.getInstance();
        float k = Mth.lerp(pt, dizzyO, dizzy);
        if (k < .01f || mc.level == null || mc.getCameraEntity() == null || e == mc.getCameraEntity() || e == mc.player) {
            return Vec3.ZERO;
        }
        float t = mc.level.getGameTime() % 100000 + pt, own = e.getId() * 1.7f;
        // Those near by a step, those far by several
        k *= Math.min(2.8f, .5f + e.distanceTo(mc.getCameraEntity()) * .2f);
        return new Vec3(k * Mth.sin(t * .045f + own), 0, k * Mth.cos(t * .037f + own * 1.9f));
    }

    /** What is near seems far, then what is far near. */
    @SubscribeEvent
    public static void fov(ViewportEvent.ComputeFov event) {
        Minecraft mc = Minecraft.getInstance();
        float pt = (float) event.getPartialTick(), k = Mth.lerp(pt, dizzyO, dizzy);
        if (k > .01f && mc.level != null && event.usedConfiguredFov()) {
            float t = mc.level.getGameTime() % 100000 + pt;
            event.setFOV(event.getFOV() * (1 + .20 * k * mc.options.fovEffectScale().get() * Mth.sin(t * .11f)));
        }
    }

    // ---------------------------------------------------------------- bodies

    /** First of all the listeners, so that a mod drawing bodies its own way (Epic Fight) does not draw the true one. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void before(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity e = event.getEntity();
        float pt = event.getPartialTick();
        PoseStack ps = event.getPoseStack();
        Vec3 astray = astray(e, pt);
        if (astray != Vec3.ZERO) {
            // Its shadow goes with it (the game undoes it all once it is drawn)
            ps.translate(astray.x, astray.y, astray.z);
        }
        if (IllusionForms.none(true)) {
            return;
        }
        Player viewer = Minecraft.getInstance().player;
        boolean self = viewer == e;
        if (IllusionForms.of(e, IllusionScene.Kind.VEIL) != null) {
            event.setCanceled(true);
            if (self) {
                over(e, null, pt, ps, event.getMultiBufferSource(), event.getPackedLight(), OUTLINE);
            }
            return;
        }
        if (viewer != null && IllusionForms.unseen(viewer, e)) {
            event.setCanceled(true);
            return;
        }
        IllusionScene mask = IllusionForms.of(e, IllusionScene.Kind.MASK);
        // While it settles it is drawn by its scene, over the true face
        if (mask == null || mask.there(pt, SETTLES) < 1) {
            return;
        }
        float slip = mask.sinceFlash(pt);
        Likeness like = slip >= 0 && slip < IllusionScene.SLIP && (int) slip % 3 != 1 ? null : Likeness.of(e, mask);
        if (like == null) {
            // Struck: their own face shows, an instant
            return;
        }
        event.setCanceled(true);
        like.draw(pt, ps, event.getMultiBufferSource(), event.getPackedLight());
        if (self) {
            over(e, like, pt, ps, event.getMultiBufferSource(), event.getPackedLight(), IllusionLook.look(.4f, 0, .4f, 1));
        } else if (like.player() != null && Likeness.named(e)) {
            Likeness.name(like.name(), like.as().getBbHeight(), e.isDiscrete(), ps, event.getMultiBufferSource(), event.getPackedLight());
        }
    }

    /** A light laid over {@code e} (or over what it looks like). */
    private static void over(LivingEntity e, @Nullable Likeness like, float pt, PoseStack ps, MultiBufferSource out, int light, int look) {
        SceneBuffers b = SceneBuffers.begin();
        Ghosts ghosts = new Ghosts(b, look, true);
        if (like != null) {
            like.draw(pt, ps, ghosts, light);
        } else {
            Likeness.draw(e, e, e, pt, ps, ghosts, light);
        }
        b.flush(out);
    }

    /** One's own arm, in disguise: that of whoever one looks like. */
    @SubscribeEvent
    public static void arm(RenderArmEvent event) {
        Minecraft mc = Minecraft.getInstance();
        AbstractClientPlayer player = event.getPlayer();
        // (The other's arm, drawn below, asks this again)
        if (event.isCanceled() || player != mc.player || IllusionForms.none(true)) {
            return;
        }
        IllusionScene mask = IllusionForms.of(player, IllusionScene.Kind.MASK);
        Likeness like = mask == null || mask.age(0) < SETTLES ? null : Likeness.of(player, mask);
        AbstractClientPlayer as = like == null ? null : like.player();
        if (as != null && mc.getEntityRenderDispatcher().getRenderer(as) instanceof PlayerRenderer renderer) {
            event.setCanceled(true);
            if (event.getArm() == HumanoidArm.RIGHT) {
                renderer.renderRightHand(event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), as);
            } else {
                renderer.renderLeftHand(event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), as);
            }
        }
    }
}
