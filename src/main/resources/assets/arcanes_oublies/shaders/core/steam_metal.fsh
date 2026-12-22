#version 150

// Arcane Steampunk's machines: polished metal, and enamel set in it.
//
// The texture's alpha is not how solid it is but its relief: under a half, enamel (or the ground of a plate), over it the
// metal that stands out of it. The colour drawn with: a tint for it all, and in alpha how much the enamel (and the
// hollows of the metal) glow from within: 1 not at all, 0 most.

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

// What it mirrors: a pale sky, a dark floor, a warm line between, two lamps, a few tall windows (wider as it is rougher)
vec3 room(vec3 r, float rough) {
    vec3 c = mix(vec3(0.05, 0.045, 0.06), vec3(0.40, 0.47, 0.62), smoothstep(-0.20 - rough, 0.32 + rough, r.y));
    c += vec3(0.46, 0.45, 0.46) * smoothstep(0.30, 1.0, r.y);
    c += vec3(0.62, 0.52, 0.40) * exp(-r.y * r.y / (0.008 + rough * 0.14)) * (0.7 - rough * 0.4);
    float bars = smoothstep(0.55 - rough, 0.95, sin(atan(r.x, r.z) * 5.0)) * smoothstep(-0.05, 0.25, r.y) * smoothstep(0.85, 0.45, r.y);
    c += vec3(0.55, 0.60, 0.72) * bars * (1.0 - rough);
    c += vec3(1.0, 0.94, 0.84) * pow(max(dot(r, KEY), 0.0), mix(180.0, 9.0, rough)) * mix(6.0, 1.0, rough);
    c += vec3(0.80, 0.78, 1.0) * pow(max(dot(r, FILL), 0.0), mix(70.0, 7.0, rough)) * mix(2.0, 0.5, rough);
    return c;
}

void main() {
    // The texture has no smaller copies of itself: far away, several points of it are read for each of the screen's
    vec2 dx = dFdx(uv), dy = dFdy(uv), size = vec2(textureSize(Sampler0, 0));
    float wide = max(length(dx * size), length(dy * size));
    vec4 t = texture(Sampler0, uv);
    if (wide > 1.2) {
        t *= 0.2;
        t += texture(Sampler0, uv + dx * 0.33 + dy * 0.12) * 0.2;
        t += texture(Sampler0, uv - dx * 0.33 - dy * 0.12) * 0.2;
        t += texture(Sampler0, uv + dy * 0.33 - dx * 0.12) * 0.2;
        t += texture(Sampler0, uv - dy * 0.33 + dx * 0.12) * 0.2;
    }
    vec3 v = normalize(way), n = normalize(facing);
    n = dot(n, v) > 0.0 ? -n : n;

    // Its relief: the slope of it, along the surface
    vec2 step = max(vec2(1.0) / size, (abs(dx) + abs(dy)) * 0.7);
    float hu = texture(Sampler0, uv + vec2(step.x, 0.0)).a - texture(Sampler0, uv - vec2(step.x, 0.0)).a;
    float hv = texture(Sampler0, uv + vec2(0.0, step.y)).a - texture(Sampler0, uv - vec2(0.0, step.y)).a;
    vec3 px = dFdx(way), py = dFdy(way);
    vec3 a = cross(py, n), b = cross(n, px);
    vec3 tu = a * dx.x + b * dy.x, tv = a * dx.y + b * dy.y;
    float k = 1.0 / sqrt(max(max(dot(tu, tu), dot(tv, tv)), 1e-20));
    float fade = 1.0 / (1.0 + max(wide - 1.0, 0.0) * 0.6);
    n = normalize(n - (tu * k * hu + tv * k * hv) * 1.5 * fade * sign(dot(px, a) + 1e-20));

    float metal = smoothstep(0.44, 0.56, t.a), glow = 1.0 - tint.a;
    float ndv = clamp(-dot(n, v), 0.0, 1.0), rim = pow(1.0 - ndv, 4.0);
    vec3 base = t.rgb * mix(vec3(1.0), tint.rgb, metal);
    float d = clamp(dot(n, KEY), 0.0, 1.0) * 0.60 + clamp(dot(n, FILL), 0.0, 1.0) * 0.20 + 0.22 + 0.10 * n.y;
    vec3 r = reflect(v, n);

    // Metal: all it shows is what it mirrors, in its own colour; the hollows of its relief dark with age
    vec3 gold = base * d * 0.62 + room(r, 0.20) * mix(base * 1.6, vec3(1.0), rim * 0.5) * smoothstep(0.40, 0.90, t.a);
    // Enamel: its colour from deep within, and over it a clear skin that mirrors sharply
    vec3 deep = base * (0.42 + 0.85 * d) + base * base * 0.55 * pow(clamp(dot(refract(v, n, 0.7), -KEY), 0.0, 1.0), 2.0);
    vec3 enamel = deep + room(r, 0.05) * (0.07 + 0.75 * rim);

    vec3 c = mix(enamel, gold, metal) * (0.16 + 0.84 * lit);
    float pulse = 0.85 + 0.15 * sin(GameTime * 7200.0 + dot(uv, vec2(9.0, 23.0)));
    c += base * (0.35 + 0.65 * base) * glow * pulse * mix(1.05, 0.25 * smoothstep(0.80, 0.50, t.a), metal);
    fragColor = vec4(c, 1.0) * ColorModulator;
}
