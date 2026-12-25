package com.waylays.arcanes.client.metier;

import com.waylays.arcanes.metier.MetierNet;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Alchemy, "mortier et pilon": a mortar of stone cut open to the eye, the pestle in the hand (the mouse). Each ingredient is
 * worked twice: pounded (the pestle lifted, then brought down: neither too soft, nothing breaks, nor too hard, it flies out and
 * the mortar cracks), then ground (the pestle carried round and round, at a steady pace) until it is as fine as flour. What
 * flies out is lost; a mortar cracked through is the end of it. Harder: harder lumps, narrower bands.
 */
public class MortarGame extends MinigameScreen {
    private static final float CX = 210, RIM = 116, DEEP = 62, WIDE = 64, CELL = 6;
    private static final int LUMPS = 5;

    private static final class Lump {
        float x, y, vx, vy, hp = 1, size, u, v;
    }

    private final List<ItemStack> todo;
    private final int[] colors;
    private final List<Lump> lumps = new ArrayList<>();
    /** Grains in the air: where from, how fast, since when, their colour. */
    private final List<float[]> grains = new ArrayList<>();
    private final float soft, hard, slow, quick, limit;
    private int at = -1;
    private boolean grinding;
    private float fine, done, lost, cracks, since, px = CX, py = RIM - 30, vy, mx = CX, my = RIM - 40, lastForce, forceAt = -9, pace, angle, lastTick, shake;
    private boolean lifted = true;

    public MortarGame(@Nullable MetierNet.Start start, double difficulty, long seed, ItemStack subject, ItemStack tool, List<ItemStack> inputs,
                      Component heading, Component sub, float perfectAt, float criticalBelow) {
        super(start, difficulty, seed, subject, tool, inputs, heading, sub, perfectAt, criticalBelow, 0xFFB8A890);
        this.todo = McArt.worked(inputs, 2, 3, Items.NETHER_WART, Items.GLOWSTONE_DUST, Items.BLAZE_POWDER);
        this.colors = new int[todo.size()];
        for (int i = 0; i < colors.length; i++) {
            colors[i] = McArt.mean(todo.get(i));
        }
        float d = (float) Math.sqrt(difficulty);
        this.soft = .34f + .04f * d;
        this.hard = Mth.clamp(.92f - .10f * d, .66f, .92f);
        this.slow = 4.6f;
        this.quick = Mth.clamp(11.5f - 1.6f * d, 8, 11);
        this.limit = 14.5f;
    }

    @Override
    protected List<Control> controls() {
        return List.of(control("mouse", grinding ? "simple.mortar.ctl_grind" : "simple.mortar.ctl_pound"));
    }

    @Override
    protected Component how() {
        return tr(grinding ? "simple.mortar.grind" : "simple.mortar.pound");
    }

    @Override
    protected int game() {
        return 4;
    }

    @Override
    protected float liveScore() {
        return Mth.clamp((done + (grinding ? .4f + .6f * fine : .4f * pounded())) / todo.size() * (1 - lost) - cracks * .12f, 0, 1);
    }

    private float pounded() {
        float hp = 0;
        for (Lump l : lumps) {
            hp += Math.max(0, l.hp);
        }
        return at < 0 || at >= todo.size() ? 0 : 1 - hp / LUMPS;
    }

    /** The bottom of the bowl at {@code x}. */
    private static float floor(float x) {
        float q = Mth.clamp((x - CX) / WIDE, -1, 1);
        return RIM + DEEP * Mth.sqrt(1 - q * q);
    }

    private void next() {
        at++;
        grinding = false;
        fine = 0;
        since = time;
        lumps.clear();
        if (at >= todo.size()) {
            finish(liveScore(), false, null);
            return;
        }
        for (int i = 0; i < LUMPS; i++) {
            Lump l = new Lump();
            l.x = CX + (i - 2) * 13 + random.nextFloat() * 6 - 3;
            l.y = RIM - 60 - i * 14;
            l.size = 17 + random.nextFloat() * 4;
            l.u = (i % 2) * .5f;
            l.v = (i / 2 % 2) * .5f;
            lumps.add(l);
        }
        sound(SoundEvents.ITEM_PICKUP, .7f, .4f);
    }

    /** Grains thrown up at {@code x}, {@code n} of them, {@code hard} (0 to 1). */
    private void scatter(float x, int n, float hard) {
        for (int i = 0; i < n; i++) {
            grains.add(new float[]{x, floor(x) - 6, (random.nextFloat() - .5f) * 130 * (.4f + hard), -50 - random.nextFloat() * 170 * hard, time, at});
        }
    }

