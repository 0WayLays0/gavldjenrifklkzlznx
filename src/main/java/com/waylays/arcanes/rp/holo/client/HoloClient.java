package com.waylays.arcanes.rp.holo.client;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.umbra.VoidBody;
import com.waylays.arcanes.rp.holo.Holo;
import com.waylays.arcanes.rp.holo.Holograms;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Quaternionf;

import javax.annotation.Nullable;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;

/** The holograms of the dimension this player is in: kept as the server tells them, drawn, clicked. */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class HoloClient {
    /** A hologram, and what drawing it needs made once. */
    private static final class Shown {
        private final Holo h;
        private long since = -1;
        private ItemStack stack = ItemStack.EMPTY;
        @Nullable
        private Entity body;
        private boolean made;
        /** How far the ground is under it, and when that was looked at. */
        private float ground;
        private long lookedAt = -1000;

        private Shown(Holo h) {
            this.h = h;
        }
    }

    private static final Map<String, Shown> ALL = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    /** The one being changed in the menu, seen as it will be; the one it stands for is not shown meanwhile. */
    @Nullable
    private static Shown preview;
    private static String previewed = "";
    private static boolean drawing, broken;

    private HoloClient() {}

    public static void receive(Holograms.Down m) {
        switch (m.op()) {
            case "all" -> {
                ALL.clear();
                read(m.tag()).forEach(h -> ALL.put(h.name, new Shown(h)));
            }
            case "one" -> {
                if (m.tag().isEmpty()) {
                    ALL.remove(m.name());
                } else {
                    ALL.put(m.name(), new Shown(Holo.read(m.tag())));
                }
            }
            case "open" -> HoloScreens.open(m.name(), read(m.tag()));
            case "say" -> {
                Minecraft mc = Minecraft.getInstance();
                Component said = mc.level == null ? null : Component.Serializer.fromJson(m.tag().getString("text"), mc.level.registryAccess());
                if (said != null) {
                    HoloScreens.status(said, m.tag().getBoolean("ok"));
                }
            }
            default -> {
            }
        }
    }

    private static List<Holo> read(CompoundTag tag) {
        List<Holo> out = new ArrayList<>();
        for (Tag t : tag.getList("all", Tag.TAG_COMPOUND)) {
            out.add(Holo.read((CompoundTag) t));
        }
        return out;
    }

    /** Shows {@code h} in the place of the one called {@code of}, till told otherwise ({@code null}). */
    static void preview(@Nullable Holo h, String of) {
        preview = h == null ? null : new Shown(Holo.read(h.write()));
        previewed = h == null ? "" : of;
    }

    @SubscribeEvent
    public static void leave(ClientPlayerNetworkEvent.LoggingOut event) {
        ALL.clear();
        preview(null, "");
    }

    /** How many there are here (for the smoke test). */
    public static int count() {
        return ALL.size();
    }

    // ---------------------------------------------------------------- drawn

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || broken || mc.level == null || mc.player == null || ALL.isEmpty() && preview == null) {
            return;
        }
        String dim = mc.level.dimension().location().toString();
        float pt = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        MultiBufferSource.BufferSource out = mc.renderBuffers().bufferSource();
        PoseStack ps = event.getPoseStack();
        Vec3 cam = event.getCamera().getPosition();
        List<Shown> shown = new ArrayList<>(ALL.values());
        shown.removeIf(s -> preview != null && s.h.name.equalsIgnoreCase(previewed) || !s.h.on);
        if (preview != null) {
            shown.add(preview);
        }
        // The furthest first: they are seen through each other
        shown.removeIf(s -> !s.h.dim.equals(dim) || s.h.at().distanceTo(cam) > s.h.range);
        shown.sort((a, b) -> Double.compare(b.h.at().distanceToSqr(cam), a.h.at().distanceToSqr(cam)));
        drawing = true;
        try {
            for (Shown s : shown) {
                ps.pushPose();
                ps.translate(s.h.x - cam.x, s.h.y - cam.y, s.h.z - cam.z);
                draw(s, ps, out, cam, event.getCamera().rotation(), event.getCamera().getYRot(), mc, pt);
                ps.popPose();
                out.endBatch();
            }
        } catch (RuntimeException e) {
            broken = true;
            ArcanesOublies.LOGGER.error("The holograms could not be drawn; they are left out till the game starts again", e);
        } finally {
            drawing = false;
        }
    }

    private static void draw(Shown s, PoseStack ps, MultiBufferSource out, Vec3 cam, Quaternionf camera, float cameraYaw, Minecraft mc, float pt) {
        Holo h = s.h;
        long now = mc.level.getGameTime();
        if (s.since < 0) {
            s.since = now;
        }
        float age = now - s.since + pt, clock = now % 72000 + pt, far = (float) (h.at().distanceTo(cam) / h.range);
        float alpha = h.alpha * Mth.clamp((1 - far) / .15f, 0, 1) * Mth.clamp((age + 1) / 8, 0, 1);
        if (h.projection) {
            // It flickers, and now and then goes thin
            alpha *= .93f + .07f * Mth.sin(clock * 1.7f) * Mth.sin(clock * .37f);
        }
        if (alpha < .03f) {
            return;
        }
        if (h.bob) {
            ps.translate(0, .08f * h.size * Mth.sin(clock * .07f), 0);
        }
        if (h.beam) {
            beam(s, ps, out, mc.level, alpha, now);
        }
        float size = h.size * (h.anim == Holo.ANIM_PULSE ? 1 + .06f * Mth.sin(clock * .16f) : 1);
        switch (h.turn) {
            case Holo.TURN_FIXED -> ps.mulPose(Axis.YP.rotationDegrees(-h.yaw));
            case Holo.TURN_SPIN -> ps.mulPose(Axis.YP.rotationDegrees(-h.yaw - clock * 2.4f));
            default -> ps.mulPose(h.kind == Holo.Kind.TEXT ? camera : Axis.YP.rotationDegrees(180 - cameraYaw));
        }
        if (h.kind == Holo.Kind.TEXT) {
            words(h, ps, out, cam, size, alpha, age, clock, mc);
            return;
        }
        make(s, mc.level);
        int argb = Math.round(alpha * 255) << 24 | h.color;
        ps.scale(size, size, size);
        float base = ps.last().pose().m31();
        if (h.kind == Holo.Kind.ITEM) {
            if (!s.stack.isEmpty()) {
                mc.getItemRenderer().renderStatic(s.stack, ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, ps, h.projection ? HoloLook.through(out, TextureAtlas.LOCATION_BLOCKS, argb, base) : out, mc.level, 0);
            }
        } else if (s.body != null) {
            s.body.tickCount = (int) (now % 100000);
            body(s.body, ps, out, h.projection, argb, base, mc, pt);
        }
    }

    @SuppressWarnings("unchecked")
    private static void body(Entity e, PoseStack ps, MultiBufferSource out, boolean projection, int argb, float base, Minecraft mc, float pt) {
        EntityRenderer<Entity> renderer = (EntityRenderer<Entity>) mc.getEntityRenderDispatcher().getRenderer(e);
        renderer.render(e, 0, pt, ps, projection ? HoloLook.through(out, renderer.getTextureLocation(e), argb, base) : out, LightTexture.FULL_BRIGHT);
    }

    /** Makes the thing, the creature or the player it shows, the first time. */
    private static void make(Shown s, ClientLevel level) {
        if (s.made) {
            return;
        }
        s.made = true;
        Holo h = s.h;
        ResourceLocation id = ResourceLocation.tryParse(h.what.trim().toLowerCase(java.util.Locale.ROOT));
        switch (h.kind) {
            case ITEM -> {
                s.stack = h.item.isEmpty() ? ItemStack.EMPTY : ItemStack.parseOptional(level.registryAccess(), h.item);
                if (s.stack.isEmpty() && id != null) {
                    s.stack = new ItemStack(BuiltInRegistries.ITEM.get(id));
                }
            }
            case CREATURE -> s.body = id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(id).map(t -> (Entity) t.create(level)).orElse(null);
            case PLAYER -> {
                if (!h.what.isBlank()) {
                    Likeness it = new Likeness(level, new GameProfile(net.minecraft.core.UUIDUtil.createOfflinePlayerUUID(h.what.trim()), h.what.trim()));
                    s.body = it;
                    SkullBlockEntity.fetchGameProfile(h.what.trim()).thenAcceptAsync(p -> p.ifPresent(it::wear), Minecraft.getInstance());
                }
            }
            default -> {
            }
        }
        if (s.body instanceof LivingEntity e) {
            e.setYRot(0);
            e.yBodyRot = e.yBodyRotO = e.yHeadRot = e.yHeadRotO = 0;
        }
    }

    /** A player who is not here, in their own skin. */
    private static final class Likeness extends RemotePlayer {
        @Nullable
        private CompletableFuture<PlayerSkin> skin;

        private Likeness(ClientLevel level, GameProfile profile) {
            super(level, profile);
        }

        private void wear(GameProfile profile) {
            skin = Minecraft.getInstance().getSkinManager().getOrLoad(profile);
        }

        @Override
        public PlayerSkin getSkin() {
            PlayerSkin s = skin == null || skin.isCompletedExceptionally() ? null : skin.getNow(null);
            return s != null ? s : super.getSkin();
        }

        /** Every part of their clothes. */
        @Override
        public boolean isModelPartShown(net.minecraft.world.entity.player.PlayerModelPart part) {
            return part != net.minecraft.world.entity.player.PlayerModelPart.CAPE;
        }
    }

    /** No name over a creature or a player shown so. */
    @SubscribeEvent
    public static void names(RenderNameTagEvent event) {
        if (drawing) {
            event.setCanRender(TriState.FALSE);
        }
    }

    // ---------------------------------------------------------------- words

    /** What a line's words in braces stand for, for this player, now. */
    private static String filled(String s) {
        if (s.indexOf('{') < 0) {
            return s;
        }
        Minecraft mc = Minecraft.getInstance();
        long day = mc.level.getDayTime(), minutes = Math.floorMod(day + 6000, 24000L) * 60 / 1000;
        return s.replace("{joueur}", mc.player.getGameProfile().getName()).replace("{joueurs}", String.valueOf(mc.player.connection.getOnlinePlayers().size()))
                .replace("{heure}", String.format("%02d:%02d", minutes / 60, minutes % 60)).replace("{jour}", String.valueOf(day / 24000 + 1))
                .replace("{reel}", LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
    }

    private static void words(Holo h, PoseStack ps, MultiBufferSource out, Vec3 cam, float size, float alpha, float age, float clock, Minecraft mc) {
        if (h.turn != Holo.TURN_VIEWER) {
            // Read from behind too: the side turned to the eye
            var normal = ps.last().pose().transformDirection(new org.joml.Vector3f(0, 0, 1));
            if (normal.dot(cam.subtract(h.at()).toVector3f()) < 0) {
                ps.mulPose(Axis.YP.rotationDegrees(180));
            }
        }
        List<List<String>> pages = h.pages();
        float turn = age / (h.page * 20f);
        List<String> page = pages.get((int) turn % pages.size());
        Font font = mc.font;
        List<Component> lines = page.stream().map(l -> Holo.styled(l, HoloClient::filled)).toList();
        int total = lines.stream().mapToInt(font::width).sum(), done = 0;
        // Typed out in the first part of its page, then left to be read
        float typed = h.anim == Holo.ANIM_TYPED ? Mth.clamp((pages.size() > 1 ? turn % 1 : age / (h.page * 20f + 60) % 1) * 1.6f, 0, 1) * total : total;
        float scale = .025f * size;
        ps.scale(scale, -scale, scale);
        int back = h.back ? Math.round(alpha * 90) << 24 | (h.projection ? shade(h.color, .16f) : 0) : 0;
        if (back != 0) {
            // One dark pane under all of them, a little behind
            float half = lines.stream().mapToInt(font::width).max().orElse(0) / 2f + 4, tall = lines.size() * 5 + 3;
            VertexConsumer c = out.getBuffer(h.through ? RenderType.textBackgroundSeeThrough() : RenderType.textBackground());
            float[][] p = {{-half, -tall}, {-half, tall}, {half, tall}, {half, -tall}};
            for (float[] q : p) {
                c.addVertex(ps.last().pose(), q[0], q[1], -.4f).setColor(back).setLight(LightTexture.FULL_BRIGHT);
            }
        }
        for (int i = 0; i < lines.size(); i++) {
            Component line = lines.get(i);
            int width = font.width(line);
            FormattedCharSequence text = typed >= done + width ? line.getVisualOrderText() : Language.getInstance().getVisualOrder(font.substrByWidth(line, (int) Math.max(0, typed - done)));
            done += width;
            int rgb = h.anim == Holo.ANIM_RAINBOW ? Mth.hsvToRgb((clock * .008f + i * .07f) % 1, .62f, 1) & 0xFFFFFF : h.color;
            float x = -width / 2f, y = (i - lines.size() / 2f) * 10, dim = h.projection ? .82f + .18f * Mth.sin(i * 1.9f - clock * .35f) : 1;
            int argb = Math.round(alpha * dim * 255) << 24 | rgb;
            if (h.through) {
                font.drawInBatch(text, x, y, Math.round(alpha * 70) << 24 | rgb, false, ps.last().pose(), out, Font.DisplayMode.SEE_THROUGH, 0, LightTexture.FULL_BRIGHT);
            }
            font.drawInBatch(text, x, y, argb, false, ps.last().pose(), out, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        }
    }

    private static int shade(int rgb, float k) {
        return (int) ((rgb >> 16 & 255) * k) << 16 | (int) ((rgb >> 8 & 255) * k) << 8 | (int) ((rgb & 255) * k);
    }

    // ---------------------------------------------------------------- what throws it

    /** The light it comes from: a small ring on the ground under it, and a beam that opens up to it. */
    private static void beam(Shown s, PoseStack ps, MultiBufferSource out, ClientLevel level, float alpha, long now) {
        Holo h = s.h;
        if (now - s.lookedAt > 40) {
            s.lookedAt = now;
            var hit = level.clip(new ClipContext(h.at().add(0, .05, 0), h.at().add(0, -8, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
            s.ground = hit.getType() == HitResult.Type.MISS ? 2 : (float) (h.y - hit.getLocation().y);
        }
        float down = Math.max(.05f, s.ground - .02f), top = switch (h.kind) {
            case TEXT -> -h.pages().stream().mapToInt(List::size).max().orElse(1) * .125f * h.size;
            case ITEM -> -.3f * h.size;
            default -> .4f * h.size;
        };
        VertexConsumer c = out.getBuffer(HoloLook.of(VoidBody.WHITE));
        var m = ps.last().pose();
        float x = m.m30(), y = m.m31(), z = m.m32(), r0 = .13f, r1 = .5f * h.size;
        int argb = Math.round(alpha * 255) << 24 | h.color, segs = 20;
        for (int i = 0; i < segs; i++) {
            float a = i * Mth.TWO_PI / segs, b = (i + 1) * Mth.TWO_PI / segs, ca = Mth.cos(a), sa = Mth.sin(a), cb = Mth.cos(b), sb = Mth.sin(b);
            if (top > -down) {
                HoloLook.corner(c, x + ca * r0, y - down, z + sa * r0, 0, 0, argb, 2, 0);
                HoloLook.corner(c, x + cb * r0, y - down, z + sb * r0, 1, 0, argb, 2, 0);
                HoloLook.corner(c, x + cb * r1, y + top, z + sb * r1, 1, 1, argb, 2, down + top);
                HoloLook.corner(c, x + ca * r1, y + top, z + sa * r1, 0, 1, argb, 2, down + top);
            }
            for (int ring = 0; ring < 2; ring++) {
                float in = ring == 0 ? .10f : .24f, wide = ring == 0 ? .16f : .27f;
                HoloLook.corner(c, x + ca * in, y - down, z + sa * in, 0, 0, argb, 3, 0);
                HoloLook.corner(c, x + cb * in, y - down, z + sb * in, 1, 0, argb, 3, 0);
                HoloLook.corner(c, x + cb * wide, y - down, z + sb * wide, 1, 1, argb, 3, 0);
                HoloLook.corner(c, x + ca * wide, y - down, z + sa * wide, 0, 1, argb, 3, 0);
            }
        }
    }

    // ---------------------------------------------------------------- clicked

    /** A right click on one that does something. */
    @SubscribeEvent
    public static void click(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.isUseItem() || mc.player == null || mc.level == null || mc.player.isSpectator()) {
            return;
        }
        Vec3 eye = mc.player.getEyePosition(), look = mc.player.getLookAngle();
        String dim = mc.level.dimension().location().toString();
        double wall = mc.hitResult == null || mc.hitResult.getType() == HitResult.Type.MISS ? 99 : mc.hitResult.getLocation().distanceTo(eye) + .3;
        for (Shown s : ALL.values()) {
            Holo h = s.h;
            if (!h.on || h.command.isBlank() || !h.dim.equals(dim)) {
                continue;
            }
            Vec3 to = h.at().add(0, h.kind == Holo.Kind.CREATURE || h.kind == Holo.Kind.PLAYER ? .9 * h.size : 0, 0).subtract(eye);
            double far = to.dot(look);
            if (far > 0 && far < Math.min(6, wall) && to.subtract(look.scale(far)).length() < .65 * h.size + .15) {
                PacketDistributor.sendToServer(new Holograms.Up("click", h.name, new CompoundTag()));
                event.setCanceled(true);
                event.setSwingHand(true);
                return;
            }
        }
    }
}
