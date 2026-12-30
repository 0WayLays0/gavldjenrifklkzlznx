package com.waylays.arcanes.client.render.steam;

import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.entity.steam.ArmForm;
import com.waylays.arcanes.entity.steam.SteamForms;
import com.waylays.arcanes.entity.steam.SteamScene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** The arcane prosthesis on whoever has it: how it stands at this moment, where its hand is, their own arm out of its way. */
public final class SteamArms {
    /** The arm the one being drawn right now has none of their own at (render thread). */
    @Nullable
    private static HumanoidArm gone;

    private SteamArms() {}

    public static boolean firstPerson(LivingEntity e) {
        Minecraft mc = Minecraft.getInstance();
        return mc.getCameraEntity() == e && mc.options.getCameraType().isFirstPerson();
    }

    /** What its hand is: whatever it was turned into, but a hand again as long as it holds something. */
    static ArmForm form(LivingEntity e, SteamScene s) {
        return e.getMainHandItem().isEmpty() ? s.form() : ArmForm.HAND;
    }

    /** How far out the claw is (0: in its place, 1: where it was sent). */
    static float clawOut(LivingEntity e, SteamScene s, float pt) {
        if (form(e, s) != ArmForm.PINCER || s.ending()) {
            return 0;
        }
        float since = s.sinceAct(pt), out = Mth.clamp(since / 3, 0, 1);
        return s.target() != null ? out : since < 3 ? out : 1 - BossMesh.ramp(since, 4, 10);
    }

    static SteamArm.Stance stance(LivingEntity e, SteamScene s, float bend, float pt) {
        boolean empty = e.getMainHandItem().isEmpty();
        ArmForm form = form(e, s), from = empty ? s.formBefore() : form;
        float turn = Mth.clamp(s.sinceChange(pt) / SteamScene.ARM_TURNING, 0, 1), since = s.sinceAct(pt), age = s.age(pt);
        float made = s.ending() ? 1 - Mth.clamp(s.sinceEnding(pt) / SteamScene.ARM_FOLDING, 0, 1) : Mth.clamp(age / SteamScene.ARM_MAKING, 0, 1);
        if (turn >= 1) {
            from = form;
        }
        float reach = 0, closed = 0, glow = .15f;
        switch (form) {
            case HAND -> closed = empty ? Math.min(1, e.getAttackAnim(pt) * 6) : .85f;
            case CANNON -> {
                float charge = s.sinceCharge(pt), fired = s.sinceFired(pt);
                reach = 1.9f * Math.max(SteamPose.drawn(charge), charge >= 0 ? 0 : Math.min(1, fired) * (1 - BossMesh.ramp(fired, 4, 22)));
                // Filling as it is armed; spent, then warm again little by little
                glow = charge >= 0 ? .35f + .65f * BossMesh.ramp(charge, 13, SteamScene.CANNON_CHARGE) : Math.max(1 - BossMesh.ramp(fired, 3, 26), .05f + .45f * BossMesh.ramp(fired, 60, form.cooldown()));
            }
            // How whole its lantern is, how bright its flame
            case LAMP -> {
                closed = whole(s, pt);
                glow = closed * (.85f + .10f * Mth.sin(age * .23f) + .05f * Mth.sin(age * .71f));
            }
            case PINCER -> {
                reach = clawOut(e, s, pt) > .03f ? -1 : 0;
                closed = since > 9 && since < 14 ? 1 - BossMesh.ramp(since, 9, 14) : 0;
            }
            case SPRING -> {
                float out = since < 2 ? since / 2 : since < 14 ? (1 - BossMesh.ramp(since, 3, 11)) + .10f * Mth.sin(since * 1.6f) * (1 - since / 14) : 0;
                reach = Math.max(-1.2f, 24 * out);
                glow = .15f + .7f * (1 - BossMesh.ramp(since, 2, 12));
            }
        }
        return new SteamArm.Stance(form, from, turn, made, bend, closed, reach, glow, age);
    }

    /** How whole the lamp's lantern is (0 to 1): broken with a blow, and put together again a little before it can be used. */
    static float whole(SteamScene s, float pt) {
        float broken = s.sinceBroken(pt);
        return broken < 0 ? 1 : BossMesh.ramp(broken, ArmForm.LAMP.cooldown() - 24, ArmForm.LAMP.cooldown() - 4);
    }

    /** How far the elbow is bent, {@code loose} being how far it is when nothing is asked of it. */
    static float bend(LivingEntity e, SteamScene s, float loose, float pt) {
        return s.ending() ? loose : switch (form(e, s)) {
            case CANNON -> SteamPose.cannonBend(s.sinceCharge(pt), s.sinceFired(pt), loose);
            case LAMP -> SteamPose.lampBend(s.sinceAct(pt), s.sinceBroken(pt), BossMesh.ramp(s.sinceChange(pt), 1, 8));
            default -> loose;
        };
    }

