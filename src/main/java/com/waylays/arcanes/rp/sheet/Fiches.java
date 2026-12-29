package com.waylays.arcanes.rp.sheet;

import com.waylays.arcanes.rp.OpCommands;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.rp.RpData;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The characters' sheets: the points each character has in their rolls ("Avantages des Rolls"): one in common, seven
 * crafts, seven skills and three of magic. The game masters set them by hand (/arcanes ficheedit pseudo, a screen of +1 and -1);
 * /fiche shows them. They are only written down: no roll (/roll included) adds them by itself.
 */
public final class Fiches {
    /** The sheet's lines, in order: the common one, then the crafts, the skills and magic (their keys, saved and translated). */
    public static final String[] STATS = {"commun",
            "forge", "alchimie", "science", "medicinal", "menuisier", "artisanat", "cuisine",
            "force", "vitesse", "agilite", "constitution", "resistance", "intelligence", "regeneration",
            "quantite", "puissance", "purete"};
    /** The sections after the common line: their keys, and where each starts in {@link #STATS} (each ends where the next starts). */
    public static final String[] SECTIONS = {"metier", "competence", "magie"};
    public static final int[] SECTION_START = {1, 8, 15, STATS.length};
    /** How far a line's points go, either way. */
    public static final int MAX = 999;
    /** The most a game master's screen may change a line by at once. */
    private static final int MAX_STEP = 100;

    private Fiches() {}

    /** The line {@code key}'s place in {@link #STATS}, or -1. */
    public static int index(String key) {
        for (int i = 0; i < STATS.length; i++) {
            if (STATS[i].equals(key)) {
                return i;
            }
        }
        return -1;
    }

    // ---------------------------------------------------------------- what is kept

    /** Every character's points, by player; a sheet never touched is all zeros and not kept. */
    public static final class Data extends SavedData {
        final Map<UUID, int[]> sheets = new HashMap<>();

        public int[] get(UUID id) {
            int[] s = sheets.get(id);
            return s == null ? new int[STATS.length] : s.clone();
        }

        /** Adds {@code delta} to the line {@code stat} of {@code id}'s sheet, within {@link #MAX} either way; its new value. */
        public int add(UUID id, int stat, int delta) {
            int[] s = sheets.computeIfAbsent(id, k -> new int[STATS.length]);
            int now = Mth.clamp(s[stat] + delta, -MAX, MAX);
            if (now != s[stat]) {
                s[stat] = now;
                setDirty();
            }
            if (java.util.Arrays.stream(s).allMatch(v -> v == 0)) {
                sheets.remove(id);
            }
            return now;
        }

        public static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data d = new Data();
            CompoundTag all = tag.getCompound("Sheets");
            for (String k : all.getAllKeys()) {
                CompoundTag c = all.getCompound(k);
                int[] s = new int[STATS.length];
                for (int i = 0; i < STATS.length; i++) {
                    s[i] = Mth.clamp(c.getInt(STATS[i]), -MAX, MAX);
                }
                try {
                    d.sheets.put(UUID.fromString(k), s);
                } catch (IllegalArgumentException e) {
                    ArcanesOublies.LOGGER.warn("A character sheet with a bad player id was left out: {}", k);
                }
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            CompoundTag all = new CompoundTag();
            sheets.forEach((k, s) -> {
                CompoundTag c = new CompoundTag();
                for (int i = 0; i < STATS.length; i++) {
                    if (s[i] != 0) {
                        // By name, so that lines added later or put in another order keep their points
                        c.putInt(STATS[i], s[i]);
                    }
                }
                all.put(k.toString(), c);
            });
            tag.put("Sheets", all);
            return tag;
        }
    }

