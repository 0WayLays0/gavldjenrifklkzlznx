package com.waylays.arcanes.rp.medical;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.metier.MetierDefs;
import com.waylays.arcanes.metier.MetierNet;
import com.waylays.arcanes.metier.MetierService;
import com.waylays.arcanes.registry.ModItems;
import com.waylays.arcanes.rp.RpService;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Care given with the needle and the bandage: a left click with it in hand for one's own wound, a right click on a player
 * for theirs. It opens a minigame (sewing the wound shut, winding the bandage) on the healer's side, run by the trades'
 * sessions ({@link MetierService}); done well enough, it heals one consequence the item heals ({@code
 * /arcanes setitemconséquence}) and uses the item up; failed, nothing is healed and the item is kept.
 */
public final class Care {
    /** The sessions' trade id: no trade of the game masters' file can have it. */
    public static final String ID = "#soin";
    /** How far the healer may be from who they treat, from start to end (blocks). */
    static final double REACH = 6;
    /** The scores under which it fails, and from which it is done perfectly. */
    static final float FAIL_BELOW = .35f, PERFECT_AT = .85f;

    /** Who each healer is treating. */
    private static final Map<UUID, ServerPlayer> PATIENTS = new HashMap<>();
    /** The ticks at which a minigame was last opened for each healer (the right click that opened it asks for nothing else). */
    private static final Map<UUID, Integer> OPENED = new HashMap<>();

    private Care() {}

    /** Whether {@code stack} is worked with in a minigame. */
    public static boolean handles(ItemStack stack) {
        return game(stack) != null;
    }

    private static MetierDefs.Game game(ItemStack stack) {
        return stack.is(ModItems.NEEDLE.get()) ? MetierDefs.Game.SEW : stack.is(ModItems.BANDAGE.get()) ? MetierDefs.Game.BANDAGE : null;
    }

    /** {@code healer} sets to work on {@code patient} with what they hold; whether the minigame opened. */
    public static boolean start(ServerPlayer healer, ServerPlayer patient) {
        ItemStack held = healer.getMainHandItem();
        MetierDefs.Game game = game(held);
        if (game == null || healer.isSpectator() || !healer.isAlive() || !patient.isAlive() || MetierService.sessionOf(healer) >= 0
                || healer.level() != patient.level() || healer.distanceToSqr(patient) > REACH * REACH) {
            return false;
        }
        boolean self = healer == patient;
        Consequences.Entry wound = Consequences.healable(Consequences.data(healer.server), patient.getUUID(), held);
        if (wound == null) {
            String key = "rp.arcanes_oublies.care.nothing_" + (game == MetierDefs.Game.SEW ? "sew" : "bandage") + (self ? "" : "_other");
            healer.displayClientMessage((self ? Component.translatable(key) : Component.translatable(key, RpService.name(patient)))
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
            return false;
        }
        PATIENTS.put(healer.getUUID(), patient);
        OPENED.put(healer.getUUID(), healer.server.getTickCount());
        String title = Component.translatable(Consequences.Kind.of(wound.kind()).key()).getString();
        String of = self ? Component.translatable("rp.arcanes_oublies.care.self").getString() : RpService.name(patient);
        MetierService.beginCare(healer, patient, game, held, clip(title), clip(of), PERFECT_AT, FAIL_BELOW);
        if (!self) {
            patient.displayClientMessage(Component.translatable("rp.arcanes_oublies.care.being_treated", RpService.name(healer))
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
        }
        return true;
    }

    private static String clip(String s) {
        return s.length() > 120 ? s.substring(0, 120) : s;
    }

    /** A right click on nobody with the needle or the bandage: how it is used (not when that click has just opened the minigame). */
    static void hint(ServerPlayer p, ItemStack held) {
        if (MetierService.sessionOf(p) >= 0 || p.server.getTickCount() - OPENED.getOrDefault(p.getUUID(), -100) < 5) {
            return;
        }
        p.displayClientMessage(Component.translatable("rp.arcanes_oublies.care.hint").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
    }

    /** Whoever {@code healer} is treating, if they are still there, near enough. */
    private static ServerPlayer patient(ServerPlayer healer) {
        ServerPlayer p = PATIENTS.get(healer.getUUID());
        // (gone if they left, or died: whoever comes back is another body)
        return p != null && !p.isRemoved() && p.isAlive() && p.level() == healer.level() && p.distanceToSqr(healer) <= (REACH + 2) * (REACH + 2) ? p : null;
    }

    /** The minigame's end. */
    public static void settle(ServerPlayer healer, int session, float score, boolean critical, boolean tooFast) {
        ServerPlayer patient = patient(healer);
        PATIENTS.remove(healer.getUUID());
        ItemStack held = healer.getMainHandItem();
        if (patient == null) {
            PacketDistributor.sendToPlayer(healer, new MetierNet.Stop(session, "rp.arcanes_oublies.care.gone"));
            return;
        }
        if (!handles(held) || Consequences.healable(Consequences.data(healer.server), patient.getUUID(), held) == null) {
            PacketDistributor.sendToPlayer(healer, new MetierNet.Stop(session, "rp.arcanes_oublies.care.changed"));
            return;
        }
        score = Math.max(0, Math.min(1, score));
        MetierDefs.Outcome outcome = critical || tooFast || score < FAIL_BELOW ? MetierDefs.Outcome.CRITICAL
                : score >= PERFECT_AT ? MetierDefs.Outcome.PERFECT : MetierDefs.Outcome.PARTIAL;
        if (outcome == MetierDefs.Outcome.CRITICAL) {
            healer.level().playSound(null, patient.blockPosition(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, .6f, 1.1f);
            Component line = Component.translatable("rp.arcanes_oublies.care.failed").withStyle(ChatFormatting.RED);
            healer.sendSystemMessage(line);
            if (patient != healer) {
                patient.sendSystemMessage(line);
            }
            // Botched, the bandage is kept; the needle has served all the same
            if (held.isDamageableItem()) {
                Consequences.use(healer, held);
            }
        } else if (Consequences.heal(patient, healer, held)) {
            Consequences.use(healer, held);
        }
        PacketDistributor.sendToPlayer(healer, new MetierNet.Outcome(session, outcome.ordinal(), List.of(), 0));
    }

    /** {@code healer} has left, or stopped: nobody is being treated by them any more. */
    public static void forget(UUID healer) {
        PATIENTS.remove(healer);
        OPENED.remove(healer);
    }

    /** From the client: a left click with the needle or the bandage in hand, to treat oneself. */
    public record Self() implements CustomPacketPayload {
        public static final Type<Self> TYPE = new Type<>(ArcanesOublies.id("rp_care_self"));
        public static final StreamCodec<FriendlyByteBuf, Self> CODEC = StreamCodec.unit(new Self());

        @Override
        public Type<Self> type() {
            return TYPE;
        }
    }
}
