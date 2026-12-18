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
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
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
 * their screen; then at the End of Time its title cards, the bureau's orange terminal over the picture (where they are,
 * what they hold: their ticket, their file, the golden threads, the levers; then the loom's overload, the attempt, the
 * time left, their grip), the narration and the Horloger's words typed a letter at a time, the sounds of each room;
 * time coming undone over the picture; at the loom, aiming and holding, the threads throwing their aim off; the
 * explosion's flash and time winding back; the green surge, the throne's last title. Their own eyes all through: at the
 * big moments their look is only guided ({@link #onCamera}). The world's own part is {@link EluSky} and {@link EluBureau}.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class EluClient {
    private static final ResourceLocation CREEP = ArcanesOublies.id("textures/environment/elu/creep.png");
    private static final ResourceLocation GRAIN = ArcanesOublies.id("textures/environment/elu/grain.png");
    private static final ResourceLocation GLOW = ArcanesOublies.id("textures/environment/incursion/glow.png");
    /** The bureau's orange; the Horloger's. */
    static final int ORANGE = 0xFF7A2A, ORANGE_DIM = 0x9A4618, HORLOGER = 0xFFB45A;
    /** The levers' colours: red, green, blue, yellow. */
    static final int[] LEVER_COLOURS = {0xE8402A, 0x6CE04A, 0x4AA8F0, 0xF2D23A};
    private static final Random RANDOM = new Random();
    private static Elu.Scene scene = Elu.Scene.IDLE;
    private static int lastPhase = Elu.NONE, lastStep, lastFlags;
    private static double lastZ;
    /** The narration: what is to be told (and whether the Horloger says it), what is being told now. */
    private record Told(String text, boolean horloger) {}

    private static final Deque<Told> LINES = new ArrayDeque<>();
    private static Told telling;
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
    /** The guided look: when it was last turned (for its speed). */
    private static long lookAt;

    private EluClient() {}

    // ---------------------------------------------------------------- from the server

    public static void scene(Elu.Scene s) {
        scene = s;
        if (s.phase() == Elu.NONE) {
            LINES.clear();
            telling = null;
        }
    }

    public static void line(Elu.Line l) {
        String text = l.arg().isEmpty() ? Component.translatable(l.key()).getString() : Component.translatable(l.key(), l.arg()).getString();
        boolean horloger = l.key().contains(".elu.h.");
        LINES.add(new Told(text, horloger));
        if (l.key().endsWith(".wrong") || l.key().endsWith("corridor.again") || l.key().endsWith("corridor.loop")) {
            glitch(12);
        }
        if (horloger) {
            EluBureau.horlogerSpeaks();
        }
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

    static Elu.Scene scene() {
        return scene;
    }

    static int phase() {
        return inScene() ? scene.phase() : Elu.NONE;
    }

    static int step() {
        return scene.step();
    }

    /** Ticks into the phase's step. */
    static float t() {
        return (float) (now() - scene.since());
    }

    /** Ticks into the phase. */
    static float phaseT() {
        return (float) (now() - scene.phaseSince());
    }

    static boolean has(int flag) {
        return scene.has(flag);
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
        // Not in the fragments of other worlds (their own skies)
        return p == Elu.NONE || p == Elu.FRAGMENT ? 0 : 1;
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

    /** Which fragment of another world one is in (-1: none). */
    static int fragment() {
        return phase() == Elu.FRAGMENT ? scene.fragment() : -1;
    }

    /** 0 to 1: time coming undone (the waiting hall's gate, the sentence, the levers' last turn). */
    static float unravel() {
        int p = phase(), s = step();
        float t = t();
        if (p == Elu.WAITING && s == 1) {
            return smooth(Elu.GATE_AT - 100, Elu.GATE_AT, t);
        }
        if (p == Elu.WAITING && s == 2) {
            return 1 - smooth(0, 80, t);
        }
        if (p == Elu.TRIBUNAL && s == 1) {
            return smooth(Elu.TEAR_AT - 30, Elu.TEAR_AT + 20, t) * .9f;
        }
        if (p == Elu.TRIBUNAL && s == 2) {
            return .9f * (1 - smooth(60, 200, t));
        }
        if (p == Elu.CONTROL && s == 1) {
            return .6f * (1 - smooth(10, 60, t));
        }
        return 0;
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

    /** Whether the Horloger is speaking now. */
    static boolean horlogerSpeaking() {
        return telling != null && telling.horloger();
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
                float v;
                if (p == Elu.THRONE) {
                    v = .25f;
                } else if (p == Elu.SUCCESS) {
                    v = .2f * (1 - smooth(60, 140, t()));
                } else if (p == Elu.FRAGMENT) {
                    v = .04f;
                } else if (p < Elu.DOOR) {
                    // The bureau: the loom far off, a hum in the walls
                    v = .08f + .1f * unravel();
                } else {
                    v = .15f + .65f * near;
                }
                this.volume = Math.max(.01f, v);
                this.pitch = p == Elu.THRONE ? .75f : p < Elu.DOOR ? .8f : 1 + .15f * stress();
            }
        }
    }

    static void play(SoundEvent sound, float pitch, float volume) {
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
            lastPhase = Elu.NONE;
            return;
        }
        int p = phase();
        float t = t();
        if (p != lastPhase) {
            enterPhase(p);
            lastPhase = p;
            lastStep = -1;
        }
        if (scene.step() != lastStep) {
            enterStep(p, scene.step());
            lastStep = scene.step();
        }
        int gained = scene.flags() & ~lastFlags;
        if (gained != 0) {
            gained(gained);
        }
        lastFlags = scene.flags();
        // The corridor folding back on itself (one is put back along it)
        if (p == Elu.CORRIDOR && lastZ - mc.player.getZ() > 40) {
            glitch(16);
        }
        lastZ = mc.player.getZ();
        if (hum == null || !mc.getSoundManager().isActive(hum)) {
            hum = new Loop(ModSounds.ELU_HUM.get(), false);
            mc.getSoundManager().play(hum);
        }
        long gt = mc.level.getGameTime();
        // The corridor's clocks, ticking (backwards until the right one is found)
        if (p == Elu.CORRIDOR && gt % 20 == 0) {
            play(ModSounds.ELU_TICK.get(), has(Elu.F_CLOCK) ? (gt % 40 == 0 ? 1 : .85f) : (gt % 40 == 0 ? .7f : .78f), .35f);
        }
        // The film's moments in the projection room: a chime for each lever shown
        if (p == Elu.THEATER && step() == 1) {
            int k = EluBureau.codeShown(t);
            if (k >= 0 && EluBureau.codeStart(t)) {
                play(SoundEvents.NOTE_BLOCK_CHIME.value(), new float[] {.7f, .9f, 1.05f, 1.25f}[k], .9f);
            }
        }
        // The sentence's alarm
        if (p == Elu.TRIBUNAL && step() == 1 && t >= 200 && t < 330 && gt % 40 == 0) {
            play(ModSounds.ELU_ALARM.get(), .8f, .6f);
        }
        // The alarm once the time runs short
        if ((p == Elu.GANTRY || p == Elu.ATTEMPT) && scene.deadline() - now() < 800 && gt % 50 == 0) {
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
        ash(mc);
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
        } else if (p == Elu.TRIBUNAL && step() == 1 && ti == Elu.TEAR_AT) {
            play(ModSounds.ELU_EXPLOSION.get(), .6f, .7f);
        } else if (p == Elu.DOOR && ti == Elu.DOOR_OPENS) {
            play(ModSounds.ELU_DOOR.get(), 1, 1);
        } else if (p == Elu.WAITING && step() == 1 && ti == Elu.GATE_AT - 90) {
            glitch(20);
        }
        if (unravel() > .3f && RANDOM.nextFloat() < .04f * unravel()) {
            glitch(4 + RANDOM.nextInt(6));
        }
        // Seated on the throne for good: not the game's own word about getting off
        if (p == Elu.THRONE && t < 120) {
            mc.gui.setOverlayMessage(Component.empty(), false);
        }
        narration(mc);
    }

    private static void enterPhase(int p) {
        switch (p) {
            case Elu.ARRIVAL, Elu.HUB, Elu.FRAGMENT, Elu.ELEVATOR, Elu.DOOR -> {
                glitch(20);
                play(ModSounds.ELU_GLITCH.get(), .8f, 1);
            }
            case Elu.GANTRY -> play(ModSounds.INCURSION_HEARTBEAT.get(), 1.1f, .7f);
            case Elu.SUCCESS -> play(ModSounds.ELU_SURGE.get(), 1, 1);
            case Elu.THRONE -> play(ModSounds.ELU_THRONE.get(), 1, 1);
            default -> {
            }
        }
    }

    private static void enterStep(int p, int s) {
        if (p == Elu.TRIBUNAL && s == 2 || p == Elu.CONTROL && s == 1) {
            play(ModSounds.ELU_SURGE.get(), 1.3f, .6f);
        } else if (p == Elu.ELEVATOR && s == 1) {
            play(ModSounds.ELU_DOOR.get(), 1.5f, .5f);
        }
    }

    private static void gained(int flags) {
        if ((flags & Elu.F_TICKET) != 0) {
            play(SoundEvents.BOOK_PAGE_TURN, 1.4f, 1);
        }
        if ((flags & Elu.F_CLOCK) != 0) {
            play(ModSounds.ELU_REWIND.get(), 1.6f, .5f);
        }
        if ((flags & (Elu.F_THREAD | Elu.F_THREAD << 1 | Elu.F_THREAD << 2)) != 0) {
            play(ModSounds.ELU_BRANCHES.get(), 1.4f, .6f);
        }
    }

    static void glitch(int ticks) {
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
            mc.level.addParticle(ParticleTypes.END_ROD, x, y, z, (RANDOM.nextDouble() - .5) * .05, .02, -.15 - k * .3);
        }
    }

    /** The burnt world's ash falling; the frozen world's dust hanging still. */
    private static void ash(Minecraft mc) {
        int f = fragment();
        if (f != EluWorld.CENDRES && f != EluWorld.FIGE) {
            return;
        }
        Player pl = mc.player;
        for (int i = 0; i < (f == EluWorld.CENDRES ? 6 : 2); i++) {
            double x = pl.getX() + (RANDOM.nextDouble() - .5) * 30, y = pl.getY() + RANDOM.nextDouble() * 14 - 2, z = pl.getZ() + (RANDOM.nextDouble() - .5) * 30;
            if (f == EluWorld.CENDRES) {
                mc.level.addParticle(ParticleTypes.WHITE_ASH, x, y, z, 0, -.02, 0);
            } else {
                mc.level.addParticle(new DustParticleOptions(new Vector3f(.75f, .62f, .5f), .6f), x, y, z, 0, 0, 0);
            }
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
        String text = telling.text();
        int letters = Math.min(text.length(), (int) ((n - tellingFrom) / 1.4));
        if (letters > typed) {
            if (letters / 2 > typed / 2 && text.charAt(Math.max(0, letters - 1)) != ' ') {
                if (telling.horloger()) {
                    play(ModSounds.ELU_TICK.get(), 1.9f + RANDOM.nextFloat() * .4f, .12f);
                } else {
                    play(ModSounds.INCURSION_TYPE.get(), 1.3f + RANDOM.nextFloat() * .2f, .25f);
                }
            }
            typed = letters;
        }
        double done = tellingFrom + text.length() * 1.4 + 80;
        if (n > done + 14 || !LINES.isEmpty() && n > tellingFrom + text.length() * 1.4 + 30) {
            telling = null;
        }
    }

    // ---------------------------------------------------------------- the guided look, the haze

    /**
     * At the big moments the chosen one's look is turned (gently, and they can fight it) towards what matters: the
     * board calling their number, the gate, the judge, the ceiling tearing open, the time doors, the threads, the screen,
     * the Horloger saying goodbye, the great door, the loom. Their own eyes all through: no camera outside them.
     */
    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        long ms = System.currentTimeMillis();
        float dt = Mth.clamp((ms - lookAt) / 1000f, 0, .1f);
        lookAt = ms;
        if (!inScene() || mc.player == null || mc.screen != null) {
            return;
        }
        Vec3 eye = mc.player.getEyePosition(mc.getTimer().getGameTimeDeltaPartialTick(false));
        EluLook.Aim look = EluLook.target(eye);
        if (look == null) {
            return;
        }
        Vec3 to = look.at().subtract(eye);
        float weight = look.weight();
        if (weight <= .01f || to.lengthSqr() < 1e-4) {
            return;
        }
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
        float pitch = (float) Math.toDegrees(-Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)));
        float k = 1 - (float) Math.exp(-dt * 3.2f * weight);
        Player pl = mc.player;
        float ny = pl.getYRot() + Mth.wrapDegrees(yaw - pl.getYRot()) * k;
        float np = Mth.clamp(pl.getXRot() + (pitch - pl.getXRot()) * k, -89, 89);
        pl.setYRot(ny);
        pl.yRotO = ny;
        pl.setXRot(np);
        pl.xRotO = np;
        event.setYaw(ny);
        event.setPitch(np);
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        if (!inScene() || event.getMode() != FogRenderer.FogMode.FOG_TERRAIN) {
            return;
        }
        int f = fragment();
        if (f == EluWorld.CENDRES) {
            event.setNearPlaneDistance(8);
            event.setFarPlaneDistance(90);
        } else {
            event.setNearPlaneDistance(Math.max(event.getNearPlaneDistance(), 40));
            event.setFarPlaneDistance(Math.max(event.getFarPlaneDistance(), 400));
        }
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (!inScene()) {
            return;
        }
        float g = green();
        float[] c = switch (fragment()) {
            case EluWorld.FIGE -> new float[] {.18f, .05f, .03f};
            case EluWorld.CENDRES -> new float[] {.09f, .05f, .045f};
            case EluWorld.ENGLOUTI -> new float[] {.02f, .07f, .08f};
            default -> new float[] {Mth.lerp(g, .03f, .01f), Mth.lerp(g, .025f, .05f), Mth.lerp(g, .03f, .03f)};
        };
        if (fragment() == EluWorld.ENGLOUTI && Minecraft.getInstance().player != null && Minecraft.getInstance().player.isUnderWater()) {
            return;
        }
        event.setRed(c[0]);
        event.setGreen(c[1]);
        event.setBlue(c[2]);
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (!inScene()) {
            return;
        }
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            EluSky.renderSky(event);
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            EluSky.remember(event);
            EluSky.renderNear(event);
            EluBureau.render(event);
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
            int p = phase(), f = fragment();
            float gr = green(), rw = rewinding(), tear = torn(), st = stress(), un = unravel();
            grade.setUniform("Amount", 1f);
            grade.setUniform("Time", (float) (now() / 20.0 % 1000));
            grade.setUniform("Contrast", 1.08f + .1f * st + .1f * un);
            float sat = f == EluWorld.FIGE ? .75f : f == EluWorld.CENDRES ? .45f : .9f - .2f * tear;
            grade.setUniform("Saturation", Mth.lerp(rw, sat, .18f) * (1 - .4f * un));
            grade.setUniform("Teal", f == EluWorld.ENGLOUTI ? .8f : Mth.lerp(gr, .5f, .3f));
            grade.setUniform("Warm", Mth.lerp(gr, .7f, .2f) + .3f * rw + (f == EluWorld.FIGE ? .4f : 0));
            grade.setUniform("TintR", Mth.lerp(gr, 1f, .78f));
            grade.setUniform("TintG", Mth.lerp(gr, .86f, 1f));
            grade.setUniform("TintB", Mth.lerp(gr, .7f, .8f));
            grade.setUniform("Glow", .8f + .8f * st + gr * .6f);
            grade.setUniform("Aberration", .3f + 4 * tear + 2 * rw + 3 * un + (p == Elu.ATTEMPT ? 1.2f * scene.grip() : 0) + (glitchUntil > now() ? 3 : 0));
            grade.setUniform("Vignette", .45f + .3f * st + .3f * rw + .2f * un);
            grade.setUniform("Grain", .04f + .06f * rw + .05f * un);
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
        unravelFrame(g, w, h, unravel());
        if (p != Elu.SUCCESS && p != Elu.THRONE && p != Elu.FAIL && (p != Elu.ARRIVAL || t > 130)) {
            terminal(g, w, h, p);
        }
        if (p == Elu.ATTEMPT) {
            hold(g, w, h);
        }
        ticketCard(g, w, h, p);
        fileCard(g, w, h, p);
        flashes(g, w, h, p, t);
        if (rewinding() > .01f) {
            rewindFrame(g, w, h, rewinding());
        }
        // The film's bands: arriving, the sentence, the farewell, the failure, the success and the throne's shot
        float bars = p == Elu.ARRIVAL ? 1 - smooth(150, 200, t) : p == Elu.TRIBUNAL && step() == 1 ? smooth(0, 30, t)
                : p == Elu.DOOR || p == Elu.FAIL || p == Elu.SUCCESS ? 1 : p == Elu.THEATER && step() == 1 ? smooth(0, 40, t) * (1 - smooth(860, 900, t))
                : p == Elu.THRONE ? 1 - smooth(420, 460, t) : 0;
        Cinema.bars(g, w, h, bars);
        // Title cards
        if (p == Elu.ARRIVAL && t > 10 && t < 130) {
            title(g, w, h, Component.translatable("rp.arcanes_oublies.elu.title.place").getString(), smooth(10, 40, t) * (1 - smooth(100, 130, t)), 0xF2EEE6, false);
        }
        if (p == Elu.THRONE && t > 250 && t < 440) {
            title(g, w, h, Component.translatable("rp.arcanes_oublies.elu.title.final").getString(), smooth(250, 290, t) * (1 - smooth(400, 440, t)), 0xC8FFD8, true);
        }
        if (p == Elu.TRIBUNAL && step() == 1 && t > 200 && t < 300) {
            title(g, w, h, Component.translatable("rp.arcanes_oublies.elu.title.pruned").getString(), smooth(200, 215, t) * (1 - smooth(270, 300, t)), 0xFF5A3A, false);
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

    /** Time coming undone: the picture slipping sideways in bands, orange threads unpicking it, flecks of void. */
    private static void unravelFrame(GuiGraphics g, int w, int h, float k) {
        if (k <= .02f) {
            return;
        }
        Random r = new Random((long) (now() / 1.5));
        for (int i = 0; i < (int) (26 * k); i++) {
            int y = r.nextInt(h), bh = 2 + r.nextInt(10), x = r.nextInt(w), len = (int) (w * (.1 + r.nextDouble() * .5));
            g.fill(x, y, x + len, y + bh, (int) (120 * k) << 24);
            g.fill(x, y, x + len, y + 1, (int) (200 * k) << 24 | (r.nextBoolean() ? ORANGE : 0xFFD08A));
        }
        // Threads unpicked from the picture's edges
        for (int i = 0; i < (int) (14 * k); i++) {
            int x0 = r.nextBoolean() ? 0 : w, y0 = r.nextInt(h);
            int x1 = (int) (w * (.3 + r.nextDouble() * .4)), y1 = y0 + r.nextInt(80) - 40;
            int steps = 30;
            for (int s = 0; s < steps; s++) {
                float a = s / (float) steps;
                int x = (int) Mth.lerp(a, x0, x1), y = (int) (Mth.lerp(a, y0, y1) + Math.sin(a * 9 + i) * 6);
                g.fill(x, y, x + 2, y + 1, (int) (180 * k * (1 - a)) << 24 | ORANGE);
            }
        }
    }

    /** The place's name for the terminal. */
    private static String placeKey(int p) {
        return switch (p) {
            case Elu.ARRIVAL, Elu.WAITING -> "waiting";
            case Elu.CORRIDOR -> "corridor";
            case Elu.ARCHIVES -> "archives";
            case Elu.TRIBUNAL -> "tribunal";
            case Elu.HUB -> "hub";
            case Elu.FRAGMENT -> "fragment." + Math.max(0, scene.fragment());
            case Elu.ELEVATOR -> "elevator";
            case Elu.THEATER -> "theater";
            case Elu.CONTROL -> "control";
            case Elu.DOOR -> "door";
            default -> "gantry";
        };
    }

    /** The bureau's terminal over the picture: a frame, a grid, where one is, what one holds; the loom at the end. */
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
        boolean loom = p == Elu.GANTRY || p == Elu.ATTEMPT;
        // The panel at the top left: a faint grid, the lines of the terminal
        int px = m + 6, py = m + 6, pw = 160, ph = loom ? 64 : 45;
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
        if (!loom) {
            g.drawString(font, Component.translatable("rp.arcanes_oublies.elu.hud.place." + placeKey(p)).getString(), px, py + 22, a | ORANGE, false);
            String info = info(p);
            if (!info.isEmpty()) {
                boolean alarm = p == Elu.TRIBUNAL && step() >= 1 && t() > 200;
                int col = alarm && (System.currentTimeMillis() / 300) % 2 == 0 ? 0xFF3020 : ORANGE_DIM;
                g.drawString(font, info, px, py + 33, a | col, false);
            }
            if (p == Elu.CONTROL) {
                // The levers thrown so far
                for (int i = 0; i < 4; i++) {
                    int x = px + 110 + i * 11, y = py + 33;
                    boolean on = i < scene.pressed();
                    g.fill(x, y, x + 8, y + 8, a | (on ? LEVER_COLOURS[scene.lever(i)] : 0x3A2010));
                }
            }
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

    /** The terminal's second line: what one holds, where one is at. */
    private static String info(int p) {
        Minecraft mc = Minecraft.getInstance();
        return switch (p) {
            case Elu.WAITING -> has(Elu.F_TICKET) ? Component.translatable("rp.arcanes_oublies.elu.hud.ticket", scene.ticket()).getString() : "";
            case Elu.CORRIDOR -> has(Elu.F_CLOCK) ? Component.translatable("rp.arcanes_oublies.elu.hud.loop_broken").getString()
                    : has(Elu.F_LOOPED) ? Component.translatable("rp.arcanes_oublies.elu.hud.loop").getString() : "";
            case Elu.ARCHIVES -> Component.translatable(has(Elu.F_STAMP) ? "rp.arcanes_oublies.elu.hud.stamped"
                    : has(Elu.F_FILE) ? "rp.arcanes_oublies.elu.hud.file_found" : "rp.arcanes_oublies.elu.hud.file", EluWorld.roman(Math.max(1, scene.aisle()))).getString();
            case Elu.TRIBUNAL -> step() >= 1 && t() > 200 || step() == 2 ? Component.translatable("rp.arcanes_oublies.elu.hud.sentence").getString() : "";
            case Elu.HUB, Elu.FRAGMENT -> Component.translatable("rp.arcanes_oublies.elu.hud.threads", scene.threads()).getString();
            case Elu.ELEVATOR -> mc.player == null ? "" : Component.translatable("rp.arcanes_oublies.elu.hud.height", (int) mc.player.getY() - EluWorld.FLOOR).getString();
            case Elu.THEATER -> step() == 1 ? Component.translatable("rp.arcanes_oublies.elu.hud.film").getString() : "";
            case Elu.CONTROL -> Component.translatable("rp.arcanes_oublies.elu.hud.levers").getString();
            case Elu.DOOR -> Component.translatable("rp.arcanes_oublies.elu.hud.unlocked").getString();
            default -> Component.translatable("rp.arcanes_oublies.elu.hud.branch").getString();
        };
    }

    /** The ticket in one's hand (bottom right): its number, and once called, its aisle. */
    private static void ticketCard(GuiGraphics g, int w, int h, int p) {
        if (!has(Elu.F_TICKET) || p > Elu.ARCHIVES || has(Elu.F_FILE)) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        float in = p == Elu.WAITING && step() == 1 ? smooth(0, 15, t()) : 1;
        int cw = 86, ch = 54, x = w - cw - 14 + (int) ((1 - in) * 120), y = h - ch - 40;
        g.fill(x + 2, y + 2, x + cw + 2, y + ch + 2, 0x60000000);
        g.fill(x, y, x + cw, y + ch, 0xFFEFE6D2);
        g.fill(x, y, x + cw, y + 10, 0xFF000000 | ORANGE);
        g.drawString(font, Component.translatable("rp.arcanes_oublies.elu.ticket.head").getString(), x + 4, y + 1, 0xFFFFF2E0, false);
        // Torn edge
        for (int i = 0; i < cw; i += 4) {
            g.fill(x + i, y + ch, x + i + 2, y + ch + 1, 0xFFEFE6D2);
        }
        String num = String.format("%02d", scene.ticket());
        g.pose().pushPose();
        g.pose().translate(x + 6, y + 15, 0);
        g.pose().scale(2.6f, 2.6f, 1);
        g.drawString(font, num, 0, 0, 0xFF2A1C12, false);
        g.pose().popPose();
        if (has(Elu.F_CALLED)) {
            String aisle = Component.translatable("rp.arcanes_oublies.elu.ticket.aisle", EluWorld.roman(scene.aisle())).getString();
            g.drawString(font, aisle, x + cw - 4 - font.width(aisle), y + ch - 12, 0xFF000000 | 0xB8461A, false);
        }
    }

    /** One's file, found at the end of one's aisle: one's face, one's name, the charge; the stamp once rung. */
    private static void fileCard(GuiGraphics g, int w, int h, int p) {
        if (p != Elu.ARCHIVES || !has(Elu.F_FILE)) {
            return;
        }
        float t = step() == 1 ? t() : 0;
        float show = step() == 1 ? smooth(0, 12, t) * (1 - smooth(300, 330, t)) : step() == 2 ? 1 - smooth(60, 90, t()) : 0;
        if (show <= .01f) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        int cw = 170, ch = 92, x = 20 - (int) ((1 - show) * 200), y = h / 2 - ch / 2;
        g.fill(x + 3, y + 3, x + cw + 3, y + ch + 3, 0x70000000);
        g.fill(x, y, x + cw, y + ch, 0xFFE9DFC4);
        g.fill(x, y, x + cw, y + 12, 0xFF6A4A2A);
        g.drawString(font, Component.translatable("rp.arcanes_oublies.elu.file.head").getString(), x + 5, y + 2, 0xFFF4E8D0, false);
        if (mc.player != null) {
            g.fill(x + 6, y + 17, x + 42, y + 53, 0xFF2A1C12);
            PlayerFaceRenderer.draw(g, mc.player.getSkin(), x + 8, y + 19, 32);
        }
        int tx = x + 48;
        String name = mc.player == null ? "?" : mc.player.getGameProfile().getName();
        g.drawString(font, name.toUpperCase(java.util.Locale.ROOT), tx, y + 18, 0xFF2A1C12, false);
        g.drawString(font, Component.translatable("rp.arcanes_oublies.elu.file.status").getString(), tx, y + 30, 0xFF5A3A22, false);
        g.drawString(font, Component.translatable("rp.arcanes_oublies.elu.file.charge").getString(), tx, y + 41, 0xFF5A3A22, false);
        g.drawString(font, Component.translatable("rp.arcanes_oublies.elu.file.branch", String.format("%04d", Math.abs(name.hashCode()) % 10000)).getString(),
                x + 6, y + 60, 0xFF7A5A3A, false);
        if (has(Elu.F_STAMP)) {
            // The stamp, red, crooked
            String s = Component.translatable("rp.arcanes_oublies.elu.file.stamp").getString();
            g.pose().pushPose();
            g.pose().translate(x + cw - 20, y + ch - 18, 0);
            g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-12));
            g.pose().scale(1.6f, 1.6f, 1);
            int sw = font.width(s);
            g.fill(-sw - 3, -3, 3, 10, 0x30C82A1A);
            g.drawString(font, s, -sw, 0, 0xFFC82A1A, false);
            g.pose().popPose();
        }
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
        float[] at = EluSky.heartOnScreen();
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

    /** The explosions' flashes, the doors' light, the green surge, the sentence's red. */
    private static void flashes(GuiGraphics g, int w, int h, int p, float t) {
        float gold = 0, greenFlash = 0, dark = 0, red = 0;
        if (p == Elu.DOOR) {
            float o = t - Elu.DOOR_OPENS;
            gold = .45f * smooth(0, 20, o) * (1 - smooth(20, 70, o));
        } else if (p == Elu.FAIL) {
            gold = smooth(16, 22, t) * (1 - smooth(30, 70, t));
            dark = smooth(60, 80, t) * (1 - smooth(95, 105, t)) * .6f;
        } else if (p == Elu.SUCCESS) {
            greenFlash = .35f * smooth(0, 10, t) * (1 - smooth(10, 50, t)) + smooth(66, 72, t) * (1 - smooth(76, 120, t));
        } else if (p == Elu.ATTEMPT) {
            greenFlash = scene.grip() > .85f ? (scene.grip() - .85f) * 2 * (float) (.5 + .5 * Math.sin(now() * .8)) : 0;
        } else if (p == Elu.TRIBUNAL && step() == 1) {
            red = .35f * smooth(198, 204, t) * (1 - smooth(204, 260, t));
        } else if (p == Elu.HUB || p == Elu.FRAGMENT || p == Elu.ELEVATOR) {
            // Through a time door: out of its light
            float pt = phaseT();
            gold = .7f * (1 - smooth(0, 25, pt));
        } else if (p == Elu.WAITING && step() == 1 && t > Elu.BOARD_TIME && t < Elu.BOARD_TIME + 20) {
            gold = .15f * (1 - smooth(Elu.BOARD_TIME, Elu.BOARD_TIME + 20, t));
        }
        if (gold > .005f) {
            g.fill(0, 0, w, h, (int) (255 * Math.min(1, gold)) << 24 | 0xFFC890);
        }
        if (greenFlash > .005f) {
            g.fill(0, 0, w, h, (int) (255 * Math.min(1, greenFlash)) << 24 | 0xA8FFC0);
        }
        if (red > .005f) {
            g.fill(0, 0, w, h, (int) (255 * Math.min(1, red)) << 24 | 0xFF2A1A);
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

    /** The narration's line now, typed a letter at a time, at the bottom of the picture (the Horloger's in his orange). */
    private static void subtitle(GuiGraphics g, int w, int h, int bar) {
        if (telling == null) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        String text = telling.text();
        double n = now();
        int letters = Math.min(text.length(), (int) ((n - tellingFrom) / 1.4));
        double end = tellingFrom + text.length() * 1.4 + 80;
        float fade = 1 - smooth((float) end, (float) end + 14, (float) n);
        if (letters <= 0 || fade <= .01f) {
            return;
        }
        String shown = text.substring(0, letters);
        float scale = Math.min(1.5f, w * .86f / Math.max(1, font.width(text)));
        int a = (int) (255 * fade);
        int y = h - Math.max(bar, 0) - (int) (26 * scale);
        int full = (int) (font.width(text) * scale);
        if (telling.horloger()) {
            String who = Component.translatable("rp.arcanes_oublies.elu.horloger").getString();
            int ww = font.width(who);
            float flick = (float) (.75 + .25 * Math.sin(n * 1.7) * Math.sin(n * .37));
            g.drawString(font, who, w / 2 - ww / 2, y - 12, (int) (a * flick) << 24 | HORLOGER, false);
        }
        g.pose().pushPose();
        g.pose().translate(w / 2f - full / 2f, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, shown, 1, 1, (int) (a * .7f) << 24, false);
        g.drawString(font, shown, 0, 0, a << 24 | (telling.horloger() ? 0xFFE2C0 : 0xF4EEE2), false);
        g.pose().popPose();
    }
}
