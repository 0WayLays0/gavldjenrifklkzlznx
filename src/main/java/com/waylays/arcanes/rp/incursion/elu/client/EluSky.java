package com.waylays.arcanes.rp.incursion.elu.client;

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
import com.waylays.arcanes.rp.incursion.elu.Elu;
import com.waylays.arcanes.rp.incursion.elu.EluWorld;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;

import java.util.Random;

/**
 * The End of Time as the chosen one sees it, besides its blocks: the void (deep, a faint nebula, dust of stars); the
 * multiverse's threads streaming out of the loom into the void, golden, their light flowing along them, fraying and
 * snapping as it fails, turning green from the chosen one's hands when they take hold, then gathered behind the throne
 * into a great tree of branches; the loom's heart and its turning rings of light; the explosions (the failure's gold, the
 * success's green); and in the bureau, the clocks running backwards (all but one) and the archives' screen where the
 * timeline branches and is cut; over the fragments of other worlds, their own skies.
 */
final class EluSky {
    private static final ResourceLocation GLOW = tex("incursion/glow"), SHOCK = tex("incursion/shock"), NEBULA = tex("incursion/other_sky"),
            THREAD = tex("elu/thread");
    private static final int THREADS = 240, SAMPLES = 22;
    /** Each thread's shape, worked out once: where it leaves the loom, its two shapes (the loom's, the tree's). */
    private static final float[][] LOOM_SHAPE = new float[THREADS][], TREE_SHAPE = new float[THREADS][];
    private static final float[] WIDTH = new float[THREADS], PHASE = new float[THREADS];
    private static final Vector3f LOOM = new Vector3f(.5f, 73, 140.5f);
    private static final Vector3f SEAT_BACK = new Vector3f(.5f, 76.5f, 142f);

    static {
        Random r = new Random(9090);
        for (int i = 0; i < THREADS; i++) {
            // Round the loom (never towards the gantry), at every height
            float th;
            do {
                th = (r.nextFloat() * 2 - 1) * Mth.PI;
            } while (Math.abs(Mth.wrapDegrees((float) Math.toDegrees(th) + 90)) < 28);
            float y = 38 + r.nextFloat() * 78;
            float rx = Mth.cos(th), rz = Mth.sin(th);
            float len = 160 + r.nextFloat() * 300;
            float lift = (y - 75) / 40f + (r.nextFloat() - .5f) * .8f;
            float[] a = new float[12];
            a[0] = LOOM.x + rx * 18.5f;
            a[1] = y;
            a[2] = LOOM.z + rz * 18.5f;
            a[3] = a[0] + rx * len * .3f;
            a[4] = y + lift * len * .05f;
            a[5] = a[2] + rz * len * .3f + len * .05f;
            a[6] = a[0] + rx * len * .6f;
            a[7] = y + lift * len * .2f;
            a[8] = a[2] + rz * len * .55f + len * .25f;
            a[9] = a[0] + rx * len;
            a[10] = y + lift * len * .45f + (r.nextFloat() - .5f) * 60;
            a[11] = a[2] + rz * len * .8f + len * .5f;
            LOOM_SHAPE[i] = a;
            // The tree: from behind the throne, fanned out above and about it, sweeping back and out
            float phi = (float) (Math.PI * (r.nextFloat() * 1.3 - .15));
            float dx = Mth.cos(phi), dy = Mth.sin(phi);
            float tl = 120 + r.nextFloat() * 260;
            float[] b = new float[12];
            b[0] = SEAT_BACK.x + dx * 1.2f;
            b[1] = SEAT_BACK.y + dy * 1.2f;
            b[2] = SEAT_BACK.z;
            b[3] = b[0] + dx * tl * .12f;
            b[4] = b[1] + dy * tl * .12f + 3;
            b[5] = b[2] + tl * .08f;
            b[6] = b[0] + dx * tl * .45f;
            b[7] = b[1] + dy * tl * .4f + (r.nextFloat() - .3f) * 30;
            b[8] = b[2] + tl * .35f;
            b[9] = b[0] + dx * tl;
            b[10] = b[1] + dy * tl * .8f + (r.nextFloat() - .3f) * 80;
            b[11] = b[2] + tl * (.6f + r.nextFloat() * .5f);
            TREE_SHAPE[i] = b;
            WIDTH[i] = .35f + r.nextFloat() * r.nextFloat() * 1.6f;
            PHASE[i] = r.nextFloat() * 10;
        }
    }

    private EluSky() {}

    private static ResourceLocation tex(String name) {
        return ArcanesOublies.id("textures/environment/" + name + ".png");
    }

