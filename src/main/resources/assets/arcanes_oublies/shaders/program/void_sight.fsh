#version 150

// The world as the void leaves it, on the picture (client/render/umbra/VoidSight): its colours gone (Drain); or all of it
// pale and empty, only what is black still there (Pale); and cut in two along a line, its halves slid apart (Slip), nothing
// between them (Gap). The line: the points p where p.x * LineX + p.y * LineY = LineC, p from -1 to 1 up the picture.
// Written by tools/umbra_assets.py.

uniform sampler2D DiffuseSampler;
uniform sampler2D DiffuseDepthSampler;

in vec2 texCoord;
in vec2 oneTexel;

uniform float Drain;
uniform float Pale;
uniform float LineX;
uniform float LineY;
uniform float LineC;
uniform float Slip;
uniform float Gap;
uniform float Clock;

out vec4 fragColor;

float hash1(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash1(i), hash1(i + vec2(1, 0)), f.x), mix(hash1(i + vec2(0, 1)), hash1(i + vec2(1, 1)), f.x), f.y);
}

float light(vec2 uv) {
    return dot(texture(DiffuseSampler, uv).rgb, vec3(0.299, 0.587, 0.114));
}

void main() {
    float aspect = oneTexel.y / max(oneTexel.x, 1e-6);
    vec2 n = vec2(LineX, LineY), p = (texCoord - 0.5) * vec2(2.0 * aspect, 2.0);
    float off = dot(p, n) - LineC, side = off < 0.0 ? -1.0 : 1.0;
    vec2 uv = texCoord;
    if (Slip != 0.0) {
        uv += vec2(-n.y, n.x) * side * Slip / vec2(2.0 * aspect, 2.0);
    }
    uv = clamp(uv, oneTexel, 1.0 - oneTexel);
    vec3 c = texture(DiffuseSampler, uv).rgb;
    float lum = dot(c, vec3(0.299, 0.587, 0.114));
    if (Drain > 0.001) {
        vec3 grey = vec3(lum) * vec3(0.95, 0.99, 1.05);
        // What is left of it is harder: its darks darker
        grey = mix(grey, grey * grey * (3.0 - 2.0 * grey), 0.55);
        c = mix(c, grey, Drain);
    }
    if (Pale > 0.001) {
        bool sky = texture(DiffuseDepthSampler, uv).r > 0.99999;
        float most = max(c.r, max(c.g, c.b));
        float black = sky ? 0.0 : 1.0 - smoothstep(0.030, 0.075, most);
        // An empty sheet, brushed over: broad strokes, all one way; the land only a paler or a darker grey on it, and its lines
        vec2 q = vec2(p.x * 0.80 + p.y * 0.60, p.y * 0.80 - p.x * 0.60);
        float brush = smoothstep(0.42, 0.60, noise(q * vec2(1.1, 4.6) + 3.0) * 0.65 + noise(q * vec2(3.1, 13.0)) * 0.35);
        float land = sky ? 1.0 : 0.62 + 0.38 * smoothstep(0.0, 0.42, sqrt(lum));
        float line = 0.0;
        if (!sky) {
            float a = light(uv + vec2(oneTexel.x * 1.5, 0.0)) - light(uv - vec2(oneTexel.x * 1.5, 0.0)), b = light(uv + vec2(0.0, oneTexel.y * 1.5)) - light(uv - vec2(0.0, oneTexel.y * 1.5));
            line = clamp(length(vec2(a, b)) * 1.6, 0.0, 0.35);
        }
        vec3 sheet = mix(vec3(0.80, 0.86, 0.87), vec3(0.95, 0.99, 1.0), brush) * land * (1.0 - line);
        c = mix(c, mix(sheet, vec3(0.0), black), Pale);
        // The white of eyes stays what it is
        c = mix(c, vec3(1.0), Pale * step(0.97, min(texture(DiffuseSampler, uv).r, texture(DiffuseSampler, uv).b)) * (sky ? 0.0 : 1.0));
    }
    if (Gap > 0.0) {
        // Ragged by a hair, thinner towards its ends
        float wide = Gap * (0.75 + 0.5 * noise(vec2(dot(p, vec2(-n.y, n.x)) * 9.0, Clock))), far = abs(off);
        c = mix(c, vec3(0.95, 0.98, 1.0), smoothstep(wide * 1.9 + 0.006, wide, far) * 0.75);
        c = mix(c, vec3(0.0), smoothstep(wide + 0.0025, wide, far));
    }
    fragColor = vec4(c, 1.0);
}
