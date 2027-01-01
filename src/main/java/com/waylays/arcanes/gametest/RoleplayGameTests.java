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
 * for a player in survival, not in creative; every sound /arcanes horreur plays exists; every voice of /arcanes voix stays a clean,
 * audible voice (and the deep one is lower); a character's name is kept and shown; a colour filter put on a screen
 * (/arcanes ecran) is kept, read and taken off; a character's sheet (/ficheedit) keeps its points.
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
     * /arcanes declencheur montrer: the zones near a game master go to their game as boxes to draw (one small packet a second,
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

    /** /arcanes créaturedivine: over those within the distance given, for the time given, until it is stopped. */
    @GameTest(template = "platform", skyAccess = true, batch = "divine", timeoutTicks = 140)
    public static void theDivineOmenIsOverThoseNear(GameTestHelper helper) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var level = helper.getLevel();
        var server = level.getServer();
        var at = helper.absoluteVec(new net.minecraft.world.phys.Vec3(4.5, 2, 4.5));
        var staff = server.createCommandSourceStack().withLevel(level).withPosition(at).withPermission(4).withSuppressedOutput();
        var commands = server.getCommands().getDispatcher();
        commands.execute("arcanes créaturedivine 60 12", staff);
        helper.assertTrue(com.waylays.arcanes.rp.horror.DivineOmen.over(level, at.add(11, 0, 0)), "it is not over what is near");
        helper.assertTrue(!com.waylays.arcanes.rp.horror.DivineOmen.over(level, at.add(13, 0, 0)), "it reaches further than told");
        commands.execute("arcanes créaturedivine stop", staff);
        helper.assertTrue(!com.waylays.arcanes.rp.horror.DivineOmen.over(level, at), "it did not stop");
        commands.execute("arcanes creaturedivine 3 12 20", staff);
        helper.assertTrue(com.waylays.arcanes.rp.horror.DivineOmen.over(level, at), "without its accent it is unknown");
        helper.runAfterDelay(66, () -> {
            helper.assertTrue(!com.waylays.arcanes.rp.horror.DivineOmen.over(level, at), "it outlasts its time");
            helper.succeed();
        });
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
     * does; /arcanes repair to full and to a value; the workshop's durability.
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
        server.getCommands().performPrefixedCommand(source, "arcanes repair 100");
        helper.assertTrue(p.getMainHandItem().getMaxDamage() - p.getMainHandItem().getDamageValue() == 100, "/arcanes repair 100 leaves 100");
        server.getCommands().performPrefixedCommand(source, "arcanes repair full");
        helper.assertTrue(p.getMainHandItem().getDamageValue() == 0, "/arcanes repair full repairs it all");
        helper.succeed();
    }

    /**
     * /arcanes ecran: a look put on a player's screen is kept with them for its time, a colour of one's own is read, a wrong
     * colour changes nothing, "aucun" takes it off; black and white leaves no colour; blind is kept too, the white cane
     * taps and then waits a second, "stop" (and "/arcanes ecran stop" for oneself) gives the sight back.
     */
    @GameTest(template = "platform", skyAccess = true)
    public static void theScreenFilterIsKeptAndTakenOff(GameTestHelper helper) {
        net.minecraft.server.MinecraftServer server = helper.getLevel().getServer();
        net.minecraft.server.level.ServerPlayer p = net.neoforged.neoforge.common.util.FakePlayerFactory.get(helper.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "screen_tester"));
        net.minecraft.commands.CommandSourceStack source = p.createCommandSourceStack().withPermission(4).withSuppressedOutput();
        server.getCommands().performPrefixedCommand(source, "arcanes ecran @s sepia 60 30");
        com.waylays.arcanes.rp.screen.ScreenFilter.Setting s = com.waylays.arcanes.rp.screen.ScreenFilter.current(p);
        helper.assertTrue(s != null && s.look() == com.waylays.arcanes.rp.screen.ScreenFilter.Look.SEPIA && s.force() == 60,
                "/arcanes ecran @s sepia 60 30 is not kept with the player: " + s);
        long left = s.until() - server.overworld().getGameTime();
        helper.assertTrue(left > 580 && left <= 600, "/arcanes ecran for 30 s leaves " + left + " ticks");
        server.getCommands().performPrefixedCommand(source, "arcanes ecran @s couleur 3366ff");
        s = com.waylays.arcanes.rp.screen.ScreenFilter.current(p);
        helper.assertTrue(s != null && s.look() == com.waylays.arcanes.rp.screen.ScreenFilter.Look.COULEUR && s.rgb() == 0x3366FF && s.force() == 100
                && s.until() < 0, "/arcanes ecran @s couleur 3366ff gave " + s);
        server.getCommands().performPrefixedCommand(source, "arcanes ecran @s couleur zzzzzz");
        s = com.waylays.arcanes.rp.screen.ScreenFilter.current(p);
        helper.assertTrue(s != null && s.rgb() == 0x3366FF, "a wrong colour changed the filter: " + s);
        server.getCommands().performPrefixedCommand(source, "arcanes ecran @s aucun");
        helper.assertTrue(com.waylays.arcanes.rp.screen.ScreenFilter.current(p) == null, "/arcanes ecran @s aucun did not take the filter off");
        helper.assertTrue(com.waylays.arcanes.rp.screen.ScreenFilter.parseRgb("#FF8800") == 0xFF8800
                && com.waylays.arcanes.rp.screen.ScreenFilter.parseRgb("0x00ff00") == 0x00FF00
                && com.waylays.arcanes.rp.screen.ScreenFilter.parseRgb("12345") == -1, "colours are not read as RRGGBB");
        float[] look = new float[com.waylays.arcanes.rp.screen.ScreenFilter.Look.SETTINGS];
        com.waylays.arcanes.rp.screen.ScreenFilter.Look.NOIR_ET_BLANC.settings(0, look);
        helper.assertTrue(look[0] == 0 && look[1] == 0, "black and white leaves colour in");
        com.waylays.arcanes.rp.screen.ScreenFilter.Look.COULEUR.settings(0xFF0000, look);
        helper.assertTrue(look[2] == 1 && look[3] == 0 && look[4] == 0, "a colour of one's own is not the one given");
        // Blind: kept like the others; the white cane taps (right click), then waits a second; "stop" gives the sight back
        server.getCommands().performPrefixedCommand(source, "arcanes ecran @s aveugle 70");
        s = com.waylays.arcanes.rp.screen.ScreenFilter.current(p);
        helper.assertTrue(s != null && s.look() == com.waylays.arcanes.rp.screen.ScreenFilter.Look.AVEUGLE && s.force() == 70,
                "/arcanes ecran @s aveugle 70 gave " + s);
        net.minecraft.world.item.ItemStack cane = new net.minecraft.world.item.ItemStack(com.waylays.arcanes.registry.ModItems.CANE.get());
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, cane);
        net.minecraft.world.InteractionResult tap = p.gameMode.useItem(p, helper.getLevel(), cane, net.minecraft.world.InteractionHand.MAIN_HAND);
        helper.assertTrue(tap.consumesAction(), "the white cane does not tap: " + tap);
        helper.assertTrue(p.getCooldowns().isOnCooldown(cane.getItem()), "the white cane does not wait after a tap");
        tap = p.gameMode.useItem(p, helper.getLevel(), cane, net.minecraft.world.InteractionHand.MAIN_HAND);
        helper.assertTrue(!tap.consumesAction(), "the white cane tapped twice at once: " + tap);
        server.getCommands().performPrefixedCommand(source, "arcanes ecran @s stop");
        helper.assertTrue(com.waylays.arcanes.rp.screen.ScreenFilter.current(p) == null, "/arcanes ecran @s stop did not give the sight back");
        server.getCommands().performPrefixedCommand(source, "arcanes ecran @s rouge");
        server.getCommands().performPrefixedCommand(source, "arcanes ecran stop");
        helper.assertTrue(com.waylays.arcanes.rp.screen.ScreenFilter.current(p) == null, "/arcanes ecran stop did not clear one's own screen");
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
        var fractureBefore = data.effectsOf(fracture);
        var paralysisBefore = data.effectsOf(paralysis);
        try {
            data.setEffects(fracture, java.util.List.of());
            data.setEffects(paralysis, java.util.List.of());
            helper.assertTrue(data.addEffect(fracture, new com.waylays.arcanes.rp.medical.Consequences.Effect("minecraft:slowness", 1, 0)), "slowness was not added");
            helper.assertTrue(data.addEffect(fracture, new com.waylays.arcanes.rp.medical.Consequences.Effect("minecraft:nausea", 1, 5)), "nausea was not added");
            helper.assertTrue(data.addEffect(paralysis, new com.waylays.arcanes.rp.medical.Consequences.Effect("minecraft:slowness", 3, 0)), "slowness III was not added");
            // Added again with another level: changed in place, not added twice
            data.addEffect(fracture, new com.waylays.arcanes.rp.medical.Consequences.Effect("minecraft:slowness", 2, 0));
            helper.assertTrue(data.effectsOf(fracture).size() == 2, "the same lasting effect was added twice");
            data.add(p.getUUID(), fracture, "", "tester");
            com.waylays.arcanes.rp.medical.ConsequenceEffects.given(p, fracture, 0);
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
            data.setEffects(fracture, fractureBefore);
            data.setEffects(paralysis, paralysisBefore);
            for (var e : data.of(p.getUUID())) {
                data.remove(p.getUUID(), e.id());
            }
            com.waylays.arcanes.rp.medical.ConsequenceEffects.sync(p);
        }
        helper.succeed();
    }

    /**
     * The effects the consequences come with, as asked for, and the needle and the bandage among the healing items; those
     * of a bleeding and of a poisoning start only after a while; a bleeding left eight minutes makes its carrier collapse,
     * a new consequence with its note; a death starts the time over, and what is healed takes its effects with it.
     */
    @GameTest(template = "platform", skyAccess = true)
    public static void consequencesGetWorseWithTime(GameTestHelper helper) {
        var effects = net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT;
        net.minecraft.server.level.ServerPlayer p = net.neoforged.neoforge.common.util.FakePlayerFactory.get(helper.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "bleeding_tester"));
        com.waylays.arcanes.rp.medical.Consequences.Data data = com.waylays.arcanes.rp.medical.Consequences.data(helper.getLevel().getServer());
        java.util.Map<com.waylays.arcanes.rp.medical.Consequences.Kind, String> asked = new java.util.EnumMap<>(com.waylays.arcanes.rp.medical.Consequences.Kind.class);
        for (var kind : com.waylays.arcanes.rp.medical.Consequences.Kind.values()) {
            asked.put(kind, switch (kind) {
                case BRULURE -> "minecraft:weakness 1 0";
                case FRACTURE -> "arcanes_oublies:bone_fracture 2 0";
                case DOMMAGES_INTERNES -> "minecraft:slowness 1 0";
                case HEMORRAGIE -> "minecraft:nausea 1 30, minecraft:slowness 2 120, minecraft:blindness 1 210, minecraft:slowness 5 480";
                case ORGANE_TOUCHE -> "minecraft:mining_fatigue 3 0, minecraft:darkness 1 0";
                case MEMBRE_COUPE -> "minecraft:weakness 1 0, minecraft:slowness 1 0";
                case INTOXICATION -> "minecraft:poison 1 30, minecraft:wither 1 300";
                case PLAIES_SUPERFICIELLES, INFECTION -> "";
                case PARALYSIE -> "minecraft:slowness 5 0, minecraft:mining_fatigue 3 0";
                case HEMORRAGIE_GRAVE -> "minecraft:slowness 5 0";
            });
        }
        asked.forEach((kind, wanted) -> {
            String is = data.effectsOf(kind).stream().map(e -> e.id() + " " + e.level() + " " + e.after()).collect(java.util.stream.Collectors.joining(", "));
            helper.assertTrue(is.equals(wanted), kind + " gives [" + is + "], not [" + wanted + "]");
            data.effectsOf(kind).forEach(e -> helper.assertTrue(e.lasting() && com.waylays.arcanes.rp.medical.ConsequenceEffects.holder(e.id()) != null,
                    e.id() + " of " + kind + " is not an effect that lasts"));
        });
        net.minecraft.world.item.ItemStack needle = new net.minecraft.world.item.ItemStack(com.waylays.arcanes.registry.ModItems.NEEDLE.get());
        net.minecraft.world.item.ItemStack bandage = new net.minecraft.world.item.ItemStack(com.waylays.arcanes.registry.ModItems.BANDAGE.get());
        var bleeding = com.waylays.arcanes.rp.medical.Consequences.Kind.HEMORRAGIE;
        var collapse = com.waylays.arcanes.rp.medical.Consequences.Kind.HEMORRAGIE_GRAVE;
        helper.assertTrue(data.curesOf(com.waylays.arcanes.rp.medical.Consequences.Kind.PLAIES_SUPERFICIELLES).stream().anyMatch(s -> s.is(needle.getItem())),
                "the needle does not heal the superficial wounds");
        helper.assertTrue(data.curesOf(bleeding).stream().anyMatch(s -> s.is(bandage.getItem())), "the bandage does not heal the bleeding");
        var nausea = net.minecraft.world.effect.MobEffects.CONFUSION;
        var slow = net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN;
        var blind = net.minecraft.world.effect.MobEffects.BLINDNESS;
        try {
            data.add(p.getUUID(), bleeding, "", "tester");
            int[] ages = {29, 1, 90, 90, 269, 1};
            String[] on = {"", "n", "n s1", "n s1 b", "n s1 b", "n s4 b"};
            for (int i = 0; i < ages.length; i++) {
                com.waylays.arcanes.rp.medical.Consequences.age(p, ages[i]);
                com.waylays.arcanes.rp.medical.ConsequenceEffects.sync(p);
                String is = ((p.hasEffect(nausea) ? "n " : "") + (p.hasEffect(slow) ? "s" + p.getEffect(slow).getAmplifier() + " " : "")
                        + (p.hasEffect(blind) ? "b" : "")).strip();
                helper.assertTrue(is.equals(on[i]), "after " + data.of(p.getUUID()).get(0).age() + " s of bleeding: [" + is + "], not [" + on[i] + "]");
                helper.assertTrue(data.carries(p.getUUID(), collapse) == (i == ages.length - 1), "the collapse came at the wrong time (step " + i + ")");
            }
            helper.assertTrue(data.of(p.getUUID()).stream().anyMatch(e -> e.kind() == collapse.ordinal() && !e.note().isBlank()), "the collapse has no note");
            com.waylays.arcanes.rp.medical.Consequences.age(p, 600);
            helper.assertTrue(data.of(p.getUUID()).size() == 2, "the collapse came twice");
            // It is kept with the world, its age too
            var again = com.waylays.arcanes.rp.medical.Consequences.Data.load(data.save(new net.minecraft.nbt.CompoundTag(), helper.getLevel().registryAccess()),
                    helper.getLevel().registryAccess());
            helper.assertTrue(again.of(p.getUUID()).get(0).age() == 1080 && again.effectsOf(bleeding).equals(data.effectsOf(bleeding))
                    && again.curesOf(bleeding).size() == data.curesOf(bleeding).size(), "the consequences' time or settings were lost with the world");
            // The bandage: the bleeding, then the collapse
            helper.assertTrue(com.waylays.arcanes.rp.medical.Consequences.heal(p, p, bandage) && com.waylays.arcanes.rp.medical.Consequences.heal(p, p, bandage)
                    && data.of(p.getUUID()).isEmpty(), "two bandages did not stop the bleeding and the collapse");
            // (a player on the server's list has them brought up to date by the healing itself; this one is on none)
            com.waylays.arcanes.rp.medical.ConsequenceEffects.sync(p);
            helper.assertTrue(!p.hasEffect(nausea) && !p.hasEffect(slow) && !p.hasEffect(blind), "the bleeding's effects stayed once it was stopped");
            helper.assertTrue(effects.containsKey(net.minecraft.resources.ResourceLocation.parse("arcanes_oublies:bone_fracture")), "no bone fracture effect");
        } finally {
            for (var e : data.of(p.getUUID())) {
                data.remove(p.getUUID(), e.id());
            }
            com.waylays.arcanes.rp.medical.ConsequenceEffects.sync(p);
        }
        helper.succeed();
    }

    /**
     * The needle and the bandage: nothing to treat, nothing opens; a failed care heals nothing and keeps the item; done
     * well it heals one consequence and uses the item up, on oneself or on someone else, but only on who is near.
     */
    @GameTest(template = "platform", skyAccess = true)
    public static void theNeedleAndTheBandageAreWorkedWith(GameTestHelper helper) {
        var level = helper.getLevel();
        net.minecraft.server.level.ServerPlayer healer = net.neoforged.neoforge.common.util.FakePlayerFactory.get(level,
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "healer_tester"));
        net.minecraft.server.level.ServerPlayer hurt = net.neoforged.neoforge.common.util.FakePlayerFactory.get(level,
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "hurt_tester"));
        var at = helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 3, 2.5));
        healer.setPos(at);
        hurt.setPos(at.add(1.5, 0, 0));
        com.waylays.arcanes.rp.medical.Consequences.Data data = com.waylays.arcanes.rp.medical.Consequences.data(level.getServer());
        var wounds = com.waylays.arcanes.rp.medical.Consequences.Kind.PLAIES_SUPERFICIELLES;
        var bleeding = com.waylays.arcanes.rp.medical.Consequences.Kind.HEMORRAGIE;
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        try {
            healer.setItemInHand(hand, new net.minecraft.world.item.ItemStack(com.waylays.arcanes.registry.ModItems.NEEDLE.get()));
            helper.assertTrue(!com.waylays.arcanes.rp.medical.Care.start(healer, healer), "the needle was worked with and there was no wound");
            data.add(healer.getUUID(), wounds, "", "tester");
            helper.assertTrue(com.waylays.arcanes.rp.medical.Care.start(healer, healer), "the needle did not open its minigame");
            helper.assertTrue(!com.waylays.arcanes.rp.medical.Care.start(healer, healer), "a second one opened over the first");
            com.waylays.arcanes.metier.MetierService.finishForTest(healer, .1f, false);
            helper.assertTrue(data.carries(healer.getUUID(), wounds) && healer.getMainHandItem().getDamageValue() == 1, "a failed stitching healed, or did not wear the needle");
            helper.assertTrue(com.waylays.arcanes.rp.medical.Care.start(healer, healer), "the needle did not open its minigame again");
            com.waylays.arcanes.metier.MetierService.finishForTest(healer, .9f, false);
            helper.assertTrue(!data.carries(healer.getUUID(), wounds), "the wound sewn is still open");
            helper.assertTrue(healer.getMainHandItem().getDamageValue() == 2 && healer.getMainHandItem().getMaxDamage() == 5,
                    "the needle was not worn once more: " + healer.getMainHandItem().getDamageValue() + " of " + healer.getMainHandItem().getMaxDamage());
            for (int i = 0; i < 3; i++) {
                data.add(healer.getUUID(), wounds, "", "tester");
                helper.assertTrue(com.waylays.arcanes.rp.medical.Care.start(healer, healer), "the needle did not serve five times");
                com.waylays.arcanes.metier.MetierService.finishForTest(healer, .9f, false);
            }
            helper.assertTrue(healer.getMainHandItem().isEmpty(), "the needle served more than five times");
            // The scalpel: internal damage healed, a cut to sew in its place
            var internal = com.waylays.arcanes.rp.medical.Consequences.Kind.DOMMAGES_INTERNES;
            net.minecraft.world.item.ItemStack scalpel = new net.minecraft.world.item.ItemStack(com.waylays.arcanes.registry.ModItems.SCALPEL.get());
            helper.assertTrue(scalpel.getMaxDamage() == 15, "the scalpel serves " + scalpel.getMaxDamage() + " times");
            data.add(healer.getUUID(), internal, "", "tester");
            helper.assertTrue(com.waylays.arcanes.rp.medical.Consequences.heal(healer, healer, scalpel), "the scalpel did not heal internal damage");
            helper.assertTrue(!data.carries(healer.getUUID(), internal) && data.carries(healer.getUUID(), wounds), "the scalpel left no cut to sew");
            // The bandage on someone else: only the bleeding, and only near them
            data.add(hurt.getUUID(), wounds, "", "tester");
            data.add(hurt.getUUID(), bleeding, "", "tester");
            healer.setItemInHand(hand, new net.minecraft.world.item.ItemStack(com.waylays.arcanes.registry.ModItems.BANDAGE.get(), 2));
            hurt.setPos(at.add(20, 0, 0));
            helper.assertTrue(!com.waylays.arcanes.rp.medical.Care.start(healer, hurt), "someone twenty blocks away was treated");
            hurt.setPos(at.add(1.5, 0, 0));
            helper.assertTrue(com.waylays.arcanes.rp.medical.Care.start(healer, hurt), "the bandage did not open its minigame on someone else");
            com.waylays.arcanes.metier.MetierService.finishForTest(healer, .6f, false);
            helper.assertTrue(!data.carries(hurt.getUUID(), bleeding) && data.carries(hurt.getUUID(), wounds) && healer.getMainHandItem().getCount() == 1,
                    "the bandage did not stop the bleeding alone, for one bandage");
        } finally {
            for (var p : new net.minecraft.server.level.ServerPlayer[] {healer, hurt}) {
                for (var e : data.of(p.getUUID())) {
                    data.remove(p.getUUID(), e.id());
                }
                com.waylays.arcanes.rp.medical.ConsequenceEffects.sync(p);
                p.setItemInHand(hand, net.minecraft.world.item.ItemStack.EMPTY);
            }
        }
        helper.succeed();
    }

    /** /arcanes attributs: a base value set, kept through death, put back; one that does not exist refused. */
    @GameTest(template = "platform", skyAccess = true)
    public static void attributesAreSetAndKept(GameTestHelper helper) {
        var p = net.neoforged.neoforge.common.util.FakePlayerFactory.get(helper.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "attributes_tester"));
        var again = net.neoforged.neoforge.common.util.FakePlayerFactory.get(helper.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "attributes_again"));
        var armor = net.minecraft.world.entity.ai.attributes.Attributes.ARMOR;
        var id = armor.unwrapKey().orElseThrow().location();
        double usual = p.getAttribute(armor).getBaseValue();
        helper.assertTrue(com.waylays.arcanes.rp.attributes.PlayerAttributes.lines(p).size() > 60, "only "
                + com.waylays.arcanes.rp.attributes.PlayerAttributes.lines(p).size() + " attributes are listed");
        helper.assertTrue(com.waylays.arcanes.rp.attributes.PlayerAttributes.set(p, id, 12.0) && p.getAttribute(armor).getBaseValue() == 12, "the armour was not set");
        helper.assertTrue(!com.waylays.arcanes.rp.attributes.PlayerAttributes.set(p, com.waylays.arcanes.ArcanesOublies.id("nothing"), 1.0), "an attribute that does not exist was set");
        com.waylays.arcanes.rp.attributes.PlayerAttributes.onClone(new net.neoforged.neoforge.event.entity.player.PlayerEvent.Clone(again, p, true));
        helper.assertTrue(again.getAttribute(armor).getBaseValue() == 12, "the armour set was lost with death");
        com.waylays.arcanes.rp.attributes.PlayerAttributes.set(p, id, null);
        helper.assertTrue(p.getAttribute(armor).getBaseValue() == usual, "the armour was not put back");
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
        helper.assertTrue(root.getChild("arcanes").getChild("horreur").getChild("ballon") == null, "/arcanes horreur ballon should be gone");
        helper.assertTrue(root.getChild("arcanes").getChild("peur").getChild("jauge") == null, "/arcanes peur jauge should be gone");
        for (String gm : new String[] {"narration", "narrationalone", "narrationchat", "narrationchatalone", "horreur", "peur", "ecrire",
                "declencheur", "voix", "ecran", "arme", "vitesse", "hp", "voir", "pseudos", "invsee", "repair", "back", "warp", "warplist", "warpgrp",
                "setwarp", "delwarp", "meule", "piege", "piège", "marchesurleau", "creature", "sorts", "metiers", "metier", "attributs", "hologramme", "void", "ec", "vitessefly",
                "ficheedit", "pardonrunes", "taille", "porter", "qui", "nom",
                "setconsequence", "setconséquence", "setitemconsequence", "setitemconséquence", "seteffetconsequence", "seteffetconséquence"}) {
            boolean alone = com.waylays.arcanes.rp.OpCommands.alone(gm);
            com.mojang.brigadier.tree.CommandNode<net.minecraft.commands.CommandSourceStack> n = (alone ? root : root.getChild("arcanes")).getChild(gm);
            helper.assertTrue(n != null, (alone ? "/" : "/arcanes ") + gm + " is missing");
            helper.assertTrue((alone ? root.getChild("arcanes") : root).getChild(gm) == null || gm.equals("taille") || gm.equals("porter"), gm + " is there both with and without /arcanes");
            helper.assertTrue(!n.canUse(player), "/arcanes " + gm + " is open to a player who is not an operator");
            helper.assertTrue(n.canUse(staff), "/arcanes " + gm + " is refused to an operator");
        }
        // What a hologram or a trigger kept from before the commands moved still works
        helper.assertTrue(com.waylays.arcanes.rp.OpCommands.current(server, "/ecran @s stop").equals("arcanes ecran @s stop"), "an old command is not brought up to date");
        helper.assertTrue(com.waylays.arcanes.rp.OpCommands.current(server, "/arcanes warp Taverne").equals("warp Taverne"), "a command that came out of /arcanes is not brought up to date");
        helper.assertTrue(com.waylays.arcanes.rp.OpCommands.current(server, "give @s stone").equals("give @s stone"), "a command of the game was changed");
        helper.assertTrue(root.getChild("porter").getChild("lacher").canUse(player), "/porter lacher is for every player");
        // /taille alone shows one's own size; changing one is the staff's
        server.getCommands().performPrefixedCommand(player, "arcanes taille @s 60");
        helper.assertTrue(com.waylays.arcanes.rp.size.Sizes.of(p) != 60, "a player who is not an operator changed a size");

        // The music player
        helper.assertTrue(!p.hasPermissions(2), "the test's player should not be an operator");
        helper.assertTrue(!com.waylays.arcanes.music.MusicRelay.allowed(p), "the music player is open to a player who is not an operator");
        com.waylays.arcanes.music.MusicRelay.start(p, new com.waylays.arcanes.network.MusicPackets.Start("0123456789abcdef0123456789abcdef01234567",
                "test", 1, 16, false, 0, 1000, 10, p.level().dimension(), p.position()));
        helper.assertTrue(!com.waylays.arcanes.music.MusicRelay.playing(p), "a player who is not an operator played music");
        // Music stays where it was set off, and carries far from there: not from the player, wherever they go
        net.minecraft.world.phys.Vec3 there = p.position();
        com.waylays.arcanes.music.MusicRelay.begin(p, new com.waylays.arcanes.network.MusicPackets.Start("0123456789abcdef0123456789abcdef01234567",
                "test", 1, 200, false, 0, 1000, 10, p.level().dimension(), there));
        helper.assertTrue(com.waylays.arcanes.music.MusicRelay.carries(p, p), "music is not heard where it was set off");
        p.setPos(there.add(190, 0, 0));
        helper.assertTrue(com.waylays.arcanes.music.MusicRelay.carries(p, p), "music that carries 200 blocks is not heard 190 blocks away");
        p.setPos(there.add(210, 0, 0));
        helper.assertTrue(!com.waylays.arcanes.music.MusicRelay.carries(p, p), "the music followed the player who set it off");
        p.setPos(there);
        com.waylays.arcanes.music.MusicRelay.stop(p);
        helper.assertTrue(!com.waylays.arcanes.music.MusicRelay.playing(p), "the music did not stop");

        // The config: a staff tool can be kept to higher operators, not opened to everyone
        for (net.neoforged.neoforge.common.ModConfigSpec.IntValue v : new net.neoforged.neoforge.common.ModConfigSpec.IntValue[] {
                com.waylays.arcanes.rp.RpConfig.WARP_PERMISSION, com.waylays.arcanes.rp.RpConfig.MUSIC_PERMISSION,
                com.waylays.arcanes.rp.RpConfig.HORROR_PERMISSION, com.waylays.arcanes.rp.RpConfig.SCREEN_PERMISSION}) {
            helper.assertTrue(com.waylays.arcanes.rp.RpConfig.get(v, -1) >= 2, v.getPath() + " is below an operator: " + com.waylays.arcanes.rp.RpConfig.get(v, -1));
        }
        helper.succeed();
    }

    /** A loot box: filled from its list as it is opened, emptied by hand only, new again once its time is up, known to the list, edited by game masters alone. */
    @GameTest(template = "platform", batch = "lootbox")
    public static void aLootBoxFillsItselfAgain(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(4, 2, 4));
        String dim = level.dimension().location().toString();
        level.setBlockAndUpdate(at, com.waylays.arcanes.registry.ModBlocks.LOOT_BOX.get().defaultBlockState());
        helper.assertTrue(level.getBlockEntity(at) instanceof com.waylays.arcanes.rp.lootbox.LootBoxBlockEntity, "the loot box holds nothing");
        boolean[] staff = {false};
        var gm = new net.neoforged.neoforge.common.util.FakePlayer(level, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "LootKeeper")) {
            @Override
            public boolean hasPermissions(int needed) {
                return staff[0];
            }
        };
        gm.moveTo(at.getX() + .5, at.getY(), at.getZ() + 2.5);
        var blade = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD);
        blade.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Relique"));
        gm.getInventory().setItem(0, blade);
        gm.getInventory().setItem(1, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 3));
        java.util.function.BiConsumer<String, double[]> act = (op, v) -> com.waylays.arcanes.rp.lootbox.LootBoxes.act(gm,
                new com.waylays.arcanes.rp.lootbox.LootBoxes.Up(op, dim, at, (int) v[0], v[1], ""));
        java.util.function.Supplier<com.waylays.arcanes.rp.lootbox.LootBoxes.Info> info = () -> com.waylays.arcanes.rp.lootbox.LootBoxes.get(level.getServer()).all().stream()
                .filter(i -> i.pos().equals(at)).findFirst().orElse(null);
        // Known once its place has ticked
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(info.get() != null, "the list does not know it");
            act.accept("add", new double[] {0, 0});
            helper.assertTrue(info.get().entries() == 0, "a mere player edited it");
            staff[0] = true;
            act.accept("add", new double[] {0, 0});
            act.accept("add", new double[] {1, 0});
            act.accept("chance", new double[] {1, 0});
            act.accept("every", new double[] {0, 600});
            helper.assertTrue(info.get().entries() == 2 && info.get().every() == 600, "the list is not up to date: " + info.get());
            helper.assertTrue(level.getBlockState(at).getValue(com.waylays.arcanes.rp.lootbox.LootBoxBlock.FULL), "it does not show that it is full");
            // Twice round: taken, empty, then new again
            for (int round = 0; round < 2; round++) {
                net.minecraft.world.inventory.AbstractContainerMenu menu = com.waylays.arcanes.rp.lootbox.LootBoxes.menu(gm, at);
                helper.assertTrue(menu != null, "it does not open (round " + round + ")");
                int found = -1, things = 0;
                for (int i = 0; i < 27; i++) {
                    if (menu.getSlot(i).hasItem()) {
                        found = i;
                        things++;
                    }
                }
                helper.assertTrue(things == 1, "one thing is sure and one never there, and it holds " + things);
                helper.assertTrue(menu.getSlot(found).getItem().getHoverName().getString().equals("Relique"), "it is not the very thing that was put in it");
                helper.assertTrue(!menu.getSlot((found + 1) % 27).mayPlace(blade), "things can be put in it");
                menu.quickMoveStack(gm, found);
                helper.assertTrue(!menu.getSlot(found).hasItem(), "it cannot be taken");
                menu.removed(gm);
                helper.assertTrue(com.waylays.arcanes.rp.lootbox.LootBoxes.menu(gm, at) == null, "it opens though it is empty");
                helper.assertTrue(!level.getBlockState(at).getValue(com.waylays.arcanes.rp.lootbox.LootBoxBlock.FULL), "it still shows as full");
                com.waylays.arcanes.rp.lootbox.LootBoxes.pass(601);
                ((com.waylays.arcanes.rp.lootbox.LootBoxBlockEntity) level.getBlockEntity(at)).due();
                helper.assertTrue(level.getBlockState(at).getValue(com.waylays.arcanes.rp.lootbox.LootBoxBlock.FULL), "it did not fill again");
            }
            level.removeBlock(at, false);
            helper.assertTrue(info.get() == null, "it is still in the list once gone");
            helper.succeed();
        });
    }
}
