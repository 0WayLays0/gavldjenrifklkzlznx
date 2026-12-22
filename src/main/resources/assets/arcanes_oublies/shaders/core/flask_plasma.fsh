#version 150

// The lightning of the Chained Phylactery (light added): threads of it at several depths, crawling, flaring by turns.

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
    float t = GameTime * 1200.0;
    vec2 slide = (v - n * dot(v, n)).xy * 0.3;
    vec3 c = vec3(0.0);
    for (int i = 0; i < 4; i++) {
        float d = float(i);
        vec2 p = uv * (3.2 + d * 0.9) + slide * d * 1.6 + vec2(d * 5.1, t * (0.10 + 0.05 * d));
        vec2 w = vec2(cloud(p + t * 0.21), cloud(p + 31.0 - t * 0.17));
        float m = cloud(p * 1.4 + w * 1.7);
        float thread = max(0.0, 1.0 - abs(m - 0.5) * 8.0);
        float flare = 0.25 + 0.75 * smoothstep(0.35, 0.8, noise(vec2(t * 2.3 + d * 13.0, d)));
        c += mix(vec3(0.22, 0.08, 0.80), vec3(0.92, 0.84, 1.0), pow(thread, 9.0)) * pow(thread, 4.0) * 0.42 * flare * (1.0 - d * 0.2);
        c += vec3(0.060, 0.022, 0.20) * smoothstep(0.30, 0.75, m) * 0.30;
    }
    fragColor = vec4(c * tint.rgb * tint.a, 1.0) * ColorModulator;
}
