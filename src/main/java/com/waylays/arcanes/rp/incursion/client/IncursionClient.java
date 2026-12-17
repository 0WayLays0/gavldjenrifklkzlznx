package com.waylays.arcanes.rp.incursion.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.rp.incursion.Incursion;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;

import java.util.Random;

/**
 * An incursion, as each player sees it (see {@link Incursion}): drawn in the sky after the sky itself, before the world
 * (so hills and houses stand in front of it): the other world (a sphere wrapped in its map, lit from one side, its
 * clouds turning on their own, the glow of its air round its edge), and over the whole sky a red that deepens as it
 * comes. The fog reddens too; the ground shakes more and more and thunder rolls; at its impact it rushes in, everything
 * goes white, a great boom, and it is gone.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class IncursionClient {
    private static final ResourceLocation PLANET = ArcanesOublies.id("textures/environment/incursion/planet.png");
    private static final ResourceLocation CLOUDS = ArcanesOublies.id("textures/environment/incursion/clouds.png");
    private static final ResourceLocation GLOW = ArcanesOublies.id("textures/environment/incursion/glow.png");
    /** How far off it is drawn (within the nearest the game ever draws its far plane), and how high it stands in the sky. */
    private static final float DIST = 90, ELEVATION = 28;
    private static final int LAT = 24, LON = 48;

    private static Incursion.State state = Incursion.NONE;
    private static long rumbledImpact = -1, boomedImpact = -1;
    private static final Random RANDOM = new Random();

    private IncursionClient() {}

    public static void state(Incursion.State s) {
        state = s;
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        state = Incursion.NONE;
    }

    // ---------------------------------------------------------------- where it is at, this frame

    /** The game's time now, with the part of a tick. */
    private static double now() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0 : mc.level.getGameTime() + mc.getTimer().getGameTimeDeltaPartialTick(false);
    }

    private static boolean here() {
        Minecraft mc = Minecraft.getInstance();
        return state.on() && mc.level != null && mc.level.dimension().location().toString().equals(state.dimension());
    }

    /** 0 to 1: how far it has come. */
    public static float approach() {
        return here() ? (float) Mth.clamp((now() - state.start()) / state.duration(), 0, 1) : 0;
    }

    /** 0 to 1: how much of it shows (fading in at the start, out after a stop). */
    private static float shown() {
        if (!here()) {
            return 0;
        }
        double t = now();
        float in = (float) Mth.clamp((t - state.start()) / Incursion.FADE_IN, 0, 1);
        float out = state.stop() > 0 ? 1 - (float) Mth.clamp((t - state.stop()) / Incursion.FADE_OUT, 0, 1) : 1;
        return in * out;
    }

    /** 0 to 1 over the rush before the impact; 0 without one. */
    private static float rush() {
        return here() && state.impact() > 0 ? (float) Mth.clamp((now() - state.impact()) / Incursion.RUSH, 0, 1) : 0;
    }

    /** Whether the impact has struck (the world is gone). */
    private static boolean struck() {
        return here() && state.impact() > 0 && now() >= state.impact() + Incursion.RUSH;
    }

    /** 1 at the impact, to 0 over four seconds. */
    private static float flash() {
        if (!struck()) {
            return 0;
        }
        return 1 - (float) Mth.clamp((now() - state.impact() - Incursion.RUSH) / 80, 0, 1);
    }

    /** 0 to 1: how red the sky is. */
    public static float red() {
        float s = shown();
        if (s <= 0) {
            return 0;
        }
        float r = (.18f + .62f * approach()) * s;
        if (state.impact() > 0) {
            double after = (now() - state.impact() - Incursion.RUSH) / Incursion.AFTERMATH;
            r = after < 0 ? Mth.lerp(rush(), r, .9f) : .9f * (1 - (float) Mth.clamp(after, 0, 1));
        }
        return r;
    }

    /** Its angular radius (degrees): it grows faster and faster as it comes, then rushes in at the impact. */
    public static float size() {
        float a = (float) Math.toDegrees(Math.atan(Math.tan(Math.toRadians(1.2)) / (1 - .985 * approach())));
        float r = rush();
        return r > 0 ? Mth.lerp(r * r, a, 80) : a;
    }

    /** Where it stands in the sky, a unit vector. */
    private static Vector3f direction() {
        float yaw = (float) Math.toRadians(state.yaw()), el = (float) Math.toRadians(ELEVATION);
        return new Vector3f(-Mth.sin(yaw) * Mth.cos(el), Mth.sin(el), Mth.cos(yaw) * Mth.cos(el));
    }

    // ---------------------------------------------------------------- the sky

    @SubscribeEvent
    public static void onRenderSky(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) {
            return;
        }
        float shown = shown(), red = red();
        if (shown <= 0 && red <= 0) {
            return;
        }
        Matrix4fStack view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.set(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        Matrix4f oldProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting oldSorting = RenderSystem.getVertexSorting();
        RenderSystem.setProjectionMatrix(event.getProjectionMatrix(), VertexSorting.DISTANCE_TO_ORIGIN);
        RenderSystem.depthMask(false);
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        try {
            Vector3f dir = direction();
            if (red > 0) {
                redSky(dir, red);
            }
            if (shown > 0 && !struck()) {
                float ang = (float) Math.toRadians(size());
                float radius = DIST * Mth.sin(ang);
                Vector3f centre = new Vector3f(dir).mul(DIST);
                float spin = (float) (now() / 20.0 * .004);
                glow(centre, radius, shown);
                RenderSystem.defaultBlendFunc();
                sphere(PLANET, centre, radius, spin, shown, dir);
                sphere(CLOUDS, centre, radius * 1.012f, spin * 1.6f + .3f, shown * .95f, dir);
            }
        } finally {
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            RenderSystem.enableCull();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.setShaderColor(1, 1, 1, 1);
            RenderSystem.setProjectionMatrix(oldProjection, oldSorting);
            view.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
    }

    /** A dome of red over the whole sky round the camera, deeper towards the other world. */
    private static void redSky(Vector3f dir, float red) {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float r = 40;
        for (int i = 0; i < 12; i++) {
            for (int j = 0; j < 24; j++) {
                for (int[] k : new int[][] {{0, 0}, {0, 1}, {1, 1}, {1, 0}}) {
                    Vector3f n = unit(i + k[0], j + k[1], 12, 24, 0);
                    float toward = Math.max(0, n.dot(dir));
                    float a = red * (.42f + .38f * toward * toward);
                    b.addVertex(n.x * r, n.y * r, n.z * r).setColor(.78f, .22f + .1f * toward, .12f, Mth.clamp(a, 0, .85f));
                }
            }
        }
        draw(b);
    }

    /** The other world: a sphere wrapped in {@code texture} (only its faces turned towards us), lit from one side. */
    private static void sphere(ResourceLocation texture, Vector3f centre, float radius, float spin, float alpha, Vector3f dir) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, texture);
        // The light: from the side, a little from above, so that it shows as a world and not a disc
        Vector3f side = new Vector3f(dir).cross(0, 1, 0);
        if (side.lengthSquared() < 1e-4f) {
            side.set(1, 0, 0);
        }
        Vector3f sun = side.normalize().mul(.85f).add(0, .35f, 0).sub(new Vector3f(dir).mul(.3f)).normalize();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int i = 0; i < LAT; i++) {
            for (int j = 0; j < LON; j++) {
                Vector3f mid = unit(i + .5f, j + .5f, LAT, LON, spin);
                Vector3f at = new Vector3f(mid).mul(radius).add(centre);
                if (mid.dot(at) > .02f * at.length()) {
                    continue;                                    // its far side
                }
                for (int[] k : new int[][] {{0, 0}, {0, 1}, {1, 1}, {1, 0}}) {
                    Vector3f n = unit(i + k[0], j + k[1], LAT, LON, spin);
                    float light = .1f + .9f * Math.max(0, n.dot(sun));
                    b.addVertex(centre.x + n.x * radius, centre.y + n.y * radius, centre.z + n.z * radius)
                            .setUv((float) (j + k[1]) / LON, (float) (i + k[0]) / LAT)
                            .setColor(light, light, light, alpha);
                }
            }
        }
        draw(b);
    }

    /** The glow of its air: a ring at its edge, added onto the sky behind it. */
    private static void glow(Vector3f centre, float radius, float alpha) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, GLOW);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        Vector3f to = new Vector3f(centre).normalize();
        Vector3f right = new Vector3f(to).cross(0, 1, 0);
        if (right.lengthSquared() < 1e-4f) {
            right.set(1, 0, 0);
        }
        right.normalize().mul(radius * 1.6f);
        Vector3f up = new Vector3f(right).cross(to).normalize().mul(radius * 1.6f);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float[][] corners = {{-1, -1, 0, 1}, {1, -1, 1, 1}, {1, 1, 1, 0}, {-1, 1, 0, 0}};
        for (float[] c : corners) {
            b.addVertex(centre.x + right.x * c[0] + up.x * c[1], centre.y + right.y * c[0] + up.y * c[1], centre.z + right.z * c[0] + up.z * c[1])
                    .setUv(c[2], c[3]).setColor(1, 1, 1, alpha * .9f);
        }
        draw(b);
    }

    /** The point of a unit sphere at row {@code i} of {@code rows} (pole to pole) and column {@code j} of {@code cols}, turned by {@code spin} and tilted. */
    private static Vector3f unit(float i, float j, int rows, int cols, float spin) {
        float th = Mth.PI * i / rows, ph = Mth.TWO_PI * (j / cols + spin);
        float x = Mth.sin(th) * Mth.cos(ph), y = Mth.cos(th), z = Mth.sin(th) * Mth.sin(ph);
        float tilt = .35f;
        return new Vector3f(x, y * Mth.cos(tilt) - z * Mth.sin(tilt), y * Mth.sin(tilt) + z * Mth.cos(tilt));
    }

    private static void draw(BufferBuilder b) {
        MeshData mesh = b.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
    }

    // ---------------------------------------------------------------- the fog, the shaking, the sound, the flash

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        float red = red() * .6f;
        if (red <= 0) {
            return;
        }
        event.setRed(Mth.lerp(red, event.getRed(), .62f));
        event.setGreen(Mth.lerp(red, event.getGreen(), .24f));
        event.setBlue(Mth.lerp(red, event.getBlue(), .16f));
    }

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        if (!here()) {
            return;
        }
        float a = approach();
        float strength = (a * a * a * .7f + rush() * 2.2f + flash() * 3) * Math.max(shown(), flash());
        if (strength <= .01f) {
            return;
        }
        double t = System.currentTimeMillis() / 1000.0;
        event.setYaw(event.getYaw() + (float) (Math.sin(t * 31) + Math.sin(t * 17.3)) * .4f * strength);
        event.setPitch(event.getPitch() + (float) (Math.sin(t * 37) + Math.sin(t * 13.7)) * .4f * strength);
        event.setRoll(event.getRoll() + (float) Math.sin(t * 23) * .5f * strength);
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!here() || mc.isPaused()) {
            return;
        }
        float a = approach() * shown();
        if (!struck() && state.impact() == 0 && RANDOM.nextFloat() < .002f + .03f * a * a) {
            play("entity.lightning_bolt.thunder", .45f + RANDOM.nextFloat() * .15f, .15f + .55f * a);
        }
        if (state.impact() > 0 && rumbledImpact != state.impact()) {
            rumbledImpact = state.impact();
            play("entity.warden.sonic_charge", .5f, 1);
            play("entity.lightning_bolt.thunder", .35f, 1);
        }
        if (struck() && boomedImpact != state.impact()) {
            boomedImpact = state.impact();
            play("entity.generic.explode", .45f, 1);
            play("entity.lightning_bolt.impact", .4f, 1);
            play("block.end_portal.spawn", .5f, 1);
        }
    }

    private static void play(String id, float pitch, float volume) {
        SoundEvent sound = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.withDefaultNamespace(id));
        if (sound != null) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
        }
    }

    @SubscribeEvent
    public static void onRegisterLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ArcanesOublies.id("incursion_flash"), IncursionClient::flashLayer);
    }

    private static void flashLayer(GuiGraphics g, DeltaTracker delta) {
        float f = flash();
        float r = rush();
        float white = Math.max(f, r * r * .5f);
        if (white <= .005f) {
            return;
        }
        int a = Math.round(255 * Mth.clamp(white, 0, 1));
        g.fill(0, 0, g.guiWidth(), g.guiHeight(), a << 24 | 0xFFF4E8);
    }
}
