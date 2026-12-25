package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The Origami Dragon's shape: nothing but flat folds of paper. A body pleated like a paper lantern, that bends as it flies;
 * a long neck with a crest of cut paper; a head of a dozen folds, horned, whiskered; wings that are fans, each finger a
 * folded hem of gold and the paper between them pleated; four small legs; a tail that ends in a fan; and two saddles, one
 * behind the other. Worked out anew each frame from the points of its spine.
 */
final class OrigamiArt {
    /** What a fold shows: the paper's white face, its patterned face (the wings, the fans), or plain (hems, horns). */
    static final int PAPER = 0, PATTERN = 1, PLAIN = 2;

    private static final int WHITE = 0xFFFFFDF8, CREAM = 0xFFF1E8F6, SHADE = 0xFFDCCDEE, VIOLET = 0xFF8E6BD0, DEEP = 0xFF5B3D9E, GOLD = 0xFFFFD873, DARK_GOLD = 0xFFD9A441, ROSE = 0xFFE98BB4;

    /** One flat fold: its corners, where each is on its picture, its colour, which picture. */
    record Fold(Vector3f a, Vector3f b, Vector3f c, float ua, float va, float ub, float vb, float uc, float vc, int color, int face) {}

    /** Its spine from the skull back to the tip of the tail, and at each point which way is ahead, to its right and up. */
    record Spine(Vector3f[] at, Vector3f[] ahead, Vector3f[] right, Vector3f[] up) {}

    /** How it holds itself: how far its wings are up (radians, the arm then the hand), folded away (0 to 1), how wide its jaws are, its legs down (0 to 1), its age. */
    record Stance(float arm, float hand, float furled, float jaws, float legs, float age) {}

    /** Which point of the spine is between its shoulders. */
    static final int CHEST = 5;
    /** Where whoever rides it sits, from the chest: how far ahead, how high; the first, then the second. */
    static final float[][] SEATS = {{-.05f, .52f}, {-1.02f, .50f}};

    final List<Fold> folds = new ArrayList<>();
    final List<Fold> eyes = new ArrayList<>();
    private Spine s;

    private static Vector3f v(Vector3f a) {
        return new Vector3f(a);
    }

    /** {@code o}, and so far ahead, to the right, up. */
    private static Vector3f at(Vector3f o, Vector3f f, Vector3f r, Vector3f u, float ahead, float right, float up) {
        return new Vector3f(o.x + f.x * ahead + r.x * right + u.x * up, o.y + f.y * ahead + r.y * right + u.y * up, o.z + f.z * ahead + r.z * right + u.z * up);
    }

    private void fold(Vector3f a, Vector3f b, Vector3f c, int color, int face) {
        // Half a square of the paper each, by turns the one and the other
        boolean first = folds.size() % 2 == 0;
        folds.add(new Fold(a, b, c, 0, 0, 1, first ? 0 : 1, first ? 1 : 0, 1, color, face));
    }

    private void cut(Vector3f a, Vector3f b, Vector3f c, float ua, float va, float ub, float vb, float uc, float vc, int color) {
        folds.add(new Fold(a, b, c, ua, va, ub, vb, uc, vc, color, PATTERN));
    }

    private void quad(Vector3f a, Vector3f b, Vector3f c, Vector3f d, int color, int face) {
        fold(a, b, c, color, face);
        fold(a, c, d, color, face);
    }

    /** A strip of paper folded over an edge from {@code a} to {@code b}: {@code wide} at first, a point at last. */
    private void hem(Vector3f a, Vector3f b, Vector3f up, float wide, int color) {
        Vector3f d = v(b).sub(a), side = v(d).cross(up);
        if (side.lengthSquared() < 1.0E-8f) {
            return;
        }
        side.normalize(wide * .5f);
        Vector3f top = v(a).add(v(up).mul(wide * .55f)), l = v(a).add(side), r = v(a).sub(side);
        fold(l, top, b, color, PLAIN);
        fold(top, r, b, shade(color, .86f), PLAIN);
        fold(r, l, b, shade(color, .7f), PLAIN);
    }

