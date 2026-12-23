package com.waylays.arcanes.rp.holo.client;

import com.waylays.arcanes.rp.holo.Holo;
import com.waylays.arcanes.rp.holo.Holograms;
import com.waylays.arcanes.rp.triggers.client.TriggerUi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;

/** The holograms' menu: all of them in a list, and one's own page, where each change is seen at once in the world behind it. */
final class HoloScreens {
    private HoloScreens() {}

    static Component t(String key, Object... args) {
        return Component.translatable(Holograms.P + key, args);
    }

    static void send(String op, String name, CompoundTag tag) {
        PacketDistributor.sendToServer(new Holograms.Up(op, name, tag));
    }

    static void status(Component text, boolean ok) {
        TriggerUi.status(text, ok);
    }

    /** The server opens the menu: on the hologram named, or on the list. */
    static void open(String on, List<Holo> all) {
        for (Holo h : all) {
            if (!on.isEmpty() && h.name.equalsIgnoreCase(on)) {
                Minecraft.getInstance().setScreen(new Page(h));
                return;
            }
        }
        Minecraft.getInstance().setScreen(new Listing(all));
    }

    // ---------------------------------------------------------------- all of them

    private static final class Listing extends TriggerUi {
        private static final int ROW = 20;
        private final List<Holo> all;
        private String fresh = "";

        private Listing(List<Holo> all) {
            super(t("title"));
            this.all = all;
        }

        private int shown() {
            return rows(y0 + 24, y0 + h - 30, ROW);
        }

        @Override
        protected void init() {
            super.init();
            for (int i = 0; i < shown() && i + scroll < all.size(); i++) {
                Holo one = all.get(i + scroll);
                int y = y0 + 25 + i * ROW, x = x0 + w - 12;
                button(Component.literal("✕"), x - 18, y, 18, 16, () -> send("remove", one.name, new CompoundTag()), t("remove"));
                button(t(one.on ? "hide" : "show"), x - 72, y, 52, 16, () -> send("toggle", one.name, new CompoundTag()), null);
                button(t("go"), x - 112, y, 38, 16, () -> {
                    send("go", one.name, new CompoundTag());
                    onClose();
                }, t("go.tip"));
                button(t("edit"), x - 170, y, 56, 16, () -> Minecraft.getInstance().setScreen(new Page(one)), null);
            }
            EditBox name = new EditBox(font, x0 + 8, y0 + h - 22, w - 150, 16, t("name"));
            name.setMaxLength(Holo.NAME_MAX);
            name.setHint(t("new_name").copy().withColor(DIM));
            name.setValue(fresh);
            name.setResponder(v -> fresh = v.trim());
            addRenderableWidget(name);
            button(t("create"), x0 + w - 136, y0 + h - 22, 62, 16, this::create, t("create.tip"));
            button(t("close"), x0 + w - 70, y0 + h - 22, 62, 16, this::onClose, null);
        }

        private void create() {
            if (!Holo.named(fresh)) {
                status(t("bad_name"), false);
                return;
            }
            Holo made = new Holo();
            made.name = fresh;
            made.lines = new ArrayList<>(List.of("&d&l" + fresh));
            here(made);
            Minecraft.getInstance().setScreen(new Page(made));
        }

        @Override
        public boolean mouseScrolled(double mx, double my, double dx, double dy) {
            return scrollBy(dy, all.size(), shown());
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float partialTick) {
            super.render(g, mx, my, partialTick);
            if (all.isEmpty()) {
                paragraph(g, t("empty"), x0 + 10, y0 + 30, w - 20, DIM);
            }
            for (int i = 0; i < shown() && i + scroll < all.size(); i++) {
                Holo one = all.get(i + scroll);
                int y = y0 + 25 + i * ROW;
                g.drawString(font, fit(one.name, w - 200), x0 + 10, y, one.on ? GOLD_LIGHT : FAINT, false);
                g.drawString(font, fit(t("kind." + one.kind.ordinal()).getString() + "  " + (int) one.x + " " + (int) one.y + " " + (int) one.z, w - 200), x0 + 10, y + 9, DIM, false);
            }
            scrollBar(g, x0 + w - 6, y0 + 24, y0 + h - 30, all.size(), shown());
        }
    }

    /** Puts {@code h} three blocks before this player, turned to them. */
    private static void here(Holo h) {
        var me = Minecraft.getInstance().player;
        if (me != null) {
            Vec3 at = me.getEyePosition().add(Vec3.directionFromRotation(0, me.getYRot()).scale(3));
            h.dim = me.level().dimension().location().toString();
            h.x = Math.round(at.x * 16) / 16.0;
            h.y = Math.round(at.y * 16) / 16.0 - (h.kind == Holo.Kind.CREATURE || h.kind == Holo.Kind.PLAYER ? 1.6 : 0);
            h.z = Math.round(at.z * 16) / 16.0;
            h.yaw = Mth.wrapDegrees(me.getYRot() + 180);
        }
    }

    // ---------------------------------------------------------------- one of them

