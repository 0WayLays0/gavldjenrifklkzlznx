package com.waylays.arcanes.entity.nexus;

import com.waylays.arcanes.entity.KindScene;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.nightmare.NightmareSpell;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The Appropriation of the Nexus: a film of two minutes, played by whoever casts it, in the very place they cast it, and seen by all those near, through its camera. It harms no one and changes nothing:
 * here is only where it stands, who is in it and when it ends; all that is seen is drawn by each client (client/render/nexus). While it lasts its player stands where they were, unseen, and nothing can
 * be done to them, nor to those who watch it through its camera. For as long as nothing weighs in it, nothing weighs much on the players round about either.
 */
public class NexusScene extends KindScene<NexusScene.Kind> {
    public enum Kind { FILM }

    /** Two minutes, and a breath. */
    public static final int LIFE = 2454;
    /** How far those are who see it from where they stand; who are given its camera; whom nothing holds down while it holds nothing down. */
    public static final double SEEN = 72, CREW = 50, LIGHT = 50;
    /** From when to when nothing weighs (the instants of client/render/nexus/Film: LOOSE, LANDS). */
    public static final int LOOSE = 960, LANDS = 2034;
    /** How far from the Nexus one stands at first: as far as the place allows. */
    private static final double NEAREST = 5.6, FARTHEST = 10.6;

    private Vec3 stood = Vec3.ZERO;

    public NexusScene(EntityType<? extends NexusScene> type, Level level) {
        super(type, level);
    }

    @Override
    protected Kind[] kinds() {
        return Kind.values();
    }

    @Nullable
    public static NexusScene of(LivingEntity caster) {
        return of(NexusScene.class, caster, Kind.FILM);
    }

    /** The film {@code e} is held in: as its player, or behind its camera. */
    @Nullable
    public static NexusScene holds(Entity e) {
        List<NexusScene> all = all(NexusScene.class, e.level(), s -> s.casterId() == e.getId() || s.films(e));
        return all.isEmpty() ? null : all.get(0);
    }

    /** Begins it before {@code caster}; the players near see it through its camera too. Null if they are in it already. */
    @Nullable
    public static NexusScene begin(LivingEntity caster, AbstractSpell spell) {
        if (holds(caster) != null) {
            return null;
        }
        Level level = caster.level();
        Vec3 on = NightmareSpell.facing(caster), chest = caster.position().add(0, 1.2, 0);
        BlockHitResult wall = level.clip(new ClipContext(chest, chest.add(on.scale(FARTHEST + 4)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        double free = wall.getType() == HitResult.Type.MISS ? FARTHEST + 4 : wall.getLocation().distanceTo(chest), far = Mth.clamp(free - 3.4, NEAREST, FARTHEST);
        Vec3 at = caster.position().add(on.scale(far)), ground = SpellUtil.groundAt(level, at.add(0, .5, 0), 4, 1);
        double y = Math.abs(ground.y - caster.getY()) <= 3.2 ? ground.y : caster.getY();
        NexusScene s = new NexusScene(ModEntities.NEXUS_SCENE.get(), level);
        s.aim(on);
        s.size((float) far);
        CompoundTag t = new CompoundTag();
        t.putIntArray("crew", level.getEntitiesOfClass(Player.class, caster.getBoundingBox().inflate(CREW), p -> p != caster && p.isAlive() && !p.isSpectator() && p.distanceTo(caster) <= CREW && holds(p) == null).stream().mapToInt(Entity::getId).toArray());
        s.more(t);
        s.stood = caster.position();
        s.begin(caster, spell, Kind.FILM, new Vec3(at.x, y, at.z), LIFE, 0, null);
        for (Mob m : level.getEntitiesOfClass(Mob.class, caster.getBoundingBox().inflate(48), m -> m.getTarget() == caster)) {
            m.setTarget(null);
        }
        caster.stopRiding();
        caster.setInvisible(true);
        return s;
    }

    /** Whether {@code e} sees it through its camera, without playing in it. */
    public boolean films(Entity e) {
        for (int id : more().getIntArray("crew")) {
            if (id == e.getId()) {
                return true;
            }
        }
        return false;
    }

    /** {@code player} has had enough: whoever plays it ends it; a watcher gets their own eyes back. */
    public void leaves(ServerPlayer player) {
        if (casterId() == player.getId()) {
            discard();
        } else if (films(player)) {
            CompoundTag t = more().copy();
            t.putIntArray("crew", java.util.Arrays.stream(t.getIntArray("crew")).filter(i -> i != player.getId()).toArray());
            more(t);
        }
    }

    /** They do not move while it lasts: what one sees of them is elsewhere. */
    @Override
    protected void work(LivingEntity caster, int age) {
        caster.setInvisible(true);
        caster.fallDistance = 0;
        if (caster.position().distanceToSqr(stood.x, caster.getY(), stood.z) > 2.2) {
            caster.teleportTo(stood.x, stood.y, stood.z);
        }
        if (age >= LOOSE && age < LANDS && age % 20 == 0) {
            lighten(caster);
        }
    }

    /** They leap five times as high as they should, and come down like feathers: the players round about, for as long as nothing weighs. */
    private void lighten(LivingEntity caster) {
        for (Player p : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(LIGHT), p -> p != caster && p.isAlive() && !p.isSpectator() && p.distanceTo(this) <= LIGHT)) {
            // (a little longer than until the next time, so that no one falls hard at the end)
            p.addEffect(new MobEffectInstance(MobEffects.JUMP, 60, 4, true, false, true), this);
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0, true, false, true), this);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && getOwner() instanceof LivingEntity caster) {
            // Seen again, but for a spell or a potion of their own
            caster.setInvisible(caster.hasEffect(MobEffects.INVISIBILITY));
            caster.fallDistance = 0;
        }
        super.remove(reason);
    }
}
