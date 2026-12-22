package com.waylays.arcanes.client.render.steam;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.waylays.arcanes.client.render.SceneBuffers;
import com.waylays.arcanes.client.render.WaterViews;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.entity.steam.ArmForm;
import com.waylays.arcanes.entity.steam.SteamScene;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Draws the machines of Arcane Steampunk at work ({@link SteamScene}). The arm itself is drawn on its bearer: see {@link SteamArmLayer}. */
public class SteamSceneRenderer extends EntityRenderer<SteamScene> {
    public SteamSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(SteamScene e) {
        return Metal.GOLD.texture();
    }

    @Override
    public boolean shouldRender(SteamScene e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(SteamScene e, float entityYaw, float pt, PoseStack ps, MultiBufferSource out, int light) {
        SceneBuffers b = SceneBuffers.begin();
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, e, pt);
        float age = e.age(pt);
        Vec3 origin = e.getPosition(pt);
        LivingEntity caster = e.caster();
        switch (e.getKind()) {
            case ARM -> {
                if (caster != null) {
                    arm(e, caster, ps, b, view, origin, pt, light);
                }
            }
            case AEGIS -> {
                if (caster != null) {
                    aegis(e, caster, ps, b, origin, age, pt, light);
                }
            }
            case SAW -> Machines.saw(ps, b, view, e.aim().toVector3f(), (e.acts() - 1) * .5f, e.wound(), age, light);
            case CIRCUIT -> circuit(e, ps, b, view, origin, age, pt);
            case HARNESS -> {
                if (caster != null) {
                    harness(e, caster, ps, b, origin, age, pt, light);
                }
            }
            case COGWALK -> {
                for (SteamScene.Step s : e.steps) {
                    Vec3 at = s.at().subtract(origin);
                    ps.pushPose();
                    ps.translate(at.x, at.y, at.z);
                    Machines.step(ps, b, WaterViews.of(this.entityRenderDispatcher, e, pt, at, null), e.level().getGameTime() - s.born() + pt, s.turn(), light);
                    ps.popPose();
                }
            }
            case MACHINE -> {
                float[] since = new float[SteamScene.RAMS];
                for (int i = 0; i < since.length; i++) {
                    since[i] = e.sincePart(i, pt);
                }
                float run = e.sinceEnding(pt) < 0 ? 0 : Mth.clamp(e.sinceEnding(pt) / SteamScene.MACHINE_END, 0, 1);
                Machines.great(ps, b, view, Mth.clamp(age / SteamScene.MACHINE_RISING, 0, 1), since, run, age, LevelRenderer.getLightColor(e.level(), BlockPos.containing(origin).above()));
            }
        }
        b.flush(out);
        super.render(e, entityYaw, pt, ps, out, light);
    }

    /** What the prosthesis does, out of the hand: its laser, the cut of its blade, its claw run out, the blow of its spring. */
    private static void arm(SteamScene e, LivingEntity caster, PoseStack ps, SceneBuffers b, WaterMesh.View view, Vec3 origin, float pt, int light) {
        float since = e.sinceAct(pt);
        Vec3 hand = SteamArms.hand(caster, pt).subtract(origin);
        ArmForm form = SteamArms.form(caster, e);
        float out = SteamArms.clawOut(caster, e, pt);
        if (out > .03f) {
            Entity held = e.target();
            Vec3 end = (held != null ? SteamArms.middle(held, pt) : e.end()).subtract(origin);
            Vec3 from = hand.subtract(caster.getViewVector(pt).scale(.35));
            Machines.claw(ps, b, from.toVector3f(), from.lerp(end, out).toVector3f(), held != null ? .75f : since < 3 ? 0 : .9f, held != null ? 1.5f : 1.1f, .4f, light);
        }
        if (since < 0 || since > 12) {
            return;
        }
        switch (form) {
            case CANNON -> Machines.laser(ps, b, view, hand.toVector3f(), e.end().subtract(origin).toVector3f(), since);
            case BLADE -> Machines.slash(ps, b, view, caster.getEyePosition(pt).subtract(origin).subtract(0, .35, 0).toVector3f(), e.aim().toVector3f(), e.acts(), since);
            case SPRING -> Machines.shove(ps, b, view, hand.toVector3f(), e.aim().toVector3f(), since, light);
            default -> {
            }
        }
    }

