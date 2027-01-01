#!/usr/bin/env python3
"""What the Mycelians give off, drawn again in plain pixels: their spores, the puffs they come in (four pictures, from whole to torn to specks), and the mat of threads
they leave on the ground. They are rows of the page of effects that came with the merged addon (addon/), the rest of which is kept as it was.
Used by src/main/java/fr/eclipse/creatures/client/SporeParticles.java. ORIGINAL."""
import io
import os
import zipfile

import numpy as np
from PIL import Image

import gen_assets as g
from tile_noise import _tile_noise

ADDON = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "addon", "eclipse-addon-4.0.0.jar")
PAGE = "textures/effect/effets.png"
# Rows of the page: their top, and how high
SPORES, CLOUDS, MOULD = (624, 16), (832, 64), (704, 128)


def grid(rows, tones):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    h, w = len(rows), len(rows[0])
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c in tones:
                v, a = tones[c]
                img.putpixel(((16 - w) // 2 + x, (16 - h) // 2 + y), (v, v, v, a))
    return img


def spores():
    """Sixteen of sixteen pixels: four grains, four that shine, four on a parasol, four flakes. White: they are dyed as they are drawn."""
    t = {"#": (255, 255), "+": (214, 255), "-": (150, 255)}
    grains = [["+#+", "#++", "+--"], [".#+.", "##++", "+++-", ".--."], ["#+", "+-"], [".##+.", "###++", "##++-", "+++--", ".+--."]]
    s = {"#": (255, 255), "+": (255, 170), "-": (255, 80)}
    shine = [["..-..", ".+#+.", "-###-", ".+#+.", "..-.."], ["...-...", "...+...", "..###..", "-+###+-", "..###..", "...+...", "...-..."], ["-+-", "+#+", "-+-"],
             ["...-...", "..+#+..", ".+###+.", "-#####-", ".+###+.", "..+#+..", "...-..."]]
    p = {"#": (255, 255), "+": (226, 235), "-": (196, 190), ".": (0, 0)}
    parasols = [["-+#+-", "#-+-#", ".-+-.", "..+..", "..+..", "..#.."], [".-+#+-.", "+#-+-#+", "-..+..-", "...+...", "...+...", "..###..", "...#..."], ["+#+", "-+-", ".+.", ".#."],
                ["-+###+-", "#-+-+-#", ".-.+.-.", "..-+-..", "...+...", "...+...", "..##+.."]]
    flakes = [["##.", "+##", ".+-"], [".##+", "##+-", "-+.."], ["#+.#", "+##+", ".-+."], ["+#", "##", "#+", "-."]]
    row = Image.new("RGBA", (256, 16), (0, 0, 0, 0))
    for i, (rows, tones) in enumerate([(r, t) for r in grains] + [(r, s) for r in shine] + [(r, p) for r in parasols] + [(r, t) for r in flakes]):
        row.paste(grid(rows, tones), (16 * i, 0))
    return row


def puffs():
    """One puff, four times: whole, swollen, torn, specks. Sixteen large pixels across, four tones, lit from above."""
    n = 16
    yy, xx = np.mgrid[0:n, 0:n] + .5
    out = Image.new("RGBA", (256, 64), (0, 0, 0, 0))
    heaps = [(8, 9, 4.6), (4.6, 10, 2.9), (11.6, 9.8, 3.1), (6.4, 6.3, 2.9), (10, 5.9, 2.7)]
    tear = _tile_noise(n, 4, 5113, 3)
    tear = (tear - tear.min()) / np.ptp(tear) * .45 + np.random.default_rng(5120).random((n, n)) * .55
    for k in range(4):
        grow = (.78, 1.0, 1.06, 1.12)[k]
        d = np.full((n, n), 9.)
        light = np.zeros((n, n))
        for x, y, r in heaps:
            x, y, r = 8 + (x - 8) * grow, 8.4 + (y - 8.4) * grow, r * grow
            e = np.hypot(xx - x, yy - y) / r
            first = e < d
            light = np.where(first, .55 - (yy - y) / r * .42 - (xx - x) / r * .16, light)
            d = np.minimum(d, e)
        hole = (0, 0, .42, .68)[k]
        on = (d < 1) & ((tear > hole) | (d < (.0, .0, .30, .0)[k]))
        tone = np.select([light > .78, light > .48, light > .20], [255, 226, 190], 154)
        alpha = (255, 240, 220, 200)[k]
        small = np.dstack([tone, tone, tone, np.where(on, alpha, 0)]).astype(np.uint8)
        out.paste(Image.fromarray(small, "RGBA").resize((64, 64), Image.NEAREST), (64 * k, 0))
    return out


def mats():
    """Two mats of threads, sixty-four pixels across, doubled: a round of moss in three flat tones, white threads from the middle that fork, small caps here and there."""
    out = Image.new("RGBA", (256, 128), (0, 0, 0, 0))
    for k, (moss, thread, live, caps) in enumerate((
            (((66, 56, 30), (96, 84, 42), (134, 122, 62)), (226, 214, 170), (92, 226, 176), ((214, 126, 52), (238, 176, 92))),
            (((40, 54, 50), (60, 80, 72), (94, 120, 104)), (224, 236, 222), (110, 240, 200), ((176, 160, 214), (226, 216, 246))))):
        n, rnd = 64, np.random.default_rng(6200 + k)
        a = _tile_noise(n, 4, 6211 + k, 3)
        a = (a - a.min()) / np.ptp(a)
        yy, xx = np.mgrid[0:n, 0:n] - 31.5
        r = np.hypot(xx, yy) / 31
        px = np.zeros((n, n, 4), np.uint8)
        v = a * .75 + (1 - r) * .55
        for t, c in zip((.52, .66, .84), moss):
            px[(v > t) & (r < .98)] = (*c, 255)

        def draw(x, y, way, far, c, fork):
            for i in range(far):
                x, y = x + np.cos(way), y + np.sin(way)
                way += rnd.normal(0, .11)
                X, Y = int(round(x + 31.5)), int(round(y + 31.5))
                if not (0 <= X < n and 0 <= Y < n) or np.hypot(x, y) > 31:
                    return
                px[Y, X] = (*c, 255)
                if fork and rnd.random() < .035:
                    draw(x, y, way + rnd.choice((-1, 1)) * rnd.uniform(.5, .9), far - i - 2, c, fork - 1)
        for i in range(11):
            draw(0, 0, i * 2 * np.pi / 11 + rnd.normal(0, .12), int(rnd.integers(20, 31)), live if i % 4 == 1 else thread, 1)
        for _ in range(9):
            w, q = rnd.uniform(0, 2 * np.pi), rnd.uniform(7, 24)
            X, Y = int(31.5 + np.cos(w) * q), int(31.5 + np.sin(w) * q)
            for dy, row in enumerate((".ab.", "aabb", "aaab", ".aa.")):
                for dx, c in enumerate(row):
                    if c != "." and 0 <= X + dx < n and 0 <= Y + dy < n:
                        px[Y + dy, X + dx] = (*caps[c == "b"], 255)
        out.paste(Image.fromarray(px, "RGBA").resize((128, 128), Image.NEAREST), (128 * k, 0))
    return out


def main():
    with zipfile.ZipFile(ADDON) as z:
        page = Image.open(io.BytesIO(z.read(f"assets/eclipse_creatures/{PAGE}"))).convert("RGBA")
    for (top, high), row in ((SPORES, spores()), (CLOUDS, puffs()), (MOULD, mats())):
        page.paste(Image.new("RGBA", (256, high), (0, 0, 0, 0)), (0, top))
        page.paste(row, (0, top))
    g.save(page, f"../eclipse_creatures/{PAGE}")


if __name__ == "__main__":
    main()
