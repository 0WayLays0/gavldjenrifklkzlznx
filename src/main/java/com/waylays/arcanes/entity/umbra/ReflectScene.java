package com.waylays.arcanes.entity.umbra;

import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.entity.wall.Masonry;
import com.waylays.arcanes.registry.ModBlocks;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.registry.ModSounds;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.umbra.UmbraSpell;
import com.waylays.arcanes.umbra.Abyssal;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * The Abyssal Forge at work: a black mass before the caster, that takes the shape they choose and hardens; what it lays in
 * the world it takes up again. Drawn by client/render/umbra/ReflectSceneRenderer.
 */
public class ReflectScene extends SpellEffectEntity {
    public enum Kind { FORGE }

    /** How long it waits for a shape, takes to give it, and to go. */
    public static final int FORGE_WAIT = 200, FORMING = 30, FORGE_GONE = 10;

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(ReflectScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(ReflectScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SIZE = SynchedEntityData.defineId(ReflectScene.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> DATA_AIM = SynchedEntityData.defineId(ReflectScene.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> DATA_CASTER = SynchedEntityData.defineId(ReflectScene.class, EntityDataSerializers.INT);
    /** When its state last changed, or it last took something in. */
    private static final EntityDataAccessor<Integer> DATA_FLASH = SynchedEntityData.defineId(ReflectScene.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_BORN = SynchedEntityData.defineId(ReflectScene.class, EntityDataSerializers.INT);
    /** 0 waits, 1 gives shape, 2 done. */
    private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(ReflectScene.class, EntityDataSerializers.INT);
    /** The forge: the shape chosen. */
    private static final EntityDataAccessor<Integer> DATA_FORM = SynchedEntityData.defineId(ReflectScene.class, EntityDataSerializers.INT);

    @Nullable
    private AbstractSpell spell;
    private int spellLevel = 1;
    private float power = 1;
    private int stateSince;
    /** What a globe of black (a spell there is no more) kept in a world saved then: given back. */
    private final List<CompoundTag> kept = new ArrayList<>();
    /** The forge: what it is laying, and has laid. */
    private final Masonry masonry = new Masonry();
    private final Deque<BlockPos> toLay = new ArrayDeque<>();
    /** Loaded from a save: whatever it kept is given back at once. */
    private boolean stale;

    public ReflectScene(EntityType<? extends ReflectScene> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    private static ReflectScene spawn(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, Kind kind, Vec3 at, Vec3 aim, float size, int life,
                                      float power) {
        ReflectScene s = new ReflectScene(ModEntities.REFLECT_SCENE.get(), level);
        s.setOwner(caster);
        s.spell = spell;
        s.spellLevel = spellLevel;
        s.power = power;
        Vec3 d = aim.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : aim.normalize();
        s.entityData.set(DATA_KIND, kind.ordinal());
        s.entityData.set(DATA_LIFE, life);
        s.entityData.set(DATA_SIZE, size);
        s.entityData.set(DATA_AIM, d.toVector3f());
        s.entityData.set(DATA_CASTER, caster.getId());
        s.entityData.set(DATA_BORN, (int) level.getGameTime());
        s.moveTo(at.x, at.y, at.z, 0, 0);
        level.addFreshEntity(s);
        return s;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, 0);
        builder.define(DATA_LIFE, 40);
        builder.define(DATA_SIZE, 1f);
        builder.define(DATA_AIM, new Vector3f(0, 0, 1));
        builder.define(DATA_CASTER, -1);
        builder.define(DATA_FLASH, -1000);
        builder.define(DATA_BORN, 0);
        builder.define(DATA_STATE, 0);
        builder.define(DATA_FORM, 0);
    }

    // ---------------------------------------------------------------- what the renderer, the spells and the tests read

    public Kind getKind() {
        Kind[] all = Kind.values();
        return all[Mth.clamp(entityData.get(DATA_KIND), 0, all.length - 1)];
    }

    public int getLife() {
        return entityData.get(DATA_LIFE);
    }

    public float getSize() {
        return entityData.get(DATA_SIZE);
    }

    public Vec3 aim() {
        return new Vec3(entityData.get(DATA_AIM));
    }

    public ForgeForm form() {
        return ForgeForm.of(entityData.get(DATA_FORM));
    }

    @Nullable
    public LivingEntity caster() {
        int id = entityData.get(DATA_CASTER);
        return id >= 0 && level().getEntity(id) instanceof LivingEntity e ? e : null;
    }

    public int state() {
        return entityData.get(DATA_STATE);
    }

    private void setState(int v) {
        entityData.set(DATA_STATE, v);
        stateSince = tickCount;
        flash();
    }

    public float age(float partialTicks) {
        return (float) (level().getGameTime() - entityData.get(DATA_BORN)) + partialTicks;
    }

    public float sinceFlash(float partialTicks) {
        return ((int) level().getGameTime() - entityData.get(DATA_FLASH)) + partialTicks;
    }

    private void flash() {
        entityData.set(DATA_FLASH, (int) level().getGameTime());
    }

    // ---------------------------------------------------------------- finding them

    @Nullable
    private static ReflectScene find(LivingEntity caster, Kind kind, double reach) {
        for (ReflectScene s : caster.level().getEntitiesOfClass(ReflectScene.class, caster.getBoundingBox().inflate(reach),
                s -> !s.isRemoved() && s.getKind() == kind && caster.getUUID().equals(s.getOwnerUUID()))) {
            return s;
        }
        return null;
    }

    /** Server: the forge of {@code e}'s that waits for a shape, if any. */
    @Nullable
    public static ReflectScene forgeOf(LivingEntity e) {
        ReflectScene s = find(e, Kind.FORGE, 8);
        return s != null && s.state() == 0 ? s : null;
    }

    // ---------------------------------------------------------------- the work on the server

    private void sound(SoundEvent sound, float volume, float pitch) {
        soundAt(position(), sound, volume, pitch);
    }

    private void soundAt(Vec3 at, SoundEvent sound, float volume, float pitch) {
        level().playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    private void ink(Vec3 at, int count, double spread) {
        SpellUtil.particles(level(), ParticleTypes.SQUID_INK, at.x, at.y, at.z, count, spread, spread, spread, .02);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        LivingEntity caster = getLivingOwner();
        if (stale || caster == null || !caster.isAlive() || caster.level() != level()) {
            discard();
            return;
        }
        forge(caster);
    }

    /** Whatever ends it, what it laid is taken up again. */
    @Override
    public void remove(RemovalReason reason) {
        if (!isRemoved() && reason.shouldDestroy() && level() instanceof ServerLevel server) {
            giveBack(server);
            masonry.restore(server);
        }
        super.remove(reason);
    }

    private void giveBack(ServerLevel server) {
        for (CompoundTag tag : kept) {
            Entity e = EntityType.loadEntityRecursive(tag, server, x -> x);
            if (e != null && !server.tryAddFreshEntityWithPassengers(e)) {
                // Its name is taken (it is never to be lost for that)
                e.setUUID(Mth.createInsecureUUID(random));
                server.addFreshEntity(e);
            }
        }
        kept.clear();
    }

    /** Only while it has something that is not its own. */
    @Override
    public boolean shouldBeSaved() {
        return !kept.isEmpty() || !masonry.laid().isEmpty();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Kind", getKind().ordinal());
        ListTag list = new ListTag();
        list.addAll(kept);
        tag.put("Kept", list);
        CompoundTag laid = new CompoundTag();
        masonry.save(laid);
        tag.put("Laid", laid);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        for (Tag t : tag.getList("Kept", Tag.TAG_COMPOUND)) {
            kept.add((CompoundTag) t);
        }
        if (level() instanceof ServerLevel server) {
            masonry.load(tag.getCompound("Laid"), server);
        }
        stale = true;
    }

    // ---------------------------------------------------------------- Abyssal Forge

    /** A black mass before {@code caster}, waiting to be told what to be ({@link #shape}). */
    public static ReflectScene forge(Level level, LivingEntity caster, AbstractSpell spell, int spellLevel, float power, int life) {
        ReflectScene old = forgeOf(caster);
        if (old != null) {
            old.discard();
        }
        Vec3 way = UmbraSpell.facing(caster);
        ReflectScene s = spawn(level, caster, spell, spellLevel, Kind.FORGE, caster.position().add(way.scale(1.35)).add(0, caster.getBbHeight() * .68, 0), way, .42f, life, power);
        s.sound(ModSounds.VOID_FORGE.get(), 1.4f, .8f);
        return s;
    }

    /** What it is to be. */
    public void shape(ForgeForm form) {
        if (getKind() == Kind.FORGE && state() == 0) {
            entityData.set(DATA_FORM, form.ordinal());
            setState(1);
            sound(ModSounds.VOID_FORGE.get(), 1.8f, 1);
        }
    }

    private void forge(LivingEntity caster) {
        int since = tickCount - stateSince;
        if (state() < 2) {
            follow(caster, 0, .68f, -1.35f, 0);
        }
        switch (state()) {
            case 0 -> {
                if (tickCount > FORGE_WAIT) {
                    // Told nothing, it is what it is most often
                    shape(ForgeForm.BLADE);
                } else if (tickCount % 30 == 0) {
                    ink(position(), 4, .2);
                }
            }
            case 1 -> {
                if (since >= FORMING) {
                    harden(caster);
                    setState(2);
                }
            }
            default -> {
                if (level() instanceof ServerLevel server) {
                    // Two rows of three at a time, out from the caster
                    for (int i = 0; i < 3 && !toLay.isEmpty(); i++) {
                        BlockPos pos = toLay.poll();
                        if (masonry.lay(server, pos, ModBlocks.VOID_MATTER.get().defaultBlockState(), caster, caster.position())) {
                            ink(Vec3.atCenterOf(pos), 3, .3);
                        }
                    }
                }
                if (since >= (form().held() || toLay.isEmpty() && masonry.laid().isEmpty() ? FORGE_GONE : getLife())) {
                    if (!masonry.laid().isEmpty()) {
                        for (Masonry.Laid l : masonry.laid()) {
                            ink(Vec3.atCenterOf(l.pos()), 3, .3);
                        }
                        soundAt(Vec3.atCenterOf(masonry.laid().getFirst().pos()), SoundEvents.SOUL_ESCAPE.value(), 2, .5f);
                    }
                    discard();
                }
            }
        }
    }

    /** It is solid: in the caster's hand, or out before them. */
    private void harden(LivingEntity caster) {
        ForgeForm form = form();
        sound(ModSounds.VOID_HARDEN.get(), 1.6f, 1);
        ink(position(), 12, .2);
        if (form.held()) {
            if (!Abyssal.give(caster, Abyssal.make(form, level().getGameTime() + getLife(), power)) && caster instanceof ServerPlayer player) {
                player.displayClientMessage(Component.translatable("ui.arcanes_oublies.umbra.no_room"), true);
            }
            return;
        }
        Vec3 way = UmbraSpell.facing(caster), side = new Vec3(-way.z, 0, way.x);
        if (form == ForgeForm.BRIDGE) {
            Vec3 from = caster.position().subtract(0, .5, 0);
            for (int i = 1; i <= bridge(spellLevel); i++) {
                for (int w : new int[]{0, -1, 1}) {
                    lay(from.add(way.scale(i)).add(side.scale(w)));
                }
            }
        } else {
            Vec3 from = caster.position().add(way.scale(2.6)).add(0, .1, 0);
            for (int y = 0; y < 3; y++) {
                for (int w : new int[]{0, -1, 1, -2, 2}) {
                    lay(from.add(side.scale(w)).add(0, y, 0));
                }
            }
        }
    }

    private void lay(Vec3 at) {
        BlockPos pos = BlockPos.containing(at);
        if (!toLay.contains(pos)) {
            toLay.add(pos);
        }
    }

    /** How many blocks long the bridge is. */
    public static int bridge(int spellLevel) {
        return 10 + 2 * spellLevel;
    }

    /** The blocks of the void standing in the world. */
    public int laid() {
        return masonry.laid().size();
    }
}
