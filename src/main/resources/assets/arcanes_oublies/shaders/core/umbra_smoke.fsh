#version 150

// The smoke that comes off the Void's darkness: one puff to a square, black, curling, torn at its rim, gone at the square's
// own edge. As all of it is black, the order puffs are drawn in changes nothing.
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

void main() {
    vec2 p = texCoord0 * 2.0 - 1.0;
    float r = length(p);
    if (r > 1.0) {
        discard;
    }
    float time = GameTime * 1200.0;
    vec3 which = vec3(look.r * 61.0, look.g * 47.0, time * 0.35);
    // Pushed about by a slower smoke, it curls
    vec2 push = vec2(noise(vec3(p * 1.5, 0.0) + which), noise(vec3(p * 1.5, 9.0) + which)) - 0.5;
    float n = cloud(vec3((p + push * 0.95) * 2.1, 0.0) + which.xyz * 1.3);
    float body = smoothstep(0.95, 0.12, r + (n - 0.5) * 1.9) * smoothstep(1.0, 0.72, r);
    float a = body * look.a * ColorModulator.a;
    if (a < 0.008) {
        discard;
    }
    fragColor = vec4(vec3(0.62, 0.67, 0.75) * look.b * ColorModulator.rgb, a);
}
