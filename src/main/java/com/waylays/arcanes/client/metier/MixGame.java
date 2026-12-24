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
 * Cooking, "mélange": a wooden bowl seen from above; the ingredients fall in one after another and make lumps, which
 * turn round with the batter. The mouse holds the whisk: moved over a lump it breaks it, the quicker the better; too
 * quick, the batter splashes over the rim, and once too much is out it is lost. Smooth before the time is out: perfect.
 * Harder: more lumps, a rim that splashes sooner.
 */
public class MixGame extends MinigameScreen {
    private static final float CX = 210, CY = 141, R = 53, RIM = 65, CELL = 6;

    private static final class Lump {
        float x, y, vx, vy, hp = 1, born;
        TextureAtlasSprite look;
    }

    private final List<ItemStack> added = new ArrayList<>();
    private final List<Lump> lumps = new ArrayList<>();
    private final List<float[]> drops = new ArrayList<>();
    private final int perWave;
    private final float limit, most;
    private int wave, broken;
    private float splash, spilt, swirl, spin, speed, wx = CX + 20, wy = CY - 10, mx = -1, my = -1, nextWave = .3f, lastSound;

    public MixGame(@Nullable MetierNet.Start start, double difficulty, long seed, ItemStack subject, ItemStack tool, List<ItemStack> inputs,
                   Component heading, Component sub, float perfectAt, float criticalBelow) {
        super(start, difficulty, seed, subject, tool, inputs, heading, sub, perfectAt, criticalBelow, 0xFFE0C080);
        for (ItemStack in : inputs) {
            if (!in.isEmpty() && !in.is(Items.BOWL) && added.size() < 4) {
                added.add(in.copyWithCount(1));
            }
        }
        for (ItemStack in : new ItemStack[] {new ItemStack(Items.WHEAT), new ItemStack(Items.SUGAR), new ItemStack(Items.EGG)}) {
            if (added.size() < 3) {
                added.add(in);
            }
        }
        this.perWave = Mth.clamp(3 + (int) Math.round(difficulty * 2), 3, 8);
        this.most = (float) (470 / Math.sqrt(difficulty));
        this.limit = 7 + 4.4f * added.size();
    }

    @Override
    protected List<Control> controls() {
        return List.of(control("mouse", "simple.mix.ctl"));
    }

    /** How much of what goes in the bowl is broken up (0 to 1). */
    private float smooth() {
        float gone = broken;
        for (Lump l : lumps) {
            gone += 1 - l.hp;
        }
        return gone / (perWave * added.size());
    }

    @Override
    protected float liveScore() {
        return Mth.clamp(smooth() - spilt * .22f, 0, 1);
    }

