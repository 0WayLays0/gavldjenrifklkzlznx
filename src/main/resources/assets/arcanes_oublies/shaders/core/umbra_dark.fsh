#version 150

// The Void's own darkness: no colour, no stars, no light on it: an absolute black, whose edges come apart into smoke.
// Drawn solid (it hides what is behind it): where it frays, points are left out, by a smoke that rises.
//
// The colour each point is drawn with is not a colour but how it looks:
//   red    a hairline of cold light where it turns away from us    green  how much its edges come apart
//   blue   a little ash-grey smoke moving over it                  alpha  how much of it is there (less than 1: eaten into)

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
    return noise(p) * 0.55 + noise(p * 2.3 + 7.0) * 0.29 + noise(p * 5.1 + 19.0) * 0.16;
}

void main() {
    float cover = look.a * ColorModulator.a;
    if (texture(Sampler0, texCoord0).a < 0.1) {
        discard;
    }
    float time = GameTime * 1200.0;
    float burn = 0.0;
    if (cover < 0.995) {
        // Eaten into, as paper is; the edge of what is left, ash
        float n = cloud(vec3(texCoord0 * 22.0, 3.0)) * 0.8 + 0.1;
        if (n > cover) {
            discard;
        }
        burn = smoothstep(0.05, 0.0, cover - n) * step(0.01, cover);
    }
    vec3 way = normalize(toBody);
    float turned = 1.0 - abs(dot(normalize(facing), way));
    if (look.g > 0.01) {
        float smoke = cloud(way * 46.0 + vec3(sin(time * 0.7) * 0.6, -time * 2.2, time * 0.4));
        if (turned > 1.03 - look.g * (0.06 + 0.95 * smoke * smoke)) {
            discard;
        }
    }
    vec3 c = vec3(0.60, 0.67, 0.78) * pow(turned, 5.0) * look.r * 0.5;
    if (look.b > 0.01) {
        float ash = cloud(way * 9.0 + vec3(0.0, -time * 0.25, time * 0.08));
        c += vec3(0.105, 0.115, 0.135) * smoothstep(0.48, 0.85, ash) * look.b;
    }
    c += vec3(0.78, 0.83, 0.90) * burn * 0.8;
    fragColor = vec4(c * ColorModulator.rgb, 1.0);
}
