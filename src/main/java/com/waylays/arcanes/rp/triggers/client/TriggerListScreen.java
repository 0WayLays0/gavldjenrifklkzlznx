package com.waylays.arcanes.rp.triggers.client;

import com.waylays.arcanes.rp.triggers.TriggerNet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The triggers' first screen: every zone in a line (on or off, its name, how many steps, how often it goes off, how far
 * from here), with what can be done to it at once (open its page, go there, copy it, delete it), and above the list
 * what concerns them all: a new zone around me, showing the zones in the world, setting them off myself in creative,
 * the music files, stopping everything that is going on.
 */
public final class TriggerListScreen extends TriggerUi {
    private static final int ROW = 20;
    private static String filter = "";
    private EditBox search;
    private boolean help;

    public TriggerListScreen() {
        super(Component.translatable(P + "title"));
    }

    private List<TriggerNet.Summary> shown() {
        List<TriggerNet.Summary> out = new ArrayList<>();
        String f = filter.toLowerCase(Locale.ROOT).trim();
        for (TriggerNet.Summary s : TriggerScreens.state().zones()) {
            if (f.isEmpty() || s.name().toLowerCase(Locale.ROOT).contains(f)) {
                out.add(s);
            }
        }
        return out;
    }

    private int listTop() {
        return y0 + 64;
    }

    private int listBottom() {
        return y0 + h - 28;
    }

    @Override
    protected void init() {
        super.init();
        TriggerNet.State st = TriggerScreens.state();
        int x = x0 + 8, y = y0 + 24, bw = (w - 16 - 12) / 4;
        button(t("list.new"), x, y, bw, 16, () -> op("", "create", 0), t("list.new.tip"));
        button(t(st.showing() ? "list.show_on" : "list.show_off"), x + bw + 4, y, bw, 16, () -> op("", "show", st.showing() ? 0 : 600), t("list.show.tip"));
        button(t(st.tester() ? "list.me_on" : "list.me_off"), x + 2 * (bw + 4), y, bw, 16, () -> op("", "me", 0), t("list.me.tip"));
        button(t("list.music", st.music().size()), x + 3 * (bw + 4), y, bw, 16, () -> minecraft.setScreen(TriggerPickScreen.music(this, null)), t("list.music.tip"));

        search = new EditBox(font, x0 + 8, y0 + 44, 150, 14, t("list.search"));
        search.setHint(t("list.search"));
        search.setValue(filter);
        search.setResponder(s -> {
            if (!s.equals(filter)) {
                filter = s;
                scroll = 0;
                rebuildWidgets();
                setFocused(search);
                search.setFocused(true);
            }
        });
        addRenderableWidget(search);

        List<TriggerNet.Summary> list = shown();
        int rows = rows(listTop(), listBottom(), ROW);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, list.size() - rows)));
        // The help covers the list: its buttons are left out while it shows
        for (int i = 0; !help && i < rows && scroll + i < list.size(); i++) {
            TriggerNet.Summary s = list.get(scroll + i);
            int ry = listTop() + i * ROW;
            button(Component.literal(s.enabled() ? "●" : "○"), x0 + 8, ry + 1, 14, 16, () -> op(s.name(), "toggle", 0),
                    t(s.enabled() ? "list.toggle_off" : "list.toggle_on"));
            int bx = x0 + w - 10;
            bx -= 18;
            button(Component.literal("✕"), bx, ry + 1, 18, 16, () -> confirmDelete(s.name()), t("list.delete"));
            bx -= 20;
            button(Component.literal("⧉"), bx, ry + 1, 18, 16, () -> op(s.name(), "duplicate", 0), t("list.duplicate"));
            bx -= 20;
            button(Component.literal("➜"), bx, ry + 1, 18, 16, () -> op(s.name(), "teleport", 0), t("list.teleport"));
            bx -= 58;
            button(t("list.edit"), bx, ry + 1, 56, 16, () -> PacketDistributor.sendToServer(new TriggerNet.Ask(s.name())), t("list.edit.tip"));
        }

        int by = y0 + h - 22;
        button(t("list.stopall"), x0 + 8, by, 110, 16, () -> op("", "stopall", 0), t("list.stopall.tip"));
        button(t(help ? "list.help_hide" : "list.help"), x0 + 122, by, 80, 16, () -> {
            help = !help;
            rebuildWidgets();
        }, null);
        button(t("close"), x0 + w - 78, by, 70, 16, this::onClose, null);
    }

    private static void op(String zone, String op, int arg) {
        PacketDistributor.sendToServer(new TriggerNet.Op(zone, op, arg));
    }

    private void confirmDelete(String name) {
        minecraft.setScreen(new ConfirmScreen(yes -> {
            if (yes) {
                op(name, "delete", 0);
            }
            minecraft.setScreen(this);
        }, t("list.delete.title"), t("list.delete.message", name)));
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        super.render(g, mx, my, partialTick);
        List<TriggerNet.Summary> list = shown();
        g.drawString(font, t("list.count", list.size()), x0 + 166, y0 + 47, DIM, false);
        int rows = rows(listTop(), listBottom(), ROW);
        if (list.isEmpty()) {
            paragraph(g, t(TriggerScreens.state().zones().isEmpty() ? "list.empty" : "list.none_found"), x0 + 12, listTop() + 6, w - 24, DIM);
        }
        Minecraft mc = Minecraft.getInstance();
        Vec3 me = mc.player == null ? Vec3.ZERO : mc.player.position();
        String myWorld = mc.level == null ? "" : mc.level.dimension().location().toString();
        for (int i = 0; i < rows && scroll + i < list.size(); i++) {
            TriggerNet.Summary s = list.get(scroll + i);
            int ry = listTop() + i * ROW;
            if (i % 2 == 0) {
                g.fill(x0 + 4, ry, x0 + w - 4, ry + ROW, 0x18FFFFFF);
            }
            int tx = x0 + 26;
            int room = w - 26 - 150;
            g.drawString(font, fit(s.name(), Math.min(120, room)), tx, ry + 2, s.enabled() ? GOLD_LIGHT : FAINT, false);
            String where;
            if (s.dim().equals(myWorld)) {
                double cx = (s.min().getX() + s.max().getX() + 1) / 2.0, cy = (s.min().getY() + s.max().getY() + 1) / 2.0;
                double cz = (s.min().getZ() + s.max().getZ() + 1) / 2.0;
                where = t("list.distance", (int) Math.round(me.distanceTo(new Vec3(cx, cy, cz)))).getString();
            } else {
                where = t("list.other_world").getString();
            }
            Component info = t("list.info", s.actions(), t("mode." + s.mode()), where);
            if (s.spent()) {
                info = info.copy().append(t("list.spent"));
            }
            g.drawString(font, fit(info, room), tx, ry + 11, s.enabled() ? DIM : FAINT, false);
        }
        scrollBar(g, x0 + w - 6, listTop(), listBottom(), list.size(), rows);
        if (help) {
            int hx = x0 + 20, hy = y0 + 60, hw = w - 40;
            g.fill(hx - 6, hy - 6, hx + hw + 6, y0 + h - 30, 0xF0181024);
            g.renderOutline(hx - 6, hy - 6, hw + 12, y0 + h - 30 - hy + 6, GOLD);
            int y = hy;
            for (int i = 1; i <= 6; i++) {
                y = paragraph(g, t("help." + i), hx, y, hw, i == 1 ? GOLD_LIGHT : TEXT) + 3;
            }
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        return scrollBy(scrollY, shown().size(), rows(listTop(), listBottom(), ROW));
    }
}
