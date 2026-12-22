#!/usr/bin/env python3
"""The screen effects' art (rp/screen/client/ScreenFxClient), each laid over the whole screen and tinted by the game:
veins creeping in from the screen's edges, irregular spots (four shapes), crystals growing from the edges and corners,
sweat (drops and runs, and a single drop that runs down), and stains; and the effects' icons.
Called by gen_assets.py (run that one, or this file alone). Original art, drawn here from noise and shapes.
"""
import math

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

import gen_assets as g

W, H = 512, 288


def _rgba(rgb, alpha):
    return Image.fromarray(np.dstack([np.clip(rgb, 0, 255), np.clip(alpha, 0, 255)]).astype(np.uint8), "RGBA")


def _edge_mask(reach):
    """1 at the screen's edges falling to 0 {reach} pixels in (smoothly)."""
    yy, xx = np.mgrid[0:H, 0:W].astype(float)
    d = np.minimum(np.minimum(xx, W - 1 - xx), np.minimum(yy, H - 1 - yy))
    t = np.clip(1 - d / reach, 0, 1)
    return t * t * (3 - 2 * t)


def _noise(cells, seed, octaves=4):
    """Smooth noise over the screen, 0 to 1."""
    rng = np.random.default_rng(seed)
    out = np.zeros((H, W))
    amp, total = 1.0, 0.0
    for o in range(octaves):
        n = cells * 2 ** o
        grid = rng.random((int(n * H / W) + 2, n + 2))
        img = Image.fromarray((grid * 255).astype(np.uint8)).resize((W, H), Image.BICUBIC)
        out += amp * np.asarray(img, float) / 255
        total += amp
        amp *= .5
    return out / total


def _edge_start(rng):
    """A point on the screen's edge, and the way into the screen from it."""
    side = rng.integers(4)
    t = rng.random()
    if side == 0:
        return (t * W, -4), math.pi / 2
    if side == 1:
        return (t * W, H + 4), -math.pi / 2
    if side == 2:
        return (-4, t * H), 0.0
    return (W + 4, t * H), math.pi


def veins(seed=7101):
    """Veins branching in from the edges (thick there, fine and forked further in), a dark halo round each (white on
    clear, the halo grey: the game tints it violet, red or green)."""
    k = 2
    core = Image.new("L", (W * k, H * k), 0)
    halo = Image.new("L", (W * k, H * k), 0)
    dc, dh = ImageDraw.Draw(core), ImageDraw.Draw(halo)
    rng = np.random.default_rng(seed)

    def grow(x, y, a, width, length, depth):
        steps = int(length / 6)
        for _ in range(steps):
            a += rng.normal(0, .22)
            nx, ny = x + math.cos(a) * 6, y + math.sin(a) * 6
            dh.line([(x * k, y * k), (nx * k, ny * k)], fill=150, width=max(1, int(width * k * 3)))
            dc.line([(x * k, y * k), (nx * k, ny * k)], fill=255, width=max(1, int(width * k)))
            x, y = nx, ny
            width *= .985
            if depth < 4 and rng.random() < .07:
                grow(x, y, a + rng.choice((-1, 1)) * (.4 + rng.random() * .6), width * .7, length * .5, depth + 1)
            if width < .4:
                break

    for _ in range(34):
        (x, y), a = _edge_start(rng)
        grow(x, y, a + rng.normal(0, .35), 3.2 + rng.random() * 2.4, 40 + rng.random() * 70, 0)
    halo = halo.filter(ImageFilter.GaussianBlur(6 * k))
    core = core.filter(ImageFilter.GaussianBlur(.6 * k))
    c = np.asarray(core.resize((W, H), Image.LANCZOS), float)
    h = np.asarray(halo.resize((W, H), Image.LANCZOS), float)
    # Darker under the veins (the halo), bright along them; strongest at the edges, gone a third of the way in, and a
    # shadow of the same colour all round the edge
    m = _edge_mask(min(W, H) * .42)
    rgb = np.dstack([c * .85 + 30] * 3)
    alpha = np.maximum(c * (.25 + .75 * m), h * .6 * m) * m ** .3
    alpha = np.maximum(alpha, 110 * _edge_mask(min(W, H) * .16) ** 1.5)
    return _rgba(rgb, alpha)


