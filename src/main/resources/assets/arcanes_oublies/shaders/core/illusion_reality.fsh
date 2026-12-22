#version 150

// A false place (False Reality): what one sees from inside a dome in the place of the world: a hall of green marble that
// does not end, a sky, a night of golden letters. It is as large as it looks: one's steps move one in it. From outside,
// the dome is a globe of light no one sees into.
//
// uv: where one looks from, x and z from the dome's middle; green and blue: how high, over 256, from 128 below
// red: which place (0, 1, 2) times 64, and how large it is, in half blocks; alpha: how much there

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

// Columns every so often, for ever; a ceiling in squares, a lamp in one of two
vec3 hall(vec3 e, vec3 d, float time) {
    const float APART = 7.0, HIGH = 11.0, THICK = 0.82;
    vec3 haze = mix(vec3(0.10, 0.34, 0.24), vec3(0.62, 0.62, 0.34), 0.25 + 0.2 * d.y);
    float near = 1.0e6;
    vec3 c = haze;
    // Ceiling and floor
    float t = d.y > 0.0 ? (HIGH - e.y) / d.y : (-0.4 - e.y) / d.y;
    if (t > 0.0) {
        vec2 p = e.xz + d.xz * t;
        near = t;
        if (d.y > 0.0) {
            vec2 q = fract(p / 3.5) - 0.5, id = floor(p / 3.5);
            float rim = max(abs(q.x), abs(q.y));
            c = marble(p * 0.6) * 0.8;
            c = mix(c, GOLD * vec3(0.75, 0.62, 0.40), smoothstep(0.40, 0.415, rim) * smoothstep(0.475, 0.46, rim));
            float lamp = step(0.5, fract((id.x + id.y) * 0.5));
            c += GOLD * lamp * (smoothstep(0.17, 0.12, length(q)) * 1.6 + 0.5 * smoothstep(0.42, 0.0, length(q)));
            c += EMERALD * (1.0 - lamp) * band(atan(q.y, q.x) * 12.0 / 6.2832 + time * 0.1, (length(q) - 0.27) / 0.055, 0.02 + t * 0.004, 3.0) * 0.4;
        } else {
            vec2 q = fract(p / 2.0);
            c = marble(p + floor(p / 2.0) * 7.0) * (0.75 + 0.5 * fract(dot(floor(p / 2.0), vec2(0.5))));
            c += GOLD * 0.30 * smoothstep(0.03, 0.0, min(min(q.x, 1.0 - q.x), min(q.y, 1.0 - q.y)));
        }
    }
    // From one column's square to the next
    vec2 cell = floor(e.xz / APART), step2 = sign(d.xz), inv = 1.0 / max(abs(d.xz), vec2(1.0e-5));
    vec2 side = (step2 * (cell - e.xz / APART) + step2 * 0.5 + 0.5) * inv * APART;
    for (int i = 0; i < 22; i++) {
        vec2 m = (cell + 0.5) * APART - e.xz;
        float len = length(d.xz);
        vec2 dir = d.xz / max(len, 1.0e-5);
        float along = dot(m, dir), off = dot(m, m) - along * along;
        if (off < THICK * THICK * 1.7) {
            // A foot and a head wider than the rest
            for (int k = 0; k < 2; k++) {
                float r = k == 0 ? THICK * 1.28 : THICK;
                if (off >= r * r) {
                    continue;
                }
                float h = (along - sqrt(r * r - off)) / len;
                float y = e.y + d.y * h;
                bool wide = y < 0.7 || y > HIGH - 1.3;
                if (h > 0.0 && h < near && (k == 1 || wide) && y < HIGH && y > -0.4) {
                    near = h;
                    vec2 n = (e.xz + d.xz * h - (cell + 0.5) * APART) / r;
                    float a = atan(n.y, n.x);
                    vec3 stone = marble(vec2(a * 2.6 + cell.x * 5.0, y * 0.7 + cell.y * 3.0));
                    float flute = 0.72 + 0.28 * abs(sin(a * 9.0));
                    vec3 gold = GOLD * vec3(0.70, 0.56, 0.36) * (0.55 + 0.45 * abs(sin(a * 18.0 + y * 9.0)));
                    c = wide ? gold : stone * flute * 1.25;
                    c = mix(c, gold * 1.25, smoothstep(0.10, 0.07, abs(y - 1.0)) + smoothstep(0.10, 0.07, abs(y - HIGH + 1.7)));
                    float up = band(a * 9.0 / 6.2832 * 2.0 + time * 0.12, (y - 5.2) / 0.42, 0.02 + h * 0.003, cell.x * 3.0 + cell.y);
                    c *= 0.45 + 0.75 * clamp(dot(n, normalize(vec2(-0.6, 0.5))) * 0.5 + 0.5, 0.0, 1.0);
                    c += EMERALD * up * 0.75;
                }
            }
            if (near < 1.0e5 && near < length(m)) {
                break;
            }
        }
        if (side.x < side.y) {
            side.x += inv.x * APART;
            cell.x += step2.x;
        } else {
            side.y += inv.y * APART;
            cell.y += step2.y;
        }
    }
    return mix(haze, c, exp(-near * 0.030));
}

