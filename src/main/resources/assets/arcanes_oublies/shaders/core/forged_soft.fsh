#version 150

// Smoke, and the glow round a thread of lightning: a shape with no surface, thick where one looks through the most of it,
// nothing at its edge. The colour drawn with: its own, and how thick it is (alpha); the texture's white says it is light.

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float GameTime;

in vec3 way;
in vec3 facing;
in vec4 tint;
in vec3 lit;
in vec2 uv;

out vec4 fragColor;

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
    return noise(p) * 0.52 + noise(p * 2.03 + 9.1) * 0.27 + noise(p * 4.1 + 3.7) * 0.14 + noise(p * 8.3 + 17.0) * 0.07;
}

void main() {
    vec3 v = normalize(way), n = normalize(facing);
    float through = abs(dot(n, v));
    float t = GameTime * 1200.0;
    // Smoke is torn; light is not (its texture is all white, the smoke's is not)
    float torn = texture(Sampler0, vec2(0.5)).r > 0.9 ? 1.0 : 0.35 + 1.1 * cloud(uv * vec2(4.0, 9.0) - vec2(0.0, t * 0.5));
    float a = pow(through, 1.7) * tint.a * torn;
    fragColor = vec4(tint.rgb, clamp(a, 0.0, 1.0)) * ColorModulator;
}
