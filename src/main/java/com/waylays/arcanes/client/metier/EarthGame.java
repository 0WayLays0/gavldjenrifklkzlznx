package com.waylays.arcanes.client.metier;

import com.waylays.arcanes.metier.MetierNet;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Earth gathering, "tamise la terre": shovelful after shovelful, the earth is thrown up and falls; move the sieve (the
 * mouse, or ← → / Q D) under the good earth to catch it, and away from the stones. Each good clod caught counts, each
 * one missed is lost; a stone caught tears at the sieve, and too many tear it. Harder: quicker falls, more stones.
 */
public class EarthGame extends MinigameScreen {
    private static final float GROUND = AY1 - 30, SIEVE_W = 64, SIEVE_Y = GROUND - 14, GRAVITY = 260;

    /** A clod in the air: where, how fast, whether it is a stone, whether it is done with. */
    private static final class Clod {
        float x, y, vx, vy, spin;
        boolean stone, done;
    }

    private final List<Clod> clods = new ArrayList<>();
    private final int throwsTotal, maxTears;
    private final float stoneShare, every;
    private int thrown, good, caught, tears;
    private float nextAt = .6f, sieveX = (AX0 + AX1) / 2f, keyDir, lastMx = -1, shake;
    private final ItemStack earth, stone = new ItemStack(Items.COBBLESTONE), gravel = new ItemStack(Items.GRAVEL);

    public EarthGame(@Nullable MetierNet.Start start, double difficulty, long seed, ItemStack subject, ItemStack tool, Component heading,
                     Component sub, float perfectAt, float criticalBelow) {
        super(start, difficulty, seed, subject, tool, List.of(), heading, sub, perfectAt, criticalBelow, 0xFF8A6A4A);
        this.throwsTotal = 7 + (int) Math.round(difficulty * 2);
        this.maxTears = difficulty >= 1.3 ? 3 : 4;
        this.stoneShare = (float) Mth.clamp(.22 * difficulty, .12, .45);
        this.every = (float) (1.25 / Math.sqrt(difficulty));
        this.earth = subject.isEmpty() ? new ItemStack(Items.CLAY_BALL) : subject;
    }

    @Override
    protected List<Control> controls() {
        return List.of(control("mouse", "simple.earth.ctl"), control("left_right", "simple.earth.ctl"));
    }

    @Override
    protected float liveScore() {
        return good == 0 ? 0 : Math.max(0, caught - tears * .5f) / good;
    }

    /** A shovelful thrown up from the pit: three to five clods, some of them stones. */
    private void shovelful() {
        int n = 3 + random.nextInt(3);
        float from = AX0 + 60 + random.nextFloat() * (AX1 - AX0 - 120);
        for (int i = 0; i < n; i++) {
            Clod c = new Clod();
            c.x = from + (random.nextFloat() - .5f) * 30;
            c.y = GROUND - 6;
            c.vx = (random.nextFloat() - .5f) * (float) (140 * Math.sqrt(difficulty));
            c.vy = -(220 + random.nextFloat() * 70);
            c.spin = (random.nextFloat() - .5f) * 720;
            c.stone = random.nextFloat() < stoneShare;
            if (!c.stone) {
                good++;
            }
            clods.add(c);
        }
        thrown++;
        sound(SoundEvents.GRAVEL_BREAK, .8f + random.nextFloat() * .3f, .6f);
    }