    /** How far the arm is raised to point where they look (0 to 1), rather than hanging as an arm does. */
    static float raised(LivingEntity e, SteamScene s, float pt) {
        ArmForm form = form(e, s);
        if (form == ArmForm.HAND || form == ArmForm.LAMP || s.ending()) {
            return 0;
        }
        if (form == ArmForm.CANNON && SteamPose.braced(s.sinceCharge(pt), s.sinceFired(pt)) > 0) {
            // The whole body is in it: see SteamPose
            return 0;
        }
        float since = s.sinceAct(pt), change = s.sinceChange(pt);
        float shown = change < 4 ? change / 4 : 1 - BossMesh.ramp(change, 16, 24);
        float used = form == ArmForm.CANNON ? 0 : s.target() != null ? 1 : since < 2 ? since / 2 : 1 - BossMesh.ramp(since, 14, 22);
        return Mth.clamp(Math.max(shown, used), 0, 1);
    }

    /** Where the end of the arm is when it points where they look, in the world. */
    public static Vec3 hand(LivingEntity e, float pt) {
        Vec3 look = e.getViewVector(pt);
        float yaw = e.getViewYRot(pt) * Mth.DEG_TO_RAD, side = e.getMainArm() == HumanoidArm.RIGHT ? 1 : -1, s = e.getBbHeight() / 1.8f;
        Vec3 right = new Vec3(-Mth.cos(yaw), 0, -Mth.sin(yaw)).scale(side);
        return firstPerson(e) ? e.getEyePosition(pt).add(look.scale(.95)).add(right.scale(.33)).add(0, -.27, 0)
                : e.getEyePosition(pt).add(look.scale(1.15 * s)).add(right.scale(.36 * s)).add(0, -.32 * s, 0);
    }

    static Vec3 middle(Entity e, float pt) {
        return e.getPosition(pt).add(0, e.getBbHeight() * .5, 0);
    }

    // ---------------------------------------------------------------- their own arm

    /** Before one is drawn: their own arm, if a prosthesis is in its place, is not. True if it was put away. */
    static boolean hide(LivingEntity e, HumanoidModel<?> model) {
        gone = null;
        if (SteamForms.arm(e) == null) {
            return false;
        }
        gone = e.getMainArm();
        show(model, gone, false);
        return true;
    }

    /** After: the model, shared by all who look like them, is whole again. */
    static void restore(HumanoidModel<?> model) {
        if (gone != null) {
            show(model, gone, true);
            gone = null;
        }
    }

    private static void show(HumanoidModel<?> model, HumanoidArm arm, boolean shown) {
        ModelPart part = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        part.visible = shown;
        if (model instanceof PlayerModel<?> player) {
            (arm == HumanoidArm.RIGHT ? player.rightSleeve : player.leftSleeve).visible = shown;
        }
    }

    /** As much for whoever draws {@code e} (Epic Fight): the game shows it all again before each time. */
    public static void covered(HumanoidModel<?> model, LivingEntity e) {
        if (SteamForms.arm(e) != null) {
            show(model, e.getMainArm(), false);
        }
    }

    // ---------------------------------------------------------------- on a body another mod draws

    /** Whether {@code e} has the prosthesis. */
    public static boolean worn(LivingEntity e) {
        return SteamForms.arm(e) != null;
    }

    /** The prosthesis hung from the shoulder the pose is at (Y down it, its front -Z), its elbow bent {@code bend}. */
    public static void draw(com.mojang.blaze3d.vertex.PoseStack ps, net.minecraft.client.renderer.MultiBufferSource b, LivingEntity e, float bend, float pt, int light) {
        SteamScene s = SteamForms.arm(e);
        if (s != null) {
            SteamArm.draw(ps, b, stance(e, s, bend, pt), light);
        }
    }

    /**
     * How the prosthesis has this arm held ({how much, x, y, z as a part of the model is turned, how far the elbow is bent}), or null: at what they look at as it
     * is used, both hands on the cannon, the lamp held up. {@code model} is in its pose; {@code yaw}, {@code pitch}: where they look, from their body (degrees).
     */
    @Nullable
    public static float[] aimed(LivingEntity e, HumanoidModel<?> model, boolean right, float yaw, float pitch, float pt) {
        SteamScene s = SteamForms.arm(e);
        if (s == null || s.ending()) {
            return null;
        }
        ArmForm form = form(e, s);
        boolean own = right == (e.getMainArm() == HumanoidArm.RIGHT);
        ModelPart arm = right ? model.rightArm : model.leftArm;
        if (form == ArmForm.CANNON) {
            float w = SteamPose.braced(s.sinceCharge(pt), s.sinceFired(pt));
            if (w > 0) {
                return new float[] {w, arm.xRot, arm.yRot, arm.zRot, own ? SteamPose.cannonBend(s.sinceCharge(pt), s.sinceFired(pt), .1f) : .35f};
            }
        }
        if (!own) {
            return null;
        }
        if (form == ArmForm.LAMP) {
            return new float[] {BossMesh.ramp(s.sinceChange(pt), 1, 8), arm.xRot, arm.yRot, arm.zRot, bend(e, s, .38f, pt)};
        }
        float up = raised(e, s, pt);
        return new float[] {up * up * (3 - 2 * up), -Mth.HALF_PI + pitch * Mth.DEG_TO_RAD, yaw * Mth.DEG_TO_RAD, 0, .08f};
    }

    /** The armour drawn over the one being drawn: no sleeve where the prosthesis is. */
    public static void noSleeve(HumanoidModel<?> armour) {
        if (gone != null) {
            (gone == HumanoidArm.RIGHT ? armour.rightArm : armour.leftArm).visible = false;
        }
    }
}
