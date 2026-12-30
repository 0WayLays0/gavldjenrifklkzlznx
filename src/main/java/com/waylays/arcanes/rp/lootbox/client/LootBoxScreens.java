package com.waylays.arcanes.rp.lootbox.client;

import com.waylays.arcanes.rp.lootbox.LootBoxes;
import com.waylays.arcanes.rp.triggers.client.TriggerUi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.DoubleConsumer;

/**
 * The loot boxes' two screens. One box: its name, how often it fills again, the things that may be in it (how many, how likely) and, below, what the game master
 * carries, to click on to put it in the list, exactly as it is. And all of them: where each is, how it is, a click to go there or to edit it. Everything is kept
 * as soon as it is typed.
 */
public final class LootBoxScreens {
    private static final int SLOT = 18;
    /** Seconds, minutes, hours, days. */
    private static final int[] UNITS = {1, 60, 3600, 86400};
    private static final String[] UNIT = {"s", "min", "h", "j"};

    private LootBoxScreens() {}

    static MutableComponent t(String key, Object... args) {
        return Component.translatable("rp.arcanes_oublies.lootbox." + key, args);
    }

    private static void send(String op, String dim, BlockPos pos, int index, double value, String text) {
        PacketDistributor.sendToServer(new LootBoxes.Up(op, dim, pos, index, value, text));
    }

