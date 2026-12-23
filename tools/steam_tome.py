"""The tome Gearwright's Harness holds open before its bearer: four openings, written and drawn (original text). Each is a picture of two
leaves, the lower 32 rows being the edges of the leaves beneath; run by steam_assets.py."""
import math

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

W, H, EDGE = 1024, 608, 32
K = 2
FONTS = "/usr/share/fonts/truetype/crosextra/Caladea-"
INK, VIOLET, GOLD, FAINT = (52, 36, 36), (96, 40, 146), (170, 112, 34), (120, 92, 84)
MARGIN = 46


def _font(size, style="Italic"):
    return ImageFont.truetype(f"{FONTS}{style}.ttf", int(size * K))


class Leaf:
    """One side of an opening, drawn on at twice its size."""

    def __init__(self, d, x0, number):
        self.d, self.x0, self.y = d, x0, 34
        self.left, self.right = x0 + (MARGIN if x0 == 0 else MARGIN + 4), x0 + W // 2 - (MARGIN + 4 if x0 == 0 else MARGIN)
        f = _font(17, "Regular")
        d.text(((x0 + W / 4) * K, (H - 22) * K), f"— {number} —", font=f, fill=FAINT, anchor="mm")

    def title(self, text):
        f = _font(33, "Bold")
        while f.getlength(text) > (self.right - self.left) * K:
            f = _font(f.size / K - 1, "Bold")
        mid = (self.left + self.right) / 2
        self.d.text((mid * K, (self.y + 16) * K), text, font=f, fill=VIOLET, anchor="mm")
        y = (self.y + 42) * K
        self.d.line((self.left * K, y, (mid - 14) * K, y), fill=GOLD, width=3)
        self.d.line(((mid + 14) * K, y, self.right * K, y), fill=GOLD, width=3)
        c, r = mid * K, 6 * K
        self.d.polygon([(c, y - r), (c + r, y), (c, y + r), (c - r, y)], fill=VIOLET, outline=GOLD, width=3)
        self.y += 58

    def text(self, words, size=24, initial=False, colour=INK, style="Italic", gap=8, indent=0):
        """A paragraph set to the full width, its first letter painted large if asked."""
        f, lead = _font(size, style), size * 1.2
        left, first = self.left + indent, 0
        if initial:
            big, words = words[0], words[1:]
            s = lead * 2 - 4
            box = (left * K, (self.y + 3) * K, (left + s) * K, (self.y + 3 + s) * K)
            self.d.rounded_rectangle(box, 6 * K, fill=VIOLET, outline=GOLD, width=5)
            self.d.text(((box[0] + box[2]) / 2, (box[1] + box[3]) / 2), big, font=_font(s * .86, "Bold"), fill=(252, 232, 176), anchor="mm")
            first = s + 8
        lines, line = [], []
        for word in words.split():
            wide = self.right - left - (first if len(lines) < 2 else 0)
            if line and f.getlength(" ".join(line + [word])) > wide * K:
                lines.append(line)
                line = []
            line.append(word)
        lines.append(line)
        for n, line in enumerate(lines):
            x = (left + (first if n < 2 else 0)) * K
            room = self.right * K - x - sum(f.getlength(w) for w in line)
            space = room / max(1, len(line) - 1) if n < len(lines) - 1 else f.getlength(" ")
            for word in line:
                self.d.text((x, (self.y + size) * K), word, font=f, fill=colour, anchor="ls")
                x += f.getlength(word) + space
            self.y += lead
        self.y += gap

    def caption(self, text, y):
        self.d.text(((self.left + self.right) / 2 * K, y * K), text, font=_font(20, "BoldItalic"), fill=VIOLET, anchor="mm")

    def note(self, text, x, y, to=None, anchor="mm"):
        """A word in the margin of a figure, and a line to what it names."""
        x, y = self.x0 + x, y
        if to:
            tx, ty = self.x0 + to[0], to[1]
            self.d.line((x * K, y * K, tx * K, ty * K), fill=VIOLET, width=3)
            self.d.ellipse(((tx - 3) * K, (ty - 3) * K, (tx + 3) * K, (ty + 3) * K), fill=VIOLET)
        f = _font(18, "Italic")
        a = self.d.textbbox((x * K, y * K), text, font=f, anchor=anchor)
        self.d.rectangle((a[0] - 6, a[1] - 3, a[2] + 6, a[3] + 3), fill=(240, 227, 199))
        self.d.text((x * K, y * K), text, font=f, fill=VIOLET, anchor=anchor)

    # -- the pen

    def line(self, pts, w=2.0, colour=INK):
        self.d.line([((self.x0 + x) * K, y * K) for x, y in pts], fill=colour, width=int(w * K), joint="curve")

    def shape(self, pts, fill=None, w=2.0, colour=INK):
        p = [((self.x0 + x) * K, y * K) for x, y in pts]
        if fill:
            self.d.polygon(p, fill=fill)
        self.d.line(p + p[:2], fill=colour, width=int(w * K), joint="curve")

    def ring(self, x, y, r, w=2.0, fill=None, colour=INK):
        self.d.ellipse(((self.x0 + x - r) * K, (y - r) * K, (self.x0 + x + r) * K, (y + r) * K), fill=fill, outline=colour, width=int(w * K))

    def gear(self, x, y, r, teeth, depth, w=2.0, turn=0.0, spokes=0, hub=0.0):
        pts = []
        for n in range(teeth):
            for f, rr in ((-.30, r), (-.20, r + depth), (.20, r + depth), (.30, r)):
                a = (n + f) / teeth * 2 * math.pi + turn
                pts.append((x + math.cos(a) * rr, y + math.sin(a) * rr))
        self.shape(pts, None, w)
        self.ring(x, y, r * .82, 1.4)
        for q in range(spokes):
            a = q * 2 * math.pi / spokes + turn
            for o in (-.07, .07):
                self.line([(x + math.cos(a + o * 3) * hub, y + math.sin(a + o * 3) * hub), (x + math.cos(a + o) * r * .82, y + math.sin(a + o) * r * .82)], 1.4)


