package com.waylays.arcanes.spells;

import com.waylays.arcanes.ArcanesOublies;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * What a caster's body does as they cast, by what the spell is: each has a stance they come into and hold while it is
 * charged, and the movement it goes off with (player_animation/cast_gestures.json, written by tools/cast_gestures.py).
 * Played in place of Iron's by spells/mixin/ClientSpellCastHelperMixin, for this mod's spells and for players only;
 * the fighters' moves have their own ({@link com.waylays.arcanes.spells.physical.PhysicalAnimations}).
 */
public enum Gesture {
    /** A cut: the feet anchored, the hand itself the blade, from over the shoulder down across. */
    SLICE("air_slash multi_air_slash gust_blade severance predator_rake laceration_rain void_claws crimson_fang_dance razor_pages spine_whip vine_lash ring_lash razor_petals "
            + "ring_saw ruptura penetratio obsidian_dance parasite_limb flame_crescent"),
    /** A level cut, or something swept away, from one side to the other. */
    SWEEP("whiteout silver_wake sweeping_gale gale tidal_wave token_wave page_storm wall_burst shrapnel aurora_glide"),
    /** Both hands over the head, then down with the whole back. */
    CLEAVE("giga_air_slash aurum_blade judgment_claw toppling_wall great_rampart crushing_palm colossal_spike"),
    /** Something small sent straight: the hand out before them. */
    SHOT("hexagonal_seed gold_bolt blast_orb living_ink paper_cranes quill_of_fate rune_shards petrifying_rune token_ricochet rust_bolt brick_bolt bone_lance bone_volley splinter_storm tide_lance "
            + "jellyfish_swarm aurora_lance air_pellets air_sphere wisp_shot spirit_jab schist_lance verbum detonatio seed_volley ruby_heart ruby_shards diamond_lance singularity erasure ember_bolt"),
    /** Something thrown by hand. */
    THROW("token_throw ring_throw ring_volley coin_flip bramble_snare bloodletter soot_mine rust_jaw echo_trap plague_carrier leech_trap seed_pod seed_pods mortar bookmark volatile_brand "
            + "lotus_bud red_miasma contagion cluster_barrage will_o_wisps"),
    /** A great attack: the left palm to the sky before them, the other hand stirring a pale blue mana over it, then pushing it away. */
    GREAT("tome_of_judgment implosion cataclysm chain_detonation sun_of_eldorado the_final_chapter infinity primordial_glyph log_hurl rampart_charge howling_skull world_in_hand "
            + "swallowed_light crown_of_gems black_hole detonation_wave repulsion diamond_dust cor_leonis monstrous_bloom colossus_descent iron_assembly stellar_pyre supernova"),
    /** Gone from here, there at once: gathered into themselves, then flung open. */
    BLINK("last_step blast_leap smoke_step cutting_dash passing_shadow harrow severed_step exchange point_of_return possession nowhere comet_ride time_loop rewind vestigium colossus_stride"),
    /** Down on one knee, the palm driven into the ground. */
    GROUND("intimate_rime supercooling perpetual_plot golden_spikes ward_rune mending_runestone runic_path snare_rune menhir_surge rune_rupture rune_beacon arcane_dome moss_spores token_mines copper_spikes brick_quake "
            + "bone_spikes ossuary grasping_roots bramble_hedge amber_prison geyser mire_roots minefield obsidian_eruption chronos quicksand telluric_prison burrow shadow_pool "
            + "carnivorous_ground thorn_bloom amethyst_spikes emerald_thorns amethyst_resonance reset_charge ancient_lightning_rod reinterpretation fire_pillars"),
    /** Something lifted out of the ground, or off it. */
    RAISE("arrested_tide rising_wall runic_bulwark ancient_pillar colonnade sunken_temple rising_pillar uproot world_tree emerald_tree amethyst_geode budding_amethyst wind_wall iron_wall "
            + "borealis_curtain ring_ascent updraft zero_gravity circle_of_elders diamond_bastion granite_bastion dark_bastion rib_cage brick_cage bastion garden_of_aberrations rockslide"),
    /** A hand to the sky, and what is up there pulled down. */
    SKY("great_silence the_knell goldfall brick_rain siege token_rain skyfall typhoon hurricane crimson_storm scarlet_collapse monolith black_rain ruby_meteor total_eclipse boreal_night titan_judgment "
            + "celestial_spiral cleansing_rain lotus_mandala polar_halo thousand_petal_lotus ancient_bell cataclysm_lance requiem_of_the_departed thousand_gazes living_constellation"),
    /** Something put on, or round, themselves. */
    WARD("blue_vault gilded_armor reactive_shield parchment_aegis rune_aegis chain_ward counter_rune token_aegis bone_ward lotus_throne aurora_mantle guardian_wisp cocoon ring_bulwark "
            + "dispersal_form aberrant_carapace black_halo undying the_other clockwork_aegis diamond_shell emerald_aegis magnetic_flight pocket_moon asteroid_belt iron_orbit fallen_citadel "
            + "edge_rune haste_rune tailwind arcane_prosthesis galvanic_leg cogwalk gearwrights_harness tempus abyssal_dome embrace_of_despair sacrifice corona"),
    /** An open hand that closes on someone, and pulls. */
    SEIZE("heat_debt gilded_chains spectral_chains strangling_vines crushing_walls closing_keep skeletal_grasp bubble_prison vacuum_sphere crushing_gravity jade_grasp ring_strike magnetic_pull "
            + "magnetic_chains vinculum petrify captive_orbit cursed_web torment_circle seal_of_silence midas_curse forced_mutation malleable_flesh twisted_spine soul_link soul_tribute "
            + "blood_pact reaching_hand cast_out abyss_of_a_thousand_shadows devouring_nothingness diamond_prism"),
    /** A circle drawn in the air, and the arms opened to whoever comes through. */
    SUMMON("pallbearers the_guest grand_procession golden_sentinels forbidden_library flying_stack origami_dragon rune_crows wood_guardian polar_wisps aurora_serpent black_doppelganger runic_circuit great_machine token_hand "
            + "lotus_lanterns philosophers_stone oneiric_world incoherent_world all_seeing_gaze guardian_fists mana_rats mana_piranha mana_dromedary mana_serpent mana_crows mana_fox "
            + "mana_salamander mana_wolf mana_butterfly mana_kangaroo mana_falcon mana_tiger mana_scarab mana_raccoon mana_dove mana_goat mana_gorilla mana_sheep phoenix"),
    /** Hands cupped against the heart, then held out. */
    OFFER("preservation ivory_graft the_vigil suture echo_heal purge second_life boreal_blessing sacred_pond emerald_bloom emerald_lifeline amethyst_chimes mending_bud lifethread photosynthesis"),
    /** Signs traced in the air, then the palm set to them. */
    WRITE("fire_glyph frost_glyph gale_glyph stone_glyph storm_glyph tide_glyph elemental_seal elemental_script glyph_resonance word_of_power rewrite euclid_theorem "
            + "sketch_of_the_impossible sigils_of_ruin hex_glyph searing_brand"),
    /** The air torn open with both hands. */
    TEAR("black_rift twin_rifts endless_drop judgement_portal light_corridor portal_barrage upheaval_gate"),
    /** Both hands out, for as long as it pours. */
    BEAM("molten_torrent pressure_jet devouring_tendrils ruby_ray stellar_breath"),
    /** Round on themselves, arms out: it goes from them on every side. */
    STORM("bone_nova bone_tempest token_storm blade_storm smoke_nova smoke_cyclone cyclone maelstrom petal_storm ring_maelstrom circular_rend ruby_nova paper_tempest pollen_cloud");

