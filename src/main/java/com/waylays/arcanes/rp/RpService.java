package com.waylays.arcanes.rp;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Speaking and acting in character: who hears what (in range, and only those who see the one speaking), how it shows
 * in the chat (the character's name, never the account's) and in a bubble over the head.
 */
public final class RpService {
    public static final int SAY = 0xFFFFFF, ME = 0xC9A8FF, ROLL = 0xFFD45A, TRY_OK = 0x7CE08A, TRY_KO = 0xFF7A7A, WHISPER = 0xA8B8C8,
            SHOUT = 0xFFFFFF, NAME = 0x8FD0FF;

    private RpService() {}

    /** The character's name, or "A stranger" until they have one. */
    public static String name(ServerPlayer p) {
        RpData.Identity id = RpData.get(p.server).identity(p.getUUID());
        return id == null || id.full().isEmpty() ? Component.translatable("rp.arcanes_oublies.stranger").getString() : id.full();
    }

    public static boolean named(ServerPlayer p) {
        RpData.Identity id = RpData.get(p.server).identity(p.getUUID());
        return id != null && !id.full().isEmpty();
    }

    static MutableComponent colored(String s, int rgb) {
        return Component.literal(s).withStyle(Style.EMPTY.withColor(TextColor.fromRgb(rgb)));
    }

    static MutableComponent nameOf(ServerPlayer p, int rgb) {
        return colored(name(p), rgb).withStyle(ChatFormatting.BOLD);
    }

    /**
     * Sends {@code line} to everyone within {@code range} of {@code from} who sees them (and to {@code from}); those
     * between {@code range} and {@code farRange} get {@code far} instead, if given. A bubble goes over the head.
     */
    public static void tell(ServerPlayer from, int range, Component line, int farRange, Component far, String bubble, int bubbleColor) {
        for (ServerPlayer p : from.server.getPlayerList().getPlayers()) {
            if (p.level() != from.level() || !RpVisibility.sees(p, from)) {
                continue;
            }
            double d = p.distanceTo(from);
            if (p == from || d <= range) {
                p.sendSystemMessage(line);
                if (bubble != null && RpConfig.get(RpConfig.BUBBLES, false) && p != from) {
                    PacketDistributor.sendToPlayer(p, new RpNet.Bubble(from.getId(), bubble, bubbleColor));
                }
            } else if (far != null && d <= farRange) {
                p.sendSystemMessage(far);
            }
        }
        if (bubble != null && RpConfig.get(RpConfig.BUBBLES, false)) {
            PacketDistributor.sendToPlayer(from, new RpNet.Bubble(from.getId(), bubble, bubbleColor));
        }
    }

    public static void say(ServerPlayer p, String text) {
        say(p, text, 0);
    }

    /** Speech in character (the plain chat, where the server keeps it as speech): heard within the server's range (or {@code range}, if given) by those who see the speaker. */
    public static void say(ServerPlayer p, String text, int range) {
        Component line = Component.empty().append(nameOf(p, NAME)).append(colored(" " + Component.translatable("rp.arcanes_oublies.says").getString() + " ", 0x9A9AA8))
                .append(colored("« " + text + " »", SAY));
        tell(p, range(range, RpConfig.SAY_RANGE, 20), line, 0, null, "« " + text + " »", SAY);
    }

    /** The range asked for ({@code range} > 0), else the server's own one. */
    private static int range(int range, net.neoforged.neoforge.common.ModConfigSpec.IntValue fallback, int otherwise) {
        return range > 0 ? range : RpConfig.get(fallback, otherwise);
    }

    public static void me(ServerPlayer p, String text) {
        me(p, text, 0);
    }

    public static void me(ServerPlayer p, String text, int range) {
        Component line = Component.empty().append(colored("✦ ", ME)).append(nameOf(p, ME))
                .append(colored(" " + text, ME).withStyle(ChatFormatting.ITALIC));
        tell(p, range(range, RpConfig.ME_RANGE, 25), line, 0, null, "* " + text, ME);
        if (closesEyes(text)) {
            closeEyes(p);
        }
    }

    /** "/me ferme les yeux" (or closes their eyes): the words that shut a player's eyes. */
    private static final java.util.regex.Pattern EYES = java.util.regex.Pattern.compile(
            "(ferm\\p{L}*|clos\\p{L}*)\\s+(les|ses|mes|leurs|their|his|her|my|the)?\\s*(yeux|paupi\\p{L}*|eyes|eyelids)",
            java.util.regex.Pattern.CASE_INSENSITIVE | java.util.regex.Pattern.UNICODE_CASE);

