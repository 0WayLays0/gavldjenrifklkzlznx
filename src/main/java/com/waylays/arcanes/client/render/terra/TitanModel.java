package com.waylays.arcanes.client.render.terra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.water.WaterMesh.View;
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
 * Titan's Judgment: a hand of the game's stone, cobbles and moss, gold running in it, that puts itself together out of the
 * ground, climbs, turns its palm down, and falls. In its own frame its fingers go along Y, its thumb is at X, its palm faces Z.
 */
final class TitanModel {
    private static final ResourceLocation[] STONES = {TerraLook.STONE, TerraLook.COBBLESTONE, TerraLook.MOSSY, TerraLook.STONE, TerraLook.GOLD_ORE, TerraLook.COBBLESTONE};
    private static final ResourceLocation[] RUBBLE = {TerraLook.STONE, TerraLook.COBBLESTONE, TerraLook.MOSSY};

    /** A stone of the palm. */
    private record Part(Rock rock, ResourceLocation texture, Vector3f at, float spin) {}

    /** A finger: where it starts, how it splays, its three stones, the gold along them (front and back), how long each is. */
    private record Finger(Vector3f base, float splay, float curl, float[] long_, Rock[] bones, Rock[] knuckles, Rock[] gold) {}

    private static final List<Part> PALM = new ArrayList<>();
    private static final List<Part> GOLD_LINES = new ArrayList<>();
    private static final Finger[] FINGERS = new Finger[5];
    private static final Rock[] WRIST = new Rock[7];

