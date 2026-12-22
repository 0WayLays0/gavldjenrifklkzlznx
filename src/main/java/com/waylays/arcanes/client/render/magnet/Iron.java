package com.waylays.arcanes.client.render.magnet;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.steam.Metal;
import com.waylays.arcanes.client.render.steam.Piece;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** The iron Magnetomancy moves: plates, girders, scrap, splinters, links of chain, each made once (tools/magnet_assets.py paints them). */
final class Iron {
    /** Riveted steel; rusted beams; torn and scratched iron; the red of what is magnetised, that glows from within. */
    static final Metal PLATE = own("plate"), GIRDER = own("girder"), SCRAP = own("scrap"), CORE = own("core");
    static final Metal STEEL = Metal.plain(0xFF9AA0AC), DARK = Metal.plain(0xFF565560), RUST = Metal.plain(0xFF8C5236);

    private static Piece[] scrap, splinters, plates;
    private static Piece girder, link, stake, wall;

    private Iron() {}

    private static Metal own(String name) {
        return new Metal(ArcanesOublies.id("textures/entity/magnet/" + name + ".png"), 0xFFFFFFFF);
    }

    static ResourceLocation tex(String name) {
        return ArcanesOublies.id("textures/entity/magnet/" + name + ".png");
    }

    private static Vector3f v(float x, float y, float z) {
        return new Vector3f(x, y, z);
    }

    /** A plate {@code w} by {@code h}, {@code t} thick, facing Z: its face standing out of a thinner edge, a rivet at each corner. */
    static Piece plate(float w, float h, float t) {
        return Piece.of(p -> plate(p, w, h, t));
    }

