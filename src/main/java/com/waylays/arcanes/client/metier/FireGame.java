package com.waylays.arcanes.client.metier;

import com.waylays.arcanes.metier.MetierDefs;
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
 * Making fire, wood against wood. First the stick is spun on its board: the mouse moved left and right (or the left and
 * right arrows, one after the other) at the pace the green band asks for; too slow and the wood cools, too fast and the
 * stick slips and wears. Hot enough, an ember is born: it is blown on (hold, let go in the green), three breaths, and it
 * catches; blown too hard it scatters, and some of the work is to be done again. The stick worn through, or too long
 * about it, and there is no flame. Harder: a narrower pace, wood slower to heat.
 */
public class FireGame extends MinigameScreen {
    private static final float CX = (AX0 + AX1) / 2f, GROUND = AY0 + 126;
    /** How fast the mouse goes, in window units a second, for a full gauge. */
    private static final float FULL = 1000;
    private static final int BREATHS = 3;

    private final float half, limit;
    private float mouse = Float.NaN, last = Float.NaN, moved, pace, spin, heat, wear, rubbed, right, breath, breathMark = .62f, glow;
    private int step, breaths;
    private float breathScore;
    private boolean blowing, ember;

    public FireGame(@Nullable MetierNet.Start start, double difficulty, long seed, ItemStack subject, ItemStack tool, List<ItemStack> inputs,
                    Component heading, Component sub, float perfectAt, float criticalBelow) {
        super(start, difficulty, seed, subject, tool, inputs, heading, sub, perfectAt, criticalBelow, 0xFFE08030);
        this.half = (float) Mth.clamp(.17 / Math.sqrt(difficulty), .07, .24);
        this.limit = (float) (34 + 4 * difficulty);
    }

    /** The middle of the pace asked for: a little faster as the wood heats. */
    private float asked() {
        return .42f + .2f * heat;
    }

    @Override
    protected List<Control> controls() {
        return ember ? List.of(control("click_hold", "fire.ctl_blow")) : List.of(control("mouse_sides", "fire.ctl_spin"));
    }

    @Override
    protected float liveScore() {
        float steady = rubbed <= 0 ? 0 : right / rubbed;
        return Mth.clamp((ember ? .55f : .55f * heat) * (.35f + .65f * steady) + .45f * breathScore / BREATHS - wear * .15f, 0, 1);
    }

    @Override
    protected Component how() {
        return tr(ember ? "fire.how_blow" : "fire.how_spin");
    }

    @Override
    protected int game() {
        return 10;
    }

    @Override
    protected Component nothingGiven(MetierDefs.Outcome outcome) {
        return tr(outcome == MetierDefs.Outcome.CRITICAL ? "fire.out" : "fire.lit");
    }

    // ---------------------------------------------------------------- the hand

    @Override
    protected void onKeyDown(int key) {
        int side = key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_A || key == GLFW.GLFW_KEY_Q ? -1
                : key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_D ? 1 : 0;
        if (side != 0 && side != step) {
            step = side;
            moved += 85;
        } else if (key == GLFW.GLFW_KEY_SPACE) {
            blow(true);
        }
    }

    @Override
    protected void onKeyUp(int key) {
        if (key == GLFW.GLFW_KEY_SPACE) {
            blow(false);
        }
    }

    @Override
    protected void onMouseDown(double mx, double my, int button) {
        if (button == 0) {
            blow(true);
        }
    }

    @Override
    protected void onMouseUp(double mx, double my, int button) {
        if (button == 0) {
            blow(false);
        }
    }

    private void blow(boolean on) {
        if (!ember || on == blowing || !playing()) {
            return;
        }
        blowing = on;
        if (on) {
            breath = 0;
            sound(SoundEvents.BREEZE_IDLE_GROUND, 1.5f, .25f);
            return;
        }
        float off = Math.abs(breath - breathMark);
        float zone = half * .8f;
        if (off <= zone) {
            breaths++;
            breathScore += 1 - .4f * off / zone;
            glow = 1;
            flash(tr("fire.good"), GOOD);
            sound(SoundEvents.FIRECHARGE_USE, 1.4f, .3f);
            if (breaths >= BREATHS) {
                finish(liveScore(), false, null);
            }
            breathMark = .45f + random.nextFloat() * .35f;
        } else {
            flash(tr(breath < breathMark ? "fire.soft" : "fire.hard"), BAD);
            breathScore = Math.max(0, breathScore - .25f);
        }
    }

    // ---------------------------------------------------------------- the wood