    static int shade(int c, float k) {
        return c & 0xFF000000 | Math.round((c >> 16 & 255) * k) << 16 | Math.round((c >> 8 & 255) * k) << 8 | Math.round((c & 255) * k);
    }

    void build(Spine spine, Stance p) {
        folds.clear();
        eyes.clear();
        s = spine;
        head(p);
        body();
        wings(p);
        legs(p);
        tail(p);
        saddles();
    }

    // ---------------------------------------------------------------- the body

    /** How wide and how high it is at point {@code i}. */
    private float[] girth(int i) {
        int n = s.at.length;
        if (i < CHEST) {
            float t = (float) i / CHEST;
            return new float[]{.17f + .20f * t * t, .21f + .21f * t * t};
        }
        float t = (float) (i - CHEST) / (n - 1 - CHEST), full = Mth.sin(Math.min(1, .52f + t * 1.35f) * Mth.PI * .5f);
        float k = (float) Math.pow(1 - t, 1.15);
        return new float[]{(.42f * full + .05f) * k + .03f, (.44f * full + .04f) * k + .03f};
    }

    private void body() {
        int n = s.at.length;
        // A ring at each point and one between each two, drawn in: pleats, as a paper lantern has
        int m = n * 2 - 1;
        Vector3f[][] ring = new Vector3f[m][];
        for (int j = 0; j < m; j++) {
            int i = j / 2;
            boolean in = j % 2 == 1;
            float[] g = girth(i);
            Vector3f o = v(s.at[i]), f = v(s.ahead[i]), r = v(s.right[i]), u = v(s.up[i]);
            if (in) {
                float[] h = girth(i + 1);
                g = new float[]{(g[0] + h[0]) * .5f * .84f, (g[1] + h[1]) * .5f * .84f};
                o.lerp(s.at[i + 1], .5f);
                r.lerp(s.right[i + 1], .5f).normalize();
                u.lerp(s.up[i + 1], .5f).normalize();
            }
            // Six corners: the ridge of its back, the shoulders, the flanks, the belly
            ring[j] = new Vector3f[]{at(o, f, r, u, 0, 0, g[1]), at(o, f, r, u, 0, g[0] * .78f, g[1] * .42f), at(o, f, r, u, 0, g[0] * .86f, -g[1] * .36f), at(o, f, r, u, 0, 0, -g[1] * .82f),
                    at(o, f, r, u, 0, -g[0] * .86f, -g[1] * .36f), at(o, f, r, u, 0, -g[0] * .78f, g[1] * .42f)};
        }
        int[] tint = {WHITE, CREAM, VIOLET, VIOLET, CREAM, WHITE};
        for (int j = 0; j + 1 < m; j++) {
            for (int k = 0; k < 6; k++) {
                int l = (k + 1) % 6, c = j % 2 == 0 ? tint[k] : shade(tint[k], .90f);
                quad(ring[j][k], ring[j][l], ring[j + 1][l], ring[j + 1][k], c, PAPER);
            }
        }
        // The crest: cut paper standing along the neck, then small fins of gold down to the tail
        for (int i = 0; i < n - 3; i++) {
            float[] g = girth(i);
            boolean neck = i < CHEST - 1;
            if (!neck && i % 2 == 0 || i >= CHEST - 1 && i <= CHEST + 4) {
                continue;
            }
            float tall = neck ? .36f - .04f * i : .26f * (1 - (float) i / n) + .05f, back = neck ? .34f : tall * .9f;
            Vector3f root = at(s.at[i], s.ahead[i], s.right[i], s.up[i], .10f, 0, g[1] * .9f), end = at(s.at[i], s.ahead[i], s.right[i], s.up[i], -.24f, 0, g[1] * .85f), tip = at(s.at[i], s.ahead[i], s.right[i], s.up[i], -back, 0, g[1] + tall);
            if (neck) {
                // Two leaves, one each side, open a little
                for (int k = -1; k <= 1; k += 2) {
                    Vector3f open = v(tip).add(v(s.right[i]).mul(k * .13f));
                    fold(root, end, open, k < 0 ? ROSE : VIOLET, PLAIN);
                    fold(root, open, v(open).lerp(root, .25f).add(v(s.up[i]).mul(.05f)), GOLD, PLAIN);
                }
            } else {
                fold(root, end, tip, GOLD, PLAIN);
            }
        }
    }

