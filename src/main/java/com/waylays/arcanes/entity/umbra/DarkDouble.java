package com.waylays.arcanes.entity.umbra;

import com.waylays.arcanes.entity.OwnedSummon;
import com.waylays.arcanes.entity.OwnerTargetGoal;
import com.waylays.arcanes.entity.SummonFollowOwnerGoal;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.SpellUtil;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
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
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * The caster, all in black: a copy of them made of the void, in their own shape, white eyes in it (Void, the Reflection).
 * Some have a body: they strike, are struck, work levers and doors, weigh on plates, fetch what lies about. The others are
 * lies: nothing they do touches anyone, and a single blow undoes them. Nothing tells one from the other but that.
 * <ul>
 * <li>{@link Role#DOPPEL}: the Black Doppelgänger: it does what its caster does, as they do it; set free, it acts by itself.</li>
 * <li>{@link Role#PRESENCE}: False Presence: they stand round a foe, walk round them, and fall on them one after another.</li>
 * <li>{@link Role#FACE}: Thousand Faces: a crowd of casters, each going its own way.</li>
 * </ul>
 */
public class DarkDouble extends PathfinderMob implements OwnedSummon {
    public enum Role { DOPPEL, PRESENCE, FACE }

    /** Ticks it takes to come, and to come apart. */
    public static final int COMING = 10, GOING = 9;
    /** How far a double's own blow reaches; how far from their foe those of False Presence walk. */
    public static final float REACH = 3.4f, RING = 2.8f;

    private static final EntityDataAccessor<Integer> DATA_OWNER = SynchedEntityData.defineId(DarkDouble.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ROLE = SynchedEntityData.defineId(DarkDouble.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_FREE = SynchedEntityData.defineId(DarkDouble.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_BORN = SynchedEntityData.defineId(DarkDouble.class, EntityDataSerializers.INT);
    /** When it began to come apart (0: it has not). */
    private static final EntityDataAccessor<Integer> DATA_GONE = SynchedEntityData.defineId(DarkDouble.class, EntityDataSerializers.INT);

    @Nullable
    private UUID ownerUUID;
    @Nullable
    private AbstractSpell spell;
    private boolean solid;
    private int life = 200;
    private float blow = 1;
    private int struck;
    /** The one those of False Presence are round, and their place in the ring. */
    @Nullable
    private LivingEntity quarry;
    private float place;
    private int nextLunge, lunging;
    /** Doing as its caster does: where they were last, whether their arm was swinging, how far along. */
    @Nullable
    private Vec3 last;
    private boolean swung;
    private int swingAt, worked;
    /** Stepping out of the caster's own body: which way, and for how long yet. */
    private Vec3 aside = Vec3.ZERO;
    private int stepping;
    /** Client: what it looks like, kept from when its caster was last seen. */
    @Nullable
    public ResourceLocation skin;
    public boolean slim;

    public DarkDouble(EntityType<? extends DarkDouble> type, Level level) {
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
                .add(Attributes.MOVEMENT_SPEED, .32)
                .add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.FOLLOW_RANGE, 28)
                .add(Attributes.KNOCKBACK_RESISTANCE, .3);
    }

    /**
     * A double of {@code caster} at {@code at}, with a body or not ({@code solid}), lasting {@code life} ticks, each of its
     * blows doing {@code blow}.
     */
    public static DarkDouble spawn(Level level, LivingEntity caster, AbstractSpell spell, Role role, boolean solid, Vec3 at, int life, float blow) {
        DarkDouble d = new DarkDouble(ModEntities.DARK_DOUBLE.get(), level);
        d.ownerUUID = caster.getUUID();
        d.spell = spell;
        d.solid = solid;
        d.life = life;
        d.blow = blow;
        d.entityData.set(DATA_OWNER, caster.getId());
        d.entityData.set(DATA_ROLE, role.ordinal());
        d.entityData.set(DATA_FREE, role == Role.FACE);
        d.entityData.set(DATA_BORN, (int) level.getGameTime());
        base(d.getAttribute(Attributes.MAX_HEALTH), solid ? Math.max(8, caster.getMaxHealth() * (role == Role.DOPPEL ? 1 : .5)) : 1);
        base(d.getAttribute(Attributes.SCALE), caster.getScale());
        d.setHealth(d.getMaxHealth());
        // What it has in its hands is only what they look like: it is never dropped
        d.setItemSlot(EquipmentSlot.MAINHAND, caster.getMainHandItem().copy());
        d.setItemSlot(EquipmentSlot.OFFHAND, caster.getOffhandItem().copy());
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            d.setDropChance(slot, 0);
        }
        d.setLeftHanded(caster.getMainArm() == HumanoidArm.LEFT);
        d.moveTo(at.x, at.y, at.z, caster.getYRot(), caster.getXRot());
        d.faceAs(caster);
        d.giveMind(role);
        level.addFreshEntity(d);
        return d;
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
        builder.define(DATA_ROLE, 0);
        builder.define(DATA_FREE, false);
        builder.define(DATA_BORN, 0);
        builder.define(DATA_GONE, 0);
    }

    /** What it has a mind to do, by what it is for (a double that does as its caster does has a mind only once set free). */
    private void giveMind(Role role) {
        goalSelector.addGoal(0, new FloatGoal(this));
        if (role == Role.PRESENCE) {
            return;
        }
        boolean face = role == Role.FACE;
        goalSelector.addGoal(1, new OpenDoorGoal(this, false));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25, true));
        goalSelector.addGoal(3, new SummonFollowOwnerGoal(this, 1.2, face ? 14 : 9, 4, -1));
        // Those of the crowd are never still
        goalSelector.addGoal(4, new RandomStrollGoal(this, face ? 1.15 : .8, face ? 8 : 80));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerTargetGoal(this, true));
        targetSelector.addGoal(2, new OwnerTargetGoal(this, false));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Mob.class, 5, true, false,
                e -> e instanceof Enemy && !SpellUtil.isAlly(getSummoner(), e)));
    }

    // ---------------------------------------------------------------- what the renderer, the spells and the tests read

    public Role role() {
        Role[] all = Role.values();
        return all[Mth.clamp(entityData.get(DATA_ROLE), 0, all.length - 1)];
    }

    /** The caster it is the image of, on either side. */
    @Nullable
    public LivingEntity original() {
        return level().getEntity(entityData.get(DATA_OWNER)) instanceof LivingEntity e ? e : null;
    }

    /** Whether it has a body (known on the server only: the others are not to be told apart). */
    public boolean solid() {
        return solid;
    }

    /** Whether it acts by itself. */
    public boolean free() {
        return entityData.get(DATA_FREE);
    }

    private boolean mirrors() {
        return role() == Role.DOPPEL && !free();
    }

    public boolean going() {
        return entityData.get(DATA_GONE) != 0;
    }

    /** How much of it is there: 0 to 1 as it comes, back to 0 as it comes apart. */
    public float there(float partialTicks) {
        float now = (int) level().getGameTime() + partialTicks;
        float in = Mth.clamp((now - entityData.get(DATA_BORN)) / COMING, 0, 1);
        return going() ? in * Mth.clamp(1 - (now - entityData.get(DATA_GONE)) / GOING, 0, 1) : in;
    }

    /** How many blows it has landed. */
    public int struck() {
        return struck;
    }

    /** The doubles of {@code caster} made by {@code role}'s spell that have not begun to come apart, nearest first. */
    public static List<DarkDouble> of(LivingEntity caster, Role role) {
        List<DarkDouble> all = new ArrayList<>(caster.level().getEntitiesOfClass(DarkDouble.class, caster.getBoundingBox().inflate(80),
                d -> d.isAlive() && !d.going() && d.role() == role && caster.getUUID().equals(d.ownerUUID)));
        all.sort(Comparator.comparingDouble(d -> d.distanceToSqr(caster)));
        return all;
    }

    /** The one {@code caster} looks at most nearly among {@code all} (null: there is none). */
    @Nullable
    public static DarkDouble lookedAt(LivingEntity caster, List<DarkDouble> all) {
        Vec3 eye = caster.getEyePosition(), look = caster.getLookAngle();
        DarkDouble best = null;
        double most = -2;
        for (DarkDouble d : all) {
            double k = d.getBoundingBox().getCenter().subtract(eye).normalize().dot(look);
            if (k > most) {
                most = k;
                best = d;
            }
        }
        return best;
    }

    /** The creatures after {@code caster} go after their doubles instead. */
    public static void lure(LivingEntity caster, List<DarkDouble> all) {
        if (all.isEmpty()) {
            return;
        }
        for (Mob m : caster.level().getEntitiesOfClass(Mob.class, caster.getBoundingBox().inflate(24), m -> m.getTarget() == caster)) {
            m.setTarget(all.get(caster.getRandom().nextInt(all.size())));
        }
    }

    // ---------------------------------------------------------------- what its spells have it do

    /** It comes out of the caster's own body, {@code way} (how far, and which way) in a few steps. */
    public void stepAside(Vec3 way, int ticks) {
        stepping = Math.max(1, ticks);
        aside = way.scale(1d / stepping);
    }

    /** False Presence: it is round {@code foe}, at {@code angle} of the ring, and falls on them first in {@code first} ticks. */
    public void haunt(LivingEntity foe, float angle, int first) {
        quarry = foe;
        place = angle;
        nextLunge = first;
        faceTowards(foe.getEyePosition());
    }

    /** It no longer does as its caster does, but as it sees fit. */
    public void setFree() {
        if (mirrors()) {
            entityData.set(DATA_FREE, true);
            setPose(Pose.STANDING);
            sound(ModSounds.VOID_DOUBLE.get(), .9f, 1.35f);
            ink(8);
        }
    }

    /** The caster and it change places. */
    public void trade(LivingEntity caster) {
        Vec3 here = position(), there = caster.position();
        float yaw = getYRot();
        ink(14);
        if (caster.isPassenger()) {
            caster.stopRiding();
        }
        teleportTo(there.x, there.y, there.z);
        caster.teleportTo(here.x, here.y, here.z);
        if (!(caster instanceof Player)) {
            caster.setYRot(yaw);
        }
        caster.resetFallDistance();
        getNavigation().stop();
        last = null;
        ink(14);
        sound(ModSounds.VOID_SHIFT.get(), 1, 1.3f);
        level().playSound(null, here.x, here.y, here.z, ModSounds.VOID_SHIFT.get(), SoundSource.PLAYERS, 1, 1.3f);
    }

    /** It comes apart. */
    public void fade() {
        if (!level().isClientSide && !going()) {
            entityData.set(DATA_GONE, Math.max(1, (int) level().getGameTime()));
            getNavigation().stop();
            setDeltaMovement(getDeltaMovement().scale(.3));
            ink(10);
            sound(SoundEvents.SOUL_ESCAPE.value(), 1.2f, .6f);
        }
    }

    // ---------------------------------------------------------------- the work on the server

    private void ink(int count) {
        SpellUtil.particles(level(), ParticleTypes.SQUID_INK, getX(), getY() + getBbHeight() * .55, getZ(), count, getBbWidth() * .4, getBbHeight() * .3, getBbWidth() * .4, .03);
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    private void faceAs(LivingEntity e) {
        setYRot(e.getYRot());
        setXRot(e.getXRot());
        setYHeadRot(e.getYHeadRot());
        yBodyRot = e.yBodyRot;
    }

    private void faceTowards(Vec3 at) {
        Vec3 to = at.subtract(getEyePosition());
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90;
        setYRot(yaw);
        setYHeadRot(yaw);
        yBodyRot = yaw;
        setXRot((float) -(Mth.atan2(to.y, to.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    /** Doing as its caster does, or coming apart, it has no mind of its own. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || mirrors() || going() || tickCount < COMING / 2 || stepping > 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (random.nextInt(6) == 0 && there(0) > .5f) {
                level().addParticle(ParticleTypes.SMOKE, getRandomX(.5), getRandomY(), getRandomZ(.5), 0, .02, 0);
            }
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
            fade();
            return;
        }
        LivingEntity target = getTarget();
        if (target != null && SpellUtil.isAlly(caster, target)) {
            setTarget(null);
        }
        if (stepping > 0) {
            stepping--;
        }
        if (role() == Role.PRESENCE) {
            stalk(caster);
        } else if (role() == Role.DOPPEL && free()) {
            fetch(caster);
        }
    }

    @Override
    public void aiStep() {
        updateSwingTime();
        super.aiStep();
    }

    @Override
    public void travel(Vec3 input) {
        if (level().isClientSide || going() || !mirrors() && stepping <= 0) {
            super.travel(input);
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

    /** Its head, its stance, its arm: as its caster's; and what their arm does where they stand, its own does where it stands. */
    private void asTheyDo(LivingEntity caster) {
        faceAs(caster);
        setShiftKeyDown(caster.isShiftKeyDown());
        setSprinting(caster.isSprinting());
        Pose pose = caster.getPose();
        setPose(pose == Pose.CROUCHING || pose == Pose.SWIMMING ? pose : Pose.STANDING);
        if (tickCount % 10 == 0 && !ItemStack.matches(getMainHandItem(), caster.getMainHandItem())) {
            setItemSlot(EquipmentSlot.MAINHAND, caster.getMainHandItem().copy());
        }
        boolean now = caster.swinging;
        if (now && (!swung || caster.swingTime < swingAt)) {
            swing(caster.swingingArm == null ? InteractionHand.MAIN_HAND : caster.swingingArm);
            strikeAhead(caster);
        }
        swung = now;
        swingAt = caster.swingTime;
    }

    /** Its hand strikes the foe before it, or, no one there, works what is made to be worked by a hand. */
    public void strikeAhead(LivingEntity caster) {
        Vec3 eye = getEyePosition(), look = getLookAngle();
        BlockHitResult wall = level().clip(new ClipContext(eye, eye.add(look.scale(REACH)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, this));
        Vec3 end = wall.getType() == HitResult.Type.MISS ? eye.add(look.scale(REACH)) : wall.getLocation();
        LivingEntity best = null;
        double nearest = Double.MAX_VALUE;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(1),
                e -> e != this && e.isAlive() && !e.isSpectator() && !(e instanceof ArmorStand) && !SpellUtil.isAlly(caster, e))) {
            AABB body = e.getBoundingBox().inflate(.35);
            double d = body.contains(eye) ? 0 : body.clip(eye, end).map(eye::distanceToSqr).orElse(Double.MAX_VALUE);
            if (d < nearest) {
                nearest = d;
                best = e;
            }
        }
        if (best != null) {
            doHurtTarget(best);
        } else if (wall.getType() == HitResult.Type.BLOCK && caster instanceof ServerPlayer player && tickCount - worked > 8 && level().mayInteract(player, wall.getBlockPos())) {
            BlockPos pos = wall.getBlockPos();
            BlockState state = level().getBlockState(pos);
            if (state.is(Blocks.LEVER) || state.is(BlockTags.BUTTONS) || state.is(BlockTags.DOORS) || state.is(BlockTags.TRAPDOORS) || state.is(BlockTags.FENCE_GATES)) {
                // As if they stood there themselves: whatever forbids them to use it forbids it to their double
                worked = tickCount;
                player.gameMode.useItemOn(player, level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, wall);
            }
        }
    }

    /** Set free, with no one to fight, it goes and gets what lies about, and what it walks over is its caster's. */
    private void fetch(LivingEntity caster) {
        if (tickCount % 5 != 0 || !(caster instanceof Player)) {
            return;
        }
        ItemEntity nearest = null;
        for (ItemEntity item : level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(9, 3, 9), i -> i.isAlive() && !i.hasPickUpDelay())) {
            if (item.distanceToSqr(this) < 2.6) {
                ink(2);
                item.setNoPickUpDelay();
                item.teleportTo(caster.getX(), caster.getY() + .3, caster.getZ());
                item.setDeltaMovement(Vec3.ZERO);
                swing(InteractionHand.MAIN_HAND);
            } else if (item.distanceToSqr(caster) > 9 && (nearest == null || item.distanceToSqr(this) < nearest.distanceToSqr(this))) {
                nearest = item;
            }
        }
        if (nearest != null && getTarget() == null && tickCount % 20 == 0) {
            getNavigation().moveTo(nearest, 1.2);
        }
    }

    /** Round their foe, eyes on them; now and then, one falls on them. */
    private void stalk(LivingEntity caster) {
        if (quarry == null || !quarry.isAlive() || quarry.level() != level() || quarry.distanceToSqr(this) > 24 * 24) {
            // The next one near, or there is nothing left for it to do
            List<LivingEntity> near = SpellUtil.enemiesAround(level(), position(), 12, caster, e -> !e.isSpectator() && !(e instanceof ArmorStand));
            if (near.isEmpty()) {
                fade();
                return;
            }
            quarry = near.get(random.nextInt(near.size()));
        }
        if (tickCount < COMING) {
            faceTowards(quarry.getEyePosition());
            return;
        }
        getLookControl().setLookAt(quarry, 40, 40);
        if (lunging > 0) {
            lunging--;
            if (getBoundingBox().inflate(.55).intersects(quarry.getBoundingBox())) {
                lunging = 0;
                doHurtTarget(quarry);
                nextLunge = tickCount + 26 + random.nextInt(24);
            }
            return;
        }
        if (tickCount >= nextLunge) {
            Vec3 to = quarry.position().subtract(position()).multiply(1, 0, 1);
            double far = Math.max(.5, to.length());
            setDeltaMovement(to.scale(Math.min(1.1, .32 * far) / far).add(0, onGround() ? .24 : 0, 0));
            hasImpulse = true;
            swing(InteractionHand.MAIN_HAND);
            faceTowards(quarry.getEyePosition());
            lunging = 9;
            nextLunge = tickCount + 34 + random.nextInt(24);
            return;
        }
        place += .03f;
        float r = RING + quarry.getBbWidth() * .5f;
        getMoveControl().setWantedPosition(quarry.getX() + Mth.cos(place) * r, quarry.getY(), quarry.getZ() + Mth.sin(place) * r, .85);
    }

    // ---------------------------------------------------------------- blows given and taken

    @Override
    public boolean doHurtTarget(Entity target) {
        LivingEntity caster = getSummoner();
        if (!(target instanceof LivingEntity foe) || going()) {
            return false;
        }
        if (!solid) {
            // A lie: its hand goes through them, and it with it
            if (role() == Role.PRESENCE || random.nextInt(3) == 0) {
                fade();
            }
            return false;
        }
        boolean hit = DamageSources.applyDamage(foe, blow, SpellUtil.damageSource(getSummoningSpell(), this, caster));
        if (hit) {
            struck++;
            Vec3 away = foe.position().subtract(position());
            foe.knockback(.35, -away.x, -away.z);
            SpellUtil.particles(level(), ParticleTypes.SQUID_INK, foe.getX(), foe.getY() + foe.getBbHeight() * .6, foe.getZ(), 5, .2, .2, .2, .05);
            sound(SoundEvents.PLAYER_ATTACK_STRONG, .8f, .6f);
        }
        return hit;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (level().isClientSide || going() || source.is(DamageTypeTags.IS_FALL) || source.getEntity() != null && SpellUtil.isAlly(getSummoner(), source.getEntity())) {
            return false;
        }
        if (!solid) {
            fade();
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide) {
            burst();
            discard();
        }
    }

    /** A body of the void, undone: it bursts. */
    private void burst() {
        UmbraScene.spawn(level(), getSummoner(), null, 1, UmbraScene.Kind.BURST, position().add(0, getBbHeight() * .5, 0), new Vec3(0, 1, 0), 1.1f, 16, 0);
        sound(ModSounds.VOID_ERASE.get(), .9f, 1.4f);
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
        return spell != null ? spell : ModSpells.BLACK_DOPPELGANGER.get();
    }

    @Override
    public void dismissSummon() {
        fade();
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

    // ---------------------------------------------------------------- what a shadow is not

    /** Lies are walked through. */
    @Override
    public boolean isPushable() {
        return solid && super.isPushable();
    }

    @Override
    protected void doPush(Entity other) {
        if (solid) {
            super.doPush(other);
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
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
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SOUL_ESCAPE.value();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SOUL_ESCAPE.value();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.SOUL_SAND_STEP, .15f, .6f);
    }
}
