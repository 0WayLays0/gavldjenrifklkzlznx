package com.waylays.arcanes.client.metier;

import com.waylays.arcanes.metier.MetierDefs;
import com.waylays.arcanes.metier.MetierNet;
import com.waylays.arcanes.registry.ModItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Winding a bandage round a bleeding arm: the mouse carries the roll, up in front of the arm and down behind it, turn
 * after turn along it. How quickly it is carried is how hard it pulls: in the green band the turn holds; too slow, it is
 * loose and the blood goes through; too quick, it tears. The bleeding rises all the while, and falls with each good turn;
 * at its height, nothing stops it any more. Harder: more turns, a narrower band, a quicker bleeding.
 */
public class BandageGame extends MinigameScreen {
    private static final float X0 = 44, X1 = 360, Y0 = 104, Y1 = 176, TOP = 92, BOTTOM = 188, WOUND = 214;
    private static final int SKIN = 0xE9B48C;

    private final int turns;
    private final float band, bleedRate;
    private final float[] quality;
    private int turn;
    private boolean front = true;
    private float roll = BOTTOM, pull, target = .5f, good, spent, tight, blood = .38f, my = -1, torn;

    public BandageGame(@Nullable MetierNet.Start start, double difficulty, long seed, ItemStack subject, ItemStack tool, List<ItemStack> inputs,
                       Component heading, Component sub, float perfectAt, float criticalBelow) {
        super(start, difficulty, seed, subject, tool, inputs, heading, sub, perfectAt, criticalBelow, 0xFFD8C8B0);
        this.turns = Mth.clamp(6 + (int) Math.round(difficulty * 2), 6, 11);
        this.band = (float) Mth.clamp(.20 / Math.sqrt(difficulty), .11, .26);
        this.bleedRate = (float) (.042 * difficulty);
        this.quality = new float[turns];
    }

    @Override
    protected List<Control> controls() {
        return List.of(control("mouse", "simple.bandage.ctl"));
    }

    @Override
    protected float liveScore() {
        float sum = 0;
        for (int i = 0; i < turn; i++) {
            sum += quality[i];
        }
        return Mth.clamp(sum / turns * .88f + (turn >= turns ? .12f * (1 - blood) : 0), 0, 1);
    }

    @Override
    protected void update(float dt) {
        if (dt <= 0) {
            return;
        }
        torn = Math.max(0, torn - dt);
        blood += bleedRate * dt;
        float want = my < 0 ? roll : Mth.clamp(my, TOP, BOTTOM), before = roll;
        roll = Mth.approach(roll, want, 700 * dt);
        // How hard it pulls: how quickly it goes the way it should (1: twice as quick as is right for a middling pull)
        float along = (front ? before - roll : roll - before) / dt;
        pull += (Mth.clamp(along / 420, 0, 1.2f) - pull) * Math.min(1, dt * 7);
        if (along > 5) {
            spent += dt;
            float d = Math.abs(pull - target);
            good += dt * (d <= band ? 1 : Math.max(0, 1 - (d - band) / .3f));
            tight = pull > target + band + .3f ? tight + dt : 0;
            if (tight > .16f && torn <= 0) {
                torn = .8f;
                tight = 0;
                good *= .5f;
                blood += .05f;
                flash(tr("simple.bandage.torn"), BAD);
                sound(SoundEvents.WOOL_BREAK, 1.5f, .8f);
            }
        }
        if (front && roll <= TOP + 4) {
            front = false;
        } else if (!front && roll >= BOTTOM - 4) {
            endTurn();
        }
        if (blood >= 1) {
            finish(liveScore(), true, tr("simple.bandage.bled"));
        } else if (turn >= turns) {
            finish(liveScore(), false, null);
        }
    }

    private void endTurn() {
        float q = spent <= 0 ? 0 : Mth.clamp(good / spent * 1.12f, 0, 1);
        quality[turn++] = q;
        blood = Math.max(.02f, blood - (.02f + .13f * q));
        front = true;
        good = spent = tight = 0;
        target = .38f + random.nextFloat() * .26f;
        flash(tr(q > .8f ? "simple.perfect" : q > .45f ? "simple.good" : "simple.bandage.loose"), q > .8f ? PERFECT : q > .45f ? GOOD : BAD);
        sound(SoundEvents.WOOL_PLACE, .9f + q * .6f, .7f);
    }

