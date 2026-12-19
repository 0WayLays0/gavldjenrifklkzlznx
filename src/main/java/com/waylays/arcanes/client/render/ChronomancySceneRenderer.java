package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.ChronomancyClient;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.entity.chronomancy.ChronomancyScene;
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
 * Chronomancy, drawn: clocks of light, gold, white, bronze and pale blue. A dial on the ground (rings, roman numerals,
 * hands crawling round, gears turning at its rim, an hourglass floating over its heart, motes of time drifting slowly up);
 * a quick dial under the caster whose time is quickened, gears racing round them; a rift of pale light torn in the air
 * and a wave of numerals and light running out of it; remnants of the caster, pale silhouettes replaying their last
 * moves a little behind them.
 */
public class ChronomancySceneRenderer extends EntityRenderer<ChronomancyScene> {
    private static final ResourceLocation LINE = tex("line"), NUMERALS = tex("numerals"), GEAR = tex("gear"), HOURGLASS = tex("hourglass");
    private static final ResourceLocation GLOW = BossMesh.GLOW;
    private static final int GOLD = 0xE9C46A, PALE = 0xFFF8E6, BRONZE = 0xB0703A, BLUE = 0x9FD8F0;
    private static final Vector3f X = new Vector3f(1, 0, 0), Y = new Vector3f(0, 1, 0), Z = new Vector3f(0, 0, 1);
    /** Vestigium: what its caster did, tick by tick (the newest first), for each scene. */
    private static final Map<ChronomancyScene, Deque<Snap>> TRAILS = new WeakHashMap<>();

    private record Snap(int tick, double x, double y, double z, float body, float head, float pitch, float limb, float limbSpeed, float attack, boolean crouch) {}

