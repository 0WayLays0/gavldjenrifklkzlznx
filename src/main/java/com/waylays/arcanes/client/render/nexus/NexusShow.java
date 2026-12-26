package com.waylays.arcanes.client.render.nexus;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.math.Axis;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.pack.PackDraws;
import com.waylays.arcanes.entity.KindScene;
import com.waylays.arcanes.entity.nexus.NexusScene;
import com.waylays.arcanes.network.NexusPackets;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.rp.mixin.CameraAccessor;
import com.waylays.arcanes.spells.SpellUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;

/**
 * Shows the film of the Nexus ({@link NexusScene}) on this client: looks the place over when it begins, keeps its time, plays its sound; takes the camera and the screen of whoever plays it (and of
 * those they share it with), while the others see it all from where they stand; puts out the light of the place and lights it by the Nexus (shaders/post/nexus_dark); draws the rest over it
 * ({@link NexusArt}). What it is that is seen, and when, is {@link Film}'s.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class NexusShow {
    private static final int HOLD = 24;

    private static NexusScene scene;
    private static Place place;
    private static SoundInstance track;
    /** Ticks into it, by this client's own clock (the sound's); how long they have asked to leave; how long since it ended. */
    private static int clock, asks, over = 1000;
    private static boolean films, left;
    private static CameraType before;
    private static PostChain chain;
    private static RenderTarget depth;
    private static MultiBufferSource.BufferSource buffers;
    private static int width, height;
    private static boolean failed;

    private NexusShow() {}

    // ---------------------------------------------------------------- its time

    private static float now(float pt) {
        return (clock + pt) / 20f;
    }

    /** Whether this client's own screen is the film's. */
    private static boolean filming() {
        return scene != null && films && !left;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            stop(mc);
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        over++;
        if (scene == null) {
            List<NexusScene> all = KindScene.all(NexusScene.class, mc.level, s -> s.distanceTo(mc.player) < NexusScene.SEEN && s.caster() != null && s.age(0) < NexusScene.LIFE - 20);
            if (!all.isEmpty()) {
                start(mc, all.get(0));
            }
            return;
        }
        clock++;
        if (scene.isRemoved() || clock >= Film.LONG * 20 || scene.level() != mc.level || scene.distanceTo(mc.player) > NexusScene.SEEN * 1.5) {
            stop(mc);
            return;
        }
        // The game's own clock leads, if this one has strayed far (the sound does not follow: it is only heard so)
        if (Math.abs(clock - scene.age(0)) > 15) {
            clock = (int) scene.age(0);
        }
        if (HOLES.isEmpty() && place != null && now(0) > Film.LOOSE - 2 && now(0) < Film.LOOSE && clock % 10 == 0) {
            // (only now: the ground is as it is by then, and all of it is there)
            stones(mc, scene, place);
        }
        dig(mc, now(0), false);
        films = scene.casterId() == mc.player.getId() || scene.films(mc.player);
        if (filming()) {
            if (before == null) {
                before = mc.options.getCameraType();
            }
            if (mc.options.getCameraType() != CameraType.THIRD_PERSON_BACK) {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            asks = mc.options.keyShift.isDown() && mc.screen == null && clock > 30 ? asks + 1 : 0;
            if (asks >= HOLD) {
                left = true;
                PacketDistributor.sendToServer(new NexusPackets.Leave());
            }
        }
        if (!filming()) {
            free(mc);
        }
        if (clock % 20 == 0) {
            mc.getMusicManager().stopPlaying();
        }
    }

    private static void start(Minecraft mc, NexusScene s) {
        scene = s;
        clock = (int) s.age(0);
        asks = 0;
        left = false;
        films = s.casterId() == mc.player.getId() || s.films(mc.player);
        place = survey(mc, s);
        mc.getMusicManager().stopPlaying();
        if (clock < 30) {
            float near = films ? 1 : Mth.clamp(1.25f - (float) s.distanceTo(mc.player) / 48, 0, 1);
            if (near > .02f) {
                track = new SimpleSoundInstance(ModSounds.NEXUS_FILM.get().getLocation(), SoundSource.PLAYERS, near, 1, SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true);
                mc.getSoundManager().play(track);
            }
        }
    }

    private static void free(Minecraft mc) {
        if (before != null) {
            mc.options.setCameraType(before);
            before = null;
        }
    }

    private static void stop(Minecraft mc) {
        if (scene == null) {
            return;
        }
        if (filming() || left) {
            over = 0;
        }
        if (mc.level != null && mc.level == scene.level()) {
            dig(mc, 0, true);
        }
        HOLES.clear();
        if (track != null && clock < Film.LONG * 20 - 20) {
            mc.getSoundManager().stop(track);
        }
        track = null;
        scene = null;
        place = null;
        films = left = false;
        free(mc);
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        stop(Minecraft.getInstance());
        over = 1000;
    }

    // ---------------------------------------------------------------- the place

    /** From the film's measures to the world's, and back: turned so that whoever plays it comes from where they stood. */
    private static float turn(NexusScene s) {
        Vec3 on = s.aim();
        return (float) Mth.atan2(-on.x, -on.z);
    }

    private static Vec3 world(NexusScene s, float x, float y, float z) {
        float a = turn(s), c = Mth.cos(a), n = Mth.sin(a);
        return new Vec3(s.getX() + x * c + z * n, s.getY() + y, s.getZ() - x * n + z * c);
    }

    private static Vector3f film(NexusScene s, Vec3 at) {
        float a = turn(s), c = Mth.cos(a), n = Mth.sin(a), x = (float) (at.x - s.getX()), z = (float) (at.z - s.getZ());
        return new Vector3f(x * c - z * n, (float) (at.y - s.getY()), x * n + z * c);
    }

    private static BlockHitResult clip(Minecraft mc, Vec3 from, Vec3 to, ClipContext.Block what) {
        return mc.level.clip(new ClipContext(from, to, what, ClipContext.Fluid.NONE, mc.player));
    }

    /** Looks the place over: its ground, its walls, its ceiling, its light, and which of its blocks are to come off. */
    private static Place survey(Minecraft mc, NexusScene s) {
        Place p = new Place();
        Level level = mc.level;
        p.start = s.size();
        for (int x = -Place.HALF; x <= Place.HALF; x++) {
            for (int z = -Place.HALF; z <= Place.HALF; z++) {
                Vec3 at = world(s, x, .6f, z), g = SpellUtil.groundAt(level, at, 5, 1);
                float h = (float) (g.y - s.getY());
                p.ground[Place.cell(x, z)] = g.y == at.y || Math.abs(h) > 4.5f ? 0 : h;
            }
        }
        Vec3 up = world(s, 0, 4.5f, 4);
        BlockHitResult roof = clip(mc, up, up.add(0, 24, 0), ClipContext.Block.COLLIDER);
        p.ceiling = roof.getType() == HitResult.Type.BLOCK ? Math.max(5.5f, (float) (roof.getLocation().y - s.getY())) : 15;
        BlockPos here = BlockPos.containing(world(s, 0, 1.5f, p.start - 1));
        int light = Math.max(level.getBrightness(LightLayer.BLOCK, here), level.getBrightness(LightLayer.SKY, here) - level.getSkyDarken());
        p.day = Mth.clamp(LightTexture.getBrightness(level.dimensionType(), light) * 1.05f + .06f, .12f, 1);
        return p;
    }

    /** Blocks of the ground that leave it together: what is drawn of them, and where they are missing from meanwhile. */
    private record Hole(Place.Stone stone, List<BlockPos> cells, List<BlockState> were, boolean[] open) {}

    private static final List<Hole> HOLES = new ArrayList<>();

    /** Which blocks of the ground round about are to rise: a few, most of them alone. */
    private static void stones(Minecraft mc, NexusScene s, Place p) {
        HOLES.clear();
        p.stones.clear();
        List<BlockPos> from = new ArrayList<>();
        BlockPos mid = BlockPos.containing(world(s, 0, 0, 3));
        List<LivingEntity> near = mc.level.getEntitiesOfClass(LivingEntity.class, new AABB(mid).inflate(12));
        for (BlockPos q : BlockPos.betweenClosed(mid.offset(-9, -3, -9), mid.offset(9, 2, 9))) {
            if (!loose(mc, q) || !mc.level.getBlockState(q.above()).isAir()) {
                continue;
            }
            Vector3f at = film(s, Vec3.atCenterOf(q));
            float r = Mth.sqrt(at.x * at.x + (at.z - 3) * (at.z - 3));
            // (none under anyone, nor under the Nexus, nor where they are to stand)
            if (r < 9 && (Math.abs(at.x) > 1.4f || at.z > 8.5f) && near.stream().noneMatch(e -> e.distanceToSqr(Vec3.atCenterOf(q)) < 5)) {
                from.add(q.immutable());
            }
        }
        int all = from.size();
        RandomSource random = RandomSource.create(s.seed());
        for (int i = 0; i < 9 && !from.isEmpty(); i++) {
            BlockPos q = from.remove(random.nextInt(from.size()));
            List<BlockPos> cells = new ArrayList<>(List.of(q));
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if (cells.size() < 2 && random.nextFloat() < .12f && from.remove(q.relative(d))) {
                    cells.add(q.relative(d));
                }
            }
            if (random.nextFloat() < .20f && loose(mc, q.below())) {
                cells.add(q.below());
            }
            Place.Stone stone = new Place.Stone();
            stone.seed = random.nextFloat() * 900 + 1;
            stone.home.set(film(s, Vec3.atCenterOf(q)));
            stone.picture = TextureAtlas.LOCATION_BLOCKS;
            List<BlockState> were = new ArrayList<>();
            for (BlockPos c : cells) {
                faces(mc, s, c, stone);
                were.add(mc.level.getBlockState(c));
            }
            if (!stone.faces.isEmpty()) {
                p.stones.add(stone);
                HOLES.add(new Hole(stone, cells, were, new boolean[1]));
            }
        }
        ArcanesOublies.LOGGER.info("[Nexus] {} pieces of the ground are to rise, of {} blocks that could, about {}", HOLES.size(), all, mid);
    }

    /** Whether the block at {@code q} can come out of the ground whole. */
    private static boolean loose(Minecraft mc, BlockPos q) {
        BlockState b = mc.level.getBlockState(q);
        return !b.isAir() && b.getRenderShape() == RenderShape.MODEL && !b.hasBlockEntity() && b.isSolidRender(mc.level, q);
    }

    /**
     * Where they are out of the ground there is a hole, and when they are home there is none. Only as this client sees it: nothing is taken from the world itself, and whatever happens to the server
     * or to the film, all is as it was.
     */
    private static void dig(Minecraft mc, float t, boolean over) {
        for (Hole h : HOLES) {
            boolean open = !over && t >= Ruin.leaves(h.stone.seed) && t < Ruin.home(h.stone.seed);
            if (open == h.open[0]) {
                continue;
            }
            h.open[0] = open;
            for (int i = 0; i < h.cells.size(); i++) {
                BlockPos q = h.cells.get(i);
                // (whoever builds there meanwhile keeps what they have built)
                if (open ? mc.level.getBlockState(q) == h.were.get(i) : mc.level.getBlockState(q).isAir()) {
                    mc.level.setBlock(q, open ? Blocks.AIR.defaultBlockState() : h.were.get(i), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
        if (over) {
            HOLES.clear();
        }
    }

    /** The faces of the block at {@code q}, as the game draws them, turned to the film's measures. */
    private static void faces(Minecraft mc, NexusScene s, BlockPos q, Place.Stone stone) {
        BlockState b = mc.level.getBlockState(q);
        BakedModel model = mc.getBlockRenderer().getBlockModel(b);
        float a = turn(s), c = Mth.cos(a), n = Mth.sin(a);
        Vector3f off = film(s, Vec3.atCenterOf(q)).sub(stone.home);
        for (int d = 0; d <= 6; d++) {
            Direction side = d == 6 ? null : Direction.from3DDataValue(d);
            for (BakedQuad quad : model.getQuads(b, side, RandomSource.create(42), ModelData.EMPTY, null)) {
                int[] v = quad.getVertices();
                float[] f = new float[23];
                for (int i = 0; i < 4; i++) {
                    float x = Float.intBitsToFloat(v[i * 8]) - .5f, y = Float.intBitsToFloat(v[i * 8 + 1]) - .5f, z = Float.intBitsToFloat(v[i * 8 + 2]) - .5f;
                    f[i * 5] = x * c - z * n + off.x;
                    f[i * 5 + 1] = y + off.y;
                    f[i * 5 + 2] = x * n + z * c + off.z;
                    f[i * 5 + 3] = Float.intBitsToFloat(v[i * 8 + 4]);
                    f[i * 5 + 4] = Float.intBitsToFloat(v[i * 8 + 5]);
                }
                Direction to = quad.getDirection();
                f[20] = to.getStepX() * c - to.getStepZ() * n;
                f[21] = to.getStepY();
                f[22] = to.getStepX() * n + to.getStepZ() * c;
                stone.faces.add(f);
                stone.tints.add(0xFF000000 | (quad.isTinted() ? mc.getBlockColors().getColor(b, mc.level, q, quad.getTintIndex()) : 0xFFFFFF));
            }
        }
    }

    // ---------------------------------------------------------------- the eye

    /** Where the eye of the film is now, kept on this side of the walls. */
    private static Vec3[] eye(Minecraft mc, float t) {
        Film.Eye e = Film.eye(t);
        if (Visions.at(t) >= 0) {
            // (what is seen then is nowhere: there are no walls to keep clear of)
            return new Vec3[]{world(scene, e.at.x, e.at.y, e.at.z), world(scene, e.to.x, e.to.y, e.to.z)};
        }
        float g = place.ground(e.at.x, e.at.z);
        // (what is taken from low is as low over the ground there)
        Vec3 at = world(scene, e.at.x, e.at.y < 2 ? e.at.y + g : Math.max(e.at.y, g + .4f), e.at.z), to = world(scene, e.to.x, e.to.y, e.to.z), from = to;
        if (!mc.level.getBlockState(BlockPos.containing(to)).getCollisionShape(mc.level, BlockPos.containing(to)).isEmpty()) {
            float[] p = Film.body(t, place.start);
            from = world(scene, p[Film.X], p[Film.Y] + 1.5f + place.ground(p[Film.X], p[Film.Z]), p[Film.Z]);
        }
        BlockHitResult hit = clip(mc, from, at, ClipContext.Block.VISUAL);
        if (hit.getType() == HitResult.Type.BLOCK) {
            double far = hit.getLocation().distanceTo(from);
            at = from.add(at.subtract(from).normalize().scale(Math.max(.4, far - .35)));
        }
        return new Vec3[]{at, to};
    }

    /** From the mixin, at the end of the game's camera setup. */
    public static void film(Camera camera, float pt) {
        Minecraft mc = Minecraft.getInstance();
        if (!filming() || place == null || mc.level == null) {
            return;
        }
        Vec3[] e = eye(mc, Film.seen(now(pt)));
        Vec3 on = e[1].subtract(e[0]);
        CameraAccessor set = (CameraAccessor) camera;
        set.arcanes$setRotation((float) Math.toDegrees(Mth.atan2(-on.x, on.z)), Mth.clamp((float) Math.toDegrees(-Mth.atan2(on.y, on.horizontalDistance())), -89, 89));
        set.arcanes$setPosition(e[0]);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void leans(ViewportEvent.ComputeCameraAngles event) {
        if (filming()) {
            event.setRoll((float) Math.toDegrees(Film.eye(Film.seen(now((float) event.getPartialTick()))).roll));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void widens(ViewportEvent.ComputeFov event) {
        if (filming()) {
            event.setFOV(Film.eye(Film.seen(now((float) event.getPartialTick()))).fov);
        }
    }

    // ---------------------------------------------------------------- what they may do meanwhile

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void still(MovementInputUpdateEvent event) {
        if (scene != null && (filming() || scene.casterId() == event.getEntity().getId())) {
            var in = event.getInput();
            in.leftImpulse = in.forwardImpulse = 0;
            in.up = in.down = in.left = in.right = in.jumping = in.shiftKeyDown = false;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void click(InputEvent.InteractionKeyMappingTriggered event) {
        if (filming()) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void hand(RenderHandEvent event) {
        if (filming()) {
            event.setCanceled(true);
        }
    }

    /** Whoever plays it is drawn by the film, not where they stand. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void body(RenderLivingEvent.Pre<?, ?> event) {
        if (scene != null && event.getEntity().getId() == scene.casterId()) {
            event.setCanceled(true);
        }
    }

    // ---------------------------------------------------------------- the picture

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void draw(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || scene == null || place == null || failed || mc.level == null || mc.player == null) {
            return;
        }
        float pt = mc.getTimer().getGameTimeDeltaPartialTick(false), t = Film.seen(now(pt));
        Vec3 cam = event.getCamera().getPosition();
        Vector3f eye = film(scene, cam), look = event.getCamera().getLookVector(), to = film(scene, cam.add(look.x * 6, look.y * 6, look.z * 6));
        if (filming()) {
            Film.Eye e = Film.eye(t);
            to.set(e.to);
        }
        PoseStack ps = new PoseStack();
        ps.translate(scene.getX() - cam.x, scene.getY() - cam.y, scene.getZ() - cam.z);
        ps.mulPose(Axis.YP.rotation(turn(scene)));
        // The film's own measures are from the Nexus: the eye is where the camera is, whatever it was asked
        SceneBuffers all = SceneBuffers.begin();
        Stage s = new Stage(ps, all, place, t, eye, to);
        float near = filming() ? 1 : Mth.clamp(1.6f - (float) cam.distanceTo(scene.position()) / 40, 0, 1);
        RenderTarget main = mc.getMainRenderTarget();
        boolean elsewhere = filming() && Visions.at(t) >= 0;
        try {
            if (elsewhere) {
                // Nothing of the place is left to see
                main.bindWrite(false);
                PackDraws.clean();
                RenderSystem.clearColor(0, 0, 0, 1);
                RenderSystem.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
            } else {
                keep(main);
                dark(mc, event, s, near, pt);
                main.copyDepthFrom(depth);
                main.bindWrite(false);
            }
        } catch (Exception e) {
            failed = true;
            ArcanesOublies.LOGGER.warn("The place could not be darkened for the film of the Nexus; the rest of it is not drawn either", e);
            main.bindWrite(false);
            all.clear();
            all.flush(mc.renderBuffers().bufferSource());
            return;
        }
        Matrix4fStack view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.set(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting sorting = RenderSystem.getVertexSorting();
        RenderSystem.setProjectionMatrix(event.getProjectionMatrix(), VertexSorting.DISTANCE_TO_ORIGIN);
        PackDraws.clean();
        FogRenderer.setupNoFog();
        try {
            ResourceLocation skin = DefaultPlayerSkin.getDefaultTexture();
            boolean slim = false;
            LivingEntity caster = scene.caster();
            if (caster instanceof AbstractClientPlayer player) {
                PlayerSkin worn = player.getSkin();
                skin = worn.texture();
                slim = worn.model() == PlayerSkin.Model.SLIM;
            }
            if (elsewhere) {
                Visions.draw(s, skin, slim);
            } else {
                NexusArt.draw(s, skin, slim);
            }
        } finally {
            if (buffers == null) {
                buffers = MultiBufferSource.immediate(new com.mojang.blaze3d.vertex.ByteBufferBuilder(1 << 20));
            }
            all.flush(buffers);
            buffers.endBatch();
            RenderSystem.setProjectionMatrix(projection, sorting);
            view.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
    }

    /** What is before what, kept: changing the picture forgets it. */
    private static void keep(RenderTarget main) {
        if (depth == null || depth.width != main.width || depth.height != main.height) {
            if (depth != null) {
                depth.destroyBuffers();
            }
            depth = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
            if (main.isStencilEnabled()) {
                depth.enableStencil();
            }
        }
        depth.copyDepthFrom(main);
        main.bindWrite(false);
    }

    /** The light of the place put out, and the Nexus's in its stead: on the picture, each point lit for where it is and how it is turned. */
    private static void dark(Minecraft mc, RenderLevelStageEvent event, Stage s, float near, float pt) throws Exception {
        if (s.day > .995f && s.flash < .005f || near <= .01f) {
            return;
        }
        int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight();
        if (chain == null) {
            chain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(), ArcanesOublies.id("shaders/post/nexus_dark.json"));
            width = height = -1;
        }
        if (w != width || h != height) {
            chain.resize(w, h);
            width = w;
            height = h;
        }
        Matrix4f p = event.getProjectionMatrix();
        // The way the camera looks, from the world's measures to the film's
        Camera camera = event.getCamera();
        Vector3f on = turned(camera.getLookVector()), up = turned(camera.getUpVector()), right = new Vector3f(on).cross(up).normalize();
        set("TanX", 1 / p.m00());
        set("TanY", 1 / p.m11());
        set("DepthA", p.m22());
        set("DepthB", p.m32());
        set("Eye", s.eye);
        set("On", on);
        set("Up", up);
        set("Right", right);
        set("Day", s.day);
        set("Dusk", s.dusk);
        set("Heart", s.heart);
        set("HeartR", s.hr);
        set("HeartG", s.hg);
        set("High", s.high);
        set("Flash", s.flash);
        set("Gain", Mth.clamp(.85f / place.day, .9f, 3.4f));
        set("Near", near);
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        chain.process(pt);
        RenderSystem.enableDepthTest();
    }

    private static Vector3f turned(Vector3f v) {
        float a = turn(scene), c = Mth.cos(a), n = Mth.sin(a);
        return new Vector3f(v.x() * c - v.z() * n, v.y(), v.x() * n + v.z() * c);
    }

    private static void set(String name, float v) {
        chain.setUniform(name, v);
    }

    private static void set(String name, Vector3f v) {
        set(name + "X", v.x);
        set(name + "Y", v.y);
        set(name + "Z", v.z);
    }

    // ---------------------------------------------------------------- the screen

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void screen(RenderGuiEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        GuiGraphics g = event.getGuiGraphics();
        float pt = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        int w = g.guiWidth(), h = g.guiHeight();
        if (filming()) {
            event.setCanceled(true);
            float t = now(pt);
            int bar = Math.round(h * .115f * Film.on(t, 0, .9f));
            g.fill(0, 0, w, bar, 0xFF000000);
            g.fill(0, h - bar, w, h, 0xFF000000);
            float white = .55f * Film.hit(t, Film.DROP, .16f) + .30f * Film.hit(t, Film.THROWN, .07f), black = Math.max(1 - Film.on(t, 0, 1.2f), Film.on(t, Film.NIGHT, Film.NIGHT + .35f));
            if (white > .01f) {
                g.fill(0, bar, w, h - bar, (int) (white * 255) << 24 | 0xF2F5FF);
            }
            float burnt = Visions.burnt(t);
            if (burnt > 0) {
                int edge = (int) (burnt * 255) << 24 | 0xF2E6D2, none = 0xF2E6D2, deep = (h - 2 * bar) / 3;
                g.fillGradient(0, bar, w, bar + deep, edge, none);
                g.fillGradient(0, h - bar - deep, w, h - bar, none, edge);
            }
            float veil = Visions.veil(t);
            if (veil != 0) {
                g.fill(0, bar, w, h - bar, (int) (Math.min(1, Math.abs(veil)) * 255) << 24 | (veil > 0 ? 0xEDE6DA : 0));
            }
            murmur(mc, g, t, w, bar + 7);
            line(mc, g, t, w, h - bar - 20);
            chorus(mc, g, t, w, h - 2 * bar, h - bar - 20);
            float hint = Film.on(t, 1.2f, 1.8f) * (1 - Film.on(t, 6, 6.6f));
            if (hint > .02f || asks > 0) {
                Component text = Component.translatable("rp.arcanes_oublies.nexus.skip", mc.options.keyShift.getTranslatedKeyMessage());
                int x = w - 8 - mc.font.width(text), y = h - bar / 2 - 4, k = (int) (Math.max(hint, asks > 0 ? 1 : 0) * 150);
                g.drawString(mc.font, text, x, y, Math.max(8, k) << 24 | 0xD8D0E8, false);
                if (asks > 0) {
                    g.fill(x, y + 11, x + (int) (mc.font.width(text) * Math.min(1, (asks + pt) / HOLD)), y + 12, 0xFFB080FF);
                }
            }
            if (black > .005f) {
                g.fill(0, 0, w, h, (int) (black * 255) << 24);
            }
        } else if (scene != null) {
            // Those who only stand by hear it said
            line(mc, g, now(pt), w, h - 70);
        }
        if (scene == null && over < 24) {
            // Back to one's own eyes
            float k = 1 - Film.on(over + pt, 3, 24);
            g.fill(0, 0, w, h, (int) (k * 255) << 24);
        }
    }

    /** Who speaks is known by the colour: green for whoever plays it, a green gone grey for their reflection. */
    private static final int THEIRS = 0x5CF08E, REFLECTED = 0x9DB3A5;

    /** What is said: from when, until when, by whom, what. */
    private record Line(float from, float to, int who, String what) {}

    private static final Line[] LINES = {
            new Line(Film.SAYS, 17.2f, THEIRS, "uniform"), new Line(Film.NO, 55.3f, THEIRS, "no"), new Line(Film.SNAPS - .1f, 58.3f, THEIRS, "no_louder"), new Line(Film.LET_GO, 61.7f, THEIRS, "let_go"),
            new Line(Film.USELESS, 65.6f, REFLECTED, "useless"), new Line(Film.REFUSES, 68.2f, THEIRS, "never"), new Line(Film.LOST, 76.2f, REFLECTED, "lost"), new Line(Film.ALL_BUT, 89.2f, REFLECTED, "all_but"),
            new Line(Film.SPEAKS - .05f, 108.85f, THEIRS, "there"), new Line(108.95f, 109.95f, THEIRS, "in_the_end"), new Line(110.0f, 112.2f, THEIRS, "easy"),
    };

    /** And four more say it after the first, each from its own side: where on the screen, how late. */
    private static final float[][] CHORUS = {{-.27f, -.42f, 1.10f}, {.29f, -.50f, 1.22f}, {-.33f, -.20f, 1.36f}, {.31f, -.26f, 1.30f}};

    private static void chorus(Minecraft mc, GuiGraphics g, float t, int w, int h, int y) {
        Component said = Component.translatable("rp.arcanes_oublies.nexus.say.lost").withStyle(ChatFormatting.ITALIC);
        for (float[] c : CHORUS) {
            float from = Film.LOST + c[2], k = Film.on(t, from, from + .12f) * (1 - Film.on(t, 76, 76.5f));
            if (k > .03f) {
                g.drawString(mc.font, said, Math.round(w / 2f + c[0] * w) - mc.font.width(said) / 2, Math.round(y + c[1] * h), (int) (k * 150) << 24 | REFLECTED, true);
            }
        }
    }

    /** What they say, written as it is said. */
    private static void line(Minecraft mc, GuiGraphics g, float t, int w, int y) {
        if (scene == null || mc.player == null || scene.distanceTo(mc.player) > NexusScene.CREW) {
            return;
        }
        for (Line l : LINES) {
            float k = Film.on(t, l.from - .05f, l.from + .1f) * (1 - Film.on(t, l.to - .25f, l.to));
            if (k <= .03f) {
                continue;
            }
            String said = Component.translatable("rp.arcanes_oublies.nexus.say." + l.what).getString(), shown = said.substring(0, Mth.clamp((int) ((t - l.from) * 24) + 1, 0, said.length()));
            boolean them = l.who == REFLECTED;
            Component text = them ? Component.literal(shown).withStyle(ChatFormatting.ITALIC) : Component.literal(shown);
            int wide = mc.font.width(them ? Component.literal(said).withStyle(ChatFormatting.ITALIC) : Component.literal(said));
            g.pose().pushPose();
            g.pose().translate(w / 2f, y, 0);
            g.pose().scale(1.25f, 1.25f, 1);
            g.drawString(mc.font, text, -wide / 2, 0, (int) (k * 255) << 24 | l.who, true);
            g.pose().popPose();
        }
    }

    /** What the Nexus says, without end, and no one can read: grey, and black. It is quiet only when all is; and at the last one hears it again, from them. */
    private static void murmur(Minecraft mc, GuiGraphics g, float t, int w, int y) {
        float k = Film.on(t, 1.4f, 2.6f) * (t < Film.TOUCH ? 1 : 0) + Film.on(t, Film.CRACK, Film.CRACK + .5f) * (1 - Film.on(t, Film.HUSH - .25f, Film.HUSH)) + .8f * Film.on(t, 112.2f, 112.8f) * (1 - Film.on(t, Film.SHUT - .1f, Film.SHUT));
        if (k <= .03f) {
            return;
        }
        for (int row = 0; row < 2; row++) {
            // One breath of it, then another; the second row between two of the first
            float breath = 3.4f, at = t / breath + row * .5f, u = at - Mth.floor(at), seen = Film.on(u, 0, .2f) * (1 - Film.on(u, .75f, 1)) * k;
            if (seen <= .03f) {
                continue;
            }
            float seed = Mth.floor(at) * 13.7f + row * 5.1f;
            MutableComponent text = Component.empty();
            int words = 3 + (int) (4 * Film.hash(seed));
            for (int i = 0; i < words; i++) {
                int dark = Film.hash(seed + i * 3 + 1) > .55f ? 0x4A4A52 : 0x9A9AA4;
                text.append(Component.literal("a".repeat(2 + (int) (7 * Film.hash(seed + i * 3)))).withStyle(Style.EMPTY.withObfuscated(true).withColor(dark))).append(Component.literal(" "));
            }
            int x = (w - mc.font.width(text)) / 2 + Math.round((Film.hash(seed + 50) - .5f) * w * .22f);
            g.drawString(mc.font, text, x, y + row * 11, Math.max(8, (int) (seen * 200)) << 24 | 0xFFFFFF, true);
        }
    }
}
