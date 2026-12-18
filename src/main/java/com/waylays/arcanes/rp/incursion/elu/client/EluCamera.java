package com.waylays.arcanes.rp.incursion.elu.client;

import com.waylays.arcanes.rp.incursion.elu.Elu;
import com.waylays.arcanes.rp.incursion.elu.EluWorld;
import com.waylays.arcanes.rp.mixin.CameraAccessor;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/**
 * The chosen one's film's camera: at its key moments it leaves the player's eyes and films them (arriving in the hall,
 * before the great door, the loom exploding round them, the green surge, lifted to the throne, the long pull back from
 * the throne over the tree of branches); the rest of the time, the player's own eyes. Put in place by a mixin at the end
 * of the game's camera setup.
 */
public final class EluCamera {
    private static boolean on;
    private static CameraType before;
    private static Matrix4f view, projection;
    private static Vec3 cam;

    private EluCamera() {}

    /** Where the camera is and where it looks now, or null for the player's own eyes. */
    static Vec3[] shot(float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !EluClient.inScene()) {
            return null;
        }
        int p = EluClient.phase();
        float t = EluClient.t();
        Vec3 eye = mc.player.getPosition(partial).add(0, 1.55, 0);
        switch (p) {
            case Elu.ARRIVAL -> {
                if (t >= 120) {
                    return null;
                }
                float k = EluClient.smooth(0, 120, t);
                Vec3 from = new Vec3(.5, 75.5, -146.5), to = eye.add(0, .35, -3.4);
                Vec3 at = lerp(from, to, (float) Math.pow(k, .8));
                Vec3 look = lerp(eye, eye.add(0, 0, 30), EluClient.smooth(60, 120, t));
                return new Vec3[] {at, look};
            }
            case Elu.DOOR -> {
                if (t >= 130) {
                    return null;
                }
                Vec3 door = new Vec3(.5, 69, -25);
                Vec3 side = new Vec3(6.5, 66.5, -31.5);
                Vec3 look = lerp(eye, door, EluClient.smooth(0, 50, t));
                float back = EluClient.smooth(108, 130, t);
                return new Vec3[] {lerp(side, eye.add(0, .3, -3), back), lerp(look, new Vec3(.5, 69, 10), back)};
            }
            case Elu.FAIL -> {
                if (t >= 75) {
                    return null;
                }
                Vec3 at = eye.add(10, 2.5, -7);
                double shake = t > 20 ? Math.max(0, 1 - (t - 20) / 50.0) * .6 : 0;
                at = at.add(Math.sin(t * 3.1) * shake, Math.sin(t * 2.3) * shake, 0);
                return new Vec3[] {at, lerp(eye, EluWorld.HEART, .5f)};
            }
            case Elu.SUCCESS -> {
                if (t < 70) {
                    double ang = -1 + t * .045;
                    return new Vec3[] {eye.add(Math.sin(ang) * 5, 1, -Math.cos(ang) * 5), eye};
                }
                if (t < 150) {
                    return new Vec3[] {new Vec3(30, 85, 80), EluWorld.LOOM_CENTRE};
                }
                return new Vec3[] {eye.add(6, 2.5, -12), eye};
            }
            case Elu.THRONE -> {
                if (t >= 440) {
                    return null;
                }
                float k = EluClient.smooth(0, 420, t);
                Vec3 at = new Vec3(.5 + 6 * k, 74 + 10 * k, 136.5 - 90 * k);
                Vec3 look = new Vec3(.5, 74 + 8 * k, 140.5 + 20 * k);
                return new Vec3[] {at, look};
            }
            default -> {
                return null;
            }
        }
    }

    private static Vec3 lerp(Vec3 a, Vec3 b, float k) {
        return a.add(b.subtract(a).scale(k));
    }

    /** Each tick: the camera taken (filmed from outside, the player seen) or given back. */
    static void tick(Minecraft mc) {
        boolean want = shot(1) != null;
        if (want && !on) {
            before = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            on = true;
        } else if (!want && on) {
            release();
        }
    }

    static void release() {
        if (on) {
            on = false;
            if (before != null) {
                Minecraft.getInstance().options.setCameraType(before);
            }
        }
    }

    /** From the mixin, at the end of the game's camera setup: the film's shot, if one is on. */
    public static void apply(Camera camera, float partial) {
        if (!on) {
            return;
        }
        Vec3[] s = shot(partial);
        if (s == null) {
            return;
        }
        Vec3 d = s[1].subtract(s[0]);
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        float pitch = (float) Math.toDegrees(-Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
        CameraAccessor acc = (CameraAccessor) camera;
        acc.arcanes$setRotation(yaw, Mth.clamp(pitch, -89, 89));
        acc.arcanes$setPosition(s[0]);
    }

    /** The view drawn last (for finding the heart on the screen). */
    static void remember(RenderLevelStageEvent event) {
        view = new Matrix4f(event.getModelViewMatrix());
        projection = new Matrix4f(event.getProjectionMatrix());
        cam = event.getCamera().getPosition();
    }

    /** The loom's heart on the screen (-1 to 1 each way), or null when behind. */
    static float[] heartOnScreen() {
        return view == null ? null : EluSky.heartOnScreen(view, projection, cam);
    }
}
