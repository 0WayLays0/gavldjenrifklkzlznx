package com.waylays.arcanes.rp.triggers;

import com.waylays.arcanes.rp.horror.HorrorService;
import com.waylays.arcanes.rp.screen.ScreenFilter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Every kind of step a zone trigger can take, and what each one needs, written once for both sides: the game master's
 * screen builds its form from it (a list to pick from, a slider, a text field, a yes/no...), and the server checks
 * against it everything a screen sends ({@link #sanitize}: unknown settings dropped, numbers kept within their bounds,
 * ids that do not exist replaced by the default), so that nothing a client sends can go past what a form allows.
 *
 * <p>The kinds of the first version (typed as "son rire", "attendre 3"... after /declencheur action) are read into
 * this by {@link #fromLegacy}, so that old worlds and the old commands keep working.
 */
public final class TriggerActions {
    /** What a setting is, and so how the form shows it and how the server checks it. */
    public enum Type {
        /** A number typed or stepped with - and + ({@link Field#min} to {@link Field#max}). */
        NUMBER,
        /** A number on a slider (a volume, a strength). */
        SLIDER,
        TEXT,
        /** A text over several lines in the form (a narration). */
        LONG_TEXT,
        /** One word of {@link Field#choices}. */
        CHOICE,
        /** "true" or "false". */
        TOGGLE,
        /** Any sound of the game or a mod, by id. */
        SOUND,
        /** Any effect of the game or a mod, by id. */
        EFFECT,
        /** Any item, by id. */
        ITEM,
        /** A particle with no options of its own, by id. */
        PARTICLE,
        /** A block's position, "x y z" (empty: not chosen yet). */
        POS,
        /** A music file the staff sent to the server, by the SHA-1 of its bytes. */
        MUSIC,
        /** Kept with the step but not shown as a field (the music's title). */
        HIDDEN
    }

    /** The prefix of every translation key of the triggers' screen. */
    public static final String P = "rp.arcanes_oublies.trigger.";

    /**
     * One setting of a kind of step: its name, what it is, its default, its bounds and step (numbers), its words
     * (choices), the longest it may be (texts), its unit; shown only while the setting {@code showKey} is one of
     * {@code showValues} (a radius only for "the players around").
     */
    public record Field(String key, Type type, String def, double min, double max, double step, List<String> choices,
                        @Nullable String showKey, List<String> showValues, int maxLength, String unit) {
        Field when(String other, String... values) {
            return new Field(key, type, def, min, max, step, choices, other, List.of(values), maxLength, unit);
        }

        /** Whether the form shows it for this step (it is kept either way). */
        public boolean shown(TriggerAction a) {
            return showKey == null || showValues.contains(a.get(showKey));
        }

        public String labelKey() {
            return P + "field." + key;
        }

        public String tipKey() {
            return P + "field." + key + ".tip";
        }

        public String choiceKey(String value) {
            return P + "choice." + key + "." + value;
        }
    }

    /**
     * A kind of step: its id (kept in the save), its group in the "add a step" list, its settings in the form's order,
     * and the settings its one-line summary shows (a "?" before one: only when it is not its default).
     */
    public record Kind(String id, String group, List<Field> fields, List<String> main) {
        @Nullable
        public Field field(String key) {
            for (Field f : fields) {
                if (f.key.equals(key)) {
                    return f;
                }
            }
            return null;
        }

        /** Whether it is done to players (it has "for whom"), rather than to the world. */
        public boolean targeted() {
            return field("cible") != null;
        }

        public String nameKey() {
            return P + "kind." + id;
        }

        public String tipKey() {
            return P + "kind." + id + ".tip";
        }
    }

    /** The groups of the "add a step" list, in order. */
    public static final List<String> GROUPS = List.of("sons", "ecran", "peur", "joueur", "monde", "epoque", "avance");
    /** Who a step is done to: the player who set the zone off, everyone in the zone, the players around them, everyone in that world. */
    public static final List<String> TARGETS = List.of("joueur", "zone", "proches", "tous");
    /** The colours a title or a message can have, by their word. */
    public static final List<String> COLOURS = List.of("blanc", "gris", "or", "jaune", "rouge", "rouge_fonce", "aqua", "violet", "vert");
    /** The times of day "heure" can set, with their game time (0 is six in the morning). */
    public static final Map<String, Integer> TIMES = new LinkedHashMap<>();
    /** The most a trigger may wait in one pause, and the least (one tick). */
    public static final double MAX_PAUSE = 3600, MIN_PAUSE = .05;

    private static final Map<String, Kind> KINDS = new LinkedHashMap<>();
    private static final Pattern HASH = Pattern.compile("[0-9a-f]{40}");

    static {
        TIMES.put("aube", 23000);
        TIMES.put("matin", 1000);
        TIMES.put("midi", 6000);
        TIMES.put("soir", 12000);
        TIMES.put("nuit", 13000);
        TIMES.put("minuit", 18000);

        List<String> looks = new ArrayList<>();
        for (ScreenFilter.Look l : ScreenFilter.Look.values()) {
            looks.add(l.id);
        }
        looks.add(ScreenFilter.NONE);

        // Sounds and music
        add("musique", "sons", List.of("titre_piste", "volume", "boucle", "?cible", "rayon"),
                typed("piste", Type.MUSIC, ""), text(Type.HIDDEN, "titre_piste", "", 160), slider("volume", 80, 0, 100, 5, "pct"),
                toggle("boucle", false), num("fondu_entree", 2, 0, 30, .5, "s"), num("fondu_sortie", 2, 0, 30, .5, "s"),
                toggle("arret_sortie", false), target(), radius());
        add("musique_stop", "sons", List.of("fondu", "?cible", "rayon"), num("fondu", 2, 0, 30, .5, "s"), target(), radius());
        add("son_jeu", "sons", List.of("son_jeu", "volume_son", "?lieu_son"), typed("son_jeu", Type.SOUND, "minecraft:ambient.cave"),
                slider("volume_son", 100, 0, 400, 5, "pct"), slider("hauteur", 100, 50, 200, 5, "pct"),
                choice("lieu_son", "joueur", List.of("joueur", "monde", "zone")));
        add("son", "sons", List.of("son", "?cible", "rayon"), choice("son", "pas", List.copyOf(HorrorService.sounds())), target(), radius());
        // On the screen
        add("titre", "ecran", List.of("titre", "sous_titre", "?cible", "rayon"), text(Type.TEXT, "titre", "", 64), text(Type.TEXT, "sous_titre", "", 96),
                choice("couleur", "blanc", COLOURS), num("entree", .5, 0, 10, .5, "s"), num("tenue", 3, .5, 30, .5, "s"),
                num("sortie", 1, 0, 10, .5, "s"), target(), radius());
        add("barre", "ecran", List.of("texte", "?cible", "rayon"), text(Type.TEXT, "texte", "", 128), choice("couleur", "blanc", COLOURS), target(), radius());
        add("chat", "ecran", List.of("texte", "?cible", "rayon"), text(Type.TEXT, "texte", "", 256), choice("couleur", "gris", COLOURS),
                toggle("italique", true), target(), radius());
        add("narration", "ecran", List.of("texte", "dans_chat", "?cible", "rayon"), text(Type.LONG_TEXT, "texte", "", 480), toggle("dans_chat", true),
                target(), radius());
        add("murmure", "ecran", List.of("texte", "?cible", "rayon"), text(Type.TEXT, "texte", "", 200), target(), radius());
        add("ecran", "ecran", List.of("filtre", "force", "duree_ecran", "?cible", "rayon"), choice("filtre", ScreenFilter.Look.NOIR_ET_BLANC.id, looks),
                text(Type.TEXT, "rgb", "FF2222", 7).when("filtre", ScreenFilter.Look.COULEUR.id), slider("force", 100, 1, 100, 1, "pct"),
                num("duree_ecran", 30, 0, 86400, 5, "s"), target(), radius());
        // Fear (the game masters' tools of /horreur)
        for (String timed : new String[] {"brouillard", "coupure", "sang", "peur", "tremblement"}) {
            add(timed, "peur", List.of("duree", "?cible", "rayon"), num("duree", 8, 1, 600, 1, "s"), target(), radius());
        }
        add("flotter", "peur", List.of("duree", "?cible", "rayon"), num("duree", 6, 1, 600, 1, "s"), target(), radius());
        add("vertige", "peur", List.of("duree", "?cible", "rayon"), num("duree", 10, 1, 600, 1, "s"), target(), radius());
        add("yeux", "peur", List.of("?cible", "rayon"), target(), radius());
        add("stop_effets", "peur", List.of("?cible", "rayon"), target(), radius());
        // To the player
        add("effet", "joueur", List.of("effet", "niveau", "duree", "?cible", "rayon"), typed("effet", Type.EFFECT, "minecraft:darkness"),
                num("niveau", 1, 1, 10, 1, "niveau"), num("duree", 10, 1, 3600, 1, "s"), toggle("particules", false), target(), radius());
        add("teleporter", "joueur", List.of("position", "?cible", "rayon"), typed("position", Type.POS, ""), target(), radius());
        add("objet", "joueur", List.of("objet", "nombre", "?cible", "rayon"), typed("objet", Type.ITEM, "minecraft:torch"),
                num("nombre", 1, 1, 64, 1, "fois"), target(), radius());
        // The world
        add("eclair", "monde", List.of("lieu", "position", "visuel"), place(), typed("position", Type.POS, "").when("lieu", "position"), toggle("visuel", true));
        add("particules", "monde", List.of("particule", "nombre", "lieu", "position"), typed("particule", Type.PARTICLE, "minecraft:soul"),
                num("nombre", 40, 1, 500, 5, "fois"), num("etendue", 1, 0, 10, .5, "blocs"), num("vitesse", .05, 0, 2, .05, "none"), place(),
                typed("position", Type.POS, "").when("lieu", "position"));
        add("heure", "monde", List.of("moment"), choice("moment", "nuit", List.copyOf(TIMES.keySet())));
        add("meteo", "monde", List.of("temps", "duree_meteo"), choice("temps", "pluie", List.of("clair", "pluie", "orage")),
                num("duree_meteo", 300, 10, 86400, 30, "s"));
        add("bloc", "monde", List.of("faire", "position"), typed("position", Type.POS, ""),
                choice("faire", "basculer", List.of("on", "off", "basculer", "courant_on", "courant_off")));
        // With Époque RP (its power cuts, flashlights and phones)
        add("panne", "epoque", List.of("rayon_panne", "duree", "clignote"), num("rayon_panne", 24, 1, 256, 1, "blocs"), num("duree", 60, 1, 3600, 5, "s"),
                toggle("clignote", false));
        add("lampe", "epoque", List.of("?cible", "rayon"), target(), radius());
        add("sms", "epoque", List.of("de", "texte", "?cible", "rayon"), text(Type.TEXT, "de", "inconnu", 32), text(Type.TEXT, "texte", "", 200),
                target(), radius());
        // For those who know
        add("commande", "avance", List.of("commande", "?cible", "rayon"), text(Type.TEXT, "commande", "", 500), target(), radius());
        add("attendre", "avance", List.of("pause"), num("pause", 2, MIN_PAUSE, MAX_PAUSE, .5, "s"));
    }

    private TriggerActions() {}

    private static void add(String id, String group, List<String> main, Object... fields) {
        List<Field> list = new ArrayList<>();
        for (Object f : fields) {
            list.add((Field) f);
        }
        KINDS.put(id, new Kind(id, group, List.copyOf(list), main));
    }

    private static Field num(String key, double def, double min, double max, double step, String unit) {
        return new Field(key, Type.NUMBER, format(def), min, max, step, List.of(), null, List.of(), 16, unit);
    }

    private static Field slider(String key, double def, double min, double max, double step, String unit) {
        return new Field(key, Type.SLIDER, format(def), min, max, step, List.of(), null, List.of(), 16, unit);
    }

    private static Field text(Type type, String key, String def, int max) {
        return new Field(key, type, def, 0, 0, 0, List.of(), null, List.of(), max, "");
    }

    private static Field choice(String key, String def, List<String> choices) {
        return new Field(key, Type.CHOICE, def, 0, 0, 0, List.copyOf(choices), null, List.of(), 32, "");
    }

    private static Field toggle(String key, boolean def) {
        return new Field(key, Type.TOGGLE, String.valueOf(def), 0, 0, 0, List.of(), null, List.of(), 5, "");
    }

    private static Field typed(String key, Type type, String def) {
        return new Field(key, type, def, 0, 0, 0, List.of(), null, List.of(), type == Type.POS ? 48 : 128, "");
    }

    private static Field target() {
        return choice("cible", "joueur", TARGETS);
    }

    private static Field radius() {
        return num("rayon", 16, 1, 128, 1, "blocs").when("cible", "proches");
    }

    private static Field place() {
        return choice("lieu", "joueur", List.of("joueur", "zone", "position"));
    }

    // ---------------------------------------------------------------- reading the kinds

    @Nullable
    public static Kind kind(String id) {
        return KINDS.get(id);
    }

    public static Collection<Kind> kinds() {
        return KINDS.values();
    }

    /** A new step of this kind, every setting at its default. */
    public static TriggerAction create(String kind) {
        Kind k = KINDS.get(kind);
        Map<String, String> v = new LinkedHashMap<>();
        if (k != null) {
            for (Field f : k.fields) {
                v.put(f.key, f.def);
            }
        }
        return new TriggerAction(kind, v);
    }

    /** How long a step makes the next ones wait, in ticks (0 for all but a pause). */
    public static int waitTicks(TriggerAction a) {
        if (!a.kind.equals("attendre")) {
            return 0;
        }
        double s = Math.max(MIN_PAUSE, Math.min(MAX_PAUSE, a.number("pause", 2)));
        return Math.max(1, (int) Math.round(s * 20));
    }

    // ---------------------------------------------------------------- checking what a screen sends

    /**
     * The step as the server keeps it: its kind's settings only, each checked (null for a kind that does not exist).
     * A setting not given takes its default; a number is kept within its bounds; a word not in its list, an id of a
     * sound, effect, item or particle that does not exist, a position that is not one, all take their default.
     */
    @Nullable
    public static TriggerAction sanitize(@Nullable TriggerAction a) {
        Kind k = a == null ? null : KINDS.get(a.kind);
        if (k == null) {
            return null;
        }
        Map<String, String> out = new LinkedHashMap<>();
        for (Field f : k.fields) {
            out.put(f.key, clean(f, a.has(f.key) ? a.get(f.key) : f.def));
        }
        return new TriggerAction(k.id, out);
    }

    static String clean(Field f, String raw) {
        String v = raw == null ? "" : raw;
        return switch (f.type) {
            case NUMBER, SLIDER -> {
                double d = parse(v, parse(f.def, f.min));
                yield format(Math.max(f.min, Math.min(f.max, d)));
            }
            case TEXT, LONG_TEXT, HIDDEN -> {
                String t = text(v, f.maxLength);
                yield f.key.equals("commande") ? t.replaceFirst("^/+", "") : t;
            }
            case CHOICE -> f.choices.contains(v) ? v : f.def;
            case TOGGLE -> v.equals("true") || v.equals("false") ? v : f.def;
            case SOUND, EFFECT, ITEM, PARTICLE -> exists(v, f.type) ? ResourceLocation.parse(v.trim()).toString() : f.def;
            case POS -> {
                BlockPos p = pos(v);
                yield p == null ? "" : p.getX() + " " + p.getY() + " " + p.getZ();
            }
            case MUSIC -> HASH.matcher(v).matches() ? v : "";
        };
    }

    /** Whether {@code id} names a sound, an effect, an item (not air) or a particle without options, as {@code type} asks. */
    public static boolean exists(String id, Type type) {
        ResourceLocation rl = ResourceLocation.tryParse(id.trim());
        if (rl == null) {
            return false;
        }
        return switch (type) {
            case SOUND -> BuiltInRegistries.SOUND_EVENT.containsKey(rl);
            case EFFECT -> BuiltInRegistries.MOB_EFFECT.containsKey(rl);
            case ITEM -> BuiltInRegistries.ITEM.containsKey(rl) && BuiltInRegistries.ITEM.get(rl) != Items.AIR;
            case PARTICLE -> BuiltInRegistries.PARTICLE_TYPE.get(rl) instanceof SimpleParticleType;
            default -> false;
        };
    }

    /** A text as kept: no control characters nor formatting codes, on one line, trimmed, at most {@code max} long. */
    static String text(String s, int max) {
        StringBuilder b = new StringBuilder(Math.min(s.length(), max + 8));
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\n' || c == '\r' || c == '\t') {
                b.append(' ');
            } else if (c >= ' ' && c != 127 && c != '§') {
                b.append(c);
            }
        }
        String t = b.toString().strip();
        return t.length() > max ? t.substring(0, max) : t;
    }

    /** "x y z" as a position within the world's bounds, or null. */
    @Nullable
    public static BlockPos pos(String s) {
        String[] w = s.trim().split("\\s+");
        if (w.length != 3) {
            return null;
        }
        try {
            int x = Integer.parseInt(w[0]), y = Integer.parseInt(w[1]), z = Integer.parseInt(w[2]);
            if (Math.abs(x) > 30_000_000 || Math.abs(z) > 30_000_000 || y < -2048 || y > 4096) {
                return null;
            }
            return new BlockPos(x, y, z);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static double parse(String s, double fallback) {
        try {
            double d = Double.parseDouble(s.trim().replace(',', '.'));
            return Double.isFinite(d) ? d : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /** A number as kept and shown: whole if it is, else with at most two decimals. */
    public static String format(double d) {
        if (d == Math.rint(d) && Math.abs(d) < 1e15) {
            return String.valueOf((long) d);
        }
        String s = String.format(Locale.ROOT, "%.2f", d);
        s = s.replaceAll("0+$", "");
        return s.endsWith(".") ? s.substring(0, s.length() - 1) : s;
    }

    // ---------------------------------------------------------------- the first version's steps

    /**
     * A step written the first version's way ("son rire", "brouillard 12", "attendre 3", "commande say hi"...), as a
     * step of today; null if it is not one (it is then left out, as the first version did nothing with it).
     */
    @Nullable
    public static TriggerAction fromLegacy(String line) {
        String a = line.strip();
        int sp = a.indexOf(' ');
        String kind = sp < 0 ? a : a.substring(0, sp), arg = sp < 0 ? "" : a.substring(sp + 1).strip();
        Map<String, String> v = new LinkedHashMap<>();
        switch (kind) {
            case "son" -> v.put("son", arg);
            case "yeux", "lampe" -> {
            }
            case "murmure" -> v.put("texte", arg);
            case "narration" -> {
                v.put("texte", arg);
                v.put("dans_chat", "true");
            }
            case "commande" -> v.put("commande", arg);
            case "attendre" -> v.put("pause", String.valueOf(Math.max(1, firstInt(arg, 1))));
            case "panne", "clignote" -> {
                String[] w = arg.split(" ");
                v.put("rayon_panne", String.valueOf(firstInt(w[0], 24)));
                v.put("duree", String.valueOf(w.length > 1 ? firstInt(w[1], 60) : 60));
                v.put("clignote", String.valueOf(kind.equals("clignote")));
                kind = "panne";
            }
            case "sms" -> {
                int s = arg.indexOf(' ');
                if (s <= 0) {
                    return null;
                }
                v.put("de", arg.substring(0, s));
                v.put("texte", arg.substring(s + 1));
            }
            case "brouillard", "coupure", "sang", "peur", "tremblement" -> v.put("duree", String.valueOf(firstInt(arg, 8)));
            case "flotter" -> v.put("duree", String.valueOf(firstInt(arg, 6)));
            default -> {
                return null;
            }
        }
        return sanitize(new TriggerAction(kind, v));
    }

    private static int firstInt(String s, int fallback) {
        try {
            return Integer.parseInt(s.trim().split(" ")[0]);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    // ---------------------------------------------------------------- read out in a line

    /** The step in one line: its kind, then what matters of it ("Musique : « Pluie » · 80 % · en boucle"). */
    public static MutableComponent summary(TriggerAction a) {
        Kind k = KINDS.get(a.kind);
        if (k == null) {
            return Component.literal(a.kind);
        }
        MutableComponent out = Component.translatable(k.nameKey());
        List<Component> parts = new ArrayList<>();
        for (String m : k.main) {
            boolean ifNotDefault = m.startsWith("?");
            Field f = k.field(ifNotDefault ? m.substring(1) : m);
            if (f == null || !f.shown(a) || ifNotDefault && a.get(f.key).equals(f.def)) {
                continue;
            }
            Component c = value(f, a.get(f.key));
            if (c != null) {
                parts.add(c);
            }
        }
        if (a.kind.equals("musique") && a.get("piste").isEmpty()) {
            parts.add(0, Component.translatable(P + "music.unset"));
        }
        for (int i = 0; i < parts.size(); i++) {
            out.append(i == 0 ? " : " : " · ").append(parts.get(i));
        }
        return out;
    }

    /** One setting's value as read in a summary or a form (null: nothing worth showing). */
    @Nullable
    public static Component value(Field f, String v) {
        return switch (f.type) {
            case NUMBER, SLIDER -> Component.translatable(P + "unit." + (f.unit.isEmpty() ? "none" : f.unit), format(parse(v, 0)));
            case TEXT, LONG_TEXT, HIDDEN -> v.isBlank() ? null : Component.literal("« " + shorten(v, 30) + " »");
            case CHOICE -> Component.translatable(f.choiceKey(v));
            case TOGGLE -> v.equals("true") ? Component.translatable(f.labelKey()) : null;
            case SOUND, PARTICLE -> {
                ResourceLocation rl = ResourceLocation.tryParse(v);
                yield rl == null ? null : Component.literal(rl.getNamespace().equals("minecraft") ? rl.getPath() : rl.toString());
            }
            case EFFECT -> {
                ResourceLocation rl = ResourceLocation.tryParse(v);
                MobEffect e = rl == null ? null : BuiltInRegistries.MOB_EFFECT.get(rl);
                yield e == null ? Component.literal(v) : Component.translatable(e.getDescriptionId());
            }
            case ITEM -> {
                ResourceLocation rl = ResourceLocation.tryParse(v);
                Item i = rl == null ? Items.AIR : BuiltInRegistries.ITEM.get(rl);
                yield i == Items.AIR ? Component.literal(v) : Component.translatable(i.getDescriptionId());
            }
            case POS -> v.isBlank() ? Component.translatable(P + "pos.unset") : Component.literal(v);
            case MUSIC -> null;
        };
    }

    public static String shorten(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }

    /** Whether this particle type takes no options of its own (so that a trigger can send it as it is). */
    public static boolean simpleParticle(ParticleType<?> t) {
        return t instanceof SimpleParticleType;
    }
}
