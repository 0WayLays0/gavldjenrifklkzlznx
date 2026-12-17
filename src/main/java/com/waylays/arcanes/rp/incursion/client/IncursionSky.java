package com.waylays.arcanes.rp.incursion.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.rp.incursion.Incursion;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * An incursion's sky, drawn after the game's own sky and before the world (hills and houses stand in front of it), in
 * depth order: our sky gone wrong (dark storm grey above, red or green towards the horizon, burning round the other
 * worlds); the other world (or two): an Earth seen from space, lit by our own sun (its night side lit by its cities),
 * its clouds turning on their own, its air glowing round its edge and burning where it meets ours as it comes near;
 * then over them our storm (its clouds dark, their edges lit from behind by the other world), shafts of light falling
 * from the other world, the cracks opening in the sky, bolts between the worlds and our sky, burning debris streaking
 * down, the shock wave of the impact; and, in the world itself, embers drifting down round the player. Also the screen's
 * lens flare towards the other world.
 */
final class IncursionSky {
    private static final ResourceLocation DAY = tex("world_day"), DAY_FAR = tex("world_day_far"), NIGHT = tex("world_night"),
            NIGHT_FAR = tex("world_night_far"), CLOUDS = tex("world_clouds"), CLOUDS_FAR = tex("world_clouds_far"), STORM = tex("storm"),
            STORM_RIM = tex("storm_rim"), HALO = tex("halo"), FLARE = tex("flare"), GLOW = tex("glow"), SHOCK = tex("shock");
    /** How far off the other worlds are drawn (within the nearest the game ever draws its far plane), and our sky's layers. */
    private static final float DIST = 90, DOME = 60, STORM_R = 46, NEAR = 43;
    private static final int LAT = 48, LON = 96;

    private static boolean filtered;
    /** The sky's cracks, worked out once for each incursion: segments as pairs of unit vectors, each with when it opens. */
    private static final List<float[]> CRACKS = new ArrayList<>();
    private static long cracksFor = Long.MIN_VALUE;
    /** Bolts and burning debris now in the sky. */
    private static final List<Bolt> BOLTS = new ArrayList<>();
    private static final List<Meteor> METEORS = new ArrayList<>();
    /** Where the nearest other world is on the screen (-1 to 1 each way), and how brightly to flare there. */
    private static float flareX, flareY, flareAmount;

    private IncursionSky() {}

    private static ResourceLocation tex(String name) {
        return ArcanesOublies.id("textures/environment/incursion/" + name + ".png");
    }

    static void reset(Incursion.State s) {
        BOLTS.clear();
        METEORS.clear();
        cracksFor = Long.MIN_VALUE;
    }

    // ---------------------------------------------------------------- where things are

    private static float rgbR(int c) {
        return (c >> 16 & 255) / 255f;
    }

    private static float rgbG(int c) {
        return (c >> 8 & 255) / 255f;
    }

    private static float rgbB(int c) {
        return (c & 255) / 255f;
    }

    private static Vector3f dirOf(float yawDeg, float elevationDeg) {
        float yaw = (float) Math.toRadians(yawDeg), el = (float) Math.toRadians(elevationDeg);
        return new Vector3f(-Mth.sin(yaw) * Mth.cos(el), Mth.sin(el), Mth.cos(yaw) * Mth.cos(el));
    }

    /** The other worlds' directions (one, or two side by side), drawing together into one at the impact. */
    static Vector3f[] directions() {
        Incursion.State s = IncursionClient.current();
        if (s.worlds() < 2) {
            return new Vector3f[] {dirOf(s.yaw(), 32)};
        }
        float r = IncursionClient.rush();
        return new Vector3f[] {dirOf(s.yaw() - 30 * (1 - r * .8f), 34 + 10 * r), dirOf(s.yaw() + 28 * (1 - r * .8f), 23 + 18 * r)};
    }

    /**
     * The angular radius (degrees) of world {@code k}, as a planet coming at ours would look from the ground: already
     * giant as it appears (some thirty moons across), growing faster and faster (its distance falling) until it fills
     * the whole sky from horizon to horizon, then rushing in at the impact.
     */
    static float size(int k) {
        Incursion.State s = IncursionClient.current();
        float a = IncursionClient.approach() * (k == 1 ? .97f : 1);
        float deg = (float) Math.toDegrees(Math.atan(Math.tan(Math.toRadians(7)) / (1 - .99 * a)));
        if (s.worlds() > 1) {
            deg *= .58f;
        }
        float r = IncursionClient.rush();
        deg = r > 0 ? Mth.lerp(r * r, deg, s.worlds() > 1 ? 76 : 88) : deg;
        return Math.min(deg, 86.5f);
    }

    /** 0 to 1: how much of our sun the other world hides (the day darkening under it). */
    static float eclipse() {
        if (!IncursionClient.here() || IncursionClient.struck()) {
            return 0;
        }
        Vector3f sun = sun();
        Vector3f[] dirs = directions();
        float hidden = 0;
        for (int k = 0; k < dirs.length; k++) {
            float apart = (float) Math.toDegrees(Math.acos(Mth.clamp(sun.dot(dirs[k]), -1, 1)));
            hidden = Math.max(hidden, IncursionClient.smooth(size(k) + 4, size(k) - 4, apart));
        }
        return hidden * IncursionClient.shown() * IncursionClient.smooth(-.1f, .2f, sun.y);
    }

