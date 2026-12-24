package com.waylays.arcanes.client.render.umbra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.boss.BossMesh;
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
 * One who is hollow (Void Incarnate): their own shape, absolutely black and taller than it was, two points of white in it, a
 * great torn cloak from their shoulders ({@link Cloak}); hanging in the air with their legs under them, their head bowed a
 * little, leaning the way they fly, a hand held out when they raise it.
 */
final class Incarnate {
    /** How much bigger than they were. */
    static final float GRAND = 1.14f;

    private Incarnate() {}

    /** {@code e} so, the pose at their feet, {@code k} (0 to 1) of them gone over. */
    static void draw(LivingEntity e, HollowScene scene, float pt, PoseStack ps, MultiBufferSource buffer, float k) {
        float age = scene.age(pt), body = Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot) * Mth.DEG_TO_RAD, size = e.getBbHeight() / 1.8f;
        // How they go, in the frame of their own body: on, to their left, up
        Vec3 go = e.getPosition(1).subtract(e.getPosition(0));
        float n = Mth.sin(body), c = Mth.cos(body);
        float on = Mth.clamp((float) (-go.x * n + go.z * c), -1, 1.4f), left = Mth.clamp((float) (go.x * c + go.z * n), -1, 1);
        boolean air = !e.onGround();
        float lean = air ? Mth.clamp(on * 1.1f, -.35f, .95f) : 0, roll = air ? Mth.clamp(left * .7f, -.4f, .4f) : 0;
        float raised = scene.state() == 0 ? hand(scene.sinceFlash(pt)) : 0, bob = air ? .05f * Mth.sin(age * .09f) : 0;
        // Leaning about their middle; the world's own axes, as the body is turned after this
        Vector3f across = new Vector3f(c, 0, n), ahead = new Vector3f(-n, 0, c);
        Matrix4f morph = new Matrix4f().translate(0, bob + .95f * size, 0).rotate(lean, across).rotate(-roll, ahead).translate(0, -.95f * size, 0);
        float beat = (e.tickCount + pt + e.getId() * 37) % 110, blink = Mth.clamp(Math.abs(beat - 60) / 2, 0, 1);
        float grand = Mth.lerp(k, 1, GRAND);
        VoidBodies.draw(e, pt, ps, buffer, Dark.left(Dark.look(.10f, 0, 0, 1), k), k * blink, new Matrix4f(morph).scale(grand), true, m -> pose(m, e, k, air ? k : 0, raised, age));
        if (!(scene.cache instanceof Cloak)) {
            scene.cache = new Cloak(e.getId() * 3);
        }
        Cloak cloak = (Cloak) scene.cache;
        Vec3 at = e.getPosition(pt);
        cloak.advance(e.level().getGameTime(), at.x, at.y, at.z, body, morph, size * grand, raised, (float) Math.max(0, UmbraSceneRenderer.drop(e)), 1 + .8f * (float) Math.min(1.5, go.length()));
        cloak.draw(ps, buffer, pt, BossMesh.ramp(k, .15f, 1), Dark.look(.14f, 0, 0, 1));
    }

    /** How far the hand is out {@code since} it was raised: up at once, held, let down. */
    static float hand(float since) {
        return since < 0 ? 0 : BossMesh.ramp(since, 0, 3) * (1 - BossMesh.ramp(since, HollowScene.GESTURE, HollowScene.GESTURE + 8));
    }

    /** Legs hanging, one before the other; arms out from the sides; the hand held out where they look. */
    static void pose(EntityModel<?> model, LivingEntity e, float k, float air, float raised, float age) {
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
