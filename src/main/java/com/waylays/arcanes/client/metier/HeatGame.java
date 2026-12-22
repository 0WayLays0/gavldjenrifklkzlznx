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
        float roar = .25f + .55f * fire + .35f * heat;
        // The oven: bricks, a slab of smooth stone on its top, a firebox of blackstone lit by its fire
        float ox0 = CX - 72, ox1 = CX + 72, oy0 = AY0 + 80, oy1 = AY1 - 6;
        McArt.tiles(g, "block/bricks", ox0, oy0, ox1, oy1, 18, .95f);
        McArt.tiles(g, "block/smooth_stone_slab_side", ox0 - 6, oy0 - 8, ox1 + 6, oy0, 8, 1f);
        float fx0 = CX - 45, fx1 = CX + 45, fy0 = oy0 + 26, fy1 = oy1 - 10;
        McArt.tiles(g, "block/blackstone", fx0, fy0, fx1, fy1, 18, .22f + .4f * roar);
        McArt.tiles(g, "block/polished_blackstone_bricks", fx0 - 6, fy0 - 9, fx1 + 6, fy0, 9, .9f);
        // Its glow on the bricks round the mouth
        Draw.glow(g, CX, fy1 - 10, 46 * roar, Draw.argb((int) (110 * roar), 0xFFFF7A20));
        // The embers (magma, brighter as the fire takes), and the flames: the game's own fire, as high as the fire burns
        McArt.tiles(g, "block/magma", fx0, fy1 - 9, fx1, fy1, 9, .45f + .55f * fire);
        for (int i = 0; i < 5; i++) {
            float flick = .8f + .2f * Mth.sin(time * (7 + i) + i * 1.7f);
            float h = 18 * (.5f + 1.3f * roar) * flick * (i == 2 ? 1.15f : 1);
            McArt.block(g, i % 2 == 0 ? "block/fire_0" : "block/fire_1", fx0 + i * 18, fy1 - 6 - h, 18, h, 1f);
        }
        if (heat > .65f) {
            // Roaring: the campfire's tall flame in the middle
            float k = (heat - .65f) / .35f;
            McArt.block(g, "block/campfire_fire", CX - 14, fy1 - 6 - 40 * k, 28, 40 * k, .9f + .1f * k);
        }
        // Sparks thrown up by the bellows (the game's flame and lava particles)
        if (stoking) {
            for (int i = 0; i < 6; i++) {
                float t = (time * 1.8f + i / 6f) % 1;
                McArt.particle(g, i % 2 == 0 ? "flame" : "lava", CX - 40 + i * 16 + Mth.sin(time * 5 + i) * 6, fy1 - 10 - t * (fy1 - fy0 + 10), 6 * (1 - t * .5f),
                        0xFFFFFF, 1 - t);
            }
        }
        // The cauldron on the oven, its dish showing at the rim (water tinted as the dish), steam rising, smoke when it catches
        float done = liveScore();
        int dish = Draw.lerp(Draw.lerp(0xFF7AA04A, 0xFFC0803A, done), 0xFF2A140A, burn * .8f) & 0xFFFFFF;
        float px0 = CX - 18, px1 = CX + 18, py1 = oy0 - 8, py0 = py1 - 36;
        McArt.block(g, "block/water_still", px0 + 3, py0 + 2, px1 - px0 - 6, 7, dish, 1f, 1);
        McArt.block(g, "block/cauldron_side", px0, py0, px1 - px0, py1 - py0, 1f);
        Draw.itemAt(g, subject, CX, py0 - 6, 14);
        for (int i = 0; i < 6; i++) {
            float t = (time * (.35f + .5f * heat) + i / 6f) % 1;
            boolean smoke = burn > .45f;
            float a = smoke ? .85f : .75f * Mth.clamp(heat * 1.6f - .2f, 0, 1);
            McArt.particle(g, McArt.smoke(t), px0 + 6 + i * 5 + Mth.sin(time * 2 + i) * 5, py0 - 12 - t * 18, 9 + t * 8, smoke ? 0x302828 : 0xF4F4F4, a * (1 - t));
        }
        // The bellows by the fire: two boards of oak, leather between them (squeezed as they blow), an iron nozzle
        float squeeze = stoking ? .55f + .45f * Mth.sin(time * 14) : 1;
        float bx = fx0 - 34, by = fy1 - 16;
        McArt.block(g, "block/oak_planks", bx - 14, by - 10 * squeeze - 3, 26, 4, 1f);
        McArt.block(g, "block/oak_planks", bx - 14, by + 10 * squeeze - 1, 26, 4, 1f);
        McArt.block(g, "block/brown_wool", bx - 12, by - 10 * squeeze + 1, 22, 20 * squeeze - 2, .9f);
        McArt.block(g, "block/iron_block", bx + 10, by - 2, 12, 4, 1f);
        McArt.block(g, "block/stripped_oak_log", bx - 26, by - 2, 12, 4, 1f);

        // The thermometer: a glass tube, lava in it as high as the heat, the heat asked for in green glass
        McArt.tiles(g, "block/black_concrete", TX - 7, TY0 - 1, TX + 7, TY1 + 1, 14, .6f);
        McArt.block(g, "block/lava_still", TX - 4, y(heat), 8, TY1 - y(heat), Draw.lerp(0xFF6A8AFF, 0xFFFFFFFF, Mth.clamp(heat * 1.5f, 0, 1)) & 0xFFFFFF, 1f, 1);
        McArt.block(g, "block/lava_still", TX - 8, TY1 - 2, 16, 12, 1f);
        McArt.block(g, "block/lime_stained_glass", TX - 10, y(target + band), 20, y(target - band) - y(target + band), right() ? 1f : .75f);
        McArt.block(g, "block/emerald_block", TX - 12, y(target) - 1, 24, 2, 1f);
        McArt.block(g, "block/gold_block", TX - 13, y(heat) - 1, 26, 2, 1f);
        McArt.tiles(g, "block/glass", TX - 7, TY0 - 1, TX + 7, TY1 + 1, 14, 1f);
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
