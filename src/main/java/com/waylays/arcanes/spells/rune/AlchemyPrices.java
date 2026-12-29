package com.waylays.arcanes.spells.rune;

import com.waylays.arcanes.rp.OpCommands;
import com.mojang.brigadier.context.CommandContext;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.rune.AlchemyRite;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.spells.SpellUtil;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.List;

/**
 * What the runes of Alchemy do to people over time, and what they cost.
 * <ul>
 * <li>The void of the Portal of Judgement: the one swallowed is held out of the world (high above it, out of sight),
 * suffocating, then put back where they stood. Kept on them (with the world), so a restart or a log-out never leaves
 * anyone up there.</li>
 * <li>The Philosopher's Stone's hold breaks when its caster has taken enough blows.</li>
 * <li>/arcanes pardonrunes (staff): takes away the prices of the runes of Alchemy (the Arcane Dome's ten minutes without magic,
 * the Philosopher's Stone's blindness, the void).</li>
 * </ul>
 * The Arcane Dome's price itself (no magic at all for a while, in real time, saved) is kept by {@link RuneDebts}.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class AlchemyPrices {
    /** Where the void keeps the one it swallowed: their way back, until when, by whom, how hard it chokes. */
    public static final String VOID = ArcanesOublies.MODID + ":judgement_void";
    /** How far above the world's top the void holds its victims. */
    private static final int ABOVE = 48;

    private AlchemyPrices() {}

    // ---------------------------------------------------------------- the void

    /** Whether {@code e} is held by the void now. */
    public static boolean inVoid(LivingEntity e) {
        return e.hasEffect(ModEffects.VOID_BOUND) || (e instanceof Player p && p.getPersistentData().contains(VOID));
    }

    /** Where the void holds {@code e}: straight above where it stood, over the world's top (its chunk stays loaded). */
    private static Vec3 voidSpot(LivingEntity e, CompoundTag t) {
        return new Vec3(t.getDouble("X"), e.level().getMaxBuildHeight() + ABOVE, t.getDouble("Z"));
    }

    /**
     * {@code e} is swallowed by the void for {@code ticks}: it chokes, {@code perSecond} damage a second, then is put
     * back at {@code back}.
     */
    public static void swallow(LivingEntity e, @Nullable LivingEntity caster, @Nullable AbstractSpell spell, Vec3 back, int ticks, float perSecond) {
        if (e.level().isClientSide || inVoid(e)) {
            return;
        }
        e.stopRiding();
        e.ejectPassengers();
        CompoundTag t = new CompoundTag();
        t.putDouble("X", back.x);
        t.putDouble("Y", back.y);
        t.putDouble("Z", back.z);
        t.putLong("Until", e.level().getGameTime() + ticks);
        t.putFloat("Damage", perSecond);
        t.putBoolean("NoGravity", e.isNoGravity());
        if (caster != null) {
            t.putUUID("Caster", caster.getUUID());
        }
        e.getPersistentData().put(VOID, t);
        e.addEffect(new MobEffectInstance(ModEffects.VOID_BOUND, ticks + 10, 0, false, false, true));
        SpellUtil.particles(e.level(), ParticleTypes.REVERSE_PORTAL, e.getX(), e.getY() + e.getBbHeight() * .5, e.getZ(), 30, .3, .6, .3, .05);
        if (!(e instanceof Player)) {
            e.setNoGravity(true);
        }
        Vec3 spot = voidSpot(e, t);
        e.teleportTo(spot.x, spot.y, spot.z);
        e.setDeltaMovement(Vec3.ZERO);
    }

    /** The void lets {@code e} go: back where it stood, unharmed by the fall. */
    public static void release(LivingEntity e) {
        CompoundTag t = e.getPersistentData().getCompound(VOID);
        e.getPersistentData().remove(VOID);
        e.removeEffect(ModEffects.VOID_BOUND);
        if (t.isEmpty()) {
            return;
        }
        if (!(e instanceof Player)) {
            e.setNoGravity(t.getBoolean("NoGravity"));
        }
        e.teleportTo(t.getDouble("X"), t.getDouble("Y"), t.getDouble("Z"));
        e.setDeltaMovement(Vec3.ZERO);
        e.resetFallDistance();
        e.setAirSupply(e.getMaxAirSupply());
        e.level().playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1, .6f);
        SpellUtil.particles(e.level(), ParticleTypes.REVERSE_PORTAL, e.getX(), e.getY() + e.getBbHeight() * .5, e.getZ(), 30, .3, .6, .3, .1);
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LivingEntity e) || e.level().isClientSide) {
            return;
        }
        // The players are looked at once a second even without the effect (milk, a restart); the others carry it
        boolean marked = e.hasEffect(ModEffects.VOID_BOUND);
        if (!marked && !(e instanceof Player && e.tickCount % 20 == 0)) {
            return;
        }
        CompoundTag t = e.getPersistentData().getCompound(VOID);
        if (t.isEmpty()) {
            if (marked) {
                e.removeEffect(ModEffects.VOID_BOUND);
            }
            return;
        }
        long now = e.level().getGameTime();
        long until = t.getLong("Until");
        if (!marked || now >= until || until - now > 20 * 60) {
            release(e);
            return;
        }
        // Held where the void keeps it, choking
        Vec3 spot = voidSpot(e, t);
        if (e.position().distanceToSqr(spot) > .36) {
            e.teleportTo(spot.x, spot.y, spot.z);
        }
        e.setDeltaMovement(Vec3.ZERO);
        e.resetFallDistance();
        e.setAirSupply(Math.max(-19, e.getAirSupply() - 12));
        if ((until - now) % 20 == 0) {
            choke(e, t);
        }
    }

    private static void choke(LivingEntity e, CompoundTag t) {
        float amount = Math.max(1, t.getFloat("Damage"));
        Entity caster = t.hasUUID("Caster") && e.level() instanceof ServerLevel sl ? sl.getEntity(t.getUUID("Caster")) : null;
        e.invulnerableTime = 0;
        if (caster instanceof LivingEntity c) {
            DamageSources.applyDamage(e, amount, SpellUtil.damageSource(com.waylays.arcanes.registry.ModSpells.JUDGEMENT_PORTAL.get(), c, c));
        } else {
            e.hurt(e.damageSources().drown(), amount);
        }
    }

    /** One who dies in the void falls back where they stood (and what they carried with them). */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity e = event.getEntity();
        if (!e.level().isClientSide && e.getPersistentData().contains(VOID)) {
            release(e);
        }
    }

    // ---------------------------------------------------------------- the Philosopher's Stone's hold

    /** A blow on the caster of a Philosopher's Stone loosens its hold (falls, poison and their own lightning are not blows). */
    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        LivingEntity e = event.getEntity();
        Entity by = event.getSource().getEntity();
        if (!e.level().isClientSide && event.getNewDamage() > 0 && by != null && by != e) {
            AlchemyRite.blowTaken(e);
        }
    }

    // ---------------------------------------------------------------- the staff's pardon

    /** Every price of the runes of Alchemy taken off {@code p}: no more lock, no more blindness, out of the void. */
    public static void pardon(ServerPlayer p) {
        RuneDebts.data(p.server).forgive(p.getUUID());
        p.removeEffect(ModEffects.STONE_PRICE);
        p.removeEffect(net.minecraft.world.effect.MobEffects.BLINDNESS);
        if (p.getPersistentData().contains(VOID)) {
            release(p);
        }
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        OpCommands.op(event.getDispatcher(), Commands.literal("pardonrunes").requires(s -> s.hasPermission(2))
                .executes(c -> pardon(c, List.of(c.getSource().getPlayerOrException())))
                .then(Commands.argument("joueurs", EntityArgument.players())
                        .executes(c -> pardon(c, EntityArgument.getPlayers(c, "joueurs")))));
    }

    private static int pardon(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> players) {
        for (ServerPlayer p : players) {
            pardon(p);
            c.getSource().sendSuccess(() -> Component.translatable("rp.arcanes_oublies.rune_pardon", p.getDisplayName()), true);
        }
        return players.size();
    }
}
