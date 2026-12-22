package com.waylays.arcanes.client.render.illusion;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.RenderHelper;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.WaterViews;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.entity.illusion.IllusionScene;
import com.waylays.arcanes.entity.illusion.MirageForm;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * What the senses are told ({@link IllusionScene}). What a mirage shows is made of the game's own blocks, things and
 * creatures: one must believe it. The magic itself is green and gold light, in letters.
 */
public class IllusionSceneRenderer extends EntityRenderer<IllusionScene> {
    static final int EMERALD = 0x35E890, GOLD = 0xFFCB5C, PALE = 0xD9FFE8;
    private static final int FULL = 0xF000F0;
    private static final ResourceLocation LETTERS = tex("letters"), RING = tex("ring"), EYE = tex("eye"), SHARD = tex("shard"), WAVE = tex("wave");
    private static final Vector3f X = new Vector3f(1, 0, 0), Z = new Vector3f(0, 0, 1);
    /** Half how long a chasm is, in blocks. */
    private static final float CHASM = 5.5f;
    /** Ticks a mirage takes to come together. */
    private static final float COMING = 16;

    /** The beasts of the mirages, by scene (render thread only). */
    private static final Map<Integer, Beast> BEASTS = new HashMap<>();

    public IllusionSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    private static ResourceLocation tex(String name) {
        return ArcanesOublies.id("textures/entity/illusion/" + name + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(IllusionScene e) {
        return LETTERS;
    }

    @Override
    public boolean shouldRender(IllusionScene e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    static void prune(long now) {
        if (!BEASTS.isEmpty()) {
            BEASTS.values().removeIf(b -> Math.abs(now - b.seen) > 100);
        }
    }

    static void clear() {
        BEASTS.clear();
    }

    @Override
    public void render(IllusionScene e, float entityYaw, float pt, PoseStack ps, MultiBufferSource out, int light) {
        SceneBuffers b = SceneBuffers.begin();
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, e, pt);
        boolean mine = Minecraft.getInstance().player != null && Minecraft.getInstance().player.getId() == e.casterId();
        float age = e.age(pt);
        switch (e.getKind()) {
            case MIRAGE -> mirage(e, ps, b, view, mine, age, pt);
            case MASK -> settling(e, ps, b, pt, light);
            case REALITY -> reality(e, ps, b, view, pt);
            case WARP -> warp(e, ps, b, view, age);
            case SOUND -> {
                if (mine) {
                    heard(e, ps, b, view, pt);
                }
            }
            case BLIND -> {
                if (mine) {
                    unnoticed(e, ps, b, view, age, pt);
                }
            }
            case RING -> ring(e, ps, b, view, age, pt);
            case SHARDS -> shards(e, ps, b, view, age);
            default -> {
            }
        }
        b.flush(out);
        super.render(e, entityYaw, pt, ps, out, light);
    }

    // ---------------------------------------------------------------- mirages

    /** Of what a mirage shows: there (0 to 1, in bits of light), and for its caster alone, a light on it. */
    private interface Piece {
        void draw(MultiBufferSource buffer);
    }

    private static void shown(SceneBuffers b, float there, boolean mine, Piece piece) {
        if (there <= .01f) {
            return;
        }
        piece.draw(there >= .996f ? b : new Ghosts(b, IllusionLook.look(.2f, 0, 0, there), false));
        if (mine) {
            piece.draw(new Ghosts(b, IllusionLook.look(.35f, 0, .5f, there), true));
        }
    }

    private void mirage(IllusionScene e, PoseStack ps, SceneBuffers b, WaterMesh.View view, boolean mine, float age, float pt) {
        float there = e.there(pt, COMING);
        switch (MirageForm.of(e.form())) {
            case TREASURE -> treasure(e, ps, b, view, mine, there, age);
            case BEAST -> beast(e, ps, b, mine, there, pt);
            case FIRE -> fire(e, ps, b, view, mine, there, age);
            case WALL -> wall(e, ps, b, mine, there);
            case CHASM -> chasm(e, ps, b, mine, there);
            default -> {
            }
        }
        if (age < COMING) {
            // It comes in a ring of letters, that runs out over the ground
            float k = age / COMING, r = MirageForm.of(e.form()).half() * (.3f + .9f * k);
            letters(b, ps.last(), new Vector3f(0, .06f, 0), r, .32f, age * .05f, GOLD, 1.2f * (1 - k));
        }
    }

    /** Part of it: they come one after the other. {@code at}: 0 the first, 1 the last. */
    private static float part(float there, float at) {
        return Mth.clamp(there * 2.2f - at * 1.2f, 0, 1);
    }

    private static int lightAt(Level level, double x, double y, double z) {
        return LevelRenderer.getLightColor(level, BlockPos.containing(x, y, z));
    }

    private static void block(BlockState state, PoseStack ps, MultiBufferSource buffer, int light) {
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, ps, buffer, light, OverlayTexture.NO_OVERLAY);
    }

    /** Heaps of gold round a chest: gold blocks (x, z, how high, turned), then things thrown about. */
    private static final float[][] HEAPS = {{-1.05f, -.35f, .55f, 12}, {.95f, -.5f, .7f, -20}, {.1f, -1.05f, .85f, 40}, {-.75f, .65f, .28f, 33}, {1.15f, .55f, .3f, 8}};
    private static final Item[] THINGS = {Items.GOLD_INGOT, Items.EMERALD, Items.GOLD_INGOT, Items.DIAMOND, Items.GOLD_NUGGET, Items.GOLDEN_HELMET, Items.GOLD_INGOT, Items.AMETHYST_SHARD, Items.GOLDEN_SWORD,
            Items.GOLD_NUGGET, Items.EMERALD, Items.GOLD_INGOT, Items.GOLDEN_APPLE, Items.GOLD_INGOT, Items.DIAMOND, Items.GOLD_NUGGET, Items.GOLD_INGOT, Items.EMERALD};

    private static void treasure(IllusionScene e, PoseStack ps, SceneBuffers b, WaterMesh.View view, boolean mine, float there, float age) {
        int light = Math.max(lightAt(e.level(), e.getX(), e.getY() + .5, e.getZ()), 0x90);
        ps.pushPose();
        // Its lock to whoever made it
        ps.mulPose(Axis.YP.rotationDegrees(180 - e.way()));
        shown(b, part(there, 0), mine, out -> {
            ps.pushPose();
            ps.translate(-.5, 0, -.5);
            block(Blocks.CHEST.defaultBlockState(), ps, out, light);
            ps.popPose();
        });
        for (int i = 0; i < HEAPS.length; i++) {
            float[] h = HEAPS[i];
            BlockState state = i % 3 == 2 ? Blocks.RAW_GOLD_BLOCK.defaultBlockState() : Blocks.GOLD_BLOCK.defaultBlockState();
            shown(b, part(there, .3f + .1f * i), mine, out -> {
                ps.pushPose();
                ps.translate(h[0], 0, h[1]);
                ps.mulPose(Axis.YP.rotationDegrees(h[3]));
                ps.scale(h[2], h[2], h[2]);
                ps.translate(-.5, 0, -.5);
                block(state, ps, out, light);
                ps.popPose();
            });
        }
        for (int i = 0; i < THINGS.length; i++) {
            int n = i;
            float a = i * 2.4f, r = .75f + .95f * BossMesh.hash(i * 7 + 3);
            shown(b, part(there, .5f + .5f * i / THINGS.length), mine, out -> {
                ps.pushPose();
                ps.translate(Mth.cos(a) * r, .035 + .004 * n, Mth.sin(a) * r);
                ps.mulPose(Axis.YP.rotationDegrees(n * 77));
                ps.mulPose(Axis.XP.rotationDegrees(90 - 9 * (n % 3)));
                ps.scale(.55f, .55f, .55f);
                Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(THINGS[n]), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, ps, out, e.level(), n);
                ps.popPose();
            });
        }
        // It glitters
        VertexConsumer mote = BossMesh.light(b, BossMesh.MOTE);
        for (int i = 0; i < 12; i++) {
            float t = (age * .03f + BossMesh.hash(i * 31)) % 1, k = Mth.sin(t * Mth.PI), a = i * 1.7f + Mth.floor(age * .03f + BossMesh.hash(i * 31)) * 2.1f;
            float r = .4f + 1.1f * BossMesh.hash(i * 13);
            WaterMesh.puff(mote, ps, turnedBack(view, 180 - e.way()), Mth.cos(a) * r, .2f + .6f * BossMesh.hash(i * 17), Mth.sin(a) * r, .16f * k, 0, -1, BossMesh.glow(0xFFE9A8, there * k), FULL);
        }
        ps.popPose();
    }

