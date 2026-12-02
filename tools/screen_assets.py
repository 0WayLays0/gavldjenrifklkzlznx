#!/usr/bin/env python3
"""The game masters' colour filter over a player's screen (/ecran): the screen's own shader, which turns the picture to
black and white, sepia, a tint, a night, a negative... (rp/screen/ScreenFilter and rp/screen/client/ScreenFilterClient
set its numbers; each look is a few of them).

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


def _write_text(rel, text):
    path = os.path.join(g.ROOT, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(text)
    print("wrote", os.path.relpath(path))


def main():
    g.write_json("shaders/post/screen_filter.json", SHADER_POST)
    g.write_json("shaders/program/screen_filter.json", SHADER_PROGRAM)
    _write_text("shaders/program/screen_filter.fsh", SHADER_FRAGMENT)


if __name__ == "__main__":
    main()
