package com.waylays.arcanes.umbra;

import com.waylays.arcanes.rp.OpCommands;
import net.minecraft.world.effect.MobEffectInstance;
import com.waylays.arcanes.registry.ModEffects;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.registry.ModSchools;
import io.redspace.ironsspellbooks.api.events.SpellPreCastEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Collection;
import java.util.List;

/**
 * Whom the void answers to: the staff, and those they name (for an event, for a character there is only one of). It is far too
 * strong for anyone else, who can neither make its scrolls, nor find them, nor cast from one they were handed.
 * <p>
 * {@code /arcanes void donner <joueurs>}, {@code /arcanes void retirer <joueurs>}, {@code /arcanes void liste}: what is given stays through death.
 * {@code /arcanes void peur <joueurs> <secondes>}: they are afraid, with no one there.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class VoidBearers {
    private static final String KEY = "arcanes_oublies:void_bearer";

    private VoidBearers() {}

    /** Whether the void answers to {@code e} (a creature that casts it was made to). */
    public static boolean may(LivingEntity e) {
        return !(e instanceof Player p) || p.hasPermissions(2) || named(p) || p.getServer() != null && p.getServer().isSingleplayerOwner(p.getGameProfile());
    }

    private static boolean named(Player p) {
        return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean(KEY);
    }

    public static void name(Player p, boolean bearer) {
        CompoundTag kept = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (bearer) {
            kept.putBoolean(KEY, true);
        } else {
            kept.remove(KEY);
        }
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
    }

    @SubscribeEvent
    public static void onCast(SpellPreCastEvent event) {
        if (event.getSchoolType() == ModSchools.UMBRA.get() && !event.getEntity().level().isClientSide && !may(event.getEntity())) {
            event.setCanceled(true);
            event.getEntity().displayClientMessage(Component.translatable("rp.arcanes_oublies.void.silent").withStyle(ChatFormatting.DARK_GRAY), true);
        }
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        OpCommands.op(event.getDispatcher(), Commands.literal("void").requires(s -> s.hasPermission(2))
                .then(Commands.literal("donner").then(Commands.argument("joueurs", EntityArgument.players()).executes(c -> name(c.getSource(), EntityArgument.getPlayers(c, "joueurs"), true))))
                .then(Commands.literal("retirer").then(Commands.argument("joueurs", EntityArgument.players()).executes(c -> name(c.getSource(), EntityArgument.getPlayers(c, "joueurs"), false))))
                .then(Commands.literal("peur").then(Commands.argument("joueurs", EntityArgument.players()).then(Commands.argument("secondes", IntegerArgumentType.integer(0, 3600))
                        .executes(c -> scare(c.getSource(), EntityArgument.getPlayers(c, "joueurs"), IntegerArgumentType.getInteger(c, "secondes"))))))
                .then(Commands.literal("liste").executes(c -> list(c.getSource()))));
    }

    private static int name(CommandSourceStack source, Collection<ServerPlayer> players, boolean bearer) {
        for (ServerPlayer p : players) {
            name(p, bearer);
            source.sendSuccess(() -> Component.translatable("rp.arcanes_oublies.void." + (bearer ? "given" : "taken"), p.getDisplayName()), true);
            p.sendSystemMessage(Component.translatable("rp.arcanes_oublies.void." + (bearer ? "answers" : "leaves")).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        }
        return players.size();
    }

    private static int scare(CommandSourceStack source, Collection<ServerPlayer> players, int seconds) {
        for (ServerPlayer p : players) {
            p.removeEffect(ModEffects.DREAD);
            if (seconds > 0) {
                p.addEffect(new MobEffectInstance(ModEffects.DREAD, seconds * 20, 0, false, false, false));
            }
        }
        source.sendSuccess(() -> Component.translatable("rp.arcanes_oublies.void." + (seconds > 0 ? "scared" : "calm"), players.size(), seconds), true);
        return players.size();
    }

    private static int list(CommandSourceStack source) {
        List<ServerPlayer> all = source.getServer().getPlayerList().getPlayers().stream().filter(VoidBearers::named).toList();
        if (all.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("rp.arcanes_oublies.void.none"), false);
        }
        for (ServerPlayer p : all) {
            source.sendSuccess(() -> Component.literal("- ").append(p.getDisplayName()), false);
        }
        return all.size();
    }
}
