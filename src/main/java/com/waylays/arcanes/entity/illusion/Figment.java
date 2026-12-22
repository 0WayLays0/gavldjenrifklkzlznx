package com.waylays.arcanes.entity.illusion;

import com.waylays.arcanes.entity.OwnedSummon;
import com.waylays.arcanes.entity.OwnerTargetGoal;
import com.waylays.arcanes.entity.SummonFollowOwnerGoal;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.illusion.IllusionSpell;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Someone who is not there (Illusion Magic): light in the shape of a person, in all points like the one it is the image
 * of (their skin, their armour, what they hold, their name). It touches nothing and no one, nothing touches it, and a
 * blow undoes it: it only takes the eyes, and the blows, that were meant for someone else.
 * <ul>
 * <li>{@link Role#DOUBLE}: the Doppelgänger: it comes and goes, runs at foes, strikes at the air like one who means it.</li>
 * <li>{@link Role#REFLECTION}: Multiple Reflections: they do all that their caster does, as they do it.</li>
 * <li>{@link Role#PROJECTION}: Remote Projection: one that does as its caster does, far away.</li>
 * <li>{@link Role#ECHO}: Echo: it does again what its caster did (see {@link Echoes}).</li>
 * <li>{@link Role#GUARD}: Mirage: a guard on watch, someone who never was.</li>
 * <li>{@link Role#AFTERIMAGE}: Vanishing Act: what stays of its caster in the eye, for less than a second.</li>
 * </ul>
 */
public class Figment extends PathfinderMob implements OwnedSummon {
    public enum Role { DOUBLE, REFLECTION, PROJECTION, ECHO, GUARD, AFTERIMAGE }

    /** Ticks it takes to come, and to come apart. */
    public static final int COMING = 8, GOING = 10;

    private static final EntityDataAccessor<Integer> DATA_OWNER = SynchedEntityData.defineId(Figment.class, EntityDataSerializers.INT);
    /** Whose look it has, even when they are too far to be seen (a player's skin is known by this). */
    private static final EntityDataAccessor<Optional<UUID>> DATA_LIKENESS = SynchedEntityData.defineId(Figment.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> DATA_ROLE = SynchedEntityData.defineId(Figment.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BORN = SynchedEntityData.defineId(Figment.class, EntityDataSerializers.INT);
    /** When it began to come apart (0: it has not). */
    private static final EntityDataAccessor<Integer> DATA_GONE = SynchedEntityData.defineId(Figment.class, EntityDataSerializers.INT);

    @Nullable
    private UUID ownerUUID;
    @Nullable
    private AbstractSpell spell;
    private int life = 200, blows = 1, taken;
    /** Doing as its caster does: where they were last, whether their arm was swinging, how far along. */
    @Nullable
    private Vec3 last;
    private boolean swung;
    private int swingAt;
    /** Stepping out of the caster's own body: which way, and for how long yet. */
    private Vec3 aside = Vec3.ZERO;
    private int stepping;
    /** An echo: what it does again, and how often yet. */
    private List<Echoes.Frame> past = List.of();
    private int at, again;

    public Figment(EntityType<? extends Figment> type, Level level) {
        super(type, level);
        this.xpReward = 0;
        setPersistenceRequired();
        if (getNavigation() instanceof GroundPathNavigation ground) {
            ground.setCanOpenDoors(true);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.MOVEMENT_SPEED, .33)
                .add(Attributes.ATTACK_DAMAGE, 0)
                .add(Attributes.FOLLOW_RANGE, 28);
    }

    /** An image of {@code caster} at {@code at}, for {@code life} ticks, that comes apart at the {@code blows}-th blow. */
    public static Figment spawn(Level level, LivingEntity caster, AbstractSpell spell, Role role, Vec3 at, int life, int blows) {
        Figment f = new Figment(ModEntities.FIGMENT.get(), level);
        f.ownerUUID = caster.getUUID();
        f.spell = spell;
        f.life = life;
        f.blows = blows;
        f.entityData.set(DATA_OWNER, caster.getId());
        f.entityData.set(DATA_ROLE, role.ordinal());
        f.entityData.set(DATA_BORN, (int) level.getGameTime());
        base(f.getAttribute(Attributes.SCALE), caster.getScale());
        f.moveTo(at.x, at.y, at.z, caster.getYRot(), caster.getXRot());
        f.faceAs(caster);
        if (role == Role.GUARD) {
            f.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            f.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            f.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.CHAINMAIL_LEGGINGS));
            f.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
            f.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            f.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            f.entityData.set(DATA_LIKENESS, Optional.of(f.getUUID()));
        } else {
            // All they wear and hold: only its look, it is never dropped
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                if (slot != EquipmentSlot.BODY) {
                    f.setItemSlot(slot, caster.getItemBySlot(slot).copy());
                }
            }
            f.setLeftHanded(caster.getMainArm() == HumanoidArm.LEFT);
            f.setPose(posed(caster));
            f.setCustomName(caster.getDisplayName());
            f.entityData.set(DATA_LIKENESS, Optional.of(caster.getUUID()));
        }
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            f.setDropChance(slot, 0);
        }
        f.giveMind(role);
        level.addFreshEntity(f);
        return f;
    }

    private static void base(@Nullable AttributeInstance attribute, double value) {
        if (attribute != null) {
            attribute.setBaseValue(value);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_OWNER, -1);
        builder.define(DATA_LIKENESS, Optional.empty());
        builder.define(DATA_ROLE, 0);
        builder.define(DATA_BORN, 0);
        builder.define(DATA_GONE, 0);
    }

    /** Only two have a mind of their own: the double, and the guard who is on watch. */
    private void giveMind(Role role) {
        if (role == Role.GUARD) {
            goalSelector.addGoal(0, new FloatGoal(this));
            goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 10));
            goalSelector.addGoal(2, new RandomLookAroundGoal(this));
        }
        if (role != Role.DOUBLE) {
            return;
        }
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new OpenDoorGoal(this, false));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.3, true));
        goalSelector.addGoal(3, new SummonFollowOwnerGoal(this, 1.25, 16, 5, -1));
        goalSelector.addGoal(4, new RandomStrollGoal(this, 1.15, 14));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerTargetGoal(this, true));
        targetSelector.addGoal(2, new OwnerTargetGoal(this, false));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Mob.class, 5, true, false,
                e -> e instanceof Enemy && !SpellUtil.isAlly(getSummoner(), e)));
    }

    // ---------------------------------------------------------------- what the renderer, the spells and the tests read

    public Role role() {
        Role[] all = Role.values();
        return all[Mth.clamp(entityData.get(DATA_ROLE), 0, all.length - 1)];
    }

    /** The one it is the image of, if they are near enough to be known (either side). */
    @Nullable
    public LivingEntity original() {
        return level().getEntity(entityData.get(DATA_OWNER)) instanceof LivingEntity e ? e : null;
    }

    public int originalId() {
        return entityData.get(DATA_OWNER);
    }

    /** Whose skin it has. */
    @Nullable
    public UUID likeness() {
        return entityData.get(DATA_LIKENESS).orElse(null);
    }

    private boolean mirrors() {
        return role() == Role.REFLECTION || role() == Role.PROJECTION;
    }

    public boolean going() {
        return entityData.get(DATA_GONE) != 0;
    }

    public float age(float partialTicks) {
        return (int) level().getGameTime() - entityData.get(DATA_BORN) + partialTicks;
    }

    /** How much of it is there: 0 to 1 as it comes, back to 0 as it comes apart. */
    public float there(float partialTicks) {
        if (role() == Role.AFTERIMAGE) {
            return Mth.clamp(1 - age(partialTicks) / 14, 0, 1);
        }
        float in = Mth.clamp(age(partialTicks) / COMING, 0, 1);
        return going() ? in * Mth.clamp(1 - ((int) level().getGameTime() - entityData.get(DATA_GONE) + partialTicks) / GOING, 0, 1) : in;
    }

    /** How many blows it has drawn. */
    public int taken() {
        return taken;
    }

    /** The images of {@code caster} of this kind that have not begun to come apart, nearest first. */
    public static List<Figment> of(LivingEntity caster, Role role, double reach) {
        List<Figment> all = new ArrayList<>(caster.level().getEntitiesOfClass(Figment.class, caster.getBoundingBox().inflate(reach),
                f -> f.isAlive() && !f.going() && f.role() == role && caster.getUUID().equals(f.ownerUUID)));
        all.sort(Comparator.comparingDouble(f -> f.distanceToSqr(caster)));
        return all;
    }

    /** The creatures after {@code caster} go after one of {@code all} instead. */
    public static void lure(LivingEntity caster, List<Figment> all, double reach) {
        if (all.isEmpty()) {
            return;
        }
        for (Mob m : caster.level().getEntitiesOfClass(Mob.class, caster.getBoundingBox().inflate(reach), m -> m.getTarget() == caster)) {
            m.setTarget(all.get(caster.getRandom().nextInt(all.size())));
        }
    }

    // ---------------------------------------------------------------- what its spells have it do

    /** It comes out of the caster's own body, {@code way} (how far, and which way) in a few steps. */
    public void stepAside(Vec3 way, int ticks) {
        stepping = Math.max(1, ticks);
        aside = way.scale(1d / stepping);
    }

    /** It runs there. */
    public void sendTo(Vec3 to) {
        setTarget(null);
        getNavigation().moveTo(to.x, to.y, to.z, 1.5);
    }

    /** It does {@code past} again, {@code times} times. */
    public void replay(List<Echoes.Frame> past, int times) {
        this.past = past;
        this.again = times;
        if (!past.isEmpty()) {
            frame(past.get(0));
        }
    }

    /** Its caster has it no more: there is nothing left to cast its spell again for. */
    private void lost(@Nullable LivingEntity caster) {
        if (caster != null && (role() == Role.DOUBLE || role() == Role.PROJECTION)) {
            IllusionSpell.closeRecast(getSummoningSpell(), caster);
        }
    }

    /** It comes apart, {@code struck} or not. */
    public void fade(boolean struck) {
        if (level().isClientSide || going()) {
            return;
        }
        entityData.set(DATA_GONE, Math.max(1, (int) level().getGameTime()));
        getNavigation().stop();
        setDeltaMovement(getDeltaMovement().scale(.3));
        if (struck) {
            IllusionScene.shards(level(), position().add(0, getBbHeight() * .5, 0), 1);
            level().playSound(null, getX(), getY(), getZ(), ModSounds.ILLUSION_SHATTER.get(), SoundSource.PLAYERS, .9f, 1 + random.nextFloat() * .3f);
        }
    }

    // ---------------------------------------------------------------- the work on the server

    private static Pose posed(LivingEntity e) {
        Pose pose = e.getPose();
        return pose == Pose.CROUCHING || pose == Pose.SWIMMING ? pose : Pose.STANDING;
    }

    private void faceAs(LivingEntity e) {
        setYRot(e.getYRot());
        setXRot(e.getXRot());
        setYHeadRot(e.getYHeadRot());
        yBodyRot = e.yBodyRot;
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || role() != Role.DOUBLE && role() != Role.GUARD || going() || stepping > 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        if (going()) {
            if ((int) level().getGameTime() - entityData.get(DATA_GONE) >= GOING) {
                discard();
            }
            return;
        }
        LivingEntity caster = getSummoner();
        if (--life <= 0 || caster == null || !caster.isAlive() || caster.isSpectator()) {
            if (role() == Role.AFTERIMAGE) {
                discard();
            } else {
                lost(caster);
                fade(false);
            }
            return;
        }
        LivingEntity target = getTarget();
        if (target != null && SpellUtil.isAlly(caster, target)) {
            setTarget(null);
        }
        if (stepping > 0) {
            stepping--;
        }
        if (role() == Role.ECHO) {
            echo();
        } else if ((role() == Role.DOUBLE || role() == Role.REFLECTION) && tickCount % 20 == getId() % 20) {
            // It is taken for the caster
            for (Mob m : level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(12), m -> m.getTarget() == caster && !SpellUtil.isAlly(caster, m))) {
                if (random.nextInt(role() == Role.DOUBLE ? 2 : 4) == 0) {
                    m.setTarget(this);
                }
            }
        }
    }

    private void frame(Echoes.Frame f) {
        setPos(f.at().x, f.at().y, f.at().z);
        setYRot(f.yaw());
        yBodyRot = f.yaw();
        setYHeadRot(f.head());
        setXRot(f.pitch());
        setPose(f.crouching() ? Pose.CROUCHING : Pose.STANDING);
        setSprinting(f.sprinting());
        if (f.swing()) {
            swing(InteractionHand.MAIN_HAND);
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, .6f, 1.1f);
        }
    }

    private void echo() {
        if (++at >= past.size()) {
            at = 0;
            if (--again <= 0 || past.isEmpty()) {
                fade(false);
                return;
            }
            IllusionScene.shards(level(), position().add(0, getBbHeight() * .5, 0), .6f);
        }
        Vec3 before = position();
        Echoes.Frame f = past.get(at);
        frame(f);
        if (at % 6 == 0 && f.at().distanceToSqr(before) > .004) {
            BlockPos under = BlockPos.containing(getX(), getY() - .2, getZ());
            playStepSound(under, level().getBlockState(under));
        }
    }

    @Override
    public void aiStep() {
        updateSwingTime();
        super.aiStep();
    }

    @Override
    public void travel(Vec3 input) {
        Role role = role();
        if (level().isClientSide || role == Role.GUARD || role == Role.DOUBLE && stepping <= 0) {
            super.travel(input);
            return;
        }
        if (going() || role == Role.ECHO || role == Role.AFTERIMAGE) {
            // Light does not fall
            setDeltaMovement(Vec3.ZERO);
            calculateEntityAnimation(false);
            return;
        }
        LivingEntity caster = getSummoner();
        Vec3 step = Vec3.ZERO;
        boolean stands = true;
        if (caster != null && mirrors()) {
            step = last == null ? Vec3.ZERO : caster.position().subtract(last);
            last = caster.position();
            // Brought elsewhere all at once, it stays where it is
            if (step.lengthSqr() > 9) {
                step = Vec3.ZERO;
            }
            stands = caster.onGround();
            asTheyDo(caster);
        }
        if (stepping > 0) {
            step = step.add(aside.x, 0, aside.z);
        }
        // Up and down as they go; but where the ground is not the same under it, it falls
        double fall = onGround() ? -.08 : (getDeltaMovement().y - .08) * .98;
        setDeltaMovement(step.x, stands ? fall : step.y, step.z);
        move(MoverType.SELF, getDeltaMovement());
        calculateEntityAnimation(false);
    }

    /** Its head, its stance, its arm, what it holds: as its caster's. */
    private void asTheyDo(LivingEntity caster) {
        faceAs(caster);
        setShiftKeyDown(caster.isShiftKeyDown());
        setSprinting(caster.isSprinting());
        setPose(posed(caster));
        if (tickCount % 10 == 0) {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                if (slot != EquipmentSlot.BODY && !ItemStack.matches(getItemBySlot(slot), caster.getItemBySlot(slot))) {
                    setItemSlot(slot, caster.getItemBySlot(slot).copy());
                }
            }
        }
        boolean now = caster.swinging;
        if (now && (!swung || caster.swingTime < swingAt)) {
            swing(caster.swingingArm == null ? InteractionHand.MAIN_HAND : caster.swingingArm);
        }
        swung = now;
        swingAt = caster.swingTime;
    }

    // ---------------------------------------------------------------- blows given and taken

    /** Its hand goes through them: they only hear it. */
    @Override
    public boolean doHurtTarget(Entity target) {
        if (!going()) {
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_NODAMAGE, SoundSource.PLAYERS, .9f, 1);
        }
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (level().isClientSide || going() || role() == Role.AFTERIMAGE || source.is(DamageTypeTags.IS_FALL)
                || source.getEntity() != null && SpellUtil.isAlly(getSummoner(), source.getEntity()) || invulnerableTime > 10) {
            return false;
        }
        taken++;
        invulnerableTime = 20;
        if (--blows > 0) {
            // It takes it as they would
            level().broadcastDamageEvent(this, source);
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 1, 1);
            return true;
        }
        if (source.getEntity() instanceof LivingEntity by && by.distanceToSqr(this) < 25) {
            // It bursts in their eyes
            by.addEffect(new MobEffectInstance(ModEffects.DISTORTED, 50, 0));
        }
        lost(getSummoner());
        fade(true);
        return false;
    }

    // ---------------------------------------------------------------- whose it is

    @Override
    @Nullable
    public UUID getSummonerUUID() {
        return ownerUUID;
    }

    @Override
    @Nullable
    public LivingEntity getSummoner() {
        return ownerUUID != null && level() instanceof ServerLevel server && server.getEntity(ownerUUID) instanceof LivingEntity e ? e : null;
    }

    @Override
    public AbstractSpell getSummoningSpell() {
        return spell != null ? spell : ModSpells.DOPPELGANGER.get();
    }

    @Override
    public void dismissSummon() {
        fade(false);
    }

    @Override
    public boolean isAlliedTo(Entity other) {
        return ownerUUID != null && (ownerUUID.equals(other.getUUID()) || other instanceof OwnedSummon summon && ownerUUID.equals(summon.getSummonerUUID()))
                || super.isAlliedTo(other);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !isAlliedTo(target) && super.canAttack(target);
    }

    // ---------------------------------------------------------------- what light is not

    @Override
    public boolean isPickable() {
        return role() != Role.AFTERIMAGE && super.isPickable();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity other) {
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    /** No plate feels it. */
    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public boolean canPickUpLoot() {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.ILLUSION_SHATTER.get();
    }
}