    /** The camera, seen from a frame turned by {@code degrees} about the upright. */
    private static WaterMesh.View turnedBack(WaterMesh.View view, float degrees) {
        Quaternionf undo = Axis.YP.rotationDegrees(-degrees);
        return new WaterMesh.View(new Quaternionf(undo).mul(view.camera()), undo.transform(new Vector3f(view.eye())));
    }

    /** A ravager that is in no world, and roars when it is told to. */
    private static final class Beast extends Ravager {
        private int roar;
        private long seen;

        Beast(Level level) {
            super(EntityType.RAVAGER, level);
        }

        @Override
        public int getRoarTick() {
            return roar;
        }
    }

    private static void beast(IllusionScene e, PoseStack ps, SceneBuffers b, boolean mine, float there, float pt) {
        Beast beast = BEASTS.computeIfAbsent(e.getId(), id -> new Beast(e.level()));
        long now = e.level().getGameTime();
        if (beast.seen != now) {
            beast.seen = now;
            beast.tickCount = (int) e.age(0);
            beast.setPos(e.position());
            beast.yBodyRot = beast.yBodyRotO = e.way();
            float since = e.sinceFlash(0);
            beast.roar = since >= 0 && since < 20 && e.age(0) > 10 ? 20 - (int) since : 0;
            // It paws the ground
            beast.walkAnimation.update(beast.roar > 0 ? 0 : .18f + .18f * Mth.sin(now * .07f), .4f);
            // Whoever sees it, it looks at them
            Vec3 to = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(e.position().add(0, 1.9, 0));
            float yaw = (float) Mth.atan2(-to.x, to.z) * Mth.RAD_TO_DEG, turned = Mth.clamp(Mth.wrapDegrees(yaw - e.way()), -55, 55);
            beast.yHeadRotO = beast.yHeadRot;
            beast.yHeadRot = Mth.approachDegrees(beast.yHeadRot, e.way() + turned, 5);
            beast.xRotO = beast.getXRot();
            beast.setXRot(Mth.clamp((float) -Mth.atan2(to.y, to.horizontalDistance()) * Mth.RAD_TO_DEG, -25, 30));
        }
        int light = lightAt(e.level(), e.getX(), e.getY() + 1, e.getZ());
        shown(b, there, mine, out -> Likeness.draw(beast, beast, null, pt, ps, out, light));
    }