    public ChronomancySceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    private static ResourceLocation tex(String name) {
        return ArcanesOublies.id("textures/entity/chronomancy/" + name + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(ChronomancyScene e) {
        return LINE;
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
            case CHRONOS -> chronos(e, poseStack, buffer, age, fade);
            case TEMPUS -> tempus(e, poseStack, buffer, age, fade);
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

    private static Vector3f on(Vector3f centre, Vector3f u, Vector3f v, float r, float a) {
        return new Vector3f(centre).add(new Vector3f(u).mul(Mth.cos(a) * r)).add(new Vector3f(v).mul(Mth.sin(a) * r));
    }

    private static void circle(VertexConsumer c, PoseStack.Pose p, Vector3f centre, Vector3f u, Vector3f v, float r, float w, int argb) {
        Vector3f n = new Vector3f(u).cross(v).normalize();
        int segs = Math.max(24, (int) (r * 16));
        for (int s = 0; s < segs; s++) {
            float a0 = s * Mth.TWO_PI / segs, a1 = (s + 1) * Mth.TWO_PI / segs;
            Vector3f i0 = on(centre, u, v, r - w, a0), o0 = on(centre, u, v, r + w, a0), o1 = on(centre, u, v, r + w, a1), i1 = on(centre, u, v, r - w, a1);
            RenderHelper.vertex(c, p, i0.x, i0.y, i0.z, 0, 0, argb, FULL, n.x, n.y, n.z);
            RenderHelper.vertex(c, p, o0.x, o0.y, o0.z, 0, 1, argb, FULL, n.x, n.y, n.z);
            RenderHelper.vertex(c, p, o1.x, o1.y, o1.z, 1, 1, argb, FULL, n.x, n.y, n.z);
            RenderHelper.vertex(c, p, i1.x, i1.y, i1.z, 1, 0, argb, FULL, n.x, n.y, n.z);
        }
    }

    private static void stroke(VertexConsumer c, PoseStack.Pose p, Vector3f a, Vector3f b, Vector3f n, float w, int argb) {
        Vector3f side = new Vector3f(b).sub(a).cross(n);
        if (side.lengthSquared() < 1.0E-8f) {
            side = BossMesh.across(new Vector3f(b).sub(a).normalize());
        }
        side.normalize().mul(w);
        RenderHelper.vertex(c, p, a.x - side.x, a.y - side.y, a.z - side.z, 0, 0, argb, FULL, n.x, n.y, n.z);
        RenderHelper.vertex(c, p, a.x + side.x, a.y + side.y, a.z + side.z, 0, 1, argb, FULL, n.x, n.y, n.z);
        RenderHelper.vertex(c, p, b.x + side.x, b.y + side.y, b.z + side.z, 1, 1, argb, FULL, n.x, n.y, n.z);
        RenderHelper.vertex(c, p, b.x - side.x, b.y - side.y, b.z - side.z, 1, 0, argb, FULL, n.x, n.y, n.z);
    }

    /** A gear lying in the plane u, v, turned by {@code turn}. */
    private static void gear(MultiBufferSource buffer, PoseStack.Pose p, Vector3f centre, Vector3f u, Vector3f v, float size, float turn, int argb) {
        Vector3f ru = new Vector3f(u).mul(Mth.cos(turn)).add(new Vector3f(v).mul(Mth.sin(turn)));
        Vector3f rv = new Vector3f(v).mul(Mth.cos(turn)).sub(new Vector3f(u).mul(Mth.sin(turn)));
        BossMesh.plate(BossMesh.light(buffer, GEAR), p, centre, ru, rv, size, argb, FULL);
    }

    private void glowAt(MultiBufferSource buffer, PoseStack.Pose p, Vector3f at, float size, int argb) {
        Quaternionf q = this.entityRenderDispatcher.cameraOrientation();
        BossMesh.plate(BossMesh.light(buffer, GLOW), p, at, q.transform(new Vector3f(1, 0, 0)), q.transform(new Vector3f(0, 1, 0)), size, argb, FULL);
    }

    /**
     * A clock's dial in the plane u, v: rings, a band of roman numerals, minute marks, two hands ({@code time}: how far
     * they have gone, in turns of the minute hand), gears at its rim.
     */
    private static void dial(MultiBufferSource buffer, PoseStack.Pose p, Vector3f centre, Vector3f u, Vector3f v, float r, float time, float spin, float k) {
        VertexConsumer c = BossMesh.light(buffer, LINE);
        float w = Math.max(.03f, r * .012f);
        Vector3f n = new Vector3f(u).cross(v).normalize();
        circle(c, p, centre, u, v, r, w * 1.5f, glow(PALE, k));
        circle(c, p, centre, u, v, r * .74f, w, glow(GOLD, k * .8f));
        circle(c, p, centre, u, v, r * .5f, w * .8f, glow(BLUE, k * .7f));
        circle(c, p, centre, u, v, r * .1f, w * 1.2f, glow(GOLD, k));
        BossMesh.annulus(BossMesh.light(buffer, NUMERALS), p, centre, u, v, r * .76f, r * .97f, 72, 1, spin, 0, glow(GOLD, k * .85f), glow(GOLD, k * .85f), FULL, true);
        // The hands: the minute hand long and fine, the hour hand short and broad
        float minute = time * Mth.TWO_PI, hour = minute / 12;
        stroke(c, p, centre, on(centre, u, v, r * .7f, minute + spin), n, w * 1.1f, glow(PALE, k));
        stroke(c, p, centre, on(centre, u, v, r * .45f, hour + spin), n, w * 2, glow(GOLD, k));
        for (int g = 0; g < 4; g++) {
            float a = spin * .5f + g * Mth.HALF_PI + .4f;
            gear(buffer, p, on(centre, u, v, r * 1.08f, a), u, v, r * (g % 2 == 0 ? .3f : .22f), time * (g % 2 == 0 ? 3 : -4.2f), glow(BRONZE, k * .9f));
        }
    }

    /** An hourglass of light standing at {@code at}, slowly turning, {@code h} tall. */
    private static void hourglass(MultiBufferSource buffer, PoseStack.Pose p, Vector3f at, float h, float turn, int argb) {
        Vector3f u = new Vector3f(Mth.cos(turn), 0, Mth.sin(turn));
        VertexConsumer c = BossMesh.light(buffer, HOURGLASS);
        float hw = h * .25f, hh = h * .5f;
        for (Vector3f side : new Vector3f[] {u, new Vector3f(-u.z, 0, u.x)}) {
            Vector3f n = new Vector3f(side).cross(Y).normalize();
            Vector3f a = new Vector3f(at).sub(new Vector3f(side).mul(hw)).sub(0, hh, 0), b = new Vector3f(at).add(new Vector3f(side).mul(hw)).sub(0, hh, 0);
            Vector3f d = new Vector3f(at).add(new Vector3f(side).mul(hw)).add(0, hh, 0), e = new Vector3f(at).sub(new Vector3f(side).mul(hw)).add(0, hh, 0);
            RenderHelper.vertex(c, p, a.x, a.y, a.z, 0, 1, argb, FULL, n.x, n.y, n.z);
            RenderHelper.vertex(c, p, b.x, b.y, b.z, 1, 1, argb, FULL, n.x, n.y, n.z);
            RenderHelper.vertex(c, p, d.x, d.y, d.z, 1, 0, argb, FULL, n.x, n.y, n.z);
            RenderHelper.vertex(c, p, e.x, e.y, e.z, 0, 0, argb, FULL, n.x, n.y, n.z);
        }
    }

    // ---------------------------------------------------------------- Chronos

    private void chronos(ChronomancyScene e, PoseStack poseStack, MultiBufferSource buffer, float age, float k) {
        PoseStack.Pose p = poseStack.last();
        float r = e.getSize();
        // Time crawls in it: the hands barely move
        dial(buffer, p, new Vector3f(0, .06f, 0), X, Z, r, age * .004f, age * .002f, k);
        hourglass(buffer, p, new Vector3f(0, 2.4f + .15f * Mth.sin(age * .05f), 0), 1.6f, age * .01f, glow(GOLD, k * .9f));
        glowAt(buffer, p, new Vector3f(0, 2.4f, 0), 2.4f, glow(BLUE, k * .35f));
        // Ripples of slowed time running out slowly from its heart
        VertexConsumer c = BossMesh.light(buffer, LINE);
        for (int i = 0; i < 3; i++) {
            float t = ((age * .006f) + i / 3f) % 1;
            circle(c, p, new Vector3f(0, .1f, 0), X, Z, r * t, .05f, glow(BLUE, k * (1 - t) * .7f));
        }
        // Motes of time drifting slowly up
        for (int i = 0; i < 18; i++) {
            float a = ChronomancyScene.hash(e.getId() * 3 + i) * Mth.TWO_PI, d = r * Mth.sqrt(ChronomancyScene.hash(e.getId() * 5 + i));
            float y = ((age * .01f + ChronomancyScene.hash(e.getId() * 7 + i)) % 1) * 3.5f;
            glowAt(buffer, p, new Vector3f(Mth.cos(a) * d, y, Mth.sin(a) * d), .25f, glow(i % 3 == 0 ? GOLD : BLUE, k * (1 - y / 3.5f)));
        }
    }

    // ---------------------------------------------------------------- Tempus

    private void tempus(ChronomancyScene e, PoseStack poseStack, MultiBufferSource buffer, float age, float k) {
        PoseStack.Pose p = poseStack.last();
        Entity guard = e.getClientAnchor();
        Minecraft mc = Minecraft.getInstance();
        boolean self = guard != null && guard == mc.player;
        if (self) {
            ChronomancyClient.quickened(e.getLife() - e.tickCount);
        }
        // A quick dial under the feet, its hands racing; gears racing round the body; streaks of light left behind
        float show = self && mc.options.getCameraType().isFirstPerson() ? .45f : 1;
        dial(buffer, p, new Vector3f(0, .05f, 0), X, Z, 1.6f, age * .25f, age * .05f, k * show);
        for (int g = 0; g < 3; g++) {
            float a = age * .3f + g * Mth.TWO_PI / 3;
            Vector3f at = new Vector3f(Mth.cos(a) * .9f, 1 + .3f * Mth.sin(age * .2f + g), Mth.sin(a) * .9f);
            if (!self || show == 1) {
                gear(buffer, p, at, new Vector3f(-Mth.sin(a), 0, Mth.cos(a)), Y, .35f, age * .6f, glow(GOLD, k));
            }
        }
        if (guard != null) {
            Vec3 v = guard.getDeltaMovement();
            if (v.horizontalDistanceSqr() > .002 && (!self || show == 1)) {
                VertexConsumer c = BossMesh.light(buffer, LINE);
                Vector3f back = new Vector3f((float) -v.x, 0, (float) -v.z).normalize().mul(2.2f);
                for (int i = 0; i < 5; i++) {
                    Vector3f from = new Vector3f(0, .3f + i * .35f, 0);
                    stroke(c, p, from, new Vector3f(from).add(back), Y, .05f, glow(i % 2 == 0 ? BLUE : GOLD, k * .7f));
                }
            }
        }
    }

    // ---------------------------------------------------------------- Ruptura

    private void ruptura(ChronomancyScene e, PoseStack poseStack, MultiBufferSource buffer, float age) {
        PoseStack.Pose p = poseStack.last();
        Vec3 d3 = e.aim();
        Vector3f d = new Vector3f((float) d3.x, 0, (float) d3.z).normalize();
        Vector3f side = new Vector3f(-d.z, 0, d.x);
        float open = BossMesh.ramp(age, 0, ChronomancyScene.RIFT_OPEN);
        float close = 1 - BossMesh.ramp(age, ChronomancyScene.RIFT_OPEN + 6, ChronomancyScene.RIFT_OPEN + 26);
        VertexConsumer c = BossMesh.light(buffer, LINE);
        // The rift: a jagged tear of pale light, upright, across the way
        float rk = open * close;
        if (rk > .01f) {
            int n = 9;
            Vector3f prev = null;
            for (int i = 0; i <= n; i++) {
                float t = i / (float) n;
                float jag = (ChronomancyScene.hash(e.getId() * 11 + i) - .5f) * .9f * open;
                Vector3f pt = new Vector3f(side).mul(jag).add(0, .2f + t * 3.2f * open, 0);
                if (prev != null) {
                    stroke(c, p, prev, pt, d, .12f + .1f * rk, glow(PALE, rk));
                    stroke(c, p, prev, pt, d, .45f * rk, glow(BLUE, rk * .6f));
                }
                prev = pt;
            }
            glowAt(buffer, p, new Vector3f(0, 1.8f, 0), 3.5f * rk, glow(BLUE, rk * .6f));
            // Shards of clocks thrown out of it
            for (int g = 0; g < 4; g++) {
                float t = Math.max(0, age - 4 - g * 2) * .12f;
                Vector3f at = new Vector3f(side).mul((g % 2 == 0 ? 1 : -1) * t * 1.5f).add(new Vector3f(d).mul(t)).add(0, 1 + g * .5f, 0);
                gear(buffer, p, at, side, Y, .4f, age * .2f * (g % 2 == 0 ? 1 : -1), glow(BRONZE, rk));
            }
        }
        // The wave: an arc of light and numerals running straight ahead
        float front = e.waveAt(age);
        if (front >= 0 && front <= e.getSize()) {
            float wk = 1 - BossMesh.ramp(front, e.getSize() * .75f, e.getSize());
            Vector3f mid = new Vector3f(d).mul(front).add(0, 1.4f, 0);
            for (int i = 0; i < 3; i++) {
                float rr = 2.4f - i * .5f;
                Vector3f back = new Vector3f(d).mul(-i * .6f);
                Vector3f centre = new Vector3f(mid).add(back);
                circle(c, p, centre, side, Y, rr, .07f, glow(i == 0 ? PALE : BLUE, wk * (1 - i * .25f)));
            }
            BossMesh.annulus(BossMesh.light(buffer, NUMERALS), p, mid, side, Y, 1.7f, 2.3f, 48, 1, age * .2f, 0, glow(GOLD, wk * .8f), glow(GOLD, wk * .8f), FULL, true);
            glowAt(buffer, p, mid, 3.4f, glow(BLUE, wk * .5f));
        }
    }

    // ---------------------------------------------------------------- Vestigium

    private void vestigium(ChronomancyScene e, PoseStack poseStack, MultiBufferSource buffer, float age, float k) {
        PoseStack.Pose p = poseStack.last();
        // A dial at the caster's feet, turning backwards
        dial(buffer, p, new Vector3f(0, .05f, 0), X, Z, 1.3f, -age * .03f, -age * .01f, k * .6f);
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
            float a = k * (.5f - .08f * r);
            int argb = (int) (255 * Mth.clamp(a, 0, 1)) << 24 | (r % 2 == 0 ? GOLD : BLUE);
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
            } else {
                // Not a player: a silhouette of light its height
                SceneBuffers b = SceneBuffers.begin();
                float h = g.getBbHeight();
                glowAt(b, poseStack.last(), new Vector3f(0, h * .5f, 0), h * 1.1f, glow(BLUE, a));
                b.flush(out);
            }
            poseStack.popPose();
        }
    }
}