    /** Our sun, where the game draws it, so the other worlds are lit as the moon is. */
    private static Vector3f sun() {
        Minecraft mc = Minecraft.getInstance();
        float th = mc.level == null ? 0 : mc.level.getTimeOfDay(mc.getTimer().getGameTimeDeltaPartialTick(false)) * Mth.TWO_PI;
        return new Vector3f(-Mth.sin(th), Mth.cos(th), .3f).normalize();
    }

    /** 0 at night, 1 in the day. */
    static float day() {
        return IncursionClient.smooth(-.15f, .25f, sun().y);
    }

    // ---------------------------------------------------------------- the sky

    static void renderSky(RenderLevelStageEvent event) {
        if (!IncursionClient.here()) {
            return;
        }
        float shown = IncursionClient.shown(), red = IncursionClient.red(), storm = IncursionClient.storm(), cracked = IncursionClient.cracked();
        boolean struck = IncursionClient.struck();
        if (shown <= 0 && red <= 0 && storm <= 0 && !struck) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (!filtered) {
            // Smooth, not pixelated: a world's map seen from space
            for (ResourceLocation r : new ResourceLocation[] {DAY, DAY_FAR, NIGHT, NIGHT_FAR, CLOUDS, CLOUDS_FAR, STORM, STORM_RIM, HALO, FLARE, GLOW, SHOCK}) {
                mc.getTextureManager().getTexture(r).setFilter(true, false);
            }
            filtered = true;
        }
        Matrix4fStack view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.set(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        Matrix4f oldProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting oldSorting = RenderSystem.getVertexSorting();
        RenderSystem.setProjectionMatrix(event.getProjectionMatrix(), VertexSorting.DISTANCE_TO_ORIGIN);
        RenderSystem.depthMask(false);
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        try {
            Vector3f[] dirs = directions();
            Vector3f main = dirs[0];
            float day = day();
            Vector3f sun = sun();
            double time = IncursionClient.now() / 20.0;
            if (red > 0) {
                skyDome(main, red, day);
            }
            if (shown > 0 && !struck) {
                // The farther (smaller) first
                for (int k = dirs.length - 1; k >= 0; k--) {
                    world(dirs[k], size(k), shown, sun, day, time, k);
                }
            }
            if (storm > 0) {
                stormLayer(main, storm, day, time);
            }
            if (shown > 0 && !struck) {
                rays(main, size(0), shown * IncursionClient.smooth(.15f, .7f, IncursionClient.approach()), day, time);
            }
            if (cracked > 0) {
                cracks(main, cracked, time);
            }
            bolts(time);
            meteors();
            if (struck) {
                shockwave(main);
            }
            projectFlare(event, main, shown * (struck ? 0 : 1));
        } finally {
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            RenderSystem.enableCull();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.setShaderColor(1, 1, 1, 1);
            RenderSystem.setProjectionMatrix(oldProjection, oldSorting);
            view.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
    }

    private static void draw(BufferBuilder b) {
        MeshData mesh = b.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
    }

    private static void additive() {
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
    }

    /** A point of the unit sphere: row {@code i} of {@code rows} from the top, column {@code j} of {@code cols}. */
    private static void unit(float i, float j, int rows, int cols, float[] out) {
        float th = Mth.PI * i / rows, ph = Mth.TWO_PI * j / cols;
        out[0] = Mth.sin(th) * Mth.cos(ph);
        out[1] = Mth.cos(th);
        out[2] = Mth.sin(th) * Mth.sin(ph);
    }

    /** Our sky gone wrong: dark above, red (or green) towards the horizon, burning round the other world. */
    private static void skyDome(Vector3f main, float red, float day) {
        boolean green = IncursionClient.current().style() == Incursion.GREEN;
        float zr = Mth.lerp(day, .02f, .15f), zg = Mth.lerp(day, .025f, .17f), zb = Mth.lerp(day, .04f, .21f);
        float hr = green ? Mth.lerp(day, .04f, .16f) : Mth.lerp(day, .28f, .6f);
        float hg = green ? Mth.lerp(day, .16f, .43f) : Mth.lerp(day, .07f, .23f);
        float hb = green ? Mth.lerp(day, .1f, .27f) : Mth.lerp(day, .05f, .13f);
        int heat = IncursionClient.heatColour();
        float a = IncursionClient.approach();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float[] n = new float[3];
        int rows = 16, cols = 48;
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                for (int[] k : new int[][] {{0, 0}, {0, 1}, {1, 1}, {1, 0}}) {
                    unit(i + k[0], j + k[1], rows, cols, n);
                    float up = IncursionClient.smooth(-.05f, .75f, n[1]);
                    float toward = Math.max(0, n[0] * main.x + n[1] * main.y + n[2] * main.z);
                    float burn = (toward * toward * toward * toward * toward * toward * 1.1f + toward * toward * .25f) * (.45f + .55f * a);
                    float r = Mth.lerp(up, hr, zr) + rgbR(heat) * burn, g = Mth.lerp(up, hg, zg) + rgbG(heat) * burn,
                            bl = Mth.lerp(up, hb, zb) + rgbB(heat) * burn;
                    if (n[1] < -.02f) {
                        float below = IncursionClient.smooth(-.02f, -.3f, n[1]);
                        r = Mth.lerp(below, r, .02f);
                        g = Mth.lerp(below, g, .02f);
                        bl = Mth.lerp(below, bl, .025f);
                    }
                    b.addVertex(n[0] * DOME, n[1] * DOME, n[2] * DOME).setColor(Math.min(1, r), Math.min(1, g), Math.min(1, bl), Math.min(.94f, red * .94f));
                }
            }
        }
        draw(b);
    }