    private static final class Page extends TriggerUi {
        private static final int[] COLORS = {0xFFFFFF, 0x62E6FF, 0x5C9BFF, 0xB26BFF, 0xFF7AE0, 0xFF5A5A, 0xFFB03C, 0xFFE85C, 0x7CFF8A};
        private final Holo h;
        private final String original;

        private Page(Holo of) {
            super(t("page", of.name));
            this.h = Holo.read(of.write());
            this.original = of.name;
        }

        /** Seen at once in the world. */
        private void changed() {
            HoloClient.preview(h, original);
        }

        private void set(Runnable change) {
            change.run();
            changed();
            rebuildWidgets();
        }

        private void toggle(String key, int x, int y, int bw, BooleanSupplier is, Runnable flip) {
            button(Component.literal(is.getAsBoolean() ? "■ " : "□ ").withColor(is.getAsBoolean() ? GREEN : TEXT).append(t(key)), x, y, bw, 16, () -> set(flip), t(key + ".tip"));
        }

        private void slider(String key, int x, int y, int bw, double least, double most, double now, DoubleFunction<String> say, DoubleConsumer take) {
            addRenderableWidget(new AbstractSliderButton(x, y, bw, 16, t(key, say.apply(now)), (now - least) / (most - least)) {
                private double at() {
                    return least + value * (most - least);
                }

                @Override
                protected void updateMessage() {
                    setMessage(t(key, say.apply(at())));
                }

                @Override
                protected void applyValue() {
                    take.accept(at());
                    changed();
                }
            });
        }

        @Override
        protected void init() {
            super.init();
            changed();
            int lx = x0 + 8, lw = w * 54 / 100 - 12, rx = lx + lw + 8, rw = x0 + w - 8 - rx, half = (rw - 4) / 2, y = y0 + 24;
            // Left: its name, what it is, what it says
            EditBox name = new EditBox(font, lx, y, lw - 92, 16, t("name"));
            name.setMaxLength(Holo.NAME_MAX);
            name.setValue(h.name);
            name.setResponder(v -> h.name = v.trim());
            addRenderableWidget(name);
            button(t("kind." + h.kind.ordinal()), lx + lw - 88, y, 88, 16, () -> set(() -> {
                h.kind = Holo.Kind.values()[(h.kind.ordinal() + 1) % Holo.Kind.values().length];
                h.item = new CompoundTag();
                h.what = h.kind == Holo.Kind.ITEM ? "minecraft:nether_star" : h.kind == Holo.Kind.CREATURE ? "minecraft:allay" : h.kind == Holo.Kind.PLAYER && minecraft.player != null ? minecraft.player.getGameProfile().getName() : "";
            }), t("kind.tip"));
            int top = y + 20, low = y0 + h0() - 68;
            if (h.kind == Holo.Kind.TEXT) {
                MultiLineEditBox text = new MultiLineEditBox(font, lx, top, lw, low - top, t("text.hint"), t("text"));
                text.setCharacterLimit(4000);
                text.setValue(String.join("\n", h.lines));
                text.setValueListener(v -> {
                    h.lines = new ArrayList<>(List.of(v.split("\n", -1)));
                    changed();
                });
                addRenderableWidget(text);
            } else {
                EditBox what = new EditBox(font, lx, top, h.kind == Holo.Kind.ITEM ? lw - 76 : lw, 16, t("what"));
                what.setMaxLength(128);
                what.setValue(h.item.isEmpty() ? h.what : h.item.getString("id"));
                what.setHint(t("what." + h.kind.ordinal()).copy().withColor(DIM));
                what.setResponder(v -> {
                    h.what = v.trim();
                    h.item = new CompoundTag();
                    changed();
                });
                addRenderableWidget(what);
                if (h.kind == Holo.Kind.ITEM) {
                    button(t("hand"), lx + lw - 72, top, 72, 16, () -> set(() -> {
                        ItemStack held = minecraft.player == null ? ItemStack.EMPTY : minecraft.player.getMainHandItem();
                        if (!held.isEmpty()) {
                            h.what = BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
                            h.item = (CompoundTag) held.copyWithCount(1).save(minecraft.player.registryAccess());
                        }
                    }), t("hand.tip"));
                }
            }
            EditBox command = new EditBox(font, lx, y0 + h0() - 64, lw, 16, t("command"));
            command.setMaxLength(Holo.LINE_MAX);
            command.setHint(Component.literal(fit(t("command.hint"), lw - 10)).withColor(DIM));
            command.setTooltip(net.minecraft.client.gui.components.Tooltip.create(t("command.tip")));
            command.setValue(h.command);
            command.setResponder(v -> h.command = v);
            addRenderableWidget(command);
            // Moved a quarter of a block at a time, turned by 15 degrees
            String[] ways = {"X−", "X+", "Y−", "Y+", "Z−", "Z+", "R−", "R+"};
            int nw = (lw - 7 * 2) / 8;
            for (int i = 0; i < 8; i++) {
                int k = i;
                button(Component.literal(ways[i]), lx + i * (nw + 2), y0 + h0() - 44, nw, 16, () -> set(() -> {
                    double d = (k % 2 == 0 ? -1 : 1) * (hasShiftDown() ? 1 : .25);
                    switch (k / 2) {
                        case 0 -> h.x += d;
                        case 1 -> h.y += d;
                        case 2 -> h.z += d;
                        default -> h.yaw = Mth.wrapDegrees(h.yaw + (k == 6 ? -15 : 15));
                    }
                }), t("nudge.tip"));
            }
            // Right: how it looks
            slider("size", rx, y, half, .2, 6, h.size, v -> String.format(Locale.ROOT, "%.1f", v), v -> h.size = (float) v);
            slider("alpha", rx + half + 4, y, half, .1, 1, h.alpha, v -> Math.round(v * 100) + "", v -> h.alpha = (float) v);
            slider("range", rx, y + 20, half, 8, 128, h.range, v -> Math.round(v) + "", v -> h.range = (int) Math.round(v));
            slider("pages", rx + half + 4, y + 20, half, 1, 30, h.page, v -> Math.round(v) + "", v -> h.page = (int) Math.round(v));
            button(t("turn." + h.turn), rx, y + 40, half, 16, () -> set(() -> h.turn = (h.turn + 1) % Holo.TURNS), t("turn.tip"));
            button(t("anim." + h.anim), rx + half + 4, y + 40, half, 16, () -> set(() -> h.anim = (h.anim + 1) % Holo.ANIMS), t("anim.tip"));
            toggle("projection", rx, y + 60, half, () -> h.projection, () -> h.projection = !h.projection);
            toggle("beam", rx + half + 4, y + 60, half, () -> h.beam, () -> h.beam = !h.beam);
            toggle("back", rx, y + 80, half, () -> h.back, () -> h.back = !h.back);
            toggle("bob", rx + half + 4, y + 80, half, () -> h.bob, () -> h.bob = !h.bob);
            toggle("through", rx, y + 100, half, () -> h.through, () -> h.through = !h.through);
            toggle("on", rx + half + 4, y + 100, half, () -> h.on, () -> h.on = !h.on);
            EditBox color = new EditBox(font, rx + rw - 62, y + 122, 62, 16, t("color"));
            color.setMaxLength(7);
            color.setValue(String.format("#%06X", h.color));
            color.setResponder(v -> {
                if (v.matches("#?[0-9a-fA-F]{6}")) {
                    h.color = Integer.parseInt(v.replace("#", ""), 16);
                    changed();
                }
            });
            addRenderableWidget(color);
            // Along the bottom
            int by = y0 + h0() - 22, bw = (w - 16 - 9) / 4;
            button(t("save"), lx, by, bw, 16, () -> send("save", original, h.write()), t("save.tip"));
            button(t("here"), lx + bw + 3, by, bw, 16, () -> set(() -> here(h)), t("here.tip"));
            button(t("remove"), lx + 2 * (bw + 3), by, bw, 16, () -> send("remove", original, new CompoundTag()), null);
            button(t("back_list"), lx + 3 * (bw + 3), by, bw, 16, () -> send("menu", "", new CompoundTag()), null);
        }

