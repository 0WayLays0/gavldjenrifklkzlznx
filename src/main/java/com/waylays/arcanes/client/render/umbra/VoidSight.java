package com.waylays.arcanes.client.render.umbra;

import com.waylays.arcanes.entity.umbra.ShadeScene;
import com.mojang.blaze3d.systems.RenderSystem;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.umbra.HollowForms;
import com.waylays.arcanes.entity.umbra.HollowScene;
import com.waylays.arcanes.entity.umbra.UmbraScene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;

/**
 * What the void does to the picture itself (shaders/post/void_sight): near it the world loses its colours; at its heaviest
 * blows, and to the eyes of one who is nowhere, the world is a pale empty sheet with only what is black left on it; a
 * cut (Severance) goes through the picture as through the rest, its two halves slid apart; under a black sun there is next to
 * no light; and whoever is near one who calls on it is afraid ({@link Dread}). The pale instants never come one
 * upon another, and not at all to those who have asked the game for no flashes. If it cannot be drawn, the game goes on
 * without it.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class VoidSight {
    private static final double RANGE = 64;
    /** A pale instant: how long, and how long at least from one to the next (ticks). */
    private static final int PALE = 7, APART = 26;

    private static PostChain chain;
    private static boolean failed;
    private static int width, height;
    /** How far the colours have gone, and the world turned pale for one who is nowhere. */
    private static float drained, away;
    /** When the last pale instant began, and what has brought one already. */
    private static float paleAt = -1000;
    private static final Set<Long> DONE = new HashSet<>();

    private VoidSight() {}

    /** Whether the one who looks is nowhere (Nowhere): all they see that lives is black. */
    static boolean nowhere() {
        return Minecraft.getInstance().getCameraEntity() instanceof LivingEntity e && HollowForms.of(e, HollowScene.Kind.NOWHERE) != null;
    }

    /** Before space is bent: it reads how far each thing is, and bending forgets it. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || failed || mc.level == null || mc.player == null) {
            return;
        }
        Vec3 cam = event.getCamera().getPosition();
        float pt = mc.getTimer().getGameTimeDeltaPartialTick(false), step = Math.min(1, mc.getTimer().getRealtimeDeltaTicks() * .12f), now = mc.level.getGameTime() % 1000000 + pt;
        AABB near = new AABB(cam, cam).inflate(RANGE);
        float drain = 0, fear = 0, night = 0, none = 0;
        HollowScene line = null;
        for (UmbraScene s : mc.level.getEntitiesOfClass(UmbraScene.class, near.inflate(48))) {
            float age = s.age(pt), far = (float) s.getPosition(pt).distanceTo(cam);
            drain = Math.max(drain, switch (s.getKind()) {
                case RIFT -> .60f * within(far, 18);
                case ERASURE -> s.state() == 0 ? .55f * within(far, 14) : 0;
                case ORB -> .40f * within(far, 10);
                case TENDRILS -> .50f * within(far, 14);
                case ECLIPSE -> .90f * s.nightOver(mc.player, pt);
                case BURST -> 0f;
            });
            if (!mc.player.getUUID().equals(s.getOwnerUUID())) {
                fear = Math.max(fear, switch (s.getKind()) {
                    case RIFT -> .7f * within(far, 30);
                    case ERASURE, ORB -> .5f * within(far, 18);
                    case TENDRILS -> .8f * within(far, 32);
                    case ECLIPSE -> s.nightOver(mc.player, pt);
                    case BURST -> 0f;
                });
            }
            if (s.getKind() == UmbraScene.Kind.ECLIPSE) {
                night = Math.max(night, s.nightOver(mc.player, pt));
                none = Math.max(none, s.totality(pt) * Math.min(1, 1.5f * s.nightOver(mc.player, pt)));
            }
            if (s.getKind() == UmbraScene.Kind.ERASURE && s.state() == 0 && age >= UmbraScene.FLAT && age < UmbraScene.FLAT + 2) {
                strike(s.getId(), 0, far, 26, now);
            } else if (s.getKind() == UmbraScene.Kind.BURST && s.getSize() >= 2.3f && age < 2) {
                strike(s.getId(), 0, far, 26, now);
            } else if (s.getKind() == UmbraScene.Kind.ECLIPSE && s.state() == 2 && s.sinceFlash(pt) < 2) {
                strike(s.getId(), 0, far, 80, now);
            }
        }
        for (HollowScene s : mc.level.getEntitiesOfClass(HollowScene.class, near)) {
            float age = s.age(pt), far = (float) s.getPosition(pt).distanceTo(cam);
            if (!mc.player.getUUID().equals(s.getOwnerUUID())) {
                fear = Math.max(fear, switch (s.getKind()) {
                    case INCARNATE, OTHER -> within(far, 40) * s.turned(pt);
                    case HALO, MONOLITH, RAIN -> .75f * within(far, 34);
                    case NOWHERE -> .6f * within(far, 14);
                    case DISC, RAY, CUT, PASSAGE -> .5f * within(far, 20);
                });
            }
            switch (s.getKind()) {
                case INCARNATE -> {
                    drain = Math.max(drain, .72f * within(far, 22) * s.turned(pt));
                    if (s.state() == 0 && age >= HollowScene.COMING && age < HollowScene.COMING + 2) {
                        strike(s.getId(), 0, far, 32, now);
                    }
                }
                case MONOLITH -> {
                    drain = Math.max(drain, .85f * within(far, 24) * Mth.clamp(age / HollowScene.FALL, 0, 1) * (s.state() == 2 ? 1 - Mth.clamp(s.sinceFlash(pt) / HollowScene.GONE, 0, 1) : 1));
                    if (age >= HollowScene.FALL && age < HollowScene.FALL + 2) {
                        strike(s.getId(), 0, far, 36, now);
                    } else if (s.state() == 2 && s.end().lengthSqr() > .5 && s.sinceFlash(pt) < 2) {
                        strike(s.getId(), 1, far, 36, now);
                    }
                }
                case RAIN -> drain = Math.max(drain, .60f * within(far, 26));
                case DISC -> drain = Math.max(drain, .35f * within(far, 10));
                case HALO -> drain = Math.max(drain, .45f * within(far, 14) * (s.state() == 1 ? 0 : 1));
                case OTHER -> drain = Math.max(drain, .72f * within(far, 22) * s.turned(pt));
                case PASSAGE -> {
                    drain = Math.max(drain, .45f * within(far, 26));
                    if (s.state() == 1 && s.sinceFlash(pt) < 2 && s.struck().length > 0) {
                        strike(s.getId(), 2, (float) s.end().distanceTo(cam), 32, now);
                    }
                }
                case RAY -> {
                    drain = Math.max(drain, .6f * within(far, 32));
                    if (age >= 1 && age < 3) {
                        strike(s.getId(), 0, far, 32, now);
                    }
                }
                case CUT -> {
                    if (age < HollowScene.FALLS + 14 && cuts(s, mc, cam) && (line == null || s.age(pt) < line.age(pt))) {
                        line = s;
                    }
                    if (age < 20) {
                        drain = Math.max(drain, .5f * within(far, 24));
                    }
                }
                default -> {
                }
            }
        }
        for (ShadeScene s : mc.level.getEntitiesOfClass(ShadeScene.class, near, ShadeScene::active)) {
            float far = (float) s.getPosition(pt).distanceTo(cam);
            boolean own = mc.player.getUUID().equals(s.getOwnerUUID()) || s.caster() == mc.player;
            drain = Math.max(drain, switch (s.getKind()) {
                case POOL -> s.state() == 0 ? .55f * within(far, 16) : 0;
                case HARROW, PUPPET -> .55f * within(far, 22);
                case POSSESS -> (own ? .7f : .35f) * within(far, 16);
                case WAKE -> 0f;
            });
            if (!own) {
                fear = Math.max(fear, switch (s.getKind()) {
                    case POOL, PUPPET -> .7f * within(far, 24);
                    case HARROW -> .8f * within(far, 32);
                    case POSSESS -> (s.victim() == mc.player ? 1 : .5f) * within(far, 18);
                    case WAKE -> .25f * within(far, 10);
                });
            }
        }
        for (ShadeScene s : mc.level.getEntitiesOfClass(ShadeScene.class, near, s -> s.getKind() == ShadeScene.Kind.HARROW && s.state() == 3 && s.sinceFlash(pt) < 2)) {
            strike(s.getId(), 0, (float) s.from().distanceTo(cam), 40, now);
        }
        if (DONE.size() > 200) {
            DONE.clear();
        }
        drained += (drain - drained) * step;
        away = Mth.approach(away, nowhere() ? 1 : 0, step * 1.6f);
        float since = now - paleAt, pale = Math.max(away, since < 0 || since > PALE ? 0 : Math.min(1, since / .8f) * (1 - Mth.clamp((since - 2.2f) / (PALE - 2.2f), 0, 1)));
        Dread.tick(mc, fear, now, step);
        float left = Mth.lerp(none, .60f * night, .995f);
        if (drained < .01f && pale < .01f && line == null && Dread.fear < .01f && left < .01f) {
            return;
        }
        draw(mc, event, pt, now, pale, left, line);
    }

    /** 1 near, 0 at {@code r} blocks and further. */
    private static float within(float far, float r) {
        float k = Mth.clamp(1.35f * (1 - far / r), 0, 1);
        return k * k * (3 - 2 * k);
    }

    /** A blow of the void is struck, {@code far} away: the world goes pale for an instant, if it has not just done so. */
    private static void strike(int scene, int which, float far, float r, float now) {
        if (far > r || !DONE.add((long) scene << 2 | which)) {
            return;
        }
        if (now - paleAt > APART || now < paleAt) {
            if (!Minecraft.getInstance().options.hideLightningFlash().get()) {
                paleAt = now;
            }
        }
    }

    /** Whether the cut goes through the eyes of the one who looks: it is theirs, or it has gone through them. */
    private static boolean cuts(HollowScene s, Minecraft mc, Vec3 cam) {
        if (s.caster() == mc.getCameraEntity()) {
            return true;
        }
        for (int id : s.struck()) {
            if (mc.getCameraEntity() != null && id == mc.getCameraEntity().getId()) {
                return true;
            }
        }
        Vec3 to = cam.subtract(s.position());
        return Math.abs(to.dot(s.end())) < .8 && to.length() < s.getSize() && to.normalize().dot(s.aim()) > .5;
    }

    private static void draw(Minecraft mc, RenderLevelStageEvent event, float pt, float now, float pale, float night, @javax.annotation.Nullable HollowScene line) {
        int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight();
        try {
            if (chain == null) {
                chain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(), ArcanesOublies.id("shaders/post/void_sight.json"));
                width = height = -1;
            }
            if (w != width || h != height) {
                chain.resize(w, h);
                width = w;
                height = h;
            }
            float x = 0, y = 1, c = 0, slip = 0, gap = 0;
            if (line != null) {
                // The plane of the cut as the eye sees it: on the picture, a line
                Matrix4f look = event.getModelViewMatrix();
                Vector3f n = look.transformDirection(line.end().toVector3f());
                float zoom = Math.abs(event.getProjectionMatrix().m11()), len = Mth.sqrt(n.x * n.x + n.y * n.y), age = line.age(pt);
                if (len > .25f) {
                    x = n.x / len;
                    y = n.y / len;
                    c = n.z / len * zoom;
                    // First only the line; then the two halves of the world are not where they were; then, slowly, they are again
                    float since = age - HollowScene.FALLS, shut = Mth.clamp(since / 13, 0, 1);
                    gap = since < 0 ? .0016f * Mth.clamp(age, 0, 1) : .011f * (1 - shut) * (1 - shut);
                    slip = since < 0 ? 0 : .075f * Math.min(1, since / .7f) * (1 - shut * shut * (3 - 2 * shut));
                }
            }
            chain.setUniform("Drain", drained);
            chain.setUniform("Pale", pale);
            chain.setUniform("LineX", x);
            chain.setUniform("LineY", y);
            chain.setUniform("LineC", c);
            chain.setUniform("Slip", slip);
            chain.setUniform("Gap", gap);
            chain.setUniform("Clock", now % 1000 / 20f);
            float[] shade = Dread.shade(now);
            chain.setUniform("Night", night);
            chain.setUniform("Fear", Dread.dark());
            chain.setUniform("Beat", Dread.beat(now));
            chain.setUniform("ShadeK", shade[0]);
            chain.setUniform("ShadeX", shade[1]);
            RenderSystem.disableBlend();
            RenderSystem.disableDepthTest();
            chain.process(pt);
        } catch (Exception e) {
            failed = true;
            ArcanesOublies.LOGGER.warn("The world could not be drawn as the void leaves it; the game goes on without it", e);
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
        drained = away = 0;
        paleAt = -1000;
        DONE.clear();
        Dread.forget();
    }
}