    // ---------------------------------------------------------------- the head

    private void head(Stance p) {
        Vector3f o = s.at[0], f = s.ahead[0], r = s.right[0], u = s.up[0];
        float open = p.jaws;
        Vector3f nape = at(o, f, r, u, -.08f, 0, .21f), brow = at(o, f, r, u, .24f, 0, .27f), stop = at(o, f, r, u, .46f, 0, .13f), nose = at(o, f, r, u, 1.02f, 0, .10f), lip = at(o, f, r, u, 1.06f, 0, -.05f), palate = at(o, f, r, u, .30f, 0, -.05f);
        Vector3f chin = at(o, f, r, u, .90f - .22f * open, 0, -.13f - .42f * open), throat = at(o, f, r, u, 0, 0, -.18f), beard = at(o, f, r, u, .50f - .22f * open, 0, -.30f - .30f * open);
        for (int k = -1; k <= 1; k += 2) {
            Vector3f cheek = at(o, f, r, u, .14f, k * .27f, .04f), jaw = at(o, f, r, u, .06f, k * .19f, -.13f), socket = at(o, f, r, u, .36f, k * .20f, .15f), muzzle = at(o, f, r, u, .62f, k * .13f, .03f), nostril = at(o, f, r, u, .96f, k * .11f, .06f);
            Vector3f corner = at(o, f, r, u, .20f, k * .20f, -.06f), under = at(o, f, r, u, .56f - .12f * open, k * .13f, -.12f - .26f * open);
            // The skull, the brow over the eye, the long muzzle folded along its middle
            fold(nape, brow, cheek, WHITE, PAPER);
            fold(brow, socket, cheek, CREAM, PAPER);
            fold(brow, stop, socket, WHITE, PAPER);
            fold(stop, muzzle, socket, SHADE, PAPER);
            fold(stop, nose, muzzle, WHITE, PAPER);
            fold(nose, nostril, muzzle, CREAM, PAPER);
            fold(nostril, lip, muzzle, SHADE, PAPER);
            fold(nose, lip, nostril, GOLD, PLAIN);
            fold(socket, muzzle, cheek, CREAM, PAPER);
            fold(cheek, muzzle, corner, SHADE, PAPER);
            fold(muzzle, lip, corner, SHADE, PAPER);
            fold(corner, lip, palate, ROSE, PLAIN);
            fold(cheek, corner, jaw, VIOLET, PAPER);
            // The lower jaw, and a beard of paper
            fold(jaw, corner, under, VIOLET, PAPER);
            fold(corner, chin, under, ROSE, PLAIN);
            fold(jaw, under, throat, DEEP, PAPER);
            fold(under, chin, throat, VIOLET, PAPER);
            fold(under, beard, chin, GOLD, PLAIN);
            // Teeth: three small white folds
            for (int i = 0; i < 3; i++) {
                float at0 = .50f + .17f * i;
                fold(at(o, f, r, u, at0, k * (.135f - .012f * i), -.01f), at(o, f, r, u, at0 + .09f, k * (.125f - .012f * i), -.01f), at(o, f, r, u, at0 + .05f, k * (.12f - .012f * i), -.10f), 0xFFFFFFFF, PLAIN);
            }
            // Horns, folded twice, sweeping back; an ear of pleats under each
            Vector3f h0 = at(o, f, r, u, .10f, k * .12f, .22f), h1 = at(o, f, r, u, -.34f, k * .27f, .50f), h2 = at(o, f, r, u, -.82f, k * .30f, .58f), h3 = at(o, f, r, u, -1.12f, k * .22f, .80f);
            horn(h0, h1, .15f, .11f, u);
            horn(h1, h2, .11f, .065f, u);
            hem(h2, h3, u, .075f, GOLD);
            hem(h1, at(o, f, r, u, -.52f, k * .46f, .74f), u, .07f, DARK_GOLD);
            Vector3f e0 = at(o, f, r, u, .04f, k * .25f, .08f), last = null;
            for (int i = 0; i < 4; i++) {
                Vector3f rib = at(o, f, r, u, -.34f - .05f * i, k * (.62f - .07f * i), .26f - .19f * i);
                if (last != null) {
                    Vector3f valley = v(last).lerp(rib, .5f).lerp(e0, .26f);
                    fold(e0, last, valley, i % 2 == 0 ? VIOLET : ROSE, PLAIN);
                    fold(e0, valley, rib, i % 2 == 0 ? DEEP : VIOLET, PLAIN);
                }
                last = rib;
            }
            // Whiskers: long thin ribbons, on the wind
            Vector3f w0 = at(o, f, r, u, .90f, k * .12f, .05f);
            for (int i = 0; i < 6; i++) {
                float t = (i + 1) / 6f, wave = Mth.sin(p.age * .16f - t * 4 + k) * .14f * t;
                Vector3f w1 = at(o, f, r, u, .90f - 1.35f * t * t - .05f * t, k * (.12f + .62f * t - .18f * t * t), .05f - .30f * t + .34f * t * t + wave);
                Vector3f wide = v(u).mul(.028f * (1.1f - t));
                quad(v(w0).add(wide), v(w0).sub(wide), v(w1).sub(wide), v(w1).add(wide), GOLD, PLAIN);
                w0 = w1;
            }
            // Its eye
            Vector3f c = at(o, f, r, u, .325f, k * .240f, .112f);
            eyes.add(new Fold(at(c, f, r, u, .15f, k * -.045f, .015f), at(c, f, r, u, -.12f, k * .040f, .085f), at(c, f, r, u, -.08f, k * .035f, -.055f), 0, 0, 1, 0, 1, 1, 0xFFFFFFFF, PLAIN));
        }
    }

