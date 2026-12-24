package com.waylays.arcanes.client.metier;

import com.waylays.arcanes.metier.MetierNet;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Gathering, the peony: five bushes whose blooms swell, open and wither, now here, now there. Pick each (a click on it,
 * or its number) while it is open: in bud it is wasted, withered it is lost. A bee may come to an open one: wait until it
 * leaves, or it stings; stung three times, one runs. Harder: quicker blooms, more at once, more bees.
 */
public class PeonyGame extends MinigameScreen {
    private static final int BUSHES = 5, STINGS = 3;
    private static final float GROUND = AY0 + 8 * 18, STEP = 66, FIRST = 78, SIZE = 46;
    private static final ResourceLocation BEE = ResourceLocation.withDefaultNamespace("textures/entity/bee/bee.png");

    private final int blooms, atOnce;
    private final float quick;
    private final boolean[] alive = new boolean[BUSHES];
    /** For each bush: when its bloom began, how long it swells, how long it stays open, when its bee comes and goes (0: none). */
    private final float[] born = new float[BUSHES], swell = new float[BUSHES], open = new float[BUSHES], beeFrom = new float[BUSHES],
            beeTo = new float[BUSHES], cutAt = new float[BUSHES];
    private int started, handled, picked, stings;
    private float total, nextAt = .3f, stung;

    public PeonyGame(@Nullable MetierNet.Start start, double difficulty, long seed, ItemStack subject, ItemStack tool, Component heading,
                     Component sub, float perfectAt, float criticalBelow) {
        super(start, difficulty, seed, subject, tool, List.of(), heading, sub, perfectAt, criticalBelow, 0xFFE088B0);
        this.blooms = 8 + (int) Math.round(difficulty * 2);
        this.atOnce = difficulty > 1.1 ? 3 : 2;
        this.quick = (float) Math.sqrt(difficulty);
        for (int i = 0; i < BUSHES; i++) {
            cutAt[i] = -9;
        }
    }

    @Override
    protected List<Control> controls() {
        return List.of(control("numbers", "simple.peony.ctl"));
    }

    @Override
    protected float liveScore() {
        return Mth.clamp((total - stings * .5f) / blooms, 0, 1);
    }

    private float x(int bush) {
        return FIRST + bush * STEP;
    }

    /** Whether a bee is on this bush's bloom now. */
    private boolean bee(int i) {
        float t = time - born[i];
        return alive[i] && beeTo[i] > 0 && t >= beeFrom[i] && t < beeTo[i];
    }

    @Override
    protected void update(float dt) {
        stung = Math.max(0, stung - dt);
        int now = 0;
        for (boolean a : alive) {
            now += a ? 1 : 0;
        }
        if (started < blooms && time >= nextAt && now < atOnce) {
            int slot = random.nextInt(BUSHES);
            for (int i = 0; i < BUSHES && alive[slot]; i++) {
                slot = (slot + 1) % BUSHES;
            }
            if (!alive[slot]) {
                alive[slot] = true;
                born[slot] = time;
                swell[slot] = (1 + random.nextFloat() * .7f) / quick;
                open[slot] = (1.35f + random.nextFloat() * .4f) / quick;
                beeFrom[slot] = beeTo[slot] = 0;
                if (started > 1 && random.nextFloat() < .22f + .14f * difficulty) {
                    // The bee comes as it opens, stays a while, and leaves it open long enough to pick
                    float stay = .7f + random.nextFloat() * .5f;
                    beeFrom[slot] = swell[slot] - .25f;
                    beeTo[slot] = swell[slot] + stay;
                    open[slot] = stay + 1.1f / quick;
                }
                started++;
                nextAt = time + (float) (.65 / difficulty) + random.nextFloat() * .5f;
            }
        }
        for (int i = 0; i < BUSHES; i++) {
            if (alive[i] && time - born[i] > swell[i] + open[i] + .45f) {
                alive[i] = false;
                cutAt[i] = -9;
                handled++;
                flash(tr("simple.peony.withered"), BAD);
            }
        }
        if (stings >= STINGS) {
            finish(liveScore(), true, tr("simple.peony.chased"));
        } else if (handled >= blooms) {
            finish(liveScore(), false, null);
        }
    }

    private void pick(int i) {
        if (i < 0 || i >= BUSHES || !alive[i]) {
            return;
        }
        float t = time - born[i];
        if (bee(i)) {
            stings++;
            stung = .6f;
            // It flies off, and the bloom stays
            beeTo[i] = t;
            flash(tr("simple.peony.stung"), BAD);
            sound(SoundEvents.BEE_STING, 1, .8f);
            return;
        }
        alive[i] = false;
        cutAt[i] = time;
        handled++;
        if (t < swell[i]) {
            flash(tr("simple.peony.bud"), BAD);
            sound(SoundEvents.CROP_BREAK, .7f, .6f);
        } else if (t > swell[i] + open[i]) {
            flash(tr("simple.peony.withered"), BAD);
            sound(SoundEvents.CROP_BREAK, .5f, .6f);
        } else {
            float since = t - Math.max(swell[i], beeTo[i]);
            boolean best = since < open[i] * .62f;
            total += best ? 1 : .7f;
            picked++;
            flash(tr(best ? "simple.perfect" : "simple.good"), best ? PERFECT : GOOD);
            sound(SoundEvents.CAVE_VINES_PICK_BERRIES, best ? 1.3f : 1, .8f);
        }
    }

