package com.waylays.arcanes.client.render.magnet;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.steam.Metal;
import com.waylays.arcanes.client.render.steam.Piece;
import com.waylays.arcanes.client.render.terra.StoneArmor;
import com.waylays.arcanes.entity.magnet.MagnetScene;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The plates of Iron Assembly on a body, each in the frame of the part it lies on (a sixteenth of a block a unit, Y down, the
 * front at -Z, as the game's models have it). They come from all sides, limb by limb, and shut on it; a red seam glows between
 * those of the breast.
 */
public final class IronArmor {
    /** A plate: what it is, its middle, the way it faces, its layer (which of the armour's three), how soon in it. */
    private record Plate(Piece piece, Vector3f at, Vector3f out, Quaternionf turn, int layer, float order, boolean core) {}

    private static final List<List<Plate>> WORN = new ArrayList<>(), ROUND = new ArrayList<>();

    static {
        for (int i = 0; i < StoneArmor.Part.values().length; i++) {
            WORN.add(new ArrayList<>());
        }
        for (int s = -1; s <= 1; s += 2) {
            // Outward is -X on the right side of the body, X on its left
            List<Plate> arm = WORN.get(s < 0 ? 0 : 1), leg = WORN.get(s < 0 ? 2 : 3), body = WORN.get(4);
            float c = s;
            // The forearms and the shins first
            add(arm, 1, 0, c + s * 2.2f, 7.2f, 0, 4.3f, 5.2f, 1.0f, s, 0, 0);
            add(arm, 1, 1, c, 7.2f, -2.2f, 4.0f, 5.2f, .9f, 0, 0, -1);
            add(arm, 1, 2, c, 7.2f, 2.2f, 4.0f, 5.2f, .9f, 0, 0, 1);
            add(arm, 1, 3, c + s * 2.7f, 5.2f, 0, 3.0f, 1.8f, .9f, s, -.2f, 0);
            add(leg, 1, .5f, 0, 8.6f, -2.3f, 4.2f, 5.8f, 1.0f, 0, 0, -1);
            add(leg, 1, 1.5f, s * 2.2f, 8.6f, 0, 4.0f, 5.4f, .9f, s, 0, 0);
            add(leg, 1, 2.5f, 0, 8.6f, 2.2f, 4.0f, 5.4f, .9f, 0, 0, 1);
            add(leg, 1, 3.5f, 0, 5.3f, -2.7f, 3.2f, 2.4f, 1.2f, 0, -.1f, -1);
            // Then the thighs, the tassets and the belly
            add(leg, 2, 0, 0, 2.6f, -2.3f, 4.1f, 4.4f, .9f, 0, -.06f, -1);
            add(leg, 2, 1, s * 2.4f, 2.2f, 0, 4.4f, 4.6f, .9f, s, -.16f, 0);
            add(leg, 2, 2, 0, 2.6f, 2.2f, 4.0f, 4.4f, .9f, 0, -.05f, 1);
            add(body, 2, 1.5f, s * 1.9f, 9.0f, -2.35f, 3.7f, 2.4f, .9f, s * .1f, .05f, -1);
            add(body, 2, 2.2f, s * 1.9f, 6.6f, -2.4f, 3.7f, 2.4f, 1.0f, s * .1f, .02f, -1);
            add(body, 2, 3, s * 4.1f, 7.6f, 0, 3.8f, 5.6f, .7f, s, 0, 0);
            add(arm, 2, 3.5f, c + s * 2.2f, 2.6f, 0, 4.2f, 4.0f, .9f, s, .05f, 0);
            // Last the breast, the back and the shoulders, one plate over the next
            add(body, 3, 0, s * 2.15f, 2.9f, -2.6f, 3.7f, 5.0f, 1.3f, s * .16f, -.1f, -1);
            add(body, 3, .8f, s * 2.0f, 3.1f, 2.4f, 4.0f, 5.4f, 1.1f, s * .1f, -.04f, 1);
            add(body, 3, 1.4f, s * 1.9f, 8.5f, 2.35f, 3.8f, 4.6f, .9f, s * .06f, 0, 1);
            add(arm, 3, 1.8f, c + s * 2.5f, .5f, 0, 5.4f, 3.0f, 1.0f, s, -.35f, 0);
            add(arm, 3, 2.4f, c + s * 2.2f, -1.2f, 0, 5.6f, 3.2f, 1.1f, s, -.8f, 0);
            add(arm, 3, 3, c + s * .5f, -2.5f, 0, 5.2f, 4.4f, 1.0f, s * .3f, -1, 0);
        }
        List<Plate> body = WORN.get(4);
        body.add(new Plate(Piece.of(p -> p.box(Iron.CORE, 0, 0, 0, .4f / 16, 2.6f / 16, .3f / 16)), new Vector3f(0, 3, -2.85f).div(16), new Vector3f(0, 0, -1), new Quaternionf(), 3, 3.5f, true));
        add(body, 3, 2, 0, .2f, -2.4f, 4.2f, 1.6f, 1.1f, 0, -.4f, -1);

        // On another skeleton (Epic Fight's): the same on every side of each bone, that runs along its own Y
        for (int i = 0; i < StoneArmor.Bone.values().length; i++) {
            ROUND.add(new ArrayList<>());
        }
        round(ROUND.get(0), 3, 2.1f, 2.3f, 4.3f, 4.2f, 1);
        round(ROUND.get(1), 1, 2.3f, 2.3f, 4.2f, 5.0f, 1);
        round(ROUND.get(2), 2, 2.8f, 2.3f, 4.2f, 5.0f, 1);
        round(ROUND.get(3), 1, 3.0f, 2.3f, 4.2f, 5.4f, 1);
        for (int s = -1; s <= 1; s += 2) {
            for (int z = -1; z <= 1; z += 2) {
                add(ROUND.get(4), 3, 1, s * 2.1f, 3.1f, z * 2.5f, 3.8f, 5.2f, 1.2f, s * .12f, 0, z);
                add(ROUND.get(4), 2, 1, s * 1.95f, -2.3f, z * 2.4f, 3.7f, 4.6f, 1.0f, s * .08f, 0, z);
            }
        }
    }

    private IronArmor() {}

    private static void round(List<Plate> to, int layer, float y, float off, float w, float h, float t) {
        for (int i = 0; i < 4; i++) {
            float x = i == 0 ? 1 : i == 1 ? -1 : 0, z = i == 2 ? 1 : i == 3 ? -1 : 0;
            add(to, layer, i, x * off, y, z * off, w, h, t, x, 0, z);
        }
    }

    private static void add(List<Plate> to, int layer, float order, float x, float y, float z, float w, float h, float t, float nx, float ny, float nz) {
        Vector3f out = new Vector3f(nx, ny, nz).normalize();
        Vector3f up = Math.abs(out.y) > .9f ? new Vector3f(0, 0, -1) : new Vector3f(0, -1, 0);
        Vector3f y1 = new Vector3f(up).sub(new Vector3f(out).mul(up.dot(out))).normalize(), x1 = new Vector3f(y1).cross(out);
        Quaternionf turn = new Quaternionf().setFromNormalized(new Matrix3f(x1, y1, out));
        to.add(new Plate(Iron.plate(w / 16, h / 16, t / 16), new Vector3f(x, y, z).div(16), out, turn, layer, order, false));
    }

    // ---------------------------------------------------------------- drawing

    /** The plates on {@code part} of the game's own body, in that part's frame. */
    public static void worn(PoseStack ps, MultiBufferSource b, StoneArmor.Part part, MagnetScene armor, float pt, int light) {
        worn(ps, b, WORN.get(part.ordinal()), armor, pt, light);
    }

    /** The plates on a bone of another skeleton, in that bone's frame. */
    public static void worn(PoseStack ps, MultiBufferSource b, StoneArmor.Bone bone, MagnetScene armor, float pt, int light) {
        worn(ps, b, ROUND.get(bone.ordinal()), armor, pt, light);
    }

    private static void worn(PoseStack ps, MultiBufferSource b, List<Plate> plates, MagnetScene armor, float pt, int light) {
        float age = armor.age(pt), left = armor.getLife() - age;
        if (armor.ending()) {
            // Off it already: its scene draws them flying
            return;
        }
        // At its end they come loose, and fall off
        float loose = 1 - Mth.clamp(left / 10, 0, 1);
        for (Plate p : plates) {
            float t = age - (MagnetScene.ARMOR_LAYERS[p.layer - 1] - 8) - p.order * 1.1f, k = Mth.clamp(t / 7, 0, 1);
            if (k <= 0) {
                continue;
            }
            float far = (1 - k) * (1 - k) + loose * loose * .5f;
            ps.pushPose();
            ps.translate(p.at.x + p.out.x * far * 1.6f, p.at.y + p.out.y * far * 1.6f + far * .5f, p.at.z + p.out.z * far * 1.6f);
            ps.mulPose(p.turn);
            if (far > 0) {
                ps.mulPose(new Quaternionf().rotateX(far * 3.1f).rotateZ(far * 2.3f));
            }
            float size = (.35f + .65f * k) * (1 - .6f * loose);
            ps.scale(size, size, size);
            if (p.core) {
                p.piece.draw(ps, b, Metal.lit(.75f + .25f * Mth.sin(age * .15f)), light);
            } else {
                p.piece.draw(ps, b, light);
            }
            // Red-hot for a moment where it has just shut
            float hot = t > 6 && t < 13 ? 1 - (t - 6) / 7 : 0;
            if (hot > 0) {
                BossMesh.plate(BossMesh.light(b, BossMesh.MOTE), ps.last(), new Vector3f(0, 0, .05f), new Vector3f(1, 0, 0), new Vector3f(0, 1, 0), .5f, BossMesh.glow(Field.EMBER, hot * .5f), Field.FULL);
            }
            ps.popPose();
        }
    }
}
