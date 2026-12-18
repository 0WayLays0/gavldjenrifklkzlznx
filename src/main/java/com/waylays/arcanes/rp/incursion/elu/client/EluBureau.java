package com.waylays.arcanes.rp.incursion.elu.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.rp.incursion.elu.Elu;
import com.waylays.arcanes.rp.incursion.elu.EluWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;

import java.util.Random;

/**
 * The Bureau des Temps' moving parts, drawn over its blocks for the chosen one (see {@link Elu}): the Horloger (an orange
 * hologram flickering, a clock for a face, its hands running forwards); the time doors (ovals of orange light turning);
 * the waiting hall's board calling the numbers; the archives' aisle numbers; the golden threads in the fragments of
 * other worlds; the projection room's film (a world, the other one striking it, the branches cut, then the levers'
 * order); the control room's screens; the glass lift's floor rising with them.
 */
final class EluBureau {
    private static final ResourceLocation GLOW = ArcanesOublies.id("textures/environment/incursion/glow.png");
    private static final ResourceLocation THREAD = ArcanesOublies.id("textures/environment/elu/thread.png");
    private static final ResourceLocation FIGURE = ArcanesOublies.id("textures/environment/elu/horloger.png");
    private static final ResourceLocation WORLD = ArcanesOublies.id("textures/environment/incursion/world_day.png");
    private static final ResourceLocation OTHER = ArcanesOublies.id("textures/environment/incursion/world_lava.png");
    /** The film: when the levers' order is shown (each lever lit, then dark), twice. */
    static final int CODE_FROM = 640, CODE_SLOT = 45, CODE_LIT = 32, CODE_AGAIN = CODE_FROM + 4 * CODE_SLOT, CODE_FAST = 16, CODE_TO = CODE_AGAIN + 4 * CODE_FAST;
    private static final Random RANDOM = new Random();
    /** Where the Horloger appears when he speaks away from his own places (in front of the chosen one, a little aside). */
    private static Vec3 anchor;
    private static boolean anchorWanted;
    private static double anchorAt = -1000;

    private EluBureau() {}

