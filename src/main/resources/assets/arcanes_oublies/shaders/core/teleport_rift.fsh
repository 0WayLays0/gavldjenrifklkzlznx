#version 150

// A gate between two places (Teleportation): a hole torn in the air, the sky of nowhere through it, its edge burning white, rose and blue; and the wind that comes
// out of one.
//
//   red  how torn (0: a clean ring; .8: ripped open)   1: a stroke of wind (the texture's coordinates: along it, across it)
//   green  how alive   blue  which   alpha  how open
//   the texture's coordinates: from its middle, 1 at its edge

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
    float time = GameTime * 1200.0, seed = floor(look.b * 255.0 + 0.5);
    if (look.r > 0.95) {
        // As a dry brush leaves it
        float u = texCoord0.x, v = texCoord0.y, w = abs(v * 2.0 - 1.0);
        float hair = noise(vec3(v * 26.0, u * 2.2 - time * 0.7, seed)) * 0.6 + noise(vec3(v * 60.0, u * 5.0 - time, seed + 3.0)) * 0.4;
        float a = smoothstep(0.0, 0.10, u) * smoothstep(1.0, 0.45, u) * smoothstep(1.0, 0.70, w + 0.25 * hair) * smoothstep(0.30 + 0.35 * u, 0.62 + 0.2 * u, hair + 0.18);
        a *= look.a;
        if (a < 0.01) {
            discard;
        }
        fragColor = vec4(mix(vec3(0.05, 0.04, 0.08), vec3(0.88, 0.86, 0.96), step(0.42, hash1(vec3(seed, 1.0, 2.0)))) * ColorModulator.rgb, a * 0.85 * ColorModulator.a);
        return;
    }
    float r = length(texCoord0);
    vec2 way = texCoord0 / max(r, 1e-4);
    float torn = look.r, open = look.a;
    float edge_ = (noise(vec3(way * 1.7, seed + time * 0.04)) - 0.5) * 0.62 + (noise(vec3(way * 5.5, seed + 5.0 + time * 0.09)) - 0.5) * 0.30 + (noise(vec3(way * 17.0, seed + 9.0)) - 0.5) * 0.12;
    float b = (1.0 + edge_ * torn) * open, d = r - b;
    vec3 rose = vec3(1.0, 0.42, 0.86), blue = vec3(0.30, 0.55, 1.0), violet = vec3(0.52, 0.18, 1.0);
    vec3 hue = mix(rose, blue, smoothstep(0.30, 0.70, noise(vec3(way * 1.3, seed + 20.0 + time * 0.05))));
    vec3 c = vec3(0.0);
    float a = 0.0;
    float soft = max(fwidth(r), 0.004);
    if (d < soft) {
        // The sky on the other side: as far as a sky is, it does not move with the gate
        vec3 s = normalize(toBody);
        float cloud = noise(s * 3.1 + seed) * 0.6 + noise(s * 7.3 + seed) * 0.3 + noise(s * 16.0 + seed) * 0.1;
        c = mix(vec3(0.010, 0.006, 0.030), vec3(0.16, 0.07, 0.34), smoothstep(0.42, 0.80, cloud)) + vec3(0.02, 0.10, 0.16) * smoothstep(0.55, 0.9, noise(s * 2.2 + seed + 8.0));
        vec3 cell = floor(s * 46.0), at = fract(s * 46.0) - 0.5;
        float star = step(0.955, hash1(cell + seed)) * smoothstep(0.34, 0.0, length(at)) * (0.5 + 0.5 * sin(time * 0.2 + hash1(cell) * 40.0));
        c += vec3(0.90, 0.88, 1.0) * star;
        // Marbled near the edge, as if stirred
        float near = smoothstep(-0.55 * open, 0.0, d), swirl = sin((r * 26.0 + noise(vec3(texCoord0 * 3.0, seed + time * 0.06)) * 22.0) + time * 0.08);
        c += vec3(0.62, 0.56, 0.86) * smoothstep(0.80, 1.0, swirl) * near * near * 0.42 * look.g;
        c += mix(vec3(0.34, 0.05, 0.42), hue * 0.5, 0.3) * pow(near, 3.0) * 1.1;
        a = smoothstep(soft, -soft, d);
    }
    // Its edge
    float live = 0.30 + 0.70 * look.g, burn = exp(-abs(d) * 30.0), ring = exp(-abs(d) * 9.0);
    vec3 glow = vec3(1.0, 0.94, 1.0) * burn * 1.3 + hue * ring * 0.9 + violet * exp(-abs(d) * 4.5) * 0.35;
    if (d > 0.0) {
        // Torn threads of it that stream away, upward most
        float up = 0.75 + 0.45 * way.y, th = noise(vec3(way * 11.0, d * 1.7 - time * 0.10 + seed)) * 0.55 + noise(vec3(way * 34.0, d * 2.6 - time * 0.16 + seed)) * 0.45;
        float flare = smoothstep(0.40 + d * 0.20, 0.80, th) * exp(-d * (1.45 / up)) * (0.25 + 1.35 * torn);
        glow += mix(hue, vec3(0.95, 0.90, 1.0), flare * 0.6) * flare * 2.1;
        // Sparks thrown off
        vec2 q = vec2(atan(texCoord0.y, texCoord0.x) * 7.0, d * 5.0 - time * 0.11);
        vec2 n = floor(q), f = fract(q) - 0.5;
        float spark = step(0.90, hash1(vec3(n, seed))) * smoothstep(0.30, 0.0, length(f * vec2(1.0, 0.45)));
        glow += mix(rose, vec3(1.0), 0.5) * spark * exp(-d * 1.7) * torn * 1.4;
    }
    glow *= live * smoothstep(0.0, 0.12, open) * smoothstep(1.62, 1.15, max(abs(texCoord0.x), abs(texCoord0.y)) / 1.6);
    c = c * a + glow;
    a = clamp(max(a, max(glow.r, max(glow.g, glow.b))), 0.0, 1.0);
    if (a < 0.008) {
        discard;
    }
    fragColor = vec4(c / a * ColorModulator.rgb, a * ColorModulator.a);
}
