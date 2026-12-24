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
 * Sewing a wound shut (the needle): the wound gapes across the skin, and each stitch is drawn from one lip to the other:
 * the button held from the gold point, the needle taken along the dotted line to the green one, and let go there. The
 * closer to the line, the better the stitch; the thread slips if it strays or is let go too soon. The pain rises all the
 * while, more with each mistake: too much, and whoever is being sewn cannot stay still any more. Harder: more stitches, a
 * tighter line, a quicker pain.
 */
public class SewGame extends MinigameScreen {
    private static final float WX0 = 88, WX1 = 318, CY = 140, SX0 = 44, SX1 = 360, SY0 = 84, SY1 = 198, LIP = 25;
    private static final int SKIN = 0xE9B48C;

    private final int stitches;
    private final float stray, painRate;
    private final float[] quality, closed;
    private final int[] tries;
    private int at;
    private boolean pulling;
    private float worst, pain, mx = -1, my = -1, hurt;

    public SewGame(@Nullable MetierNet.Start start, double difficulty, long seed, ItemStack subject, ItemStack tool, List<ItemStack> inputs,
                   Component heading, Component sub, float perfectAt, float criticalBelow) {
        super(start, difficulty, seed, subject, tool, inputs, heading, sub, perfectAt, criticalBelow, 0xFFC05050);
        this.stitches = Mth.clamp(5 + (int) Math.round(difficulty * 2), 5, 11);
        this.stray = (float) Mth.clamp(13 / Math.sqrt(difficulty), 7, 18);
        this.painRate = (float) (.026 * difficulty);
        this.quality = new float[stitches];
        this.closed = new float[stitches];
        this.tries = new int[stitches];
    }

    @Override
    protected List<Control> controls() {
        return List.of(control("hold", "simple.sew.ctl"));
    }

    @Override
    protected float liveScore() {
        float sum = 0;
        for (float q : quality) {
            sum += q;
        }
        return sum / stitches;
    }

    /** The wound's line: it wavers. */
    private static float wound(float x) {
        return CY + 7 * Mth.sin(x * .031f) + 3 * Mth.sin(x * .083f + 1);
    }

    private float stitchX(int i) {
        return WX0 + 14 + (WX1 - WX0 - 28) * (i + .5f) / stitches;
    }

    /** Where stitch {@code i} goes in (from above, then from below, turn about) and comes out. */
    private float[] points(int i) {
        float x = stitchX(i), side = i % 2 == 0 ? -1 : 1;
        return new float[] {x - 5, wound(x - 5) + side * LIP, x + 5, wound(x + 5) - side * LIP};
    }

    private static float far(float x, float y, float ax, float ay) {
        return Mth.sqrt((x - ax) * (x - ax) + (y - ay) * (y - ay));
    }

    /** How far (x, y) is from the segment a-b. */
    private static float off(float x, float y, float[] p) {
        float dx = p[2] - p[0], dy = p[3] - p[1], t = Mth.clamp(((x - p[0]) * dx + (y - p[1]) * dy) / (dx * dx + dy * dy), 0, 1);
        return far(x, y, p[0] + dx * t, p[1] + dy * t);
    }

    private void slip(String why) {
        pulling = false;
        tries[at]++;
        pain += .11f;
        hurt = .5f;
        flash(tr(why), BAD);
        sound(SoundEvents.PLAYER_HURT, 1.2f, .35f);
    }

    @Override
    protected void update(float dt) {
        hurt = Math.max(0, hurt - dt);
        pain += painRate * dt;
        for (int i = 0; i < at; i++) {
            closed[i] = Math.min(1, closed[i] + dt * 3);
        }
        if (pulling && at < stitches) {
            float d = off(mx, my, points(at));
            worst = Math.max(worst, d);
            if (d > stray) {
                slip("simple.sew.strayed");
            }
        }
        if (pain >= 1) {
            finish(liveScore(), true, tr("simple.sew.pain_out"));
        } else if (at >= stitches) {
            finish(liveScore(), false, null);
        }
    }

