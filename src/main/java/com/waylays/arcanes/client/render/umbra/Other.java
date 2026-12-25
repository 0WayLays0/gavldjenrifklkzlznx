package com.waylays.arcanes.client.render.umbra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.BoneRender;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.entity.umbra.HollowScene;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The Other: its caster's own shape in black, taller, cloaked, hanging behind them and looking over their head. It strides
 * past them to strike whom they struck; it stands before them, a hand held out, to lift whom they look at: from that hand, a
 * thin black arm goes to each throat.
 */
final class Other {
    private Other() {}

    /** How far its hand is out (0 to 1). */
    private static float gripping(HollowScene s, float pt) {
        float since = s.sinceFlash(pt);
        return s.state() == 2 ? BossMesh.ramp(since, 0, 7) : s.state() == 0 && s.age(pt) > HollowScene.COMING + since ? 1 - BossMesh.ramp(since, 3, 14) : 0;
    }

    /** How far on its way to whom it strikes it is (0, 1 on them, 0 again). */
    private static float striding(HollowScene s, float pt) {
        float since = s.sinceRay(pt), most = HollowScene.LUNGE + 5;
        return s.struckWith() < 0 || since < 0 || since > most ? 0 : BossMesh.ramp(since, 0, 2.5f) * (1 - BossMesh.ramp(since, 5, most));
    }

