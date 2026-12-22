#version 150

// Black glass, cut and polished: one sees nothing in it but the room it mirrors, each facet its own part of it.
// The colour drawn with: the glass's own (nearly black).

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float GameTime;

in vec3 way;
in vec3 facing;
in vec4 tint;
in vec3 lit;
in vec2 uv;

out vec4 fragColor;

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

void main() {
    vec3 v = normalize(way), n = normalize(facing);
    n = dot(n, v) > 0.0 ? -n : n;
    float ndv = clamp(-dot(n, v), 0.0, 1.0);
    vec3 r = reflect(v, n);
    // A window's soft light over the facet, then the sharp mirror, strongest along the edges
    float soft = pow(clamp(dot(n, KEY) * 0.5 + 0.5, 0.0, 1.0), 5.0) * 0.62 + pow(clamp(dot(n, FILL) * 0.5 + 0.5, 0.0, 1.0), 5.0) * 0.34;
    vec3 c = tint.rgb * (0.5 + soft) + vec3(0.34, 0.35, 0.38) * soft * soft;
    c += room(r, 0.05) * (0.11 + 0.80 * pow(1.0 - ndv, 4.0));
    c += vec3(1.0, 0.98, 0.95) * pow(max(dot(r, KEY), 0.0), 90.0) * 0.9;
    fragColor = vec4(c * (0.14 + 0.86 * lit), 1.0) * ColorModulator;
}
