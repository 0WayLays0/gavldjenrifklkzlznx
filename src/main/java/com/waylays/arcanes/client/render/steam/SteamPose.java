package com.waylays.arcanes.client.render.steam;

import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.entity.steam.ArmForm;
import com.waylays.arcanes.entity.steam.SteamForms;
import com.waylays.arcanes.entity.steam.SteamScene;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;

/**
 * How whoever has the arcane prosthesis stands with it. The cannon: brought across the chest, its breech drawn back in three
 * notches with the other hand, then levelled, braced on spread legs with that hand under it, till it fires and throws them
 * back. The lamp: held up like the street lamp it is, and brought down like a hammer. And how whoever has the harness hangs
 * from its arms, and reads what they hold open.
 */
public final class SteamPose {
    /** While the cannon is armed: when it has been drawn back, when it is levelled. */
    private static final float DRAWN = 11.5f, LEVEL = 17;
    /** Ticks the stance is kept after the shot, and by when it is left. */
    private static final float KEPT = 13, LEFT = 25;

    private SteamPose() {}

    private static float ramp(float x, float a, float b) {
        return BossMesh.ramp(x, a, b);
    }

    /** After the model has set its usual pose. */
    public static void apply(HumanoidModel<?> model, LivingEntity e, float walk, float ageInTicks, float headYaw, float headPitch) {
        float pt = Mth.clamp(ageInTicks - e.tickCount, 0, 1);
        LegClient.pose(model, e, pt);
        com.waylays.arcanes.rp.holo.client.BracerClient.pose(model, e, pt);
        SteamScene s = SteamForms.harness(e);
        if (s != null) {
            carried(model, s.lifted(pt), s.reading(pt), e.getMainArm() == HumanoidArm.RIGHT, ageInTicks, headPitch * Mth.DEG_TO_RAD);
        }
        s = SteamForms.arm(e);
        if (s == null || s.ending()) {
            return;
        }
        ArmForm form = SteamArms.form(e, s);
        if (form == ArmForm.CANNON) {
            cannon(model, e.getMainArm() == HumanoidArm.RIGHT, s.sinceCharge(pt), s.sinceFired(pt), Mth.clamp(walk * 2, 0, 1), ageInTicks, headYaw * Mth.DEG_TO_RAD, headPitch * Mth.DEG_TO_RAD);
        } else if (form == ArmForm.LAMP) {
            lamp(model, e.getMainArm() == HumanoidArm.RIGHT, s.sinceAct(pt), s.sinceBroken(pt), ramp(s.sinceChange(pt), 1, 8), ageInTicks, headPitch * Mth.DEG_TO_RAD);
        }
    }

    // ---------------------------------------------------------------- the cannon

    /** How far they are in the cannon's stance (0 to 1), armed for {@code charge} ticks (less than 0: not) or {@code fired} ticks after the shot. */
    static float braced(float charge, float fired) {
        return charge >= 0 ? ramp(charge, 0, 4) : fired < LEFT ? 1 - ramp(fired, KEPT, LEFT) : 0;
    }

    /** How far its breech is drawn back (0 to 1), in three notches. */
    static float drawn(float charge) {
        return charge < 0 ? 0 : (ramp(charge, 3, 4.6f) + ramp(charge, 6, 7.6f) + ramp(charge, 9, 10.6f)) / 3 * (1 - ramp(charge, 13, 14.5f));
    }

    /** How far it is levelled at what they look at, from across the chest. */
    static float levelled(float charge) {
        return charge < 0 ? 1 : ramp(charge, DRAWN, LEVEL);
    }

    /** How hard the shot still throws them back. */
    static float kick(float charge, float fired) {
        return charge >= 0 || fired >= LEFT ? 0 : Math.min(1, .35f + fired) * (1 - ramp(fired, 1.5f, 13));
    }

    /** How far the elbow is bent then. */
    static float cannonBend(float charge, float fired, float loose) {
        float w = braced(charge, fired), arming = Mth.lerp(levelled(charge), .95f, .06f) + .24f * kick(charge, fired);
        return Mth.lerp(w, loose, arming);
    }