    /** Where its feet are. */
    private static Vec3 place(HollowScene s, LivingEntity caster, float pt) {
        float yaw = Mth.rotLerp(pt, caster.yBodyRotO, caster.yBodyRot) * Mth.DEG_TO_RAD, size = caster.getBbHeight() / 1.8f, age = s.age(pt);
        Vec3 here = caster.getPosition(pt), on = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw)), left = new Vec3(on.z, 0, -on.x);
        Vec3 behind = here.subtract(on.scale(.95 * size)).add(left.scale(.12 * Mth.sin(age * .031f))).add(0, (.30 + .07 * Mth.sin(age * .06f)) * size, 0);
        Vec3 before = here.add(on.scale(.9 * size)).add(left.scale(1.15 * size)).add(0, (.35 + .05 * Mth.sin(age * .07f)) * size, 0);
        Vec3 at = behind.lerp(before, gripping(s, pt));
        float k = striding(s, pt);
        if (k > .001f && s.level().getEntity(s.struckWith()) instanceof LivingEntity f) {
            Vec3 to = f.getPosition(pt), way = to.subtract(here).multiply(1, 0, 1);
            way = way.lengthSqr() < .01 ? on : way.normalize();
            at = at.lerp(to.subtract(way.scale(.9 * size + f.getBbWidth() * .5)).add(way.z * .5, .1, -way.x * .5), k);
        }
        return at;
    }

    static void draw(HollowScene s, LivingEntity caster, float pt, PoseStack ps, MultiBufferSource b, WaterMesh.View view, Vec3 origin) {
        float age = s.age(pt), k = s.turned(pt), size = caster.getBbHeight() / 1.8f * HollowScene.TALLER, body = Mth.rotLerp(pt, caster.yBodyRotO, caster.yBodyRot) * Mth.DEG_TO_RAD;
        float grip = gripping(s, pt), stride = striding(s, pt), since = s.sinceRay(pt);
        boolean own = UmbraSceneRenderer.own(caster);
        Vec3 at = place(s, caster, pt), off = at.subtract(origin);
        Vector3f across = new Vector3f(Mth.cos(body), 0, Mth.sin(body));
        // It bends over them; upright when it holds out its hand
        Matrix4f morph = new Matrix4f().translate(0, .95f * size, 0).rotate(.16f * (1 - grip) + .25f * stride, across).translate(0, -.95f * size, 0);
        ps.pushPose();
        ps.translate(off.x, off.y, off.z);
        // Behind one's own eyes there is nothing to see: only when it has come before them
        if (!own || grip > .02f || stride > .02f) {
            float there = own ? k * Math.max(grip, stride) : k, beat = (caster.tickCount + pt + caster.getId() * 53) % 130, blink = Mth.clamp(Math.abs(beat - 90) / 2, 0, 1);
            VoidBodies.draw(caster, pt, ps, b, Dark.left(Dark.look(.10f, 0, 0, 1), there), there * blink, new Matrix4f(morph).scale(HollowScene.TALLER), true, m -> pose(m, caster, k, grip, stride, since, age));
            if (!(s.cache instanceof Cloak)) {
                s.cache = new Cloak(caster.getId() * 5 + 1);
            }
            Cloak cloak = (Cloak) s.cache;
            cloak.advance(caster.level().getGameTime(), at.x, at.y, at.z, body, morph, size, Math.max(grip, stride), (float) Math.min(4, UmbraSceneRenderer.drop(caster) + .3), 1.25f);
            cloak.draw(ps, b, pt, BossMesh.ramp(there, .15f, 1), Dark.look(.14f, 0, 0, 1));
            HollowArt.ink(ps, b, new WaterMesh.View(view.camera(), new Vector3f(view.eye()).sub(off.toVector3f())), size, age, there, s.getId() * 7);
            HollowArt.flecks(ps, b, 46, 1.2f * size, -.4f, 3 * size, .11f, age, .012f, s.getId() * 7, there);
        }
        ps.popPose();
        if (grip > .02f && s.state() == 2) {
            hands(s, ps, b, off, body, size, grip, age, pt, origin);
        }
    }

    /** From the hand held out, an arm to each throat. */
    private static void hands(HollowScene s, PoseStack ps, MultiBufferSource b, Vec3 off, float body, float size, float grip, float age, float pt, Vec3 origin) {
        Vector3f on = new Vector3f(-Mth.sin(body), 0, Mth.cos(body)), left = new Vector3f(on.z, 0, -on.x);
        Vector3f palm = off.toVector3f().add(new Vector3f(on).mul(.78f * size)).add(new Vector3f(left).mul(-.30f * size)).add(0, 1.36f * size, 0);
        int look = Dark.look(.45f, 0, 0, 1);
        for (int id : s.struck()) {
            if (!(s.level().getEntity(id) instanceof LivingEntity f)) {
                continue;
            }
            Vector3f throat = f.getPosition(pt).add(0, f.getBbHeight() * .80, 0).subtract(origin).toVector3f(), way = new Vector3f(throat).sub(palm);
            float len = way.length(), r = f.getBbWidth() * .34f + .06f;
            way.div(Math.max(.01f, len));
            Vector3f side = BossMesh.across(way), up = new Vector3f(way).cross(side);
            Vector3f[] pts = new Vector3f[23];
            float[] thick = new float[23];
            for (int i = 0; i < 23; i++) {
                float t = i / 22f, live = Mth.sin(t * Mth.PI) * Math.min(.8f, len * .07f);
                pts[i] = new Vector3f(palm).lerp(throat, t * grip).add(new Vector3f(side).mul(live * Mth.sin(t * 6 + age * .09f + id))).add(new Vector3f(up).mul(live * (.6f + .5f * Mth.cos(t * 5 - age * .07f + id))));
                thick[i] = .035f + .030f * Mth.abs(t * 2 - 1);
            }
            BoneRender.sweep(Dark.plain(b), ps.last(), pts, thick, 6, HollowArt.FULL, look);
            if (grip > .95f) {
                // Five long fingers round it
                for (int i = 0; i < 5; i++) {
                    float a = (i - 2) * .55f;
                    Vector3f[] finger = new Vector3f[9];
                    float[] w = new float[9];
                    for (int j = 0; j < 9; j++) {
                        float q = j / 8f, turn = Mth.HALF_PI + (i % 2 == 0 ? 1 : -1) * q * 2.7f;
                        finger[j] = new Vector3f(side).mul(Mth.cos(turn) * r).add(new Vector3f(way).mul(-Mth.sin(turn) * r)).add(new Vector3f(up).mul(a * r * .8f * (1 - .5f * q))).add(throat);
                        w[j] = .034f * (1 - q) + .006f;
                    }
                    BoneRender.sweep(Dark.plain(b), ps.last(), finger, w, 5, HollowArt.FULL, look);
                }
            }
        }
    }

    private static void pose(EntityModel<?> model, LivingEntity e, float k, float grip, float stride, float since, float age) {
        hang(model, k, k, grip, age);
        if (stride > .01f && model instanceof HumanoidModel<?> m) {
            // Its arm up, then down through them
            float down = BossMesh.ramp(since, 1.5f, 5);
            m.rightArm.xRot = Mth.lerp(stride, m.rightArm.xRot, Mth.lerp(down, -2.75f, -.35f));
            m.rightArm.zRot = Mth.lerp(stride, m.rightArm.zRot, .1f);
            if (model instanceof PlayerModel<?> p) {
                p.rightSleeve.copyFrom(p.rightArm);
            }
        }
    }

    /** Legs hanging, one before the other; arms out from the sides; the hand held out where they look. */
    private static void hang(EntityModel<?> model, float k, float air, float raised, float age) {
        if (!(model instanceof HumanoidModel<?> m)) {
            return;
        }
        float sway = Mth.sin(age * .07f) * .05f;
        // From under their brow
        m.head.xRot += .10f * k;
        m.hat.copyFrom(m.head);
        m.rightLeg.xRot = Mth.lerp(air, m.rightLeg.xRot, .10f + sway);
        m.leftLeg.xRot = Mth.lerp(air, m.leftLeg.xRot, .42f - sway);
        m.rightLeg.zRot = Mth.lerp(air, m.rightLeg.zRot, .04f);
        m.leftLeg.zRot = Mth.lerp(air, m.leftLeg.zRot, -.04f);
        m.leftArm.xRot = Mth.lerp(air, m.leftArm.xRot, .14f + sway);
        m.leftArm.zRot = Mth.lerp(air, m.leftArm.zRot, -.30f);
        m.rightArm.xRot = Mth.lerp(raised, Mth.lerp(air, m.rightArm.xRot, .10f - sway), -Mth.HALF_PI + m.head.xRot);
        m.rightArm.yRot = Mth.lerp(raised, m.rightArm.yRot, m.head.yRot - .06f);
        m.rightArm.zRot = Mth.lerp(raised, Mth.lerp(air, m.rightArm.zRot, .30f), 0);
        if (model instanceof PlayerModel<?> p) {
            p.rightSleeve.copyFrom(p.rightArm);
            p.leftSleeve.copyFrom(p.leftArm);
            p.rightPants.copyFrom(p.rightLeg);
            p.leftPants.copyFrom(p.leftLeg);
        }
    }
}