    /**
     * An other world: an Earth seen from space, {@code deg} degrees in radius, lit by our sun; its cities at night, its
     * clouds turning on their own, its air round its edge (blue, burning where it meets ours as it comes near).
     */
    private static void world(Vector3f dir, float deg, float alpha, Vector3f sun, float day, double time, int k) {
        float ang = (float) Math.toRadians(Math.min(deg, 86.5f));
        float radius = DIST * Mth.sin(ang);
        Vector3f c = new Vector3f(dir).mul(DIST);
        float spin = (float) (time * .0035 + k * 2.1);
        float cloudSpin = (float) (time * .0058 + k * 1.3 + .4);
        boolean far = deg < 9;
        float heat = IncursionClient.heat();
        int hc = IncursionClient.heatColour();
        // The halo of its air, behind it: the size of its outline as seen from here
        float outline = radius / Mth.sqrt(Math.max(.02f, 1 - (radius / DIST) * (radius / DIST)));
        if (deg < 55) {
            // Its halo while its edge is up in the sky (once it fills the sky its air is drawn round it as a shell)
            halo(c, Math.min(outline * 1.6f, DIST * 2.2f), alpha * IncursionClient.smooth(55, 35, deg), heat, hc);
        }
        RenderSystem.defaultBlendFunc();
        float[][] pos = new float[(LAT + 1) * (LON + 1)][];
        sphere(DAY, far ? DAY_FAR : DAY, c, radius, spin, sun, alpha, 0, hc, heat, pos);
        additive();
        sphere(NIGHT, far ? NIGHT_FAR : NIGHT, c, radius, spin, sun, alpha, 1, hc, heat, pos);
        RenderSystem.defaultBlendFunc();
        sphere(CLOUDS, far ? CLOUDS_FAR : CLOUDS, c, radius * 1.012f, cloudSpin, sun, alpha * .95f, 2, hc, heat, pos);
        additive();
        atmosphere(c, radius * 1.03f, spin, sun, alpha, heat, hc, time);
        RenderSystem.defaultBlendFunc();
    }

