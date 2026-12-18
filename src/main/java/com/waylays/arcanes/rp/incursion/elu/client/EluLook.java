package com.waylays.arcanes.rp.incursion.elu.client;

import com.waylays.arcanes.rp.incursion.elu.Elu;
import com.waylays.arcanes.rp.incursion.elu.EluWorld;
import net.minecraft.world.phys.Vec3;

/**
 * Where the chosen one's look is guided at the film's big moments, and how strongly (0 to 1): never a camera outside
 * their eyes, only their own head turned towards what matters, which they can fight.
 */
final class EluLook {
    /** What to look at, and how strongly. */
    record Aim(Vec3 at, float weight) {}

    private EluLook() {}

    private static float window(float t, float from, float to, float ease) {
        return EluClient.smooth(from, from + ease, t) * (1 - EluClient.smooth(to - ease, to, t));
    }

    static Aim target(Vec3 eye) {
        int p = EluClient.phase(), s = EluClient.step();
        float t = EluClient.t(), pt = EluClient.phaseT();
        switch (p) {
            case Elu.ARRIVAL -> {
                // Arriving: up the hall to the board over the way on
                return new Aim(new Vec3(.5, 72, -205), .7f * window(t, 20, 130, 20));
            }
            case Elu.WAITING -> {
                if (s == 1) {
                    float call = window(t, Elu.BOARD_TIME - 10, Elu.BOARD_TIME + 80, 12);
                    if (call > 0) {
                        return new Aim(new Vec3(.5, 74.5, -205), call);
                    }
                    return new Aim(new Vec3(.5, 65.5, -205), .8f * window(t, Elu.GATE_AT - 30, Elu.GATE_AT + 10, 10));
                }
                return s == 2 ? new Aim(new Vec3(.5, 65.5, -205), .8f * window(t, 0, 50, 10)) : null;
            }
            case Elu.TRIBUNAL -> {
                if (s == 1) {
                    float judge = window(t, 0, Elu.TEAR_AT, 25);
                    if (judge > 0) {
                        return new Aim(EluWorld.JUDGE, .8f * judge);
                    }
                    return new Aim(new Vec3(.5, 95, -62), .7f * window(t, Elu.TEAR_AT, Elu.ESCAPE_AT, 15));
                }
                return s == 2 ? new Aim(EluWorld.TRIBUNAL_DOOR.add(0, 1.6, 0), window(t, 0, 70, 12)) : null;
            }
            case Elu.HUB -> {
                return new Aim(EluWorld.HUB.add(0, 2, 0), .6f * window(pt, 5, 60, 12));
            }
            case Elu.FRAGMENT -> {
                int f = EluClient.fragment();
                return f < 0 || s != 0 ? null : new Aim(EluWorld.THREADS[f], .6f * window(t, 15, 95, 15));
            }
            case Elu.THEATER -> {
                if (s != 1) {
                    return null;
                }
                Vec3 screen = new Vec3((EluWorld.SCREEN_X0 + EluWorld.SCREEN_X1) / 2.0, (EluWorld.SCREEN_Y0 + EluWorld.SCREEN_Y1) / 2.0, EluWorld.SCREEN_Z);
                // Drawn to the screen as the film begins, and again when it shows the levers' order
                float w = Math.max(window(t, 0, 140, 25), .8f * window(t, EluBureau.CODE_FROM - 30, EluBureau.CODE_TO, 15));
                return new Aim(screen, w);
            }
            case Elu.CONTROL -> {
                return s == 1 ? new Aim(EluWorld.CONTROL_DOOR.add(0, 1.6, 0), .8f * window(t, 0, 70, 12)) : null;
            }
            case Elu.DOOR -> {
                float bye = .55f * window(t, 20, Elu.DOOR_OPENS - 20, 25);
                if (bye > 0) {
                    return new Aim(EluBureau.horlogerAt().add(0, 1.6, 0), bye);
                }
                return new Aim(new Vec3(EluWorld.DOOR_X + .5, EluWorld.DOOR_Y + .5, EluWorld.DOOR_Z), window(t, Elu.DOOR_OPENS - 20, Elu.FAREWELL_TIME, 15));
            }
            case Elu.GANTRY -> {
                return new Aim(EluWorld.HEART, .6f * window(t, 0, 70, 10));
            }
            case Elu.FAIL -> {
                return new Aim(EluWorld.HEART, .8f * window(t, 0, 40, 6));
            }
            case Elu.SUCCESS -> {
                if (t < 150) {
                    return new Aim(EluWorld.LOOM_CENTRE, .7f * window(t, 0, 150, 15));
                }
                return new Aim(new Vec3(.5, 82, 60), .7f * window(t, 150, Elu.SUCCESS_TIME, 20));
            }
            case Elu.THRONE -> {
                return new Aim(new Vec3(.5, 80, 60), .5f * window(t, 0, 200, 20));
            }
            default -> {
                return null;
            }
        }
    }
}
