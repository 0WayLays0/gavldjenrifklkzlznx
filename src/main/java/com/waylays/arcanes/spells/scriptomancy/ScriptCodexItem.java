package com.waylays.arcanes.spells.scriptomancy;

import io.redspace.ironsspellbooks.item.SpellBook;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * The Codex of Scriptomancy: the school's spellbook (right-click equips it). It is no longer written in.
 */
public class ScriptCodexItem extends SpellBook {
    public ScriptCodexItem(int slots, Properties properties) {
        super(slots, properties);
    }
}
