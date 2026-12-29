package com.waylays.arcanes.entity.creature;

import com.waylays.arcanes.rp.OpCommands;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.context.CommandContext;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.registry.ModEntities;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * /arcanes creature (game masters): opens the creature editor, with every creature that can be changed (the addon's, the game's,
 * every mod's) and the profiles set; the editor sends back one creature's new profile (an empty one gives it back its own design), which the
 * server saves and applies to every creature of that kind at once.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class CreatureNet {
    private static final int MAX_JSON = 1 << 20;

    private CreatureNet() {}

    /** The addon's own creatures (with their moves, spells and animations), first in the editor's list. */
    public static List<EntityType<?>> own() {
        return List.of(ModEntities.UMBRELIN_FIGHTER.get(), ModEntities.UMBRELIN_PROTECTOR.get(), ModEntities.OZMEK.get(), ModEntities.GOBLIN.get());
    }

    @Nullable
    private static List<EntityType<?>> kinds;

    /**
     * The kinds the editor lists, in order: the addon's own creatures, then every other living creature of the game
     * and of every mod (the game's first, then by mod), players and armour stands left out.
     */
    public static List<EntityType<?>> kinds() {
        if (kinds == null) {
            List<EntityType<?>> own = own();
            List<EntityType<?>> others = new ArrayList<>();
            for (EntityType<?> t : BuiltInRegistries.ENTITY_TYPE) {
                if (!own.contains(t) && t != EntityType.PLAYER && t != EntityType.ARMOR_STAND && living(t)) {
                    others.add(t);
                }
            }
            others.sort(java.util.Comparator.comparing((EntityType<?> t) -> !BuiltInRegistries.ENTITY_TYPE.getKey(t).getNamespace().equals("minecraft"))
                    .thenComparing(t -> BuiltInRegistries.ENTITY_TYPE.getKey(t).toString()));
            List<EntityType<?>> all = new ArrayList<>(own);
            all.addAll(others);
            kinds = List.copyOf(all);
        }
        return kinds;
    }

    /** Whether {@code t} is a living creature (it has the stats living creatures have). */
    private static boolean living(EntityType<?> t) {
        try {
            @SuppressWarnings("unchecked")
            EntityType<? extends net.minecraft.world.entity.LivingEntity> lt = (EntityType<? extends net.minecraft.world.entity.LivingEntity>) t;
            return net.minecraft.world.entity.ai.attributes.DefaultAttributes.hasSupplier(lt);
        } catch (RuntimeException e) {
            return false;
        }
    }

    public static boolean editable(ResourceLocation id) {
        EntityType<?> t = BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
        return t != null && kinds().contains(t);
    }

    public static void register(PayloadRegistrar registrar) {
        registrar.playToClient(Open.TYPE, Open.CODEC, Open::handle);
        registrar.playToClient(Saved.TYPE, Saved.CODEC, Saved::handle);
        registrar.playToServer(Save.TYPE, Save.CODEC, Save::handle);
    }

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> payload(String name) {
        return new CustomPacketPayload.Type<>(ArcanesOublies.id("creature_" + name));
    }

    // ---------------------------------------------------------------- /arcanes creature

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        OpCommands.op(event.getDispatcher(), Commands.literal("creature").requires(s -> s.hasPermission(2)).executes(CreatureNet::open));
        OpCommands.op(event.getDispatcher(), Commands.literal("créature").requires(s -> s.hasPermission(2)).executes(CreatureNet::open));
    }

    private static int open(CommandContext<CommandSourceStack> c) {
        ServerPlayer player = c.getSource().getPlayer();
        if (player == null) {
            c.getSource().sendFailure(Component.translatable("gui.arcanes_oublies.creature.players_only"));
            return 0;
        }
        PacketDistributor.sendToPlayer(player, Open.now());
        return 1;
    }

    // ---------------------------------------------------------------- packets

    /** Opens the editor: the kinds it lists and every profile set ({kind: profile}). */
    public record Open(List<String> kinds, String profiles) implements CustomPacketPayload {
        public static final Type<Open> TYPE = payload("open");
        public static final StreamCodec<FriendlyByteBuf, Open> CODEC = CustomPacketPayload.codec(Open::write, Open::new);

        Open(FriendlyByteBuf buf) {
            this(buf.readList(b -> b.readUtf(256)), buf.readUtf(MAX_JSON));
        }

        void write(FriendlyByteBuf buf) {
            buf.writeCollection(kinds, (b, s) -> b.writeUtf(s, 256));
            buf.writeUtf(profiles, MAX_JSON);
        }

        public static Open now() {
            List<String> ids = new ArrayList<>();
            JsonObject all = new JsonObject();
            for (EntityType<?> t : CreatureNet.kinds()) {
                ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(t);
                ids.add(id.toString());
                JsonObject p = CreatureProfiles.json(id);
                if (p.size() > 0) {
                    all.add(id.toString(), p);
                }
            }
            return new Open(ids, all.toString());
        }

        @Override
        public Type<Open> type() {
            return TYPE;
        }

        void handle(IPayloadContext context) {
            context.enqueueWork(() -> com.waylays.arcanes.client.creature.CreatureClient.open(kinds, profiles));
        }
    }

    /** A game master's profile for one kind (an empty object: back to its own design). */
    public record Save(String kind, String json) implements CustomPacketPayload {
        public static final Type<Save> TYPE = payload("save");
        public static final StreamCodec<FriendlyByteBuf, Save> CODEC = CustomPacketPayload.codec(Save::write, Save::new);

        Save(FriendlyByteBuf buf) {
            this(buf.readUtf(256), buf.readUtf(MAX_JSON));
        }

        void write(FriendlyByteBuf buf) {
            buf.writeUtf(kind, 256);
            buf.writeUtf(json, MAX_JSON);
        }

        @Override
        public Type<Save> type() {
            return TYPE;
        }

        void handle(IPayloadContext context) {
            context.enqueueWork(() -> {
                if (!(context.player() instanceof ServerPlayer player) || !player.hasPermissions(2)) {
                    return;
                }
                ResourceLocation id = ResourceLocation.tryParse(kind);
                if (id == null || !editable(id)) {
                    return;
                }
                JsonObject profile;
                try {
                    JsonElement e = JsonParser.parseString(json);
                    profile = e.isJsonObject() ? e.getAsJsonObject() : new JsonObject();
                } catch (RuntimeException e) {
                    PacketDistributor.sendToPlayer(player, new Saved(kind, false));
                    return;
                }
                CreatureProfiles.set(id, profile);
                PacketDistributor.sendToPlayer(player, new Saved(kind, true));
            });
        }
    }

    /** What became of a save. */
    public record Saved(String kind, boolean ok) implements CustomPacketPayload {
        public static final Type<Saved> TYPE = payload("saved");
        public static final StreamCodec<FriendlyByteBuf, Saved> CODEC = CustomPacketPayload.codec(Saved::write, Saved::new);

        Saved(FriendlyByteBuf buf) {
            this(buf.readUtf(256), buf.readBoolean());
        }

        void write(FriendlyByteBuf buf) {
            buf.writeUtf(kind, 256);
            buf.writeBoolean(ok);
        }

        @Override
        public Type<Saved> type() {
            return TYPE;
        }

        void handle(IPayloadContext context) {
            context.enqueueWork(() -> com.waylays.arcanes.client.creature.CreatureClient.saved(kind, ok));
        }
    }
}
