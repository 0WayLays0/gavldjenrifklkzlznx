package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.waylays.arcanes.client.ChronomancyClient;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.entity.chronomancy.ChronomancyScene;
import com.waylays.arcanes.spells.cosmos.Cosmos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.WeakHashMap;

import static com.waylays.arcanes.client.render.ElementFx.FULL;

/**
 * Chronomancy, drawn as Time Loop is ({@link TimeArt}): golden rings of sixty ticks, orange light sweeping them behind a cream hand, clocks turned to whoever
 * looks, beads of amber, and what time holds shimmering with its light. A great slow ring on the ground, its clock all but stopped; rings racing round the
 * caster whose time is quickened; a great clock torn in two and its ring running out of the rent; the caster's remnants, a clock running backwards at
 * their feet.
 */
public class ChronomancySceneRenderer extends EntityRenderer<ChronomancyScene> {
    private static final ResourceLocation GLOW = BossMesh.GLOW;
    /** Vestigium: what its caster did, tick by tick (the newest first), for each scene. */
    private static final Map<ChronomancyScene, Deque<Snap>> TRAILS = new WeakHashMap<>();

    private record Snap(int tick, double x, double y, double z, float body, float head, float pitch, float limb, float limbSpeed, float attack, boolean crouch) {}

    public ChronomancySceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(ChronomancyScene e) {
        return CosmosRender.CLOCK;
    }

