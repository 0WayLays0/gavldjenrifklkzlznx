package com.waylays.arcanes.client.render.vox;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * A shape made of cubes, one pixel each, like a Minecraft mob's model: built once from its cells, its hidden faces
 * dropped and the visible ones merged into as few quads as the 16 x 16 tiling of its materials allows, then drawn as
 * often as needed. Cell (x, y, z) spans [x, x + 1] x [y, y + 1] x [z, z + 1], less the shape's origin.
 */
public final class VoxShape {
    /** Per quad: four corners of (x, y, z, u, v), then the normal (x, y, z), then 1 if its material glows. */
    static final int STRIDE = 24;
    final float[] quads;
    final int count;
    /** Its size in cells. */
    public final int sx, sy, sz;

    private VoxShape(float[] quads, int count, int sx, int sy, int sz) {
        this.quads = quads;
        this.count = count;
        this.sx = sx;
        this.sy = sy;
        this.sz = sz;
    }

    public int quadCount() {
        return count;
    }

    /** What a cell is made of; null where there is none. */
    @FunctionalInterface
    public interface Cells {
        VoxMat at(int x, int y, int z);
    }

    // ---------------------------------------------------------------- ready-made shapes

    /** A ball of radius {@code r} cells, centred on the origin. */
    public static VoxShape ball(float r, Cells mat) {
        int n = (int) Math.ceil(r * 2);
        float c = n / 2f;
        return of(n, n, n, (x, y, z) -> {
            float dx = x + .5f - c, dy = y + .5f - c, dz = z + .5f - c;
            return dx * dx + dy * dy + dz * dz <= r * r ? mat.at(x, y, z) : null;
        }, c, c, c);
    }

    /**
     * Pixel art stood up in the XY plane and {@code depth} cells thick along Z, like a held item in Minecraft: row 0
     * is its top; each character names a material in {@code legend}, any other (a '.') is empty. Centred on the
     * origin across and in depth, its bottom row on y = 0 unless {@code centreY}.
     */
    public static VoxShape art(String[] rows, Map<Character, VoxMat> legend, int depth, boolean centreY) {
        int h = rows.length;
        int w = 0;
        for (String row : rows) {
            w = Math.max(w, row.length());
        }
        int width = w;
        return of(width, h, depth, (x, y, z) -> {
            String row = rows[h - 1 - y];
            return x < row.length() ? legend.get(row.charAt(x)) : null;
        }, width / 2f, centreY ? h / 2f : 0, depth / 2f);
    }

    /** {@code sx} x {@code sy} x {@code sz} cells, made of what {@code cells} says, its origin at (ox, oy, oz) in cells. */
    public static VoxShape of(int sx, int sy, int sz, Cells cells, float ox, float oy, float oz) {
        byte[] grid = new byte[sx * sy * sz];
        for (int x = 0; x < sx; x++) {
            for (int y = 0; y < sy; y++) {
                for (int z = 0; z < sz; z++) {
                    VoxMat m = cells.at(x, y, z);
                    grid[(x * sy + y) * sz + z] = (byte) (m == null ? 0 : m.ordinal() + 1);
                }
            }
        }
        return mesh(grid, sx, sy, sz, ox, oy, oz);
    }

    // ---------------------------------------------------------------- meshing

    /** The six faces: normal axis and sign, then the axes their texture runs along (u right, v up), with signs. */
    private static final int[][] FACES = {
            {0, 1, 2, -1, 1, 1}, {0, -1, 2, 1, 1, 1},
            {2, 1, 0, 1, 1, 1}, {2, -1, 0, -1, 1, 1},
            {1, 1, 0, 1, 2, -1}, {1, -1, 0, 1, 2, 1},
    };

