package com.waylays.arcanes.rp.lootbox;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.registry.ModBlocks;
import com.waylays.arcanes.rp.OpCommands;
import com.waylays.arcanes.rp.RpConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Every loot box of the world, whether its place is loaded or not: {@code /arcanes lootbox edit} opens the one looked at (what may be in it, how likely, how often it
 * fills again), {@code /arcanes lootbox list} shows them all, to go to or to edit.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class LootBoxes extends SavedData {
    private static final String NAME = ArcanesOublies.MODID + "_lootboxes", P = "rp.arcanes_oublies.lootbox.";
    /** How far one looks at a box to edit it, and how near one is found when none is looked at. */
    private static final double REACH = 12, NEAR = 4;

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LootBoxBlockEntity>> TYPE = ModBlocks.BLOCK_ENTITIES.register("loot_box",
            () -> BlockEntityType.Builder.of(LootBoxBlockEntity::new, ModBlocks.LOOT_BOX.get()).build(null));

    /** Registers what is above (the class only has to be loaded). */
    public static void touch() {}

    /** What the list knows of a box. */
    public record Info(String dim, BlockPos pos, String name, int entries, int every, long openedAt) {
        CompoundTag write() {
            CompoundTag t = new CompoundTag();
            t.putString("monde", dim);
            t.putLong("pos", pos.asLong());
            t.putString("nom", name);
            t.putInt("objets", entries);
            t.putInt("recharge", every);
            t.putLong("ouvert", openedAt);
            return t;
        }

        static Info read(CompoundTag t) {
            return new Info(t.getString("monde"), BlockPos.of(t.getLong("pos")), t.getString("nom"), t.getInt("objets"), t.getInt("recharge"), t.getLong("ouvert"));
        }
    }

    private final Map<String, Info> boxes = new LinkedHashMap<>();
    /** What each game master last copied from a box. */
    private static final Map<UUID, List<LootBoxBlockEntity.Entry>> COPIED = new ConcurrentHashMap<>();
    /** Added to the clock (for the tests). */
    private static long ahead;

    static long now() {
        return System.currentTimeMillis() + ahead;
    }

    /** The boxes' clock moved on (for the tests). */
    public static void pass(long seconds) {
        ahead += seconds * 1000;
    }

    static long left(long openedAt, int every) {
        return openedAt == 0 ? 0 : every <= 0 ? -1 : Math.max(0, (openedAt + every * 1000L - now() + 999) / 1000);
    }

    static boolean staff(ServerPlayer p) {
        return p.hasPermissions(RpConfig.get(RpConfig.HORROR_PERMISSION, 2));
    }

    // ---------------------------------------------------------------- all of them

    public static LootBoxes get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(LootBoxes::new, LootBoxes::load, null), NAME);
    }

    private static LootBoxes load(CompoundTag tag, HolderLookup.Provider registries) {
        LootBoxes all = new LootBoxes();
        for (Tag t : tag.getList("coffres", Tag.TAG_COMPOUND)) {
            Info i = Info.read((CompoundTag) t);
            all.boxes.put(key(i.dim, i.pos), i);
        }
        return all;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        boxes.values().forEach(i -> list.add(i.write()));
        tag.put("coffres", list);
        return tag;
    }

    private static String key(String dim, BlockPos pos) {
        return dim + "|" + pos.asLong();
    }

    void note(LootBoxBlockEntity box, ServerLevel level) {
        Info i = new Info(level.dimension().location().toString(), box.getBlockPos().immutable(), box.name, box.entries.size(), box.every, box.openedAt);
        if (!i.equals(boxes.put(key(i.dim, i.pos), i))) {
            setDirty();
        }
    }

    void forget(ResourceKey<Level> dim, BlockPos pos) {
        if (boxes.remove(key(dim.location().toString(), pos)) != null) {
            setDirty();
        }
    }

    public List<Info> all() {
        return new ArrayList<>(boxes.values());
    }

    // ---------------------------------------------------------------- the commands

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        OpCommands.op(event.getDispatcher(), Commands.literal("lootbox").requires(s -> s.hasPermission(RpConfig.get(RpConfig.HORROR_PERMISSION, 2)))
                .then(Commands.literal("edit").executes(c -> edit(c.getSource())))
                .then(Commands.literal("list").executes(c -> list(c.getSource()))));
    }

    private static int edit(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer p = source.getPlayerOrException();
        LootBoxBlockEntity box = before(p);
        if (box == null) {
            source.sendFailure(Component.translatable(P + "none_here"));
            return 0;
        }
        edit(p, box, true);
        return 1;
    }

    /** The box {@code p} looks at, or the nearest one within a few steps. */
    @Nullable
    static LootBoxBlockEntity before(ServerPlayer p) {
        HitResult hit = p.pick(REACH, 1, false);
        if (hit instanceof BlockHitResult b && p.level().getBlockEntity(b.getBlockPos()) instanceof LootBoxBlockEntity box) {
            return box;
        }
        LootBoxBlockEntity best = null;
        int r = (int) NEAR;
        for (BlockPos at : BlockPos.betweenClosed(p.blockPosition().offset(-r, -r, -r), p.blockPosition().offset(r, r, r))) {
            if (p.level().getBlockEntity(at) instanceof LootBoxBlockEntity box && (best == null || at.distSqr(p.blockPosition()) < best.getBlockPos().distSqr(p.blockPosition()))) {
                best = box;
            }
        }
        return best;
    }

    private static int list(CommandSourceStack source) {
        List<Info> all = get(source.getServer()).all();
        if (source.getPlayer() != null) {
            PacketDistributor.sendToPlayer(source.getPlayer(), listing(source.getPlayer(), true));
        } else {
            source.sendSuccess(() -> Component.translatable(P + "count", all.size()), false);
            for (Info i : all) {
                source.sendSuccess(() -> Component.literal(i.name + "  " + i.pos.toShortString() + "  " + i.dim), false);
            }
        }
        return all.size();
    }

    /** {@code seconds} as one says it: 45 s, 12 min, 3 h 20, 2 j 4 h. */
    public static MutableComponent time(long seconds) {
        long m = seconds / 60, h = m / 60, d = h / 24;
        return seconds < 60 ? Component.translatable(P + "time.s", seconds) : m < 60 ? Component.translatable(P + "time.m", m)
                : h < 24 ? Component.translatable(P + "time.h", h, String.format(java.util.Locale.ROOT, "%02d", m % 60)) : Component.translatable(P + "time.d", d, h % 24);
    }

    // ---------------------------------------------------------------- packets

    /** Opens (or, not {@code open}, brings up to date) the page of a box for {@code p}. */
    static void edit(ServerPlayer p, LootBoxBlockEntity box, boolean open) {
        List<Row> rows = new ArrayList<>();
        box.entries.forEach(e -> rows.add(new Row(e.stack, e.count, e.chance)));
        PacketDistributor.sendToPlayer(p, new View(open, dim(box), box.getBlockPos(), box.name, box.every,
                box.secondsLeft(), COPIED.containsKey(p.getUUID()), rows));
    }

    private static String dim(LootBoxBlockEntity box) {
        return box.getLevel() == null ? "" : box.getLevel().dimension().location().toString();
    }

    private static Listing listing(ServerPlayer p, boolean open) {
        List<Seen> out = new ArrayList<>();
        for (Info i : get(p.server).all()) {
            out.add(new Seen(i.dim, i.pos, i.name, i.entries, i.every, left(i.openedAt, i.every)));
        }
        // The nearest first, those of other worlds last
        String here = p.level().dimension().location().toString();
        out.sort(java.util.Comparator.comparing((Seen s) -> !s.dim.equals(here)).thenComparing(Seen::dim).thenComparingDouble(s -> s.pos.distSqr(p.blockPosition())));
        return new Listing(open, out);
    }

    public record Row(ItemStack stack, int count, double chance) {}

    /** A box as the list shows it; {@code left}: see {@link LootBoxBlockEntity#secondsLeft}. */
    public record Seen(String dim, BlockPos pos, String name, int entries, int every, long left) {}

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> payload(String name) {
        return new CustomPacketPayload.Type<>(ArcanesOublies.id("lootbox_" + name));
    }

    public record View(boolean open, String dim, BlockPos pos, String name, int every, long left, boolean copied, List<Row> rows) implements CustomPacketPayload {
        public static final Type<View> TYPE = payload("view");
        public static final StreamCodec<RegistryFriendlyByteBuf, View> CODEC = CustomPacketPayload.codec(View::write, View::read);

        private void write(RegistryFriendlyByteBuf b) {
            b.writeBoolean(open);
            b.writeUtf(dim);
            b.writeBlockPos(pos);
            b.writeUtf(name);
            b.writeVarInt(every);
            b.writeLong(left);
            b.writeBoolean(copied);
            b.writeVarInt(rows.size());
            for (Row r : rows) {
                ItemStack.OPTIONAL_STREAM_CODEC.encode(b, r.stack);
                b.writeVarInt(r.count);
                b.writeDouble(r.chance);
            }
        }

        private static View read(RegistryFriendlyByteBuf b) {
            boolean open = b.readBoolean();
            String dim = b.readUtf();
            BlockPos pos = b.readBlockPos();
            String name = b.readUtf();
            int every = b.readVarInt();
            long left = b.readLong();
            boolean copied = b.readBoolean();
            List<Row> rows = new ArrayList<>();
            for (int n = Math.min(b.readVarInt(), LootBoxBlockEntity.MOST); n > 0; n--) {
                rows.add(new Row(ItemStack.OPTIONAL_STREAM_CODEC.decode(b), b.readVarInt(), b.readDouble()));
            }
            return new View(open, dim, pos, name, every, left, copied, rows);
        }

        @Override
        public Type<View> type() {
            return TYPE;
        }
    }

    public record Listing(boolean open, List<Seen> boxes) implements CustomPacketPayload {
        public static final Type<Listing> TYPE = payload("listing");
        public static final StreamCodec<RegistryFriendlyByteBuf, Listing> CODEC = CustomPacketPayload.codec(Listing::write, Listing::read);

        private void write(RegistryFriendlyByteBuf b) {
            b.writeBoolean(open);
            b.writeVarInt(boxes.size());
            for (Seen s : boxes) {
                b.writeUtf(s.dim);
                b.writeBlockPos(s.pos);
                b.writeUtf(s.name);
                b.writeVarInt(s.entries);
                b.writeVarInt(s.every);
                b.writeLong(s.left);
            }
        }

        private static Listing read(RegistryFriendlyByteBuf b) {
            boolean open = b.readBoolean();
            List<Seen> out = new ArrayList<>();
            for (int n = b.readVarInt(); n > 0; n--) {
                out.add(new Seen(b.readUtf(), b.readBlockPos(), b.readUtf(), b.readVarInt(), b.readVarInt(), b.readLong()));
            }
            return new Listing(open, out);
        }

        @Override
        public Type<Listing> type() {
            return TYPE;
        }
    }

    /** What a game master does: {@code op} on the box at {@code pos} of {@code dim} (or on its thing number {@code index}). */
    public record Up(String op, String dim, BlockPos pos, int index, double value, String text) implements CustomPacketPayload {
        public static final Type<Up> TYPE = payload("up");
        public static final StreamCodec<RegistryFriendlyByteBuf, Up> CODEC = CustomPacketPayload.codec(Up::write,
                b -> new Up(b.readUtf(16), b.readUtf(256), b.readBlockPos(), b.readVarInt(), b.readDouble(), b.readUtf(64)));

        private void write(RegistryFriendlyByteBuf b) {
            b.writeUtf(op, 16);
            b.writeUtf(dim, 256);
            b.writeBlockPos(pos);
            b.writeVarInt(index);
            b.writeDouble(value);
            b.writeUtf(text, 64);
        }

        @Override
        public Type<Up> type() {
            return TYPE;
        }
    }

    public static void payloads(PayloadRegistrar r) {
        r.playToClient(View.TYPE, View.CODEC, (v, c) -> c.enqueueWork(() -> com.waylays.arcanes.rp.lootbox.client.LootBoxScreens.show(v)));
        r.playToClient(Listing.TYPE, Listing.CODEC, (v, c) -> c.enqueueWork(() -> com.waylays.arcanes.rp.lootbox.client.LootBoxScreens.show(v)));
        r.playToServer(Up.TYPE, Up.CODEC, (u, c) -> c.enqueueWork(() -> {
            if (c.player() instanceof ServerPlayer p) {
                act(p, u);
            }
        }));
    }

    /** What a game master asked; nothing for anyone else. */
    public static void act(ServerPlayer p, Up u) {
        if (!staff(p)) {
            return;
        }
        ResourceLocation id = ResourceLocation.tryParse(u.dim);
        ServerLevel level = id == null ? null : p.server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        // Only where a box is known to be: no place is loaded for anything else
        if (level == null || !get(p.server).boxes.containsKey(key(u.dim, u.pos)) || !(level.getBlockEntity(u.pos) instanceof LootBoxBlockEntity box)) {
            if (level != null) {
                get(p.server).forget(level.dimension(), u.pos);
            }
            p.displayClientMessage(Component.translatable(P + "gone").withStyle(ChatFormatting.RED), false);
            PacketDistributor.sendToPlayer(p, listing(p, false));
            return;
        }
        LootBoxBlockEntity.Entry entry = u.index >= 0 && u.index < box.entries.size() ? box.entries.get(u.index) : null;
        boolean answer = false;
        switch (u.op) {
            case "go" -> {
                Vec3 to = Vec3.atBottomCenterOf(beside(level, u.pos, level.getBlockState(u.pos)));
                Vec3 look = Vec3.atCenterOf(u.pos).subtract(to.add(0, p.getEyeHeight(), 0));
                p.teleportTo(level, to.x, to.y, to.z, (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90, (float) -(Mth.atan2(look.y, look.horizontalDistance()) * Mth.RAD_TO_DEG));
                return;
            }
            case "open" -> {
                edit(p, box, true);
                return;
            }
            case "add" -> {
                ItemStack held = u.index >= 0 && u.index < p.getInventory().getContainerSize() ? p.getInventory().getItem(u.index) : ItemStack.EMPTY;
                if (!held.isEmpty() && box.entries.size() < LootBoxBlockEntity.MOST) {
                    box.entries.add(new LootBoxBlockEntity.Entry(held, held.getCount(), 100));
                }
                answer = true;
            }
            case "remove" -> {
                if (entry != null) {
                    box.entries.remove(u.index);
                }
                answer = true;
            }
            case "chance" -> {
                if (entry != null) {
                    entry.chance(u.value);
                }
            }
            case "count" -> {
                if (entry != null) {
                    entry.count((int) u.value);
                }
            }
            case "name" -> box.name = u.text.strip();
            case "every" -> box.every = Mth.clamp((int) u.value, 0, LootBoxBlockEntity.LONGEST);
            case "renew" -> {
                box.renew();
                answer = true;
            }
            case "copy" -> {
                List<LootBoxBlockEntity.Entry> kept = new ArrayList<>();
                box.entries.forEach(e -> kept.add(new LootBoxBlockEntity.Entry(e.stack, e.count, e.chance)));
                COPIED.put(p.getUUID(), kept);
                answer = true;
            }
            case "paste" -> {
                for (LootBoxBlockEntity.Entry e : COPIED.getOrDefault(p.getUUID(), List.of())) {
                    if (box.entries.size() < LootBoxBlockEntity.MOST) {
                        box.entries.add(new LootBoxBlockEntity.Entry(e.stack, e.count, e.chance));
                    }
                }
                answer = true;
            }
            default -> {
                return;
            }
        }
        box.changed();
        if (answer) {
            edit(p, box, false);
        }
    }

    /** The box at {@code pos} opened by {@code p} without a screen, or null if there is nothing to take in it (for the tests). */
    @Nullable
    public static net.minecraft.world.inventory.AbstractContainerMenu menu(ServerPlayer p, BlockPos pos) {
        if (!(p.level().getBlockEntity(pos) instanceof LootBoxBlockEntity box)) {
            return null;
        }
        box.rollIfNew();
        return box.contents.isEmpty() ? null : new LootBoxMenu(1, p.getInventory(), box);
    }

    /** Where to stand to see the box: before it, or else beside it, or on it. */
    private static BlockPos beside(ServerLevel level, BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        List<BlockPos> spots = new ArrayList<>();
        if (state.hasProperty(LootBoxBlock.FACING)) {
            var front = state.getValue(LootBoxBlock.FACING);
            spots.add(pos.relative(front, 2));
            spots.add(pos.relative(front));
        }
        for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            spots.add(pos.relative(d));
        }
        for (BlockPos at : spots) {
            if (level.getBlockState(at).getCollisionShape(level, at).isEmpty() && level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty()
                    && !level.getBlockState(at.below()).getCollisionShape(level, at.below()).isEmpty()) {
                return at;
            }
        }
        return pos.above();
    }
}
