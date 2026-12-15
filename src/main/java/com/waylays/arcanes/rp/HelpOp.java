package com.waylays.arcanes.rp;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * /helpop: a player calls the staff for help, out of character. Every operator on line gets the message (the
 * character's name and the account's, where the player stands), with a soft bell; clicking the name puts a /tp to
 * them in the chat bar. The call is written in the server's log too. A player can call once every
 * {@link #COOLDOWN_SECONDS} seconds.
 */
public final class HelpOp {
    /** How long a player waits between two calls. */
    public static final int COOLDOWN_SECONDS = 20;
    private static final int COLOR = 0xFF9F43;
    private static final Map<UUID, Long> LAST = new HashMap<>();

    private HelpOp() {}

    public static int send(ServerPlayer p, String text) {
        if (text.isEmpty()) {
            return 0;
        }
        long now = p.server.overworld().getGameTime();
        Long last = LAST.get(p.getUUID());
        if (last != null && now - last < COOLDOWN_SECONDS * 20L) {
            long wait = (COOLDOWN_SECONDS * 20L - (now - last) + 19) / 20;
            p.sendSystemMessage(Component.translatable("rp.arcanes_oublies.helpop.wait", wait).withStyle(ChatFormatting.GRAY));
            return 0;
        }
        LAST.put(p.getUUID(), now);
        String account = p.getGameProfile().getName();
        MutableComponent who = Component.literal(RpService.name(p) + " (" + account + ")").withStyle(Style.EMPTY
                .withColor(TextColor.fromRgb(COLOR)).withBold(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/tp " + account))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable("rp.arcanes_oublies.helpop.hover",
                        p.blockPosition().getX(), p.blockPosition().getY(), p.blockPosition().getZ(), p.level().dimension().location().toString()))));
        Component line = Component.empty()
                .append(Component.literal("[HelpOp] ").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(COLOR))))
                .append(who)
                .append(Component.literal(" : " + text).withStyle(ChatFormatting.WHITE));
        int staff = 0;
        for (ServerPlayer gm : p.server.getPlayerList().getPlayers()) {
            if (gm.hasPermissions(2)) {
                gm.sendSystemMessage(line);
                gm.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.MASTER, .6f, 1.4f);
                staff++;
            }
        }
        ArcanesOublies.LOGGER.info("[HelpOp] {} ({}) at {}: {}", RpService.name(p), account, p.blockPosition().toShortString(), text);
        if (!p.hasPermissions(2)) {
            p.sendSystemMessage(Component.translatable(staff > 0 ? "rp.arcanes_oublies.helpop.sent" : "rp.arcanes_oublies.helpop.nobody")
                    .withStyle(ChatFormatting.GRAY));
        }
        return 1;
    }
}