def _curve(p0, p1, p2, p3, n=24):
    return [tuple((1 - t) ** 3 * a + 3 * (1 - t) ** 2 * t * b + 3 * (1 - t) * t * t * c + t ** 3 * e for a, b, c, e in zip(p0, p1, p2, p3)) for t in np.linspace(0, 1, n)]


def _arm(l, p0, p1, p2, p3, r=6.0):
    """An arm of the harness, drawn: link by link along its curve."""
    pts = _curve(p0, p1, p2, p3, 26)
    side = []
    for i, (x, y) in enumerate(pts):
        a, b = pts[max(0, i - 1)], pts[min(len(pts) - 1, i + 1)]
        dx, dy = b[0] - a[0], b[1] - a[1]
        n = math.hypot(dx, dy) or 1
        side.append((-dy / n * r, dx / n * r))
    l.line([(x + s[0], y + s[1]) for (x, y), s in zip(pts, side)], 1.6)
    l.line([(x - s[0], y - s[1]) for (x, y), s in zip(pts, side)], 1.6)
    for (x, y), s in list(zip(pts, side))[::2]:
        l.line([(x + s[0], y + s[1]), (x - s[0], y - s[1])], 1.4)


def _claw(l, x, y, a, s=1.0):
    """A hand at the end of an arm, pointing along {a}."""
    def at(u, v):
        return x + (math.cos(a) * u - math.sin(a) * v) * s, y + (math.sin(a) * u + math.cos(a) * v) * s
    l.shape([at(0, -5), at(8, -9), at(16, -8), at(16, 8), at(8, 9), at(0, 5)], (240, 227, 199), 1.6)
    for k in (-1, 0, 1):
        l.line([at(16, k * 7), at(26, k * 15), at(36, k * 14), at(44, k * 6)], 2.4)


def _heart(l):
    x, y = 262, 178
    l.gear(x, y, 92, 28, 9, 2, .05, 6, 26)
    l.gear(x, y, 44, 14, 8, 2, .2)
    l.gear(x + 137, y + 74, 40, 14, 8, 1.8, .1, 5, 10)
    l.ring(x, y, 20, 3, VIOLET, GOLD)
    l.line([(x - 9, y - 9), (x + 2, y - 13)], 3, (226, 196, 255))
    l.note("roue maîtresse", 104, 78, (190, 112))
    l.note("pierre de mana", 402, 100, (x + 14, y - 8))
    l.note("ressort", 92, 268, (x - 30, y + 34))
    l.note("petite roue", 286, 300, (x + 118, y + 92))
    l.caption("Fig. I — Le cœur du harnais", 330)


def _hand(l):
    x, y = 256, 200
    _arm(l, (40, 262), (110, 290), (120, 200), (x - 62, y), 13)
    l.shape([(x - 62, y - 18), (x - 30, y - 34), (x + 6, y - 32), (x + 6, y + 32), (x - 30, y + 34), (x - 62, y + 18)], (240, 227, 199), 2.2)
    l.ring(x + 6, y, 17, 3, VIOLET, GOLD)
    for k in (-1, 1):
        l.shape([(x, y + k * 24), (x + 36, y + k * 58), (x + 60, y + k * 62), (x + 62, y + k * 46), (x + 40, y + k * 40), (x + 8, y + k * 12)], (240, 227, 199), 2)
        l.shape([(x + 58, y + k * 64), (x + 110, y + k * 52), (x + 146, y + k * 14), (x + 100, y + k * 34), (x + 62, y + k * 44)], (240, 227, 199), 2.2)
        l.ring(x + 60, y + k * 54, 8, 2, GOLD)
    l.note("griffe d’or", 420, 118, (x + 112, y - 46))
    l.note("jointure", 330, 96, (x + 60, y - 56))
    l.note("œil", 372, 296, (x + 14, y + 8))
    l.note("maillons d’émail", 104, 158, (124, 246))
    l.caption("Fig. II — La main", 330)