    public static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null), ArcanesOublies.MODID + "_fiches");
    }

    // ---------------------------------------------------------------- /fiche and /arcanes ficheedit

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        OpCommands.op(d, Commands.literal("ficheedit").requires(s -> s.hasPermission(2))
                .then(Commands.argument("pseudo", GameProfileArgument.gameProfile()).executes(c -> open(c, true))));
        d.register(Commands.literal("fiche").executes(Fiches::openOwn)
                .then(Commands.argument("pseudo", GameProfileArgument.gameProfile()).executes(c -> open(c, false))));
    }

    /** /fiche alone: one's own sheet. */
    private static int openOwn(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        show(p, p.getUUID(), p.getGameProfile().getName(), false);
        return 1;
    }

    /** /fiche pseudo (one's own, or anyone's for a game master) and /arcanes ficheedit pseudo. */
    private static int open(CommandContext<CommandSourceStack> c, boolean edit) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        Collection<GameProfile> profiles = GameProfileArgument.getGameProfiles(c, "pseudo");
        if (profiles.size() != 1) {
            c.getSource().sendFailure(Component.translatable("rp.arcanes_oublies.fiche.one_player"));
            return 0;
        }
        GameProfile who = profiles.iterator().next();
        if (!edit && !who.getId().equals(p.getUUID()) && !c.getSource().hasPermission(2)) {
            c.getSource().sendFailure(Component.translatable("rp.arcanes_oublies.fiche.own_only"));
            return 0;
        }
        show(p, who.getId(), who.getName(), edit);
        return 1;
    }

    /** Opens {@code id}'s sheet on {@code viewer}'s screen ({@code edit}: with the game masters' buttons). */
    private static void show(ServerPlayer viewer, UUID id, String account, boolean edit) {
        PacketDistributor.sendToPlayer(viewer, new Show(id, label(viewer.getServer(), id, account), data(viewer.getServer()).get(id), edit, false));
    }

    /** How the sheet names its character: their name in the role play and the player's, or the player's alone. */
    static String label(MinecraftServer server, UUID id, String account) {
        RpData.Identity identity = RpData.get(server).identity(id);
        String character = identity == null ? "" : identity.full();
        String label = character.isBlank() || character.equals(account) ? account : character + " (" + account + ")";
        return label.length() > 128 ? label.substring(0, 128) : label;
    }

    // ---------------------------------------------------------------- packets

    public static void payloads(PayloadRegistrar r) {
        r.playToClient(Show.TYPE, Show.CODEC, (s, c) -> c.enqueueWork(() -> com.waylays.arcanes.rp.sheet.client.FicheScreen.show(s)));
        r.playToServer(Change.TYPE, Change.CODEC, (ch, c) -> c.enqueueWork(() -> change(ch, c)));
    }

    /** A game master's +1 or -1 on a line: kept, then the sheet as it now is shown to them and to whoever has it open. */
    private static void change(Change ch, IPayloadContext c) {
        if (!(c.player() instanceof ServerPlayer p) || !p.hasPermissions(2) || ch.stat() < 0 || ch.stat() >= STATS.length) {
            return;
        }
        MinecraftServer server = p.getServer();
        Data data = data(server);
        data.add(ch.id(), ch.stat(), Mth.clamp(ch.delta(), -MAX_STEP, MAX_STEP));
        String account = server.getProfileCache() == null ? ch.id().toString()
                : server.getProfileCache().get(ch.id()).map(GameProfile::getName).orElse(ch.id().toString());
        ServerPlayer target = server.getPlayerList().getPlayer(ch.id());
        if (target != null) {
            account = target.getGameProfile().getName();
        }
        Show now = new Show(ch.id(), label(server, ch.id(), account), data.get(ch.id()), true, false);
        PacketDistributor.sendToPlayer(p, now);
        // Whoever else has this sheet open sees it change: the player whose it is, the other game masters
        Show refresh = new Show(now.id(), now.who(), now.values(), false, true);
        for (ServerPlayer other : server.getPlayerList().getPlayers()) {
            if (other != p && (other == target || other.hasPermissions(2))) {
                PacketDistributor.sendToPlayer(other, refresh);
            }
        }
    }

    /**
     * A sheet for the screen: whose ({@code id}, named {@code who}), its points, and whether it is opened with the game
     * masters' buttons; {@code refresh}: only new points for a screen that has it open already (else nothing).
     */
    public record Show(UUID id, String who, int[] values, boolean edit, boolean refresh) implements CustomPacketPayload {
        public static final Type<Show> TYPE = new Type<>(ArcanesOublies.id("rp_fiche_show"));
        public static final StreamCodec<FriendlyByteBuf, Show> CODEC = CustomPacketPayload.codec((s, b) -> {
            b.writeUUID(s.id);
            b.writeUtf(s.who, 128);
            b.writeVarInt(s.values.length);
            for (int v : s.values) {
                b.writeVarInt(v);
            }
            b.writeBoolean(s.edit);
            b.writeBoolean(s.refresh);
        }, b -> {
            UUID id = b.readUUID();
            String who = b.readUtf(128);
            int n = b.readVarInt();
            if (n < 0 || n > 256) {
                throw new IllegalArgumentException("bad sheet length " + n);
            }
            int[] values = new int[STATS.length];
            for (int i = 0; i < n; i++) {
                int v = b.readVarInt();
                if (i < values.length) {
                    values[i] = v;
                }
            }
            return new Show(id, who, values, b.readBoolean(), b.readBoolean());
        });

        @Override
        public Type<Show> type() {
            return TYPE;
        }
    }

    /** From a game master's screen: add {@code delta} to the line {@code stat} of {@code id}'s sheet. */
    public record Change(UUID id, int stat, int delta) implements CustomPacketPayload {
        public static final Type<Change> TYPE = new Type<>(ArcanesOublies.id("rp_fiche_change"));
        public static final StreamCodec<FriendlyByteBuf, Change> CODEC = CustomPacketPayload.codec((ch, b) -> {
            b.writeUUID(ch.id);
            b.writeVarInt(ch.stat);
            b.writeVarInt(ch.delta);
        }, b -> new Change(b.readUUID(), b.readVarInt(), b.readVarInt()));

        @Override
        public Type<Change> type() {
            return TYPE;
        }
    }
}
