package com.waylays.arcanes.rp.holo;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

/** One hologram: where it is, what it shows, how it looks. Kept and sent as a tag; whatever comes from outside goes through {@link #read}, which keeps every setting in its bounds. */
public final class Holo {
    /** Words; a thing (blocks too); a creature; a player, by their name. */
    public enum Kind { TEXT, ITEM, CREATURE, PLAYER }

    /** Turned to whoever looks; still; turning on itself. */
    public static final int TURN_VIEWER = 0, TURN_FIXED = 1, TURN_SPIN = 2, TURNS = 3;
    /** Still; typed letter by letter; all the colours in turn; beating. */
    public static final int ANIM_NONE = 0, ANIM_TYPED = 1, ANIM_RAINBOW = 2, ANIM_PULSE = 3, ANIMS = 4;
    public static final int NAME_MAX = 32, LINES_MAX = 60, LINE_MAX = 200;
    /** A line with only this on it: what follows is the next page. */
    public static final String PAGE = "---";

    public String name = "", dim = "minecraft:overworld", what = "", command = "";
    public double x, y, z;
    public float yaw, size = 1, alpha = 1;
    public Kind kind = Kind.TEXT;
    public List<String> lines = new ArrayList<>();
    /** The very thing shown (its enchantments, its dye...), if it was taken from a hand; else {@link #what} is its id. */
    public CompoundTag item = new CompoundTag();
    public int color = 0xFFFFFF, turn, anim, range = 48, page = 5;
    public boolean projection, beam, back = true, through, bob, on = true;

    public Vec3 at() {
        return new Vec3(x, y, z);
    }

    /** Whether {@code name} can be one: letters, digits, - and _. */
    public static boolean named(String name) {
        return !name.isEmpty() && name.length() <= NAME_MAX && name.chars().allMatch(c -> Character.isLetterOrDigit(c) || c == '_' || c == '-');
    }

    public CompoundTag write() {
        CompoundTag t = new CompoundTag();
        t.putString("name", name);
        t.putString("dim", dim);
        t.putString("what", what);
        t.putString("command", command);
        t.putDouble("x", x);
        t.putDouble("y", y);
        t.putDouble("z", z);
        t.putFloat("yaw", yaw);
        t.putFloat("size", size);
        t.putFloat("alpha", alpha);
        t.putInt("kind", kind.ordinal());
        ListTag all = new ListTag();
        lines.forEach(l -> all.add(StringTag.valueOf(l)));
        t.put("lines", all);
        t.put("item", item.copy());
        t.putInt("color", color);
        t.putInt("turn", turn);
        t.putInt("anim", anim);
        t.putInt("range", range);
        t.putInt("page", page);
        t.putBoolean("projection", projection);
        t.putBoolean("beam", beam);
        t.putBoolean("back", back);
        t.putBoolean("through", through);
        t.putBoolean("bob", bob);
        t.putBoolean("on", on);
        return t;
    }

    public static Holo read(CompoundTag t) {
        Holo h = new Holo();
        h.name = cut(t.getString("name"), NAME_MAX);
        h.dim = cut(t.getString("dim"), 128);
        h.what = cut(t.getString("what"), 128);
        h.command = cut(t.getString("command"), LINE_MAX);
        h.x = finite(t.getDouble("x"), 3.0E7);
        h.y = finite(t.getDouble("y"), 4096);
        h.z = finite(t.getDouble("z"), 3.0E7);
        h.yaw = Mth.wrapDegrees((float) finite(t.getFloat("yaw"), 1.0E6));
        h.size = bounded(t.getFloat("size"), .1f, 12);
        h.alpha = bounded(t.getFloat("alpha"), .1f, 1);
        h.kind = Kind.values()[Mth.clamp(t.getInt("kind"), 0, Kind.values().length - 1)];
        ListTag all = t.getList("lines", Tag.TAG_STRING);
        for (int i = 0; i < Math.min(all.size(), LINES_MAX); i++) {
            h.lines.add(cut(all.getString(i), LINE_MAX));
        }
        h.item = t.getCompound("item").copy();
        h.color = t.getInt("color") & 0xFFFFFF;
        h.turn = Mth.clamp(t.getInt("turn"), 0, TURNS - 1);
        h.anim = Mth.clamp(t.getInt("anim"), 0, ANIMS - 1);
        h.range = Mth.clamp(t.getInt("range"), 4, 160);
        h.page = Mth.clamp(t.getInt("page"), 1, 120);
        h.projection = t.getBoolean("projection");
        h.beam = t.getBoolean("beam");
        h.back = t.getBoolean("back");
        h.through = t.getBoolean("through");
        h.bob = t.getBoolean("bob");
        h.on = t.getBoolean("on");
        return h;
    }

    private static String cut(String s, int most) {
        return s.length() > most ? s.substring(0, most) : s;
    }

    private static double finite(double v, double most) {
        return Double.isFinite(v) ? Mth.clamp(v, -most, most) : 0;
    }

    private static float bounded(float v, float least, float most) {
        return Float.isFinite(v) ? Mth.clamp(v, least, most) : 1;
    }

    /** The lines, page by page; there is always one. */
    public List<List<String>> pages() {
        List<List<String>> out = new ArrayList<>();
        out.add(new ArrayList<>());
        for (String l : lines) {
            if (l.trim().equals(PAGE)) {
                out.add(new ArrayList<>());
            } else {
                out.get(out.size() - 1).add(l);
            }
        }
        out.removeIf(List::isEmpty);
        return out.isEmpty() ? List.of(List.of("")) : out;
    }

    /** A line as it is read: {@code &a}, {@code &l}... colour and shape it as in the game's own codes, {@code &#RRGGBB} gives any colour, {@code &&} is an ampersand. */
    public static Component styled(String line, UnaryOperator<String> words) {
        MutableComponent out = Component.empty();
        StringBuilder run = new StringBuilder();
        Style style = Style.EMPTY;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            Style next = null;
            if (c == '&' && i + 1 < line.length()) {
                char code = line.charAt(i + 1);
                if (code == '&') {
                    run.append('&');
                    i++;
                    continue;
                }
                if (code == '#' && i + 7 < line.length() && line.substring(i + 2, i + 8).matches("[0-9a-fA-F]{6}")) {
                    next = Style.EMPTY.withColor(Integer.parseInt(line.substring(i + 2, i + 8), 16));
                    i += 7;
                } else {
                    ChatFormatting f = ChatFormatting.getByCode(Character.toLowerCase(code));
                    if (f != null) {
                        next = f == ChatFormatting.RESET ? Style.EMPTY : style.applyLegacyFormat(f);
                        i++;
                    }
                }
            }
            if (next == null) {
                run.append(c);
                continue;
            }
            if (!run.isEmpty()) {
                out.append(Component.literal(words.apply(run.toString())).withStyle(style));
                run.setLength(0);
            }
            style = next;
        }
        if (!run.isEmpty()) {
            out.append(Component.literal(words.apply(run.toString())).withStyle(style));
        }
        return out;
    }
}