def _walk(l):
    x, y = 262, 132
    l.line([(34, 292), (190, 292), (196, 298), (400, 298)], 2.2)
    l.line([(400, 298), (400, 60), (480, 60)], 2.2)
    for q in range(11):
        l.line([(44 + q * 32, 300 if q > 4 else 294), (34 + q * 32, 310 if q > 4 else 304)], 1.3)
    for q in range(8):
        l.line([(402, 86 + q * 26), (412, 76 + q * 26)], 1.3)
    _arm(l, (x - 6, y + 4), (x - 90, y - 70), (108, 120), (92, 256), 5)
    _arm(l, (x - 4, y + 12), (x - 60, y - 14), (196, 130), (190, 254), 5)
    _arm(l, (x + 6, y + 8), (x + 60, y - 30), (318, 150), (322, 260), 5)
    _arm(l, (x + 6, y + 2), (x + 40, y - 76), (330, 104), (362, 104), 5)
    for cx, cy, a in ((92, 254, math.pi / 2), (190, 252, math.pi / 2), (322, 258, math.pi / 2), (358, 104, 0)):
        _claw(l, cx, cy, a, .86)
    # Whoever wears it, their legs hanging
    l.shape([(x - 11, y - 34), (x + 11, y - 34), (x + 11, y - 12), (x - 11, y - 12)], (240, 227, 199), 2)
    l.shape([(x - 11, y - 10), (x + 11, y - 10), (x + 10, y + 26), (x - 10, y + 26)], (214, 190, 226), 2)
    l.line([(x - 6, y + 26), (x - 9, y + 62)], 6), l.line([(x + 5, y + 26), (x + 12, y + 60)], 6)
    l.line([(x, y + 70), (x, 296)], 1.4, VIOLET)
    l.note("trois pas", 238, 232)
    l.caption("Fig. III — La marche haute", 334)


def _pylon(l):
    x, y = 250, 292
    l.shape([(x - 62, y), (x - 40, y - 26), (x + 40, y - 26), (x + 62, y)], (214, 190, 226), 2.2)
    l.shape([(x - 15, y - 28), (x - 10, y - 120), (x + 10, y - 120), (x + 15, y - 28)], (240, 227, 199), 2)
    l.gear(x, y - 72, 26, 12, 7, 1.8, .1)
    for k in (-1, 1):
        l.line(_curve((x + k * 10, y - 118), (x + k * 48, y - 146), (x + k * 40, y - 190), (x + k * 14, y - 216)), 4)
    l.shape([(x, y - 210), (x + 17, y - 168), (x, y - 126), (x - 17, y - 168)], (176, 120, 226), 2.4)
    for pts in ([(x + 30, y - 176), (x + 78, y - 200), (x + 70, y - 164), (x + 134, y - 178), (x + 122, y - 140), (x + 176, y - 134)],
                [(x - 30, y - 170), (x - 74, y - 150), (x - 78, y - 188), (x - 140, y - 160), (x - 128, y - 122), (x - 184, y - 104)]):
        l.line(pts, 5, (170, 110, 226)), l.line(pts, 1.6, (252, 244, 255))
    l.note("cristal", 344, 72, (x + 10, y - 186))
    l.note("neuf pas", 398, 198)
    l.note("socle", 128, 262, (x - 46, y - 10))
    l.caption("Fig. IV — Le pylône", 326)


