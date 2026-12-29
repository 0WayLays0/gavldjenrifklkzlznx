package com.waylays.arcanes.rp.attributes.client;

import com.waylays.arcanes.rp.attributes.PlayerAttributes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A player's attributes, for the game masters ({@code /arcanes attributs}): a search box, then one line each: its name,
 * its base value to type (Enter, or the tick, sets it), what it comes to with all that adds to it, and the arrow that
 * puts the usual value back. What was changed is in gold and listed first.
 */
public class AttributeScreen extends Screen {
    private static final int BG = 0xF2141210, HEAD = 0xFF221D18, LINE = 0xFF3A3028, EDGE = 0xFF5A4630, GOLD = 0xFFE8B86A, TEXT = 0xFFEEE6DA,
            DIM = 0xFF9A8E80, RED = 0xFFE0705A;
    private static final int ROW = 20, TOP = 50, PAD = 8;

    private PlayerAttributes.View view;
    private String search = "";
    private int scroll, x0, y0, w, h, rows;
    /** The boxes on the screen now, with the attribute each sets. */
    private final Map<EditBox, PlayerAttributes.Line> boxes = new HashMap<>();
    private EditBox searchBox;

    private AttributeScreen(PlayerAttributes.View view) {
        super(Component.translatable("rp.arcanes_oublies.attributes.title", view.name()));
        this.view = view;
    }

