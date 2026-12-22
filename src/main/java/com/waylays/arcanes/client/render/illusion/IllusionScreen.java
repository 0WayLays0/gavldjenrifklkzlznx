package com.waylays.arcanes.client.render.illusion;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.illusion.MirageForm;
import com.waylays.arcanes.entity.illusion.PhantomCry;
import com.waylays.arcanes.network.IllusionPackets;
import com.waylays.arcanes.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * What a Mirage is to show, or what a Phantom Sound is to sound like: six discs of green marble round a seal, each with the
 * thing itself on it. Chosen with a click, or with 1 to 6; left without choosing, it is the first.
 */
public class IllusionScreen extends Screen {
    private static final ResourceLocation PLATE = gui("plate"), LIT = gui("plate_lit"), RING = gui("ring"), HEART = gui("heart");
    private static final int FAR = 84, DISC = 66, HEART_SIZE = 84, RING_SIZE = 262;
    private static final Item[] MIRAGES = {Items.CHEST, Items.IRON_HELMET, Items.RAVAGER_SPAWN_EGG, Items.CAMPFIRE, Items.STONE_BRICKS, Items.LAVA_BUCKET};
    private static final Item[] SOUNDS = {Items.LEATHER_BOOTS, Items.GOAT_HORN, Items.WARDEN_SPAWN_EGG, Items.TNT, Items.OAK_DOOR, Items.GHAST_TEAR};
    private static final int CHOICES = 6;

    /** The keys its words are found under. */
    private final String words;
    private final ItemStack[] icons = new ItemStack[CHOICES];
    private final String[] ids = new String[CHOICES];
    private final float[] grown = new float[CHOICES];
    private float opened, time;
    private int over = -1;
    private boolean told;

    private IllusionScreen(int what) {
        super(Component.translatable(what == IllusionPackets.MIRAGE ? "gui.arcanes_oublies.mirage" : "gui.arcanes_oublies.phantom_sound"));
        boolean mirage = what == IllusionPackets.MIRAGE;
        words = mirage ? "gui.arcanes_oublies.mirage." : "gui.arcanes_oublies.phantom_sound.";
        for (int i = 0; i < CHOICES; i++) {
            icons[i] = new ItemStack(mirage ? MIRAGES[i] : SOUNDS[i]);
            ids[i] = mirage ? MirageForm.of(i).id() : PhantomCry.of(i).id();
        }
    }

    public static void open(int what) {
        Minecraft.getInstance().setScreen(new IllusionScreen(what));
    }

    private static ResourceLocation gui(String name) {
        return ArcanesOublies.id("textures/gui/illusion/" + name + ".png");
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** The world stays in sight, only darker. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fillGradient(0, 0, width, height, 0x50000C08, 0x90001810);
    }

    private static float angle(int i) {
        return -Mth.HALF_PI + i * Mth.TWO_PI / CHOICES;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        float frame = minecraft == null ? 1 : minecraft.getTimer().getRealtimeDeltaTicks();
        opened = Math.min(1, opened + frame * .12f);
        time += frame;
        over = under(mouseX, mouseY);
        float k = 1 - (1 - opened) * (1 - opened) * (1 - opened), cx = width / 2f, cy = middle();
        image(g, RING, cx, cy, RING_SIZE * k, time * .25f, .8f * k);
        image(g, HEART, cx, cy, HEART_SIZE * k * (1 + .03f * Mth.sin(time * .1f)), -time * .6f, .85f);
        for (int i = 0; i < CHOICES; i++) {
            grown[i] = Mth.approach(grown[i], over == i ? 1 : 0, frame * .22f);
            float a = angle(i), x = cx + Mth.cos(a) * FAR * k, y = cy + Mth.sin(a) * FAR * k + 1.2f * Mth.sin(time * .08f + i * 1.7f), s = DISC * k * (1 + .14f * grown[i]);
            image(g, PLATE, x, y, s, 0, 1);
            if (grown[i] > .01f) {
                image(g, LIT, x, y, s, 0, grown[i]);
            }
            float big = 2 * k * (1 + .18f * grown[i]);
            if (big > .1f) {
                PoseStack ps = g.pose();
                ps.pushPose();
                ps.translate(x, y, 0);
                ps.scale(big, big, 1);
                g.renderItem(icons[i], -8, -8);
                ps.popPose();
            }
            if (opened >= 1) {
                float far = FAR + DISC / 2f + 7;
                g.drawString(font, Component.literal(String.valueOf(i + 1)), (int) (cx + Mth.cos(a) * far - 3), (int) (cy + Mth.sin(a) * far - 4), over == i ? 0xFFFFF0B8 : 0xFF7FC8A0, true);
            }
        }
        if (opened >= 1) {
            int y = (int) (cy + FAR + DISC / 2f + 18);
            g.drawCenteredString(font, over < 0 ? title : Component.translatable(words + ids[over]), width / 2, y, 0xFFFFE9A8);
            Component what = Component.translatable(over < 0 ? words + "hint" : words + ids[over] + ".what");
            for (FormattedCharSequence line : font.split(what, Math.min(width - 24, 280))) {
                y += 11;
                g.drawCenteredString(font, line, width / 2, y, 0xFFB6E8CC);
            }
        }
    }

    private float middle() {
        return height / 2f - 16;
    }

    /** A picture {@code size} wide about (x, y), turned by {@code degrees}. */
    private static void image(GuiGraphics g, ResourceLocation texture, float x, float y, float size, float degrees, float alpha) {
        if (size < 1) {
            return;
        }
        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(x, y, 0);
        ps.mulPose(Axis.ZP.rotationDegrees(degrees));
        ps.scale(size / 128, size / 128, 1);
        g.setColor(1, 1, 1, alpha);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blit(texture, -64, -64, 0, 0, 128, 128, 128, 128);
        g.setColor(1, 1, 1, 1);
        ps.popPose();
    }

    private int under(double mouseX, double mouseY) {
        double dx = mouseX - width / 2d, dy = mouseY - middle(), d = Math.sqrt(dx * dx + dy * dy);
        // Anywhere towards one of them will do
        return d < 22 || d > FAR + DISC ? -1 : Math.floorMod((int) Math.round((Math.atan2(dy, dx) + Math.PI / 2) / (Mth.TWO_PI / CHOICES)), CHOICES);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int at = button == 0 ? under(mouseX, mouseY) : -1;
        if (at >= 0) {
            choose(at);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        for (int i = 0; i < CHOICES; i++) {
            if (minecraft != null && minecraft.options.keyHotbarSlots[i].matches(key, scanCode)) {
                choose(i);
                return true;
            }
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    private void choose(int which) {
        told = true;
        PacketDistributor.sendToServer(new IllusionPackets.Choose(which));
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.ILLUSION_BLIND.get(), 1.3f));
        }
        onClose();
    }

    @Override
    public void onClose() {
        if (!told) {
            told = true;
            PacketDistributor.sendToServer(new IllusionPackets.Choose(0));
        }
        super.onClose();
    }
}