    public static void show(LootBoxes.View v) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof Page p && p.is(v)) {
            p.take(v);
            p.refresh();
        } else if (v.open()) {
            mc.setScreen(new Page(v));
        }
    }

    public static void show(LootBoxes.Listing v) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof All a) {
            a.boxes = v.boxes();
            a.refresh();
        } else if (v.open()) {
            mc.setScreen(new All(v.boxes()));
        }
    }

    private static String number(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.ROOT, "%.3f", v).replaceAll("0+$", "");
    }

    // ---------------------------------------------------------------- one of them

    private static final class Page extends TriggerUi {
        private static final int ROW = 20;
        private final String dim;
        private final BlockPos pos;
        private String name;
        private int every, unit;
        private long left, leftAt;
        private boolean copied;
        private final List<LootBoxes.Row> rows = new ArrayList<>();

        private Page(LootBoxes.View v) {
            super(t("page", v.pos().getX(), v.pos().getY(), v.pos().getZ()));
            dim = v.dim();
            pos = v.pos();
            take(v);
            while (unit < 3 && every > 0 && every % UNITS[unit + 1] == 0) {
                unit++;
            }
        }

        private boolean is(LootBoxes.View v) {
            return dim.equals(v.dim()) && pos.equals(v.pos());
        }

        private void take(LootBoxes.View v) {
            name = v.name();
            every = v.every();
            left = v.left();
            leftAt = System.currentTimeMillis();
            copied = v.copied();
            rows.clear();
            rows.addAll(v.rows());
        }

        private void op(String op, int index, double value, String text) {
            send(op, dim, pos, index, value, text);
        }

        // Where things are
        private int bagX() {
            return x0 + 8;
        }

        private int bagY() {
            return y0 + h - 8 - 4 * SLOT - 4;
        }

        private int listTop() {
            return y0 + 58;
        }

        private int listLow() {
            return bagY() - 14;
        }

        private int shown() {
            return rows(listTop(), listLow(), ROW);
        }

        private EditBox number(int x, int y, int bw, double now, double least, double most, boolean whole, Component tip, DoubleConsumer set) {
            EditBox box = new EditBox(font, x, y, bw, 16, Component.empty());
            box.setMaxLength(8);
            box.setFilter(s -> s.matches(whole ? "[0-9]*" : "[0-9]*[.,]?[0-9]*"));
            box.setValue(LootBoxScreens.number(now));
            box.setTooltip(net.minecraft.client.gui.components.Tooltip.create(tip));
            box.setResponder(s -> {
                double v;
                try {
                    v = Double.parseDouble(s.replace(',', '.'));
                } catch (NumberFormatException e) {
                    v = Double.NaN;
                }
                boolean good = v >= least && v <= most;
                box.setTextColor(good ? TEXT : RED);
                if (good) {
                    set.accept(v);
                }
            });
            return addRenderableWidget(box);
        }

        @Override
        protected void init() {
            super.init();
            scroll = Math.max(0, Math.min(scroll, rows.size() - shown()));
            int y = y0 + 24;
            // Its name, and how often it fills again
            int half = (w - 24) * 46 / 100;
            EditBox title = new EditBox(font, x0 + 8, y, half, 16, t("name"));
            title.setMaxLength(48);
            title.setHint(t("name").copy().withColor(DIM));
            title.setValue(name);
            title.setResponder(s -> {
                name = s;
                op("name", 0, 0, s);
            });
            addRenderableWidget(title);
            int rx = x0 + w - 8 - 36;
            button(Component.literal(UNIT[unit]), rx, y, 36, 16, () -> {
                int n = Math.max(0, every / UNITS[unit]);
                unit = (unit + 1) % UNITS.length;
                every(n);
                rebuildWidgets();
            }, t("unit.tip"));
            number(rx - 48, y, 44, every / (double) UNITS[unit], 0, 99999, true, t("every.tip"), v -> every((int) v));
            // What may be in it
            for (int i = 0; i < shown() && i + scroll < rows.size(); i++) {
                int at = i + scroll, ry = listTop() + i * ROW;
                LootBoxes.Row r = rows.get(at);
                int x = x0 + w - 12;
                button(Component.literal("\u2715"), x - 18, ry + 1, 18, 16, () -> {
                    if (at < rows.size()) {
                        rows.remove(at);
                        op("remove", at, 0, "");
                        rebuildWidgets();
                    }
                }, t("remove"));
                number(x - 72, ry + 1, 40, r.chance(), 0, 100, false, t("chance.tip"), v -> {
                    rows.set(at, new LootBoxes.Row(r.stack(), rows.get(at).count(), v));
                    op("chance", at, v, "");
                });
                number(x - 118, ry + 1, 28, r.count(), 1, 64, true, t("number.tip"), v -> {
                    rows.set(at, new LootBoxes.Row(r.stack(), (int) v, rows.get(at).chance()));
                    op("count", at, v, "");
                });
            }
            // Beside what is carried
            int bx = bagX() + 9 * SLOT + 10, bw = x0 + w - 8 - bx, by = bagY();
            button(t("renew"), bx, by, bw, 16, () -> op("renew", 0, 0, ""), t("renew.tip"));
            button(t("copy"), bx, by + 19, (bw - 4) / 2, 16, () -> op("copy", 0, 0, ""), t("copy.tip"));
            button(t("paste"), bx + (bw + 4) / 2, by + 19, (bw - 4) / 2, 16, () -> op("paste", 0, 0, ""), t("paste.tip")).active = copied;
            button(t("all"), bx, by + 38, bw, 16, () -> minecraft.player.connection.sendCommand("arcanes lootbox list"), t("all.tip"));
            button(t("close"), bx, by + 57, bw, 16, this::onClose, null);
        }

        private void every(int n) {
            every = (int) Math.min(365L * 86400, (long) n * UNITS[unit]);
            op("every", 0, every, "");
        }

        @Override
        public boolean mouseScrolled(double mx, double my, double dx, double dy) {
            return scrollBy(dy, rows.size(), shown());
        }

        /** Which slot of the game master's own is under the mouse, or -1. */
        private int slot(double mx, double my) {
            for (int i = 0; i < 36; i++) {
                int x = bagX() + i % 9 * SLOT, y = i < 9 ? bagY() + 3 * SLOT + 4 : bagY() + (i / 9 - 1) * SLOT;
                if (mx >= x && mx < x + SLOT && my >= y && my < y + SLOT) {
                    return i;
                }
            }
            return -1;
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            int s = slot(mx, my);
            if (s >= 0 && !minecraft.player.getInventory().getItem(s).isEmpty()) {
                scroll = Integer.MAX_VALUE / 2;
                op("add", s, 0, "");
                minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1));
                return true;
            }
            return super.mouseClicked(mx, my, button);
        }

        @Override
        public void renderBackground(GuiGraphics g, int mx, int my, float partialTick) {
            super.renderBackground(g, mx, my, partialTick);
            for (int i = 0; i < shown() && i + scroll < rows.size(); i++) {
                int y = listTop() + i * ROW;
                g.fill(x0 + 8, y, x0 + w - 10, y + ROW - 2, (i + scroll) % 2 == 0 ? 0x30FFFFFF : 0x1CFFFFFF);
            }
            for (int i = 0; i < 36; i++) {
                int x = bagX() + i % 9 * SLOT, y = i < 9 ? bagY() + 3 * SLOT + 4 : bagY() + (i / 9 - 1) * SLOT;
                g.fill(x, y, x + SLOT - 1, y + SLOT - 1, 0xFF0D0916);
                g.renderOutline(x, y, SLOT - 1, SLOT - 1, 0x604A4060);
            }
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float partialTick) {
            super.render(g, mx, my, partialTick);
            Component every0 = t("every");
            g.drawString(font, every0, x0 + w - 98 - font.width(every0), y0 + 28, DIM, false);
            int cx = x0 + w - 12;
            g.drawString(font, t("inside", rows.size()), x0 + 10, y0 + 47, GOLD_LIGHT, false);
            g.drawString(font, t("count_head"), cx - 118, y0 + 47, DIM, false);
            g.drawString(font, t("chance_head"), cx - 72, y0 + 47, DIM, false);
            // Whether it is new, or when it will be
            long now = left <= 0 ? left : Math.max(0, left - (System.currentTimeMillis() - leftAt) / 1000);
            Component state = rows.isEmpty() ? t("state.nothing") : now == 0 ? t("state.ready") : now < 0 ? t("state.never") : t("state.left", LootBoxes.time(now));
            g.drawString(font, state, x0 + w - 8 - font.width(state), y0 + 6, rows.isEmpty() || now < 0 ? DIM : now == 0 ? GREEN : GOLD, false);
            ItemStack hover = ItemStack.EMPTY;
            if (rows.isEmpty()) {
                paragraph(g, t("page.empty"), x0 + 10, listTop() + 4, w - 20, DIM);
            }
            for (int i = 0; i < shown() && i + scroll < rows.size(); i++) {
                LootBoxes.Row r = rows.get(i + scroll);
                int y = listTop() + i * ROW;
                g.renderItem(r.stack(), x0 + 10, y + 1);
                g.renderItemDecorations(font, r.stack(), x0 + 10, y + 1);
                g.drawString(font, fit(r.stack().getHoverName(), w - 170), x0 + 31, y + 5, TEXT, false);
                g.drawString(font, "%", cx - 29, y + 5, DIM, false);
                g.drawString(font, "\u00D7", cx - 126, y + 5, DIM, false);
                if (mx >= x0 + 8 && mx < cx - 128 && my >= y && my < y + ROW - 2) {
                    hover = r.stack();
                }
            }
            scrollBar(g, x0 + w - 6, listTop(), listLow(), rows.size(), shown());
            g.drawString(font, t("bag"), bagX(), bagY() - 11, GOLD_LIGHT, false);
            Inventory bag = minecraft.player.getInventory();
            int over = slot(mx, my);
            for (int i = 0; i < 36; i++) {
                int x = bagX() + i % 9 * SLOT, y = i < 9 ? bagY() + 3 * SLOT + 4 : bagY() + (i / 9 - 1) * SLOT;
                ItemStack s = bag.getItem(i);
                if (!s.isEmpty()) {
                    g.renderItem(s, x, y);
                    g.renderItemDecorations(font, s, x, y);
                }
                if (i == over) {
                    g.fill(x, y, x + SLOT - 1, y + SLOT - 1, 0x40FFFFFF);
                    hover = s;
                }
            }
            if (!hover.isEmpty()) {
                g.renderTooltip(font, hover, mx, my);
            }
        }
    }

    // ---------------------------------------------------------------- all of them

    private static final class All extends TriggerUi {
        private static final int ROW = 24;
        private List<LootBoxes.Seen> boxes;
        private final long since = System.currentTimeMillis();

        private All(List<LootBoxes.Seen> boxes) {
            super(t("title"));
            this.boxes = boxes;
        }

        private int shown() {
            return rows(y0 + 24, y0 + h - 30, ROW);
        }

        @Override
        protected void init() {
            super.init();
            scroll = Math.max(0, Math.min(scroll, boxes.size() - shown()));
            for (int i = 0; i < shown() && i + scroll < boxes.size(); i++) {
                LootBoxes.Seen one = boxes.get(i + scroll);
                int y = y0 + 27 + i * ROW, x = x0 + w - 12;
                button(t("edit"), x - 58, y, 58, 16, () -> send("open", one.dim(), one.pos(), 0, 0, ""), t("edit.tip"));
                button(t("go"), x - 98, y, 36, 16, () -> {
                    send("go", one.dim(), one.pos(), 0, 0, "");
                    onClose();
                }, t("go.tip"));
            }
            button(t("close"), x0 + w - 70, y0 + h - 22, 62, 16, this::onClose, null);
        }

        @Override
        public boolean mouseScrolled(double mx, double my, double dx, double dy) {
            return scrollBy(dy, boxes.size(), shown());
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float partialTick) {
            super.render(g, mx, my, partialTick);
            if (boxes.isEmpty()) {
                paragraph(g, t("empty_list"), x0 + 10, y0 + 30, w - 20, DIM);
            }
            int room = w - 124;
            for (int i = 0; i < shown() && i + scroll < boxes.size(); i++) {
                LootBoxes.Seen s = boxes.get(i + scroll);
                int y = y0 + 25 + i * ROW;
                String name = s.name().isEmpty() ? t("unnamed").getString() : s.name().replace('&', '\u00A7');
                g.drawString(font, fit(name, room), x0 + 10, y, GOLD_LIGHT, false);
                long left = s.left() <= 0 ? s.left() : Math.max(0, s.left() - (System.currentTimeMillis() - since) / 1000);
                Component state = s.entries() == 0 ? t("state.nothing") : left == 0 ? t("state.ready") : left < 0 ? t("state.never") : t("state.left", LootBoxes.time(left));
                String where = s.pos().getX() + " " + s.pos().getY() + " " + s.pos().getZ() + "  " + s.dim().replace("minecraft:", "") + "  ";
                g.drawString(font, fit(where, room), x0 + 10, y + 11, DIM, false);
                int sx = x0 + 10 + font.width(where);
                g.drawString(font, fit(state, room - font.width(where)), sx, y + 11, s.entries() == 0 || left < 0 ? FAINT : left == 0 ? GREEN : GOLD, false);
            }
            scrollBar(g, x0 + w - 6, y0 + 24, y0 + h - 30, boxes.size(), shown());
            g.drawString(font, t("count", boxes.size()), x0 + 8, y0 + h - 18, DIM, false);
        }
    }
}
