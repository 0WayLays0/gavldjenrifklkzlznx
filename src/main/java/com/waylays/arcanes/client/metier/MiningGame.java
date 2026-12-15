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
 * Mining, "frappe juste": a white mark sweeps along a bar; strike (click or Space) while it is in the green zone, best
 * in its middle. The zone moves after each strike. A strike beside the zone shakes the rock; shaken too often it caves
 * in. A worse pick (harder): a narrower zone, a quicker mark.
 */
public class MiningGame extends MinigameScreen {
    private static final float X0 = 40, X1 = 380, Y = 118, BAR_H = 22;

    private final int strikes, maxMiss;
    private final float speed, zone;
    private float cursor, dir = 1, zoneAt;
    private int done, missed;
    private float total, lastStrike = -1;

    public MiningGame(@Nullable MetierNet.Start start, double difficulty, long seed, ItemStack subject, ItemStack tool, Component heading,
                      Component sub, float perfectAt, float criticalBelow) {
        super(start, difficulty, seed, subject, tool, List.of(), heading, sub, perfectAt, criticalBelow, 0xFF8A7458);
        this.strikes = 5 + (int) Math.round(difficulty * 1.2);
        this.maxMiss = difficulty >= 1.3 ? 2 : 3;
        this.speed = (float) (.55 + .35 * difficulty);
        this.zone = (float) Mth.clamp(.2 / difficulty, .07, .3);
        this.zoneAt = nextZone();
    }

    private float nextZone() {
        return zone / 2 + random.nextFloat() * (1 - zone);
    }

    @Override
    protected List<Control> controls() {
        return List.of(control("click_space", "simple.mining.ctl"));
    }

    @Override
    protected float liveScore() {
        return total / strikes;
    }

    @Override
    protected void update(float dt) {
        cursor += dir * speed * dt;
        if (cursor > 1) {
            cursor = 2 - cursor;
            dir = -1;
        } else if (cursor < 0) {
            cursor = -cursor;
            dir = 1;
        }
        if (missed >= maxMiss) {
            finish(liveScore(), true, tr("simple.mining.collapse"));
        } else if (done >= strikes) {
            finish(liveScore(), false, null);
        }
    }

    private void strike() {
        if (time - lastStrike < .15f || done >= strikes) {
            return;
        }
        lastStrike = time;
        done++;
        float d = Math.abs(cursor - zoneAt);
        if (d <= zone * .18f) {
            total += 1;
            flash(tr("simple.perfect"), PERFECT);
            sound(SoundEvents.STONE_BREAK, 1.3f, .7f);
        } else if (d <= zone / 2) {
            total += .75f;
            flash(tr("simple.good"), GOOD);
            sound(SoundEvents.STONE_HIT, 1.1f, .7f);
        } else {
            missed++;
            flash(tr("simple.miss"), BAD);
            sound(SoundEvents.STONE_HIT, .6f, .7f);
        }
        zoneAt = nextZone();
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
        return tr("simple.mining.how");
    }

    @Override
    protected float howY() {
        return AY0 + 24;
    }

    @Override
    protected int game() {
        return 0;
    }

    @Override
    protected void drawGame(GuiGraphics g, float mx, float my) {
        float cx = (AX0 + AX1) / 2f;
        plate(g, X0 - 12, Y - 30, X1 + 12, Y + BAR_H + 12);
        // The rock face as a strip of stone, the vein to strike in ore, its heart in gold
        Draw.rect(g, X0 - 1, Y - 1, X1 + 1, Y + BAR_H + 1, 0xFF000000);
        PixelScene.tiles(g, "block/stone", X0, Y, X1, Y + BAR_H, BAR_H, .62f);
        float z0 = X0 + (X1 - X0) * (zoneAt - zone / 2), z1 = X0 + (X1 - X0) * (zoneAt + zone / 2);
        PixelScene.tiles(g, "block/iron_ore", z0, Y, z1, Y + BAR_H, BAR_H, 1f);
        float zc = X0 + (X1 - X0) * zoneAt, pw = (z1 - z0) * .18f;
        Draw.rect(g, zc - pw, Y, zc + pw, Y + BAR_H, 0x66FFD84A);
        Draw.rect(g, z0, Y - 1, z1, Y, GOOD);
        Draw.rect(g, z0, Y + BAR_H, z1, Y + BAR_H + 1, GOOD);
        // The pick over the mark, swung down a moment at each strike
        float c = X0 + (X1 - X0) * cursor;
        Draw.rect(g, c - 1, Y - 3, c + 1, Y + BAR_H + 3, 0xFFFFFFFF);
        float swing = time - lastStrike < .18f ? -45 + 300 * (time - lastStrike) : 0;
        Draw.itemRotated(g, tool.isEmpty() ? new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE) : tool, c + 6, Y - 14, 1.2f, swing);
        // What is worked, on the left
        Draw.itemAt(g, subject, X0 - 2, Y - 18, 14);
        plated(g, tr("simple.strikes", done, strikes), cx - 70, Y + 44, TEXT, 1);
        plated(g, tr("simple.misses", missed, maxMiss), cx + 70, Y + 44, missed > 0 ? BAD : TEXT, 1);
    }
}
