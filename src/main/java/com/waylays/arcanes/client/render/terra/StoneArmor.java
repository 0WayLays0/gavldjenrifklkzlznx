package com.waylays.arcanes.client.render.terra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.entity.terra.TerraScene;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static com.waylays.arcanes.client.render.terra.TerraKit.*;

/**
 * The stone worn on a body, plate by plate, each in the frame of the part it lies on (a sixteenth of a block a unit, Y down,
 * the front at -Z, as the game's models have it): the granite of the Bastion in three layers, the basalt of the Colossus with
 * gold running in it.
 */
public final class StoneArmor {
    /** The parts of a body that wear plates. */
    public enum Part { RIGHT_ARM, LEFT_ARM, RIGHT_LEG, LEFT_LEG, BODY }

    /** A plate: its stone, its middle, the way it faces, when it comes (which layer, and how soon in it). */
    private record Plate(Rock rock, ResourceLocation texture, Vector3f at, Vector3f out, Quaternionf turn, int layer, float order, boolean gold) {}

    private static final List<List<Plate>> GRANITE = new ArrayList<>(), BASALT = new ArrayList<>();
    private static int seed = 700;

    static {
        for (int i = 0; i < Part.values().length; i++) {
            GRANITE.add(new ArrayList<>());
            BASALT.add(new ArrayList<>());
        }
        for (int s = -1; s <= 1; s += 2) {
            // Outward is -X on the right side of the body, X on its left
            List<Plate> arm = GRANITE.get(s < 0 ? 0 : 1), leg = GRANITE.get(s < 0 ? 2 : 3);
            float c = s;
            // First the forearms and the shins, then the thighs, last the shoulders
            plate(arm, 1, 0, c + s * 2.3f, 6.9f, 0, 4.6f, 5.6f, 1.7f, s, 0, 0, false);
            plate(arm, 1, 1, c, 7.1f, -2.4f, 4.4f, 5.0f, 1.4f, 0, 0, -1, false);
            plate(arm, 1, 1.5f, c, 7.1f, 2.4f, 4.4f, 5.0f, 1.4f, 0, 0, 1, true);
            plate(arm, 1, 2, c + s * 2.2f, 2.5f, 0, 4.4f, 4.2f, 1.3f, s, .12f, 0, true);
            plate(arm, 3, 0, c + s * 2.1f, -1.3f, 0, 5.8f, 4.6f, 2.6f, s, -.75f, 0, false);
            plate(arm, 3, 1, c + s * .2f, -2.6f, 0, 4.4f, 5.4f, 1.5f, s * .25f, -1, 0, true);
            plate(arm, 3, 2, c + s * 1.0f, .7f, -2.5f, 3.8f, 3.4f, 1.2f, s * .2f, 0, -1, false);
            plate(leg, 1, .5f, 0, 8.9f, -2.4f, 4.5f, 5.8f, 1.6f, 0, 0, -1, false);
            plate(leg, 1, 1.2f, s * 2.2f, 9, 0, 4.2f, 5.0f, 1.4f, s, 0, 0, true);
            plate(leg, 1, 1.8f, 0, 9, 2.3f, 4.2f, 5.0f, 1.3f, 0, 0, 1, false);
            plate(leg, 2, 0, 0, 3.1f, -2.4f, 4.5f, 5.0f, 1.4f, 0, -.05f, -1, true);
            plate(leg, 2, .7f, s * 2.2f, 3.0f, 0, 4.4f, 5.2f, 1.4f, s, -.08f, 0, false);
            plate(leg, 3, 2, 0, 5.9f, -3.0f, 3.0f, 2.8f, 1.6f, 0, 0, -1, false);
            // The torso: the breast and the belly, then the back and the collar
            List<Plate> body = GRANITE.get(4);
            plate(body, 2, 1.4f, s * 2.05f, 3.1f, -2.5f, 4.4f, 5.4f, 1.8f, s * .14f, -.08f, -1, false);
            plate(body, 2, 2, s * 1.95f, 8.3f, -2.4f, 4.1f, 4.4f, 1.4f, s * .1f, .05f, -1, true);
            plate(body, 2, 2.6f, s * 4.1f, 8.2f, 0, 3.8f, 5.0f, 1.0f, s, 0, 0, false);
            plate(body, 3, .4f, s * 2.1f, 3.4f, 2.5f, 4.5f, 5.8f, 1.9f, s * .12f, 0, 1, true);
            plate(body, 3, .9f, s * 1.9f, 8.8f, 2.4f, 4.0f, 4.4f, 1.4f, s * .08f, 0, 1, false);
            // A Colossus: heavy about the fists and the feet
            arm = BASALT.get(s < 0 ? 0 : 1);
            leg = BASALT.get(s < 0 ? 2 : 3);
            stride(arm, 0, c + s * 2.4f, 6.4f, 0, 4.7f, 6.4f, 2.1f, s, 0, 0);
            stride(arm, .6f, c, 6.6f, -2.5f, 4.5f, 5.4f, 1.6f, 0, 0, -1);
            stride(arm, 1.2f, c, 6.6f, 2.5f, 4.5f, 5.4f, 1.6f, 0, 0, 1);
            stride(arm, 1.8f, c, 10.3f, 0, 5.6f, 5.6f, 2.0f, 0, 1, 0);
            stride(arm, 2.4f, c + s * 2.1f, -.4f, 0, 5.2f, 4.8f, 2.2f, s, -.55f, 0);
            stride(leg, .3f, 0, 8.4f, -2.5f, 4.7f, 6.4f, 2.0f, 0, 0, -1);
            stride(leg, .9f, s * 2.3f, 8.5f, 0, 4.6f, 6.0f, 1.8f, s, 0, 0);
            stride(leg, 1.5f, 0, 8.5f, 2.5f, 4.5f, 5.8f, 1.6f, 0, 0, 1);
            stride(leg, 2.1f, 0, 11.2f, -2.8f, 4.9f, 2.4f, 2.6f, 0, -.25f, -1);
        }
        plate(GRANITE.get(4), 3, 1.6f, 0, .2f, -2.4f, 5.0f, 2.4f, 1.6f, 0, -.45f, -1, true);
        plate(GRANITE.get(4), 3, 2, 0, .3f, 2.5f, 6.4f, 2.6f, 1.8f, 0, -.5f, 1, false);
    }

