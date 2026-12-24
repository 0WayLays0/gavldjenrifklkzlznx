package com.waylays.arcanes.client.render.umbra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * A cloak that is cloth: points held together, that fall, are blown about, trail behind whoever wears it and lie against their
 * body; worked out once a game tick, drawn in between. Its points are kept from the feet of its bearer, along the world's
 * axes, so that it does not know when they turn: it follows late, as cloth does.
 */
final class Cloak {
    /** Its columns (from one side of the chest, round the back, to the other) and rows (the collar, the shoulders, then down). */
    private static final int COLS = 19, ROWS = 15, N = COLS * ROWS;
    /** How long it is below the shoulders, how wide from column to column at the shoulders and at the hem. */
    private static final float LONG = 1.20f, NARROW = .104f, WIDE = .205f;
    private static final int PULLS = 7;
    /** Drawn finer than it is worked out. */
    private static final int FINE = 3;

    private final float[] at = new float[N * 3], was = new float[N * 3], drawn = new float[N * 3];
    private final int seed;
    private long now = Long.MIN_VALUE;
    private double bx, by, bz;

    Cloak(int seed) {
        this.seed = seed;
    }

    private static int id(int row, int col) {
        return (row * COLS + col) * 3;
    }

    /** Where the point ({@code row} 0 or 1, {@code col}) is sewn, on a body facing +Z, {@code reach} (0 to 1) its right arm out of it. */
    private static Vector3f sewn(int row, int col, float reach) {
        float q = col / (COLS - 1f) * 2 - 1, a = q * (q > 0 ? 2.32f : 2.12f - .45f * reach);
        return row == 0 ? new Vector3f(Mth.sin(a) * .205f, 1.515f, -Mth.cos(a) * .205f) : new Vector3f(Mth.sin(a) * .535f, 1.46f - .03f * Math.abs(q), -Mth.cos(a) * .24f);
    }

    /** How it hangs of itself, on a body facing +Z: wide, falling away from the shoulders, open before them. */
    private static Vector3f hung(int row, int col, float reach) {
        float low = (row - 1) / (ROWS - 2f), q = col / (COLS - 1f) * 2 - 1, a = q * (q > 0 ? Mth.lerp(low, 2.32f, 1.98f) : Mth.lerp(low, 2.12f, 1.72f) - .5f * reach);
        float fold = 1 + .085f * low * Mth.sin(a * 6.5f);
        return new Vector3f(Mth.sin(a) * Mth.lerp(low, .535f, .96f) * fold, 1.45f - low * LONG * .97f, -Mth.cos(a) * Mth.lerp(low, .24f, .66f) * fold - .10f * low * low);
    }

    /**
     * Brings it up to {@code time} (the game's), its bearer at ({@code x}, {@code y}, {@code z}), turned by {@code yaw}
     * (radians), leaning by {@code lean} (from their feet, along the world's axes), {@code size} of a man; the ground {@code drop}
     * below their feet; {@code storm}: how much the air about them stirs.
     */
    void advance(long time, double x, double y, double z, float yaw, Matrix4f lean, float size, float reach, float drop, float storm) {
        if (now != Long.MIN_VALUE && time <= now) {
            return;
        }
        double dx = x - bx, dy = y - by, dz = z - bz;
        boolean fresh = now == Long.MIN_VALUE || time - now > 20 || dx * dx + dy * dy + dz * dz > 16;
        int steps = fresh ? 45 : (int) Math.min(4, time - now);
        if (fresh) {
            dx = dy = dz = 0;
            for (int i = 0; i < ROWS; i++) {
                for (int j = 0; j < COLS; j++) {
                    Vector3f p = sewn(Math.min(i, 1), j, reach);
                    float down = Math.max(0, i - 1) / (ROWS - 2f);
                    put(i, j, lean.transformPosition(p.mul(1 + .5f * down, 1, 1 + .8f * down).add(0, -down * LONG, 0).mul(size).rotateY(-yaw)));
                }
            }
            System.arraycopy(at, 0, was, 0, at.length);
        }
        now = time;
        bx = x;
        by = y;
        bz = z;
        for (int s = 0; s < steps; s++) {
            System.arraycopy(at, 0, drawn, 0, at.length);
            step(time - steps + s, (float) (dx / steps), (float) (dy / steps), (float) (dz / steps), yaw, lean, size, reach, drop, storm);
        }
    }

