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
        if (button != 0 || my < BY0 - 10 || my > AY0 + 8 * 18 + 30) {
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
    protected int game() {
        return 1;
    }

    @Override
    protected void drawGame(GuiGraphics g, float mx, float my) {
        float ground = AY0 + 8 * 18;
        for (int i = 0; i < SLOTS; i++) {
            float x0 = BX0 + i * GAP, x1 = x0 + BW, cx = (x0 + x1) / 2;
            // Its farmland, and the wheat on it at the stage it has grown to: golden once ripe, browning before it falls
            PixelScene.tiles(g, "block/farmland_moist", cx - 9, ground, cx + 9, ground + 18, 18, 1f);
            if (growing[i]) {
                float grow = growth[i];
                int stage = grow >= RIPE ? 7 : Mth.clamp((int) (grow / RIPE * 7), 0, 6);
                float dim = grow > .95f ? .55f : 1f;
                net.minecraft.client.renderer.texture.TextureAtlasSprite crop = PixelScene.sprite("block/wheat_stage" + stage);
                com.mojang.blaze3d.systems.RenderSystem.enableBlend();
                PixelScene.tile(g, crop, cx - 16, ground - 32, 32, 32, dim, dim * (grow > .95f ? .8f : 1), dim * (grow > .95f ? .55f : 1), 1);
                g.setColor(1, 1, 1, 1);
                if (grow >= RIPE) {
                    // Ready: what it gives shows over it
                    Draw.itemAt(g, subject, cx, ground - 42 + Mth.sin(time * 6 + i) * 1.5f, 12);
                }
            }
            // How far it has grown, its ripe part at the top
            float bx0 = cx + 18, bx1 = cx + 23;
            track(g, bx0, BY0, bx1, BY1);
            float ripeY = BY1 - (BY1 - BY0) * RIPE;
            Draw.rect(g, bx0, BY0, bx1, ripeY, Draw.argb(150, ZONE));
            if (growing[i]) {
                float top = BY1 - (BY1 - BY0) * Math.min(1, growth[i]);
                fill(g, bx0, top, bx1, BY1, growth[i] >= RIPE ? GOOD : 0xFFC8B050);
            }
            plated(g, Component.literal(String.valueOf(i + 1)), cx, ground + 4, growing[i] && growth[i] >= RIPE ? PERFECT : TEXT, .9f);
        }
        platedLeft(g, tr("simple.harvest.count", picked, plants), AX0 + 10, AY0 + 40, TEXT, .9f);
    }
}