    @Override
    protected void update(float dt) {
        if (!Float.isNaN(mouse) && !Float.isNaN(last)) {
            moved += Math.abs(mouse - last);
            if (Math.abs(mouse - last) > .01f) {
                spin += (mouse - last) * .05f;
            }
        }
        last = mouse;
        float now = dt <= 0 ? 0 : moved / dt / FULL;
        moved = 0;
        pace += (Math.min(1.4f, now) - pace) * Math.min(1, dt * 5);
        glow = Math.max(ember ? .35f : 0, glow - dt * .8f);
        if (!ember) {
            float c = asked();
            boolean in = Math.abs(pace - c) <= half;
            if (pace > .08f) {
                rubbed += dt;
            }
            if (in) {
                right += dt;
                heat += dt / (float) (6.5 + 1.5 * difficulty);
            } else if (pace > c + half) {
                heat += dt * .04f;
                wear += dt * (float) (.16 * difficulty) * Math.min(2, 1 + (pace - c - half) * 2);
            } else {
                heat = Math.max(0, heat - dt * .07f);
            }
            if (pace > .15f && (int) (time * 5) != (int) ((time - dt) * 5)) {
                sound(SoundEvents.AXE_STRIP, 1.1f + .5f * Math.min(1, pace), .12f + .1f * Math.min(1, pace));
            }
            if (heat >= 1) {
                heat = 1;
                ember = true;
                glow = 1;
                flash(tr("fire.ember"), PERFECT);
                sound(SoundEvents.FLINTANDSTEEL_USE, 1.2f, .5f);
            }
        } else if (blowing) {
            breath += dt * (float) (.55 + .12 * difficulty);
            glow = Math.max(glow, Math.min(1, breath));
            if (breath >= 1) {
                // Scattered: some of the rubbing to be done again
                blowing = false;
                ember = false;
                heat = .72f;
                wear += .15f;
                flash(tr("fire.scattered"), BAD);
                sound(SoundEvents.FIRE_EXTINGUISH, 1.3f, .4f);
            }
        }
        if (wear >= 1) {
            sound(SoundEvents.ITEM_BREAK, .8f, .6f);
            finish(liveScore() * .5f, true, tr("fire.broken"));
        } else if (time >= limit) {
            finish(liveScore() * .5f, true, tr("fire.too_long"));
        }
    }

    @Override
    protected void demo() {
        heat = 1;
        ember = true;
        rubbed = right = 6;
        breaths = 1;
        breathScore = .9f;
        glow = 1;
        breath = .4f;
        blowing = true;
    }

    // ---------------------------------------------------------------- the picture

