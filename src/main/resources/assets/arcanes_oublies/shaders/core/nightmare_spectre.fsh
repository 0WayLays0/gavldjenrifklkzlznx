#version 150

// The dead's own things (Requiem of the Departed): seen through, lit along their outlines, engraved, unsteady.
//
//   the colour is its own   alpha  how much   the texture's coordinates: round it, and from its top (0) to its rim (1)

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

void main() {
    float time = GameTime * 1200.0;
    vec3 n = normalize(facing), v = normalize(-toBody);
    float f = 1.0 - abs(dot(n, v)), down = texCoord0.y;
    float mist = noise(vec3(texCoord0.x * 8.0, down * 3.0 - time * 0.35, 1.0)) * 0.6 + noise(vec3(texCoord0.x * 20.0, down * 8.0 - time * 0.5, 7.0)) * 0.4;
    float band = max(smoothstep(0.025, 0.0, abs(down - 0.80)), max(smoothstep(0.02, 0.0, abs(down - 0.72)), smoothstep(0.02, 0.0, abs(down - 0.30))));
    float mark = smoothstep(0.42, 0.62, sin(texCoord0.x * 6.28318 * 9.0) * sin((down - 0.30) / 0.42 * 6.28318 * 2.0)) * step(0.33, down) * step(down, 0.69);
    float a = 0.16 + 0.70 * pow(f, 1.7) + 0.55 * band + 0.22 * mark;
    a *= 0.62 + 0.55 * mist;
    vec3 c = mix(look.rgb * 0.62, vec3(1.0), clamp(pow(f, 2.6) + band * 0.5, 0.0, 1.0));
    a = clamp(a, 0.0, 1.0) * look.a;
    if (a < 0.01) {
        discard;
    }
    fragColor = vec4(c * ColorModulator.rgb, a * ColorModulator.a);
}
