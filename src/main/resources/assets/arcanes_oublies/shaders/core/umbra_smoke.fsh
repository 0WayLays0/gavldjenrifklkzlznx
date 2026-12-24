#version 150

// The smoke that comes off the Void's darkness: one puff to a square, gone at the square's own edge. Black, it is ink let fall in
// water, fine sheets of it slowly folding (as all of it is black, the order puffs are drawn in changes nothing); pale at all
// (Nightmare's), it is a mist.
//
// The colour it is drawn with says how it looks:
//   red, green   which puff this is (no two alike)    blue   from black (0) to a pale cold mist (1)    alpha   how thick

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

float cloud(vec3 p) {
    return noise(p) * 0.52 + noise(p * 2.2 + 7.0) * 0.28 + noise(p * 4.7 + 19.0) * 0.20;
}

// A mist: soft, curling, torn at its rim
float mist(vec2 p, float r, float time) {
    vec3 which = vec3(look.r * 61.0, look.g * 47.0, time * 0.35);
    vec2 push = vec2(noise(vec3(p * 1.5, 0.0) + which), noise(vec3(p * 1.5, 9.0) + which)) - 0.5;
    float n = cloud(vec3((p + push * 0.95) * 2.1, 0.0) + which * 1.3);
    return smoothstep(0.95, 0.12, r + (n - 0.5) * 1.9) * smoothstep(1.0, 0.72, r) * look.a;
}

// A sheet of smoke seen edge-on: dark and sharp where it folds, thinning away on one side of the fold
float sheet(float n, float at, float soft) {
    float d = n - at;
    return d > 0.0 ? exp(-d * soft) : exp(d * 95.0);
}

void main() {
    vec2 p = texCoord0 * 2.0 - 1.0;
    float r = length(p);
    if (r > 1.0) {
        discard;
    }
    float time = GameTime * 1200.0;
    if (look.b > 0.01) {
        float a = mist(p, r, time) * ColorModulator.a;
        if (a < 0.008) {
            discard;
        }
        fragColor = vec4(vec3(0.62, 0.67, 0.75) * look.b * ColorModulator.rgb, a);
        return;
    }
    vec3 which = vec3(look.r * 61.0, look.g * 47.0, time * 0.16);
    // Ink let fall in water: drawn out by a slow current, and that by a quicker one
    vec2 slow = vec2(noise(vec3(p * 1.25, 0.0) + which), noise(vec3(p * 1.25, 9.0) + which)) - 0.5;
    vec2 q = p + slow * 1.35;
    vec2 quick = vec2(noise(vec3(q * 2.7, 3.0) + which * 1.4), noise(vec3(q * 2.7, 14.0) + which * 1.4)) - 0.5;
    q += quick * 0.62;
    float n = noise(vec3(q * 1.9, 0.0) + which * 1.2), m = noise(vec3(q * 3.7, 21.0) + which * 1.2);
    float rim = smoothstep(1.0, 0.25, r + (n - 0.5) * 0.9);
    float ink = max(sheet(n, 0.40, 9.0) * 0.95, max(sheet(m, 0.52, 13.0) * 0.72, sheet(n, 0.62, 16.0) * 0.6));
    // The thicker it is asked to be, the more of it is one black
    float body = smoothstep(0.85, 0.05, r + (n - 0.5) * 1.3) * smoothstep(0.45, 1.0, look.a) * 0.9;
    float a = max(ink * smoothstep(0.0, 0.5, look.a), body) * rim * sqrt(look.a) * ColorModulator.a;
    if (a < 0.008) {
        discard;
    }
    fragColor = vec4(vec3(0.0), min(a, 1.0));
}
