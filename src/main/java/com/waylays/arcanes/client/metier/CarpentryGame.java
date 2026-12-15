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
 * Carpentry, "scie en cadence": the saw goes back and forth; at each stroke a bar fills, and the side to push is lit
 * (left, then right, and so on). Press that side (the arrow, Q or D, or that mouse button) while the bar is in the green,
 * at its end. The wrong side or the wrong moment is a slip; too many and the board splits. Harder: a quicker cadence,
 * a shorter green.
 */
public class CarpentryGame extends MinigameScreen {
    private static final float X0 = 80, X1 = 340, Y = 152, BAR_H = 10;

    private final int strokes, maxSlips;
    private final float period, window;
    private int stroke, slips;
    private boolean pushed;
    private float total, strokeStart;

    public CarpentryGame(@Nullable MetierNet.Start start, double difficulty, long seed, ItemStack subject, ItemStack tool, List<ItemStack> inputs,
                         Component heading, Component sub, float perfectAt, float criticalBelow) {
        super(start, difficulty, seed, subject, tool, inputs, heading, sub, perfectAt, criticalBelow, 0xFFD0A060);
        this.strokes = 10 + (int) Math.round(difficulty * 2);
        this.maxSlips = difficulty >= 1.3 ? 4 : 5;
        this.period = (float) (.85 / Math.sqrt(difficulty));
        this.window = (float) Mth.clamp(.35 / difficulty, .18, .45);
    }

    /** The side this stroke asks for: 0 left, 1 right. */
    private int side() {
        return stroke % 2;
    }

    @Override
    protected List<Control> controls() {
        return List.of(control("left_right", "simple.carpentry.ctl"));
    }

    @Override
    protected float liveScore() {
        return total / strokes;
    }

    private float fill() {
        return Mth.clamp((time - strokeStart) / period, 0, 1);
    }

    @Override
    protected void update(float dt) {
        if (time - strokeStart >= period) {
            if (!pushed) {
                slips++;
                flash(tr("simple.miss"), BAD);
            }
            stroke++;
            pushed = false;
            strokeStart += period;
        }
        if (slips >= maxSlips) {
            finish(liveScore(), true, tr("simple.carpentry.split"));
        } else if (stroke >= strokes) {
            finish(liveScore(), false, null);
        }
    }

    private void push(int side) {
        if (pushed || stroke >= strokes) {
            return;
        }
        pushed = true;
        float f = fill();
        if (side != side()) {
            slips++;
            flash(tr("simple.carpentry.wrong_side"), BAD);
        } else if (f >= 1 - window) {
            float q = 1 - (1 - f) / window * .4f;
            total += q;
            flash(tr(q > .85f ? "simple.perfect" : "simple.good"), q > .85f ? PERFECT : GOOD);
            sound(SoundEvents.WOOD_HIT, side == 0 ? 1.1f : 1.25f, .5f);
        } else {
            slips++;
            flash(tr("simple.too_early"), BAD);
        }
    }

    @Override
    protected void onMouseDown(double mx, double my, int button) {
        if (button == 0 || button == 1) {
            push(button);
        }
    }

    @Override
    protected void onKeyDown(int key) {
        if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_A) {
            push(0);
        } else if (key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_D) {
            push(1);
        }
    }

    @Override
    protected Component how() {
        return tr("simple.carpentry.how");
    }

    @Override
    protected int game() {
        return 6;
    }

    @Override
    protected void drawGame(GuiGraphics g, float mx, float my) {
        float cx = (AX0 + AX1) / 2f;
        plate(g, cx - 124, 68, cx + 124, Y + BAR_H + 10);
        for (int s = 0; s < 2; s++) {
            boolean lit = s == side() && stroke < strokes;
            float x0 = s == 0 ? cx - 110 : cx + 30, x1 = x0 + 80;
            box(g, x0, 78, x1, 132, lit ? 0xFFA8A8A8 : 0xFF6E6E6E, lit ? PERFECT : 0xFF000000);
            centered(g, Component.literal(s == 0 ? "←" : "→"), (x0 + x1) / 2, 94, lit ? 0xFF2A2A2A : 0xFF4A4A4A, 2.2f);
        }
        // The plank being sawn between them, the saw going the way of the stroke
        Draw.itemAt(g, subject, cx, 100, 22);
        float f = fill(), way = side() == 0 ? -1 : 1;
        Draw.itemRotated(g, tool.isEmpty() ? new ItemStack(net.minecraft.world.item.Items.IRON_AXE) : tool, cx + way * (f - .5f) * 16, 124, .9f, 90 + way * 10);
        track(g, X0, Y, X1, Y + BAR_H);
        Draw.rect(g, X1 - (X1 - X0) * window, Y, X1, Y + BAR_H, Draw.argb(170, ZONE));
        fill(g, X0 + 1, Y + 2, X0 + 1 + (X1 - X0 - 2) * f, Y + BAR_H - 2, pushed ? 0xFF7A7A80 : 0xFFE8C070);
        platedLeft(g, tr("simple.strikes", Math.min(stroke + 1, strokes), strokes), AX0 + 10, AY1 - 34, TEXT, .9f);
        Component slip = tr("simple.errors", slips, maxSlips);
        platedLeft(g, slip, AX1 - 10 - Draw.width(slip, .9f), AY1 - 34, slips > 0 ? BAD : TEXT, .9f);
    }
}
