package com.waylays.arcanes.gametest;

import com.mojang.authlib.GameProfile;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.metier.Deposits;
import com.waylays.arcanes.metier.Grindstone;
import com.waylays.arcanes.metier.MetierDefs;
import com.waylays.arcanes.metier.MetierService;
import com.waylays.arcanes.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

/**
 * Server-side checks run by CI for the trades: the five default trades are there, a minigame on copper ore can only
 * be started with one of its pickaxes, and its outcome is settled as set (perfect: 2 to 3 ore and 1 durability;
 * partial: 1 ore and 1; critical failure: no ore and 5), the ore turns to cobblestone and comes back, survival players
 * cannot break it, and a station's recipe takes its ingredients and gives its result.
 */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class MetierGameTests {
    private static final BlockPos ORE = new BlockPos(2, 2, 2);

    private MetierGameTests() {}

    private static ServerPlayer player(GameTestHelper helper, ItemStack held) {
        ServerPlayer p = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "metier_tester"));
        BlockPos at = helper.absolutePos(new BlockPos(2, 2, 4));
        p.setPos(at.getX() + .5, at.getY(), at.getZ() + .5);
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        return p;
    }

    /** Copper ore placed, a minigame started on it and settled with {@code score}; returns the player. */
    private static ServerPlayer mine(GameTestHelper helper, ItemStack pick, float score, boolean critical) {
        helper.setBlock(ORE, Blocks.COPPER_ORE);
        ServerPlayer p = player(helper, pick);
        BlockPos pos = helper.absolutePos(ORE);
        helper.assertTrue(MetierService.startForTest(p, pos), "the minigame did not start with " + pick.getHoverName().getString());
        helper.assertTrue(MetierService.sessionOf(p) >= 0, "no session going on");
        MetierService.finishForTest(p, score, critical);
        helper.assertTrue(MetierService.sessionOf(p) < 0, "the session was not settled");
        return p;
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void theFiveTradesAreThere(GameTestHelper helper) {
        helper.assertTrue(MetierDefs.forBlock(Blocks.COPPER_ORE.defaultBlockState()) != null, "no trade on copper ore");
        helper.assertTrue(MetierDefs.forBlock(Blocks.COPPER_ORE.defaultBlockState()).game == MetierDefs.Game.MINING, "copper ore is not mined");
        helper.assertTrue(MetierDefs.forBlock(Blocks.TORCHFLOWER.defaultBlockState()).game == MetierDefs.Game.HARVEST, "torchflowers are not gathered");
        MetierDefs.Def craft = MetierDefs.forBlock(Blocks.CRAFTING_TABLE.defaultBlockState());
        helper.assertTrue(craft != null && craft.isStation() && craft.game == MetierDefs.Game.ASSEMBLY, "the crafting table is not a station");
        helper.assertTrue(MetierDefs.forBlock(Blocks.SMITHING_TABLE.defaultBlockState()).game == MetierDefs.Game.FORGE, "the smithing table does not forge");
        MetierDefs.Def still = MetierDefs.forBlock(ModBlocks.ALEMBIC.get().defaultBlockState());
        helper.assertTrue(still != null && still.game == MetierDefs.Game.DISTILL, "the alembic does not distill");
        for (MetierDefs.Game work : new MetierDefs.Game[] {MetierDefs.Game.MORTAR, MetierDefs.Game.DOSE}) {
            helper.assertTrue(still.recipes.stream().anyMatch(r -> r.game == work), "the alchemist has nothing to play " + work + " with");
        }
        // An alembic from before: its two new recipes added once, its own kept
        MetierDefs.Config v5 = MetierDefs.copy(MetierDefs.defaults());
        v5.version = 5;
        MetierDefs.Def alchemist = v5.metiers.stream().filter(d -> d.id.equals("alchimie")).findFirst().orElseThrow();
        alchemist.recipes.removeIf(r -> r.game == MetierDefs.Game.MORTAR || r.game == MetierDefs.Game.DOSE);
        int brews = alchemist.recipes.size();
        MetierDefs.upgrade(v5);
        MetierDefs.upgrade(v5);
        helper.assertTrue(alchemist.recipes.size() == brews + 2, "an alembic from before did not get its two recipes once: " + alchemist.recipes.size());
        MetierDefs.Def saw = MetierDefs.forBlock(Blocks.STONECUTTER.defaultBlockState());
        helper.assertTrue(saw != null && saw.isStation() && saw.game == MetierDefs.Game.CARPENTRY, "the stonecutter is not the carpenter's saw");
        MetierDefs.Def medic = MetierDefs.forBlock(ModBlocks.MEDICAL_TABLE.get().defaultBlockState());
        helper.assertTrue(medic != null && medic.isStation() && medic.game == MetierDefs.Game.MEDICINE, "the medical table is not the healers' station");
        // Earth gathering (sifted) and the kitchen (stirring and chopping, each recipe its own)
        MetierDefs.Def earth = MetierDefs.forBlock(Blocks.CLAY.defaultBlockState());
        helper.assertTrue(earth != null && !earth.isStation() && earth.game == MetierDefs.Game.EARTH, "clay is not gathered from the earth");
        MetierDefs.Def kitchen = MetierDefs.forBlock(Blocks.SMOKER.defaultBlockState());
        helper.assertTrue(kitchen != null && kitchen.isStation() && kitchen.game == MetierDefs.Game.STIR, "the smoker is not the kitchen");
        helper.assertTrue(kitchen.recipes.stream().anyMatch(r -> r.game == MetierDefs.Game.HEAT), "the kitchen has nothing to heat");
        for (MetierDefs.Game dish : new MetierDefs.Game[] {MetierDefs.Game.CUT, MetierDefs.Game.MIX, MetierDefs.Game.PLATE}) {
            helper.assertTrue(kitchen.recipes.stream().anyMatch(r -> r.game == dish), "the kitchen has nothing to play " + dish + " with");
        }
        MetierDefs.Def peonies = MetierDefs.forBlock(Blocks.PEONY.defaultBlockState());
        helper.assertTrue(peonies != null && !peonies.isStation() && peonies.game == MetierDefs.Game.PEONY, "peonies are not gathered with their own minigame");
        // A kitchen from before: its three new dishes added, its own recipes kept
        MetierDefs.Config v4 = MetierDefs.copy(MetierDefs.defaults());
        v4.version = 4;
        v4.metiers.removeIf(d -> d.id.equals("cueillette_pivoine"));
        MetierDefs.Def cook = v4.metiers.stream().filter(d -> d.id.equals("cuisine")).findFirst().orElseThrow();
        cook.recipes.removeIf(r -> r.game == MetierDefs.Game.CUT || r.game == MetierDefs.Game.MIX || r.game == MetierDefs.Game.PLATE);
        int dishes = cook.recipes.size();
        MetierDefs.upgrade(v4);
        MetierDefs.upgrade(v4);
        helper.assertTrue(cook.recipes.size() == dishes + 3 && v4.metiers.stream().filter(d -> d.id.equals("cueillette_pivoine")).count() == 1,
                "a kitchen from before did not get its three dishes once: " + cook.recipes.size());
        ItemStack poultice = MetierDefs.stack(medic.recipes.get(0).partial.get(0), 1, helper.getLevel().registryAccess());
        helper.assertTrue(poultice.is(Items.SUSPICIOUS_STEW) && poultice.has(DataComponents.SUSPICIOUS_STEW_EFFECTS), "the poultice lost its effect: " + poultice);
        // A file from before the two new trades gets them, and keeps its own
        MetierDefs.Config old = new MetierDefs.Config();
        old.version = 1;
        MetierDefs.Def mine = new MetierDefs.Def();
        mine.id = "ma_mine";
        old.metiers.add(mine);
        MetierDefs.upgrade(old);
        helper.assertTrue(old.metiers.size() == 6 && old.metiers.get(0).id.equals("ma_mine") && old.version == MetierDefs.VERSION,
                "an old file was not brought up to date: " + old.metiers.stream().map(d -> d.id).toList());
        // A file of 1.8.0: the healers' golden apple becomes the antidote, the rest of the trade kept
        MetierDefs.Config v2 = MetierDefs.copy(MetierDefs.defaults());
        v2.version = 2;
        MetierDefs.Def healers = v2.metiers.stream().filter(d -> d.id.equals("medecine")).findFirst().orElseThrow();
        MetierDefs.Recipe apple = new MetierDefs.Recipe();
        apple.name = "Pomme de vie";
        healers.recipes.set(2, apple);
        healers.name = "Mes soigneurs";
        MetierDefs.upgrade(v2);
        helper.assertTrue(healers.recipes.get(2).name.equals("Antidote au miel") && healers.name.equals("Mes soigneurs"),
                "the 1.8.0 healers' table was not brought up to date: " + healers.recipes.get(2).name);
        // A recipe with its own minigame keeps it through the file
        MetierDefs.Config own = MetierDefs.copy(MetierDefs.defaults());
        own.metiers.get(2).recipes.get(0).game = MetierDefs.Game.DISTILL;
        helper.assertTrue(MetierDefs.fromJson(MetierDefs.toJson(own)).metiers.get(2).recipes.get(0).game == MetierDefs.Game.DISTILL,
                "a recipe's own minigame was lost");
        // The file's round trip, and an item with data
        MetierDefs.Config again = MetierDefs.fromJson(MetierDefs.toJson(MetierDefs.get()));
        helper.assertTrue(again.metiers.size() == MetierDefs.all().size(), "the trades do not survive their JSON");
        MetierDefs.Def forge = MetierDefs.byId("forge");
        helper.assertTrue(forge != null, "no forge trade");
        ItemStack blade = MetierDefs.stack(forge.recipes.get(0).perfect.get(0), 1, helper.getLevel().registryAccess());
        helper.assertTrue(blade.is(Items.IRON_SWORD) && blade.isEnchanted() && blade.has(DataComponents.CUSTOM_NAME),
                "the master's blade lost its enchantment or name: " + blade);
        helper.succeed();
    }

    /** A peony is two blocks tall: gathered by its top as by its foot, both go, nothing drops, and both come back. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void aPeonyIsGatheredWhole(GameTestHelper helper) {
        BlockPos foot = helper.absolutePos(ORE);
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        level.setBlock(foot.below(), Blocks.GRASS_BLOCK.defaultBlockState(), 3);
        level.setBlock(foot, Blocks.AIR.defaultBlockState(), 3);
        net.minecraft.world.level.block.DoublePlantBlock.placeAt(level, Blocks.PEONY.defaultBlockState(), foot, 3);
        ServerPlayer p = player(helper, ItemStack.EMPTY);
        helper.assertTrue(MetierService.startForTest(p, foot.above()), "the peony's top does not start its minigame");
        MetierService.finishForTest(p, .95f, false);
        helper.assertTrue(p.getInventory().countItem(Items.PEONY) >= 2, "a perfect gathering gives 2 to 3 peonies");
        helper.assertTrue(level.getBlockState(foot).is(Blocks.SHORT_GRASS) && level.getBlockState(foot.above()).isAir(),
                "the peony gathered left " + level.getBlockState(foot) + " and " + level.getBlockState(foot.above()));
        helper.assertTrue(level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(foot).inflate(2),
                e -> e.getItem().is(Items.PEONY)).isEmpty(), "the peony gathered dropped one more");
        Deposits.Spent spent = Deposits.get(level.getServer()).spent(level.dimension(), foot);
        helper.assertTrue(spent != null, "the peony gathered is not remembered by its foot");
        MetierService.restore(level, foot, Blocks.PEONY.defaultBlockState());
        helper.assertTrue(level.getBlockState(foot).is(Blocks.PEONY) && level.getBlockState(foot.above()).is(Blocks.PEONY), "the peony did not come back whole");
        Deposits.get(level.getServer()).forget(level.dimension(), foot);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void aPerfectStrikeGivesTwoOrThreeOre(GameTestHelper helper) {
        ServerPlayer p = mine(helper, new ItemStack(Items.IRON_PICKAXE), .97f, false);
        int ore = p.getInventory().countItem(Items.RAW_COPPER);
        helper.assertTrue(ore >= 2 && ore <= 3, "a perfect result gives 2 to 3 raw copper, got " + ore);
        helper.assertTrue(p.getMainHandItem().getDamageValue() == 1, "a perfect result costs 1 durability, cost " + p.getMainHandItem().getDamageValue());
        helper.assertBlockPresent(Blocks.COBBLESTONE, ORE);
        helper.assertTrue(Deposits.get(helper.getLevel().getServer()).spent(helper.getLevel().dimension(), helper.absolutePos(ORE)) != null,
                "the worked-out deposit is not remembered");
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void aPartialStrikeGivesOneOre(GameTestHelper helper) {
        ServerPlayer p = mine(helper, new ItemStack(Items.IRON_PICKAXE), .5f, false);
        helper.assertTrue(p.getInventory().countItem(Items.RAW_COPPER) == 1, "a partial result gives 1 raw copper");
        helper.assertTrue(p.getMainHandItem().getDamageValue() == 1, "a partial result costs 1 durability");
        helper.assertBlockPresent(Blocks.COBBLESTONE, ORE);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void aCriticalFailureCostsFiveAndGivesNothing(GameTestHelper helper) {
        ServerPlayer p = mine(helper, new ItemStack(Items.STONE_PICKAXE), .1f, false);
        helper.assertTrue(p.getInventory().countItem(Items.RAW_COPPER) == 0, "a critical failure gives nothing");
        helper.assertTrue(p.getMainHandItem().getDamageValue() == 5, "a critical failure costs 5 durability, cost " + p.getMainHandItem().getDamageValue());
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void givingUpIsACriticalFailure(GameTestHelper helper) {
        ServerPlayer p = mine(helper, new ItemStack(Items.IRON_PICKAXE), .99f, true);
        helper.assertTrue(p.getInventory().countItem(Items.RAW_COPPER) == 0, "giving up gives nothing");
        helper.assertTrue(p.getMainHandItem().getDamageValue() == 5, "giving up costs 5 durability");
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void copperNeedsAPickaxe(GameTestHelper helper) {
        helper.setBlock(ORE, Blocks.COPPER_ORE);
        ServerPlayer p = player(helper, new ItemStack(Items.STICK));
        helper.assertFalse(MetierService.startForTest(p, helper.absolutePos(ORE)), "a stick started the mining minigame");
        helper.assertTrue(MetierService.sessionOf(p) < 0, "a session was opened without a pickaxe");
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, timeoutTicks = 80)
    public static void theDepositComesBack(GameTestHelper helper) {
        mine(helper, new ItemStack(Items.IRON_PICKAXE), .97f, false);
        helper.assertBlockPresent(Blocks.COBBLESTONE, ORE);
        // Bring its return forward to now
        Deposits deposits = Deposits.get(helper.getLevel().getServer());
        BlockPos pos = helper.absolutePos(ORE);
        Deposits.Spent spent = deposits.spent(helper.getLevel().dimension(), pos);
        helper.assertTrue(spent != null, "no worked-out deposit");
        deposits.forget(helper.getLevel().dimension(), pos);
        deposits.deplete(helper.getLevel().dimension(), pos, spent.original, spent.def, helper.getLevel().getServer().overworld().getGameTime());
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(Blocks.COPPER_ORE, ORE);
            helper.assertTrue(deposits.spent(helper.getLevel().dimension(), pos) == null, "the deposit is still listed as worked out");
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void survivalPlayersCannotBreakTheOre(GameTestHelper helper) {
        helper.setBlock(ORE, Blocks.COPPER_ORE);
        ServerPlayer p = player(helper, new ItemStack(Items.IRON_PICKAXE));
        p.gameMode.destroyBlock(helper.absolutePos(ORE));
        helper.assertBlockPresent(Blocks.COPPER_ORE, ORE);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void aStationRecipeTakesAndGives(GameTestHelper helper) {
        helper.setBlock(ORE, Blocks.CRAFTING_TABLE);
        ServerPlayer p = player(helper, ItemStack.EMPTY);
        p.getInventory().add(new ItemStack(Items.IRON_NUGGET, 8));
        p.getInventory().add(new ItemStack(Items.TORCH, 1));
        // A station is reserved: not without the trade
        com.waylays.arcanes.metier.MetierAccess access = com.waylays.arcanes.metier.MetierAccess.get(helper.getLevel().getServer());
        access.set(p.getUUID(), p.getGameProfile().getName(), "artisanat", false);
        MetierService.pickForTest(p, "artisanat", helper.absolutePos(ORE), 0);
        helper.assertTrue(MetierService.sessionOf(p) < 0, "a player without the trade worked the reserved station");
        access.set(p.getUUID(), p.getGameProfile().getName(), "artisanat", true);
        MetierService.pickForTest(p, "artisanat", helper.absolutePos(ORE), 0);
        helper.assertTrue(MetierService.sessionOf(p) >= 0, "choosing the lantern did not start the minigame");
        MetierService.finishForTest(p, .97f, false);
        helper.assertTrue(p.getInventory().countItem(Items.LANTERN) == 2, "a perfect lantern gives 2, got " + p.getInventory().countItem(Items.LANTERN));
        helper.assertTrue(p.getInventory().countItem(Items.IRON_NUGGET) == 0 && p.getInventory().countItem(Items.TORCH) == 0,
                "the ingredients were not used up");
        helper.assertBlockPresent(Blocks.CRAFTING_TABLE, ORE);
        // Without the ingredients, nothing starts
        MetierService.pickForTest(p, "artisanat", helper.absolutePos(ORE), 0);
        helper.assertTrue(MetierService.sessionOf(p) < 0, "a recipe started without its ingredients");
        access.set(p.getUUID(), p.getGameProfile().getName(), "artisanat", false);
        helper.succeed();
    }

    /** By default the stations are reserved and the deposits open; a trade given is found by its name too, accents and all. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void tradesAreGivenAndTakenAway(GameTestHelper helper) {
        com.waylays.arcanes.metier.MetierDefs.Def forge = com.waylays.arcanes.metier.MetierAccess.find("Forge");
        com.waylays.arcanes.metier.MetierDefs.Def medic = com.waylays.arcanes.metier.MetierAccess.find("médecine");
        com.waylays.arcanes.metier.MetierDefs.Def copper = MetierDefs.byId("minage_cuivre");
        helper.assertTrue(forge != null && medic != null, "the forge or the medicine was not found by its name");
        helper.assertTrue(forge.isReserved() && medic.isReserved(), "the stations are not reserved by default");
        helper.assertTrue(copper == null || !copper.isReserved(), "a deposit is reserved by default");
        ServerPlayer p = player(helper, ItemStack.EMPTY);
        com.waylays.arcanes.metier.MetierAccess access = com.waylays.arcanes.metier.MetierAccess.get(helper.getLevel().getServer());
        helper.assertTrue(!com.waylays.arcanes.metier.MetierAccess.allowed(p, forge), "a player without the forge may work it");
        access.set(p.getUUID(), p.getGameProfile().getName(), forge.id, true);
        helper.assertTrue(com.waylays.arcanes.metier.MetierAccess.allowed(p, forge), "a player given the forge may not work it");
        helper.assertTrue(!com.waylays.arcanes.metier.MetierAccess.allowed(p, medic), "the forge gave the medicine too");
        helper.assertTrue(access.people().contains(p.getUUID()) && access.of(p.getUUID()).contains(forge.id), "the list does not show the forge given");
        access.set(p.getUUID(), p.getGameProfile().getName(), forge.id, false);
        helper.assertTrue(!com.waylays.arcanes.metier.MetierAccess.allowed(p, forge), "the forge taken away is still worked");
        helper.assertTrue(!access.people().contains(p.getUUID()), "a player with no trade left is still listed");
        helper.succeed();
    }

    /** The whetstone in the off hand: what is held in the other is whetted anywhere, the stone wears, the weapon then rests. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void whetstoneRepairsInTheHand(GameTestHelper helper) {
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamageValue(1000);
        ServerPlayer p = player(helper, sword);
        helper.assertTrue(!MetierService.whetForTest(p), "a sword was whetted without a whetstone");
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(com.waylays.arcanes.registry.ModItems.WHETSTONE.get()));
        helper.assertTrue(MetierService.whetForTest(p), "the whetstone did not start its minigame");
        MetierService.finishForTest(p, .95f, false);
        int back = com.waylays.arcanes.metier.MetierDefs.get().whetstone.repairCritical;
        helper.assertTrue(p.getMainHandItem().getDamageValue() == 1000 - back, "the whetstone left " + p.getMainHandItem().getDamageValue());
        helper.assertTrue(p.getOffhandItem().getDamageValue() == 1, "the whetstone did not wear");
        helper.assertTrue(!MetierService.whetForTest(p), "the same sword was whetted again at once");
        p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        helper.succeed();
    }

    /** A campfire: no flame, nothing set down; a flame, and it stands there, lit; a heart by it every 12 seconds. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void campfireIsLitThenWarms(GameTestHelper helper) {
        ServerPlayer p = player(helper, new ItemStack(Items.CAMPFIRE, 2));
        BlockPos at = new BlockPos(4, 2, 4), pos = helper.absolutePos(at);
        helper.setBlock(at.below(), Blocks.STONE);
        helper.setBlock(at, Blocks.AIR);
        var state = Blocks.CAMPFIRE.defaultBlockState();
        helper.assertTrue(com.waylays.arcanes.metier.Campfires.begin(p, helper.getLevel(), pos, state), "the campfire's minigame did not start");
        MetierService.finishForTest(p, .1f, false);
        helper.assertTrue(helper.getBlockState(at).isAir() && p.getMainHandItem().getCount() == 2, "a campfire was set down with no flame");
        helper.assertTrue(com.waylays.arcanes.metier.Campfires.begin(p, helper.getLevel(), pos, state), "the campfire's minigame did not start again");
        MetierService.finishForTest(p, .9f, false);
        helper.assertTrue(helper.getBlockState(at).is(Blocks.CAMPFIRE) && p.getMainHandItem().getCount() == 1, "the campfire lit was not set down");
        p.setHealth(10);
        com.waylays.arcanes.metier.Campfires.rest(p, 11);
        helper.assertTrue(p.getHealth() == 10, "the fire healed before 12 seconds");
        com.waylays.arcanes.metier.Campfires.rest(p, 1);
        helper.assertTrue(p.getHealth() == 12, "12 seconds by the fire left " + p.getHealth() + " health");
        helper.setBlock(at, Blocks.AIR);
        com.waylays.arcanes.metier.Campfires.rest(p, 24);
        helper.assertTrue(p.getHealth() == 12, "the player was healed with no fire near");
        helper.succeed();
    }

    /** An ingredient made in its own way (a name, a lore): only that item serves; a plain one takes plain items first. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void madeIngredientsAreTold(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        ItemStack made = new ItemStack(Items.PAPER, 3);
        made.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Parchemin ancien"));
        var in = new com.waylays.arcanes.metier.MetierDefs.Ingredient("minecraft:paper", 2);
        in.components = com.waylays.arcanes.metier.MetierDefs.made(made, registries);
        ItemStack asked = com.waylays.arcanes.metier.MetierDefs.stack(in, registries);
        helper.assertTrue(asked.getCount() == 2 && asked.getHoverName().getString().equals("Parchemin ancien"), "the ingredient is shown as " + asked);
        helper.assertTrue(com.waylays.arcanes.metier.MetierDefs.serves(made, in, asked), "the made item does not serve");
        helper.assertTrue(!com.waylays.arcanes.metier.MetierDefs.serves(new ItemStack(Items.PAPER, 9), in, asked), "a plain one serves as the made one");
        var any = new com.waylays.arcanes.metier.MetierDefs.Ingredient("minecraft:paper", 2);
        helper.assertTrue(com.waylays.arcanes.metier.MetierDefs.serves(made, any, com.waylays.arcanes.metier.MetierDefs.stack(any, registries)), "any paper should serve");
        helper.succeed();
    }

    /**
     * The grindstone: a critical success gives back 200 durability and keeps the weapon away for 12 hours; a failure
     * takes 50 without breaking it; a weapon kept from the grindstone, and an unworn one, do not start it; what the game
     * masters set (here 300 given back, no rest) is what it does.
     */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void grindstoneRepairsAndRests(GameTestHelper helper) {
        helper.setBlock(ORE, Blocks.GRINDSTONE);
        BlockPos pos = helper.absolutePos(ORE);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamageValue(1000);
        ServerPlayer p = player(helper, sword);
        helper.assertTrue(MetierService.grindForTest(p, pos), "the grindstone's minigame did not start with a worn sword");
        MetierService.finishForTest(p, .95f, false);
        helper.assertTrue(p.getMainHandItem().getDamageValue() == 800, "a critical success gives back 200, left " + p.getMainHandItem().getDamageValue());
        helper.assertTrue(!MetierService.grindForTest(p, pos), "the same sword went back to the grindstone before 12 hours");

        ItemStack other = new ItemStack(Items.IRON_SWORD);
        other.setDamageValue(other.getMaxDamage() - 10);
        p.setItemInHand(InteractionHand.MAIN_HAND, other);
        helper.assertTrue(MetierService.grindForTest(p, pos), "the grindstone's minigame did not start with another sword");
        MetierService.finishForTest(p, .1f, false);
        helper.assertTrue(p.getMainHandItem().getDamageValue() == p.getMainHandItem().getMaxDamage() - 1 && !p.getMainHandItem().isEmpty(),
                "a failure wears the blade without breaking it");

        ItemStack whole = new ItemStack(Items.IRON_SWORD);
        p.setItemInHand(InteractionHand.MAIN_HAND, whole);
        helper.assertTrue(!MetierService.grindForTest(p, pos), "an unworn sword started the grindstone");

        // As the game masters set it in /arcanes metiers ("Meule"): what a critical success gives back, and no rest at all
        com.waylays.arcanes.metier.MetierDefs.GrindSettings set = com.waylays.arcanes.metier.MetierDefs.get().grindstone;
        int repair = set.repairCritical;
        double rest = set.restHours;
        try {
            set.repairCritical = 300;
            set.restHours = 0;
            ItemStack third = new ItemStack(Items.DIAMOND_SWORD);
            third.setDamageValue(1000);
            p.setItemInHand(InteractionHand.MAIN_HAND, third);
            helper.assertTrue(MetierService.grindForTest(p, pos), "the grindstone's minigame did not start with a third sword");
            MetierService.finishForTest(p, .95f, false);
            helper.assertTrue(p.getMainHandItem().getDamageValue() == 700, "a critical success set to 300 left " + p.getMainHandItem().getDamageValue());
            helper.assertTrue(MetierService.grindForTest(p, pos), "with no rest set, the sword could not go back to the grindstone at once");
            MetierService.finishForTest(p, .5f, false);
        } finally {
            set.repairCritical = repair;
            set.restHours = rest;
        }
        helper.succeed();
    }

    /** An iron sword with its own stats: {@code damage} and {@code speed} as its tooltip shows them. */
    private static ItemStack sword(double damage, double speed) {
        ItemStack s = new ItemStack(Items.IRON_SWORD);
        s.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(ArcanesOublies.id("test_damage"), damage - 1, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(ArcanesOublies.id("test_speed"), speed - 4, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build());
        return s;
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void theGrindstoneKeepsOneItemNotItsKind(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        ItemStack special = sword(8, 1);
        MetierDefs.GrindItem sig = Grindstone.signature(server.registryAccess(), special);
        helper.assertTrue(Math.abs(sig.damage - 8) < 1.0E-6 && Math.abs(sig.speed - 1) < 1.0E-6, "its stats read " + sig.damage + " / " + sig.speed);
        Grindstone.setBannedExactly(server, special, true);
        try {
            // The same sword, worn, renamed and enchanted, is still kept from the grindstone
            ItemStack same = sword(8, 1);
            same.setDamageValue(120);
            same.set(DataComponents.CUSTOM_NAME, Component.literal("Lame du bourreau"));
            same.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS), 2);
            helper.assertTrue(Grindstone.bannedExactly(server, same), "a sword made the same got through: " + Grindstone.signature(server.registryAccess(), same).components
                    + " vs " + sig.components);
            // Other iron swords are not
            helper.assertTrue(!Grindstone.bannedExactly(server, new ItemStack(Items.IRON_SWORD)), "a plain iron sword was kept from the grindstone");
            helper.assertTrue(!Grindstone.bannedExactly(server, sword(2, 5)), "a sword of other stats was kept from the grindstone");
            helper.assertTrue(!Grindstone.bannedExactly(server, new ItemStack(Items.DIAMOND_SWORD)), "another kind was kept from the grindstone");
        } finally {
            Grindstone.setBannedExactly(server, special, false);
        }
        helper.assertTrue(!Grindstone.bannedExactly(server, special), "the sword stayed on the list once let back");
        helper.succeed();
    }

    /**
     * A station's recipes sorted into folders (as game masters do in the trades' editor): a folder made, renamed with
     * its recipe, moved, deleted (its recipes back outside), a recipe moved within its folder; the folders survive the
     * file, and a folder a recipe names but the list lacks is added. Done on a copy: the trades are not touched.
     */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "metier_folders")
    public static void stationRecipesGoInFolders(GameTestHelper helper) {
        MetierDefs.Def craft = MetierDefs.copy(MetierDefs.get()).metiers.stream().filter(d -> d.id.equals("artisanat")).findFirst().orElseThrow();
        helper.assertTrue(craft.recipes.size() >= 2, "no crafting station with two recipes");
        String first = craft.recipes.get(0).name, second = craft.recipes.get(1).name;
        String light = craft.newFolder("  Éclairage ");
        String other = craft.newFolder("Éclairage");
        helper.assertTrue(light.equals("Éclairage") && other.equals("Éclairage 2"), "the folders are named " + craft.folders);
        craft.recipes.get(0).folder = light;
        helper.assertTrue(craft.renameFolder(light, "Lumières") && craft.recipes.get(0).folder.equals("Lumières"), "the recipe did not follow its folder's new name");
        helper.assertTrue(!craft.renameFolder("Lumières", "Éclairage 2"), "a folder took a name already taken");
        craft.moveFolder("Éclairage 2", -1);
        helper.assertTrue(craft.folders.equals(List.of("Éclairage 2", "Lumières")), "the folder did not move up: " + craft.folders);
        // Two recipes outside any folder swap; the one in a folder is passed over
        craft.recipes.get(1).folder = "";
        craft.recipes.add(new MetierDefs.Recipe());
        int moved = craft.moveRecipe(1, 1);
        helper.assertTrue(moved == craft.recipes.size() - 1 && craft.recipes.get(moved).name.equals(second), "the recipe did not move within its folder");
        MetierDefs.Config config = new MetierDefs.Config();
        config.metiers.add(craft);
        MetierDefs.Def again = MetierDefs.fromJson(MetierDefs.toJson(config)).metiers.get(0);
        helper.assertTrue(again.folders.equals(craft.folders) && again.recipes.get(0).folder.equals("Lumières"), "the folders do not survive the file");
        craft.deleteFolder("Lumières");
        helper.assertTrue(!craft.folders.contains("Lumières") && craft.recipes.get(0).folder.isEmpty() && craft.recipes.get(0).name.equals(first),
                "the deleted folder's recipe was not put back outside");
        craft.recipes.get(0).folder = "Oubli";
        MetierDefs.Config lost = new MetierDefs.Config();
        lost.metiers.add(craft);
        helper.assertTrue(MetierDefs.fromJson(MetierDefs.toJson(lost)).metiers.get(0).folders.contains("Oubli"), "a recipe's folder missing from the list was not added");
        helper.assertTrue(MetierDefs.byId("artisanat").folders.isEmpty(), "the real crafting station was changed");
        helper.succeed();
    }
}
