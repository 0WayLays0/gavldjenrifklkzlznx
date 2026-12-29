package com.waylays.arcanes.rp.holo;

import com.waylays.arcanes.rp.OpCommands;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.rp.Legacy;
import com.waylays.arcanes.rp.RpConfig;
import io.netty.buffer.ByteBuf;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * The world's holograms (/arcanes hologramme): words, things, creatures and players that hang in the air. They are no entities: the world keeps them, each player is told of
 * those of the dimension they are in, and their own game draws them ({@link com.waylays.arcanes.rp.holo.client.HoloClient}).
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class Holograms extends SavedData {
    public static final String P = "rp.arcanes_oublies.holo.";
    public static final int MOST = 512;
    /** By name, whatever its capitals. */
    private final Map<String, Holo> all = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    /** When each last clicked one. */
    private static final Map<UUID, Integer> CLICKED = new HashMap<>();

    public static Holograms get(MinecraftServer server) {
        return Legacy.data(server, "hologrammes", Holograms::new, Holograms::load);
    }

    static Holograms load(CompoundTag tag, HolderLookup.Provider registries) {
        Holograms d = new Holograms();
        for (Tag t : tag.getList("all", Tag.TAG_COMPOUND)) {
            Holo h = Holo.read((CompoundTag) t);
            if (Holo.named(h.name)) {
                d.all.put(h.name, h);
            }
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("all", list(all.values()));
        return tag;
    }

    private static ListTag list(Iterable<Holo> holos) {
        ListTag l = new ListTag();
        holos.forEach(h -> l.add(h.write()));
        return l;
    }

    private static CompoundTag wrapped(ListTag l) {
        CompoundTag t = new CompoundTag();
        t.put("all", l);
        return t;
    }

    @Nullable
    public Holo named(String name) {
        return all.get(name);
    }

    public int count() {
        return all.size();
    }

    // ---------------------------------------------------------------- changes, told to those concerned

    /** Keeps {@code h}, in the place of {@code original} if that names one, and shows it. */
    public void put(MinecraftServer server, String original, Holo h) {
        Holo was = all.remove(original);
        all.put(h.name, h);
        setDirty();
        if (was != null && (!was.name.equals(h.name) || !was.dim.equals(h.dim))) {
            tell(server, was, true);
        }
        tell(server, h, false);
    }

    public boolean remove(MinecraftServer server, String name) {
        Holo was = all.remove(name);
        if (was == null) {
            return false;
        }
        setDirty();
        tell(server, was, true);
        return true;
    }

    private static void tell(MinecraftServer server, Holo h, boolean gone) {
        ServerLevel level = level(server, h.dim);
        if (level != null) {
            PacketDistributor.sendToPlayersInDimension(level, new Down("one", h.name, gone ? new CompoundTag() : h.write()));
        }
    }

    @Nullable
    private static ServerLevel level(MinecraftServer server, String dim) {
        ResourceLocation id = ResourceLocation.tryParse(dim);
        return id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
    }

    /** Tells {@code p} all those of the dimension they are in now. */
    private static void show(ServerPlayer p) {
        String dim = p.level().dimension().location().toString();
        PacketDistributor.sendToPlayer(p, new Down("all", "", wrapped(list(get(p.server).all.values().stream().filter(h -> h.dim.equals(dim)).toList()))));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            show(p);
        }
    }

    @SubscribeEvent
    public static void onTravel(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            show(p);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            show(p);
        }
    }

    // ---------------------------------------------------------------- packets

    /** To the client: "all" of its dimension, "one" changed (nothing in it: gone), "open" the menu (on {@code name}, if not empty), "say" how it went. */
    public record Down(String op, String name, CompoundTag tag) implements CustomPacketPayload {
        public static final Type<Down> TYPE = new Type<>(ArcanesOublies.id("holo_down"));
        public static final StreamCodec<ByteBuf, Down> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(16), Down::op, ByteBufCodecs.stringUtf8(256), Down::name,
                ByteBufCodecs.COMPOUND_TAG, Down::tag, Down::new);

        @Override
        public Type<Down> type() {
            return TYPE;
        }
    }

    /** To the server: "save" one (in the place of {@code name}), "remove", "go" to it, "toggle" it, "menu" again, or "click" on it. */
    public record Up(String op, String name, CompoundTag tag) implements CustomPacketPayload {
        public static final Type<Up> TYPE = new Type<>(ArcanesOublies.id("holo_up"));
        public static final StreamCodec<ByteBuf, Up> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(16), Up::op, ByteBufCodecs.stringUtf8(256), Up::name,
                ByteBufCodecs.COMPOUND_TAG, Up::tag, Up::new);

        @Override
        public Type<Up> type() {
            return TYPE;
        }
    }

    @EventBusSubscriber(modid = ArcanesOublies.MODID, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {}

        @SubscribeEvent
        public static void packets(RegisterPayloadHandlersEvent event) {
            var r = event.registrar("1");
            r.playToClient(Down.TYPE, Down.CODEC, (m, c) -> c.enqueueWork(() -> com.waylays.arcanes.rp.holo.client.HoloClient.receive(m)));
            r.playToServer(Up.TYPE, Up.CODEC, (m, c) -> c.enqueueWork(() -> {
                if (c.player() instanceof ServerPlayer p) {
                    receive(p, m);
                }
            }));
        }
    }

    private static boolean may(ServerPlayer p) {
        return p.hasPermissions(RpConfig.get(RpConfig.HORROR_PERMISSION, 2));
    }

    private static void say(ServerPlayer p, boolean ok, String key, Object... args) {
        CompoundTag t = new CompoundTag();
        t.putBoolean("ok", ok);
        t.putString("text", Component.Serializer.toJson(Component.translatable(P + key, args), p.registryAccess()));
        PacketDistributor.sendToPlayer(p, new Down("say", "", t));
    }

    private static void menu(ServerPlayer p, String on) {
        PacketDistributor.sendToPlayer(p, new Down("open", on, wrapped(list(get(p.server).all.values()))));
    }

    /** Whatever a client asks is looked at here: who asks, then each setting. */
    private static void receive(ServerPlayer p, Up m) {
        Holograms d = get(p.server);
        if (m.op.equals("click")) {
            d.click(p, m.name);
            return;
        }
        if (!may(p)) {
            return;
        }
        switch (m.op) {
            case "save" -> {
                Holo h = Holo.read(m.tag), there = d.all.get(h.name);
                if (!Holo.named(h.name)) {
                    say(p, false, "bad_name");
                } else if (there != null && !there.name.equalsIgnoreCase(m.name)) {
                    say(p, false, "taken", h.name);
                } else if (there == null && !d.all.containsKey(m.name) && d.all.size() >= MOST) {
                    say(p, false, "too_many", MOST);
                } else if (level(p.server, h.dim) == null) {
                    say(p, false, "no_world");
                } else {
                    d.put(p.server, m.name, h);
                    say(p, true, "saved", h.name);
                }
            }
            case "remove" -> {
                say(p, d.remove(p.server, m.name), "removed", m.name);
                menu(p, "");
            }
            case "toggle" -> {
                Holo h = d.all.get(m.name);
                if (h != null) {
                    h.on = !h.on;
                    d.put(p.server, h.name, h);
                    menu(p, "");
                }
            }
            case "go" -> d.go(p, m.name);
            case "menu" -> menu(p, m.name);
            default -> {
            }
        }
    }

    private boolean go(ServerPlayer p, String name) {
        Holo h = all.get(name);
        ServerLevel level = h == null ? null : level(p.server, h.dim);
        if (level == null) {
            return false;
        }
        p.teleportTo(level, h.x, h.y, h.z, p.getYRot(), p.getXRot());
        return true;
    }

    /** Runs what a hologram does when it is clicked, with the rights of a command block (only game masters can set it). */
    private void click(ServerPlayer p, String name) {
        Holo h = all.get(name);
        int now = p.server.getTickCount();
        if (h == null || !h.on || h.command.isBlank() || p.isSpectator() || !h.dim.equals(p.level().dimension().location().toString())
                || p.getEyePosition().distanceTo(h.at()) > 7 + 1.5 * h.size || now - CLICKED.getOrDefault(p.getUUID(), -100) < 8) {
            return;
        }
        CLICKED.put(p.getUUID(), now);
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(2).withSuppressedOutput(), 
                OpCommands.current(p.server, h.command).replace("{joueur}", p.getGameProfile().getName()));
    }

    // ---------------------------------------------------------------- /arcanes hologramme

    /** A new one, before {@code p}, turned to them. */
    private static Holo fresh(ServerPlayer p, String name) {
        Holo h = new Holo();
        Vec3 at = p.getEyePosition().add(Vec3.directionFromRotation(0, p.getYRot()).scale(3));
        h.name = name;
        h.dim = p.level().dimension().location().toString();
        h.x = Math.round(at.x * 16) / 16.0;
        h.y = Math.round(at.y * 16) / 16.0;
        h.z = Math.round(at.z * 16) / 16.0;
        h.yaw = net.minecraft.util.Mth.wrapDegrees(p.getYRot() + 180);
        return h;
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> which() {
        return Commands.argument("nom", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(get(c.getSource().getServer()).all.keySet(), b));
    }

    /** What is done to the hologram named, if there is one. */
    private interface Deed {
        Component on(Holograms d, Holo h, ServerPlayer p) throws CommandSyntaxException;
    }

    private static int with(CommandContext<CommandSourceStack> c, Deed deed) throws CommandSyntaxException {
        Holograms d = get(c.getSource().getServer());
        String name = StringArgumentType.getString(c, "nom");
        Holo h = d.all.get(name);
        if (h == null) {
            c.getSource().sendFailure(Component.translatable(P + "unknown", name));
            return 0;
        }
        Component said = deed.on(d, h, c.getSource().getPlayerOrException());
        if (said != null) {
            c.getSource().sendSuccess(() -> said, true);
        }
        return 1;
    }

    private static int create(CommandContext<CommandSourceStack> c, String text) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        Holograms d = get(p.server);
        String name = StringArgumentType.getString(c, "nom");
        if (d.all.containsKey(name) || !Holo.named(name) || d.all.size() >= MOST) {
            c.getSource().sendFailure(d.all.containsKey(name) ? Component.translatable(P + "taken", name) : d.all.size() >= MOST ? Component.translatable(P + "too_many", MOST) : Component.translatable(P + "bad_name"));
            return 0;
        }
        Holo h = fresh(p, name);
        h.lines = new ArrayList<>(List.of((text.isEmpty() ? "&d" + name : text).split("\\|")));
        d.put(p.server, name, Holo.read(h.write()));
        if (text.isEmpty()) {
            menu(p, name);
        }
        c.getSource().sendSuccess(() -> Component.translatable(P + "created", name), true);
        return 1;
    }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        OpCommands.op(event.getDispatcher(), Commands.literal("hologramme").requires(s -> s.hasPermission(RpConfig.get(RpConfig.HORROR_PERMISSION, 2)))
                .executes(c -> {
                    menu(c.getSource().getPlayerOrException(), "");
                    return 1;
                })
                .then(Commands.literal("creer").then(Commands.argument("nom", StringArgumentType.word()).executes(c -> create(c, ""))
                        .then(Commands.argument("texte", StringArgumentType.greedyString()).executes(c -> create(c, StringArgumentType.getString(c, "texte"))))))
                .then(Commands.literal("modifier").then(which().executes(c -> with(c, (d, h, p) -> {
                    menu(p, h.name);
                    return null;
                }))))
                .then(Commands.literal("texte").then(which().then(Commands.argument("texte", StringArgumentType.greedyString()).executes(c -> with(c, (d, h, p) -> {
                    h.kind = Holo.Kind.TEXT;
                    h.lines = new ArrayList<>(List.of(StringArgumentType.getString(c, "texte").split("\\|")));
                    d.put(p.server, h.name, Holo.read(h.write()));
                    return Component.translatable(P + "saved", h.name);
                })))))
                .then(Commands.literal("deplacer").then(which().executes(c -> with(c, (d, h, p) -> {
                    Holo at = fresh(p, h.name);
                    Holo moved = Holo.read(h.write());
                    moved.dim = at.dim;
                    moved.x = at.x;
                    moved.y = at.y;
                    moved.z = at.z;
                    moved.yaw = at.yaw;
                    d.put(p.server, h.name, moved);
                    return Component.translatable(P + "moved", h.name);
                }))))
                .then(Commands.literal("copier").then(which().then(Commands.argument("nouveau", StringArgumentType.word()).executes(c -> with(c, (d, h, p) -> {
                    String name = StringArgumentType.getString(c, "nouveau");
                    if (d.all.containsKey(name) || !Holo.named(name) || d.all.size() >= MOST) {
                        return Component.translatable(P + "taken", name);
                    }
                    Holo at = fresh(p, name), copy = Holo.read(h.write());
                    copy.name = name;
                    copy.dim = at.dim;
                    copy.x = at.x;
                    copy.y = at.y;
                    copy.z = at.z;
                    copy.yaw = at.yaw;
                    d.put(p.server, name, copy);
                    return Component.translatable(P + "created", name);
                })))))
                .then(Commands.literal("afficher").then(which().executes(c -> with(c, (d, h, p) -> {
                    h.on = !h.on;
                    d.put(p.server, h.name, h);
                    return Component.translatable(P + (h.on ? "shown" : "hidden"), h.name);
                }))))
                .then(Commands.literal("tp").then(which().executes(c -> with(c, (d, h, p) -> {
                    d.go(p, h.name);
                    return null;
                }))))
                .then(Commands.literal("supprimer").then(which().executes(c -> with(c, (d, h, p) -> {
                    d.remove(p.server, h.name);
                    return Component.translatable(P + "removed", h.name);
                }))))
                .then(Commands.literal("liste").executes(c -> {
                    Holograms d = get(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.translatable(P + "listed", d.all.size(), String.join(", ", d.all.keySet())), false);
                    return d.all.size();
                })));
    }
}
