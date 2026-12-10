package com.waylays.arcanes.rp.triggers.client;

import com.waylays.arcanes.rp.triggers.TriggerAction;
import com.waylays.arcanes.rp.triggers.TriggerActions;
import com.waylays.arcanes.rp.triggers.TriggerNet;
import com.waylays.arcanes.rp.triggers.TriggerZone;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * One zone's page, in three tabs: its settings (name, on or off, how often, for whom, when, alone, chance), where it is
 * (its corners set from where I stand or the block I look at, grown, shrunk, moved), and its steps in order (added from
 * a list, each opened in its own form, moved up or down, tried alone, removed). Nothing is kept until "Save"; the
 * server checks it all again. A sentence under the settings says in plain words what the zone will do.
 */
public final class TriggerZoneScreen extends TriggerUi {
    private static final int ROW = 20;
    private final TriggerZone zone;
    private final String original;
    private BlockPos c1, c2;
    private int tab;
    private boolean dirty;

    public TriggerZoneScreen(TriggerZone zone, int tab) {
        super(Component.translatable(P + "zone.title", zone.name));
        this.zone = zone.copy();
        this.original = zone.name;
        this.c1 = zone.min;
        this.c2 = zone.max;
        this.tab = tab;
    }

    public boolean editing(String name) {
        return original.equals(name);
    }

    public boolean dirty() {
        return dirty;
    }

    public int tab() {
        return tab;
    }

    TriggerZone zone() {
        return zone;
    }

    private void changed() {
        dirty = true;
    }

    /** A step set in its form: put in place ({@code index} -1: added at the end). */
    void putStep(int index, TriggerAction a) {
        if (index < 0) {
            if (zone.actions.size() < TriggerZone.MAX_ACTIONS) {
                zone.actions.add(a);
            }
        } else if (index < zone.actions.size()) {
            zone.actions.set(index, a);
        }
        tab = 2;
        changed();
    }

    @Override
    protected void init() {
        super.init();
        int tw = 100;
        int tx = x0 + 8;
        String[] tabs = {"zone.tab.settings", "zone.tab.place", "zone.tab.steps"};
        for (int i = 0; i < 3; i++) {
            int n = i;
            Component label = i == 2 ? t(tabs[i], zone.actions.size()) : t(tabs[i]);
            Button b = button(label, tx + i * (tw + 4), y0 + 22, tw, 16, () -> {
                tab = n;
                scroll = 0;
                rebuildWidgets();
            }, null);
            b.active = tab != i;
        }
        switch (tab) {
            case 1 -> placeTab();
            case 2 -> stepsTab();
            default -> settingsTab();
        }
        int by = y0 + h - 22;
        button(t("zone.save"), x0 + 8, by, 90, 16, this::save, t("zone.save.tip"));
        button(t("zone.try_all"), x0 + 102, by, 100, 16, () -> PacketDistributor.sendToServer(new TriggerNet.Test(zone.copy(), -1)), t("zone.try_all.tip"));
        button(t("zone.rearm"), x0 + 206, by, 70, 16, () -> PacketDistributor.sendToServer(new TriggerNet.Op(original, "reset", 0)), t("zone.rearm.tip"));
        button(t("back"), x0 + w - 78, by, 70, 16, this::onClose, null);
    }

    // ---------------------------------------------------------------- settings

    private int col(int c) {
        return x0 + 8 + c * ((w - 16) / 2);
    }

    private int colW() {
        return (w - 16) / 2 - 8;
    }

