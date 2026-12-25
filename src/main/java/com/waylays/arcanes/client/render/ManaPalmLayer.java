package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.umbra.VoidBodies;
import com.waylays.arcanes.spells.Gesture;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.capabilities.magic.SyncedSpellData;
import io.redspace.ironsspellbooks.player.ClientMagicData;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix3f;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * The mana of a great attack ({@link Gesture#GREAT}): a pale blue light that gathers over the caster's left palm while their
 * right hand turns over it, threads of it drawn from that hand, motes falling in from the air around; and, as the spell goes
 * off, pushed away before them in rings.
 */
public class ManaPalmLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    private static final int PALE = 0xCFF1FF, BLUE = 0x7FD3FF, DEEP = 0x3FA2F2;
    /** How long the push is seen; how long, at least, it was charged for. */
    private static final int PUSH = 9, CHARGED = 16;

    /** Whoever is at it: since when, last seen so when, when they let go of it, and how much of it there was. */
    private static final class State {
        float since, seen, pushed = -100, grown;
        boolean on;
    }

    private static final Map<Integer, State> STATES = new HashMap<>();

    public ManaPalmLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    private static State state(LivingEntity e, float now) {
        SyncedSpellData data = ClientMagicData.getSyncedSpellData(e);
        AbstractSpell spell = data != null && data.isCasting() ? SpellRegistry.getSpell(data.getCastingSpellId()) : null;
        boolean on = spell != null && Gesture.of(spell) == Gesture.GREAT && spell.getCastType() != CastType.CONTINUOUS;
        State s = STATES.get(e.getId());
        if (s == null && !on) {
            return null;
        }
        if (s == null) {
            if (STATES.size() > 64) {
                STATES.values().removeIf(x -> Math.abs(now - x.seen) > 100);
            }
            s = new State();
            STATES.put(e.getId(), s);
        }
        if (on && (!s.on || now < s.since || now - s.seen > 10)) {
            s.since = now;
            s.on = true;
            s.pushed = -100;
        } else if (!on && s.on) {
            s.on = false;
            s.pushed = now - s.since >= CHARGED && now - s.seen < 5 ? now : -100;
        }
        if (on) {
            s.seen = now;
            s.grown = Mth.clamp((now - s.since) / 34, 0, 1);
        }
        return s;
    }

    /** Where the palm of {@code arm} is, in the model's own space. */
    private static Vector3f palm(ModelPart arm, float in) {
        PoseStack own = new PoseStack();
        arm.translateAndRotate(own);
        return own.last().pose().transformPosition(new Vector3f(in / 16, 10 / 16f, 0));
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource out, int light, T e, float limbSwing, float limbSwingAmount, float pt, float ageInTicks, float netHeadYaw, float headPitch) {
        float now = e.level().getGameTime() % 1000000 + pt;
        State s = state(e, now);
        if (s == null || e.isInvisible()) {
            return;
        }
        float pushed = now - s.pushed;
        if (!s.on && (pushed < 0 || pushed > PUSH)) {
            return;
        }
        Vector3f left = palm(getParentModel().leftArm, 1), right = palm(getParentModel().rightArm, -1);
        // Whoever looks, in the model's own space (its y is down)
        Camera cam = Minecraft.getInstance().gameRenderer.getMainCamera();
        Matrix3f in = new Matrix3f(ps.last().pose()).invert();
        Vector3f across = in.transform(new Vector3f(cam.getLeftVector())).normalize(), up = in.transform(new Vector3f(cam.getUpVector())).normalize();
        SceneBuffers b = SceneBuffers.begin();
        VertexConsumer glow = BossMesh.light(b, VoidBodies.POINT);
        int full = LightTexture.FULL_BRIGHT, none = 0xFF000000;
        if (s.on) {
            float age = now - s.since, k = s.grown, r = Mth.lerp(Mth.sqrt(k), .03f, .17f) * (1 + .05f * Mth.sin(age * .9f)), come = Mth.clamp(age / 6, 0, 1);
            Vector3f at = new Vector3f(left).lerp(right, .34f).add(0, -.05f - r * .6f, 0);
            BossMesh.plate(glow, ps.last(), at, across, up, r * 9, BossMesh.glow(DEEP, .42f * come), full);
            BossMesh.plate(glow, ps.last(), at, across, up, r * 5, BossMesh.glow(BLUE, .8f * come), full);
            BossMesh.plate(glow, ps.last(), at, across, up, r * 2.6f, BossMesh.glow(0xFFFFFF, come), full);
            VertexConsumer line = BossMesh.light(b, com.waylays.arcanes.client.render.umbra.VoidBody.WHITE);
            // Rings of it, each on its own way round
            for (int i = 0; i < 3; i++) {
                float a = age * (.16f + .05f * i) * (i == 1 ? -1 : 1) + i * 2.1f;
                Vector3f u = new Vector3f(Mth.cos(a), .35f * (i - 1), Mth.sin(a)).normalize(), v = new Vector3f(-Mth.sin(a) * .35f, 1, Mth.cos(a) * .35f * (i - 1)).normalize();
                v.sub(new Vector3f(u).mul(u.dot(v))).normalize();
                float rr = r * (1.5f + .42f * i);
                int lit = BossMesh.glow(i == 1 ? PALE : BLUE, .85f * come);
                BossMesh.annulus(line, ps.last(), at, u, v, rr, rr + .008f + .008f * k, 28, 1, 0, 0, lit, lit, full, true);
            }
            // Drawn in from the air
            for (int i = 0; i < 16; i++) {
                float t = (age * .045f + BossMesh.hash(i * 7)) % 1, a = i * 2.4f + t * 5, far = (1 - t) * (.55f + .5f * BossMesh.hash(i * 3)) * (.5f + .5f * k);
                Vector3f p = new Vector3f(Mth.cos(a) * far, -(1 - t) * .5f * (BossMesh.hash(i * 5) - .35f), Mth.sin(a) * far).add(at);
                BossMesh.plate(glow, ps.last(), p, across, up, .035f + .05f * t, BossMesh.glow(i % 3 == 0 ? 0xFFFFFF : BLUE, Mth.sin(t * Mth.PI) * come), full);
            }
            // Threads of it, from the hand that turns
            for (int i = 0; i < 3; i++) {
                Vector3f last = null;
                for (int j = 0; j <= 8; j++) {
                    float t = j / 8f, w = Mth.sin(t * Mth.PI) * .07f;
                    Vector3f p = new Vector3f(right).lerp(at, t).add(w * Mth.sin(age * .5f + i * 2.1f + t * 6), w * Mth.cos(age * .43f + i * 1.7f + t * 5), w * Mth.sin(age * .37f + i + t * 4));
                    if (last != null) {
                        Vector3f d = new Vector3f(p).sub(last), side = d.cross(new Vector3f(across).cross(up)).normalize(.007f + .006f * k);
                        int lit = BossMesh.glow(PALE, .7f * come * Mth.sin(t * Mth.PI * .8f + .3f));
                        BossMesh.quad2(line, ps.last(), new Vector3f(last).add(side), new Vector3f(last).sub(side), new Vector3f(p).sub(side), new Vector3f(p).add(side), 0, 0, 1, 0, 1, 1, 0, 1, lit, lit, full);
                    }
                    last = p;
                }
            }
        } else {
            // Away with it, before them (the model looks towards -z)
            float t = pushed / PUSH, fade = (1 - t) * (1 - t), big = .5f + .5f * s.grown;
            Vector3f hands = new Vector3f(left).lerp(right, .5f), u = new Vector3f(1, 0, 0), v = new Vector3f(0, 1, 0);
            VertexConsumer line = BossMesh.light(b, com.waylays.arcanes.client.render.umbra.VoidBody.WHITE);
            for (int i = 0; i < 3; i++) {
                float q = Math.max(0, pushed - i * 1.1f);
                if (q > 0) {
                    float r = (.12f + q * .15f) * big, z = -.15f - q * (.34f - .06f * i);
                    BossMesh.annulus(line, ps.last(), new Vector3f(hands).add(0, 0, z), u, v, r, r + .11f * big * (1 - t), 40, 1, 0, 0, BossMesh.glow(PALE, .9f * fade), none, full, true);
                }
            }
            BossMesh.plate(glow, ps.last(), new Vector3f(hands).add(0, 0, -.2f - pushed * .3f), across, up, (1.1f + pushed * .16f) * big, BossMesh.glow(BLUE, fade), full);
            BossMesh.plate(glow, ps.last(), new Vector3f(hands).add(0, 0, -.1f), across, up, .9f * big * (1 - t), BossMesh.glow(0xFFFFFF, fade), full);
            for (int i = 0; i < 18; i++) {
                float a = i * 2.4f, h = BossMesh.hash(i * 11), out2 = pushed * (.05f + .10f * h) * big;
                Vector3f p = new Vector3f(Mth.cos(a) * out2, Mth.sin(a) * out2, -.1f - pushed * (.12f + .34f * BossMesh.hash(i * 5))).add(hands);
                BossMesh.plate(glow, ps.last(), p, across, up, .10f * (1 - t) + .02f, BossMesh.glow(i % 3 == 0 ? 0xFFFFFF : BLUE, fade), full);
            }
        }
        b.flush(out);
    }
}
