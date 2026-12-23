#version 150

// The breath of a thruster, on sheets crossed along its axis: a white heart, blue about it, thinning to nothing; gas that tears
// itself apart as it leaves; sparks carried off in it. Hanging still, it is short, wide and restless; driven, long and tight,
// with the bright knots of a gas faster than its own sound.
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
    float run = time * mix(2.6, 6.5, drive);
    // The gas tears more the further it is from the mouth
    float tear = gas(vec2(x * 2.4 + seed, y * mix(3.2, 5.0, drive) - run));
    float coil = gas(vec2(x * 4.8 - seed, y * mix(6.0, 9.0, drive) - run * 1.5));
    float bent = x + (tear - 0.5) * mix(0.75, 0.80, drive) * smoothstep(0.02, 0.6, y);
    // Its outline: bulging and brief when it hangs still, drawn out when driven
    float broad = mix(0.30 + 0.34 * sqrt(y) * (1.0 - 0.45 * y), 0.34 + 0.34 * y, drive);
    float reach = 1.0 - smoothstep(mix(0.22, 0.45, drive), mix(0.82, 1.0, drive), y + (coil - 0.5) * mix(0.75, 0.62, drive));
    float mouth = smoothstep(0.0, 0.05, y);
    float body = exp(-pow(bent / broad, 2.0) * 2.6) * reach;
    float heart = exp(-pow(bent / (broad * mix(0.34, 0.36, drive)), 2.0) * 2.2) * (1.0 - smoothstep(mix(0.08, 0.30, drive), mix(0.46, 0.92, drive), y + (tear - 0.5) * 0.3));
    // Knots of light, one after another, nearly still
    float knot = pow(0.5 + 0.5 * cos(y * 34.0 - 1.2 + sin(time * 0.9 + seed) * 0.35), 5.0) * exp(-pow(bent / (broad * 0.55), 2.0) * 3.0) * (1.0 - smoothstep(0.35, 0.85, y)) * drive;
    float strands = 0.55 + 0.75 * smoothstep(0.35, 0.75, coil);
    // Sparks, thrown off along it
    vec2 cell = vec2((x + 1.0) * 7.0 + seed, y * 9.0 - run * 1.9), id = floor(cell), in_ = fract(cell) - 0.5;
    float lucky = step(0.90, hash1(id + 3.0)), spark = lucky * exp(-(in_.x * in_.x * 90.0 + in_.y * in_.y * 9.0)) * smoothstep(0.06, 0.25, y) * (1.0 - y) * (1.0 - smoothstep(0.4, 1.0, abs(x)));
    vec3 outer = mix(vec3(0.07, 0.30, 1.00), vec3(1.00, 0.32, 0.06), look.g), middle = mix(vec3(0.38, 0.78, 1.00), vec3(1.00, 0.68, 0.30), look.g), white = vec3(0.93, 0.98, 1.00);
    vec3 c = outer * body * strands * 0.75 + middle * body * body * strands * 0.85 + white * heart * 1.35 + mix(middle, white, 0.6) * knot * 0.9 + mix(middle, white, 0.4) * spark * 1.3;
    // A flicker of the whole of it, quicker as it burns harder
    c *= 0.86 + 0.14 * sin(time * mix(1.7, 3.9, drive) + seed) + 0.10 * (noise(vec2(time * 2.4, seed)) - 0.5);
    // A sheet seen edge on is not seen: what is left looks round
    float seen = pow(abs(dot(normalize(facing), normalize(toBody))), 1.4);
    float a = look.a * mouth * seen * mix(0.55, 0.80, hard) * ColorModulator.a;
    if (max(c.r, max(c.g, c.b)) * a < 0.006) {
        discard;
    }
    fragColor = vec4(c * ColorModulator.rgb, a);
}
