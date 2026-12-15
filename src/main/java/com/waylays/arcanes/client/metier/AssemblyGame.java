package com.waylays.arcanes.client.metier;

import com.waylays.arcanes.metier.MetierNet;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Crafting, "suis l'ordre": a row of arrows is shown; press them in order (the arrow keys, or Z Q S D), before the time
 * runs out. Three rows make the piece. A wrong key is a mistake; too many and the work is spoilt. Harder: longer rows,
 * less time.
 */
public class AssemblyGame extends MinigameScreen {
    private static final String[] ARROWS = {"↑", "→", "↓", "←"};
    private static final int ROUNDS = 3;

    private final int length, maxErrors;
    private final float roundTime;
    private final int[] row;
    private int round, pos, good, errors, missed;
    private float roundStart, bonus;

    public AssemblyGame(@Nullable MetierNet.Start start, double difficulty, long seed, ItemStack subject, ItemStack tool, List<ItemStack> inputs,
                        Component heading, Component sub, float perfectAt, float criticalBelow) {
        super(start, difficulty, seed, subject, tool, inputs, heading, sub, perfectAt, criticalBelow, 0xFFB08A5A);
        this.length = 3 + (int) Math.round(difficulty * 1.5);
        this.maxErrors = difficulty >= 1.3 ? 3 : 4;
        this.roundTime = (float) (length * 1.1 / Math.sqrt(difficulty) + 2);
        this.row = new int[length];
        newRow();
    }

    private void newRow() {
        for (int i = 0; i < length; i++) {
            row[i] = random.nextInt(4);
        }
        pos = 0;
        roundStart = time;
    }

    @Override
    protected List<Control> controls() {
        return List.of(control("arrows", "simple.assembly.ctl"));
    }

    @Override
    protected float liveScore() {
        float keys = length * ROUNDS;
        return Mth.clamp((good - errors * .5f) / keys * .85f + bonus / ROUNDS * .15f, 0, 1);
    }

    @Override
    protected void update(float dt) {
        if (time - roundStart > roundTime) {
            // Out of time: what was left of the row is lost
            missed += length - pos;
            flash(tr("simple.too_slow"), BAD);
            nextRound();
        }
        if (errors >= maxErrors) {
            finish(liveScore(), true, tr("simple.assembly.spoilt"));
        } else if (round >= ROUNDS) {
            finish(liveScore(), false, null);
        }
    }

    private void nextRound() {
        round++;
        if (round < ROUNDS) {
            newRow();
        }
    }

    private void press(int dir) {
        if (round >= ROUNDS) {
            return;
        }
        if (row[pos] == dir) {
            good++;
            pos++;
            sound(SoundEvents.WOOD_PLACE, 1 + pos * .08f, .6f);
            if (pos >= length) {
                bonus += Mth.clamp(1 - (time - roundStart) / roundTime, 0, 1);
                flash(tr("simple.good"), GOOD);
                nextRound();
            }
        } else {
            errors++;
            flash(tr("simple.miss"), BAD);
            sound(SoundEvents.ITEM_BREAK, 1.4f, .4f);
        }
    }

    @Override
    protected void onKeyDown(int key) {
        int dir = switch (key) {
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> 0;
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> 1;
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> 2;
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> 3;
            default -> -1;
        };
        if (dir >= 0) {
            press(dir);
        }
    }

    @Override
    protected Component how() {
        return tr("simple.assembly.how");
    }

    @Override
    protected int game() {
        return 2;
    }

    @Override
    protected void drawGame(GuiGraphics g, float mx, float my) {
        float cx = (AX0 + AX1) / 2f;
        if (round < ROUNDS) {
            // The moves as slots of a crafting grid, then the crafting arrow and the piece they make
            float size = 30, gap = 6, rowW = length * size + (length - 1) * gap, groupW = rowW + 50;
            float x = cx - groupW / 2, y = 88;
            plate(g, x - 12, y - 12, x + groupW + 12, 162);
            for (int i = 0; i < length; i++) {
                float x0 = x + i * (size + gap);
                boolean now = i == pos;
                box(g, x0, y, x0 + size, y + size, i < pos ? 0xFF6E9A5A : now ? 0xFFA8A8A8 : 0xFF8B8B8B, now ? PERFECT : 0xFF000000);
                centered(g, Component.literal(ARROWS[row[i]]), x0 + size / 2 + .5f, y + 8, i < pos ? 0xFFE8FFE0 : 0xFF2A2A2A, 1.6f);
            }
            float ax = x + rowW + 8;
            centered(g, Component.literal("⇨"), ax + 7, y + 9, 0xFFD8D8D8, 1.4f);
            box(g, ax + 18, y, ax + 18 + size, y + size, 0xFF8B8B8B, 0xFF000000);
            Draw.itemAt(g, subject, ax + 18 + size / 2, y + size / 2, 20);
            bar(g, x, 140, x + groupW, 146, 1 - (time - roundStart) / roundTime, 0xFF80D838);
        }
        platedLeft(g, tr("simple.round", Math.min(round + 1, ROUNDS), ROUNDS), AX0 + 10, AY1 - 34, TEXT, .9f);
        Component err = tr("simple.errors", errors, maxErrors);
        platedLeft(g, err, AX1 - 10 - Draw.width(err, .9f), AY1 - 34, errors > 0 ? BAD : TEXT, .9f);
    }
}
