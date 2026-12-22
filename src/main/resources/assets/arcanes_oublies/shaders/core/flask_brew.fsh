#version 150

// What is in the Rootbound Flask: thick, lit from within, turning over slowly; its currents seem to lie at several depths.
// The colour drawn with: red, how near its top (0 at the bottom); green, 1 on its open top; blue, 1 for the Bloodglass
// Bottle's red instead: nearly black at its top, burning red lower down, white-hot at its foot.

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

const vec3 KEY = vec3(0.46, 0.72, 0.52), FILL = vec3(-0.78, 0.30, -0.55);

// A room of light to be mirrored: a pale sky, a dark floor, a bright line between, two lamps (wider as it is rougher)
vec3 room(vec3 r, float rough) {
    vec3 c = mix(vec3(0.05, 0.05, 0.07), vec3(0.42, 0.52, 0.70), smoothstep(-0.18 - rough, 0.30 + rough, r.y));
    c += vec3(0.42, 0.44, 0.48) * smoothstep(0.25, 1.0, r.y);
    c += vec3(0.55, 0.52, 0.46) * exp(-r.y * r.y / (0.006 + rough * 0.12)) * (0.6 - rough * 0.4);
    c += vec3(1.0, 0.95, 0.86) * pow(max(dot(r, KEY), 0.0), mix(130.0, 9.0, rough)) * mix(5.0, 1.0, rough);
    c += vec3(0.72, 0.82, 1.0) * pow(max(dot(r, FILL), 0.0), mix(60.0, 7.0, rough)) * mix(1.8, 0.5, rough);
    return c;
}

// The normal, roughened by a height h over the surface
vec3 bumped(vec3 n, vec3 p, float h) {
    vec3 px = dFdx(p), py = dFdy(p);
    vec3 a = cross(py, n), b = cross(n, px);
    float det = dot(px, a);
    vec3 g = sign(det) * (dFdx(h) * a + dFdy(h) * b);
    return normalize(abs(det) * n - g + n * 1e-9);
}

void main() {
    vec3 v = normalize(way), n = normalize(facing);
    n = dot(n, v) > 0.0 ? -n : n;
    float t = GameTime * 1200.0;
    float ndv = clamp(-dot(n, v), 0.0, 1.0);
    if (tint.b > 0.5) {
        float up = tint.r + (cloud(uv * vec2(5.0, 3.0) + vec2(0.0, -t * 0.03)) - 0.5) * 0.22;
        vec3 red = mix(vec3(1.0, 0.80, 0.80), vec3(0.95, 0.05, 0.05), smoothstep(0.02, 0.24, up));
        red = mix(red, vec3(0.42, 0.0, 0.012), smoothstep(0.22, 0.50, up));
        red = mix(red, vec3(0.075, 0.0, 0.006), smoothstep(0.42, 0.78, up));
        // Sparks hanging in its lower half
        vec2 q = uv * vec2(22.0, 26.0) + vec2(0.0, -t * 0.10);
        vec2 at = floor(q);
        float k = hash(at);
        red += vec3(1.0, 0.62, 0.55) * smoothstep(0.20, 0.0, length(fract(q) - 0.3 - 0.4 * vec2(k, fract(k * 7.0)))) * step(0.80, k)
                * (0.5 + 0.5 * sin(t * 1.5 + k * 40.0)) * smoothstep(0.75, 0.25, up);
        red = mix(red, vec3(0.50, 0.03, 0.03), tint.g * 0.75);
        red += vec3(0.55, 0.05, 0.05) * pow(1.0 - ndv, 3.0) * 0.6 + room(reflect(v, n), 0.05) * (0.02 + 0.5 * pow(1.0 - ndv, 4.0)) * tint.g;
        fragColor = vec4(red * (0.62 + 0.38 * lit), 1.0) * ColorModulator;
        return;
    }
    // How far aside one sees, for each step further in
    vec2 slide = (v - n * dot(v, n)).xy * 0.22;
    vec3 c = vec3(0.0);
    float glow = 0.0;
    for (int i = 0; i < 4; i++) {
        float d = float(i);
        vec2 p = uv * vec2(5.0, 6.0) + slide * d * 3.0 + vec2(0.0, -t * (0.055 + 0.02 * d)) + d * 7.3;
        float warp = cloud(p * 0.7 + t * 0.03);
        float m = cloud(p + warp * 2.2);
        float vein = pow(1.0 - abs(m * 2.0 - 1.0), 9.0);
        glow += vein * (1.0 - d * 0.2) * 0.55;
        c += mix(vec3(0.005, 0.10, 0.075), vec3(0.06, 0.62, 0.36), smoothstep(0.28, 0.72, m)) * (0.44 - d * 0.075);
    }
    c *= 0.55 + 0.75 * tint.r;
    c += vec3(0.42, 1.0, 0.55) * glow * (0.5 + 0.6 * tint.r);
    // Seeds of light drifting in it
    vec2 g = uv * vec2(26.0, 30.0) + slide * 6.0 + vec2(0.0, -t * 0.4);
    vec2 cell = floor(g);
    float h = hash(cell);
    float seed = smoothstep(0.22, 0.0, length(fract(g) - 0.3 - 0.4 * vec2(h, fract(h * 7.0)))) * step(0.86, h) * (0.5 + 0.5 * sin(t * 2.0 + h * 40.0));
    c += vec3(0.8, 1.0, 0.7) * seed;
    // Brighter where it thins at its edge; its open top a mirror
    c += vec3(0.10, 0.50, 0.28) * pow(1.0 - ndv, 2.0) * 0.8;
    c += room(reflect(v, n), 0.05) * (0.03 + 0.9 * pow(1.0 - ndv, 4.0)) * tint.g * 0.7;
    fragColor = vec4(c * (0.62 + 0.38 * lit), 1.0) * ColorModulator;
}
