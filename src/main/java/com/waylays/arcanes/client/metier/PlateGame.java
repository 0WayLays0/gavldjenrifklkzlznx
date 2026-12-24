package com.waylays.arcanes.client.metier;

import com.waylays.arcanes.metier.MetierNet;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Cooking, "dressage": a bare board, the ingredients to its left, the order's ticket to its right. The ticket shows what
 * goes on the board, in order, then is turned over; the ingredients are then taken one after another in that order, and
 * the plate is dressed on the board as they are. A wrong one is sent back (the ticket shows again a moment). Three
 * orders, each longer than the last. Harder: longer orders, less time.
 */
public class PlateGame extends MinigameScreen {
    private static final int SLOTS = 8, ORDERS = 3, ERRORS = 5;
    private static final float SX = 26, SY = 92, SLOT = 27, BX0 = 104, BX1 = 304, BY0 = 88, BY1 = 200, TX0 = 326, TX1 = 392, TY0 = 84;
    private static final Item[] LARDER = {Items.COOKED_BEEF, Items.BAKED_POTATO, Items.CARROT, Items.BREAD, Items.COOKED_SALMON, Items.BEETROOT,
            Items.SWEET_BERRIES, Items.APPLE, Items.PUMPKIN_PIE, Items.DRIED_KELP, Items.BROWN_MUSHROOM, Items.EGG, Items.COOKED_CHICKEN, Items.MELON_SLICE};
    /** Where each ingredient goes on the board, from its middle: a plate dressed round its first piece. */
    private static final float[][] PLACES = {{0, 4, 40}, {-42, -14, 28}, {42, -14, 28}, {-30, 32, 24}, {30, 32, 24}, {0, -36, 24}, {-64, 20, 20}};

    private final List<ItemStack> own = new ArrayList<>();
    private final List<ItemStack> shelf = new ArrayList<>(), order = new ArrayList<>();
    private final List<float[]> flying = new ArrayList<>();
    private final int most;
    private int round = -1, placed, errors, right, asked;
    private float roundAt, shows, seen, answer, wrongAt = -9, between;
    private int wrongSlot = -1;

    public PlateGame(@Nullable MetierNet.Start start, double difficulty, long seed, ItemStack subject, ItemStack tool, List<ItemStack> inputs,
                     Component heading, Component sub, float perfectAt, float criticalBelow) {
        super(start, difficulty, seed, subject, tool, inputs, heading, sub, perfectAt, criticalBelow, 0xFFC8D870);
        for (ItemStack in : inputs) {
            if (!in.isEmpty() && !in.is(Items.BOWL) && own.size() < 5) {
                own.add(in.copyWithCount(1));
            }
        }
        this.most = PLACES.length;
        int sum = 0;
        for (int i = 0; i < ORDERS; i++) {
            sum += length(i);
        }
        this.asked = sum;
        order();
    }

    private int length(int i) {
        return Mth.clamp(2 + i + (int) Math.round(difficulty), 3, most);
    }

    /** The next order: its ingredients (the recipe's own first), and the shelf they are taken from, in no order. */
    private void order() {
        round++;
        placed = 0;
        order.clear();
        shelf.clear();
        flying.clear();
        List<ItemStack> all = new ArrayList<>(own);
        List<Item> larder = new ArrayList<>(List.of(LARDER));
        Collections.shuffle(larder, random);
        for (Item it : larder) {
            if (all.size() < SLOTS && all.stream().noneMatch(s -> s.is(it))) {
                all.add(new ItemStack(it));
            }
        }
        int n = length(round);
        order.addAll(all.subList(0, Math.min(n, all.size())));
        Collections.shuffle(order, random);
        shelf.addAll(all);
        Collections.shuffle(shelf, random);
        roundAt = time;
        shows = (float) ((1.1 + .55 * n) / Math.sqrt(difficulty));
        seen = time + shows;
        answer = (float) ((3 + 1.7 * n) / Math.sqrt(difficulty));
        between = 0;
    }

    @Override
    protected List<Control> controls() {
        return List.of(control("plate", "simple.plate.ctl"));
    }

    @Override
    protected float liveScore() {
        return Mth.clamp((right - errors * .4f) / asked, 0, 1);
    }

