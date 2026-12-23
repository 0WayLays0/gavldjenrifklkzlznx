#version 150

// The ground made an abyss (Abyss of a Thousand Shadows): a sheet of black over it, cracked, and through its cracks a depth
// without a floor, seen from where one stands. The texture's coordinates are metres from its middle.
//
//   red  how gathered it is (1: open all through)   green  its radius (1: sixteen metres)   blue  which one   alpha  how much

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

void main() {
    float gathered = look.r, size = look.g * 16.0, seed = floor(look.b * 255.0 + 0.5), time = GameTime * 1200.0;
    vec2 p = texCoord0;
    float far = length(p), way = atan(p.y, p.x);
    // Its rim: tongues of shadow that run out over the ground
    float tongue = noise(vec3(cos(way) * 3.4, sin(way) * 3.4, seed + time * 0.12)) * 0.7 + pow(noise(vec3(cos(way) * 9.0, sin(way) * 9.0, seed - time * 0.20)), 3.0) * 0.9;
    float rim = size * (0.72 + 0.42 * tongue);
    float there = smoothstep(rim, rim - 0.10 * size - 0.12, far);
    if (there < 0.004) {
        discard;
    }
    vec3 d = normalize(toBody);
    vec2 slope = d.xz / max(-d.y, 0.16);
    // Oil on night: the sheet itself
    float swim = noise(vec3(p * 0.8, time * 0.25 + seed)) * 0.6 + noise(vec3(p * 2.3 + 4.0, time * 0.4)) * 0.4;
    vec3 c = vec3(0.010, 0.008, 0.018) + vec3(0.045, 0.036, 0.075) * pow(swim, 3.0) + vec3(0.10, 0.09, 0.16) * pow(1.0 - abs(d.y), 5.0) * swim;
    float mid = 1.0 - clamp(far / max(size, 0.1), 0.0, 1.0);
    // Its cracks: jagged, some wide, most of them shut
    vec2 bent = p + 0.42 * (vec2(noise(vec3(p * 1.7, seed)), noise(vec3(p * 1.7, seed + 31.0))) - 0.5);
    float give = smoothstep(0.40, 0.78, noise(vec3(p * 0.42 + 7.0, seed + time * 0.10)) + 0.34 * mid);
    float width = 0.13 * give * (1.0 - 0.6 * gathered), cells = 0.60;
    float e0 = edge(bent * cells, seed), crack = smoothstep(width, width - 0.018, e0) * step(0.004, width);
    if (crack > 0.0) {
        vec3 deep = vec3(0.0);
        float left = 1.0;
        for (int i = 1; i <= 5; i++) {
            float down = float(i) * float(i) * 0.10 + 0.06;
            float wall = smoothstep(width - 0.008, width + 0.012, edge((bent + slope * down) * cells, seed)) * left;
            deep += wall * pow(0.52, float(i - 1)) * vec3(0.25, 0.20, 0.42) * (0.45 + 0.7 * noise(vec3((p + slope * down) * 6.0, seed)));
            left *= 1.0 - wall;
        }
        c = mix(c, deep, crack);
    }
    c += vec3(0.40, 0.33, 0.72) * exp(-abs(e0 - width) * 110.0) * give * 0.34;
    // The pit itself, in the middle: a shaft whose ledges go down and down, seen from where one stands
    float round_ = noise(vec3(cos(way) * 2.6, sin(way) * 2.6, seed + 13.0)) * 0.6 + noise(vec3(cos(way) * 8.0, sin(way) * 8.0, seed + 19.0)) * 0.4;
    float mouth = size * mix(0.30, 0.80, gathered) * (0.80 + 0.40 * round_);
    if (far < mouth) {
        vec3 deep = vec3(0.0);
        float left = 1.0, step_ = 0.16 + 0.055 * size;
        for (int i = 0; i < 10; i++) {
            float k = float(i), down = step_ * k * (1.0 + 0.16 * k);
            vec2 q = p + slope * down;
            float a = atan(q.y, q.x), teeth = noise(vec3(cos(a) * 3.0, sin(a) * 3.0, k * 3.7 + seed)) * 0.55 + noise(vec3(cos(a) * 9.0, sin(a) * 9.0, k * 5.1 + seed)) * 0.45;
            float ledge = mouth * (1.02 - 0.035 * k) * (0.80 + 0.36 * teeth);
            float wall = smoothstep(ledge - 0.02, ledge + 0.02, length(q)) * left;
            float lip = exp(-abs(length(q) - ledge) * 26.0) * left;
            float dim = pow(0.70, k);
            deep += wall * dim * mix(vec3(0.17, 0.14, 0.27), vec3(0.06, 0.04, 0.17), k / 9.0) * (0.35 + 0.9 * noise(vec3(q * 4.0, k + seed))) + lip * dim * vec3(0.44, 0.36, 0.80) * 0.55;
            left *= 1.0 - wall;
        }
        // Far down, things that fall
        float fall = pow(noise(vec3((p + slope * 6.0) * 1.5, time * 0.9)), 8.0);
        deep += left * vec3(0.55, 0.45, 1.0) * fall * 0.8;
        c = mix(c, deep, smoothstep(mouth, mouth - 0.05, far));
        c += vec3(0.52, 0.44, 0.92) * exp(-abs(far - mouth) * 30.0) * 0.45;
    }
    fragColor = vec4(c * ColorModulator.rgb, there * look.a * 0.985 * ColorModulator.a);
}