    /** From the server: the screen opened, or (already open) brought up to date. */
    public static void show(PlayerAttributes.View v) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof AttributeScreen open && open.view.player().equals(v.player())) {
            open.view = v;
            open.rebuildWidgets();
        } else if (!v.refresh()) {
            mc.setScreen(new AttributeScreen(v));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static Component name(PlayerAttributes.Line l) {
        ResourceLocation id = ResourceLocation.tryParse(l.id());
        Attribute a = id == null ? null : BuiltInRegistries.ATTRIBUTE.get(id);
        return a == null ? Component.literal(l.id()) : Component.translatable(a.getDescriptionId());
    }

    private static boolean changed(PlayerAttributes.Line l) {
        return Math.abs(l.base() - l.usual()) > 1e-6;
    }

    /** What the search leaves: the changed ones first. */
    private List<PlayerAttributes.Line> shown() {
        String s = search.strip().toLowerCase(Locale.ROOT);
        List<PlayerAttributes.Line> out = new ArrayList<>();
        for (int pass = 0; pass < 2; pass++) {
            for (PlayerAttributes.Line l : view.lines()) {
                if (changed(l) == (pass == 0) && (s.isEmpty() || l.id().contains(s) || name(l).getString().toLowerCase(Locale.ROOT).contains(s))) {
                    out.add(l);
                }
            }
        }
        return out;
    }

    private static String number(double v) {
        String s = String.format(Locale.ROOT, "%.4f", v);
        s = s.contains(".") ? s.replaceAll("0+$", "").replaceAll("\\.$", "") : s;
        return s.equals("-0") ? "0" : s;
    }

    /** The number typed, or NaN. */
    private static double typed(String s) {
        try {
            return Double.parseDouble(s.strip().replace(',', '.'));
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    @Override
    protected void init() {
        w = Mth.clamp(width - 20, 300, 420);
        rows = Math.max(3, (height - 16 - TOP - 12) / ROW);
        h = TOP + rows * ROW + 12;
        x0 = (width - w) / 2;
        y0 = Math.max(4, (height - h) / 2);
        searchBox = new EditBox(font, x0 + PAD, y0 + 26, w - 2 * PAD, 16, Component.translatable("rp.arcanes_oublies.attributes.search"));
        searchBox.setHint(Component.translatable("rp.arcanes_oublies.attributes.search").withColor(DIM & 0xFFFFFF));
        searchBox.setValue(search);
        searchBox.setResponder(s -> {
            if (!s.equals(search)) {
                search = s;
                scroll = 0;
                fill();
            }
        });
        addRenderableWidget(searchBox);
        fill();
    }

    /** The lines' boxes and buttons, for what is shown now. */
    private void fill() {
        for (var child : List.copyOf(children())) {
            if (child != searchBox) {
                removeWidget(child);
            }
        }
        boxes.clear();
        List<PlayerAttributes.Line> list = shown();
        scroll = Mth.clamp(scroll, 0, Math.max(0, list.size() - rows));
        for (int i = 0; i < rows && i + scroll < list.size(); i++) {
            PlayerAttributes.Line l = list.get(i + scroll);
            int y = y0 + TOP + i * ROW, right = x0 + w - PAD;
            EditBox box = new EditBox(font, right - 150, y + 1, 58, 16, name(l));
            box.setMaxLength(16);
            box.setValue(number(l.base()));
            box.moveCursorToStart(false);
            box.setTextColor(changed(l) ? GOLD : TEXT);
            box.setResponder(s -> {
                double v = typed(s);
                box.setTextColor(Double.isNaN(v) || v < l.min() || v > l.max() ? RED : Math.abs(v - l.usual()) > 1e-6 ? GOLD : TEXT);
            });
            box.setTooltip(Tooltip.create(Component.translatable("rp.arcanes_oublies.attributes.tip", l.id(), number(l.usual()), number(l.min()), number(l.max()))));
            boxes.put(box, l);
            addRenderableWidget(box);
            addRenderableWidget(Button.builder(Component.literal("✔"), b -> send(box)).bounds(right - 89, y + 1, 16, 16)
                    .tooltip(Tooltip.create(Component.translatable("rp.arcanes_oublies.attributes.apply"))).build());
            Button back = Button.builder(Component.literal("↺"), b -> PacketDistributor.sendToServer(new PlayerAttributes.Edit(view.player(), l.id(), 0, true)))
                    .bounds(right - 71, y + 1, 16, 16).tooltip(Tooltip.create(Component.translatable("rp.arcanes_oublies.attributes.reset"))).build();
            back.active = changed(l);
            addRenderableWidget(back);
        }
    }

    private void send(EditBox box) {
        PlayerAttributes.Line l = boxes.get(box);
        double v = typed(box.getValue());
        if (l != null && !Double.isNaN(v)) {
            PacketDistributor.sendToServer(new PlayerAttributes.Edit(view.player(), l.id(), Mth.clamp(v, l.min(), l.max()), false));
        }
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if ((key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) && getFocused() instanceof EditBox box && boxes.containsKey(box)) {
            send(box);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        int max = Math.max(0, shown().size() - rows), next = Mth.clamp(scroll - (int) Math.signum(dy) * 3, 0, max);
        if (next != scroll) {
            scroll = next;
            fill();
        }
        return true;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fillGradient(0, 0, width, height, 0x90000000, 0xB8000000);
        g.fill(x0 - 1, y0 - 1, x0 + w + 1, y0 + h + 1, EDGE);
        g.fill(x0, y0, x0 + w, y0 + h, BG);
        g.fill(x0, y0, x0 + w, y0 + 20, HEAD);
        g.fill(x0, y0 + 20, x0 + w, y0 + 21, LINE);
        g.drawString(font, title, x0 + PAD, y0 + 6, GOLD, false);
        List<PlayerAttributes.Line> list = shown();
        if (list.isEmpty()) {
            g.drawCenteredString(font, Component.translatable("rp.arcanes_oublies.attributes.none"), x0 + w / 2, y0 + TOP + 12, DIM);
        }
        for (int i = 0; i < rows && i + scroll < list.size(); i++) {
            PlayerAttributes.Line l = list.get(i + scroll);
            int y = y0 + TOP + i * ROW, right = x0 + w - PAD;
            if (i % 2 == 0) {
                g.fill(x0 + 2, y - 1, x0 + w - 2, y + ROW - 1, 0x18FFFFFF);
            }
            String name = name(l).getString();
            int room = right - 156 - x0 - PAD;
            if (font.width(name) > room) {
                name = font.plainSubstrByWidth(name, room - font.width("…")) + "…";
            }
            g.drawString(font, name, x0 + PAD, y + 5, changed(l) ? GOLD : TEXT, false);
            g.drawString(font, "= " + number(l.value()), right - 51, y + 5, DIM, false);
        }
        // Where the list is, down its side
        if (list.size() > rows) {
            int all = rows * ROW, knob = Math.max(8, all * rows / list.size());
            int at = (all - knob) * scroll / (list.size() - rows);
            g.fill(x0 + w - 3, y0 + TOP + at, x0 + w - 1, y0 + TOP + at + knob, EDGE);
        }
    }
}
