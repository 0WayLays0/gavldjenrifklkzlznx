package com.waylays.arcanes.client.render.terra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.RenderHelper;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.WaterViews;
import com.waylays.arcanes.client.render.water.WaterMesh.View;
import com.waylays.arcanes.entity.terra.LandScene;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

import static com.waylays.arcanes.client.render.terra.TerraKit.DUST;
import static com.waylays.arcanes.client.render.terra.TerraKit.WHITE;
import static com.waylays.arcanes.client.render.terra.TerraKit.cracked;
import static com.waylays.arcanes.client.render.terra.TerraKit.dust;
import static com.waylays.arcanes.client.render.terra.TerraKit.fissure;
import static com.waylays.arcanes.client.render.terra.TerraKit.ramp;
import static com.waylays.arcanes.client.render.terra.TerraKit.rnd;
import static com.waylays.arcanes.client.render.terra.TerraKit.shade;
import static com.waylays.arcanes.client.render.terra.TerraKit.solid;
import static com.waylays.arcanes.client.render.terra.TerraKit.spring;
import static com.waylays.arcanes.client.render.terra.TerraKit.swing;
import static com.waylays.arcanes.client.render.terra.TerraKit.thrown;
import static com.waylays.arcanes.client.render.terra.TerraKit.torn;
import static com.waylays.arcanes.client.render.terra.TerraKit.tumble;

/** Draws the land at work ({@link LandScene}) with the very blocks that lie there. */
public class LandSceneRenderer extends EntityRenderer<LandScene> {
    private static final ResourceLocation[] RUBBLE = {TerraLook.COBBLESTONE, TerraLook.COBBLED_DEEPSLATE, TerraLook.STONE, TerraLook.TUFF};
    private static final ResourceLocation[] BOULDERS = {TerraLook.COBBLESTONE, TerraLook.STONE, TerraLook.MOSSY, TerraLook.TUFF, TerraLook.GRANITE};
    private static final ResourceLocation[] CHIPS = {TerraLook.STONE};
    /** Boulders, a block from their middle to their sides. */
    private static final Rock[] ROUND = new Rock[5];

    static {
        for (int i = 0; i < ROUND.length; i++) {
            ROUND[i] = Rock.lump(400 + i * 3, 1, 1, 1, 26);
        }
    }

    private final BlockRenderDispatcher blocks;

    public LandSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public ResourceLocation getTextureLocation(LandScene s) {
        return TerraLook.STONE;
    }

