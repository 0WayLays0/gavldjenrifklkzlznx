package com.waylays.arcanes.rp.sheet.client;

import com.waylays.arcanes.rp.sheet.Fiches;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.UUID;

/**
 * A character's sheet, "Avantages des Rolls": the common line on top, then three columns, the rolls of crafts, of
 * skills and of magic, each line with its points. Opened by /arcanes ficheedit, each line has a +1 and a -1 for the game
 * master (each press is kept by the server at once, and the sheet shows what it kept); opened by /fiche, it only shows.
 */
public class FicheScreen extends Screen {
    private static final int PAD = 8, GAP = 4, ROW_H = 15, ROWS_Y = 88, H = 202;
    private static final int BG = 0xF2141210, HEAD = 0xFF221D18, LINE = 0xFF3A3028, GOLD = 0xFFE8B86A, TEXT = 0xFFEEE6DA, DIM = 0xFF9A8E80;
    private static final int RED = 0xFFE0705A, GREEN = 0xFF8CD47A, STRIPE = 0x18FFFFFF;

    private final UUID id;
    private final boolean edit;
    private String who;
    private int[] values;
    private int x0, y0, colW, w;

    private FicheScreen(Fiches.Show sheet) {
        super(Component.translatable("rp.arcanes_oublies.fiche.title"));
        this.id = sheet.id();
        this.edit = sheet.edit();
        this.who = sheet.who();
        this.values = sheet.values().clone();
    }

