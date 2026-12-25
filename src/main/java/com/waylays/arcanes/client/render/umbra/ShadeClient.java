package com.waylays.arcanes.client.render.umbra;

import net.minecraft.client.player.AbstractClientPlayer;
import com.waylays.arcanes.client.ClientAnimations;
import javax.annotation.Nullable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.InteractionHand;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.DeltaTracker;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.entity.umbra.ShadeForms;
import com.waylays.arcanes.entity.umbra.ShadeScene;
import com.waylays.arcanes.network.ShadePackets;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

/**
 * Those a shadow has, or who are one ({@link ShadeScene}), as they are seen: gone into the ground, dragged on their back,
 * their eyes white; and, for one who is within another, what they see: with the other's eyes, the other's hand before them.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class ShadeClient {
    /** How the one playing saw before they were a pool on the ground: given back to them as they get up. */
    private static CameraType before;
    private static boolean fresh = true;
    /** Whose eyes the one playing sees with, if not their own. */
    @Nullable
    private static Entity eyes;

    private ShadeClient() {}

    /** Turned by {@code angle} about {@code axis}, {@code high} above their feet. */
    private static void turn(PoseStack ps, Vector3f axis, float angle, double high) {
        ps.translate(0, high, 0);
        ps.mulPose(Axis.of(axis).rotation(angle));
        ps.translate(0, -high, 0);
    }

    /** The body the one playing is in, and sees from (null: none, or they look at it from outside). */
    @Nullable
    private static ShadeScene seeing() {
        Minecraft mc = Minecraft.getInstance();
        ShadeScene s = mc.player == null || !mc.options.getCameraType().isFirstPerson() || mc.getCameraEntity() != mc.player ? null : ShadeForms.of(mc.player, ShadeScene.Kind.POSSESS);
        return s != null && s.state() == 1 && s.victim() != null ? s : null;
    }

    /** How far forward {@code e} leans, dragging someone or coming down on them ({@link ShadeScene.Kind#HARROW}), about the middle of their body. */
    static float leaning(ShadeScene s, LivingEntity e, float pt) {
        if (s.state() == 0) {
            float up = (float) Mth.clamp((e.getPosition(1).y - e.getPosition(0).y) * 1.4, -.5, 1);
            return 1.12f * Mth.clamp(s.age(pt) / 5, 0, 1) * (1 - Math.max(0, up));
        }
        return s.state() == 2 ? 2.5f : 0;
    }

    /** (The pose is put back as it was once they are drawn.) */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void before(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity e = event.getEntity();
        if (event.isCanceled()) {
            return;
        }
        float pt = event.getPartialTick(), h = e.getBbHeight();
        PoseStack ps = event.getPoseStack();
        ShadeScene pool = ShadeForms.of(e, ShadeScene.Kind.POOL);
        if (pool != null) {
            float sunk = pool.sunk(pt);
            if (sunk > .97f) {
                event.setCanceled(true);
            } else {
                // (lying low, they are as tall as they will be)
                ps.translate(0, -sunk * 1.9f * e.getScale(), 0);
            }
            return;
        }
        ShadeScene through = seeing();
        if (ShadeForms.of(e, ShadeScene.Kind.POSSESS) != null || through != null && through.victim() == e) {
            // Gone; or the very body whose eyes one sees with, that would be all round one
            event.setCanceled(true);
            return;
        }
        ShadeScene drags = ShadeForms.of(e, ShadeScene.Kind.HARROW);
        if (drags != null) {
            float yaw = Mth.rotLerp(pt, e.yRotO, e.getYRot()) * Mth.DEG_TO_RAD, since = drags.sinceFlash(pt);
            Vector3f across = new Vector3f(Mth.cos(yaw), 0, Mth.sin(yaw));
            if (drags.state() == 1 && since > ShadeScene.TOSS - 4) {
                event.setCanceled(true);
            } else if (drags.state() != 1) {
                turn(ps, across, leaning(drags, e, pt), h * .5);
            }
            return;
        }
        ShadeScene harrowed = ShadeForms.on(e, ShadeScene.Kind.HARROW);
        if (harrowed != null && harrowed.keeps(e)) {
            float yaw = Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot) * Mth.DEG_TO_RAD, since = harrowed.sinceFlash(pt);
            Vector3f across = new Vector3f(Mth.cos(yaw), 0, Mth.sin(yaw));
            if (harrowed.state() == 0) {
                float k = Mth.lerp(pt, harrowed.lyingO, harrowed.lying);
                ps.translate(0, .16 * k, 0);
                turn(ps, across, -1.48f * k + .06f * Mth.sin(harrowed.age(pt) * 1.7f), 0);
            } else {
                turn(ps, across, harrowed.state() == 1 ? -1.4f - since * .22f : -1.5f, h * .5);
            }
            return;
        }
    }

    /** The black closes over them as they go; and in the eyes of one possessed, there is someone else. */
    @SubscribeEvent
    public static void after(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity e = event.getEntity();
        if (e.isInvisible()) {
            return;
        }
        float pt = event.getPartialTick(), there = 0, eyes = 0;
        ShadeScene pool = ShadeForms.of(e, ShadeScene.Kind.POOL), within = ShadeForms.on(e, ShadeScene.Kind.POSSESS), drags = ShadeForms.of(e, ShadeScene.Kind.HARROW);
        if (pool != null) {
            there = Mth.clamp(pool.sunk(pt) * 1.8f, 0, 1);
        } else if (within != null && within.state() == 1) {
            float since = within.sinceFlash(pt);
            there = .46f + .06f * Mth.sin(since * .13f) + .5f * (1 - Mth.clamp(since / 10, 0, 1));
            eyes = Mth.clamp(since / 5, 0, 1);
        } else if (drags != null) {
            // Half gone over to it themselves
            eyes = Mth.clamp(drags.age(pt) / 4, 0, 1);
            there = .62f * eyes;
        }
        if (there > .02f || eyes > .02f) {
            SceneBuffers b = SceneBuffers.begin();
            VoidBodies.draw(e, pt, event.getPoseStack(), b, Dark.left(Dark.BODY, there), eyes, null);
            b.flush(event.getMultiBufferSource());
        }
    }

    /** One's own hand is not there; within someone, it is theirs. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void hand(RenderHandEvent event) {
        LivingEntity me = Minecraft.getInstance().player;
        if (me == null || ShadeForms.of(me, ShadeScene.Kind.POOL) == null && ShadeForms.of(me, ShadeScene.Kind.POSSESS) == null) {
            return;
        }
        event.setCanceled(true);
        ShadeScene s = seeing();
        if (s != null && event.getHand() == InteractionHand.MAIN_HAND) {
            float struck = (me.level().getGameTime() - s.swung + event.getPartialTick()) / 6;
            theirs(s, s.victim(), event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), struck < 0 || struck > 1 ? 0 : struck, s.sinceFlash(event.getPartialTick()));
        }
    }

    /** {@code body}'s own hand, as one sees one's own (ItemInHandRenderer's way of it): what it holds, or bare, the black gone up it. */
    private static void theirs(ShadeScene s, LivingEntity body, PoseStack ps, MultiBufferSource out, int light, float swing, float since) {
        boolean right = body.getMainArm() == HumanoidArm.RIGHT;
        float side = right ? 1 : -1, root = Mth.sqrt(swing), in = 1 - Mth.clamp(since / 8, 0, 1);
        ItemStack held = body.getMainHandItem();
        ps.pushPose();
        ps.translate(0, -.6f * in * in, 0);
        if (!held.isEmpty()) {
            ps.translate(side * -.4f * Mth.sin(root * Mth.PI), .2f * Mth.sin(root * Mth.TWO_PI), -.2f * Mth.sin(swing * Mth.PI));
            ps.translate(side * .56f, -.52f, -.72f);
            ps.mulPose(Axis.YP.rotationDegrees(side * (45 - 20 * Mth.sin(swing * swing * Mth.PI))));
            float f = Mth.sin(root * Mth.PI);
            ps.mulPose(Axis.ZP.rotationDegrees(side * f * -20));
            ps.mulPose(Axis.XP.rotationDegrees(f * -80));
            ps.mulPose(Axis.YP.rotationDegrees(side * -45));
            Minecraft.getInstance().gameRenderer.itemInHandRenderer.renderItem(body, held, right ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND, !right, ps, out, light);
        } else {
            ps.translate(side * (-.3f * Mth.sin(root * Mth.PI) + .64f), .4f * Mth.sin(root * Mth.TWO_PI) - .6f, -.4f * Mth.sin(swing * Mth.PI) - .72f);
            ps.mulPose(Axis.YP.rotationDegrees(side * 45));
            ps.mulPose(Axis.YP.rotationDegrees(side * 70 * Mth.sin(root * Mth.PI)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * -20 * Mth.sin(swing * swing * Mth.PI)));
            ps.translate(-side, 3.6f, 3.5f);
            ps.mulPose(Axis.ZP.rotationDegrees(side * 120));
            ps.mulPose(Axis.XP.rotationDegrees(200));
            ps.mulPose(Axis.YP.rotationDegrees(side * -135));
            ps.translate(side * 5.6f, 0, 0);
            VoidBodies.arm(body, right, ps, out, light, .42f + .06f * Mth.sin(since * .13f) + .5f * in);
        }
        ps.popPose();
    }

    @SubscribeEvent
    public static void click(InputEvent.InteractionKeyMappingTriggered event) {
        LivingEntity me = Minecraft.getInstance().player;
        if (me == null || event.isCanceled()) {
            return;
        }
        ShadeScene within = ShadeForms.of(me, ShadeScene.Kind.POSSESS), pool = ShadeForms.of(me, ShadeScene.Kind.POOL);
        if (within == null && pool == null && ShadeScene.holding(me) == null) {
            return;
        }
        event.setCanceled(true);
        event.setSwingHand(false);
        if (event.isAttack() && fresh) {
            fresh = false;
            if (within != null) {
                long now = me.level().getGameTime();
                if (within.state() == 1 && now - within.swung >= ShadeScene.AGAIN) {
                    within.swung = now;
                    if (within.victim() != null) {
                        within.victim().swing(InteractionHand.MAIN_HAND);
                    }
                }
                PacketDistributor.sendToServer(new ShadePackets.Click(ShadePackets.Click.STRIKE));
            } else if (pool != null && pool.state() == 0) {
                PacketDistributor.sendToServer(new ShadePackets.Click(ShadePackets.Click.RISE));
            }
        }
    }

    @Nullable
    private static Entity carried;

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.options.keyAttack.isDown()) {
            fresh = true;
        }
        if (mc.player == null || mc.level == null) {
            before = null;
            eyes = null;
            return;
        }
        Entity by = mc.player.getVehicle();
        if (by != carried) {
            // A spell that carries someone is not a saddle: the game does not tell them how to dismount
            carried = by;
            if (by instanceof ShadeScene || by instanceof com.waylays.arcanes.entity.umbra.UmbraScene) {
                mc.gui.setOverlayMessage(net.minecraft.network.chat.Component.empty(), false);
            }
        }
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof ShadeScene s) {
                s.pin();
                boolean gone = s.active() && (s.getKind() == ShadeScene.Kind.POSSESS || s.getKind() == ShadeScene.Kind.POOL && s.state() == 0);
                if (gone && s.caster() instanceof AbstractClientPlayer p) {
                    // The gesture of the cast is over: their shape crawls, and while one's own goes on, no hand is drawn before one
                    ClientAnimations.stop(p);
                }
            }
        }
        // One sees oneself run, from behind; and sees from the eyes of whoever one is in; till one is oneself again
        ShadeScene pool = ShadeForms.of(mc.player, ShadeScene.Kind.POOL), within = ShadeForms.of(mc.player, ShadeScene.Kind.POSSESS);
        boolean flat = pool != null && pool.state() == 0, in = within != null && within.state() == 1;
        if ((flat || in) && before == null) {
            before = mc.options.getCameraType();
            if (in || before.isFirstPerson()) {
                mc.options.setCameraType(in ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK);
            }
        } else if (!flat && !in && before != null) {
            mc.options.setCameraType(before);
            before = null;
        }
        // As they see: a spider, a creeper, an enderman do not see as we do (what the game shows one who watches through them)
        ShadeScene through = seeing();
        Entity whose = through == null ? null : through.victim();
        if (whose != eyes) {
            eyes = whose;
            mc.gameRenderer.checkEntityPostEffect(whose != null ? whose : mc.options.getCameraType().isFirstPerson() ? mc.getCameraEntity() : null);
        }
    }

    /** The eyes that open: black lids, one's own closing as one goes in, then theirs, that blink once. And round what they see, the dark one is. */
    static void lids(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        ShadeScene s = mc.player == null || mc.options.hideGui || !mc.options.getCameraType().isFirstPerson() ? null : ShadeForms.of(mc.player, ShadeScene.Kind.POSSESS);
        if (s == null) {
            return;
        }
        float pt = delta.getGameTimeDeltaPartialTick(false), since = s.sinceFlash(pt), open;
        if (s.state() == 0) {
            open = 1 - Mth.clamp((s.age(pt) - ShadeScene.GOES_IN + 4) / 3, 0, 1);
        } else {
            float blink = 1 - Mth.clamp(Math.abs(since - 13) / 2.5f, 0, 1);
            open = Mth.clamp((since - 1) / 8, 0, 1) * (1 - .85f * blink);
            UmbraClient.shadowed(g, .62f * Mth.clamp(since / 10, 0, 1) * (.94f + .06f * Mth.sin(since * .11f)));
        }
        if (open > .995f) {
            return;
        }
        int w = g.guiWidth(), h = g.guiHeight(), step = 4;
        for (int x = 0; x < w; x += step) {
            float q = (x + step * .5f) / w * 2 - 1, half = h * .5f * open * 1.5f * Mth.sqrt(1 - .55f * q * q);
            for (int k = 0; k < 4; k++) {
                // Their edge, soft
                int cut = Math.round(h * .5f - half) + k * 5;
                if (cut > 0) {
                    int c = k == 0 ? 0xFF000000 : 0x50000000;
                    g.fill(x, 0, Math.min(w, x + step), Math.min(cut, h / 2 + 1), c);
                    g.fill(x, Math.max(h - cut, h / 2), Math.min(w, x + step), h, c);
                }
            }
        }
    }
}
