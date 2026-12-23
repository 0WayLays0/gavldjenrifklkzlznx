#version 150

// Blood made hard (Crimson Fang Dance): blades of it, wet and dark, clotted within; and the ribbons they leave, like silk
// hanging in the air.
//
//   red  blade (0) or ribbon (1)   green  how lit   blue  which   alpha  how much
//   the texture's coordinates: along it (a ribbon: 0 at the blade, 1 at its end), across it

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
    float time = GameTime * 1200.0, seed = look.b * 40.0;
    if (look.r < 0.5) {
        vec3 n = normalize(facing), v = normalize(-toBody);
        if (dot(n, v) < 0.0) {
            n = -n;
        }
        float clot = noise(vec3(texCoord0 * vec2(7.0, 3.0), seed)) * 0.6 + noise(vec3(texCoord0 * vec2(21.0, 9.0), seed + 4.0)) * 0.4;
        float vein = smoothstep(0.10, 0.0, abs(noise(vec3(texCoord0 * vec2(9.0, 4.0) + 3.0, seed + time * 0.15)) - 0.5));
        float f = 1.0 - max(0.0, dot(n, v));
        vec3 l = normalize(vec3(0.35, 0.85, 0.30)), h = normalize(l + v);
        float lit = 0.42 + 0.58 * max(0.0, dot(n, l));
        vec3 c = mix(vec3(0.17, 0.004, 0.018), vec3(0.50, 0.014, 0.040), clot) * lit;
        c += vec3(0.62, 0.02, 0.05) * vein * 0.45;
        // Its edge lets the light through, its back shines wet
        c += vec3(0.95, 0.07, 0.10) * pow(f, 2.2) * 0.75 + vec3(1.0, 0.16, 0.16) * smoothstep(0.80, 1.0, abs(texCoord0.y * 2.0 - 1.0)) * 0.55;
        c += vec3(1.0, 0.80, 0.78) * pow(max(0.0, dot(n, h)), 46.0) * 0.85;
        fragColor = vec4(c * (0.7 + 0.3 * look.g) * ColorModulator.rgb, 1.0);
        return;
    }
    float u = texCoord0.x, w = abs(texCoord0.y * 2.0 - 1.0);
    float fold = noise(vec3(texCoord0.y * 6.0 + u * 1.3, u * 2.0 - time * 0.5, seed)), thread = noise(vec3(texCoord0.y * 34.0, u * 2.6, seed + 3.0));
    // It frays into threads toward its end
    float torn = smoothstep(u * 1.25 - 0.35, u * 1.25 - 0.05, thread + 0.28);
    float a = smoothstep(1.0, 0.86, w) * torn * (1.0 - smoothstep(0.55, 1.0, u)) * (0.62 + 0.38 * fold);
    vec3 c = mix(vec3(0.34, 0.006, 0.025), vec3(0.98, 0.09, 0.12), pow(fold, 1.4) * (1.0 - 0.6 * u)) + vec3(1.0, 0.45, 0.40) * smoothstep(0.84, 0.95, w) * (1.0 - u) * 0.5;
    a *= look.a;
    if (a < 0.01) {
        discard;
    }
    fragColor = vec4(c * ColorModulator.rgb, a * ColorModulator.a);
}
