package com.waylays.arcanes.entity.frost;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.KindScene;
import com.waylays.arcanes.entity.SpellEffectEntity;
import com.waylays.arcanes.entity.wall.Solid;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModEntities;
import com.waylays.arcanes.spells.SpellUtil;
import com.waylays.arcanes.spells.nightmare.NightmareSpell;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The White Silence at work. It does not freeze: it takes warmth away, step by step. Whoever is touched goes through three steps of cold ({@link Kind#COLD}): chilled
 * (slower), rimed (slower still, their spells slower to come back), brittle (no longer slowed, but the next blow of arms breaks something). Each spell is a kind of
 * this scene.
 * <ul>
 * <li>{@link Kind#EMBER}: warmth drawn out of someone into the caster's palm, then given: to an ally, or back to one gone cold, all at once.</li>
 * <li>{@link Kind#SEED}: a crystal on a foe's back: it shows them through walls, lays them open, grows by itself and at every blow, and is harvested.</li>
 * <li>{@link Kind#VAULT}: a dome of old ice, harder at each blow it takes, that one great blow breaks.</li>
 * <li>{@link Kind#WHITEOUT}: a mist that takes the world from the eyes of foes.</li>
 * <li>{@link Kind#TIDE}: a wave lifted along the caster's gaze and stopped: ground to walk on.</li>
 * <li>{@link Kind#WAKE}: a road of ice under the caster's feet, that others may take after them.</li>
 * <li>{@link Kind#RIME}: ice under one foe's soles, and theirs alone.</li>
 * <li>{@link Kind#SUPERCOOL}: water too cold to stay water, that takes at the first blow, from body to body.</li>
 * <li>{@link Kind#SILENCE}: a snowflake as wide as a field, that comes down.</li>
 * </ul>
 */
public class FrostScene extends KindScene<FrostScene.Kind> implements Solid {
    public enum Kind { COLD, EMBER, SEED, VAULT, WHITEOUT, TIDE, WAKE, RIME, SUPERCOOL, SILENCE }

    /** Ticks a step of cold takes to melt. */
    public static final int MELTS = 100;
    public static final float BRITTLE = 1.3f;
    public static final int EMBER_DRAWS = 80, EMBER_KEEPS = 200;
    public static final double EMBER_FAR = 14;
    public static final int FACETS = 6, SEED_LIFE = 320, SEED_GROWS = 30, SEED_HOLDS = 30, SEED_MANA = 8, SEED_FLIES = 14;
    /** What each facet adds to the harm its bearer takes from the caster's side; how far it leaps when they die, how far its needles fly. */
    public static final float SEED_BARES = .03f, SEED_LEAPS = 10, SEED_NEEDLES = 6;
    public static final float VAULT_R = 4, HARDER = .08f, SHATTERS = .25f;
    public static final int VAULT_LIFE = 160, VAULT_MOST = 8;
    public static final float MIST_R = 9, MIST_SEES = 4;
    public static final int MIST_LIFE = 200;
    public static final int TIDE_LIFE = 400, TIDE_RISES = 14, TIDE_STEPS = 40;
    public static final float TIDE_WIDE = 1.9f, STEP = .5f;
    public static final int WAKE_RUNS = 100, WAKE_LASTS = 160;
    public static final float WAKE_WIDE = 1.05f;
    public static final int RIME_LIFE = 120;
    public static final float ZONE = 7, HOP = 3;
    public static final int ARMED = 240, GRIPS = 30, HOP_TICKS = 3;
    public static final float SILENCE_R = 28;
    /** The Great Silence: sounds die, all stops, it comes down, it touches the ground, it is over. */
    public static final int HUSH = 60, STILL = 160, LANDS = 205, SILENCE_LIFE = 224;

    private static final ResourceLocation COLD_ID = ArcanesOublies.id("cold");

    /** Who the cold takes, and when (SUPERCOOL): number, tick. */
    private final List<int[]> chain = new ArrayList<>();
    /** What was in the air when all stopped (SILENCE). */
    private final Map<Integer, Vec3> stopped = new HashMap<>();
    /** The road and the wave: their points (x, y, z, when it is there, when it is gone), worked out from {@link #more}. */
    private float[][] path = new float[0][];
    private CompoundTag read;
    /** The one who skates, on the side that moves them: how fast, which way. */
    private float pace = .42f;
    @Nullable
    private Vec3 heading;
    /** The one who slips, on the side that moves them: how they were going. */
    private Vec3 slide = Vec3.ZERO;

    public FrostScene(EntityType<? extends FrostScene> type, Level level) {
        super(type, level);
    }

    @Override
    protected Kind[] kinds() {
        return Kind.values();
    }

    private static FrostScene spawn(LivingEntity caster, @Nullable AbstractSpell spell, Kind kind, Vec3 at, int life, float power, @Nullable LivingEntity target) {
        FrostScene s = new FrostScene(ModEntities.FROST_SCENE.get(), caster.level());
        s.begin(caster, spell, kind, at, life, power, target);
        return s;
    }

    @Nullable
    public static FrostScene of(LivingEntity caster, Kind kind) {
        return of(FrostScene.class, caster, kind);
    }

    @Nullable
    public static FrostScene on(LivingEntity target, Kind kind) {
        return on(FrostScene.class, target, kind);
    }

    private static Vec3 middle(Entity e) {
        return e.getBoundingBox().getCenter();
    }

    private void puff(Vec3 at, int n, double spread) {
        SpellUtil.particles(level(), ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, n, spread, spread, spread, .04);
    }

    // ---------------------------------------------------------------- the steps of cold

    /** How cold {@code e} is: 0 (not at all) to 3 (brittle). */
    public static int cold(LivingEntity e) {
        FrostScene s = on(e, Kind.COLD);
        return s == null ? 0 : s.count();
    }

    /** {@code e} goes {@code steps} further into the cold, by {@code by}. */
    public static void chill(LivingEntity e, int steps, LivingEntity by) {
        if (e.level().isClientSide || !e.isAlive() || steps <= 0) {
            return;
        }
        FrostScene s = on(e, Kind.COLD);
        if (s == null) {
            s = spawn(e, null, Kind.COLD, e.position(), MELTS, 1, e);
        }
        int before = s.count(), now = Math.min(3, before + steps);
        s.count(now);
        s.endIn(MELTS);
        s.act();
        s.slow(e);
        if (now > before) {
            s.sound(middle(e), now == 3 ? SoundEvents.GLASS_BREAK : SoundEvents.POWDER_SNOW_STEP, now == 3 ? .5f : 1, now == 3 ? 1.6f : 1.3f);
        }
    }

    /** All the cold leaves {@code e}. */
    public static void warm(LivingEntity e) {
        FrostScene s = on(e, Kind.COLD);
        if (s != null) {
            s.discard();
        }
    }

    private static void modify(LivingEntity e, Holder<Attribute> what, double by, AttributeModifier.Operation how) {
        AttributeInstance a = e.getAttribute(what);
        if (a != null) {
            a.removeModifier(COLD_ID);
            if (by != 0) {
                a.addTransientModifier(new AttributeModifier(COLD_ID, by, how));
            }
        }
    }

    private void slow(LivingEntity e) {
        int n = isRemoved() ? 0 : count();
        modify(e, Attributes.MOVEMENT_SPEED, n == 1 ? -.10 : n == 2 ? -.20 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        modify(e, AttributeRegistry.COOLDOWN_REDUCTION, n == 2 ? -.10 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    /** Whether there is a fire within two blocks of {@code e}. */
    private static boolean byAFire(LivingEntity e) {
        if (e.isOnFire()) {
            return true;
        }
        for (BlockPos p : BlockPos.betweenClosed(e.blockPosition().offset(-2, -1, -2), e.blockPosition().offset(2, 1, 2))) {
            BlockState b = e.level().getBlockState(p);
            if (b.is(BlockTags.FIRE) || b.is(Blocks.MAGMA_BLOCK) || b.getFluidState().is(FluidTags.LAVA) || CampfireBlock.isLitCampfire(b)) {
                return true;
            }
        }
        return false;
    }

    private void coldWorks(int age) {
        LivingEntity e = target();
        if (e == null || !e.isAlive()) {
            discard();
            return;
        }
        follow(e, 0);
        if (age % 10 == 5 && byAFire(e)) {
            sound(middle(e), SoundEvents.FIRE_EXTINGUISH, .4f, 1.6f);
            discard();
        } else if (age >= getLife() - 1) {
            count(count() - 1);
            if (count() <= 0) {
                discard();
            } else {
                endIn(MELTS);
                slow(e);
            }
        }
    }

    // ---------------------------------------------------------------- 1. Heat Debt

    /** Begins to draw {@code target}'s warmth; null if there is no one there. */
    @Nullable
    public static FrostScene draw(LivingEntity caster, AbstractSpell spell, float power) {
        LivingEntity target = SpellUtil.aimedEnemy(caster.level(), caster, EMBER_FAR);
        if (target == null) {
            return null;
        }
        FrostScene old = of(caster, Kind.EMBER);
        if (old != null) {
            old.discard();
        }
        FrostScene s = spawn(caster, spell, Kind.EMBER, caster.position(), EMBER_DRAWS + EMBER_KEEPS, power, target);
        s.sound(middle(target), SoundEvents.FIRE_AMBIENT, .8f, .6f);
        return s;
    }

    private void drawing(LivingEntity caster, int age) {
        follow(caster, 0);
        if (state() != 0) {
            return;
        }
        LivingEntity t = target();
        if (t == null || !t.isAlive() || t.distanceTo(caster) > EMBER_FAR + 3 || !caster.hasLineOfSight(t) || count() >= 100) {
            hold();
        } else if (age % 8 == 4) {
            count(Math.min(100, count() + 11));
            hurt(t, power * .20f);
            if (count() > 44 && count() < 56) {
                chill(t, 1, caster);
            }
            sound(middle(t), SoundEvents.CANDLE_EXTINGUISH, .7f, 1.4f - count() * .006f);
        }
    }

    /** What was drawn is kept in the palm. */
    private void hold() {
        if (count() < 10) {
            NightmareSpell.closeRecast("heat_debt", getLivingOwner());
            discard();
            return;
        }
        state(1);
        endIn(EMBER_KEEPS);
    }

    /** Gives the ember to whoever {@code caster} looks at (to themselves, if it is no one): warmth to a friend; to a foe gone cold, all of it at once. */
    public void give(LivingEntity caster) {
        LivingEntity to = looked(caster, EMBER_FAR, e -> true);
        if (to == null) {
            to = caster;
        }
        float heat = count() / 100f;
        end(middle(to));
        entityTo(to);
        if (ally(to)) {
            warm(to);
            to.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            to.removeEffect(MobEffects.DIG_SLOWDOWN);
            to.setTicksFrozen(0);
            to.addEffect(new MobEffectInstance(ModEffects.WARMED, (int) (80 + 160 * heat), 0));
            sound(middle(to), SoundEvents.FIRECHARGE_USE, .6f, 1.3f);
        } else {
            int cold = cold(to);
            hurt(to, power * heat * (.4f + 1.0f * cold));
            if (cold > 0) {
                warm(to);
                sound(middle(to), SoundEvents.GLASS_BREAK, 1.2f, .8f);
                SpellUtil.particles(level(), ParticleTypes.CLOUD, to.getX(), to.getY(.5), to.getZ(), 10 + 8 * cold, .4, .5, .4, .12);
            }
            sound(middle(to), SoundEvents.FIRECHARGE_USE, .8f, .9f);
        }
        SpellUtil.particles(level(), ParticleTypes.FLAME, to.getX(), to.getY(.5), to.getZ(), 14, .3, .4, .3, .03);
        state(2);
        endIn(8);
    }

    private void entityTo(LivingEntity to) {
        CompoundTag t = more().copy();
        t.putInt("to", to.getId());
        more(t);
    }

    // ---------------------------------------------------------------- 2. Hexagonal Seed

    @Nullable
    public static FrostScene seed(LivingEntity caster, AbstractSpell spell, float power) {
        LivingEntity target = SpellUtil.aimedEnemy(caster.level(), caster, 20);
        if (target == null) {
            return null;
        }
        for (FrostScene old : new FrostScene[]{of(caster, Kind.SEED), on(target, Kind.SEED)}) {
            if (old != null) {
                old.discard();
            }
        }
        FrostScene s = spawn(caster, spell, Kind.SEED, target.position(), SEED_LIFE, power, target);
        s.act();
        s.sound(middle(target), SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, .7f);
        return s;
    }

    /** A facet more, if the last is not too fresh. */
    private void grows(boolean fed) {
        if (state() != 0 || count() >= FACETS || fed && count() > 0 && sinceAct(0) < 8) {
            return;
        }
        count(count() + 1);
        act();
        Vec3 at = position().add(0, 1, 0);
        sound(at, SoundEvents.AMETHYST_BLOCK_CHIME, fed ? 1.6f : 1, (float) Math.pow(2, (count() * 2 - 7) / 12f));
        if (count() == FACETS) {
            sound(at, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.6f, 1.2f);
        }
    }

    /** {@code e} struck, or cast: what grows on their back feeds on it. */
    static void spent(LivingEntity e) {
        FrostScene s = on(e, Kind.SEED);
        if (s != null) {
            s.grows(true);
        }
    }

    /** {@code e} was struck by {@code by}: what those who sowed it do to them feeds it too. */
    static void reaped(LivingEntity e, LivingEntity by) {
        FrostScene s = on(e, Kind.SEED);
        if (s != null && s.sowers(by)) {
            s.grows(true);
        }
    }

    private boolean sowers(Entity by) {
        return by == getOwner() || ally(by);
    }

    /** How much worse the crystal makes what {@code by} does to {@code e}: 1 with none there. */
    static float bared(LivingEntity e, Entity by) {
        FrostScene s = on(e, Kind.SEED);
        return s == null || s.state() != 0 || !s.sowers(by) ? 1 : 1 + SEED_BARES * s.count();
    }

    /** It is harvested: the more it grew, the worse for its bearer and the better for the caster; whole, it blooms. */
    public void burst() {
        LivingEntity t = target(), by = getLivingOwner();
        if (state() != 0 || t == null) {
            return;
        }
        int n = count();
        CompoundTag tag = more().copy();
        List<LivingEntity> near = n < 3 ? List.of() : enemies(SEED_NEEDLES, middle(t));
        tag.putIntArray("foes", near.stream().filter(e -> e != t).mapToInt(Entity::getId).toArray());
        more(tag);
        state(1);
        endIn(SEED_FLIES + 4);
        NightmareSpell.closeRecast("hexagonal_seed", by);
        sound(middle(t), SoundEvents.GLASS_BREAK, 1.6f, .8f);
        sound(middle(t), SoundEvents.AMETHYST_CLUSTER_BREAK, 1.6f, .7f);
        puff(middle(t), 10 + 6 * n, .5);
        if (n <= 0) {
            return;
        }
        if (n >= FACETS) {
            t.addEffect(new MobEffectInstance(ModEffects.STUNNED, SEED_HOLDS, 0));
            sound(middle(t), SoundEvents.AMETHYST_BLOCK_RESONATE, 2, .6f);
        }
        hurt(t, power * .42f * n);
        chill(t, n >= FACETS ? 3 : n >= 3 ? 2 : 1, by);
        for (LivingEntity e : near) {
            if (e != t) {
                hurt(e, power * .15f * n);
                chill(e, 1, by);
            }
        }
        returns(n);
    }

    /** What it took comes back to the caster: mana, and a little life. */
    private void returns(int n) {
        LivingEntity by = getLivingOwner();
        if (by == null || !by.isAlive() || n <= 0) {
            return;
        }
        by.heal(n);
        if (by instanceof ServerPlayer player) {
            MagicData magic = MagicData.getPlayerMagicData(player);
            float most = (float) player.getAttributeValue(AttributeRegistry.MAX_MANA);
            magic.addMana(Math.max(0, Math.min(n * SEED_MANA, most - magic.getMana())));
        }
    }

    private void seedGrows(int age) {
        LivingEntity t = target();
        if (state() != 0) {
            if (t != null && t.isAlive()) {
                follow(t, 0);
            }
            return;
        }
        if (t == null || !t.isAlive()) {
            leaps();
            return;
        }
        follow(t, 0);
        if (sinceAct(0) >= SEED_GROWS) {
            grows(false);
        }
        if (age >= getLife() - 1) {
            burst();
        }
    }

    /** Its bearer is dead: it goes to the next foe with half of what it was, or back to the caster. */
    private void leaps() {
        LivingEntity next = enemies(SEED_LEAPS, position()).stream().filter(e -> on(e, Kind.SEED) == null).min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(this))).orElse(null);
        if (next == null) {
            returns(count());
            NightmareSpell.closeRecast("hexagonal_seed", getLivingOwner());
            sound(position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 1.6f);
            state(2);
            endIn(SEED_FLIES);
            return;
        }
        CompoundTag tag = more().copy();
        tag.putFloat("x", (float) getX());
        tag.putFloat("y", (float) getY() + 1);
        tag.putFloat("z", (float) getZ());
        tag.putInt("leapt", (int) age(0));
        more(tag);
        count((count() + 1) / 2);
        act();
        retarget(next);
        sound(middle(next), SoundEvents.AMETHYST_BLOCK_CHIME, 1.6f, 1.5f);
    }

    // ---------------------------------------------------------------- 3. Blue Vault

    public static FrostScene vault(LivingEntity caster, AbstractSpell spell, float power) {
        FrostScene old = of(caster, Kind.VAULT);
        if (old != null) {
            old.discard();
        }
        FrostScene s = spawn(caster, spell, Kind.VAULT, caster.position(), VAULT_LIFE, power, caster);
        s.size(VAULT_R);
        s.sound(caster.position(), SoundEvents.GLASS_PLACE, 1.6f, .6f);
        s.sound(caster.position(), SoundEvents.POWDER_SNOW_PLACE, 1.6f, .7f);
        return s;
    }

    /** What is left of a blow of {@code amount} on {@code e}, if they are under a vault: it has made it harder, or broken it. */
    static float through(LivingEntity e, float amount, @Nullable Vec3 from) {
        List<FrostScene> over = all(FrostScene.class, e.level(), s -> s.getKind() == Kind.VAULT && s.state() == 0 && s.ally(e) && s.distanceTo(e) <= VAULT_R);
        if (over.isEmpty() || amount <= 0) {
            return amount;
        }
        FrostScene s = over.get(0);
        float left = amount * (1 - HARDER * s.count());
        s.act();
        s.end(from == null ? s.position().add(0, VAULT_R, 0) : s.position().add(from.subtract(s.position()).normalize().scale(VAULT_R)));
        if (amount > e.getMaxHealth() * SHATTERS) {
            s.state(1);
            s.endIn(14);
            s.sound(s.position(), SoundEvents.GLASS_BREAK, 2, .5f);
            s.puff(s.position().add(0, 1.5, 0), 60, 2);
        } else {
            s.count(Math.min(VAULT_MOST, s.count() + 1));
            s.sound(s.position(), SoundEvents.AMETHYST_BLOCK_HIT, 1.4f, .6f + .06f * s.count());
        }
        return left;
    }

    // ---------------------------------------------------------------- 4. Whiteout

    public static FrostScene whiteout(LivingEntity caster, AbstractSpell spell, float power) {
        Vec3 at = aimed(caster, 18);
        FrostScene s = spawn(caster, spell, Kind.WHITEOUT, at, MIST_LIFE, power, null);
        s.size(MIST_R);
        s.sound(at, SoundEvents.POWDER_SNOW_BREAK, 2, .5f);
        s.sound(at, SoundEvents.ELYTRA_FLYING, .25f, 1.6f);
        return s;
    }

    /** Whether the mist that is over {@code e} hides what is {@code far} from them (its caster's friends see through it). */
    public static boolean blind(LivingEntity e, double far) {
        return far > MIST_SEES && !all(FrostScene.class, e.level(), s -> s.getKind() == Kind.WHITEOUT && !s.friend(e) && s.over(e)).isEmpty();
    }

    /** Whether {@code e} is within it. */
    public boolean over(Entity e) {
        return e.position().distanceToSqr(position()) < size() * size() && age(0) > 6;
    }

    /** As {@link #ally}, on either side of the game. */
    public boolean friend(LivingEntity e) {
        LivingEntity c = caster();
        return c != null && (c == e || SpellUtil.isAlly(c, e));
    }

    /** A blast, or a great fire, tears it. */
    void torn() {
        if (getLife() - age(0) > 30) {
            endIn(30);
        }
    }

    // ---------------------------------------------------------------- 5. Arrested Tide, 6. Silver Wake: ground to walk on

    /** The points of the wave or of the road, in order: x, y, z, when it is there, when it is gone (ticks of its age). */
    public float[][] path() {
        CompoundTag t = more();
        if (t != read) {
            read = t;
            int[] p = t.getIntArray("path");
            path = new float[p.length / 5][];
            for (int i = 0; i < path.length; i++) {
                path[i] = new float[]{p[i * 5] / 32f, p[i * 5 + 1] / 32f, p[i * 5 + 2] / 32f, p[i * 5 + 3], p[i * 5 + 4]};
            }
        }
        return path;
    }

    private void path(List<float[]> points) {
        int[] p = new int[points.size() * 5];
        for (int i = 0; i < points.size(); i++) {
            float[] q = points.get(i);
            for (int k = 0; k < 5; k++) {
                p[i * 5 + k] = Math.round(q[k] * (k < 3 ? 32 : 1));
            }
        }
        CompoundTag t = new CompoundTag();
        t.putIntArray("path", p);
        more(t);
    }

    /** Whether there is water by {@code e}, or rain on them. */
    public static boolean water(LivingEntity e) {
        if (e.isInWaterOrRain() || e.level().isRainingAt(e.blockPosition().above())) {
            return true;
        }
        for (BlockPos p : BlockPos.betweenClosed(e.blockPosition().offset(-6, -4, -6), e.blockPosition().offset(6, 2, 6))) {
            if (e.level().getFluidState(p).is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }

    /**
     * A wave lifted at {@code caster}'s feet that runs the way they looked, turn after turn of their eyes ({@code looks}), then stops.
     */
    public static FrostScene tide(LivingEntity caster, AbstractSpell spell, float power, List<Vec3> looks) {
        FrostScene s = spawn(caster, spell, Kind.TIDE, caster.position(), TIDE_LIFE, power, null);
        List<float[]> points = new ArrayList<>();
        Vec3 first = looks.isEmpty() ? caster.getLookAngle() : looks.get(0), at = caster.position().add(NightmareSpell.facing(caster).scale(.9)).add(0, -.1, 0);
        s.aim(new Vec3(first.x, 0, first.z));
        for (int i = 0; i <= TIDE_STEPS; i++) {
            Vec3 look = looks.isEmpty() ? first : looks.get(Math.min(looks.size() - 1, i * looks.size() / (TIDE_STEPS + 1)));
            double flat = Math.max(.05, look.horizontalDistance());
            float there = 2 + i * (TIDE_RISES - 4f) / TIDE_STEPS;
            // A wave, not a puddle: over the ground it stands breast-high within a few steps (groundAt gives back what it was given where there is none)
            Vec3 ground = SpellUtil.groundAt(caster.level(), at.add(0, .5, 0), 2, 1);
            double low = ground.y - .1 + Math.min(1.1, i * .22);
            if (ground.y != at.y + .5 && at.y < low) {
                at = at.add(0, Math.min(low - at.y, STEP * .96), 0);
            }
            points.add(new float[]{(float) (at.x - s.getX()), (float) (at.y - s.getY()), (float) (at.z - s.getZ()), there, TIDE_LIFE});
            // No steeper than one can climb
            at = at.add(look.x / flat * STEP, Mth.clamp(look.y / flat, -.95, .95) * STEP, look.z / flat * STEP);
        }
        s.path(points);
        s.sound(caster.position(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.6f, .6f);
        s.sound(at, SoundEvents.GLASS_PLACE, 1.6f, .5f);
        return s;
    }

    public static FrostScene wake(LivingEntity caster, AbstractSpell spell, float power) {
        FrostScene old = of(caster, Kind.WAKE);
        if (old != null) {
            old.state(1);
        }
        FrostScene s = spawn(caster, spell, Kind.WAKE, caster.position(), WAKE_RUNS + WAKE_LASTS, power, caster);
        s.path(List.of(new float[]{0, -.05f, 0, 0, WAKE_LASTS}));
        s.sound(caster.position(), SoundEvents.TRIDENT_RIPTIDE_1.value(), .7f, 1.5f);
        return s;
    }

    /** Whether {@code e} skates on a road of their own. */
    @Nullable
    public static FrostScene skating(LivingEntity e) {
        FrostScene s = of(e, Kind.WAKE);
        return s != null && s.state() == 0 && s.age(0) < WAKE_RUNS ? s : null;
    }

    private void roadGrows(LivingEntity caster, int age) {
        if (state() == 0) {
            float[][] p = path();
            Vec3 at = caster.position().subtract(position());
            float[] last = p[p.length - 1];
            double far = at.distanceTo(new Vec3(last[0], last[1], last[2]));
            if (far > .45 && p.length < 400) {
                List<float[]> more = new ArrayList<>(List.of(p));
                // As many points as it takes for no gap in it
                int n = Math.min(6, (int) Math.ceil(far / .55));
                for (int k = 1; k <= n; k++) {
                    float u = k / (float) n;
                    more.add(new float[]{Mth.lerp(u, last[0], (float) at.x), Mth.lerp(u, last[1], (float) at.y - .05f), Mth.lerp(u, last[2], (float) at.z), age, age + WAKE_LASTS});
                }
                path(more);
            }
            caster.resetFallDistance();
            if (caster instanceof ServerPlayer player) {
                player.connection.aboveGroundTickCount = 0;
            }
            if (age % 6 == 0) {
                sound(caster.position(), SoundEvents.SNOW_STEP, .7f, 1.7f);
                puff(caster.position().add(0, .1, 0), 4, .25);
            }
            if (age >= WAKE_RUNS || caster.isPassenger()) {
                falls();
            }
        }
        if (age % 5 == 0) {
            for (LivingEntity e : allies(48, caster.position())) {
                if (e != caster && under(e)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 12, 3, false, false, true));
                }
            }
        }
    }

    /** The one who skates stops: the road stays a while. */
    void falls() {
        if (state() == 0) {
            state(1);
            endIn(WAKE_LASTS);
        }
    }

    /** Whether {@code e} stands on it. */
    private boolean under(Entity e) {
        List<VoxelShape> found = new ArrayList<>();
        fills(e.getBoundingBox().expandTowards(0, -.5, 0), found);
        return !found.isEmpty();
    }

    /** Both sides: whoever is on it is not falling. */
    private void bears() {
        Solid.All.mark(this);
        if (!level().isClientSide && tickCount % 10 == 0) {
            for (Player player : level().players()) {
                if (player instanceof ServerPlayer sp && player.distanceToSqr(this) < 80 * 80 && under(player)) {
                    sp.connection.aboveGroundTickCount = 0;
                }
            }
        }
        if (getKind() == Kind.TIDE && age(0) < TIDE_RISES + 6) {
            // Whoever is where it rises is lifted with it
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(24))) {
                if (Solid.All.moves(e)) {
                    List<VoxelShape> in = new ArrayList<>();
                    fills(e.getBoundingBox().deflate(.05), in);
                    if (!in.isEmpty()) {
                        double top = in.stream().mapToDouble(v -> v.max(net.minecraft.core.Direction.Axis.Y)).max().orElse(e.getY());
                        if (top - e.getY() < 2.2) {
                            e.setPos(e.getX(), Math.min(top + .01, e.getY() + .7), e.getZ());
                            e.setDeltaMovement(e.getDeltaMovement().multiply(1, 0, 1));
                        }
                    }
                }
            }
        }
    }

    @Override
    public void fills(AABB near, List<VoxelShape> out) {
        Kind kind = getKind();
        if (kind != Kind.TIDE && kind != Kind.WAKE) {
            return;
        }
        boolean tide = kind == Kind.TIDE;
        float[][] p = path();
        float age = age(0), wide = tide ? TIDE_WIDE : WAKE_WIDE, deep = tide ? .8f : .18f;
        double ox = near.getCenter().x - getX(), oz = near.getCenter().z - getZ(), reach = wide + 1 + near.getXsize() / 2;
        for (int i = 0; i < p.length; i++) {
            float[] q = p[i];
            if (age < q[3] || age > q[4] || (q[0] - ox) * (q[0] - ox) + (q[2] - oz) * (q[2] - oz) > reach * reach) {
                continue;
            }
            // Boxes side by side across it, that its edge is where it is seen
            float[] a = p[Math.max(0, i - 1)], b = p[Math.min(p.length - 1, i + 1)];
            float dx = b[0] - a[0], dz = b[2] - a[2], l = Math.max(.01f, Mth.sqrt(dx * dx + dz * dz)), sx = -dz / l, sz = dx / l;
            int n = Math.round(wide * 2);
            for (int k = -n; k <= n; k++) {
                double x = getX() + q[0] + sx * k * wide / n, z = getZ() + q[2] + sz * k * wide / n, y = getY() + q[1];
                Solid.All.box(x - .3, y - deep, z - .3, x + .3, y, z + .3, near, out);
            }
        }
    }

    /** The side that moves {@code e}: a step of their skating, faster the longer and the straighter. */
    void skate(LivingEntity e) {
        Vec3 look = e.getLookAngle();
        double flat = Math.max(.1, look.horizontalDistance());
        Vec3 want = new Vec3(look.x / flat, Mth.clamp(look.y / flat, -.7, .55), look.z / flat).normalize();
        if (heading == null) {
            heading = want;
        }
        double turn = Math.acos(Mth.clamp(heading.dot(want), -1, 1));
        pace = Mth.clamp(pace + .013f - (turn > .10 ? (float) turn * .30f : 0), .42f, 1.15f);
        heading = heading.add(want.subtract(heading).scale(.28)).normalize();
        Vec3 go = heading.scale(pace);
        e.setDeltaMovement(go.x, go.y + (e.onGround() && go.y < .1 ? 0 : .08), go.z);
        e.resetFallDistance();
        if (e.horizontalCollision) {
            pace = .42f;
        }
    }

    // ---------------------------------------------------------------- 7. Intimate Rime

    @Nullable
    public static FrostScene rime(LivingEntity caster, AbstractSpell spell, float power) {
        LivingEntity target = SpellUtil.aimedEnemy(caster.level(), caster, 16);
        if (target == null) {
            return null;
        }
        FrostScene old = on(target, Kind.RIME);
        if (old != null) {
            old.discard();
        }
        FrostScene s = spawn(caster, spell, Kind.RIME, target.position(), RIME_LIFE, power, target);
        s.sound(target.position(), SoundEvents.GLASS_STEP, 1.4f, 1.6f);
        s.sound(target.position(), SoundEvents.POWDER_SNOW_PLACE, 1.4f, 1.4f);
        return s;
    }

    /** The side that moves {@code e}: the ground gives them no hold; they keep going where they were going. */
    void slip(LivingEntity e) {
        Vec3 v = e.getDeltaMovement();
        if (!e.onGround() || e.isPassenger()) {
            slide = new Vec3(v.x, 0, v.z);
            return;
        }
        Vec3 now = slide.scale(.955).add(new Vec3(v.x, 0, v.z).scale(.22));
        double most = .62;
        if (now.length() > most) {
            now = now.normalize().scale(most);
        }
        if (e.horizontalCollision) {
            now = now.scale(.3);
        }
        slide = now;
        e.setDeltaMovement(now.x, v.y, now.z);
    }

    // ---------------------------------------------------------------- 8. Supercooling

    public static FrostScene supercool(LivingEntity caster, AbstractSpell spell, float power) {
        Vec3 at = aimed(caster, 20);
        FrostScene s = spawn(caster, spell, Kind.SUPERCOOL, at, ARMED, power, null);
        s.size(ZONE);
        s.sound(at, SoundEvents.AMETHYST_BLOCK_RESONATE, .7f, 1.9f);
        return s;
    }

    /** A blow fell: if the air was too cold to be air there, it takes; {@code hit} or {@code by}, whichever is a foe, first. */
    static void blow(LivingEntity hit, @Nullable LivingEntity by) {
        for (FrostScene s : all(FrostScene.class, hit.level(), s -> s.getKind() == Kind.SUPERCOOL && s.state() == 0 && s.age(0) > 5)) {
            for (LivingEntity e : new LivingEntity[]{hit, by}) {
                if (e != null && e.isAlive() && s.state() == 0 && !s.ally(e) && e.position().distanceTo(s.position()) <= ZONE) {
                    s.takes(e);
                }
            }
        }
    }

    private void takes(LivingEntity first) {
        state(1);
        List<LivingEntity> left = new ArrayList<>(enemies(ZONE + 2, position()));
        left.remove(first);
        List<LivingEntity> edge = new ArrayList<>(List.of(first));
        chain.add(new int[]{first.getId(), 0});
        ListTag links = new ListTag();
        int at = 0;
        // From body to body, no further than a hop
        while (!edge.isEmpty()) {
            at += HOP_TICKS;
            List<LivingEntity> next = new ArrayList<>();
            for (LivingEntity from : edge) {
                for (LivingEntity e : new ArrayList<>(left)) {
                    if (e.distanceTo(from) <= HOP + (e.getBbWidth() + from.getBbWidth()) * .5f) {
                        left.remove(e);
                        next.add(e);
                        chain.add(new int[]{e.getId(), at});
                        CompoundTag l = new CompoundTag();
                        l.putInt("a", from.getId());
                        l.putInt("b", e.getId());
                        l.putInt("t", at);
                        links.add(l);
                    }
                }
            }
            edge = next;
        }
        CompoundTag t = new CompoundTag();
        t.put("links", links);
        t.putInt("first", first.getId());
        more(t);
        endIn(at + GRIPS + 14);
        sound(middle(first), SoundEvents.GLASS_BREAK, 2, 1.2f);
    }

    private void taking() {
        int since = (int) sinceState(0);
        // (the first is struck within a tick of someone else's: it is taken at the next)
        List<int[]> now = new ArrayList<>(chain);
        now.removeIf(c -> c[1] > since);
        chain.removeAll(now);
        for (int[] c : now) {
            if (living(c[0]) instanceof LivingEntity e && e.isAlive()) {
                e.addEffect(new MobEffectInstance(ModEffects.STUNNED, GRIPS, 0));
                e.setDeltaMovement(Vec3.ZERO);
                e.hurtMarked = true;
                chill(e, 1, getLivingOwner());
                hurt(e, power * .5f);
                sound(middle(e), SoundEvents.GLASS_PLACE, 1.4f, .7f + since * .04f);
                puff(middle(e), 14, .4);
            }
        }
    }

    // ---------------------------------------------------------------- 9. The Great Silence

    public static FrostScene silence(LivingEntity caster, AbstractSpell spell, float power) {
        FrostScene s = spawn(caster, spell, Kind.SILENCE, caster.position(), SILENCE_LIFE, power, caster);
        s.size(SILENCE_R);
        s.sound(caster.position(), SoundEvents.BELL_RESONATE, 3, .5f);
        s.sound(caster.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 3, .5f);
        return s;
    }

    /** Whether all has stopped where {@code e} is. */
    @Nullable
    static FrostScene stillAt(Entity e) {
        List<FrostScene> found = all(FrostScene.class, e.level(), s -> s.getKind() == Kind.SILENCE && s.age(0) >= HUSH && s.age(0) < LANDS && s.distanceTo(e) < SILENCE_R);
        return found.isEmpty() ? null : found.get(0);
    }

    /** Where {@code caster} is hurt while it begins, it does not come. */
    void broken(LivingEntity caster) {
        if (age(0) < HUSH && state() == 0) {
            state(3);
            endIn(12);
            sound(caster.position(), SoundEvents.GLASS_BREAK, 2, .6f);
        }
    }

    private void silent(LivingEntity caster, int age) {
        if (state() == 3) {
            return;
        }
        if (caster.position().distanceTo(position()) > 2.5) {
            if (age < HUSH) {
                broken(caster);
                return;
            }
            // They stay where they opened it
            caster.teleportTo(getX(), getY(), getZ());
        }
        if (age == HUSH - 20) {
            for (LivingEntity e : enemies(SILENCE_R, position())) {
                chill(e, 1, caster);
            }
        }
        if (age == HUSH) {
            state(1);
            sound(position(), SoundEvents.GLASS_PLACE, 3, .5f);
            freezeWater();
            for (SpellEffectEntity other : level().getEntitiesOfClass(SpellEffectEntity.class, new AABB(position(), position()).inflate(SILENCE_R),
                    e -> e != this && e.getOwner() instanceof LivingEntity o && !ally(o) && !(e instanceof FrostScene))) {
                other.discard();
            }
        }
        if (age >= HUSH && age < LANDS) {
            hold(age);
        }
        if (age == STILL) {
            state(2);
        }
        if (age == LANDS) {
            lands(caster);
        }
    }

    /** What flies stops where it is. */
    private void hold(int age) {
        for (Projectile shot : level().getEntitiesOfClass(Projectile.class, new AABB(position(), position()).inflate(SILENCE_R))) {
            if (!stopped.containsKey(shot.getId()) && shot.getDeltaMovement().lengthSqr() > 1.0E-3) {
                stopped.put(shot.getId(), shot.position());
                shot.setNoGravity(true);
            }
        }
        for (Map.Entry<Integer, Vec3> e : stopped.entrySet()) {
            Entity shot = level().getEntity(e.getKey());
            if (shot != null) {
                shot.setPos(e.getValue());
                shot.setDeltaMovement(Vec3.ZERO);
                shot.hurtMarked = age % 5 == 0;
            }
        }
    }

    private void freezeWater() {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        BlockPos at = blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-12, -4, -12), at.offset(12, 3, 12))) {
            if (server.getBlockState(p).is(Blocks.WATER) && server.getFluidState(p).isSource() && server.getBlockState(p.above()).isAir()) {
                // As the game's own frost under boots: it melts by itself
                server.setBlockAndUpdate(p.immutable(), Blocks.FROSTED_ICE.defaultBlockState());
                server.scheduleTick(p.immutable(), Blocks.FROSTED_ICE, 100 + server.random.nextInt(80));
            }
        }
    }

    private void lands(LivingEntity caster) {
        for (LivingEntity e : enemies(SILENCE_R, position())) {
            int cold = cold(e);
            hurt(e, power * (.45f + .55f * cold));
            warm(e);
            puff(middle(e), 10 + 8 * cold, .5);
        }
        letGo();
        sound(position(), SoundEvents.GLASS_BREAK, 4, .4f);
        sound(position(), SoundEvents.AMETHYST_CLUSTER_BREAK, 4, .5f);
        SpellUtil.cameraShake(level(), position(), 16, SILENCE_R);
    }

    /** What hung in the air falls. */
    private void letGo() {
        for (Integer id : stopped.keySet()) {
            Entity shot = level().getEntity(id);
            if (shot != null) {
                shot.setNoGravity(false);
                shot.setDeltaMovement(0, -.15, 0);
                shot.hurtMarked = true;
            }
        }
        stopped.clear();
    }

    /** {@code e} did something where all has stopped: it costs them. */
    static void dared(LivingEntity e) {
        FrostScene s = stillAt(e);
        if (s != null && !s.ally(e)) {
            chill(e, 1, s.getLivingOwner());
        }
    }

    // ---------------------------------------------------------------- its life

    @Override
    protected void everywhere() {
        Kind kind = getKind();
        if (kind == Kind.TIDE || kind == Kind.WAKE) {
            bears();
        }
    }

    @Override
    protected boolean alone() {
        return switch (getKind()) {
            case TIDE, COLD -> true;
            default -> false;
        };
    }

    @Override
    protected void work(LivingEntity caster, int age) {
        switch (getKind()) {
            case COLD -> coldWorks(age);
            case EMBER -> drawing(caster, age);
            case SEED -> seedGrows(age);
            case VAULT -> {
                follow(caster, 0);
                caster.setSprinting(false);
                if (caster.getAttribute(Attributes.MOVEMENT_SPEED) != null && age % 20 == 0) {
                    puff(caster.position().add(0, 1, 0), 3, 2);
                }
            }
            case WHITEOUT -> {
                if (age % 10 == 0) {
                    for (LivingEntity e : enemies(size(), position())) {
                        if (e instanceof Mob mob && mob.getTarget() != null && mob.distanceTo(mob.getTarget()) > MIST_SEES) {
                            mob.setTarget(null);
                        }
                    }
                }
            }
            case WAKE -> roadGrows(caster, age);
            case RIME -> {
                LivingEntity t = target();
                if (t == null || !t.isAlive()) {
                    discard();
                } else {
                    follow(t, 0);
                }
            }
            case SUPERCOOL -> {
                if (state() == 1) {
                    taking();
                }
            }
            case SILENCE -> silent(caster, age);
            case TIDE -> {
            }
        }
    }

    @Override
    protected void finished(LivingEntity caster) {
        if (getKind() == Kind.VAULT && state() == 0) {
            // It held: it melts over those it kept
            for (LivingEntity e : allies(VAULT_R, position())) {
                e.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, count() >= 4 ? 1 : 0));
            }
            sound(position(), SoundEvents.AMETHYST_BLOCK_CHIME, 2, .8f);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        boolean first = !isRemoved();
        super.remove(reason);
        if (!first || level().isClientSide) {
            return;
        }
        switch (getKind()) {
            case COLD -> {
                if (target() != null) {
                    slow(target());
                }
            }
            case SILENCE -> letGo();
            case EMBER -> {
                if (getLivingOwner() != null) {
                    NightmareSpell.closeRecast("heat_debt", getLivingOwner());
                }
            }
            default -> {
            }
        }
    }
}
