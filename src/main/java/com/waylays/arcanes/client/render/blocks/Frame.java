package com.waylays.arcanes.client.render.blocks;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * What the boss spells draw their blocks with, for one entity's drawing: where (its pose), into what (the game's
 * buffers for blocks drawn outside the world: the opaque ones and the see-through ones, both kept by the game for the
 * whole frame, so switching between them costs nothing), in what light. Blocks are written corner by corner straight
 * into the buffers, through the pose's matrix read once, and nothing is made while drawing: one frame per renderer,
 * reused, on the thread that draws.
 */
public final class Frame {
    /** The dimmest a block of a spell gets (block light), so a spell cast at night still reads. */
    private static final int MIN_BLOCK_LIGHT = 9;
    private static final int OVERLAY = OverlayTexture.NO_OVERLAY;

    public PoseStack poses;
    public MultiBufferSource buffers;
    /** The light blocks are drawn in (the world's where the entity is, never quite dark). */
    public int light;
    private VertexConsumer solid;
    private VertexConsumer glass;
    /** When not 0: the colour the tinted faces take instead of their own (the grass of the biome a block was taken from). */
    public int biome;

    // The pose's matrices (rows and columns), read by load()
    private float p00, p01, p02, p03, p10, p11, p12, p13, p20, p21, p22, p23;
    private float q00, q01, q02, q10, q11, q12, q20, q21, q22;
    // The transform blocks are drawn through: the pose's, or the pose's times a block's own turn and size
    private float m00, m01, m02, m03, m10, m11, m12, m13, m20, m21, m22, m23;
    private float n00, n01, n02, n10, n11, n12, n20, n21, n22;

    /** Starts an entity's drawing. */
    public Frame begin(PoseStack poses, MultiBufferSource buffers, int packedLight) {
        this.poses = poses;
        this.buffers = buffers;
        this.light = LightTexture.pack(Math.max(LightTexture.block(packedLight), MIN_BLOCK_LIGHT), LightTexture.sky(packedLight));
        this.solid = null;
        this.glass = null;
        this.biome = 0;
        load();
        return this;
    }

    VertexConsumer solid() {
        if (solid == null) {
            solid = buffers.getBuffer(Sheets.cutoutBlockSheet());
        }
        return solid;
    }

    VertexConsumer glass() {
        if (glass == null) {
            glass = buffers.getBuffer(Sheets.translucentCullBlockSheet());
        }
        return glass;
    }

    /** Reads the pose as it is now (after a push, a translate, a turn): the blocks drawn next are drawn through it. */
    public Frame load() {
        PoseStack.Pose pose = poses.last();
        Matrix4f m = pose.pose();
        p00 = m.m00();
        p01 = m.m10();
        p02 = m.m20();
        p03 = m.m30();
        p10 = m.m01();
        p11 = m.m11();
        p12 = m.m21();
        p13 = m.m31();
        p20 = m.m02();
        p21 = m.m12();
        p22 = m.m22();
        p23 = m.m32();
        Matrix3f n = pose.normal();
        q00 = n.m00();
        q01 = n.m10();
        q02 = n.m20();
        q10 = n.m01();
        q11 = n.m11();
        q12 = n.m21();
        q20 = n.m02();
        q21 = n.m12();
        q22 = n.m22();
        plain();
        return this;
    }

    /** Pushes the pose (the blocks drawn next go where it is moved and turned). */
    public Frame push() {
        poses.pushPose();
        return this;
    }

    /** Pops the pose back. */
    public Frame pop() {
        poses.popPose();
        return load();
    }

    public Frame move(float x, float y, float z) {
        poses.translate(x, y, z);
        return load();
    }

    public Frame turn(Quaternionf turn) {
        poses.mulPose(turn);
        return load();
    }

    public Frame scale(float s) {
        poses.scale(s, s, s);
        return load();
    }

    /** Back to drawing through the pose alone. */
    void plain() {
        m00 = p00;
        m01 = p01;
        m02 = p02;
        m03 = p03;
        m10 = p10;
        m11 = p11;
        m12 = p12;
        m13 = p13;
        m20 = p20;
        m21 = p21;
        m22 = p22;
        m23 = p23;
        n00 = q00;
        n01 = q01;
        n02 = q02;
        n10 = q10;
        n11 = q11;
        n12 = q12;
        n20 = q20;
        n21 = q21;
        n22 = q22;
    }