    private static void draw(BufferBuilder b) {
        MeshData m = b.build();
        if (m != null) {
            BufferUploader.drawWithShader(m);
        }
    }

    private static void additive() {
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
    }

    static float smooth(float a, float b, float x) {
        float t = Mth.clamp((x - a) / (b - a), 0, 1);
        return t * t * (3 - 2 * t);
    }

    // ---------------------------------------------------------------- the void and the threads (behind the world)

    /** Drawn after the game's sky: the void, and the threads (the world's blocks drawn after hide them where they should). */
    static void renderSky(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 cam = event.getCamera().getPosition();
        Matrix4fStack view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.set(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        Matrix4f oldProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting oldSorting = RenderSystem.getVertexSorting();
        // The same lens, with its far plane pushed out (the threads reach far into the void)
        Matrix4f far = new Matrix4f(event.getProjectionMatrix());
        float n = .05f, f = 3000;
        far.m22(-(f + n) / (f - n)).m32(-2 * f * n / (f - n));
        RenderSystem.setProjectionMatrix(far, VertexSorting.DISTANCE_TO_ORIGIN);
        RenderSystem.depthMask(false);
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        try {
            double time = EluClient.now() / 20.0;
            voidDome(time);
            threads(cam, time);
        } finally {
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            RenderSystem.enableCull();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.setProjectionMatrix(oldProjection, oldSorting);
            view.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
    }

    /** The void: near black, warm far down, a faint nebula, dust of stars; green once the branches are gathered. */
    private static void voidDome(double time) {
        float green = EluClient.green();
        int fragment = EluClient.fragment();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int rows = 12, cols = 32;
        float R = 200;
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                for (int[] q : new int[][] {{0, 0}, {0, 1}, {1, 1}, {1, 0}}) {
                    float th = Mth.PI * (i + q[0]) / rows, ph = Mth.TWO_PI * (j + q[1]) / cols;
                    float x = Mth.sin(th) * Mth.cos(ph), y = Mth.cos(th), z = Mth.sin(th) * Mth.sin(ph);
                    float low = smooth(.2f, -.8f, y);
                    float r = Mth.lerp(green, .025f + .05f * low, .01f), g = Mth.lerp(green, .022f + .025f * low, .05f + .03f * low),
                            bl = Mth.lerp(green, .03f + .01f * low, .035f);
                    switch (fragment) {
                        case EluWorld.FIGE -> {
                            // Your world's sky at the instant of the impact: red, burning low
                            r = .2f + .25f * low;
                            g = .05f + .06f * low;
                            bl = .04f;
                        }
                        case EluWorld.CENDRES -> {
                            r = .07f + .1f * low;
                            g = .045f + .03f * low;
                            bl = .04f;
                        }
                        case EluWorld.ENGLOUTI -> {
                            r = .01f;
                            g = .05f + .05f * (1 - low);
                            bl = .07f + .06f * (1 - low);
                        }
                        default -> {
                        }
                    }
                    b.addVertex(x * R, y * R, z * R).setColor(r, g, bl, 1f);
                }
            }
        }
        draw(b);
        // The nebula, faint, drifting
        additive();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, NEBULA);
        BufferBuilder nb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float drift = (float) (time * .002);
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                for (int[] q : new int[][] {{0, 0}, {0, 1}, {1, 1}, {1, 0}}) {
                    float th = Mth.PI * (i + q[0]) / rows, ph = Mth.TWO_PI * (j + q[1]) / cols;
                    float x = Mth.sin(th) * Mth.cos(ph), y = Mth.cos(th), z = Mth.sin(th) * Mth.sin(ph);
                    float tint = (.16f + .08f * green) * (fragment >= 0 ? .3f : 1);
                    nb.addVertex(x * R * .98f, y * R * .98f, z * R * .98f).setUv((j + q[1]) / (float) cols * 3 + drift, (i + q[0]) / (float) rows * 1.5f)
                            .setColor(Mth.lerp(green, .9f, .4f), Mth.lerp(green, .75f, 1f), Mth.lerp(green, .6f, .6f), tint);
                }
            }
        }
        draw(nb);
        // Dust of stars
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder sb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Random r = new Random(77);
        for (int i = 0; i < 900; i++) {
            float y = r.nextFloat() * 2 - 1, ph = r.nextFloat() * Mth.TWO_PI, rad = Mth.sqrt(1 - y * y);
            Vector3f d = new Vector3f(rad * Mth.cos(ph), y, rad * Mth.sin(ph));
            float s = .25f + r.nextFloat() * .6f;
            float tw = (float) (.5 + .5 * Math.sin(time * (1 + r.nextFloat() * 3) + i));
            float a = (.25f + .75f * r.nextFloat() * r.nextFloat()) * tw;
            quad(sb, new Vector3f(d).mul(R * .95f), d, s, 1, .95f, .85f, fragment == EluWorld.CENDRES ? a * .2f : a);
        }
        draw(sb);
        if (fragment == EluWorld.FIGE) {
            frozenPlanet(time);
        }
        RenderSystem.defaultBlendFunc();
    }

    /** Over the frozen world: the other world, stopped as it struck, filling a quarter of the sky, its glow held still. */
    private static void frozenPlanet(double time) {
        Vector3f dir = new Vector3f(.75f, .45f, .35f).normalize();
        float R = 190;
        Vector3f at = new Vector3f(dir).mul(R);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, GLOW);
        additive();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        texQuad(b, at, dir, 150, 1, .35f, .15f, .5f);
        texQuad(b, at, dir, 95, 1, .55f, .3f, .55f);
        draw(b);
        // Its dark body, lit at its rim
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder d = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        Vector3f right = new Vector3f(dir).cross(0, 1, 0).normalize(), up = new Vector3f(right).cross(dir).normalize();
        int segs = 64;
        float rad = 62;
        for (int i = 0; i < segs; i++) {
            float a0 = Mth.TWO_PI * i / segs, a1 = Mth.TWO_PI * (i + 1) / segs;
            Vector3f p0 = new Vector3f(at).add(new Vector3f(right).mul(Mth.cos(a0) * rad)).add(new Vector3f(up).mul(Mth.sin(a0) * rad));
            Vector3f p1 = new Vector3f(at).add(new Vector3f(right).mul(Mth.cos(a1) * rad)).add(new Vector3f(up).mul(Mth.sin(a1) * rad));
            float lit = .5f + .5f * Mth.cos(a0 - 2.2f);
            d.addVertex(at.x, at.y, at.z).setColor(.16f, .05f, .03f, 1f);
            d.addVertex(p0.x, p0.y, p0.z).setColor(.3f + .5f * lit, .08f + .12f * lit, .04f, 1f);
            d.addVertex(p1.x, p1.y, p1.z).setColor(.3f + .5f * lit, .08f + .12f * lit, .04f, 1f);
        }
        draw(d);
        // Cracks of fire across it
        additive();
        BufferBuilder c = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Random r = new Random(404);
        for (int k = 0; k < 26; k++) {
            float x0 = (r.nextFloat() - .5f) * rad * 1.4f, y0 = (r.nextFloat() - .5f) * rad * 1.4f;
            float ang = r.nextFloat() * Mth.TWO_PI, len = 6 + r.nextFloat() * 20, w = .5f + r.nextFloat();
            float x1 = x0 + Mth.cos(ang) * len, y1 = y0 + Mth.sin(ang) * len;
            if (x0 * x0 + y0 * y0 > rad * rad * .8f || x1 * x1 + y1 * y1 > rad * rad * .8f) {
                continue;
            }
            float nx = -Mth.sin(ang) * w, ny = Mth.cos(ang) * w;
            float pulse = (float) (.6 + .4 * Math.sin(time * .5 + k));
            for (float[] q : new float[][] {{x0 - nx, y0 - ny}, {x0 + nx, y0 + ny}, {x1 + nx, y1 + ny}, {x1 - nx, y1 - ny}}) {
                Vector3f v = new Vector3f(at).add(new Vector3f(dir).mul(-1)).add(new Vector3f(right).mul(q[0])).add(new Vector3f(up).mul(q[1]));
                c.addVertex(v.x, v.y, v.z).setColor(1, .5f, .15f, .8f * pulse);
            }
        }
        draw(c);
    }

    /** A square of the current texture facing {@code toward}, at {@code at}, {@code s} wide each way. */
    private static void texQuad(BufferBuilder b, Vector3f at, Vector3f toward, float s, float r, float g, float bl, float a) {
        Vector3f right = new Vector3f(toward).cross(0, 1, 0);
        if (right.lengthSquared() < 1e-4f) {
            right.set(1, 0, 0);
        }
        right.normalize().mul(s);
        Vector3f up = new Vector3f(right).cross(toward).normalize().mul(s);
        b.addVertex(at.x - right.x - up.x, at.y - right.y - up.y, at.z - right.z - up.z).setUv(0, 1).setColor(r, g, bl, a);
        b.addVertex(at.x + right.x - up.x, at.y + right.y - up.y, at.z + right.z - up.z).setUv(1, 1).setColor(r, g, bl, a);
        b.addVertex(at.x + right.x + up.x, at.y + right.y + up.y, at.z + right.z + up.z).setUv(1, 0).setColor(r, g, bl, a);
        b.addVertex(at.x - right.x + up.x, at.y - right.y + up.y, at.z - right.z + up.z).setUv(0, 0).setColor(r, g, bl, a);
    }

    /** A little square facing {@code toward} (the way from the camera) at {@code at}. */
    private static void quad(BufferBuilder b, Vector3f at, Vector3f toward, float s, float r, float g, float bl, float a) {
        Vector3f right = new Vector3f(toward).cross(0, 1, 0);
        if (right.lengthSquared() < 1e-4f) {
            right.set(1, 0, 0);
        }
        right.normalize().mul(s);
        Vector3f up = new Vector3f(right).cross(toward).normalize().mul(s);
        b.addVertex(at.x - right.x - up.x, at.y - right.y - up.y, at.z - right.z - up.z).setColor(r, g, bl, a);
        b.addVertex(at.x + right.x - up.x, at.y + right.y - up.y, at.z + right.z - up.z).setColor(r, g, bl, a);
        b.addVertex(at.x + right.x + up.x, at.y + right.y + up.y, at.z + right.z + up.z).setColor(r, g, bl, a);
        b.addVertex(at.x - right.x + up.x, at.y - right.y + up.y, at.z - right.z + up.z).setColor(r, g, bl, a);
    }

    /**
     * The threads: each a cubic curve from the loom out into the void (or, once gathered, from behind the throne), drawn as
     * a band facing the camera, its light flowing outwards; gold, turning green from the heart outwards after the hold.
     */
    private static void threads(Vec3 cam, double time) {
        int phase = EluClient.phase();
        float gathered = EluClient.gathered();
        float wave = EluClient.greenWave();
        float stress = EluClient.stress();
        float shown = EluClient.threadsShown();
        if (shown <= .01f) {
            return;
        }
        additive();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, THREAD);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float[] p = new float[12];
        float[][] pts = new float[SAMPLES + 1][3];
        float flow = (float) (time * .9);
        for (int i = 0; i < THREADS; i++) {
            float[] a = LOOM_SHAPE[i], c = TREE_SHAPE[i];
            for (int k = 0; k < 12; k++) {
                p[k] = Mth.lerp(gathered, a[k], c[k]);
            }
            // Before it is held: fraying, some snapping off as it fails
            float snap = 1;
            if (gathered < .01f && stress > 0) {
                float flick = (float) Math.sin(time * (3 + PHASE[i]) + PHASE[i] * 7);
                snap = 1 - stress * .55f * Math.max(0, flick);
            }
            for (int s = 0; s <= SAMPLES; s++) {
                float t = s / (float) SAMPLES, u = 1 - t;
                float w0 = u * u * u, w1 = 3 * u * u * t, w2 = 3 * u * t * t, w3 = t * t * t;
                pts[s][0] = w0 * p[0] + w1 * p[3] + w2 * p[6] + w3 * p[9];
                pts[s][1] = w0 * p[1] + w1 * p[4] + w2 * p[7] + w3 * p[10];
                pts[s][2] = w0 * p[2] + w1 * p[5] + w2 * p[8] + w3 * p[11];
                // A slow sway, alive
                float sway = (float) Math.sin(time * .4 + PHASE[i] + t * 4) * t * 6;
                pts[s][1] += sway;
            }
            float width = WIDTH[i] * (1 + .6f * gathered);
            for (int s = 0; s < SAMPLES; s++) {
                float t0 = s / (float) SAMPLES, t1 = (s + 1) / (float) SAMPLES;
                float[] c0 = colour(t0, wave, gathered), c1 = colour(t1, wave, gathered);
                float a0 = shown * snap * fade(t0), a1 = shown * snap * fade(t1);
                band(b, cam, pts[s], pts[s + 1], width * (1.4f - t0 * .6f), width * (1.4f - t1 * .6f), t0 * 6 - flow - PHASE[i], t1 * 6 - flow - PHASE[i],
                        c0, c1, a0, a1);
            }
        }
        draw(b);
        RenderSystem.defaultBlendFunc();
    }

    private static float fade(float t) {
        return smooth(0, .04f, t) * (1 - smooth(.75f, 1, t)) * .9f;
    }

    /** A thread's colour at {@code t} along it: gold, white near the loom; green where the wave has passed. */
    private static float[] colour(float t, float wave, float gathered) {
        float g = wave > 0 ? Math.max(gathered, 1 - smooth(wave - .12f, wave, t)) : gathered;
        float hot = 1 - smooth(0, .25f, t);
        float r = Mth.lerp(g, 1f, .35f + .3f * hot), gg = Mth.lerp(g, .72f + .25f * hot, 1f), bl = Mth.lerp(g, .38f + .5f * hot, .45f + .35f * hot);
        return new float[] {r, gg, bl};
    }

    /** One stretch of a band facing the camera, between two points. */
    private static void band(BufferBuilder b, Vec3 cam, float[] p0, float[] p1, float w0, float w1, float v0, float v1, float[] c0, float[] c1,
                             float a0, float a1) {
        float tx = p1[0] - p0[0], ty = p1[1] - p0[1], tz = p1[2] - p0[2];
        float mx = (p0[0] + p1[0]) * .5f - (float) cam.x, my = (p0[1] + p1[1]) * .5f - (float) cam.y, mz = (p0[2] + p1[2]) * .5f - (float) cam.z;
        float sx = ty * mz - tz * my, sy = tz * mx - tx * mz, sz = tx * my - ty * mx;
        float sl = Mth.sqrt(sx * sx + sy * sy + sz * sz);
        if (sl < 1e-5f || a0 + a1 < .005f) {
            return;
        }
        sx /= sl;
        sy /= sl;
        sz /= sl;
        float x0 = p0[0] - (float) cam.x, y0 = p0[1] - (float) cam.y, z0 = p0[2] - (float) cam.z;
        float x1 = p1[0] - (float) cam.x, y1 = p1[1] - (float) cam.y, z1 = p1[2] - (float) cam.z;
        b.addVertex(x0 - sx * w0, y0 - sy * w0, z0 - sz * w0).setUv(0, v0).setColor(c0[0], c0[1], c0[2], a0);
        b.addVertex(x0 + sx * w0, y0 + sy * w0, z0 + sz * w0).setUv(1, v0).setColor(c0[0], c0[1], c0[2], a0);
        b.addVertex(x1 + sx * w1, y1 + sy * w1, z1 + sz * w1).setUv(1, v1).setColor(c1[0], c1[1], c1[2], a1);
        b.addVertex(x1 - sx * w1, y1 - sy * w1, z1 - sz * w1).setUv(0, v1).setColor(c1[0], c1[1], c1[2], a1);
    }

    // ---------------------------------------------------------------- in the world (in front of it, hidden by it)

    /** Drawn after the world: the loom's heart and rings, the explosions, the clocks, the archives' screen. */
    static void renderNear(RenderLevelStageEvent event) {
        Camera camera = event.getCamera();
        Vec3 cam = camera.getPosition();
        Matrix4fStack view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.set(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        Matrix4f oldProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting oldSorting = RenderSystem.getVertexSorting();
        Matrix4f far = new Matrix4f(event.getProjectionMatrix());
        float n = .05f, f = 3000;
        far.m22(-(f + n) / (f - n)).m32(-2 * f * n / (f - n));
        RenderSystem.setProjectionMatrix(far, VertexSorting.DISTANCE_TO_ORIGIN);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        try {
            double time = EluClient.now() / 20.0;
            if (Math.abs(cam.x) < 40 && cam.z < -80 && cam.z > -215) {
                clocks(cam, time);
                timeline(cam, time);
            }
            if (EluClient.fragment() < 0) {
                loomLight(cam, time);
            }
        } finally {
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.setProjectionMatrix(oldProjection, oldSorting);
            view.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
        // The explosions over everything (no depth: they fill the space)
        float boom = EluClient.blast();
        if (boom > 0) {
            view.pushMatrix();
            view.set(event.getModelViewMatrix());
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(far, VertexSorting.DISTANCE_TO_ORIGIN);
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.enableBlend();
            try {
                blast(cam, boom, EluClient.blastGreen());
            } finally {
                RenderSystem.defaultBlendFunc();
                RenderSystem.disableBlend();
                RenderSystem.enableDepthTest();
                RenderSystem.depthMask(true);
                RenderSystem.setProjectionMatrix(oldProjection, oldSorting);
                view.popMatrix();
                RenderSystem.applyModelViewMatrix();
            }
        }
    }

    /** A square of {@code texture} facing the camera, {@code half} wide each way, at {@code at} (world). */
    private static void billboard(BufferBuilder b, Vec3 cam, double x, double y, double z, float half, float r, float g, float bl, float a) {
        Vector3f to = new Vector3f((float) (x - cam.x), (float) (y - cam.y), (float) (z - cam.z));
        if (to.lengthSquared() < 1e-6f) {
            to.set(0, 0, 1);
        }
        to.normalize();
        Vector3f right = new Vector3f(to).cross(0, 1, 0);
        if (right.lengthSquared() < 1e-4f) {
            right.set(1, 0, 0);
        }
        right.normalize().mul(half);
        Vector3f up = new Vector3f(right).cross(to).normalize().mul(half);
        float cx = (float) (x - cam.x), cy = (float) (y - cam.y), cz = (float) (z - cam.z);
        float[][] corners = {{-1, -1, 0, 1}, {1, -1, 1, 1}, {1, 1, 1, 0}, {-1, 1, 0, 0}};
        for (float[] q : corners) {
            b.addVertex(cx + right.x * q[0] + up.x * q[1], cy + right.y * q[0] + up.y * q[1], cz + right.z * q[0] + up.z * q[1]).setUv(q[2], q[3])
                    .setColor(r, g, bl, a);
        }
    }

    /** The loom's heart (pulsing, brighter as it fails and as it is held) and its rings of light turning round it. */
    private static void loomLight(Vec3 cam, double time) {
        float alive = EluClient.loomAlive();
        if (alive <= .01f) {
            return;
        }
        float stress = EluClient.stress(), grip = EluClient.grip(), green = EluClient.greenWave() > 0 ? 1 : 0;
        float pulse = (float) (.8 + .2 * Math.sin(time * (2 + 6 * stress)));
        additive();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, GLOW);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        Vec3 h = EluWorld.HEART;
        float r = Mth.lerp(green, 1, .4f), g = Mth.lerp(green, .8f, 1), bl = Mth.lerp(green, .5f, .55f);
        billboard(b, cam, h.x, h.y, h.z, (7 + 5 * stress + 4 * grip) * pulse, r, g, bl, .55f * alive);
        billboard(b, cam, h.x, h.y, h.z, (2.5f + 2 * grip) * pulse, 1, .97f, .9f, .9f * alive);
        billboard(b, cam, LOOM.x, LOOM.y, LOOM.z, 34 * pulse, r, g * .9f, bl * .8f, .22f * alive);
        draw(b);
        // The rings
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder rb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int segs = 96;
        for (int k = 0; k < 5; k++) {
            float y = 46 + k * 15, rad = 21 + k % 2 * 2.5f;
            float spin = (float) (time * (k % 2 == 0 ? .35 : -.28) * (1 + stress * 2));
            float tilt = .06f * (k - 2);
            for (int s = 0; s < segs; s++) {
                float a0 = Mth.TWO_PI * s / segs + spin, a1 = Mth.TWO_PI * (s + 1) / segs + spin;
                // A dashed ring: bright arcs, dark gaps
                float on = Mth.sin(a0 * 3 - spin * 2) > -.2f ? 1 : .15f;
                float a = .5f * alive * on;
                for (int q = 0; q < 4; q++) {
                    float ang = q == 0 || q == 3 ? a0 : a1;
                    float w = q < 2 ? -.35f : .35f;
                    float x = LOOM.x + Mth.cos(ang) * rad, z = LOOM.z + Mth.sin(ang) * rad;
                    float yy = y + Mth.sin(ang) * rad * tilt + w;
                    rb.addVertex((float) (x - cam.x), (float) (yy - cam.y), (float) (z - cam.z)).setColor(r, g, bl, a);
                }
            }
        }
        draw(rb);
        RenderSystem.defaultBlendFunc();
    }

    /** An explosion: a sphere of light racing out from the heart, a flash at its middle (gold, or green). */
    private static void blast(Vec3 cam, float k, boolean green) {
        additive();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        Vec3 h = green ? new Vec3(LOOM.x, LOOM.y, LOOM.z) : EluWorld.HEART;
        float r = green ? .45f : 1, g = green ? 1 : .82f, bl = green ? .55f : .55f;
        float reach = 8 + 420 * (1 - (1 - k) * (1 - k) * (1 - k));
        float fade = 1 - smooth(.55f, 1, k);
        RenderSystem.setShaderTexture(0, SHOCK);
        BufferBuilder s = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        billboard(s, cam, h.x, h.y, h.z, reach, r, g, bl, fade);
        billboard(s, cam, h.x, h.y, h.z, reach * .7f, 1, .97f, .9f, fade * .6f);
        draw(s);
        RenderSystem.setShaderTexture(0, GLOW);
        BufferBuilder c = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        billboard(c, cam, h.x, h.y, h.z, 30 + 160 * k, r, g, bl, fade * .8f);
        billboard(c, cam, h.x, h.y, h.z, 12 + 40 * k, 1, 1, .95f, fade);
        draw(c);
        RenderSystem.defaultBlendFunc();
    }

    // ---------------------------------------------------------------- the bureau's clocks and screen

    /** The clocks: cream faces, twelve marks, their hands running backwards. */
    private static void clocks(Vec3 cam, double time) {
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        int clock = EluClient.scene().clock();
        boolean found = EluClient.has(Elu.F_CLOCK);
        for (int k = 0; k < EluWorld.CLOCK_FACES.length; k++) {
            Vec3 c = EluWorld.CLOCK_FACES[k];
            float face = k % 2 == 0 ? 1 : -1;
            float cx = (float) (c.x - cam.x), cy = (float) (c.y - cam.y), cz = (float) (c.z - cam.z);
            if (cx * cx + cy * cy + cz * cz > 60 * 60) {
                continue;
            }
            float rad = .42f;
            int segs = 24;
            for (int s = 0; s < segs; s++) {
                float a0 = Mth.TWO_PI * s / segs, a1 = Mth.TWO_PI * (s + 1) / segs;
                tri(b, cx, cy, cz, cx, cy + Mth.sin(a0) * rad, cz + Mth.cos(a0) * rad * face, cx, cy + Mth.sin(a1) * rad, cz + Mth.cos(a1) * rad * face,
                        .93f, .88f, .76f, 1);
                // Its brass rim
                float ro = rad + .06f;
                tri(b, cx, cy + Mth.sin(a0) * rad, cz + Mth.cos(a0) * rad * face, cx, cy + Mth.sin(a0) * ro, cz + Mth.cos(a0) * ro * face,
                        cx, cy + Mth.sin(a1) * ro, cz + Mth.cos(a1) * ro * face, .72f, .52f, .22f, 1);
                tri(b, cx, cy + Mth.sin(a0) * rad, cz + Mth.cos(a0) * rad * face, cx, cy + Mth.sin(a1) * ro, cz + Mth.cos(a1) * ro * face,
                        cx, cy + Mth.sin(a1) * rad, cz + Mth.cos(a1) * rad * face, .72f, .52f, .22f, 1);
            }
            float ox = cx + face * .01f;
            for (int m = 0; m < 12; m++) {
                float a = Mth.TWO_PI * m / 12;
                hand(b, ox, cy, cz, a, rad * .82f, rad * .95f, .02f, face, .15f, .12f, .1f);
            }
            // Backwards (the minute hand fast, the hour hand slow), but for one: the one running forwards; all of them
            // once it is found
            float way = found || k == clock ? 1 : -1;
            float minutes = (float) (way * time * .9 + k * 1.7), hours = minutes / 12 + k;
            hand(b, ox + face * .01f, cy, cz, minutes, 0, rad * .8f, .025f, face, .1f, .08f, .07f);
            hand(b, ox + face * .01f, cy, cz, hours, 0, rad * .5f, .035f, face, .1f, .08f, .07f);
        }
        draw(b);
    }

    private static void tri(BufferBuilder b, float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2,
                            float r, float g, float bl, float a) {
        b.addVertex(x0, y0, z0).setColor(r, g, bl, a);
        b.addVertex(x1, y1, z1).setColor(r, g, bl, a);
        b.addVertex(x2, y2, z2).setColor(r, g, bl, a);
    }

    /** A clock's hand (or a mark): from {@code from} to {@code to} out from the middle, at angle {@code a}, on a wall facing x. */
    private static void hand(BufferBuilder b, float x, float cy, float cz, float a, float from, float to, float w, float face, float r, float g, float bl) {
        float dy = Mth.cos(a), dz = Mth.sin(a) * face;
        float ny = -dz, nz = dy;
        float y0 = cy + dy * from, z0 = cz + dz * from, y1 = cy + dy * to, z1 = cz + dz * to;
        tri(b, x, y0 - ny * w, z0 - nz * w, x, y0 + ny * w, z0 + nz * w, x, y1 + ny * w, z1 + nz * w, r, g, bl, 1);
        tri(b, x, y0 - ny * w, z0 - nz * w, x, y1 + ny * w, z1 + nz * w, x, y1 - ny * w, z1 - nz * w, r, g, bl, 1);
    }

    /**
     * The archives' screen: the timeline, an amber line running across it, branches splitting off it, growing, and
     * cut away (a flash, gone) one after another.
     */
    private static void timeline(Vec3 cam, double time) {
        float x = EluWorld.TIMELINE_X - (float) cam.x;
        float y0 = EluWorld.TIMELINE_Y0, y1 = EluWorld.TIMELINE_Y1, z0 = EluWorld.TIMELINE_Z0, z1 = EluWorld.TIMELINE_Z1;
        if (Math.abs(cam.z - (z0 + z1) / 2) > 60) {
            return;
        }
        additive();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float mid = (y0 + y1) / 2;
        int steps = 60;
        for (int s = 0; s < steps; s++) {
            float t0 = s / (float) steps, t1 = (s + 1) / (float) steps;
            float za = z0 + (z1 - z0) * t0, zb = z0 + (z1 - z0) * t1;
            float ya = mid + (float) Math.sin(t0 * 9 + time * .3) * .25f, yb = mid + (float) Math.sin(t1 * 9 + time * .3) * .25f;
            segment(b, x, ya, za, yb, zb, .06f, 1, .55f, .15f, .95f, cam);
            segment(b, x, ya, za, yb, zb, .2f, 1, .45f, .1f, .25f, cam);
        }
        Random r = new Random(31);
        for (int k = 0; k < 22; k++) {
            float period = 4 + r.nextFloat() * 5, offset = r.nextFloat() * period;
            float life = (float) (((time + offset) % period) / period);
            float t = r.nextFloat();
            float zs = z0 + (z1 - z0) * t, ys = mid + (float) Math.sin(t * 9 + time * .3) * .25f;
            float dir = r.nextBoolean() ? 1 : -1;
            float len = Math.min(life / .7f, 1) * (1.5f + r.nextFloat() * 2.5f);
            float pruned = smooth(.75f, .8f, life);
            float gone = smooth(.8f, .95f, life);
            float a = 1 - gone;
            if (a <= .01f) {
                continue;
            }
            float ze = zs + len * .8f, ye = ys + dir * len * .7f;
            float cr = 1, cg = Mth.lerp(pruned, .6f, .2f), cb = Mth.lerp(pruned, .2f, .1f);
            segment(b, x, ys, zs, ye, ze, .045f + pruned * .05f, cr, cg, cb, .9f * a, cam);
            segment(b, x, ys, zs, ye, ze, .18f, cr, cg, cb, .2f * a, cam);
        }
        draw(b);
        RenderSystem.defaultBlendFunc();
    }

    /** A line drawn flat on the archives' screen (a wall facing +x). */
    private static void segment(BufferBuilder b, float x, float ya, float za, float yb, float zb, float w, float r, float g, float bl, float a, Vec3 cam) {
        float dy = yb - ya, dz = zb - za, l = Mth.sqrt(dy * dy + dz * dz);
        if (l < 1e-5f) {
            return;
        }
        float ny = -dz / l * w, nz = dy / l * w;
        float oy = (float) cam.y, oz = (float) cam.z;
        b.addVertex(x, ya - ny - oy, za - nz - oz).setColor(r, g, bl, a);
        b.addVertex(x, ya + ny - oy, za + nz - oz).setColor(r, g, bl, a);
        b.addVertex(x, yb + ny - oy, zb + nz - oz).setColor(r, g, bl, a);
        b.addVertex(x, yb - ny - oy, zb - nz - oz).setColor(r, g, bl, a);
    }

    private static Matrix4f lastView, lastProjection;
    private static Vec3 lastCam;

    /** The view drawn last (for finding the heart on the screen). */
    static void remember(RenderLevelStageEvent event) {
        lastView = new Matrix4f(event.getModelViewMatrix());
        lastProjection = new Matrix4f(event.getProjectionMatrix());
        lastCam = event.getCamera().getPosition();
    }

    /** The loom's heart on the screen (-1 to 1 each way), or null when behind. */
    static float[] heartOnScreen() {
        return lastView == null ? null : heartOnScreen(lastView, lastProjection, lastCam);
    }

    /** Whether the loom's heart is in sight, for the lens: its place on the screen (-1 to 1), or null. */
    static float[] heartOnScreen(Matrix4f view, Matrix4f projection, Vec3 cam) {
        org.joml.Vector4f v = new org.joml.Vector4f((float) (EluWorld.HEART.x - cam.x), (float) (EluWorld.HEART.y - cam.y), (float) (EluWorld.HEART.z - cam.z), 1);
        view.transform(v);
        projection.transform(v);
        if (v.w <= .01f) {
            return null;
        }
        return new float[] {v.x / v.w, v.y / v.w};
    }
}