    /** Whether the ticket can be read now. */
    private boolean shown() {
        return time < seen;
    }

    @Override
    protected void update(float dt) {
        if (between > 0) {
            between -= dt;
            if (between <= 0) {
                if (round + 1 >= ORDERS) {
                    finish(liveScore(), false, null);
                } else {
                    order();
                }
            }
            return;
        }
        if (errors >= ERRORS) {
            finish(liveScore(), true, tr("simple.plate.sent_back"));
        } else if (time > roundAt + shows + answer) {
            flash(tr("simple.too_slow"), BAD);
            sound(SoundEvents.VILLAGER_NO, 1.1f, .5f);
            between = .9f;
        }
    }

    private void take(int slot) {
        if (slot < 0 || slot >= shelf.size() || between > 0 || time < roundAt + shows || placed >= order.size()) {
            return;
        }
        ItemStack s = shelf.get(slot);
        if (s.isEmpty()) {
            return;
        }
        if (!ItemStack.isSameItemSameComponents(s, order.get(placed))) {
            errors++;
            wrongAt = time;
            wrongSlot = slot;
            seen = time + .9f;
            flash(tr("simple.plate.wrong"), BAD);
            sound(SoundEvents.VILLAGER_NO, 1.2f, .5f);
            return;
        }
        flying.add(new float[] {SX + slot % 2 * SLOT + SLOT / 2, SY + slot / 2 * SLOT + SLOT / 2, time});
        shelf.set(slot, ItemStack.EMPTY);
        placed++;
        right++;
        sound(SoundEvents.ITEM_FRAME_ADD_ITEM, 1 + placed * .1f, .8f);
        if (placed >= order.size()) {
            flash(tr("simple.plate.served"), PERFECT);
            sound(SoundEvents.NOTE_BLOCK_BELL.value(), 1.4f, .6f);
            between = 1.1f;
        }
    }

    private int slotAt(double mx, double my) {
        int cx = (int) Math.floor((mx - SX) / SLOT), cy = (int) Math.floor((my - SY) / SLOT);
        return cx >= 0 && cx < 2 && cy >= 0 && cy < SLOTS / 2 ? cy * 2 + cx : -1;
    }

    @Override
    protected void onMouseDown(double mx, double my, int button) {
        if (button == 0) {
            take(slotAt(mx, my));
        }
    }