    @Override
    public boolean shouldRender(ChronomancyScene e, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(ChronomancyScene e, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource out, int packedLight) {
        SceneBuffers buffer = SceneBuffers.begin();
        float age = e.tickCount + partialTicks;
        float fade = BossMesh.ramp(age, 0, 10) * (1 - BossMesh.ramp(age, e.getLife() - 12, e.getLife()));
        switch (e.getKind()) {
            case CHRONOS -> chronos(e, poseStack, buffer, age, partialTicks, fade);
            case TEMPUS -> tempus(e, poseStack, buffer, age, partialTicks, fade);
            case RUPTURA -> ruptura(e, poseStack, buffer, age);
            case VESTIGIUM -> vestigium(e, poseStack, buffer, age, fade);
        }
        buffer.flush(out);
        if (e.getKind() == ChronomancyScene.Kind.VESTIGIUM) {
            remnants(e, poseStack, out, age, partialTicks, fade);
        }
        super.render(e, entityYaw, partialTicks, poseStack, out, packedLight);
    }

    // ---------------------------------------------------------------- the pieces

    private static int glow(int rgb, float k) {
        return BossMesh.glow(rgb, Mth.clamp(k, 0, 1));
    }

    private void glowAt(MultiBufferSource buffer, PoseStack.Pose p, Vector3f at, float size, int argb) {
        Quaternionf q = this.entityRenderDispatcher.cameraOrientation();
        BossMesh.plate(BossMesh.light(buffer, GLOW), p, at, q.transform(new Vector3f(1, 0, 0)), q.transform(new Vector3f(0, 1, 0)), size, argb, FULL);
    }

    private static void stroke(MultiBufferSource buffer, PoseStack poseStack, Vector3f a, Vector3f b, float w, int rgb, float k) {
        GlyphRender.beam(buffer.getBuffer(SpellRenderTypes.glow(GlyphRender.STROKE)), poseStack.last(), new Vec3(a), new Vec3(b), w, RuneRender.additive(rgb, k));
    }

    /** The clock's face turned to the camera at height {@code y}, its hands at {@code hour} and {@code minute} (turns). */
    private void clock(PoseStack poseStack, MultiBufferSource buffer, float y, float size, float k, float hour, float minute, float second) {
        if (k <= .02f) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(0, y, 0);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        poseStack.mulPose(Axis.YP.rotationDegrees(180));
        CosmosRender.clock(poseStack, buffer, size, k, hour, minute, second);
        poseStack.popPose();
    }

    /** Whether {@code e} is who is looking, from their own eyes. */
    private static boolean own(Entity e) {
        Minecraft mc = Minecraft.getInstance();
        return e == mc.player && mc.options.getCameraType().isFirstPerson();
    }

    // ---------------------------------------------------------------- Chronos

    private void chronos(ChronomancyScene e, PoseStack poseStack, MultiBufferSource buffer, float age, float partialTicks, float k) {
        float r = e.getSize();
        // Time crawls in it: the hand takes the whole spell to go round, the inner ring creeps the other way
        poseStack.pushPose();
        poseStack.translate(0, .07f, 0);
        TimeArt.ring(poseStack, buffer, r * BossMesh.ramp(age, 0, 9), age / Math.max(1, e.getLife()), false, k);
        poseStack.mulPose(Axis.YP.rotationDegrees(age * .25f));
        TimeArt.ring(poseStack, buffer, r * .56f * BossMesh.ramp(age, 4, 12), -age * .003f, true, k * .75f);
        // Ripples of slowed time, running out slowly from its heart
        for (int i = 0; i < 2; i++) {
            float t = (age * .006f + i / 2f) % 1;
            ripple(poseStack, buffer, r * t, k * (1 - t) * .6f);
        }
        poseStack.popPose();
        // Its clock over the middle, all but stopped; beads of amber hanging in the air, hardly rising
        clock(poseStack, buffer, 2.7f + .1f * Mth.sin(age * .04f), 1.05f, .95f * k, age * .0004f + .3f, age * .004f, -1);
        for (int i = 0; i < 14; i++) {
            float a = ChronomancyScene.hash(e.getId() * 3 + i) * Mth.TWO_PI, d = r * Mth.sqrt(ChronomancyScene.hash(e.getId() * 5 + i));
            float y = (age * .006f + ChronomancyScene.hash(e.getId() * 7 + i)) % 1;
            poseStack.pushPose();
            poseStack.translate(Mth.cos(a) * d, .2f + y * 3, Mth.sin(a) * d);
            CosmosRender.star(poseStack, buffer, .16f + .12f * ChronomancyScene.hash(i), i % 3 == 0 ? Cosmos.CREAM : Cosmos.AMBER, k * Math.min(1, 4 * Math.min(y, 1 - y)), age * 2);
            poseStack.popPose();
        }
        // Whoever is caught in it shimmers with its light, as Time Loop's prisoner does
        if (!CosmosRender.inEcho()) {
            int n = 0;
            for (LivingEntity held : e.level().getEntitiesOfClass(LivingEntity.class, e.getBoundingBox().inflate(r, 2.5, r), x -> x.isAlive() && !x.isSpectator() && !own(x)
                    && x.distanceToSqr(e.getX(), x.getY(), e.getZ()) <= r * r && !x.getUUID().equals(e.getOwnerUUID()))) {
                if (n++ >= 6) {
                    break;
                }
                Vec3 off = held.getPosition(partialTicks).subtract(e.getPosition(partialTicks));
                poseStack.pushPose();
                poseStack.translate(off.x, off.y, off.z);
                CosmosRender.echo(held, poseStack, buffer, partialTicks, Cosmos.AMBER, (.2f + .1f * Mth.sin(age * .1f)) * k, age * .008f);
                poseStack.popPose();
            }
        }
    }

    /** A thin ring of gold light, flat. */
    private static void ripple(PoseStack poseStack, MultiBufferSource buffer, float r, float k) {
        int n = 40;
        for (int i = 0; i < n && k > .01f; i++) {
            float a = i * Mth.TWO_PI / n, b = (i + 1) * Mth.TWO_PI / n;
            stroke(buffer, poseStack, new Vector3f(Mth.cos(a) * r, 0, Mth.sin(a) * r), new Vector3f(Mth.cos(b) * r, 0, Mth.sin(b) * r), .07f, Cosmos.GOLD, k);
        }
    }

    // ---------------------------------------------------------------- Tempus

    private void tempus(ChronomancyScene e, PoseStack poseStack, MultiBufferSource buffer, float age, float partialTicks, float k) {
        Entity guard = e.getClientAnchor();
        if (guard != null && guard == Minecraft.getInstance().player) {
            ChronomancyClient.quickened(e.getLife() - e.tickCount);
        }
        boolean eyes = guard != null && own(guard);
        // A ring at the feet, its hand racing
        poseStack.pushPose();
        poseStack.translate(0, .06f, 0);
        TimeArt.ring(poseStack, buffer, 1.35f, age * .06f, false, k * (eyes ? .45f : 1));
        poseStack.popPose();
        if (eyes) {
            return;
        }
        float h = guard == null ? 1.8f : guard.getBbHeight();
        // Two more about the body, tilted across each other, and a clock over the head, its hands whirling
        for (int i = 0; i < 2; i++) {
            poseStack.pushPose();
            poseStack.translate(0, h * .55f, 0);
            poseStack.mulPose(Axis.YP.rotationDegrees(age * (i == 0 ? 9 : -7)));
            poseStack.mulPose(Axis.XP.rotationDegrees(i == 0 ? 24 : -30));
            TimeArt.ring(poseStack, buffer, .95f + .12f * i, age * (i == 0 ? .09f : -.07f), i == 1, k * .75f);
            poseStack.popPose();
        }
        clock(poseStack, buffer, h + .75f, .5f, .9f * k, age * .012f, age * .14f, age * .31f);
        if (guard != null && !CosmosRender.inEcho()) {
            CosmosRender.echo(guard, poseStack, buffer, partialTicks, Cosmos.AMBER, (.18f + .08f * Mth.sin(age * .9f)) * k, age * .09f);
            Vec3 v = guard.getDeltaMovement();
            if (v.horizontalDistanceSqr() > .002) {
                Vector3f back = new Vector3f((float) -v.x, 0, (float) -v.z).normalize().mul(2.1f);
                for (int i = 0; i < 5; i++) {
                    Vector3f from = new Vector3f(0, .3f + i * .35f, 0);
                    stroke(buffer, poseStack, from, new Vector3f(from).add(back), .06f, i % 2 == 0 ? Cosmos.ORANGE : Cosmos.GOLD, k * .7f);
                }
            }
        }
    }

    // ---------------------------------------------------------------- Ruptura

    private void ruptura(ChronomancyScene e, PoseStack poseStack, MultiBufferSource buffer, float age) {
        Vec3 d = e.aim();
        float yaw = (float) Mth.atan2(d.x, d.z), open = BossMesh.ramp(age, 0, ChronomancyScene.RIFT_OPEN);
        float close = 1 - BossMesh.ramp(age, ChronomancyScene.RIFT_OPEN + 6, ChronomancyScene.RIFT_OPEN + 26), rk = open * close;
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotation(yaw));
        if (rk > .01f) {
            // A great clock standing across the way, its face split from top to bottom; its two halves come apart as time tears
            float apart = .55f * BossMesh.ramp(age, ChronomancyScene.RIFT_OPEN - 5, ChronomancyScene.RIFT_OPEN + 4);
            poseStack.pushPose();
            poseStack.translate(0, 1.75f, 0);
            CosmosRender.clock(poseStack, buffer, 1.55f * open, .75f * rk * (1 - apart), -age * .02f, -age * .2f, -1);
            poseStack.mulPose(Axis.XP.rotationDegrees(90));
            TimeArt.ring(poseStack, buffer, 1.6f * open + apart, -age * .11f, true, rk);
            poseStack.popPose();
            int n = 9;
            Vector3f before = null;
            for (int i = 0; i <= n; i++) {
                float t = i / (float) n, jag = (ChronomancyScene.hash(e.getId() * 11 + i) - .5f) * .8f * open;
                Vector3f at = new Vector3f(jag, .1f + t * 3.3f * open, 0);
                if (before != null) {
                    float wide = (.18f + .5f * apart) * Mth.sin(t * Mth.PI * .9f + .2f);
                    stroke(buffer, poseStack, before, at, wide * 2.4f, Cosmos.ORANGE, rk * .55f);
                    stroke(buffer, poseStack, before, at, wide, Cosmos.CREAM, rk);
                }
                before = at;
            }
            glowAt(buffer, poseStack.last(), new Vector3f(0, 1.75f, 0), 3.6f * rk, glow(Cosmos.AMBER, rk * .5f));
        }
        poseStack.popPose();
        // The wave: the clock's ring torn loose, running straight ahead, two after it, fainter
        float front = e.waveAt(age);
        if (front >= 0 && front <= e.getSize()) {
            float wk = 1 - BossMesh.ramp(front, e.getSize() * .75f, e.getSize());
            Vec3 way = d.normalize();
            for (int i = 0; i < 3; i++) {
                float at = front - i * .8f;
                if (at < 0) {
                    continue;
                }
                poseStack.pushPose();
                poseStack.translate(way.x * at, 1.5f, way.z * at);
                poseStack.mulPose(Axis.YP.rotation(yaw));
                poseStack.mulPose(Axis.XP.rotationDegrees(90));
                TimeArt.ring(poseStack, buffer, 1.9f - i * .4f, -age * .12f - i * .2f, true, wk * (1 - i * .3f));
                if (i == 0) {
                    TimeArt.beads(poseStack, buffer, 1.9f, 6, .3f, age * .12f, age * 6, wk);
                }
                poseStack.popPose();
            }
            glowAt(buffer, poseStack.last(), new Vector3f((float) (way.x * front), 1.5f, (float) (way.z * front)), 3, glow(Cosmos.ORANGE, wk * .4f));
        }
    }

