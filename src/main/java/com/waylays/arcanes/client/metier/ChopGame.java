package com.waylays.arcanes.client.metier;

import com.waylays.arcanes.metier.MetierNet;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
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
 * Cooking, "découpe" (the board, seen from the side): the ingredient slides under the knife, its cuts marked on it; cut
 * (click or Space) as each mark passes under the blade. Close to the mark is a clean slice; a mark let by is a slice
 * spoilt. The hand pushing it comes last: cut while the fingers are under the blade and it is a cut finger (two
 * errors). Too many errors and the dish is spoilt. Harder: quicker, more marks, closer together.
 */
public class ChopGame extends MinigameScreen {
    private static final float KNIFE_X = (AX0 + AX1) / 2f, BOARD_Y = AY0 + 116, THICK = 16;
    /** How far a cut may be from its mark and still count, at its best. */
    private static final float NEAR = 9;

    private final List<ItemStack> foods = new ArrayList<>();
    private final int marksEach, maxErrors;
    private final float spacing, speed;
    private int food, mark, errors, marksTotal;
    private float x, score, chop;
    /** The cuts made on the food now (their places along it), to draw. */
    private final List<Float> cuts = new ArrayList<>();

    public ChopGame(@Nullable MetierNet.Start start, double difficulty, long seed, ItemStack subject, ItemStack tool, List<ItemStack> inputs,
                    Component heading, Component sub, float perfectAt, float criticalBelow) {
        super(start, difficulty, seed, subject, tool, inputs, heading, sub, perfectAt, criticalBelow, 0xFFC08048);
        for (ItemStack in : inputs) {
            if (!in.isEmpty() && foods.size() < 3) {
                foods.add(in);
            }
        }
        if (foods.isEmpty()) {
            foods.add(subject.isEmpty() ? new ItemStack(Items.CARROT) : subject);
        }
        while (foods.size() < 3) {
            foods.add(foods.get(foods.size() - 1));
        }
        this.marksEach = 4 + (int) Math.round(difficulty * 1.5);
        this.spacing = (float) Mth.clamp(30 / Math.sqrt(difficulty), 18, 34);
        this.speed = (float) (62 * Math.sqrt(difficulty));
        this.maxErrors = difficulty >= 1.3 ? 4 : 5;
        this.marksTotal = marksEach * foods.size();
        this.x = start();
    }

    /** Where a food starts: its first mark a little right of the blade. */
    private float start() {
        return KNIFE_X + 60;
    }

    /** The place of mark {@code i} of the food now (its first mark at {@code x}). */
    private float markAt(int i) {
        return x + i * spacing;
    }

    /** Where the fingers are: just behind its last mark. */
    private float hand() {
        return x + (marksEach - 1) * spacing + 14;
    }

    @Override
    protected List<Control> controls() {
        return List.of(control("click_space", "simple.chop.ctl"));
    }

    @Override
    protected float liveScore() {
        return score / marksTotal;
    }

    @Override
    protected void update(float dt) {
        if (food >= foods.size()) {
            return;
        }
        x -= speed * dt;
        chop = Math.max(0, chop - dt * 6);
        // A mark let by the blade: a slice spoilt
        while (mark < marksEach && markAt(mark) < KNIFE_X - NEAR * 1.5f) {
            mark++;
            errors++;
            flash(tr("simple.miss"), BAD);
        }
        if (hand() < KNIFE_X - 30) {
            // This one is done: the next comes on the board
            food++;
            mark = 0;
            cuts.clear();
            x = start();
        }
        if (errors >= maxErrors) {
            finish(liveScore(), true, tr("simple.chop.spoilt"));
        } else if (food >= foods.size()) {
            finish(liveScore(), false, null);
        }
    }

    private void cut() {
        if (food >= foods.size() || !playing()) {
            return;
        }
        chop = 1;
        sound(SoundEvents.SHEEP_SHEAR, 1.4f + random.nextFloat() * .2f, .5f);
        if (Math.abs(hand() - KNIFE_X) < 9) {
            errors += 2;
            flash(tr("simple.chop.finger"), BAD);
            sound(SoundEvents.PLAYER_HURT, 1.2f, .5f);
            return;
        }
        if (mark >= marksEach) {
            return;
        }
        float d = Math.abs(markAt(mark) - KNIFE_X);
        if (d <= NEAR * 1.5f) {
            float q = d <= NEAR * .35f ? 1 : 1 - (d - NEAR * .35f) / (NEAR * 1.15f) * .6f;
            score += q;
            flash(tr(q > .9f ? "simple.perfect" : "simple.good"), q > .9f ? PERFECT : GOOD);
            cuts.add((float) mark);
            mark++;
        } else {
            errors++;
            flash(tr("simple.chop.crooked"), BAD);
        }
    }

