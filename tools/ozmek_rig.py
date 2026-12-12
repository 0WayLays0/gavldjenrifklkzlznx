#!/usr/bin/env python3
"""Ozmek's skeleton and a small software renderer that draws its model the way vanilla does.

Used by ozmek_assets.py (model, texture, previews) and ozmek_animations.py (animation previews). Needs numpy and
Pillow only. Nothing here writes into the repository.

Skeleton
--------
``SKELETON`` maps every part name to ``dict(parent=..., pivot=(x, y, z), rot=(xRot, yRot, zRot))``, parents listed
before their children. Pivots are in pixels relative to the parent, rotations in radians, exactly what the generated
``OzmekMesh`` bakes into each ``PartPose``. This table is the single source of truth for the rest pose. ``"root"`` is
the mesh root itself (``PartPose.ZERO``).

Model space is vanilla ``ModelPart`` space: pixels, x toward the creature's left, y DOWN, z toward its back; the model
faces -Z and its feet stand on y = 24.

Cubes
-----
A cube is a dict: ``uv=(u, v)`` (``texOffs``), ``origin=(x, y, z)`` and ``size=(w, h, d)`` (``addBox``), optional
``grow`` (``CubeDeformation``: a float or an (x, y, z) triple; it grows the box but not its texture rectangles) and
optional ``mirror`` (``.mirror()``). ``cubes`` arguments are ``{part name: [cube, ...]}`` (``ozmek_assets.CUBES``).

Box UV is ``ModelPart.Cube``'s, reproduced polygon by polygon in ``cube_faces``: for size (w, h, d) at (u, v) the
top is at (u+d, v) w x d, the bottom at (u+d+w, v) w x d, then on the row v+d (h tall) the creature's right side (-X)
at u (d wide), the front (-Z) at u+d (w), its left side (+X) at u+d+w (d) and the back (+Z) at u+2d+w (w).
``mirror`` swaps the box's min and max x like vanilla, which flips every face's image left to right.

Poses
-----
``offsets`` (optional everywhere) maps a part name to a dict, every key optional:
    pos=(dx, dy, dz)      pixels, added to the pivot (ModelPart.offsetPos; model space, y down)
    rot=(rx, ry, rz)      radians, added to the rest rotation (ModelPart.offsetRotation)
    scale=(sx, sy, sz)    added to 1 (ModelPart.offsetScale; KeyframeAnimations.scaleVec stores scale - 1)
    visible=False         hides the part and all its children (ModelPart.visible)
That is how vanilla keyframe animations apply on top of the rest pose. ``DEFAULT_HIDDEN`` lists the parts the model
hides unless a move shows them (``left_knife``, ``left_fan``); pass ``visible=True`` to show one.

Each part's matrix is parent * T(pivot + pos) * Rz(z) * Ry(y) * Rx(x) * S(scale), i.e. ``Quaternionf.rotationZYX``.

API
---
part_matrices(offsets=None) -> {part: 4x4 numpy array}, model space, pixels
part_point(part, point, offsets=None) -> numpy (3,): a point given in a part's space, in model space
model_corners(cubes, offsets=None) -> {part: numpy (n, 8, 3)}: every cube's corners in model space (feet, ground checks)
lowest_y(cubes, offsets=None) -> (max model y over every visible corner, part)  (y down: the lowest point)
cube_faces(cube) -> list of faces (part space) with their texture mapping; the renderer and the painter share it
render(cubes, texture, offsets=None, yaw_deg=30, pitch_deg=15, size=(512, 512), scale=None, center=None,
       perspective=False, fov_deg=35, bg=(52, 56, 64), ground=True, ss=2, light="camera") -> PIL.Image (RGB)
    texture: a path or a PIL image (64 x 64 RGBA). yaw 0 looks at the creature's face, 90 at its left side (+X),
    180 at its back; pitch > 0 looks down at it. ``scale`` is screen pixels per model pixel (default: the model fills
    about 80 % of the height), ``center`` the model-space point at the middle of the image (default the middle of a
    standing creature, so frames of an animation share one framing). ``bg=None`` gives a transparent RGBA image.
    ``ss`` supersamples (2 = render at twice the size, then average). ``light="camera"`` turns vanilla's two entity
    lights with the camera so the faces turned toward it get the light a mob facing you gets; ``"world"`` keeps them
    fixed (the creature facing south). Texels with alpha < 0.1 are cut out and both sides of every face are drawn
    (entityCutoutNoCull).
contact_sheet(images, cols, labels=None, pad=6, bg=(30, 32, 38)) -> PIL.Image
"""
import math