    private void settingsTab() {
        int lw = 86;
        int ww = colW() - lw;
        int y = y0 + 46;
        // Left column
        EditBox name = new EditBox(font, col(0) + lw, y, ww, 14, t("zone.name"));
        name.setMaxLength(TriggerZone.NAME_MAX);
        name.setValue(zone.name);
        name.setResponder(s -> {
            if (!s.equals(zone.name)) {
                zone.name = s;
                changed();
            }
        });
        name.setTooltip(net.minecraft.client.gui.components.Tooltip.create(t("zone.name.tip")));
        addRenderableWidget(name);
        y += 20;
        button(t(zone.enabled ? "yes" : "no"), col(0) + lw, y, ww, 16, () -> {
            zone.enabled = !zone.enabled;
            changed();
            rebuildWidgets();
        }, t("zone.enabled.tip"));
        y += 20;
        cycle(col(0) + lw, y, ww, "mode", TriggerZone.MODES, zone.mode, v -> zone.mode = v);
        y += 20;
        if (zone.mode.equals("toujours")) {
            number(col(0) + lw, y, ww, zone.every, 0, TriggerZone.MAX_COOLDOWN, v -> zone.every = v, t("zone.every.tip"));
        }
        y += 20;
        cycle(col(0) + lw, y, ww, "who", TriggerZone.WHO, zone.who, v -> zone.who = v);
        y += 20;
        if (zone.who.equals("joueur")) {
            EditBox who = new EditBox(font, col(0) + lw, y, ww, 14, t("zone.who_name"));
            who.setMaxLength(16);
            who.setValue(zone.whoName);
            who.setFilter(s -> s.matches("[A-Za-z0-9_]*"));
            who.setResponder(s -> {
                zone.whoName = s;
                changed();
            });
            addRenderableWidget(who);
        }
        // Right column
        y = y0 + 46;
        int rx = col(1) + lw;
        cycle(rx, y, ww, "when", TriggerZone.WHEN, zone.when, v -> zone.when = v);
        y += 20;
        number(rx, y, ww, zone.alone, 0, TriggerZone.MAX_ALONE, v -> zone.alone = v, t("zone.alone.tip"));
        y += 20;
        addRenderableWidget(new Slider(rx, y, ww, 16, zone.chance, 0, 100, "%", v -> zone.chance = v));
        y += 20;
        button(t(zone.notify ? "yes" : "no"), rx, y, ww, 16, () -> {
            zone.notify = !zone.notify;
            changed();
            rebuildWidgets();
        }, t("zone.notify.tip"));
    }

    /** A button going round the words of {@code values} (each shown as {@code group.value}, with its tip). */
    private void cycle(int x, int y, int bw, String group, List<String> values, String current, Consumer<String> set) {
        button(t(group + "." + current), x, y, bw, 16, () -> {
            int i = values.indexOf(current);
            set.accept(values.get((i + 1) % values.size()));
            changed();
            rebuildWidgets();
        }, t(group + "." + current + ".tip"));
    }

    private void number(int x, int y, int bw, int value, int min, int max, IntConsumer set, Component tip) {
        EditBox box = new EditBox(font, x, y, bw, 14, tip);
        box.setMaxLength(6);
        box.setValue(String.valueOf(value));
        box.setFilter(s -> s.matches("[0-9]*"));
        box.setResponder(s -> {
            int v = s.isEmpty() ? min : Mth.clamp((int) Math.min(Integer.MAX_VALUE, Long.parseLong(s)), min, max);
            set.accept(v);
            changed();
        });
        box.setTooltip(net.minecraft.client.gui.components.Tooltip.create(tip));
        addRenderableWidget(box);
    }

    /** What the zone will do, in plain words. */
    private Component describe() {
        MutableComponent s = t("zone.says.start", zone.name.isBlank() ? "?" : zone.name);
        s.append(t("zone.says.who." + zone.who, zone.whoName.isBlank() ? "?" : zone.whoName));
        s.append(t("zone.says.mode." + zone.mode, zone.every));
        if (!zone.when.equals("toujours")) {
            s.append(t("zone.says.when." + zone.when));
        }
        if (zone.alone > 0) {
            s.append(t("zone.says.alone", zone.alone));
        }
        if (zone.chance < 100) {
            s.append(t("zone.says.chance", zone.chance));
        }
        s.append(t(zone.actions.isEmpty() ? "zone.says.nothing" : "zone.says.steps", zone.actions.size()));
        if (!zone.enabled) {
            s.append(t("zone.says.off"));
        }
        return s;
    }

