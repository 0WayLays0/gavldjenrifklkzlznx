package com.waylays.arcanes.network;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.book.OrigamiDragon;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** What whoever flies the Origami Dragon has it do: breathe, for as long as they hold the button. (Where it goes is the game's own vehicle packet.) */
public final class DragonPackets {
    private DragonPackets() {}

    public record Breath(boolean on) implements CustomPacketPayload {
        public static final Type<Breath> TYPE = new Type<>(ArcanesOublies.id("dragon_breath"));
        public static final StreamCodec<ByteBuf, Breath> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Breath::on, Breath::new);

        @Override
        public Type<Breath> type() {
            return TYPE;
        }
    }

    static void register(PayloadRegistrar registrar) {
        registrar.playToServer(Breath.TYPE, Breath.CODEC, (packet, context) -> {
            if (context.player().getVehicle() instanceof OrigamiDragon dragon && dragon.getControllingPassenger() == context.player()) {
                dragon.tell(packet.on);
            }
        });
    }
}
