package com.waylays.arcanes.client;

import com.waylays.arcanes.spells.scriptomancy.Inscription;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The Codex of Scriptomancy's page: the sentence of magic words written in it (typed, or the words clicked one after
 * another), what each word will do, the fusions two words side by side make, how much dearer the spells become; written
 * into the codex with « Inscrire ».
 */
public class ScriptScreen extends Screen {
    private static final int W = 330, H = 236;
    private static final int PARCHMENT = 0xFFEDE3CC, INK = 0xFF2A2018, GOLD = 0xFFB8862A, VIOLET = 0xFF7A4FD0, RED = 0xFFB0302A;
    private final InteractionHand hand;
    private EditBox field;
    private Inscription ins = Inscription.NONE;
    private final List<String> unknown = new ArrayList<>();

    private ScriptScreen(InteractionHand hand) {
        super(Component.translatable("gui.arcanes_oublies.scriptomancy.title"));
        this.hand = hand;
    }

    public static void open(InteractionHand hand) {
        Minecraft.getInstance().setScreen(new ScriptScreen(hand));
    }

    @Override
    protected void init() {
        int x0 = (width - W) / 2, y0 = (height - H) / 2;
        field = new EditBox(font, x0 + 14, y0 + 26, W - 28, 16, Component.translatable("gui.arcanes_oublies.scriptomancy.sentence"));
        field.setMaxLength(90);
        Minecraft mc = Minecraft.getInstance();
        ItemStack codex = mc.player == null ? ItemStack.EMPTY : mc.player.getItemInHand(hand);
        field.setValue(Inscription.of(codex).text());
        field.setResponder(s -> refresh());
        addRenderableWidget(field);
        setInitialFocus(field);
        Inscription.Word[] words = Inscription.Word.values();
        int bw = (W - 28 - 4 * 4) / 5;
        for (int i = 0; i < words.length; i++) {
            Inscription.Word w = words[i];
            int bx = x0 + 14 + (i % 5) * (bw + 4), by = y0 + 48 + (i / 5) * 22;
            Button b = Button.builder(Component.literal(w.name()), btn -> add(w)).bounds(bx, by, bw, 20).build();
            b.setTooltip(Tooltip.create(Component.translatable(key(w))));
            addRenderableWidget(b);
        }
        int by = y0 + H - 26;
        addRenderableWidget(Button.builder(Component.translatable("gui.arcanes_oublies.scriptomancy.inscribe"), b -> inscribe())
                .bounds(x0 + 14, by, 100, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.arcanes_oublies.scriptomancy.wipe"), b -> field.setValue(""))
                .bounds(x0 + 118, by, 90, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(x0 + W - 104, by, 90, 20).build());
        refresh();
    }

    private static String key(Inscription.Word w) {
        return "gui.arcanes_oublies.scriptomancy.word." + w.name().toLowerCase(Locale.ROOT);
    }

    private void add(Inscription.Word w) {
        if (ins.words().size() >= Inscription.MAX_WORDS) {
            return;
        }
        String v = field.getValue().trim();
        field.setValue(v.isEmpty() ? w.name() : v + " " + w.name());
    }

    private void refresh() {
        unknown.clear();
        ins = Inscription.parse(field.getValue(), unknown);
    }

    private void inscribe() {
        refresh();
        PacketDistributor.sendToServer(new Inscription.Inscribe(hand == InteractionHand.OFF_HAND, ins.text()));
        onClose();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fillGradient(0, 0, width, height, 0x90000000, 0xB8000000);
        int x0 = (width - W) / 2, y0 = (height - H) / 2;
        // The page: parchment, a gold rule round it
        g.fill(x0 - 2, y0 - 2, x0 + W + 2, y0 + H + 2, GOLD);
        g.fill(x0, y0, x0 + W, y0 + H, PARCHMENT);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int x0 = (width - W) / 2, y0 = (height - H) / 2;
        g.drawCenteredString(font, title, x0 + W / 2, y0 + 9, GOLD);
        // What the sentence will do
        int y = y0 + 96;
        int count = ins.words().size();
        g.drawString(font, Component.translatable("gui.arcanes_oublies.scriptomancy.count", count, Inscription.MAX_WORDS,
                Math.round(Inscription.MANA_PER_WORD * 100 * count)), x0 + 14, y, INK, false);
        y += 12;
        for (Inscription.Word w : Inscription.Word.values()) {
            int n = ins.n(w);
            if (n == 0) {
                continue;
            }
            String line = w.name() + (n > 1 ? " ×" + n : "") + " — " + Component.translatable(key(w)).getString();
            g.drawString(font, font.plainSubstrByWidth(line, W - 28), x0 + 14, y, INK, false);
            y += 10;
        }
        for (Inscription.Fusion f : ins.fusions()) {
            String line = "✦ " + Component.translatable("gui.arcanes_oublies.scriptomancy.fusion." + f.name().toLowerCase(Locale.ROOT)).getString();
            g.drawString(font, font.plainSubstrByWidth(line, W - 28), x0 + 14, y, VIOLET, false);
            y += 10;
        }
        if (!unknown.isEmpty()) {
            g.drawString(font, font.plainSubstrByWidth(Component.translatable("gui.arcanes_oublies.scriptomancy.unknown", String.join(" ", unknown)).getString(),
                    W - 28), x0 + 14, y, RED, false);
            y += 10;
        }
        if (count == 0 && unknown.isEmpty()) {
            g.drawString(font, font.plainSubstrByWidth(Component.translatable("gui.arcanes_oublies.scriptomancy.hint").getString(), W - 28), x0 + 14, y,
                    0xFF7A6A50, false);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
