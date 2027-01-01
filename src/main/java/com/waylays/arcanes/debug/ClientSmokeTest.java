package com.waylays.arcanes.debug;

import com.mojang.blaze3d.platform.NativeImage;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.CreativeTabFilter;
import com.waylays.arcanes.registry.ModCreativeTabs;
import com.waylays.arcanes.registry.ModItems;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.SummoningSpell;
import com.waylays.arcanes.spells.physical.LongswordParrySkill;
import com.waylays.arcanes.spells.physical.PhysicalAnimations;
import com.waylays.arcanes.spells.physical.PhysicalSkill;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.player.ClientSpellCastHelper;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import javax.imageio.ImageIO;

/**
 * Automated client test, only with {@code -Darcanes.autotest=true} (CI job {@code client-smoke}, headless under xvfb).
 * Creates a creative world, holds the school's spellbook, then casts every addon spell (level 5) at a target dummy in
 * front of the camera, one every few seconds, so every spell entity, particle and renderer runs on a real client.
 * Summoning spells are then cast again, which must send their summons away. Fighting moves are done sword in hand
 * close to the dummy, with their body animation played on the player (the parry is put to the test by the dummy, so
 * the riposte plays too); every animation they use must have loaded.
 * The camera is in third person so the caster, its spellbook and the shells around it are drawn too.
 * A client crash ends the run with a crash report; a spell that throws is logged as {@code [SmokeTest] FAIL}.
 * The run ends with {@code [SmokeTest] PASS} or {@code [SmokeTest] FAIL ...} and stops the client.
 * A watchdog halts the JVM (exit code 3) if the whole run takes too long.
 * With {@code -Darcanes.shots=a,b,prefix_*,school:x} the casts of those spells are also photographed a few times, each picture
 * logged as base64 JPEG lines {@code [SmokeShot] name part/parts data}, so CI shows what they look like
 * ({@code world_tree_end} also photographs a World Tree's end, after the last spell). With {@code goblin}, a goblin is
 * photographed before the spells (see {@link GoblinPhotos}).
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class ClientSmokeTest {
    private static final boolean ENABLED = Boolean.getBoolean("arcanes.autotest");
    private static final int SPELL_LEVEL = 5;
    private static final int SETTLE_TICKS = 100;
    private static final int TICKS_PER_SPELL = 80;
    /** Later than the slowest summons takes to come (Monstrous Bloom hatches after 60 ticks), on a server that lags behind the client too. */
    private static final int RECAST_DELAY = 74;
    /** Let the last spells (the ultimates, about 8 s) finish before stopping. */
    private static final int FINAL_TICKS = 560;
    private static final long WATCHDOG_SECONDS = 2460;
    /** Spells (ids without the namespace, or prefixes ending in *) whose casts are photographed into the log. */
    private static final List<String> SHOTS = Arrays.stream(System.getProperty("arcanes.shots", "").split(","))
            .map(String::trim).filter(s -> !s.isEmpty()).toList();
    /** With {@code -Darcanes.only=true}: only the spells that are photographed are cast. */
    private static final boolean ONLY = Boolean.getBoolean("arcanes.only");
    /** Ticks after the cast each picture is taken. */
    private static final int[] SHOT_DELAYS = {10, 25, 45};
    /** The delays of the spell being photographed. */
    private static int[] shotDelays = SHOT_DELAYS;
    /**
     * With {@code world_tree_end} in {@code arcanes.shots}: after the last spell a World Tree that lives only a moment
     * is raised, and its end photographed this many ticks into it.
     */
    private static final int[] TREE_END_SHOTS = {6, 28, 50, 72};
    private static final int TREE_END_AFTER = 50;
    private static final int TREE_END_LIFE = 40;
    /** How long after the last spell what is no spell (books, holograms, the bracer) begins to be photographed. */
    private static final int THINGS_AFTER = 130;
    /** With {@code blade} in {@code arcanes.shots}: how long after the last spell the Abyssal Blade is taken in hand and photographed. */
    private static final int BLADE_AFTER = 190;
    /**
     * With {@code gestures} in {@code arcanes.shots}: after all that, these are cast as a player casts them (charged, then let go),
     * seen from before them; when the charge and the movement are photographed.
     */
    private static final int GESTURES_AFTER = 260, GESTURE_TICKS = 64;
    private record Shown(String spell, int charge, int release) {}
    private static final List<Shown> GESTURES = List.of(new Shown("air_slash", 17, 25), new Shown("bone_lance", 17, 24), new Shown("implosion", 17, 25), new Shown("severed_step", 17, 24),
            new Shown("bone_spikes", 17, 27), new Shown("brick_rain", 17, 27), new Shown("bone_ward", 17, 27), new Shown("ring_saw", 17, 25),
            // Iron's own, and one of the merged addon's: the same gestures
            new Shown("irons_spellbooks:fireball", 22, 48), new Shown("irons_spellbooks:magic_missile", 8, 16), new Shown("irons_spellbooks:heal", 8, 16),
            new Shown("irons_spellbooks:teleport", 8, 16), new Shown("eclipse_magies:gerbe", 10, 20));
    private static final int SHOT_WIDTH = 640;
    private static final int SHOT_CHUNK = 8000;

    private enum Stage { WAIT_TITLE, CREATING, SETTLING, CASTING, EPIC_FIGHT, DONE }

    /**
     * With {@code -Darcanes.epicfight=true} (the game run with Epic Fight and Custom NPCs): instead of the spells, what
     * the addon does with Epic Fight is shown and photographed: an NPC's skin layers, the Rings' rings on Epic Fight's
     * forearms while the player punches, a tall and a small player's Epic Fight body (compat/epicfight/EfShowcase).
     */
    private static final boolean EPIC_FIGHT = Boolean.getBoolean("arcanes.epicfight");
    /** Ticks to set the player on the photographs' floor, Epic Fight's mode on, before the first turn. */
    private static final int MOVE_WARMUP = 40;
    /** A punch's turn, and when it is photographed (ticks after it is asked for: the wind-up, the blow, after). */
    private static final int MOVE_TICKS = 36;
    private static final int[] MOVE_SHOTS = {4, 6, 8, 12};
    /** A turn standing still, photographed once Epic Fight has blended into it. */
    private static final int LIVING_TICKS = 44;
    private static final int[] LIVING_SHOTS = {24, 34};
    /** The turns with the player made {@link #SIZE_CM} cm tall, Epic Fight's body checked to grow with them. */
    private static final String SIZE_TURN = "size";
    /** The turns photographing the Rings' rings on the forearms, while Epic Fight's punch swings the arms out. */
    private static final String RINGS_TURN = "rings";
    /** The player casting one of Iron's spells in Epic Fight's mode: Epic Fight's arms must cast. */
    private static final String CAST_TURN = "cast";
    private static final int SIZE_CM = 360;
    /** The turn after them: the player made {@link #SMALL_CM} cm tall, seen in the first person (Epic Fight's body round the camera). */
    private static final String SMALL_TURN = "small";
    /**
     * With Custom NPCs: a turn with an NPC beside the player, drawn by Epic Fight in one of Minecraft's own skins that
     * has a second layer drawn on it (the first of {@link #LAYERED_SKINS}): the layers of its skin must show.
     */
    private static final String NPC_TURN = "npc";
    private static final String[] LAYERED_SKINS = {"kai", "zuri", "noor", "sunny", "makena", "efe", "ari", "steve", "alex"};
    private static volatile java.util.UUID npcId;
    private static final int SMALL_CM = 90;
    /** {name, "front" or "back"} for each turn. */
    private static List<String[]> movePlan;
    private static int moveIndex;
    private static int moveTick;
    private static int moveEnd;
    private static String[] moveTurn;

    private static volatile Stage stage = Stage.WAIT_TITLE;
    private static int ticks;
    private static int spellIndex;
    /** The summoning spell cast last: a while later it is cast again, which must send its summons away. */
    private static volatile AbstractSpell toRecast;
    /** The last target dummy, cleared before the next one so they do not pile up in front of the camera. */
    private static Husk lastDummy;
    private static final AtomicInteger failures = new AtomicInteger();
    /** A held (continuous) spell being photographed: it is held on until the last picture. */
    private static volatile AbstractSpell held;
    /** The spell being photographed and the tick it was cast. */
    private static String shotName;
    /** Where the photographed spells are cast, once it is built. */
    private static BlockPos photoFloor;
    private static int shotCastTick;
    private static AbstractSpell shotSpell;
    private static float shotYaw;
    /** Frames drawn so far. */
    private static int frames;
    /** The creative tab's next step, the tick and frame its last step was taken at, and the name of its next picture. */
    private static int creativeStep;
    private static int creativeTick;
    private static int creativeFrame;
    private static String creativeShot = "all";

    static {
        if (ENABLED) {
            Thread watchdog = new Thread(() -> {
                try {
                    Thread.sleep(WATCHDOG_SECONDS * 1000);
                } catch (InterruptedException e) {
                    return;
                }
                if (stage != Stage.DONE) {
                    ArcanesOublies.LOGGER.error("[SmokeTest] FAIL watchdog: stuck in stage {}", stage);
                    Runtime.getRuntime().halt(3);
                }
            }, "Arcanes smoke watchdog");
            watchdog.setDaemon(true);
            watchdog.start();
        }
    }

    private ClientSmokeTest() {}

    private static void log(String msg, Object... args) {
        ArcanesOublies.LOGGER.info("[SmokeTest] " + msg, args);
    }

    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (!ENABLED || stage != Stage.WAIT_TITLE || !(event.getNewScreen() instanceof TitleScreen)) {
            return;
        }
        stage = Stage.CREATING;
        log("title screen reached");
        Minecraft mc = Minecraft.getInstance();
        mc.tell(() -> {
            try {
                GameRules rules = new GameRules();
                rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
                rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
                LevelSettings settings = new LevelSettings("arcanes_smoketest", GameType.CREATIVE, false, Difficulty.NORMAL, true,
                        rules, WorldDataConfiguration.DEFAULT);
                WorldOptions options = new WorldOptions(20261018L, false, false);
                mc.createWorldOpenFlows().createFreshLevel("arcanes_smoketest_" + System.currentTimeMillis(), settings, options, WorldPresets::createNormalWorldDimensions, mc.screen);
            } catch (Throwable t) {
                ArcanesOublies.LOGGER.error("[SmokeTest] FAIL creating the world", t);
                finish(mc);
            }
        });
    }

    @SubscribeEvent
    public static void onFrame(RenderFrameEvent.Post event) {
        frames++;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!ENABLED) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (stage == Stage.CASTING && shotName != null && ticks % TICKS_PER_SPELL == 0 && ticks - shotCastTick < shotDelays[shotDelays.length - 1]) {
            // A long spell is waited for: the tour stands still, only its own time goes on
            shotCastTick--;
        } else {
            ticks++;
        }
        switch (stage) {
            case CREATING -> {
                if (mc.level != null && mc.player != null) {
                    log("joined the world");
                    checkScrolls(mc);
                    stage = Stage.SETTLING;
                    ticks = 0;
                }
            }
            case SETTLING -> {
                if (CreatureTour.wanted()) {
                    if (ticks >= SETTLE_TICKS && CreatureTour.tick(mc, why -> {
                        failures.incrementAndGet();
                        ArcanesOublies.LOGGER.error("[SmokeTest] FAIL {}", why);
                    })) {
                        finish(mc);
                    }
                } else if (EPIC_FIGHT && ticks >= SETTLE_TICKS) {
                    mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                    stage = Stage.EPIC_FIGHT;
                    ticks = 0;
                } else if (!EPIC_FIGHT && creativeTab(mc) && musicPlayer(mc) && spellEditor(mc) && creatureEditor(mc) && metiers(mc) && roleplay(mc)
                        && goblins(mc) && ticks >= SETTLE_TICKS) {
                    mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                    stage = Stage.CASTING;
                    ticks = 0;
                    spellIndex = 0;
                }
            }
            case CASTING -> cast(mc);
            case EPIC_FIGHT -> epicFight(mc);
            default -> {
            }
        }
    }

    /** The merged addon's spells are cast, and its pages gone through, instead of the mod's own. */
    private static final boolean MERGED = Boolean.getBoolean("arcanes.merged");

    /** Whether the casts of {@code spell} are photographed. */
    private static boolean pictured(AbstractSpell spell) {
        String name = spell.getSpellId().substring(spell.getSpellId().indexOf(':') + 1), school = "school:" + spell.getSchoolType().getId().getPath();
        return SHOTS.stream().anyMatch(s -> s.endsWith("*") ? name.startsWith(s.substring(0, s.length() - 1)) : s.equals(name) || s.equals(school));
    }

    private static void cast(Minecraft mc) {
        // Stellar Fire's spells come in seven colours sharing their code: its first (red) and its last (green) are cast
        List<AbstractSpell> spells = MERGED ? com.waylays.arcanes.merge.MergedAddon.spells() : ModSpells.SPELLS.getEntries().stream().<AbstractSpell>map(DeferredHolder::get)
                .filter(e -> !(e instanceof com.waylays.arcanes.spells.fire.StarfireSpell fire) || fire.tier() == 0
                        || fire.tier() == com.waylays.arcanes.spells.fire.HeatColors.TIERS - 1)
                .filter(e -> !ONLY || pictured(e))
                .toList();
        IntegratedServer server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) {
            failures.incrementAndGet();
            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL no integrated server or player");
            finish(mc);
            return;
        }
        if (spellIndex < spells.size() && ticks % TICKS_PER_SPELL == 1) {
            AbstractSpell spell = spells.get(spellIndex++);
            String name = spell.getSpellId().substring(spell.getSpellId().indexOf(':') + 1);
            JerkMeter.spell(name);
            shotName = pictured(spell) ? name : null;
            shotCastTick = ticks;
            shotDelays = switch (name) {
                // The sun half covered, the shadows standing up, then nothing but eyes
                case "total_eclipse" -> new int[]{34, 57, 77};
                // Struck, smashed flat, a shadow
                case "erasure" -> new int[]{7, 10, 30};
                // Behind them; before them, a foe by the throat; its fist closed. The way they went, and back; all of it striking
                case "the_other" -> new int[]{19, 40, 50};
                case "passing_shadow" -> new int[]{4, 13, 31};
                // Going down, running, up again; dragged, coming down, in the ground; with their eyes, from outside, come out
                case "shadow_pool" -> new int[]{5, 26, 41};
                case "harrow" -> new int[]{12, 46, 52};
                case "possession" -> new int[]{27, 36, 44};
                // Folding itself, standing beside them, ridden
                case "origami_dragon" -> new int[]{24, 52, 74};
                case "undying" -> new int[]{24, 40, 60};
                // Stepping out, round their foe, falling on them
                case "black_doppelganger" -> new int[]{8, 22, 48};
                // The void at its barest: see hollowAgain for what is cast again on the way
                case "black_halo" -> new int[]{22, 33, 56};
                case "severance" -> new int[]{4, 7, 29};
                case "monolith" -> new int[]{6, 24, 47};
                case "black_rain" -> new int[]{10, 26, 54};
                case "nowhere" -> new int[]{8, 24, 46};
                case "swallowed_light" -> new int[]{8, 24, 33};
                // The hand out of the ground, over its foe, fallen
                case "titan_judgment" -> new int[]{34, 54, 66};
                // The land itself (see landAgain): the mound, then out of it; held overhead, thrown, in pieces; sinking; stone; rolling; up
                case "burrow" -> new int[]{12, 22, 33};
                case "uproot" -> new int[]{7, 24, 36};
                case "quicksand" -> new int[]{16, 40, 58};
                case "petrify" -> new int[]{5, 16, 44};
                case "rockslide" -> new int[]{8, 16, 27};
                case "rising_pillar" -> new int[]{5, 9, 27};
                // Its panel open over the arm as its bearer sees it, its cannon being armed, then firing
                case "arcane_prosthesis" -> new int[]{25, 44, 59};
                // Standing on it, kicking as it turns over, stepping as lightning
                case "galvanic_leg" -> new int[]{24, 40, 58};
                // Carrying its bearer, pushing, its tome open before their eyes
                case "gearwrights_harness" -> new int[]{31, 37, 57};
                // Rising, then its rams at work
                case "great_machine" -> new int[]{18, 40, 56};
                // Magnetomancy: at work, then cast again (see magnetAgain)
                case "magnetic_pull", "repulsion" -> new int[]{5, 11, 20};
                case "shrapnel" -> new int[]{5, 24, 56};
                case "iron_orbit" -> new int[]{16, 40, 59};
                case "iron_assembly" -> new int[]{14, 38, 55};
                case "magnetic_chains" -> new int[]{5, 24, 56};
                case "iron_wall" -> new int[]{9, 32, 55};
                case "magnetic_flight" -> new int[]{14, 40, 54};
                // Nightmare: see nightmareAgain for what is added on the way
                case "crimson_fang_dance" -> new int[]{9, 44, 58};
                case "devouring_nothingness" -> new int[]{14, 36, 58};
                case "abyss_of_a_thousand_shadows" -> new int[]{13, 18, 53};
                case "requiem_of_the_departed" -> new int[]{26, 44, 58};
                // In two halves; the gate open; foes thrown out; the arm out, then its catch; falling
                case "severed_step", "exchange" -> new int[]{2, 5, 9};
                case "twin_rifts", "point_of_return" -> new int[]{16, 30, 50};
                case "cast_out" -> new int[]{9, 18, 34};
                case "reaching_hand" -> new int[]{8, 13, 18};
                case "endless_drop" -> new int[]{32, 42, 56};
                case "heat_debt", "intimate_rime" -> new int[]{10, 30, 60};
                case "blue_vault", "whiteout", "supercooling" -> new int[]{12, 40, 70};
                case "hexagonal_seed" -> new int[]{40, 66, 77};
                case "arrested_tide", "silver_wake" -> new int[]{12, 26, 50};
                case "great_silence" -> new int[]{40, 120, 200, 212};
                // The film: one picture for each of its takes
                case "nexus_appropriation" -> new int[]{40, 208, 390, 476, 592, 682, 759, 936, 1010, 1148, 1244, 1280, 1368, 1452, 1508, 1572, 1590, 1626, 1644, 1716, 1748, 1844, 1880, 1920, 1934, 1948, 1962, 1975, 1987, 2002, 2014, 2028, 2048, 2110, 2180, 2268, 2306, 2372, 2386, 2395};
                case "embrace_of_despair" -> new int[]{13, 26, 50};
                case "sketch_of_the_impossible" -> new int[]{12, 23, 56};
                case "oneiric_world" -> new int[]{20, 42, 60};
                case "all_seeing_gaze", "thousand_gazes" -> new int[]{16, 34, 56};
                default -> SHOT_DELAYS;
            };
            shotSpell = spell;
            java.util.UUID id = mc.player.getUUID();
            // The piranha needs its pool dug in solid ground: it is always cast on the photo floor
            boolean alone = shotName != null || spell == ModSpells.MANA_PIRANHA.get();
            server.execute(() -> castOnServer(server, id, spell, alone));
            // A held spell photographed is held on until the last picture, as a player would
            held = alone && spell.getCastType() == CastType.CONTINUOUS ? spell : null;
            if (spell instanceof PhysicalSkill) {
                // Play the move's body animation on the real player, as Iron's does when it starts a cast
                try {
                    ClientSpellCastHelper.handleClientBoundOnCastStarted(id, spell.getSpellId(), SPELL_LEVEL);
                } catch (Throwable t) {
                    failures.incrementAndGet();
                    ArcanesOublies.LOGGER.error("[SmokeTest] FAIL animating {}", spell.getSpellId(), t);
                }
            }
        }
        AbstractSpell holding = held;
        if (holding != null && ticks - shotCastTick <= shotDelays[shotDelays.length - 1]) {
            java.util.UUID id = mc.player.getUUID();
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                if (player != null) {
                    holding.onServerCastTick(player.serverLevel(), SPELL_LEVEL, player, MagicData.getPlayerMagicData(player));
                }
            });
        }
        if (shotName != null && shotSpell instanceof com.waylays.arcanes.spells.magnet.MagnetSpell && mc.player != null) {
            magnetAgain(mc, server, ticks - shotCastTick);
        }
        if (shotName != null && shotSpell instanceof com.waylays.arcanes.spells.nightmare.NightmareSpell && mc.player != null) {
            nightmareAgain(mc, server, ticks - shotCastTick);
        }
        if (shotName != null && mc.player != null) {
            blowsAgain(mc, server, ticks - shotCastTick);
        }
        if (shotName != null && shotSpell instanceof com.waylays.arcanes.spells.umbra.UmbraSpell && mc.player != null) {
            hollowAgain(mc, server, ticks - shotCastTick);
        }
        if (shotName != null && shotSpell instanceof com.waylays.arcanes.spells.terra.TerraSpell && mc.player != null) {
            landAgain(mc, server, ticks - shotCastTick);
        }
        if ("arcane_prosthesis".equals(shotName) && mc.player != null) {
            prosthesis(mc, server, ticks - shotCastTick);
        }
        if ("galvanic_leg".equals(shotName) && mc.player != null && (ticks - shotCastTick == 34 || ticks - shotCastTick == 55)) {
            boolean kick = ticks - shotCastTick == 34;
            java.util.UUID id = mc.player.getUUID();
            float yaw = shotYaw;
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                var leg = player == null ? null : com.waylays.arcanes.entity.steam.LegScene.worn(player);
                if (leg != null) {
                    log("galvanic leg: {} {}", kick ? "kick" : "step", kick ? leg.kick() : leg.dash(Vec3.directionFromRotation(0, yaw - 70)));
                }
            });
        }
        if ("origami_dragon".equals(shotName) && mc.player != null && ticks - shotCastTick == 56) {
            java.util.UUID id = mc.player.getUUID();
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                if (player != null) {
                    player.serverLevel().getEntitiesOfClass(com.waylays.arcanes.entity.book.OrigamiDragon.class, player.getBoundingBox().inflate(12)).forEach(player::startRiding);
                }
            });
        }
        if ("gearwrights_harness".equals(shotName) && mc.player != null) {
            harness(mc, server, ticks - shotCastTick);
        }
        if (shotName != null && mc.player != null) {
            // Seen from a little to the right and looking down, then from the left, then looking up over the caster
            int since = ticks - shotCastTick;
            // What is seen through one's own eyes is seen where one looks
            boolean still = List.of("severance", "nowhere", "passing_shadow", "total_eclipse").contains(shotName);
            if (still) {
                shotYaw = since == 1 ? mc.player.getYRot() : shotYaw;
            } else if (since == shotDelays[0] - 2) {
                shotYaw = mc.player.getYRot();
                aim(mc, shotYaw + 32, 24);
            } else if (since == shotDelays[1] - 2) {
                aim(mc, shotYaw - 32, 12);
            } else if (shotDelays.length > 2 && since == shotDelays[2] - 2) {
                // Look a little higher for the last picture (Magnetomancy's second casts go along the ground)
                boolean low = shotSpell instanceof com.waylays.arcanes.spells.magnet.MagnetSpell || "arcane_prosthesis".equals(shotName);
                aim(mc, shotYaw + (low ? 28 : 0), low ? 14 : -25);
            }
            for (int k = 0; k < shotDelays.length; k++) {
                if (ticks - shotCastTick == shotDelays[k]) {
                    screenshot(mc, shotName + "_" + (k + 1));
                }
            }
        }
        if (ticks % TICKS_PER_SPELL == RECAST_DELAY + 1) {
            java.util.UUID id = mc.player.getUUID();
            server.execute(() -> recastOnServer(server, id));
        }
        if (SHOTS.contains("world_tree_end") && spellIndex >= spells.size()) {
            int since = ticks - ((spells.size() - 1) * TICKS_PER_SPELL + 1 + TREE_END_AFTER);
            if (since == 0) {
                java.util.UUID id = mc.player.getUUID();
                server.execute(() -> raiseEndingTree(server, id));
            }
            for (int k = 0; k < TREE_END_SHOTS.length; k++) {
                if (since == TREE_END_LIFE + TREE_END_SHOTS[k] - 2) {
                    aim(mc, k % 2 == 0 ? 16 : -16, -22);
                } else if (since == TREE_END_LIFE + TREE_END_SHOTS[k]) {
                    screenshot(mc, "world_tree_end_" + (k + 1));
                }
            }
        }
        if (SHOTS.contains("holo") && spellIndex >= spells.size()) {
            int since = ticks - ((spells.size() - 1) * TICKS_PER_SPELL + 1 + THINGS_AFTER) - 90;
            if (since == 0) {
                java.util.UUID id = mc.player.getUUID();
                server.execute(() -> setHolosUp(server, id));
            } else if (since > 0 && since <= 76) {
                mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                mc.options.hideGui = since <= 60;
                aim(mc, 0, 2);
                if (since == 62) {
                    mc.player.connection.sendCommand("arcanes hologramme modifier photo_texte");
                }
                if (since == 58 || since == 75) {
                    screenshot(mc, "holo_" + (since == 58 ? 1 : 2));
                }
            } else if (since == 78) {
                mc.setScreen(null);
                mc.options.hideGui = false;
            }
        }
        if (SHOTS.contains("bracer") && spellIndex >= spells.size()) {
            // The staff's bracer: open before its bearer's own eyes, then as others see it; each step once the client knows of it
            // (the server may lag behind)
            int since = ticks - ((spells.size() - 1) * TICKS_PER_SPELL + 1 + THINGS_AFTER) - 180;
            java.util.UUID id = mc.player.getUUID();
            if (since == 0) {
                mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                bracerTick = bracerStep = 0;
                server.execute(() -> {
                    ServerPlayer p = server.getPlayerList().getPlayer(id);
                    if (p != null) {
                        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                        top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(p).ifPresent(h -> h.setEquippedCurio("bracelet", 0, new ItemStack(ModItems.OVERSEER_BRACER.get())));
                        log("bracer open: {}", com.waylays.arcanes.rp.bracer.Bracer.open(p, true));
                    }
                });
            } else if (since > 0) {
                ItemStack worn = com.waylays.arcanes.rp.bracer.Bracer.worn(mc.player);
                boolean open = com.waylays.arcanes.rp.bracer.Bracer.since(worn) >= 0;
                bracerTick++;
                if (bracerStep == 0 && !worn.isEmpty()) {
                    aim(mc, 0, 10);
                    com.waylays.arcanes.rp.holo.client.BracerClient.opened();
                    bracerNext(1);
                } else if (bracerStep == 1 && bracerTick == 24) {
                    screenshot(mc, "bracer_1");
                    mc.setScreen(null);
                    bracerNext(2);
                } else if (bracerStep == 2 && bracerTick == 8) {
                    // As others see it: open for all, though this eye does not read it
                    server.execute(() -> {
                        ServerPlayer p = server.getPlayerList().getPlayer(id);
                        if (p != null) {
                            com.waylays.arcanes.rp.bracer.Bracer.open(p, true);
                        }
                    });
                    mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
                    bracerNext(3);
                } else if (bracerStep == 3 && open && bracerTick >= 18) {
                    screenshot(mc, "bracer_2");
                    mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
                    bracerNext(4);
                }
            }
        }
        if (SHOTS.contains("stations") && spellIndex >= spells.size()) {
            // The alembic and the medical table, on two stones before the player's eyes; then what the healers hold
            int since = ticks - ((spells.size() - 1) * TICKS_PER_SPELL + 1 + THINGS_AFTER) - 330;
            if (since == 0) {
                java.util.UUID id = mc.player.getUUID();
                server.execute(() -> setStationsUp(server, id));
            } else if (since > 0 && since <= 60) {
                mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                mc.options.hideGui = since <= 40;
                aim(mc, since <= 40 ? 0 : 180, since <= 40 ? 14 : 0);
                if (since == 38 || since == 58) {
                    screenshot(mc, since == 38 ? "stations_1" : "stations_2");
                }
            } else if (since == 61) {
                mc.options.hideGui = false;
                mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
            }
        }
        if (SHOTS.contains("tomes") && spellIndex >= spells.size()) {
            // Every spellbook side by side, then one of them in the hand, seen from both views
            int since = ticks - ((spells.size() - 1) * TICKS_PER_SPELL + 1 + THINGS_AFTER);
            if (since == 0) {
                java.util.UUID id = mc.player.getUUID();
                server.execute(() -> setTomesUp(server, id));
            } else if (since > 0 && since <= 74) {
                boolean held = since > 50;
                mc.options.setCameraType(since > 62 ? net.minecraft.client.CameraType.THIRD_PERSON_BACK : net.minecraft.client.CameraType.FIRST_PERSON);
                mc.options.hideGui = !held;
                aim(mc, since < 28 ? -21 : since <= 50 ? 21 : 150, held ? 6 : -4);
                if (since == 26 || since == 48 || since == 60 || since == 72) {
                    screenshot(mc, "tomes_" + (since == 26 ? 1 : since == 48 ? 2 : since == 60 ? 3 : 4));
                }
            } else if (since == 75) {
                mc.options.hideGui = false;
                mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
            }
        }
        if (SHOTS.contains("blade") && spellIndex >= spells.size()) {
            blade(mc, server, ticks - ((spells.size() - 1) * TICKS_PER_SPELL + 1 + BLADE_AFTER));
        }
        boolean gestures = SHOTS.contains("gestures");
        if (gestures && spellIndex >= spells.size()) {
            gestures(mc, server, ticks - ((spells.size() - 1) * TICKS_PER_SPELL + 1 + GESTURES_AFTER));
        }
        if (spellIndex >= spells.size() && ticks > (spells.size() - 1) * TICKS_PER_SPELL + Math.max(FINAL_TICKS, gestures ? GESTURES_AFTER + GESTURES.size() * GESTURE_TICKS + 10 : 0)) {
            finish(mc);
        }
    }

    /** Magnetomancy photographed: once it is at work, it is cast again (a player's own second cast), looking at the dummy. */
    private static void magnetAgain(Minecraft mc, IntegratedServer server, int since) {
        if (since == shotDelays[1] + 1) {
            aim(mc, shotYaw, 4);
        } else if (since == 50) {
            AbstractSpell spell = shotSpell;
            java.util.UUID id = mc.player.getUUID();
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                if (player != null && MagicData.getPlayerMagicData(player).getPlayerRecasts().hasRecastForSpell(spell.getSpellId())) {
                    spell.castSpell(player.serverLevel(), SPELL_LEVEL, player, CastSource.COMMAND, true);
                }
            });
        }
    }

    /**
     * Nightmare photographed: the pit gathered under the dummy; a wall and a shield drawn after the swords; and the player themselves made to dream (by the
     * dummy), as only dreamers see what is dreamt.
     */
    /** The Void's barest spells: cast again when there is most to see, and seen from where it shows. */
    private static void hollowAgain(Minecraft mc, IntegratedServer server, int since) {
        String name = shotName;
        if (name.equals("passing_shadow") && (since == 2 || since == 6 || since == 11)) {
            // Seen aside of the way they went; back along it; aside again
            aim(mc, shotYaw + (since == 2 ? 48 : since == 6 ? 180 : 228), since == 6 ? 0 : 8);
        } else if (name.equals("total_eclipse") && since == 2) {
            // Where the sun is
            boolean west = Mth.wrapDegrees(mc.level.getTimeOfDay(1) * 360) >= 0;
            aim(mc, west ? 90 : -90, -36);
        } else if (name.equals("total_eclipse") && since == 36) {
            aim(mc, shotYaw + 24, 12);
        }
        if (name.equals("shadow_pool")) {
            mc.options.keyUp.setDown(since > 5 && since < 34);
        } else if (name.equals("possession") && since == 29) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else if (name.equals("undying") && since == 23) {
            // Over them, down on their shadow, that lies east of them first
            aim(mc, -80, 48);
        } else if (name.equals("undying") && since == 52) {
            java.util.UUID id = mc.player.getUUID();
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                var pool = player == null ? null : com.waylays.arcanes.entity.umbra.ShadeScene.of(player, com.waylays.arcanes.entity.umbra.ShadeScene.Kind.POOL);
                if (pool != null) {
                    pool.rise(player);
                }
            });
        } else if (name.equals("undying") && since == 30) {
            // One who creates worlds cannot be killed: as if they had been
            java.util.UUID id = mc.player.getUUID();
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                var watch = player == null ? null : com.waylays.arcanes.entity.umbra.ShadeScene.of(player, com.waylays.arcanes.entity.umbra.ShadeScene.Kind.WAKE);
                if (watch != null) {
                    watch.refuse(player);
                }
            });
        }
        boolean own = name.equals("total_eclipse") && since < 36 || name.equals("nowhere") && since < 40 || name.equals("severance") && since < 16;
        boolean front = name.equals("black_halo") && since > 44 || name.equals("the_other") && since < 21 || name.equals("passing_shadow");
        if (List.of("nowhere", "severance", "black_halo", "the_other", "passing_shadow", "total_eclipse").contains(name)) {
            boolean over = since >= shotDelays[2] + 2;
            mc.options.setCameraType(own && !over ? CameraType.FIRST_PERSON : front && !over ? CameraType.THIRD_PERSON_FRONT : CameraType.THIRD_PERSON_BACK);
        }
        int again = switch (name) {
            case "black_halo" -> 26;
            case "the_other" -> since > 30 ? 44 : 23;
            case "passing_shadow" -> 9;
            case "shadow_pool" -> 37;
            case "harrow" -> 26;
            case "possession" -> 41;
            case "total_eclipse" -> 60;
            case "severance" -> 22;
            case "monolith" -> 35;
            case "nowhere" -> 42;
            case "swallowed_light" -> 30;
            default -> -1;
        };
        if (since == again) {
            castAgain(mc, server);
        }
    }

    private static void castAgain(Minecraft mc, IntegratedServer server) {
        AbstractSpell spell = shotSpell;
        java.util.UUID id = mc.player.getUUID();
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player != null) {
                spell.onCast(player.serverLevel(), SPELL_LEVEL, player, CastSource.COMMAND, MagicData.getPlayerMagicData(player));
            }
        });
    }

    /** The land's own spells cast again: the mound runs, then bursts; the piece held is thrown. */
    private static void landAgain(Minecraft mc, IntegratedServer server, int since) {
        if ("burrow".equals(shotName)) {
            mc.options.keyUp.setDown(since > 3 && since < 26);
        }
        if ("burrow".equals(shotName) && since == 45 && mc.player.getForcedPose() != null) {
            failures.incrementAndGet();
            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL still lying down after Burrow: {}", mc.player.getForcedPose());
        }
        if ("burrow".equals(shotName) && since == 29 || "uproot".equals(shotName) && since == 28) {
            castAgain(mc, server);
        }
    }

    /** Ice magic answers to blows: the dummy strikes the player, or is struck, on the way; an ember is given. */
    private static void blowsAgain(Minecraft mc, IntegratedServer server, int since) {
        String name = shotName;
        boolean struck = switch (name) {
            case "hexagonal_seed" -> since >= 14 && since <= 54 && since % 10 == 4;
            case "blue_vault" -> since >= 16 && since <= 66 && since % 6 == 4;
            default -> false;
        };
        boolean strikes = name.equals("supercooling") && since == 34, gives = name.equals("heat_debt") && since == 57 || name.equals("hexagonal_seed") && since == 72;
        if (!struck && !strikes && !gives) {
            return;
        }
        java.util.UUID id = mc.player.getUUID();
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null || lastDummy == null) {
                return;
            }
            if (gives) {
                var ember = com.waylays.arcanes.entity.frost.FrostScene.of(player, com.waylays.arcanes.entity.frost.FrostScene.Kind.EMBER);
                if (ember != null) {
                    ember.give(player);
                }
                var seed = com.waylays.arcanes.entity.frost.FrostScene.of(player, com.waylays.arcanes.entity.frost.FrostScene.Kind.SEED);
                if (seed != null) {
                    seed.burst();
                }
                return;
            }
            var hit = strikes ? lastDummy : player;
            var by = strikes ? player : lastDummy;
            hit.invulnerableTime = 0;
            // (a creative player shrugs blows off before anything can come of them)
            boolean was = player.getAbilities().invulnerable;
            player.getAbilities().invulnerable = false;
            // (and it is not driven off the picture)
            var stands = hit.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
            double stood = stands == null ? 0 : stands.getBaseValue();
            if (stands != null) {
                stands.setBaseValue(1);
            }
            hit.hurt(player.serverLevel().damageSources().mobAttack(by), 1);
            if (stands != null) {
                stands.setBaseValue(stood);
            }
            player.getAbilities().invulnerable = was;
        });
    }

    private static void nightmareAgain(Minecraft mc, IntegratedServer server, int since) {
        String name = shotName;
        AbstractSpell spell = shotSpell;
        java.util.UUID id = mc.player.getUUID();
        boolean pit = name.equals("abyss_of_a_thousand_shadows") && since == 44, draw = name.equals("sketch_of_the_impossible") && since == 28,
                dream = name.equals("oneiric_world") && (since == 22 || since == 43), wake = name.equals("oneiric_world") && since == 64;
        if (!pit && !draw && !dream && !wake) {
            return;
        }
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null) {
                return;
            }
            ServerLevel level = player.serverLevel();
            var at = com.waylays.arcanes.entity.nightmare.NightmareScene.of(player, com.waylays.arcanes.entity.nightmare.NightmareScene.Kind.ABYSS);
            if (pit && at != null) {
                at.narrow(player);
            }
            if (draw) {
                com.waylays.arcanes.entity.nightmare.NightmareScene.sketch(level, player, spell, SPELL_LEVEL, 10, com.waylays.arcanes.entity.nightmare.SketchForm.WALL);
                com.waylays.arcanes.entity.nightmare.NightmareScene.sketch(level, player, spell, SPELL_LEVEL, 10, com.waylays.arcanes.entity.nightmare.SketchForm.SHIELD);
            }
            if (dream || wake) {
                level.getEntitiesOfClass(com.waylays.arcanes.entity.nightmare.NightmareScene.class, player.getBoundingBox().inflate(48)).forEach(net.minecraft.world.entity.Entity::discard);
            }
            if (dream && lastDummy != null) {
                lastDummy.setYRot(player.getYRot());
                com.waylays.arcanes.entity.nightmare.NightmareScene.dream(level, lastDummy, spell, SPELL_LEVEL, 5, since < 30 ? com.waylays.arcanes.entity.nightmare.Dreamt.PASSAGE
                        : com.waylays.arcanes.entity.nightmare.Dreamt.MAZE).setPos(player.position());
            }
        });
    }

    /** The arcane prosthesis photographed: the hand emptied, its panel opened, turned into a cannon and armed as a player would; it fires by itself. */
    private static void prosthesis(Minecraft mc, IntegratedServer server, int since) {
        switch (since) {
            case 4 -> emptyHand(mc, server);
            case 17 -> net.neoforged.neoforge.network.PacketDistributor.sendToServer(
                    new com.waylays.arcanes.network.ArmPackets.Choose(com.waylays.arcanes.entity.steam.ArmForm.CANNON.ordinal()));
            case 18 -> {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.setScreen(new com.waylays.arcanes.client.render.steam.ArmScreen(com.waylays.arcanes.entity.steam.ArmForm.CANNON));
            }
            case 26 -> {
                mc.setScreen(null);
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            case 27 -> net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.waylays.arcanes.network.ArmPackets.Act());
            default -> {
            }
        }
    }

    /** Gearwright's Harness photographed: it lifts its bearer, pushes, then opens its tome before their eyes (cast again, as a player would). */
    private static void harness(Minecraft mc, IntegratedServer server, int since) {
        switch (since) {
            case 4 -> emptyHand(mc, server);
            case 18 -> net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.waylays.arcanes.network.ArmPackets.Command(com.waylays.arcanes.network.ArmPackets.Command.LIFT));
            case 34 -> net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.waylays.arcanes.network.ArmPackets.Command(com.waylays.arcanes.network.ArmPackets.Command.PUSH));
            case 39 -> {
                AbstractSpell spell = shotSpell;
                java.util.UUID id = mc.player.getUUID();
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(id);
                    if (player != null) {
                        spell.castSpell(player.serverLevel(), SPELL_LEVEL, player, CastSource.COMMAND, true);
                    }
                });
            }
            case 48 -> mc.options.setCameraType(CameraType.FIRST_PERSON);
            case 59 -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            default -> {
            }
        }
    }

    private static void emptyHand(Minecraft mc, IntegratedServer server) {
        java.util.UUID id = mc.player.getUUID();
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player != null) {
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            }
        });
    }

    /** Casts charged and let go as a player's are, for what their body does. */
    private static void gestures(Minecraft mc, IntegratedServer server, int since) {
        if (since < 0 || since >= GESTURES.size() * GESTURE_TICKS) {
            return;
        }
        Shown shown = GESTURES.get(since / GESTURE_TICKS);
        int t = since % GESTURE_TICKS;
        if (t == 0) {
            java.util.UUID id = mc.player.getUUID();
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                if (player != null) {
                    player.stopRiding();
                    toPhotoFloor(player.serverLevel(), player);
                    player.removeAllEffects();
                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    MagicData.getPlayerMagicData(player).setMana(1000);
                }
            });
        } else if (t == 6) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            aim(mc, 38, 6);
            mc.player.connection.sendCommand("cast @s " + (shown.spell.indexOf(':') < 0 ? "arcanes_oublies:" : "") + shown.spell + " 1");
        } else if (t == 6 + shown.charge) {
            screenshot(mc, "gesture_" + shown.spell.replace(':', '_') + "_1");
        } else if (t == 6 + shown.release) {
            screenshot(mc, "gesture_" + shown.spell.replace(':', '_') + "_2");
        }
    }

    /** The Abyssal Blade in hand: as its bearer sees it, from the front, from behind, and in a slot of the inventory. */
    private static void blade(Minecraft mc, IntegratedServer server, int since) {
        switch (since) {
            case 0 -> {
                java.util.UUID id = mc.player.getUUID();
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(id);
                    if (player != null) {
                        player.stopRiding();
                        toPhotoFloor(player.serverLevel(), player);
                        player.removeAllEffects();
                        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.ABYSSAL_BLADE.get()));
                        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                    }
                });
            }
            case 12 -> {
                // The last cast's gesture would hold it up before the eyes
                com.waylays.arcanes.client.ClientAnimations.stop(mc.player);
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                aim(mc, 0, 4);
            }
            case 24 -> screenshot(mc, "blade_1");
            case 25 -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                aim(mc, 30, 8);
            }
            case 34 -> screenshot(mc, "blade_2");
            case 35 -> {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                aim(mc, -40, 10);
            }
            case 44 -> screenshot(mc, "blade_3");
            case 45 -> mc.setScreen(new InventoryScreen(mc.player));
            case 54 -> screenshot(mc, "blade_4");
            case 55 -> {
                mc.setScreen(null);
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                aim(mc, 0, 0);
            }
            // Someone afraid, and what goes by at the edge of their sight
            case 56, 57, 58, 59, 60 -> com.waylays.arcanes.client.render.umbra.UmbraClient.scare();
            case 61 -> screenshot(mc, "dread_1");
            default -> {
            }
        }
    }

    /** Every spellbook of the mod in the air before the player, in three rows, turned a little aside, its front cover to them. */
    private static void setStationsUp(IntegratedServer server, java.util.UUID id) {
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        toPhotoFloor(level, player);
        for (Entity e : level.getEntities((Entity) null, player.getBoundingBox().inflate(64), x -> !(x instanceof Player))) {
            e.discard();
        }
        lastDummy = null;
        player.removeAllEffects();
        BlockPos at = player.blockPosition();
        net.minecraft.world.level.block.Block[] stations = {com.waylays.arcanes.registry.ModBlocks.MEDICAL_TABLE.get(), com.waylays.arcanes.registry.ModBlocks.ALEMBIC.get()};
        for (int i = 0; i < 2; i++) {
            BlockPos foot = at.offset(i == 0 ? 1 : -1, 0, 2);
            level.setBlock(foot, net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState(), 3);
            level.setBlock(foot.above(), stations[i].defaultBlockState(), 3);
        }
        net.minecraft.world.item.Item[] things = {ModItems.NEEDLE.get(), ModItems.BANDAGE.get(), ModItems.SCALPEL.get(), ModItems.SYRINGE.get(), ModItems.CRUTCH.get()};
        for (int i = 0; i < things.length; i++) {
            player.getInventory().setItem(i, new ItemStack(things[i]));
        }
        player.getInventory().selected = 0;
    }

    private static int bracerStep, bracerTick;

    private static void bracerNext(int step) {
        bracerStep = step;
        bracerTick = 0;
    }

    private static void setTomesUp(IntegratedServer server, java.util.UUID id) {
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player == null) {
            return;
        }
        try {
            ServerLevel level = player.serverLevel();
            player.stopRiding();
            toPhotoFloor(level, player);
            for (Entity e : level.getEntities((Entity) null, player.getBoundingBox().inflate(64), x -> !(x instanceof Player))) {
                e.discard();
            }
            lastDummy = null;
            player.removeAllEffects();
            List<net.minecraft.world.item.Item> books = new ArrayList<>();
            for (var entry : ModItems.ITEMS.getEntries()) {
                if (entry.get() instanceof io.redspace.ironsspellbooks.item.SpellBook) {
                    books.add(entry.get());
                }
            }
            int wide = (books.size() + 2) / 3;
            for (int i = 0; i < books.size(); i++) {
                // Round the player, so that all are as near
                double a = ((i % wide) - (wide - 1) / 2.0) * .185, far = 4.6;
                Vec3 out = new Vec3(Math.sin(a), 0, Math.cos(a)), at = player.position().add(out.scale(far)).add(0, .75 + 1.25 * (2 - i / wide), 0);
                // Its front (-X) to the player, its top (+Z) up, then turned aside; the game turns what it displays half round first
                org.joml.Vector3f f = out.toVector3f(), up = new org.joml.Vector3f(0, 1, 0), left = new org.joml.Vector3f(up).cross(f);
                org.joml.Quaternionf turn = new org.joml.Quaternionf().rotationY(.42f).mul(new org.joml.Quaternionf().setFromNormalized(new org.joml.Matrix3f(f, left, up))).rotateY((float) Math.PI);
                net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag(), shape = new net.minecraft.nbt.CompoundTag();
                tag.put("item", new ItemStack(books.get(i)).save(level.registryAccess()));
                tag.putString("item_display", "fixed");
                shape.put("translation", floats(0, 0, 0));
                shape.put("left_rotation", floats(turn.x, turn.y, turn.z, turn.w));
                shape.put("scale", floats(1.5f, 1.5f, 1.5f));
                shape.put("right_rotation", floats(0, 0, 0, 1));
                tag.put("transformation", shape);
                net.minecraft.world.entity.Display.ItemDisplay shown = EntityType.ITEM_DISPLAY.create(level);
                if (shown != null) {
                    shown.load(tag);
                    shown.moveTo(at.x, at.y, at.z, 0, 0);
                    level.addFreshEntity(shown);
                }
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.NIGHTMARE_CODEX.get()));
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            log("set {} spellbooks up", books.size());
        } catch (Throwable t) {
            failures.incrementAndGet();
            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL setting the spellbooks up", t);
        }
    }

    /** Four holograms before the player: words, a thing, a creature and a player, thrown by their beams. */
    private static void setHolosUp(IntegratedServer server, java.util.UUID id) {
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player == null) {
            return;
        }
        try {
            ServerLevel level = player.serverLevel();
            toPhotoFloor(level, player);
            for (Entity e : level.getEntities((Entity) null, player.getBoundingBox().inflate(64), x -> !(x instanceof Player))) {
                e.discard();
            }
            lastDummy = null;
            var d = com.waylays.arcanes.rp.holo.Holograms.get(server);
            String[] names = {"photo_texte", "photo_objet", "photo_creature", "photo_joueur"}, what = {"", "minecraft:netherite_sword", "minecraft:iron_golem", player.getGameProfile().getName()};
            int[] colors = {0xFFFFFF, 0xFFB03C, 0x62E6FF, 0xB26BFF};
            for (int i = 0; i < 4; i++) {
                var h = new com.waylays.arcanes.rp.holo.Holo();
                h.name = names[i];
                h.dim = level.dimension().location().toString();
                h.kind = com.waylays.arcanes.rp.holo.Holo.Kind.values()[i];
                h.what = what[i];
                h.color = colors[i];
                h.projection = i > 0;
                h.beam = true;
                h.x = player.getX() + new double[]{0, 3.2, -3.4, 1.7}[i];
                h.y = player.getY() + new double[]{2.6, 1.4, .3, .4}[i];
                h.z = player.getZ() + new double[]{5, 5.5, 6, 6.5}[i];
                h.yaw = 180;
                h.turn = i == 0 ? 0 : 1;
                h.lines = List.of("&d&lÉclipse", "&fBienvenue, &e{joueur}", "&7Il est &b{heure}&7, {joueurs} en ligne");
                d.put(server, h.name, h);
            }
        } catch (Throwable t) {
            failures.incrementAndGet();
            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL setting the holograms up", t);
        }
    }

    private static net.minecraft.nbt.ListTag floats(float... all) {
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        for (float v : all) {
            list.add(net.minecraft.nbt.FloatTag.valueOf(v));
        }
        return list;
    }

    /** A World Tree that lives only a moment, raised in front of the player on the photo floor, to photograph its end. */
    private static void raiseEndingTree(IntegratedServer server, java.util.UUID id) {
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player == null) {
            return;
        }
        try {
            ServerLevel level = player.serverLevel();
            player.stopRiding();
            toPhotoFloor(level, player);
            for (Entity e : level.getEntities((Entity) null, player.getBoundingBox().inflate(64), x -> !(x instanceof Player))) {
                e.discard();
            }
            lastDummy = null;
            player.connection.teleport(player.getX(), player.getY(), player.getZ(), 0, -22);
            Vec3 spot = new Vec3(player.getX(), player.getY(), player.getZ() + 12);
            com.waylays.arcanes.entity.wood.WorldTree.raise(level, player, ModSpells.WORLD_TREE.get(), spot, TREE_END_LIFE, 0, 0, 0);
            log("raised a World Tree to photograph its end");
        } catch (Throwable t) {
            failures.incrementAndGet();
            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL raising the World Tree to photograph its end", t);
        }
    }

    /** The Epic Fight turns, photographed (see {@link #EPIC_FIGHT}). */
    private static void epicFight(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) {
            failures.incrementAndGet();
            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL no integrated server or player");
            finish(mc);
            return;
        }
        if (!com.waylays.arcanes.compat.epicfight.EfCompat.active()) {
            failures.incrementAndGet();
            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the Epic Fight run needs Epic Fight");
            finish(mc);
            return;
        }
        String stand = com.waylays.arcanes.compat.epicfight.EfShowcase.STAND;
        if (movePlan == null) {
            movePlan = new ArrayList<>();
            // A Custom NPCs NPC drawn by Epic Fight beside the player, in a skin with a second layer: its layers must show
            if (com.waylays.arcanes.compat.epicnpc.EpicNpc.active()) {
                movePlan.add(new String[] {NPC_TURN, "front"});
            }
            // The Rings' rings worn while the arms strike: on Epic Fight's forearms, they must go with them
            movePlan.add(new String[] {RINGS_TURN, "front"});
            movePlan.add(new String[] {RINGS_TURN, "back"});
            // One of Iron's spells charged: the arms Epic Fight draws must hold the caster's pose
            movePlan.add(new String[] {CAST_TURN, "front"});
            movePlan.add(new String[] {CAST_TURN, "back"});
            movePlan.add(new String[] {CAST_TURN, "first"});
            // The prosthesis and the mechanical leg in the place of their own, still, striking, in armour
            movePlan.add(new String[] {com.waylays.arcanes.compat.epicfight.EfShowcase.LIMBS, "front"});
            movePlan.add(new String[] {com.waylays.arcanes.compat.epicfight.EfShowcase.LIMBS_PUNCH, "front"});
            movePlan.add(new String[] {com.waylays.arcanes.compat.epicfight.EfShowcase.LIMBS, "back"});
            movePlan.add(new String[] {com.waylays.arcanes.compat.epicfight.EfShowcase.LIMBS_IRON, "front"});
            // Last, the player made twice as tall (/taille 360): Epic Fight's body must grow with them
            movePlan.add(new String[] {SIZE_TURN, "front"});
            movePlan.add(new String[] {SIZE_TURN, "back"});
            // Then made small (/taille 90), seen from their own eyes looking down: Epic Fight's body shrinks with them
            movePlan.add(new String[] {SMALL_TURN, "first"});
            // First on the floor, hands empty and Epic Fight's mode on, left to settle
            moveTurn = null;
            moveEnd = ticks + MOVE_WARMUP;
            showOnServer(mc, server, stand);
            return;
        }
        if (ticks >= moveEnd) {
            if (moveIndex >= movePlan.size()) {
                log("showed and photographed {} Epic Fight turns", movePlan.size());
                finish(mc);
                return;
            }
            moveTurn = movePlan.get(moveIndex++);
            moveTick = ticks;
            boolean sizing = SIZE_TURN.equals(moveTurn[0]) || SMALL_TURN.equals(moveTurn[0]);
            boolean npcTurn = NPC_TURN.equals(moveTurn[0]);
            int cm = SMALL_TURN.equals(moveTurn[0]) ? SMALL_CM : SIZE_CM;
            boolean living = !RINGS_TURN.equals(moveTurn[0]) && !com.waylays.arcanes.compat.epicfight.EfShowcase.LIMBS_PUNCH.equals(moveTurn[0]);
            moveEnd = ticks + (living ? LIVING_TICKS : MOVE_TICKS);
            // The camera is moved at once: frames are few under the CI's software drawing, the first picture is ticks off
            mc.options.setCameraType("first".equals(moveTurn[1]) ? CameraType.FIRST_PERSON
                    : "back".equals(moveTurn[1]) ? CameraType.THIRD_PERSON_BACK : CameraType.THIRD_PERSON_FRONT);
            aim(mc, 180, "first".equals(moveTurn[1]) && !CAST_TURN.equals(moveTurn[0]) ? 55 : 8);
            showOnServer(mc, server, moveTurn[0].startsWith(com.waylays.arcanes.compat.epicfight.EfShowcase.LIMBS) ? moveTurn[0]
                    : living ? stand : com.waylays.arcanes.compat.epicfight.EfShowcase.PUNCH);
            if (npcTurn) {
                npcBeside(mc, server);
            } else if (npcId != null) {
                java.util.UUID gone = npcId, me = mc.player.getUUID();
                npcId = null;
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(me);
                    net.minecraft.world.entity.Entity npc = player == null ? null : player.serverLevel().getEntity(gone);
                    if (npc != null) {
                        npc.discard();
                    }
                });
            }
            if (sizing) {
                java.util.UUID id = mc.player.getUUID();
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(id);
                    if (player != null) {
                        com.waylays.arcanes.rp.size.Sizes.set(player, cm);
                        // The server's body too, which Epic Fight's hitboxes are measured on
                        float body = com.waylays.arcanes.compat.epicfight.EfShowcase.bodySize(player);
                        float want = com.waylays.arcanes.compat.epicfight.EfSize.expected(player);
                        log("size on the server: Epic Fight's body at {} (wanted {})", body, want);
                        if (Math.abs(body - want) > .02f) {
                            failures.incrementAndGet();
                            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the server's Epic Fight body of a player {} cm tall is at {}, not {}",
                                    cm, body, want);
                        }
                    }
                });
            }
        }
        if (moveTurn == null) {
            return;
        }
        int since = ticks - moveTick;
        if (RINGS_TURN.equals(moveTurn[0])) {
            // Worn as after a spell of the Rings, every tick of the turn
            com.waylays.arcanes.entity.rings.RingBracers.seen(mc.player.getId(), mc.level.getGameTime());
            if (since == 2 && "front".equals(moveTurn[1])) {
                int installs = com.waylays.arcanes.compat.epicfight.EfRingBracers.installs();
                log("rings: Epic Fight's player renderer was given the Rings' rings {} time(s)", installs);
                if (installs <= 0) {
                    failures.incrementAndGet();
                    ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the Rings' rings were not put on Epic Fight's arms (see the log for why)");
                }
            }
        }
        if (CAST_TURN.equals(moveTurn[0])) {
            if (since == 4) {
                java.util.UUID id = mc.player.getUUID();
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayer(id);
                    if (player != null) {
                        MagicData.getPlayerMagicData(player).setMana(1000);
                    }
                });
                com.waylays.arcanes.compat.epicfight.EfBody.mostFollowed();
                mc.player.connection.sendCommand(!"first".equals(moveTurn[1]) ? "cast @s irons_spellbooks:fireball 1" : "cast @s irons_spellbooks:fire_breath 1");
            } else if (since == 36) {
                float followed = com.waylays.arcanes.compat.epicfight.EfBody.mostFollowed();
                log("cast: Epic Fight's arms followed the caster's pose up to {}, the game's body drawn {} times so far", followed, com.waylays.arcanes.compat.epicfight.EfBody.left());
                if (followed < .9f) {
                    failures.incrementAndGet();
                    ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the arms Epic Fight draws do not cast ({})", followed);
                }
            }
        }
        if (com.waylays.arcanes.compat.epicfight.EfShowcase.LIMBS_IRON.equals(moveTurn[0]) && since == 36 && com.waylays.arcanes.compat.epicfight.EfDress.foldedPieces() <= 0) {
            failures.incrementAndGet();
            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL Epic Fight's armour covers the prosthesis and the mechanical leg");
        }
        if (com.waylays.arcanes.compat.epicfight.EfShowcase.LIMBS.equals(moveTurn[0]) && since == 36 && com.waylays.arcanes.compat.epicfight.EfArm.drawn() <= 0) {
            failures.incrementAndGet();
            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL Epic Fight's body has no prosthesis");
        }
        boolean small = SMALL_TURN.equals(moveTurn[0]);
        if ((SIZE_TURN.equals(moveTurn[0]) || small) && since == 20) {
            // The size Epic Fight draws the player's body at, against 15/16 of the player's own
            int cm = small ? SMALL_CM : SIZE_CM;
            float scale = mc.player.getScale();
            float drawn = com.waylays.arcanes.compat.epicfight.EfShowcaseClient.drawnSize();
            float want = com.waylays.arcanes.compat.epicfight.EfSize.expected(mc.player);
            log("size {} {}: the player's size {}, Epic Fight draws the body at {} (wanted {})", moveTurn[0], moveTurn[1], scale, drawn, want);
            if (Math.abs(scale - cm / 180f) > .01f || Math.abs(drawn - want) > .02f) {
                failures.incrementAndGet();
                ArcanesOublies.LOGGER.error("[SmokeTest] FAIL a player made {} cm tall is drawn by Epic Fight at {}, not {} (the player's size {})",
                        cm, drawn, want, scale);
            }
            if (small) {
                // Seen from their own eyes: the body Epic Fight draws round the camera, at the player's size
                float firstPerson = com.waylays.arcanes.compat.epicfight.EfSizeClient.lastFirstPerson();
                log("size small: Epic Fight's first-person body drawn at {} (the player's size {}; -1: not drawn)", firstPerson, scale);
                if (firstPerson > 0 && Math.abs(firstPerson - scale) > .01f) {
                    failures.incrementAndGet();
                    ArcanesOublies.LOGGER.error("[SmokeTest] FAIL Epic Fight's first-person body of a player {} cm tall is drawn at {}, not {}", cm,
                            firstPerson, scale);
                }
            }
        }
        boolean npcTurn = NPC_TURN.equals(moveTurn[0]);
        if (npcTurn && since == 20) {
            int layers = com.waylays.arcanes.compat.epicnpc.client.NpcRenderer.lastLayers();
            int drawn = com.waylays.arcanes.compat.epicnpc.client.NpcRenderer.drawn();
            log("npc: Epic Fight drew a Custom NPCs NPC {} time(s); the layers of its skin shown: {} (63: hat, jacket, sleeves, trouser legs)",
                    drawn, layers);
            if (drawn <= 0 || layers != 63) {
                failures.incrementAndGet();
                ArcanesOublies.LOGGER.error("[SmokeTest] FAIL an NPC drawn by Epic Fight does not show all the layers of its skin ({} drawn, layers {})",
                        drawn, layers);
            }
        }
        boolean livingShots = !RINGS_TURN.equals(moveTurn[0]) && !com.waylays.arcanes.compat.epicfight.EfShowcase.LIMBS_PUNCH.equals(moveTurn[0]);
        int[] shots = livingShots ? LIVING_SHOTS : MOVE_SHOTS;
        for (int k = 0; k < shots.length; k++) {
            if (since == shots[k]) {
                // The NPC stands beside the player: the whole picture
                screenshot(mc, moveTurn[0] + "_" + moveTurn[1] + "_" + (k + 1), !npcTurn);
            }
        }
    }

    /**
     * On the server: a Custom NPCs NPC beside the player, to the camera's side, facing it, standing still, in the first
     * of Minecraft's own skins that has a second layer drawn on it.
     */
    private static void npcBeside(Minecraft mc, IntegratedServer server) {
        String skin = null;
        for (String name : LAYERED_SKINS) {
            ResourceLocation id = ResourceLocation.withDefaultNamespace("textures/entity/player/wide/" + name + ".png");
            try (java.io.InputStream in = mc.getResourceManager().open(id);
                 com.mojang.blaze3d.platform.NativeImage image = com.mojang.blaze3d.platform.NativeImage.read(in)) {
                int painted = 0;
                // The jacket's and the sleeves' part of the skin
                for (int x = 16; x < 56 && image.getWidth() == 64 && image.getHeight() == 64; x++) {
                    for (int y = 32; y < 48; y++) {
                        if (image.getPixelRGBA(x, y) >>> 24 != 0) {
                            painted++;
                        }
                    }
                }
                if (painted > 24) {
                    skin = id.toString();
                    break;
                }
            } catch (Exception ignored) {
                // Not there: the next one
            }
        }
        String worn = skin;
        java.util.UUID id = mc.player.getUUID();
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            net.minecraft.world.entity.EntityType<?> type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                    .get(ResourceLocation.fromNamespaceAndPath("customnpcs", "customnpc"));
            net.minecraft.world.entity.Entity npc = player == null ? null : type.create(player.serverLevel());
            if (npc == null) {
                failures.incrementAndGet();
                ArcanesOublies.LOGGER.error("[SmokeTest] FAIL no Custom NPCs NPC could be made");
                return;
            }
            boolean dressed = worn != null && com.waylays.arcanes.compat.epicnpc.Cnpc.setSkin(npc, worn);
            npc.moveTo(player.getX() + 1.3, player.getY(), player.getZ(), 180, 0);
            if (npc instanceof net.minecraft.world.entity.Mob mob) {
                mob.setYHeadRot(180);
                mob.setYBodyRot(180);
                mob.setNoAi(true);
            }
            player.serverLevel().addFreshEntity(npc);
            npcId = npc.getUUID();
            log("npc: a Custom NPCs NPC beside the player, in {} ({})", worn, dressed ? "worn" : "not worn: its own skin");
            if (worn == null || !dressed) {
                failures.incrementAndGet();
                ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the NPC could not be dressed in a skin with a second layer ({})", worn);
            }
        });
    }

    /** On the server: the player back on the photographs' floor, hands empty, standing or punching. */
    private static void showOnServer(Minecraft mc, IntegratedServer server, String name) {
        java.util.UUID id = mc.player.getUUID();
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null) {
                return;
            }
            toPhotoFloor(player.serverLevel(), player);
            try {
                String problem = com.waylays.arcanes.compat.epicfight.EfShowcase.play(player, name);
                if (problem != null) {
                    failures.incrementAndGet();
                    ArcanesOublies.LOGGER.error("[SmokeTest] FAIL {}: {}", name, problem);
                }
            } catch (Throwable t) {
                failures.incrementAndGet();
                ArcanesOublies.LOGGER.error("[SmokeTest] FAIL playing {}", name, t);
            }
        });
    }

    private static void aim(Minecraft mc, float yaw, float pitch) {
        mc.player.setYRot(yaw);
        mc.player.yRotO = yaw;
        mc.player.setXRot(pitch);
        mc.player.xRotO = pitch;
    }

    /**
     * Photographed spells are cast on a floor of stone high in the open air, at noon, the caster back in its middle each
     * time: no tree, pool or hill of the test world hides them, and they are seen against the sky.
     */
    static void toPhotoFloor(ServerLevel level, ServerPlayer player) {
        if (photoFloor == null) {
            BlockPos center = BlockPos.containing(player.getX(), Math.min(level.getMaxBuildHeight() - 40, player.getY() + 60), player.getZ());
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-14, -1, -14), center.offset(14, -1, 14))) {
                level.setBlockAndUpdate(pos, Blocks.SMOOTH_STONE.defaultBlockState());
            }
            photoFloor = center;
            log("photographs are taken on a stone floor at {}", center);
        }
        level.setDayTime(6000);
        level.setWeatherParameters(6000, 0, false, false);
        player.connection.teleport(photoFloor.getX() + .5, photoFloor.getY(), photoFloor.getZ() + .5, player.getYRot(), player.getXRot());
        player.resetFallDistance();
    }

    /** {@code alone}: everything earlier spells left around is cleared first, so its pictures show that spell only. */
    private static void castOnServer(IntegratedServer server, java.util.UUID id, AbstractSpell spell, boolean alone) {
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player == null) {
            failures.incrementAndGet();
            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL server player not found");
            return;
        }
        try {
            ServerLevel level = player.serverLevel();
            // Off whatever it rides (the Flying Stack, a comet) first, or it would be put down beside it
            player.stopRiding();
            if (alone) {
                toPhotoFloor(level, player);
                for (Entity e : level.getEntities((Entity) null, player.getBoundingBox().inflate(64), x -> !(x instanceof Player))) {
                    e.discard();
                }
                lastDummy = null;
                // Nothing left on them by the spells before, no rain
                player.removeAllEffects();
                level.setWeatherParameters(6000, 0, false, false);
            }
            // Off the Flying Stack, so every spell is cast from the ground
            player.stopRiding();
            var school = spell.getSchoolType().getId();
            boolean fighting = school.equals(ModSchools.PHYSICAL_RESOURCE);
            // Fighting moves are done sword in hand (its damage counts), close to the dummy
            net.minecraft.world.item.Item book = fighting ? Items.IRON_SWORD : school.equals(ModSchools.EXPLOSION_RESOURCE) ? ModItems.DETONATION_CODEX.get()
                    : school.equals(ModSchools.BOOK_RESOURCE) ? ModItems.LIVING_GRIMOIRE.get()
                    : school.equals(ModSchools.RUNE_RESOURCE) ? ModItems.ELDER_RUNE_CODEX.get()
                    : school.equals(ModSchools.GLYPH_RESOURCE) ? ModItems.SIX_INKS_CODEX.get()
                    : school.equals(ModSchools.TOKEN_RESOURCE) ? ModItems.SOUL_LEDGER.get()
                    : school.equals(ModSchools.VERDIGRIS_RESOURCE) ? ModItems.RUSTED_CODEX.get()
                    : school.equals(ModSchools.WALL_RESOURCE) ? ModItems.RAMPART_CODEX.get()
                    : school.equals(ModSchools.GEM_RESOURCE) ? ModItems.JEWELLERS_CODEX.get()
                    : school.equals(ModSchools.COSMOS_RESOURCE) ? ModItems.CODEX_OUT_OF_TIME.get()
                    : school.equals(ModSchools.BONE_RESOURCE) ? ModItems.OSSUARY_CODEX.get()
                    : school.equals(ModSchools.WOOD_RESOURCE) ? ModItems.SYLVAN_CODEX.get()
                    : school.equals(ModSchools.WATER_RESOURCE) ? ModItems.TIDE_CODEX.get()
                    : school.equals(ModSchools.STARFIRE_RESOURCE) ? ModItems.STARFIRE_CODEX.get()
                    : school.equals(ModSchools.WIND_RESOURCE) ? ModItems.WINDS_CODEX.get()
                    : school.equals(ModSchools.LOTUS_RESOURCE) ? ModItems.LOTUS_CODEX.get()
                    : school.equals(ModSchools.AURORA_RESOURCE) ? ModItems.BOREAL_CODEX.get()
                    : school.equals(ModSchools.MEND_RESOURCE) ? ModItems.CODEX_OF_MENDING.get()
                    : school.equals(ModSchools.TRAP_RESOURCE) ? ModItems.TRAPPERS_CODEX.get()
                    : school.equals(ModSchools.GALE_RESOURCE) ? ModItems.VIOLET_GALE_CODEX.get()
                    : school.equals(ModSchools.RINGS_RESOURCE) ? ModItems.EIGHT_RINGS_CODEX.get()
                    : school.equals(ModSchools.TELEPORT_RESOURCE) ? ModItems.RIFT_CODEX.get()
                    : school.equals(ModSchools.FROST_RESOURCE) ? ModItems.FROST_CODEX.get()
                    : school.equals(ModSchools.OTHER_RESOURCE) ? ModItems.OTHER_CODEX.get()
                    : school.equals(ModSchools.SPIRIT_FISTS_RESOURCE) ? ModItems.SPIRIT_FISTS_CODEX.get()
                    : school.equals(ModSchools.POLLUTED_RESOURCE) ? ModItems.POLLUTED_CODEX.get()
                    : school.equals(ModSchools.CLAWS_RESOURCE) ? ModItems.PLAGUE_CLAWS_CODEX.get()
                    : school.equals(ModSchools.OBSIDIAN_RESOURCE) ? ModItems.DISASTER_OBSIDIAN_CODEX.get()
                    : school.equals(ModSchools.ARITHMANCY_RESOURCE) ? ModItems.ARITHMANCY_CODEX.get()
                    : school.equals(ModSchools.CHRONOMANCY_RESOURCE) ? ModItems.CHRONOMANCY_CODEX.get()
                    : school.equals(ModSchools.UMBRA_RESOURCE) ? ModItems.ECLIPSE_CODEX.get()
                    : school.equals(ModSchools.STEAM_RESOURCE) ? ModItems.STEAM_CODEX.get()
                    : school.equals(ModSchools.MAGNET_RESOURCE) ? ModItems.MAGNET_CODEX.get()
                    : school.equals(ModSchools.NIGHTMARE_RESOURCE) ? ModItems.NIGHTMARE_CODEX.get()
                    : school.equals(ModSchools.TERRA_RESOURCE) ? ModItems.TERRA_CODEX.get() : ModItems.GOLDEN_GRIMOIRE.get();
            if (MERGED) {
                // Its own school's spellbook
                book = ModCreativeTabs.SECTIONS.stream().filter(s -> s.takes().test(spell) && !s.books().isEmpty()).findFirst().<net.minecraft.world.item.Item>map(s -> s.books().get(0).get()).orElse(book);
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(book));
            // A sturdy target dummy 6 blocks in front of the player, at eye level of the raycast
            Vec3 forward = Vec3.directionFromRotation(0, player.getYRot());
            if (lastDummy != null) {
                lastDummy.discard();
            }
            Husk dummy = EntityType.HUSK.create(level);
            lastDummy = dummy;
            if (dummy != null) {
                Vec3 at = player.position().add(forward.scale(fighting ? 3 : 6));
                // (the seed grows on its back: it is turned to show it)
                dummy.moveTo(at.x, player.getY(), at.z, player.getYRot() + (spell == ModSpells.HEXAGONAL_SEED.get() ? 20 : 180), 0);
                dummy.yBodyRot = dummy.yHeadRot = dummy.getYRot();
                dummy.setNoAi(true);
                dummy.setNoGravity(true);
                var health = dummy.getAttribute(Attributes.MAX_HEALTH);
                if (health != null) {
                    health.setBaseValue(500);
                }
                dummy.setHealth(500);
                level.addFreshEntity(dummy);
                // Look straight at the dummy's chest so targeted spells find it
                Vec3 eye = player.getEyePosition();
                Vec3 chest = dummy.position().add(0, dummy.getBbHeight() * .6, 0);
                Vec3 d = chest.subtract(eye);
                float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90f;
                float pitch = (float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
                player.connection.teleport(player.getX(), player.getY(), player.getZ(), yaw, pitch);
                player.setYRot(yaw);
                player.setXRot(pitch);
                player.setYHeadRot(yaw);
            }
            if (spell == ModSpells.MANA_PIRANHA.get()) {
                // The piranha lives only in water: dig a pool in front of the player
                Vec3 pool = player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(3));
                BlockPos center = BlockPos.containing(pool.x, player.getY() - 1, pool.z);
                for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 0, 1))) {
                    level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
                }
            }
            if (alone && spell instanceof com.waylays.arcanes.spells.magnet.MagnetSpell && dummy != null) {
                // Something to act on: a foe in iron, and things of iron about
                dummy.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                dummy.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                Vec3 across = new Vec3(-forward.z, 0, forward.x);
                net.minecraft.world.item.Item[] things = {Items.IRON_SWORD, Items.ANVIL, Items.IRON_INGOT, Items.CHAIN, Items.IRON_AXE};
                for (int k = 0; k < things.length; k++) {
                    Vec3 there = player.position().add(forward.scale(4.5 - .4 * k)).add(across.scale((k - 2) * 1.7));
                    var item = new net.minecraft.world.entity.item.ItemEntity(level, there.x, there.y + .3, there.z, new ItemStack(things[k]), 0, 0, 0);
                    item.setNoPickUpDelay();
                    level.addFreshEntity(item);
                }
            }
            if (spell == ModSpells.NEXUS_APPROPRIATION.get() && dummy != null) {
                // No one stands between them and the Nexus
                dummy.moveTo(dummy.getX() - forward.z * 18, dummy.getY(), dummy.getZ() + forward.x * 18, 0, 0);
            }
            // What the runes of Alchemy left on the player (the Sacrifice's legs, the Stone's blindness) goes before the next cast
            for (com.waylays.arcanes.entity.rune.AlchemyRite rite : level.getEntitiesOfClass(com.waylays.arcanes.entity.rune.AlchemyRite.class,
                    player.getBoundingBox().inflate(64))) {
                rite.discard();
            }
            com.waylays.arcanes.spells.rune.AlchemyPrices.pardon(player);
            MagicData magicData = MagicData.getPlayerMagicData(player);
            if (!spell.checkPreCastConditions(level, SPELL_LEVEL, player, magicData)) {
                log("{}: pre-cast conditions not met (no target in sight?), casting anyway", spell.getSpellId());
            }
            if (spell.getCastType() == CastType.LONG || spell.getCastType() == CastType.CONTINUOUS) {
                for (int i = 0; i < 10; i++) {
                    spell.onServerCastTick(level, SPELL_LEVEL, player, magicData);
                }
            }
            Vec3 before = player.position();
            spell.onCast(level, SPELL_LEVEL, player, CastSource.COMMAND, magicData);
            log("cast {}", spell.getSpellId());
            if (spell instanceof com.waylays.arcanes.spells.rune.SacrificeSpell sacrifice) {
                // A sense that leaves the pictures readable (not the sight, not the balance): given up again until it is one
                for (int k = 0; k < 12; k++) {
                    var legs = com.waylays.arcanes.entity.rune.AlchemyRite.legsOf(player);
                    if (legs == null || legs.sense() == com.waylays.arcanes.entity.rune.AlchemyRite.Sense.SLOWNESS
                            || legs.sense() == com.waylays.arcanes.entity.rune.AlchemyRite.Sense.HEALTH) {
                        break;
                    }
                    legs.discard();
                    sacrifice.toggle(level, SPELL_LEVEL, player);
                }
            }
            if (spell instanceof com.waylays.arcanes.spells.rune.JudgementPortalSpell portal) {
                // Where the player looks is far behind the dummy, on this flat floor: the portal is opened near instead, to be seen
                for (com.waylays.arcanes.entity.rune.AlchemyRite rite : level.getEntitiesOfClass(com.waylays.arcanes.entity.rune.AlchemyRite.class,
                        player.getBoundingBox().inflate(64))) {
                    rite.discard();
                }
                portal.place(level, SPELL_LEVEL, player, com.waylays.arcanes.spells.SpellUtil.groundAt(level, player.position().add(forward.scale(3.5)), 3, 1)
                        .add(0, .02, 0), new Vec3(0, 1, 0));
            }
            if (spell instanceof com.waylays.arcanes.spells.rune.PhilosophersStoneSpell) {
                // Its price (blinded now and then) would blacken the pictures: it is checked by the GameTests
                player.removeEffect(com.waylays.arcanes.registry.ModEffects.STONE_PRICE);
            }
            if (spell instanceof com.waylays.arcanes.spells.rune.ArcaneDomeSpell dome) {
                // One cast lays one mark: the others are laid round the dummy, so the dome rises in the pictures
                Vec3 mid = dummy != null ? dummy.position() : player.position().add(forward.scale(6));
                int others = com.waylays.arcanes.ArcanesConfig.domeMarks() - 1;
                for (int k = 0; k < others; k++) {
                    double a = k * Math.PI * 2 / others;
                    dome.lay(level, SPELL_LEVEL, player, com.waylays.arcanes.spells.SpellUtil.groundAt(level, mid.add(Math.cos(a) * 7, 0, Math.sin(a) * 7), 4, 1));
                }
            }
            if (spell == ModSpells.LONGSWORD_PARRY.get() && dummy != null) {
                // The dummy swings at the player: the guard must catch it, and the riposte plays its animation. In
                // survival for the blow: a creative player shrugs damage off before anything can parry it
                player.setGameMode(GameType.SURVIVAL);
                player.hurt(level.damageSources().mobAttack(dummy), 1);
                player.setGameMode(GameType.CREATIVE);
                if (LongswordParrySkill.isGuarding(player)) {
                    failures.incrementAndGet();
                    ArcanesOublies.LOGGER.error("[SmokeTest] FAIL longsword_parry: the guard did not catch the dummy's blow");
                } else {
                    log("longsword_parry caught the dummy's blow and riposted");
                }
            }
            if (spell == ModSpells.DAGGER_FLANK.get()) {
                log("dagger_flank moved the player {} blocks (behind the dummy: {})", String.format("%.2f", before.distanceTo(player.position())),
                        dummy != null && player.position().subtract(dummy.position()).dot(Vec3.directionFromRotation(0, dummy.getYRot())) < 0);
            }
            if (spell instanceof SummoningSpell) {
                toRecast = spell;
                // Some have a single heart's half (a mana rat): out here a fall or a passing mob would end them, and close
                // the recast, before the second cast that is to send them away
                SummoningSpell.summonsOf(level, id, spell).forEach(summon -> ((Entity) summon).setInvulnerable(true));
            }
        } catch (Throwable t) {
            failures.incrementAndGet();
            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL casting {}", spell.getSpellId(), t);
        }
    }

    /**
     * Opens the creative inventory on the addon's tab and goes through its school entries: a school's entry must
     * leave that school's items only. Photographed with {@code creative} in {@code arcanes.shots}. Each step waits for
     * frames drawn since the one before (under xvfb a frame can take several ticks, and a picture is the last frame
     * drawn). Returns whether it is done.
     */
    private static boolean creativeTab(Minecraft mc) {
        int last = MERGED ? 17 : 7;
        if (creativeStep > last || ticks < 20 || ticks - creativeTick < 5 || frames - creativeFrame < 2) {
            return creativeStep > last;
        }
        boolean shots = SHOTS.contains("creative");
        try {
            switch (creativeStep) {
                case 0 -> {
                    // Chosen before the screen opens, so that it opens on the page of tabs that holds the addon's
                    CreativeModeInventoryScreen.selectedTab = ModCreativeTabs.MAIN.get();
                    mc.setScreen(new InventoryScreen(mc.player));
                }
                case 1 -> {
                    if (mc.screen instanceof CreativeModeInventoryScreen screen) {
                        screen.selectTab(ModCreativeTabs.MAIN.get());
                        if (!screen.getCurrentPage().getVisibleTabs().contains(ModCreativeTabs.MAIN.get())) {
                            failures.incrementAndGet();
                            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the creative inventory is not on the page of the addon's tab");
                        }
                    } else {
                        failures.incrementAndGet();
                        ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the creative inventory did not open ({})", mc.screen);
                    }
                }
                case 2, 4, 6 -> {
                    if (shots) {
                        screenshot(mc, "creative_" + creativeShot);
                    }
                }
                case 3, 5 -> {
                    int index = creativeStep == 3 ? 1 : ModCreativeTabs.SECTIONS.size();
                    CreativeTabFilter.press(index);
                    ModCreativeTabs.Section section = ModCreativeTabs.SECTIONS.get(index - 1);
                    creativeShot = section.school().get().getId().getPath();
                    if (mc.screen instanceof CreativeModeInventoryScreen screen) {
                        var items = screen.getMenu().items;
                        if (items.isEmpty() || items.stream().anyMatch(stack -> !ModCreativeTabs.shows(section, stack))) {
                            failures.incrementAndGet();
                            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the {} button of the creative tab shows other items ({} items)",
                                    section.school().get().getId(), items.size());
                        } else {
                            log("creative tab: the {} button shows its {} items", section.school().get().getId(), items.size());
                        }
                    }
                }
                case 7 -> {
                    CreativeTabFilter.press(0);
                    if (!MERGED) {
                        mc.setScreen(null);
                    }
                }
                // The merged addon's: two more of its schools, the two other pages, its own old ones gone, then the screen of /eveil
                case 8, 10 -> CreativeTabFilter.press(ModCreativeTabs.SECTIONS.size() - (creativeStep == 8 ? 10 : 4));
                case 9 -> screenshot(mc, "merged_school_1");
                case 11 -> screenshot(mc, "merged_school_2");
                case 12, 14 -> {
                    var tab = creativeStep == 12 ? ModCreativeTabs.THINGS.get() : ModCreativeTabs.CREATURES.get();
                    ((CreativeModeInventoryScreen) mc.screen).selectTab(tab);
                    log("creative tab {}: {} items", tab.getDisplayName().getString(), tab.getDisplayItems().size());
                    for (var other : net.minecraft.world.item.CreativeModeTabs.tabs()) {
                        var key = net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB.getKey(other);
                        if (key != null && key.getNamespace().startsWith("eclipse_")) {
                            failures.incrementAndGet();
                            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the merged addon's old creative page {} is still shown", key);
                        }
                    }
                }
                case 13 -> screenshot(mc, "merged_things");
                case 15 -> screenshot(mc, "merged_creatures");
                case 16 -> {
                    Class<?> page = Class.forName("fr.eclipse.magies.client.EveilPage");
                    var make = Class.forName("fr.eclipse.magies.client.EveilScreen").getDeclaredConstructor(page);
                    make.setAccessible(true);
                    mc.setScreen((net.minecraft.client.gui.screens.Screen) make.newInstance(page.getEnumConstants()[0]));
                }
                case 17 -> {
                    screenshot(mc, "merged_eveil");
                    mc.setScreen(null);
                }
                default -> {
                }
            }
            creativeStep++;
        } catch (Throwable t) {
            failures.incrementAndGet();
            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL going through the creative tab", t);
            mc.setScreen(null);
            creativeStep = last + 1;
        }
        creativeTick = ticks;
        creativeFrame = frames;
        return creativeStep > last;
    }

    private static int musicStep;
    private static int musicTick;

    /**
     * The music player: the tune that comes with the addon (an MP3) must decode, and play where it is set off (where the game
     * has a sound device); its window is opened over it (photographed with {@code music} in {@code arcanes.shots}).
     * Returns whether it is done.
     */
    private static boolean musicPlayer(Minecraft mc) {
        if (musicStep > 2) {
            return true;
        }
        if (musicStep == 0 && ticks < 30) {
            return false;
        }
        try {
            switch (musicStep) {
                case 0 -> {
                    var lib = com.waylays.arcanes.client.music.MusicLibrary.get();
                    var track = lib.track("builtin:valse_des_arcanes");
                    if (track == null) {
                        failures.incrementAndGet();
                        ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the music player has not got its built-in tune");
                        musicStep = 3;
                        return true;
                    }
                    // Decoded here and now: the MP3 decoder must be there and work
                    byte[] data = track.read();
                    var stream = new com.waylays.arcanes.client.music.MusicStream(data, track.ext, 2000, false, null);
                    double sum = 0;
                    int n = 0;
                    for (int k = 0; k < 4; k++) {
                        java.nio.ByteBuffer buf = stream.read(44100);
                        while (buf != null && buf.remaining() >= 2) {
                            double v = buf.getShort() / 32768.0;
                            sum += v * v;
                            n++;
                        }
                    }
                    stream.close();
                    double rms = n > 0 ? Math.sqrt(sum / n) : 0;
                    int length = com.waylays.arcanes.client.music.MusicDecoders.lengthMs(data, track.ext);
                    if (n < 40000 || rms < .01 || length < 20000) {
                        failures.incrementAndGet();
                        ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the built-in tune did not decode ({} samples, loudness {}, {} ms long)", n, rms, length);
                    } else {
                        log("music player: the built-in tune decodes ({} samples, loudness {}, {} ms long)", n, String.format(java.util.Locale.ROOT, "%.3f", rms),
                                length);
                    }
                    // The Christmas tune comes with the addon too, and decodes as well
                    var noel = lib.track("builtin:noel_des_arcanes");
                    int noelLength = noel == null ? 0 : com.waylays.arcanes.client.music.MusicDecoders.lengthMs(noel.read(), noel.ext);
                    if (noelLength < 60000) {
                        failures.incrementAndGet();
                        ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the built-in tune Noël des Arcanes is missing or does not decode ({} ms)", noelLength);
                    } else {
                        log("music player: Noël des Arcanes decodes ({} ms long)", noelLength);
                    }
                    // Each range the music can carry is a sound event of its own: the sound manager must know them all
                    for (int r : com.waylays.arcanes.client.music.MusicSoundInstance.RANGES) {
                        var id = com.waylays.arcanes.client.music.MusicSoundInstance.location(r);
                        if (mc.getSoundManager().getSoundEvent(id) == null) {
                            failures.incrementAndGet();
                            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the music player's sound event {} is not declared", id);
                        }
                    }
                    mc.setScreen(new com.waylays.arcanes.client.music.MusicScreen());
                    com.waylays.arcanes.client.music.MusicPlayer.play(track, lib.all());
                    musicTick = ticks;
                    musicStep = 1;
                }
                case 1 -> {
                    if (com.waylays.arcanes.client.music.MusicPlayer.loading() && ticks - musicTick < 200 || ticks - musicTick < 70) {
                        return false;
                    }
                    long at = com.waylays.arcanes.client.music.MusicPlayer.positionMs();
                    boolean active = com.waylays.arcanes.client.music.MusicPlayer.soundActive();
                    // Its clock stops while the game is paused (a CI window may lose focus): it must have started and moved on
                    if (com.waylays.arcanes.client.music.MusicPlayer.current() == null || at < 100) {
                        failures.incrementAndGet();
                        ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the music player did not play its tune (at {} ms)", at);
                    } else {
                        log("music player: playing, {} ms in, sound {}", at, active ? "playing where it was set off" : "not heard (no sound device?)");
                    }
                    if (SHOTS.contains("music")) {
                        screenshot(mc, "music_player");
                    }
                    musicTick = ticks;
                    musicStep = 2;
                }
                case 2 -> {
                    com.waylays.arcanes.client.music.MusicPlayer.stop();
                    mc.setScreen(null);
                    musicStep = 3;
                }
                default -> {
                }
            }
        } catch (Throwable t) {
            failures.incrementAndGet();
            // On one line, so CI shows what went wrong
            StackTraceElement where = java.util.Arrays.stream(t.getStackTrace()).filter(f -> f.getClassName().startsWith("com.waylays.")).findFirst().orElse(null);
            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the music player: {}{}{}", t, t.getCause() != null ? " (caused by " + t.getCause() + ")" : "",
                    where != null ? " at " + where : "", t);
            mc.setScreen(null);
            musicStep = 3;
        }
        return musicStep > 2;
    }

    private static int editorStep;
    private static int editorTick;

    /**
     * The spell editor: {@code /arcanes sorts} opens it (photographed with {@code editor} in {@code arcanes.shots}); a
     * change sent from it (a cooldown in Iron's config, a base mana of the editor's own) must reach the spell, and
     * taking it off must give the spell its own values back. Returns whether it is done.
     */
    /** The role play and the game masters' tools (see {@link RoleplaySmoke}). */
    private static boolean roleplay(Minecraft mc) {
        return RoleplaySmoke.run(mc, ticks, msg -> {
            failures.incrementAndGet();
            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL {}", msg);
        });
    }

    private static boolean goblins(Minecraft mc) {
        return GoblinPhotos.run(mc, ticks, msg -> {
            failures.incrementAndGet();
            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL {}", msg);
        });
    }

    private static boolean spellEditor(Minecraft mc) {
        if (editorStep > 4) {
            return true;
        }
        if (editorStep == 0 && ticks < 40) {
            return false;
        }
        AbstractSpell tiger = ModSpells.MANA_TIGER.get();
        ResourceLocation id = tiger.getSpellResource();
        try {
            switch (editorStep) {
                case 0 -> {
                    mc.player.connection.sendCommand("arcanes sorts");
                    editorTick = ticks;
                    editorStep = 1;
                }
                case 1 -> {
                    if (!(mc.screen instanceof com.waylays.arcanes.editor.client.SpellEditorScreen screen)) {
                        if (ticks - editorTick > 100) {
                            failures.incrementAndGet();
                            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL /arcanes sorts did not open the spell editor");
                            editorStep = 5;
                        }
                        return false;
                    }
                    if (ticks - editorTick < 30) {
                        return false;
                    }
                    log("spell editor: open, {} spells listed", screen.spellCount());
                    if (screen.spellCount() < 100) {
                        failures.incrementAndGet();
                        ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the spell editor lists only {} spells", screen.spellCount());
                    }
                    if (SHOTS.contains("editor")) {
                        screenshot(mc, "spell_editor");
                    }
                    net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.waylays.arcanes.editor.SpellEditorNet.Edit(List.of(id),
                            java.util.Map.of("irons_spellbooks:cooldown_in_seconds", "7.5"), java.util.Map.of("base_mana", 123.0), false));
                    editorTick = ticks;
                    editorStep = 2;
                }
                case 2 -> {
                    if (ticks - editorTick < 30) {
                        return false;
                    }
                    if (tiger.getManaCost(1) != 123 || tiger.getSpellCooldown() != 150) {
                        failures.incrementAndGet();
                        ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the spell editor's change did not reach the spell (mana {}, cooldown {} ticks)",
                                tiger.getManaCost(1), tiger.getSpellCooldown());
                    } else {
                        log("spell editor: a saved change reached the spell (mana 123, cooldown 7.5 s)");
                    }
                    net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.waylays.arcanes.editor.SpellEditorNet.Edit(List.of(id),
                            java.util.Map.of(), java.util.Map.of(), true));
                    editorTick = ticks;
                    editorStep = 3;
                }
                case 3 -> {
                    if (ticks - editorTick < 30) {
                        return false;
                    }
                    if (tiger.getManaCost(1) != 75 || tiger.getSpellCooldown() != 900) {
                        failures.incrementAndGet();
                        ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the spell editor's reset did not give the spell its own values back (mana {}, cooldown {} ticks)",
                                tiger.getManaCost(1), tiger.getSpellCooldown());
                    } else {
                        log("spell editor: reset, the spell has its own values back");
                    }
                    mc.setScreen(null);
                    editorStep = 5;
                }
                default -> {
                }
            }
        } catch (Throwable t) {
            failures.incrementAndGet();
            StackTraceElement where = java.util.Arrays.stream(t.getStackTrace()).filter(f -> f.getClassName().startsWith("com.waylays.")).findFirst().orElse(null);
            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the spell editor: {}{}", t, where != null ? " at " + where : "", t);
            mc.setScreen(null);
            editorStep = 5;
        }
        return editorStep > 4;
    }

    private static int creatureStep;
    private static int creatureTick;

    /**
     * The creature editor: {@code /arcanes creature} opens it with every creature listed and the animations of the first; then
     * each creature, each tab and a move's clip are shown in turn (photographed with {@code creature} in
     * {@code arcanes.shots}), so every part of it is drawn once with the creature turning in its viewer. Returns whether
     * it is done.
     */
    private static boolean creatureEditor(Minecraft mc) {
        if (creatureStep > 20) {
            return true;
        }
        try {
            if (creatureStep == 0) {
                mc.player.connection.sendCommand("arcanes creature");
                creatureTick = ticks;
                creatureStep = 1;
                return false;
            }
            if (!(mc.screen instanceof com.waylays.arcanes.client.creature.CreatureScreen screen)) {
                if (ticks - creatureTick > 100) {
                    failures.incrementAndGet();
                    ArcanesOublies.LOGGER.error("[SmokeTest] FAIL /arcanes creature did not open the creature editor");
                    creatureStep = 21;
                }
                return false;
            }
            if (ticks - creatureTick < 12) {
                return false;
            }
            creatureTick = ticks;
            // Step 1: the list; 2 to 7: the Fighter's six tabs; 8 to 11: each creature with a blow's clip; then a zombie's stats and loot
            String[][] shown = {{"0", "0", "IDLE"}, {"0", "1", "THRUST"}, {"0", "2", "SWEEP"}, {"0", "3", "SLAM"}, {"0", "4", "LUNGE"},
                    {"0", "5", "RUNE_SPEARS"}, {"1", "1", "NOVA"}, {"1", "0", "WHIRL"}, {"2", "1", "FLIP"}, {"3", "1", "FAN"}, {"0", "0", "DEATH"},
                    {"minecraft:zombie", "0", "STATS"}, {"minecraft:zombie", "5", "LOOT"}};
            int k = creatureStep - 1;
            if (k == 0) {
                log("creature editor: open, {} creatures listed, {} animations for the first", screen.kindCount(), screen.clipCount());
                if (screen.kindCount() < 4 || screen.clipCount() < 15) {
                    failures.incrementAndGet();
                    ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the creature editor lists {} creatures and {} animations", screen.kindCount(), screen.clipCount());
                }
            }
            if (k < shown.length) {
                if (k > 0) {
                    screenshot(mc, "creature_" + k + "_" + shown[k - 1][2].toLowerCase(java.util.Locale.ROOT), "creature");
                }
                // Any creature of the game too (by its id): a zombie, its stats and its loot
                int index = shown[k][0].contains(":") ? screen.indexOf(shown[k][0]) : Integer.parseInt(shown[k][0]);
                if (index < 0) {
                    failures.incrementAndGet();
                    ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the creature editor does not list {}", shown[k][0]);
                    index = 0;
                }
                screen.show(index, Integer.parseInt(shown[k][1]), shown[k][2]);
                creatureStep++;
                return false;
            }
            screenshot(mc, "creature_last", "creature");
            mc.setScreen(null);
            creatureStep = 21;
        } catch (Throwable t) {
            failures.incrementAndGet();
            StackTraceElement where = java.util.Arrays.stream(t.getStackTrace()).filter(f -> f.getClassName().startsWith("com.waylays.")).findFirst().orElse(null);
            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the creature editor: {}{}", t, where != null ? " at " + where : "", t);
            mc.setScreen(null);
            creatureStep = 21;
        }
        return creatureStep > 20;
    }

    /** A screenshot into the log when {@code what} is in {@code arcanes.shots}. */
    private static void screenshot(Minecraft mc, String name, String what) {
        if (SHOTS.contains(what)) {
            screenshot(mc, name);
        }
    }

    private static int metierStep;
    private static int metierTick;
    private static net.minecraft.core.BlockPos metierOre;

    /**
     * The trades: {@code /arcanes metiers} opens their editor (the five default trades listed); then a real round on a
     * copper ore placed next to the player, an iron pickaxe in hand: the right click opens the mining minigame from the
     * server, giving it up (Escape twice) is settled by the server as a critical failure, and the ore turns to
     * cobblestone; then the seven other minigames are opened as trials (the grindstone last). Photographed with {@code metiers} in
     * {@code arcanes.shots}. Returns whether it is done.
     */
    private static boolean metiers(Minecraft mc) {
        if (metierStep > 9) {
            return true;
        }
        boolean shots = SHOTS.contains("metiers");
        try {
            switch (metierStep) {
                case 0 -> {
                    mc.player.connection.sendCommand("arcanes metiers");
                    metierTick = ticks;
                    metierStep = 1;
                }
                case 1 -> {
                    if (!(mc.screen instanceof com.waylays.arcanes.client.metier.MetierEditorScreen editor)) {
                        if (ticks - metierTick > 100) {
                            failures.incrementAndGet();
                            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL /arcanes metiers did not open the trades' editor");
                            metierStep = 10;
                        }
                        return false;
                    }
                    if (ticks - metierTick < 20) {
                        return false;
                    }
                    log("trades' editor: open, {} trades", editor.trades());
                    if (editor.trades() < 5) {
                        failures.incrementAndGet();
                        ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the trades' editor lists {} trades, expected the 5 defaults", editor.trades());
                    }
                    if (shots) {
                        screenshot(mc, "metier_editor");
                    }
                    editor.select(0, "world");
                    metierTick = ticks;
                    metierStep = 2;
                }
                case 2 -> {
                    if (ticks - metierTick < 10) {
                        return false;
                    }
                    if (shots) {
                        screenshot(mc, "metier_editor_blocks");
                    }
                    if (mc.screen instanceof com.waylays.arcanes.client.metier.MetierEditorScreen editor) {
                        editor.select(3, "recipes");
                    }
                    metierTick = ticks;
                    metierStep = 3;
                }
                case 3 -> {
                    if (ticks - metierTick < 10) {
                        return false;
                    }
                    if (shots) {
                        screenshot(mc, "metier_editor_recipes");
                    }
                    mc.setScreen(null);
                    metierOre = mc.player.blockPosition().offset(2, 0, 0);
                    mc.player.connection.sendCommand("setblock " + metierOre.getX() + " " + metierOre.getY() + " " + metierOre.getZ() + " minecraft:copper_ore");
                    mc.player.connection.sendCommand("item replace entity @s weapon.mainhand with minecraft:iron_pickaxe");
                    metierTick = ticks;
                    metierStep = 4;
                }
                case 4 -> {
                    if (ticks - metierTick < 20) {
                        return false;
                    }
                    if (!mc.level.getBlockState(metierOre).is(net.minecraft.world.level.block.Blocks.COPPER_ORE)) {
                        failures.incrementAndGet();
                        ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the copper ore for the trades was not placed");
                        metierStep = 7;
                        return false;
                    }
                    mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(
                            net.minecraft.world.phys.Vec3.atCenterOf(metierOre), net.minecraft.core.Direction.UP, metierOre, false));
                    metierTick = ticks;
                    metierStep = 5;
                }
                case 5 -> {
                    if (!(mc.screen instanceof com.waylays.arcanes.client.metier.MiningGame game)) {
                        if (ticks - metierTick > 100) {
                            failures.incrementAndGet();
                            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL a right click on copper ore with an iron pickaxe did not open the mining minigame");
                            metierStep = 7;
                        }
                        return false;
                    }
                    if (ticks - metierTick < 80) {
                        return false;
                    }
                    if (shots) {
                        screenshot(mc, "metier_mining");
                    }
                    metierGame = game;
                    if (!game.settled()) {
                        // (it may already have ended by itself: the rock caves in when nobody strikes)
                        game.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE, 0, 0);
                        game.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE, 0, 0);
                    }
                    metierTick = ticks;
                    metierStep = 6;
                }
                case 6 -> {
                    com.waylays.arcanes.client.metier.MinigameScreen game = metierGame;
                    if (game == null || !game.settled()) {
                        if (ticks - metierTick > 100) {
                            failures.incrementAndGet();
                            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the server never settled the given-up mining minigame");
                            metierStep = 7;
                        }
                        return false;
                    }
                    if (ticks - metierTick < 20) {
                        return false;
                    }
                    if (game.outcomeOrdinal() != com.waylays.arcanes.metier.MetierDefs.Outcome.CRITICAL.ordinal()) {
                        failures.incrementAndGet();
                        ArcanesOublies.LOGGER.error("[SmokeTest] FAIL giving up the minigame was settled as {}, not a critical failure", game.outcomeOrdinal());
                    } else if (!mc.level.getBlockState(metierOre).is(net.minecraft.world.level.block.Blocks.COBBLESTONE)) {
                        failures.incrementAndGet();
                        ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the worked copper ore did not turn to cobblestone ({})", mc.level.getBlockState(metierOre));
                    } else {
                        log("trades: a mining round given up was a critical failure, the ore turned to cobblestone");
                    }
                    if (shots) {
                        screenshot(mc, "metier_mining_result");
                    }
                    mc.setScreen(null);
                    mc.player.connection.sendCommand("arcanes metiers regenerer");
                    metierStep = 7;
                }
                default -> {
                    // The other minigames, as trials: steps 7, 8 (each opened, played a moment, photographed)
                    com.waylays.arcanes.metier.MetierDefs.Game[] others = {com.waylays.arcanes.metier.MetierDefs.Game.HARVEST,
                            com.waylays.arcanes.metier.MetierDefs.Game.ASSEMBLY, com.waylays.arcanes.metier.MetierDefs.Game.FORGE,
                            com.waylays.arcanes.metier.MetierDefs.Game.DISTILL, com.waylays.arcanes.metier.MetierDefs.Game.CARPENTRY,
                            com.waylays.arcanes.metier.MetierDefs.Game.MEDICINE, com.waylays.arcanes.metier.MetierDefs.Game.GRIND,
                            com.waylays.arcanes.metier.MetierDefs.Game.EARTH, com.waylays.arcanes.metier.MetierDefs.Game.STIR,
                            com.waylays.arcanes.metier.MetierDefs.Game.HEAT, com.waylays.arcanes.metier.MetierDefs.Game.CUT,
                            com.waylays.arcanes.metier.MetierDefs.Game.MIX, com.waylays.arcanes.metier.MetierDefs.Game.PLATE,
                            com.waylays.arcanes.metier.MetierDefs.Game.PEONY, com.waylays.arcanes.metier.MetierDefs.Game.SEW,
                            com.waylays.arcanes.metier.MetierDefs.Game.BANDAGE, com.waylays.arcanes.metier.MetierDefs.Game.MORTAR,
                            com.waylays.arcanes.metier.MetierDefs.Game.DOSE, com.waylays.arcanes.metier.MetierDefs.Game.FIRE};
                    int index = metierTrial;
                    if (index >= others.length) {
                        // Last, a station's recipe list (built here: no station block is right-clicked)
                        if (index == others.length) {
                            List<net.minecraft.world.item.ItemStack> in = List.of(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_NUGGET, 8),
                                    new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TORCH));
                            mc.setScreen(new com.waylays.arcanes.client.metier.StationScreen(new com.waylays.arcanes.metier.MetierNet.Station("artisanat",
                                    mc.player.blockPosition(), "Artisanat", com.waylays.arcanes.metier.MetierDefs.Game.ASSEMBLY.ordinal(),
                                    new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CRAFTING_TABLE), List.of(
                                    new com.waylays.arcanes.metier.MetierNet.RecipeView("Lanterne", in, List.of(true, false),
                                            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LANTERN),
                                            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LANTERN, 2), 1, 0, ""),
                                    new com.waylays.arcanes.metier.MetierNet.RecipeView("Coffre", List.of(new net.minecraft.world.item.ItemStack(
                                            net.minecraft.world.item.Items.OAK_PLANKS, 8)), List.of(true),
                                            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CHEST),
                                            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CHEST), .8, 0, "Rangement"),
                                    new com.waylays.arcanes.metier.MetierNet.RecipeView("Tonneau", List.of(new net.minecraft.world.item.ItemStack(
                                            net.minecraft.world.item.Items.OAK_PLANKS, 6)), List.of(true),
                                            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BARREL),
                                            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BARREL), 1, 0, "Rangement")), 0,
                                    List.of("Rangement"))));
                            metierTick = ticks;
                            metierTrial++;
                            return false;
                        }
                        if (ticks - metierTick < 20) {
                            return false;
                        }
                        if (shots) {
                            screenshot(mc, "metier_station");
                        }
                        mc.setScreen(null);
                        metierStep = 10;
                        return true;
                    }
                    if (metierStep == 7) {
                        net.minecraft.world.item.ItemStack[] subjects = {new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TORCHFLOWER),
                                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LANTERN),
                                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD),
                                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.POTION),
                                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.OAK_DOOR),
                                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLDEN_APPLE),
                                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_AXE),
                                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CLAY_BALL),
                                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.MUSHROOM_STEW),
                                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BEETROOT_SOUP),
                                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.MELON_SLICE),
                                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CAKE),
                                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.RABBIT_STEW),
                                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.PEONY),
                                new net.minecraft.world.item.ItemStack(com.waylays.arcanes.registry.ModItems.NEEDLE.get()),
                                new net.minecraft.world.item.ItemStack(com.waylays.arcanes.registry.ModItems.BANDAGE.get()),
                                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BLAZE_POWDER),
                                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.POTION),
                                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CAMPFIRE)};
                        // The three new dishes with ingredients of their own: a carrot and a melon to cut, a cake's to mix, a plate's to dress
                        List<net.minecraft.world.item.ItemStack> inputs = index == 10 ? List.of(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CARROT),
                                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.MELON)) : index == 3 ? List.of(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GLISTERING_MELON_SLICE)) : index == 16 ? List.of(
                                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BLAZE_ROD),
                                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BONE)) : index == 17 ? List.of(
                                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHER_WART),
                                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BLAZE_POWDER),
                                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.REDSTONE)) : index == 11 ? List.of() : index == 12 ? List.of(
                                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COOKED_BEEF),
                                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BAKED_POTATO),
                                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CARROT)) : List.of(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_NUGGET, 8),
                                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TORCH));
                        mc.setScreen(com.waylays.arcanes.client.metier.MetierClient.create(others[index], null, 1, 42L + index, subjects[index],
                                net.minecraft.world.item.ItemStack.EMPTY, inputs, net.minecraft.network.chat.Component.literal("Smoke test"),
                                net.minecraft.network.chat.Component.literal(others[index].name()), .8f, .25f));
                        metierTick = ticks;
                        metierStep = 8;
                        return false;
                    }
                    if (ticks - metierTick == 68 && mc.screen instanceof com.waylays.arcanes.client.metier.MinigameScreen played) {
                        played.showPlayed();
                    }
                    if (ticks - metierTick < 80) {
                        return false;
                    }
                    if (!(mc.screen instanceof com.waylays.arcanes.client.metier.MinigameScreen)) {
                        failures.incrementAndGet();
                        ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the {} minigame's trial closed by itself", others[index]);
                    } else {
                        log("trades: the {} minigame runs", others[index]);
                        if (shots) {
                            screenshot(mc, "metier_" + others[index].name().toLowerCase(java.util.Locale.ROOT));
                        }
                    }
                    mc.setScreen(null);
                    metierTrial++;
                    metierStep = 7;
                }
            }
        } catch (Throwable t) {
            failures.incrementAndGet();
            StackTraceElement where = java.util.Arrays.stream(t.getStackTrace()).filter(f -> f.getClassName().startsWith("com.waylays.")).findFirst().orElse(null);
            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL the trades: {}{}", t, where != null ? " at " + where : "", t);
            mc.setScreen(null);
            metierStep = 10;
        }
        return metierStep > 9;
    }

    private static int metierTrial;
    private static com.waylays.arcanes.client.metier.MinigameScreen metierGame;

    /**
     * The addon's scrolls are Iron's scroll recoloured by the game (tools/scroll_assets.py): every colour of Iron's
     * scroll must be in the palette key, or some of it keeps its old colour, and every school must get its scroll.
     */
    private static void checkScrolls(Minecraft mc) {
        try {
            Set<Integer> uncovered = colours(mc, ResourceLocation.fromNamespaceAndPath("irons_spellbooks", "textures/item/scroll.png"));
            uncovered.removeAll(colours(mc, ArcanesOublies.id("textures/item/scroll_palettes/key.png")));
            if (!uncovered.isEmpty()) {
                failures.incrementAndGet();
                ArcanesOublies.LOGGER.error("[SmokeTest] FAIL Iron's scroll has colours the scroll palettes do not cover: {}",
                        uncovered.stream().map(c -> String.format("%06x", c)).toList());
            }
            TextureAtlas atlas = mc.getModelManager().getAtlas(InventoryMenu.BLOCK_ATLAS);
            for (var school : ModSchools.SCHOOLS.getEntries()) {
                ResourceLocation sprite = ResourceLocation.fromNamespaceAndPath("irons_spellbooks", "item/scroll_arcanes_" + school.getId().getPath());
                if (atlas.getSprite(sprite).contents().name().equals(MissingTextureAtlasSprite.getLocation())) {
                    failures.incrementAndGet();
                    ArcanesOublies.LOGGER.error("[SmokeTest] FAIL no recoloured scroll {} for the {} school", sprite, school.getId());
                }
            }
            log("scrolls checked for {} schools", ModSchools.SCHOOLS.getEntries().size());
        } catch (Throwable t) {
            failures.incrementAndGet();
            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL checking the scrolls", t);
        }
    }

    /** The opaque colours of a picture, as RGB. */
    private static Set<Integer> colours(Minecraft mc, ResourceLocation file) throws IOException {
        try (InputStream in = mc.getResourceManager().open(file); NativeImage image = NativeImage.read(in)) {
            Set<Integer> out = new HashSet<>();
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    // ABGR
                    int p = image.getPixelRGBA(x, y);
                    if (p >>> 24 != 0) {
                        out.add((p & 0xFF) << 16 | (p >> 8 & 0xFF) << 8 | (p >> 16 & 0xFF));
                    }
                }
            }
            return out;
        }
    }

    /** The last frame drawn, halved and logged as base64 JPEG lines (a picture never fails the run). */
    private static void screenshot(Minecraft mc, String name) {
        screenshot(mc, name, false);
    }

    /** For the other parts of the client test: the last frame photographed if {@code what} is in {@code arcanes.shots}. */
    /** For the creatures' tour. */
    static void picture(Minecraft mc, String name) {
        screenshot(mc, name);
    }

    static void look(Minecraft mc, float yaw, float pitch) {
        aim(mc, yaw, pitch);
    }

    static int frames() {
        return frames;
    }

    static void shot(Minecraft mc, String what, String name) {
        if (SHOTS.contains(what)) {
            screenshot(mc, name);
        }
    }

    /**
     * The last frame drawn logged as base64 JPEG lines: halved, or with {@code player} only the middle of it, where the
     * player stands seen from the third-person camera, at full size.
     */
    private static void screenshot(Minecraft mc, String name, boolean player) {
        try (NativeImage shot = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            int f = player ? 1 : Math.max(1, shot.getWidth() / SHOT_WIDTH);
            int x0 = player ? shot.getWidth() * 5 / 16 : 0;
            int y0 = player ? shot.getHeight() * 11 / 36 : 0;
            int w = player ? shot.getWidth() * 3 / 8 : shot.getWidth() / f;
            int h = player ? Math.min(shot.getHeight() - y0, shot.getHeight() * 2 / 3) : shot.getHeight() / f;
            BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int r = 0, g = 0, b = 0;
                    for (int dy = 0; dy < f; dy++) {
                        for (int dx = 0; dx < f; dx++) {
                            // ABGR
                            int p = shot.getPixelRGBA(x0 + x * f + dx, y0 + y * f + dy);
                            r += p & 0xFF;
                            g += p >> 8 & 0xFF;
                            b += p >> 16 & 0xFF;
                        }
                    }
                    int n = f * f;
                    out.setRGB(x, y, r / n << 16 | g / n << 8 | b / n);
                }
            }
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            ImageIO.write(out, "jpg", bytes);
            String data = Base64.getEncoder().encodeToString(bytes.toByteArray());
            int parts = (data.length() + SHOT_CHUNK - 1) / SHOT_CHUNK;
            for (int i = 0; i < parts; i++) {
                ArcanesOublies.LOGGER.info("[SmokeShot] {} {}/{} {}", name, i + 1, parts,
                        data.substring(i * SHOT_CHUNK, Math.min(data.length(), (i + 1) * SHOT_CHUNK)));
            }
        } catch (Throwable t) {
            ArcanesOublies.LOGGER.warn("[SmokeTest] could not photograph {}", name, t);
        }
    }

    /** Casts the last summoning spell again through Iron's real cast path, as a second click would. */
    private static void recastOnServer(IntegratedServer server, java.util.UUID id) {
        AbstractSpell spell = toRecast;
        toRecast = null;
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (spell == null || player == null) {
            return;
        }
        try {
            ServerLevel level = player.serverLevel();
            MagicData magicData = MagicData.getPlayerMagicData(player);
            boolean open = magicData.getPlayerRecasts().hasRecastForSpell(spell.getSpellId());
            int around = SummoningSpell.summonsOf(level, id, spell).size();
            if (!open || around == 0) {
                failures.incrementAndGet();
                ArcanesOublies.LOGGER.error("[SmokeTest] FAIL {}: nothing to send away (recast open: {}, summons: {})", spell.getSpellId(), open, around);
                return;
            }
            spell.castSpell(level, SPELL_LEVEL, player, CastSource.COMMAND, true);
            if (!SummoningSpell.summonsOf(level, id, spell).isEmpty() || magicData.getPlayerRecasts().hasRecastForSpell(spell.getSpellId())) {
                failures.incrementAndGet();
                ArcanesOublies.LOGGER.error("[SmokeTest] FAIL {}: casting again did not send the summons away", spell.getSpellId());
            } else {
                log("recast {}: summons sent away", spell.getSpellId());
            }
        } catch (Throwable t) {
            failures.incrementAndGet();
            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL recasting {}", spell.getSpellId(), t);
        }
    }

    private static void finish(Minecraft mc) {
        stage = Stage.DONE;
        JerkMeter.report();
        // Every body animation the fighting moves use must have loaded (a missing one would leave the move unanimated)
        for (var animation : PhysicalAnimations.ALL) {
            animation.getForPlayer().ifPresent(id -> {
                if (PlayerAnimationRegistry.getAnimation(id) == null) {
                    failures.incrementAndGet();
                    ArcanesOublies.LOGGER.error("[SmokeTest] FAIL animation {} did not load", id);
                }
            });
        }
        for (var gesture : com.waylays.arcanes.spells.Gesture.values()) {
            for (var animation : List.of(gesture.charge(), gesture.release())) {
                animation.getForPlayer().ifPresent(id -> {
                    if (PlayerAnimationRegistry.getAnimation(id) == null) {
                        failures.incrementAndGet();
                        ArcanesOublies.LOGGER.error("[SmokeTest] FAIL gesture {} did not load", id);
                    }
                });
            }
        }
        if (failures.get() == 0) {
            log(EPIC_FIGHT ? "PASS: every Epic Fight turn was shown and drawn without a crash"
                    : "PASS: every spell was cast and rendered without a crash");
        } else {
            ArcanesOublies.LOGGER.error("[SmokeTest] FAIL {} problem(s), see above", failures.get());
        }
        mc.stop();
    }
}
