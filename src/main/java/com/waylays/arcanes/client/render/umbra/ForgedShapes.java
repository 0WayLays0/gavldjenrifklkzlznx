package com.waylays.arcanes.client.render.umbra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.BoneRender;
import com.waylays.arcanes.client.render.RenderHelper;
import net.minecraft.client.renderer.LightTexture;
import org.joml.Vector3f;

/** The few shapes the things of the Abyssal Forge are made of. */
final class ForgedShapes {
    private ForgedShapes() {}

    static Vector3f v(double x, double y, double z) {
        return new Vector3f((float) x, (float) y, (float) z);
    }

    /** Glass and metal in the dark still show a little: never less lit than this. */
    static int atLeast(int light, int least) {
        return LightTexture.pack(Math.max(least, LightTexture.block(light)), LightTexture.sky(light));
    }

    static void put(VertexConsumer c, PoseStack.Pose p, Vector3f at, float u, float v, int argb, int light, Vector3f n) {
        RenderHelper.vertex(c, p, at.x, at.y, at.z, u, v, argb, light, n.x, n.y, n.z);
    }

    static void ball(VertexConsumer c, PoseStack.Pose p, Vector3f at, float rx, float ry, int segs, int rings, int argb, int light) {
        BoneRender.blob(c, p, at, v(rx, 0, 0), v(0, ry, 0), v(0, 0, rx), segs, rings, light, argb);
    }
}
