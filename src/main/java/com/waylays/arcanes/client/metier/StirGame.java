package com.waylays.arcanes.client.metier;

import com.waylays.arcanes.metier.MetierNet;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Cooking, "mijote" (the pot, seen from above): the ladle's mark goes round the pot, now one way, now the other, quicker
 * at times; keep the mouse on it to stir. While one stirs, the dish comes together; left alone, it catches at the
 * bottom and the burn rises; burnt through, it is lost. Harder: a quicker mark, turning more often, a tighter hold.
 */
public class StirGame extends MinigameScreen {
    private static final float CX = (AX0 + AX1) / 2f, CY = AY0 + 92, R = 56;

    private final float duration, reach, burnRate;
    private float angle, speed, dir = 1, nextTurn = 2.5f, follow, burn, mixed, lastMx = -1, lastMy = -1;
    private int turns;

    public StirGame(@Nullable MetierNet.Start start, double difficulty, long seed, ItemStack subject, ItemStack tool, List<ItemStack> inputs,
                    Component heading, Component sub, float perfectAt, float criticalBelow) {
        super(start, difficulty, seed, subject, tool, inputs, heading, sub, perfectAt, criticalBelow, 0xFFB07040);
        this.duration = (float) (11 + difficulty * 2);
        this.reach = (float) Mth.clamp(20 / difficulty, 11, 24);
        this.burnRate = (float) (.16 * difficulty);
        this.speed = (float) (1.6 * Math.sqrt(difficulty));
    }

    @Override
    protected List<Control> controls() {
        return List.of(control("mouse", "simple.stir.ctl"));
    }

    @Override
    protected float liveScore() {
        return Mth.clamp(mixed / duration, 0, 1);
    }

    private float markX() {
        return CX + Mth.cos(angle) * R * .62f;
    }

    private float markY() {
        return CY + Mth.sin(angle) * R * .62f;
    }

    @Override
    protected void update(float dt) {
        if (time >= nextTurn) {
            // The ladle turns the other way, or hurries
            if (random.nextFloat() < .6f) {
                dir = -dir;
                turns++;
                flash(tr("simple.stir.turn"), PERFECT);
            }
            speed = (float) ((1.3 + random.nextFloat() * .9) * Math.sqrt(difficulty));
            nextTurn = time + (float) ((2 + random.nextFloat() * 1.6) / Math.sqrt(difficulty));
        }
        angle += dir * speed * dt;
        // How close the stirring hand keeps to the ladle's mark
        float d = lastMx < 0 ? 999 : Mth.sqrt((lastMx - markX()) * (lastMx - markX()) + (lastMy - markY()) * (lastMy - markY()));
        float on = d <= reach ? 1 - d / reach * .5f : 0;
        follow += (on - follow) * Math.min(1, dt * 8);
        mixed += on * dt;
        burn = Mth.clamp(burn + (on > 0 ? -burnRate * 1.5f : burnRate) * dt, 0, 1);
        if ((int) (time * 4) != (int) ((time - dt) * 4) && on > 0) {
            sound(SoundEvents.BREWING_STAND_BREW, .8f + random.nextFloat() * .4f, .15f);
        }
        if (burn >= 1) {
            finish(liveScore(), true, tr("simple.stir.burnt"));
        } else if (time >= duration) {
            finish(liveScore(), false, null);
        }
    }

    @Override
    protected Component how() {
        return tr("simple.stir.how");
    }

    @Override
    protected int game() {
        return 9;
    }