    /** The Horloger begins to speak: he appears before the chosen one (if he has no place of his own here). */
    static void horlogerSpeaks() {
        anchorWanted = true;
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

    private static float smooth(float a, float b, float x) {
        return EluClient.smooth(a, b, x);
    }

    static void render(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        Vec3 cam = event.getCamera().getPosition();
        Matrix4fStack view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.set(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        try {
            double time = EluClient.now() / 20.0;
            int p = EluClient.phase();
            if (anchorWanted) {
                anchorWanted = false;
                Vec3 look = mc.player.getLookAngle();
                Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
                Vec3 right = new Vec3(-flat.z, 0, flat.x);
                anchor = mc.player.position().add(flat.scale(3.4)).add(right.scale(1.3));
                anchorAt = EluClient.now();
            }
            doors(cam, time, p);
            threads(cam, time, p);
            if (p == Elu.ELEVATOR && EluClient.step() == 1) {
                cabin(cam, mc.player.getPosition(mc.getTimer().getGameTimeDeltaPartialTick(false)));
            }
            if (p == Elu.THEATER && EluClient.step() == 1) {
                film(cam, time, EluClient.t());
            }
            horloger(cam, time, p);
            words(mc, cam, time, p);
        } finally {
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            view.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
    }

    // ---------------------------------------------------------------- the Horloger

    /** Where the Horloger stands now. */
    static Vec3 horlogerAt() {
        int p = EluClient.phase(), s = EluClient.step();
        float t = EluClient.t();
        Minecraft mc = Minecraft.getInstance();
        return switch (p) {
            case Elu.ARRIVAL -> new Vec3(6.5, 64, -238.5);
            case Elu.WAITING -> s == 0 ? new Vec3(6.5, 64, -238.5) : s == 1 && t < Elu.BOARD_TIME + 150 ? new Vec3(-2.5, 64, -228.5) : new Vec3(2.8, 64, -208.5);
            case Elu.TRIBUNAL -> s == 2 ? EluWorld.TRIBUNAL_DOOR.add(2.6, 0, -.5) : anchorOr(new Vec3(3.5, 64, -80.5));
            case Elu.HUB -> new Vec3(202.8, 64, 2.6);
            case Elu.FRAGMENT -> {
                int f = Mth.clamp(EluClient.fragment(), 0, 2);
                yield EluWorld.FRAGMENT_DOORS[f].add(1.2, 0, 2.6);
            }
            case Elu.ELEVATOR -> s == 1 && mc.player != null ? mc.player.position().add(.95, 0, .95) : new Vec3(55.5, 64, 58.5);
            case Elu.THEATER -> new Vec3(63.5, EluWorld.TOWER_TOP + 1, 55.5);
            case Elu.CONTROL -> new Vec3(55.5, EluWorld.TOWER_TOP + 1, 76.5);
            case Elu.DOOR -> new Vec3(3.2, 64, -37.8);
            default -> anchorOr(null);
        };
    }

    private static Vec3 anchorOr(Vec3 or) {
        return anchor != null && EluClient.now() - anchorAt < 260 ? anchor : or;
    }

    /** How much the Horloger is seen now (0: gone). */
    private static float horlogerShown(int p) {
        if (p == Elu.ARRIVAL) {
            return smooth(140, 190, EluClient.t());
        }
        if (p == Elu.DOOR) {
            // Fading as he says goodbye, gone as the door opens
            return 1 - smooth(Elu.DOOR_OPENS - 30, Elu.DOOR_OPENS + 10, EluClient.t());
        }
        if (p == Elu.CORRIDOR || p == Elu.ARCHIVES || p == Elu.TRIBUNAL && EluClient.step() < 2) {
            float since = (float) (EluClient.now() - anchorAt);
            return anchor == null ? 0 : smooth(0, 10, since) * (1 - smooth(220, 260, since));
        }
        return p >= Elu.WAITING && p <= Elu.CONTROL ? 1 : 0;
    }

    /** The Horloger: a hologram of a man in a suit, orange, flickering, slices of him slipping; a clock for a face. */
    private static void horloger(Vec3 cam, double time, int p) {
        float shown = horlogerShown(p);
        Vec3 at = horlogerAt();
        if (shown <= .01f || at == null || at.distanceToSqr(cam) > 80 * 80) {
            return;
        }
        float flick = (float) (.78 + .14 * Math.sin(time * 23) * Math.sin(time * 7.3) + (RANDOM.nextFloat() < .03f ? -.5f : 0));
        float a = shown * Mth.clamp(flick, 0, 1);
        // Turned to the camera about the vertical only
        float dx = (float) (cam.x - at.x), dz = (float) (cam.z - at.z);
        float len = Mth.sqrt(dx * dx + dz * dz);
        if (len < 1e-3f) {
            return;
        }
        float rx = -dz / len, rz = dx / len;
        float bx = (float) (at.x - cam.x), by = (float) (at.y - cam.y), bz = (float) (at.z - cam.z);
        additive();
        // His body, in slices (some slipping sideways now and then)
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, FIGURE);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        int slices = 14;
        float w = .55f, h = 1.62f;
        Random r = new Random((long) (time * 8));
        for (int i = 0; i < slices; i++) {
            float v0 = i / (float) slices, v1 = (i + 1) / (float) slices;
            float slip = r.nextFloat() < .12f ? (r.nextFloat() - .5f) * .25f : 0;
            float y0 = by + h * (1 - v1), y1 = by + h * (1 - v0);
            float x0 = bx + rx * (-w + slip), z0 = bz + rz * (-w + slip), x1 = bx + rx * (w + slip), z1 = bz + rz * (w + slip);
            float sa = a * (i % 2 == 0 ? 1 : .82f);
            b.addVertex(x0, y0, z0).setUv(0, v1).setColor(1, .62f, .3f, sa);
            b.addVertex(x1, y0, z1).setUv(1, v1).setColor(1, .62f, .3f, sa);
            b.addVertex(x1, y1, z1).setUv(1, v0).setColor(1, .62f, .3f, sa);
            b.addVertex(x0, y1, z0).setUv(0, v0).setColor(1, .62f, .3f, sa);
        }
        draw(b);
        // A glow about him, the projector's ring at his feet
        RenderSystem.setShaderTexture(0, GLOW);
        BufferBuilder g = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        flat(g, bx, by + .9f, bz, rx, rz, 1.4f, 1.6f, 1, .5f, .2f, .22f * a);
        flat(g, bx, by + 1.85f, bz, rx, rz, .55f, .55f, 1, .75f, .4f, .35f * a);
        float ry = by + .03f;
        g.addVertex(bx - .7f, ry, bz - .7f).setUv(0, 0).setColor(1, .55f, .2f, .5f * a);
        g.addVertex(bx + .7f, ry, bz - .7f).setUv(1, 0).setColor(1, .55f, .2f, .5f * a);
        g.addVertex(bx + .7f, ry, bz + .7f).setUv(1, 1).setColor(1, .55f, .2f, .5f * a);
        g.addVertex(bx - .7f, ry, bz + .7f).setUv(0, 1).setColor(1, .55f, .2f, .5f * a);
        draw(g);
        // His face: a clock, its hands running forwards (the only clock here that ever did)
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder c = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        float cy = by + h + .24f, rad = .27f;
        // Towards the camera a hair, so it is over the glow
        float fx = bx + dx / len * .02f, fz = bz + dz / len * .02f;
        int segs = 28;
        for (int i = 0; i < segs; i++) {
            float a0 = Mth.TWO_PI * i / segs, a1 = Mth.TWO_PI * (i + 1) / segs;
            tri(c, fx, cy, fz, fx + rx * Mth.cos(a0) * rad, cy + Mth.sin(a0) * rad, fz + rz * Mth.cos(a0) * rad,
                    fx + rx * Mth.cos(a1) * rad, cy + Mth.sin(a1) * rad, fz + rz * Mth.cos(a1) * rad, 1, .78f, .5f, .55f * a);
            float ro = rad + .045f;
            tri(c, fx + rx * Mth.cos(a0) * rad, cy + Mth.sin(a0) * rad, fz + rz * Mth.cos(a0) * rad,
                    fx + rx * Mth.cos(a0) * ro, cy + Mth.sin(a0) * ro, fz + rz * Mth.cos(a0) * ro,
                    fx + rx * Mth.cos(a1) * ro, cy + Mth.sin(a1) * ro, fz + rz * Mth.cos(a1) * ro, 1, .6f, .25f, .9f * a);
        }
        for (int m = 0; m < 12; m++) {
            float ang = Mth.TWO_PI * m / 12;
            hand(c, fx, cy, fz, rx, rz, ang, rad * .78f, rad * .95f, .018f, 1, .9f, .7f, a);
        }
        float minutes = (float) (time * 1.4), hours = minutes / 12;
        hand(c, fx, cy, fz, rx, rz, minutes, 0, rad * .8f, .022f, 1, .95f, .85f, a);
        hand(c, fx, cy, fz, rx, rz, hours, 0, rad * .5f, .03f, 1, .95f, .85f, a);
        draw(c);
        RenderSystem.defaultBlendFunc();
    }

    /** A square of the current texture standing upright, turned to the camera (right = rx, rz). */
    private static void flat(BufferBuilder b, float x, float y, float z, float rx, float rz, float hw, float hh, float r, float g, float bl, float a) {
        b.addVertex(x - rx * hw, y - hh, z - rz * hw).setUv(0, 1).setColor(r, g, bl, a);
        b.addVertex(x + rx * hw, y - hh, z + rz * hw).setUv(1, 1).setColor(r, g, bl, a);
        b.addVertex(x + rx * hw, y + hh, z + rz * hw).setUv(1, 0).setColor(r, g, bl, a);
        b.addVertex(x - rx * hw, y + hh, z - rz * hw).setUv(0, 0).setColor(r, g, bl, a);
    }

    private static void tri(BufferBuilder b, float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2,
                            float r, float g, float bl, float a) {
        b.addVertex(x0, y0, z0).setColor(r, g, bl, a);
        b.addVertex(x1, y1, z1).setColor(r, g, bl, a);
        b.addVertex(x2, y2, z2).setColor(r, g, bl, a);
    }

    /** A clock's hand (or mark) on a face turned to the camera: from {@code from} to {@code to} out, at angle {@code ang}. */
    private static void hand(BufferBuilder b, float x, float cy, float z, float rx, float rz, float ang, float from, float to, float w,
                             float r, float g, float bl, float a) {
        float dh = Mth.sin(ang), dv = Mth.cos(ang);
        float nh = -dv, nv = dh;
        float h0 = dh * from, v0 = dv * from, h1 = dh * to, v1 = dv * to;
        float ax = x + rx * (h0 - nh * w), ay = cy + v0 - nv * w, az = z + rz * (h0 - nh * w);
        float bx = x + rx * (h0 + nh * w), by = cy + v0 + nv * w, bz = z + rz * (h0 + nh * w);
        float cx = x + rx * (h1 + nh * w), cyy = cy + v1 + nv * w, cz = z + rz * (h1 + nh * w);
        float dx = x + rx * (h1 - nh * w), dy = cy + v1 - nv * w, dz = z + rz * (h1 - nh * w);
        tri(b, ax, ay, az, bx, by, bz, cx, cyy, cz, r, g, bl, a);
        tri(b, ax, ay, az, cx, cyy, cz, dx, dy, dz, r, g, bl, a);
    }

    // ---------------------------------------------------------------- the time doors

    /** The time doors open now: where, facing x or z, how open (0 to 1). */
    private static void doors(Vec3 cam, double time, int p) {
        int s = EluClient.step();
        Elu.Scene scene = EluClient.scene();
        if (p == Elu.TRIBUNAL && s == 2) {
            door(cam, time, EluWorld.TRIBUNAL_DOOR, false, smooth(0, 30, EluClient.t()));
        } else if (p == Elu.HUB) {
            for (int k = 0; k < 4; k++) {
                boolean open = k < 3 ? !scene.thread(k) : scene.threads() == 3;
                Vec3 d = EluWorld.HUB_DOORS[k];
                // Set into the wall, a little back from the opening's middle
                Vec3 in = d.add(EluWorld.HUB.subtract(d).normalize().scale(-.3));
                door(cam, time, in, k % 2 == 1, open ? 1 : .12f);
            }
        } else if (p == Elu.FRAGMENT) {
            int f = EluClient.fragment();
            if (f >= 0) {
                door(cam, time, EluWorld.FRAGMENT_DOORS[f], true, 1);
            }
        } else if (p == Elu.CONTROL && s == 1) {
            door(cam, time, EluWorld.CONTROL_DOOR, false, smooth(0, 40, EluClient.t()));
        } else if (p == Elu.ELEVATOR && s == 0) {
            // Where one came out of the hall of doors
            door(cam, time, EluWorld.TOWER_BASE.add(-2.2, 0, 0), true, 1 - smooth(10, 60, EluClient.t()));
        }
    }

    /**
     * A time door: an upright oval of orange light, bands of it turning, a bright rim, a glow about it. {@code alongX}: it
     * faces along x (its oval spans z).
     */
    private static void door(Vec3 cam, double time, Vec3 at, boolean alongX, float open) {
        if (open <= .01f || at.distanceToSqr(cam) > 120 * 120) {
            return;
        }
        float cx = (float) (at.x - cam.x), cy = (float) (at.y + 2.1 - cam.y), cz = (float) (at.z - cam.z);
        float ux = alongX ? 0 : 1, uz = alongX ? 1 : 0;
        float rw = 1.45f * Math.min(1, open * 1.4f), rh = 2.15f * Math.min(1, open * 1.15f);
        float dim = open < .2f ? open * 4 : 1;
        additive();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int rings = 9, segs = 48;
        for (int ri = 0; ri < rings; ri++) {
            float r0 = ri / (float) rings, r1 = (ri + 1) / (float) rings;
            for (int si = 0; si < segs; si++) {
                float a0 = Mth.TWO_PI * si / segs, a1 = Mth.TWO_PI * (si + 1) / segs;
                float swirl = (float) (.5 + .5 * Math.sin(a0 * 3 + time * 3.5 - r0 * 9));
                float al = dim * (.12f + .38f * swirl) * (.4f + .6f * r0);
                float g = .45f + .35f * (1 - r0);
                for (float[] q : new float[][] {{r0, a0}, {r1, a0}, {r1, a1}, {r0, a1}}) {
                    float h = Mth.cos(q[1]) * q[0] * rw, v = Mth.sin(q[1]) * q[0] * rh;
                    b.addVertex(cx + ux * h, cy + v, cz + uz * h).setColor(1, g, .18f, al);
                }
            }
        }
        // The rim
        for (int si = 0; si < segs * 2; si++) {
            float a0 = Mth.PI * si / segs, a1 = Mth.PI * (si + 1) / segs;
            float flick = (float) (.75 + .25 * Math.sin(a0 * 7 - time * 6));
            for (float[] q : new float[][] {{.94f, a0}, {1.06f, a0}, {1.06f, a1}, {.94f, a1}}) {
                float h = Mth.cos(q[1]) * q[0] * rw, v = Mth.sin(q[1]) * q[0] * rh;
                b.addVertex(cx + ux * h, cy + v, cz + uz * h).setColor(1, .85f, .55f, .9f * dim * flick);
            }
        }
        draw(b);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, GLOW);
        BufferBuilder g = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float gw = rw * 2.2f, gh = rh * 1.9f;
        g.addVertex(cx - ux * gw, cy - gh, cz - uz * gw).setUv(0, 1).setColor(1, .5f, .15f, .45f * dim);
        g.addVertex(cx + ux * gw, cy - gh, cz + uz * gw).setUv(1, 1).setColor(1, .5f, .15f, .45f * dim);
        g.addVertex(cx + ux * gw, cy + gh, cz + uz * gw).setUv(1, 0).setColor(1, .5f, .15f, .45f * dim);
        g.addVertex(cx - ux * gw, cy + gh, cz - uz * gw).setUv(0, 0).setColor(1, .5f, .15f, .45f * dim);
        draw(g);
        RenderSystem.defaultBlendFunc();
    }

    // ---------------------------------------------------------------- the golden threads

    /** In a fragment of another world, its golden thread (until it is taken): strands of light twisting about each other. */
    private static void threads(Vec3 cam, double time, int p) {
        int f = EluClient.fragment();
        if (p != Elu.FRAGMENT || f < 0 || EluClient.scene().thread(f)) {
            return;
        }
        Vec3 at = EluWorld.THREADS[f];
        float bob = (float) Math.sin(time * 1.3) * .12f;
        float cx = (float) (at.x - cam.x), cy = (float) (at.y - cam.y) + bob, cz = (float) (at.z - cam.z);
        additive();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, THREAD);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        // Each strand: a band turned to the camera, winding up about the middle
        Vec3 toCam = cam.subtract(at).normalize();
        for (int strand = 0; strand < 3; strand++) {
            int steps = 24;
            for (int s = 0; s < steps; s++) {
                float t0 = s / (float) steps, t1 = (s + 1) / (float) steps;
                float a0 = (float) (t0 * 9 + time * 2.4 + strand * Mth.TWO_PI / 3), a1 = (float) (t1 * 9 + time * 2.4 + strand * Mth.TWO_PI / 3);
                float rad0 = .32f * Mth.sin(t0 * Mth.PI), rad1 = .32f * Mth.sin(t1 * Mth.PI);
                Vec3 p0 = new Vec3(cx + Mth.cos(a0) * rad0, cy - 1.1 + t0 * 2.4, cz + Mth.sin(a0) * rad0);
                Vec3 p1 = new Vec3(cx + Mth.cos(a1) * rad1, cy - 1.1 + t1 * 2.4, cz + Mth.sin(a1) * rad1);
                Vec3 side = p1.subtract(p0).cross(toCam).normalize().scale(.07);
                float al = .9f * Mth.sin(t0 * Mth.PI);
                b.addVertex((float) (p0.x - side.x), (float) (p0.y - side.y), (float) (p0.z - side.z)).setUv(0, t0 * 2).setColor(1, .82f, .35f, al);
                b.addVertex((float) (p0.x + side.x), (float) (p0.y + side.y), (float) (p0.z + side.z)).setUv(1, t0 * 2).setColor(1, .82f, .35f, al);
                b.addVertex((float) (p1.x + side.x), (float) (p1.y + side.y), (float) (p1.z + side.z)).setUv(1, t1 * 2).setColor(1, .82f, .35f, al);
                b.addVertex((float) (p1.x - side.x), (float) (p1.y - side.y), (float) (p1.z - side.z)).setUv(0, t1 * 2).setColor(1, .82f, .35f, al);
            }
        }
        draw(b);
        RenderSystem.setShaderTexture(0, GLOW);
        BufferBuilder g = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float rx = (float) -toCam.z, rz = (float) toCam.x;
        float rl = Mth.sqrt(rx * rx + rz * rz);
        rx /= Math.max(rl, 1e-3f);
        rz /= Math.max(rl, 1e-3f);
        float pulse = (float) (.8 + .2 * Math.sin(time * 3));
        flat(g, cx, cy + .1f, cz, rx, rz, 1.6f * pulse, 2.2f * pulse, 1, .75f, .3f, .5f);
        flat(g, cx, cy + .1f, cz, rx, rz, .5f, .5f, 1, .95f, .8f, .8f);
        draw(g);
        RenderSystem.defaultBlendFunc();
    }

