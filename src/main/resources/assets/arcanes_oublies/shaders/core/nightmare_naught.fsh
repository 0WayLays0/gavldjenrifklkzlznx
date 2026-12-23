#version 150

// Devouring Nothingness: a ball with no light in it at all, a grey line where the world bends round it; the dark that spreads
// under it over the ground; the ash and light it draws in. All of it without colour.
//
//   red  how much it has taken in   green  what (0 the ball, a half the ground, 1 what turns round it)   blue  which   alpha  how much
//   the texture's coordinates: on the ground, from -1 to 1; round it, along it and from its inner to its outer edge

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
    float full = look.r, time = GameTime * 1200.0, seed = look.b * 60.0;
    if (look.g < 0.25) {
        vec3 n = normalize(facing), v = normalize(-toBody);
        float f = 1.0 - abs(dot(n, v));
        float run = noise(n * vec3(3.0, 7.0, 3.0) + vec3(0.0, time * 0.9, seed));
        float ring = smoothstep(0.80, 0.965, f) * smoothstep(1.0, 0.985, f);
        float hair = pow(run, 4.0) * smoothstep(0.35, 0.95, f);
        fragColor = vec4(vec3(0.93, 0.92, 0.97) * (ring * (0.40 + 0.6 * run) + hair * (0.25 + 0.5 * full)) * ColorModulator.rgb, look.a * ColorModulator.a);
        return;
    }
    if (look.g < 0.75) {
        vec2 p = texCoord0;
        float r = length(p), way = atan(p.y, p.x), turn = way + 1.7 * log(max(r, 0.02));
        // Everything runs inward, turning
        vec3 along = vec3(cos(turn) * 3.0, sin(turn) * 3.0, log(max(r, 0.02)) * 2.6 + time * 0.75);
        float arm = noise(along + seed), fine = noise(along * vec3(3.4, 3.4, 1.5) + seed + 9.0);
        float edge = 0.62 + 0.55 * (arm - 0.25) + 0.12 * full;
        float a = smoothstep(edge, edge - 0.30, r);
        float hair = pow(fine, 6.0) * smoothstep(0.08, 0.35, r) * 2.4;
        vec3 c = vec3(0.004) + vec3(0.66, 0.65, 0.72) * hair * (0.35 + 0.4 * full);
        a = max(a * 0.97, hair * smoothstep(1.0, 0.6, r) * 0.7) * look.a;
        if (a < 0.006) {
            discard;
        }
        fragColor = vec4(c * ColorModulator.rgb, a * ColorModulator.a);
        return;
    }
    float along = texCoord0.x, out_ = texCoord0.y;
    float strand = noise(vec3(cos(along * 6.28318 + out_ * 2.2) * 4.0, sin(along * 6.28318 + out_ * 2.2) * 4.0, out_ * 5.0 + time * 1.3 + seed));
    float thin = noise(vec3(cos(along * 6.28318 + out_ * 2.6) * 15.0, sin(along * 6.28318 + out_ * 2.6) * 15.0, out_ * 4.0 + time * 1.8 + seed));
    float a = pow(strand, 1.6) * pow(thin, 1.8) * 2.6 * smoothstep(1.0, 0.45, out_) * smoothstep(0.0, 0.08, out_);
    vec3 c = mix(vec3(0.02), vec3(0.90, 0.89, 0.96), smoothstep(0.35, 0.75, thin));
    a = clamp(a, 0.0, 1.0) * look.a;
    if (a < 0.01) {
        discard;
    }
    fragColor = vec4(c * ColorModulator.rgb, a * ColorModulator.a);
}