    private void put(int row, int col, Vector3f p) {
        int k = id(row, col);
        at[k] = p.x;
        at[k + 1] = p.y;
        at[k + 2] = p.z;
    }

    private void step(long time, float dx, float dy, float dz, float yaw, Matrix4f lean, float size, float reach, float drop, float storm) {
        float t = time * .05f, sx = Mth.sin(t * .37f + seed) * .010f, sz = Mth.cos(t * .29f + seed * 2) * .010f, going = Mth.sqrt(dx * dx + dy * dy + dz * dz);
        // Its own shape, that it goes back to when nothing stirs it
        float own = .16f / (1 + 7 * going);
        for (int i = 2; i < ROWS; i++) {
            float low = (i - 1) / (ROWS - 2f);
            for (int j = 0; j < COLS; j++) {
                int k = id(i, j);
                float px = at[k], py = at[k + 1], pz = at[k + 2];
                Vector3f home = lean.transformPosition(hung(i, j, reach).mul(size).rotateY(-yaw));
                // It stays where it was in the world as they go
                float vx = Mth.clamp((px - was[k]) * .90f, -.6f, .6f), vy = Mth.clamp((py - was[k + 1]) * .90f, -.6f, .6f), vz = Mth.clamp((pz - was[k + 2]) * .90f, -.6f, .6f);
                float n1 = WaterMesh.noise(px * 1.6f + t, py * 1.3f - t * 1.7f, seed), n2 = WaterMesh.noise(pz * 1.6f - t, py * 1.3f - t * 1.5f, seed + 9);
                float far = Mth.sqrt(px * px + pz * pz) + .001f, out = .0055f * low * storm;
                was[k] = px - dx;
                was[k + 1] = py - dy;
                was[k + 2] = pz - dz;
                at[k] = px - dx + vx + (sx + .030f * n1 * storm) * low + px / far * out + (home.x - px) * own;
                at[k + 1] = py - dy + vy - .030f * size + (.011f + .012f * n2) * storm * low + (home.y - py) * own * .5f;
                at[k + 2] = pz - dz + vz + (sz + .030f * n2 * storm) * low + pz / far * out + (home.z - pz) * own;
            }
        }
        for (int row = 0; row < 2; row++) {
            for (int j = 0; j < COLS; j++) {
                put(row, j, lean.transformPosition(sewn(row, j, reach).mul(size).rotateY(-yaw)));
            }
        }
        float tall = LONG * size / (ROWS - 2);
        Matrix4f back = new Matrix4f(lean).invert();
        Vector3f p = new Vector3f();
        for (int n = 0; n < PULLS; n++) {
            for (int i = 1; i < ROWS; i++) {
                float across = Mth.lerp((i - 1) / (ROWS - 2f), NARROW, WIDE) * size;
                for (int j = 0; j < COLS; j++) {
                    if (i > 1) {
                        pull(id(i - 1, j), id(i, j), tall, i == 2 ? 0 : .5f, 1, false);
                        if (j + 1 < COLS) {
                            pull(id(i, j), id(i, j + 1), across, .5f, .8f, true);
                        }
                    }
                }
            }
            for (int i = 2; i < ROWS; i++) {
                for (int j = 0; j < COLS; j++) {
                    int k = id(i, j);
                    // Off their body (wide as their arms at the chest, narrower at the legs) and off the ground
                    back.transformPosition(p.set(at[k], at[k + 1], at[k + 2])).rotateY(yaw).div(size);
                    float up = Mth.clamp((p.y - .35f) / .75f, 0, 1), ex = Mth.lerp(up, .30f, .535f), ez = Mth.lerp(up, .235f, .215f);
                    float d = p.x * p.x / (ex * ex) + p.z * p.z / (ez * ez);
                    if (d < 1 && p.y > -.05f && p.y < 1.5f) {
                        float f = 1 / Mth.sqrt(Math.max(d, .01f));
                        lean.transformPosition(p.mul(f, 1, f).mul(size).rotateY(-yaw));
                        at[k] = Mth.lerp(.7f, at[k], p.x);
                        at[k + 1] = Mth.lerp(.7f, at[k + 1], p.y);
                        at[k + 2] = Mth.lerp(.7f, at[k + 2], p.z);
                    }
                    at[k + 1] = Math.max(at[k + 1], .03f - drop);
                }
            }
        }
    }