    /** A length of horn, three-sided, {@code r0} thick to {@code r1}. */
    private void horn(Vector3f a, Vector3f b, float r0, float r1, Vector3f up) {
        Vector3f d = v(b).sub(a).normalize(), side = v(d).cross(up).normalize(), over = v(side).cross(d);
        Vector3f[] p = new Vector3f[3], q = new Vector3f[3];
        for (int i = 0; i < 3; i++) {
            float an = i * Mth.TWO_PI / 3 + Mth.HALF_PI;
            Vector3f way = v(side).mul(Mth.cos(an)).add(v(over).mul(Mth.sin(an)));
            p[i] = v(way).mul(r0 * .6f).add(a);
            q[i] = way.mul(r1 * .6f).add(b);
        }
        for (int i = 0; i < 3; i++) {
            quad(p[i], p[(i + 1) % 3], q[(i + 1) % 3], q[i], i == 0 ? GOLD : i == 1 ? DARK_GOLD : shade(GOLD, .9f), PLAIN);
        }
    }

    // ---------------------------------------------------------------- the wings

    private void wings(Stance p) {
        Vector3f o = s.at[CHEST], f = s.ahead[CHEST], r = s.right[CHEST], u = s.up[CHEST];
        float fur = p.furled;
        for (int k = -1; k <= 1; k += 2) {
            Vector3f shoulder = at(o, f, r, u, .22f, k * .30f, .26f), hip = at(s.at[CHEST + 3], s.ahead[CHEST + 3], s.right[CHEST + 3], s.up[CHEST + 3], .1f, k * .34f, .12f);
            // Which way the arm goes, and the hand: out and beating; folded, back along its flanks
            Vector3f arm = dir(f, r, u, k, Mth.lerp(fur, .16f, -.35f), Mth.lerp(fur, Mth.cos(p.arm), .34f), Mth.lerp(fur, Mth.sin(p.arm), .82f));
            Vector3f hand = dir(f, r, u, k, Mth.lerp(fur, -.10f, -.98f), Mth.lerp(fur, Mth.cos(p.hand), .16f), Mth.lerp(fur, Mth.sin(p.hand), -.10f));
            // Which way its paper hangs from them
            Vector3f back = dir(f, r, u, k, -1, Mth.lerp(fur, .06f, -.05f), Mth.lerp(fur, -.05f, -.42f));
            float reach = Mth.lerp(fur, 1, .74f);
            Vector3f wrist = v(shoulder).add(v(arm).mul(1.95f * reach)), over = v(hand).cross(back).normalize(k);
            // Five fingers from the wrist, each a hem of gold; between them the paper dips
            float[][] tips = {{3.35f, .25f}, {3.05f, 1.35f}, {2.25f, 2.25f}, {1.25f, 2.75f}, {.25f, 2.75f}};
            Vector3f[] tip = new Vector3f[tips.length];
            for (int i = 0; i < tips.length; i++) {
                tip[i] = v(wrist).add(v(hand).mul(tips[i][0] * reach)).add(v(back).mul(tips[i][1] * Mth.lerp(fur, 1, .62f)));
            }
            for (int i = 0; i + 1 < tip.length; i++) {
                Vector3f dip = v(tip[i]).lerp(tip[i + 1], .5f).lerp(wrist, .20f).add(v(over).mul(-.20f * (1 - .5f * fur)));
                Vector3f mid = v(wrist).lerp(dip, .5f).add(v(over).mul(-.06f));
                float u0 = i * .5f, u1 = u0 + .25f, u2 = u0 + .5f;
                // From the wrist out: a pleat down, a pleat up
                cut(wrist, tip[i], mid, u0, 0, u0, 1.5f, u1, .75f, WHITE);
                cut(tip[i], dip, mid, u0, 1.5f, u1, 1.4f, u1, .75f, WHITE);
                cut(wrist, mid, tip[i + 1], u0, 0, u1, .75f, u2, 1.5f, 0xFFD9CBEE);
                cut(mid, dip, tip[i + 1], u1, .75f, u1, 1.4f, u2, 1.5f, 0xFFD9CBEE);
                // Its edge, cut
                hem(v(tip[i]).lerp(dip, .5f), dip, over, .035f, DARK_GOLD);
            }
            // Between the arm and the flank
            Vector3f last = tip[tip.length - 1], near = v(hip).lerp(last, .45f).add(v(over).mul(-.16f)).lerp(shoulder, .10f);
            cut(shoulder, wrist, last, 0, 0, .9f, 0, .9f, 1.4f, WHITE);
            cut(shoulder, last, near, 0, 0, .9f, 1.4f, .45f, 1.2f, 0xFFD9CBEE);
            cut(shoulder, near, hip, 0, 0, .45f, 1.2f, 0, 1.0f, WHITE);
            // The arm itself, folded paper; the fingers
            limb(shoulder, wrist, over, .17f, .11f, WHITE);
            for (int i = 0; i < tip.length; i++) {
                hem(v(wrist).add(v(over).mul(.01f)), tip[i], over, i == 0 ? .13f : .075f, i == 0 ? WHITE : GOLD);
            }
            // A claw at the wrist
            hem(wrist, v(wrist).add(v(arm).mul(.18f)).add(v(back).mul(-.34f)).add(v(over).mul(.12f)), over, .10f, GOLD);
        }
    }

