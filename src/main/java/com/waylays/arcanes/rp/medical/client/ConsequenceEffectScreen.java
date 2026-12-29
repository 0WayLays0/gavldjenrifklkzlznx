package com.waylays.arcanes.rp.medical.client;

import com.waylays.arcanes.rp.arms.client.Effects;
import com.waylays.arcanes.rp.medical.Consequences;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The effects each kind of consequence puts on the player who carries it, for the game masters
 * ({@code /arcanes seteffetconséquence}): the kinds down the left (with how many effects each gives), the chosen kind's
 * effects on the right (each with its level, its seconds and when it starts; its ✕ takes it away), and under them what
 * adds one: the effect (picked from every effect of the game and of the mods, searched by name), its level, its seconds
 * (0: as long as the consequence is carried; more: once), and how long the consequence is carried before it starts.
 */
public class ConsequenceEffectScreen extends Screen {
    private static final int BG = 0xF2141210, HEAD = 0xFF221D18, LINE = 0xFF3A3028, EDGE = 0xFF5A4630, GOLD = 0xFFE8B86A, TEXT = 0xFFEEE6DA,
            DIM = 0xFF9A8E80, RED = 0xFFE0705A, FIELD = 0xFF0E0C0A;
    private static final int PAD = 10, LIST_W = 150, TOP = 36, ROW = 14, FORM = 86;

    private List<List<Consequences.Effect>> effects;
    private int chosen;
    /** The height of a kind's line, as the window has room for. */
    private int row = 20;
    private int x0, y0, w, h;
    private int scroll;

    /** What the form would add: the effect (null: none picked yet) and its level; the seconds are in their box. */
    private String effect;
    private int level = 1;
    private EditBox seconds, after;
    private Button pickButton, levelDown, levelUp, addButton;

    /** The effect list, open over the rest while an effect is being picked. */
    private boolean picking;
    private EditBox search;
    private List<Effects.Entry> all, shown = new ArrayList<>();
    private int pickScroll;

    private ConsequenceEffectScreen(Consequences.Effects e) {
        super(Component.translatable("rp.arcanes_oublies.consequence.effects_title"));
        this.effects = copy(e.effects());
    }

    private static List<List<Consequences.Effect>> copy(List<List<Consequences.Effect>> in) {
        List<List<Consequences.Effect>> out = new ArrayList<>();
        for (List<Consequences.Effect> l : in) {
            out.add(new ArrayList<>(l));
        }
        return out;
    }