    @Override
    protected void demo() {
        turn = turns / 2 + 1;
        java.util.Arrays.fill(quality, 0, turn, .9f);
        quality[1] = .2f;
        spent = good = 1;
        roll = (TOP + BOTTOM) / 2;
        front = true;
    }

    @Override
    protected Component how() {
        return tr("simple.bandage.how");
    }

    @Override
    protected Component nothingGiven(MetierDefs.Outcome outcome) {
        return tr(outcome == MetierDefs.Outcome.CRITICAL ? "simple.bandage.open" : "simple.bandage.closed");
    }

    @Override
    protected int game() {
        return 7;
    }

    private float turnX(int i) {
        return WOUND - 62 + i * 104f / (turns - 1);
    }

    /** One turn of bandage in front of the arm, from its bottom up to {@code top}: slanted, its weave, its edges, the blood through it. */
    private void wrap(McArt.Batch b, int i, float top, float q) {
        float w = 30, slant = 9, x = turnX(i);
        for (float y = Y1 + 2; y > Math.max(Y0 - 2, top); y -= 4) {
            float y0 = Math.max(y - 4, Math.max(Y0 - 2, top)), t0 = (Y1 + 2 - y) / (Y1 - Y0 + 4), t1 = (Y1 + 2 - y0) / (Y1 - Y0 + 4);
            float loose = (1 - q) * 3 * Mth.sin(t0 * 9 + i * 2), light = 1.02f - .26f * Math.abs(t0 - .45f) - (i % 2 == 0 ? 0 : .05f);
            float xa = x + slant * t0 + loose, xb = x + slant * t1 + loose;
            var wool = tex("block/white_wool");
            b.slanted(wool, xb, xa, y0, w, y - y0, 0, 0, 1, .25f, McArt.lit(0xFFF6E6, light));
            b.slanted(wool, xb, xa, y0, 2, y - y0, 0, 0, .1f, .25f, McArt.lit(0xB8AA94, light));
            b.slanted(wool, xb + w - 2, xa + w - 2, y0, 2, y - y0, 0, 0, .1f, .25f, McArt.lit(0xD8CCB4, light));
            // The blood soaking through near the wound: less with each turn over it, more through a loose one
            float near = Math.max(0, 1 - Math.abs(x + w / 2 - WOUND - 6) / 46) * Math.max(0, 1 - Math.abs((y0 + y) / 2 - (Y0 + Y1) / 2) / 26);
            int a = (int) (230 * near * Mth.clamp(1.15f - q * .75f - .07f * i + blood * .3f, 0, 1));
            if (a > 8) {
                b.slanted(wool, xb + 3, xa + 3, y0, w - 6, y - y0, 0, 0, 1, .25f, a << 24 | 0xA81C24);
            }
        }
    }