    @Override
    protected void drawGame(GuiGraphics g, float mx, float my) {
        if (inArea(mx, my)) {
            lastMx = mx;
            lastMy = my;
        }
        float done = liveScore();
        // The cauldron seen from above: its iron inside, the dish in it (the game's water, tinted from its ingredients'
        // colour to a cooked brown, darker as it burns), its rim over it
        int raw = 0xFF5A8A3A, cooked = 0xFFB0703A, burnt = 0xFF2A1408;
        int soup = Draw.lerp(Draw.lerp(raw, cooked, Mth.clamp(time / duration, 0, 1)), burnt, burn * .8f);
        float half = R + 10, inner = half * 14 / 16f;
        McArt.block(g, "block/cauldron_inner", CX - half, CY - half, 2 * half, 2 * half, .8f);
        McArt.block(g, "block/water_still", CX - inner, CY - inner, 2 * inner, 2 * inner, soup & 0xFFFFFF, 1f, 1);
        McArt.block(g, "block/cauldron_top", CX - half, CY - half, 2 * half, 2 * half, 1f);
        // Bubbles rising and bursting (the game's bubble and its pop), more as it boils
        for (int i = 0; i < 10; i++) {
            float t = (time * (.6f + i * .07f) + i * .37f) % 1;
            float a = i * 2.39f + time * .3f, d = R * .8f * ((i * 37 % 10) / 10f);
            String bubble = t < .7f ? "bubble" : "bubble_pop_" + Mth.clamp((int) ((t - .7f) / .3f * 5), 0, 4);
            McArt.particle(g, bubble, CX + Mth.cos(a) * d, CY + Mth.sin(a) * d, 5 + 4 * t, Draw.lerp(soup, 0xFFFFFFFF, .6f) & 0xFFFFFF, .9f);
        }
        // Its ingredients carried round by the stirring
        for (int i = 0; i < inputs.size() && i < 4; i++) {
            float a = angle * .7f + i * Mth.TWO_PI / Math.min(4, inputs.size());
            Draw.itemRotated(g, inputs.get(i), CX + Mth.cos(a) * R * .45f, CY + Mth.sin(a) * R * .45f, .7f, a * 40);
        }
        // Steam (the game's smoke), dark smoke when it catches
        for (int i = 0; i < 5; i++) {
            float t = (time * .5f + i * .2f) % 1;
            McArt.particle(g, McArt.smoke(t), CX - 30 + i * 15 + Mth.sin(time * 2 + i) * 4, CY - half - 6 - t * 22, 10 + t * 8, burn > .5f ? 0x2A2A2A : 0xF0F0F0,
                    .8f * (1 - t));
        }
        // The ladle's mark, and the ladle held where the hand is: an oak handle from the middle, the bowl at the hand
        float k = .6f + .4f * follow;
        Draw.ring(g, markX(), markY(), reach, Draw.argb(200, Draw.lerp(0xFFFFD84A, 0xFF7CE07A, follow)), true);
        Draw.disc(g, markX(), markY(), 3, Draw.argb((int) (255 * k), 0xFFFFF4C0));
        float hx = lastMx < 0 ? markX() : lastMx, hy = lastMy < 0 ? markY() : lastMy;
        ItemStack ladle = tool.isEmpty() ? new ItemStack(Items.BOWL) : tool;
        McArt.bar(g, "block/stripped_oak_log", CX, CY, hx, hy, 4, 1f);
        Draw.itemAt(g, ladle, hx, hy, 14);
        // How far the dish has come, and how far it has caught
        float bx0 = AX1 - 30, bx1 = AX1 - 22;
        track(g, bx0, AY0 + 40, bx1, AY1 - 40);
        float top = AY1 - 40 - (AY1 - AY0 - 80) * done;
        fill(g, bx0, top, bx1, AY1 - 40, GOOD);
        float cx0 = AX0 + 22, cx1 = AX0 + 30;
        track(g, cx0, AY0 + 40, cx1, AY1 - 40);
        float btop = AY1 - 40 - (AY1 - AY0 - 80) * burn;
        fill(g, cx0, btop, cx1, AY1 - 40, burn > .6f ? BAD : 0xFFE0A040);
        centered(g, tr("simple.stir.mix"), (bx0 + bx1) / 2, AY1 - 34, TEXT, .7f);
        centered(g, tr("simple.stir.burn"), (cx0 + cx1) / 2, AY1 - 34, TEXT, .7f);
        // The dish being made, beside the pot (under it, it showed through the words along the bottom)
        Draw.itemAt(g, subject, CX + half + 26, CY - half + 18, 18);
    }
}