    @Override
    protected void update(float dt) {
        if (dt <= 0) {
            return;
        }
        if (wave < added.size() && time >= nextWave) {
            // An ingredient falls in, and makes its lumps
            TextureAtlasSprite look = McArt.sprite(added.get(wave++));
            for (int i = 0; i < perWave; i++) {
                Lump l = new Lump();
                float a = random.nextFloat() * Mth.TWO_PI, d = R * (.15f + .7f * random.nextFloat());
                l.x = CX + Mth.cos(a) * d;
                l.y = CY + Mth.sin(a) * d;
                l.born = time + i * .06f;
                l.look = look;
                lumps.add(l);
            }
            nextWave = time + 3.4f;
            sound(SoundEvents.SLIME_BLOCK_FALL, 1.5f, .6f);
        }
        // The whisk follows the hand, kept in the bowl
        float tx = mx < 0 ? wx : mx, ty = my < 0 ? wy : my, d = Mth.sqrt((tx - CX) * (tx - CX) + (ty - CY) * (ty - CY));
        if (d > R - 6) {
            tx = CX + (tx - CX) / d * (R - 6);
            ty = CY + (ty - CY) / d * (R - 6);
        }
        float vx = (tx - wx) / dt, vy = (ty - wy) / dt, v = Mth.sqrt(vx * vx + vy * vy);
        speed += (Math.min(v, 1600) - speed) * Math.min(1, dt * 9);
        // It carries the batter round with it
        float push = ((wx - CX) * vy - (wy - CY) * vx) / (R * R);
        spin += (Mth.clamp(push, -4, 4) - spin) * Math.min(1, dt * 1.4f);
        swirl += spin * dt;
        for (int i = lumps.size() - 1; i >= 0; i--) {
            Lump l = lumps.get(i);
            if (time < l.born) {
                continue;
            }
            float near = segment(l.x, l.y, wx, wy, tx, ty), rx = l.x - CX, ry = l.y - CY;
            if (near < 15 && speed > 40) {
                l.hp -= Math.min(speed, most * 1.1f) / 210 * dt * (1.2f - near / 30);
                l.vx += vx * dt * 1.2f;
                l.vy += vy * dt * 1.2f;
            } else {
                l.hp = Math.min(1, l.hp + .035f * dt);
            }
            l.vx += (-ry * spin * .8f - l.vx) * Math.min(1, dt * 3);
            l.vy += (rx * spin * .8f - l.vy) * Math.min(1, dt * 3);
            l.x += l.vx * dt;
            l.y += l.vy * dt;
            float out = Mth.sqrt((l.x - CX) * (l.x - CX) + (l.y - CY) * (l.y - CY));
            if (out > R - 7) {
                l.x = CX + (l.x - CX) / out * (R - 7);
                l.y = CY + (l.y - CY) / out * (R - 7);
            }
            if (l.hp <= .08f) {
                lumps.remove(i);
                broken++;
                sound(SoundEvents.SLIME_BLOCK_BREAK, 1.2f + random.nextFloat() * .4f, .5f);
            }
        }
        wx = tx;
        wy = ty;
        // Too quick: over the rim
        float over = speed / most - 1;
        if (over > 0) {
            splash += Math.min(1, over) * dt * 1.7f;
            spilt = Math.min(1, spilt + Math.min(1, over) * dt * .5f);
            if (random.nextFloat() < dt * 40) {
                float a = random.nextFloat() * Mth.TWO_PI;
                drops.add(new float[] {CX + Mth.cos(a) * RIM * .9f, CY + Mth.sin(a) * RIM * .9f, Mth.cos(a) * 70, Mth.sin(a) * 50 - 40, time});
            }
            if (splash > .5f) {
                flash(tr("simple.mix.slower"), BAD);
            }
        } else {
            splash = Math.max(0, splash - dt * .22f);
        }
        drops.removeIf(p -> time - p[4] > .7f);
        if (speed > 120 && time - lastSound > .28f) {
            lastSound = time;
            sound(SoundEvents.HONEY_BLOCK_SLIDE, 1.3f + speed / 1500, .35f);
        }
        if (splash >= 1) {
            finish(liveScore(), true, tr("simple.mix.spilt"));
        } else if (time >= limit || wave >= added.size() && lumps.isEmpty()) {
            finish(liveScore(), false, null);
        }
    }

    /** How far (x, y) is from the segment from (ax, ay) to (bx, by). */
    private static float segment(float x, float y, float ax, float ay, float bx, float by) {
        float dx = bx - ax, dy = by - ay, len = dx * dx + dy * dy, t = len < .01f ? 0 : Mth.clamp(((x - ax) * dx + (y - ay) * dy) / len, 0, 1);
        float px = ax + dx * t - x, py = ay + dy * t - y;
        return Mth.sqrt(px * px + py * py);
    }

    @Override
    protected Component how() {
        return tr("simple.mix.how");
    }

    @Override
    protected int game() {
        return 9;
    }

