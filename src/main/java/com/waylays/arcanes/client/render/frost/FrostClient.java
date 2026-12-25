package com.waylays.arcanes.client.render.frost;

import com.mojang.blaze3d.shaders.FogShape;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.KindScene;
import com.waylays.arcanes.entity.frost.FrostScene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.common.util.TriState;

/** What the White Silence does to the eyes and ears of the one playing: the mist of a Whiteout they are lost in; the colours and the sounds that go under a Great Silence. */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class FrostClient {
    /** How deep in the mist they are, that it does not come or go at once. */
    private static float lost;

    private FrostClient() {}

    /** The mist that blinds the one who looks, if they are in one: how thick it is. */
    private static float mist(Minecraft mc, float pt) {
        if (mc.level == null || !(mc.getCameraEntity() instanceof LivingEntity me)) {
            return 0;
        }
        float k = 0;
        for (FrostScene s : KindScene.all(FrostScene.class, mc.level, s -> s.getKind() == FrostScene.Kind.WHITEOUT && !s.friend(me))) {
            float far = (float) me.getPosition(pt).distanceTo(s.position());
            k = Math.max(k, s.shown(pt, 16, 30) * Mth.clamp((s.size() + 1 - far) / 2, 0, 1));
        }
        return k;
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        Minecraft mc = Minecraft.getInstance();
        float pt = (float) event.getPartialTick(), k = mist(mc, pt);
        lost += (k - lost) * Math.min(1, mc.getTimer().getRealtimeDeltaTicks() * .25f);
        if (lost > .02f && event.getMode() == FogRenderer.FogMode.FOG_TERRAIN) {
            event.setNearPlaneDistance(Mth.lerp(lost, Math.min(event.getNearPlaneDistance(), 16), .4f));
            event.setFarPlaneDistance(Mth.lerp(Mth.sqrt(lost), Math.min(event.getFarPlaneDistance(), 48), FrostScene.MIST_SEES + 1.2f));
            event.setFogShape(FogShape.SPHERE);
            event.setCanceled(true);
        } else if (lost > .02f) {
            event.setNearPlaneDistance(0);
            event.setFarPlaneDistance(Mth.lerp(lost, 32, 5));
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (lost > .02f) {
            event.setRed(Mth.lerp(lost, event.getRed(), .90f));
            event.setGreen(Mth.lerp(lost, event.getGreen(), .94f));
            event.setBlue(Mth.lerp(lost, event.getBlue(), .97f));
        }
    }

    /** No names are read through it. */
    @SubscribeEvent
    public static void onName(RenderNameTagEvent event) {
        if (lost > .4f && Minecraft.getInstance().getCameraEntity() instanceof LivingEntity me && event.getEntity().distanceTo(me) > FrostScene.MIST_SEES) {
            event.setCanRender(TriState.FALSE);
        }
    }

    /** The Great Silence over the one who looks. */
    private static float silence(Minecraft mc, float pt) {
        if (mc.level == null || mc.getCameraEntity() == null) {
            return 0;
        }
        float k = 0;
        for (FrostScene s : KindScene.all(FrostScene.class, mc.level, s -> s.getKind() == FrostScene.Kind.SILENCE && s.state() != 3)) {
            float age = s.age(pt), far = (float) mc.getCameraEntity().getPosition(pt).distanceTo(s.position());
            k = Math.max(k, Mth.clamp(age / FrostScene.HUSH, 0, 1) * Mth.clamp((FrostScene.LANDS - age) / 3 + 1, 0, 1) * Mth.clamp((FrostScene.SILENCE_R + 6 - far) / 6, 0, 1));
        }
        return k;
    }

    /** How far it takes the colours (see VoidSight). */
    public static float drain(Minecraft mc, float pt) {
        return .86f * silence(mc, pt);
    }

    /** Sounds die under it. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onSound(PlaySoundEvent event) {
        SoundInstance s = event.getSound();
        if (s == null || s.isRelative() || s.getSource() == SoundSource.MASTER || s.getSource() == SoundSource.MUSIC || s.getSource() == SoundSource.VOICE) {
            return;
        }
        if (silence(Minecraft.getInstance(), 0) > .7f) {
            event.setSound(null);
        }
    }
}
