package com.waylays.arcanes.client.metier;

import com.waylays.arcanes.metier.MetierNet;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Harvest, "cueille au bon moment": five plants grow one after another, each bar filling up; pick a plant (a click on
 * it, or its number) when its bar is in the green, at the top. Too early, it is bruised; too late, it falls. Harder:
 * quicker plants, more at once.
 */
public class HarvestGame extends MinigameScreen {
    private static final int SLOTS = 5;
    private static final float RIPE = .72f;
    private static final float BX0 = 70, GAP = 58, BW = 40, BY0 = 78, BY1 = 170;

    private final int plants, maxAtOnce;
    private final float[] growth = new float[SLOTS], growTime = new float[SLOTS];
    private final boolean[] growing = new boolean[SLOTS];
    private int started, handled, picked;
    private float total, nextAt = .4f;

    public HarvestGame(@Nullable MetierNet.Start start, double difficulty, long seed, ItemStack subject, ItemStack tool, Component heading,
                       Component sub, float perfectAt, float criticalBelow) {
        super(start, difficulty, seed, subject, tool, List.of(), heading, sub, perfectAt, criticalBelow, 0xFF6A9A52);
        this.plants = 8 + (int) Math.round(difficulty * 2);
        this.maxAtOnce = difficulty > 1.1 ? 3 : 2;
    }

    @Override
    protected List<Control> controls() {
        return List.of(control("numbers", "simple.harvest.ctl"));
    }

    @Override
    protected float liveScore() {
        return total / plants;
    }

    private int active() {
        int n = 0;
        for (boolean b : growing) {
            n += b ? 1 : 0;
        }
        return n;
    }

    @Override
    protected void update(float dt) {
        if (started < plants && time >= nextAt && active() < maxAtOnce) {
            int slot = random.nextInt(SLOTS);
            for (int i = 0; i < SLOTS && growing[slot]; i++) {
                slot = (slot + 1) % SLOTS;
            }
            if (!growing[slot]) {
                growing[slot] = true;
                growth[slot] = 0;
                growTime[slot] = (float) ((1.6 + random.nextFloat() * .7) / Math.sqrt(difficulty));
                started++;
                nextAt = time + (float) (.7 / difficulty) + random.nextFloat() * .4f;
            }
        }
        for (int i = 0; i < SLOTS; i++) {
            if (growing[i]) {
                growth[i] += dt / growTime[i];
                if (growth[i] >= 1) {
                    // Left too long: it falls
                    growing[i] = false;
                    handled++;
                    flash(tr("simple.harvest.fell"), BAD);
                }
            }
        }
        if (handled >= plants) {
            finish(liveScore(), false, null);
        }
    }

    private void pick(int slot) {
        if (slot < 0 || slot >= SLOTS || !growing[slot]) {
            return;
        }
        growing[slot] = false;
        handled++;
        float g = growth[slot];
        if (g < RIPE) {
            flash(tr("simple.harvest.bruised"), BAD);
            sound(SoundEvents.CROP_BREAK, .7f, .6f);
        } else {
            boolean best = g >= .8f && g <= .95f;
            total += best ? 1 : .7f;
            picked++;
            flash(tr(best ? "simple.perfect" : "simple.good"), best ? PERFECT : GOOD);
            sound(SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, best ? 1.2f : 1f, .7f);
        }
    }

    @Override
    protected void onMouseDown(double mx, double my, int button) {
        if (button != 0 || my < BY0 - 10 || my > BY1 + 22) {
            return;
        }
        for (int i = 0; i < SLOTS; i++) {
            float x0 = BX0 + i * GAP;
            if (mx >= x0 - 6 && mx <= x0 + BW + 6) {
                pick(i);
            }
        }
    }

    @Override
    protected void onKeyDown(int key) {
        if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_5) {
            pick(key - GLFW.GLFW_KEY_1);
        } else if (key >= GLFW.GLFW_KEY_KP_1 && key <= GLFW.GLFW_KEY_KP_5) {
            pick(key - GLFW.GLFW_KEY_KP_1);
        }
    }

    @Override
    protected Component how() {
        return tr("simple.harvest.how");
    }

    @Override
    protected void drawGame(GuiGraphics g, float mx, float my) {
        float cx = (AX0 + AX1) / 2f;
        for (int i = 0; i < SLOTS; i++) {
            float x0 = BX0 + i * GAP, x1 = x0 + BW;
            Draw.rect(g, x0, BY0, x1, BY1, TRACK);
            float ripeY = BY1 - (BY1 - BY0) * RIPE;
            Draw.rect(g, x0, BY0, x1, ripeY, ZONE);
            if (growing[i]) {
                float top = BY1 - (BY1 - BY0) * Math.min(1, growth[i]);
                Draw.rect(g, x0 + 4, top, x1 - 4, BY1, growth[i] >= RIPE ? GOOD : 0xFFB8A050);
            }
            centered(g, Component.literal(String.valueOf(i + 1)), (x0 + x1) / 2, BY1 + 6, TEXT, 1.2f);
        }
        text(g, tr("simple.harvest.count", picked, plants), AX0 + 10, AY1 - 30, TEXT, .9f);
    }
}