    private static void fire(IllusionScene e, PoseStack ps, SceneBuffers b, WaterMesh.View view, boolean mine, float there, float age) {
        float half = MirageForm.FIRE.half();
        int reach = Mth.ceil(half);
        Grounds ground = Grounds.of(e, reach);
        BlockState fire = Blocks.FIRE.defaultBlockState();
        for (int j = 0; j < ground.n; j++) {
            for (int i = 0; i < ground.n; i++) {
                float x = (float) (ground.x0 + i - e.getX()), z = (float) (ground.z0 + j - e.getZ()), y = ground.high(i, j);
                float far = Mth.sqrt((x + .5f) * (x + .5f) + (z + .5f) * (z + .5f)) / half, h = BossMesh.hash(ground.x0 + i + (ground.z0 + j) * 911);
                if (Float.isNaN(y) || far > .75f + .3f * h) {
                    continue;
                }
                shown(b, part(there, Math.min(1, far)), mine, out -> {
                    ps.pushPose();
                    ps.translate(x, y, z);
                    // Higher in the middle
                    ps.scale(1, 1.15f + .9f * (1 - Math.min(1, far)) + .3f * h, 1);
                    block(fire, ps, out, FULL);
                    ps.popPose();
                });
            }
        }
        VertexConsumer glow = BossMesh.light(b, BossMesh.GLOW), ember = BossMesh.light(b, BossMesh.EMBER), smoke = BossMesh.see(b, BossMesh.SMOKE);
        BossMesh.pool(glow, ps.last(), 0, .08f, 0, half * 3.4f, 0, BossMesh.glow(0xFF7A22, .32f * there), FULL);
        for (int i = 0; i < 26; i++) {
            float t = (age * (.012f + .008f * BossMesh.hash(i * 3)) + BossMesh.hash(i * 5)) % 1, a = i * 2.4f + t * 1.2f, r = half * .8f * Mth.sqrt(BossMesh.hash(i * 11)) * (1 + .3f * t);
            if (i < 14) {
                WaterMesh.puff(smoke, ps, view, Mth.cos(a) * r, 1.4f + 4.2f * t, Mth.sin(a) * r, 1.1f + 2.1f * t, i + t, i, BossMesh.argb(0x2A2622, there * .42f * Mth.sin(t * Mth.PI)), FULL);
            } else {
                WaterMesh.puff(ember, ps, view, Mth.cos(a) * r, .6f + 3.6f * t, Mth.sin(a) * r, .12f, i, -1, BossMesh.glow(0xFFB347, there * (1 - t)), FULL);
            }
        }
    }

