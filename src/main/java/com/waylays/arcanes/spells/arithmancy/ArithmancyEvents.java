package com.waylays.arcanes.spells.arithmancy;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.arithmancy.ArithmancyScene;
import com.waylays.arcanes.spells.SpellUtil;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Arithmancy's events: a barrier of Euclid's Theorem taking the blows for whom it shelters; the operator sent to its player; blows counted and added up; and
 * the school's own gift, for whoever has its codex: working out a blow before it lands, and not being there.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class ArithmancyEvents {
    private ArithmancyEvents() {}

    // ---------------------------------------------------------------- the blow seen coming

    /** How far foes count, how much mana each blow foreseen takes, how long before another can be. */
    public static final double SIGHT = 12;
    public static final int FORESIGHT_MANA = 6, FORESIGHT_REST = 20;
    private static final Map<UUID, Integer> FORESEEN = new HashMap<>();

    /** How likely a blow is foreseen with {@code foes} people to work out at once: 40% facing one, 16% two, 10% three, 7% four... */
    public static float foresight(int foes) {
        return foes <= 0 ? 0 : .4f / (float) Math.pow(foes, 1.3);
    }

    private static boolean before(LivingEntity who, Vec3 at) {
        Vec3 to = at.subtract(who.position()).multiply(1, 0, 1), look = who.getLookAngle().multiply(1, 0, 1);
        return to.lengthSqr() < .01 || look.lengthSqr() < 1e-6 || to.normalize().dot(look.normalize()) > .25;
    }

    /** How many foes stand before {@code p}: the players who are not their allies, and the creatures after them. */
    public static int facing(Player p) {
        return p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(SIGHT), e -> e != p && e.isAlive() && !e.isSpectator()
                && !SpellUtil.isAlly(p, e) && (e instanceof Player || e instanceof Mob m && m.getTarget() == p) && before(p, e.position())).size();
    }

    /**
     * Whether {@code p}, with the Codex of Arithmancy, has worked out this blow before it lands ({@code roll}: 0 to 1, chance's own): only one that comes
     * from before them; the more foes stand there, the less likely. It takes a little mana, and a second to work out the next.
     */
    public static boolean foresees(ServerPlayer p, DamageSource source, float roll) {
        Entity from = source.getEntity();
        if (from == null || from == p || !Operator.hasCodex(p) || SpellUtil.isAlly(p, from) || !before(p, from.position())
                || p.server.getTickCount() - FORESEEN.getOrDefault(p.getUUID(), -FORESIGHT_REST) < FORESIGHT_REST) {
            return false;
        }
        int foes = Math.max(1, facing(p));
        MagicData magic = MagicData.getPlayerMagicData(p);
        if (roll >= foresight(foes) || magic.getMana() < FORESIGHT_MANA) {
            return false;
        }
        magic.addMana(-FORESIGHT_MANA);
        FORESEEN.put(p.getUUID(), p.server.getTickCount());
        ArithmancyScene.prediction(p.level(), p, from.position(), Math.round(foresight(foes) * 100));
        // A step aside, to the side the blow leaves free
        Vec3 way = p.position().subtract(from.position()).multiply(1, 0, 1).normalize();
        double side = p.getRandom().nextBoolean() ? 1 : -1;
        p.setDeltaMovement(p.getDeltaMovement().add(-way.z * .42 * side, .08, way.x * .42 * side));
        p.hurtMarked = true;
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.4f, 1.7f);
        return true;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBlow(LivingIncomingDamageEvent event) {
        if (event.getAmount() <= 0 || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        if (event.getEntity() instanceof ServerPlayer p && foresees(p, event.getSource(), p.getRandom().nextFloat())) {
            event.setCanceled(true);
            return;
        }
        float more = event.getEntity().level().isClientSide ? 0 : ArithmancyScene.counted(event.getEntity(), event.getSource().getEntity());
        if (more > 0) {
            event.setAmount(event.getAmount() + more);
        }
    }

    @SubscribeEvent
    public static void onLost(LivingDamageEvent.Post event) {
        if (!event.getEntity().level().isClientSide) {
            ArithmancyScene.lost(event.getEntity(), event.getNewDamage());
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        FORESEEN.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide || event.getAmount() <= 0
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) || event.getSource().is(DamageTypeTags.IS_FALL)) {
            return;
        }
        ArithmancyScene barrier = ArithmancyScene.shelterOf(event.getEntity());
        if (barrier != null && barrier.takes(event.getSource())
                && barrier.absorb(event.getAmount(), event.getSource().typeHolder().getRegisteredName())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            Operator.sync(p);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            Operator.sync(p);
        }
    }
}
