package com.waylays.arcanes.spells;

import com.waylays.arcanes.ArcanesOublies;
import io.redspace.ironsspellbooks.IronsSpellbooks;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * The mod's casting gestures given to the spells that are not its own: Iron's, and those of any other mod that adds to it. Iron's are each given theirs; another mod's
 * goes by what its name says, then by which of Iron's movements it asks for, then by how it is cast. Two kinds keep their own: what is drawn as a bow, and what its mod made
 * a movement of its own for.
 */
public final class OtherGestures {
    private static final Map<String, Gesture> IRONS = new HashMap<>();
    /** Parts of a name, in the order they are looked for. */
    private static final Map<String, Gesture> WORDS = new LinkedHashMap<>();
    private static final Map<String, Optional<Gesture>> KNOWN = new HashMap<>();

    private static void irons(Gesture g, String spells) {
        for (String s : spells.split(" ")) {
            IRONS.put(s, g);
        }
    }

    private static void words(Gesture g, String words) {
        for (String w : words.split(" ")) {
            WORDS.put(w, g);
        }
    }

    static {
        irons(Gesture.GREAT, "fireball black_hole heat_surge");
        irons(Gesture.SHOT, "firebolt flaming_barrage icicle ray_of_frost ball_lightning chain_lightning guiding_bolt wisp magic_missile blood_needles wither_skull spectral_hammer eldritch_blast "
                + "sonic_boom touch_dig");
        irons(Gesture.THROW, "magma_bomb snowball lightning_lance throw lob_creeper chain_creeper firecracker acid_orb poison_splash");
        irons(Gesture.BEAM, "fire_breath blaze_storm cone_of_cold electrocute dragon_breath ray_of_siphoning poison_breath");
        irons(Gesture.SLICE, "flaming_strike blood_slash");
        irons(Gesture.SWEEP, "gust counterspell");
        irons(Gesture.CLEAVE, "divine_smite");
        irons(Gesture.RAISE, "wall_of_fire raise_dead shield");
        irons(Gesture.BLINK, "burning_dash frost_step thunder_step volt_strike teleport blood_step");
        irons(Gesture.GROUND, "raise_hell ice_spikes shockwave fang_strike fang_ward root stomp earthquake sculk_tentacles");
        irons(Gesture.SKY, "scorch ice_block lightning_bolt thunderstorm ascension sunbeam starfall arrow_volley");
        irons(Gesture.STORM, "frostwave");
        irons(Gesture.SEIZE, "ice_tomb frostbite devour sacrifice acupuncture slow blight telekinesis");
        irons(Gesture.SUMMON, "summon_polar_bear summon_ender_chest summon_swords summon_horse summon_vex firefly_swarm");
        irons(Gesture.WARD, "charge angel_wing fortify haste echoing_strikes evasion planar_sight recall heartstop invisibility spider_aspect gluttony oakskin abyssal_shroud");
        irons(Gesture.OFFER, "blessing_of_life cleanse cloud_of_regeneration greater_heal heal healing_circle");
        irons(Gesture.WRITE, "wololo");
        irons(Gesture.TEAR, "portal pocket_dimension");

        words(Gesture.BLINK, "teleport blink _step dash leap warp_ phase_ ruee plongee passage");
        words(Gesture.TEAR, "portal rift dimension gate");
        words(Gesture.SUMMON, "summon conjure companion minion");
        words(Gesture.OFFER, "heal bless cure cleanse regen mend restor purif");
        words(Gesture.BEAM, "breath beam _ray ray_ laser stream jet_ siphon");
        words(Gesture.SKY, "rain meteor starfall sunfall smite storm_call thunderstorm pluie chute comet sky");
        words(Gesture.STORM, "storm nova tornado vortex cyclone whirl burst explosion");
        words(Gesture.RAISE, "wall pillar barrier bastion raise rise");
        words(Gesture.WARD, "shield ward armor armour aegis skin cloak shroud aspect haste fortify buff aura mantle form rempart carapace");
        words(Gesture.GROUND, "spike quake stomp root tremor ground eruption fissure trap ronces sol_");
        words(Gesture.SEIZE, "grasp grip bind chain hold crush curse drain steal prison cage tomb etreinte");
        words(Gesture.CLEAVE, "cleave hammer guillotine overhead slam");
        words(Gesture.SLICE, "slash strike blade cut scythe claw lame tranchant");
        words(Gesture.SWEEP, "wave gust sweep onde maree");
        words(Gesture.THROW, "throw bomb grenade orb lob flask javelot");
        words(Gesture.WRITE, "rune glyph sigil seal mark_");
        words(Gesture.SHOT, "bolt missile shot dart needle lance spear skull arrow ball blast");
    }

