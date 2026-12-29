package com.waylays.arcanes.rp.medical.client;

import com.waylays.arcanes.rp.medical.Consequences;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * The items that heal each kind of consequence, for the game masters: the kinds down the left (with how many items
 * heal each), the chosen kind's items on the right as slots (an item's tooltip on hover, a click takes it away), and
 * "+ Ajouter l'objet en main", which adds the item held exactly as it is made (renamed, given lore or stats by /arcanes arme or
 * ItemEdit: only that one heals, not every item of its kind).
 */
public class CureScreen extends Screen {
    private static final int BG = 0xF2141210, HEAD = 0xFF221D18, LINE = 0xFF3A3028, EDGE = 0xFF5A4630, GOLD = 0xFFE8B86A, TEXT = 0xFFEEE6DA,
            DIM = 0xFF9A8E80, RED = 0xFFE0705A;
    private static final int PAD = 10, LIST_W = 150, SLOT = 22, SLOTS_PER_ROW = 9, TOP = 36;

    private List<List<ItemStack>> cures;
    private int chosen;
    /** The height of a kind's line, as the window has room for. */
    private int row = 20;
    private int x0, y0, w, h;

    private CureScreen(Consequences.Cures c) {
        super(Component.translatable("rp.arcanes_oublies.consequence.cures_title"));
        this.cures = copy(c.cures());
    }

    private static List<List<ItemStack>> copy(List<List<ItemStack>> in) {
        List<List<ItemStack>> out = new ArrayList<>();
        for (List<ItemStack> l : in) {
            out.add(new ArrayList<>(l));
        }
        return out;
    }

