package com.waylays.arcanes.client.render.blocks;

import net.minecraft.util.Mth;
import org.joml.Quaternionf;

/**
 * Where each block of a {@link BlockMesh} goes when the build does not stand still: it may move, turn, shrink, show
 * through or vanish, each block on its own (a build bursting apart, rising block by block, sinking back). One object,
 * set up before the drawing and asked once or twice per block; it keeps nothing of its own between blocks.
 */
public abstract class Motion {
    public float dx;
    public float dy;
    public float dz;
    public float scale;
    public float alpha;
    public boolean glow;
    public boolean turned;
    public final Quaternionf turn = new Quaternionf();

    final void reset() {
        dx = dy = dz = 0;
        scale = 1;
        alpha = 1;
        glow = false;
        turned = false;
    }

    final boolean moved() {
        return dx != 0 || dy != 0 || dz != 0 || scale != 1 || turned;
    }

    /**
     * Sets where block {@code i} goes: its middle at ({@code x}, {@code y}, {@code z}) in the build, its {@code tag}, its
     * {@code key}, and {@code hash} a number of its own between 0 and 1. Returns false to leave it out.
     */
    public abstract boolean place(int i, float x, float y, float z, int tag, float key, float hash);

    /** Turns the block by these angles (radians). */
    protected final void spin(float ax, float ay, float az) {
        turn.rotationXYZ(ax, ay, az);
        turned = true;
    }

    /**
     * The blocks fly apart from a point, each thrown out and up, turning, falling back under gravity and shrinking
     * away: {@code time} ticks after it broke.
     */
    public static final class Burst extends Motion {
        public float cx, cy, cz;
        public float time;
        /** How hard they are thrown, and how fast they fall (blocks per tick, per tick squared). */
        public float speed = .45f, lift = .35f, gravity = .06f;
        /** When they start shrinking and how long they take to go. */
        public float shrinkFrom = 14, shrinkFor = 10;
        /** Blocks spread their breaking over this many ticks, from the point outward (0: all at once). */
        public float spread;
        public float reach = 1;
        /** Blocks of this tag are left out once it breaks (the hidden inside of a big build); -1: none. */
        public int dropTag = -1;

        public Burst at(float cx, float cy, float cz, float time) {
            this.cx = cx;
            this.cy = cy;
            this.cz = cz;
            this.time = time;
            return this;
        }

        @Override
        public boolean place(int i, float x, float y, float z, int tag, float key, float hash) {
            float ox = x - cx, oy = y - cy, oz = z - cz;
            float d = (float) Math.sqrt(ox * ox + oy * oy + oz * oz);
            float t = time - (spread > 0 ? spread * Math.min(1, d / Math.max(.01f, reach)) : 0);
            if (t <= 0) {
                return true;
            }
            if (tag == dropTag) {
                return false;
            }
            float inv = d < 1.0E-3f ? 0 : 1 / d;
            float v = speed * (.6f + .8f * hash);
            float h2 = hash * 7.31f % 1;
            dx = ox * inv * v * t + (h2 - .5f) * .2f * t;
            dz = oz * inv * v * t + (hash * 3.7f % 1 - .5f) * .2f * t;
            dy = (oy * inv * v + lift * (.5f + h2)) * t - gravity * t * t;
            scale = 1 - Mth.clamp((t - shrinkFrom) / shrinkFor, 0, 1);
            spin(t * (.1f + .25f * hash), t * (.15f * h2), t * (.2f - .1f * hash));
            return scale > .02f;
        }
    }

    /** The blocks rise out of the ground (or sink into it) in the order of their keys: shown up to {@code key}, each taking {@code over} to come up. */
    public static final class Rise extends Motion {
        public float upTo;
        public float over = 4;
        public float depth = 2;

        @Override
        public boolean place(int i, float x, float y, float z, int tag, float key, float hash) {
            float f = (upTo - key) / over;
            if (f <= 0) {
                return false;
            }
            if (f < 1) {
                dy = -(1 - f) * (1 - f) * depth;
            }
            return true;
        }
    }

    /** All the blocks shrink to nothing about their own middles, the ones with a higher hash first: {@code gone} from 0 to 1. */
    public static final class Crumble extends Motion {
        public float gone;
        public float drop = 1.5f;

        @Override
        public boolean place(int i, float x, float y, float z, int tag, float key, float hash) {
            float f = Mth.clamp(gone * 1.6f - (1 - hash) * .6f, 0, 1);
            if (f >= 1) {
                return false;
            }
            if (f > 0) {
                scale = 1 - f;
                dy = -f * f * drop;
            }
            return true;
        }
    }
}
