package com.waylays.arcanes.client.render.nightmare;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.CutBuffer;
import com.waylays.arcanes.client.render.ElementFx;
import com.waylays.arcanes.client.render.steam.SteamArms;
import com.waylays.arcanes.entity.nightmare.NightmareScene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Vector3f;

/**
 * Those the Abyss of a Thousand Shadows has: drawn going down into the hole, though they have not moved and there is no hole.
 * <p>
 * The ground would hide whatever is drawn under it. So each face is cut along the ground and along the hole's edge as the eye sees it, and what is under the ground
 * is brought up along the eye's own rays till it lies just over it: seen from there, nothing tells it from a body further and further down. A few dozen faces for
 * each one who falls, no pass more.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
final class Falling extends CutBuffer {
    /** The hole's edge is taken for a polygon of so many sides. */
    private static final int SIDES = 12;
    private static boolean busy;

    /** The ground, the hole's middle and its radius, all from the eye. */
    private final float ground, midX, midZ, radius;

    private Falling(MultiBufferSource out, float ground, float midX, float midZ, float radius) {
        super(out);
        this.ground = ground;
        this.midX = midX;
        this.midZ = midZ;
        this.radius = radius;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void body(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity e = event.getEntity();
        NightmareScene pit = busy || event.isCanceled() ? null : NightmareScene.pitOf(e);
        if (pit == null) {
            return;
        }
        float pt = event.getPartialTick(), t = pit.falling(e, pt), down = t < 0 ? 0 : NightmareScene.fallen(t);
        PoseStack ps = event.getPoseStack();
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(), at = e.getPosition(pt).subtract(eye), hole = pit.getPosition(pt).subtract(eye);
        // Not in a menu, where the same body may be shown
        if (down < .01f || ps.last().pose().getTranslation(new Vector3f()).distance(at.toVector3f()) > .7f) {
            return;
        }
        float ground = (float) hole.y + .045f + ElementFx.floorLift(pit), half = e.getBbHeight() / 2, tumble = Math.min(1, t / 26) * Mth.clamp((NightmareScene.FALL - t) / 8, 0, 1);
        event.setCanceled(true);
        busy = true;
        ps.pushPose();
        try {
            ps.translate(0, half - down, 0);
            ps.mulPose(Axis.YP.rotation(e.getId()));
            ps.mulPose(Axis.XP.rotation((.55f + .25f * Mth.sin(t * .21f)) * tumble));
            ps.mulPose(Axis.ZP.rotation(.45f * Mth.sin(t * .16f + e.getId()) * tumble));
            ps.mulPose(Axis.YP.rotation(-e.getId()));
            ps.translate(0, -half, 0);
            // Seen from under the ground or level with it, the ground itself hides them
            draw(event.getRenderer(), e, pt, ps, ground < -.12f ? new Falling(event.getMultiBufferSource(), ground, (float) hole.x, (float) hole.z, pit.wide(pt) * .86f) : event.getMultiBufferSource(), event.getPackedLight());
        } finally {
            ps.popPose();
            busy = false;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void draw(LivingEntityRenderer renderer, LivingEntity e, float pt, PoseStack ps, MultiBufferSource out, int light) {
        renderer.render(e, Mth.lerp(pt, e.yRotO, e.getYRot()), pt, ps, out, light);
    }

    // ---------------------------------------------------------------- what the one who falls feels

    /** How long this client's own player, seen from their own eyes, has been falling (less than 0: they are not). */
    private static float own(double pt) {
        LocalPlayer me = Minecraft.getInstance().player;
        NightmareScene pit = me == null || !SteamArms.firstPerson(me) ? null : NightmareScene.pitOf(me);
        return pit == null ? -1 : pit.falling(me, (float) pt);
    }

    private static float hold(float t) {
        return Mth.clamp(t / 8, 0, 1) * Mth.clamp((NightmareScene.FALL - t) / 6, 0, 1);
    }

    @SubscribeEvent
    public static void sway(ViewportEvent.ComputeCameraAngles event) {
        float t = own(event.getPartialTick());
        if (t >= 0) {
            event.setRoll(event.getRoll() + 9 * Mth.sin(t * .11f) * hold(t));
            event.setPitch(event.getPitch() + 5 * Mth.sin(t * .17f + 1) * hold(t));
        }
    }

    @SubscribeEvent
    public static void widen(ViewportEvent.ComputeFov event) {
        float t = own(event.getPartialTick());
        if (t >= 0 && event.usedConfiguredFov()) {
            event.setFOV(event.getFOV() * (1 + .16 * hold(t)));
        }
    }

    // ---------------------------------------------------------------- faces cut and brought up

    @Override
    protected void give(VertexConsumer to, float[][] face) {
        float low = Math.min(Math.min(face[0][Y], face[1][Y]), Math.min(face[2][Y], face[3][Y]));
        if (low >= ground) {
            fan(to, face);
            return;
        }
        fan(to, cut(face, 0, -1, 0, ground));
        float[][] under = cut(face, 0, 1, 0, -ground);
        for (int i = 0; i < SIDES && under.length > 2; i++) {
            // The plane through the eye and one side of the hole's edge
            float a = i * Mth.TWO_PI / SIDES, x = Mth.cos(a), z = Mth.sin(a);
            under = cut(under, x, -(x * midX + z * midZ + radius) / ground, z, 0);
        }
        for (int i = 1; i + 1 < under.length; i += 2) {
            for (int k : new int[]{0, i, i + 1, Math.min(i + 2, under.length - 1)}) {
                float[] q = under[k];
                float deep = Math.max(0, ground - q[Y]);
                point(to, q, (ground + .015f + .10f * (float) Math.exp(-deep * 2)) / Math.min(q[Y], -.01f), (float) Math.exp(-deep * .42f));
            }
        }
    }
}
