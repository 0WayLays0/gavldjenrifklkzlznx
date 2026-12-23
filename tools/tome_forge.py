#!/usr/bin/env python3
"""The workshop every spellbook of the mod is made in: true shapes, not boxes. A cover cut to any outline and gently domed, a round spine with raised bands, a block of
pages that follows the cover's own shape, and what is laid on it: chased plates with eased edges, rings, stones, horns, wire, straps. Written as OBJ models (NeoForge's
"neoforge:obj") with a texture painted for each book, and looked at from the side to make its icon. The books themselves are in tomes.py. All of it original.

A book's own measures (in sixteenths of a block): X from its spine (0) to its open edge (about 7.4), Y up (0 to 10), Z out of its front cover.
"""
import math
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

import gen_assets as g

T = 256                                    # the texture's size
CX, CY, FACE = 3.85, 5.0, 2.05             # the middle of a cover, how far out it lies
ART = (0, 0, 156, 200)                     # the front cover's art: 19.5 pixels a unit, from (-.2, 10) down
PX = 19.5
CELL = {"A": (160, 0), "Ae": (208, 0), "B": (160, 48), "Be": (208, 48), "gem": (160, 96), "gem2": (208, 96), "glow": (160, 144), "hide": (208, 144)}
SPINE, PAGES, INK, DYES = (0, 204, 156, 256), (160, 194, 204, 250), (246, 246), (208, 194)


def V(*a): return np.array(a, float)
def unit(v): return v / (np.linalg.norm(v) + 1e-9)
def mix(a, b, t): return np.asarray(a, float) * (1 - t) + np.asarray(b, float) * t
def polar(r, a): return V(math.cos(a) * r, math.sin(a) * r)


def area(p): return .5 * sum(a[0] * b[1] - b[0] * a[1] for a, b in zip(p, p[1:] + p[:1]))


def smooth(pts, times=2):
    """Its corners cut round (Chaikin)."""
    for _ in range(times):
        pts = [q for a, b in zip(pts, pts[1:] + pts[:1]) for q in (V(*a) * .75 + V(*b) * .25, V(*a) * .25 + V(*b) * .75)]
    return pts


def inset(p, d):
    n, out = len(p), []
    for i in range(n):
        a, b, c = p[i - 1], p[i], p[(i + 1) % n]
        e, f = unit(b - a), unit(c - b)
        m = unit(V(-e[1], e[0]) + V(-f[1], f[0]))
        k = max(.42, m @ V(-e[1], e[0]))
        out.append(b + m * min(d / k, .42 * min(np.linalg.norm(b - a), np.linalg.norm(c - b)) + d * .35))
    return out


def ears(p):
    """A polygon (counter-clockwise) cut into triangles."""
    idx, out = list(range(len(p))), []
    cross = lambda a, b, c: (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0])
    while len(idx) > 3:
        for k in range(len(idx)):
            i, j, l = idx[k - 1], idx[k], idx[(k + 1) % len(idx)]
            a, b, c = p[i], p[j], p[l]
            if cross(a, b, c) <= 1e-9:
                continue
            if any(cross(a, b, p[m]) > 0 and cross(b, c, p[m]) > 0 and cross(c, a, p[m]) > 0 for m in idx if m not in (i, j, l)):
                continue
            out.append((i, j, l))
            idx.pop(k)
            break
        else:
            idx.pop(0)
    return out + [tuple(idx)]