    @Override
    protected void onMouseDown(double mx, double my, int button) {
        if (button != 0 || my < GROUND - 2 * SIZE - 12 || my > GROUND + 20) {
            return;
        }
        for (int i = 0; i < BUSHES; i++) {
            if (Math.abs(mx - x(i)) < STEP / 2 - 4) {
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
        return tr("simple.peony.how");
    }

    @Override
    protected int game() {
        return 1;
    }

    @Override
    protected void drawGame(GuiGraphics g, float mx, float my) {
        McArt.Batch b = new McArt.Batch(g);
        var foot = tex("block/peony_bottom");
        var head = tex("block/peony_top");
        for (int i = 0; i < BUSHES; i++) {
            float cx = x(i), sway = Mth.sin(time * 1.6f + i * 1.3f) * 1.6f;
            b.add(tex("block/grass_block_side"), cx - 20, GROUND, 20, 20, 0xFFFFFFFF);
            b.add(tex("block/grass_block_side"), cx, GROUND, 20, 20, 0xFFFFFFFF);
            b.slanted(foot, cx - SIZE / 2 + sway * .5f, cx - SIZE / 2, GROUND - SIZE, SIZE, SIZE, 0, 0, 1, 1, 0xFFFFFFFF);
            if (!alive[i]) {
                continue;
            }
            float t = time - born[i], left = cx - SIZE / 2 + sway * .5f, y = GROUND - SIZE;
            if (t < swell[i]) {
                // In bud: green and small, pinker and taller as it swells
                float k = Mth.clamp(t / swell[i], 0, 1), h = SIZE * (.35f + .6f * k), w = SIZE * (.6f + .36f * k);
                b.slanted(head, cx - w / 2 + sway, cx - w / 2 + sway * .5f, y - h, w, h, 0, 0, 1, 1, McArt.lit(Draw.lerp(0xFF6E9A50, 0xFFB8C890, k), .85f));
            } else if (t < swell[i] + open[i]) {
                // Open: whole, bright, breathing
                float pop = 1 + .14f * Math.max(0, 1 - (t - swell[i]) * 5) + .025f * Mth.sin(time * 6), w = SIZE * pop;
                b.slanted(head, cx - w / 2 + sway, cx - w / 2 + sway * .5f, y - w, w, w, 0, 0, 1, 1, 0xFFFFFFFF);
            } else {
                // Withered: brown, drooping
                float k = Mth.clamp((t - swell[i] - open[i]) / .45f, 0, 1), h = SIZE * (1 - .4f * k);
                b.slanted(head, left + 10 * k, left, y - h, SIZE, h, 0, 0, 1, 1, McArt.lit(Draw.lerp(0xFFC09070, 0xFF6A4A30, k), .9f) & 0xFFFFFF
                        | (int) (255 * (1 - k * .6f)) << 24);
            }
        }
        b.draw();
        for (int i = 0; i < BUSHES; i++) {
            float cx = x(i), t = time - born[i], y = GROUND - SIZE * 1.5f;
            boolean ready = alive[i] && t >= swell[i] && t < swell[i] + open[i];
            if (ready && !bee(i)) {
                // Its petals let go in the wind: it is the time
                for (int j = 0; j < 4; j++) {
                    float p = (time * .7f + j * .25f + i * .1f) % 1;
                    McArt.particle(g, "cherry_" + (j * 3 + i) % 12, cx - 14 + j * 9 + Mth.sin(p * 6 + j) * 6, y - 12 + p * 62, 6, 0xFFB0D0, 1 - p * .7f);
                }
            }
            if (bee(i)) {
                bee(g, cx + Mth.sin(time * 3 + i) * 9, y - 6 + Mth.sin(time * 5.3f + i) * 4, Mth.cos(time * 3 + i) < 0);
            } else if (alive[i] && beeTo[i] > 0 && t >= beeTo[i] && t < beeTo[i] + .7f) {
                float away = (t - beeTo[i]) / .7f;
                bee(g, cx + away * 60, y - 6 - away * 60, false);
            }
            float cut = time - cutAt[i];
            if (cut < .5f) {
                Draw.itemAt(g, subject, cx, y - cut * 60, 20 * (1 - cut));
            }
            plated(g, Component.literal(String.valueOf(i + 1)), cx, GROUND + 6, ready ? bee(i) ? BAD : PERFECT : TEXT, .9f);
        }
        if (stung > 0) {
            Draw.rect(g, AX0, AY0, AX1, AY1, Draw.argb((int) (120 * stung), 0xFFE02020));
        }
        platedLeft(g, tr("simple.harvest.count", picked, blooms), AX0 + 10, AY0 + 30, TEXT, .9f);
        plated(g, tr("simple.peony.stings", stings, STINGS), AX1 - 46, AY0 + 30, stings > 0 ? BAD : TEXT, .9f);
    }

    /** The game's bee, seen from its side (its own texture), its wings beating. */
    private static void bee(GuiGraphics g, float x, float y, boolean left) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(1.7f, 1.7f, 1);
        float wing = Mth.abs(Mth.sin(net.minecraft.Util.getMillis() % 100000 * .06f));
        // Its two sides are one after the other on its texture, its head towards the front between them
        g.blit(BEE, -5, -3, 10, 7, left ? 17 : 0, 10, 10, 7, 64, 64);
        g.pose().pushPose();
        g.pose().translate(left ? -1 : -5, -3, 0);
        g.pose().scale(1, .35f + wing, 1);
        g.fill(0, -5, 6, 0, 0xB0E8F4FF);
        g.fill(0, -5, 6, -4, 0xD0FFFFFF);
        g.pose().popPose();
        g.pose().popPose();
    }
}
