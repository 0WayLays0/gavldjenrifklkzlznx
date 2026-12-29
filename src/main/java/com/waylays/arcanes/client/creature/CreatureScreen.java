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
 * /arcanes creature: everything about any creature, the addon's own and every other of the game and of the mods, kind by kind
 * (the moves, the spells, the dodge and the way of fighting are the addon's creatures' alone). On the left, the
 * creatures (searched, scrolled) and every animation of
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

    private enum Pick { ITEM, EFFECT, SPELL, INVENTORY }

    private record Label(int x, int y, Component text, int color, @Nullable Component tip) {}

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
    /** For a choice from the inventory: what is done with the whole entry (id, name, the item as SNBT, its slot, its count). */
    @Nullable
    private Consumer<String[]> pickedEntry;
    /** The inventory's items, for the choice from it, by their slot. */
    private final Map<String, ItemStack> pickStacks = new HashMap<>();
    // The creatures' list: what is searched, the ones found (their places in kinds), how far it is scrolled
    private String kindSearch = "";
    private List<Integer> kindShown = new ArrayList<>();
    private int kindScroll;
    private final List<Flat> kindButtons = new ArrayList<>();
    /** The names of drops taken from the inventory (their SNBT read once). */
    private final Map<String, Component> dropNames = new HashMap<>();
    private List<String[]> pickAll = List.of();
    private List<String[]> pickShown = List.of();
    private Component status = Component.empty();
    private int statusColor = DIM;

    CreatureScreen(List<String> kinds, JsonObject saved) {
        super(Component.translatable("gui.arcanes_oublies.creature.title"));
        this.kinds = kinds;
        this.saved = saved;
        filterKinds();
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
            Entity e;
            try {
                e = type.create(mc.level);
            } catch (RuntimeException ex) {
                // Some mods' creatures cannot be made away from their world: no picture of it, the rest still works
                e = null;
            }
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

    /** Whether the creature chosen is one of the addon's own (moves, spells, dodge, way of fighting). */
    private boolean own() {
        EntityType<?> t = type();
        return t != null && CreatureNet.own().contains(t);
    }

    /** The tabs for the creature chosen: the addon's have them all, the others no moves nor spells. */
    private List<Tab> tabs() {
        return own() ? List.of(Tab.values()) : List.of(Tab.STATS, Tab.EFFECTS, Tab.GEAR, Tab.LOOT);
    }

    /** The creature's name, as the list and the tooltips show it. */
    private Component kindName(int i) {
        ResourceLocation id = ResourceLocation.tryParse(kinds.get(i));
        EntityType<?> t = id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
        return t == null ? Component.literal(kinds.get(i)) : Component.translatable(t.getDescriptionId());
    }

    private void filterKinds() {
        String q = kindSearch.toLowerCase(Locale.ROOT).trim();
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < kinds.size(); i++) {
            if (q.isEmpty() || kinds.get(i).toLowerCase(Locale.ROOT).contains(q) || kindName(i).getString().toLowerCase(Locale.ROOT).contains(q)) {
                out.add(i);
            }
        }
        kindShown = out;
    }

    private int kindsTop() {
        return top + 26;
    }

    /** The creatures' rows in sight: all the column without animations, else at most half of it. */
    private int kindRows() {
        int room = Math.max(3, (bottom - kindsTop()) / ROW);
        return clips.isEmpty() ? room : Math.max(3, Math.min(Math.max(1, kindShown.size()), room / 2));
    }

    /** The creatures found, laid out again (the search box keeps its focus). */
    private void listKinds() {
        kindButtons.forEach(this::removeWidget);
        kindButtons.clear();
        int rows = kindRows();
        kindScroll = Mth.clamp(kindScroll, 0, Math.max(0, kindShown.size() - rows));
        for (int r = 0; r < rows && kindScroll + r < kindShown.size(); r++) {
            int k = kindShown.get(kindScroll + r);
            Component name = kindName(k);
            if (Boolean.TRUE.equals(dirty.get(kinds.get(k)))) {
                name = Component.literal("• ").append(name);
            } else if (saved.has(kinds.get(k))) {
                name = Component.literal("◆ ").append(name);
            }
            Flat f = new Flat(listX, kindsTop() + r * ROW, listW, ROW - 2, name, b -> {
                choose(k);
                unselect();
                picking = null;
                refresh();
            }, k == kind ? GREEN : ACCENT);
            f.setTooltip(Tooltip.create(kindName(k).copy().append("\n").append(Component.literal(kinds.get(k)).withColor(DIM))));
            addRenderableWidget(f);
            kindButtons.add(f);
        }
    }

    /** The place of {@code id} in the list (for the smoke test), or -1. */
    public int indexOf(String id) {
        return kinds.indexOf(id);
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
        labels.add(new Label(x, y, fit(text, x0 + w - 6 - x), color, null));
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
        // The creatures: a search, then those found
        EditBox find = field(listX, top + 10, listW, kindSearch, tr("search").getString(), false, v -> {
            kindSearch = v;
            kindScroll = 0;
            filterKinds();
            listKinds();
        });
        find.setMaxLength(48);
        listKinds();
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
            f.setTooltip(Tooltip.create(clipLabel(c)));
            addRenderableWidget(f);
        }
        // The tabs
        List<Tab> tabs = tabs();
        if (!tabs.contains(tab)) {
            tab = Tab.STATS;
        }
        int perRow = tabRows() == 1 ? tabs.size() : (tabs.size() + 1) / 2;
        int tw = rightW / perRow;
        for (int i = 0; i < tabs.size(); i++) {
            Tab t = tabs.get(i);
            button(rightX + (i % perRow) * tw, top + (i / perRow) * ROW, tw - 1, tr("tab." + t.name().toLowerCase(Locale.ROOT)), b -> {
                tab = t;
                unselect();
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
        return kindsTop() + kindRows() * ROW + 14;
    }

    /** The tabs fit on one row when each has room for its name, else on two. */
    private int tabRows() {
        int widest = 0;
        for (Tab t : tabs()) {
            widest = Math.max(widest, font.width(tr("tab." + t.name().toLowerCase(Locale.ROOT))));
        }
        return rightW / tabs().size() >= widest + 8 ? 1 : 2;
    }

    private int contentTop() {
        return top + ROW * tabRows() + 4;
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

    // ---------------------------------------------------------------- rows, labels, paragraphs

    /** The width of a numeric field. */
    private static final int NUM_W = 34;

    /** A label that explains itself when hovered. */
    private void tipLabel(int x, int y, Component text, int color, Component tip) {
        labels.add(new Label(x, y, fit(text, x0 + w - 6 - x), color, tip));
    }

    /**
     * {@code text} wrapped to the right panel's width, from row {@code row}; returns how many rows it takes. Lines out
     * of sight (scrolled) are left out.
     */
    private int paragraph(int row, Component text, int color) {
        List<net.minecraft.network.chat.FormattedText> lines = font.getSplitter().splitLines(text, rightW - 4, net.minecraft.network.chat.Style.EMPTY);
        int rowsUsed = Math.max(1, (lines.size() * 10 + 4 + ROW - 1) / ROW);
        int y = rowY(row);
        if (y >= 0) {
            for (int i = 0; i < lines.size(); i++) {
                int ly = y + 3 + i * 10;
                if (ly + 8 <= bottom) {
                    labels.add(new Label(rightX + 2, ly, Component.literal(lines.get(i).getString()), color, null));
                }
            }
        }
        return rowsUsed;
    }

    /** A numeric setting on one row: its name (explained when hovered), its field (the creature's own value in grey), its unit. */
    private void setting(int row, int x, String name, String value, String own, String unit, Consumer<String> to) {
        int y = rowY(row);
        if (y < 0) {
            return;
        }
        Component label = tr("set." + name);
        tipLabel(x, y + 3, label, TEXT, tr("set." + name + ".tip"));
        int fx = x + Math.min(font.width(label) + 6, 84);
        field(fx, y, NUM_W, value, own, true, to);
        if (!unit.isEmpty()) {
            label(fx + NUM_W + 4, y + 3, tr("unit." + unit), DIM);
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
        int labelW = Math.min(110, rightW / 2), fx = rightX + labelW, fw = Math.min(60, rightW - labelW - 14);
        int i = paragraph(0, tr("stats.help"), DIM);
        for (String key : CreatureProfile.STATS) {
            int y = rowY(i++);
            if (y < 0) {
                continue;
            }
            tipLabel(rightX, y + 3, tr("stat." + key), TEXT, tr("stat." + key + ".tip"));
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
        int y = own() ? rowY(i++) : -1;
        if (y >= 0) {
            tipLabel(rightX, y + 3, tr("dodge"), TEXT, tr("dodge.tip"));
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
            tipLabel(rightX, y + 3, tr("hostility"), TEXT, tr("hostility.tip"));
            button(fx, y, rightW - labelW, tr("hostility." + p.hostility.name().toLowerCase(Locale.ROOT)), b -> {
                CreatureProfile.Hostility[] all = CreatureProfile.Hostility.values();
                p.hostility = all[(p.hostility.ordinal() + 1) % all.length];
                changed();
                refresh();
            }, ACCENT, tr("hostility.tip"));
        }
        y = own() ? rowY(i++) : -1;
        if (y >= 0) {
            tipLabel(rightX, y + 3, tr("mode"), TEXT, tr("mode.tip"));
            button(fx, y, rightW - labelW, tr("mode." + p.mode.name().toLowerCase(Locale.ROOT)), b -> {
                p.mode = p.mode == CreatureProfile.Mode.MOVES ? CreatureProfile.Mode.PLAIN : CreatureProfile.Mode.MOVES;
                changed();
                refresh();
            }, p.mode == CreatureProfile.Mode.PLAIN ? RED : ACCENT, tr("mode.tip"));
        }
        y = rowY(i++);
        if (y >= 0) {
            tipLabel(rightX, y + 3, tr("name"), TEXT, tr("name.tip"));
            field(fx, y, rightW - labelW, p.name, "", false, s -> {
                p.name = s;
                changed();
            });
        }
        y = rowY(i);
        if (y >= 0) {
            tipLabel(rightX, y + 3, tr("spared"), TEXT, tr("spared.tip"));
            EditBox spared = field(fx, y, rightW - labelW, String.join(", ", p.spared), tr("spared.hint").getString(), false, s -> {
                p.spared.clear();
                for (String n : s.split("[,;\\s]+")) {
                    if (!n.isBlank()) {
                        p.spared.add(n.trim().toLowerCase(Locale.ROOT));
                    }
                }
                changed();
            });
            spared.setMaxLength(256);
        }
    }

    // ---------------------------------------------------------------- moves: the list, then the one chosen in full

    @Nullable
    private String selMove;
    private int selSpell = -1;
    private int selEffect = -1;
    private boolean selPermanent;
    @Nullable
    private String selSlot;
    private int selDrop = -1;

    private void unselect() {
        selMove = null;
        selSpell = -1;
        selEffect = -1;
        selPermanent = false;
        selSlot = null;
        selDrop = -1;
    }

    private static CreatureProfile.MoveTune tuneOf(CreatureProfile p, String id) {
        return p.moves.getOrDefault(id, new CreatureProfile.MoveTune(null, 0, 0, 0, 0, 0, 0));
    }

    private void initMoves() {
        CreatureMob m = mob();
        CreatureProfile p = draft();
        if (m == null) {
            return;
        }
        List<CreatureMob.MoveDef> moves = m.moves();
        if (selMove == null || m.move(selMove) == null) {
            selMove = moves.isEmpty() ? null : moves.get(0).id();
        }
        int row = paragraph(0, tr("moves.help"), DIM);
        // The moves, two to a row: ticked or crossed out, the one shown below in green
        int half = (rightW - 2) / 2;
        for (int i = 0; i < moves.size(); i++) {
            CreatureMob.MoveDef d = moves.get(i);
            int y = rowY(row + i / 2);
            if (y < 0) {
                continue;
            }
            CreatureProfile.MoveTune t = tuneOf(p, d.id());
            boolean on = t.enabled() == null || t.enabled();
            Component name = Component.literal(on ? "✔ " : "✘ ").append(moveName(d.id()));
            button(rightX + (i % 2) * (half + 2), y, half, name, b -> {
                selMove = d.id();
                refresh();
            }, d.id().equals(selMove) ? GREEN : on ? ACCENT : RED, null);
        }
        row += (moves.size() + 1) / 2;
        CreatureMob.MoveDef d = selMove == null ? null : m.move(selMove);
        if (d == null) {
            return;
        }
        CreatureProfile.MoveTune t = tuneOf(p, d.id());
        boolean on = t.enabled() == null || t.enabled();
        int y = rowY(row++);
        if (y >= 0) {
            label(rightX, y + 3, moveName(d.id()), GREEN);
            button(rightX + rightW - 70, y, 70, tr(on ? "move.on" : "move.off"), b -> {
                CreatureProfile.MoveTune o = tuneOf(p, d.id());
                tune(p, d.id(), new CreatureProfile.MoveTune(on ? Boolean.FALSE : null, o.cooldown(), o.prepare(), o.recover(), o.near(), o.far(), o.weight()));
                refresh();
            }, on ? GREEN : RED, tr("move.toggle.tip"));
        }
        setting(row++, rightX, "cooldown", t.cooldown() > 0 ? num(t.cooldown() / 20.0) : "", num(d.cooldown() / 20.0), "seconds",
                s -> tune(p, d.id(), with(p, d.id(), "cooldown", seconds(s))));
        setting(row++, rightX, "prepare", t.prepare() > 0 ? num(t.prepare() / 20.0) : "", num(d.prepare() / 20.0), "seconds",
                s -> tune(p, d.id(), with(p, d.id(), "prepare", seconds(s))));
        setting(row++, rightX, "recover", t.recover() > 0 ? num(t.recover() / 20.0) : "", num(d.recover() / 20.0), "seconds",
                s -> tune(p, d.id(), with(p, d.id(), "recover", seconds(s))));
        y = rowY(row++);
        if (y >= 0) {
            // "Used from [ ] to [ ] blocks away"
            Component from = tr("set.range");
            tipLabel(rightX, y + 3, from, TEXT, tr("set.range.tip"));
            int fx = rightX + Math.min(font.width(from) + 6, 84);
            field(fx, y, NUM_W, t.near() > 0 ? num(t.near()) : "", num(d.near()), true,
                    s -> tune(p, d.id(), with(p, d.id(), "near", Math.max(0, parse(s, 0)))));
            Component to = tr("set.range.to");
            label(fx + NUM_W + 4, y + 3, to, TEXT);
            int tx = fx + NUM_W + 8 + font.width(to);
            field(tx, y, NUM_W, t.far() > 0 ? num(t.far()) : "", num(d.far()), true,
                    s -> tune(p, d.id(), with(p, d.id(), "far", Math.max(0, parse(s, 0)))));
            label(tx + NUM_W + 4, y + 3, tr("unit.blocks"), DIM);
        }
        setting(row++, rightX, "weight", t.weight() > 0 ? String.valueOf(t.weight()) : "", String.valueOf(d.weight()), "",
                s -> tune(p, d.id(), with(p, d.id(), "weight", Math.max(0, Math.round(parse(s, 0))))));
        if (p.mode == CreatureProfile.Mode.PLAIN) {
            paragraph(row, tr("moves.plain"), RED);
        }
    }

    private static int seconds(String s) {
        return (int) Math.max(0, Math.round(parse(s, 0) * 20));
    }

    private static CreatureProfile.MoveTune with(CreatureProfile p, String id, String field, double v) {
        CreatureProfile.MoveTune t = tuneOf(p, id);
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

    private static Component spellName(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        AbstractSpell spell = rl == null ? null : SpellRegistry.getSpell(rl);
        return spell == null || spell == SpellRegistry.none() ? Component.literal(id) : Component.translatable(spell.getComponentId());
    }

    /** A list of entries, one to a row: each chosen by a click (the one chosen in green), with a cross to take it off. */
    private int list(int row, int count, java.util.function.IntFunction<Component> name, int selected, java.util.function.IntConsumer select,
                     java.util.function.IntConsumer remove) {
        for (int i = 0; i < count; i++) {
            int y = rowY(row + i);
            if (y < 0) {
                continue;
            }
            int k = i;
            button(rightX, y, rightW - 16, name.apply(i), b -> {
                select.accept(k);
                refresh();
            }, i == selected ? GREEN : ACCENT, null);
            button(rightX + rightW - 14, y, 14, Component.literal("✘"), b -> {
                remove.accept(k);
                changed();
                refresh();
            }, RED, tr("remove"));
        }
        return count;
    }

    private void initSpells() {
        CreatureProfile p = draft();
        int row = paragraph(0, tr("spells.help"), DIM);
        if (selSpell >= p.spells.size()) {
            selSpell = p.spells.size() - 1;
        }
        row += list(row, p.spells.size(), i -> spellName(p.spells.get(i).id()), selSpell, i -> selSpell = i, i -> {
            p.spells.remove(i);
            selSpell = -1;
        });
        int y = rowY(row++);
        if (y >= 0) {
            button(rightX, y, Math.min(rightW, 150), tr("spell.add"), b -> pick(Pick.SPELL, id -> {
                p.spells.add(new CreatureProfile.SpellEntry(id, 1, CreatureProfile.Role.ATTACK, 100, 0, 16));
                selSpell = p.spells.size() - 1;
                changed();
            }), GREEN, null);
        }
        if (selSpell < 0 || selSpell >= p.spells.size()) {
            return;
        }
        int k = selSpell;
        CreatureProfile.SpellEntry s = p.spells.get(k);
        y = rowY(row++);
        if (y >= 0) {
            label(rightX, y + 3, spellName(s.id()), GREEN);
            button(rightX + rightW - 70, y, 70, tr("change"), b -> pick(Pick.SPELL, id -> {
                CreatureProfile.SpellEntry o = p.spells.get(k);
                p.spells.set(k, new CreatureProfile.SpellEntry(id, o.level(), o.role(), o.cooldown(), o.min(), o.max()));
                changed();
            }), ACCENT, Component.literal(s.id()));
        }
        setting(row++, rightX, "level", String.valueOf(s.level()), "1", "", v -> {
            CreatureProfile.SpellEntry o = p.spells.get(k);
            p.spells.set(k, new CreatureProfile.SpellEntry(o.id(), Math.max(1, (int) parse(v, 1)), o.role(), o.cooldown(), o.min(), o.max()));
            changed();
        });
        y = rowY(row++);
        if (y >= 0) {
            Component role = tr("set.role");
            tipLabel(rightX, y + 3, role, TEXT, tr("role.tip"));
            int fx = rightX + Math.min(font.width(role) + 6, 84);
            button(fx, y, rightX + rightW - fx, tr("role." + s.role().name().toLowerCase(Locale.ROOT)), b -> {
                CreatureProfile.SpellEntry o = p.spells.get(k);
                CreatureProfile.Role[] all = CreatureProfile.Role.values();
                p.spells.set(k, new CreatureProfile.SpellEntry(o.id(), o.level(), all[(o.role().ordinal() + 1) % all.length], o.cooldown(), o.min(), o.max()));
                changed();
                refresh();
            }, ACCENT, tr("role.tip"));
        }
        setting(row++, rightX, "spell_cooldown", num(s.cooldown() / 20.0), "5", "seconds", v -> {
            CreatureProfile.SpellEntry o = p.spells.get(k);
            p.spells.set(k, new CreatureProfile.SpellEntry(o.id(), o.level(), o.role(), seconds(v), o.min(), o.max()));
            changed();
        });
        y = rowY(row);
        if (y >= 0) {
            Component from = tr("set.reach");
            tipLabel(rightX, y + 3, from, TEXT, tr("set.reach.tip"));
            int fx = rightX + Math.min(font.width(from) + 6, 84);
            field(fx, y, NUM_W, num(s.min()), "0", true, v -> {
                CreatureProfile.SpellEntry o = p.spells.get(k);
                p.spells.set(k, new CreatureProfile.SpellEntry(o.id(), o.level(), o.role(), o.cooldown(), Math.max(0, parse(v, 0)), o.max()));
                changed();
            });
            Component to = tr("set.range.to");
            label(fx + NUM_W + 4, y + 3, to, TEXT);
            int tx = fx + NUM_W + 8 + font.width(to);
            field(tx, y, NUM_W, num(s.max()), "16", true, v -> {
                CreatureProfile.SpellEntry o = p.spells.get(k);
                p.spells.set(k, new CreatureProfile.SpellEntry(o.id(), o.level(), o.role(), o.cooldown(), o.min(), Math.max(0, parse(v, 16))));
                changed();
            });
            label(tx + NUM_W + 4, y + 3, tr("unit.blocks"), DIM);
        }
    }

    // ---------------------------------------------------------------- effects

    private void initEffects() {
        CreatureProfile p = draft();
        int row = 0;
        int y = rowY(row++);
        if (y >= 0) {
            tipLabel(rightX, y + 3, tr("effects.on_hit"), ACCENT, tr("effects.on_hit.tip"));
        }
        row += list(row, p.onHit.size(), i -> effectName(p.onHit.get(i).id()), selPermanent ? -1 : selEffect, i -> {
            selEffect = i;
            selPermanent = false;
        }, i -> {
            p.onHit.remove(i);
            selEffect = -1;
        });
        y = rowY(row++);
        if (y >= 0) {
            button(rightX, y, Math.min(rightW, 150), tr("effects.add"), b -> pick(Pick.EFFECT, id -> {
                p.onHit.add(new CreatureProfile.EffectEntry(id, 5, 0, 1));
                selEffect = p.onHit.size() - 1;
                selPermanent = false;
                changed();
            }), GREEN, null);
        }
        y = rowY(row++);
        if (y >= 0) {
            tipLabel(rightX, y + 3, tr("effects.permanent"), ACCENT, tr("effects.permanent.tip"));
        }
        row += list(row, p.permanent.size(), i -> effectName(p.permanent.get(i).id()), selPermanent ? selEffect : -1, i -> {
            selEffect = i;
            selPermanent = true;
        }, i -> {
            p.permanent.remove(i);
            selEffect = -1;
        });
        y = rowY(row++);
        if (y >= 0) {
            button(rightX, y, Math.min(rightW, 150), tr("effects.add"), b -> pick(Pick.EFFECT, id -> {
                p.permanent.add(new CreatureProfile.EffectEntry(id, 1, 0, 1));
                selEffect = p.permanent.size() - 1;
                selPermanent = true;
                changed();
            }), GREEN, null);
        }
        List<CreatureProfile.EffectEntry> listOf = selPermanent ? p.permanent : p.onHit;
        if (selEffect < 0 || selEffect >= listOf.size()) {
            return;
        }
        int k = selEffect;
        CreatureProfile.EffectEntry e = listOf.get(k);
        y = rowY(row++);
        if (y >= 0) {
            label(rightX, y + 3, effectName(e.id()), GREEN);
            button(rightX + rightW - 70, y, 70, tr("change"), b -> pick(Pick.EFFECT, id -> {
                CreatureProfile.EffectEntry o = listOf.get(k);
                listOf.set(k, new CreatureProfile.EffectEntry(id, o.seconds(), o.amplifier(), o.chance()));
                changed();
            }), ACCENT, Component.literal(e.id()));
        }
        setting(row++, rightX, "effect_level", String.valueOf(e.amplifier() + 1), "1", "", v -> {
            CreatureProfile.EffectEntry o = listOf.get(k);
            listOf.set(k, new CreatureProfile.EffectEntry(o.id(), o.seconds(), Math.max(0, (int) parse(v, 1) - 1), o.chance()));
            changed();
        });
        if (!selPermanent) {
            setting(row++, rightX, "duration", String.valueOf(e.seconds()), "5", "seconds", v -> {
                CreatureProfile.EffectEntry o = listOf.get(k);
                listOf.set(k, new CreatureProfile.EffectEntry(o.id(), Math.max(1, (int) parse(v, 5)), o.amplifier(), o.chance()));
                changed();
            });
            setting(row, rightX, "chance", num(e.chance() * 100), "100", "percent", v -> {
                CreatureProfile.EffectEntry o = listOf.get(k);
                listOf.set(k, new CreatureProfile.EffectEntry(o.id(), o.seconds(), o.amplifier(), Mth.clamp(parse(v, 100) / 100, 0, 1)));
                changed();
            });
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
        int row = paragraph(0, tr("gear.note"), DIM);
        int labelW = 70;
        for (String slot : CreatureProfile.SLOTS) {
            int y = rowY(row++);
            if (y < 0) {
                continue;
            }
            CreatureProfile.ItemEntry e = p.equipment.get(slot);
            label(rightX, y + 3, tr("slot." + slot), TEXT);
            button(rightX + labelW, y, rightW - labelW, e == null ? tr("none") : itemName(e.id()), b -> {
                selSlot = slot;
                refresh();
            }, slot.equals(selSlot) ? GREEN : e == null ? DIM : ACCENT, null);
        }
        if (selSlot == null) {
            return;
        }
        String slot = selSlot;
        CreatureProfile.ItemEntry e = p.equipment.get(slot);
        int y = rowY(row++);
        if (y >= 0) {
            label(rightX, y + 3, tr("slot." + slot), GREEN);
            int bw = (rightW - labelW - 4) / 3;
            int bx = rightX + labelW;
            button(bx, y, bw, tr("choose"), b -> pick(Pick.ITEM, id -> {
                CreatureProfile.ItemEntry o = p.equipment.get(slot);
                p.equipment.put(slot, new CreatureProfile.ItemEntry(id, o == null ? 1 : o.count(), o == null ? 0 : o.dropChance()));
                changed();
            }), ACCENT, null);
            button(bx + bw + 2, y, bw, tr("held"), b -> {
                ItemStack held = Minecraft.getInstance().player == null ? ItemStack.EMPTY : Minecraft.getInstance().player.getMainHandItem();
                if (!held.isEmpty()) {
                    CreatureProfile.ItemEntry o = p.equipment.get(slot);
                    p.equipment.put(slot, new CreatureProfile.ItemEntry(BuiltInRegistries.ITEM.getKey(held.getItem()).toString(), held.getCount(),
                            o == null ? 0 : o.dropChance()));
                    changed();
                    refresh();
                }
            }, ACCENT, tr("held.tip"));
            button(bx + 2 * (bw + 2), y, bw, tr("remove"), b -> {
                p.equipment.remove(slot);
                changed();
                refresh();
            }, RED, null);
        }
        if (e != null) {
            setting(row++, rightX, "count", String.valueOf(e.count()), "1", "", v -> {
                CreatureProfile.ItemEntry o = p.equipment.get(slot);
                if (o != null) {
                    p.equipment.put(slot, new CreatureProfile.ItemEntry(o.id(), Mth.clamp((int) parse(v, 1), 1, 64), o.dropChance()));
                    changed();
                }
            });
            setting(row, rightX, "drop", num(e.dropChance() * 100), "0", "percent", v -> {
                CreatureProfile.ItemEntry o = p.equipment.get(slot);
                if (o != null) {
                    p.equipment.put(slot, new CreatureProfile.ItemEntry(o.id(), o.count(), Mth.clamp(parse(v, 0) / 100, 0, 1)));
                    changed();
                }
            });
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
        int row = 0;
        int y = rowY(row++);
        if (y >= 0) {
            button(rightX, y, rightW, tr(p.replaceLoot ? "loot.replace" : "loot.add_to"), b -> {
                p.replaceLoot = !p.replaceLoot;
                changed();
                refresh();
            }, p.replaceLoot ? RED : ACCENT, tr("loot.tip"));
        }
        if (selDrop >= p.drops.size()) {
            selDrop = p.drops.size() - 1;
        }
        row += list(row, p.drops.size(), i -> dropName(p.drops.get(i)), selDrop, i -> selDrop = i, i -> {
            p.drops.remove(i);
            selDrop = -1;
        });
        y = rowY(row++);
        if (y >= 0) {
            button(rightX, y, Math.min(rightW, 170), tr("loot.add"), b -> pickInventory(e -> {
                int count = Mth.clamp((int) parse(e[4], 1), 1, 64);
                p.drops.add(new CreatureProfile.DropEntry(e[0], count, count, 1, e[2]));
                selDrop = p.drops.size() - 1;
                changed();
            }), GREEN, tr("loot.add.tip"));
        }
        if (selDrop < 0 || selDrop >= p.drops.size()) {
            return;
        }
        int k = selDrop;
        CreatureProfile.DropEntry d = p.drops.get(k);
        y = rowY(row++);
        if (y >= 0) {
            label(rightX, y + 3, fit(dropName(d), rightW - 76), GREEN);
            button(rightX + rightW - 70, y, 70, tr("change"), b -> pickInventory(e -> {
                CreatureProfile.DropEntry o = p.drops.get(k);
                p.drops.set(k, new CreatureProfile.DropEntry(e[0], o.min(), o.max(), o.chance(), e[2]));
                changed();
            }), ACCENT, Component.literal(d.id()));
        }
        y = rowY(row++);
        if (y >= 0) {
            Component from = tr("set.amount");
            tipLabel(rightX, y + 3, from, TEXT, tr("set.amount.tip"));
            int fx = rightX + Math.min(font.width(from) + 6, 84);
            field(fx, y, NUM_W, String.valueOf(d.min()), "1", true, v -> {
                CreatureProfile.DropEntry o = p.drops.get(k);
                int min = Mth.clamp((int) parse(v, 1), 0, 64);
                p.drops.set(k, new CreatureProfile.DropEntry(o.id(), min, Math.max(min, o.max()), o.chance(), o.item()));
                changed();
            });
            Component to = tr("set.range.to");
            label(fx + NUM_W + 4, y + 3, to, TEXT);
            int tx = fx + NUM_W + 8 + font.width(to);
            field(tx, y, NUM_W, String.valueOf(d.max()), "1", true, v -> {
                CreatureProfile.DropEntry o = p.drops.get(k);
                p.drops.set(k, new CreatureProfile.DropEntry(o.id(), o.min(), Math.max(o.min(), Mth.clamp((int) parse(v, 1), 0, 64)), o.chance(), o.item()));
                changed();
            });
        }
        setting(row, rightX, "chance", num(d.chance() * 100), "100", "percent", v -> {
            CreatureProfile.DropEntry o = p.drops.get(k);
            p.drops.set(k, new CreatureProfile.DropEntry(o.id(), o.min(), o.max(), Mth.clamp(parse(v, 100) / 100, 0, 1), o.item()));
            changed();
        });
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

    /** The choice of an item from the game master's own inventory (with all its data). */
    private void pickInventory(Consumer<String[]> to) {
        Minecraft mc = Minecraft.getInstance();
        List<String[]> all = new ArrayList<>();
        pickStacks.clear();
        if (mc.player != null && mc.level != null) {
            var inv = mc.player.getInventory();
            for (int slot = 0; slot < inv.getContainerSize(); slot++) {
                ItemStack st = inv.getItem(slot);
                if (st.isEmpty()) {
                    continue;
                }
                String key = String.valueOf(slot);
                pickStacks.put(key, st.copy());
                String snbt = st.save(mc.level.registryAccess()).toString();
                all.add(new String[] {BuiltInRegistries.ITEM.getKey(st.getItem()).toString(), st.getHoverName().getString(), snbt, key,
                        String.valueOf(st.getCount())});
            }
        }
        picking = Pick.INVENTORY;
        picked = null;
        pickedEntry = to;
        search = "";
        pickScroll = 0;
        pickAll = all;
        filter();
        if (all.isEmpty()) {
            status = tr("loot.inventory_empty");
            statusColor = RED;
            picking = null;
        }
        refresh();
    }

    /** A drop's name: the item's own (its custom name too) when it was taken from the inventory. */
    private Component dropName(CreatureProfile.DropEntry d) {
        if (d.item().isEmpty()) {
            return itemName(d.id());
        }
        return dropNames.computeIfAbsent(d.item(), k -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) {
                return itemName(d.id());
            }
            ItemStack st = d.stack(mc.level.registryAccess(), 1);
            return st.isEmpty() ? itemName(d.id()) : st.getHoverName();
        });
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
        int indent = picking == Pick.ITEM || picking == Pick.INVENTORY ? 18 : 0;
        for (int i = pickScroll; i < Math.min(pickShown.size(), pickScroll + rows); i++) {
            String[] e = pickShown.get(i);
            Component text = picking == Pick.SPELL ? Component.literal(e[0])
                    : picking == Pick.INVENTORY ? Component.literal(e[1] + " ").append(Component.literal("×" + e[4]).withColor(DIM))
                    : Component.literal(e[1] + " ").append(Component.literal(shortId(e[0])).withColor(DIM));
            Flat f = new Flat(rightX + indent, y + ROW + (i - pickScroll) * (ROW - 2), rightW - indent, ROW - 3, text, b -> {
                Consumer<String> to = picked;
                Consumer<String[]> whole = pickedEntry;
                boolean inventory = picking == Pick.INVENTORY;
                picking = null;
                pickedEntry = null;
                if (inventory && whole != null) {
                    whole.accept(e);
                } else if (to != null) {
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
        if (mx >= listX && mx < listX + listW && my >= kindsTop() && my < kindsTop() + kindRows() * ROW) {
            kindScroll = Math.max(0, kindScroll + step * 2);
            listKinds();
            return true;
        }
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
        if (!clips.isEmpty()) {
            g.drawString(font, tr("animations"), listX, clipsTop() - 11, DIM, false);
        }
        if (kindShown.size() > kindRows()) {
            // Where the list is scrolled to
            int track = kindRows() * ROW, bar = Math.max(8, track * kindRows() / kindShown.size());
            int by = kindsTop() + (track - bar) * kindScroll / Math.max(1, kindShown.size() - kindRows());
            g.fill(listX + listW + 1, by, listX + listW + 3, by + bar, ACCENT);
        }
        Label hovered = null;
        for (Label l : labels) {
            g.drawString(font, l.text(), l.x(), l.y(), l.color(), false);
            if (l.tip() != null && mx >= l.x() && mx < l.x() + font.width(l.text()) && my >= l.y() - 2 && my < l.y() + 10) {
                hovered = l;
            }
        }
        if (picking == Pick.ITEM || picking == Pick.INVENTORY) {
            int y = contentTop() + ROW;
            int rows = pickRows();
            for (int i = pickScroll; i < Math.min(pickShown.size(), pickScroll + rows); i++) {
                String[] e = pickShown.get(i);
                ItemStack own = picking == Pick.INVENTORY ? pickStacks.get(e[3]) : null;
                ResourceLocation rl = ResourceLocation.tryParse(e[0]);
                Item item = rl == null ? null : BuiltInRegistries.ITEM.getOptional(rl).orElse(null);
                if (own != null) {
                    g.pose().pushPose();
                    g.pose().translate(rightX + 1, y + (i - pickScroll) * (ROW - 2) - 2, 0);
                    g.pose().scale(.85f, .85f, 1);
                    g.renderItem(own, 0, 0);
                    g.pose().popPose();
                } else if (item != null) {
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
        g.drawString(font, fit(tr("view.turn"), viewW - 6), viewX + 3, top + 3, DIM, false);
        g.drawString(font, fit(tr("view.zoom"), viewW - 6), viewX + 3, top + 13, DIM, false);
        g.drawString(font, fit(status, rightX - x0 - 12), x0 + 6, y0 + h - 14, statusColor, false);
        if (hovered != null && picking == null) {
            g.renderTooltip(font, font.split(hovered.tip(), 220), mx, my);
        }
    }

    private void renderPreview(GuiGraphics g, float pt) {
        LivingEntity e = preview;
        if (e == null) {
            return;
        }
        g.enableScissor(viewX, top, viewX + viewW, bottom);
        // The whole creature in sight, its feet above the animation's name
        float scale = Math.min((bottom - top - 40) * .82f / Math.max(1.2f, e.getBbHeight() * 1.15f), viewW * .7f / Math.max(.8f, e.getBbWidth() * 2.2f)) * zoom;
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
        ps.translate(viewX + viewW / 2f, bottom - 18, 150);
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
