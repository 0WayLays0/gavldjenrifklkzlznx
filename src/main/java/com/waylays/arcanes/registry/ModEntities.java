package com.waylays.arcanes.registry;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.book.AegisPages;
import com.waylays.arcanes.entity.book.BookmarkMarker;
import com.waylays.arcanes.entity.book.ChapterRune;
import com.waylays.arcanes.entity.book.FinalChapter;
import com.waylays.arcanes.entity.book.FlyingGrimoire;
import com.waylays.arcanes.entity.book.FlyingStack;
import com.waylays.arcanes.entity.book.GrimoireBolt;
import com.waylays.arcanes.entity.book.InkHands;
import com.waylays.arcanes.entity.book.InkWave;
import com.waylays.arcanes.entity.book.OrigamiDragon;
import com.waylays.arcanes.entity.book.PageStorm;
import com.waylays.arcanes.entity.book.PaperCrane;
import com.waylays.arcanes.entity.book.PaperTempest;
import com.waylays.arcanes.entity.book.QuillStroke;
import com.waylays.arcanes.entity.book.RazorPage;
import com.waylays.arcanes.entity.book.RewriteAura;
import com.waylays.arcanes.entity.book.SilenceSeal;
import com.waylays.arcanes.entity.book.TomeOfJudgment;
import com.waylays.arcanes.entity.book.WordOfPower;
import com.waylays.arcanes.entity.errethys.ManaCamel;
import com.waylays.arcanes.entity.errethys.ManaWolf;
import com.waylays.arcanes.entity.errethys.ManaKangaroo;
import com.waylays.arcanes.entity.errethys.ManaFox;
import com.waylays.arcanes.entity.errethys.ManaSalamander;
import com.waylays.arcanes.entity.errethys.ManaScarab;
import com.waylays.arcanes.entity.errethys.ManaTiger;
import com.waylays.arcanes.entity.errethys.ManaRaccoon;
import com.waylays.arcanes.entity.errethys.ManaDove;
import com.waylays.arcanes.entity.errethys.ManaGoat;
import com.waylays.arcanes.entity.errethys.ManaGorilla;
import com.waylays.arcanes.entity.errethys.ManaSheep;
import com.waylays.arcanes.entity.errethys.ManaFalcon;
import com.waylays.arcanes.entity.errethys.ManaButterfly;
import com.waylays.arcanes.entity.errethys.ManaCrow;
import com.waylays.arcanes.entity.errethys.ManaRat;
import com.waylays.arcanes.entity.errethys.ManaPiranha;
import com.waylays.arcanes.entity.errethys.ManaSerpent;
import com.waylays.arcanes.entity.explosion.BlastEffect;
import com.waylays.arcanes.entity.explosion.CataclysmCore;
import com.waylays.arcanes.entity.explosion.ChainDetonation;
import com.waylays.arcanes.entity.explosion.ClusterBomblet;
import com.waylays.arcanes.entity.explosion.ClusterShell;
import com.waylays.arcanes.entity.explosion.DetonationWave;
import com.waylays.arcanes.entity.explosion.ExplosiveOrb;
import com.waylays.arcanes.entity.explosion.ImplosionCore;
import com.waylays.arcanes.entity.explosion.RuinSigil;
import com.waylays.arcanes.entity.explosion.ShieldBubble;
import com.waylays.arcanes.entity.glyph.GlyphSign;
import com.waylays.arcanes.entity.glyph.GlyphBolt;
import com.waylays.arcanes.entity.glyph.GlyphWave;
import com.waylays.arcanes.entity.glyph.GlyphArc;
import com.waylays.arcanes.entity.glyph.GlyphMarkVisual;
import com.waylays.arcanes.entity.glyph.GlyphZone;
import com.waylays.arcanes.entity.glyph.GlyphSeal;
import com.waylays.arcanes.entity.glyph.GlyphStorm;
import com.waylays.arcanes.entity.token.TokenAegis;
import com.waylays.arcanes.entity.token.TokenBolt;
import com.waylays.arcanes.entity.token.TokenFlip;
import com.waylays.arcanes.entity.token.TokenHand;
import com.waylays.arcanes.entity.token.TokenMarker;
import com.waylays.arcanes.entity.token.TokenMine;
import com.waylays.arcanes.entity.token.TokenMote;
import com.waylays.arcanes.entity.token.TokenStorm;
import com.waylays.arcanes.entity.token.TokenWave;
import com.waylays.arcanes.entity.verdigris.AncientBell;
import com.waylays.arcanes.entity.verdigris.AncientPillar;
import com.waylays.arcanes.entity.verdigris.CopperSpikes;
import com.waylays.arcanes.entity.verdigris.RustBolt;
import com.waylays.arcanes.entity.verdigris.SporePatch;
import com.waylays.arcanes.entity.verdigris.SunkenTemple;
import com.waylays.arcanes.entity.verdigris.ToppleWall;
import com.waylays.arcanes.entity.verdigris.VineSnare;
import com.waylays.arcanes.entity.ritual.AmethystBridge;
import com.waylays.arcanes.entity.wind.GustBlade;
import com.waylays.arcanes.entity.wind.GaleBurst;
import com.waylays.arcanes.entity.wind.UpdraftGust;
import com.waylays.arcanes.entity.wind.WindWard;
import com.waylays.arcanes.entity.wind.Cyclone;
import com.waylays.arcanes.entity.wind.VacuumSphere;
import com.waylays.arcanes.entity.wind.WindWall;
import com.waylays.arcanes.entity.wind.BladeStorm;
import com.waylays.arcanes.entity.wind.Skyfall;
import com.waylays.arcanes.entity.wind.Hurricane;
import com.waylays.arcanes.entity.lotus.LotusScene;
import com.waylays.arcanes.entity.ritual.Meteor;
import com.waylays.arcanes.entity.ritual.RitualDome;
import com.waylays.arcanes.entity.ritual.RitualPortal;
import com.waylays.arcanes.entity.ritual.StoneColossus;
import com.waylays.arcanes.entity.ritual.StormCloud;
import com.waylays.arcanes.entity.gem.GemSigil;
import com.waylays.arcanes.entity.gem.GemShatter;
import com.waylays.arcanes.entity.gem.RubyRay;
import com.waylays.arcanes.entity.gem.RubyHeart;
import com.waylays.arcanes.entity.gem.GemShard;
import com.waylays.arcanes.entity.gem.DiamondPrism;
import com.waylays.arcanes.entity.gem.DiamondShell;
import com.waylays.arcanes.entity.gem.AmethystResonance;
import com.waylays.arcanes.entity.gem.AmethystGeode;
import com.waylays.arcanes.entity.gem.EmeraldBloom;
import com.waylays.arcanes.entity.gem.GemCrown;
import com.waylays.arcanes.entity.cosmos.AsteroidBelt;
import com.waylays.arcanes.entity.cosmos.BlackHole;
import com.waylays.arcanes.entity.cosmos.CaptivePlanet;
import com.waylays.arcanes.entity.cosmos.CometCrater;
import com.waylays.arcanes.entity.cosmos.PocketMoon;
import com.waylays.arcanes.entity.cosmos.PrunedRemains;
import com.waylays.arcanes.entity.cosmos.ResetCharge;
import com.waylays.arcanes.entity.cosmos.RiddenComet;
import com.waylays.arcanes.entity.cosmos.StarLion;
import com.waylays.arcanes.entity.cosmos.TemporalEcho;
import com.waylays.arcanes.entity.cosmos.TimeLoop;
import com.waylays.arcanes.entity.cosmos.ZeroGravityField;
import com.waylays.arcanes.entity.bone.BoneLance;
import com.waylays.arcanes.entity.bone.GiantSpike;
import com.waylays.arcanes.entity.bone.HowlingSkull;
import com.waylays.arcanes.entity.bone.BoneNova;
import com.waylays.arcanes.entity.bone.BoneTempest;
import com.waylays.arcanes.entity.bone.SpikeField;
import com.waylays.arcanes.entity.bone.SpineWhip;
import com.waylays.arcanes.entity.bone.BoneWard;
import com.waylays.arcanes.entity.bone.RibCage;
import com.waylays.arcanes.entity.bone.Grasp;
import com.waylays.arcanes.entity.wood.FlyingLog;
import com.waylays.arcanes.entity.wood.RootSnare;
import com.waylays.arcanes.entity.wood.BrambleHedge;
import com.waylays.arcanes.entity.wood.VineLash;
import com.waylays.arcanes.entity.wood.RingSaw;
import com.waylays.arcanes.entity.wood.SplinterStorm;
import com.waylays.arcanes.entity.wood.AmberPrison;
import com.waylays.arcanes.entity.wood.SeedPod;
import com.waylays.arcanes.entity.wood.WorldTree;
import com.waylays.arcanes.entity.wood.WoodGuardian;
import com.waylays.arcanes.entity.water.SplashCrown;
import com.waylays.arcanes.entity.water.TideLance;
import com.waylays.arcanes.entity.water.WaterJet;
import com.waylays.arcanes.entity.water.Geyser;
import com.waylays.arcanes.entity.water.WaterBubble;
import com.waylays.arcanes.entity.water.RainCloud;
import com.waylays.arcanes.entity.water.Maelstrom;
import com.waylays.arcanes.entity.water.Jellyfish;
import com.waylays.arcanes.entity.water.Typhoon;
import com.waylays.arcanes.entity.water.TidalWave;
import com.waylays.arcanes.entity.water.AbyssalDome;
import com.waylays.arcanes.entity.fire.FireBurst;
import com.waylays.arcanes.entity.fire.EmberBolt;
import com.waylays.arcanes.entity.fire.StellarBreath;
import com.waylays.arcanes.entity.fire.Corona;
import com.waylays.arcanes.entity.fire.FirePillar;
import com.waylays.arcanes.entity.fire.Wisp;
import com.waylays.arcanes.entity.fire.FlameCrescent;
import com.waylays.arcanes.entity.fire.SearingBrand;
import com.waylays.arcanes.entity.fire.Phoenix;
import com.waylays.arcanes.entity.fire.Supernova;
import com.waylays.arcanes.entity.fire.StellarPyre;
import com.waylays.arcanes.entity.wall.BrickBolt;
import com.waylays.arcanes.entity.wall.BrickQuake;
import com.waylays.arcanes.entity.wall.BrickStorm;
import com.waylays.arcanes.ritual.RitualCircle;
import com.waylays.arcanes.entity.wall.Citadel;
import com.waylays.arcanes.entity.wall.Keep;
import com.waylays.arcanes.entity.wall.Rampart;
import com.waylays.arcanes.entity.wall.Siege;
import com.waylays.arcanes.entity.wall.WallImpact;
import com.waylays.arcanes.entity.wall.WallPiece;
import com.waylays.arcanes.entity.wall.WallSigil;
import com.waylays.arcanes.entity.gold.AurumBladeEntity;
import com.waylays.arcanes.entity.gold.EldoradoSun;
import com.waylays.arcanes.entity.gold.GildedChainsEntity;
import com.waylays.arcanes.entity.gold.GoldBoltProjectile;
import com.waylays.arcanes.entity.gold.GoldCoins;
import com.waylays.arcanes.entity.gold.GoldSigil;
import com.waylays.arcanes.entity.gold.GoldSpikeEntity;
import com.waylays.arcanes.entity.gold.GoldenSentinel;
import com.waylays.arcanes.entity.gold.GoldfallIngot;
import com.waylays.arcanes.entity.gold.MoltenGoldBlob;
import com.waylays.arcanes.entity.gold.MoltenPool;
import com.waylays.arcanes.entity.physical.Missile;
import com.waylays.arcanes.entity.physical.StrikeTrail;
import com.waylays.arcanes.entity.rune.EdgeGlyphs;
import com.waylays.arcanes.entity.rune.ElderCircle;
import com.waylays.arcanes.entity.rune.PetrifyBind;
import com.waylays.arcanes.entity.rune.RuneBulwark;
import com.waylays.arcanes.entity.rune.RuneShard;
import com.waylays.arcanes.entity.rune.RuneSigil;
import com.waylays.arcanes.entity.rune.Runestone;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ArcanesOublies.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<GoldSigil>> GOLD_SIGIL = register("gold_sigil",
            EntityType.Builder.<GoldSigil>of(GoldSigil::new, MobCategory.MISC).sized(.5f, .1f).clientTrackingRange(10).updateInterval(40).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<GoldCoins>> GOLD_COINS = register("gold_coins",
            EntityType.Builder.<GoldCoins>of(GoldCoins::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(8).updateInterval(40).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<GoldBoltProjectile>> GOLD_BOLT = register("gold_bolt",
            EntityType.Builder.<GoldBoltProjectile>of(GoldBoltProjectile::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(64).updateInterval(1));

    public static final DeferredHolder<EntityType<?>, EntityType<GildedChainsEntity>> GILDED_CHAINS = register("gilded_chains",
            EntityType.Builder.<GildedChainsEntity>of(GildedChainsEntity::new, MobCategory.MISC).sized(1f, .5f).clientTrackingRange(64));

    public static final DeferredHolder<EntityType<?>, EntityType<GoldfallIngot>> GOLDFALL_INGOT = register("goldfall_ingot",
            EntityType.Builder.<GoldfallIngot>of(GoldfallIngot::new, MobCategory.MISC).sized(.9f, .9f).clientTrackingRange(96).updateInterval(1));

    public static final DeferredHolder<EntityType<?>, EntityType<GoldSpikeEntity>> GOLD_SPIKE = register("gold_spike",
            EntityType.Builder.<GoldSpikeEntity>of(GoldSpikeEntity::new, MobCategory.MISC).sized(1f, 1.8f).clientTrackingRange(64));

    public static final DeferredHolder<EntityType<?>, EntityType<AurumBladeEntity>> AURUM_BLADE = register("aurum_blade",
            EntityType.Builder.<AurumBladeEntity>of(AurumBladeEntity::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(96));

    public static final DeferredHolder<EntityType<?>, EntityType<MoltenGoldBlob>> MOLTEN_GOLD_BLOB = register("molten_gold_blob",
            EntityType.Builder.<MoltenGoldBlob>of(MoltenGoldBlob::new, MobCategory.MISC).sized(.3f, .3f).clientTrackingRange(64).updateInterval(1));

    public static final DeferredHolder<EntityType<?>, EntityType<MoltenPool>> MOLTEN_POOL = register("molten_pool",
            EntityType.Builder.<MoltenPool>of(MoltenPool::new, MobCategory.MISC).sized(2.4f, .2f).clientTrackingRange(64));

    public static final DeferredHolder<EntityType<?>, EntityType<GoldenSentinel>> GOLDEN_SENTINEL = register("golden_sentinel",
            EntityType.Builder.<GoldenSentinel>of(GoldenSentinel::new, MobCategory.MISC).sized(.6f, 1.95f).clientTrackingRange(64));

    public static final DeferredHolder<EntityType<?>, EntityType<EldoradoSun>> ELDORADO_SUN = register("eldorado_sun",
            EntityType.Builder.<EldoradoSun>of(EldoradoSun::new, MobCategory.MISC).sized(1.5f, 1.5f).clientTrackingRange(128).fireImmune());

    // Explosion school
    public static final DeferredHolder<EntityType<?>, EntityType<BlastEffect>> BLAST_EFFECT = register("blast_effect",
            EntityType.Builder.<BlastEffect>of(BlastEffect::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(160).fireImmune());

    public static final DeferredHolder<EntityType<?>, EntityType<ExplosiveOrb>> EXPLOSIVE_ORB = register("explosive_orb",
            EntityType.Builder.<ExplosiveOrb>of(ExplosiveOrb::new, MobCategory.MISC).sized(.6f, .6f).clientTrackingRange(64).updateInterval(1));

    public static final DeferredHolder<EntityType<?>, EntityType<ChainDetonation>> CHAIN_DETONATION = register("chain_detonation",
            EntityType.Builder.<ChainDetonation>of(ChainDetonation::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(64));

    public static final DeferredHolder<EntityType<?>, EntityType<RuinSigil>> RUIN_SIGIL = register("ruin_sigil",
            EntityType.Builder.<RuinSigil>of(RuinSigil::new, MobCategory.MISC).sized(1.6f, .2f).clientTrackingRange(64));

    public static final DeferredHolder<EntityType<?>, EntityType<DetonationWave>> DETONATION_WAVE = register("detonation_wave",
            EntityType.Builder.<DetonationWave>of(DetonationWave::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(64));

    public static final DeferredHolder<EntityType<?>, EntityType<ImplosionCore>> IMPLOSION_CORE = register("implosion_core",
            EntityType.Builder.<ImplosionCore>of(ImplosionCore::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(96).fireImmune());

    public static final DeferredHolder<EntityType<?>, EntityType<ClusterShell>> CLUSTER_SHELL = register("cluster_shell",
            EntityType.Builder.<ClusterShell>of(ClusterShell::new, MobCategory.MISC).sized(.8f, .8f).clientTrackingRange(96).updateInterval(1));

    public static final DeferredHolder<EntityType<?>, EntityType<ClusterBomblet>> CLUSTER_BOMBLET = register("cluster_bomblet",
            EntityType.Builder.<ClusterBomblet>of(ClusterBomblet::new, MobCategory.MISC).sized(.35f, .35f).clientTrackingRange(96).updateInterval(1));

    public static final DeferredHolder<EntityType<?>, EntityType<ShieldBubble>> SHIELD_BUBBLE = register("shield_bubble",
            EntityType.Builder.<ShieldBubble>of(ShieldBubble::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(64));

    public static final DeferredHolder<EntityType<?>, EntityType<CataclysmCore>> CATACLYSM_CORE = register("cataclysm_core",
            EntityType.Builder.<CataclysmCore>of(CataclysmCore::new, MobCategory.MISC).sized(2f, 2f).clientTrackingRange(160).fireImmune());

    // Book school
    public static final DeferredHolder<EntityType<?>, EntityType<PageStorm>> PAGE_STORM = register("page_storm",
            EntityType.Builder.<PageStorm>of(PageStorm::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(64));

    public static final DeferredHolder<EntityType<?>, EntityType<InkWave>> INK_WAVE = register("ink_wave",
            EntityType.Builder.<InkWave>of(InkWave::new, MobCategory.MISC).sized(.5f, .2f).clientTrackingRange(64));

    public static final DeferredHolder<EntityType<?>, EntityType<InkHands>> INK_HANDS = register("ink_hands",
            EntityType.Builder.<InkHands>of(InkHands::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(64));

    public static final DeferredHolder<EntityType<?>, EntityType<FinalChapter>> FINAL_CHAPTER = register("final_chapter",
            EntityType.Builder.<FinalChapter>of(FinalChapter::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(160).fireImmune());

    public static final DeferredHolder<EntityType<?>, EntityType<ChapterRune>> CHAPTER_RUNE = register("chapter_rune",
            EntityType.Builder.<ChapterRune>of(ChapterRune::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(96));

    public static final DeferredHolder<EntityType<?>, EntityType<RazorPage>> RAZOR_PAGE = register("razor_page",
            EntityType.Builder.<RazorPage>of(RazorPage::new, MobCategory.MISC).sized(.4f, .4f).clientTrackingRange(64).updateInterval(1));

    public static final DeferredHolder<EntityType<?>, EntityType<TomeOfJudgment>> TOME_OF_JUDGMENT = register("tome_of_judgment",
            EntityType.Builder.<TomeOfJudgment>of(TomeOfJudgment::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(128).fireImmune());

    public static final DeferredHolder<EntityType<?>, EntityType<BookmarkMarker>> BOOKMARK_MARKER = register("bookmark_marker",
            EntityType.Builder.<BookmarkMarker>of(BookmarkMarker::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(64));

    public static final DeferredHolder<EntityType<?>, EntityType<SilenceSeal>> SILENCE_SEAL = register("silence_seal",
            EntityType.Builder.<SilenceSeal>of(SilenceSeal::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(64).updateInterval(1));

    public static final DeferredHolder<EntityType<?>, EntityType<FlyingGrimoire>> FLYING_GRIMOIRE = register("flying_grimoire",
            EntityType.Builder.<FlyingGrimoire>of(FlyingGrimoire::new, MobCategory.MISC).sized(.6f, .5f).clientTrackingRange(64));

    public static final DeferredHolder<EntityType<?>, EntityType<GrimoireBolt>> GRIMOIRE_BOLT = register("grimoire_bolt",
            EntityType.Builder.<GrimoireBolt>of(GrimoireBolt::new, MobCategory.MISC).sized(.3f, .3f).clientTrackingRange(64).updateInterval(1));

    public static final DeferredHolder<EntityType<?>, EntityType<WordOfPower>> WORD_OF_POWER = register("word_of_power",
            EntityType.Builder.<WordOfPower>of(WordOfPower::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(64).fireImmune());

    public static final DeferredHolder<EntityType<?>, EntityType<RewriteAura>> REWRITE_AURA = register("rewrite_aura",
            EntityType.Builder.<RewriteAura>of(RewriteAura::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(64).updateInterval(1));

    public static final DeferredHolder<EntityType<?>, EntityType<PaperCrane>> PAPER_CRANE = register("paper_crane",
            EntityType.Builder.<PaperCrane>of(PaperCrane::new, MobCategory.MISC).sized(.4f, .4f).clientTrackingRange(64).updateInterval(1));

    public static final DeferredHolder<EntityType<?>, EntityType<QuillStroke>> QUILL_STROKE = register("quill_stroke",
            EntityType.Builder.<QuillStroke>of(QuillStroke::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(96));

    public static final DeferredHolder<EntityType<?>, EntityType<AegisPages>> AEGIS_PAGES = register("aegis_pages",
            EntityType.Builder.<AegisPages>of(AegisPages::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(64).updateInterval(1));

    public static final DeferredHolder<EntityType<?>, EntityType<PaperTempest>> PAPER_TEMPEST = register("paper_tempest",
            EntityType.Builder.<PaperTempest>of(PaperTempest::new, MobCategory.MISC).sized(1f, 2f).clientTrackingRange(96).updateInterval(1));

    public static final DeferredHolder<EntityType<?>, EntityType<FlyingStack>> FLYING_STACK = register("flying_stack",
            EntityType.Builder.<FlyingStack>of(FlyingStack::new, MobCategory.MISC).sized(1.3f, .5f).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<OrigamiDragon>> ORIGAMI_DRAGON = register("origami_dragon",
            EntityType.Builder.<OrigamiDragon>of(OrigamiDragon::new, MobCategory.MISC).sized(1.7f, 1.6f).clientTrackingRange(16).updateInterval(1).fireImmune());

    // Errethys school
    public static final DeferredHolder<EntityType<?>, EntityType<ManaRat>> MANA_RAT = register("mana_rat",
            EntityType.Builder.<ManaRat>of(ManaRat::new, MobCategory.MISC).sized(.5f, .4f).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<ManaPiranha>> MANA_PIRANHA = register("mana_piranha",
            EntityType.Builder.<ManaPiranha>of(ManaPiranha::new, MobCategory.MISC).sized(.6f, .6f).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<ManaSerpent>> MANA_SERPENT = register("mana_serpent",
            EntityType.Builder.<ManaSerpent>of(ManaSerpent::new, MobCategory.MISC).sized(.7f, .4f).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<ManaCrow>> MANA_CROW = register("mana_crow",
            EntityType.Builder.<ManaCrow>of(ManaCrow::new, MobCategory.MISC).sized(.5f, .6f).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<ManaCamel>> MANA_DROMEDARY = register("mana_dromedary",
            EntityType.Builder.<ManaCamel>of(ManaCamel::new, MobCategory.MISC).sized(1.7f, 2.375f).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<ManaFox>> MANA_FOX = register("mana_fox",
            EntityType.Builder.<ManaFox>of(ManaFox::new, MobCategory.MISC).sized(.6f, .7f).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<ManaSalamander>> MANA_SALAMANDER = register("mana_salamander",
            EntityType.Builder.<ManaSalamander>of(ManaSalamander::new, MobCategory.MISC).sized(.7f, .5f).clientTrackingRange(10).fireImmune());

    public static final DeferredHolder<EntityType<?>, EntityType<ManaWolf>> MANA_WOLF = register("mana_wolf",
            EntityType.Builder.<ManaWolf>of(ManaWolf::new, MobCategory.MISC).sized(.7f, .95f).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<ManaButterfly>> MANA_BUTTERFLY = register("mana_butterfly",
            EntityType.Builder.<ManaButterfly>of(ManaButterfly::new, MobCategory.MISC).sized(.5f, .4f).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<ManaKangaroo>> MANA_KANGAROO = register("mana_kangaroo",
            EntityType.Builder.<ManaKangaroo>of(ManaKangaroo::new, MobCategory.MISC).sized(.7f, 1.8f).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<ManaTiger>> MANA_TIGER = register("mana_tiger",
            EntityType.Builder.<ManaTiger>of(ManaTiger::new, MobCategory.MISC).sized(1f, 1.2f).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<ManaScarab>> MANA_SCARAB = register("mana_scarab",
            EntityType.Builder.<ManaScarab>of(ManaScarab::new, MobCategory.MISC).sized(.45f, .32f).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<ManaRaccoon>> MANA_RACCOON = register("mana_raccoon",
            EntityType.Builder.<ManaRaccoon>of(ManaRaccoon::new, MobCategory.MISC).sized(.6f, .75f).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<ManaDove>> MANA_DOVE = register("mana_dove",
            EntityType.Builder.<ManaDove>of(ManaDove::new, MobCategory.MISC).sized(.45f, .5f).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<ManaGoat>> MANA_GOAT = register("mana_goat",
            EntityType.Builder.<ManaGoat>of(ManaGoat::new, MobCategory.MISC).sized(.9f, 1.4f).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<ManaGorilla>> MANA_GORILLA = register("mana_gorilla",
            EntityType.Builder.<ManaGorilla>of(ManaGorilla::new, MobCategory.MISC).sized(1.4f, 1.85f).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<ManaSheep>> MANA_SHEEP = register("mana_sheep",
            EntityType.Builder.<ManaSheep>of(ManaSheep::new, MobCategory.MISC).sized(.9f, 1.15f).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<ManaFalcon>> MANA_FALCON = register("mana_falcon",
            EntityType.Builder.<ManaFalcon>of(ManaFalcon::new, MobCategory.MISC).sized(1.4f, 1.1f).clientTrackingRange(10));

    // Physical Prowess
    public static final DeferredHolder<EntityType<?>, EntityType<StrikeTrail>> STRIKE_TRAIL = register("strike_trail",
            EntityType.Builder.<StrikeTrail>of(StrikeTrail::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(8).updateInterval(20));
    // Updated every tick, unlike vanilla arrows: guided arrows turn in flight
    public static final DeferredHolder<EntityType<?>, EntityType<Missile>> MISSILE = register("missile",
            EntityType.Builder.<Missile>of(Missile::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(8).updateInterval(1));

    // Rune Magic: carved runes, standing stones and the shards
    public static final DeferredHolder<EntityType<?>, EntityType<RuneSigil>> RUNE_SIGIL = register("rune_sigil",
            EntityType.Builder.<RuneSigil>of(RuneSigil::new, MobCategory.MISC).sized(1f, .2f).clientTrackingRange(10).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<Runestone>> RUNESTONE = register("runestone",
            EntityType.Builder.<Runestone>of(Runestone::new, MobCategory.MISC).sized(1f, 2.4f).clientTrackingRange(10).updateInterval(20).fireImmune());
    // Solid: as wide as it is drawn, so slabs side by side leave no gap
    public static final DeferredHolder<EntityType<?>, EntityType<RuneBulwark>> RUNE_BULWARK = register("rune_bulwark",
            EntityType.Builder.<RuneBulwark>of(RuneBulwark::new, MobCategory.MISC).sized(1.2f, 2.6f).clientTrackingRange(10).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<RuneShard>> RUNE_SHARD = register("rune_shard",
            EntityType.Builder.<RuneShard>of(RuneShard::new, MobCategory.MISC).sized(.4f, .4f).clientTrackingRange(8).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<PetrifyBind>> PETRIFY_BIND = register("petrify_bind",
            EntityType.Builder.<PetrifyBind>of(PetrifyBind::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(10).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<EdgeGlyphs>> EDGE_GLYPHS = register("edge_glyphs",
            EntityType.Builder.<EdgeGlyphs>of(EdgeGlyphs::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(8).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<ElderCircle>> ELDER_CIRCLE = register("elder_circle",
            EntityType.Builder.<ElderCircle>of(ElderCircle::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(12).updateInterval(20).fireImmune());

    // Glyph Magic: glyphs written in light, their bolts, waves and arcs, the marks and the reactions' zones
    public static final DeferredHolder<EntityType<?>, EntityType<GlyphSign>> GLYPH_SIGN = register("glyph_sign",
            EntityType.Builder.<GlyphSign>of(GlyphSign::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(10).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<GlyphBolt>> GLYPH_BOLT = register("glyph_bolt",
            EntityType.Builder.<GlyphBolt>of(GlyphBolt::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(8).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<GlyphWave>> GLYPH_WAVE = register("glyph_wave",
            EntityType.Builder.<GlyphWave>of(GlyphWave::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(10).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<GlyphArc>> GLYPH_ARC = register("glyph_arc",
            EntityType.Builder.<GlyphArc>of(GlyphArc::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(10).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<GlyphMarkVisual>> GLYPH_MARK = register("glyph_mark",
            EntityType.Builder.<GlyphMarkVisual>of(GlyphMarkVisual::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(8).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<GlyphZone>> GLYPH_ZONE = register("glyph_zone",
            EntityType.Builder.<GlyphZone>of(GlyphZone::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(10).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<GlyphSeal>> GLYPH_SEAL = register("glyph_seal",
            EntityType.Builder.<GlyphSeal>of(GlyphSeal::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(8).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<GlyphStorm>> GLYPH_STORM = register("glyph_storm",
            EntityType.Builder.<GlyphStorm>of(GlyphStorm::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(12).updateInterval(20).fireImmune());

    // Token Magic: soul tokens flung, laid, whirled and gathered into a hand
    public static final DeferredHolder<EntityType<?>, EntityType<TokenBolt>> TOKEN_BOLT = register("token_bolt",
            EntityType.Builder.<TokenBolt>of(TokenBolt::new, MobCategory.MISC).sized(.4f, .4f).clientTrackingRange(8).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<TokenMarker>> TOKEN_MARKER = register("token_marker",
            EntityType.Builder.<TokenMarker>of(TokenMarker::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(10).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<TokenMine>> TOKEN_MINE = register("token_mine",
            EntityType.Builder.<TokenMine>of(TokenMine::new, MobCategory.MISC).sized(.5f, .2f).clientTrackingRange(8).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<TokenMote>> TOKEN_MOTE = register("token_mote",
            EntityType.Builder.<TokenMote>of(TokenMote::new, MobCategory.MISC).sized(.3f, .3f).clientTrackingRange(8).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<TokenFlip>> TOKEN_FLIP = register("token_flip",
            EntityType.Builder.<TokenFlip>of(TokenFlip::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(8).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<TokenAegis>> TOKEN_AEGIS = register("token_aegis",
            EntityType.Builder.<TokenAegis>of(TokenAegis::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(8).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<TokenStorm>> TOKEN_STORM = register("token_storm",
            EntityType.Builder.<TokenStorm>of(TokenStorm::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(10).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<TokenWave>> TOKEN_WAVE = register("token_wave",
            EntityType.Builder.<TokenWave>of(TokenWave::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(10).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<TokenHand>> TOKEN_HAND = register("token_hand",
            EntityType.Builder.<TokenHand>of(TokenHand::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(12).updateInterval(1).fireImmune());

    // Moss, Copper and Rust: ancient copper risen from the ground, rust and moss
    public static final DeferredHolder<EntityType<?>, EntityType<RustBolt>> RUST_BOLT = register("rust_bolt",
            EntityType.Builder.<RustBolt>of(RustBolt::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(8).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<AncientPillar>> ANCIENT_PILLAR = register("ancient_pillar",
            EntityType.Builder.<AncientPillar>of(AncientPillar::new, MobCategory.MISC).sized(1.2f, 3.6f).clientTrackingRange(12).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<CopperSpikes>> COPPER_SPIKES = register("copper_spikes",
            EntityType.Builder.<CopperSpikes>of(CopperSpikes::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(10).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<ToppleWall>> TOPPLE_WALL = register("toppling_wall",
            EntityType.Builder.<ToppleWall>of(ToppleWall::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(10).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<AncientBell>> ANCIENT_BELL = register("ancient_bell",
            EntityType.Builder.<AncientBell>of(AncientBell::new, MobCategory.MISC).sized(2.4f, 2.4f).clientTrackingRange(12).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<VineSnare>> VINE_SNARE = register("vine_snare",
            EntityType.Builder.<VineSnare>of(VineSnare::new, MobCategory.MISC).sized(.6f, .6f).clientTrackingRange(8).updateInterval(5).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<SporePatch>> SPORE_PATCH = register("spore_patch",
            EntityType.Builder.<SporePatch>of(SporePatch::new, MobCategory.MISC).sized(1f, .2f).clientTrackingRange(8).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<SunkenTemple>> SUNKEN_TEMPLE = register("sunken_temple",
            EntityType.Builder.<SunkenTemple>of(SunkenTemple::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(14).updateInterval(20).fireImmune());

    // Wall Magic: walls and bricks of stone bricks
    public static final DeferredHolder<EntityType<?>, EntityType<BrickBolt>> BRICK_BOLT = register("brick_bolt",
            EntityType.Builder.<BrickBolt>of(BrickBolt::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(10).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<WallPiece>> WALL_PIECE = register("wall_piece",
            EntityType.Builder.<WallPiece>of(WallPiece::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(12).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<Citadel>> CITADEL = register("citadel",
            EntityType.Builder.<Citadel>of(Citadel::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(16).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<GemSigil>> GEM_SIGIL = register("gem_sigil",
            EntityType.Builder.<GemSigil>of(GemSigil::new, MobCategory.MISC).sized(.5f, .1f).clientTrackingRange(10).updateInterval(40).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<GemShatter>> GEM_SHATTER = register("gem_shatter",
            EntityType.Builder.<GemShatter>of(GemShatter::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(10).updateInterval(40).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<RubyRay>> RUBY_RAY = register("ruby_ray",
            EntityType.Builder.<RubyRay>of(RubyRay::new, MobCategory.MISC).sized(.4f, .4f).clientTrackingRange(12).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<RubyHeart>> RUBY_HEART = register("ruby_heart",
            EntityType.Builder.<RubyHeart>of(RubyHeart::new, MobCategory.MISC).sized(.4f, .4f).clientTrackingRange(10).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<GemShard>> GEM_SHARD = register("gem_shard",
            EntityType.Builder.<GemShard>of(GemShard::new, MobCategory.MISC).sized(.3f, .3f).clientTrackingRange(10).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<DiamondPrism>> DIAMOND_PRISM = register("diamond_prism",
            EntityType.Builder.<DiamondPrism>of(DiamondPrism::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(12).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<DiamondShell>> DIAMOND_SHELL = register("diamond_shell",
            EntityType.Builder.<DiamondShell>of(DiamondShell::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(10).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<AmethystResonance>> AMETHYST_RESONANCE = register("amethyst_resonance",
            EntityType.Builder.<AmethystResonance>of(AmethystResonance::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(12).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<AmethystGeode>> AMETHYST_GEODE = register("amethyst_geode",
            EntityType.Builder.<AmethystGeode>of(AmethystGeode::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(10).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<EmeraldBloom>> EMERALD_BLOOM = register("emerald_bloom",
            EntityType.Builder.<EmeraldBloom>of(EmeraldBloom::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(10).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<GemCrown>> GEM_CROWN = register("gem_crown",
            EntityType.Builder.<GemCrown>of(GemCrown::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(16).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<Rampart>> RAMPART = register("rampart",
            EntityType.Builder.<Rampart>of(Rampart::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(16).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<BrickStorm>> BRICK_STORM = register("brick_storm",
            EntityType.Builder.<BrickStorm>of(BrickStorm::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(12).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<WallSigil>> WALL_SIGIL = register("wall_sigil",
            EntityType.Builder.<WallSigil>of(WallSigil::new, MobCategory.MISC).sized(.5f, .1f).clientTrackingRange(10).updateInterval(40).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<WallImpact>> WALL_IMPACT = register("wall_impact",
            EntityType.Builder.<WallImpact>of(WallImpact::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(10).updateInterval(40).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<Keep>> KEEP = register("closing_keep",
            EntityType.Builder.<Keep>of(Keep::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(10).updateInterval(40).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<BrickQuake>> BRICK_QUAKE = register("brick_quake",
            EntityType.Builder.<BrickQuake>of(BrickQuake::new, MobCategory.MISC).sized(1f, .5f).clientTrackingRange(12).updateInterval(40).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<Siege>> SIEGE = register("siege",
            EntityType.Builder.<Siege>of(Siege::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(10).updateInterval(40).fireImmune());

    // Bone Magic
    public static final DeferredHolder<EntityType<?>, EntityType<BoneLance>> BONE_LANCE = register("bone_lance",
            EntityType.Builder.<BoneLance>of(BoneLance::new, MobCategory.MISC).sized(.4f, .4f).clientTrackingRange(10).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<SpikeField>> SPIKE_FIELD = register("bone_spikes",
            EntityType.Builder.<SpikeField>of(SpikeField::new, MobCategory.MISC).sized(1f, .5f).clientTrackingRange(12).updateInterval(40).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<SpineWhip>> SPINE_WHIP = register("spine_whip",
            EntityType.Builder.<SpineWhip>of(SpineWhip::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(10).updateInterval(40).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<BoneWard>> BONE_WARD = register("bone_ward",
            EntityType.Builder.<BoneWard>of(BoneWard::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(10).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<RibCage>> RIB_CAGE = register("rib_cage",
            EntityType.Builder.<RibCage>of(RibCage::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(10).updateInterval(40).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<Grasp>> GRASP = register("skeletal_grasp",
            EntityType.Builder.<Grasp>of(Grasp::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(12).updateInterval(40).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<GiantSpike>> GIANT_SPIKE = register("colossal_spike",
            EntityType.Builder.<GiantSpike>of(GiantSpike::new, MobCategory.MISC).sized(2f, 2f).clientTrackingRange(14).updateInterval(40).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<HowlingSkull>> HOWLING_SKULL = register("howling_skull",
            EntityType.Builder.<HowlingSkull>of(HowlingSkull::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(10).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<BoneNova>> BONE_NOVA = register("bone_nova",
            EntityType.Builder.<BoneNova>of(BoneNova::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(10).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<BoneTempest>> BONE_TEMPEST = register("bone_tempest",
            EntityType.Builder.<BoneTempest>of(BoneTempest::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(10).updateInterval(1).fireImmune());

    // Wood Magic
    public static final DeferredHolder<EntityType<?>, EntityType<FlyingLog>> FLYING_LOG = register("log_hurl",
            EntityType.Builder.<FlyingLog>of(FlyingLog::new, MobCategory.MISC).sized(.9f, .9f).clientTrackingRange(10).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<RootSnare>> ROOT_SNARE = register("grasping_roots",
            EntityType.Builder.<RootSnare>of(RootSnare::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(10).updateInterval(40).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<BrambleHedge>> BRAMBLE_HEDGE = register("bramble_hedge",
            EntityType.Builder.<BrambleHedge>of(BrambleHedge::new, MobCategory.MISC).sized(1f, .5f).clientTrackingRange(12).updateInterval(40).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<VineLash>> VINE_LASH = register("vine_lash",
            EntityType.Builder.<VineLash>of(VineLash::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(10).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<RingSaw>> RING_SAW = register("ring_saw",
            EntityType.Builder.<RingSaw>of(RingSaw::new, MobCategory.MISC).sized(.8f, .3f).clientTrackingRange(10).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<SplinterStorm>> SPLINTER_STORM = register("splinter_storm",
            EntityType.Builder.<SplinterStorm>of(SplinterStorm::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(12).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<AmberPrison>> AMBER_PRISON = register("amber_prison",
            EntityType.Builder.<AmberPrison>of(AmberPrison::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(10).updateInterval(40).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<SeedPod>> SEED_POD = register("seed_pod",
            EntityType.Builder.<SeedPod>of(SeedPod::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(10).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<WorldTree>> WORLD_TREE = register("world_tree",
            EntityType.Builder.<WorldTree>of(WorldTree::new, MobCategory.MISC).sized(3f, 3f).clientTrackingRange(20).updateInterval(40).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<WoodGuardian>> WOOD_GUARDIAN = register("wood_guardian",
            EntityType.Builder.<WoodGuardian>of(WoodGuardian::new, MobCategory.MISC).sized(1.4f, 3.4f).clientTrackingRange(10));

    // Water Magic
    public static final DeferredHolder<EntityType<?>, EntityType<SplashCrown>> SPLASH_CROWN = register("splash_crown",
            EntityType.Builder.<SplashCrown>of(SplashCrown::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(10).updateInterval(40).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<TideLance>> TIDE_LANCE = register("tide_lance",
            EntityType.Builder.<TideLance>of(TideLance::new, MobCategory.MISC).sized(.4f, .4f).clientTrackingRange(10).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<WaterJet>> WATER_JET = register("pressure_jet",
            EntityType.Builder.<WaterJet>of(WaterJet::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(10).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<Geyser>> GEYSER = register("geyser",
            EntityType.Builder.<Geyser>of(Geyser::new, MobCategory.MISC).sized(1.2f, 1f).clientTrackingRange(10).updateInterval(40).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<WaterBubble>> WATER_BUBBLE = register("bubble_prison",
            EntityType.Builder.<WaterBubble>of(WaterBubble::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(10).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<RainCloud>> RAIN_CLOUD = register("cleansing_rain",
            EntityType.Builder.<RainCloud>of(RainCloud::new, MobCategory.MISC).sized(2f, 1f).clientTrackingRange(12).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<Maelstrom>> MAELSTROM = register("maelstrom",
            EntityType.Builder.<Maelstrom>of(Maelstrom::new, MobCategory.MISC).sized(2f, .5f).clientTrackingRange(12).updateInterval(40).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<Jellyfish>> JELLYFISH = register("jellyfish",
            EntityType.Builder.<Jellyfish>of(Jellyfish::new, MobCategory.MISC).sized(.8f, .8f).clientTrackingRange(10).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<Typhoon>> TYPHOON = register("typhoon",
            EntityType.Builder.<Typhoon>of(Typhoon::new, MobCategory.MISC).sized(2f, 3f).clientTrackingRange(16).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<TidalWave>> TIDAL_WAVE = register("tidal_wave",
            EntityType.Builder.<TidalWave>of(TidalWave::new, MobCategory.MISC).sized(2f, 2f).clientTrackingRange(16).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<AbyssalDome>> ABYSSAL_DOME = register("abyssal_dome",
            EntityType.Builder.<AbyssalDome>of(AbyssalDome::new, MobCategory.MISC).sized(2f, 2f).clientTrackingRange(20).updateInterval(40).fireImmune());

    // Stellar Fire
    public static final DeferredHolder<EntityType<?>, EntityType<FireBurst>> FIRE_BURST = register("fire_burst",
            EntityType.Builder.<FireBurst>of(FireBurst::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(10).updateInterval(40).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<EmberBolt>> EMBER_BOLT = register("ember_bolt",
            EntityType.Builder.<EmberBolt>of(EmberBolt::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(10).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<StellarBreath>> STELLAR_BREATH = register("stellar_breath",
            EntityType.Builder.<StellarBreath>of(StellarBreath::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(10).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<Corona>> CORONA = register("corona",
            EntityType.Builder.<Corona>of(Corona::new, MobCategory.MISC).sized(1f, .5f).clientTrackingRange(12).updateInterval(40).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<FirePillar>> FIRE_PILLAR = register("fire_pillar",
            EntityType.Builder.<FirePillar>of(FirePillar::new, MobCategory.MISC).sized(1.2f, 1f).clientTrackingRange(10).updateInterval(40).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<Wisp>> WISP = register("will_o_wisp",
            EntityType.Builder.<Wisp>of(Wisp::new, MobCategory.MISC).sized(.6f, .6f).clientTrackingRange(10).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<FlameCrescent>> FLAME_CRESCENT = register("flame_crescent",
            EntityType.Builder.<FlameCrescent>of(FlameCrescent::new, MobCategory.MISC).sized(1f, .5f).clientTrackingRange(10).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<SearingBrand>> SEARING_BRAND = register("searing_brand",
            EntityType.Builder.<SearingBrand>of(SearingBrand::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(10).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<Phoenix>> PHOENIX = register("phoenix",
            EntityType.Builder.<Phoenix>of(Phoenix::new, MobCategory.MISC).sized(1.5f, 1f).clientTrackingRange(16).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<Supernova>> SUPERNOVA = register("supernova",
            EntityType.Builder.<Supernova>of(Supernova::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(16).updateInterval(40).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<StellarPyre>> STELLAR_PYRE = register("stellar_pyre",
            EntityType.Builder.<StellarPyre>of(StellarPyre::new, MobCategory.MISC).sized(2f, 2f).clientTrackingRange(20).updateInterval(1).fireImmune());

    // Cosmos
    public static final DeferredHolder<EntityType<?>, EntityType<TemporalEcho>> TEMPORAL_ECHO = register("temporal_echo",
            EntityType.Builder.<TemporalEcho>of(TemporalEcho::new, MobCategory.MISC).sized(.6f, 1.8f).clientTrackingRange(10).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<TimeLoop>> TIME_LOOP = register("time_loop",
            EntityType.Builder.<TimeLoop>of(TimeLoop::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(10).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<PrunedRemains>> PRUNED_REMAINS = register("pruned_remains",
            EntityType.Builder.<PrunedRemains>of(PrunedRemains::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(10).updateInterval(2).fireImmune());
    // Cosmos: space and the ultimates
    public static final DeferredHolder<EntityType<?>, EntityType<CaptivePlanet>> CAPTIVE_PLANET = register("captive_planet",
            EntityType.Builder.<CaptivePlanet>of(CaptivePlanet::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(12).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<RiddenComet>> RIDDEN_COMET = register("ridden_comet",
            EntityType.Builder.<RiddenComet>of(RiddenComet::new, MobCategory.MISC).sized(1.6f, 1.6f).clientTrackingRange(12).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<CometCrater>> COMET_CRATER = register("comet_crater",
            EntityType.Builder.<CometCrater>of(CometCrater::new, MobCategory.MISC).sized(1f, .2f).clientTrackingRange(10).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<PocketMoon>> POCKET_MOON = register("pocket_moon",
            EntityType.Builder.<PocketMoon>of(PocketMoon::new, MobCategory.MISC).sized(.9f, .9f).clientTrackingRange(10).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<AsteroidBelt>> ASTEROID_BELT = register("asteroid_belt",
            EntityType.Builder.<AsteroidBelt>of(AsteroidBelt::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(12).updateInterval(10).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<ZeroGravityField>> ZERO_GRAVITY_FIELD = register("zero_gravity_field",
            EntityType.Builder.<ZeroGravityField>of(ZeroGravityField::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(12).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<StarLion>> STAR_LION = register("star_lion",
            EntityType.Builder.<StarLion>of(StarLion::new, MobCategory.MISC).sized(1.4f, 1.7f).clientTrackingRange(10).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<BlackHole>> BLACK_HOLE = register("black_hole",
            EntityType.Builder.<BlackHole>of(BlackHole::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(16).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<ResetCharge>> RESET_CHARGE = register("reset_charge",
            EntityType.Builder.<ResetCharge>of(ResetCharge::new, MobCategory.MISC).sized(.8f, .9f).clientTrackingRange(12).updateInterval(20).fireImmune());

    // Rituals: the chalk circle and what the rituals leave in the world
    public static final DeferredHolder<EntityType<?>, EntityType<RitualCircle>> RITUAL_CIRCLE = register("ritual_circle",
            EntityType.Builder.<RitualCircle>of(RitualCircle::new, MobCategory.MISC).sized(1f, .1f).clientTrackingRange(16).updateInterval(10).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<Meteor>> METEOR = register("meteor",
            EntityType.Builder.<Meteor>of(Meteor::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(20).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<RitualDome>> RITUAL_DOME = register("ritual_dome",
            EntityType.Builder.<RitualDome>of(RitualDome::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(20).updateInterval(40).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<StormCloud>> STORM_CLOUD = register("storm_cloud",
            EntityType.Builder.<StormCloud>of(StormCloud::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(20).updateInterval(40).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<RitualPortal>> RITUAL_PORTAL = register("ritual_portal",
            EntityType.Builder.<RitualPortal>of(RitualPortal::new, MobCategory.MISC).sized(1.4f, 2.8f).clientTrackingRange(12).updateInterval(40).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<AmethystBridge>> AMETHYST_BRIDGE = register("amethyst_bridge",
            EntityType.Builder.<AmethystBridge>of(AmethystBridge::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(20).updateInterval(20).fireImmune());
    /** A goblin: a small hunched skirmisher with a dagger and throwing knives, spawning in forests and swamps at night. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.goblin.Goblin>> GOBLIN = register("goblin",
            EntityType.Builder.<com.waylays.arcanes.entity.goblin.Goblin>of(com.waylays.arcanes.entity.goblin.Goblin::new, MobCategory.MONSTER)
                    .sized(.6f, 1.35f).eyeHeight(1.12f).clientTrackingRange(10));

    /** Ozmek: a tall tribal brawler fighting barehanded, from its egg only (it does not spawn in the world). */
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.ozmek.Ozmek>> OZMEK = register("ozmek",
            EntityType.Builder.<com.waylays.arcanes.entity.ozmek.Ozmek>of(com.waylays.arcanes.entity.ozmek.Ozmek::new, MobCategory.MONSTER)
                    .sized(.65f, 2.1f).eyeHeight(1.85f).clientTrackingRange(10));
    /** The Umbrelin Fighter: a knight of violet shadow with a glaive, from its egg only. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.umbrelin.UmbrelinFighter>> UMBRELIN_FIGHTER = register("umbrelin_fighter",
            EntityType.Builder.<com.waylays.arcanes.entity.umbrelin.UmbrelinFighter>of(com.waylays.arcanes.entity.umbrelin.UmbrelinFighter::new, MobCategory.MONSTER)
                    .sized(.9f, 2.35f).eyeHeight(2.0f).clientTrackingRange(10));
    /** The Umbrelin Protector: a hooded spectre of violet shadow with blades of flame, from its egg only. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.umbrelin.UmbrelinProtector>> UMBRELIN_PROTECTOR = register("umbrelin_protector",
            EntityType.Builder.<com.waylays.arcanes.entity.umbrelin.UmbrelinProtector>of(com.waylays.arcanes.entity.umbrelin.UmbrelinProtector::new, MobCategory.MONSTER)
                    .sized(.9f, 2.4f).eyeHeight(2.05f).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<StoneColossus>> STONE_COLOSSUS = register("stone_colossus",
            EntityType.Builder.<StoneColossus>of(StoneColossus::new, MobCategory.MISC).sized(2.6f, 6.2f).clientTrackingRange(16).fireImmune());

    // Wind Magic
    public static final DeferredHolder<EntityType<?>, EntityType<GustBlade>> GUST_BLADE = register("gust_blade",
            EntityType.Builder.<GustBlade>of(GustBlade::new, MobCategory.MISC).sized(1.4f, .5f).clientTrackingRange(8).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<GaleBurst>> GALE_BURST = register("gale_burst",
            EntityType.Builder.<GaleBurst>of(GaleBurst::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(10).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<UpdraftGust>> UPDRAFT = register("updraft",
            EntityType.Builder.<UpdraftGust>of(UpdraftGust::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(10).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<WindWard>> WIND_WARD = register("wind_ward",
            EntityType.Builder.<WindWard>of(WindWard::new, MobCategory.MISC).sized(.5f, .5f).clientTrackingRange(10).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<Cyclone>> CYCLONE = register("cyclone",
            EntityType.Builder.<Cyclone>of(Cyclone::new, MobCategory.MISC).sized(2f, 6f).clientTrackingRange(12).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<VacuumSphere>> VACUUM_SPHERE = register("vacuum_sphere",
            EntityType.Builder.<VacuumSphere>of(VacuumSphere::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(12).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<WindWall>> WIND_WALL = register("wind_wall",
            EntityType.Builder.<WindWall>of(WindWall::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(12).updateInterval(20).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<BladeStorm>> BLADE_STORM = register("blade_storm",
            EntityType.Builder.<BladeStorm>of(BladeStorm::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(10).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<Skyfall>> SKYFALL = register("skyfall",
            EntityType.Builder.<Skyfall>of(Skyfall::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(12).updateInterval(10).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<Hurricane>> HURRICANE = register("hurricane",
            EntityType.Builder.<Hurricane>of(Hurricane::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(16).updateInterval(1).fireImmune());

    // Gem Magic's newer spells
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.gem.GemScene>> GEM_SCENE = register("gem_scene",
            EntityType.Builder.<com.waylays.arcanes.entity.gem.GemScene>of(com.waylays.arcanes.entity.gem.GemScene::new, MobCategory.MISC).sized(1f, 1f)
                    .clientTrackingRange(12).updateInterval(1).fireImmune());

    // Aurora Magic
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.aurora.AuroraScene>> AURORA_SCENE = register("aurora_scene",
            EntityType.Builder.<com.waylays.arcanes.entity.aurora.AuroraScene>of(com.waylays.arcanes.entity.aurora.AuroraScene::new, MobCategory.MISC).sized(1f, 1f)
                    .clientTrackingRange(12).updateInterval(1).fireImmune());

    // Mending Magic, Trap Magic
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.mend.MendScene>> MEND_SCENE = register("mend_scene",
            EntityType.Builder.<com.waylays.arcanes.entity.mend.MendScene>of(com.waylays.arcanes.entity.mend.MendScene::new, MobCategory.MISC)
                    .sized(.5f, .5f).clientTrackingRange(12).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.trap.TrapScene>> TRAP_SCENE = register("trap_scene",
            EntityType.Builder.<com.waylays.arcanes.entity.trap.TrapScene>of(com.waylays.arcanes.entity.trap.TrapScene::new, MobCategory.MISC)
                    .sized(1f, .2f).clientTrackingRange(12).updateInterval(1).fireImmune());

    // The elemental schools: Snow Magic

    // Plant Magic
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.plant.PlantScene>> PLANT_SCENE = register("plant_scene",
            EntityType.Builder.<com.waylays.arcanes.entity.plant.PlantScene>of(com.waylays.arcanes.entity.plant.PlantScene::new, MobCategory.MISC)
                    .sized(1f, 1f).clientTrackingRange(12).updateInterval(1).fireImmune());

    // The Gale
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.gale.GaleScene>> GALE_SCENE = register("gale_scene",
            EntityType.Builder.<com.waylays.arcanes.entity.gale.GaleScene>of(com.waylays.arcanes.entity.gale.GaleScene::new, MobCategory.MISC)
                    .sized(1f, 1f).clientTrackingRange(16).updateInterval(1).fireImmune());

    // The Rings
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.rings.RingScene>> RING_SCENE = register("ring_scene",
            EntityType.Builder.<com.waylays.arcanes.entity.rings.RingScene>of(com.waylays.arcanes.entity.rings.RingScene::new, MobCategory.MISC)
                    .sized(1f, 1f).clientTrackingRange(16).updateInterval(1).fireImmune());

    // Dispersement
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.smoke.SmokeScene>> SMOKE_SCENE = register("smoke_scene",
            EntityType.Builder.<com.waylays.arcanes.entity.smoke.SmokeScene>of(com.waylays.arcanes.entity.smoke.SmokeScene::new, MobCategory.MISC)
                    .sized(1f, 1f).clientTrackingRange(16).updateInterval(1).fireImmune());

    // Aberration
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.rune.RuneArt>> RUNE_ART = register(
            "rune_art", EntityType.Builder.<com.waylays.arcanes.entity.rune.RuneArt>of(
                    com.waylays.arcanes.entity.rune.RuneArt::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(16).updateInterval(1)
                    .fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.obsidian.ObsidianScene>> OBSIDIAN_SCENE = register(
            "obsidian_scene", EntityType.Builder.<com.waylays.arcanes.entity.obsidian.ObsidianScene>of(
                    com.waylays.arcanes.entity.obsidian.ObsidianScene::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(16).updateInterval(1)
                    .fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.arithmancy.ArithmancyScene>> ARITHMANCY_SCENE = register(
            "arithmancy_scene", EntityType.Builder.<com.waylays.arcanes.entity.arithmancy.ArithmancyScene>of(
                    com.waylays.arcanes.entity.arithmancy.ArithmancyScene::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(16).updateInterval(1)
                    .fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.chronomancy.ChronomancyScene>> CHRONOMANCY_SCENE = register(
            "chronomancy_scene", EntityType.Builder.<com.waylays.arcanes.entity.chronomancy.ChronomancyScene>of(
                    com.waylays.arcanes.entity.chronomancy.ChronomancyScene::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(16).updateInterval(1)
                    .fireImmune());
    // The Void: each of its spells is a kind of this scene
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.umbra.UmbraScene>> UMBRA_SCENE = register("umbra_scene",
            EntityType.Builder.<com.waylays.arcanes.entity.umbra.UmbraScene>of(com.waylays.arcanes.entity.umbra.UmbraScene::new, MobCategory.MISC)
                    .sized(.5f, .5f).clientTrackingRange(16).updateInterval(1).fireImmune());
    // The Void's Reflection: its other spells' scene, and the caster's black doubles
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.umbra.HollowScene>> HOLLOW_SCENE = register("hollow_scene",
            EntityType.Builder.<com.waylays.arcanes.entity.umbra.HollowScene>of(com.waylays.arcanes.entity.umbra.HollowScene::new, MobCategory.MISC)
                    .sized(.5f, .5f).clientTrackingRange(16).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.umbra.ShadeScene>> SHADE_SCENE = register("shade_scene",
            EntityType.Builder.<com.waylays.arcanes.entity.umbra.ShadeScene>of(com.waylays.arcanes.entity.umbra.ShadeScene::new, MobCategory.MISC)
                    .sized(.5f, .5f).clientTrackingRange(16).updateInterval(1).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.umbra.DarkDouble>> DARK_DOUBLE = register("dark_double",
            EntityType.Builder.<com.waylays.arcanes.entity.umbra.DarkDouble>of(com.waylays.arcanes.entity.umbra.DarkDouble::new, MobCategory.MISC)
                    .sized(.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(12).updateInterval(1).fireImmune());
    // Magnetomancy: each of its spells is a kind of this scene
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.magnet.MagnetScene>> MAGNET_SCENE = register("magnet_scene",
            EntityType.Builder.<com.waylays.arcanes.entity.magnet.MagnetScene>of(com.waylays.arcanes.entity.magnet.MagnetScene::new, MobCategory.MISC)
                    .sized(.5f, .5f).clientTrackingRange(16).updateInterval(1).fireImmune());
    // Nightmare: each of its spells is a kind of this scene
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.nightmare.NightmareScene>> NIGHTMARE_SCENE = register("nightmare_scene",
            EntityType.Builder.<com.waylays.arcanes.entity.nightmare.NightmareScene>of(com.waylays.arcanes.entity.nightmare.NightmareScene::new, MobCategory.MISC)
                    .sized(.5f, .5f).clientTrackingRange(16).updateInterval(1).fireImmune());
    // Teleportation: each of its spells is a kind of this scene
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.teleport.TeleportScene>> TELEPORT_SCENE = register("teleport_scene",
            EntityType.Builder.<com.waylays.arcanes.entity.teleport.TeleportScene>of(com.waylays.arcanes.entity.teleport.TeleportScene::new, MobCategory.MISC)
                    .sized(.5f, .5f).clientTrackingRange(16).updateInterval(1).fireImmune());
    // Ice magic: each of its spells is a kind of this scene
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.frost.FrostScene>> FROST_SCENE = register("frost_scene",
            EntityType.Builder.<com.waylays.arcanes.entity.frost.FrostScene>of(com.waylays.arcanes.entity.frost.FrostScene::new, MobCategory.MISC)
                    .sized(.5f, .5f).clientTrackingRange(16).updateInterval(1).fireImmune());
    // The Appropriation of the Nexus (Others): a film
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.nexus.NexusScene>> NEXUS_SCENE = register("nexus_scene",
            EntityType.Builder.<com.waylays.arcanes.entity.nexus.NexusScene>of(com.waylays.arcanes.entity.nexus.NexusScene::new, MobCategory.MISC)
                    .sized(.5f, .5f).clientTrackingRange(16).updateInterval(1).fireImmune());
    // Arcane Steampunk: each of its spells is a kind of this scene
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.steam.SteamScene>> STEAM_SCENE = register("steam_scene",
            EntityType.Builder.<com.waylays.arcanes.entity.steam.SteamScene>of(com.waylays.arcanes.entity.steam.SteamScene::new, MobCategory.MISC)
                    .sized(.5f, .5f).clientTrackingRange(16).updateInterval(1).fireImmune());
    // The Galvanic Leg on its bearer (Arcane Steampunk)
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.steam.LegScene>> LEG_SCENE = register("leg_scene",
            EntityType.Builder.<com.waylays.arcanes.entity.steam.LegScene>of(com.waylays.arcanes.entity.steam.LegScene::new, MobCategory.MISC)
                    .sized(.5f, .5f).clientTrackingRange(16).updateInterval(1).fireImmune());
    // Earth and Stone: each of its spells is a kind of this scene
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.terra.TerraScene>> TERRA_SCENE = register("terra_scene",
            EntityType.Builder.<com.waylays.arcanes.entity.terra.TerraScene>of(com.waylays.arcanes.entity.terra.TerraScene::new, MobCategory.MISC)
                    .sized(.5f, .5f).clientTrackingRange(16).updateInterval(1).fireImmune());
    // The land itself at work
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.terra.LandScene>> LAND_SCENE = register("land_scene",
            EntityType.Builder.<com.waylays.arcanes.entity.terra.LandScene>of(com.waylays.arcanes.entity.terra.LandScene::new, MobCategory.MISC)
                    .sized(.5f, .5f).clientTrackingRange(16).updateInterval(1).fireImmune());
    // Alphard: Hydra's transfigurations (the scene draws each spell), its parasite limb, its aberrant beast and the garden's hearts
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.alphard.AlphardScene>> ALPHARD_SCENE = register(
            "alphard_scene", EntityType.Builder.<com.waylays.arcanes.entity.alphard.AlphardScene>of(
                    com.waylays.arcanes.entity.alphard.AlphardScene::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(16).updateInterval(1)
                    .fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.alphard.ParasiteLimb>> PARASITE_LIMB = register("parasite_limb",
            EntityType.Builder.<com.waylays.arcanes.entity.alphard.ParasiteLimb>of(com.waylays.arcanes.entity.alphard.ParasiteLimb::new, MobCategory.MISC)
                    .sized(.9f, 2.8f).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.alphard.AberrantBeast>> ABERRANT_BEAST = register("aberrant_beast",
            EntityType.Builder.<com.waylays.arcanes.entity.alphard.AberrantBeast>of(com.waylays.arcanes.entity.alphard.AberrantBeast::new, MobCategory.MISC)
                    .sized(1.6f, 1.6f).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.alphard.AlphardHeart>> ALPHARD_HEART = register("alphard_heart",
            EntityType.Builder.<com.waylays.arcanes.entity.alphard.AlphardHeart>of(com.waylays.arcanes.entity.alphard.AlphardHeart::new, MobCategory.MISC)
                    .sized(.9f, 1.5f).clientTrackingRange(10).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.rune.AlchemyRite>> ALCHEMY_RITE = register(
            "alchemy_rite", EntityType.Builder.<com.waylays.arcanes.entity.rune.AlchemyRite>of(
                    com.waylays.arcanes.entity.rune.AlchemyRite::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(16).updateInterval(1)
                    .fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.scriptomancy.ScriptScene>> SCRIPT_SCENE = register(
            "script_scene", EntityType.Builder.<com.waylays.arcanes.entity.scriptomancy.ScriptScene>of(
                    com.waylays.arcanes.entity.scriptomancy.ScriptScene::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(16).updateInterval(1)
                    .fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.claws.ClawScene>> CLAW_SCENE = register(
            "claw_scene", EntityType.Builder.<com.waylays.arcanes.entity.claws.ClawScene>of(
                    com.waylays.arcanes.entity.claws.ClawScene::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(16).updateInterval(1)
                    .fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.polluted.PollutedScene>> POLLUTED_SCENE = register(
            "polluted_scene", EntityType.Builder.<com.waylays.arcanes.entity.polluted.PollutedScene>of(
                    com.waylays.arcanes.entity.polluted.PollutedScene::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(16).updateInterval(1)
                    .fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.aberration.AberrationScene>> ABERRATION_SCENE = register(
            "aberration_scene", EntityType.Builder.<com.waylays.arcanes.entity.aberration.AberrationScene>of(
                    com.waylays.arcanes.entity.aberration.AberrationScene::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(16).updateInterval(1)
                    .fireImmune());

    // The Spirit Fists
    public static final DeferredHolder<EntityType<?>, EntityType<com.waylays.arcanes.entity.fists.FistScene>> FIST_SCENE = register("fist_scene",
            EntityType.Builder.<com.waylays.arcanes.entity.fists.FistScene>of(com.waylays.arcanes.entity.fists.FistScene::new, MobCategory.MISC)
                    .sized(1f, 1f).clientTrackingRange(16).updateInterval(1).fireImmune());

    // Lotus Magic
    public static final DeferredHolder<EntityType<?>, EntityType<LotusScene>> LOTUS_SCENE = register("lotus_scene",
            EntityType.Builder.<LotusScene>of(LotusScene::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(12).updateInterval(1).fireImmune());

    private ModEntities() {}

    private static <T extends Entity> DeferredHolder<EntityType<?>, EntityType<T>> register(String name, EntityType.Builder<T> builder) {
        return ENTITIES.register(name, () -> builder.build(ArcanesOublies.id(name).toString()));
    }

    /** Goblins spawn as monsters do: on the ground, in the dark (the biomes are in neoforge/biome_modifier/add_goblins.json). */
    @SubscribeEvent
    public static void registerSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(GOBLIN.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, net.minecraft.world.entity.monster.Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    @SubscribeEvent
    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(GOLDEN_SENTINEL.get(), GoldenSentinel.createAttributes().build());
        event.put(GOBLIN.get(), com.waylays.arcanes.entity.goblin.Goblin.createAttributes().build());
        event.put(OZMEK.get(), com.waylays.arcanes.entity.ozmek.Ozmek.createAttributes().build());
        event.put(UMBRELIN_FIGHTER.get(), com.waylays.arcanes.entity.umbrelin.UmbrelinFighter.createAttributes().build());
        event.put(UMBRELIN_PROTECTOR.get(), com.waylays.arcanes.entity.umbrelin.UmbrelinProtector.createAttributes().build());
        event.put(STONE_COLOSSUS.get(), StoneColossus.createAttributes().build());
        event.put(FLYING_GRIMOIRE.get(), FlyingGrimoire.createAttributes().build());
        event.put(FLYING_STACK.get(), FlyingStack.createAttributes().build());
        event.put(MANA_RAT.get(), ManaRat.createAttributes().build());
        event.put(MANA_PIRANHA.get(), ManaPiranha.createAttributes().build());
        event.put(MANA_SERPENT.get(), ManaSerpent.createAttributes().build());
        event.put(MANA_CROW.get(), ManaCrow.createAttributes().build());
        event.put(MANA_DROMEDARY.get(), ManaCamel.createAttributes().build());
        event.put(MANA_FOX.get(), ManaFox.createAttributes().build());
        event.put(MANA_SALAMANDER.get(), ManaSalamander.createAttributes().build());
        event.put(MANA_WOLF.get(), ManaWolf.createAttributes().build());
        event.put(MANA_BUTTERFLY.get(), ManaButterfly.createAttributes().build());
        event.put(MANA_KANGAROO.get(), ManaKangaroo.createAttributes().build());
        event.put(MANA_FALCON.get(), ManaFalcon.createAttributes().build());
        event.put(MANA_TIGER.get(), ManaTiger.createAttributes().build());
        event.put(MANA_SCARAB.get(), ManaScarab.createAttributes().build());
        event.put(MANA_RACCOON.get(), ManaRaccoon.createAttributes().build());
        event.put(MANA_DOVE.get(), ManaDove.createAttributes().build());
        event.put(MANA_GOAT.get(), ManaGoat.createAttributes().build());
        event.put(MANA_GORILLA.get(), ManaGorilla.createAttributes().build());
        event.put(MANA_SHEEP.get(), ManaSheep.createAttributes().build());
        event.put(RIDDEN_COMET.get(), RiddenComet.createAttributes().build());
        event.put(STAR_LION.get(), StarLion.createAttributes().build());
        event.put(WOOD_GUARDIAN.get(), WoodGuardian.createAttributes().build());
        event.put(DARK_DOUBLE.get(), com.waylays.arcanes.entity.umbra.DarkDouble.createAttributes().build());
        event.put(PARASITE_LIMB.get(), com.waylays.arcanes.entity.alphard.ParasiteLimb.createAttributes().build());
        event.put(ABERRANT_BEAST.get(), com.waylays.arcanes.entity.alphard.AberrantBeast.createAttributes().build());
        event.put(ALPHARD_HEART.get(), com.waylays.arcanes.entity.alphard.AlphardHeart.createAttributes().build());
    }
}
