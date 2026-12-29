package com.waylays.arcanes.rp.admin;

import com.waylays.arcanes.rp.OpCommands;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.waylays.arcanes.rp.RpConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;

import java.util.Collection;
import java.util.List;

/**
 * Game masters' tools: /arcanes invsee (a player's inventory, to look into, take from and put into), /arcanes repair (the item in
 * hand's durability, back to full or to a given value), /arcanes ec (one's ender chest anywhere, or another player's) and
 * /arcanes vitessefly (how fast one flies, oneself or other players).
 */
public final class AdminCommands {
    private AdminCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        OpCommands.op(d, Commands.literal("invsee").requires(s -> s.hasPermission(RpConfig.get(RpConfig.INVSEE_PERMISSION, 2)))
                .then(Commands.argument("joueur", EntityArgument.player()).executes(AdminCommands::invsee)));
        OpCommands.op(d, Commands.literal("repair").requires(s -> s.hasPermission(RpConfig.get(RpConfig.REPAIR_PERMISSION, 2)))
                .then(Commands.literal("full").executes(c -> repair(c, -1)))
                .then(Commands.argument("durabilite", IntegerArgumentType.integer(1)).executes(c -> repair(c, IntegerArgumentType.getInteger(c, "durabilite")))));
        OpCommands.op(d, Commands.literal("ec").requires(s -> s.hasPermission(RpConfig.get(RpConfig.EC_PERMISSION, 2)))
                .executes(c -> enderChest(c, c.getSource().getPlayerOrException()))
                .then(Commands.argument("joueur", EntityArgument.player()).requires(s -> s.hasPermission(RpConfig.get(RpConfig.EC_OTHERS_PERMISSION, 2)))
                        .executes(c -> enderChest(c, EntityArgument.getPlayer(c, "joueur")))));
        OpCommands.op(d, Commands.literal("vitessefly").requires(s -> s.hasPermission(RpConfig.get(RpConfig.FLY_SPEED_PERMISSION, 2)))
                .then(Commands.literal("normale").executes(c -> flySpeed(c, List.of(c.getSource().getPlayerOrException()), 1)))
                .then(Commands.argument("fois", FloatArgumentType.floatArg(0, 10))
                        .executes(c -> flySpeed(c, List.of(c.getSource().getPlayerOrException()), FloatArgumentType.getFloat(c, "fois"))))
                .then(Commands.argument("joueurs", EntityArgument.players()).requires(s -> s.hasPermission(2))
                        .then(Commands.literal("normale").executes(c -> flySpeed(c, EntityArgument.getPlayers(c, "joueurs"), 1)))
                        .then(Commands.argument("fois", FloatArgumentType.floatArg(0, 10))
                                .executes(c -> flySpeed(c, EntityArgument.getPlayers(c, "joueurs"), FloatArgumentType.getFloat(c, "fois"))))));
    }

    /** {@code owner}'s ender chest opened for whoever typed the command (their own, or another player's for the staff). */
    private static int enderChest(CommandContext<CommandSourceStack> c, ServerPlayer owner) throws CommandSyntaxException {
        ServerPlayer me = c.getSource().getPlayerOrException();
        Component title = owner == me ? Component.translatable("container.enderchest")
                : Component.translatable("rp.arcanes_oublies.ec.title", owner.getGameProfile().getName());
        me.openMenu(new SimpleMenuProvider((id, inventory, player) -> ChestMenu.threeRows(id, inventory, owner.getEnderChestInventory()), title));
        return 1;
    }

    /** How fast {@code who} fly: {@code times} the usual speed (it gives no flight, only its speed). */
    private static int flySpeed(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> who, float times) {
        for (ServerPlayer p : who) {
            setFlySpeed(p, times);
            c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.fly_speed", p.getGameProfile().getName(), String.format("%.2f", times))
                    .withStyle(ChatFormatting.GRAY), true);
        }
        return who.size();
    }

    /** The usual flying speed of a player. */
    public static final float FLY_SPEED = .05f;

    public static void setFlySpeed(ServerPlayer p, float times) {
        p.getAbilities().setFlyingSpeed(FLY_SPEED * Math.max(0, times));
        p.onUpdateAbilities();
    }

    private static int invsee(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer me = c.getSource().getPlayerOrException();
        ServerPlayer target = EntityArgument.getPlayer(c, "joueur");
        if (target == me) {
            c.getSource().sendFailure(Component.translatable("rp.arcanes_oublies.invsee.self"));
            return 0;
        }
        InvseeMenu.Box box = new InvseeMenu.Box(target);
        me.openMenu(new SimpleMenuProvider((id, inventory, player) -> new InvseeMenu(id, inventory, box),
                Component.translatable("rp.arcanes_oublies.invsee.title", target.getGameProfile().getName())));
        return 1;
    }

    /** {@code value}: the durability left to set (from 1 to the item's most), or -1 for full. */
    private static int repair(CommandContext<CommandSourceStack> c, int value) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        ItemStack stack = p.getMainHandItem();
        if (stack.isEmpty() || !stack.isDamageableItem()) {
            c.getSource().sendFailure(Component.translatable("rp.arcanes_oublies.repair.none"));
            return 0;
        }
        int max = stack.getMaxDamage();
        if (value > max) {
            c.getSource().sendFailure(Component.translatable("rp.arcanes_oublies.repair.range", max));
            return 0;
        }
        int left = value < 0 ? max : value;
        stack.setDamageValue(max - left);
        c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.repair.done", stack.getHoverName(), left, max)
                .withStyle(ChatFormatting.GRAY), false);
        return 1;
    }
}
