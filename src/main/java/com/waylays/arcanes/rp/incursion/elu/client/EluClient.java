package com.waylays.arcanes.rp.incursion.elu.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.registry.ModItems;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.rp.client.Cinema;
import com.waylays.arcanes.rp.incursion.client.IncursionClient;
import com.waylays.arcanes.rp.incursion.elu.Elu;
import com.waylays.arcanes.rp.incursion.elu.EluWorld;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

/**
 * An incursion's chosen one's film, on their screen (see {@link Elu}): before the impact, green threads creeping over
 * their screen and the bureau's warnings flashing through it; then at the End of Time its title cards, the bureau's
 * orange terminal over the picture (where they are, the loom's overload, the attempt, the time left, their grip), the
 * narration typed a letter at a time, the loom's hum and the bureau's alarm, the clocks; at the loom, aiming and holding,
 * the threads throwing their aim off, their body torn by it (light streaking off them); the explosion's flash and time
 * winding back; the green surge, the throne's last title. The picture graded like a film all through. The world's own
 * part is {@link EluSky}; the film's camera {@link EluCamera}.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class EluClient {
    private static final ResourceLocation CREEP = ArcanesOublies.id("textures/environment/elu/creep.png");
    private static final ResourceLocation GRAIN = ArcanesOublies.id("textures/environment/elu/grain.png");
    private static final ResourceLocation GLOW = ArcanesOublies.id("textures/environment/incursion/glow.png");
    /** The bureau's orange. */
    private static final int ORANGE = 0xFF7A2A, ORANGE_DIM = 0x9A4618;
    private static final Random RANDOM = new Random();
    private static Elu.Scene scene = Elu.Scene.IDLE;
    private static int lastPhase = Elu.NONE;
    private static boolean lastLooped;
    /** The narration: what is to be told, what is being told now (its words, when it began). */
    private static final Deque<String> LINES = new ArrayDeque<>();
    private static String telling;
    private static double tellingFrom;
    private static int typed;
    /** A glitch of time on the screen until then (game time). */
    private static double glitchUntil = -1;
    /** The threads pulling at one's aim: the drift now, a shove under way. */
    private static float pushYaw, pushPitch, shoveYaw, shovePitch;
    private static int shoveLeft;
    private static Loop hum, strain;
    private static PostChain grade;
    private static boolean gradeFailed;
    private static int gradeW = -1, gradeH = -1;

    private EluClient() {}

    // ---------------------------------------------------------------- from the server

    public static void scene(Elu.Scene s) {
        scene = s;
        if (s.phase() == Elu.NONE) {
            LINES.clear();
            telling = null;
            EluCamera.release();
        }
    }

    public static void line(Elu.Line l) {
        LINES.add(l.arg().isEmpty() ? Component.translatable(l.key()).getString() : Component.translatable(l.key(), l.arg()).getString());
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        scene(Elu.Scene.IDLE);
    }

    // ---------------------------------------------------------------- where it is at

    static double now() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0 : mc.level.getGameTime() + mc.getTimer().getGameTimeDeltaPartialTick(false);
    }

    /** Whether this player is at the End of Time, living the scene. */
    public static boolean inScene() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.level.dimension() == EluWorld.DIMENSION && scene.phase() != Elu.NONE;
    }

    /** Whether this player is the incursion's chosen one, in its dimension (before being taken). */
    public static boolean isChosen() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && IncursionClient.here() && mc.player.getUUID().toString().equals(IncursionClient.current().elu());
    }

    static int phase() {
        return inScene() ? scene.phase() : Elu.NONE;
    }

    /** Ticks into the phase. */
    static float t() {
        return (float) (now() - scene.since());
    }

    static float grip() {
        return scene.grip();
    }

    static float smooth(float a, float b, float x) {
        return EluSky.smooth(a, b, x);
    }

    /** 0 to 1: how far the attempt's time has run (the loom failing more and more). */
    static float stress() {
        int p = phase();
        if (p == Elu.GANTRY || p == Elu.ATTEMPT) {
            return Mth.clamp(1 - (float) ((scene.deadline() - now()) / Elu.ATTEMPT_TIME), 0, 1) * .8f + scene.grip() * .4f;
        }
        return p == Elu.FAIL && t() < 22 ? 1 : 0;
    }

    /** 0 to 1: the void turned green (once the branches are gathered). */
    static float green() {
        int p = phase();
        return p == Elu.THRONE ? 1 : p == Elu.SUCCESS ? smooth(150, 300, t()) : 0;
    }

    /** 0 to 1: the threads gathered behind the throne. */
    static float gathered() {
        int p = phase();
        return p == Elu.THRONE ? 1 : p == Elu.SUCCESS ? smooth(150, 280, t()) : 0;
    }

    /** How far along the threads the green has run (0: none yet, past 1: all). */
    static float greenWave() {
        int p = phase();
        return p == Elu.THRONE ? 1.3f : p == Elu.SUCCESS ? smooth(0, 70, t()) * 1.3f : 0;
    }

    static float threadsShown() {
        int p = phase();
        if (p == Elu.FAIL) {
            float t = t();
            return t < 20 ? 1 : .35f + .65f * smooth(60, 170, t);
        }
        return p == Elu.NONE ? 0 : 1;
    }

    /** 0 to 1 through an explosion (0 when there is none). */
    static float blast() {
        int p = phase();
        float t = t();
        if (p == Elu.FAIL && t >= 20 && t <= 110) {
            return (t - 20) / 90;
        }
        if (p == Elu.SUCCESS && t >= 70 && t <= 170) {
            return (t - 70) / 100;
        }
        return 0;
    }

    static boolean blastGreen() {
        return phase() == Elu.SUCCESS;
    }

    /** 0 to 1: the loom still there (torn apart at the success). */
    static float loomAlive() {
        int p = phase();
        return p == Elu.THRONE ? 0 : p == Elu.SUCCESS ? 1 - smooth(70, 150, t()) : 1;
    }

    /** Whether one is aiming at the loom's heart. */
    static boolean aiming() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return false;
        }
        Vec3 eye = mc.player.getEyePosition(), to = EluWorld.HEART.subtract(eye).normalize();
        double cos = mc.player.getViewVector(1).dot(to);
        return Math.toDegrees(Math.acos(Mth.clamp(cos, -1, 1))) < Elu.AIM;
    }

    static double distanceToHeart() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? 999 : mc.player.position().distanceTo(EluWorld.HEART);
    }

    /** 0 to 1: one's body torn by the loom (near it, at an attempt). */
    static float torn() {
        int p = phase();
        if (p != Elu.GANTRY && p != Elu.ATTEMPT) {
            return 0;
        }
        return smooth(85, 18, (float) distanceToHeart()) * (.7f + .3f * scene.grip());
    }

    /** 0 to 1: time winding back (the end of a failure). */
    static float rewinding() {
        return phase() == Elu.FAIL ? smooth(Elu.REWIND_AT, Elu.REWIND_AT + 12, t()) * (1 - smooth(Elu.FAIL_TIME - 8, Elu.FAIL_TIME, t())) : 0;
    }

    /** 0 to 1: the green creeping over the chosen one's screen before the impact. */
    static float creep() {
        if (!isChosen()) {
            return 0;
        }
        return Math.min(1, smooth(.78f, 1, IncursionClient.approach()) + IncursionClient.rush());
    }

    // ---------------------------------------------------------------- sound

    /** A looped sound (the loom's hum; the strain of holding on), its loudness followed each tick. */
    private static final class Loop extends AbstractTickableSoundInstance {
        private final boolean straining;

        Loop(SoundEvent sound, boolean straining) {
            super(sound, SoundSource.MASTER, SoundInstance.createUnseededRandom());
            this.straining = straining;
            this.looping = true;
            this.delay = 0;
            this.volume = .01f;
            this.relative = true;
            this.attenuation = SoundInstance.Attenuation.NONE;
        }

        @Override
        public void tick() {
            if (!inScene()) {
                stop();
                return;
            }
            if (straining) {
                boolean on = phase() == Elu.ATTEMPT;
                this.volume = on ? Math.max(.01f, .3f + .7f * scene.grip()) : .01f;
                this.pitch = .9f + .3f * scene.grip();
                if (!on && phase() != Elu.GANTRY) {
                    stop();
                }
            } else {
                int p = phase();
                float near = smooth(160, 20, (float) distanceToHeart());
                float v = p == Elu.THRONE ? .25f : p == Elu.SUCCESS ? .2f * (1 - smooth(60, 140, t())) : .15f + .65f * near;
                this.volume = Math.max(.01f, v);
                this.pitch = p == Elu.THRONE ? .75f : 1 + .15f * stress();
            }
        }
    }

    private static void play(SoundEvent sound, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused()) {
            return;
        }
        aura(mc);
        // Before the impact: the bureau's warnings flashing over the chosen one's screen
        float creep = creep();
        if (creep > .25f && glitchUntil < now() && RANDOM.nextFloat() < .006f * creep) {
            glitch(10);
        }
        if (!inScene()) {
            EluCamera.release();
            return;
        }
        int p = phase();
        float t = t();
        if (p != lastPhase) {
            enterPhase(p);
            lastPhase = p;
        }
        if (scene.looped() && !lastLooped) {
            glitch(16);
        }
        lastLooped = scene.looped();
        if (hum == null || !mc.getSoundManager().isActive(hum)) {
            hum = new Loop(ModSounds.ELU_HUM.get(), false);
            mc.getSoundManager().play(hum);
        }
        // The corridor's clocks, ticking
        if (p == Elu.BUREAU && mc.player.getZ() > EluWorld.CORRIDOR_FROM && mc.player.getZ() < EluWorld.ARCHIVES_FROM && mc.level.getGameTime() % 20 == 0) {
            play(ModSounds.ELU_TICK.get(), mc.level.getGameTime() % 40 == 0 ? 1 : .85f, .35f);
        }
        // The alarm once the time runs short
        if ((p == Elu.GANTRY || p == Elu.ATTEMPT) && scene.deadline() - now() < 800 && mc.level.getGameTime() % 50 == 0) {
            play(ModSounds.ELU_ALARM.get(), 1, .55f);
        }
        if (p == Elu.ATTEMPT) {
            boolean holding = mc.options.keyUse.isDown() && mc.screen == null && aiming();
            PacketDistributor.sendToServer(new Elu.Grip(holding));
            if (strain == null || !mc.getSoundManager().isActive(strain)) {
                strain = new Loop(ModSounds.ELU_STRAIN.get(), true);
                mc.getSoundManager().play(strain);
            }
        }
        pull(mc, p);
        torn(mc);
        // The film's moments
        int ti = (int) t;
        if (p == Elu.FAIL) {
            if (ti == 20) {
                play(ModSounds.ELU_EXPLOSION.get(), 1, 1);
            } else if (ti == Elu.REWIND_AT) {
                play(ModSounds.ELU_REWIND.get(), 1, 1);
            }
        } else if (p == Elu.SUCCESS) {
            if (ti == 70) {
                play(ModSounds.ELU_EXPLOSION.get(), .8f, 1);
            } else if (ti == 150) {
                play(ModSounds.ELU_BRANCHES.get(), 1, 1);
            }
        }
        // Seated on the throne for good: not the game's own word about getting off
        if (p == Elu.THRONE && t < 120) {
            mc.gui.setOverlayMessage(Component.empty(), false);
        }
        narration(mc);
        EluCamera.tick(mc);
    }

    private static void enterPhase(int p) {
        switch (p) {
            case Elu.ARRIVAL -> {
                glitch(20);
                play(ModSounds.ELU_GLITCH.get(), .8f, 1);
            }
            case Elu.DOOR -> play(ModSounds.ELU_DOOR.get(), 1, 1);
            case Elu.GANTRY -> play(ModSounds.INCURSION_HEARTBEAT.get(), 1.1f, .7f);
            case Elu.SUCCESS -> play(ModSounds.ELU_SURGE.get(), 1, 1);
            case Elu.THRONE -> play(ModSounds.ELU_THRONE.get(), 1, 1);
            default -> {
            }
        }
    }

    private static void glitch(int ticks) {
        glitchUntil = now() + ticks;
        play(ModSounds.ELU_GLITCH.get(), .9f + RANDOM.nextFloat() * .3f, .6f);
    }

    /**
     * The threads pulling at one's aim while one holds on (and a little on the gantry near the loom): a drift, and now
     * and then a hard shove that must be fought back.
     */
    private static void pull(Minecraft mc, int p) {
        if (p != Elu.ATTEMPT && p != Elu.GANTRY) {
            pushYaw = pushPitch = 0;
            shoveLeft = 0;
            return;
        }
        float near = smooth(60, 15, (float) distanceToHeart());
        float s = p == Elu.ATTEMPT ? .45f + 1.7f * scene.grip() + .8f * stress() : .3f * near;
        pushYaw = pushYaw * .82f + (RANDOM.nextFloat() - .5f) * s;
        pushPitch = pushPitch * .82f + (RANDOM.nextFloat() - .5f) * s * .6f;
        if (p == Elu.ATTEMPT && shoveLeft <= 0 && RANDOM.nextFloat() < .02f + .03f * scene.grip()) {
            float ang = RANDOM.nextFloat() * Mth.TWO_PI, force = 1.4f + 2.6f * RANDOM.nextFloat() + 2 * scene.grip();
            shoveYaw = Mth.cos(ang) * force;
            shovePitch = Mth.sin(ang) * force * .6f;
            shoveLeft = 6;
        }
        float dy = pushYaw, dp = pushPitch;
        if (shoveLeft > 0) {
            dy += shoveYaw;
            dp += shovePitch;
            shoveLeft--;
        }
        mc.player.setYRot(mc.player.getYRot() + dy);
        mc.player.setXRot(Mth.clamp(mc.player.getXRot() + dp, -90, 90));
    }

    /** One's body torn by the loom: light peeling off and streaming away. */
    private static void torn(Minecraft mc) {
        float k = torn();
        if (k <= .05f) {
            return;
        }
        Player pl = mc.player;
        for (int i = 0; i < (int) (k * 4); i++) {
            double x = pl.getX() + (RANDOM.nextDouble() - .5) * .8, y = pl.getY() + RANDOM.nextDouble() * 1.8, z = pl.getZ() + (RANDOM.nextDouble() - .5) * .8;
            mc.level.addParticle(net.minecraft.core.particles.ParticleTypes.END_ROD, x, y, z, (RANDOM.nextDouble() - .5) * .05, .02, -.15 - k * .3);
        }
    }

    /** The horned crown's green light about whoever wears it. */
    private static void aura(Minecraft mc) {
        if (mc.level.getGameTime() % 3 != 0) {
            return;
        }
        for (AbstractClientPlayer pl : mc.level.players()) {
            if (pl.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.HORNED_CROWN.get()) && pl.distanceToSqr(mc.player) < 48 * 48) {
                double x = pl.getX() + (RANDOM.nextDouble() - .5) * .9, y = pl.getY() + .3 + RANDOM.nextDouble() * 1.7, z = pl.getZ() + (RANDOM.nextDouble() - .5) * .9;
                mc.level.addParticle(new DustParticleOptions(new Vector3f(.3f, 1f, .45f), .7f), x, y, z, 0, .03, 0);
            }
        }
    }

    // ---------------------------------------------------------------- the narration

    private static void narration(Minecraft mc) {
        double n = now();
        if (telling == null && !LINES.isEmpty()) {
            telling = LINES.poll();
            tellingFrom = n;
            typed = 0;
        }
        if (telling == null) {
            return;
        }
        int letters = Math.min(telling.length(), (int) ((n - tellingFrom) / 1.4));
        if (letters > typed) {
            if (letters / 2 > typed / 2 && telling.charAt(Math.max(0, letters - 1)) != ' ') {
                play(ModSounds.INCURSION_TYPE.get(), 1.3f + RANDOM.nextFloat() * .2f, .25f);
            }
            typed = letters;
        }
        double done = tellingFrom + telling.length() * 1.4 + 80;
        if (n > done + 14 || !LINES.isEmpty() && n > tellingFrom + telling.length() * 1.4 + 30) {
            telling = null;
        }
    }

    // ---------------------------------------------------------------- the haze

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        if (!inScene() || event.getMode() != FogRenderer.FogMode.FOG_TERRAIN) {
            return;
        }
        event.setNearPlaneDistance(Math.max(event.getNearPlaneDistance(), 40));
        event.setFarPlaneDistance(Math.max(event.getFarPlaneDistance(), 400));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (!inScene()) {
            return;
        }
        float g = green();
        event.setRed(Mth.lerp(g, .03f, .01f));
        event.setGreen(Mth.lerp(g, .025f, .05f));
        event.setBlue(Mth.lerp(g, .03f, .03f));
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (!inScene()) {
            return;
        }
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            EluSky.renderSky(event);
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            EluCamera.remember(event);
            EluSky.renderNear(event);
        }
    }

    // ---------------------------------------------------------------- the picture

    @SubscribeEvent
    public static void onRegisterLayers(RegisterGuiLayersEvent event) {
        event.registerBelowAll(ArcanesOublies.id("elu_grade"), EluClient::gradeLayer);
        event.registerAboveAll(ArcanesOublies.id("elu_frame"), EluClient::frameLayer);
    }

    private static void gradeLayer(GuiGraphics g, DeltaTracker delta) {
        if (!inScene() || gradeFailed) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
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
            int p = phase();
            float gr = green(), rw = rewinding(), tear = torn(), st = stress();
            grade.setUniform("Amount", 1f);
            grade.setUniform("Time", (float) (now() / 20.0 % 1000));
            grade.setUniform("Contrast", 1.08f + .1f * st);
            grade.setUniform("Saturation", Mth.lerp(rw, .9f - .2f * tear, .18f));
            grade.setUniform("Teal", Mth.lerp(gr, .5f, .3f));
            grade.setUniform("Warm", Mth.lerp(gr, .7f, .2f) + .3f * rw);
            grade.setUniform("TintR", Mth.lerp(gr, 1f, .78f));
            grade.setUniform("TintG", Mth.lerp(gr, .86f, 1f));
            grade.setUniform("TintB", Mth.lerp(gr, .7f, .8f));
            grade.setUniform("Glow", .8f + .8f * st + gr * .6f);
            grade.setUniform("Aberration", .3f + 4 * tear + 2 * rw + (p == Elu.ATTEMPT ? 1.2f * scene.grip() : 0) + (glitchUntil > now() ? 3 : 0));
            grade.setUniform("Vignette", .45f + .3f * st + .3f * rw);
            grade.setUniform("Grain", .04f + .06f * rw);
            grade.setUniform("Exposure", 1.05f);
            grade.setUniform("Flash", 0f);
            grade.setUniform("Blur", rw * .6f);
            grade.process(delta.getGameTimeDeltaPartialTick(false));
        } catch (Exception e) {
            gradeFailed = true;
            ArcanesOublies.LOGGER.warn("The End of Time's film grade could not be used; the scene goes on without it", e);
            if (grade != null) {
                grade.close();
                grade = null;
            }
        }
        mc.getMainRenderTarget().bindWrite(false);
    }

    private static void frameLayer(GuiGraphics g, DeltaTracker delta) {
        int w = g.guiWidth(), h = g.guiHeight();
        float creep = creep();
        if (creep > .01f) {
            // Before the impact: green threads over the chosen one's screen, a green breath at its edges
            RenderSystem.enableBlend();
            float pulse = (float) (.85 + .15 * Math.sin(now() * .2));
            RenderSystem.setShaderColor(1, 1, 1, Mth.clamp(creep * 1.1f * pulse, 0, 1));
            g.blit(CREEP, 0, 0, 0, 0, w, h, w, h);
            RenderSystem.setShaderColor(1, 1, 1, 1);
            Cinema.vignette(g, w, h, 0x0A5A28, creep * .8f);
        }
        if (glitchUntil > now()) {
            glitchFrame(g, w, h);
        }
        if (!inScene()) {
            return;
        }
        int p = phase();
        float t = t();
        // Arriving: out of black
        if (p == Elu.ARRIVAL) {
            float black = 1 - smooth(10, 50, t);
            if (black > 0) {
                g.fill(0, 0, w, h, (int) (255 * black) << 24);
            }
        }
        tornFrame(g, w, h);
        if (p == Elu.BUREAU || p == Elu.DOOR || p == Elu.GANTRY || p == Elu.ATTEMPT || p == Elu.ARRIVAL && t > 130) {
            terminal(g, w, h, p);
        }
        if (p == Elu.ATTEMPT) {
            hold(g, w, h);
        }
        flashes(g, w, h, p, t);
        if (rewinding() > .01f) {
            rewindFrame(g, w, h, rewinding());
        }
        // The film's bands: arriving, the door, the failure, the success and the throne's shot
        float bars = p == Elu.ARRIVAL ? 1 - smooth(150, 200, t) : p == Elu.DOOR || p == Elu.FAIL || p == Elu.SUCCESS ? 1
                : p == Elu.THRONE ? 1 - smooth(420, 460, t) : 0;
        Cinema.bars(g, w, h, bars);
        // Title cards
        if (p == Elu.ARRIVAL && t > 10 && t < 130) {
            title(g, w, h, Component.translatable("rp.arcanes_oublies.elu.title.place").getString(), smooth(10, 40, t) * (1 - smooth(100, 130, t)), 0xF2EEE6, false);
        }
        if (p == Elu.THRONE && t > 250 && t < 440) {
            title(g, w, h, Component.translatable("rp.arcanes_oublies.elu.title.final").getString(), smooth(250, 290, t) * (1 - smooth(400, 440, t)), 0xC8FFD8, true);
        }
        subtitle(g, w, h, Cinema.band(h, bars));
    }

    /** A glitch of time: the screen torn in bands, a flicker, the bureau's warning in it. */
    private static void glitchFrame(GuiGraphics g, int w, int h) {
        Font font = Minecraft.getInstance().font;
        for (int i = 0; i < 7; i++) {
            int y = RANDOM.nextInt(h), bh = 1 + RANDOM.nextInt(6);
            g.fill(0, y, w, y + bh, (90 + RANDOM.nextInt(100)) << 24 | (RANDOM.nextBoolean() ? 0x40FF80 : 0xFF7A2A));
        }
        if (RANDOM.nextFloat() < .5f) {
            String a = Component.translatable("rp.arcanes_oublies.elu.hud.anomaly").getString();
            Minecraft mc = Minecraft.getInstance();
            String b = Component.translatable("rp.arcanes_oublies.elu.hud.subject", mc.player == null ? "?" : mc.player.getGameProfile().getName()).getString();
            int x = 14 + RANDOM.nextInt(8), y = h / 3 + RANDOM.nextInt(10);
            g.fill(x - 4, y - 4, x + Math.max(font.width(a), font.width(b)) + 6, y + 22, 0xC0000000);
            g.drawString(font, a, x, y, 0xFF000000 | ORANGE, false);
            g.drawString(font, b, x, y + 11, 0xFF000000 | ORANGE_DIM, false);
        }
    }

    /** The bureau's terminal over the picture: a frame, a grid, where one is, the loom, the attempt, the time left. */
    private static void terminal(GuiGraphics g, int w, int h, int p) {
        Font font = Minecraft.getInstance().font;
        int a = 0xFF000000;
        // The frame's corners
        int m = 8, c = 14;
        for (int[] corner : new int[][] {{m, m, 1, 1}, {w - m, m, -1, 1}, {m, h - m, 1, -1}, {w - m, h - m, -1, -1}}) {
            int x = corner[0], y = corner[1], dx = corner[2], dy = corner[3];
            g.fill(Math.min(x, x + dx * c), y, Math.max(x, x + dx * c), y + dy, a | ORANGE);
            g.fill(x, Math.min(y, y + dy * c), x + dx, Math.max(y, y + dy * c), a | ORANGE);
        }
        // The panel at the top left: a faint grid, the lines of the terminal
        int px = m + 6, py = m + 6, pw = 150, ph = p == Elu.GANTRY || p == Elu.ATTEMPT ? 64 : 34;
        g.fill(px - 3, py - 3, px + pw, py + ph, 0x90000000);
        for (int gx = px; gx < px + pw; gx += 8) {
            g.fill(gx, py - 3, gx + 1, py + ph, 0x22FF7A2A);
        }
        for (int gy = py; gy < py + ph; gy += 8) {
            g.fill(px - 3, gy, px + pw, gy + 1, 0x22FF7A2A);
        }
        g.fill(px - 3, py - 3, px + pw, py - 2, a | ORANGE);
        g.drawString(font, Component.translatable("rp.arcanes_oublies.elu.hud.bureau").getString(), px, py, a | ORANGE, false);
        long back = (long) (1_000_000L - now());
        String code = String.format("%02d.%02d.%04d // ∞", Math.floorMod(back / 31, 28) + 1, Math.floorMod(back / 7, 12) + 1, Math.floorMod(back, 10000));
        g.drawString(font, code, px, py + 11, a | ORANGE_DIM, false);
        if (p == Elu.BUREAU || p == Elu.DOOR || p == Elu.ARRIVAL) {
            g.drawString(font, Component.translatable("rp.arcanes_oublies.elu.hud.branch").getString(), px, py + 22, a | ORANGE_DIM, false);
            return;
        }
        int overload = Math.min(100, (int) (60 + 40 * stress()));
        g.drawString(font, Component.translatable("rp.arcanes_oublies.elu.hud.overload", overload).getString(), px, py + 22, a | ORANGE, false);
        g.drawString(font, Component.translatable("rp.arcanes_oublies.elu.hud.attempt", scene.attempt()).getString(), px, py + 33, a | ORANGE_DIM, false);
        int left = (int) Math.max(0, Math.ceil((scene.deadline() - now()) / 20));
        boolean blink = left < 20 && (System.currentTimeMillis() / 300) % 2 == 0;
        String clock = String.format("%02d:%02d", left / 60, left % 60);
        g.drawString(font, Component.translatable("rp.arcanes_oublies.elu.hud.collapse").getString(), px, py + 44, a | ORANGE_DIM, false);
        g.pose().pushPose();
        g.pose().translate(px + 90, py + 41, 0);
        g.pose().scale(1.6f, 1.6f, 1);
        g.drawString(font, clock, 0, 0, a | (blink ? 0xFF3020 : ORANGE), false);
        g.pose().popPose();
    }

    /** Holding the loom: the prompt, the grip's gauge, a ring round the heart (green when aimed at). */
    private static void hold(GuiGraphics g, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        boolean aim = aiming();
        float grip = scene.grip();
        String prompt = Component.translatable("rp.arcanes_oublies.elu.hold.prompt", mc.options.keyUse.getTranslatedKeyMessage()).getString();
        int pw = font.width(prompt);
        g.fill(w / 2 - pw / 2 - 6, h / 2 - 46, w / 2 + pw / 2 + 6, h / 2 - 33, 0xA0000000);
        g.drawString(font, prompt, w / 2 - pw / 2, h / 2 - 43, 0xFF000000 | (aim ? 0x6CFF9A : ORANGE), false);
        // The gauge: twenty segments
        int gw = 200, gx = w / 2 - gw / 2, gy = h / 2 + 40;
        g.fill(gx - 3, gy - 3, gx + gw + 3, gy + 12, 0xB0000000);
        int segs = 20;
        for (int i = 0; i < segs; i++) {
            int x0 = gx + i * gw / segs + 1, x1 = gx + (i + 1) * gw / segs - 1;
            boolean on = (i + .5f) / segs <= grip;
            int col = on ? (grip > .85f ? 0x7CFFA0 : ORANGE) : 0x3A2010;
            g.fill(x0, gy, x1, gy + 9, 0xFF000000 | col);
        }
        String label = Component.translatable("rp.arcanes_oublies.elu.hud.grip", (int) (grip * 100)).getString();
        g.drawString(font, label, w / 2 - font.width(label) / 2, gy + 14, 0xFF000000 | ORANGE, false);
        // The ring round the heart
        float[] at = EluCamera.heartOnScreen();
        if (at != null) {
            int cx = (int) ((at[0] * .5f + .5f) * w), cy = (int) ((1 - (at[1] * .5f + .5f)) * h);
            int r = 18;
            int col = 0xC0000000 | (aim ? 0x6CFF9A : ORANGE);
            for (int s = 0; s < 32; s++) {
                double a0 = Math.PI * 2 * s / 32;
                if (s % 4 == 3) {
                    continue;
                }
                int x = cx + (int) (Math.cos(a0) * r), y = cy + (int) (Math.sin(a0) * r);
                g.fill(x - 1, y - 1, x + 1, y + 1, col);
            }
        }
    }

    /** One's body torn by the loom: light streaking sideways across the screen, split into its colours. */
    private static void tornFrame(GuiGraphics g, int w, int h) {
        float k = torn();
        if (k <= .02f) {
            return;
        }
        double time = now();
        Random r = new Random((long) (time / 2));
        for (int i = 0; i < (int) (40 * k); i++) {
            int y = r.nextInt(h), len = (int) (w * (.15 + r.nextDouble() * .6)), x = (int) ((r.nextDouble() * 1.4 - .2) * w);
            int a = (int) (60 * k + r.nextInt(60) * k);
            int col = switch (i % 3) {
                case 0 -> 0xFF6040;
                case 1 -> 0x60FF90;
                default -> 0x6090FF;
            };
            g.fill(x, y, x + len, y + 1, a << 24 | col);
        }
    }

    /** The explosions' flashes, the door's light, the green surge. */
    private static void flashes(GuiGraphics g, int w, int h, int p, float t) {
        float gold = 0, greenFlash = 0, dark = 0;
        if (p == Elu.DOOR) {
            gold = .45f * smooth(50, 70, t) * (1 - smooth(70, 120, t));
        } else if (p == Elu.FAIL) {
            gold = smooth(16, 22, t) * (1 - smooth(30, 70, t));
            dark = smooth(60, 80, t) * (1 - smooth(95, 105, t)) * .6f;
        } else if (p == Elu.SUCCESS) {
            greenFlash = .35f * smooth(0, 10, t) * (1 - smooth(10, 50, t)) + smooth(66, 72, t) * (1 - smooth(76, 120, t));
        } else if (p == Elu.ATTEMPT) {
            greenFlash = scene.grip() > .85f ? (scene.grip() - .85f) * 2 * (float) (.5 + .5 * Math.sin(now() * .8)) : 0;
        }
        if (gold > .005f) {
            g.fill(0, 0, w, h, (int) (255 * Math.min(1, gold)) << 24 | 0xFFE6B0);
        }
        if (greenFlash > .005f) {
            g.fill(0, 0, w, h, (int) (255 * Math.min(1, greenFlash)) << 24 | 0xA8FFC0);
        }
        if (dark > .005f) {
            g.fill(0, 0, w, h, (int) (255 * dark) << 24);
        }
    }

    /** Time winding back: scan lines racing, a tape's tracking band, the clock running backwards, the rewind sign. */
    private static void rewindFrame(GuiGraphics g, int w, int h, float k) {
        Font font = Minecraft.getInstance().font;
        int a = (int) (255 * k);
        double time = now();
        int offset = (int) (time * 23 % 6);
        for (int y = offset; y < h; y += 6) {
            g.fill(0, y, w, y + 1, (int) (a * .25f) << 24);
        }
        int band = (int) ((h + 40) - (time * 31 % (h + 80)));
        g.fill(0, band, w, band + 10, (int) (a * .35f) << 24 | 0xFFFFFF);
        g.fill(0, band + 10, w, band + 13, (int) (a * .5f) << 24);
        String sign = "◄◄  " + Component.translatable("rp.arcanes_oublies.elu.hud.rewind").getString();
        g.pose().pushPose();
        g.pose().translate(w - 20 - font.width(sign) * 2, 24, 0);
        g.pose().scale(2, 2, 1);
        g.drawString(font, sign, 0, 0, a << 24 | 0xF0F0E8, true);
        g.pose().popPose();
        long back = (long) (time * 37 % 86400);
        String code = String.format("-%02d:%02d:%02d:%02d", back / 3600, back / 60 % 60, back % 60, (long) (time * 7) % 24);
        g.drawString(font, code, w - 20 - font.width(code), 50, a << 24 | 0xF0F0E8, true);
    }

    /** A title card: glowing words, spaced, in a grain of film. */
    private static void title(GuiGraphics g, int w, int h, String text, float fade, int rgb, boolean green) {
        if (fade <= .01f) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        StringBuilder spaced = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            spaced.append(text.charAt(i));
            if (i < text.length() - 1 && text.charAt(i) != ' ') {
                spaced.append(' ');
            }
        }
        String s = spaced.toString();
        int tw = font.width(s);
        float scale = Math.min(4f, w * .8f / Math.max(1, tw));
        // Grain over the whole screen
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1, 1, 1, .22f * fade);
        int ox = RANDOM.nextInt(256), oy = RANDOM.nextInt(256);
        g.blit(GRAIN, 0, 0, ox, oy, w, h, 256, 256);
        // A glow behind the words
        RenderSystem.setShaderColor(green ? .4f : 1, green ? 1 : .95f, green ? .55f : .85f, .35f * fade);
        int gwid = (int) (tw * scale * 1.1f), ghei = (int) (40 * scale / 4 + 30);
        g.blit(GLOW, w / 2 - gwid / 2, h / 2 - ghei / 2, 0, 0, gwid, ghei, gwid, ghei);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        int a = (int) (255 * fade);
        g.pose().pushPose();
        g.pose().translate(w / 2f, h / 2f - 4 * scale, 0);
        g.pose().scale(scale, scale, 1);
        for (int k = 0; k < 4; k++) {
            float dx = (k % 2 == 0 ? -.6f : .6f), dy = (k < 2 ? -.6f : .6f);
            g.drawString(font, s, (int) (-tw / 2f + dx), (int) dy, (int) (a * .18f) << 24 | rgb, false);
        }
        g.drawString(font, s, -tw / 2, 0, a << 24 | rgb, false);
        g.pose().popPose();
    }

    /** The narration's line now, typed a letter at a time, at the bottom of the picture. */
    private static void subtitle(GuiGraphics g, int w, int h, int bar) {
        if (telling == null) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        double n = now();
        int letters = Math.min(telling.length(), (int) ((n - tellingFrom) / 1.4));
        double end = tellingFrom + telling.length() * 1.4 + 80;
        float fade = 1 - smooth((float) end, (float) end + 14, (float) n);
        if (letters <= 0 || fade <= .01f) {
            return;
        }
        String shown = telling.substring(0, letters);
        float scale = Math.min(1.5f, w * .86f / Math.max(1, font.width(telling)));
        int a = (int) (255 * fade);
        int y = h - Math.max(bar, 0) - (int) (26 * scale);
        int full = (int) (font.width(telling) * scale);
        g.pose().pushPose();
        g.pose().translate(w / 2f - full / 2f, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, shown, 1, 1, (int) (a * .7f) << 24, false);
        g.drawString(font, shown, 0, 0, a << 24 | 0xF4EEE2, false);
        g.pose().popPose();
    }
}
