package com.waylays.arcanes.rp.triggers.client;

import com.waylays.arcanes.rp.triggers.TriggerActions;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * "Add a step": the kinds of steps sorted in families (sounds and music, on the screen, fear, to the player, the world,
 * Époque RP, for those who know), each a button saying what it is, with a sentence on hover saying what it does. A kind
 * chosen opens its form, all its settings at their defaults.
 */
public final class TriggerKindScreen extends TriggerUi {
    private static String group = TriggerActions.GROUPS.get(0);
    private final TriggerZoneScreen parent;

    public TriggerKindScreen(TriggerZoneScreen parent) {
        super(Component.translatable(P + "kinds.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        int gw = 96;
        int y = y0 + 24;
        for (String g : TriggerActions.GROUPS) {
            Button b = button(t("group." + g), x0 + 8, y, gw, 16, () -> {
                group = g;
                rebuildWidgets();
            }, t("group." + g + ".tip"));
            b.active = !g.equals(group);
            y += 18;
        }
        List<TriggerActions.Kind> kinds = new ArrayList<>();
        for (TriggerActions.Kind k : TriggerActions.kinds()) {
            if (k.group().equals(group)) {
                kinds.add(k);
            }
        }
        int gx = x0 + gw + 16, cw = (w - gw - 28) / 2;
        for (int i = 0; i < kinds.size(); i++) {
            TriggerActions.Kind k = kinds.get(i);
            int cx = gx + (i % 2) * (cw + 4), cy = y0 + 40 + (i / 2) * 22;
            button(Component.translatable(k.nameKey()), cx, cy, cw, 18,
                    () -> minecraft.setScreen(new TriggerStepScreen(parent, -1, TriggerActions.create(k.id()))), Component.translatable(k.tipKey()));
        }
        button(t("back"), x0 + w - 78, y0 + h - 22, 70, 16, this::onClose, null);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        super.render(g, mx, my, partialTick);
        g.drawString(font, t("group." + group), x0 + 112, y0 + 26, GOLD_LIGHT, false);
        paragraph(g, t("kinds.hint"), x0 + 112, y0 + h - 44, w - 200, DIM);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
