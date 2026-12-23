package com.waylays.arcanes.rp.bracer;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.registry.ModItems;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * The staff's bracer at work: a right click with nothing in hand opens it, its light unfolds over the forearm. Whether it is open is written on the worn thing itself, so
 * that all who see its bearer know. What its panes do goes through the game's own commands: the server looks at who asks, as always.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class Bracer {
    private static final String SINCE = "OpenSince";

    private Bracer() {}

    /** The bracer {@code e} wears (empty: none). */
    public static ItemStack worn(LivingEntity e) {
        return CuriosApi.getCuriosInventory(e).flatMap(h -> h.findFirstCurio(ModItems.OVERSEER_BRACER.get())).map(r -> r.stack()).orElse(ItemStack.EMPTY);
    }

    /** Since when it is open (game time); less than 0: it is shut. */
    public static long since(ItemStack bracer) {
        CustomData data = bracer.get(DataComponents.CUSTOM_DATA);
        CompoundTag t = data == null ? null : data.copyTag();
        return t == null || !t.contains(SINCE) ? -1 : t.getLong(SINCE);
    }

    /** Opens or shuts the one {@code p} wears; false if they may not, or wear none. */
    public static boolean open(ServerPlayer p, boolean open) {
        ItemStack bracer = worn(p);
        if (bracer.isEmpty() || open && !BracerItem.staff(p)) {
            return false;
        }
        if (open) {
            CompoundTag t = new CompoundTag();
            t.putLong(SINCE, p.level().getGameTime());
            bracer.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        } else {
            bracer.remove(DataComponents.CUSTOM_DATA);
        }
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), open ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, .35f, 1.9f);
        return true;
    }

    /** Both ways: the bearer asks for it to open or shut; the server says it is open. */
    public record Turn(boolean open) implements CustomPacketPayload {
        public static final Type<Turn> TYPE = new Type<>(ArcanesOublies.id("bracer"));
        public static final StreamCodec<ByteBuf, Turn> CODEC = ByteBufCodecs.BOOL.map(Turn::new, Turn::open);

        @Override
        public Type<Turn> type() {
            return TYPE;
        }
    }

    @EventBusSubscriber(modid = ArcanesOublies.MODID, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {}

        @SubscribeEvent
        public static void packets(RegisterPayloadHandlersEvent event) {
            event.registrar("1").playBidirectional(Turn.TYPE, Turn.CODEC, (m, c) -> c.enqueueWork(() -> {
                if (c.player() instanceof ServerPlayer p) {
                    if (open(p, m.open) && m.open) {
                        PacketDistributor.sendToPlayer(p, new Turn(true));
                    } else if (m.open) {
                        p.displayClientMessage(Component.translatable("rp.arcanes_oublies.bracer.refused"), true);
                    }
                } else if (m.open) {
                    com.waylays.arcanes.rp.holo.client.BracerClient.opened();
                }
            }));
        }
    }

    /** Not left open by one who comes back. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        ItemStack bracer = worn(event.getEntity());
        if (!event.getEntity().level().isClientSide && since(bracer) >= 0) {
            bracer.remove(DataComponents.CUSTOM_DATA);
        }
    }
}
