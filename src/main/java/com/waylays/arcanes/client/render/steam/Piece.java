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
    /** What of it is built in blocks: what does not glow, what does a little, what does from within (see {@link Skin#glow}). */
    private final Baked[] blocks = new Baked[3];
    /** How many pixels there are to a unit on what is built in blocks. */
    private float px = 2;
    /** Where it is being made: moved and turned as a pose is, while making it. */
    public final PoseStack ps = new PoseStack();

    public static Piece of(Consumer<Piece> maker) {
        Piece p = new Piece();
        maker.accept(p);
        return p;
    }

    /** For something built in blocks, {@code px} pixels to each of its units. */
    static Piece built(float px, Consumer<Piece> maker) {
        Piece p = new Piece();
        p.px = px;
        maker.accept(p);
        return p;
    }

    /** A block, its edges straight, from one corner to the other. */
    Piece cube(Skin s, float x0, float y0, float z0, float x1, float y1, float z1) {
        int g = s.glow();
        if (blocks[g] == null) {
            blocks[g] = new Baked();
        }
        s.block(blocks[g], ps.last(), px, x0, y0, z0, x1, y1, z1);
        return this;
    }

    /** A block {@code 2 r} square about the axis Y, from {@code y0} to {@code y1}. */
    Piece slab(Skin s, float r, float y0, float y1) {
        return cube(s, -r, y0, -r, r, y1, r);
    }

    /** A block that leans: from (ax, ay) to (bx, by) in the plane of X and Y, {@code thick} across it there, {@code wide} along Z. */
    Piece bar(Skin s, float ax, float ay, float bx, float by, float thick, float wide) {
        float dx = bx - ax, dy = by - ay;
        ps.pushPose();
        ps.translate(ax, ay, 0);
        ps.mulPose(com.mojang.math.Axis.ZP.rotation((float) -Math.atan2(dx, dy)));
        cube(s, -thick / 2, 0, -wide / 2, thick / 2, (float) Math.sqrt(dx * dx + dy * dy), wide / 2);
        ps.popPose();
        return this;
    }

    /** A toothed wheel as blocks make one: a square hub, two bars across it, two more between them; about the axis Z. */
    Piece blockWheel(Skin face, Skin teeth, float r, float half) {
        cube(face, -r * .68f, -r * .68f, -half, r * .68f, r * .68f, half);
        for (int i = 0; i < 2; i++) {
            ps.pushPose();
            ps.mulPose(com.mojang.math.Axis.ZP.rotation(i * (float) Math.PI / 4));
            cube(teeth, -r, -r * .2f, -half * .8f, r, r * .2f, half * .8f);
            cube(teeth, -r * .2f, -r, -half * .8f, r * .2f, r, half * .8f);
            ps.popPose();
        }
        return this;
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

    /** What is built in blocks, in that colour, by its own light. */
    void drawIn(PoseStack ps, MultiBufferSource buffer, int color) {
        for (Baked b : blocks) {
            if (b != null) {
                b.draw(SteamLook.bright(buffer, Skin.SHEET), ps.last(), 1, color, FULL);
            }
        }
    }

    /** {@code light}, as if a lamp of that strength (0 to 15) were at it. */
    private static int lit(int light, float lamp) {
        return light & 0xFFFF0000 | Math.max(light & 0xFFFF, Math.min(240, Math.round(lamp * 16)));
    }

    public void draw(PoseStack ps, MultiBufferSource buffer, int light) {
        draw(ps, buffer, 0xFFFFFFFF, light);
    }

    public void draw(PoseStack ps, MultiBufferSource buffer, int tint, int light) {
        parts.forEach((texture, baked) -> baked.draw(SteamLook.of(buffer, texture), ps.last(), 1, tint, light));
        float glow = 1 - (tint >>> 24) / 255f;
        for (int g = 0; g < 3; g++) {
            if (blocks[g] != null) {
                blocks[g].draw(SteamLook.pixels(buffer, Skin.SHEET), ps.last(), 1, 0xFFFFFFFF, lit(light, g == 0 ? 0 : g == 1 ? glow * 11 : 9 + glow * 6));
            }
        }
    }
}
