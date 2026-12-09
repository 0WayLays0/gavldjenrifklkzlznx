package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.blocks.Anim;
import com.waylays.arcanes.client.render.blocks.BlockQuads;
import com.waylays.arcanes.client.render.blocks.Frame;
import com.waylays.arcanes.client.render.blocks.boss.BossBlocks;
import com.waylays.arcanes.entity.boss.BossTelegraph;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaternionf;

/**
 * A Boss Magic warning, built of blocks on the ground it covers: every block of ground in the danger zone is paved with
 * a tile of the attack's stained glass, and the zone fills with the attack's glowing block (redstone, gold, crying
 * obsidian, magma, diamond) from its heart outward (or along its line) as the attack nears, full when it lands. Its
 * edge is a low wall of blocks flashing on and off, faster and faster. For an attack from the sky, a great ring of
 * blocks turns over the zone. When it lands the zone flashes, the ground itself heaves (its blocks leap up in a wave
 * racing out from where it struck, a few torn loose and thrown; for a fire attack, flames of fire blocks leap up
 * behind the wave), and the tiles fade away.
 */
public class BossTelegraphRenderer extends EntityRenderer<BossTelegraph> {
    /** How wide the ground wave is, in blocks. */
    private static final float WAVE_BAND = 2.4f;
    private static final float GRAVITY = .075f;
    /** How long a fire attack's flames burn on each block of ground once its blow has raced over it. */
    private static final float FLAME_TICKS = 16;
    private static final int DOWN = 1 << Direction.DOWN.ordinal();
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
        float p = t.progress(partialTicks);
        boolean fired = since > 0;
        BossTelegraph.Style style = t.getStyle();
        Cells cells = Cells.of(t);
        Frame f = frame.begin(poseStack, buffer, packedLight);
        double ox = t.getX(), oy = t.getY(), oz = t.getZ();

        // ---- the tiles: glass, the glowing fill creeping over them as the attack nears; a flash when it lands
        BlockQuads glass = BlockQuads.of(BossBlocks.glass(style));
        BlockQuads fill = BlockQuads.of(BossBlocks.fill(style));
        float spread = Anim.line(time, 0, 10) * 1.02f;
        float fade = fired ? 1 - Anim.line(since, 4, BossTelegraph.LINGER_TICKS - 2) : 1;
        for (int i = 0; i < cells.n; i++) {
            if (cells.order[i] > spread) {
                continue;
            }
            float x = (float) (cells.x[i] - ox);
            float y = (float) (cells.h[i] - oy);
            float z = (float) (cells.z[i] - oz);
            boolean lit = fired ? since < 4 : cells.order[i] <= p;
            if (lit) {
                f.tile(fill, x, y + .03f, z, 1, 1, true, 1);
            } else if (fade > .02f) {
                f.tile(glass, x, y + .02f, z, 1, 1, true, .78f * fade);
            }
        }

        // ---- the edge: a low wall flashing on and off, faster and faster, sinking once the attack has landed
        float wall = fired ? .6f * (1 - Anim.line(since, 0, 8)) : (.2f + .4f * p) * Math.min(1, spread);
        if (wall > .01f) {
            float period = Mth.lerp(p * p, 12, 2.5f);
            boolean on = fired || ((int) (time / period) & 1) == 0;
            BlockQuads edge = BlockQuads.of(on ? BossBlocks.edgeOn(style) : BossBlocks.edgeOff(style));
            for (int i = 0; i < cells.n; i++) {
                if (cells.edge[i] && cells.order[i] <= spread) {
                    f.slab(edge, (float) (cells.x[i] - ox), (float) (cells.h[i] - oy), (float) (cells.z[i] - oz), 1, wall, 1, BlockQuads.ALL & ~DOWN, on, 1);
                }
            }
        }