    /** What the block of a wall at (along, up) is: as old walls are. */
    private static BlockState stone(int along, int up, int seed) {
        float h = BossMesh.hash(along * 57 + up * 131 + seed);
        if (up == 3 && Math.floorMod(along, 4) == 0) {
            return Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
        }
        Block block = h < .62f ? Blocks.STONE_BRICKS : h < .8f ? Blocks.CRACKED_STONE_BRICKS : Blocks.MOSSY_STONE_BRICKS;
        return block.defaultBlockState();
    }

    private static void wall(IllusionScene e, PoseStack ps, SceneBuffers b, boolean mine, float there) {
        int half = Mth.floor(MirageForm.WALL.half()), high = 5;
        Vec3 way = e.facing();
        // Block upon block, as if it had always been there: along x, or along z
        boolean alongX = Math.abs(way.z) >= Math.abs(way.x);
        Grounds ground = Grounds.of(e, half);
        for (int a = -half; a <= half; a++) {
            int i = alongX ? a + half : half, j = alongX ? half : a + half;
            float y0 = ground.high(i, j);
            if (Float.isNaN(y0)) {
                y0 = 0;
            }
            for (int up = 0; up < high; up++) {
                float x = (float) (ground.x0 + i - e.getX()), y = y0 + up, z = (float) (ground.z0 + j - e.getZ());
                BlockState state = stone(a, up, e.getId());
                // Lit as what stands before it is
                int light = lightAt(e.level(), ground.x0 + i + .5, e.getY() + y + .5, ground.z0 + j + .5);
                shown(b, part(there, (up + BossMesh.hash(a * 17 + up)) / (high + 1)), mine, out -> {
                    ps.pushPose();
                    ps.translate(x, y, z);
                    block(state, ps, out, light);
                    ps.popPose();
                });
            }
        }
    }

    private static void chasm(IllusionScene e, PoseStack ps, SceneBuffers b, boolean mine, float there) {
        int reach = Mth.ceil(CHASM), wide = 4;
        Vec3 way = e.facing();
        // It lies across the way
        boolean alongX = Math.abs(way.z) >= Math.abs(way.x);
        Grounds ground = Grounds.of(e, reach);
        // The bits of its coming are its own: it opens
        int look = IllusionLook.look(CHASM / 16, (e.getId() * 37 & 255) / 255f, 0, there * there * (3 - 2 * there));
        VertexConsumer pit = IllusionLook.pit(b);
        PoseStack.Pose p = ps.last();
        for (int j = 0; j < ground.n; j++) {
            for (int i = 0; i < ground.n; i++) {
                int u = i - reach, v = j - reach;
                float y = ground.high(i, j) + .006f;
                if (Float.isNaN(y) || Math.abs(alongX ? v : u) > wide) {
                    continue;
                }
                float x = (float) (ground.x0 + i - e.getX()), z = (float) (ground.z0 + j - e.getZ());
                int light = lightAt(e.level(), ground.x0 + i + .5, e.getY() + y + .5, ground.z0 + j + .5);
                float ny = alongX ? 1 : 0, nz = alongX ? 0 : 1;
                for (int c = 0; c < 4; c++) {
                    int cu = c == 2 || c == 3 ? 1 : 0, cv = c == 1 || c == 2 ? 1 : 0;
                    RenderHelper.vertex(pit, p, x + cu, y, z + cv, alongX ? u + cu : v + cv, alongX ? v + cv : u + cu, look, light, 0, ny, nz);
                }
            }
        }
        if (mine) {
            letters(b, p, new Vector3f(0, .08f, 0), CHASM + .6f, .3f, e.age(0) * .004f, GOLD, .35f * there);
        }
    }