    public static boolean closesEyes(String text) {
        return EYES.matcher(text).find();
    }

    /**
     * A player closing their eyes: their own screen goes dark for six seconds, the eyelids coming down and lifting
     * again; the game masters are told (it is how a player escapes what is not real).
     */
    public static void closeEyes(ServerPlayer p) {
        com.waylays.arcanes.rp.horror.HorrorService.show(java.util.List.of(p), "yeux", EYES_TICKS, "", null);
        int level = RpConfig.get(RpConfig.HORROR_PERMISSION, 2);
        Component note = Component.translatable("rp.arcanes_oublies.eyes.staff", name(p)).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC);
        for (ServerPlayer gm : p.server.getPlayerList().getPlayers()) {
            if (gm != p && gm.hasPermissions(level)) {
                gm.sendSystemMessage(note);
            }
        }
    }

    /** How long closed eyes stay closed (ticks). */
    public static final int EYES_TICKS = 120;

    public static void roll(ServerPlayer p, int count, int sides) {
        roll(p, count, sides, 0);
    }

    /**
     * The themes a roll can be made on (/rollmetier, /rollcompetence, /rollmagie): only the look of the line changes,
     * its sign, its colour and its name. A plain die; nothing on the character sheet is read or changed.
     */
    public enum RollTheme {
        METIER("⚒", 0xE0A060), COMPETENCE("⚔", 0x8FD0FF), MAGIE("✧", 0xC9A8FF);

        final String sign;
        final int color;

        RollTheme(String sign, int color) {
            this.sign = sign;
            this.color = color;
        }

        String key() {
            return "rp.arcanes_oublies.roll_theme." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static void roll(ServerPlayer p, int count, int sides, int range) {
        roll(p, count, sides, range, null);
    }

    /** A roll, on {@code theme} if there is one (its sign, colour and name in the line), else a plain one. */
    public static void roll(ServerPlayer p, int count, int sides, int range, @javax.annotation.Nullable RollTheme theme) {
        int total = 0;
        StringBuilder each = new StringBuilder();
        for (int i = 0; i < count; i++) {
            int r = 1 + p.getRandom().nextInt(sides);
            total += r;
            if (count > 1) {
                each.append(i == 0 ? "" : " + ").append(r);
            }
        }
        String what = count == 1 ? Component.translatable("rp.arcanes_oublies.rolls_one", sides).getString()
                : Component.translatable("rp.arcanes_oublies.rolls_many", count, sides).getString();
        int color = theme == null ? ROLL : theme.color;
        String sign = theme == null ? "⚄" : theme.sign;
        MutableComponent line = Component.empty().append(colored(sign + " ", color));
        if (theme != null) {
            line.append(colored("[" + Component.translatable(theme.key()).getString() + "] ", color).withStyle(ChatFormatting.BOLD));
        }
        line.append(nameOf(p, color))
                .append(colored(" " + what + " ", 0xD8C8A0))
                .append(colored(String.valueOf(total), color).withStyle(ChatFormatting.BOLD))
                .append(colored(count > 1 ? "  (" + each + ")" : "", 0x8A8070));
        String bubble = sign + " " + (theme == null ? "" : Component.translatable(theme.key()).getString() + " · ")
                + (count == 1 ? Component.translatable("rp.arcanes_oublies.die_one", sides).getString()
                : Component.translatable("rp.arcanes_oublies.die_many", count, sides).getString()) + " " + total;
        tell(p, range(range, RpConfig.ACTION_RANGE, 20), line, 0, null, bubble, color);
    }

    public static void attempt(ServerPlayer p, String text) {
        attempt(p, text, 0);
    }

    public static void attempt(ServerPlayer p, String text, int range) {
        boolean ok = p.getRandom().nextBoolean();
        String verdict = Component.translatable(ok ? "rp.arcanes_oublies.success" : "rp.arcanes_oublies.failure").getString();
        Component line = Component.empty().append(colored("⚖ ", ok ? TRY_OK : TRY_KO)).append(nameOf(p, ME))
                .append(colored(" " + Component.translatable("rp.arcanes_oublies.tries").getString() + " " + text + " — ", ME).withStyle(ChatFormatting.ITALIC))
                .append(colored(verdict, ok ? TRY_OK : TRY_KO).withStyle(ChatFormatting.BOLD));
        tell(p, range(range, RpConfig.ACTION_RANGE, 20), line, 0, null, "* " + text + " — " + verdict, ok ? TRY_OK : TRY_KO);
    }

    public static void whisper(ServerPlayer p, String text) {
        whisper(p, text, 0);
    }

    public static void whisper(ServerPlayer p, String text, int range) {
        int r = range(range, RpConfig.WHISPER_RANGE, 4);
        Component line = Component.empty().append(nameOf(p, WHISPER))
                .append(colored(" " + Component.translatable("rp.arcanes_oublies.whispers").getString() + " ", 0x7A8490))
                .append(colored("« " + text + " »", WHISPER).withStyle(ChatFormatting.ITALIC));
        Component far = Component.empty().append(colored(name(p), WHISPER)).append(colored(" " + Component.translatable("rp.arcanes_oublies.whispers_something").getString(),
                0x7A8490).withStyle(ChatFormatting.ITALIC));
        tell(p, r, line, r * 3, far, null, WHISPER);
    }

    public static void shout(ServerPlayer p, String text) {
        shout(p, text, 0);
    }

    public static void shout(ServerPlayer p, String text, int range) {
        Component line = Component.empty().append(nameOf(p, 0xFF9A7A)).append(colored(" " + Component.translatable("rp.arcanes_oublies.shouts").getString() + " ", 0xB89080))
                .append(colored("« " + text + " ! »", SHOUT).withStyle(ChatFormatting.BOLD));
        tell(p, range(range, RpConfig.SHOUT_RANGE, 48), line, 0, null, "« " + text + " ! »", 0xFFB09A);
    }

    /** Out of character: everyone (or those within {@code range}, if given), under the account's name (and marked as such). */
    public static void ooc(ServerPlayer p, String text) {
        ooc(p, text, 0);
    }

    public static void ooc(ServerPlayer p, String text, int range) {
        String tag = Component.translatable(range > 0 ? "rp.arcanes_oublies.hrp_local" : "rp.arcanes_oublies.hrp_global").getString();
        Component line = Component.empty().append(colored(tag + " ", range > 0 ? 0x7A8A78 : 0x6A6A78)).append(colored(p.getGameProfile().getName(), 0x9A9AA8))
                .append(colored(" : " + text, 0x9A9AA8));
        for (ServerPlayer o : p.server.getPlayerList().getPlayers()) {
            if (range <= 0 || o == p || o.level() == p.level() && o.distanceTo(p) <= range) {
                o.sendSystemMessage(line);
            }
        }
    }

    /** Out of character around the one who writes (/local): within the server's local range. */
    public static void local(ServerPlayer p, String text) {
        ooc(p, text, RpConfig.get(RpConfig.LOCAL_RANGE, 25));
    }

    // ---------------------------------------------------------------- the plain chat

    /** On the player: whether their plain chat goes around them (/local) rather than to everyone (/global). */
    private static final String LOCAL_KEY = "arcanes_chat_local";

    /** Whether {@code p}'s plain chat is out of character around them only (after /local). */
    public static boolean chatsLocally(ServerPlayer p) {
        return p.getPersistentData().getBoolean(LOCAL_KEY);
    }

    /** Where {@code p}'s plain chat goes from now on: around them ({@code local}, /local) or to everyone (/global). */
    public static void setChatLocal(ServerPlayer p, boolean local) {
        if (local) {
            p.getPersistentData().putBoolean(LOCAL_KEY, true);
        } else {
            p.getPersistentData().remove(LOCAL_KEY);
        }
    }

    /**
     * A line written in the plain chat: out of character (to everyone, or around after /local), or speech in character
     * where the server keeps the chat as speech.
     */
    public static void chat(ServerPlayer p, String text) {
        if (RpConfig.get(RpConfig.CHAT_IS_SPEECH, false)) {
            say(p, text);
        } else if (chatsLocally(p)) {
            local(p, text);
        } else {
            ooc(p, text);
        }
    }

    // ---------------------------------------------------------------- names for the clients

    public static Map<UUID, String> names(MinecraftServer server) {
        Map<UUID, String> out = new HashMap<>();
        RpData.get(server).identities().forEach((k, v) -> {
            if (!v.full().isEmpty()) {
                out.put(k, v.full());
            }
        });
        return out;
    }

    public static void syncName(ServerPlayer p) {
        Map<UUID, String> one = new HashMap<>();
        one.put(p.getUUID(), name(p));
        PacketDistributor.sendToAllPlayers(new RpNet.Names(one, false));
        p.refreshDisplayName();
        p.refreshTabListName();
    }
}
