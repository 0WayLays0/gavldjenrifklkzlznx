package com.waylays.arcanes.debug;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.rp.RpRegistry;
import com.waylays.arcanes.rp.RpService;
import com.waylays.arcanes.rp.arms.Arms;
import com.waylays.arcanes.rp.arms.Proc;
import com.waylays.arcanes.rp.arms.client.WorkshopScreen;
import com.waylays.arcanes.rp.horror.HorrorNet;
import com.waylays.arcanes.rp.horror.WallWriting;
import com.waylays.arcanes.rp.horror.client.HorrorClient;
import com.waylays.arcanes.rp.screen.client.ScreenFilterClient;
import com.waylays.arcanes.rp.screen.client.BlindScreen;
import com.waylays.arcanes.rp.screen.client.ThermalScreen;
import com.waylays.arcanes.rp.sheet.Fiches;
import com.waylays.arcanes.rp.sheet.client.FicheScreen;
import com.waylays.arcanes.rp.size.Body;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * The client test's part for the role play and the game masters' tools (once part of Époque RP): a character's name,
 * an action and a roll in the chat; the tools of fear on oneself (a whisper, blood, fog, fear, a narration);
 * words written on a wall; a colour filter on the screen (/arcanes ecran: black and white, sepia, off), then blind (an anvil
 * and the cane light the outlines up), then /arcanes ecran stop; body heat (/arcanes ecran chaleur, then chaleur_aveugle, four creatures in
 * front: warm, cold, burning), then /arcanes ecran stop; a size of 100 cm (the hitbox with it); the weapons' workshop on a sword with chance effects; health set by /arcanes hp;
 * the character's sheet (/arcanes ficheedit: its +1 and -1 kept and shown; /fiche: shown as kept); the medical system (/arcanes setconséquence,
 * /arcanes setitemconséquence, /arcanes seteffetconséquence and a fracture's slowness on its carrier, a bandage healing with a right click,
 * /conséquence).
 * One step every few ticks.
 */
final class RoleplaySmoke {
    private static final int TICKS_PER_STEP = 12;
    /** The creatures summoned to be seen by their heat (/arcanes ecran chaleur), sent away after. */
    private static final String HEAT_TAG = "arcanes_heat_smoke";
    private static final List<Consumer<Minecraft>> STEPS = new ArrayList<>();
    private static int step = -1;
    private static int lastTick;
    private static boolean failed;

    private RoleplaySmoke() {}

    /** Runs the next step when it is time; whether all are done. {@code fail} is told each failure. */
    static boolean run(Minecraft mc, int ticks, Consumer<String> fail) {
        if (step < 0) {
            plan(fail);
            step = 0;
            lastTick = ticks;
        }
        if (step >= STEPS.size()) {
            return true;
        }
        if (ticks - lastTick < TICKS_PER_STEP) {
            return false;
        }
        lastTick = ticks;
        try {
            STEPS.get(step++).accept(mc);
        } catch (Throwable t) {
            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the role play's step {}", step - 1, t);
            fail.accept("the role play's step " + (step - 1) + " threw " + t);
            step = STEPS.size();
            mc.setScreen(null);
        }
        if (step >= STEPS.size()) {
            ArcanesOublies.LOGGER.info("[SmokeTest] role play: {} steps done{}", STEPS.size(), failed ? " (with failures)" : "");
        }
        return step >= STEPS.size();
    }

    private static void command(Minecraft mc, String cmd) {
        mc.player.connection.sendCommand(cmd);
    }

