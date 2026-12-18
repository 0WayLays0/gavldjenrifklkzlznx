"""The End of Time's builds for the chosen one's scene (arcanes_oublies:fin_des_temps), written as the game's own
structure files (data/arcanes_oublies/structure/fin_des_temps/*.nbt). INSPIRED by the series Loki's look (a
retro-futurist bureau out of time: mid-century modern wood and terracotta, brutalist concrete, old screens, pneumatic
tubes; a long gantry over the void to a loom weaving every world), every block laid here.

Every build is a grid {(x, y, z): "minecraft:block[prop=value,...]"} in the dimension's own coordinates: the floors
are at y 63 (one stands at y 64), z runs from the bureau towards the loom. The Java side (EluWorld) places each at the
corner written in LAYOUT (checked here), and knows the places named here (doors, puzzles, time doors).

- bureau: the waiting hall (arrival, its great window on the city, the ticket machine, the board), the corridor of
  clocks, the archives (eight aisles, a lectern at the end of each, the stamp's bell), the tribunal (three colossal
  guardians, the judge's bench, the great round door);
- portes: the hall of time doors; fige, cendres, englouti: three fragments of other worlds;
- tour: the glass lift, the projection room and the control room at its top, facing the loom;
- ville: the bureau's city, brutalist towers on rocks floating in the void;
- figurants: the agents and the waiting variants frozen in time (armour stands);
- passerelle, metier, trone: the gantry, the loom, the throne.

Run by tools/elu_assets.py; can be run alone: python3 tools/elu_structures.py
"""
import gzip
import math
import os
import random
import struct

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "..", "src", "main", "resources", "data", "arcanes_oublies", "structure", "fin_des_temps")

FLOOR = 63

# ---------------------------------------------------------------------------------------------- the palette

DARK_WOOD = "minecraft:dark_oak_planks"
SLAT = "minecraft:stripped_spruce_log[axis=y]"
SLAT_DARK = "minecraft:stripped_dark_oak_log[axis=y]"
CREAM = "minecraft:white_terracotta"
ORANGE = "minecraft:orange_terracotta"
BROWN = "minecraft:brown_terracotta"
TERRAZZO = "minecraft:polished_granite"
DEEP = "minecraft:polished_deepslate"
BLACK = "minecraft:black_concrete"
GREY = "minecraft:light_gray_concrete"
CONCRETE = "minecraft:gray_concrete"
STONE = "minecraft:smooth_stone"
CALCITE = "minecraft:calcite"
QUARTZ = "minecraft:smooth_quartz"
COPPER = "minecraft:waxed_copper_block"
CUT_COPPER = "minecraft:waxed_cut_copper"
GRATE = "minecraft:waxed_copper_grate"
GOLD = "minecraft:gold_block"
GLASS = "minecraft:glass"
AMBER = "minecraft:ochre_froglight"
GREEN_SCREEN = "minecraft:verdant_froglight"
LAMP_OFF = "minecraft:redstone_lamp[lit=false]"
SHROOM = "minecraft:shroomlight"
BRICKS = "minecraft:polished_blackstone_bricks"
BLACKSTONE = "minecraft:polished_blackstone"
GILDED = "minecraft:gilded_blackstone"
IRON = "minecraft:iron_block"
CHAIN = "minecraft:chain[axis=y]"
BARS = "minecraft:iron_bars"
END_ROD = "minecraft:end_rod[facing=up]"
SHELF = "minecraft:bookshelf"
BARREL = "minecraft:barrel[facing=up]"
DESK_TOP = "minecraft:smooth_stone_slab[type=top]"
DESK_LEG = "minecraft:stripped_dark_oak_log[axis=y]"
YELLOW_GLASS = "minecraft:yellow_stained_glass"
ORANGE_GLASS = "minecraft:orange_stained_glass"
EMERALD = "minecraft:emerald_block"
GREEN_GLASS = "minecraft:green_stained_glass"


def stairs(block, facing, half="bottom"):
    return "minecraft:%s_stairs[facing=%s,half=%s]" % (block, facing, half)


def slab(block, kind="bottom"):
    return "minecraft:%s_slab[type=%s]" % (block, kind)