    @Override
    protected void onKeyDown(int key) {
        if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_8) {
            take(key - GLFW.GLFW_KEY_1);
        } else if (key >= GLFW.GLFW_KEY_KP_1 && key <= GLFW.GLFW_KEY_KP_8) {
            take(key - GLFW.GLFW_KEY_KP_1);
        }
    }

    @Override
    protected void demo() {
        roundAt = time - shows - .1f;
        seen = time + .5f;
        for (int i = 0; i < 2; i++) {
            for (int slot = 0; slot < shelf.size(); slot++) {
                if (ItemStack.isSameItem(shelf.get(slot), order.get(placed))) {
                    take(slot);
                    break;
                }
            }
        }
    }

    @Override
    protected Component how() {
        return tr(time < roundAt + shows ? "simple.plate.look" : "simple.plate.how");
    }

    @Override
    protected int game() {
        return 9;
    }

    @Override
    protected void drawGame(GuiGraphics g, float mx, float my) {
        boolean reading = time < roundAt + shows;
        // The ingredients, in the game's own slots, on a shelf of spruce
        McArt.board(g, "block/spruce_planks", "block/dark_oak_planks", SX - 5, SY - 5, SX + 2 * SLOT + 5, SY + 4 * SLOT + 5);
        // The board, with nothing on it
        McArt.board(g, "block/stripped_birch_log", "block/dark_oak_planks", BX0, BY0, BX1, BY1);
        Draw.rect(g, BX1 - 14, (BY0 + BY1) / 2 - 7, BX1 - 5, (BY0 + BY1) / 2 + 7, 0xFF2A1A0E);
        // The ticket: paper pinned to a plank
        int n = order.size();
        float th = Math.max(74, 14 + n * 14), flip = shown() ? 1 : 0;
        Draw.rect(g, TX0 + 2, TY0 + 3, TX1 + 3, TY0 + th + 3, 0x70000000);
        Draw.rect(g, TX0, TY0, TX1, TY0 + th, flip > 0 ? 0xFFF2E6C8 : 0xFFD8C8A0);
        for (float y = TY0 + 4; y < TY0 + th - 2; y += 6) {
            Draw.rect(g, TX0 + 2, y, TX1 - 2, y + 1, 0x18806040);
        }
        Draw.rect(g, TX0, TY0, TX1, TY0 + 1, 0x90FFFFFF);
        Draw.rect(g, TX0, TY0 + th - 1, TX1, TY0 + th, 0x60604020);
        Draw.rect(g, (TX0 + TX1) / 2 - 2, TY0 - 3, (TX0 + TX1) / 2 + 2, TY0 + 1, 0xFFB03030);
        if (flip > 0) {
            for (int i = 0; i < n; i++) {
                float y = TY0 + 14 + i * 14;
                Draw.text(g, Component.literal(i + 1 + "."), TX0 + 8, y - 3, 0xFF5A3A1A, .9f);
                Draw.itemAt(g, order.get(i), TX0 + 34, y, 13);
                if (i < placed) {
                    Draw.text(g, Component.literal("✔"), TX0 + 50, y - 3, 0xFF3A8A3A, .9f);
                }
            }
        } else {
            centered(g, Component.literal("?"), (TX0 + TX1) / 2, TY0 + th / 2 - 11, 0xFFA08050, 2.4f);
        }
        // The slots and what is in them
        int over = reading || between > 0 ? -1 : slotAt(mx, my);
        for (int i = 0; i < SLOTS; i++) {
            float x = SX + i % 2 * SLOT + 1, y = SY + i / 2 * SLOT + 1, s = SLOT - 2;
            Draw.rect(g, x, y, x + s, y + s, 0xFF373737);
            Draw.rect(g, x + 1, y + 1, x + s, y + s, 0xFFFFFFFF);
            Draw.rect(g, x + 1, y + 1, x + s - 1, y + s - 1, i == over ? 0xFFC8C8C8 : reading ? 0xFF5E5E5E : 0xFF8B8B8B);
            boolean wrong = i == wrongSlot && time - wrongAt < .5f;
            if (wrong) {
                Draw.rect(g, x + 1, y + 1, x + s - 1, y + s - 1, 0xC0C03030);
            }
            if (i < shelf.size() && !shelf.get(i).isEmpty()) {
                Draw.itemAt(g, shelf.get(i), x + s / 2 + (wrong ? Mth.sin(time * 60) * 2 : 0), y + s / 2, i == over ? 21 : 18);
            }
        }
        // The plate being dressed: each piece flies from its slot to its place, and settles there
        float cx = (BX0 + BX1) / 2, cy = (BY0 + BY1) / 2;
        for (int i = 0; i < flying.size(); i++) {
            float[] f = flying.get(i), to = PLACES[Math.min(i, PLACES.length - 1)];
            float t = Draw.ease((time - f[2]) / .28f), x = Mth.lerp(t, f[0], cx + to[0]), y = Mth.lerp(t, f[1], cy + to[1]) - Mth.sin(t * Mth.PI) * 26;
            float size = Mth.lerp(t, 18, to[2]) * (t < 1 ? 1 : 1 + .16f * Math.max(0, 1 - (time - f[2] - .28f) * 5));
            Draw.rect(g, cx + to[0] - size * .4f, cy + to[1] + size * .3f, cx + to[0] + size * .4f, cy + to[1] + size * .42f, Draw.argb((int) (90 * t), 0));
            Draw.itemAt(g, order.get(i), x, y, size);
        }
        // The time for this order, and where one is
        float left = reading ? 1 : 1 - (time - roundAt - shows) / answer;
        bar(g, BX0, 74, BX1, 78, left, reading ? 0xFF8FD4FF : left < .25f ? BAD : 0xFFE0B050);
        plated(g, tr("simple.plate.count", placed, n), cx, BY1 - 11, TEXT, .9f);
        platedLeft(g, tr("simple.plate.order", round + 1, ORDERS), AX0 + 10, AY0 + 28, TEXT, .85f);
        plated(g, tr("simple.errors", errors, ERRORS), 360, AY0 + 28, errors >= ERRORS - 2 ? BAD : TEXT, .85f);
    }
}
