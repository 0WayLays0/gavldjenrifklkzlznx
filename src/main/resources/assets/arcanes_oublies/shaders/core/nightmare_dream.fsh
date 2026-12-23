#version 150

// What Oneiric World shows: walls of cubes that cannot be, floors, a sky, drifting stone, in colours that turn. One who sees
// through it loses it grain by grain.
//
//   red  where in its colours   green  what (0 wall, a third floor, two thirds sky, 1 stone)   blue  how lit   alpha  how much one believes it

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float GameTime;

in vec3 toBody;
in vec4 look;
in vec2 texCoord0;
in vec3 facing;

out vec4 fragColor;

float hash1(vec3 p) {
    p = fract(p * 0.1031);
    p += dot(p, p.zyx + 31.32);
    return fract((p.x + p.y) * p.z);
}

float noise(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash1(i), hash1(i + vec3(1, 0, 0)), f.x), mix(hash1(i + vec3(0, 1, 0)), hash1(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(hash1(i + vec3(0, 0, 1)), hash1(i + vec3(1, 0, 1)), f.x), mix(hash1(i + vec3(0, 1, 1)), hash1(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}

vec3 tint(float t) {
    return 0.64 + 0.33 * cos(6.28318 * (t + vec3(0.00, 0.21, 0.44)));
}

// Which of a cube's three faces: cubes stacked so that each can be seen as hollow as well
float cube(vec2 p, out vec2 id, out float line) {
    const vec2 s = vec2(1.0, 1.7320508);
    vec4 c = floor(vec4(p, p - vec2(0.5, 1.0)) / s.xyxy) + 0.5;
    vec4 h = vec4(p - c.xy * s, p - (c.zw + 0.5) * s);
    vec4 k = dot(h.xy, h.xy) < dot(h.zw, h.zw) ? vec4(h.xy, c.xy) : vec4(h.zw, c.zw + 9.5);
    id = k.zw;
    float a = atan(k.x, k.y) / 6.28318 * 3.0 + 1.5;
    float part = fract(a);
    vec2 q = abs(k.xy);
    float hex = 0.5 - max(q.x, dot(q, vec2(0.5, 0.8660254)));
    line = min(hex, min(part, 1.0 - part) * length(k.xy) * 2.0);
    return floor(a);
}

void main() {
    float time = GameTime * 1200.0, believed = look.a;
    // Grain by grain
    float grain = hash1(vec3(floor(gl_FragCoord.xy / 2.0), 3.0)) * 0.55 + noise(vec3(texCoord0 * 3.0, 5.0)) * 0.45;
    if (grain > believed * 1.02) {
        discard;
    }
    float t = look.r + time * 0.022;
    vec3 c;
    if (look.g < 0.17) {
        vec2 id;
        float line;
        float face = cube(texCoord0 * 1.35, id, line);
        float swim = noise(vec3(id * 0.35, time * 0.16));
        c = tint(t + 0.55 * swim + 0.08 * face) * (face < 0.5 ? 0.50 : face < 1.5 ? 1.04 : 0.76);
        c = mix(c * 0.45, c, smoothstep(0.012, 0.04, line));
        // Now and then a cube opens on something bright
        float gap = smoothstep(0.86, 0.95, noise(vec3(id * 1.7, time * 0.22)));
        c = mix(c, tint(t + 0.5) * 1.35, gap * smoothstep(0.03, 0.12, line));
    } else if (look.g < 0.5) {
        vec2 p = texCoord0 + 0.35 * vec2(noise(vec3(texCoord0 * 0.4, time * 0.12)), noise(vec3(texCoord0 * 0.4, 9.0 + time * 0.12)));
        vec2 k = floor(p), f = abs(fract(p) - 0.5);
        float odd = mod(k.x + k.y, 2.0);
        c = tint(t + 0.12 * noise(vec3(k * 0.3, time * 0.1))) * (odd < 0.5 ? 0.42 : 0.95);
        c *= 0.72 + 0.28 * smoothstep(0.5, 0.46, max(f.x, f.y));
    } else if (look.g < 0.83) {
        vec3 d = normalize(facing);
        float band = noise(d * vec3(2.2, 5.0, 2.2) + vec3(0.0, time * 0.05, 0.0)), curl = noise(d * 5.0 + band * 2.6 + time * 0.04);
        c = mix(tint(t + 0.5 * d.y + 0.45 * band), vec3(1.0, 0.95, 0.90), pow(curl, 3.0) * 0.8);
        // Two moons, one of them the hole the other left
        float m = dot(d, normalize(vec3(0.5, 0.45, 0.74))), o = dot(d, normalize(vec3(-0.62, 0.5, 0.30)));
        c = mix(c, vec3(1.0, 0.97, 0.90) * (0.82 + 0.18 * noise(d * 16.0)), smoothstep(0.978, 0.980, m));
        c = mix(c, tint(t + 0.62) * 0.30, smoothstep(0.978, 0.980, o));
    } else {
        vec3 n = normalize(facing);
        float vein = noise(vec3(texCoord0 * 2.4, 2.0)), l = 0.45 + 0.55 * max(0.0, dot(n, normalize(vec3(0.3, 0.9, 0.35))));
        c = tint(t + 0.35 * vein) * l;
        c = mix(c, vec3(1.0, 0.95, 0.88) * l, smoothstep(0.62, 0.72, vein) * 0.6);
    }
    c *= 0.55 + 0.45 * look.b;
    fragColor = vec4(c * ColorModulator.rgb, 1.0);
}