    private OtherGestures() {}

    @Nullable
    static Gesture of(AbstractSpell spell) {
        return KNOWN.computeIfAbsent(spell.getSpellId(), id -> Optional.ofNullable(find(spell))).orElse(null);
    }

    @Nullable
    private static Gesture find(AbstractSpell spell) {
        AnimationHolder start = spell.getCastStartAnimation(), end = spell.getCastFinishAnimation();
        if (own(start) || own(end) || same(start, SpellAnimations.BOW_CHARGE_ANIMATION)) {
            return null;
        }
        String path = spell.getSpellResource().getPath();
        if (spell.getSpellResource().getNamespace().equals(IronsSpellbooks.MODID) && IRONS.containsKey(path)) {
            return IRONS.get(path);
        }
        for (Map.Entry<String, Gesture> w : WORDS.entrySet()) {
            if (path.contains(w.getKey())) {
                return w.getValue();
            }
        }
        for (AnimationHolder a : new AnimationHolder[] {start, end}) {
            Gesture g = by(a);
            if (g != null) {
                return g;
            }
        }
        return spell.getCastType() == CastType.CONTINUOUS ? Gesture.BEAM : spell.getCastType() == CastType.LONG ? Gesture.GREAT : Gesture.SHOT;
    }

    /** Whether {@code a} is a movement another mod than Iron's made. */
    private static boolean own(AnimationHolder a) {
        ResourceLocation is = a == null ? null : a.getForPlayer().orElse(null);
        return is != null && !is.getNamespace().equals(IronsSpellbooks.MODID) && !is.getNamespace().equals(ArcanesOublies.MODID);
    }

    private static boolean same(@Nullable AnimationHolder a, AnimationHolder b) {
        return a != null && a.getForPlayer().isPresent() && a.getForPlayer().equals(b.getForPlayer());
    }

    /** What stands for one of Iron's movements (not for the two or three that say nothing of the spell). */
    @Nullable
    private static Gesture by(@Nullable AnimationHolder a) {
        return same(a, SpellAnimations.ANIMATION_CONTINUOUS_CAST) || same(a, SpellAnimations.ANIMATION_CONTINUOUS_CAST_ONE_HANDED) ? Gesture.BEAM
                : same(a, SpellAnimations.ANIMATION_CONTINUOUS_OVERHEAD) || same(a, SpellAnimations.CHARGE_RAISED_HAND) ? Gesture.SKY
                : same(a, SpellAnimations.SLASH_ANIMATION) || same(a, SpellAnimations.ONE_HANDED_VERTICAL_UPSWING_ANIMATION) ? Gesture.SLICE
                : same(a, SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION) ? Gesture.SWEEP
                : same(a, SpellAnimations.OVERHEAD_MELEE_SWING_ANIMATION) ? Gesture.CLEAVE
                : same(a, SpellAnimations.TOUCH_GROUND_ANIMATION) || same(a, SpellAnimations.STOMP) ? Gesture.GROUND
                : same(a, SpellAnimations.CHARGE_WAVY_ANIMATION) ? Gesture.SUMMON
                : same(a, SpellAnimations.SELF_CAST_ANIMATION) || same(a, SpellAnimations.SELF_CAST_TWO_HANDS) ? Gesture.WARD
                : same(a, SpellAnimations.PREPARE_CROSS_ARMS) || same(a, SpellAnimations.CAST_T_POSE) ? Gesture.STORM
                : same(a, SpellAnimations.CAST_KNEELING_PRAYER) ? Gesture.OFFER
                : same(a, SpellAnimations.THROW_SINGLE_ITEM) ? Gesture.THROW
                : same(a, SpellAnimations.ONE_HANDED_RAY_CHARGE) || same(a, SpellAnimations.ONE_HANDED_RAY_SHOOT) || same(a, SpellAnimations.ANIMATION_INSTANT_CAST) ? Gesture.SHOT
                : same(a, SpellAnimations.ANIMATION_CHARGED_CAST) ? Gesture.GREAT : null;
    }
}
