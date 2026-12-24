package com.waylays.arcanes.client.metier;

import com.waylays.arcanes.metier.MetierDefs;
import com.waylays.arcanes.metier.MetierNet;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Random;

/**
 * The frame every trade's minigame is played in, scaled to the screen, in Minecraft's own look: the window built of the
 * trade's material (planks, bricks, deepslate), and behind the play area that trade's scene made of the game's blocks
 * ({@link PixelScene}: the mine, the field, the smithy...). A header (what is worked, how hard), the game's pieces on
 * dark plates like the game's tooltips, bevelled bars like its experience bar, the quality bar with the success and
 * perfect marks, the keys written along the bottom; a countdown before, the result after, in words. A minigame
 * started from the editor is a trial: nothing is sent, nothing given.
 */
public abstract class MinigameScreen extends Screen {
    /** The window's size in its own units (it is scaled to fit the screen). */
    protected static final int W = 420, H = 272;
    /** The play area, in the window. */
    protected static final int AX0 = 12, AY0 = 46, AX1 = 408, AY1 = 226;
    private static final long INTRO = 2000;
    /** The server takes a game played quicker than this for a cheat: one won sooner waits until then (seconds). */
    private static final float MIN_PLAY = 2.7f;

    /** The colours every game uses: text, dimmed text, a bar's track, success, perfect, failure. */
    protected static final int TEXT = 0xFFF2EEE6, DIM = 0xFFB8B2A8, TRACK = 0xFF2A2A2E, GOOD = 0xFF7CE07A, PERFECT = 0xFFFFD84A, BAD = 0xFFFF6A5A,
            ZONE = 0xFF3C8A34;

    private enum State {INTRO, PLAY, WAITING, RESULT}

    /** A key and what it does, written along the bottom of the play area. */
    protected record Control(Component key, Component label) {}

    @Nullable
    protected final MetierNet.Start start;
    protected final double difficulty;
    protected final Random random;
    protected final ItemStack subject, tool;
    protected final List<ItemStack> inputs;
    private final Component heading, subheading;
    private final float perfectAt, criticalBelow;
    protected final int theme;

    private State state = State.INTRO;
    private long stateAt = Util.getMillis();
    private long lastFrame = Util.getMillis();
    protected float time;
    private float finalScore, shownScore;
    @Nullable
    private Component reason;
    @Nullable
    private MetierNet.Outcome outcome;
    private int practiceOutcome = -1;
    @Nullable
    private Component stopped;
    private long escapeAt = -10000;
    /** Where the window is on screen, and its scale. */
    protected float left, top, k = 1;
    @Nullable
    private Component flash;
    private int flashColor;
    private long flashAt;
    @Nullable
    private Screen returnTo;
    /** A game won before {@link #MIN_PLAY}: its result, held until then. */
    private boolean held;
    private float heldScore;
    @Nullable
    private Component heldWhy;

    protected MinigameScreen(@Nullable MetierNet.Start start, double difficulty, long seed, ItemStack subject, ItemStack tool, List<ItemStack> inputs,
                             Component heading, Component subheading, float perfectAt, float criticalBelow, int theme) {
        super(heading);
        this.start = start;
        this.difficulty = difficulty;
        this.random = new Random(seed);
        this.subject = subject;
        this.tool = tool;
        this.inputs = inputs;
        this.heading = heading;
        this.subheading = subheading;
        this.perfectAt = perfectAt;
        this.criticalBelow = criticalBelow;
        this.theme = theme;
    }

    public MinigameScreen returnTo(@Nullable Screen screen) {
        returnTo = screen;
        return this;
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(returnTo);
    }