    // ---------------------------------------------------------------- the lift

    /** The glass lift's floor and frame, rising with the chosen one up the shaft. */
    private static void cabin(Vec3 cam, Vec3 feet) {
        float x0 = (float) (EluWorld.SHAFT_X - 1.45 - cam.x), x1 = (float) (EluWorld.SHAFT_X + 1.45 - cam.x);
        float z0 = (float) (EluWorld.SHAFT_Z - 1.45 - cam.z), z1 = (float) (EluWorld.SHAFT_Z + 1.45 - cam.z);
        float y = (float) (feet.y - .03 - cam.y);
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        // The floor: copper, a grid of lines in it
        b.addVertex(x0, y, z0).setColor(.55f, .32f, .2f, .96f);
        b.addVertex(x1, y, z0).setColor(.55f, .32f, .2f, .96f);
        b.addVertex(x1, y, z1).setColor(.55f, .32f, .2f, .96f);
        b.addVertex(x0, y, z1).setColor(.55f, .32f, .2f, .96f);
        b.addVertex(x0, y - .2f, z0).setColor(.3f, .18f, .12f, 1);
        b.addVertex(x1, y - .2f, z0).setColor(.3f, .18f, .12f, 1);
        b.addVertex(x1, y - .2f, z1).setColor(.3f, .18f, .12f, 1);
        b.addVertex(x0, y - .2f, z1).setColor(.3f, .18f, .12f, 1);
        draw(b);
        additive();
        BufferBuilder l = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        // Its posts and a rail, lit amber
        float[][] corners = {{x0, z0}, {x1, z0}, {x1, z1}, {x0, z1}};
        for (float[] c : corners) {
            float w = .06f;
            for (int side = 0; side < 2; side++) {
                float dx = side == 0 ? w : 0, dz = side == 0 ? 0 : w;
                l.addVertex(c[0] - dx, y, c[1] - dz).setColor(1, .6f, .25f, .7f);
                l.addVertex(c[0] + dx, y, c[1] + dz).setColor(1, .6f, .25f, .7f);
                l.addVertex(c[0] + dx, y + 2.7f, c[1] + dz).setColor(1, .6f, .25f, .25f);
                l.addVertex(c[0] - dx, y + 2.7f, c[1] - dz).setColor(1, .6f, .25f, .25f);
            }
        }
        for (int i = 0; i < 4; i++) {
            float[] a = corners[i], c = corners[(i + 1) % 4];
            for (float ry : new float[] {1.05f, 2.7f}) {
                l.addVertex(a[0], y + ry - .03f, a[1]).setColor(1, .65f, .3f, .6f);
                l.addVertex(c[0], y + ry - .03f, c[1]).setColor(1, .65f, .3f, .6f);
                l.addVertex(c[0], y + ry + .03f, c[1]).setColor(1, .65f, .3f, .6f);
                l.addVertex(a[0], y + ry + .03f, a[1]).setColor(1, .65f, .3f, .6f);
            }
        }
        draw(l);
        RenderSystem.defaultBlendFunc();
    }

