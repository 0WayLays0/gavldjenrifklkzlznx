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
 * Forging, "frappe en rythme": a bar fills again and again at the hammer's pace; strike once each time (click or Space)
 * while it is in the green, at its end, the later the better. Striking early, or letting a beat pass, is a mistake;
 * too many and the metal cracks. Harder: a quicker pace, a shorter green.
 */
public class ForgeGame extends MinigameScreen {
    private static final float X0 = 50, X1 = 370, Y = 116, BAR_H = 20;

    private final int beats, maxErrors;
    private final float period, window;
    private int beat, errors;
    private boolean struck;
    private float total, beatStart;

    public ForgeGame(@Nullable MetierNet.Start start, double difficulty, long seed, ItemStack subject, ItemStack tool, List<ItemStack> inputs,
                     Component heading, Component sub, float perfectAt, float criticalBelow) {
        super(start, difficulty, seed, subject, tool, inputs, heading, sub, perfectAt, criticalBelow, 0xFFC86A3A);
        this.beats = 7 + (int) Math.round(difficulty);
        this.maxErrors = difficulty >= 1.3 ? 3 : 4;
        this.period = (float) (1.25 / Math.sqrt(difficulty));
        this.window = (float) Mth.clamp(.22 / difficulty, .1, .3);
    }

    @Override
    protected List<Control> controls() {
        return List.of(control("click_space", "simple.forge.ctl"));
    }

    @Override
    protected float liveScore() {
        return total / beats;
    }

    private float fill() {
        return Mth.clamp((time - beatStart) / period, 0, 1);
    }

    @Override
    protected void update(float dt) {
        if (time - beatStart >= period) {
            if (!struck) {
                errors++;
                flash(tr("simple.miss"), BAD);
            }
            beat++;
            struck = false;
            beatStart += period;
        }
        if (errors >= maxErrors) {
            finish(liveScore(), true, tr("simple.forge.cracked"));
        } else if (beat >= beats) {
            finish(liveScore(), false, null);
        }
    }

    private void strike() {
        if (struck || beat >= beats) {
            return;
        }
        struck = true;
        float f = fill();
        if (f >= 1 - window) {
            float q = 1 - (1 - f) / window * .5f;
            total += q;
            flash(tr(q > .85f ? "simple.perfect" : "simple.good"), q > .85f ? PERFECT : GOOD);
            sound(SoundEvents.ANVIL_PLACE, 1.2f + q * .3f, .35f);
        } else {
            errors++;
            flash(tr("simple.too_early"), BAD);
            sound(SoundEvents.ANVIL_LAND, .7f, .3f);
        }
    }

    @Override
    protected void onMouseDown(double mx, double my, int button) {
        if (button == 0) {
            strike();
        }
    }

    @Override
    protected void onKeyDown(int key) {
        if (key == GLFW.GLFW_KEY_SPACE) {
            strike();
        }
    }

    @Override
    protected Component how() {
        return tr("simple.forge.how");
    }

    @Override
    protected float howY() {
        return AY0 + 24;
    }

    @Override
    protected int game() {
        return 3;
    }

    @Override
    protected void drawGame(GuiGraphics g, float mx, float my) {
        float cx = (AX0 + AX1) / 2f;
        plate(g, X0 - 12, Y - 12, X1 + 12, Y + BAR_H + 28);
        // The metal heating in the bar, to strike once it glows in the green at its end
        track(g, X0, Y, X1, Y + BAR_H);
        float z0 = X1 - (X1 - X0) * window;
        Draw.rect(g, z0, Y, X1, Y + BAR_H, Draw.argb(170, ZONE));
        Draw.rect(g, z0, Y - 2, z0 + 1, Y + BAR_H + 2, GOOD);
        float f = fill();
        fill(g, X0 + 1, Y + 4, X0 + 1 + (X1 - X0 - 2) * f, Y + BAR_H - 4, struck ? 0xFF6A6A70 : Draw.heat(.35f + .65f * f));
        // On the anvil: the piece, and the hammer lifted as the metal heats, brought down at the strike
        float anvilX = AX0 + 2.5f * 18, anvilTop = AY0 + 8 * 18 - 24;
        Draw.itemAt(g, subject, anvilX, anvilTop - 4, 14);
        // The hammer turns round the hand holding its handle (up and to the right): raised as the metal heats, its head
        // brought down on the piece at the strike
        float lift = struck ? 0 : 80 * f, scale = 1.1f, turn = 180 + lift;
        double th = Math.toRadians(turn);
        // Where the handle's end lies from the icon's middle once turned (unturned, at the bottom left: -6, 6)
        float hx = (float) (-6 * Math.cos(th) - 6 * Math.sin(th)), hy = (float) (-6 * Math.sin(th) + 6 * Math.cos(th));
        float handX = anvilX + 14, handY = anvilTop - 18;
        Draw.itemRotated(g, tool.isEmpty() ? new ItemStack(net.minecraft.world.item.Items.MACE) : tool, handX - hx * scale, handY - hy * scale, scale, turn);
        centered(g, tr("simple.strikes", Math.min(beat + 1, beats), beats), cx - 70, Y + BAR_H + 10, TEXT, 1);
        centered(g, tr("simple.errors", errors, maxErrors), cx + 70, Y + BAR_H + 10, errors > 0 ? BAD : TEXT, 1);
    }
}