        // ---- the ground heaving as the blow lands
        if (fired && !t.isQuiet() && style != BossTelegraph.Style.SAFE) {
            wave(t, f, cells, since, ox, oy, oz);
        }
        if (fired && t.hasFlames()) {
            flames(f, cells, since, ox, oy, oz);
        }
        if (t.getSkyHeight() > 0) {
            skyRing(t, f, time, p, since, style);
        }
        super.render(t, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    /** The ground's own blocks leaping up in a wave racing out from where the attack struck; a few torn loose and thrown. */
    private void wave(BossTelegraph t, Frame f, Cells cells, float since, double ox, double oy, double oz) {
        float extent = Math.max(1, cells.extent);
        float speed = Math.max(1.2f, extent / 10f);
        float front = since * speed;
        float lift = Mth.clamp(.35f + extent * .03f, .35f, 1f);
        if (front - WAVE_BAND < extent) {
            for (int i = 0; i < cells.n; i++) {
                float k = (front - cells.order[i] * extent) / WAVE_BAND;
                if (k <= 0 || k >= 1 || cells.quads[i] == null) {
                    continue;
                }
                float hop = lift * Mth.sin(k * Mth.PI);
                if (hop < .03f) {
                    continue;
                }
                f.biome = cells.tint[i];
                f.block(cells.quads[i], (float) (cells.x[i] - ox), (float) (cells.ground[i] - oy) + hop, (float) (cells.z[i] - oz), 1, false, 1);
            }
            f.biome = 0;
        }
        int pieces = Mth.clamp(cells.n / 14, 3, 12);
        for (int k = 0; k < pieces && cells.n > 0; k++) {
            int i = Math.min(cells.n - 1, (int) (Anim.hash(t.getId() * 131 + k) * cells.n));
            if (cells.quads[i] == null) {
                continue;
            }
            float a = since - cells.order[i] * extent / speed;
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
            f.biome = cells.tint[i];
            f.turned(cells.quads[i], (float) (cells.x[i] - ox) + .5f + cells.outX[i] * out * a, (float) (cells.h[i] - oy) + .3f + rise,
                    (float) (cells.z[i] - oz) + .5f + cells.outZ[i] * out * a, size, turn, false, 1);
            f.biome = 0;
        }
    }

    /**
     * For a fire attack: flames of fire blocks leap up from the zone's ground just behind the racing wave, on most of
     * its blocks, some tall and some short, then die down.
     */
    private void flames(Frame f, Cells cells, float since, double ox, double oy, double oz) {
        float extent = Math.max(1, cells.extent);
        float speed = Math.max(1.2f, extent / 10f);
        BlockQuads fire = BlockQuads.of(BossBlocks.FIRE);
        for (int i = 0; i < cells.n; i++) {
            float a = since - cells.order[i] * extent / speed;
            if (a <= 0 || a >= FLAME_TICKS) {
                continue;
            }
            int seed = cells.x[i] * 73856093 ^ cells.z[i] * 19349663;
            if (Anim.hash(seed) > .6f) {
                continue;
            }
            float h = (1 + 1.6f * Anim.hash(seed + 1)) * Anim.ramp(a, 0, 3) * (1 - Anim.ramp(a, FLAME_TICKS - 9, FLAME_TICKS));
            float x = (float) (cells.x[i] - ox) + .5f, y = (float) (cells.h[i] - oy), z = (float) (cells.z[i] - oz) + .5f;
            for (int b = 0; b < h; b++) {
                float side = Math.min(1, h - b);
                if (side < .1f) {
                    break;
                }
                f.block(fire, x - side * .5f, y + b, z - side * .5f, side, true, 1);
            }
        }
    }

    /** For an attack from the sky: a great ring of blocks turning over the zone, closing as the attack nears; it shrinks away once the blow has fallen. */
    private void skyRing(BossTelegraph t, Frame f, float time, float p, float since, BossTelegraph.Style style) {
        float radius = Math.max(3, t.getShape() == BossTelegraph.Shape.LINE ? t.getSize2() * 1.5f : t.getSize()) * 1.15f;
        float shrink = since > 0 ? 1 - Anim.ramp(since, 2, 14) : Anim.ramp(time, 0, 12);
        if (shrink <= .02f) {
            return;
        }
        Vec3 c = t.center();
        float cx = (float) (c.x - t.getX());
        float cz = (float) (c.z - t.getZ());
        float height = t.getSkyHeight();
        BlockQuads lit = BlockQuads.of(BossBlocks.edgeOn(style));
        BlockQuads body = BlockQuads.of(BossBlocks.fill(style));
        BlockQuads glass = BlockQuads.of(BossBlocks.glass(style));
        float show = since > 0 ? 1 : .3f + .7f * p;
        int outer = Math.max(16, Math.round(Mth.TWO_PI * radius));
        float a0 = time * (1.5f + 4 * p) * Mth.DEG_TO_RAD;
        float r = radius * shrink;
        for (int k = 0; k < outer && k <= show * outer; k++) {
            float a = a0 + k * Mth.TWO_PI / outer;
            turn.rotationY(-a);
            f.turned(k % 4 == 0 ? lit : body, cx + Mth.cos(a) * r, height, cz + Mth.sin(a) * r, shrink, turn, true, 1);
        }
        int inner = Math.max(10, Math.round(Mth.TWO_PI * radius * .6f));
        float b0 = -time * (2.5f + 7 * p) * Mth.DEG_TO_RAD;
        for (int k = 0; k < inner && k <= show * inner; k++) {
            if (k % 3 == 2) {
                continue;
            }
            float a = b0 + k * Mth.TWO_PI / inner;
            turn.rotationY(-a);
            f.turned(glass, cx + Mth.cos(a) * r * .6f, height - 1.2f, cz + Mth.sin(a) * r * .6f, shrink * .8f, turn, true, .85f);
        }
    }

    @Override
    public boolean shouldRender(BossTelegraph entity, Frustum frustum, double x, double y, double z) {
        // Big flat zones: drawn as long as they are in range, even when their middle is off screen
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(BossTelegraph entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    // ---------------------------------------------------------------- the ground under a zone

    /**
     * The block columns a zone covers (those whose middle is in it), each with how far into the zone it lies (0 where
     * the countdown starts filling, 1 where it ends), whether it is on the edge, and the ground under it: its height and
     * its top block, read again every second (blocks get broken).
     */
    static final class Cells {
        private final Level level;
        private final BossTelegraph.Shape shape;
        private final float size;
        private final float size2;
        private final float yaw;
        /** Whether the ground under it was read yet (a sentinel tick would overflow in the "read a second ago" test). */
        private boolean scanned;
        private int scannedAt;
        final int n;
        final int[] x;
        final int[] z;
        final float[] order;
        final boolean[] edge;
        final float[] outX;
        final float[] outZ;
        final float[] h;
        final int[] ground;
        final BlockQuads[] quads;
        final int[] tint;
        /** How far the zone reaches from where its countdown starts (radius, length). */
        final float extent;

        private Cells(BossTelegraph t) {
            level = t.level();
            shape = t.getShape();
            size = Math.max(.1f, t.getSize());
            size2 = t.getSize2();
            yaw = t.getYRot();
            extent = shape == BossTelegraph.Shape.RING ? Math.max(.5f, size - size2) : size;
            double cx = t.getX(), cz = t.getZ();
            float reach = shape == BossTelegraph.Shape.LINE ? size + size2 : size;
            int x0 = Mth.floor(cx - reach), x1 = Mth.floor(cx + reach);
            int z0 = Mth.floor(cz - reach), z1 = Mth.floor(cz + reach);
            int cap = (x1 - x0 + 1) * (z1 - z0 + 1);
            int[] xs = new int[cap], zs = new int[cap];
            int count = 0;
            for (int bx = x0; bx <= x1; bx++) {
                for (int bz = z0; bz <= z1; bz++) {
                    if (inside((float) (bx + .5 - cx), (float) (bz + .5 - cz))) {
                        xs[count] = bx;
                        zs[count] = bz;
                        count++;
                    }
                }
            }
            n = count;
            x = new int[n];
            z = new int[n];
            order = new float[n];
            edge = new boolean[n];
            outX = new float[n];
            outZ = new float[n];
            h = new float[n];
            ground = new int[n];
            quads = new BlockQuads[n];
            tint = new int[n];
            float fx = -Mth.sin(yaw * Mth.DEG_TO_RAD), fz = Mth.cos(yaw * Mth.DEG_TO_RAD);
            for (int i = 0; i < n; i++) {
                x[i] = xs[i];
                z[i] = zs[i];
                float dx = (float) (xs[i] + .5 - cx), dz = (float) (zs[i] + .5 - cz);
                float r = (float) Math.sqrt(dx * dx + dz * dz);
                order[i] = Mth.clamp(switch (shape) {
                    case CIRCLE, CONE -> r / size;
                    case RING -> (r - size2) / extent;
                    case LINE -> (dx * fx + dz * fz) / size;
                }, 0, 1);
                edge[i] = !inside(dx + 1, dz) || !inside(dx - 1, dz) || !inside(dx, dz + 1) || !inside(dx, dz - 1);
                if (shape == BossTelegraph.Shape.LINE) {
                    float across = dx * fz - dz * fx;
                    float s = across < 0 ? -1 : 1;
                    outX[i] = fz * s;
                    outZ[i] = -fx * s;
                } else if (r > 1.0E-3f) {
                    outX[i] = dx / r;
                    outZ[i] = dz / r;
                }
            }
        }

        static Cells of(BossTelegraph t) {
            Cells c = t.clientGround instanceof Cells k ? k : null;
            if (c == null || c.level != t.level() || c.shape != t.getShape() || c.size != Math.max(.1f, t.getSize()) || c.size2 != t.getSize2()
                    || c.yaw != t.getYRot()) {
                c = new Cells(t);
                t.clientGround = c;
            }
            if (!c.scanned || t.tickCount - c.scannedAt > 20 || t.tickCount < c.scannedAt) {
                c.scan(t);
            }
            return c;
        }

        /** Whether a point (relative to the zone's position) is in the zone, seen from above. */
        private boolean inside(float dx, float dz) {
            float r2 = dx * dx + dz * dz;
            return switch (shape) {
                case CIRCLE -> r2 <= size * size;
                case RING -> r2 <= size * size && r2 >= size2 * size2;
                case LINE -> {
                    float y = yaw * Mth.DEG_TO_RAD;
                    float fx = -Mth.sin(y), fz = Mth.cos(y);
                    float along = dx * fx + dz * fz;
                    float across = dx * fz - dz * fx;
                    yield along >= 0 && along <= size && Math.abs(across) <= size2 * .5f;
                }
                case CONE -> {
                    if (r2 > size * size) {
                        yield false;
                    }
                    if (r2 < 1.0E-6f) {
                        yield true;
                    }
                    float y = yaw * Mth.DEG_TO_RAD;
                    float cos = (dx * -Mth.sin(y) + dz * Mth.cos(y)) / (float) Math.sqrt(r2);
                    yield cos >= Mth.cos(size2 * Mth.DEG_TO_RAD);
                }
            };
        }

        /** The ground under each column: the top of the first solid block (or liquid) going down from just above the zone. */
        private void scan(BossTelegraph t) {
            scanned = true;
            scannedAt = t.tickCount;
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            int top = Mth.floor(t.getY()) + 2;
            int bottom = Mth.floor(t.getY()) - 8;
            Minecraft mc = Minecraft.getInstance();
            for (int i = 0; i < n; i++) {
                h[i] = (float) t.getY();
                ground[i] = Mth.floor(t.getY()) - 1;
                quads[i] = null;
                tint[i] = 0;
                for (int y = top; y >= bottom; y--) {
                    pos.set(x[i], y, z[i]);
                    BlockState state = level.getBlockState(pos);
                    FluidState fluid = state.getFluidState();
                    if (!fluid.isEmpty()) {
                        h[i] = y + fluid.getHeight(level, pos);
                        ground[i] = y;
                        break;
                    }
                    VoxelShape shape = state.getCollisionShape(level, pos);
                    if (!shape.isEmpty()) {
                        h[i] = y + (float) shape.max(Direction.Axis.Y);
                        ground[i] = y;
                        if (state.getRenderShape() == RenderShape.MODEL) {
                            quads[i] = BlockQuads.of(state);
                            int color = mc.getBlockColors().getColor(state, level, pos, 0);
                            tint[i] = color == -1 ? 0 : 0xFF000000 | color;
                        }
                        break;
                    }
                }
            }
        }
    }
}