    // ---------------------------------------------------------------- the film

    /** The lever shown at {@code t} of the film (0 red, 1 green, 2 blue, 3 yellow), or -1. */
    static int codeShown(float t) {
        int k = codeSlot(t);
        return k < 0 ? -1 : EluClient.scene().lever(k);
    }

    /** Which of the order's four is lit at {@code t} (-1: none). */
    private static int codeSlot(float t) {
        if (t >= CODE_FROM && t < CODE_AGAIN) {
            int k = (int) ((t - CODE_FROM) / CODE_SLOT);
            return (t - CODE_FROM) % CODE_SLOT < CODE_LIT ? k : -1;
        }
        if (t >= CODE_AGAIN && t < CODE_TO) {
            int k = (int) ((t - CODE_AGAIN) / CODE_FAST);
            return (t - CODE_AGAIN) % CODE_FAST < CODE_FAST - 4 ? k : -1;
        }
        return -1;
    }

    /** Whether a lever's light comes on at this tick of the film. */
    static boolean codeStart(float t) {
        int now = codeSlot(t), before = codeSlot(t - 1);
        return now >= 0 && now != before;
    }

    /** A point on the projection room's screen (sx, sy: -1 to 1 across and up), camera-relative. */
    private static float[] screen(Vec3 cam, float sx, float sy) {
        float cxw = (EluWorld.SCREEN_X0 + EluWorld.SCREEN_X1) / 2f, cyw = (EluWorld.SCREEN_Y0 + EluWorld.SCREEN_Y1) / 2f;
        float hw = (EluWorld.SCREEN_X1 - EluWorld.SCREEN_X0) / 2f, hh = (EluWorld.SCREEN_Y1 - EluWorld.SCREEN_Y0) / 2f;
        return new float[] {(float) (cxw + sx * hw - cam.x), (float) (cyw + sy * hh - cam.y), (float) (EluWorld.SCREEN_Z - cam.z)};
    }

