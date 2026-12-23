#version 150

// One of Nightmare's eyes to a square: lids, a dark ball, an iris of fibres, and a pupil that is a light.
//
//   red, green  where it looks (a half: straight ahead)   blue  which of its colours   alpha  how far its lids are open
//   the whole part of the texture's coordinates: the shape of its pupil, and which eye it is (no two alike)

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

vec3 colour(float k) {
    vec3 gold = vec3(1.0, 0.74, 0.26), violet = vec3(0.70, 0.46, 1.0), pale = vec3(0.45, 0.92, 0.90), blood = vec3(1.0, 0.24, 0.30);
    return k < 0.2 ? gold : k < 0.5 ? violet : k < 0.8 ? pale : blood;
}

void main() {
    vec2 id = floor(texCoord0), p = (fract(texCoord0) - 0.5) / 0.48;
    p.y = -p.y;
    float open = look.a, seed = id.y * 7.31 + id.x * 3.17, time = GameTime * 1200.0;
    if (open < 0.01) {
        discard;
    }
    vec3 hue = colour(look.b);
    p.y -= 0.10 * p.x * sin(seed);
    float arch = max(0.0, 1.0 - p.x * p.x / 0.7056);
    float top = 0.62 * open * pow(arch, 0.60), low = -0.40 * open * pow(arch, 0.85);
    float within = min(top - p.y, p.y - low);
    if (p.x * p.x > 0.7056) {
        within = -length(vec2((abs(p.x) - 0.84) * 3.0, p.y));
    }
    // The ball
    vec2 q = p - (look.rg * 2.0 - 1.0) * vec2(0.36, 0.17);
    float r = length(q) / 0.37, round_ = atan(q.y, q.x);
    float vein = pow(noise(vec3(round_ * 5.0, r * 2.0, seed)), 5.0) * smoothstep(1.0, 2.2, r);
    vec3 c = mix(vec3(0.030, 0.018, 0.055), vec3(0.150, 0.110, 0.215), smoothstep(0.0, 0.30, within)) + hue * vein * 0.9;
    // The iris
    float fibre = noise(vec3(round_ * 9.0, r * 1.6 - time * 0.10, seed + 5.0)) * 0.65 + noise(vec3(round_ * 23.0, r * 3.0, seed)) * 0.45;
    vec3 iris = hue * (0.16 + 0.95 * fibre * fibre + 0.45 * smoothstep(0.62, 0.95, r)) * (1.0 - 0.75 * smoothstep(0.86, 1.0, r));
    c = mix(c, iris, smoothstep(1.02, 0.97, r));
    // The pupil: a light, in a ring of dark
    vec2 a = abs(q) / 0.37;
    float beat = 1.0 + 0.06 * sin(time * 2.1 + seed * 9.0);
    float shape = id.x < 0.5 ? r / 0.36 : id.x < 1.5 ? length(a * vec2(6.2, 1.3)) : id.x < 2.5 ? length(a * vec2(1.4, 6.2)) : (pow(a.x, 0.62) + pow(a.y, 0.62)) / 0.86;
    shape *= beat;
    c *= 1.0 - 0.85 * smoothstep(1.55, 1.05, shape);
    c += mix(hue, vec3(1.0), 0.82) * smoothstep(1.04, 0.82, shape) * 1.15 + hue * exp(-max(shape - 1.0, 0.0) * 2.6) * 0.30 * step(r, 1.0);
    // A wet light on it, the lid's shadow
    c += vec3(0.75) * smoothstep(0.075, 0.03, length(p - vec2(-0.17, 0.20 * open)));
    c *= 0.45 + 0.55 * smoothstep(0.0, 0.16, top - p.y);
    // The lids: a line of light on their edge, dark flesh round it, a few lashes
    float corner = smoothstep(0.93, 0.76, abs(p.x));
    float line = exp(-abs(within) * 42.0) * corner, flesh = smoothstep(-0.115, -0.05, within) * corner;
    float lash = pow(max(0.0, sin(p.x * 21.0 + p.y * 7.0 * sign(p.x) + seed)), 9.0) * smoothstep(-0.26, -0.05, within) * step(top, p.y) * step(abs(p.x), 0.8) * open;
    float ball = smoothstep(-0.006, 0.012, within);
    float halo = exp(-max(0.0, -within) * 7.5) * 0.30 * smoothstep(1.0, 0.72, max(abs(p.x), abs(p.y)));
    vec3 skin = vec3(0.040, 0.022, 0.060);
    vec3 all = mix(hue, skin, max(flesh, lash) * 0.9);
    float alpha = max(halo, max(flesh * 0.94, lash * 0.85));
    all = mix(all, c, ball);
    alpha = max(alpha, ball);
    all += mix(hue, vec3(1.0), 0.35) * line * 1.1;
    alpha = max(alpha, line);
    alpha *= smoothstep(0.0, 0.12, open) * ColorModulator.a;
    if (alpha < 0.01) {
        discard;
    }
    fragColor = vec4(all * ColorModulator.rgb, alpha);
}
