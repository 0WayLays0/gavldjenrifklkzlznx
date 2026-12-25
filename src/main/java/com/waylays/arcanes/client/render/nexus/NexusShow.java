package com.waylays.arcanes.client.render.nexus;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.math.Axis;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.entity.KindScene;
import com.waylays.arcanes.entity.nexus.NexusScene;
import com.waylays.arcanes.network.NexusPackets;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.rp.mixin.CameraAccessor;
import com.waylays.arcanes.spells.SpellUtil;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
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
        Vec3 body = world(s, 0, Film.HANG_Y + 1.2f, Film.HANG_Z);
        for (int i = 0; i < 8; i++) {
            Vector3f way = new Vector3f(Place.WAYS[i]).normalize().mul(17), end = way.add(0, Film.HANG_Y + 1.2f, Film.HANG_Z);
            BlockHitResult hit = clip(mc, body, world(s, end.x, end.y, end.z), ClipContext.Block.COLLIDER);
            p.firm[i] = hit.getType() == HitResult.Type.BLOCK && hit.getLocation().distanceTo(body) > 1.5;
            if (p.firm[i]) {
                p.holds[i] = film(s, hit.getLocation());
            }
        }
        Vec3 up = world(s, 0, 4.5f, 4);
        BlockHitResult roof = clip(mc, up, up.add(0, 24, 0), ClipContext.Block.COLLIDER);
        boolean covered = roof.getType() == HitResult.Type.BLOCK;
        p.ceiling = covered ? Math.max(5.5f, (float) (roof.getLocation().y - s.getY())) : 15;
        BlockPos here = BlockPos.containing(world(s, 0, 1.5f, p.start - 1));
        int light = Math.max(level.getBrightness(LightLayer.BLOCK, here), level.getBrightness(LightLayer.SKY, here) - level.getSkyDarken());
        p.day = Mth.clamp(LightTexture.getBrightness(level.dimensionType(), light) * 1.05f + .06f, .12f, 1);
        stones(mc, s, p, covered);
        return p;
    }

    /** Copies of blocks one can see from within: some of the ground for those that turn about the Nexus, some from everywhere, some from overhead. */
    private static void stones(Minecraft mc, NexusScene s, Place p, boolean covered) {
        List<BlockPos> low = new ArrayList<>(), all = new ArrayList<>(), high = new ArrayList<>();
        BlockPos mid = BlockPos.containing(world(s, 0, 0, 4));
        int top = Math.min(20, (int) p.ceiling + 2);
        for (BlockPos q : BlockPos.betweenClosed(mid.offset(-15, -3, -15), mid.offset(15, top, 15))) {
            BlockState b = mc.level.getBlockState(q);
            if (b.isAir() || b.getRenderShape() != RenderShape.MODEL || b.hasBlockEntity() || !b.isSolidRender(mc.level, q)) {
                continue;
            }
            boolean over = open(mc, q.above()), under = open(mc, q.below()), beside = open(mc, q.north()) || open(mc, q.south()) || open(mc, q.east()) || open(mc, q.west());
            if (!over && !under && !beside) {
                continue;
            }
            Vector3f at = film(s, Vec3.atCenterOf(q));
            float r = Mth.sqrt(at.x * at.x + at.z * at.z);
            if (over && at.y < 2 && r > 2.5f && r < 9) {
                low.add(q.immutable());
            }
            if (under && at.y > p.ceiling - 3 && covered) {
                high.add(q.immutable());
            }
            if (r > 3) {
                all.add(q.immutable());
            }
        }
        RandomSource random = RandomSource.create(s.seed());
        pick(mc, s, p, low, 38, Place.Stone.CIRCLES, random, false);
        pick(mc, s, p, all, 120, Place.Stone.PARTS, random, false);
        pick(mc, s, p, high.isEmpty() ? low.isEmpty() ? all : low : high, 120, Place.Stone.FALLS, random, high.isEmpty());
    }

    private static boolean open(Minecraft mc, BlockPos q) {
        return !mc.level.getBlockState(q).isSolidRender(mc.level, q);
    }

    private static void pick(Minecraft mc, NexusScene s, Place p, List<BlockPos> from, int many, int role, RandomSource random, boolean sky) {
        for (int i = 0; i < many && !from.isEmpty(); i++) {
            // (one that falls may be the copy of any: there are not always enough overhead)
            BlockPos q = role == Place.Stone.FALLS ? from.get(random.nextInt(from.size())) : from.remove(random.nextInt(from.size()));
            Place.Stone stone = new Place.Stone();
            stone.role = role;
            stone.seed = random.nextFloat() * 900 + 1;
            stone.home.set(film(s, Vec3.atCenterOf(q)));
            if (sky) {
                float a = random.nextFloat() * Mth.TWO_PI, r = 14 * Mth.sqrt(random.nextFloat());
                stone.home.set(Mth.sin(a) * r, p.ceiling - .5f, 4 + Mth.cos(a) * r);
            }
            stone.picture = TextureAtlas.LOCATION_BLOCKS;
            faces(mc, s, q, stone);
            if (!stone.faces.isEmpty()) {
                p.stones.add(stone);
            }
        }
    }

    /** The faces of the block at {@code q}, as the game draws them, turned to the film's measures. */
    private static void faces(Minecraft mc, NexusScene s, BlockPos q, Place.Stone stone) {
        BlockState b = mc.level.getBlockState(q);
        BakedModel model = mc.getBlockRenderer().getBlockModel(b);
        float a = turn(s), c = Mth.cos(a), n = Mth.sin(a);
        for (int d = 0; d <= 6; d++) {
            Direction side = d == 6 ? null : Direction.from3DDataValue(d);
            for (BakedQuad quad : model.getQuads(b, side, RandomSource.create(42), ModelData.EMPTY, null)) {
                int[] v = quad.getVertices();
                float[] f = new float[23];
                for (int i = 0; i < 4; i++) {
                    float x = Float.intBitsToFloat(v[i * 8]) - .5f, y = Float.intBitsToFloat(v[i * 8 + 1]) - .5f, z = Float.intBitsToFloat(v[i * 8 + 2]) - .5f;
                    f[i * 5] = x * c - z * n;
                    f[i * 5 + 1] = y;
                    f[i * 5 + 2] = x * n + z * c;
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
        Vec3[] e = eye(mc, now(pt));
        Vec3 on = e[1].subtract(e[0]);
        CameraAccessor set = (CameraAccessor) camera;
        set.arcanes$setRotation((float) Math.toDegrees(Mth.atan2(-on.x, on.z)), Mth.clamp((float) Math.toDegrees(-Mth.atan2(on.y, on.horizontalDistance())), -89, 89));
        set.arcanes$setPosition(e[0]);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void leans(ViewportEvent.ComputeCameraAngles event) {
        if (filming()) {
            event.setRoll((float) Math.toDegrees(Film.eye(now((float) event.getPartialTick())).roll));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void widens(ViewportEvent.ComputeFov event) {
        if (filming()) {
            event.setFOV(Film.eye(now((float) event.getPartialTick())).fov);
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
        float pt = mc.getTimer().getGameTimeDeltaPartialTick(false), t = now(pt);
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
        try {
            keep(main);
            dark(mc, event, s, near, pt);
            main.copyDepthFrom(depth);
            main.bindWrite(false);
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
        RenderSystem.enableDepthTest();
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
            NexusArt.draw(s, skin, slim);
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
            float white = Math.min(.92f, 1.1f * Film.hit(t, Film.DROP, .12f) + .35f * Film.hit(t, Film.CRACK, .06f)), black = Math.max(1 - Film.on(t, 0, .6f), Film.on(t, Film.NIGHT, Film.NIGHT + .22f));
            if (white > .01f) {
                g.fill(0, bar, w, h - bar, (int) (white * 255) << 24 | 0xF4ECFF);
            }
            line(mc, g, t, w, h - bar - 16);
            float hint = Film.on(t, 1.2f, 1.8f) * (1 - Film.on(t, 5, 5.6f));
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

    /** The one thing they say in it, written as it is said. */
    private static void line(Minecraft mc, GuiGraphics g, float t, int w, int y) {
        float k = Film.on(t, Film.SPEAKS - .1f, Film.SPEAKS + .1f) * (1 - Film.on(t, 52.6f, 53.2f));
        if (k <= .03f || scene == null || mc.player == null || scene.distanceTo(mc.player) > 32) {
            return;
        }
        String said = Component.translatable("rp.arcanes_oublies.nexus.line").getString();
        // « Voilà... », a breath, then the rest
        int first = said.indexOf(' '), n = first < 0 ? said.length() : t < Film.SPEAKS + .95f ? Math.min(first, (int) ((t - Film.SPEAKS) * 18)) : first + (int) ((t - Film.SPEAKS - .95f) * 24);
        String shown = said.substring(0, Mth.clamp(n, 0, said.length()));
        int x = (w - mc.font.width(said)) / 2;
        g.drawString(mc.font, shown, x, y, (int) (k * 255) << 24 | 0xF2ECFF, true);
    }
}
