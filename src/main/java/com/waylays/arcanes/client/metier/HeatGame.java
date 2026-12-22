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
 * Cooking, "chauffe" (the oven, seen from the front, the dish on its top): keep the fire at the heat the dish asks for.
 * Hold the button (or Space) to work the bellows and stoke the fire; let go and it dies down, slowly, for a fire takes
 * time to answer. The heat it asks for moves now and then ("more fire!", "less!"), and draughts and flare-ups knock the
 * fire about. Time spent at the right heat cooks the dish; too hot for too long and it burns, and is lost. Harder: a
 * narrower right heat, quicker changes, a fire that answers more sharply.
 */
public class HeatGame extends MinigameScreen {
    private static final float CX = (AX0 + AX1) / 2f - 20;
    /** The thermometer: its tube from top to bottom, on the right. */
    private static final float TX = AX1 - 44, TY0 = AY0 + 16, TY1 = AY1 - 16;

    private final float duration, band, rate;
    private float heat = .2f, fire, target = .45f, aim = .45f, nextChange = 3.5f, nextGust = 5, cooked, burn, sparkAt;
    private boolean stoking;

    public HeatGame(@Nullable MetierNet.Start start, double difficulty, long seed, ItemStack subject, ItemStack tool, List<ItemStack> inputs,
                    Component heading, Component sub, float perfectAt, float criticalBelow) {
        super(start, difficulty, seed, subject, tool, inputs, heading, sub, perfectAt, criticalBelow, 0xFFE07830);
        this.duration = (float) (12 + difficulty * 2);
        this.band = (float) Mth.clamp(.11 / Math.sqrt(difficulty), .05, .14);
        this.rate = (float) (.8 + .25 * difficulty);
    }

    @Override
    protected List<Control> controls() {
        return List.of(control("click_hold", "simple.heat.ctl"));
    }

    @Override
    protected float liveScore() {
        return Mth.clamp(cooked / duration, 0, 1);
    }

    @Override
    protected void onMouseDown(double mx, double my, int button) {
        if (button == 0) {
            stoking = true;
        }
    }

    @Override
    protected void onMouseUp(double mx, double my, int button) {
        if (button == 0) {
            stoking = false;
        }
    }

    @Override
    protected void onKeyDown(int key) {
        if (key == GLFW.GLFW_KEY_SPACE) {
            stoking = true;
        }
    }

    @Override
    protected void onKeyUp(int key) {
        if (key == GLFW.GLFW_KEY_SPACE) {
            stoking = false;
        }
    }

    /** Whether the fire is at the heat the dish asks for. */
    private boolean right() {
        return Math.abs(heat - target) <= band;
    }

    @Override
    protected void update(float dt) {
        // The heat asked for moves now and then, and the cook is told
        if (time >= nextChange) {
            float next = .28f + random.nextFloat() * .5f;
            if (Math.abs(next - aim) < .12f) {
                next = Mth.clamp(aim + (next > aim ? .15f : -.15f), .25f, .8f);
            }
            flash(tr(next > aim ? "simple.heat.up" : "simple.heat.down"), PERFECT);
            aim = next;
            nextChange = time + (float) ((3 + random.nextFloat() * 2.5) / Math.sqrt(difficulty));
        }
        target += (aim - target) * Math.min(1, dt * 1.5f);
        // The fire answers the bellows slowly, and the heat follows the fire
        fire = Mth.clamp(fire + (stoking ? 1.5f : -1.1f) * dt, 0, 1);
        heat += (fire * .55f - .24f * heat - .015f) * rate * dt;
        // Draughts and flare-ups
        if (time >= nextGust) {
            boolean up = random.nextBoolean();
            heat += up ? .1f : -.12f;
            flash(tr(up ? "simple.heat.flare" : "simple.heat.draught"), BAD);
            nextGust = time + 4 + random.nextFloat() * 4;
        }
        heat = Mth.clamp(heat, 0, 1);
        if (right()) {
            cooked += dt;
        }
        // Too hot for too long, it burns
        burn = Mth.clamp(burn + (heat > target + band + .06f ? .3f * (float) difficulty : -.15f) * dt, 0, 1);
        if (stoking && time - sparkAt > .35f) {
            sparkAt = time;
            sound(SoundEvents.FIRECHARGE_USE, .6f + random.nextFloat() * .3f, .12f);
        }
        if ((int) (time * 2) != (int) ((time - dt) * 2)) {
            sound(heat > target + band ? SoundEvents.LAVA_POP : SoundEvents.CAMPFIRE_CRACKLE, .9f + random.nextFloat() * .3f, .25f);
        }
        if (burn >= 1) {
            finish(liveScore(), true, tr("simple.heat.burnt"));
        } else if (time >= duration) {
            finish(liveScore(), false, null);
        }
    }

