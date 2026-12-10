package com.waylays.arcanes.rp.triggers;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * One step of a zone trigger: its kind ({@link TriggerActions.Kind#id()}) and its settings, each by name as plain text
 * (a number, a word from a list, a sound's id...). Plain text keeps the save and the packets the same for every kind:
 * a kind added later, or a setting added to a kind, needs nothing new to be kept, and a setting missing from an older
 * save simply reads as its default.
 */
public final class TriggerAction {
    /** The most settings one step carries (the largest kind has about ten). */
    static final int MAX_VALUES = 24;
    /** The longest a setting's name and its value may be, on the wire and in the save. */
    static final int KEY_MAX = 32, VALUE_MAX = 600;

    public final String kind;
    private final Map<String, String> values;

    public TriggerAction(String kind, Map<String, String> values) {
        this.kind = kind;
        this.values = new LinkedHashMap<>(values);
    }

    public TriggerAction(String kind) {
        this(kind, Map.of());
    }

    /** The setting {@code key}, or its default for this kind when it was never set ("" if the kind has no such field). */
    public String get(String key) {
        String v = values.get(key);
        if (v != null) {
            return v;
        }
        TriggerActions.Kind k = TriggerActions.kind(kind);
        TriggerActions.Field f = k == null ? null : k.field(key);
        return f == null ? "" : f.def();
    }

    public boolean has(String key) {
        return values.containsKey(key);
    }

    /** The settings that were set, in order. */
    public Map<String, String> values() {
        return Collections.unmodifiableMap(values);
    }

    /** This step with {@code key} set to {@code value}. */
    public TriggerAction with(String key, String value) {
        Map<String, String> v = new LinkedHashMap<>(values);
        v.put(key, value);
        return new TriggerAction(kind, v);
    }

    /** The setting {@code key} as a number ({@code fallback} if it is not one). */
    public double number(String key, double fallback) {
        try {
            return Double.parseDouble(get(key).trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public boolean flag(String key) {
        return "true".equals(get(key));
    }

    // ---------------------------------------------------------------- kept with the world, sent over the wire

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Kind", kind);
        CompoundTag v = new CompoundTag();
        values.forEach(v::putString);
        tag.put("Values", v);
        return tag;
    }

    static TriggerAction load(CompoundTag tag) {
        Map<String, String> v = new LinkedHashMap<>();
        CompoundTag values = tag.getCompound("Values");
        for (String k : values.getAllKeys()) {
            v.put(k, values.getString(k));
        }
        return new TriggerAction(tag.getString("Kind"), v);
    }

    void write(FriendlyByteBuf buf) {
        buf.writeUtf(kind, KEY_MAX);
        int n = Math.min(MAX_VALUES, values.size());
        buf.writeVarInt(n);
        int i = 0;
        for (Map.Entry<String, String> e : values.entrySet()) {
            if (i++ >= n) {
                break;
            }
            buf.writeUtf(cut(e.getKey(), KEY_MAX), KEY_MAX);
            buf.writeUtf(cut(e.getValue(), VALUE_MAX), VALUE_MAX);
        }
    }

    static TriggerAction read(FriendlyByteBuf buf) {
        String kind = buf.readUtf(KEY_MAX);
        int n = buf.readVarInt();
        if (n < 0 || n > MAX_VALUES) {
            throw new IllegalArgumentException("a trigger step with " + n + " settings");
        }
        Map<String, String> v = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            v.put(buf.readUtf(KEY_MAX), buf.readUtf(VALUE_MAX));
        }
        return new TriggerAction(kind, v);
    }

    private static String cut(String s, int max) {
        return s.length() > max ? s.substring(0, max) : s;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof TriggerAction a && a.kind.equals(kind) && a.values.equals(values);
    }

    @Override
    public int hashCode() {
        return Objects.hash(kind, values);
    }

    @Override
    public String toString() {
        return kind + values;
    }
}
