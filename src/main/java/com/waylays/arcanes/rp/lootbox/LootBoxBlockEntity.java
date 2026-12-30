package com.waylays.arcanes.rp.lootbox;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestLidController;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * What a loot box holds: the list a game master made (each thing exactly as it was in their hands, how many of it, and how likely it is to be there), and what is
 * in it now. It is drawn the first time the box is opened; {@link #every} seconds later whatever is left is taken away and the box is new again. That time goes by
 * on the clock, so also while nobody is there or the server is off.
 */
public class LootBoxBlockEntity extends BlockEntity {
    static final int SLOTS = 27, MOST = 54;
    /** A year. */
    static final int LONGEST = 365 * 86400;

    /** One thing that may be in it: {@code stack} (one of it), {@code count} of them, {@code chance} times out of a hundred. */
    public static final class Entry {
        public final ItemStack stack;
        public int count;
        public double chance;

        public Entry(ItemStack stack, int count, double chance) {
            this.stack = stack.copyWithCount(1);
            count(count);
            chance(chance);
        }

        public void count(int to) {
            count = Mth.clamp(to, 1, 64);
        }

        public void chance(double to) {
            chance = Double.isFinite(to) ? Mth.clamp(to, 0, 100) : 0;
        }
    }

    final List<Entry> entries = new ArrayList<>();
    String name = "";
    /** Seconds until it is new again once opened; 0: never. */
    int every = 3600;
    /** When it was first opened since it is new (ms, on the clock); 0: not yet. */
    long openedAt;
    final SimpleContainer contents = new SimpleContainer(SLOTS);
    private int openers;
    private boolean loading;
    private final ChestLidController lid = new ChestLidController();

    public LootBoxBlockEntity(BlockPos pos, BlockState state) {
        super(LootBoxes.TYPE.get(), pos, state);
        contents.addListener(c -> {
            if (!loading) {
                changed();
            }
        });
    }

    public Component title() {
        return name.isEmpty() ? Component.translatable("block.arcanes_oublies.loot_box") : Component.literal(name.replace('&', '\u00A7'));
    }

    // ---------------------------------------------------------------- what is in it

    /** The first to open it since it is new: what is in it is drawn. */
    void rollIfNew() {
        if (openedAt != 0 || entries.isEmpty() || level == null) {
            return;
        }
        openedAt = LootBoxes.now();
        fill(level.random);
        changed();
    }

    private void fill(RandomSource random) {
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < SLOTS; i++) {
            free.add(i);
        }
        Collections.shuffle(free, new java.util.Random(random.nextLong()));
        loading = true;
        contents.clearContent();
        for (Entry e : entries) {
            if (random.nextDouble() * 100 >= e.chance) {
                continue;
            }
            for (int left = e.count; left > 0 && !free.isEmpty(); ) {
                int n = Math.min(left, e.stack.getMaxStackSize());
                contents.setItem(free.remove(free.size() - 1), e.stack.copyWithCount(n));
                left -= n;
            }
        }
        loading = false;
    }

    /** New again, what was left in it gone. Whoever has it open sees it fill. */
    void renew() {
        loading = true;
        contents.clearContent();
        loading = false;
        openedAt = 0;
        if (openers > 0) {
            rollIfNew();
        }
        changed();
    }

    /** How long until it is new again (seconds); 0: it is; -1: it never will be. */
    public long secondsLeft() {
        return LootBoxes.left(openedAt, every);
    }

    /** Anything in it changed: saved, its dot shown or not, the list of all of them told. */
    void changed() {
        setChanged();
        if (level instanceof ServerLevel server && !isRemoved()) {
            boolean full = openedAt == 0 ? !entries.isEmpty() : !contents.isEmpty();
            BlockState state = getBlockState();
            if (state.hasProperty(LootBoxBlock.FULL) && state.getValue(LootBoxBlock.FULL) != full) {
                server.setBlock(worldPosition, state.setValue(LootBoxBlock.FULL, full), 3);
            }
            LootBoxes.get(server.getServer()).note(this, server);
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel server) {
            LootBoxes.get(server.getServer()).note(this, server);
        }
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, LootBoxBlockEntity box) {
        if ((level.getGameTime() + pos.asLong()) % 20 == 0) {
            box.due();
        }
    }

    /** New again if its time is up. */
    public void due() {
        if (openedAt != 0 && secondsLeft() == 0 && level instanceof ServerLevel server) {
            BlockPos pos = worldPosition;
            renew();
            server.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1, .8f);
        }
    }

    // ---------------------------------------------------------------- its lid

    /** One more (or one less) has it open. */
    void seen(int by) {
        if (level == null || level.isClientSide || isRemoved()) {
            return;
        }
        int before = openers;
        openers = Math.max(0, openers + by);
        if (before == 0 != (openers == 0)) {
            level.playSound(null, worldPosition, openers > 0 ? SoundEvents.CHEST_OPEN : SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, .6f, .85f + level.random.nextFloat() * .1f);
        }
        level.blockEvent(worldPosition, getBlockState().getBlock(), 1, openers);
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (id == 1) {
            lid.shouldBeOpen(param > 0);
            return true;
        }
        return super.triggerEvent(id, param);
    }

    static void clientTick(Level level, BlockPos pos, BlockState state, LootBoxBlockEntity box) {
        box.lid.tickLid();
    }

    /** How far its lid is open (0 to 1). */
    public float open(float pt) {
        return lid.getOpenness(pt);
    }

    // ---------------------------------------------------------------- saved

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        loading = true;
        name = tag.getString("nom");
        every = tag.contains("recharge") ? Mth.clamp(tag.getInt("recharge"), 0, LONGEST) : 3600;
        openedAt = tag.getLong("ouvert");
        entries.clear();
        for (Tag t : tag.getList("butin", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            ItemStack stack = ItemStack.parseOptional(registries, c.getCompound("objet"));
            if (!stack.isEmpty() && entries.size() < MOST) {
                entries.add(new Entry(stack, c.getInt("nombre"), c.getDouble("chance")));
            }
        }
        contents.clearContent();
        ContainerHelper.loadAllItems(tag.getCompound("contenu"), contents.getItems(), registries);
        loading = false;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("nom", name);
        tag.putInt("recharge", every);
        tag.putLong("ouvert", openedAt);
        ListTag list = new ListTag();
        for (Entry e : entries) {
            CompoundTag c = new CompoundTag();
            c.put("objet", e.stack.save(registries));
            c.putInt("nombre", e.count);
            c.putDouble("chance", e.chance);
            list.add(c);
        }
        tag.put("butin", list);
        tag.put("contenu", ContainerHelper.saveAllItems(new CompoundTag(), contents.getItems(), registries));
    }
}