    private static Vector3f dir(Vector3f f, Vector3f r, Vector3f u, int k, float ahead, float out, float up) {
        return new Vector3f(f).mul(ahead).add(new Vector3f(r).mul(k * out)).add(new Vector3f(u).mul(up)).normalize();
    }

    /** A limb of folded paper, four-sided, from {@code a} to {@code b}. */
    private void limb(Vector3f a, Vector3f b, Vector3f up, float r0, float r1, int color) {
        Vector3f d = v(b).sub(a).normalize(), side = v(d).cross(up).normalize(), over = v(side).cross(d);
        Vector3f[] p = {v(over).mul(r0 * .6f).add(a), v(side).mul(r0 * .5f).add(a), v(over).mul(-r0 * .6f).add(a), v(side).mul(-r0 * .5f).add(a)};
        Vector3f[] q = {v(over).mul(r1 * .6f).add(b), v(side).mul(r1 * .5f).add(b), v(over).mul(-r1 * .6f).add(b), v(side).mul(-r1 * .5f).add(b)};
        for (int i = 0; i < 4; i++) {
            quad(p[i], p[(i + 1) % 4], q[(i + 1) % 4], q[i], i == 0 || i == 3 ? color : shade(color, .84f), PAPER);
        }
    }

    // ---------------------------------------------------------------- legs, tail, saddles