    @Override
    protected void drawGame(GuiGraphics g, float x, float y) {
        my = y;
        float shown = torn > .4f ? Mth.sin(time * 60) * 2 : 0;
        McArt.board(g, "block/white_wool", "block/birch_planks", 34, 84, 370, 200);
        boolean going = turn < turns;
        float rx = going ? turnX(turn) + 15 + 9 * (BOTTOM - roll) / (BOTTOM - TOP) : turnX(turns - 1) + 20;
        if (going && !front) {
            roll(g, rx, roll, .55f);
        }
        // The arm: its sleeve, its skin
        McArt.Batch b = new McArt.Batch(g);
        for (float px = X0; px < X1; px += 18) {
            for (float py = Y0; py < Y1; py += 18) {
                boolean sleeve = px < X0 + 54;
                float light = 1 - .26f * Math.abs(py + 9 - (Y0 + Y1) / 2) / ((Y1 - Y0) / 2);
                b.add(tex(sleeve ? "block/cyan_wool" : "block/white_concrete_powder"), px, py + shown, Math.min(18, X1 - px), Math.min(18, Y1 - py),
                        McArt.lit(sleeve ? 0xE8F4F4 : SKIN, light));
            }
        }
        // The wound and its blood, spread as far as it bleeds
        float spread = 14 + 26 * blood;
        for (int i = -10; i <= 10; i++) {
            for (int j = -7; j <= 7; j++) {
                float d = Mth.sqrt(i * i * 16 + j * j * 25) + 5 * Mth.sin(i * 2.3f + j * 1.7f);
                if (d < spread) {
                    b.add(tex("block/nether_wart_block"), WOUND + 6 + i * 4, (Y0 + Y1) / 2 + j * 4 + shown, 4, 4,
                            McArt.lit(0xFF5858, d < 12 ? .34f + .06f * Mth.sin(time * 5) : .62f));
                }
            }
        }
        // The turns done, and the one being wound: up in front as far as the roll has come, then whole while it goes behind
        for (int i = 0; i < turn; i++) {
            wrap(b, i, Y0 - 2, quality[i]);
        }
        if (going) {
            wrap(b, turn, front ? roll : Y0 - 2, spent <= 0 ? .8f : Mth.clamp(good / spent, 0, 1));
        }
        b.draw();
        // Drops from the arm while it bleeds
        for (int i = 0; i < 5; i++) {
            float t = (time * .8f + i * .21f) % 1;
            if (blood > .2f + i * .15f) {
                float px = WOUND - 14 + i * 9;
                Draw.rect(g, px, Y1 + t * 18, px + 2.5f, Y1 + 4 + t * 18, Draw.argb((int) (230 * (1 - t)), 0xFFA01820));
            }
        }
        if (going) {
            // Which way the roll goes now
            float ax = rx + 26, tip = front ? 118 : 162, step = front ? 5 : -5, on = Mth.positiveModulo(time * 3, 3);
            for (int i = 0; i < 3; i++) {
                int c = Draw.argb(i == (int) on ? 255 : 110, PERFECT);
                float ay = tip + step * 2 - step * i * 2;
                Draw.line(g, ax - 5, ay + step, ax, ay, 2, c);
                Draw.line(g, ax + 5, ay + step, ax, ay, 2, c);
            }
            if (front) {
                roll(g, rx, roll, 1);
            }
        }
        // How hard it pulls, its green band; the bleeding
        float gx0 = AX1 - 26, gx1 = AX1 - 17, gy0 = AY0 + 48, gy1 = AY1 - 62, h = gy1 - gy0;
        track(g, gx0, gy0, gx1, gy1);
        Draw.rect(g, gx0, gy1 - h * Math.min(1, target + band), gx1, gy1 - h * Math.max(0, target - band), Draw.argb(190, GOOD));
        float at = gy1 - h * Mth.clamp(pull, 0, 1);
        Draw.rect(g, gx0 - 3, at - 1.5f, gx1 + 3, at + 1.5f, 0xFFFFFFFF);
        centered(g, tr("simple.bandage.pull"), (gx0 + gx1) / 2 - 3, gy0 - 11, TEXT, .7f);
        track(g, AX0 + 8, gy0, AX0 + 15, gy1);
        float bl = Mth.clamp(blood, 0, 1);
        fill(g, AX0 + 8, gy1 - h * bl, AX0 + 15, gy1, bl > .6f ? BAD : 0xFFC04848);
        centered(g, tr("simple.bandage.blood"), AX0 + 18, gy0 - 11, TEXT, .7f);
        plated(g, tr("simple.bandage.count", turn, turns), AX1 - 92, AY0 + 30, TEXT, .9f);
    }

    /** The roll of bandage in the hand (seen through the arm, dimmed, while it is behind). */
    private void roll(GuiGraphics g, float x, float y, float light) {
        g.setColor(light, light, light, 1);
        Draw.itemRotated(g, tool.isEmpty() ? new ItemStack(ModItems.BANDAGE.get()) : tool, x, y, 1.9f, (front ? 1 : -1) * y * 4);
        g.setColor(1, 1, 1, 1);
    }
}
