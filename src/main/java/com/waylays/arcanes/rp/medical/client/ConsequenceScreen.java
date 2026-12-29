package com.waylays.arcanes.rp.medical.client;

import com.waylays.arcanes.rp.medical.Consequences;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A character's consequences, as a table: each line its kind (in its colour), its note, when and by whom it was given.
 * Opened by /arcanes setconséquence, it has the game masters' tools: a pencil to change a line's note and a cross to take it
 * away, then, below, the ten kinds to choose from, the note to write, and "Ajouter". Opened by /conséquence, it only
 * shows the player's own.
 */
public class ConsequenceScreen extends Screen {
    private static final int BG = 0xF2141210, HEAD = 0xFF221D18, LINE = 0xFF3A3028, EDGE = 0xFF5A4630, GOLD = 0xFFE8B86A, TEXT = 0xFFEEE6DA,
            DIM = 0xFF9A8E80, RED = 0xFFE0705A, STRIPE = 0x14FFFFFF;
    private static final int ROW = 20, PAD = 10, KIND_W = 112, ACTIONS_W = 44, GRID_COLS = 4, CELL_H = 16, HEAD_H = 44;
    private static final int GRID_ROWS = (Consequences.Kind.values().length + GRID_COLS - 1) / GRID_COLS;
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());

    private final UUID id;
    private final boolean edit;
    private String who;
    private List<Consequences.Entry> entries;
    private int x0, y0, w, h, rows, scroll, tableY;
    /** The kind chosen to add (-1: none yet), and the line whose note is being changed (-1: none). */
    private int chosen = -1, editing = -1;
    private EditBox note;
    private Button add, cancel;

    private ConsequenceScreen(Consequences.Person p) {
        super(Component.translatable(p.edit() ? "rp.arcanes_oublies.consequence.title_edit" : "rp.arcanes_oublies.consequence.title"));
        this.id = p.id();
        this.edit = p.edit();
        this.who = p.who();
        this.entries = new ArrayList<>(p.entries());
    }

    /** From the server: the screen opened, or (already open on this character) brought up to date. */
    public static void show(Consequences.Person p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof ConsequenceScreen open && open.id.equals(p.id())) {
            open.who = p.who();
            open.entries = new ArrayList<>(p.entries());
            if (open.editing >= 0 && open.entries.stream().noneMatch(e -> e.id() == open.editing)) {
                open.stopEditing();
            }
            open.scroll = Mth.clamp(open.scroll, 0, Math.max(0, open.entries.size() - open.rows));
            return;
        }
        if (!p.refresh()) {
            mc.setScreen(new ConsequenceScreen(p));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Whether it has the game masters' tools (/arcanes setconséquence), and how many consequences it shows. */
    public boolean editing() {
        return edit;
    }

    public int count() {
        return entries.size();
    }

    // ---------------------------------------------------------------- layout

    private int gridY() {
        return tableY + rows * ROW + 20;
    }

    private int cellW() {
        return (w - 2 * PAD - (GRID_COLS - 1) * 4) / GRID_COLS;
    }

    @Override
    protected void init() {
        w = Mth.clamp(width - 20, 300, 460);
        // As many lines as the window has room for (the game masters' part below them)
        int below = edit ? 20 + GRID_ROWS * (CELL_H + 3) + 4 + 20 + 8 : 22;
        rows = Mth.clamp((height - 8 - HEAD_H - below) / ROW, 2, edit ? 6 : 9);
        h = HEAD_H + rows * ROW + below;
        x0 = (width - w) / 2;
        y0 = Math.max(4, (height - h) / 2);
        tableY = y0 + HEAD_H;
        clearWidgets();
        if (!edit) {
            return;
        }
        int y = gridY() + GRID_ROWS * (CELL_H + 3) + 4;
        String kept = note == null ? "" : note.getValue();
        note = new EditBox(font, x0 + PAD, y, w - 2 * PAD - 150, 18, Component.translatable("rp.arcanes_oublies.consequence.note"));
        note.setMaxLength(Consequences.MAX_NOTE);
        note.setHint(Component.translatable("rp.arcanes_oublies.consequence.note_hint").withColor(DIM & 0xFFFFFF));
        note.setValue(kept);
        addRenderableWidget(note);
        add = addRenderableWidget(Button.builder(Component.empty(), b -> submit()).bounds(x0 + w - PAD - 144, y - 1, 84, 20).build());
        cancel = addRenderableWidget(Button.builder(Component.translatable("rp.arcanes_oublies.consequence.cancel"), b -> stopEditing())
                .bounds(x0 + w - PAD - 56, y - 1, 56, 20).build());
        refreshButtons();
    }

    private void refreshButtons() {
        if (add == null) {
            return;
        }
        add.setMessage(Component.translatable(editing >= 0 ? "rp.arcanes_oublies.consequence.save" : "rp.arcanes_oublies.consequence.add"));
        add.active = editing >= 0 || chosen >= 0;
        cancel.visible = editing >= 0 || chosen >= 0;
    }

    private void stopEditing() {
        editing = -1;
        chosen = -1;
        if (note != null) {
            note.setValue("");
        }
        refreshButtons();
    }

    private void submit() {
        if (editing >= 0) {
            PacketDistributor.sendToServer(new Consequences.Edit(id, Consequences.Edit.NOTE, 0, editing, note.getValue()));
        } else if (chosen >= 0) {
            PacketDistributor.sendToServer(new Consequences.Edit(id, Consequences.Edit.ADD, chosen, 0, note.getValue()));
        }
        stopEditing();
    }

    // ---------------------------------------------------------------- input

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) {
            return true;
        }
        if (!edit || button != 0) {
            return false;
        }
        // A line's pencil or cross
        for (int i = 0; i < rows && scroll + i < entries.size(); i++) {
            Consequences.Entry e = entries.get(scroll + i);
            int y = tableY + i * ROW, bx = x0 + w - PAD - ACTIONS_W;
            if (my >= y + 2 && my < y + ROW - 2) {
                if (mx >= bx && mx < bx + 20) {
                    editing = e.id();
                    chosen = -1;
                    note.setValue(e.note());
                    setFocused(note);
                    note.setFocused(true);
                    refreshButtons();
                    return true;
                }
                if (mx >= bx + 22 && mx < bx + 42) {
                    PacketDistributor.sendToServer(new Consequences.Edit(id, Consequences.Edit.REMOVE, 0, e.id(), ""));
                    return true;
                }
            }
        }
        // A kind to add
        int k = kindAt(mx, my);
        if (k >= 0) {
            chosen = chosen == k ? -1 : k;
            editing = -1;
            refreshButtons();
            return true;
        }
        return false;
    }

    private int kindAt(double mx, double my) {
        int cw = cellW();
        for (int k = 0; k < Consequences.Kind.values().length; k++) {
            int cx = x0 + PAD + (k % GRID_COLS) * (cw + 4), cy = gridY() + (k / GRID_COLS) * (CELL_H + 3);
            if (mx >= cx && mx < cx + cw && my >= cy && my < cy + CELL_H) {
                return k;
            }
        }
        return -1;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (my >= tableY && my < tableY + rows * ROW) {
            scroll = Mth.clamp(scroll - (int) Math.signum(sy), 0, Math.max(0, entries.size() - rows));
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (edit && (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER || key == org.lwjgl.glfw.GLFW.GLFW_KEY_KP_ENTER) && note.isFocused() && add.active) {
            submit();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fillGradient(0, 0, width, height, 0x90000000, 0xB8000000);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g, mx, my, pt);
        g.fill(x0 - 1, y0 - 1, x0 + w + 1, y0 + h + 1, EDGE);
        g.fill(x0, y0, x0 + w, y0 + h, BG);
        g.fillGradient(x0, y0, x0 + w, y0 + 30, HEAD, BG);
        g.drawCenteredString(font, title, x0 + w / 2, y0 + 6, GOLD);
        g.drawCenteredString(font, Component.literal(font.plainSubstrByWidth(who, w - 20)), x0 + w / 2, y0 + 17, DIM);
        // The table's head
        int noteX = x0 + PAD + KIND_W, whenW = 108, noteW = w - 2 * PAD - KIND_W - whenW - (edit ? ACTIONS_W : 0) - 8;
        int whenX = noteX + noteW + 8;
        g.drawString(font, Component.translatable("rp.arcanes_oublies.consequence.col_kind"), x0 + PAD + 6, tableY - 12, GOLD, false);
        g.drawString(font, Component.translatable("rp.arcanes_oublies.consequence.col_note"), noteX, tableY - 12, GOLD, false);
        g.drawString(font, Component.translatable("rp.arcanes_oublies.consequence.col_when"), whenX, tableY - 12, GOLD, false);
        g.fill(x0 + PAD, tableY - 2, x0 + w - PAD, tableY - 1, LINE);
        Component tip = null;
        if (entries.isEmpty()) {
            g.drawCenteredString(font, Component.translatable(edit ? "rp.arcanes_oublies.consequence.none_other" : "rp.arcanes_oublies.consequence.none"),
                    x0 + w / 2, tableY + rows * ROW / 2 - 4, DIM);
        }
        for (int i = 0; i < rows && scroll + i < entries.size(); i++) {
            Consequences.Entry e = entries.get(scroll + i);
            Consequences.Kind kind = Consequences.Kind.of(e.kind());
            int y = tableY + i * ROW;
            boolean mine = e.id() == editing;
            if (mine) {
                g.fill(x0 + PAD, y, x0 + w - PAD, y + ROW, 0x30E8B86A);
            } else if (i % 2 == 1) {
                g.fill(x0 + PAD, y, x0 + w - PAD, y + ROW, STRIPE);
            }
            // Its kind: a bar and the name in its colour
            g.fill(x0 + PAD, y + 3, x0 + PAD + 3, y + ROW - 3, 0xFF000000 | kind.color);
            g.drawString(font, Component.translatable(kind.key()), x0 + PAD + 8, y + 6, 0xFF000000 | kind.color, false);
            // Its note, cut to fit (whole on hover)
            String text = e.note().isEmpty() ? "—" : e.note();
            String cut = font.plainSubstrByWidth(text, noteW);
            if (cut.length() < text.length()) {
                cut = font.plainSubstrByWidth(text, noteW - font.width("…")) + "…";
                if (mx >= noteX && mx < noteX + noteW && my >= y && my < y + ROW) {
                    tip = Component.literal(text);
                }
            }
            g.drawString(font, cut, noteX, y + 6, e.note().isEmpty() ? DIM : TEXT, false);
            // When, and by whom
            g.pose().pushPose();
            g.pose().translate(whenX, y + 2, 0);
            g.pose().scale(.75f, .75f, 1);
            g.drawString(font, WHEN.format(Instant.ofEpochMilli(e.at())), 0, 0, DIM, false);
            g.drawString(font, Component.translatable("rp.arcanes_oublies.consequence.by", e.by()), 0, 11, DIM, false);
            g.pose().popPose();
            if (edit) {
                int bx = x0 + w - PAD - ACTIONS_W;
                button(g, bx, y + 2, "✎", mx, my, GOLD);
                button(g, bx + 22, y + 2, "✕", mx, my, RED);
            }
            g.fill(x0 + PAD, y + ROW - 1, x0 + w - PAD, y + ROW, 0x20FFFFFF);
        }
        if (entries.size() > rows) {
            // Where the list is scrolled to
            int trackH = rows * ROW, barH = Math.max(12, trackH * rows / entries.size());
            int barY = tableY + (trackH - barH) * scroll / Math.max(1, entries.size() - rows);
            g.fill(x0 + w - 5, tableY, x0 + w - 3, tableY + trackH, 0x30FFFFFF);
            g.fill(x0 + w - 5, barY, x0 + w - 3, barY + barH, GOLD);
        }
        if (edit) {
            renderAdding(g, mx, my);
        } else {
            fitted(g, Component.translatable("rp.arcanes_oublies.consequence.hint"), x0 + w / 2, y0 + h - 14, w - 2 * PAD, DIM, true);
        }
        super.render(g, mx, my, pt);
        if (tip != null) {
            g.renderTooltip(font, font.split(tip, 260), mx, my);
        }
    }

    /** The game masters' part: the ten kinds to choose from (or, changing a note, which line). */
    private void renderAdding(GuiGraphics g, int mx, int my) {
        int top = gridY();
        g.fill(x0 + PAD, top - 16, x0 + w - PAD, top - 15, LINE);
        Component head = editing >= 0 ? Component.translatable("rp.arcanes_oublies.consequence.editing")
                : Component.translatable(chosen >= 0 ? "rp.arcanes_oublies.consequence.adding" : "rp.arcanes_oublies.consequence.choose");
        fitted(g, head, x0 + PAD, top - 12, w - 2 * PAD, GOLD, false);
        int cw = cellW();
        int hover = kindAt(mx, my);
        for (int k = 0; k < Consequences.Kind.values().length; k++) {
            Consequences.Kind kind = Consequences.Kind.of(k);
            int cx = x0 + PAD + (k % GRID_COLS) * (cw + 4), cy = top + (k / GRID_COLS) * (CELL_H + 3);
            int color = 0xFF000000 | kind.color;
            boolean on = k == chosen, over = k == hover;
            boolean dim = editing >= 0;
            g.fill(cx - 1, cy - 1, cx + cw + 1, cy + CELL_H + 1, on ? color : over && !dim ? 0xFF8A7458 : EDGE);
            g.fill(cx, cy, cx + cw, cy + CELL_H, on ? (color & 0x00FFFFFF) | 0x50000000 : 0xFF1C1712);
            g.fill(cx, cy, cx + 3, cy + CELL_H, dim ? (color & 0x00FFFFFF) | 0x60000000 : color);
            // The whole name, a little smaller if it is long
            Component name = Component.translatable(kind.key());
            float scale = Math.min(1, (cw - 10f) / Math.max(1, font.width(name)));
            g.pose().pushPose();
            g.pose().translate(cx + 7, cy + 4 + (1 - scale) * 4, 0);
            g.pose().scale(scale, scale, 1);
            g.drawString(font, name, 0, 0, dim ? DIM : on ? 0xFFFFFFFF : TEXT, false);
            g.pose().popPose();
        }
    }

    private void button(GuiGraphics g, int x, int y, String sign, int mx, int my, int accent) {
        boolean over = mx >= x && mx < x + 20 && my >= y && my < y + ROW - 4;
        g.fill(x, y, x + 20, y + ROW - 4, over ? accent : LINE);
        g.fill(x + 1, y + 1, x + 19, y + ROW - 5, over ? 0xFF3A3028 : 0xFF1C1712);
        g.drawCenteredString(font, sign, x + 10, y + 4, over ? 0xFFFFFFFF : accent);
    }

    /** A line of words made smaller if it would not fit {@code room} (centred on x, or from x). */
    private void fitted(GuiGraphics g, Component c, int x, int y, int room, int color, boolean centred) {
        float scale = Math.min(1, room / (float) Math.max(1, font.width(c)));
        g.pose().pushPose();
        g.pose().translate(centred ? x - font.width(c) * scale / 2 : x, y + (1 - scale) * 4, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, c, 0, 0, color, false);
        g.pose().popPose();
    }
}
