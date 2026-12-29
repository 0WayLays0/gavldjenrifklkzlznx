package com.waylays.arcanes.rp.triggers.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.rp.triggers.Triggers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.List;

/**
 * The zone triggers a game master asked to see (/arcanes declencheur montrer): their boxes drawn as lines, red for a zone
 * that is on, yellow for one that is off. The server sends the list once a second; without news for
 * {@link #KEEP_MS} ms, or on an empty list, nothing is drawn any more.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class ZoneOutlines {
    /** How long a list is drawn without news from the server. */
    static final long KEEP_MS = 2500;

    private static volatile List<Triggers.Outline> boxes = List.of();
    private static volatile long until;

    private ZoneOutlines() {}

    /** The zones being shown now (empty when none, or when the server has not said anything for a while). */
    public static List<Triggers.Outline> shown() {
        return System.currentTimeMillis() > until ? List.of() : boxes;
    }

    public static void set(Triggers.Outlines packet) {
        boxes = List.copyOf(packet.boxes());
        until = System.currentTimeMillis() + KEEP_MS;
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        List<Triggers.Outline> shown = boxes;
        if (shown.isEmpty() || System.currentTimeMillis() > until || Minecraft.getInstance().level == null) {
            return;
        }
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        for (Triggers.Outline o : shown) {
            float g = o.on() ? .15f : .85f;
            float b = o.on() ? .1f : .2f;
            LevelRenderer.renderLineBox(pose, lines, o.minX(), o.minY(), o.minZ(), o.maxX(), o.maxY(), o.maxZ(), 1f, g, b, 1f);
        }
        pose.popPose();
        buffers.endBatch(RenderType.lines());
    }
}
