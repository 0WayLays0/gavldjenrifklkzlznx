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
 * Sharpening at the grindstone, "garde la pression": hold the left button (or Space) to press the blade, let go to
 * ease off, and keep the pressure in the green band, which wanders. In it, the edge comes back; too hard, the blade
 * heats, and if it turns blue its temper is lost (a failure). The edge whole, it is done. Harder: a narrower, quicker band.
 */
public class GrindGame extends MinigameScreen {
    private static final float GX0 = 120, GX1 = 160, GY0 = 84, GY1 = 196;
    private static final float LIMIT = 22;

    private final float half, speed, phase;
    private float pressure, heat, progress, inBand, played, maxHeat;
    private boolean pressing;

    public GrindGame(@Nullable MetierNet.Start start, double difficulty, long seed, ItemStack subject, ItemStack tool, List<ItemStack> inputs,
                     Component heading, Component sub, float perfectAt, float criticalBelow) {
        super(start, difficulty, seed, subject, tool, inputs, heading, sub, perfectAt, criticalBelow, 0xFF7A8A9A);
        this.half = (float) (.12 / Math.sqrt(Math.max(.3, difficulty)));
        this.speed = (float) (.9 + .35 * difficulty);
        this.phase = random.nextFloat() * Mth.TWO_PI;
    }

    @Override
    protected List<Control> controls() {
        return List.of(control("click_hold", "grind.ctl_press"));
    }

    /** Where the band is now (its middle, 0 to 1). */
    private float band() {
        return .5f + .22f * Mth.sin(time * speed + phase) + .08f * Mth.sin(time * speed * 2.7f + phase * 1.7f);
    }

    @Override
    protected float liveScore() {
        float steady = played <= 0 ? 0 : inBand / played;
        return Mth.clamp(steady * (.4f + .6f * Math.min(1, progress)) - maxHeat * .15f, 0, 1);
    }

    @Override
    protected void update(float dt) {
        pressure = Mth.clamp(pressure + (pressing ? 1.25f : -1.05f) * dt, 0, 1);
        played += dt;
        float c = band();
        boolean in = pressure >= c - half && pressure <= c + half;
        if (in) {
            inBand += dt;
            progress += dt / 7f;
        } else if (pressure > .05f && pressure < c - half) {
            progress += dt / 7f * .2f;
        }
        if (pressure > c + half) {
            heat += (pressure - c - half) * 2.6f * dt;
        } else {
            heat = Math.max(0, heat - .22f * dt);
        }
        maxHeat = Math.max(maxHeat, heat);
        if (in && random.nextFloat() < dt * 2) {
            sound(SoundEvents.GRINDSTONE_USE, .9f + random.nextFloat() * .3f, .25f);
        }
        if (heat >= 1) {
            finish(liveScore() * .5f, true, tr("grind.blued"));
        } else if (progress >= 1) {
            flash(tr("grind.sharp"), PERFECT);
            finish(liveScore(), false, null);
        } else if (played >= LIMIT) {
            finish(liveScore() * .8f, false, tr("grind.too_long"));
        }
    }

    @Override
    protected void onMouseDown(double mx, double my, int button) {
        if (button == 0) {
            pressing = true;
        }
    }

    @Override
    protected void onMouseUp(double mx, double my, int button) {
        if (button == 0) {
            pressing = false;
        }
    }

    @Override
    protected void onKeyDown(int key) {
        if (key == GLFW.GLFW_KEY_SPACE) {
            pressing = true;
        }
    }

    @Override
    protected void onKeyUp(int key) {
        if (key == GLFW.GLFW_KEY_SPACE) {
            pressing = false;
        }
    }

    @Override
    protected Component how() {
        return tr("simple.grind.how");
    }

    @Override
    protected float howY() {
        return AY0 + 10;
    }

    /** With the whetstone held in the hand, not at a grindstone. */
    private boolean stone() {
        return !tool.isEmpty();
    }

    @Override
    protected int game() {
        return stone() ? 6 : 5;
    }

    @Override
    protected void drawGame(GuiGraphics g, float mx, float my) {
        plate(g, GX0 - 26, GY0 - 20, 394, GY1 + 6);
        // The pressure: the band to keep, the needle
        text(g, tr("grind.pressure"), GX0 - 6, GY0 - 14, TEXT, .85f);
        track(g, GX0, GY0, GX1, GY1);
        float c = band();
        Draw.rect(g, GX0, Mth.lerp(c + half, GY1, GY0), GX1, Mth.lerp(c - half, GY1, GY0), Draw.argb(170, ZONE));
        float yp = Mth.lerp(pressure, GY1, GY0);
        boolean in = pressure >= c - half && pressure <= c + half;
        fill(g, GX0 + 4, yp, GX1 - 4, GY1 - 1, in ? 0xFF8A9AAA : 0xFF5A5A62);
        Draw.rect(g, GX0 - 8, yp - 1.5f, GX1 + 8, yp + 1.5f, in ? GOOD : 0xFFFFFFFF);
        // The edge coming back, and the heat of the blade
        float px0 = 210, px1 = 380;
        text(g, tr("grind.edge"), px0, 82, TEXT, .85f);
        bar(g, px0, 94, px1, 102, progress, 0xFFDCE8F4);
        text(g, tr("grind.heat"), px0, 124, TEXT, .85f);
        bar(g, px0, 136, px1, 144, heat, heat > .6f ? BAD : 0xFFFFA040);
        // The blade laid on the grindstone's wheel, its point on the stone and its hilt up, sparks flying off the stone
        // while it is pressed
        if (stone()) {
            // The blade laid on a log, and the whetstone going up and down it, as far as it is pressed
            float bx = AX0 + 46, by = AY0 + 108;
            McArt.tiles(g, "block/stripped_spruce_log", bx - 38, by + 4, bx + 38, by + 28, 19, .9f);
            Draw.itemRotated(g, subject, bx, by - 6, 2.6f, 45);
            float stroke = pressing ? Mth.sin(time * 9) * 16 : -14;
            Draw.itemAt(g, tool, bx + stroke, by - 9 - (pressing ? 0 : 7), 18);
            if (pressing) {
                for (int i = 0; i < 5; i++) {
                    float a = (time * 6 + i * 1.7f) % 1;
                    float dx = bx + stroke + (i - 2) * 5 * a, dy = by - 4 - a * (10 + i * 2) + a * a * 18;
                    Draw.rect(g, dx, dy, dx + 1.5f, dy + 1.5f, in ? 0xFFFFE070 : 0xFFFF8040);
                }
            }
            return;
        }
        float sx = AX0 + 2.5f * 18, sy = AY0 + 8 * 18 - 26;
        Draw.itemRotated(g, subject, sx + 6, sy - 2, 1f, 180);
        if (pressing) {
            for (int i = 0; i < 6; i++) {
                float a = (time * 7 + i * 1.7f) % 1;
                float dx = a * (14 + i * 3), dy = -a * (8 + i * 2) + a * a * 18;
                Draw.rect(g, sx + dx, sy + dy, sx + dx + 1.5f, sy + dy + 1.5f, in ? 0xFFFFE070 : 0xFFFF8040);
            }
        }
    }
}