    @Override
    protected void drawGame(GuiGraphics g, float x, float y) {
        mx = x;
        my = y;
        McArt.board(g, "block/oak_planks", "block/dark_oak_planks", 96, 80, 324, 204);
        float smooth = Mth.clamp(smooth(), 0, 1);
        // The bowl of wood and the batter in it, block by block: its swirl, creamier and more even as it is worked
        McArt.Batch b = new McArt.Batch(g);
        TextureAtlasSprite wood = tex("block/stripped_dark_oak_log"), inside = tex("block/dark_oak_planks"), dough = tex("block/white_concrete_powder");
        int n = (int) (RIM / CELL) + 1;
        for (int i = -n; i <= n; i++) {
            for (int j = -n; j <= n; j++) {
                float px = i * CELL, py = j * CELL, d = Mth.sqrt(px * px + py * py);
                if (d > RIM + 2) {
                    continue;
                }
                float u = ((i + n) % 4) / 4f, v = ((j + n) % 4) / 4f;
                if (d > R + 1) {
                    float light = .85f - .25f * (px + py) / RIM + (d > RIM - 5 ? -.12f : .12f);
                    b.part(wood, CX + px - CELL / 2 + 4, CY + py - CELL / 2 + 7, CELL, CELL, u, v, u + .25f, v + .25f, 0x50000000);
                    b.part(wood, CX + px - CELL / 2, CY + py - CELL / 2, CELL, CELL, u, v, u + .25f, v + .25f, McArt.lit(0xFFE8C8, light));
                } else if (d > R - 5) {
                    b.part(inside, CX + px - CELL / 2, CY + py - CELL / 2, CELL, CELL, u, v, u + .25f, v + .25f, McArt.lit(0xFFFFFF, .5f + .2f * (px + py) / R));
                } else {
                    float a = (float) Mth.atan2(py, px), wave = Mth.sin(a * 3 + d * .17f - swirl * 2.2f);
                    float light = .90f + .08f * wave * (1 - .5f * smooth) - (wave > .8f ? .05f : 0);
                    int color = Draw.lerp(0xFFF4E8CC, 0xFFF0CC84, smooth);
                    b.part(dough, CX + px - CELL / 2, CY + py - CELL / 2, CELL, CELL, u, v, u + .25f, v + .25f, McArt.lit(color, light));
                }
            }
        }
        // The lumps, dusted with flour, smaller as they break; an ingredient drops in from above
        for (Lump l : lumps) {
            float fall = Mth.clamp((time - l.born) / .3f, 0, 1), size = 7 + 9 * l.hp, ly = l.y - (1 - fall) * 60;
            if (time < l.born) {
                continue;
            }
            b.add(dough, l.x - size * .55f, l.y - size * .3f + 2, size * 1.1f, size * .8f, 0x50A07840);
            b.add(l.look, l.x - size / 2, ly - size / 2, size, size, McArt.lit(0xFFF4E4, .95f));
        }
        for (float[] p : drops) {
            float t = time - p[4];
            b.part(dough, p[0] + p[2] * t, p[1] + p[3] * t + 160 * t * t, 5, 5, 0, 0, .25f, .25f, McArt.lit(0xF4D8A0, 1));
        }
        b.draw();
        // The whisk: wires of iron, a handle of oak in the hand
        float tilt = Mth.clamp(speed / most, 0, 1) * Mth.sin(time * 40) * 1.5f, hx = wx + 30 + tilt, hy = wy - 46;
        for (int i = -2; i <= 2; i++) {
            float ox = i * 4.5f;
            Draw.line(g, wx + ox, wy + 3 - Math.abs(i), wx + 13 + ox * .4f, wy - 20, 1.6f, 0xFF50545E);
            Draw.line(g, wx + ox - .5f, wy + 2 - Math.abs(i), wx + 12.5f + ox * .4f, wy - 20, .9f, 0xFFE4E8F0);
        }
        Draw.line(g, wx - 9, wy + 1, wx + 9, wy + 1, 1.6f, 0xFFC8CCD6);
        McArt.bar(g, "block/iron_block", wx + 12, wy - 19, wx + 17, wy - 27, 6, .9f);
        McArt.bar(g, "block/stripped_oak_log", wx + 16, wy - 25, hx, hy, 7, 1f);
        // What goes in, along the board's side; how smooth it is, how near it is to going over
        for (int i = 0; i < added.size(); i++) {
            float sy = 100 + i * 26;
            Draw.rect(g, 50, sy - 11, 72, sy + 11, i < wave ? 0xC07CE07A : 0xA0000000);
            Draw.rect(g, 51, sy - 10, 71, sy + 10, 0xFF6A5A48);
            Draw.itemAt(g, added.get(i), 61, sy, 16);
        }
        bar(g, 96, 70, 324, 74, 1 - time / limit, time > limit * .75f ? BAD : 0xFFE0B050);
        track(g, AX0 + 10, AY0 + 44, AX0 + 17, AY1 - 40);
        fill(g, AX0 + 10, AY1 - 40 - (AY1 - AY0 - 84) * Mth.clamp(splash, 0, 1), AX0 + 17, AY1 - 40, splash > .5f ? BAD : 0xFFE0A040);
        centered(g, tr("simple.mix.splash"), AX0 + 20, AY1 - 34, TEXT, .7f);
        plated(g, tr("simple.mix.lumps", perWave * added.size() - broken), 366, AY0 + 34, TEXT, .9f);
        Draw.itemAt(g, subject, 362, 120, 24);
    }
}
