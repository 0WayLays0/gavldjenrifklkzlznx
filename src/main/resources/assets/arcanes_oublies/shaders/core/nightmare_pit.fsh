#version 150

// The Abyss of a Thousand Shadows: a hole in the ground that is not there. Each point of a flat sheet looks for where the eye's own ray would meet the wall of a
// shaft sunk under it, and shows that: rock, its ledges, the dark further down. No hole is dug, nothing more is drawn.
//
//   red  0: the hole, seen from outside (the texture's coordinates are metres from its middle)
//        1: the shaft's wall about one who falls in it (metres round it, metres down it)
//   green  the hole's radius (1: sixteen metres)   blue  which one   alpha  how open it is, or how much of it is seen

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

vec2 spot(vec2 c, float seed) {
    return vec2(hash1(vec3(c, seed)), hash1(vec3(c, seed + 7.0))) * 0.76 + 0.12;
}

// How far from the nearest edge between two shards
float edge(vec2 p, float seed) {
    vec2 n = floor(p), f = fract(p), near = vec2(0.0);
    float best = 9.0;
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            vec2 g = vec2(x, y), d = g + spot(n + g, seed) - f;
            if (dot(d, d) < best) {
                best = dot(d, d);
                near = d;
            }
        }
    }
    best = 9.0;
    for (int y = -2; y <= 2; y++) {
        for (int x = -2; x <= 2; x++) {
            vec2 g = vec2(x, y), d = g + spot(n + g, seed) - f;
            if (dot(near - d, near - d) > 0.0001) {
                best = min(best, dot(0.5 * (near + d), normalize(d - near)));
            }
        }
    }
    return best;
}

// The wall, {round} metres along it and {down} metres under the ground
vec3 rock(float round_, float down, float seed, float close) {
    // Beds of stone, each a little further out than the last, broken along their joints
    float bed = down * 1.15 + noise(vec3(round_ * 0.35, down * 0.3, seed)) * 1.1, n = floor(bed), in_ = fract(bed);
    vec2 at = vec2(round_ * 1.1 + hash1(vec3(n, seed, 3.0)) * 9.0, bed);
    float joint = edge(at * vec2(1.0, 1.7), seed), grain = noise(vec3(round_ * 5.0, down * 7.0, seed)) * 0.6 + noise(vec3(round_ * 15.0, down * 17.0, seed)) * 0.4;
    float ledge = smoothstep(0.0, 0.16, in_) * smoothstep(1.0, 0.80, in_);
    float tone = mix(0.62, 1.0, hash1(vec3(n, seed, 1.0))) * mix(1.0, 0.55 + 0.75 * grain, close);
    vec3 c = mix(vec3(0.24, 0.21, 0.30), vec3(0.44, 0.40, 0.50), tone) * tone;
    c *= mix(1.0, (0.45 + 0.55 * ledge) * (0.30 + 0.70 * smoothstep(0.0, 0.07, joint)), close);
    // Light lies on the ledges' tops
    return c + vec3(0.26, 0.23, 0.34) * smoothstep(0.86, 0.98, in_) * close * tone * 0.6;
}

vec3 gloom(vec3 c, float down, float time, float round_, float seed) {
    float lit = exp(-down * 0.30);
    // A mist far down, that shadows go through
    float mist = noise(vec3(round_ * 0.5, down * 0.45 + time * 0.5, seed + time * 0.12)) * smoothstep(1.5, 6.0, down) * exp(-max(0.0, down - 6.0) * 0.16);
    return c * lit * 1.15 + vec3(0.20, 0.13, 0.42) * mist * mist * 0.55;
}

void main() {
    float time = GameTime * 1200.0, seed = floor(look.b * 255.0 + 0.5);
    if (look.r > 0.5) {
        float close = clamp(1.4 - 3.0 * max(fwidth(texCoord0.x), fwidth(texCoord0.y)), 0.0, 1.0), down = texCoord0.y;
        vec3 c = gloom(rock(texCoord0.x, down, seed, close), max(0.0, down) * 0.42, time, texCoord0.x, seed);
        fragColor = vec4(c * ColorModulator.rgb, look.a * ColorModulator.a);
        return;
    }
    vec2 p = texCoord0;
    float far = length(p), way = atan(p.y, p.x), size = look.g * 16.0 * smoothstep(0.0, 1.0, look.a);
    vec2 turn = vec2(cos(way), sin(way));
    float mouth = size * (0.90 + 0.16 * noise(vec3(turn * 1.8, seed)) + 0.07 * noise(vec3(turn * 7.0, seed + 5.0)) - 0.10);
    float soft = max(fwidth(far) * 1.2, 0.012);
    if (far > mouth + soft) {
        // The ground about it, cracked, its light taken
        float out_ = (far - mouth) / max(0.25, size * 0.24), near = clamp(1.0 - out_, 0.0, 1.0);
        float crack = smoothstep(0.055 * near + 0.004, 0.0, edge(p * 1.15 + 3.0, seed)) * smoothstep(0.0, 0.35, near);
        // Too far to be told apart, cracks are only a darker ground
        float thin = clamp(1.3 - max(fwidth(p.x), fwidth(p.y)) * 14.0, 0.0, 1.0);
        float a = max(mix(near * 0.16, crack * 0.92, thin), 0.55 * near * near * near) * smoothstep(0.0, 0.2, look.a);
        if (a < 0.01) {
            discard;
        }
        fragColor = vec4(vec3(0.035, 0.028, 0.055) * ColorModulator.rgb, a * ColorModulator.a);
        return;
    }
    // Where the eye's ray, gone under the ground, meets the shaft
    vec3 ray = normalize(toBody);
    vec2 slope = ray.xz / max(0.02, -ray.y);
    float wide = mouth, down = 0.0;
    vec2 q = p;
    for (int i = 0; i < 4; i++) {
        float a = dot(slope, slope) + 1e-5, b = dot(p, slope), c = dot(p, p) - wide * wide;
        down = (-b + sqrt(max(0.0, b * b - a * c))) / a;
        q = p + slope * min(down, 60.0);
        vec2 t = normalize(q + 1e-4);
        // The shaft narrows by steps and is no better cut than its mouth
        wide = size * (0.80 + 0.16 * noise(vec3(t * 1.8, seed)) + 0.07 * noise(vec3(t * 7.0, seed + 5.0))) * (1.0 - 0.012 * min(down, 12.0)) - 0.10 * noise(vec3(t * 4.0, floor(down * 1.3) + seed));
        wide = max(wide, far + 0.001);
    }
    float around = abs(atan(q.y, q.x)) * max(1.0, size), step_ = max(length(fwidth(q)), fwidth(down));
    float close = clamp(1.5 - step_ * 3.0, 0.0, 1.0);
    if (step_ > 2.0) {
        close = 0.0;
    }
    vec3 c = gloom(rock(around, down, seed, close), down, time, around, seed);
    // The lip: the broken edge of the ground itself, lit
    c = mix(c, vec3(0.50, 0.46, 0.56) * (0.6 + 0.6 * noise(vec3(around * 3.0, down * 9.0, seed))), smoothstep(0.16, 0.05, down) * 0.8);
    // Far down, shadows that pass
    float pass_ = smoothstep(0.62, 0.80, noise(vec3((p + slope * 5.0) * 0.9 + vec2(time * 0.35, -time * 0.22), seed + time * 0.25)));
    c *= 1.0 - 0.6 * pass_ * smoothstep(2.0, 6.0, down);
    fragColor = vec4(c * ColorModulator.rgb, smoothstep(mouth + soft, mouth - soft, far) * smoothstep(0.0, 0.12, look.a) * ColorModulator.a);
}