def fill(g, x0, y0, z0, x1, y1, z1, st):
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for y in range(min(y0, y1), max(y0, y1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1):
                if st is None:
                    g.pop((x, y, z), None)
                else:
                    g[(x, y, z)] = st


def box(g, x0, y0, z0, x1, y1, z1, wall, floor=None, ceiling=None):
    """A room's shell (walls, floor, ceiling), its inside emptied."""
    fill(g, x0, y0, z0, x1, y1, z1, wall)
    if floor:
        fill(g, x0, y0, z0, x1, y0, z1, floor)
    if ceiling:
        fill(g, x0, y1, z0, x1, y1, z1, ceiling)
    fill(g, x0 + 1, y0 + 1, z0 + 1, x1 - 1, y1 - 1, z1 - 1, None)


def wall_face(g, x, y0, y1, z, k):
    """A bureau wall's face: dark wainscot, an orange band, slats and cream panels, orange again under the ceiling."""
    for y in range(y0, y1 + 1):
        h = y - y0
        if h <= 2:
            st = DARK_WOOD
        elif h == 3 or h >= y1 - y0 - 1:
            st = ORANGE
        else:
            st = SLAT if k % 3 == 0 else CREAM
        g[(x, y, z)] = st


def lights(g, x0, z0, x1, z1, y, step, level=15, inside=None):
    """Invisible light (the game's light blocks) in a grid over an area, where nothing else is: an outdoor place lit
    as by a sky the dimension does not have."""
    for x in range(x0, x1 + 1, step):
        for z in range(z0, z1 + 1, step):
            if inside is not None and not inside(x, z):
                continue
            p = (x, y, z)
            st = g.get(p)
            if st is None:
                g[p] = "minecraft:light[level=%d,waterlogged=false]" % level
            elif "water" in st:
                g[p] = "minecraft:light[level=%d,waterlogged=true]" % level


def pendant(g, x, z, top, low):
    """A hanging globe lamp: a chain from the ceiling, a glowing globe."""
    for y in range(low + 1, top):
        g[(x, y, z)] = CHAIN
    g[(x, low, z)] = SHROOM


# ---------------------------------------------------------------------------------------------- the bureau

WAITING = (-26, -250, 26, -205)
CORRIDOR = (-4, -205, 4, -125)
ARCHIVES = (-22, -125, 22, -85)
TRIBUNAL = (-30, -85, 30, -35)
ARRIVAL = (0.5, 64, -245.5)
TICKET_MACHINE = (4, 65, -241)       # the block one clicks
BOARD = (-12, 71, 12, 78, -205)      # x0, y0, x1, y1, z: the board over the way on
WAITING_GATE = (-1, 64, -205, 1, 67, -205)
CLOCKS = []                          # the corridor's clocks (drawn): x, y, z, facing x
CLOCK_BLOCKS = []                    # their plaques (the blocks one clicks)
LAMPS = []
LECTERNS = []                        # one at the end of each aisle (1 to 8)
AISLES = []                          # each aisle's place on the walkway (its number drawn there)
BELL = (0, 65, -89)
ARCHIVES_GATE = (-2, 64, -85, 2, 68, -85)
TIMELINE_WALL = (-22, 71, -118, 78, -92)
DEFENDANT = (0, 64, -68)
GREAT_DOOR = (0, 69, -35, 5)         # middle x, y, z, radius


def waiting(g):
    """The waiting hall: vast, a great window on the city, rows of benches, the ticket machine, the board."""
    x0, z0, x1, z1 = WAITING
    top = FLOOR + 20
    box(g, x0, FLOOR, z0, x1, top, z1, CREAM, floor=BROWN, ceiling=DARK_WOOD)
    for z in range(z0, z1 + 1):
        wall_face(g, x1, FLOOR + 1, top - 1, z, z)
    for x in range(x0, x1 + 1):
        wall_face(g, x, FLOOR + 1, top - 1, z0, x)
        wall_face(g, x, FLOOR + 1, top - 1, z1, x)
    # The great window on the city (west): copper mullions, a dark sill
    for z in range(z0 + 1, z1):
        for y in range(FLOOR + 1, top):
            h = y - FLOOR
            if h <= 2:
                st = DARK_WOOD
            elif h >= 18:
                st = ORANGE
            elif (z - z0) % 5 == 0 or h % 6 == 3:
                st = CUT_COPPER
            else:
                st = GLASS
            g[(x0, y, z)] = st
        g[(x0 + 1, FLOOR + 1, z)] = slab("dark_oak", "top")
    # Terrazzo floor: brown, bands of granite, an orange way down the middle
    for x in range(x0 + 1, x1):
        for z in range(z0 + 1, z1):
            st = BROWN
            if (x - x0) % 8 == 0 or (z - z0) % 8 == 0:
                st = TERRAZZO
            if abs(x) <= 1:
                st = ORANGE
            g[(x, FLOOR, z)] = st
    # Coffered ceiling, lights in it; globe lamps hanging over the benches
    for x in range(x0 + 3, x1 - 2, 5):
        for z in range(z0 + 3, z1 - 2, 5):
            g[(x, top, z)] = AMBER
    for x in (-14, 14):
        for z in range(z0 + 8, z1 - 4, 9):
            pendant(g, x, z, top, FLOOR + 11)
    # Benches facing the board, in rows, both sides of the way, wooden arms at their ends
    for z in range(z0 + 10, z1 - 6, 5):
        for side in (-1, 1):
            for x in range(5, 20):
                g[(x * side, FLOOR + 1, z)] = stairs("spruce", "north")
            for x in (4, 20):
                g[(x * side, FLOOR + 1, z)] = SLAT_DARK
    # The lifts one arrives by, at the back
    for lx in (-10, 0, 10):
        fill(g, lx - 2, FLOOR + 1, z0 + 1, lx + 2, FLOOR + 7, z0 + 1, BRICKS)
        fill(g, lx - 1, FLOOR + 1, z0 + 1, lx + 1, FLOOR + 6, z0 + 1, COPPER)
        for y in range(FLOOR + 1, FLOOR + 7):
            g[(lx, y, z0 + 1)] = CUT_COPPER
        g[(lx, FLOOR + 8, z0 + 1)] = AMBER
    # The ticket machine near the way in: a copper post, its slot, its screen
    tx, ty, tz = TICKET_MACHINE
    g[(tx, ty - 1, tz)] = COPPER
    g[(tx, ty, tz)] = "minecraft:dropper[facing=north,triggered=false]"
    g[(tx, ty + 1, tz)] = AMBER
    g[(tx, ty + 2, tz)] = slab("dark_oak")
    # Reception counters on the east side, their monitors
    for z in range(z0 + 6, z0 + 22):
        g[(x1 - 4, FLOOR + 1, z)] = DARK_WOOD
        g[(x1 - 4, FLOOR + 2, z)] = DESK_TOP
        if z % 3 == 0:
            g[(x1 - 3, FLOOR + 2, z)] = DESK_TOP
            g[(x1 - 3, FLOOR + 3, z)] = GREEN_SCREEN if z % 2 else AMBER
    # Pneumatic tubes up the east wall
    for z in range(z0 + 24, z1 - 2, 4):
        for y in range(FLOOR + 1, top):
            g[(x1 - 1, y, z)] = GRATE if (y - FLOOR) % 5 == 0 else GLASS
    # The board over the way on (black: the numbers are drawn on it), a copper frame
    bx0, by0, bx1, by1, bz = BOARD
    for x in range(bx0 - 1, bx1 + 2):
        for y in range(by0 - 1, by1 + 2):
            g[(x, y, bz)] = CUT_COPPER if x in (bx0 - 1, bx1 + 1) or y in (by0 - 1, by1 + 1) else BLACK


def corridor(g):
    """The corridor of clocks: wood-panelled, the same every 16 blocks (it can loop without one seeing it)."""
    x0, z0, x1, z1 = CORRIDOR
    top = FLOOR + 6
    box(g, x0, FLOOR, z0, x1, top, z1, DARK_WOOD, floor=DEEP, ceiling=DARK_WOOD)
    for z in range(z0 + 1, z1):
        k = (z - z0) % 16
        for x in (x0, x1):
            for y in range(FLOOR + 1, top):
                h = y - FLOOR
                st = SLAT_DARK if k % 2 == 0 else DARK_WOOD
                if h == 3:
                    st = CREAM
                if h == 1:
                    st = BROWN
                g[(x, y, z)] = st
        for x in range(x0 + 1, x1):
            g[(x, FLOOR, z)] = ORANGE if abs(x) <= 1 else DEEP
        if k % 4 == 2:
            g[(0, top, z)] = LAMP_OFF
            LAMPS.append((0, top, z))
        if k == 8:
            for x, face in ((x0, 1), (x1, -1)):
                g[(x, FLOOR + 3, z)] = BLACKSTONE
                CLOCKS.append((x + .5 + face * .52, FLOOR + 3.5, z + .5, face))
                CLOCK_BLOCKS.append((x, FLOOR + 3, z))
        if k == 0:
            for x, side in ((x0, -1), (x1, 1)):
                fill(g, x, FLOOR + 1, z - 1, x, FLOOR + 3, z + 1, None)
                fill(g, x + side, FLOOR, z - 2, x + side, FLOOR + 4, z + 2, DARK_WOOD)
                fill(g, x + side * 2, FLOOR, z - 2, x + side * 2, FLOOR + 4, z + 2, DARK_WOOD)
                fill(g, x + side, FLOOR + 1, z - 1, x + side, FLOOR + 3, z + 1, None)
                g[(x + side, FLOOR + 1, z)] = DESK_LEG
                g[(x + side, FLOOR + 2, z)] = DESK_TOP
                g[(x + side * 2, FLOOR + 3, z)] = AMBER
                g[(x + side, FLOOR + 4, z)] = AMBER


def archives(g):
    """The archives: eight aisles of shelves both sides of the walkway, a lectern at the end of each, the timeline's
    screen, high windows on the city, the stamp's bell at the end."""
    x0, z0, x1, z1 = ARCHIVES
    top = FLOOR + 18
    box(g, x0, FLOOR, z0, x1, top, z1, CREAM, floor=BROWN, ceiling=DARK_WOOD)
    for z in range(z0, z1 + 1):
        wall_face(g, x0, FLOOR + 1, top - 1, z, z)
        wall_face(g, x1, FLOOR + 1, top - 1, z, z)
        if (z - z0) % 4 != 0:
            for y in range(FLOOR + 11, top - 2):
                g[(x1, y, z)] = GLASS
    for x in range(x0 + 1, x1):
        for z in range(z0 + 1, z1):
            g[(x, FLOOR, z)] = (ORANGE if abs(x) <= 1 else CUT_COPPER) if abs(x) <= 3 else (TERRAZZO if (x + z) % 9 == 0 else BROWN)
    # Shelf rows across, both sides; the aisles between them, a lectern at the end of each (alternate sides)
    rows = list(range(z0 + 3, z1 - 3, 4))
    for z in rows:
        for side in (-1, 1):
            for x in range(5, x1 - 1):
                xx = x * side
                for y in range(FLOOR + 1, FLOOR + 7):
                    r = (x * 7 + y * 3 + z) % 11
                    g[(xx, y, z)] = BARREL if r == 0 else SHELF
                g[(xx, FLOOR + 7, z)] = DARK_WOOD
    for i in range(len(rows) - 1):
        za = rows[i] + 2
        side = 1 if i % 2 == 0 else -1
        lx = side * (x1 - 2)
        g[(lx, FLOOR + 1, za)] = "minecraft:lectern[facing=%s,has_book=true,powered=false]" % ("west" if side > 0 else "east")
        g[(lx + side, FLOOR + 3, za)] = AMBER
        LECTERNS.append((lx, FLOOR + 1, za))
        AISLES.append((0.5, FLOOR + 4.2, za + .5))
    # The timeline's screen (west), above the shelves
    tx, ty0, tz0, ty1, tz1 = TIMELINE_WALL
    for z in range(tz0, tz1 + 1):
        for y in range(ty0, ty1 + 1):
            g[(tx + 1, y, z)] = BLACK
    for z in range(z0 + 4, z1 - 2, 6):
        pendant(g, 0, z, top, FLOOR + 9)
        for x in range(x0 + 3, x1 - 2, 5):
            g[(x, top, z)] = AMBER
    # The stamp's desk and its bell at the end of the walkway
    bx, by, bz = BELL
    fill(g, bx - 2, FLOOR + 1, bz, bx + 2, FLOOR + 1, bz, DARK_WOOD)
    g[(bx - 2, FLOOR + 2, bz)] = AMBER
    g[(bx + 2, FLOOR + 2, bz)] = GREEN_SCREEN
    g[(bx, by, bz)] = "minecraft:bell[attachment=floor,facing=north,powered=false]"


def guardian(g, cx, base, cz, height, facing_z=-1):
    """A colossal guardian: a robed figure without a face, a staff held before it, its robe falling in folds."""
    for y in range(height):
        t = y / height
        if t < .72:
            r = 5.2 - 2.4 * t
            for dx in range(-7, 8):
                for dz in range(-5, 6):
                    d = math.hypot(dx, dz * 1.25)
                    fold = .35 * math.sin(math.atan2(dz, dx) * 7)
                    if d <= r + fold:
                        g[(cx + dx, base + y, cz + dz)] = QUARTZ if (dx + y) % 9 else CALCITE
        elif t < .8:
            for dx in range(-5, 6):
                for dz in range(-2, 3):
                    g[(cx + dx, base + y, cz + dz)] = QUARTZ
        else:
            r = 2.4 * math.sin((t - .8) / .2 * math.pi) + .6
            for dx in range(-3, 4):
                for dz in range(-3, 4):
                    if math.hypot(dx, dz) <= r:
                        g[(cx + dx, base + y, cz + dz)] = CALCITE
    for y in range(0, int(height * .85)):
        g[(cx, base + y, cz + facing_z * 5)] = GOLD if y > height * .7 else COPPER


def tribunal(g):
    """The tribunal: brutalist concrete, three colossal guardians at the back, the judge's high bench, tiers of a
    frozen audience, the defendant's ring, and the great round door under the middle guardian."""
    x0, z0, x1, z1 = TRIBUNAL
    top = FLOOR + 32
    box(g, x0, FLOOR, z0, x1, top, z1, CONCRETE, floor=STONE, ceiling=CONCRETE)
    for z in range(z0, z1 + 1):
        for x in (x0, x1):
            for y in range(FLOOR + 1, top):
                st = GREY if (z - z0) % 6 in (0, 1) else CONCRETE
                if (z - z0) % 6 == 3 and FLOOR + 6 < y < top - 4:
                    st = GLASS
                g[(x, y, z)] = st
    for x in range(x0 + 1, x1):
        for z in range(z0 + 1, z1):
            g[(x, FLOOR, z)] = GREY if (x + z) % 2 == 0 and abs(x) < 6 else STONE
    for x in range(x0 + 3, x1 - 2, 6):
        for z in range(z0 + 3, z1 - 2, 6):
            g[(x, top, z)] = AMBER
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                g[(x + dx, top - 1, z + dz)] = GREY
    # Tiers on both sides for the audience
    for side in (-1, 1):
        for step in range(6):
            x = side * (x1 - 2 - step)
            for z in range(z0 + 6, z1 - 14):
                fill(g, x, FLOOR + 1, z, x, FLOOR + step, z, CONCRETE)
                g[(x, FLOOR + 1 + step, z)] = stairs("stone_brick", "east" if side > 0 else "west")
    # The defendant's ring
    dx, dy, dz = DEFENDANT
    for x in range(-3, 4):
        for z in range(-3, 4):
            if 1.6 <= math.hypot(x, z) <= 2.7:
                g[(dx + x, FLOOR, dz + z)] = GOLD
    # The judge's bench, high, dark wood banded in copper, a light on its front
    for x in range(-7, 8):
        for z in range(z1 - 16, z1 - 11):
            for y in range(FLOOR + 1, FLOOR + 9):
                st = DARK_WOOD
                if (y - FLOOR) % 3 == 0 and z == z1 - 16:
                    st = CUT_COPPER
                g[(x, y, z)] = st
    fill(g, -1, FLOOR + 9, z1 - 16, 1, FLOOR + 9, z1 - 16, AMBER)
    # The guardians: left and right on the floor, the middle one on the lintel over the great door
    guardian(g, -18, FLOOR + 1, z1 - 5, 26)
    guardian(g, 18, FLOOR + 1, z1 - 5, 26)
    cx, cy, cz, r = GREAT_DOOR
    guardian(g, 0, cy + r + 3, z1 - 4, 20)
    # Lights at the guardians' feet, shining up at them; light high in the hall
    for gx in (-18, 18):
        for dx in (-3, 0, 3):
            g[(gx + dx, FLOOR, z1 - 12)] = AMBER
    for dx in (-3, 3):
        g[(dx, cy + r + 2, z1 - 9)] = AMBER
    lights(g, x0 + 4, z0 + 4, x1 - 4, z1 - 4, FLOOR + 20, 8, 13)
    lights(g, x0 + 6, z0 + 4, x1 - 6, z1 - 20, FLOOR + 6, 10, 11)
    # The great round door in the back wall, its blackstone frame
    for x in range(-r - 2, r + 3):
        for y in range(FLOOR + 1, cy + r + 3):
            g[(cx + x, y, cz)] = BRICKS
    for x in range(-r, r + 1):
        for y in range(-r, r + 1):
            d = math.hypot(x, y)
            if d > r + .4 or cy + y < FLOOR + 1:
                continue
            ang = math.degrees(math.atan2(y, x)) % 45
            if d > r - .7:
                st = COPPER
            elif d < 1.2:
                st = AMBER
            elif ang < 7 or ang > 38:
                st = CUT_COPPER
            elif d < 2.4:
                st = GOLD
            else:
                st = IRON
            g[(cx + x, cy + y, cz)] = st


def bureau():
    g = {}
    waiting(g)
    corridor(g)
    archives(g)
    tribunal(g)
    # The openings between the rooms, cut last (each room's walls are laid over the one before), their gates
    fill(g, -1, FLOOR + 1, CORRIDOR[1], 1, FLOOR + 4, CORRIDOR[1], None)
    gx0, gy0, gz, gx1, gy1, _ = WAITING_GATE
    fill(g, gx0, gy0, gz, gx1, gy1, gz, BARS)
    fill(g, -1, FLOOR + 1, CORRIDOR[3], 1, FLOOR + 4, CORRIDOR[3], None)
    ax0, ay0, az, ax1, ay1, _ = ARCHIVES_GATE
    fill(g, ax0 - 1, ay0, az, ax1 + 1, ay1 + 1, az, BRICKS)
    fill(g, ax0, ay0, az, ax1, ay1, az, BARS)
    return g


# ---------------------------------------------------------------------------------------------- the time doors' hall

HUB = (200, 0, 13)                   # middle x, z, radius
HUB_DOORS = []                       # the three doors to the fragments, then the way out: x, y, z, facing


def hub():
    """The hall of time doors: round, brutalist, copper ribs; three doors to fragments of other worlds, a fourth out."""
    g = {}
    cx, cz, r = HUB
    top = FLOOR + 14
    for x in range(-r - 1, r + 2):
        for z in range(-r - 1, r + 2):
            d = math.hypot(x, z)
            if d <= r + .5:
                g[(cx + x, FLOOR, cz + z)] = GOLD if 2.6 < d < 3.4 else ORANGE if d < 2.6 else STONE if (x + z) % 2 else GREY
                g[(cx + x, top, cz + z)] = AMBER if d < 2 else CONCRETE
                g[(cx + x, FLOOR - 1, cz + z)] = CONCRETE
            if r - .5 < d <= r + .5:
                for y in range(FLOOR + 1, top):
                    ang = math.degrees(math.atan2(z, x)) % 30
                    g[(cx + x, y, cz + z)] = COPPER if ang < 4 else (GREY if y % 4 else CONCRETE)
    for ang in (90, 180, 270, 0):
        a = math.radians(ang)
        ux, uz = math.cos(a), math.sin(a)
        px, pz = cx + round(ux * r), cz + round(uz * r)
        tx, tz = -uz, ux
        for s in range(-2, 3):
            for y in range(FLOOR + 1, FLOOR + 7):
                x, z = px + round(tx * s), pz + round(tz * s)
                if abs(s) == 2 or y == FLOOR + 6:
                    g[(x, y, z)] = BRICKS if y < FLOOR + 6 else CUT_COPPER
                else:
                    g.pop((x, y, z), None)
                g[(x + round(ux), y, z + round(uz))] = BLACK
        g[(px, FLOOR + 7, pz)] = AMBER
        HUB_DOORS.append((px + .5, FLOOR + 1, pz + .5, ang))
    for x in range(-1, 2):
        for z in range(-1, 2):
            g[(cx + x, FLOOR + 1, cz + z)] = DARK_WOOD
    g[(cx, FLOOR + 2, cz)] = GREEN_SCREEN
    lights(g, cx - 10, cz - 10, cx + 10, cz + 10, FLOOR + 7, 5, 12, lambda x, z: math.hypot(x - cx, z - cz) < 11)
    return g


# ---------------------------------------------------------------------------------------------- fragments of other worlds

FRAGMENTS = {"fige": (400, 0), "cendres": (400, 200), "englouti": (400, 400)}
THREADS = {}                         # where each fragment's golden thread floats
RETURNS = {}                         # where each fragment's time door back stands


def island(g, cx, cz, r, top_block, under, seed):
    """A floating island: its top, a layer under it, rock tapering below to a point."""
    rng = random.Random(seed)
    for x in range(-r - 3, r + 4):
        for z in range(-r - 3, r + 4):
            d = math.hypot(x, z) + rng.uniform(-.8, .8)
            if d > r:
                continue
            g[(cx + x, FLOOR, cz + z)] = top_block(x, z, d)
            for y in range(1, 3):
                g[(cx + x, FLOOR - y, cz + z)] = under
            depth = int((1 - d / r) ** .7 * (r * .8)) + 3
            for y in range(3, depth):
                g[(cx + x, FLOOR - y, cz + z)] = "minecraft:stone" if rng.random() < .8 else "minecraft:tuff"


def tree(g, x, y, z, h):
    leaves = "minecraft:oak_leaves[distance=1,persistent=true,waterlogged=false]"
    for k in range(h):
        g[(x, y + k, z)] = "minecraft:oak_log[axis=y]"
    for dy in range(h - 2, h + 2):
        reach = 2 if dy < h else 1
        for dx in range(-reach, reach + 1):
            for dz in range(-reach, reach + 1):
                if abs(dx) + abs(dz) <= reach + 1 and (dx, dz) != (0, 0) or dy >= h:
                    g.setdefault((x + dx, y + dy, z + dz), leaves)


def door_frame(g, x, z, y0=FLOOR + 1):
    """A time door's frame standing on its own, facing along x (the light in it is drawn by the client)."""
    for s in range(-2, 3):
        for y in range(y0, y0 + 6):
            if abs(s) == 2 or y == y0 + 5:
                g[(x, y, z + s)] = BRICKS if y < y0 + 5 else CUT_COPPER
            else:
                g.pop((x, y, z + s), None)
    g[(x, y0 + 6, z)] = AMBER
    for s in range(-2, 3):
        g[(x, y0 - 1, z + s)] = BRICKS


def fragment_fige():
    """Your own world, stopped at the instant of the impact: a hill with a house and trees, meteors and torn-up blocks
    hanging in the air; a way up the frozen debris to the thread."""
    g = {}
    cx, cz = FRAGMENTS["fige"]
    rng = random.Random(1501)
    island(g, cx, cz, 30, lambda x, z, d: "minecraft:grass_block[snowy=false]" if d < 27 else "minecraft:dirt", "minecraft:dirt", 1500)
    for t in range(-26, 12):
        for w in (-1, 0, 1):
            g[(cx + t, FLOOR, cz + w)] = "minecraft:dirt_path"
    # A house: cobblestone footing, log corners, planks, a pitched roof
    hx, hz = cx + 6, cz + 6
    fill(g, hx, FLOOR + 1, hz, hx + 7, FLOOR + 1, hz + 6, "minecraft:cobblestone")
    for y in range(FLOOR + 2, FLOOR + 6):
        for x in range(hx, hx + 8):
            for z in (hz, hz + 6):
                g[(x, y, z)] = "minecraft:stripped_oak_log[axis=y]" if x in (hx, hx + 7) else "minecraft:oak_planks"
        for z in range(hz, hz + 7):
            for x in (hx, hx + 7):
                g[(x, y, z)] = "minecraft:stripped_oak_log[axis=y]" if z in (hz, hz + 6) else "minecraft:oak_planks"
    fill(g, hx + 1, FLOOR + 2, hz + 1, hx + 6, FLOOR + 5, hz + 5, None)
    g.pop((hx + 3, FLOOR + 2, hz), None)
    g.pop((hx + 3, FLOOR + 3, hz), None)
    g[(hx + 1, FLOOR + 4, hz)] = GLASS
    g[(hx + 5, FLOOR + 4, hz)] = GLASS
    for k in range(4):
        for x in range(hx - 1, hx + 9):
            g[(x, FLOOR + 6 + k, hz + k)] = stairs("spruce", "south")
            g[(x, FLOOR + 6 + k, hz + 6 - k)] = stairs("spruce", "north")
    for x in range(hx - 1, hx + 9):
        g[(x, FLOOR + 9, hz + 3)] = slab("spruce")
    for k in range(6):
        tree(g, cx - 18 + rng.randint(-4, 4) + k * 5, FLOOR + 1, cz - 14 + rng.randint(-3, 3) + (k % 2) * 20, rng.randint(4, 6))
    # Frozen meteors hanging in the air
    for k in range(5):
        mx, my, mz = cx + rng.randint(-24, 24), FLOOR + rng.randint(14, 30), cz + rng.randint(-24, 24)
        for _ in range(26):
            dx, dy, dz = rng.randint(-2, 2), rng.randint(-2, 2), rng.randint(-2, 2)
            if dx * dx + dy * dy + dz * dz <= 5:
                g[(mx + dx, my + dy, mz + dz)] = rng.choice(["minecraft:magma_block", "minecraft:obsidian", BLACKSTONE, "minecraft:basalt[axis=y]"])
    # Debris torn up and hanging: a way up them (one block up at a time) to the thread
    x, y, z = cx - 8, FLOOR + 1, cz - 4
    path = []
    for k in range(22):
        path.append((x, y, z))
        # One block on at a time, now and then sideways; up one block every other step
        if k % 5 == 4:
            z += 1
        else:
            x += 1
        y += 1 if k % 2 == 0 else 0
    for (px, py, pz) in path:
        g[(px, py, pz)] = rng.choice(["minecraft:dirt", "minecraft:cobblestone", "minecraft:oak_planks", "minecraft:grass_block[snowy=false]"])
        for yy in range(py + 1, py + 4):
            g.pop((px, yy, pz), None)
    lx, ly, lz = path[-1]
    fill(g, lx, ly, lz, lx + 2, ly, lz + 2, "minecraft:oak_planks")
    fill(g, lx, ly + 1, lz, lx + 2, ly + 3, lz + 2, None)
    THREADS["fige"] = (lx + 1.5, ly + 1.8, lz + 1.5)
    for _ in range(120):
        p = (cx + rng.randint(-26, 26), FLOOR + rng.randint(5, 22), cz + rng.randint(-26, 26))
        if all(abs(p[0] - a) > 1 or abs(p[2] - c) > 1 or p[1] - b > 3 or p[1] < b for (a, b, c) in path):
            g.setdefault(p, rng.choice(["minecraft:dirt", "minecraft:oak_leaves[distance=1,persistent=true,waterlogged=false]",
                                        "minecraft:cobblestone", "minecraft:gravel"]))
    RETURNS["fige"] = (cx - 26.5, FLOOR + 1, cz + .5)
    door_frame(g, cx - 27, cz)
    inside = lambda x, z: math.hypot(x - cx, z - cz) < 30
    lights(g, cx - 28, cz - 28, cx + 28, cz + 28, FLOOR + 5, 7, 15, inside)
    lights(g, cx - 28, cz - 28, cx + 28, cz + 28, FLOOR + 16, 9, 15, inside)
    return g


def fragment_cendres():
    """A world already destroyed by its own incursion: ash and gravel, burnt ruins, soul fires; the thread at the top of
    a broken tower."""
    g = {}
    cx, cz = FRAGMENTS["cendres"]
    rng = random.Random(1601)

    def ground(x, z, d):
        r = rng.random()
        if r < .45:
            return "minecraft:coarse_dirt"
        if r < .65:
            return "minecraft:gravel"
        if r < .8:
            return "minecraft:soul_soil"
        return "minecraft:basalt[axis=y]" if r < .95 else "minecraft:magma_block"
    island(g, cx, cz, 30, ground, "minecraft:blackstone", 1600)
    for k in range(5):
        hx, hz = cx + rng.randint(-22, 6), cz + rng.randint(-22, 14)
        w, d = rng.randint(5, 8), rng.randint(5, 7)
        for x in range(w):
            for z in range(d):
                if x in (0, w - 1) or z in (0, d - 1):
                    for y in range(rng.randint(0, 4)):
                        g[(hx + x, FLOOR + 1 + y, hz + z)] = rng.choice([BRICKS, "minecraft:cracked_polished_blackstone_bricks",
                                                                         "minecraft:stripped_dark_oak_log[axis=y]"])
    for _ in range(40):
        x, z = cx + rng.randint(-26, 26), cz + rng.randint(-26, 26)
        if (x, FLOOR + 1, z) not in g and math.hypot(x - cx, z - cz) < 26 and abs(z - cz) > 2:
            g[(x, FLOOR, z)] = "minecraft:soul_soil"
            g[(x, FLOOR + 1, z)] = "minecraft:soul_fire" if rng.random() < .5 else "minecraft:dead_bush"
    # The broken tower, a stair winding up inside it to the open top
    tx, tz = cx + 12, cz - 8
    for y in range(FLOOR + 1, FLOOR + 15):
        for a in range(0, 360, 6):
            x, z = tx + round(math.cos(math.radians(a)) * 4), tz + round(math.sin(math.radians(a)) * 4)
            broken = y > FLOOR + 10 and (a + y * 17) % 90 < 30
            if not broken:
                g[(x, y, z)] = BRICKS if (a // 6 + y) % 5 else "minecraft:cracked_polished_blackstone_bricks"
    for x in range(-3, 4):
        for z in range(-3, 4):
            if math.hypot(x, z) < 3.6:
                g[(tx + x, FLOOR, tz + z)] = BLACKSTONE
                fill(g, tx + x, FLOOR + 1, tz + z, tx + x, FLOOR + 13, tz + z, None)
    for y in range(FLOOR + 1, FLOOR + 4):
        g.pop((tx - 4, y, tz), None)
    # A stair along the inside of the wall, a square of steps round the middle, one up each step
    ring = [(-2, 0), (-2, -1), (-2, -2), (-1, -2), (0, -2), (1, -2), (2, -2), (2, -1), (2, 0), (2, 1), (2, 2), (1, 2), (0, 2), (-1, 2), (-2, 2), (-2, 1)]
    for x in range(-3, 4):
        for z in range(-3, 4):
            if math.hypot(x, z) < 3.6:
                g[(tx + x, FLOOR + 14, tz + z)] = BLACKSTONE
    for k in range(13):
        sx, sz = ring[k % len(ring)]
        fill(g, tx + sx, FLOOR + 1, tz + sz, tx + sx, FLOOR + 1 + k, tz + sz, BLACKSTONE)
        # Head room over the last steps: the top floor opened above them
        if k >= 10:
            g.pop((tx + sx, FLOOR + 14, tz + sz), None)
    sx, sz = ring[13 % len(ring)]
    g[(tx + sx, FLOOR + 14, tz + sz)] = BLACKSTONE
    THREADS["cendres"] = (tx + .5, FLOOR + 16.8, tz + .5)
    RETURNS["cendres"] = (cx - 26.5, FLOOR + 1, cz + .5)
    door_frame(g, cx - 27, cz)
    inside = lambda x, z: math.hypot(x - cx, z - cz) < 30
    lights(g, cx - 28, cz - 28, cx + 28, cz + 28, FLOOR + 5, 8, 12, inside)
    lights(g, cx - 28, cz - 28, cx + 28, cz + 28, FLOOR + 17, 10, 12, inside)
    return g


def fragment_englouti():
    """A drowned city in a great glass tank floating in the void: ruins on the sand far down, sea lanterns, the thread
    at the bottom in a little temple; one arrives on its roof and dives in through the hatch."""
    g = {}
    cx, cz = FRAGMENTS["englouti"]
    rng = random.Random(1701)
    half, low, high = 18, FLOOR - 24, FLOOR
    for x in range(-half, half + 1):
        for z in range(-half, half + 1):
            for y in range(low, high + 1):
                edge = abs(x) == half or abs(z) == half or y in (low, high)
                if edge:
                    corner = (abs(x) == half) + (abs(z) == half) + (y in (low, high)) >= 2
                    g[(cx + x, y, cz + z)] = CUT_COPPER if corner else GLASS
                elif y == low + 1:
                    g[(cx + x, y, cz + z)] = "minecraft:sand" if rng.random() < .8 else "minecraft:gravel"
                else:
                    g[(cx + x, y, cz + z)] = "minecraft:water[level=0]"
    for x in range(-1, 2):
        for z in range(-1, 2):
            g[(cx + x, high, cz + z)] = "minecraft:water[level=0]"
    for _ in range(14):
        x, z = cx + rng.randint(-15, 15), cz + rng.randint(-15, 15)
        h = rng.randint(2, 9)
        for y in range(low + 2, low + 2 + h):
            g[(x, y, z)] = "minecraft:stone_bricks" if rng.random() < .7 else "minecraft:mossy_stone_bricks"
        if rng.random() < .5:
            g[(x, low + 2 + h, z)] = "minecraft:sea_lantern"
    for _ in range(40):
        x, z = cx + rng.randint(-16, 16), cz + rng.randint(-16, 16)
        g[(x, low + 2, z)] = rng.choice(["minecraft:prismarine", "minecraft:prismarine_bricks", "minecraft:sea_lantern", "minecraft:dark_prismarine"])
    tx, tz = cx + 6, cz + 9
    for x in range(-3, 4):
        for z in range(-3, 4):
            g[(tx + x, low + 2, tz + z)] = "minecraft:prismarine_bricks"
            if abs(x) == 3 and abs(z) == 3:
                for y in range(low + 3, low + 8):
                    g[(tx + x, y, tz + z)] = "minecraft:prismarine"
            g[(tx + x, low + 8, tz + z)] = "minecraft:dark_prismarine"
            for y in range(low + 3, low + 8):
                if not (abs(x) == 3 and abs(z) == 3):
                    g[(tx + x, y, tz + z)] = "minecraft:water[level=0]"
    g[(tx, low + 8, tz)] = "minecraft:sea_lantern"
    THREADS["englouti"] = (tx + .5, low + 4.5, tz + .5)
    # The deck one arrives on, beside the hatch; the door back
    for x in range(-16, 1):
        for z in range(-4, 5):
            if abs(x) > 1 or abs(z) > 1:
                g[(cx + x, high + 1, cz + z)] = CUT_COPPER if (x + z) % 3 else "minecraft:waxed_copper_grate"
    for x in range(-1, 2):
        g.pop((cx + x, high + 1, cz), None)
    RETURNS["englouti"] = (cx - 14.5, high + 2, cz + .5)
    door_frame(g, cx - 16, cz, high + 2)
    lights(g, cx - 16, cz - 16, cx + 16, cz + 16, low + 6, 6, 13)
    lights(g, cx - 16, cz - 16, cx + 16, cz + 16, low + 16, 8, 12)
    lights(g, cx - 16, cz - 4, cx, cz + 4, high + 5, 6, 15)
    return g


# ---------------------------------------------------------------------------------------------- the tower

TOWER = (60, 60)                     # the lift's shaft
TOWER_TOP = FLOOR + 64               # the floor at its top (one stands a block above)
SCREEN = (48, 72, TOWER_TOP - 4, TOWER_TOP + 10, 30)   # x0, x1, y0, y1, z: the projection's screen
LEVERS = []                          # the control room's four levers: x, y, z, colour
THEATRE_GATE = (58, TOWER_TOP + 1, 56, 62, TOWER_TOP + 4)
CONTROL_GATE = (58, TOWER_TOP + 1, 66, 62, TOWER_TOP + 4)
CONTROL_SCREENS = (50, 70, TOWER_TOP + 13, TOWER_TOP + 17, 91)


def tower():
    """The tower: a glass lift up its side over the city, at its top the projection room (its screen, its seats) and the
    control room facing the loom through a great window."""
    g = {}
    sx, sz = TOWER
    top = TOWER_TOP
    for y in range(FLOOR, top + 1):
        for x in range(-2, 3):
            for z in range(-2, 3):
                if abs(x) == 2 or abs(z) == 2:
                    corner = abs(x) == 2 and abs(z) == 2
                    g[(sx + x, y, sz + z)] = CUT_COPPER if corner or (y - FLOOR) % 12 == 0 else GLASS
    for x in range(-2, 3):
        for z in range(-2, 3):
            g[(sx + x, FLOOR, sz + z)] = CUT_COPPER
    for y in range(FLOOR + 1, FLOOR + 4):
        g.pop((sx - 2, y, sz), None)
    fill(g, sx - 9, FLOOR, sz - 3, sx - 3, FLOOR, sz + 3, CUT_COPPER)
    for y in range(FLOOR - 6, FLOOR):
        fill(g, sx - 9, y, sz - 3, sx + 2, y, sz + 3, "minecraft:stone" if y < FLOOR - 1 else CONCRETE)
    # The floor at the top: the theatre to the north, a lobby, the control room to the south
    fill(g, 44, top, 28, 76, top, 92, CONCRETE)
    for x in range(-1, 2):
        for z in range(-1, 2):
            g.pop((sx + x, top, sz + z), None)
    for x in range(44, 77):
        for z in range(28, 93):
            if x in (44, 76) or z in (28, 92):
                for y in range(top + 1, top + 18):
                    st = GREY if (x + z) % 5 == 0 else CONCRETE
                    if z == 92 and 46 <= x <= 74 and top + 2 <= y <= top + 15:
                        st = GLASS if (x - 46) % 7 else CUT_COPPER
                    if x in (44, 76) and 30 < z < 90 and top + 6 <= y <= top + 12 and z % 5:
                        st = GLASS
                    g[(x, y, z)] = st
            g[(x, top + 18, z)] = AMBER if (x % 6 == 2 and z % 6 == 2) else CONCRETE
    # The lift's top: the tube rises into the lobby, open on its north side
    for y in range(top + 1, top + 4):
        g.pop((sx, y, sz - 2), None)
    for y in range(top + 1, top + 18):
        for x in range(-2, 3):
            for z in range(-2, 3):
                if abs(x) == 2 or abs(z) == 2:
                    if not (x == 0 and z == -2 and y < top + 4):
                        g[(sx + x, y, sz + z)] = CUT_COPPER if abs(x) == 2 and abs(z) == 2 else GLASS
    # Walls between theatre and lobby, lobby and control room, their gates (opened as the scene goes)
    for wz in (56, 66):
        for x in range(45, 76):
            for y in range(top + 1, top + 18):
                g[(x, y, wz)] = CONCRETE if (x - 45) % 6 else GREY
    fill(g, THEATRE_GATE[0], THEATRE_GATE[1], THEATRE_GATE[2], THEATRE_GATE[3], THEATRE_GATE[4], THEATRE_GATE[2], None)
    fill(g, CONTROL_GATE[0], CONTROL_GATE[1], CONTROL_GATE[2], CONTROL_GATE[3], CONTROL_GATE[4], CONTROL_GATE[2], BARS)
    # The theatre: a pit going down to the screen on its north wall, rows of seats stepping down to it from the lobby's
    # level, an aisle of steps down the middle
    pit = top - 7
    fill(g, 45, pit, 29, 75, top, 55, CONCRETE)
    fill(g, 45, pit + 1, 29, 75, top, 55, None)
    for row in range(7):
        zz = 41 + row * 2
        level = pit + 1 + row
        fill(g, 45, pit + 1, zz, 75, level - 1, zz + 1, CONCRETE)
        for x in range(45, 76):
            if 59 <= x <= 61:
                g[(x, level - 1, zz)] = CONCRETE
                g[(x, level - 1, zz + 1)] = CONCRETE
                g[(x, level, zz)] = slab("polished_andesite")
                continue
            g[(x, level, zz)] = stairs("dark_oak", "south")
            g[(x, level - 1, zz + 1)] = CONCRETE
        g[(45, level + 1, zz + 1)] = AMBER
        g[(75, level + 1, zz + 1)] = AMBER
    # The landing at the top of the rows, level with the lobby
    fill(g, 45, pit + 1, 55, 75, top, 55, CONCRETE)
    x0, x1, y0, y1, z = SCREEN
    for x in range(x0 - 1, x1 + 2):
        for y in range(y0 - 1, y1 + 2):
            g[(x, y, z - 1)] = CUT_COPPER if x in (x0 - 1, x1 + 1) or y in (y0 - 1, y1 + 1) else BLACK
    # The control room: four levers on coloured pedestals at consoles, facing the great window
    colours = [("red", "minecraft:red_concrete"), ("green", "minecraft:lime_concrete"), ("blue", "minecraft:light_blue_concrete"),
               ("yellow", "minecraft:yellow_concrete")]
    for k, (name, block) in enumerate(colours):
        lx, lz = 51 + k * 6, 82
        g[(lx, top + 1, lz)] = block
        g[(lx, top + 2, lz)] = "minecraft:lever[face=floor,facing=south,powered=false]"
        g[(lx - 1, top + 1, lz)] = DARK_WOOD
        g[(lx + 1, top + 1, lz)] = DARK_WOOD
        g[(lx - 1, top + 2, lz)] = DESK_TOP
        g[(lx + 1, top + 2, lz)] = DESK_TOP
        g[(lx, top + 1, lz + 1)] = DARK_WOOD
        g[(lx, top + 2, lz + 1)] = AMBER if k % 2 else GREEN_SCREEN
        LEVERS.append((lx, top + 2, lz, name))
    cx0, cx1, cy0, cy1, cz = CONTROL_SCREENS
    for x in range(cx0 - 1, cx1 + 2):
        for y in range(cy0 - 1, cy1 + 2):
            g[(x, y, cz)] = CUT_COPPER if x in (cx0 - 1, cx1 + 1) or y in (cy0 - 1, cy1 + 1) else BLACK
    for x in range(47, 75, 6):
        pendant(g, x, 74, top + 18, top + 10)
    lights(g, 46, 30, 74, 54, top - 2, 7, 11)
    lights(g, 46, 58, 74, 90, top + 8, 7, 13)
    return g


# ---------------------------------------------------------------------------------------------- the city

def city():
    """The bureau's city: brutalist towers on rocks floating in the void all round, their windows lit orange, a few
    bridges between them; never across the bureau, the gantry and the loom, the tower, the hall of doors or the fragments."""
    g = {}
    rng = random.Random(1801)
    towers = []
    tries = 0
    while len(towers) < 22 and tries < 6000:
        tries += 1
        ang = rng.uniform(0, 2 * math.pi)
        dist = rng.uniform(110, 300)
        x, z = int(math.cos(ang) * dist), int(math.sin(ang) * dist) - 60
        w, d = rng.randint(9, 17), rng.randint(9, 17)
        if -75 < x < 75 and -280 < z < 200:
            continue
        if x > 330 or (150 < x < 260 and -50 < z < 50) or (25 < x < 115 and 5 < z < 125):
            continue
        if any(abs(x - tx) < (w + tw) / 2 + 14 and abs(z - tz) < (d + td) / 2 + 14 for tx, tz, tw, td, _ in towers):
            continue
        towers.append((x, z, w, d, rng.randint(40, 130)))
    for (x, z, w, d, h) in towers:
        base = FLOOR - rng.randint(10, 50)
        rr = max(w, d) * .8
        for dx in range(-int(rr) - 2, int(rr) + 3):
            for dz in range(-int(rr) - 2, int(rr) + 3):
                dd = math.hypot(dx, dz)
                if dd <= rr:
                    depth = int((1 - dd / rr) ** .6 * rr * 1.4) + 1
                    for y in range(depth):
                        g[(x + dx, base - y, z + dz)] = "minecraft:stone" if (dx + dz + y) % 7 else "minecraft:tuff"
        y = base + 1
        level = 0
        while y < base + h:
            sh = rng.randint(6, 14)
            ww = w // 2 + (rng.randint(-2, 3) if level else 0)
            dd2 = d // 2 + (rng.randint(-2, 3) if level else 0)
            for yy in range(y, min(y + sh, base + h)):
                for dx in range(-ww, ww + 1):
                    for dz in range(-dd2, dd2 + 1):
                        if abs(dx) == ww or abs(dz) == dd2:
                            if (dx + dz) % 3 == 0:
                                st = GREY
                            elif (yy - y) % 4 in (1, 2):
                                st = AMBER if rng.random() < .55 else ORANGE_GLASS
                            else:
                                st = CONCRETE
                            g[(x + dx, yy, z + dz)] = st
            for dx in range(-ww, ww + 1):
                for dz in range(-dd2, dd2 + 1):
                    g[(x + dx, y + sh, z + dz)] = CONCRETE
            y += sh + 1
            level += 1
        g[(x, base + h + 2, z)] = AMBER
    for i in range(len(towers) - 1):
        (ax, az, _, _, ah), (bx, bz, _, _, bh) = towers[i], towers[i + 1]
        if math.hypot(ax - bx, az - bz) > 90:
            continue
        yy = FLOOR + min(ah, bh) // 3 - 20
        steps = int(math.hypot(ax - bx, az - bz))
        for s in range(steps):
            t = s / steps
            px, pz = round(ax + (bx - ax) * t), round(az + (bz - az) * t)
            g.setdefault((px, yy, pz), GREY)
            g.setdefault((px, yy + 3, pz), GLASS)
    return g


# ---------------------------------------------------------------------------------------------- the frozen figures

def figures():
    """The agents and the waiting variants frozen in time: armour stands, posed mid-gesture."""
    rng = random.Random(1901)
    out = []

    def leather(item, rgb):
        return {"id": ("s", "minecraft:leather_" + item), "count": ("i", 1),
                "components": {"minecraft:dyed_color": {"rgb": ("i", rgb)}}}

    def stand(x, y, z, yaw, uniform, pose, hand=None):
        rgb = 0x5A3A22 if uniform else rng.choice([0x8A2A1A, 0x2A4A7A, 0x4A6A3A, 0x7A6A5A, 0x3A3A3A, 0x9A7A3A])
        armour = [leather("boots", 0x2A1A10 if uniform else 0x3A2A1A), leather("leggings", rgb), leather("chestplate", rgb),
                  leather("helmet", 0x3A2A1A) if uniform else {}]
        hands = [{"id": ("s", hand), "count": ("i", 1)} if hand else {}, {}]
        nbt = {"id": ("s", "minecraft:armor_stand"), "Invulnerable": ("b", 1), "NoGravity": ("b", 1), "ShowArms": ("b", 1),
               "NoBasePlate": ("b", 1), "DisabledSlots": ("i", 4144959), "Rotation": ("lf", [float(yaw), 0.0]),
               "ArmorItems": ("lc", armour), "HandItems": ("lc", hands), "Pose": pose, "Tags": ("ls", ["arcanes_elu"])}
        out.append(((x, y, z), nbt))

    def pose(head=(0, 0, 0), body=(0, 0, 0), ra=(-10, 0, 10), la=(-10, 0, -10), rl=(1, 0, 1), ll=(-1, 0, -1)):
        return {k: ("lf", [float(a) for a in v]) for k, v in (("Head", head), ("Body", body), ("RightArm", ra), ("LeftArm", la),
                                                               ("RightLeg", rl), ("LeftLeg", ll))}

    x0, z0, x1, z1 = WAITING
    for z in range(z0 + 10, z1 - 6, 5):
        for side in (-1, 1):
            for x in range(6, 19, 3):
                if rng.random() < .55:
                    stand(x * side + .5, FLOOR + .55, z + .5, 0, False,
                          pose(head=(rng.uniform(-25, 5), rng.uniform(-20, 20), 0), rl=(-90, 10, 0), ll=(-90, -10, 0),
                               ra=(rng.uniform(-60, -20), 0, 0), la=(-30, 0, 0)))
    for z in range(z0 + 8, z0 + 22, 5):
        stand(x1 - 2 + .5, FLOOR + 1, z + .5, 90, True, pose(ra=(-70, 20, 0), la=(-60, -20, 0)))
    for (x, z, yaw) in ((-6, -236, 30), (8, -224, -60), (-10, -215, 170), (3, -212, 10)):
        stand(x + .5, FLOOR + 1, z + .5, yaw, True, pose(ra=(-40, 0, 0), la=(30, 0, 0), rl=(25, 0, 0), ll=(-25, 0, 0)), "minecraft:blaze_rod")
    stand(-6 + .5, FLOOR + 1, -189 + .5, -90, True, pose(head=(20, 0, 0), ra=(-80, 0, 0), la=(-80, 0, 0)))
    stand(6 + .5, FLOOR + 1, -141 + .5, 90, True, pose(head=(10, 30, 0)))
    for (x, z, yaw) in ((-10, -112, 90), (12, -104, -90), (-14, -96, 90), (9, -116, -90)):
        stand(x + .5, FLOOR + 1, z + .5, yaw, True, pose(ra=(-100, 0, 0), la=(-20, 0, 0), head=(-20, 0, 0)), "minecraft:paper")
    stand(0.5, FLOOR + 9, -48 + .5, 180, True, pose(ra=(-110, 0, 0), la=(-30, 0, 0), head=(10, 0, 0)), "minecraft:stick")
    tx0, tz0, tx1, tz1 = TRIBUNAL
    for side in (-1, 1):
        for step in range(1, 6, 2):
            for z in range(tz0 + 8, tz1 - 16, 4):
                if rng.random() < .6:
                    x = side * (tx1 - 2 - step)
                    stand(x + .5, FLOOR + 1.55 + step, z + .5, -90 * side, rng.random() < .3,
                          pose(head=(rng.uniform(-10, 15), rng.uniform(-25, 25), 0), rl=(-90, 0, 0), ll=(-90, 0, 0)))
    return out


# ---------------------------------------------------------------------------------------------- the gantry, the loom

GANTRY = (-34, 94)
PLATFORM = (0, 101, 7)
LOOM = (0, 140, 18, 34, 112)
HEART = (0.5, 70.5, 140 - 18 + .5)


def gantry():
    g = {}
    z0, z1 = GANTRY
    for z in range(z0, z1 + 1):
        for x in range(-1, 2):
            g[(x, FLOOR, z)] = CUT_COPPER if x == 0 else GRATE
        g[(-2, FLOOR, z)] = BLACKSTONE
        g[(2, FLOOR, z)] = BLACKSTONE
        g[(-2, FLOOR + 1, z)] = BARS
        g[(2, FLOOR + 1, z)] = BARS
        g[(0, FLOOR - 1, z)] = GRATE
        if z % 2 == 0:
            g[(-1, FLOOR - 2, z)] = GRATE
            g[(1, FLOOR - 2, z)] = GRATE
        if z % 10 == 0:
            for x in (-2, 2):
                g[(x, FLOOR + 1, z)] = BLACKSTONE
                g[(x, FLOOR + 2, z)] = END_ROD
            for y in range(FLOOR - 12, FLOOR - 2):
                g[(0, y, z)] = CHAIN
            g[(0, FLOOR - 13, z)] = AMBER
    px, pz, r = PLATFORM
    for x in range(-r - 1, r + 2):
        for z in range(-r - 1, r + 2):
            d = math.hypot(x, z)
            if d > r + .5:
                continue
            st = CUT_COPPER
            if d > r - .6:
                st = GOLD
            elif d < 1.6:
                st = AMBER
            elif (x + z) % 4 == 0:
                st = COPPER
            g[(px + x, FLOOR, pz + z)] = st
            g[(px + x, FLOOR - 1, pz + z)] = GRATE
            if r - .6 < d <= r + .5 and z < 3:
                g[(px + x, FLOOR + 1, pz + z)] = BARS
    for x in range(-1, 2):
        g.pop((px + x, FLOOR + 1, pz - r), None)
    return g


def loom():
    g = {}
    cx, cz, r, y0, y1 = LOOM
    for y in range(y0, y1 + 1):
        band = (y - y0) % 9 == 0
        for a in range(0, 360 * 3):
            ang = math.radians(a / 3)
            x, z = cx + round(math.cos(ang) * r), cz + round(math.sin(ang) * r)
            rib = int(a / 3) % 12 < 3
            front = z < cz - r * .8 and abs(x - cx) <= 5 and FLOOR <= y <= FLOOR + 15
            if front:
                continue
            g[(x, y, z)] = (SHROOM if int(a / 3) % 8 < 2 else GOLD) if band else (COPPER if rib else YELLOW_GLASS)
        for a in range(0, 360, 3):
            ang = math.radians(a)
            x, z = cx + round(math.cos(ang) * 6), cz + round(math.sin(ang) * 6)
            g[(x, y, z)] = YELLOW_GLASS if (y + a) % 5 else GLASS
        if (y - y0) % 3 == 0:
            for dx in range(-2, 3):
                for dz in range(-2, 3):
                    g[(cx + dx, y, cz + dz)] = AMBER if dx * dx + dz * dz <= 4 else SHROOM
        else:
            fill(g, cx - 1, y, cz - 1, cx + 1, y, cz + 1, SHROOM)
    fz = cz - r
    for y in range(FLOOR - 1, FLOOR + 17):
        for x in (-6, 6):
            g[(cx + x, y, fz + 2)] = AMBER if y % 3 == 0 else GOLD
    for x in range(-6, 7):
        g[(cx + x, FLOOR - 1, fz + 2)] = GOLD
        g[(cx + x, FLOOR + 16, fz + 2)] = GOLD
    for x in range(-r, r + 1):
        for z in range(-r, r + 1):
            d = math.hypot(x, z)
            if d <= r:
                g[(cx + x, y0, cz + z)] = CUT_COPPER if d > 6 else AMBER
                g[(cx + x, y1, cz + z)] = CUT_COPPER if d > 6 else AMBER
    for a in range(0, 360, 15):
        ang = math.radians(a)
        x, z = cx + round(math.cos(ang) * (r - 2)), cz + round(math.sin(ang) * (r - 2))
        for y in range(y1 + 1, y1 + 6 + (a // 15) % 3 * 2):
            g[(x, y, z)] = "minecraft:lightning_rod[facing=up,powered=false,waterlogged=false]" if y > y1 + 2 else COPPER
    return g


def throne():
    g = {}
    cx, cy, cz = 0, FLOOR + 6, 140
    for x in range(-6, 7):
        for z in range(-6, 7):
            d = math.hypot(x, z)
            if d > 6.4:
                continue
            depth = int(3 * (1 - d / 6.4) ** .6) + 1
            for k in range(depth):
                g[(cx + x, cy - k, cz + z)] = GILDED if (x * 3 + z * 5 + k) % 7 == 0 else BLACKSTONE
            if 5.2 < d <= 6.4:
                g[(cx + x, cy, cz + z)] = GOLD
            if (x + z) % 5 == 0 and d < 5:
                g[(cx + x, cy, cz + z)] = EMERALD
    for x in range(-2, 3):
        g[(cx + x, cy + 1, cz - 3)] = stairs("polished_blackstone", "south")
        g[(cx + x, cy + 1, cz - 2)] = BLACKSTONE
        g[(cx + x, cy + 2, cz - 2)] = stairs("polished_blackstone", "south")
    fill(g, cx - 2, cy + 1, cz - 1, cx + 2, cy + 2, cz + 2, BLACKSTONE)
    g[(cx, cy + 3, cz)] = slab("polished_blackstone")
    for x in (-1, 1):
        g[(cx + x, cy + 3, cz)] = GILDED
        g[(cx + x, cy + 4, cz)] = GOLD
    for y in range(cy + 3, cy + 9):
        for x in range(-1, 2):
            g[(cx + x, y, cz + 1)] = GOLD if x == 0 and y > cy + 6 else BLACKSTONE
    g[(cx, cy + 5, cz + 1)] = EMERALD
    g[(cx, cy + 6, cz + 1)] = GREEN_GLASS
    for side in (-1, 1):
        px, py = cx + side * 2, cy + 8
        for t in range(9):
            g[(px + side * (t // 3), py + t, cz + 1)] = GOLD
            if t < 5:
                g[(px + side * (t // 3), py + t, cz + 2)] = GOLD
    return g


SEAT = (0.5, FLOOR + 6 + 3 + .5, 140.5)


# ---------------------------------------------------------------------------------------------- writing

def _str(s):
    b = s.encode("utf-8")
    return struct.pack(">H", len(b)) + b


def _named(tid, name, payload):
    return bytes([tid]) + _str(name) + payload


def _int(v):
    return struct.pack(">i", v)


def _list(tid, items):
    return bytes([tid]) + _int(len(items)) + b"".join(items)


def _compound(entries):
    return b"".join(entries) + b"\x00"


def _value(v):
    """A typed value: ("b"|"i"|"f"|"d"|"s", x), ("lf"|"ld"|"li"|"ls"|"lc", [...]), or a dict (a compound)."""
    if isinstance(v, dict):
        return 10, _compound([_named(*_typed(k, x)) for k, x in v.items()])
    kind, x = v
    if kind == "b":
        return 1, struct.pack(">b", x)
    if kind == "i":
        return 3, _int(x)
    if kind == "f":
        return 5, struct.pack(">f", x)
    if kind == "d":
        return 6, struct.pack(">d", x)
    if kind == "s":
        return 8, _str(x)
    if kind == "lf":
        return 9, _list(5, [struct.pack(">f", a) for a in x])
    if kind == "ld":
        return 9, _list(6, [struct.pack(">d", a) for a in x])
    if kind == "li":
        return 9, _list(3, [_int(a) for a in x])
    if kind == "ls":
        return 9, _list(8, [_str(a) for a in x])
    if kind == "lc":
        return 9, _list(10, [_value(a)[1] for a in x])
    raise ValueError(kind)


def _typed(name, v):
    tid, payload = _value(v)
    return tid, name, payload


def parse(state):
    if "[" in state:
        name, rest = state[:-1].split("[", 1)
        props = dict(kv.split("=") for kv in rest.split(","))
    else:
        name, props = state, {}
    return name, props


def write_structure(grid, rel, entities=(), corner=None):
    """Writes {@code grid} (and {@code entities}: ((x, y, z), nbt)) as a structure; returns its corner and size."""
    pts = list(grid) + [tuple(int(math.floor(c)) for c in e[0]) for e in entities]
    xs = [p[0] for p in pts]
    ys = [p[1] for p in pts]
    zs = [p[2] for p in pts]
    x0, y0, z0 = corner if corner else (min(xs), min(ys), min(zs))
    size = (max(xs) - x0 + 1, max(ys) - y0 + 1, max(zs) - z0 + 1)
    palette = {}
    blocks = []
    for (x, y, z), st in sorted(grid.items(), key=lambda kv: (kv[0][1], kv[0][2], kv[0][0])):
        i = palette.setdefault(st, len(palette))
        blocks.append(_compound([_named(9, "pos", _list(3, [_int(x - x0), _int(y - y0), _int(z - z0)])), _named(3, "state", _int(i))]))
    pal = []
    for st in palette:
        name, props = parse(st)
        entries = [_named(8, "Name", _str(name))]
        if props:
            entries.append(_named(10, "Properties", _compound([_named(8, k, _str(v)) for k, v in sorted(props.items())])))
        pal.append(_compound(entries))
    ents = []
    for (x, y, z), nbt in entities:
        ents.append(_compound([
            _named(9, "pos", _list(6, [struct.pack(">d", x - x0), struct.pack(">d", y - y0), struct.pack(">d", z - z0)])),
            _named(9, "blockPos", _list(3, [_int(int(math.floor(x)) - x0), _int(int(math.floor(y)) - y0), _int(int(math.floor(z)) - z0)])),
            _named(10, "nbt", _value(nbt)[1])]))
    root = _compound([
        _named(3, "DataVersion", _int(3955)),
        _named(9, "size", _list(3, [_int(v) for v in size])),
        _named(9, "palette", _list(10, pal)),
        _named(9, "blocks", _list(10, blocks)),
        _named(9, "entities", _list(10, ents) if ents else bytes([10]) + _int(0)),
    ])
    path = os.path.join(OUT, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with gzip.GzipFile(path, "wb", mtime=0) as f:
        f.write(_named(10, "", root))
    print("wrote", os.path.relpath(path), size, len(grid), "blocks", len(entities), "figures", len(palette), "states")
    return (x0, y0, z0), size


# Where each build's corner goes in the dimension (the Java side places them there; checked when written)
LAYOUT = {"bureau": (-30, 63, -250), "passerelle": (-7, 50, -34), "metier": (-18, 34, 122), "trone": (-6, 66, 134),
          "portes": (186, 62, -14), "fige": (370, 37, -30), "cendres": (370, 38, 170), "englouti": (382, 39, 382),
          "tour": (44, 57, 28), "ville": (-245, 0, -234)}


def builds():
    return {"bureau": bureau(), "passerelle": gantry(), "metier": loom(), "trone": throne(), "portes": hub(),
            "fige": fragment_fige(), "cendres": fragment_cendres(), "englouti": fragment_englouti(), "tour": tower(), "ville": city()}


def main():
    corners = {}
    for name, grid in builds().items():
        corner, size = write_structure(grid, name + ".nbt")
        corners[name] = corner
        if name in LAYOUT and corner != LAYOUT[name]:
            raise SystemExit("LAYOUT MISMATCH %s %s expected %s" % (name, corner, LAYOUT[name]))
    write_structure({}, "figurants.nbt", figures(), corner=corners["bureau"])
    print("corners", corners)
    return corners


if __name__ == "__main__":
    main()
