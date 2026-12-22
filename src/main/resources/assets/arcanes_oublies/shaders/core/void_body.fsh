#version 150

// A body turned into a window on space: what shows on it hangs on the way one looks alone, not on the body, so the
// stars stay put, endlessly far, as the body moves across them. Only its edges are its own: a dusting of cold light.
//
// The colour each point is drawn with is not a colour but how it looks:
//   red    how bright its stars are       green  how bright its edges are
//   blue   how much nebula shows in it    alpha  how much of it has turned (1: all; less: eaten into, its edge burning)

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float GameTime;

in vec3 toBody;
in vec4 look;
in vec2 texCoord0;
in vec3 facing;

out vec4 fragColor;

vec3 hash3(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.xxy + p.yxx) * p.zyx);
}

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
    return noise(p) * 0.5 + noise(p * 2.1 + 7.0) * 0.27 + noise(p * 4.3 + 19.0) * 0.15 + noise(p * 8.7 + 41.0) * 0.08;
}

// One star to a cell of a grid laid on the six faces of a cube round the eye (each grid turned its own way, so that no
// rows show); never smaller than a pixel, or it would flicker
vec3 stars(vec3 way, float turn, float grid, float size, float gleam, float time) {
    float c = cos(turn), s = sin(turn);
    way = vec3(c * way.x + s * way.z, way.y, c * way.z - s * way.x);
    way = vec3(way.x, c * way.y - s * way.z, c * way.z + s * way.y);
    vec3 a = abs(way);
    vec2 uv;
    float face;
    if (a.x >= a.y && a.x >= a.z) {
        uv = way.yz / a.x;
        face = way.x > 0.0 ? 1.0 : 2.0;
    } else if (a.y >= a.z) {
        uv = way.xz / a.y;
        face = way.y > 0.0 ? 3.0 : 4.0;
    } else {
        uv = way.xy / a.z;
        face = way.z > 0.0 ? 5.0 : 6.0;
    }
    vec2 q = uv * grid;
    vec2 cell = floor(q);
    vec3 h = hash3(vec3(cell, face * 17.0 + grid));
    float room = gleam > 0.0 ? 0.32 : 0.12;
    vec2 off = q - cell - room - (1.0 - 2.0 * room) * h.xy;
    // How far one goes on the grid from a pixel to the next (from the way looked, which has no seams)
    float px = max(length(dFdx(way)), length(dFdy(way))) * grid * 1.25;
    float d = length(off);
    float r = max(size, px * 0.8);
    float core = exp(-d * d / (r * r)) * clamp(size / r + 0.25, 0.0, 1.0);
    float bright = 0.12 + 0.88 * h.z * h.z * h.z;
    if (gleam > 0.0) {
        float edge = smoothstep(0.32, 0.12, d);
        vec2 l = abs(off);
        core += (exp(-l.x / (r * 0.45)) * exp(-l.y / (r * gleam)) + exp(-l.y / (r * 0.45)) * exp(-l.x / (r * gleam))) * 0.55 * edge * h.z;
        core += exp(-d / (r * 2.4)) * 0.4 * edge;
        bright = h.z > 0.35 ? bright + 0.15 : 0.0;
    }
    float twinkle = 0.72 + 0.28 * sin(time * (1.5 + 3.0 * h.x) + h.y * 40.0);
    vec3 tint = h.x > 0.84 ? vec3(1.0, 0.84, 0.62) : h.x < 0.24 ? vec3(0.62, 0.76, 1.0) : vec3(0.95, 0.97, 1.0);
    return tint * core * bright * twinkle;
}

void main() {
    float cover = look.a * ColorModulator.a;
    if (texture(Sampler0, texCoord0).a < 0.1) {
        discard;
    }
    float burn = 0.0;
    if (cover < 0.995) {
        // Not all of it has turned: eaten into like paper, the edge of it white hot
        float n = cloud(vec3(texCoord0 * 26.0, 3.0)) * 0.8 + 0.1;
        if (n > cover) {
            discard;
        }
        burn = smoothstep(0.07, 0.0, cover - n) * step(0.01, cover);
    }
    float time = GameTime * 1200.0;
    vec3 way = normalize(toBody);
    vec3 n = normalize(facing);

    vec3 space = vec3(0.0035, 0.0045, 0.0095);
    if (look.b > 0.01) {
        vec3 drift = way * 2.6 + vec3(time * 0.004, 0.0, -time * 0.003);
        float gas = cloud(drift + cloud(drift * 1.7) * 1.4);
        float lanes = cloud(drift * 2.3 + 11.0);
        float veil = smoothstep(0.46, 0.8, gas) * (0.35 + 0.65 * lanes);
        vec3 hue = mix(vec3(0.06, 0.10, 0.26), vec3(0.24, 0.10, 0.34), smoothstep(0.35, 0.65, cloud(drift * 0.9 + 5.0)));
        hue = mix(hue, vec3(0.62, 0.50, 0.66), smoothstep(0.72, 0.95, gas) * 0.5);
        space += hue * veil * look.b * 1.5;
    }
    if (look.r > 0.01) {
        vec3 s = stars(way, 0.4, 150.0, 0.13, 0.0, time) * 0.7 + stars(way, 1.3, 84.0, 0.10, 0.0, time) * 1.0
                + stars(way, 2.2, 34.0, 0.055, 0.0, time) * 1.5 + stars(way, 3.4, 9.0, 0.020, 5.0, time) * 1.7;
        // Gathered in drifts, with darker stretches between them
        space += s * look.r * (0.4 + 1.5 * smoothstep(0.38, 0.68, cloud(way * 3.4 + 23.0)));
    }
    // Its edges: cold light where it turns away from us, and a dusting of it on what faces up
    float turned = 1.0 - abs(dot(n, way));
    float rim = pow(turned, 3.2);
    float above = pow(clamp(n.y * 0.75 + 0.2, 0.0, 1.0), 2.0);
    float dust = 0.35 + 1.3 * pow(hash1(floor(way * 420.0)), 7.0);
    space += vec3(0.55, 0.72, 1.0) * (rim * (0.55 + 0.6 * dust) + above * 0.10 * dust) * look.g;
    space += vec3(0.92, 0.96, 1.0) * burn * 1.6;
    fragColor = vec4(min(space, vec3(1.0)) * ColorModulator.rgb, 1.0);
}