    static void plate(Piece p, float w, float h, float t) {
        float rim = Math.min(w, h) * .11f, r = Math.min(.03f, Math.min(w, h) * .055f);
        p.box(DARK, 0, 0, 0, w * .5f, h * .5f, t * .32f);
        p.box(PLATE, 0, 0, 0, w * .5f - rim, h * .5f - rim, t * .5f);
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                for (int sz = -1; sz <= 1; sz += 2) {
                    p.box(STEEL, sx * (w * .5f - rim * .5f), sy * (h * .5f - rim * .5f), sz * t * .32f, r, r, t * .12f);
                }
            }
        }
    }

    /** A block's plate of the Iron Wall, facing Z. */
    static Piece wall() {
        if (wall == null) {
            wall = Piece.of(p -> {
                plate(p, 1, 1, .36f);
                // A brace across it, as the block has
                p.box(STEEL, 0, 0, 0, .5f, .055f, .19f);
            });
        }
        return wall;
    }

    /** Loose plates of three sizes. */
    static Piece plate(int i) {
        if (plates == null) {
            plates = new Piece[]{plate(.46f, .34f, .07f), plate(.32f, .5f, .06f), plate(.3f, .3f, .08f)};
        }
        return plates[Math.floorMod(i, plates.length)];
    }

    /** A length of rusted beam, two blocks long along Y. */
    static Piece girder() {
        if (girder == null) {
            girder = Piece.of(p -> {
                p.box(GIRDER, 0, 0, 0, .03f, 1, .17f);
                for (int s = -1; s <= 1; s += 2) {
                    p.box(GIRDER, 0, 0, s * .19f, .17f, 1, .03f);
                    for (int k = -3; k <= 3; k++) {
                        p.box(RUST, .09f, k * .29f, s * .222f, .02f, .02f, .012f);
                        p.box(RUST, -.09f, k * .29f, s * .222f, .02f, .02f, .012f);
                    }
                }
                // Stiffeners
                for (int k = -1; k <= 1; k++) {
                    p.box(GIRDER, 0, k * .62f, 0, .14f, .02f, .17f);
                }
            });
        }
        return girder;
    }

    /** Scrap: a nut, a torn plate, a piece of pipe, a broken wheel, a bent bar, a bolt. */
    static Piece scrap(int i) {
        if (scrap == null) {
            scrap = new Piece[]{
                    Piece.of(p -> {
                        // A nut: six flats, a hole
                        p.ps.mulPose(Axis.XP.rotation(Mth.HALF_PI));
                        p.turned(DARK, 6, 6, .085f, -.07f, .19f, -.07f, .19f, .07f, .085f, .07f);
                        p.turned(SCRAP, 12, 2, .085f, .07f, .085f, -.07f);
                    }),
                    Piece.of(p -> {
                        p.box(PLATE, 0, .06f, 0, .17f, .15f, .02f);
                        p.ps.translate(0, -.1f, 0);
                        p.ps.mulPose(Axis.XP.rotation(.8f));
                        p.box(SCRAP, 0, -.08f, 0, .14f, .1f, .018f);
                    }),
                    Piece.of(p -> {
                        p.turned(RUST, 12, 3, .06f, -.2f, .085f, -.2f, .085f, .17f, .115f, .17f, .115f, .23f, .06f, .23f, .06f, -.2f);
                    }),
                    Piece.of(p -> {
                        p.wheel(SCRAP, .17f, .04f, 10, .03f, .11f, .06f, 4);
                    }),
                    Piece.of(p -> {
                        p.pipe(DARK, 1, null, new float[]{.035f, .035f, .035f, .035f, .03f}, v(-.2f, -.12f, 0), v(-.05f, -.06f, .02f), v(.02f, .05f, .02f), v(.03f, .14f, 0), v(0, .24f, -.03f));
                    }),
                    Piece.of(p -> {
                        p.turned(STEEL, 6, 6, 0, .16f, .09f, .16f, .09f, .1f, .04f, .1f);
                        p.turned(SCRAP, 10, 2, .04f, .1f, .04f, -.2f, .03f, -.22f, 0, -.22f);
                    })};
        }
        return scrap[Math.floorMod(i, scrap.length)];
    }

    /** A splinter of iron along Z, its point ahead. */
    static Piece splinter(int i) {
        if (splinters == null) {
            splinters = new Piece[]{
                    Piece.of(p -> p.wire(SCRAP, 4, .35f, v(0, 1, 0), new float[]{.012f, .055f, .04f, .001f}, v(.01f, 0, -.16f), v(0, .01f, -.08f), v(0, 0, .06f), v(-.01f, 0, .26f))),
                    Piece.of(p -> p.wire(STEEL, 3, .5f, v(0, 1, 0), new float[]{.03f, .045f, .001f}, v(0, 0, -.12f), v(0, 0, -.02f), v(.01f, .01f, .2f))),
                    Piece.of(p -> p.wire(DARK, 5, .3f, v(1, 0, 0), new float[]{.02f, .07f, .05f, .001f}, v(0, 0, -.1f), v(.01f, 0, -.05f), v(0, 0, .05f), v(.03f, 0, .17f)))};
        }
        return splinters[Math.floorMod(i, splinters.length)];
    }

    /** How far one link of chain is from the next. */
    static final float LINK = .17f;

    /** A link of chain, long along Y, flat in the plane of X and Y. */
    static Piece link() {
        if (link == null) {
            int n = 12;
            Vector3f[] pts = new Vector3f[n + 1];
            float[] r = new float[n + 1];
            for (int i = 0; i <= n; i++) {
                float a = i * Mth.TWO_PI / n;
                pts[i] = v(Mth.cos(a) * .058f, Mth.sin(a) * .07f + Math.signum(Math.round(Mth.sin(a) * 100)) * .038f, 0);
                r[i] = .021f;
            }
            link = Piece.of(p -> p.wire(STEEL, 5, 1, v(0, 0, 1), r, pts));
        }
        return link;
    }

    /** The stake a chain is made fast to, coming out of the ground. */
    static Piece stake() {
        if (stake == null) {
            stake = Piece.of(p -> {
                p.turned(DARK, 8, 4, .16f, -.1f, .15f, .06f, .09f, .1f, .07f, .3f, .1f, .32f, .1f, .38f, 0, .41f);
                p.turned(STEEL, 12, 3, .11f, .16f, .13f, .18f, .11f, .2f);
            });
        }
        return stake;
    }

    static void draw(Piece piece, PoseStack ps, MultiBufferSource b, float scale, int light) {
        ps.pushPose();
        ps.scale(scale, scale, scale);
        piece.draw(ps, b, light);
        ps.popPose();
    }
}
