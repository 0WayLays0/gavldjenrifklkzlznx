package com.waylays.arcanes.client.render.umbra;

import com.mojang.blaze3d.systems.RenderSystem;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.umbra.ReflectScene;
import com.waylays.arcanes.registry.ModEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Space bent, on the picture itself (shaders/post/space_bend): turned about the doorways of a Void Shift and round its
 * caster, drawn in about the globe of Oblivion; and all of it swaying, for one whom a fold or a Distortion leads astray. If it cannot be
 * drawn, the game goes on without it.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class SpaceBend {
    /** How many places it can be bent at, at once. */
    private static final int LENSES = 4;
    private static final double RANGE = 64;

    /** A place on the picture: where, how far round it (of the picture's height), how much drawn in, how much turned. */
    private record Lens(float x, float y, float r, float pull, float turn) {}

    /** How much each is seen (they do not come and go all at once behind a corner). */
    private static final Map<Long, Float> SEEN = new HashMap<>();
    private static PostChain chain;
    private static boolean failed;
    private static int width, height;
    private static float astray;

    private SpaceBend() {}

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || failed || mc.level == null || mc.player == null) {
            return;
        }
        Vec3 cam = event.getCamera().getPosition();
        List<ReflectScene> scenes = mc.level.getEntitiesOfClass(ReflectScene.class, new AABB(cam, cam).inflate(RANGE),
                s -> s.getKind() == ReflectScene.Kind.SHIFT || s.getKind() == ReflectScene.Kind.OBLIVION);
        // The same sway for one whose sight is distorted (Illusion Magic)
        boolean led = mc.player.hasEffect(ModEffects.DISTORTED);
        if (scenes.isEmpty() && astray < .01f && !led) {
            SEEN.clear();
            return;
        }
        float pt = mc.getTimer().getGameTimeDeltaPartialTick(false), step = Math.min(1, mc.getTimer().getRealtimeDeltaTicks() * .25f);
        Matrix4f onScreen = new Matrix4f(event.getProjectionMatrix()).mul(event.getModelViewMatrix());
        float zoom = Math.abs(event.getProjectionMatrix().m11());
        List<Lens> all = new ArrayList<>();
        Set<Long> known = new HashSet<>();
        for (ReflectScene s : scenes) {
            long id = (long) s.getId() << 2;
            float age = s.age(pt), sway = Mth.sin(age * .09f);
            if (s.getKind() == ReflectScene.Kind.OBLIVION) {
                float r = s.radius(pt);
                add(all, known, id, s.getPosition(pt), r * 1.9f, r, .55f, .5f, cam, onScreen, zoom, step);
                continue;
            }
            led |= s.misleads(mc.player);
            float open = UmbraSceneRenderer.ramp(age, 0, 6) * (s.state() == 1 ? 1 - Mth.clamp(s.sinceFlash(pt) / ReflectScene.SHUT, 0, 1) : 1);
            Vec3 up = new Vec3(0, ReflectScene.DOOR_HALF, 0);
            // As it opens, it wrenches
            float wrench = 1 + 2 * (1 - UmbraSceneRenderer.ramp(age, 2, 14));
            add(all, known, id | 1, s.getPosition(pt).add(up), 2.7f, .5f, .30f * open * wrench, (1.3f + .3f * sway) * open, cam, onScreen, zoom, step);
            add(all, known, id | 2, s.end().add(up), 2.7f, .5f, .30f * open * wrench, -(1.3f + .3f * sway) * open, cam, onScreen, zoom, step);
            LivingEntity caster = s.caster();
            if (caster != null && caster != mc.getCameraEntity()) {
                add(all, known, id | 3, caster.getPosition(pt).add(0, caster.getBbHeight() * .5, 0), 3.2f, .5f, .22f * sway * open, .8f * Mth.cos(age * .07f) * open, cam, onScreen, zoom, step);
            }
        }
        SEEN.keySet().retainAll(known);
        astray = Mth.approach(astray, led ? 1 : 0, step * .3f);
        if (all.isEmpty() && astray < .01f) {
            return;
        }
        all.sort(Comparator.comparingDouble(l -> -l.r));
        draw(mc, all, pt);
    }

    private static void add(List<Lens> all, Set<Long> known, long id, Vec3 at, float r, float inside, float pull, float turn, Vec3 cam, Matrix4f onScreen, float zoom, float step) {
        known.add(id);
        Vec3 to = at.subtract(cam);
        float far = (float) to.length();
        // Not when one is in it; and not through a wall
        boolean seen = far > inside * 1.05f + .3f && far > r * .35f && Minecraft.getInstance().level != null && Minecraft.getInstance().player != null
                && Minecraft.getInstance().level.clip(new ClipContext(cam, at, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, Minecraft.getInstance().player)).getType() == HitResult.Type.MISS;
        float k = Mth.approach(SEEN.getOrDefault(id, 0f), seen ? 1 : 0, step);
        SEEN.put(id, k);
        Vector4f p = onScreen.transform(new Vector4f((float) to.x, (float) to.y, (float) to.z, 1));
        if (k < .01f || p.w < .1f) {
            return;
        }
        float round = r * zoom / p.w * .5f, x = p.x / p.w * .5f + .5f, y = p.y / p.w * .5f + .5f;
        if (round > .004f && x > -1.5f && x < 2.5f && y > -1.5f && y < 2.5f) {
            all.add(new Lens(x, y, Math.min(round, 1.6f), pull * k, turn * k));
        }
    }

    private static void draw(Minecraft mc, List<Lens> all, float pt) {
        int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight();
        try {
            if (chain == null) {
                chain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(), ArcanesOublies.id("shaders/post/space_bend.json"));
                width = height = -1;
            }
            if (w != width || h != height) {
                chain.resize(w, h);
                width = w;
                height = h;
            }
            for (int i = 0; i < LENSES; i++) {
                Lens l = i < all.size() ? all.get(i) : new Lens(0, 0, 0, 0, 0);
                chain.setUniform("X" + i, l.x);
                chain.setUniform("Y" + i, l.y);
                chain.setUniform("R" + i, l.r);
                chain.setUniform("Pull" + i, l.pull);
                chain.setUniform("Turn" + i, l.turn);
            }
            chain.setUniform("Sway", astray);
            chain.setUniform("Clock", mc.level == null ? 0 : (mc.level.getGameTime() % 24000 + pt) / 20f);
            RenderSystem.disableBlend();
            RenderSystem.disableDepthTest();
            chain.process(pt);
        } catch (Exception e) {
            failed = true;
            ArcanesOublies.LOGGER.warn("Space could not be bent on the picture (Void Shift, Oblivion); the game goes on without it", e);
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
        SEEN.clear();
        astray = 0;
    }
}
