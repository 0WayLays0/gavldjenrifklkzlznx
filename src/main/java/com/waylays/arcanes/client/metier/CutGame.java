package com.waylays.arcanes.client.metier;

import com.waylays.arcanes.metier.MetierNet;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Cooking, "découpe": the ingredient lies on the chopping board, dotted where it is to be cut; the knife slides over it,
 * back and forth, and is brought down (a click, or space) as it passes over a mark. Each cut parts the slices; beside a
 * mark, the piece is spoilt. When it is all cut, the next ingredient. Harder: more cuts, a quicker knife.
 */
public class CutGame extends MinigameScreen {
    private static final float CX = 206, CY = 142, SIZE = 104, GAP = 6;
    private static final int MISSES = 5;

    private final List<ItemStack> board = new ArrayList<>();
    private final int cuts;
    private final float speed, limit;
    private final boolean[] done;
    private final float[] marks, wide, chips = new float[12 * 5];
    private int round, cut, misses;
    private float knife, down, total, next, chipsAt = -9;

    public CutGame(@Nullable MetierNet.Start start, double difficulty, long seed, ItemStack subject, ItemStack tool, List<ItemStack> inputs,
                   Component heading, Component sub, float perfectAt, float criticalBelow) {
        super(start, difficulty, seed, subject, tool, inputs, heading, sub, perfectAt, criticalBelow, 0xFFC07050);
        for (ItemStack in : inputs) {
            if (!in.isEmpty() && !in.is(Items.BOWL) && board.size() < 3) {
                board.add(in.copyWithCount(1));
            }
        }
        for (int i = 0; board.size() < 2; i++) {
            board.add(board.isEmpty() ? new ItemStack(i == 0 ? Items.CARROT : Items.POTATO) : board.get(0).copy());
        }
        this.cuts = Mth.clamp(3 + (int) Math.round(difficulty * 1.5), 3, 7);
        this.speed = (float) (.52 * Math.sqrt(difficulty));
        this.limit = 9f * board.size() + 6;
        this.marks = new float[cuts];
        this.wide = new float[cuts];
        this.done = new boolean[cuts];
        lay();
    }

    /** The next ingredient on the board, its marks. */
    private void lay() {
        for (int i = 0; i < cuts; i++) {
            marks[i] = (i + 1f) / (cuts + 1) + (random.nextFloat() - .5f) * .35f / (cuts + 1);
        }
        Arrays.fill(done, false);
        Arrays.fill(wide, 0);
        cut = 0;
    }

    @Override
    protected List<Control> controls() {
        return List.of(control("click_space", "simple.cut.ctl"));
    }

    @Override
    protected float liveScore() {
        return Mth.clamp((total - misses * .3f) / (board.size() * cuts), 0, 1);
    }

    private float gaps() {
        float sum = 0;
        for (float w : wide) {
            sum += w * GAP;
        }
        return sum;
    }

    /** Where mark {@code i} is on the board, the slices parted as they are. */
    private float markX(int i) {
        float x = CX - (SIZE + gaps()) / 2 + marks[i] * SIZE;
        for (int j = 0; j < i; j++) {
            x += wide[j] * GAP;
        }
        return x + wide[i] * GAP / 2;
    }

    private float knifeX() {
        return CX + knife * (SIZE / 2 + 26);
    }

    @Override
    protected void update(float dt) {
        float quick = speed * (1 + round * .22f);
        knife = Mth.sin(time * quick * Mth.PI);
        down = Math.max(0, down - dt * 6);
        for (int i = 0; i < cuts; i++) {
            if (done[i]) {
                wide[i] = Math.min(1, wide[i] + dt * 7);
            }
        }
        if (next > 0 && (next -= dt) <= 0) {
            if (++round >= board.size()) {
                finish(liveScore(), false, null);
                return;
            }
            lay();
            sound(SoundEvents.WOOD_PLACE, 1.2f, .5f);
        }
        if (misses >= MISSES) {
            finish(liveScore(), true, tr("simple.cut.ruined"));
        } else if (time >= limit) {
            finish(liveScore(), false, tr("simple.cut.slow"));
        }
    }

    private void chop() {
        if (next > 0 || round >= board.size()) {
            return;
        }
        down = 1;
        float x = knifeX(), best = 99;
        int on = -1;
        for (int i = 0; i < cuts; i++) {
            float d = Math.abs(markX(i) - x);
            if (!done[i] && d < best) {
                best = d;
                on = i;
            }
        }
        if (on < 0 || best > 6.5f) {
            misses++;
            flash(tr("simple.miss"), BAD);
            sound(SoundEvents.SHIELD_BLOCK, 1.4f, .5f);
            return;
        }
        boolean perfect = best <= 2.6f;
        done[on] = true;
        cut++;
        total += perfect ? 1 : .7f;
        flash(tr(perfect ? "simple.perfect" : "simple.good"), perfect ? PERFECT : GOOD);
        sound(SoundEvents.AXE_STRIP, perfect ? 1.7f : 1.4f, .8f);
        // Bits of it fly
        chipsAt = time;
        for (int i = 0; i < chips.length; i += 5) {
            chips[i] = markX(on);
            chips[i + 1] = CY - 30 + random.nextFloat() * 60;
            chips[i + 2] = (random.nextFloat() - .5f) * 90;
            chips[i + 3] = -20 - random.nextFloat() * 60;
            chips[i + 4] = random.nextFloat();
        }
        if (cut >= cuts) {
            next = .75f;
            sound(SoundEvents.NOTE_BLOCK_BELL.value(), 1.5f, .4f);
        }
    }