    @Override
    protected Component how() {
        return tr("simple.heat.how");
    }

    @Override
    protected int game() {
        return 9;
    }

    /** The heat's height on the thermometer. */
    private static float y(float h) {
        return TY1 - (TY1 - TY0) * h;
    }

    @Override
    protected void drawGame(GuiGraphics g, float mx, float my) {
        // The oven: a stone box, a brick arch over its fire, the dish on its top
        float ox0 = CX - 78, ox1 = CX + 78, oy0 = AY0 + 64, oy1 = AY1 - 8;
        box(g, ox0, oy0, ox1, oy1, 0xFF5A5650, 0xFF2A2824);
        for (int row = 0; row < 6; row++) {
            float y = oy0 + 4 + row * 18;
            Draw.rect(g, ox0 + 2, y, ox1 - 2, y + 1, 0xFF3E3A36);
            for (int col = 0; col < 5; col++) {
                float x = ox0 + 14 + col * 32 + (row % 2) * 16;
                if (x < ox1 - 4) {
                    Draw.rect(g, x, y, x + 1, y + 18, 0xFF3E3A36);
                }
            }
        }
        float fx0 = CX - 48, fx1 = CX + 48, fy0 = oy0 + 34, fy1 = oy1 - 14;
        Draw.rect(g, fx0, fy0, fx1, fy1, 0xFF120806);
        // The fire: embers, then tongues of flame as high as it burns, a white heart when it roars
        float roar = .25f + .55f * fire + .35f * heat;
        Draw.glow(g, CX, fy1 - 8, 50 * roar, Draw.argb((int) (150 * roar), 0xFFFF6A20));
        for (int i = 0; i < 9; i++) {
            float x = fx0 + 8 + i * (fx1 - fx0 - 16) / 8;
            float flick = .75f + .25f * Mth.sin(time * (9 + i) + i * 1.7f);
            float h = (fy1 - fy0 - 6) * roar * flick * (.55f + .45f * Mth.sin(i * 1.3f + 1) * Mth.sin(i * 1.3f + 1));
            for (int s = 0; s < 6; s++) {
                float t = s / 5f;
                int c = Draw.lerp(Draw.lerp(0xFFB02010, 0xFFFF8A20, t), 0xFFFFE070, t * t);
                Draw.disc(g, x + Mth.sin(time * 6 + i + s) * 2 * t, fy1 - 4 - h * t, (7 - s) * (.6f + .5f * roar), Draw.argb((int) (230 * (1 - t * .5f)), c));
            }
        }
        if (heat > .7f) {
            Draw.glow(g, CX, fy1 - 14, 20, Draw.argb((int) (200 * (heat - .7f) / .3f), 0xFFFFFFE0));
        }
        for (int i = 0; i < 5; i++) {
            Draw.disc(g, fx0 + 10 + i * 19, fy1 - 2, 6, Draw.argb(255, Draw.lerp(0xFF3A1008, 0xFFFF5A10, .3f + .7f * fire * (.5f + .5f * Mth.sin(time * 3 + i)))));
        }
        // Sparks thrown up as the bellows blow
        if (stoking) {
            for (int i = 0; i < 6; i++) {
                float t = (time * 1.8f + i / 6f) % 1;
                Draw.disc(g, CX - 40 + i * 16 + Mth.sin(time * 5 + i) * 6, fy1 - 10 - t * (fy1 - fy0), 1.5f, Draw.argb((int) (255 * (1 - t)), 0xFFFFD060));
            }
        }
        // The pot on top: iron, the dish in it, steam as it heats, smoke as it catches
        float px0 = CX - 40, px1 = CX + 40, py0 = oy0 - 30, py1 = oy0;
        box(g, px0, py0, px1, py1, 0xFF26262A, 0xFF0E0E10);
        Draw.rect(g, px1, py0 + 6, px1 + 22, py0 + 10, 0xFF26262A);
        float done = liveScore();
        int dish = Draw.lerp(Draw.lerp(0xFF6A8A4A, 0xFFC0803A, done), 0xFF2A140A, burn * .8f);
        Draw.rect(g, px0 + 4, py0 + 4, px1 - 4, py0 + 12, dish);
        Draw.itemAt(g, subject, CX, py0 + 2, 16);
        for (int i = 0; i < 6; i++) {
            float t = (time * (.4f + .5f * heat) + i / 6f) % 1;
            int c = burn > .45f ? 0xFF2A2A2A : 0xFFF0F0F0;
            float a = burn > .45f ? 160 : 120 * Mth.clamp(heat * 1.6f - .2f, 0, 1);
            Draw.disc(g, px0 + 10 + i * 12 + Mth.sin(time * 2 + i) * 5, py0 - 6 - t * 34, 4 + t * 7, Draw.argb((int) (a * (1 - t)), c));
        }
        // The bellows by the fire, pumping while held
        float squeeze = stoking ? .6f + .4f * Mth.sin(time * 14) : 1;
        float bx = fx0 - 30, by = fy1 - 18;
        Draw.rect(g, bx - 14, by - 9 * squeeze, bx + 10, by + 9 * squeeze, 0xFF7A4A28);
        Draw.rect(g, bx + 10, by - 2, bx + 22, by + 2, 0xFF9A9AA0);
        Draw.rect(g, bx - 22, by - 2, bx - 14, by + 2, 0xFF5A3A1E);

        // The thermometer: the heat asked for (a green band), the fire's heat (a red column), the burn on its left
        track(g, TX - 6, TY0, TX + 6, TY1);
        Draw.rect(g, TX - 9, y(target + band), TX + 9, y(target - band), Draw.argb(right() ? 200 : 120, GOOD));
        Draw.rect(g, TX - 11, y(target) - .5f, TX + 11, y(target) + .5f, 0xFFFFFFFF);
        int column = Draw.lerp(0xFF4A8AE0, 0xFFFF3A2A, heat);
        Draw.rect(g, TX - 3, y(heat), TX + 3, TY1, column);
        Draw.disc(g, TX, TY1 + 4, 7, column);
        Draw.rect(g, TX - 13, y(heat) - 1, TX + 13, y(heat) + 1, 0xFFFFF4E0);
        centered(g, tr("simple.heat.temp"), TX, TY0 - 10, TEXT, .7f);
        float cx0 = AX0 + 22, cx1 = AX0 + 30;
        track(g, cx0, AY0 + 40, cx1, AY1 - 40);
        fill(g, cx0, AY1 - 40 - (AY1 - AY0 - 80) * burn, cx1, AY1 - 40, burn > .6f ? BAD : 0xFFE0A040);
        centered(g, tr("simple.stir.burn"), (cx0 + cx1) / 2, AY1 - 34, TEXT, .7f);
        float dx0 = TX - 30, dx1 = TX - 22;
        track(g, dx0, AY0 + 40, dx1, AY1 - 40);
        fill(g, dx0, AY1 - 40 - (AY1 - AY0 - 80) * done, dx1, AY1 - 40, GOOD);
        centered(g, tr("simple.stir.mix"), (dx0 + dx1) / 2, AY1 - 34, TEXT, .7f);
    }
}
