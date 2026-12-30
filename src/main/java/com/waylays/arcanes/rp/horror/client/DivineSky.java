package com.waylays.arcanes.rp.horror.client;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.SpellRenderTypes;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.rp.client.Cinema;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;

/**
 * What /arcanes créaturedivine does to a screen: a ceiling of heavy clouds shuts the sky at once, sun and stars behind it,
 * wheeling slowly round a dark eye overhead, a glow going through it now and then without a sound; the daylight drops, fog
 * stands all round; black bands close on the sight, under the hotbar; and the Requiem of the Departed sounds, again and again,
 * lower each time it comes back.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class DivineSky {
    /** How long it takes to shut, and to open again (ticks); the Requiem comes back this often. */
    private static final float SHUTS = 24, OPENS = 90;
    private static final int TOLL = 280;
    private static final float RED = .185f, GREEN = .175f, BLUE = .215f;
    private static final int RINGS = 14, SIDES = 40;

    private static final RenderType PLAIN = SpellRenderTypes.sky("divine_plain", null), CEILING = SpellRenderTypes.sky("divine_ceiling", ArcanesOublies.id("textures/environment/divine_ceiling.png")),
            WISPS = SpellRenderTypes.sky("divine_wisps", ArcanesOublies.id("textures/environment/divine_wisps.png"));

    /** Ticks since it began (-1: not on), when it ends, how far one sees in it; how shut the sky is, this tick and the one before. */
    private static int age = -1, ends, sight;
    private static float shut, before;

    private DivineSky() {}

    /** It begins, for {@code ticks}; one sees {@code blocks} far in it. */
    static void begin(int ticks, int blocks) {
        age = 0;
        ends = Math.max(20, ticks);
        sight = Mth.clamp(blocks, 4, 512);
        toll(1, 1);
    }

    /** It lifts. */
    static void lift() {
        if (age >= 0) {
            ends = Math.min(ends, age);
        }
    }

    /** How shut the sky is now, 0 to 1 (for the client test too). */
    public static float shown(float pt) {
        float k = Mth.lerp(pt, before, shut);
        return k * k * (3 - 2 * k);
    }

    private static void toll(float volume, float pitch) {
        SoundEvent s = ModSounds.NIGHTMARE_REQUIEM.get();
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(s, pitch, volume));
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        before = shut;
        if (age < 0 || mc.level == null || mc.isPaused()) {
            return;
        }
        age++;
        boolean on = age < ends;
        shut = Mth.clamp(shut + (on ? 1 / SHUTS : -1 / OPENS), 0, 1);
        if (on && age % TOLL == 0) {
            int n = age / TOLL;
            toll(Math.max(.55f, .95f - .08f * n), Math.max(.80f, 1 - .035f * n));
        } else if (!on && shut <= 0) {
            age = -1;
        }
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        age = -1;
        shut = before = 0;
    }

    // ---------------------------------------------------------------- the sky

    @SubscribeEvent
    public static void onSky(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY || shut <= 0 && before <= 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float pt = event.getPartialTick().getGameTimeDeltaPartialTick(false), k = shown(pt), time = age + pt;
        PoseStack ps = new PoseStack();
        ps.mulPose(event.getModelViewMatrix());
        Matrix4f m = ps.last().pose();
        MultiBufferSource.BufferSource out = mc.renderBuffers().bufferSource();
        float far = mc.gameRenderer.getRenderDistance() * 1.9f;
        // The fog's own colour behind all of it: neither sun nor blue is left at the edges
        VertexConsumer c = out.getBuffer(PLAIN);
        for (int i = 0; i < RINGS; i++) {
            for (int s = 0; s < SIDES; s++) {
                for (int q = 0; q < 4; q++) {
                    float[] d = way(i + (q == 1 || q == 2 ? 1 : 0), s + (q > 1 ? 1 : 0));
                    c.addVertex(m, d[0] * far, d[1] * far, d[2] * far).setColor(RED, GREEN, BLUE, k);
                }
            }
        }
        out.endBatch(PLAIN);
        layer(out.getBuffer(CEILING), m, far, time, .105f, .0016f, .9f, k, 1);
        out.endBatch(CEILING);
        layer(out.getBuffer(WISPS), m, far * .97f, time, .19f, .0034f, 1.5f, k, .8f);
        out.endBatch(WISPS);
    }

    /** The way to a corner of the dome: ring {@code i} (0 a little under the horizon, the last overhead), side {@code s}. */
    private static float[] way(int i, int s) {
        float t = i / (float) RINGS, up = Mth.lerp((float) Math.pow(t, 1.5), -.16f, Mth.HALF_PI), a = s * Mth.TWO_PI / SIDES, flat = Mth.cos(up);
        return new float[] {Mth.cos(a) * flat, Mth.sin(up), Mth.sin(a) * flat};
    }

    /**
     * Clouds on a flat ceiling seen from under it: {@code scale} pictures to a height of sky, turning {@code turn} radians a tick round the eye overhead, wound
     * {@code wind} turns tighter toward it; gone into the fog at the horizon.
     */
    private static void layer(VertexConsumer c, Matrix4f m, float far, float time, float scale, float turn, float wind, float k, float strength) {
        for (int i = 0; i < RINGS; i++) {
            for (int s = 0; s < SIDES; s++) {
                for (int q = 0; q < 4; q++) {
                    float[] d = way(i + (q == 1 || q == 2 ? 1 : 0), s + (q > 1 ? 1 : 0));
                    float h = Math.max(.02f, d[1] + .13f), x = d[0] / h, z = d[2] / h, r = Mth.sqrt(x * x + z * z), a = time * turn + wind / (.45f + r);
                    float cos = Mth.cos(a), sin = Mth.sin(a), u = (x * cos - z * sin) * scale * 1.6f, v = (x * sin + z * cos) * scale * 1.6f;
                    float there = Mth.clamp((d[1] - .015f) / .22f, 0, 1), eye = 1 - .80f * (float) Math.exp(-r * r * 3.2f);
                    float lit = eye * .70f + glow(d, time) * eye;
                    c.addVertex(m, d[0] * far, d[1] * far, d[2] * far).setUv(u, v).setColor(Math.min(1, lit * .98f), Math.min(1, lit * .94f), Math.min(1, lit), k * there * strength);
                }
            }
        }
    }

    /** A light that goes through the clouds, somewhere, every few seconds: slow to come, slower to go. */
    private static float glow(float[] d, float time) {
        float sum = 0;
        for (int w = 0; w < 2; w++) {
            float every = w == 0 ? 170 : 263, t = time / every, at = t - Mth.floor(t);
            int n = Mth.floor(t) * 2 + w;
            float a = hash(n) * Mth.TWO_PI, up = .25f + .45f * hash(n + 77), dot = d[0] * Mth.cos(a) * Mth.cos(up) + d[1] * Mth.sin(up) + d[2] * Mth.sin(a) * Mth.cos(up);
            float when = at < .10f ? at / .10f : Math.max(0, 1 - (at - .10f) / .28f), near = Mth.clamp((dot - .62f) / .38f, 0, 1);
            sum += when * when * near * near * 1.5f;
        }
        return sum;
    }

    private static float hash(int n) {
        int h = n * 0x9E3779B1;
        h ^= h >>> 15;
        h *= 0x85EBCA77;
        h ^= h >>> 13;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }

    // ---------------------------------------------------------------- the fog

    private static float over(Camera camera, float pt) {
        return camera.getFluidInCamera() == FogType.NONE ? shown(pt) : 0;
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        float f = over(event.getCamera(), (float) event.getPartialTick());
        if (f <= 0) {
            return;
        }
        event.setFarPlaneDistance(Math.min(event.getFarPlaneDistance(), Mth.lerp(f, Math.max(sight, event.getFarPlaneDistance()), sight)));
        event.setNearPlaneDistance(Mth.lerp(f, event.getNearPlaneDistance(), -sight * .18f));
        event.setFogShape(FogShape.SPHERE);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        float f = over(event.getCamera(), (float) event.getPartialTick());
        event.setRed(Mth.lerp(f, event.getRed(), RED));
        event.setGreen(Mth.lerp(f, event.getGreen(), GREEN));
        event.setBlue(Mth.lerp(f, event.getBlue(), BLUE));
    }

    /** As it shuts, the ground gives a little under one's feet. */
    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        float t = age < 0 ? 99 : (age + (float) event.getPartialTick()) / 34f;
        if (t < 1) {
            float k = (1 - t) * (1 - t) * .7f, s = Util.getMillis() / 1000f;
            event.setRoll(event.getRoll() + Mth.sin(s * 31) * k);
            event.setPitch(event.getPitch() + Mth.sin(s * 23 + 1) * k * .6f);
        }
    }

    // ---------------------------------------------------------------- the screen

    @SubscribeEvent
    public static void onRegisterLayers(RegisterGuiLayersEvent event) {
        event.registerBelowAll(ArcanesOublies.id("divine"), DivineSky::render);
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        float k = shown(delta.getGameTimeDeltaPartialTick(false));
        if (k <= 0) {
            return;
        }
        int w = g.guiWidth(), h = g.guiHeight();
        g.fill(0, 0, w, h, (int) (38 * k) << 24 | 0x08070E);
        Cinema.vignette(g, w, h, 0x050409, (.52f + .10f * Mth.sin((age % 100000) * .045f)) * k);
        Cinema.bars(g, w, h, k * 1.02f);
    }
}
