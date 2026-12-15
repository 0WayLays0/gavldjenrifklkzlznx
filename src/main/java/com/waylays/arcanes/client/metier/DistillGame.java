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
 * Distilling, "garde la température": the still's heat drifts up and down on its own; nudge it back (Up and Down, or Z
 * and S, or the wheel) to keep it in the green band until the distillate is done. The longer in the band, the better;
 * too hot too long and the still bursts. Harder: a narrower band, a wilder drift.
 */
public class DistillGame extends MinigameScreen {
    private static final float GX0 = 190, GX1 = 230, GY0 = 70, GY1 = 196;
    private static final float DURATION = 14, NUDGE = .07f, BURST_AFTER = 1.6f;

    private final float half, wild;
    private float heat = .5f, drift, inBand, hotFor;

    public DistillGame(@Nullable MetierNet.Start start, double difficulty, long seed, ItemStack subject, ItemStack tool, List<ItemStack> inputs,
                       Component heading, Component sub, float perfectAt, float criticalBelow) {
        super(start, difficulty, seed, subject, tool, inputs, heading, sub, perfectAt, criticalBelow, 0xFFA87AE0);
        this.half = (float) Mth.clamp(.13 / Math.sqrt(difficulty), .06, .18);
        this.wild = (float) (.35 + .25 * difficulty);
    }

    @Override
    protected List<Control> controls() {
        return List.of(control("up_down", "simple.distill.ctl"));
    }

    @Override
    protected float liveScore() {
        return time <= 0 ? 0 : Mth.clamp(inBand / DURATION * 1.15f, 0, 1);
    }

    @Override
    protected void update(float dt) {
        // A drift that changes its mind now and then, and pulls away from the middle
        drift += (random.nextFloat() - .5f) * wild * 2.2f * dt;
        drift = Mth.clamp(drift * (1 - .4f * dt), -wild * .5f, wild * .5f);
        heat = Mth.clamp(heat + drift * dt, 0, 1);
        if (Math.abs(heat - .5f) <= half) {
            inBand += dt;
        }
        hotFor = heat >= .97f ? hotFor + dt : 0;
        if (hotFor >= BURST_AFTER) {
            finish(liveScore() * .5f, true, tr("simple.distill.burst"));
        } else if (time >= DURATION) {
            finish(liveScore(), false, null);
        }
    }

    private void nudge(float by) {
        heat = Mth.clamp(heat + by, 0, 1);
        drift *= .6f;
        sound(SoundEvents.FIRE_AMBIENT, by > 0 ? 1.4f : .8f, .3f);
    }

    @Override
    protected void onKeyDown(int key) {
        if (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_W) {
            nudge(NUDGE);
        } else if (key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_S) {
            nudge(-NUDGE);
        }
    }

    @Override
    protected void onScroll(double mx, double my, double dy) {
        if (dy != 0) {
            nudge(dy > 0 ? NUDGE : -NUDGE);
        }
    }

    @Override
    protected Component how() {
        return tr("simple.distill.how");
    }

    @Override
    protected float howY() {
        return AY0 + 10;
    }

    @Override
    protected int game() {
        return 4;
    }

    @Override
    protected void drawGame(GuiGraphics g, float mx, float my) {
        // The still's tube of glass, its liquid as hot as the heat, the band to keep it in, its burst line at the top
        plate(g, GX0 - 14, GY0 - 10, GX1 + 14, GY1 + 6);
        track(g, GX0, GY0, GX1, GY1);
        float yHi = Mth.lerp(.5f + half, GY1, GY0), yLo = Mth.lerp(.5f - half, GY1, GY0);
        Draw.rect(g, GX0, yHi, GX1, yLo, Draw.argb(150, ZONE));
        Draw.rect(g, GX0, GY0, GX1, GY0 + 4, BAD);
        float y = Mth.lerp(heat, GY1, GY0);
        boolean in = Math.abs(heat - .5f) <= half;
        fill(g, GX0 + 3, y, GX1 - 3, GY1 - 1, Draw.lerp(0xFF5A8AFF, 0xFFFF7A3A, heat));
        PixelScene.tiles(g, "block/glass", GX0, GY0, GX1, GY1, GX1 - GX0, 1f);
        Draw.rect(g, GX0 - 8, y - 1.5f, GX1 + 8, y + 1.5f, in ? GOOD : hotFor > 0 ? BAD : 0xFFFFFFFF);
        // The fire under it, as high as the heat
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        float fire = 10 + 16 * heat;
        PixelScene.tile(g, PixelScene.sprite("block/campfire_fire"), (GX0 + GX1) / 2 - fire / 2, GY1 + 2 - fire * .25f, fire, fire, 1, 1, 1, 1);
        g.setColor(1, 1, 1, 1);
        platedLeft(g, tr("simple.distill.heat"), GX1 + 18, y - 4, in ? GOOD : TEXT, .85f);
        // The remedy being made, over the tube
        Draw.itemAt(g, subject, GX0 - 34, GY0 + 14, 18);
        platedLeft(g, tr("simple.time_left", Math.max(0, Math.round(DURATION - time))), AX0 + 10, AY1 - 34, TEXT, .9f);
        Component band = tr("simple.in_band", Math.round(100 * inBand / Math.max(.01f, time)));
        platedLeft(g, band, AX1 - 10 - Draw.width(band, .9f), AY1 - 34, TEXT, .9f);
    }
}