    @Override
    protected void init() {
        k = Mth.clamp(Math.min((width - 16) / (float) W, (height - 12) / (float) H), .5f, 3.2f);
        left = (width - W * k) / 2;
        top = (height - H * k) / 2;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---------------------------------------------------------------- for the games

    /** Advances the game by {@code dt} seconds. */
    protected abstract void update(float dt);

    /** Which trade this is ({@code MetierDefs.Game} order): its scene and the material of its window. */
    protected abstract int game();

    /** Draws the game in the play area (window units; the mouse too), with flat bars and text only. */
    protected abstract void drawGame(GuiGraphics g, float mx, float my);

    /** The keys, written along the bottom of the play area. */
    protected abstract List<Control> controls();

    /** The score so far (0 to 1), for the quality bar. */
    protected abstract float liveScore();

    /** The one line that says what to do, along the top of the play area; a move's feedback stands in its place a moment. */
    protected abstract Component how();

    /** What the result says when no item is given: nothing got, or (the healers' care) what was done. */
    protected Component nothingGiven(MetierDefs.Outcome outcome) {
        return tr("game.nothing");
    }

    /** The sprite {@code texture} of the blocks' sheet. */
    protected static net.minecraft.client.renderer.texture.TextureAtlasSprite tex(String texture) {
        return PixelScene.sprite(texture);
    }

    /** How far down that line is (window units). */
    protected float howY() {
        return AY0 + 14;
    }

    protected static Control control(String key, String label) {
        return new Control(Component.translatable("metier.arcanes_oublies.key." + key), Component.translatable("metier.arcanes_oublies." + label));
    }

    protected void onMouseDown(double mx, double my, int button) {
    }

    protected void onMouseUp(double mx, double my, int button) {
    }

    protected void onMouseDrag(double mx, double my, int button) {
    }

    protected void onKeyDown(int key) {
    }

    protected void onKeyUp(int key) {
    }

    protected void onScroll(double mx, double my, double dy) {
    }

    /** As if it had been played a while (for the photos of the smoke test, where no hand plays). */
    protected void demo() {
    }

    /** See {@link #demo}: only in a trial, once it has begun. */
    public void showPlayed() {
        if (start == null && playing()) {
            demo();
        }
    }

    protected boolean playing() {
        return state == State.PLAY;
    }

    /** The game is over: {@code score} 0 to 1, or a critical failure ({@code why}). */
    protected void finish(float score, boolean critical, @Nullable Component why) {
        if (state != State.PLAY) {
            return;
        }
        if (!critical && time < MIN_PLAY) {
            // Too quick for the server: the result waits a moment
            if (!held) {
                held = true;
                heldScore = score;
                heldWhy = why;
            }
            return;
        }
        finalScore = Mth.clamp(score, 0, 1);
        reason = why;
        setState(State.WAITING);
        if (start != null) {
            PacketDistributor.sendToServer(new MetierNet.Result(start.session(), finalScore, critical));
        } else {
            practiceOutcome = critical || finalScore < criticalBelow ? 0 : finalScore >= perfectAt ? 2 : 1;
            setState(State.RESULT);
        }
        sound(critical ? SoundEvents.ITEM_BREAK : SoundEvents.NOTE_BLOCK_BELL.value(), critical ? .8f : 1.2f, .6f);
    }

    /** A word shown a moment at the top of the play area ("Bien !", "Raté"). */
    protected void flash(Component text, int color) {
        flash = text;
        flashColor = color;
        flashAt = Util.getMillis();
    }

    protected void sound(SoundEvent sound, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    protected boolean inArea(double mx, double my) {
        return mx >= AX0 && mx < AX1 && my >= AY0 && my < AY1;
    }

    // ---------------------------------------------------------------- simple drawing for the games

    /** A bar like the game's experience bar, from {@code x0} to {@code x1}: a black edge, a sunk track, then {@code fill} (0 to 1) of it in {@code color}. */
    protected static void bar(GuiGraphics g, float x0, float y0, float x1, float y1, float fill, int color) {
        track(g, x0, y0, x1, y1);
        float f = Mth.clamp(fill, 0, 1);
        if (f > 0) {
            fill(g, x0 + 1, y0 + 1, x0 + 1 + (x1 - x0 - 2) * f, y1 - 1, color);
        }
    }

    /** A bar's sunk track with its black edge (nothing in it). */
    protected static void track(GuiGraphics g, float x0, float y0, float x1, float y1) {
        Draw.rect(g, x0 - 1, y0 - 1, x1 + 1, y1 + 1, 0xFF000000);
        Draw.rect(g, x0, y0, x1, y1, TRACK);
        Draw.rect(g, x0, y0, x1, y0 + 1, 0xFF161618);
    }

    /** A pixel fill, lit along its top and shaded along its bottom, as the game draws its bars. */
    protected static void fill(GuiGraphics g, float x0, float y0, float x1, float y1, int color) {
        if (x1 - x0 <= 0 || y1 - y0 <= 0) {
            return;
        }
        Draw.rect(g, x0, y0, x1, y1, color);
        float edge = Math.min(1.5f, (y1 - y0) / 4);
        Draw.rect(g, x0, y0, x1, y0 + edge, Draw.lerp(color, 0xFFFFFFFF, .35f));
        Draw.rect(g, x0, y1 - edge, x1, y1, Draw.lerp(color, 0xFF000000, .35f));
    }

    /**
     * A box like a slot of the game's inventory: a black edge, light along the top and left, shade along the bottom and
     * right; {@code edge}, if not dark, outlines it (the box being pointed at or to press).
     */
    protected static void box(GuiGraphics g, float x0, float y0, float x1, float y1, int fill, int edge) {
        boolean lit = (edge >> 16 & 255) + (edge >> 8 & 255) + (edge & 255) > 300;
        Draw.rect(g, x0 - 1, y0 - 1, x1 + 1, y1 + 1, lit ? edge : 0xFF000000);
        Draw.rect(g, x0, y0, x1, y1, fill);
        Draw.rect(g, x0, y0, x1, y0 + 1.5f, Draw.lerp(fill, 0xFFFFFFFF, .22f));
        Draw.rect(g, x0, y0, x0 + 1.5f, y1, Draw.lerp(fill, 0xFFFFFFFF, .22f));
        Draw.rect(g, x0, y1 - 1.5f, x1, y1, Draw.lerp(fill, 0xFF000000, .4f));
        Draw.rect(g, x1 - 1.5f, y0, x1, y1, Draw.lerp(fill, 0xFF000000, .4f));
    }

    /** A dark see-through plate behind words or pieces, edged in violet like the game's tooltips. */
    protected static void plate(GuiGraphics g, float x0, float y0, float x1, float y1) {
        Draw.rect(g, x0 + 1, y0, x1 - 1, y1, 0xE0100010);
        Draw.rect(g, x0, y0 + 1, x1, y1 - 1, 0xE0100010);
        Draw.vgrad(g, x0 + 1, y0 + 1, x0 + 2, y1 - 1, 0xA05000FF, 0xA028007F);
        Draw.vgrad(g, x1 - 2, y0 + 1, x1 - 1, y1 - 1, 0xA05000FF, 0xA028007F);
        Draw.rect(g, x0 + 1, y0 + 1, x1 - 1, y0 + 2, 0xA05000FF);
        Draw.rect(g, x0 + 1, y1 - 2, x1 - 1, y1 - 1, 0xA028007F);
    }

    /** A line of words centred on cx, on its plate. */
    protected static void plated(GuiGraphics g, Component c, float cx, float y, int color, float scale) {
        float w = Draw.width(c, scale);
        plate(g, cx - w / 2 - 6, y - 4, cx + w / 2 + 6, y + 9 * scale + 3);
        centered(g, c, cx, y, color, scale);
    }

    /** A line of words from x, on its plate. */
    protected static void platedLeft(GuiGraphics g, Component c, float x, float y, int color, float scale) {
        plate(g, x - 6, y - 4, x + Draw.width(c, scale) + 6, y + 9 * scale + 3);
        text(g, c, x, y, color, scale);
    }

    protected static void text(GuiGraphics g, Component c, float x, float y, int color, float scale) {
        Draw.text(g, c, x, y, color, scale);
    }

    protected static void centered(GuiGraphics g, Component c, float cx, float y, int color, float scale) {
        Draw.centered(g, c, cx, y, color, scale);
    }

    protected static Component tr(String key, Object... args) {
        return Component.translatable("metier.arcanes_oublies." + key, args);
    }

    // ---------------------------------------------------------------- from the server

    void outcome(MetierNet.Outcome o) {
        outcome = o;
        setState(State.RESULT);
    }

    void stopped(Component why) {
        stopped = why;
        setState(State.RESULT);
    }

    /** Whether the server has said what came of it (or called it off). */
    public boolean settled() {
        return outcome != null || stopped != null;
    }

    /** The outcome's ordinal ({@link MetierDefs.Outcome}), or -1. */
    public int outcomeOrdinal() {
        return outcome == null ? -1 : outcome.outcome();
    }

    public int session() {
        return start == null ? -1 : start.session();
    }

    private void setState(State s) {
        state = s;
        stateAt = Util.getMillis();
    }

    private int resultIndex() {
        return Mth.clamp(outcome != null ? outcome.outcome() : practiceOutcome, 0, 2);
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0xA0000000);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        long now = Util.getMillis();
        float dt = Math.min(.05f, (now - lastFrame) / 1000f);
        lastFrame = now;
        if (state == State.INTRO && now - stateAt > INTRO) {
            setState(State.PLAY);
            sound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.6f, .5f);
        }
        if (state == State.PLAY) {
            time += dt;
            if (held) {
                if (time >= MIN_PLAY) {
                    finish(heldScore, false, heldWhy);
                }
            } else {
                update(dt);
            }
        }
        shownScore = Mth.lerp(Math.min(1, dt * 8), shownScore, state == State.PLAY || state == State.INTRO ? liveScore() : finalScore);
        float mx = (mouseX - left) / k, my = (mouseY - top) / k;
        g.pose().pushPose();
        g.pose().translate(left, top, 0);
        g.pose().scale(k, k, 1);
        drawWindow(g);
        g.enableScissor((int) (left + AX0 * k), (int) (top + AY0 * k), (int) Math.ceil(left + AX1 * k), (int) Math.ceil(top + AY1 * k));
        // The trade's place, behind everything in the play area
        PixelScene.draw(g, game(), AX0, AY0, AX1, (now % 1_000_000L) / 1000f);
        // In front of the blocks drawn whole in the scene (they stand forward, as items do)
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        if (state == State.PLAY) {
            drawGame(g, mx, my);
            drawControls(g);
            if (flash != null && now - flashAt < 700) {
                plated(g, flash, (AX0 + AX1) / 2f, howY() - 1, flashColor, 1.1f);
            } else {
                plated(g, how(), (AX0 + AX1) / 2f, howY(), TEXT, .9f);
            }
            if (now - escapeAt < 2500) {
                plated(g, tr("game.give_up"), (AX0 + AX1) / 2f, AY1 - 30, BAD, 1);
            }
        } else if (state == State.INTRO) {
            drawIntro(g, now);
        } else {
            drawResult(g, now);
        }
        g.pose().popPose();
        g.disableScissor();
        drawQuality(g);
        g.pose().popPose();
    }