    @Override
    protected void update(float dt) {
        if (thrown < throwsTotal && time >= nextAt) {
            shovelful();
            nextAt = time + every * (.75f + random.nextFloat() * .5f);
        }
        // The sieve: the keys move it, else it follows the mouse
        if (keyDir != 0) {
            sieveX += keyDir * 230 * dt;
            lastMx = -1;
        } else if (lastMx >= 0) {
            sieveX += (lastMx - sieveX) * Math.min(1, dt * 14);
        }
        sieveX = Mth.clamp(sieveX, AX0 + SIEVE_W / 2 + 4, AX1 - SIEVE_W / 2 - 4);
        shake = Math.max(0, shake - dt * 3);
        for (Clod c : clods) {
            if (c.done) {
                continue;
            }
            float before = c.y;
            c.vy += GRAVITY * (float) Math.sqrt(difficulty) * dt;
            c.x += c.vx * dt;
            c.y += c.vy * dt;
            if (c.x < AX0 + 8 || c.x > AX1 - 8) {
                c.vx = -c.vx;
                c.x = Mth.clamp(c.x, AX0 + 8, AX1 - 8);
            }
            // Falling through the sieve's height: caught if over it
            if (c.vy > 0 && before < SIEVE_Y && c.y >= SIEVE_Y && Math.abs(c.x - sieveX) <= SIEVE_W / 2 + 4) {
                c.done = true;
                if (c.stone) {
                    tears++;
                    shake = 1;
                    flash(tr("simple.earth.stone"), BAD);
                    sound(SoundEvents.STONE_HIT, .7f, .8f);
                } else {
                    caught++;
                    flash(tr("simple.good"), GOOD);
                    sound(SoundEvents.ROOTED_DIRT_PLACE, 1.1f + random.nextFloat() * .2f, .6f);
                }
            } else if (c.y > GROUND + 10) {
                c.done = true;
                if (!c.stone) {
                    flash(tr("simple.miss"), BAD);
                }
            }
        }
        clods.removeIf(c -> c.done);
        if (tears >= maxTears) {
            finish(liveScore(), true, tr("simple.earth.torn"));
        } else if (thrown >= throwsTotal && clods.isEmpty()) {
            finish(liveScore(), false, null);
        }
    }

    @Override
    protected void onKeyDown(int key) {
        if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_A || key == GLFW.GLFW_KEY_Q) {
            keyDir = -1;
        } else if (key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_D) {
            keyDir = 1;
        }
    }

    @Override
    protected void onKeyUp(int key) {
        if ((key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_A || key == GLFW.GLFW_KEY_Q) && keyDir < 0
                || (key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_D) && keyDir > 0) {
            keyDir = 0;
        }
    }

    @Override
    protected Component how() {
        return tr("simple.earth.how");
    }

    @Override
    protected int game() {
        return 8;
    }

    @Override
    protected void drawGame(GuiGraphics g, float mx, float my) {
        if (inArea(mx, my) && keyDir == 0) {
            lastMx = mx;
        }
        // The pit's floor, and the shovel thrusting at the last throw
        PixelScene.tiles(g, "block/coarse_dirt", AX0 + 40, GROUND, AX1 - 40, GROUND + 18, 18, .9f);
        float thrust = Mth.clamp((nextAt - time) / every, 0, 1);
        ItemStack shovel = tool.isEmpty() ? new ItemStack(Items.IRON_SHOVEL) : tool;
        Draw.itemRotated(g, shovel, AX0 + 26, GROUND - 6 - thrust * 10, 1.4f, -40 + thrust * 40);
        // The clods in the air, turning
        for (Clod c : clods) {
            ItemStack it = c.stone ? (Math.floorMod((int) c.spin, 2) == 0 ? stone : gravel) : earth;
            Draw.itemRotated(g, it, c.x, c.y, c.stone ? .8f : .9f, c.spin * time * .05f);
        }
        // The sieve: a wooden frame round a mesh, shaking when a stone hits it
        float sx = sieveX + (shake > 0 ? Mth.sin(time * 60) * 3 * shake : 0);
        float x0 = sx - SIEVE_W / 2, x1 = sx + SIEVE_W / 2;
        Draw.rect(g, x0, SIEVE_Y, x1, SIEVE_Y + 8, 0xFF2A1E14);
        for (float x = x0 + 4; x < x1 - 2; x += 5) {
            Draw.rect(g, x, SIEVE_Y + 1, x + 1, SIEVE_Y + 7, 0xFF9A9A90);
        }
        Draw.rect(g, x0 + 2, SIEVE_Y + 3.5f, x1 - 2, SIEVE_Y + 4.5f, 0xFF9A9A90);
        box(g, x0 - 3, SIEVE_Y - 2, x0 + 1, SIEVE_Y + 10, 0xFF8A6238, 0xFF000000);
        box(g, x1 - 1, SIEVE_Y - 2, x1 + 3, SIEVE_Y + 10, 0xFF8A6238, 0xFF000000);
        // What it holds so far
        for (int i = 0; i < Math.min(caught, 6); i++) {
            Draw.itemAt(g, earth, x0 + 9 + i * 9, SIEVE_Y - 3, 9);
        }
        platedLeft(g, tr("simple.earth.count", caught, good), AX0 + 10, AY0 + 40, TEXT, .9f);
        Component t = tr("simple.earth.tears", tears, maxTears);
        platedLeft(g, t, AX1 - 10 - Draw.width(t, .9f), AY0 + 40, tears > 0 ? BAD : TEXT, .9f);
    }
}
