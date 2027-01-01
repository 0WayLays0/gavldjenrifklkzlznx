package com.waylays.arcanes.rp;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.MinecraftServer;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The game masters' commands, all but those used the most ({@link #ALONE}) under one word: {@code /arcanes horreur ...}, {@code /arcanes ecran ...}. What the
 * players themselves type to play (/me, /chuchoter, /fiche...) stays as it is.
 */
public final class OpCommands {
    public static final String ROOT = "arcanes";
    private static final Set<String> NAMES = ConcurrentHashMap.newKeySet();

    private OpCommands() {}

    /** Those typed on their own, without /arcanes before them: the ones used all the time in play. */
    private static final Set<String> ALONE = Set.of("warp", "warplist", "setwarp", "vitesse", "hp", "ec", "invsee", "ficheedit", "narration", "narrationalone", "narrationchat",
            "narrationchatalone", "setcons\u00E9quence", "setconsequence", "setitemcons\u00E9quence", "setitemconsequence", "seteffetcons\u00E9quence", "seteffetconsequence");

    /** Registers {@code command} as {@code /arcanes <command>}, or as {@code /<command>} if it is one of {@link #ALONE}. */
    public static LiteralCommandNode<CommandSourceStack> op(CommandDispatcher<CommandSourceStack> d, LiteralArgumentBuilder<CommandSourceStack> command) {
        if (ALONE.contains(command.getLiteral())) {
            return d.register(command);
        }
        NAMES.add(command.getLiteral());
        LiteralCommandNode<CommandSourceStack> node = command.build();
        d.register(Commands.literal(ROOT).then(node));
        return node;
    }

    /**
     * {@code command} as it is typed now: a hologram or a trigger set up before the commands moved under /arcanes still says "ecran ...", one set up while all of them
     * were there "arcanes warp ..."; left alone if it is another mod's command.
     */
    public static String current(MinecraftServer server, String command) {
        String c = command.startsWith("/") ? command.substring(1) : command;
        if (c.startsWith(ROOT + " ") && ALONE.contains(first(c.substring(ROOT.length() + 1)))) {
            return c.substring(ROOT.length() + 1);
        }
        CommandNode<CommandSourceStack> root = server.getCommands().getDispatcher().getRoot();
        return NAMES.contains(first(c)) && root.getChild(first(c)) == null ? ROOT + " " + c : c;
    }

    /** Whether {@code name} is typed without /arcanes. */
    public static boolean alone(String name) {
        return ALONE.contains(name);
    }

    private static String first(String c) {
        int space = c.indexOf(' ');
        return space < 0 ? c : c.substring(0, space);
    }
}
