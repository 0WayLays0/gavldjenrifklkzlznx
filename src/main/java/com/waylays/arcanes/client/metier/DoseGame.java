package com.waylays.arcanes.client.metier;

import com.waylays.arcanes.metier.MetierNet;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Alchemy, "dosage": a pair of copper scales. The weights of the recipe are on one pan; the powder is poured on the other
 * from a paper cone (the button held: the longer, the faster it runs, and what is in the air still falls). The beam has its own weight: it
 * swings before it settles. Still, with its needle in the green, the dose is taken; too much, a pinch can be taken back (the other
 * button), but it costs. Far too much and the pan tips over. Harder: a narrower green, a livelier beam.
 */
public class DoseGame extends MinigameScreen {
    private static final float CX = 210, PIVOT = 98, ARM = 82, CHAIN = 40, MOST = .30f, FALLS = .42f;

    private final List<ItemStack> todo;
    private final int[] colors;
    private final float[] weights;
    /** Pinches still falling: when each lands, how much it is; and, for the eye, grains. */
    private final List<float[]> falling = new ArrayList<>(), grains = new ArrayList<>();
    private final float green, limit;
    private int at = -1, pinches;
    private float powder, tilt, swing, held, still, done, since, lastSound, lastPinch = -9, off;
    private boolean pouring;

    public DoseGame(@Nullable MetierNet.Start start, double difficulty, long seed, ItemStack subject, ItemStack tool, List<ItemStack> inputs,
                    Component heading, Component sub, float perfectAt, float criticalBelow) {
        super(start, difficulty, seed, subject, tool, inputs, heading, sub, perfectAt, criticalBelow, 0xFFE07A4A);
        this.todo = McArt.worked(inputs, 3, 4, Items.REDSTONE, Items.SUGAR, Items.GUNPOWDER);
        this.colors = new int[todo.size()];
        this.weights = new float[todo.size()];
        for (int i = 0; i < colors.length; i++) {
            colors[i] = McArt.mean(todo.get(i));
            // Never two alike in a row
            do {
                weights[i] = 2 + random.nextInt(6);
            } while (i > 0 && weights[i] == weights[i - 1]);
        }
        this.green = (float) Mth.clamp(.075 / Math.sqrt(difficulty), .035, .11);
        this.limit = 13;
    }

    @Override
    protected List<Control> controls() {
        return List.of(control("hold", "simple.dose.ctl_pour"), control("right", "simple.dose.ctl_pinch"));
    }

    @Override
    protected Component how() {
        return tr("simple.dose.how");
    }

    @Override
    protected int game() {
        return 4;
    }

    private float weight() {
        return weights[Mth.clamp(at, 0, weights.length - 1)];
    }

    @Override
    protected float liveScore() {
        return Mth.clamp(done / todo.size(), 0, 1);
    }

    private void next() {
        at++;
        powder = 0;
        pinches = 0;
        held = 0;
        still = 0;
        since = time;
        falling.clear();
        if (at >= todo.size()) {
            finish(liveScore(), false, null);
            return;
        }
        sound(SoundEvents.CHAIN_PLACE, .9f, .5f);
    }

    @Override
    protected void update(float dt) {
        if (at < 0) {
            next();
            tilt = -MOST;
        }
        if (dt <= 0 || at >= todo.size()) {
            return;
        }
        if (pouring) {
            held += dt;
            // A trickle at first, then it runs
            float rate = (.35f + 2.6f * Math.min(1, held * held * .55f)) * (1 + .18f * Mth.sin(time * 9));
            falling.add(new float[]{time + FALLS, rate * dt});
            for (int i = 0; i < 2 + (int) (rate * 1.2f); i++) {
                grains.add(new float[]{(random.nextFloat() - .5f) * (3 + 2.2f * rate), random.nextFloat() * .04f, time, random.nextFloat()});
            }
            if (time - lastSound > .11f) {
                lastSound = time;
                sound(SoundEvents.SAND_FALL, 1.3f + .3f * random.nextFloat(), .25f + .1f * rate);
            }
        } else {
            held = Math.max(0, held - dt * 3);
        }
        for (int i = falling.size() - 1; i >= 0; i--) {
            if (falling.get(i)[0] <= time) {
                powder += falling.remove(i)[1];
            }
        }
        grains.removeIf(p -> time - p[2] > FALLS + p[1]);
        // The beam: pulled to where the weights would have it, swinging past, slowed by the air
        off = (powder - weight()) / (1.2f + weight() * .55f);
        float to = Mth.clamp(off * .55f, -MOST, MOST), live = (float) (26 * Math.sqrt(difficulty));
        swing += ((to - tilt) * live - swing * 2.7f) * dt;
        tilt += swing * dt;
        if (Math.abs(tilt) > MOST) {
            tilt = Math.signum(tilt) * MOST;
            swing *= -.25f;
        }
        boolean in = Math.abs(tilt) < green && Math.abs(swing) < .22f;
        still = in && !pouring && falling.isEmpty() ? still + dt : 0;
        if (still > .75f) {
            // Taken: how near the middle, what it cost
            float fit = 1 - .45f * Math.abs(tilt) / green, late = Mth.clamp((time - since) / limit - .55f, 0, .45f);
            float worth = Mth.clamp(fit - .10f * pinches - .35f * late, .2f, 1);
            done += worth;
            flash(tr(worth > .85f ? "simple.dose.exact" : "simple.dose.good"), worth > .85f ? PERFECT : GOOD);
            sound(SoundEvents.NOTE_BLOCK_BELL.value(), worth > .85f ? 1.6f : 1.2f, .6f);
            next();
        } else if (powder > weight() * 1.75f + 1) {
            finish(liveScore() * .6f, true, tr("simple.dose.tipped"));
        } else if (time - since > limit) {
            flash(tr("simple.dose.late"), BAD);
            done += Math.max(0, .5f - Math.abs(off));
            next();
        }
    }

