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
 * Medicine, "la dose juste": three doses, one after the other. Hold the left button (or Space) to pour, let go to
 * stop; the nearer the green mark, the better. Poured to the brim, the dose is spilt; two spilt and the remedy is
 * ruined. Harder: a quicker pour, a narrower mark.
 */
public class MedicineGame extends MinigameScreen {
    private static final int DOSES = 3;
    private static final float VX0 = 120, VW = 36, VGAP = 64, VY0 = 72, VY1 = 192;
    /** The bottle the remedy is poured from (a potion of healing, for its red). */
    private static final ItemStack BOTTLE = net.minecraft.world.item.alchemy.PotionContents.createItemStack(net.minecraft.world.item.Items.POTION,
            net.minecraft.world.item.alchemy.Potions.HEALING);

    private final float speed, half;
    private final float[] target = new float[DOSES], poured = new float[DOSES], quality = new float[DOSES];
    private int dose, spilt;
    private boolean pouring;
    private float total;

    public MedicineGame(@Nullable MetierNet.Start start, double difficulty, long seed, ItemStack subject, ItemStack tool, List<ItemStack> inputs,
                        Component heading, Component sub, float perfectAt, float criticalBelow) {
        super(start, difficulty, seed, subject, tool, inputs, heading, sub, perfectAt, criticalBelow, 0xFF60C8B0);
        this.speed = (float) (.32 + .14 * difficulty);
        this.half = (float) Mth.clamp(.07 / difficulty, .03, .1);
        for (int i = 0; i < DOSES; i++) {
            target[i] = .35f + random.nextFloat() * .5f;
        }
    }

    @Override
    protected List<Control> controls() {
        return List.of(control("click_hold", "simple.medicine.ctl"));
    }

    @Override
    protected float liveScore() {
        return total / DOSES;
    }

    @Override
    protected void update(float dt) {
        if (dose < DOSES && pouring) {
            poured[dose] += speed * dt;
            if (poured[dose] >= 1) {
                poured[dose] = 1;
                pouring = false;
                spilt++;
                flash(tr("simple.medicine.spilt"), BAD);
                sound(SoundEvents.BOTTLE_EMPTY, .7f, .6f);
                dose++;
            }
        }
        if (spilt >= 2) {
            finish(liveScore(), true, tr("simple.medicine.ruined"));
        } else if (dose >= DOSES) {
            finish(liveScore(), false, null);
        }
    }

    private void stop() {
        if (!pouring || dose >= DOSES) {
            return;
        }
        pouring = false;
        if (poured[dose] <= 0) {
            return;
        }
        float off = Math.abs(poured[dose] - target[dose]);
        float q = off <= half ? 1 : Mth.clamp(1 - (off - half) / (half * 3), 0, 1) * .8f;
        quality[dose] = q;
        total += q;
        flash(tr(q >= 1 ? "simple.perfect" : q > .4f ? "simple.good" : "simple.miss"), q >= 1 ? PERFECT : q > .4f ? GOOD : BAD);
        sound(SoundEvents.BOTTLE_FILL, .9f + q * .4f, .5f);
        dose++;
    }

    @Override
    protected void onMouseDown(double mx, double my, int button) {
        if (button == 0 && dose < DOSES) {
            pouring = true;
        }
    }

    @Override
    protected void onMouseUp(double mx, double my, int button) {
        if (button == 0) {
            stop();
        }
    }

    @Override
    protected void onKeyDown(int key) {
        if (key == GLFW.GLFW_KEY_SPACE && dose < DOSES) {
            pouring = true;
        }
    }

    @Override
    protected void onKeyUp(int key) {
        if (key == GLFW.GLFW_KEY_SPACE) {
            stop();
        }
    }

    @Override
    protected Component how() {
        return tr("simple.medicine.how");
    }

    @Override
    protected float howY() {
        return AY0 + 10;
    }

    @Override
    protected int game() {
        return 7;
    }

    @Override
    protected void drawGame(GuiGraphics g, float mx, float my) {
        plate(g, VX0 - 20, VY0 - 12, VX0 + DOSES * VW + (DOSES - 1) * VGAP + 20, VY1 + 16);
        for (int i = 0; i < DOSES; i++) {
            float x0 = VX0 + i * (VW + VGAP), x1 = x0 + VW;
            // A flask of glass: the mark to reach in green, the remedy poured into it
            box(g, x0, VY0, x1, VY1, 0xFF1E2630, i == dose ? PERFECT : 0xFF000000);
            float t0 = Mth.lerp(target[i] + half, VY1, VY0), t1 = Mth.lerp(target[i] - half, VY1, VY0);
            Draw.rect(g, x0 + 1, t0, x1 - 1, t1, Draw.argb(190, ZONE));
            float top = Mth.lerp(poured[i], VY1, VY0);
            if (poured[i] > 0) {
                fill(g, x0 + 4, top, x1 - 4, VY1 - 2, i < dose ? (quality[i] >= 1 ? PERFECT : quality[i] > .4f ? GOOD : BAD) : 0xFFE0508A);
            }
            PixelScene.tiles(g, "block/glass", x0, VY0, x1, VY1, VW, 1f);
            // The bottle pouring over the flask being filled
            if (i == dose) {
                Draw.itemRotated(g, BOTTLE, x1 + 6, VY0 - 6, 1f, pouring ? -60 : -20);
                if (pouring) {
                    Draw.rect(g, (x0 + x1) / 2 + 3, VY0 - 2, (x0 + x1) / 2 + 5, top, 0xFFE0508A);
                }
            }
            centered(g, tr("simple.medicine.dose", i + 1), (x0 + x1) / 2, VY1 + 6, i == dose ? TEXT : DIM, .85f);
        }
    }
}