    @Override
    protected void onMouseDown(double mx, double my, int button) {
        if (button == 0) {
            cut();
        }
    }

    @Override
    protected void onKeyDown(int key) {
        if (key == GLFW.GLFW_KEY_SPACE) {
            cut();
        }
    }

    @Override
    protected Component how() {
        return tr("simple.chop.how");
    }

    @Override
    protected int game() {
        return 9;
    }

    /** The food's colour on the board (by what it is), else a fresh green. */
    private static int colour(ItemStack s) {
        String id = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
        if (id.contains("carrot")) {
            return 0xFFF08A24;
        }
        if (id.contains("beetroot")) {
            return 0xFF9A1E34;
        }
        if (id.contains("potato")) {
            return 0xFFD8B872;
        }
        if (id.contains("beef") || id.contains("mutton") || id.contains("porkchop") || id.contains("rabbit")) {
            return 0xFFC8505A;
        }
        if (id.contains("chicken") || id.contains("cod") || id.contains("salmon")) {
            return 0xFFF0C8B0;
        }
        if (id.contains("mushroom")) {
            return 0xFFB08A6A;
        }
        if (id.contains("bread") || id.contains("wheat")) {
            return 0xFFD8A050;
        }
        return 0xFF6EBE4A;
    }

    @Override
    protected void drawGame(GuiGraphics g, float mx, float my) {
        // The board, on its plank
        PixelScene.tiles(g, "block/stripped_oak_log", AX0 + 30, BOARD_Y, AX1 - 30, BOARD_Y + 14, 14, 1f);
        if (food < foods.size()) {
            ItemStack f = foods.get(food);
            int c = colour(f);
            float end = x + (marksEach - 1) * spacing + 6;
            // The food lying along the board, cut where it was (its slices fall a little apart)
            float from = x - 10;
            for (int i = 0; i <= marksEach; i++) {
                float a = i == 0 ? from : markAt(i - 1), b = i == marksEach ? end : markAt(i);
                boolean sliced = i > 0 && cuts.contains((float) (i - 1));
                float gap = sliced ? 2 : 0;
                Draw.pill(g, a + gap, BOARD_Y - THICK, Math.max(a + gap + 2, b - .5f), BOARD_Y, c);
                Draw.rect(g, a + gap + 2, BOARD_Y - THICK + 2, Math.max(a + gap + 3, b - 2), BOARD_Y - THICK + 4, Draw.lerp(c, 0xFFFFFFFF, .3f));
            }
            // Its marks: those to cut, the next lit
            for (int i = mark; i < marksEach; i++) {
                float mxk = markAt(i);
                Draw.rect(g, mxk - .5f, BOARD_Y - THICK - 6, mxk + .5f, BOARD_Y + 2, i == mark ? PERFECT : 0xC0FFFFFF);
            }
            // The fingers pushing it
            float hx = hand();
            Draw.pill(g, hx - 2, BOARD_Y - 10, hx + 30, BOARD_Y - 2, 0xFFE8B898);
            for (int k = 0; k < 3; k++) {
                Draw.pill(g, hx - 6 + k * 2, BOARD_Y - 15 + k * 4, hx + 12, BOARD_Y - 12 + k * 4, 0xFFF0C4A4);
            }
            Draw.itemAt(g, f, AX0 + 26, AY0 + 44, 16);
        }
        // The knife, lifted, coming down on a cut; the line it falls along
        Draw.rect(g, KNIFE_X - .5f, AY0 + 40, KNIFE_X + .5f, BOARD_Y - THICK - 8, 0x60FFFFFF);
        ItemStack knife = tool.isEmpty() ? new ItemStack(Items.IRON_SWORD) : tool;
        float lift = 26 * (1 - chop);
        Draw.itemRotated(g, knife, KNIFE_X + 6, BOARD_Y - THICK - 14 - lift, 1.6f, 135);
        platedLeft(g, tr("simple.chop.count", Math.min(food + 1, foods.size()), foods.size()), AX0 + 44, AY0 + 40, TEXT, .9f);
        Component err = tr("simple.errors", errors, maxErrors);
        platedLeft(g, err, AX1 - 10 - Draw.width(err, .9f), AY0 + 40, errors > 0 ? BAD : TEXT, .9f);
        Draw.itemAt(g, subject, AX1 - 40, AY1 - 46, 18);
    }
}
