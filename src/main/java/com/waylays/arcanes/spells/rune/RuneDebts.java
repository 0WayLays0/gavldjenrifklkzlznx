package com.waylays.arcanes.spells.rune;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.rune.RuneArt;
import com.waylays.arcanes.registry.ModSchools;
import io.redspace.ironsspellbooks.api.events.SpellPreCastEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What the runes of Alchemy cost, and the runes that answer blows. The price of a great rune is a debt the caster
 * carries in real time (it runs on while they are away): maximum health taken for so many hours, and for the Arcane
 * Dome no spell at all for a while (fighting moves stay, they are not magic). Kept with the world, by player.
 * <p>
 * Also here: the Counter Rune takes the first blow its bearer is dealt and answers it; a Soul Link moves half of what
 * its ally is dealt onto the caster; the Philosopher's Rune keeps its bearer from dying once.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class RuneDebts {
    /** The maximum health taken by the debts, on the player's health. */
    private static final ResourceLocation MODIFIER = ArcanesOublies.id("rune_debt");
    /** Where the Philosopher's Rune keeps the game tick its ward ends at, on its bearer. */
    public static final String WARD = ArcanesOublies.MODID + ":philosopher_ward";
    private static final long HOUR = 3_600_000L;

    /** A debt: which rune, the health it takes and until when, and until when no spell can be cast (milliseconds since 1970). */
    public record Debt(String source, int health, long healthUntil, long lockUntil) {}

    private RuneDebts() {}

    public static final class Data extends SavedData {
        final Map<UUID, List<Debt>> debts = new HashMap<>();

        public List<Debt> of(UUID id) {
            return List.copyOf(debts.getOrDefault(id, List.of()));
        }

        void add(UUID id, Debt d) {
            debts.computeIfAbsent(id, k -> new ArrayList<>()).add(d);
            setDirty();
        }

        /** Those paid off by now taken away. */
        void settle(long now) {
            boolean changed = false;
            for (var it = debts.values().iterator(); it.hasNext(); ) {
                List<Debt> list = it.next();
                changed |= list.removeIf(d -> d.healthUntil() <= now && d.lockUntil() <= now);
                if (list.isEmpty()) {
                    it.remove();
                    changed = true;
                }
            }
            if (changed) {
                setDirty();
            }
        }

        /** Every debt of {@code id} forgiven (the staff, the tests). */
        public void forgive(UUID id) {
            if (debts.remove(id) != null) {
                setDirty();
            }
        }

        public static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data d = new Data();
            CompoundTag all = tag.getCompound("Debts");
            for (String k : all.getAllKeys()) {
                try {
                    UUID id = UUID.fromString(k);
                    List<Debt> list = new ArrayList<>();
                    for (Tag t : all.getList(k, Tag.TAG_COMPOUND)) {
                        CompoundTag c = (CompoundTag) t;
                        list.add(new Debt(c.getString("Source"), c.getInt("Health"), c.getLong("HealthUntil"), c.getLong("LockUntil")));
                    }
                    if (!list.isEmpty()) {
                        d.debts.put(id, list);
                    }
                } catch (IllegalArgumentException e) {
                    ArcanesOublies.LOGGER.warn("A rune debt with a bad player id was left out: {}", k);
                }
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            CompoundTag all = new CompoundTag();
            debts.forEach((id, list) -> {
                ListTag l = new ListTag();
                for (Debt d : list) {
                    CompoundTag c = new CompoundTag();
                    c.putString("Source", d.source());
                    c.putInt("Health", d.health());
                    c.putLong("HealthUntil", d.healthUntil());
                    c.putLong("LockUntil", d.lockUntil());
                    l.add(c);
                }
                all.put(id.toString(), l);
            });
            tag.put("Debts", all);
            return tag;
        }
    }

    public static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null),
                ArcanesOublies.MODID + "_rune_debts");
    }

    /** {@code p} takes on a debt for {@code source}: {@code health} maximum health for {@code healthHours}, no spell for {@code lockHours}. */
    public static void charge(ServerPlayer p, String source, int health, double healthHours, double lockHours) {
        long now = System.currentTimeMillis();
        Debt d = new Debt(source, Math.max(0, health), now + (long) (healthHours * HOUR), now + (long) (lockHours * HOUR));
        data(p.server).add(p.getUUID(), d);
        apply(p, now);
    }

    /** The maximum health {@code id} owes now. */
    public static int healthOwed(MinecraftServer server, UUID id, long now) {
        int sum = 0;
        for (Debt d : data(server).of(id)) {
            if (d.healthUntil() > now) {
                sum += d.health();
            }
        }
        return sum;
    }

    /** Until when {@code id} can cast no spell (milliseconds since 1970; in the past if they can). */
    public static long lockedUntil(MinecraftServer server, UUID id) {
        long until = 0;
        for (Debt d : data(server).of(id)) {
            until = Math.max(until, d.lockUntil());
        }
        return until;
    }

    /** The health the debts take, set on {@code p}'s maximum health (never below a heart). */
    static void apply(ServerPlayer p, long now) {
        AttributeInstance max = p.getAttribute(Attributes.MAX_HEALTH);
        if (max == null) {
            return;
        }
        int owed = healthOwed(p.server, p.getUUID(), now);
        AttributeModifier old = max.getModifier(MODIFIER);
        double before = old == null ? 0 : -old.amount();
        double without = max.getValue() + before;
        double take = Math.min(owed, Math.max(0, without - 2));
        if (Math.abs(take - before) < .01) {
            return;
        }
        max.removeModifier(MODIFIER);
        if (take > 0) {
            max.addTransientModifier(new AttributeModifier(MODIFIER, -take, AttributeModifier.Operation.ADD_VALUE));
        } else {
            p.sendSystemMessage(Component.translatable("ui.arcanes_oublies.rune_debt.paid").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        if (p.getHealth() > p.getMaxHealth()) {
            p.setHealth(p.getMaxHealth());
        }
    }

    /** "2 h 05 min", "12 min", "40 s". */
    public static String duration(long millis) {
        long s = Math.max(0, millis / 1000);
        if (s >= 3600) {
            return String.format("%d h %02d min", s / 3600, (s % 3600) / 60);
        }
        return s >= 60 ? (s / 60) + " min" : s + " s";
    }

    // ---------------------------------------------------------------- the debts on the players

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 40 != 0) {
            return;
        }
        long now = System.currentTimeMillis();
        Data d = data(server);
        if (d.debts.isEmpty()) {
            return;
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (d.debts.containsKey(p.getUUID())) {
                apply(p, now);
            }
        }
        d.settle(now);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            apply(p, System.currentTimeMillis());
        }
    }

    /** No spell while the Arcane Dome's price runs (fighting moves are not magic). */
    @SubscribeEvent
    public static void onPreCast(SpellPreCastEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.getSchoolType() == ModSchools.PHYSICAL.get()) {
            return;
        }
        long left = lockedUntil(p.server, p.getUUID()) - System.currentTimeMillis();
        if (left > 0) {
            event.setCanceled(true);
            p.connection.send(new ClientboundSetActionBarTextPacket(Component.translatable("ui.arcanes_oublies.rune_debt.locked", duration(left))
                    .withStyle(ChatFormatting.DARK_PURPLE)));
        }
    }

    // ---------------------------------------------------------------- the runes that answer blows

    /** The Counter Rune waiting on {@code bearer}, if one is. */
    @Nullable
    private static RuneArt counter(LivingEntity bearer) {
        for (RuneArt s : bearer.level().getEntitiesOfClass(RuneArt.class, bearer.getBoundingBox().inflate(4),
                s -> s.waiting() && bearer.getUUID().equals(s.getOwnerUUID()))) {
            return s;
        }
        return null;
    }

    /** A Counter Rune takes the first blow its bearer is dealt (by anyone or anything) and answers whoever dealt it. */
    @SubscribeEvent
    public static void onIncoming(LivingIncomingDamageEvent event) {
        LivingEntity bearer = event.getEntity();
        if (bearer.level().isClientSide || event.getAmount() <= 0) {
            return;
        }
        RuneArt c = counter(bearer);
        if (c != null) {
            event.setCanceled(true);
            c.answer(event.getSource().getEntity() instanceof LivingEntity attacker && attacker != bearer ? attacker : null);
        }
    }

    /** Whether a Soul Link is moving a blow right now (so the caster's half is not moved again). */
    private static boolean moving;

    /** A Soul Link: half of what its ally is dealt goes onto the caster instead. */
    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Pre event) {
        LivingEntity ally = event.getEntity();
        if (moving || ally.level().isClientSide || event.getNewDamage() <= 0) {
            return;
        }
        for (RuneArt s : ally.level().getEntitiesOfClass(RuneArt.class, ally.getBoundingBox().inflate(34),
                s -> s.getKind() == RuneArt.Kind.LINK && s.target() == ally)) {
            if (s.getLivingOwner() instanceof LivingEntity caster && caster.isAlive() && caster != ally) {
                float half = event.getNewDamage() / 2;
                event.setNewDamage(half);
                moving = true;
                try {
                    caster.hurt(ally.damageSources().generic(), half);
                } finally {
                    moving = false;
                }
                return;
            }
        }
    }

    /** The Philosopher's Rune keeps its bearer from dying once while it lasts: they stand again with a little life. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide) {
            return;
        }
        long until = e.getPersistentData().getLong(WARD);
        if (until > e.level().getGameTime()) {
            event.setCanceled(true);
            e.getPersistentData().remove(WARD);
            e.setHealth(Math.max(1, e.getMaxHealth() * .25f));
            e.removeAllEffects();
            e.level().playSound(null, e.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1, 1.2f);
            if (e instanceof ServerPlayer p) {
                p.sendSystemMessage(Component.translatable("ui.arcanes_oublies.philosopher.saved").withStyle(ChatFormatting.GOLD));
            }
        }
    }
}
