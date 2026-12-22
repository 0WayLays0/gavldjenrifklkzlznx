#version 150

// The Abyssal Blade: a blade of the void, black, with a violet that pours out of its guard, white-hot where it leaves it,
// lost before the point; its edges torn, as if laid on with a dry brush. And the smoke round it.
//
// uv: across it (0 to 1) and along it (0 at the guard, 1 at the point). The colour it is drawn with says what this is:
//   red    the blade itself (0), or the smoke round it (1)    green  how strongly the violet burns    alpha  how much is there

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
    float x = uv.x * 2.0 - 1.0, y = uv.y, e = abs(x), t = GameTime * 1200.0;
    vec3 v = normalize(way), n = normalize(facing);
    float through = abs(dot(n, v));
    if (tint.r > 0.5) {
        // The smoke: nothing before the blade itself, thickest just off its edges, streaming off towards the point
        float torn = cloud(vec2(x * 2.4 + 31.0, y * 10.0 - t * 0.55)), fine = cloud(vec2(x * 6.0 + 7.0, y * 27.0 - t * 0.9));
        float a = smoothstep(0.22, 0.62, torn * 0.7 + fine * 0.3 - 0.30 * smoothstep(0.62, 1.0, e) + 0.10) * pow(through, 0.8);
        a *= smoothstep(0.34, 0.60, e) * (1.0 - smoothstep(0.74, 1.0, e)) * smoothstep(0.0, 0.08, y) * (1.0 - smoothstep(0.84, 1.0, y)) * tint.a;
        if (a < 0.01) {
            discard;
        }
        vec3 c = mix(vec3(0.02, 0.0, 0.035), vec3(0.30, 0.09, 0.44), smoothstep(0.45, 0.85, fine) * (1.0 - 0.7 * y) * tint.g);
        fragColor = vec4(c, a) * ColorModulator;
        return;
    }
    // Its torn edge (whole at the shoulder and at the very point)
    float ragged = cloud(vec2(x * 2.0 + 40.0, y * 24.0 - t * 0.35)), grain = noise(vec2(x * 18.0, y * 260.0));
    float fray = (0.03 + 0.40 * ragged * ragged + 0.07 * grain) * smoothstep(0.02, 0.16, y) * (1.0 - 0.75 * smoothstep(0.84, 1.0, y));
    // (seen edge on, there would be nothing left of it)
    fray *= smoothstep(0.05, 0.45, through);
    if (e > 1.03 - fray || hash(floor(uv * vec2(70.0, 420.0))) > tint.a * 1.01) {
        discard;
    }
    float flow = cloud(vec2(x * 1.5, y * 8.0 - t * 0.22)), curl = cloud(vec2(x * 3.1 + flow * 1.6, y * 15.0 - t * 0.38) + 20.0);
    // The vein: where it runs, how wide it still is
    float runs = (noise(vec2(y * 9.0 - t * 0.12, 2.0)) - 0.5) * 0.62 * smoothstep(0.02, 0.24, y) + (noise(vec2(y * 31.0 - t * 0.2, 5.0)) - 0.5) * 0.16;
    float d = abs(x - runs), wide = mix(0.21, 0.05, smoothstep(0.0, 0.36, y)), beat = 0.88 + 0.12 * sin(t * 1.7 - y * 9.0);
    float hot = smoothstep(wide, wide * 0.30, d) * (1.0 - smoothstep(0.12, 0.40, y + 0.12 * (curl - 0.5))) * beat;
    float halo = exp(-d * d * 5.0) * (1.0 - smoothstep(0.02, 0.66, y)) * (0.35 + 1.1 * curl);
    float mist = smoothstep(0.42, 0.78, curl * 0.6 + flow * 0.5) * (1.0 - smoothstep(0.30, 0.94, y)) * (1.0 - 0.7 * e);
    float dark = 1.0 - 0.72 * smoothstep(0.42, 1.0, e);
    vec3 c = vec3(0.010, 0.004, 0.018);
    c += (vec3(0.46, 0.14, 0.62) * halo + vec3(0.32, 0.09, 0.46) * mist) * dark * tint.g;
    c = mix(c, vec3(0.80, 0.33, 0.93), hot * 0.92 * tint.g);
    c = mix(c, vec3(1.0, 0.80, 1.0), smoothstep(0.55, 1.0, hot) * (1.0 - smoothstep(0.02, 0.26, y)) * tint.g);
    // The least sheen on what turns away: a blade, not a hole
    c += vec3(0.20, 0.13, 0.30) * pow(1.0 - through, 3.0) * 0.55;
    fragColor = vec4(c, 1.0) * ColorModulator;
}
