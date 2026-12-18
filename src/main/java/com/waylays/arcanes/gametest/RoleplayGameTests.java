package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Server-side checks of the role play and the game masters' tools (once part of Époque RP): a zone trigger goes off
 * for a player in survival, not in creative; every sound /horreur plays exists; every voice of /voix stays a clean,
 * audible voice (and the deep one is lower); a character's name is kept and shown; a colour filter put on a screen
 * (/ecran) is kept, read and taken off; a character's sheet (/ficheedit) keeps its points.
 */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class RoleplayGameTests {
    private RoleplayGameTests() {}

    /**
     * A character's sheet (/ficheedit, /fiche): points added and taken off line by line, kept within its bounds, saved
     * and read back the same; a sheet back to nothing is no longer kept.
     */
    @GameTest(template = "platform")
    public static void aCharacterSheetKeepsItsPoints(GameTestHelper helper) {
        net.minecraft.server.MinecraftServer server = helper.getLevel().getServer();
        com.waylays.arcanes.rp.sheet.Fiches.Data data = com.waylays.arcanes.rp.sheet.Fiches.data(server);
        java.util.UUID id = java.util.UUID.randomUUID();
        int forge = com.waylays.arcanes.rp.sheet.Fiches.index("forge"), purete = com.waylays.arcanes.rp.sheet.Fiches.index("purete");
        helper.assertTrue(forge > 0 && purete > forge, "the sheet's lines are missing");
        data.add(id, forge, 1);
        data.add(id, forge, 1);
        data.add(id, 0, -1);
        data.add(id, purete, 5000);
        int[] sheet = data.get(id);
        helper.assertTrue(sheet[forge] == 2 && sheet[0] == -1 && sheet[purete] == com.waylays.arcanes.rp.sheet.Fiches.MAX,
                "the sheet's points are wrong: " + java.util.Arrays.toString(sheet));
        net.minecraft.nbt.CompoundTag saved = data.save(new net.minecraft.nbt.CompoundTag(), server.registryAccess());
        helper.assertTrue(java.util.Arrays.equals(com.waylays.arcanes.rp.sheet.Fiches.Data.load(saved, server.registryAccess()).get(id), sheet),
                "the sheet was not read back as it was saved");
        data.add(id, forge, -2);
        data.add(id, 0, 1);
        data.add(id, purete, -com.waylays.arcanes.rp.sheet.Fiches.MAX);
        helper.assertTrue(!data.save(new net.minecraft.nbt.CompoundTag(), server.registryAccess()).getCompound("Sheets").contains(id.toString()),
                "a sheet back to nothing is still kept");
        helper.succeed();
    }

    /**
     * Carrying: the one lifted is in the carrier's arms; the carrier's right click (the packet rp/carry/client/CarryInput
     * sends) sets them down only when the carrier crouches.
     */
    @GameTest(template = "platform", skyAccess = true)
    public static void aCarriedPlayerIsSetDownByCrouchingAndRightClicking(GameTestHelper helper) {
        net.minecraft.server.level.ServerPlayer carrier = net.neoforged.neoforge.common.util.FakePlayerFactory.get(helper.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "carrier_tester"));
        // A fake player refuses to ride anything: the one carried is a plain player, given a fake player's connection
        // (one that sends nothing anywhere)
        net.minecraft.server.level.ServerPlayer carried = new net.minecraft.server.level.ServerPlayer(helper.getLevel().getServer(), helper.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "carried_tester"), net.minecraft.server.level.ClientInformation.createDefault());
        carried.connection = net.neoforged.neoforge.common.util.FakePlayerFactory.get(helper.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "carried_link")).connection;
        carried.setPos(carrier.getX(), carrier.getY(), carrier.getZ());
        com.waylays.arcanes.rp.carry.Carry.lift(carrier, carried);
        helper.assertTrue(carried.getVehicle() == carrier && com.waylays.arcanes.rp.carry.Carry.carriesSomeone(carrier), "the player is not lifted");
        carrier.setShiftKeyDown(false);
        helper.assertTrue(!com.waylays.arcanes.rp.carry.Carry.askSetDown(carrier) && carried.getVehicle() == carrier,
                "a right click without crouching set the player down");
        carrier.setShiftKeyDown(true);
        helper.assertTrue(com.waylays.arcanes.rp.carry.Carry.askSetDown(carrier) && carried.getVehicle() == null
                && !com.waylays.arcanes.rp.carry.Carry.carriesSomeone(carrier), "crouching, a right click did not set the player down");
        carrier.setShiftKeyDown(false);
        helper.succeed();
    }

    /** A zone trigger goes off when a player in survival walks into it (its action: a gold block placed); not in creative. */
    @GameTest(template = "platform", skyAccess = true, timeoutTicks = 40)
    public static void aZoneTriggerGoesOff(GameTestHelper helper) {
        net.minecraft.server.level.ServerPlayer p = net.neoforged.neoforge.common.util.FakePlayerFactory.get(helper.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "zone_tester"));
        BlockPos at = helper.absolutePos(new BlockPos(1, 2, 1));
        p.setPos(at.getX() + .5, at.getY(), at.getZ() + .5);
        BlockPos mark = helper.absolutePos(new BlockPos(3, 2, 3));
        String name = "test_zone_" + at.asLong();
        com.waylays.arcanes.rp.triggers.Triggers.putForTest(helper.getLevel(), name, at.offset(-1, 0, -1), at.offset(1, 2, 1),
                "commande setblock " + mark.getX() + " " + mark.getY() + " " + mark.getZ() + " minecraft:gold_block");
        // In creative: nothing
        p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        com.waylays.arcanes.rp.triggers.Triggers.watchForTest(p);
        helper.assertBlockNotPresent(Blocks.GOLD_BLOCK, new BlockPos(3, 2, 3));
        // In survival: it goes off
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        com.waylays.arcanes.rp.triggers.Triggers.watchForTest(p);
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(Blocks.GOLD_BLOCK, new BlockPos(3, 2, 3));
            com.waylays.arcanes.rp.triggers.Triggers.removeForTest(helper.getLevel().getServer(), name);
        });
    }

    /**
     * /declencheur montrer: the zones near a game master go to their game as boxes to draw (one small packet a second,
     * no longer a flood of dust), with whether each is on; a zone far away is left out.
     */
    @GameTest(template = "platform", skyAccess = true)
    public static void zonesAreShownAsOutlines(GameTestHelper helper) {
        net.minecraft.server.level.ServerPlayer gm = net.neoforged.neoforge.common.util.FakePlayerFactory.get(helper.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "outline_tester"));
        BlockPos at = helper.absolutePos(new BlockPos(2, 2, 2));
        gm.setPos(at.getX() + .5, at.getY(), at.getZ() + .5);
        String near = "test_outline_near_" + at.asLong(), far = "test_outline_far_" + at.asLong();
        com.waylays.arcanes.rp.triggers.Triggers.putForTest(helper.getLevel(), near, at, at.offset(2, 1, 2), "commande say outline");
        com.waylays.arcanes.rp.triggers.Triggers.putForTest(helper.getLevel(), far, at.offset(500, 0, 0), at.offset(502, 1, 2), "commande say outline");
        try {
            java.util.List<com.waylays.arcanes.rp.triggers.Triggers.Outline> boxes = com.waylays.arcanes.rp.triggers.Triggers.outlinesFor(
                    com.waylays.arcanes.rp.triggers.Triggers.get(helper.getLevel().getServer()), gm);
            helper.assertTrue(boxes.stream().anyMatch(o -> o.minX() == at.getX() && o.maxX() == at.getX() + 3 && o.maxY() == at.getY() + 2 && o.on()),
                    "the zone near the game master is not among the boxes to draw: " + boxes);
            helper.assertTrue(boxes.stream().noneMatch(o -> o.minX() >= at.getX() + 500), "a zone 500 blocks away is drawn");
        } finally {
            com.waylays.arcanes.rp.triggers.Triggers.removeForTest(helper.getLevel().getServer(), near);
            com.waylays.arcanes.rp.triggers.Triggers.removeForTest(helper.getLevel().getServer(), far);
        }
        helper.succeed();
    }

    @GameTest(template = "platform", skyAccess = true)
    public static void horrorSoundsExist(GameTestHelper helper) {
        java.util.Set<String> ids = new java.util.TreeSet<>(com.waylays.arcanes.rp.horror.HorrorService.soundIds());
        // And the ones the victims' own screens play
        ids.addAll(java.util.List.of("entity.vex.ambient", "ambient.cave", "block.beacon.deactivate", "block.lever.click", "entity.warden.heartbeat",
                "entity.elder_guardian.curse", "entity.ghast.scream", "entity.warden.emerge", "entity.firework_rocket.blast"));
        for (String id : ids) {
            helper.assertTrue(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.containsKey(net.minecraft.resources.ResourceLocation.withDefaultNamespace(id)),
                    "no sound " + id);
        }
        helper.assertTrue(com.waylays.arcanes.rp.horror.HorrorService.sounds().size() >= 12, "the sounds of fear");
        helper.succeed();
    }

    @GameTest(template = "platform", skyAccess = true)
    public static void voicesStayClean(GameTestHelper helper) {
        int rate = com.waylays.arcanes.rp.horror.VoiceFx.RATE;
        for (String v : com.waylays.arcanes.rp.horror.VoiceFx.VOICES) {
            com.waylays.arcanes.rp.horror.VoiceFx.Chain chain = com.waylays.arcanes.rp.horror.VoiceFx.chain(v);
            helper.assertTrue(chain != null, "voice " + v);
            double energy = 0;
            int crossings = 0;
            short last = 0;
            for (int frame = 0; frame < 100; frame++) {
                short[] in = new short[960];
                for (int i = 0; i < 960; i++) {
                    in[i] = (short) (Math.sin(2 * Math.PI * 200 * (frame * 960 + i) / rate) * 12000);
                }
                short[] out = chain.process(in);
                helper.assertTrue(out.length == 960, "a frame stays a frame");
                for (short x : out) {
                    if (frame >= 50) {
                        energy += x * (double) x;
                        if ((x < 0) != (last < 0)) {
                            crossings++;
                        }
                    }
                    last = x;
                }
            }
            double rms = Math.sqrt(energy / (50 * 960));
            helper.assertTrue(rms > 1500 && rms < 30000, "voice " + v + " loudness " + (int) rms);
            if (v.equals("grave")) {
                double hz = crossings / 2.0 / (50 * 960.0 / rate);
                helper.assertTrue(Math.abs(hz - 160) < 12, "the deep voice is lower: " + (int) hz + " Hz");
            }
        }
        helper.assertTrue(com.waylays.arcanes.rp.horror.VoiceFx.chain("nothing") == null, "no such voice");
        helper.succeed();
    }

    /** A character's name, once given, is what the others see of the player (and their account's name is not). */
    @GameTest(template = "platform", skyAccess = true)
    public static void aCharacterHasItsName(GameTestHelper helper) {
        net.minecraft.server.level.ServerPlayer p = net.neoforged.neoforge.common.util.FakePlayerFactory.get(helper.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "name_tester"));
        helper.assertFalse(com.waylays.arcanes.rp.RpService.named(p), "no name yet");
        com.waylays.arcanes.rp.RpData.get(helper.getLevel().getServer()).setName(p.getUUID(), "Bill", "Denbrough");
        helper.assertTrue(com.waylays.arcanes.rp.RpService.named(p), "named");
        helper.assertTrue("Bill Denbrough".equals(com.waylays.arcanes.rp.RpService.name(p)), "the name: " + com.waylays.arcanes.rp.RpService.name(p));
        com.waylays.arcanes.rp.RpData.get(helper.getLevel().getServer()).setName(p.getUUID(), "", "");
        helper.succeed();
    }

    /**
     * The new staff and role-play tools: a warp found whatever its capitals and taken; a range read before a text
     * ("/me 40 ..."); the narration's chat line, which /narration does not write (on the screens only) and /narrationchat
     * does; /repair to full and to a value; the workshop's durability.
     */
    @GameTest(template = "platform", skyAccess = true)
    public static void warpsRangesNarrationAndRepair(GameTestHelper helper) {
        net.minecraft.server.MinecraftServer server = helper.getLevel().getServer();
        com.waylays.arcanes.rp.warp.Warps warps = com.waylays.arcanes.rp.warp.Warps.get(server);
        BlockPos at = helper.absolutePos(new BlockPos(2, 2, 2));
        warps.put(new com.waylays.arcanes.rp.warp.Warps.Warp("Taverne_Test", helper.getLevel().dimension().location(), at.getX() + .5, at.getY(),
                at.getZ() + .5, 90, 0));
        helper.assertTrue(warps.find("taverne_test") != null && warps.find("TAVERNE_TEST") != null, "a warp is found whatever its capitals");
        net.minecraft.server.level.ServerPlayer p = net.neoforged.neoforge.common.util.FakePlayerFactory.get(helper.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "warp_tester"));
        // Where the warp leads (a test's fake player cannot be teleported: its connection does nothing)
        com.waylays.arcanes.rp.warp.Warps.Warp w = warps.find("tAvErNe_TeSt");
        helper.assertTrue(BlockPos.containing(w.x(), w.y(), w.z()).equals(at) && w.yaw() == 90
                && w.world().equals(helper.getLevel().dimension().location()), "the warp keeps where it leads");
        helper.assertTrue(warps.remove("taverne_TEST") != null && warps.find("Taverne_Test") == null, "a warp is deleted whatever its capitals");

        java.util.regex.Matcher m = com.waylays.arcanes.rp.RpCommands.ranged("40 lève la main");
        helper.assertTrue(m != null && m.group(1).equals("40") && m.group(2).equals("lève la main"), "a range before the text");
        helper.assertTrue(com.waylays.arcanes.rp.RpCommands.ranged("lève 2 mains") == null, "no range: the text as it is");

        String line = com.waylays.arcanes.rp.horror.HorrorCommands.narrationLine("La pluie tombe.").getString();
        helper.assertTrue(line.contains("[NARRATION] : La pluie tombe."), "the narration reads [NARRATION] : text, not " + line);

        // /narration (and ...alone) is on the screens only; /narrationchat (and ...alone) writes it in the chat
        java.util.List<net.minecraft.network.chat.Component> chat = new java.util.ArrayList<>();
        net.minecraft.server.level.ServerPlayer reader = new net.neoforged.neoforge.common.util.FakePlayer(helper.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "narration_reader")) {
            @Override
            public void sendSystemMessage(net.minecraft.network.chat.Component message) {
                chat.add(message);
            }

            @Override
            public void sendSystemMessage(net.minecraft.network.chat.Component message, boolean overlay) {
                chat.add(message);
            }
        };
        net.minecraft.commands.CommandSourceStack gm = p.createCommandSourceStack().withPermission(4).withSuppressedOutput();
        // A test's fake player is not among the players on line (and that list cannot be changed): the commands' work is
        // done here for this reader alone, once the commands have picked their readers
        for (String command : new String[] {"narration", "narrationalone", "narrationchat", "narrationchatalone"}) {
            helper.assertTrue(server.getCommands().getDispatcher().getRoot().getChild(command) != null, "/" + command + " is missing");
        }
        java.util.List<net.minecraft.server.level.ServerPlayer> readers = java.util.List.of(reader);
        com.waylays.arcanes.rp.horror.HorrorCommands.narrateOnScreens(gm, readers, "La pluie tombe.");
        helper.assertTrue(chat.stream().noneMatch(l -> l.getString().contains("[NARRATION]")), "/narration wrote in the chat: " + chat);
        com.waylays.arcanes.rp.horror.HorrorCommands.narrateInChat(gm, readers, "La pluie redouble.");
        helper.assertTrue(chat.stream().anyMatch(l -> l.getString().contains("[NARRATION] : La pluie redouble.")),
                "/narrationchat did not write in the chat: " + chat);

        net.minecraft.world.item.ItemStack sword = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD);
        int max = sword.getMaxDamage();
        sword.setDamageValue(max - 3);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, sword);
        net.minecraft.commands.CommandSourceStack source = p.createCommandSourceStack().withPermission(4).withSuppressedOutput();
        server.getCommands().performPrefixedCommand(source, "repair 100");
        helper.assertTrue(p.getMainHandItem().getMaxDamage() - p.getMainHandItem().getDamageValue() == 100, "/repair 100 leaves 100");
        server.getCommands().performPrefixedCommand(source, "repair full");
        helper.assertTrue(p.getMainHandItem().getDamageValue() == 0, "/repair full repairs it all");
        helper.succeed();
    }

    /**
     * /ecran: a look put on a player's screen is kept with them for its time, a colour of one's own is read, a wrong
     * colour changes nothing, "aucun" takes it off; black and white leaves no colour; blind is kept too, the white cane
     * taps and then waits a second, "stop" (and "/ecran stop" for oneself) gives the sight back.
     */
    @GameTest(template = "platform", skyAccess = true)
    public static void theScreenFilterIsKeptAndTakenOff(GameTestHelper helper) {
        net.minecraft.server.MinecraftServer server = helper.getLevel().getServer();
        net.minecraft.server.level.ServerPlayer p = net.neoforged.neoforge.common.util.FakePlayerFactory.get(helper.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "screen_tester"));
        net.minecraft.commands.CommandSourceStack source = p.createCommandSourceStack().withPermission(4).withSuppressedOutput();
        server.getCommands().performPrefixedCommand(source, "ecran @s sepia 60 30");
        com.waylays.arcanes.rp.screen.ScreenFilter.Setting s = com.waylays.arcanes.rp.screen.ScreenFilter.current(p);
        helper.assertTrue(s != null && s.look() == com.waylays.arcanes.rp.screen.ScreenFilter.Look.SEPIA && s.force() == 60,
                "/ecran @s sepia 60 30 is not kept with the player: " + s);
        long left = s.until() - server.overworld().getGameTime();
        helper.assertTrue(left > 580 && left <= 600, "/ecran for 30 s leaves " + left + " ticks");
        server.getCommands().performPrefixedCommand(source, "ecran @s couleur 3366ff");
        s = com.waylays.arcanes.rp.screen.ScreenFilter.current(p);
        helper.assertTrue(s != null && s.look() == com.waylays.arcanes.rp.screen.ScreenFilter.Look.COULEUR && s.rgb() == 0x3366FF && s.force() == 100
                && s.until() < 0, "/ecran @s couleur 3366ff gave " + s);
        server.getCommands().performPrefixedCommand(source, "ecran @s couleur zzzzzz");
        s = com.waylays.arcanes.rp.screen.ScreenFilter.current(p);
        helper.assertTrue(s != null && s.rgb() == 0x3366FF, "a wrong colour changed the filter: " + s);
        server.getCommands().performPrefixedCommand(source, "ecran @s aucun");
        helper.assertTrue(com.waylays.arcanes.rp.screen.ScreenFilter.current(p) == null, "/ecran @s aucun did not take the filter off");
        helper.assertTrue(com.waylays.arcanes.rp.screen.ScreenFilter.parseRgb("#FF8800") == 0xFF8800
                && com.waylays.arcanes.rp.screen.ScreenFilter.parseRgb("0x00ff00") == 0x00FF00
                && com.waylays.arcanes.rp.screen.ScreenFilter.parseRgb("12345") == -1, "colours are not read as RRGGBB");
        float[] look = new float[com.waylays.arcanes.rp.screen.ScreenFilter.Look.SETTINGS];
        com.waylays.arcanes.rp.screen.ScreenFilter.Look.NOIR_ET_BLANC.settings(0, look);
        helper.assertTrue(look[0] == 0 && look[1] == 0, "black and white leaves colour in");
        com.waylays.arcanes.rp.screen.ScreenFilter.Look.COULEUR.settings(0xFF0000, look);
        helper.assertTrue(look[2] == 1 && look[3] == 0 && look[4] == 0, "a colour of one's own is not the one given");
        // Blind: kept like the others; the white cane taps (right click), then waits a second; "stop" gives the sight back
        server.getCommands().performPrefixedCommand(source, "ecran @s aveugle 70");
        s = com.waylays.arcanes.rp.screen.ScreenFilter.current(p);
        helper.assertTrue(s != null && s.look() == com.waylays.arcanes.rp.screen.ScreenFilter.Look.AVEUGLE && s.force() == 70,
                "/ecran @s aveugle 70 gave " + s);
        net.minecraft.world.item.ItemStack cane = new net.minecraft.world.item.ItemStack(com.waylays.arcanes.registry.ModItems.CANE.get());
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, cane);
        net.minecraft.world.InteractionResult tap = p.gameMode.useItem(p, helper.getLevel(), cane, net.minecraft.world.InteractionHand.MAIN_HAND);
        helper.assertTrue(tap.consumesAction(), "the white cane does not tap: " + tap);
        helper.assertTrue(p.getCooldowns().isOnCooldown(cane.getItem()), "the white cane does not wait after a tap");
        tap = p.gameMode.useItem(p, helper.getLevel(), cane, net.minecraft.world.InteractionHand.MAIN_HAND);
        helper.assertTrue(!tap.consumesAction(), "the white cane tapped twice at once: " + tap);
        server.getCommands().performPrefixedCommand(source, "ecran @s stop");
        helper.assertTrue(com.waylays.arcanes.rp.screen.ScreenFilter.current(p) == null, "/ecran @s stop did not give the sight back");
        server.getCommands().performPrefixedCommand(source, "ecran @s rouge");
        server.getCommands().performPrefixedCommand(source, "ecran stop");
        helper.assertTrue(com.waylays.arcanes.rp.screen.ScreenFilter.current(p) == null, "/ecran stop did not clear one's own screen");
        helper.succeed();
    }

    /**
     * Who may use what: a player who is not an operator may use the role-play commands and none of the staff's, nor the
     * music player (its music is not played); an operator may use the staff's commands; the server's config can only
     * keep a staff tool to higher operators, never open it to everyone.
     */
    /**
     * The medical system: a healing item heals only the consequence of its kind, and only made exactly as it was given
     * (a renamed paper is not plain paper; the count does not count); it takes away one consequence at a time, the
     * oldest it heals, and leaves the others.
     */
    @GameTest(template = "platform", skyAccess = true)
    public static void consequencesHealWithTheirOwnItem(GameTestHelper helper) {
        net.minecraft.server.level.ServerPlayer p = net.neoforged.neoforge.common.util.FakePlayerFactory.get(helper.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "patient_tester"));
        com.waylays.arcanes.rp.medical.Consequences.Data data = com.waylays.arcanes.rp.medical.Consequences.data(helper.getLevel().getServer());
        var bleeding = com.waylays.arcanes.rp.medical.Consequences.Kind.HEMORRAGIE;
        var burn = com.waylays.arcanes.rp.medical.Consequences.Kind.BRULURE;
        net.minecraft.world.item.ItemStack bandage = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.PAPER, 5);
        bandage.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Bandage du test"));
        net.minecraft.world.item.ItemStack healing = net.minecraft.world.item.alchemy.PotionContents.createItemStack(net.minecraft.world.item.Items.POTION,
                net.minecraft.world.item.alchemy.Potions.HEALING);
        try {
            helper.assertTrue(data.addCure(bleeding, bandage), "the bandage was not added as a cure");
            helper.assertTrue(!data.addCure(bleeding, bandage.copyWithCount(1)), "the same bandage was added twice");
            helper.assertTrue(data.addCure(burn, healing), "the potion was not added as a cure");
            data.add(p.getUUID(), bleeding, "bras gauche", "tester");
            data.add(p.getUUID(), burn, "", "tester");
            data.add(p.getUUID(), bleeding, "jambe", "tester");
            helper.assertTrue(data.of(p.getUUID()).size() == 3, "expected 3 consequences");
            // Plain paper, or a potion of another kind, heals nothing
            helper.assertTrue(!com.waylays.arcanes.rp.medical.Consequences.heal(p, p, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.PAPER)),
                    "plain paper healed like the named bandage");
            helper.assertTrue(!com.waylays.arcanes.rp.medical.Consequences.heal(p, p, net.minecraft.world.item.alchemy.PotionContents.createItemStack(
                    net.minecraft.world.item.Items.POTION, net.minecraft.world.item.alchemy.Potions.WATER)), "a water bottle healed the burn");
            // The bandage (one of a stack of two) heals the first bleeding only
            helper.assertTrue(com.waylays.arcanes.rp.medical.Consequences.heal(p, p, bandage.copyWithCount(2)), "the bandage did not heal");
            java.util.List<com.waylays.arcanes.rp.medical.Consequences.Entry> left = data.of(p.getUUID());
            helper.assertTrue(left.size() == 2 && left.stream().anyMatch(e -> e.note().equals("jambe")) && left.stream().noneMatch(e -> e.note().equals("bras gauche")),
                    "the bandage did not heal the oldest bleeding only");
            helper.assertTrue(com.waylays.arcanes.rp.medical.Consequences.heal(p, p, healing), "the potion of healing did not heal the burn");
            helper.assertTrue(data.of(p.getUUID()).size() == 1 && data.of(p.getUUID()).get(0).kind() == bleeding.ordinal(), "the wrong consequence was healed");
        } finally {
            data.removeCure(bleeding, bandage);
            data.removeCure(burn, healing);
            for (var e : data.of(p.getUUID())) {
                data.remove(p.getUUID(), e.id());
            }
        }
        helper.succeed();
    }

    /**
     * The effects of the consequences (/seteffetconséquence): a lasting one is on the player as long as they carry the
     * consequence, at the highest level two of them give, comes back when it is taken away, and goes when the last one
     * is healed; one with seconds is given once, when the consequence is given; a stronger effect from elsewhere is
     * left as it is; none shows particles.
     */
    @GameTest(template = "platform", skyAccess = true)
    public static void consequenceEffectsFollowTheConsequences(GameTestHelper helper) {
        net.minecraft.server.level.ServerPlayer p = net.neoforged.neoforge.common.util.FakePlayerFactory.get(helper.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "effects_tester"));
        com.waylays.arcanes.rp.medical.Consequences.Data data = com.waylays.arcanes.rp.medical.Consequences.data(helper.getLevel().getServer());
        var fracture = com.waylays.arcanes.rp.medical.Consequences.Kind.FRACTURE;
        var paralysis = com.waylays.arcanes.rp.medical.Consequences.Kind.PARALYSIE;
        var slow = net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN;
        var nausea = net.minecraft.world.effect.MobEffects.CONFUSION;
        var weak = net.minecraft.world.effect.MobEffects.WEAKNESS;
        int fractureBefore = data.effectsOf(fracture).size(), paralysisBefore = data.effectsOf(paralysis).size();
        try {
            helper.assertTrue(data.addEffect(fracture, new com.waylays.arcanes.rp.medical.Consequences.Effect("minecraft:slowness", 1, 0)), "slowness was not added");
            helper.assertTrue(data.addEffect(fracture, new com.waylays.arcanes.rp.medical.Consequences.Effect("minecraft:nausea", 1, 5)), "nausea was not added");
            helper.assertTrue(data.addEffect(paralysis, new com.waylays.arcanes.rp.medical.Consequences.Effect("minecraft:slowness", 3, 0)), "slowness III was not added");
            // Added again with another level: changed in place, not added twice
            data.addEffect(fracture, new com.waylays.arcanes.rp.medical.Consequences.Effect("minecraft:slowness", 2, 0));
            helper.assertTrue(data.effectsOf(fracture).size() == fractureBefore + 2, "the same lasting effect was added twice");
            data.add(p.getUUID(), fracture, "", "tester");
            com.waylays.arcanes.rp.medical.ConsequenceEffects.given(p, fracture);
            com.waylays.arcanes.rp.medical.ConsequenceEffects.sync(p);
            helper.assertTrue(p.hasEffect(nausea) && p.getEffect(nausea).getDuration() <= 100, "the nausea given once was not given for its 5 seconds");
            helper.assertTrue(p.hasEffect(slow) && p.getEffect(slow).getAmplifier() == 1, "the fracture's slowness II is not on its carrier");
            // Given from a screen: no particles, the icon only
            helper.assertTrue(!p.getEffect(slow).isVisible() && !p.getEffect(nausea).isVisible() && p.getEffect(slow).showIcon(),
                    "an effect given from a screen shows particles");
            // Milk (or death) takes it away: it comes back at the next check
            p.removeAllEffects();
            com.waylays.arcanes.rp.medical.ConsequenceEffects.sync(p);
            helper.assertTrue(p.hasEffect(slow) && p.getEffect(slow).getAmplifier() == 1, "the slowness did not come back");
            helper.assertTrue(!p.hasEffect(nausea), "the nausea given once was given again");
            // A paralysis too: the higher level counts; healed, the fracture's level is back
            data.add(p.getUUID(), paralysis, "", "tester");
            com.waylays.arcanes.rp.medical.ConsequenceEffects.sync(p);
            helper.assertTrue(p.getEffect(slow).getAmplifier() == 2, "the paralysis's slowness III does not count over the fracture's");
            data.of(p.getUUID()).stream().filter(e -> e.kind() == paralysis.ordinal()).forEach(e -> data.remove(p.getUUID(), e.id()));
            com.waylays.arcanes.rp.medical.ConsequenceEffects.sync(p);
            helper.assertTrue(p.hasEffect(slow) && p.getEffect(slow).getAmplifier() == 1, "the paralysis healed, the fracture's slowness II is not back");
            // Everything healed: the slowness goes; a weakness from elsewhere is left
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(weak, 2400, 0));
            for (var e : data.of(p.getUUID())) {
                data.remove(p.getUUID(), e.id());
            }
            com.waylays.arcanes.rp.medical.ConsequenceEffects.sync(p);
            helper.assertTrue(!p.hasEffect(slow), "the slowness stayed after the fracture was healed");
            helper.assertTrue(p.hasEffect(weak), "an effect from elsewhere was taken away");
        } finally {
            while (data.effectsOf(fracture).size() > fractureBefore) {
                data.removeEffect(fracture, data.effectsOf(fracture).size() - 1);
            }
            while (data.effectsOf(paralysis).size() > paralysisBefore) {
                data.removeEffect(paralysis, data.effectsOf(paralysis).size() - 1);
            }
            for (var e : data.of(p.getUUID())) {
                data.remove(p.getUUID(), e.id());
            }
            com.waylays.arcanes.rp.medical.ConsequenceEffects.sync(p);
        }
        helper.succeed();
    }

    /**
     * An incursion (/incursion): it starts in the dimension it was called in (one world or two, red or green), is not
     * over while it comes, fades out after a stop (and then cannot strike), and is cleared once its impact has played out.
     */
    @GameTest(template = "platform", skyAccess = true)
    public static void incursionComesAndGoes(GameTestHelper helper) {
        net.minecraft.server.MinecraftServer server = helper.getLevel().getServer();
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        long now = server.overworld().getGameTime();
        try {
            com.waylays.arcanes.rp.incursion.Incursion.start(level, 1200, 90, now, 2, com.waylays.arcanes.rp.incursion.Incursion.GREEN);
            var s = com.waylays.arcanes.rp.incursion.Incursion.state(server);
            helper.assertTrue(s.on() && s.duration() == 1200 && s.worlds() == 2 && s.style() == com.waylays.arcanes.rp.incursion.Incursion.GREEN
                    && s.dimension().equals(level.dimension().location().toString()), "the incursion did not start as asked");
            helper.assertTrue(!s.over(now + 100000), "an incursion that is coming is over before its end was called");
            helper.assertTrue(com.waylays.arcanes.rp.incursion.Incursion.stop(server), "it could not be stopped");
            helper.assertTrue(!com.waylays.arcanes.rp.incursion.Incursion.impact(server), "it struck after it was stopped");
            s = com.waylays.arcanes.rp.incursion.Incursion.state(server);
            helper.assertTrue(!s.over(s.stop() + 10) && s.over(s.stop() + com.waylays.arcanes.rp.incursion.Incursion.FADE_OUT + 1),
                    "a stopped incursion does not fade out as it should");
            com.waylays.arcanes.rp.incursion.Incursion.start(level, 1200, 0, now, 1, com.waylays.arcanes.rp.incursion.Incursion.RED);
            helper.assertTrue(com.waylays.arcanes.rp.incursion.Incursion.impact(server), "it could not strike");
            s = com.waylays.arcanes.rp.incursion.Incursion.state(server);
            int strike = com.waylays.arcanes.rp.incursion.Incursion.STRIKE;
            // Its warning signs first, then it shows and comes all the way in its time
            helper.assertTrue(s.reveal() == s.start() + com.waylays.arcanes.rp.incursion.Incursion.PRELUDE && s.approach(s.reveal()) == 0
                    && s.approach(s.reveal() + s.duration()) == 1, "it does not show after its warning signs, or does not come in its time");
            // The slowed last seconds and the silence, then the strike; its ashes stay until the game master clears them
            helper.assertTrue(!s.struck(s.impact() + strike - 1) && s.struck(s.impact() + strike), "it does not strike after its silence");
            helper.assertTrue(!s.over(s.impact() + strike + com.waylays.arcanes.rp.incursion.Incursion.WHITE + 100000),
                    "its white does not stay until it is stopped");
            // The end's words: kept, sent with it, cut to their longest
            com.waylays.arcanes.rp.incursion.Incursion.ending(server, "C'est donc comme ça ?|Oui.");
            helper.assertTrue(com.waylays.arcanes.rp.incursion.Incursion.state(server).ending().equals("C'est donc comme ça ?|Oui."),
                    "the end's words did not reach the incursion going on");
            com.waylays.arcanes.rp.incursion.Incursion.ending(server, "x".repeat(com.waylays.arcanes.rp.incursion.Incursion.ENDING_MAX + 50));
            helper.assertTrue(com.waylays.arcanes.rp.incursion.Incursion.state(server).ending().length() == com.waylays.arcanes.rp.incursion.Incursion.ENDING_MAX,
                    "the end's words are not cut to their longest");
            com.waylays.arcanes.rp.incursion.Incursion.ending(server, "");
            helper.assertTrue(com.waylays.arcanes.rp.incursion.Incursion.stop(server), "its white could not be ended");
            s = com.waylays.arcanes.rp.incursion.Incursion.state(server);
            helper.assertTrue(s.impact() > 0 && !s.over(s.stop() + com.waylays.arcanes.rp.incursion.Incursion.FADE_OUT + 1)
                    && s.over(s.stop() + com.waylays.arcanes.rp.incursion.Incursion.WAKE + 1), "the waking up after its white does not last as it should");
        } finally {
            com.waylays.arcanes.rp.incursion.Incursion.clear(server);
        }
        helper.succeed();
    }

    @GameTest(template = "platform", skyAccess = true)
    public static void incursionHurtsButNeverKillsAndRazes(GameTestHelper helper) {
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        // Hurt, never killed: whatever the blow, half a heart is left
        net.minecraft.world.entity.animal.Pig pig = helper.spawn(net.minecraft.world.entity.EntityType.PIG, new BlockPos(1, 2, 1));
        pig.setHealth(3);
        com.waylays.arcanes.rp.incursion.IncursionWorld.hurtSafely(pig, level.damageSources().generic(), 100);
        helper.assertTrue(pig.isAlive() && pig.getHealth() >= 1 && pig.getHealth() < 3, "the incursion did not hurt, or killed: " + pig.getHealth());
        pig.setHealth(1);
        com.waylays.arcanes.rp.incursion.IncursionWorld.hurtSafely(pig, level.damageSources().generic(), 100);
        helper.assertTrue(pig.isAlive() && pig.getHealth() >= 1, "the incursion killed what had half a heart left");
        pig.discard();
        // The impact razes what stands on the land, down to the land, and keeps the land (scorched): a grass block on the
        // platform (its floor is at y 1), a little house on it
        BlockPos ground = new BlockPos(5, 2, 5);
        helper.setBlock(ground, net.minecraft.world.level.block.Blocks.GRASS_BLOCK);
        for (int y = 1; y <= 4; y++) {
            helper.setBlock(ground.above(y), y == 4 ? net.minecraft.world.level.block.Blocks.OAK_SLAB : net.minecraft.world.level.block.Blocks.OAK_PLANKS);
        }
        BlockPos at = helper.absolutePos(ground);
        com.waylays.arcanes.rp.incursion.IncursionWorld.razeColumn(level, at.getX(), at.getZ());
        for (int y = 1; y <= 4; y++) {
            net.minecraft.world.level.block.state.BlockState st = level.getBlockState(at.above(y));
            helper.assertTrue(!st.is(net.minecraft.world.level.block.Blocks.OAK_PLANKS) && !st.is(net.minecraft.world.level.block.Blocks.OAK_SLAB),
                    "the impact left a house standing at " + y + ": " + st);
        }
        helper.assertTrue(!level.getBlockState(at).isAir() && !level.getBlockState(at).is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK),
                "the impact took the land away, or did not scorch it: " + level.getBlockState(at));
        helper.assertTrue(level.getBlockState(at.below()).is(net.minecraft.world.level.block.Blocks.SMOOTH_STONE), "the impact dug under the land");
        helper.succeed();
    }

    @GameTest(template = "platform", skyAccess = true, timeoutTicks = 200)
    public static void eluEndOfTimeIsBuilt(GameTestHelper helper) {
        net.minecraft.server.MinecraftServer server = helper.getLevel().getServer();
        helper.assertTrue(com.waylays.arcanes.rp.incursion.elu.EluWorld.buildsFound(server), "the End of Time's builds are missing");
        net.minecraft.server.level.ServerLevel level = com.waylays.arcanes.rp.incursion.elu.EluWorld.level(server);
        if (level == null) {
            // The test server makes no dimension of a mod's own (the game bakes it only the built-in ones): the builds
            // are tried in its own world, at the same places
            level = helper.getLevel();
        }
        com.waylays.arcanes.rp.incursion.elu.EluWorld.build(level);
        BlockPos door = new BlockPos(com.waylays.arcanes.rp.incursion.elu.EluWorld.DOOR_X, com.waylays.arcanes.rp.incursion.elu.EluWorld.DOOR_Y,
                com.waylays.arcanes.rp.incursion.elu.EluWorld.DOOR_Z);
        helper.assertTrue(level.getBlockState(door).is(Blocks.OCHRE_FROGLIGHT), "the great door is not there: " + level.getBlockState(door));
        helper.assertTrue(!level.getBlockState(BlockPos.containing(com.waylays.arcanes.rp.incursion.elu.EluWorld.ARRIVAL).below()).isAir(),
                "there is no floor where the chosen one arrives");
        helper.assertTrue(!level.getBlockState(BlockPos.containing(com.waylays.arcanes.rp.incursion.elu.EluWorld.PLATFORM).below()).isAir(),
                "there is no platform before the loom");
        helper.assertTrue(!level.getBlockState(BlockPos.containing(com.waylays.arcanes.rp.incursion.elu.EluWorld.GANTRY_START).below()).isAir(),
                "the gantry does not start behind the great door");
        com.waylays.arcanes.rp.incursion.elu.EluWorld.openDoorRing(level, 0, level.random);
        helper.assertTrue(level.getBlockState(door).isAir(), "the great door does not open");
        com.waylays.arcanes.rp.incursion.elu.EluWorld.build(level);
        helper.assertTrue(level.getBlockState(door).is(Blocks.OCHRE_FROGLIGHT), "the great door is not put back for the next time");
        // The chosen one: kept with the incursion, sent with it
        net.minecraft.server.level.ServerPlayer p = net.neoforged.neoforge.common.util.FakePlayerFactory.get(helper.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "chosen_tester"));
        try {
            com.waylays.arcanes.rp.incursion.Incursion.chooseElu(server, p);
            com.waylays.arcanes.rp.incursion.Incursion.start(helper.getLevel(), 1200, 0, server.overworld().getGameTime(), 1, com.waylays.arcanes.rp.incursion.Incursion.RED);
            helper.assertTrue(com.waylays.arcanes.rp.incursion.Incursion.state(server).elu().equals(p.getUUID().toString()),
                    "the incursion does not know its chosen one");
            com.waylays.arcanes.rp.incursion.Incursion.chooseElu(server, null);
            helper.assertTrue(com.waylays.arcanes.rp.incursion.Incursion.state(server).elu().isEmpty(), "the chosen one could not be taken off");
        } finally {
            com.waylays.arcanes.rp.incursion.Incursion.chooseElu(server, null);
            com.waylays.arcanes.rp.incursion.Incursion.clear(server);
        }
        helper.succeed();
    }

    @GameTest(template = "platform", skyAccess = true)
    public static void staffCommandsNeedAnOperator(GameTestHelper helper) {
        net.minecraft.server.MinecraftServer server = helper.getLevel().getServer();
        net.minecraft.server.level.ServerPlayer p = net.neoforged.neoforge.common.util.FakePlayerFactory.get(helper.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "rights_tester"));
        net.minecraft.commands.CommandSourceStack player = p.createCommandSourceStack().withPermission(0).withSuppressedOutput();
        net.minecraft.commands.CommandSourceStack staff = player.withPermission(2);
        com.mojang.brigadier.tree.RootCommandNode<net.minecraft.commands.CommandSourceStack> root = server.getCommands().getDispatcher().getRoot();
        for (String open : new String[] {"me", "try", "roll", "rollmetier", "rollcompetence", "rollmagie", "helpop", "consequence", "conséquence", "chuchoter", "crier", "hrp", "local", "global", "setname", "rp", "taille", "porter"}) {
            com.mojang.brigadier.tree.CommandNode<net.minecraft.commands.CommandSourceStack> n = root.getChild(open);
            helper.assertTrue(n != null && n.canUse(player), "/" + open + " is for every player");
        }
        // Taken out of the mod
        for (String gone : new String[] {"dire", "do", "desc", "examiner"}) {
            helper.assertTrue(root.getChild(gone) == null, "/" + gone + " should be gone");
        }
        helper.assertTrue(root.getChild("horreur").getChild("ballon") == null, "/horreur ballon should be gone");
        helper.assertTrue(root.getChild("peur").getChild("jauge") == null, "/peur jauge should be gone");
        for (String gm : new String[] {"narration", "narrationalone", "narrationchat", "narrationchatalone", "horreur", "peur", "ecrire",
                "declencheur", "voix", "ecran", "arme", "vitesse", "hp", "voir", "pseudos", "invsee", "repair", "back", "warp", "warplist", "warpgrp",
                "setwarp", "delwarp", "meule", "piege", "marchesurleau", "creature",
                "setconsequence", "setconséquence", "setitemconsequence", "setitemconséquence", "seteffetconsequence", "seteffetconséquence", "incursion"}) {
            com.mojang.brigadier.tree.CommandNode<net.minecraft.commands.CommandSourceStack> n = root.getChild(gm);
            helper.assertTrue(n != null, "/" + gm + " is missing");
            helper.assertTrue(!n.canUse(player), "/" + gm + " is open to a player who is not an operator");
            helper.assertTrue(n.canUse(staff), "/" + gm + " is refused to an operator");
        }
        // Open roots with the staff's parts below them
        for (String[] part : new String[][] {{"arcanes", "sorts"}, {"arcanes", "metiers"}, {"rp", "qui"}, {"rp", "nom"}}) {
            com.mojang.brigadier.tree.CommandNode<net.minecraft.commands.CommandSourceStack> n = root.getChild(part[0]).getChild(part[1]);
            helper.assertTrue(n != null && !n.canUse(player) && n.canUse(staff), "/" + part[0] + " " + part[1] + " is not for the staff only");
        }
        helper.assertTrue(root.getChild("porter").getChild("lacher").canUse(player), "/porter lacher is for every player");
        // /taille alone shows one's own size; changing one is the staff's
        server.getCommands().performPrefixedCommand(player, "taille @s 60");
        helper.assertTrue(com.waylays.arcanes.rp.size.Sizes.of(p) != 60, "a player who is not an operator changed a size");

        // The music player
        helper.assertTrue(!p.hasPermissions(2), "the test's player should not be an operator");
        helper.assertTrue(!com.waylays.arcanes.music.MusicRelay.allowed(p), "the music player is open to a player who is not an operator");
        com.waylays.arcanes.music.MusicRelay.start(p, new com.waylays.arcanes.network.MusicPackets.Start("0123456789abcdef0123456789abcdef01234567",
                "test", 1, 16, false, 0, 1000, 10));
        helper.assertTrue(!com.waylays.arcanes.music.MusicRelay.playing(p), "a player who is not an operator played music");

        // The config: a staff tool can be kept to higher operators, not opened to everyone
        for (net.neoforged.neoforge.common.ModConfigSpec.IntValue v : new net.neoforged.neoforge.common.ModConfigSpec.IntValue[] {
                com.waylays.arcanes.rp.RpConfig.WARP_PERMISSION, com.waylays.arcanes.rp.RpConfig.MUSIC_PERMISSION,
                com.waylays.arcanes.rp.RpConfig.HORROR_PERMISSION, com.waylays.arcanes.rp.RpConfig.SCREEN_PERMISSION}) {
            helper.assertTrue(com.waylays.arcanes.rp.RpConfig.get(v, -1) >= 2, v.getPath() + " is below an operator: " + com.waylays.arcanes.rp.RpConfig.get(v, -1));
        }
        helper.succeed();
    }
}