    private static VoxShape mesh(byte[] grid, int sx, int sy, int sz, float ox, float oy, float oz) {
        int[] size = {sx, sy, sz};
        List<float[]> out = new ArrayList<>();
        for (int[] f : FACES) {
            int d = f[0], sg = f[1], ua = f[2], us = f[3], va = f[4], vs = f[5];
            int nd = size[d], na = size[ua], nb = size[va];
            byte[] mask = new byte[na * nb];
            int[] c = new int[3];
            for (int i = 0; i < nd; i++) {
                for (int a = 0; a < na; a++) {
                    for (int b = 0; b < nb; b++) {
                        c[d] = i;
                        c[ua] = a;
                        c[va] = b;
                        byte m = grid[(c[0] * sy + c[1]) * sz + c[2]];
                        byte face = 0;
                        if (m != 0) {
                            c[d] = i + sg;
                            boolean open = c[d] < 0 || c[d] >= nd || grid[(c[0] * sy + c[1]) * sz + c[2]] == 0;
                            face = open ? m : 0;
                        }
                        mask[a * nb + b] = face;
                    }
                }
                // Greedy: grow each face along u then v, keeping to one material and one 16 x 16 tile
                for (int b = 0; b < nb; b++) {
                    for (int a = 0; a < na; a++) {
                        byte m = mask[a * nb + b];
                        if (m == 0) {
                            continue;
                        }
                        int tu = tileU(a, us), tv = tileV(b, vs);
                        int w = 1;
                        while (a + w < na && mask[(a + w) * nb + b] == m && tileU(a + w, us) == tu) {
                            w++;
                        }
                        int h = 1;
                        grow:
                        while (b + h < nb && tileV(b + h, vs) == tv) {
                            for (int k = 0; k < w; k++) {
                                if (mask[(a + k) * nb + b + h] != m) {
                                    break grow;
                                }
                            }
                            h++;
                        }
                        for (int k = 0; k < w; k++) {
                            for (int j = 0; j < h; j++) {
                                mask[(a + k) * nb + b + j] = 0;
                            }
                        }
                        out.add(quad(VoxMat.of(m - 1), d, sg, ua, us, va, vs, i + (sg > 0 ? 1 : 0), a, a + w, b, b + h, ox, oy, oz));
                    }
                }
            }
        }
        float[] quads = new float[out.size() * STRIDE];
        for (int i = 0; i < out.size(); i++) {
            System.arraycopy(out.get(i), 0, quads, i * STRIDE, STRIDE);
        }
        return new VoxShape(quads, out.size(), sx, sy, sz);
    }

    /** Which tile across a cell's texture falls in: its texture coordinate is the cell's own along the face's u. */
    private static int tileU(int a, int us) {
        return Math.floorDiv(us > 0 ? a : -(a + 1), 16);
    }

    private static int tileV(int b, int vs) {
        return Math.floorDiv(vs > 0 ? -(b + 1) : b, 16);
    }

    private static float[] quad(VoxMat m, int d, int sg, int ua, int us, int va, int vs, int plane, int a0, int a1, int b0, int b1,
                                float ox, float oy, float oz) {
        float[] q = new float[STRIDE];
        // Along the face's own axes: s right, t up
        float s0 = us > 0 ? a0 : -a1, s1 = us > 0 ? a1 : -a0;
        float t0 = vs > 0 ? b0 : -b1, t1 = vs > 0 ? b1 : -b0;
        float[][] st = {{s0, t0}, {s1, t0}, {s1, t1}, {s0, t1}};
        int tileS = Math.floorDiv((int) Math.floor(s0 + .001f), 16);
        int tileT = Math.floorDiv((int) Math.floor(-t1 + .001f), 16);
        float[] origin = {ox, oy, oz};
        for (int k = 0; k < 4; k++) {
            float[] p = new float[3];
            p[d] = plane;
            p[ua] = us * st[k][0];
            p[va] = vs * st[k][1];
            for (int j = 0; j < 3; j++) {
                q[k * 5 + j] = p[j] - origin[j];
            }
            float tu = st[k][0] - 16 * tileS;
            float tv = -st[k][1] - 16 * tileT;
            q[k * 5 + 3] = m.u0() + VoxMat.DU * tu / 16;
            q[k * 5 + 4] = m.v0() + VoxMat.DV * tv / 16;
        }
        q[20] = d == 0 ? sg : 0;
        q[21] = d == 1 ? sg : 0;
        q[22] = d == 2 ? sg : 0;
        q[23] = m.glows ? 1 : 0;
        return q;
    }
}
