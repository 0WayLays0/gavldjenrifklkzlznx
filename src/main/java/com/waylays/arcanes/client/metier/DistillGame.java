package com.waylays.arcanes.client.metier;

import com.waylays.arcanes.metier.MetierNet;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Distilling: a copper still on its fire, its swan neck, a coil of glass in cold water, a tap, a flask. Two things to mind. The
 * fire (Up and Down, or the wheel): the still wants to be in the green, or little comes over; too hot, it spits, and at last it
 * bursts. And the tap (click or Space): what comes over is not all good. The head and the tails are murky, the heart is the
 * remedy, bright; each is seen coming down the coil before it is at the tap. Open for the heart, shut for the rest: what is
 * let through the wrong way is lost, or spoils the flask. Harder: a narrower green, shorter turns.
 */
public class DistillGame extends MinigameScreen {
    private static final float DURATION = 24, NUDGE = .075f, BURST_AFTER = 1.8f;
    /** How long what comes over takes down the coil, in how many beads it is seen. */
    private static final float COIL = 2.5f;
    private static final int BEADS = 46;

    private final float half, wild;
    private final int good;
    /** What comes over, one after the other: until when (in what has come over), whether it is the heart. */
    private final List<float[]> runs = new ArrayList<>();
    private float heat = .28f, drift, hotFor, over, hearts, caught, spoilt, spat, lastDrop, drops, turned;
    private boolean open;

    public DistillGame(@Nullable MetierNet.Start start, double difficulty, long seed, ItemStack subject, ItemStack tool, List<ItemStack> inputs,
                       Component heading, Component sub, float perfectAt, float criticalBelow) {
        super(start, difficulty, seed, subject, tool, inputs, heading, sub, perfectAt, criticalBelow, 0xFFA87AE0);
        this.half = (float) Mth.clamp(.15 / Math.sqrt(difficulty), .075, .2);
        this.wild = (float) (.30 + .22 * difficulty);
        List<ItemStack> worked = McArt.worked(inputs, 1, 1, net.minecraft.world.item.Items.GLISTERING_MELON_SLICE);
        // The remedy's colour: its first ingredient's, brighter
        int c = McArt.mean(worked.get(0));
        float most = Math.max(1, Math.max(c >> 16 & 255, Math.max(c >> 8 & 255, c & 255)));
        this.good = 0xFF000000 | (int) ((c >> 16 & 255) * 250 / most) << 16 | (int) ((c >> 8 & 255) * 250 / most) << 8 | (int) ((c & 255) * 250 / most);
        // The head, then the heart broken by murky turns, then the tails
        float t = 3.2f;
        runs.add(new float[]{t, 0});
        while (t < 60) {
            t += (3.4f + random.nextFloat() * 2.2f) / (float) Math.sqrt(difficulty);
            runs.add(new float[]{t, 1});
            t += 1.3f + random.nextFloat() * 1.5f;
            runs.add(new float[]{t, 0});
        }
    }

    @Override
    protected List<Control> controls() {
        return List.of(control("up_down", "simple.distill.ctl"), control("click_space", "simple.distill.tap"));
    }

    @Override
    protected float liveScore() {
        return hearts <= .01f ? 0 : Mth.clamp((caught - spoilt * 1.1f) / Math.max(hearts, (time - 5.5f) * .5f) * 1.12f, 0, 1);
    }

    /** Whether what came over at {@code t} is the heart. */
    private boolean heart(float t) {
        for (float[] r : runs) {
            if (t < r[0]) {
                return r[1] > .5f;
            }
        }
        return false;
    }

    /** How fast it comes over: well in the green, barely when it is cold; hot, it hurries and spits. */
    private float flow() {
        float d = Math.abs(heat - .5f);
        return heat < .5f - half ? Mth.clamp(1 - (d - half) * 3.4f, .12f, 1) : 1 + Math.max(0, heat - .5f - half) * .8f;
    }