def spots(cell=128, seed=7201):
    """Four irregular spots side by side (2 by 2): a dark heart, an uneven edge, a paler rim (white is the rim: the game
    tints the whole)."""
    out = np.zeros((cell * 2, cell * 2, 4))
    rng = np.random.default_rng(seed)
    yy, xx = np.mgrid[0:cell, 0:cell].astype(float)
    c = cell / 2
    for n in range(4):
        ang = np.arctan2(yy - c, xx - c)
        r = np.hypot(xx - c, yy - c) / (cell * .42)
        wob = np.zeros_like(ang)
        for f in range(2, 7):
            wob += rng.normal(0, .09 / f * 3) * np.cos(f * ang + rng.random() * 6.28)
        edge = 1 + wob
        inside = np.clip((edge - r) / .12, 0, 1)
        rim = np.exp(-((r - edge * .92) / .07) ** 2)
        alpha = np.clip(inside * (.8 + .2 * (1 - r)) + rim * .5, 0, 1) * 255
        bright = np.clip(30 + rim * 220, 0, 255)
        tile = np.dstack([bright, bright, bright, alpha])
        y0, x0 = (n // 2) * cell, (n % 2) * cell
        out[y0:y0 + cell, x0:x0 + cell] = tile
    return Image.fromarray(out.astype(np.uint8), "RGBA")


def crystals(seed=7301):
    """Clusters of crystals growing in from the corners and along the edges: long faceted shards, each with a lit face, a
    shaded face and a bright edge (pale; the game tints them)."""
    k = 2
    img = Image.new("RGBA", (W * k, H * k), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    rng = np.random.default_rng(seed)
    anchors = [((0, 0), math.pi / 4), ((W, 0), 3 * math.pi / 4), ((0, H), -math.pi / 4), ((W, H), -3 * math.pi / 4)]
    for _ in range(8):
        (x, y), a = _edge_start(rng)
        anchors.append(((x, y), a))
    shards = []
    for (x, y), a in anchors:
        corner = len(shards) < 4 * 9
        for _ in range(9 if corner else 5):
            aa = a + rng.normal(0, .5)
            length = (34 + rng.random() * 50) * (1.35 if corner else 1)
            width = 5 + rng.random() * 6
            shards.append((x + rng.normal(0, 10), y + rng.normal(0, 10), aa, length, width))
    # The longer drawn first, so that the short ones lie over them
    shards.sort(key=lambda s: -s[3])
    for x, y, a, length, width in shards:
        dx, dy = math.cos(a), math.sin(a)
        px, py = -dy, dx
        tip = (x + dx * length, y + dy * length)
        base_l = (x + px * width, y + py * width)
        base_r = (x - px * width, y - py * width)
        shoulder_l = (x + dx * length * .8 + px * width * .8, y + dy * length * .8 + py * width * .8)
        shoulder_r = (x + dx * length * .8 - px * width * .8, y + dy * length * .8 - py * width * .8)
        mid = (x + dx * length * .8, y + dy * length * .8)
        def kk(p):
            return (p[0] * k, p[1] * k)
        d.polygon([kk(base_l), kk(shoulder_l), kk(tip), kk(mid), kk((x, y))], fill=(240, 250, 255, 200))
        d.polygon([kk(base_r), kk(shoulder_r), kk(tip), kk(mid), kk((x, y))], fill=(150, 180, 200, 210))
        d.line([kk((x, y)), kk(mid), kk(tip)], fill=(255, 255, 255, 255), width=k)
        d.line([kk(base_l), kk(shoulder_l), kk(tip), kk(shoulder_r), kk(base_r)], fill=(200, 225, 240, 255), width=k)
    shards_img = img.resize((W, H), Image.LANCZOS)
    # Frost spreading in from the edges under them
    frost = _edge_mask(min(W, H) * .22) * (.55 + .45 * _noise(18, seed + 1, 3))
    base = _rgba(np.dstack([np.full((H, W), 235.0)] * 3), frost * 150)
    base.alpha_composite(shards_img)
    return base


def _drop(d, X, Y, R, k):
    """A drop of water at (X, Y), R across: clear, a dark crescent at its foot, a bright one inside it, a glint."""
    rx, ry = R, R * 1.15
    d.ellipse((X - rx, Y - ry, X + rx, Y + ry), fill=(40, 46, 56, 120))
    d.ellipse((X - rx * .92, Y - ry * 1.04, X + rx * .92, Y + ry * .8), fill=(255, 255, 255, 28))
    d.arc((X - rx * .7, Y - ry * .55, X + rx * .7, Y + ry * .7), 30, 150, fill=(255, 255, 255, 120), width=max(1, int(R * .18)))
    d.ellipse((X - rx * .55, Y - ry * .7, X - rx * .15, Y - ry * .3), fill=(255, 255, 255, 235))


def sweat(seed=7401):
    """Sweat over the screen's edges: drops of all sizes (clear, a dark crescent at their foot, a glint), thicker at the
    top, runs left down the sides, and a faint wet film along the edges (white; the game tints them faintly)."""
    k = 3
    img = Image.new("RGBA", (W * k, H * k), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    rng = np.random.default_rng(seed)
    for _ in range(95):
        side = rng.choice(4, p=[.4, .1, .25, .25])
        depth = abs(rng.normal(0, .1))
        if side == 0:
            x, y = rng.random() * W, depth * H
        elif side == 1:
            x, y = rng.random() * W, H - depth * H
        elif side == 2:
            x, y = depth * W * .5, rng.random() * H
        else:
            x, y = W - depth * W * .5, rng.random() * H
        r = 1.5 + abs(rng.normal(0, 3))
        if rng.random() < .35:
            # A run down from it, a drop at its foot
            run = 15 + rng.random() * 50
            d.line([(x * k, y * k), (x * k, (y + run) * k)], fill=(255, 255, 255, 40), width=max(1, int(r * k * .6)))
            _drop(d, x * k, (y + run) * k, r * 1.2 * k, k)
        _drop(d, x * k, y * k, r * k, k)
    drops = img.resize((W, H), Image.LANCZOS)
    film = _edge_mask(min(W, H) * .12) * (.6 + .4 * _noise(14, seed + 1, 3))
    base = _rgba(np.dstack([np.full((H, W), 255.0)] * 3), film * 40)
    base.alpha_composite(drops)
    return base


def drop(w=32, h=64):
    """One drop running down: a round foot, a tapering tail above it, a glint (white)."""
    k = 4
    img = Image.new("RGBA", (w * k, h * k), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    cx = w * k / 2
    R = w * k * .4
    foot = h * k - R - 2
    d.polygon([(cx - R * .25, 0), (cx + R * .25, 0), (cx + R, foot), (cx - R, foot)], fill=(255, 255, 255, 70))
    d.ellipse((cx - R, foot - R, cx + R, foot + R), fill=(255, 255, 255, 90), outline=(80, 80, 80, 170), width=k)
    d.ellipse((cx - R * .55, foot - R * .65, cx - R * .1, foot - R * .2), fill=(255, 255, 255, 240))
    return img.resize((w, h), Image.LANCZOS)


def stains(seed=7501):
    """Stains over the screen: soft uneven blotches, their edges darker as a dried stain's, more towards the edges, a
    few spatters round them (white, darker where thicker; the game tints them)."""
    n = _noise(5, seed, 5)
    bias = .55 + .45 * _edge_mask(min(W, H) * .5)
    field = n * bias
    level = np.quantile(field, .82)
    inside = np.clip((field - level) / .03, 0, 1)
    rim = np.clip(1 - np.abs(field - level - .01) / .012, 0, 1)
    alpha = np.clip(inside * 150 + rim * 120, 0, 230)
    # Spatters
    rng = np.random.default_rng(seed + 9)
    k = 2
    spat = Image.new("L", (W * k, H * k), 0)
    d = ImageDraw.Draw(spat)
    ys, xs = np.nonzero(rim > .5)
    for _ in range(120):
        if len(xs) == 0:
            break
        i = rng.integers(len(xs))
        a = rng.random() * 2 * math.pi
        dd = 4 + rng.random() * 18
        r = .8 + rng.random() * 2.2
        x, y = xs[i] + math.cos(a) * dd, ys[i] + math.sin(a) * dd
        d.ellipse(((x - r) * k, (y - r) * k, (x + r) * k, (y + r) * k), fill=200)
    sp = np.asarray(spat.filter(ImageFilter.GaussianBlur(.6 * k)).resize((W, H), Image.LANCZOS), float)
    alpha = np.maximum(alpha, sp)
    shade = 255 - np.clip(rim * 120 + sp * .3, 0, 160)
    return _rgba(np.dstack([shade] * 3), alpha)


# ---------------------------------------------------------------- the effects' icons (18 by 18)

def _icon(draw):
    img = Image.new("RGBA", (72, 72), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    draw(d, 72)
    return img.resize((18, 18), Image.LANCZOS)


def spots_icon():
    def draw(d, S):
        d.ellipse((4, 4, S - 4, S - 4), fill=(220, 220, 230, 255), outline=(60, 60, 70, 255), width=3)
        for x, y, r in ((24, 26, 9), (46, 40, 12), (30, 50, 6)):
            d.ellipse((x - r, y - r, x + r, y + r), fill=(30, 20, 40, 255))
    return _icon(draw)


def veins_icon(colour):
    def draw(d, S):
        for k, (x0, y0) in enumerate(((0, 10), (S, 30), (10, S), (S - 10, 0))):
            pts = [(x0, y0)]
            x, y = x0, y0
            for i in range(5):
                x += (S / 2 - x) * .3 + (i % 2) * 6 - 3
                y += (S / 2 - y) * .3 + (k % 2) * 6 - 3
                pts.append((x, y))
            d.line(pts, fill=colour + (255,), width=6)
    return _icon(draw)


def blur_icon():
    def draw(d, S):
        for i, a in enumerate((70, 110, 255)):
            off = (2 - i) * 6
            d.ellipse((10 + off, 18, S - 10 + off, S - 18), outline=(200, 210, 230, a), width=5)
        d.ellipse((S / 2 - 6, S / 2 - 6, S / 2 + 6, S / 2 + 6), fill=(60, 70, 90, 255))
    return _icon(draw)


def crystals_icon():
    def draw(d, S):
        for x, h, w in ((20, 50, 10), (36, 64, 12), (52, 44, 10)):
            d.polygon([(x - w, S - 4), (x - w, S - h + 10), (x, S - h), (x + w, S - h + 10), (x + w, S - 4)], fill=(170, 220, 250, 255),
                      outline=(60, 110, 150, 255))
            d.line([(x, S - h), (x, S - 4)], fill=(240, 255, 255, 255), width=2)
    return _icon(draw)


def sweat_icon():
    def draw(d, S):
        for x, y, r in ((26, 30, 12), (48, 44, 9)):
            d.polygon([(x, y - r * 2.2), (x - r, y), (x + r, y)], fill=(140, 200, 255, 255))
            d.ellipse((x - r, y - r, x + r, y + r), fill=(140, 200, 255, 255), outline=(40, 90, 150, 255), width=3)
            d.ellipse((x - r * .5, y - r * .6, x - r * .1, y - r * .2), fill=(255, 255, 255, 255))
    return _icon(draw)


def stains_icon():
    def draw(d, S):
        d.polygon([(14, 30), (30, 12), (50, 18), (60, 40), (44, 60), (20, 54)], fill=(110, 50, 30, 255), outline=(50, 20, 10, 255))
        for x, y in ((62, 14), (10, 62), (64, 60)):
            d.ellipse((x - 4, y - 4, x + 4, y + 4), fill=(110, 50, 30, 255))
    return _icon(draw)


def main():
    g.save(veins(), "textures/gui/screen_fx/veins.png")
    g.save(spots(), "textures/gui/screen_fx/spots.png")
    g.save(crystals(), "textures/gui/screen_fx/crystals.png")
    g.save(sweat(), "textures/gui/screen_fx/sweat.png")
    g.save(drop(), "textures/gui/screen_fx/drop.png")
    g.save(stains(), "textures/gui/screen_fx/stains.png")
    g.save(spots_icon(), "textures/mob_effect/spotted_vision.png")
    g.save(veins_icon((170, 80, 230)), "textures/mob_effect/purple_veins.png")
    g.save(veins_icon((210, 40, 50)), "textures/mob_effect/red_veins.png")
    g.save(veins_icon((80, 190, 70)), "textures/mob_effect/green_veins.png")
    g.save(blur_icon(), "textures/mob_effect/blurred_vision.png")
    g.save(crystals_icon(), "textures/mob_effect/crystals.png")
    g.save(sweat_icon(), "textures/mob_effect/sweat.png")
    g.save(stains_icon(), "textures/mob_effect/stains.png")


if __name__ == "__main__":
    main()
