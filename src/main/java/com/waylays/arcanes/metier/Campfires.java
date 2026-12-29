package com.waylays.arcanes.metier;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Campfires. One is not simply set down: in survival its flame has to be made, wood spun against wood until it catches (a
 * minigame, {@code FireGame}); the campfire is set there, lit, if a flame came, and kept in the bag if not. By a lit one (5
 * blocks), a player gets a heart back every 12 seconds. All of it is set in /arcanes metiers, "Feu de camp" ({@link
 * MetierDefs.FireSettings}).
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class Campfires {
    static final String ID = "arcanes:feu_de_camp";

    /** A campfire a player wants set down: asked for while it was being placed, begun once that is undone. */
    private record Wish(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state) {}

    private static final List<Wish> WISHES = new ArrayList<>();
    /** The seconds each player has rested by a fire since the last heart it gave. */
    private static final Map<UUID, Integer> RESTED = new HashMap<>();

    private Campfires() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        BlockState state = event.getPlacedBlock();
        if (!MetierDefs.get().campfire.minigame || !(state.getBlock() instanceof CampfireBlock) || !state.getValue(CampfireBlock.LIT)
                || !(event.getEntity() instanceof ServerPlayer player) || player.isCreative()) {
            return;
        }
        event.setCanceled(true);
        WISHES.add(new Wish(player, player.serverLevel(), event.getPos().immutable(), state));
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        if (WISHES.isEmpty()) {
            return;
        }
        List<Wish> now = List.copyOf(WISHES);
        WISHES.clear();
        for (Wish w : now) {
            // Their game thought the campfire set down, and gone from the bag
            w.player().inventoryMenu.sendAllDataToRemote();
            begin(w.player(), w.level(), w.pos(), w.state());
        }
    }

    /** Opens the minigame; whether it did. */
    public static boolean begin(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state) {
        if (player.isRemoved() || MetierService.sessionOf(player) >= 0) {
            return false;
        }
        MetierDefs.FireSettings set = MetierDefs.get().campfire;
        MetierService.begin(player, level, pos, state, ID, MetierDefs.Game.FIRE, -1, null, set.difficulty, new ItemStack(state.getBlock().asItem()),
                ItemStack.EMPTY, List.of(), Component.translatable("metier.arcanes_oublies.fire.title").getString(),
                Component.translatable("metier.arcanes_oublies.fire.sub").getString(), (float) set.perfectAt, (float) set.criticalBelow);
        return true;
    }

    static void settle(ServerPlayer player, int session, ServerLevel level, BlockPos pos, BlockState state, float score, boolean critical, boolean tooFast) {
        int slot = slot(player.getInventory(), state.getBlock().asItem());
        if (player.level() != level || player.distanceToSqr(pos.getCenter()) > MetierService.MAX_DISTANCE * MetierService.MAX_DISTANCE
                || !level.getBlockState(pos).canBeReplaced() || !level.isUnobstructed(state, pos, net.minecraft.world.phys.shapes.CollisionContext.empty())) {
            PacketDistributor.sendToPlayer(player, new MetierNet.Stop(session, "metier.arcanes_oublies.stop.gone"));
            return;
        }
        if (slot < 0) {
            PacketDistributor.sendToPlayer(player, new MetierNet.Stop(session, "metier.arcanes_oublies.missing"));
            return;
        }
        MetierDefs.FireSettings set = MetierDefs.get().campfire;
        MetierDefs.Outcome outcome = critical || tooFast || score < set.criticalBelow ? MetierDefs.Outcome.CRITICAL
                : score >= set.perfectAt ? MetierDefs.Outcome.PERFECT : MetierDefs.Outcome.PARTIAL;
        if (outcome == MetierDefs.Outcome.CRITICAL) {
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .6f, 1.2f);
        } else {
            ItemStack stack = player.getInventory().getItem(slot);
            level.setBlock(pos, state, Block.UPDATE_ALL_IMMEDIATE);
            state.getBlock().setPlacedBy(level, pos, state, player, stack);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1, .8f);
            level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, .7f, 1.1f);
            level.sendParticles(ParticleTypes.FLAME, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 14, .2, .15, .2, .02);
        }
        PacketDistributor.sendToPlayer(player, new MetierNet.Outcome(session, outcome.ordinal(), List.of(), 0));
    }

    private static int slot(Inventory inv, Item item) {
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(item)) {
                return i;
            }
        }
        return -1;
    }

    // ---------------------------------------------------------------- resting by it

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer p && p.tickCount % 20 == 0) {
            rest(p, 1);
        }
    }

    /** {@code seconds} more spent by {@code p} where they are; a heart if that makes enough by a fire. */
    public static void rest(ServerPlayer p, int seconds) {
        MetierDefs.FireSettings set = MetierDefs.get().campfire;
        if (set.hearts <= 0 || !p.isAlive() || p.isSpectator() || p.getHealth() >= p.getMaxHealth() || !near(p, set.radius)) {
            RESTED.remove(p.getUUID());
            return;
        }
        int rested = RESTED.merge(p.getUUID(), seconds, Integer::sum);
        if (rested >= set.seconds) {
            RESTED.remove(p.getUUID());
            p.heal((float) (set.hearts * 2));
            p.serverLevel().sendParticles(ParticleTypes.HEART, p.getX(), p.getEyeY() + .5, p.getZ(), 1, .2, .1, .2, 0);
        }
    }

    private static boolean near(ServerPlayer p, double radius) {
        int r = (int) Math.ceil(radius);
        for (BlockPos pos : BlockPos.betweenClosed(p.blockPosition().offset(-r, -r, -r), p.blockPosition().offset(r, r, r))) {
            BlockState s = p.level().getBlockState(pos);
            if (s.getBlock() instanceof CampfireBlock && s.getValue(CampfireBlock.LIT) && pos.getCenter().distanceToSqr(p.position().add(0, .5, 0)) <= radius * radius) {
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        RESTED.remove(event.getEntity().getUUID());
    }
}