    @Override
    protected void onMouseDown(double mx, double my, int button) {
        if (button == 0) {
            chop();
        }
    }

    @Override
    protected void onKeyDown(int key) {
        if (key == GLFW.GLFW_KEY_SPACE) {
            chop();
        }
    }

    @Override
    protected void demo() {
        for (int i = 0; i < 2; i++) {
            done[i] = true;
            cut++;
            total++;
        }
    }

    @Override
    protected Component how() {
        return tr("simple.cut.how");
    }

    @Override
    protected int game() {
        return 9;
    }

    @Override
    protected void drawGame(GuiGraphics g, float mx, float my) {
        // The chopping board, its worn lines
        McArt.board(g, "block/stripped_oak_log", "block/dark_oak_planks", 96, 80, 316, 202);
        Draw.rect(g, 298, 134, 308, 148, 0xFF2A1A0E);
        for (int i = 0; i < 9; i++) {
            float x = 112 + (i * 47) % 176, y = 88 + (i * 31) % 100;
            Draw.line(g, x, y, x + 14, y + 5 - i % 3 * 4, 1, 0x40301C0C);
        }
        int shown = Math.min(round, board.size() - 1);
        TextureAtlasSprite s = McArt.sprite(board.get(shown));
        // What waits, and what is done, along the board's side
        for (int i = 0; i < board.size(); i++) {
            float y = 100 + i * 28;
            Draw.rect(g, 44, y - 11, 68, y + 13, i == round ? 0xC0FFD84A : 0xA0000000);
            Draw.rect(g, 45, y - 10, 67, y + 12, 0xFF6A5A48);
            Draw.itemAt(g, board.get(i), 56, y + 1, 18);
            if (i < round) {
                plated(g, Component.literal("✔"), 82, y - 3, GOOD, 1);
            }
        }
        // The ingredient in its slices, their shadow under them
        float leaving = next > 0 && next < .3f ? 1 - next / .3f : 0, x = CX - (SIZE + gaps()) / 2 + leaving * 160, y = CY - SIZE / 2;
        McArt.Batch b = new McArt.Batch(g);
        for (int pass = 0; pass < 2; pass++) {
            float sx = x, from = 0;
            for (int i = 0; i <= cuts; i++) {
                float to = i == cuts ? 1 : marks[i], w = (to - from) * SIZE;
                if (pass == 0) {
                    b.part(s, sx + 3, y + 5, w, SIZE, from, 0, to, 1, 0x60000000);
                } else {
                    b.part(s, sx, y + (i % 2 == 0 ? 0 : -1.5f) * Math.min(1, gaps() / GAP), w, SIZE, from, 0, to, 1, 0xFFFFFFFF);
                }
                sx += w + (i < cuts ? wide[i] * GAP : 0);
                from = to;
            }
        }
        float since = time - chipsAt;
        if (since < .5f) {
            for (int i = 0; i < chips.length; i += 5) {
                float u = .2f + chips[i + 4] * .5f;
                b.part(s, chips[i] + chips[i + 2] * since, chips[i + 1] + chips[i + 3] * since + 260 * since * since, 4, 4, u, u, u + .06f, u + .06f,
                        0xFFFFFFFF);
            }
        }
        b.draw();
        // The marks still to cut
        if (next <= 0) {
            for (int i = 0; i < cuts; i++) {
                if (!done[i]) {
                    float at = markX(i);
                    boolean near = Math.abs(at - knifeX()) <= 6.5f;
                    for (float py = y - 6; py < y + SIZE + 6; py += 7) {
                        Draw.rect(g, at - 1.5f, py - .5f, at + 1.5f, py + 4.5f, 0xA0000000);
                        Draw.rect(g, at - .75f, py, at + .75f, py + 4, near ? GOOD : 0xFFFFFFFF);
                    }
                }
            }
        }
        // The knife: its blade of iron over the board, its handle of dark oak; it comes down with the cut
        float kx = knifeX(), lift = 1 - Mth.sin(down * Mth.PI) * .9f, ky = CY - SIZE / 2 - 12;
        Draw.rect(g, kx - 2 + 9 * lift, ky + 8 * lift, kx + 3 + 9 * lift, ky + SIZE + 18 + 8 * lift, 0x50000000);
        float up = -6 * lift;
        McArt.block(g, "block/iron_block", kx - 4, ky + up, 8, SIZE + 16, .92f);
        Draw.rect(g, kx - 4, ky + up, kx - 2.5f, ky + SIZE + 16 + up, 0xFFFFFFFF);
        Draw.rect(g, kx + 2.5f, ky + up, kx + 4, ky + SIZE + 16 + up, 0xFF6A6E78);
        McArt.tiles(g, "block/dark_oak_planks", kx - 5, ky + SIZE + 16 + up, kx + 5, ky + SIZE + 46 + up, 10, 1f);
        Draw.rect(g, kx - 5, ky + SIZE + 16 + up, kx + 5, ky + SIZE + 18 + up, 0xFFC8A860);
        // The time left, the misses, what is being made
        bar(g, 96, 70, 316, 74, 1 - time / limit, time > limit * .75f ? BAD : 0xFFE0B050);
        plated(g, tr("simple.misses", misses, MISSES), 362, AY0 + 34, misses >= MISSES - 2 ? BAD : TEXT, .9f);
        Draw.rect(g, 346, 116, 378, 148, 0xA0000000);
        Draw.rect(g, 347, 117, 377, 147, 0xFF6A5A48);
        Draw.itemAt(g, subject, 362, 132, 24);
    }
}
