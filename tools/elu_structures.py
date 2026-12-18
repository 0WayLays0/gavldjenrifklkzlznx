"""The End of Time's builds for the chosen one's scene (arcanes_oublies:fin_des_temps), written as the game's own
structure files (data/arcanes_oublies/structure/fin_des_temps/*.nbt). INSPIRED by the series Loki's look (a
retro-futurist bureau out of time, a long gantry over the void to a loom weaving every world), every block laid here.

Every build is a grid {(x, y, z): "minecraft:block[prop=value,...]"} in the dimension's own coordinates: the floors
are at y 63 (one stands at y 64), z runs from the bureau towards the loom. The Java side places each at the corner
written in LAYOUT (checked here).

Run by tools/gen_assets.py; can be run alone: python3 tools/elu_structures.py
"""
import gzip
import math
import os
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
STONE = "minecraft:smooth_stone"
COPPER = "minecraft:waxed_copper_block"
CUT_COPPER = "minecraft:waxed_cut_copper"
GRATE = "minecraft:waxed_copper_grate"
GOLD = "minecraft:gold_block"
GLASS = "minecraft:glass"
AMBER = "minecraft:ochre_froglight"
GREEN_SCREEN = "minecraft:verdant_froglight"
LAMP_OFF = "minecraft:redstone_lamp[lit=false]"
LAMP_ON = "minecraft:redstone_lamp[lit=true]"
SHROOM = "minecraft:shroomlight"
BRICKS = "minecraft:polished_blackstone_bricks"
BLACKSTONE = "minecraft:polished_blackstone"
GILDED = "minecraft:gilded_blackstone"
IRON = "minecraft:iron_block"
CHAIN = "minecraft:chain[axis=y]"
BARS = "minecraft:iron_bars"
END_ROD = "minecraft:end_rod[facing=up]"
SHELF = "minecraft:bookshelf"
BARREL = "minecraft:barrel[facing=north]"
DESK_TOP = "minecraft:smooth_stone_slab[type=top]"
DESK_LEG = "minecraft:stripped_dark_oak_log[axis=y]"
YELLOW_GLASS = "minecraft:yellow_stained_glass"
EMERALD = "minecraft:emerald_block"
GREEN_GLASS = "minecraft:green_stained_glass"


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


# ---------------------------------------------------------------------------------------------- the bureau

HALL = (-14, -171, 14, -141)          # x0, z0, x1, z1
CORRIDOR = (-4, -141, 4, -60)
ARCHIVES = (-20, -60, 20, -25)
DOOR_Z = -25                          # the great door's wall
DOOR_CENTRE = (0, 69)                 # x, y
DOOR_R = 5
ARRIVAL = (0.5, 64, -163.5)
CLOCKS = []                           # (x, y, z, facing x) of the clocks drawn on the corridor's walls
LAMPS = []                            # the corridor's lamps lit as the chosen one walks
TIMELINE_WALL = None                  # the archives' wall where the timeline is drawn (x, y0, z0, y1, z1)


def wall_pattern(g, x, y0, y1, z):
    """A bureau wall's face at (x, z): dark wainscot, slats and cream panels, an orange band, a light under the ceiling."""
    for y in range(y0, y1 + 1):
        h = y - y0
        if h <= 2:
            st = DARK_WOOD
        elif h == 3:
            st = ORANGE
        elif h >= y1 - y0 - 1:
            st = ORANGE
        else:
            st = SLAT if (x + z) % 3 == 0 else CREAM
        g[(x, y, z)] = st


