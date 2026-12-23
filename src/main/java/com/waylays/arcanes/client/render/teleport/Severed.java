package com.waylays.arcanes.client.render.teleport;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.CutBuffer;
import com.waylays.arcanes.entity.teleport.TeleportScene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.IOException;

/** A body cut in two along a plane, one side of it drawn, its flesh turned to light at the cut: those who have just been moved are first there by half. */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
final class Severed extends CutBuffer {
    private static boolean busy;

    /** Keeps what has {@code way . p + off <= 0}. */
    private final Vector3f way;
    private final float off;
    private final int glow;

    Severed(MultiBufferSource out, Vector3f way, float off, int glow) {
        super(out);
        this.way = way;
        this.off = off;
        this.glow = glow;
    }

    @EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {}

        @SubscribeEvent
        public static void shaders(RegisterShadersEvent event) throws IOException {
            RiftLook.load(event);
        }
    }

    @Override
    protected void give(VertexConsumer to, float[][] face) {
        // A thin band by the cut, then all the rest
        float[][] left = cut(face, way.x, way.y, way.z, off), band = cut(left, -way.x, -way.y, -way.z, -off - .05f), rest = cut(left, way.x, way.y, way.z, off + .05f);
        fan(to, rest);
        for (int i = 0; i < band.length; i++) {
            float[] p = band[i].clone();
            p[R] = Math.min(255, p[R] * .3f + (glow >> 16 & 255));
            p[G] = Math.min(255, p[G] * .3f + (glow >> 8 & 255));
            p[B] = Math.min(255, p[B] * .3f + (glow & 255));
            p[LU] = p[LV] = 240;
            band[i] = p;
        }
        fan(to, band);
    }

    /** Draws {@code who} where {@code ps} is, the side {@code side} of a cut across {@code across} through their middle, moved {@code by}. */
    @SuppressWarnings("unchecked")
    static void draw(LivingEntity who, EntityRenderer<?> renderer, Vector3f across, float by, int side, PoseStack ps, MultiBufferSource out, int light, float pt) {
        boolean was = busy;
        busy = true;
        try {
            Vector3f mid = ps.last().pose().getTranslation(new Vector3f()).add(0, who.getBbHeight() / 2, 0);
            ((EntityRenderer<LivingEntity>) renderer).render(who, Mth.lerp(pt, who.yRotO, who.getYRot()), pt, ps, new Severed(out, new Vector3f(across).mul(-side), side * (across.dot(mid) + by), RiftArt.VIOLET), light);
        } finally {
            busy = was;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void body(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity e = event.getEntity();
        float pt = event.getPartialTick(), t = busy || event.isCanceled() ? -1 : TeleportScene.cut(e, pt);
        if (t < 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Vec3 at = e.getPosition(pt).subtract(mc.gameRenderer.getMainCamera().getPosition());
        // Not in a menu, where the same body may be shown
        if (event.getPoseStack().last().pose().getTranslation(new Vector3f()).distance(at.toVector3f()) > .7f) {
            return;
        }
        event.setCanceled(true);
        Quaternionf camera = mc.getEntityRenderDispatcher().cameraOrientation();
        Vector3f across = camera.transform(new Vector3f(1, 0, 0)).mul(.95f).sub(camera.transform(new Vector3f(0, 1, 0)).mul(.31f)).normalize();
        draw(e, event.getRenderer(), across, -1.1f * e.getBbWidth() * RiftArt.ramp(t, 3, TeleportScene.SPLIT), 1, event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), pt);
    }

    /** One's own step: the world is drawn long for a moment. */
    @SubscribeEvent
    public static void stretch(ViewportEvent.ComputeFov event) {
        LocalPlayer me = Minecraft.getInstance().player;
        float t = me == null || !event.usedConfiguredFov() ? -1 : TeleportScene.cut(me, (float) event.getPartialTick());
        if (t >= 0) {
            event.setFOV(event.getFOV() * (1 + .28 * (1 - RiftArt.ramp(t, 0, 9))));
        }
    }
}
