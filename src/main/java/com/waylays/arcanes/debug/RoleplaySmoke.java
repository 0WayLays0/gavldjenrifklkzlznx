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
 * words written on a wall; a colour filter on the screen (/ecran: black and white, sepia, off), then blind (an anvil
 * and the cane light the outlines up), then /ecran stop; body heat (/ecran chaleur, then chaleur_aveugle, four creatures in
 * front: warm, cold, burning), then /ecran stop; a size of 100 cm (the hitbox with it); the weapons' workshop on a sword with chance effects; health set by /hp;
 * the character's sheet (/ficheedit: its +1 and -1 kept and shown; /fiche: shown as kept); the medical system (/setconséquence,
 * /setitemconséquence, /seteffetconséquence and a fracture's slowness on its carrier, a bandage healing with a right click,
 * /conséquence); an incursion (/incursion: its warning signs, on its way, two worlds near, green by night, the tears, a meteor, the rush
 * filmed from in front of the player, the screen breaking and its shards, the white and the end's words, waking up, the ashes).
 * One step every few ticks.
 */
final class RoleplaySmoke {
    private static final int TICKS_PER_STEP = 12;
    /** The creatures summoned to be seen by their heat (/ecran chaleur), sent away after. */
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
            command(mc, "voix masque");
            command(mc, "voix normale");
            command(mc, "horreur son @s rire");
            command(mc, "horreur murmure @s Tu flotteras aussi...");
        });
        STEPS.add(mc -> command(mc, "horreur sang @s 12"));
        STEPS.add(mc -> command(mc, "horreur brouillard @s 30"));
        STEPS.add(mc -> command(mc, "horreur peur @s 6"));
        STEPS.add(mc -> {
            command(mc, "horreur stop @s");
            HorrorClient.effect(new HorrorNet.Effect("narration", 200, "La pluie tombait sur la ville depuis trois jours.", 0, 0, 0));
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
        // The game masters' colour filter on one's own screen (/ecran): it shows through the screen's shader, then goes
        STEPS.add(mc -> command(mc, "ecran @s noir_et_blanc"));
        STEPS.add(mc -> {
            if (ScreenFilterClient.shown() < .5f || !ScreenFilterClient.working()) {
                fail.accept("/ecran noir_et_blanc does not show (" + ScreenFilterClient.shown() + ", shader working: " + ScreenFilterClient.working() + ")");
            }
            ClientSmokeTest.shot(mc, "ecran", "ecran_noir_et_blanc");
            command(mc, "ecran @s sepia 80 30");
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "ecran", "ecran_sepia");
            command(mc, "ecran @s aucun");
        });
        STEPS.add(mc -> {
            if (ScreenFilterClient.shown() > .4f) {
                fail.accept("/ecran aucun did not take the filter off (" + ScreenFilterClient.shown() + ")");
            }
            command(mc, "ecran @s aveugle");
            command(mc, "item replace entity @s weapon.mainhand with arcanes_oublies:cane");
        });
        // Blind: all black, sounds light up the outlines round where they rang (an anvil falling, the white cane's tap)
        STEPS.add(mc -> {
            if (BlindScreen.shown() < .5f) {
                fail.accept("/ecran aveugle does not darken the screen (" + BlindScreen.shown() + ")");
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
            command(mc, "ecran stop");
        });
        STEPS.add(mc -> {
            if (BlindScreen.shown() > .4f) {
                fail.accept("/ecran stop did not give the sight back (" + BlindScreen.shown() + ")");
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
            command(mc, "ecran @s chaleur");
        });
        STEPS.add(mc -> {
            if (ThermalScreen.shown() < .5f || !ThermalScreen.working() || ThermalScreen.bodies() < 3) {
                fail.accept("/ecran chaleur does not show the warm bodies (" + ThermalScreen.shown() + ", working: " + ThermalScreen.working()
                        + ", bodies: " + ThermalScreen.bodies() + ")");
            }
            ClientSmokeTest.shot(mc, "ecran", "ecran_chaleur");
            command(mc, "ecran @s chaleur_aveugle");
        });
        STEPS.add(mc -> {
            if (BlindScreen.shown() < .5f || ThermalScreen.shown() < .5f || ThermalScreen.bodies() < 3) {
                fail.accept("/ecran chaleur_aveugle is not blind with the warm bodies (blind " + BlindScreen.shown() + ", heat " + ThermalScreen.shown()
                        + ", bodies: " + ThermalScreen.bodies() + ")");
            }
            mc.level.playSound(mc.player, mc.player.getX() + 3, mc.player.getY(), mc.player.getZ() + 1, net.minecraft.sounds.SoundEvents.ANVIL_LAND,
                    net.minecraft.sounds.SoundSource.BLOCKS, 1, 1);
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "ecran", "ecran_chaleur_aveugle");
            command(mc, "ecran stop");
        });
        STEPS.add(mc -> {
            if (BlindScreen.shown() > .4f || ThermalScreen.shown() > .4f) {
                fail.accept("/ecran stop did not take the heat off (blind " + BlindScreen.shown() + ", heat " + ThermalScreen.shown() + ")");
            }
            server(mc, p -> p.serverLevel().getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(net.minecraft.world.entity.Mob.class),
                    m -> m.getTags().contains(HEAT_TAG)).forEach(net.minecraft.world.entity.Entity::discard));
        });
        STEPS.add(mc -> {
            if (!RpService.closesEyes("/me ferme lentement... non: Il ferme les yeux") || RpService.closesEyes("ferme la porte")) {
                fail.accept("closed eyes are not told apart in /me");
            }
            command(mc, "taille @s 100");
        });
        STEPS.add(mc -> {
            if (Math.abs(mc.player.getBbHeight() - 1.0f) > .05f) {
                fail.accept("at 100 cm the player is " + mc.player.getBbHeight() + " blocks tall");
            }
            command(mc, "taille @s normale");
            server(mc, p -> {
                ItemStack sword = new ItemStack(Items.IRON_SWORD);
                sword.set(Arms.PROCS.get(), List.of(new Proc("*feu", 5, 1, 4, false, false), new Proc("minecraft:poison", 10, 2, 5, false, false)));
                p.setItemInHand(InteractionHand.MAIN_HAND, sword);
            });
        });
        STEPS.add(mc -> mc.setScreen(new WorkshopScreen(mc.player.getMainHandItem())));
        STEPS.add(mc -> {
            mc.setScreen(null);
            server(mc, p -> {
                Body.setHealth(p, 40);
                if (Math.abs(p.getMaxHealth() - 40) > .01f) {
                    fail.accept("/hp 40 gave " + p.getMaxHealth() + " health");
                }
                Body.setHealth(p, 20);
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            });
        });
        // The character's sheet: /ficheedit opens it with its buttons, each press is kept and shown; /fiche shows it as kept
        int forge = Fiches.index("forge"), purete = Fiches.index("purete");
        STEPS.add(mc -> command(mc, "ficheedit " + mc.player.getGameProfile().getName()));
        STEPS.add(mc -> {
            if (!(mc.screen instanceof FicheScreen sheet) || !sheet.editing()) {
                fail.accept("/ficheedit did not open the sheet with its buttons (" + mc.screen + ")");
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
        // The medical system: /setconséquence gives a bleeding with its note, /setitemconséquence shows a named paper that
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
            command(mc, "setconséquence " + mc.player.getGameProfile().getName());
        });
        STEPS.add(mc -> {
            if (!(mc.screen instanceof com.waylays.arcanes.rp.medical.client.ConsequenceScreen screen) || !screen.editing()) {
                fail.accept("/setconséquence did not open the consequences with the game masters' tools (" + mc.screen + ")");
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
            command(mc, "setitemconséquence");
        });
        STEPS.add(mc -> {
            if (!(mc.screen instanceof com.waylays.arcanes.rp.medical.client.CureScreen screen) || screen.count(bleeding.ordinal()) < 1) {
                fail.accept("/setitemconséquence did not show the bandage healing the bleeding (" + mc.screen + ")");
            }
            ClientSmokeTest.shot(mc, "consequences", "setitemconsequence");
            command(mc, "seteffetconséquence");
        });
        STEPS.add(mc -> {
            if (!(mc.screen instanceof com.waylays.arcanes.rp.medical.client.ConsequenceEffectScreen screen)
                    || screen.count(com.waylays.arcanes.rp.medical.Consequences.Kind.FRACTURE.ordinal()) < 1) {
                fail.accept("/seteffetconséquence did not show the fracture's slowness (" + mc.screen + ")");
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
        // An incursion (/incursion), filmed over a world it spares (the smoke test goes on using it): its warning signs by
        // day; on its way; two worlds near; one world green by night; the tears behind the player; a meteor; near; the
        // slowed last seconds; the silence and the screen breaking; the white clearing; the ashes
        var I = new Object() {
            void start(Minecraft mc, int worlds, int style, int ago, long dayTime, float yaw, float pitch) {
                server(mc, p -> {
                    p.serverLevel().setDayTime(dayTime);
                    com.waylays.arcanes.rp.incursion.Incursion.start(p.serverLevel(), 2400, 0, p.serverLevel().getGameTime() - ago, worlds, style);
                });
                mc.player.setYRot(yaw);
                mc.player.setXRot(pitch);
            }

            /** The impact, as if called {@code ago} ticks before now. */
            void impact(Minecraft mc, int ago) {
                server(mc, p -> com.waylays.arcanes.rp.incursion.Incursion.impact(p.server, p.serverLevel().getGameTime() - ago));
            }
        };
        int prelude = com.waylays.arcanes.rp.incursion.Incursion.PRELUDE, strike = com.waylays.arcanes.rp.incursion.Incursion.STRIKE;
        STEPS.add(mc -> {
            com.waylays.arcanes.rp.incursion.IncursionWorld.spared = true;
            I.start(mc, 1, com.waylays.arcanes.rp.incursion.Incursion.RED, prelude * 7 / 10, 3000, 0, -24);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            if (!com.waylays.arcanes.rp.incursion.client.IncursionClient.here() || com.waylays.arcanes.rp.incursion.client.IncursionClient.approach() > 0) {
                fail.accept("the incursion's warning signs are not on, or it shows before them");
            }
            ClientSmokeTest.shot(mc, "incursion", "incursion_omens");
            I.start(mc, 1, com.waylays.arcanes.rp.incursion.Incursion.RED, prelude + 1500, 5000, 0, -24);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            if (com.waylays.arcanes.rp.incursion.client.IncursionClient.approach() < .5f || com.waylays.arcanes.rp.incursion.client.IncursionClient.red() <= 0) {
                fail.accept("the incursion is not in the sky (approach " + com.waylays.arcanes.rp.incursion.client.IncursionClient.approach() + ")");
            }
            if (!com.waylays.arcanes.rp.incursion.client.IncursionClient.hideClouds()) {
                fail.accept("the game's own clouds are not hidden under the incursion's storm");
            }
            ClientSmokeTest.shot(mc, "incursion", "incursion_approach");
            I.start(mc, 2, com.waylays.arcanes.rp.incursion.Incursion.RED, prelude + 2330, 5000, 0, -24);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "incursion", "incursion_two_worlds");
            if (!com.waylays.arcanes.rp.incursion.client.IncursionClient.gradeWorking()) {
                fail.accept("the incursion's film grade did not work");
            }
            I.start(mc, 1, com.waylays.arcanes.rp.incursion.Incursion.GREEN, prelude + 2280, 18000, 0, -24);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "incursion", "incursion_night_green");
            I.start(mc, 1, com.waylays.arcanes.rp.incursion.Incursion.RED, prelude + 2310, 6000, 180, -38);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "incursion", "incursion_tears");
            mc.player.setYRot(0);
            mc.player.setXRot(-20);
            server(mc, p -> com.waylays.arcanes.rp.incursion.IncursionMeteor.photo(p.serverLevel(), p.position().add(-6, 19, 34),
                    new net.minecraft.world.phys.Vec3(.25, -.35, 0), 3.2f));
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "incursion", "incursion_meteor");
            I.start(mc, 1, com.waylays.arcanes.rp.incursion.Incursion.RED, prelude + 2390, 6000, 0, -24);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "incursion", "incursion_near");
            I.impact(mc, 0);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "incursion", "incursion_rush");
            if (mc.options.getCameraType() != net.minecraft.client.CameraType.THIRD_PERSON_FRONT) {
                fail.accept("the incursion's last seconds are not filmed from in front of the player");
            }
            I.impact(mc, strike - 18);
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "incursion", "incursion_breaking");
            if (mc.options.getCameraType() == net.minecraft.client.CameraType.THIRD_PERSON_FRONT) {
                fail.accept("the camera was not given back after the incursion's shot");
            }
            I.impact(mc, strike - 4);
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "incursion", "incursion_shards");
            server(mc, p -> com.waylays.arcanes.rp.incursion.Incursion.ending(p.server, "C'est donc comme ça que tout va se finir ?|Ensemble, au moins."));
            I.impact(mc, strike + 640);
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "incursion", "incursion_white");
            server(mc, p -> com.waylays.arcanes.rp.incursion.Incursion.stop(p.server, p.serverLevel().getGameTime() - 100));
        });
        STEPS.add(mc -> ClientSmokeTest.shot(mc, "incursion", "incursion_wake"));
        // Waking up further: the world under the ashes
        for (int i = 0; i < 11; i++) {
            STEPS.add(mc -> {
            });
        }
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "incursion", "incursion_ashes");
            server(mc, p -> {
                com.waylays.arcanes.rp.incursion.Incursion.clear(p.server);
                com.waylays.arcanes.rp.incursion.Incursion.ending(p.server, "");
                com.waylays.arcanes.rp.incursion.IncursionWorld.spared = false;
                p.serverLevel().setDayTime(6000);
                for (var m : p.serverLevel().getEntities(com.waylays.arcanes.registry.ModEntities.INCURSION_METEOR.get(), x -> true)) {
                    m.discard();
                }
            });
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            if (!com.waylays.arcanes.rp.incursion.client.IncursionClient.released()) {
                fail.accept("the incursion did not give the camera or the sounds' loudness back");
            }
        });
        // The chosen one's film at the End of Time (each moment set straight, then photographed)
        var E = new Object() {
            void at(Minecraft mc, int phase, int attempt, int step, long ago) {
                server(mc, p -> com.waylays.arcanes.rp.incursion.elu.Elu.testAt(p, phase, attempt, step, ago));
            }
        };
        STEPS.add(mc -> E.at(mc, com.waylays.arcanes.rp.incursion.elu.Elu.ARRIVAL, 1, 0, 40));
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> E.at(mc, com.waylays.arcanes.rp.incursion.elu.Elu.ARRIVAL, 1, 0, 60));
        STEPS.add(mc -> {
            if (!com.waylays.arcanes.rp.incursion.elu.client.EluClient.inScene()) {
                fail.accept("the chosen one is not at the End of Time");
            }
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "elu", "elu_arrival");
            E.at(mc, com.waylays.arcanes.rp.incursion.elu.Elu.WAITING, 1, 1, 320);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "elu", "elu_board");
            E.at(mc, com.waylays.arcanes.rp.incursion.elu.Elu.CORRIDOR, 1, 0, 100);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "elu", "elu_corridor");
            E.at(mc, com.waylays.arcanes.rp.incursion.elu.Elu.ARCHIVES, 1, 1, 60);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "elu", "elu_archives");
            E.at(mc, com.waylays.arcanes.rp.incursion.elu.Elu.TRIBUNAL, 1, 1, 120);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "elu", "elu_tribunal");
            E.at(mc, com.waylays.arcanes.rp.incursion.elu.Elu.TRIBUNAL, 1, 2, 40);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "elu", "elu_escape");
            E.at(mc, com.waylays.arcanes.rp.incursion.elu.Elu.HUB, 1, 0, 80);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "elu", "elu_hub");
            E.at(mc, com.waylays.arcanes.rp.incursion.elu.Elu.FRAGMENT, 0, 0, 100);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "elu", "elu_fige");
            E.at(mc, com.waylays.arcanes.rp.incursion.elu.Elu.FRAGMENT, 1, 0, 100);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "elu", "elu_cendres");
            E.at(mc, com.waylays.arcanes.rp.incursion.elu.Elu.FRAGMENT, 2, 0, 100);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "elu", "elu_englouti");
            E.at(mc, com.waylays.arcanes.rp.incursion.elu.Elu.ELEVATOR, 1, 1, 200);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "elu", "elu_lift");
            E.at(mc, com.waylays.arcanes.rp.incursion.elu.Elu.THEATER, 1, 1, 300);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "elu", "elu_film");
            E.at(mc, com.waylays.arcanes.rp.incursion.elu.Elu.THEATER, 1, 1, 700);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "elu", "elu_film_code");
            E.at(mc, com.waylays.arcanes.rp.incursion.elu.Elu.CONTROL, 1, 0, 100);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "elu", "elu_control");
            E.at(mc, com.waylays.arcanes.rp.incursion.elu.Elu.DOOR, 1, 0, 200);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "elu", "elu_farewell");
            E.at(mc, com.waylays.arcanes.rp.incursion.elu.Elu.DOOR, 1, 0, 520);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "elu", "elu_door");
            E.at(mc, com.waylays.arcanes.rp.incursion.elu.Elu.GANTRY, 1, 0, 300);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "elu", "elu_gantry");
            E.at(mc, com.waylays.arcanes.rp.incursion.elu.Elu.ATTEMPT, 2, 0, 1500);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "elu", "elu_attempt");
            E.at(mc, com.waylays.arcanes.rp.incursion.elu.Elu.FAIL, 1, 0, 14);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "elu", "elu_fail");
            E.at(mc, com.waylays.arcanes.rp.incursion.elu.Elu.FAIL, 1, 0, 112);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "elu", "elu_rewind");
            E.at(mc, com.waylays.arcanes.rp.incursion.elu.Elu.SUCCESS, 3, 0, 30);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "elu", "elu_success");
            E.at(mc, com.waylays.arcanes.rp.incursion.elu.Elu.SUCCESS, 3, 0, 96);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "elu", "elu_explode");
            E.at(mc, com.waylays.arcanes.rp.incursion.elu.Elu.SUCCESS, 3, 0, 200);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "elu", "elu_branches");
            E.at(mc, com.waylays.arcanes.rp.incursion.elu.Elu.THRONE, 3, 0, 140);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "elu", "elu_throne");
            E.at(mc, com.waylays.arcanes.rp.incursion.elu.Elu.THRONE, 3, 0, 310);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "elu", "elu_title");
            E.at(mc, com.waylays.arcanes.rp.incursion.elu.Elu.THRONE, 3, 0, 600);
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "elu", "elu_seated");
            server(mc, p -> {
                com.waylays.arcanes.rp.incursion.elu.Elu.wake(p.server);
                p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(com.waylays.arcanes.registry.ModItems.HORNED_CROWN.get()));
            });
        });
        STEPS.add(mc -> {
        });
        STEPS.add(mc -> {
            if (com.waylays.arcanes.rp.incursion.elu.client.EluClient.inScene()) {
                fail.accept("the chosen one was not brought back from the End of Time");
            }
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
        });
        STEPS.add(mc -> {
            ClientSmokeTest.shot(mc, "elu", "elu_crown");
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            server(mc, p -> p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, ItemStack.EMPTY));
        });
        // Back from another dimension the client builds the whole world round it again (slow on the test's software
        // drawing): time for it before what comes next watches entities tick by tick
        for (int i = 0; i < 25; i++) {
            STEPS.add(mc -> {
            });
        }
    }
}