class Tome:
    def __init__(s, outline, seed=1):
        s.faces, s.k, s.seed = [], 1, seed      # (points, uvs, normals, shines)
        s.shade = Image.new("L", (ART[2], ART[3]), 0)
        s.outline = [V(*p) for p in outline]
        if area(s.outline) < 0:
            s.outline.reverse()

    # ------------------------------------------------------------ where things are
    def z(s, x, y):
        """How far out the cover lies there: a little domed."""
        return FACE + .20 * max(0, 1 - ((x - CX) / 4.1) ** 2) * max(0, 1 - ((y - CY) / 5.4) ** 2)

    def art(s, x, y): return ((x + .2) * PX, (10 - y) * PX)

    def cap(s, cell, n):
        """The place in a round picture of a stuff that is lit as a face looking along n is."""
        x0, y0 = CELL[cell]
        return (x0 + 24 + n[0] * 21.5, y0 + 24 - n[1] * 21.5)

    def add(s, pts, uvs, ns, shines=False):
        pts, ns = [V(*p) for p in pts], [unit(V(*n)) for n in ns]
        if s.k < 0:
            pts, ns = [p * V(1, 1, -1) for p in reversed(pts)], [n * V(1, 1, -1) for n in reversed(ns)]
            uvs = list(reversed(uvs))
        s.faces.append((pts, [(min(T - .1, max(.1, u)), min(T - .1, max(.1, v))) for u, v in uvs], ns, shines))

    def back(s, make):
        """The same on the back cover."""
        s.k = -1
        make()
        s.k = 1

    def held(s, p, over=.13):
        """{p}, brought back in if it stands out of the cover by more than {over}: nothing sticks out of a book."""
        c, d = V(CX, CY), V(*p) - V(CX, CY)
        r = np.linalg.norm(d)
        d = d / (r + 1e-9)
        far = 0
        for a, b in zip(s.outline, s.outline[1:] + s.outline[:1]):
            e, w = b - a, a - c
            det = d[0] * -e[1] + e[0] * d[1]
            if abs(det) > 1e-9:
                t, u = (w[0] * -e[1] + e[0] * w[1]) / det, (d[0] * w[1] - d[1] * w[0]) / det
                if t > 0 and -1e-6 <= u <= 1 + 1e-6:
                    far = max(far, t)
        return c + d * min(r, far + over)

    def shadow(s, poly, k=200):
        if s.k > 0:
            ImageDraw.Draw(s.shade).polygon([s.art(*p[:2]) for p in poly], fill=k)

    # ------------------------------------------------------------ the book
    def body(s, bands=(1.5, 3.8, 6.2, 8.5), cover=.40, wide=.82):
        """Covers, pages, spine."""
        o, mid = s.outline, V(CX, CY)
        n = len(o)
        out2 = [unit(V(*(o[(i + 1) % n] - o[i - 1]))) for i in range(n)]
        out2 = [V(d[1], -d[0]) for d in out2]

        def half():
            rows = [(1.0, FACE - cover, .0), (1.0, FACE - cover * .28, .0), (.965, None, .0), (.80, None, 0), (.45, None, 0), (0, None, 0)]
            pts = []
            for q, z, _ in rows:
                pts.append([np.append(mid + (p - mid) * q, z if z is not None else s.z(*(mid + (p - mid) * q))) for p in o])
            for i in range(n):
                j = (i + 1) % n
                a, b = np.append(out2[i], 0), np.append(out2[j], 0)
                s.add((pts[0][i], pts[0][j], pts[1][j], pts[1][i]), [s.cap("hide", x) for x in (a, b, b, a)], (a, b, b, a))
                a2, b2 = a * .7 + V(0, 0, .7), b * .7 + V(0, 0, .7)
                s.add((pts[1][i], pts[1][j], pts[2][j], pts[2][i]), [s.art(*p[:2]) for p in (pts[1][i], pts[1][j], pts[2][j], pts[2][i])], (a2, b2, b2, a2))
                for r in range(2, 5):
                    f = (pts[r][i], pts[r][j], pts[r + 1][j], pts[r + 1][i])
                    s.add(f, [s.art(*p[:2]) for p in f], [V((p[0] - CX) * .035, (p[1] - CY) * .022, 1) for p in f])
                # Inside
                s.add((pts[0][j], pts[0][i], np.append(mid + (o[i] - mid) * .86, FACE - cover), np.append(mid + (o[j] - mid) * .86, FACE - cover)), [s.cap("hide", V(0, 0, -1))] * 4, [V(0, 0, -1)] * 4)
        half()
        s.back(half)
        # The pages: the same shape a little smaller, drawn in along their middle
        x0, y0, x1, y1 = PAGES
        length = 0
        zs = [-(FACE - cover), -.55 * (FACE - cover), 0, .55 * (FACE - cover), FACE - cover]
        size = [.93, .905, .895, .905, .93]
        for i in range(n):
            j = (i + 1) % n
            step = np.linalg.norm(o[j] - o[i]) * 2.2
            u0, u1 = (x0 + 2 + abs((q + 38) % 76 - 38) for q in (length, length + step))
            length += step
            for r in range(4):
                p = [np.append(mid + (o[q] - mid) * size[w], zs[w]) for q, w in ((i, r), (j, r), (j, r + 1), (i, r + 1))]
                v0, v1 = y0 + 1 + (y1 - y0 - 2) * r / 4, y0 + 1 + (y1 - y0 - 2) * (r + 1) / 4
                a, b = np.append(out2[i], 0), np.append(out2[j], 0)
                s.add(p, ((u0, v0), (u1, v0), (u1, v1), (u0, v1)), (a, b, b, a))
        # The spine: round, its bands standing out of it
        ys = [min(p[1] for p in o if p[0] < 1.2), max(p[1] for p in o if p[0] < 1.2)]
        rows = [(ys[0] - .02, .92), (ys[0] + .22, 1.05), (ys[0] + .55, 1.0)]
        for b in bands:
            if ys[0] + .8 < b < ys[1] - .8:
                rows += [(b - .30, 1.0), (b - .20, 1.13), (b, 1.17), (b + .20, 1.13), (b + .30, 1.0)]
        rows += [(ys[1] - .55, 1.0), (ys[1] - .22, 1.05), (ys[1] + .02, .92)]
        sx0, sy0, sx1, sy1 = SPINE
        arc = [math.pi / 2 + math.pi * q / 10 for q in range(11)]
        ring = lambda y, q: [V(.62 + math.cos(a) * wide * q, y, math.sin(a) * (FACE - .04) * (.985 if q < 1.1 else 1.01)) for a in arc]
        for (ya, qa), (yb, qb) in zip(rows, rows[1:]):
            A, B = ring(ya, qa), ring(yb, qb)
            lean = -(qb - qa) * wide / max(.05, yb - ya) * .8
            for i in range(10):
                na, nb = (V(math.cos(arc[w]) * 2.2, lean * 1.2, math.sin(arc[w])) for w in (i, i + 1))
                uv = lambda y, w: (sx0 + 3 + (y - ys[0]) / (ys[1] - ys[0]) * (sx1 - sx0 - 6), sy0 + 2 + (sy1 - sy0 - 4) * w / 10)
                s.add((A[i + 1], A[i], B[i], B[i + 1]), (uv(ya, i + 1), uv(ya, i), uv(yb, i), uv(yb, i + 1)), (nb, na, na, nb))
        for (y, q), up in ((rows[0], -1), (rows[-1], 1)):
            R = ring(y, q)
            for i in range(0, 10, 2):
                f = [V(1.1, y, 0), R[i], R[i + 1], R[i + 2]]
                f = f if np.cross(f[1] - f[0], f[2] - f[0])[1] * up > 0 else f[::-1]
                s.add(f, [s.cap("hide", V(0, up, 0))] * 4, [V(0, up, 0)] * 4)
            # The headband: silk sewn over the ends of the pages, in the colour of its stone
            w = FACE - cover
            for k in range(6):
                za, zb = -w + 2 * w * k / 6, -w + 2 * w * (k + 1) / 6
                f = [V(.35, y - .06 * up, za), V(.35, y - .06 * up, zb), V(1.75, y - .52 * up, zb), V(1.75, y - .52 * up, za)]
                f = f if np.cross(f[1] - f[0], f[2] - f[0])[1] * up > 0 else f[::-1]
                s.add(f, [s.cap("gem" if k % 2 else "A", V(.1, .5, .6))] * 4, [V(.2, up, 0)] * 4)

    # ------------------------------------------------------------ what is laid on it
    def plate(s, poly, h=.30, bevel=.16, lift=0, m="A", top=None, shines=False, flat=None):
        """A plate cut to {poly}, eased along its edges, standing {h} out of the cover; its top engraved ({top}: another stuff for it)."""
        p = [V(*q) for q in poly]
        if area(p) < 0:
            p.reverse()
        s.shadow(p)
        n, inner = len(p), inset(p, bevel)
        base = (lambda x, y: flat) if flat is not None else (lambda x, y: s.z(x, y) + lift)
        out = [unit(V(p[(i + 1) % n][1] - p[i][1], -(p[(i + 1) % n][0] - p[i][0]))) for i in range(n)]
        lo = [min(q[k] for q in p) for k in (0, 1)]
        span = max(max(q[k] for q in p) - lo[k] for k in (0, 1))
        sc = min(PX * .9, 44 / span)
        ex, ey = CELL[top or m + "e"] if (top or m) in ("A", "B", "Ae", "Be") or top in CELL else CELL[m]
        for i in range(n):
            j, e = (i + 1) % n, np.append(out[i], 0)
            a, b, c, d = np.append(p[i], base(*p[i]) - .14), np.append(p[j], base(*p[j]) - .14), np.append(p[j], base(*p[j]) + h * .42), np.append(p[i], base(*p[i]) + h * .42)
            if shines:
                s.add((a, b, c, d), [s.cap("glow", e * .9)] * 4, [e] * 4, True)
            else:
                s.add((a, b, c, d), (INK, INK, s.cap(m, e * .95), s.cap(m, e * .95)), [e] * 4)
            f = unit(e + V(0, 0, .85))
            c2, d2 = np.append(inner[j], base(*inner[j]) + h), np.append(inner[i], base(*inner[i]) + h)
            s.add((d, c, c2, d2), [s.cap("glow" if shines else m, f)] * 4, [f] * 4, shines)
        for t in ears(inner):
            q = [inner[i] for i in t]
            q = q + [q[-1]] if len(q) == 3 else q
            f = [np.append(x, base(*x) + h) for x in q]
            uv = [s.cap("glow", (x - np.mean(p, 0)) / span * .8) for x in q] if shines else [(ex + 2 + (x[0] - lo[0]) * sc, ey + 2 + (lo[1] + span - x[1]) * sc) for x in q]
            s.add(f, uv, [V(0, 0, 1)] * 4, shines)

    def ring(s, c, r, w=.18, h=.24, m="A", segs=28, lift=0, a0=0, a1=math.tau, sy=1.0, shines=False):
        """A round moulding."""
        prof = [(-w, -.10), (-w * .86, h * .55), (-w * .35, h), (w * .35, h), (w * .86, h * .55), (w, -.10)]
        c = V(*c)
        s.shadow([c + polar(r + w, a) * V(1, sy) for a in np.linspace(a0, a1, 40)] + [c + polar(max(.01, r - w), a) * V(1, sy) for a in np.linspace(a1, a0, 40)], 170)
        for i in range(segs):
            a, b = a0 + (a1 - a0) * i / segs, a0 + (a1 - a0) * (i + 1) / segs
            for (r0, h0), (r1, h1) in zip(prof, prof[1:]):
                f, ns = [], []
                for ang, rr, hh in ((a, r0, h0), (a, r1, h1), (b, r1, h1), (b, r0, h0)):
                    q = c + polar(r + rr, ang) * V(1, sy)
                    f.append(np.append(q, s.z(*q) + lift + hh))
                    t = rr / w
                    ns.append(V(math.cos(ang) * t, math.sin(ang) * t, .25 + 1 - t * t))
                s.add(f, [s.cap("glow" if shines else m, unit(x)) for x in ns], ns, shines)

    def dome(s, c, rx, ry=None, h=.4, m="gem", rows=4, segs=16, lift=0, shines=False, turn=0):
        """A polished stone, a stud, an eyeball."""
        ry, c = ry or rx, V(*c)
        R = np.array([[math.cos(turn), -math.sin(turn)], [math.sin(turn), math.cos(turn)]])
        at = lambda a, t: c + R @ (polar(math.cos(t), a) * V(rx, ry))
        s.shadow([at(a, 0) for a in np.linspace(0, math.tau, 24)], 150)
        z = s.z(*c) + lift - .06
        for r in range(rows):
            t0, t1 = math.pi / 2 * r / rows, math.pi / 2 * (r + 1) / rows
            for i in range(segs):
                a, b = math.tau * i / segs, math.tau * (i + 1) / segs
                f, ns = [], []
                for ang, t in ((a, t0), (b, t0), (b, t1), (a, t1)):
                    f.append(np.append(at(ang, t), z + math.sin(t) * h))
                    e = R @ polar(math.cos(t), ang)
                    ns.append(V(e[0], e[1], math.sin(t) + .02))
                s.add(f, [s.cap("glow" if shines else m, unit(x) * .98) for x in ns], ns, shines)

    def gem(s, c, r, h=.45, n=8, m="gem", lift=0, table=.55, turn=0, sy=1.0, shines=False):
        """A cut stone: a table, a crown of facets."""
        c = V(*c)
        z = s.z(*c) + lift - .04
        rim = [c + polar(r, turn + math.tau * i / n) * V(1, sy) for i in range(n)]
        mid = [c + polar(r * .86, turn + math.tau * (i + .5) / n) * V(1, sy) for i in range(n)]
        top = [c + polar(r * table, turn + math.tau * i / n) * V(1, sy) for i in range(n)]
        s.shadow(rim, 170)
        P = lambda q, hh: np.append(q, z + hh)

        def flat(*f):
            nn = unit(np.cross(f[1] - f[0], f[2] - f[0]))
            f = list(f) + [f[-1]] if len(f) == 3 else list(f)
            s.add(f, [s.cap("glow" if shines else m, nn * .97)] * 4, [nn] * 4, shines)
        for i in range(n):
            j = (i + 1) % n
            flat(P(rim[i], 0), P(rim[j], 0), P(mid[i], h * .55))
            flat(P(rim[j], 0), P(mid[j], h * .55), P(top[j], h), P(mid[i], h * .55))
            flat(P(mid[i], h * .55), P(top[j], h), P(top[i], h))
        for i in range(1, n - 1, 2):
            f = [P(top[0], h), P(top[i], h), P(top[i + 1], h), P(top[(i + 2) % n], h)]
            s.add(f, [s.cap("glow" if shines else m, V(.12, .2, 1))] * 4, [V(0, 0, 1)] * 4, shines)

    def tube(s, pts, r, m="A", sides=7, on=True, shines=False, flat=1.0):
        """Wire, a vine, a horn: through {pts} (x, y, how far out of the cover), {r}: how thick at each (or all along)."""
        P = [V(q[0], q[1], (s.z(q[0], q[1]) if on else 0) + q[2]) for q in pts]
        n = len(P)
        r = [r] * n if np.isscalar(r) else [np.interp(i / (n - 1), np.linspace(0, 1, len(r)), r) for i in range(n)]
        for a, b in zip(P, P[1:]):
            d = unit(b - a)
            s.shadow([a[:2] + V(-d[1], d[0]) * r[0], b[:2] + V(-d[1], d[0]) * r[0], b[:2] - V(-d[1], d[0]) * r[0], a[:2] - V(-d[1], d[0]) * r[0]], 130)
        rings = []
        up = V(0, 0, 1)
        for i in range(n):
            d = unit(P[min(n - 1, i + 1)] - P[max(0, i - 1)])
            u = np.cross(d, up)
            u = unit(u if np.linalg.norm(u) > .05 else V(1, 0, 0))
            w = np.cross(u, d)
            rings.append([(P[i] + (u * math.cos(a) + w * math.sin(a) * flat) * r[i], u * math.cos(a) + w * math.sin(a)) for a in [math.tau * k / sides for k in range(sides)]])
        for A, B in zip(rings, rings[1:]):
            for k in range(sides):
                q = (k + 1) % sides
                f = (A[k], A[q], B[q], B[k])
                e = np.cross(f[1][0] - f[0][0], f[3][0] - f[0][0])
                f = f if e @ f[0][1] >= 0 else tuple(reversed(f))
                s.add([x[0] for x in f], [s.cap("glow" if shines else m, x[1]) for x in f], [x[1] for x in f], shines)
        for R, d in ((rings[0], P[0] - P[1]), (rings[-1], P[-1] - P[-2])):
            nn = unit(d)
            for k in range(1, sides - 1, 2):
                f = [R[0][0], R[k][0], R[k + 1][0], R[(k + 2) % sides][0]]
                f = f if np.cross(f[1] - f[0], f[2] - f[0]) @ nn >= 0 else f[::-1]
                s.add(f, [s.cap("glow" if shines else m, nn)] * 4, [nn] * 4, shines)

    def strap(s, y, w=.55, m="B", x0=4.6, buckle="A", lean=0):
        """A band of leather from the back, round the open edge, onto the front, where it is held."""
        edge = max(p[0] for p in s.outline if abs(p[1] - y) < 1.0)
        path = [(x0 + .6, -s.z(x0, y) - .10), (edge - .5, -FACE - .12), (edge + .12, -FACE + .10), (edge + .26, -1.0), (edge + .28, 0), (edge + .26, 1.0), (edge + .12, FACE - .10), (edge - .5, FACE + .12), (x0, s.z(x0, y) + .14)]
        k, s.k = s.k, 1
        s.shadow([(x0, y - w), (edge, y - w), (edge, y + w), (x0, y + w)], 170)
        for i, ((xa, za), (xb, zb)) in enumerate(zip(path, path[1:])):
            d = unit(V(xb - xa, zb - za))
            nn = V(d[1], 0, -d[0])
            nn = nn if nn @ V((xa + xb) / 2 - 4, 0, (za + zb) / 2) > 0 else -nn
            for lo, hi, th in ((-w / 2, w / 2, .10),):
                a, b, c, e = V(xa, y + lo, za) + nn * th, V(xb, y + lo, zb) + nn * th, V(xb, y + hi, zb) + nn * th, V(xa, y + hi, za) + nn * th
                f = [a, b, c, e]
                f = f if np.cross(b - a, c - a) @ nn > 0 else f[::-1]
                s.add(f, [s.cap(m, unit(nn + V(0, (q[1] - y) / w * .9, 0))) for q in f], [nn] * 4)
                for yy, up in ((lo, -1), (hi, 1)):
                    g_ = [V(xa, y + yy, za) - nn * .06, V(xb, y + yy, zb) - nn * .06, V(xb, y + yy, zb) + nn * th, V(xa, y + yy, za) + nn * th]
                    g_ = g_ if np.cross(g_[1] - g_[0], g_[2] - g_[0]) @ V(0, up, 0) > 0 else g_[::-1]
                    s.add(g_, [s.cap(m, V(0, up * .95, 0))] * 4, [V(0, up, 0)] * 4)
        s.k = k
        if buckle:
            s.plate([(x0 - .42, y), (x0 - .1, y + w * .78), (x0 + .55, y + w * .78), (x0 + .55, y - w * .78), (x0 - .1, y - w * .78)], .34, .13, .10, buckle)
            s.dome((x0 + .16, y), .17, h=.16, m=buckle, rows=2, segs=8, lift=.42)

    # ------------------------------------------------------------ patterns of plates
    def about(s, c, n, poly, h=.3, bevel=.13, lift=0, m="A", phase=0.0, **kw):
        """{n} plates round c, each cut to {poly} (out from the middle, across)."""
        for i in range(n):
            a = phase + math.tau * i / n
            e, f = polar(1, a), polar(1, a + math.pi / 2)
            s.plate([V(*c) + e * x + f * y for x, y in poly], h, bevel, lift, m, **kw)

    def corner(s, half, at, h=.34, bevel=.17, m="A", size=1.0, **kw):
        """A corner piece on each of {at} (x, y, which way in along X, along Y): cut to {half} and its mirror image, on both covers."""
        for x, y, dx, dy in at:
            pts = [V(a, b) for a, b in half] + [V(b, a) for a, b in reversed(half) if abs(a - b) > 1e-6]
            poly = [s.held(V(x + a * dx * size, y + b * dy * size)) for a, b in pts]
            s.plate(poly, h, bevel, 0, m, **kw)
            s.back(lambda: s.plate(poly, h, bevel, 0, m, **kw))


