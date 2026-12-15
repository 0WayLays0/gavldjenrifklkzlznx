package com.waylays.arcanes.rp.medical;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.rp.RpData;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * The medical system: the consequences a character carries after a fight or an accident (a burn, a fracture, a
 * bleeding...), each with a note, and the items that heal each kind.
 * <ul>
 * <li>{@code /setconséquence <joueur>} (game masters): a screen of the character's consequences, to add one (its kind,
 * then a note) or take one away, or change a note.</li>
 * <li>{@code /setitemconséquence} (game masters): a screen of the items that heal each kind of consequence; the item
 * held is added exactly as it is made (its name, lore and stats too, from /arme or ItemEdit), its count and wear left
 * aside.</li>
 * <li>{@code /conséquence} (everyone): one's own consequences, and no one else's.</li>
 * </ul>
 * A healing item heals one consequence of its kind: drunk or eaten (a potion, a food), used with a right click (any
 * other item), or used with a right click on another player (healing them). It is used up (one of the stack).
 * Each command also answers without its accent ({@code /setconsequence}...).
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class Consequences {
    /** The kinds of consequence, in the order the screens show them, with their colour. */
    public enum Kind {
        BRULURE(0xFF8A3A), FRACTURE(0xE8DCC0), DOMMAGES_INTERNES(0xC0303A), HEMORRAGIE(0xFF3A3A), ORGANE_TOUCHE(0xC870D8),
        MEMBRE_COUPE(0xD8507A), INTOXICATION(0x8CD040), PLAIES_SUPERFICIELLES(0xF0A8A0), INFECTION(0xD8C840), PARALYSIE(0x80B4FF);

        public final int color;

        Kind(int color) {
            this.color = color;
        }

        public String key() {
            return "rp.arcanes_oublies.consequence.kind." + name().toLowerCase(Locale.ROOT);
        }

        public static Kind of(int i) {
            Kind[] all = values();
            return all[Math.max(0, Math.min(all.length - 1, i))];
        }
    }

    /** The most consequences a character can carry, the longest note, and the most healing items for a kind. */
    public static final int MAX_ENTRIES = 40, MAX_NOTE = 200, MAX_CURES = 27;

    /** A consequence a character carries: its kind, the note, who gave it and when (milliseconds since 1970). */
    public record Entry(int id, int kind, String note, String by, long at) {
        static void write(FriendlyByteBuf b, Entry e) {
            b.writeVarInt(e.id);
            b.writeVarInt(e.kind);
            b.writeUtf(e.note, MAX_NOTE * 4);
            b.writeUtf(e.by, 64);
            b.writeLong(e.at);
        }

        static Entry read(FriendlyByteBuf b) {
            return new Entry(b.readVarInt(), b.readVarInt(), b.readUtf(MAX_NOTE * 4), b.readUtf(64), b.readLong());
        }
    }

    private Consequences() {}

    // ---------------------------------------------------------------- what is kept

    /** Every character's consequences, by player; and the healing items of each kind. */
    public static final class Data extends SavedData {
        final Map<UUID, List<Entry>> people = new HashMap<>();
        final List<List<ItemStack>> cures = new ArrayList<>();
        int nextId = 1;

        Data() {
            for (int i = 0; i < Kind.values().length; i++) {
                cures.add(new ArrayList<>());
            }
        }

        public List<Entry> of(UUID id) {
            return List.copyOf(people.getOrDefault(id, List.of()));
        }

        public List<ItemStack> curesOf(Kind kind) {
            return cures.get(kind.ordinal()).stream().map(ItemStack::copy).toList();
        }

        public boolean add(UUID id, Kind kind, String note, String by) {
            List<Entry> list = people.computeIfAbsent(id, k -> new ArrayList<>());
            if (list.size() >= MAX_ENTRIES) {
                return false;
            }
            list.add(new Entry(nextId++, kind.ordinal(), note, by, System.currentTimeMillis()));
            setDirty();
            return true;
        }

        public boolean remove(UUID id, int entry) {
            List<Entry> list = people.get(id);
            if (list == null || !list.removeIf(e -> e.id() == entry)) {
                return false;
            }
            if (list.isEmpty()) {
                people.remove(id);
            }
            setDirty();
            return true;
        }

        public boolean note(UUID id, int entry, String note) {
            List<Entry> list = people.get(id);
            if (list == null) {
                return false;
            }
            for (int i = 0; i < list.size(); i++) {
                Entry e = list.get(i);
                if (e.id() == entry) {
                    list.set(i, new Entry(e.id(), e.kind(), note, e.by(), e.at()));
                    setDirty();
                    return true;
                }
            }
            return false;
        }

        /** {@code item} (as it is made, one of it) added to the healing items of {@code kind}; false if it heals it already. */
        public boolean addCure(Kind kind, ItemStack item) {
            List<ItemStack> list = cures.get(kind.ordinal());
            if (item.isEmpty() || list.size() >= MAX_CURES || list.stream().anyMatch(s -> same(item, s))) {
                return false;
            }
            list.add(item.copyWithCount(1));
            setDirty();
            return true;
        }

        /** Every healing item of {@code kind} that is {@code item} taken away. */
        public void removeCure(Kind kind, ItemStack item) {
            if (cures.get(kind.ordinal()).removeIf(s -> same(item, s))) {
                setDirty();
            }
        }

        public static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data d = new Data();
            d.nextId = Math.max(1, tag.getInt("NextId"));
            CompoundTag all = tag.getCompound("People");
            for (String k : all.getAllKeys()) {
                UUID id;
                try {
                    id = UUID.fromString(k);
                } catch (IllegalArgumentException e) {
                    ArcanesOublies.LOGGER.warn("Consequences with a bad player id were left out: {}", k);
                    continue;
                }
                List<Entry> list = new ArrayList<>();
                for (Tag t : all.getList(k, Tag.TAG_COMPOUND)) {
                    CompoundTag c = (CompoundTag) t;
                    int kind;
                    try {
                        kind = Kind.valueOf(c.getString("Kind")).ordinal();
                    } catch (IllegalArgumentException e) {
                        continue;
                    }
                    int entryId = c.getInt("Id");
                    d.nextId = Math.max(d.nextId, entryId + 1);
                    list.add(new Entry(entryId, kind, c.getString("Note"), c.getString("By"), c.getLong("At")));
                }
                if (!list.isEmpty()) {
                    d.people.put(id, list);
                }
            }
            CompoundTag cures = tag.getCompound("Cures");
            for (Kind kind : Kind.values()) {
                for (Tag t : cures.getList(kind.name(), Tag.TAG_COMPOUND)) {
                    ItemStack.parse(registries, t).ifPresent(s -> d.cures.get(kind.ordinal()).add(s));
                }
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putInt("NextId", nextId);
            CompoundTag all = new CompoundTag();
            people.forEach((id, list) -> {
                ListTag l = new ListTag();
                for (Entry e : list) {
                    CompoundTag c = new CompoundTag();
                    c.putInt("Id", e.id());
                    // By name, so that kinds added later or put in another order keep what was given
                    c.putString("Kind", Kind.of(e.kind()).name());
                    c.putString("Note", e.note());
                    c.putString("By", e.by());
                    c.putLong("At", e.at());
                    l.add(c);
                }
                all.put(id.toString(), l);
            });
            tag.put("People", all);
            CompoundTag cures = new CompoundTag();
            for (Kind kind : Kind.values()) {
                ListTag l = new ListTag();
                for (ItemStack s : this.cures.get(kind.ordinal())) {
                    l.add(s.save(registries));
                }
                cures.put(kind.name(), l);
            }
            tag.put("Cures", cures);
            return tag;
        }
    }

    public static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null),
                ArcanesOublies.MODID + "_consequences");
    }

    /**
     * Whether {@code held} is the healing item {@code cure}: the same item made the same way (its name, lore, stats,
     * potion...), whatever its count and wear.
     */
    public static boolean same(ItemStack held, ItemStack cure) {
        if (held.isEmpty() || cure.isEmpty()) {
            return false;
        }
        ItemStack a = held.copyWithCount(1), b = cure.copyWithCount(1);
        for (ItemStack s : new ItemStack[] {a, b}) {
            s.set(DataComponents.DAMAGE, s.getItem().components().get(DataComponents.DAMAGE));
            s.set(DataComponents.REPAIR_COST, s.getItem().components().get(DataComponents.REPAIR_COST));
        }
        return ItemStack.isSameItemSameComponents(a, b);
    }

    /** The first consequence {@code target} carries that {@code item} heals, or null. */
    static Entry healable(Data data, UUID target, ItemStack item) {
        for (Entry e : data.people.getOrDefault(target, List.of())) {
            for (ItemStack cure : data.cures.get(Kind.of(e.kind()).ordinal())) {
                if (same(item, cure)) {
                    return e;
                }
            }
        }
        return null;
    }

    /** {@code item} used on {@code target} by {@code healer}: one consequence it heals taken away; whether it healed one. */
    public static boolean heal(ServerPlayer target, ServerPlayer healer, ItemStack item) {
        Data data = data(target.server);
        Entry e = healable(data, target.getUUID(), item);
        if (e == null) {
            return false;
        }
        data.remove(target.getUUID(), e.id());
        Component kind = kindName(Kind.of(e.kind()));
        target.sendSystemMessage(Component.translatable("rp.arcanes_oublies.consequence.healed", kind).withStyle(ChatFormatting.GREEN));
        if (healer != target) {
            healer.sendSystemMessage(Component.translatable("rp.arcanes_oublies.consequence.healed_other", kind,
                    com.waylays.arcanes.rp.RpService.name(target)).withStyle(ChatFormatting.GREEN));
        }
        target.level().playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 1.2f);
        refresh(target.server, target.getUUID());
        return true;
    }

    static Component kindName(Kind kind) {
        return Component.translatable(kind.key()).withStyle(Style.EMPTY.withColor(TextColor.fromRgb(kind.color)).withBold(true));
    }

    // ---------------------------------------------------------------- healing by using an item

    /** A potion drunk or a food eaten: it heals the one who took it. */
    @SubscribeEvent
    public static void onFinishUsing(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            heal(p, p, event.getItem());
        }
    }

    /** Any other healing item, used with a right click: it heals the one who holds it, and is used up. */
    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) {
            return;
        }
        ItemStack held = event.getItemStack();
        // What is drunk or eaten heals when it is finished (above), not at the click
        if (held.getUseDuration(p) > 0) {
            return;
        }
        if (heal(p, p, held)) {
            use(p, held);
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    /** A healing item used on another player: it heals them, and is used up. */
    @SubscribeEvent
    public static void onUseOn(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !(event.getTarget() instanceof ServerPlayer target) || event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        ItemStack held = event.getItemStack();
        if (heal(target, p, held)) {
            use(p, held);
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    private static void use(Player p, ItemStack held) {
        if (!p.getAbilities().instabuild) {
            held.shrink(1);
        }
    }

    // ---------------------------------------------------------------- the commands

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        for (String name : new String[] {"setconséquence", "setconsequence"}) {
            d.register(Commands.literal(name).requires(s -> s.hasPermission(2))
                    .then(Commands.argument("joueur", GameProfileArgument.gameProfile()).executes(Consequences::openFor)));
        }
        for (String name : new String[] {"setitemconséquence", "setitemconsequence"}) {
            d.register(Commands.literal(name).requires(s -> s.hasPermission(2)).executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                PacketDistributor.sendToPlayer(p, cures(p.server, false));
                return 1;
            }));
        }
        for (String name : new String[] {"conséquence", "consequence", "conséquences", "consequences"}) {
            d.register(Commands.literal(name).executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                PacketDistributor.sendToPlayer(p, person(p.server, p.getUUID(), p.getGameProfile().getName(), false, false));
                return 1;
            }));
        }
    }

    private static int openFor(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        var profiles = GameProfileArgument.getGameProfiles(c, "joueur");
        if (profiles.size() != 1) {
            c.getSource().sendFailure(Component.translatable("rp.arcanes_oublies.consequence.one_player"));
            return 0;
        }
        GameProfile who = profiles.iterator().next();
        PacketDistributor.sendToPlayer(p, person(p.server, who.getId(), who.getName(), true, false));
        return 1;
    }

    /** How the screen names a character: their name in the role play and the player's, or the player's alone. */
    static String label(MinecraftServer server, UUID id, String account) {
        RpData.Identity identity = RpData.get(server).identity(id);
        String character = identity == null ? "" : identity.full();
        String label = character.isBlank() || character.equals(account) ? account : character + " (" + account + ")";
        return label.length() > 128 ? label.substring(0, 128) : label;
    }

    private static String account(MinecraftServer server, UUID id) {
        ServerPlayer online = server.getPlayerList().getPlayer(id);
        if (online != null) {
            return online.getGameProfile().getName();
        }
        return server.getProfileCache() == null ? id.toString() : server.getProfileCache().get(id).map(GameProfile::getName).orElse(id.toString());
    }

    static Person person(MinecraftServer server, UUID id, String account, boolean edit, boolean refresh) {
        return new Person(id, label(server, id, account), data(server).of(id), edit, refresh);
    }

    static Cures cures(MinecraftServer server, boolean refresh) {
        Data d = data(server);
        List<List<ItemStack>> all = new ArrayList<>();
        for (Kind k : Kind.values()) {
            all.add(d.curesOf(k));
        }
        return new Cures(all, refresh);
    }

    /** Whoever has {@code id}'s consequences open sees them as they now are: that player, and the game masters. */
    static void refresh(MinecraftServer server, UUID id) {
        String account = account(server, id);
        for (ServerPlayer other : server.getPlayerList().getPlayers()) {
            boolean own = other.getUUID().equals(id);
            if (own || other.hasPermissions(2)) {
                PacketDistributor.sendToPlayer(other, person(server, id, account, !own || other.hasPermissions(2), true));
            }
        }
    }

    // ---------------------------------------------------------------- packets

    public static void payloads(PayloadRegistrar r) {
        r.playToClient(Person.TYPE, Person.CODEC, (s, c) -> c.enqueueWork(() -> com.waylays.arcanes.rp.medical.client.ConsequenceScreen.show(s)));
        r.playToClient(Cures.TYPE, Cures.CODEC, (s, c) -> c.enqueueWork(() -> com.waylays.arcanes.rp.medical.client.CureScreen.show(s)));
        r.playToServer(Edit.TYPE, Edit.CODEC, (e, c) -> c.enqueueWork(() -> edit(e, c)));
        r.playToServer(CureEdit.TYPE, CureEdit.CODEC, (e, c) -> c.enqueueWork(() -> cureEdit(e, c)));
    }

    /** A game master's change to a character's consequences: kept, the character told, the screens brought up to date. */
    private static void edit(Edit e, IPayloadContext c) {
        if (!(c.player() instanceof ServerPlayer p) || !p.hasPermissions(2)) {
            return;
        }
        MinecraftServer server = p.getServer();
        Data data = data(server);
        String note = e.note().strip();
        if (note.length() > MAX_NOTE) {
            note = note.substring(0, MAX_NOTE);
        }
        ServerPlayer target = server.getPlayerList().getPlayer(e.id());
        switch (e.action()) {
            case Edit.ADD -> {
                Kind kind = Kind.of(e.kind());
                if (!data.add(e.id(), kind, note, p.getGameProfile().getName())) {
                    p.sendSystemMessage(Component.translatable("rp.arcanes_oublies.consequence.full", MAX_ENTRIES).withStyle(ChatFormatting.RED));
                    return;
                }
                if (target != null) {
                    Component line = Component.translatable("rp.arcanes_oublies.consequence.given", kindName(kind)).withStyle(ChatFormatting.GRAY);
                    if (!note.isEmpty()) {
                        line = line.copy().append(Component.literal(" — " + note).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
                    }
                    target.sendSystemMessage(line);
                }
            }
            case Edit.REMOVE -> data.remove(e.id(), e.entry());
            case Edit.NOTE -> data.note(e.id(), e.entry(), note);
            default -> {
                return;
            }
        }
        refresh(server, e.id());
    }

    /** A game master's change to the healing items: the item held added to a kind, or one taken away. */
    private static void cureEdit(CureEdit e, IPayloadContext c) {
        if (!(c.player() instanceof ServerPlayer p) || !p.hasPermissions(2)) {
            return;
        }
        MinecraftServer server = p.getServer();
        Data data = data(server);
        List<ItemStack> list = data.cures.get(Kind.of(e.kind()).ordinal());
        if (e.add()) {
            ItemStack held = p.getMainHandItem();
            if (held.isEmpty()) {
                p.sendSystemMessage(Component.translatable("rp.arcanes_oublies.consequence.cure_empty_hand").withStyle(ChatFormatting.RED));
                return;
            }
            if (list.stream().anyMatch(s -> same(held, s))) {
                p.sendSystemMessage(Component.translatable("rp.arcanes_oublies.consequence.cure_already").withStyle(ChatFormatting.GRAY));
                return;
            }
            if (!data.addCure(Kind.of(e.kind()), held)) {
                p.sendSystemMessage(Component.translatable("rp.arcanes_oublies.consequence.cure_full", MAX_CURES).withStyle(ChatFormatting.RED));
                return;
            }
        } else if (e.index() >= 0 && e.index() < list.size()) {
            list.remove(e.index());
        } else {
            return;
        }
        data.setDirty();
        // Every game master with the screen open sees it change
        Cures now = cures(server, true);
        for (ServerPlayer other : server.getPlayerList().getPlayers()) {
            if (other.hasPermissions(2)) {
                PacketDistributor.sendToPlayer(other, now);
            }
        }
    }

    /**
     * A character's consequences for the screen: whose ({@code id}, named {@code who}), the list, whether it opens with
     * the game masters' tools; {@code refresh}: only brought up to date on a screen that has it open already.
     */
    public record Person(UUID id, String who, List<Entry> entries, boolean edit, boolean refresh) implements CustomPacketPayload {
        public static final Type<Person> TYPE = new Type<>(ArcanesOublies.id("rp_consequence_person"));
        public static final StreamCodec<FriendlyByteBuf, Person> CODEC = CustomPacketPayload.codec((s, b) -> {
            b.writeUUID(s.id);
            b.writeUtf(s.who, 128);
            b.writeVarInt(s.entries.size());
            s.entries.forEach(e -> Entry.write(b, e));
            b.writeBoolean(s.edit);
            b.writeBoolean(s.refresh);
        }, b -> {
            UUID id = b.readUUID();
            String who = b.readUtf(128);
            int n = b.readVarInt();
            if (n < 0 || n > MAX_ENTRIES * 2) {
                throw new IllegalArgumentException("bad consequence count " + n);
            }
            List<Entry> entries = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                entries.add(Entry.read(b));
            }
            return new Person(id, who, entries, b.readBoolean(), b.readBoolean());
        });

        @Override
        public Type<Person> type() {
            return TYPE;
        }
    }

    /** The healing items of every kind, in {@link Kind} order, for the game masters' screen. */
    public record Cures(List<List<ItemStack>> cures, boolean refresh) implements CustomPacketPayload {
        public static final Type<Cures> TYPE = new Type<>(ArcanesOublies.id("rp_consequence_cures"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Cures> CODEC = CustomPacketPayload.codec((s, b) -> {
            b.writeVarInt(s.cures.size());
            for (List<ItemStack> list : s.cures) {
                b.writeVarInt(list.size());
                for (ItemStack stack : list) {
                    ItemStack.OPTIONAL_STREAM_CODEC.encode(b, stack);
                }
            }
            b.writeBoolean(s.refresh);
        }, b -> {
            int n = b.readVarInt();
            if (n < 0 || n > 64) {
                throw new IllegalArgumentException("bad cure kinds " + n);
            }
            List<List<ItemStack>> all = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                int m = b.readVarInt();
                if (m < 0 || m > MAX_CURES * 2) {
                    throw new IllegalArgumentException("bad cure count " + m);
                }
                List<ItemStack> list = new ArrayList<>();
                for (int j = 0; j < m; j++) {
                    list.add(ItemStack.OPTIONAL_STREAM_CODEC.decode(b));
                }
                all.add(list);
            }
            return new Cures(all, b.readBoolean());
        });

        @Override
        public Type<Cures> type() {
            return TYPE;
        }
    }

    /** From a game master's screen: add a consequence of {@code kind} with {@code note}, take {@code entry} away, or change its note. */
    public record Edit(UUID id, int action, int kind, int entry, String note) implements CustomPacketPayload {
        public static final int ADD = 0, REMOVE = 1, NOTE = 2;
        public static final Type<Edit> TYPE = new Type<>(ArcanesOublies.id("rp_consequence_edit"));
        public static final StreamCodec<FriendlyByteBuf, Edit> CODEC = CustomPacketPayload.codec((e, b) -> {
            b.writeUUID(e.id);
            b.writeVarInt(e.action);
            b.writeVarInt(e.kind);
            b.writeVarInt(e.entry);
            b.writeUtf(e.note, MAX_NOTE * 4);
        }, b -> new Edit(b.readUUID(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readUtf(MAX_NOTE * 4)));

        @Override
        public Type<Edit> type() {
            return TYPE;
        }
    }

    /** From the healing items' screen: the item held added to {@code kind} ({@code add}), or its item {@code index} taken away. */
    public record CureEdit(int kind, boolean add, int index) implements CustomPacketPayload {
        public static final Type<CureEdit> TYPE = new Type<>(ArcanesOublies.id("rp_consequence_cure_edit"));
        public static final StreamCodec<FriendlyByteBuf, CureEdit> CODEC = CustomPacketPayload.codec((e, b) -> {
            b.writeVarInt(e.kind);
            b.writeBoolean(e.add);
            b.writeVarInt(e.index);
        }, b -> new CureEdit(b.readVarInt(), b.readBoolean(), b.readVarInt()));

        @Override
        public Type<CureEdit> type() {
            return TYPE;
        }
    }
}