    /** From the server: the screen opened, or (already open) brought up to date. */
    public static void show(Consequences.Effects e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof ConsequenceEffectScreen open) {
            open.effects = copy(e.effects());
            open.scroll = Math.min(open.scroll, Math.max(0, open.list().size() - open.visibleRows()));
            return;
        }
        if (!e.refresh()) {
            mc.setScreen(new ConsequenceEffectScreen(e));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** How many effects the kind {@code kind} gives, as the screen shows it. */
    public int count(int kind) {
        return kind < effects.size() ? effects.get(kind).size() : 0;
    }

    private List<Consequences.Effect> list() {
        return chosen < effects.size() ? effects.get(chosen) : List.of();
    }

    private int rightX() {
        return x0 + PAD + LIST_W + 12;
    }

    private int room() {
        return x0 + w - PAD - rightX();
    }

    private int listY() {
        return y0 + TOP + 14;
    }

    private int formY() {
        return y0 + h - FORM;
    }

    private int visibleRows() {
        return Math.max(1, (formY() - 6 - listY()) / ROW);
    }

    static String roman(int n) {
        String[] r = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return n >= 1 && n <= r.length ? r[n - 1] : String.valueOf(n);
    }

    /** "30 s", "2 min", "3 min 30 s". */
    static String time(int seconds) {
        return seconds < 60 ? seconds + " s" : seconds / 60 + " min" + (seconds % 60 == 0 ? "" : " " + seconds % 60 + " s");
    }

    @Override
    protected void init() {
        w = Mth.clamp(width - 20, 400, 440);
        row = Mth.clamp((height - 8 - TOP - 16) / Consequences.Kind.values().length, 14, 20);
        h = TOP + Consequences.Kind.values().length * row + 16;
        x0 = (width - w) / 2;
        y0 = Math.max(4, (height - h) / 2);
        String typed = seconds == null ? "0" : seconds.getValue(), late = after == null ? "0" : after.getValue();
        clearWidgets();
        int rx = rightX(), fy = formY();
        pickButton = addRenderableWidget(Button.builder(pickLabel(), b -> openPicker()).bounds(rx, fy, room(), 20).build());
        levelDown = addRenderableWidget(Button.builder(Component.literal("-"), b -> level = Math.max(1, level - 1)).bounds(rx, fy + 32, 16, 20).build());
        levelUp = addRenderableWidget(Button.builder(Component.literal("+"), b -> level = Math.min(Consequences.MAX_LEVEL, level + 1))
                .bounds(rx + 60, fy + 32, 16, 20).build());
        // The boxes: how long it lasts, and how long after the consequence is given it starts (their names over them)
        int half = (room() - 82) / 2;
        seconds = new EditBox(font, rx + 84, fy + 34, 40, 16, Component.translatable("rp.arcanes_oublies.consequence.effect_seconds"));
        seconds.setFilter(s -> s.matches("\\d{0,4}"));
        seconds.setValue(typed);
        seconds.setTooltip(Tooltip.create(Component.translatable("rp.arcanes_oublies.consequence.effect_seconds_help")));
        addRenderableWidget(seconds);
        after = new EditBox(font, rx + 84 + half, fy + 34, 40, 16, Component.translatable("rp.arcanes_oublies.consequence.effect_after_box"));
        after.setFilter(s -> s.matches("\\d{0,4}"));
        after.setValue(late);
        after.setTooltip(Tooltip.create(Component.translatable("rp.arcanes_oublies.consequence.effect_after_help")));
        addRenderableWidget(after);
        addButton = addRenderableWidget(Button.builder(Component.translatable("rp.arcanes_oublies.consequence.effect_add"), b -> add())
                .bounds(rx, fy + 58, room(), 20).build());
        if (picking) {
            openPicker();
        }
    }

    private Component pickLabel() {
        return effect == null ? Component.translatable("rp.arcanes_oublies.consequence.effect_pick")
                : Component.translatable("rp.arcanes_oublies.consequence.effect_picked", Effects.name(effect));
    }

    private static int typed(EditBox box, int most) {
        try {
            return Mth.clamp(Integer.parseInt(box.getValue()), 0, most);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void add() {
        if (effect != null) {
            PacketDistributor.sendToServer(new Consequences.EffectEdit(chosen, true, effect, level, typed(seconds, Consequences.MAX_SECONDS),
                    typed(after, Consequences.MAX_AFTER), -1));
        }
    }

    // ---------------------------------------------------------------- the effect list

    private int px() {
        return (width - PICK_W) / 2;
    }

    private int py() {
        return Math.max(4, (height - PICK_H) / 2);
    }

    private static final int PICK_W = 308, PICK_H = 216, PICK_ROW = 18, PICK_LIST_Y = 50;

    private int pickRows() {
        return (PICK_H - PICK_LIST_Y - 8) / PICK_ROW;
    }

    private void openPicker() {
        if (all == null) {
            all = new ArrayList<>();
            for (Effects.Entry e : Effects.all()) {
                // The workshop's own actions are for weapons; here only the effects a player can carry
                if (!e.id().startsWith("*")) {
                    all.add(e);
                }
            }
        }
        picking = true;
        if (search != null) {
            removeWidget(search);
        }
        search = new EditBox(font, px() + 26, py() + 30, 260, 12, Component.empty());
        search.setBordered(false);
        search.setTextColor(TEXT);
        search.setHint(Component.translatable("rp.arcanes_oublies.consequence.effect_search").withColor(DIM));
        search.setResponder(s -> {
            filter(s);
            pickScroll = 0;
        });
        addRenderableWidget(search);
        setFocused(search);
        filter("");
    }

    private void closePicker() {
        picking = false;
        if (search != null) {
            removeWidget(search);
            search = null;
        }
        if (pickButton != null) {
            pickButton.setMessage(pickLabel());
        }
    }

    private void filter(String s) {
        String q = s.toLowerCase(Locale.ROOT).trim();
        shown = new ArrayList<>();
        for (Effects.Entry e : all) {
            if (q.isEmpty() || e.name().getString().toLowerCase(Locale.ROOT).contains(q) || e.id().toLowerCase(Locale.ROOT).contains(q)) {
                shown.add(e);
            }
        }
    }

    // ---------------------------------------------------------------- input

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (picking) {
            if (search != null && search.mouseClicked(mx, my, button)) {
                return true;
            }
            int lx = px() + 8, ly = py() + PICK_LIST_Y;
            if (button == 0 && mx >= lx && mx < lx + PICK_W - 22 && my >= ly && my < ly + pickRows() * PICK_ROW) {
                int i = pickScroll + (int) ((my - ly) / PICK_ROW);
                if (i < shown.size()) {
                    effect = shown.get(i).id();
                    closePicker();
                }
            } else if (mx < px() || mx >= px() + PICK_W || my < py() || my >= py() + PICK_H) {
                closePicker();
            }
            return true;
        }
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
                scroll = 0;
                return true;
            }
        }
        int i = crossAt(mx, my);
        if (i >= 0) {
            PacketDistributor.sendToServer(new Consequences.EffectEdit(chosen, false, "", 1, 0, 0, i));
            return true;
        }
        return false;
    }

