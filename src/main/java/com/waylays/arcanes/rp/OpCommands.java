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
 * The game masters' commands, all under one word: {@code /arcanes horreur ...}, {@code /arcanes ecran ...}. What the
 * players themselves type to play (/me, /chuchoter, /fiche...) stays as it is.
 */
public final class OpCommands {
    public static final String ROOT = "arcanes";
    private static final Set<String> NAMES = ConcurrentHashMap.newKeySet();

    private OpCommands() {}

    /** Registers {@code command} as {@code /arcanes <command>}. */
    public static LiteralCommandNode<CommandSourceStack> op(CommandDispatcher<CommandSourceStack> d, LiteralArgumentBuilder<CommandSourceStack> command) {
        NAMES.add(command.getLiteral());
        LiteralCommandNode<CommandSourceStack> node = command.build();
        d.register(Commands.literal(ROOT).then(node));
        return node;
    }

    /**
     * {@code command} as it is typed now: a hologram or a trigger set up before the commands moved under /arcanes still
     * says "ecran ..."; left alone if it is another mod's command.
     */
    public static String current(MinecraftServer server, String command) {
        String c = command.startsWith("/") ? command.substring(1) : command;
        int space = c.indexOf(' ');
        String first = space < 0 ? c : c.substring(0, space);
        CommandNode<CommandSourceStack> root = server.getCommands().getDispatcher().getRoot();
        return NAMES.contains(first) && root.getChild(first) == null ? ROOT + " " + c : c;
    }
}
