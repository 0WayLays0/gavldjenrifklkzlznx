package com.waylays.arcanes.rp.triggers.client;

import com.waylays.arcanes.rp.triggers.TriggerAction;
import com.waylays.arcanes.rp.triggers.TriggerActions;
import com.waylays.arcanes.rp.triggers.TriggerNet;
import com.waylays.arcanes.rp.triggers.TriggerZone;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * The form of one step: what it does in a sentence, then each of its settings as plain as can be — a list to pick from,
 * a slider, yes or no, a number with - and +, a text, a position taken from where I stand or the block I look at, a
 * sound, effect, item or particle chosen in a searchable list, a music file chosen among the staff's. A setting that only
 * matters for another one's choice (the radius, for "the players around") shows only then. "Try" does the step on me at
 * once, as set, without saving anything.
 */
public final class TriggerStepScreen extends TriggerUi {
    private static final int ROW = 20, LABEL = 108;
    private final TriggerZoneScreen parent;
    private final int index;
    private TriggerAction action;

    public TriggerStepScreen(TriggerZoneScreen parent, int index, TriggerAction action) {
        super(Component.translatable(P + "step.title", Component.translatable(P + "kind." + action.kind)));
        this.parent = parent;
        this.index = index;
        this.action = action;
    }

    private TriggerActions.Kind kind() {
        return TriggerActions.kind(action.kind);
    }

    private List<TriggerActions.Field> fields() {
        List<TriggerActions.Field> out = new ArrayList<>();
        TriggerActions.Kind k = kind();
        if (k != null) {
            for (TriggerActions.Field f : k.fields()) {
                if (f.type() != TriggerActions.Type.HIDDEN && f.shown(action)) {
                    out.add(f);
                }
            }
        }
        return out;
    }

    private int top() {
        return y0 + 48;
    }

    private int bottom() {
        return y0 + h - 28;
    }

    private void set(String key, String value) {
        action = action.with(key, value);
    }

