#version 150

// Glass and crystal: clear where one looks straight through it, deep in colour and bright along its edges, a room of light
// mirrored in it. The colour drawn with: the glass's own, and how thick it is (alpha).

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
    vec4 flaw = texture(Sampler0, uv);
    bool inner = dot(n, v) > 0.0;
    vec3 out_ = n;
    // Blown, not cast: a faint wave in it, a few seeds
    float wave = cloud(uv * vec2(9.0, 5.0)) * 0.006;
    n = bumped(inner ? -n : n, way, wave);
    float ndv = clamp(-dot(n, v), 0.0, 1.0);
    float mirror = 0.04 + 0.96 * pow(1.0 - ndv, 5.0);
    float edge = pow(1.0 - ndv, 1.9);
    vec3 deep = tint.rgb * tint.rgb * 0.75;
    vec3 body = mix(tint.rgb * 1.05, deep, clamp(edge * 0.9 + flaw.r * 0.12, 0.0, 1.0));
    // Light gathered through it on the side away from the lamp
    float gathered = pow(max(dot(out_, -KEY), 0.0), 2.5) * 0.7 + pow(max(dot(refract(v, n, 0.72), KEY), 0.0), 6.0) * 0.9;
    body += tint.rgb * gathered;
    float a = clamp(tint.a * (0.26 + 0.9 * edge) + flaw.r * 0.05 * tint.a, 0.0, 0.96);
    vec3 shine = room(reflect(v, n), 0.02) * mirror * (inner ? 0.45 : 1.15);
    shine += vec3(1.0) * pow(max(dot(reflect(v, n), KEY), 0.0), 260.0) * (inner ? 0.5 : 1.6);
    vec3 light = 0.18 + 0.82 * lit;
    float s = max(shine.r, max(shine.g, shine.b));
    float alpha = clamp(a + s * 0.85, 0.0, 1.0);
    fragColor = vec4((body * a + shine) * light / max(alpha, 0.001), alpha) * ColorModulator;
}