    private static void screenQuad(BufferBuilder b, Vec3 cam, float x0, float y0, float x1, float y1, float r, float g, float bl, float a) {
        for (float[] q : new float[][] {{x0, y0}, {x1, y0}, {x1, y1}, {x0, y1}}) {
            float[] p = screen(cam, q[0], q[1]);
            b.addVertex(p[0], p[1], p[2]).setColor(r, g, bl, a);
        }
    }

    /**
     * The film: a world turning, quiet; the other one coming at it out of the dark, the strike's white; the branches of
     * every world growing and cut away; then the levers' order, each lit in turn (twice); the end.
     */
    private static void film(Vec3 cam, double time, float t) {
        float fade = smooth(0, 30, t) * (1 - smooth(870, 900, t));
        float sw = (EluWorld.SCREEN_X1 - EluWorld.SCREEN_X0) / (float) (EluWorld.SCREEN_Y1 - EluWorld.SCREEN_Y0);
        // A faint flicker of the projector's light over the screen
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder base = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float flick = (float) (.06 + .03 * Math.sin(time * 40));
        screenQuad(base, cam, -1, -1, 1, 1, .02f + flick * .3f, .018f + flick * .25f, .015f + flick * .2f, fade);
        draw(base);
        if (t < 430) {
            // The world, turning; the other one coming at it
            float strike = smooth(230, 410, t);
            float wx = -.15f * strike, wr = .55f;
            planet(cam, WORLD, wx, 0, wr, sw, (float) (time * .05), fade * (1 - smooth(405, 420, t)), 1, 1, 1);
            if (t > 230) {
                float ox = Mth.lerp(strike * strike, 1.6f, .45f), oy = Mth.lerp(strike, .55f, .1f), orr = Mth.lerp(strike * strike, .15f, .75f);
                planet(cam, OTHER, ox, oy, orr, sw, (float) (time * .12), fade * (1 - smooth(405, 420, t)), 1, .7f, .6f);
            }
            float white = smooth(395, 410, t) * (1 - smooth(415, 440, t));
            if (white > .01f) {
                additive();
                RenderSystem.setShader(GameRenderer::getPositionColorShader);
                BufferBuilder wb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
                screenQuad(wb, cam, -1, -1, 1, 1, 1, .95f, .9f, white * fade);
                draw(wb);
            }
        } else if (t < 620) {
            branches(cam, time, t, fade);
        } else {
            code(cam, t, fade);
        }
        RenderSystem.defaultBlendFunc();
    }

