#!/usr/bin/env python3
"""The game masters' colour filter over a player's screen (/ecran): the screen's own shader, which turns the picture to
black and white, sepia, a tint, a night, a negative... (rp/screen/ScreenFilter and rp/screen/client/ScreenFilterClient
set its numbers; each look is a few of them); the blind screen (/ecran ... aveugle), all black but for the outlines
that sounds light up (rp/screen/client/BlindScreen); the white cane whose taps sound out the place (item/CaneItem);
and the plain white the warmth of the living is drawn with when seeing body heat (rp/screen/client/ThermalScreen).

Called by gen_assets.py (run that one, or this file alone).
"""
import os

import gen_assets as g

SHADER_POST = {
    "targets": ["swap"],
    "passes": [
        {"name": "arcanes_oublies:screen_filter", "intarget": "minecraft:main", "outtarget": "swap"},
        {"name": "blit", "intarget": "swap", "outtarget": "minecraft:main"},
    ],
}

# The look's numbers, all floats (ScreenFilterClient.UNIFORMS, in the same order), with what they are when no look is on
LOOK_UNIFORMS = [
    ("Amount", 0.0),
    ("Saturation", 1.0),
    ("Colorize", 0.0),
    ("ColorR", 1.0), ("ColorG", 1.0), ("ColorB", 1.0),
    ("MulR", 1.0), ("MulG", 1.0), ("MulB", 1.0),
    ("Invert", 0.0),
    ("Brightness", 1.0),
    ("Contrast", 1.0),
    ("Vignette", 0.0),
]


def _uniform(name, values):
    return {"name": name, "type": "float" if name != "ProjMat" else "matrix4x4", "count": len(values), "values": values}


SHADER_PROGRAM = {
    "blend": {"func": "add", "srcrgb": "one", "dstrgb": "zero"},
    "vertex": "sobel",
    "fragment": "arcanes_oublies:screen_filter",
    "attributes": ["Position"],
    "samplers": [{"name": "DiffuseSampler"}],
    "uniforms": [_uniform("ProjMat", [1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0]),
                 _uniform("InSize", [1.0, 1.0]),
                 _uniform("OutSize", [1.0, 1.0])] + [_uniform(n, [v]) for n, v in LOOK_UNIFORMS],
}

SHADER_FRAGMENT = """#version 150

// The game masters' colour filter over a player's screen (/ecran, arcanes_oublies): the colour drained (black and
// white), the picture coloured by its own light (sepia, red, night...), multiplied, turned negative, darkened or made
// brighter, its contrast changed, its edges darkened; Amount mixes it with the picture as it was.
// Written by tools/screen_assets.py.

uniform sampler2D DiffuseSampler;

in vec2 texCoord;
in vec2 oneTexel;

uniform float Amount;
uniform float Saturation;
uniform float Colorize;
uniform float ColorR;
uniform float ColorG;
uniform float ColorB;
uniform float MulR;
uniform float MulG;
uniform float MulB;
uniform float Invert;
uniform float Brightness;
uniform float Contrast;
uniform float Vignette;

out vec4 fragColor;

void main() {
    vec3 base = texture(DiffuseSampler, texCoord).rgb;
    const vec3 LUMA = vec3(0.299, 0.587, 0.114);
    float light = dot(base, LUMA);
    vec3 c = mix(vec3(light), base, Saturation);
    // Coloured by its own light: the dark stays dark, the light takes the colour, the brightest goes towards white
    vec3 tone = vec3(ColorR, ColorG, ColorB);
    tone = tone / max(dot(tone, LUMA), 0.05);
    vec3 toned = mix(light * tone, vec3(1.0), smoothstep(0.7, 1.0, light) * 0.4);
    c = mix(c, toned, Colorize);
    c *= vec3(MulR, MulG, MulB);
    c = mix(c, 1.0 - c, Invert);
    c = (c - 0.5) * Contrast + 0.5;
    c *= Brightness;
    float edge = smoothstep(0.3, 0.95, length((texCoord - 0.5) * vec2(1.25, 1.0)) * 1.25);
    c *= 1.0 - Vignette * edge;
    fragColor = vec4(mix(base, clamp(c, 0.0, 1.0), clamp(Amount, 0.0, 1.0)), 1.0);
}
"""


# ------------------------------------------------------------------------------------------------- the blind screen

BLIND_PULSES = 8

