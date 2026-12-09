package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.blocks.Anim;
import com.waylays.arcanes.client.render.blocks.BlockQuads;
import com.waylays.arcanes.client.render.blocks.Frame;
import com.waylays.arcanes.entity.boss.BossTelegraph;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaternionf;

/**
 * A Boss Magic warning painted on the ground: the danger zone in its colour, laid over the terrain so it reads on
 * slopes and steps; a second, brighter layer filling it until the attack lands (the countdown); a circle of runes
 * turning in it, faster and faster as the attack nears (or chevrons racing along a line or a cone); a bright edge
 * pulsing; and, for an attack from the sky, a great circle of runes turning over the zone. When the attack lands the
 * zone flashes and fades, and the ground under it heaves: its own blocks leap up in a wave racing out from where the
 * blow struck, a few torn loose and thrown (for a fire attack, flames leap up behind the wave).
 *
 * <p>Nothing that has not changed is worked out again each frame: the zone's mesh is built once and kept with the
 * warning, its corners standing on a record of the ground under it; that record is read again a slice at a time (a
 * whole pass each second, for blocks get broken), never all at once; and runs of the mesh lying flat are drawn as one
 * quad.
 */
public class BossTelegraphRenderer extends EntityRenderer<BossTelegraph> {
    static final ResourceLocation ZONE = ArcanesOublies.id("textures/entity/boss/zone.png");
    static final ResourceLocation EDGE = ArcanesOublies.id("textures/entity/boss/edge.png");
    static final ResourceLocation CHEVRONS = ArcanesOublies.id("textures/entity/boss/chevrons.png");
    static final ResourceLocation SKY = ArcanesOublies.id("textures/entity/boss/sky_circle.png");
    static final ResourceLocation[] CIRCLES = {
            ArcanesOublies.id("textures/entity/boss/rune_circle_0.png"),
            ArcanesOublies.id("textures/entity/boss/rune_circle_1.png"),
            ArcanesOublies.id("textures/entity/boss/rune_circle_2.png"),
    };
    private static final int LIGHT = LightTexture.FULL_BRIGHT;
    private static final float EDGE_WIDTH = .28f;
    /** Ticks the painted zone takes to fade once its attack has landed (the ground's heave goes on a little longer). */
    private static final float FADE_TICKS = 12;
    /** How wide the ground's wave is, in blocks. */
    private static final float WAVE_BAND = 2.4f;
    private static final float GRAVITY = .075f;
    /** How long a fire attack's flames burn on each block of ground once its blow has raced over it. */
    private static final float FLAME_TICKS = 16;
    private static final BlockState FIRE = Blocks.FIRE.defaultBlockState();
    private final Frame frame = new Frame();
    private final Quaternionf turn = new Quaternionf();

