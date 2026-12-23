#version 150

// The flesh of a spirit: clear water with a light of its own, currents and bright threads running through it, plainest where
// it turns away from the eye, darker towards the tips of the fingers, torn into rags where it ends.
//
// The colour it is drawn with says how it looks:
//   red   how far along a finger (1: its tip)    green   how torn (0: whole, 1: gone)
//   blue  how bright; above 0.5: the glow round it, not itself                    alpha   how much of it is there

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
    return noise(p) * 0.55 + noise(p * 2.1 + 7.0) * 0.28 + noise(p * 4.3 + 19.0) * 0.17;
}

void main() {
    float time = GameTime * 1200.0;
    vec2 q = texCoord0;
    vec3 n = normalize(facing), eye = normalize(-toBody);
    float front = abs(dot(n, eye));
    float rim = pow(1.0 - front, 2.2);
    // Slow currents, from the fingers to the arm
    vec2 warp = vec2(noise(vec3(q * vec2(5.0, 3.5) + vec2(0.0, time * 0.22), time * 0.12)), noise(vec3(q * vec2(5.0, 3.5) + vec2(4.7, time * 0.22 + 2.3), time * 0.12))) - 0.5;
    float water = cloud(vec3(q * vec2(6.5, 4.2) + warp * 2.4 + vec2(0.0, time * 0.35), time * 0.16));
    float thread = pow(1.0 - abs(noise(vec3(q * vec2(9.0, 5.0) + warp * 4.2 + vec2(0.0, time * 0.5), time * 0.25 + 40.0)) * 2.0 - 1.0), 9.0);
    // In rags: long shreds, along the arm
    float shred = cloud(vec3(q.x * 13.0 + warp.x * 1.5, q.y * 1.7 - time * 0.5, 3.0 + time * 0.10));
    float torn = look.g * 1.25;
    float there = torn <= 0.001 ? 1.0 : smoothstep(torn - 0.30, torn + 0.10, shred + 0.22 * (1.0 - look.g));
    float edge = there * (1.0 - there) * 4.0;
    vec3 deep = vec3(0.01, 0.17, 0.30), mid = vec3(0.03, 0.56, 0.80), pale = vec3(0.50, 0.96, 1.00);
    if (look.b > 0.5) {
        float a = pow(front, 1.6) * 0.17 * (0.45 + 0.9 * water) * there * look.a * ColorModulator.a;
        if (a < 0.004) {
            discard;
        }
        fragColor = vec4(mix(mid, pale, 0.35) * ColorModulator.rgb, a);
        return;
    }
    float bright = look.b * 2.0;
    float dark = smoothstep(0.15, 0.85, look.r);
    vec3 c = mix(mid, pale, smoothstep(0.42, 0.72, water) * 0.75);
    c = mix(c, deep, clamp(dark * 0.86 + smoothstep(0.50, 0.30, water) * 0.45, 0.0, 0.9));
    c += pale * (rim * (0.75 - 0.35 * dark) + thread * 0.40 * (1.0 - 0.6 * dark) + edge * 0.35) * (0.6 + 0.4 * bright);
    float a = 0.22 + 0.50 * rim + 0.20 * smoothstep(0.38, 0.70, water) + 0.22 * thread + 0.34 * dark + 0.15 * edge;
    a = clamp(a, 0.0, 0.88) * there * look.a * ColorModulator.a;
    if (a < 0.02) {
        discard;
    }
    fragColor = vec4(min(c, vec3(1.0)) * ColorModulator.rgb, a);
}
