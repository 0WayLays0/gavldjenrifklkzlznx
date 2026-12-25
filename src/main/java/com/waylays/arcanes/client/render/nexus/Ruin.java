package com.waylays.arcanes.client.render.nexus;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** What the place does while the film lasts: when nothing weighs any more, blocks of its ground come out of it, hang, and go back each to its own place. */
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
            if (n.lengthSquared() < 9 || along > 0 && along < g.far && off < 1.7f + along * along * .02f) {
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

    /** When one of them leaves the ground, and when it is home again (between the two, there is a hole where it was: see NexusShow). */
    static float leaves(float seed) {
        return Film.LOOSE + 2.6f * Film.hash(seed);
    }

    static float home(float seed) {
        return Film.LANDS + .55f * Film.hash(seed + 3);
    }

    /** Where one of them is at this moment; false while it is in the ground. */
    private static boolean moves(Stage g, Place.Stone q, Matrix4f m) {
        float s = q.seed, now = Math.min(g.t, Film.HUSH) - leaves(s);
        // (drawn a moment longer than it is away: the ground takes a frame or two to be whole again)
        if (now < 0 || g.t > home(s) + .25f) {
            return false;
        }
        Vector3f h = q.home;
        float high = (.7f + 3.6f * Film.hash(s + 2)) * (1 - (float) Math.exp(-now * .42f)) * Film.on(now, -.4f, 1.2f), falls = Mth.sqrt(high / 4.9f), u = Mth.clamp((g.t - home(s) + falls) / Math.max(.05f, falls), 0, 1);
        high *= 1 - u * u;
        // They turn a little, and come level again to go in as they came out
        float free = Film.on(high, .05f, 1.1f);
        m.identity().translate(h.x, h.y + high + .05f * free * Film.drift(now * .5f, s), h.z).rotateXYZ(.26f * free * Film.drift(now * .22f, s), .30f * free * Film.drift(now * .15f, s + 4), .26f * free * Film.drift(now * .19f, s + 8)).scale(1.001f);
        return true;
    }
}