    private static final Map<String, Gesture> BY_SPELL = new HashMap<>();

    static {
        for (Gesture g : values()) {
            for (String id : g.spells) {
                BY_SPELL.put(id, g);
            }
        }
    }

    private final List<String> spells;
    /** The stance while it is charged; the movement it goes off with (none for what pours as long as it is held). */
    private final AnimationHolder charge, release;

    Gesture(String spells) {
        this.spells = List.of(spells.split(" "));
        String name = ArcanesOublies.MODID + ":cast_" + name().toLowerCase(Locale.ROOT);
        this.charge = new AnimationHolder(name + "_charge", true, true);
        this.release = name().equals("BEAM") ? AnimationHolder.pass() : new AnimationHolder(name, true, true);
    }

    /** The gesture of {@code spell}, or null: it keeps the animations it names itself. */
    @Nullable
    public static Gesture of(@Nullable AbstractSpell spell) {
        if (spell == null || !spell.getSpellResource().getNamespace().equals(ArcanesOublies.MODID)) {
            return null;
        }
        String path = spell.getSpellResource().getPath();
        Gesture g = BY_SPELL.get(path);
        // The fires are the same spell in seven colours: ember_bolt_blue
        return g != null || path.indexOf('_') < 0 ? g : BY_SPELL.get(path.substring(0, path.lastIndexOf('_')));
    }

    /** The spells it is for (their paths). */
    public List<String> spells() {
        return spells;
    }

    public AnimationHolder charge() {
        return charge;
    }

    public AnimationHolder release() {
        return release;
    }

    private static boolean charged(AbstractSpell spell) {
        return spell.getCastType() == CastType.INSTANT ? CastTimeFloor.chargesInstant(spell) : !CastTimeFloor.instantByEditor(spell);
    }

    /** What a player plays as the cast of {@code spell} begins. */
    public AnimationHolder first(AbstractSpell spell) {
        return charged(spell) ? charge : release;
    }

    /** What they play as it ends. */
    public AnimationHolder last(AbstractSpell spell) {
        return charged(spell) ? release : AnimationHolder.pass();
    }
}
