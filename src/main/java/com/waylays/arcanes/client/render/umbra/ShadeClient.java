package com.waylays.arcanes.client.render.umbra;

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
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

/**
 * Those a shadow has, or who are one ({@link ShadeScene}), as they are seen: gone into the ground, dragged on their back, hung by
 * threads, their eyes white; and the clicks of one who has no hand of their own.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class ShadeClient {
    /** How the one playing saw before they were a pool on the ground: given back to them as they get up. */
    private static CameraType before;
    private static boolean fresh = true;

    private ShadeClient() {}

    /** Turned by {@code angle} about {@code axis}, {@code high} above their feet. */
    private static void turn(PoseStack ps, Vector3f axis, float angle, double high) {
        ps.translate(0, high, 0);
        ps.mulPose(Axis.of(axis).rotation(angle));
        ps.translate(0, -high, 0);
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
        if (ShadeForms.of(e, ShadeScene.Kind.POSSESS) != null) {
            event.setCanceled(true);
            return;
        }
        ShadeScene drags = ShadeForms.of(e, ShadeScene.Kind.HARROW);
        if (drags != null) {
            float yaw = Mth.rotLerp(pt, e.yRotO, e.getYRot()) * Mth.DEG_TO_RAD, since = drags.sinceFlash(pt);
            Vector3f across = new Vector3f(Mth.cos(yaw), 0, Mth.sin(yaw));
            if (drags.state() == 0) {
                Vec3 go = e.getPosition(1).subtract(e.getPosition(0));
                float up = (float) Mth.clamp(go.y * 1.4, -.5, 1);
                turn(ps, across, 1.12f * Mth.clamp(drags.age(pt) / 5, 0, 1) * (1 - Math.max(0, up)), h * .5);
            } else if (drags.state() == 1 && since > ShadeScene.TOSS - 4) {
                event.setCanceled(true);
            } else if (drags.state() == 2) {
                turn(ps, across, 2.5f, h * .5);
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
        ShadeScene hung = ShadeForms.on(e, ShadeScene.Kind.PUPPET);
        if (hung != null && hung.keeps(e)) {
            // Hung by the head, the rest of them comes after
            Vec3 go = hung.getPosition(1).subtract(hung.getPosition(0)).multiply(1, 0, 1);
            double fast = go.length();
            float idle = .10f * Mth.sin(hung.age(pt) * .17f);
            if (fast > .03) {
                Vector3f axis = go.scale(1 / fast).toVector3f().cross(0, 1, 0);
                turn(ps, axis, (float) Math.min(1.25, fast * 1.3), h * .92);
            }
            turn(ps, new Vector3f(0, 0, 1), idle, h * .92);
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
        ShadeScene pool = ShadeForms.of(e, ShadeScene.Kind.POOL), within = ShadeForms.on(e, ShadeScene.Kind.POSSESS);
        if (pool != null) {
            there = Mth.clamp(pool.sunk(pt) * 1.8f, 0, 1);
        } else if (within != null && within.state() == 1) {
            float since = within.sinceFlash(pt);
            there = .30f + .10f * Mth.sin(since * .13f) + .6f * (1 - Mth.clamp(since / 10, 0, 1));
            eyes = Mth.clamp(since / 5, 0, 1);
        }
        if (there > .02f || eyes > .02f) {
            SceneBuffers b = SceneBuffers.begin();
            VoidBodies.draw(e, pt, event.getPoseStack(), b, Dark.left(Dark.BODY, there), eyes, null);
            b.flush(event.getMultiBufferSource());
        }
    }

    /** One's own hand is not there either. */
    @SubscribeEvent
    public static void hand(RenderHandEvent event) {
        LivingEntity me = Minecraft.getInstance().player;
        if (me != null && (ShadeForms.of(me, ShadeScene.Kind.POOL) != null || ShadeForms.of(me, ShadeScene.Kind.POSSESS) != null)) {
            event.setCanceled(true);
        }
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
                PacketDistributor.sendToServer(new ShadePackets.Click(ShadePackets.Click.STRIKE));
            } else if (pool != null && pool.state() == 0) {
                PacketDistributor.sendToServer(new ShadePackets.Click(ShadePackets.Click.RISE));
            }
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.options.keyAttack.isDown()) {
            fresh = true;
        }
        if (mc.player == null) {
            before = null;
            return;
        }
        // One sees oneself run: from behind, till one is oneself again
        ShadeScene pool = ShadeForms.of(mc.player, ShadeScene.Kind.POOL);
        boolean flat = pool != null && pool.state() == 0;
        if (flat && before == null) {
            before = mc.options.getCameraType();
            if (before.isFirstPerson()) {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
        } else if (!flat && before != null) {
            mc.options.setCameraType(before);
            before = null;
        }
    }

    /** The legs of one possessed go as those of who is in them do (one who is carried does not walk, to the game). */
    @SubscribeEvent
    public static void walks(EntityTickEvent.Post event) {
        if (event.getEntity().level().isClientSide && event.getEntity() instanceof LivingEntity e && e.getVehicle() instanceof ShadeScene s && s.getKind() == ShadeScene.Kind.POSSESS && s.caster() != null) {
            LivingEntity by = s.caster();
            double fast = Math.hypot(by.getX() - by.xo, by.getZ() - by.zo);
            e.walkAnimation.setSpeed((float) Math.min(1, fast * 4));
        }
    }
}