// The hour the sun goes, above and below: clouds over one's head and under one's feet
vec3 heights(vec3 e, vec3 d, float time) {
    float h = d.y;
    vec3 sun = normalize(vec3(0.55, 0.16, -0.75));
    float s = max(dot(d, sun), 0.0);
    vec3 c = mix(vec3(1.0, 0.72, 0.42), vec3(0.10, 0.36, 0.40), smoothstep(0.0, 0.62, abs(h)));
    c = mix(c, vec3(0.05, 0.20, 0.26), smoothstep(0.45, 1.0, abs(h)));
    c += vec3(1.0, 0.62, 0.26) * (pow(s, 6.0) * 0.35 + pow(s, 60.0) * 0.5) + vec3(1.0, 0.95, 0.75) * smoothstep(0.9975, 0.9985, s);
    // A ring round the sun, of letters
    float a = acos(clamp(dot(d, sun), -1.0, 1.0));
    vec3 u = normalize(cross(sun, vec3(0, 1, 0))), v = cross(sun, u);
    c += GOLD * band(atan(dot(d, v), dot(d, u)) * 40.0 / 6.2832 + time * 0.15, (a - 0.30) / 0.026, 0.05, 5.0) * 0.7;
    for (int i = 0; i < 3; i++) {
        float y = i == 0 ? 34.0 : i == 1 ? -13.0 : -30.0, t = (y - e.y) / h;
        if (t > 0.0 && t < 900.0) {
            vec2 p = (e.xz + d.xz * t) * 0.045 + float(i) * 17.0 + vec2(time * 0.012, 0.0);
            float k = smoothstep(0.44, 0.74, cloud(p + cloud(p * 1.7) * 0.8));
            float light = clamp(0.5 + (cloud(p + sun.xz * 0.25) - cloud(p)) * -3.0, 0.0, 1.0);
            vec3 w = mix(vec3(0.62, 0.42, 0.44), vec3(1.0, 0.90, 0.74), light);
            c = mix(c, w, k * exp(-t * 0.0075) * 0.95);
        }
    }
    return c;
}