import numpy as np
from PIL import Image, ImageDraw, ImageFont

# Hunched stance: the torso leans forward, the head is turned back up so the face looks ahead, the arms hang a little
# forward and out, the legs bow out at the knees.
SKELETON = {
    "root": dict(parent=None, pivot=(0, 0, 0), rot=(0, 0, 0)),
    "hips": dict(parent="root", pivot=(0, 10, 0), rot=(0, 0, 0)),
    "skirt_front": dict(parent="hips", pivot=(0, .5, -2.3), rot=(0, 0, 0)),
    "skirt_back": dict(parent="hips", pivot=(0, .5, 2.3), rot=(0, 0, 0)),
    "feathers": dict(parent="hips", pivot=(4.3, .5, .5), rot=(0, 0, -.08)),
    "torso": dict(parent="hips", pivot=(0, 0, 0), rot=(.08, .06, 0)),
    "head": dict(parent="torso", pivot=(0, -12, 0), rot=(-.1, -.12, .04)),
    "left_ear": dict(parent="head", pivot=(4, -4.5, .5), rot=(0, -.35, -.25)),
    "right_ear": dict(parent="head", pivot=(-4, -4.5, .5), rot=(0, .35, .25)),
    "hair_lock0": dict(parent="head", pivot=(-3, -7.6, -3.5), rot=(-1.25, 0, 0.35)),
    "hair_lock1": dict(parent="head", pivot=(-1, -7.6, -3.8), rot=(-1.3, 0, 0.1)),
    "hair_lock2": dict(parent="head", pivot=(1, -7.6, -3.8), rot=(-1.3, 0, -0.1)),
    "hair_lock3": dict(parent="head", pivot=(3, -7.6, -3.5), rot=(-1.25, 0, -0.35)),
    "hair_lock4": dict(parent="head", pivot=(-2.6, -7.6, -1), rot=(-1.05, 0.1, 0.45)),
    "hair_lock5": dict(parent="head", pivot=(-0.4, -7.6, -1.2), rot=(-1.1, 0, 0.12)),
    "hair_lock6": dict(parent="head", pivot=(1.8, -7.6, -1), rot=(-1.05, -0.1, -0.4)),
    "hair_lock7": dict(parent="head", pivot=(-3.2, -7.6, 1.6), rot=(-0.8, 0.2, 0.6)),
    "hair_lock8": dict(parent="head", pivot=(-1, -7.6, 1.4), rot=(-0.85, 0, 0.2)),
    "hair_lock9": dict(parent="head", pivot=(1.2, -7.6, 1.4), rot=(-0.85, 0, -0.2)),
    "hair_lock10": dict(parent="head", pivot=(3.2, -7.6, 1.6), rot=(-0.8, -0.2, -0.6)),
    "hair_tail": dict(parent="head", pivot=(0, -7, 3.5), rot=(.55, 0, 0)),
    "left_arm": dict(parent="torso", pivot=(5.5, -11, 0), rot=(.12, 0, -.2)),
    "left_forearm": dict(parent="left_arm", pivot=(0, 5, 0), rot=(-.35, 0, .1)),
    "right_arm": dict(parent="torso", pivot=(-5.5, -11, 0), rot=(-.08, 0, .2)),
    "right_forearm": dict(parent="right_arm", pivot=(0, 5, 0), rot=(-.3, 0, -.1)),
    "left_leg": dict(parent="hips", pivot=(2, 0, 0), rot=(0, 0, 0)),
    "left_shin": dict(parent="left_leg", pivot=(0, 7, 0), rot=(0, 0, 0)),
    "right_leg": dict(parent="hips", pivot=(-2, 0, 0), rot=(0, 0, 0)),
    "right_shin": dict(parent="right_leg", pivot=(0, 7, 0), rot=(0, 0, 0)),
}

#: Parts the model hides unless a move shows them (a knife or a fan of knives drawn from the bandolier).
DEFAULT_HIDDEN = ()

#: Model-space point the default camera looks at: the middle of the standing creature.
DEFAULT_CENTER = (0.0, 7.0, 0.0)

GROUND_Y = 24.0


