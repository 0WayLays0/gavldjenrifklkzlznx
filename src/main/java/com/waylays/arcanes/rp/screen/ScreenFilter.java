package com.waylays.arcanes.rp.screen;

import com.waylays.arcanes.rp.OpCommands;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.rp.RpConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/**
 * A game master's colour filter over players' screens (/arcanes ecran): black and white, sepia, a tint, night, a negative,
 * darker, washed out, more vivid, or a colour of one's own; or blind ({@link Look#AVEUGLE}): all black, but every sound
 * sends out a wave that lights up the outlines of what is around a moment (rp/screen/client/BlindScreen), a cane
 * (item/CaneItem) tapping to sound out the place ({@link #tap}); or seeing body heat ({@link Look#CHALEUR}): the world in
 * cold blues, every living creature glowing with its warmth as on a thermal camera (rp/screen/client/ThermalScreen), and
 * the same warmth seen by the blind ({@link Look#CHALEUR_AVEUGLE}). As strong as asked, for a while or until it is taken off
 * ("aucun" or "stop"; "/arcanes ecran stop" for oneself). The server remembers it with the player (it comes back after a
 * reconnection or a death) and sends it to their game, which draws it through the screen's own shader under the
 * hotbar and the chat (rp/screen/client/ScreenFilterClient).
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class ScreenFilter {
    /** Where the filter is kept in the player's own data. */
    static final String KEY = "arcanes_screen_filter";
    /** The words that take the filter off. */
    public static final String NONE = "aucun", STOP = "stop";

    private ScreenFilter() {}

    /**
     * The looks, by the word typed after {@code /arcanes ecran <joueurs>}, each a few numbers of the screen's shader: how much
     * colour is left (0 black and white, above 1 more vivid), how much the picture takes the look's colour by its own
     * light, a colour it is multiplied by, negative or not, brightness, contrast, and how dark its edges.
     */
    public enum Look {
        NOIR_ET_BLANC("noir_et_blanc", 0, 0, 0xFFFFFF, 0xFFFFFF, 0, 1, 1.08f, 0),
        SEPIA("sepia", 0, 1, 0xD9A066, 0xFFFFFF, 0, 1.02f, .95f, .25f),
        ROUGE("rouge", .25f, .8f, 0xFF3030, 0xFFFFFF, 0, 1, 1.05f, .3f),
        BLEU("bleu", .35f, .65f, 0x4A7DFF, 0xFFFFFF, 0, 1, 1, .2f),
        VERT("vert", .35f, .65f, 0x5CFF6A, 0xFFFFFF, 0, 1, 1, .2f),
        VIOLET("violet", .35f, .65f, 0xB060FF, 0xFFFFFF, 0, 1, 1, .2f),
        OR("or", .6f, .5f, 0xFFC850, 0xFFFFFF, 0, 1.05f, 1, .15f),
        NUIT("nuit", .3f, .35f, 0x4060C0, 0xB3CCFF, 0, .7f, 1.05f, .55f),
        NEGATIF("negatif", 1, 0, 0xFFFFFF, 0xFFFFFF, 1, 1, 1, 0),
        SOMBRE("sombre", .8f, 0, 0xFFFFFF, 0xFFFFFF, 0, .55f, 1.1f, .65f),
        DELAVE("delave", .4f, 0, 0xFFFFFF, 0xFFFFFF, 0, 1.08f, .82f, 0),
        SATURE("sature", 1.9f, 0, 0xFFFFFF, 0xFFFFFF, 0, 1, 1.12f, 0),
        /** Blind: all black, the outlines that sounds light up drawn in its colour (see BlindScreen). */
        AVEUGLE("aveugle", 1, 0, 0xA8E8FF, 0xFFFFFF, 0, 1, 1, 0),
        /** Body heat: the world in cold, dark blues, the living glowing with their warmth over it (see ThermalScreen). */
        CHALEUR("chaleur", 0, 1, 0x3A5CD8, 0xFFFFFF, 0, .62f, 1.3f, .55f),
        /** Blind, but the warmth of the living shows through the black: the blind screen, outlines in a cold blue, and the heat over it. */
        CHALEUR_AVEUGLE("chaleur_aveugle", 1, 0, 0x7C8CFF, 0xFFFFFF, 0, 1, 1, 0),
        /** A colour given with it (RRGGBB). */
        COULEUR("couleur", .35f, .7f, 0xFFFFFF, 0xFFFFFF, 0, 1, 1, .15f);

        /** Whether this look makes the player blind (black, sounds drawing the outlines, the cane): aveugle and chaleur_aveugle. */
        public boolean blind() {
            return this == AVEUGLE || this == CHALEUR_AVEUGLE;
        }

        /** Whether this look shows the warmth of the living: chaleur and chaleur_aveugle. */
        public boolean heat() {
            return this == CHALEUR || this == CHALEUR_AVEUGLE;
        }

        /** How many numbers {@link #settings} gives. */
        public static final int SETTINGS = 12;

        public final String id;
        private final float saturation, colorize, invert, brightness, contrast, vignette;
        private final int color, multiply;

        Look(String id, float saturation, float colorize, int color, int multiply, float invert, float brightness, float contrast, float vignette) {
            this.id = id;
            this.saturation = saturation;
            this.colorize = colorize;
            this.color = color;
            this.multiply = multiply;
            this.invert = invert;
            this.brightness = brightness;
            this.contrast = contrast;
            this.vignette = vignette;
        }

        /** The look typed {@code id}, or null. */
        @Nullable
        public static Look byId(String id) {
            for (Look l : values()) {
                if (l.id.equalsIgnoreCase(id)) {
                    return l;
                }
            }
            return null;
        }

        /**
         * The shader's numbers for this look into {@code out} ({@link #SETTINGS} of them): saturation, colorize, its
         * colour (red, green, blue), the multiplying colour (red, green, blue), invert, brightness, contrast, vignette.
         * {@code rgb} is the colour of {@link #COULEUR}.
         */
        public void settings(int rgb, float[] out) {
            int c = this == COULEUR ? rgb & 0xFFFFFF : color;
            out[0] = saturation;
            out[1] = colorize;
            out[2] = (c >> 16 & 255) / 255f;
            out[3] = (c >> 8 & 255) / 255f;
            out[4] = (c & 255) / 255f;
            out[5] = (multiply >> 16 & 255) / 255f;
            out[6] = (multiply >> 8 & 255) / 255f;
            out[7] = (multiply & 255) / 255f;
            out[8] = invert;
            out[9] = brightness;
            out[10] = contrast;
            out[11] = vignette;
        }
    }

    /** What a player's screen shows: the look, its colour (for {@link Look#COULEUR}), its strength, until when (game time, or -1). */
    public record Setting(Look look, int rgb, int force, long until) {}

    /**
     * The filter sent to a player's game: the look's word (or {@link #NONE}), its colour, its strength (1 to 100), for
     * how many ticks (0: until it is taken off).
     */
    public record Set(String look, int rgb, int force, int ticks) implements CustomPacketPayload {
        public static final Type<Set> TYPE = new Type<>(ArcanesOublies.id("screen_filter"));
        public static final StreamCodec<FriendlyByteBuf, Set> CODEC = CustomPacketPayload.codec((p, b) -> {
            b.writeUtf(p.look, 32);
            b.writeInt(p.rgb);
            b.writeVarInt(p.force);
            b.writeVarInt(p.ticks);
        }, b -> new Set(b.readUtf(32), b.readInt(), Math.max(0, Math.min(100, b.readVarInt())), Math.max(0, b.readVarInt())));

        @Override
        public Type<Set> type() {
            return TYPE;
        }
    }

    public static void payloads(PayloadRegistrar r) {
        r.playToClient(Set.TYPE, Set.CODEC, (p, c) -> com.waylays.arcanes.rp.screen.client.ScreenFilterClient.set(p));
    }

    /**
     * A cane tapping the ground at the player's feet (item/CaneItem, once a second): those around hear it (and the player
     * too), and every blind one hearing it sees its wave, farther than other sounds.
     */
    public static void tap(ServerPlayer p) {
        p.serverLevel().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BAMBOO_WOOD_HIT, SoundSource.PLAYERS, .9f,
                1.3f + p.getRandom().nextFloat() * .15f);
    }

    // ---------------------------------------------------------------- the command

    private interface Apply {
        int run(CommandContext<CommandSourceStack> c, int force, int seconds) throws CommandSyntaxException;
    }

    public static void command(CommandDispatcher<CommandSourceStack> d) {
        RequiredArgumentBuilder<CommandSourceStack, EntitySelector> who = Commands.argument("joueurs", EntityArgument.players());
        who.then(Commands.literal(NONE).executes(ScreenFilter::clear));
        who.then(Commands.literal(STOP).executes(ScreenFilter::clear));
        for (Look look : Look.values()) {
            if (look != Look.COULEUR) {
                who.then(strength(Commands.literal(look.id), (c, force, seconds) -> set(c, look, 0, force, seconds)));
            }
        }
        who.then(Commands.literal(Look.COULEUR.id).then(strength(Commands.argument("rgb", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(List.of("FF8800", "3366FF", "00FFAA", "FF2266"), b)), (c, force, seconds) -> {
            int rgb = parseRgb(StringArgumentType.getString(c, "rgb"));
            if (rgb < 0) {
                c.getSource().sendFailure(Component.translatable("rp.arcanes_oublies.screen.bad_color", StringArgumentType.getString(c, "rgb")));
                return 0;
            }
            return set(c, Look.COULEUR, rgb, force, seconds);
        })));
        OpCommands.op(d, Commands.literal("ecran").requires(s -> s.hasPermission(RpConfig.get(RpConfig.SCREEN_PERMISSION, 2)))
                .executes(ScreenFilter::help)
                .then(Commands.literal(STOP).executes(ScreenFilter::clearSelf))
                .then(who));
    }

    /** {@code node}, then an optional strength (1 to 100), then an optional time in seconds. */
    private static <T extends ArgumentBuilder<CommandSourceStack, T>> T strength(T node, Apply apply) {
        return node.executes(c -> apply.run(c, 100, 0))
                .then(Commands.argument("force", IntegerArgumentType.integer(1, 100))
                        .executes(c -> apply.run(c, IntegerArgumentType.getInteger(c, "force"), 0))
                        .then(Commands.argument("secondes", IntegerArgumentType.integer(1, 86400))
                                .executes(c -> apply.run(c, IntegerArgumentType.getInteger(c, "force"), IntegerArgumentType.getInteger(c, "secondes")))));
    }

    private static int set(CommandContext<CommandSourceStack> c, Look look, int rgb, int force, int seconds) throws CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(c, "joueurs");
        set(targets, look, rgb, force, seconds);
        String name = look == Look.COULEUR ? look.id + " " + String.format(Locale.ROOT, "%06X", rgb) : look.id;
        if (seconds > 0) {
            c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.screen.set_timed", name, force, targets.size(), seconds)
                    .withStyle(ChatFormatting.GRAY), false);
        } else {
            c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.screen.set", name, force, targets.size())
                    .withStyle(ChatFormatting.GRAY), false);
        }
        return targets.size();
    }

    private static int clear(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(c, "joueurs");
        clear(targets);
        c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.screen.cleared", targets.size()).withStyle(ChatFormatting.GRAY), false);
        return targets.size();
    }

    /** "/arcanes ecran stop": one's own screen back as it was. */
    private static int clearSelf(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        clear(List.of(p));
        c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.screen.cleared", 1).withStyle(ChatFormatting.GRAY), false);
        return 1;
    }

    private static int help(CommandContext<CommandSourceStack> c) {
        c.getSource().sendSuccess(() -> Component.literal("/arcanes ecran <joueurs> <filtre> [force] [secondes] ").withStyle(ChatFormatting.DARK_AQUA)
                .append(Component.translatable("rp.arcanes_oublies.screen.help").withStyle(ChatFormatting.GRAY)), false);
        c.getSource().sendSuccess(() -> Component.literal("/arcanes ecran <joueurs> couleur RRGGBB [force] [secondes] ").withStyle(ChatFormatting.DARK_AQUA)
                .append(Component.translatable("rp.arcanes_oublies.screen.help_color").withStyle(ChatFormatting.GRAY)), false);
        c.getSource().sendSuccess(() -> Component.literal("/arcanes ecran <joueurs> aveugle [force] [secondes] ").withStyle(ChatFormatting.DARK_AQUA)
                .append(Component.translatable("rp.arcanes_oublies.screen.help_blind").withStyle(ChatFormatting.GRAY)), false);
        c.getSource().sendSuccess(() -> Component.literal("/arcanes ecran <joueurs> chaleur|chaleur_aveugle [force] [secondes] ").withStyle(ChatFormatting.DARK_AQUA)
                .append(Component.translatable("rp.arcanes_oublies.screen.help_heat").withStyle(ChatFormatting.GRAY)), false);
        c.getSource().sendSuccess(() -> Component.literal("/arcanes ecran <joueurs> " + STOP + " ").withStyle(ChatFormatting.DARK_AQUA)
                .append(Component.translatable("rp.arcanes_oublies.screen.help_none").withStyle(ChatFormatting.GRAY)), false);
        String looks = String.join(", ", Arrays.stream(Look.values()).filter(l -> l != Look.COULEUR).map(l -> l.id).toList());
        c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.screen.looks", looks).withStyle(ChatFormatting.GRAY), false);
        return 1;
    }

    /** {@code RRGGBB} (with or without # or 0x before it) as a colour, or -1. */
    public static int parseRgb(String text) {
        String s = text.trim();
        if (s.startsWith("#")) {
            s = s.substring(1);
        } else if (s.startsWith("0x") || s.startsWith("0X")) {
            s = s.substring(2);
        }
        if (s.length() != 6) {
            return -1;
        }
        try {
            return Integer.parseInt(s, 16);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    // ---------------------------------------------------------------- the players

    private static long now(ServerPlayer p) {
        return p.server.overworld().getGameTime();
    }

    /** Puts {@code look} on the players' screens ({@code seconds} 0: until it is taken off) and remembers it with them. */
    public static void set(Collection<ServerPlayer> targets, Look look, int rgb, int force, int seconds) {
        for (ServerPlayer p : targets) {
            CompoundTag t = new CompoundTag();
            t.putString("look", look.id);
            t.putInt("rgb", rgb & 0xFFFFFF);
            t.putInt("force", force);
            t.putLong("until", seconds > 0 ? now(p) + seconds * 20L : -1);
            p.getPersistentData().put(KEY, t);
            PacketDistributor.sendToPlayer(p, new Set(look.id, rgb & 0xFFFFFF, force, seconds * 20));
            String hint = look == Look.AVEUGLE ? "blind_hint" : look == Look.CHALEUR_AVEUGLE ? "heat_blind_hint" : look == Look.CHALEUR ? "heat_hint" : null;
            if (hint != null) {
                p.displayClientMessage(Component.translatable("rp.arcanes_oublies.screen." + hint)
                        .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
            }
        }
    }

    /** Takes the filter off the players' screens. */
    public static void clear(Collection<ServerPlayer> targets) {
        for (ServerPlayer p : targets) {
            p.getPersistentData().remove(KEY);
            PacketDistributor.sendToPlayer(p, new Set(NONE, 0, 0, 0));
        }
    }

    /** The filter on the player's screen now, or null (an ended one is forgotten). */
    @Nullable
    public static Setting current(ServerPlayer p) {
        if (!p.getPersistentData().contains(KEY)) {
            return null;
        }
        CompoundTag t = p.getPersistentData().getCompound(KEY);
        Look look = Look.byId(t.getString("look"));
        long until = t.contains("until") ? t.getLong("until") : -1;
        if (look == null || until >= 0 && now(p) >= until) {
            p.getPersistentData().remove(KEY);
            return null;
        }
        return new Setting(look, t.getInt("rgb"), Math.max(1, Math.min(100, t.getInt("force"))), until);
    }

    /** Back in the game: the filter comes back on the screen, for what is left of its time. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            Setting s = current(p);
            if (s != null) {
                int ticks = s.until() < 0 ? 0 : (int) Math.max(1, Math.min(Integer.MAX_VALUE, s.until() - now(p)));
                PacketDistributor.sendToPlayer(p, new Set(s.look().id, s.rgb(), s.force(), ticks));
            }
        }
    }

    /** Kept through a death (and the way back from the End). */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        CompoundTag old = event.getOriginal().getPersistentData();
        if (old.contains(KEY)) {
            event.getEntity().getPersistentData().put(KEY, old.getCompound(KEY).copy());
        }
    }
}
