package com.waylays.arcanes.rp;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The role play in the game: the plain chat is out of character (HRP), to everyone or around the one who writes; the
 * character's name is the player's name everywhere (over the head, in the list); a player coming near someone who
 * hides from them is kept from seeing them.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class RpEvents {
    private RpEvents() {}

    /**
     * The plain chat: out of character (HRP), to everyone or, after /local, around the one who writes; in character,
     * /me, /chuchoter, /crier (or the plain chat itself, where the server keeps it as speech).
     */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onChat(ServerChatEvent event) {
        event.setCanceled(true);
        String text = event.getRawText().strip();
        if (!text.isEmpty()) {
            RpService.chat(event.getPlayer(), text.length() > 256 ? text.substring(0, 256) : text);
        }
    }

    @SubscribeEvent
    public static void onNameFormat(PlayerEvent.NameFormat event) {
        if (event.getEntity() instanceof ServerPlayer p && RpService.named(p)) {
            event.setDisplayname(Component.literal(RpService.name(p)));
        }
    }

    @SubscribeEvent
    public static void onTabName(PlayerEvent.TabListNameFormat event) {
        if (event.getEntity() instanceof ServerPlayer p && RpService.named(p)) {
            event.setDisplayName(Component.literal(RpService.name(p)));
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer viewer && event.getTarget() instanceof ServerPlayer target) {
            RpVisibility.startedTracking(viewer, target);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) {
            return;
        }
        PacketDistributor.sendToPlayer(p, new RpNet.Names(RpService.names(p.server), true));
        RpNameplates.joined(p);
        if (RpService.named(p)) {
            RpService.syncName(p);
        } else {
            p.sendSystemMessage(Component.translatable("rp.arcanes_oublies.choose_name").withStyle(ChatFormatting.GOLD));
        }
        if (RpVisibility.hidden(p)) {
            p.sendSystemMessage(Component.translatable("rp.arcanes_oublies.still_hidden").withStyle(ChatFormatting.DARK_PURPLE));
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        RpVisibility.forget(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        RpCommands.register(event.getDispatcher());
        com.waylays.arcanes.rp.horror.HorrorCommands.register(event.getDispatcher());
        com.waylays.arcanes.rp.screen.ScreenFilter.command(event.getDispatcher());
        com.waylays.arcanes.rp.warp.Warps.register(event.getDispatcher());
        com.waylays.arcanes.rp.warp.Back.register(event.getDispatcher());
        com.waylays.arcanes.rp.admin.AdminCommands.register(event.getDispatcher());
        com.waylays.arcanes.rp.sheet.Fiches.register(event.getDispatcher());
        com.waylays.arcanes.rp.medical.Consequences.register(event.getDispatcher());
        com.waylays.arcanes.rp.incursion.Incursion.register(event.getDispatcher());
    }
}
