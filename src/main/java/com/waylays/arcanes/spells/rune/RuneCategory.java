package com.waylays.arcanes.spells.rune;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * The four kinds of Rune Magic spell, each its own part of the creative tab (as Stellar Fire has its heats) and a line
 * in the spell's tooltip: those that shield, those that strike, those that help, and Alchemy, the runes of equivalent
 * exchange, very strong and always paid for.
 */
public enum RuneCategory {
    DEFENSIVE(0x8FA0FF, "rune_aegis"),
    OFFENSIVE(0xFF4FA8, "rune_rupture"),
    SUPPORT(0x8CF0C0, "soul_link"),
    ALCHEMY(0xF0C060, "arcane_dome");

    /** Its colour, in the tab and the tooltip. */
    public final int color;
    /** The spell whose icon stands for it in the tab. */
    public final String iconSpell;

    RuneCategory(int color, String iconSpell) {
        this.color = color;
        this.iconSpell = iconSpell;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Its name ("Défensive", "Offensive", "Soutien", "Alchimie"). */
    public Component title() {
        return Component.translatable("gui." + ArcanesOublies.MODID + ".rune.category." + id());
    }
}