    /** A planet on the screen: a disc mapped with its surface (turning), lit from the left. */
    private static void planet(Vec3 cam, ResourceLocation tex, float px, float py, float pr, float aspect, float spin, float a, float r, float g, float bl) {
        if (a <= .01f) {
            return;
        }
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, tex);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        int n = 24;
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                float[][] corners = new float[4][];
                boolean inside = true;
                float[] us = new float[4];
                int[][] q = {{i, j}, {i + 1, j}, {i + 1, j + 1}, {i, j + 1}};
                for (int k = 0; k < 4; k++) {
                    float x = q[k][0] / (float) n * 2 - 1, y = q[k][1] / (float) n * 2 - 1;
                    float d = x * x + y * y;
                    if (d > 1) {
                        // Pulled onto the rim
                        float l = Mth.sqrt(d);
                        x /= l;
                        y /= l;
                        d = 1;
                    }
                    float z = Mth.sqrt(Math.max(0, 1 - d));
                    float lon = (float) Math.atan2(x, z) + spin, lat = (float) Math.asin(Mth.clamp(y, -1, 1));
                    us[k] = lon / Mth.TWO_PI;
                    float light = Mth.clamp(.25f + .85f * (-x * .6f + y * .3f + z * .75f), .08f, 1);
                    corners[k] = new float[] {px + x * pr / aspect, py + y * pr, .5f - lat / Mth.PI, light};
                }
                // No quad across the seam
                for (int k = 1; k < 4; k++) {
                    while (us[k] - us[0] > .5f) {
                        us[k] -= 1;
                    }
                    while (us[0] - us[k] > .5f) {
                        us[k] += 1;
                    }
                }
                if (!inside) {
                    continue;
                }
                for (int k = 0; k < 4; k++) {
                    float[] c = corners[k];
                    float[] s = screen(cam, c[0], c[1]);
                    b.addVertex(s[0], s[1], s[2] + .01f).setUv(us[k], c[2]).setColor(r * c[3], g * c[3], bl * c[3], a);
                }
            }
        }
        draw(b);
    }

    /** The branches of every world on the screen: a golden line, branches splitting off it, growing, cut away in red. */
    private static void branches(Vec3 cam, double time, float t, float fade) {
        float k = smooth(430, 470, t) * (1 - smooth(600, 620, t)) * fade;
        additive();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float grow = smooth(430, 520, t);
        int steps = 50;
        for (int s = 0; s < steps; s++) {
            float x0 = -1 + 2 * s / (float) steps, x1 = -1 + 2 * (s + 1) / (float) steps;
            if (x0 > -1 + 2 * grow) {
                break;
            }
            float y0 = (float) Math.sin(x0 * 4 + time * .4) * .08f, y1 = (float) Math.sin(x1 * 4 + time * .4) * .08f;
            line(b, cam, x0, y0, x1, y1, .012f, 1, .7f, .25f, .95f * k);
            line(b, cam, x0, y0, x1, y1, .04f, 1, .55f, .15f, .25f * k);
        }
        Random r = new Random(77);
        for (int i = 0; i < 40; i++) {
            float bx = -.95f + r.nextFloat() * 1.9f;
            float born = 440 + r.nextFloat() * 120;
            float cut = born + 20 + r.nextFloat() * 40;
            float life = smooth(born, born + 25, t);
            if (life <= 0 || bx > -1 + 2 * grow) {
                continue;
            }
            boolean pruned = r.nextFloat() < .85f;
            float gone = pruned ? smooth(cut + 4, cut + 14, t) : 0;
            float red = pruned ? smooth(cut, cut + 3, t) : 0;
            float dir = r.nextBoolean() ? 1 : -1;
            float by = (float) Math.sin(bx * 4 + time * .4) * .08f;
            float ex = bx + .25f * life * (.5f + r.nextFloat()), ey = by + dir * .55f * life * (.4f + r.nextFloat() * .6f);
            float al = k * (1 - gone);
            line(b, cam, bx, by, ex, ey, .008f + red * .01f, 1, Mth.lerp(red, .65f, .2f), Mth.lerp(red, .2f, .1f), .9f * al);
            line(b, cam, bx, by, ex, ey, .03f, 1, Mth.lerp(red, .5f, .15f), .1f, .2f * al);
        }
        draw(b);
    }

    private static void line(BufferBuilder b, Vec3 cam, float x0, float y0, float x1, float y1, float w, float r, float g, float bl, float a) {
        float dx = x1 - x0, dy = y1 - y0, l = Mth.sqrt(dx * dx + dy * dy);
        if (l < 1e-5f || a <= .005f) {
            return;
        }
        float aspect = (EluWorld.SCREEN_X1 - EluWorld.SCREEN_X0) / (float) (EluWorld.SCREEN_Y1 - EluWorld.SCREEN_Y0);
        float nx = -dy / l * w / aspect, ny = dx / l * w;
        for (float[] q : new float[][] {{x0 - nx, y0 - ny}, {x0 + nx, y0 + ny}, {x1 + nx, y1 + ny}, {x1 - nx, y1 - ny}}) {
            float[] p = screen(cam, q[0], q[1]);
            b.addVertex(p[0], p[1], p[2] + .01f).setColor(r, g, bl, a);
        }
    }

    /** The levers' order: four panels, each lit in its colour in turn (the words drawn with the rest). */
    private static void code(Vec3 cam, float t, float fade) {
        int lit = codeSlot(t);
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int k = 0; k < 4; k++) {
            float x0 = -.86f + k * .45f, x1 = x0 + .36f;
            boolean on = k == lit;
            int col = on ? EluClient.LEVER_COLOURS[EluClient.scene().lever(k)] : 0x2A2420;
            float r = (col >> 16 & 255) / 255f, g = (col >> 8 & 255) / 255f, bl = (col & 255) / 255f;
            screenQuad(b, cam, x0, -.45f, x1, .45f, r, g, bl, fade * (on ? 1 : .8f));
        }
        draw(b);
        if (lit >= 0) {
            additive();
            BufferBuilder g = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            int col = EluClient.LEVER_COLOURS[EluClient.scene().lever(lit)];
            float x0 = -.86f + lit * .45f, x1 = x0 + .36f;
            screenQuad(g, cam, x0 - .03f, -.5f, x1 + .03f, .5f, (col >> 16 & 255) / 255f, (col >> 8 & 255) / 255f, (col & 255) / 255f, .35f * fade);
            draw(g);
        }
    }

    // ---------------------------------------------------------------- words in the world

    /** A line of words flat in the world at {@code x, y, z} (its middle, or its left), {@code right} its way across. */
    private static void words(Font font, MultiBufferSource.BufferSource bs, Vec3 cam, double x, double y, double z, Vector3f right, Vector3f out,
                              float scale, String s, int rgb, float alpha, boolean centred) {
        if (alpha <= .02f) {
            return;
        }
        Matrix4f m = new Matrix4f().translation((float) (x - cam.x), (float) (y - cam.y), (float) (z - cam.z));
        m.mul(new Matrix4f(right.x * scale, right.y * scale, right.z * scale, 0, 0, -scale, 0, 0, out.x * scale, out.y * scale, out.z * scale, 0, 0, 0, 0, 1));
        float w = font.width(s);
        int argb = Math.max(5, (int) (255 * alpha)) << 24 | rgb & 0xFFFFFF;
        font.drawInBatch(s, centred ? -w / 2f : 0, 0, argb, false, m, bs, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
    }

    private static void words(Minecraft mc, Vec3 cam, double time, int p) {
        Font font = mc.font;
        MultiBufferSource.BufferSource bs = mc.renderBuffers().bufferSource();
        Elu.Scene scene = EluClient.scene();
        float t = EluClient.t();
        // The waiting hall's board: the number called, counting up to one's own; then where to go
        if (p <= Elu.CORRIDOR && cam.z < -150 && Math.abs(cam.x) < 40) {
            Vector3f right = new Vector3f(-1, 0, 0), out = new Vector3f(0, 0, -1);
            double bx = (EluWorld.BOARD_X0 + EluWorld.BOARD_X1 + 1) / 2.0, bz = EluWorld.BOARD_Z - .04;
            int called;
            if (!scene.has(Elu.F_TICKET)) {
                called = 3 + (int) (EluClient.now() / 600) % 6;
            } else if (!scene.has(Elu.F_CALLED)) {
                called = Math.max(1, scene.ticket() - 14 + (int) (14 * Mth.clamp(t / Elu.BOARD_TIME, 0, 1)));
            } else {
                called = scene.ticket();
            }
            boolean blink = scene.has(Elu.F_CALLED) && p == Elu.WAITING && (System.currentTimeMillis() / 400) % 2 == 0;
            words(font, bs, cam, bx, EluWorld.BOARD_Y1 + .7, bz, right, out, .055f, Component.translatable("rp.arcanes_oublies.elu.board.head").getString(),
                    0xFFB04A, 1, true);
            words(font, bs, cam, bx, EluWorld.BOARD_Y1 - .5, bz, right, out, .42f, String.format("N° %02d", called), blink ? 0xFFE6B0 : 0xFFA03A, 1, true);
            if (scene.has(Elu.F_CALLED)) {
                words(font, bs, cam, bx, EluWorld.BOARD_Y0 + 1.2, bz, right, out, .1f,
                        Component.translatable("rp.arcanes_oublies.elu.board.call", EluWorld.roman(scene.aisle())).getString(), 0xFFC870, 1, true);
            }
        }
        // The archives' aisles: their numbers over the walkway, an arrow to their side
        if (p >= Elu.CORRIDOR && p <= Elu.TRIBUNAL && cam.z > -135 && cam.z < -80 && Math.abs(cam.x) < 30) {
            Vector3f right = new Vector3f(-1, 0, 0), out = new Vector3f(0, 0, -1);
            for (int i = 0; i < EluWorld.AISLES.length; i++) {
                Vec3 a = EluWorld.AISLES[i];
                String n = EluWorld.roman(i + 1);
                String s = i % 2 == 0 ? "◄ " + n : n + " ►";
                boolean mine = scene.has(Elu.F_CALLED) && i + 1 == scene.aisle() && !scene.has(Elu.F_FILE);
                float glow = mine ? (float) (.75 + .25 * Math.sin(time * 4)) : .85f;
                words(font, bs, cam, a.x, a.y + .9, a.z, right, out, .11f, s, 0xFFB45A, glow, true);
            }
        }
        // The control room's screens: the sequence (hidden, or shown again as a hint), then the door unlocked
        if ((p == Elu.CONTROL || p == Elu.THEATER) && cam.y > EluWorld.TOWER_TOP - 10) {
            Vector3f right = new Vector3f(-1, 0, 0), out = new Vector3f(0, 0, -1);
            double cx = (EluWorld.CONTROL_X0 + EluWorld.CONTROL_X1) / 2.0, cz = EluWorld.CONTROL_Z - .03;
            String head = Component.translatable(scene.has(Elu.F_LEVERS) ? "rp.arcanes_oublies.elu.control.unlocked" : "rp.arcanes_oublies.elu.control.sequence")
                    .getString();
            words(font, bs, cam, cx, EluWorld.CONTROL_Y1 - .4, cz, right, out, .07f, head, scene.has(Elu.F_LEVERS) ? 0x7CFFA0 : 0xFFB04A, 1, true);
            for (int k = 0; k < 4; k++) {
                boolean shown = scene.has(Elu.F_HINT) || k < scene.pressed();
                String s = shown ? (k + 1) + " · " + Component.translatable("rp.arcanes_oublies.elu.colour." + scene.lever(k)).getString() : (k + 1) + " · ????";
                int col = shown ? EluClient.LEVER_COLOURS[scene.lever(k)] : 0x9A6A3A;
                double x = cx + 7.5 - k * 5;
                words(font, bs, cam, x, EluWorld.CONTROL_Y0 + 2, cz, right, out, .06f, s, col, k < scene.pressed() ? 1 : .7f, true);
            }
        }
        // The film's words: its reel's title, the colours of the levers' order as they are lit
        if (p == Elu.THEATER && EluClient.step() == 1) {
            Vector3f right = new Vector3f(1, 0, 0), out = new Vector3f(0, 0, 1);
            double sx = (EluWorld.SCREEN_X0 + EluWorld.SCREEN_X1) / 2.0, sz = EluWorld.SCREEN_Z + .05;
            if (t < 120) {
                float a = smooth(10, 30, t) * (1 - smooth(90, 120, t));
                words(font, bs, cam, sx, (EluWorld.SCREEN_Y0 + EluWorld.SCREEN_Y1) / 2.0 + 1, sz, right, out, .16f,
                        Component.translatable("rp.arcanes_oublies.elu.film.title").getString(), 0xEFE6D2, a, true);
            }
            int slot = codeSlot(t);
            if (t >= CODE_FROM - 20 && t < CODE_TO + 20) {
                words(font, bs, cam, sx, EluWorld.SCREEN_Y1 - 1.6, sz, right, out, .12f,
                        Component.translatable("rp.arcanes_oublies.elu.film.order").getString(), 0xEFE6D2, 1, true);
            }
            if (slot >= 0) {
                int lever = scene.lever(slot);
                double x = sx + (-.86 + slot * .45 + .18) * (EluWorld.SCREEN_X1 - EluWorld.SCREEN_X0) / 2.0;
                words(font, bs, cam, x, (EluWorld.SCREEN_Y0 + EluWorld.SCREEN_Y1) / 2.0 + .9, sz + .02, right, out, .3f, String.valueOf(slot + 1), 0x1A1410, 1, true);
                words(font, bs, cam, x, (EluWorld.SCREEN_Y0 + EluWorld.SCREEN_Y1) / 2.0 - 1.6, sz + .02, right, out, .09f,
                        Component.translatable("rp.arcanes_oublies.elu.colour." + lever).getString(), 0x1A1410, 1, true);
            }
        }
        bs.endBatch();
    }
}