    /**
     * Draws through the pose times a turn of its own: what is drawn next is turned by {@code turn} (none if null) and
     * sized {@code size} about the pose's origin, then moved to ({@code x}, {@code y}, {@code z}).
     */
    void local(float x, float y, float z, Quaternionf turn, float size) {
        float r00 = 1, r01 = 0, r02 = 0, r10 = 0, r11 = 1, r12 = 0, r20 = 0, r21 = 0, r22 = 1;
        if (turn != null) {
            float qx = turn.x, qy = turn.y, qz = turn.z, qw = turn.w;
            r00 = 1 - 2 * (qy * qy + qz * qz);
            r01 = 2 * (qx * qy - qz * qw);
            r02 = 2 * (qx * qz + qy * qw);
            r10 = 2 * (qx * qy + qz * qw);
            r11 = 1 - 2 * (qx * qx + qz * qz);
            r12 = 2 * (qy * qz - qx * qw);
            r20 = 2 * (qx * qz - qy * qw);
            r21 = 2 * (qy * qz + qx * qw);
            r22 = 1 - 2 * (qx * qx + qy * qy);
        }
        m00 = (p00 * r00 + p01 * r10 + p02 * r20) * size;
        m01 = (p00 * r01 + p01 * r11 + p02 * r21) * size;
        m02 = (p00 * r02 + p01 * r12 + p02 * r22) * size;
        m10 = (p10 * r00 + p11 * r10 + p12 * r20) * size;
        m11 = (p10 * r01 + p11 * r11 + p12 * r21) * size;
        m12 = (p10 * r02 + p11 * r12 + p12 * r22) * size;
        m20 = (p20 * r00 + p21 * r10 + p22 * r20) * size;
        m21 = (p20 * r01 + p21 * r11 + p22 * r21) * size;
        m22 = (p20 * r02 + p21 * r12 + p22 * r22) * size;
        m03 = p00 * x + p01 * y + p02 * z + p03;
        m13 = p10 * x + p11 * y + p12 * z + p13;
        m23 = p20 * x + p21 * y + p22 * z + p23;
        n00 = q00 * r00 + q01 * r10 + q02 * r20;
        n01 = q00 * r01 + q01 * r11 + q02 * r21;
        n02 = q00 * r02 + q01 * r12 + q02 * r22;
        n10 = q10 * r00 + q11 * r10 + q12 * r20;
        n11 = q10 * r01 + q11 * r11 + q12 * r21;
        n12 = q10 * r02 + q11 * r12 + q12 * r22;
        n20 = q20 * r00 + q21 * r10 + q22 * r20;
        n21 = q20 * r01 + q21 * r11 + q22 * r21;
        n22 = q20 * r02 + q21 * r12 + q22 * r22;
    }

    // ---------------------------------------------------------------- single blocks

    /** {@code state} as a block of side {@code size}, its lowest corner at ({@code x}, {@code y}, {@code z}). */
    public void block(BlockState state, float x, float y, float z, float size) {
        block(BlockQuads.of(state), x, y, z, size, false, 1);
    }

    /** The same, lit as if it glowed ({@code glow}), seen through ({@code alpha} under 1). */
    public void block(BlockState state, float x, float y, float z, float size, boolean glow, float alpha) {
        block(BlockQuads.of(state), x, y, z, size, glow, alpha);
    }

    public void block(BlockQuads q, float x, float y, float z, float size, boolean glow, float alpha) {
        quads(q, BlockQuads.ALL, x, y, z, size, white(alpha), lightOf(q, glow));
    }

    /** A block centred on ({@code x}, {@code y}, {@code z}), turned by {@code turn} (none if null), of side {@code size}. */
    public void turned(BlockState state, float x, float y, float z, float size, Quaternionf turn, boolean glow, float alpha) {
        turned(BlockQuads.of(state), x, y, z, size, turn, glow, alpha);
    }

    public void turned(BlockQuads q, float x, float y, float z, float size, Quaternionf turn, boolean glow, float alpha) {
        local(x, y, z, turn, size);
        quads(q, BlockQuads.ALL, -.5f, -.5f, -.5f, 1, white(alpha), lightOf(q, glow));
        plain();
    }