def children(name):
    return [n for n, p in SKELETON.items() if p["parent"] == name]


def rot_zyx(rx, ry, rz):
    """Rz(rz) @ Ry(ry) @ Rx(rx): Quaternionf().rotationZYX(zRot, yRot, xRot) as a matrix (X applied first)."""
    cx, sx = math.cos(rx), math.sin(rx)
    cy, sy = math.cos(ry), math.sin(ry)
    cz, sz = math.cos(rz), math.sin(rz)
    mx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    my = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    mz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return mz @ my @ mx


def _local_matrix(name, off):
    spec = SKELETON[name]
    pos = np.array(spec["pivot"], float) + np.array(off.get("pos", (0, 0, 0)), float)
    rot = np.array(spec["rot"], float) + np.array(off.get("rot", (0, 0, 0)), float)
    scl = 1 + np.array(off.get("scale", (0, 0, 0)), float)
    m = np.eye(4)
    m[:3, :3] = rot_zyx(*rot) @ np.diag(scl)
    m[:3, 3] = pos
    return m


def _visible(name, offsets):
    off = offsets.get(name, {})
    if "visible" in off:
        return bool(off["visible"])
    return name not in DEFAULT_HIDDEN


def part_matrices(offsets=None):
    """{part: 4x4} part space -> model space (pixels). Every part, hidden ones included."""
    offsets = offsets or {}
    out = {}
    for name, spec in SKELETON.items():
        local = _local_matrix(name, offsets.get(name, {}))
        out[name] = local if spec["parent"] is None else out[spec["parent"]] @ local
    return out


def visible_parts(offsets=None):
    """Names of the parts drawn: visible themselves and every ancestor visible."""
    offsets = offsets or {}
    shown = {}
    for name, spec in SKELETON.items():
        shown[name] = _visible(name, offsets) and (spec["parent"] is None or shown[spec["parent"]])
    return [n for n, v in shown.items() if v]


def part_point(part, point, offsets=None):
    m = part_matrices(offsets)[part]
    return (m @ np.array([*point, 1.0]))[:3]


def _grow3(cube):
    g = cube.get("grow", 0.0)
    return np.array(g if isinstance(g, (tuple, list)) else (g, g, g), float)


def cube_corners(cube):
    """The 8 corners (part space) of a cube, grown."""
    o = np.array(cube["origin"], float)
    s = np.array(cube["size"], float)
    g = _grow3(cube)
    lo, hi = o - g, o + s + g
    return np.array([[x, y, z] for x in (lo[0], hi[0]) for y in (lo[1], hi[1]) for z in (lo[2], hi[2])])


def model_corners(cubes, offsets=None, include_hidden=False):
    mats = part_matrices(offsets)
    shown = set(SKELETON) if include_hidden else set(visible_parts(offsets))
    out = {}
    for part, lst in cubes.items():
        if part not in shown or not lst:
            continue
        m = mats[part]
        pts = np.array([cube_corners(c) for c in lst])  # n, 8, 3
        out[part] = pts @ m[:3, :3].T + m[:3, 3]
    return out


def lowest_y(cubes, offsets=None):
    best, who = -1e9, None
    for part, pts in model_corners(cubes, offsets).items():
        y = pts[..., 1].max()
        if y > best:
            best, who = y, part
    return best, who