    @Override
    public boolean shouldRender(LandScene scene, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(LandScene s, float yaw, float pt, PoseStack ps, MultiBufferSource out, int light) {
        // The light of the air over the ground it stands on (the scene's own place may be in a block)
        light = LevelRenderer.getLightColor(s.level(), BlockPos.containing(s.getX(), s.getY() + 1, s.getZ()));
        SceneBuffers b = SceneBuffers.begin();
        View view = WaterViews.of(this.entityRenderDispatcher, s, pt);
        float age = s.age(pt), since = s.sinceFlash(pt);
        switch (s.getKind()) {
            case BURROW -> burrow(s, age, pt, ps, b, view, light);
            case BOULDER -> boulder(s, age, since, pt, ps, b, view, light);
            case SAND -> sand(s, age, since, ps, b, view, light);
            case STATUE -> {
                if (s.state() == 1) {
                    thrown(ps, b, TerraModels.LUMPS, CHIPS, new Vector3f(0, .9f, 0), 22, .16f, .30f, .26f * (1 - ramp(since, 12, LandScene.BROKEN)), since, 0, s.getId(), light);
                }
            }
            case SLIDE -> slide(s, age, ps, b, view, light);
            case PILLAR -> pillar(s, age, ps, b, view, light);
        }
        b.flush(out);
    }

    private static Vector3f v(Vec3 a) {
        return a.toVector3f();
    }

    /** What a scene keeps of the ground: as it is there, and what was worked out from it. */
    private static final class Kept {
        TerraSceneRenderer.Read land;
        BlockState[] torn;
        /** The columns gone by, and when. */
        final Map<Long, Float> passed = new HashMap<>();
    }

    private Kept kept(LandScene s, Vec3 at) {
        if (!(s.cache instanceof Kept)) {
            s.cache = new Kept();
        }
        Kept k = (Kept) s.cache;
        if (k.land == null || !k.land.place.equals(at)) {
            k.land = new TerraSceneRenderer.Read(s.level(), at, blocks);
        }
        return k;
    }

    /** A block round {@code at}, turned, {@code size} of itself. */
    private void block(PoseStack ps, MultiBufferSource b, BlockState state, Vector3f at, Quaternionf turn, float size, int light) {
        if (size < .02f) {
            return;
        }
        ps.pushPose();
        ps.translate(at.x, at.y, at.z);
        ps.mulPose(turn);
        ps.scale(size, size, size);
        ps.translate(-.5f, -.5f, -.5f);
        blocks.renderSingleBlock(state, ps, b, light, OverlayTexture.NO_OVERLAY);
        ps.popPose();
    }

    private static BlockState solidAt(Level level, Vec3 at) {
        BlockState s = level.getBlockState(BlockPos.containing(at));
        return s.isAir() || s.getRenderShape() != RenderShape.MODEL || s.hasBlockEntity() ? Blocks.STONE.defaultBlockState() : s;
    }

    // ---------------------------------------------------------------- Burrow

    /** The mound: the ground's own blocks heave up as they go under them, and settle behind them. */
    private void burrow(LandScene s, float age, float pt, PoseStack ps, SceneBuffers b, View view, int light) {
        LivingEntity caster = s.caster();
        if (caster == null) {
            return;
        }
        Vec3 here = s.getPosition(pt);
        Kept k = kept(s, here);
        int bx = Mth.floor(here.x), bz = Mth.floor(here.z);
        boolean dug = caster.onGround();
        for (int i = -1; i <= 1 && dug; i++) {
            for (int j = -1; j <= 1; j++) {
                double dx = bx + i + .5 - here.x, dz = bz + j + .5 - here.z;
                if (dx * dx + dz * dz < 1.05) {
                    k.passed.put((long) (bx + i) << 32 | bz + j & 0xFFFFFFFFL, age);
                }
            }
        }
        k.passed.values().removeIf(t -> age - t > 22 || t > age + 1);
        for (Map.Entry<Long, Float> e : k.passed.entrySet()) {
            int cx = (int) (e.getKey() >> 32), cz = (int) (long) e.getKey(), seed = cx * 31 + cz * 17;
            float x = (float) (cx + .5 - here.x), z = (float) (cz + .5 - here.z), gone = age - e.getValue(), d = Mth.sqrt(x * x + z * z);
            float heave = gone < .5f ? .34f + .36f * Math.max(0, 1 - d) + .05f * Mth.sin(age * 1.3f + seed) : .40f * (1 - ramp(gone, 0, 20));
            Vector3f axis = new Vector3f(z, 0, -x).add(swing(seed, 1) * .3f, 0, swing(seed, 2) * .3f);
            axis = axis.lengthSquared() < 1.0E-4f ? new Vector3f(1, 0, 0) : axis.normalize();
            torn(ps, b, k.land, x, z, heave * ramp(age, 0, 4), new Quaternionf().rotationAxis(.42f * heave, axis.x, axis.y, axis.z), .99f, light);
            cracked(ps, b, k.land, x, z, true, .8f * (1 - ramp(gone, 8, 22)), light);
        }
        if (age < 16) {
            thrown(ps, b, TerraModels.LUMPS, RUBBLE, new Vector3f(), 12, .12f, .36f, .22f, age, 0, s.getId(), light);
        }
        for (int i = 0; i < 6 && dug; i++) {
            float t = (age * .07f + rnd(s.getId() + i, 1)) % 1;
            dust(ps, b, view, new Vector3f(swing(s.getId() + i, 2) * .7f, .35f + t * .5f, swing(s.getId() + i, 3) * .7f), .7f + .5f * t, t, .55f, DUST, light);
        }
    }

    // ---------------------------------------------------------------- Uproot

    /** Where each of the piece's blocks sits, from its middle: nine on top, five under them, one at its root. */
    private static final int[][] PIECE = {{-1, 0, -1}, {0, 0, -1}, {1, 0, -1}, {-1, 0, 0}, {0, 0, 0}, {1, 0, 0}, {-1, 0, 1}, {0, 0, 1}, {1, 0, 1}, {0, -1, 0}, {1, -1, 0}, {-1, -1, 0}, {0, -1, 1}, {0, -1, -1}, {0, -2, 0}};

    private void boulder(LandScene s, float age, float since, float pt, PoseStack ps, SceneBuffers b, View view, int light) {
        Vec3 from = s.from(), here = s.getPosition(pt);
        Kept k = kept(s, from);
        if (k.torn == null) {
            k.torn = new BlockState[PIECE.length];
            for (int i = 0; i < PIECE.length; i++) {
                k.torn[i] = solidAt(s.level(), from.add(PIECE[i][0], PIECE[i][1] - .5, PIECE[i][2]));
            }
        }
        LivingEntity caster = s.caster();
        int seed = s.getId() * 7;
        Vector3f at = new Vector3f(), hole = v(from.subtract(here));
        Quaternionf turn = new Quaternionf();
        if (s.state() == 0) {
            if (caster != null) {
                at = v(LandScene.overhead(caster, pt).subtract(here));
            }
            // Out of the ground with a wrench, then up over their head; there it hangs, and turns
            float up = ramp(age, 2, LandScene.TEAR), e = up * up * (3 - 2 * up);
            at = new Vector3f(hole).add(0, -.5f, 0).lerp(at, e).add(0, 1.1f * Mth.sin(e * Mth.PI) + .06f * Mth.sin(age * .12f) * e, 0);
            if (up < .2f) {
                at.add(swing(seed + (int) age, 1) * .05f, 0, swing(seed + (int) age, 2) * .05f);
            }
            turn.rotationXYZ(.10f * Mth.sin(age * .05f) * e, age * .012f * e, .10f * Mth.cos(age * .043f) * e);
        } else if (s.state() == 1) {
            Vec3 a = s.aim();
            Vector3f axis = new Vector3f((float) a.z, 0, (float) -a.x);
            axis = axis.lengthSquared() < 1.0E-4f ? new Vector3f(1, 0, 0) : axis.normalize();
            turn.rotationAxis(since * .22f, axis.x, axis.y, axis.z);
        }
        for (int i = 0; i < PIECE.length; i++) {
            Vector3f o = new Vector3f(PIECE[i][0], PIECE[i][1] + .6f, PIECE[i][2]);
            if (s.state() < 2) {
                block(ps, b, k.torn[i], turn.transform(o).add(at), turn, .99f, light);
            } else {
                // To pieces: each goes its own way, bounces no more, and is gone
                Vector3f out = new Vector3f(o).add(swing(seed + i, 1) * .5f, .4f, swing(seed + i, 2) * .5f).normalize(.10f + .16f * rnd(seed + i, 3));
                block(ps, b, k.torn[i], new Vector3f(o).mul(.7f).add(out.x * since, (out.y + .16f) * since - .022f * since * since, out.z * since), tumble(seed + i, since * .35f),
                        .8f * (.6f + .5f * rnd(seed + i, 4)) * (1 - ramp(since, 11, LandScene.PIECES)), light);
            }
        }
        // Where it was: the ground broken, dark, till it is itself again
        float open = ramp(age, 1, 5) * (s.state() == 2 ? 1 - ramp(since, 4, LandScene.PIECES - 4) : 1);
        if (open > .02f) {
            ps.pushPose();
            ps.translate(hole.x, hole.y, hole.z);
            VertexConsumer c = solid(b, TerraLook.COBBLED_DEEPSLATE);
            for (int i = -1; i <= 1; i++) {
                for (int j = -1; j <= 1; j++) {
                    float x = k.land.midX(i), z = k.land.midZ(j), y = k.land.y(x, z), half = .5f * open;
                    if (!Float.isNaN(y)) {
                        int dark = shade(i == 0 && j == 0 ? .16f : .30f);
                        flat(c, ps.last(), x - half, z - half, x + half, z + half, y + .013f, 0, 0, 1, 1, dark, light);
                    }
                }
            }
            for (int i = 0; i < 7; i++) {
                float a = i * Mth.TWO_PI / 7 + swing(seed + i, 5) * .3f;
                fissure(ps, b, k.land, new Vector3f(Mth.cos(a) * 1.3f, 0, Mth.sin(a) * 1.3f), new Vector3f(Mth.cos(a), 0, Mth.sin(a)), 1.1f + rnd(seed + i, 6), 9, .13f, open, i * 3 + seed, light);
            }
            if (age < 20) {
                thrown(ps, b, TerraModels.LUMPS, RUBBLE, new Vector3f(), 16, .13f, .42f, .26f, age - 2, 0, seed, light);
                for (int i = 0; i < 12; i++) {
                    float a = i * 2.4f, r = 1.4f + age * .05f;
                    dust(ps, b, view, new Vector3f(Mth.cos(a) * r, .4f + age * .04f, Mth.sin(a) * r), 1.1f, (age - 2 * rnd(seed + i, 7)) / 16, .7f, DUST, light);
                }
            }
            ps.popPose();
        }
        if (s.state() == 0 && age > LandScene.TEAR) {
            // Crumbs of it fall
            for (int i = 0; i < 6; i++) {
                float t = (age * .05f + rnd(seed + i, 8)) % 1;
                block(ps, b, k.torn[9 + i % 5], new Vector3f(swing(seed + i, 9) * 1.2f, -1.2f - 2.2f * t * t, swing(seed + i, 10) * 1.2f).add(at), tumble(seed + i, age * .2f), .14f * (1 - t), light);
            }
        }
    }

    /** A flat square of a block's face, seen from both sides. */
    private static void flat(VertexConsumer c, PoseStack.Pose p, float x0, float z0, float x1, float z1, float y, float u0, float v0, float u1, float v1, int argb, int light) {
        RenderHelper.vertex(c, p, x0, y, z0, u0, v0, argb, light, 0, 1, 0);
        RenderHelper.vertex(c, p, x0, y, z1, u0, v1, argb, light, 0, 1, 0);
        RenderHelper.vertex(c, p, x1, y, z1, u1, v1, argb, light, 0, 1, 0);
        RenderHelper.vertex(c, p, x1, y, z0, u1, v0, argb, light, 0, 1, 0);
    }

    // ---------------------------------------------------------------- Quicksand

    private void sand(LandScene s, float age, float since, PoseStack ps, SceneBuffers b, View view, int light) {
        Land land = kept(s, s.position()).land;
        float full = s.getSize(), r = full * spring(age / LandScene.COMES) * (s.state() == 1 ? 1 - ramp(since, 0, LandScene.GOES) : 1);
        int n = Mth.ceil(full) + 1, seed = s.getId() * 13;
        VertexConsumer c = solid(b, TerraLook.SAND);
        for (int i = -n; i <= n; i++) {
            for (int j = -n; j <= n; j++) {
                float mx = land.midX(i), mz = land.midZ(j), d = Mth.sqrt(mx * mx + mz * mz), y = land.y(mx, mz);
                if (d > r + .25f * swing(seed + i * 31 + j, 1) || Float.isNaN(y)) {
                    continue;
                }
                // In quarters, so that it can be seen to turn
                for (int q = 0; q < 4; q++) {
                    float x0 = mx - .5f + (q & 1) * .5f, z0 = mz - .5f + (q >> 1) * .5f;
                    float lift = y + .02f + .016f * Mth.sin(d * 2.4f - age * .16f);
                    grain(c, ps.last(), x0, lift, z0, age, full, light);
                    grain(c, ps.last(), x0, lift, z0 + .5f, age, full, light);
                    grain(c, ps.last(), x0 + .5f, lift, z0 + .5f, age, full, light);
                    grain(c, ps.last(), x0 + .5f, lift, z0, age, full, light);
                }
            }
        }
        // Its arms: ridges of it winding in
        for (int i = 0; i < 26; i++) {
            float t = (age * .009f + i / 26f) % 1, a = i * 2.4f + t * 5, d = r * (1 - t) * .95f, x = Mth.cos(a) * d, z = Mth.sin(a) * d, y = land.y(x, z);
            if (!Float.isNaN(y) && d > .3f) {
                float big = .34f * Mth.sin(t * Mth.PI);
                TerraModels.LUMPS[i % 8].draw(solid(b, TerraLook.SAND), ps, new Vector3f(x, y - big * .10f, z), new Quaternionf().rotationY(-a), big * 1.6f, big * .5f, big, shade(.94f), light);
            }
        }
        for (int i = 0; i < 10; i++) {
            float t = (age * .03f + rnd(seed + i, 2)) % 1, a = i * 2.4f + age * .03f, d = r * (.3f + .6f * rnd(seed + i, 3));
            dust(ps, b, view, new Vector3f(Mth.cos(a) * d, .35f + .4f * t, Mth.sin(a) * d), 1, t, .5f, 0xE4D6A8, light);
        }
    }

    /** A point of the sand: the further in, the faster it turns, and the darker it is. */
    private static void grain(VertexConsumer c, PoseStack.Pose p, float x, float y, float z, float age, float full, int light) {
        float d = Mth.sqrt(x * x + z * z) / full, a = age * .022f * (1.7f - Math.min(1, d)) + 1.6f * (1 - Math.min(1, d)), cos = Mth.cos(a), sin = Mth.sin(a);
        RenderHelper.vertex(c, p, x, y, z, x * cos - z * sin, x * sin + z * cos, shade(.60f + .38f * Math.min(1, d * 1.2f)), light, 0, 1, 0);
    }

    // ---------------------------------------------------------------- Rockslide

    private void slide(LandScene s, float age, PoseStack ps, SceneBuffers b, View view, int light) {
        Vec3 here = s.position(), f = s.aim();
        Land land = kept(s, here).land;
        for (int i = 0; i < LandScene.ROCKS; i++) {
            float x = s.rolled(i, age), end = s.wayLength(i), r = s.rockSize(i);
            int seed = s.getId() * 5 + i * 11;
            if (x < 0) {
                continue;
            }
            Vector3f at = v(s.rockAt(i, Math.min(x, end)).subtract(here));
            ResourceLocation look = BOULDERS[Math.floorMod(seed, BOULDERS.length)];
            if (x <= end) {
                // Up out of the ground, and away
                float out = spring(x / 1.6f);
                Quaternionf turn = new Quaternionf().rotationAxis(x / r, (float) f.z, 0, (float) -f.x).mul(tumble(seed, 0));
                ROUND[i % ROUND.length].draw(solid(b, look), ps, new Vector3f(at).add(0, (out - 1) * r * 1.8f, 0), turn, r, r, r, WHITE, light);
                torn(ps, b, land, at.x, at.z, .10f + .08f * Mth.sin(age + i), new Quaternionf().rotationXYZ(swing(seed + (int) x, 1) * .12f, 0, swing(seed + (int) x, 2) * .12f), .985f, light);
                for (int k = 1; k < 4; k++) {
                    float t = (k - 1 + age * .3f % 1) / 3;
                    Vector3f q = new Vector3f(at).add((float) f.x * -(r + t * 2.4f) + swing(seed + k, 3) * .4f, -r + .3f + t * .5f, (float) f.z * -(r + t * 2.4f) + swing(seed + k, 4) * .4f);
                    dust(ps, b, view, q, .7f + .6f * t, t, .4f, DUST, light);
                }
            } else {
                thrown(ps, b, TerraModels.LUMPS, new ResourceLocation[]{look}, at, 12, .13f, .30f, r * .55f * (1 - ramp(x - end, 8, 14)), (x - end) / LandScene.ROLLS, at.y - r, seed, light);
            }
            // The track it leaves
            for (int k = 0; k <= Math.min(x, end); k++) {
                Vector3f g = v(s.rockAt(i, k).subtract(here));
                cracked(ps, b, land, g.x, g.z, k % 3 == 0, .75f * (1 - ramp(x - k, 8, 18)), light);
            }
        }
    }

    // ---------------------------------------------------------------- Rising Pillar

    /** How high the columns round the pillar's middle come up, of its height. */
    private static final float[][] ROUND_IT = {{0, 0, 1}, {1, 0, .5f}, {-1, 0, .38f}, {0, 1, .3f}, {0, -1, .55f}};

    private void pillar(LandScene s, float age, PoseStack ps, SceneBuffers b, View view, int light) {
        Vec3 here = s.position();
        Kept k = kept(s, here);
        if (k.torn == null) {
            k.torn = new BlockState[ROUND_IT.length * 2];
            for (int i = 0; i < ROUND_IT.length; i++) {
                k.torn[i * 2] = solidAt(s.level(), here.add(ROUND_IT[i][0], -.5, ROUND_IT[i][1]));
                k.torn[i * 2 + 1] = solidAt(s.level(), here.add(ROUND_IT[i][0], -1.5, ROUND_IT[i][1]));
            }
        }
        float up = spring((age - 1) / (LandScene.SHOT + 1f)) * (1 - ramp(age, LandScene.STANDS, LandScene.STANDS + LandScene.SINKING));
        int seed = s.getId() * 3;
        for (int i = 0; i < ROUND_IT.length; i++) {
            float x = k.land.midX(ROUND_IT[i][0]), z = k.land.midZ(ROUND_IT[i][1]), y = k.land.y(x, z), top = LandScene.TALL * ROUND_IT[i][2] * up;
            if (Float.isNaN(y) || top < .02f) {
                continue;
            }
            Quaternionf lean = new Quaternionf().rotationXYZ(ROUND_IT[i][1] * .09f, 0, -ROUND_IT[i][0] * .09f);
            for (int j = 0; j < Mth.ceil(top); j++) {
                block(ps, b, k.torn[i * 2 + (j == 0 ? 0 : 1)], new Vector3f(x, y + top - j - .5f, z), lean, .995f - .02f * i, light);
            }
        }
        for (int i = 0; i < 6; i++) {
            float a = i * Mth.TWO_PI / 6 + swing(seed + i, 1) * .3f;
            fissure(ps, b, k.land, new Vector3f(Mth.cos(a) * .8f, 0, Mth.sin(a) * .8f), new Vector3f(Mth.cos(a), 0, Mth.sin(a)), 1.4f + rnd(seed + i, 2), age * .8f, .13f, Math.min(1, up * 1.2f), i * 5 + seed, light);
        }
        thrown(ps, b, TerraModels.LUMPS, RUBBLE, new Vector3f(), 14, .13f, .5f, .24f, age - 1, 0, seed, light);
        for (int i = 0; i < 12; i++) {
            float a = i * 2.4f, r = .9f + age * .08f;
            dust(ps, b, view, new Vector3f(Mth.cos(a) * r, .3f + age * .05f, Mth.sin(a) * r), 1, (age - 1 - rnd(seed + i, 3) * 2) / 13, .75f, DUST, light);
        }
    }
}