// A deep green night, wheels of golden letters turning in it one inside the other
vec3 letters(vec3 d, float time) {
    vec2 p = vec2(atan(d.z, d.x) * 1.6, d.y * 2.2);
    float veil = cloud(vec2(p.x * 1.2 + sin(p.x * 2.0) * 0.4, p.y * 0.5 - time * 0.02));
    vec3 c = mix(vec3(0.010, 0.060, 0.045), vec3(0.020, 0.160, 0.105), 0.5 + 0.5 * d.y);
    c += vec3(0.05, 0.42, 0.24) * smoothstep(0.42, 0.85, veil) * (0.35 + 0.65 * abs(d.y));
    for (int i = 0; i < 5; i++) {
        float f = float(i);
        vec3 axis = normalize(vec3(sin(f * 2.1) * 0.8, 1.0 - f * 0.28, cos(f * 1.7) * 0.8));
        vec3 u = normalize(cross(axis, vec3(0.3, 0.1, 1.0))), v = cross(axis, u);
        float a = acos(clamp(dot(d, axis), -1.0, 1.0)), turn = atan(dot(d, v), dot(d, u)) / 6.2832;
        float at = 0.55 + 0.27 * f, wide = 0.050 + 0.012 * f;
        float n = floor(sin(at) * 6.2832 / (wide * 1.5));
        float on = band(turn * n + time * (mod(f, 2.0) < 0.5 ? 0.35 : -0.22), (a - at) / wide, 0.03, f);
        c += mix(GOLD, EMERALD, mod(f, 2.0) * 0.75) * on * (0.95 - 0.10 * f);
        c += mix(GOLD, EMERALD, mod(f, 2.0) * 0.75) * 0.10 * smoothstep(3.5, 0.0, abs(a - at) / wide);
    }
    return c;
}

// The dome from outside
vec3 globe(vec3 n, float turned, float time) {
    float lon = atan(n.z, n.x) / 6.2832;
    float flow = cloud(vec2(n.x * 3.4 + n.y * 1.7, n.z * 3.4 - n.y * 1.3 - time * 0.06) + cloud(n.xy * 3.0 + n.z * 2.0 + time * 0.05) * 1.5);
    vec3 c = mix(vec3(0.015, 0.110, 0.075), vec3(0.070, 0.420, 0.260), smoothstep(0.25, 0.8, flow));
    c += GOLD * smoothstep(0.03, 0.0, abs(flow - 0.52)) * 0.30;
    c += GOLD * band(fract(lon + time * 0.004) * 60.0, (n.y - 0.22) / 0.060, 0.02, 1.0) * 0.95;
    c += EMERALD * band(fract(lon - time * 0.006) * 44.0, (n.y - 0.52) / 0.050, 0.02, 2.0) * 0.8;
    return c + mix(EMERALD, GOLD, 0.25) * pow(turned, 2.2) * 0.9;
}

void main() {
    float time = GameTime * 1200.0, there = tint.a * ColorModulator.a, edge = 0.0;
    float red = floor(tint.r * 255.0 + 0.5), place = floor(red / 64.0), large = mod(red, 64.0) * 0.5;
    float high = (floor(tint.g * 255.0 + 0.5) * 256.0 + floor(tint.b * 255.0 + 0.5)) / 65535.0 * 256.0 - 128.0;
    vec3 eye = vec3(uv.x, high, uv.y), n = normalize(eye + way), d = normalize(way);
    if (there < 0.995) {
        // It closes from the ground up, in ragged tongues of light
        float at = clamp(n.y, 0.0, 1.0) * 0.78 + 0.20 * cloud(vec2(atan(n.z, n.x) * 5.0, n.y * 4.0 + 3.0));
        if (at > there) {
            discard;
        }
        edge = smoothstep(0.09, 0.0, there - at);
    }
    bool out1 = dot(eye, eye) > large * large;
    if (out1 && dot(n, d) > 0.0) {
        // Its far side, that the near one hides
        discard;
    }
    vec3 c = out1 ? globe(n, 1.0 - abs(dot(n, d)), time) : place < 0.5 ? hall(eye, d, time) : place < 1.5 ? heights(eye, d, time) : letters(d, time);
    c += mix(EMERALD, GOLD, 0.6) * edge * 1.6;
    fragColor = vec4(min(c, vec3(1.0)) * ColorModulator.rgb, 1.0);
}