    // ---------------------------------------------------------------- another face

    /** The face one takes, coming over one's own (or leaving it). */
    private static void settling(IllusionScene e, PoseStack ps, SceneBuffers b, float pt, int light) {
        LivingEntity body = e.caster();
        float k = e.there(pt, IllusionClient.SETTLES);
        if (body == null || k >= 1 || k <= .01f || body == Minecraft.getInstance().getCameraEntity() && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
            return;
        }
        Likeness like = Likeness.of(body, e);
        if (like == null) {
            return;
        }
        Vec3 to = body.getPosition(pt).subtract(e.getPosition(pt));
        ps.pushPose();
        ps.translate(to.x, to.y, to.z);
        like.draw(pt, ps, new Ghosts(b, IllusionLook.look(.6f, 0, .4f, k), false), light);
        // A band of letters passes down over them as it comes, up as it goes
        float high = like.as().getBbHeight(), y = high * (1 - k);
        letters(b, ps.last(), new Vector3f(0, y, 0), like.as().getBbWidth() * .5f + .45f, .22f, e.age(pt) * .12f, GOLD, 1.3f * Mth.sin(k * Mth.PI));
        ps.popPose();
    }

    // ---------------------------------------------------------------- another place

    private static void reality(IllusionScene e, PoseStack ps, SceneBuffers b, WaterMesh.View view, float pt) {
        float there = Mth.clamp(e.there(pt, 26), 0, 1), r = e.size();
        if (there <= .004f) {
            return;
        }
        PoseStack.Pose p = ps.last();
        Vector3f eye = view.eye();
        // Where one looks from is told to the shader to the letter: it works out all one sees from it
        int high = Mth.clamp(Math.round((eye.y + 128) / 256 * 65535), 0, 65535), place = Mth.clamp(e.form(), 0, IllusionScene.PLACES - 1);
        int dome = Mth.clamp(Math.round(there * 255), 0, 255) << 24 | place * 64 + Mth.clamp(Math.round(r * 2), 1, 63) << 16 | high;
        VertexConsumer c = IllusionLook.reality(b);
        int segs = 48, rings = 26;
        float low = -.55f;
        for (int j = 0; j < rings; j++) {
            float a0 = low + (Mth.HALF_PI - low) * j / rings, a1 = low + (Mth.HALF_PI - low) * (j + 1) / rings;
            for (int i = 0; i < segs; i++) {
                float o0 = i * Mth.TWO_PI / segs, o1 = (i + 1) * Mth.TWO_PI / segs;
                on(c, p, r, a0, o0, eye, dome);
                on(c, p, r, a0, o1, eye, dome);
                on(c, p, r, a1, o1, eye, dome);
                on(c, p, r, a1, o0, eye, dome);
            }
        }
        if (eye.length() < r) {
            floor(e, p, IllusionLook.floor(b), r, IllusionLook.look(place / 2f, r / 32, 0, there));
        }
        letters(b, p, new Vector3f(0, .1f, 0), r + .35f, .5f, e.age(pt) * .006f, GOLD, .8f * there);
    }

    private static void on(VertexConsumer c, PoseStack.Pose p, float r, float lat, float lon, Vector3f eye, int argb) {
        float x = Mth.cos(lat) * Mth.cos(lon), y = Mth.sin(lat), z = Mth.cos(lat) * Mth.sin(lon);
        RenderHelper.vertex(c, p, x * r, y * r, z * r, eye.x, eye.z, argb, FULL, x, y, z);
    }

