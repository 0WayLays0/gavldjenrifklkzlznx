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
 * Cooking, "chauffe" (the hearth, seen from the front, the pot hung over its fire): keep the fire at the heat the dish asks for.
 * Hold the button (or Space) to work the bellows and stoke the fire; let go and it dies down, slowly, for a fire takes
 * time to answer. The heat it asks for moves now and then ("more fire!", "less!"), and draughts and flare-ups knock the
 * fire about. Time spent at the right heat cooks the dish; too hot for too long and it burns, and is lost. Harder: a
 * narrower right heat, quicker changes, a fire that answers more sharply.
 */
public class HeatGame extends MinigameScreen {
    private static final float CX = (AX0 + AX1) / 2f - 20;
    /** The thermometer: its tube from top to bottom, between the oven and the dish's gauge (clear of the words above it). */
    private static final float TX = AX1 - 62, TY0 = AY0 + 38, TY1 = AY1 - 44;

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
        // The oven: a hearth of bricks under a mantel of smooth stone, its chimney going up behind the words
        float ox0 = CX - 78, ox1 = CX + 78, oy0 = AY0 + 40, oy1 = AY1 - 2;
        McArt.tiles(g, "block/bricks", CX - 34, AY0, CX + 34, oy0, 17, .8f);
        McArt.tiles(g, "block/bricks", ox0, oy0, ox1, oy1, 18, .95f);
        McArt.tiles(g, "block/smooth_stone_slab_side", ox0 - 6, oy0 - 8, ox1 + 6, oy0, 8, 1f);
        // Its mouth (kept clear of the words along the bottom): blackstone lit by the fire, a lintel of blackstone bricks
        float fx0 = CX - 50, fx1 = CX + 50, fy0 = oy0 + 16, fy1 = AY1 - 26;
        McArt.tiles(g, "block/blackstone", fx0, fy0, fx1, fy1, 18, .22f + .4f * roar);
        McArt.tiles(g, "block/polished_blackstone_bricks", fx0 - 6, fy0 - 9, fx1 + 6, fy0, 9, .9f);
        Draw.glow(g, CX, fy1 - 10, 50 * roar, Draw.argb((int) (110 * roar), 0xFFFF7A20));
        // The cauldron hung over the fire on its chain, its dish showing at the rim (water tinted as the dish)
        float done = liveScore();
        int dish = Draw.lerp(Draw.lerp(0xFF7AA04A, 0xFFC0803A, done), 0xFF2A140A, burn * .8f) & 0xFFFFFF;
        float px0 = CX - 20, px1 = CX + 20, py0 = fy0 + 26, py1 = py0 + 34;
        McArt.block(g, "block/chain", CX - 4, fy0, 8, py0 - fy0 + 2, 1f);
        McArt.block(g, "block/water_still", px0 + 3, py0 - 1, px1 - px0 - 6, 4, dish, 1f, 1);
        McArt.block(g, "block/cauldron_side", px0, py0, px1 - px0, py1 - py0, .55f + .45f * Math.min(1, roar));
        // The fire's light on the pot's belly
        Draw.vgrad(g, px0 + 2, py1 - 12, px1 - 2, py1, 0x00FF7A20, Draw.argb((int) (120 * Math.min(1, roar)), 0xFFFF7A20));
        Draw.itemAt(g, subject, CX, py0 - 6, 12);
        // The embers (magma, brighter as the fire takes), and the flames under the pot: the game's own fire, as high as
        // the fire burns
        McArt.tiles(g, "block/magma", fx0, fy1 - 9, fx1, fy1, 9, .45f + .55f * fire);
        for (int i = 0; i < 6; i++) {
            float flick = .8f + .2f * Mth.sin(time * (7 + i) + i * 1.7f);
            float h = 16 * (.5f + 1.3f * roar) * flick * (i == 2 || i == 3 ? 1.15f : 1);
            McArt.block(g, i % 2 == 0 ? "block/fire_0" : "block/fire_1", fx0 + 2 + i * 16, fy1 - 5 - h, 16, h, 1f);
        }
        if (heat > .65f) {
            // Roaring: the campfire's tall flame licking round the pot
            float k = (heat - .65f) / .35f;
            McArt.block(g, "block/campfire_fire", CX - 16, fy1 - 6 - 44 * k, 32, 44 * k, .9f + .1f * k);
        }
        // Sparks thrown up by the bellows (the game's flame and lava particles)
        if (stoking) {
            for (int i = 0; i < 6; i++) {
                float t = (time * 1.8f + i / 6f) % 1;
                McArt.particle(g, i % 2 == 0 ? "flame" : "lava", CX - 40 + i * 16 + Mth.sin(time * 5 + i) * 6, fy1 - 10 - t * (fy1 - fy0), 6 * (1 - t * .5f),
                        0xFFFFFF, 1 - t);
            }
        }
        // Steam out of the pot, up the chimney; smoke when it catches
        for (int i = 0; i < 6; i++) {
            float t = (time * (.35f + .5f * heat) + i / 6f) % 1;
            boolean smoke = burn > .45f;
            float a = smoke ? .85f : .75f * Mth.clamp(heat * 1.6f - .2f, 0, 1);
            McArt.particle(g, McArt.smoke(t), px0 + 6 + i * 5 + Mth.sin(time * 2 + i) * 4, py0 - 8 - t * 40, 8 + t * 8, smoke ? 0x302828 : 0xF4F4F4, a * (1 - t));
        }
        // The bellows beside the hearth: two boards of oak, leather between them (squeezed as they blow), an iron nozzle
        // into the fire
        float squeeze = stoking ? .55f + .45f * Mth.sin(time * 14) : 1;
        float bx = ox0 - 12, by = fy1 - 16;
        McArt.block(g, "block/iron_block", bx + 10, by - 2, fx0 + 6 - (bx + 10), 4, 1f);
        McArt.block(g, "block/oak_planks", bx - 14, by - 10 * squeeze - 3, 26, 4, 1f);
        McArt.block(g, "block/oak_planks", bx - 14, by + 10 * squeeze - 1, 26, 4, 1f);
        McArt.block(g, "block/brown_wool", bx - 12, by - 10 * squeeze + 1, 22, 20 * squeeze - 2, .9f);
        McArt.block(g, "block/stripped_oak_log", bx - 26, by - 2, 12, 4, 1f);