    @Override
    protected void update(float dt) {
        drift += (random.nextFloat() - .5f) * wild * 2.3f * dt;
        drift = Mth.clamp(drift * (1 - .4f * dt), -wild * .5f, wild * .5f);
        // The fire dies down by itself, a little
        heat = Mth.clamp(heat + (drift - .018f) * dt, 0, 1);
        float went = flow() * dt;
        over += went;
        boolean hot = heat > .5f + half;
        spat = hot ? spat + dt : 0;
        if (over > COIL) {
            // What is at the tap now went over a while ago; spat over, it is murky whatever it was
            boolean pure = heart(over - COIL) && spat < .5f;
            hearts += heart(over - COIL) ? went : 0;
            if (open) {
                if (pure) {
                    caught += went;
                } else {
                    spoilt += went;
                }
                drops += went * 5;
                if (drops >= 1) {
                    drops -= 1;
                    lastDrop = time;
                    sound(SoundEvents.POINTED_DRIPSTONE_DRIP_WATER_INTO_CAULDRON, pure ? 1.5f : .7f, .5f);
                }
                if (!pure) {
                    flash(tr(spat >= .5f ? "simple.distill.spits" : "simple.distill.murky"), BAD);
                }
            } else if (pure) {
                flash(tr("simple.distill.open"), PERFECT);
            }
        }
        hotFor = heat >= .97f ? hotFor + dt : Math.max(0, hotFor - dt);
        if (hotFor >= BURST_AFTER) {
            finish(liveScore() * .5f, true, tr("simple.distill.burst"));
        } else if (time >= DURATION) {
            finish(liveScore(), false, null);
        }
    }

    private void nudge(float by) {
        heat = Mth.clamp(heat + by, 0, 1);
        drift *= .6f;
        sound(by > 0 ? SoundEvents.FIRE_AMBIENT : SoundEvents.FIRE_EXTINGUISH, by > 0 ? 1.4f : 1.8f, by > 0 ? .4f : .12f);
    }

    private void tap() {
        open = !open;
        turned = time;
        sound(SoundEvents.COPPER_TRAPDOOR_OPEN, open ? 1.4f : 1.1f, .6f);
    }

    @Override
    protected void onKeyDown(int key) {
        if (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_W) {
            nudge(NUDGE);
        } else if (key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_S) {
            nudge(-NUDGE);
        } else if (key == GLFW.GLFW_KEY_SPACE) {
            tap();
        }
    }

    @Override
    protected void onMouseDown(double mx, double my, int button) {
        tap();
    }

    @Override
    protected void onScroll(double mx, double my, double dy) {
        if (dy != 0) {
            nudge(dy > 0 ? NUDGE : -NUDGE);
        }
    }

    @Override
    protected Component how() {
        return tr("simple.distill.how");
    }

    @Override
    protected float howY() {
        return AY0 + 10;
    }

    @Override
    protected int game() {
        return 4;
    }

    @Override
    protected void demo() {
        time = 11;
        over = 9.4f;
        hearts = 4;
        caught = 3.4f;
        heat = .55f;
        open = true;
        lastDrop = time;
    }

    /** What is seen of what came over at {@code t}. */
    private int bead(float t) {
        return t < 0 ? 0 : heart(t) ? good : 0xFF8A7E62;
    }

