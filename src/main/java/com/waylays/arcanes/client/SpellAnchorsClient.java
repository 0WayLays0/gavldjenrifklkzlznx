package com.waylays.arcanes.client;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.network.SpellAnchors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.Collections;
import java.util.Iterator;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Client: the spell effects stuck to an entity. Each is put back onto its entity once every entity has moved this tick,
 * so it moves with it exactly instead of a tick behind.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class SpellAnchorsClient {
    private static final Set<SpellEffectEntity> STUCK = Collections.newSetFromMap(new WeakHashMap<>());

    private SpellAnchorsClient() {}

    public static void anchor(SpellAnchors.Anchor anchor) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && level.getEntity(anchor.effectId()) instanceof SpellEffectEntity effect) {
            effect.setClientAnchor(anchor.anchorId(), anchor.rise());
            if (anchor.anchorId() >= 0) {
                STUCK.add(effect);
                effect.glueToAnchor();
            } else {
                STUCK.remove(effect);
            }
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (STUCK.isEmpty()) {
            return;
        }
        for (Iterator<SpellEffectEntity> it = STUCK.iterator(); it.hasNext(); ) {
            SpellEffectEntity effect = it.next();
            if (effect.isRemoved() || effect.level() != Minecraft.getInstance().level) {
                it.remove();
            } else {
                effect.glueToAnchor();
            }
        }
    }
}
