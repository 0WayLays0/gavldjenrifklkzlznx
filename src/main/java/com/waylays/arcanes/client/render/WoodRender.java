package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * Wood Magic's textures, and a round face laid with one (its shapes are built in {@link WoodArt}).
 */
public final class WoodRender {
    public static final ResourceLocation BARK = ArcanesOublies.id("textures/entity/wood/bark.png");
    public static final ResourceLocation VINE = ArcanesOublies.id("textures/entity/wood/vine.png");
    /** A log's cut end: its rings, its heart, cracks, a rim of bark. */
    public static final ResourceLocation LOG_END = ArcanesOublies.id("textures/entity/wood/log_end.png");
    /** Amber: warm gold with darker streaks and little bubbles (drawn see-through). */
    public static final ResourceLocation AMBER = ArcanesOublies.id("textures/entity/wood/amber.png");
    /** Pale split wood, the grain running along it. */
    public static final ResourceLocation GRAIN = ArcanesOublies.id("textures/entity/wood/grain.png");

    private WoodRender() {}

    /**
     * A round face {@code r} wide round {@code centre}, in the plane of the unit vectors {@code e1} and {@code e2}, facing
     * {@code e1 x e2}; the texture laid on it as a disc (its middle at the centre).
     */
    public static void disc(VertexConsumer c, PoseStack.Pose p, Vector3f centre, Vector3f e1, Vector3f e2, float r, int sides, int light, int argb) {
        Vector3f n = new Vector3f(e1).cross(e2).normalize();
        for (int i = 0; i < sides; i++) {
            float a0 = i * Mth.TWO_PI / sides, a1 = (i + 1) * Mth.TWO_PI / sides;
            Vector3f p0 = new Vector3f(centre).add(new Vector3f(e1).mul(Mth.cos(a0) * r)).add(new Vector3f(e2).mul(Mth.sin(a0) * r));
            Vector3f p1 = new Vector3f(centre).add(new Vector3f(e1).mul(Mth.cos(a1) * r)).add(new Vector3f(e2).mul(Mth.sin(a1) * r));
            RenderHelper.vertex(c, p, centre.x, centre.y, centre.z, .5f, .5f, argb, light, n.x, n.y, n.z);
            RenderHelper.vertex(c, p, p0.x, p0.y, p0.z, .5f + .5f * Mth.cos(a0), .5f + .5f * Mth.sin(a0), argb, light, n.x, n.y, n.z);
            RenderHelper.vertex(c, p, p1.x, p1.y, p1.z, .5f + .5f * Mth.cos(a1), .5f + .5f * Mth.sin(a1), argb, light, n.x, n.y, n.z);
            RenderHelper.vertex(c, p, centre.x, centre.y, centre.z, .5f, .5f, argb, light, n.x, n.y, n.z);
        }
    }

}
