package com.waylays.arcanes.client.render.eclipse;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.entity.eclipse.EclipseScene;
import com.waylays.arcanes.entity.eclipse.EclipseTimes;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nullable;

/**
 * What the bearer of the Eclipse Frame sees through its mask: the ring of an eclipse round the middle of their sight, its two sides
 * the energy left and the state of the plates, within them the heat and the thrust; a black sun whose rays are the reactor's
 * charge; how fast, how high; where they head; whom they look at, how far off, how hale. Original design.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class EclipseHud {
    private static final int COLD = 0x9ADFFF, WHITE = 0xF2FAFF, AMBER = 0xFFB45A, RED = 0xFF5A52, NIGHT = 0x05070B;
    /** How the world was last shown, to find on the screen what is in it. */
    private static float wide = 1, tall = 1.7f;
    @Nullable
    private static LivingEntity target;
    private static float held;
    /** Where the marks round the target are, that glide to it. */
    private static float markX, markY, markR;
    private static float speed, speedO;
    private static int above;

    private EclipseHud() {}

    @EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {}

        @SubscribeEvent
        public static void layers(RegisterGuiLayersEvent event) {
            event.registerBelow(VanillaGuiLayers.CROSSHAIR, ArcanesOublies.id("eclipse_hud"), EclipseHud::draw);
        }
    }

    @SubscribeEvent
    public static void seen(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            wide = event.getProjectionMatrix().m00();
            tall = event.getProjectionMatrix().m11();
        }
    }

    // ---------------------------------------------------------------- what it watches

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        EclipseScene worn = p == null || mc.level == null ? null : EclipseScene.worn(p);
        if (worn == null) {
            target = null;
            return;
        }
        speedO = speed;
        speed += ((float) new Vec3(p.getX() - p.xo, p.getY() - p.yo, p.getZ() - p.zo).length() * 72 - speed) * .3f;
        if (p.tickCount % 4 == 0) {
            HitResult floor = mc.level.clip(new ClipContext(p.position(), p.position().add(0, -200, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, p));
            above = floor.getType() == HitResult.Type.MISS ? -1 : (int) Math.round(p.getY() - floor.getLocation().y);
            LivingEntity found = find(mc, p);
            if (found != target) {
                target = found;
                held = 0;
            }
        }
        held = target == null ? 0 : Math.min(1, held + .12f);
    }

    /** The living thing nearest to the middle of their sight, in the open, within 64 blocks. */
    @Nullable
    private static LivingEntity find(Minecraft mc, LocalPlayer p) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        LivingEntity best = null;
        double least = Math.cos(Math.toRadians(11));
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof LivingEntity l) || l == p || !l.isAlive() || l.isInvisibleTo(p) || l.distanceToSqr(p) > 64 * 64) {
                continue;
            }
            Vec3 to = l.getBoundingBox().getCenter().subtract(eye);
            double at = to.normalize().dot(look);
            if (at > least && p.hasLineOfSight(l)) {
                least = at;
                best = l;
            }
        }
        return best;
    }

    // ---------------------------------------------------------------- what is shown

    private static void draw(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        EclipseScene s = p == null || mc.options.hideGui || !mc.options.getCameraType().isFirstPerson() || mc.getCameraEntity() != p ? null : EclipseScene.worn(p);
        if (s == null || s.ending()) {
            return;
        }
        float pt = delta.getGameTimeDeltaPartialTick(false), age = s.age(pt), k = BossMesh.ramp(age, EclipseTimes.EYES, EclipseTimes.EYES + 26) * (1 - s.open(pt));
        if (k <= .01f) {
            return;
        }
        float w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = h / 2, r = Math.min(w * .30f, h * .37f), t = p.tickCount + pt;
        float energy = s.energy() / 100, plates = s.plates() / 100, heat = s.heat() / 100, fast = s.fast(pt), fly = s.flying(pt), blink = .55f + .45f * Mth.sin(t * .55f);
        int cold = energy < .2f ? AMBER : COLD, hot = heat > .75f ? RED : AMBER;
        // The edge of the mask, dark at its corners
        for (int i = 0; i < 4; i++) {
            float x = i % 2 == 0 ? 0 : w, y = i < 2 ? 0 : h, dx = (i % 2 == 0 ? 1 : -1) * w * .20f, dy = (i < 2 ? 1 : -1) * h * .30f;
            quad(g, x, y, x + dx, y, x + dx * .30f, y + dy * .30f, x, y + dy, argb(NIGHT, .75f * k), argb(NIGHT, 0), argb(NIGHT, .10f * k), argb(NIGHT, 0));
        }
        // The ring: energy on its left, the plates on its right, both from below; drawn as it wakes
        float span = 64 * k;
        side(g, cx, cy, r, 180, -1, span, energy, cold, k, t, fast);
        side(g, cx, cy, r, 0, 1, span, plates, plates < .3f ? RED : COLD, k, t, fast);
        // Within: the heat, the thrust
        arc(g, cx, cy, r - 8, 1.4f, 180 - span * .42f, 180 + span * .42f, argb(WHITE, .12f * k));
        arc(g, cx, cy, r - 8, 1.6f, 180 - span * .42f, 180 - span * .42f + span * .84f * heat, argb(hot, .9f * k));
        arc(g, cx, cy, r - 8, 1.4f, -span * .42f, span * .42f, argb(WHITE, .12f * k));
        arc(g, cx, cy, r - 8, 1.6f, span * .42f - span * .84f * fly * (.25f + .75f * fast), span * .42f, argb(WHITE, .85f * k));
        heading(g, mc.font, cx, cy, r, p.getViewYRot(pt), k);
        if (fly > 0) {
            ladder(g, cx, cy, r, p.getViewXRot(pt), fly * k);
        }
        // The middle: three broken arcs that turn, and close on whoever is looked at
        float near = target == null ? 0 : held, q = 9 - 2.5f * near;
        for (int i = 0; i < 3; i++) {
            float a = t * (1.2f + 3 * fast) + i * 120;
            arc(g, cx, cy, q, .9f, a, a + 62 + 40 * near, argb(near > 0 ? AMBER : COLD, .75f * k));
        }
        // The figures
        Font f = mc.font;
        float lx = cx - r - 11, rx = cx + r + 11;
        text(g, f, tr("energy"), lx, cy + r * .50f, .62f, 1, argb(WHITE, .6f * k));
        text(g, f, Math.round(energy * 100) + " %", lx, cy + r * .50f + 7, .95f, 1, argb(cold, k * (energy < .2f ? blink : 1)));
        text(g, f, tr("heat"), lx, cy - r * .62f, .62f, 1, argb(WHITE, .6f * k));
        text(g, f, Math.round(24 + 6.4f * s.heat()) + " °C", lx, cy - r * .62f + 7, .85f, 1, argb(heat > .6f ? hot : WHITE, k));
        text(g, f, tr("plates"), rx, cy + r * .50f, .62f, 0, argb(WHITE, .6f * k));
        text(g, f, Math.round(plates * 100) + " %", rx, cy + r * .50f + 7, .95f, 0, argb(plates < .3f ? RED : COLD, k));
        text(g, f, tr("speed"), lx - 6, cy - 9, .62f, 1, argb(WHITE, .6f * k));
        text(g, f, String.valueOf(Math.round(Mth.lerp(pt, speedO, speed))), lx - 6, cy - 2, 1.35f, 1, argb(WHITE, k));
        text(g, f, "km/h", lx - 6, cy + 10, .62f, 1, argb(WHITE, .6f * k));
        text(g, f, tr("height"), rx + 6, cy - 9, .62f, 0, argb(WHITE, .6f * k));
        text(g, f, String.valueOf(Mth.floor(p.getY())), rx + 6, cy - 2, 1.35f, 0, argb(WHITE, k));
        text(g, f, above < 0 ? tr("abyss") : Component.translatable("gui.arcanes_oublies.eclipse.hud.above", above).getString(), rx + 6, cy + 10, .62f, 0, argb(WHITE, .6f * k));
        sun(g, f, s, 32, h - 34, energy, t, k, fly, blink);
        if (target != null) {
            mark(g, f, mc, target, pt, w, h, near * k, t);
        }
        // What it has left to send, whom it is marked for, how full the palms are
        text(g, f, tr("missiles"), w - 32, h - 46, .62f, 1, argb(WHITE, .6f * k));
        for (int i = 0; i < EclipseScene.MISSILES; i++) {
            float x = w - 34 - (i % 6) * 6, y = h - 36 + (i / 6) * 9;
            line(g, x, y, x, y + 6, 1.8f, argb(i < s.ammo() ? COLD : WHITE, (i < s.ammo() ? .95f : .16f) * k));
        }
        for (int id : EclipseArms.marked()) {
            if (mc.level.getEntity(id) instanceof LivingEntity e) {
                lock(g, mc, e, pt, w, h, k, t);
            }
        }
        if (s.filled(pt) > 0) {
            float full = s.filled(pt);
            arc(g, cx, cy, 15, 2, -90, -90 + 360 * full, argb(full >= 1 ? WHITE : COLD, k * (full >= 1 ? blink : .9f)));
        }
        if (s.shielded(pt) > 0) {
            arc(g, cx, cy, r + 13, 1.2f, 0, 360, argb(COLD, .55f * k * s.shielded(pt) * blink));
        }
        String said = s.hot() ? tr("overheat") : s.spent() ? tr("spent") : energy < .2f ? tr("low") : null;
        if (said != null) {
            text(g, f, said, cx, cy + 26, .9f, .5f, argb(s.hot() ? RED : AMBER, k * blink));
        }
    }

    /** One side of the ring: a dark bed, its fill from below, a thread of light outside with marks that run by as they go. */
    private static void side(GuiGraphics g, float cx, float cy, float r, float mid, int way, float span, float full, int rgb, float k, float t, float fast) {
        float low = mid + way * span / 2, high = mid - way * span / 2, to = low - way * span * Mth.clamp(full, 0, 1);
        arc(g, cx, cy, r, 3.4f, Math.min(low, high), Math.max(low, high), argb(NIGHT, .45f * k));
        arc(g, cx, cy, r, 2.6f, Math.min(low, to), Math.max(low, to), argb(rgb, .92f * k));
        arc(g, cx, cy, r, 7, Math.min(low, to), Math.max(low, to), argb(rgb, .10f * k));
        arc(g, cx, cy, r + 5, .8f, Math.min(low, high), Math.max(low, high), argb(WHITE, .45f * k));
        float run = (t * (.15f + 2.2f * fast)) % 8;
        for (float a = run; a < span; a += 8) {
            float at = (low - way * a) * Mth.DEG_TO_RAD, c = Mth.cos(at), n = Mth.sin(at), fade = Mth.sin(a / Math.max(1, span) * Mth.PI);
            line(g, cx + c * (r + 6), cy + n * (r + 6), cx + c * (r + 9), cy + n * (r + 9), .8f, argb(WHITE, .5f * k * fade));
        }
        for (float end : new float[]{low, high}) {
            float a = end * Mth.DEG_TO_RAD, c = Mth.cos(a), n = Mth.sin(a);
            line(g, cx + c * (r - 3), cy + n * (r - 3), cx + c * (r + 8), cy + n * (r + 8), 1.1f, argb(WHITE, .8f * k));
        }
    }

    /** Where they head: the winds that pass along the top of the ring. */
    private static void heading(GuiGraphics g, Font f, float cx, float cy, float r, float yaw, float k) {
        arc(g, cx, cy, r + 5, .8f, 270 - 26 * k, 270 + 26 * k, argb(WHITE, .35f * k));
        for (int a = 0; a < 360; a += 15) {
            float d = Mth.wrapDegrees(a - yaw);
            if (Math.abs(d) > 52) {
                continue;
            }
            float at = (270 + d * .5f) * Mth.DEG_TO_RAD, c = Mth.cos(at), n = Mth.sin(at), fade = 1 - Math.abs(d) / 54;
            boolean wind = a % 90 == 0;
            line(g, cx + c * (r + 5), cy + n * (r + 5), cx + c * (r + (wind ? 9 : 7)), cy + n * (r + (wind ? 9 : 7)), .8f, argb(WHITE, .7f * k * fade));
            if (wind) {
                text(g, f, tr("wind." + a / 90), cx + c * (r + 15), cy + n * (r + 15) - 3, .75f, .5f, argb(a == 180 ? AMBER : WHITE, k * fade));
            }
        }
    }

    /** How far up or down they look: short lines that slide past the middle. */
    private static void ladder(GuiGraphics g, float cx, float cy, float r, float pitch, float k) {
        for (int a = -75; a <= 75; a += 15) {
            float y = (a - pitch) * r / 46;
            if (Math.abs(y) > r * .55f) {
                continue;
            }
            float fade = (1 - Math.abs(y) / (r * .55f)) * (a == 0 ? .75f : .35f) * k, in = a == 0 ? r * .24f : r * .30f, out = r * .46f;
            line(g, cx - out, cy + y, cx - in, cy + y, .7f, argb(COLD, fade));
            line(g, cx + in, cy + y, cx + out, cy + y, .7f, argb(COLD, fade));
        }
    }

    /** The reactor: a black sun, as many of its rays lit as it has charge. */
    private static void sun(GuiGraphics g, Font f, EclipseScene s, float x, float y, float energy, float t, float k, float fly, float blink) {
        int n = 28;
        for (int i = 0; i < n; i++) {
            float a = (i * 360f / n - 90) * Mth.DEG_TO_RAD, c = Mth.cos(a), q = Mth.sin(a);
            boolean lit = i < energy * n;
            float out = lit ? 17.5f + 1.6f * Mth.sin(t * .21f + i * 1.7f) : 14.5f;
            line(g, x + c * 12.5f, y + q * 12.5f, x + c * out, y + q * out, 1.1f, argb(lit ? energy < .2f ? AMBER : COLD : WHITE, (lit ? .95f : .22f) * k));
        }
        arc(g, x, y, 5, 10, 0, 360, argb(NIGHT, .85f * k));
        arc(g, x, y, 10.5f, 1.3f, 0, 360, argb(WHITE, .95f * k));
        arc(g, x, y, 10.5f, 5, 0, 360, argb(COLD, .16f * k));
        text(g, f, tr("reactor"), x + 24, y - 9, .62f, 0, argb(WHITE, .6f * k));
        String what = s.boosting() ? tr("state.boost") : fly > .5f ? speed < 6 ? tr("state.hover") : tr("state.flight") : tr("state.ground");
        text(g, f, what, x + 24, y - 2, .85f, 0, argb(s.boosting() ? AMBER : WHITE, k * (s.boosting() ? blink : 1)));
    }

    @Nullable
    static LivingEntity looked() {
        return target;
    }

    /** Where the middle of {@code e} is on the screen; null if behind. */
    @Nullable
    private static Vector3f place(Minecraft mc, LivingEntity e, float pt, float w, float h) {
        var camera = mc.gameRenderer.getMainCamera();
        Vec3 to = e.getPosition(pt).add(0, e.getBbHeight() * .5, 0).subtract(camera.getPosition());
        Vector3f v = new Quaternionf(camera.rotation()).conjugate().transform(to.toVector3f());
        return v.z > -.1f ? null : new Vector3f(w / 2 * (1 + v.x * wide / -v.z), h / 2 * (1 - v.y * tall / -v.z), Mth.clamp(h / 2 * tall * e.getBbHeight() * .5f / -v.z, 6, h * .3f));
    }

    /** A foe marked for a missile: a lozenge that turns on them. */
    private static void lock(GuiGraphics g, Minecraft mc, LivingEntity e, float pt, float w, float h, float k, float t) {
        Vector3f at = place(mc, e, pt, w, h);
        if (at == null) {
            return;
        }
        for (int i = 0; i < 4; i++) {
            float a = i * Mth.HALF_PI + t * .06f, c = a + Mth.HALF_PI;
            line(g, at.x + Mth.cos(a) * at.z, at.y + Mth.sin(a) * at.z, at.x + Mth.cos(Mth.lerp(.7f, a, c)) * at.z * .82f, at.y + Mth.sin(Mth.lerp(.7f, a, c)) * at.z * .82f, 1.2f, argb(RED, .95f * k));
        }
        arc(g, at.x, at.y, 2, 2, 0, 360, argb(RED, .9f * k));
    }

    /** Four corners round whoever is looked at, their name, how far off and how hale they are. */
    private static void mark(GuiGraphics g, Font f, Minecraft mc, LivingEntity e, float pt, float w, float h, float k, float t) {
        var camera = mc.gameRenderer.getMainCamera();
        Vec3 to = e.getPosition(pt).add(0, e.getBbHeight() * .5, 0).subtract(camera.getPosition());
        Vector3f v = new Quaternionf(camera.rotation()).conjugate().transform(to.toVector3f());
        if (v.z > -.1f || k <= .01f) {
            return;
        }
        float x = w / 2 * (1 + v.x * wide / -v.z), y = h / 2 * (1 - v.y * tall / -v.z), r = Mth.clamp(h / 2 * tall * Math.max(e.getBbHeight(), e.getBbWidth()) * .58f / -v.z, 7, h * .4f);
        float glide = held < .3f ? 1 : .55f;
        markX = Mth.lerp(glide, markX, x);
        markY = Mth.lerp(glide, markY, y);
        markR = Mth.lerp(glide, markR, r);
        float q = markR + 10 * (1 - k), c = Math.max(3, q * .32f);
        int rgb = argb(AMBER, .95f * k);
        for (int i = 0; i < 4; i++) {
            float sx = i % 2 == 0 ? -1 : 1, sy = i < 2 ? -1 : 1, px = markX + sx * q, py = markY + sy * q;
            line(g, px, py + sy * -c, px, py - sy * 1.5f, 1, rgb);
            line(g, px, py - sy * 1.5f, px - sx * 1.5f, py, 1, rgb);
            line(g, px - sx * 1.5f, py, px - sx * c, py, 1, rgb);
        }
        float left = markX + q + 5, top = markY - q;
        line(g, markX + q, top, left + 3, top - 3, .8f, argb(WHITE, .6f * k));
        text(g, f, e.getDisplayName().getString(), left + 4, top - 7, .8f, 0, argb(WHITE, k));
        text(g, f, Component.translatable("gui.arcanes_oublies.eclipse.hud.far", Math.round(e.distanceTo(mc.player))).getString(), left + 4, top + 1, .65f, 0, argb(AMBER, k));
        float hale = Mth.clamp(e.getHealth() / Math.max(1, e.getMaxHealth()), 0, 1);
        line(g, left + 4, top + 9, left + 44, top + 9, 1.6f, argb(NIGHT, .6f * k));
        line(g, left + 4, top + 9, left + 4 + 40 * hale, top + 9, 1.6f, argb(hale < .3f ? RED : COLD, .95f * k));
    }

    // ---------------------------------------------------------------- the pen

    private static String tr(String key) {
        return Component.translatable("gui.arcanes_oublies.eclipse.hud." + key).getString();
    }

    private static int argb(int rgb, float k) {
        return Mth.clamp((int) (k * 255), 0, 255) << 24 | rgb;
    }

    /** {@code side}: 0 from {@code x} on, .5 about it, 1 up to it. */
    private static void text(GuiGraphics g, Font f, String s, float x, float y, float size, float side, int argb) {
        if (argb >>> 24 < 8) {
            return;
        }
        g.pose().pushPose();
        g.pose().translate(x - f.width(s) * size * side, y, 0);
        g.pose().scale(size, size, 1);
        g.drawString(f, s, 0, 0, argb, false);
        g.pose().popPose();
    }

    /** A stroke along a circle, soft at both edges; angles in degrees, 0 to the right, on downwards. */
    private static void arc(GuiGraphics g, float cx, float cy, float r, float thick, float a0, float a1, int argb) {
        if (a1 - a0 < .05f || argb >>> 24 < 3) {
            return;
        }
        int n = Math.max(2, Mth.ceil((a1 - a0) / 360 * Math.max(16, r * 1.4f)));
        float soft = Math.min(.8f, thick * .5f), in = Math.max(0, r - thick / 2), out = r + thick / 2;
        int none = argb & 0xFFFFFF;
        for (int i = 0; i < n; i++) {
            float a = Mth.lerp(i / (float) n, a0, a1) * Mth.DEG_TO_RAD, b = Mth.lerp((i + 1) / (float) n, a0, a1) * Mth.DEG_TO_RAD;
            float ca = Mth.cos(a), sa = Mth.sin(a), cb = Mth.cos(b), sb = Mth.sin(b);
            float[] at = {Math.max(0, in - soft), in, out, out + soft};
            for (int j = 0; j < 3; j++) {
                int c0 = j == 0 ? none : argb, c1 = j == 2 ? none : argb;
                quad(g, cx + ca * at[j], cy + sa * at[j], cx + ca * at[j + 1], cy + sa * at[j + 1], cx + cb * at[j + 1], cy + sb * at[j + 1], cx + cb * at[j], cy + sb * at[j], c0, c1, c1, c0);
            }
        }
    }

    private static void line(GuiGraphics g, float x0, float y0, float x1, float y1, float thick, int argb) {
        float dx = x1 - x0, dy = y1 - y0, l = Mth.sqrt(dx * dx + dy * dy);
        if (l < .01f || argb >>> 24 < 3) {
            return;
        }
        float nx = -dy / l, ny = dx / l, half = thick / 2, soft = Math.min(.7f, thick * .6f);
        int none = argb & 0xFFFFFF;
        float[] at = {-half - soft, -half, half, half + soft};
        for (int j = 0; j < 3; j++) {
            int c0 = j == 0 ? none : argb, c1 = j == 2 ? none : argb;
            quad(g, x0 + nx * at[j], y0 + ny * at[j], x0 + nx * at[j + 1], y0 + ny * at[j + 1], x1 + nx * at[j + 1], y1 + ny * at[j + 1], x1 + nx * at[j], y1 + ny * at[j], c0, c1, c1, c0);
        }
    }

    /** Four corners in turn, whichever way round: only one of its two faces is ever shown. */
    private static void quad(GuiGraphics g, float ax, float ay, float bx, float by, float cx, float cy, float dx, float dy, int ca, int cb, int cc, int cd) {
        Matrix4f m = g.pose().last().pose();
        VertexConsumer c = g.bufferSource().getBuffer(RenderType.gui());
        boolean turned = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax) + (cx - ax) * (dy - ay) - (cy - ay) * (dx - ax) > 0;
        c.addVertex(m, ax, ay, 0).setColor(ca);
        if (turned) {
            c.addVertex(m, dx, dy, 0).setColor(cd);
            c.addVertex(m, cx, cy, 0).setColor(cc);
            c.addVertex(m, bx, by, 0).setColor(cb);
        } else {
            c.addVertex(m, bx, by, 0).setColor(cb);
            c.addVertex(m, cx, cy, 0).setColor(cc);
            c.addVertex(m, dx, dy, 0).setColor(cd);
        }
    }
}
