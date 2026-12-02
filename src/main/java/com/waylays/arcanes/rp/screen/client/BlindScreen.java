package com.waylays.arcanes.rp.screen.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.rp.screen.ScreenFilter;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * The blind screen a game master put on this player (/ecran ... aveugle): the world all black, but every sound heard
 * sends out a wave from where it rang, and where the wave passes the outlines of what is there light up a moment (the
 * edges of the blocks, the silhouettes of creatures), then fade into the dark again. One's own steps light a little
 * round one's feet; the cane (the key B by default) taps the ground for a wave that goes far; a creature that makes no
 * sound stays unseen. Drawn through the screen's own shader ({@code shaders/post/screen_blind.json}) at the end of the
 * world's drawing, from the picture's depth (F1 does not take it away), the hand hidden; the hotbar and the chat stay
 * as they are. Music, the weather, the ambience and the menus' sounds send no wave. Sounds are taken as the world plays
 * them, heard or not (no sound device, the volume down), and as the sound engine plays them. If the shader cannot be
 * loaded, the game goes on without it.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class BlindScreen {
    public static final KeyMapping CANE = new KeyMapping("key.arcanes_oublies.cane", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B,
            "key.categories.arcanes_oublies");
    /** How many waves the shader takes at once (as in tools/screen_assets.py). */
    private static final int SHOWN = 8;
    /** How fast a wave runs (blocks a second), how long it takes to fade once it has run its reach (seconds). */
    private static final float SPEED = 24, FADE = 1.4f;
    /** How far a sound may be to send a wave (blocks). */
    private static final double HEARD = 40;
    private static final float EASE = .12f;

    private record Wave(double x, double y, double z, float born, float reach, float strength) {}

    private static final List<Wave> waves = new ArrayList<>();
    private static PostChain chain;
    private static boolean failed, drawn;
    private static int width, height, heard;
    private static float want, amount;
    private static final float[] colour = {.66f, .91f, 1f};

    private BlindScreen() {}

    /** How blind (0 sees, 1 sees nothing but what sounds light up), eased towards, and the outlines' colour (red, green, blue 0 to 1). */
    public static void set(float strength, float red, float green, float blue) {
        want = Math.max(0, Math.min(1, strength));
        colour[0] = red;
        colour[1] = green;
        colour[2] = blue;
    }

    public static void off() {
        want = 0;
    }

    /** How blind the screen is now (0 to 1). */
    public static float shown() {
        return amount;
    }

    /** Whether the shader has drawn the blind screen at least once, without failing. */
    public static boolean working() {
        return drawn && !failed;
    }

    /** How many waves sounds have sent (for the client test). */
    public static int heard() {
        return heard;
    }

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(CANE);
    }

    private static float now(Minecraft mc) {
        return mc.level == null ? 0 : (mc.level.getGameTime() + mc.getTimer().getGameTimeDeltaPartialTick(false)) / 20f;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        amount += (want - amount) * EASE;
        // The last bit at once: nothing of the world left showing through the dark
        if (Math.abs(want - amount) < .02f) {
            amount = want;
        }
        Minecraft mc = Minecraft.getInstance();
        while (CANE.consumeClick()) {
            if (amount > .3f && mc.player != null && mc.getConnection() != null) {
                PacketDistributor.sendToServer(new ScreenFilter.Tap());
            }
        }
        if (want <= 0 && amount <= 0) {
            waves.clear();
            return;
        }
        float t = now(mc);
        waves.removeIf(w -> t < w.born || t - w.born > w.reach / SPEED + FADE);
    }

    /**
     * A sound the world plays here, at a place: from the server (creatures, other players, the cane) or one's own (one's
     * steps). Taken whether it is heard or not (no sound device, the volume down): blindness should not hang on it.
     */
    @SubscribeEvent
    public static void onLevelSound(PlayLevelSoundEvent.AtPosition event) {
        if (event.getLevel().isClientSide() && event.getSound() != null) {
            Vec3 at = event.getPosition();
            heardAt(at.x, at.y, at.z, event.getSource(), event.getSound().value().getLocation().getPath(), event.getNewVolume());
        }
    }

    /** A sound the world plays here, from a creature. */
    @SubscribeEvent
    public static void onEntitySound(PlayLevelSoundEvent.AtEntity event) {
        Entity e = event.getEntity();
        if (e != null && event.getLevel().isClientSide() && event.getSound() != null) {
            heardAt(e.getX(), e.getY(), e.getZ(), event.getSource(), event.getSound().value().getLocation().getPath(), event.getNewVolume());
        }
    }

    /** A sound the sound engine plays (with the sounds the game plays only here, its doors, its blocks breaking). */
    @SubscribeEvent
    public static void onSound(PlaySoundEvent event) {
        SoundInstance s = event.getSound();
        if (s != null && !s.isRelative() && s.getAttenuation() != SoundInstance.Attenuation.NONE) {
            heardAt(s.getX(), s.getY(), s.getZ(), s.getSource(), s.getLocation().getPath(), 1);
        }
    }

    /** A sound heard: a wave from where it rang, as far as such a sound carries. */
    private static void heardAt(double x, double y, double z, SoundSource source, String path, float volume) {
        if (want <= 0 && amount <= 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        if (source == SoundSource.MUSIC || source == SoundSource.RECORDS || source == SoundSource.WEATHER || source == SoundSource.AMBIENT
                || source == SoundSource.MASTER) {
            return;
        }
        double dx = x - mc.player.getX(), dy = y - mc.player.getY(), dz = z - mc.player.getZ();
        if (dx * dx + dy * dy + dz * dz > HEARD * HEARD) {
            return;
        }
        float reach = 10, strength = 1;
        if (source == SoundSource.PLAYERS && path.equals("block.bamboo_wood.hit")) {
            // The cane
            reach = 18;
        } else if (path.contains("step")) {
            reach = 5;
            strength = .75f;
        } else if (path.contains("explode")) {
            reach = 28;
        } else if (source == SoundSource.HOSTILE || source == SoundSource.NEUTRAL) {
            reach = 12;
        } else if (source == SoundSource.BLOCKS) {
            reach = 9;
        }
        // Louder carries further
        reach *= Math.max(.7f, Math.min(1.5f, volume));
        add(x, y, z, reach, strength, now(mc));
    }

    private static void add(double x, double y, double z, float reach, float strength, float born) {
        for (int i = 0; i < waves.size(); i++) {
            Wave w = waves.get(i);
            double dx = w.x - x, dy = w.y - y, dz = w.z - z;
            if (born - w.born < .15f && dx * dx + dy * dy + dz * dz < .6) {
                // The same sound twice (or two at once in the same place): one wave, the further reach
                waves.set(i, new Wave(w.x, w.y, w.z, w.born, Math.max(reach, w.reach), Math.max(strength, w.strength)));
                return;
            }
        }
        waves.add(new Wave(x, y, z, born, reach, strength));
        heard++;
        if (waves.size() > 48) {
            waves.remove(0);
        }
    }

    /** The hand is not drawn (the world it would be held in is dark). */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderHand(RenderHandEvent event) {
        if (amount > .3f) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || amount < .005f || failed) {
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
                        ArcanesOublies.id("shaders/post/screen_blind.json"));
                width = height = -1;
            }
            if (w != width || h != height) {
                chain.resize(w, h);
                width = w;
                height = h;
            }
            // From the picture's corners and depth back to the world, relative to the camera: the inverse of the
            // projection (with the view's bobbing) and of the camera's turn, as the world was drawn with
            Camera camera = event.getCamera();
            Matrix4f view = new Matrix4f().rotation(camera.rotation().conjugate(new Quaternionf()));
            Matrix4f inverse = new Matrix4f(RenderSystem.getProjectionMatrix()).mul(view).invert();
            float[] m = new float[16];
            inverse.get(m);
            for (int k = 0; k < 16; k++) {
                // JOML's array is column after column: m[column * 4 + row]
                chain.setUniform("M" + (k / 4) + (k % 4), m[k]);
            }
            Vector3f forward = camera.getLookVector();
            chain.setUniform("FwdX", forward.x());
            chain.setUniform("FwdY", forward.y());
            chain.setUniform("FwdZ", forward.z());
            Vec3 cam = camera.getPosition();
            chain.setUniform("CamX", (float) (cam.x - Math.floor(cam.x / 64) * 64));
            chain.setUniform("CamY", (float) (cam.y - Math.floor(cam.y / 64) * 64));
            chain.setUniform("CamZ", (float) (cam.z - Math.floor(cam.z / 64) * 64));
            chain.setUniform("Amount", amount);
            chain.setUniform("ColR", colour[0]);
            chain.setUniform("ColG", colour[1]);
            chain.setUniform("ColB", colour[2]);
            float t = now(mc);
            int slot = 0;
            // The newest waves first
            for (int k = waves.size() - 1; k >= 0 && slot < SHOWN; k--) {
                Wave wave = waves.get(k);
                float age = t - wave.born;
                float run = wave.reach / SPEED;
                float fade = age <= run ? 1 : 1 - Math.min(1, (age - run) / FADE);
                if (age < 0 || fade <= 0) {
                    continue;
                }
                chain.setUniform("P" + slot + "X", (float) (wave.x - cam.x));
                chain.setUniform("P" + slot + "Y", (float) (wave.y - cam.y));
                chain.setUniform("P" + slot + "Z", (float) (wave.z - cam.z));
                chain.setUniform("P" + slot + "R", Math.min(wave.reach, age * SPEED));
                chain.setUniform("P" + slot + "A", wave.strength * fade * fade);
                slot++;
            }
            for (; slot < SHOWN; slot++) {
                chain.setUniform("P" + slot + "A", 0);
            }
            RenderSystem.disableBlend();
            RenderSystem.disableDepthTest();
            chain.process(mc.getTimer().getGameTimeDeltaPartialTick(false));
            drawn = true;
        } catch (Exception e) {
            failed = true;
            ArcanesOublies.LOGGER.warn("The blind screen (/ecran aveugle) could not be used; the game goes on without it", e);
            if (chain != null) {
                chain.close();
                chain = null;
            }
        }
        mc.getMainRenderTarget().bindWrite(false);
        RenderSystem.enableDepthTest();
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        want = amount = 0;
        waves.clear();
    }
}