# ================================================================ paint

def lerp3(ramp, t):
    t = np.clip(t, 0, 1) * (len(ramp) - 1)
    i = np.minimum(t.astype(int), len(ramp) - 2)
    r = np.asarray(ramp, float)
    f = (t - i)[..., None]
    return r[i] * (1 - f) + r[i + 1] * f


def fbm(w, h, n, seed, octs=4):
    rng, out, amp = np.random.default_rng(seed), np.zeros((h, w)), 1.0
    tot = 0
    for o in range(octs):
        k = n * 2 ** o
        q = Image.fromarray((rng.random((max(2, int(k * h / w)) + 1, k + 1)) * 255).astype(np.uint8))
        out += np.asarray(q.resize((w, h), Image.BICUBIC), float) / 255 * amp
        tot += amp
        amp *= .55
    return out / tot


def ball(ramp, kind):
    """48 x 48: a ball of that stuff, as it is lit."""
    ys, xs = np.mgrid[0:48, 0:48]
    nx, ny = (xs - 23.5) / 21.5, -(ys - 23.5) / 21.5
    r = np.hypot(nx, ny)
    k = np.minimum(1, r)
    nx, ny = np.where(r > 1, nx / r, nx), np.where(r > 1, ny / r, ny)
    nz = np.sqrt(np.clip(1 - k * k, 0, 1))
    d = np.clip(nx * -.42 + ny * .66 + nz * .62, -1, 1)
    if kind == "metal":
        t = .46 + .46 * d + .10 * np.sin(ny * 6.5 + nx * 2.2) * (1 - nz * .6)
        spec = np.clip(nx * -.30 + ny * .56 + nz * .77, 0, 1) ** 26
        rim = np.clip(nx * .62 - ny * .62, 0, 1) ** 3 * .30
        rgb = lerp3(ramp, t + rim * .5) + np.array([255, 250, 236.]) * (spec * .75)[..., None]
    elif kind == "gem":
        t = .20 + .25 * np.clip(d, 0, 1) + .75 * np.clip(nx * .45 - ny * .60 + .15, 0, 1) ** 1.4
        spec = np.clip(1 - np.hypot(nx + .34, ny - .42) / .24, 0, 1) ** .8 + .45 * np.clip(1 - np.hypot(nx - .30, ny + .46) / .16, 0, 1)
        rgb = lerp3(ramp, t) + 235 * np.clip(spec, 0, 1)[..., None]
    elif kind == "glow":
        rgb = lerp3(ramp, 1 - k * .75)
    else:
        t = .40 + .44 * d + .06 * np.sin(nx * 9) * np.cos(ny * 9)
        rgb = lerp3(ramp, t) + 40 * (np.clip(nx * -.35 + ny * .6 + nz * .7, 0, 1) ** 10)[..., None]
    return np.clip(rgb, 0, 255)


