package com.waylays.arcanes.client.render.blocks.boss;

import com.waylays.arcanes.client.render.blocks.Anim;
import com.waylays.arcanes.client.render.blocks.BlockMesh;
import com.waylays.arcanes.client.render.blocks.BlockQuads;
import com.waylays.arcanes.client.render.blocks.Frame;
import com.waylays.arcanes.client.render.blocks.Motion;
import com.waylays.arcanes.client.render.blocks.Voxels;
import com.waylays.arcanes.entity.boss.BossProp;
import com.waylays.arcanes.spells.boss.BellOfDoomSpell;
import com.waylays.arcanes.spells.boss.CollapseSpell;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import static com.waylays.arcanes.client.render.blocks.boss.BossBlocks.*;

/** The giants: the Titan's Fist, the toppling columns, the Iron Maidens, the Spectral Kings, the Bell of Doom, the Collapse. */
final class Giants {
    private Giants() {}

    private static final Quaternionf Q = new Quaternionf();
    private static final Quaternionf R = new Quaternionf();
    private static final Vector3f V = new Vector3f();
    private static final Motion.Crumble CRUMBLE = new Motion.Crumble();
    private static final BlockState[] ROCK = {TUFF, STONE, DEEPSLATE, BASALT, ANDESITE, BLACKSTONE};

    /** Blocks of rock thrown up round ({@code x}, {@code z}) {@code t} ticks ago, falling back and gone after a while. */
    private static void debris(Frame f, int seed, float t, float x, float z, float spread, int count) {
        if (t < 0 || t > 30) {
            return;
        }
        for (int k = 0; k < count; k++) {
            float a = Anim.hash(seed + k * 7) * Mth.TWO_PI;
            float speed = .2f + Anim.hash(seed + k * 13) * .3f;
            float lift = .45f + Anim.hash(seed + k * 17) * .5f;
            float y = lift * t - .045f * t * t;
            if (y < -.5f) {
                continue;
            }
            float r = spread + speed * t;
            float size = (.3f + Anim.hash(seed + k * 19) * .45f) * (1 - Anim.ramp(t, 18, 30));
            Q.rotationXYZ(t * .3f + k, t * .2f, k * 1.7f);
            f.turned(ROCK[k % ROCK.length], x + Mth.cos(a) * r, Math.max(.2f, y + .3f), z + Mth.sin(a) * r, size, Q, false, 1);
        }
    }

    // ---------------------------------------------------------------- the titan's fist

    /** How far the fist leans in as it strikes (radians). */
    private static final float TILT = .62f;

