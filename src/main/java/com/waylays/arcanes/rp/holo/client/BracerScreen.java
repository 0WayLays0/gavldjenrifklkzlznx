package com.waylays.arcanes.rp.holo.client;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.rp.bracer.Bracer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * What the bracer throws over the forearm, for the one who wears it: three small panes of light hung in the air, no screen at all. This only frees the mouse; everything is
 * drawn in the place of the hands ({@link #draw}), and the mouse points along the eye's own ray at what hangs there.
 */
final class BracerScreen extends Screen {
    private static final int LEFT = 0, MIDDLE = 1, RIGHT = 2;
    /** The panes, in their own points: how wide, how tall; how many metres a point is. */
    private static final int[] WIDE = {64, 138, 64};
    private static final int TALL = 104;
    private static final float POINT = .00245f;
    private static final int MAIN = BracerLayer.LIGHT, SOFT = 0x4C8FB8, WARM = 0xC79CFF, BAD = 0xFF8494, GOOD = 0x8CFFB0;
    private static final String[] TABS = {"tools", "players", "me", "world"};

    /** Somewhere a click does something, on a pane. */
    private record Spot(int pane, float x, float y, float w, float h, Runnable does) {}

    private final List<Spot> spots = new ArrayList<>();
    private final Matrix4f[] places = new Matrix4f[3];
    private final long opened;
    private final CameraType before;
    private int tab, scroll, gone;
    /** The player looked at, if any; the last thing done, and when. */
    private String who = "";
    private Component said = Component.empty();
    private long saidAt = -1000;
    private double mouseX, mouseY;

    // While it draws
    private PoseStack ps;
    private MultiBufferSource out;
    private int pane;
    private float light = 1, overX, overY;

    BracerScreen() {
        super(Component.translatable("rp.arcanes_oublies.bracer.title"));
        opened = Minecraft.getInstance().level.getGameTime();
        // It is read with one's own eyes, wherever the camera was
        before = Minecraft.getInstance().options.getCameraType();
        Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON);
    }

    private static Component t(String key, Object... args) {
        return Component.translatable("rp.arcanes_oublies.bracer." + key, args);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Nothing on the screen itself. */
    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        mouseX = mx;
        mouseY = my;
    }

    @Override
    public void removed() {
        minecraft.options.setCameraType(before);
        PacketDistributor.sendToServer(new Bracer.Turn(false));
    }

    @Override
    public void tick() {
        // What is worn may be told to this client a little late
        gone = minecraft.player != null && Bracer.worn(minecraft.player).isEmpty() ? gone + 1 : 0;
        if (minecraft.player == null || !minecraft.player.isAlive() || gone > 10) {
            onClose();
        }
    }

    // ---------------------------------------------------------------- the forearm and its light

    void draw(PoseStack ps, MultiBufferSource out, int packedLight, float pt) {
        LocalPlayer me = Minecraft.getInstance().player;
        ItemStack bracer = me == null ? ItemStack.EMPTY : Bracer.worn(me);
        if (bracer.isEmpty()) {
            return;
        }
        float age = me.level().getGameTime() - opened + pt, up = Mth.clamp((age + 3) / 6, 0, 1), open = BracerClient.unfolded(age);
        up = up * up * (3 - 2 * up);
        this.ps = ps;
        this.out = out;
        // The arm comes up from the left, its back to the eye
        Vector3f along = new Vector3f(.93f, .22f, -.28f).normalize(), face = new Vector3f(-.10f, .80f, .60f);
        face.sub(new Vector3f(along).mul(along.dot(face))).normalize();
        Vector3f at = new Vector3f(-.05f, -.315f - .5f * (1 - up), -.66f);
        ps.pushPose();
        ps.translate(at.x, at.y, at.z);
        ps.mulPose(new Quaternionf().setFromNormalized(new Matrix3f(face, along, new Vector3f(face).cross(along))));
        ps.scale(.56f, .56f, .56f);
        // Here places are from the eye already: it looks straight ahead
        BracerLayer.casing(ps, out, me, bracer, packedLight, BracerClient.unfolded(age), pt, new Quaternionf());
        arm(ps, out, me, packedLight);
        ps.popPose();
        light = open * (.95f + .05f * Mth.sin(age * 1.9f) * Mth.sin(age * .41f));
        if (open < .03f) {
            return;
        }
        // The middle pane over the lens, a wing on either side, folded in on it at first
        float turn = Mth.lerp(open, 2.7f, .46f), half = WIDE[MIDDLE] * POINT / 2, wing = WIDE[LEFT] * POINT / 2, y = -.045f - .10f * (1 - open), z = -.72f;
        places[MIDDLE] = new Matrix4f().translate(0, y, z).rotateX(-.10f).scale(POINT, -POINT * open, POINT);
        places[LEFT] = new Matrix4f().translate(0, y, z).rotateX(-.10f).translate(-half - .006f, 0, 0).rotateY(turn).translate(-wing, 0, 0).scale(POINT, -POINT * open, POINT);
        places[RIGHT] = new Matrix4f().translate(0, y, z).rotateX(-.10f).translate(half + .006f, 0, 0).rotateY(-turn).translate(wing, 0, 0).scale(POINT, -POINT * open, POINT);
        beam(new Vector3f(at).add(new Vector3f(face).mul(.125f)), new Vector3f(-half, y - TALL * POINT / 2 * open, z), new Vector3f(half, y - TALL * POINT / 2 * open, z));
        spots.clear();
        for (int i : new int[]{LEFT, RIGHT, MIDDLE}) {
            pane = i;
            Vector3f over = pointed(i, mouseX / width, mouseY / height);
            overX = over.x;
            overY = over.y;
            ps.pushPose();
            ps.mulPose(places[i]);
            ps.translate(-WIDE[i] / 2f, -TALL / 2f, 0);
            plate(age);
            switch (i) {
                case LEFT -> tabs();
                case RIGHT -> state(me);
                default -> page(me);
            }
            ps.popPose();
        }
        this.ps = null;
        this.out = null;
    }

    private static void arm(PoseStack ps, MultiBufferSource out, AbstractClientPlayer me, int light) {
        if (!(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(me) instanceof PlayerRenderer renderer)) {
            return;
        }
        PlayerModel<AbstractClientPlayer> model = renderer.getModel();
        ps.pushPose();
        // The casing is on the arm's front: see BracerLayer.hung
        ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-90));
        ps.translate(-1 / 16f, -6.6f / 16, 0);
        VertexConsumer skin = out.getBuffer(RenderType.entityTranslucent(me.getSkin().texture()));
        for (ModelPart part : new ModelPart[]{model.leftArm, model.leftSleeve}) {
            PartPose was = part.storePose();
            boolean seen = part.visible;
            part.loadPose(PartPose.ZERO);
            part.visible = true;
            part.render(ps, skin, light, OverlayTexture.NO_OVERLAY);
            part.loadPose(was);
            part.visible = seen;
        }
        ps.popPose();
    }

    /** Where the mouse is on a pane, in its points from its upper left corner. */
    private Vector3f pointed(int pane, double mx, double my) {
        Window window = Minecraft.getInstance().getWindow();
        float tall = (float) Math.tan(35 * Mth.DEG_TO_RAD), wide = tall * window.getWidth() / window.getHeight();
        Matrix4f back = new Matrix4f(places[pane]).invert();
        Vector3f eye = back.transformPosition(new Vector3f()), way = back.transformDirection(new Vector3f((float) (mx * 2 - 1) * wide, (float) (1 - my * 2) * tall, -1));
        float t = Math.abs(way.z) < 1.0E-6f ? 0 : -eye.z / way.z;
        return way.mul(t).add(eye).add(WIDE[pane] / 2f, TALL / 2f, 0);
    }

    // ---------------------------------------------------------------- light

    private int lit(int rgb, float k) {
        return Mth.clamp(Math.round(k * light * 255), 0, 255) << 24 | rgb;
    }

    private void rect(float x, float y, float w, float h, float z, int argb) {
        VertexConsumer c = out.getBuffer(RenderType.gui());
        Matrix4f m = ps.last().pose();
        float[][] p = {{x, y}, {x, y + h}, {x + w, y + h}, {x + w, y}};
        // Both ways round: it is seen from either side
        for (int i : new int[]{0, 1, 2, 3, 3, 2, 1, 0}) {
            c.addVertex(m, p[i][0], p[i][1], z).setColor(argb);
        }
    }

    private void frame(float x, float y, float w, float h, float z, float thick, int argb) {
        rect(x, y, w, thick, z, argb);
        rect(x, y + h - thick, w, thick, z, argb);
        rect(x, y, thick, h, z, argb);
        rect(x + w - thick, y, thick, h, z, argb);
    }

    private void words(Component text, float x, float y, int rgb, float k) {
        if (k * light < .04f) {
            return;
        }
        ps.pushPose();
        ps.translate(0, 0, .8f);
        font.drawInBatch(text, x, y, lit(rgb, k), false, ps.last().pose(), out, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        ps.popPose();
    }

    private Component fit(Component text, int most) {
        return font.width(text) <= most ? text : Component.literal(font.plainSubstrByWidth(text.getString(), most - font.width("…")) + "…");
    }

    /** The pane itself: thin blue light, cut corners, a line that goes down it. */
    private void plate(float age) {
        int w = WIDE[pane];
        rect(0, 0, w, TALL, -.6f, lit(0x0A2436, .52f));
        rect(0, (age * 1.6f + pane * 31) % TALL, w, 1.2f, -.3f, lit(MAIN, .16f));
        for (int y = 2; y < TALL; y += 4) {
            rect(0, y, w, .6f, -.5f, lit(MAIN, .045f));
        }
        frame(0, 0, w, TALL, 0, .7f, lit(MAIN, .75f));
        for (int i = 0; i < 4; i++) {
            float x = i % 2 == 0 ? 0 : w - 9, y = i < 2 ? 0 : TALL - 1.8f;
            rect(x, y, 9, 1.8f, .1f, lit(MAIN, 1));
        }
    }

    private void beam(Vector3f from, Vector3f left, Vector3f right) {
        VertexConsumer c = out.getBuffer(RenderType.gui());
        Matrix4f m = ps.last().pose();
        int near = lit(MAIN, .42f), far = lit(MAIN, .03f);
        for (int side = 0; side < 2; side++) {
            Vector3f a = side == 0 ? left : right, b = side == 0 ? right : left;
            c.addVertex(m, from.x, from.y, from.z).setColor(near);
            c.addVertex(m, from.x, from.y, from.z).setColor(near);
            c.addVertex(m, a.x, a.y, a.z).setColor(far);
            c.addVertex(m, b.x, b.y, b.z).setColor(far);
        }
    }

    private boolean button(Component label, float x, float y, float w, float h, int rgb, Runnable does) {
        boolean over = overX >= x && overX < x + w && overY >= y && overY < y + h;
        rect(x, y, w, h, .15f, lit(rgb, over ? .38f : .13f));
        frame(x, y, w, h, .25f, .6f, lit(rgb, over ? 1 : .55f));
        Component cut = fit(label, (int) w - 4);
        words(cut, x + (w - font.width(cut)) / 2, y + (h - 8) / 2 + .5f, over ? 0xFFFFFF : rgb, 1);
        spots.add(new Spot(pane, x, y, w, h, does));
        return over;
    }

    // ---------------------------------------------------------------- what is on them

    private void tabs() {
        words(t("title"), 5, 5, WARM, 1);
        for (int i = 0; i < TABS.length; i++) {
            int k = i;
            button(t("tab." + TABS[i]), 5, 18 + i * 16, 54, 13, tab == i ? 0xFFFFFF : MAIN, () -> {
                tab = k;
                scroll = 0;
                who = "";
            });
        }
        button(t("close"), 5, TALL - 18, 54, 13, BAD, this::onClose);
    }

    private void state(LocalPlayer me) {
        long day = me.level().getDayTime(), minutes = Math.floorMod(day + 6000, 24000L) * 60 / 1000;
        PlayerInfo info = me.connection.getPlayerInfo(me.getUUID());
        words(Component.literal(String.format("%02d:%02d", minutes / 60, minutes % 60)), 5, 5, 0xFFFFFF, 1);
        words(t("day", day / 24000 + 1), 5, 17, SOFT, 1);
        words(t("online", me.connection.getOnlinePlayers().size()), 5, 30, MAIN, 1);
        words(t("ping", info == null ? 0 : info.getLatency()), 5, 42, MAIN, 1);
        words(Component.literal("X " + me.getBlockX()), 5, 57, WARM, 1);
        words(Component.literal("Y " + me.getBlockY()), 5, 67, WARM, 1);
        words(Component.literal("Z " + me.getBlockZ()), 5, 77, WARM, 1);
        words(fit(Component.literal(me.level().dimension().location().getPath()), 54), 5, 90, SOFT, 1);
    }

    private void page(LocalPlayer me) {
        String own = me.getGameProfile().getName();
        words(!who.isEmpty() ? Component.literal(who) : t("tab." + TABS[tab]), 6, 5, 0xFFFFFF, 1);
        if (me.level().getGameTime() - saidAt < 50) {
            Component cut = fit(said, 126);
            words(cut, WIDE[MIDDLE] - 6 - font.width(cut), 5, GOOD, 1);
        }
        rect(6, 15, WIDE[MIDDLE] - 12, .7f, .1f, lit(MAIN, .6f));
        if (!who.isEmpty()) {
            grid(new String[]{"p.go", "p.bring", "p.see", "p.heal", "p.freeze", "p.free", "p.write", "p.back"}, i -> {
                switch (i) {
                    case 0 -> run("tp " + who);
                    case 1 -> run("tp " + who + " " + own);
                    case 2 -> leaveFor("arcanes invsee " + who);
                    case 3 -> {
                        run("effect give " + who + " minecraft:instant_health 1 20 true");
                        run("effect give " + who + " minecraft:saturation 1 20 true");
                    }
                    case 4 -> run("effect give " + who + " arcanes_oublies:stunned infinite 0 true");
                    case 5 -> run("effect clear " + who + " arcanes_oublies:stunned");
                    case 6 -> write("/msg " + who + " ");
                    default -> who = "";
                }
            });
            return;
        }
        switch (tab) {
            case 0 -> grid(new String[]{"t.holo", "t.creature", "t.trigger", "t.arm", "t.effects", "t.speak", "t.screen", "t.warp"}, i -> {
                switch (i) {
                    case 0 -> leaveFor("arcanes hologramme");
                    case 1 -> leaveFor("arcanes creature");
                    case 2 -> leaveFor("arcanes declencheur");
                    case 3 -> leaveFor("arcanes arme");
                    case 4 -> leaveFor("arcanes seteffetconsequence");
                    case 5 -> write("/arcanes narration ");
                    case 6 -> write("/arcanes ecran ");
                    default -> write("/arcanes warp ");
                }
            });
            case 1 -> players(me);
            case 2 -> grid(new String[]{"m.creative", "m.survival", "m.spectator", "m.heal", "m.night", "m.clear", "m.fast", "m.normal"}, i -> run(switch (i) {
                case 0 -> "gamemode creative";
                case 1 -> "gamemode survival";
                case 2 -> "gamemode spectator";
                case 3 -> "effect give @s minecraft:instant_health 1 20 true";
                case 4 -> "effect give @s minecraft:night_vision infinite 0 true";
                case 5 -> "effect clear @s";
                case 6 -> "arcanes vitessefly 3";
                default -> "arcanes vitessefly normale";
            }));
            default -> grid(new String[]{"w.day", "w.night", "w.clear", "w.rain", "w.storm", "w.items", "w.dusk", "w.dawn"}, i -> run(switch (i) {
                case 0 -> "time set day";
                case 1 -> "time set night";
                case 2 -> "weather clear";
                case 3 -> "weather rain";
                case 4 -> "weather thunder";
                case 5 -> "kill @e[type=minecraft:item]";
                case 6 -> "time set 12500";
                default -> "time set 23200";
            }));
        }
    }

    /** Eight buttons, two by two. */
    private void grid(String[] keys, java.util.function.IntConsumer does) {
        for (int i = 0; i < keys.length; i++) {
            int k = i;
            button(t(keys[i]), 6 + i % 2 * 64, 20 + i / 2 * 20, 62, 16, keys[i].equals("w.items") || keys[i].equals("p.freeze") ? BAD : keys[i].equals("p.back") ? SOFT : MAIN, () -> does.accept(k));
        }
    }

    private void players(LocalPlayer me) {
        List<String> names = me.connection.getOnlinePlayers().stream().map(p -> p.getProfile().getName()).sorted(String.CASE_INSENSITIVE_ORDER).toList();
        int shown = 5;
        scroll = Mth.clamp(scroll, 0, Math.max(0, names.size() - shown));
        for (int i = 0; i < shown && i + scroll < names.size(); i++) {
            String name = names.get(i + scroll);
            button(Component.literal(name), 6, 20 + i * 16, 122, 13, MAIN, () -> who = name);
        }
        if (names.size() > shown) {
            float all = 5 * 16 - 3, knob = all * shown / names.size();
            rect(130.5f, 20, 1.5f, all, .1f, lit(MAIN, .2f));
            rect(130.5f, 20 + (all - knob) * scroll / (names.size() - shown), 1.5f, knob, .2f, lit(MAIN, 1));
        }
    }

    // ---------------------------------------------------------------- done

    private void run(String command) {
        if (minecraft.player != null) {
            minecraft.player.connection.sendCommand(command);
            said = t("done");
            saidAt = minecraft.player.level().getGameTime();
        }
    }

    /** For what opens a menu of its own. */
    private void leaveFor(String command) {
        onClose();
        Minecraft.getInstance().player.connection.sendCommand(command);
    }

    private void write(String start) {
        onClose();
        Minecraft.getInstance().setScreen(new ChatScreen(start));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (places[MIDDLE] == null) {
            return false;
        }
        for (Spot s : List.copyOf(spots)) {
            Vector3f p = pointed(s.pane, mx / width, my / height);
            if (p.x >= s.x && p.x < s.x + s.w && p.y >= s.y && p.y < s.y + s.h) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_HIT, 1.7f, .7f));
                s.does.run();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scroll = Math.max(0, scroll - (int) Math.signum(dy));
        return true;
    }
}