    private void aegis(SteamScene e, LivingEntity caster, PoseStack ps, SceneBuffers b, Vec3 origin, float age, float pt, int light) {
        boolean open = SteamArms.firstPerson(caster);
        Vec3 look = caster.getViewVector(pt), at = (open ? caster.getEyePosition(pt).add(look.scale(1.25))
                : caster.getPosition(pt).add(0, caster.getBbHeight() * .62, 0).add(look.scale(1.25))).subtract(origin);
        float since = e.sinceAct(pt), hit = since < 0 ? 0 : 1 - BossMesh.ramp(since, 0, 7), gone = e.sinceEnding(pt) < 0 ? 0 : Mth.clamp(e.sinceEnding(pt) / 5, 0, 1);
        // Each blow stopped turns the wheels a notch more
        float turn = age * .05f + (Math.max(0, e.acts() - 1) + (e.acts() > 0 ? Machines.settle(since / 8) : 0)) * .8f;
        Quaternionf frame = new Quaternionf().rotationY((float) Mth.atan2(look.x, look.z)).rotateX((float) -Math.asin(Mth.clamp(look.y, -1, 1)));
        ps.pushPose();
        ps.translate(at.x, at.y, at.z);
        ps.mulPose(frame);
        Machines.aegis(ps, b, WaterViews.of(this.entityRenderDispatcher, e, pt, at, frame), Mth.clamp(age / SteamScene.AEGIS_MAKING, 0, 1), turn, e.wound(), hit, gone, open, age, light);
        ps.popPose();
    }

    private static void circuit(SteamScene e, PoseStack ps, SceneBuffers b, WaterMesh.View view, Vec3 origin, float age, float pt) {
        List<Vector3f> at = new ArrayList<>(), hit = new ArrayList<>();
        List<Vec3> pylons = e.pylons();
        float[] since = new float[Math.max(SteamScene.PYLONS, pylons.size())];
        for (int i = 0; i < pylons.size(); i++) {
            at.add(pylons.get(i).subtract(origin).toVector3f());
            since[i] = e.sincePart(i, pt);
        }
        float pulse = e.acts() < 2 ? 0 : 1 - BossMesh.ramp(e.sinceAct(pt), 1, 9);
        if (pulse > 0) {
            for (int id : e.hit()) {
                Entity foe = e.level().getEntity(id);
                if (foe != null) {
                    hit.add(SteamArms.middle(foe, pt).subtract(origin).toVector3f());
                }
            }
        }
        int light = pylons.isEmpty() ? 0xF000F0 : LevelRenderer.getLightColor(e.level(), BlockPos.containing(pylons.get(0).add(0, 1, 0)));
        Machines.circuits(ps, b, view, at, since, e.sinceEnding(pt) < 0 ? 0 : Mth.clamp(e.sinceEnding(pt) / 12, 0, 1), pulse, hit, age, light);
    }

    private void harness(SteamScene e, LivingEntity caster, PoseStack ps, SceneBuffers b, Vec3 origin, float age, float pt, int light) {
        // In the space of the body: X to their right, Y up, Z ahead
        float yaw = Mth.rotLerp(pt, caster.yBodyRotO, caster.yBodyRot) * Mth.DEG_TO_RAD, s = caster.getBbHeight() / 1.8f;
        Vec3 ahead = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw)), right = new Vec3(-Mth.cos(yaw), 0, -Mth.sin(yaw));
        double lean = caster.isCrouching() ? .22 : 0;
        Vec3 back = caster.getPosition(pt).add(0, 1.18 * s - lean, 0).subtract(ahead.scale(.19 * s)), at = back.subtract(origin);
        float[] since = new float[4];
        Vector3f[] reached = new Vector3f[4];
        for (int i = 0; i < 4; i++) {
            since[i] = e.sincePart(i, pt);
            Vec3 to = e.reached(i).subtract(back).scale(1 / s);
            reached[i] = new Vector3f((float) to.dot(right), (float) to.y, (float) to.dot(ahead));
        }
        // X mirrored: right of one facing Z is -X
        Quaternionf frame = new Quaternionf().rotationY(-yaw);
        WaterMesh.View seen = WaterViews.of(this.entityRenderDispatcher, e, pt, at, frame);
        ps.pushPose();
        ps.translate(at.x, at.y, at.z);
        ps.mulPose(Axis.YP.rotation(-yaw));
        ps.scale(-s, s, s);
        // The camera as that mirror shows it
        Quaternionf cam = new Quaternionf(seen.camera());
        cam.set(cam.x, -cam.y, -cam.z, cam.w);
        Machines.harness(ps, b, new WaterMesh.View(cam, new Vector3f(-seen.eye().x, seen.eye().y, seen.eye().z)), Mth.clamp(age / SteamScene.ARM_MAKING, 0, 1),
                e.sinceEnding(pt) < 0 ? 0 : Mth.clamp(e.sinceEnding(pt) / SteamScene.ARM_FOLDING, 0, 1), e.wound(), since, reached, age, light);
        ps.popPose();
    }
}