    /**
     * A gauntlet, its knuckles down (-y), its forearm up (+y): iron fingers curled under gold knuckles, a back of
     * netherite, a cuff of gold and gilded blackstone, a forearm of blackstone bricks veined with magma.
     */
    private static final BlockMesh.Lazy FIST = BlockMesh.lazy(() -> {
        Voxels v = new Voxels(4040);
        v.box(-2, -2, -1, 1, 0, 1, IRON);
        for (int x = -2; x <= 1; x++) {
            v.put(x, -2, 0, GOLD).glow();
            v.put(x, -2, 1, GOLD).glow();
        }
        v.box(2, -1, 0, 2, 0, 1, IRON);
        v.box(-2, -2, -2, 2, 1, -2, NETHERITE);
        v.box(-2, 1, -1, 2, 1, 1, IRON);
        v.box(-2, 2, -2, 2, 3, 2, (x, y, z, r) -> Math.abs(x) == 2 || Math.abs(z) == 2 ? GILDED_BLACKSTONE : GOLD);
        for (int y = 4; y <= 13; y++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    boolean corner = Math.abs(x) == 1 && Math.abs(z) == 1;
                    BlockState s = y % 3 == 0 ? POLISHED_BLACKSTONE : corner && (y + x + z) % 2 == 0 ? MAGMA : BLACKSTONE_BRICKS;
                    v.put(x, y, z, s);
                }
            }
        }
        return v;
    }, .5f, .5f, .5f);

    /**
     * Titan's Fist: a gauntlet of iron and gold hangs high in the sky over the circle, then falls ever faster along its
     * arm, leaning toward the caster; it strikes, splitting the ground with fissures of magma and throwing up rocks,
     * rests a moment, and is drawn back up into the sky.
     */
    static void fist(Frame f, BossProp prop, float pt, float age, float hit) {
        float fall = prop.getArg();
        Vec3 from = prop.getFrom().subtract(prop.getPosition(pt));
        int seed = prop.getId() * 31;
        float hang = Math.max(0, fall - 14);
        float down = hit < 0 ? Mth.clamp((age - hang) / Math.max(1, fall - hang), 0, 1) : 1;
        down = down * down * down;
        float rise = Anim.ramp(hit, 18, 40);
        if (rise >= 1) {
            return;
        }
        float s = prop.getSize() * .5f;
        float scale = s * .5f;
        Q.rotationY(-prop.getYRot() * Mth.DEG_TO_RAD).rotateY(Mth.PI).rotateX(-TILT);
        Q.transform(V.set(0, 1, 0));
        float ax = V.x, ay = V.y, az = V.z;
        Q.transform(V.set(0, -2.5f, .1f).mul(scale));
        float dist = ((float) from.y + 4) * (1 - down) + rise * rise * 34;
        float shudder = hit >= 0 && hit < 10 ? Mth.sin(hit * 2.6f) * .06f * (1 - hit / 10) : 0;
        f.push().move(-V.x + ax * dist, -V.y + .05f + ay * dist, -V.z + az * dist);
        R.set(Q).rotateZ(shudder);
        f.turn(R).scale(scale);
        FIST.get().draw(f);
        f.pop();
        if (hit >= 0 && hit < 36) {
            // Fissures of magma racing out from the blow
            float len = 3 + 9 * Anim.ramp(hit, 0, 16);
            for (int k = 0; k < 8; k++) {
                float a = k * Mth.TWO_PI / 8 + (Anim.hash(seed + k) - .5f) * .5f;
                for (int i = 2; i < (int) len; i++) {
                    float w = (Anim.hash(seed + k * 31 + i) - .5f) * .9f;
                    float x = Mth.cos(a) * i - Mth.sin(a) * w, z = Mth.sin(a) * i + Mth.cos(a) * w;
                    f.tile(MAGMA, x - .5f, .07f, z - .5f, 1, 1, true, 1);
                }
            }
            debris(f, seed, hit, 0, 0, s * .8f, 22);
        }
    }

    // ---------------------------------------------------------------- the toppling columns

    private static final int FALL = 14;

    /**
     * A column standing on a base of quartz bricks, the front edge of its base at the origin (+z the way it falls): a
     * shaft of quartz pillar, a capital of chiseled quartz under a broad abacus of smooth quartz. {@code key}: its
     * height times 4 plus which part: 0 the column without its crack, 1 the crack's blocks as stone, 2 glowing.
     */
    private static final BlockMesh.Family COLUMN = BlockMesh.family(key -> {
        int height = key / 4, part = key % 4;
        Voxels v = new Voxels(height);
        int top = height - 3;
        for (int y = 1; y < top; y++) {
            int pick = Math.floorMod((int) (Anim.hash(y * 31 + height) * 3) + y / 3, 3);
            int cx = pick == 0 ? 0 : pick == 1 ? 1 : -1, cz = pick == 0 ? 1 : 0;
            for (int k = 0; k < 5; k++) {
                int x = k == 1 ? 1 : k == 2 ? -1 : 0, z = k == 3 ? 1 : k == 4 ? -1 : 0;
                boolean crack = x == cx && z == cz;
                if (part == 0 && !crack) {
                    v.put(x, y, z, QUARTZ_PILLAR);
                } else if (part != 0 && crack) {
                    v.put(x, y, z, part == 1 ? QUARTZ_PILLAR : GLOWSTONE);
                    if (part == 2) {
                        v.glow();
                    }
                }
            }
        }
        if (part == 0) {
            v.box(-1, 0, -1, 1, 0, 1, QUARTZ_BRICKS);
            v.box(-1, top, -1, 1, top, 1, CHISELED_QUARTZ);
            v.box(-1, top + 1, -1, 1, top + 1, 1, QUARTZ_BRICKS);
            v.box(-2, top + 2, -2, 2, top + 2, 2, SMOOTH_QUARTZ);
        }
        return v;
    }, .5f, 0, 2);

    /**
     * Toppling Columns: a column of quartz rises at the head of its strip; cracks of glowing stone run up it, it leans,
     * then falls ever faster along the strip about the front edge of its base, lands with a bounce throwing up rubble,
     * crumbles, and sinks away.
     */
    static void column(Frame f, BossProp prop, float pt, float age, float hit) {
        Vec3 to = prop.getTo().subtract(prop.getPosition(pt));
        float length = (float) Math.sqrt(to.x * to.x + to.z * to.z);
        float rise = Anim.ramp(age, 0, 16);
        float sink = Anim.ramp(hit, 14, 30);
        if (sink >= 1 || length < 1) {
            return;
        }
        int seed = prop.getId() * 31;
        int height = Mth.clamp(Math.round(length * .97f), 8, 24);
        float t = Mth.clamp((hit + FALL) / FALL, 0, 1);
        float lean = hit < -FALL ? Anim.ramp(hit, -FALL - 12, -FALL) * .05f : 0;
        float tilt = Math.max(lean, Mth.HALF_PI * t * t);
        if (hit > 0 && hit < 6) {
            tilt -= Mth.sin(hit / 6 * Mth.PI) * .04f;
        }
        float crack = Anim.ramp(hit, -FALL - 20, -FALL);
        float gone = Anim.line(hit, 3, 14);
        float dx = (float) to.x / length, dz = (float) to.z / length;
        f.push().move(0, (rise - 1) * (height + 1) - sink * 3, 0);
        Q.rotationY((float) Math.atan2(dx, dz));
        f.turn(Q);
        // The plinth stays where it stood
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                f.slab(Math.abs(x) == 2 || Math.abs(z) == 2 ? CHISELED_QUARTZ : SMOOTH_QUARTZ, x - .5f, -.5f, z - .5f, 1, 1, 1, BlockQuads.ALL, false, 1);
            }
        }
        f.move(0, .5f, 1.5f);
        Q.rotationX(tilt);
        f.turn(Q);
        BlockMesh body = COLUMN.get(height * 4);
        if (gone > 0) {
            CRUMBLE.gone = gone;
            CRUMBLE.drop = 0;
            body.drawMoved(f, CRUMBLE);
            COLUMN.get(height * 4 + 2).drawMoved(f, CRUMBLE);
        } else {
            body.draw(f);
            float line = crack * height;
            COLUMN.get(height * 4 + 2).drawUpTo(f, line, 1, false);
            COLUMN.get(height * 4 + 1).drawRange(f, line, Float.POSITIVE_INFINITY, 1, false);
        }
        f.pop();
        // Rubble thrown up along where it lands
        if (hit >= 0) {
            for (int k = 1; k <= 3; k++) {
                float along = 1.5f + height * k / 4f;
                debris(f, seed + k * 101, hit, dx * along, dz * along, 1.2f, 8);
            }
        }
    }

    // ---------------------------------------------------------------- the iron maidens

    /** The casket, its open side toward +z: walls of polished blackstone banded with gold, a cell inside lit red from above, a crested head. */
    private static final BlockMesh.Lazy CASKET = BlockMesh.lazy(() -> {
        Voxels v = new Voxels(1313);
        for (int y = 0; y <= 4; y++) {
            BlockState wall = y == 1 || y == 3 ? GOLD : POLISHED_BLACKSTONE;
            v.put(-1, y, 0, wall);
            v.put(1, y, 0, wall);
            v.put(-1, y, -1, POLISHED_BLACKSTONE);
            v.put(1, y, -1, POLISHED_BLACKSTONE);
            v.put(0, y, -1, y == 0 ? POLISHED_BLACKSTONE : RED_NETHER_BRICKS);
        }
        v.put(0, 0, 0, POLISHED_BLACKSTONE);
        v.box(-1, 5, -1, 1, 5, 0, BLACKSTONE_BRICKS);
        v.put(0, 5, 0, REDSTONE).glow();
        v.box(-1, 6, -1, 1, 6, 0, POLISHED_BLACKSTONE);
        v.put(0, 7, 0, GOLD).glow();
        v.put(0, 7, -1, GOLD).glow();
        return v;
    }, .5f, 0, .5f);

    /** One door, {@code left} or not, in its own space: hinged at the origin, reaching along +x when shut; spikes on its inside. */
    private static void door(Frame f, boolean left) {
        float z0 = left ? 0 : -.5f;
        for (int y = 0; y < 5; y++) {
            BlockState s = y == 0 || y == 4 ? GOLD : POLISHED_BLACKSTONE;
            f.slab(s, 0, y, z0, .75f, 1, .5f, BlockQuads.ALL, false, 1);
            f.slab(s, .75f, y, z0, .75f, 1, .5f, BlockQuads.ALL, false, 1);
        }
        float spike = left ? -.12f : .12f;
        Q.rotationXYZ(Mth.PI / 4, 0, Mth.PI / 4);
        for (int y = 1; y < 4; y++) {
            for (int k = 0; k < 2; k++) {
                f.turned(IRON, .4f + k * .7f, y + .5f, spike, .3f, Q, false, 1);
            }
        }
    }

    /**
     * Iron Maidens: a casket of blackstone banded in gold rises round its victim, its spiked doors open wide toward the
     * caster, trembling; at its moment they slam shut, red light leaking out under them; it sinks back.
     */
    static void maiden(Frame f, BossProp prop, float age, float hit) {
        float rise = Anim.ramp(age, 0, 14);
        float sink = Anim.ramp(hit, 16, 30);
        if (sink >= 1) {
            return;
        }
        float scale = prop.getSize() / 2 * 1.25f;
        float open = hit < 0 ? 1.95f + .08f * Mth.sin(age * .5f) * Anim.ramp(hit, -40, -5) : 1.95f * (1 - Anim.ramp(hit, 0, 3));
        float jolt = hit >= 0 && hit < 6 ? Mth.sin(hit * 3) * .03f * (1 - hit / 6) : 0;
        float height = 8 * scale;
        // Red light leaking out over the ground once it has shut
        float leak = hit >= 0 ? 1 - Anim.ramp(hit, 4, 20) : 0;
        if (leak > .05f) {
            float r = (1 + 2 * Anim.ramp(hit, 1, 10)) * scale;
            int n = Mth.ceil(r);
            for (int x = -n; x < n; x++) {
                for (int z = -n; z < n; z++) {
                    float d = Mth.sqrt((x + .5f) * (x + .5f) + (z + .5f) * (z + .5f));
                    if (d < r && d > scale * .9f && Anim.hash(x * 31 + z * 7 + prop.getId()) < leak + .2f) {
                        f.tile(REDSTONE, x, .06f, z, 1, 1, true, 1);
                    }
                }
            }
        }
        f.push().move(0, (rise - 1) * height - sink * height, 0);
        Q.rotationY(-prop.getYRot() * Mth.DEG_TO_RAD).rotateZ(jolt);
        f.turn(Q).scale(scale);
        CASKET.get().draw(f);
        for (int side = -1; side <= 1; side += 2) {
            f.push().move(side * 1.5f, 0, .5f);
            Q.rotationY(side < 0 ? -open : Mth.PI + open);
            f.turn(Q);
            door(f, side < 0);
            f.pop();
        }
        f.pop();
    }

    // ---------------------------------------------------------------- the spectral kings

    /** A king facing +z: greaves and breastplate of netherite, pauldrons of gilded blackstone, a cape of purple, eyes of sea lantern, a gold crown, a sword held low before it. */
    private static final BlockMesh.Lazy KING = BlockMesh.lazy(() -> {
        Voxels v = new Voxels(777);
        for (int y = 0; y <= 2; y++) {
            v.put(-1, y, 0, y == 0 ? POLISHED_BLACKSTONE : NETHERITE);
            v.put(1, y, 0, y == 0 ? POLISHED_BLACKSTONE : NETHERITE);
        }
        v.box(-1, 3, -1, 1, 3, 0, BLACKSTONE_BRICKS);
        v.box(-1, 4, 0, 1, 6, 0, NETHERITE);
        v.box(-1, 4, -1, 1, 6, -1, BLACKSTONE);
        v.put(0, 5, 0, GOLD).glow();
        for (int s = -2; s <= 2; s += 4) {
            v.put(s, 6, 0, GILDED_BLACKSTONE);
            v.put(s, 6, -1, GILDED_BLACKSTONE);
            v.put(s, 5, 0, NETHERITE);
            v.put(s, 4, 0, NETHERITE);
            v.put(s, 3, 0, IRON);
        }
        v.box(-1, 7, -1, 1, 8, 0, POLISHED_BLACKSTONE);
        v.put(-1, 8, 0, SEA_LANTERN).glow();
        v.put(1, 8, 0, SEA_LANTERN).glow();
        v.box(-1, 9, -1, 1, 9, 0, GOLD);
        v.put(-1, 10, 0, GOLD);
        v.put(1, 10, 0, GOLD);
        v.put(0, 10, -1, GOLD);
        v.box(-1, 1, -2, 1, 6, -2, PURPLE_CONCRETE);
        v.line(2, 3, 1, 2, 1, 7, (x, y, z, r) -> z <= 1 ? GOLD : IRON);
        v.put(1, 3, 1, GOLD);
        v.put(3, 3, 1, GOLD);
        return v;
    }, .5f, 0, .5f);
    private static final float KING_SCALE = .6f;

    /**
     * Spectral Kings: a king of dark armour and gold, seen through and glowing, rises kneeling at the head of its strip,
     * stands as its moment nears, then charges down the whole strip in a few ticks, its afterimages trailing, and fades.
     */
    static void king(Frame f, BossProp prop, float pt, float age, float hit) {
        Vec3 to = prop.getTo().subtract(prop.getPosition(pt));
        float rise = Anim.ramp(age, 0, 14);
        float gone = Anim.ramp(hit, 5, 12);
        if (gone >= 1) {
            return;
        }
        float stand = Anim.ramp(hit, -7, 0);
        float sink = (1 - rise) * 3.2f + gone * 3.2f;
        float alpha = .7f * (1 - gone);
        float yaw = -prop.getYRot() * Mth.DEG_TO_RAD;
        for (int g = 3; g >= 0; g--) {
            if (g > 0 && (hit <= 0 || hit > 8)) {
                continue;
            }
            float d = Mth.clamp((hit - g) / 4, 0, 1);
            float dash = d * d * (3 - 2 * d);
            float a = g == 0 ? alpha : alpha * (.45f - g * .12f);
            f.push().move((float) to.x * dash, -sink - (1 - stand) * 1.6f, (float) to.z * dash);
            Q.rotationY(yaw).rotateX((1 - stand) * .4f);
            f.turn(Q).scale(KING_SCALE);
            KING.get().draw(f, a, true);
            f.pop();
        }
    }

    // ---------------------------------------------------------------- the bell of doom

    /** The bell, its crown at the origin, its mouth down: copper turning to verdigris toward the crown, a gold lip and waist, gold spikes round its crown. */
    private static final BlockMesh.Lazy BELL = BlockMesh.lazy(() -> {
        Voxels v = new Voxels(1600);
        float[] outer = {3.4f, 3.0f, 2.6f, 2.35f, 2.1f, 1.6f};
        for (int i = 0; i < outer.length; i++) {
            int y = i - 5;
            BlockState s = i == 0 || i == 2 ? GOLD : i == 4 ? WEATHERED_COPPER : i == 5 ? OXIDIZED_COPPER : CUT_COPPER;
            v.ring(.5f, y, .5f, i == 5 ? -1 : outer[i] - 1.15f, outer[i], (x, yy, z, r) -> s);
        }
        for (int k = 0; k < 8; k++) {
            float a = k * Mth.TWO_PI / 8;
            v.put(Math.round(Mth.cos(a) * 1.4f), 1, Math.round(Mth.sin(a) * 1.4f), GOLD).glow();
        }
        v.put(0, 1, 0, IRON);
        return v;
    }, .5f, 0, .5f);

    /**
     * Bell of Doom: a great bell of copper and gold is let down from the sky on its chains before the caster, trembling;
     * it tolls three times, swinging, each toll a ring of glowing blocks falling from its lip to the ground round the
     * caster and racing out over it; then it is drawn back up.
     */
    static void bell(Frame f, BossProp prop, float pt, float age, float hit) {
        int every = BellOfDoomSpell.TOLL;
        Vec3 from = prop.getFrom().subtract(prop.getPosition(pt));
        float radius = prop.getSize();
        float end = every * 2 + 12;
        float down = Anim.ramp(age, 0, 18);
        float up = Anim.ramp(hit, end, end + 16);
        if (up >= 1) {
            return;
        }
        float lift = 14 * (1 - down) * (1 - down) + 16 * up * up;
        float swing = 0, clap = 0;
        for (int k = 0; k < 3; k++) {
            float s = hit - k * every + 4;
            if (s > 0) {
                swing += .2f * (float) Math.exp(-s / 9) * Mth.sin(s * .42f);
                clap += .34f * (float) Math.exp(-s / 7) * Mth.sin(s * .42f - 1.1f);
            }
        }
        if (hit < 0) {
            swing += Mth.sin(age * 2.3f) * .02f * Anim.ramp(hit, -30, 0);
        }
        float bx = (float) from.x, top = (float) from.y + lift, bz = (float) from.z;
        float yoke = 2.6f;
        f.push().move(bx, top + yoke, bz);
        Q.rotationX(swing);
        f.turn(Q);
        // The beam it hangs from and the chains up into the sky
        f.bar(DARK_OAK_LOG, -3.6f, 0, 0, 3.6f, 0, 0, 1, false, 1);
        f.bar(CHAIN_Y, -3, .5f, 0, -3, 16, 0, 1, false, 1);
        f.bar(CHAIN_Y, 3, .5f, 0, 3, 16, 0, 1, false, 1);
        f.bar(CHAIN_Y, 0, -.5f, 0, 0, -yoke + .9f, 0, .6f, false, 1);
        f.move(0, -yoke, 0);
        BELL.get().draw(f);
        // The clapper, swinging on its own inside
        f.push();
        Q.rotationX(clap);
        f.turn(Q);
        f.bar(CHAIN_Y, 0, -.2f, 0, 0, -3.4f, 0, .8f, false, 1);
        f.block(IRON, -.55f, -4.5f, -.55f, 1.1f);
        f.pop();
        f.pop();
        // Rings of sound: each toll a ring falling from its lip to the ground round the caster and racing out over it
        float lipY = top - 4.8f;
        for (int k = 0; k < 3; k++) {
            float s = hit - k * every;
            if (s < 0 || s > 18) {
                continue;
            }
            float t = s / 18, fade = 1 - t;
            for (int w = 0; w < 2; w++) {
                float tw = Math.max(0, t - w * .08f);
                float drop = Math.min(1, tw * 3);
                float y = Mth.lerp(drop, lipY, .35f + w * .1f);
                float x = Mth.lerp(drop, bx, 0), z = Mth.lerp(drop, bz, 0);
                float r = Mth.lerp(drop, 3.5f, 1.5f) + radius * Math.max(0, tw * 1.25f - .25f);
                int n = Math.max(12, (int) (Mth.TWO_PI * r / 1.3f));
                float size = .9f * fade * (1 - w * .35f);
                if (size < .05f) {
                    continue;
                }
                for (int i = 0; i < n; i++) {
                    float a = i * Mth.TWO_PI / n + k + w * .5f;
                    Q.rotationY(-a);
                    f.turned(w == 0 ? GLOWSTONE : GOLD, x + Mth.cos(a) * r, y, z + Mth.sin(a) * r, size, Q, true, 1);
                }
            }
        }
    }

    // ---------------------------------------------------------------- the collapse

    private static final float HORIZON = 2.2f;
    private static final int ROCKS = 26;
    private static final BlockMesh.Lazy DARK = BlockMesh.lazy(() -> new Voxels(1).ball(.5f, .5f, .5f, 2.6f, Voxels.of(BLACK_CONCRETE)), .5f, .5f, .5f);
    /** The disc of light round the dark: purple and magenta glass, crying obsidian. */
    private static final BlockMesh.Lazy DISC = BlockMesh.lazy(() -> {
        Voxels v = new Voxels(2);
        v.ring(.5f, 0, .5f, 3.3f, 5.6f, (x, y, z, r) -> {
            float k = r.nextFloat();
            return k < .55f ? PURPLE_GLASS : k < .82f ? MAGENTA_GLASS : CRYING_OBSIDIAN;
        });
        return v;
    }, .5f, .5f, .5f);
    private static final BlockState[] SHARDS = {PURPLE_GLASS, MAGENTA_GLASS, AMETHYST, PURPLE_GLASS, CRYING_OBSIDIAN};

    /**
     * Collapse: a ball of utter black opens over the middle, a disc of violet glass whirling round it; it drags rocks off
     * the ground spiralling into it; at its moment it falls in on itself to a point of light, then bursts, a shell of
     * glass flung out over the whole circle.
     */
    static void collapse(Frame f, BossProp prop, float pt, float age, float hit) {
        Vec3 c = prop.getFrom().subtract(prop.getPosition(pt));
        float cx = (float) c.x, cy = (float) c.y, cz = (float) c.z;
        float pull = prop.getSize();
        int seed = prop.getId() * 31;
        float open = Anim.ramp(age, 0, 20);
        float fall = Anim.ramp(hit, -4, 2);
        float blast = Anim.ramp(hit, 8, 24);
        if (blast >= 1) {
            return;
        }
        float k = open * (1 - fall);
        float spin = age * .09f + (hit > -10 && hit < 2 ? (hit + 10) * (hit + 10) * .01f : 0);
        if (k > .02f) {
            f.push().move(cx, cy, cz);
            Q.rotationY(spin * .3f);
            f.turn(Q).scale(k);
            DARK.get().draw(f);
            f.pop();
            f.push().move(cx, cy, cz);
            Q.rotationZ(.35f).rotateX(.2f).rotateY(spin);
            f.turn(Q).scale(k);
            DISC.get().draw(f, 1, true);
            f.pop();
        }
        // The rocks it drags in, spiralling down into it
        if (hit < 0) {
            float drag = Anim.ramp(hit, -CollapseSpell.DRAG - 8, -CollapseSpell.DRAG + 4) * open;
            for (int i = 0; i < ROCKS; i++) {
                float start = Anim.hash(seed + i * 3) * 30;
                if (age < start) {
                    continue;
                }
                float life = 26 + Anim.hash(seed + i * 7) * 14;
                float fr = ((age - start) % life) / life;
                float r0 = pull * (.6f + .4f * Anim.hash(seed + i * 11));
                float rad = r0 * (1 - fr) * (1 - fr) + HORIZON * .9f * fr;
                float a = Anim.hash(seed + i * 17) * Mth.TWO_PI + fr * fr * 9;
                float y = Mth.lerp(fr * (2 - fr), 0, cy) + Mth.sin(fr * Mth.PI) * 1.2f;
                float size = (.3f + Anim.hash(seed + i * 13) * .5f) * Mth.clamp((rad - HORIZON) / 3, 0, 1) * drag;
                if (size < .03f) {
                    continue;
                }
                Q.rotationXYZ(age * .2f + i, age * .3f, i);
                f.turned(ROCK[i % ROCK.length], cx + Mth.cos(a) * rad, y, cz + Mth.sin(a) * rad, size, Q, false, 1);
            }
        }
        // The point it falls to, then the shell of glass it bursts into
        if (hit >= -4 && hit < 9) {
            float p = hit < 2 ? Anim.ramp(hit, -4, 2) : 1 - Anim.ramp(hit, 6, 9);
            Q.rotationXYZ(age * .5f, age * .4f, 0);
            f.turned(PEARL_FROGLIGHT, cx, cy, cz, 1.4f * p, Q, true, 1);
        }
        if (hit >= 8) {
            float e = 1 - (1 - blast) * (1 - blast);
            float rr = 2 + (CollapseSpell.BLAST - 2) * e;
            float size = 1.4f * (1 - blast);
            int n = 90;
            for (int i = 0; i < n; i++) {
                float yy = 1 - (i + .5f) / n * 1.1f;
                float ring = Mth.sqrt(Math.max(0, 1 - yy * yy));
                float a = i * 2.39996f;
                float x = Mth.cos(a) * ring, z = Mth.sin(a) * ring;
                Q.rotationXYZ(hit * .2f + i, hit * .15f, i);
                f.turned(SHARDS[i % SHARDS.length], cx + x * rr, Math.max(.4f, cy + yy * rr * .6f), cz + z * rr, size, Q, true, 1);
            }
        }
    }
}
