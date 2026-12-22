#version 150

// The ground of a false place, laid over the true one: marble, a sky one walks on, wheels of letters.
// uv: how far from the middle, in blocks; red: which place; green: how large it is over 32; alpha: how much there

uniform vec4 ColorModulator;
uniform float GameTime;

in vec3 way;
in vec3 facing;
in vec4 tint;
in vec3 lit;
in vec2 uv;

out vec4 fragColor;

const vec3 EMERALD = vec3(0.16, 0.92, 0.52), GOLD = vec3(1.0, 0.80, 0.36);

float hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y);
}

float cloud(vec2 p) {
    return noise(p) * 0.52 + noise(p * 2.1 + 7.0) * 0.26 + noise(p * 4.3 + 19.0) * 0.14 + noise(p * 8.7 + 41.0) * 0.08;
}

float line(vec2 p, vec2 a, vec2 b) {
    vec2 q = p - a, r = b - a;
    return length(q - r * clamp(dot(q, r) / dot(r, r), 0.0, 1.0));
}

// A letter no one ever wrote: a stem, and a few strokes off it. p from 0 to 1 across its cell
float letter(vec2 p, float h) {
    float a = fract(h * 7.13), b = fract(h * 13.7), c = fract(h * 29.3), e = fract(h * 51.1);
    float d = line(p, vec2(0.5, 0.14), vec2(0.5, 0.86));
    float s = a > 0.5 ? 1.0 : -1.0;
    d = min(d, line(p, vec2(0.5, 0.30 + 0.4 * b), vec2(0.5 + s * 0.27, 0.16 + 0.68 * c)));
    d = min(d, line(p, vec2(0.5, 0.34 + 0.4 * c), vec2(0.5 - s * 0.27, 0.16 + 0.68 * e)));
    if (e > 0.45) {
        d = min(d, line(p, vec2(0.5 - 0.24, 0.14 + 0.72 * step(0.5, b)), vec2(0.5 + 0.24, 0.14 + 0.72 * step(0.5, b))));
    }
    if (b > 0.7) {
        d = min(d, abs(length(p - vec2(0.5, 0.5)) - 0.2));
    }
    return d;
}

// A band of letters: along (in letters) and across (-1 to 1) it. How bright it is there
float band(float along, float across, float soft, float seed) {
    if (abs(across) > 1.25) {
        return 0.0;
    }
    float lines = smoothstep(0.05 + soft, 0.0, abs(abs(across) - 1.0)) * 0.9 + smoothstep(0.03 + soft, 0.0, abs(abs(across) - 1.16)) * 0.5;
    float d = letter(vec2(fract(along), across * 0.5 + 0.5), hash(vec2(floor(along), seed)));
    return lines + (abs(across) < 1.0 ? smoothstep(0.055 + soft, 0.02, d) + 0.35 * smoothstep(0.24, 0.0, d) : 0.0);
}
vec3 marble(vec2 p) {
    float v = cloud(p * 0.9 + 1.8 * cloud(p * 0.55 + 3.0));
    vec3 c = mix(vec3(0.030, 0.135, 0.090), vec3(0.090, 0.330, 0.215), smoothstep(0.25, 0.75, v));
    return c + vec3(0.42, 0.62, 0.48) * smoothstep(0.022, 0.0, abs(v - 0.5)) * 0.55;
}

void main() {
    float time = GameTime * 1200.0, r = length(uv), all = tint.g * 32.0, there = tint.a * ColorModulator.a;
    // From the middle out
    float front = there * (all + 1.5) - r + 0.8 * cloud(uv * 1.3);
    if (front < 0.0 || r > all) {
        discard;
    }
    vec3 d = normalize(way), c;
    float soft = 0.004 * length(way);
    if (tint.r < 0.25) {
        vec2 id = floor(uv / 2.0), q = fract(uv / 2.0);
        c = marble(uv + id * 7.0) * (0.85 + 0.55 * fract(dot(id, vec2(0.5))));
        c += GOLD * 0.42 * smoothstep(0.020 + soft, 0.0, min(min(q.x, 1.0 - q.x), min(q.y, 1.0 - q.y)));
        // Polished: the lamps overhead lie in it
        vec2 p = uv + d.xz / max(-d.y, 0.05) * 11.0;
        vec2 lq = fract(p / 3.5) - 0.5, lid = floor(p / 3.5);
        c += GOLD * 0.30 * step(0.5, fract((lid.x + lid.y) * 0.5)) * smoothstep(0.28, 0.0, length(lq)) * exp(-length(p - uv) * 0.03);
        c += GOLD * band(atan(uv.y, uv.x) * 36.0 / 6.2832 + time * 0.1, (r - 4.2) / 0.42, soft, 9.0) * 0.55;
    } else if (tint.r < 0.75) {
        float down = max(-d.y, 0.02);
        c = mix(vec3(1.0, 0.72, 0.42), vec3(0.10, 0.36, 0.40), smoothstep(0.0, 0.62, down));
        c = mix(c, vec3(0.05, 0.20, 0.26), smoothstep(0.45, 1.0, down));
        for (int i = 1; i >= 0; i--) {
            float t = (i == 0 ? 13.0 : 30.0) / down;
            vec2 p = (uv + d.xz * t) * 0.045 + float(i + 1) * 17.0 + vec2(time * 0.012, 0.0);
            float k = smoothstep(0.44, 0.74, cloud(p + cloud(p * 1.7) * 0.8));
            float light = clamp(0.5 + (cloud(p + vec2(0.14, -0.19)) - cloud(p)) * -3.0, 0.0, 1.0);
            c = mix(c, mix(vec3(0.62, 0.42, 0.44), vec3(1.0, 0.90, 0.74), light), k * exp(-t * 0.0075) * 0.95);
        }
        // As if on still water: a ring runs over it now and then
        float ring = fract(time * 0.12) * all;
        c += vec3(1.0, 0.92, 0.75) * smoothstep(0.22, 0.0, abs(r - ring)) * 0.35 * (1.0 - ring / all);
    } else {
        c = vec3(0.012, 0.070, 0.050) + vec3(0.03, 0.22, 0.13) * smoothstep(0.4, 0.8, cloud(uv * 0.35 + time * 0.03));
        float a = atan(uv.y, uv.x) / 6.2832;
        for (int i = 0; i < 4; i++) {
            float f = float(i), at = 2.0 + 2.9 * f, wide = 0.38 + 0.05 * f;
            float n = floor(at * 6.2832 / (wide * 1.5));
            float on = band(a * n + time * (mod(f, 2.0) < 0.5 ? 0.35 : -0.22), (r - at) / wide, soft, f + 4.0);
            c += mix(GOLD, EMERALD, mod(f, 2.0) * 0.75) * on * 0.85;
        }
    }
    c += mix(EMERALD, GOLD, 0.6) * smoothstep(0.7, 0.0, front) * 1.2;
    fragColor = vec4(min(c, vec3(1.0)) * ColorModulator.rgb, 1.0);
}