    // ---------------------------------------------------------------- Vestigium

    private void vestigium(ChronomancyScene e, PoseStack poseStack, MultiBufferSource buffer, float age, float k) {
        // The clock at the caster's feet, running backwards, a bead for each remnant
        poseStack.pushPose();
        poseStack.translate(0, .06f, 0);
        TimeArt.ring(poseStack, buffer, 1.25f, -age * .03f, true, k * .85f);
        TimeArt.beads(poseStack, buffer, 1.25f, e.count(), .28f, -age * .05f, age * 4, k);
        poseStack.popPose();
    }

    /** The remnants: the caster as they were a few moments ago, pale and see-through, one behind the other. */
    private void remnants(ChronomancyScene e, PoseStack poseStack, MultiBufferSource out, float age, float partialTicks, float k) {
        Entity guard = e.getClientAnchor();
        if (!(guard instanceof LivingEntity g)) {
            return;
        }
        Deque<Snap> trail = TRAILS.computeIfAbsent(e, x -> new ArrayDeque<>());
        if (trail.isEmpty() || trail.peekFirst().tick != e.tickCount) {
            trail.addFirst(new Snap(e.tickCount, g.getX(), g.getY(), g.getZ(), g.yBodyRot, g.yHeadRot, g.getXRot(), g.walkAnimation.position(),
                    g.walkAnimation.speed(), g.getAttackAnim(0), g.isCrouching()));
            while (trail.size() > ChronomancyScene.REMNANT_GAP * (e.count() + 1) + 2) {
                trail.removeLast();
            }
        }
        Snap[] snaps = trail.toArray(new Snap[0]);
        Vec3 here = e.getPosition(partialTicks);
        for (int r = 1; r <= e.count(); r++) {
            int i = r * ChronomancyScene.REMNANT_GAP;
            if (i >= snaps.length) {
                break;
            }
            Snap s = snaps[i];
            float a = k * (.42f - .06f * r);
            int argb = (int) (255 * Mth.clamp(a, 0, 1)) << 24 | (r % 2 == 0 ? Cosmos.GOLD : Cosmos.AMBER);
            poseStack.pushPose();
            poseStack.translate(s.x - here.x, s.y - here.y, s.z - here.z);
            if (g instanceof AbstractClientPlayer pl && this.entityRenderDispatcher.getRenderer(pl) instanceof PlayerRenderer pr) {
                PlayerModel<AbstractClientPlayer> model = pr.getModel();
                poseStack.mulPose(Axis.YP.rotationDegrees(180 - s.body));
                poseStack.scale(-1, -1, 1);
                poseStack.translate(0, -1.501, 0);
                model.attackTime = s.attack;
                model.crouching = s.crouch;
                model.riding = false;
                model.young = false;
                model.setupAnim(pl, s.limb, s.limbSpeed, age, Mth.wrapDegrees(s.head - s.body), s.pitch);
                VertexConsumer vc = out.getBuffer(RenderType.entityTranslucent(pl.getSkin().texture()));
                model.renderToBuffer(poseStack, vc, FULL, OverlayTexture.NO_OVERLAY, argb);
                // And the same lines of light over them as over what time holds
                model.renderToBuffer(poseStack, out.getBuffer(RenderType.energySwirl(CosmosRender.SCANLINES, age * .01f, age * .03f)), FULL, OverlayTexture.NO_OVERLAY,
                        RuneRender.additive(Cosmos.AMBER, a * 1.3f));
            } else {
                // Not a player: a silhouette of light its height
                SceneBuffers b = SceneBuffers.begin();
                float h = g.getBbHeight();
                glowAt(b, poseStack.last(), new Vector3f(0, h * .5f, 0), h * 1.1f, glow(Cosmos.AMBER, a));
                b.flush(out);
            }
            poseStack.popPose();
        }
    }
}