    /** Two points brought to {@code rest} apart, the first moved by {@code share} of what is needed; {@code loose}: only if they are further. */
    private void pull(int a, int b, float rest, float share, float how, boolean loose) {
        float x = at[b] - at[a], y = at[b + 1] - at[a + 1], z = at[b + 2] - at[a + 2], d = Mth.sqrt(x * x + y * y + z * z);
        if (d < 1.0E-5f || loose && d < rest) {
            return;
        }
        float k = (d - rest) / d * how, ka = k * share, kb = k * (1 - share);
        at[a] += x * ka;
        at[a + 1] += y * ka;
        at[a + 2] += z * ka;
        at[b] -= x * kb;
        at[b + 1] -= y * kb;
        at[b + 2] -= z * kb;
    }

    private float val(int row, int col, int axis, float pt) {
        int k = id(Mth.clamp(row, 0, ROWS - 1), Mth.clamp(col, 0, COLS - 1)) + axis;
        return Mth.lerp(pt, drawn[k], at[k]);
    }

    /** Between four in a row, {@code f} of the way from the second to the third. */
    private static float curve(float a, float b, float c, float d, float f) {
        return .5f * (2 * b + (c - a) * f + (2 * a - 5 * b + 4 * c - d) * f * f + (3 * b - a - 3 * c + d) * f * f * f);
    }

    /** Draws it, the pose at its bearer's feet along the world's axes; {@code down} (0 to 1): how much of it is there yet. */
    void draw(PoseStack ps, MultiBufferSource b, float pt, float down, int look) {
        if (down < .04f || now == Long.MIN_VALUE) {
            return;
        }
        int nc = (COLS - 1) * FINE + 1, rows = ROWS + 2;
        float[][][] row = new float[ROWS][nc][3];
        for (int i = 0; i < ROWS; i++) {
            for (int j = 0; j < nc; j++) {
                int c = Math.min(j / FINE, COLS - 2);
                float f = (float) (j - c * FINE) / FINE;
                for (int x = 0; x < 3; x++) {
                    row[i][j][x] = curve(val(i, c - 1, x, pt), val(i, c, x, pt), val(i, c + 1, x, pt), val(i, c + 2, x, pt), f);
                }
            }
        }
        Vector3f[][] pts = new Vector3f[rows][nc];
        float[][] u = new float[rows][nc], w = new float[rows][nc];
        int[][] col = new int[rows][nc];
        for (int j = 0; j < nc; j++) {
            for (int i = 0; i < rows; i++) {
                if (i < ROWS) {
                    // While it comes, it is let down from the shoulders
                    float s = i < 2 ? i : 1 + (i - 1) * down;
                    int k = Math.min((int) s, ROWS - 2);
                    float f = s - k;
                    pts[i][j] = new Vector3f(Mth.lerp(f, row[k][j][0], row[k + 1][j][0]), Mth.lerp(f, row[k][j][1], row[k + 1][j][1]), Mth.lerp(f, row[k][j][2], row[k + 1][j][2]));
                } else {
                    // Its hem, torn in points
                    Vector3f on = new Vector3f(pts[ROWS - 1][j]).sub(pts[ROWS - 2][j]);
                    float len = Math.max(1.0E-3f, on.length());
                    pts[i][j] = new Vector3f(pts[ROWS - 1][j]).add(on.mul(tongue(j) * (i == ROWS ? .5f : 1) * down / len));
                }
                col[i][j] = look;
            }
        }
        WaterMesh.grid(Dark.plain(b), ps.last(), pts, u, w, col, HollowArt.FULL);
    }

    /** How far the hem comes down past the rest there: points, no two alike. */
    private float tongue(int j) {
        float x = j / 4.6f + seed % 13;
        int k = Mth.floor(x);
        float a = BossMesh.hash(seed + k * 7), b = BossMesh.hash(seed + k * 7 + 7), f = x - k;
        float ha = k % 2 == 0 ? .02f + .10f * a : .24f + .26f * a, hb = k % 2 == 0 ? .24f + .26f * b : .02f + .10f * b;
        return Mth.lerp(f, ha, hb);
    }
}