    /** The ground of the false place over the true one, up and down its steps. */
    private static void floor(IllusionScene e, PoseStack.Pose p, VertexConsumer c, float r, int argb) {
        Grounds ground = Grounds.of(e, Mth.ceil(r));
        float up = .012f;
        for (int j = 0; j < ground.n; j++) {
            for (int i = 0; i < ground.n; i++) {
                float h = ground.high(i, j), x = (float) (ground.x0 + i - e.getX()), z = (float) (ground.z0 + j - e.getZ());
                if (Float.isNaN(h) || (x + .5f) * (x + .5f) + (z + .5f) * (z + .5f) > (r + 1) * (r + 1)) {
                    continue;
                }
                float y = h + up;
                flat(c, p, x, y, z, argb);
                flat(c, p, x, y, z + 1, argb);
                flat(c, p, x + 1, y, z + 1, argb);
                flat(c, p, x + 1, y, z, argb);
                side(c, p, ground.high(i - 1, j), y, x - up, z, x - up, z + 1, argb);
                side(c, p, ground.high(i + 1, j), y, x + 1 + up, z + 1, x + 1 + up, z, argb);
                side(c, p, ground.high(i, j - 1), y, x + 1, z - up, x, z - up, argb);
                side(c, p, ground.high(i, j + 1), y, x, z + 1 + up, x + 1, z + 1 + up, argb);
            }
        }
    }

    private static void flat(VertexConsumer c, PoseStack.Pose p, float x, float y, float z, int argb) {
        RenderHelper.vertex(c, p, x, y, z, x, z, argb, FULL, 0, 1, 0);
    }

    /** A step down to the next column, from (x0, z0) to (x1, z1). Its marble runs on from the ground above. */
    private static void side(VertexConsumer c, PoseStack.Pose p, float next, float y, float x0, float z0, float x1, float z1, int argb) {
        if (Float.isNaN(next) || next >= y - .05f) {
            return;
        }
        float nx = z1 - z0, nz = x0 - x1, d = y - next;
        RenderHelper.vertex(c, p, x0, y, z0, x0, z0, argb, FULL, nx, 0, nz);
        RenderHelper.vertex(c, p, x0, next, z0, x0 - nx * d, z0 - nz * d, argb, FULL, nx, 0, nz);
        RenderHelper.vertex(c, p, x1, next, z1, x1 - nx * d, z1 - nz * d, argb, FULL, nx, 0, nz);
        RenderHelper.vertex(c, p, x1, y, z1, x1, z1, argb, FULL, nx, 0, nz);
    }

    // ---------------------------------------------------------------- letters of light

    /** A ring of letters round {@code at}, flat: {@code r} from its middle, {@code wide} across. */
    private static void letters(MultiBufferSource b, PoseStack.Pose p, Vector3f at, float r, float wide, float turn, int rgb, float k) {
        letters(b, p, at, X, Z, r, wide, turn, rgb, k);
    }

    private static void letters(MultiBufferSource b, PoseStack.Pose p, Vector3f at, Vector3f u, Vector3f v, float r, float wide, float turn, int rgb, float k) {
        if (k < .01f || r < .05f) {
            return;
        }
        int argb = BossMesh.glow(rgb, Math.min(1, k)), segs = Mth.clamp((int) (r * 9), 24, 128);
        // Its letters as wide as they are high: sixteen of them on the picture
        float tiles = Math.max(1, Math.round(Mth.TWO_PI * r / (wide * 8)));
        BossMesh.annulus(BossMesh.light(b, LETTERS), p, at, u, v, Math.max(.01f, r - wide * .5f), r + wide * .5f, segs, tiles, turn, 0, argb, argb, FULL, true);
    }

    private static void warp(IllusionScene e, PoseStack ps, SceneBuffers b, WaterMesh.View view, float age) {
        PoseStack.Pose p = ps.last();
        VertexConsumer wave = BossMesh.light(b, WAVE);
        for (int i = 0; i < 4; i++) {
            float t = Mth.clamp((age - i * 3) / 17, 0, 1), k = Mth.sin(t * Mth.PI), r = e.size() * (1 - (1 - t) * (1 - t));
            if (k < .02f) {
                continue;
            }
            int argb = BossMesh.glow(i % 2 == 0 ? EMERALD : GOLD, .75f * k);
            float y = .12f + .55f * i + .25f * Mth.sin(age * .4f + i * 2);
            BossMesh.annulus(wave, p, new Vector3f(0, y, 0), X, Z, Math.max(.05f, r - .9f), r + .2f, 72, 6, i + age * .02f, 0, argb, argb, FULL, true);
        }
        float t = Mth.clamp(age / 18, 0, 1);
        letters(b, p, new Vector3f(0, .1f, 0), e.size() * (1 - (1 - t) * (1 - t)), .7f, age * .03f, EMERALD, 1.1f * Mth.sin(t * Mth.PI));
        if (age < 8) {
            WaterMesh.puff(BossMesh.light(b, BossMesh.GLOW), ps, view, 0, 1.1f, 0, 1.5f + age * .7f, 0, -1, BossMesh.glow(EMERALD, .8f * (1 - age / 8)), FULL);
        }
    }

