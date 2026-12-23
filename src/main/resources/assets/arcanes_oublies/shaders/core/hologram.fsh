#version 150

// A thing made of light: its own drawing in one colour, brighter at its edges, in fine lines, with a sweep that goes up it.
//
//   what  1: a body or a thing   2: the beam that throws it (the texture's coordinates: round it, up it)   3: the ring the beam comes out of

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float GameTime;

in vec3 toBody;
in vec4 look;
in vec2 texCoord0;
in vec3 facing;
in float high;
flat in int what;

out vec4 fragColor;

float hash1(vec3 p) {
    p = fract(p * 0.1031);
    p += dot(p, p.zyx + 31.32);
    return fract((p.x + p.y) * p.z);
}

void main() {
    float time = GameTime * 1200.0;
    if (what >= 2) {
        float a = what == 3 ? 0.85 : 0.26 * (1.0 - texCoord0.y) * (0.75 + 0.25 * sin(high * 40.0 - time * 0.9)) + 0.03;
        fragColor = vec4(mix(look.rgb, vec3(1.0), what == 3 ? 0.45 : 0.10) * ColorModulator.rgb, a * look.a * ColorModulator.a);
        return;
    }
    vec4 own = texture(Sampler0, texCoord0);
    if (own.a < 0.1) {
        discard;
    }
    float lum = dot(own.rgb, vec3(0.30, 0.59, 0.11)), rim = pow(1.0 - abs(dot(normalize(facing), normalize(toBody))), 2.0);
    float fine = clamp(1.6 - fwidth(high) * 60.0, 0.0, 1.0), line = mix(1.0, 0.70 + 0.30 * step(0.42, fract(high * 22.0 - time * 0.05)), fine);
    float sweep = smoothstep(0.22, 0.0, abs(fract(high * 0.33 - time * 0.012) - 0.5) * 3.0);
    float grain = 0.93 + 0.07 * hash1(vec3(floor(gl_FragCoord.xy * 0.5), floor(time)));
    vec3 c = look.rgb * (0.28 + 1.05 * lum) + look.rgb * rim * 0.75 + mix(look.rgb, vec3(1.0), 0.6) * sweep * 0.45;
    float a = clamp(0.42 + 0.42 * lum + 0.35 * rim + 0.25 * sweep, 0.0, 1.0) * line * grain * look.a;
    fragColor = vec4(c * grain * ColorModulator.rgb, a * ColorModulator.a);
}
