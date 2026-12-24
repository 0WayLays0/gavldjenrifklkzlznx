#version 150

// The world as the void leaves it, on the picture (client/render/umbra/VoidSight): its colours gone (Drain); or all of it
// pale and empty, only what is black still there (Pale); and cut in two along a line, its halves slid apart (Slip), nothing
// between them (Gap). The line: the points p where p.x * LineX + p.y * LineY = LineC, p from -1 to 1 up the picture.
// Under a black sun (Night) there is next to no light left, but for what shines white. To one who is afraid (Fear) it is
// darker from the edges in, closer at each beat of their heart (Beat), and something goes by at the edge of their sight:
// a blurred shape (ShadeK) at ShadeX, from -1 to 1 across the picture.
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
uniform float Night;
uniform float Fear;
uniform float Beat;
uniform float ShadeX;
uniform float ShadeK;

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

// Someone standing there, near, seen as one sees what has just gone by: a head, shoulders, the rest lost
float shade(vec2 p, float aspect) {
    vec2 q = vec2(p.x - ShadeX * aspect, p.y);
    q.x += 0.10 * (noise(vec2(q.y * 2.4, Clock * 2.0)) - 0.5);
    float head = length((q - vec2(0.0, 0.50)) * vec2(1.05, 0.88)) - 0.17;
    float wide = mix(0.52, 0.33, smoothstep(-0.9, 0.12, q.y));
    vec2 b = abs(q - vec2(0.0, -0.75)) - vec2(wide - 0.20, 0.80);
    float body = length(max(b, 0.0)) + min(max(b.x, b.y), 0.0) - 0.20;
    float d = min(head, body), join = clamp(0.5 + 0.5 * (body - head) / 0.16, 0.0, 1.0);
    d = mix(body, head, join) - 0.16 * join * (1.0 - join);
    return 1.0 - smoothstep(-0.13, 0.20, d);
}

void main() {
    float aspect = oneTexel.y / max(oneTexel.x, 1e-6);
    vec2 n = vec2(LineX, LineY), p = (texCoord - 0.5) * vec2(2.0 * aspect, 2.0);
    float off = dot(p, n) - LineC, side = off < 0.0 ? -1.0 : 1.0;
    vec2 uv = texCoord;
    if (Slip != 0.0) {
        uv += vec2(-n.y, n.x) * side * Slip / vec2(2.0 * aspect, 2.0);
    }
    uv = 0.5 + (uv - 0.5) * (1.0 - 0.014 * Beat * Fear);
    uv = clamp(uv, oneTexel, 1.0 - oneTexel);
    vec3 c = texture(DiffuseSampler, uv).rgb;
    float there = 0.0;
    if (ShadeK > 0.001) {
        there = shade(p, aspect) * ShadeK;
        if (there > 0.004) {
            // What is behind it is dragged along
            vec3 all = c;
            for (int i = 1; i < 6; i++) {
                float d = float(i) * 0.011 * there;
                all += texture(DiffuseSampler, clamp(uv + vec2(d, 0.0), oneTexel, 1.0 - oneTexel)).rgb + texture(DiffuseSampler, clamp(uv - vec2(d, 0.0), oneTexel, 1.0 - oneTexel)).rgb;
            }
            c = all / 11.0;
        }
    }
    float lum = dot(c, vec3(0.299, 0.587, 0.114));
    if (Drain > 0.001) {
        vec3 grey = vec3(lum) * vec3(0.95, 0.99, 1.05);
        // What is left of it is harder: its darks darker
        grey = mix(grey, grey * grey * (3.0 - 2.0 * grey), 0.55);
        c = mix(c, grey, Drain);
    }
    if (Night > 0.001) {
        c *= mix(1.0 - Night, 1.0, smoothstep(0.90, 0.99, min(c.r, min(c.g, c.b))));
    }
    if (Fear > 0.001) {
        vec2 e = (texCoord - 0.5) * 2.0;
        float edge = smoothstep(0.10, 1.55, dot(e, e) * (1.0 + 0.35 * Beat));
        c *= 1.0 - Fear * (0.30 + 0.62 * edge);
        c *= 1.0 - 0.94 * there;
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