    // ---------------------------------------------------------------- place

    private void corners(BlockPos a, BlockPos b) {
        c1 = a;
        c2 = b;
        zone.corners(a, b);
        changed();
        rebuildWidgets();
    }

    private void placeTab() {
        int bw = (w - 16 - 8) / 3;
        int y = y0 + 78;
        Minecraft mc = Minecraft.getInstance();
        button(t("place.c1_here"), x0 + 8, y, bw, 16, () -> here(true), t("place.here.tip"));
        button(t("place.c2_here"), x0 + 12 + bw, y, bw, 16, () -> here(false), t("place.here.tip"));
        button(t("place.center"), x0 + 16 + 2 * bw, y, bw, 16, this::centerOnMe, t("place.center.tip"));
        y += 20;
        button(t("place.c1_look"), x0 + 8, y, bw, 16, () -> look(true), t("place.look.tip"));
        button(t("place.c2_look"), x0 + 12 + bw, y, bw, 16, () -> look(false), t("place.look.tip"));
        boolean showing = TriggerScreens.state().showing();
        button(t(showing ? "list.show_on" : "list.show_off"), x0 + 16 + 2 * bw, y, bw, 16,
                () -> PacketDistributor.sendToServer(new TriggerNet.Op("", "show", showing ? 0 : 600)), t("list.show.tip"));
        y += 20;
        int sw = (w - 16 - 12) / 4;
        button(t("place.grow"), x0 + 8, y, sw, 16, () -> resize(1, 0), t("place.grow.tip"));
        button(t("place.shrink"), x0 + 12 + sw, y, sw, 16, () -> resize(-1, 0), t("place.shrink.tip"));
        button(t("place.taller"), x0 + 16 + 2 * sw, y, sw, 16, () -> resize(0, 1), t("place.taller.tip"));
        button(t("place.lower"), x0 + 20 + 3 * sw, y, sw, 16, () -> resize(0, -1), t("place.lower.tip"));
        y += 24;
        // The corners typed in
        int lw = 60;
        for (int i = 0; i < 2; i++) {
            boolean first = i == 0;
            BlockPos at = first ? c1 : c2;
            EditBox box = new EditBox(font, x0 + 8 + lw + i * ((w - 16) / 2), y, (w - 16) / 2 - lw - 8, 14, t(first ? "place.c1" : "place.c2"));
            box.setMaxLength(40);
            box.setValue(at.getX() + " " + at.getY() + " " + at.getZ());
            box.setResponder(s -> {
                BlockPos p = TriggerActions.pos(s);
                if (p != null) {
                    if (first) {
                        c1 = p;
                    } else {
                        c2 = p;
                    }
                    zone.corners(c1, c2);
                    changed();
                }
            });
            addRenderableWidget(box);
        }
        if (mc.level != null && !mc.level.dimension().equals(zone.dim)) {
            button(t("place.this_world"), x0 + 8, y + 18, 160, 16, () -> {
                zone.dim = mc.level.dimension();
                changed();
                rebuildWidgets();
            }, t("place.this_world.tip"));
        }
    }