    private void drawWindow(GuiGraphics g) {
        // The window, built of the trade's material and darkened for the words, with the game's bevel
        Draw.rect(g, -2, -2, W + 2, H + 2, 0xFF000000);
        PixelScene.tiles(g, PixelScene.frame(game()), 0, 0, W, H, 18, .38f);
        Draw.vgrad(g, 0, 0, W, AY0 - 3, 0x70000000, 0x10000000);
        Draw.rect(g, 0, 0, W, 1.5f, 0x60FFFFFF);
        Draw.rect(g, 0, 0, 1.5f, H, 0x60FFFFFF);
        Draw.rect(g, 0, H - 1.5f, W, H, 0xA0000000);
        Draw.rect(g, W - 1.5f, 0, W, H, 0xA0000000);
        // A rule of the trade's colour under the header
        Draw.rect(g, 8, AY0 - 6, W - 8, AY0 - 5, Draw.argb(160, Draw.lerp(theme, 0xFFFFFFFF, .3f)));
        text(g, heading, 12, 10, 0xFFFFF4D8, 1.2f);
        text(g, subheading, 12, 27, DIM, .85f);
        // How hard, as dots
        int pips = (int) Mth.clamp(Math.round(difficulty * 2), 1, 6);
        StringBuilder dots = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            dots.append(i < pips ? '●' : '○');
        }
        Component hard = Component.empty().append(tr("game.difficulty")).append(" " + dots);
        text(g, hard, W - 12 - Draw.width(hard, .85f), 14, difficulty > 1.25 ? BAD : difficulty < .9 ? GOOD : PERFECT, .85f);
        // The play area sunk into it: dark above and on the left, lit below and on the right
        Draw.rect(g, AX0 - 2, AY0 - 2, AX1 + 2, AY1 + 2, 0xFF000000);
        Draw.rect(g, AX0 - 2, AY1 + 1, AX1 + 2, AY1 + 2, 0x70FFFFFF);
        Draw.rect(g, AX1 + 1, AY0 - 2, AX1 + 2, AY1 + 2, 0x70FFFFFF);
    }

    private void drawControls(GuiGraphics g) {
        List<Control> list = controls();
        if (list.isEmpty()) {
            return;
        }
        Component line = Component.empty();
        for (int i = 0; i < list.size(); i++) {
            Control c = list.get(i);
            if (i > 0) {
                line = line.copy().append(Component.literal("   ·   ").withColor(DIM & 0xFFFFFF));
            }
            line = line.copy().append(c.key().copy().withColor(PERFECT & 0xFFFFFF)).append(Component.literal(" : ").withColor(DIM & 0xFFFFFF))
                    .append(c.label().copy().withColor(TEXT & 0xFFFFFF));
        }
        plated(g, line, (AX0 + AX1) / 2f, AY1 - 14, TEXT, .85f);
    }

    private void drawQuality(GuiGraphics g) {
        float x0 = 76, x1 = W - 96, y = AY1 + 18;
        float s = Mth.clamp(shownScore, 0, 1);
        int color = s >= perfectAt ? PERFECT : s >= criticalBelow ? GOOD : BAD;
        text(g, tr("game.quality"), 14, y, TEXT, .9f);
        bar(g, x0, y, x1, y + 8, s, color);
        float pc = x0 + (x1 - x0) * perfectAt, cc = x0 + (x1 - x0) * criticalBelow;
        Draw.rect(g, pc - .5f, y - 3, pc + .5f, y + 11, PERFECT);
        Draw.rect(g, cc - .5f, y - 3, cc + .5f, y + 11, BAD);
        text(g, tr("outcome." + (s >= perfectAt ? "perfect" : s >= criticalBelow ? "partial" : "critical")), x1 + 10, y, color, .9f);
    }

    private void drawIntro(GuiGraphics g, long now) {
        float t = (now - stateAt) / (float) INTRO;
        float cx = (AX0 + AX1) / 2f, cy = (AY0 + AY1) / 2f;
        plate(g, AX0 + 50, AY0 + 12, AX1 - 50, AY1 - 12);
        centered(g, heading, cx, AY0 + 22, TEXT, 1.3f);
        centered(g, Component.literal(String.valueOf(Math.max(1, 3 - (int) (t * 3)))), cx, cy - 12, PERFECT, 3);
        List<Control> list = controls();
        for (int i = 0; i < list.size(); i++) {
            Control c = list.get(i);
            centered(g, Component.empty().append(c.key().copy().withColor(PERFECT & 0xFFFFFF)).append(" : ").append(c.label()), cx, cy + 30 + i * 12, DIM,
                    .9f);
        }
    }

    private void drawResult(GuiGraphics g, long now) {
        float cx = (AX0 + AX1) / 2f, cy = (AY0 + AY1) / 2f;
        plate(g, AX0 + 50, AY0 + 10, AX1 - 50, AY1 - 6);
        if (stopped != null) {
            centered(g, stopped, cx, cy - 6, BAD, 1.3f);
            centered(g, tr("game.close"), cx, AY1 - 14, DIM, .8f);
            return;
        }
        if (state == State.WAITING) {
            centered(g, tr("game.waiting"), cx, cy - 6, TEXT, 2);
            return;
        }
        MetierDefs.Outcome oc = MetierDefs.Outcome.values()[resultIndex()];
        int color = switch (oc) {
            case PERFECT -> PERFECT;
            case PARTIAL -> GOOD;
            case CRITICAL -> BAD;
        };
        centered(g, tr("outcome." + oc.name().toLowerCase(java.util.Locale.ROOT) + ".big"), cx, cy - 56, color, 2.2f);
        float y = cy - 24;
        if (reason != null) {
            centered(g, reason, cx, y, 0xFFFFC0B0, 1);
            y += 13;
        }
        centered(g, tr("game.score", Math.round(finalScore * 100)), cx, y, TEXT, .9f);
        y += 16;
        if (outcome != null) {
            List<ItemStack> items = outcome.items();
            for (ItemStack s : items) {
                centered(g, Component.literal("+ " + s.getCount() + " ").append(s.getHoverName()), cx, y, TEXT, 1);
                y += 12;
            }
            if (items.isEmpty()) {
                centered(g, nothingGiven(oc), cx, y, DIM, 1);
                y += 12;
            }
            if (outcome.durability() > 0) {
                centered(g, tr("game.wear", outcome.durability()), cx, y + 4, BAD, .9f);
            } else if (outcome.durability() < 0) {
                // The grindstone: durability given back
                centered(g, tr("game.repaired", -outcome.durability()), cx, y + 4, GOOD, .9f);
            }
        } else {
            centered(g, tr("game.trial"), cx, y + 4, 0xFFA8DCFF, 1);
        }
        centered(g, tr("game.close"), cx, AY1 - 14, DIM, .8f);
        if (now - stateAt > 7000) {
            onClose();
        }
    }

    // ---------------------------------------------------------------- input

    private double ux(double mouseX) {
        return (mouseX - left) / k;
    }

    private double uy(double mouseY) {
        return (mouseY - top) / k;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (state == State.RESULT && Util.getMillis() - stateAt > 700) {
            onClose();
            return true;
        }
        if (state == State.PLAY) {
            onMouseDown(ux(mouseX), uy(mouseY), button);
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (state == State.PLAY) {
            onMouseUp(ux(mouseX), uy(mouseY), button);
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (state == State.PLAY) {
            onMouseDrag(ux(mouseX), uy(mouseY), button);
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (state == State.PLAY) {
            onScroll(ux(mouseX), uy(mouseY), scrollY);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (state == State.PLAY || state == State.INTRO) {
                long now = Util.getMillis();
                if (now - escapeAt < 2500) {
                    if (state == State.INTRO) {
                        setState(State.PLAY);
                    }
                    finish(0, true, tr("game.abandoned"));
                } else {
                    escapeAt = now;
                }
                return true;
            }
            if (state == State.RESULT) {
                onClose();
            }
            return true;
        }
        if (state == State.PLAY) {
            onKeyDown(key);
        }
        return true;
    }

    @Override
    public boolean keyReleased(int key, int scan, int mods) {
        if (state == State.PLAY) {
            onKeyUp(key);
        }
        return true;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
