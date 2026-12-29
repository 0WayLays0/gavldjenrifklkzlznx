package com.waylays.arcanes.rp.medical;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The effects the consequences put on the players who carry them (set with {@code /arcanes seteffetconséquence}).
 * <ul>
 * <li>An effect of 0 seconds lasts as long as the consequence is carried: checked every second, it comes back if it is
 * taken away (milk, death) and goes when the last consequence giving it is healed or taken away. Kept up a few seconds
 * at a time, "ambient" (like a beacon's), so that it ends soon even if the server stops before taking it away.</li>
 * <li>No particles: an effect given from a screen shows its icon only.</li>
 * <li>An effect of more seconds is put on once, when the consequence is given to a player who is online.</li>
 * <li>An effect may start only after the consequence has been carried a while (its carrier online): a bleeding gets
 * worse and worse. A death starts that time over.</li>
 * </ul>
 * When several consequences give the same lasting effect, the highest level counts. An effect a player has from
 * elsewhere (a potion) at a higher level, or the same level for longer, is left as it is.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class ConsequenceEffects {
    /** How long a lasting effect is put on for, and how low it may run before it is put on again (ticks). */
    static final int LAST = 300, RENEW = 240;

    /** The lasting effects each player was last given here, and at which amplifier (to take away only what was given here). */
    private static final Map<UUID, Map<Holder<MobEffect>, Integer>> GIVEN = new ConcurrentHashMap<>();

    /** A broken bone's effect: another mod's Bone Fracture when one is there (Born in Chaos has one), this mod's own otherwise. */
    public static final String BONE_FRACTURE = ArcanesOublies.MODID + ":bone_fracture";
    private static Holder<MobEffect> boneFracture;

    private ConsequenceEffects() {}

    private static Holder<MobEffect> boneFracture() {
        if (boneFracture == null) {
            boneFracture = BuiltInRegistries.MOB_EFFECT.holders().filter(h -> h.key().location().getPath().equals("bone_fracture")
                            && !h.key().location().getNamespace().equals(ArcanesOublies.MODID)).findFirst()
                    .orElseGet(() -> BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse(BONE_FRACTURE)).orElseThrow());
        }
        return boneFracture;
    }

    /** The effect {@code id} names, or null. */
    public static Holder<MobEffect> holder(String id) {
        if (BONE_FRACTURE.equals(id)) {
            return boneFracture();
        }
        ResourceLocation rl = ResourceLocation.tryParse(id);
        return rl == null ? null : BuiltInRegistries.MOB_EFFECT.getHolder(rl).orElse(null);
    }

    /** The lasting effects {@code p}'s consequences give by now, each at its highest amplifier. */
    static Map<Holder<MobEffect>, Integer> wanted(Consequences.Data data, UUID id) {
        Map<Holder<MobEffect>, Integer> out = new HashMap<>();
        for (Consequences.Entry e : data.people.getOrDefault(id, List.of())) {
            for (Consequences.Effect effect : data.effects.get(Consequences.Kind.of(e.kind()).ordinal())) {
                Holder<MobEffect> h = effect.lasting() && e.age() >= effect.after() ? holder(effect.id()) : null;
                if (h != null) {
                    out.merge(h, effect.level() - 1, Math::max);
                }
            }
        }
        return out;
    }

    /** {@code p} given the lasting effects of the consequences they carry, and no longer those of ones they no longer carry. */
    public static void sync(ServerPlayer p) {
        Consequences.Data data = Consequences.data(p.server);
        Map<Holder<MobEffect>, Integer> before = GIVEN.getOrDefault(p.getUUID(), Map.of());
        if (before.isEmpty() && !data.anyLasting()) {
            return;
        }
        Map<Holder<MobEffect>, Integer> now = wanted(data, p.getUUID());
        // What was given here and is no longer wanted (or wanted lower) is taken away, if it is still the one given here
        before.forEach((h, amp) -> {
            Integer still = now.get(h);
            if (still == null || still < amp) {
                MobEffectInstance on = p.getEffect(h);
                if (on != null && on.isAmbient() && on.getAmplifier() == amp && !on.isInfiniteDuration() && on.getDuration() <= LAST) {
                    p.removeEffect(h);
                }
            }
        });
        now.forEach((h, amp) -> {
            MobEffectInstance on = p.getEffect(h);
            if (on == null || on.getAmplifier() < amp || on.getAmplifier() == amp && !on.isInfiniteDuration() && on.getDuration() < RENEW) {
                p.addEffect(new MobEffectInstance(h, LAST, amp, true, false, true));
            }
        });
        if (now.isEmpty()) {
            GIVEN.remove(p.getUUID());
        } else {
            GIVEN.put(p.getUUID(), now);
        }
    }

    /** {@code p} has carried a consequence of {@code kind} for {@code age} seconds (0: just given it): the effects it gives once, then, for their seconds. */
    public static void given(ServerPlayer p, Consequences.Kind kind, int age) {
        for (Consequences.Effect effect : Consequences.data(p.server).effects.get(kind.ordinal())) {
            Holder<MobEffect> h = effect.lasting() || effect.after() != age ? null : holder(effect.id());
            if (h != null) {
                p.addEffect(new MobEffectInstance(h, effect.seconds() * 20, effect.level() - 1, false, false, true));
            }
        }
    }

    /** Every second, for each player alive: their consequences a second older, the lasting effects kept up. */
    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer p && p.tickCount % 20 == 7 && p.isAlive()) {
            Consequences.age(p, 1);
            sync(p);
        }
    }

    /** Back from death: what comes with time starts over. */
    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && !event.isEndConquered()) {
            Consequences.data(p.server).young(p.getUUID());
        }
    }

    @SubscribeEvent
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        GIVEN.remove(event.getEntity().getUUID());
    }
}