def _curls(d, S, w=.05):
    for ox in range(3):
        for oy in range(3):
            for x, y, r, t, way in ((.25, .25, .24, .4, 1), (.75, .25, .24, 2.7, -1), (.25, .75, .24, -2.7, -1), (.75, .75, .24, -.4, 1), (.5, .5, .12, 1.6, 1), (0, 0, .12, -1.6, 1)):
                pts = [((ox + x + math.cos(t + way * q * 5.2) * r * (1 - q) ** .8) * S, (oy + y + math.sin(t + way * q * 5.2) * r * (1 - q) ** .8) * S) for q in np.linspace(0, .92, 26)]
                d.line(pts, fill=255, width=max(1, int(w * S)), joint="curve")


def engraved(ramp, style, seed):
    """48 x 48: the flat of a plate of that stuff."""
    n = fbm(48, 48, 5, seed)
    t = .50 + .22 * (n - .5)
    if style == "curls":
        S = 144
        big = Image.new("L", (S * 3, S * 3), 0)
        _curls(ImageDraw.Draw(big), S)
        m = np.asarray(big.crop((S, S, 2 * S, 2 * S)).filter(ImageFilter.GaussianBlur(2)).resize((48, 48), Image.LANCZOS), float) / 255
        t += .34 * m + .55 * (m - np.roll(np.roll(m, 1, 0), 1, 1))
    elif style == "hammered":
        q = fbm(48, 48, 9, seed + 1, 2)
        t += 1.5 * (q - np.roll(np.roll(q, 1, 0), 1, 1))
    elif style == "stone":
        q = fbm(48, 48, 8, seed + 2, 4)
        t += .9 * (q - .5) - .5 * (np.abs(fbm(48, 48, 4, seed + 3, 3) - .5) < .02)
    elif style == "bone":
        ys, xs = np.mgrid[0:48, 0:48] / 48
        t += .16 * np.sin(xs * 9 + 5 * fbm(48, 48, 3, seed + 4)) - .42 * (np.abs(fbm(48, 48, 4, seed + 5, 3) - .5) < .014) - .3 * (fbm(48, 48, 14, seed + 6, 1) > .84)
    elif style == "grain":
        ys, xs = np.mgrid[0:48, 0:48] / 48
        q = np.sin((ys + .16 * fbm(48, 48, 3, seed + 7)) * 70)
        t += .15 * q - .25 * (fbm(48, 48, 5, seed + 8, 2) > .72)
    elif style == "ice":
        a = fbm(48, 48, 4, seed + 9, 3)
        t += .30 * (np.abs(a - .5) < .03) + .2 * (a - .5)
    elif style == "patina":
        q = np.clip((fbm(48, 48, 5, seed + 10) - .46) * 6, 0, 1)
        return np.clip(lerp3(ramp, t) * (1 - q[..., None]) + np.array([88, 168, 142.]) * (.8 + .5 * n[..., None]) * q[..., None], 0, 255)
    return np.clip(lerp3(ramp, t), 0, 255)