BLIND_POST = {
    "targets": ["swap"],
    "passes": [
        {"name": "arcanes_oublies:screen_blind", "intarget": "minecraft:main", "outtarget": "swap",
         "auxtargets": [{"name": "DepthSampler", "id": "minecraft:main:depth"}]},
        {"name": "blit", "intarget": "swap", "outtarget": "minecraft:main"},
    ],
}


def _blind_uniform_names():
    """The blind screen's numbers, all floats (rp/screen/client/BlindScreen sets them by these names)."""
    names = ["Amount", "ColR", "ColG", "ColB", "FwdX", "FwdY", "FwdZ", "CamX", "CamY", "CamZ"]
    names += [f"M{c}{r}" for c in range(4) for r in range(4)]
    for i in range(BLIND_PULSES):
        names += [f"P{i}X", f"P{i}Y", f"P{i}Z", f"P{i}R", f"P{i}A"]
    return names


BLIND_PROGRAM = {
    "blend": {"func": "add", "srcrgb": "one", "dstrgb": "zero"},
    "vertex": "sobel",
    "fragment": "arcanes_oublies:screen_blind",
    "attributes": ["Position"],
    "samplers": [{"name": "DiffuseSampler"}, {"name": "DepthSampler"}],
    "uniforms": [_uniform("ProjMat", [1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0]),
                 _uniform("InSize", [1.0, 1.0]),
                 _uniform("OutSize", [1.0, 1.0])] + [_uniform(n, [0.0]) for n in _blind_uniform_names()],
}


def _blind_fragment():
    decl = "\n".join(f"uniform float {n};" for n in _blind_uniform_names())
    pulses = "\n".join(f"""    {{
        vec3 o = vec3(P{i}X, P{i}Y, P{i}Z);
        float d = length(p - o), r = P{i}R, a = P{i}A;
        float front = exp(-((d - r) * (d - r)) / 0.5);
        float trail = d < r ? exp(-(r - d) / 4.0) : 0.0;
        reveal = max(reveal, a * (front + 0.6 * trail));
        ring = max(ring, a * front);
    }}""" for i in range(BLIND_PULSES))
    pulses = "\n".join("    " + line for line in pulses.split("\n"))
    return f"""#version 150

// The blind screen (/ecran ... aveugle, arcanes_oublies): all black, but every sound sends out a wave, and where it
// passes the outlines of what is there light up a moment (the edges of the blocks, the silhouettes of creatures),
// then fade into the dark again. The picture's depth gives each pixel's place in the world, relative to the camera
// (the inverse of the projection and the camera's turn, M); CamX/Y/Z is where the camera stands within a block grid,
// for the blocks' edges; the waves (P0 to P{BLIND_PULSES - 1}) are where each sound was, how far its front has gone, how
// strong it still is. Written by tools/screen_assets.py.

uniform sampler2D DiffuseSampler;
uniform sampler2D DepthSampler;

in vec2 texCoord;
in vec2 oneTexel;

{decl}

out vec4 fragColor;

vec3 placeAt(vec2 uv, float depth) {{
    mat4 inv = mat4(M00, M01, M02, M03, M10, M11, M12, M13, M20, M21, M22, M23, M30, M31, M32, M33);
    vec4 w = inv * vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    return w.xyz / w.w;
}}

float nearness(vec2 uv) {{
    vec3 q = placeAt(uv, texture(DepthSampler, uv).r);
    return 1.0 / max(dot(q, vec3(FwdX, FwdY, FwdZ)), 0.001);
}}

void main() {{
    vec4 base = texture(DiffuseSampler, texCoord);
    float depth = texture(DepthSampler, texCoord).r;
    vec3 colour = vec3(ColR, ColG, ColB);
    // Each pixel's place, and how it changes from one pixel to the next: worked out for every pixel, sky or not
    // (derivatives are only sound outside branches that differ between neighbours)
    vec3 p = placeAt(texCoord, depth);
    vec3 n = cross(dFdx(p), dFdy(p));
    vec3 wp = p + vec3(CamX, CamY, CamZ);
    vec3 fw = max(fwidth(wp), vec3(1e-4));
    vec3 dark = vec3(0.0);
    if (depth < 0.99999) {{
        // Silhouettes: where the nearness bends (flat faces have none)
        vec2 ox = vec2(oneTexel.x, 0.0), oy = vec2(0.0, oneTexel.y);
        float c = nearness(texCoord);
        float bend = (abs(nearness(texCoord - ox) + nearness(texCoord + ox) - 2.0 * c)
                + abs(nearness(texCoord - oy) + nearness(texCoord + oy) - 2.0 * c)) / c;
        float edge = smoothstep(0.02, 0.12, bend);
        // The blocks' edges: lines where a face meets the block grid (only faces along the world's axes)
        float nl = length(n);
        float grid = 0.0;
        if (nl > 1e-9) {{
            vec3 an = abs(n / nl);
            if (max(an.x, max(an.y, an.z)) > 0.97) {{
                vec3 g = abs(fract(wp - 0.5) - 0.5) / fw;
                float line = 1e4;
                if (an.x < 0.9) line = min(line, g.x);
                if (an.y < 0.9) line = min(line, g.y);
                if (an.z < 0.9) line = min(line, g.z);
                grid = 1.0 - clamp(line - 0.6, 0.0, 1.0);
            }}
        }}
        float reveal = 0.0, ring = 0.0;
{pulses}
        reveal = min(reveal, 1.0);
        float lit = reveal * (clamp(edge + 0.55 * grid, 0.0, 1.0) + 0.05) + 0.22 * ring;
        dark = colour * lit;
    }}
    fragColor = vec4(mix(base.rgb, clamp(dark, 0.0, 1.0), clamp(Amount, 0.0, 1.0)), 1.0);
}}
"""