def hall(g):
    x0, z0, x1, z1 = HALL
    top = FLOOR + 15
    box(g, x0, FLOOR, z0, x1, top, z1, CREAM, floor=BROWN, ceiling=DARK_WOOD)
    # Walls' faces
    for z in range(z0, z1 + 1):
        wall_pattern(g, x0, FLOOR + 1, top - 1, z)
        wall_pattern(g, x1, FLOOR + 1, top - 1, z)
    for x in range(x0, x1 + 1):
        wall_pattern(g, x, FLOOR + 1, top - 1, z0)
        wall_pattern(g, x, FLOOR + 1, top - 1, z1)
    # A terrazzo floor: brown, orange bands, a great clock face inlaid in the middle
    cx, cz = 0, (z0 + z1) // 2
    for x in range(x0 + 1, x1):
        for z in range(z0 + 1, z1):
            d = math.hypot(x - cx, z - cz)
            st = BROWN
            if (x - x0) % 7 == 0 or (z - z0) % 7 == 0:
                st = TERRAZZO
            if 8.5 <= d < 9.6:
                st = BLACKSTONE
            elif 7.4 <= d < 8.5:
                st = ORANGE
            elif d < 1.2:
                st = GOLD
            ang = math.degrees(math.atan2(z - cz, x - cx)) % 30
            if 5.5 <= d < 7.2 and (ang < 4 or ang > 26):
                st = CUT_COPPER
            g[(x, FLOOR, z)] = st
    # The clock's hands, frozen
    for t in range(1, 7):
        g[(cx, FLOOR, cz - t)] = GOLD
    for t in range(1, 5):
        g[(cx + t, FLOOR, cz + t // 2)] = GOLD
    # Coffered ceiling: a grid of lights
    for x in range(x0 + 2, x1 - 1, 4):
        for z in range(z0 + 2, z1 - 1, 4):
            g[(x, top, z)] = AMBER
    # A recessed strip of light round the walls under the ceiling
    for z in range(z0 + 1, z1):
        g[(x0 + 1, top - 1, z)] = SHROOM
        g[(x1 - 1, top - 1, z)] = SHROOM
    # Pillars, capped in copper
    for px in (x0 + 4, x1 - 5):
        for pz in range(z0 + 5, z1 - 3, 8):
            fill(g, px, FLOOR + 1, pz, px + 1, top - 1, pz + 1, GREY)
            fill(g, px, top - 2, pz, px + 1, top - 1, pz + 1, COPPER)
            fill(g, px, FLOOR + 1, pz, px + 1, FLOOR + 1, pz + 1, COPPER)
    # Pneumatic tubes along the side walls
    for x in (x0 + 1, x1 - 1):
        for z in range(z0 + 3, z1 - 2, 6):
            for y in range(FLOOR + 1, top):
                g[(x, y, z)] = GRATE if (y - FLOOR) % 4 == 0 else GLASS
    # The reception desk: a long curve facing the arrivals, its monitors
    for x in range(-7, 8):
        z = z0 + 12 + int(round((x * x) / 16.0))
        g[(x, FLOOR + 1, z)] = DESK_LEG if abs(x) % 3 == 0 else DARK_WOOD
        g[(x, FLOOR + 2, z)] = DESK_TOP
        if abs(x) % 3 == 1:
            g[(x, FLOOR + 3, z + 1)] = AMBER if x % 2 else GREEN_SCREEN
            g[(x, FLOOR + 3, z + 2)] = BROWN
    # The lifts at the back: copper doors, lit frames
    for lx in (-8, 0, 8):
        fill(g, lx - 2, FLOOR + 1, z0 + 1, lx + 2, FLOOR + 6, z0 + 1, BRICKS)
        fill(g, lx - 1, FLOOR + 1, z0 + 1, lx + 1, FLOOR + 5, z0 + 1, COPPER)
        g[(lx, FLOOR + 1, z0 + 1)] = CUT_COPPER
        for y in range(FLOOR + 1, FLOOR + 6):
            g[(lx, y, z0 + 1)] = CUT_COPPER
        g[(lx, FLOOR + 7, z0 + 1)] = AMBER
    # The way on: a doorway to the corridor, and over it the bureau's emblem (a clock ring, original)
    fill(g, -1, FLOOR + 1, z1, 1, FLOOR + 4, z1, None)
    ex, ey = 0, FLOOR + 10
    for x in range(-6, 7):
        for y in range(-5, 6):
            d = math.hypot(x, y)
            if 4.4 <= d < 5.5:
                g[(ex + x, ey + y, z1 - 1)] = COPPER
            elif 3.6 <= d < 4.4 and (math.degrees(math.atan2(y, x)) % 30 < 8):
                g[(ex + x, ey + y, z1 - 1)] = AMBER
    for t in range(0, 4):
        g[(ex, ey + t, z1 - 1)] = GOLD
    for t in range(0, 3):
        g[(ex + t, ey - t // 2, z1 - 1)] = GOLD


def corridor(g):
    x0, z0, x1, z1 = CORRIDOR
    top = FLOOR + 6
    box(g, x0, FLOOR, z0, x1, top, z1, DARK_WOOD, floor=DEEP, ceiling=DARK_WOOD)
    for z in range(z0 + 1, z1):
        # Its walls, the same every 16 blocks (it can be walked twice without one knowing)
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
        # A runner down the middle
        for x in range(x0 + 1, x1):
            g[(x, FLOOR, z)] = ORANGE if abs(x) <= 1 else DEEP
        # Lamps in the ceiling, lit as one comes
        if k % 4 == 2:
            g[(0, top, z)] = LAMP_OFF
            LAMPS.append((0, top, z))
        # Clocks on both walls, a little dark plaque behind each
        if k == 8:
            for x, face in ((x0, 1), (x1, -1)):
                g[(x, FLOOR + 3, z)] = BLACKSTONE
                CLOCKS.append((x + .5 + face * .52, FLOOR + 3.5, z + .5, face))
        # Alcoves with a desk and a monitor, both sides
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
    # Its ends open on the hall and the archives
    fill(g, -1, FLOOR + 1, z0, 1, FLOOR + 4, z0, None)
    fill(g, -1, FLOOR + 1, z1, 1, FLOOR + 4, z1, None)


def archives(g):
    global TIMELINE_WALL
    x0, z0, x1, z1 = ARCHIVES
    top = FLOOR + 17
    box(g, x0, FLOOR, z0, x1, top, z1, CREAM, floor=BROWN, ceiling=DARK_WOOD)
    for z in range(z0, z1 + 1):
        wall_pattern(g, x0, FLOOR + 1, top - 1, z)
        wall_pattern(g, x1, FLOOR + 1, top - 1, z)
    for x in range(x0, x1 + 1):
        wall_pattern(g, x, FLOOR + 1, top - 1, z0)
    # Floor: the central aisle in orange and copper
    for x in range(x0 + 1, x1):
        for z in range(z0 + 1, z1):
            g[(x, FLOOR, z)] = (ORANGE if abs(x) <= 1 else CUT_COPPER) if abs(x) <= 2 else (TERRAZZO if (x + z) % 9 == 0 else BROWN)
    # Rows of tall shelves of the worlds' records, both sides of the aisle
    for z in range(z0 + 3, z1 - 3, 3):
        for side in (-1, 1):
            for x in range(6, x1 - 2):
                xx = x * side
                for y in range(FLOOR + 1, FLOOR + 7):
                    r = (x * 7 + y * 3 + z) % 11
                    g[(xx, y, z)] = BARREL if r == 0 else SHELF
                g[(xx, FLOOR + 7, z)] = DARK_WOOD
    # The timeline's wall on the left, black, for the branching timeline drawn over it
    for z in range(z0 + 6, z1 - 6):
        for y in range(FLOOR + 8, FLOOR + 15):
            g[(x0 + 1, y, z)] = BLACK
    TIMELINE_WALL = (x0 + 1.5 + .02, FLOOR + 8, z0 + 6, FLOOR + 15, z1 - 6)
    # Hanging lamps over the aisle, and lights along the ceiling
    for z in range(z0 + 4, z1 - 2, 6):
        for y in range(FLOOR + 10, top):
            g[(0, y, z)] = CHAIN
        g[(0, FLOOR + 9, z)] = SHROOM
        for x in range(x0 + 3, x1 - 2, 5):
            g[(x, top, z)] = AMBER
    # Desks along the aisle with their monitors
    for z in range(z0 + 5, z1 - 3, 9):
        for side in (-1, 1):
            g[(side * 4, FLOOR + 1, z)] = DESK_LEG
            g[(side * 4, FLOOR + 2, z)] = DESK_TOP
            g[(side * 4, FLOOR + 3, z)] = GREEN_SCREEN if side < 0 else AMBER
    great_door(g)


def great_door(g):
    """The great door at the archives' end: a round vault of copper and iron in a blackstone frame, opened by the
    scene (the server takes its blocks away, the middle first)."""
    cx, cy = DOOR_CENTRE
    z = DOOR_Z
    for x in range(ARCHIVES[0], ARCHIVES[2] + 1):
        for y in range(FLOOR + 1, FLOOR + 17):
            g[(x, y, z)] = BRICKS if abs(x) <= DOOR_R + 2 and y <= cy + DOOR_R + 2 else g.get((x, y, z), CREAM)
    for x in range(-DOOR_R, DOOR_R + 1):
        for y in range(-DOOR_R, DOOR_R + 1):
            d = math.hypot(x, y)
            if d > DOOR_R + .4:
                continue
            ang = math.degrees(math.atan2(y, x)) % 45
            if d > DOOR_R - .7:
                st = COPPER
            elif d < 1.2:
                st = AMBER
            elif ang < 7 or ang > 38:
                st = CUT_COPPER
            elif d < 2.4:
                st = GOLD
            else:
                st = IRON
            g[(cx + x, cy + y, z)] = st


def door_blocks():
    """The great door's own blocks (the ones taken away when it opens), the middle first."""
    cx, cy = DOOR_CENTRE
    out = []
    for x in range(-DOOR_R, DOOR_R + 1):
        for y in range(-DOOR_R, DOOR_R + 1):
            if math.hypot(x, y) <= DOOR_R + .4 and cy + y >= FLOOR + 1:
                out.append((cx + x, cy + y, DOOR_Z))
    return out


def bureau():
    g = {}
    hall(g)
    corridor(g)
    archives(g)
    return g


# ---------------------------------------------------------------------------------------------- the gantry, the loom

GANTRY = (-24, 94)                    # z from, z to
PLATFORM = (0, 101, 7)                # centre x, z, radius
LOOM = (0, 140, 18, 34, 112)          # centre x, z, radius, y from, y to
HEART = (0.5, 70.5, 140 - 18 + .5)    # where the chosen one must aim (the loom's open front)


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
        # Its truss under it
        g[(0, FLOOR - 1, z)] = GRATE
        if z % 2 == 0:
            g[(-1, FLOOR - 2, z)] = GRATE
            g[(1, FLOOR - 2, z)] = GRATE
        # Posts of light along it, chains hanging into the void
        if z % 10 == 0:
            for x in (-2, 2):
                g[(x, FLOOR + 1, z)] = BLACKSTONE
                g[(x, FLOOR + 2, z)] = END_ROD
            for y in range(FLOOR - 12, FLOOR - 2):
                g[(0, y, z)] = CHAIN
            g[(0, FLOOR - 13, z)] = AMBER
    # The platform at its end, round, ringed in gold, the way open towards the loom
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
    """The loom: a vast drum standing in the void, ribbed in copper and banded in gold, glowing from inside, open at
    its front where the chosen one must take hold of it; a crown of rods on top."""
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
        # Its glowing heart, and the light between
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
    # Its front's frame (the open window to its heart)
    fz = cz - r
    for y in range(FLOOR - 1, FLOOR + 17):
        for x in (-6, 6):
            g[(cx + x, y, fz + 2)] = AMBER if y % 3 == 0 else GOLD
    for x in range(-6, 7):
        g[(cx + x, FLOOR - 1, fz + 2)] = GOLD
        g[(cx + x, FLOOR + 16, fz + 2)] = GOLD
    # Caps and a crown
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
            g[(x, y, z)] = "minecraft:lightning_rod[facing=up]" if y > y1 + 2 else COPPER
    return g


def throne():
    """The throne that rises at the end: an island of blackstone veined with gold and green, a high seat with a back
    curving into two great horns of gold."""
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
    # Steps up to it, from the front (towards -z)
    for x in range(-2, 3):
        g[(cx + x, cy + 1, cz - 3)] = "minecraft:polished_blackstone_stairs[facing=south,half=bottom]"
        g[(cx + x, cy + 1, cz - 2)] = BLACKSTONE
        g[(cx + x, cy + 2, cz - 2)] = "minecraft:polished_blackstone_stairs[facing=south,half=bottom]"
    fill(g, cx - 2, cy + 1, cz - 1, cx + 2, cy + 2, cz + 2, BLACKSTONE)
    # The seat, its arms, its back
    g[(cx, cy + 3, cz)] = "minecraft:polished_blackstone_slab[type=bottom]"
    for x in (-1, 1):
        g[(cx + x, cy + 3, cz)] = GILDED
        g[(cx + x, cy + 4, cz)] = "minecraft:gold_block"
    for y in range(cy + 3, cy + 9):
        for x in range(-1, 2):
            g[(cx + x, y, cz + 1)] = GOLD if x == 0 and y > cy + 6 else BLACKSTONE
    g[(cx, cy + 5, cz + 1)] = EMERALD
    g[(cx, cy + 6, cz + 1)] = GREEN_GLASS
    # The two horns of its back, curving out and up
    for side in (-1, 1):
        px, py = cx + side * 2, cy + 8
        for t in range(9):
            g[(px + side * (t // 3), py + t, cz + 1)] = GOLD
            if t < 5:
                g[(px + side * (t // 3), py + t, cz + 2)] = GOLD
    return g


SEAT = (0.5, FLOOR + 6 + 3 + .5, 140.5)   # where the chosen one sits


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


def parse(state):
    if "[" in state:
        name, rest = state[:-1].split("[", 1)
        props = dict(kv.split("=") for kv in rest.split(","))
    else:
        name, props = state, {}
    return name, props


def write_structure(grid, rel):
    xs = [p[0] for p in grid]
    ys = [p[1] for p in grid]
    zs = [p[2] for p in grid]
    x0, y0, z0 = min(xs), min(ys), min(zs)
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
    root = _compound([
        _named(3, "DataVersion", _int(3955)),
        _named(9, "size", _list(3, [_int(v) for v in size])),
        _named(9, "palette", _list(10, pal)),
        _named(9, "blocks", _list(10, blocks)),
        _named(9, "entities", bytes([10]) + _int(0)),
    ])
    path = os.path.join(OUT, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    data = _named(10, "", root)
    with gzip.GzipFile(path, "wb", mtime=0) as f:
        f.write(data)
    print("wrote", os.path.relpath(path), size, len(grid), "blocks", len(palette), "states")
    return (x0, y0, z0), size


# Where each build's corner goes in the dimension (the Java side places them there; checked when written)
LAYOUT = {"bureau": (-20, 63, -171), "passerelle": (-7, 50, -24), "metier": (-18, 34, 122), "trone": (-6, 66, 134)}


def builds():
    return {"bureau": bureau(), "passerelle": gantry(), "metier": loom(), "trone": throne()}


def main():
    for name, grid in builds().items():
        corner, size = write_structure(grid, name + ".nbt")
        assert corner == LAYOUT[name], (name, corner, LAYOUT[name])


if __name__ == "__main__":
    main()