    /** For its caster alone: where the sound they made is heard. */
    private static void heard(IllusionScene e, PoseStack ps, SceneBuffers b, WaterMesh.View view, float pt) {
        PoseStack.Pose p = ps.last();
        Vector3f right = view.camera().transform(new Vector3f(1, 0, 0)), up = view.camera().transform(new Vector3f(0, 1, 0)), at = new Vector3f(0, 1.2f, 0);
        float since = e.sinceFlash(pt);
        VertexConsumer wave = BossMesh.light(b, WAVE);
        for (int i = 0; i < 3; i++) {
            float t = (since - i * 3) / 14;
            if (t <= 0 || t >= 1) {
                continue;
            }
            int argb = BossMesh.glow(GOLD, .8f * (1 - t));
            float r = .2f + 1.5f * t;
            BossMesh.annulus(wave, p, at, right, up, Math.max(.01f, r - .22f), r + .06f, 36, 4, 0, 0, argb, argb, FULL, true);
        }
        WaterMesh.puff(BossMesh.light(b, BossMesh.MOTE), ps, view, 0, 1.2f, 0, .3f, 0, -1, BossMesh.glow(EMERALD, .8f * e.there(pt, 5)), FULL);
    }

    /** For its caster alone: a closed eye over whoever does not notice them. */
    private static void unnoticed(IllusionScene e, PoseStack ps, SceneBuffers b, WaterMesh.View view, float age, float pt) {
        LivingEntity target = e.target();
        float k = e.there(pt, 8);
        if (target == null || k < .02f) {
            return;
        }
        Vec3 to = target.getPosition(pt).subtract(e.getPosition(pt)).add(IllusionClient.astray(target, pt));
        Vector3f at = new Vector3f((float) to.x, (float) to.y + target.getBbHeight() + .62f + .05f * Mth.sin(age * .1f), (float) to.z);
        Vector3f right = view.camera().transform(new Vector3f(1, 0, 0)), up = view.camera().transform(new Vector3f(0, 1, 0));
        BossMesh.plate(BossMesh.light(b, EYE), ps.last(), at, right, up, .85f + .4f * (1 - k), BossMesh.glow(0xFFFFFF, .95f * k), FULL);
    }

