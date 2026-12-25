package com.waylays.arcanes.client.render.nexus;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** What the place does while the film lasts: when nothing weighs any more, some of its ground rises, hangs, and comes down with them. */
final class Ruin {
    private Ruin() {}

    static void draw(Stage g) {
        if (g.t < Film.LOOSE || g.t > Film.NIGHT) {
            return;
        }
        Matrix4f m = new Matrix4f();
        Vector3f[] k = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
        Vector3f n = new Vector3f();
        for (Place.Stone q : g.place.stones) {
            if (!moves(g, q, m)) {
                continue;
            }
            // Never between the eye and what it looks at
            m.getTranslation(n).sub(g.eye);
            float along = n.dot(g.on), off = n.lengthSquared() - along * along;
            if (n.lengthSquared() < 5 || along > 0 && along < g.far && off < 1.3f + along * along * .02f) {
                continue;
            }
            VertexConsumer c = g.solid(q.picture);
            for (int f = 0; f < q.faces.size(); f++) {
                float[] w = q.faces.get(f);
                for (int i = 0; i < 4; i++) {
                    m.transformPosition(k[i].set(w[i * 5], w[i * 5 + 1], w[i * 5 + 2]));
                }
                m.transformDirection(n.set(w[20], w[21], w[22])).normalize();
                if (n.x * (g.eye.x - k[0].x) + n.y * (g.eye.y - k[0].y) + n.z * (g.eye.z - k[0].z) < 0) {
                    continue;
                }
                int tint = q.tints.get(f);
                for (int i = 0; i < 4; i++) {
                    g.corner(c, k[i], w[i * 5 + 3], w[i * 5 + 4], g.lit(tint, k[i].x, k[i].y, k[i].z, n.x, n.y, n.z));
                }
            }
        }
    }

    /** Where one of them is at this moment; false while it is still in the ground, or is dust again. */
    private static boolean moves(Stage g, Place.Stone q, Matrix4f m) {
        float s = q.seed, off = Film.LOOSE + 2.4f * Film.hash(s), now = Math.min(g.t, Film.HUSH) - off;
        if (now < 0) {
            return false;
        }
        Vector3f h = q.home;
        float size = .24f + .34f * Film.hash(s + 1), up = 1 - (float) Math.exp(-now * .55f), y = h.y + .5f + size * .5f + (.5f + 4.2f * Film.hash(s + 2)) * up + .10f * Film.drift(now * .5f, s) * up;
        float d = Math.max(0, g.t - Film.FALLS - .1f * Film.hash(s + 3)), low = h.y + .5f + size * .5f, turns = now * (.15f + .25f * Film.hash(s + 4));
        y -= 4.9f * d * d;
        if (y < low) {
            y = low;
            size *= 1 - Film.on(g.t, Film.LANDS + .6f, Film.LANDS + 1.6f);
        }
        m.identity().translate(h.x, y, h.z).rotateXYZ(turns * up, turns * 1.3f * up + s, turns * .7f * up).scale(size);
        return size > .02f;
    }
}