    @Override
    protected void onMouseDown(double mx, double my, int button) {
        if (button == 0) {
            pouring = true;
        } else if (button == 1 && time - lastPinch > .35f && powder > 0) {
            lastPinch = time;
            pinches++;
            powder = Math.max(0, powder - .12f * weight());
            sound(SoundEvents.SAND_HIT, 1.4f, .5f);
        }
    }

    @Override
    protected void onMouseUp(double mx, double my, int button) {
        if (button == 0) {
            pouring = false;
        }
    }

    @Override
    protected void demo() {
        time = 7;
        done = 1.8f;
        at = Math.min(1, todo.size() - 1);
        since = 3;
        powder = weight() * .82f;
        off = (powder - weight()) / (1.2f + weight() * .55f);
        tilt = off * .55f;
        pouring = true;
        held = .8f;
    }

    @Override
    protected void drawGame(GuiGraphics g, float x, float y) {
        McArt.board(g, "block/spruce_planks", "block/dark_oak_planks", 70, 190, 350, 206);
        int k = Mth.clamp(at, 0, todo.size() - 1), color = colors[k];
        // The column of copper on its foot
        McArt.tiles(g, "block/cut_copper", CX - 26, 180, CX + 26, 190, 10, 1);
        McArt.tiles(g, "block/cut_copper", CX - 16, 172, CX + 16, 180, 8, .92f);
        McArt.tiles(g, "block/copper_block", CX - 5, PIVOT - 4, CX + 5, 172, 10, 1);
        Draw.rect(g, CX + 2, PIVOT - 4, CX + 5, 172, 0x40000000);
        // The dial behind its needle: green in the middle
        for (int i = -10; i <= 10; i++) {
            float a = i * .062f, near = Math.abs(a) * .5f;
            float sx = CX + Mth.sin(a) * 46, sy = PIVOT + Mth.cos(a) * 46;
            Draw.rect(g, sx - 2, sy - 2, sx + 2, sy + 2, near < green ? GOOD : near < green * 2 ? 0xFFE0B050 : 0xFF7A6A5C);
        }
        float n = -tilt * 2;
        Draw.line(g, CX, PIVOT, CX + Mth.sin(n) * 43, PIVOT + Mth.cos(n) * 43, 2.6f, 0xFF1A1410);
        Draw.line(g, CX, PIVOT, CX + Mth.sin(n) * 43, PIVOT + Mth.cos(n) * 43, 1.4f, Math.abs(tilt) < green ? GOOD : 0xFFF4F0E6);
        // The beam, tilted, a boss of gold at its middle; the two pans hang straight
        float c = Mth.cos(tilt), s = Mth.sin(tilt), lx = CX - ARM * c, ly = PIVOT - ARM * s, rx = CX + ARM * c, ry = PIVOT + ARM * s;
        McArt.bar(g, "block/copper_block", lx - 5 * c, ly - 5 * s, rx + 5 * c, ry + 5 * s, 7, 1);
        Draw.line(g, lx, ly + 2.4f, rx, ry + 2.4f, 1.2f, 0x60000000);
        McArt.block(g, "block/gold_block", CX - 7, PIVOT - 7, 14, 14, 1);
        McArt.block(g, "block/gold_block", CX - 3.5f, PIVOT - 14, 7, 7, 1);
        pan(g, lx, ly);
        pan(g, rx, ry);
        // The weights: gold for five, iron for one
        int w = Math.round(weight()), gold = w / 5, iron = w % 5;
        float px = lx - (gold * 13 + iron * 9) / 2f + 5;
        for (int i = 0; i < gold; i++, px += 13) {
            weight(g, "block/gold_block", px, ly + CHAIN, 12, 15);
        }
        for (int i = 0; i < iron; i++, px += 9) {
            weight(g, "block/iron_block", px, ly + CHAIN, 8, 9);
        }
        // The powder, in a heap, and what falls on it
        float full = Mth.clamp(powder / (weight() * 1.4f + 1), 0, 1), tall = 24 * Mth.sqrt(full), wide = 27 * Mth.sqrt(Math.min(1, full * 1.6f));
        McArt.Batch b = new McArt.Batch(g);
        TextureAtlasSprite dust = tex("block/white_concrete_powder");
        for (float h = 0; h < tall; h += 3) {
            float half = wide * (1 - h / Math.max(1, tall) * .85f);
            for (float u = -half; u < half; u += 3) {
                b.part(dust, rx + u, ry + CHAIN - 3 - h, 3, 3, Math.floorMod((int) (u + 60), 16) / 16f, Math.floorMod((int) h, 16) / 16f, Math.floorMod((int) (u + 60), 16) / 16f + .06f, Math.floorMod((int) h, 16) / 16f + .06f,
                        McArt.lit(color, .84f + .16f * h / Math.max(1, tall) - .10f * (u / 27)));
            }
        }
        float from = AY0 + 36, down = ry + CHAIN - 4 - tall;
        for (float[] p : grains) {
            float t = Mth.clamp((time - p[2] - p[1]) / FALLS, 0, 1);
            if (t > 0) {
                b.part(dust, rx + p[0] * (.4f + t) - 1, Mth.lerp(t * t, from, down), 2.4f, 2.4f + 2.5f * t, .25f, .25f, .4f, .4f, McArt.lit(color, .85f + .15f * p[3]));
            }
        }
        b.draw();
        // The paper cone it comes from, tipped as it pours
        g.pose().pushPose();
        g.pose().translate(rx, from - 2, 0);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(pouring ? -8 + 4 * Mth.sin(time * 40) : -52));
        for (int i = 0; i < 9; i++) {
            float half = 1.5f + i * 1.9f;
            McArt.block(g, "block/white_wool", -half, -3 - i * 3, half * 2, 3.2f, i == 8 ? 1 : .82f + .015f * i);
        }
        Draw.itemAt(g, todo.get(k), 0, -28, 15);
        g.pose().popPose();
        if (still > 0) {
            // Settling: the needle's green fills
            bar(g, CX - 26, PIVOT + 54, CX + 26, PIVOT + 58, still / .75f, PERFECT);
        }
        // The doses, done and to come; the time for this one
        for (int i = 0; i < todo.size(); i++) {
            float ix = AX0 + 26, iy = AY0 + 46 + i * 28;
            Draw.rect(g, ix - 13, iy - 12, ix + 13, iy + 12, i < at ? 0xD07CE07A : i == at ? 0xFFFFD84A : 0xA0000000);
            Draw.rect(g, ix - 12, iy - 11, ix + 12, iy + 11, 0xFF4A4038);
            Draw.itemAt(g, todo.get(i), ix, iy, 16);
            if (i >= at) {
                text(g, Component.literal("×" + Math.round(weights[i])), ix + 16, iy - 4, i == at ? PERFECT : DIM, .9f);
            }
        }
        bar(g, 126, 76, 294, 80, 1 - (time - since) / limit, time - since > limit * .7f ? BAD : 0xFFE0B050);
        Draw.itemAt(g, subject, AX1 - 24, AY1 - 40, 22);
    }

    /** A pan of copper on its three chains, hung from ({@code x}, {@code y}). */
    private static void pan(GuiGraphics g, float x, float y) {
        for (int i = -1; i <= 1; i++) {
            Draw.line(g, x, y, x + i * 30, y + CHAIN, 1.8f, 0xFF20242C);
            Draw.line(g, x, y, x + i * 30, y + CHAIN, .8f, 0xFF9AA2B0);
        }
        McArt.tiles(g, "block/copper_block", x - 36, y + CHAIN, x + 36, y + CHAIN + 5, 9, 1.05f);
        McArt.tiles(g, "block/cut_copper", x - 28, y + CHAIN + 5, x + 28, y + CHAIN + 9, 8, .8f);
        Draw.rect(g, x - 36, y + CHAIN, x + 36, y + CHAIN + 1, 0x70FFFFFF);
        McArt.block(g, "block/gold_block", x - 3, y - 4, 6, 6, 1);
    }

    /** A weight standing on a pan whose top is at {@code y}. */
    private static void weight(GuiGraphics g, String texture, float x, float y, float w, float h) {
        McArt.block(g, texture, x - w / 2, y - h, w, h, 1);
        Draw.rect(g, x + w / 2 - 2, y - h, x + w / 2, y, 0x40000000);
        Draw.rect(g, x - w / 2, y - h, x + w / 2, y - h + 1, 0x60FFFFFF);
        McArt.block(g, texture, x - 2, y - h - 3.5f, 4, 4, .9f);
    }
}
