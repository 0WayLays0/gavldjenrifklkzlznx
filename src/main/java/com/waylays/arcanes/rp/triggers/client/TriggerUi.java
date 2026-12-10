package com.waylays.arcanes.rp.triggers.client;

import com.waylays.arcanes.rp.triggers.TriggerActions;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * What the triggers' screens share: a dark panel in the middle of the screen (as wide as fits, up to {@link #MAX_W}),
 * its title, a line at the bottom saying what the server answered (saved, refused...), small buttons with a tip on
 * hover, and a list that scrolls with the mouse wheel. Every text is a translation key under
 * {@link TriggerActions#P}: the game masters' tools are in French.
 */
public abstract class TriggerUi extends Screen {
    public static final int GOLD = 0xFFDEB25C, GOLD_LIGHT = 0xFFFFE6A0, TEXT = 0xFFF2ECFF, DIM = 0xFF9A8FB8, FAINT = 0xFF6A6088;
    public static final int GREEN = 0xFF7EE08A, RED = 0xFFFF7A6E;
    static final int MAX_W = 440, MAX_H = 280;
    static final String P = TriggerActions.P;

    /** The last word from the server, shown at the bottom of whichever triggers' screen is open, for a few seconds. */
    @Nullable
    private static Component status;
    private static boolean statusOk;
    private static long statusUntil;

    /** The panel: left, top, width, height. */
    protected int x0, y0, w, h;
    /** The first row a scrolling list shows. */
    protected int scroll;

    protected TriggerUi(Component title) {
        super(title);
    }

    static net.minecraft.network.chat.MutableComponent t(String key, Object... args) {
        return Component.translatable(P + key, args);
    }

    /** Shows {@code text} at the bottom of the triggers' screen, green if it went well, red if not. */
    public static void status(Component text, boolean ok) {
        status = text;
        statusOk = ok;
        statusUntil = System.currentTimeMillis() + 5000;
    }

    @Override
    protected void init() {
        w = Math.min(MAX_W, width - 12);
        h = Math.min(MAX_H, height - 12);
        x0 = (width - w) / 2;
        y0 = (height - h) / 2;
    }

    /** The server sent something new (the zones, the music files): the screen is built again with it. */
    public void refresh() {
        rebuildWidgets();
    }

    protected Button button(Component label, int x, int y, int bw, int bh, Runnable press, @Nullable Component tip) {
        Button b = Button.builder(label, btn -> press.run()).bounds(x, y, bw, bh).build();
        if (tip != null) {
            b.setTooltip(Tooltip.create(tip));
        }
        return addRenderableWidget(b);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partialTick) {
        super.renderBackground(g, mx, my, partialTick);
        g.fill(x0, y0, x0 + w, y0 + h, 0xE0181024);
        g.renderOutline(x0, y0, w, h, 0xA0DEB25C);
        g.fill(x0 + 1, y0 + 18, x0 + w - 1, y0 + 19, 0x50DEB25C);
        g.drawString(font, title, x0 + 8, y0 + 6, GOLD_LIGHT, true);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        super.render(g, mx, my, partialTick);
        if (status != null && System.currentTimeMillis() < statusUntil) {
            int sw = font.width(status) + 12;
            int sx = x0 + (w - sw) / 2, sy = y0 + h + 2;
            if (sy + 12 > height) {
                sy = y0 + h - 30;
            }
            g.fill(sx, sy, sx + sw, sy + 12, 0xD0101018);
            g.renderOutline(sx, sy, sw, 12, statusOk ? 0xC07EE08A : 0xC0FF7A6E);
            g.drawString(font, status, sx + 6, sy + 2, statusOk ? GREEN : RED, false);
        }
    }

    /** {@code s} cut to fit {@code maxWidth} pixels, with "…" if it was. */
    protected String fit(String s, int maxWidth) {
        if (font.width(s) <= maxWidth) {
            return s;
        }
        return font.plainSubstrByWidth(s, Math.max(0, maxWidth - font.width("…"))) + "…";
    }

    /** {@code c} cut to fit, as plain text (for one-line summaries). */
    protected String fit(Component c, int maxWidth) {
        return fit(c.getString(), maxWidth);
    }

    /** Text wrapped to {@code maxWidth}, drawn from (x, y); how far down it went. */
    protected int paragraph(GuiGraphics g, Component text, int x, int y, int maxWidth, int color) {
        List<net.minecraft.util.FormattedCharSequence> lines = font.split(text, maxWidth);
        for (net.minecraft.util.FormattedCharSequence line : lines) {
            g.drawString(font, line, x, y, color, false);
            y += 10;
        }
        return y;
    }

    /** How many rows of {@code rowHeight} fit between {@code top} and {@code bottom}. */
    protected static int rows(int top, int bottom, int rowHeight) {
        return Math.max(1, (bottom - top) / rowHeight);
    }

    /** Scrolls a list of {@code total} rows showing {@code shown} at once, then builds the screen again. */
    protected boolean scrollBy(double amount, int total, int shown) {
        int max = Math.max(0, total - shown);
        int next = Math.max(0, Math.min(max, scroll - (int) Math.signum(amount)));
        if (next != scroll) {
            scroll = next;
            rebuildWidgets();
        }
        return true;
    }

    /** A scroll bar at the right of a list, when it does not all fit. */
    protected void scrollBar(GuiGraphics g, int x, int top, int bottom, int total, int shown) {
        if (total <= shown) {
            return;
        }
        int hgt = bottom - top;
        int knob = Math.max(10, hgt * shown / total);
        int ky = top + (hgt - knob) * scroll / Math.max(1, total - shown);
        g.fill(x, top, x + 2, bottom, 0x30FFFFFF);
        g.fill(x, ky, x + 2, ky + knob, GOLD);
    }

    /** The words of a list of keys, translated: for a tip listing choices. */
    static List<Component> lines(String... keys) {
        List<Component> out = new ArrayList<>();
        for (String k : keys) {
            out.add(t(k));
        }
        return out;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