    static {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                int n = row * 3 + col;
                float wide = row == 0 ? .78f : .86f;
                PALM.add(new Part(Rock.lump(400 + n, wide, .92f, .78f + .1f * rnd(n, 4), 8), STONES[n % 6],
                        new Vector3f((col - 1) * (row == 0 ? 1.18f : 1.38f), (row - 1) * 1.42f, .12f * swing(n, 2)), .16f * swing(n, 3)));
            }
        }
        // The heel of the thumb, the pads of the palm
        PALM.add(new Part(Rock.lump(420, .82f, 1.1f, .72f, 8), TerraLook.COBBLESTONE, new Vector3f(1.75f, -.75f, .35f), -.5f));
        PALM.add(new Part(Rock.lump(421, 1.5f, .55f, .5f, 7), TerraLook.STONE, new Vector3f(-.1f, 1.45f, .62f), .05f));
        PALM.add(new Part(Rock.lump(422, .6f, 1.3f, .5f, 7), TerraLook.MOSSY, new Vector3f(-1.35f, -.35f, .6f), .1f));
        // Gold in the seams of the back, and the lines of the palm
        float[][] lines = {{-1.0f, .5f, -.86f, .35f, 2.6f}, {.35f, .2f, -.9f, -.25f, 3.1f}, {1.2f, .3f, -.82f, .15f, 1.9f}, {0, -.5f, -.88f, 1.3f, 2.2f},
                {-.2f, .55f, .98f, 1.25f, 2.7f}, {.2f, -.25f, .95f, 1.05f, 2.5f}, {.85f, -.5f, .98f, -.35f, 2.0f}};
        for (int i = 0; i < lines.length; i++) {
            float[] l = lines[i];
            GOLD_LINES.add(new Part(Rock.slab(430 + i, .2f, l[4], .3f), TerraLook.RAW_GOLD, new Vector3f(l[0], l[1], l[2]), l[3]));
        }
        float[][] f = {{1.62f, 2.05f, .17f, 1.0f}, {.56f, 2.25f, .04f, 1.12f}, {-.52f, 2.18f, -.07f, 1.04f}, {-1.55f, 1.85f, -.22f, .82f}, {2.15f, -.55f, .95f, .95f}};
        for (int i = 0; i < 5; i++) {
            float k = f[i][3], r = i == 4 ? .60f : .50f + .04f * k;
            float[] len = i == 4 ? new float[]{1.35f, 1.25f, 1.0f} : new float[]{1.75f * k, 1.35f * k, 1.1f * k};
            Rock[] bones = new Rock[3], joints = new Rock[3], gold = new Rock[3];
            for (int j = 0; j < 3; j++) {
                float thick = r * (1 - .09f * j);
                bones[j] = Rock.lump(440 + i * 9 + j, thick, len[j] * .54f, thick * .94f, 9);
                joints[j] = Rock.lump(490 + i * 9 + j, thick * .8f, thick * .72f, thick * .86f, 7);
                gold[j] = Rock.slab(530 + i * 9 + j, .14f, len[j] * .92f, .2f);
            }
            FINGERS[i] = new Finger(new Vector3f(f[i][0], f[i][1], i == 4 ? .25f : 0), f[i][2], i == 4 ? .16f : .1f + .03f * i, len, bones, joints, gold);
        }
        for (int i = 0; i < WRIST.length; i++) {
            WRIST[i] = Rock.lump(580 + i, .95f - .08f * i, .7f, .8f - .06f * i, 8);
        }
    }

    private TitanModel() {}

    static void judgment(TerraScene s, Land land, float age, PoseStack ps, MultiBufferSource b, View view, int light) {
        float size = s.getSize(), reach = TerraScene.slamRadius(size), after = age - TerraScene.SLAM, end = ramp(age, TerraScene.HAND_END - 14, TerraScene.HAND_END);
        Vector3f face = new Vector3f((float) s.aim().x, 0, (float) s.aim().z).normalize();
        ground(s, land, age, after, reach, end, ps, b, view, light);
        hand(s, age, after, size, face, ps, b, view, light);
        // Stones come up out of the ground to it, and hang about it
        float up = ramp(age, 2, 16) * (1 - ramp(age, TerraScene.HANG + 1, TerraScene.SLAM));
        for (int i = 0; i < 26 && up > 0; i++) {
            float a = i * 2.4f + age * (.012f + .02f * rnd(i, 1)), r = reach * (.3f + .5f * rnd(i, 2)), rise = ramp(age, 2 + 18 * rnd(i, 3), 40 + 8 * rnd(i, 4));
            Vector3f p = new Vector3f(Mth.cos(a) * r, -.8f + rise * (3 + 9 * rnd(i, 5)) * size + .2f * Mth.sin(age * .1f + i), Mth.sin(a) * r);
            if (after > -6) {
                p.y -= (after + 6) * (after + 6) * .1f;
            }
            stone(ps, b, TerraModels.LUMPS[i % 8], RUBBLE[i % 3], p, tumble(i, age * .06f), (.35f + .75f * rnd(i, 6)) * size * Math.min(1, up * 3), WHITE, light);
        }
        if (after > 0) {
            thrown(ps, b, TerraModels.LUMPS, RUBBLE, new Vector3f(0, .5f, 0), 46, .52f * size, .98f, .6f * size, after, -.3f, s.getId(), light);
        }
    }

    // ---------------------------------------------------------------- the ground

    private static void ground(TerraScene s, Land land, float age, float after, float reach, float end, PoseStack ps, MultiBufferSource b, View view, int light) {
        // It splits before the hand comes, and all the way out when it falls
        float open = (1 - end) * ramp(age, 0, 6);
        for (int k = 0; k < 9; k++) {
            float a = (k + .35f * swing(k, 1)) * Mth.TWO_PI / 9, far = reach * (.8f + .3f * rnd(k, 2)), shown = after < 0 ? Math.min(age * .22f, far * .45f) : far * .45f + after * 1.5f;
            Heat heat = after < 0 ? x -> .75f + .2f * Mth.sin(age * .2f - x) : x -> Mth.clamp(1.2f - Math.max(0, after - x * .6f) / 46, 0, 1);
            fissure(ps, b, land, new Vector3f(), new Vector3f(Mth.cos(a), 0, Mth.sin(a)), far, shown, after < 0 ? .22f : .40f, heat, open, k * 11, age, light);
            for (int j = 1; j < 3 && after > 0; j++) {
                float t = a + (j == 1 ? .55f : -.6f), at = far * .3f * j;
                fissure(ps, b, land, new Vector3f(Mth.cos(a) * at, 0, Mth.sin(a) * at), new Vector3f(Mth.cos(t), 0, Mth.sin(t)), reach * .33f, after * 1.4f - at, .18f, x -> heat.at(at + x) * .9f, open, k * 7 + j, age, light);
            }
        }
        // The blocks of the ground: heaved up round the wrist, then flung up by the blow, ring after ring
        int n = Mth.ceil(reach);
        float heave = ramp(age, 4, TerraScene.EMERGE + 6) * (1 - ramp(after, 0, 3));
        for (int i = -n; i <= n; i++) {
            for (int j = -n; j <= n; j++) {
                float d = Mth.sqrt(i * i + j * j), luck = rnd(i * 53 + j * 7, 2);
                if (d > reach || d < .5f) {
                    continue;
                }
                Vector3f axis = new Vector3f(j / d, 0, -i / d);
                if (heave > .02f && d < 3.6f * s.getSize() && d > 1.4f && luck < .8f) {
                    torn(ps, b, land, i, j, heave * (.25f + .7f * luck) * (1.2f - d / (4.2f * s.getSize())), new Quaternionf().rotationAxis(heave * (.25f + .4f * luck), axis.x, 0, axis.z), .985f, light);
                }
                float since = after - d * .75f, left = 1.15f - .75f * d / reach;
                if (since > 0) {
                    float up = since < 11 ? Mth.sin(since / 11 * Mth.PI) : 0, rest = Math.min(1, since / 9) * (1 - end) * (luck < .55f ? 1 : 0);
                    float lift = 2.6f * left * up * (.3f + .8f * luck) + rest * (.12f + .8f * luck * left);
                    if (lift > .015f) {
                        torn(ps, b, land, i, j, lift, new Quaternionf().rotationAxis(1.1f * up * left * luck + rest * (.2f + .7f * luck), axis.x, 0, axis.z), .985f, light);
                    }
                    if (luck < .75f) {
                        cracked(ps, b, land, i, j, luck < .5f, .85f * (1 - end), light);
                    }
                } else if (after < 0 && rnd(i * 53 + j * 7, 3) > d / reach) {
                    cracked(ps, b, land, i, j, d < 3, .8f * ramp(age, d * 1.6f, d * 1.6f + 5), light);
                }
            }
        }
        if (after > 0 && after < 16) {
            float t = after / 16;
            BossMesh.pool(BossMesh.light(b, BossMesh.RING), ps.last(), 0, .3f, 0, reach * 2.6f * (1 - (1 - t) * (1 - t)), 0, BossMesh.glow(0xFFD890, .9f * (1 - t)), FULL);
            BossMesh.pool(BossMesh.light(b, BossMesh.RING), ps.last(), 0, .2f, 0, reach * 1.7f * (1 - (1 - t) * (1 - t)), 1, BossMesh.glow(HOT, .7f * (1 - t)), FULL);
            glow(ps, b, view, new Vector3f(0, 1.4f, 0), reach * 1.9f, 0xFFC070, .95f * (1 - ramp(after, 0, 7)));
        }
        for (int i = 0; i < 110; i++) {
            float a = i * 2.4f;
            if (after > 0) {
                float t = (after - 1 - 3 * rnd(i, 1)) / (18 + 8 * rnd(i, 2)), o = reach * (.25f + .95f * (1 - (1 - Mth.clamp(t, 0, 1)) * (1 - Mth.clamp(t, 0, 1))) * (.75f + .35f * rnd(i, 3)));
                dust(ps, b, view, new Vector3f(Mth.cos(a) * o, .7f + 1.7f * Mth.clamp(t, 0, 1) * rnd(i, 4), Mth.sin(a) * o), 1.2f + 1.3f * rnd(i, 7), t, .85f, DUST, light);
            } else if (age > 8 && i < 22) {
                float t = (age * .05f + rnd(i, 5)) % 1, o = (1.8f + 2.2f * rnd(i, 6) + t) * s.getSize();
                dust(ps, b, view, new Vector3f(Mth.cos(a) * o, .4f + 1.8f * t, Mth.sin(a) * o), 1.3f, t, .7f * ramp(age, 8, 14) * (1 - ramp(age, 40, 50)), DUST, light);
            }
        }
    }

    // ---------------------------------------------------------------- the hand

    private static void hand(TerraScene s, float age, float after, float size, Vector3f face, PoseStack ps, MultiBufferSource b, View view, int light) {
        // Out of the ground fingers first, up, over, a breath, and down
        float out = ramp(age, TerraScene.EMERGE - 8, TerraScene.RISEN - 10), climb = ramp(age, 24, TerraScene.RISEN + 2), fall = Mth.clamp((age - TerraScene.HANG) / (TerraScene.SLAM - TerraScene.HANG), 0, 1);
        if (out <= 0) {
            return;
        }
        float breath = ramp(age, TerraScene.RISEN, TerraScene.HANG), high = TerraScene.HAND_HEIGHT;
        float y = (Mth.lerp(out, -7.5f, 3.2f) * (1 - climb) + climb * high) * size + breath * 1.1f * size;
        fall = fall * fall * fall;
        float flat = 1.0f * size;
        y = Mth.lerp(fall, y, flat);
        float over = ramp(age, 27, TerraScene.RISEN + 1) * Mth.HALF_PI - breath * .38f * (1 - fall);
        if (after > 0) {
            // It sinks into the hole it made
            y -= .5f * size * ramp(after, 0, 2) - .12f * Mth.sin(after * 2.2f) * Math.max(0, 1 - after / 6);
        }
        ps.pushPose();
        ps.translate(0, y, 0);
        ps.mulPose(basis(new Vector3f(0, 1, 0), face));
        ps.mulPose(new Quaternionf().rotationX(over).rotateZ(.10f * Mth.sin(age * .07f) * (1 - fall)));
        ps.scale(size, size, size);
        // Its fingers: half shut as it comes, wide open over its prey, flat on the ground
        float shut = (1 - ramp(age, 16, 40)) * .55f + .05f * Mth.sin(age * .12f) * (1 - fall) - .28f * breath * (1 - fall) - .1f * fall, spread = .7f + .55f * breath;
        float gone = age - TerraScene.CRUMBLE;
        float light1 = (.35f + .45f * breath + .12f * Mth.sin(age * .3f)) * (1 - ramp(gone, -8, 14)) + (after > 0 && after < 6 ? .4f * (1 - after / 6) : 0);
        int n = 0;
        for (Part p : PALM) {
            part(ps, b, p.rock, p.texture, p.at, new Quaternionf().rotationZ(p.spin), n++, age, gone, light);
        }
        for (Part p : GOLD_LINES) {
            float k = ramp(age, 26 + n % 5 * 2, 34 + n % 5 * 2) * (1 - ramp(gone, 0, 9));
            gold(ps, b, p.rock, p.at, new Quaternionf().rotationZ(p.spin).rotateY(p.at.z < 0 ? Mth.PI : 0), k, light1);
            n++;
        }
        for (int i = 0; i < 5; i++) {
            Finger f = FINGERS[i];
            ps.pushPose();
            ps.translate(f.base.x, f.base.y, f.base.z);
            ps.mulPose(new Quaternionf().rotationZ(-f.splay * (i == 4 ? .85f + .25f * spread : spread)));
            for (int j = 0; j < 3; j++) {
                ps.mulPose(new Quaternionf().rotationX(f.curl + shut * (1 + .35f * j) - (i == 4 ? shut * .5f : 0)));
                float len = f.long_[j];
                part(ps, b, f.knuckles[j], STONES[(i + j * 2 + 1) % 6], new Vector3f(0, .02f, 0), new Quaternionf(), 14 + i * 3 + j, age, gone, light);
                part(ps, b, f.bones[j], STONES[(i * 2 + j) % 6], new Vector3f(0, len * .5f, 0), new Quaternionf(), 15 + i * 3 + j, age, gone, light);
                float k = ramp(age, 28 + j * 3 + i, 36 + j * 3 + i) * (1 - ramp(gone, 0, 9)), deep = .43f - .04f * j;
                gold(ps, b, f.gold[j], new Vector3f(.05f * swing(i * 3 + j, 5), len * .5f, -deep), new Quaternionf().rotationZ(.14f * swing(i * 3 + j, 6)).rotateY(Mth.PI), k, light1);
                gold(ps, b, f.gold[j], new Vector3f(.05f * swing(i * 3 + j, 7), len * .5f, deep), new Quaternionf().rotationZ(.14f * swing(i * 3 + j, 8)), k * .9f, light1);
                ps.translate(0, len * .97f, 0);
            }
            ps.popPose();
        }
        // The wrist: stones still streaming up after it, fewer the further
        for (int i = 0; i < WRIST.length; i++) {
            float lag = i * (1.05f + .15f * climb), w = .18f * i * (1 - fall);
            Vector3f at = new Vector3f(w * Mth.sin(age * .09f + i * 1.3f), -2.55f - lag, w * Mth.cos(age * .07f + i * 1.7f) - lag * .1f * over);
            float shrink = 1 - .09f * i - (fall > .5f ? .06f * i : 0);
            part(ps, b, WRIST[i], STONES[(i * 2 + 1) % 6], at.mul(1, 1 - .25f * fall, 1), new Quaternionf().rotationY(i * 1.1f + age * .01f * i), 40 + i, age, gone, light, shrink);
        }
        ps.popPose();
        if (after < 0) {
            Vector3f palm = new Vector3f(0, y, 0);
            glow(ps, b, view, palm, 9 * size, GOLD, .22f * breath * (1 - fall) + .10f * climb);
            if (breath > 0) {
                // The place it will come down on
                BossMesh.pool(BossMesh.light(b, BossMesh.RING), ps.last(), 0, .1f, 0, TerraScene.slamRadius(size) * 2 * (1.05f - .1f * breath), 0, BossMesh.glow(HOT, .55f * breath), FULL);
            }
        }
    }

    private static void part(PoseStack ps, MultiBufferSource b, Rock rock, ResourceLocation tex, Vector3f at, Quaternionf turn, int n, float age, float gone, int light) {
        part(ps, b, rock, tex, at, turn, n, age, gone, light, 1);
    }

    /** One stone of the hand: flown in to its place as the hand comes, dropped from it at the end. */
    private static void part(PoseStack ps, MultiBufferSource b, Rock rock, ResourceLocation tex, Vector3f at, Quaternionf turn, int n, float age, float gone, int light, float size) {
        float from = 7 + 13 * rnd(n, 21), in = ramp(age, from, from + 11);
        if (in <= 0) {
            return;
        }
        Vector3f p = new Vector3f(at).add(swing(n, 22) * 4 * (1 - in), (rnd(n, 23) - .8f) * 5 * (1 - in), swing(n, 24) * 4 * (1 - in));
        Quaternionf q = new Quaternionf(turn);
        if (in < 1) {
            q.mul(tumble(n, (1 - in) * 2).slerp(new Quaternionf(), in));
        }
        float t = gone - 9 * rnd(n, 25);
        if (t > 0) {
            // Down is the way the palm faces, now
            p.z += .010f * t * t;
            p.x += swing(n, 26) * .035f * t;
            p.y += swing(n, 27) * .035f * t;
            q.mul(new Quaternionf().rotationXYZ(swing(n, 28) * .05f * t, swing(n, 29) * .05f * t, 0));
            size *= 1 - ramp(t, 9, 26);
        }
        stone(ps, b, rock, tex, p, q, size * (.35f + .65f * in), shade(.9f + .1f * rnd(n, 30)), light);
    }
}
