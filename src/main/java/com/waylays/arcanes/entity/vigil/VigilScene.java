package com.waylays.arcanes.entity.vigil;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.KindScene;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.registry.ModItems;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.nightmare.NightmareSpell;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.TrappedChestBlock;
import net.minecraft.world.level.block.TripWireBlock;
import net.minecraft.world.level.block.TripWireHookBlock;
import net.minecraft.world.level.block.WeightedPressurePlateBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import top.theillusivec4.curios.api.CuriosApi;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The Order of the Vigil at work. Whoever dies leaves a Trace, a small pale flame only those of the Order see ({@link Kind#TRACE}): it is read, or it is spent. Each
 * spell is a kind of this scene.
 * <ul>
 * <li>{@link Kind#KNELL}: a bell over a foe, that tolls three times and gives back a part of the harm they did meanwhile.</li>
 * <li>{@link Kind#BEARERS}: four veiled men about someone, each of whom takes one blow, whatever its weight.</li>
 * <li>{@link Kind#GUEST}: a dead one who does once more what they knew how to do. They do not fight.</li>
 * <li>{@link Kind#STEP}: the last steps of a dead one, walked again.</li>
 * <li>{@link Kind#PLOT}: ground where one does not strike: each blow raises a stone with a name on it.</li>
 * <li>{@link Kind#GRAFT}: bones lent to the living.</li>
 * <li>{@link Kind#SEEK}, {@link Kind#REVEAL}: what a dead one answered: who, and what is hidden here.</li>
 * <li>{@link Kind#PROCESSION}: the gate, and those who go through; {@link Kind#SPECTRE}: an ally it gave back for a while; {@link Kind#DRAINED}: a foe it went through.</li>
 * </ul>
 */
public class VigilScene extends KindScene<VigilScene.Kind> {
    public enum Kind { TRACE, KNELL, BEARERS, GUEST, STEP, PLOT, GRAFT, SEEK, REVEAL, PROCESSION, SPECTRE, DRAINED }

    public static final int TRACE_LIFE = 6000, CARRIED = 3, MOST = 64;
    /** The part of oneself burnt in place of a Trace. */
    public static final float OF_ONESELF = .10f;
    public static final int TOLL = 60, KNELL_LIFE = 180;
    public static final float GIVES_BACK = .35f;
    public static final int BEARERS = 4, BEARERS_LIFE = 400;
    public static final int GUEST_LIFE = 500;
    public static final int STEP_TICKS = 40;
    public static final float PLOT_R = 8;
    public static final int PLOT_LIFE = 280, STONES = 3, ROOTED = 80, KNEELS = 40;
    public static final int GRAFT_LIFE = 600, GRAFT_HITS = 12;
    public static final int SEEK_LIFE = 1200, REVEAL_LIFE = 400, WEAK_LIFE = 6000;
    public static final float REVEAL_R = 25, WEAK = 1.10f;
    public static final int GATE_LIFE = 320, GATE_OPENS = 30, DRAINED_LIFE = 400, FALLEN = 1200;
    public static final float LONG = 40, WIDE = 7, DRAINS = .30f, GIVEN_BACK = .25f;

    private static final ResourceLocation GRAFT_ID = ArcanesOublies.id("graft"), DRAIN_ID = ArcanesOublies.id("procession");
    /** Server: the players who fell of late: who, when, where. */
    private static final List<Fallen> FELL = new ArrayList<>();
    /** Server: what each has learnt of a kind's weakness: till when (game time). */
    private static final Map<UUID, Map<EntityType<?>, Long>> LEARNT = new HashMap<>();

    private record Fallen(UUID who, long when, Level level, Vec3 at) {}

    /** What it remembers (a Trace, a Guest). */
    @Nullable
    private Dead dead;
    /** A Trace answers once. */
    private boolean answered;
    /** The harm the knell keeps. */
    private float owed;
    /** The way walked again. */
    private List<Vec3> way = List.of();
    /** Who struck here: how many stones; since when each kneels, or has held their hand (PLOT). */
    private final Map<Integer, Integer> calm = new HashMap<>();
    private int stones;
    /** Whom the guard has told of, whom the gate has brought back. */
    private final Set<Object> seen = new HashSet<>();

    public VigilScene(EntityType<? extends VigilScene> type, Level level) {
        super(type, level);
    }

    @Override
    protected Kind[] kinds() {
        return Kind.values();
    }

    private static VigilScene spawn(LivingEntity caster, @Nullable AbstractSpell spell, Kind kind, Vec3 at, int life, float power, @Nullable LivingEntity target) {
        VigilScene s = new VigilScene(ModEntities.VIGIL_SCENE.get(), caster.level());
        s.begin(caster, spell, kind, at, life, power, target);
        return s;
    }

    @Nullable
    public static VigilScene of(LivingEntity caster, Kind kind) {
        return of(VigilScene.class, caster, kind);
    }

    @Nullable
    public static VigilScene on(LivingEntity target, Kind kind) {
        return on(VigilScene.class, target, kind);
    }

    private static Vec3 middle(Entity e) {
        return e.getBoundingBox().getCenter();
    }

    private static void end(@Nullable VigilScene old) {
        if (old != null) {
            old.discard();
        }
    }

    private void wisps(Vec3 at, int n, double spread) {
        SpellUtil.particles(level(), ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y, at.z, n, spread, spread, spread, .02);
    }

    // ---------------------------------------------------------------- Traces

    /** Whether {@code p} is of the Order: its codex on them or in their hand. Only they see Traces. */
    public static boolean watches(Player p) {
        Item codex = ModItems.VIGIL_CODEX.get();
        return p.getMainHandItem().is(codex) || p.getOffhandItem().is(codex) || CuriosApi.getCuriosInventory(p).map(h -> h.isEquipped(codex)).orElse(false);
    }

    /** {@code e} has died: what is left of them. */
    @Nullable
    public static VigilScene trace(LivingEntity e, Dead dead) {
        List<VigilScene> all = all(VigilScene.class, e.level(), s -> s.getKind() == Kind.TRACE);
        if (all.size() >= MOST) {
            all.stream().filter(s -> s.state() == 0).max((a, b) -> Float.compare(a.age(0), b.age(0))).ifPresent(Entity::discard);
        }
        VigilScene s = spawn(e, null, Kind.TRACE, e.position(), TRACE_LIFE, 1, null);
        s.dead = dead;
        s.size(dead.tall());
        CompoundTag t = new CompoundTag();
        t.putString("name", dead.name().getString());
        t.putBoolean("player", dead.player());
        s.more(t);
        return s;
    }

    /** Those {@code e} carries about their lantern. */
    public static List<VigilScene> carried(LivingEntity e) {
        return all(VigilScene.class, e.level(), s -> s.getKind() == Kind.TRACE && s.state() == 1 && s.targetId() == e.getId());
    }

    /** The Trace {@code caster} means, within {@code range}: the nearest to where they look, else one they carry; {@code spent}: one that may be put out for good (never a player's). */
    @Nullable
    public static VigilScene meant(LivingEntity caster, double range, boolean spent) {
        VigilScene best = null;
        double least = Double.MAX_VALUE;
        Vec3 eye = caster.getEyePosition(), look = caster.getLookAngle();
        for (VigilScene s : all(VigilScene.class, caster.level(), s -> s.getKind() == Kind.TRACE && s.state() == 0 && s.dead != null && s.position().distanceTo(caster.position()) <= range)) {
            if (spent && s.dead.player()) {
                continue;
            }
            Vec3 to = s.position().add(0, .8, 0).subtract(eye);
            double off = to.length() * (1.4 - to.normalize().dot(look));
            if (off < least) {
                least = off;
                best = s;
            }
        }
        if (best == null) {
            for (VigilScene s : carried(caster)) {
                if (!(spent && s.dead != null && s.dead.player())) {
                    return s;
                }
            }
        }
        return best;
    }

    /** What it remembers. */
    @Nullable
    public Dead dead() {
        return dead;
    }

    /** Reads {@code n} Traces near {@code caster} (or puts them out, if {@code spent}); for each there is not, a part of themselves. */
    static void pay(LivingEntity caster, int n, boolean spent) {
        for (int i = 0; i < n; i++) {
            VigilScene s = meant(caster, 40, spent);
            if (s != null) {
                s.act();
                if (spent) {
                    s.goesOut();
                } else {
                    break;
                }
            } else {
                caster.setHealth(Math.max(1, caster.getHealth() - caster.getMaxHealth() * OF_ONESELF));
                SpellUtil.particles(caster.level(), ParticleTypes.SOUL, caster.getX(), caster.getY(.6), caster.getZ(), 10, .3, .4, .3, .03);
            }
        }
    }

    private void goesOut() {
        wisps(position().add(0, .6, 0), 14, .2);
        sound(position(), SoundEvents.SOUL_ESCAPE.value(), 1, .9f);
        discard();
    }

    private void traceWaits(int age) {
        if (state() == 1) {
            LivingEntity by = target();
            if (by == null || !by.isAlive()) {
                // Set down where they fell
                state(0);
                return;
            }
            follow(by, 0);
            return;
        }
        if (age % 10 != 0) {
            return;
        }
        for (Player p : level().players()) {
            if (p.isAlive() && p.isShiftKeyDown() && p.position().distanceTo(position()) < 1.7 && watches(p) && carried(p).size() < CARRIED) {
                count(count() + 1);
                if (count() >= 3) {
                    pickedUp(p);
                }
                return;
            }
        }
        count(0);
    }

    /** {@code p} takes it with them. */
    public void pickedUp(LivingEntity p) {
        count(carried(p).size());
        retarget(p);
        state(1);
        sound(position(), SoundEvents.SOUL_ESCAPE.value(), .8f, 1.4f);
    }

    // ---------------------------------------------------------------- 1. The Knell

    @Nullable
    public static VigilScene knell(LivingEntity caster, AbstractSpell spell, float power) {
        LivingEntity target = SpellUtil.aimedEnemy(caster.level(), caster, 22);
        if (target == null) {
            return null;
        }
        end(of(caster, Kind.KNELL));
        VigilScene s = spawn(caster, spell, Kind.KNELL, target.position(), KNELL_LIFE + 16, power, target);
        s.size(0);
        s.sound(middle(target), SoundEvents.BELL_RESONATE, 1, .6f);
        return s;
    }

    /** {@code by} did {@code harm}: the bell over them keeps it. */
    static void did(LivingEntity by, float harm) {
        VigilScene s = on(by, Kind.KNELL);
        if (s != null && s.age(0) < KNELL_LIFE) {
            s.owed += harm;
            s.size(s.owed);
        }
    }

    private void tolls(int age) {
        LivingEntity t = target();
        if (t == null || !t.isAlive()) {
            discard();
            return;
        }
        follow(t, 0);
        if (age > 0 && age <= KNELL_LIFE && age % TOLL == 0) {
            count(count() + 1);
            act();
            sound(middle(t), SoundEvents.BELL_BLOCK, 2, count() == 3 ? .45f : .6f);
            if (age == KNELL_LIFE) {
                hurt(t, power * .5f + owed * GIVES_BACK);
                SpellUtil.particles(level(), ParticleTypes.SCULK_SOUL, t.getX(), t.getY(.5), t.getZ(), 16, .4, .6, .4, .05);
            }
        }
    }

    // ---------------------------------------------------------------- 2. Pallbearers

    public static VigilScene bearers(LivingEntity caster, AbstractSpell spell, float power, LivingEntity to) {
        end(on(to, Kind.BEARERS));
        pay(caster, 1, false);
        VigilScene s = spawn(caster, spell, Kind.BEARERS, to.position(), BEARERS_LIFE, power, to);
        s.count(BEARERS);
        s.sound(to.position(), SoundEvents.SOUL_ESCAPE.value(), 1.4f, .6f);
        s.sound(to.position(), SoundEvents.BELL_BLOCK, .5f, .5f);
        return s;
    }

    /** Whether one of them has stepped between {@code e} and the blow that comes from {@code from}. */
    static boolean steppedBetween(LivingEntity e, @Nullable Vec3 from) {
        VigilScene s = on(e, Kind.BEARERS);
        if (s == null || s.count() <= 0) {
            return false;
        }
        s.count(s.count() - 1);
        s.act();
        s.end(from == null ? e.position().add(0, 0, 1) : from);
        s.sound(middle(e), SoundEvents.SOUL_ESCAPE.value(), 1.2f, .8f + .1f * s.count());
        s.wisps(middle(e), 10, .5);
        if (s.count() == 0) {
            s.endIn(24);
        }
        return true;
    }

    // ---------------------------------------------------------------- 3. The Guest

    /** Asks in whoever left the Trace {@code caster} means; null if there is none. */
    @Nullable
    public static VigilScene guest(LivingEntity caster, AbstractSpell spell, float power) {
        VigilScene trace = meant(caster, 10, true);
        if (trace == null || trace.dead == null) {
            return null;
        }
        end(of(caster, Kind.GUEST));
        VigilScene s = spawn(caster, spell, Kind.GUEST, trace.state() == 1 ? caster.position().add(NightmareSpell.facing(caster).scale(1.6)) : trace.position(), GUEST_LIFE, power, null);
        s.dead = trace.dead;
        s.size(trace.dead.tall());
        s.state(trace.dead.role().ordinal());
        s.aim(NightmareSpell.facing(caster));
        CompoundTag t = new CompoundTag();
        t.putString("name", trace.dead.name().getString());
        s.more(t);
        trace.goesOut();
        s.sound(s.position(), SoundEvents.SOUL_ESCAPE.value(), 1.6f, .5f);
        return s;
    }

    private void helps(LivingEntity caster, int age) {
        if (dead == null || age < 20) {
            return;
        }
        switch (dead.role()) {
            case BEAST -> {
                LivingEntity prey = enemies(40, caster.position()).stream().filter(e -> !(e instanceof net.minecraft.world.entity.animal.Animal))
                        .min((a, b) -> Double.compare(a.distanceToSqr(caster), b.distanceToSqr(caster))).orElse(null);
                Vec3 to = prey == null ? caster.position().add(NightmareSpell.facing(caster).scale(2)) : prey.position();
                Vec3 way = to.subtract(position()), flat = new Vec3(way.x, 0, way.z);
                // It leads: never further ahead than they can follow
                if (flat.length() > 2.2 && position().add(flat.normalize()).distanceTo(caster.position()) < 9) {
                    Vec3 next = position().add(flat.normalize().scale(.24));
                    Vec3 ground = SpellUtil.groundAt(level(), next.add(0, .6, 0), 4, 1);
                    setPos(ground.x, Mth.lerp(.4, getY(), ground.y), ground.z);
                    aim(flat);
                }
                if (prey != null && age % 20 == 0) {
                    prey.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, false, false));
                }
            }
            case GUARD -> {
                if (age % 10 == 0) {
                    for (LivingEntity e : enemies(16, position())) {
                        if (!(e instanceof net.minecraft.world.entity.animal.Animal) && seen.add(e.getUUID())) {
                            act();
                            aim(new Vec3(e.getX() - getX(), 0, e.getZ() - getZ()));
                            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0, false, false));
                            sound(position(), SoundEvents.BELL_BLOCK, 1.6f, 1.2f);
                            if (caster instanceof ServerPlayer p) {
                                p.displayClientMessage(Component.translatable("ui.arcanes_oublies.vigil.comes", e.getName()), true);
                            }
                        }
                    }
                }
            }
            case ARTISAN -> {
                if (age % 20 == 0 && caster.distanceTo(this) < 8) {
                    for (EquipmentSlot slot : EquipmentSlot.values()) {
                        ItemStack i = caster.getItemBySlot(slot);
                        if (i.isDamageableItem() && i.isDamaged()) {
                            i.setDamageValue(Math.max(0, i.getDamageValue() - Math.max(4, i.getMaxDamage() / 80)));
                            act();
                            sound(position(), SoundEvents.SMITHING_TABLE_USE, .5f, 1.3f);
                            break;
                        }
                    }
                }
            }
            case MAGE -> {
                if (age % 20 == 0 && caster.distanceTo(this) < 16) {
                    caster.addEffect(new MobEffectInstance(dead.burnt() ? MobEffects.FIRE_RESISTANCE : MobEffects.DAMAGE_RESISTANCE, 50, 0, false, false, true));
                }
            }
            case MONSTER -> {
                if (age % 10 == 0) {
                    for (Mob m : level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(12), m -> m.isAlive() && m.getType() == dead.type())) {
                        Vec3 away = m.position().subtract(position()).multiply(1, 0, 1);
                        away = m.position().add((away.lengthSqr() < .01 ? new Vec3(1, 0, 0) : away.normalize()).scale(12));
                        m.setTarget(null);
                        m.getNavigation().moveTo(away.x, away.y, away.z, 1.35);
                    }
                }
            }
        }
    }

    /** Whether {@code m} dares not turn on anyone: one of its own kind stands there, dead. */
    static boolean afraid(Mob m) {
        return !all(VigilScene.class, m.level(), s -> s.getKind() == Kind.GUEST && s.dead != null && s.dead.role() == Dead.Role.MONSTER && s.dead.type() == m.getType() && s.distanceTo(m) < 14).isEmpty();
    }

    // ---------------------------------------------------------------- 4. Last Step

    /** {@code caster} walks again the last steps of whoever left the Trace they mean, backwards if {@code back}; null if there is none, or no way. */
    @Nullable
    public static VigilScene step(LivingEntity caster, AbstractSpell spell, float power, boolean back) {
        VigilScene trace = meant(caster, 12, false);
        if (trace == null || trace.dead == null) {
            return null;
        }
        List<Vec3> way = new ArrayList<>(trace.dead.path());
        double long_ = 0;
        for (int i = way.size() - 1; i > 0; i--) {
            long_ += way.get(i).distanceTo(way.get(i - 1));
            if (long_ > 40) {
                way = new ArrayList<>(way.subList(i, way.size()));
                break;
            }
        }
        if (way.size() < 2 || long_ < 2) {
            return null;
        }
        // From where they are to where they fell, then back to where they came from; or from there to where they fell
        if (back) {
            java.util.Collections.reverse(way);
        }
        trace.act();
        VigilScene s = spawn(caster, spell, Kind.STEP, caster.position(), STEP_TICKS + 14, power, caster);
        way.add(0, caster.position());
        s.way = way;
        s.end(way.get(way.size() - 1));
        ListTag l = new ListTag();
        for (Vec3 v : way) {
            CompoundTag c = new CompoundTag();
            c.putFloat("x", (float) (v.x - s.getX()));
            c.putFloat("y", (float) (v.y - s.getY()));
            c.putFloat("z", (float) (v.z - s.getZ()));
            l.add(c);
        }
        CompoundTag t = new CompoundTag();
        t.put("way", l);
        t.putFloat("x", (float) s.getX());
        t.putFloat("y", (float) s.getY());
        t.putFloat("z", (float) s.getZ());
        s.more(t);
        caster.stopRiding();
        caster.startRiding(s, true);
        s.sound(caster.position(), SoundEvents.SOUL_ESCAPE.value(), 1.4f, 1.2f);
        return s;
    }

    /** Whether {@code e} is within a dead one's memory: nothing reaches them. */
    public static boolean remembered(Entity e) {
        return e.getVehicle() instanceof VigilScene s && s.getKind() == Kind.STEP && s.age(0) < STEP_TICKS;
    }

    private void walksAgain(LivingEntity caster, int age) {
        if (age <= STEP_TICKS) {
            float u = Mth.clamp(age / (float) STEP_TICKS, 0, 1) * (way.size() - 1);
            int i = Math.min(way.size() - 2, (int) u);
            Vec3 at = way.get(i).lerp(way.get(i + 1), u - i);
            setPos(at.x, at.y, at.z);
            if (age % 4 == 0) {
                sound(at, SoundEvents.SOUL_SAND_STEP, .8f, 1.3f);
            }
        }
        if (age == STEP_TICKS) {
            Vec3 at = way.get(way.size() - 1);
            caster.stopRiding();
            caster.teleportTo(at.x, at.y + .02, at.z);
            caster.resetFallDistance();
            sound(at, SoundEvents.SOUL_ESCAPE.value(), 1.2f, .8f);
        }
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    protected void positionRider(Entity rider, MoveFunction move) {
        move.accept(rider, getX(), getY() + .02, getZ());
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    // ---------------------------------------------------------------- 5. Perpetual Plot

    public static VigilScene plot(LivingEntity caster, AbstractSpell spell, float power) {
        end(of(caster, Kind.PLOT));
        Vec3 at = SpellUtil.aimedGround(caster.level(), caster, 16);
        VigilScene s = spawn(caster, spell, Kind.PLOT, at, PLOT_LIFE, power, null);
        s.size(PLOT_R);
        s.sound(at, SoundEvents.BELL_BLOCK, 1.4f, .5f);
        s.sound(at, SoundEvents.ROOTED_DIRT_BREAK, 2, .6f);
        return s;
    }

    /** {@code by} struck where one does not strike. */
    static void struck(LivingEntity by) {
        for (VigilScene s : all(VigilScene.class, by.level(), s -> s.getKind() == Kind.PLOT && s.age(0) > 8 && !s.ally(by) && s.position().distanceTo(by.position()) <= PLOT_R + .5)) {
            s.raiseStone(by);
        }
    }

    private ListTag stones() {
        return more().getList("stones", Tag.TAG_COMPOUND).copy();
    }

    /** How many stones bear {@code e}'s name. */
    public int stonesOf(Entity e) {
        int n = 0;
        ListTag l = more().getList("stones", Tag.TAG_COMPOUND);
        for (int i = 0; i < l.size(); i++) {
            n += l.getCompound(i).getInt("id") == e.getId() && !l.getCompound(i).contains("gone") ? 1 : 0;
        }
        return n;
    }

    private void stones(ListTag l) {
        CompoundTag t = more().copy();
        t.put("stones", l);
        more(t);
    }

    private void raiseStone(LivingEntity by) {
        calm.put(by.getId(), 0);
        ListTag l = stones();
        float a = stones++ * 2.4f + seed(), r = 1.6f + 5.6f * ((stones * 37) % 100) / 100f;
        Vec3 at = SpellUtil.groundAt(level(), position().add(Mth.cos(a) * r, 0, Mth.sin(a) * r), 4, 1);
        CompoundTag c = new CompoundTag();
        c.putInt("id", by.getId());
        c.putString("name", by.getName().getString());
        c.putFloat("x", (float) (at.x - getX()));
        c.putFloat("y", (float) (at.y - getY()));
        c.putFloat("z", (float) (at.z - getZ()));
        c.putInt("t", (int) age(0));
        l.add(c);
        stones(l);
        sound(at, SoundEvents.DEEPSLATE_PLACE, 1.4f, .6f);
        sound(at, SoundEvents.BELL_BLOCK, .5f, .8f);
        if (stonesOf(by) >= STONES) {
            by.addEffect(new MobEffectInstance(ModEffects.ENTANGLED, ROOTED, 0));
            hurt(by, power * .5f);
            sound(by.position(), SoundEvents.SOUL_ESCAPE.value(), 1.6f, .5f);
            while (stonesOf(by) > 0) {
                takeStone(by);
            }
        }
    }

    /** One stone the fewer with {@code e}'s name on it. */
    private void takeStone(LivingEntity e) {
        ListTag l = stones();
        for (int i = 0; i < l.size(); i++) {
            CompoundTag c = l.getCompound(i);
            if (c.getInt("id") == e.getId() && !c.contains("gone")) {
                c.putInt("gone", (int) age(0));
                break;
            }
        }
        stones(l);
    }

    private void watched(int age) {
        if (age % 5 != 0) {
            return;
        }
        for (LivingEntity e : enemies(PLOT_R, position())) {
            if (stonesOf(e) == 0) {
                continue;
            }
            // One who plays kneels; a beast need only hold its teeth, for longer
            boolean player = e instanceof Player, still = player ? e.isShiftKeyDown() : true;
            int t = still ? calm.getOrDefault(e.getId(), 0) + 5 : 0;
            if (t >= (player ? KNEELS : KNEELS * 3)) {
                takeStone(e);
                sound(e.position(), SoundEvents.DEEPSLATE_BREAK, .8f, .8f);
                t = 0;
            }
            calm.put(e.getId(), t);
        }
    }

    // ---------------------------------------------------------------- 6. Ivory Graft

    @Nullable
    public static VigilScene graft(LivingEntity caster, AbstractSpell spell, float power, LivingEntity to) {
        VigilScene trace = meant(caster, 12, true);
        if (trace == null || trace.dead == null) {
            return null;
        }
        end(on(to, Kind.GRAFT));
        VigilScene s = spawn(caster, spell, Kind.GRAFT, to.position(), GRAFT_LIFE, power, to);
        s.count(GRAFT_HITS);
        s.state(trace.dead.limbs().ordinal());
        trace.goesOut();
        s.lend(to, true);
        s.sound(middle(to), SoundEvents.BONE_BLOCK_PLACE, 1.2f, 1.3f);
        s.sound(middle(to), SoundEvents.DECORATED_POT_INSERT, 1.2f, 1.2f);
        return s;
    }

    private static void modify(LivingEntity e, Holder<Attribute> what, ResourceLocation id, double by, AttributeModifier.Operation how) {
        AttributeInstance a = e.getAttribute(what);
        if (a != null) {
            a.removeModifier(id);
            if (by != 0) {
                a.addTransientModifier(new AttributeModifier(id, by, how));
            }
        }
    }

    public Dead.Limbs limbs() {
        return Dead.Limbs.values()[Mth.clamp(state(), 0, Dead.Limbs.values().length - 1)];
    }

    private void lend(LivingEntity e, boolean on) {
        double k = on ? 1 : 0;
        AttributeModifier.Operation part = AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, plus = AttributeModifier.Operation.ADD_VALUE;
        switch (limbs()) {
            case WOLF -> modify(e, Attributes.MOVEMENT_SPEED, GRAFT_ID, .22 * k, part);
            case BEAR -> {
                modify(e, Attributes.ATTACK_DAMAGE, GRAFT_ID, .20 * k, part);
                modify(e, Attributes.KNOCKBACK_RESISTANCE, GRAFT_ID, .5 * k, plus);
            }
            case BIRD -> modify(e, Attributes.JUMP_STRENGTH, GRAFT_ID, .30 * k, part);
            case SERPENT -> modify(e, Attributes.ARMOR, GRAFT_ID, 2 * k, plus);
            case OTHER -> modify(e, Attributes.ARMOR, GRAFT_ID, 5 * k, plus);
        }
    }

    private void worn(int age) {
        LivingEntity t = target();
        if (t == null || !t.isAlive()) {
            discard();
            return;
        }
        follow(t, 0);
        if (limbs() == Dead.Limbs.BIRD && age % 10 == 0) {
            t.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 25, 0, false, false, true));
        } else if (limbs() == Dead.Limbs.SERPENT) {
            t.removeEffect(MobEffects.POISON);
        }
    }

    /** A blow on {@code e}: the bones they were lent take it too. */
    static void knocked(LivingEntity e) {
        VigilScene s = on(e, Kind.GRAFT);
        if (s != null && s.count() > 0) {
            s.count(s.count() - 1);
            s.act();
            if (s.count() == 0) {
                s.sound(middle(e), SoundEvents.BONE_BLOCK_BREAK, 1.4f, 1.1f);
                s.discard();
            }
        }
    }

    // ---------------------------------------------------------------- 7. The Vigil

    /** The Trace {@code caster} may sit by: at hand, and that has not answered yet. */
    @Nullable
    public static VigilScene beside(LivingEntity caster) {
        VigilScene s = meant(caster, 3.5, false);
        return s == null || s.answered || s.dead == null ? null : s;
    }

    /** It answers: 0 who, 1 what, 2 how. */
    public static void ask(LivingEntity caster, AbstractSpell spell, float power, VigilScene trace, int question) {
        Dead d = trace.dead;
        if (d == null) {
            return;
        }
        trace.answered = true;
        trace.act();
        Component says;
        switch (question) {
            case 0 -> {
                end(of(caster, Kind.SEEK));
                if (d.killerName() == null) {
                    says = Component.translatable("ui.arcanes_oublies.vigil.no_killer", d.name());
                } else {
                    VigilScene s = spawn(caster, spell, Kind.SEEK, caster.position(), SEEK_LIFE, power, caster);
                    s.dead = d;
                    s.end(d.killerAt());
                    says = Component.translatable("ui.arcanes_oublies.vigil.killer", d.name(), d.killerName());
                }
            }
            case 1 -> {
                end(of(caster, Kind.REVEAL));
                VigilScene s = spawn(caster, spell, Kind.REVEAL, trace.position(), REVEAL_LIFE, power, caster);
                int n = s.reveal();
                says = Component.translatable("ui.arcanes_oublies.vigil.hidden", n);
            }
            default -> {
                long till = caster.level().getGameTime() + WEAK_LIFE;
                LEARNT.computeIfAbsent(caster.getUUID(), u -> new HashMap<>()).put(d.type(), till);
                for (LivingEntity e : trace.level().getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(16), e -> SpellUtil.isAlly(caster, e))) {
                    LEARNT.computeIfAbsent(e.getUUID(), u -> new HashMap<>()).put(d.type(), till);
                }
                says = Component.translatable("ui.arcanes_oublies.vigil.weak", d.type().getDescription());
            }
        }
        if (caster instanceof ServerPlayer p) {
            p.displayClientMessage(says, false);
        }
        trace.sound(trace.position(), SoundEvents.SOUL_ESCAPE.value(), 1.4f, .7f);
        trace.wisps(trace.position().add(0, .8, 0), 12, .25);
    }

    /** What {@code by} knows of {@code e}'s kind makes their blows this much heavier. */
    static float learnt(LivingEntity by, LivingEntity e) {
        Map<EntityType<?>, Long> known = LEARNT.get(by.getUUID());
        Long till = known == null ? null : known.get(e.getType());
        return till != null && till > by.level().getGameTime() ? WEAK : 1;
    }

    private static boolean hides(BlockState b) {
        return b.getBlock() instanceof TripWireBlock || b.getBlock() instanceof TripWireHookBlock || b.getBlock() instanceof PressurePlateBlock || b.getBlock() instanceof WeightedPressurePlateBlock
                || b.getBlock() instanceof TrappedChestBlock || b.getBlock() instanceof TntBlock || b.getBlock() instanceof TrapDoorBlock || b.getBlock() instanceof PistonBaseBlock || b.is(Blocks.DISPENSER)
                || b.is(Blocks.SCULK_SENSOR) || b.is(Blocks.SCULK_SHRIEKER);
    }

    /** What is hidden about it: traps, false doors, whoever is not to be seen. How many. */
    private int reveal() {
        List<Long> found = new ArrayList<>();
        int r = (int) REVEAL_R;
        BlockPos at = blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-r, -10, -r), at.offset(r, 10, r))) {
            if (found.size() < 160 && p.distSqr(at) <= r * r && level().isLoaded(p) && hides(level().getBlockState(p))) {
                found.add(p.asLong());
            }
        }
        int n = found.size();
        for (LivingEntity e : enemies(REVEAL_R, position())) {
            if (e.isInvisible()) {
                e.addEffect(new MobEffectInstance(MobEffects.GLOWING, REVEAL_LIFE, 0, false, false));
                n++;
            }
        }
        CompoundTag t = new CompoundTag();
        t.putLongArray("found", found);
        more(t);
        return n;
    }

    // ---------------------------------------------------------------- 8. The Grand Procession

    public static VigilScene procession(LivingEntity caster, AbstractSpell spell, float power) {
        end(of(caster, Kind.PROCESSION));
        pay(caster, 3, true);
        Vec3 way = NightmareSpell.facing(caster);
        VigilScene s = spawn(caster, spell, Kind.PROCESSION, SpellUtil.groundAt(caster.level(), caster.position().subtract(way.scale(3.5)), 4, 1), GATE_LIFE + 30, power, caster);
        s.aim(way);
        s.end(caster.position());
        s.sound(s.position(), SoundEvents.BELL_BLOCK, 4, .4f);
        s.sound(s.position(), SoundEvents.DEEPSLATE_PLACE, 4, .4f);
        return s;
    }

    /** How far the first of them have gone (blocks). */
    public float gone(float partialTicks) {
        return Mth.clamp((age(partialTicks) - GATE_OPENS) * .17f, 0, LONG);
    }

    /** Whether {@code at} is where they go by. */
    private boolean goesBy(Vec3 at) {
        Vec3 d = at.subtract(position()), way = aim();
        double along = d.dot(way), aside = Math.abs(d.x * way.z - d.z * way.x);
        return along > -1 && along < gone(0) && aside < WIDE && Math.abs(d.y) < 8;
    }

    /** The gate of someone {@code e} is with, near enough to give them back. */
    @Nullable
    private static VigilScene gateFor(LivingEntity e) {
        List<VigilScene> l = all(VigilScene.class, e.level(), s -> s.getKind() == Kind.PROCESSION && s.state() == 0 && s.age(0) < GATE_LIFE && s.ally(e) && s.casterId() != e.getId() && s.distanceTo(e) < LONG + 8);
        return l.isEmpty() ? null : l.get(0);
    }

    /** {@code e} would die: whether the gate keeps them for now. */
    static boolean keptFromDeath(LivingEntity e) {
        VigilScene gate = gateFor(e);
        if (gate == null) {
            return false;
        }
        gate.giveBack(e);
        return true;
    }

    /** {@code e} is among the living again, for as long as the gate stands. */
    private void giveBack(LivingEntity e) {
        e.setHealth(Math.max(1, e.getMaxHealth() * .5f));
        e.clearFire();
        end(on(e, Kind.SPECTRE));
        VigilScene s = spawn(e, null, Kind.SPECTRE, e.position(), GATE_LIFE + 40 - (int) age(0), 1, e);
        s.count(getId());
        s.sound(e.position(), SoundEvents.SOUL_ESCAPE.value(), 2, .6f);
        s.wisps(middle(e), 30, .5);
    }

    /** {@code p} has fallen. */
    static void fell(Player p) {
        FELL.removeIf(f -> p.level().getGameTime() - f.when > FALLEN || f.who.equals(p.getUUID()));
        FELL.add(new Fallen(p.getUUID(), p.level().getGameTime(), p.level(), p.position()));
    }

    private void goesOn(LivingEntity caster, int age) {
        if (state() != 0) {
            return;
        }
        if (caster.position().distanceTo(end()) > 5) {
            // It closes when no one keeps it
            closes(false);
            return;
        }
        if (age >= GATE_LIFE) {
            closes(true);
            return;
        }
        if (age % 40 == 20) {
            sound(position().add(aim().scale(gone(0) * .5)), SoundEvents.SOUL_SAND_STEP, 3, .5f);
            sound(position(), SoundEvents.BELL_BLOCK, 1, .4f);
        }
        if (age % 10 == 0) {
            for (LivingEntity e : enemies(LONG + WIDE, position().add(aim().scale(LONG * .5)))) {
                if (goesBy(e.position())) {
                    VigilScene s = on(e, Kind.DRAINED);
                    if (s == null) {
                        s = spawn(e, null, Kind.DRAINED, e.position(), DRAINED_LIFE, 1, e);
                    }
                    s.drain(e);
                }
            }
        }
        if (age % 20 == 10 && level() instanceof ServerLevel server) {
            for (Fallen f : FELL) {
                ServerPlayer p = server.getServer().getPlayerList().getPlayer(f.who);
                if (p != null && p.isAlive() && p != caster && f.level == level() && level().getGameTime() - f.when <= FALLEN && f.at.distanceTo(position()) < LONG + 20 && SpellUtil.isAlly(caster, p)
                        && seen.add(f.who)) {
                    Vec3 at = position().add(aim().scale(5));
                    p.teleportTo(server, at.x, at.y, at.z, p.getYRot(), p.getXRot());
                    giveBack(p);
                }
            }
        }
    }

    /** The gate shuts: those it gave back stay, if it stood to the end; or go with the others. */
    private void closes(boolean held) {
        state(held ? 1 : 2);
        endIn(30);
        sound(position(), SoundEvents.BELL_BLOCK, 4, .35f);
        for (VigilScene s : all(VigilScene.class, level(), s -> s.getKind() == Kind.SPECTRE && s.count() == getId())) {
            LivingEntity e = s.target();
            s.discard();
            if (e != null && e.isAlive()) {
                if (held) {
                    e.setHealth(Math.max(1, e.getMaxHealth() * GIVEN_BACK));
                } else {
                    e.hurt(level().damageSources().genericKill(), Float.MAX_VALUE);
                }
            }
        }
    }

    private void drain(LivingEntity e) {
        count(Math.min(count() + 1, Math.round(DRAINS / .02f)));
        endIn(DRAINED_LIFE);
        modify(e, Attributes.MAX_HEALTH, DRAIN_ID, -.02 * count(), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        if (e.getHealth() > e.getMaxHealth()) {
            e.setHealth(e.getMaxHealth());
        }
    }

    // ---------------------------------------------------------------- its life

    @Override
    protected boolean alone() {
        return switch (getKind()) {
            case TRACE, DRAINED, SPECTRE -> true;
            default -> false;
        };
    }

    @Override
    protected void work(LivingEntity caster, int age) {
        switch (getKind()) {
            case TRACE -> traceWaits(age);
            case KNELL -> tolls(age);
            case BEARERS -> {
                LivingEntity t = target();
                if (t == null || !t.isAlive()) {
                    discard();
                } else {
                    follow(t, 0);
                }
            }
            case GUEST -> helps(caster, age);
            case STEP -> walksAgain(caster, age);
            case PLOT -> watched(age);
            case GRAFT -> worn(age);
            case SEEK -> {
                follow(caster, 0);
                if (age % 10 == 0 && dead != null && dead.killer() != null && ((ServerLevel) level()).getEntity(dead.killer()) instanceof Entity k) {
                    end(k.position());
                }
            }
            case REVEAL -> {
            }
            case PROCESSION -> goesOn(caster, age);
            case SPECTRE, DRAINED -> {
                LivingEntity t = target();
                if (t == null || !t.isAlive()) {
                    discard();
                } else {
                    follow(t, 0);
                }
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        boolean first = !isRemoved();
        super.remove(reason);
        if (!first || level().isClientSide) {
            return;
        }
        LivingEntity t = target();
        switch (getKind()) {
            case GRAFT -> {
                if (t != null) {
                    lend(t, false);
                }
            }
            case DRAINED -> {
                if (t != null) {
                    modify(t, Attributes.MAX_HEALTH, DRAIN_ID, 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
                }
            }
            case PROCESSION -> {
                if (state() == 0) {
                    closes(false);
                }
            }
            default -> {
            }
        }
    }
}
