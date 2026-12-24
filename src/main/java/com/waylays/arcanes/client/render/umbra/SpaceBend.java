package com.waylays.arcanes.client.render.umbra;

import com.mojang.blaze3d.systems.RenderSystem;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.umbra.HollowScene;
import com.waylays.arcanes.entity.umbra.UmbraScene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.util.Mth;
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
 * Space bent, on the picture itself (shaders/post/space_bend): drawn in and turned about a Black Rift, a ball of darkness, and
 * the disc of Swallowed Light. If it cannot be drawn, the game goes on without it.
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

    private SpaceBend() {}

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || failed || mc.level == null || mc.player == null) {
            return;
        }
        Vec3 cam = event.getCamera().getPosition();
        AABB near = new AABB(cam, cam).inflate(RANGE);
        List<UmbraScene> rifts = mc.level.getEntitiesOfClass(UmbraScene.class, near, s -> s.getKind() == UmbraScene.Kind.RIFT || s.getKind() == UmbraScene.Kind.ORB);
        List<HollowScene> discs = mc.level.getEntitiesOfClass(HollowScene.class, near, s -> s.getKind() == HollowScene.Kind.DISC);
        if (rifts.isEmpty() && discs.isEmpty()) {
            SEEN.clear();
            return;
        }
        float pt = mc.getTimer().getGameTimeDeltaPartialTick(false), step = Math.min(1, mc.getTimer().getRealtimeDeltaTicks() * .25f);
        Matrix4f onScreen = new Matrix4f(event.getProjectionMatrix()).mul(event.getModelViewMatrix());
        float zoom = Math.abs(event.getProjectionMatrix().m11());
        List<Lens> all = new ArrayList<>();
        Set<Long> known = new HashSet<>();
        for (UmbraScene s : rifts) {
            float age = s.age(pt);
            if (s.getKind() == UmbraScene.Kind.RIFT) {
                float open = UmbraSceneRenderer.ramp(age, 2, UmbraScene.RIFT_OPENING) * (s.state() == 1 ? 1 - Mth.clamp(s.sinceFlash(pt) / UmbraScene.RIFT_SHUT, 0, 1) : 1);
                add(all, known, s.getId(), s.getPosition(pt), 4.2f, 1, .42f * open, .35f * Mth.sin(age * .06f) * open, cam, onScreen, zoom, step);
            } else if (s.caster() != mc.getCameraEntity() || s.state() == 1) {
                add(all, known, s.getId(), s.getPosition(pt), 1.1f, .3f, .5f, .4f, cam, onScreen, zoom, step);
            }
        }
        for (HollowScene s : discs) {
            if (s.caster() != mc.getCameraEntity()) {
                add(all, known, s.getId(), s.getPosition(pt), 3.1f, HollowScene.DISC_R, .45f * UmbraSceneRenderer.ramp(s.age(pt), 0, 5), .5f, cam, onScreen, zoom, step);
            }
        }
        SEEN.keySet().retainAll(known);
        if (all.isEmpty()) {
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
            RenderSystem.disableBlend();
            RenderSystem.disableDepthTest();
            chain.process(pt);
        } catch (Exception e) {
            failed = true;
            ArcanesOublies.LOGGER.warn("Space could not be bent on the picture (Black Rift, Swallowed Light); the game goes on without it", e);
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
    }
}