        /** The panel's height (its field shares its name with the hologram). */
        private int h0() {
            return super.h;
        }

        private int swatch(int i) {
            int lw = w * 54 / 100 - 12;
            return x0 + 8 + lw + 8 + i * 13;
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            for (int i = 0; i < COLORS.length; i++) {
                if (swatch(i) + 12 < x0 + w - 72 && mx >= swatch(i) && mx < swatch(i) + 11 && my >= y0 + 148 && my < y0 + 160) {
                    int rgb = COLORS[i];
                    set(() -> h.color = rgb);
                    return true;
                }
            }
            return super.mouseClicked(mx, my, button);
        }

        /** The world stays clear behind: what is being changed is there. */
        @Override
        public void renderBackground(GuiGraphics g, int mx, int my, float partialTick) {
            g.fill(x0, y0, x0 + w, y0 + h0(), 0xC0181024);
            g.renderOutline(x0, y0, w, h0(), 0xA0DEB25C);
            g.fill(x0 + 1, y0 + 18, x0 + w - 1, y0 + 19, 0x50DEB25C);
            g.drawString(font, title, x0 + 8, y0 + 6, GOLD_LIGHT, true);
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float partialTick) {
            super.render(g, mx, my, partialTick);
            for (int i = 0; i < COLORS.length; i++) {
                if (swatch(i) + 12 < x0 + w - 72) {
                    g.fill(swatch(i), y0 + 148, swatch(i) + 11, y0 + 160, 0xFF000000 | COLORS[i]);
                    if (COLORS[i] == h.color) {
                        g.renderOutline(swatch(i) - 1, y0 + 147, 13, 14, GOLD);
                    }
                }
            }
            int rx = swatch(0), y = y0 + 168, room = y0 + h0() - 26 - y;
            if (room > 20) {
                g.enableScissor(rx, y, x0 + w - 6, y + room);
                paragraph(g, t(h.kind == Holo.Kind.TEXT ? "help.text" : "help.thing"), rx, y, x0 + w - 8 - rx, DIM);
                g.disableScissor();
            }
        }

        @Override
        public void removed() {
            HoloClient.preview(null, "");
        }
    }
}