    public BossTelegraphRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BossTelegraph t, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float since = t.sinceFired(partialTicks);
        if (since > BossTelegraph.LINGER_TICKS) {
            return;
        }
        float time = t.tickCount + partialTicks;
        boolean fired = since > 0;
        float fade = fired ? 1 - Mth.clamp(since / FADE_TICKS, 0, 1) : Mth.clamp(time / 5f, 0, 1);
        float p = t.progress(partialTicks);
        BossTelegraph.Style style = t.getStyle();
        Ground g = Ground.of(t);
        g.refresh(t);
        if (fade > 0) {
            PoseStack.Pose pose = poseStack.last();
            // The pulse quickens as the attack nears
            float pulse = .5f + .5f * Mth.sin(time * (.2f + p * p * 1.3f));
            // The whole danger zone, then the countdown: a brighter layer filling it
            VertexConsumer flat = buffer.getBuffer(SpellRenderTypes.veilInOrder(ZONE));
            float zoneAlpha = fired ? .7f * fade : (.16f + .12f * p + .07f * pulse) * fade;
            g.surface(flat, pose, 1, Uv.FILL, argb(style.zone, zoneAlpha), .03f, 0, 0);
            if (!fired) {
                g.surface(flat, pose, p, Uv.FILL, argb(style.zone, .3f * fade), .045f, 0, 0);
            }
            // Runes turning in the zone, or chevrons racing along a line or a cone
            float runeLight = fired ? fade : (.45f + .35f * p + .2f * pulse) * fade;
            int runeColor = additive(fired ? lighten(style.rune, .6f) : style.rune, runeLight);
            if (t.getShape() == BossTelegraph.Shape.LINE || t.getShape() == BossTelegraph.Shape.CONE) {
                g.surface(buffer.getBuffer(SpellRenderTypes.glow(CHEVRONS)), pose, 1, Uv.CHEVRONS, runeColor, .06f, 0, time * (.06f + .25f * p));
            } else {
                ResourceLocation circle = CIRCLES[Math.floorMod(t.getId(), CIRCLES.length)];
                g.surface(buffer.getBuffer(SpellRenderTypes.glow(circle)), pose, 1, Uv.RUNES, runeColor, .06f, time * (1.2f + 6f * p * p) * Mth.DEG_TO_RAD, 0);
            }
            // The edge
            float edgeLight = fired ? fade : (.6f + .4f * pulse) * fade;
            g.edges(buffer.getBuffer(SpellRenderTypes.glow(EDGE)), pose, additive(lighten(style.zone, .25f + .5f * p), edgeLight), .075f);
            if (t.getSkyHeight() > 0) {
                skyCircle(t, buffer, poseStack, time, p, fade, style, fired);
            }
        }
        // The ground heaving as the blow lands
        boolean heave = fired && !t.isQuiet() && style != BossTelegraph.Style.SAFE;
        if (heave || fired && t.hasFlames()) {
            Frame f = frame.begin(poseStack, buffer, packedLight);
            if (heave) {
                wave(t, f, g, since);
            }
            if (t.hasFlames()) {
                flames(f, g, since);
            }
        }
        super.render(t, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    /** A great circle of runes turning in the sky over the zone, where the attack comes from; seen from below, drawn on both faces. */
    private void skyCircle(BossTelegraph t, MultiBufferSource buffer, PoseStack poseStack, float time, float p, float fade, BossTelegraph.Style style, boolean fired) {
        boolean line = t.getShape() == BossTelegraph.Shape.LINE;
        float size = Math.max(3, line ? t.getSize2() * 1.5f : t.getSize()) * 1.15f;
        float light = (fired ? 1 : .55f + .45f * p) * fade;
        // Over the middle of the zone (a line's middle, not its start)
        float yaw = t.getYRot() * Mth.DEG_TO_RAD;
        float dx = line ? -Mth.sin(yaw) * t.getSize() * .5f : 0;
        float dz = line ? Mth.cos(yaw) * t.getSize() * .5f : 0;
        VertexConsumer c = buffer.getBuffer(SpellRenderTypes.glow(SKY));
        int outer = additive(style.rune, light);
        int inner = additive(style.zone, light * .8f);
        poseStack.pushPose();
        poseStack.translate(dx, t.getSkyHeight(), dz);
        poseStack.mulPose(turn.rotationY(time * (1.5f + 4 * p) * Mth.DEG_TO_RAD));
        RenderHelper.groundQuad(c, poseStack.last(), size, outer, LIGHT);
        poseStack.mulPose(turn.rotationX(Mth.PI));
        RenderHelper.groundQuad(c, poseStack.last(), size, outer, LIGHT);
        poseStack.popPose();
        poseStack.pushPose();
        poseStack.translate(dx, t.getSkyHeight() - .3f, dz);
        poseStack.mulPose(turn.rotationY(-time * (2.5f + 7 * p) * Mth.DEG_TO_RAD));
        RenderHelper.groundQuad(c, poseStack.last(), size * .55f, inner, LIGHT);
        poseStack.mulPose(turn.rotationX(Mth.PI));
        RenderHelper.groundQuad(c, poseStack.last(), size * .55f, inner, LIGHT);
        poseStack.popPose();
    }

    /** The ground's own blocks leaping up in a wave racing out from where the attack struck; a few torn loose and thrown. */
    private void wave(BossTelegraph t, Frame f, Ground g, float since) {
        float extent = Math.max(1, g.extent);
        float speed = Math.max(1.2f, extent / 10f);
        float front = since * speed;
        float lift = Mth.clamp(.35f + extent * .03f, .35f, 1f);
        if (front - WAVE_BAND < extent) {
            for (int i = 0; i < g.n; i++) {
                float k = (front - g.order[i] * extent) / WAVE_BAND;
                int col = g.cell[i];
                if (k <= 0 || k >= 1 || g.quads[col] == null) {
                    continue;
                }
                float hop = lift * Mth.sin(k * Mth.PI);
                if (hop < .03f) {
                    continue;
                }
                f.biome = g.tint[col];
                f.block(g.quads[col], g.cx[i], g.floor[col] + hop, g.cz[i], 1, false, 1);
            }
            f.biome = 0;
        }
        int pieces = Mth.clamp(g.n / 14, 3, 12);
        for (int k = 0; k < pieces && g.n > 0; k++) {
            int i = Math.min(g.n - 1, (int) (Anim.hash(t.getId() * 131 + k) * g.n));
            int col = g.cell[i];
            if (g.quads[col] == null) {
                continue;
            }
            float a = since - g.order[i] * extent / speed;
            if (a <= 0 || a > 26) {
                continue;
            }
            float h1 = Anim.hash(t.getId() * 71 + k * 13);
            float h2 = Anim.hash(t.getId() * 37 + k * 29);
            float rise = (.42f + .3f * h1) * a - GRAVITY * .5f * a * a;
            if (rise < -.4f) {
                continue;
            }
            float out = .06f + .09f * h2;
            float size = .5f + .2f * h2;
            turn.rotationXYZ(a * (.15f + .2f * h1), a * .2f, a * (.1f + .2f * h2));
            f.biome = g.tint[col];
            f.turned(g.quads[col], g.cx[i] + .5f + g.outX[i] * out * a, g.h[col] + .3f + rise, g.cz[i] + .5f + g.outZ[i] * out * a, size, turn, false, 1);
            f.biome = 0;
        }
    }

    /**
     * For a fire attack: flames leap up from the zone's ground just behind the racing wave, on most of its blocks, some
     * tall and some short, then die down.
     */
    private void flames(Frame f, Ground g, float since) {
        float extent = Math.max(1, g.extent);
        float speed = Math.max(1.2f, extent / 10f);
        BlockQuads fire = BlockQuads.of(FIRE);
        for (int i = 0; i < g.n; i++) {
            float a = since - g.order[i] * extent / speed;
            if (a <= 0 || a >= FLAME_TICKS) {
                continue;
            }
            int seed = g.bx[i] * 73856093 ^ g.bz[i] * 19349663;
            if (Anim.hash(seed) > .6f) {
                continue;
            }
            float h = (1 + 1.6f * Anim.hash(seed + 1)) * Anim.ramp(a, 0, 3) * (1 - Anim.ramp(a, FLAME_TICKS - 9, FLAME_TICKS));
            float x = g.cx[i] + .5f, y = g.h[g.cell[i]], z = g.cz[i] + .5f;
            for (int b = 0; b < h; b++) {
                float side = Math.min(1, h - b);
                if (side < .1f) {
                    break;
                }
                f.block(fire, x - side * .5f, y + b, z - side * .5f, side, true, 1);
            }
        }
    }

    @Override
    public boolean shouldRender(BossTelegraph entity, Frustum frustum, double x, double y, double z) {
        // Big flat zones: drawn as long as they are in range, even when their middle is off screen
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(BossTelegraph entity) {
        return ZONE;
    }

    // ---------------------------------------------------------------- colours

    static int argb(int rgb, float alpha) {
        return ((int) (Mth.clamp(alpha, 0, 1) * 255) << 24) | (rgb & 0xFFFFFF);
    }

    /** For additive textures: the brightness is in the colour itself. */
    static int additive(int rgb, float light) {
        light = Mth.clamp(light, 0, 1);
        int r = (int) (((rgb >> 16) & 0xFF) * light);
        int g = (int) (((rgb >> 8) & 0xFF) * light);
        int b = (int) ((rgb & 0xFF) * light);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    static int lighten(int rgb, float toWhite) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        r += (int) ((255 - r) * toWhite);
        g += (int) ((255 - g) * toWhite);
        b += (int) ((255 - b) * toWhite);
        return r << 16 | g << 8 | b;
    }

    // ---------------------------------------------------------------- the zone, laid on the ground

    private enum Uv { FILL, RUNES, CHEVRONS }

    /**
     * A warning's mesh and the ground under it, kept with the warning ({@link BossTelegraph#clientGround}). Coordinates
     * are relative to the warning. The zone is cut along two parameters: {@code a} (the radius, or the distance along a
     * line) in rows, {@code b} (the angle, or the distance across a line) in columns; every corner stands on the block
     * column under it.
     */
    static final class Ground {
        /** Block columns read again per frame drawn. */
        private static final int SLICE = 512;
        /** Ticks between two passes over the ground. */
        private static final int PASS_TICKS = 20;
        private final Level level;
        private final BossTelegraph.Shape shape;
        private final float size;
        private final float size2;
        private final float yaw;
        private final double ox;
        private final double oy;
        private final double oz;
        private final float fx;
        private final float fz;
        private final float heading;

        // ---- the ground: one record per block column of the box around the zone
        private final int x0;
        private final int z0;
        private final int depth;
        /** The top of the ground in each column (of the first solid block or liquid going down), relative to the warning. */
        final float[] h;
        /** The bottom of that block, relative to the warning. */
        final float[] floor;
        /** That block, for the heave (null when it has nothing to draw, or the column is not in the zone). */
        final BlockQuads[] quads;
        /** The colour its tinted faces take there (grass, leaves), or 0. */
        final int[] tint;
        private final boolean[] inZone;
        /** The columns read: those under a corner of the mesh, and those in the zone. */
        private final int[] read;
        private int cursor;
        private int passAt;
        private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        // ---- the mesh: rows along a, columns along b; a corner at (offX[j] + a[i] * dirX[j], offZ[j] + a[i] * dirZ[j])
        private final int na;
        private final int nb;
        private final float[] as;
        private final float[] bs;
        private final float[] dirX;
        private final float[] dirZ;
        private final float[] offX;
        private final float[] offZ;
        /** The ground column under each corner (row i, column j at i * (nb + 1) + j). */
        private final int[] corner;
        private final float[] fillU;

        // ---- the edge bands: four corners a quad
        private final float[] edge;
        private final int[] edgeColumn;

        // ---- the block columns whose middle is in the zone, for the heave
        final int n;
        final int[] cell;
        final int[] bx;
        final int[] bz;
        /** The column's corner, relative to the warning. */
        final float[] cx;
        final float[] cz;
        /** How far into the zone each lies, 0 where the countdown starts filling to 1 where it ends. */
        final float[] order;
        final float[] outX;
        final float[] outZ;
        /** How far the zone reaches from where its countdown starts (a radius, a length). */
        final float extent;

        private Ground(BossTelegraph t) {
            level = t.level();
            shape = t.getShape();
            size = Math.max(.1f, t.getSize());
            size2 = t.getSize2();
            yaw = t.getYRot();
            ox = t.getX();
            oy = t.getY();
            oz = t.getZ();
            float y = yaw * Mth.DEG_TO_RAD;
            fx = -Mth.sin(y);
            fz = Mth.cos(y);
            heading = (float) Mth.atan2(fz, fx);
            extent = shape == BossTelegraph.Shape.RING ? Math.max(.5f, size - size2) : size;

            float reach = shape == BossTelegraph.Shape.LINE ? size + size2 : size;
            x0 = Mth.floor(ox - reach) - 1;
            z0 = Mth.floor(oz - reach) - 1;
            int width = Mth.floor(ox + reach) + 1 - x0 + 1;
            depth = Mth.floor(oz + reach) + 1 - z0 + 1;
            int columns = width * depth;
            h = new float[columns];
            floor = new float[columns];
            quads = new BlockQuads[columns];
            tint = new int[columns];
            inZone = new boolean[columns];
            boolean[] used = new boolean[columns];

            // The mesh
            float a0 = shape == BossTelegraph.Shape.RING ? size2 : 0;
            float a1 = size;
            float b0 = switch (shape) {
                case CIRCLE, RING -> 0;
                case LINE -> -size2 * .5f;
                case CONE -> -size2 * Mth.DEG_TO_RAD;
            };
            float b1 = switch (shape) {
                case CIRCLE, RING -> Mth.TWO_PI;
                case LINE -> size2 * .5f;
                case CONE -> size2 * Mth.DEG_TO_RAD;
            };
            na = Math.max(1, Mth.ceil(a1 - a0));
            nb = shape == BossTelegraph.Shape.LINE ? Math.max(1, Mth.ceil(size2)) : Mth.clamp(Mth.ceil((b1 - b0) * Math.max(a1, 1)), 8, 96);
            as = new float[na + 1];
            for (int i = 0; i <= na; i++) {
                as[i] = i == na ? a1 : Mth.lerp(i / (float) na, a0, a1);
            }
            bs = new float[nb + 1];
            dirX = new float[nb + 1];
            dirZ = new float[nb + 1];
            offX = new float[nb + 1];
            offZ = new float[nb + 1];
            for (int j = 0; j <= nb; j++) {
                float b = j == nb ? b1 : Mth.lerp(j / (float) nb, b0, b1);
                bs[j] = b;
                switch (shape) {
                    case CIRCLE, RING -> {
                        dirX[j] = Mth.cos(b);
                        dirZ[j] = Mth.sin(b);
                    }
                    case CONE -> {
                        dirX[j] = Mth.cos(heading + b);
                        dirZ[j] = Mth.sin(heading + b);
                    }
                    case LINE -> {
                        dirX[j] = fx;
                        dirZ[j] = fz;
                        offX[j] = fz * b;
                        offZ[j] = -fx * b;
                    }
                }
            }
            corner = new int[(na + 1) * (nb + 1)];
            fillU = new float[corner.length];
            for (int i = 0; i <= na; i++) {
                for (int j = 0; j <= nb; j++) {
                    int k = i * (nb + 1) + j;
                    corner[k] = column(offX[j] + as[i] * dirX[j], offZ[j] + as[i] * dirZ[j]);
                    used[corner[k]] = true;
                    fillU[k] = fill(as[i], bs[j]);
                }
            }

            // The edges
            Floats bands = new Floats();
            float w = EDGE_WIDTH;
            switch (shape) {
                case CIRCLE -> arcBand(bands, size - w, size, 0, Mth.TWO_PI);
                case RING -> {
                    arcBand(bands, size - w, size, 0, Mth.TWO_PI);
                    arcBand(bands, size2, size2 + w, 0, Mth.TWO_PI);
                }
                case LINE -> {
                    float half = size2 * .5f;
                    straightBand(bands, 0, half - w, size, half - w, 0, 1);
                    straightBand(bands, 0, -half + w, size, -half + w, 0, -1);
                    straightBand(bands, w, -half, w, half, -1, 0);
                    straightBand(bands, size - w, -half, size - w, half, 1, 0);
                }
                case CONE -> {
                    float half = size2 * Mth.DEG_TO_RAD;
                    arcBand(bands, size - w, size, -half, half);
                    radialBand(bands, -half, w);
                    radialBand(bands, half, -w);
                }
            }
            edge = bands.toArray();
            edgeColumn = new int[edge.length / 4];
            for (int k = 0; k < edgeColumn.length; k++) {
                edgeColumn[k] = column(edge[k * 4], edge[k * 4 + 1]);
                used[edgeColumn[k]] = true;
            }

            // The columns in the zone
            int[] cells = new int[columns];
            int count = 0;
            for (int col = 0; col < columns; col++) {
                int x = x0 + col / depth, z = z0 + col % depth;
                if (inside((float) (x + .5 - ox), (float) (z + .5 - oz))) {
                    cells[count++] = col;
                    inZone[col] = true;
                    used[col] = true;
                }
            }
            n = count;
            cell = new int[n];
            bx = new int[n];
            bz = new int[n];
            cx = new float[n];
            cz = new float[n];
            order = new float[n];
            outX = new float[n];
            outZ = new float[n];
            for (int i = 0; i < n; i++) {
                int col = cells[i];
                cell[i] = col;
                bx[i] = x0 + col / depth;
                bz[i] = z0 + col % depth;
                cx[i] = (float) (bx[i] - ox);
                cz[i] = (float) (bz[i] - oz);
                float dx = cx[i] + .5f, dz = cz[i] + .5f;
                float r = (float) Math.sqrt(dx * dx + dz * dz);
                order[i] = Mth.clamp(switch (shape) {
                    case CIRCLE, CONE -> r / size;
                    case RING -> (r - size2) / extent;
                    case LINE -> (dx * fx + dz * fz) / size;
                }, 0, 1);
                if (shape == BossTelegraph.Shape.LINE) {
                    float s = dx * fz - dz * fx < 0 ? -1 : 1;
                    outX[i] = fz * s;
                    outZ[i] = -fx * s;
                } else if (r > 1.0E-3f) {
                    outX[i] = dx / r;
                    outZ[i] = dz / r;
                }
            }

            // The ground under it, read whole once
            int reads = 0;
            for (boolean u : used) {
                if (u) {
                    reads++;
                }
            }
            read = new int[reads];
            reads = 0;
            for (int col = 0; col < columns; col++) {
                if (used[col]) {
                    read[reads++] = col;
                }
            }
            for (int col : read) {
                readColumn(col);
            }
            cursor = read.length;
            passAt = t.tickCount;
        }

        static Ground of(BossTelegraph t) {
            if (t.clientGround instanceof Ground g && g.level == t.level() && g.shape == t.getShape() && g.size == Math.max(.1f, t.getSize())
                    && g.size2 == t.getSize2() && g.yaw == t.getYRot() && g.ox == t.getX() && g.oy == t.getY() && g.oz == t.getZ()) {
                return g;
            }
            Ground fresh = new Ground(t);
            t.clientGround = fresh;
            return fresh;
        }

        /** Reads the next slice of the ground again; a new pass starts each second. */
        void refresh(BossTelegraph t) {
            if (cursor >= read.length) {
                int since = t.tickCount - passAt;
                if (since >= 0 && since < PASS_TICKS) {
                    return;
                }
                cursor = 0;
                passAt = t.tickCount;
            }
            int end = Math.min(read.length, cursor + SLICE);
            while (cursor < end) {
                readColumn(read[cursor++]);
            }
        }

        private int column(float x, float z) {
            int cxi = Mth.clamp(Mth.floor(ox + x) - x0, 0, h.length / depth - 1);
            int czi = Mth.clamp(Mth.floor(oz + z) - z0, 0, depth - 1);
            return cxi * depth + czi;
        }

        /** The top of the first solid block (or liquid) going down from just above the zone. */
        private void readColumn(int col) {
            int x = x0 + col / depth, z = z0 + col % depth;
            int top = Mth.floor(oy) + 2;
            int bottom = Mth.floor(oy) - 8;
            h[col] = 0;
            floor[col] = (float) (Mth.floor(oy) - 1 - oy);
            quads[col] = null;
            tint[col] = 0;
            for (int y = top; y >= bottom; y--) {
                pos.set(x, y, z);
                BlockState state = level.getBlockState(pos);
                FluidState fluid = state.getFluidState();
                if (!fluid.isEmpty()) {
                    h[col] = (float) (y + fluid.getHeight(level, pos) - oy);
                    floor[col] = (float) (y - oy);
                    return;
                }
                VoxelShape solid = state.getCollisionShape(level, pos);
                if (!solid.isEmpty()) {
                    h[col] = (float) (y + solid.max(Direction.Axis.Y) - oy);
                    floor[col] = (float) (y - oy);
                    if (inZone[col] && state.getRenderShape() == RenderShape.MODEL) {
                        quads[col] = BlockQuads.of(state);
                        int color;
                        try {
                            color = Minecraft.getInstance().getBlockColors().getColor(state, level, pos, 0);
                        } catch (RuntimeException e) {
                            // A modded block's colour handler that fails: drawn untinted
                            color = -1;
                        }
                        tint[col] = color == -1 ? 0 : 0xFF000000 | color;
                    }
                    return;
                }
            }
        }

        /** Whether a point (relative to the warning) is in the zone, seen from above. */
        private boolean inside(float dx, float dz) {
            float r2 = dx * dx + dz * dz;
            return switch (shape) {
                case CIRCLE -> r2 <= size * size;
                case RING -> r2 <= size * size && r2 >= size2 * size2;
                case LINE -> {
                    float along = dx * fx + dz * fz;
                    float across = dx * fz - dz * fx;
                    yield along >= 0 && along <= size && Math.abs(across) <= size2 * .5f;
                }
                case CONE -> r2 <= size * size && (r2 < 1.0E-6f || (dx * fx + dz * fz) / (float) Math.sqrt(r2) >= Mth.cos(size2 * Mth.DEG_TO_RAD));
            };
        }

        /** The fill texture's u: how close to the edge (0 in the heart of the zone, 1 on its edge, where it is brighter). */
        private float fill(float a, float b) {
            float e = switch (shape) {
                case CIRCLE -> a / size;
                case RING -> 1 - Math.min(a - size2, size - a) / Math.max(.01f, (size - size2) * .5f);
                case LINE -> Math.max(Math.abs(b) / Math.max(.01f, size2 * .5f), 1 - Math.min(a, size - a) / Math.max(.01f, Math.min(size, size2) * .5f));
                case CONE -> Math.max(a / size, Math.abs(b) / Math.max(.01f, size2 * Mth.DEG_TO_RAD));
            };
            return Mth.clamp(e, 0, 1) * .97f + .015f;
        }

        private float height(int i, int j) {
            return h[corner[i * (nb + 1) + j]];
        }

        /**
         * The zone from where its countdown starts to {@code to} of the way, its texture laid as {@code uv} says, its
         * runes turned by {@code rot} or its chevrons moved on by {@code scroll}.
         */
        void surface(VertexConsumer c, PoseStack.Pose pose, float to, Uv uv, int color, float lift, float rot, float scroll) {
            if (to <= 0) {
                return;
            }
            // The rows drawn whole, and where the last one, cut, ends
            float end = to >= 1 ? as[na] : Mth.lerp(to, as[0], as[na]);
            int whole = 0;
            while (whole < na && as[whole + 1] <= end) {
                whole++;
            }
            if (to >= 1) {
                whole = na;
            }
            // Runs along a lie flat on flat ground: drawn as one quad when the texture runs evenly along them
            boolean merge = uv != Uv.FILL || shape == BossTelegraph.Shape.CIRCLE;
            float cos = Mth.cos(rot);
            float sin = Mth.sin(rot);
            for (int j = 0; j < nb; j++) {
                int i = 0;
                while (i < whole) {
                    int k = i + 1;
                    float h0 = height(i, j);
                    if (merge && h0 == height(i, j + 1) && h0 == height(k, j) && h0 == height(k, j + 1)) {
                        while (k < whole && height(k + 1, j) == h0 && height(k + 1, j + 1) == h0) {
                            k++;
                        }
                    }
                    put(c, pose, as[i], j, h0 + lift, fillU[i * (nb + 1) + j], uv, color, cos, sin, scroll);
                    put(c, pose, as[i], j + 1, height(i, j + 1) + lift, fillU[i * (nb + 1) + j + 1], uv, color, cos, sin, scroll);
                    put(c, pose, as[k], j + 1, height(k, j + 1) + lift, fillU[k * (nb + 1) + j + 1], uv, color, cos, sin, scroll);
                    put(c, pose, as[k], j, height(k, j) + lift, fillU[k * (nb + 1) + j], uv, color, cos, sin, scroll);
                    i = k;
                }
                if (whole < na && end > as[whole]) {
                    // The last row, cut where the countdown has reached
                    float f = (end - as[whole]) / (as[whole + 1] - as[whole]);
                    float hb0 = Mth.lerp(f, height(whole, j), height(whole + 1, j));
                    float hb1 = Mth.lerp(f, height(whole, j + 1), height(whole + 1, j + 1));
                    put(c, pose, as[whole], j, height(whole, j) + lift, fillU[whole * (nb + 1) + j], uv, color, cos, sin, scroll);
                    put(c, pose, as[whole], j + 1, height(whole, j + 1) + lift, fillU[whole * (nb + 1) + j + 1], uv, color, cos, sin, scroll);
                    put(c, pose, end, j + 1, hb1 + lift, fill(end, bs[j + 1]), uv, color, cos, sin, scroll);
                    put(c, pose, end, j, hb0 + lift, fill(end, bs[j]), uv, color, cos, sin, scroll);
                }
            }
        }

        private void put(VertexConsumer c, PoseStack.Pose pose, float a, int j, float y, float fill, Uv uv, int color, float cos, float sin, float scroll) {
            float x = offX[j] + a * dirX[j];
            float z = offZ[j] + a * dirZ[j];
            float b = bs[j];
            float u;
            float v;
            switch (uv) {
                case FILL -> {
                    u = fill;
                    v = .5f;
                }
                case RUNES -> {
                    u = .5f + (x * cos - z * sin) / (2 * size);
                    v = .5f + (x * sin + z * cos) / (2 * size);
                }
                default -> {
                    if (shape == BossTelegraph.Shape.LINE) {
                        u = .5f + b / Math.max(.01f, size2);
                        v = (a - scroll * size2) / Math.max(.01f, size2);
                    } else {
                        float half = Math.max(.01f, size2 * Mth.DEG_TO_RAD);
                        u = .5f + b / (2 * half);
                        v = (a - scroll * 4) / Math.max(1, size / 5);
                    }
                }
            }
            RenderHelper.vertex(c, pose, x, y, z, u, v, color, LIGHT, 0, 1, 0);
        }

        /** Bright bands along the zone's edges. */
        void edges(VertexConsumer c, PoseStack.Pose pose, int color, float lift) {
            for (int k = 0; k < edgeColumn.length; k++) {
                RenderHelper.vertex(c, pose, edge[k * 4], h[edgeColumn[k]] + lift, edge[k * 4 + 1], edge[k * 4 + 2], edge[k * 4 + 3], color, LIGHT, 0, 1, 0);
            }
        }

        private float polarX(float r, float b) {
            return shape == BossTelegraph.Shape.CONE ? r * Mth.cos(heading + b) : r * Mth.cos(b);
        }

        private float polarZ(float r, float b) {
            return shape == BossTelegraph.Shape.CONE ? r * Mth.sin(heading + b) : r * Mth.sin(b);
        }

        private void arcBand(Floats out, float r0, float r1, float b0, float b1) {
            int segs = Mth.clamp(Mth.ceil((b1 - b0) * r1 / .8f), 12, 160);
            for (int j = 0; j < segs; j++) {
                float a0 = Mth.lerp(j / (float) segs, b0, b1);
                float a1 = Mth.lerp((j + 1) / (float) segs, b0, b1);
                out.corner(polarX(r0, a0), polarZ(r0, a0), 0, j);
                out.corner(polarX(r1, a0), polarZ(r1, a0), 1, j);
                out.corner(polarX(r1, a1), polarZ(r1, a1), 1, j + 1);
                out.corner(polarX(r0, a1), polarZ(r0, a1), 0, j + 1);
            }
        }

        private float lineX(float a, float b) {
            return fx * a + fz * b;
        }

        private float lineZ(float a, float b) {
            return fz * a - fx * b;
        }

        /** A band along a line's side, from (a0, b0) to (a1, b1), {@code EDGE_WIDTH} wide toward (na, nb). */
        private void straightBand(Floats out, float a0, float b0, float a1, float b1, float na, float nb) {
            float w = EDGE_WIDTH;
            float len = (float) Math.hypot(a1 - a0, b1 - b0);
            int segs = Math.max(1, Mth.ceil(len / .8f));
            for (int j = 0; j < segs; j++) {
                float s0 = j / (float) segs;
                float s1 = (j + 1) / (float) segs;
                float pa0 = Mth.lerp(s0, a0, a1);
                float pb0 = Mth.lerp(s0, b0, b1);
                float pa1 = Mth.lerp(s1, a0, a1);
                float pb1 = Mth.lerp(s1, b0, b1);
                out.corner(lineX(pa0, pb0), lineZ(pa0, pb0), 0, j);
                out.corner(lineX(pa0 + na * w, pb0 + nb * w), lineZ(pa0 + na * w, pb0 + nb * w), 1, j);
                out.corner(lineX(pa1 + na * w, pb1 + nb * w), lineZ(pa1 + na * w, pb1 + nb * w), 1, j + 1);
                out.corner(lineX(pa1, pb1), lineZ(pa1, pb1), 0, j + 1);
            }
        }

        /** One straight side of a cone, from the apex out, a band {@code width} wide toward the inside. */
        private void radialBand(Floats out, float angle, float width) {
            float dx = Mth.cos(heading + angle);
            float dz = Mth.sin(heading + angle);
            // Inward: turned a quarter toward the cone's axis
            float ix = -dz * Math.signum(width);
            float iz = dx * Math.signum(width);
            float w = Math.abs(width);
            int segs = Math.max(1, Mth.ceil(size / .8f));
            for (int j = 0; j < segs; j++) {
                float r0 = size * j / segs;
                float r1 = size * (j + 1) / segs;
                out.corner(dx * r0, dz * r0, 0, j);
                out.corner(dx * r0 + ix * w, dz * r0 + iz * w, 1, j);
                out.corner(dx * r1 + ix * w, dz * r1 + iz * w, 1, j + 1);
                out.corner(dx * r1, dz * r1, 0, j + 1);
            }
        }
    }

    /** The edge bands' corners as they are built: x, z, u, v each. */
    private static final class Floats {
        private float[] data = new float[256];
        private int size;

        void corner(float x, float z, float u, float v) {
            if (size + 4 > data.length) {
                data = java.util.Arrays.copyOf(data, data.length * 2);
            }
            data[size++] = x;
            data[size++] = z;
            data[size++] = u;
            data[size++] = v * .5f;
        }

        float[] toArray() {
            return java.util.Arrays.copyOf(data, size);
        }
    }
}