    // ---------------------------------------------------------------- on another skeleton (Epic Fight's): the same on every side of each bone

    /** The bones that wear plates there; each runs along its own Y, a block a unit. */
    public enum Bone { UPPER_ARM, FOREARM, THIGH, SHIN, CHEST }

    private static final List<List<Plate>> GRANITE_ROUND = new ArrayList<>(), BASALT_ROUND = new ArrayList<>();

    static {
        for (int i = 0; i < Bone.values().length; i++) {
            GRANITE_ROUND.add(new ArrayList<>());
            BASALT_ROUND.add(new ArrayList<>());
        }
        round(GRANITE_ROUND.get(0), false, 3, 2.1f, 2.4f, 4.4f, 4.4f, 1.6f);
        round(GRANITE_ROUND.get(1), false, 1, 2.3f, 2.4f, 4.4f, 5.0f, 1.6f);
        round(GRANITE_ROUND.get(2), false, 2, 2.8f, 2.4f, 4.4f, 5.0f, 1.4f);
        round(GRANITE_ROUND.get(3), false, 1, 3.0f, 2.4f, 4.4f, 5.4f, 1.6f);
        for (int s = -1; s <= 1; s += 2) {
            for (int z = -1; z <= 1; z += 2) {
                List<Plate> chest = GRANITE_ROUND.get(4);
                int layer = z < 0 ? 2 : 3;
                chest.add(make(s * 2.05f, 3.1f, z * 2.5f, 4.4f, 5.6f, 1.8f, s * .14f, 0, z, TerraLook.GRANITE, layer, .8f, false));
                chest.add(make(s * 1.95f, -2.3f, z * 2.4f, 4.1f, 4.6f, 1.4f, s * .1f, 0, z, TerraLook.POLISHED_GRANITE, layer, 1.6f, false));
            }
        }
        round(BASALT_ROUND.get(1), true, 1, 2.4f, 2.5f, 4.6f, 5.6f, 1.9f);
        round(BASALT_ROUND.get(3), true, 1, 3.2f, 2.5f, 4.7f, 5.8f, 1.8f);
    }

    /** Four plates round a bone, {@code y} along it. */
    private static void round(List<Plate> to, boolean basalt, int layer, float y, float off, float w, float h, float t) {
        for (int i = 0; i < 4; i++) {
            float x = i == 0 ? 1 : i == 1 ? -1 : 0, z = i == 2 ? 1 : i == 3 ? -1 : 0;
            if (basalt) {
                stride(to, i * .6f, x * off, y, z * off, w, h, t, x, 0, z);
            } else {
                plate(to, layer, i * .6f, x * off, y, z * off, w, h, t, x, 0, z, i % 2 == 1);
            }
        }
    }

    /** {@link #worn} on a bone of another skeleton, in that bone's frame. */
    public static void worn(PoseStack ps, MultiBufferSource b, Bone bone, @javax.annotation.Nullable TerraScene bastion, @javax.annotation.Nullable TerraScene stride, float pt, int light) {
        worn(ps, b, GRANITE_ROUND.get(bone.ordinal()), BASALT_ROUND.get(bone.ordinal()), bastion, stride, pt, light);
    }