    @Override
    protected void update(float dt) {
        if (at < 0) {
            next();
        }
        if (dt <= 0 || at >= todo.size()) {
            return;
        }
        shake = Math.max(0, shake - dt * 5);
        grains.removeIf(p -> time - p[4] > 1.1f);
        // The pestle is heavy: it follows the hand, a little late
        float tx = Mth.clamp(mx, CX - 44, CX + 44), ty = Mth.clamp(my, RIM - 52, 300), was = py;
        if (grinding) {
            turn(dt, tx, ty);
        } else {
            px += (tx - px) * Math.min(1, dt * 16);
            float bottom = floor(px) - 4, step = Mth.clamp((ty - py) * Math.min(1, dt * 19), -1100 * dt, 1500 * dt);
            py = Math.min(bottom, py + step);
            vy = (py - was) / dt;
            if (py < bottom - 24) {
                lifted = true;
            }
            if (lifted && py >= bottom - 1.5f && vy > 40) {
                lifted = false;
                strike(Mth.clamp(vy / 1150, 0, 1));
            }
        }
        // The lumps fall, roll to the bottom, and hop when the stone is struck
        for (Lump l : lumps) {
            l.vy += 620 * dt;
            l.vx += -Mth.clamp((l.x - CX) / WIDE, -1, 1) * 150 * dt;
            l.vx *= 1 - 2.4f * dt;
            l.x += l.vx * dt;
            l.y += l.vy * dt;
            float ground = floor(l.x) - l.size * (.3f + .2f * Math.max(0, l.hp));
            if (l.y > ground) {
                l.y = ground;
                l.vy *= -.18f;
            }
            for (Lump o : lumps) {
                float d = l.x - o.x, room = (l.size + o.size) * .34f;
                if (o != l && Math.abs(d) < room && Math.abs(l.y - o.y) < room) {
                    l.vx += (d == 0 ? 1 : Math.signum(d)) * (room - Math.abs(d)) * 26 * dt;
                }
            }
        }
        if (time - since > limit) {
            // Too long at it: it has gone stale; what is done of it counts
            done += grinding ? .4f + .6f * fine : .4f * pounded();
            flash(tr("simple.mortar.stale"), BAD);
            next();
        }
    }