    private void legs(Stance p) {
        int[] where = {CHEST, CHEST + 4};
        for (int j = 0; j < 2; j++) {
            int i = Math.min(where[j], s.at.length - 2);
            Vector3f o = s.at[i], f = s.ahead[i], r = s.right[i], u = s.up[i];
            for (int k = -1; k <= 1; k += 2) {
                float down = p.legs, step = .05f * Mth.sin(p.age * .11f + j * 2 + k);
                Vector3f hip = at(o, f, r, u, .05f, k * .30f, -.12f), knee = at(o, f, r, u, Mth.lerp(down, -.38f, j == 0 ? .16f : -.26f), k * .46f, Mth.lerp(down, -.26f + step, -.44f)),
                        foot = at(o, f, r, u, Mth.lerp(down, -.86f, j == 0 ? .02f : -.04f), k * .42f, Mth.lerp(down, -.30f + step * 2, -.92f));
                limb(hip, knee, u, .24f, .14f, CREAM);
                limb(knee, foot, u, .13f, .08f, WHITE);
                for (int c = -1; c <= 1; c++) {
                    hem(foot, at(foot, f, r, u, Mth.lerp(down, -.16f, .22f), c * .10f, Mth.lerp(down, -.12f, -.05f)), u, .065f, GOLD);
                }
            }
        }
    }

    /** Its end: a fan of five pleats, upright, and two smaller ones aside. */
    private void tail(Stance p) {
        int n = s.at.length - 1;
        Vector3f o = s.at[n], f = s.ahead[n], r = s.right[n], u = s.up[n], root = at(o, f, r, u, .28f, 0, 0);
        for (int way = 0; way < 2; way++) {
            Vector3f side = way == 0 ? u : r;
            Vector3f other = way == 0 ? r : u;
            int leaves = way == 0 ? 7 : 5;
            float spread = way == 0 ? .95f : .75f, far = way == 0 ? 1.15f : .85f;
            Vector3f last = null;
            for (int i = 0; i < leaves; i++) {
                float a = (i / (leaves - 1f) * 2 - 1) * spread, long1 = far * (1 - .30f * Math.abs(a)) * (1 + .05f * Mth.sin(p.age * .2f + i));
                Vector3f tip = v(root).add(v(f).mul(-long1 * Mth.cos(a))).add(v(side).mul(long1 * Mth.sin(a)));
                if (last != null) {
                    Vector3f dip = v(last).lerp(tip, .5f).lerp(root, .16f).add(v(other).mul(.09f));
                    float u0 = i * .5f;
                    cut(root, last, dip, u0, 0, u0, 1, u0 + .25f, .9f, WHITE);
                    cut(root, dip, tip, u0, 0, u0 + .25f, .9f, u0 + .5f, 1, 0xFFD9CBEE);
                }
                hem(root, tip, other, .045f, GOLD);
                last = tip;
            }
        }
    }

    /** Two seats of folded violet, hemmed with gold, on its back between the wings and behind them. */
    private void saddles() {
        for (float[] seat : SEATS) {
            int i = seat[0] > -.5f ? CHEST : CHEST + 2;
            Vector3f o = v(s.at[CHEST]).add(v(s.ahead[CHEST]).mul(seat[0])), f = s.ahead[i], r = s.right[i], u = s.up[i];
            if (i != CHEST) {
                // On the back as it bends
                o = v(s.at[i]);
            }
            float h = .43f;
            Vector3f[] front = {at(o, f, r, u, .30f, -.34f, h - .22f), at(o, f, r, u, .34f, 0, h + .16f), at(o, f, r, u, .30f, .34f, h - .22f)};
            Vector3f[] mid = {at(o, f, r, u, 0, -.40f, h - .20f), at(o, f, r, u, 0, 0, h + .02f), at(o, f, r, u, 0, .40f, h - .20f)};
            Vector3f[] end = {at(o, f, r, u, -.32f, -.34f, h - .22f), at(o, f, r, u, -.38f, 0, h + .24f), at(o, f, r, u, -.32f, .34f, h - .22f)};
            for (int k = 0; k < 2; k++) {
                quad(front[k], front[k + 1], mid[k + 1], mid[k], k == 0 ? VIOLET : DEEP, PLAIN);
                quad(mid[k], mid[k + 1], end[k + 1], end[k], k == 0 ? DEEP : VIOLET, PLAIN);
                hem(front[k == 0 ? 0 : 2], front[1], u, .06f, GOLD);
                hem(end[k == 0 ? 0 : 2], end[1], u, .07f, GOLD);
            }
        }
    }