    /** Runs {@code action} on the server, with the player's own server side. */
    private static void server(Minecraft mc, Consumer<ServerPlayer> action) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID id = mc.player.getUUID();
        server.execute(() -> {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) {
                action.accept(p);
            }
        });
    }

    private static void plan(Consumer<String> fail0) {
        Consumer<String> fail = msg -> {
            failed = true;
            fail0.accept(msg);
        };
        STEPS.add(mc -> {
            command(mc, "setname Thomas Hale");
            command(mc, "me ouvre lentement la porte de la cave");
            command(mc, "roll 1d20");
        });
        STEPS.add(mc -> {
            if (!mc.player.getDisplayName().getString().equals("Thomas Hale")) {
                fail.accept("the character's name is not shown: " + mc.player.getDisplayName().getString());
            }
            var server = mc.getSingleplayerServer();
            var team = server == null ? null : server.getScoreboard().getPlayersTeam(mc.player.getScoreboardName());
            if (team == null || team.getNameTagVisibility() != net.minecraft.world.scores.Team.Visibility.NEVER) {
                fail.accept("the names over the heads are not hidden by default");
            }
            command(mc, "arcanes voix masque");
            command(mc, "arcanes voix normale");
            command(mc, "arcanes horreur son @s rire");
            command(mc, "arcanes horreur murmure @s Tu flotteras aussi...");
        });
        STEPS.add(mc -> command(mc, "arcanes horreur sang @s 12"));
        STEPS.add(mc -> command(mc, "arcanes horreur brouillard @s 30"));
        STEPS.add(mc -> command(mc, "arcanes horreur peur @s 6"));
        STEPS.add(mc -> {
            command(mc, "arcanes horreur stop @s");
            HorrorClient.effect(new HorrorNet.Effect("narration", 200, "La pluie tombait sur la ville depuis trois jours.", 0, 0, 0));
        });
        // Something divine is near: the sky shuts over whoever stands there, looked at from the ground up
        STEPS.add(mc -> {
            HorrorClient.effect(new HorrorNet.Effect("stop", 0, "", 0, 0, 0));
            command(mc, "arcanes créaturedivine 30 60 40");
        });
        STEPS.add(mc -> {});
        STEPS.add(mc -> mc.gui.getChat().clearMessages(false));
        STEPS.add(mc -> {
            if (com.waylays.arcanes.rp.horror.client.DivineSky.shown(1) < .9f) {
                fail.accept("/arcanes créaturedivine does not shut the sky (" + com.waylays.arcanes.rp.horror.client.DivineSky.shown(1) + ")");
            }
            ClientSmokeTest.shot(mc, "divine", "divine_1");
            mc.player.setXRot(-38);
            mc.player.xRotO = -38;
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "divine", "divine_2");
            mc.player.setXRot(-88);
            mc.player.xRotO = -88;
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "divine", "divine_3");
            mc.player.setXRot(0);
            mc.player.xRotO = 0;
            command(mc, "arcanes créaturedivine stop");
        });
        STEPS.add(mc -> {
            HorrorClient.effect(new HorrorNet.Effect("stop", 0, "", 0, 0, 0));
            server(mc, p -> {
                Direction dir = p.getDirection();
                Vec3 at = p.getEyePosition().add(Vec3.atLowerCornerOf(dir.getNormal()).scale(3));
                WallWriting w = new WallWriting(RpRegistry.WRITING.get(), p.level());
                w.setPos(at.x, at.y, at.z);
                w.setup("IL EST REVENU", "sang", dir.getOpposite().get3DDataValue(), .5f, 0);
                p.level().addFreshEntity(w);
            });
        });
        // The game masters' colour filter on one's own screen (/arcanes ecran): it shows through the screen's shader, then goes
        STEPS.add(mc -> command(mc, "arcanes ecran @s noir_et_blanc"));
        STEPS.add(mc -> {
            if (ScreenFilterClient.shown() < .5f || !ScreenFilterClient.working()) {
                fail.accept("/arcanes ecran noir_et_blanc does not show (" + ScreenFilterClient.shown() + ", shader working: " + ScreenFilterClient.working() + ")");
            }
            ClientSmokeTest.shot(mc, "ecran", "ecran_noir_et_blanc");
            command(mc, "arcanes ecran @s sepia 80 30");
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "ecran", "ecran_sepia");
            command(mc, "arcanes ecran @s aucun");
        });
        STEPS.add(mc -> {
            if (ScreenFilterClient.shown() > .4f) {
                fail.accept("/arcanes ecran aucun did not take the filter off (" + ScreenFilterClient.shown() + ")");
            }
            command(mc, "arcanes ecran @s aveugle");
            command(mc, "item replace entity @s weapon.mainhand with arcanes_oublies:cane");
        });
        // Blind: all black, sounds light up the outlines round where they rang (an anvil falling, the white cane's tap)
        STEPS.add(mc -> {
            if (BlindScreen.shown() < .5f) {
                fail.accept("/arcanes ecran aveugle does not darken the screen (" + BlindScreen.shown() + ")");
            }
            // Played by the world (as the player's own sounds are), so taken even where there is no sound device (CI)
            mc.level.playSound(mc.player, mc.player.getX() + 3, mc.player.getY(), mc.player.getZ() + 1, net.minecraft.sounds.SoundEvents.ANVIL_LAND,
                    net.minecraft.sounds.SoundSource.BLOCKS, 1, 1);
            // The white cane, used as a player does (right click): the server plays its tap for those around
            if (!mc.player.getMainHandItem().is(com.waylays.arcanes.registry.ModItems.CANE.get())) {
                fail.accept("the white cane is not in hand (" + mc.player.getMainHandItem() + ")");
            }
            mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND);
        });
        STEPS.add(mc -> {
            if (!BlindScreen.working() || BlindScreen.heard() < 2) {
                fail.accept("the blind screen does not draw the waves (shader working: " + BlindScreen.working() + ", waves: " + BlindScreen.heard() + ")");
            }
            ClientSmokeTest.shot(mc, "ecran", "ecran_aveugle");
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "ecran", "ecran_aveugle_2");
            command(mc, "arcanes ecran stop");
        });
        STEPS.add(mc -> {
            if (BlindScreen.shown() > .4f) {
                fail.accept("/arcanes ecran stop did not give the sight back (" + BlindScreen.shown() + ")");
            }
            // Body heat: four creatures standing still in front (warm-blooded, a villager and a pig; cold, a husk; burning, a strider)
            server(mc, p -> {
                Vec3 ahead = Vec3.directionFromRotation(0, p.getYRot());
                Vec3 right = new Vec3(-ahead.z, 0, ahead.x);
                net.minecraft.world.entity.EntityType<?>[] types = {net.minecraft.world.entity.EntityType.VILLAGER,
                        net.minecraft.world.entity.EntityType.HUSK, net.minecraft.world.entity.EntityType.STRIDER,
                        net.minecraft.world.entity.EntityType.PIG};
                for (int i = 0; i < types.length; i++) {
                    if (types[i].create(p.level()) instanceof net.minecraft.world.entity.Mob mob) {
                        Vec3 at = p.position().add(ahead.scale(2.4)).add(right.scale(-1.8 + i * 1.2));
                        mob.moveTo(at.x, p.getY(), at.z, p.getYRot() + 180, 0);
                        mob.setNoAi(true);
                        mob.setPersistenceRequired();
                        mob.addTag(HEAT_TAG);
                        p.level().addFreshEntity(mob);
                    }
                }
            });
            command(mc, "arcanes ecran @s chaleur");
        });
        STEPS.add(mc -> {
            if (ThermalScreen.shown() < .5f || !ThermalScreen.working() || ThermalScreen.bodies() < 3) {
                fail.accept("/arcanes ecran chaleur does not show the warm bodies (" + ThermalScreen.shown() + ", working: " + ThermalScreen.working()
                        + ", bodies: " + ThermalScreen.bodies() + ")");
            }
            ClientSmokeTest.shot(mc, "ecran", "ecran_chaleur");
            command(mc, "arcanes ecran @s chaleur_aveugle");
        });
        STEPS.add(mc -> {
            if (BlindScreen.shown() < .5f || ThermalScreen.shown() < .5f || ThermalScreen.bodies() < 3) {
                fail.accept("/arcanes ecran chaleur_aveugle is not blind with the warm bodies (blind " + BlindScreen.shown() + ", heat " + ThermalScreen.shown()
                        + ", bodies: " + ThermalScreen.bodies() + ")");
            }
            mc.level.playSound(mc.player, mc.player.getX() + 3, mc.player.getY(), mc.player.getZ() + 1, net.minecraft.sounds.SoundEvents.ANVIL_LAND,
                    net.minecraft.sounds.SoundSource.BLOCKS, 1, 1);
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "ecran", "ecran_chaleur_aveugle");
            command(mc, "arcanes ecran stop");
        });
        STEPS.add(mc -> {
            if (BlindScreen.shown() > .4f || ThermalScreen.shown() > .4f) {
                fail.accept("/arcanes ecran stop did not take the heat off (blind " + BlindScreen.shown() + ", heat " + ThermalScreen.shown() + ")");
            }
            server(mc, p -> p.serverLevel().getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(net.minecraft.world.entity.Mob.class),
                    m -> m.getTags().contains(HEAT_TAG)).forEach(net.minecraft.world.entity.Entity::discard));
        });
        STEPS.add(mc -> {
            if (!RpService.closesEyes("/me ferme lentement... non: Il ferme les yeux") || RpService.closesEyes("ferme la porte")) {
                fail.accept("closed eyes are not told apart in /me");
            }
            command(mc, "arcanes taille @s 100");
        });
        STEPS.add(mc -> {
            if (Math.abs(mc.player.getBbHeight() - 1.0f) > .05f) {
                fail.accept("at 100 cm the player is " + mc.player.getBbHeight() + " blocks tall");
            }
            command(mc, "arcanes taille @s normale");
            server(mc, p -> {
                ItemStack sword = new ItemStack(Items.IRON_SWORD);
                sword.set(Arms.PROCS.get(), List.of(new Proc("*feu", 5, 1, 4, false, false), new Proc("minecraft:poison", 10, 2, 5, false, false)));
                p.setItemInHand(InteractionHand.MAIN_HAND, sword);
            });
        });
        STEPS.add(mc -> mc.setScreen(new WorkshopScreen(mc.player.getMainHandItem())));
        // The workshop's stats, enchantments and NBT tabs, each drawn (and photographed with "arme" in the shots)
        for (int tab : new int[] {2, 3, 5}) {
            STEPS.add(mc -> {
                if (mc.screen instanceof WorkshopScreen w) {
                    w.showTab(tab);
                } else {
                    fail.accept("the weapons' workshop did not open");
                }
            });
            STEPS.add(mc -> ClientSmokeTest.shot(mc, "arme", "arme_tab_" + tab));
        }
        STEPS.add(mc -> {
            mc.setScreen(null);
            server(mc, p -> {
                Body.setHealth(p, 40);
                if (Math.abs(p.getMaxHealth() - 40) > .01f) {
                    fail.accept("/arcanes hp 40 gave " + p.getMaxHealth() + " health");
                }
                Body.setHealth(p, 20);
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            });
        });
        // The screen effects, each given in turn and photographed (with "screen_fx" in the shots)
        String[] fx = {"spotted_vision", "purple_veins", "red_veins", "green_veins", "blurred_vision", "crystals", "sweat", "stains"};
        for (String name : fx) {
            STEPS.add(mc -> server(mc, p -> {
                for (String other : fx) {
                    p.removeEffect(net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.getHolder(com.waylays.arcanes.ArcanesOublies.id(other)).orElseThrow());
                }
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.getHolder(com.waylays.arcanes.ArcanesOublies.id(name)).orElseThrow(), 400, 1));
            }));
            STEPS.add(mc -> com.waylays.arcanes.rp.screen.client.ScreenFxClient.snap());
            STEPS.add(mc -> ClientSmokeTest.shot(mc, "screen_fx", "screen_fx_" + name));
        }
        STEPS.add(mc -> server(mc, p -> {
            for (String other : fx) {
                p.removeEffect(net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.getHolder(com.waylays.arcanes.ArcanesOublies.id(other)).orElseThrow());
            }
        }));
        // The character's sheet: /arcanes ficheedit opens it with its buttons, each press is kept and shown; /fiche shows it as kept
        int forge = Fiches.index("forge"), purete = Fiches.index("purete");
        STEPS.add(mc -> command(mc, "arcanes ficheedit " + mc.player.getGameProfile().getName()));
        STEPS.add(mc -> {
            if (!(mc.screen instanceof FicheScreen sheet) || !sheet.editing()) {
                fail.accept("/arcanes ficheedit did not open the sheet with its buttons (" + mc.screen + ")");
                return;
            }
            sheet.press(forge, 1);
            sheet.press(forge, 1);
            sheet.press(0, -1);
            sheet.press(purete, 3);
        });
        STEPS.add(mc -> {
            if (!(mc.screen instanceof FicheScreen sheet) || sheet.value(forge) != 2 || sheet.value(0) != -1 || sheet.value(purete) != 3) {
                fail.accept("the sheet's presses were not kept and shown (" + mc.screen + ")");
            }
            ClientSmokeTest.shot(mc, "fiche", "ficheedit");
            command(mc, "fiche");
        });
        STEPS.add(mc -> {
            if (!(mc.screen instanceof FicheScreen sheet) || sheet.editing() || sheet.value(forge) != 2) {
                fail.accept("/fiche did not show the sheet as kept (" + mc.screen + ")");
            }
            ClientSmokeTest.shot(mc, "fiche", "fiche");
            mc.setScreen(null);
        });
        // The medical system: /arcanes setconséquence gives a bleeding with its note, /arcanes setitemconséquence shows a named paper that
        // heals it, a right click with that paper heals it (one used), /conséquence shows the player's own (none left)
        var bleeding = com.waylays.arcanes.rp.medical.Consequences.Kind.HEMORRAGIE;
        ItemStack bandage = new ItemStack(Items.PAPER, 3);
        bandage.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Bandage"));
        STEPS.add(mc -> {
            server(mc, p -> {
                com.waylays.arcanes.rp.medical.Consequences.data(p.server).addCure(bleeding, bandage);
                // A fracture slows whoever carries it (Slowness II as long as it is carried)
                com.waylays.arcanes.rp.medical.Consequences.data(p.server).addEffect(com.waylays.arcanes.rp.medical.Consequences.Kind.FRACTURE,
                        new com.waylays.arcanes.rp.medical.Consequences.Effect("minecraft:slowness", 2, 0));
                p.setItemInHand(InteractionHand.MAIN_HAND, bandage.copy());
            });
            command(mc, "arcanes setconséquence " + mc.player.getGameProfile().getName());
        });
        STEPS.add(mc -> {
            if (!(mc.screen instanceof com.waylays.arcanes.rp.medical.client.ConsequenceScreen screen) || !screen.editing()) {
                fail.accept("/arcanes setconséquence did not open the consequences with the game masters' tools (" + mc.screen + ")");
                return;
            }
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.waylays.arcanes.rp.medical.Consequences.Edit(mc.player.getUUID(),
                    com.waylays.arcanes.rp.medical.Consequences.Edit.ADD, bleeding.ordinal(), 0, "Entaille profonde au bras gauche, faite par une lame rouillée"));
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.waylays.arcanes.rp.medical.Consequences.Edit(mc.player.getUUID(),
                    com.waylays.arcanes.rp.medical.Consequences.Edit.ADD, com.waylays.arcanes.rp.medical.Consequences.Kind.FRACTURE.ordinal(), 0, "Tibia droit"));
        });
        STEPS.add(mc -> {
            if (!(mc.screen instanceof com.waylays.arcanes.rp.medical.client.ConsequenceScreen screen) || screen.count() != 2) {
                fail.accept("the consequences given were not shown (" + mc.screen + ")");
            }
            ClientSmokeTest.shot(mc, "consequences", "setconsequence");
            command(mc, "arcanes setitemconséquence");
        });
        STEPS.add(mc -> {
            if (!(mc.screen instanceof com.waylays.arcanes.rp.medical.client.CureScreen screen) || screen.count(bleeding.ordinal()) < 1) {
                fail.accept("/arcanes setitemconséquence did not show the bandage healing the bleeding (" + mc.screen + ")");
            }
            ClientSmokeTest.shot(mc, "consequences", "setitemconsequence");
            command(mc, "arcanes seteffetconséquence");
        });
        STEPS.add(mc -> {
            if (!(mc.screen instanceof com.waylays.arcanes.rp.medical.client.ConsequenceEffectScreen screen)
                    || screen.count(com.waylays.arcanes.rp.medical.Consequences.Kind.FRACTURE.ordinal()) < 1) {
                fail.accept("/arcanes seteffetconséquence did not show the fracture's slowness (" + mc.screen + ")");
            }
            ClientSmokeTest.shot(mc, "consequences", "seteffetconsequence");
            mc.setScreen(null);
        });
        // The bandage, used with a right click, heals the bleeding
        STEPS.add(mc -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND));
        STEPS.add(mc -> {
            server(mc, p -> {
                var left = com.waylays.arcanes.rp.medical.Consequences.data(p.server).of(p.getUUID());
                if (left.size() != 1 || left.get(0).kind() != com.waylays.arcanes.rp.medical.Consequences.Kind.FRACTURE.ordinal()) {
                    fail.accept("the bandage did not heal the bleeding alone (" + left.size() + " left)");
                }
                // The fracture still carried, its slowness on the player
                var slow = p.getEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN);
                if (slow == null || slow.getAmplifier() != 1) {
                    fail.accept("the fracture's Slowness II is not on the player who carries it (" + slow + ")");
                }
                // One used up, as any item used (none in creative mode, as the game does)
                int expected = p.getAbilities().instabuild ? 3 : 2;
                if (p.getMainHandItem().getCount() != expected) {
                    fail.accept("the bandage was not used up as it should (" + p.getMainHandItem().getCount() + " left, " + expected + " expected)");
                }
            });
            command(mc, "conséquence");
        });
        STEPS.add(mc -> {
            if (!(mc.screen instanceof com.waylays.arcanes.rp.medical.client.ConsequenceScreen screen) || screen.editing() || screen.count() != 1) {
                fail.accept("/conséquence did not show the player's own consequences, read only (" + mc.screen + ")");
            }
            ClientSmokeTest.shot(mc, "consequences", "consequence");
            mc.setScreen(null);
            server(mc, p -> {
                var data = com.waylays.arcanes.rp.medical.Consequences.data(p.server);
                data.removeCure(bleeding, bandage);
                var fracture = com.waylays.arcanes.rp.medical.Consequences.Kind.FRACTURE;
                for (int i = data.effectsOf(fracture).size() - 1; i >= 0; i--) {
                    if (data.effectsOf(fracture).get(i).id().equals("minecraft:slowness")) {
                        data.removeEffect(fracture, i);
                    }
                }
                data.of(p.getUUID()).forEach(e -> data.remove(p.getUUID(), e.id()));
                com.waylays.arcanes.rp.medical.ConsequenceEffects.sync(p);
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            });
        });
        loot(fail);
    }

    /** A loot box: put down, filled from what is carried, listed, opened. */
    private static void loot(Consumer<String> fail) {
        java.util.function.Function<net.minecraft.world.entity.player.Player, net.minecraft.core.BlockPos> before = p -> p.blockPosition().relative(p.getDirection(), 2);
        STEPS.add(mc -> {
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            mc.player.setXRot(28);
            mc.player.xRotO = 28;
            server(mc, p -> {
                var box = com.waylays.arcanes.registry.ModBlocks.LOOT_BOX.get().defaultBlockState()
                        .setValue(com.waylays.arcanes.rp.lootbox.LootBoxBlock.FACING, p.getDirection().getOpposite());
                p.level().setBlockAndUpdate(before.apply(p), box);
                p.level().setBlockAndUpdate(before.apply(p).relative(p.getDirection().getClockWise(), 2), box);
                ItemStack blade = new ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD);
                blade.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Lame du Veilleur").withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE));
                blade.set(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                p.getInventory().setItem(1, blade);
                p.getInventory().setItem(2, new ItemStack(net.minecraft.world.item.Items.GOLD_INGOT, 5));
                p.getInventory().setItem(3, new ItemStack(com.waylays.arcanes.registry.ModItems.LOOT_BOX.get()));
            });
        });
        STEPS.add(mc -> command(mc, "arcanes lootbox edit"));
        STEPS.add(mc -> {
            if (!(mc.screen instanceof com.waylays.arcanes.rp.triggers.client.TriggerUi)) {
                fail.accept("/arcanes lootbox edit opened nothing (" + mc.screen + ")");
            }
            String dim = mc.level.dimension().location().toString();
            var at = before.apply(mc.player);
            for (Object[] act : new Object[][] {{"name", 0, 0.0, "Coffre du Veilleur"}, {"every", 0, 7200.0, ""}, {"add", 1, 0.0, ""}, {"add", 2, 0.0, ""}, {"chance", 1, 35.5, ""}, {"add", 3, 0.0, ""}}) {
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.waylays.arcanes.rp.lootbox.LootBoxes.Up((String) act[0], dim, at, (int) act[1], (double) act[2], (String) act[3]));
            }
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "lootbox", "lootbox_edit");
            mc.setScreen(null);
            server(mc, p -> {
                if (!(p.level().getBlockEntity(before.apply(p)) instanceof com.waylays.arcanes.rp.lootbox.LootBoxBlockEntity)
                        || com.waylays.arcanes.rp.lootbox.LootBoxes.get(p.server).all().stream().noneMatch(i -> i.pos().equals(before.apply(p)) && i.entries() == 3 && i.every() == 7200)) {
                    fail.accept("the loot box did not take what was put in it");
                }
            });
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "lootbox", "lootbox_full");
            command(mc, "arcanes lootbox list");
        });
        STEPS.add(mc -> {
            if (!(mc.screen instanceof com.waylays.arcanes.rp.triggers.client.TriggerUi)) {
                fail.accept("/arcanes lootbox list opened nothing (" + mc.screen + ")");
            }
            ClientSmokeTest.shot(mc, "lootbox", "lootbox_list");
            mc.setScreen(null);
            server(mc, p -> {
                var at = before.apply(p);
                p.level().getBlockState(at).useWithoutItem(p.level(), p, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
            });
        });
        STEPS.add(mc -> {
            if (!(mc.screen instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen)) {
                fail.accept("the loot box does not open (" + mc.screen + ")");
            }
            ClientSmokeTest.shot(mc, "lootbox", "lootbox_open");
            mc.player.closeContainer();
            server(mc, p -> {
                p.level().removeBlock(before.apply(p), false);
                p.level().removeBlock(before.apply(p).relative(p.getDirection().getClockWise(), 2), false);
                for (int i = 1; i < 4; i++) {
                    p.getInventory().setItem(i, ItemStack.EMPTY);
                }
            });
            mc.player.setXRot(0);
        });
    }
}