    @Override
    protected void init() {
        super.init();
        List<TriggerActions.Field> fields = fields();
        int rows = rows(top(), bottom(), ROW);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, fields.size() - rows)));
        int wx = x0 + 8 + LABEL, ww = w - 16 - LABEL - 8;
        for (int i = 0; i < rows && scroll + i < fields.size(); i++) {
            widget(fields.get(scroll + i), wx, top() + i * ROW, ww);
        }
        int by = y0 + h - 22;
        button(t("step.ok"), x0 + 8, by, 80, 16, this::ok, t("step.ok.tip"));
        button(t("step.try"), x0 + 92, by, 80, 16, this::tryIt, t("step.try.tip"));
        button(t("cancel"), x0 + w - 78, by, 70, 16, this::onClose, null);
    }

    private void widget(TriggerActions.Field f, int x, int y, int ww) {
        String v = action.get(f.key());
        Component tip = Component.translatable(f.tipKey());
        switch (f.type()) {
            case NUMBER -> {
                button(Component.literal("-"), x, y, 16, 16, () -> step(f, -1), null);
                EditBox box = new EditBox(font, x + 18, y + 1, Math.max(30, ww - 18 - 18 - 44), 14, Component.translatable(f.labelKey()));
                box.setMaxLength(12);
                box.setValue(v);
                box.setFilter(s -> s.matches("-?[0-9]*[.,]?[0-9]*"));
                box.setResponder(s -> set(f.key(), s.replace(',', '.')));
                box.setTooltip(Tooltip.create(tip));
                addRenderableWidget(box);
                button(Component.literal("+"), x + 18 + box.getWidth() + 2, y, 16, 16, () -> step(f, 1), null);
            }
            case SLIDER -> addRenderableWidget(new Slider(x, y, ww, 16, f, TriggerActions.parse(v, f.min()))).setTooltip(Tooltip.create(tip));
            case TEXT, LONG_TEXT -> {
                EditBox box = new EditBox(font, x, y + 1, ww, 14, Component.translatable(f.labelKey()));
                box.setMaxLength(f.maxLength());
                box.setValue(v);
                box.setResponder(s -> set(f.key(), s));
                box.setTooltip(Tooltip.create(tip));
                addRenderableWidget(box);
            }
            case CHOICE -> {
                if (f.choices().size() <= 4) {
                    button(Component.translatable(f.choiceKey(v)), x, y, ww, 16, () -> {
                        int i = f.choices().indexOf(v);
                        set(f.key(), f.choices().get((i + 1) % f.choices().size()));
                        rebuildWidgets();
                    }, tip);
                } else {
                    button(Component.translatable(f.choiceKey(v)).append(" ▾"), x, y, ww, 16,
                            () -> minecraft.setScreen(TriggerPickScreen.choices(this, f, picked -> set(f.key(), picked))), tip);
                }
            }
            case TOGGLE -> button(t(v.equals("true") ? "yes" : "no"), x, y, ww, 16, () -> {
                set(f.key(), v.equals("true") ? "false" : "true");
                rebuildWidgets();
            }, tip);
            case SOUND, EFFECT, ITEM, PARTICLE -> {
                Component shown = TriggerActions.value(f, v);
                button((shown == null ? t("pick.none") : shown.copy()).append(" ▾"), x, y, ww, 16,
                        () -> minecraft.setScreen(TriggerPickScreen.registry(this, f.type(), picked -> set(f.key(), picked))), tip);
            }
            case POS -> {
                EditBox box = new EditBox(font, x, y + 1, ww - 80, 14, Component.translatable(f.labelKey()));
                box.setMaxLength(48);
                box.setValue(v);
                box.setHint(t("pos.hint"));
                box.setResponder(s -> set(f.key(), s));
                box.setTooltip(Tooltip.create(tip));
                addRenderableWidget(box);
                button(t("pos.me"), x + ww - 78, y, 38, 16, () -> position(f, false), t("pos.me.tip"));
                button(t("pos.look"), x + ww - 38, y, 38, 16, () -> position(f, true), t("pos.look.tip"));
            }
            case MUSIC -> {
                String title = action.get("titre_piste");
                Component label = v.isEmpty() ? t("music.choose") : Component.literal("♪ " + (title.isBlank() ? v.substring(0, 8) : title));
                button(label.copy().append(" ▾"), x, y, ww, 16, () -> minecraft.setScreen(TriggerPickScreen.music(this, track -> {
                    set("piste", track.hash());
                    set("titre_piste", track.title());
                })), tip);
            }
            default -> {
            }
        }
    }

    /** A number one step up or down, kept within its bounds. */
    private void step(TriggerActions.Field f, int dir) {
        double v = TriggerActions.parse(action.get(f.key()), TriggerActions.parse(f.def(), f.min()));
        double next = Math.max(f.min(), Math.min(f.max(), v + dir * f.step()));
        set(f.key(), TriggerActions.format(next));
        rebuildWidgets();
    }

    private void position(TriggerActions.Field f, boolean look) {
        Minecraft mc = Minecraft.getInstance();
        BlockPos at = null;
        if (look) {
            HitResult hit = mc.hitResult;
            if (hit instanceof BlockHitResult b && hit.getType() == HitResult.Type.BLOCK) {
                at = b.getBlockPos();
            }
        } else if (mc.player != null) {
            at = mc.player.blockPosition();
        }
        if (at == null) {
            status(t("place.no_block"), false);
            return;
        }
        set(f.key(), at.getX() + " " + at.getY() + " " + at.getZ());
        rebuildWidgets();
    }

    private void ok() {
        TriggerAction clean = TriggerActions.sanitize(action);
        parent.putStep(index, clean == null ? action : clean);
        minecraft.setScreen(parent);
    }

    private void tryIt() {
        TriggerZone z = parent.zone().copy();
        z.actions.clear();
        TriggerAction clean = TriggerActions.sanitize(action);
        z.actions.add(clean == null ? action : clean);
        PacketDistributor.sendToServer(new TriggerNet.Test(z, 0));
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        super.render(g, mx, my, partialTick);
        TriggerActions.Kind k = kind();
        if (k != null) {
            paragraph(g, Component.translatable(k.tipKey()), x0 + 10, y0 + 23, w - 20, DIM);
        }
        List<TriggerActions.Field> fields = fields();
        int rows = rows(top(), bottom(), ROW);
        for (int i = 0; i < rows && scroll + i < fields.size(); i++) {
            TriggerActions.Field f = fields.get(scroll + i);
            int y = top() + i * ROW;
            g.drawString(font, fit(Component.translatable(f.labelKey()), LABEL - 6), x0 + 10, y + 4, TEXT, false);
            if (f.type() == TriggerActions.Type.NUMBER && !f.unit().isEmpty() && !f.unit().equals("none")) {
                int ux = x0 + 8 + LABEL + Math.max(30, w - 16 - LABEL - 8 - 18 - 18 - 44) + 18 + 20;
                g.drawString(font, t("unitname." + f.unit()), ux, y + 4, DIM, false);
            }
        }
        scrollBar(g, x0 + w - 6, top(), bottom(), fields.size(), rows);
        if (fields.isEmpty()) {
            g.drawString(font, t("step.nothing_to_set"), x0 + 10, top() + 4, DIM, false);
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        return scrollBy(scrollY, fields().size(), rows(top(), bottom(), ROW));
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    /** A slider for a setting from its min to its max, moving by its step, its value and unit written on it. */
    private final class Slider extends AbstractSliderButton {
        private final TriggerActions.Field field;

        Slider(int x, int y, int sw, int sh, TriggerActions.Field field, double value) {
            super(x, y, sw, sh, Component.empty(), (value - field.min()) / Math.max(1e-9, field.max() - field.min()));
            this.field = field;
            updateMessage();
        }

        private double current() {
            double raw = field.min() + value * (field.max() - field.min());
            double step = field.step() <= 0 ? 1 : field.step();
            return Math.max(field.min(), Math.min(field.max(), Math.round(raw / step) * step));
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable(P + "unit." + (field.unit().isEmpty() ? "none" : field.unit()), TriggerActions.format(current())));
        }

        @Override
        protected void applyValue() {
            set(field.key(), TriggerActions.format(current()));
        }
    }
}
