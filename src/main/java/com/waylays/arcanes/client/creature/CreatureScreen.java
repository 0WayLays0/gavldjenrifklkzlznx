package com.waylays.arcanes.client.creature;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.waylays.arcanes.client.model.CreatureModel;
import com.waylays.arcanes.entity.creature.CreatureMob;
import com.waylays.arcanes.entity.creature.CreatureNet;
import com.waylays.arcanes.entity.creature.CreatureProfile;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * /creature: everything about the addon's creatures, kind by kind. On the left, the creatures and every animation of
 * the one chosen; in the middle, the creature itself playing the animation chosen (drag to turn it, scroll to bring it
 * closer); on the right, its profile in tabs: its stats, how often it dodges, whether it attacks on sight, whether it
 * fights with its own moves or as a plain mob with what it holds, its name; each of its moves (on or off, its cooldown,
 * its wind-up, its recovery, at what range and how often it uses it); the spells it casts (what for, at what level,
 * range and cooldown: the creature's AI chooses when); the effects its blows leave and those it always carries; what it
 * holds and wears; what it drops. Saved for every creature of the kind, at once; "Default" gives it back its own design.
 */
public class CreatureScreen extends Screen {
    private static final int BG = 0xF2121016, PANEL = 0xFF1A1720, HEAD = 0xFF24202C, LINE = 0xFF3A3346, ACCENT = 0xFFB98CFF;
    private static final int TEXT = 0xFFEEE8F6, DIM = 0xFF968CA6, GREEN = 0xFF8CD47A, RED = 0xFFE0705A, FIELD = 0xFF0C0A10;
    private static final int ROW = 16;

    private enum Tab { STATS, MOVES, SPELLS, EFFECTS, GEAR, LOOT }

    private enum Pick { ITEM, EFFECT, SPELL }

    private record Label(int x, int y, Component text, int color) {}

    private final List<String> kinds;
    private final JsonObject saved;
    private final Map<String, CreatureProfile> drafts = new HashMap<>();
    private final Map<String, Boolean> dirty = new HashMap<>();
    private final List<Label> labels = new ArrayList<>();
    private int kind;
    private Tab tab = Tab.STATS;
    private int scroll, clipScroll;
    @Nullable
    private LivingEntity preview;
    private List<String> clips = List.of();
    private String clip = "IDLE";
    private float yaw = 200, pitch = -8, zoom = 1;
    private boolean turning;
    private int x0, y0, w, h, listX, listW, viewX, viewW, rightX, rightW, top, bottom;
    // The list one picks an item, an effect or a spell from, and where the choice goes
    @Nullable
    private Pick picking;
    @Nullable
    private Consumer<String> picked;
    private String search = "";
    private int pickScroll;
    private List<String[]> pickAll = List.of();
    private List<String[]> pickShown = List.of();
    private Component status = Component.empty();
    private int statusColor = DIM;

    CreatureScreen(List<String> kinds, JsonObject saved) {
        super(Component.translatable("gui.arcanes_oublies.creature.title"));
        this.kinds = kinds;
        this.saved = saved;
        choose(0);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---------------------------------------------------------------- the creature chosen

    private String kindId() {
        return kinds.get(kind);
    }

    @Nullable
    private EntityType<?> type() {
        ResourceLocation id = ResourceLocation.tryParse(kindId());
        return id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
    }

    private CreatureProfile draft() {
        return drafts.computeIfAbsent(kindId(), k -> CreatureProfile.read(saved.has(k) && saved.get(k).isJsonObject() ? saved.getAsJsonObject(k) : null));
    }

    private void changed() {
        dirty.put(kindId(), true);
    }

    private void choose(int index) {
        kind = Mth.clamp(index, 0, kinds.size() - 1);
        scroll = 0;
        clipScroll = 0;
        preview = null;
        clips = List.of();
        Minecraft mc = Minecraft.getInstance();
        EntityType<?> type = type();
        if (type != null && mc.level != null) {
            Entity e = type.create(mc.level);
            if (e instanceof LivingEntity living) {
                preview = living;
                EntityRenderer<?> r = mc.getEntityRenderDispatcher().getRenderer(living);
                if (r instanceof LivingEntityRenderer<?, ?> lr && lr.getModel() instanceof CreatureModel<?> model) {
                    clips = new ArrayList<>(model.clips().keySet());
                }
            }
        }
        clip = clips.contains("IDLE") ? "IDLE" : clips.isEmpty() ? "" : clips.get(0);
        if (preview instanceof CreatureMob mob) {
            mob.setPreviewClip(clip.isEmpty() ? null : clip);
        }
    }

    @Nullable
    private CreatureMob mob() {
        return preview instanceof CreatureMob m ? m : null;
    }

    @Override
    public void tick() {
        if (preview != null) {
            preview.tickCount++;
        }
    }

    void saved(String kindId, boolean ok) {
        if (ok) {
            dirty.put(kindId, false);
            CreatureProfile p = drafts.get(kindId);
            saved.add(kindId, p == null ? new JsonObject() : p.write());
        }
        status = Component.translatable(ok ? "gui.arcanes_oublies.creature.saved" : "gui.arcanes_oublies.creature.not_saved");
        statusColor = ok ? GREEN : RED;
    }

    private void save() {
        PacketDistributor.sendToServer(new CreatureNet.Save(kindId(), draft().write().toString()));
    }

    private void reset() {
        drafts.put(kindId(), new CreatureProfile());
        PacketDistributor.sendToServer(new CreatureNet.Save(kindId(), "{}"));
        refresh();
    }

    // ---------------------------------------------------------------- for the client smoke test

    public int kindCount() {
        return kinds.size();
    }

    public int clipCount() {
        return clips.size();
    }

    /** Shows creature {@code index}, tab {@code tabIndex} and the clip {@code name} (when it has it), as clicks would. */
    public void show(int index, int tabIndex, @Nullable String name) {
        choose(index);
        tab = Tab.values()[Math.floorMod(tabIndex, Tab.values().length)];
        picking = null;
        if (name != null && clips.contains(name)) {
            clip = name;
            CreatureMob m = mob();
            if (m != null) {
                m.setPreviewClip(name);
            }
        }
        refresh();
    }

    // ---------------------------------------------------------------- layout and widgets

    private void refresh() {
        clearWidgets();
        pickButtons.clear();
        init();
    }

    private final class Flat extends Button {
        private final int accent;

        Flat(int x, int y, int bw, int bh, Component msg, OnPress press, int accent) {
            super(x, y, bw, bh, msg, press, DEFAULT_NARRATION);
            this.accent = accent;
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            boolean hover = isHoveredOrFocused() && active;
            g.fill(getX(), getY(), getX() + width, getY() + height, hover ? accent : LINE);
            g.fill(getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1, hover ? 0xFF332B40 : HEAD);
            int color = active ? (hover ? 0xFFFFFFFF : accent) : DIM;
            int tw = font.width(getMessage());
            if (tw <= width - 4) {
                g.drawCenteredString(font, getMessage(), getX() + width / 2, getY() + (height - 8) / 2, color);
            } else {
                // Too long for the button: from its left edge, cut at its right edge
                g.enableScissor(getX() + 2, getY(), getX() + width - 2, getY() + height);
                g.drawString(font, getMessage(), getX() + 2, getY() + (height - 8) / 2, color);
                g.disableScissor();
            }
        }
    }

    private Flat button(int x, int y, int bw, Component msg, Button.OnPress press, int accent, @Nullable Component tip) {
        Flat f = new Flat(x, y, bw, ROW - 2, msg, press, accent);
        if (tip != null) {
            f.setTooltip(Tooltip.create(tip));
        }
        addRenderableWidget(f);
        return f;
    }

    private EditBox field(int x, int y, int fw, String value, String hint, boolean numeric, Consumer<String> to) {
        EditBox e = new EditBox(font, x + 2, y + 3, fw - 4, 10, Component.empty());
        e.setBordered(false);
        e.setMaxLength(numeric ? 8 : 64);
        e.setValue(value);
        e.setTextColor(TEXT);
        if (!hint.isEmpty()) {
            e.setHint(Component.literal(hint).withColor(DIM));
        }
        if (numeric) {
            e.setFilter(s -> s.matches("-?[0-9.,]*"));
        }
        e.setResponder(to);
        addRenderableWidget(e);
        boxes.add(new int[] {x, y, fw});
        return e;
    }

    private final List<int[]> boxes = new ArrayList<>();

    private void label(int x, int y, Component text, int color) {
        // Never past the right edge of the window
        labels.add(new Label(x, y, fit(text, x0 + w - 6 - x), color));
    }

    /** {@code text} cut to {@code maxW} pixels (with an ellipsis). */
    private Component fit(Component text, int maxW) {
        String str = text.getString();
        if (font.width(str) <= maxW) {
            return text;
        }
        return Component.literal(font.plainSubstrByWidth(str, Math.max(0, maxW - font.width("…"))) + "…");
    }

    private static Component tr(String key, Object... args) {
        return Component.translatable("gui.arcanes_oublies.creature." + key, args);
    }

    @Override
    protected void init() {
        labels.clear();
        boxes.clear();
        w = Math.min(width - 8, 540);
        h = Math.min(height - 8, 300);
        x0 = (width - w) / 2;
        y0 = (height - h) / 2;
        listX = x0 + 6;
        listW = w < 480 ? 80 : 96;
        viewX = listX + listW + 6;
        viewW = Mth.clamp(w / 4, 92, 160);
        rightX = viewX + viewW + 6;
        rightW = x0 + w - 6 - rightX;
        top = y0 + 20;
        bottom = y0 + h - 22;
        // The creatures
        for (int i = 0; i < kinds.size(); i++) {
            int k = i;
            ResourceLocation id = ResourceLocation.tryParse(kinds.get(i));
            EntityType<?> t = id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
            Component name = t == null ? Component.literal(kinds.get(i)) : Component.translatable(t.getDescriptionId());
            if (Boolean.TRUE.equals(dirty.get(kinds.get(i)))) {
                name = Component.literal("• ").append(name);
            }
            button(listX, top + 10 + i * ROW, listW, name, b -> {
                choose(k);
                picking = null;
                refresh();
            }, i == kind ? GREEN : ACCENT, null);
        }
        // Its animations
        int clipsTop = clipsTop();
        int shown = Math.max(1, (bottom - clipsTop) / (ROW - 2));
        clipScroll = Mth.clamp(clipScroll, 0, Math.max(0, clips.size() - shown));
        for (int i = clipScroll; i < Math.min(clips.size(), clipScroll + shown); i++) {
            String c = clips.get(i);
            Flat f = new Flat(listX, clipsTop + (i - clipScroll) * (ROW - 2), listW, ROW - 3, clipLabel(c), b -> {
                clip = c;
                CreatureMob m = mob();
                if (m != null) {
                    m.setPreviewClip(c);
                }
                if (preview != null) {
                    preview.tickCount = 0;
                }
                refresh();
            }, c.equals(clip) ? GREEN : ACCENT);
            addRenderableWidget(f);
        }
        // The tabs
        Tab[] tabs = Tab.values();
        int tw = rightW / tabs.length;
        for (int i = 0; i < tabs.length; i++) {
            Tab t = tabs[i];
            button(rightX + i * tw, top, tw - 1, tr("tab." + t.name().toLowerCase(Locale.ROOT)), b -> {
                tab = t;
                scroll = 0;
                picking = null;
                refresh();
            }, t == tab ? GREEN : ACCENT, null);
        }
        if (picking != null) {
            initPicker();
        } else {
            switch (tab) {
                case STATS -> initStats();
                case MOVES -> initMoves();
                case SPELLS -> initSpells();
                case EFFECTS -> initEffects();
                case GEAR -> initGear();
                case LOOT -> initLoot();
            }
        }
        // Save, default, close
        int by = y0 + h - 18;
        button(x0 + w - 6 - 70, by, 70, tr("close"), b -> onClose(), DIM, null);
        button(x0 + w - 6 - 146, by, 72, tr("default"), b -> reset(), RED, tr("default.tip"));
        button(x0 + w - 6 - 222, by, 72, tr("save"), b -> save(), GREEN, tr("save.tip"));
    }

    private int clipsTop() {
        return top + 10 + kinds.size() * ROW + 14;
    }

    private int contentTop() {
        return top + ROW + 4;
    }

    /** The rows a tab can show at once. */
    private int rows() {
        return Math.max(1, (bottom - contentTop()) / ROW);
    }

    /** The y of row {@code i} counting the scroll, or -1 when it is out of sight. */
    private int rowY(int i) {
        int r = i - scroll;
        return r < 0 || r >= rows() ? -1 : contentTop() + r * ROW;
    }

    private static String num(double v) {
        if (Math.abs(v - Math.rint(v)) < 1.0E-6) {
            return String.valueOf((long) Math.rint(v));
        }
        String s = String.format(Locale.ROOT, "%.2f", v);
        return s.replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    private static double parse(String s, double fallback) {
        try {
            return s.isBlank() ? fallback : Double.parseDouble(s.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    // ---------------------------------------------------------------- stats

    private double ownStat(String key) {
        EntityType<?> type = type();
        Holder<Attribute> a = CreatureMob.ATTRIBUTES.get(key);
        if (type == null || a == null) {
            return 0;
        }
        @SuppressWarnings("unchecked")
        EntityType<? extends LivingEntity> lt = (EntityType<? extends LivingEntity>) type;
        try {
            return DefaultAttributes.hasSupplier(lt) && DefaultAttributes.getSupplier(lt).hasAttribute(a)
                    ? DefaultAttributes.getSupplier(lt).getBaseValue(a) : a.value().getDefaultValue();
        } catch (RuntimeException e) {
            return a.value().getDefaultValue();
        }
    }

    private void initStats() {
        CreatureProfile p = draft();
        int labelW = Math.min(96, rightW / 2), fx = rightX + labelW, fw = Math.min(54, rightW - labelW - 12);
        int i = 0;
        for (String key : CreatureProfile.STATS) {
            int y = rowY(i++);
            if (y < 0) {
                continue;
            }
            label(rightX, y + 3, fit(tr("stat." + key), labelW - 4), TEXT);
            Double v = p.stats.get(key);
            field(fx, y, fw, v == null ? "" : num(v), num(ownStat(key)), true, s -> {
                double d = parse(s, Double.NaN);
                if (Double.isNaN(d)) {
                    p.stats.remove(key);
                } else {
                    p.stats.put(key, d);
                }
                changed();
            });
        }
        int y = rowY(i++);
        if (y >= 0) {
            label(rightX, y + 3, tr("dodge"), TEXT);
            CreatureMob m = mob();
            field(fx, y, fw, p.dodge < 0 ? "" : num(p.dodge * 100), m == null ? "" : num(m.ownDodge() * 100), true, s -> {
                double d = parse(s, Double.NaN);
                p.dodge = Double.isNaN(d) ? -1 : Mth.clamp(d / 100, 0, 1);
                changed();
            });
            label(fx + fw + 4, y + 3, Component.literal("%"), DIM);
        }
        y = rowY(i++);
        if (y >= 0) {
            label(rightX, y + 3, tr("hostility"), TEXT);
            button(fx, y, rightW - labelW, tr("hostility." + p.hostility.name().toLowerCase(Locale.ROOT)), b -> {
                CreatureProfile.Hostility[] all = CreatureProfile.Hostility.values();
                p.hostility = all[(p.hostility.ordinal() + 1) % all.length];
                changed();
                refresh();
            }, ACCENT, tr("hostility.tip"));
        }
        y = rowY(i++);
        if (y >= 0) {
            label(rightX, y + 3, tr("mode"), TEXT);
            button(fx, y, rightW - labelW, tr("mode." + p.mode.name().toLowerCase(Locale.ROOT)), b -> {
                p.mode = p.mode == CreatureProfile.Mode.MOVES ? CreatureProfile.Mode.PLAIN : CreatureProfile.Mode.MOVES;
                changed();
                refresh();
            }, p.mode == CreatureProfile.Mode.PLAIN ? RED : ACCENT, tr("mode.tip"));
        }
        y = rowY(i++);
        if (y >= 0) {
            label(rightX, y + 3, tr("name"), TEXT);
            field(fx, y, rightW - labelW, p.name, "", false, s -> {
                p.name = s;
                changed();
            });
        }
    }

    // ---------------------------------------------------------------- moves

    private static final int[] MOVE_COLS = {0, 14, 26, 26, 26, 26, 26, 24};
    private static final int[] MOVE_COLS_NARROW = {0, 13, 21, 21, 21, 21, 21, 19};
    private static final String[] MOVE_HEADS = {"on", "cooldown", "prepare", "recover", "near", "far", "weight"};

    private void initMoves() {
        CreatureMob m = mob();
        CreatureProfile p = draft();
        if (m == null) {
            return;
        }
        int[] cols = rightW < 260 ? MOVE_COLS_NARROW : MOVE_COLS;
        int nameW = rightW - 2 - sum(cols);
        int hx = rightX + nameW;
        int hy = contentTop() - 1;
        label(rightX, hy + 3, tr("move"), DIM);
        for (int c = 0; c < MOVE_HEADS.length; c++) {
            label(hx + 1, hy + 3, tr("col." + MOVE_HEADS[c]), DIM);
            hx += cols[c + 1];
        }
        int i = 1;
        for (CreatureMob.MoveDef d : m.moves()) {
            int y = rowY(i++);
            if (y < 0) {
                continue;
            }
            CreatureProfile.MoveTune t = p.moves.getOrDefault(d.id(), new CreatureProfile.MoveTune(null, 0, 0, 0, 0, 0, 0));
            boolean on = t.enabled() == null || t.enabled();
            label(rightX, y + 3, fit(moveName(d.id()), nameW - 3), on ? TEXT : DIM);
            int x = rightX + nameW;
            button(x, y, cols[1] - 1, Component.literal(on ? "✔" : "✘"), b -> {
                tune(p, d.id(), new CreatureProfile.MoveTune(on ? Boolean.FALSE : null, t.cooldown(), t.prepare(), t.recover(), t.near(), t.far(), t.weight()));
                refresh();
            }, on ? GREEN : RED, tr("col.on.tip"));
            x += cols[1];
            field(x, y, cols[2] - 1, t.cooldown() > 0 ? num(t.cooldown() / 20.0) : "", num(d.cooldown() / 20.0), true,
                    s -> tune(p, d.id(), with(p, d.id(), "cooldown", seconds(s))));
            x += cols[2];
            field(x, y, cols[3] - 1, t.prepare() > 0 ? num(t.prepare() / 20.0) : "", num(d.prepare() / 20.0), true,
                    s -> tune(p, d.id(), with(p, d.id(), "prepare", seconds(s))));
            x += cols[3];
            field(x, y, cols[4] - 1, t.recover() > 0 ? num(t.recover() / 20.0) : "", num(d.recover() / 20.0), true,
                    s -> tune(p, d.id(), with(p, d.id(), "recover", seconds(s))));
            x += cols[4];
            field(x, y, cols[5] - 1, t.near() > 0 ? num(t.near()) : "", num(d.near()), true,
                    s -> tune(p, d.id(), with(p, d.id(), "near", Math.max(0, parse(s, 0)))));
            x += cols[5];
            field(x, y, cols[6] - 1, t.far() > 0 ? num(t.far()) : "", num(d.far()), true,
                    s -> tune(p, d.id(), with(p, d.id(), "far", Math.max(0, parse(s, 0)))));
            x += cols[6];
            field(x, y, cols[7] - 1, t.weight() > 0 ? String.valueOf(t.weight()) : "", String.valueOf(d.weight()), true,
                    s -> tune(p, d.id(), with(p, d.id(), "weight", Math.max(0, Math.round(parse(s, 0))))));
        }
        int y = rowY(i++);
        if (y >= 0) {
            label(rightX, y + 3, tr("moves.help"), DIM);
        }
        y = rowY(i);
        if (y >= 0 && p.mode == CreatureProfile.Mode.PLAIN) {
            label(rightX, y + 3, tr("moves.plain"), RED);
        }
    }

    private static int sum(int[] a) {
        int s = 0;
        for (int v : a) {
            s += v;
        }
        return s;
    }

    private static int seconds(String s) {
        return (int) Math.max(0, Math.round(parse(s, 0) * 20));
    }

    private static CreatureProfile.MoveTune with(CreatureProfile p, String id, String field, double v) {
        CreatureProfile.MoveTune t = p.moves.getOrDefault(id, new CreatureProfile.MoveTune(null, 0, 0, 0, 0, 0, 0));
        return new CreatureProfile.MoveTune(t.enabled(),
                field.equals("cooldown") ? (int) v : t.cooldown(), field.equals("prepare") ? (int) v : t.prepare(),
                field.equals("recover") ? (int) v : t.recover(), field.equals("near") ? v : t.near(), field.equals("far") ? v : t.far(),
                field.equals("weight") ? (int) v : t.weight());
    }

    private void tune(CreatureProfile p, String id, CreatureProfile.MoveTune t) {
        if (t.enabled() == null && t.cooldown() <= 0 && t.prepare() <= 0 && t.recover() <= 0 && t.near() <= 0 && t.far() <= 0 && t.weight() <= 0) {
            p.moves.remove(id);
        } else {
            p.moves.put(id, t);
        }
        changed();
    }

    private Component moveName(String id) {
        String key = "gui.arcanes_oublies.creature.move." + id.toLowerCase(Locale.ROOT);
        return net.minecraft.client.resources.language.I18n.exists(key) ? Component.translatable(key) : Component.literal(id);
    }

    private Component clipLabel(String c) {
        if (c.startsWith("PREPARE_")) {
            return tr("clip.prepare", moveName(c.substring("PREPARE_".length())));
        }
        String key = "gui.arcanes_oublies.creature.clip." + c.toLowerCase(Locale.ROOT);
        return net.minecraft.client.resources.language.I18n.exists(key) ? Component.translatable(key) : moveName(c);
    }

    // ---------------------------------------------------------------- spells

    private void initSpells() {
        CreatureProfile p = draft();
        int idW = rightW - 2 - (22 + 54 + 30 + 26 + 26 + 14);
        int hy = contentTop() - 1;
        int hx = rightX;
        label(hx, hy + 3, tr("spell"), DIM);
        hx += idW;
        for (String[] col : new String[][] {{"level", "22"}, {"role", "54"}, {"cooldown", "30"}, {"min", "26"}, {"max", "26"}}) {
            label(hx + 1, hy + 3, tr("col." + col[0]), DIM);
            hx += Integer.parseInt(col[1]);
        }
        for (int i = 0; i < p.spells.size(); i++) {
            int y = rowY(i + 1);
            if (y < 0) {
                continue;
            }
            int k = i;
            CreatureProfile.SpellEntry s = p.spells.get(i);
            int x = rightX;
            button(x, y, idW - 1, Component.literal(shortId(s.id())), b -> pick(Pick.SPELL, id -> {
                CreatureProfile.SpellEntry o = p.spells.get(k);
                p.spells.set(k, new CreatureProfile.SpellEntry(id, o.level(), o.role(), o.cooldown(), o.min(), o.max()));
                changed();
            }), ACCENT, Component.literal(s.id()));
            x += idW;
            field(x, y, 21, String.valueOf(s.level()), "1", true, v -> {
                CreatureProfile.SpellEntry o = p.spells.get(k);
                p.spells.set(k, new CreatureProfile.SpellEntry(o.id(), Math.max(1, (int) parse(v, 1)), o.role(), o.cooldown(), o.min(), o.max()));
                changed();
            });
            x += 22;
            button(x, y, 53, tr("role." + s.role().name().toLowerCase(Locale.ROOT)), b -> {
                CreatureProfile.SpellEntry o = p.spells.get(k);
                CreatureProfile.Role[] all = CreatureProfile.Role.values();
                p.spells.set(k, new CreatureProfile.SpellEntry(o.id(), o.level(), all[(o.role().ordinal() + 1) % all.length], o.cooldown(), o.min(), o.max()));
                changed();
                refresh();
            }, ACCENT, tr("role.tip"));
            x += 54;
            field(x, y, 29, num(s.cooldown() / 20.0), "", true, v -> {
                CreatureProfile.SpellEntry o = p.spells.get(k);
                p.spells.set(k, new CreatureProfile.SpellEntry(o.id(), o.level(), o.role(), seconds(v), o.min(), o.max()));
                changed();
            });
            x += 30;
            field(x, y, 25, num(s.min()), "0", true, v -> {
                CreatureProfile.SpellEntry o = p.spells.get(k);
                p.spells.set(k, new CreatureProfile.SpellEntry(o.id(), o.level(), o.role(), o.cooldown(), Math.max(0, parse(v, 0)), o.max()));
                changed();
            });
            x += 26;
            field(x, y, 25, num(s.max()), "16", true, v -> {
                CreatureProfile.SpellEntry o = p.spells.get(k);
                p.spells.set(k, new CreatureProfile.SpellEntry(o.id(), o.level(), o.role(), o.cooldown(), o.min(), Math.max(0, parse(v, 16))));
                changed();
            });
            x += 26;
            button(x, y, 13, Component.literal("✘"), b -> {
                p.spells.remove(k);
                changed();
                refresh();
            }, RED, tr("remove"));
        }
        int y = rowY(p.spells.size() + 1);
        if (y >= 0) {
            button(rightX, y, 120, tr("spell.add"), b -> pick(Pick.SPELL, id -> {
                p.spells.add(new CreatureProfile.SpellEntry(id, 1, CreatureProfile.Role.ATTACK, 100, 0, 16));
                changed();
            }), GREEN, null);
        }
        y = rowY(p.spells.size() + 2);
        if (y >= 0) {
            label(rightX, y + 3, tr("spell.note"), DIM);
        }
    }

    // ---------------------------------------------------------------- effects

    private void initEffects() {
        CreatureProfile p = draft();
        int idW = rightW - 2 - (30 + 22 + 26 + 14);
        int row = 0;
        int y = rowY(row++);
        if (y >= 0) {
            label(rightX, y + 3, tr("effects.on_hit"), ACCENT);
            label(rightX + idW + 1, y + 3, tr("col.seconds"), DIM);
            label(rightX + idW + 31, y + 3, tr("col.level"), DIM);
            label(rightX + idW + 53, y + 3, tr("col.chance"), DIM);
        }
        for (int i = 0; i < p.onHit.size(); i++) {
            y = rowY(row++);
            if (y < 0) {
                continue;
            }
            int k = i;
            CreatureProfile.EffectEntry e = p.onHit.get(i);
            int x = rightX;
            button(x, y, idW - 1, effectName(e.id()), b -> pick(Pick.EFFECT, id -> {
                CreatureProfile.EffectEntry o = p.onHit.get(k);
                p.onHit.set(k, new CreatureProfile.EffectEntry(id, o.seconds(), o.amplifier(), o.chance()));
                changed();
            }), ACCENT, Component.literal(e.id()));
            x += idW;
            field(x, y, 29, String.valueOf(e.seconds()), "5", true, v -> {
                CreatureProfile.EffectEntry o = p.onHit.get(k);
                p.onHit.set(k, new CreatureProfile.EffectEntry(o.id(), Math.max(1, (int) parse(v, 5)), o.amplifier(), o.chance()));
                changed();
            });
            x += 30;
            field(x, y, 21, String.valueOf(e.amplifier() + 1), "1", true, v -> {
                CreatureProfile.EffectEntry o = p.onHit.get(k);
                p.onHit.set(k, new CreatureProfile.EffectEntry(o.id(), o.seconds(), Math.max(0, (int) parse(v, 1) - 1), o.chance()));
                changed();
            });
            x += 22;
            field(x, y, 25, num(e.chance() * 100), "100", true, v -> {
                CreatureProfile.EffectEntry o = p.onHit.get(k);
                p.onHit.set(k, new CreatureProfile.EffectEntry(o.id(), o.seconds(), o.amplifier(), Mth.clamp(parse(v, 100) / 100, 0, 1)));
                changed();
            });
            x += 26;
            button(x, y, 13, Component.literal("✘"), b -> {
                p.onHit.remove(k);
                changed();
                refresh();
            }, RED, tr("remove"));
        }
        y = rowY(row++);
        if (y >= 0) {
            button(rightX, y, 120, tr("effects.add"), b -> pick(Pick.EFFECT, id -> {
                p.onHit.add(new CreatureProfile.EffectEntry(id, 5, 0, 1));
                changed();
            }), GREEN, null);
        }
        row++;
        y = rowY(row++);
        if (y >= 0) {
            label(rightX, y + 3, tr("effects.permanent"), ACCENT);
            label(rightX + idW + 31, y + 3, tr("col.level"), DIM);
        }
        for (int i = 0; i < p.permanent.size(); i++) {
            y = rowY(row++);
            if (y < 0) {
                continue;
            }
            int k = i;
            CreatureProfile.EffectEntry e = p.permanent.get(i);
            button(rightX, y, idW + 29, effectName(e.id()), b -> pick(Pick.EFFECT, id -> {
                CreatureProfile.EffectEntry o = p.permanent.get(k);
                p.permanent.set(k, new CreatureProfile.EffectEntry(id, o.seconds(), o.amplifier(), 1));
                changed();
            }), ACCENT, Component.literal(e.id()));
            field(rightX + idW + 30, y, 21, String.valueOf(e.amplifier() + 1), "1", true, v -> {
                CreatureProfile.EffectEntry o = p.permanent.get(k);
                p.permanent.set(k, new CreatureProfile.EffectEntry(o.id(), o.seconds(), Math.max(0, (int) parse(v, 1) - 1), 1));
                changed();
            });
            button(rightX + idW + 78, y, 13, Component.literal("✘"), b -> {
                p.permanent.remove(k);
                changed();
                refresh();
            }, RED, tr("remove"));
        }
        y = rowY(row);
        if (y >= 0) {
            button(rightX, y, 120, tr("effects.add"), b -> pick(Pick.EFFECT, id -> {
                p.permanent.add(new CreatureProfile.EffectEntry(id, 1, 0, 1));
                changed();
            }), GREEN, null);
        }
    }

    private static Component effectName(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        MobEffect e = rl == null ? null : BuiltInRegistries.MOB_EFFECT.getOptional(rl).orElse(null);
        return e == null ? Component.literal(id) : e.getDisplayName();
    }

    private static String shortId(String id) {
        return id.startsWith("minecraft:") ? id.substring(10) : id;
    }

    // ---------------------------------------------------------------- gear

    private void initGear() {
        CreatureProfile p = draft();
        int labelW = 58, idW = rightW - 2 - labelW - (24 + 30 + 16 + 14);
        int y = rowY(0);
        if (y >= 0) {
            label(rightX + labelW + idW + 1, y + 3, tr("col.count"), DIM);
            label(rightX + labelW + idW + 25, y + 3, tr("col.drop"), DIM);
        }
        int i = 1;
        for (String slot : CreatureProfile.SLOTS) {
            y = rowY(i++);
            if (y < 0) {
                continue;
            }
            CreatureProfile.ItemEntry e = p.equipment.get(slot);
            label(rightX, y + 3, tr("slot." + slot), TEXT);
            int x = rightX + labelW;
            button(x, y, idW - 1, e == null ? tr("none") : itemName(e.id()), b -> pick(Pick.ITEM, id -> {
                CreatureProfile.ItemEntry o = p.equipment.get(slot);
                p.equipment.put(slot, new CreatureProfile.ItemEntry(id, o == null ? 1 : o.count(), o == null ? 0 : o.dropChance()));
                changed();
            }), e == null ? DIM : ACCENT, e == null ? null : Component.literal(e.id()));
            x += idW;
            if (e != null) {
                field(x, y, 23, String.valueOf(e.count()), "1", true, v -> {
                    CreatureProfile.ItemEntry o = p.equipment.get(slot);
                    if (o != null) {
                        p.equipment.put(slot, new CreatureProfile.ItemEntry(o.id(), Mth.clamp((int) parse(v, 1), 1, 64), o.dropChance()));
                        changed();
                    }
                });
                field(x + 24, y, 29, num(e.dropChance() * 100), "0", true, v -> {
                    CreatureProfile.ItemEntry o = p.equipment.get(slot);
                    if (o != null) {
                        p.equipment.put(slot, new CreatureProfile.ItemEntry(o.id(), o.count(), Mth.clamp(parse(v, 0) / 100, 0, 1)));
                        changed();
                    }
                });
            }
            x += 54;
            button(x, y, 15, Component.literal("✋"), b -> {
                ItemStack held = Minecraft.getInstance().player == null ? ItemStack.EMPTY : Minecraft.getInstance().player.getMainHandItem();
                if (!held.isEmpty()) {
                    CreatureProfile.ItemEntry o = p.equipment.get(slot);
                    p.equipment.put(slot, new CreatureProfile.ItemEntry(BuiltInRegistries.ITEM.getKey(held.getItem()).toString(), held.getCount(),
                            o == null ? 0 : o.dropChance()));
                    changed();
                    refresh();
                }
            }, ACCENT, tr("held.tip"));
            x += 16;
            if (e != null) {
                button(x, y, 13, Component.literal("✘"), b -> {
                    p.equipment.remove(slot);
                    changed();
                    refresh();
                }, RED, tr("remove"));
            }
        }
        y = rowY(i);
        if (y >= 0) {
            label(rightX, y + 3, tr("gear.note"), DIM);
        }
    }

    private static Component itemName(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        Item item = rl == null ? null : BuiltInRegistries.ITEM.getOptional(rl).orElse(null);
        return item == null ? Component.literal(id) : item.getDescription();
    }

    // ---------------------------------------------------------------- loot

    private void initLoot() {
        CreatureProfile p = draft();
        int idW = rightW - 2 - (24 + 24 + 30 + 14);
        int y = rowY(0);
        if (y >= 0) {
            button(rightX, y, rightW, tr(p.replaceLoot ? "loot.replace" : "loot.add_to"), b -> {
                p.replaceLoot = !p.replaceLoot;
                changed();
                refresh();
            }, p.replaceLoot ? RED : ACCENT, tr("loot.tip"));
        }
        y = rowY(1);
        if (y >= 0) {
            label(rightX, y + 3, tr("loot.item"), DIM);
            label(rightX + idW + 1, y + 3, tr("col.min"), DIM);
            label(rightX + idW + 25, y + 3, tr("col.max"), DIM);
            label(rightX + idW + 49, y + 3, tr("col.chance"), DIM);
        }
        for (int i = 0; i < p.drops.size(); i++) {
            y = rowY(i + 2);
            if (y < 0) {
                continue;
            }
            int k = i;
            CreatureProfile.DropEntry d = p.drops.get(i);
            int x = rightX;
            button(x, y, idW - 1, itemName(d.id()), b -> pick(Pick.ITEM, id -> {
                CreatureProfile.DropEntry o = p.drops.get(k);
                p.drops.set(k, new CreatureProfile.DropEntry(id, o.min(), o.max(), o.chance()));
                changed();
            }), ACCENT, Component.literal(d.id()));
            x += idW;
            field(x, y, 23, String.valueOf(d.min()), "1", true, v -> {
                CreatureProfile.DropEntry o = p.drops.get(k);
                int min = Mth.clamp((int) parse(v, 1), 0, 64);
                p.drops.set(k, new CreatureProfile.DropEntry(o.id(), min, Math.max(min, o.max()), o.chance()));
                changed();
            });
            x += 24;
            field(x, y, 23, String.valueOf(d.max()), "1", true, v -> {
                CreatureProfile.DropEntry o = p.drops.get(k);
                p.drops.set(k, new CreatureProfile.DropEntry(o.id(), o.min(), Math.max(o.min(), Mth.clamp((int) parse(v, 1), 0, 64)), o.chance()));
                changed();
            });
            x += 24;
            field(x, y, 29, num(d.chance() * 100), "100", true, v -> {
                CreatureProfile.DropEntry o = p.drops.get(k);
                p.drops.set(k, new CreatureProfile.DropEntry(o.id(), o.min(), o.max(), Mth.clamp(parse(v, 100) / 100, 0, 1)));
                changed();
            });
            x += 30;
            button(x, y, 13, Component.literal("✘"), b -> {
                p.drops.remove(k);
                changed();
                refresh();
            }, RED, tr("remove"));
        }
        y = rowY(p.drops.size() + 2);
        if (y >= 0) {
            button(rightX, y, 120, tr("loot.add"), b -> pick(Pick.ITEM, id -> {
                p.drops.add(new CreatureProfile.DropEntry(id, 1, 1, 1));
                changed();
            }), GREEN, null);
        }
    }

    // ---------------------------------------------------------------- the picker

    private void pick(Pick what, Consumer<String> to) {
        picking = what;
        picked = to;
        search = "";
        pickScroll = 0;
        List<String[]> all = new ArrayList<>();
        switch (what) {
            case ITEM -> {
                for (ResourceLocation id : BuiltInRegistries.ITEM.keySet()) {
                    Item item = BuiltInRegistries.ITEM.get(id);
                    all.add(new String[] {id.toString(), item.getDescription().getString()});
                }
            }
            case EFFECT -> {
                for (ResourceLocation id : BuiltInRegistries.MOB_EFFECT.keySet()) {
                    MobEffect e = BuiltInRegistries.MOB_EFFECT.get(id);
                    all.add(new String[] {id.toString(), e == null ? id.toString() : e.getDisplayName().getString()});
                }
            }
            case SPELL -> {
                for (AbstractSpell spell : SpellRegistry.REGISTRY) {
                    if (spell != SpellRegistry.none()) {
                        String id = spell.getSpellResource().toString();
                        all.add(new String[] {id, id});
                    }
                }
            }
        }
        all.sort((a, b) -> a[1].compareToIgnoreCase(b[1]));
        pickAll = all;
        filter();
        refresh();
    }

    private void filter() {
        String q = search.toLowerCase(Locale.ROOT).trim();
        List<String[]> out = new ArrayList<>();
        for (String[] e : pickAll) {
            if (q.isEmpty() || e[0].toLowerCase(Locale.ROOT).contains(q) || e[1].toLowerCase(Locale.ROOT).contains(q)) {
                out.add(e);
            }
        }
        pickShown = out;
    }

    private final List<Flat> pickButtons = new ArrayList<>();

    private void initPicker() {
        int y = contentTop();
        EditBox box = field(rightX, y, rightW - 60, search, tr("search").getString(), false, s -> {
            search = s;
            pickScroll = 0;
            filter();
            listPicks();
        });
        box.setMaxLength(64);
        setInitialFocus(box);
        button(rightX + rightW - 56, y, 56, tr("cancel"), b -> {
            picking = null;
            refresh();
        }, DIM, null);
        listPicks();
    }

    private int pickRows() {
        return Math.max(1, (bottom - contentTop() - ROW) / (ROW - 2));
    }

    /** The choices in sight, laid out again (the search box keeps its focus). */
    private void listPicks() {
        pickButtons.forEach(this::removeWidget);
        pickButtons.clear();
        int y = contentTop();
        int rows = pickRows();
        pickScroll = Mth.clamp(pickScroll, 0, Math.max(0, pickShown.size() - rows));
        int indent = picking == Pick.ITEM ? 18 : 0;
        for (int i = pickScroll; i < Math.min(pickShown.size(), pickScroll + rows); i++) {
            String[] e = pickShown.get(i);
            Component text = picking == Pick.SPELL ? Component.literal(e[0])
                    : Component.literal(e[1] + " ").append(Component.literal(shortId(e[0])).withColor(DIM));
            Flat f = new Flat(rightX + indent, y + ROW + (i - pickScroll) * (ROW - 2), rightW - indent, ROW - 3, text, b -> {
                Consumer<String> to = picked;
                picking = null;
                if (to != null) {
                    to.accept(e[0]);
                }
                refresh();
            }, ACCENT);
            addRenderableWidget(f);
            pickButtons.add(f);
        }
    }

    // ---------------------------------------------------------------- input

    private boolean inView(double mx, double my) {
        return mx >= viewX && mx < viewX + viewW && my >= top && my < bottom;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) {
            return true;
        }
        if (inView(mx, my)) {
            turning = true;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        turning = false;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (turning) {
            yaw -= (float) dx * 1.5f;
            pitch = Mth.clamp(pitch - (float) dy, -40, 40);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (inView(mx, my)) {
            zoom = Mth.clamp(zoom + (float) sy * .1f, .4f, 2.5f);
            return true;
        }
        int step = sy > 0 ? -1 : 1;
        if (mx >= listX && mx < listX + listW && my >= clipsTop()) {
            clipScroll = Math.max(0, clipScroll + step);
        } else if (picking != null) {
            pickScroll = Math.max(0, pickScroll + step * 3);
            listPicks();
            return true;
        } else {
            scroll = Mth.clamp(scroll + step, 0, 40);
        }
        refresh();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_ESCAPE && picking != null) {
            picking = null;
            refresh();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        super.renderBackground(g, mx, my, pt);
        g.fill(x0, y0, x0 + w, y0 + h, BG);
        g.fill(x0, y0, x0 + w, y0 + 16, HEAD);
        g.fill(x0, y0 + 16, x0 + w, y0 + 17, LINE);
        g.fill(viewX, top, viewX + viewW, bottom, PANEL);
        g.fill(rightX, contentTop() - 2, rightX + rightW, bottom, PANEL);
        for (int[] b : boxes) {
            g.fill(b[0], b[1], b[0] + b[2], b[1] + ROW - 2, LINE);
            g.fill(b[0] + 1, b[1] + 1, b[0] + b[2] - 1, b[1] + ROW - 3, FIELD);
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        g.drawString(font, title, x0 + 6, y0 + 4, ACCENT, false);
        g.drawString(font, tr("creatures"), listX, top, DIM, false);
        g.drawString(font, tr("animations"), listX, clipsTop() - 11, DIM, false);
        for (Label l : labels) {
            g.drawString(font, l.text(), l.x(), l.y(), l.color(), false);
        }
        if (picking == Pick.ITEM) {
            int y = contentTop() + ROW;
            int rows = pickRows();
            for (int i = pickScroll; i < Math.min(pickShown.size(), pickScroll + rows); i++) {
                ResourceLocation rl = ResourceLocation.tryParse(pickShown.get(i)[0]);
                Item item = rl == null ? null : BuiltInRegistries.ITEM.getOptional(rl).orElse(null);
                if (item != null) {
                    g.pose().pushPose();
                    g.pose().translate(rightX + 1, y + (i - pickScroll) * (ROW - 2) - 2, 0);
                    g.pose().scale(.85f, .85f, 1);
                    g.renderItem(new ItemStack(item), 0, 0);
                    g.pose().popPose();
                }
            }
        }
        if (preview != null) {
            renderPreview(g, pt);
            g.drawCenteredString(font, clipLabel(clip), viewX + viewW / 2, bottom - 11, TEXT);
        } else {
            g.drawCenteredString(font, tr("no_preview"), viewX + viewW / 2, (top + bottom) / 2, DIM);
        }
        g.drawString(font, tr("view.tip"), viewX + 3, top + 3, DIM, false);
        g.drawString(font, status, x0 + 6, y0 + h - 14, statusColor, false);
    }

    private void renderPreview(GuiGraphics g, float pt) {
        LivingEntity e = preview;
        if (e == null) {
            return;
        }
        g.enableScissor(viewX, top, viewX + viewW, bottom);
        float scale = (bottom - top) * .66f / Math.max(1, e.getBbHeight()) * zoom;
        e.yBodyRot = yaw;
        e.yBodyRotO = yaw;
        e.setYRot(yaw);
        e.yRotO = yaw;
        e.yHeadRot = yaw;
        e.yHeadRotO = yaw;
        e.setXRot(0);
        e.xRotO = 0;
        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(viewX + viewW / 2f, bottom - (bottom - top) * .14f, 150);
        ps.scale(scale, scale, -scale);
        ps.mulPose(Axis.ZP.rotationDegrees(180));
        ps.mulPose(Axis.XP.rotationDegrees(pitch));
        Lighting.setupForEntityInInventory();
        EntityRenderDispatcher d = Minecraft.getInstance().getEntityRenderDispatcher();
        d.setRenderShadow(false);
        d.render(e, 0, 0, 0, 0, pt, ps, g.bufferSource(), LightTexture.FULL_BRIGHT);
        g.flush();
        d.setRenderShadow(true);
        ps.popPose();
        Lighting.setupFor3DItems();
        g.disableScissor();
    }
}