    @Override
    protected void onMouseDown(double x, double y, int button) {
        if (button != 0 || at >= stitches || pulling) {
            return;
        }
        float[] p = points(at);
        if (far((float) x, (float) y, p[0], p[1]) <= 11) {
            pulling = true;
            worst = 0;
            mx = (float) x;
            my = (float) y;
            sound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1.7f, .5f);
        }
    }

    @Override
    protected void onMouseUp(double x, double y, int button) {
        if (button != 0 || !pulling || at >= stitches) {
            return;
        }
        float[] p = points(at);
        if (far((float) x, (float) y, p[2], p[3]) > 11) {
            slip("simple.sew.let_go");
            return;
        }
        pulling = false;
        float close = Mth.clamp((worst - 3) / (stray - 3), 0, 1);
        boolean best = close < .25f && tries[at] == 0;
        quality[at] = Math.max(.2f, (1 - .45f * close) * (1 - .25f * tries[at]));
        flash(tr(best ? "simple.perfect" : "simple.good"), best ? PERFECT : GOOD);
        sound(SoundEvents.WOOL_PLACE, best ? 1.6f : 1.2f, .7f);
        at++;
    }

    @Override
    protected void demo() {
        at = stitches / 2 + 1;
        java.util.Arrays.fill(quality, 0, at, .9f);
        java.util.Arrays.fill(closed, 0, at, 1);
    }

    @Override
    protected Component how() {
        return tr("simple.sew.how");
    }

    @Override
    protected Component nothingGiven(MetierDefs.Outcome outcome) {
        return tr(outcome == MetierDefs.Outcome.CRITICAL ? "simple.sew.open" : "simple.sew.closed");
    }

    @Override
    protected int game() {
        return 7;
    }

    /** How open the wound is at {@code x} (0 to 1): each stitch done closes it round itself. */
    private float open(float x) {
        float o = Math.min(1, Math.min(x - WX0, WX1 - x) / 22f);
        for (int i = 0; i < stitches; i++) {
            float near = Math.max(0, 1 - Math.abs(x - stitchX(i)) / ((WX1 - WX0) / stitches));
            o *= 1 - .88f * closed[i] * Math.min(1, near * 1.6f);
        }
        return Math.max(0, o);
    }

    @Override
    protected void drawGame(GuiGraphics g, float x, float y) {
        mx = x;
        my = y;
        float shake = hurt > 0 ? Mth.sin(time * 70) * hurt * 5 : Mth.sin(time * 2.4f) * .4f;
        // The infirmary's bed, and on it the arm to sew: its sleeve, its skin, shaded as a block is
        McArt.board(g, "block/white_wool", "block/birch_planks", 34, 76, 370, 206);
        McArt.Batch b = new McArt.Batch(g);
        for (float px = SX0; px < SX1; px += 19) {
            for (float py = SY0; py < SY1; py += 19) {
                boolean sleeve = px < SX0 + 38;
                float light = 1 - .22f * Math.abs(py + 9.5f - CY) / ((SY1 - SY0) / 2);
                b.add(tex(sleeve ? "block/cyan_wool" : "block/white_concrete_powder"), px, py + shake, Math.min(19, SX1 - px), Math.min(19, SY1 - py),
                        McArt.lit(sleeve ? 0xE8F4F4 : SKIN, light));
            }
        }
        // The skin reddened along the wound, its two lips, the flesh between them
        for (float px = WX0 - 6; px < WX1 + 6; px += 4) {
            float o = open(px + 2), c = wound(px + 2) + shake, half = 2 + 13 * o;
            b.add(tex("block/white_concrete_powder"), px, c - half - 7, 4, 2 * half + 14, 0x90D86A60);
            b.add(tex("block/red_terracotta"), px, c - half - 2.5f, 4, 2 * half + 5, McArt.lit(0xFF9A90, .95f));
            if (o > .05f) {
                b.add(tex("block/nether_wart_block"), px, c - half, 4, 2 * half, McArt.lit(0xFF7070, .55f + .1f * Mth.sin(px + time * 3)));
                b.add(tex("block/nether_wart_block"), px, c - half * .5f, 4, half, McArt.lit(0xFF6060, .32f));
            }
        }
        b.draw();
        // Blood running from what is still open
        for (int i = 0; i < 6; i++) {
            float t = (time * .45f + i * .17f) % 1, px = WX0 + 20 + (i * 53) % (WX1 - WX0 - 40);
            if (open(px) > .3f) {
                float from = wound(px) + 13 * open(px);
                Draw.rect(g, px, from, px + 3, from + 26 * t, Draw.argb((int) (220 * (1 - t * .7f)), 0xFFA01820));
            }
        }
        // The stitches done: the thread over each, its knots, and under the skin from one to the next
        for (int i = 0; i < at; i++) {
            float[] p = points(i);
            thread(g, p[0], p[1] + shake, p[2], p[3] + shake, 2.4f, quality[i] > .8f ? 1f : .75f);
            Draw.rect(g, p[0] - 2, p[1] - 2 + shake, p[0] + 2, p[1] + 2 + shake, 0xFF3A3030);
            Draw.rect(g, p[2] - 2, p[3] - 2 + shake, p[2] + 2, p[3] + 2 + shake, 0xFF3A3030);
            float[] n = i + 1 < stitches ? points(i + 1) : null;
            if (n != null) {
                Draw.line(g, p[2], p[3] + shake, n[0], n[1] + shake, 1.4f, 0x50FFFFFF);
            }
        }
        if (at < stitches) {
            float[] p = points(at);
            // The line to follow, dotted; where the needle goes in, where it comes out
            for (int i = 0; i <= 8; i++) {
                float t = i / 8f, dx = Mth.lerp(t, p[0], p[2]), dy = Mth.lerp(t, p[1], p[3]);
                Draw.rect(g, dx - 1, dy - 1, dx + 1, dy + 1, 0xE0FFFFFF);
            }
            float beat = 1 + .18f * Mth.sin(time * 7);
            target(g, p[0], p[1], 6 * (pulling ? 1 : beat), PERFECT);
            target(g, p[2], p[3], 6 * (pulling ? beat : 1), GOOD);
            if (pulling) {
                thread(g, p[0], p[1], mx, my, 2.4f, 1);
            } else if (at > 0) {
                float[] q = points(at - 1);
                thread(g, q[2], q[3], mx - 12, my + 12, 1.6f, .9f);
            }
        }
        // The needle, its point at the hand
        if (inArea(mx, my)) {
            Draw.itemRotated(g, tool.isEmpty() ? new ItemStack(ModItems.NEEDLE.get()) : tool, mx - 9, my + 9, 1.5f, 0);
        }
        // The pain, and the stitches done
        track(g, AX0 + 8, AY0 + 44, AX0 + 15, AY1 - 40);
        float p = Mth.clamp(pain, 0, 1);
        fill(g, AX0 + 8, AY1 - 40 - (AY1 - AY0 - 84) * p, AX0 + 15, AY1 - 40, p > .65f ? BAD : 0xFFE0A040);
        centered(g, tr("simple.sew.pain"), AX0 + 17, AY1 - 34, TEXT, .7f);
        plated(g, tr("simple.sew.count", at, stitches), AX1 - 42, AY0 + 34, TEXT, .9f);
    }

    private static void target(GuiGraphics g, float x, float y, float r, int color) {
        Draw.rect(g, x - r - 1, y - r - 1, x + r + 1, y - r + 2, 0xFF000000);
        Draw.rect(g, x - r - 1, y + r - 2, x + r + 1, y + r + 1, 0xFF000000);
        Draw.rect(g, x - r - 1, y - r, x - r + 2, y + r, 0xFF000000);
        Draw.rect(g, x + r - 2, y - r, x + r + 1, y + r, 0xFF000000);
        Draw.rect(g, x - r, y - r, x + r, y - r + 1, color);
        Draw.rect(g, x - r, y + r - 1, x + r, y + r, color);
        Draw.rect(g, x - r, y - r, x - r + 1, y + r, color);
        Draw.rect(g, x + r - 1, y - r, x + r, y + r, color);
        Draw.rect(g, x - 1, y - 1, x + 1, y + 1, color);
    }

    /** A pull of thread: a dark edge, the white wool over it. */
    private static void thread(GuiGraphics g, float x0, float y0, float x1, float y1, float thick, float light) {
        Draw.line(g, x0, y0 + 1, x1, y1 + 1, thick + 1.2f, 0x90301818);
        McArt.bar(g, "block/white_wool", x0, y0, x1, y1, thick, light);
    }
}