# Faces named after where they sit on the box (after mirroring): "top" is the min-y face (y is down), "right" the
# min-x face (the creature's right), "front" the min-z face.
def cube_faces(cube):
    """The six faces of a cube as vanilla ModelPart.Cube builds them, in part space.

    Each face: dict(name, normal (outward, part space), o, es, et, uv0, du, dv, rect) where a point of the face is
    o + s * es + t * et and its texture coordinate (texels) uv0 + s * du + t * dv for s, t in [0, 1]; ``rect`` is the
    texel rectangle (u0, v0, u1, v1) (exclusive ends) the face samples from.
    """
    u, v = cube["uv"]
    w, h, d = (float(x) for x in cube["size"])
    ox, oy, oz = (float(x) for x in cube["origin"])
    g = _grow3(cube)
    x0, y0, z0 = ox - g[0], oy - g[1], oz - g[2]
    x1, y1, z1 = ox + w + g[0], oy + h + g[1], oz + d + g[2]
    mirror = bool(cube.get("mirror", False))
    if mirror:
        x0, x1 = x1, x0
    # Vertices named as in ModelPart.Cube
    v7 = (x0, y0, z0)
    v_ = (x1, y0, z0)
    v1 = (x1, y1, z0)
    v2 = (x0, y1, z0)
    v3 = (x0, y0, z1)
    v4 = (x1, y0, z1)
    v5 = (x1, y1, z1)
    v6 = (x0, y1, z1)
    f4 = u
    f5 = u + d
    f6 = u + d + w
    f7 = u + d + w + w
    f8 = u + d + w + d
    f9 = u + d + w + d + w
    f10 = v
    f11 = v + d
    f12 = v + d + h
    polys = [
        ("DOWN", (v4, v3, v7, v_), f5, f10, f6, f11, (0, -1, 0)),
        ("UP", (v1, v2, v6, v5), f6, f11, f7, f10, (0, 1, 0)),
        ("WEST", (v7, v3, v6, v2), f4, f11, f5, f12, (-1, 0, 0)),
        ("NORTH", (v_, v7, v2, v1), f5, f11, f6, f12, (0, 0, -1)),
        ("EAST", (v4, v_, v1, v5), f6, f11, f8, f12, (1, 0, 0)),
        ("SOUTH", (v3, v4, v5, v6), f8, f11, f9, f12, (0, 0, 1)),
    ]
    out = []
    for direction, verts, ua, va, ub, vb, normal in polys:
        p0, p1, p2, _p3 = (np.array(p, float) for p in verts)
        # Polygon(): vertex 0 gets (u2, v1), 1 gets (u1, v1), 2 gets (u1, v2), 3 gets (u2, v2)
        o = p1
        es = p0 - p1  # u from ua to ub
        et = p2 - p1  # v from va to vb
        n = np.array(normal, float)
        if mirror:
            n[0] = -n[0]
        if n[1] < 0:
            name = "top"
        elif n[1] > 0:
            name = "bottom"
        elif n[0] < 0:
            name = "right"
        elif n[0] > 0:
            name = "left"
        elif n[2] < 0:
            name = "front"
        else:
            name = "back"
        rect = (min(ua, ub), min(va, vb), max(ua, ub), max(va, vb))
        out.append(dict(name=name, direction=direction, normal=n, o=o, es=es, et=et,
                        uv0=np.array([ua, va], float), du=np.array([ub - ua, 0.0]), dv=np.array([0.0, vb - va]),
                        rect=rect))
    return out


def _load_texture(texture):
    if isinstance(texture, Image.Image):
        img = texture
    else:
        img = Image.open(texture)
    return np.asarray(img.convert("RGBA"), dtype=np.float32)


_TO_WORLD = np.diag([1.0, -1.0, -1.0])  # model space -> a y-up world where the creature faces +z


def _camera(yaw_deg, pitch_deg):
    yaw, pitch = math.radians(yaw_deg), math.radians(pitch_deg)
    back = np.array([math.sin(yaw) * math.cos(pitch), math.sin(pitch), math.cos(yaw) * math.cos(pitch)])
    fwd = -back
    right = np.cross(fwd, [0, 1, 0])
    right /= np.linalg.norm(right)
    up = np.cross(right, fwd)
    return back, fwd, right, up


_L0 = np.array([0.2, 1.0, -0.7]) / np.linalg.norm([0.2, 1.0, -0.7])
_L1 = np.array([-0.2, 1.0, 0.7]) / np.linalg.norm([-0.2, 1.0, 0.7])


def _shade(normal_world, yaw_deg, light):
    if light == "camera":
        # Turn the lights with the camera: the faces looking at it are lit like the front of a mob facing south.
        a = math.radians(yaw_deg)
        c, s = math.cos(a), math.sin(a)
        rot = np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
        l0, l1 = rot @ _L0, rot @ _L1
    else:
        l0, l1 = _L0, _L1
    n = normal_world / (np.linalg.norm(normal_world) + 1e-12)
    acc = (max(0.0, float(n @ l0)) + max(0.0, float(n @ l1))) * 0.6 + 0.4
    return min(1.0, acc)


