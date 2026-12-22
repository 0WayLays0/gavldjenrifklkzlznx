package com.waylays.arcanes.client.render.umbra;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.umbra.ForgeForm;
import com.waylays.arcanes.network.ForgePackets;
import com.waylays.arcanes.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * What the Abyssal Forge's mass is to be: a black heart that heaves, six shapes about it held on black strands. Chosen with
 * a click, or with 1 to 6; left without choosing, it is a blade.
 */
public class ForgeScreen extends Screen {
    private static final ResourceLocation MASS = gui("mass"), SHARD = gui("shard"), LIT = gui("shard_lit"), STRAND = gui("strand");
    private static final int FAR = 84, SHARD_SIZE = 72, MASS_SIZE = 104, ICON = 40;
    private static final ForgeForm[] FORMS = ForgeForm.values();

    private final float[] grown = new float[FORMS.length];
    private float opened, time;
    private int over = -1;
    private boolean told;

    private ForgeScreen() {
        super(Component.translatable("gui.arcanes_oublies.forge"));
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new ForgeScreen());
    }

    private static ResourceLocation gui(String name) {
        return ArcanesOublies.id("textures/gui/forge/" + name + ".png");
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** The world stays in sight, only darker. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fillGradient(0, 0, width, height, 0x68000000, 0xA0000000);
    }

    private static float angle(int i) {
        return -Mth.HALF_PI + i * Mth.TWO_PI / FORMS.length;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        float frame = minecraft == null ? 1 : minecraft.getTimer().getRealtimeDeltaTicks();
        opened = Math.min(1, opened + frame * .12f);
        time += frame;
        over = under(mouseX, mouseY);
        float k = 1 - (1 - opened) * (1 - opened) * (1 - opened), cx = width / 2f, cy = middle();
        for (int i = 0; i < FORMS.length; i++) {
            grown[i] = Mth.approach(grown[i], over == i ? 1 : 0, frame * .22f);
            // The strands that hold them to the heart
            float a = angle(i), half = FAR * k * .5f;
            image(g, STRAND, cx + Mth.cos(a) * half, cy + Mth.sin(a) * half, FAR * k * 1.1f, a * Mth.RAD_TO_DEG + 2.5f * Mth.sin(time * .08f + i * 2), .9f);
        }
        float heave = 1 + .035f * Mth.sin(time * .13f);
        image(g, MASS, cx, cy, MASS_SIZE * k * heave, time * .5f, 1);
        image(g, MASS, cx, cy, MASS_SIZE * .8f * k / heave, -time * .8f + 70, 1);
        for (int i = 0; i < FORMS.length; i++) {
            float a = angle(i), bob = 1.6f * Mth.sin(time * .09f + i * 1.7f), x = cx + Mth.cos(a) * FAR * k, y = cy + Mth.sin(a) * FAR * k + bob, s = SHARD_SIZE * k * (1 + .14f * grown[i]);
            image(g, SHARD, x, y, s, i * 60 + 3 * Mth.sin(time * .05f + i), 1);
            if (grown[i] > .01f) {
                image(g, LIT, x, y, s, i * 60 + 3 * Mth.sin(time * .05f + i), grown[i]);
            }
            image(g, gui(FORMS[i].id()), x, y, ICON * k * (1 + .18f * grown[i]), 0, .8f + .2f * grown[i]);
            if (opened >= 1) {
                float far = FAR + SHARD_SIZE / 2f + 5;
                Component key = Component.literal(String.valueOf(i + 1));
                g.drawString(font, key, (int) (cx + Mth.cos(a) * far - 3), (int) (cy + Mth.sin(a) * far - 4), over == i ? 0xFFFFFFFF : 0xFF8A93A3, true);
            }
        }
        if (opened >= 1) {
            int y = (int) (cy + FAR + SHARD_SIZE / 2f + 14);
            Component name = over < 0 ? title : Component.translatable("gui.arcanes_oublies.forge." + FORMS[over].id());
            Component what = Component.translatable(over < 0 ? "gui.arcanes_oublies.forge.hint" : "gui.arcanes_oublies.forge." + FORMS[over].id() + ".what");
            g.drawCenteredString(font, name, width / 2, y, 0xFFF2F6FF);
            for (FormattedCharSequence line : font.split(what, Math.min(width - 24, 280))) {
                y += 11;
                g.drawCenteredString(font, line, width / 2, y, 0xFFA9B2C2);
            }
        }
    }

    private float middle() {
        return height / 2f - 14;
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
        return d < 22 || d > FAR + SHARD_SIZE ? -1 : Math.floorMod((int) Math.round((Math.atan2(dy, dx) + Math.PI / 2) / (Mth.TWO_PI / FORMS.length)), FORMS.length);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int at = button == 0 ? under(mouseX, mouseY) : -1;
        if (at >= 0) {
            choose(FORMS[at]);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        for (int i = 0; i < FORMS.length; i++) {
            if (minecraft != null && minecraft.options.keyHotbarSlots[i].matches(key, scanCode)) {
                choose(FORMS[i]);
                return true;
            }
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    private void choose(ForgeForm form) {
        told = true;
        PacketDistributor.sendToServer(new ForgePackets.Choose(form.ordinal()));
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.VOID_FORGE.get(), 1.4f));
        }
        onClose();
    }

    @Override
    public void onClose() {
        if (!told) {
            told = true;
            PacketDistributor.sendToServer(new ForgePackets.Choose(ForgeForm.BLADE.ordinal()));
        }
        super.onClose();
    }
}