    private void strike(float force) {
        lastForce = force;
        forceAt = time;
        shake = force;
        boolean over = force > hard, under = force < soft;
        sound(SoundEvents.STONE_HIT, .7f + .5f * (1 - force), .5f + .5f * force);
        float each = (over ? .42f : under ? .06f : .30f + .30f * (force - soft) / (hard - soft)) / (float) Math.sqrt(difficulty);
        boolean hit = false;
        for (Lump l : lumps) {
            float near = Math.abs(l.x - px);
            if (near < 30 && l.hp > 0) {
                l.hp -= each * (1.25f - near / 40);
                hit = true;
            }
            l.vy -= 60 + 130 * force * random.nextFloat();
            l.vx += (random.nextFloat() - .5f) * 120 * force;
        }
        if (hit && !under) {
            scatter(px, 6 + (int) (14 * force), force);
            sound(SoundEvents.GRAVEL_BREAK, 1.2f, .5f);
        }
        if (over) {
            cracks += .5f;
            lost = Math.min(.6f, lost + .035f);
            flash(tr("simple.mortar.too_hard"), BAD);
            sound(SoundEvents.DEEPSLATE_BREAK, .8f, .7f);
            if (cracks >= 4) {
                finish(liveScore() * .5f, true, tr("simple.mortar.cracked"));
                return;
            }
        } else if (under) {
            flash(tr("simple.mortar.too_soft"), DIM);
        } else if (hit) {
            flash(tr("simple.mortar.good"), GOOD);
        }
        lumps.removeIf(l -> l.hp <= 0);
        if (lumps.isEmpty()) {
            grinding = true;
            pace = 0;
            angle = Float.NaN;
            flash(tr("simple.mortar.now_grind"), PERFECT);
            sound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.3f, .5f);
        }
    }

    /** Round and round: how fast the hand goes round the middle of the bowl is how fast it grinds. */
    private void turn(float dt, float tx, float ty) {
        float dx = mx - CX, dy = (my - (RIM + 26)) * 1.4f, a = (float) Mth.atan2(dy, dx);
        if (dx * dx + dy * dy > 120) {
            if (!Float.isNaN(angle)) {
                float go = Mth.wrapDegrees((a - angle) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
                pace += (Math.abs(go) / dt - pace) * Math.min(1, dt * 5);
            }
            angle = a;
        } else {
            pace *= 1 - Math.min(1, dt * 4);
        }
        float x = CX + Mth.cos(a) * 32, bottom = floor(x) - 4 + Mth.sin(a) * 4;
        px += (x - px) * Math.min(1, dt * 18);
        py += (bottom - py) * Math.min(1, dt * 14);
        if (pace > quick) {
            float over = Math.min(1, (pace - quick) / 6);
            lost = Math.min(.6f, lost + over * dt * .10f);
            if (random.nextFloat() < dt * 34 * over) {
                scatter(px, 2, .8f);
            }
            flash(tr("simple.mortar.too_fast"), BAD);
        }
        if (pace > slow) {
            float good = pace > quick ? .4f : 1;
            fine += good * dt * .27f / (float) Math.sqrt(difficulty);
            if (time - lastTick > .16f) {
                lastTick = time;
                sound(SoundEvents.GRINDSTONE_USE, 1.5f + .4f * fine, .12f);
            }
        }
        if (fine >= 1) {
            fine = 1;
            done += 1;
            flash(tr("simple.mortar.fine"), PERFECT);
            sound(SoundEvents.PLAYER_LEVELUP, 1.6f, .35f);
            next();
        }
    }

    @Override
    protected void demo() {
        time = 9;
        done = 1;
        at = 0;
        next();
        for (Lump l : lumps) {
            l.y = floor(l.x) - 8;
            l.hp = .35f + .6f * random.nextFloat();
        }
        lumps.remove(0);
        px = CX - 14;
        py = floor(px) - 10;
        mx = px;
        my = py;
        scatter(px, 16, .7f);
        for (float[] p : grains) {
            p[4] -= random.nextFloat() * .4f;
        }
        lastForce = .6f;
        forceAt = time;
        cracks = 1;
    }

    @Override
    protected void drawGame(GuiGraphics g, float x, float y) {
        mx = x;
        my = y;
        int k = Mth.clamp(at, 0, todo.size() - 1), powder = colors[k];
        float jolt = shake * 2.2f * Mth.sin(time * 90);
        McArt.board(g, "block/spruce_planks", "block/dark_oak_planks", 104, 186, 316, 206);
        g.pose().pushPose();
        g.pose().translate(0, jolt, 0);
        // The mortar, block by block: its stone, the hollow cut open, what lies in it
        McArt.Batch b = new McArt.Batch(g);
        TextureAtlasSprite stone = tex("block/polished_andesite"), rim = tex("block/smooth_stone"), hollow = tex("block/polished_deepslate"), dust = tex("block/white_concrete_powder"), look = McArt.sprite(todo.get(k));
        float level = (grinding ? 13 : 13 * pounded()) + 2.5f * done;
        for (float cy = RIM - 6; cy < 196; cy += CELL) {
            float t = (cy - RIM) / 78, out = cy > 184 ? 52 : cy < RIM ? 82 : Mth.lerp((float) Math.pow(Mth.clamp(t, 0, 1), 1.7), 80, 40);
            for (float cx = CX - 84; cx < CX + 84; cx += CELL) {
                float mid = cx + CELL / 2 - CX, my2 = cy + CELL / 2;
                if (Math.abs(mid) > out) {
                    continue;
                }
                float u = (Math.floorMod((int) (cx / CELL), 4)) / 4f, v = (Math.floorMod((int) (cy / CELL), 4)) / 4f;
                boolean in = Math.abs(mid) < WIDE && my2 < floor(CX + mid) && my2 > RIM - 6;
                if (in) {
                    float deep = (my2 - RIM) / DEEP;
                    if (floor(CX + mid) - my2 < level - Math.abs(mid) * .12f) {
                        float speck = BlockNoise.at((int) cx, (int) cy) * (.30f - .24f * fine);
                        b.part(dust, cx, cy, CELL, CELL, u, v, u + .25f, v + .25f, McArt.lit(powder, .92f - speck));
                    } else {
                        b.part(hollow, cx, cy, CELL, CELL, u, v, u + .25f, v + .25f, McArt.lit(0xFFFFFF, .62f - .26f * deep));
                    }
                } else {
                    float light = .98f - .22f * (mid + 84) / 168 - .16f * Math.max(0, t) + (cy < RIM ? .10f : 0);
                    b.part(cy < RIM ? rim : stone, cx, cy, CELL, CELL, u, v, u + .25f, v + .25f, McArt.lit(0xFFFFFF, light));
                }
            }
        }
        // The lumps: pieces of the ingredient's own picture, smaller as they break
        for (Lump l : lumps) {
            float s = l.size * (.5f + .5f * Math.max(0, l.hp));
            b.part(look, l.x - s / 2 + 1.5f, l.y - s / 2 + 2, s, s, l.u, l.v, l.u + .5f, l.v + .5f, 0x70000000);
            b.part(look, l.x - s / 2, l.y - s / 2, s, s, l.u, l.v, l.u + .5f, l.v + .5f, 0xFFFFFFFF);
        }
        for (float[] p : grains) {
            float t = time - p[4], gy = p[1] + p[3] * t + 260 * t * t, s = 3.4f - 1.6f * t;
            b.part(dust, p[0] + p[2] * t - s / 2, gy, s, s, .25f, .25f, .5f, .5f, McArt.lit(colors[Mth.clamp((int) p[5], 0, colors.length - 1)], .95f));
        }
        b.draw();
        // Its cracks
        int torn = (int) (cracks * 2);
        for (int i = 0; i < torn; i++) {
            float cx = CX + (i % 2 == 0 ? -1 : 1) * (70 - i * 3), cy = RIM + 4 + i * 7;
            for (int j = 0; j < 4; j++) {
                float nx = cx + (i % 2 == 0 ? 1 : -1) * (3 + 3 * (j % 2)) - 2, ny = cy + 7;
                Draw.line(g, cx, cy, nx, ny, 1.4f, 0xE0101014);
                cx = nx;
                cy = ny;
            }
        }
        // The pestle: a head of white stone, a handle of birch up to the hand
        float lean = grinding ? (px - CX) * .55f : (px - CX) * .25f, hx = px + 20 + lean, hy = py - 74;
        McArt.bar(g, "block/stripped_birch_log", px + 2 + lean * .1f, py - 14, hx, hy, 9, 1);
        Draw.line(g, px + 4 + lean * .1f, py - 14, hx + 2.5f, hy, 1.2f, 0x50000000);
        McArt.bar(g, "block/quartz_block_side", px, py + 3, px + (hx - px) * .30f, py + 3 + (hy - py) * .30f, 17, .97f);
        McArt.block(g, "block/quartz_block_side", px - 9, py - 5, 18, 9, .90f);
        McArt.bar(g, "block/gold_block", px + (hx - px) * .29f, py + 3 + (hy - py) * .29f, px + (hx - px) * .34f, py + 3 + (hy - py) * .34f, 14, 1);
        g.pose().popPose();
        // How hard the last blow was; or how fast it turns
        float gx = AX0 + 20, g0 = AY0 + 46, g1 = AY1 - 40, lo = grinding ? slow / 15 : soft, hi = grinding ? quick / 15 : hard;
        plate(g, gx - 10, g0 - 8, gx + 26, g1 + 16);
        track(g, gx, g0, gx + 14, g1);
        Draw.rect(g, gx, Mth.lerp(hi, g1, g0), gx + 14, Mth.lerp(lo, g1, g0), Draw.argb(170, ZONE));
        Draw.rect(g, gx, g0, gx + 14, Mth.lerp(hi, g1, g0), Draw.argb(90, BAD));
        float show = grinding ? Mth.clamp(pace / 15, 0, 1) : lastForce * Mth.clamp(1 - (time - forceAt - .5f) * 1.6f, 0, 1), sy = Mth.lerp(show, g1, g0);
        boolean good = show >= lo && show <= hi;
        fill(g, gx + 3, sy, gx + 11, g1 - 1, good ? GOOD : show > hi ? BAD : 0xFFE0B050);
        Draw.rect(g, gx - 4, sy - 1, gx + 18, sy + 1, 0xFFFFFFFF);
        centered(g, tr(grinding ? "simple.mortar.pace" : "simple.mortar.force"), gx + 8, g1 + 5, TEXT, .7f);
        // What is to be worked; what is left of its time; how fine it is
        for (int i = 0; i < todo.size(); i++) {
            float ix = AX1 - 30, iy = AY0 + 44 + i * 30;
            Draw.rect(g, ix - 13, iy - 13, ix + 13, iy + 13, i < at ? 0xD07CE07A : i == at ? 0xFFFFD84A : 0xA0000000);
            Draw.rect(g, ix - 12, iy - 12, ix + 12, iy + 12, 0xFF4A4038);
            if (i < at) {
                // Ground: a little heap of it
                for (int j = 0; j < 4; j++) {
                    Draw.rect(g, ix - 9 + j * 2, iy + 5 - j * 3, ix + 9 - j * 2, iy + 8 - j * 3, McArt.lit(colors[i], 1 - .08f * j));
                }
            } else {
                Draw.itemAt(g, todo.get(i), ix, iy, 18);
            }
        }
        bar(g, 126, 76, 294, 81, 1 - (time - since) / limit, time - since > limit * .7f ? BAD : 0xFFE0B050);
        if (grinding) {
            bar(g, 126, 86, 294, 92, fine, Draw.lerp(0xFFE0B050, PERFECT, fine));
        }
        Draw.itemAt(g, subject, AX1 - 30, AY1 - 36, 22);
    }

    /** A steady grain for the powder. */
    private static final class BlockNoise {
        static float at(int x, int y) {
            int h = x * 374761393 + y * 668265263;
            h = (h ^ h >>> 13) * 1274126177;
            return ((h ^ h >>> 16) & 255) / 255f;
        }
    }
}