    /** From the server: the screen opened, or (already open) brought up to date. */
    public static void show(Consequences.Cures c) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof CureScreen open) {
            open.cures = copy(c.cures());
            return;
        }
        if (!c.refresh()) {
            mc.setScreen(new CureScreen(c));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** How many items heal the kind {@code kind}, as the screen shows it. */
    public int count(int kind) {
        return kind < cures.size() ? cures.get(kind).size() : 0;
    }

    private List<ItemStack> items() {
        return chosen < cures.size() ? cures.get(chosen) : List.of();
    }

    private int rightX() {
        return x0 + PAD + LIST_W + 12;
    }

    private int slotsY() {
        return y0 + TOP + 14;
    }

    @Override
    protected void init() {
        w = Mth.clamp(width - 20, 380, 400);
        row = Mth.clamp((height - 8 - TOP - 16) / Consequences.Kind.values().length, 14, 20);
        h = TOP + Consequences.Kind.values().length * row + 16;
        x0 = (width - w) / 2;
        y0 = Math.max(4, (height - h) / 2);
        clearWidgets();
        addRenderableWidget(Button.builder(Component.translatable("rp.arcanes_oublies.consequence.cure_add"),
                b -> PacketDistributor.sendToServer(new Consequences.CureEdit(chosen, true, -1))).bounds(rightX(), y0 + h - 26, x0 + w - PAD - rightX() - 26, 20).build());
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) {
            return true;
        }
        if (button != 0) {
            return false;
        }
        for (int k = 0; k < Consequences.Kind.values().length; k++) {
            int y = y0 + TOP + k * row;
            if (mx >= x0 + PAD && mx < x0 + PAD + LIST_W && my >= y && my < y + row - 2) {
                chosen = k;
                return true;
            }
        }
        int i = slotAt(mx, my);
        if (i >= 0) {
            PacketDistributor.sendToServer(new Consequences.CureEdit(chosen, false, i));
            return true;
        }
        return false;
    }

    private int slotAt(double mx, double my) {
        List<ItemStack> items = items();
        for (int i = 0; i < items.size(); i++) {
            int sx = rightX() + (i % SLOTS_PER_ROW) * SLOT, sy = slotsY() + (i / SLOTS_PER_ROW) * SLOT;
            if (mx >= sx && mx < sx + SLOT - 2 && my >= sy && my < sy + SLOT - 2) {
                return i;
            }
        }
        return -1;
    }

    /** {@code text} wrapped to {@code room} at {@code scale}, from x, y; where the next line would start. */
    private int small(GuiGraphics g, String text, int x, int y, int room, float scale, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        int ly = 0;
        for (FormattedCharSequence line : font.split(FormattedText.of(text), (int) (room / scale))) {
            g.drawString(font, line, 0, ly, color, false);
            ly += 9;
        }
        g.pose().popPose();
        return y + Math.round(ly * scale);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fillGradient(0, 0, width, height, 0x90000000, 0xB8000000);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g, mx, my, pt);
        g.fill(x0 - 1, y0 - 1, x0 + w + 1, y0 + h + 1, EDGE);
        g.fill(x0, y0, x0 + w, y0 + h, BG);
        g.fillGradient(x0, y0, x0 + w, y0 + 26, HEAD, BG);
        g.drawCenteredString(font, title, x0 + w / 2, y0 + 9, GOLD);
        // The kinds, down the left
        for (int k = 0; k < Consequences.Kind.values().length; k++) {
            Consequences.Kind kind = Consequences.Kind.of(k);
            int y = y0 + TOP + k * row, color = 0xFF000000 | kind.color, ty = y + (row - 2 - 8) / 2;
            boolean on = k == chosen, over = mx >= x0 + PAD && mx < x0 + PAD + LIST_W && my >= y && my < y + row - 2;
            g.fill(x0 + PAD, y, x0 + PAD + LIST_W, y + row - 2, on ? (color & 0x00FFFFFF) | 0x40000000 : over ? 0x18FFFFFF : 0);
            g.fill(x0 + PAD, y, x0 + PAD + 3, y + row - 2, color);
            g.drawString(font, Component.translatable(kind.key()), x0 + PAD + 8, ty, on ? 0xFFFFFFFF : TEXT, false);
            int n = k < cures.size() ? cures.get(k).size() : 0;
            String count = String.valueOf(n);
            g.drawString(font, count, x0 + PAD + LIST_W - 6 - font.width(count), ty, n == 0 ? RED : GOLD, false);
        }
        g.fill(rightX() - 7, y0 + TOP - 2, rightX() - 6, y0 + h - 6, LINE);
        // The chosen kind's healing items
        Consequences.Kind kind = Consequences.Kind.of(chosen);
        g.drawString(font, Component.translatable("rp.arcanes_oublies.consequence.cures_for", Component.translatable(kind.key())), rightX(), y0 + TOP + 1,
                0xFF000000 | kind.color, false);
        List<ItemStack> items = items();
        ItemStack hovered = ItemStack.EMPTY;
        for (int i = 0; i < SLOTS_PER_ROW * 3; i++) {
            int sx = rightX() + (i % SLOTS_PER_ROW) * SLOT, sy = slotsY() + (i / SLOTS_PER_ROW) * SLOT;
            g.fill(sx, sy, sx + SLOT - 2, sy + SLOT - 2, 0xFF373737);
            g.fill(sx + 1, sy + 1, sx + SLOT - 2, sy + SLOT - 2, 0xFFFFFFFF);
            g.fill(sx + 1, sy + 1, sx + SLOT - 3, sy + SLOT - 3, 0xFF8B8B8B);
            if (i < items.size()) {
                g.renderItem(items.get(i), sx + 2, sy + 2);
                if (mx >= sx && mx < sx + SLOT - 2 && my >= sy && my < sy + SLOT - 2) {
                    g.fill(sx + 1, sy + 1, sx + SLOT - 3, sy + SLOT - 3, 0x80FFFFFF);
                    hovered = items.get(i);
                }
            }
        }
        // Under the slots, small and wrapped: that none heals it yet, and how it works
        int room = x0 + w - PAD - rightX(), ty = slotsY() + 3 * SLOT + 2;
        if (items.isEmpty()) {
            ty = small(g, Component.translatable("rp.arcanes_oublies.consequence.cures_none").getString(), rightX(), ty, room, .8f, RED) + 3;
        }
        small(g, Component.translatable("rp.arcanes_oublies.consequence.cures_help").getString(), rightX(), ty, room, .75f, DIM);
        // The item held, next to the button that adds it
        ItemStack held = minecraft == null || minecraft.player == null ? ItemStack.EMPTY : minecraft.player.getMainHandItem();
        g.renderItem(held, x0 + w - PAD - 20, y0 + h - 24);
        super.render(g, mx, my, pt);
        if (!hovered.isEmpty()) {
            List<Component> tip = new ArrayList<>(Screen.getTooltipFromItem(minecraft, hovered));
            tip.add(Component.translatable("rp.arcanes_oublies.consequence.cure_remove").withColor(RED & 0xFFFFFF));
            g.renderComponentTooltip(font, tip, mx, my);
        } else if (!held.isEmpty() && mx >= x0 + w - PAD - 20 && mx < x0 + w - PAD - 4 && my >= y0 + h - 24 && my < y0 + h - 8) {
            g.renderTooltip(font, held, mx, my);
        }
    }
}