    /** The effect whose ✕ is under the mouse, or -1. */
    private int crossAt(double mx, double my) {
        int cx = rightX() + room() - 12;
        if (mx < cx || mx >= cx + 12) {
            return -1;
        }
        List<Consequences.Effect> list = list();
        for (int r = 0; r < visibleRows() && scroll + r < list.size(); r++) {
            int ry = listY() + r * ROW;
            if (my >= ry && my < ry + ROW - 1) {
                return scroll + r;
            }
        }
        return -1;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (picking) {
            pickScroll = Mth.clamp(pickScroll - (int) Math.signum(dy) * 2, 0, Math.max(0, shown.size() - pickRows()));
            return true;
        }
        if (mx >= rightX()) {
            scroll = Mth.clamp(scroll - (int) Math.signum(dy), 0, Math.max(0, list().size() - visibleRows()));
            return true;
        }
        return super.mouseScrolled(mx, my, dx, dy);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (picking && key == GLFW.GLFW_KEY_ESCAPE) {
            closePicker();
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
        g.fillGradient(x0, y0, x0 + w, y0 + 26, HEAD, BG);
        g.drawCenteredString(font, title, x0 + w / 2, y0 + 9, GOLD);
        boolean live = !picking;
        // The kinds, down the left
        for (int k = 0; k < Consequences.Kind.values().length; k++) {
            Consequences.Kind kind = Consequences.Kind.of(k);
            int y = y0 + TOP + k * row, color = 0xFF000000 | kind.color, ty = y + (row - 2 - 8) / 2;
            boolean on = k == chosen, hover = live && mx >= x0 + PAD && mx < x0 + PAD + LIST_W && my >= y && my < y + row - 2;
            g.fill(x0 + PAD, y, x0 + PAD + LIST_W, y + row - 2, on ? (color & 0x00FFFFFF) | 0x40000000 : hover ? 0x18FFFFFF : 0);
            g.fill(x0 + PAD, y, x0 + PAD + 3, y + row - 2, color);
            g.drawString(font, Component.translatable(kind.key()), x0 + PAD + 8, ty, on ? 0xFFFFFFFF : TEXT, false);
            int n = count(k);
            String count = String.valueOf(n);
            g.drawString(font, count, x0 + PAD + LIST_W - 6 - font.width(count), ty, n == 0 ? DIM : GOLD, false);
        }
        int rx = rightX(), room = room();
        g.fill(rx - 7, y0 + TOP - 2, rx - 6, y0 + h - 6, LINE);
        // The chosen kind's effects
        Consequences.Kind kind = Consequences.Kind.of(chosen);
        g.drawString(font, Component.translatable("rp.arcanes_oublies.consequence.effects_for", Component.translatable(kind.key())), rx, y0 + TOP + 1,
                0xFF000000 | kind.color, false);
        List<Consequences.Effect> list = list();
        Component tip = null;
        if (list.isEmpty()) {
            int ly = listY() + 2;
            for (var line : font.split(Component.translatable("rp.arcanes_oublies.consequence.effects_none"), room)) {
                g.drawString(font, line, rx, ly, DIM, false);
                ly += 10;
            }
        }
        for (int r = 0; r < visibleRows() && scroll + r < list.size(); r++) {
            Consequences.Effect e = list.get(scroll + r);
            int ry = listY() + r * ROW;
            boolean hover = live && mx >= rx && mx < rx + room && my >= ry && my < ry + ROW - 1;
            if (hover) {
                g.fill(rx, ry, rx + room, ry + ROW - 1, 0x18FFFFFF);
            }
            Effects.icon(g, e.id(), rx + 1, ry + 1, 12);
            String name = Effects.name(e.id()).getString() + " " + roman(e.level());
            Component when = e.after() > 0 ? e.lasting() ? Component.translatable("rp.arcanes_oublies.consequence.effect_after", time(e.after()))
                    : Component.translatable("rp.arcanes_oublies.consequence.effect_timed_after", time(e.seconds()), time(e.after()))
                    : e.lasting() ? Component.translatable("rp.arcanes_oublies.consequence.effect_lasting")
                    : Component.translatable("rp.arcanes_oublies.consequence.effect_timed", e.seconds());
            int whenW = font.width(when);
            g.drawString(font, font.plainSubstrByWidth(name, room - 34 - whenW), rx + 16, ry + 3, Effects.colour(e.id()), false);
            g.drawString(font, when, rx + room - 16 - whenW, ry + 3, e.lasting() ? GOLD : DIM, false);
            boolean onCross = hover && mx >= rx + room - 12;
            g.drawString(font, "✕", rx + room - 10, ry + 3, onCross ? 0xFFFFFFFF : RED, false);
            if (onCross) {
                tip = Component.translatable("rp.arcanes_oublies.consequence.effect_remove");
            }
        }
        if (list.size() > visibleRows()) {
            String more = (scroll + 1) + "-" + Math.min(list.size(), scroll + visibleRows()) + " / " + list.size();
            g.drawString(font, more, rx + room - font.width(more), y0 + TOP + 1, DIM, false);
        }
        // The form: its level between - and +, "s" after the seconds
        int fy = formY();
        g.fill(rx, fy - 5, rx + room, fy - 4, LINE);
        String lv = roman(level);
        g.drawCenteredString(font, Component.translatable("rp.arcanes_oublies.consequence.effect_level", lv), rx + 38, fy + 38, TEXT);
        int half = (room - 82) / 2;
        g.drawString(font, Component.translatable("rp.arcanes_oublies.consequence.effect_for"), rx + 84, fy + 24, DIM, false);
        g.drawString(font, Component.translatable("rp.arcanes_oublies.consequence.effect_from"), rx + 84 + half, fy + 24, DIM, false);
        g.drawString(font, "s", rx + 128, fy + 38, DIM, false);
        g.drawString(font, "s", rx + 128 + half, fy + 38, DIM, false);
        if (addButton != null) {
            addButton.active = effect != null;
        }
        if (picking) {
            // The widgets under the list are drawn, then the list over them
            pickButton.visible = levelDown.visible = levelUp.visible = addButton.visible = seconds.visible = after.visible = false;
            super.render(g, mx, my, pt);
            pickButton.visible = levelDown.visible = levelUp.visible = addButton.visible = seconds.visible = after.visible = true;
            picker(g, mx, my);
            return;
        }
        super.render(g, mx, my, pt);
        if (tip != null) {
            g.renderTooltip(font, tip, mx, my);
        }
    }

    /** The effect list over the rest: a search bar, every effect with its picture, its name and where it comes from. */
    private void picker(GuiGraphics g, int mx, int my) {
        int x = px(), y = py();
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        g.fill(0, 0, width, height, 0x90000000);
        g.fill(x - 2, y - 2, x + PICK_W + 2, y + PICK_H + 2, EDGE);
        g.fill(x, y, x + PICK_W, y + PICK_H, BG);
        g.drawString(font, Component.translatable("rp.arcanes_oublies.consequence.effect_pick_title"), x + 8, y + 8, GOLD, false);
        String n = String.valueOf(shown.size());
        g.drawString(font, n, x + PICK_W - 8 - font.width(n), y + 8, DIM, false);
        g.fill(x + 8, y + 25, x + PICK_W - 8, y + 43, LINE);
        g.fill(x + 9, y + 26, x + PICK_W - 9, y + 42, FIELD);
        g.drawString(font, "⌕", x + 13, y + 30, DIM, false);
        int ly = y + PICK_LIST_Y, rows = pickRows();
        for (int i = 0; i < rows && pickScroll + i < shown.size(); i++) {
            Effects.Entry e = shown.get(pickScroll + i);
            int ry = ly + i * PICK_ROW;
            if (mx >= x + 8 && mx < x + PICK_W - 14 && my >= ry && my < ry + PICK_ROW) {
                g.fill(x + 8, ry, x + PICK_W - 14, ry + PICK_ROW, 0xFF2C2520);
            }
            Effects.icon(g, e.id(), x + 11, ry + 1, 16);
            g.drawString(font, font.plainSubstrByWidth(e.name().getString(), 170), x + 32, ry + 5, Effects.colour(e.id()), false);
            g.drawString(font, e.mod(), x + PICK_W - 18 - font.width(e.mod()), ry + 5, DIM, false);
        }
        if (shown.size() > rows) {
            int track = rows * PICK_ROW, bar = Math.max(12, track * rows / shown.size());
            int by = ly + (track - bar) * pickScroll / Math.max(1, shown.size() - rows);
            g.fill(x + PICK_W - 10, ly, x + PICK_W - 7, ly + track, LINE);
            g.fill(x + PICK_W - 10, by, x + PICK_W - 7, by + bar, GOLD);
        }
        g.pose().popPose();
        if (search != null) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 410);
            search.render(g, mx, my, 0);
            g.pose().popPose();
        }
    }
}