    /** A sheet from the server: opened, or (the same one already open) its points brought up to date. */
    public static void show(Fiches.Show sheet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof FicheScreen open && open.id.equals(sheet.id()) && (sheet.refresh() || open.edit == sheet.edit())) {
            open.who = sheet.who();
            open.values = sheet.values().clone();
            return;
        }
        if (!sheet.refresh()) {
            mc.setScreen(new FicheScreen(sheet));
        }
    }

    /** Whether it has the game master's buttons. */
    public boolean editing() {
        return edit;
    }

    /** The points shown on the line {@code stat}. */
    public int value(int stat) {
        return values[stat];
    }

    /** A game master's press: {@code delta} on the line {@code stat}, sent to the server (which answers with the sheet). */
    public void press(int stat, int delta) {
        if (edit) {
            PacketDistributor.sendToServer(new Fiches.Change(id, stat, delta));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---------------------------------------------------------------- layout

    /** Where the column {@code c} (0 to 2) starts; the common line stands alone, in the middle. */
    private int columnX(int c) {
        return x0 + PAD + c * (colW + GAP);
    }

    private int commonX() {
        return x0 + (w - colW) / 2;
    }

    private static final int COMMON_Y = 44;

    /** Where the line {@code stat} lies: its column's left and its top. */
    private int[] place(int stat) {
        if (stat == 0) {
            return new int[] {commonX(), y0 + COMMON_Y};
        }
        for (int s = 0; s < Fiches.SECTIONS.length; s++) {
            if (stat < Fiches.SECTION_START[s + 1]) {
                return new int[] {columnX(s), y0 + ROWS_Y + (stat - Fiches.SECTION_START[s]) * ROW_H};
            }
        }
        throw new IllegalArgumentException("no line " + stat);
    }

    // The parts of a line, from its column's left: the name, +1, -1, then the points (right-aligned); narrow buttons,
    // so that the longest names (Régénération) still fit in a window as small as 1280 by 720
    private static final int BUTTON_W = 15;

    private int valueRight() {
        return colW - 4;
    }

    private int minusX() {
        return valueRight() - 22 - BUTTON_W;
    }

    private int plusX() {
        return minusX() - 1 - BUTTON_W;
    }

    private int labelWidth() {
        return (edit ? plusX() - 2 : valueRight() - 26) - 5;
    }

    @Override
    protected void init() {
        colW = Mth.clamp((width - 2 * PAD - 2 * GAP - 4) / 3, 110, 146);
        w = 2 * PAD + 3 * colW + 2 * GAP;
        x0 = Math.max(4, (width - w) / 2);
        y0 = Math.max(4, (height - H) / 2);
        clearWidgets();
        if (!edit) {
            return;
        }
        for (int i = 0; i < Fiches.STATS.length; i++) {
            int stat = i;
            int[] at = place(i);
            addRenderableWidget(new Flat(at[0] + plusX(), at[1] + 1, BUTTON_W, 13, Component.literal("+1"), b -> press(stat, 1), GREEN));
            addRenderableWidget(new Flat(at[0] + minusX(), at[1] + 1, BUTTON_W, 13, Component.literal("-1"), b -> press(stat, -1), RED));
        }
    }

    private final class Flat extends Button {
        private final int accent;

        Flat(int x, int y, int w, int h, Component msg, OnPress press, int accent) {
            super(x, y, w, h, msg, press, DEFAULT_NARRATION);
            this.accent = accent;
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            boolean hover = isHoveredOrFocused() && active;
            g.fill(getX(), getY(), getX() + width, getY() + height, hover ? accent : LINE);
            g.fillGradient(getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1, hover ? 0xFF3A3028 : 0xFF2A231C, hover ? 0xFF2C241C : 0xFF1C1712);
            g.drawCenteredString(font, getMessage(), getX() + width / 2, getY() + (height - 8) / 2, hover ? 0xFFFFFFFF : accent);
        }
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fillGradient(0, 0, width, height, 0x90000000, 0xB8000000);
    }

    /** "+3", "-2" or "0", in green, red or gray. */
    private void points(GuiGraphics g, int v, int right, int y) {
        String s = v > 0 ? "+" + v : String.valueOf(v);
        g.drawString(font, s, right - font.width(s), y, v > 0 ? GREEN : v < 0 ? RED : DIM, false);
    }

    private void line(GuiGraphics g, int stat, int x, int y, boolean stripe) {
        if (stripe) {
            g.fill(x, y, x + colW, y + ROW_H, STRIPE);
        }
        String name = font.plainSubstrByWidth(Component.translatable("rp.arcanes_oublies.fiche.stat." + Fiches.STATS[stat]).getString(), labelWidth());
        g.drawString(font, name, x + 5, y + 4, TEXT, false);
        points(g, values[stat], x + valueRight(), y + 4);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g, mx, my, pt);
        // The panel and its head
        g.fill(x0 - 1, y0 - 1, x0 + w + 1, y0 + H + 1, 0xFF5A4630);
        g.fill(x0, y0, x0 + w, y0 + H, BG);
        g.fillGradient(x0, y0, x0 + w, y0 + 22, HEAD, BG);
        g.fill(x0, y0 + 22, x0 + w, y0 + 23, LINE);
        g.drawCenteredString(font, title, x0 + w / 2, y0 + 7, GOLD);
        g.drawCenteredString(font, Component.literal(font.plainSubstrByWidth(who, w - 16)), x0 + w / 2, y0 + 29, DIM);
        // The common line, alone in its frame
        int cx = commonX(), cy = y0 + COMMON_Y;
        g.fill(cx - 1, cy - 1, cx + colW + 1, cy + ROW_H + 1, 0xFF5A4630);
        g.fill(cx, cy, cx + colW, cy + ROW_H, 0xFF1C1712);
        line(g, 0, cx, cy, false);
        g.fill(x0 + PAD, y0 + 66, x0 + w - PAD, y0 + 67, LINE);
        // The three columns
        for (int s = 0; s < Fiches.SECTIONS.length; s++) {
            int x = columnX(s);
            g.drawCenteredString(font, Component.translatable("rp.arcanes_oublies.fiche.section." + Fiches.SECTIONS[s]), x + colW / 2, y0 + 72, GOLD);
            g.fill(x + 4, y0 + 83, x + colW - 4, y0 + 84, LINE);
            for (int i = Fiches.SECTION_START[s]; i < Fiches.SECTION_START[s + 1]; i++) {
                int row = i - Fiches.SECTION_START[s];
                line(g, i, x, y0 + ROWS_Y + row * ROW_H, row % 2 == 1);
            }
        }
        super.render(g, mx, my, pt);
    }
}