    // ---------------------------------------------------------------- drawn

    /** One fold, lit as the flat thing it is: a quad whose last corner is doubled. */
    static void emit(VertexConsumer c, PoseStack.Pose pose, Fold f, Vector3f a, Vector3f b, Vector3f e, int light) {
        float x1 = b.x - a.x, y1 = b.y - a.y, z1 = b.z - a.z, x2 = e.x - a.x, y2 = e.y - a.y, z2 = e.z - a.z;
        float nx = y1 * z2 - z1 * y2, ny = z1 * x2 - x1 * z2, nz = x1 * y2 - y1 * x2, len = Mth.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1.0E-7f) {
            return;
        }
        // Seen from either side it catches the light from above
        float k = (ny < 0 ? -1 : 1) / len;
        nx *= k;
        ny *= k;
        nz *= k;
        RenderHelper.vertex(c, pose, a.x, a.y, a.z, f.ua, f.va, f.color, light, nx, ny, nz);
        RenderHelper.vertex(c, pose, b.x, b.y, b.z, f.ub, f.vb, f.color, light, nx, ny, nz);
        RenderHelper.vertex(c, pose, e.x, e.y, e.z, f.uc, f.vc, f.color, light, nx, ny, nz);
        RenderHelper.vertex(c, pose, e.x, e.y, e.z, f.uc, f.vc, f.color, light, nx, ny, nz);
    }

    /**
     * A spine: the neck from its chest (the origin) up to its skull, for a dragon whose head points {@code f} with {@code u} over it; then
     * {@code behind}, the way it came, down to the tail.
     */
    static Spine spine(Vector3f f, Vector3f u, List<Vector3f> behind, float nod, float age) {
        float[][] neck = {{1.98f, .98f}, {1.66f, .86f}, {1.30f, .62f}, {.90f, .34f}, {.45f, .11f}, {0, 0}};
        int n = neck.length + behind.size();
        Vector3f[] at = new Vector3f[n], ahead = new Vector3f[n], right = new Vector3f[n], up = new Vector3f[n];
        for (int i = 0; i < neck.length; i++) {
            float t = 1 - i / 5f;
            at[i] = new Vector3f(f).mul(neck[i][0] + .10f * nod * t).add(new Vector3f(u).mul(neck[i][1] * (1 - .55f * nod) + .05f * t * Mth.sin(age * .07f + i * .5f)));
        }
        for (int i = 0; i < behind.size(); i++) {
            at[neck.length + i] = new Vector3f(behind.get(i));
        }
        Vector3f side = new Vector3f(f).cross(u).normalize();
        for (int i = 0; i < n; i++) {
            Vector3f d = new Vector3f(at[Math.max(0, i - 1)]).sub(at[Math.min(n - 1, i + 1)]);
            // Its head looks ahead, whatever its neck does
            ahead[i] = i == 0 ? new Vector3f(f) : d.lengthSquared() < 1.0E-8f ? new Vector3f(f) : d.normalize();
            Vector3f r = new Vector3f(ahead[i]).cross(i <= CHEST ? u : new Vector3f(0, 1, 0));
            right[i] = r.lengthSquared() < .02f ? new Vector3f(side) : r.normalize();
            side = right[i];
            up[i] = new Vector3f(right[i]).cross(ahead[i]).normalize();
        }
        return new Spine(at, ahead, right, up);
    }
}
