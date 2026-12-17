package com.waylays.arcanes.rp.incursion.client;

import com.mojang.blaze3d.shaders.FogShape;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.rp.client.Cinema;
import com.waylays.arcanes.rp.incursion.Incursion;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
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

import java.util.Random;

/**
 * An incursion as each player lives it (see {@link Incursion}): where it is at, frame by frame, from the game's time;
 * its sound (the drone of the worlds grinding, swelling as they come; a deep hit as it appears and at each step
 * closer; quakes; the sky cracking; thunder with each bolt; the rush; the impact; the ringing in the ears after); the
 * ground shaking; the haze closing in; the picture graded like a film (shaders/post/incursion_grade.json), the film's
 * bands (the same as /narration's) closing in as it appears and for its climax; a white burn at the impact. The sky
 * itself is drawn by {@link IncursionSky}.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class IncursionClient {
    private static Incursion.State state = Incursion.NONE;
    private static final Random RANDOM = new Random();
    /** The ground heaving (a quake's jolt, dying away), a bolt's light over the sky (dying away fast). */
    static float quake, lightning;
    /** Which of the deep hits and the sky's cracks have sounded, for this incursion. */
    private static int braams, cracks;
    private static boolean rushed, struckSounded;
    private static int ringIn = -1;
    private static Drone drone;
    private static PostChain grade;
    private static boolean gradeFailed;
    private static int gradeW = -1, gradeH = -1;

    private IncursionClient() {}

    public static void state(Incursion.State s) {
        if (s.start() != state.start() || !s.on()) {
            braams = cracks = 0;
            rushed = struckSounded = false;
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

    /** 0 to 1: how far it has come. */
    public static float approach() {
        return here() ? (float) Mth.clamp((now() - state.start()) / state.duration(), 0, 1) : 0;
    }

    /** 0 to 1: how much of it shows (fading in at the start, out after a stop). */
    static float shown() {
        if (!here()) {
            return 0;
        }
        double t = now();
        float in = (float) Mth.clamp((t - state.start()) / Incursion.FADE_IN, 0, 1);
        float out = state.stop() > 0 ? 1 - (float) Mth.clamp((t - state.stop()) / Incursion.FADE_OUT, 0, 1) : 1;
        return in * out;
    }

    /** 0 to 1 over the rush before the impact; 0 without one. */
    static float rush() {
        return here() && state.impact() > 0 ? (float) Mth.clamp((now() - state.impact()) / Incursion.RUSH, 0, 1) : 0;
    }

    /** Whether the impact has struck (the other worlds are gone). */
    static boolean struck() {
        return here() && state.impact() > 0 && now() >= state.impact() + Incursion.RUSH;
    }

    /** 0 to 1 over the dust settling after the impact. */
    static float after() {
        return struck() ? (float) Mth.clamp((now() - state.impact() - Incursion.RUSH) / Incursion.AFTERMATH, 0, 1) : 0;
    }

    /** Ticks since the impact struck (-1 before it). */
    static double sinceStrike() {
        return struck() ? now() - state.impact() - Incursion.RUSH : -1;
    }

    /** 1 at the impact, to 0 over five seconds. */
    static float flash() {
        double s = sinceStrike();
        return s < 0 ? 0 : 1 - (float) Mth.clamp(s / 100, 0, 1);
    }

    /** 0 to 1: how wrong the sky has gone (red or green, dark). */
    public static float red() {
        if (!here()) {
            return 0;
        }
        if (struck()) {
            return .9f * (1 - smooth(.1f, 1, after()));
        }
        float r = (.15f + .85f * smooth(0, .85f, approach())) * shown();
        return Mth.lerp(rush(), r, 1);
    }

    /** 0 to 1: how much the other worlds' air burns where it meets ours. */
    static float heat() {
        return Math.min(1, smooth(.72f, 1, approach()) + rush());
    }

    /** 0 to 1: how thick the storm over our sky. */
    static float storm() {
        if (struck()) {
            return .95f * (1 - smooth(.3f, 1, after()));
        }
        return Math.max(smooth(.04f, .45f, approach()) * shown(), rush());
    }

    /** 0 to 1: how much of the sky's cracks show. */
    static float cracked() {
        if (struck()) {
            return 1 - smooth(0, .25f, after());
        }
        return Math.min(1, smooth(.8f, 1, approach()) * .75f + rush() * .5f) * shown();
    }

    /** 0 to 1: how thick the haze over the land. */
    static float haze() {
        if (struck()) {
            return .9f * (1 - smooth(.2f, 1, after()));
        }
        return (.08f + .55f * smooth(.1f, 1, approach())) * shown() + rush() * .3f;
    }

    /** 0 to 1: how many embers drift down. */
    static float embers() {
        if (struck()) {
            return 1 - smooth(.3f, 1, after());
        }
        return smooth(.45f, 1, approach()) * shown();
    }

    /** How much of the film's grade is on the picture. */
    static float grading() {
        if (!here()) {
            return 0;
        }
        if (struck()) {
            return 1 - smooth(.5f, 1, after());
        }
        return Math.max((.45f + .55f * smooth(0, .6f, approach())) * shown(), rush());
    }

    /** The film's bands: as it first appears, for its climax, and for the impact and a while after. */
    static float bars() {
        if (!here()) {
            return 0;
        }
        double since = now() - state.start();
        float intro = since < 200 ? smooth(0, 30, (float) since) * (1 - smooth(140, 200, (float) since)) : 0;
        float climax = smooth(.93f, .97f, approach()) * shown();
        double s = sinceStrike();
        float end = state.impact() > 0 ? (s < 0 ? 1 : 1 - smooth(140, 200, (float) s)) : 0;
        return Math.max(intro, Math.max(climax, end));
    }

    /** The colours of its style: the burning (or the sorcerer's) light, the sky near it, the haze. */
    static int heatColour() {
        return state.style() == Incursion.GREEN ? 0x5AFF8C : 0xFF5F28;
    }

    // ---------------------------------------------------------------- sound

    /** The drone of the worlds grinding: looped, swelling as they come, gone at the impact. */
    private static final class Drone extends AbstractTickableSoundInstance {
        Drone(SoundEvent sound) {
            super(sound, SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
            this.looping = true;
            this.delay = 0;
            this.volume = .01f;
            this.relative = true;
            this.attenuation = SoundInstance.Attenuation.NONE;
        }

        @Override
        public void tick() {
            if (!here() || struck()) {
                stop();
                return;
            }
            float a = approach();
            this.volume = Math.max(.01f, (.3f + .7f * a) * Math.max(shown(), .02f) * (1 - rush() * .8f));
            this.pitch = 1 - .06f * a;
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
        if (!struck() && shown > .01f && (drone == null || !mc.getSoundManager().isActive(drone))) {
            drone = new Drone(ModSounds.INCURSION_DRONE.get());
            mc.getSoundManager().play(drone);
        }
        // A deep hit as it appears, half way, and as it comes near
        float[] steps = {.0f, .5f, .86f};
        if (braams < steps.length && state.impact() == 0 && state.stop() == 0 && a >= steps[braams] && shown > .05f) {
            play(ModSounds.INCURSION_BRAAM.get(), braams == 2 ? .9f : 1, .9f);
            braams++;
        }
        if (state.impact() == 0 && state.stop() == 0) {
            // Quakes, more and more often
            if (a > .3f && RANDOM.nextFloat() < .0012f + .012f * a * a) {
                quake = Math.min(1.3f, quake + .8f + .4f * a);
                play(ModSounds.INCURSION_QUAKE.get(), .85f + RANDOM.nextFloat() * .2f, .4f + .6f * a);
            }
            // Bolts between the worlds and our sky
            if (a > .22f && RANDOM.nextFloat() < .002f + .03f * a * a) {
                IncursionSky.bolt(RANDOM);
                lightning = 1;
                play(ModSounds.INCURSION_THUNDER.get(), .8f + RANDOM.nextFloat() * .35f, .35f + .55f * a);
            }
            // The sky cracking, each time it opens further
            float[] at = {.84f, .9f, .95f, .985f};
            if (cracks < at.length && a >= at[cracks]) {
                play(ModSounds.INCURSION_CRACK.get(), .9f + cracks * .05f, 1);
                lightning = Math.max(lightning, .6f);
                cracks++;
            }
        }
        if (state.impact() > 0 && !rushed) {
            rushed = true;
            play(ModSounds.INCURSION_RUSH.get(), 1, 1);
        }
        if (struck() && !struckSounded) {
            struckSounded = true;
            play(ModSounds.INCURSION_IMPACT.get(), 1, 1);
            ringIn = 14;
            quake = 1.6f;
        }
        if (ringIn > 0 && --ringIn == 0) {
            play(ModSounds.INCURSION_RING.get(), 1, .8f);
        }
        IncursionSky.tick(RANDOM);
    }

    // ---------------------------------------------------------------- the camera, the haze

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        if (!here()) {
            return;
        }
        float a = approach();
        float strength = (a * a * a * .5f + quake * 1.5f + rush() * rush() * 2.6f + flash() * 3.5f) * Math.max(shown(), flash());
        double t = System.currentTimeMillis() / 1000.0;
        // A slow unease (the horizon leaning), then the shaking
        float lean = a * a * shown() * .6f;
        event.setRoll(event.getRoll() + (float) Math.sin(t * .37) * lean);
        if (strength <= .01f) {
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
        event.setFarPlaneDistance(Mth.lerp(h * .8f, event.getFarPlaneDistance(), 36));
        event.setNearPlaneDistance(Mth.lerp(h * .8f, event.getNearPlaneDistance(), 0));
        event.setFogShape(FogShape.SPHERE);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        float r = Math.min(.8f, red() * .85f + haze() * .2f);
        if (r <= .005f) {
            return;
        }
        boolean green = state.style() == Incursion.GREEN;
        Minecraft mc = Minecraft.getInstance();
        float day = mc.level == null ? 1 : smooth(-.15f, .25f, Mth.cos(mc.level.getTimeOfDay(mc.getTimer().getGameTimeDeltaPartialTick(false)) * Mth.TWO_PI));
        float k = .35f + .65f * day;
        event.setRed(Mth.lerp(r, event.getRed(), (green ? .12f : .46f) * k));
        event.setGreen(Mth.lerp(r, event.getGreen(), (green ? .3f : .2f) * k));
        event.setBlue(Mth.lerp(r, event.getBlue(), (green ? .18f : .15f) * k));
    }

    // ---------------------------------------------------------------- the sky, the embers

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            IncursionSky.renderSky(event);
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            IncursionSky.renderEmbers(event);
        }
    }

    // ---------------------------------------------------------------- the picture: the film's grade, its bands, the flare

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
            float a = approach(), r = rush();
            boolean green = state.style() == Incursion.GREEN;
            grade.setUniform("Amount", amount);
            grade.setUniform("Time", (float) (now() / 20.0 % 1000));
            grade.setUniform("Contrast", 1.04f + .14f * a + .1f * r);
            grade.setUniform("Saturation", .86f - .22f * a);
            grade.setUniform("Teal", .45f + .25f * a);
            grade.setUniform("Warm", .45f + .35f * a + .3f * r);
            grade.setUniform("TintR", green ? .82f : 1.0f);
            grade.setUniform("TintG", green ? 1.0f : .8f);
            grade.setUniform("TintB", green ? .84f : .7f);
            grade.setUniform("Glow", .45f + .6f * a + r + flash());
            grade.setUniform("Aberration", quake * 1.4f + r * 2.2f + flash() * 3 + a * a * a * a * .8f);
            grade.setUniform("Vignette", .3f + .3f * a + .2f * r);
            grade.setUniform("Grain", .028f + .02f * a);
            // Darker as it comes, much darker when it hides the sun; lit up by the bolts and the rush
            grade.setUniform("Exposure", (1 - .14f * a * (1 - r)) * (1 - .45f * IncursionSky.eclipse()) + lightning * .45f + r * r * .6f);
            grade.setUniform("Flash", Math.max(flash() * flash(), r * r * r * .7f));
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
        Cinema.bars(g, w, h, bars());
    }
}
