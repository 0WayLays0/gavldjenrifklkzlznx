package com.waylays.arcanes.rp.triggers.client;

import com.waylays.arcanes.client.music.MusicLibrary;
import com.waylays.arcanes.rp.triggers.TriggerActions;
import com.waylays.arcanes.rp.triggers.TriggerNet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * A list to pick from, with a search box: a sound of the game (each can be listened to here), an effect, an item, a
 * particle, one word of a long list (the fear sounds, the screen's looks, the colours...), or a music file — those the
 * staff already sent to the server (to pick, or delete when no zone plays it) and, under them, those in my own music
 * folder (MP3, OGG, WAV), each sent to the server with one click.
 */
public final class TriggerPickScreen extends TriggerUi {
    private static final int ROW = 18;
    private final Screen parent;
    private final Supplier<List<Row>> source;
    private final boolean music;
    private List<Row> all;
    private String filter = "";

    /** One line: what it shows, a word under it, what its search matches, its buttons (none: a heading). */
    record Row(Component label, Component detail, String search, List<Action> actions, @Nullable String uploading) {}

    record Action(Component label, @Nullable Component tip, Runnable run) {}

    private TriggerPickScreen(Screen parent, Component title, Supplier<List<Row>> source, boolean music) {
        super(title);
        this.parent = parent;
        this.source = source;
        this.music = music;
        this.all = source.get();
    }

    // ---------------------------------------------------------------- what can be picked

    /** The music files: the server's to pick ({@code pick}, null: only to manage them), mine to send. */
    public static TriggerPickScreen music(Screen parent, @Nullable Consumer<TriggerNet.Track> pick) {
        // Files put in the folder since the game started are listed too
        MusicLibrary.get().scan();
        return new TriggerPickScreen(parent, Component.translatable(P + "music.title"), () -> {
            List<Row> rows = new ArrayList<>();
            List<TriggerNet.Track> server = TriggerScreens.state().music();
            rows.add(new Row(t("music.on_server", server.size()), Component.empty(), "", List.of(), null));
            for (TriggerNet.Track tr : server) {
                List<Action> actions = new ArrayList<>();
                if (pick != null) {
                    actions.add(new Action(t("pick.choose"), null, () -> {
                        pick.accept(tr);
                        Minecraft.getInstance().setScreen(parent);
                    }));
                }
                actions.add(new Action(Component.literal("✕"), t("music.delete"),
                        () -> PacketDistributor.sendToServer(new TriggerNet.Op(tr.hash(), "music_delete", 0))));
                rows.add(new Row(Component.literal("♪ " + tr.title()), t("music.detail", tr.ext().toUpperCase(Locale.ROOT), mb(tr.size())),
                        tr.title().toLowerCase(Locale.ROOT), actions, null));
            }
            if (server.isEmpty()) {
                rows.add(new Row(t("music.none_on_server"), Component.empty(), "", List.of(), null));
            }
            List<MusicLibrary.Track> mine = new ArrayList<>();
            for (MusicLibrary.Track tr : MusicLibrary.get().all()) {
                if (!tr.builtIn() && TriggerMusicClient.sendable(tr)) {
                    mine.add(tr);
                }
            }
            rows.add(new Row(t("music.mine", mine.size()), Component.empty(), "", List.of(), null));
            for (MusicLibrary.Track tr : mine) {
                List<Action> actions = List.of(new Action(t("music.send"), t("music.send.tip"), () -> TriggerMusicClient.upload(tr)));
                rows.add(new Row(Component.literal(tr.title), t("music.detail", tr.ext.toUpperCase(Locale.ROOT), mb(tr.size)),
                        tr.title.toLowerCase(Locale.ROOT), actions, tr.id));
            }
            if (mine.isEmpty()) {
                rows.add(new Row(t("music.none_mine"), Component.empty(), "", List.of(), null));
            }
            return rows;
        }, true);
    }

    private static String mb(long bytes) {
        return String.format(Locale.FRANCE, "%.1f", bytes / (1024.0 * 1024.0));
    }

    /** A sound, an effect, an item or a particle of the game (and its mods), by its id. */
    public static TriggerPickScreen registry(Screen parent, TriggerActions.Type type, Consumer<String> pick) {
        return new TriggerPickScreen(parent, Component.translatable(P + "pick.title." + type.name().toLowerCase(Locale.ROOT)), () -> {
            List<Row> rows = new ArrayList<>();
            switch (type) {
                case SOUND -> {
                    List<ResourceLocation> ids = new ArrayList<>(BuiltInRegistries.SOUND_EVENT.keySet());
                    ids.sort(Comparator.comparing(ResourceLocation::toString));
                    for (ResourceLocation id : ids) {
                        String shown = id.getNamespace().equals("minecraft") ? id.getPath() : id.toString();
                        rows.add(new Row(Component.literal(shown), Component.empty(), id.toString(), List.of(
                                new Action(Component.literal("♪"), t("pick.listen"), () -> listen(id)),
                                choose(parent, pick, id.toString())), null));
                    }
                }
                case EFFECT -> {
                    for (Map.Entry<net.minecraft.resources.ResourceKey<MobEffect>, MobEffect> e : BuiltInRegistries.MOB_EFFECT.entrySet()) {
                        ResourceLocation id = e.getKey().location();
                        Component name = Component.translatable(e.getValue().getDescriptionId());
                        rows.add(new Row(name, Component.literal(id.toString()), (name.getString() + " " + id).toLowerCase(Locale.ROOT),
                                List.of(choose(parent, pick, id.toString())), null));
                    }
                    rows.sort(Comparator.comparing(r -> r.label().getString()));
                }
                case ITEM -> {
                    for (Map.Entry<net.minecraft.resources.ResourceKey<Item>, Item> e : BuiltInRegistries.ITEM.entrySet()) {
                        if (e.getValue() == Items.AIR) {
                            continue;
                        }
                        ResourceLocation id = e.getKey().location();
                        Component name = Component.translatable(e.getValue().getDescriptionId());
                        rows.add(new Row(name, Component.literal(id.toString()), (name.getString() + " " + id).toLowerCase(Locale.ROOT),
                                List.of(choose(parent, pick, id.toString())), null));
                    }
                    rows.sort(Comparator.comparing(r -> r.label().getString()));
                }
                case PARTICLE -> {
                    for (Map.Entry<net.minecraft.resources.ResourceKey<net.minecraft.core.particles.ParticleType<?>>, net.minecraft.core.particles.ParticleType<?>> e
                            : BuiltInRegistries.PARTICLE_TYPE.entrySet()) {
                        if (e.getValue() instanceof SimpleParticleType) {
                            ResourceLocation id = e.getKey().location();
                            String shown = id.getNamespace().equals("minecraft") ? id.getPath() : id.toString();
                            rows.add(new Row(Component.literal(shown), Component.empty(), id.toString(), List.of(choose(parent, pick, id.toString())), null));
                        }
                    }
                    rows.sort(Comparator.comparing(r -> r.search()));
                }
                default -> {
                }
            }
            return rows;
        }, false);
    }

    /** One word of a setting's list (more than a few: a list reads better than a button going round them). */
    public static TriggerPickScreen choices(Screen parent, TriggerActions.Field field, Consumer<String> pick) {
        return new TriggerPickScreen(parent, Component.translatable(field.labelKey()), () -> {
            List<Row> rows = new ArrayList<>();
            for (String c : field.choices()) {
                Component name = Component.translatable(field.choiceKey(c));
                rows.add(new Row(name, Component.empty(), name.getString().toLowerCase(Locale.ROOT), List.of(choose(parent, pick, c)), null));
            }
            return rows;
        }, false);
    }

    private static Action choose(Screen parent, Consumer<String> pick, String value) {
        return new Action(Component.translatable(P + "pick.choose"), null, () -> {
            pick.accept(value);
            Minecraft.getInstance().setScreen(parent);
        });
    }

    private static void listen(ResourceLocation id) {
        SoundEvent sound = BuiltInRegistries.SOUND_EVENT.get(id);
        if (sound != null) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, 1f));
        }
    }

    // ---------------------------------------------------------------- the screen

    private List<Row> shown() {
        String f = filter.toLowerCase(Locale.ROOT).trim();
        if (f.isEmpty()) {
            return all;
        }
        List<Row> out = new ArrayList<>();
        for (Row r : all) {
            if (!r.actions().isEmpty() && r.search().contains(f)) {
                out.add(r);
            }
        }
        return out;
    }

    private int listTop() {
        return y0 + 44;
    }

    private int listBottom() {
        return y0 + h - 28;
    }

    @Override
    public void refresh() {
        all = source.get();
        super.refresh();
    }

    @Override
    protected void init() {
        super.init();
        EditBox search = new EditBox(font, x0 + 8, y0 + 24, 160, 14, t("pick.search"));
        search.setHint(t("pick.search"));
        search.setValue(filter);
        search.setResponder(s -> {
            if (!s.equals(filter)) {
                filter = s;
                scroll = 0;
                rebuildWidgets();
            }
        });
        addRenderableWidget(search);
        setInitialFocus(search);
        if (music) {
            button(t("music.folder"), x0 + w - 128, y0 + 23, 120, 16, MusicLibrary::openFolder, t("music.folder.tip"));
        }
        List<Row> list = shown();
        int rows = rows(listTop(), listBottom(), ROW);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, list.size() - rows)));
        for (int i = 0; i < rows && scroll + i < list.size(); i++) {
            Row r = list.get(scroll + i);
            int ry = listTop() + i * ROW;
            int bx = x0 + w - 10;
            for (int a = r.actions().size() - 1; a >= 0; a--) {
                Action act = r.actions().get(a);
                int bw = Math.max(18, font.width(act.label()) + 10);
                bx -= bw;
                Button b = button(act.label(), bx, ry + 1, bw, 16, act.run(), act.tip());
                b.active = r.uploading() == null || TriggerMusicClient.progress(r.uploading()) < 0;
                bx -= 2;
            }
        }
        button(t("back"), x0 + w - 78, y0 + h - 22, 70, 16, this::onClose, null);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        super.render(g, mx, my, partialTick);
        List<Row> list = shown();
        int rows = rows(listTop(), listBottom(), ROW);
        for (int i = 0; i < rows && scroll + i < list.size(); i++) {
            Row r = list.get(scroll + i);
            int ry = listTop() + i * ROW;
            boolean heading = r.actions().isEmpty();
            if (heading) {
                g.drawString(font, fit(r.label(), w - 20), x0 + 10, ry + 5, GOLD_LIGHT, false);
                continue;
            }
            if (i % 2 == 0) {
                g.fill(x0 + 4, ry, x0 + w - 4, ry + ROW, 0x14FFFFFF);
            }
            int room = w - 20 - 110;
            g.drawString(font, fit(r.label(), room), x0 + 10, ry + 1, TEXT, false);
            Component detail = r.detail();
            if (r.uploading() != null) {
                float p = TriggerMusicClient.progress(r.uploading());
                if (p >= 0) {
                    detail = t("music.sending", Math.round(p * 100));
                }
            }
            g.drawString(font, fit(detail, room), x0 + 10, ry + 10, r.uploading() != null && TriggerMusicClient.progress(r.uploading()) >= 0 ? GREEN : FAINT,
                    false);
        }
        scrollBar(g, x0 + w - 6, listTop(), listBottom(), list.size(), rows);
        if (music) {
            paragraph(g, t("music.hint"), x0 + 10, y0 + h - 20, w - 100, FAINT);
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        return scrollBy(scrollY, shown().size(), rows(listTop(), listBottom(), ROW));
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
