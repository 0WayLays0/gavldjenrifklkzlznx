package com.waylays.arcanes.metier;

import com.waylays.arcanes.rp.OpCommands;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.metier.MetierDefs.Def;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import javax.annotation.Nullable;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Who may work which trade. A reserved trade (by default the stations: the forge, the alchemy, the medicine, the
 * kitchen...; set for each trade in the editor) is worked only by the players given it; the others are told so. Kept with
 * the world.
 * <ul>
 * <li>{@code /arcanes metier <métier|tous> <joueurs> <true|false>} (staff): gives or takes away a trade, by its id (suggested)
 * or its name in quotes, accents or not.</li>
 * <li>{@code /arcanes metier list} (staff): every player given a trade, with their trades.</li>
 * </ul>
 * A game master in creative works every trade.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class MetierAccess extends SavedData {
    private static final String NAME = "arcanes_oublies_metier_access";
    /** The word for every trade at once. */
    public static final String ALL = "tous";

    /** Each player's trades (ids), and the name they were last given them under. */
    private final Map<UUID, Set<String>> trades = new HashMap<>();
    private final Map<UUID, String> names = new HashMap<>();

    public static MetierAccess get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(MetierAccess::new, MetierAccess::load, null), NAME);
    }

    /** Whether {@code player} may work {@code def}. */
    public static boolean allowed(ServerPlayer player, Def def) {
        return !def.isReserved() || player.isCreative() || get(player.server).has(player.getUUID(), def.id);
    }

    public boolean has(UUID player, String trade) {
        Set<String> s = trades.get(player);
        return s != null && s.contains(trade);
    }

    /** {@code player} given {@code trade} (or not any more). */
    public void set(UUID player, String name, String trade, boolean on) {
        Set<String> s = trades.computeIfAbsent(player, k -> new LinkedHashSet<>());
        if (on) {
            s.add(trade);
        } else {
            s.remove(trade);
        }
        if (s.isEmpty()) {
            trades.remove(player);
            names.remove(player);
        } else {
            names.put(player, name);
        }
        setDirty();
    }

    /** The trades of {@code player} (ids). */
    public Set<String> of(UUID player) {
        return trades.getOrDefault(player, Set.of());
    }

    /** Everyone given a trade, by name. */
    public List<UUID> people() {
        List<UUID> out = new ArrayList<>(trades.keySet());
        out.sort(Comparator.comparing(u -> names.getOrDefault(u, "").toLowerCase(Locale.ROOT)));
        return out;
    }

    public String nameOf(UUID player) {
        return names.getOrDefault(player, player.toString());
    }

    private static MetierAccess load(CompoundTag tag, HolderLookup.Provider registries) {
        MetierAccess a = new MetierAccess();
        for (Tag t : tag.getList("People", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            if (!c.hasUUID("Id")) {
                continue;
            }
            UUID id = c.getUUID("Id");
            Set<String> s = new LinkedHashSet<>();
            for (Tag tr : c.getList("Trades", Tag.TAG_STRING)) {
                s.add(tr.getAsString());
            }
            if (!s.isEmpty()) {
                a.trades.put(id, s);
                a.names.put(id, c.getString("Name"));
            }
        }
        return a;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        trades.forEach((id, s) -> {
            CompoundTag c = new CompoundTag();
            c.putUUID("Id", id);
            c.putString("Name", names.getOrDefault(id, ""));
            ListTag ts = new ListTag();
            s.forEach(tr -> ts.add(StringTag.valueOf(tr)));
            c.put("Trades", ts);
            list.add(c);
        });
        tag.put("People", list);
        return tag;
    }

    // ---------------------------------------------------------------- the trades, by what is typed

    /** A word stripped of its accents, in lower case, its spaces and dashes as underscores. */
    private static String plain(String s) {
        String n = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return n.toLowerCase(Locale.ROOT).trim().replaceAll("[\\s-]+", "_");
    }

    /** The trade typed (its id or its name, with or without accents), or null. */
    @Nullable
    public static Def find(String typed) {
        String t = plain(typed);
        for (Def d : MetierDefs.all()) {
            if (plain(d.id).equals(t) || plain(d.name).equals(t)) {
                return d;
            }
        }
        return null;
    }

    private static MutableComponent names(Collection<String> ids) {
        List<String> out = new ArrayList<>();
        for (String id : ids) {
            Def d = MetierDefs.byId(id);
            out.add(d == null ? id : d.name);
        }
        return Component.literal(String.join(", ", out));
    }

    // ---------------------------------------------------------------- /arcanes metier

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        OpCommands.op(event.getDispatcher(), Commands.literal("metier")
                .requires(s -> s.hasPermission(MetierService.PERMISSION))
                // Alone: the trades' editor
                .executes(MetierService::openEditor)
                .then(Commands.literal("list").executes(MetierAccess::list))
                .then(Commands.argument("metier", StringArgumentType.string())
                        .suggests((ctx, b) -> {
                            List<String> ids = new ArrayList<>();
                            ids.add(ALL);
                            MetierDefs.all().forEach(d -> ids.add(d.id));
                            return SharedSuggestionProvider.suggest(ids, b);
                        })
                        .then(Commands.argument("joueurs", GameProfileArgument.gameProfile())
                                .then(Commands.argument("acces", BoolArgumentType.bool()).executes(MetierAccess::set)))));
    }

    private static int set(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        String typed = StringArgumentType.getString(ctx, "metier");
        boolean on = BoolArgumentType.getBool(ctx, "acces");
        List<Def> defs = new ArrayList<>();
        if (plain(typed).equals(ALL)) {
            defs.addAll(MetierDefs.all());
        } else {
            Def d = find(typed);
            if (d == null) {
                ctx.getSource().sendFailure(Component.translatable("metier.arcanes_oublies.access.unknown", typed));
                return 0;
            }
            defs.add(d);
        }
        MinecraftServer server = ctx.getSource().getServer();
        MetierAccess access = get(server);
        Collection<GameProfile> who = GameProfileArgument.getGameProfiles(ctx, "joueurs");
        List<String> ids = defs.stream().map(d -> d.id).toList();
        for (GameProfile profile : who) {
            for (String id : ids) {
                access.set(profile.getId(), profile.getName(), id, on);
            }
            ServerPlayer online = server.getPlayerList().getPlayer(profile.getId());
            if (online != null) {
                online.sendSystemMessage(Component.translatable(on ? "metier.arcanes_oublies.access.given_you" : "metier.arcanes_oublies.access.taken_you",
                        names(ids)).withStyle(on ? ChatFormatting.GREEN : ChatFormatting.GOLD));
            }
            ctx.getSource().sendSuccess(() -> Component.translatable(on ? "metier.arcanes_oublies.access.given" : "metier.arcanes_oublies.access.taken",
                    profile.getName(), names(ids)), true);
        }
        return who.size();
    }

    private static int list(CommandContext<CommandSourceStack> ctx) {
        MetierAccess access = get(ctx.getSource().getServer());
        List<UUID> people = access.people();
        if (people.isEmpty()) {
            ctx.getSource().sendSuccess(() -> Component.translatable("metier.arcanes_oublies.access.none"), false);
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.translatable("metier.arcanes_oublies.access.header", people.size()).withStyle(ChatFormatting.GOLD), false);
        for (UUID id : people) {
            MutableComponent line = Component.literal(" • ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(access.nameOf(id)).withStyle(ChatFormatting.YELLOW))
                    .append(Component.literal(" : ").withStyle(ChatFormatting.GRAY))
                    .append(names(access.of(id)).withStyle(ChatFormatting.WHITE));
            ctx.getSource().sendSuccess(() -> line, false);
        }
        // The reserved trades nobody has yet, so the staff sees what is still to give
        List<String> free = new ArrayList<>();
        for (Def d : MetierDefs.all()) {
            boolean anyone = people.stream().anyMatch(u -> access.has(u, d.id));
            if (d.isReserved() && d.enabled && !anyone) {
                free.add(d.name);
            }
        }
        if (!free.isEmpty()) {
            ctx.getSource().sendSuccess(() -> Component.translatable("metier.arcanes_oublies.access.unclaimed", String.join(", ", free))
                    .withStyle(ChatFormatting.GRAY), false);
        }
        return people.size();
    }
}