    /** Master of Illusions: the great ring, high over all of them. */
    private static void ring(IllusionScene e, PoseStack ps, SceneBuffers b, WaterMesh.View view, float age, float pt) {
        float there = e.there(pt, 22), open = 1 - (1 - there) * (1 - there) * (1 - there), r = e.size();
        if (there < .01f) {
            return;
        }
        ps.pushPose();
        ps.translate(0, IllusionScene.RING_HIGH, 0);
        PoseStack.Pose p = ps.last();
        Vector3f o = new Vector3f();
        // It leans a little one way then the other, as it turns
        Vector3f u = new Vector3f(1, .05f * Mth.sin(age * .021f), 0).normalize(), v = new Vector3f(0, .05f * Mth.cos(age * .017f), 1).normalize();
        float beat = .86f + .14f * Mth.sin(age * .12f);
        letters(b, p, o, u, v, r * open, 2.5f * open, age * .0045f, EMERALD, 1.25f * there * beat);
        letters(b, p, new Vector3f(0, .5f, 0), u, v, r * .80f * open, 1.35f * open, -age * .008f, GOLD, there);
        letters(b, p, new Vector3f(0, 1.0f, 0), u, v, r * .62f * open, .9f * open, age * .013f, EMERALD, there);
        int seal = BossMesh.glow(GOLD, .85f * there * beat), haze = BossMesh.glow(EMERALD, .30f * there);
        float s = r * .98f * open, a = -age * .006f, c = Mth.cos(a), n = Mth.sin(a);
        Vector3f su = new Vector3f(u).mul(c).add(new Vector3f(v).mul(n)), sv = new Vector3f(v).mul(c).sub(new Vector3f(u).mul(n));
        BossMesh.plate(BossMesh.light(b, RING), p, new Vector3f(0, 1.4f, 0), su, sv, s, seal, FULL);
        BossMesh.plate(BossMesh.light(b, BossMesh.GLOW), p, new Vector3f(0, -.1f, 0), u, v, r * 2.9f * open, haze, FULL);
        // Its light falls in long threads
        VertexConsumer beam = BossMesh.light(b, BossMesh.BEAM), mote = BossMesh.light(b, BossMesh.MOTE);
        int threads = 40;
        for (int i = 0; i < threads; i++) {
            float at = i * Mth.TWO_PI / threads + age * .0045f, x = Mth.cos(at) * r * open, z = Mth.sin(at) * r * open;
            float k = there * (.16f + .16f * Mth.sin(age * .05f + i * 2.3f)), long1 = 3 + 5 * BossMesh.hash(i * 7);
            Vector3f side = new Vector3f(-Mth.sin(at), 0, Mth.cos(at)).mul(.30f);
            BossMesh.quad2(beam, p, new Vector3f(x, 0, z).sub(side), new Vector3f(x, 0, z).add(side), new Vector3f(x, -long1, z).add(side), new Vector3f(x, -long1, z).sub(side),
                    0, 0, 1, 0, 1, 1, 0, 1, BossMesh.glow(i % 3 == 0 ? GOLD : EMERALD, k), 0, FULL);
            // And falls, in motes
            float t = (age * .011f + BossMesh.hash(i * 13)) % 1, mr = r * Mth.sqrt(BossMesh.hash(i * 29));
            float ma = i * 2.4f + t * .7f;
            WaterMesh.puff(mote, ps, new WaterMesh.View(view.camera(), new Vector3f(view.eye()).sub(0, IllusionScene.RING_HIGH, 0)), Mth.cos(ma) * mr, -IllusionScene.RING_HIGH * t, Mth.sin(ma) * mr,
                    .16f, 0, -1, BossMesh.glow(i % 2 == 0 ? GOLD : PALE, there * Mth.sin(t * Mth.PI)), FULL);
        }
        ps.popPose();
        letters(b, ps.last(), new Vector3f(0, .08f, 0), r * open, .6f, -age * .0045f, EMERALD, .55f * there);
    }

    /** Splinters of light, that fly off and go out. */
    private static void shards(IllusionScene e, PoseStack ps, SceneBuffers b, WaterMesh.View view, float age) {
        float t = age / 18, size = e.size();
        if (t >= 1) {
            return;
        }
        PoseStack.Pose p = ps.last();
        VertexConsumer c = BossMesh.light(b, SHARD);
        int seed = e.getId() * 977;
        for (int i = 0; i < 30; i++) {
            float a = i * 2.39996f, y = 1 - 2 * (i + .5f) / 30, s = Mth.sqrt(1 - y * y), speed = size * (.9f + 1.6f * BossMesh.hash(seed + i));
            float out = 1 - (1 - t) * (1 - t);
            Vector3f at = new Vector3f(Mth.cos(a) * s * .35f * size, y * .85f * size, Mth.sin(a) * s * .35f * size).add(new Vector3f(Mth.cos(a) * s, y * .5f, Mth.sin(a) * s).mul(speed * out))
                    .sub(0, 1.3f * t * t, 0);
            float spin = a * 3 + age * (.25f + .3f * BossMesh.hash(seed + i * 3));
            Vector3f u = new Vector3f(Mth.cos(spin), Mth.sin(spin * .7f), Mth.sin(spin)).normalize(), v = BossMesh.across(u);
            float big = size * (.16f + .22f * BossMesh.hash(seed + i * 5)) * (1 - .5f * t);
            BossMesh.plate(c, p, at, u, v, big, BossMesh.glow(i % 3 == 0 ? GOLD : i % 3 == 1 ? EMERALD : PALE, 1 - t), FULL);
        }
        if (age < 7) {
            WaterMesh.puff(BossMesh.light(b, BossMesh.GLOW), ps, view, 0, 0, 0, size * (1.6f + .25f * age), 0, -1, BossMesh.glow(EMERALD, .9f * (1 - age / 7)), FULL);
        }
    }
}