    @Override
    protected void drawGame(GuiGraphics g, float mx, float my) {
        mouse = mx;
        boolean lit = !playing() && breaths >= BREATHS;
        // Its light on the ground
        float shine = lit ? 1 : ember ? glow : heat * .35f;
        Draw.glow(g, CX, GROUND - 8, 60 + 40 * shine, Draw.argb((int) (120 * shine), 0xFFFF8A30));
        // Stones round the hearth, the logs laid behind
        McArt.block(g, "block/cobblestone", CX - 74, GROUND - 8, 16, 12, .8f);
        McArt.block(g, "block/cobblestone", CX + 58, GROUND - 8, 16, 12, .8f);
        McArt.block(g, "block/mossy_cobblestone", CX - 60, GROUND - 4, 12, 9, .8f);
        McArt.block(g, "block/mossy_cobblestone", CX + 47, GROUND - 4, 12, 9, .8f);
        McArt.block(g, "block/spruce_log", CX - 44, GROUND - 14, 88, 12, .55f);
        // The board, a notch burnt darker as it heats
        McArt.tiles(g, "block/stripped_oak_log", CX - 48, GROUND - 7, CX + 48, GROUND + 3, 12, .95f);
        McArt.block(g, "block/hay_block_side", CX - 9, GROUND - 1, 18, 6, .75f);
        Draw.rect(g, CX - 4, GROUND - 7, CX + 4, GROUND - 4, Draw.lerp(0xFF6A4424, 0xFF140C08, Math.min(1, heat * 1.2f)));
        if (!lit) {
            // The stick: a square rod seen from the side, its grain sliding as it turns; it leans as it is worn
            float top = GROUND - 84, lean = ember ? 34 : wear * 3 * Mth.sin(time * 30);
            g.pose().pushPose();
            g.pose().translate(CX + (ember ? 26 : 0), GROUND - 6, 0);
            g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(lean));
            g.pose().translate(-CX, -(GROUND - 6), 0);
            float turn = spin - (float) Math.floor(spin);
            McArt.block(g, "block/stripped_spruce_log", CX - 4, top, 8, GROUND - 6 - top, 1f);
            Draw.rect(g, CX - 4 + turn * 7, top, CX - 3 + turn * 7, GROUND - 6, 0x70301808);
            Draw.rect(g, CX - 4 + (turn + .5f) % 1 * 7, top, CX - 3 + (turn + .5f) % 1 * 7, GROUND - 6, 0x50301808);
            Draw.rect(g, CX - 4, GROUND - 12, CX + 4, GROUND - 6, Draw.argb((int) (200 * heat), 0xFF1A0E08));
            g.pose().popPose();
        }
        // The ember in the notch, and the flame when it catches
        if (ember || lit) {
            Draw.glow(g, CX, GROUND - 5, 14 + 10 * glow, Draw.argb((int) (150 + 100 * glow), 0xFFFF7A20));
            McArt.block(g, "block/magma", CX - 5, GROUND - 8, 10, 5, .8f + .4f * glow);
            float flame = lit ? 46 : (breaths * 7 + (blowing ? breath * 8 : 0)) * (.85f + .15f * Mth.sin(time * 11));
            if (flame > 1) {
                McArt.block(g, "block/campfire_fire", CX - flame * .5f, GROUND - 5 - flame, flame, flame, 1f);
            }
        }
        // Smoke, more of it the hotter the wood
        float smoke = ember ? .8f : heat;
        for (int i = 0; i < 8 && !lit; i++) {
            float t = (time * (.3f + .4f * smoke) + i / 8f) % 1;
            float drift = blowing ? t * 40 * breath : Mth.sin(time * 1.5f + i) * 5;
            McArt.particle(g, McArt.smoke(t), CX + drift, GROUND - 8 - t * 74, 5 + t * 12 * smoke, 0xC8C4C0, smoke * (1 - t) * .9f);
        }
        if (!ember) {
            // The pace: a gauge under the hands, its band, where it is now
            float x0 = CX - 110, x1 = CX + 110, y0 = AY1 - 42, y1 = y0 + 9;
            float c = asked();
            track(g, x0, y0, x1, y1);
            Draw.rect(g, Mth.lerp(Math.max(0, c - half), x0, x1), y0, Mth.lerp(Math.min(1, c + half), x0, x1), y1, Draw.argb(190, ZONE));
            float px = Mth.lerp(Math.min(1, pace), x0, x1);
            boolean in = Math.abs(pace - c) <= half;
            Draw.rect(g, px - 1.5f, y0 - 3, px + 1.5f, y1 + 3, in ? GOOD : pace > c ? BAD : 0xFFFFFFFF);
        } else {
            // The breath: held, it fills; let go in the green
            float x0 = CX - 110, x1 = CX + 110, y0 = AY1 - 42, y1 = y0 + 9, zone = half * .8f;
            track(g, x0, y0, x1, y1);
            Draw.rect(g, Mth.lerp(breathMark - zone, x0, x1), y0, Mth.lerp(Math.min(1, breathMark + zone), x0, x1), y1, Draw.argb(190, ZONE));
            if (blowing) {
                fill(g, x0, y0, Mth.lerp(Math.min(1, breath), x0, x1), y1, 0xFFBFE0F0);
            }
            for (int i = 0; i < BREATHS; i++) {
                McArt.block(g, i < breaths ? "block/campfire_fire" : "block/coal_block", CX - 24 + i * 18, y0 - 17, 12, 12, i < breaths ? 1f : .5f);
            }
        }
        // The heat on the left, the stick's wear on the right
        float hx = AX0 + 26, wx = AX1 - 34, gy0 = AY0 + 44, gy1 = AY1 - 44;
        track(g, hx, gy0, hx + 8, gy1);
        fill(g, hx, gy1 - (gy1 - gy0) * Math.min(1, heat), hx + 8, gy1, Draw.lerp(0xFFB06030, 0xFFFFC040, heat));
        centered(g, tr("fire.heat"), hx + 4, gy1 + 5, TEXT, .7f);
        track(g, wx, gy0, wx + 8, gy1);
        fill(g, wx, gy1 - (gy1 - gy0) * Math.min(1, wear), wx + 8, gy1, wear > .6f ? BAD : 0xFFE0A040);
        centered(g, tr("fire.wear"), wx + 4, gy1 + 5, TEXT, .7f);
    }
}