    private static void halo(Vector3f c, float size, float alpha, float heat, int hc) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, HALO);
        additive();
        Vector3f to = new Vector3f(c).normalize();
        Vector3f right = new Vector3f(to).cross(0, 1, 0);
        if (right.lengthSquared() < 1e-4f) {
            right.set(1, 0, 0);
        }
        right.normalize().mul(size);
        Vector3f up = new Vector3f(right).cross(to).normalize().mul(size);
        float r = Mth.lerp(heat, .45f, rgbR(hc)), g = Mth.lerp(heat, .7f, rgbG(hc)), bl = Mth.lerp(heat, 1f, rgbB(hc));
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float[][] corners = {{-1, -1, 0, 1}, {1, -1, 1, 1}, {1, 1, 1, 0}, {-1, 1, 0, 0}};
        for (float[] q : corners) {
            b.addVertex(c.x + right.x * q[0] + up.x * q[1], c.y + right.y * q[0] + up.y * q[1], c.z + right.z * q[0] + up.z * q[1])
                    .setUv(q[2], q[3]).setColor(r, g, bl, alpha * (.55f + .45f * heat));
        }
        draw(b);
    }

    /**
     * A sphere wrapped in {@code texture} (only its faces turned towards us), lit by {@code sun}: {@code pass} 0 the
     * day side, 1 the night lights (only on the dark side), 2 the clouds.
     */
    private static void sphere(ResourceLocation near, ResourceLocation texture, Vector3f c, float radius, float spin, Vector3f sun, float alpha, int pass,
                               int hc, float heat, float[][] scratch) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, texture);
        float tilt = .41f, ct = Mth.cos(tilt), st = Mth.sin(tilt);
        int w = LON + 1;
        float[] u = new float[3];
        // The points once (turned and tilted), then the faces
        float[] px = new float[(LAT + 1) * w], py = new float[(LAT + 1) * w], pz = new float[(LAT + 1) * w];
        for (int i = 0; i <= LAT; i++) {
            for (int j = 0; j <= LON; j++) {
                unit(i, j + spin * LON, LAT, LON, u);
                int o = i * w + j;
                px[o] = u[0];
                py[o] = u[1] * ct - u[2] * st;
                pz[o] = u[1] * st + u[2] * ct;
            }
        }
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        int[][] quad = {{0, 0}, {0, 1}, {1, 1}, {1, 0}};
        for (int i = 0; i < LAT; i++) {
            for (int j = 0; j < LON; j++) {
                int o = i * w + j, o2 = (i + 1) * w + j + 1;
                float mx = (px[o] + px[o2]) * .5f, my = (py[o] + py[o2]) * .5f, mz = (pz[o] + pz[o2]) * .5f;
                float ax = c.x + mx * radius, ay = c.y + my * radius, az = c.z + mz * radius;
                if (mx * ax + my * ay + mz * az > .03f * Mth.sqrt(ax * ax + ay * ay + az * az)) {
                    continue;                                    // its far side
                }
                for (int[] q : quad) {
                    int v = (i + q[0]) * w + j + q[1];
                    float nx = px[v], ny = py[v], nz = pz[v];
                    float lit = nx * sun.x + ny * sun.y + nz * sun.z;
                    float r, g, bl, a = alpha;
                    if (pass == 1) {
                        float dark = IncursionClient.smooth(.12f, -.18f, lit);
                        r = g = bl = dark * 1.15f;
                    } else {
                        float l = .05f + .95f * Math.max(0, lit) + heat * .06f;
                        // A warm edge to the day where it turns to night
                        float dusk = IncursionClient.smooth(.25f, 0, Math.abs(lit)) * .25f;
                        r = l + dusk;
                        g = l + dusk * .45f;
                        bl = l * (pass == 2 ? 1 : .96f);
                        if (pass == 2) {
                            r = Math.max(r, .05f);
                        }
                    }
                    b.addVertex(c.x + nx * radius, c.y + ny * radius, c.z + nz * radius)
                            .setUv((float) (j + q[1]) / LON, (float) (i + q[0]) / LAT).setColor(Math.min(1, r), Math.min(1, g), Math.min(1, bl), a);
                }
            }
        }
        draw(b);
    }

    /** Its air round its edge, seen against space: brightest at the rim and on its lit side, burning as it comes near. */
    private static void atmosphere(Vector3f c, float radius, float spin, Vector3f sun, float alpha, float heat, int hc, double time) {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int rows = 32, cols = 64;
        float[] n = new float[3];
        float flick = (float) (.85 + .15 * Math.sin(time * 9.0) * Math.sin(time * 3.3));
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                unit(i + .5f, j + .5f, rows, cols, n);
                float ax = c.x + n[0] * radius, ay = c.y + n[1] * radius, az = c.z + n[2] * radius;
                if (n[0] * ax + n[1] * ay + n[2] * az > .05f * Mth.sqrt(ax * ax + ay * ay + az * az)) {
                    continue;
                }
                for (int[] q : new int[][] {{0, 0}, {0, 1}, {1, 1}, {1, 0}}) {
                    unit(i + q[0], j + q[1], rows, cols, n);
                    float px = c.x + n[0] * radius, py = c.y + n[1] * radius, pz = c.z + n[2] * radius;
                    float len = Mth.sqrt(px * px + py * py + pz * pz);
                    float facing = Math.abs((n[0] * px + n[1] * py + n[2] * pz) / len);
                    float rim = (1 - facing);
                    rim = rim * rim * rim;
                    float lit = Math.max(0, n[0] * sun.x + n[1] * sun.y + n[2] * sun.z);
                    float blue = rim * (.2f + .8f * lit) * (1 - heat * .7f);
                    float burn = rim * heat * flick * 1.4f;
                    float r = .35f * blue + rgbR(hc) * burn, g = .6f * blue + rgbG(hc) * burn, bl = 1f * blue + rgbB(hc) * burn;
                    b.addVertex(px, py, pz).setColor(Math.min(1, r), Math.min(1, g), Math.min(1, bl), alpha);
                }
            }
        }
        draw(b);
    }

    /**
     * Our storm, over the other worlds: dark clouds drifting, thinner towards the other world (it shows through), their
     * edges lit from behind by its light.
     */
    private static void stormLayer(Vector3f main, float storm, float day, double time) {
        boolean green = IncursionClient.current().style() == Incursion.GREEN;
        int hc = IncursionClient.heatColour();
        float scroll = (float) (time * .004);
        int rows = 14, cols = 48;
        float[] n = new float[3];
        float bodyR = green ? .06f : .1f, bodyG = green ? .09f : .07f, bodyB = green ? .08f : .075f;
        float dim = .45f + .55f * day;
        for (int pass = 0; pass < 2; pass++) {
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, pass == 0 ? STORM : STORM_RIM);
            if (pass == 0) {
                RenderSystem.defaultBlendFunc();
            } else {
                additive();
            }
            BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            for (int i = 0; i < rows; i++) {
                for (int j = 0; j < cols; j++) {
                    for (int[] q : new int[][] {{0, 0}, {0, 1}, {1, 1}, {1, 0}}) {
                        // From the top of the sky (row 0) to a little under the horizon
                        float th = (i + q[0]) / (float) rows * 1.72f;
                        float ph = Mth.TWO_PI * (j + q[1]) / cols;
                        n[0] = Mth.sin(th) * Mth.cos(ph);
                        n[1] = Mth.cos(th);
                        n[2] = Mth.sin(th) * Mth.sin(ph);
                        float lift = n[1] + .32f;
                        float uu = n[0] / lift * .55f + scroll, vv = n[2] / lift * .55f + scroll * .37f;
                        float toward = Math.max(0, n[0] * main.x + n[1] * main.y + n[2] * main.z);
                        float t2 = toward * toward;
                        float thin = 1 - .8f * t2 * t2 * t2;
                        float horizon = IncursionClient.smooth(-.12f, .05f, n[1]);
                        float a, r, g, bl;
                        if (pass == 0) {
                            a = storm * .88f * thin * horizon;
                            r = bodyR * dim;
                            g = bodyG * dim;
                            bl = bodyB * dim;
                        } else {
                            float glow = (.2f + 1.3f * t2 + IncursionClient.lightning * .8f) * storm * horizon;
                            a = Math.min(1, glow);
                            r = rgbR(hc);
                            g = rgbG(hc) * .9f + .1f;
                            bl = rgbB(hc) * .85f + .05f;
                        }
                        b.addVertex(n[0] * STORM_R, n[1] * STORM_R, n[2] * STORM_R).setUv(uu, vv).setColor(r, g, bl, a);
                    }
                }
            }
            draw(b);
        }
        RenderSystem.defaultBlendFunc();
    }

    /** Shafts of light falling from the other world through the storm. */
    private static void rays(Vector3f main, float deg, float amount, float day, double time) {
        if (amount <= .01f) {
            return;
        }
        int hc = IncursionClient.heatColour();
        Vector3f right = new Vector3f(main).cross(0, 1, 0);
        if (right.lengthSquared() < 1e-4f) {
            right.set(1, 0, 0);
        }
        right.normalize();
        Vector3f up = new Vector3f(right).cross(main).normalize();
        additive();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float start = (float) Math.toRadians(Math.min(deg * .9f, 60));
        for (int k = 0; k < 11; k++) {
            float psi = (float) Math.toRadians(195 + k * 15 + 6 * Math.sin(k * 7.1));
            float len = (float) Math.toRadians(38 + 22 * ((k * 37) % 10) / 10f);
            float width = (float) Math.toRadians(2.2 + 2.5 * ((k * 53) % 7) / 7f);
            float flick = (float) (.55 + .45 * Math.sin(time * .35 + k * 1.7));
            float al = amount * flick * (.09f + .07f * day);
            Vector3f[] pts = new Vector3f[4];
            float[][] spec = {{start, -width * .25f}, {start, width * .25f}, {start + len, width}, {start + len, -width}};
            for (int q = 0; q < 4; q++) {
                float beta = spec[q][0], side = spec[q][1];
                float cs = Mth.cos(psi + side / Math.max(.05f, Mth.sin(beta))), sn = Mth.sin(psi + side / Math.max(.05f, Mth.sin(beta)));
                Vector3f d = new Vector3f(main).mul(Mth.cos(beta)).add(new Vector3f(right).mul(cs * Mth.sin(beta))).add(new Vector3f(up).mul(sn * Mth.sin(beta)));
                pts[q] = d.normalize().mul(NEAR);
            }
            for (int q = 0; q < 4; q++) {
                float a = q < 2 ? al : 0;
                b.addVertex(pts[q].x, pts[q].y, pts[q].z).setColor(rgbR(hc) * .6f + .4f, rgbG(hc) * .6f + .35f, rgbB(hc) * .6f + .3f, a);
            }
        }
        draw(b);
        RenderSystem.defaultBlendFunc();
    }

    // ---------------------------------------------------------------- the cracks in the sky

    /** The cracks, worked out once for an incursion: branching lines over the sky from the other world outward. */
    private static void buildCracks(Vector3f main) {
        CRACKS.clear();
        Random r = new Random(IncursionClient.current().start() * 31 + 7);
        for (int m = 0; m < 9; m++) {
            Vector3f p = new Vector3f(main);
            Vector3f side = new Vector3f(main).cross(r.nextFloat() - .5f, r.nextFloat() - .5f, r.nextFloat() - .5f).normalize();
            grow(p, side, 26 + r.nextInt(22), 0, .02f * m, r, 0);
        }
    }

    private static void grow(Vector3f from, Vector3f heading, int steps, int depth, float birth, Random r, int count) {
        Vector3f p = new Vector3f(from);
        Vector3f h = new Vector3f(heading);
        float step = (float) Math.toRadians(2.3);
        for (int s = 0; s < steps && CRACKS.size() < 900; s++) {
            // Turn the heading a little, keep it on the sphere
            Vector3f jitter = new Vector3f(p).cross(h).normalize().mul((r.nextFloat() - .5f) * .9f);
            h.add(jitter).sub(new Vector3f(p).mul(h.dot(p))).normalize();
            Vector3f q = new Vector3f(p).mul(Mth.cos(step)).add(new Vector3f(h).mul(Mth.sin(step))).normalize();
            float b = Math.min(1, birth + s / (float) (steps + 20) * (1 - birth) * (depth == 0 ? 1 : .8f));
            CRACKS.add(new float[] {p.x, p.y, p.z, q.x, q.y, q.z, b, depth});
            if (depth < 2 && r.nextFloat() < .1f) {
                Vector3f bh = new Vector3f(h).add(new Vector3f(p).cross(h).mul(r.nextBoolean() ? .9f : -.9f)).normalize();
                grow(q, bh, 6 + r.nextInt(14), depth + 1, b, r, count + 1);
            }
            p = q;
        }
    }

    private static void cracks(Vector3f main, float open, double time) {
        if (cracksFor != IncursionClient.current().start()) {
            buildCracks(main);
            cracksFor = IncursionClient.current().start();
        }
        int hc = IncursionClient.heatColour();
        additive();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        for (int pass = 0; pass < 2; pass++) {
            BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            int drawn = 0;
            for (int i = 0; i < CRACKS.size(); i++) {
                float[] s = CRACKS.get(i);
                if (s[6] > open) {
                    continue;
                }
                float fresh = Math.min(1, (open - s[6]) * 12);
                float flick = (float) (.7 + .3 * Math.sin(time * 11 + i * .37));
                float width = (pass == 0 ? .7f : .12f) * (s[7] == 0 ? 1 : .6f);
                float a = (pass == 0 ? .35f : .95f) * fresh * flick;
                float r = pass == 0 ? rgbR(hc) : 1, g = pass == 0 ? rgbG(hc) : .95f, bl = pass == 0 ? rgbB(hc) : .9f;
                ribbon(b, s, width, r, g, bl, a, NEAR - .5f);
                drawn++;
            }
            if (drawn > 0) {
                draw(b);
            } else {
                MeshData m = b.build();
                if (m != null) {
                    m.close();
                }
            }
        }
        RenderSystem.defaultBlendFunc();
    }

    /** A ribbon on the sky between the unit vectors s[0..2] and s[3..5], {@code width} wide at {@code at}. */
    private static void ribbon(BufferBuilder b, float[] s, float width, float r, float g, float bl, float a, float at) {
        float ax = s[0] * at, ay = s[1] * at, az = s[2] * at, bx = s[3] * at, by = s[4] * at, bz = s[5] * at;
        float tx = bx - ax, ty = by - ay, tz = bz - az;
        // Side: square to the line and to the way it is seen
        float sx = ty * az - tz * ay, sy = tz * ax - tx * az, sz = tx * ay - ty * ax;
        float sl = Mth.sqrt(sx * sx + sy * sy + sz * sz);
        if (sl < 1e-5f) {
            return;
        }
        sx *= width / sl;
        sy *= width / sl;
        sz *= width / sl;
        b.addVertex(ax - sx, ay - sy, az - sz).setColor(r, g, bl, a);
        b.addVertex(ax + sx, ay + sy, az + sz).setColor(r, g, bl, a);
        b.addVertex(bx + sx, by + sy, bz + sz).setColor(r, g, bl, a);
        b.addVertex(bx - sx, by - sy, bz - sz).setColor(r, g, bl, a);
    }

    // ---------------------------------------------------------------- bolts, debris, the shock wave

    private static final class Bolt {
        final List<float[]> segments = new ArrayList<>();
        int life = 9;
    }

    private static final class Meteor {
        final Vector3f at, way;
        int life, age;

        Meteor(Vector3f at, Vector3f way, int life) {
            this.at = at;
            this.way = way;
            this.life = life;
        }
    }

    /** A bolt from the other world's edge to our sky (or to the other world, when two are there). */
    static void bolt(Random r) {
        if (!IncursionClient.here()) {
            return;
        }
        Vector3f[] dirs = directions();
        Vector3f main = dirs[0];
        Vector3f side = new Vector3f(main).cross(r.nextFloat() - .5f, r.nextFloat() - .5f, r.nextFloat() - .5f).normalize();
        float edge = (float) Math.toRadians(size(0) * .95f);
        Vector3f from = new Vector3f(main).mul(Mth.cos(edge)).add(new Vector3f(side).mul(Mth.sin(edge))).normalize();
        Vector3f to;
        if (dirs.length > 1 && r.nextBoolean()) {
            to = new Vector3f(dirs[1]);
        } else {
            to = new Vector3f(side).mul(1.2f).add(0, -.25f - r.nextFloat() * .3f, 0).add(from).normalize();
        }
        Bolt bolt = new Bolt();
        List<Vector3f> pts = new ArrayList<>();
        pts.add(from);
        pts.add(to);
        float jag = from.distance(to) * .35f;
        for (int pass = 0; pass < 5; pass++) {
            List<Vector3f> next = new ArrayList<>();
            for (int i = 0; i < pts.size() - 1; i++) {
                Vector3f a = pts.get(i), b = pts.get(i + 1);
                next.add(a);
                Vector3f mid = new Vector3f(a).add(b).mul(.5f).add((r.nextFloat() - .5f) * jag, (r.nextFloat() - .5f) * jag, (r.nextFloat() - .5f) * jag).normalize();
                next.add(mid);
            }
            next.add(pts.get(pts.size() - 1));
            pts = next;
            jag *= .55f;
        }
        for (int i = 0; i < pts.size() - 1; i++) {
            Vector3f a = pts.get(i), b = pts.get(i + 1);
            bolt.segments.add(new float[] {a.x, a.y, a.z, b.x, b.y, b.z, 0, 0});
        }
        BOLTS.add(bolt);
    }

    static void tick(Random r) {
        for (Iterator<Bolt> it = BOLTS.iterator(); it.hasNext(); ) {
            if (--it.next().life <= 0) {
                it.remove();
            }
        }
        for (Iterator<Meteor> it = METEORS.iterator(); it.hasNext(); ) {
            Meteor m = it.next();
            m.at.add(m.way).normalize();
            if (++m.age >= m.life || m.at.y < -.05f) {
                it.remove();
            }
        }
        float a = IncursionClient.approach();
        if (IncursionClient.here() && !IncursionClient.struck() && IncursionClient.current().stop() == 0 && a > .3f
                && r.nextFloat() < .02f + .25f * a * a && METEORS.size() < 40) {
            Vector3f main = directions()[0];
            Vector3f side = new Vector3f(main).cross(r.nextFloat() - .5f, r.nextFloat() - .5f, r.nextFloat() - .5f).normalize();
            float edge = (float) Math.toRadians(size(0) * (.8f + .6f * r.nextFloat()));
            Vector3f at = new Vector3f(main).mul(Mth.cos(edge)).add(new Vector3f(side).mul(Mth.sin(edge))).normalize();
            Vector3f way = new Vector3f(side).mul(.6f).add(0, -1, 0).mul(.006f + .01f * r.nextFloat());
            METEORS.add(new Meteor(at, way, 30 + r.nextInt(40)));
        }
    }

    private static void bolts(double time) {
        if (BOLTS.isEmpty()) {
            return;
        }
        additive();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        int hc = IncursionClient.heatColour();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (Bolt bolt : BOLTS) {
            float a = bolt.life / 9f * (bolt.life % 3 == 0 ? .5f : 1);
            for (float[] s : bolt.segments) {
                ribbon(b, s, .55f, rgbR(hc), rgbG(hc), rgbB(hc), .3f * a, NEAR - 1);
                ribbon(b, s, .1f, 1, .97f, .95f, a, NEAR - 1.1f);
            }
        }
        draw(b);
        RenderSystem.defaultBlendFunc();
    }

    private static void meteors() {
        if (METEORS.isEmpty()) {
            return;
        }
        additive();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        int hc = IncursionClient.heatColour();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (Meteor m : METEORS) {
            float fade = Math.min(1, m.age / 5f) * Math.min(1, (m.life - m.age) / 8f);
            Vector3f tail = new Vector3f(m.way).mul(-14).add(m.at).normalize();
            float[] s = {tail.x, tail.y, tail.z, m.at.x, m.at.y, m.at.z, 0, 0};
            ribbon(b, s, .22f, rgbR(hc), rgbG(hc) * .8f, rgbB(hc) * .6f, .55f * fade, NEAR - 2);
            float[] head = {new Vector3f(m.way).mul(-2).add(m.at).normalize().x, new Vector3f(m.way).mul(-2).add(m.at).normalize().y,
                    new Vector3f(m.way).mul(-2).add(m.at).normalize().z, m.at.x, m.at.y, m.at.z, 0, 0};
            ribbon(b, head, .16f, 1, .95f, .85f, fade, NEAR - 2.1f);
        }
        draw(b);
        RenderSystem.defaultBlendFunc();
    }

    /** The impact's shock wave: a ring of light racing out from where the worlds met, across the whole sky. */
    private static void shockwave(Vector3f main) {
        double since = IncursionClient.sinceStrike();
        if (since < 0 || since > 60) {
            return;
        }
        float p = (float) (since / 60);
        float ease = 1 - (1 - p) * (1 - p) * (1 - p);
        float rho = (float) Math.toRadians(4 + 170 * ease), width = (float) Math.toRadians(5 + 9 * p);
        int hc = IncursionClient.heatColour();
        Vector3f right = new Vector3f(main).cross(0, 1, 0);
        if (right.lengthSquared() < 1e-4f) {
            right.set(1, 0, 0);
        }
        right.normalize();
        Vector3f up = new Vector3f(right).cross(main).normalize();
        additive();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int segs = 96;
        for (int k = 0; k < segs; k++) {
            float[] ps = {Mth.TWO_PI * k / segs, Mth.TWO_PI * (k + 1) / segs};
            float[][] ring = {{ps[0], rho - width}, {ps[0], rho + width}, {ps[1], rho + width}, {ps[1], rho - width}};
            for (int q = 0; q < 4; q++) {
                float psi = ring[q][0], beta = Math.min(Mth.PI - .01f, ring[q][1]);
                Vector3f d = new Vector3f(main).mul(Mth.cos(beta)).add(new Vector3f(right).mul(Mth.cos(psi) * Mth.sin(beta)))
                        .add(new Vector3f(up).mul(Mth.sin(psi) * Mth.sin(beta))).mul(NEAR - 3);
                float edge = q == 0 || q == 3 ? 1 : .15f;
                float a = (1 - p) * edge;
                b.addVertex(d.x, d.y, d.z).setColor(Mth.lerp(p, 1, rgbR(hc)), Mth.lerp(p, 1, rgbG(hc)), Mth.lerp(p, 1, rgbB(hc)), a);
            }
        }
        draw(b);
        RenderSystem.defaultBlendFunc();
    }

    // ---------------------------------------------------------------- the lens flare

    private static void projectFlare(RenderLevelStageEvent event, Vector3f main, float amount) {
        flareAmount = 0;
        if (amount <= .01f) {
            return;
        }
        Vector4f v = new Vector4f(main.x * DIST, main.y * DIST, main.z * DIST, 1);
        event.getModelViewMatrix().transform(v);
        event.getProjectionMatrix().transform(v);
        if (v.w <= .01f) {
            return;
        }
        flareX = v.x / v.w;
        flareY = v.y / v.w;
        float off = Mth.sqrt(flareX * flareX + flareY * flareY);
        flareAmount = amount * IncursionClient.smooth(1.6f, .2f, off) * (.35f + .65f * IncursionClient.heat()) * (.6f + .4f * day());
    }

    /** Discs of light along the line from the other world through the middle of the screen. */
    static void flare(GuiGraphics g, int w, int h) {
        if (flareAmount <= .01f) {
            return;
        }
        int hc = IncursionClient.heatColour();
        float sx = (flareX * .5f + .5f) * w, sy = (1 - (flareY * .5f + .5f)) * h;
        float cx = w / 2f, cy = h / 2f;
        float[][] discs = {{.0f, .5f, 1f}, {.35f, .12f, .5f}, {.62f, .07f, .7f}, {.9f, .18f, .35f}, {1.3f, .1f, .55f}, {1.7f, .26f, .25f}};
        RenderSystem.enableBlend();
        additive();
        for (float[] d : discs) {
            float x = sx + (cx - sx) * d[0] * 2, y = sy + (cy - sy) * d[0] * 2;
            int size = (int) (Math.min(w, h) * d[1]);
            float a = flareAmount * d[2] * .35f;
            boolean warm = d[0] < .5f || d[0] > 1.5f;
            float r = warm ? rgbR(hc) : .4f, gg = warm ? rgbG(hc) * .9f + .1f : .75f, bl = warm ? rgbB(hc) : .9f;
            RenderSystem.setShaderColor(r, gg, bl, a);
            g.blit(d[0] == 0 ? GLOW : FLARE, (int) (x - size / 2f), (int) (y - size / 2f), 0, 0, size, size, size, size);
        }
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.defaultBlendFunc();
    }

    // ---------------------------------------------------------------- embers in the world

    static void renderEmbers(RenderLevelStageEvent event) {
        float amount = IncursionClient.embers();
        if (!IncursionClient.here() || amount <= .01f) {
            return;
        }
        Camera camera = event.getCamera();
        Vec3 cam = camera.getPosition();
        Vector3f left = new Vector3f(camera.getLeftVector()), up = new Vector3f(camera.getUpVector());
        double time = IncursionClient.now() / 20.0;
        int hc = IncursionClient.heatColour();
        Matrix4fStack view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.set(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        Matrix4f oldProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting oldSorting = RenderSystem.getVertexSorting();
        RenderSystem.setProjectionMatrix(event.getProjectionMatrix(), VertexSorting.DISTANCE_TO_ORIGIN);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        additive();
        try {
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, GLOW);
            BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            int n = (int) (220 * amount);
            float box = 28;
            for (int i = 0; i < n; i++) {
                float hx = frac(i * .6180339f), hy = frac(i * .7548776f), hz = frac(i * .5698403f);
                // Drifting down and sideways, wrapped in a box that follows the camera
                double wx = hx * box + time * (.35 + hx * .3), wy = hy * box - time * (.25 + hz * .35), wz = hz * box + time * (.2 * Math.sin(i));
                double x = wrap(wx - cam.x, box) , y = wrap(wy - cam.y, box), z = wrap(wz - cam.z, box);
                float flick = (float) (.5 + .5 * Math.sin(time * (3 + hx * 5) + i));
                float s = .04f + .05f * hy;
                float a = amount * (.35f + .65f * flick) * IncursionClient.smooth(box * .5f, box * .3f, (float) Math.sqrt(x * x + y * y + z * z));
                float lx = left.x * s, ly = left.y * s, lz = left.z * s, ux = up.x * s, uy = up.y * s, uz = up.z * s;
                float r = rgbR(hc), g = rgbG(hc) * .75f + .2f, bl = rgbB(hc) * .5f;
                b.addVertex((float) x - lx - ux, (float) y - ly - uy, (float) z - lz - uz).setUv(0, 1).setColor(r, g, bl, a);
                b.addVertex((float) x + lx - ux, (float) y + ly - uy, (float) z + lz - uz).setUv(1, 1).setColor(r, g, bl, a);
                b.addVertex((float) x + lx + ux, (float) y + ly + uy, (float) z + lz + uz).setUv(1, 0).setColor(r, g, bl, a);
                b.addVertex((float) x - lx + ux, (float) y - ly + uy, (float) z - lz + uz).setUv(0, 0).setColor(r, g, bl, a);
            }
            draw(b);
        } finally {
            RenderSystem.defaultBlendFunc();
            RenderSystem.depthMask(true);
            RenderSystem.setProjectionMatrix(oldProjection, oldSorting);
            view.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
    }

    private static float frac(float v) {
        return v - (float) Math.floor(v);
    }

    /** {@code v} brought into -box/2 .. box/2. */
    private static double wrap(double v, float box) {
        double m = v % box;
        if (m < 0) {
            m += box;
        }
        return m - box / 2;
    }
}
