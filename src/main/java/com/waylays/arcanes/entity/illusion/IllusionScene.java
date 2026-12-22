package com.waylays.arcanes.entity.illusion;

import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.illusion.IllusionSpell;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * What the senses are told (Illusion Magic, the Reflection before the Nexus). Nothing here is there: no block is laid, no
 * one is moved, no one is hurt; creatures only see, hear and believe. Each spell that is not a person is a kind of this
 * scene (the persons: see {@link Figment}).
 * <ul>
 * <li>{@link Kind#MIRAGE}: a treasure, a beast, a fire, a wall, a chasm that are not there ({@link MirageForm}).</li>
 * <li>{@link Kind#MASK}: Disguise: its caster is seen with the look of someone else.</li>
 * <li>{@link Kind#VEIL}: Vanishing Act: its caster is not seen.</li>
 * <li>{@link Kind#REALITY}: False Reality: a dome in which another place is seen in the place of the true one.</li>
 * <li>{@link Kind#WARP}: Distortion's ripple, as it takes those round it (the rest is their effect).</li>
 * <li>{@link Kind#SOUND}: Phantom Sound: what is heard where there is nothing ({@link PhantomCry}).</li>
 * <li>{@link Kind#BLIND}: Blind Spot: its target does not notice its caster.</li>
 * <li>{@link Kind#RING}: Master of Illusions: a great ring of runes, under which all the others come together.</li>
 * <li>{@link Kind#SHARDS}: an illusion coming apart, in splinters of light.</li>
 * </ul>
 */
public class IllusionScene extends SpellEffectEntity {
    public enum Kind { MIRAGE, MASK, VEIL, REALITY, WARP, SOUND, BLIND, RING, SHARDS }

    /** Ticks a scene takes to go, once it is over. */
    public static final int GOING = 14;
    /** How long a mask slips when its bearer is struck; how high the great ring hangs. */
    public static final int SLIP = 7;
    private static final int COVER = 10;
    public static final float RING_HIGH = 9;
    /** How many false places there are: a hall of green marble, a sky, a night of runes. */
    public static final int PLACES = 3;

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(IllusionScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(IllusionScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BORN = SynchedEntityData.defineId(IllusionScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_CASTER = SynchedEntityData.defineId(IllusionScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TARGET = SynchedEntityData.defineId(IllusionScene.class, EntityDataSerializers.INT);
    /** Which mirage, which sound, which false place. */
    private static final EntityDataAccessor<Integer> DATA_FORM = SynchedEntityData.defineId(IllusionScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SIZE = SynchedEntityData.defineId(IllusionScene.class, EntityDataSerializers.FLOAT);
    /** Which way it faces, in degrees. */
    private static final EntityDataAccessor<Float> DATA_WAY = SynchedEntityData.defineId(IllusionScene.class, EntityDataSerializers.FLOAT);
    /** When it began to end (0: it has not); when something last happened to it. */
    private static final EntityDataAccessor<Integer> DATA_ENDING = SynchedEntityData.defineId(IllusionScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_FLASH = SynchedEntityData.defineId(IllusionScene.class, EntityDataSerializers.INT);
    /** Whose look a mask has (see {@link #lookOf}). */
    private static final EntityDataAccessor<CompoundTag> DATA_LOOK = SynchedEntityData.defineId(IllusionScene.class, EntityDataSerializers.COMPOUND_TAG);

    @Nullable
    private AbstractSpell spell;
    private int spellLevel = 1;
    /** Those who know better: the creatures a masked one has struck. */
    private final Set<UUID> undeceived = new HashSet<>();

    public IllusionScene(EntityType<? extends IllusionScene> type, Level level) {
        super(type, level);
    }

    public static IllusionScene spawn(Level level, @Nullable LivingEntity caster, @Nullable AbstractSpell spell, int spellLevel, Kind kind, Vec3 at, float size, int life) {
        return spawn(level, caster, null, spell, spellLevel, kind, at, size, life, 0, null);
    }

    private static IllusionScene spawn(Level level, @Nullable LivingEntity caster, @Nullable LivingEntity target, @Nullable AbstractSpell spell, int spellLevel, Kind kind,
                                       Vec3 at, float size, int life, int form, @Nullable CompoundTag look) {
        IllusionScene s = new IllusionScene(ModEntities.ILLUSION_SCENE.get(), level);
        s.setOwner(caster);
        s.spell = spell;
        s.spellLevel = spellLevel;
        s.entityData.set(DATA_KIND, kind.ordinal());
        s.entityData.set(DATA_LIFE, life);
        s.entityData.set(DATA_BORN, (int) level.getGameTime());
        s.entityData.set(DATA_CASTER, caster == null ? -1 : caster.getId());
        s.entityData.set(DATA_TARGET, target == null ? -1 : target.getId());
        s.entityData.set(DATA_SIZE, size);
        s.entityData.set(DATA_WAY, caster == null ? level.random.nextFloat() * 360 : caster.getYRot());
        s.entityData.set(DATA_FORM, form);
        if (look != null) {
            s.entityData.set(DATA_LOOK, look);
        }
        s.moveTo(at.x, at.y, at.z, 0, 0);
        level.addFreshEntity(s);
        s.mark();
        return s;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, 0);
        builder.define(DATA_LIFE, 40);
        builder.define(DATA_BORN, 0);
        builder.define(DATA_CASTER, -1);
        builder.define(DATA_TARGET, -1);
        builder.define(DATA_FORM, 0);
        builder.define(DATA_SIZE, 1f);
        builder.define(DATA_WAY, 0f);
        builder.define(DATA_ENDING, 0);
        builder.define(DATA_FLASH, -1000);
        builder.define(DATA_LOOK, new CompoundTag());
    }

    // ---------------------------------------------------------------- what the renderer, the spells and the tests read

    public Kind getKind() {
        Kind[] all = Kind.values();
        return all[Mth.clamp(entityData.get(DATA_KIND), 0, all.length - 1)];
    }

    public int getLife() {
        return entityData.get(DATA_LIFE);
    }

    public float size() {
        return entityData.get(DATA_SIZE);
    }

    public int form() {
        return entityData.get(DATA_FORM);
    }

    public float way() {
        return entityData.get(DATA_WAY);
    }

    /** Which way it faces, flat. */
    public Vec3 facing() {
        float r = way() * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(r), 0, Mth.cos(r));
    }

    public CompoundTag look() {
        return entityData.get(DATA_LOOK);
    }

    public int casterId() {
        return entityData.get(DATA_CASTER);
    }

    @Nullable
    private LivingEntity living(int id) {
        return id >= 0 && level().getEntity(id) instanceof LivingEntity e ? e : null;
    }

    @Nullable
    public LivingEntity caster() {
        return living(casterId());
    }

    @Nullable
    public LivingEntity target() {
        return living(entityData.get(DATA_TARGET));
    }

    public float age(float partialTicks) {
        return (int) level().getGameTime() - entityData.get(DATA_BORN) + partialTicks;
    }

    public float sinceFlash(float partialTicks) {
        return (int) level().getGameTime() - entityData.get(DATA_FLASH) + partialTicks;
    }

    public boolean ending() {
        return entityData.get(DATA_ENDING) != 0;
    }

    /** How much of it is there: 0 to 1 over its first {@code coming} ticks, back to 0 as it goes. */
    public float there(float partialTicks, float coming) {
        float in = Mth.clamp(age(partialTicks) / coming, 0, 1);
        return ending() ? in * Mth.clamp(1 - ((int) level().getGameTime() - entityData.get(DATA_ENDING) + partialTicks) / GOING, 0, 1) : in;
    }

    /** Whether {@code at} is in the false place. */
    public boolean within(Vec3 at) {
        return at.distanceToSqr(position()) < size() * size();
    }

    /** Server: the scene of this kind {@code caster} has going, if any. */
    @Nullable
    public static IllusionScene of(LivingEntity caster, Kind kind, double reach) {
        for (IllusionScene s : caster.level().getEntitiesOfClass(IllusionScene.class, caster.getBoundingBox().inflate(reach),
                s -> !s.isRemoved() && !s.ending() && s.getKind() == kind && caster.getUUID().equals(s.getOwnerUUID()))) {
            return s;
        }
        return null;
    }

    // ---------------------------------------------------------------- making them

    /** An illusion in splinters. */
    public static void shards(Level level, Vec3 at, float size) {
        spawn(level, null, null, 1, Kind.SHARDS, at, size, 18);
    }

    /** A mirage: {@code form} at {@code at}, seen from where {@code caster} stands. The guards are persons, not a scene (null). */
    @Nullable
    public static IllusionScene mirage(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, MirageForm form, Vec3 at, int life) {
        level.playSound(null, at.x, at.y, at.z, ModSounds.ILLUSION_MIRAGE.get(), SoundSource.PLAYERS, 1.2f, 1);
        if (form == MirageForm.GUARDS) {
            Vec3 side = IllusionSpell.facing(caster).cross(new Vec3(0, 1, 0)).scale(1.1);
            for (int i = -1; i <= 1; i += 2) {
                Vec3 to = SpellUtil.groundAt(level, at.add(side.scale(i)), 3, 2);
                Figment f = Figment.spawn(level, caster, spell, Figment.Role.GUARD, to, life, 1);
                f.setYRot(caster.getYRot() + 180);
                f.setYHeadRot(caster.getYRot() + 180);
                f.yBodyRot = caster.getYRot() + 180;
            }
            return null;
        }
        IllusionScene s = spawn(level, caster, null, spell, spellLevel, Kind.MIRAGE, at, 1, life, form.ordinal(), null);
        s.entityData.set(DATA_FLASH, (int) level.getGameTime());
        return s;
    }

    /** {@code caster} is seen as {@code look}. */
    public static IllusionScene mask(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, CompoundTag look, int life) {
        IllusionScene s = spawn(level, caster, null, spell, spellLevel, Kind.MASK, caster.position(), 1, life, 0, look);
        if (s.monstrous()) {
            // One of them, now
            forget(level, caster, 32);
        }
        return s;
    }

    /** {@code caster} is not seen. */
    public static IllusionScene veil(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, int life) {
        IllusionScene s = spawn(level, caster, spell, spellLevel, Kind.VEIL, caster.position(), 1, life);
        Figment.spawn(level, caster, spell, Figment.Role.AFTERIMAGE, caster.position(), 14, 1);
        shards(level, caster.position().add(0, caster.getBbHeight() * .5, 0), 1.2f);
        cover(caster);
        forget(level, caster, 32);
        return s;
    }

    /** No shadow, no arm in their own sight, nothing for the creatures: the game's own invisibility, renewed as long as it lasts. */
    private static void cover(LivingEntity e) {
        e.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, COVER, 0, false, false, false));
    }

    /** That, taken off (not that of a potion they drank themselves, which lasts longer). */
    private static void uncover(LivingEntity e) {
        MobEffectInstance now = e.getEffect(MobEffects.INVISIBILITY);
        if (now != null && now.getDuration() <= COVER && !now.isInfiniteDuration()) {
            e.removeEffect(MobEffects.INVISIBILITY);
        }
    }

    /** {@code target} does not notice {@code caster}. */
    public static IllusionScene blind(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, LivingEntity target, int life) {
        IllusionScene s = spawn(level, caster, target, spell, spellLevel, Kind.BLIND, target.position(), 1, life, 0, null);
        if (target instanceof Mob mob && mob.getTarget() == caster) {
            mob.setTarget(null);
        }
        return s;
    }

    /** {@code cry} is heard at {@code at}. */
    public static IllusionScene sound(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, PhantomCry cry, Vec3 at) {
        return spawn(level, caster, null, spell, spellLevel, Kind.SOUND, at, 1, cry.life(), cry.ordinal(), null);
    }

    /** All within {@code radius} of {@code at} misjudge where things are for {@code ticks}. */
    public static IllusionScene warp(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, Vec3 at, float radius, int ticks) {
        for (LivingEntity e : SpellUtil.enemiesAround(level, at, radius, caster, e -> !(e instanceof ArmorStand))) {
            e.addEffect(new MobEffectInstance(ModEffects.DISTORTED, ticks, 0));
        }
        return spawn(level, caster, spell, spellLevel, Kind.WARP, at, radius, 26);
    }

    /** Another place, {@code radius} round {@code at}. */
    public static IllusionScene reality(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, Vec3 at, float radius, int life, int place) {
        return spawn(level, caster, null, spell, spellLevel, Kind.REALITY, at, radius, life, place, null);
    }

    /** The creatures after {@code e} lose them. */
    private static void forget(Level level, LivingEntity e, double reach) {
        for (Mob m : level.getEntitiesOfClass(Mob.class, e.getBoundingBox().inflate(reach), m -> m.getTarget() == e)) {
            m.setTarget(null);
            m.getNavigation().stop();
        }
    }

    // ---------------------------------------------------------------- whose look a mask has

    /** What of a creature's own data shows on it: the rest (what it carries, what it remembers) is no one's business. */
    private static final List<String> SHOWS = List.of("VillagerData", "Variant", "variant", "Color", "Sheared", "Size", "CollarColor", "Type", "RabbitType", "IsBaby", "Age",
            "HandItems", "ArmorItems", "carriedBlockState", "PuffState", "Strength", "DecorItem", "body_armor_item", "CustomName", "Pumpkin");

    /** Whether one can pass for {@code e}. */
    public static boolean canPassFor(LivingEntity e) {
        return e.isAlive() && !(e instanceof ArmorStand) && e.getBbWidth() < 3.5f && e.getBbHeight() < 5 && !e.isInvisible();
    }

    /** All that must be known of {@code e} to be seen as them. */
    public static CompoundTag lookOf(LivingEntity e) {
        // One who is themself in disguise is taken for what they seem
        IllusionScene mask = IllusionForms.of(e, Kind.MASK);
        if (mask != null) {
            return mask.look().copy();
        }
        CompoundTag look = new CompoundTag();
        look.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString());
        UUID who = e instanceof Figment f && f.likeness() != null ? f.likeness() : e.getUUID();
        if (e instanceof Player || e instanceof Figment) {
            look.putString("id", "minecraft:player");
            look.putUUID("who", who);
            look.putString("name", e instanceof Player p ? p.getGameProfile().getName() : e.getDisplayName().getString());
            ListTag armour = new ListTag();
            for (ItemStack stack : e.getArmorSlots()) {
                armour.add(stack.isEmpty() ? new CompoundTag() : stack.save(e.registryAccess()));
            }
            look.put("ArmorItems", armour);
            return look;
        }
        CompoundTag all = e.saveWithoutId(new CompoundTag()), shows = new CompoundTag();
        for (String key : SHOWS) {
            Tag tag = all.get(key);
            if (tag != null) {
                shows.put(key, tag);
            }
        }
        look.put("shows", shows);
        return look;
    }

    /** Whether the mask is that of a creature that monsters take for one of theirs. */
    private boolean monstrous() {
        return EntityType.byString(look().getString("id")).map(t -> !t.getCategory().isFriendly()).orElse(false);
    }

    /** Whether {@code m} takes the one who wears this mask for another of its own. */
    public boolean deceives(Mob m) {
        return m instanceof Enemy && monstrous() && !undeceived.contains(m.getUUID());
    }

    /** The masked one struck {@code m}, who sees through it from now on. */
    public void strikes(Entity m) {
        undeceived.add(m.getUUID());
    }

    /** The mask slips, for a moment. */
    public void slip() {
        entityData.set(DATA_FLASH, (int) level().getGameTime());
    }

    // ---------------------------------------------------------------- the work

    /** It is over: it goes. */
    public void end() {
        if (!level().isClientSide && !ending()) {
            entityData.set(DATA_ENDING, Math.max(1, (int) level().getGameTime()));
            if (spell != null && caster() != null && (getKind() == Kind.MASK || getKind() == Kind.VEIL)) {
                // Nothing left to cast again for
                IllusionSpell.closeRecast(spell, caster());
            }
            if (getKind() == Kind.VEIL && caster() != null) {
                uncover(caster());
                shards(level(), caster().position().add(0, caster().getBbHeight() * .5, 0), 1);
                sound(ModSounds.ILLUSION_VANISH.get(), .8f, 1.4f);
            }
        }
    }

    /** Someone saw through it: it bursts. */
    private void expose() {
        shards(level(), position().add(0, 1, 0), 1.8f);
        sound(ModSounds.ILLUSION_SHATTER.get(), 1.2f, .9f);
        end();
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    private void mark() {
        LivingEntity caster = caster();
        if (ending()) {
            return;
        }
        switch (getKind()) {
            case MASK, VEIL -> {
                if (caster != null) {
                    IllusionForms.mark(caster, this);
                }
            }
            case BLIND -> {
                if (target() != null) {
                    IllusionForms.mark(target(), this);
                }
            }
            default -> {
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        mark();
        if (level().isClientSide) {
            return;
        }
        int t = (int) age(0);
        if (ending()) {
            if ((int) level().getGameTime() - entityData.get(DATA_ENDING) >= GOING) {
                discard();
            }
            return;
        }
        LivingEntity caster = caster();
        Kind kind = getKind();
        if (t >= getLife() || kind != Kind.SHARDS && (caster == null || !caster.isAlive() || caster.isSpectator())) {
            if (kind == Kind.SHARDS || kind == Kind.WARP) {
                discard();
            } else {
                end();
            }
            return;
        }
        switch (kind) {
            case MIRAGE -> mirage(caster, t);
            case MASK -> follow(caster, 0);
            case VEIL -> {
                follow(caster, 0);
                if (t % 4 == 0) {
                    cover(caster);
                    forget(level(), caster, 32);
                }
            }
            case BLIND -> {
                LivingEntity target = target();
                if (target == null || !target.isAlive()) {
                    end();
                } else {
                    follow(target, 0);
                    if (target instanceof Mob mob && mob.getTarget() == caster) {
                        mob.setTarget(null);
                    }
                }
            }
            case SOUND -> {
                PhantomCry cry = PhantomCry.of(form());
                if (cry.play(level(), position(), facing(), t)) {
                    entityData.set(DATA_FLASH, (int) level().getGameTime());
                    investigate(caster);
                }
            }
            case REALITY -> astray(caster, t);
            case RING -> together(caster, t);
            default -> {
            }
        }
    }

    // ---------------------------------------------------------------- what creatures believe

    /** The creatures a scene plays on: not the caster's own, nor those too great to be fooled. */
    private List<Mob> gullible(LivingEntity caster, Vec3 at, double reach) {
        return level().getEntitiesOfClass(Mob.class, new AABB(at, at).inflate(reach), m -> m.isAlive() && !(m instanceof Figment) && !SpellUtil.isAlly(caster, m)
                && m.getMaxHealth() < 200 && m.distanceToSqr(at) < reach * reach);
    }

    private void mirage(LivingEntity caster, int t) {
        MirageForm form = MirageForm.of(form());
        if (form == MirageForm.TREASURE) {
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(1.0, .8, 1.0), e -> e != caster && !e.isSpectator() && !(e instanceof Figment))) {
                // Their hand closes on nothing
                expose();
                return;
            }
        }
        if (form == MirageForm.BEAST && t % 90 == 14) {
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 1.4f, .75f);
            entityData.set(DATA_FLASH, (int) level().getGameTime());
        } else if (form == MirageForm.FIRE && t % 24 == 4) {
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS, 1.6f, .9f);
        }
        if (t % 10 != 5) {
            return;
        }
        if (form.pull() == MirageForm.Pull.HIDES) {
            Vec3 here = position(), out = facing();
            for (Mob m : gullible(caster, here, 24)) {
                // From one side of it, what is on the other cannot be seen
                double a = m.position().subtract(here).dot(out), b = caster.position().subtract(here).dot(out);
                if (m.getTarget() == caster && a * b < 0) {
                    m.setTarget(null);
                    m.getNavigation().stop();
                }
            }
            return;
        }
        boolean draws = form.pull() == MirageForm.Pull.DRAWS;
        for (Mob m : gullible(caster, position(), draws ? 18 : form.half() + 6)) {
            if (m.getTarget() == caster) {
                m.setTarget(null);
            }
            if (draws) {
                m.getNavigation().moveTo(getX(), getY(), getZ(), 1.15);
            } else if (m instanceof PathfinderMob p) {
                Vec3 to = DefaultRandomPos.getPosAway(p, 12, 6, position());
                if (to != null) {
                    p.getNavigation().moveTo(to.x, to.y, to.z, 1.35);
                }
            }
        }
    }

    /** They go and see what it was. */
    private void investigate(LivingEntity caster) {
        for (Mob m : gullible(caster, position(), PhantomCry.of(form()) == PhantomCry.BLAST ? 32 : 20)) {
            if (m.getTarget() == null || m.getTarget() == caster && random.nextInt(3) > 0) {
                m.setTarget(null);
                m.getNavigation().moveTo(getX(), getY(), getZ(), 1.15);
                m.getLookControl().setLookAt(getX(), getY() + 1, getZ());
            }
        }
    }

    /** Where they are is not where they think they are: they lose whom they were after, and wander. */
    private void astray(LivingEntity caster, int t) {
        if (t % 70 == 30) {
            sound(ModSounds.ILLUSION_REALITY.get(), 1.1f, 1.25f);
        }
        if (t % 15 != 3) {
            return;
        }
        for (Mob m : gullible(caster, position(), size())) {
            m.setTarget(null);
            if (m instanceof PathfinderMob p && random.nextInt(2) == 0) {
                Vec3 to = DefaultRandomPos.getPos(p, 8, 4);
                if (to != null) {
                    p.getNavigation().moveTo(to.x, to.y, to.z, .9);
                }
            }
        }
    }

    // ---------------------------------------------------------------- all of them together

    /** Master of Illusions: what comes, and when. */
    private void together(LivingEntity caster, int t) {
        AbstractSpell of = spell != null ? spell : ModSpells.MASTER_OF_ILLUSIONS.get();
        float r = size();
        if (t == 1) {
            // Gone; and there are several of them
            veil(level(), caster, of, spellLevel, 60);
            int n = 4 + spellLevel;
            for (int i = 0; i < n; i++) {
                float a = i * Mth.TWO_PI / n + way() * Mth.DEG_TO_RAD;
                Figment f = Figment.spawn(level(), caster, of, Figment.Role.DOUBLE, caster.position(), getLife() - 10 - random.nextInt(20), 1);
                f.stepAside(new Vec3(Mth.cos(a) * 3.5, 0, Mth.sin(a) * 3.5), 9);
            }
            Figment.lure(caster, Figment.of(caster, Figment.Role.DOUBLE, 16), 32);
        }
        if (t % 50 == 12) {
            warp(level(), caster, of, spellLevel, position(), r, 60);
        }
        if (t % 40 == 25) {
            // Something behind one of them
            List<LivingEntity> foes = SpellUtil.enemiesAround(level(), position(), r, caster, e -> !(e instanceof ArmorStand));
            Vec3 at = foes.isEmpty() ? place(r * .7f) : foes.get(random.nextInt(foes.size())).position().add(random.nextGaussian() * 2, 0, random.nextGaussian() * 2);
            PhantomCry[] cries = PhantomCry.values();
            sound(level(), caster, of, spellLevel, cries[random.nextInt(cries.length)], at);
        }
        if (t % 60 == 34) {
            MirageForm[] forms = {MirageForm.BEAST, MirageForm.FIRE, MirageForm.WALL, MirageForm.CHASM};
            mirage(level(), caster, of, spellLevel, forms[t / 60 % forms.length], place(r * .6f), 90);
        }
    }

    /** A place on the ground {@code far} from the middle, some way or other. */
    private Vec3 place(float far) {
        double a = random.nextDouble() * Math.PI * 2;
        return SpellUtil.groundAt(level(), position().add(Math.cos(a) * far, 0, Math.sin(a) * far), 5, 2);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && getKind() == Kind.VEIL && !ending() && caster() != null) {
            uncover(caster());
        }
        super.remove(reason);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 160 * 160;
    }
}
