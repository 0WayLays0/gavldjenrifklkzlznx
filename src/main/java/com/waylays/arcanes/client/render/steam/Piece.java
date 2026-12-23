package com.waylays.arcanes.client.render.steam;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.boss.Baked;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Vector3f;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/** A part of a machine that never changes shape, in as many metals as it needs: made once, drawn where its pose is. */
public final class Piece {
    private static final int FULL = 0xF000F0;
    private final Map<net.minecraft.resources.ResourceLocation, Baked> parts = new LinkedHashMap<>();
    /** Where it is being made: moved and turned as a pose is, while making it. */
    public final PoseStack ps = new PoseStack();

    public static Piece of(Consumer<Piece> maker) {
        Piece p = new Piece();
        maker.accept(p);
        return p;
    }

    private VertexConsumer in(Metal m) {
        return parts.computeIfAbsent(m.texture(), t -> new Baked());
    }

    public Piece turned(Metal m, int segs, float tiles, float... prof) {
        Works.turned(in(m), ps.last(), prof, segs, 1, 1, tiles, m.tint(), FULL);
        return this;
    }

    /** Turned, then flattened across. */
    public Piece oval(Metal m, int segs, float sx, float sz, float tiles, float... prof) {
        Works.turned(in(m), ps.last(), prof, segs, sx, sz, tiles, m.tint(), FULL);
        return this;
    }

    /** A curved plate: from angle {@code a0} to {@code a1} of a turned piece, its texture whole across it. */
    public Piece curved(Metal m, int segs, float a0, float a1, float tiles, float... prof) {
        Works.turned(in(m), ps.last(), prof, segs, 1, 1, tiles, 0, 1, a0, a1, m.tint(), FULL);
        return this;
    }

    public Piece bead(Metal m, float r, float y, float w) {
        return turned(m, 24, 3, Works.bead(r, y, w));
    }

    public Piece ball(Metal m, float x, float y, float z, float r) {
        Works.ball(in(m), ps.last(), new Vector3f(x, y, z), r, 14, m.tint(), FULL);
        return this;
    }

    public Piece wheel(Metal m, float r, float depth, int teeth, float half, float inner, float hub, int spokes) {
        Works.wheel(in(m), ps.last(), r, depth, teeth, half, inner, hub, spokes, m.tint(), FULL);
        return this;
    }

    public Piece rod(Metal m, float ax, float ay, float az, float bx, float by, float bz, float ra, float rb) {
        Works.rod(in(m), ps.last(), new Vector3f(ax, ay, az), new Vector3f(bx, by, bz), ra, rb, 10, m.tint(), FULL);
        return this;
    }

    public Piece pipe(Metal m, float flat, Vector3f side, float[] r, Vector3f... pts) {
        Works.pipe(in(m), ps.last(), pts, r, 10, flat, side, m.tint(), FULL);
        return this;
    }

    /** A pipe of only {@code sides} sides, for what is drawn by the hundred. */
    public Piece wire(Metal m, int sides, float flat, Vector3f side, float[] r, Vector3f... pts) {
        Works.pipe(in(m), ps.last(), pts, r, sides, flat, side, m.tint(), FULL);
        return this;
    }

    public Piece blade(Metal m, float y0, float y1, float[] back, float[] ridge, float[] edge, float thick) {
        Works.blade(in(m), ps.last(), y0, y1, back, ridge, edge, thick, m.tint(), FULL);
        return this;
    }

    public Piece box(Metal m, float x, float y, float z, float hx, float hy, float hz) {
        BossMesh.box(in(m), ps.last(), new Vector3f(x, y, z), new Vector3f(hx, 0, 0), new Vector3f(0, hy, 0), new Vector3f(0, 0, hz), m.tint(), FULL);
        return this;
    }

    /** Armour, in pixels: a sleeve of flat facets, closed, see {@link Works#facet}. */
    public Piece sleeve(Metal m, float[] section, float... rows) {
        Works.facet(in(m), ps.last(), section, true, 0, rows, m.tint(), FULL);
        return this;
    }

    /** Armour, in pixels: a plate bent round a limb, see {@link Works#facet}. */
    public Piece lame(Metal m, float[] section, float thick, float... rows) {
        Works.facet(in(m), ps.last(), section, false, thick, rows, m.tint(), FULL);
        return this;
    }

    /** Armour, in pixels: a plate cut to an outline in space, facing {@code (ox, oy, oz)}, see {@link Works#shard}. */
    public Piece shard(Metal m, float thick, float bevel, float peak, float ox, float oy, float oz, float... pts) {
        Works.shard(in(m), ps.last(), thick, bevel, peak, ox, oy, oz, pts, m.tint(), FULL);
        return this;
    }

    /** A round stone in a setting, facing out along Y of the pose (upwards on the arm: -Y). */
    public Piece stone(float r) {
        turned(Metal.CHASED, 20, 2, r * 1.75f, r * .10f, r * 1.7f, -r * .22f, r * 1.32f, -r * .46f, r * 1.05f, -r * .40f, r * .95f, 0);
        turned(Metal.GEM, 18, 1, Works.ball(r, 0, -1, 0));
        return this;
    }

    public void draw(PoseStack ps, MultiBufferSource buffer, int light) {
        draw(ps, buffer, 0xFFFFFFFF, light);
    }

    public void draw(PoseStack ps, MultiBufferSource buffer, int tint, int light) {
        parts.forEach((texture, baked) -> baked.draw(SteamLook.of(buffer, texture), ps.last(), 1, tint, light));
    }
}
