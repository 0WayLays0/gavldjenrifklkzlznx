package com.waylays.arcanes.rp.arms;

import com.waylays.arcanes.rp.OpCommands;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.rp.RpConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The weapons' workshop, for game masters: /arcanes arme opens it on the item in hand (its name, its lore, any stats of the game
 * or of a mod, its enchantments at any level, whether it is unbreakable and shines, its chance effects, and its raw
 * data, NBT, to edit as text). Only ever the item in hand. The chance effects themselves: on a weapon, rolled when it
 * strikes; on armour (or anything held), when its bearer is struck.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class Arms {
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<Proc>>> PROCS = com.waylays.arcanes.rp.RpRegistry.COMPONENTS.register("effets_chance",
            () -> DataComponentType.<List<Proc>>builder().persistent(Proc.LIST_CODEC).networkSynchronized(Proc.LIST_STREAM).build());
    private static final Random RANDOM = new Random();
    private static final ThreadLocal<Boolean> BUSY = ThreadLocal.withInitial(() -> false);

    private Arms() {}

    /** Loads the class (so its data component is registered with the others). */
    public static void init() {
    }

    public static EquipmentSlotGroup group(ItemStack stack) {
        Item item = stack.getItem();
        if (item instanceof Equipable e && e.getEquipmentSlot().isArmor()) {
            return EquipmentSlotGroup.bySlot(e.getEquipmentSlot());
        }
        return EquipmentSlotGroup.MAINHAND;
    }

    // ---------------------------------------------------------------- the workshop

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        OpCommands.op(event.getDispatcher(), Commands.literal("arme").requires(s -> s.hasPermission(RpConfig.get(RpConfig.HORROR_PERMISSION, 2)))
                .executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    if (p.getMainHandItem().isEmpty()) {
                        c.getSource().sendFailure(Component.translatable("arms.arcanes_oublies.hold_something"));
                        return 0;
                    }
                    PacketDistributor.sendToPlayer(p, new Open());
                    return 1;
                }));
    }

    public static void register(PayloadRegistrar r) {
        r.playToClient(Open.TYPE, Open.CODEC, (o, c) -> c.enqueueWork(com.waylays.arcanes.rp.arms.client.WorkshopScreen::open));
        r.playToServer(Edit.TYPE, Edit.CODEC, (e, c) -> c.enqueueWork(() -> apply(e, c)));
        r.playToServer(EditNbt.TYPE, EditNbt.CODEC, (e, c) -> c.enqueueWork(() -> applyNbt(e, c)));
    }

    private static void apply(Edit e, IPayloadContext c) {
        if (!(c.player() instanceof ServerPlayer p) || !p.hasPermissions(RpConfig.get(RpConfig.HORROR_PERMISSION, 2))) {
            return;
        }
        ItemStack stack = p.getMainHandItem();
        if (stack.isEmpty()) {
            return;
        }
        if (e.name().isBlank()) {
            stack.remove(DataComponents.CUSTOM_NAME);
        } else {
            stack.set(DataComponents.CUSTOM_NAME, Component.literal(colours(e.name())).withStyle(s -> s.withItalic(false)));
        }
        List<Component> lore = new ArrayList<>();
        // Blank lines are kept: they space the lore out
        for (String l : e.lore()) {
            lore.add(Component.literal(colours(l)).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)));
        }
        if (lore.isEmpty()) {
            stack.remove(DataComponents.LORE);
        } else {
            stack.set(DataComponents.LORE, new ItemLore(lore));
        }
        if (e.unbreakable()) {
            stack.set(DataComponents.UNBREAKABLE, new Unbreakable(true));
        } else {
            stack.remove(DataComponents.UNBREAKABLE);
        }
        if (e.glint()) {
            stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        } else {
            stack.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
        }
        durability(stack, e.durability(), e.maxDurability());
        // The stats: the list replaces the item's (any stat of the game or of a mod, any amount, any slot)
        ItemAttributeModifiers.Builder b = ItemAttributeModifiers.builder();
        java.util.Set<ResourceLocation> used = new java.util.HashSet<>();
        for (int i = 0; i < e.attrs().size(); i++) {
            Attr a = e.attrs().get(i);
            ResourceLocation aid = ResourceLocation.tryParse(a.attribute());
            Holder<Attribute> attribute = aid == null ? null : BuiltInRegistries.ATTRIBUTE.getHolder(aid).orElse(null);
            if (attribute == null || !Double.isFinite(a.amount())) {
                continue;
            }
            ResourceLocation mid = a.id().isBlank() ? null : ResourceLocation.tryParse(a.id());
            if (mid == null || !used.add(mid)) {
                mid = com.waylays.arcanes.rp.Legacy.id("atelier_" + i);
                used.add(mid);
            }
            AttributeModifier.Operation[] ops = AttributeModifier.Operation.values();
            b.add(attribute, new AttributeModifier(mid, a.amount(), ops[Math.max(0, Math.min(ops.length - 1, a.op()))]), slot(a.slot()));
        }
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, b.build());
        // The enchantments, at any level up to 255 (an enchanted book keeps them stored)
        net.minecraft.core.Registry<Enchantment> enchantments = p.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        ItemEnchantments.Mutable m = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        for (Ench en : e.enchants()) {
            ResourceLocation id = ResourceLocation.tryParse(en.id());
            if (id != null && en.level() > 0) {
                enchantments.getHolder(id).ifPresent(h -> m.set(h, Math.min(255, en.level())));
            }
        }
        stack.set(stack.is(Items.ENCHANTED_BOOK) ? DataComponents.STORED_ENCHANTMENTS : DataComponents.ENCHANTMENTS, m.toImmutable());
        List<Proc> procs = new ArrayList<>();
        for (Proc pr : e.procs()) {
            if (known(pr.type()) && pr.chance() > 0) {
                procs.add(new Proc(pr.type(), Math.min(100, pr.chance()), Math.max(0, Math.min(255, pr.power())), Math.max(0, Math.min(3600, pr.seconds())),
                        pr.guard(), pr.self()));
            }
        }
        if (procs.isEmpty()) {
            stack.remove(PROCS.get());
        } else {
            stack.set(PROCS.get(), procs);
        }
        p.displayClientMessage(Component.translatable("arms.arcanes_oublies.saved").withStyle(ChatFormatting.GOLD), true);
    }

    /** A slot group by its name ("mainhand", "armor"...), the main hand if unknown. */
    public static EquipmentSlotGroup slot(String name) {
        for (EquipmentSlotGroup g : EquipmentSlotGroup.values()) {
            if (g.getSerializedName().equals(name)) {
                return g;
            }
        }
        return EquipmentSlotGroup.MAINHAND;
    }

    /** The longest NBT text the workshop sends (a packet to the server holds no more). */
    public static final int MAX_NBT = 30000;

    /**
     * The item in hand's data (its components, as SNBT) replaced by what the workshop's NBT tab holds: the same item,
     * as many, with those components. Refused, and said why, if it does not read.
     */
    private static void applyNbt(EditNbt e, IPayloadContext c) {
        if (!(c.player() instanceof ServerPlayer p) || !p.hasPermissions(RpConfig.get(RpConfig.HORROR_PERMISSION, 2))) {
            return;
        }
        ItemStack stack = p.getMainHandItem();
        if (stack.isEmpty()) {
            return;
        }
        try {
            String text = e.snbt().isBlank() ? "{}" : e.snbt();
            CompoundTag components = TagParser.parseTag(text);
            CompoundTag full = new CompoundTag();
            full.putString("id", BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            full.putInt("count", stack.getCount());
            if (!components.isEmpty()) {
                full.put("components", components);
            }
            var read = ItemStack.CODEC.parse(p.registryAccess().createSerializationContext(NbtOps.INSTANCE), full);
            if (read.error().isPresent() || read.result().isEmpty()) {
                String why = read.error().map(x -> x.message()).orElse("?");
                p.displayClientMessage(Component.translatable("arms.arcanes_oublies.nbt_error", why.length() > 200 ? why.substring(0, 200) + "…" : why)
                        .withStyle(ChatFormatting.RED), false);
                return;
            }
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, read.result().get());
            p.displayClientMessage(Component.translatable("arms.arcanes_oublies.nbt_saved").withStyle(ChatFormatting.GOLD), true);
        } catch (CommandSyntaxException x) {
            p.displayClientMessage(Component.translatable("arms.arcanes_oublies.nbt_error", x.getMessage()).withStyle(ChatFormatting.RED), false);
        }
    }

    /**
     * The durability: {@code max} the most (an item that had none gets one, and then stacks no more), {@code left} what
     * is left of it, from 1 to the most; -1 leaves either as it is.
     */
    private static void durability(ItemStack stack, int left, int max) {
        if (max > 0 && max != stack.getMaxDamage()) {
            if (stack.getCount() > 1) {
                return;
            }
            stack.set(DataComponents.MAX_STACK_SIZE, 1);
            stack.set(DataComponents.MAX_DAMAGE, Math.min(max, 1_000_000));
            if (!stack.has(DataComponents.DAMAGE)) {
                stack.set(DataComponents.DAMAGE, 0);
            }
        }
        if (left > 0 && stack.isDamageableItem()) {
            int most = stack.getMaxDamage();
            stack.setDamageValue(most - Math.max(1, Math.min(most, left)));
        }
    }

    /** "&c" and the like turned to colours. */
    private static String colours(String s) {
        return s.replaceAll("&([0-9a-fk-or])", "§$1");
    }

    // ---------------------------------------------------------------- the chance effects

    @SubscribeEvent
    public static void onHurt(LivingIncomingDamageEvent event) {
        if (BUSY.get() || event.getEntity().level().isClientSide) {
            return;
        }
        LivingEntity victim = event.getEntity();
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == victim) {
            return;
        }
        BUSY.set(true);
        try {
            // A blow struck: what the striker holds (only for a blow of the hand)
            if (event.getSource().getDirectEntity() == attacker) {
                List<Proc> procs = attacker.getMainHandItem().get(PROCS.get());
                if (procs != null) {
                    for (Proc raw : procs) {
                        Proc p = raw.normalized();
                        if (!p.guard() && RANDOM.nextFloat() * 100 < p.chance()) {
                            fire(p, attacker, victim, event);
                        }
                    }
                }
            }
            // A blow taken: what the one struck wears or holds
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                List<Proc> procs = victim.getItemBySlot(slot).get(PROCS.get());
                if (procs == null) {
                    continue;
                }
                for (Proc raw : procs) {
                    Proc p = raw.normalized();
                    if (p.guard() && RANDOM.nextFloat() * 100 < p.chance()) {
                        fire(p, victim, attacker, event);
                    }
                }
            }
        } finally {
            BUSY.set(false);
        }
    }

    private static void flash(LivingEntity e) {
        if (e.level() instanceof ServerLevel l) {
            l.sendParticles(ParticleTypes.ENCHANTED_HIT, e.getX(), e.getY() + e.getBbHeight() * .6, e.getZ(), 12, .3, .3, .3, .2);
            l.playSound(null, e.blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, .6f, 1.4f);
        }
    }

    /** {@code p} happens: {@code me} is its item's bearer, {@code other} the one struck or striking. */
    private static void fire(Proc p, LivingEntity me, LivingEntity other, LivingIncomingDamageEvent event) {
        LivingEntity t = p.self() ? me : other;
        int secs = Math.max(0, p.seconds()), power = Math.max(0, p.power());
        if (!p.special()) {
            ResourceLocation id = ResourceLocation.tryParse(p.type());
            Holder<MobEffect> effect = id == null ? null : BuiltInRegistries.MOB_EFFECT.getHolder(id).orElse(null);
            if (effect == null) {
                return;
            }
            t.addEffect(new MobEffectInstance(effect, Math.max(1, secs * 20), Math.max(0, power - 1), false, false, true), me);
            flash(t);
            return;
        }
        switch (p.type()) {
            case "*feu" -> t.igniteForSeconds(Math.max(1, secs));
            case "*foudre" -> {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(t.level());
                if (bolt != null) {
                    bolt.moveTo(t.getX(), t.getY(), t.getZ());
                    bolt.setVisualOnly(true);
                    t.level().addFreshEntity(bolt);
                }
                t.hurt(t.damageSources().lightningBolt(), Math.max(1, power));
            }
            case "*recul" -> {
                LivingEntity from = t == other ? me : other;
                Vec3 d = t.position().subtract(from.position()).multiply(1, 0, 1).normalize();
                t.knockback(.4 + power * .4, -d.x, -d.z);
            }
            case "*vol_de_vie" -> me.heal(event.getAmount() * power / 100f);
            case "*degats" -> event.setAmount(p.guard() ? Math.max(0, event.getAmount() - power) : event.getAmount() + power);
            case "*epines" -> t.hurt(t.damageSources().thorns(me), Math.max(1, power));
            case "*soin" -> t.heal(Math.max(1, power));
            case "*gel" -> {
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Math.max(1, secs) * 20, power, false, false, true), me);
                t.setTicksFrozen(Math.max(t.getTicksFrozen(), 140 + secs * 20));
            }
            default -> {
                return;
            }
        }
        flash(t);
    }

    /** Whether {@code type} is an effect of the game (or a mod) or one of the workshop's own. */
    public static boolean known(String type) {
        if (Proc.SPECIALS.contains(type)) {
            return true;
        }
        ResourceLocation id = ResourceLocation.tryParse(type);
        return id != null && BuiltInRegistries.MOB_EFFECT.containsKey(id);
    }

    // ---------------------------------------------------------------- payloads

    /** Opens the workshop (on the item in hand). */
    public record Open() implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(ArcanesOublies.id("arms_open"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = StreamCodec.unit(new Open());

        @Override
        public Type<Open> type() {
            return TYPE;
        }
    }

    /** A stat of the workshop: which (any of the game or a mod), its modifier's id (empty: a new one), how much, how, where worn. */
    public record Attr(String attribute, String id, double amount, int op, String slot) {
        static final StreamCodec<io.netty.buffer.ByteBuf, Attr> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(200), Attr::attribute, ByteBufCodecs.stringUtf8(200), Attr::id, ByteBufCodecs.DOUBLE, Attr::amount,
                ByteBufCodecs.VAR_INT, Attr::op, ByteBufCodecs.stringUtf8(32), Attr::slot, Attr::new);
    }

    /** An enchantment of the workshop: which (by its id), at what level. */
    public record Ench(String id, int level) {
        static final StreamCodec<io.netty.buffer.ByteBuf, Ench> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(200), Ench::id, ByteBufCodecs.VAR_INT, Ench::level, Ench::new);
    }

    /**
     * What the workshop made of the item in hand ({@code durability} the durability left and {@code maxDurability} the
     * most, -1: left as they are).
     */
    public record Edit(String name, List<String> lore, boolean unbreakable, boolean glint, List<Attr> attrs, List<Ench> enchants, List<Proc> procs,
            int durability, int maxDurability) implements CustomPacketPayload {
        public static final Type<Edit> TYPE = new Type<>(ArcanesOublies.id("arms_edit"));
        private static final StreamCodec<io.netty.buffer.ByteBuf, String> NAME = ByteBufCodecs.stringUtf8(200);
        private static final StreamCodec<io.netty.buffer.ByteBuf, List<String>> LORE = ByteBufCodecs.stringUtf8(300).apply(ByteBufCodecs.list(16));
        private static final StreamCodec<io.netty.buffer.ByteBuf, List<Attr>> ATTRS = Attr.CODEC.apply(ByteBufCodecs.list(32));
        private static final StreamCodec<io.netty.buffer.ByteBuf, List<Ench>> ENCHANTS = Ench.CODEC.apply(ByteBufCodecs.list(64));
        public static final StreamCodec<RegistryFriendlyByteBuf, Edit> CODEC = StreamCodec.of((b, e) -> {
            NAME.encode(b, e.name());
            LORE.encode(b, e.lore());
            b.writeBoolean(e.unbreakable());
            b.writeBoolean(e.glint());
            ATTRS.encode(b, e.attrs());
            ENCHANTS.encode(b, e.enchants());
            Proc.LIST_STREAM.encode(b, e.procs());
            b.writeVarInt(e.durability() + 1);
            b.writeVarInt(e.maxDurability() + 1);
        }, b -> new Edit(NAME.decode(b), LORE.decode(b), b.readBoolean(), b.readBoolean(), ATTRS.decode(b), ENCHANTS.decode(b), Proc.LIST_STREAM.decode(b),
                b.readVarInt() - 1, b.readVarInt() - 1));

        @Override
        public Type<Edit> type() {
            return TYPE;
        }
    }

    /** The item in hand's data as text (SNBT), from the workshop's NBT tab. */
    public record EditNbt(String snbt) implements CustomPacketPayload {
        public static final Type<EditNbt> TYPE = new Type<>(ArcanesOublies.id("arms_edit_nbt"));
        public static final StreamCodec<RegistryFriendlyByteBuf, EditNbt> CODEC = StreamCodec.of((b, e) -> ByteBufCodecs.stringUtf8(MAX_NBT).encode(b, e.snbt()),
                b -> new EditNbt(ByteBufCodecs.stringUtf8(MAX_NBT).decode(b)));

        @Override
        public Type<EditNbt> type() {
            return TYPE;
        }
    }
}
