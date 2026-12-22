#version 150

// A chasm that is not there (Mirage): looking at the ground, one sees down into it, block by block, lava far below.
// Nothing is dug: this is drawn on the ground itself.
//
// uv: blocks from the middle, along it and across it (whole numbers fall on the blocks' edges)
// facing: up, or along z when the chasm runs along z
// red: how long it is over 16; green: which one it is; alpha: how far it has opened

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float GameTime;

in vec3 way;
in vec3 facing;
in vec4 tint;
in vec3 lit;
in vec2 uv;

out vec4 fragColor;

const float DEEP = 15.0;

float hash(vec3 p) {
    p = fract(p * 0.1031);
    p += dot(p, p.zyx + 31.32);
    return fract((p.x + p.y) * p.z);
}

// Whether the block at i (down: negative) is gone
bool open(vec3 i, float half1, float seed, float there) {
    float a = (i.x + 0.5) / half1;
    if (abs(a) >= 0.99) {
        return false;
    }
    float bend = sin(i.x * 0.7 + seed * 6.0) * 1.1;
    float wide = (0.7 + 2.4 * sqrt(1.0 - a * a)) * there * (1.0 + 0.05 * i.y) + (hash(vec3(i.x, floor(i.y / 2.0), seed * 17.0 + step(0.0, i.z - bend))) - 0.5) * 1.2;
    return abs(i.z + 0.5 - bend) < wide;
}

void main() {
    // To the byte: the least difference from one point to the next would make other rocks
    float half1 = floor(tint.r * 255.0 + 0.5) / 255.0 * 16.0, seed = floor(tint.g * 255.0 + 0.5) / 255.0 * 8.0, there = tint.a * ColorModulator.a, time = GameTime * 1200.0;
    vec3 d = normalize(way);
    if (facing.z > 0.5) {
        // It runs the other way: x and z change places
        d = d.zyx;
    }
    vec3 p = vec3(uv.x, -0.001, uv.y), cell = floor(p + vec3(1.0e-4, 0.0, 1.0e-4));
    if (d.y > -0.01 || !open(cell, half1, seed, there)) {
        discard;
    }
    vec3 go = sign(d), inv = 1.0 / max(abs(d), vec3(1.0e-5));
    vec3 side = (go * (cell - p) + go * 0.5 + 0.5) * inv;
    vec3 n = vec3(0.0);
    float t = 0.0;
    bool lava = false;
    for (int i = 0; i < 60; i++) {
        vec3 pick = step(side.xyz, side.yzx) * step(side.xyz, side.zxy);
        t = dot(side, pick);
        side += inv * pick;
        cell += go * pick;
        n = -go * pick;
        if (cell.y < -DEEP) {
            lava = true;
            break;
        }
        if (!open(cell, half1, seed, there)) {
            break;
        }
    }
    vec3 at = p + d * t, c;
    float deep = -at.y;
    if (lava) {
        // In the game's own large points
        vec2 q = floor((at.xz + vec2(time * 0.25, 0.0)) * 8.0) / 8.0;
        float h = 0.5 + 0.25 * sin(q.x * 2.1 + time * 0.8 + sin(q.y * 1.7)) + 0.25 * sin(q.y * 2.7 - time * 0.6 + q.x);
        c = mix(vec3(0.80, 0.24, 0.03), vec3(1.0, 0.72, 0.22), h * 0.8 + 0.2 * hash(vec3(q * 8.0, 1.0)));
    } else {
        vec2 face = abs(n.x) > 0.5 ? at.zy : abs(n.y) > 0.5 ? at.xz : at.xy;
        vec3 stone = texture(Sampler0, vec2(fract(face.x), 1.0 - fract(face.y))).rgb;
        float grey = dot(stone, vec3(0.333));
        // Earth, then stone, then the deep's own dark stone
        c = deep < 2.0 + step(0.5, hash(vec3(cell.xz, 5.0))) ? grey * vec3(1.02, 0.74, 0.53) : deep < 8.0 + 2.0 * hash(vec3(cell.xz, 9.0)) ? stone : stone * vec3(0.60, 0.60, 0.66);
        float shade = abs(n.y) > 0.5 ? 1.0 : abs(n.z) > 0.5 ? 0.80 : 0.62;
        c *= shade * mix(lit, vec3(0.16), clamp(deep / 9.0, 0.0, 1.0));
        c += stone * vec3(1.0, 0.42, 0.10) * pow(clamp(deep / DEEP, 0.0, 1.0), 3.0) * 0.9;
    }
    fragColor = vec4(c * ColorModulator.rgb, 1.0);
}
