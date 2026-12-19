package com.waylays.arcanes.spells.arithmancy;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.registry.ModItems;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * Arithmancy's operator: what its spells' structure is, changed by a key (R by default) while the Codex of Arithmancy is
 * equipped (or held): multiplied (more of them, dearer), divided (many small ones spread wider, cheaper), rooted (one,
 * small and concentrated, far stronger). Without the codex (or from a scroll) the spells are cast as they are, with none.
 * Kept with the player (back to multiplied after a death).
 */
public enum Operator {
    NONE("", 1f),
    MUL("×", 1.8f),
    DIV("÷", .6f),
    ROOT("√", 1.25f);

    private static final String KEY = ArcanesOublies.MODID + ":arithmancy_operator";
    public final String symbol;
    /** How much its spells' mana is multiplied by. */
    public final float mana;

    Operator(String symbol, float mana) {
        this.symbol = symbol;
        this.mana = mana;
    }

    /** The one after it, as the key steps them round (× → ÷ → √ → ×). */
    public Operator next() {
        return switch (this) {
            case MUL -> DIV;
            case DIV -> ROOT;
            default -> MUL;
        };
    }

    public static Operator of(int id) {
        Operator[] all = values();
        return id >= 0 && id < all.length ? all[id] : NONE;
    }

    public Component label() {
        return Component.translatable("gui.arcanes_oublies.arithmancy.operator." + name().toLowerCase(java.util.Locale.ROOT));
    }

    /** Whether {@code e} has the Codex of Arithmancy equipped (in the spellbook's slot) or in a hand. */
    public static boolean hasCodex(LivingEntity e) {
        Item codex = ModItems.ARITHMANCY_CODEX.get();
        if (e.getMainHandItem().is(codex) || e.getOffhandItem().is(codex)) {
            return true;
        }
        return CuriosApi.getCuriosInventory(e).map(h -> h.isEquipped(codex)).orElse(false);
    }

    /** The operator {@code e} has chosen (multiplied until they choose), whether or not they have the codex now. */
    public static Operator chosen(LivingEntity e) {
        int id = e.getPersistentData().getInt(KEY);
        return id == 0 ? MUL : of(id);
    }

    /** The operator {@code caster}'s Arithmancy is cast with now: their chosen one if they have the codex, else none. */
    public static Operator active(LivingEntity caster) {
        return caster instanceof Player && hasCodex(caster) ? chosen(caster) : NONE;
    }

    public static void choose(ServerPlayer p, Operator op) {
        if (op == NONE || !hasCodex(p)) {
            // Without the codex the operator cannot be changed
            PacketDistributor.sendToPlayer(p, new Sync(chosen(p).ordinal(), false));
            return;
        }
        p.getPersistentData().putInt(KEY, op.ordinal());
        PacketDistributor.sendToPlayer(p, new Sync(op.ordinal(), true));
    }

    // ---------------------------------------------------------------- packets

    /** From the client: the operator the key stepped to. */
    public record Choose(int op) implements CustomPacketPayload {
        public static final Type<Choose> TYPE = new Type<>(ArcanesOublies.id("arithmancy_choose"));
        public static final StreamCodec<FriendlyByteBuf, Choose> CODEC = CustomPacketPayload.codec((c, b) -> b.writeVarInt(c.op),
                b -> new Choose(b.readVarInt()));

        static void handle(Choose c, IPayloadContext ctx) {
            ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer p) {
                    choose(p, of(c.op));
                }
            });
        }

        @Override
        public Type<Choose> type() {
            return TYPE;
        }
    }

    /** To the client: the operator kept for them (and whether it has just been changed). */
    public record Sync(int op, boolean changed) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(ArcanesOublies.id("arithmancy_sync"));
        public static final StreamCodec<FriendlyByteBuf, Sync> CODEC = CustomPacketPayload.codec((s, b) -> {
            b.writeVarInt(s.op);
            b.writeBoolean(s.changed);
        }, b -> new Sync(b.readVarInt(), b.readBoolean()));

        static void handle(Sync s, IPayloadContext ctx) {
            ctx.enqueueWork(() -> com.waylays.arcanes.client.ArithmancyClient.sync(of(s.op), s.changed));
        }

        @Override
        public Type<Sync> type() {
            return TYPE;
        }
    }

    /** Tells a player which operator is kept for them (on arriving, after a respawn). */
    public static void sync(ServerPlayer p) {
        PacketDistributor.sendToPlayer(p, new Sync(chosen(p).ordinal(), false));
    }

    public static void register(PayloadRegistrar r) {
        r.playToServer(Choose.TYPE, Choose.CODEC, Choose::handle);
        r.playToClient(Sync.TYPE, Sync.CODEC, Sync::handle);
    }
}