def _write(n, a, b):
    if n == 0:
        a.title("Du harnais")
        a.text("Quatre bras dorment dans mon dos, et je n’en suis pas le maître : je suis leur cœur. Je pense un geste, le laiton l’achève.", 28, initial=True)
        a.text("On me demande s’ils ont une âme. Je réponds qu’ils ont une mémoire. Chaque coup porté les remonte d’un tour, et plus ils travaillent, plus ils vont vite.", 28)
        a.text("Laissez-les au repos, et la roue se détend. Il n’est de bonne machine que celle dont on se sert.", 28)
        b.y = 348
        _heart(b)
        b.text("La pierre tourne la roue, la roue tend les câbles, les câbles font la main. Dix tours, pas un de plus : au onzième, la dent casse.", 25)
        b.text("Une flèche qui vient vers moi, ils la prennent au vol et la rendent à son archer.", 25)
    elif n == 1:
        a.title("Des trois gestes")
        a.text("Pousser. Un bras part droit devant, à huit pas. Ce qu’il touche s’envole, et ce qui se tient à côté aussi.", 28, initial=True)
        a.text("Saisir. À seize pas, les griffes se ferment sur leur proie et la gardent devant moi. Un geste la lance au loin, un autre la repose.", 28)
        a.text("Porter. Les quatre mains mordent la pierre et me tiennent au-dessus des hommes : voir page cinq.", 28)
        b.y = 348
        _hand(b)
        b.text("Quatre griffes, et jamais trois : la quatrième pardonne aux autres de glisser.", 25)
        b.text("Qui est pris peut se dégager. Sept jointures, dans l’ordre, avant que la griffe ne serre. Je ne l’enseigne à personne.", 25)
    elif n == 2:
        a.title("De la marche haute")
        a.text("Ne regarde pas tes pieds, ils ne servent plus. Regarde où tu veux être, et les bras iront.", 28, initial=True)
        a.text("Au sol, ils te portent à trois pas de haut. Contre un mur, il n’y a plus de haut : lève les yeux et tu montes. Entre deux murailles, passe de l’une à l’autre.", 28)
        a.text("Ils tiennent ce qui est à huit pas. Au-delà, c’est le vide, et le laiton ne vole pas.", 28)
        b.y = 352
        _walk(b)
        b.text("Une main lâche, deux tiennent. C’est toute la science de l’araignée, et elle ne l’a jamais écrite.", 25)
        b.text("En redescendant, laisse-les amortir. Mes genoux se souviennent du jour où je ne l’ai pas fait.", 25)
    else:
        a.title("Du bras et de la foudre")
        a.text("Le canon s’arme en trois crans. Cale tes pieds, attends le chant de la pierre : il part seul, et il faut douze secondes pour qu’il refroidisse.", 28, initial=True)
        a.text("Le lampadaire éclaire la route. Brisé sur un crâne, il éclaire aussi le crâne. Huit secondes pour le réparer.", 28)
        a.text("Le ressort ne blesse pas. Il éloigne. C’est parfois tout ce qu’on demande.", 28)
        b.y = 344
        _pylon(b)
        b.text("Plante-en trois et recule. Chacun frappe le plus proche, puis son voisin.", 25)
        b.text("À qui lira ceci : ne serre jamais la main d’un horloger avant d’avoir compté ses bras.", 25, colour=VIOLET, style="BoldItalic")


def spread(n, noise):
    """Opening {n} (0 to 3); {noise}(size, cells, seed, octaves): clouds between 0 and 1, tiling."""
    img = Image.new("RGBA", (W * K, H * K), (52, 36, 36, 0))
    d = ImageDraw.Draw(img)
    a, b = Leaf(d, 0, n * 2 + 1), Leaf(d, W // 2, n * 2 + 2)
    _write(n, a, b)
    for l in (a, b):
        assert l.y < H - 30, f"leaf of opening {n} overflows: {l.y:.0f}"
    img = img.resize((W, H), Image.LANCZOS)
    # The paper: cream, clouded, browner at its edges, a shadow down the fold
    cloud = np.asarray(Image.fromarray((noise(256, 4, 4270 + n, 4) * 255).astype(np.uint8)).resize((W, W), Image.BICUBIC), float)[:H] / 255
    yy, xx = np.mgrid[0:H, 0:W].astype(float)
    leaf = np.where(xx < W / 2, xx, W - 1 - xx)
    old = np.exp(-np.minimum(np.minimum(leaf, yy), H - 1 - yy) / 15) * (.45 + .7 * cloud)
    fold = np.exp(-np.abs(xx - W / 2 + .5) / 24)
    paper = np.array((244, 231, 203.0)) * (1 + .07 * (cloud[..., None] - .5))
    paper = paper * (1 - old[..., None] * np.array((.20, .31, .48))) * (1 - fold[..., None] * np.array((.36, .41, .46)))
    ink = np.asarray(img, float)
    v = ink[..., 3:] / 255
    rgb = np.clip(paper * (1 - v) + ink[..., :3] * v, 0, 255)
    lines = np.array([.72, .95, .82, 1.0, .78, .97, .88, .70, .93, .84, 1.0, .76, .9, .8, .98, .86] * 2)
    edge = np.repeat((np.array((232, 212, 172.0)) * lines[:, None])[:, None, :], W, 1)
    out = Image.fromarray(np.concatenate([rgb, edge]).astype(np.uint8), "RGB")
    # Few enough colours for a light file
    return out.quantize(256, dither=Image.Dither.NONE).convert("RGBA")