    static void cannon(HumanoidModel<?> m, boolean right, float charge, float fired, float walk, float age, float yaw, float pitch) {
        float w = braced(charge, fired);
        if (w <= 0) {
            return;
        }
        float s = right ? 1 : -1, level = levelled(charge), kick = kick(charge, fired), pull = drawn(charge), still = 1 - walk;
        // It shakes harder and harder as it fills
        float shake = charge < 0 ? 0 : .022f * ramp(charge, 14, SteamScene.CANNON_CHARGE) * Mth.sin(age * 5.3f);
        ModelPart arm = right ? m.rightArm : m.leftArm, other = right ? m.leftArm : m.rightArm, fore = right ? m.leftLeg : m.rightLeg, back = right ? m.rightLeg : m.leftLeg;
        // The hips and the chest turned side on, sunk on spread legs, thrown back by the shot
        float twist = s * (Mth.lerp(level, .22f, .34f) - .30f * kick) * w, sink = 1.1f * still * w, lean = (Mth.lerp(level, .06f, .16f) - .34f * kick) * w;
        m.body.yRot += twist;
        m.body.xRot += lean;
        for (ModelPart p : new ModelPart[]{m.head, m.body, arm, other}) {
            p.y += sink;
        }
        turnShoulders(m, twist);
        float hips = Mth.sin(lean) * 11;
        fore.z += hips;
        back.z += hips;
        fore.y += sink * .6f;
        back.y += sink * .6f;
        fore.xRot = Mth.lerp(w * still, fore.xRot, -.46f + .10f * kick);
        fore.yRot = Mth.lerp(w * still, fore.yRot, 0);
        back.xRot = Mth.lerp(w * still, back.xRot, .50f + .12f * kick);
        back.yRot = Mth.lerp(w * still, back.yRot, s * .55f);
        // The cannon across the chest, then at what they look at, then thrown up by the shot
        float x = Mth.lerp(level, -.78f - .10f * pull, -Mth.HALF_PI + pitch) + shake - .36f * kick, y = Mth.lerp(level, -s * .78f, yaw);
        set(arm, w, x, y, 0);
        // The other hand on its breech, drawing it back; then under its barrel
        float ox = Mth.lerp(level, Mth.lerp(pull, -1.28f, -.92f), -1.42f + pitch) + shake - .3f * kick, oy = s * Mth.lerp(level, Mth.lerp(pull, .92f, .38f), .82f) + yaw * level;
        set(other, w, ox, oy, 0);
        m.hat.copyFrom(m.head);
    }

    // ---------------------------------------------------------------- the lamp

    /** From held up (0) through drawn back over the shoulder to brought down (1) and up again. */
    private static float lifted(float act) {
        return act < 0 || act > 14 ? 0 : ramp(act, 0, 1.3f) * (1 - ramp(act, 1.3f, 3));
    }

    static float down(float act) {
        return act < 0 || act > 14 ? 0 : ramp(act, 1.3f, 3) * (1 - ramp(act, 6, 14));
    }

    /** How far the elbow is bent under the lamp. */
    static float lampBend(float act, float broken, float in) {
        float held = Mth.lerp(out(broken), 2.25f, 1.55f);
        return Mth.lerp(in, .38f, Mth.lerp(down(act), Mth.lerp(lifted(act), held, 1.1f), .10f));
    }

    /** How far they have let it sink, once it is broken and till it mends. */
    private static float out(float broken) {
        return ramp(broken, 10, 24) * (1 - ramp(broken, ArmForm.LAMP.cooldown() - 26, ArmForm.LAMP.cooldown() - 6));
    }

    static void lamp(HumanoidModel<?> m, boolean right, float act, float broken, float in, float age, float pitch) {
        float s = right ? 1 : -1, up = lifted(act), down = down(act);
        ModelPart arm = right ? m.rightArm : m.leftArm;
        float held = Mth.lerp(out(broken), -.62f, -.35f) + .025f * Mth.sin(age * .07f) + arm.xRot * .12f;
        set(arm, in, Mth.lerp(down, Mth.lerp(up, held, -2.25f), -1.22f + pitch * .8f), -s * .25f * down, s * (.16f * (1 - down) + .10f * up));
        float twist = s * (.30f * up - .42f * down) * in;
        m.body.yRot += twist;
        turnShoulders(m, twist);
    }

    // ---------------------------------------------------------------- the harness

    /** Carried by the harness ({@code up}), their legs hang; its tome before them ({@code read}), one hand follows the lines, the other is behind their back. */
    static void carried(HumanoidModel<?> m, float up, float read, boolean right, float age, float pitch) {
        if (up > 0) {
            float sway = Mth.sin(age * .06f);
            set(m.rightLeg, up, .10f + .07f * sway, .03f, .07f);
            set(m.leftLeg, up, .34f - .06f * sway, -.03f, -.06f);
            float w = up * .6f;
            set(m.rightArm, w, .16f + .05f * sway, 0, .30f);
            set(m.leftArm, w, .16f - .05f * sway, 0, -.30f);
        }
        if (read > 0) {
            float s = right ? 1 : -1;
            // Along a line, then back to the next
            float line = age * .03f % 1, over = line < .85f ? line / .85f : 1 - (line - .85f) / .15f;
            set(right ? m.rightArm : m.leftArm, read, -1.22f + pitch * .7f + .03f * Mth.sin(age * .11f), s * Mth.lerp(over, .02f, -.42f) * -1 - s * .35f, 0);
            set(right ? m.leftArm : m.rightArm, read, .55f, -s * .2f, s * .62f);
        }
    }

    // ---------------------------------------------------------------- the limbs

    private static void set(ModelPart p, float w, float x, float y, float z) {
        p.xRot = Mth.lerp(w, p.xRot, x);
        p.yRot = Mth.lerp(w, p.yRot, y);
        p.zRot = Mth.lerp(w, p.zRot, z);
    }

    /** The shoulders go with the chest as it turns. */
    private static void turnShoulders(HumanoidModel<?> m, float twist) {
        float c = Mth.cos(twist), n = Mth.sin(twist);
        for (ModelPart p : new ModelPart[]{m.rightArm, m.leftArm}) {
            float x = p.x, z = p.z;
            p.x = x * c + z * n;
            p.z = z * c - x * n;
        }
    }
}
