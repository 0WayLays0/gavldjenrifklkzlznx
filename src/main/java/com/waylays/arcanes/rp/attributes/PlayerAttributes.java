package com.waylays.arcanes.rp.attributes;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.rp.OpCommands;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Every attribute of a player, set by a game master: {@code /arcanes attributs <player>} opens the list (the game's,
 * Iron's, each school's power and resistance, any other mod's), each with its base value to change; the same without a
 * screen: {@code /arcanes attributs <player> <attribute> <value>|defaut}. What is changed stays through death.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class PlayerAttributes {
    private static final int PERMISSION = 2;
    /** On the player: the base values set for them, by attribute id. */
    private static final String KEY = "arcanes_attributs";

    private PlayerAttributes() {}

    /** One attribute as the screen shows it: its base value, the usual one, what it comes to, and how far it can go. */
    public record Line(String id, double base, double usual, double value, double min, double max) {
        void write(FriendlyByteBuf b) {
            b.writeUtf(id);
            for (double v : new double[] {base, usual, value, min, max}) {
                b.writeDouble(v);
            }
        }

        static Line read(FriendlyByteBuf b) {
            return new Line(b.readUtf(), b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble());
        }
    }

    private static AttributeSupplier usual() {
        return DefaultAttributes.getSupplier(EntityType.PLAYER);
    }

    @Nullable
    private static Holder<Attribute> holder(ResourceLocation id) {
        return BuiltInRegistries.ATTRIBUTE.getHolder(id).orElse(null);
    }

    /** Every attribute {@code p} has. */
    public static List<Line> lines(Player p) {
        List<Line> out = new ArrayList<>();
        BuiltInRegistries.ATTRIBUTE.holders().forEach(h -> {
            AttributeInstance a = p.getAttributes().hasAttribute(h) ? p.getAttribute(h) : null;
            if (a == null) {
                return;
            }
            boolean ranged = h.value() instanceof RangedAttribute;
            out.add(new Line(h.key().location().toString(), a.getBaseValue(), usual().hasAttribute(h) ? usual().getBaseValue(h) : h.value().getDefaultValue(),
                    a.getValue(), ranged ? ((RangedAttribute) h.value()).getMinValue() : -1e6, ranged ? ((RangedAttribute) h.value()).getMaxValue() : 1e6));
        });
        return out;
    }

    /** The base value of {@code id} set for {@code p} ({@code value} null: back to the usual one); false if they have no such attribute. */
    public static boolean set(ServerPlayer p, ResourceLocation id, @Nullable Double value) {
        Holder<Attribute> h = holder(id);
        AttributeInstance a = h == null || !p.getAttributes().hasAttribute(h) ? null : p.getAttribute(h);
        if (a == null || value != null && !Double.isFinite(value)) {
            return false;
        }
        CompoundTag kept = p.getPersistentData().getCompound(KEY);
        if (value == null) {
            a.setBaseValue(usual().hasAttribute(h) ? usual().getBaseValue(h) : h.value().getDefaultValue());
            kept.remove(id.toString());
        } else {
            double v = h.value().sanitizeValue(value);
            a.setBaseValue(v);
            kept.putDouble(id.toString(), v);
        }
        p.getPersistentData().put(KEY, kept);
        if (p.getHealth() > p.getMaxHealth()) {
            p.setHealth(p.getMaxHealth());
        }
        return true;
    }

    /** Another body (after death, back from the End): what was set is set again. */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        CompoundTag kept = event.getOriginal().getPersistentData().getCompound(KEY);
        if (kept.isEmpty()) {
            return;
        }
        Player now = event.getEntity();
        boolean whole = now.getHealth() >= now.getMaxHealth();
        now.getPersistentData().put(KEY, kept.copy());
        for (String id : kept.getAllKeys()) {
            ResourceLocation rl = ResourceLocation.tryParse(id);
            Holder<Attribute> h = rl == null ? null : holder(rl);
            AttributeInstance a = h == null || !now.getAttributes().hasAttribute(h) ? null : now.getAttribute(h);
            if (a != null) {
                a.setBaseValue(kept.getDouble(id));
            }
        }
        if (event.isWasDeath() && whole) {
            now.setHealth(now.getMaxHealth());
        }
    }

    // ---------------------------------------------------------------- the command

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        OpCommands.op(event.getDispatcher(), Commands.literal("attributs").requires(s -> s.hasPermission(PERMISSION))
                .then(Commands.argument("joueur", EntityArgument.player()).executes(c -> {
                            ServerPlayer target = EntityArgument.getPlayer(c, "joueur");
                            PacketDistributor.sendToPlayer(c.getSource().getPlayerOrException(), View.of(target, false));
                            return 1;
                        })
                        .then(Commands.argument("attribut", ResourceLocationArgument.id())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(lines(EntityArgument.getPlayer(c, "joueur")).stream().map(Line::id), b))
                                .then(Commands.literal("defaut").executes(c -> run(c, null)))
                                .then(Commands.argument("valeur", DoubleArgumentType.doubleArg())
                                        .executes(c -> run(c, DoubleArgumentType.getDouble(c, "valeur")))))));
    }

    private static int run(CommandContext<CommandSourceStack> c, @Nullable Double value) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(c, "joueur");
        ResourceLocation id = ResourceLocationArgument.getId(c, "attribut");
        if (!set(target, id, value)) {
            c.getSource().sendFailure(Component.translatable("rp.arcanes_oublies.attributes.unknown", id.toString()));
            return 0;
        }
        Holder<Attribute> h = holder(id);
        double now = target.getAttributeValue(h);
        c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.attributes.set", Component.translatable(h.value().getDescriptionId()),
                target.getGameProfile().getName(), String.valueOf(Math.round(now * 1000) / 1000.0)).withStyle(ChatFormatting.GRAY), true);
        return 1;
    }

    // ---------------------------------------------------------------- packets

    public static void payloads(PayloadRegistrar r) {
        r.playToClient(View.TYPE, View.CODEC, (v, c) -> c.enqueueWork(() -> com.waylays.arcanes.rp.attributes.client.AttributeScreen.show(v)));
        r.playToServer(Edit.TYPE, Edit.CODEC, (e, c) -> c.enqueueWork(() -> {
            if (!(c.player() instanceof ServerPlayer gm) || !gm.hasPermissions(PERMISSION)) {
                return;
            }
            ServerPlayer target = gm.server.getPlayerList().getPlayer(e.player());
            ResourceLocation id = ResourceLocation.tryParse(e.id());
            if (target == null || id == null) {
                gm.displayClientMessage(Component.translatable("rp.arcanes_oublies.attributes.gone").withStyle(ChatFormatting.RED), false);
                return;
            }
            if (set(target, id, e.usual() ? null : e.value())) {
                ArcanesOublies.LOGGER.info("Attributes: {} set {} of {} to {}", gm.getGameProfile().getName(), id, target.getGameProfile().getName(),
                        e.usual() ? "its usual value" : e.value());
            }
            PacketDistributor.sendToPlayer(gm, View.of(target, true));
        }));
    }

    /** To the game master: every attribute of a player ({@code refresh}: only for a screen already open). */
    public record View(UUID player, String name, boolean refresh, List<Line> lines) implements CustomPacketPayload {
        public static final Type<View> TYPE = new Type<>(ArcanesOublies.id("rp_attributes"));
        public static final StreamCodec<FriendlyByteBuf, View> CODEC = CustomPacketPayload.codec((v, b) -> {
            b.writeUUID(v.player);
            b.writeUtf(v.name);
            b.writeBoolean(v.refresh);
            b.writeVarInt(v.lines.size());
            v.lines.forEach(l -> l.write(b));
        }, b -> {
            UUID id = b.readUUID();
            String name = b.readUtf();
            boolean refresh = b.readBoolean();
            int n = b.readVarInt();
            List<Line> lines = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                lines.add(Line.read(b));
            }
            return new View(id, name, refresh, lines);
        });

        static View of(ServerPlayer p, boolean refresh) {
            return new View(p.getUUID(), p.getGameProfile().getName(), refresh, PlayerAttributes.lines(p));
        }

        @Override
        public Type<View> type() {
            return TYPE;
        }
    }

    /** From the game master: one attribute's base value ({@code usual}: put back as it usually is). */
    public record Edit(UUID player, String id, double value, boolean usual) implements CustomPacketPayload {
        public static final Type<Edit> TYPE = new Type<>(ArcanesOublies.id("rp_attribute_edit"));
        public static final StreamCodec<FriendlyByteBuf, Edit> CODEC = CustomPacketPayload.codec((e, b) -> {
            b.writeUUID(e.player);
            b.writeUtf(e.id);
            b.writeDouble(e.value);
            b.writeBoolean(e.usual);
        }, b -> new Edit(b.readUUID(), b.readUtf(), b.readDouble(), b.readBoolean()));

        @Override
        public Type<Edit> type() {
            return TYPE;
        }
    }
}