    /**
     * A piece of a full block, as a slab is: its corner at ({@code x}, {@code y}, {@code z}), {@code w} wide (x),
     * {@code h} high, {@code d} deep (z), each at most 1, its faces cut down rather than squeezed (the texture keeps its
     * size). {@code faces}: which faces ({@link BlockQuads#ALL}, or bits of {@link net.minecraft.core.Direction#ordinal()}).
     */
    public void slab(BlockState state, float x, float y, float z, float w, float h, float d, int faces, boolean glow, float alpha) {
        slab(BlockQuads.of(state), x, y, z, w, h, d, faces, glow, alpha);
    }

    public void slab(BlockQuads q, float x, float y, float z, float w, float h, float d, int faces, boolean glow, float alpha) {
        cut(q, faces, x, y, z, w, h, d, white(alpha), lightOf(q, glow));
    }

    /** Only the top face of a block, as a tile of {@code w} by {@code d} (each at most 1) lying at height {@code y}. */
    public void tile(BlockQuads q, float x, float y, float z, float w, float d, boolean glow, float alpha) {
        cut(q, 1 << 1, x, y - 1, z, w, 1, d, white(alpha), lightOf(q, glow));
    }

    public void tile(BlockState state, float x, float y, float z, float w, float d, boolean glow, float alpha) {
        tile(BlockQuads.of(state), x, y, z, w, d, glow, alpha);
    }

    /**
     * A bar of blocks from one point to another: blocks of side about {@code size} set end to end along it, each turned
     * to lie along it (a beam, a chain, a hand of a clock).
     */
    public void bar(BlockState state, float x0, float y0, float z0, float x1, float y1, float z1, float size, boolean glow, float alpha) {
        bar(state, x0, y0, z0, x1, y1, z1, size, -1, glow, alpha);
    }

