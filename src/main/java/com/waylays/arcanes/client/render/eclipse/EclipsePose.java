package com.waylays.arcanes.client.render.eclipse;

import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.entity.eclipse.EclipseFlight;
import com.waylays.arcanes.entity.eclipse.EclipseScene;
import com.waylays.arcanes.entity.eclipse.EclipseTimes;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;

/** How whoever is given the Eclipse Frame stands as it comes to them, and how its elbows and knees bend. */
public final class EclipsePose {
    private EclipsePose() {}

    private static float ramp(float x, float a, float b) {
        float k = BossMesh.ramp(x, a, b);
        return k * k * (3 - 2 * k);
    }

    /** After the model has set its usual pose: arms held out for the pieces to come, the head thrown back, then all of it let go at once. */
    public static void apply(HumanoidModel<?> m, LivingEntity e, float ageInTicks) {
        EclipseScene s = EclipseScene.worn(e);
        if (s == null || s.ending()) {
            return;
        }
        float pt = Mth.clamp(ageInTicks - e.tickCount, 0, 1), fly = s.flying(pt), launch = s.sinceLaunch(pt);
        if (fly > 0 && launch >= EclipseFlight.GATHERS) {
            flying(m, fly, s.fast(pt), lean(e, s, pt), ageInTicks);
        }
        if (launch < 22) {
            launch(m, launch);
        }
        float pitch = e.getViewXRot(pt) * Mth.DEG_TO_RAD - lean(e, s, pt), yaw = Mth.clamp(Mth.wrapDegrees(e.getViewYRot(pt) - Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot)), -80, 80) * Mth.DEG_TO_RAD;
        for (int i = 0; i < 2; i++) {
            boolean right = i == 0;
            float up = s.raised(right, pt);
            if (up > 0 && e.getItemInHand((e.getMainArm() == HumanoidArm.RIGHT) == right ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND).isEmpty()) {
                // Held out at what they look at, thrown back by the shot
                set(right ? m.rightArm : m.leftArm, up * up * (3 - 2 * up), -Mth.HALF_PI + pitch - .35f * s.kick(right, pt), yaw + (right ? -.06f : .06f), 0);
            }
        }
        if (s.sun(pt) >= 0) {
            // The breast given to it, arms thrown back
            float open = ramp(s.sun(pt), 0, 9);
            set(m.rightArm, open, .55f, 0, .75f);
            set(m.leftArm, open, .55f, 0, -.75f);
        }
        float down = down(e, s, pt);
        if (down > 0) {
            landing(m, down);
        }
        float age = s.age(pt), w = ramp(age, 0, 7) * (1 - ramp(age, EclipseTimes.WHOLE + 8, EclipseTimes.WHOLE + 18));
        if (w <= 0) {
            return;
        }
        // Both arms out as theirs come, then down; flung back by the blow
        float out = .42f + .55f * ramp(age, 40, 48) * (1 - ramp(age, 60, 68)), ahead = -.12f - .55f * ramp(age, 42, 50) * (1 - ramp(age, 58, 68)), blow = ramp(age, EclipseTimes.WHOLE - 1, EclipseTimes.WHOLE + 2);
        float strain = .02f * Mth.sin(age * 1.9f) * (1 - blow);
        set(m.rightArm, w, ahead + .75f * blow + strain, .12f, out + .25f * blow);
        set(m.leftArm, w, ahead + .75f * blow - strain, -.12f, -out - .25f * blow);
        set(m.rightLeg, w * .8f, .02f, .10f, .13f);
        set(m.leftLeg, w * .8f, -.02f, -.10f, -.13f);
        // Eyes shut to the sky, then down as the mask comes, then up
        float head = -.35f * ramp(age, 6, 20) * (1 - ramp(age, 60, 70)) + .42f * ramp(age, 64, 73) * (1 - ramp(age, EclipseTimes.EYES, EclipseTimes.WHOLE)) - .2f * blow;
        m.head.xRot = Mth.lerp(w, m.head.xRot, head);
        m.head.yRot = Mth.lerp(w, m.head.yRot, 0);
        m.hat.copyFrom(m.head);
    }

    /** How far the whole body lies forward, along where it looks (radians): not at all when it hangs still. */
    static float lean(LivingEntity e, EclipseScene s, float pt) {
        float q = Mth.clamp(s.fast(pt) * 1.35f, 0, 1);
        return s.flying(pt) * q * q * (3 - 2 * q) * (Mth.HALF_PI + Mth.clamp(e.getViewXRot(pt), -70, 70) * Mth.DEG_TO_RAD) * .92f;
    }

    /** How deep they are in their landing (0 to 1): down at once, up again little by little. Only on the ground. */
    private static float down(LivingEntity e, EclipseScene s, float pt) {
        float t = s.sinceLanding(pt);
        return e.onGround() && t < 24 ? ramp(t, 0, 4) * (1 - ramp(t, 11, 23)) : 0;
    }

    /** How low they are before they go (0 to 1). */
    private static float low(float t) {
        return t > 20 ? 0 : ramp(t, 0, 3.5f) * (1 - ramp(t, EclipseFlight.GATHERS - .5f, EclipseFlight.GATHERS + 1.5f));
    }

    /** Knees bent, arms drawn back; then thrown up in one line, palms to the ground, till they hang there. */
    private static void launch(HumanoidModel<?> m, float t) {
        float low = low(t), up = ramp(t, EclipseFlight.GATHERS - .5f, EclipseFlight.GATHERS + 2) * (1 - ramp(t, 14, 22));
        for (ModelPart p : new ModelPart[]{m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg}) {
            p.y += 3.1f * low;
        }
        m.body.xRot += .42f * low;
        m.rightLeg.z += 4.2f * low;
        m.leftLeg.z += 4.2f * low;
        m.rightLeg.y -= .8f * low;
        m.leftLeg.y -= .8f * low;
        set(m.rightLeg, low, -.92f, .10f, .10f);
        set(m.leftLeg, low, -.92f, -.10f, -.10f);
        set(m.rightArm, low, .85f, 0, .38f);
        set(m.leftArm, low, .85f, 0, -.38f);
        set(m.rightLeg, up, .05f, 0, .02f);
        set(m.leftLeg, up, .05f, 0, -.02f);
        set(m.rightArm, up, .06f, 0, .20f);
        set(m.leftArm, up, .06f, 0, -.20f);
        m.head.xRot -= .45f * up;
        m.hat.copyFrom(m.head);
    }

    /** One knee to the ground, a fist beside it, the other arm thrown back. */
    private static void landing(HumanoidModel<?> m, float w) {
        for (ModelPart p : new ModelPart[]{m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg}) {
            p.y += 5.2f * w;
        }
        m.body.xRot += .55f * w;
        m.rightLeg.z += 5.6f * w;
        m.leftLeg.z += 5.6f * w;
        m.rightLeg.y -= 1.4f * w;
        m.leftLeg.y -= 1.4f * w;
        set(m.rightLeg, w, -1.45f, .10f, .06f);
        set(m.leftLeg, w, -.05f, -.08f, -.06f);
        set(m.rightArm, w, .95f, 0, .62f);
        set(m.leftArm, w, -.42f, 0, -.10f);
        m.head.xRot = Mth.lerp(w * .7f, m.head.xRot, .35f);
        m.hat.copyFrom(m.head);
    }

    /** Hanging in the air: arms out, palms to the ground, one leg a little behind; at speed: all of it drawn into one line. */
    private static void flying(HumanoidModel<?> m, float w, float fast, float lean, float age) {
        float q = Mth.clamp(fast * 1.5f, 0, 1), sway = .05f * Mth.sin(age * .09f);
        set(m.rightArm, w, Mth.lerp(q, .12f + sway, .16f), 0, Mth.lerp(q, .46f + sway, .15f));
        set(m.leftArm, w, Mth.lerp(q, .12f - sway, .16f), 0, -Mth.lerp(q, .46f + sway, .15f));
        set(m.rightLeg, w, Mth.lerp(q, .26f + sway, .06f), 0, .05f);
        set(m.leftLeg, w, Mth.lerp(q, -.06f - sway, .04f), 0, -.05f);
        // The eyes stay on where they go
        m.head.xRot -= lean * .92f;
        m.hat.copyFrom(m.head);
    }

    private static void set(ModelPart p, float w, float x, float y, float z) {
        p.xRot = Mth.lerp(w, p.xRot, x);
        p.yRot = Mth.lerp(w, p.yRot, y);
        p.zRot = Mth.lerp(w, p.zRot, z);
    }

    /** How far an elbow is bent: more as the arm swings forward; not at all if the hand holds something, that would be left behind. */
    static float elbow(LivingEntity e, ModelPart arm, boolean right) {
        EclipseScene s = EclipseScene.worn(e);
        if (s != null && s.raised(right, 1) > 0) {
            return .06f + .3f * s.kick(right, 1);
        }
        boolean main = (e.getMainArm() == HumanoidArm.RIGHT) == right;
        return e.getItemInHand(main ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND).isEmpty() ? Mth.clamp(.20f - .75f * arm.xRot, .08f, .95f) * (arm.xRot < -1.2f ? .3f : 1) : 0;
    }

    /** How far a knee is bent: as the leg comes forward again; right under them when they sit. */
    static float knee(LivingEntity e, ModelPart leg, float swing, float amount, boolean right) {
        if (e.isPassenger()) {
            return 1.25f;
        }
        float step = Mth.sin(swing * .6662f) * (right ? 1 : -1);
        EclipseScene s = EclipseScene.worn(e);
        if (s != null && low(s.sinceLaunch(1)) > 0) {
            return Mth.lerp(low(s.sinceLaunch(1)), .07f, 1.62f);
        }
        if (s != null && s.flying()) {
            return s.sinceLaunch(1) < 16 ? .04f : Mth.lerp(Mth.clamp(s.fast(1) * 1.5f, 0, 1), right ? .55f : .28f, .05f);
        }
        float down = s == null ? 0 : down(e, s, 1);
        if (down > 0) {
            return Mth.lerp(down, .07f, right ? 1.55f : 1.50f);
        }
        return .07f + Mth.clamp(amount, 0, 1) * (1.15f * Math.max(0, step) + .25f * Math.max(0, -leg.xRot)) + (e.isCrouching() ? .35f : 0);
    }
}