        // The thermometer, on its own between the oven and the dish's gauge: a tube in an iron frame, lava in it as high
        // as the heat over a bulb of lava, the heat asked for marked in green glass, iron marks every tenth
        McArt.block(g, "block/iron_block", TX - 7, TY0 - 3, 14, TY1 - TY0 + 6, .75f);
        McArt.block(g, "block/black_concrete", TX - 4, TY0, 8, TY1 - TY0, .5f);
        McArt.block(g, "block/lime_stained_glass", TX - 4, y(target + band), 8, y(target - band) - y(target + band), right() ? 1f : .7f);
        McArt.block(g, "block/lava_still", TX - 2.5f, y(heat), 5, TY1 - y(heat), .6f + .4f * heat);
        for (int i = 1; i < 10; i++) {
            McArt.block(g, "block/iron_block", TX + 4, y(i / 10f) - .5f, i % 5 == 0 ? 5 : 3, 1, 1f);
        }
        McArt.block(g, "block/iron_block", TX - 9, TY1 - 1, 18, 16, .75f);
        McArt.block(g, "block/lava_still", TX - 7, TY1 + 1, 14, 12, .7f + .3f * heat);
        // The heat asked for (an emerald mark) and the heat now (a gold pointer), outside the tube
        McArt.block(g, "block/emerald_block", TX - 12, y(target) - 1, 5, 2, 1f);
        McArt.block(g, "block/gold_block", TX - 13, y(heat) - 1.5f, 7, 3, 1f);
        centered(g, tr("simple.heat.temp"), TX, TY0 - 12, TEXT, .7f);
        float cx0 = AX0 + 22, cx1 = AX0 + 30;
        track(g, cx0, AY0 + 40, cx1, AY1 - 40);
        fill(g, cx0, AY1 - 40 - (AY1 - AY0 - 80) * burn, cx1, AY1 - 40, burn > .6f ? BAD : 0xFFE0A040);
        centered(g, tr("simple.stir.burn"), (cx0 + cx1) / 2, AY1 - 34, TEXT, .7f);
        float dx0 = AX1 - 30, dx1 = AX1 - 22;
        track(g, dx0, AY0 + 40, dx1, AY1 - 40);
        fill(g, dx0, AY1 - 40 - (AY1 - AY0 - 80) * done, dx1, AY1 - 40, GOOD);
        centered(g, tr("simple.stir.mix"), (dx0 + dx1) / 2, AY1 - 34, TEXT, .7f);
    }
}
