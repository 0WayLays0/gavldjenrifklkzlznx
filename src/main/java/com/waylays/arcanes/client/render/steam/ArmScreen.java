package com.waylays.arcanes.client.render.steam;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.steam.ArmForm;
import com.waylays.arcanes.network.ArmPackets;
import com.waylays.arcanes.registry.ModSounds;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The panel of the arcane prosthesis: a great wheel of brass and four medallions meshed with it, one for each thing the
 * hand can turn into; its middle makes a hand of it again. Chosen with a click, or with 1 to 4.
 */
public class ArmScreen extends Screen {
    private static final ResourceLocation WHEEL = gui("wheel"), MEDAL = gui("medal"), MEDAL_LIT = gui("medal_lit"), HUB = gui("hub");
    /** Up, right, down, left. */
    private static final ArmForm[] FORMS = {ArmForm.CANNON, ArmForm.BLADE, ArmForm.SPRING, ArmForm.PINCER};
    private static final int FAR = 78, MEDAL_SIZE = 76, WHEEL_SIZE = 148, HUB_SIZE = 56, ICON = 44;

    private final ArmForm now;
    private final float[] grown = new float[5];
    private float opened, spin;
    /** What the mouse is over: 0 to 3 a medallion, 4 the middle, -1 none. */
    private int over = -1;

    public ArmScreen(ArmForm now) {
        super(Component.translatable("gui.arcanes_oublies.arm"));
        this.now = now;
    }

    private static ResourceLocation gui(String name) {
        return ArcanesOublies.id("textures/gui/arm/" + name + ".png");
    }

    private static ResourceLocation icon(ArmForm form) {
        return gui(form.id());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** The world stays in sight, only a little darker. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fillGradient(0, 0, width, height, 0x50100818, 0x90100818);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        float frame = minecraft == null ? 1 : minecraft.getTimer().getRealtimeDeltaTicks();
        opened = Math.min(1, opened + frame * .14f);
        over = under(mouseX, mouseY);
        spin += frame * (over >= 0 ? 1.6f : .5f);
        float k = Machines.settle(opened), cx = width / 2f, cy = height / 2f - 8;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        image(g, WHEEL, cx, cy, WHEEL_SIZE * k, spin + (1 - opened) * 160, 1);
        for (int i = 0; i < FORMS.length; i++) {
            grown[i] = Mth.approach(grown[i], over == i ? 1 : 0, frame * .22f);
            float a = -Mth.HALF_PI + i * Mth.HALF_PI, out = FAR * k, s = MEDAL_SIZE * k * (1 + .12f * grown[i]);
            float x = cx + Mth.cos(a) * out, y = cy + Mth.sin(a) * out;
            // Meshed with the great wheel: they turn against it
            image(g, MEDAL, x, y, s, -spin * WHEEL_SIZE / MEDAL_SIZE - (1 - opened) * 200, 1);
            float lit = Math.max(grown[i], FORMS[i] == now ? .55f : 0);
            if (lit > .01f) {
                image(g, MEDAL_LIT, x, y, s, 0, lit);
            }
            image(g, icon(FORMS[i]), x, y, ICON * k * (1 + .16f * grown[i]), 0, 1);
            if (opened >= 1) {
                Component key = Component.literal(String.valueOf(i + 1));
                g.drawString(font, key, (int) (x + (i == 3 ? -MEDAL_SIZE / 2f - 9 : i == 1 ? MEDAL_SIZE / 2f + 5 : 34)), (int) (y - 4), over == i ? 0xFFFFE2A0 : 0xFFB49A6A, true);
            }
        }
        grown[4] = Mth.approach(grown[4], over == 4 ? 1 : 0, frame * .22f);
        image(g, HUB, cx, cy, HUB_SIZE * k * (1 + .10f * grown[4]), 0, 1);
        image(g, icon(ArmForm.HAND), cx, cy, 34 * k * (1 + .14f * grown[4]), 0, now == ArmForm.HAND || over == 4 ? 1 : .75f);
        if (opened >= 1) {
            ArmForm told = over < 0 ? now : over == 4 ? ArmForm.HAND : FORMS[over];
            int y = (int) (cy + FAR + MEDAL_SIZE / 2f + 10);
            Component name = Component.translatable("gui.arcanes_oublies.arm." + told.id()), what = Component.translatable("gui.arcanes_oublies.arm." + told.id() + ".what");
            g.drawCenteredString(font, name, width / 2, y, 0xFFFFD98A);
            for (FormattedCharSequence line : font.split(what, Math.min(width - 24, 280))) {
                y += 11;
                g.drawCenteredString(font, line, width / 2, y, 0xFFE2D6F4);
            }
        }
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
        g.blit(texture, -64, -64, 0, 0, 128, 128, 128, 128);
        g.setColor(1, 1, 1, 1);
        ps.popPose();
    }

    private int under(double mouseX, double mouseY) {
        double dx = mouseX - width / 2d, dy = mouseY - (height / 2d - 8), d = Math.sqrt(dx * dx + dy * dy);
        if (d < HUB_SIZE * .45) {
            return 4;
        }
        // Anywhere towards one of them will do
        return d > FAR + MEDAL_SIZE ? -1 : Math.floorMod((int) Math.round((Math.atan2(dy, dx) + Math.PI / 2) / (Math.PI / 2)), 4);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int at = button == 0 ? under(mouseX, mouseY) : -1;
        if (at >= 0) {
            choose(at == 4 ? ArmForm.HAND : FORMS[at]);
        } else {
            onClose();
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

    private void choose(ArmForm form) {
        if (form != now && minecraft != null) {
            PacketDistributor.sendToServer(new ArmPackets.Choose(form.ordinal()));
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.STEAM_COG.get(), 1.1f));
        }
        onClose();
    }
}
