package com.waylays.arcanes.client.render.eclipse;

import com.mojang.blaze3d.platform.InputConstants;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.eclipse.EclipseFlight;
import com.waylays.arcanes.entity.eclipse.EclipseScene;
import com.waylays.arcanes.network.EclipsePackets;
import com.waylays.arcanes.registry.ModSounds;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/**
 * Flying with the Eclipse Frame, on the client: jump twice to take off or to let go, steer with the usual keys, drive it with V (or
 * the sprint key); the lean of the eyes in a turn, the roar and the trail of whoever flies near.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class EclipseFlightClient {
    public static final KeyMapping BOOST = new KeyMapping("key.arcanes_oublies.eclipse_boost", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.arcanes_oublies");
    private static final Map<Integer, Roar> ROARS = new HashMap<>();
    private static boolean jumping, driven;
    private static int jumpedAt = -100;
    /** How far the view leans, and did the tick before. */
    private static float lean, leanO;

    private EclipseFlightClient() {}

    @EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {}

        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent event) {
            event.register(BOOST);
        }
    }

    /** The frame this client's player flies with right now, if any. */
    @Nullable
    private static EclipseScene flown(LocalPlayer player) {
        EclipseScene s = player.getAbilities().flying || player.isPassenger() || player.isSpectator() ? null : EclipseScene.worn(player);
        return s != null && s.flying() ? s : null;
    }

    @SubscribeEvent
    public static void steered(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LocalPlayer player) || player != Minecraft.getInstance().player) {
            return;
        }
        EclipseScene s = flown(player);
        if (s == null) {
            return;
        }
        player.setDeltaMovement(EclipseFlight.velocity(player, player.getDeltaMovement(), player.input.forwardImpulse, player.input.leftImpulse, player.input.jumping, player.input.shiftKeyDown, s.boosting()));
        player.resetFallDistance();
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused()) {
            return;
        }
        LocalPlayer player = mc.player;
        EclipseScene worn = EclipseScene.worn(player);
        boolean jump = mc.screen == null && mc.options.keyJump.isDown();
        if (jump && !jumping && worn != null && worn.whole() && !player.getAbilities().mayfly && !player.isPassenger()) {
            if (player.tickCount - jumpedAt <= 7 && player.tickCount >= jumpedAt) {
                PacketDistributor.sendToServer(new EclipsePackets.Fly(!worn.flying()));
                jumpedAt = -100;
            } else {
                jumpedAt = player.tickCount;
            }
        }
        jumping = jump;
        EclipseScene s = flown(player);
        boolean drive = s != null && mc.screen == null && (BOOST.isDown() || mc.options.keySprint.isDown() && player.input.forwardImpulse > 0);
        if (drive != driven) {
            driven = drive;
            if (worn != null) {
                PacketDistributor.sendToServer(new EclipsePackets.Boost(drive));
            }
        }
        leanO = lean;
        lean += ((s == null ? 0 : Mth.clamp(-player.input.leftImpulse * 5 + Mth.wrapDegrees(player.getYRot() - player.yRotO) * .55f, -14, 14)) - lean) * .16f;
        around(mc);
    }

    /** What is heard and left behind of everyone flying near. */
    private static void around(Minecraft mc) {
        ROARS.values().removeIf(AbstractTickableSoundInstance::isStopped);
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof EclipseScene s) || !s.flying() || s.bearer() == null) {
                continue;
            }
            if (!ROARS.containsKey(s.getId())) {
                Roar roar = new Roar(s);
                ROARS.put(s.getId(), roar);
                mc.getSoundManager().play(roar);
            }
            LivingEntity b = s.bearer();
            float fast = s.fast(1);
            if (b == mc.player && mc.options.getCameraType().isFirstPerson() && fast < .5f) {
                continue;
            }
            Vec3 at = b.position().add(b.getLookAngle().scale(-1.1 * fast)), back = b.getDeltaMovement().scale(-.12);
            if (fast > .45f) {
                for (int i = 0; i < 3; i++) {
                    Vec3 p = at.subtract(b.getDeltaMovement().scale(i / 3.0));
                    mc.level.addParticle(ParticleTypes.END_ROD, p.x + (mc.level.random.nextDouble() - .5) * .25, p.y + .3 + mc.level.random.nextDouble() * .2, p.z + (mc.level.random.nextDouble() - .5) * .25, back.x, back.y, back.z);
                }
            } else if (mc.level.getGameTime() % 3 == 0) {
                mc.level.addParticle(ParticleTypes.CLOUD, at.x + (mc.level.random.nextDouble() - .5) * .3, at.y - .3, at.z + (mc.level.random.nextDouble() - .5) * .3, 0, -.12, 0);
            }
        }
    }

    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getCameraEntity() != mc.player || !mc.options.getCameraType().isFirstPerson() || Math.abs(lean) + Math.abs(leanO) < .01f) {
            return;
        }
        float pt = (float) event.getPartialTick(), t = mc.player.tickCount + pt;
        EclipseScene s = flown(mc.player);
        float shake = s != null && s.boosting() ? .22f * s.fast(pt) : 0;
        event.setRoll(event.getRoll() + Mth.lerp(pt, leanO, lean) + shake * Mth.sin(t * 4.1f));
        event.setPitch(event.getPitch() + shake * Mth.sin(t * 5.3f));
    }

    @SubscribeEvent
    public static void fov(ComputeFovModifierEvent event) {
        EclipseScene s = EclipseScene.worn(event.getPlayer());
        if (s != null && s.flying()) {
            event.setNewFovModifier(event.getNewFovModifier() * (1 + .22f * s.fast(1)));
        }
    }

    /** The thrusters of one frame, as loud as they are driven. */
    private static final class Roar extends AbstractTickableSoundInstance {
        private final EclipseScene scene;

        private Roar(EclipseScene scene) {
            super(ModSounds.ECLIPSE_THRUST.get(), SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
            this.scene = scene;
            this.looping = true;
            this.delay = 0;
            this.volume = .01f;
            follow();
        }

        private void follow() {
            this.x = scene.getX();
            this.y = scene.getY() + 1;
            this.z = scene.getZ();
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            float want = scene.isRemoved() || !scene.flying() ? 0 : .30f + .55f * scene.fast(1);
            this.volume += (want - this.volume) * .2f;
            this.pitch = .85f + .45f * scene.fast(1);
            follow();
            if (want == 0 && this.volume < .02f) {
                stop();
            }
        }
    }
}
