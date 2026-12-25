package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.util.Mth;

/**
 * A little sculpture of cubes, a colour each, as pixel art in three dimensions: only the faces that show are kept, their corners darkened where cubes meet
 * (as the game shades its blocks). Carved once, then drawn as often as wanted, on a white texture. x goes from left to right and z to the front, both round
 * the middle; y goes up from its foot.
 */
public final class Sculpt {
    /** The colour of the cube at (x, y, z), or 0 for none. */
    public interface Shape {
        int at(int x, int y, int z);
    }

    private static final int[][] DIRS = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

    /** Three numbers a corner, four corners a face. */
    private final float[] at;
    private final int[] colors;
    private final byte[] sides;
    /** Whether a face shines by itself (a colour whose alpha was not full). */
    private final boolean[] lit;

    private Sculpt(float[] at, int[] colors, byte[] sides, boolean[] lit) {
        this.at = at;
        this.colors = colors;
        this.sides = sides;
        this.lit = lit;
    }

    /** Carves {@code shape}, {@code w} x {@code h} x {@code d} cubes, each a cube of 1; a colour with an alpha of FE shines by itself. */
    public static Sculpt of(int w, int h, int d, Shape shape) {
        int[] cells = new int[(w + 2) * (h + 2) * (d + 2)];
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                for (int z = 0; z < d; z++) {
                    cells[((x + 1) * (h + 2) + y + 1) * (d + 2) + z + 1] = shape.at(x, y, z);
                }
            }
        }
        FloatArrayList at = new FloatArrayList();
        IntArrayList colors = new IntArrayList();
        IntArrayList sides = new IntArrayList();
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                for (int z = 0; z < d; z++) {
                    int color = cell(cells, h, d, x, y, z);
                    if (color == 0) {
                        continue;
                    }
                    boolean shines = color >>> 24 == 0xFE;
                    for (int s = 0; s < 6; s++) {
                        int[] n = DIRS[s];
                        if (cell(cells, h, d, x + n[0], y + n[1], z + n[2]) != 0) {
                            continue;
                        }
                        // Its two other ways, for its corners
                        int[] a = DIRS[(s / 2 * 2 + 2) % 6], b = DIRS[(s / 2 * 2 + 4) % 6];
                        for (int k = 0; k < 4; k++) {
                            int i = (k == 1 || k == 2 ? 1 : -1) * (s % 2 == 0 ? 1 : -1), j = k >= 2 ? 1 : -1;
                            at.add(x + .5f - w / 2f + .5f * (n[0] + a[0] * i + b[0] * j));
                            at.add(y + .5f + .5f * (n[1] + a[1] * i + b[1] * j));
                            at.add(z + .5f - d / 2f + .5f * (n[2] + a[2] * i + b[2] * j));
                            int near = 0, ox = x + n[0], oy = y + n[1], oz = z + n[2];
                            if (cell(cells, h, d, ox + a[0] * i, oy + a[1] * i, oz + a[2] * i) != 0) {
                                near++;
                            }
                            if (cell(cells, h, d, ox + b[0] * j, oy + b[1] * j, oz + b[2] * j) != 0) {
                                near++;
                            }
                            if (near < 2 && cell(cells, h, d, ox + a[0] * i + b[0] * j, oy + a[1] * i + b[1] * j, oz + a[2] * i + b[2] * j) != 0) {
                                near++;
                            }
                            colors.add(shines ? color | 0xFF000000 : Blocky.shade(color | 0xFF000000, near == 0 ? 1 : near == 1 ? .82f : .66f));
                        }
                        sides.add(shines ? s + 8 : s);
                    }
                }
            }
        }
        byte[] way = new byte[sides.size()];
        boolean[] lit = new boolean[sides.size()];
        for (int i = 0; i < way.length; i++) {
            way[i] = (byte) (sides.getInt(i) & 7);
            lit[i] = sides.getInt(i) >= 8;
        }
        return new Sculpt(at.toFloatArray(), colors.toIntArray(), way, lit);
    }

    private static int cell(int[] cells, int h, int d, int x, int y, int z) {
        int i = ((x + 1) * (h + 2) + y + 1) * (d + 2) + z + 1;
        return i < 0 || i >= cells.length ? 0 : cells[i];
    }

    /** Draws it with cubes {@code scale} across, tinted; what shines is as bright as can be. */
    public void draw(VertexConsumer c, PoseStack.Pose p, float scale, int light, int tint) {
        float tr = (tint >> 16 & 255) / 255f, tg = (tint >> 8 & 255) / 255f, tb = (tint & 255) / 255f;
        for (int f = 0; f < sides.length; f++) {
            int[] n = DIRS[sides[f]];
            int bright = lit[f] ? 0xF000F0 : light;
            for (int k = 0; k < 4; k++) {
                int i = f * 4 + k, q = colors[i];
                int argb = tint == -1 || lit[f] ? q : 0xFF000000 | (int) Mth.clamp((q >> 16 & 255) * tr, 0, 255) << 16 | (int) Mth.clamp((q >> 8 & 255) * tg, 0, 255) << 8
                        | (int) Mth.clamp((q & 255) * tb, 0, 255);
                RenderHelper.vertex(c, p, at[i * 3] * scale, at[i * 3 + 1] * scale, at[i * 3 + 2] * scale, k == 1 || k == 2 ? 1 : 0, k >= 2 ? 1 : 0, argb, bright, n[0], n[1], n[2]);
            }
        }
    }

    /**
     * Draws it covered with a repeating texture, sixteen pixels to the block, its cubes {@code sx} x {@code sy} x {@code sz}: a lump of amber, of ice. Its colours
     * (white when it was carved so) and {@code argb} tint it, see-through as {@code argb} is.
     */
    public void clad(VertexConsumer c, PoseStack.Pose p, float sx, float sy, float sz, int light, int argb) {
        int a = argb & 0xFF000000;
        float tr = (argb >> 16 & 255) / 255f, tg = (argb >> 8 & 255) / 255f, tb = (argb & 255) / 255f;
        for (int f = 0; f < sides.length; f++) {
            int[] n = DIRS[sides[f]];
            for (int k = 0; k < 4; k++) {
                int i = f * 4 + k, q = colors[i];
                float x = at[i * 3] * sx, y = at[i * 3 + 1] * sy, z = at[i * 3 + 2] * sz;
                RenderHelper.vertex(c, p, x, y, z, n[0] != 0 ? z : x, n[1] != 0 ? z : -y, a | (int) ((q >> 16 & 255) * tr) << 16 | (int) ((q >> 8 & 255) * tg) << 8 | (int) ((q & 255) * tb),
                        light, n[0], n[1], n[2]);
            }
        }
    }

    public int faces() {
        return sides.length;
    }
}
