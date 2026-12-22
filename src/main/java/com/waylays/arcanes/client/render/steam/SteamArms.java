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
                reach = 1.9f * (1 - BossMesh.ramp(since, 0, 9)) * Math.min(1, since);
                // Spent, then filling again
                glow = since < 4 ? 1 : .15f + .45f * BossMesh.ramp(since, 6, form.cooldown());
            }
            case BLADE -> glow = .25f + .75f * (1 - BossMesh.ramp(since, 1, 10));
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

    /** How far the arm is raised to point where they look (0 to 1), rather than hanging as an arm does. */
    static float raised(LivingEntity e, SteamScene s, float pt) {
        ArmForm form = form(e, s);
        if (form == ArmForm.HAND || s.ending()) {
            return 0;
        }
        float since = s.sinceAct(pt), change = s.sinceChange(pt);
        float shown = change < 4 ? change / 4 : 1 - BossMesh.ramp(change, 16, 24);
        float used = s.target() != null ? 1 : since < 2 ? since / 2 : 1 - BossMesh.ramp(since, 14, 22);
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

    /** The armour drawn over the one being drawn: no sleeve where the prosthesis is. */
    public static void noSleeve(HumanoidModel<?> armour) {
        if (gone != null) {
            (gone == HumanoidArm.RIGHT ? armour.rightArm : armour.leftArm).visible = false;
        }
    }
}