    @Override
    protected void drawGame(GuiGraphics g, float mx, float my) {
        McArt.board(g, "block/spruce_planks", "block/dark_oak_planks", 40, 194, 380, 206);
        boolean in = Math.abs(heat - .5f) <= half, hot = heat > .5f + half;
        float shiver = hot ? Mth.sin(time * 60) * Mth.clamp((heat - .5f - half) * 5, 0, 1.4f) : 0;
        // The hearth of bricks, and its fire as high as it is hot
        McArt.tiles(g, "block/bricks", 92, 176, 172, 194, 12, .9f);
        Draw.rect(g, 104, 180, 160, 194, 0xFF1A0E08);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        for (int i = 0; i < 3; i++) {
            float size = (12 + 20 * heat) * (i == 1 ? 1.15f : .85f), fx = 132 + (i - 1) * 17;
            PixelScene.tile(g, PixelScene.sprite("block/campfire_fire"), fx - size / 2, 196 - size, size, size, 1, 1, 1, 1);
        }
        g.setColor(1, 1, 1, 1);
        // The still: a belly of copper cut open on what boils in it, its hoops, its dome
        g.pose().pushPose();
        g.pose().translate(shiver, 0, 0);
        McArt.Batch b = new McArt.Batch(g);
        TextureAtlasSprite copper = tex("block/copper_block"), cut = tex("block/cut_copper"), water = tex("block/water_still"), dark = tex("block/polished_blackstone");
        for (int j = 0; j < 14; j++) {
            float y = 98 + j * 6, t = j / 13f, w = t < .30f ? 15 + 27 * Mth.sqrt(t / .30f) : 42 - 7 * Math.max(0, t - .8f) / .2f;
            for (float x = -48; x < 48; x += 6) {
                float mid = x + 3;
                if (Math.abs(mid) > w) {
                    continue;
                }
                float u = Math.floorMod((int) (x / 6), 4) / 4f, v = (j % 4) / 4f, light = 1.02f - .30f * (mid + 48) / 96;
                boolean window = Math.abs(mid) < 24 && j > 5 && j < 12;
                boolean hoop = j == 4 || j == 12;
                if (window) {
                    boolean liquid = j > 6;
                    b.part(liquid ? water : dark, 132 + x, y, 6, 6, u, v, u + .25f, v + .25f, liquid ? McArt.lit(Draw.lerp(good, 0xFFFFFFFF, .15f), .75f + .25f * heat) : McArt.lit(0xFFFFFF, .5f));
                } else {
                    b.part(hoop ? cut : copper, 132 + x, y, 6, 6, u, v, u + .25f, v + .25f, McArt.lit(hot ? 0xFFD8C0 : 0xFFFFFF, hoop ? light * .72f : light));
                }
            }
        }
        b.draw();
        // It boils: bubbles, the more the hotter
        int n = (int) (3 + 14 * heat);
        for (int i = 0; i < n; i++) {
            float t = (time * (.5f + heat * 1.4f) + i * .37f) % 1, bx = 111 + (i * 53 % 42);
            McArt.particle(g, "bubble", bx, 168 - 30 * t, 4 + 4 * t, 0xFFFFFF, .9f * (1 - t * .5f));
        }
        Draw.rect(g, 107, 133, 157, 134, 0x90FFFFFF);
        g.pose().popPose();
        // The swan neck, and the vapour in it
        float[][] neck = {{132, 98}, {134, 84}, {146, 76}, {178, 76}, {200, 82}, {212, 92}};
        for (int i = 0; i + 1 < neck.length; i++) {
            McArt.bar(g, "block/copper_block", neck[i][0], neck[i][1], neck[i + 1][0], neck[i + 1][1], 11 - i * .8f, 1 - .03f * i);
        }
        McArt.block(g, "block/cut_copper", 124, 92, 16, 6, .8f);
        // The tub of cold water, and the coil in it: what comes over goes down, bead by bead, its colour told in advance
        McArt.tiles(g, "block/barrel_side", 196, 96, 290, 178, 14, .62f);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        McArt.block(g, "block/water_still", 200, 100, 86, 74, 0x4A78E0, 1, .62f);
        Draw.rect(g, 196, 96, 290, 99, 0xFF6A4A2C);
        Draw.rect(g, 196, 175, 290, 178, 0xFF4A321E);
        for (int side = 0; side < 2; side++) {
            for (int i = 0; i < BEADS; i++) {
                float t = i / (BEADS - 1f);
                float a = t * Mth.TWO_PI * 4, x = 243 + 32 * Mth.cos(a), y = 104 + 62 * t + 3 * Mth.sin(a);
                boolean front = Mth.sin(a) >= 0;
                if (front != (side == 1)) {
                    continue;
                }
                int c = bead(over - COIL * t);
                Draw.rect(g, x - 4.5f, y - 4, x + 4.5f, y + 4, front ? 0xB0D8F0FF : 0x60A8C8E8);
                if (c != 0) {
                    Draw.rect(g, x - 3.2f, y - 2.8f, x + 3.2f, y + 2.8f, front ? c : Draw.lerp(c, 0xFF284078, .45f));
                    Draw.rect(g, x - 3.2f, y - 2.8f, x + 3.2f, y - 1.6f, front ? 0x80FFFFFF : 0x20FFFFFF);
                }
            }
        }
        // The tap: a lever of gold, along the pipe when it is open
        McArt.bar(g, "block/copper_block", 275, 168, 322, 168, 9, 1);
        McArt.block(g, "block/cut_copper", 300, 160, 14, 16, 1);
        McArt.bar(g, "block/copper_block", 319, 166, 319, 176, 8, .95f);
        float q = Mth.clamp((time - turned) * 6, 0, 1), lever = open ? 90 * (1 - q) : 90 * q;
        g.pose().pushPose();
        g.pose().translate(307, 159, 0);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-lever));
        McArt.block(g, "block/gold_block", -2, -2.5f, 17, 5, 1);
        g.pose().popPose();
        int now = bead(over - COIL);
        boolean pure = over > COIL && heart(over - COIL) && spat < .5f;
        Draw.rect(g, 302, 163, 312, 173, 0xFF000000);
        Draw.rect(g, 303, 164, 311, 172, now == 0 ? 0xFF303038 : pure ? good : 0xFF8A7E62);
        // The flask, and what was caught: clear, or clouded by what should have stayed out
        float full = Mth.clamp((caught + spoilt) / 13, 0, 1), cloud = caught + spoilt <= 0 ? 0 : spoilt / (caught + spoilt);
        Draw.rect(g, 303, 184, 335, 194, 0x30FFFFFF);
        for (int j = 0; j < 8; j++) {
            float w = j < 2 ? 5 : 8 + j * 1.5f, y = 178 + j * 2;
            boolean wet = 1 - j / 8f <= full * 1.05f;
            Draw.rect(g, 319 - w, y, 319 + w, y + 2, wet ? Draw.lerp(good, 0xFF6E6450, cloud) : 0x5088A0B8);
            Draw.rect(g, 319 - w - 1, y, 319 - w, y + 2, 0xD0E8F4FF);
            Draw.rect(g, 319 + w, y, 319 + w + 1, y + 2, 0xD0E8F4FF);
        }
        if (open && now != 0) {
            float t = Mth.clamp((time - lastDrop) / .22f, 0, 1);
            Draw.rect(g, 317.5f, 176 + 8 * t, 320.5f, 180 + 8 * t, pure ? good : 0xFF8A7E62);
        }
        // The heat's glass, the green to keep it in
        float gx = AX0 + 22, g0 = AY0 + 36, g1 = AY1 - 38, y = Mth.lerp(heat, g1, g0);
        plate(g, gx - 10, g0 - 8, gx + 26, g1 + 16);
        track(g, gx, g0, gx + 14, g1);
        Draw.rect(g, gx, Mth.lerp(.5f + half, g1, g0), gx + 14, Mth.lerp(.5f - half, g1, g0), Draw.argb(170, ZONE));
        Draw.rect(g, gx, g0, gx + 14, g0 + 4, BAD);
        fill(g, gx + 3, y, gx + 11, g1 - 1, Draw.lerp(0xFF5A8AFF, 0xFFFF7A3A, heat));
        Draw.rect(g, gx - 4, y - 1, gx + 18, y + 1, in ? GOOD : hotFor > 0 ? BAD : 0xFFFFFFFF);
        centered(g, tr("simple.distill.heat"), gx + 8, g1 + 5, in ? GOOD : TEXT, .7f);
        // What it is to be, what is left of the time
        Draw.itemAt(g, subject, AX1 - 26, AY0 + 52, 24);
        platedLeft(g, tr("simple.time_left", Math.max(0, Math.round(DURATION - time))), AX1 - 62, AY0 + 76, TEXT, .8f);
    }
}
