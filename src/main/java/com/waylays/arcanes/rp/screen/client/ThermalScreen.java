package com.waylays.arcanes.rp.screen.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.rp.screen.ScreenFilter;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Seeing body heat (/arcanes ecran ... chaleur, and chaleur_aveugle): every living creature around glows with its warmth, from a
 * dull purple through red and orange to white, its body hotter than its limbs, as on a thermal camera; the undead are
 * cold (barely a shadow), the creatures of fire burn white. With "chaleur" the rest of the world turns to cold blues
 * (the colour filter's own shader, with the look's numbers, before the bodies are drawn over it); with "chaleur_aveugle"
 * the world stays black as for the blind (BlindScreen draws it, sounds still lighting the outlines) and only the warmth
 * of the living shows through. Walls hide them, as they would a camera: the depth of the world is kept once the
 * creatures are drawn (the screen's shaders, writing the picture back, wipe it) and put back before the warmth is drawn.
 * Drawn at the end of the world's drawing: each creature near drawn again, its own shape, in the colours of its heat,
 * added onto the picture; its shadow, its name and its shine left out. If any of it cannot be drawn, the game goes on
 * without it.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class ThermalScreen {
    /** A plain white texture: the creatures' shapes only, coloured by their heat. */
    private static final ResourceLocation WHITE = ArcanesOublies.id("textures/misc/heat_white.png");
    /** Unlit, both sides, over what is there (not added to it): the heat's own colours, as a thermal camera shows them. */
    private static final RenderType HEAT = RenderType.entityTranslucentEmissive(WHITE);
    /** How far the warmth is seen (blocks), and how many creatures at most. */
    private static final double RANGE = 48;
    private static final int MOST = 64;
    private static final float EASE = .12f;

    private static float want, amount;
    /** The cold look of the world ({@link ScreenFilter.Look#CHALEUR}'s numbers), or null to leave it as it is (black, when blind). */
    @Nullable
    private static float[] cold;
    private static PostChain chain;
    /** The world's depth, kept before the screen's shaders wipe it. */
    private static TextureTarget depth;
    private static boolean kept;
    /** The warm bodies' own buffers, apart from the game's (nothing else drawn in between can end them). */
    private static MultiBufferSource.BufferSource buffers;
    private static boolean failed, drawn;
    private static int width, height, bodies;

    private ThermalScreen() {}

    /** Sees heat at {@code strength} (0 to 1); {@code coldWorld}: the filter's numbers for the cold world around, or null. */
    public static void set(float strength, @Nullable float[] coldWorld) {
        want = Math.max(0, Math.min(1, strength));
        cold = coldWorld == null ? null : coldWorld.clone();
    }

    public static void off() {
        want = 0;
    }

    /** How strongly the heat shows now (0 to 1). */
    public static float shown() {
        return amount;
    }

    /** Whether the cold world (when asked for) has been drawn without failing, and the bodies at least once. */
    public static boolean working() {
        return drawn && !failed;
    }

    /** How many warm bodies were drawn in the last picture (for the client test). */
    public static int bodies() {
        return bodies;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        amount += (want - amount) * EASE;
        if (Math.abs(want - amount) < .01f) {
            amount = want;
        }
    }

    /** The hand is not drawn: its warmth is not drawn either, and its own colours would not belong in the picture. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderHand(RenderHandEvent event) {
        if (amount > .3f) {
            event.setCanceled(true);
        }
    }

    /** The world in cold blues, when not blind. */
    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        float[] look = cold;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || amount < .005f || look == null || failed) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight();
        try {
            if (chain == null) {
                chain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(),
                        ArcanesOublies.id("shaders/post/screen_filter.json"));
                width = height = -1;
            }
            if (w != width || h != height) {
                chain.resize(w, h);
                width = w;
                height = h;
            }
            chain.setUniform("Amount", amount);
            for (int i = 0; i < ScreenFilterClient.UNIFORMS.length; i++) {
                chain.setUniform(ScreenFilterClient.UNIFORMS[i], look[i]);
            }
            RenderSystem.disableBlend();
            RenderSystem.disableDepthTest();
            chain.process(mc.getTimer().getGameTimeDeltaPartialTick(false));
        } catch (Exception e) {
            failed = true;
            ArcanesOublies.LOGGER.warn("Seeing heat (/arcanes ecran chaleur) could not turn the world cold; the game goes on without it", e);
            if (chain != null) {
                chain.close();
                chain = null;
            }
        }
        mc.getMainRenderTarget().bindWrite(false);
        RenderSystem.enableDepthTest();
    }

    /** Keeps the world's depth once the creatures are drawn (walls hide the warmth behind them). */
    @SubscribeEvent
    public static void onKeepDepth(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        kept = false;
        if (amount < .01f || failed) {
            return;
        }
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        try {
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
            kept = true;
        } catch (RuntimeException e) {
            failed = true;
            ArcanesOublies.LOGGER.warn("Seeing heat (/arcanes ecran chaleur) could not keep the world's depth; the game goes on without it", e);
        }
        main.bindWrite(false);
    }

    /** The warm bodies, after the world (cold, or black when blind) is drawn. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRenderBodies(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || amount < .01f || failed) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        Camera camera = event.getCamera();
        Vec3 cam = camera.getPosition();
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false);
        List<LivingEntity> near = new ArrayList<>();
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof LivingEntity living && (e != camera.getEntity() || camera.isDetached()) && e.distanceToSqr(cam) <= RANGE * RANGE) {
                near.add(living);
            }
        }
        near.sort(Comparator.comparingDouble(e -> e.distanceToSqr(cam)));
        if (near.size() > MOST) {
            near = near.subList(0, MOST);
        }
        // As the world was drawn: its turn of the camera and its projection, whatever this stage left them at
        Matrix4fStack view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.set(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        Matrix4f oldProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting oldSorting = RenderSystem.getVertexSorting();
        RenderSystem.setProjectionMatrix(event.getProjectionMatrix(), VertexSorting.DISTANCE_TO_ORIGIN);
        RenderTarget main = mc.getMainRenderTarget();
        if (kept && depth != null) {
            main.copyDepthFrom(depth);
        }
        main.bindWrite(false);
        RenderSystem.enableDepthTest();
        if (buffers == null) {
            buffers = MultiBufferSource.immediate(new ByteBufferBuilder(1 << 18));
        }
        EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
        float time = (mc.level.getGameTime() + partial) / 20f;
        int drawnNow = 0;
        try {
            for (LivingEntity e : near) {
                double x = Mth.lerp(partial, e.xOld, e.getX()) - cam.x;
                double y = Mth.lerp(partial, e.yOld, e.getY()) - cam.y;
                double z = Mth.lerp(partial, e.zOld, e.getZ()) - cam.z;
                float far = (float) Math.sqrt(x * x + y * y + z * z);
                float shade = Mth.clamp(1.15f - far / (float) RANGE, .35f, 1);
                Body body = new Body(buffers, (float) y, Math.max(.2f, e.getBbHeight()), warmth(e), shade, Math.round(255 * amount),
                        time + e.getId() * .7f);
                try {
                    // A stack of its own: one that fails half way through leaves nothing pushed for the next
                    dispatcher.render(e, x, y, z, Mth.lerp(partial, e.yRotO, e.getYRot()), partial, new PoseStack(), body, LightTexture.FULL_BRIGHT);
                    drawnNow++;
                } catch (RuntimeException ex) {
                    // A creature whose drawing does not take the colours: left out, the others drawn
                    ArcanesOublies.LOGGER.debug("Could not draw the heat of {}", e, ex);
                }
            }
            // A hair nearer than the creatures already drawn there, so their own surface does not flicker through
            RenderSystem.polygonOffset(-1, -10);
            RenderSystem.enablePolygonOffset();
            buffers.endBatch();
            bodies = drawnNow;
            drawn = true;
        } catch (RuntimeException ex) {
            failed = true;
            ArcanesOublies.LOGGER.warn("Seeing heat (/arcanes ecran chaleur) could not draw the warm bodies; the game goes on without it", ex);
        } finally {
            RenderSystem.polygonOffset(0, 0);
            RenderSystem.disablePolygonOffset();
            RenderSystem.setProjectionMatrix(oldProjection, oldSorting);
            view.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
    }

    /** How warm a creature is (0 cold to 1 burning): the undead cold, the creatures of fire burning, the rest warm-blooded. */
    private static float warmth(LivingEntity e) {
        if (e.getType().is(EntityTypeTags.UNDEAD)) {
            return .12f;
        }
        if (e.fireImmune() || e.isOnFire()) {
            return .97f;
        }
        return e instanceof Player ? .78f : .72f;
    }

    /** The colour of heat {@code h} (0 to 1): dark purple, magenta, red, orange, yellow, white; into {@code out} as 0-255. */
    static void palette(float h, int[] out) {
        float[][] stops = {{0, 24, 0, 46}, {.25f, 112, 0, 124}, {.45f, 222, 28, 40}, {.65f, 255, 122, 0}, {.85f, 255, 222, 44}, {1, 255, 255, 236}};
        h = Mth.clamp(h, 0, 1);
        for (int i = 1; i < stops.length; i++) {
            if (h <= stops[i][0]) {
                float t = (h - stops[i - 1][0]) / (stops[i][0] - stops[i - 1][0]);
                for (int c = 0; c < 3; c++) {
                    out[c] = Math.round(Mth.lerp(t, stops[i - 1][c + 1], stops[i][c + 1]));
                }
                return;
            }
        }
        out[0] = 255;
        out[1] = 255;
        out[2] = 236;
    }

    /**
     * Where one creature's drawing goes: every part of it (its body, its armour, what it holds, its flames) into the heat
     * layer, coloured by how warm it is at each corner's height, darker far away ({@code shade}), showing as much as the
     * look does ({@code alpha}); its shadow, its name, its leash and the like nowhere.
     */
    private record Body(MultiBufferSource base, float bottom, float height, float warmth, float shade, int alpha, float time) implements MultiBufferSource {
        @Override
        public VertexConsumer getBuffer(RenderType type) {
            String name = nameOf(type);
            if (name.startsWith("text") || name.startsWith("line") || name.contains("shadow") || name.contains("glint") || name.equals("leash")
                    || name.equals("lightning")) {
                return NOWHERE;
            }
            return new Warm(base.getBuffer(HEAT), this);
        }

        /** Heat at a corner {@code y} (relative to the camera): the body hotter at its heart than at its feet and head, a slow breath. */
        float heatAt(float y) {
            float t = (y - bottom) / height;
            float core = 1 - Math.min(1, Math.abs(t - .6f) * 1.5f);
            float breath = .03f * Mth.sin(time * 2.2f);
            return warmth * (.74f + .26f * core) + breath;
        }
    }

    /** A render type's own name ("entity_cutout", "entity_shadow", "text"...), from how it writes itself: "RenderType[name:state]". */
    static String nameOf(RenderType type) {
        String s = type.toString();
        int open = s.indexOf('['), colon = open < 0 ? -1 : s.indexOf(':', open + 1);
        return colon > open ? s.substring(open + 1, colon) : s;
    }

    /**
     * Passes a creature's corners on, each written whole at once in the colour of the heat there (the texture is plain
     * white, so where it falls on it does not matter): whatever else the creature's drawing gives a corner, or forgets to,
     * is left out.
     */
    private static final class Warm implements VertexConsumer {
        private final VertexConsumer out;
        private final Body body;
        private final int[] rgb = new int[3];

        Warm(VertexConsumer out, Body body) {
            this.out = out;
            this.body = body;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            palette(body.heatAt(y), rgb);
            float f = body.shade();
            out.addVertex(x, y, z).setColor(Math.round(rgb[0] * f), Math.round(rgb[1] * f), Math.round(rgb[2] * f), body.alpha()).setUv(.5f, .5f)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    }

    /** Takes whatever it is given and draws nothing (a creature's shadow, its name). */
    private static final VertexConsumer NOWHERE = new VertexConsumer() {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    };

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        want = amount = 0;
        cold = null;
        kept = false;
    }
}