    private void here(boolean first) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        zone.dim = mc.player.level().dimension();
        BlockPos at = mc.player.blockPosition();
        corners(first ? at : c1, first ? c2 : at);
    }

    private void look(boolean first) {
        Minecraft mc = Minecraft.getInstance();
        HitResult hit = mc.hitResult;
        if (!(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK) {
            status(t("place.no_block"), false);
            return;
        }
        if (mc.player != null) {
            zone.dim = mc.player.level().dimension();
        }
        BlockPos at = block.getBlockPos();
        corners(first ? at : c1, first ? c2 : at);
    }

    private void centerOnMe() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        int[] size = zone.size();
        BlockPos at = mc.player.blockPosition();
        BlockPos min = at.offset(-size[0] / 2, 0, -size[2] / 2);
        zone.dim = mc.player.level().dimension();
        corners(min, min.offset(size[0] - 1, size[1] - 1, size[2] - 1));
    }

    private void resize(int around, int up) {
        BlockPos min = zone.min.offset(-around, 0, -around), max = zone.max.offset(around, up, around);
        if (max.getX() < min.getX() || max.getZ() < min.getZ() || max.getY() < min.getY()) {
            return;
        }
        corners(min, max);
    }

    // ---------------------------------------------------------------- steps

    private int stepsTop() {
        return y0 + 44;
    }

    private int stepsBottom() {
        return y0 + h - 48;
    }

    private void stepsTab() {
        int rows = rows(stepsTop(), stepsBottom(), ROW);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, zone.actions.size() - rows)));
        for (int i = 0; i < rows && scroll + i < zone.actions.size(); i++) {
            int index = scroll + i;
            int ry = stepsTop() + i * ROW;
            int bx = x0 + w - 10;
            bx -= 18;
            button(Component.literal("✕"), bx, ry + 1, 18, 16, () -> {
                zone.actions.remove(index);
                changed();
                rebuildWidgets();
            }, t("steps.remove"));
            bx -= 20;
            button(Component.literal("▶"), bx, ry + 1, 18, 16, () -> PacketDistributor.sendToServer(new TriggerNet.Test(zone.copy(), index)),
                    t("steps.try"));
            bx -= 20;
            button(Component.literal("✎"), bx, ry + 1, 18, 16, () -> minecraft.setScreen(new TriggerStepScreen(this, index, zone.actions.get(index))),
                    t("steps.edit"));
            bx -= 20;
            Button down = button(Component.literal("▼"), bx, ry + 1, 18, 16, () -> swap(index, index + 1), t("steps.down"));
            down.active = index < zone.actions.size() - 1;
            bx -= 20;
            Button up = button(Component.literal("▲"), bx, ry + 1, 18, 16, () -> swap(index, index - 1), t("steps.up"));
            up.active = index > 0;
        }
        Button add = button(t("steps.add"), x0 + 8, y0 + h - 44, 150, 16, () -> minecraft.setScreen(new TriggerKindScreen(this)), t("steps.add.tip"));
        add.active = zone.actions.size() < TriggerZone.MAX_ACTIONS;
    }

    private void swap(int a, int b) {
        if (a < 0 || b < 0 || a >= zone.actions.size() || b >= zone.actions.size()) {
            return;
        }
        TriggerAction x = zone.actions.get(a);
        zone.actions.set(a, zone.actions.get(b));
        zone.actions.set(b, x);
        changed();
        rebuildWidgets();
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        super.render(g, mx, my, partialTick);
        if (dirty) {
            g.drawString(font, t("zone.unsaved"), x0 + w - 8 - font.width(t("zone.unsaved")), y0 + 6, GOLD, false);
        }
        switch (tab) {
            case 1 -> renderPlace(g);
            case 2 -> renderSteps(g);
            default -> renderSettings(g);
        }
    }

    private void renderSettings(GuiGraphics g) {
        String[] left = {"zone.name", "zone.enabled", "zone.mode", zone.mode.equals("toujours") ? "zone.every" : "", "zone.who",
                zone.who.equals("joueur") ? "zone.who_name" : ""};
        String[] right = {"zone.when", "zone.alone", "zone.chance", "zone.notify"};
        for (int i = 0; i < left.length; i++) {
            if (!left[i].isEmpty()) {
                g.drawString(font, fit(t(left[i]), 84), col(0), y0 + 49 + i * 20, TEXT, false);
            }
        }
        for (int i = 0; i < right.length; i++) {
            g.drawString(font, fit(t(right[i]), 84), col(1), y0 + 49 + i * 20, TEXT, false);
        }
        int y = y0 + 46 + 6 * 20 + 2;
        g.fill(x0 + 8, y - 4, x0 + w - 8, y - 3, 0x40DEB25C);
        paragraph(g, describe(), x0 + 10, y, w - 20, GOLD_LIGHT);
    }

    private void renderPlace(GuiGraphics g) {
        int[] size = zone.size();
        int y = y0 + 44;
        g.drawString(font, fit(t("place.world", zone.dim.location().toString()), w - 20), x0 + 10, y, TEXT, false);
        g.drawString(font, t("place.size", size[0], size[1], size[2]), x0 + 10, y + 11, GOLD_LIGHT, false);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            boolean in = mc.player.level().dimension().equals(zone.dim) && zone.box().contains(mc.player.position());
            g.drawString(font, t(in ? "place.inside" : "place.outside"), x0 + 10, y + 22, in ? GREEN : DIM, false);
        }
        int cy = y0 + 78 + 60;
        g.drawString(font, t("place.c1"), x0 + 8, cy + 3, TEXT, false);
        g.drawString(font, t("place.c2"), x0 + 8 + (w - 16) / 2, cy + 3, TEXT, false);
        paragraph(g, t("place.hint"), x0 + 10, y0 + 178, w - 20, DIM);
    }

    private void renderSteps(GuiGraphics g) {
        int rows = rows(stepsTop(), stepsBottom(), ROW);
        if (zone.actions.isEmpty()) {
            paragraph(g, t("steps.empty"), x0 + 12, stepsTop() + 6, w - 24, DIM);
        }
        int room = w - 8 - 110 - 30;
        for (int i = 0; i < rows && scroll + i < zone.actions.size(); i++) {
            int index = scroll + i;
            int ry = stepsTop() + i * ROW;
            if (i % 2 == 0) {
                g.fill(x0 + 4, ry, x0 + w - 4, ry + ROW, 0x18FFFFFF);
            }
            TriggerAction a = zone.actions.get(index);
            boolean pause = a.kind.equals("attendre");
            g.drawString(font, (index + 1) + ".", x0 + 10, ry + 6, FAINT, false);
            g.drawString(font, fit(TriggerActions.summary(a), room), x0 + 28, ry + 6, pause ? DIM : TEXT, false);
        }
        scrollBar(g, x0 + w - 6, stepsTop(), stepsBottom(), zone.actions.size(), rows);
        g.drawString(font, t("steps.count", zone.actions.size(), TriggerZone.MAX_ACTIONS), x0 + 166, y0 + h - 40, FAINT, false);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (tab == 2) {
            return scrollBy(scrollY, zone.actions.size(), rows(stepsTop(), stepsBottom(), ROW));
        }
        return super.mouseScrolled(mx, my, scrollX, scrollY);
    }

    // ---------------------------------------------------------------- saving and leaving

    private void save() {
        TriggerNet.Save payload = new TriggerNet.Save(original, zone.copy());
        if (TriggerNet.size(payload) > TriggerNet.MAX_UP) {
            status(t("zone.too_big_packet"), false);
            return;
        }
        PacketDistributor.sendToServer(payload);
        dirty = false;
    }

    @Override
    public void onClose() {
        if (!dirty) {
            back();
            return;
        }
        minecraft.setScreen(new ConfirmScreen(leave -> {
            if (leave) {
                back();
            } else {
                minecraft.setScreen(this);
            }
        }, t("zone.leave.title"), t("zone.leave.message")));
    }

    private void back() {
        minecraft.setScreen(new TriggerListScreen());
        TriggerScreens.openList();
    }

    /** A slider from {@code min} to {@code max}, whole numbers, its value and unit written on it. */
    private final class Slider extends AbstractSliderButton {
        private final int min, max;
        private final String unit;
        private final IntConsumer set;

        Slider(int x, int y, int sw, int sh, int value, int min, int max, String unit, IntConsumer set) {
            super(x, y, sw, sh, Component.empty(), (value - min) / (double) Math.max(1, max - min));
            this.min = min;
            this.max = max;
            this.unit = unit;
            this.set = set;
            updateMessage();
        }

        private int current() {
            return min + (int) Math.round(value * (max - min));
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(current() + " " + unit));
        }

        @Override
        protected void applyValue() {
            set.accept(current());
            changed();
        }
    }
}