def render(cubes, texture, offsets=None, yaw_deg=30, pitch_deg=15, size=(512, 512), scale=None, center=None,
           perspective=False, fov_deg=35, bg=(52, 56, 64), ground=True, ss=2, light="camera"):
    tex = _load_texture(texture)
    th, tw = tex.shape[:2]
    W, H = int(size[0] * ss), int(size[1] * ss)
    if scale is None:
        scale = size[1] * 0.80 / 35.0
    k = scale * ss
    ctr_model = np.array(DEFAULT_CENTER if center is None else center, float)
    target = _TO_WORLD @ ctr_model
    back, fwd, right, up = _camera(yaw_deg, pitch_deg)
    cx, cy = W / 2.0, H / 2.0
    if perspective:
        focal = (H / 2.0) / math.tan(math.radians(fov_deg) / 2)
        dist = focal / k  # the target plane keeps the requested scale
        eye = target + back * dist
    else:
        eye = target + back * 200.0

    ys, xs = np.mgrid[0:H, 0:W]
    zbuf = np.full((H, W), np.inf, dtype=np.float64)
    color = np.zeros((H, W, 3), dtype=np.float32)

    def rays(x_idx, y_idx):
        px = x_idx + 0.5 - cx
        py = y_idx + 0.5 - cy
        if perspective:
            d = fwd[None, :] + (px / focal)[:, None] * right[None, :] - (py / focal)[:, None] * up[None, :]
            d /= np.linalg.norm(d, axis=1, keepdims=True)
            ro = np.broadcast_to(eye, d.shape)
        else:
            ro = eye[None, :] + (px / k)[:, None] * right[None, :] - (py / k)[:, None] * up[None, :]
            d = np.broadcast_to(fwd, ro.shape)
        return ro, d

    def project(p):
        rel = p - eye
        xc, yc, zc = rel @ right, rel @ up, rel @ fwd
        if perspective:
            zc = np.maximum(zc, 1e-3)
            return cx + focal * xc / zc, cy - focal * yc / zc
        return cx + k * xc, cy - k * yc

    def draw_face(o, es, et, shade, sampler):
        corners = np.array([o, o + es, o + et, o + es + et])
        sx, sy = project(corners)
        x_lo = max(int(math.floor(sx.min())) - 1, 0)
        x_hi = min(int(math.ceil(sx.max())) + 1, W)
        y_lo = max(int(math.floor(sy.min())) - 1, 0)
        y_hi = min(int(math.ceil(sy.max())) + 1, H)
        if x_lo >= x_hi or y_lo >= y_hi:
            return
        n = np.cross(es, et)
        nn = n @ n
        if nn < 1e-12:
            return
        xi = xs[y_lo:y_hi, x_lo:x_hi].ravel()
        yi = ys[y_lo:y_hi, x_lo:x_hi].ravel()
        ro, d = rays(xi, yi)
        dn = d @ n
        ok = np.abs(dn) > 1e-9
        if not ok.any():
            return
        lam = np.where(ok, ((o - ro) @ n) / np.where(ok, dn, 1.0), np.inf)
        q = ro + lam[:, None] * d - o
        s = (np.cross(q, et) @ n) / nn
        t = (np.cross(es, q) @ n) / nn
        eps = 1e-6
        inside = ok & (s >= -eps) & (s <= 1 + eps) & (t >= -eps) & (t <= 1 + eps) & (lam > 0)
        if not inside.any():
            return
        xi, yi, s, t, lam = xi[inside], yi[inside], s[inside], t[inside], lam[inside]
        rgba = sampler(np.clip(s, 0, 1), np.clip(t, 0, 1))
        keep = rgba[:, 3] >= 25.5
        closer = lam < zbuf[yi, xi]
        keep &= closer
        if not keep.any():
            return
        xi, yi, lam, rgba = xi[keep], yi[keep], lam[keep], rgba[keep]
        zbuf[yi, xi] = lam
        color[yi, xi] = rgba[:, :3] * shade

    mats = part_matrices(offsets)
    for part in visible_parts(offsets):
        lst = cubes.get(part) or []
        if not lst:
            continue
        m = _TO_WORLD @ mats[part][:3, :3]
        tvec = _TO_WORLD @ mats[part][:3, 3]
        for cube in lst:
            for f in cube_faces(cube):
                o = m @ f["o"] + tvec
                es = m @ f["es"]
                et = m @ f["et"]
                shade = _shade(m @ f["normal"], yaw_deg, light)
                u0, v0, u1, v1 = f["rect"]
                uv0, du, dv = f["uv0"], f["du"], f["dv"]

                def sampler(s, t, uv0=uv0, du=du, dv=dv, rect=(u0, v0, u1, v1)):
                    uu = uv0[0] + s * du[0] + t * dv[0]
                    vv = uv0[1] + s * du[1] + t * dv[1]
                    iu = np.clip(np.floor(uu).astype(int), int(math.floor(rect[0])),
                                 max(int(math.ceil(rect[2])) - 1, int(math.floor(rect[0]))))
                    iv = np.clip(np.floor(vv).astype(int), int(math.floor(rect[1])),
                                 max(int(math.ceil(rect[3])) - 1, int(math.floor(rect[1]))))
                    iu = np.clip(iu, 0, tw - 1)
                    iv = np.clip(iv, 0, th - 1)
                    return tex[iv, iu]

                draw_face(o, es, et, shade, sampler)

    if ground:
        gy = -GROUND_Y
        ext = 24.0
        o = np.array([-ext, gy, -ext])
        es = np.array([2 * ext, 0, 0])
        et = np.array([0, 0, 2 * ext])

        def ground_sampler(s, t):
            gx = np.floor((-ext + s * 2 * ext) / 16.0 + 0.5)
            gz = np.floor((-ext + t * 2 * ext) / 16.0 + 0.5)
            checker = ((gx + gz) % 2 == 0)
            base = np.where(checker, 112.0, 96.0)
            out = np.empty((len(s), 4), np.float32)
            out[:, 0] = base
            out[:, 1] = base + 4
            out[:, 2] = base + 6
            out[:, 3] = 255
            return out

        if abs(pitch_deg) > 0.5:
            draw_face(o, es, et, 1.0, ground_sampler)
        # Ground line through the creature's feet, across the view; hidden where the creature stands in front of it
        rh = np.array([right[0], 0, right[2]])
        rh /= np.linalg.norm(rh) + 1e-12
        pts = np.array([[0, gy, 0]]) + np.linspace(-40, 40, 4000)[:, None] * rh[None, :]
        sx, sy = project(pts)
        lam = (pts - eye) @ fwd if not perspective else np.linalg.norm(pts - eye, axis=1)
        for dy in range(-max(1, ss // 2), max(1, ss // 2) + 1):
            xi = np.round(sx - 0.5).astype(int)
            yi = np.round(sy - 0.5).astype(int) + dy
            ok = (xi >= 0) & (xi < W) & (yi >= 0) & (yi < H)
            xi, yi, ll = xi[ok], yi[ok], lam[ok]
            vis = ll <= zbuf[yi, xi] + 0.05
            color[yi[vis], xi[vis]] = (150, 156, 166)

    hit = np.isfinite(zbuf)
    if bg is None:
        out = np.zeros((H, W, 4), np.float32)
        out[..., :3] = color
        out[..., 3] = np.where(hit, 255, 0)
        img = Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), "RGBA")
    else:
        out = np.empty((H, W, 3), np.float32)
        out[:] = bg
        out[hit] = color[hit]
        # The line drawn on empty background
        line = (~hit) & (color.sum(axis=2) > 0)
        out[line] = color[line]
        img = Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), "RGB")
    if ss > 1:
        img = img.resize((int(size[0]), int(size[1])), Image.BOX)
    return img


def _font(px):
    try:
        return ImageFont.load_default(size=px)
    except TypeError:
        return ImageFont.load_default()


def contact_sheet(images, cols, labels=None, pad=6, bg=(30, 32, 38), label_color=(220, 224, 232)):
    """Lays images out in a grid (cols wide), each with an optional label under it."""
    if not images:
        return Image.new("RGB", (1, 1), bg)
    cols = max(1, int(cols))
    rows = (len(images) + cols - 1) // cols
    cw = max(im.width for im in images)
    ch = max(im.height for im in images)
    lh = 18 if labels else 0
    sheet = Image.new("RGB", (cols * (cw + pad) + pad, rows * (ch + lh + pad) + pad), bg)
    draw = ImageDraw.Draw(sheet)
    font = _font(14)
    for i, im in enumerate(images):
        r, c = divmod(i, cols)
        x = pad + c * (cw + pad)
        y = pad + r * (ch + lh + pad)
        sheet.paste(im.convert("RGB"), (x, y))
        if labels and i < len(labels) and labels[i]:
            draw.text((x + 2, y + ch + 2), str(labels[i]), fill=label_color, font=font)
    return sheet
