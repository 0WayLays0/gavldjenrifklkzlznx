package com.waylays.arcanes.client.render.steam;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** The metals and enamels of Arcane Steampunk: a texture (tools/steam_assets.py) and a tint. */
public record Metal(ResourceLocation texture, int tint) {
    /** Violet shells framed in gold; bands of the same; gold worked all over; square enamelled plates; wine leather and gold; round violet stones. */
    static final Metal LIMB = own("limb"), LAME = own("lame"), CHASED = own("chased"), PLATE = own("plate"), TOME = own("tome"), GEM = own("gem");
    /** Plain metals, and the turned faces of wheels. */
    static final Metal GOLD = plain(0xFFE9B252), BRASS = plain(0xFFCB9148), BRONZE = plain(0xFFA8683A), COPPER = plain(0xFFD97F52), STEEL = plain(0xFFA9A3B8), IRON = plain(0xFF4C4656),
            GOLD_DIAL = dial(0xFFF0BE62), BRASS_DIAL = dial(0xFFCB9148), BRONZE_DIAL = dial(0xFFA8683A), COPPER_DIAL = dial(0xFFD97F52), IRON_DIAL = dial(0xFF5C5464);
    /** The runes and circuits of light. */
    static final ResourceLocation CIRCUIT = tex("circuit"), SCRIPT = tex("script");
    /** The violet of its power, and of its brightest; the gold of its sparks; the white of its steam. */
    static final int POWER = 0xA55CFF, BRIGHT = 0xE6C8FF, SPARK = 0xFFC46A, STEAM = 0xE8E4EC;

    static ResourceLocation tex(String name) {
        return ArcanesOublies.id("textures/entity/steam/" + name + ".png");
    }

    private static Metal own(String name) {
        return new Metal(tex(name), 0xFFFFFFFF);
    }

    /** Brushed metal of that tint. */
    public static Metal plain(int tint) {
        return new Metal(tex("brushed"), tint);
    }

    private static Metal dial(int tint) {
        return new Metal(tex("dial"), tint);
    }

    /** The tint that makes enamel glow from within, {@code k} (0 to 1). */
    public static int lit(float k) {
        return Mth.clamp(Math.round(255 * (1 - k)), 0, 255) << 24 | 0xFFFFFF;
    }
}