def paint(s, spec):
    """The book's texture. spec: hide, metal, second, gem, gem2, glow (ramps from dark to light), and how each is worked."""
    rng = np.random.default_rng(s.seed)
    im = np.zeros((T, T, 3))
    w, h = ART[2], ART[3]
    # The cover: its hide, darker toward its edges, worn where hands hold it
    n, fine = fbm(w, h, 5, s.seed), fbm(w, h, 46, s.seed + 1, 2)
    big = 3
    sil = Image.new("L", (w * big, h * big), 0)
    ImageDraw.Draw(sil).polygon([tuple(np.array(s.art(*p)) * big) for p in s.outline], fill=255)
    sil = sil.resize((w, h), Image.LANCZOS)
    deep = np.asarray(sil.filter(ImageFilter.GaussianBlur(13)), float) / 255
    t = .20 + .42 * np.clip((deep - .45) / .55, 0, 1) + .34 * (n - .5) + .24 * (fine - .5)
    if spec.get("work"):
        t = t + spec["work"](w, h, s.seed)
    art = lerp3(spec["hide"], t)
    # Its border, tooled: two lines that follow its shape
    lines = Image.new("L", (w * big, h * big), 0)
    d = ImageDraw.Draw(lines)
    mid = V(CX, CY)
    for q, wd in ((.885, 5), (.845, 2)):
        p = [tuple(np.array(s.art(*(mid + (x - mid) * q))) * big) for x in s.outline]
        d.line(p + p[:2], fill=255, width=wd, joint="curve")
    if spec.get("draw"):
        spec["draw"](d, lambda x, y: tuple(np.array(s.art(x, y)) * big), PX * big, rng)
    m = np.asarray(lines.filter(ImageFilter.GaussianBlur(.8)).resize((w, h), Image.LANCZOS), float) / 255
    relief = m - np.roll(np.roll(m, 1, 0), 1, 1)
    inlay = np.asarray(spec.get("inlay", spec["metal"][len(spec["metal"]) // 2 + 1]), float)
    k = (m * spec.get("tooled", .55))[..., None]
    art = art * (1 - k) + inlay * k + 60 * relief[..., None]
    # What stands on it throws its shadow
    sh = np.asarray(s.shade.filter(ImageFilter.GaussianBlur(4)), float) / 255
    sh = np.maximum(sh, np.roll(np.roll(sh, 4, 0), 3, 1))
    art *= (1 - .62 * sh)[..., None]
    if spec.get("lights"):
        lit = Image.new("L", (w * big, h * big), 0)
        spec["lights"](ImageDraw.Draw(lit), lambda x, y: tuple(np.array(s.art(x, y)) * big), PX * big, rng)
        a = np.asarray(lit.resize((w, h), Image.LANCZOS), float) / 255
        b = np.asarray(lit.filter(ImageFilter.GaussianBlur(9)).resize((w, h), Image.LANCZOS), float) / 255
        art += np.asarray(spec["glow"][-2], float) * np.clip(b * .8, 0, 1)[..., None]
        art = art * (1 - a[..., None]) + np.asarray(spec["glow"][-1], float) * a[..., None]
    im[0:h, 0:w] = art
    # Its spine: the same hide, lines of metal beside its bands, a mark between them
    x0, y0, x1, y1 = SPINE
    sw, sh_ = x1 - x0, y1 - y0
    v = np.abs(np.linspace(-1, 1, sh_))[:, None]
    q = lerp3(spec["hide"], .52 - .30 * v ** 2 + .30 * (fbm(sw, sh_, 9, s.seed + 5) - .5) + .2 * (fbm(sw, sh_, 40, s.seed + 6, 1) - .5))
    line = Image.new("L", (sw * 2, sh_ * 2), 0)
    d = ImageDraw.Draw(line)
    for b in spec.get("bands", (1.5, 3.8, 6.2, 8.5)):
        for e in (-.42, .42):
            X = (3 + (b + e - .2) / 9.6 * (sw - 6)) * 2
            d.line((X, 0, X, sh_ * 2), fill=230, width=2)
    for b in (2.65, 5.0, 7.35):
        X, Y = (3 + (b - .2) / 9.6 * (sw - 6)) * 2, sh_
        d.polygon([(X - 9, Y), (X, Y - 13), (X + 9, Y), (X, Y + 13)], outline=230)
        d.polygon([(X - 4, Y), (X, Y - 6), (X + 4, Y), (X, Y + 6)], fill=230)
    m = (np.asarray(line.resize((sw, sh_), Image.LANCZOS), float) / 255 * .75)[..., None]
    im[y0:y1, x0:x1] = q * (1 - m) + inlay * m
    # Its pages: a hundred edges, some darker, stained toward the covers
    x0, y0, x1, y1 = PAGES
    ph, pw = y1 - y0, x1 - x0
    row = np.random.default_rng(s.seed + 7).random(ph)
    row = .62 + .28 * row + .10 * np.sin(np.arange(ph) * 1.9)
    pg = np.repeat(row[:, None], pw, 1) + .20 * (fbm(pw, ph, 6, s.seed + 8) - .5) - .22 * np.abs(np.linspace(-1, 1, ph))[:, None] ** 4
    im[y0:y1, x0:x1] = lerp3(spec.get("pages", ((92, 70, 44), (168, 142, 98), (222, 204, 162), (244, 234, 206))), pg)
    for cell, ramp, kind, style in (("A", "metal", "metal", "worked"), ("B", "second", spec.get("second_is", "metal"), "worked2")):
        x, y = CELL[cell]
        im[y:y + 48, x:x + 48] = ball(spec.get(ramp, spec["metal"]), kind)
        x, y = CELL[cell + "e"]
        im[y:y + 48, x:x + 48] = engraved(spec.get(ramp, spec["metal"]), spec.get(style, "curls"), s.seed + (11 if cell == "A" else 12))
    for cell, ramp in (("gem", "gem"), ("gem2", "gem2")):
        x, y = CELL[cell]
        im[y:y + 48, x:x + 48] = ball(spec.get(ramp, spec["gem"]), "gem")
    x, y = CELL["glow"]
    im[y:y + 48, x:x + 48] = ball(spec.get("glow", spec["gem"]), "glow")
    x, y = CELL["hide"]
    im[y:y + 48, x:x + 48] = ball(spec["hide"], "hide")
    im[INK[1] - 5:INK[1] + 6, INK[0] - 5:INK[0] + 6] = np.asarray(spec["metal"][0], float) * .45
    out = Image.fromarray(np.clip(im, 0, 255).astype(np.uint8), "RGB").convert("RGBA")
    return out


# ================================================================ written, and looked at

# As Iron's own books stand: on their open edge, the front cover to the west, its top to the south
def to_model(p): return V(8 - p[2], 7.65 - p[0], 3 + p[1]) / 16
def to_way(n): return V(-n[2], -n[0], n[1])


DISPLAY = {
    "thirdperson_righthand": {"rotation": [90, 180, 0], "translation": [0, -2, 2], "scale": [.7, .7, .7]}, "thirdperson_lefthand": {"rotation": [90, 180, 0], "translation": [0, -2, 2], "scale": [.7, .7, .7]},
    "firstperson_righthand": {"rotation": [-137, 10, 90], "translation": [-4.25, 2, -3.75], "scale": [.85, .85, .85]}, "firstperson_lefthand": {"rotation": [-137, 10, -90], "translation": [4.25, 2, -3.25], "scale": [.85, .85, .85]},
    "ground": {"rotation": [-89, 0, 0], "translation": [0, 0, -4], "scale": [.7, .7, .7]}, "head": {"rotation": [0, 0, -90], "translation": [4, 8.5, 0]}}


def write(s, name, texture):
    vs, ts, ns, out = {}, {}, {}, {False: [], True: []}

    def of(d, v, fine=4):
        return d.setdefault(tuple(round(float(x), fine) + 0.0 for x in v), len(d) + 1)
    for pts, uvs, nrm, shines in s.faces:
        out[shines].append("f " + " ".join(f"{of(vs, to_model(p))}/{of(ts, (u / T, v / T), 3)}/{of(ns, to_way(n), 2)}" for p, (u, v), n in zip(pts, uvs, nrm)))
    num = lambda v: " ".join(f"{x:.4f}".rstrip("0").rstrip(".") for x in v)
    body = [f"# {name}: written by tools/tomes.py", f"mtllib {name}.mtl"] + ["v " + num(v) for v in vs] + ["vt " + num(v) for v in ts] + ["vn " + num(v) for v in ns]
    for shines, mat in ((False, "book"), (True, "shining")):
        if out[shines]:
            body += [f"o {mat}", f"usemtl {mat}"] + out[shines]
    base = os.path.join(g.ROOT, "models/item/tome")
    os.makedirs(base, exist_ok=True)
    with open(os.path.join(base, name + ".obj"), "w") as f:
        f.write("\n".join(body) + "\n")
    with open(os.path.join(base, name + ".mtl"), "w") as f:
        f.write("newmtl book\nKa 0 0 0\nKd 1 1 1\nmap_Kd #book\n\nnewmtl shining\nKa 1 1 1\nKd 1 1 1\nmap_Kd #book\n")
    g.save(texture, f"textures/item/{name}_3d.png")
    old = os.path.join(g.ROOT, f"textures/item/{name}_3d.png.mcmeta")
    if os.path.exists(old):
        os.remove(old)
    tex = f"arcanes_oublies:item/{name}_3d"
    g.write_json(f"models/item/{name}_3d.json", {"loader": "neoforge:obj", "model": f"arcanes_oublies:models/item/tome/{name}.obj", "automatic_culling": False, "shade_quads": True, "flip_v": False,
                                                 "emissive_ambient": True, "textures": {"book": tex, "particle": tex}, "display": DISPLAY})


def look(s, texture, yaw=-.52, pitch=.34, roll=0.0, size=256, zoom=None, back=False, light=(-.35, .75, .62)):
    """The book as seen from the side (an RGBA picture), {size} across."""
    tex = np.asarray(texture.convert("RGB"), float)
    P = np.array([f[0] for f in s.faces]) - V(CX - .1, CY, 0)
    U = np.array([f[1] for f in s.faces])
    M = np.array([f[2] for f in s.faces])
    G = np.array([f[3] for f in s.faces])
    if back:
        yaw += math.pi
    cy, sy, cp, sp, cr, sr = math.cos(yaw), math.sin(yaw), math.cos(pitch), math.sin(pitch), math.cos(roll), math.sin(roll)
    R = np.array([[cr, -sr, 0], [sr, cr, 0], [0, 0, 1]]) @ np.array([[1, 0, 0], [0, cp, -sp], [0, sp, cp]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    P, M = P @ R.T, M @ R.T
    zoom = zoom or size * .94 / max(np.ptp(P[..., 0]), np.ptp(P[..., 1]))
    c = (P.reshape(-1, 3)[:, :2].max(0) + P.reshape(-1, 3)[:, :2].min(0)) / 2
    X, Y = size / 2 + (P[..., 0] - c[0]) * zoom, size / 2 - (P[..., 1] - c[1]) * zoom
    img, depth, alpha = np.zeros((size, size, 3)), np.full((size, size), -1e9), np.zeros((size, size), bool)
    L1, L2 = unit(V(*light)), unit(V(.6, .35, .55))
    lit = np.clip(M @ L1, 0, 1) * .62 + np.clip(M @ L2, 0, 1) * .26 + .36
    for f in range(len(P)):
        for a, b, d in ((0, 1, 2), (0, 2, 3)):
            x, y = X[f, [a, b, d]], Y[f, [a, b, d]]
            ar = (x[1] - x[0]) * (y[2] - y[0]) - (x[2] - x[0]) * (y[1] - y[0])
            if ar >= -1e-9:
                continue
            i0, i1, j0, j1 = max(0, int(y.min())), min(size - 1, int(y.max()) + 1), max(0, int(x.min())), min(size - 1, int(x.max()) + 1)
            if i1 < i0 or j1 < j0:
                continue
            q, p = np.mgrid[i0:i1 + 1, j0:j1 + 1]
            q, p = q + .5, p + .5
            w1 = ((p - x[0]) * (y[2] - y[0]) - (x[2] - x[0]) * (q - y[0])) / ar
            w2 = ((x[1] - x[0]) * (q - y[0]) - (p - x[0]) * (y[1] - y[0])) / ar
            w0 = 1 - w1 - w2
            on = (w0 >= -1e-6) & (w1 >= -1e-6) & (w2 >= -1e-6)
            if not on.any():
                continue
            z = w0 * P[f, a, 2] + w1 * P[f, b, 2] + w2 * P[f, d, 2]
            on &= z > depth[i0:i1 + 1, j0:j1 + 1]
            if not on.any():
                continue
            u = np.clip(w0 * U[f, a, 0] + w1 * U[f, b, 0] + w2 * U[f, d, 0], 0, T - 1)[on].astype(int)
            v = np.clip(w0 * U[f, a, 1] + w1 * U[f, b, 1] + w2 * U[f, d, 1], 0, T - 1)[on].astype(int)
            k = 1.0 if G[f] else (w0 * lit[f, a] + w1 * lit[f, b] + w2 * lit[f, d])[on][:, None]
            img[i0:i1 + 1, j0:j1 + 1][on] = tex[v, u] * k
            depth[i0:i1 + 1, j0:j1 + 1][on] = z[on]
            alpha[i0:i1 + 1, j0:j1 + 1][on] = True
    return Image.fromarray(np.dstack([np.clip(img, 0, 255), alpha * 255.]).astype(np.uint8), "RGBA")


def icon(s, texture, size=32):
    """Its icon: the book itself, seen from a little above, a thin dark line round it."""
    k = 8
    im = look(s, texture, -.42, .30, -.10, (size - 2) * k)
    a = np.asarray(im, float)
    pre = a.copy()
    pre[..., :3] *= a[..., 3:] / 255
    small = np.asarray(Image.fromarray(pre.astype(np.uint8), "RGBA").resize((size - 2, size - 2), Image.BOX), float)
    al = small[..., 3:] / 255
    rgb = np.where(al > 0, small[..., :3] / np.maximum(al, 1e-3), 0)
    grey = rgb.mean(-1, keepdims=True)
    rgb = np.clip((grey + (rgb - grey) * 1.16 - 118) * 1.14 + 128, 0, 255)
    on = np.zeros((size, size), bool)
    on[1:-1, 1:-1] = al[..., 0] > .42
    out = np.zeros((size, size, 4))
    out[1:-1, 1:-1, :3] = rgb
    out[..., 3] = on * 255
    near = np.zeros_like(on)
    near[1:] |= on[:-1]
    near[:-1] |= on[1:]
    near[:, 1:] |= on[:, :-1]
    near[:, :-1] |= on[:, 1:]
    edge = near & ~on
    out[edge] = (*(np.asarray(texture.convert("RGB"), float)[60:140, 40:110].mean((0, 1)) * .22), 255)
    return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), "RGBA")