    private StoneArmor() {}

    private static Plate make(float x, float y, float z, float w, float h, float t, float nx, float ny, float nz, ResourceLocation texture, int layer, float order, boolean gold) {
        Vector3f out = new Vector3f(nx, ny, nz).normalize();
        Vector3f up = Math.abs(out.y) > .9f ? new Vector3f(0, 0, -1) : new Vector3f(0, -1, 0);
        // Square to the way it faces, as upright as can be
        Vector3f y1 = new Vector3f(up).sub(new Vector3f(out).mul(up.dot(out))).normalize();
        return new Plate(Rock.slab(seed++, w / 16, h / 16, t / 16), texture, new Vector3f(x, y, z).div(16), out, basis(y1, out), layer, order, gold);
    }

    private static void plate(List<Plate> to, int layer, float order, float x, float y, float z, float w, float h, float t, float nx, float ny, float nz, boolean polished) {
        to.add(make(x, y, z, w, h, t, nx, ny, nz, polished ? TerraLook.POLISHED_GRANITE : TerraLook.GRANITE, layer, order, false));
    }

    private static void stride(List<Plate> to, float order, float x, float y, float z, float w, float h, float t, float nx, float ny, float nz) {
        Plate p = make(x, y, z, w, h, t, nx, ny, nz, seed % 3 == 0 ? TerraLook.SMOOTH_BASALT : TerraLook.BASALT, 1, order, false);
        to.add(p);
        // Gold in it: a thin seam across the plate, a little proud of it
        float tilt = .5f * swing(seed, 1), depth = t / 16 * .5f;
        to.add(new Plate(Rock.slab(seed++, .055f, h / 16 * .82f, .05f), TerraLook.RAW_GOLD, new Vector3f(p.at).add(new Vector3f(p.out).mul(depth)), p.out,
                new Quaternionf(p.turn).rotateZ(tilt), 1, order + 1, true));
    }

    private static void draw(PoseStack ps, MultiBufferSource b, Plate p, float t, int light) {
        float k = Mth.clamp(t / 7, 0, 1);
        if (k <= 0) {
            return;
        }
        // It comes from below and outside, and shuts on the body
        float far = (1 - k) * (1 - k);
        Vector3f at = new Vector3f(p.out).mul(far * 1.1f).add(p.at).add(0, far * .8f, 0);
        Quaternionf turn = new Quaternionf(p.turn);
        if (far > 0) {
            turn.rotateX(far * 2.4f).rotateZ(far * 1.7f);
        }
        if (p.gold) {
            gold(ps, b, p.rock, at, turn, .3f + .7f * k, light);
        } else {
            stone(ps, b, p.rock, p.texture, at, turn, .3f + .7f * k, WHITE, light);
        }
    }

    // ---------------------------------------------------------------- read from the scenes

    /** The granite of {@code bastion} and the basalt of {@code stride} (null: not worn) on {@code part} of the game's own body, in that part's frame. */
    public static void worn(PoseStack ps, MultiBufferSource b, Part part, @javax.annotation.Nullable TerraScene bastion, @javax.annotation.Nullable TerraScene stride, float pt, int light) {
        worn(ps, b, GRANITE.get(part.ordinal()), BASALT.get(part.ordinal()), bastion, stride, pt, light);
    }

    private static void worn(PoseStack ps, MultiBufferSource b, List<Plate> granite, List<Plate> basalt, @javax.annotation.Nullable TerraScene bastion,
                             @javax.annotation.Nullable TerraScene stride, float pt, int light) {
        if (bastion != null && bastion.age(pt) < bastion.getLife() - TerraScene.FALL_APART) {
            int layers = bastion.state();
            for (Plate p : granite) {
                if (p.layer <= layers) {
                    // The last layer comes plate by plate; those under it are there already
                    draw(ps, b, p, (p.layer == layers ? Math.min(bastion.age(pt), bastion.sinceFlash(pt)) : 99) - p.order * 1.6f, light);
                }
            }
        }
        if (stride != null && stride.age(pt) < stride.getLife() - TerraScene.FALL_APART) {
            for (Plate p : basalt) {
                draw(ps, b, p, stride.age(pt) - p.order * 2, light);
            }
        }
    }

    /** How plain the veins in a Colossus's skin are: slowly beating, plainer the more they are anchored; never bright, or they would look molten. */
    public static float glow(TerraScene stride, float pt) {
        float age = stride.age(pt);
        return ramp(age, 2, 14) * (1 - ramp(age, stride.getLife() - TerraScene.FALL_APART, stride.getLife() - TerraScene.FALL_APART + 8))
                * (.16f + .05f * stride.state() + .04f * Mth.sin(age * .16f));
    }
}