def _write_text(rel, text):
    path = os.path.join(g.ROOT, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(text)
    print("wrote", os.path.relpath(path))


# ------------------------------------------------------------------------------------------------- the white cane

CANE_WHITE = (240, 240, 234)
CANE_SHADE = (168, 171, 178)
CANE_RED = (206, 38, 42)
CANE_RED_DARK = (138, 22, 28)
CANE_GRIP = (44, 42, 46)
CANE_GRIP_LIGHT = (92, 88, 92)
CANE_TIP = (70, 70, 76)


def cane_texture():
    """A white cane across the square, its black grip at the top right, a red band and a dark tip at the bottom left:
    two pixels wide, the upper edge lit, the lower one in shade."""
    from PIL import Image
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for x in range(1, 14):
        if x == 1:
            lit, shade = CANE_TIP, CANE_TIP
        elif x in (3, 4):
            lit, shade = CANE_RED, CANE_RED_DARK
        elif x >= 10:
            lit, shade = CANE_GRIP_LIGHT, CANE_GRIP
        else:
            lit, shade = CANE_WHITE, CANE_SHADE
        img.putpixel((x, 14 - x), lit + (255,))
        img.putpixel((x, 15 - x), shade + (255,))
    return img


# Held like a tool in first person; in the third person it hangs from the hand by its grip, its tip a little ahead,
# down to the ground (rotated in the hand's own frame, where -z runs down the arm and +y ahead)
CANE_MODEL = {
    "parent": "minecraft:item/handheld",
    "textures": {"layer0": "arcanes_oublies:item/cane"},
    "display": {
        "thirdperson_righthand": {"rotation": [110, 0, 45], "translation": [0, 2, -6], "scale": [0.85, 0.85, 0.85]},
        "thirdperson_lefthand": {"rotation": [110, 0, -45], "translation": [0, 2, -6], "scale": [0.85, 0.85, 0.85]},
    },
}


# ------------------------------------------------------------------------------------------------- body heat

def heat_white():
    """Plain white: the creatures' shapes drawn again in it, their colour that of their heat (ThermalScreen)."""
    from PIL import Image
    return Image.new("RGBA", (16, 16), (255, 255, 255, 255))


def main():
    g.save(cane_texture(), "textures/item/cane.png")
    g.save(heat_white(), "textures/misc/heat_white.png")
    g.write_json("models/item/cane.json", CANE_MODEL)
    g.write_json("shaders/post/screen_filter.json", SHADER_POST)
    g.write_json("shaders/program/screen_filter.json", SHADER_PROGRAM)
    _write_text("shaders/program/screen_filter.fsh", SHADER_FRAGMENT)
    g.write_json("shaders/post/screen_blind.json", BLIND_POST)
    g.write_json("shaders/program/screen_blind.json", BLIND_PROGRAM)
    _write_text("shaders/program/screen_blind.fsh", _blind_fragment())


if __name__ == "__main__":
    main()
