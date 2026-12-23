#version 150

// The breath of a thruster, on sheets crossed along its axis: a white heart, blue about it, thinning to nothing; gas that tears
// itself apart as it leaves; sparks thrown out of it. Short, and open like a skirt; driven, it is fuller and quicker.
//
// The colour it is drawn with says how it burns: red how hard, green how hot, blue which one it is, alpha how much of it there is.
// Across the sheet: texCoord0.x (its axis at one half); along it: texCoord0.y (its mouth at 0).

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float GameTime;

in vec3 toBody;
in vec4 look;
in vec2 texCoord0;
in vec3 facing;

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

float gas(vec2 p) {
    return noise(p) * 0.55 + noise(p * 2.1 + 5.0) * 0.29 + noise(p * 4.3 + 11.0) * 0.16;
}

void main() {
    float time = GameTime * 1200.0, seed = look.b * 61.0, hard = look.r;
    float drive = smoothstep(0.40, 0.95, hard), y = texCoord0.y, x = texCoord0.x * 2.0 - 1.0;
    float run = time * mix(1.5, 3.4, drive);
    // The gas rolls over itself, and tears more the further it is from the mouth
    vec2 roll = vec2(gas(vec2(x * 1.7 + seed, y * 2.2 - run)), gas(vec2(x * 1.7 - seed, y * 2.2 - run * 0.8 + 9.0))) - 0.5;
    float loose = smoothstep(0.03, 0.75, y);
    vec2 q = vec2(x + roll.x * 1.15 * loose, y + roll.y * 0.45 * loose);
    float curl = gas(q * vec2(3.4, 4.2) + vec2(seed, -run * 1.6));
    // It leaves in a bulb as wide as its mouth, opens like a skirt, and is gone: no two sides of it alike
    float broad = 0.24 + mix(0.46, 0.36, drive) * smoothstep(0.0, 0.7, q.y);
    float body = exp(-pow(q.x / broad, 2.0) * 1.9);
    // Eaten away from its end: whole near the mouth, then in licks, then in shreds
    float left = smoothstep(-0.10, 0.26, curl + 0.34 - q.y * mix(1.05, 0.92, drive) - abs(q.x) * 0.30);
    float gone = 1.0 - smoothstep(0.55, 1.0, y);
    float heart = exp(-pow(q.x / (broad * 0.46), 2.0) * 1.7) * (1.0 - smoothstep(0.02, mix(0.34, 0.52, drive), q.y));
    float bulb = exp(-(x * x * 11.0 + y * y * 60.0));
    // Sparks, thrown out of it on every side
    vec2 cell = vec2((x * (1.0 - 0.45 * y) + 1.0) * 6.0 + seed, y * 5.0 - run * 1.3), id = floor(cell), in_ = fract(cell) - 0.5;
    in_ += (vec2(hash1(id + 1.0), hash1(id + 7.0)) - 0.5) * 0.6;
    float spark = step(0.80, hash1(id + 3.0)) * exp(-dot(in_, in_) * 95.0) * smoothstep(0.08, 0.3, y) * (1.0 - y) * (1.0 - smoothstep(0.55, 1.0, abs(x)));
    vec3 outer = mix(vec3(0.07, 0.30, 1.00), vec3(1.00, 0.30, 0.05), look.g), middle = mix(vec3(0.36, 0.76, 1.00), vec3(1.00, 0.66, 0.28), look.g), white = vec3(0.93, 0.98, 1.00);
    float lick = body * left * gone;
    vec3 c = outer * lick * (0.45 + 0.9 * curl) * 0.95 + middle * lick * lick * smoothstep(0.35, 0.8, curl) * 0.9 + white * heart * left * 1.2 + mix(middle, white, 0.7) * bulb * 1.1 + mix(middle, white, 0.5) * spark * 1.6;
    // It breathes, quicker as it burns harder
    c *= 0.84 + 0.16 * sin(time * mix(1.3, 3.1, drive) + seed) + 0.16 * (noise(vec2(time * 2.4, seed)) - 0.5);
    // A sheet seen edge on is not seen: what is left looks round
    float seen = pow(abs(dot(normalize(facing), normalize(toBody))), 1.4);
    float a = look.a * seen * (1.0 - smoothstep(0.80, 1.0, abs(x))) * mix(0.62, 0.85, hard) * ColorModulator.a;
    if (max(c.r, max(c.g, c.b)) * a < 0.006) {
        discard;
    }
    fragColor = vec4(c * ColorModulator.rgb, a);
}
