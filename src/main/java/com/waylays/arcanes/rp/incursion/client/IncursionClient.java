package com.waylays.arcanes.rp.incursion.client;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.rp.client.Cinema;
import com.waylays.arcanes.rp.incursion.Incursion;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Vector3f;

import java.util.Random;

/**
 * An incursion as each player lives it, told like a film (see {@link Incursion}), worked out frame by frame from the
 * game's time so that everyone sees the same:
 * <ol>
 * <li>the warning signs (a minute): the sun flickering, stars by day, a rumble rising;</li>
 * <li>its reveal: the other world in the sky, the camera turned up to it, the film's bands, its title, a deep hit;</li>
 * <li>its coming: drone, deep hits at each step, quakes, thunder, the sky tearing open; countdowns and emergency
 * broadcasts; the picture graded like a film, the haze closing in;</li>
 * <li>its impact: the last seconds slowed (one's own heart), the camera turned to it, then silence, the screen breaking,
 * and forty seconds of white (half blinding, half clearing) on the razed world, the ringing in the ears;</li>
 * <li>after: ashes and silence, the wind, a grey sky, until the game master stops it.</li>
 * </ol>
 * The sky itself is drawn by {@link IncursionSky}.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class IncursionClient {
    private static final ResourceLocation CRACK = ArcanesOublies.id("textures/environment/incursion/glass_crack.png");
    private static Incursion.State state = Incursion.NONE;
    private static final Random RANDOM = new Random();
    /** The ground heaving (a quake's jolt, dying away), a bolt's light over the sky (dying away fast). */
    static float quake, lightning;
    private static int braams, tears;
    private static boolean heartPlayed, hushed, glassPlayed, struckSounded;
    private static int ringIn = -1;
    private static Loop drone, wind;
    private static PostChain grade;
    private static boolean gradeFailed;
    private static int gradeW = -1, gradeH = -1;

    private IncursionClient() {}

    public static void state(Incursion.State s) {
        if (s.start() != state.start() || s.impact() != state.impact() || !s.on()) {
            if (s.start() != state.start() || !s.on()) {
                braams = tears = 0;
            }
            heartPlayed = hushed = glassPlayed = struckSounded = false;
            ringIn = -1;
            IncursionSky.reset(s);
        }
        state = s;
    }

    static Incursion.State current() {
        return state;
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        state(Incursion.NONE);
        quake = lightning = 0;
    }

    // ---------------------------------------------------------------- where it is at

    /** The game's time now, with the part of a tick. */
    static double now() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0 : mc.level.getGameTime() + mc.getTimer().getGameTimeDeltaPartialTick(false);
    }

    /** Whether there is one, in the dimension this player is in. */
    public static boolean here() {
        Minecraft mc = Minecraft.getInstance();
        return state.on() && mc.level != null && mc.level.dimension().location().toString().equals(state.dimension());
    }

    static float smooth(float a, float b, float x) {
        float t = Mth.clamp((x - a) / (b - a), 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** 0 to 1 over the warning signs (1 once the other world shows). */
    static float prelude() {
        return here() ? (float) Mth.clamp((now() - state.start()) / Incursion.PRELUDE, 0, 1) : 0;
    }

    /** 0 to 1: how far it has come. */
    public static float approach() {
        return here() ? state.approach(now()) : 0;
    }

    /** The fade after a stop: 1 before it, to 0. */
    static float stopping() {
        return state.stop() > 0 ? 1 - (float) Mth.clamp((now() - state.stop()) / Incursion.FADE_OUT, 0, 1) : 1;
    }

    /** 0 to 1: how much of the other world shows (faded in at its reveal, out after a stop; gone at the strike). */
    static float shown() {
        if (!here() || struck()) {
            return 0;
        }
        float in = (float) Mth.clamp((now() - state.reveal()) / Incursion.FADE_IN, 0, 1);
        return in * stopping();
    }

    /** 0 to 1 over the slowed last seconds; 0 without an impact. */
    static float rush() {
        return here() && state.impact() > 0 ? (float) Mth.clamp((now() - state.impact()) / Incursion.RUSH, 0, 1) : 0;
    }

    /** Whether the silence before the strike has fallen. */
    static boolean hushNow() {
        return here() && state.impact() > 0 && now() >= state.impact() + Incursion.RUSH && !struck();
    }

    /** Whether the impact has struck (the other worlds are gone). */
    static boolean struck() {
        return here() && state.struck(now());
    }

    /** Ticks since the impact struck (-1 before it). */
    static double sinceStrike() {
        return struck() ? now() - state.impact() - Incursion.STRIKE : -1;
    }

    /** The white of the impact: blinding for half of it, clearing over the other half. */
    static float white() {
        double s = sinceStrike();
        if (s < 0) {
            return 0;
        }
        int half = Incursion.WHITE / 2;
        return s < half ? 1 : 1 - smooth(half, Incursion.WHITE, (float) s);
    }

    /** 0 to 1: the world after: ashes, grey, silence (from the white clearing to the game master's stop). */
    static float ash() {
        double s = sinceStrike();
        return s < 0 ? 0 : smooth(Incursion.WHITE * .45f, Incursion.WHITE, (float) s) * stopping();
    }

    /** 0 to 1: how wrong the sky has gone (red or green, dark). */
    public static float red() {
        if (!here() || struck()) {
            return 0;
        }
        float pre = prelude() * .22f;
        float r = (.18f + .82f * smooth(0, .85f, approach())) * shown();
        return Math.max(pre * stopping(), Mth.lerp(rush(), r, 1));
    }

    /** 0 to 1: how much the other worlds' air burns where it meets ours. */
    static float heat() {
        return Math.min(1, smooth(.7f, 1, approach()) + rush());
    }

    /** 0 to 1: how thick the storm over our sky. */
    static float storm() {
        if (struck()) {
            return 0;
        }
        return Math.max(smooth(.04f, .45f, approach()) * shown(), Math.max(rush(), prelude() * .25f * stopping()));
    }

    /** 0 to 1: how far the tears in our sky have opened. */
    static float torn() {
        if (struck()) {
            return 0;
        }
        return Math.min(1, smooth(.7f, 1, approach()) + rush() * .3f) * shown();
    }

    /** 0 to 1: how thick the haze over the land. */
    static float haze() {
        if (struck()) {
            return Math.max(white() * .9f, ash() * .75f);
        }
        return (.08f + .55f * smooth(.1f, 1, approach())) * shown() + rush() * .3f + prelude() * .1f * stopping();
    }

    /** 0 to 1: how many embers drift down. */
    static float embers() {
        if (struck()) {
            return 0;
        }
        return smooth(.45f, 1, approach()) * shown();
    }

    /** 0 to 1: the rain of fire of its last minutes. */
    static float fireRain() {
        return struck() ? 0 : smooth(.92f, .99f, approach()) * shown();
    }

    /** Whether the game's own blocky clouds are hidden (the incursion's storm, or the ash, take the sky). */
    public static boolean hideClouds() {
        return here() && (storm() > .05f || prelude() > .3f || ash() > .05f || white() > 0);
    }

    /** How much of the film's grade is on the picture. */
    static float grading() {
        if (!here()) {
            return 0;
        }
        if (struck()) {
            return Math.max(white(), ash());
        }
        return Math.max(Math.max((.45f + .55f * smooth(0, .6f, approach())) * shown(), rush()), prelude() * .4f * stopping());
    }

    /** The film's bands: its reveal, its climax, its impact and the white. */
    static float bars() {
        if (!here()) {
            return 0;
        }
        double sinceReveal = now() - state.reveal();
        float reveal = sinceReveal > -40 && sinceReveal < 260 ? smooth(-40, 0, (float) sinceReveal) * (1 - smooth(200, 260, (float) sinceReveal)) : 0;
        float climax = smooth(.93f, .97f, approach()) * shown();
        double s = sinceStrike();
        float end = state.impact() > 0 ? (s < 0 ? 1 : 1 - smooth(Incursion.WHITE + 100, Incursion.WHITE + 200, (float) s)) : 0;
        return Math.max(reveal, Math.max(climax, end)) * (state.stop() > 0 && state.impact() == 0 ? stopping() : 1);
    }

    /** The colours of its style: the burning (or the sorcerer's) light. */
    static int heatColour() {
        return state.style() == Incursion.GREEN ? 0x5AFF8C : 0xFF5F28;
    }

    // ---------------------------------------------------------------- sound

    /** A looped sound (the drone of the worlds grinding; the wind over the ashes), its loudness followed each tick. */
    private static final class Loop extends AbstractTickableSoundInstance {
        private final boolean ashes;

        Loop(SoundEvent sound, boolean ashes) {
            super(sound, SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
            this.ashes = ashes;
            this.looping = true;
            this.delay = 0;
            this.volume = .01f;
            this.relative = true;
            this.attenuation = SoundInstance.Attenuation.NONE;
        }

        @Override
        public void tick() {
            if (!here() || (ashes ? ash() <= .01f && sinceStrike() > Incursion.WHITE : hushNow() || struck())) {
                stop();
                return;
            }
            if (ashes) {
                this.volume = Math.max(.01f, .7f * Math.max(ash(), white() * .3f));
            } else {
                float a = approach();
                float pre = prelude() * .35f;
                this.volume = Math.max(.01f, Math.max(pre, (.3f + .7f * a) * shown()) * stopping());
                this.pitch = 1 - .06f * a;
            }
        }
    }

    private static void play(SoundEvent sound, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        quake *= .955f;
        lightning *= .72f;
        if (!here() || mc.isPaused()) {
            return;
        }
        float a = approach(), shown = shown();
        boolean coming = state.impact() == 0 && state.stop() == 0;
        if (!struck() && !hushNow() && (prelude() > .02f || shown > .01f) && (drone == null || !mc.getSoundManager().isActive(drone))) {
            drone = new Loop(ModSounds.INCURSION_DRONE.get(), false);
            mc.getSoundManager().play(drone);
        }
        // A deep hit as it is revealed, half way, and as it comes near
        float[] steps = {0, .5f, .86f};
        if (coming && braams < steps.length && now() >= state.reveal() && a >= steps[braams]) {
            play(ModSounds.INCURSION_BRAAM.get(), braams == 2 ? .9f : 1, .95f);
            braams++;
        }
        if (coming && now() >= state.reveal()) {
            if (a > .3f && RANDOM.nextFloat() < .0012f + .012f * a * a) {
                quake = Math.min(1.3f, quake + .8f + .4f * a);
                play(ModSounds.INCURSION_QUAKE.get(), .85f + RANDOM.nextFloat() * .2f, .4f + .6f * a);
            }
            if (a > .2f && RANDOM.nextFloat() < .003f + .035f * a * a) {
                IncursionSky.bolt(RANDOM);
                lightning = 1;
                play(ModSounds.INCURSION_THUNDER.get(), .8f + RANDOM.nextFloat() * .35f, .35f + .55f * a);
            }
            float[] at = IncursionSky.TEARS_AT;
            if (tears < at.length && a >= at[tears]) {
                play(ModSounds.INCURSION_CRACK.get(), .85f + tears * .04f, 1);
                lightning = Math.max(lightning, .7f);
                tears++;
            }
        }
        // The impact: one's own heart in the slowed last seconds; silence; the screen breaking; the strike; the ringing
        if (state.impact() > 0) {
            double since = now() - state.impact();
            if (!heartPlayed && since < Incursion.RUSH) {
                heartPlayed = true;
                play(ModSounds.INCURSION_RUSH.get(), .7f, .8f);
                play(ModSounds.INCURSION_HEARTBEAT.get(), 1, 1);
            }
            if (hushNow() && !hushed) {
                hushed = true;
                mc.getSoundManager().stop();                    // silence: everything, the music too
            }
            if (!glassPlayed && since >= Incursion.STRIKE - 8 && since < Incursion.STRIKE + 20) {
                glassPlayed = true;
                play(ModSounds.INCURSION_GLASS.get(), 1, 1);
            }
            if (struck() && !struckSounded) {
                struckSounded = true;
                if (sinceStrike() < 40) {
                    play(ModSounds.INCURSION_IMPACT.get(), 1, 1);
                    ringIn = 30;
                    quake = 1.6f;
                }
            }
        }
        if (ringIn > 0 && --ringIn == 0) {
            play(ModSounds.INCURSION_RING.get(), 1, .9f);
        }
        if (struck() && sinceStrike() > Incursion.WHITE * .35f && ash() > .01f && (wind == null || !mc.getSoundManager().isActive(wind))) {
            wind = new Loop(ModSounds.INCURSION_WIND.get(), true);
            mc.getSoundManager().play(wind);
        }
        IncursionSky.tick(RANDOM);
    }

    // ---------------------------------------------------------------- the camera, the haze

    /** How much the camera is turned to the other world: as it is revealed, and in the slowed last seconds. */
    private static float directed() {
        if (!here() || state.stop() > 0) {
            return 0;
        }
        double sinceReveal = now() - state.reveal();
        float reveal = sinceReveal >= 0 && sinceReveal < 100 ? smooth(0, 25, (float) sinceReveal) * (1 - smooth(70, 100, (float) sinceReveal)) : 0;
        float last = 0;
        if (state.impact() > 0 && !struck()) {
            double t = now() - state.impact();
            last = smooth(0, 20, (float) t);
        }
        return Math.max(reveal, last);
    }

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        if (!here()) {
            return;
        }
        float d = directed();
        if (d > 0) {
            Vector3f dir = IncursionSky.directions()[0];
            float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z)), pitch = (float) -Math.toDegrees(Math.asin(Mth.clamp(dir.y, -1, 1))) + 8;
            event.setYaw(event.getYaw() + Mth.wrapDegrees(yaw - event.getYaw()) * d);
            event.setPitch(Mth.lerp(d, event.getPitch(), pitch));
        }
        float a = approach();
        float strength = (a * a * a * .5f + quake * 1.5f + rush() * rush() * 2.2f + white() * 2.5f * (1 - smooth(0, 200, (float) sinceStrike()))) * Math.max(shown(), white());
        double t = System.currentTimeMillis() / 1000.0;
        float lean = a * a * shown() * .6f;
        event.setRoll(event.getRoll() + (float) Math.sin(t * .37) * lean);
        if (strength <= .01f || hushNow()) {
            return;
        }
        event.setYaw(event.getYaw() + (float) (Math.sin(t * 31) + Math.sin(t * 17.3)) * .35f * strength);
        event.setPitch(event.getPitch() + (float) (Math.sin(t * 37) + Math.sin(t * 13.7)) * .35f * strength);
        event.setRoll(event.getRoll() + (float) Math.sin(t * 23) * .45f * strength);
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        float h = haze();
        if (h <= .005f || event.getMode() != FogRenderer.FogMode.FOG_TERRAIN) {
            return;
        }
        event.setFarPlaneDistance(Mth.lerp(h * .82f, event.getFarPlaneDistance(), 34));
        event.setNearPlaneDistance(Mth.lerp(h * .8f, event.getNearPlaneDistance(), 0));
        event.setFogShape(FogShape.SPHERE);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        float ashes = Math.max(ash(), white() * .5f);
        float r = Math.min(.8f, red() * .85f + haze() * .2f);
        if (r <= .005f && ashes <= .005f) {
            return;
        }
        boolean green = state.style() == Incursion.GREEN;
        float day = IncursionSky.day();
        float k = .35f + .65f * day;
        if (ashes > r) {
            float g = (.38f + .12f * day);
            event.setRed(Mth.lerp(ashes, event.getRed(), g * 1.05f));
            event.setGreen(Mth.lerp(ashes, event.getGreen(), g));
            event.setBlue(Mth.lerp(ashes, event.getBlue(), g * .95f));
            return;
        }
        event.setRed(Mth.lerp(r, event.getRed(), (green ? .12f : .46f) * k));
        event.setGreen(Mth.lerp(r, event.getGreen(), (green ? .3f : .2f) * k));
        event.setBlue(Mth.lerp(r, event.getBlue(), (green ? .18f : .15f) * k));
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            IncursionSky.renderSky(event);
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            IncursionSky.renderNear(event);
        }
    }

    // ---------------------------------------------------------------- the picture

    @SubscribeEvent
    public static void onRegisterLayers(RegisterGuiLayersEvent event) {
        event.registerBelowAll(ArcanesOublies.id("incursion_grade"), IncursionClient::gradeLayer);
        event.registerAboveAll(ArcanesOublies.id("incursion_frame"), IncursionClient::frameLayer);
    }

    private static void gradeLayer(GuiGraphics g, DeltaTracker delta) {
        float amount = grading();
        if (amount < .005f || gradeFailed) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight();
        try {
            if (grade == null) {
                grade = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(),
                        ArcanesOublies.id("shaders/post/incursion_grade.json"));
                gradeW = gradeH = -1;
            }
            if (w != gradeW || h != gradeH) {
                grade.resize(w, h);
                gradeW = w;
                gradeH = h;
            }
            g.flush();
            float a = approach(), r = rush(), ashes = ash(), wt = white();
            boolean green = state.style() == Incursion.GREEN;
            float slow = r * (hushNow() ? 1 : r);
            grade.setUniform("Amount", amount);
            grade.setUniform("Time", (float) (now() / 20.0 % 1000));
            grade.setUniform("Contrast", Mth.lerp(ashes, 1.04f + .14f * a + .1f * r, .94f));
            grade.setUniform("Saturation", Mth.lerp(ashes, .86f - .22f * a - .35f * slow, .42f));
            grade.setUniform("Teal", Mth.lerp(ashes, .45f + .25f * a, .3f));
            grade.setUniform("Warm", Mth.lerp(ashes, .45f + .35f * a + .3f * r, .1f));
            grade.setUniform("TintR", ashes > .5f ? .95f : green ? .82f : 1.0f);
            grade.setUniform("TintG", ashes > .5f ? .96f : green ? 1.0f : .8f);
            grade.setUniform("TintB", ashes > .5f ? 1.0f : green ? .84f : .7f);
            grade.setUniform("Glow", .45f + .6f * a + r + wt);
            grade.setUniform("Aberration", quake * 1.4f + r * 2.2f + wt * 2 + a * a * a * a * .8f);
            grade.setUniform("Vignette", .3f + .3f * a + .45f * slow + .2f * ashes);
            grade.setUniform("Grain", .028f + .02f * a + .03f * ashes);
            float eclipse = IncursionSky.eclipse();
            grade.setUniform("Exposure", hushNow() ? .55f : (1 - .14f * a * (1 - r)) * (1 - .45f * eclipse) + lightning * .45f - .1f * ashes);
            grade.setUniform("Flash", wt);
            grade.process(delta.getGameTimeDeltaPartialTick(false));
        } catch (Exception e) {
            gradeFailed = true;
            ArcanesOublies.LOGGER.warn("The incursion's film grade could not be used; the game goes on without it", e);
            if (grade != null) {
                grade.close();
                grade = null;
            }
        }
        mc.getMainRenderTarget().bindWrite(false);
    }

    /** Whether the film's grade has worked (for the smoke test). */
    public static boolean gradeWorking() {
        return grade != null && !gradeFailed;
    }

    private static void frameLayer(GuiGraphics g, DeltaTracker delta) {
        if (!here()) {
            return;
        }
        int w = g.guiWidth(), h = g.guiHeight();
        IncursionSky.flare(g, w, h);
        titles(g, w, h);
        // The screen breaking, the instant before the strike
        double toStrike = state.impact() > 0 ? state.impact() + Incursion.STRIKE - now() : -1;
        if (toStrike > 0 && toStrike <= 8) {
            RenderSystem.enableBlend();
            g.blit(CRACK, 0, 0, 0, 0, w, h, w, h);
        }
        float wt = white();
        if (wt > .002f) {
            g.fill(0, 0, w, h, (int) (255 * wt) << 24 | 0xFFF6EE);
        }
        Cinema.bars(g, w, h, bars());
    }

    // ---------------------------------------------------------------- the film's words

    private static void titles(GuiGraphics g, int w, int h) {
        if (state.impact() > 0 || state.stop() > 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        double t = now();
        // Its title as it is revealed
        double sinceReveal = t - state.reveal();
        if (sinceReveal > 30 && sinceReveal < 190) {
            float f = smooth(30, 60, (float) sinceReveal) * (1 - smooth(150, 190, (float) sinceReveal));
            big(g, font, Component.translatable("rp.arcanes_oublies.incursion.title").getString(), w / 2, h / 2 - 10, 4f, f, 0xF4EEE6);
        }
        // Countdowns at a few moments, then the worlds touching
        double remaining = state.reveal() + state.duration() - t;
        int[] marks = {state.duration() / 2, 6000, 2400, 1200, 600, 200};
        for (int m : marks) {
            if (m <= 0 || m >= state.duration()) {
                continue;
            }
            if (remaining <= m && remaining > m - 110) {
                float f = smooth(0, 15, (float) (m - remaining)) * (1 - smooth(90, 110, (float) (m - remaining)));
                int secs = (int) Math.ceil(Math.max(0, remaining) / 20);
                String clock = String.format("%02d:%02d", secs / 60, secs % 60);
                big(g, font, Component.translatable("rp.arcanes_oublies.incursion.contact", clock).getString(), w / 2, h / 2 + 30, 2.2f, f, 0xFFDDCC);
                break;
            }
        }
        if (remaining <= 0 && remaining > -140) {
            float f = smooth(0, 20, (float) -remaining) * (1 - smooth(110, 140, (float) -remaining));
            big(g, font, Component.translatable("rp.arcanes_oublies.incursion.touch").getString(), w / 2, h / 2 + 30, 2.6f, f, 0xFFE6D6);
        }
        // Emergency broadcasts, one now and then while it comes
        if (sinceReveal > 300 && remaining > 0) {
            long cycle = (long) (sinceReveal / 700);
            double in = sinceReveal - cycle * 700;
            if (in < 150) {
                float f = smooth(0, 12, (float) in) * (1 - smooth(130, 150, (float) in));
                int a = (int) (255 * f);
                if (a > 4) {
                    String tag = Component.translatable("rp.arcanes_oublies.incursion.alert").getString();
                    String line = Component.translatable("rp.arcanes_oublies.incursion.news." + (cycle % 10)).getString();
                    int y = h - Cinema.band(h, Math.max(bars(), .5f)) - 34;
                    int x = 12;
                    g.fill(x - 4, y - 4, x + font.width(tag) + font.width(line) + 22, y + 12, (int) (a * .55f) << 24);
                    boolean blink = (System.currentTimeMillis() / 400) % 2 == 0;
                    g.drawString(font, "●", x, y, a << 24 | (blink ? 0xFF3030 : 0x801818), false);
                    g.drawString(font, tag, x + 10, y, a << 24 | 0xFF5050, false);
                    g.drawString(font, line, x + 16 + font.width(tag), y, a << 24 | 0xEDE6DA, false);
                }
            }
        }
    }

    /** Words drawn large and spaced like a film's title, centred at x, y. */
    private static void big(GuiGraphics g, Font font, String text, int x, int y, float scale, float fade, int rgb) {
        int a = (int) (255 * Mth.clamp(fade, 0, 1));
        if (a <= 4) {
            return;
        }
        StringBuilder spaced = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            spaced.append(text.charAt(i));
            if (i < text.length() - 1 && text.charAt(i) != ' ') {
                spaced.append(' ');
            }
        }
        String s = spaced.toString();
        int tw = font.width(s);
        // Never wider than the screen
        scale = Math.min(scale, g.guiWidth() * .9f / Math.max(1, tw));
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, s, -tw / 2 + 1, 1, (int) (a * .6f) << 24, false);
        g.drawString(font, s, -tw / 2, 0, a << 24 | rgb, false);
        g.pose().popPose();
    }
}