    /** The same, its blocks set {@code size} apart but each only {@code thick} across (a bar thinning into a dotted line); below 0: as long as they are apart. */
    public void bar(BlockState state, float x0, float y0, float z0, float x1, float y1, float z1, float size, float thick, boolean glow, float alpha) {
        float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.0E-4f || size <= 0 || thick == 0) {
            return;
        }
        BAR.rotationTo(0, 1, 0, dx / len, dy / len, dz / len);
        int n = Math.max(1, Math.round(len / size));
        float step = len / n;
        BlockQuads q = BlockQuads.of(state);
        for (int i = 0; i < n; i++) {
            float t = (i + .5f) / n;
            turned(q, x0 + dx * t, y0 + dy * t, z0 + dz * t, thick < 0 ? step : thick, BAR, glow, alpha);
        }
    }

    private static final Quaternionf BAR = new Quaternionf();

    /** A turned piece of a full block (a slab, a plank) centred on ({@code x}, {@code y}, {@code z}), {@code w} by {@code h} by {@code d} before the turn. */
    public void turnedSlab(BlockQuads q, float x, float y, float z, float w, float h, float d, Quaternionf turn, boolean glow, float alpha) {
        local(x, y, z, turn, 1);
        cut(q, BlockQuads.ALL, -w * .5f, -h * .5f, -d * .5f, w, h, d, white(alpha), lightOf(q, glow));
        plain();
    }

    int lightOf(BlockQuads q, boolean glow) {
        return glow || q.glows ? LightTexture.FULL_BRIGHT : light;
    }

    static int white(float alpha) {
        return alpha >= 1 ? 0xFFFFFFFF : (Math.max(0, Math.min(255, (int) (alpha * 255))) << 24) | 0xFFFFFF;
    }

    // ---------------------------------------------------------------- the writing itself

    /** The quads of {@code q} whose side is in {@code faces}, the block's corner at ({@code x}, {@code y}, {@code z}), sized {@code s}. */
    void quads(BlockQuads q, int faces, float x, float y, float z, float s, int argb, int light) {
        VertexConsumer c = q.translucent || (argb >>> 24) < 255 ? glass() : solid();
        float[] pos = q.pos;
        float[] uv = q.uv;
        float[] nrm = q.normal;
        for (int i = 0; i < q.count; i++) {
            if ((faces & (1 << q.side[i])) == 0) {
                continue;
            }
            int color = mul(biome != 0 && q.tinted[i] ? biome : q.tint[i], argb);
            float nx = nrm[i * 3], ny = nrm[i * 3 + 1], nz = nrm[i * 3 + 2];
            float tx = n00 * nx + n01 * ny + n02 * nz;
            float ty = n10 * nx + n11 * ny + n12 * nz;
            float tz = n20 * nx + n21 * ny + n22 * nz;
            float len = (float) Math.sqrt(tx * tx + ty * ty + tz * tz);
            if (len > 1.0E-6f) {
                tx /= len;
                ty /= len;
                tz /= len;
            }
            int p = i * 12;
            int t = i * 8;
            for (int v = 0; v < 4; v++) {
                float px = x + pos[p + v * 3] * s;
                float py = y + pos[p + v * 3 + 1] * s;
                float pz = z + pos[p + v * 3 + 2] * s;
                c.addVertex(m00 * px + m01 * py + m02 * pz + m03, m10 * px + m11 * py + m12 * pz + m13, m20 * px + m21 * py + m22 * pz + m23)
                        .setColor(color).setUv(uv[t + v * 2], uv[t + v * 2 + 1]).setOverlay(OVERLAY).setLight(light).setNormal(tx, ty, tz);
            }
        }
    }

    /**
     * As {@link #quads} for a full block cut down to {@code w} by {@code h} by {@code d} from its lowest corner: each
     * corner moved in and its texture coordinates taken where it now lies on its face, so the texture is cut, not
     * squeezed.
     */
    void cut(BlockQuads q, int faces, float x, float y, float z, float w, float h, float d, int argb, int light) {
        VertexConsumer c = q.translucent || (argb >>> 24) < 255 ? glass() : solid();
        float[] pos = q.pos;
        float[] uv = q.uv;
        float[] nrm = q.normal;
        for (int i = 0; i < q.count; i++) {
            if ((faces & (1 << q.side[i])) == 0) {
                continue;
            }
            int color = mul(biome != 0 && q.tinted[i] ? biome : q.tint[i], argb);
            float nx = nrm[i * 3], ny = nrm[i * 3 + 1], nz = nrm[i * 3 + 2];
            float tx = n00 * nx + n01 * ny + n02 * nz;
            float ty = n10 * nx + n11 * ny + n12 * nz;
            float tz = n20 * nx + n21 * ny + n22 * nz;
            float len = (float) Math.sqrt(tx * tx + ty * ty + tz * tz);
            if (len > 1.0E-6f) {
                tx /= len;
                ty /= len;
                tz /= len;
            }
            int p = i * 12;
            int t = i * 8;
            // The face's first corner and its two edges from it
            float ox = pos[p], oy = pos[p + 1], oz = pos[p + 2];
            float ax = pos[p + 3] - ox, ay = pos[p + 4] - oy, az = pos[p + 5] - oz;
            float bx = pos[p + 9] - ox, by = pos[p + 10] - oy, bz = pos[p + 11] - oz;
            float ia = q.edge[i * 2], ib = q.edge[i * 2 + 1];
            float u0 = uv[t], v0 = uv[t + 1];
            float ua = uv[t + 2] - u0, va = uv[t + 3] - v0;
            float ub = uv[t + 6] - u0, vb = uv[t + 7] - v0;
            for (int v = 0; v < 4; v++) {
                float lx = pos[p + v * 3] * w, ly = pos[p + v * 3 + 1] * h, lz = pos[p + v * 3 + 2] * d;
                float rx = lx - ox, ry = ly - oy, rz = lz - oz;
                float fa = (rx * ax + ry * ay + rz * az) * ia;
                float fb = (rx * bx + ry * by + rz * bz) * ib;
                float px = x + lx, py = y + ly, pz = z + lz;
                c.addVertex(m00 * px + m01 * py + m02 * pz + m03, m10 * px + m11 * py + m12 * pz + m13, m20 * px + m21 * py + m22 * pz + m23)
                        .setColor(color).setUv(u0 + fa * ua + fb * ub, v0 + fa * va + fb * vb).setOverlay(OVERLAY).setLight(light).setNormal(tx, ty, tz);
            }
        }
    }

    static int mul(int a, int b) {
        if (a == 0xFFFFFFFF) {
            return b;
        }
        if (b == 0xFFFFFFFF) {
            return a;
        }
        int al = ((a >>> 24) * (b >>> 24)) / 255;
        int r = (((a >> 16) & 0xFF) * ((b >> 16) & 0xFF)) / 255;
        int g = (((a >> 8) & 0xFF) * ((b >> 8) & 0xFF)) / 255;
        int bl = ((a & 0xFF) * (b & 0xFF)) / 255;
        return al << 24 | r << 16 | g << 8 | bl;
    }
}
